package com.android.server.multilandswin;

import android.content.Context;
import android.graphics.Rect;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.AnimationUtils;
import android.view.animation.Interpolator;
import android.view.animation.RotateAnimation;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import com.android.server.wm.VivoDragStateImpl;
import com.android.server.wm.VivoMultiLandsWindowService;
import com.android.server.wm.WindowManagerService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsWinAnimation {
    private static final int ALPHA_OFFSET = 0;
    private static final float CENTER = 0.5f;
    private static final float CENTER_AXIS_X = 0.5f;
    private static final float CENTER_SCALE_X = 0.75f;
    private static final float DEFAULT_AXIS_Y = 0.5f;
    private static final float DEFAULT_MIN = 0.01f;
    private static final float DEFAULT_SCALE = 1.0f;
    private static final String DEF_TAG = "VivoMultiLandsWinAnimation";
    private static final int DURATION_ALPHA_ENTER = 350;
    private static final int DURATION_RIGHT_ENTER_A1AN = 350;
    private static final int DURATION_RIGHT_EXIT = 350;
    private static final int DURATION_ROTATION_ANIMATION = 350;
    private static final int DURATION_TRANSLATION_ENTER = 350;
    private static final int ENTER_INDEX = 0;
    private static final float EXIT_FROM_SCALE = 1.0f;
    private static final int EXIT_INDEX = 1;
    private static final float EXIT_TO_SCALE = 0.8f;
    private static final float FROM_ALPHA = 1.0f;
    private static final float HALF_FACTOR = 2.0f;
    public static final float INVALID_THRESHOLD = 0.0f;
    private static final float LAUCHER_EXIT_SCALE = 0.9f;
    private static final float LEFT_AXIS_X = 0.25f;
    private static final float MAX_ALPHA = 1.0f;
    private static final float MAX_SCALE = 1.0f;
    private static final float MIN_ALPHA = 0.0f;
    private static final float MIN_ALPHA_EXIT = 0.85f;
    private static final float MIN_SCALE_ENTER = 0.85f;
    private static final int NUM_ANIMATIONSET = 2;
    private static final int PARAM_INDEX_ONE = 1;
    private static final int PARAM_INDEX_THREE = 3;
    private static final int PARAM_INDEX_TWO = 2;
    private static final int PARAM_INDEX_ZERO = 0;
    private static final float PIVOT_COMPENSATION = 0.5f;
    private static final float RIGHT_AXIS_X = 0.75f;
    private static final int ROTATION_FOCUS_CENTER = 0;
    private static final int ROTATION_FOCUS_INVALID = -999;
    private static final int ROTATION_FOCUS_LEFT = -1;
    private static final int ROTATION_FOCUS_RIGHT = 1;
    private static final float SCALE_HALF = 0.5f;
    private static final int SCENE_ANAN_EXIT_LEFT_AND_RIGHT = 105;
    private static final int SCENE_ANAN_RIGHT_TO_LEFT = 104;
    private static final int SCENE_DEFAULT = -1;
    private static final int SCENE_EXIT = 100;
    private static final int SCENE_EXIT_RIGHT_TO_RIGHT = 103;
    private static final int SCENE_LEFT_TO_RIGHT = 0;
    private static final int SCENE_MIDDILE_TO_RIGHT = 2;
    private static final int SCENE_MIDDLE = 101;
    private static final int SCENE_MIDDLE_OPEN_APP = 102;
    private static final int SCENE_RIGHT_TO_RIGHT = 1;
    private static final float SPLIT_SCREEN_ALPHA_FRACTION = 0.75f;
    private static final int SPLIT_SCREEN_ANIMATION_DURATION = 700;
    private static final float SPLIT_SCREEN_FRACTION = 0.55f;
    private static final float TO_ALPHA = 0.0f;
    private static final int WALLPAPER_CLOSE_ANIMATION_DURATION = 200;
    private static final float WALLPAPER_CLOSE_ANIMATION_FRACTION = 0.5f;
    private static final float ZERO_POINT = 0.0f;
    private String TAG;
    public AnimationScene mAnimationScene;
    private Context mContext;
    private int mFocus;
    private Rect mFocusBounds;
    private int mFocusMode;
    public Interpolator mInterpolator;
    public VivoMultiLandsWindowService mService;
    private int mTopActivityWidth;
    private WindowManagerService mWms;
    private boolean isAnimationRunning = false;
    private int mDurationAlphaEnter = VivoDragStateImpl.VIEW_DURATION;
    private int mDurationRightEnterA1An = VivoDragStateImpl.VIEW_DURATION;
    private int mDurationRightExit = VivoDragStateImpl.VIEW_DURATION;
    private int mDurationRotation = VivoDragStateImpl.VIEW_DURATION;
    private int mDurationTranslationEnter = VivoDragStateImpl.VIEW_DURATION;
    private Interpolator mAlphaInterpolator = new Interpolator() { // from class: com.android.server.multilandswin.VivoMultiLandsWinAnimation.1
        @Override // android.animation.TimeInterpolator
        public float getInterpolation(float input) {
            if (input >= 0.75f) {
                return VivoMultiLandsWinAnimation.this.mInterpolator.getInterpolation((input - 0.75f) / VivoMultiLandsWinAnimation.LEFT_AXIS_X);
            }
            return 0.0f;
        }
    };
    private Interpolator mSplitAnimInterpolator = new Interpolator() { // from class: com.android.server.multilandswin.VivoMultiLandsWinAnimation.2
        @Override // android.animation.TimeInterpolator
        public float getInterpolation(float input) {
            if (input < VivoMultiLandsWinAnimation.SPLIT_SCREEN_FRACTION) {
                return VivoMultiLandsWinAnimation.this.mInterpolator.getInterpolation(input / VivoMultiLandsWinAnimation.SPLIT_SCREEN_FRACTION);
            }
            return 1.0f;
        }
    };

    public VivoMultiLandsWinAnimation(Context context, VivoMultiLandsWindowService vivoMagicWindowService, WindowManagerService windowManagerService) {
        this.TAG = DEF_TAG;
        this.mContext = context;
        this.mService = vivoMagicWindowService;
        this.mWms = windowManagerService;
        this.TAG = "VivoMultiLandsWinAnimation:" + this.mService.mDisplayID;
        this.mAnimationScene = new AnimationScene(this.mService);
        this.mInterpolator = AnimationUtils.loadInterpolator(this.mContext, 50659330);
        this.mWms.setMagicWindowMoveInterpolator(this.mService.mDisplayID, new VivoMagicWinMoveInterpolator(this));
    }

    public void setFocusBoundPos(int focusBoundPos) {
        VSlog.d(this.TAG, "setFocusBoundPos: " + focusBoundPos);
        this.mAnimationScene.mFocusBoundPos = focusBoundPos;
    }

    public void setIsMiddleOnClickBefore(boolean isMiddle) {
        this.mAnimationScene.mIsMiddle = isMiddle;
    }

    public void overrideStartActivityAnimation(int nextPosition, boolean isRightToLeft, boolean isTransition, boolean allDrawn) {
        VSlog.d(this.TAG, "overrideStartActivityAnimation, params is nextPosition = " + nextPosition + ", isRightToLeft = " + isRightToLeft + ", isTransition = " + isTransition + ", allDrawn = " + allDrawn);
        int startScene = this.mAnimationScene.getSceneForStart(nextPosition, isRightToLeft, allDrawn, isTransition);
        this.mAnimationScene.mLastStartScene = startScene;
        overrideTranslationAnimations(true, startScene);
    }

    public void overrideFinishActivityAnimation(int boundsPosition, boolean isMoveToMiddleOrRight, boolean isTransition, boolean isRightEmpty, boolean isFinishLeftAndRight, boolean isUnAsso) {
        VSlog.d(this.TAG, "overrideFinishActivityAnimation, params is finishBoundPos = " + boundsPosition + ", isMoveToMiddleOrRight = " + isMoveToMiddleOrRight + ", isTransition = " + isTransition + ", isRightEmpty = " + isRightEmpty + ", isFinishLeftAndRight = " + isFinishLeftAndRight + ", isUnAsso = " + isUnAsso);
        int finishScene = this.mAnimationScene.getSceneForFinish(boundsPosition, isRightEmpty, isMoveToMiddleOrRight, isFinishLeftAndRight);
        if (isTransition && !isFinishLeftAndRight && !isUnAsso) {
            finishScene = -1;
        }
        overrideTranslationAnimations(false, finishScene);
    }

    private void overrideTranslationAnimations(boolean isStart, int scene) {
        float animationScale = getTransitionAnimationScale();
        this.mDurationTranslationEnter = (int) (350.0f / animationScale);
        this.mDurationAlphaEnter = (int) (350.0f / animationScale);
        this.mDurationRightExit = (int) (350.0f / animationScale);
        this.mDurationRightEnterA1An = (int) (350.0f / animationScale);
        AnimationSet[] animationSets = new AnimationSet[2];
        AnimationSet enterSet = new AnimationSet(false);
        AnimationSet exitSet = new AnimationSet(false);
        VSlog.d(this.TAG, "overrideTranslationAnimations, scene = " + scene + "isStart" + isStart);
        int mwMode = 1;
        boolean isShellAnim = this.mService.isShellTransitionsEnabled();
        if (scene != -1) {
            if (scene == 0) {
                mwMode = 9;
                animationSets = isShellAnim ? animationSets : setLeftToRightAnimation(animationSets, enterSet, exitSet);
            } else if (scene == 1) {
                mwMode = 3;
                animationSets = isShellAnim ? animationSets : setRightToRightAnimation(animationSets, enterSet, exitSet);
            } else if (scene == 2) {
                mwMode = 4;
                animationSets = isShellAnim ? animationSets : setMiddleToRightAnimation(animationSets, enterSet, exitSet);
            } else if (scene == 100) {
                mwMode = 2;
                animationSets = isShellAnim ? animationSets : setExitAnimation(animationSets, enterSet, exitSet);
            } else if (scene == 101) {
                mwMode = 5;
                animationSets = isShellAnim ? animationSets : setMiddleAnimation(animationSets, enterSet, exitSet);
            } else if (scene == 102) {
                mwMode = 6;
                animationSets = isShellAnim ? animationSets : setOpenAppAnimation(animationSets, enterSet, exitSet);
            } else if (scene == 103) {
                mwMode = 7;
                animationSets = isShellAnim ? animationSets : setExitRightToRightAnimation(animationSets, enterSet, exitSet);
            } else if (scene == 104) {
                mwMode = 8;
                animationSets = isShellAnim ? animationSets : setAnAnRightToLeftAnimation(animationSets, enterSet, exitSet);
            } else if (scene == 105) {
                mwMode = 12;
            }
        }
        AnimationSet enterSet2 = animationSets[0];
        AnimationSet exitSet2 = animationSets[1];
        if ((isStart ? enterSet2 : exitSet2) != null) {
            (isStart ? enterSet2 : exitSet2).setAnimationListener(new MoveAnimationListener());
        }
        this.mService.getDisplayContent().setActivityTransitionMwMode(mwMode, isStart);
        this.mWms.setMagicWindowAnimation(this.mService.mDisplayID, isStart, enterSet2, exitSet2);
    }

    private AnimationSet[] setOpenAppAnimation(AnimationSet[] animationSets, AnimationSet enterSet, AnimationSet exitSet) {
        animationSets[0] = null;
        animationSets[1] = getLauncherExitAnim();
        return animationSets;
    }

    public void setOpenAppAnimation() {
        this.mWms.setMagicWindowAnimation(this.mService.mDisplayID, true, (Animation) null, getLauncherExitAnim());
    }

    private AnimationSet getLauncherExitAnim() {
        AnimationSet as = new AnimationSet(true);
        ScaleAnimation scale = new ScaleAnimation(1.0f, LAUCHER_EXIT_SCALE, 1.0f, LAUCHER_EXIT_SCALE, 1, 0.5f, 1, 0.5f);
        as.addAnimation(new AlphaAnimation(1.0f, 0.0f));
        as.addAnimation(scale);
        as.setDuration(this.mDurationAlphaEnter);
        as.setInterpolator(this.mInterpolator);
        return as;
    }

    private AnimationSet[] setExitRightToRightAnimation(AnimationSet[] animationSets, AnimationSet enterSet, AnimationSet exitSet) {
        if (this.mService.isVirtualDevice()) {
            if (this.mService.getConfig().isRtl()) {
                animationSets[0] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593949);
                animationSets[1] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593952);
            } else {
                animationSets[0] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593948);
                animationSets[1] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593951);
            }
        } else {
            animationSets[0] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593947);
            animationSets[1] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593950);
        }
        return animationSets;
    }

    private AnimationSet[] setLeftToRightAnimation(AnimationSet[] animationSets, AnimationSet enterSet, AnimationSet exitSet) {
        if (this.mService.isVirtualDevice()) {
            if (this.mService.getConfig().isRtl()) {
                animationSets[0] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593955);
                animationSets[1] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593958);
            } else {
                animationSets[0] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593954);
                animationSets[1] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593957);
            }
        } else {
            animationSets[0] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593953);
            animationSets[1] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593956);
        }
        return animationSets;
    }

    private AnimationSet[] setMiddleToRightAnimation(AnimationSet[] animationSets, AnimationSet enterSet, AnimationSet exitSet) {
        enterSet.addAnimation(getScaleAnimation(0.75f, 0.85f, 1.0f));
        enterSet.addAnimation(getAlphaAnimationEnter());
        exitSet.addAnimation(getAlphaAnimationExit());
        exitSet.addAnimation(getScaleAnimation(0.75f, 1.0f, 0.85f));
        animationSets[0] = enterSet;
        animationSets[1] = exitSet;
        enterSet.setInterpolator(this.mInterpolator);
        exitSet.setInterpolator(this.mInterpolator);
        return animationSets;
    }

    private AnimationSet[] setRightToRightAnimation(AnimationSet[] animationSets, AnimationSet enterSet, AnimationSet exitSet) {
        if (this.mService.isVirtualDevice()) {
            if (this.mService.getConfig().isRtl()) {
                animationSets[0] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593955);
                animationSets[1] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593958);
            } else {
                animationSets[0] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593954);
                animationSets[1] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593957);
            }
        } else {
            animationSets[0] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593953);
            animationSets[1] = (AnimationSet) AnimationUtils.loadAnimation(this.mContext, 50593956);
        }
        return animationSets;
    }

    private AnimationSet[] setExitAnimation(AnimationSet[] animationSets, AnimationSet enterSet, AnimationSet exitSet) {
        exitSet.addAnimation(getAlphaAnimationExit());
        exitSet.addAnimation(getScaleAnimation(0.75f, 1.0f, 0.85f));
        exitSet.setInterpolator(this.mInterpolator);
        animationSets[0] = enterSet;
        animationSets[1] = exitSet;
        return animationSets;
    }

    private AnimationSet[] setAnAnRightToLeftAnimation(AnimationSet[] animationSets, AnimationSet enterSet, AnimationSet exitSet) {
        enterSet.addAnimation(getAlphaAnimationEnter());
        ScaleAnimation scaleAnimation = new ScaleAnimation(0.85f, 1.0f, 0.85f, 1.0f, 2, 0.75f, 2, 0.5f);
        scaleAnimation.setDuration(this.mDurationTranslationEnter);
        enterSet.addAnimation(scaleAnimation);
        enterSet.setInterpolator(this.mInterpolator);
        animationSets[0] = enterSet;
        animationSets[1] = null;
        return animationSets;
    }

    private AnimationSet[] setMiddleAnimation(AnimationSet[] animationSets, AnimationSet enterSet, AnimationSet exitSet) {
        enterSet.addAnimation(getAlphaAnimationEnter());
        enterSet.addAnimation(getScaleAnimation(0.5f, 0.85f, 1.0f));
        animationSets[0] = enterSet;
        exitSet.addAnimation(getAlphaAnimationExit());
        exitSet.addAnimation(getScaleAnimation(0.5f, 1.0f, 0.85f));
        animationSets[1] = exitSet;
        return animationSets;
    }

    private AlphaAnimation getAlphaAnimationEnter() {
        AlphaAnimation alphaEnter = new AlphaAnimation(0.3f, 1.0f);
        alphaEnter.setDuration(this.mDurationAlphaEnter);
        alphaEnter.setStartOffset(0L);
        return alphaEnter;
    }

    private AlphaAnimation getAlphaAnimationExit() {
        AlphaAnimation alphaExit = new AlphaAnimation(1.0f, 0.0f);
        alphaExit.setDuration(this.mDurationRightExit);
        return alphaExit;
    }

    private ScaleAnimation getScaleAnimation(float centerX, float from, float to) {
        ScaleAnimation scaleEnter = new ScaleAnimation(from, to, from, to, 2, centerX, 2, 0.5f);
        scaleEnter.setDuration(this.mDurationTranslationEnter);
        return scaleEnter;
    }

    public void setParamsForRotation(Rect focusBounds, int focusMode, int focusPos) {
        this.mFocusBounds = focusBounds;
        this.mFocusMode = focusMode;
        this.mFocus = getFocusForRotation(focusPos);
    }

    public void resetParamsForRotation() {
        this.mFocusBounds = null;
        this.mFocus = ROTATION_FOCUS_INVALID;
        this.mFocusMode = -1;
    }

    public boolean getRotationAnim(Integer[] params, Animation[] results) {
        if (this.mFocus == ROTATION_FOCUS_INVALID || this.mFocusBounds == null || 86 != this.mFocusMode) {
            VSlog.e(this.TAG, "get rotation animation focus not right!");
            return false;
        }
        int oldR = params[0].intValue();
        int delta = params[1].intValue();
        int oldH = params[2].intValue();
        int newH = params[3].intValue();
        if (delta == 0) {
            VSlog.w(this.TAG, "rotation not changed");
            return false;
        }
        if (oldR == 0 || oldR == 2) {
            results[0] = getExitAnimaFormVert(delta, oldH, newH);
            results[1] = getEnterAnimaFormVert(delta, oldH, newH);
            return true;
        }
        if (oldR == 1 || oldR == 3) {
            results[0] = getExitAnimaFormHoriz(delta, oldH);
            results[1] = getEnterAnimaFormHoriz(delta, oldH);
            return true;
        }
        VSlog.e(this.TAG, "getRotationAnimation failed ! oldR wrong !");
        return false;
    }

    private int getFocusForRotation(int focusPos) {
        Rect rect = this.mFocusBounds;
        if (rect != null) {
            this.mTopActivityWidth = rect.width();
        }
        if (focusPos == 2) {
            return this.mService.getConfig().isRtl() ? -1 : 1;
        }
        if (focusPos == 1) {
            return this.mService.getConfig().isRtl() ? -1 : 1;
        }
        if (focusPos == 3) {
            return 0;
        }
        return ROTATION_FOCUS_INVALID;
    }

    private Animation getEnterAnimaFormHoriz(int delta, int oldH) {
        float scaleToVertical = oldH / this.mTopActivityWidth;
        int direction = delta - 2;
        float displacement = 0.0f;
        int i = this.mFocus;
        if (i != 0) {
            displacement = i * direction > 0 ? (scaleToVertical - 1.0f) / HALF_FACTOR : (scaleToVertical / HALF_FACTOR) - 1.0f;
        }
        AnimationSet enterAnimation = new AnimationSet(true);
        enterAnimation.setInterpolator(this.mInterpolator);
        setDurationAndAddAnimation(enterAnimation, new ScaleAnimation(1.0f / (scaleToVertical * HALF_FACTOR), 1.0f, 1.0f / (HALF_FACTOR * scaleToVertical), 1.0f, 1, 0.5f, 1, 0.5f));
        setDurationAndAddAnimation(enterAnimation, new RotateAnimation((-direction) * 90.0f, 0.0f, 1, 0.5f, 1, 0.5f));
        setDurationAndAddAnimation(enterAnimation, new TranslateAnimation(1, 0.0f, 1, 0.0f, 1, -displacement, 1, 0.0f));
        setDurationAndAddAnimation(enterAnimation, new AlphaAnimation(0.0f, 1.0f));
        return enterAnimation;
    }

    private Animation getExitAnimaFormHoriz(int delta, int oldH) {
        float f;
        float axisY2;
        float axisY;
        float displacement;
        float scaleToVertical = oldH / this.mTopActivityWidth;
        int direction = delta - 2;
        if (this.mFocus * direction > 0) {
            f = (scaleToVertical - 1.0f) / HALF_FACTOR;
        } else {
            f = (scaleToVertical / HALF_FACTOR) - 1.0f;
        }
        float displacement2 = f;
        if (this.mFocus * direction >= 0) {
            axisY2 = 0.25f;
        } else {
            axisY2 = 0.75f;
        }
        if (this.mFocus == 0) {
            axisY = 0.5f;
            displacement = 0.0f;
        } else {
            float axisY3 = axisY2;
            axisY = axisY3;
            displacement = displacement2;
        }
        AnimationSet exitAnimation = new AnimationSet(true);
        exitAnimation.setInterpolator(this.mInterpolator);
        float f2 = axisY;
        ScaleAnimation scale = new ScaleAnimation(1.0f, scaleToVertical, 1.0f, scaleToVertical, 1, 0.5f, 1, f2);
        setDurationAndAddAnimation(exitAnimation, scale);
        RotateAnimation rotateAnimation = new RotateAnimation(0.0f, direction * 90.0f, 1, 0.5f, 1, f2);
        setDurationAndAddAnimation(exitAnimation, rotateAnimation);
        setDurationAndAddAnimation(exitAnimation, new TranslateAnimation(1, 0.0f, 1, 0.0f, 1, 0.0f, 1, displacement));
        setDurationAndAddAnimation(exitAnimation, new AlphaAnimation(1.0f, 0.0f));
        return exitAnimation;
    }

    private Animation getEnterAnimaFormVert(int delta, int oldH, int newH) {
        float axisX2;
        float axisX;
        AnimationSet enterAnimation = new AnimationSet(true);
        enterAnimation.setInterpolator(this.mInterpolator);
        float scaleToHorizontal = oldH / newH;
        int direction = delta - 2;
        if (this.mFocus * direction >= 0) {
            axisX2 = 0.25f;
        } else {
            axisX2 = 0.75f;
        }
        if (this.mFocus == 0) {
            axisX = 0.5f;
        } else {
            float axisX3 = axisX2;
            axisX = axisX3;
        }
        setDurationAndAddAnimation(enterAnimation, new ScaleAnimation(scaleToHorizontal, 1.0f, scaleToHorizontal, 1.0f, 1, 0.5f, 1, 0.5f));
        setDurationAndAddAnimation(enterAnimation, new RotateAnimation((-direction) * 90.0f, 0.0f, 1, axisX, 1, 0.5f));
        setDurationAndAddAnimation(enterAnimation, new TranslateAnimation(0, -((this.mFocus * this.mTopActivityWidth) / HALF_FACTOR), 0, 0.0f, 0, 0.0f, 0, 0.0f));
        setDurationAndAddAnimation(enterAnimation, new AlphaAnimation(0.0f, 1.0f));
        return enterAnimation;
    }

    private Animation getExitAnimaFormVert(int delta, int oldH, int newH) {
        float scaleToHorizontal = newH / oldH;
        float displacement = (this.mFocus * this.mTopActivityWidth) / HALF_FACTOR;
        AnimationSet exitAnimation = new AnimationSet(true);
        exitAnimation.setInterpolator(this.mInterpolator);
        setDurationAndAddAnimation(exitAnimation, new ScaleAnimation(1.0f, scaleToHorizontal, 1.0f, scaleToHorizontal, 1, 0.5f, 1, 0.5f));
        setDurationAndAddAnimation(exitAnimation, new RotateAnimation(0.0f, (delta - 2) * 90.0f, 1, 0.5f, 1, 0.5f));
        setDurationAndAddAnimation(exitAnimation, new TranslateAnimation(0, 0.0f, 0, displacement, 0, 0.0f, 0, 0.0f));
        setDurationAndAddAnimation(exitAnimation, new AlphaAnimation(1.0f, 0.0f));
        return exitAnimation;
    }

    private void setDurationAndAddAnimation(AnimationSet animationSet, Animation animation) {
        this.mDurationRotation = (int) (350.0f / getTransitionAnimationScale());
        animation.setDuration(this.mDurationRotation);
        animationSet.addAnimation(animation);
    }

    private float getTransitionAnimationScale() {
        return Math.abs(this.mWms.getTransitionAnimationScaleLocked() - 0.5f) < DEFAULT_MIN ? 0.5f : 1.0f;
    }

    private Animation getAlpahAnimation(float fromAlpha, float toAlpha, Interpolator interpolator) {
        Animation alphaAnimation = new AlphaAnimation(fromAlpha, toAlpha);
        alphaAnimation.setInterpolator(interpolator);
        return alphaAnimation;
    }

    private Animation getTranslateAnimation(float fromXDelta, float toXDelta, float fromYDelta, float toYDelta) {
        return new TranslateAnimation(fromXDelta, toXDelta, fromYDelta, toYDelta);
    }

    private Animation getScaleAnimation(int fromWidth, float toWidth, int fromHeight, float toHeight) {
        float startXScale = (fromWidth + 0.5f) / toWidth;
        float endXScale = 1.0f;
        float startYScale = (fromHeight + 0.5f) / toHeight;
        float endYScale = 1.0f;
        if (fromWidth < toWidth) {
            startXScale = 1.0f;
            endXScale = (toWidth + 0.5f) / fromWidth;
        }
        if (fromHeight < toHeight) {
            startYScale = 1.0f;
            endYScale = (0.5f + toHeight) / fromHeight;
        }
        return new ScaleAnimation(startXScale, endXScale, startYScale, endYScale);
    }

    private Animation getFullscreenScaleAnimation(int fromWidth, float toWidth, int fromHeight, float toHeight, boolean fullscreen) {
        float startXScale = (fromWidth + 0.5f) / toWidth;
        float endXScale = 1.0f;
        float startYScale = (fromHeight + 0.5f) / toHeight;
        float endYScale = 1.0f;
        if (fullscreen) {
            if (fromWidth < toWidth) {
                startXScale = 1.0f;
                endXScale = (toWidth + 0.5f) / fromWidth;
            }
            if (fromHeight < toHeight) {
                startYScale = 1.0f;
                endYScale = (0.5f + toHeight) / fromHeight;
            }
        } else {
            if (fromWidth > toWidth) {
                startXScale = 1.0f;
                endXScale = (toWidth + 0.5f) / fromWidth;
            }
            if (fromHeight > toHeight) {
                startYScale = 1.0f;
                endYScale = (0.5f + toHeight) / fromHeight;
            }
        }
        return new ScaleAnimation(startXScale, endXScale, startYScale, endYScale);
    }

    public AnimationParams getFullscreenAnimation(Rect startBounds, Rect endBounds, Rect parentBounds, boolean fullscreen) {
        AnimationSet animationSet = new AnimationSet(false);
        animationSet.addAnimation(getAlpahAnimation(1.0f, 0.0f, this.mAlphaInterpolator));
        AnimationSet combineSet = new AnimationSet(true);
        combineSet.addAnimation(getFullscreenScaleAnimation(startBounds.width(), endBounds.width(), startBounds.height(), endBounds.height(), fullscreen));
        combineSet.addAnimation(getTranslateAnimation(startBounds.left, endBounds.left, startBounds.top, endBounds.top));
        combineSet.setInterpolator(this.mSplitAnimInterpolator);
        animationSet.addAnimation(combineSet);
        animationSet.setDuration(700L);
        animationSet.setFillAfter(true);
        animationSet.initialize(startBounds.width(), startBounds.height(), parentBounds.width(), parentBounds.height());
        return new AnimationParams(animationSet, 1.0f);
    }

    public AnimationParams getExitActivityRecordAnimation(Rect startBounds, Rect parentBounds) {
        AnimationSet animationSet = new AnimationSet(true);
        animationSet.addAnimation(new AlphaAnimation(1.0f, 0.0f));
        animationSet.addAnimation(new ScaleAnimation(1.0f, EXIT_TO_SCALE, 1.0f, EXIT_TO_SCALE));
        animationSet.setInterpolator(this.mInterpolator);
        animationSet.setDuration(550L);
        animationSet.setFillAfter(true);
        animationSet.initialize(startBounds.width(), startBounds.height(), parentBounds.width(), parentBounds.height());
        return new AnimationParams(animationSet, 0.0f);
    }

    public AnimationParams getSplitAnimation(Rect startBounds, Rect endBounds, Rect parentBounds) {
        AnimationSet animationSet = new AnimationSet(false);
        animationSet.addAnimation(getAlpahAnimation(1.0f, 0.0f, this.mAlphaInterpolator));
        AnimationSet combineSet = new AnimationSet(true);
        combineSet.addAnimation(getScaleAnimation(startBounds.width(), endBounds.width(), startBounds.height(), endBounds.height()));
        combineSet.addAnimation(getTranslateAnimation(startBounds.left, endBounds.left, startBounds.top, endBounds.top));
        combineSet.setInterpolator(this.mSplitAnimInterpolator);
        animationSet.addAnimation(combineSet);
        animationSet.setDuration(1000L);
        animationSet.setFillAfter(true);
        animationSet.initialize(startBounds.width(), startBounds.height(), parentBounds.width(), parentBounds.height());
        return new AnimationParams(animationSet, SPLIT_SCREEN_FRACTION);
    }

    public AnimationParams getExitTaskAnimation(Rect startBounds, Rect parentBounds) {
        AnimationSet animationSet = new AnimationSet(true);
        animationSet.addAnimation(new AlphaAnimation(1.0f, 0.0f));
        animationSet.addAnimation(new ScaleAnimation(1.0f, EXIT_TO_SCALE, 1.0f, EXIT_TO_SCALE));
        animationSet.setInterpolator(this.mInterpolator);
        animationSet.setDuration(550L);
        animationSet.setFillAfter(true);
        animationSet.initialize(startBounds.width(), startBounds.height(), parentBounds.width(), parentBounds.height());
        return new AnimationParams(animationSet, 0.0f);
    }

    private class MoveAnimationListener implements Animation.AnimationListener {
        private MoveAnimationListener() {
        }

        @Override // android.view.animation.Animation.AnimationListener
        public void onAnimationStart(Animation animation) {
            VivoMultiLandsWinAnimation.this.isAnimationRunning = true;
            VivoMultiLandsWinAnimation.this.mService.updateMultiLandscapeUI(VivoMultiLandsWinAnimation.this.mService.getTopActivity(), true);
        }

        @Override // android.view.animation.Animation.AnimationListener
        public void onAnimationEnd(Animation animation) {
            VivoMultiLandsWinAnimation.this.isAnimationRunning = false;
        }

        @Override // android.view.animation.Animation.AnimationListener
        public void onAnimationRepeat(Animation animation) {
        }
    }

    private class VivoMagicWinMoveInterpolator implements Interpolator {
        private static final int DURATION_MOVE_WINDOW_REAL = 250;
        private VivoMultiLandsWinAnimation mRightAnimation;
        private boolean running = false;
        private long startTime;
        private long waitTime;

        public VivoMagicWinMoveInterpolator(VivoMultiLandsWinAnimation rightAnimation) {
            this.mRightAnimation = null;
            this.mRightAnimation = rightAnimation;
        }

        @Override // android.animation.TimeInterpolator
        public float getInterpolation(float t) {
            if (Math.abs(t - 0.0f) < 1.0E-6f) {
                this.startTime = System.currentTimeMillis();
                this.running = false;
            }
            long timeNow = System.currentTimeMillis();
            if (this.mRightAnimation.isAnimationRunning && !this.running) {
                this.running = true;
                this.waitTime = timeNow - this.startTime;
            }
            if (!this.running && timeNow - this.startTime > 500.0f) {
                this.running = true;
                this.waitTime = 500L;
            }
            boolean z = this.running;
            if (!z) {
                return 0.0f;
            }
            if (!z || t >= (this.waitTime + 250) / 750.0f) {
                return 1.0f;
            }
            return VivoMultiLandsWinAnimation.this.mInterpolator.getInterpolation(((750.0f * t) - this.waitTime) / 250.0f);
        }
    }

    public static Animation getMwWallpaperCloseAnimation() {
        AlphaAnimation alphaExit = new AlphaAnimation(1.0f, 0.0f);
        alphaExit.setDuration(200L);
        alphaExit.setInterpolator(new Interpolator() { // from class: com.android.server.multilandswin.VivoMultiLandsWinAnimation.3
            @Override // android.animation.TimeInterpolator
            public float getInterpolation(float input) {
                if (input < 0.5f) {
                    return input / 0.5f;
                }
                return 1.0f;
            }
        });
        return alphaExit;
    }

    public void checkStartAnimRunningTask(int runningTaskId) {
        if (runningTaskId != this.mAnimationScene.runningTaskId) {
            this.mAnimationScene.mLastStartScene = -1;
            this.mAnimationScene.runningTaskId = runningTaskId;
        }
    }

    public static class AnimationParams {
        private final Animation mAnimation;
        private final float mHideThreshold;

        public AnimationParams(Animation animation, float hideThreshold) {
            this.mAnimation = animation;
            this.mHideThreshold = hideThreshold;
        }

        public Animation getAnimation() {
            return this.mAnimation;
        }

        public float getHideThreshold() {
            return this.mHideThreshold;
        }
    }

    private class AnimationScene {
        public int mFocusBoundPos;
        private VivoMultiLandsWindowService mMWService;
        public boolean mIsMiddle = false;
        public boolean mIsMoveToMiddleOrRight = true;
        public int mLastStartScene = -1;
        public int runningTaskId = -1;

        AnimationScene(VivoMultiLandsWindowService service) {
            this.mMWService = service;
        }

        public int getSceneForStart(int boundsPosition, boolean isRightToLeft, boolean allDrawn, boolean mIsTransitionActivity) {
            if (mIsTransitionActivity) {
                VSlog.e(VivoMultiLandsWinAnimation.this.TAG, "mIsTransitionActivity ");
                if (allDrawn || !(this.mLastStartScene == 0 || this.mLastStartScene == 2 || this.mLastStartScene == 104)) {
                    return -1;
                }
                return this.mLastStartScene;
            }
            VSlog.i(VivoMultiLandsWinAnimation.this.TAG, "getSceneForStart  boundsPosition " + boundsPosition);
            if (boundsPosition == 2) {
                int focusPosition = this.mFocusBoundPos;
                if (focusPosition != 1) {
                    if (focusPosition != 2) {
                        return -1;
                    }
                    if (isRightToLeft) {
                        return 104;
                    }
                    return 1;
                }
                if (isRightToLeft) {
                    return 104;
                }
                if (!this.mIsMiddle) {
                    return 0;
                }
                this.mIsMiddle = false;
                return 2;
            }
            if (boundsPosition != 3) {
                return -1;
            }
            if (this.mFocusBoundPos == 0 || this.mFocusBoundPos == 5) {
                return 102;
            }
            return 3 == this.mFocusBoundPos ? 101 : -1;
        }

        public int getSceneForFinish(int boundsPosition, boolean isRightEmpty, boolean isMoveToMiddleOrRight, boolean isFinishLeftAndRight) {
            this.mIsMoveToMiddleOrRight = isMoveToMiddleOrRight;
            if (isFinishLeftAndRight) {
                return 105;
            }
            if (2 != boundsPosition || isMoveToMiddleOrRight || isRightEmpty) {
                return 100;
            }
            return 103;
        }
    }
}
