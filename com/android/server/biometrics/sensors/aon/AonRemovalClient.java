package com.android.server.biometrics.sensors.aon;

import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.biometrics.sensors.aon.AonProvider;
import com.vivo.framework.aon.IAonServiceCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AonRemovalClient extends BaseAonClient implements RemovalConsumer {
    private static final String TAG = "AonRemovalClient";
    final int[] mBiometricIds;

    public AonRemovalClient(String packageName, int targetUserId, IBinder token, IAonServiceCallback callback, AonProvider.LazyDaemon lazyDaemon, AonProvider.UserIdRetriever userIdRetriever, int[] enrollmentIds, Handler handler) {
        super(packageName, targetUserId, token, callback, lazyDaemon, userIdRetriever, handler);
        this.mBiometricIds = enrollmentIds;
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    protected void startHalOperation() {
        try {
            getDaemon().removeAonEnrollmentsWithFaceId(this.mBiometricIds);
        } catch (RemoteException e) {
            VSlog.e(TAG, "HwBinder call removeAonEnrollments failed", e);
            onError(-10, 0);
        }
        this.mCallback.onClientFinished(this, true);
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public boolean canInterrupt() {
        return true;
    }

    @Override // com.android.server.biometrics.sensors.aon.RemovalConsumer
    public void onRemoved() {
        this.mCallback.onClientFinished(this, true);
    }
}
