package com.android.server.wm;

import android.animation.Animator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.PointF;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.drawable.Drawable;
import android.os.Debug;
import android.os.IBinder;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DragCornerHint {
    private static final String ANIMATED_PROPERTY_ALPHA = "alpha";
    private static final String ANIMATED_PROPERTY_SCALE = "scale";
    private static final String ANIMATED_PROPERTY_X = "x";
    private static final String ANIMATED_PROPERTY_Y = "y";
    public static final int HINT_DURATION = 100;
    public static final int OFF_DP = 1;
    public static final int PIC_DP = 18;
    private static final int RETURN_DURATION = 300;
    public static final int TX_SIZE = 12;
    ValueAnimator alphaInAnimator;
    ValueAnimator alphaOutAnimator;
    float hintOriginalX;
    float hintOriginalY;
    private DisplayContent mDisplayContent;
    final int mDragItemCount;
    private VivoDragStateImpl mDragState;
    int mIndHeightPx;
    private final int mIndTextSize;
    int mIndWidthPx;
    private final int mIndexBgArc;
    private final int mIndexBgColor;
    private final int mIndexBgPaddingLeft;
    private final int mIndexBgPaddingTop;
    private IBinder mLocalWin;
    private WindowManagerService mService;
    SurfaceControl mSurfaceControl;
    float offSetToCenter;
    public PointF originP;
    public int picPix;
    ValueAnimator returnAnimator;
    private static String TAG = "DragCornerHint";
    private static final Interpolator HINT_APPEAR_INTERPOLATOR = new PathInterpolator(0.33f, 0.0f, 0.67f, 1.0f);
    private static final Interpolator RETURN_INTERPOLATOR = new PathInterpolator(0.05f, 0.0f, 0.0f, 1.0f);
    static int TYPE_NUM = 1;
    static int TYPE_NOACCEPT = 2;
    static int TYPE_SHARE = 3;
    static int TYPE_SHOP = 4;
    private Surface mIndSurface = new Surface();
    boolean bEnableAttach = true;
    boolean mShown = false;
    private Object mSurfaceLock = new Object();
    int HINT_RDURATION = 290;
    float returnAnimatedScale = 0.2f;
    float returnNewAnimScale = 0.5f;
    int hintType = 0;
    private SurfaceControl.Transaction mTransaction = new SurfaceControl.Transaction();

    public DragCornerHint(DisplayContent displayContent, WindowManagerService service, VivoDragStateImpl dragState, IBinder localWin, int count) {
        this.mIndHeightPx = 0;
        this.mIndWidthPx = 0;
        this.mDisplayContent = displayContent;
        this.mService = service;
        this.mDragState = dragState;
        this.mLocalWin = localWin;
        this.mIndWidthPx = this.mService.mContext.getResources().getDimensionPixelSize(51119290);
        this.mDragItemCount = count;
        this.mIndHeightPx = this.mService.mContext.getResources().getDimensionPixelSize(51119289);
        this.mIndexBgPaddingTop = this.mService.mContext.getResources().getDimensionPixelSize(51119266);
        this.mIndexBgPaddingLeft = this.mService.mContext.getResources().getDimensionPixelSize(51119265);
        this.mIndexBgArc = this.mService.mContext.getResources().getDimensionPixelSize(51119264);
        this.mIndexBgColor = Color.parseColor(this.mDragState.isNight ? "#2785FF" : "#0F77FF");
        this.picPix = dp2px(18.0f);
        this.mIndTextSize = dp2px(12.0f);
        this.offSetToCenter = dp2px(1.0f);
    }

    Point getDragIndexPoint() {
        return new Point(this.mIndWidthPx, this.mIndHeightPx);
    }

    boolean setupSurfaceAndShow(float x, float y, int layer) {
        return setupSurfaceAndShow(this.mIndWidthPx, this.mIndHeightPx, x, y, layer);
    }

    boolean setupSurfaceAndShow(int w, int h, float x, float y, int layer) {
        return setupSurfaceAndShow(w, h, x, y, layer, true);
    }

    /* JADX WARN: Removed duplicated region for block: B:45:0x0140 A[DONT_GENERATE] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    boolean setupSurfaceAndShow(int r7, int r8, float r9, float r10, int r11, boolean r12) {
        /*
            Method dump skipped, instructions count: 431
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.DragCornerHint.setupSurfaceAndShow(int, int, float, float, int, boolean):boolean");
    }

    void hide() {
        hide(null);
    }

    void hide(String reason) {
        if (this.mSurfaceControl != null && this.mShown && this.alphaOutAnimator == null) {
            VSlog.i(TAG, "DragCornerHint hide reason=" + reason + " callers=" + Debug.getCallers(5));
            createHintOutAnimator();
        }
    }

    void show() {
        if (this.mSurfaceControl != null) {
            if (!this.mShown || (this.alphaOutAnimator != null && this.mShown)) {
                VSlog.i(TAG, "DragCornerHint show. alphaOutAnimator!=null=" + (this.alphaOutAnimator != null) + " callers=" + Debug.getCallers(5));
                if (this.alphaOutAnimator != null && this.mShown) {
                    this.alphaOutAnimator.end();
                    VSlog.i(TAG, "DragCornerHint show. alphaOutAnimator=" + this.alphaOutAnimator);
                }
                this.mTransaction.show(this.mSurfaceControl);
                this.mTransaction.apply();
                this.mShown = true;
                createHintInAnimator();
            }
        }
    }

    void hideSurface(SurfaceControl.Transaction transaction) {
        if (this.mSurfaceControl != null && this.mShown) {
            transaction.hide(this.mSurfaceControl);
            transaction.apply();
            this.mShown = false;
        }
    }

    void destroySurface(SurfaceControl.Transaction transaction) {
        VSlog.i(TAG, "DragCornerHint destroySurface. indSurface: " + this.mIndSurface + ", mSurfaceControl:" + this.mSurfaceControl + " " + Debug.getCallers(5));
        if (this.mIndSurface != null) {
            this.mIndSurface.release();
            this.mIndSurface = null;
        }
        if (this.mSurfaceControl != null) {
            transaction.hide(this.mSurfaceControl);
            transaction.remove(this.mSurfaceControl);
            transaction.apply();
        }
        this.mSurfaceControl = null;
    }

    int getTypeCountForHint(SurfaceControl.Transaction transaction, float x, float y) {
        if (x != 0.0f && y != 0.0f) {
            return this.mDragItemCount;
        }
        return 0;
    }

    void setPositionInTransaction(SurfaceControl.Transaction transaction, float x, float y) {
        if (this.mIndSurface != null && this.mIndSurface.isValid() && this.mSurfaceControl != null && transaction != null) {
            transaction.setPosition(this.mSurfaceControl, x, y).apply();
        }
    }

    private SurfaceControl creatIndDrawSurface(int w, int h, int layer) {
        SurfaceControl ctrl = null;
        try {
            ctrl = this.mDisplayContent.makeOverlay().setName("dragInd").setBufferSize(w, h).setFormat(-3).build();
            this.mDisplayContent.getPendingTransaction().setLayer(ctrl, layer);
            this.mDisplayContent.getPendingTransaction().setAlpha(ctrl, 1.0f);
            this.mIndSurface.copyFrom(ctrl);
            return ctrl;
        } catch (Surface.OutOfResourcesException e) {
            e.printStackTrace();
            return ctrl;
        }
    }

    private Drawable getOneItemDrawable() {
        try {
            Drawable drawable = this.mDragState.isNight ? this.mService.mContext.getDrawable(50465868) : this.mService.mContext.getDrawable(50465867);
            return drawable;
        } catch (Resources.NotFoundException e) {
            VSlog.w(TAG, "DragCornerHint do not found one item drawable " + e);
            return null;
        }
    }

    private Drawable getNoAcceptDrawable() {
        try {
            Drawable drawable = this.mService.mContext.getDrawable(50465865);
            return drawable;
        } catch (Resources.NotFoundException e) {
            VSlog.w(TAG, "DragCornerHint do not found NoAccept drawable " + e);
            return null;
        }
    }

    private Drawable getShareDrawable() {
        try {
            Drawable drawable = this.mDragState.isNight ? this.mService.mContext.getDrawable(50465871) : this.mService.mContext.getDrawable(50465870);
            return drawable;
        } catch (Resources.NotFoundException e) {
            VSlog.w(TAG, "DragCornerHint do not found Share drawable " + e);
            return null;
        }
    }

    private Drawable getShopDrawable() {
        try {
            Drawable drawable = this.mDragState.isNight ? this.mService.mContext.getDrawable(50465868) : this.mService.mContext.getDrawable(50465867);
            return drawable;
        } catch (Resources.NotFoundException e) {
            VSlog.w(TAG, "DragCornerHint do not found shop drawable " + e);
            return null;
        }
    }

    void updateIndContent(int type) throws Surface.OutOfResourcesException, IllegalArgumentException {
        Drawable drawable;
        String tagText;
        if (this.mIndSurface == null || !this.mIndSurface.isValid() || this.mSurfaceControl == null) {
            VSlog.i(TAG, "DragCornerHint updateIndContent return. mIndSurface=" + this.mIndSurface + " mSurfaceControl=" + this.mSurfaceControl);
            return;
        }
        Canvas canvas = null;
        try {
            canvas = this.mIndSurface.lockCanvas(null);
        } catch (Surface.OutOfResourcesException | IllegalArgumentException e) {
            VSlog.w(TAG, " DragCornerHint exception " + e);
        }
        if (canvas == null) {
            VSlog.w(TAG, "surface draw DragCornerHint canvas is null");
            return;
        }
        Paint p = new Paint();
        canvas.drawColor(0);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        canvas.drawPaint(p);
        if (type == TYPE_NUM) {
            VSlog.i(TAG, "DragCornerHint updateIndContent TYPE_NUM. callers=" + Debug.getCallers(7));
            if (this.mDragItemCount <= 1) {
                p.reset();
                Drawable oneItemDrawable = getOneItemDrawable();
                if (oneItemDrawable != null) {
                    oneItemDrawable.setBounds((this.mIndWidthPx - this.picPix) / 2, (this.mIndHeightPx - this.picPix) / 2, canvas.getWidth() - ((this.mIndWidthPx - this.picPix) / 2), canvas.getHeight() - ((this.mIndHeightPx - this.picPix) / 2));
                    oneItemDrawable.draw(canvas);
                }
                VSlog.i(TAG, "DragCornerHint updateIndContent TYPE_ONENUM");
            } else {
                p.reset();
                if (!this.mDragState.mDragState.inDragWin) {
                    tagText = "+" + String.valueOf(this.mDragItemCount);
                } else {
                    tagText = String.valueOf(this.mDragItemCount);
                }
                p.setTextSize(this.mIndTextSize);
                Paint.FontMetrics fontMetrics = p.getFontMetrics();
                float fontS = p.getTextSize();
                float offsetX = (canvas.getWidth() - p.measureText(tagText)) / 2.0f;
                float offsetY = (canvas.getHeight() / 2.0f) + (Math.abs(fontMetrics.ascent + fontMetrics.descent) / 2.0f);
                p.setAntiAlias(true);
                p.setColor(this.mIndexBgColor);
                VSlog.i(TAG, "DragCornerHint updateIndContent TYPE_MORENUM. offsetX=" + offsetX + " mIndexBgPaddingLeft=" + this.mIndexBgPaddingLeft + " mIndexBgPaddingTop=" + this.mIndexBgPaddingTop + " canvaWidth()=" + canvas.getWidth() + " canvaHeight()=" + canvas.getHeight() + " mIndexBgArc=" + this.mIndexBgArc + " inDragWin=" + this.mDragState.mDragState.inDragWin + " fontMetrics=" + fontMetrics + " fontS=" + fontS);
                canvas.drawRoundRect(offsetX - this.mIndexBgPaddingLeft, this.mIndexBgPaddingTop, (canvas.getWidth() - offsetX) + this.mIndexBgPaddingLeft, canvas.getHeight() - this.mIndexBgPaddingTop, this.mIndexBgArc, this.mIndexBgArc, p);
                p.setColor(-1);
                canvas.drawText(tagText, offsetX, offsetY, p);
            }
        } else {
            VSlog.i(TAG, "DragCornerHint updateIndContent TYPE_NOAC. mCanShare=" + this.mDragState.mCanShare + " mShareCode=" + this.mDragState.mShareCode + " callers" + Debug.getCallers(7));
            p.reset();
            if (this.mDragState.mCanShare && !this.mService.mDragDropController.isNetPicNotSuccess() && 10200 == this.mDragState.mShareCode) {
                drawable = getShareDrawable();
            } else if (this.mDragState.mCanShare && !this.mService.mDragDropController.isNetPicNotSuccess() && (10100 == this.mDragState.mShareCode || 10203 == this.mDragState.mShareCode)) {
                drawable = getShopDrawable();
            } else {
                drawable = getNoAcceptDrawable();
            }
            if (drawable != null) {
                drawable.setBounds((this.mIndWidthPx - this.picPix) / 2, (this.mIndHeightPx - this.picPix) / 2, canvas.getWidth() - ((this.mIndWidthPx - this.picPix) / 2), canvas.getHeight() - ((this.mIndHeightPx - this.picPix) / 2));
                drawable.draw(canvas);
            }
        }
        this.hintType = type;
        this.mIndSurface.unlockCanvasAndPost(canvas);
    }

    boolean isAttachEnable() {
        return this.bEnableAttach;
    }

    private int dp2px(float dp) {
        return (int) Math.ceil(this.mService.mContext.getResources().getDisplayMetrics().density * dp);
    }

    void disableAttach() {
        this.bEnableAttach = false;
        VSlog.i(TAG, "drag state disable attach.");
    }

    private class AnimationListener implements ValueAnimator.AnimatorUpdateListener, Animator.AnimatorListener {
        private AnimationListener() {
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator animation) {
            try {
                SurfaceControl.Transaction transaction = (SurfaceControl.Transaction) DragCornerHint.this.mService.mTransactionFactory.get();
                try {
                    if (DragCornerHint.this.mSurfaceControl != null) {
                        transaction.setAlpha(DragCornerHint.this.mSurfaceControl, ((Float) animation.getAnimatedValue(DragCornerHint.ANIMATED_PROPERTY_ALPHA)).floatValue());
                        transaction.apply();
                    }
                    if (transaction != null) {
                        transaction.close();
                    }
                } finally {
                }
            } catch (Exception e) {
                VSlog.e(DragCornerHint.TAG, "hintInAnim exce. " + e.getMessage());
                if (DragCornerHint.this.alphaInAnimator != null) {
                    DragCornerHint.this.alphaInAnimator.end();
                }
            }
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationRepeat(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            VSlog.d(DragCornerHint.TAG, "hintIn onAnimationEnd.");
            DragCornerHint.this.alphaInAnimator = null;
        }
    }

    private class AnimationHideListener implements ValueAnimator.AnimatorUpdateListener, Animator.AnimatorListener {
        private AnimationHideListener() {
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator animation) {
            try {
                SurfaceControl.Transaction transaction = (SurfaceControl.Transaction) DragCornerHint.this.mService.mTransactionFactory.get();
                try {
                    if (DragCornerHint.this.mSurfaceControl != null) {
                        transaction.setAlpha(DragCornerHint.this.mSurfaceControl, ((Float) animation.getAnimatedValue(DragCornerHint.ANIMATED_PROPERTY_ALPHA)).floatValue());
                        transaction.apply();
                    }
                    if (transaction != null) {
                        transaction.close();
                    }
                } finally {
                }
            } catch (Exception e) {
                VSlog.e(DragCornerHint.TAG, "hintOutAnim exce. " + e.getMessage());
                if (DragCornerHint.this.alphaOutAnimator != null) {
                    DragCornerHint.this.alphaOutAnimator.end();
                }
            }
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationRepeat(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            try {
                VSlog.d(DragCornerHint.TAG, "hide onAnimationEnd.");
                if (DragCornerHint.this.alphaOutAnimator != null) {
                    DragCornerHint.this.hideSurface(DragCornerHint.this.mTransaction);
                }
                DragCornerHint.this.alphaOutAnimator = null;
            } catch (Exception e) {
                VSlog.d(DragCornerHint.TAG, "hide onAnimationEnd. e:", e);
            }
        }
    }

    void createHintInAnimator() {
        if (this.mSurfaceControl != null) {
            VSlog.i(TAG, "createHintInAnimator before start. callers=" + Debug.getCallers(5));
            this.mService.mAnimationHandler.post(new Runnable() { // from class: com.android.server.wm.DragCornerHint.1
                @Override // java.lang.Runnable
                public void run() {
                    DragCornerHint.this.alphaInAnimator = ValueAnimator.ofPropertyValuesHolder(PropertyValuesHolder.ofFloat(DragCornerHint.ANIMATED_PROPERTY_ALPHA, 0.0f, 0.9f));
                    DragCornerHint.this.alphaInAnimator.setDuration(100L);
                    DragCornerHint.this.alphaInAnimator.setInterpolator(DragCornerHint.HINT_APPEAR_INTERPOLATOR);
                    if (DragCornerHint.this.mDragState.inAnimator != null) {
                        DragCornerHint.this.mDragState.inAnimator.end();
                    }
                    AnimationListener listener = new AnimationListener();
                    DragCornerHint.this.alphaInAnimator.addListener(listener);
                    DragCornerHint.this.alphaInAnimator.addUpdateListener(listener);
                    VSlog.i(DragCornerHint.TAG, "createHintInAnimator come in");
                    DragCornerHint.this.alphaInAnimator.start();
                }
            });
        }
    }

    void createHintOutAnimator() {
        if (this.mSurfaceControl != null) {
            VSlog.i(TAG, "createHintOutAnimator before start. callers=" + Debug.getCallers(5));
            this.mService.mAnimationHandler.post(new Runnable() { // from class: com.android.server.wm.DragCornerHint.2
                @Override // java.lang.Runnable
                public void run() {
                    DragCornerHint.this.alphaOutAnimator = ValueAnimator.ofPropertyValuesHolder(PropertyValuesHolder.ofFloat(DragCornerHint.ANIMATED_PROPERTY_ALPHA, 0.9f, 0.0f));
                    DragCornerHint.this.alphaOutAnimator.setDuration(100L);
                    DragCornerHint.this.alphaOutAnimator.setInterpolator(DragCornerHint.HINT_APPEAR_INTERPOLATOR);
                    AnimationHideListener listener = new AnimationHideListener();
                    DragCornerHint.this.alphaOutAnimator.addListener(listener);
                    DragCornerHint.this.alphaOutAnimator.addUpdateListener(listener);
                    VSlog.i(DragCornerHint.TAG, "createHintOutAnimator come in");
                    DragCornerHint.this.alphaOutAnimator.start();
                }
            });
        }
    }

    class AnimationReturnListener implements ValueAnimator.AnimatorUpdateListener, Animator.AnimatorListener {
        AnimationReturnListener() {
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator animation) {
            try {
                SurfaceControl.Transaction transaction = (SurfaceControl.Transaction) DragCornerHint.this.mService.mTransactionFactory.get();
                try {
                    transaction.setPosition(DragCornerHint.this.mSurfaceControl, ((Float) animation.getAnimatedValue(DragCornerHint.ANIMATED_PROPERTY_X)).floatValue(), ((Float) animation.getAnimatedValue(DragCornerHint.ANIMATED_PROPERTY_Y)).floatValue());
                    transaction.setAlpha(DragCornerHint.this.mSurfaceControl, ((Float) animation.getAnimatedValue(DragCornerHint.ANIMATED_PROPERTY_ALPHA)).floatValue());
                    transaction.setMatrix(DragCornerHint.this.mSurfaceControl, ((Float) animation.getAnimatedValue(DragCornerHint.ANIMATED_PROPERTY_SCALE)).floatValue(), 0.0f, 0.0f, ((Float) animation.getAnimatedValue(DragCornerHint.ANIMATED_PROPERTY_SCALE)).floatValue());
                    transaction.apply();
                    if (transaction != null) {
                        transaction.close();
                    }
                } finally {
                }
            } catch (Exception e) {
                VSlog.d(DragCornerHint.TAG, "sc is null");
            }
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationStart(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationCancel(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationRepeat(Animator animator) {
        }

        @Override // android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            VSlog.i(DragCornerHint.TAG, " ReturnAnimation end. ");
        }
    }

    void createHintReturnAnimator() {
        if (this.mSurfaceControl != null) {
            PointF p = this.mDragState.getCurrentIndPosForHint();
            float x = p != null ? p.x : this.mDragState.mDragState.mCurrentX;
            float y = p != null ? p.y : this.mDragState.mDragState.mCurrentY;
            float scale = this.mDragState.mDragState.mAnimatedScale;
            float factorY = 1.15f - scale;
            int i = (scale > 1.0f ? 1 : (scale == 1.0f ? 0 : -1));
            this.returnAnimator = ValueAnimator.ofPropertyValuesHolder(PropertyValuesHolder.ofFloat(ANIMATED_PROPERTY_X, x, this.hintOriginalX + (((this.mDragState.mDragState.mThumbOffsetX - this.mDragState.mDragState.offSetHintX) - this.mDragState.mShadowViewInterval) * this.returnNewAnimScale)), PropertyValuesHolder.ofFloat(ANIMATED_PROPERTY_Y, y, this.hintOriginalY - (((this.mDragState.mDragState.mThumbOffsetY - this.mDragState.mDragState.offSetHintY) - this.mDragState.mShadowViewInterval) * this.returnNewAnimScale)), PropertyValuesHolder.ofFloat(ANIMATED_PROPERTY_SCALE, 1.0f, 1.0f), PropertyValuesHolder.ofFloat(ANIMATED_PROPERTY_ALPHA, 1.0f, 0.0f));
            this.returnAnimator.setDuration(this.HINT_RDURATION);
            this.returnAnimator.setInterpolator(RETURN_INTERPOLATOR);
            AnimationReturnListener listener = new AnimationReturnListener();
            this.returnAnimator.addListener(listener);
            this.returnAnimator.addUpdateListener(listener);
            VSlog.i(TAG, "createHintReturnAnimator before start. hintOriginalX=" + this.hintOriginalX + " hintOriginalY=" + this.hintOriginalY + " x=" + x + " y=" + y + " scale=" + this.mDragState.mDragState.mAnimatedScale + " factorY=" + factorY + " callers=" + Debug.getCallers(5));
            this.mService.mAnimationHandler.post(new Runnable() { // from class: com.android.server.wm.DragCornerHint.3
                @Override // java.lang.Runnable
                public void run() {
                    VSlog.i(DragCornerHint.TAG, "createHintReturnAnimator come in");
                    DragCornerHint.this.returnAnimator.start();
                }
            });
        }
    }

    public void endHintOutAnimIfNeed() {
        if (this.alphaOutAnimator != null) {
            this.alphaOutAnimator.end();
        }
    }
}
