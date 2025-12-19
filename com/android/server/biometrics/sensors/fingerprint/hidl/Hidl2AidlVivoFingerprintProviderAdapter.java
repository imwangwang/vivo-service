package com.android.server.biometrics.sensors.fingerprint.hidl;

import android.content.Context;
import android.os.Handler;
import android.os.IHwBinder;
import android.os.RemoteException;
import com.android.server.biometrics.log.BiometricContext;
import com.android.server.biometrics.sensors.fingerprint.aidl.FingerprintProvider;
import com.android.server.biometrics.sensors.fingerprint.aidl.VivoFingerprintProvider;
import com.vivo.fingerprint.Slog;
import java.util.NoSuchElementException;
import vendor.vivo.hardware.biometrics.fingerprint.V3_0.IBiometricsFingerprintExt;

/* loaded from: classes.dex */
public final class Hidl2AidlVivoFingerprintProviderAdapter extends VivoFingerprintProvider implements IHwBinder.DeathRecipient {
    private static final String TAG = "Hidl2AidlVivoFingerprintProviderAdapter";
    private IBiometricsFingerprintExt mVivoHidlHalService;

    public Hidl2AidlVivoFingerprintProviderAdapter(Context context, FingerprintProvider fp, Handler handler, BiometricContext biometricContext) {
        super(context, fp, handler, biometricContext);
    }

    public synchronized IBiometricsFingerprintExt getVivoHidlHalService() {
        if (this.mVivoHidlHalService == null && this.mFp != null) {
            try {
                this.mVivoHidlHalService = IBiometricsFingerprintExt.getService();
                if (this.mVivoHidlHalService != null) {
                    this.mVivoHidlHalService.linkToDeath(this, 0L);
                }
                Slog.debug(TAG, "vhal connected.");
            } catch (RemoteException | NoSuchElementException e) {
                Slog.error(TAG, "vhal not connected!!!", e);
            }
        }
        return this.mVivoHidlHalService;
    }

    public void serviceDied(long cookie) {
        synchronized (this) {
            this.mVivoHidlHalService = null;
        }
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.aidl.VivoFingerprintProvider, com.android.server.biometrics.sensors.fingerprint.VivoCommonHalProvider.ICommonHal
    public int sendCommandWithBundle(int command, int arg0, int arg1, String bundle) {
        try {
            IBiometricsFingerprintExt vDaemon = getVivoHidlHalService();
            if (vDaemon != null) {
                return vDaemon.sendCommandWithBundle(command, arg0, arg1, bundle);
            }
            return -1;
        } catch (RemoteException e) {
            Slog.error(TAG, "Failed to send " + command + " command when auth:", e);
            return -1;
        }
    }
}
