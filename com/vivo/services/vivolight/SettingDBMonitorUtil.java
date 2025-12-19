package com.vivo.services.vivolight;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.provider.Settings;
import com.vivo.services.daemon.VivoDmServiceProxy;
import java.util.Arrays;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SettingDBMonitorUtil implements IDBSetting {
    private static final int BOOT_COLOR_SIZE = 4;
    public static final String CHARGE_FULL_CHAGE_FLAG_FOR_PD2408F_EX = "vivo_rear_light_full_charge_first_use";
    private static final int CHARGE_TOGGLE_INIT_STATUS;
    private static final boolean IS_EX_PROJECT = FeatureConfig.IS_EX_PROJECT;
    private static final String KEY_ATMOSPHERE_SPEED = "vivo_atmosphere_lighting_effects_speed_progress";
    private static final String KEY_ATMOSPHERE_TOGGLE = "vivo_rear_atmosphere_light_effect_toggle_state";
    private static final String KEY_CHARGE_FOLLOW_LEVEL_TOGGLE = "vivo_rear_lighting_effects_charging_follow_battery_state";
    private static final String KEY_CHARGE_FULL = "vivo_rear_light_full_charge_toggle_state";
    private static final String KEY_CHARGE_TOGGLE;
    private static final String KEY_GAME_MODE = "is_game_mode";
    private static final String KEY_INCOMING_FOLLOW_AUDIO_TOGGLE = "vivo_rear_lighting_effects_incoming_follow_ringtone_state";
    private static final String KEY_INCOMING_TOGGLE = "vivo_rear_lighting_effects_incoming_state";
    private static final String KEY_LOW_POWER = "vivo_breathing_light_remind_low_battery_toggle_state";
    private static final String KEY_MAIN_TOGGLE;
    private static final String KEY_MUSIC_TOGGLE = "vivo_rear_lighting_effects_music_state";
    private static final String KEY_NOTIFICATION_TOGGLE = "vivo_rear_lighting_effects_notification_state";
    private static final String KEY_POWER_ON_TOGGLE = "vivo_rear_lighting_effects_power_on_state";
    private static final String KEY_SETTING_LIGHT_LEVEL = "vivo_rear_lighting_effects_brightness_progress";
    private static final String TAG = "DynamicLight-DBSetting";
    private boolean gamemodeStatus;
    private int[] lastBootOnColor;
    private boolean lastBootStatus;
    private int lastStrength;
    private ContentObserver mChangeContentObserver;
    private final Context mContext;
    private final VivoLightManagerService mService;
    private VivoDmServiceProxy mVivoDmSrvProxy;
    private int settingAtmosphereSpeed;
    private boolean settingAtmosphereToggle;
    private boolean settingCharegeFullToggle;
    private boolean settingChargeFollowLevelFlag;
    private boolean settingChargeToggle;
    private boolean settingLowPowerToggle;
    private boolean settingMusicToggle;
    private boolean settingPowerOnToggle;
    private int setupWizardFinished;
    private String vlightSet;
    private final Object mLock = new Object();
    private int savePowerModeMainToggleStatusBefore = 0;
    private int saveSpPowerModeMainToggleStatusBefore = 0;
    private int savePowerModeMainToggleChangeCount = -1;
    private boolean settingMainToggle = true;
    private int settingBrightnessLevel = 100;
    private boolean settingIncomingToggle = true;
    private boolean settingIncomingFollowAudioFlag = false;
    private boolean settingNotificationToggle = false;

    static {
        KEY_MAIN_TOGGLE = IS_EX_PROJECT ? "vivo_breathing_light_remind_toggle_state" : "vivo_rear_lighting_effects_state";
        KEY_CHARGE_TOGGLE = IS_EX_PROJECT ? "vivo_breathing_light_remind_charge_toggle_state" : "vivo_rear_lighting_effects_charging_state";
        CHARGE_TOGGLE_INIT_STATUS = !"PD2408".equals(FeatureConfig.PROJECT_NAME) ? 1 : 0;
    }

    public SettingDBMonitorUtil(Context context, VivoLightManagerService service, Handler handler, int[] color) throws Throwable {
        boolean z;
        boolean z2;
        this.mVivoDmSrvProxy = null;
        if (CHARGE_TOGGLE_INIT_STATUS != 1) {
            z = false;
        } else {
            z = true;
        }
        this.settingChargeToggle = z;
        this.settingChargeFollowLevelFlag = "PD2408".equals(FeatureConfig.PROJECT_NAME);
        this.settingMusicToggle = false;
        if (FeatureConfig.LIGHT_CASE != 6) {
            z2 = false;
        } else {
            z2 = true;
        }
        this.settingPowerOnToggle = z2;
        this.settingCharegeFullToggle = false;
        this.settingLowPowerToggle = true;
        this.settingAtmosphereToggle = false;
        this.settingAtmosphereSpeed = 1;
        this.setupWizardFinished = -1;
        this.gamemodeStatus = false;
        this.lastBootOnColor = new int[4];
        this.vlightSet = "Y87Ax4M2VbNVGh0fnFAInacjjjrN4H5tVzaHf+Ue/HKh+PIaGG6kg1gPk7gYWusxJRZEHQfJ0BfKLbRfFjBJY5ifjmhLRqMEhP9LB3vkW708D7GihGsDjz3Sn5Rd0xtLs89nFxuNMH9EmmxPgvKj80ocZ1pSmtjbFtDx8o3HHzrBCBVrPySCJ+deG6AWsA/MjT2B6uZUAxkhpEKW/f6ppZ5upG5r+jnel5HtGB7ki9q6Wti40/0OqKlqACBXUQRuMd0qJ76M+pgnuonX2+9I2pS8hZiTmrQVDnCvDdBgJxN1+rAAbZm/FY8xr96ll/zp16mhaCKyH+aUOZu6WWSvAQ==?";
        this.mContext = context;
        this.mService = service;
        Arrays.fill(this.lastBootOnColor, 0);
        if (color != null) {
            for (int i = 0; i < color.length && i < 4; i++) {
                this.lastBootOnColor[i] = color[i];
            }
        }
        register(handler);
        if (FeatureConfig.LIGHT_CASE == 6) {
            this.mVivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
        }
    }

    private void register(Handler handler) throws Throwable {
        if (this.mChangeContentObserver == null) {
            this.mChangeContentObserver = new ContentObserver(handler) { // from class: com.vivo.services.vivolight.SettingDBMonitorUtil.1
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange) throws Throwable {
                    super.onChange(selfChange);
                    SettingDBMonitorUtil.this.updateSettings(selfChange ? 1 : 2);
                }
            };
        }
        updateSettings(0);
        registerObserver();
    }

    private void unRegisterObserver() {
        VSlog.d(TAG, "unRegisterObserver");
        this.mContext.getContentResolver().unregisterContentObserver(this.mChangeContentObserver);
    }

    private void registerObserver() {
        VSlog.d(TAG, "registerObserver");
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_MAIN_TOGGLE), false, this.mChangeContentObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_SETTING_LIGHT_LEVEL), false, this.mChangeContentObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_INCOMING_TOGGLE), false, this.mChangeContentObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_INCOMING_FOLLOW_AUDIO_TOGGLE), false, this.mChangeContentObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_NOTIFICATION_TOGGLE), false, this.mChangeContentObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_CHARGE_TOGGLE), false, this.mChangeContentObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_MUSIC_TOGGLE), false, this.mChangeContentObserver, -1);
        if (FeatureConfig.LIGHT_CASE == 6) {
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_ATMOSPHERE_TOGGLE), false, this.mChangeContentObserver, -1);
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_ATMOSPHERE_SPEED), false, this.mChangeContentObserver, -1);
            this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("is_game_mode"), false, this.mChangeContentObserver, -1);
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_POWER_ON_TOGGLE), false, this.mChangeContentObserver, -1);
            this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("device_provisioned"), false, this.mChangeContentObserver, -1);
        }
        if (FeatureConfig.supportChargeLightType() == 1) {
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_CHARGE_FOLLOW_LEVEL_TOGGLE), false, this.mChangeContentObserver, -1);
        }
        if (FeatureConfig.supportChargeLightType() == 2) {
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_CHARGE_FULL), false, this.mChangeContentObserver, -1);
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(KEY_LOW_POWER), false, this.mChangeContentObserver, -1);
        }
    }

    private int loadSystemSettingInt(String settingName, int defaultValue) {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), settingName, defaultValue, -2);
    }

    private boolean loadSystemSettingBoolean(String settingName, int defaultValue) {
        return loadSystemSettingInt(settingName, defaultValue) != 0;
    }

    private void updateBootConfigReseverD(boolean mainT, boolean onT, int[] color, int strength) {
        boolean result = false;
        int[] wcolor = new int[4];
        boolean colorCheckSameFlag = true;
        if (mainT && onT) {
            result = true;
        }
        Arrays.fill(wcolor, 0);
        if (color == null) {
            for (int i = 0; i < 4; i++) {
                wcolor[i] = this.lastBootOnColor[i];
            }
        } else {
            for (int i2 = 0; i2 < color.length && i2 < 4; i2++) {
                wcolor[i2] = color[i2];
            }
        }
        for (int k = 0; k < 4; k++) {
            if (wcolor[k] != this.lastBootOnColor[k]) {
                colorCheckSameFlag = false;
            }
        }
        if (!colorCheckSameFlag || result != this.lastBootStatus || strength != this.lastStrength) {
            if (this.mVivoDmSrvProxy == null) {
                this.mVivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            }
            if (this.mVivoDmSrvProxy != null) {
                String cmd = this.vlightSet + (result ? "von" : "voff") + " " + strength + " 0x" + Integer.toHexString(wcolor[0]) + " 0x" + Integer.toHexString(wcolor[1]) + " 0x" + Integer.toHexString(wcolor[2]) + " 0x" + Integer.toHexString(wcolor[3]);
                VSlog.d(TAG, "set cmd  ::" + cmd);
                try {
                    this.mVivoDmSrvProxy.runShellWithResult(cmd);
                } catch (RemoteException e) {
                    VSlog.e(TAG, "runShell error " + e);
                }
            }
        }
        if (!colorCheckSameFlag) {
            for (int i3 = 0; i3 < 4; i3++) {
                this.lastBootOnColor[i3] = wcolor[i3];
            }
        }
        this.lastBootStatus = result;
        this.lastStrength = strength;
    }

    /* JADX WARN: Removed duplicated region for block: B:100:0x02a1  */
    /* JADX WARN: Removed duplicated region for block: B:102:0x02a8  */
    /* JADX WARN: Removed duplicated region for block: B:105:0x02b1  */
    /* JADX WARN: Removed duplicated region for block: B:108:0x02ba  */
    /* JADX WARN: Removed duplicated region for block: B:128:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:20:0x0050 A[Catch: all -> 0x02cc, TRY_ENTER, TRY_LEAVE, TryCatch #4 {all -> 0x02cc, blocks: (B:11:0x0031, B:13:0x0035, B:14:0x003a, B:20:0x0050, B:26:0x0067, B:81:0x017f, B:83:0x0186, B:84:0x019a, B:85:0x0271, B:114:0x02ca), top: B:125:0x0031 }] */
    /* JADX WARN: Removed duplicated region for block: B:26:0x0067 A[Catch: all -> 0x02cc, TRY_ENTER, TRY_LEAVE, TryCatch #4 {all -> 0x02cc, blocks: (B:11:0x0031, B:13:0x0035, B:14:0x003a, B:20:0x0050, B:26:0x0067, B:81:0x017f, B:83:0x0186, B:84:0x019a, B:85:0x0271, B:114:0x02ca), top: B:125:0x0031 }] */
    /* JADX WARN: Removed duplicated region for block: B:32:0x009d A[Catch: all -> 0x02c5, TRY_LEAVE, TryCatch #2 {all -> 0x02c5, blocks: (B:9:0x0022, B:18:0x0041, B:24:0x0057, B:30:0x006e, B:32:0x009d, B:8:0x0016), top: B:122:0x0016 }] */
    /* JADX WARN: Removed duplicated region for block: B:71:0x015b  */
    /* JADX WARN: Removed duplicated region for block: B:74:0x0166 A[Catch: all -> 0x02c1, TryCatch #0 {all -> 0x02c1, blocks: (B:47:0x00e2, B:53:0x00fb, B:72:0x015f, B:74:0x0166, B:76:0x0175), top: B:118:0x00e2 }] */
    /* JADX WARN: Removed duplicated region for block: B:80:0x017d  */
    /* JADX WARN: Removed duplicated region for block: B:83:0x0186 A[Catch: all -> 0x02cc, TryCatch #4 {all -> 0x02cc, blocks: (B:11:0x0031, B:13:0x0035, B:14:0x003a, B:20:0x0050, B:26:0x0067, B:81:0x017f, B:83:0x0186, B:84:0x019a, B:85:0x0271, B:114:0x02ca), top: B:125:0x0031 }] */
    /* JADX WARN: Removed duplicated region for block: B:90:0x027a  */
    @Override // com.vivo.services.vivolight.IDBSetting
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void updateSettings(int r22) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 718
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vivolight.SettingDBMonitorUtil.updateSettings(int):void");
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getGamemodeStatus() {
        boolean z;
        synchronized (this.mLock) {
            z = this.gamemodeStatus;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingMainToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingMainToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public int getSettingBrightnessLevel() {
        int i;
        synchronized (this.mLock) {
            i = this.settingBrightnessLevel;
        }
        return i;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public int queryBrightnessBarLevel() {
        return loadSystemSettingInt(KEY_SETTING_LIGHT_LEVEL, 100);
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingIncomingToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingIncomingToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingIncomingFollowAudioFlag() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingIncomingFollowAudioFlag;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean queryIncomingFollowAudioToggleStatus() {
        return loadSystemSettingBoolean(KEY_INCOMING_FOLLOW_AUDIO_TOGGLE, 0);
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingNotificationToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingNotificationToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingMusicToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingMusicToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingPowerOnToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingPowerOnToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingChargeToggle() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingChargeToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getSettingChargeFollowLevelFlag() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingChargeFollowLevelFlag;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getChargeFullToggleStatus() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingCharegeFullToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getChargeLowPowerToggleStatus() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingLowPowerToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public boolean getAtmosphereToggleStatus() {
        boolean z;
        synchronized (this.mLock) {
            z = this.settingAtmosphereToggle;
        }
        return z;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public int getAtmosphereSpeed() {
        int i;
        synchronized (this.mLock) {
            i = this.settingAtmosphereSpeed;
        }
        return i;
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public int queryAtmosphereSpeed() {
        return loadSystemSettingInt(KEY_ATMOSPHERE_SPEED, 0);
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public void saveModeChangeMainToggleStatus(int type, boolean flag) {
        synchronized (this.mLock) {
            int i = 1;
            boolean status = loadSystemSettingBoolean(KEY_MAIN_TOGGLE, 1);
            VSlog.e(TAG, "Save Power mainToggle change, type=" + type + " flag:" + flag + " savePowerModeMainToggleStatusBefore:" + this.savePowerModeMainToggleStatusBefore + " savePowerModeMainToggleChangeCount:" + this.savePowerModeMainToggleChangeCount + " status:" + status);
            if (type == 0) {
                if (!flag) {
                    Settings.Secure.putIntForUser(this.mContext.getContentResolver(), KEY_ATMOSPHERE_TOGGLE, 0, -2);
                    this.savePowerModeMainToggleStatusBefore = status ? 1 : -1;
                    this.savePowerModeMainToggleChangeCount = 0;
                    if (status) {
                        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), KEY_MAIN_TOGGLE, 0, -2);
                    }
                } else {
                    if (this.savePowerModeMainToggleStatusBefore > 0 && this.savePowerModeMainToggleChangeCount <= 1 && !status) {
                        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), KEY_MAIN_TOGGLE, 1, -2);
                    }
                    this.savePowerModeMainToggleStatusBefore = 0;
                    this.savePowerModeMainToggleChangeCount = -1;
                }
            }
            if (type == 1) {
                if (!flag) {
                    Settings.Secure.putIntForUser(this.mContext.getContentResolver(), KEY_ATMOSPHERE_TOGGLE, 0, -2);
                    if (!status) {
                        i = -1;
                    }
                    this.saveSpPowerModeMainToggleStatusBefore = i;
                    this.savePowerModeMainToggleChangeCount = 0;
                    if (status) {
                        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), KEY_MAIN_TOGGLE, 0, -2);
                    }
                } else {
                    if (this.saveSpPowerModeMainToggleStatusBefore > 0 && this.savePowerModeMainToggleChangeCount <= 1 && !status) {
                        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), KEY_MAIN_TOGGLE, 1, -2);
                    }
                    this.saveSpPowerModeMainToggleStatusBefore = 0;
                    this.savePowerModeMainToggleChangeCount = -1;
                }
            }
        }
        if (!flag) {
            this.mService.stopLightByLightType(502, null);
        }
    }

    @Override // com.vivo.services.vivolight.IDBSetting
    public void updateBootConfigReseverD(int[] color) {
        updateBootConfigReseverD(this.settingMainToggle, this.settingPowerOnToggle, color, this.settingBrightnessLevel);
    }
}
