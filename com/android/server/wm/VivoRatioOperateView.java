package com.android.server.wm;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import com.android.server.policy.IVivoRatioControllerUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoRatioOperateView extends ImageView {
    private final String TAG;
    ObjectAnimator animatorHalfD;
    ObjectAnimator animatorHalfU;
    private VivoWmsFoldUiUtil mController;
    private int mType;
    private IVivoRatioControllerUtils mVivoRatioControllerUtils;
    public static int BOTH = 0;
    public static int LEFT = 1;
    public static int RIGHT = 2;
    private static final Interpolator POS_VIEW_INTERPOLATOR = new PathInterpolator(0.25f, 0.45f, 0.3f, 1.0f);

    public VivoRatioOperateView(Context context) {
        this(context, null);
    }

    public VivoRatioOperateView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.TAG = "VivoRatioOperateView";
        this.mType = -1;
        this.animatorHalfD = ObjectAnimator.ofFloat(this, "alpha", 0.5f, 0.15f);
        this.animatorHalfD.setDuration(200L);
        this.animatorHalfD.setInterpolator(POS_VIEW_INTERPOLATOR);
        this.animatorHalfU = ObjectAnimator.ofFloat(this, "alpha", 0.5f, 1.0f);
        this.animatorHalfU.setDuration(200L);
        this.animatorHalfU.setInterpolator(POS_VIEW_INTERPOLATOR);
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == 0) {
            this.animatorHalfD.start();
            return false;
        }
        if (event.getAction() == 1) {
            VSlog.i("VivoRatioOperateView", "onClick mType=" + this.mType);
            this.animatorHalfU.start();
            if (this.mType == LEFT && this.mController != null) {
                this.mController.moveToLeft();
                return false;
            }
            if (this.mType == RIGHT && this.mController != null) {
                this.mController.moveToRight();
                return false;
            }
            return false;
        }
        return false;
    }

    public int getPosPolicy() {
        return this.mType;
    }

    public void setPosPolicy(int type) {
        this.mType = type;
    }

    public void setController(VivoWmsFoldUiUtil controller) {
        this.mController = controller;
    }
}
