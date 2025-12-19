package com.android.server.wm;

import android.animation.Animator;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.proto.ProtoOutputStream;
import android.view.SurfaceControl;
import com.android.server.wm.SurfaceAnimator;
import com.android.server.wm.VivoFreeFormGestureAnimationController;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeFormAnimationAdapter implements AnimationAdapter {
    private static final String TAG = "VivoFreeFormAnimationAdapter";
    int mAnimType;
    SurfaceAnimator.OnAnimationFinishedCallback mGestureAnimFinishedCallback;
    SurfaceControl mGestureAnimLeash;
    final Object mLock = new Object();
    private final VivoFreeformGesturesPointerEventListener mPointerEventListener;
    private VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType mSubAnimType;
    private Animator mSubAnimator;
    private final SurfaceControl.Transaction mTransaction;

    public VivoFreeFormAnimationAdapter(VivoFreeformGesturesPointerEventListener listener, SurfaceControl.Transaction transaction) {
        this.mPointerEventListener = listener;
        this.mTransaction = transaction;
    }

    public boolean getShowWallpaper() {
        return false;
    }

    public void startAnimation(SurfaceControl animationLeash, SurfaceControl.Transaction t, int type, SurfaceAnimator.OnAnimationFinishedCallback finishCallback) {
        synchronized (this.mLock) {
            VSlog.d(TAG, "startAnimation");
            this.mPointerEventListener.setDragResizeAnimStatus(true);
            this.mGestureAnimLeash = animationLeash;
            this.mGestureAnimFinishedCallback = finishCallback;
            this.mAnimType = type;
        }
    }

    public void onFreeFormGestureAnimationFinished() {
        synchronized (this.mLock) {
            VSlog.d(TAG, "onFreeFormGestureAnimationFinished");
            SurfaceAnimator.OnAnimationFinishedCallback onAnimationFinishedCallback = this.mGestureAnimFinishedCallback;
            this.mGestureAnimFinishedCallback = null;
            if (onAnimationFinishedCallback != null) {
                onAnimationFinishedCallback.onAnimationFinished(this.mAnimType, this);
                this.mGestureAnimLeash = null;
                this.mAnimType = 0;
                this.mSubAnimType = null;
                this.mSubAnimator = null;
            }
            this.mPointerEventListener.setDragResizeAnimStatus(false);
        }
    }

    public void onAnimationCancelled(SurfaceControl animationLeash) {
        VSlog.d(TAG, "onAnimationCancelled");
        onFreeFormGestureAnimationFinished();
        SurfaceControl sc = this.mPointerEventListener.getScaleIndicatorSurfaceControl();
        if (sc != null && sc.isValid() && this.mTransaction != null) {
            Rect rect = this.mPointerEventListener.getScaleRealtimeRect();
            float scale = rect.width() / this.mPointerEventListener.mBound.width();
            this.mTransaction.setMatrix(sc, scale, 0.0f, 0.0f, scale).setPosition(sc, rect.left - this.mPointerEventListener.mScaledBound.left, 0.0f);
        }
    }

    public long getDurationHint() {
        return 0L;
    }

    public long getStatusBarTransitionsStartTime() {
        return SystemClock.uptimeMillis();
    }

    public void dump(PrintWriter pw, String prefix) {
    }

    public void dumpDebug(ProtoOutputStream proto) {
    }

    public void updateSubAnimType(VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType subAnimType, Animator subAnimator) {
        this.mSubAnimType = subAnimType;
        this.mSubAnimator = subAnimator;
    }

    public VivoFreeFormGestureAnimationController.FreeFormGestureSubAnimType getSubAnimType() {
        return this.mSubAnimType;
    }

    public Animator getSubAnimator() {
        return this.mSubAnimator;
    }
}
