package com.android.server.biometrics.sensors.aon;

import android.os.Handler;
import android.os.RemoteException;
import com.android.server.biometrics.sensors.aon.AonProvider;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class UpdateActiveUserClient extends BaseAonClient {
    private static final String TAG = "UpdateActiveUserClient";
    private final String mFilePath;

    public UpdateActiveUserClient(String packageName, int targetUserId, AonProvider.LazyDaemon lazyDaemon, String filePath, AonProvider.UserIdRetriever userIdRetriever, Handler handler) {
        super(packageName, targetUserId, null, null, lazyDaemon, userIdRetriever, handler);
        this.mFilePath = filePath;
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void startHalOperation() {
        try {
            getDaemon().setActivityUser(getUserId(), this.mFilePath);
            this.mCallback.onClientFinished(this, true);
        } catch (RemoteException e) {
            VSlog.d(TAG, "HwBinder call updateActiveUser failed");
            this.mCallback.onClientFinished(this, false);
        }
    }
}
