package com.android.server.wm;

import android.os.Debug;
import android.util.FtFeature;
import com.android.server.LocalServices;
import com.android.server.wm.KeyguardController;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoKeyguardControllerImpl implements IVivoKeyguardController {
    static final String TAG = "VivoKeyguardControllerImpl";
    private static boolean isKeyguardFeatureOn = FtFeature.isFeatureSupport("vivo.software.keyguard");
    private KeyguardController mController;
    private SnapshotWindow mSnapshotWin;
    private int mCameraState = 0;
    private boolean mTopActivityVisibleWhenKeyguardShowing = false;
    ActivityRecord mLastTopRunningActivity = null;
    ActivityRecord mTopRunningActivity = null;

    public VivoKeyguardControllerImpl(KeyguardController controller) {
        this.mController = controller;
    }

    boolean isOccludeChangingFalse() {
        KeyguardController.KeyguardDisplayState state = this.mController.getDisplayState(0);
        return (state == null || state.mOccluded || !this.mController.mWindowManager.mPolicy.isKeyguardOccluded()) ? false : true;
    }

    public boolean canShowActivityWhileKeyguardShowing(ActivityRecord r, boolean dismissKeyguard, boolean isTop) {
        return false;
    }

    public boolean canShowWhileOccluded(boolean dismissKeyguard, boolean showWhenLocked, boolean isTop) {
        return false;
    }

    public void setKeyguardShown(boolean keyguardShowing, boolean aodShowing, boolean aodChanged, boolean mKeyguardGoingAway) {
        VSlog.d(TAG, "setKeyguardShown keyguardShowing = " + keyguardShowing + ", aodShowing = " + aodShowing + ", aodChanged = " + aodChanged + ", mKeyguardGoingAway = " + mKeyguardGoingAway + " ,caller by " + Debug.getCallers(10));
        SystemAutoRecoverManagerInternal si = (SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class);
        if (si != null) {
            si.onKeyguardStateChanged(keyguardShowing);
        }
        if (getSnapshotWindow() != null) {
            this.mSnapshotWin.setLockScreenShown(keyguardShowing);
        }
    }

    public void responseToKeyguardForMultiLandsBg(boolean keyguardShowing) {
        if (VivoMultiLandsWindowService.getInstance() != null) {
            VivoMultiLandsWindowService.getInstance().responseToKeyguardForMultiLandsBg(keyguardShowing);
        }
    }

    public boolean isWeChatVideoForMultiLands(int displayId) {
        return false;
    }

    public void setCameraStateOnKeyguard(int state) {
        VSlog.d(TAG, "setCameraStateOnKeyguard state =" + state + " laststate = " + this.mCameraState);
        if (state != this.mCameraState) {
            this.mCameraState = state;
            this.mController.updateKeyguardSleepToken();
        }
    }

    public void setTopActivityVisibleWhenKeyguardShowing(boolean visible) {
    }

    public boolean isCameraPreviewing() {
        return this.mCameraState == 1;
    }

    public void notifyKeyguardViewState(int state) {
        try {
            if (this.mSnapshotWin == null && this.mController.mWindowManager != null && this.mController.mWindowManager.mContext != null) {
                this.mSnapshotWin = SnapshotWindow.getInstance(this.mController.mWindowManager.mContext);
            }
            VSlog.d(TAG, "_SnapshotWindow notifykeyguardViewVisibleChange state =" + state + "; " + (this.mSnapshotWin != null));
            if (this.mSnapshotWin != null) {
                this.mSnapshotWin.notifykeyguardViewVisibleChange(state);
            }
        } catch (Exception e) {
            VSlog.w(TAG, "notifykeyguardViewVisibleChange Exception =" + state, e);
        }
    }

    private SnapshotWindow getSnapshotWindow() {
        if (this.mSnapshotWin == null && this.mController.mWindowManager != null && this.mController.mWindowManager.mContext != null) {
            this.mSnapshotWin = SnapshotWindow.getInstance(this.mController.mWindowManager.mContext);
        }
        return this.mSnapshotWin;
    }
}
