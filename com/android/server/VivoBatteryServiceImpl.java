package com.android.server;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.hardware.health.HealthInfo;
import android.os.BatteryManagerInternal;
import android.util.Slog;

/* loaded from: classes.dex */
public class VivoBatteryServiceImpl implements IVivoBatteryService {
    private static final String TAG = "VivoBatteryService";
    private BatteryService mBatteryService;
    public int mPositionBatteryLevel = -1;

    public VivoBatteryServiceImpl(BatteryService batteryService) {
        this.mBatteryService = batteryService;
    }

    public void processValuesLocked() {
    }

    public HealthInfo getHealthInfo() {
        return this.mBatteryService.mHealthInfo;
    }

    public int getCriticalBatteryLevel() {
        return this.mBatteryService.mCriticalBatteryLevel;
    }

    public void dummy() {
    }

    public void startPhoneLocationService(Context context, int batterylevel) {
        try {
            BatteryManagerInternal mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
            boolean isPowered = mBatteryManagerInternal.isPowered(mBatteryManagerInternal.getPlugType());
            if (!isPowered && !isPowered && batterylevel <= 5 && batterylevel >= 1 && batterylevel != this.mPositionBatteryLevel) {
                this.mPositionBatteryLevel = batterylevel;
                Slog.d(TAG, "start PhoneLocationService mPositionBatteryLevel= " + this.mPositionBatteryLevel);
                Intent intent = new Intent();
                intent.setComponent(new ComponentName("com.vivo.findphone", "com.vivo.findphone.services.LowBatteryNotificationService"));
                intent.putExtra("msg", batterylevel);
                context.startService(intent);
            }
        } catch (Exception e) {
            Slog.e(TAG, "start PhoneLocationService failed : " + e);
        }
    }
}
