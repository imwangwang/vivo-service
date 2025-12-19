package com.android.server.biometrics.sensors.aon;

import android.hardware.face.Face;
import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.biometrics.sensors.aon.AonProvider;
import com.android.server.biometrics.sensors.aon.BaseAonClient;
import com.vivo.framework.aon.IAonServiceCallback;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AonEnumerateClient extends BaseAonClient implements EnumerateConsumer {
    private static final String TAG = "AonEnumerateClient";
    private BaseAonClient.Callback mAonRemovalClientListener;
    private boolean mDoCleanUp;
    private List<Face> mSystemFaces;

    public AonEnumerateClient(String packageName, int targetUserId, IBinder token, IAonServiceCallback callback, AonProvider.LazyDaemon lazyDaemon, AonProvider.UserIdRetriever userIdRetriever, Handler handler, List<Face> systemFaces, boolean doCleanUp) {
        super(packageName, targetUserId, token, callback, lazyDaemon, userIdRetriever, handler);
        this.mAonRemovalClientListener = new BaseAonClient.Callback() { // from class: com.android.server.biometrics.sensors.aon.AonEnumerateClient.1
            @Override // com.android.server.biometrics.sensors.aon.BaseAonClient.Callback
            public void onClientFinished(BaseAonClient clientMonitor, boolean success) {
                AonEnumerateClient.this.mCallback.onClientFinished(AonEnumerateClient.this, success);
            }
        };
        this.mSystemFaces = systemFaces;
        this.mDoCleanUp = doCleanUp;
    }

    @Override // com.android.server.biometrics.sensors.aon.BaseAonClient
    protected void startHalOperation() {
        try {
            getDaemon().enumerateEnrollments();
        } catch (RemoteException e) {
            VSlog.e(TAG, "HwBinder call enumerateEnrollments failed", e);
            onError(-10, 0);
        }
    }

    @Override // com.android.server.biometrics.sensors.aon.EnumerateConsumer
    public void onFaceEumuerated(int[] faceIds) {
        if (!this.mDoCleanUp) {
            this.mCallback.onClientFinished(this, true);
            return;
        }
        List<Integer> removedFaceIds = new ArrayList<>();
        if (this.mSystemFaces == null) {
            VSlog.e(TAG, "Failed to get system faces");
            this.mCallback.onClientFinished(this, false);
            return;
        }
        if (this.mSystemFaces.size() != faceIds.length) {
            VSlog.w(TAG, "unmatched enumerated sizes");
        }
        this.mSystemFaces.size();
        for (int i = 0; i < faceIds.length && faceIds[i] != 0; i++) {
            if (AonUtils.containsFaceId(this.mSystemFaces, faceIds[i]) < 0) {
                VSlog.d(TAG, "unknow aon face Id, wait for remove");
                removedFaceIds.add(Integer.valueOf(faceIds[i]));
            }
        }
        if (removedFaceIds.size() != 0) {
            AonRemovalClient client = new AonRemovalClient(this.mPackageName, this.mTargetUserId, getToken(), getListener(), this.mLazyDaemon, this.mUserIdRetriever, removedFaceIds.stream().mapToInt(new ToIntFunction() { // from class: com.android.server.biometrics.sensors.aon.AonEnumerateClient$$ExternalSyntheticLambda0
                @Override // java.util.function.ToIntFunction
                public final int applyAsInt(Object obj) {
                    return ((Integer) obj).intValue();
                }
            }).toArray(), this.mHandler);
            client.start(this.mAonRemovalClientListener, true);
        } else {
            this.mCallback.onClientFinished(this, true);
        }
    }
}
