package com.android.server.gamemodeIndicator;

import android.graphics.drawable.Drawable;
import android.view.View;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class Indicator {
    public static final int DIRECTION_HORIZONTAL = 0;
    public static final int DIRECTION_VERTICAL = 1;
    public static final int MASK_ALPHA = 255;
    public static final float NORMAL_DIM_ALPHA = 0.2f;
    public static final float NORMAL_LIGHT_ALPHA = 0.5f;
    private static final String TAG = "Indicator";
    private Drawable[] mDrawable;
    private IndicatorImageView mImageView;
    private boolean mIsBlankStyle;
    protected String mKey;
    private float mOffset;
    private int mRotation;
    private boolean mVisible;
    public static float FULL_SCREEN_DIM_ALPHA = 0.8f;
    public static float NORMAL_SHALLOW_ALPHA = 0.3f;
    public static float FULL_SCREEN_ALPHA = 1.0f;
    public static float INVISIBLE_ALPHA = 0.0f;
    private float mAlpha = NORMAL_SHALLOW_ALPHA;
    private int mState = 0;

    public Indicator(Drawable[] drawable) {
        this.mDrawable = drawable;
    }

    void refreshDrawables(Drawable[] drawable) {
        this.mDrawable = drawable;
        if (this.mImageView != null) {
            this.mImageView.initDrawables(this.mDrawable);
        }
    }

    void setView(IndicatorImageView view) {
        this.mImageView = view;
        if (this.mImageView != null) {
            this.mImageView.initDrawables(this.mDrawable);
            this.mImageView.setImageDrawable();
            setAlpha(this.mAlpha);
        }
    }

    View getParent() {
        if (this.mImageView != null) {
            return (View) this.mImageView.getParent();
        }
        return null;
    }

    void setOffset(float offset) {
        this.mOffset = offset;
        applyTranslation(this.mImageView, this.mOffset);
    }

    void setParentOffset(float offset) {
        if (this.mImageView != null) {
            applyTranslation(this.mImageView, offset);
        }
    }

    private void applyTranslation(View target, float offset) {
        if (target != null) {
            target.setTranslationY(offset);
            int[] location = new int[2];
            target.getLocationOnScreen(location);
            int i = location[0];
            int i2 = location[1];
        }
    }

    void resetOffset() {
        setOffset(0.0f);
        setParentOffset(0.0f);
    }

    public void setAlpha(float alpha) {
        this.mAlpha = alpha;
        if (this.mImageView != null) {
            this.mImageView.setImageAlpha((int) (255.0f * alpha));
            setVisibility(alpha > 0.0f);
        }
    }

    float getAlpha() {
        return this.mAlpha;
    }

    public void setVisibility(boolean visible) {
        if (this.mVisible != visible) {
            this.mVisible = visible;
            VSlog.d(TAG, "gamemode indicator setVisibility: " + visible);
            this.mImageView.setVisibility(visible ? 0 : 4);
        }
    }

    void resetAlpha() {
        VSlog.d(TAG, "resetAlpha: state = " + this.mState);
        float alpha = NORMAL_SHALLOW_ALPHA;
        setAlpha(alpha);
    }

    public boolean isVisible() {
        return this.mImageView != null && this.mImageView.getParent() != null && (this.mImageView.getParent() instanceof View) && this.mImageView.getVisibility() == 0 && this.mAlpha > 0.0f && ((View) this.mImageView.getParent()).getVisibility() == 0;
    }

    public IndicatorImageView getImageView() {
        return this.mImageView;
    }
}
