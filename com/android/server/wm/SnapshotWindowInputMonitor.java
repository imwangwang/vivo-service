package com.android.server.wm;

import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SnapshotWindowInputMonitor {
    private static final String TAG = "SnapshotWindowInputMonitor";
    private boolean mEnabled;
    private WindowManagerService mWMS;
    private int mCurrentAction = -1;
    private final InputListener mInputListener = new InputListener();

    public void setWindowManagerService(WindowManagerService wms) {
        this.mWMS = wms;
    }

    public void enableInputMonitor() {
        VSlog.d(TAG, "enableInputMonitor, isEnabled:" + this.mEnabled);
        if (!this.mEnabled) {
            this.mEnabled = true;
            if (this.mWMS != null) {
                this.mWMS.registerPointerEventListener(this.mInputListener, 0);
            }
        }
    }

    public boolean isActionMove() {
        return this.mCurrentAction == 2;
    }

    class InputListener implements WindowManagerPolicyConstants.PointerEventListener {
        InputListener() {
        }

        public void onPointerEvent(MotionEvent motionEvent) {
            SnapshotWindowInputMonitor.this.mCurrentAction = motionEvent.getAction();
        }
    }
}
