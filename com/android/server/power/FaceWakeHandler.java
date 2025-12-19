package com.android.server.power;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.Looper;
import android.os.PowerManagerInternal;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.FtFeature;
import com.android.server.LocalServices;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.policy.DeviceStateProviderImpl;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.util.Arrays;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FaceWakeHandler extends Handler {
    static final boolean DBG = false;
    static final int FACE_WAKE_ADVANCED_TIME = 9000;
    static final int FACE_WAKE_CONTINUED_TIME = 7000;
    static final int FACE_WAKE_LOCK_SCREEN_DELAY = 8000;
    static final int MSG_CALLBACK_USER_OPERATION = 9;
    static final int MSG_FACE_WAKE_BLOCK_CHANGED = 4;
    static final int MSG_FACE_WAKE_ENABLE_CHANGED = 3;
    static final int MSG_START_AI_BRIGHTNESS = 7;
    static final int MSG_START_AI_BRIGHTNESS_FOR_EXPORT = 10;
    static final int MSG_START_AI_NIGHT_HEAT = 5;
    static final int MSG_START_FACE_WAKE = 1;
    static final int MSG_START_PROFESSION_MODE = 12;
    static final int MSG_STOP_AI_BRIGHTNESS = 8;
    static final int MSG_STOP_AI_BRIGHTNESS_FOR_EXPORT = 11;
    static final int MSG_STOP_AI_NIGHT_HEAT = 6;
    static final int MSG_STOP_FACE_WAKE = 2;
    static final String TAG = "FaceWake";
    private final int[] aiBrightnessTimeout;
    private boolean isFactoryMode;
    private boolean mBlock;
    private int mBlockCount;
    private Context mContext;
    private int mDeviceState;
    private DeviceStateManager.DeviceStateCallback mDeviceStateListener;
    private int mEnterProfessionDelay;
    private boolean mFaceWakeEnabled;
    private boolean mIsProfessionModeOpen;
    private final boolean mIsProfessionModeSupport;
    private boolean mIsSupportAiBrightness;
    private boolean mIsSupportAiNightHeat;
    private final boolean mIsSupportIntelligenceSleepForExport;
    private PowerManagerInternal mPowerManagerInternal;
    private int mScreenOffTimeout;
    private SettingsObserver mSettingsObserver;

    static void log(String msg) {
    }

    class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            FaceWakeHandler.log("observe....");
            FaceWakeHandler.this.mPowerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
            ContentResolver cr = FaceWakeHandler.this.mContext.getContentResolver();
            cr.registerContentObserver(Settings.System.getUriFor("bbk_keep_screen_enable_setting"), false, this, -1);
            cr.registerContentObserver(Settings.System.getUriFor("screen_off_timeout"), false, this, -1);
            if (DeviceStateProviderImpl.mIsFlipPhone) {
                cr.registerContentObserver(Settings.System.getUriFor("screen_off_timeout_second"), false, this, -1);
            }
            cr.registerContentObserver(Settings.System.getUriFor("plugin_nightfever_dimming"), false, this, -1);
            cr.registerContentObserver(Settings.System.getUriFor("plugin_idle_dimming"), false, this, -1);
            FaceWakeHandler.this.updateSettings();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            FaceWakeHandler.log("onChange....");
            FaceWakeHandler.this.notifyChanged();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyChanged() {
        updateSettings();
        settingsChanged();
    }

    private void settingsChanged() {
        if (this.mFaceWakeEnabled) {
            handleFaceWake();
        } else {
            stopFaceWake();
        }
    }

    private void tellThreadSettings() {
        removeMessages(3);
        boolean z = this.mFaceWakeEnabled;
        sendMessage(obtainMessage(3, z ? 1 : 0, this.mScreenOffTimeout));
    }

    private void tellThreadBlock() {
        removeMessages(4);
        sendMessage(obtainMessage(4, this.mBlock ? 1 : 0, 0));
    }

    public FaceWakeHandler(Context context, Looper looper, Handler.Callback cb) {
        super(looper, cb);
        boolean z = false;
        this.mFaceWakeEnabled = false;
        this.mBlockCount = 0;
        this.mBlock = false;
        this.isFactoryMode = SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
        this.aiBrightnessTimeout = new int[]{300000, FrozenUtils.ONE_MIN_10, 900000, 1800000};
        this.mDeviceState = -1;
        this.mIsSupportIntelligenceSleepForExport = FtFeature.isFeatureSupport("vivo.software.Intelligencesleepforexport");
        this.mDeviceStateListener = new DeviceStateManager.DeviceStateCallback() { // from class: com.android.server.power.FaceWakeHandler.2
            public void onDeviceStateChanged(DeviceState deviceState) {
                int stateIdentifier = deviceState.getIdentifier();
                if (FaceWakeHandler.this.mDeviceState != stateIdentifier) {
                    FaceWakeHandler.this.mDeviceState = stateIdentifier;
                    FaceWakeHandler.this.updateSettings();
                }
            }
        };
        if (FtFeature.isFeatureSupport("vivo.software.professionmode") && "Amoled".equals(SystemProperties.get(LcmProperty.PANEL_TYPE))) {
            z = true;
        }
        this.mIsProfessionModeSupport = z;
        this.mEnterProfessionDelay = FrozenUtils.ONE_MIN_10;
        this.mContext = context;
        post(new Runnable() { // from class: com.android.server.power.FaceWakeHandler.1
            @Override // java.lang.Runnable
            public void run() {
                FaceWakeHandler.this.mSettingsObserver = FaceWakeHandler.this.new SettingsObserver(FaceWakeHandler.this);
                FaceWakeHandler.this.mSettingsObserver.observe();
            }
        });
    }

    public void updateSettings() {
        log("updateSettings....");
        ContentResolver cr = this.mContext.getContentResolver();
        boolean lastFaceWakeEnabled = this.mFaceWakeEnabled;
        this.mFaceWakeEnabled = Settings.System.getIntForUser(cr, "bbk_keep_screen_enable_setting", 0, -2) == 1;
        if (DeviceStateProviderImpl.mIsFlipPhone) {
            if (!lastFaceWakeEnabled && this.mFaceWakeEnabled) {
                ((DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class)).registerCallback(new HandlerExecutor(this), this.mDeviceStateListener);
            } else if (lastFaceWakeEnabled && !this.mFaceWakeEnabled) {
                ((DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class)).unregisterCallback(this.mDeviceStateListener);
            }
        }
        if (DeviceStateProviderImpl.mIsFlipPhone && (this.mDeviceState == 0 || this.mDeviceState == 102 || this.mDeviceState == 104 || this.mDeviceState == 105)) {
            this.mScreenOffTimeout = Settings.System.getIntForUser(cr, "screen_off_timeout_second", FrozenUtils.FREEZE_DELAY_SECOND_15, -2);
        } else {
            this.mScreenOffTimeout = Settings.System.getIntForUser(cr, "screen_off_timeout", 0, -2);
        }
        this.mIsSupportAiNightHeat = Settings.System.getIntForUser(cr, "plugin_nightfever_dimming", 0, -2) == 1;
        this.mIsSupportAiBrightness = Settings.System.getIntForUser(cr, "plugin_idle_dimming", 0, -2) == 1;
        if (this.mFaceWakeEnabled || !this.mIsSupportAiBrightness || Arrays.binarySearch(this.aiBrightnessTimeout, this.mScreenOffTimeout) < 0) {
            stopAiBrightness(false, false);
        }
        VSlog.d(TAG, "mFaceWakeEnabled: " + this.mFaceWakeEnabled + " mScreenOffTimeout: " + this.mScreenOffTimeout + " mIsSupportAiNightHeat = " + this.mIsSupportAiNightHeat + " mIsSupportAiBrightness = " + this.mIsSupportAiBrightness + ", mIsProfessionModeOpen = " + this.mIsProfessionModeOpen);
        tellThreadSettings();
    }

    public void handleFaceWake() {
        if (!this.mFaceWakeEnabled || this.mBlock) {
            return;
        }
        log("handleFaceWake....");
        stopFaceWake();
        startFaceWake();
    }

    public void updateFaceWakeBlock(boolean block) {
        blockFaceWake(block);
    }

    private void blockFaceWake(boolean block) {
        if (this.mBlock != block) {
            VSlog.d(TAG, "blockFaceWake block: " + block);
            this.mBlock = block;
            blockChanged();
        }
    }

    private void blockChanged() {
        tellThreadBlock();
        updateProfessionMode();
        if (this.mBlock) {
            stopFaceWake();
            stopAiBrightness(false, false);
        } else {
            handleFaceWake();
        }
    }

    public void stopFaceWake() {
        removeMessages(1);
        if (hasMessages(2)) {
            return;
        }
        sendMessage(obtainMessage(2));
    }

    public void startFaceWake() {
        if (!this.mFaceWakeEnabled || this.mBlock || this.mPowerManagerInternal.getInCareermodeEntry()) {
            return;
        }
        int delay = this.mScreenOffTimeout - 9000;
        if (this.mIsProfessionModeOpen) {
            delay = this.mEnterProfessionDelay - 9000;
        }
        log("startFaceWake start delay: " + delay);
        removeMessages(1);
        sendMessageDelayed(obtainMessage(1), delay);
    }

    public void startAiNightHeat() {
        if (!this.mIsSupportAiNightHeat) {
            return;
        }
        sendMessage(obtainMessage(5));
    }

    public void stopAiNightHeat() {
        removeMessages(5);
        if (hasMessages(6)) {
            return;
        }
        sendMessage(obtainMessage(6));
    }

    public void startAiBrightness(boolean dimResult) {
        if (this.isFactoryMode || this.mBlock || this.mFaceWakeEnabled || this.mIsProfessionModeOpen) {
            return;
        }
        if (this.mIsSupportIntelligenceSleepForExport) {
            startAiBrightnessForVos();
        } else {
            startAiBrightnessForFounch(dimResult);
        }
    }

    public void stopAiBrightness(boolean timeout, boolean dimResult) {
        if (this.mIsSupportIntelligenceSleepForExport) {
            stopAiBrightnessForVos();
        } else {
            stopAiBrightnessForFounch(timeout, dimResult);
        }
    }

    public void startAiBrightnessForFounch(boolean dimResult) {
        if (this.mIsSupportAiBrightness && Arrays.binarySearch(this.aiBrightnessTimeout, this.mScreenOffTimeout) >= 0) {
            stopAiBrightnessForFounch(false, dimResult);
            sendMessageDelayed(obtainMessage(7), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        }
    }

    public void stopAiBrightnessForFounch(boolean timeout, boolean dimResult) {
        if (dimResult) {
            if (timeout) {
                sendMessage(obtainMessage(9, true));
            } else {
                sendMessage(obtainMessage(9, false));
            }
        }
        removeMessages(7);
        if (hasMessages(8)) {
            return;
        }
        sendMessage(obtainMessage(8));
    }

    public void startAiBrightnessForVos() {
        if (Arrays.binarySearch(this.aiBrightnessTimeout, this.mScreenOffTimeout) >= 0) {
            stopAiBrightnessForVos();
            sendMessageDelayed(obtainMessage(10), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        }
    }

    public void stopAiBrightnessForVos() {
        removeMessages(10);
        if (hasMessages(11)) {
            return;
        }
        sendMessage(obtainMessage(11));
    }

    public void updateProfessionMode() {
        removeMessages(12);
        if (!this.mIsProfessionModeOpen || this.mBlock) {
            return;
        }
        if (this.mPowerManagerInternal != null && this.mPowerManagerInternal.getInCareermodeEntry()) {
            return;
        }
        sendMessageDelayed(obtainMessage(12), this.mEnterProfessionDelay);
    }

    public void notifyProfessionModeOpenChanged(boolean open) {
        if (this.mIsProfessionModeOpen != open) {
            this.mIsProfessionModeOpen = open;
            handleFaceWake();
            updateProfessionMode();
            if (open) {
                stopAiBrightness(false, false);
            } else {
                startAiBrightness(false);
            }
        }
    }
}
