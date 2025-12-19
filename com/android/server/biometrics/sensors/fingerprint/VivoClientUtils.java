package com.android.server.biometrics.sensors.fingerprint;

import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.hardware.fingerprint.Fingerprint;
import android.provider.Settings;
import com.android.server.biometrics.Utils;
import com.vivo.fingerprint.Slog;
import java.util.List;

/* loaded from: classes.dex */
public final class VivoClientUtils {
    private static final String TAG = "VivoClientUtils";

    public static int initType(int types, boolean isSysOwner) {
        int tempType = 16777215 & types;
        if (tempType == 0 || !isSysOwner) {
            return 1;
        }
        return tempType;
    }

    public static int getFingerprintMode(Context context, String owner, boolean isDoubleFingerprintMode) {
        if (isDoubleFingerprintMode) {
            return 1;
        }
        if (!Utils.isKeyguard(context, owner)) {
            return 0;
        }
        ContentResolver contentResolver = context.getContentResolver();
        int xspaceMode = Settings.System.getInt(contentResolver, "xspace_fingerprint_verify_way", 0);
        if (xspaceMode != 2) {
            return 0;
        }
        return 2;
    }

    public static List<Fingerprint> getFingerprints(Context context, int sensorId, int targetUserId, int type, List<Fingerprint> verifyList) {
        verifyList.clear();
        StringBuilder verifyTemplates = new StringBuilder();
        List<Fingerprint> allFingerprintList = FingerprintUtils.getLegacyInstance(sensorId).getBiometricsForUser(context, targetUserId, -1);
        if (allFingerprintList == null) {
            Slog.warning(TAG, "verify Templates is null!");
            return null;
        }
        for (Fingerprint fingerprint : allFingerprintList) {
            if ((fingerprint.getType() & type) == 0) {
                Slog.debug(TAG, "filter out fingerId:" + fingerprint.getBiometricId());
            } else {
                verifyList.add(fingerprint);
                if (verifyTemplates.length() > 0) {
                    verifyTemplates.append(';');
                }
                verifyTemplates.append(fingerprint.getBiometricId());
            }
        }
        Slog.debug(TAG, "verifyTemplates = " + verifyTemplates.toString());
        return allFingerprintList;
    }

    public static boolean vibrateSuccess(LinearVibrate vibrate) {
        return vibrate != null && vibrate.vibrateAuthSuccess();
    }

    public static boolean vibrateError(LinearVibrate vibrate) {
        return vibrate != null && vibrate.vibrateAuthFailed();
    }

    public static boolean isSystemOwner(Context context, String owner) throws PackageManager.NameNotFoundException {
        PackageManager pm = context.getPackageManager();
        try {
            PackageInfo pkgInfo = pm.getPackageInfo(owner, 1048576);
            if (pkgInfo != null) {
                return true;
            }
            return false;
        } catch (PackageManager.NameNotFoundException e) {
            Slog.debug(TAG, "not sys owner: " + owner);
            return false;
        }
    }

    public static int getAcquiredFpId(int vendorCode) {
        int acquiredFpId = Integer.MAX_VALUE & vendorCode;
        Slog.debug(TAG, "acquire fp: " + acquiredFpId);
        return acquiredFpId;
    }

    public static boolean isFpIdInAcuiredInfo(int acquiredInfo, int vendorCode, int fingerprintMode) {
        if (acquiredInfo == 6) {
            return (fingerprintMode == 1 || fingerprintMode == 2) && (vendorCode & Integer.MIN_VALUE) == Integer.MIN_VALUE;
        }
        return false;
    }

    public static boolean isXSpaceAuthClient(int type) {
        return (type & 4) == 4;
    }

    public static boolean isInFingerprintList(int fpId, List<Fingerprint> fpList) {
        if (fpList == null) {
            return false;
        }
        for (Fingerprint fingerprint : fpList) {
            if (fpId == fingerprint.getBiometricId()) {
                return true;
            }
        }
        return false;
    }
}
