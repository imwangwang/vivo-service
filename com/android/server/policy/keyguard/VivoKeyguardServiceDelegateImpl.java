package com.android.server.policy.keyguard;

import android.content.Context;
import android.hardware.biometrics.face.FaceKeyguardInternal;
import android.view.KeyEvent;
import com.android.internal.policy.IKeyguardService;
import com.android.server.LocalServices;
import com.android.server.biometrics.keyguard.FaceUnlockController;
import com.android.server.biometrics.keyguard.FingerprintUnlockController;
import com.android.server.notification.NotificationManagerInternal;
import com.android.server.wm.SnapshotWindow;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.services.vivolight.VivoLightManagerInternal;

/* loaded from: classes.dex */
public final class VivoKeyguardServiceDelegateImpl implements IVivoKeyguardServiceDelegate {
    private static final String TAG = "VivoKeyguardServiceDelegateImpl";
    private Context mContext;
    private FaceKeyguardInternal mFaceUnlockController;
    private FingerprintKeyguardInternal mFingerprintUnlockController;
    private KeyguardServiceDelegate mKeyguardServiceDelegate;
    private NotificationManagerInternal mNotificationManagerInternal;
    private SnapshotWindow mSnapshotWin;
    private VivoLightManagerInternal mVivoLightManagerInternal;

    public VivoKeyguardServiceDelegateImpl(Context context, KeyguardServiceDelegate keyguardServiceDelegate) {
        this.mContext = context;
        this.mKeyguardServiceDelegate = keyguardServiceDelegate;
        this.mFaceUnlockController = new FaceUnlockController(context);
        LocalServices.addService(FaceKeyguardInternal.class, this.mFaceUnlockController);
        this.mFingerprintUnlockController = new FingerprintUnlockController(context);
        LocalServices.addService(FingerprintKeyguardInternal.class, this.mFingerprintUnlockController);
    }

    public void setKeyguardService(IKeyguardService keyguardService) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.setKeyguardService(keyguardService);
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.setKeyguardService(keyguardService);
        }
    }

    public void onBootCompleted() {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onBootCompleted();
        }
    }

    public void onSystemReady() {
        if (this.mSnapshotWin == null) {
            this.mSnapshotWin = SnapshotWindow.getInstance(this.mContext);
        }
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onSystemReady();
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onSystemReady();
        }
    }

    public void setCurrentUser(int newUserId) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.setCurrentUser(newUserId);
        }
        if (this.mSnapshotWin != null) {
            this.mSnapshotWin.setCurrentUser(newUserId);
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.setCurrentUser(newUserId);
        }
    }

    public void onStartedWakingUp(int why) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onStartedWakingUp(why);
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onStartedWakingUp();
        }
        if (this.mSnapshotWin != null) {
            this.mSnapshotWin.onStartedWakingUp(why);
        }
    }

    public void onFinishedWakingUp() {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onFinishedWakingUp();
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onFinishedWakingUp();
        }
        if (this.mSnapshotWin != null) {
            this.mSnapshotWin.onFinishedWakingUp();
        }
    }

    public void onScreenTurningOff() {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onScreenTurningOff();
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onScreenTurningOff();
        }
    }

    public void onScreenTurnedOff() {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onScreenTurnedOff();
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onScreenTurnedOff();
        }
    }

    public void onScreenTurningOn() {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onScreenTurningOn();
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onScreenTurningOn();
        }
    }

    public void onScreenTurnedOn() {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onScreenTurnedOn();
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onScreenTurnedOn();
        }
    }

    public void onStartedGoingToSleep(int why) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onStartedGoingToSleep(why);
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onStartedGoingToSleep(why);
        }
        if (this.mSnapshotWin != null) {
            this.mSnapshotWin.onStartedGoingToSleep();
        }
    }

    public void onFinishedGoingToSleep(int why, boolean cameraGestureTriggered) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onFinishedGoingToSleep(why, cameraGestureTriggered);
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onFinishedGoingToSleep(why, cameraGestureTriggered);
        }
        if (this.mSnapshotWin != null) {
            this.mSnapshotWin.onFinishedGoingToSleep();
        }
    }

    public void onKeyguardShown(boolean showing) throws InterruptedException {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onKeyguardShown(showing);
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onKeyguardShown(showing);
        }
        if (this.mSnapshotWin != null) {
            this.mSnapshotWin.onKeyguardShown(showing);
        }
        if (this.mNotificationManagerInternal == null) {
            this.mNotificationManagerInternal = (NotificationManagerInternal) LocalServices.getService(NotificationManagerInternal.class);
        }
        this.mNotificationManagerInternal.updateZenModeNotification(showing);
        if (this.mVivoLightManagerInternal == null) {
            this.mVivoLightManagerInternal = (VivoLightManagerInternal) LocalServices.getService(VivoLightManagerInternal.class);
        }
        if (this.mVivoLightManagerInternal != null) {
            this.mVivoLightManagerInternal.displayUnlockCallback(showing);
        }
    }

    public void onKeyguardOccluded(boolean occluded) {
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onKeyguardOccluded(occluded);
        }
    }

    public void setNonDefaultDisplayOccluded(boolean isOccluded, int displayId) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onKeyguardOccluded(isOccluded);
        }
    }

    public void onTakeScreenshot() {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onTakeScreenshot();
        }
    }

    public void onSystemKey(KeyEvent event, boolean showing) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onSystemKey(event, showing);
        }
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onKeyEvent(event);
        }
        VivoSensorImpl.getInstance(this.mContext).onKeyEvent(event, showing);
    }

    public void onKeyguardMsgChanged(String msgType, String msg, String extra) {
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onKeyguardMsgChanged(msgType, msg, extra);
        }
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onKeyguardMsgChanged(msgType, msg, extra);
        }
    }

    public void onSoftKeyboardShown(boolean shown) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onSoftKeyboardShown(shown);
        }
    }

    public void onFingerprintCanBeTouch(boolean canBeTouch) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onFingerprintCanBeTouch(canBeTouch);
        }
    }

    public void onBootMessageDialogShown(boolean shown) {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.onBootMessageDialogShown(shown);
        }
    }

    public void bindFingerprintKeyguardService() {
        if (this.mFingerprintUnlockController != null) {
            this.mFingerprintUnlockController.bindFingerprintKeyguardService();
        }
    }

    public void bindFaceUIService() {
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.bindFaceUIService();
        }
    }

    public void wakeUpFromPowerKey(long eventTime, boolean wakeInTheaterMode) {
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.wakeUpFromPowerKey(eventTime);
        }
    }

    public void wakeUpFromAiKey(long eventTime, boolean wakeInTheaterMode) {
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.wakeUpFromAiKey(eventTime);
        }
    }

    public void onUnlockReason(int reason) {
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.reportDeviceUnlockReason(reason);
        }
    }

    public void ensureBiometricsReady() {
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.ensureBiometricsReady();
        }
    }
}
