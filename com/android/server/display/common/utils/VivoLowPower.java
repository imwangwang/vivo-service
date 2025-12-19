package com.android.server.display.common.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.FtBuild;
import android.os.PowerManager;
import android.provider.Settings;
import com.android.server.display.common.callback.ILowPowerCallback;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLowPower {
    private static final String ACTION_SUPER_SAVER = "intent.action.super_power_save_send";
    public static final int LOW_POWER_MODE_TYPE = 2;
    private static final int NORMAL_POWER_MODE_TYPE = 1;
    public static final String POWER_SAVE_TYPE = "power_save_type";
    private static final String SPS_ACTION_ENTER = "entered";
    private static final String SPS_ACTION_EXIT = "exited";
    private static final String SPS_KEY_ACTION = "sps_action";
    static final String TAG = "VivoLowPower";
    private static final ArrayList<ILowPowerCallback> mLowPowerListeners = new ArrayList<>();
    private static volatile VivoLowPower mVivoLowPower = null;
    private Context mContext;
    private final Object mLock = new Object();
    private boolean mLowPowerEnable = false;
    private boolean mSuperSaveEnable = false;
    private BatteryManager mBatteryManager = null;
    private BatteryChangeRecevier mBatteryChangeRecevier = null;
    private int mBatteryLevel = 0;
    private int mBatteryTemperature = 300;
    private final ContentObserver mLowPowerObserver = new ContentObserver(null) { // from class: com.android.server.display.common.utils.VivoLowPower.1
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                int lowPowerLevel = Settings.System.getIntForUser(VivoLowPower.this.mContext.getContentResolver(), "power_save_type", 0, -2);
                VSlog.d(VivoLowPower.TAG, "onChange:  lowPowerLevel = " + lowPowerLevel);
                VivoLowPower.this.setLowPowerEnable(lowPowerLevel == 2);
                VivoLowPower.this.updatePowerState(lowPowerLevel);
            } catch (Exception e) {
                VSlog.e(VivoLowPower.TAG, "onChange: mLowPowerObserver SettingNotFoundException:" + e.getMessage());
            }
        }
    };

    private VivoLowPower(Context context) {
        this.mContext = context;
        registerLowPowerReceiver();
    }

    public static VivoLowPower getInstance(Context context) {
        VivoLowPower vivoLowPower;
        synchronized (VivoLowPower.class) {
            if (mVivoLowPower == null) {
                mVivoLowPower = new VivoLowPower(context);
            }
            vivoLowPower = mVivoLowPower;
        }
        return vivoLowPower;
    }

    private class LowPowerReceiver extends BroadcastReceiver {
        private LowPowerReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.os.action.POWER_SAVE_MODE_CHANGED".equals(action)) {
                try {
                    PowerManager pm = (PowerManager) VivoLowPower.this.mContext.getSystemService("power");
                    boolean isPowerSaveMode = pm.isPowerSaveMode();
                    VSlog.d(VivoLowPower.TAG, "onReceive: now is in save mode " + pm.isPowerSaveMode());
                    int lowPowerLevel = isPowerSaveMode ? 2 : 0;
                    VivoLowPower.this.setLowPowerEnable(isPowerSaveMode);
                    VivoLowPower.this.updatePowerState(lowPowerLevel);
                } catch (Exception e) {
                    VSlog.e(VivoLowPower.TAG, " exception = " + e.getMessage());
                }
            }
        }
    }

    private void registerLowPowerReceiver() {
        LowPowerReceiver lowPowerReceiver = new LowPowerReceiver();
        IntentFilter filter = new IntentFilter();
        if ("vos".equals(FtBuild.getOsName())) {
            filter.addAction("android.os.action.POWER_SAVE_MODE_CHANGED");
        } else {
            this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("power_save_type"), false, this.mLowPowerObserver, -1);
            int lowPowerLevel = Settings.System.getIntForUser(this.mContext.getContentResolver(), "power_save_type", 0, -2);
            if (lowPowerLevel == 2) {
                this.mLowPowerObserver.onChange(false, null);
            }
        }
        filter.addAction("intent.action.super_power_save_send");
        this.mContext.registerReceiver(lowPowerReceiver, filter, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePowerState(int lowPowerLevel) {
        if (getLowPowerEnable() || getSuperSaveEnable()) {
        }
        synchronized (mLowPowerListeners) {
            for (int i = mLowPowerListeners.size() - 1; i >= 0; i--) {
                ILowPowerCallback listener = mLowPowerListeners.get(i);
                listener.onLowPowerChanged(lowPowerLevel);
            }
        }
    }

    public static void registerLowPowerListener(ILowPowerCallback listener) {
        synchronized (mLowPowerListeners) {
            if (!mLowPowerListeners.contains(listener)) {
                mLowPowerListeners.add(listener);
                VSlog.d(TAG, "registerLowPowerListener:  " + listener);
            }
        }
    }

    public static void unregisterLowPowerListener(ILowPowerCallback listener) {
        synchronized (mLowPowerListeners) {
            if (mLowPowerListeners.contains(listener)) {
                mLowPowerListeners.remove(listener);
                VSlog.d(TAG, "unregisterLowPowerListener:  " + listener);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLowPowerEnable(boolean bEnable) {
        synchronized (this.mLock) {
            this.mLowPowerEnable = bEnable;
        }
    }

    public boolean getLowPowerEnable() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mLowPowerEnable;
        }
        return z;
    }

    private void setSuperSaveEnable(boolean bEnable) {
        synchronized (this.mLock) {
            this.mSuperSaveEnable = bEnable;
        }
    }

    private boolean getSuperSaveEnable() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mSuperSaveEnable;
        }
        return z;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateBatteryLevel(int batteryLevel) {
        synchronized (mLowPowerListeners) {
            this.mBatteryLevel = batteryLevel;
            for (int i = mLowPowerListeners.size() - 1; i >= 0; i--) {
                ILowPowerCallback listener = mLowPowerListeners.get(i);
                listener.onBatteryLevelChanged(batteryLevel);
                VSlog.d(TAG, "onBatteryLevelChanged batteryLevel = " + batteryLevel);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateBatteryTemperature(int batteryTemperature) {
        if (this.mBatteryTemperature == batteryTemperature || batteryTemperature < 0) {
            return;
        }
        synchronized (mLowPowerListeners) {
            this.mBatteryTemperature = batteryTemperature;
            for (int i = mLowPowerListeners.size() - 1; i >= 0; i--) {
                ILowPowerCallback listener = mLowPowerListeners.get(i);
                listener.onBatteryTemperatureChanged(batteryTemperature);
                VSlog.d(TAG, "onBatteryTemperatureChanged batteryTemperature = " + batteryTemperature);
            }
        }
    }

    public void registBatteryRecevier() {
        this.mBatteryManager = (BatteryManager) this.mContext.getSystemService("batterymanager");
        this.mBatteryChangeRecevier = new BatteryChangeRecevier();
        IntentFilter batteryFilter = new IntentFilter("android.intent.action.BATTERY_CHANGED");
        this.mContext.registerReceiver(this.mBatteryChangeRecevier, batteryFilter, 2);
        int batteryLevel = this.mBatteryManager.getIntProperty(4);
        if (this.mBatteryLevel == batteryLevel || batteryLevel < 0) {
            return;
        }
        updateBatteryLevel(batteryLevel);
    }

    private class BatteryChangeRecevier extends BroadcastReceiver {
        private BatteryChangeRecevier() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            String action = intent.getAction();
            if (action.equals("android.intent.action.BATTERY_CHANGED")) {
                try {
                    int batteryLevel = intent.getIntExtra("level", -1);
                    if (VivoLowPower.this.mBatteryLevel != batteryLevel && batteryLevel >= 0) {
                        VivoLowPower.this.updateBatteryLevel(batteryLevel);
                        int batteryTemperature = intent.getIntExtra("temperature", 3000) / 10;
                        VivoLowPower.this.updateBatteryTemperature(batteryTemperature);
                    }
                } catch (Exception e) {
                    VSlog.e(VivoLowPower.TAG, "get battery level exception:" + e);
                    VivoLcmUtils.printStackTrace(e);
                }
            }
        }
    }
}
