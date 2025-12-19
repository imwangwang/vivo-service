package com.android.server.biometrics.keyguard;

import android.content.Context;
import android.hardware.biometrics.face.FaceKeyguardInternal;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.view.KeyEvent;
import com.android.internal.policy.IKeyguardService;
import com.android.server.biometrics.policy.FaceUIServiceDelegate;
import com.android.server.biometrics.policy.FaceUIServiceWrapper;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.face.common.data.Config;
import com.vivo.face.common.state.KeyguardState;
import java.io.FileDescriptor;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class FaceUnlockController implements FaceKeyguardInternal, FaceUIServiceDelegate.DelegateCallback {
    private static final boolean DEBUG = true;
    private static int DISPLAY_ID_SECONDARY = 4096;
    private static final int DISPLAY_ID_SECONDARY_FLIP = 1;
    private static final String TAG = "FaceUnlockController";
    private Context mContext;
    private IKeyguardService mKeyguardService;
    private KeyguardState mKeyguardState = new KeyguardState();
    private FaceUIServiceDelegate mServiceDelegate;
    private FaceUIServiceWrapper mServiceWrapper;

    public FaceUnlockController(Context context) {
        this.mContext = context;
        this.mServiceDelegate = FaceUIServiceDelegate.getInstance(context);
        this.mServiceDelegate.registerCallback(this);
        if ("flip".equals(SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, "phone"))) {
            DISPLAY_ID_SECONDARY = 1;
        }
    }

    private String isServiceWrapperValid() {
        String state = this.mServiceWrapper != null ? " (service connected)" : " (service disconnected)";
        return state;
    }

    public void ensureBiometricsReady() {
        VSlog.d(TAG, "ensureBiometricsReady");
        Config.intProperties(this.mContext);
    }

    public void bindFaceUIService() {
        VSlog.d(TAG, "bindFaceUIService");
        this.mServiceDelegate.bindFaceUIService();
    }

    public void onSystemReady() {
        VSlog.d(TAG, "onSystemReady" + isServiceWrapperValid());
        this.mKeyguardState.mSystemReady = true;
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onSystemReady();
        }
        Config.intProperties(this.mContext);
    }

    public void setKeyguardService(IKeyguardService keyguardService) {
        VSlog.d(TAG, "setKeyguardService " + (keyguardService != null) + isServiceWrapperValid());
        this.mKeyguardService = keyguardService;
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.setKeyguardService(keyguardService);
        }
    }

    public void setCurrentUser(int newUserId) {
        VSlog.d(TAG, "setCurrentUser " + newUserId + isServiceWrapperValid());
        this.mKeyguardState.mCurrentUser = newUserId;
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.setCurrentUser(newUserId);
        }
    }

    public void onKeyguardShown(boolean shown) {
        VSlog.d(TAG, "onKeyguardShown " + shown);
        this.mKeyguardState.mKeyguardShown = shown;
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onKeyguardShown(shown);
        }
    }

    public void onKeyguardOccluded(boolean occluded) {
        VSlog.d(TAG, "onKeyguardOccluded " + occluded);
        this.mKeyguardState.mKeyguardOccluded = occluded;
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onKeyguardOccluded(occluded);
        }
    }

    public void onKeyguardMsgChanged(String msgType, String msg, String extra) {
        VSlog.d(TAG, "onKeyguardMsgChanged " + msgType + " " + msg);
        this.mKeyguardState.mKeyguardMsgType = msgType;
        this.mKeyguardState.mKeyguardMsg = msg;
        this.mKeyguardState.mKeyguardMsgExtra = extra;
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onKeyguardMsgChanged(msgType, msg, extra);
        }
    }

    public void onScreenTurnedOff() {
        VSlog.d(TAG, "onScreenTurnedOff" + isServiceWrapperValid());
        this.mKeyguardState.mScreenState = 2;
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onScreenTurnedOff();
        }
    }

    public void onScreenTurnedOn() {
        VSlog.d(TAG, "onScreenTurnedOn" + isServiceWrapperValid());
        this.mKeyguardState.mScreenState = 4;
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onScreenTurnedOn();
        }
    }

    public void onKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();
        int action = event.getAction();
        VSlog.d(TAG, "onKeyEvent " + keyCode + " action " + action);
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onKeyEvent(event);
        }
    }

    public void wakeUpFromPowerKey(long eventTime) {
        VSlog.d(TAG, "wakeUpFromPowerKey" + isServiceWrapperValid());
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.wakeUpFromPowerKey(eventTime);
        }
    }

    public void wakeUpFromAiKey(long eventTime) {
        VSlog.d(TAG, "wakeUpFromAiKey");
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.wakeUpFromAiKey(eventTime);
        }
    }

    public void reportDeviceUnlockReason(int reason) {
        VSlog.d(TAG, "unlockReason reason " + reason);
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.reportDeviceUnlockReason(reason);
        }
    }

    public void onDisplayStateChanged(int displayId, int state, int backlight) {
        if (displayId == 0) {
            if (state != this.mKeyguardState.mPrimaryDisplayState || ((backlight <= 0 && this.mKeyguardState.mPrimaryDisplayBacklight > 0) || (backlight > 0 && this.mKeyguardState.mPrimaryDisplayBacklight <= 0))) {
                onDisplayStateChangedInternal(0, state, backlight);
            }
            this.mKeyguardState.mPrimaryDisplayState = state;
            this.mKeyguardState.mPrimaryDisplayBacklight = backlight;
            return;
        }
        if (DISPLAY_ID_SECONDARY == displayId) {
            if (state != this.mKeyguardState.mSecondaryDisplayState || ((backlight <= 0 && this.mKeyguardState.mSecondaryDisplayBacklight > 0) || (backlight > 0 && this.mKeyguardState.mSecondaryDisplayBacklight <= 0))) {
                onDisplayStateChangedInternal(DISPLAY_ID_SECONDARY, state, backlight);
            }
            this.mKeyguardState.mSecondaryDisplayState = state;
            this.mKeyguardState.mSecondaryDisplayBacklight = backlight;
        }
    }

    private void onDisplayStateChangedInternal(int displayId, int state, int backlight) {
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onDisplayStateChanged(displayId, state, backlight);
        }
    }

    public void onStartedGoingToSleep(int why) {
        VSlog.d(TAG, "onStartedGoingToSleep " + why);
        this.mKeyguardState.mInteractiveState = 3;
        this.mServiceDelegate.rebindFaceUIServiceIfNeeded();
    }

    @Override // com.android.server.biometrics.policy.FaceUIServiceDelegate.DelegateCallback
    public void onServiceDisconnected() {
        this.mServiceWrapper = null;
    }

    @Override // com.android.server.biometrics.policy.FaceUIServiceDelegate.DelegateCallback
    public void onServiceConnected(FaceUIServiceWrapper service, FileDescriptor fileDescriptor) {
        this.mServiceWrapper = service;
        if (this.mServiceWrapper == null) {
            VSlog.e(TAG, "Opps! Invalid faceui service");
            return;
        }
        if (this.mKeyguardService != null) {
            this.mServiceWrapper.setKeyguardService(this.mKeyguardService);
        }
        if (this.mKeyguardState.mSystemReady) {
            this.mServiceWrapper.onSystemReady();
            if (this.mKeyguardState.mCurrentUser != -10000) {
                this.mServiceWrapper.setCurrentUser(this.mKeyguardState.mCurrentUser);
            }
            if (this.mKeyguardState.mScreenState == 4) {
                this.mServiceWrapper.onScreenTurnedOn();
            }
            if (this.mKeyguardState.mScreenState == 2) {
                this.mServiceWrapper.onScreenTurnedOff();
            }
        }
        if (this.mKeyguardState.mKeyguardShown) {
            this.mServiceWrapper.onKeyguardShown(this.mKeyguardState.mKeyguardShown);
        }
        if (this.mKeyguardState.mKeyguardOccluded) {
            this.mServiceWrapper.onKeyguardOccluded(this.mKeyguardState.mKeyguardOccluded);
        }
        if (this.mKeyguardState.mPrimaryDisplayState != 0) {
            this.mServiceWrapper.onDisplayStateChanged(0, this.mKeyguardState.mPrimaryDisplayState, this.mKeyguardState.mPrimaryDisplayBacklight);
        }
        if (this.mKeyguardState.mSecondaryDisplayState != 0) {
            this.mServiceWrapper.onDisplayStateChanged(DISPLAY_ID_SECONDARY, this.mKeyguardState.mSecondaryDisplayState, this.mKeyguardState.mSecondaryDisplayBacklight);
        }
        if (!TextUtils.isEmpty(this.mKeyguardState.mKeyguardMsgType)) {
            this.mServiceWrapper.onKeyguardMsgChanged(this.mKeyguardState.mKeyguardMsgType, this.mKeyguardState.mKeyguardMsg, this.mKeyguardState.mKeyguardMsgExtra);
        }
    }

    public void onFinishedGoingToSleep(int why, boolean cameraGestureTriggered) {
        VSlog.d(TAG, "onFinishedGoingToSleep " + why);
        this.mKeyguardState.mInteractiveState = 4;
    }

    public void onStartedWakingUp() {
        VSlog.d(TAG, "onStartedWakingUp");
        this.mKeyguardState.mInteractiveState = 1;
    }

    public void onFinishedWakingUp() {
        VSlog.d(TAG, "onFinishedWakingUp");
        this.mKeyguardState.mInteractiveState = 2;
    }

    public void onScreenTurningOff() {
        VSlog.d(TAG, "onScreenTurningOff");
        this.mKeyguardState.mScreenState = 1;
    }

    public void onScreenTurningOn() {
        VSlog.d(TAG, "onScreenTurningOn");
        this.mKeyguardState.mScreenState = 3;
    }
}
