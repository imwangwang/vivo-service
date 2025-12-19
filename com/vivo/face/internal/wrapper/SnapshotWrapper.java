package com.vivo.face.internal.wrapper;

import android.content.Context;
import android.os.RemoteException;
import android.view.IWindowManager;
import android.view.WindowManagerGlobal;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public final class SnapshotWrapper {
    private static final int MODULE_SNAPSHOT_FACE = 1;
    private static final String TAG = "SnapshotWrapper";
    private IWindowManager mIWindowManager = WindowManagerGlobal.getWindowManagerService();

    public SnapshotWrapper(Context context) {
    }

    public void create() {
        try {
            this.mIWindowManager.createSnapshotWindow(1);
        } catch (RemoteException e) {
            VLog.e(TAG, "Failed to create snapshot window", e);
        }
    }

    public void setVisibility(boolean show) {
        try {
            this.mIWindowManager.setSnapshotVisibility(1, show);
        } catch (RemoteException e) {
            VLog.e(TAG, "Failed to set snapshot visibility", e);
        }
    }

    public int useSnapshotState() {
        try {
            int snapshotState = this.mIWindowManager.useSnapshotState(1);
            return snapshotState;
        } catch (RemoteException e) {
            VLog.e(TAG, "Failed to get snapshot state", e);
            return 0;
        }
    }
}
