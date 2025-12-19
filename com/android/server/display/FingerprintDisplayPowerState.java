package com.android.server.display;

import android.content.Context;
import android.hardware.display.DisplayManager;
import com.android.server.LocalServices;
import com.vivo.fingerprint.FingerprintConfig;
import com.vivo.fingerprint.external.VSlog;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import com.vivo.fingerprint.ui.FingerprintUiManagerInternal;

/* loaded from: classes.dex */
public class FingerprintDisplayPowerState {
    private static final String TAG = "FingerprintDisplayPowerState";
    private Context mContext;
    private DisplayManager mDisplayManager;
    private DisplayPowerState mDisplayPowerState;
    private FingerprintKeyguardInternal mFingerprintKeyguard;
    private FingerprintUiManagerInternal mFingerprintUiManager;
    private boolean mIsForceDisplayStateOn;
    private int mFingerprintForceScreenState = 1;
    private int mFingerprintPendingForceScreenState = 1;

    public FingerprintDisplayPowerState(Context context, DisplayPowerState displayPowerState) {
        this.mContext = context;
        this.mDisplayPowerState = displayPowerState;
        this.mDisplayManager = (DisplayManager) context.getSystemService(DisplayManager.class);
        checkFingerprintUi();
        checkFingerprintKeyguard();
    }

    private FingerprintUiManagerInternal checkFingerprintUi() {
        if (this.mFingerprintUiManager == null) {
            this.mFingerprintUiManager = (FingerprintUiManagerInternal) LocalServices.getService(FingerprintUiManagerInternal.class);
        }
        return this.mFingerprintUiManager;
    }

    private FingerprintKeyguardInternal checkFingerprintKeyguard() {
        if (this.mFingerprintKeyguard == null) {
            this.mFingerprintKeyguard = (FingerprintKeyguardInternal) LocalServices.getService(FingerprintKeyguardInternal.class);
        }
        return this.mFingerprintKeyguard;
    }

    public boolean isNeedBlockBrightness() {
        FingerprintKeyguardInternal fk = checkFingerprintKeyguard();
        return fk != null && fk.isNeedBlockBrightness();
    }

    public void setForceDisplayStateIfNeed(int actualState) {
        if ((actualState == 1 || actualState == 3 || actualState == 4) && this.mFingerprintForceScreenState != this.mFingerprintPendingForceScreenState && this.mDisplayManager != null) {
            this.mFingerprintForceScreenState = this.mFingerprintPendingForceScreenState;
            int displayId = FingerprintConfig.isFlipDevice() ? this.mDisplayPowerState.mDisplayId : 0;
            if (this.mFingerprintForceScreenState != 2) {
                if (this.mFingerprintForceScreenState == 1) {
                    VSlog.d(TAG, "forcedisplay " + displayId + " false");
                    this.mDisplayManager.setForceDisplayStateOn(displayId, false, "fingerprint");
                    return;
                } else {
                    VSlog.d(TAG, "forcedisplay " + displayId + " invalid, " + this.mFingerprintForceScreenState);
                    return;
                }
            }
            VSlog.d(TAG, "forcedisplay " + displayId + " true");
            this.mIsForceDisplayStateOn = true;
            this.mDisplayManager.setForceDisplayStateOn(displayId, true, "fingerprint");
        }
    }

    public void updateForceScreenState(int actualState) {
        if (actualState != 2 && this.mIsForceDisplayStateOn) {
            VSlog.d(TAG, "Don't updateForceScreenState. ");
            return;
        }
        this.mFingerprintForceScreenState = actualState;
        this.mFingerprintPendingForceScreenState = actualState;
        this.mIsForceDisplayStateOn = false;
    }

    public void setForceDisplayState(Object lock, int actualState, int pendingState) {
        synchronized (lock) {
            if (actualState == 1 || actualState == 3 || actualState == 4) {
                this.mFingerprintPendingForceScreenState = pendingState;
                this.mIsForceDisplayStateOn = false;
                VSlog.d(TAG, "setForceDisplayState state=" + pendingState + ", mDisplayId:" + this.mDisplayPowerState.mDisplayId);
                lock.notifyAll();
                return;
            }
            VSlog.d(TAG, "setForceDisplayState failed, act=" + actualState + " state=" + pendingState);
        }
    }
}
