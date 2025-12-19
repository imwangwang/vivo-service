package com.android.server.wm;

import android.animation.ValueAnimator;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.MathUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.widget.ImageView;
import com.vivo.smartmultiwindow.VivoRoundCornerDrawable;

/* loaded from: classes.dex */
public class BoundTransitAnimator extends ValueAnimator {
    public static final String TAG = "BoundTransitAnimator";
    private float[] mAlphaRange;
    private View mAttachView;
    private boolean mBgAlphaEnable;
    private int[] mBgAlphaRange;
    private long mDuration;
    private Rect mEndBound;
    private float mEndCorner;
    private Interpolator mInterpolator;
    private float mPivotX;
    private float mPivotXRatio;
    private float mPivotY;
    private float mPivotYRatio;
    private View mSource;
    private Rect mStartBound;
    private float mStartCorner;
    private int mStartHeight;
    private int mStartWidth;
    private int mStartX;
    private int mStartY;
    private Mode mode;

    public enum Mode {
        SIZE,
        BOUND,
        PIVOT
    }

    public BoundTransitAnimator() {
        this.mAlphaRange = new float[]{1.0f, 1.0f};
        this.mBgAlphaRange = new int[]{255, 255};
        this.mBgAlphaEnable = false;
        this.mDuration = 0L;
        this.mEndBound = new Rect();
        this.mStartBound = new Rect();
        this.mode = Mode.BOUND;
        this.mPivotX = 0.0f;
        this.mPivotY = 0.0f;
        this.mStartCorner = 0.0f;
        this.mEndCorner = 0.0f;
        addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.BoundTransitAnimator.1
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public void onAnimationUpdate(ValueAnimator animation) {
                float fraction = ((Float) animation.getAnimatedValue()).floatValue();
                float alpha = ((BoundTransitAnimator.this.mAlphaRange[1] - BoundTransitAnimator.this.mAlphaRange[0]) * fraction) + BoundTransitAnimator.this.mAlphaRange[0];
                BoundTransitAnimator.this.mSource.setAlpha(alpha);
                int bgAlpha = ((int) ((BoundTransitAnimator.this.mBgAlphaRange[1] - BoundTransitAnimator.this.mBgAlphaRange[0]) * fraction)) + BoundTransitAnimator.this.mBgAlphaRange[0];
                if (BoundTransitAnimator.this.mBgAlphaEnable) {
                    Drawable drawable = BoundTransitAnimator.this.mSource.getBackground();
                    if (drawable instanceof GradientDrawable) {
                        ((GradientDrawable) drawable).setColor(Color.argb(bgAlpha, 255, 255, 255));
                    }
                }
                if (BoundTransitAnimator.this.mEndBound == null) {
                    return;
                }
                float x = MathUtils.lerp(BoundTransitAnimator.this.mStartX, BoundTransitAnimator.this.mEndBound.left, fraction);
                float y = MathUtils.lerp(BoundTransitAnimator.this.mStartY, BoundTransitAnimator.this.mEndBound.top, fraction);
                float width = MathUtils.lerp(BoundTransitAnimator.this.mStartWidth, BoundTransitAnimator.this.mEndBound.width(), fraction);
                float height = MathUtils.lerp(BoundTransitAnimator.this.mStartHeight, BoundTransitAnimator.this.mEndBound.height(), fraction);
                ViewGroup.LayoutParams params = BoundTransitAnimator.this.mSource.getLayoutParams();
                if (params != null) {
                    params.width = (int) width;
                    params.height = (int) height;
                    if (BoundTransitAnimator.this.mode == Mode.PIVOT) {
                        x = BoundTransitAnimator.this.mPivotX - (BoundTransitAnimator.this.mPivotXRatio * width);
                        y = BoundTransitAnimator.this.mPivotY - (BoundTransitAnimator.this.mPivotYRatio * height);
                        BoundTransitAnimator.this.mSource.setTranslationX(x);
                        BoundTransitAnimator.this.mSource.setTranslationY(y);
                    }
                    if (BoundTransitAnimator.this.mode == Mode.BOUND) {
                        BoundTransitAnimator.this.mSource.setTranslationX(x);
                        BoundTransitAnimator.this.mSource.setTranslationY(y);
                    }
                    if (BoundTransitAnimator.this.mode == Mode.SIZE) {
                        int oldWidth = BoundTransitAnimator.this.mSource.getWidth();
                        int dx = oldWidth - ((int) width);
                        BoundTransitAnimator.this.mSource.setTranslationX(BoundTransitAnimator.this.mSource.getTranslationX() + (dx / 2));
                    }
                    int oldWidth2 = (int) width;
                    params.width = oldWidth2;
                    params.height = (int) height;
                    if (BoundTransitAnimator.this.mAttachView != null) {
                        ViewGroup.LayoutParams attachParams = BoundTransitAnimator.this.mAttachView.getLayoutParams();
                        attachParams.width = (int) width;
                        attachParams.height = (int) height;
                    }
                    if (BoundTransitAnimator.this.mStartCorner != BoundTransitAnimator.this.mEndCorner) {
                        float corner = MathUtils.lerp(BoundTransitAnimator.this.mStartCorner, BoundTransitAnimator.this.mEndCorner, fraction);
                        if (BoundTransitAnimator.this.mSource instanceof ViewGroup) {
                            ViewGroup group = (ViewGroup) BoundTransitAnimator.this.mSource;
                            BoundTransitAnimator.this.adjustViewCorner(group, corner);
                            for (int i = 0; i < group.getChildCount(); i++) {
                                View view = group.getChildAt(i);
                                BoundTransitAnimator.this.adjustViewCorner(view, corner);
                            }
                        }
                    }
                    BoundTransitAnimator.this.mSource.requestLayout();
                }
            }
        });
        setFloatValues(0.0f, 1.0f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void adjustViewCorner(View view, float corner) {
        if (view == null) {
            return;
        }
        VivoRoundCornerDrawable background = view.getBackground();
        if (background != null) {
            if (background instanceof GradientDrawable) {
                ((GradientDrawable) background).setCornerRadius(corner);
            }
            if (background instanceof VivoRoundCornerDrawable) {
                background.setRoundRadius(corner);
                background.invalidateSelf();
            }
        }
        if (view instanceof ImageView) {
            ImageView imageView = (ImageView) view;
            VivoRoundCornerDrawable drawable = imageView.getDrawable();
            if (drawable != null) {
                if (drawable instanceof GradientDrawable) {
                    ((GradientDrawable) drawable).setCornerRadius(corner);
                }
                if (drawable instanceof VivoRoundCornerDrawable) {
                    drawable.setRoundRadius(corner);
                    drawable.invalidateSelf();
                }
            }
        }
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public void setAttachView(View view) {
        this.mAttachView = view;
    }

    public BoundTransitAnimator(View transitView, Rect endBound, long duration) {
        this(transitView, endBound, duration, null);
    }

    public BoundTransitAnimator(View transitView, Rect endBound, long duration, Interpolator interpolator) {
        this();
        this.mEndBound.set(endBound);
        this.mSource = transitView;
        this.mStartX = (int) transitView.getTranslationX();
        this.mStartY = (int) transitView.getTranslationY();
        this.mStartWidth = transitView.getWidth();
        this.mStartHeight = transitView.getHeight();
        this.mDuration = duration;
        this.mInterpolator = interpolator;
        setDuration(this.mDuration);
        if (this.mInterpolator != null) {
            setInterpolator(this.mInterpolator);
        }
    }

    public void setAlphaRange(float start, float end) {
        this.mAlphaRange[0] = start;
        this.mAlphaRange[1] = end;
    }

    public void setBgAlphaRange(int start, int end) {
        this.mBgAlphaRange[0] = start;
        this.mBgAlphaRange[1] = end;
        this.mBgAlphaEnable = true;
    }

    public void setStartCorner(float corner) {
        this.mStartCorner = corner;
    }

    public void setEndCorner(float corner) {
        this.mEndCorner = corner;
    }

    public void updateParams(Rect endBound, long duration, Interpolator interpolator) {
        this.mDuration = duration;
        this.mInterpolator = interpolator;
        if (endBound == null) {
            this.mEndBound.set(new Rect());
        } else {
            updateParams();
        }
    }

    public void setEndBound(Rect endBound) {
        if (endBound == null) {
            this.mEndBound.set(new Rect());
        } else {
            this.mEndBound.set(endBound);
            updateParams();
        }
    }

    public void setPivot(int pivotX, int pivotY) {
        this.mPivotX = pivotX;
        this.mPivotY = pivotY;
        updateParams();
    }

    private void calculatePivotRatio() {
        if (this.mSource == null) {
            return;
        }
        int width = this.mSource.getWidth();
        int height = this.mSource.getHeight();
        if (useStartBound()) {
            width = this.mStartBound.width();
            height = this.mStartBound.height();
        }
        this.mPivotXRatio = width == 0 ? 0.0f : (this.mPivotX - this.mStartX) / width;
        this.mPivotYRatio = height != 0 ? (this.mPivotY - this.mStartY) / height : 0.0f;
    }

    public void setStartBound(Rect startBound) {
        if (startBound == null) {
            this.mStartBound.set(new Rect());
        } else {
            this.mStartBound.set(startBound);
            updateParams();
        }
    }

    private void updateParams() {
        if (useStartBound()) {
            this.mStartX = this.mStartBound.left;
            this.mStartY = this.mStartBound.top;
            this.mStartHeight = this.mStartBound.height();
            this.mStartWidth = this.mStartBound.width();
        } else if (this.mSource != null) {
            this.mStartX = (int) this.mSource.getTranslationX();
            this.mStartY = (int) this.mSource.getTranslationY();
            this.mStartWidth = this.mSource.getWidth();
            this.mStartHeight = this.mSource.getHeight();
        }
        calculatePivotRatio();
    }

    private boolean useStartBound() {
        return (this.mStartBound.height() == 0 && this.mStartBound.width() == 0) ? false : true;
    }

    public void setTarget(View target) {
        if (target == null) {
            return;
        }
        this.mSource = target;
        updateParams();
    }
}
