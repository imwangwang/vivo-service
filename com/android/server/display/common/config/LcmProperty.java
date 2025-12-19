package com.android.server.display.common.config;

import android.os.SystemProperties;
import com.android.server.display.common.utils.LcmPropertyProvider;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;

/* loaded from: classes.dex */
public class LcmProperty {
    public static final String AUTOCCT_MAXBLUE = "persist.sys.autocct.maxblue";
    public static final String AUTOCCT_MAXGREEN = "persist.sys.autocct.maxgreen";
    public static final String AUTOCCT_MAXRED = "persist.sys.autocct.maxred";
    public static final String AUTOCCT_MINBLUE = "persist.sys.autocct.minblue";
    public static final String AUTOCCT_MINGREEN = "persist.sys.autocct.mingreen";
    public static final String AUTOCCT_MINRED = "persist.sys.autocct.minred";
    public static final String BLUELIGHT_E1PRO_MINBLUE = "persist.sys.bluelight.e1pro.minblue";
    public static final String BLUELIGHT_E1PRO_MINGREEN = "persist.sys.bluelight.e1pro.mingreen";
    public static final String BLUELIGHT_E1PRO_MINRED = "persist.sys.bluelight.e1pro.minred";
    public static final String BLUELIGHT_FACTOR = "persist.sys.bluelight.ui.vivo";
    public static final String BLUELIGHT_FINGERPRINT_DEFBLUE = "persist.sys.bluelight.fingerprint.defblue";
    public static final String BLUELIGHT_FINGERPRINT_DEFGREEN = "persist.sys.bluelight.fingerprint.defgreen";
    public static final String BLUELIGHT_FINGERPRINT_DEFRED = "persist.sys.bluelight.fingerprint.defred";
    public static final String BLUELIGHT_FINGERPRINT_MAXBLUE = "persist.sys.bluelight.fingerprint.maxblue";
    public static final String BLUELIGHT_FINGERPRINT_MAXGREEN = "persist.sys.bluelight.fingerprint.maxgreen";
    public static final String BLUELIGHT_FINGERPRINT_MAXRED = "persist.sys.bluelight.fingerprint.maxred";
    public static final String BLUELIGHT_FINGERPRINT_MINBLUE = "persist.sys.bluelight.fingerprint.minblue";
    public static final String BLUELIGHT_FINGERPRINT_MINGREEN = "persist.sys.bluelight.fingerprint.mingreen";
    public static final String BLUELIGHT_FINGERPRINT_MINRED = "persist.sys.bluelight.fingerprint.minred";
    public static final String BLUELIGHT_MANAGE_DEFBLUE = "persist.sys.bluelight.manage.defblue";
    public static final String BLUELIGHT_MANAGE_DEFGREEN = "persist.sys.bluelight.manage.defgreen";
    public static final String BLUELIGHT_MANAGE_DEFRED = "persist.sys.bluelight.manage.defred";
    public static final String BLUELIGHT_MANAGE_MINBLUE = "persist.sys.bluelight.manage.minblue";
    public static final String BLUELIGHT_MANAGE_MINGREEN = "persist.sys.bluelight.manage.mingreen";
    public static final String BLUELIGHT_MANAGE_MINRED = "persist.sys.bluelight.manage.minred";
    public static final String BLUELIGHT_MAXBLUE = "persist.sys.bluelight.maxblue";
    public static final String BLUELIGHT_MAXGREEN = "persist.sys.bluelight.maxgreen";
    public static final String BLUELIGHT_MAXRED = "persist.sys.bluelight.maxred";
    public static final String BLUELIGHT_MINBLUE = "persist.sys.bluelight.standard.maxblue";
    public static final String BLUELIGHT_MINGREEN = "persist.sys.bluelight.standard.maxgreen";
    public static final String BLUELIGHT_MINRED = "persist.sys.bluelight.standard.maxred";
    public static final String BLUELIGHT_MODE = "persist.sys.bluelight.en.vivo";
    public static final String BLUELIGHT_RATIO = "persist.system.vivo.bluelight.ratio";
    public static final String BLUELIGHT_STANDARD_DEFBLUE = "persist.sys.bluelight.standard.defblue";
    public static final String BLUELIGHT_STANDARD_DEFGREEN = "persist.sys.bluelight.standard.defgreen";
    public static final String BLUELIGHT_STANDARD_DEFRED = "persist.sys.bluelight.standard.defred";
    public static final String BLUELIGHT_STANDARD_MAXBLUE = "persist.sys.bluelight.standard.maxblue";
    public static final String BLUELIGHT_STANDARD_MAXGREEN = "ppersist.sys.bluelight.standard.maxgreen";
    public static final String BLUELIGHT_STANDARD_MAXRED = "persist.sys.bluelight.standard.maxred";
    public static final String BLUELIGHT_STANDARD_MINBLUE = "persist.sys.bluelight.standard.minblue";
    public static final String BLUELIGHT_STANDARD_MINGREEN = "persist.sys.bluelight.standard.mingreen";
    public static final String BLUELIGHT_STANDARD_MINRED = "persist.sys.bluelight.standard.minred";
    public static final String BRIGHTNESS_DEBUG = "persist.vivo.lcm.brightness.debug";
    public static final String COLORGAMUT_MODE = "persist.sys.colourgamut.en.vivo";
    public static final String COLORTEMP_DEFBLUE = "persist.sys.colortemp.defblue";
    public static final String COLORTEMP_DEFGREEN = "persist.sys.colortemp.defgreen";
    public static final String COLORTEMP_DEFRED = "persist.sys.colortemp.defred";
    public static final String COLORTEMP_E1PRO_MAXBLUE = "persist.sys.colortemp.e1pro.maxblue";
    public static final String COLORTEMP_E1PRO_MAXGREEN = "persist.sys.colortemp.e1pro.maxgreen";
    public static final String COLORTEMP_E1PRO_MAXRED = "persist.sys.colortemp.e1pro.maxred";
    public static final String COLORTEMP_E1PRO_MINBLUE = "persist.sys.colortemp.e1pro.minblue";
    public static final String COLORTEMP_E1PRO_MINGREEN = "persist.sys.colortemp.e1pro.mingreen";
    public static final String COLORTEMP_E1PRO_MINRED = "persist.sys.colortemp.e1pro.minred";
    public static final String COLORTEMP_FACTOR = "persist.sys.colortemp.ui.vivo";
    public static final String COLORTEMP_FINGERPRINT_DEFBLUE = "persist.sys.colortemp.fingerprint.defblue";
    public static final String COLORTEMP_FINGERPRINT_DEFGREEN = "persist.sys.colortemp.fingerprint.defgreen";
    public static final String COLORTEMP_FINGERPRINT_DEFRED = "persist.sys.colortemp.fingerprint.defred";
    public static final String COLORTEMP_FINGERPRINT_MAXBLUE = "persist.sys.colortemp.fingerprint.maxblue";
    public static final String COLORTEMP_FINGERPRINT_MAXGREEN = "persist.sys.colortemp.fingerprint.maxgreen";
    public static final String COLORTEMP_FINGERPRINT_MAXRED = "persist.sys.colortemp.fingerprint.maxred";
    public static final String COLORTEMP_FINGERPRINT_MINBLUE = "persist.sys.colortemp.fingerprint.minblue";
    public static final String COLORTEMP_FINGERPRINT_MINGREEN = "persist.sys.colortemp.fingerprint.mingreen";
    public static final String COLORTEMP_FINGERPRINT_MINRED = "persist.sys.colortemp.fingerprint.minred";
    public static final String COLORTEMP_MANAGE_DEFBLUE = "persist.sys.colortemp.manage.defblue";
    public static final String COLORTEMP_MANAGE_DEFGREEN = "persist.sys.colortemp.manage.defgreen";
    public static final String COLORTEMP_MANAGE_DEFRED = "persist.sys.colortemp.manage.defred";
    public static final String COLORTEMP_MANAGE_MAXBLUE = "persist.sys.colortemp.manage.maxblue";
    public static final String COLORTEMP_MANAGE_MAXGREEN = "persist.sys.colortemp.manage.maxgreen";
    public static final String COLORTEMP_MANAGE_MAXRED = "persist.sys.colortemp.manage.maxred";
    public static final String COLORTEMP_MANAGE_MINBLUE = "persist.sys.colortemp.manage.minblue";
    public static final String COLORTEMP_MANAGE_MINGREEN = "persist.sys.colortemp.manage.mingreen";
    public static final String COLORTEMP_MANAGE_MINRED = "persist.sys.colortemp.manage.minred";
    public static final String COLORTEMP_MAXBLUE = "persist.sys.colortemp.maxblue";
    public static final String COLORTEMP_MAXGREEN = "persist.sys.colortemp.maxgreen";
    public static final String COLORTEMP_MAXRED = "persist.sys.colortemp.maxred";
    public static final String COLORTEMP_MINBLUE = "persist.sys.colortemp.minblue";
    public static final String COLORTEMP_MINGREEN = "persist.sys.colortemp.mingreen";
    public static final String COLORTEMP_MINRED = "persist.sys.colortemp.minred";
    public static final String COLORTEMP_MODE = "persist.sys.colortemp.en.vivo";
    public static final String COLORTEMP_STANDARD_DEFBLUE = "persist.sys.colortemp.standard.defblue";
    public static final String COLORTEMP_STANDARD_DEFGREEN = "persist.sys.colortemp.standard.defgreen";
    public static final String COLORTEMP_STANDARD_DEFRED = "persist.sys.colortemp.standard.defred";
    public static final String COLORTEMP_STANDARD_MAXBLUE = "persist.sys.colortemp.standard.maxblue";
    public static final String COLORTEMP_STANDARD_MAXGREEN = "persist.sys.colortemp.standard.maxgreen";
    public static final String COLORTEMP_STANDARD_MAXRED = "persist.sys.colortemp.standard.maxred";
    public static final String COLORTEMP_STANDARD_MINBLUE = "persist.sys.colortemp.standard.minblue";
    public static final String COLORTEMP_STANDARD_MINGREEN = "persist.sys.colortemp.standard.mingreen";
    public static final String COLORTEMP_STANDARD_MINRED = "persist.sys.colortemp.standard.minred";
    public static final String DC_DEBUG = "persist.vivo.lcm.dc.debug";
    public static final int DEFAULT_AUTOCCT_MAXBLUE = 255;
    public static final int DEFAULT_AUTOCCT_MAXGREEN = 243;
    public static final int DEFAULT_AUTOCCT_MAXRED = 238;
    public static final int DEFAULT_AUTOCCT_MINBLUE = 198;
    public static final int DEFAULT_AUTOCCT_MINGREEN = 241;
    public static final int DEFAULT_AUTOCCT_MINRED = 255;
    public static final int DEFAULT_BLUELIGHT_E1PRO_MINBLUE = 85;
    public static final int DEFAULT_BLUELIGHT_E1PRO_MINGREEN = 175;
    public static final int DEFAULT_BLUELIGHT_E1PRO_MINRED = 255;
    public static final int DEFAULT_BLUELIGHT_FACTOR = 127;
    public static final int DEFAULT_BLUELIGHT_FINGERPRINT_DEFBLUE = 198;
    public static final int DEFAULT_BLUELIGHT_FINGERPRINT_DEFGREEN = 235;
    public static final int DEFAULT_BLUELIGHT_FINGERPRINT_DEFRED = 255;
    public static final int DEFAULT_BLUELIGHT_FINGERPRINT_MAXBLUE = 255;
    public static final int DEFAULT_BLUELIGHT_FINGERPRINT_MAXGREEN = 255;
    public static final int DEFAULT_BLUELIGHT_FINGERPRINT_MAXRED = 255;
    public static final int DEFAULT_BLUELIGHT_FINGERPRINT_MINBLUE = 157;
    public static final int DEFAULT_BLUELIGHT_FINGERPRINT_MINGREEN = 218;
    public static final int DEFAULT_BLUELIGHT_FINGERPRINT_MINRED = 255;
    public static final int DEFAULT_BLUELIGHT_MANAGE_DEFBLUE = 170;
    public static final int DEFAULT_BLUELIGHT_MANAGE_DEFGREEN = 210;
    public static final int DEFAULT_BLUELIGHT_MANAGE_DEFRED = 233;
    public static final int DEFAULT_BLUELIGHT_MANAGE_MINBLUE = 100;
    public static final int DEFAULT_BLUELIGHT_MANAGE_MINGREEN = 177;
    public static final int DEFAULT_BLUELIGHT_MANAGE_MINRED = 255;
    public static final int DEFAULT_BLUELIGHT_MAXBLUE = 255;
    public static final int DEFAULT_BLUELIGHT_MAXGREEN = 255;
    public static final int DEFAULT_BLUELIGHT_MAXRED = 255;
    public static final int DEFAULT_BLUELIGHT_MINBLUE = 153;
    public static final int DEFAULT_BLUELIGHT_MINGREEN = 214;
    public static final int DEFAULT_BLUELIGHT_MINRED = 248;
    public static final int DEFAULT_BLUELIGHT_MODE = 0;
    public static final int DEFAULT_BLUELIGHT_RATIO = 255;
    public static final int DEFAULT_BLUELIGHT_STANDARD_DEFBLUE = 145;
    public static final int DEFAULT_BLUELIGHT_STANDARD_DEFGREEN = 200;
    public static final int DEFAULT_BLUELIGHT_STANDARD_DEFRED = 240;
    public static final int DEFAULT_BLUELIGHT_STANDARD_MAXBLUE = 255;
    public static final int DEFAULT_BLUELIGHT_STANDARD_MAXGREEN = 255;
    public static final int DEFAULT_BLUELIGHT_STANDARD_MAXRED = 255;
    public static final int DEFAULT_BLUELIGHT_STANDARD_MINBLUE = 75;
    public static final int DEFAULT_BLUELIGHT_STANDARD_MINGREEN = 165;
    public static final int DEFAULT_BLUELIGHT_STANDARD_MINRED = 245;
    public static final boolean DEFAULT_BRIGHTNESS_DEBUG = false;
    public static final int DEFAULT_COLORGAMUT_MODE = 0;
    public static final int DEFAULT_COLORTEMP_DEFBLUE = 255;
    public static final int DEFAULT_COLORTEMP_DEFGREEN = 255;
    public static final int DEFAULT_COLORTEMP_DEFRED = 255;
    public static final int DEFAULT_COLORTEMP_E1PRO_MAXBLUE = 255;
    public static final int DEFAULT_COLORTEMP_E1PRO_MAXGREEN = 233;
    public static final int DEFAULT_COLORTEMP_E1PRO_MAXRED = 230;
    public static final int DEFAULT_COLORTEMP_E1PRO_MINBLUE = 145;
    public static final int DEFAULT_COLORTEMP_E1PRO_MINGREEN = 220;
    public static final int DEFAULT_COLORTEMP_E1PRO_MINRED = 255;
    public static final int DEFAULT_COLORTEMP_FACTOR = 127;
    public static final int DEFAULT_COLORTEMP_FINGERPRINT_DEFBLUE = 255;
    public static final int DEFAULT_COLORTEMP_FINGERPRINT_DEFGREEN = 255;
    public static final int DEFAULT_COLORTEMP_FINGERPRINT_DEFRED = 255;
    public static final int DEFAULT_COLORTEMP_FINGERPRINT_MAXBLUE = 198;
    public static final int DEFAULT_COLORTEMP_FINGERPRINT_MAXGREEN = 235;
    public static final int DEFAULT_COLORTEMP_FINGERPRINT_MAXRED = 255;
    public static final int DEFAULT_COLORTEMP_FINGERPRINT_MINBLUE = 157;
    public static final int DEFAULT_COLORTEMP_FINGERPRINT_MINGREEN = 218;
    public static final int DEFAULT_COLORTEMP_FINGERPRINT_MINRED = 255;
    public static final int DEFAULT_COLORTEMP_MANAGE_DEFBLUE = 255;
    public static final int DEFAULT_COLORTEMP_MANAGE_DEFGREEN = 255;
    public static final int DEFAULT_COLORTEMP_MANAGE_DEFRED = 255;
    public static final int DEFAULT_COLORTEMP_MANAGE_MAXBLUE = 255;
    public static final int DEFAULT_COLORTEMP_MANAGE_MAXGREEN = 220;
    public static final int DEFAULT_COLORTEMP_MANAGE_MAXRED = 208;
    public static final int DEFAULT_COLORTEMP_MANAGE_MINBLUE = 177;
    public static final int DEFAULT_COLORTEMP_MANAGE_MINGREEN = 232;
    public static final int DEFAULT_COLORTEMP_MANAGE_MINRED = 255;
    public static final int DEFAULT_COLORTEMP_MAXBLUE = 255;
    public static final int DEFAULT_COLORTEMP_MAXGREEN = 243;
    public static final int DEFAULT_COLORTEMP_MAXRED = 238;
    public static final int DEFAULT_COLORTEMP_MINBLUE = 198;
    public static final int DEFAULT_COLORTEMP_MINGREEN = 241;
    public static final int DEFAULT_COLORTEMP_MINRED = 255;
    public static final int DEFAULT_COLORTEMP_MODE = 4;
    public static final int DEFAULT_COLORTEMP_STANDARD_DEFBLUE = 255;
    public static final int DEFAULT_COLORTEMP_STANDARD_DEFGREEN = 255;
    public static final int DEFAULT_COLORTEMP_STANDARD_DEFRED = 255;
    public static final int DEFAULT_COLORTEMP_STANDARD_MAXBLUE = 255;
    public static final int DEFAULT_COLORTEMP_STANDARD_MAXGREEN = 233;
    public static final int DEFAULT_COLORTEMP_STANDARD_MAXRED = 216;
    public static final int DEFAULT_COLORTEMP_STANDARD_MINBLUE = 145;
    public static final int DEFAULT_COLORTEMP_STANDARD_MINGREEN = 230;
    public static final int DEFAULT_COLORTEMP_STANDARD_MINRED = 255;
    public static final boolean DEFAULT_DC_DEBUG = false;
    public static final boolean DEFAULT_DISABLE_ESD = false;
    public static final boolean DEFAULT_DISABLE_SRE = false;
    public static final boolean DEFAULT_DISPLAYIC_DEBUG = true;
    public static final boolean DEFAULT_DISPLAYIC_ENABLE = true;
    public static final boolean DEFAULT_DISPLAYIC_PARTIAL_UPDATE = false;
    public static final String DEFAULT_DISPLAYIC_SUPPORT = "nt72325";
    public static final boolean DEFAULT_DISPLAY_ENHANCE_DEBUG = false;
    public static final boolean DEFAULT_ELEC_SRE_SUPPORT = false;
    public static final boolean DEFAULT_ENABLE_ESD = false;
    public static final boolean DEFAULT_ENABLE_SRE = false;
    public static final boolean DEFAULT_ESD_DEBUG = false;
    public static final boolean DEFAULT_FACTORY_MODE = false;
    public static final int DEFAULT_HBM_LEVEL_PROPERTY = 0;
    public static final int DEFAULT_HBM_MSLEEP = 8;
    public static final int DEFAULT_HBM_STEP = 3600;
    public static final boolean DEFAULT_HDR10PLUSREMAP_DEBUG = true;
    public static final boolean DEFAULT_HIGHT_TEMP_TEST = false;
    public static final boolean DEFAULT_LCMUTILS_DEBUG = false;
    public static final boolean DEFAULT_LCM_BRIGHTNESS_DEBUG = true;
    public static final String DEFAULT_LIGHT_THRESHOLD = "500";
    public static final long DEFAULT_MEMC_ACCU_TIME = 0;
    public static final boolean DEFAULT_MEMC_WINDOW_ENABLE = false;
    public static final int DEFAULT_MTK_BLUELIGHT_FACTOR = 127;
    public static final int DEFAULT_MTK_BLUELIGHT_MODE = 0;
    public static final int DEFAULT_ORE_MSLEEP = 8;
    public static final int DEFAULT_ORE_STEP = 3600;
    public static final int DEFAULT_PANEL_CALIBRATION = 0;
    public static final int DEFAULT_PANEL_MAX_NIT = 0;
    public static final String DEFAULT_PANEL_TYPE = "unknown";
    public static final int DEFAULT_RGBGAIN_RATIOBLUE = 203;
    public static final int DEFAULT_RGBGAIN_RATIOGREEN = 252;
    public static final int DEFAULT_RGBGAIN_RATIORED = 255;
    public static final long DEFAULT_SDR2HDR_ACCU_TIME = 0;
    public static final int DEFAULT_SMART_AOD = 0;
    public static final boolean DEFAULT_SRE_DEBUG = true;
    public static final int DEFAULT_SRE_MSLEEP = 8;
    public static final int DEFAULT_SRE_STEP = 3600;
    public static final boolean DEFAULT_SUPER_LCD = false;
    public static final String DEFAULT_SYS_LOG_CTRL = "no";
    public static final int DEFAULT_VIVO_CCT_NOTIFICATION_MAX_TIME = 1;
    public static final String DEFAULT_VIVO_DEVICE_TYPE = "null";
    public static final int DEFAULT_VIVO_NOTIFICATION_COUNT = 3;
    public static final String DEFAULT_VIVO_PRODUCT_MODEL = "unkown";
    public static final String DEFAULT_VIVO_PRODUCT_MODEL_BBK = "unkown";
    public static final String DEFAULT_VIVO_PROXIMITY = "null";
    public static final String DISABLE_ESD = "persist.vivo.lcmesd.disable";
    public static final String DISABLE_SRE = "persist.vivo.lcmsre.disable";
    public static final String DISPLAYIC_DEBUG = "persist.vivo.displayic.debug";
    public static final String DISPLAYIC_ENABLE = "persist.vivo.displayic.enable";
    public static final String DISPLAYIC_PARTIAL_UPDATE = "ro.vivo.phone.partial_update";
    public static final String DISPLAYIC_SUPPORT = "persist.vivo.support.displayic";
    public static final String DISPLAY_ENHANCE_DEBUG = "persist.vivo.display.enhance.debug";
    public static final String ELEC_SRE_SUPPORT = "persist.vivo.elec_sre.support";
    public static final String ENABLE_ESD = "persist.vivo.lcmesd.enable";
    public static final String ENABLE_SRE = "persist.vivo.lcmsre.enable";
    public static final String ESD_DEBUG = "debug.lcmesd.log";
    public static final String FACTORY_MODE = "persist.sys.factory.mode";
    public static final String HBM_LEVEL_PROPERTY = "persist.vivo.phone.hbm_level";
    public static final String HBM_MSLEEP = "debug.vivosre.hbm_level_msleep_value";
    public static final String HBM_STEP = "debug.vivosre.hbm_level_step_value";
    public static final String HDR10PLUSREMAP_DEBUG = "persist.vivo.hdr10PlusRemap.log";
    public static final String HIGHT_TEMP_TEST = "persist.vivo.hight.temperature.test";
    public static final String LCMUTILS_DEBUG = "debug.vivo.lcmutils.log";
    public static final String LCM_BRIGHTNESS_DEBUG = "persist.vivo.lcm_brightness.log";
    public static final String LIGHT_THRESHOLD = "persist.sys.light_threshold";
    public static final String MEMC_ACCU_TIME = "persist.sys.hardware.memc.accu_time";
    public static final String MEMC_WINDOW_ENABLE = "persist.vivo.memc.window.enable";
    public static final String MTK_BLUELIGHT_FACTOR = "persist.sys.mtkbluelight.ui.vivo";
    public static final String MTK_BLUELIGHT_MODE = "persist.sys.mtkbluelight.en.vivo";
    public static final String NOVA_VER_327 = "NT72327";
    public static final String NOVA_VER_335 = "NT72335";
    public static final String NOVA_VER_DPIC10 = "DPIC1.0";
    public static final String NOVA_VER_V2 = "NT72326_IC2.0";
    public static final String ORE_MSLEEP = "debug.vivosre.ore_level_msleep_value";
    public static final String ORE_STEP = "debug.vivosre.ore_level_step_value";
    public static final String PANEL_CALIBRATION = "persist.vivo.panel.calibration";
    public static final String PANEL_TYPE = "persist.vivo.phone.panel_type";
    public static final String RGBGAIN_RATIOBLUE = "persist.sys.rgbgain.ratioblue";
    public static final String RGBGAIN_RATIOGREEN = "persist.sys.rgbgain.ratiogreen";
    public static final String RGBGAIN_RATIORED = "persist.sys.rgbgain.ratiored";
    public static final String SDR2HDR_ACCU_TIME = "persist.sys.video.sdr2hdr.accu_time";
    public static final String SMART_AOD = "persist.vivo.phone.smart_aod";
    public static final String SRE_DEBUG = "debug.lcmsre.log";
    public static final String SRE_MSLEEP = "debug.vivosre.sre_level_msleep_value";
    public static final String SRE_STEP = "debug.vivosre.sre_level_step_value";
    public static final String SUPER_LCD = "persist.vivo.phone.super_lcd";
    public static final String SYS_LOG_CTRL = "persist.sys.log.ctrl";
    public static final String VIVO_CCT_NOTIFICATION_COUNT = "persist.sys.cct_notification.count";
    public static final String VIVO_CCT_NOTIFICATION_MAX_TIME = "persist.sys.cct_notification.max_time";
    public static final String VIVO_DEMO_MODEL = "ro.device.demo";
    public static final String VIVO_DEVICE_TYPE = "ro.vivo.device.type";
    public static final String VIVO_NOTIFICATION_COUNT = "persist.sys.notification.count";
    public static final String VIVO_NOVA_DISPLAY_VER = "persist.vivo.displayic.ver";
    public static final String VIVO_PRODUCT_MODEL = "ro.vivo.product.model";
    public static final String VIVO_PRODUCT_MODEL_BBK = "ro.product.model.bbk";
    public static final String VIVO_PRODUCT_VERSION = "ro.vivo.product.version";
    public static final String VIVO_PROXIMITY = "persist.vivo.proximity";
    public static final String VIVO_TEMP_COLOR_B = "persist.vivo.temp_color.b";
    public static final String VIVO_TEMP_COLOR_G = "persist.vivo.temp_color.g";
    public static final String VIVO_TEMP_COLOR_R = "persist.vivo.temp_color.r";
    public static final boolean mDeburnInSupport;
    public static final boolean mIsPhone;
    public static boolean mIsTft;
    public static final boolean mLowNitProject;
    public static boolean mOverSeas;
    public static String mPanelType;
    public static final String mProductModel;
    public static final String mProductVersion;
    public static final boolean mSupportSuperLcd;
    public static final String PANEL_MAX_NIT = "persist.vivo.phone.panel_max_nit";
    public static final int mPanelMaxNit = getInt(PANEL_MAX_NIT);

    public static boolean getBoolean(String prop) {
        return getBoolean(prop, false);
    }

    public static boolean getBoolean(String prop, boolean bDefault) {
        if (LcmPropertyProvider.isSupport() && LcmPropertyProvider.hasProperty(prop)) {
            return LcmPropertyProvider.getBoolean(prop, bDefault);
        }
        return SystemProperties.getBoolean(prop, bDefault);
    }

    public static int getInt(String prop) {
        return getInt(prop, -1);
    }

    public static int getInt(String prop, int iDefault) {
        if (LcmPropertyProvider.isSupport() && LcmPropertyProvider.hasProperty(prop)) {
            return LcmPropertyProvider.getInt(prop, iDefault);
        }
        return SystemProperties.getInt(prop, iDefault);
    }

    public static long getLong(String prop) {
        return getLong(prop, -1L);
    }

    public static long getLong(String prop, long lDefault) {
        if (LcmPropertyProvider.isSupport() && LcmPropertyProvider.hasProperty(prop)) {
            return LcmPropertyProvider.getLong(prop, lDefault);
        }
        return SystemProperties.getLong(prop, lDefault);
    }

    public static String getString(String prop) {
        return getString(prop, "null");
    }

    public static String getString(String prop, String sDefault) {
        if (LcmPropertyProvider.isSupport() && LcmPropertyProvider.hasProperty(prop)) {
            return LcmPropertyProvider.getString(prop, sDefault);
        }
        return SystemProperties.get(prop, sDefault);
    }

    static {
        mLowNitProject = mPanelMaxNit == 430;
        mSupportSuperLcd = getBoolean(SUPER_LCD, false);
        mPanelType = getString(PANEL_TYPE, "unknown").toLowerCase();
        mIsTft = getString(PANEL_TYPE, "unknown").toLowerCase().startsWith("tft");
        mOverSeas = getBoolean(ISystemPropKey.VERSION_OVERSEA, false);
        mProductModel = getString("ro.vivo.product.model");
        mProductVersion = getString(VIVO_PRODUCT_VERSION);
        mIsPhone = getString(VIVO_DEVICE_TYPE, "unknown").toLowerCase().equals("phone");
        mDeburnInSupport = getInt("persist.vendor.sys.pq.oddmr_dbi_support") == 1;
    }
}
