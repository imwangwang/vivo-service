package com.vivo.services.vivolight;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.provider.Settings;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SettingDBMonitorV2Util implements IDBSetting {
    private static final String LIGHT_SETTING_CHARGE_TOGGLE = "vivo_breathing_light_remind_charge_toggle_state";
    private static final String LIGHT_SETTING_INCOMING_TOGGLE = "vivo_breathing_light_remind_incoming_toggle_state";
    private static final String LIGHT_SETTING_LOW_POWER = "vivo_breathing_light_remind_low_battery_toggle_state";
    private static final String LIGHT_SETTING_MAIN_TOGGLE = "vivo_breathing_light_remind_toggle_state";
    private static final String LIGHT_SETTING_MEDIA_TOGGLE = "vivo_breathing_light_remind_music_toggle_state";
    private static final String LIGHT_SETTING_NOTIFICATION_TOGGLE = "vivo_breathing_light_remind_notification_toggle_state";
    private static final String TAG = "DynamicLight-DBSettingV3";
    private ContentObserver mChangeContentObserver;
    private final Context mContext;
    private final VivoLightManagerService mService;
    private final Object mLock = new Object();
    private boolean mainToggle = true;
    private boolean incomingToggle = true;
    private boolean notificationToggle = false;
    private boolean musicToggle = false;
    private boolean chargeToggle = true;
    private boolean lowPowerToggle = true;
    private int savePowerModeMainToggleStatusBefore = 0;
    private int saveSpPowerModeMainToggleStatusBefore = 0;
    private int savePowerModeMainToggleChangeCount = -1;

    public SettingDBMonitorV2Util(Context ctx, VivoLightManagerService ser, Handler handler) {
        this.mContext = ctx;
        this.mService = ser;
        this.mChangeContentObserver = new SettingsContentObserver(handler);
        register();
    }

    private final class SettingsContentObserver extends ContentObserver {
        SettingsContentObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            SettingDBMonitorV2Util.this.updateSettings(selfChange ? 1 : 2);
        }
    }

    private int loadSystemSettingInt(String settingName, int defaultValue) {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), settingName, defaultValue, -2);
    }

    private boolean loadSystemSettingBoolean(String settingName, int defaultValue) {
        return loadSystemSettingInt(settingName, defaultValue) != 0;
    }

    private void register() {
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(LIGHT_SETTING_MAIN_TOGGLE), false, this.mChangeContentObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(LIGHT_SETTING_INCOMING_TOGGLE), false, this.mChangeContentObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(LIGHT_SETTING_NOTIFICATION_TOGGLE), false, this.mChangeContentObserver, -1);
        if (FeatureConfig.supportChargeLightType() != 0) {
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(LIGHT_SETTING_CHARGE_TOGGLE), false, this.mChangeContentObserver, -1);
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(LIGHT_SETTING_LOW_POWER), false, this.mChangeContentObserver, -1);
        }
        if (FeatureConfig.supportMusicLightType() != 0) {
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(LIGHT_SETTING_MEDIA_TOGGLE), false, this.mChangeContentObserver, -1);
        }
        updateSettings(0);
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public void updateSettings(int flag) {
        int pauseAllLightForMainToggleFlag = 0;
        int pauseMediaLightForMusicToggleFlag = 0;
        synchronized (this.mLock) {
            boolean tempMainToggle = this.mainToggle;
            boolean z = true;
            this.mainToggle = loadSystemSettingInt(LIGHT_SETTING_MAIN_TOGGLE, 1) > 0;
            if (tempMainToggle != this.mainToggle) {
                if (this.savePowerModeMainToggleChangeCount >= 0) {
                    this.savePowerModeMainToggleChangeCount++;
                }
                if (this.mainToggle) {
                    pauseAllLightForMainToggleFlag = -1;
                } else {
                    pauseAllLightForMainToggleFlag = 1;
                }
            }
            this.incomingToggle = loadSystemSettingInt(LIGHT_SETTING_INCOMING_TOGGLE, 1) > 0;
            this.notificationToggle = loadSystemSettingInt(LIGHT_SETTING_NOTIFICATION_TOGGLE, 0) > 0;
            if (FeatureConfig.supportMusicLightType() != 0) {
                boolean tempMusicToggle = this.musicToggle;
                this.musicToggle = loadSystemSettingInt(LIGHT_SETTING_MEDIA_TOGGLE, 0) > 0;
                if (tempMusicToggle != this.musicToggle) {
                    if (this.musicToggle) {
                        pauseMediaLightForMusicToggleFlag = -1;
                    } else {
                        pauseMediaLightForMusicToggleFlag = 1;
                    }
                }
            } else {
                this.musicToggle = false;
                pauseMediaLightForMusicToggleFlag = 0;
            }
            if (FeatureConfig.supportChargeLightType() != 0) {
                this.chargeToggle = loadSystemSettingInt(LIGHT_SETTING_CHARGE_TOGGLE, 1) > 0;
                if (loadSystemSettingInt(LIGHT_SETTING_LOW_POWER, 1) <= 0) {
                    z = false;
                }
                this.lowPowerToggle = z;
            } else {
                this.chargeToggle = false;
                this.lowPowerToggle = false;
            }
            VSlog.d(TAG, "UpdateSetting, flag V3:" + flag + " mainToggle:" + this.mainToggle + " incomingToggle:" + this.incomingToggle + " notificationToggle:" + this.notificationToggle + " mediaToggle:" + this.musicToggle + " chargeToggle=" + this.chargeToggle + " lowPowerToggle=" + this.lowPowerToggle);
        }
        if (pauseAllLightForMainToggleFlag != 0 || pauseMediaLightForMusicToggleFlag != 0) {
            if (pauseAllLightForMainToggleFlag == 0) {
                this.mService.flushLightStatus(710);
            } else {
                this.mService.flushLightStatus();
            }
        }
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public void saveModeChangeMainToggleStatus(int type, boolean flag) {
        synchronized (this.mLock) {
            int i = 1;
            boolean status = loadSystemSettingBoolean(LIGHT_SETTING_MAIN_TOGGLE, 1);
            VSlog.e(TAG, "Save Power mainToggle change, type=" + type + " flag:" + flag + " savePowerModeMainToggleStatusBefore:" + this.savePowerModeMainToggleStatusBefore + " savePowerModeMainToggleChangeCount:" + this.savePowerModeMainToggleChangeCount + " status:" + status);
            if (type == 0) {
                if (!flag) {
                    this.savePowerModeMainToggleStatusBefore = status ? 1 : -1;
                    this.savePowerModeMainToggleChangeCount = 0;
                    if (status) {
                        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), LIGHT_SETTING_MAIN_TOGGLE, 0, -2);
                    }
                } else {
                    if (this.savePowerModeMainToggleStatusBefore > 0 && this.savePowerModeMainToggleChangeCount <= 1 && !status) {
                        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), LIGHT_SETTING_MAIN_TOGGLE, 1, -2);
                    }
                    this.savePowerModeMainToggleStatusBefore = 0;
                    this.savePowerModeMainToggleChangeCount = -1;
                }
            }
            if (type == 1) {
                if (!flag) {
                    if (!status) {
                        i = -1;
                    }
                    this.saveSpPowerModeMainToggleStatusBefore = i;
                    this.savePowerModeMainToggleChangeCount = 0;
                    if (status) {
                        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), LIGHT_SETTING_MAIN_TOGGLE, 0, -2);
                    }
                } else {
                    if (this.saveSpPowerModeMainToggleStatusBefore > 0 && this.savePowerModeMainToggleChangeCount <= 1 && !status) {
                        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), LIGHT_SETTING_MAIN_TOGGLE, 1, -2);
                    }
                    this.saveSpPowerModeMainToggleStatusBefore = 0;
                    this.savePowerModeMainToggleChangeCount = -1;
                }
            }
        }
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingMainToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mainToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingIncomingToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.incomingToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingNotificationToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.notificationToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingMusicToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.musicToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingChargeToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.chargeToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getChargeFullToggleStatus() {
        boolean z;
        synchronized (this.mLock) {
            z = this.chargeToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getChargeLowPowerToggleStatus() {
        boolean z;
        synchronized (this.mLock) {
            z = this.lowPowerToggle;
        }
        return z;
    }
}
