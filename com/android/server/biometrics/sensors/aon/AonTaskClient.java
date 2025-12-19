package com.android.server.biometrics.sensors.aon;

import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.biometrics.sensors.aon.AonProvider;
import com.android.server.biometrics.sensors.aon.BaseAonClient;
import com.vivo.framework.aon.IAonServiceCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class AonTaskClient extends BaseAonClient implements Interruptable {
    private static final String TAG = "AonTaskClient";
    private static AonProvider.SystemStateRetriever mSystemStateRetriever;
    private final int mAonType;

    public AonTaskClient(String PackageName, int targetUserId, IBinder Token, IAonServiceCallback callback, AonProvider.LazyDaemon lazyDaemon, BaseAonClient.Callback internalCallback, int type, AonProvider.UserIdRetriever userIdRetriever, Handler handler) {
        super(PackageName, targetUserId, Token, callback, lazyDaemon, userIdRetriever, handler);
        this.mAonType = type;
    }

    public void setSystemStateRetriever(AonProvider.SystemStateRetriever systemStateRetriever) {
        mSystemStateRetriever = systemStateRetriever;
    }

    @Override // com.android.server.biometrics.sensors.aon.Interruptable
    public void cancel() {
        if (getDaemon() == null) {
            VSlog.e(TAG, "failed to get aon aidl service");
            getCallback().onClientError(this, -10, 0);
        } else {
            stopHalOperation();
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.Interruptable
    public void cancelWithoutStart() {
        onError(-5, 0);
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void start(BaseAonClient.Callback callback, boolean notify) {
        this.mCallback = callback;
        if (mSystemStateRetriever != null && mSystemStateRetriever.isSystemWorking()) {
            if (getType() == 1) {
                VSlog.d(TAG, "System is working, cancelled");
                onError(-5, 0);
                return;
            } else if (getType() == 2) {
                VSlog.d(TAG, "gesture client will be running when screen on");
                this.mState = 1;
                return;
            }
        }
        super.start(callback, notify);
    }

    public int getType() {
        return this.mAonType;
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    protected void onErrorInternal(int error, int otherMessage) {
        int temp = error;
        if (error == -5) {
            switch (this.mAonType) {
                case 1:
                    temp = -6;
                    break;
                case 2:
                    temp = -7;
                    break;
                case 8:
                    temp = -8;
                    break;
                default:
                    VSlog.d(TAG, "unknown aontype");
                    break;
            }
        }
        super.onErrorInternal(temp, this.mAonType);
    }

    protected boolean shouldNotifyClient(int errorCode, int otherMessage) {
        if (getType() != 1 && (errorCode == -6 || errorCode == -12)) {
            return false;
        }
        if (getType() == 2 || errorCode != -7) {
            return errorCode != -8 || getType() == 8;
        }
        return false;
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void onError(int errorCode, int otherMessage) {
        if (shouldNotifyClient(errorCode, otherMessage)) {
            super.onError(errorCode, otherMessage);
        }
    }

    public static class AONPreviewClient extends AonTaskClient {
        private static final String TAG = "AONPreviewClient";

        public AONPreviewClient(String packageName, IBinder token, IAonServiceCallback callback, AonProvider.LazyDaemon lazyDaemon, BaseAonClient.Callback internalCallback, AonProvider.UserIdRetriever userIdRetriever, Handler handler) {
            super(packageName, 0, token, callback, lazyDaemon, internalCallback, 16, userIdRetriever, handler);
        }

        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
        public void startHalOperation() {
            try {
                getDaemon().startAonWork(16);
            } catch (RemoteException e) {
                VSlog.e(getTag(), "Hwbinder call startCameraPreview failed. caller: " + this.mPackageName, e);
                getCallback().onClientError(this, -10, 0);
            }
        }

        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
        public void stopHalOperation() {
            try {
                getDaemon().cancelAonWork(16);
                getCallback().onClientFinished(this, true);
            } catch (RemoteException e) {
                VSlog.e(getTag(), "Hwbinder call stopCameraPreview failed. caller: " + this.mPackageName, e);
                getCallback().onClientError(this, -10, 0);
            }
        }

        public void onAONFrameUpdate() {
            if (getListener() != null) {
                try {
                    getListener().onAONFrameUpdate();
                } catch (RemoteException e) {
                    VSlog.e(getTag(), "Failed to notify client PreviewUpdate. caller: " + this.mPackageName, e);
                    getCallback().onClientError(this, -10, 0);
                }
            }
        }

        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
        public boolean canInterrupt() {
            return true;
        }
    }
}
