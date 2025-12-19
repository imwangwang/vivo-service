package com.android.server.biometrics.sensors.aon;

import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.biometrics.sensors.aon.AonProvider;
import com.android.server.biometrics.sensors.aon.BaseAonClient;
import com.vivo.framework.aon.IAonServiceCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AuthenticateClient extends AonTaskClient implements AuthenticateConsumer {
    private static final String TAG = "AuthenticateClient";

    public AuthenticateClient(String packageName, int targetUserId, IBinder token, IAonServiceCallback callback, AonProvider.LazyDaemon lazyDaemon, BaseAonClient.Callback internalCallback, AonProvider.UserIdRetriever userIdRetriever, Handler handler) {
        super(packageName, targetUserId, token, callback, lazyDaemon, internalCallback, 1, userIdRetriever, handler);
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void startHalOperation() {
        try {
            getDaemon().startAonWork(1);
        } catch (RemoteException e) {
            VSlog.e(getTag(), "Hwbinder call startAonAuthenticate failed. caller: " + this.mPackageName, e);
            getCallback().onClientError(this, -10, 0);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void stopHalOperation() {
        try {
            getDaemon().cancelAonWork(1);
        } catch (RemoteException e) {
            VSlog.e(getTag(), "Hwbinder call stopAonAuthenticate failed. caller: " + this.mPackageName, e);
            getCallback().onClientError(this, -10, 0);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.AuthenticateConsumer
    public void onAuthenticate(int faceCount, int result, int otherMessage) {
        if (getListener() != null) {
            try {
                getListener().onAuthentication(faceCount, result, otherMessage);
            } catch (RemoteException e) {
                VSlog.e(getTag(), "Binder call onAuthenticate failed. caller: " + this.mPackageName, e);
            }
        }
    }
}
