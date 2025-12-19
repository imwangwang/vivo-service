package com.android.server.biometrics.sensors.aon;

import android.content.Context;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.RemoteException;
import com.vivo.framework.aon.IAonService;
import com.vivo.framework.aon.IAonServiceCallback;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class AonService extends IAonService.Stub {
    private static final String TAG = "AonService";
    private static AonService mInstance;
    private final AonProvider mAonProvider;
    private final Context mContext;
    private final Handler mHandler;

    public AonService(Context context) {
        this.mContext = context;
        HandlerThread thread = new HandlerThread(TAG);
        thread.start();
        this.mHandler = new Handler(thread.getLooper());
        this.mAonProvider = new AonProvider(this.mHandler, this.mContext);
    }

    public boolean isHardwareDetected() throws RemoteException {
        if (this.mAonProvider != null) {
            return this.mAonProvider.isHardwareDetected();
        }
        return false;
    }

    public boolean hasEnrolledFaces(int userId) throws RemoteException {
        if (this.mAonProvider != null) {
            return this.mAonProvider.hasEnrolledFaces(userId);
        }
        return false;
    }

    public void sendHandle(FileDescriptor windowId) throws RemoteException {
        this.mAonProvider.sendHandle(windowId);
    }

    public void sendCommand(int command, int extra, int param, String bundle) throws RemoteException {
        this.mAonProvider.sendCommand(command, extra, param, bundle);
    }

    public void aonAuthenticate(IBinder token, IAonServiceCallback callback, int userId, String opPackageName) throws RemoteException {
        this.mAonProvider.scheduleAuthenticateClient(token, callback, userId, opPackageName);
    }

    public void cancelAonAuthenticate(IBinder token, String opPackageName) throws RemoteException {
        this.mAonProvider.scheduleCancelAonWork(token, 1);
    }

    public void remove(int userId, IAonServiceCallback callback, String opPackageName, IBinder token, int[] enrollmentIds) throws RemoteException {
        this.mAonProvider.scheduleRemove(userId, callback, opPackageName, token, enrollmentIds);
    }

    public void enroll(int userId, IAonServiceCallback callback, IBinder token, String opPackageName) throws RemoteException {
        this.mAonProvider.scheduleAonEnroll(userId, callback, token, opPackageName);
    }

    public void cancelAonEnroll(IBinder token, String opPackageName) throws RemoteException {
        this.mAonProvider.scheduleCancelCurrentClient(token);
    }

    public void setActiveUser(int userId) throws RemoteException {
        this.mAonProvider.setActiveUser(userId);
    }

    public void recognizeGesture(IBinder token, IAonServiceCallback callback, String opPackageName, int mode) throws RemoteException {
        this.mAonProvider.scheduleAonGestureClient(token, callback, mode, opPackageName);
    }

    public void stopRecognizeGesture(IBinder token) throws RemoteException {
        this.mAonProvider.scheduleCancelAonWork(token, 2);
    }

    public void startGazeDetect(IBinder token, IAonServiceCallback callback, String opPackageName) {
        this.mAonProvider.scheduleAonGazeClient(token, callback, opPackageName);
    }

    public void cancelGazeDetect(IBinder token) {
        this.mAonProvider.scheduleCancelAonWork(token, 8);
    }

    public void startPreview(IBinder token, IAonServiceCallback callback, String opPackageName) {
        this.mAonProvider.sheduleAonPreviewClient(token, callback, opPackageName);
    }

    public void cancelPreview(IBinder token) {
        this.mAonProvider.scheduleCancelCurrentClient(token);
    }

    public int getAonWorkGestureTime() {
        return this.mAonProvider.getAonWorkGestureTime();
    }

    public int getAonWorkGazeDetectTime() {
        return this.mAonProvider.getAonWorkGazeDetectTime();
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (this.mContext.checkCallingOrSelfPermission("android.permission.DUMP") != 0) {
            pw.println("Permission Denial: can't dump AonService from pid=" + Binder.getCallingPid() + ", uid=" + Binder.getCallingUid() + " due to missing android.permission.DUMP permission");
        } else {
            VSlog.i(TAG, "dump information");
            this.mAonProvider.dump(pw, args);
        }
    }
}
