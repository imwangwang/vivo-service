package com.android.server.wm;

import android.graphics.Rect;
import android.os.Trace;
import android.util.VivoFreeformUtil;
import android.view.SurfaceControl;
import java.util.concurrent.locks.ReentrantLock;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMiniFreeformTaskPositioner {
    private static final String TAG = "VivoMiniFreeformTaskPositioner";
    private final ReentrantLock mMiniFreeFromResizeLock = new ReentrantLock();
    private VivoMiniFreeformGestureHelper mMiniFreeformGestureHelper;
    private WindowManagerService mWmService;

    public VivoMiniFreeformTaskPositioner(VivoMiniFreeformGestureHelper gestureHelper, WindowManagerService service) {
        this.mMiniFreeformGestureHelper = gestureHelper;
        this.mWmService = service;
    }

    public void startMovingTask(Rect tempBounds, SurfaceControl animLeash) {
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "startMovingTask:" + tempBounds);
        }
        this.mMiniFreeFromResizeLock.lock();
        try {
            Trace.traceBegin(32L, "wm.MiniFreeform.resizeTask.move");
            if (this.mMiniFreeformGestureHelper.mRootTask != null) {
                updateMiniFreeformSurfacePosition(animLeash, tempBounds.left, tempBounds.top);
            }
            Trace.traceEnd(32L);
        } finally {
            this.mMiniFreeFromResizeLock.unlock();
        }
    }

    public void finishMovingTask(Rect finalBounds) {
        this.mMiniFreeFromResizeLock.lock();
        try {
            Trace.traceBegin(32L, "wm.MiniFreeform.resizeTask.end");
            if (this.mMiniFreeformGestureHelper.mRootTask != null) {
                this.mWmService.mAtmService.resizeTask(this.mMiniFreeformGestureHelper.mRootTask.mTaskId, finalBounds, 2);
            }
            Trace.traceEnd(32L);
        } finally {
            this.mMiniFreeFromResizeLock.unlock();
        }
    }

    private void updateMiniFreeformSurfacePosition(SurfaceControl sc, int x, int y) {
        if (sc == null || !sc.isValid()) {
            VSlog.e(TAG, "updateMiniFreeformSurfacePosition: SurfaceControl is null or invalid");
            return;
        }
        SurfaceControl.Transaction sft = new SurfaceControl.Transaction();
        sft.setPosition(sc, x, y);
        sft.apply();
    }
}
