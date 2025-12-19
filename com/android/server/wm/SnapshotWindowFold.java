package com.android.server.wm;

import android.content.ComponentName;
import android.content.Context;
import android.content.res.Configuration;
import com.vivo.fingerprint.DeviceStateMonitor;
import com.vivo.fingerprint.FingerprintConfig;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SnapshotWindowFold {
    private static final String TAG = "SnapshotWindowFold";
    private Context mContext;
    private DeviceStateMonitor mDeviceStateMonitor;
    private boolean mScreenOffDeviceState;

    public SnapshotWindowFold(Context context) {
        this.mContext = context;
        this.mDeviceStateMonitor = DeviceStateMonitor.getInstance(this.mContext);
    }

    public void setScreenOffDeviceState() {
        this.mScreenOffDeviceState = this.mDeviceStateMonitor.isDeviceFold();
    }

    public boolean isScreenOffDeviceChange() {
        return this.mScreenOffDeviceState != this.mDeviceStateMonitor.isDeviceFold();
    }

    public boolean screenLayoutMatchDevice(Configuration snapshotConfig) {
        info("snapshot=" + snapshotConfig, new Object[0]);
        if (snapshotConfig != null) {
            int screenLayoutLongMask = snapshotConfig.screenLayout & 48;
            int i = snapshotConfig.screenLayout & 15;
            if (FingerprintConfig.isFoldableDevice()) {
                if (screenLayoutLongMask == 32 && this.mDeviceStateMonitor.isDeviceExpand()) {
                    return false;
                }
                return (screenLayoutLongMask == 16 && this.mDeviceStateMonitor.isDeviceFold()) ? false : true;
            }
            if (FingerprintConfig.isFlipDevice()) {
                if (screenLayoutLongMask == 16 && this.mDeviceStateMonitor.isDeviceExpand()) {
                    return false;
                }
                return (screenLayoutLongMask == 32 && this.mDeviceStateMonitor.isDeviceFold()) ? false : true;
            }
            return true;
        }
        return true;
    }

    public boolean isSplitVieAndGoogleActivity(ComponentName com2, String[] activityList) {
        String activityStr = com2 == null ? "" : com2.flattenToShortString();
        if (!activityStr.isEmpty()) {
            for (String item : activityList) {
                if (activityStr.startsWith(item)) {
                    info("In fold use activity list", new Object[0]);
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isDeviceFold() {
        return this.mDeviceStateMonitor.isDeviceFold();
    }

    private static void debug(String format, Object... args) {
        VSlog.d(TAG, String.format(format, args));
    }

    private static void info(String format, Object... args) {
        VSlog.i(TAG, String.format(format, args));
    }

    private static void warning(String format, Object... args) {
        VSlog.w(TAG, String.format(format, args));
    }
}
