package com.vivo.services.vivolight;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.FtBuild;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.vivo.services.rms.ProcessList;
import vendor.pixelworks.hardware.display.VendorConfig;
import vivo.app.vivolight.VivoLightRecord;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SavePowerUtil {
    private static final String ACTION_SUPER_SAVER = "intent.action.super_power_save_send";
    private static final int LOW_POWER_MODE_TYPE = 2;
    private static final int NORMAL_POWER_MODE_TYPE = 1;
    private static final String POWER_SAVE_TYPE = "power_save_type";
    private static final String SPS_ACTION_ENTER = "entered";
    private static final String SPS_ACTION_EXIT = "exited";
    private static final String SPS_KEY_ACTION = "sps_action";
    static final String TAG = "DynamicLight-Power";
    private Intent mAlarmIntent;
    private AlarmManager mBatteryAlarmManager;
    private final Context mContext;
    private PendingIntent mPendingIntent;
    private final VivoLightManagerService mService;
    private final Object mLock = new Object();
    private volatile boolean mLowPowerEnable = false;
    private volatile boolean mSuperSaveEnable = false;
    private int mPluggedStatus = 0;
    private int mEngine = 0;
    private int mPowerLevel = -1;
    private int mBatteryFullStatus = -1;
    private boolean mLowPowerAlarmOnStatus = false;
    private final Object mAlarmLock = new Object();
    private final ContentObserver mLowPowerObserver = new ContentObserver(null) { // from class: com.vivo.services.vivolight.SavePowerUtil.1
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            SavePowerUtil.this.updateLowPowerStatus(true);
        }
    };
    private BroadcastReceiver mLowPowerReceiver = new BroadcastReceiver() { // from class: com.vivo.services.vivolight.SavePowerUtil.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            char c;
            String action = intent.getAction();
            switch (action.hashCode()) {
                case 1015623789:
                    if (action.equals("com.vivo.LOW_POWER_LIGHT_DATA")) {
                        c = 0;
                        break;
                    }
                default:
                    c = 65535;
                    break;
            }
            switch (c) {
                case 0:
                    VSlog.d(SavePowerUtil.TAG, "Low power onAlarm boardcast");
                    if (FeatureConfig.supportChargeLightType() != 2) {
                        return;
                    }
                    synchronized (SavePowerUtil.this.mAlarmLock) {
                        SavePowerUtil.this.mService.playChargeLightFx(2);
                        if (SavePowerUtil.this.mLowPowerAlarmOnStatus) {
                            long triggerTime = SystemClock.elapsedRealtime() + 290000;
                            if (SavePowerUtil.this.mBatteryAlarmManager == null) {
                                SavePowerUtil.this.mBatteryAlarmManager = (AlarmManager) SavePowerUtil.this.mContext.getSystemService("alarm");
                                if (SavePowerUtil.this.mBatteryAlarmManager == null) {
                                    VSlog.d(SavePowerUtil.TAG, "Get AlarmManager failed");
                                    return;
                                }
                            }
                            if (SavePowerUtil.this.mPendingIntent == null) {
                                SavePowerUtil.this.mPendingIntent = PendingIntent.getBroadcast(SavePowerUtil.this.mContext, 0, SavePowerUtil.this.mAlarmIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
                                if (SavePowerUtil.this.mPendingIntent == null) {
                                    VSlog.d(SavePowerUtil.TAG, "Get PendingIntent failed");
                                    return;
                                }
                            }
                            SavePowerUtil.this.mBatteryAlarmManager.setExactAndAllowWhileIdle(2, triggerTime, SavePowerUtil.this.mPendingIntent);
                        }
                        return;
                    }
                default:
                    return;
            }
        }
    };

    public SavePowerUtil(Context context, VivoLightManagerService service) {
        this.mContext = context;
        this.mService = service;
        if (FeatureConfig.supportChargeLightType() == 2) {
            IntentFilter sintentFilter = new IntentFilter();
            sintentFilter.addAction("com.vivo.LOW_POWER_LIGHT_DATA");
            this.mContext.registerReceiver(this.mLowPowerReceiver, sintentFilter, null, null, 2);
            this.mBatteryAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
            this.mAlarmIntent = new Intent("com.vivo.LOW_POWER_LIGHT_DATA");
            this.mPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, this.mAlarmIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        }
        registerLowPowerReceiver();
    }

    private class LowPowerReceiver extends BroadcastReceiver {
        private LowPowerReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.os.action.POWER_SAVE_MODE_CHANGED".equals(action)) {
                try {
                    PowerManager pm = (PowerManager) SavePowerUtil.this.mContext.getSystemService("power");
                    boolean isPowerSaveMode = pm.isPowerSaveMode();
                    VSlog.d(SavePowerUtil.TAG, "onReceive: now is in save mode " + isPowerSaveMode);
                    SavePowerUtil.this.setLowPowerEnable(isPowerSaveMode);
                    return;
                } catch (Exception e) {
                    VSlog.e(SavePowerUtil.TAG, " exception = " + e.getMessage());
                    return;
                }
            }
            if ("intent.action.super_power_save_send".equals(action)) {
                String extra = "";
                try {
                    extra = intent.getStringExtra("sps_action");
                } catch (Exception e2) {
                    e2.printStackTrace();
                }
                if ("entered".equals(extra)) {
                    VSlog.d(SavePowerUtil.TAG, "SPS_ACTION_ENTER");
                    SavePowerUtil.this.setSuperSaveEnable(true);
                    return;
                } else if ("exited".equals(extra)) {
                    VSlog.d(SavePowerUtil.TAG, "SPS_ACTION_EXIT");
                    SavePowerUtil.this.setSuperSaveEnable(false);
                    return;
                } else {
                    VSlog.d(SavePowerUtil.TAG, "Super save " + extra);
                    return;
                }
            }
            if (action.equals("android.intent.action.BATTERY_CHANGED")) {
                int powerLevel = intent.getIntExtra("level", -1);
                int pluggedStatus = intent.getIntExtra("plugged", -1);
                int engine = intent.getIntExtra("engine", -1);
                int fullStatus = intent.getIntExtra(MTKMFRCController.CALLBACK_TAG_STATUS, -1);
                if (FeatureConfig.supportChargeLightType() == 1) {
                    SavePowerUtil.this.dealChargeLights(powerLevel, pluggedStatus, engine);
                    return;
                } else {
                    if (FeatureConfig.supportChargeLightType() == 2) {
                        SavePowerUtil.this.dealChargeLightsEx(powerLevel, pluggedStatus, engine, true, fullStatus);
                        return;
                    }
                    return;
                }
            }
            VSlog.d(SavePowerUtil.TAG, "onReceive: now invalid action " + action);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateLowPowerStatus(boolean selfChangeFlag) {
        try {
            int lowPowerLevel = Settings.System.getIntForUser(this.mContext.getContentResolver(), "power_save_type", 0, -2);
            VSlog.d(TAG, "Low power onChange, changeFlag=" + selfChangeFlag + ", lowPowerLevel = " + lowPowerLevel);
            setLowPowerEnable(lowPowerLevel == 2);
        } catch (Exception e) {
            VSlog.e(TAG, "Low power onChange, mLowPowerObserver SettingNotFoundException:" + e.getMessage());
        }
    }

    private void registerLowPowerReceiver() {
        LowPowerReceiver lowPowerReceiver = new LowPowerReceiver();
        IntentFilter filter = new IntentFilter();
        if ("vos".equals(FtBuild.getOsName())) {
            filter.addAction("android.os.action.POWER_SAVE_MODE_CHANGED");
        } else {
            this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("power_save_type"), false, this.mLowPowerObserver, -1);
            updateLowPowerStatus(false);
        }
        filter.addAction("intent.action.super_power_save_send");
        if (FeatureConfig.supportChargeLightType() != 0) {
            filter.addAction("android.intent.action.BATTERY_CHANGED");
        }
        this.mContext.registerReceiver(lowPowerReceiver, filter, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int setLowPowerEnable(boolean bEnable) {
        int ret;
        synchronized (this.mLock) {
            ret = 0;
            if (this.mLowPowerEnable != bEnable) {
                ret = 1;
                this.mService.changeMainToggleForSaveMode(0, !bEnable);
            }
            this.mLowPowerEnable = bEnable;
        }
        return ret;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int setSuperSaveEnable(boolean bEnable) {
        int ret;
        synchronized (this.mLock) {
            ret = 0;
            if (this.mSuperSaveEnable != bEnable) {
                ret = 1;
                this.mService.changeMainToggleForSaveMode(1, !bEnable);
            }
            this.mSuperSaveEnable = bEnable;
        }
        return ret;
    }

    private static int chargeLevelStage(int level) {
        if (level >= 0 && level <= 20) {
            return 0;
        }
        if (21 <= level && level <= 49) {
            return 1;
        }
        if (50 <= level && level <= 79) {
            return 2;
        }
        if (80 <= level && level <= 99) {
            return 3;
        }
        return 4;
    }

    public int getCurrentPowerLevel() {
        return chargeLevelStage(this.mPowerLevel);
    }

    public void triggerLowPowerLight() {
        if (FeatureConfig.supportChargeLightType() == 2) {
            dealChargeLightsEx(this.mPowerLevel, this.mPluggedStatus, this.mEngine, false, this.mBatteryFullStatus);
        }
    }

    public void cancleLowPowerForUnlock() {
        if (FeatureConfig.supportChargeLightType() == 2) {
            handlerLowerPower(false, false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dealChargeLights(int powerLevel, int pluggedStatus, int engine) {
        VivoLightRecord record;
        VivoLightRecord record2;
        VSlog.d(TAG, "dealChargeLights, pluggedStatus=" + pluggedStatus + " mPluggedStatus=" + this.mPluggedStatus + " powerLevel=" + powerLevel + " mPowerLevel=" + this.mPowerLevel + " engine=" + engine + " mEngine=" + this.mEngine);
        if (pluggedStatus != 0) {
            if (this.mPluggedStatus == 0) {
                int stage = chargeLevelStage(powerLevel);
                this.mService.stopLightByLightType(ProcessList.SERVICE_B_ADJ, null);
                if (stage >= 0 && stage < SettingManagerV6Util.CHARGE_AUTO_COLOR_LIST.length) {
                    if (stage == 4) {
                        record2 = new VivoLightRecord(FeatureConfig.LIGHT_CASE, "com.vivo.charge", ProcessList.SERVICE_B_ADJ, false, true, 1);
                    } else {
                        record2 = new VivoLightRecord(FeatureConfig.LIGHT_CASE, "com.vivo.charge", ProcessList.SERVICE_B_ADJ, false, false, 0);
                    }
                    record2.setLocalExtra(stage);
                    this.mService.startLight(this.mService, record2);
                }
            } else if (chargeLevelStage(this.mPowerLevel) != chargeLevelStage(powerLevel)) {
                int stage2 = chargeLevelStage(powerLevel);
                this.mService.stopLightByLightType(ProcessList.SERVICE_B_ADJ, null);
                if (stage2 >= 0 && stage2 < SettingManagerV6Util.CHARGE_AUTO_COLOR_LIST.length) {
                    if (stage2 == 4) {
                        record = new VivoLightRecord(FeatureConfig.LIGHT_CASE, "com.vivo.charge", ProcessList.SERVICE_B_ADJ, false, true, 1);
                    } else {
                        record = new VivoLightRecord(FeatureConfig.LIGHT_CASE, "com.vivo.charge", ProcessList.SERVICE_B_ADJ, false, false, 0);
                    }
                    record.setLocalExtra(stage2);
                    this.mService.startLight(this.mService, record);
                }
            }
        } else if (this.mPluggedStatus != 0) {
            this.mService.stopLightByLightType(ProcessList.SERVICE_B_ADJ, null);
        }
        this.mPluggedStatus = pluggedStatus;
        this.mEngine = engine;
        this.mPowerLevel = powerLevel;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dealChargeLightsEx(int powerLevel, int pluggedStatus, int engine, boolean flag, int fullStatus) {
        VSlog.d(TAG, "dealChargeLightsEx, pluggedStatus=" + pluggedStatus + " mPluggedStatus=" + this.mPluggedStatus + " powerLevel=" + powerLevel + " mPowerLevel=" + this.mPowerLevel + " engine=" + engine + " mEngine=" + this.mEngine + " flag=" + flag + " fullStatus=" + fullStatus);
        if (pluggedStatus != 0) {
            if (this.mPluggedStatus == 0) {
                handlerLowerPower(false, flag);
                this.mService.playChargeLightFx(0);
            }
            if (powerLevel == 100 && fullStatus == 5 && this.mBatteryFullStatus != 5) {
                this.mService.stopLightByLightType(VendorConfig.TYPE_MAX, null);
                this.mService.playChargeLightFx(1);
            }
        } else {
            if (powerLevel <= 20) {
                handlerLowerPower(true, flag);
            } else {
                handlerLowerPower(false, flag);
            }
            if (this.mPluggedStatus != 0) {
                this.mService.stopLightByLightType(VendorConfig.TYPE_MAX, null);
                this.mService.stopLightByLightType(512, null);
            }
        }
        this.mPluggedStatus = pluggedStatus;
        this.mEngine = engine;
        this.mPowerLevel = powerLevel;
        this.mBatteryFullStatus = fullStatus;
    }

    private void handlerLowerPower(boolean start, boolean way) {
        int ret;
        synchronized (this.mAlarmLock) {
            VSlog.d(TAG, "on low power light +++++++ " + this.mLowPowerAlarmOnStatus + " start=" + start);
            if (start) {
                if (this.mService.isCancelLowPowerForUnlockAndScreenOff()) {
                    if (this.mLowPowerAlarmOnStatus) {
                        if (this.mBatteryAlarmManager == null) {
                            this.mBatteryAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
                            if (this.mBatteryAlarmManager == null) {
                                VSlog.d(TAG, "Get AlarmManager failed");
                                return;
                            }
                        }
                        if (this.mPendingIntent == null) {
                            this.mPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, this.mAlarmIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
                            if (this.mPendingIntent == null) {
                                VSlog.d(TAG, "Get PendingIntent failed");
                                return;
                            }
                        }
                        this.mBatteryAlarmManager.cancel(this.mPendingIntent);
                        this.mLowPowerAlarmOnStatus = false;
                    }
                    VSlog.d(TAG, "Screen on, no need low power light");
                    return;
                }
                if (!this.mLowPowerAlarmOnStatus) {
                    VSlog.d(TAG, "First on low power light");
                    if (way) {
                        ret = this.mService.playChargeLightFx(2);
                    } else {
                        ret = this.mService.playChargeLightFx(3);
                    }
                    if (ret < 0) {
                        VSlog.d(TAG, "low power light failed");
                        return;
                    }
                    long triggerTime = SystemClock.elapsedRealtime() + 290000;
                    if (this.mBatteryAlarmManager == null) {
                        this.mBatteryAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
                        if (this.mBatteryAlarmManager == null) {
                            VSlog.d(TAG, "Get AlarmManager failed");
                            return;
                        }
                    }
                    if (this.mPendingIntent == null) {
                        this.mPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, this.mAlarmIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
                        if (this.mPendingIntent == null) {
                            VSlog.d(TAG, "Get PendingIntent failed");
                            return;
                        }
                    }
                    this.mBatteryAlarmManager.setExactAndAllowWhileIdle(2, triggerTime, this.mPendingIntent);
                    this.mLowPowerAlarmOnStatus = true;
                }
            } else {
                VSlog.d(TAG, "Low power cancel, mLowPowerAlarmOnStatus=" + this.mLowPowerAlarmOnStatus);
                this.mService.stopLightByLightType(513, null);
                if (this.mLowPowerAlarmOnStatus) {
                    if (this.mBatteryAlarmManager == null) {
                        this.mBatteryAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
                        if (this.mBatteryAlarmManager == null) {
                            VSlog.d(TAG, "Get AlarmManager failed");
                            return;
                        }
                    }
                    if (this.mPendingIntent == null) {
                        this.mPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, this.mAlarmIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
                        if (this.mPendingIntent == null) {
                            VSlog.d(TAG, "Get PendingIntent failed");
                            return;
                        }
                    }
                    this.mBatteryAlarmManager.cancel(this.mPendingIntent);
                    this.mLowPowerAlarmOnStatus = false;
                }
            }
        }
    }
}
