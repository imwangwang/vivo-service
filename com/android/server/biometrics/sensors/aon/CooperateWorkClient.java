package com.android.server.biometrics.sensors.aon;

import android.os.Handler;
import android.os.IBinder;
import com.android.server.biometrics.sensors.aon.AonProvider;
import com.android.server.biometrics.sensors.aon.BaseAonClient;
import com.android.server.biometrics.sensors.aon.CooperateWorkClient;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.BiConsumer;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CooperateWorkClient extends BaseAonClient implements Interruptable, AuthenticateConsumer, GestureResultConsumer, GazeResultConsumer {
    private static final String BBK_FACEWAKE = "com.bbk.facewake";
    private static final String TAG = "CooperateWorkClient";
    private final BaseAonClient.Callback mClientWrappersListener;
    private final HashMap<Integer, ClientsWrapper> mClients;
    private final FaceUIServiceInternal mFaceUIInternal;
    private final InternalStatusMonitor mInternalStatusMonitor;
    private boolean mIsAONHardwareSupport;

    public CooperateWorkClient(int targetUserID, AonProvider.LazyDaemon lazyDaemon, AonProvider.UserIdRetriever userIdRetriever, FaceUIServiceInternal faceUIInternal, Handler handler, boolean isAONHardwareSupport, InternalStatusMonitor internalStatusMonitor) {
        super(VivoPermissionUtils.OS_PKG, targetUserID, null, null, lazyDaemon, userIdRetriever, handler);
        this.mClientWrappersListener = new BaseAonClient.Callback() { // from class: com.android.server.biometrics.sensors.aon.CooperateWorkClient.1
            @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
            public void onClientStarted(BaseAonClient clientMonitor) {
                VSlog.d(CooperateWorkClient.TAG, clientMonitor.toString() + " started");
                if (clientMonitor instanceof AonTaskClient) {
                    int aonType = ((AonTaskClient) clientMonitor).getType();
                    if (aonType == 1 && CooperateWorkClient.this.mFaceUIInternal != null) {
                        CooperateWorkClient.this.mFaceUIInternal.onAonStarted();
                    }
                }
            }

            @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
            public void onClientFinished(BaseAonClient clientMonitor, boolean success) {
                if (clientMonitor instanceof AonTaskClient) {
                    int aonType = ((AonTaskClient) clientMonitor).getType();
                    if (clientMonitor.equals(CooperateWorkClient.this.mClients.get(Integer.valueOf(aonType)))) {
                        VSlog.d(CooperateWorkClient.TAG, clientMonitor.toString() + "AonTask: " + AonUtils.getAonTaskString(aonType) + " is finished");
                        CooperateWorkClient.this.mClients.put(Integer.valueOf(aonType), null);
                    }
                    if (aonType == 1 && CooperateWorkClient.this.mFaceUIInternal != null) {
                        CooperateWorkClient.this.mFaceUIInternal.onAonFinished();
                    }
                }
                if (CooperateWorkClient.this.isClientsFinished()) {
                    CooperateWorkClient.this.mCallback.onClientFinished(CooperateWorkClient.this, false);
                }
            }
        };
        this.mClients = new HashMap<>();
        this.mFaceUIInternal = faceUIInternal;
        this.mIsAONHardwareSupport = isAONHardwareSupport;
        this.mInternalStatusMonitor = internalStatusMonitor;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isClientsFinished() {
        for (Map.Entry<Integer, ClientsWrapper> e : this.mClients.entrySet()) {
            if (e.getValue() != null) {
                return false;
            }
        }
        return true;
    }

    public void registerClient(int aonType, AonTaskClient aonClient) {
        ClientsWrapper currentClient = this.mClients.get(Integer.valueOf(aonType));
        VSlog.d(TAG, "ClientsWrapper:  " + currentClient);
        if (currentClient == null || currentClient.mState == 4) {
            ClientsWrapper newClient = new ClientsWrapper(aonClient);
            newClient.useHandle(this.mHandler);
            newClient.setCallback(this.mClientWrappersListener);
            this.mClients.put(Integer.valueOf(aonType), newClient);
            return;
        }
        currentClient.wrapperClient(aonClient);
    }

    public void unregisterClient(int aonType, IBinder token) {
        if (this.mClients.containsKey(Integer.valueOf(aonType)) && this.mClients.get(Integer.valueOf(aonType)) != null) {
            ClientsWrapper client = this.mClients.get(Integer.valueOf(aonType));
            client.unWrapperClient(token);
        } else {
            VSlog.d(TAG, "failed to remove client, cause there is no client, problem might occur");
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.Interruptable
    public void cancel() {
        this.mState = 4;
        stopHalOperation();
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void stopHalOperation() {
        this.mClients.forEach(new BiConsumer() { // from class: com.android.server.biometrics.sensors.aon.CooperateWorkClient$$ExternalSyntheticLambda2
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                CooperateWorkClient.lambda$stopHalOperation$0((Integer) obj, (CooperateWorkClient.ClientsWrapper) obj2);
            }
        });
    }

    static /* synthetic */ void lambda$stopHalOperation$0(Integer aontype, ClientsWrapper client) {
        if (client != null) {
            client.cancel();
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    protected void startHalOperation() {
        if (!this.mInternalStatusMonitor.isCameraEnabled()) {
            onError(-11, 0);
        } else {
            this.mClients.forEach(new BiConsumer() { // from class: com.android.server.biometrics.sensors.aon.CooperateWorkClient$$ExternalSyntheticLambda1
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    this.f$0.lambda$startHalOperation$1((Integer) obj, (CooperateWorkClient.ClientsWrapper) obj2);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startHalOperation$1(Integer aontype, ClientsWrapper client) {
        if (client != null && client.mState == 0) {
            client.start(this.mClientWrappersListener, false);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.Interruptable
    public void cancelWithoutStart() {
        this.mState = 5;
        this.mCallback.onClientFinished(this, false);
    }

    @Override // com.android.server.biometrics.sensors.aon.AuthenticateConsumer
    public void onAuthenticate(int faceCount, int result, int otherMessage) {
        ClientsWrapper client = this.mClients.getOrDefault(1, null);
        if (client != null) {
            client.onAuthenticate(faceCount, result, otherMessage);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    public void onError(final int error, final int otherMessage) {
        this.mClients.forEach(new BiConsumer() { // from class: com.android.server.biometrics.sensors.aon.CooperateWorkClient$$ExternalSyntheticLambda3
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                this.f$0.lambda$onError$2(error, otherMessage, (Integer) obj, (CooperateWorkClient.ClientsWrapper) obj2);
            }
        });
        if (isClientsFinished()) {
            this.mState = 5;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onError$2(int error, int otherMessage, Integer aontype, ClientsWrapper client) {
        if (client != null && client.mState != 1 && client.shouldNotifyClient(error, otherMessage)) {
            if (error == -6 || error == -8 || error == -7) {
                if (client.mState != 4) {
                    VSlog.d(TAG, "Unable to cancel client, this only happen to new client " + client.mState);
                    return;
                }
            } else if (this.mFaceUIInternal != null) {
                this.mFaceUIInternal.onAonError(error);
            }
            client.onError(error, otherMessage);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.GestureResultConsumer
    public void onGesture(int sGestureState, int dGestureState, int handDetect, int[] handrect, int handProportion, int otherMessage) {
        ClientsWrapper client = this.mClients.getOrDefault(2, null);
        if (client != null) {
            client.onGesture(sGestureState, dGestureState, handDetect, handrect, handProportion, otherMessage);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.GazeResultConsumer
    public void onGazeDetect(int faceNum, int gazeResult, int otherMessage) {
        ClientsWrapper client = this.mClients.getOrDefault(8, null);
        if (client != null) {
            client.onGazeDetect(faceNum, gazeResult, otherMessage);
        }
    }

    public void onSystemWorking(final boolean systemWorking) {
        this.mClients.forEach(new BiConsumer() { // from class: com.android.server.biometrics.sensors.aon.CooperateWorkClient$$ExternalSyntheticLambda0
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                CooperateWorkClient.lambda$onSystemWorking$3(systemWorking, (Integer) obj, (CooperateWorkClient.ClientsWrapper) obj2);
            }
        });
    }

    static /* synthetic */ void lambda$onSystemWorking$3(boolean systemWorking, Integer aontype, ClientsWrapper client) {
        if (client != null) {
            client.onSystemWorking(systemWorking);
        }
    }

    public boolean isGestureWorking() {
        ClientsWrapper client = this.mClients.getOrDefault(2, null);
        return client != null && client.mState == 2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    class ClientsWrapper extends AonTaskClient implements AuthenticateConsumer, GestureResultConsumer, GazeResultConsumer {
        private static final String TAG = "ClientsWrapper";
        private final ArrayList<BaseAonClient> mAonClients;
        private final BaseAonClient.Callback mAonTasksListener;

        /* renamed from: com.android.server.biometrics.sensors.aon.CooperateWorkClient$ClientsWrapper$1, reason: invalid class name */
        class AnonymousClass1 implements BaseAonClient.Callback {
            AnonymousClass1() {
            }

            @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
            public void onClientFinished(final BaseAonClient clientMonitor, boolean success) {
                ClientsWrapper.this.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.CooperateWorkClient$ClientsWrapper$1$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onClientFinished$0(clientMonitor);
                    }
                });
            }

            /* JADX INFO: Access modifiers changed from: private */
            /* JADX WARN: Multi-variable type inference failed */
            public /* synthetic */ void lambda$onClientFinished$0(BaseAonClient baseAonClient) {
                if (!ClientsWrapper.this.mAonClients.contains(baseAonClient)) {
                    VSlog.d(ClientsWrapper.TAG, "inner client is not exist");
                    return;
                }
                VSlog.d(ClientsWrapper.TAG, "an inner client is finished: " + baseAonClient);
                if (CooperateWorkClient.this.mFaceUIInternal != null) {
                    CooperateWorkClient.this.mFaceUIInternal.onAonResult(2, 0, 0, baseAonClient.getOwnerString());
                }
                ClientsWrapper.this.mAonClients.remove(baseAonClient);
                baseAonClient.destroy();
                if (ClientsWrapper.this.mAonClients.isEmpty()) {
                    if (ClientsWrapper.this.mState == 2 && (baseAonClient instanceof Interruptable)) {
                        VSlog.d(ClientsWrapper.TAG, "cancel current AonTask");
                        ClientsWrapper.this.mState = 4;
                        ((Interruptable) baseAonClient).cancel();
                    } else if (ClientsWrapper.this.mState == 1) {
                        ClientsWrapper.this.mState = 5;
                    }
                    CooperateWorkClient.this.mClientWrappersListener.onClientFinished(ClientsWrapper.this, true);
                }
            }

            @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
            public void onClientError(BaseAonClient clientMonitor, int errorCode, int otherMessage) {
                if (errorCode == 3) {
                    if (CooperateWorkClient.this.mFaceUIInternal != null) {
                        CooperateWorkClient.this.mFaceUIInternal.onAonResult(3, 0, 0, clientMonitor.getOwnerString());
                    }
                } else {
                    VSlog.d(ClientsWrapper.TAG, "an inner client met error: " + clientMonitor + ", errorCode: " + errorCode + ", otherMSG: " + otherMessage);
                    ClientsWrapper.this.onError(errorCode, otherMessage);
                }
            }

            @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
            public void onClientStarted(BaseAonClient clientMonitor) {
                VSlog.d(ClientsWrapper.TAG, "onClientStarted: " + clientMonitor);
                if ((clientMonitor instanceof AonTaskClient) && CooperateWorkClient.this.mFaceUIInternal != null) {
                    ((AonTaskClient) clientMonitor).getType();
                    CooperateWorkClient.this.mFaceUIInternal.onAonResult(1, 1, 0, clientMonitor.getOwnerString());
                }
            }
        }

        public ClientsWrapper(AonTaskClient client) {
            super(VivoPermissionUtils.OS_PKG, client.getUserId(), null, null, client.mLazyDaemon, null, client.getType(), client.mUserIdRetriever, client.mHandler);
            this.mAonClients = new ArrayList<>();
            this.mAonTasksListener = new AnonymousClass1();
            client.setCallback(this.mAonTasksListener);
            this.mAonClients.add(client);
        }

        @Override // com.android.server.biometrics.sensors.aon.AuthenticateConsumer
        public void onAuthenticate(int count, int result, int otherMessage) {
            Iterator<BaseAonClient> it = this.mAonClients.iterator();
            while (it.hasNext()) {
                IBinder.DeathRecipient deathRecipient = (BaseAonClient) it.next();
                if (deathRecipient instanceof AuthenticateConsumer) {
                    ((AuthenticateConsumer) deathRecipient).onAuthenticate(count, result, otherMessage);
                }
            }
        }

        @Override // com.android.server.biometrics.sensors.aon.GestureResultConsumer
        public void onGesture(int sGestureState, int dGestureState, int handDetect, int[] handrect, int handProportion, int otherMessage) {
            Iterator<BaseAonClient> it = this.mAonClients.iterator();
            while (it.hasNext()) {
                IBinder.DeathRecipient deathRecipient = (BaseAonClient) it.next();
                if (deathRecipient instanceof GestureResultConsumer) {
                    ((GestureResultConsumer) deathRecipient).onGesture(sGestureState, dGestureState, handDetect, handrect, handProportion, otherMessage);
                }
            }
        }

        @Override // com.android.server.biometrics.sensors.aon.GazeResultConsumer
        public void onGazeDetect(int faceNum, int gazeResult, int otherMessage) {
            Iterator<BaseAonClient> it = this.mAonClients.iterator();
            while (it.hasNext()) {
                IBinder.DeathRecipient deathRecipient = (BaseAonClient) it.next();
                if (deathRecipient instanceof GazeResultConsumer) {
                    ((GazeResultConsumer) deathRecipient).onGazeDetect(faceNum, gazeResult, otherMessage);
                }
            }
        }

        @Override // com.android.server.biometrics.sensors.aon.AonTaskClient, com.android.server.biometrics.sensors.aon.BaseAonClient
        public void onError(int error, int otherMessage) {
            if (shouldNotifyClient(error, otherMessage)) {
                this.mState = 5;
                if (this.mAonClients.isEmpty()) {
                    VSlog.d(TAG, "No clients for this AonTask: " + AonUtils.getAonTaskString(getType()));
                    CooperateWorkClient.this.mClientWrappersListener.onClientFinished(this, false);
                } else {
                    Iterator<BaseAonClient> it = this.mAonClients.iterator();
                    while (it.hasNext()) {
                        BaseAonClient c = it.next();
                        c.onError(error, otherMessage);
                    }
                }
            }
        }

        public void wrapperClient(BaseAonClient client) {
            Iterator<BaseAonClient> it = this.mAonClients.iterator();
            while (it.hasNext()) {
                BaseAonClient c = it.next();
                if (c.getToken() == client.getToken() && c.mState != 5) {
                    VSlog.d(TAG, "Client already exist, skip");
                    client.destroy();
                    return;
                }
            }
            client.setCallback(this.mAonTasksListener);
            client.useHandle(this.mHandler);
            this.mAonClients.add(client);
            if (this.mState == 2) {
                this.mAonTasksListener.onClientStarted(client);
            }
        }

        private BaseAonClient getClientInternal(IBinder binder) {
            Iterator<BaseAonClient> it = this.mAonClients.iterator();
            while (it.hasNext()) {
                BaseAonClient c = it.next();
                if (c.getToken() == binder) {
                    return c;
                }
            }
            return null;
        }

        public void unWrapperClient(IBinder binder) {
            BaseAonClient client = getClientInternal(binder);
            if (client == null) {
                VSlog.d(TAG, "No client found in the listener");
            } else {
                client.mUserCanceled = true;
                client.onError(-5, 0);
            }
        }

        @Override // com.android.server.biometrics.sensors.aon.AonTaskClient, com.android.server.biometrics.sensors.aon.Interruptable
        public void cancel() {
            if (this.mAonClients.isEmpty()) {
                VSlog.d(TAG, "No listeners for this AonTask: " + AonUtils.getAonTaskString(getType()));
                CooperateWorkClient.this.mClientWrappersListener.onClientFinished(this, false);
            } else {
                Iterator<BaseAonClient> it = this.mAonClients.iterator();
                while (it.hasNext()) {
                    BaseAonClient c = it.next();
                    c.onError(-5, 0);
                }
            }
        }

        @Override // com.android.server.biometrics.sensors.aon.AonTaskClient, com.android.server.biometrics.sensors.aon.Interruptable
        public void cancelWithoutStart() {
            this.mAonClients.clear();
        }

        @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
        public void startHalOperation() {
            if (this.mAonClients.isEmpty()) {
                this.mCallback.onClientFinished(this, false);
            } else {
                BaseAonClient workClient = this.mAonClients.get(0);
                workClient.start(this.mAonTasksListener, true);
            }
        }

        public void onSystemWorking(boolean systemWorking) {
            if (this.mAonClients.isEmpty()) {
                VSlog.d(TAG, "No listeners for this AonTask: " + AonUtils.getAonTaskString(getType()));
                CooperateWorkClient.this.mClientWrappersListener.onClientFinished(this, false);
                return;
            }
            if (systemWorking) {
                if (getType() == 1) {
                    Iterator<BaseAonClient> it = this.mAonClients.iterator();
                    while (it.hasNext()) {
                        BaseAonClient c = it.next();
                        c.onError(-5, 0);
                    }
                    return;
                }
                if (getType() == 2 && this.mState == 2) {
                    VSlog.d(TAG, "Screen off, pause gesture client");
                    this.mState = 1;
                    IBinder.DeathRecipient deathRecipient = (BaseAonClient) this.mAonClients.get(0);
                    if (deathRecipient instanceof Interruptable) {
                        Interruptable client = (Interruptable) deathRecipient;
                        client.cancel();
                        return;
                    }
                    return;
                }
                return;
            }
            if (getType() == 2 && this.mState == 1) {
                VSlog.d(TAG, "Screen on, resume gesture client");
                this.mState = 2;
                start(this.mAonTasksListener, false);
            }
        }
    }
}
