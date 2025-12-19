package com.android.server.biometrics.sensors.aon;

import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.biometrics.sensors.aon.AonProvider;
import com.vivo.framework.aon.IAonServiceCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AonEnrollClient extends BaseAonClient implements Interruptable, EnrollConsumer {
    private static final String TAG = "AonEnrollClient";

    public AonEnrollClient(String packageName, int targetUserId, IBinder token, IAonServiceCallback callback, AonProvider.LazyDaemon lazyDaemon, AonProvider.UserIdRetriever userIdRetriever, Handler handler) {
        super(packageName, targetUserId, token, callback, lazyDaemon, userIdRetriever, handler);
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    protected void startHalOperation() {
        try {
            getDaemon().aonEnroll();
        } catch (RemoteException e) {
            VSlog.e(TAG, "HWBinder call aonEnroll failed", e);
            onError(-10, 0);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    protected void stopHalOperation() {
        if (getDaemon() == null) {
            VSlog.e(TAG, "failed to get aon aidl service");
            onError(-10, 0);
            return;
        }
        try {
            getDaemon().cancelAonWork(4);
        } catch (RemoteException e) {
            VSlog.e(TAG, "HWBinder call cancelEnroll failed", e);
            onError(-10, 0);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.Interruptable
    public void cancel() {
        stopHalOperation();
    }

    @Override // com.android.server.biometrics.sensors.aon.Interruptable
    public void cancelWithoutStart() {
        onError(-5, 0);
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public boolean canInterrupt() {
        return true;
    }

    @Override // com.android.server.biometrics.sensors.aon.EnrollConsumer
    public void onEnroll(int result, int otherMessage) {
        if (getListener() != null) {
            try {
                getListener().onEnroll(result, otherMessage);
            } catch (RemoteException e) {
                VSlog.e(TAG, "Binder call onEnroll failed", e);
            }
        }
    }
}
