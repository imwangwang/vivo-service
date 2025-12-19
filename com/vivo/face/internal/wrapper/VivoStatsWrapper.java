package com.vivo.face.internal.wrapper;

import android.os.IBinder;
import android.os.ServiceManager;
import com.android.internal.app.IBatteryStats;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public final class VivoStatsWrapper {
    private static final String TAG = "Utils";

    public static int noteStats(int what, int arg1, int arg2) {
        IBinder batteryService = ServiceManager.getService("batterystats");
        if (batteryService == null) {
            VLog.w(TAG, "no battery service!");
            return -1;
        }
        IBatteryStats.Stub.asInterface(batteryService);
        return -1;
    }
}
