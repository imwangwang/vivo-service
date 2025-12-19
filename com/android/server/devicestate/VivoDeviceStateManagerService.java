package com.android.server.devicestate;

import com.android.server.LocalServices;
import com.vivo.fingerprint.FingerprintConfig;
import com.vivo.fingerprint.ui.FingerprintUiManagerInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoDeviceStateManagerService implements IVivoDeviceStateManagerService {
    private static final String TAG = "VivoDeviceStateManagerService";
    private FingerprintUiManagerInternal mFingerprintUiManager;

    public void notifyDeviceState(int state) {
        if (FingerprintConfig.isFoldableDevice() || FingerprintConfig.isFlipDevice()) {
            if (getFingerprintUiService() != null) {
                this.mFingerprintUiManager.notifyDeviceState(state);
            } else {
                VSlog.d(TAG, "FingerprintUiManager is null");
            }
        }
    }

    private FingerprintUiManagerInternal getFingerprintUiService() {
        if (this.mFingerprintUiManager == null) {
            this.mFingerprintUiManager = (FingerprintUiManagerInternal) LocalServices.getService(FingerprintUiManagerInternal.class);
        }
        return this.mFingerprintUiManager;
    }
}
