package com.android.server.display;

import android.content.Context;
import android.hardware.display.DisplayManagerInternal;
import android.os.Handler;
import com.android.server.LocalServices;
import com.android.server.biometrics.keyguard.FingerprintUnlockController;
import com.android.server.display.VivoDisplayModuleController;
import com.android.server.wm.SnapshotWindow;
import com.vivo.fingerprint.analysis.AnalysisManager;
import com.vivo.fingerprint.external.VSlog;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import com.vivo.fingerprint.ui.DisplayStateFetcher;
import com.vivo.fingerprint.ui.FingerprintUiManagerInternal;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;

/* loaded from: classes.dex */
public class FingerprintDisplayController {
    private static final String TAG = "FingerprintDisplayController";
    private Context mContext;
    private DisplayPowerController mDisplayPowerController;
    private FingerprintKeyguardInternal mFingerprintKeyguard;
    private FingerprintUiManagerInternal mFingerprintUiManager;
    private Handler mHandler;
    private DisplayManagerInternal.DisplayPowerRequest mPowerRequest;
    private DisplayPowerState mPowerState;
    private boolean mRestoreScreenBrightnessEarly;
    private SnapshotWindow mSnapshotWin;
    private VivoSensorImpl mVivoSensorImpl;
    private float mAnimatedBrightness = -1.0f;
    private float mFinalBrightness = 0.0f;

    public FingerprintDisplayController(Context context, Handler handler, DisplayPowerController dpc, VivoSensorImpl vivoSensorImpl) {
        this.mContext = context;
        this.mDisplayPowerController = dpc;
        this.mHandler = handler;
        this.mVivoSensorImpl = vivoSensorImpl;
        checkFingerprintUi();
        checkFingerprintKeyguard();
    }

    public void setStateAndRequest(DisplayPowerState powerState, DisplayManagerInternal.DisplayPowerRequest powerRequest) {
        this.mPowerState = powerState;
        this.mPowerRequest = powerRequest;
    }

    private FingerprintUiManagerInternal checkFingerprintUi() {
        if (this.mFingerprintUiManager == null) {
            this.mFingerprintUiManager = (FingerprintUiManagerInternal) LocalServices.getService(FingerprintUiManagerInternal.class);
        }
        return this.mFingerprintUiManager;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public FingerprintKeyguardInternal checkFingerprintKeyguard() {
        if (this.mFingerprintKeyguard == null) {
            this.mFingerprintKeyguard = (FingerprintKeyguardInternal) LocalServices.getService(FingerprintKeyguardInternal.class);
        }
        return this.mFingerprintKeyguard;
    }

    public void notifyFingerprintFloat(float brightness, int flag) {
        int lcmBrightness;
        if (SensorConfig.isMultilevel()) {
            lcmBrightness = SensorConfig.algo2Lcm(brightness);
            if (SensorConfig.supportUnifiedMapping()) {
                lcmBrightness = SensorConfig.nit2RealLcm(SensorConfig.lcm2nit(lcmBrightness));
            }
        } else {
            lcmBrightness = SensorConfig.lcmFloat2LcmInt(brightness);
        }
        this.mFinalBrightness = brightness;
        boolean screenOffNotify = flag == 0;
        if (this.mFingerprintUiManager != null) {
            if (screenOffNotify && this.mDisplayPowerController.mUseAutoBrightness) {
                this.mFinalBrightness = 0.0f;
            }
            VSlog.d(TAG, "onAutoBrightness [" + lcmBrightness + ", " + this.mFinalBrightness + "] " + this.mDisplayPowerController.mUseAutoBrightness + ", " + (screenOffNotify ? "sceen off" : "sensor Change"));
            if (this.mPowerState == null) {
                VSlog.w(TAG, "sensor brightness changed, send failed");
            } else if (screenOffNotify && this.mDisplayPowerController.mUseAutoBrightness) {
                this.mPowerState.mSensorScreenBrightness = -1.0f;
            } else if (SensorConfig.supportUnifiedMapping()) {
                this.mPowerState.mSensorScreenBrightness = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(SensorConfig.algo2Lcm(brightness)));
            } else {
                this.mPowerState.mSensorScreenBrightness = brightness;
            }
            this.mFingerprintUiManager.onAutoBrightness(lcmBrightness, this.mDisplayPowerController.mUseAutoBrightness);
        }
    }

    public void onAnimateScreenBrightness(float target, float rate) {
        if (this.mAnimatedBrightness > 0.0f || target <= 0.0f) {
            if (this.mAnimatedBrightness > 0.0f && target <= 0.0f) {
                this.mAnimatedBrightness = target;
                return;
            }
            return;
        }
        this.mAnimatedBrightness = target;
        FingerprintKeyguardInternal fk = checkFingerprintKeyguard();
        if (fk != null) {
            fk.onFingerprintWakeUpFinished();
        }
    }

    public boolean shouldSetScreenState(int state) {
        FingerprintKeyguardInternal fk = checkFingerprintKeyguard();
        return fk == null || state != 1 || !fk.isNeedBlockBrightness() || fk.isFingerprintWakingUp() || this.mPowerState.getScreenState() == 0;
    }

    public void closeColorFade() {
        if (!this.mDisplayPowerController.mColorFadeEnabled) {
            return;
        }
        if (this.mDisplayPowerController.mColorFadeOnAnimator.isStarted()) {
            this.mDisplayPowerController.mColorFadeOnAnimator.end();
        }
        if (this.mPowerState != null && this.mPowerState.getColorFadeLevel() != 1.0f) {
            VSlog.d(TAG, "Fingerprint wake up remove colorFade");
            this.mPowerState.setColorFadeLevel(1.0f);
            this.mPowerState.dismissColorFade();
        }
    }

    public void dismissColorFadeIfNeed() {
        FingerprintKeyguardInternal fk = checkFingerprintKeyguard();
        if (this.mSnapshotWin == null) {
            this.mSnapshotWin = SnapshotWindow.getInstance(this.mContext);
        }
        if (fk != null && fk.isFingerprintWakingUp() && (this.mSnapshotWin == null || !this.mSnapshotWin.isGoogleUnlock())) {
            VSlog.i(TAG, "dismissColorFadeIfNeed ");
            restoreBrightnessForFinger();
            closeColorFade();
            this.mRestoreScreenBrightnessEarly = true;
        }
        if (this.mSnapshotWin != null && this.mSnapshotWin.snapshotWinIsVisible() && this.mSnapshotWin.isFpAuthSuccess() && this.mRestoreScreenBrightnessEarly) {
            VSlog.i(TAG, "dismissColorFadeIfNeed restoreScreenBrightness_update");
            this.mRestoreScreenBrightnessEarly = false;
            this.mPowerState.restoreScreenBrightness_update();
        }
    }

    public void prepareDisplay() {
        if (!this.mHandler.getLooper().isCurrentThread()) {
            VSlog.w(TAG, "prepareDisplay must be called in power manager thread.");
        } else {
            VSlog.i(TAG, "prepareDisplay");
            setAutoBrightnessEnable(true);
        }
    }

    public void updateDisplay() {
        if (!this.mHandler.getLooper().isCurrentThread()) {
            VSlog.d(TAG, "updateDisplay must called in power manager thread.");
            return;
        }
        VSlog.i(TAG, "updateDisplay1");
        if (this.mPowerState.getScreenState() != 2) {
            this.mPowerState.setScreenState(2, 100);
            VSlog.i(TAG, "updateDisplay set STATE_ON");
        }
        restoreBrightnessForFinger();
        closeColorFade();
        this.mRestoreScreenBrightnessEarly = false;
        this.mPowerState.restoreScreenBrightness_update();
    }

    public void setScreenStateWithoutNotify(final int state) {
        if (!this.mHandler.getLooper().isCurrentThread()) {
            VSlog.d(TAG, "setScreenStateWithoutNotify must called in power manager thread.");
            return;
        }
        this.mPowerState.setScreenStateFingerprint(state);
        if (this.mHandler.getLooper().isCurrentThread()) {
            setAutoBrightnessEnable(state == 2);
        } else {
            this.mHandler.post(new Runnable() { // from class: com.android.server.display.FingerprintDisplayController.1
                @Override // java.lang.Runnable
                public void run() {
                    FingerprintDisplayController.this.setAutoBrightnessEnable(state == 2);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setAutoBrightnessEnable(boolean enable) {
        int currentState = this.mPowerState.getScreenState();
        if (currentState == 2) {
            VSlog.w(TAG, "current state isn't off.");
            return;
        }
        float currentBrightness = this.mPowerState.getScreenBrightness();
        if (currentBrightness > 0.0f) {
            VSlog.d(TAG, "current brightness is light");
            return;
        }
        if (this.mPowerRequest == null) {
            VSlog.d(TAG, "mPowerRequest, can not judge autoBrightness mod.");
            return;
        }
        if (!this.mDisplayPowerController.mUseAutoBrightness && enable) {
            this.mVivoSensorImpl.getFingerprintBrightness();
            VSlog.d(TAG, "get FingerprintBrightness when auto brightness is disabled!");
            return;
        }
        if (this.mDisplayPowerController.mUseAutoBrightness && enable) {
            VSlog.i(TAG, "reset mSensorScreenBrightness");
            this.mFinalBrightness = 0.0f;
            this.mPowerState.mSensorScreenBrightness = -1.0f;
        }
        VSlog.d(TAG, "setAutoBrightnessEnable: " + enable);
        this.mVivoSensorImpl.setFingerprintLightSensor(enable);
    }

    public void unlockFastSetBrightness(final int displayId) {
        VSlog.d(TAG, "first setBrightness ...");
        this.mPowerState.fingerprintUnlockSetBlockColorFade();
        this.mDisplayPowerController.sendUpdatePowerState();
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.FingerprintDisplayController.2
            @Override // java.lang.Runnable
            public void run() {
                if (FingerprintDisplayController.this.mFinalBrightness > 0.0f && FingerprintDisplayController.this.mPowerState.mSensorScreenBrightness > 0.0f) {
                    AnalysisManager.trace("colorFade");
                    VSlog.d(FingerprintDisplayController.TAG, "restoreScreenBrightness in unlockFastSetBrightness. " + FingerprintDisplayController.this.mPowerState.mSensorScreenBrightness);
                    FingerprintDisplayController.this.restoreBrightnessForFinger();
                    FingerprintKeyguardInternal fk = FingerprintDisplayController.this.checkFingerprintKeyguard();
                    if (fk != null) {
                        ((FingerprintUnlockController) fk).setNeedBlockBrightness(false);
                        VSlog.d(FingerprintDisplayController.TAG, "reset isNeedBlockBrightness " + fk.isNeedBlockBrightness());
                    }
                    FingerprintDisplayController.this.closeColorFade();
                    if (fk != null) {
                        fk.onSystemSetBacklight(displayId, FingerprintDisplayController.this.mPowerState.getScreenState(), FingerprintDisplayController.this.mFinalBrightness);
                    }
                    VSlog.d(FingerprintDisplayController.TAG, "first setBrightness " + FingerprintDisplayController.this.mFinalBrightness);
                    AnalysisManager.trace(VivoDisplayModuleController.VivoDisplayModuleConfig.STR_MODULE_LIGHT);
                    DisplayStateFetcher fetcher = (DisplayStateFetcher) LocalServices.getService(DisplayStateFetcher.class);
                    if (fetcher != null) {
                        fetcher.unlockFastSetBrightness(displayId, FingerprintDisplayController.this.mFinalBrightness);
                    }
                    AnalysisManager.trace(VivoDisplayModuleController.VivoDisplayModuleConfig.STR_MODULE_LIGHT);
                    VSlog.d(FingerprintDisplayController.TAG, "first setBrightness end " + FingerprintDisplayController.this.mPowerState.mSensorScreenBrightness);
                    if (FingerprintDisplayController.this.mPowerState.getScreenState() == 2) {
                        FingerprintDisplayController.this.mPowerState.restoreScreenBrightness_update();
                    }
                    AnalysisManager.trace("offSpeedExit");
                    return;
                }
                VSlog.w(FingerprintDisplayController.TAG, "first setBrightness, no value:" + FingerprintDisplayController.this.mFinalBrightness);
                FingerprintDisplayController.this.mPowerState.fingerprintUnlockClearBlockColorFade();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restoreBrightnessForFinger() {
        this.mPowerState.restoreScreenBrightness();
        if (SensorConfig.supportUnifiedMapping() && this.mDisplayPowerController.mScreenBrightnessRampAnimator != null) {
            this.mDisplayPowerController.mScreenBrightnessRampAnimator.restoreBrightnessForFinger(this.mPowerState.getScreenBrightness());
            this.mVivoSensorImpl.updateSystemSettings();
        }
    }
}
