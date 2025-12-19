package com.android.server.biometrics.sensors.fingerprint;

import android.content.Context;
import android.hardware.fingerprint.Fingerprint;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.LocalServices;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.fingerprint.DeviceStateMonitor;
import com.vivo.fingerprint.FingerprintConfig;
import com.vivo.fingerprint.Slog;
import com.vivo.fingerprint.ui.FingerprintUiManagerInternal;
import com.vivo.fingerprint.ui.VivoFingerprintServiceCallback;
import java.util.Arrays;
import java.util.List;

/* loaded from: classes.dex */
public class VivoCommonHalProvider implements VivoFingerprintServiceCallback {
    private static final String TAG = "VivoCommonHalProvider";
    private Context mContext;
    private DeviceStateMonitor mDeviceState;
    private FingerprintUiManagerInternal mFingerprintUIManager = (FingerprintUiManagerInternal) LocalServices.getService(FingerprintUiManagerInternal.class);
    private int mFpType;
    private ICommonHal mICommonHal;
    private String[] mSupportDoubleFingerprintVerifyApps;

    public interface ICommonHal {
        List<Fingerprint> getEnrolledFingerprints(int i, int i2, int i3);

        int sendCommandWithBundle(int i, int i2, int i3, String str);
    }

    public VivoCommonHalProvider(Context context) {
        this.mContext = context;
        if (this.mFingerprintUIManager != null) {
            this.mFingerprintUIManager.setVivoFingerprintServiceCallback(this);
        }
        if (FingerprintConfig.isFoldableDevice()) {
            this.mFpType = PropertiesCreator.getSensorTypeEarly(context);
            this.mDeviceState = DeviceStateMonitor.getInstance(this.mContext);
        }
    }

    public void setHalImpl(ICommonHal hal) {
        this.mICommonHal = hal;
    }

    private int sendCommandWithBundle(int command, int arg0, int arg1, String bundle) {
        if (this.mICommonHal != null) {
            return this.mICommonHal.sendCommandWithBundle(command, arg0, arg1, bundle);
        }
        return -1;
    }

    public void updateDoubleFingerprintVerifyApps(String[] doubleFingerprintVerifyApps) {
        this.mSupportDoubleFingerprintVerifyApps = doubleFingerprintVerifyApps;
        Slog.debug(TAG, "updateDoubleFpVerifyAppList " + Arrays.toString(doubleFingerprintVerifyApps));
    }

    public boolean isDoubleFingerprintVerifyClient(String owner, int type) {
        if (!TextUtils.equals("com.android.settings", owner)) {
            return isDoubleOwner(owner);
        }
        Slog.debug(TAG, "auth type: " + type);
        if ((type & 4) == 4) {
            return Settings.System.getInt(this.mContext.getContentResolver(), "xspace_fingerprint_verify_way", 0) == 2;
        }
        if ((type & 16777216) == 16777216) {
            return isDoubleOwner(owner);
        }
        return false;
    }

    private boolean isDoubleOwner(String owner) {
        if (this.mSupportDoubleFingerprintVerifyApps != null) {
            for (String item : this.mSupportDoubleFingerprintVerifyApps) {
                if (TextUtils.equals(item, owner)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isHardwareDetected(int sensorId) {
        if (!FingerprintConfig.isFoldableDevice() || this.mDeviceState == null || !PropertiesCreator.isAnyUdfpsType(this.mFpType)) {
            return true;
        }
        int hardwareStatus = sendCommandWithBundle(32631, 0, 0, "");
        Slog.i(TAG, "isHardwareDetected:" + hardwareStatus);
        if (hardwareStatus == 0) {
            return true;
        }
        if (this.mDeviceState.isDeviceExpand() && hardwareStatus == 1) {
            return true;
        }
        return this.mDeviceState.isDeviceFold() && hardwareStatus == 2;
    }

    public void bindFingerprintsWithType(int sensorId, int[] fpIds, int userId, int type, boolean cleanUpOldTemplate) {
        if (fpIds != null && fpIds.length == 2 && type == 4) {
            String bindStr = fpIds[0] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + fpIds[1] + VivoWmsFoldUiUtil.COMMA_SEPARATOR + userId;
            sendCommandWithBundle(32702, 0, 0, bindStr);
        }
    }

    public void unbindFingerprintsWithType(int sensorId, int[] fpIds, int userId, int type, boolean cleanUpAllTemplate) {
        List<Fingerprint> fpList = null;
        if (this.mICommonHal != null) {
            fpList = this.mICommonHal.getEnrolledFingerprints(sensorId, userId, type);
        }
        if (type == 4 && fpList != null && fpList.size() == 2) {
            String unbindStr = fpList.get(0).getBiometricId() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + fpList.get(1).getBiometricId() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + userId;
            sendCommandWithBundle(32702, 1, 0, unbindStr);
        }
    }

    public void sendDeviceState() {
        if (FingerprintConfig.isFoldableDevice() && this.mDeviceState != null) {
            sendCommandWithBundle(32632, this.mDeviceState.isDeviceExpand() ? 1 : 2, 0, "0");
        }
    }
}
