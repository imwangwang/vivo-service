package com.android.server.policy;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.display.DisplayManagerInternal;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManagerInternal;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.view.Display;
import android.view.IWindowManager;
import android.view.KeyEvent;
import com.android.internal.policy.KeyInterceptionInfo;
import com.android.server.LocalServices;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.display.VivoDisplayPowerControllerImpl;
import com.android.server.policy.WindowManagerPolicy;
import com.android.server.policy.key.VDC_KEY_J_2;
import com.android.server.wm.WindowManagerInternal;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import java.io.PrintWriter;
import vivo.app.VivoFrameworkFactory;
import vivo.app.phonelock.AbsVivoPhoneLockManager;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoPhoneWindowManagerImpl implements IVivoPhoneWindowManager {
    private static final int BRIGHTNESS_STEPS = 10;
    private static final String TAG = "VivoPhoneWindowManagerImpl";
    private static final int TYPE_HALL_SENSOR = 66581;
    private Context mContext;
    private DisplayManagerInternal mDisplayManagerInternal;
    private FingerprintKeyguardInternal mFingerprintUnlockController;
    private Handler mHandler;
    private Object mLock;
    private PhoneWindowManager mPhoneWindowManager;
    private VivoInputPolicy mVivoInputPolicy;
    private AbsVivoPhoneLockManager mVivoPhoneLockManager;
    private WindowManagerPolicy.WindowManagerFuncs mWindowManagerFuncs;
    private boolean isTriggerALT_TAB = false;
    private boolean isTriggerRecentSelect = false;
    private String mPkgBeforeTriggerALT_TAB = null;
    public AbsVivoPerfManager mPerf = null;
    private Sensor mHallSensor = null;
    private boolean mRecordHallClose = false;
    private final SensorEventListener mHallSensorListener = new SensorEventListener() { // from class: com.android.server.policy.VivoPhoneWindowManagerImpl.1
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            boolean close = event.values[0] == 0.0f;
            VivoPhoneWindowManagerImpl.this.mRecordHallClose = close;
            VSlog.d(VivoPhoneWindowManagerImpl.TAG, "hall sensor state:" + VivoPhoneWindowManagerImpl.this.mRecordHallClose);
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private int mDisplayBacklight = -1;
    WindowManagerInternal mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);

    public VivoPhoneWindowManagerImpl(PhoneWindowManager phoneWindowManager, WindowManagerPolicy.WindowManagerFuncs windowManagerFuncs, Context context, Object lock, Handler handler) {
        this.mPhoneWindowManager = phoneWindowManager;
        this.mWindowManagerFuncs = windowManagerFuncs;
        this.mContext = context;
        this.mHandler = handler;
        this.mLock = lock;
        this.mVivoInputPolicy = new VivoInputPolicy(phoneWindowManager, context, handler);
    }

    public void forceHideNavBar(IBinder token, boolean hide) {
        this.mPhoneWindowManager.mDefaultDisplayPolicy.forceHideNavBar(token, hide);
    }

    private boolean isSpeLock() {
        if (this.mVivoPhoneLockManager == null) {
            this.mVivoPhoneLockManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPhoneLockManager();
        }
        return this.mVivoPhoneLockManager != null && this.mVivoPhoneLockManager.isPhoneLockedEnable() == 1 && this.mVivoPhoneLockManager.isPhoneLocked() == 1;
    }

    public boolean dismissKeyguardLaunchHome(int displayId, boolean awakenFromDreams) {
        return false;
    }

    public void onBootMessageDialogShown(boolean shown) {
        if (this.mPhoneWindowManager.mKeyguardDelegate != null) {
            this.mPhoneWindowManager.mKeyguardDelegate.onBootMessageDialogShown(shown);
        } else {
            VSlog.w(TAG, "keyguard not ready to notify boot message dialog shown: " + shown);
        }
    }

    public void notifyFingerprintCanBeTouch(boolean canBeTouch) {
        if (this.mPhoneWindowManager.mKeyguardDelegate != null) {
            this.mPhoneWindowManager.mKeyguardDelegate.notifyFingerprintCanBeTouch(canBeTouch);
        }
    }

    public void onKeyguardOccludedChangedLw(boolean occluded) {
        FingerprintKeyguardInternal fingerprintUnlockController = getFingerprintUnlockController();
        if (fingerprintUnlockController != null) {
            fingerprintUnlockController.onKeyguardOccluded(occluded);
        }
    }

    private FingerprintKeyguardInternal getFingerprintUnlockController() {
        if (this.mFingerprintUnlockController == null) {
            this.mFingerprintUnlockController = (FingerprintKeyguardInternal) LocalServices.getService(FingerprintKeyguardInternal.class);
        }
        return this.mFingerprintUnlockController;
    }

    public void initVivoInputPolicy(Context context, IWindowManager windowManager, WindowManagerPolicy.WindowManagerFuncs windowManagerFuncs) {
        this.mVivoInputPolicy.initVivoInputPolicy(context, windowManager, windowManagerFuncs);
    }

    public boolean isMusicActive() {
        return this.mVivoInputPolicy.isMusicActive();
    }

    public void finishScreenTurningOn() {
        this.mVivoInputPolicy.finishScreenTurningOn();
    }

    public int interceptKeyBeforeQueueing(KeyEvent event, int policyFlags, boolean isScreenOn, boolean keyguardActive) {
        return this.mVivoInputPolicy.interceptKeyBeforeQueueing(event, policyFlags, isScreenOn, keyguardActive);
    }

    public int interceptKeyBeforeDispatching(IBinder focusedToken, KeyEvent event, int policyFlags, boolean keyguardOn) {
        if (event.getKeyCode() == 61 && event.getAction() == 0 && !this.isTriggerRecentSelect) {
            this.isTriggerRecentSelect = true;
        }
        KeyInterceptionInfo keyInterceptionInfo = this.mWindowManagerInternal.getKeyInterceptionInfoFromToken(focusedToken);
        return this.mVivoInputPolicy.interceptKeyBeforeDispatching(keyInterceptionInfo, event, policyFlags, keyguardOn);
    }

    public void interceptScreenshotChord(long delay) {
        this.mVivoInputPolicy.interceptScreenshotChord(delay);
    }

    public boolean checkDisableGlobalActionsDialog() {
        return this.mVivoInputPolicy.checkDisableGlobalActionsDialog();
    }

    public void screenTurningOff(int displayId) {
        this.mVivoInputPolicy.screenTurningOff(displayId);
    }

    public void screenTurnedOn(int displayId) {
        this.mVivoInputPolicy.screenTurnedOn(displayId);
    }

    public void onUserSwitched() {
        this.mVivoInputPolicy.onUserSwitched();
    }

    public void startVivoPay() {
        this.mVivoInputPolicy.startVivoPay();
    }

    public void notifyScreenOff() {
        this.mVivoInputPolicy.notifyScreenOff();
    }

    public boolean isSupportForLongPressHome() {
        return this.mVivoInputPolicy.isSupportForLongPressHome();
    }

    public boolean interceptHomeKey() {
        return this.mVivoInputPolicy.interceptHomeKey();
    }

    public boolean getInterceptWhenAlarm() {
        return this.mVivoInputPolicy.getInterceptWhenAlarm();
    }

    public void setInterceptWhenAlarm(boolean intercept) {
        this.mVivoInputPolicy.setInterceptWhenAlarm(intercept);
    }

    public int interceptPowerKeyDown(KeyEvent event, boolean interactive, boolean hungUp, boolean interceptedByKeyCombination) {
        return this.mVivoInputPolicy.interceptPowerKeyDown(event, interactive, hungUp, interceptedByKeyCombination);
    }

    public int handleHomeButton(IBinder focusedToken) {
        KeyInterceptionInfo keyInterceptionInfo = this.mWindowManagerInternal.getKeyInterceptionInfoFromToken(focusedToken);
        return this.mVivoInputPolicy.handleHomeButton(keyInterceptionInfo);
    }

    public void systemReady() {
        this.mVivoInputPolicy.systemReady();
        if ("tablet".equals(FtDeviceInfo.getDeviceType())) {
            SensorManager sensorManager = (SensorManager) this.mContext.getSystemService("sensor");
            this.mHallSensor = sensorManager.getDefaultSensor(TYPE_HALL_SENSOR);
            sensorManager.registerListener(this.mHallSensorListener, this.mHallSensor, 1, this.mHandler);
        }
    }

    public void dump(String prefix, PrintWriter pw) {
        this.mVivoInputPolicy.dump(prefix, pw);
    }

    public boolean isSpecialVolumeKey(int keyCode, Display display) {
        boolean displayOn = display != null && display.getState() == 2;
        return (keyCode == 0 && !displayOn) || keyCode == 509 || keyCode == 510 || keyCode == 511 || keyCode == 513 || keyCode == 514 || keyCode == 515;
    }

    public void vibratorPro(int effectId) {
        this.mVivoInputPolicy.vibratorPro(effectId);
    }

    public boolean isDisableShortPressHomeKey() {
        return this.mVivoInputPolicy.isDisableShortPressHomeKey();
    }

    public boolean startJoviVoiceByPowerKey() {
        return this.mVivoInputPolicy.startJoviVoiceByPowerKey();
    }

    public void onKeyGuardChange(boolean phoneLocked) {
        this.mVivoInputPolicy.onKeyGuardChange(phoneLocked);
    }

    public boolean isShowGoogleAssistGuide() {
        return this.mVivoInputPolicy.isShowGoogleAssistGuide();
    }

    public boolean isShowGeminiAssistGuide() {
        return this.mVivoInputPolicy.isShowGeminiAssistGuide();
    }

    public boolean isSupportPowerLongStartGooleAssistPressByvgc() {
        return this.mVivoInputPolicy.mSupportPowerLongPressStartGoogleAssistByVgc;
    }

    public void reportFunction(int function) {
        VDC_KEY_J_2.VDC_KEY_FUNCTION(function);
    }

    public void resetThreeFingerGesture() {
        this.mVivoInputPolicy.resetThreeFingerGesture();
    }

    public void setInterceptInputKeyStatus(boolean homeEnabled, boolean backEnabled) {
        this.mVivoInputPolicy.setInterceptInputKeyStatus(homeEnabled, backEnabled);
    }

    public void startDockOrHomeBoost() {
        if (this.mPerf == null) {
            this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        if (this.mPerf != null) {
            this.mPerf.perfHint(4229, "", -1, 1);
        }
    }

    public void toggleKeyboardShortcutsMenu(IBinder focusedToken, int deviceId) {
        toggleKeyboardShortcutsMenuNew("win+/", deviceId);
        KeyInterceptionInfo keyInterInfo = this.mWindowManagerInternal.getKeyInterceptionInfoFromToken(focusedToken);
        VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(5, keyInterInfo != null ? keyInterInfo.mOwningPackage : null, deviceId);
    }

    public void toggleKeyboardShortcutsMenuNew(String reason, int deviceId) {
        triggerKeyboardMenByBroadcast(reason, deviceId);
    }

    private void triggerKeyboardMenByBroadcast(String reason, int deviceId) {
        if (!this.mPhoneWindowManager.isUserSetupComplete()) {
            VLog.d(TAG, "user setup not complete return");
            return;
        }
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, "triggerKeyboardMenByBroadcast reason:" + reason + " deviceId:" + deviceId);
        }
        try {
            Intent intent = new Intent("com.vivo.smartkeyboard.action.shortcut");
            intent.setPackage("com.vivo.smartkeyboard");
            intent.putExtra("from", 2);
            intent.putExtra(VivoJumpPromptController.DEEPLINK_PARAM_DEVICE_ID, deviceId);
            this.mContext.sendBroadcastAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.e(TAG, "triggerKeyboardMenByBroadcast cause exception" + e.getMessage());
        }
    }

    public void triggerALT_TABDown(IBinder focusedToken) {
        this.isTriggerALT_TAB = true;
        this.isTriggerRecentSelect = false;
        KeyInterceptionInfo keyInterInfo = this.mWindowManagerInternal.getKeyInterceptionInfoFromToken(focusedToken);
        this.mPkgBeforeTriggerALT_TAB = keyInterInfo != null ? keyInterInfo.mOwningPackage : null;
        VivoKeyBoardControl.senBroadcastToCloseShortcutsMenu(this.mContext, "ALT_TAB");
    }

    public void triggerALT_TABUp(int deviceId) {
        if (this.isTriggerALT_TAB) {
            int fcn_name = this.isTriggerRecentSelect ? 4 : 3;
            VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(fcn_name, this.mPkgBeforeTriggerALT_TAB, deviceId);
        }
        this.isTriggerALT_TAB = false;
        this.isTriggerRecentSelect = false;
    }

    public String changeWakeKeyDetailsIfNeed(String sourceDetails, KeyEvent keyEvent) {
        if (!isFromVivoKeyboard(keyEvent)) {
            return sourceDetails;
        }
        return "SmartKeyboard";
    }

    public boolean isFromVivoKeyboard(KeyEvent keyEvent) {
        if (!"tablet".equals(FtDeviceInfo.getDeviceType())) {
            return false;
        }
        boolean isFromVivoKeyboard = isFromVivoSmartKeyBoard(keyEvent);
        return isFromVivoKeyboard;
    }

    public boolean isPreventWakeUpWhenHallClose(KeyEvent keyEvent) {
        if (this.mRecordHallClose && isFromVivoKeyboard(keyEvent)) {
            return true;
        }
        return false;
    }

    public boolean isPreventWakeUpWhenHallClose() {
        if (this.mRecordHallClose) {
            return true;
        }
        return false;
    }

    public static boolean isFromVivoSmartKeyBoard(KeyEvent keyEvent) {
        return false;
    }

    public void takeScreenShotForTouchPad() {
        this.mPhoneWindowManager.takeScreenshot(100, 0L);
    }

    public void updateTopResumeInfo(String topResumePkg) {
        this.mVivoInputPolicy.updateTopResumeInfo(topResumePkg);
    }

    public void triggerBrightnessDownOrUp(KeyEvent event, IBinder focusedToken) {
        int fcn_name;
        KeyInterceptionInfo keyInterInfo = this.mWindowManagerInternal.getKeyInterceptionInfoFromToken(focusedToken);
        int direction = event.getKeyCode() == 221 ? 1 : -1;
        if (VDC_FOR_PAD_J_1.getInstance().isMacMode()) {
            fcn_name = direction < 0 ? 66 : 67;
        } else {
            fcn_name = direction < 0 ? 33 : 34;
        }
        VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(fcn_name, keyInterInfo != null ? keyInterInfo.mOwningPackage : null, event.getDeviceId());
    }

    public boolean isShowingInputMethodPicker() {
        return this.mVivoInputPolicy.isShowingInputMethodPicker();
    }

    public void onBacklightStateChanged(final int displayId, final int state, final int brightness) {
        Handler handler;
        PowerManagerInternal powerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
        if (powerManagerInternal != null && (handler = powerManagerInternal.getPowerThreadHandler()) != null) {
            handler.post(new Runnable() { // from class: com.android.server.policy.VivoPhoneWindowManagerImpl.2
                @Override // java.lang.Runnable
                public void run() {
                    VivoPhoneWindowManagerImpl.this.onBacklightStateChangedInternal(displayId, state, brightness);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onBacklightStateChangedInternal(int displayId, int state, int brightness) {
        if ((displayId != 0 && (!DeviceStateProviderImpl.mIsFlipPhone || displayId != DeviceStateProviderImpl.mFlipOuterDisplayId)) || (this.mPhoneWindowManager.mIsTransitioning && !this.mPhoneWindowManager.getKeyguardAodOpen())) {
            VSlog.e(TAG, "onBacklightStateChangedInternal returned, displayId: " + displayId + ", mIsTransitioning = " + this.mPhoneWindowManager.mIsTransitioning);
            return;
        }
        if ((this.mDisplayBacklight > 0 && brightness <= 0) || (-1 == this.mDisplayBacklight && brightness == 0)) {
            this.mDisplayBacklight = brightness;
            VSlog.i(TAG, "onDisplayStateBeginChange: turns off");
            this.mPhoneWindowManager.mKeyguardDelegate.screenFadingOn(false, 0);
        }
        if (this.mDisplayBacklight <= 0 && brightness > 0) {
            this.mDisplayBacklight = brightness;
            VSlog.i(TAG, "onDisplayStateBeginChange: turns on");
            if (Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VivoDisplayPowerControllerImpl.VIVO_WALLPAPER_ANIMATION_SETTINGS, 0, -2) == 1) {
                this.mPhoneWindowManager.mWindowManagerInternal.sendWallpaperCommand("vivo_action_LIVE_WALLPAPER_ONE_SHOT_STATUS", 1);
            }
            this.mPhoneWindowManager.mKeyguardDelegate.screenFadingOn(true, 0);
        }
    }

    public void onKeyguardLockChanged() {
        if (this.mDisplayManagerInternal == null) {
            this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        }
        if (this.mDisplayManagerInternal != null) {
            this.mDisplayManagerInternal.onKeyguardLockChanged();
        } else {
            VSlog.d(TAG, "get DisplayManagerInternal failed!");
        }
    }

    public void setOccluded(boolean occluded) {
        if (this.mDisplayManagerInternal == null) {
            this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        }
        if (this.mDisplayManagerInternal != null) {
            this.mDisplayManagerInternal.setOccluded(occluded);
        } else {
            VSlog.d(TAG, "get DisplayManagerInternal failed!");
        }
    }

    public void screenFadingOn(boolean isOn, int code) {
        if (this.mPhoneWindowManager != null && this.mPhoneWindowManager.mKeyguardDelegate != null) {
            this.mPhoneWindowManager.mKeyguardDelegate.screenFadingOn(isOn, code);
        }
    }

    public boolean checkNeedRepeatButNotDispatchAPP(KeyEvent event) {
        return this.mVivoInputPolicy.checkNeedRepeatButNotDispatchAPP(event);
    }

    public WindowState getFocusedWindow() {
        return this.mPhoneWindowManager.getDefaultDisplayPolicy().getFocusedWindow();
    }

    public boolean isAlarmActive() {
        return this.mVivoInputPolicy.isAlarmActive();
    }
}
