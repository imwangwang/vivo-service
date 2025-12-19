package com.android.server.biometrics.policy;

import android.content.Context;
import android.os.IBinder;
import android.os.RemoteException;
import android.view.KeyEvent;
import com.android.internal.policy.IKeyguardService;
import com.android.server.biometrics.policy.FaceUIStateMonitor;
import com.vivo.face.internal.policy.IFaceUICallback;
import com.vivo.face.internal.policy.IFaceUIService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class FaceUIServiceWrapper implements IFaceUIService {
    private static final String TAG = "FaceUIServiceWrapper";
    private FaceUIStateMonitor mFaceUIStateMonitor;
    private IFaceUIService mService;

    public FaceUIServiceWrapper(Context context, IFaceUIService service, FaceUIStateMonitor.MonitorCallback callback) {
        this.mService = service;
        this.mFaceUIStateMonitor = new FaceUIStateMonitor(context, service, callback);
    }

    public void setKeyguardService(IKeyguardService keyguardService) {
        this.mFaceUIStateMonitor.setKeyguardService(keyguardService);
    }

    @Override // android.os.IInterface
    public IBinder asBinder() {
        return this.mService.asBinder();
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void setFaceUICallback(IFaceUICallback callback) {
        try {
            this.mService.setFaceUICallback(callback);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void startAuthenticate(IBinder token, String opPackageName) {
        try {
            this.mService.startAuthenticate(token, opPackageName);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void cancelAuthenticate(IBinder token, String opPackageName) {
        try {
            this.mService.cancelAuthenticate(token, opPackageName);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onAuthenticationSucceeded(int faceId, int userId) {
        try {
            this.mService.onAuthenticationSucceeded(faceId, userId);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onAuthenticationFailed(int failedTimes) {
        try {
            this.mService.onAuthenticationFailed(failedTimes);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onAcquired(int acquiredInfo, int vendorCode) {
        try {
            this.mService.onAcquired(acquiredInfo, vendorCode);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onError(int error, int vendorCode) {
        try {
            this.mService.onError(error, vendorCode);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onRemoved() {
        try {
            this.mService.onRemoved();
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onFaceAlgorithmResult(int command, int result, int extras, String bundle) {
        try {
            this.mService.onFaceAlgorithmResult(command, result, extras, bundle);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onHidlServiceDied() {
        try {
            this.mService.onHidlServiceDied();
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void sendCommand(int command, int extra, String bundle) {
        try {
            this.mService.sendCommand(command, extra, bundle);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onEnrollmentStateChanged(boolean started) {
        try {
            this.mService.onEnrollmentStateChanged(started);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onSystemTime(long elapsedRealtime, int what) {
        try {
            this.mService.onSystemTime(elapsedRealtime, what);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void setCurrentUser(int currentUser) {
        try {
            this.mService.setCurrentUser(currentUser);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onSystemReady() {
        try {
            this.mService.onSystemReady();
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onKeyguardShown(boolean shown) {
        try {
            this.mService.onKeyguardShown(shown);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onKeyguardOccluded(boolean occluded) {
        try {
            this.mService.onKeyguardOccluded(occluded);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onKeyguardMsgChanged(String msgType, String msg, String extra) {
        try {
            this.mService.onKeyguardMsgChanged(msgType, msg, extra);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onScreenTurnedOff() {
        try {
            this.mService.onScreenTurnedOff();
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onScreenTurnedOn() {
        try {
            this.mService.onScreenTurnedOn();
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onKeyEvent(KeyEvent event) {
        try {
            this.mService.onKeyEvent(event);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void wakeUpFromPowerKey(long eventTime) {
        try {
            this.mService.wakeUpFromPowerKey(eventTime);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void wakeUpFromAiKey(long eventTime) {
        try {
            this.mService.wakeUpFromAiKey(eventTime);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onDisplayStateChanged(int displayId, int state, int backlight) {
        try {
            this.mService.onDisplayStateChanged(displayId, state, backlight);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void reportDeviceUnlockReason(int reason) {
        try {
            this.mService.reportDeviceUnlockReason(reason);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onAonStarted() {
        try {
            this.mService.onAonStarted();
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onAonFinished() {
        try {
            this.mService.onAonFinished();
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onAonResult(int aonType, int result, int extra, String bundle) {
        try {
            this.mService.onAonResult(aonType, result, extra, bundle);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onAonError(int error) {
        try {
            this.mService.onAonError(error);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }

    @Override // com.vivo.face.internal.policy.IFaceUIService
    public void onAonMessage(String message, int what) {
        try {
            this.mService.onAonMessage(message, what);
        } catch (RemoteException re) {
            VSlog.e(TAG, "Remote Exception", re);
        }
    }
}
