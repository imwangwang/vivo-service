package com.android.server.display.common.config;

import android.util.FtFeature;
import com.android.server.display.common.utils.LcmFeatureProvider;
import com.android.server.display.common.utils.VivoLcmUtils;
import vendor.vivoservices.x.com.google.common.base.Function;

/* loaded from: classes.dex */
public class LcmFeature {
    public static final String BRIGHTNESS_POLICY_VERSION_2 = "2.0";
    public static final int CCT_DEBOUNCE_TIME;
    public static final boolean CCT_DEBUG;
    public static final int CCT_DOWN_CCT_HIGHINFRARED_STEP;
    public static final int CCT_DOWN_CCT_STEP;
    public static final int CCT_DOWN_DELAY;
    public static final int CCT_DOWN_LUX_STEP;
    public static final boolean CCT_GAMMA_SWITCH;
    public static final int CCT_HIGHINFRARED_LUX_LIMIT;
    public static final float CCT_HIGHINFRARED_RATIO_LIMIT;
    public static final int CCT_INTERPOLATOR;
    public static final float CCT_LC_CHANGE_THRESHOLD;
    public static final int CCT_MAX_VALUE;
    public static final int CCT_TRANSTION_TIME;
    public static final int CCT_UP_CCT_HIGHINFRARED_STEP;
    public static final int CCT_UP_CCT_STEP;
    public static final int CCT_UP_DELAY;
    public static final int CCT_UP_LUX_STEP;
    public static final boolean CCT_USE_HIGHINFRARED;
    public static final int CCT_V2_DARK_TRANSTIONTIME;
    public static final int CCT_V2_DIMMING_STEP;
    public static final boolean CCT_V2_LINEAR_VIVOANIMATE;
    public static final boolean CCT_V2_READ_MODE;
    public static final boolean CCT_V2_SENSOR_FUSION;
    public static final boolean CCT_V2_SIMULATE_APPLE;
    public static final int CCT_V2_SWITCH_DIMMING_STEP;
    public static final boolean CCT_V2_USE_NOLINEAR;
    public static final float DEFAULT_AUTO_EYE_CCT_RATIO;
    public static final boolean IS_DEFAULT_SBD;
    public static final boolean SBD_BRIGHT_COMPENSATE;
    public static final boolean SBD_SUPPORT_VIVOANIMATE;
    public static final int SBD_TRANSTION_TIME;
    public static final Boolean SUPPORT_AUTO_EYE_CCT;
    public static final Boolean SUPPORT_AUTO_EYE_CCT_V2;
    private static final String TAG = "LcmFeature";
    public static final boolean mAppDcLimit;
    public static final int mBlLvlDimmingSleepTime;
    public static final int mBlLvlDimmingSpanValue;
    public static final int mCircleColorTemperature;
    public static final int mColorTemperatureType;
    public static final boolean mCompatibleSmooth;
    public static final byte mConfigDitherPanel;
    public static final int mConfigTargetDitherLevel;
    public static final boolean mDcFpsLimit;
    public static final boolean mDcHdrLimit;
    public static final int mDcPulseDefaultState;
    public static final boolean mDcPulseDisabledByPeak;
    public static final int mDcPulseDisplayId;
    public static final boolean mDcPulseLimitMaxBrightness;
    public static final int mDcPulseSwitchPoint;
    public static final String mDcPulseSwitchSkipPanel;
    public static final String mDefaultResolution;
    public static final int mDemoColorMode;
    public static final int mDemoModeLimitMaxBrightness;
    public static final boolean mDisablePrimaryDitherLevel;
    public static final boolean mDisableSecondaryDitherLevel;
    public static final boolean mDispGrayscaleCompensation;
    public static final boolean mEnableAutoRefresh;
    public static final boolean mEnableCctDefault;
    public static final int mFixRefreshRateByPwm;
    public static final boolean mFoldLimit;
    public static final boolean mGameAppGamut;
    public static final boolean mGameEyeproV1;
    public static final boolean mGameEyeproV2;
    public static final boolean mHbmPolicyCpuFreqLimit;
    public static final boolean mHbmPolicyDsdLimit;
    public static final boolean mHbmPolicyElecSre;
    public static final boolean mHbmPolicyFeature;
    public static final boolean mHbmPolicyPeak;
    public static final boolean mHbmPolicyShellTmp;
    public static final int mInteractiveSpecialId;
    public static final boolean mInteractiveWithPowerSave;
    public static final boolean mIsDisplayPolicyPushV2;
    public static final boolean mIsDolbyLtm;
    public static final boolean mIsDoubleIntervalTime;
    public static final boolean mIsGrayWatcherAttachModel;
    public static final boolean mIsHdrLtm;
    public static final boolean mIsLinearMatrix;
    public static final boolean mIsLtmAvailable;
    public static final boolean mIsOnlyProfessionalDemoReset;
    public static final boolean mIsUltraHdr;
    public static final boolean mIsXdrPhotoLtm;
    public static final int mLcdLmBsDelay;
    public static final int mLmBsDelay;
    public static final String mLogSystemEventId;
    public static final boolean mLtpoGrayLimit;
    public static final boolean mLtpoMinFpsEnable;
    public static final int mLutBLmax;
    public static final int mLutBLmin;
    public static final int mLutLuminance;
    public static final int mLutLuminanceMax;
    public static final int mLutLuminanceNormalMax;
    public static final int mMaxBroadcastCount;
    public static final boolean mMtkDreLevel;
    public static final boolean mMtkDreLimit;
    public static final boolean mMtkHawkeyeV2;
    public static final boolean mNavSupport;
    public static final boolean mNeedHbmBlDiming;
    public static final boolean mNeedSetDitherLevel;
    public static final float mNextIntervalsBroadcastTime;
    public static final String mNovaMemcPassthroughParam;
    public static final boolean mSuppoerVivoColorCorrection;
    public static final boolean mSupport100NitsLut;
    public static final boolean mSupportApScaling;
    public static final boolean mSupportAppHdr;
    public static final boolean mSupportAppHdrBlur;
    public static final boolean mSupportAppPartialUpdate;
    public static final boolean mSupportAppPartialUpdateV2;
    public static final boolean mSupportBlackGrayWatcher;
    public static final boolean mSupportBrUnifiedMapping;
    public static final boolean mSupportBrightnessPolicyV2;
    public static final boolean mSupportColorManager;
    public static final boolean mSupportDc;
    public static final boolean mSupportDcDimmingPwm;
    public static final boolean mSupportDcIris;
    public static final boolean mSupportDcLayer;
    public static final boolean mSupportDcMatrix;
    public static final boolean mSupportDcNightModeExclusion;
    public static final boolean mSupportDcPulseSetting;
    public static final boolean mSupportDcPulseSettingV2;
    public static final boolean mSupportDisplayPolicyPush;
    public static final boolean mSupportDitherTracker;
    public static final boolean mSupportESS2;
    public static final boolean mSupportGameEyepro;
    public static final boolean mSupportGameHdr;
    public static final boolean mSupportHawkeye;
    public static final boolean mSupportHawkeyeForHighFps;
    public static final boolean mSupportHbmBlLvl;
    public static final boolean mSupportHdrRemap;
    public static final boolean mSupportHighBrightnessLut;
    public static final boolean mSupportIrisGameMemc;
    public static final boolean mSupportIrisGameSdr2Hdr;
    public static final String mSupportIrisGameSdr2HdrWidth;
    public static final boolean mSupportIrisVideoMemc;
    public static final boolean mSupportIrisVideoSdr2Hdr;
    public static final boolean mSupportLcdLm;
    public static final boolean mSupportLm;
    public static final boolean mSupportLtpoMinFps;
    public static final boolean mSupportMTKSdr2Hdr;
    public static final boolean mSupportMemcRefreshRate;
    public static final boolean mSupportNovaGameMemc;
    public static final boolean mSupportNovaGameSdr2Hdr;
    public static final boolean mSupportNovaMemc;
    public static final boolean mSupportNovaMemcAcqFpsV1;
    public static final boolean mSupportNovaMemcDiffFrame;
    public static final boolean mSupportNovaMemcPassthrough;
    public static final boolean mSupportNovaV3PlanB;
    public static final boolean mSupportNovaVideoMemc;
    public static final boolean mSupportNovaVideoSdr2Hdr;
    public static final boolean mSupportNovaWithSpr;
    public static final boolean mSupportPanelNodeController;
    public static final boolean mSupportPersonalizedBrightness;
    public static final boolean mSupportRefreshRatePolicy;
    public static final boolean mSupportSBDV1;
    public static final boolean mSupportSBDV2;
    public static final boolean mSupportSBDV3;
    public static final boolean mSupportSetAodRemindStyle;
    public static final boolean mSupportSmoothBrightness;
    public static final boolean mSupportTargetDitherLevel;
    public static final boolean mSupportTemperatureGary;
    public static final boolean mSupportTemperatureGaryV2;
    public static final boolean mSupportVSmoothBrightness;
    public static final boolean mSupportVdsColorManager;
    public static final boolean mSupportVicoModeColorTemp;
    public static final boolean mSupportVicoSleepColorTemp;
    public static final boolean mSupportVideoHdrSw;
    public static final boolean mSupportXdrPhoto;
    public static final boolean mSupportXdrPhotoFoldable;
    public static final boolean mSupportXdrV3;
    public static final boolean mSupportXdrVideo;
    public static final boolean mSurpportVivoSmoothBrightness;
    public static final boolean mThemeLimit;
    public static final boolean mUseIrisVideoModeHardware;
    public static final boolean mVideoSdr2HdrLayerSdr2Hdr;
    public static final boolean mVideoSdr2HdrUseLTM;
    private static final Function<String, Integer> PARSE_INT_FUNC = new ParseInt();
    private static final Function<String, Byte> PARSE_BYTE_FUNC = new ParseByte();
    private static final Function<String, Float> PARSE_FLOAT_FUNC = new ParseFloat();
    public static final boolean mSupportBrightnessPolicy = isFeatureSupport("vivo.software.brightness.policy");

    public static boolean isFeatureSupport(String feature) {
        if (LcmFeatureProvider.isSupport() && LcmFeatureProvider.hasFeature(feature)) {
            return true;
        }
        return FtFeature.isFeatureSupport(feature);
    }

    public static String getFeatureAttribute(String feature, String attr, String defaultValue) {
        if (LcmFeatureProvider.isSupport() && LcmFeatureProvider.hasFeature(feature)) {
            return LcmFeatureProvider.getFeatureAttribute(feature, attr, defaultValue);
        }
        return FtFeature.getFeatureAttribute(feature, attr, defaultValue);
    }

    private static <T> T getFeatureValue(String feature, String attribute, T defaultValue, Function<String, T> parser) {
        try {
            String attributeValue = getFeatureAttribute(feature, attribute, defaultValue.toString());
            T value = parser.apply(attributeValue);
            return value;
        } catch (NumberFormatException e) {
            VivoLcmUtils.printStackTrace(e);
            return defaultValue;
        }
    }

    private static class ParseInt implements Function<String, Integer> {
        private ParseInt() {
        }

        @Override // vendor.vivoservices.x.com.google.common.base.Function
        public Integer apply(String s) {
            try {
                return Integer.valueOf(Integer.parseInt(s));
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
                return -1;
            }
        }
    }

    private static class ParseByte implements Function<String, Byte> {
        private ParseByte() {
        }

        @Override // vendor.vivoservices.x.com.google.common.base.Function
        public Byte apply(String s) {
            try {
                return Byte.valueOf(Byte.parseByte(s));
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
                return (byte) 0;
            }
        }
    }

    private static class ParseFloat implements Function<String, Float> {
        private ParseFloat() {
        }

        @Override // vendor.vivoservices.x.com.google.common.base.Function
        public Float apply(String s) {
            try {
                return Float.valueOf(Float.parseFloat(s));
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
                return Float.valueOf(0.0f);
            }
        }
    }

    static {
        mSupportBrightnessPolicyV2 = mSupportBrightnessPolicy && BRIGHTNESS_POLICY_VERSION_2.equals(getFeatureAttribute("vivo.software.brightness.policy", "version", "1.0"));
        mBlLvlDimmingSleepTime = ((Integer) getFeatureValue("vivo.software.brightness.policy", "dimming_sleep_time", 8, PARSE_INT_FUNC)).intValue();
        mBlLvlDimmingSpanValue = ((Integer) getFeatureValue("vivo.software.brightness.policy", "dimming_span_value", 3600, PARSE_INT_FUNC)).intValue();
        mDemoModeLimitMaxBrightness = ((Integer) getFeatureValue("vivo.software.brightness.policy", "demo_max_nit", -1, PARSE_INT_FUNC)).intValue();
        mFoldLimit = "true".equals(getFeatureAttribute("vivo.software.brightness.policy", "fold_limit", "false"));
        mSupportHdrRemap = mSupportBrightnessPolicy && "true".equals(getFeatureAttribute("vivo.software.brightness.policy", "hdr_remap", "false"));
        mSupportHbmBlLvl = mSupportBrightnessPolicy && "true".equals(getFeatureAttribute("vivo.software.brightness.policy", "hbm_bl_lvl", "false"));
        mNeedHbmBlDiming = mSupportHbmBlLvl && "true".equals(getFeatureAttribute("vivo.software.brightness.policy", "hbm_bl_diming", "false"));
        mHbmPolicyFeature = isFeatureSupport("vivo.software.hbm.policy");
        mHbmPolicyElecSre = mHbmPolicyFeature && "elec_sre".equals(getFeatureAttribute("vivo.software.hbm.policy", "type", "unknown"));
        mHbmPolicyPeak = mHbmPolicyFeature && "true".equals(getFeatureAttribute("vivo.software.hbm.policy", "peak", "false"));
        mHbmPolicyCpuFreqLimit = mHbmPolicyFeature && "true".equals(getFeatureAttribute("vivo.software.hbm.policy", "cpuFreqLimit", "false"));
        mHbmPolicyShellTmp = mHbmPolicyFeature && "1".equals(getFeatureAttribute("vivo.software.hbm.policy", "tmp_policy_type", "0"));
        mHbmPolicyDsdLimit = mHbmPolicyFeature && "true".equals(getFeatureAttribute("vivo.software.hbm.policy", "dsdLimit", "false"));
        mIsLtmAvailable = isFeatureSupport("vivo.hardware.LTM");
        mEnableAutoRefresh = "true".equals(getFeatureAttribute("vivo.hardware.LTM", "enable_dynamic_auto_refresh", "false"));
        mMtkDreLimit = "true".equals(getFeatureAttribute("vivo.hardware.LTM", "mtk_dre_limit", "false"));
        mMtkDreLevel = "true".equals(getFeatureAttribute("vivo.hardware.LTM", "mtk_dre_level", "false"));
        mIsHdrLtm = "true".equals(getFeatureAttribute("vivo.hardware.LTM", "hdr_ltm", "false"));
        mIsDolbyLtm = "true".equals(getFeatureAttribute("vivo.hardware.LTM", "dolby_ltm", "true"));
        mIsXdrPhotoLtm = "true".equals(getFeatureAttribute("vivo.hardware.LTM", "xdr_photo_ltm", "false"));
        mSupportLm = isFeatureSupport("vivo.software.lightmatrix");
        mSupportDc = isFeatureSupport("vivo.hardware.dcdiming");
        mSupportDcIris = "v3.0".equals(getFeatureAttribute("vivo.hardware.dcdiming", "version", "v2.0"));
        mSupportDcMatrix = mSupportDc && "v2.0".equals(getFeatureAttribute("vivo.hardware.dcdiming", "version", "v2.0"));
        mSupportDcLayer = mSupportDc && "v1.0".equals(getFeatureAttribute("vivo.hardware.dcdiming", "version", "v2.0"));
        mDcHdrLimit = "true".equals(getFeatureAttribute("vivo.hardware.dcdiming", "hdr_limit", "false"));
        mAppDcLimit = "true".equals(getFeatureAttribute("vivo.hardware.dcdiming", "app_limit", "false"));
        mThemeLimit = "true".equals(getFeatureAttribute("vivo.hardware.dcdiming", "itheme_limit", "false"));
        mDcFpsLimit = mSupportDcLayer && "true".equals(getFeatureAttribute("vivo.hardware.dcdiming", "fps_limit", "false"));
        mSupportDcNightModeExclusion = isFeatureSupport("vivo.hardware.dcnight");
        mSupportLcdLm = isFeatureSupport("vivo.software.darkmatrix");
        mLcdLmBsDelay = ((Integer) getFeatureValue("vivo.software.darkmatrix", "bright_screen_delay", 0, PARSE_INT_FUNC)).intValue();
        mLmBsDelay = ((Integer) getFeatureValue("vivo.software.lightmatrix", "bright_screen_delay", 0, PARSE_INT_FUNC)).intValue();
        mSupportXdrPhoto = isFeatureSupport("vivo.hardware.display.xdr");
        mSupportXdrVideo = isFeatureSupport("vivo.hardware.display.xdr_video");
        mSupportXdrV3 = "v3.0".equals(getFeatureAttribute("vivo.hardware.display.xdr", "version", "v1.0"));
        mIsUltraHdr = mSupportXdrV3 || "true".equals(getFeatureAttribute("vivo.hardware.display.xdr", "ultraHdr", "false"));
        mSupportXdrPhotoFoldable = mSupportXdrPhoto && "true".equals(getFeatureAttribute("vivo.hardware.display.xdr", "foldable", "false"));
        mSupportRefreshRatePolicy = isFeatureSupport("vivo.software.refreshrate.policy");
        mLtpoGrayLimit = mSupportRefreshRatePolicy && "true".equals(FtFeature.getFeatureAttribute("vivo.software.refreshrate.policy", "ltpo_gray_limit", "false"));
        mLtpoMinFpsEnable = mSupportRefreshRatePolicy && "true".equals(FtFeature.getFeatureAttribute("vivo.software.refreshrate.policy", "ltpo_min_fps", "true"));
        mSupportColorManager = isFeatureSupport("vivo.hardware.color.management");
        mSupportGameEyepro = isFeatureSupport("vivo.software.game.eyepro");
        mGameEyeproV1 = mSupportGameEyepro && "1.0".equals(getFeatureAttribute("vivo.software.game.eyepro", "version", "1.0"));
        mGameEyeproV2 = mSupportGameEyepro && BRIGHTNESS_POLICY_VERSION_2.equals(getFeatureAttribute("vivo.software.game.eyepro", "version", "1.0"));
        mSupportVdsColorManager = isFeatureSupport("vivo.hardware.vds.color.management");
        mSupportDitherTracker = isFeatureSupport("vivo.software.dithertracker");
        mSupportBlackGrayWatcher = isFeatureSupport("vivo.software.black.graywatcher");
        mLogSystemEventId = getFeatureAttribute("vivo.software.black.graywatcher", "logsystem_eventid", "00140|012");
        mIsGrayWatcherAttachModel = "true".equals(getFeatureAttribute("vivo.software.black.graywatcher", "attach_model", "true"));
        mNeedSetDitherLevel = "true".equals(getFeatureAttribute("vivo.software.dithertracker", "set_dither_level", "true"));
        mSupportTargetDitherLevel = "true".equals(getFeatureAttribute("vivo.software.dithertracker", "support_target_level", "false"));
        mConfigTargetDitherLevel = ((Integer) getFeatureValue("vivo.software.dithertracker", "config_target_level", -1, PARSE_INT_FUNC)).intValue();
        mConfigDitherPanel = ((Byte) getFeatureValue("vivo.software.dithertracker", "config_dither_panel", (byte) 0, PARSE_BYTE_FUNC)).byteValue();
        mDisablePrimaryDitherLevel = "true".equals(getFeatureAttribute("vivo.software.dithertracker", "disable_primary_dither_level", "false"));
        mDisableSecondaryDitherLevel = "true".equals(getFeatureAttribute("vivo.software.dithertracker", "disable_secondary_dither_level", "false"));
        mSupportDisplayPolicyPush = isFeatureSupport("vivo.software.display.policy.push");
        mIsDisplayPolicyPushV2 = "v2.0".equals(getFeatureAttribute("vivo.software.display.policy.push", "version", "v1.0"));
        mIsDoubleIntervalTime = "true".equals(getFeatureAttribute("vivo.software.display.policy.push", "double_interval_time", "true"));
        mMaxBroadcastCount = ((Integer) getFeatureValue("vivo.software.display.policy.push", "max_broadcast_count", 2, PARSE_INT_FUNC)).intValue();
        mNextIntervalsBroadcastTime = ((Float) getFeatureValue("vivo.software.display.policy.push", "next_interval_time", Float.valueOf(24.5f), PARSE_FLOAT_FUNC)).floatValue();
        SUPPORT_AUTO_EYE_CCT = Boolean.valueOf(isFeatureSupport("vivo.hardware.autoeyecct"));
        SUPPORT_AUTO_EYE_CCT_V2 = Boolean.valueOf(SUPPORT_AUTO_EYE_CCT.booleanValue() && "v2.0".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "version", "v1.0")));
        CCT_V2_DIMMING_STEP = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_v2_dimming_step", 100, PARSE_INT_FUNC)).intValue();
        CCT_V2_SWITCH_DIMMING_STEP = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_v2_switch_dimming_step", Integer.valueOf(CCT_V2_DIMMING_STEP), PARSE_INT_FUNC)).intValue();
        mNavSupport = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "natification", "false"));
        mEnableCctDefault = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "defaultStatus", "false"));
        DEFAULT_AUTO_EYE_CCT_RATIO = ((Float) getFeatureValue("vivo.hardware.autoeyecct", "default_eye_ratio", Float.valueOf(1.0f), PARSE_FLOAT_FUNC)).floatValue();
        CCT_LC_CHANGE_THRESHOLD = ((Float) getFeatureValue("vivo.hardware.autoeyecct", "cct_lc_change_threshold", Float.valueOf(0.01f), PARSE_FLOAT_FUNC)).floatValue();
        CCT_MAX_VALUE = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_max_value", 11000, PARSE_INT_FUNC)).intValue();
        CCT_UP_DELAY = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_up_delay", 3000, PARSE_INT_FUNC)).intValue();
        CCT_DOWN_DELAY = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_down_delay", 3500, PARSE_INT_FUNC)).intValue();
        CCT_DEBOUNCE_TIME = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_debounce_time", 2000, PARSE_INT_FUNC)).intValue();
        CCT_UP_CCT_STEP = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_up_cct_step", 400, PARSE_INT_FUNC)).intValue();
        CCT_DOWN_CCT_STEP = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_down_cct_step", 400, PARSE_INT_FUNC)).intValue();
        CCT_UP_LUX_STEP = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_up_lux_step", 10, PARSE_INT_FUNC)).intValue();
        CCT_DOWN_LUX_STEP = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_down_lux_step", 10, PARSE_INT_FUNC)).intValue();
        CCT_DEBUG = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "debug_mode", "false"));
        CCT_GAMMA_SWITCH = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "cct_gamma_switch", "false"));
        CCT_USE_HIGHINFRARED = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "cct_use_highinfrared", "false"));
        CCT_UP_CCT_HIGHINFRARED_STEP = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_up_cct_highinfrared_step", 1000, PARSE_INT_FUNC)).intValue();
        CCT_DOWN_CCT_HIGHINFRARED_STEP = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_down_cct_highinfrared_step", 1000, PARSE_INT_FUNC)).intValue();
        CCT_HIGHINFRARED_LUX_LIMIT = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_highinfrared_lux_limit", 5000, PARSE_INT_FUNC)).intValue();
        CCT_HIGHINFRARED_RATIO_LIMIT = ((Float) getFeatureValue("vivo.hardware.autoeyecct", "cct_highinfrared_ratio_limit", Float.valueOf(1.4f), PARSE_FLOAT_FUNC)).floatValue();
        CCT_V2_USE_NOLINEAR = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "cct_v2_use_nolinear", "false"));
        CCT_TRANSTION_TIME = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "transtion_time", 1200, PARSE_INT_FUNC)).intValue();
        CCT_V2_SIMULATE_APPLE = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "cct_v2_simulate_apple", "false"));
        CCT_V2_DARK_TRANSTIONTIME = ((Integer) getFeatureValue("vivo.hardware.autoeyecct", "cct_v2_dark_transtiontime", Integer.valueOf((CCT_V2_DIMMING_STEP * 1000) / 60), PARSE_INT_FUNC)).intValue();
        CCT_V2_READ_MODE = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "cct_v2_read_mode", "false"));
        CCT_V2_LINEAR_VIVOANIMATE = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "cct_v2_linear_vivoanimate", "false"));
        CCT_INTERPOLATOR = Integer.parseInt(getFeatureAttribute("vivo.hardware.autoeyecct", "interpolator", "010c0001"), 16);
        CCT_V2_SENSOR_FUSION = "true".equals(getFeatureAttribute("vivo.hardware.autoeyecct", "cct_v2_sensor_fusion", "true"));
        mSupportNovaMemc = isFeatureSupport("vivo.hardware.game.memc") && "nova".equals(getFeatureAttribute("vivo.hardware.game.memc", "version", "iris"));
        mSupportNovaMemcDiffFrame = isFeatureSupport("vivo.hardware.game.memc") && "true".equals(getFeatureAttribute("vivo.hardware.game.memc", "latency_opt", "false"));
        mSupportNovaMemcAcqFpsV1 = isFeatureSupport("vivo.hardware.game.memc") && "frw_nova".equals(getFeatureAttribute("vivo.hardware.game.memc", "acquire_fps_place", "false"));
        mSupportNovaMemcPassthrough = isFeatureSupport("vivo.hardware.game.memc") && "true".equals(getFeatureAttribute("vivo.hardware.game.memc", "passthrough_opt", "false"));
        mSupportMemcRefreshRate = isFeatureSupport("vivo.hardware.game.memc") && "1".equals(getFeatureAttribute("vivo.hardware.game.memc", "fps_display", "0"));
        mNovaMemcPassthroughParam = getFeatureAttribute("vivo.hardware.game.memc", "passthrough_param", "0:0:0:0");
        mSupportNovaWithSpr = isFeatureSupport("vivo.software.display.spr") && "spr_with_nova".equals(getFeatureAttribute("vivo.software.display.spr", "type", "-1"));
        mUseIrisVideoModeHardware = !"software".equals(getFeatureAttribute("vivo.hardware.video.sdr2hdr", "mode", "hardware"));
        mSupportESS2 = isFeatureSupport("vivo.hardware.display.ess2");
        mSupportGameHdr = isFeatureSupport("vivo.hardware.game.sdr2hdr");
        mSupportHawkeye = isFeatureSupport("vivo.software.hawkeye");
        mMtkHawkeyeV2 = BRIGHTNESS_POLICY_VERSION_2.equals(getFeatureAttribute("vivo.software.hawkeye", "version", "1.0"));
        mSupportNovaV3PlanB = mSupportGameHdr && "nova3.0".equals(getFeatureAttribute("vivo.hardware.game.sdr2hdr", "version", "3.0")) && "B".equals(getFeatureAttribute("vivo.hardware.game.sdr2hdr", "plan", "XXX"));
        mSupportHawkeyeForHighFps = mSupportGameHdr && "true".equals(getFeatureAttribute("vivo.hardware.game.sdr2hdr", "high_fps_limit", "false"));
        mGameAppGamut = "true".equals(FtFeature.getFeatureAttribute("vivo.hardware.game.sdr2hdr", "support_app_gamut", "false"));
        mSupportVideoHdrSw = isFeatureSupport("vivo.software.video.sdr2hdr");
        mVideoSdr2HdrUseLTM = mSupportVideoHdrSw && "true".equals(getFeatureAttribute("vivo.software.video.sdr2hdr", "use_LTM", "true"));
        mVideoSdr2HdrLayerSdr2Hdr = mSupportVideoHdrSw && "true".equals(getFeatureAttribute("vivo.software.video.sdr2hdr", "layer_sdr2hdr", "false"));
        mSupportSmoothBrightness = isFeatureSupport("vivo.hardware.display.smoothbrightness");
        mSupportMTKSdr2Hdr = isFeatureSupport("vivo.software.mtk.sdr2hdr");
        mSupportIrisVideoMemc = isFeatureSupport("vivo.hardware.video.memc") && "iris".equals(getFeatureAttribute("vivo.hardware.video.memc", "version", "iris"));
        mSupportIrisVideoSdr2Hdr = isFeatureSupport("vivo.hardware.video.sdr2hdr") && "iris".equals(getFeatureAttribute("vivo.hardware.video.sdr2hdr", "version", "iris"));
        mSupportIrisGameMemc = isFeatureSupport("vivo.hardware.game.memc") && "iris".equals(getFeatureAttribute("vivo.hardware.game.memc", "version", "iris"));
        mSupportIrisGameSdr2Hdr = isFeatureSupport("vivo.hardware.game.sdr2hdr") && getFeatureAttribute("vivo.hardware.game.sdr2hdr", "version", "iris").contains("iris");
        mSupportIrisGameSdr2HdrWidth = getFeatureAttribute("vivo.hardware.game.sdr2hdr", "supported_width", "1080");
        mSupportNovaVideoMemc = isFeatureSupport("vivo.hardware.video.memc") && "nova".equals(getFeatureAttribute("vivo.hardware.video.memc", "version", "iris"));
        mSupportNovaVideoSdr2Hdr = isFeatureSupport("vivo.hardware.video.sdr2hdr") && "nova".equals(getFeatureAttribute("vivo.hardware.video.sdr2hdr", "version", "iris"));
        mSupportNovaGameMemc = isFeatureSupport("vivo.hardware.game.memc") && "nova".equals(getFeatureAttribute("vivo.hardware.game.memc", "version", "iris"));
        mSupportNovaGameSdr2Hdr = isFeatureSupport("vivo.hardware.game.sdr2hdr") && "nova".equals(getFeatureAttribute("vivo.hardware.game.sdr2hdr", "version", "iris"));
        mSurpportVivoSmoothBrightness = isFeatureSupport("vivo.hardware.display.vivo_smoothbrightness");
        mCompatibleSmooth = isFeatureSupport("vivo.hardware.display.vivo_compatible_smooth");
        mSupportVSmoothBrightness = mSurpportVivoSmoothBrightness || mCompatibleSmooth;
        mSupport100NitsLut = "true".equals(getFeatureAttribute("vivo.hardware.display.calibration", "support_100nit_lut", "false"));
        mLutBLmax = ((Integer) getFeatureValue("vivo.hardware.display.calibration", "brightness_level_max", 20, PARSE_INT_FUNC)).intValue();
        mLutBLmin = ((Integer) getFeatureValue("vivo.hardware.display.calibration", "brightness_level_min", 4, PARSE_INT_FUNC)).intValue();
        mLutLuminance = ((Integer) getFeatureValue("vivo.hardware.display.calibration", "luminance", -1, PARSE_INT_FUNC)).intValue();
        mSupportHighBrightnessLut = "true".equals(getFeatureAttribute("vivo.hardware.display.calibration", "support_highbrightness_lut", "false"));
        mLutLuminanceNormalMax = ((Integer) getFeatureValue("vivo.hardware.display.calibration", "luminance_normal_max", -1, PARSE_INT_FUNC)).intValue();
        mLutLuminanceMax = ((Integer) getFeatureValue("vivo.hardware.display.calibration", "luminance_max", -1, PARSE_INT_FUNC)).intValue();
        mSupportAppPartialUpdate = isFeatureSupport("vivo.hardware.display.partial_update");
        mSupportAppPartialUpdateV2 = mSupportAppPartialUpdate && "v2.0".equals(getFeatureAttribute("vivo.hardware.display.partial_update", "version", "v1.0"));
        mSuppoerVivoColorCorrection = isFeatureSupport("vivo.hardware.color.correction");
        mSupportVicoModeColorTemp = isFeatureSupport("vivo.vicomode.color.temperature");
        mSupportSBDV1 = mSupportVicoModeColorTemp && "v1.0".equals(getFeatureAttribute("vivo.vicomode.color.temperature", "version", "v1.0"));
        mSupportSBDV2 = mSupportVicoModeColorTemp && "v2.0".equals(getFeatureAttribute("vivo.vicomode.color.temperature", "version", "v1.0"));
        mSupportSBDV3 = mSupportVicoModeColorTemp && "v3.0".equals(getFeatureAttribute("vivo.vicomode.color.temperature", "version", "v1.0"));
        SBD_TRANSTION_TIME = ((Integer) getFeatureValue("vivo.vicomode.color.temperature", "transtion_time", 1000, PARSE_INT_FUNC)).intValue();
        SBD_SUPPORT_VIVOANIMATE = "true".equals(getFeatureAttribute("vivo.vicomode.color.temperature", "support_vivo_animate", "false"));
        SBD_BRIGHT_COMPENSATE = "true".equals(getFeatureAttribute("vivo.vicomode.color.temperature", "sbd_bright_compensate", "false"));
        IS_DEFAULT_SBD = "true".equals(getFeatureAttribute("vivo.vicomode.color.temperature", "is_default_sbd", "false"));
        mSupportVicoSleepColorTemp = isFeatureSupport("vivo.vicosleep.color.temperature");
        mDispGrayscaleCompensation = isFeatureSupport("vivo.hardware.lowgrayscale.compensation");
        mIsOnlyProfessionalDemoReset = "true".equals(FtFeature.getFeatureAttribute("vivo.hardware.color.mode", "is_onlyprofessional_demoreset", "false"));
        mIsLinearMatrix = "true".equals(getFeatureAttribute("vivo.hardware.color.mode", "linear_matrix", "false"));
        mDemoColorMode = Integer.parseInt(getFeatureAttribute("vivo.hardware.color.mode", "demo_colormode", "0"));
        mColorTemperatureType = ((Integer) getFeatureValue("vivo.hardware.color.mode", "color_temperature_type", 1, PARSE_INT_FUNC)).intValue();
        mCircleColorTemperature = "true".equals(getFeatureAttribute("vivo.hardware.color.mode", "color_temperature_use_matrix", "false")) ? 1 : 2;
        mSupportBrUnifiedMapping = isFeatureSupport("vivo.software.brightness.unified_mapping");
        mSupportLtpoMinFps = isFeatureSupport("vivo.software.refreshrate.policy");
        mSupportTemperatureGary = isFeatureSupport("vivo.hardware.temperature.gray");
        mSupportTemperatureGaryV2 = mSupportTemperatureGary && "v2.0".equals(getFeatureAttribute("vivo.hardware.temperature.gray", "version", "v1.0"));
        mSupportAppHdr = "true".equals(FtFeature.getFeatureAttribute("vivo.hardware.display.xdr_video", "app_hdr", "false"));
        mSupportDcPulseSetting = isFeatureSupport("vivo.hardware.dc_18_pulse");
        mDcPulseLimitMaxBrightness = "true".equals(getFeatureAttribute("vivo.hardware.dc_18_pulse", "limit_max_nit", "false"));
        mDcPulseSwitchPoint = Integer.parseInt(getFeatureAttribute("vivo.hardware.dc_18_pulse", "switch_point", "-1"));
        mDcPulseSwitchSkipPanel = getFeatureAttribute("vivo.hardware.dc_18_pulse", "switch_skip_panel", "unknown");
        mDcPulseDisplayId = Integer.parseInt(getFeatureAttribute("vivo.hardware.dc_18_pulse", "gamma_display_id", "-1"));
        mDcPulseDisabledByPeak = "true".equals(getFeatureAttribute("vivo.hardware.dc_18_pulse", "disabled_by_peak", "false"));
        mDcPulseDefaultState = Integer.parseInt(getFeatureAttribute("vivo.hardware.dc_18_pulse", "default_switch_state", "0"));
        mInteractiveWithPowerSave = "true".equals(getFeatureAttribute("vivo.hardware.dc_18_pulse", "interaction_with_power_save", "true"));
        mInteractiveSpecialId = Integer.parseInt(getFeatureAttribute("vivo.hardware.dc_18_pulse", "interaction_special_id", "-1"));
        mSupportSetAodRemindStyle = isFeatureSupport("vivo.software.display.set_aod_id");
        mSupportDcDimmingPwm = isFeatureSupport("vivo.hardware.dc_dimming_pwm");
        mFixRefreshRateByPwm = ((Integer) getFeatureValue("vivo.hardware.dc_dimming_pwm", "fix_refresh_rate", -1, PARSE_INT_FUNC)).intValue();
        mSupportDcPulseSettingV2 = mSupportDcPulseSetting && BRIGHTNESS_POLICY_VERSION_2.equals(getFeatureAttribute("vivo.hardware.dc_18_pulse", "version", "1.0"));
        mSupportAppHdrBlur = "true".equals(getFeatureAttribute("vivo.software.brightness.policy", "app_hdr_blur", "false"));
        mSupportApScaling = "true".equals(FtFeature.getFeatureAttribute("vivo.software.default.resolution", "ap_scaling_support", "false"));
        mDefaultResolution = getFeatureAttribute("vivo.software.default.resolution", "default_res", "null");
        mSupportPanelNodeController = isFeatureSupport("vivo.software.write_panel_node");
        mSupportPersonalizedBrightness = isFeatureSupport("vivo.personalized.brightness");
    }
}
