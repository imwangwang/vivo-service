package com.android.server.display.color.displayenhance;

import android.content.Context;
import android.provider.Settings;
import com.android.server.display.common.utils.VivoTemperature;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
abstract class DisplayEnhanceController {
    private static final String SDR2HDR_IS_HIGH_TEMP_SETTING = "sdr2hdr_is_high_temp_setting";
    static final String TAG = "DisplayEnhanceController";
    public boolean isHighTemp;
    private Context mContext;
    public boolean isMainSwitchOpen = false;
    public boolean isUserMainSwitchOpen = false;
    public List<String> mAppPackageList = new ArrayList();
    public Map<String, Integer> mAppSwitch = new HashMap();
    public final Object mAppSwitchLock = new Object();
    public final Object mMainSwitchLock = new Object();

    public abstract int getDisplayEnhanceState();

    public DisplayEnhanceController(Context context) {
        this.isHighTemp = false;
        this.mContext = context;
        this.isHighTemp = getHighTempSetting() == 1;
    }

    public boolean isMainSwitchOpen() {
        return this.isMainSwitchOpen;
    }

    public void setDisplayEnhanceState(int state) {
        this.isUserMainSwitchOpen = state == 1;
        this.isMainSwitchOpen = state == 1;
        putHighTempSetting(0);
    }

    public boolean checkLowPowerStatus(int lowPowerLevel) {
        VSlog.d(TAG, "checkLowPowerStatus: lowPowerLevel=" + lowPowerLevel + "  isUserMainSwitchOpen = " + this.isUserMainSwitchOpen + " isMainSwitchOpen = " + this.isMainSwitchOpen);
        if (lowPowerLevel == 2 && this.isUserMainSwitchOpen) {
            this.isMainSwitchOpen = false;
            VSlog.d(TAG, "Sdr2Hdr Battery status is low. Change display enhancement status to " + this.isMainSwitchOpen);
            return true;
        }
        if (lowPowerLevel == 2 || !this.isUserMainSwitchOpen || this.isMainSwitchOpen) {
            return false;
        }
        this.isMainSwitchOpen = true;
        VSlog.d(TAG, "Sdr2Hdr Battery status is normal. Change display enhancement status to " + this.isMainSwitchOpen);
        return true;
    }

    public boolean checkTemperature(int temperature) {
        if (!this.isMainSwitchOpen && !this.isHighTemp) {
            return false;
        }
        if (temperature >= VivoTemperature.TEMPERATURE_MAX && !this.isHighTemp && this.isUserMainSwitchOpen) {
            this.isMainSwitchOpen = false;
            putHighTempSetting(1);
            VSlog.d(TAG, "Sdr2Hdr Temperature is too high. Change display enhancement status to " + this.isMainSwitchOpen);
            return true;
        }
        if (temperature >= VivoTemperature.TEMPERATURE_MAX - 1 || !this.isHighTemp || !this.isUserMainSwitchOpen || this.isMainSwitchOpen) {
            return false;
        }
        this.isMainSwitchOpen = true;
        putHighTempSetting(0);
        VSlog.d(TAG, "Sdr2Hdr Temperature is down. Change display enhancement status to " + this.isMainSwitchOpen);
        return true;
    }

    public void putHighTempSetting(int value) {
        VSlog.d(TAG, "putHighTempSetting: " + value);
        this.isHighTemp = value == 1;
        Settings.System.putIntForUser(this.mContext.getContentResolver(), SDR2HDR_IS_HIGH_TEMP_SETTING, value, -2);
    }

    public int getHighTempSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), SDR2HDR_IS_HIGH_TEMP_SETTING, 0, -2);
        return value;
    }

    public void initAppSwitch(String appSwitch) {
        if (appSwitch != null) {
            try {
                JSONObject object = new JSONObject(appSwitch);
                synchronized (this.mAppSwitchLock) {
                    for (String name : this.mAppSwitch.keySet()) {
                        if (object.has(name)) {
                            int oldState = ((Integer) object.get(name)).intValue();
                            if (this.mAppSwitch.get(name) != null && this.mAppSwitch.get(name).intValue() != oldState) {
                                this.mAppSwitch.put(name, Integer.valueOf(oldState));
                                VSlog.d(TAG, "set AppSwitch: app=" + name + "  value=" + oldState);
                            }
                        }
                    }
                }
            } catch (JSONException e) {
                VSlog.e(TAG, "initAppSwitch: json parse exception " + e);
            }
        }
    }

    public List<String> getSupportAppList() {
        return this.mAppPackageList;
    }

    public void setPackageSettingState(String name, int state) {
        if (name == null) {
            return;
        }
        synchronized (this.mAppSwitchLock) {
            Integer oldStateInteger = this.mAppSwitch.get(name);
            int oldState = oldStateInteger != null ? oldStateInteger.intValue() : 0;
            VSlog.d(TAG, "setPackageSettingState: name=" + name + ", state=" + state + ", oldState=" + oldState);
            if (oldState == state) {
                return;
            }
            this.mAppSwitch.put(name, Integer.valueOf(state));
        }
    }

    public int getPackageSettingState(String name) {
        synchronized (this.mAppSwitchLock) {
            if (!this.mAppSwitch.isEmpty() && name != null) {
                Integer state = this.mAppSwitch.get(name);
                if (state == null) {
                    return 0;
                }
                return state.intValue();
            }
            return 0;
        }
    }
}
