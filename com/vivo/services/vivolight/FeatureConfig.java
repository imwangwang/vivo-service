package com.vivo.services.vivolight;

import android.os.SystemProperties;
import android.util.FtFeature;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;

/* loaded from: classes.dex */
public class FeatureConfig {
    public static final int BASE_ANIMATION_NO = 1000;
    public static final int CHARGESUPPORT_BY_LEVEL = 1;
    public static final int CHARGE_SUPPORT_BY_ACTION = 2;
    public static final int CHARGE_SUPPORT_NO = 0;
    public static final boolean IS_EX_PROJECT;
    public static final boolean IS_SHARE_TORCH;
    public static final int LIGHT_CASE;
    private static final int[] MUSIC_LIGHT_TYPE;
    public static final int MUSIC_SUPPORT_NO = 0;
    public static final int MUSIC_SUPPORT_WITHOUT_AUDIO = 1;
    public static final int MUSIC_SUPPORT_WITH_AUDIO = 2;
    public static final int[] OLD_LIGHT_CASE;
    private static final String PROP_COLORED_LIGHT = "persist.sys.colored.light";
    private static final String[] SUPPORT_CAMERA_LIGHT_MODEL;
    public static final int SUPPORT_CAMERA_LIGHT_MODEL_VALUE = 2;
    public static final int SUPPORT_CHARGE;
    private static final String[] SUPPORT_LINE_LIGHT_MODEL;
    public static final int SUPPORT_LINE_LIGHT_MODEL_VALUE = 1;
    public static final int SUPPORT_MONO_LIGHT_MODEL_VALUE = 3;
    public static final int SUPPORT_MONO_RGB_LIGHT_MODEL_VALUE = 5;
    public static final int SUPPORT_MONO_RGB_MULTI_COLOR_LIGHT_MODEL_VALUE = 7;
    public static final int SUPPORT_MULTI_RGB_LIGHT_MODEL_VALUE = 6;
    public static final int SUPPORT_MUSIC;
    public static final int SUPPORT_SOFT_LIGHT_MODEL_VALUE = 4;
    private static final String TAG = "DynamicLight-Feature";
    public static final String PROJECT_NAME = SystemProperties.get("ro.vivo.product.model", "null");
    public static final int light_case = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.extralight", "support_light_type", "0"));

    static {
        LIGHT_CASE = light_case > 0 ? light_case : "PD2423F_EX".equals(PROJECT_NAME) ? 4 : 0;
        SUPPORT_MUSIC = SystemProperties.getInt("ro.vlight.music.support", 0);
        SUPPORT_CHARGE = SystemProperties.getInt("ro.vlight.charge.support", 0);
        IS_EX_PROJECT = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
        IS_SHARE_TORCH = "true".equals(FtFeature.getFeatureAttribute("vivo.hardware.extralight", "light_share_torch", "false"));
        OLD_LIGHT_CASE = new int[]{3, 4, 5};
        SUPPORT_LINE_LIGHT_MODEL = new String[]{"PD1824", "PD1824B", "PD1916", "PD1922"};
        SUPPORT_CAMERA_LIGHT_MODEL = new String[]{"PD1829", "PD1836", "PD1836F_EX"};
        MUSIC_LIGHT_TYPE = new int[]{32, 33, 34, 87, 88, 89, 90, 91, 92, 93, 94, 95, 96, 97, 98, 99, 100, 101};
    }

    public static int supportMusicLightType() {
        if (LIGHT_CASE == 6) {
            return 2;
        }
        if (LIGHT_CASE == 7) {
            return 1;
        }
        return ((LIGHT_CASE == 4 || LIGHT_CASE == 3 || LIGHT_CASE == 5) && SUPPORT_MUSIC == 1) ? 1 : 0;
    }

    public static int supportChargeLightType() {
        if (LIGHT_CASE == 5 || LIGHT_CASE == 7) {
            return 2;
        }
        if (LIGHT_CASE == 6) {
            return IS_EX_PROJECT ? 2 : 1;
        }
        return 0;
    }

    public static boolean supportMoodLight() {
        if (LIGHT_CASE == 6 && IS_EX_PROJECT) {
            return true;
        }
        return false;
    }
}
