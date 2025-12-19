package com.vivo.services.qos.util;

import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;

/* loaded from: classes.dex */
public class DeviceUtils {
    private static final String PRODUCT_SOLUTION_MTK = "MTK";
    private static final String PRODUCT_SOLUTION_QCOM = "QCOM";
    private static final String PRODUCT_SOLUTION_SAMSUNG = "SAMSUNG";
    private static final String PRODUCT_SOLUTION_UNISOC = "UNISOC";
    private static int sDisplayHeight;
    private static int sDisplayWidth;
    private static boolean sRotated;
    private static final String PLATFORM = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM, "unKnown");
    private static final String SOLUTION = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unknown");
    private static final String MODEL = SystemProperties.get("ro.vivo.product.model", "unknown");
    private static final String OVERSEA = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL);
    private static int sScreenState = 2;

    public static boolean isScreenOn() {
        return sScreenState == 2;
    }

    public static int getScreenState() {
        return sScreenState;
    }

    public static void setScreenState(int screenState) {
        sScreenState = screenState;
    }

    public static void setDisplayState(int width, int height, boolean rotated) {
        sDisplayWidth = width;
        sDisplayHeight = height;
        sRotated = rotated;
    }

    public static int getsDisplayWidth() {
        return sDisplayWidth;
    }

    public static int getsDisplayHeight() {
        return sDisplayHeight;
    }

    public static boolean isDisplayRotate() {
        return sRotated;
    }

    public static boolean isMTK() {
        return PRODUCT_SOLUTION_MTK.equals(SOLUTION);
    }

    public static boolean isQCOM() {
        return PRODUCT_SOLUTION_QCOM.equals(SOLUTION);
    }

    public static boolean isSAMSUNG() {
        return PRODUCT_SOLUTION_SAMSUNG.equals(SOLUTION);
    }

    public static boolean isUNISOC() {
        return PRODUCT_SOLUTION_UNISOC.equals(SOLUTION);
    }

    public static String getPlatform() {
        return PLATFORM;
    }

    public static String getModel() {
        return MODEL;
    }

    public static boolean isOverSea() {
        return "yes".equals(OVERSEA);
    }

    public static boolean canQoSDump() {
        return SystemProperties.getBoolean(ISystemPropKey.QOS_DUMP, false);
    }

    public static boolean canQoSTest() {
        return SystemProperties.getBoolean(ISystemPropKey.QOS_TEST, false);
    }

    public static boolean getBBKLogCtrl() {
        return "yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL));
    }
}
