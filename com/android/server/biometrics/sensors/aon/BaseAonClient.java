package com.android.server.biometrics.sensors.aon;

import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.biometrics.sensors.aon.AonProvider;
import com.vivo.framework.aon.IAonServiceCallback;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.NoSuchElementException;
import vendor.vivo.hardware.aon.IAonSensor;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public abstract class BaseAonClient implements IBinder.DeathRecipient {
    public static final int CLIENT_ADDED = 0;
    public static final int CLIENT_CANCELLING = 4;
    public static final int CLIENT_FINISHED = 5;
    public static final int CLIENT_STARTED = 2;
    public static final int CLIENT_WAIT_CANCELED = 3;
    public static final int CLIENT_WAIT_RESTART = 1;
    private static final String TAG = "BaseAonClient";
    private static int sCount = 0;
    protected boolean mAlreadyDone;
    protected Callback mCallback = new Callback() { // from class: com.android.server.biometrics.sensors.aon.BaseAonClient.1
        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
        public void onClientStarted(BaseAonClient clientMonitor) {
            VSlog.d(BaseAonClient.TAG, "base callback onClientStarted called");
        }

        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
        public void onClientFinished(BaseAonClient clientMonitor, boolean success) {
            VSlog.d(BaseAonClient.TAG, "base callback onClientFinished called");
        }
    };
    protected Handler mHandler;
    protected AonProvider.LazyDaemon mLazyDaemon;
    private IAonServiceCallback mListener;
    protected final String mPackageName;
    private final int mSequentialId;
    public int mState;
    protected final int mTargetUserId;
    private IBinder mToken;
    protected boolean mUserCanceled;
    protected AonProvider.UserIdRetriever mUserIdRetriever;

    protected abstract void startHalOperation();

    public interface Callback {
        default void onClientStarted(BaseAonClient clientMonitor) {
        }

        default void onClientFinished(BaseAonClient clientMonitor, boolean success) {
        }

        default void onClientError(BaseAonClient clientMonitor, int errorCode, int otherMessage) {
        }
    }

    public static final class Callbacks implements Callback {
        ArrayList<Callback> mCallbacks = new ArrayList<>();

        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
        public void onClientStarted(BaseAonClient clientMonitor) {
            Iterator<Callback> it = this.mCallbacks.iterator();
            while (it.hasNext()) {
                Callback callback = it.next();
                callback.onClientStarted(clientMonitor);
            }
        }

        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
        public void onClientFinished(BaseAonClient clientMonitor, boolean success) {
            Iterator<Callback> it = this.mCallbacks.iterator();
            while (it.hasNext()) {
                Callback callback = it.next();
                callback.onClientFinished(clientMonitor, success);
            }
        }
    }

    public BaseAonClient(String packageName, int targetUserID, AonProvider.UserIdRetriever userIdRetriever) {
        this.mTargetUserId = targetUserID;
        this.mPackageName = packageName;
        int i = sCount;
        sCount = i + 1;
        this.mSequentialId = i;
        this.mUserIdRetriever = userIdRetriever;
    }

    public BaseAonClient(String PackageName, int targetUserId, IBinder Token, IAonServiceCallback listener, AonProvider.LazyDaemon lazyDaemon, AonProvider.UserIdRetriever userIdRetriever, Handler handler) throws RemoteException {
        this.mLazyDaemon = lazyDaemon;
        this.mPackageName = PackageName;
        this.mTargetUserId = targetUserId;
        this.mListener = listener;
        this.mToken = Token;
        int i = sCount;
        sCount = i + 1;
        this.mSequentialId = i;
        this.mUserIdRetriever = userIdRetriever;
        this.mHandler = handler;
        if (this.mToken != null) {
            try {
                this.mToken.linkToDeath(this, 0);
            } catch (RemoteException e) {
                VSlog.d(getTag(), "failed to link to death");
            }
        }
    }

    public void useHandle(Handler handler) {
        this.mHandler = handler;
    }

    public IAonServiceCallback getListener() {
        return this.mListener;
    }

    public void setCallback(Callback callback) {
        this.mCallback = callback;
    }

    public Callback getCallback() {
        return this.mCallback;
    }

    public IAonSensor getDaemon() {
        return this.mLazyDaemon.getDaemon();
    }

    public int getState() {
        return this.mState;
    }

    public void start(Callback callback, boolean notify) {
        this.mState = 2;
        this.mCallback = callback;
        this.mCallback.onClientStarted(this);
        if (getDaemon() != null) {
            startHalOperation();
        } else {
            VSlog.e(getTag(), "failed to call AonService, HAL imp is null");
            onError(-10, 0);
        }
    }

    public String getTag() {
        return "AonProvider/BaseAonClient";
    }

    protected void stopHalOperation() {
        VSlog.d(getTag(), "this is a default implement, it is called probably the client not support interrupt");
    }

    public int getUserId() {
        return this.mTargetUserId;
    }

    public int getCurrentUserId() {
        return this.mUserIdRetriever.getCurrentUserId();
    }

    @Override // android.os.IBinder.DeathRecipient
    public void binderDied() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.BaseAonClient$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$binderDied$0();
            }
        });
    }

    public String getOwnerString() {
        return this.mPackageName;
    }

    public boolean isAlreadyDone() {
        return this.mAlreadyDone;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX WARN: Multi-variable type inference failed */
    /* renamed from: binderDiedInternal, reason: merged with bridge method [inline-methods] */
    public void lambda$binderDied$0() {
        VSlog.e(getTag(), "Binder died, owner: " + getOwnerString() + ", operation: " + getClass().getName());
        if (this.mAlreadyDone) {
            VSlog.d(getTag(), "Client is already finished");
            return;
        }
        if (this instanceof AonTaskClient) {
            if (this.mCallback != null) {
                this.mCallback.onClientError(this, 3, 0);
                this.mCallback.onClientFinished(this, false);
            }
            this.mToken = null;
            this.mListener = null;
            return;
        }
        if (this instanceof Interruptable) {
            Interruptable client = (Interruptable) this;
            if (this.mState == 2) {
                VSlog.d(getTag(), "Binder died, cancelling client");
                client.cancel();
            } else {
                VSlog.d(getTag(), "Binder died but client is finished or not started, ignoring");
                client.cancelWithoutStart();
            }
        } else {
            getCallback().onClientFinished(this, false);
        }
        this.mToken = null;
        this.mListener = null;
    }

    public void destroy() {
        if (this.mToken != null) {
            try {
                this.mToken.unlinkToDeath(this, 0);
            } catch (NoSuchElementException e) {
                VSlog.e(getTag(), "unlinkToDeath failed", e);
            }
            this.mToken = null;
        }
        this.mListener = null;
        this.mState = 5;
    }

    public IBinder getToken() {
        return this.mToken;
    }

    public boolean canInterrupt() {
        return false;
    }

    protected void onErrorInternal(int error, int otherMessage) {
        if (!this.mUserCanceled && getListener() != null) {
            try {
                getListener().onError(error, otherMessage);
            } catch (RemoteException e) {
                VSlog.d(getTag(), "failed to call onError");
            }
        }
    }

    public void onError(int error, int otherMessage) {
        VSlog.d(getTag(), "Client onError: " + error + ", msg: " + otherMessage);
        if (this.mAlreadyDone) {
            VSlog.d(getTag(), "Client is finished, ignore notify");
            return;
        }
        this.mAlreadyDone = true;
        this.mState = 5;
        onErrorInternal(error, 0);
        if (getCallback() != null) {
            getCallback().onClientFinished(this, false);
        }
        destroy();
    }

    public boolean isInterrupted() {
        return this.mState == 3;
    }

    public void markAsInterrupted() {
        this.mState = 3;
    }

    public String toString() {
        return "{[" + this.mSequentialId + "]" + getClass().getName() + ", TargetUserID: " + this.mTargetUserId + ", PackageName: " + this.mPackageName + ", mState: " + this.mState + ", Token: " + this.mToken + "}";
    }

    public void dump(PrintWriter pw) {
        pw.println(toString());
    }
}
