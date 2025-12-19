package com.android.server.wm;

import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.drawable.Drawable;
import android.os.Debug;
import android.os.IBinder;
import android.view.Surface;
import android.view.SurfaceControl;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DragStateAttachFrame {
    private static String TAG = "DragStateAttachFrame";
    private DisplayContent mDisplayContent;
    private final int mDragItemCount;
    private int mIndHeightPx;
    private final int mIndTextSize;
    private int mIndWidthPx;
    private final int mIndexBgArc;
    private final int mIndexBgColor;
    private final int mIndexBgPaddingLeft;
    private final int mIndexBgPaddingTop;
    private IBinder mLocalWin;
    private WindowManagerService mService;
    SurfaceControl mSurfaceControl;
    private Surface mIndSurface = new Surface();
    private boolean mShown = false;
    boolean bEnableAttach = true;
    private SurfaceControl.Transaction mTransaction = new SurfaceControl.Transaction();

    public DragStateAttachFrame(DisplayContent displayContent, WindowManagerService service, IBinder localWin, int count) {
        this.mIndWidthPx = 0;
        this.mIndHeightPx = 0;
        this.mDisplayContent = displayContent;
        this.mService = service;
        this.mLocalWin = localWin;
        this.mIndWidthPx = this.mService.mContext.getResources().getDimensionPixelSize(51119290);
        this.mDragItemCount = count;
        this.mIndHeightPx = this.mService.mContext.getResources().getDimensionPixelSize(51119289);
        this.mIndTextSize = this.mService.mContext.getResources().getDimensionPixelSize(51119267);
        this.mIndexBgPaddingTop = this.mService.mContext.getResources().getDimensionPixelSize(51119266);
        this.mIndexBgPaddingLeft = this.mService.mContext.getResources().getDimensionPixelSize(51119265);
        this.mIndexBgArc = this.mService.mContext.getResources().getDimensionPixelSize(51119264);
        this.mIndexBgColor = this.mService.mContext.getColor(50856396);
    }

    Point getDragIndexPoint() {
        return new Point(this.mIndWidthPx, this.mIndHeightPx);
    }

    boolean setupSurfaceAndShow(float x, float y, int layer) {
        return setupSurfaceAndShow(this.mIndWidthPx, this.mIndHeightPx, x, y, layer);
    }

    /* JADX WARN: Removed duplicated region for block: B:25:0x0095 A[DONT_GENERATE] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    boolean setupSurfaceAndShow(int r8, int r9, float r10, float r11, int r12) {
        /*
            r7 = this;
            java.lang.String r0 = ">>> CLOSE TRANSACTION DragStateAttachFrame setupSurfaceAndShow"
            android.view.SurfaceControl r1 = r7.mSurfaceControl
            r2 = 0
            if (r1 == 0) goto L14
            boolean r0 = com.android.server.wm.WindowManagerDebugConfig.DEBUG_WINDOW_TRACE
            if (r0 == 0) goto L13
            java.lang.String r0 = com.android.server.wm.DragStateAttachFrame.TAG
            java.lang.String r1 = "not create new in setupSurfaceAndShow"
            vivo.util.VSlog.i(r0, r1)
        L13:
            return r2
        L14:
            boolean r1 = com.android.server.wm.WindowManagerDebugConfig.SHOW_LIGHT_TRANSACTIONS
            if (r1 != 0) goto L1c
            boolean r1 = com.android.server.wm.WindowManagerDebugConfig.DEBUG_WINDOW_TRACE
            if (r1 == 0) goto L6d
        L1c:
            java.lang.String r1 = com.android.server.wm.DragStateAttachFrame.TAG
            java.lang.StringBuilder r3 = new java.lang.StringBuilder
            r3.<init>()
            java.lang.String r4 = ">>> OPEN TRANSACTION DragStateAttachFrame setupSurfaceAndShow w = "
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.StringBuilder r3 = r3.append(r8)
            java.lang.String r4 = " h = "
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.StringBuilder r3 = r3.append(r9)
            java.lang.String r4 = " "
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.Thread r5 = java.lang.Thread.currentThread()
            long r5 = r5.getId()
            java.lang.StringBuilder r3 = r3.append(r5)
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.Thread r5 = java.lang.Thread.currentThread()
            java.lang.String r5 = r5.getName()
            java.lang.StringBuilder r3 = r3.append(r5)
            java.lang.StringBuilder r3 = r3.append(r4)
            r4 = 5
            java.lang.String r4 = android.os.Debug.getCallers(r4)
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.String r3 = r3.toString()
            vivo.util.VSlog.i(r1, r3)
        L6d:
            android.view.SurfaceControl r1 = r7.mSurfaceControl     // Catch: java.lang.Throwable -> Lc6
            if (r1 != 0) goto L77
            android.view.SurfaceControl r1 = r7.creatIndDrawSurface(r8, r9, r12)     // Catch: java.lang.Throwable -> Lc6
            r7.mSurfaceControl = r1     // Catch: java.lang.Throwable -> Lc6
        L77:
            android.view.SurfaceControl r1 = r7.mSurfaceControl     // Catch: java.lang.Throwable -> Lc6
            if (r1 != 0) goto L9b
            boolean r1 = com.android.server.wm.WindowManagerDebugConfig.DEBUG_WINDOW_TRACE     // Catch: java.lang.Throwable -> Lc6
            if (r1 == 0) goto L87
            java.lang.String r1 = com.android.server.wm.DragStateAttachFrame.TAG     // Catch: java.lang.Throwable -> Lc6
            java.lang.String r3 = "failed to create new in setupSurfaceAndShow"
            vivo.util.VSlog.i(r1, r3)     // Catch: java.lang.Throwable -> Lc6
        L87:
            android.view.SurfaceControl$Transaction r1 = r7.mTransaction
            r1.apply()
            boolean r1 = com.android.server.wm.WindowManagerDebugConfig.SHOW_LIGHT_TRANSACTIONS
            if (r1 != 0) goto L95
            boolean r1 = com.android.server.wm.WindowManagerDebugConfig.DEBUG_WINDOW_TRACE
            if (r1 == 0) goto L9a
        L95:
            java.lang.String r1 = com.android.server.wm.DragStateAttachFrame.TAG
            vivo.util.VSlog.i(r1, r0)
        L9a:
            return r2
        L9b:
            android.view.SurfaceControl$Transaction r1 = r7.mTransaction     // Catch: java.lang.Throwable -> Lc6
            android.view.SurfaceControl r2 = r7.mSurfaceControl     // Catch: java.lang.Throwable -> Lc6
            r1.setBufferSize(r2, r8, r9)     // Catch: java.lang.Throwable -> Lc6
            android.view.SurfaceControl$Transaction r1 = r7.mTransaction     // Catch: java.lang.Throwable -> Lc6
            android.view.SurfaceControl r2 = r7.mSurfaceControl     // Catch: java.lang.Throwable -> Lc6
            r1.setPosition(r2, r10, r11)     // Catch: java.lang.Throwable -> Lc6
            android.view.SurfaceControl$Transaction r1 = r7.mTransaction     // Catch: java.lang.Throwable -> Lc6
            android.view.SurfaceControl r2 = r7.mSurfaceControl     // Catch: java.lang.Throwable -> Lc6
            r1.show(r2)     // Catch: java.lang.Throwable -> Lc6
            r1 = 1
            r7.mShown = r1     // Catch: java.lang.Throwable -> Lc6
            android.view.SurfaceControl$Transaction r2 = r7.mTransaction
            r2.apply()
            boolean r2 = com.android.server.wm.WindowManagerDebugConfig.SHOW_LIGHT_TRANSACTIONS
            if (r2 != 0) goto Lc0
            boolean r2 = com.android.server.wm.WindowManagerDebugConfig.DEBUG_WINDOW_TRACE
            if (r2 == 0) goto Lc5
        Lc0:
            java.lang.String r2 = com.android.server.wm.DragStateAttachFrame.TAG
            vivo.util.VSlog.i(r2, r0)
        Lc5:
            return r1
        Lc6:
            r1 = move-exception
            android.view.SurfaceControl$Transaction r2 = r7.mTransaction
            r2.apply()
            boolean r2 = com.android.server.wm.WindowManagerDebugConfig.SHOW_LIGHT_TRANSACTIONS
            if (r2 != 0) goto Ld4
            boolean r2 = com.android.server.wm.WindowManagerDebugConfig.DEBUG_WINDOW_TRACE
            if (r2 == 0) goto Ld9
        Ld4:
            java.lang.String r2 = com.android.server.wm.DragStateAttachFrame.TAG
            vivo.util.VSlog.i(r2, r0)
        Ld9:
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.DragStateAttachFrame.setupSurfaceAndShow(int, int, float, float, int):boolean");
    }

    void hide() {
        hide(null);
    }

    void hide(String reason) {
        if (this.mSurfaceControl != null && this.mShown) {
            if (WindowManagerDebugConfig.DEBUG_WINDOW_TRACE) {
                VSlog.i(TAG, "DragStateAttachFrame hide surface " + (reason != null ? "for " + reason : "") + Thread.currentThread().getId() + " " + Thread.currentThread().getName() + " " + Debug.getCallers(5));
            }
            this.mTransaction.hide(this.mSurfaceControl);
            this.mTransaction.apply();
            this.mShown = false;
        }
    }

    void show() {
        if (this.mSurfaceControl != null && !this.mShown) {
            if (WindowManagerDebugConfig.DEBUG_WINDOW_TRACE) {
                VSlog.i(TAG, "DragStateAttachFrame show surface " + Thread.currentThread().getId() + " " + Thread.currentThread().getName() + " " + Debug.getCallers(5));
            }
            this.mTransaction.show(this.mSurfaceControl);
            this.mTransaction.apply();
            this.mShown = true;
        }
    }

    void destroySurface(SurfaceControl.Transaction transaction) {
        if (WindowManagerDebugConfig.DEBUG_WINDOW_TRACE) {
            VSlog.i(TAG, "DragStateAttachFrame destroy surface indSurface: " + this.mIndSurface + " mSurfaceControl:" + this.mSurfaceControl + "in Thread " + Thread.currentThread().getId() + " " + Thread.currentThread().getName() + " " + Debug.getCallers(5));
        }
        if (this.mIndSurface != null) {
            this.mIndSurface.release();
            this.mIndSurface = null;
        }
        if (this.mSurfaceControl != null) {
            transaction.hide(this.mSurfaceControl);
            transaction.remove(this.mSurfaceControl);
            this.mSurfaceControl = null;
            transaction.apply();
        }
    }

    void setPositionInTransaction(SurfaceControl.Transaction transaction, float x, float y) {
        if (this.mIndSurface != null && this.mIndSurface.isValid() && this.mSurfaceControl != null && transaction != null) {
            transaction.setPosition(this.mSurfaceControl, x, y).apply();
        }
    }

    boolean isSurfaceValid() {
        return this.mIndSurface != null && this.mIndSurface.isValid() && this.mSurfaceControl != null && this.mSurfaceControl.isValid();
    }

    void setPositionByTransaction(SurfaceControl.Transaction transaction, float x, float y) {
        transaction.setPosition(this.mSurfaceControl, x, y);
    }

    void setAlphaByTransaction(SurfaceControl.Transaction transaction, float alpha) {
        transaction.setAlpha(this.mSurfaceControl, alpha);
    }

    void setMatrixByTransactionNotApply(SurfaceControl.Transaction transaction, float dsdx, float dtdx, float dtdy, float dsdy) {
        transaction.setMatrix(this.mSurfaceControl, dsdx, dtdx, dtdy, dsdy);
    }

    void vivoDrawSplitInd() throws Resources.NotFoundException, Surface.OutOfResourcesException, IllegalArgumentException {
        if (this.mIndSurface == null || !this.mIndSurface.isValid() || this.mSurfaceControl == null) {
            return;
        }
        Canvas canvas = null;
        try {
            canvas = this.mIndSurface.lockCanvas(null);
        } catch (Surface.OutOfResourcesException | IllegalArgumentException e) {
            VSlog.w(TAG, " vivoDrawSplitInd exception " + e);
        }
        if (canvas == null) {
            VSlog.w(TAG, "surface draw split Ind canvas is null");
            return;
        }
        Paint p = new Paint();
        canvas.drawColor(0);
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        canvas.drawPaint(p);
        if (this.mDragItemCount <= 1) {
            Drawable drawable = getIndDrawable();
            if (drawable != null) {
                drawable.setBounds((this.mIndWidthPx - this.mIndHeightPx) / 2, 0, canvas.getWidth() - ((this.mIndWidthPx - this.mIndHeightPx) / 2), canvas.getHeight());
                drawable.draw(canvas);
            }
            Drawable oneItemDrawable = getOneItemDrawable();
            if (oneItemDrawable != null) {
                oneItemDrawable.setBounds((this.mIndWidthPx - this.mIndHeightPx) / 2, 0, canvas.getWidth() - ((this.mIndWidthPx - this.mIndHeightPx) / 2), canvas.getHeight());
                oneItemDrawable.draw(canvas);
            }
        } else {
            p.reset();
            String tagText = String.valueOf(this.mDragItemCount);
            if (this.mDragItemCount > 999) {
                tagText = "999+";
            }
            p.setTextSize(this.mIndTextSize);
            Paint.FontMetrics fontMetrics = p.getFontMetrics();
            float offsetX = (canvas.getWidth() - p.measureText(tagText)) / 2.0f;
            float offsetY = (canvas.getHeight() / 2.0f) + (Math.abs(fontMetrics.ascent + fontMetrics.descent) / 2.0f);
            p.setAntiAlias(true);
            p.setColor(this.mIndexBgColor);
            canvas.drawRoundRect(offsetX - this.mIndexBgPaddingLeft, this.mIndexBgPaddingTop, this.mIndexBgPaddingLeft + (canvas.getWidth() - offsetX), canvas.getHeight() - this.mIndexBgPaddingTop, this.mIndexBgArc, this.mIndexBgArc, p);
            p.setColor(-1);
            canvas.drawText(tagText, offsetX, offsetY, p);
        }
        this.mIndSurface.unlockCanvasAndPost(canvas);
    }

    private SurfaceControl creatIndDrawSurface(int w, int h, int layer) {
        if (WindowManagerDebugConfig.DEBUG_WINDOW_TRACE) {
            VSlog.d(TAG, "DragStateAttachFrame createFocusedStackFrameSurface in thread " + Thread.currentThread().getId());
        }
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

    Drawable getIndDrawable() throws Resources.NotFoundException {
        try {
            Drawable drawable = this.mService.mContext.getResources().getDrawable(50465275);
            return drawable;
        } catch (Resources.NotFoundException e) {
            VSlog.w(TAG, "DragStateAttachFrame not found dragInd drawable " + e);
            return null;
        }
    }

    private Drawable getOneItemDrawable() {
        try {
            Drawable drawable = this.mService.mContext.getDrawable(50465276);
            return drawable;
        } catch (Resources.NotFoundException e) {
            VSlog.w(TAG, "DragStateAttachFrame do not found one item drawable " + e);
            return null;
        }
    }

    boolean isAttachEnable() {
        return this.bEnableAttach;
    }

    void disableAttach() {
        this.bEnableAttach = false;
    }
}
