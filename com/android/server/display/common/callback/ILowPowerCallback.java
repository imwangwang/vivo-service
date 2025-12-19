package com.android.server.display.common.callback;

/* loaded from: classes.dex */
public interface ILowPowerCallback {
    void onBatteryLevelChanged(int i);

    void onBatteryTemperatureChanged(int i);

    void onLowPowerChanged(int i);
}
