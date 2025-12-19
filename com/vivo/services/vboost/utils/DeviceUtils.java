package com.vivo.services.vboost.utils;

import android.os.SystemProperties;
import android.text.TextUtils;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.vboost.VBoostConstants;
import java.io.File;

/* loaded from: classes.dex */
public class DeviceUtils {
    private static final String PRODUCT_SOLUTION_MTK = "MTK";
    private static final String PRODUCT_SOLUTION_QCOM = "QCOM";
    private static final String PRODUCT_SOLUTION_SAMSUNG = "SAMSUNG";
    private static final String SOLUTION = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unknown");
    private static final String PLATFORM = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM, "unKnown");

    public static boolean isMTK() {
        return PRODUCT_SOLUTION_MTK.equals(SOLUTION);
    }

    public static boolean isQCOM() {
        return PRODUCT_SOLUTION_QCOM.equals(SOLUTION);
    }

    public static boolean isSAMSUNG() {
        return PRODUCT_SOLUTION_SAMSUNG.equals(SOLUTION);
    }

    public static String getPlatform() {
        return PLATFORM;
    }

    public static boolean canVBoostDebug() {
        return SystemProperties.getBoolean("persist.vivo.vboost.debug", false);
    }

    public static int kernelSupportVersion() {
        try {
            String result = VBoostFileUtils.readLine(new File(VBoostConstants.KERNEL_SUPPORT_V_BOOST_PATH));
            return Integer.parseInt(TextUtils.isEmpty(result) ? "-1" : result);
        } catch (Exception e) {
            return -1;
        }
    }
}
