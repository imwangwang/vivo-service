package com.android.server.wm;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.RemoteException;
import android.util.MathUtils;
import android.view.IRemoteAnimationFinishedCallback;
import android.view.IRemoteAnimationRunner;
import android.view.RemoteAnimationTarget;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.SurfaceSession;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CardAnimationRunner extends IRemoteAnimationRunner.Stub {
    private final String TAG;
    private boolean isSurfaceAnimCanceled;
    private float[] mAlphaRange;
    private boolean mAnimationFinished;
    private ValueAnimator mAnimator;
    private RemoteAnimationTarget mApp;
    private RemoteAnimationTarget[] mApps;
    private boolean mBgAlphaEnable;
    private int[] mBgAlphaRange;
    private Callback mCallBack;
    private SurfaceControl mCardSurfaceControl;
    private float mCornerRadius;
    private long mDuration;
    private Rect mEndBounds;
    private boolean mFinishWhenAnimEnd;
    private IRemoteAnimationFinishedCallback mFinishedCallback;
    private Handler mHandler;
    private int mHeight;
    private Interpolator mInterpolator;
    private boolean mIsFreeformAnim;
    Object mLock;
    private Matrix mMatrix;
    private View mSource;
    private int mStartX;
    private int mStartY;
    private float[] mTmpValues;
    SurfaceControl.Transaction mTransaction;
    private int mWidth;

    public interface Callback {
        void onFinishAnim();
    }

    public void setFreeformAnim(boolean isFreeformAnim) {
        this.mIsFreeformAnim = isFreeformAnim;
    }

    public CardAnimationRunner(View source, Rect endBounds, long duration) {
        this(source, endBounds, duration, null);
    }

    public void setFinishWhenAnimEnd(boolean finishWhenAnimEnd) {
        this.mFinishWhenAnimEnd = finishWhenAnimEnd;
    }

    public void setCallBack(Callback callBack) {
        this.mCallBack = callBack;
    }

    public void setCornerRadius(float corner) {
        this.mCornerRadius = corner;
    }

    public CardAnimationRunner(View source, Rect endBounds, long duration, Interpolator interpolator) {
        this.TAG = "CardAnimationRunner";
        this.mTmpValues = new float[9];
        this.isSurfaceAnimCanceled = false;
        this.mCornerRadius = 0.0f;
        this.mLock = new Object();
        this.mAnimationFinished = false;
        this.mFinishWhenAnimEnd = false;
        this.mEndBounds = new Rect();
        this.mIsFreeformAnim = false;
        this.mAlphaRange = new float[]{0.0f, 1.0f};
        this.mBgAlphaRange = new int[]{255, 255};
        this.mBgAlphaEnable = false;
        this.mHandler = new Handler();
        this.mSource = source;
        this.mDuration = duration;
        this.mInterpolator = interpolator;
        this.mEndBounds.set(endBounds);
        int[] pts = new int[2];
        source.getLocationOnScreen(pts);
        this.mStartX = pts[0];
        this.mStartY = pts[1];
        this.mWidth = source.getWidth();
        this.mHeight = source.getHeight();
        this.mMatrix = new Matrix();
        this.mTransaction = new SurfaceControl.Transaction();
        initAnimator();
        this.mAnimator.start();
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

    public void setEndBounds(Rect endBounds) {
        this.mEndBounds.set(endBounds);
    }

    public void onAnimationStart(int transit, RemoteAnimationTarget[] apps, RemoteAnimationTarget[] wallpapers, RemoteAnimationTarget[] nonApps, IRemoteAnimationFinishedCallback finishedCallback) throws RemoteException {
        if (apps != null && apps.length > 0) {
            this.mApps = apps;
            if (apps.length == 1) {
                this.mApp = apps[0];
            } else if (this.mIsFreeformAnim && apps[0] != null) {
                this.mApp = apps[0];
            } else if (apps.length > 1 && apps[1] != null) {
                this.mApp = apps[1];
            }
            this.mFinishedCallback = finishedCallback;
        }
        if (this.mApp == null && this.mFinishedCallback != null) {
            this.mFinishedCallback.onAnimationFinished();
        }
        if (this.mAnimationFinished) {
            animationFinished();
        } else {
            this.isSurfaceAnimCanceled = false;
        }
    }

    public void onAnimationCancelled() throws RemoteException {
        this.isSurfaceAnimCanceled = true;
        if (this.mFinishedCallback != null) {
            this.mFinishedCallback.onAnimationFinished();
        }
    }

    private void initCardSurface() {
        if (this.mApp == null || this.mCardSurfaceControl != null || this.mAnimationFinished) {
            return;
        }
        if (this.mCardSurfaceControl == null) {
            SurfaceSession session = new SurfaceSession();
            this.mCardSurfaceControl = new SurfaceControl.Builder(session).setName("CardAnimationRunner Card").setParent(this.mApp.leash).setBufferSize(this.mEndBounds.width(), this.mEndBounds.height()).setFormat(-3).setCallsite("CardAnimationRunner.initCardSurface").build();
        }
        VSlog.d("CardAnimationRunner", "mCardSurfaceControl=" + this.mCardSurfaceControl);
        this.mTransaction.setLayer(this.mCardSurfaceControl, Integer.MAX_VALUE);
        this.mTransaction.setWindowCrop(this.mCardSurfaceControl, new Rect(0, 0, this.mEndBounds.width(), this.mEndBounds.height()));
        this.mTransaction.apply();
        redrawCardView();
        this.mSource.setVisibility(4);
    }

    private void redrawCardView() {
        if (this.mCardSurfaceControl == null) {
            return;
        }
        this.mEndBounds.width();
        this.mEndBounds.height();
        Surface surface = new Surface();
        surface.copyFrom(this.mCardSurfaceControl);
        Canvas canvas = null;
        try {
            try {
                canvas = surface.lockCanvas(new Rect(0, 0, this.mCardSurfaceControl.getWidth(), this.mCardSurfaceControl.getHeight()));
                new Paint(1);
                Bitmap bitmap = VivoMultiWindowSwitcherUtil.getBitmapFromView(this.mSource);
                BitmapDrawable drawable = new BitmapDrawable(bitmap);
                drawable.setBounds(this.mEndBounds);
                drawable.draw(canvas);
            } catch (Exception e) {
                e.printStackTrace();
                if (canvas != null) {
                }
            }
            if (canvas != null) {
                surface.unlockCanvasAndPost(canvas);
            }
        } catch (Throwable th) {
            if (canvas != null) {
                surface.unlockCanvasAndPost(canvas);
            }
            throw th;
        }
    }

    private void updateCardAlpha(float alpha) {
        if (this.mCardSurfaceControl == null) {
            return;
        }
        if (alpha <= 0.001f) {
            this.mTransaction.hide(this.mCardSurfaceControl);
        } else {
            this.mTransaction.setAlpha(this.mCardSurfaceControl, alpha);
            this.mTransaction.show(this.mCardSurfaceControl);
            redrawCardView();
        }
        this.mTransaction.apply();
    }

    private void initAnimator() {
        this.mAnimator = ValueAnimator.ofFloat(0.0f, 1.0f);
        this.mAnimator.setDuration(this.mDuration);
        this.mAnimator.setInterpolator(this.mInterpolator);
        float fWidth = this.mWidth / this.mEndBounds.width();
        float fHeight = this.mHeight / this.mEndBounds.height();
        this.mAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.wm.CardAnimationRunner$$ExternalSyntheticLambda1
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                this.f$0.lambda$initAnimator$1(valueAnimator);
            }
        });
        this.mAnimator.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.wm.CardAnimationRunner.1
            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animation) {
                CardAnimationRunner.this.mAnimationFinished = true;
                if (CardAnimationRunner.this.mApp == null && !CardAnimationRunner.this.mFinishWhenAnimEnd) {
                    return;
                }
                CardAnimationRunner.this.animationFinished();
            }

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationStart(Animator animation) {
                super.onAnimationStart(animation);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$initAnimator$1(ValueAnimator anim) {
        float centerPointX;
        float centerPointY;
        float fraction = anim.getAnimatedFraction();
        float alpha = MathUtils.lerp(this.mAlphaRange[0], this.mAlphaRange[1], fraction);
        float x = MathUtils.lerp(this.mStartX, this.mEndBounds.left, fraction);
        float y = MathUtils.lerp(this.mStartY, this.mEndBounds.top, fraction);
        float width = MathUtils.lerp(this.mWidth, this.mEndBounds.width(), fraction);
        float height = MathUtils.lerp(this.mHeight, this.mEndBounds.height(), fraction);
        if (this.mApp == null || this.isSurfaceAnimCanceled) {
            ViewGroup.LayoutParams params = this.mSource.getLayoutParams();
            int bgAlpha = ((int) ((this.mBgAlphaRange[1] - this.mBgAlphaRange[0]) * fraction)) + this.mBgAlphaRange[0];
            if (this.mBgAlphaEnable) {
                Drawable drawable = this.mSource.getBackground();
                if (drawable instanceof GradientDrawable) {
                    ((GradientDrawable) drawable).setColor(Color.argb(bgAlpha, 255, 255, 255));
                }
            }
            this.mSource.setTranslationX(x);
            this.mSource.setTranslationY(y);
            params.width = (int) width;
            params.height = (int) height;
            if (this.mHandler != null) {
                this.mHandler.post(new Runnable() { // from class: com.android.server.wm.CardAnimationRunner$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$initAnimator$0();
                    }
                });
                return;
            } else {
                this.mSource.requestLayout();
                return;
            }
        }
        synchronized (this.mLock) {
            if (this.mSource.getVisibility() == 0) {
                this.mSource.setVisibility(4);
            }
            initCardSurface();
            float centerPointX2 = (width / 2.0f) + x;
            float centerPointY2 = (height / 2.0f) + y;
            float fWidth = (this.mEndBounds.width() / 2.0f) + centerPointX2;
            float fHeight = (this.mEndBounds.height() / 2.0f) + centerPointY2;
            float targetScaleX = this.mEndBounds.width() == 0 ? 0.0f : width / this.mEndBounds.width();
            float targetScaleY = this.mEndBounds.height() == 0 ? 0.0f : height / this.mEndBounds.height();
            this.mMatrix.reset();
            if (this.mIsFreeformAnim) {
                this.mMatrix.setTranslate(x, y);
                centerPointX = x;
                centerPointY = y;
            } else {
                this.mMatrix.setTranslate(x, y);
                this.mTransaction.setPosition(this.mApp.leash, x, y);
                centerPointX = x;
                centerPointY = y;
            }
            this.mMatrix.postScale(targetScaleX, targetScaleY, centerPointX, centerPointY);
            this.mTransaction.setMatrix(this.mApp.leash, this.mMatrix, this.mTmpValues);
            this.mTransaction.setAlpha(this.mCardSurfaceControl, alpha);
            this.mTransaction.show(this.mCardSurfaceControl);
            if (this.mCornerRadius != 0.0f) {
                this.mTransaction.setCornerRadius(this.mApp.leash, this.mCornerRadius);
            }
            this.mTransaction.setVisibility(this.mApp.leash, true);
            this.mTransaction.setAlpha(this.mApp.leash, 1.0f);
            this.mTransaction.apply();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$initAnimator$0() {
        this.mSource.requestLayout();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void animationFinished() {
        if (this.mCallBack != null) {
            this.mCallBack.onFinishAnim();
        }
        if (this.mApp == null) {
            return;
        }
        synchronized (this.mLock) {
            try {
                if (!this.isSurfaceAnimCanceled) {
                    this.mFinishedCallback.onAnimationFinished();
                }
                if (this.mCardSurfaceControl != null) {
                    this.mTransaction.remove(this.mCardSurfaceControl);
                    this.mTransaction.apply();
                    this.mCardSurfaceControl = null;
                }
                this.mTransaction.close();
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        for (RemoteAnimationTarget app : this.mApps) {
            app.leash.release();
        }
    }
}
