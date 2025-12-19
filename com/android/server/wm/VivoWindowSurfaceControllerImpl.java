package com.android.server.wm;

import android.content.Context;
import android.graphics.Rect;
import android.os.IBinder;
import android.view.SurfaceControl;
import com.android.server.LocalServices;
import com.vivo.fingerprint.ui.FingerprintUiManagerInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWindowSurfaceControllerImpl implements IVivoWindowSurfaceController {
    static final String TAG = "VivoWindowSurfaceControllerImpl";
    private FingerprintUiManagerInternal mFingerprintUiManagerInternal;
    SnapshotWindow mSnapshotWindow;
    private Rect mTmpRect = new Rect();

    public void initWindowSurfaceController(Context context, int ownerUid, String title) {
        if (this.mFingerprintUiManagerInternal == null) {
            this.mFingerprintUiManagerInternal = (FingerprintUiManagerInternal) LocalServices.getService(FingerprintUiManagerInternal.class);
        }
        this.mSnapshotWindow = SnapshotWindow.getInstance(context);
    }

    public void notifyFingerprintWindowStatus(SurfaceControl surfaceControl, WindowStateAnimator animator, int windowType, String title, boolean surfaceShown) {
        if (this.mFingerprintUiManagerInternal == null) {
            return;
        }
        try {
            if (windowType != 2011) {
                animator.mWin.getVisibleBounds(this.mTmpRect);
                this.mFingerprintUiManagerInternal.setWindowStatus(Integer.toString(System.identityHashCode(surfaceControl)), animator.mWin.getOwningPackage(), title, windowType, animator.mWin.mBaseLayer, this.mTmpRect, surfaceShown, animator.mWin.mAttrs.format, animator.mWin.mAttrs.flags, animator.mWin.canAddInternalSystemWindow());
            } else {
                this.mFingerprintUiManagerInternal.setImeWindowStatus((IBinder) null, surfaceShown ? 2 : 0, 0, false);
            }
        } catch (RuntimeException e) {
            VSlog.w(TAG, "Failure setWindowStatus " + surfaceControl + " in " + this, e);
        }
    }

    public void notifySetShown(WindowState win) {
        if (this.mSnapshotWindow != null) {
            this.mSnapshotWindow.notifySetShown(win);
        }
    }
}
