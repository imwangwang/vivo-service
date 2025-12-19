package com.android.server.biometrics.sensors.aon;

import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.biometrics.sensors.aon.AonProvider;
import com.android.server.biometrics.sensors.aon.BaseAonClient;
import com.vivo.framework.aon.IAonServiceCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GestureClient extends AonTaskClient implements GestureResultConsumer {
    private static final String TAG = "GestureClient";

    public GestureClient(String packageName, int targetUserId, IBinder token, IAonServiceCallback callback, AonProvider.LazyDaemon lazyDaemon, BaseAonClient.Callback internalCallback, AonProvider.UserIdRetriever userIdRetriever, Handler handler) {
        super(packageName, targetUserId, token, callback, lazyDaemon, internalCallback, 2, userIdRetriever, handler);
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void startHalOperation() {
        try {
            getDaemon().startAonWork(2);
        } catch (RemoteException e) {
            VSlog.e(getTag(), "Hwbinder call startAonGesture failed. caller: " + this.mPackageName, e);
            getCallback().onClientError(this, -10, 0);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void stopHalOperation() {
        try {
            getDaemon().cancelAonWork(2);
        } catch (RemoteException e) {
            VSlog.e(getTag(), "Hwbinder call stopAonGesture failed. caller: " + this.mPackageName, e);
            getCallback().onClientError(this, -10, 0);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.GestureResultConsumer
    public void onGesture(int sGestureState, int dGestureState, int handDetect, int[] handrect, int handProportion, int otherMessage) {
        if (getListener() != null) {
            try {
                getListener().onGesture(sGestureState, dGestureState, handDetect, handrect, handProportion, otherMessage);
            } catch (RemoteException e) {
                VSlog.d(getTag(), "Binder call onGesture failed. caller: " + this.mPackageName, e);
            }
        }
    }
}
