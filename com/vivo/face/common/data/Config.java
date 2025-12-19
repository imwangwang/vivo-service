package com.vivo.face.common.data;

import android.content.Context;
import android.hardware.fingerprint.FingerprintManager;
import android.hardware.fingerprint.FingerprintSensorPropertiesInternal;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.FtFeature;
import com.vivo.face.common.utils.FaceLog;
import java.util.List;

/* loaded from: classes.dex */
public final class Config {
    private static final String PRODUCT = SystemProperties.get("ro.vivo.product.model", "unknown").toLowerCase();
    private static final boolean SUPPORT_POPUPCAMERA = FtFeature.isFeatureSupport(64);
    private static final String TAG = "Config";

    private static boolean isPD1832F_EX() {
        return TextUtils.equals(PRODUCT, "pd1832f_ex");
    }

    public static boolean isPD1821() {
        return PRODUCT.startsWith("pd1821");
    }

    public static void intProperties(Context context) {
        FaceLog.i(TAG, "init properties");
        if (isPD1821()) {
            SystemProperties.set("persist.vivo.face.no.effect", "1");
        }
        if (isPD1832F_EX()) {
            SystemProperties.set("persist.vivo.face.finger.combine", "1");
        }
        if (!isPD1821() && !SUPPORT_POPUPCAMERA && isFingerprintOptical(context)) {
            if (context.getPackageManager().hasSystemFeature("android.hardware.biometrics.face") || context.getPackageManager().hasSystemFeature("vendor.vivo.hardware.biometrics.face")) {
                SystemProperties.set("persist.vivo.face.finger.combine", "1");
            }
        }
    }

    public static boolean isFingerprintOptical(Context context) {
        return getFingerprintType(context) == 3;
    }

    public static int getFingerprintType(Context context) {
        if (context.getPackageManager().hasSystemFeature("android.hardware.fingerprint")) {
            FingerprintManager fingerprintManager = (FingerprintManager) context.getSystemService(FingerprintManager.class);
            List<FingerprintSensorPropertiesInternal> sensorProperties = fingerprintManager.getSensorPropertiesInternal();
            if (sensorProperties.size() > 0) {
                FingerprintSensorPropertiesInternal property = sensorProperties.get(0);
                return property.sensorType;
            }
        }
        return 0;
    }
}
