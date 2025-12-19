package com.android.server.biometrics.sensors.aon;

import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.biometrics.sensors.aon.AonProvider;
import com.android.server.biometrics.sensors.aon.BaseAonClient;
import com.vivo.framework.aon.IAonServiceCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GazeClient extends AonTaskClient implements GazeResultConsumer {
    private static final String TAG = "GazeClient";

    public GazeClient(String packageName, IBinder token, IAonServiceCallback callback, AonProvider.LazyDaemon lazyDaemon, BaseAonClient.Callback internalCallback, AonProvider.UserIdRetriever userIdRetriever, Handler handler) {
        super(packageName, 0, token, callback, lazyDaemon, internalCallback, 8, userIdRetriever, handler);
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void startHalOperation() {
        try {
            getDaemon().startAonWork(8);
        } catch (RemoteException e) {
            VSlog.e(getTag(), "Hwbinder call startAonWork failed. caller: " + this.mPackageName, e);
            getCallback().onClientError(this, -10, 0);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void stopHalOperation() {
        try {
            getDaemon().cancelAonWork(8);
        } catch (RemoteException e) {
            VSlog.e(getTag(), "Hwbinder call stopAonWork failed. caller: " + this.mPackageName, e);
            getCallback().onClientError(this, -10, 0);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.GazeResultConsumer
    public void onGazeDetect(int faceNum, int gazeResult, int otherMessage) {
        if (getListener() != null) {
            try {
                getListener().onGazeDetect(faceNum, gazeResult, otherMessage);
            } catch (RemoteException e) {
                VSlog.e(getTag(), "Binder call onGazeDetect failed. caller: " + this.mPackageName, e);
            }
        }
    }
}
