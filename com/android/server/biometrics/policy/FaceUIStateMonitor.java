package com.android.server.biometrics.policy;

import android.app.ActivityTaskManager;
import android.app.IActivityTaskManager;
import android.content.Context;
import android.hardware.display.DisplayManagerInternal;
import android.os.RemoteException;
import android.text.TextUtils;
import android.view.IWindowManager;
import android.view.WindowManagerGlobal;
import com.android.internal.policy.IKeyguardService;
import com.android.server.LocalServices;
import com.android.server.biometrics.sensors.aon.AonInternalSerivce;
import com.vivo.camera.VivoApertureCameraActionImpl;
import com.vivo.face.internal.policy.IFaceUICallback;
import com.vivo.face.internal.policy.IFaceUIService;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import java.io.FileDescriptor;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class FaceUIStateMonitor extends IFaceUICallback.Stub {
    private static final String TAG = "FaceUIStateMonitor";
    private AonInternalSerivce mAonInternal;
    private MonitorCallback mCallback;
    private VivoApertureCameraActionImpl mCameraActionImpl;
    private Context mContext;
    private FingerprintKeyguardInternal mFingerprintUnlockController;
    private IKeyguardService mKeyguardService;
    private IActivityTaskManager mActivityTaskManager = ActivityTaskManager.getService();
    private IWindowManager mWindowManager = WindowManagerGlobal.getWindowManagerService();
    private DisplayManagerInternal mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);

    public interface MonitorCallback {
        void cacheAppLog(List<String> list);

        List<String> getAppBackupLog();

        int getAuthenticationFailedTimes(int i);

        FileDescriptor getMemoryFileDescriptor(int i);
    }

    public FaceUIStateMonitor(Context context, IFaceUIService service, MonitorCallback callback) {
        this.mContext = context;
        this.mCallback = callback;
        this.mCameraActionImpl = new VivoApertureCameraActionImpl(context);
        try {
            service.setFaceUICallback(this);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    public void setKeyguardService(IKeyguardService keyguardService) {
        this.mKeyguardService = keyguardService;
    }

    private FingerprintKeyguardInternal checkFingerprintKeyguardManager() {
        if (this.mFingerprintUnlockController == null) {
            this.mFingerprintUnlockController = (FingerprintKeyguardInternal) LocalServices.getService(FingerprintKeyguardInternal.class);
        }
        return this.mFingerprintUnlockController;
    }

    private AonInternalSerivce checkAonInternalService() {
        if (this.mAonInternal == null) {
            this.mAonInternal = (AonInternalSerivce) LocalServices.getService(AonInternalSerivce.class);
        }
        return this.mAonInternal;
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void hideKeyguard() {
        if (this.mKeyguardService == null) {
            VSlog.e(TAG, "invalid keyguard service while hiding keyguard");
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void showKeyguard() {
        if (this.mKeyguardService == null) {
            VSlog.e(TAG, "invalid keyguard service while showing keyguard");
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void unlockKeyguard(boolean isNativeUnlock) {
        if (this.mKeyguardService == null) {
            VSlog.e(TAG, "invalid keyguard service while unlocking keyguard");
            return;
        }
        try {
            this.mKeyguardService.hideKeyguardByFingerprint(isNativeUnlock ? 7 : 5);
        } catch (RemoteException e) {
            VSlog.e(TAG, "Failed to unlock keyguard", e);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void showStatusBar() {
        if (this.mKeyguardService == null) {
            VSlog.e(TAG, "invalid keyguard service while showing status bar");
            return;
        }
        try {
            this.mKeyguardService.hideKeyguardByFingerprint(8);
        } catch (RemoteException e) {
            VSlog.e(TAG, "Failed to show status bar", e);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void sendMessageToKeyguard(String message, int extra) {
        if (this.mKeyguardService == null) {
            VSlog.e(TAG, "invalid keyguard service while sending message to keyguard");
            return;
        }
        try {
            this.mKeyguardService.sendMessageToKeyguard("faceunlock", message, extra);
        } catch (RemoteException e) {
            VSlog.e(TAG, "Failed to send keyguard message", e);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void blockScreenOn() {
        if (this.mKeyguardService == null) {
            VSlog.e(TAG, "invalid keyguard service while blocking screen on");
        } else {
            this.mDisplayManagerInternal.faceBlockScreenOn(true);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void unblockScreenOn() {
        if (this.mKeyguardService == null) {
            VSlog.e(TAG, "invalid keyguard service while unblocking screen on");
        } else {
            this.mDisplayManagerInternal.faceBlockScreenOn(false);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void sendMessageToFingerprint(int msg, String extra, byte[] array) {
        checkFingerprintKeyguardManager();
        this.mFingerprintUnlockController.onFaceAuthenticated(msg);
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public FileDescriptor getMemoryFileDescriptor(int memorySize) {
        VSlog.i(TAG, "get memory FileDescriptor");
        return this.mCallback.getMemoryFileDescriptor(memorySize);
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public int getAuthenticationFailedTimes(int userId) {
        return this.mCallback.getAuthenticationFailedTimes(userId);
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void cacheLog(List<String> logList) {
        this.mCallback.cacheAppLog(logList);
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public List<String> getBackupLog() {
        return this.mCallback.getAppBackupLog();
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void sendMessageToAon(String msg, int extra) {
        if (checkAonInternalService() != null) {
            this.mAonInternal.sendMessageToAon(msg, extra);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUICallback
    public void openCameraAnimation(String bundle) throws NumberFormatException {
        if (TextUtils.isEmpty(bundle)) {
            return;
        }
        String[] args = bundle.split("\\|");
        int facing = Integer.parseInt(args[0]);
        String cameraId = args[1];
        int cameraState = Integer.parseInt(args[2]);
        String pkg = args[3];
        int apiLevel = Integer.parseInt(args[4]);
        VSlog.i(TAG, "facing:" + facing + ",cameraId:" + cameraId + ",cameraState:" + cameraState + ",pkg:" + pkg + ",apiLevel:" + apiLevel);
        this.mCameraActionImpl.updateFocusedDisplay(cameraId, cameraState, facing, pkg, apiLevel);
    }
}
