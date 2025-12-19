package com.novatek.visdisplay;

import android.content.Context;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.util.DisplayMetrics;
import android.util.Log;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.face.internal.data.CommandConstants;
import java.lang.ref.WeakReference;
import java.util.HashMap;

/* loaded from: classes.dex */
public class VisdisplaySetting {
    public static final int EN_AISR_HIGH = 61171;
    public static final int EN_AISR_LOW = 61169;
    public static final int EN_AISR_MEDIUM = 61170;
    public static final int EN_AISR_OFF = 61168;
    public static final int EN_CCE_HIGH = 61043;
    public static final int EN_CCE_LOW = 61041;
    public static final int EN_CCE_MEDIUM = 61042;
    public static final int EN_CCE_OFF = 61040;
    public static final int EN_COLOR_MODE_1 = 60849;
    public static final int EN_COLOR_MODE_2 = 60850;
    public static final int EN_COLOR_MODE_3 = 60851;
    public static final int EN_COLOR_MODE_OFF = 60848;
    public static final int EN_CSI_TX_MODE_OFF = 60752;
    public static final int EN_CSI_TX_MODE_ON = 60753;
    public static final int EN_DEBUG_LEVEL_ASIC = 8;
    public static final int EN_DEBUG_LEVEL_DEBUG = 512;
    public static final int EN_DEBUG_LEVEL_DRV = 4;
    public static final int EN_DEBUG_LEVEL_HAL = 2;
    public static final int EN_DEBUG_LEVEL_JAR = 1;
    public static final int EN_DEBUG_LEVEL_TRACE = 256;
    public static final int EN_DEBUG_LINE_MODE_OFF = 60912;
    public static final int EN_DEBUG_LINE_MODE_ON = 60913;
    public static final int EN_DEFINE_IC_IDX_335 = 2;
    public static final int EN_DEFINE_IC_IDX_V1 = 0;
    public static final int EN_DEFINE_IC_IDX_V2 = 1;
    public static final int EN_DEFINE_IC_IDX_V3 = 3;
    public static final int EN_DISPLAY_MODE_GAME = 60896;
    public static final int EN_DISPLAY_MODE_ISP = 60898;
    public static final int EN_DISPLAY_MODE_VIDEO = 60897;
    public static final int EN_DSI_CLOCK_MODE_0 = 60832;
    public static final int EN_DSI_CLOCK_MODE_1 = 60833;
    public static final int EN_DSI_CLOCK_MODE_844 = 60832;
    public static final int EN_DSI_CLOCK_MODE_864 = 60833;
    public static final int EN_FACTORY_TEST_MODE_ABNORMAL = 57352;
    public static final int EN_FACTORY_TEST_MODE_BYPASS = 57351;
    public static final int EN_FACTORY_TEST_MODE_CSI = 57346;
    public static final int EN_FACTORY_TEST_MODE_CSI_PASSTHROUGH = 57354;
    public static final int EN_FACTORY_TEST_MODE_DSI = 57345;
    public static final int EN_FACTORY_TEST_MODE_DSI_CSI_EPG = 57355;
    public static final int EN_FACTORY_TEST_MODE_DUAL_MIPI = 57350;
    public static final int EN_FACTORY_TEST_MODE_FINISH = 57348;
    public static final int EN_FACTORY_TEST_MODE_IC_INTERNAL = 57347;
    public static final int EN_FACTORY_TEST_MODE_SINGLE_MIPI = 57349;
    public static final int EN_FACTORY_TEST_MODE_SPI = 57344;
    public static final int EN_FACTORY_TEST_MODE_TE_SOURCE = 57353;
    public static final int EN_FACTORY_TEST_MODE_TX0_TEST = 57356;
    public static final int EN_FREEZE_TX0_CAMERA_CASE_MODE_OFF = 60864;
    public static final int EN_FREEZE_TX0_CAMERA_CASE_MODE_ON = 60865;
    public static final int EN_HW_POWER_OFF = 60768;
    public static final int EN_HW_POWER_ON = 60769;
    public static final int EN_LUT3D_MODE_1 = 60801;
    public static final int EN_LUT3D_MODE_2 = 60802;
    public static final int EN_LUT3D_MODE_3 = 60803;
    public static final int EN_LUT3D_MODE_OFF = 60800;
    public static final int EN_MEMC_30_TO_60_FIX_120_OUT_OFF = 61136;
    public static final int EN_MEMC_30_TO_60_FIX_120_OUT_ON = 61137;
    public static final int EN_MEMC_DEMO = 61156;
    public static final int EN_MEMC_HIGH = 61155;
    public static final int EN_MEMC_INTERPOLATION_1 = 61057;
    public static final int EN_MEMC_INTERPOLATION_2 = 61058;
    public static final int EN_MEMC_INTERPOLATION_3 = 61059;
    public static final int EN_MEMC_INTERPOLATION_4 = 61060;
    public static final int EN_MEMC_INTERPOLATION_5 = 61061;
    public static final int EN_MEMC_INTERPOLATION_6 = 61062;
    public static final int EN_MEMC_INTERPOLATION_DEFAULT = 61056;
    public static final int EN_MEMC_LOW = 61153;
    public static final int EN_MEMC_LOW_LATENCY_OFF = 61104;
    public static final int EN_MEMC_LOW_LATENCY_ON = 61105;
    public static final int EN_MEMC_MEDIUM = 61154;
    public static final int EN_MEMC_OFF = 61152;
    public static final int EN_MEMC_POWER_SAVING_THRESHOLD_MODE_HIGH = 61156;
    public static final int EN_MEMC_POWER_SAVING_THRESHOLD_MODE_LOW = 61153;
    public static final int EN_MEMC_POWER_SAVING_THRESHOLD_MODE_MEDIUM = 61154;
    public static final int EN_MEMC_POWER_SAVING_THRESHOLD_MODE_OFF = 61152;
    public static final int EN_MEMC_POWER_SAVING_THRESHOLD_MODE_STANDARD = 61155;
    public static final int EN_MEMC_SETTING_GAME_TYPE_0 = 61168;
    public static final int EN_MEMC_SETTING_GAME_TYPE_1 = 61169;
    public static final int EN_MEMC_SETTING_GAME_TYPE_2 = 61170;
    public static final int EN_MEMC_SETTING_GAME_TYPE_3 = 61171;
    public static final int EN_MEMC_SETTING_GAME_TYPE_4 = 61172;
    public static final int EN_MEMC_SETTING_GAME_TYPE_5 = 61173;
    public static final int EN_MEMC_SETTING_GAME_TYPE_6 = 61174;
    public static final int EN_MEMC_SETTING_GAME_TYPE_7 = 61175;
    public static final int EN_MEMC_TYPE_INTERPOLATION = 60737;
    public static final int EN_MEMC_TYPE_MEMC = 60736;
    public static final int EN_NOVA_MEMC_OFF = 61088;
    public static final int EN_NOVA_MEMC_ON = 61089;
    public static final int EN_NR_AUTO = 61140;
    public static final int EN_NR_AUTO_ISO = 61141;
    public static final int EN_NR_HIGH = 61139;
    public static final int EN_NR_LOW = 61137;
    public static final int EN_NR_MEDIUM = 61138;
    public static final int EN_NR_OFF = 61136;
    public static final int EN_OSD_BIT_MODE_OFF = 60880;
    public static final int EN_OSD_BIT_MODE_ON = 60881;
    public static final int EN_PCC_MODE_OFF = 60816;
    public static final int EN_PCC_MODE_P3 = 60818;
    public static final int EN_PCC_MODE_SRGB = 60817;
    public static final int EN_POWER_STATUS_ALL_POWER = 61122;
    public static final int EN_POWER_STATUS_BOOTCODE_POWER = 61126;
    public static final int EN_POWER_STATUS_MAX = 61135;
    public static final int EN_POWER_STATUS_NO_POWER = 61120;
    public static final int EN_POWER_STATUS_PRE_LOAD_BOOTCODE_POWER = 61127;
    public static final int EN_POWER_STATUS_SEMI_POWER = 61121;
    public static final int EN_POWER_STATUS_STANDBY_POWER = 61125;
    public static final int EN_POWER_STATUS_TO_NO_POWER = 61124;
    public static final int EN_POWER_STATUS_TO_SEMI_POWER = 61123;
    public static final int EN_REPEAT_UI_OFF = 61008;
    public static final int EN_REPEAT_UI_ON = 61009;
    public static final int EN_Rx0_Format_ARGB888 = 60946;
    public static final int EN_Rx0_Format_RGB101010 = 60945;
    public static final int EN_Rx0_Format_RGB888 = 60944;
    public static final int EN_Rx0_Framerate_120HZ = 60995;
    public static final int EN_Rx0_Framerate_144HZ = 60996;
    public static final int EN_Rx0_Framerate_30HZ = 60992;
    public static final int EN_Rx0_Framerate_60HZ = 60993;
    public static final int EN_Rx0_Framerate_90HZ = 60994;
    public static final int EN_Rx0_Resolution_1080_1_1 = 61121;
    public static final int EN_Rx0_Resolution_1080_2520 = 61127;
    public static final int EN_Rx0_Resolution_1080_4_3 = 61122;
    public static final int EN_Rx0_Resolution_1172_2748 = 61129;
    public static final int EN_Rx0_Resolution_1260_2800 = 61125;
    public static final int EN_Rx0_Resolution_2160_1916 = 61126;
    public static final int EN_Rx0_Resolution_2480_2200 = 61128;
    public static final int EN_Rx0_Resolution_2K4K = 61109;
    public static final int EN_Rx0_Resolution_360p = 61113;
    public static final int EN_Rx0_Resolution_4K = 61118;
    public static final int EN_Rx0_Resolution_540p = 61114;
    public static final int EN_Rx0_Resolution_720p = 61115;
    public static final int EN_Rx0_Resolution_720p_PLUS = 61116;
    public static final int EN_Rx0_Resolution_FHD = 61117;
    public static final int EN_Rx0_Resolution_FHD_PLUS = 61104;
    public static final int EN_Rx0_Resolution_FHD_PLUS_21_9 = 61105;
    public static final int EN_Rx0_Resolution_FHD_PLUS_2310 = 61123;
    public static final int EN_Rx0_Resolution_FHD_PLUS_2400 = 61120;
    public static final int EN_Rx0_Resolution_WHD_1440_2880 = 61110;
    public static final int EN_Rx0_Resolution_WHD_1440_3120 = 61111;
    public static final int EN_Rx0_Resolution_WHD_1440_3168 = 61112;
    public static final int EN_Rx0_Resolution_WQHD = 61106;
    public static final int EN_Rx0_Resolution_WQHD_1440_3080 = 61124;
    public static final int EN_Rx0_Resolution_WQHD_21_9 = 61107;
    public static final int EN_Rx0_Resolution_WQHD_PLUS = 61107;
    public static final int EN_Rx0_Resolution_WQHD_PLUS_21_9 = 61108;
    public static final int EN_Rx0_Resolution_WQHD_PLUS_PLUS = 61119;
    public static final int EN_Rx1_Format_ARGB888 = 60962;
    public static final int EN_Rx1_Format_RGB101010 = 60961;
    public static final int EN_Rx1_Format_RGB888 = 60960;
    public static final int EN_Rx1_Framerate_120HZ = 60979;
    public static final int EN_Rx1_Framerate_144HZ = 60980;
    public static final int EN_Rx1_Framerate_30HZ = 60976;
    public static final int EN_Rx1_Framerate_60HZ = 60977;
    public static final int EN_Rx1_Framerate_90HZ = 60978;
    public static final int EN_Rx1_Resolution_1080_1_1 = 61137;
    public static final int EN_Rx1_Resolution_1080_2520 = 61143;
    public static final int EN_Rx1_Resolution_1080_4_3 = 61138;
    public static final int EN_Rx1_Resolution_1172_2748 = 61145;
    public static final int EN_Rx1_Resolution_1260_2800 = 61141;
    public static final int EN_Rx1_Resolution_2160_1916 = 61142;
    public static final int EN_Rx1_Resolution_2480_2200 = 61144;
    public static final int EN_Rx1_Resolution_2K4K = 61133;
    public static final int EN_Rx1_Resolution_360p = 61129;
    public static final int EN_Rx1_Resolution_4K = 61126;
    public static final int EN_Rx1_Resolution_540p = 61130;
    public static final int EN_Rx1_Resolution_720p = 61124;
    public static final int EN_Rx1_Resolution_720p_PLUS = 61132;
    public static final int EN_Rx1_Resolution_FHD = 61125;
    public static final int EN_Rx1_Resolution_FHD_PLUS = 61120;
    public static final int EN_Rx1_Resolution_FHD_PLUS_21_9 = 61121;
    public static final int EN_Rx1_Resolution_FHD_PLUS_2310 = 61139;
    public static final int EN_Rx1_Resolution_FHD_PLUS_2400 = 61136;
    public static final int EN_Rx1_Resolution_WHD_1440_2880 = 61134;
    public static final int EN_Rx1_Resolution_WHD_1440_3120 = 61127;
    public static final int EN_Rx1_Resolution_WHD_1440_3168 = 61128;
    public static final int EN_Rx1_Resolution_WQHD = 61122;
    public static final int EN_Rx1_Resolution_WQHD_1440_3080 = 61140;
    public static final int EN_Rx1_Resolution_WQHD_21_9 = 61123;
    public static final int EN_Rx1_Resolution_WQHD_PLUS = 61123;
    public static final int EN_Rx1_Resolution_WQHD_PLUS_21_9 = 61131;
    public static final int EN_Rx1_Resolution_WQHD_PLUS_PLUS = 61135;
    public static final int EN_SCALE_2X_OFF = 61024;
    public static final int EN_SCALE_2X_ON = 61025;
    public static final int EN_SDR2HDR_MODE_1 = 61073;
    public static final int EN_SDR2HDR_MODE_2 = 61074;
    public static final int EN_SDR2HDR_MODE_3 = 61075;
    public static final int EN_SDR2HDR_OFF = 61072;
    public static final int EN_SDR2HDR_ON = 61073;
    public static final int EN_SR_HIGH = 60787;
    public static final int EN_SR_LOW = 60785;
    public static final int EN_SR_MEDIUM = 60786;
    public static final int EN_SR_OFF = 60784;
    public static final int EN_TX1_COLOR_SPACE_MODE_0_709_LIMIT = 60880;
    public static final int EN_TX1_COLOR_SPACE_MODE_1_709_FULL = 60881;
    public static final int EN_TX1_COLOR_SPACE_MODE_2_601_LIMIT = 60882;
    public static final int EN_TX1_COLOR_SPACE_MODE_3_601_FULL = 60883;
    public static final int EN_Tx0_Format_RGB101010 = 60689;
    public static final int EN_Tx0_Format_RGB888 = 60688;
    public static final int EN_Tx0_Framerate_120HZ = 60995;
    public static final int EN_Tx0_Framerate_144HZ = 60996;
    public static final int EN_Tx0_Framerate_24HZ = 60997;
    public static final int EN_Tx0_Framerate_30HZ = 60992;
    public static final int EN_Tx0_Framerate_60HZ = 60993;
    public static final int EN_Tx0_Framerate_90HZ = 60994;
    public static final int EN_Tx0_Resolution_1080_1_1 = 60681;
    public static final int EN_Tx0_Resolution_1080_2520 = 60687;
    public static final int EN_Tx0_Resolution_1080_4_3 = 60682;
    public static final int EN_Tx0_Resolution_1172_2748 = 60689;
    public static final int EN_Tx0_Resolution_1260_2800 = 60685;
    public static final int EN_Tx0_Resolution_2160_1916 = 60686;
    public static final int EN_Tx0_Resolution_2480_2200 = 60688;
    public static final int EN_Tx0_Resolution_4K = 60678;
    public static final int EN_Tx0_Resolution_720p = 60676;
    public static final int EN_Tx0_Resolution_FHD = 60677;
    public static final int EN_Tx0_Resolution_FHD_PLUS = 60672;
    public static final int EN_Tx0_Resolution_FHD_PLUS_21_9 = 60673;
    public static final int EN_Tx0_Resolution_FHD_PLUS_2310 = 60683;
    public static final int EN_Tx0_Resolution_FHD_PLUS_2400 = 60680;
    public static final int EN_Tx0_Resolution_WQHD = 60674;
    public static final int EN_Tx0_Resolution_WQHD_1440_3080 = 60684;
    public static final int EN_Tx0_Resolution_WQHD_1440_3168 = 60690;
    public static final int EN_Tx0_Resolution_WQHD_PLUS_21_9 = 60675;
    public static final int EN_Tx0_Resolution_WQHD_PLUS_PLUS = 60679;
    public static final int EN_Tx1_Format_BAYER_10BIT = 60729;
    public static final int EN_Tx1_Format_BAYER_8BIT = 60728;
    public static final int EN_Tx1_Format_NV12_10BIT = 60721;
    public static final int EN_Tx1_Format_NV12_8BIT = 60720;
    public static final int EN_Tx1_Format_NV21_10BIT = 60723;
    public static final int EN_Tx1_Format_NV21_8BIT = 60722;
    public static final int EN_Tx1_Format_YUV420_10BIT = 60725;
    public static final int EN_Tx1_Format_YUV420_8BIT = 60724;
    public static final int EN_Tx1_Format_YUV420_CSPS_10BIT = 60727;
    public static final int EN_Tx1_Format_YUV420_CSPS_8BIT = 60726;
    public static final int EN_Tx1_Format_YUV422_10BIT = 60731;
    public static final int EN_Tx1_Format_YUV422_8BIT = 60730;
    public static final int EN_Tx1_Framerate_120HZ = 60979;
    public static final int EN_Tx1_Framerate_144HZ = 60980;
    public static final int EN_Tx1_Framerate_24HZ = 60981;
    public static final int EN_Tx1_Framerate_30HZ = 60976;
    public static final int EN_Tx1_Framerate_60HZ = 60977;
    public static final int EN_Tx1_Framerate_90HZ = 60978;
    public static final int EN_Tx1_Resolution_1080_1_1 = 60713;
    public static final int EN_Tx1_Resolution_1080_4_3 = 60714;
    public static final int EN_Tx1_Resolution_4K = 60710;
    public static final int EN_Tx1_Resolution_720p = 60708;
    public static final int EN_Tx1_Resolution_FHD = 60709;
    public static final int EN_Tx1_Resolution_FHD_PLUS = 60704;
    public static final int EN_Tx1_Resolution_FHD_PLUS_21_9 = 60705;
    public static final int EN_Tx1_Resolution_FHD_PLUS_2310 = 60715;
    public static final int EN_Tx1_Resolution_FHD_PLUS_2400 = 60712;
    public static final int EN_Tx1_Resolution_WQHD = 60706;
    public static final int EN_Tx1_Resolution_WQHD_1440_3080 = 60716;
    public static final int EN_Tx1_Resolution_WQHD_PLUS_21_9 = 60707;
    public static final int EN_Tx1_Resolution_WQHD_PLUS_PLUS = 60711;
    public static final int EN_USECASE_ID_2_PASS_MODE = 61102;
    public static final int EN_USECASE_ID_ANALOG = 61088;
    public static final int EN_USECASE_ID_DISPLAY_1 = 61089;
    public static final int EN_USECASE_ID_DISPLAY_2 = 61092;
    public static final int EN_USECASE_ID_DISPLAY_3 = 61093;
    public static final int EN_USECASE_ID_DISPLAY_3_B = 61099;
    public static final int EN_USECASE_ID_DISPLAY_3_B_PURE_UI = 61100;
    public static final int EN_USECASE_ID_ISP_PURE_UI = 61101;
    public static final int EN_USECASE_ID_ISP_RECORDING_1 = 61090;
    public static final int EN_USECASE_ID_ISP_RECORDING_1_B = 61098;
    public static final int EN_USECASE_ID_ISP_RECORDING_2 = 61091;
    public static final int EN_USECASE_ID_ISP_RECORDING_3 = 61094;
    public static final int EN_USECASE_ID_ISP_RECORDING_4 = 61095;
    public static final int EN_USECASE_ID_SCREEN_RECORDING = 61096;
    public static final int EN_USECASE_ID_STANDBY_MODE = 61103;
    public static final int EN_USECASE_ID_TRANSCODING = 61097;
    public static final int EN_USECASE_ID_UNKNOWN = 61166;
    public static final int EN_WHITE_BALANCE_BLOCK_MIXER = 60992;
    public static final int EN_WHITE_BALANCE_BLOCK_UI = 60993;
    public static final int ERROR_CODE_FAIL_SETTING = -1;
    public static final int ERROR_CODE_SUCCESS = 0;
    public static final int EVENT_ID_ABNORMAL_ERROR = 60428;
    public static final int EVENT_ID_BARRAGE_DETECTION = 60419;
    public static final int EVENT_ID_CPU_ABNORMAL_0P8POWER = 60423;
    public static final int EVENT_ID_CPU_ABNORMAL_1P8POWER = 60424;
    public static final int EVENT_ID_CPU_ABNORMAL_TEMPERATURE = 60422;
    public static final int EVENT_ID_CPU_HANG = 60421;
    public static final int EVENT_ID_CPU_HANG_2PASS = 60433;
    public static final int EVENT_ID_FRAMERATE_DETECTION = 60420;
    public static final int EVENT_ID_HW_RESET_COMPLETE = 60418;
    public static final int EVENT_ID_ISP_INITIAL = 60429;
    public static final int EVENT_ID_ISP_NOT_READY = 60430;
    public static final int EVENT_ID_ISP_READY_TO_SEND = 60432;
    public static final int EVENT_ID_ISP_READY_TO_SWITCH = 60431;
    public static final int EVENT_ID_PT_SET_MODE_FAILED = 60466;
    public static final int EVENT_ID_PT_SET_MODE_FINISH = 60465;
    public static final int EVENT_ID_PT_SET_MODE_NEED_REPAINT = 60464;
    public static final int EVENT_ID_UI_DETECTION = 60417;
    public static final int EVENT_ID_USECASE_DETECTION_FINISH = 60426;
    public static final int EVENT_ID_USECASE_DETECTION_START = 60425;
    public static final int EVENT_ID_VIDEO_LOCATION = 60427;
    public static final int INVOKE_ID_BIST_EVENT_ASIC = 52226;
    public static final int INVOKE_ID_BIST_EVENT_HAL = 52225;
    public static final int INVOKE_ID_ENABLE_ABNORMAL = 27;
    public static final int INVOKE_ID_ENABLE_DEBUG = 1;
    public static final int INVOKE_ID_ENABLE_LIGHT_PLUS = 47;
    public static final int INVOKE_ID_ENABLE_WATCHDOG = 22;
    public static final int INVOKE_ID_GET_ASICINFO = 8;
    public static final int INVOKE_ID_GET_ASIC_CAMERA_CASE_MIXER_READY = 31;
    public static final int INVOKE_ID_GET_MEMC_FPS = 45;
    public static final int INVOKE_ID_GET_MEMC_MODE = 38;
    public static final int INVOKE_ID_GET_POWER_STATUS = 37;
    public static final int INVOKE_ID_GET_PT_STATUS = 48;
    public static final int INVOKE_ID_GET_SCENE_MODE_BY_CMD = 39;
    public static final int INVOKE_ID_GET_SDR2HDR_MODE = 40;
    public static final int INVOKE_ID_GET_TE = 43;
    public static final int INVOKE_ID_GET_USECASE_ID = 30;
    public static final int INVOKE_ID_HW_POWER = 23;
    public static final int INVOKE_ID_HW_RESET = 19;
    public static final int INVOKE_ID_PT_SET_MODE = 44;
    public static final int INVOKE_ID_SAVE_BEAUTYFILM_LUT = 42;
    public static final int INVOKE_ID_SEND_LUT3D9X9X9 = 46;
    public static final int INVOKE_ID_SET_AISR = 5;
    public static final int INVOKE_ID_SET_CCE = 12;
    public static final int INVOKE_ID_SET_COLOR = 10;
    public static final int INVOKE_ID_SET_COLOR_HUE = 32;
    public static final int INVOKE_ID_SET_COLOR_LITE = 11;
    public static final int INVOKE_ID_SET_DSI_CLOCK = 29;
    public static final int INVOKE_ID_SET_FACTORY_TEST_MODE = 21;
    public static final int INVOKE_ID_SET_FRAMEWORK = 7;
    public static final int INVOKE_ID_SET_LIGHT_PLUS = 41;
    public static final int INVOKE_ID_SET_LUT3D = 25;
    public static final int INVOKE_ID_SET_MEMC = 4;
    public static final int INVOKE_ID_SET_MEMC_INTERPOLATION = 9;
    public static final int INVOKE_ID_SET_MEMC_METADATA_APK_ID = 16;
    public static final int INVOKE_ID_SET_MEMC_METADATA_GROUP_FLAG = 18;
    public static final int INVOKE_ID_SET_MEMC_METADATA_UI_ON_TOP = 17;
    public static final int INVOKE_ID_SET_MEMC_METADATA_VIDEO_FRAMERATE = 20;
    public static final int INVOKE_ID_SET_MEMC_METADATA_VIDEO_LOCATION = 15;
    public static final int INVOKE_ID_SET_MTK_SPR_STATUS = 35;
    public static final int INVOKE_ID_SET_NR = 3;
    public static final int INVOKE_ID_SET_NR_ISO = 13;
    public static final int INVOKE_ID_SET_PARAMTERS = 36;
    public static final int INVOKE_ID_SET_PCC = 28;
    public static final int INVOKE_ID_SET_SDR2HDR = 6;
    public static final int INVOKE_ID_SET_SR = 24;
    public static final int INVOKE_ID_SET_SR_GAIN_DISPLAY = 33;
    public static final int INVOKE_ID_SET_UI_ALPHA_THRESHOLD = 26;
    public static final int INVOKE_ID_SET_USE_CASE = 2;
    public static final int INVOKE_ID_SET_WHITE_BALANCE = 14;
    public static final int INVOKE_ID_TEST_SET_IC_LOG = 56577;
    private static final String IVISDISPLAY_SERVICE = "com.novatek.IVisdisplay";
    private static final String TAG = "VisdisplaySetting";
    private HalClient clientImp;
    public int mCallbackId;
    private Context mContext;
    private DisplayMetrics mDisplayMetrics;
    public OnEventListener mListerner;
    private long mNativeContext;
    private long mNativeObject;
    private WeakReference<VisdisplaySetting> mRef;
    IBinder mSurfaceFlinger;
    public UsecaseInfo mUsecaseInfo;
    private static String mStrCaller = "vivo";
    private static int mSetUsecaseFailCount = 0;

    public interface OnEventListener {
        void onEvent(VisdisplaySetting visdisplaySetting, int i, int i2, int i3, String str);
    }

    public static final native void native_init();

    public native void enableListener(boolean z, Object obj);

    public final native int native_invoke(Parcel parcel, Parcel parcel2);

    public native void native_release();

    static {
        try {
            System.loadLibrary("visdisplay_jni");
            native_init();
        } catch (Throwable th) {
        }
    }

    public static class UsecaseInfo implements Parcelable {
        public static final Parcelable.Creator<UsecaseInfo> CREATOR = new Parcelable.Creator<UsecaseInfo>() { // from class: com.novatek.visdisplay.VisdisplaySetting.UsecaseInfo.1
            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public UsecaseInfo createFromParcel(Parcel source) {
                return new UsecaseInfo(source);
            }

            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public UsecaseInfo[] newArray(int size) {
                return new UsecaseInfo[size];
            }
        };
        public int mAISRMode;
        public int mCCEMode;
        public int mColorMode;
        public int mDebugLineMode;
        public int mDisplayMode;
        public int mFreezeTx0CameraCaseMode;
        public int mISP_DestH;
        public int mISP_DestW;
        public int mISP_DestX;
        public int mISP_DestY;
        public int mLUT3DMode;
        public int mMEMC30To60Fix120Out;
        public int mMEMCGameType;
        public int mMEMCLowLatency;
        public int mMEMCPowerSavingMode;
        public int mMemcMode;
        public int mNRMode;
        public int mNovaMEMC;
        public int mOSDBit;
        public int mPCCMode;
        public int mRepeatUIMode;
        public int mRx0Format;
        public int mRx0Resolution;
        public int mRx1Format;
        public int mRx1Resolution;
        public int mSDR2HDRMode;
        public int mSRMode;
        public int mScale2xMode;
        public int mThermalThreshold;
        public int mTx0Format;
        public int mTx0Framerate;
        public int mTx0Resolution;
        public int mTx1ColorSpaceMode;
        public int mTx1Format;
        public int mTx1Framerate;
        public int mTx1Resolution;
        public int mUsecaseID;

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Framerate, int enRx1Resolution, int enRx1Framerate, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mTx0Framerate = enRx0Framerate;
            this.mRx1Resolution = enRx1Resolution;
            this.mTx1Framerate = enRx1Framerate;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
        }

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Format, int enRx1Resolution, int enRx1Format, int enTx0Resolution, int enTx0Framerate, int enTx0Format, int enTx1Resolution, int enTx1Framerate, int enTx1Format, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mRx0Format = enRx0Format;
            this.mRx1Resolution = enRx1Resolution;
            this.mRx1Format = enRx1Format;
            this.mTx0Resolution = enTx0Resolution;
            this.mTx0Framerate = enTx0Framerate;
            this.mTx0Format = enTx0Format;
            this.mTx1Resolution = enTx1Resolution;
            this.mTx1Framerate = enTx1Framerate;
            this.mTx1Format = enTx1Format;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
        }

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Format, int enRx1Resolution, int enRx1Format, int enTx0Resolution, int enTx0Framerate, int enTx0Format, int enTx1Resolution, int enTx1Framerate, int enTx1Format, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode, int enSRMode, int enCCEMode, int enLUT3DMode) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mRx0Format = enRx0Format;
            this.mRx1Resolution = enRx1Resolution;
            this.mRx1Format = enRx1Format;
            this.mTx0Resolution = enTx0Resolution;
            this.mTx0Framerate = enTx0Framerate;
            this.mTx0Format = enTx0Format;
            this.mTx1Resolution = enTx1Resolution;
            this.mTx1Framerate = enTx1Framerate;
            this.mTx1Format = enTx1Format;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mSRMode = enSRMode;
            this.mCCEMode = enCCEMode;
            this.mLUT3DMode = enLUT3DMode;
        }

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Format, int enRx1Resolution, int enRx1Format, int enTx0Resolution, int enTx0Framerate, int enTx0Format, int enTx1Resolution, int enTx1Framerate, int enTx1Format, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode, int enSRMode, int enCCEMode, int enLUT3DMode, int enPCCMode) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mRx0Format = enRx0Format;
            this.mRx1Resolution = enRx1Resolution;
            this.mRx1Format = enRx1Format;
            this.mTx0Resolution = enTx0Resolution;
            this.mTx0Framerate = enTx0Framerate;
            this.mTx0Format = enTx0Format;
            this.mTx1Resolution = enTx1Resolution;
            this.mTx1Framerate = enTx1Framerate;
            this.mTx1Format = enTx1Format;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mSRMode = enSRMode;
            this.mCCEMode = enCCEMode;
            this.mLUT3DMode = enLUT3DMode;
            this.mPCCMode = enPCCMode;
        }

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Format, int enRx1Resolution, int enRx1Format, int enTx0Resolution, int enTx0Framerate, int enTx0Format, int enTx1Resolution, int enTx1Framerate, int enTx1Format, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode, int enSRMode, int enCCEMode, int enLUT3DMode, int enPCCMode, int enColorMode) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mRx0Format = enRx0Format;
            this.mRx1Resolution = enRx1Resolution;
            this.mRx1Format = enRx1Format;
            this.mTx0Resolution = enTx0Resolution;
            this.mTx0Framerate = enTx0Framerate;
            this.mTx0Format = enTx0Format;
            this.mTx1Resolution = enTx1Resolution;
            this.mTx1Framerate = enTx1Framerate;
            this.mTx1Format = enTx1Format;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mSRMode = enSRMode;
            this.mCCEMode = enCCEMode;
            this.mLUT3DMode = enLUT3DMode;
            this.mPCCMode = enPCCMode;
            this.mColorMode = enColorMode;
        }

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Format, int enRx1Resolution, int enRx1Format, int enTx0Resolution, int enTx0Framerate, int enTx0Format, int enTx1Resolution, int enTx1Framerate, int enTx1Format, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode, int enSRMode, int enCCEMode, int enLUT3DMode, int enPCCMode, int enColorMode, int enFreezeTx0CameraCaseMode) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mRx0Format = enRx0Format;
            this.mRx1Resolution = enRx1Resolution;
            this.mRx1Format = enRx1Format;
            this.mTx0Resolution = enTx0Resolution;
            this.mTx0Framerate = enTx0Framerate;
            this.mTx0Format = enTx0Format;
            this.mTx1Resolution = enTx1Resolution;
            this.mTx1Framerate = enTx1Framerate;
            this.mTx1Format = enTx1Format;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mSRMode = enSRMode;
            this.mCCEMode = enCCEMode;
            this.mLUT3DMode = enLUT3DMode;
            this.mPCCMode = enPCCMode;
            this.mColorMode = enColorMode;
            this.mFreezeTx0CameraCaseMode = enFreezeTx0CameraCaseMode;
        }

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Format, int enRx1Resolution, int enRx1Format, int enTx0Resolution, int enTx0Framerate, int enTx0Format, int enTx1Resolution, int enTx1Framerate, int enTx1Format, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode, int enSRMode, int enCCEMode, int enLUT3DMode, int enPCCMode, int enColorMode, int enFreezeTx0CameraCaseMode, int enTx1ColorSpaceMode) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mRx0Format = enRx0Format;
            this.mRx1Resolution = enRx1Resolution;
            this.mRx1Format = enRx1Format;
            this.mTx0Resolution = enTx0Resolution;
            this.mTx0Framerate = enTx0Framerate;
            this.mTx0Format = enTx0Format;
            this.mTx1Resolution = enTx1Resolution;
            this.mTx1Framerate = enTx1Framerate;
            this.mTx1Format = enTx1Format;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mSRMode = enSRMode;
            this.mCCEMode = enCCEMode;
            this.mLUT3DMode = enLUT3DMode;
            this.mPCCMode = enPCCMode;
            this.mColorMode = enColorMode;
            this.mFreezeTx0CameraCaseMode = enFreezeTx0CameraCaseMode;
            this.mTx1ColorSpaceMode = enTx1ColorSpaceMode;
        }

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Format, int enRx1Resolution, int enRx1Format, int enTx0Resolution, int enTx0Framerate, int enTx0Format, int enTx1Resolution, int enTx1Framerate, int enTx1Format, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode, int enSRMode, int enCCEMode, int enLUT3DMode, int enPCCMode, int enColorMode, int enFreezeTx0CameraCaseMode, int enTx1ColorSpaceMode, int enDebugLineMode) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mRx0Format = enRx0Format;
            this.mRx1Resolution = enRx1Resolution;
            this.mRx1Format = enRx1Format;
            this.mTx0Resolution = enTx0Resolution;
            this.mTx0Framerate = enTx0Framerate;
            this.mTx0Format = enTx0Format;
            this.mTx1Resolution = enTx1Resolution;
            this.mTx1Framerate = enTx1Framerate;
            this.mTx1Format = enTx1Format;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mSRMode = enSRMode;
            this.mCCEMode = enCCEMode;
            this.mLUT3DMode = enLUT3DMode;
            this.mPCCMode = enPCCMode;
            this.mColorMode = enColorMode;
            this.mFreezeTx0CameraCaseMode = enFreezeTx0CameraCaseMode;
            this.mTx1ColorSpaceMode = enTx1ColorSpaceMode;
            this.mDebugLineMode = enDebugLineMode;
        }

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Format, int enRx1Resolution, int enRx1Format, int enTx0Resolution, int enTx0Framerate, int enTx0Format, int enTx1Resolution, int enTx1Framerate, int enTx1Format, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode, int enSRMode, int enCCEMode, int enLUT3DMode, int enPCCMode, int enColorMode, int enFreezeTx0CameraCaseMode, int enTx1ColorSpaceMode, int enDebugLineMode, int enNovaMEMC, int enMEMCLowLatency, int enOSDBit, int ThermalThreshold, int userDisplayMode) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mRx0Format = enRx0Format;
            this.mRx1Resolution = enRx1Resolution;
            this.mRx1Format = enRx1Format;
            this.mTx0Resolution = enTx0Resolution;
            this.mTx0Framerate = enTx0Framerate;
            this.mTx0Format = enTx0Format;
            this.mTx1Resolution = enTx1Resolution;
            this.mTx1Framerate = enTx1Framerate;
            this.mTx1Format = enTx1Format;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mSRMode = enSRMode;
            this.mCCEMode = enCCEMode;
            this.mLUT3DMode = enLUT3DMode;
            this.mPCCMode = enPCCMode;
            this.mColorMode = enColorMode;
            this.mFreezeTx0CameraCaseMode = enFreezeTx0CameraCaseMode;
            this.mTx1ColorSpaceMode = enTx1ColorSpaceMode;
            this.mDebugLineMode = enDebugLineMode;
            this.mNovaMEMC = enNovaMEMC;
            this.mMEMCLowLatency = enMEMCLowLatency;
            this.mOSDBit = enOSDBit;
            this.mThermalThreshold = ThermalThreshold;
            this.mDisplayMode = userDisplayMode;
        }

        public UsecaseInfo(int enUsecaseID, int enRx0Resolution, int enRx0Format, int enRx1Resolution, int enRx1Format, int enTx0Resolution, int enTx0Framerate, int enTx0Format, int enTx1Resolution, int enTx1Framerate, int enTx1Format, int enScale2xMode, int enNRMode, int enMEMCMode, int enAISRMode, int enSDR2HDRMode, int ISP_DestX, int ISP_DestY, int ISP_DestW, int ISP_DestH, int enRepeatUIMode, int enSRMode, int enCCEMode, int enLUT3DMode, int enPCCMode, int enColorMode, int enFreezeTx0CameraCaseMode, int enTx1ColorSpaceMode, int enDebugLineMode, int enNovaMEMC, int enMEMCLowLatency, int enOSDBit, int ThermalThreshold, int userDisplayMode, int enMEMC30To60Fix120Out, int enMEMCPowerSavingMode, int enMEMCGameType) {
            this.mUsecaseID = enUsecaseID;
            this.mRx0Resolution = enRx0Resolution;
            this.mRx0Format = enRx0Format;
            this.mRx1Resolution = enRx1Resolution;
            this.mRx1Format = enRx1Format;
            this.mTx0Resolution = enTx0Resolution;
            this.mTx0Framerate = enTx0Framerate;
            this.mTx0Format = enTx0Format;
            this.mTx1Resolution = enTx1Resolution;
            this.mTx1Framerate = enTx1Framerate;
            this.mTx1Format = enTx1Format;
            this.mScale2xMode = enScale2xMode;
            this.mNRMode = enNRMode;
            this.mMemcMode = enMEMCMode;
            this.mAISRMode = enAISRMode;
            this.mSDR2HDRMode = enSDR2HDRMode;
            this.mISP_DestX = ISP_DestX;
            this.mISP_DestY = ISP_DestY;
            this.mISP_DestW = ISP_DestW;
            this.mISP_DestH = ISP_DestH;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mSRMode = enSRMode;
            this.mCCEMode = enCCEMode;
            this.mLUT3DMode = enLUT3DMode;
            this.mPCCMode = enPCCMode;
            this.mColorMode = enColorMode;
            this.mFreezeTx0CameraCaseMode = enFreezeTx0CameraCaseMode;
            this.mTx1ColorSpaceMode = enTx1ColorSpaceMode;
            this.mDebugLineMode = enDebugLineMode;
            this.mNovaMEMC = enNovaMEMC;
            this.mMEMCLowLatency = enMEMCLowLatency;
            this.mOSDBit = enOSDBit;
            this.mThermalThreshold = ThermalThreshold;
            this.mDisplayMode = userDisplayMode;
            this.mMEMC30To60Fix120Out = enMEMC30To60Fix120Out;
            this.mMEMCPowerSavingMode = enMEMCPowerSavingMode;
            this.mMEMCGameType = enMEMCGameType;
        }

        public UsecaseInfo() {
            this.mUsecaseID = 61088;
            this.mRx0Resolution = 61104;
            this.mRx0Format = VisdisplaySetting.EN_Rx0_Format_RGB888;
            this.mRx1Resolution = 61125;
            this.mRx1Format = VisdisplaySetting.EN_Rx1_Format_RGB888;
            this.mTx0Resolution = VisdisplaySetting.EN_Tx0_Resolution_FHD_PLUS;
            this.mTx0Framerate = 60993;
            this.mTx0Format = 60688;
            this.mTx1Resolution = VisdisplaySetting.EN_Tx1_Resolution_FHD_PLUS;
            this.mTx1Framerate = 60976;
            this.mTx1Format = VisdisplaySetting.EN_Tx1_Format_YUV422_8BIT;
            this.mScale2xMode = VisdisplaySetting.EN_SCALE_2X_OFF;
            this.mNRMode = 61136;
            this.mMemcMode = 61152;
            this.mAISRMode = 61168;
            this.mSDR2HDRMode = VisdisplaySetting.EN_SDR2HDR_OFF;
            this.mISP_DestX = 0;
            this.mISP_DestY = 0;
            this.mISP_DestW = 1080;
            this.mISP_DestH = 1920;
            this.mRepeatUIMode = VisdisplaySetting.EN_REPEAT_UI_OFF;
            this.mSRMode = VisdisplaySetting.EN_SR_OFF;
            this.mCCEMode = VisdisplaySetting.EN_CCE_LOW;
            this.mLUT3DMode = VisdisplaySetting.EN_LUT3D_MODE_1;
            this.mPCCMode = VisdisplaySetting.EN_PCC_MODE_OFF;
            this.mColorMode = VisdisplaySetting.EN_COLOR_MODE_1;
            this.mFreezeTx0CameraCaseMode = VisdisplaySetting.EN_FREEZE_TX0_CAMERA_CASE_MODE_ON;
            this.mTx1ColorSpaceMode = 60880;
            this.mDebugLineMode = VisdisplaySetting.EN_DEBUG_LINE_MODE_OFF;
            this.mNovaMEMC = 61088;
            this.mMEMCLowLatency = 61104;
            this.mOSDBit = 60880;
            this.mThermalThreshold = 80;
            this.mDisplayMode = VisdisplaySetting.EN_DISPLAY_MODE_GAME;
            this.mMEMC30To60Fix120Out = 61136;
            this.mMEMCPowerSavingMode = 61152;
            this.mMEMCGameType = 61168;
        }

        private UsecaseInfo(Parcel in) {
            this.mUsecaseID = in.readInt();
            this.mRx0Resolution = in.readInt();
            this.mRx0Format = in.readInt();
            this.mRx1Resolution = in.readInt();
            this.mRx1Format = in.readInt();
            this.mTx0Resolution = in.readInt();
            this.mTx0Framerate = in.readInt();
            this.mTx0Format = in.readInt();
            this.mTx1Resolution = in.readInt();
            this.mTx1Framerate = in.readInt();
            this.mTx1Format = in.readInt();
            this.mScale2xMode = in.readInt();
            this.mNRMode = in.readInt();
            this.mMemcMode = in.readInt();
            this.mAISRMode = in.readInt();
            this.mSDR2HDRMode = in.readInt();
            this.mISP_DestX = in.readInt();
            this.mISP_DestY = in.readInt();
            this.mISP_DestW = in.readInt();
            this.mISP_DestH = in.readInt();
            this.mRepeatUIMode = in.readInt();
            this.mSRMode = in.readInt();
            this.mCCEMode = in.readInt();
            this.mLUT3DMode = in.readInt();
            this.mPCCMode = in.readInt();
            this.mColorMode = in.readInt();
            this.mFreezeTx0CameraCaseMode = in.readInt();
            this.mTx1ColorSpaceMode = in.readInt();
            this.mDebugLineMode = in.readInt();
            this.mNovaMEMC = in.readInt();
            this.mMEMCLowLatency = in.readInt();
            this.mOSDBit = in.readInt();
            this.mThermalThreshold = in.readInt();
            this.mDisplayMode = in.readInt();
            this.mMEMC30To60Fix120Out = in.readInt();
            this.mMEMCPowerSavingMode = in.readInt();
            this.mMEMCGameType = in.readInt();
        }

        public void showUsecaseInfo() {
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mUsecaseID: (" + Integer.toHexString(this.mUsecaseID) + ") mRx0Resolution (" + Integer.toHexString(this.mRx0Resolution) + ") mRx0Format (" + Integer.toHexString(this.mRx0Format) + ") mRx1Resolution (" + Integer.toHexString(this.mRx1Resolution) + ") mRx1Format (" + Integer.toHexString(this.mRx1Format) + ") mTx0Resolution (" + Integer.toHexString(this.mTx0Resolution) + ") mTx0Framerate (" + Integer.toHexString(this.mTx0Framerate) + ") mTx0Format (" + Integer.toHexString(this.mTx0Format) + ") mTx1Resolution (" + Integer.toHexString(this.mTx1Resolution) + ") mTx1Framerate (" + Integer.toHexString(this.mTx1Framerate) + ") mTx1Format (" + Integer.toHexString(this.mTx1Format) + ") mScale2xMode (" + Integer.toHexString(this.mScale2xMode) + ") mNRMode (" + Integer.toHexString(this.mNRMode) + ") mMemcMode (" + Integer.toHexString(this.mMemcMode) + ") mAISRMode (" + Integer.toHexString(this.mAISRMode) + ") mSDR2HDRMode (" + Integer.toHexString(this.mSDR2HDRMode) + ") mISP_DestX (" + this.mISP_DestX + ") mISP_DestY (" + this.mISP_DestY + ") mISP_DestW (" + this.mISP_DestW + ") mISP_DestH (" + this.mISP_DestH + ") mRepeatUIMode (" + Integer.toHexString(this.mRepeatUIMode) + ") mSRMode (" + Integer.toHexString(this.mSRMode) + ") mCCEMode (" + Integer.toHexString(this.mCCEMode) + ") mLUT3DMode (" + Integer.toHexString(this.mLUT3DMode) + ") mPCCMode (" + Integer.toHexString(this.mPCCMode) + ") mColorMode (" + Integer.toHexString(this.mColorMode) + ") mFreezeTx0CameraCaseMode (" + Integer.toHexString(this.mFreezeTx0CameraCaseMode) + ") mTx1ColorSpaceMode (" + Integer.toHexString(this.mTx1ColorSpaceMode) + ") mDebugLineMode (" + Integer.toHexString(this.mDebugLineMode) + ") mNovaMEMC (" + Integer.toHexString(this.mNovaMEMC) + ") mMEMCLowLatency (" + Integer.toHexString(this.mMEMCLowLatency) + ") mOSDBit (" + Integer.toHexString(this.mOSDBit) + ") mThermalThreshold (" + Integer.toHexString(this.mThermalThreshold) + ") mDisplayMode (" + Integer.toHexString(this.mDisplayMode) + ") mMEMC30To60Fix120Out (" + Integer.toHexString(this.mMEMC30To60Fix120Out) + ") mMEMCPowerSavingMode (" + Integer.toHexString(this.mMEMCPowerSavingMode) + ") mMEMCGameType (" + Integer.toHexString(this.mMEMCGameType) + ")");
        }

        public int CompareUsecaseInfo(Parcel in) {
            int i = this.mUsecaseID;
            int i2 = this.mRx0Resolution;
            int i3 = this.mRx0Format;
            int i4 = this.mRx1Resolution;
            int i5 = this.mRx1Format;
            int i6 = this.mTx0Resolution;
            int i7 = this.mTx0Framerate;
            int i8 = this.mTx0Format;
            int i9 = this.mTx1Resolution;
            int i10 = this.mTx1Framerate;
            int i11 = this.mTx1Format;
            int i12 = this.mScale2xMode;
            int i13 = this.mNRMode;
            int i14 = this.mMemcMode;
            int ret = 0;
            int ret2 = this.mAISRMode;
            int[] UseCaseInfoList = {i, i2, i3, i4, i5, i6, i7, i8, i9, i10, i11, i12, i13, i14, ret2, this.mSDR2HDRMode, this.mISP_DestX, this.mISP_DestY, this.mISP_DestW, this.mISP_DestH, this.mRepeatUIMode, this.mSRMode, this.mCCEMode, this.mLUT3DMode, this.mPCCMode, this.mColorMode, this.mFreezeTx0CameraCaseMode, this.mTx1ColorSpaceMode, this.mDebugLineMode, this.mNovaMEMC, this.mMEMCLowLatency, this.mOSDBit, this.mThermalThreshold, this.mDisplayMode, this.mMEMC30To60Fix120Out, this.mMEMCPowerSavingMode, this.mMEMCGameType};
            for (int i15 = 0; i15 < UseCaseInfoList.length; i15++) {
                if (UseCaseInfoList[i15] != in.readInt()) {
                    ret |= 1 << i15;
                }
            }
            return ret;
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }

        @Override // android.os.Parcelable
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(this.mUsecaseID);
            dest.writeInt(this.mRx0Resolution);
            dest.writeInt(this.mRx0Format);
            dest.writeInt(this.mRx1Resolution);
            dest.writeInt(this.mRx1Format);
            dest.writeInt(this.mTx0Resolution);
            dest.writeInt(this.mTx0Framerate);
            dest.writeInt(this.mTx0Format);
            dest.writeInt(this.mTx1Resolution);
            dest.writeInt(this.mTx1Framerate);
            dest.writeInt(this.mTx1Format);
            dest.writeInt(this.mScale2xMode);
            dest.writeInt(this.mNRMode);
            dest.writeInt(this.mMemcMode);
            dest.writeInt(this.mAISRMode);
            dest.writeInt(this.mSDR2HDRMode);
            dest.writeInt(this.mISP_DestX);
            dest.writeInt(this.mISP_DestY);
            dest.writeInt(this.mISP_DestW);
            dest.writeInt(this.mISP_DestH);
            dest.writeInt(this.mRepeatUIMode);
            dest.writeInt(this.mSRMode);
            dest.writeInt(this.mCCEMode);
            dest.writeInt(this.mLUT3DMode);
            dest.writeInt(this.mPCCMode);
            dest.writeInt(this.mColorMode);
            dest.writeInt(this.mFreezeTx0CameraCaseMode);
            dest.writeInt(this.mTx1ColorSpaceMode);
            dest.writeInt(this.mDebugLineMode);
            dest.writeInt(this.mNovaMEMC);
            dest.writeInt(this.mMEMCLowLatency);
            dest.writeInt(this.mOSDBit);
            dest.writeInt(this.mThermalThreshold);
            dest.writeInt(this.mDisplayMode);
            dest.writeInt(this.mMEMC30To60Fix120Out);
            dest.writeInt(this.mMEMCPowerSavingMode);
            dest.writeInt(this.mMEMCGameType);
        }
    }

    public static class PrintInfo {
        private HashMap<Integer, String> mUsecaseIDMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.1
            {
                put(61088, "EN_USECASE_ID_ANALOG");
                put(61089, "EN_USECASE_ID_DISPLAY_1");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_ISP_RECORDING_1), "EN_USECASE_ID_ISP_RECORDING_1");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_ISP_RECORDING_2), "EN_USECASE_ID_ISP_RECORDING_2");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_DISPLAY_2), "EN_USECASE_ID_DISPLAY_2");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_DISPLAY_3), "EN_USECASE_ID_DISPLAY_3");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_ISP_RECORDING_3), "EN_USECASE_ID_ISP_RECORDING_3");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_ISP_RECORDING_4), "EN_USECASE_ID_ISP_RECORDING_4");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_SCREEN_RECORDING), "EN_USECASE_ID_SCREEN_RECORDING");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_TRANSCODING), "EN_USECASE_ID_TRANSCODING");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_ISP_RECORDING_1_B), "EN_USECASE_ID_ISP_RECORDING_1_B");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_DISPLAY_3_B), "EN_USECASE_ID_DISPLAY_3_B");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_DISPLAY_3_B_PURE_UI), "EN_USECASE_ID_DISPLAY_3_B_PURE_UI");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_ISP_PURE_UI), "EN_USECASE_ID_ISP_PURE_UI");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_2_PASS_MODE), "EN_USECASE_ID_2_PASS_MODE");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_STANDBY_MODE), "EN_USECASE_ID_STANDBY_MODE");
                put(Integer.valueOf(VisdisplaySetting.EN_USECASE_ID_UNKNOWN), "EN_USECASE_ID_UNKNOWN");
            }
        };
        private HashMap<Integer, String> mRx0ResolutioMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.2
            {
                put(61104, "EN_Rx0_Resolution_FHD_PLUS");
                put(61105, "EN_Rx0_Resolution_FHD_PLUS_21_9");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_WQHD), "EN_Rx0_Resolution_WQHD");
                put(61107, "EN_Rx0_Resolution_WQHD_PLUS");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_WQHD_PLUS_21_9), "EN_Rx0_Resolution_WQHD_PLUS_21_9");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_2K4K), "EN_Rx0_Resolution_2K4K");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_WHD_1440_2880), "EN_Rx0_Resolution_WHD_1440_2880");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_WHD_1440_3120), "EN_Rx0_Resolution_WHD_1440_3120");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_WHD_1440_3168), "EN_Rx0_Resolution_WHD_1440_3168");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_360p), "EN_Rx0_Resolution_360p");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_540p), "EN_Rx0_Resolution_540p");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_720p), "EN_Rx0_Resolution_720p");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_720p_PLUS), "EN_Rx0_Resolution_720p_PLUS");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_FHD), "EN_Rx0_Resolution_FHD");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_4K), "EN_Rx0_Resolution_4K");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Resolution_WQHD_PLUS_PLUS), "EN_Rx0_Resolution_WQHD_PLUS_PLUS");
                put(61120, "EN_Rx0_Resolution_FHD_PLUS_2400");
                put(61123, "EN_Rx0_Resolution_FHD_PLUS_2310");
                put(61124, "EN_Rx0_Resolution_WQHD_1440_3080");
                put(61125, "EN_Rx0_Resolution_1260_2800");
                put(61126, "EN_Rx0_Resolution_2160_1916");
                put(61127, "EN_Rx0_Resolution_1080_2520");
            }
        };
        private HashMap<Integer, String> mRx0FormatMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.3
            {
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Format_RGB888), "EN_Rx0_Format_RGB888");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Format_RGB101010), "EN_Rx0_Format_RGB101010");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx0_Format_ARGB888), "EN_Rx0_Format_ARGB888");
            }
        };
        private HashMap<Integer, String> mRx1ResolutionMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.4
            {
                put(61120, "EN_Rx1_Resolution_FHD_PLUS");
                put(61121, "EN_Rx1_Resolution_FHD_PLUS_21_9");
                put(61122, "EN_Rx1_Resolution_WQHD");
                put(61123, "EN_Rx1_Resolution_WQHD_PLUS");
                put(61124, "EN_Rx1_Resolution_720p");
                put(61125, "EN_Rx1_Resolution_FHD");
                put(61126, "EN_Rx1_Resolution_4K");
                put(61127, "EN_Rx1_Resolution_WHD_1440_3120");
                put(61128, "Rx1_Resolution_WHD_1440_3168");
                put(61129, "EN_Rx1_Resolution_360p");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Resolution_540p), "EN_Rx1_Resolution_540p");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Resolution_WQHD_PLUS_21_9), "EN_Rx1_Resolution_WQHD_PLUS_21_9");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Resolution_720p_PLUS), "EN_Rx1_Resolution_720p_PLUS");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Resolution_2K4K), "EN_Rx1_Resolution_2K4K");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Resolution_WHD_1440_2880), "EN_Rx1_Resolution_WHD_1440_2880");
                put(61135, "EN_Rx1_Resolution_WQHD_PLUS_PLUS");
                put(61136, "EN_Rx1_Resolution_FHD_PLUS_2400");
                put(61139, "EN_Rx1_Resolution_FHD_PLUS_2310");
                put(61140, "EN_Rx1_Resolution_WQHD_1440_3080");
                put(61141, "EN_Rx1_Resolution_1260_2800");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Resolution_2160_1916), "EN_Rx1_Resolution_2160_1916");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Resolution_1080_2520), "EN_Rx1_Resolution_1080_2520");
            }
        };
        private HashMap<Integer, String> mRx1FormatMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.5
            {
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Format_RGB888), "EN_Rx1_Format_RGB888");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Format_RGB101010), "EN_Rx1_Format_RGB101010");
                put(Integer.valueOf(VisdisplaySetting.EN_Rx1_Format_ARGB888), "EN_Rx1_Format_ARGB888");
            }
        };
        private HashMap<Integer, String> mTx0ResolutionMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.6
            {
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_FHD_PLUS), "EN_Tx0_Resolution_FHD_PLUS");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_FHD_PLUS_21_9), "EN_Tx0_Resolution_FHD_PLUS_21_9");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_WQHD), "EN_Tx0_Resolution_WQHD");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_WQHD_PLUS_21_9), "EN_Tx0_Resolution_WQHD_PLUS_21_9");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_720p), "EN_Tx0_Resolution_720p");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_FHD), "EN_Tx0_Resolution_FHD");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_4K), "EN_Tx0_Resolution_4K");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_WQHD_PLUS_PLUS), "EN_Tx0_Resolution_WQHD_PLUS_PLUS");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_FHD_PLUS_2400), "EN_Tx0_Resolution_FHD_PLUS_2400");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_FHD_PLUS_2310), "EN_Tx0_Resolution_FHD_PLUS_2310");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_WQHD_1440_3080), "EN_Tx0_Resolution_WQHD_1440_3080");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_1260_2800), "EN_Tx0_Resolution_1260_2800");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_2160_1916), "EN_Tx0_Resolution_2160_1916");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Resolution_1080_2520), "EN_Tx0_Resolution_1080_2520");
            }
        };
        private HashMap<Integer, String> mTx0FramerateMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.7
            {
                put(60992, "EN_Tx0_Framerate_30HZ");
                put(60993, "EN_Tx0_Framerate_60HZ");
                put(60994, "EN_Tx0_Framerate_90HZ");
                put(60995, "EN_Tx0_Framerate_120HZ");
                put(60996, "EN_Tx0_Framerate_144HZ");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx0_Framerate_24HZ), "EN_Tx0_Framerate_24HZ");
            }
        };
        private HashMap<Integer, String> mTx0FormatMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.8
            {
                put(60688, "EN_Tx0_Format_RGB888");
                put(60689, "EN_Tx0_Format_RGB101010");
            }
        };
        private HashMap<Integer, String> mTx1ResolutionMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.9
            {
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_FHD_PLUS), "EN_Tx1_Resolution_FHD_PLUS");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_FHD_PLUS_21_9), "EN_Tx1_Resolution_FHD_PLUS_21_9");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_WQHD), "EN_Tx1_Resolution_WQHD");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_WQHD_PLUS_21_9), "EN_Tx1_Resolution_WQHD_PLUS_21_9");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_720p), "EN_Tx1_Resolution_720p");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_FHD), "EN_Tx1_Resolution_FHD");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_4K), "EN_Tx1_Resolution_4K");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_WQHD_PLUS_PLUS), "EN_Tx1_Resolution_WQHD_PLUS_PLUS");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_FHD_PLUS_2400), "EN_Tx1_Resolution_FHD_PLUS_2400");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_FHD_PLUS_2310), "EN_Tx1_Resolution_FHD_PLUS_2310");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Resolution_WQHD_1440_3080), "EN_Tx1_Resolution_WQHD_1440_3080");
            }
        };
        private HashMap<Integer, String> mTx1FramerateMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.10
            {
                put(60976, "EN_Tx1_Framerate_30HZ");
                put(60977, "EN_Tx1_Framerate_60HZ");
                put(60978, "EN_Tx1_Framerate_90HZ");
                put(60979, "EN_Tx1_Framerate_120HZ");
                put(60980, "EN_Tx1_Framerate_144HZ");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Framerate_24HZ), "EN_Tx1_Framerate_24HZ");
            }
        };
        private HashMap<Integer, String> mTx1FormatMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.11
            {
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_NV12_8BIT), "EN_Tx1_Format_NV12_8BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_NV12_10BIT), "EN_Tx1_Format_NV12_10BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_NV21_8BIT), "EN_Tx1_Format_NV21_8BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_NV21_10BIT), "EN_Tx1_Format_NV21_10BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_YUV420_8BIT), "EN_Tx1_Format_YUV420_8BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_YUV420_10BIT), "EN_Tx1_Format_YUV420_10BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_YUV420_CSPS_8BIT), "EN_Tx1_Format_YUV420_CSPS_8BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_YUV420_CSPS_10BIT), "EN_Tx1_Format_YUV420_CSPS_10BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_BAYER_8BIT), "EN_Tx1_Format_BAYER_8BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_BAYER_10BIT), "EN_Tx1_Format_BAYER_10BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_YUV422_8BIT), "EN_Tx1_Format_YUV422_8BIT");
                put(Integer.valueOf(VisdisplaySetting.EN_Tx1_Format_YUV422_10BIT), "EN_Tx1_Format_YUV422_10BIT");
            }
        };
        private HashMap<Integer, String> mScale2XModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.12
            {
                put(Integer.valueOf(VisdisplaySetting.EN_SCALE_2X_OFF), "EN_SCALE_2X_OFF");
                put(Integer.valueOf(VisdisplaySetting.EN_SCALE_2X_ON), "EN_SCALE_2X_ON");
            }
        };
        private HashMap<Integer, String> mNRModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.13
            {
                put(61136, "EN_NR_OFF");
                put(61137, "EN_NR_LOW");
                put(61138, "EN_NR_MEDIUM");
                put(61139, "EN_NR_HIGH");
                put(61140, "EN_NR_AUTO");
                put(61141, "EN_NR_AUTO_ISO");
            }
        };
        private HashMap<Integer, String> mMEMCModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.14
            {
                put(61152, "EN_MEMC_OFF");
                put(61153, "EN_MEMC_LOW");
                put(61154, "EN_MEMC_MEDIUM");
                put(61155, "EN_MEMC_HIGH");
                put(61156, "EN_MEMC_DEMO");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_INTERPOLATION_DEFAULT), "EN_MEMC_INTERPOLATION_DEFAULT");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_INTERPOLATION_1), "EN_MEMC_INTERPOLATION_1");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_INTERPOLATION_2), "EN_MEMC_INTERPOLATION_2");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_INTERPOLATION_3), "EN_MEMC_INTERPOLATION_3");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_INTERPOLATION_4), "EN_MEMC_INTERPOLATION_4");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_INTERPOLATION_5), "EN_MEMC_INTERPOLATION_5");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_INTERPOLATION_6), "EN_MEMC_INTERPOLATION_6");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_TYPE_MEMC), "EN_MEMC_TYPE_MEMC");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_TYPE_INTERPOLATION), "EN_MEMC_TYPE_INTERPOLATION");
            }
        };
        private HashMap<Integer, String> mAISRModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.15
            {
                put(61168, "EN_AISR_OFF");
                put(61169, "EN_AISR_LOW");
                put(61170, "EN_AISR_MEDIUM");
                put(61171, "EN_AISR_HIGH");
            }
        };
        private HashMap<Integer, String> mSDR2HDRModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.16
            {
                put(Integer.valueOf(VisdisplaySetting.EN_SDR2HDR_OFF), "EN_SDR2HDR_OFF");
                put(61073, "EN_SDR2HDR_ON");
                put(61073, "EN_SDR2HDR_MODE_1");
                put(Integer.valueOf(VisdisplaySetting.EN_SDR2HDR_MODE_2), "EN_SDR2HDR_MODE_2");
                put(Integer.valueOf(VisdisplaySetting.EN_SDR2HDR_MODE_3), "EN_SDR2HDR_MODE_3");
            }
        };
        private HashMap<Integer, String> mRepeatUIModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.17
            {
                put(Integer.valueOf(VisdisplaySetting.EN_REPEAT_UI_OFF), "EN_REPEAT_UI_OFF");
                put(Integer.valueOf(VisdisplaySetting.EN_REPEAT_UI_ON), "EN_REPEAT_UI_ON");
            }
        };
        private HashMap<Integer, String> mSRModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.18
            {
                put(Integer.valueOf(VisdisplaySetting.EN_SR_OFF), "EN_SR_OFF");
                put(Integer.valueOf(VisdisplaySetting.EN_SR_LOW), "EN_SR_LOW");
                put(Integer.valueOf(VisdisplaySetting.EN_SR_MEDIUM), "EN_SR_MEDIUM");
                put(Integer.valueOf(VisdisplaySetting.EN_SR_HIGH), "EN_SR_HIGH");
            }
        };
        private HashMap<Integer, String> mCCEModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.19
            {
                put(Integer.valueOf(VisdisplaySetting.EN_CCE_OFF), "EN_CCE_OFF");
                put(Integer.valueOf(VisdisplaySetting.EN_CCE_LOW), "EN_CCE_LOW");
                put(Integer.valueOf(VisdisplaySetting.EN_CCE_MEDIUM), "EN_CCE_MEDIUM");
                put(Integer.valueOf(VisdisplaySetting.EN_CCE_HIGH), "EN_CCE_HIGH");
            }
        };
        private HashMap<Integer, String> mLUT3DModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.20
            {
                put(Integer.valueOf(VisdisplaySetting.EN_LUT3D_MODE_OFF), "EN_LUT3D_MODE_OFF");
                put(Integer.valueOf(VisdisplaySetting.EN_LUT3D_MODE_1), "EN_LUT3D_MODE_1");
                put(Integer.valueOf(VisdisplaySetting.EN_LUT3D_MODE_2), "EN_LUT3D_MODE_2");
                put(Integer.valueOf(VisdisplaySetting.EN_LUT3D_MODE_3), "EN_LUT3D_MODE_3");
            }
        };
        private HashMap<Integer, String> mPCCModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.21
            {
                put(Integer.valueOf(VisdisplaySetting.EN_PCC_MODE_OFF), "EN_PCC_MODE_OFF");
                put(Integer.valueOf(VisdisplaySetting.EN_PCC_MODE_SRGB), "EN_PCC_MODE_SRGB");
                put(Integer.valueOf(VisdisplaySetting.EN_PCC_MODE_P3), "EN_PCC_MODE_P3");
            }
        };
        private HashMap<Integer, String> mColorModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.22
            {
                put(Integer.valueOf(VisdisplaySetting.EN_COLOR_MODE_OFF), "EN_COLOR_MODE_OFF");
                put(Integer.valueOf(VisdisplaySetting.EN_COLOR_MODE_1), "EN_COLOR_MODE_1");
                put(Integer.valueOf(VisdisplaySetting.EN_COLOR_MODE_2), "EN_COLOR_MODE_2");
                put(Integer.valueOf(VisdisplaySetting.EN_COLOR_MODE_3), "EN_COLOR_MODE_3");
            }
        };
        private HashMap<Integer, String> mFreezeTx0CameraCaseModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.23
            {
                put(Integer.valueOf(VisdisplaySetting.EN_FREEZE_TX0_CAMERA_CASE_MODE_OFF), "EN_FREEZE_TX0_CAMERA_CASE_MODE_OFF");
                put(Integer.valueOf(VisdisplaySetting.EN_FREEZE_TX0_CAMERA_CASE_MODE_ON), "EN_FREEZE_TX0_CAMERA_CASE_MODE_ON");
            }
        };
        private HashMap<Integer, String> mTx1ColorSpaceModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.24
            {
                put(60880, "EN_TX1_COLOR_SPACE_MODE_0_709_LIMIT");
                put(60881, "EN_TX1_COLOR_SPACE_MODE_1_709_FULL");
                put(Integer.valueOf(VisdisplaySetting.EN_TX1_COLOR_SPACE_MODE_2_601_LIMIT), "EN_TX1_COLOR_SPACE_MODE_2_601_LIMIT");
                put(Integer.valueOf(VisdisplaySetting.EN_TX1_COLOR_SPACE_MODE_3_601_FULL), "EN_TX1_COLOR_SPACE_MODE_3_601_FULL");
            }
        };
        private HashMap<Integer, String> mDebugLineModeMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.25
            {
                put(Integer.valueOf(VisdisplaySetting.EN_DEBUG_LINE_MODE_OFF), "EN_DEBUG_LINE_MODE_OFF");
                put(Integer.valueOf(VisdisplaySetting.EN_DEBUG_LINE_MODE_ON), "EN_DEBUG_LINE_MODE_ON");
            }
        };
        private HashMap<Integer, String> mNovaMEMCMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.26
            {
                put(61088, "EN_NOVA_MEMC_OFF");
                put(61089, "EN_NOVA_MEMC_ON");
            }
        };
        private HashMap<Integer, String> mMEMCLowLatencyMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.27
            {
                put(61104, "EN_MEMC_LOW_LATENCY_OFF");
                put(61105, "EN_MEMC_LOW_LATENCY_ON");
            }
        };
        private HashMap<Integer, String> mOSDBitMap = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.28
            {
                put(60880, "EN_OSD_BIT_MODE_OFF");
                put(60881, "EN_OSD_BIT_MODE_ON");
            }
        };
        private HashMap<Integer, String> mMEMC30To60Fix120Out = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.29
            {
                put(61136, "EN_MEMC_30_TO_60_FIX_120_OUT_OFF");
                put(61137, "EN_MEMC_30_TO_60_FIX_120_OUT_ON");
            }
        };
        private HashMap<Integer, String> mMEMCPowerSavingMode = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.30
            {
                put(61152, "EN_MEMC_POWER_SAVING_THRESHOLD_MODE_OFF");
                put(61153, "EN_MEMC_POWER_SAVING_THRESHOLD_MODE_LOW");
                put(61154, "EN_MEMC_POWER_SAVING_THRESHOLD_MODE_MEDIUM");
                put(61155, "EN_MEMC_POWER_SAVING_THRESHOLD_MODE_STANDARD");
                put(61156, "EN_MEMC_POWER_SAVING_THRESHOLD_MODE_HIGH");
            }
        };
        private HashMap<Integer, String> mMEMCGameType = new HashMap<Integer, String>() { // from class: com.novatek.visdisplay.VisdisplaySetting.PrintInfo.31
            {
                put(61168, "EN_MEMC_SETTING_GAME_TYPE_0");
                put(61169, "EN_MEMC_SETTING_GAME_TYPE_1");
                put(61170, "EN_MEMC_SETTING_GAME_TYPE_2");
                put(61171, "EN_MEMC_SETTING_GAME_TYPE_3");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_SETTING_GAME_TYPE_4), "EN_MEMC_SETTING_GAME_TYPE_4");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_SETTING_GAME_TYPE_5), "EN_MEMC_SETTING_GAME_TYPE_5");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_SETTING_GAME_TYPE_6), "EN_MEMC_SETTING_GAME_TYPE_6");
                put(Integer.valueOf(VisdisplaySetting.EN_MEMC_SETTING_GAME_TYPE_7), "EN_MEMC_SETTING_GAME_TYPE_7");
            }
        };

        public String intToString(HashMap<Integer, String> infomap, int key) {
            if (infomap.containsKey(Integer.valueOf(key))) {
                return infomap.get(Integer.valueOf(key));
            }
            return "DEFAULT";
        }

        public void showUsecaseInfo(UsecaseInfo usecase) {
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mUsecaseID: (" + intToString(this.mUsecaseIDMap, usecase.mUsecaseID) + ") mRx0Resolution (" + intToString(this.mRx0ResolutioMap, usecase.mRx0Resolution) + ") mRx0Format (" + intToString(this.mRx0FormatMap, usecase.mRx0Format) + ") mRx1Resolution (" + intToString(this.mRx1ResolutionMap, usecase.mRx1Resolution) + ") mRx1Format (" + intToString(this.mRx1FormatMap, usecase.mRx1Format) + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mTx0Resolution (" + intToString(this.mTx0ResolutionMap, usecase.mTx0Resolution) + ") mTx0Framerate (" + intToString(this.mTx0FramerateMap, usecase.mTx0Framerate) + ") mTx0Format (" + intToString(this.mTx0FormatMap, usecase.mTx0Format) + ") mTx1Resolution (" + intToString(this.mTx1ResolutionMap, usecase.mTx1Resolution) + ") mTx1Framerate (" + intToString(this.mTx1FramerateMap, usecase.mTx1Framerate) + ") mTx1Format (" + intToString(this.mTx1FormatMap, usecase.mTx1Format) + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mScale2xMode (" + intToString(this.mScale2XModeMap, usecase.mScale2xMode) + ") mNRMode (" + intToString(this.mNRModeMap, usecase.mNRMode) + ") mMemcMode (" + intToString(this.mMEMCModeMap, usecase.mMemcMode) + ") mAISRMode (" + intToString(this.mAISRModeMap, usecase.mAISRMode) + ") mSDR2HDRMode (" + intToString(this.mSDR2HDRModeMap, usecase.mSDR2HDRMode) + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mISP_DestX (" + usecase.mISP_DestX + ") mISP_DestY (" + usecase.mISP_DestY + ") mISP_DestW (" + usecase.mISP_DestW + ") mISP_DestH (" + usecase.mISP_DestH + ") mRepeatUIMode (" + intToString(this.mRepeatUIModeMap, usecase.mRepeatUIMode) + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mSRMode (" + intToString(this.mSRModeMap, usecase.mSRMode) + ") mCCEMode (" + intToString(this.mCCEModeMap, usecase.mCCEMode) + ") mLUT3DMode (" + intToString(this.mLUT3DModeMap, usecase.mLUT3DMode) + ") mPCCMode (" + intToString(this.mPCCModeMap, usecase.mPCCMode) + ") mColorMode (" + intToString(this.mColorModeMap, usecase.mColorMode) + ") mFreezeTx0CameraCaseMode (" + intToString(this.mFreezeTx0CameraCaseModeMap, usecase.mFreezeTx0CameraCaseMode) + ") enTx1ColorSpace (" + intToString(this.mTx1ColorSpaceModeMap, usecase.mTx1ColorSpaceMode) + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mDebugLine (" + intToString(this.mDebugLineModeMap, usecase.mDebugLineMode) + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mNovaMEMC (" + intToString(this.mNovaMEMCMap, usecase.mNovaMEMC) + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mMEMCLowLatency (" + intToString(this.mMEMCLowLatencyMap, usecase.mMEMCLowLatency) + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mOSDBit (" + intToString(this.mOSDBitMap, usecase.mOSDBit) + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mThermalThreshold (" + usecase.mThermalThreshold + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mDisplayMode (" + usecase.mDisplayMode + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mMEMC30To60Fix120Out (" + usecase.mMEMC30To60Fix120Out + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mMEMCPowerSavingMode (" + usecase.mMEMCPowerSavingMode + ")");
            Log.i(VisdisplaySetting.TAG, "showUsecaseInfo: mMEMCGameType (" + usecase.mMEMCGameType + ")");
        }
    }

    public static class FrameworkInfo implements Parcelable {
        public static final Parcelable.Creator<FrameworkInfo> CREATOR = new Parcelable.Creator<FrameworkInfo>() { // from class: com.novatek.visdisplay.VisdisplaySetting.FrameworkInfo.1
            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public FrameworkInfo createFromParcel(Parcel source) {
                return new FrameworkInfo(source);
            }

            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public FrameworkInfo[] newArray(int size) {
                return new FrameworkInfo[size];
            }
        };
        public int mDestH;
        public int mDestW;
        public int mDestX;
        public int mDestY;
        public int mDisplayMode;
        public int mFramerateThreshold;
        public int mOSDBit;
        public int mRepeatUIMode;
        public int mResolutionThreshold;
        public int mRx1Resolution;
        public int mTx1Resolution;
        public int mUsecaseID;
        public String mWhiteList;

        public FrameworkInfo(int enUsecaseID, String strWhiteList, int enFramerateThreshold, int enResolutionThreshold) {
            this.mUsecaseID = enUsecaseID;
            this.mWhiteList = strWhiteList;
            this.mFramerateThreshold = enFramerateThreshold;
            this.mResolutionThreshold = enResolutionThreshold;
        }

        public FrameworkInfo(int enUsecaseID, String strWhiteList, int enFramerateThreshold, int enResolutionThreshold, int enRx1Resolution) {
            this.mUsecaseID = enUsecaseID;
            this.mWhiteList = strWhiteList;
            this.mFramerateThreshold = enFramerateThreshold;
            this.mResolutionThreshold = enResolutionThreshold;
            this.mRx1Resolution = enRx1Resolution;
        }

        public FrameworkInfo(int enUsecaseID, String strWhiteList, int enFramerateThreshold, int enResolutionThreshold, int enRx1Resolution, int enRepeatUIMode) {
            this.mUsecaseID = enUsecaseID;
            this.mWhiteList = strWhiteList;
            this.mFramerateThreshold = enFramerateThreshold;
            this.mResolutionThreshold = enResolutionThreshold;
            this.mRx1Resolution = enRx1Resolution;
            this.mRepeatUIMode = enRepeatUIMode;
        }

        public FrameworkInfo(int enUsecaseID, String strWhiteList, int enFramerateThreshold, int enResolutionThreshold, int enRx1Resolution, int enRepeatUIMode, int DestX, int DestY, int DestW, int DestH) {
            this.mUsecaseID = enUsecaseID;
            this.mWhiteList = strWhiteList;
            this.mFramerateThreshold = enFramerateThreshold;
            this.mResolutionThreshold = enResolutionThreshold;
            this.mRx1Resolution = enRx1Resolution;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mDestX = DestX;
            this.mDestY = DestY;
            this.mDestW = DestW;
            this.mDestH = DestH;
        }

        public FrameworkInfo(int enUsecaseID, String strWhiteList, int enFramerateThreshold, int enResolutionThreshold, int enRx1Resolution, int enRepeatUIMode, int DestX, int DestY, int DestW, int DestH, int enTx1Resolution) {
            this.mUsecaseID = enUsecaseID;
            this.mWhiteList = strWhiteList;
            this.mFramerateThreshold = enFramerateThreshold;
            this.mResolutionThreshold = enResolutionThreshold;
            this.mRx1Resolution = enRx1Resolution;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mDestX = DestX;
            this.mDestY = DestY;
            this.mDestW = DestW;
            this.mDestH = DestH;
            this.mTx1Resolution = enTx1Resolution;
        }

        public FrameworkInfo(int enUsecaseID, String strWhiteList, int enFramerateThreshold, int enResolutionThreshold, int enRx1Resolution, int enRepeatUIMode, int DestX, int DestY, int DestW, int DestH, int enTx1Resolution, int enOSDBitMode, int enDisplayMode) {
            this.mUsecaseID = enUsecaseID;
            this.mWhiteList = strWhiteList;
            this.mFramerateThreshold = enFramerateThreshold;
            this.mResolutionThreshold = enResolutionThreshold;
            this.mRx1Resolution = enRx1Resolution;
            this.mRepeatUIMode = enRepeatUIMode;
            this.mDestX = DestX;
            this.mDestY = DestY;
            this.mDestW = DestW;
            this.mDestH = DestH;
            this.mTx1Resolution = enTx1Resolution;
            this.mOSDBit = enOSDBitMode;
            this.mDisplayMode = enDisplayMode;
        }

        public int getUsecaseID() {
            return this.mUsecaseID;
        }

        public String getWhiteList() {
            return this.mWhiteList;
        }

        public int getFramerateThreshold() {
            return this.mFramerateThreshold;
        }

        public int getResolutionThreshold() {
            return this.mResolutionThreshold;
        }

        public int getRx1Resolution() {
            return this.mRx1Resolution;
        }

        public int getRepeatUIMode() {
            return this.mRepeatUIMode;
        }

        public int getDestX() {
            return this.mDestX;
        }

        public int getDestY() {
            return this.mDestY;
        }

        public int getDestW() {
            return this.mDestW;
        }

        public int getDestH() {
            return this.mDestH;
        }

        public int getTx1Resolution() {
            return this.mTx1Resolution;
        }

        public int getOSDBit() {
            return this.mOSDBit;
        }

        public int getDisplayMode() {
            return this.mDisplayMode;
        }

        public FrameworkInfo() {
            this.mUsecaseID = 61088;
            this.mFramerateThreshold = 0;
            this.mResolutionThreshold = 0;
            this.mWhiteList = "Null";
            this.mRx1Resolution = 61120;
            this.mRepeatUIMode = VisdisplaySetting.EN_REPEAT_UI_OFF;
            this.mDestX = -1;
            this.mDestY = -1;
            this.mDestW = -1;
            this.mDestH = -1;
            this.mTx1Resolution = VisdisplaySetting.EN_Tx1_Resolution_FHD;
            this.mOSDBit = 60880;
            this.mDisplayMode = VisdisplaySetting.EN_DISPLAY_MODE_GAME;
        }

        private FrameworkInfo(Parcel in) {
            this.mUsecaseID = in.readInt();
            this.mWhiteList = in.readString();
            this.mFramerateThreshold = in.readInt();
            this.mResolutionThreshold = in.readInt();
            this.mRx1Resolution = in.readInt();
            this.mRepeatUIMode = in.readInt();
            this.mDestX = in.readInt();
            this.mDestY = in.readInt();
            this.mDestW = in.readInt();
            this.mDestH = in.readInt();
            this.mTx1Resolution = in.readInt();
            this.mOSDBit = in.readInt();
            this.mDisplayMode = in.readInt();
        }

        public void showFrameworkInfo() {
            Log.i(VisdisplaySetting.TAG, "showFrameworkInfo: mUsecaseID: (" + Integer.toHexString(this.mUsecaseID) + ") mWhiteList (" + this.mWhiteList + ") mFramerateThreshold (" + this.mFramerateThreshold + ") mResolutionThreshold (" + this.mResolutionThreshold + ") mRx1Resolution (" + Integer.toHexString(this.mRx1Resolution) + ") mRepeatUIMode (" + Integer.toHexString(this.mRepeatUIMode) + ") mDestX (" + this.mDestX + ") mDestY (" + this.mDestY + ") mDestW (" + this.mDestW + ") mDestH (" + this.mDestH + ") mTx1Resolution (" + this.mTx1Resolution + ") mOSDBit (" + this.mOSDBit + ") mDisplayMode (" + this.mDisplayMode + ")");
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }

        @Override // android.os.Parcelable
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(this.mUsecaseID);
            dest.writeString(this.mWhiteList);
            dest.writeInt(this.mFramerateThreshold);
            dest.writeInt(this.mResolutionThreshold);
            dest.writeInt(this.mRx1Resolution);
            dest.writeInt(this.mRepeatUIMode);
            dest.writeInt(this.mDestX);
            dest.writeInt(this.mDestY);
            dest.writeInt(this.mDestW);
            dest.writeInt(this.mDestH);
            dest.writeInt(this.mTx1Resolution);
            dest.writeInt(this.mOSDBit);
            dest.writeInt(this.mDisplayMode);
        }
    }

    public static class ASICInfo implements Parcelable {
        public static final Parcelable.Creator<ASICInfo> CREATOR = new Parcelable.Creator<ASICInfo>() { // from class: com.novatek.visdisplay.VisdisplaySetting.ASICInfo.1
            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public ASICInfo createFromParcel(Parcel source) {
                return new ASICInfo(source);
            }

            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public ASICInfo[] newArray(int size) {
                return new ASICInfo[size];
            }
        };
        public int mAISRMode;
        public int mCCEMode;
        public int mCSITxMode;
        public int mColorEn;
        public int mColorLiteEn;
        public int mColorMode;
        public int mLUT3DMode;
        public int mMemcInterpolationMode;
        public int mMemcMode;
        public int mMemcType;
        public int mMixerWhiteBalanceEn;
        public int mNRMode;
        public int mPCCMode;
        public int mRx0Resolution;
        public int mRx1Resolution;
        public int mSDR2HDRMode;
        public int mSRMode;
        public int mTx0Framerate;
        public int mUIWhiteBalanceEn;
        public int mUsecaseID;

        public int getUsecaseID() {
            return this.mUsecaseID;
        }

        public int getRx0Resolution() {
            return this.mRx0Resolution;
        }

        public int getRx1Resolution() {
            return this.mRx1Resolution;
        }

        public int getNRMode() {
            return this.mNRMode;
        }

        public int getMemcType() {
            return this.mMemcType;
        }

        public int getMemcMode() {
            return this.mMemcMode;
        }

        public int getMemcInterpolationMode() {
            return this.mMemcInterpolationMode;
        }

        public int getAISRMode() {
            return this.mAISRMode;
        }

        public int getSDR2HDRMode() {
            return this.mSDR2HDRMode;
        }

        public int getCSITxMode() {
            return this.mCSITxMode;
        }

        public int getSRMode() {
            return this.mSRMode;
        }

        public int getCCEMode() {
            return this.mCCEMode;
        }

        public int getColorEn() {
            return this.mColorEn;
        }

        public int getColorLiteEn() {
            return this.mColorLiteEn;
        }

        public int getUIWhiteBalanceEn() {
            return this.mUIWhiteBalanceEn;
        }

        public int getMixerWhiteBalanceEn() {
            return this.mMixerWhiteBalanceEn;
        }

        public int getLUT3DMode() {
            return this.mLUT3DMode;
        }

        public int getPCCMode() {
            return this.mPCCMode;
        }

        public int getColorMode() {
            return this.mColorMode;
        }

        public int getTx0Framerate() {
            return this.mTx0Framerate;
        }

        public void showASICInfo() {
            Log.i(VisdisplaySetting.TAG, "showASICInfo: mUsecaseID: (" + Integer.toHexString(this.mUsecaseID) + ") mRx0Resolution (" + Integer.toHexString(this.mRx0Resolution) + ") mRx1Resolution (" + Integer.toHexString(this.mRx1Resolution) + ") mNRMode (" + Integer.toHexString(this.mNRMode) + ") mMemcType (" + Integer.toHexString(this.mMemcType) + ") mMemcMode (" + Integer.toHexString(this.mMemcMode) + ") mMemcInterpolationMode (" + Integer.toHexString(this.mMemcInterpolationMode) + ") mAISRMode (" + Integer.toHexString(this.mAISRMode) + ") mCSITxMode (" + Integer.toHexString(this.mCSITxMode) + ") mSRMode (" + Integer.toHexString(this.mSRMode) + ") mCCEMode (" + Integer.toHexString(this.mCCEMode) + ") mColorEn (" + Integer.toHexString(this.mColorEn) + ") mColorLiteEn (" + Integer.toHexString(this.mColorLiteEn) + ") mUIWhiteBalanceEn (" + Integer.toHexString(this.mUIWhiteBalanceEn) + ") mMixerWhiteBalanceEn (" + Integer.toHexString(this.mMixerWhiteBalanceEn) + ") mLUT3DMode (" + Integer.toHexString(this.mLUT3DMode) + ") mSDR2HDRMode (" + Integer.toHexString(this.mSDR2HDRMode) + ") mPCCMode (" + Integer.toHexString(this.mPCCMode) + ") mColorMode (" + Integer.toHexString(this.mColorMode) + ") mTx0Framerate (" + Integer.toHexString(this.mTx0Framerate) + ")");
        }

        public ASICInfo(Parcel in) {
            this.mUsecaseID = in.readInt();
            this.mRx0Resolution = in.readInt();
            this.mRx1Resolution = in.readInt();
            this.mNRMode = in.readInt();
            this.mMemcType = in.readInt();
            this.mMemcMode = in.readInt();
            this.mMemcInterpolationMode = in.readInt();
            this.mAISRMode = in.readInt();
            this.mCSITxMode = in.readInt();
            this.mSRMode = in.readInt();
            this.mCCEMode = in.readInt();
            this.mColorEn = in.readInt();
            this.mColorLiteEn = in.readInt();
            this.mUIWhiteBalanceEn = in.readInt();
            this.mMixerWhiteBalanceEn = in.readInt();
            this.mLUT3DMode = in.readInt();
            this.mSDR2HDRMode = in.readInt();
            this.mPCCMode = in.readInt();
            this.mColorMode = in.readInt();
            this.mTx0Framerate = in.readInt();
        }

        public ASICInfo() {
            this.mUsecaseID = -1;
            this.mRx0Resolution = -1;
            this.mRx1Resolution = -1;
            this.mNRMode = -1;
            this.mMemcType = -1;
            this.mMemcMode = -1;
            this.mMemcInterpolationMode = -1;
            this.mAISRMode = -1;
            this.mCSITxMode = -1;
            this.mSRMode = -1;
            this.mCCEMode = -1;
            this.mColorEn = -1;
            this.mColorLiteEn = -1;
            this.mUIWhiteBalanceEn = -1;
            this.mMixerWhiteBalanceEn = -1;
            this.mLUT3DMode = -1;
            this.mSDR2HDRMode = -1;
            this.mPCCMode = -1;
            this.mColorMode = -1;
            this.mTx0Framerate = -1;
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }

        @Override // android.os.Parcelable
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(this.mUsecaseID);
            dest.writeInt(this.mRx0Resolution);
            dest.writeInt(this.mRx1Resolution);
            dest.writeInt(this.mNRMode);
            dest.writeInt(this.mMemcType);
            dest.writeInt(this.mMemcMode);
            dest.writeInt(this.mMemcInterpolationMode);
            dest.writeInt(this.mAISRMode);
            dest.writeInt(this.mCSITxMode);
            dest.writeInt(this.mSRMode);
            dest.writeInt(this.mCCEMode);
            dest.writeInt(this.mColorEn);
            dest.writeInt(this.mColorLiteEn);
            dest.writeInt(this.mUIWhiteBalanceEn);
            dest.writeInt(this.mMixerWhiteBalanceEn);
            dest.writeInt(this.mLUT3DMode);
            dest.writeInt(this.mSDR2HDRMode);
            dest.writeInt(this.mPCCMode);
            dest.writeInt(this.mColorMode);
            dest.writeInt(this.mTx0Framerate);
        }
    }

    public static class ColorInfo implements Parcelable {
        public static final Parcelable.Creator<ColorInfo> CREATOR = new Parcelable.Creator<ColorInfo>() { // from class: com.novatek.visdisplay.VisdisplaySetting.ColorInfo.1
            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public ColorInfo createFromParcel(Parcel source) {
                return new ColorInfo(source);
            }

            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public ColorInfo[] newArray(int size) {
                return new ColorInfo[size];
            }
        };
        public int mBrightness;
        public int mContrast;
        public int mEnable;
        public int mSaturation;
        public int mSkinData_HH;
        public int mSkinData_HS;

        public ColorInfo(int Enable, int Brightness, int Saturation, int Contrast, int SkinData_HH, int SkinData_HS) {
            this.mEnable = Enable;
            this.mBrightness = Brightness;
            this.mSaturation = Saturation;
            this.mContrast = Contrast;
            this.mSkinData_HH = SkinData_HH;
            this.mSkinData_HS = SkinData_HS;
        }

        public int getEnable() {
            return this.mEnable;
        }

        public int getBrightness() {
            return this.mBrightness;
        }

        public int getSaturation() {
            return this.mSaturation;
        }

        public int getContrast() {
            return this.mContrast;
        }

        public int getSkinData_HH() {
            return this.mSkinData_HH;
        }

        public int getSkinData_HS() {
            return this.mSkinData_HS;
        }

        public ColorInfo() {
            this.mEnable = 1;
            this.mBrightness = 0;
            this.mSaturation = 0;
            this.mContrast = 0;
            this.mSkinData_HH = 0;
            this.mSkinData_HS = 0;
        }

        public ColorInfo(Parcel in) {
            this.mEnable = in.readInt();
            this.mBrightness = in.readInt();
            this.mSaturation = in.readInt();
            this.mContrast = in.readInt();
            this.mSkinData_HH = in.readInt();
            this.mSkinData_HS = in.readInt();
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }

        @Override // android.os.Parcelable
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(this.mEnable);
            dest.writeInt(this.mBrightness);
            dest.writeInt(this.mSaturation);
            dest.writeInt(this.mContrast);
            dest.writeInt(this.mSkinData_HH);
            dest.writeInt(this.mSkinData_HS);
        }
    }

    public static class WhiteBalanceInfo implements Parcelable {
        public static final Parcelable.Creator<WhiteBalanceInfo> CREATOR = new Parcelable.Creator<WhiteBalanceInfo>() { // from class: com.novatek.visdisplay.VisdisplaySetting.WhiteBalanceInfo.1
            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public WhiteBalanceInfo createFromParcel(Parcel source) {
                return new WhiteBalanceInfo(source);
            }

            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public WhiteBalanceInfo[] newArray(int size) {
                return new WhiteBalanceInfo[size];
            }
        };
        public int mBGain;
        public int mBOffset;
        public int mEnable;
        public int mGGain;
        public int mGOffset;
        public int mRGain;
        public int mROffset;
        public int mWhiteBalanceBlock;

        public WhiteBalanceInfo(int Enable, int RGain, int BGain, int GGain, int ROffset, int BOffset, int GOffset) {
            this.mEnable = Enable;
            this.mRGain = RGain;
            this.mBGain = BGain;
            this.mGGain = GGain;
            this.mROffset = ROffset;
            this.mBOffset = BOffset;
            this.mGOffset = GOffset;
        }

        public WhiteBalanceInfo(int Enable, int RGain, int BGain, int GGain, int ROffset, int BOffset, int GOffset, int enWhiteBalanceBlock) {
            this.mEnable = Enable;
            this.mRGain = RGain;
            this.mBGain = BGain;
            this.mGGain = GGain;
            this.mROffset = ROffset;
            this.mBOffset = BOffset;
            this.mGOffset = GOffset;
            this.mWhiteBalanceBlock = enWhiteBalanceBlock;
        }

        public int getEnable() {
            return this.mEnable;
        }

        public int getRGain() {
            return this.mRGain;
        }

        public int getBGain() {
            return this.mBGain;
        }

        public int getGGain() {
            return this.mGGain;
        }

        public int getROffset() {
            return this.mROffset;
        }

        public int getBOffset() {
            return this.mBOffset;
        }

        public int getGOffset() {
            return this.mGOffset;
        }

        public WhiteBalanceInfo() {
            this.mEnable = 1;
            this.mRGain = 0;
            this.mBGain = 0;
            this.mGGain = 0;
            this.mROffset = 0;
            this.mBOffset = 0;
            this.mGOffset = 0;
            this.mWhiteBalanceBlock = 60993;
        }

        public WhiteBalanceInfo(Parcel in) {
            this.mEnable = in.readInt();
            this.mRGain = in.readInt();
            this.mBGain = in.readInt();
            this.mGGain = in.readInt();
            this.mROffset = in.readInt();
            this.mBOffset = in.readInt();
            this.mGOffset = in.readInt();
            this.mWhiteBalanceBlock = in.readInt();
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }

        @Override // android.os.Parcelable
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(this.mEnable);
            dest.writeInt(this.mRGain);
            dest.writeInt(this.mBGain);
            dest.writeInt(this.mGGain);
            dest.writeInt(this.mROffset);
            dest.writeInt(this.mBOffset);
            dest.writeInt(this.mGOffset);
            dest.writeInt(this.mWhiteBalanceBlock);
        }
    }

    public static class FactoryModeReturnInfo implements Parcelable {
        public static final Parcelable.Creator<FactoryModeReturnInfo> CREATOR = new Parcelable.Creator<FactoryModeReturnInfo>() { // from class: com.novatek.visdisplay.VisdisplaySetting.FactoryModeReturnInfo.1
            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public FactoryModeReturnInfo createFromParcel(Parcel source) {
                return new FactoryModeReturnInfo(source);
            }

            /* JADX WARN: Can't rename method to resolve collision */
            @Override // android.os.Parcelable.Creator
            public FactoryModeReturnInfo[] newArray(int size) {
                return new FactoryModeReturnInfo[size];
            }
        };
        public int mDSI0_CRC0;
        public int mDSI0_CRC1;
        public int mDSI1_CRC0;
        public int mDSI1_CRC1;
        public int mIC_CRC;
        public int mSPI;
        public int mTestMode;

        public FactoryModeReturnInfo() {
            this.mTestMode = 0;
            this.mSPI = 0;
            this.mDSI0_CRC0 = 0;
            this.mDSI0_CRC1 = 0;
            this.mDSI1_CRC0 = 0;
            this.mDSI1_CRC1 = 0;
            this.mIC_CRC = 0;
        }

        public int getTestMode() {
            return this.mTestMode;
        }

        public int getSPI() {
            return this.mSPI;
        }

        public int getDSI0_CRC0() {
            return this.mDSI0_CRC0;
        }

        public int getDSI0_CRC1() {
            return this.mDSI0_CRC1;
        }

        public int getDSI1_CRC0() {
            return this.mDSI1_CRC0;
        }

        public int getDSI1_CRC1() {
            return this.mDSI1_CRC1;
        }

        public int getIC_CRC() {
            return this.mIC_CRC;
        }

        public void setTestMode(int value) {
            this.mTestMode = value;
        }

        public void setSPI(int value) {
            this.mSPI = value;
        }

        public void setDSI0_CRC0(int value) {
            this.mDSI0_CRC0 = value;
        }

        public void setDSI0_CRC1(int value) {
            this.mDSI0_CRC1 = value;
        }

        public void setDSI1_CRC0(int value) {
            this.mDSI1_CRC0 = value;
        }

        public void setDSI1_CRC1(int value) {
            this.mDSI1_CRC1 = value;
        }

        public void setIC_CRC(int value) {
            this.mIC_CRC = value;
        }

        public void showFactoryModeReturnInfo() {
            Log.i(VisdisplaySetting.TAG, "showFactoryModeReturnInfo: mTestMode: (" + Integer.toHexString(this.mTestMode) + ") mSPI (" + Integer.toHexString(this.mSPI) + ") mDSI0_CRC0 (" + Integer.toHexString(this.mDSI0_CRC0) + ") mDSI0_CRC1 (" + Integer.toHexString(this.mDSI0_CRC1) + ") mDSI1_CRC0 (" + Integer.toHexString(this.mDSI1_CRC0) + ") mDSI1_CRC1 (" + Integer.toHexString(this.mDSI1_CRC1) + ") mIC_CRC (" + Integer.toHexString(this.mIC_CRC) + ")");
        }

        public FactoryModeReturnInfo(Parcel in) {
            this.mTestMode = in.readInt();
            this.mSPI = in.readInt();
            this.mDSI0_CRC0 = in.readInt();
            this.mDSI0_CRC1 = in.readInt();
            this.mDSI1_CRC0 = in.readInt();
            this.mDSI1_CRC1 = in.readInt();
            this.mIC_CRC = in.readInt();
        }

        @Override // android.os.Parcelable
        public int describeContents() {
            return 0;
        }

        @Override // android.os.Parcelable
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(this.mTestMode);
            dest.writeInt(this.mSPI);
            dest.writeInt(this.mDSI0_CRC0);
            dest.writeInt(this.mDSI0_CRC1);
            dest.writeInt(this.mDSI1_CRC0);
            dest.writeInt(this.mDSI1_CRC1);
            dest.writeInt(this.mIC_CRC);
        }
    }

    public VisdisplaySetting() {
        this.mContext = null;
        this.mDisplayMetrics = new DisplayMetrics();
        this.mCallbackId = -1;
        this.clientImp = new HalClient(this);
        this.mSurfaceFlinger = null;
        Log.i(TAG, "VisdisplaySetting construct");
        this.mRef = new WeakReference<>(this);
        this.mUsecaseInfo = new UsecaseInfo();
    }

    public VisdisplaySetting(String strCaller) {
        this.mContext = null;
        this.mDisplayMetrics = new DisplayMetrics();
        this.mCallbackId = -1;
        this.clientImp = new HalClient(this);
        this.mSurfaceFlinger = null;
        Log.i(TAG, "VisdisplaySetting construct (" + strCaller + ")");
        mStrCaller = strCaller;
        this.mRef = new WeakReference<>(this);
        this.mUsecaseInfo = new UsecaseInfo();
    }

    public VisdisplaySetting(Context inContext) {
        this.mContext = null;
        this.mDisplayMetrics = new DisplayMetrics();
        this.mCallbackId = -1;
        this.clientImp = new HalClient(this);
        this.mSurfaceFlinger = null;
        Log.i(TAG, "VisdisplaySetting construct with Context");
        this.mContext = inContext;
        this.mRef = new WeakReference<>(this);
        this.mUsecaseInfo = new UsecaseInfo();
    }

    public void release() {
        Log.i(TAG, "VisdisplaySetting release");
        this.mRef = null;
        native_release();
        this.mUsecaseInfo = null;
    }

    public void setOnEventListener(OnEventListener listener) {
        if (listener != null) {
            Log.i(TAG, "enableListener listener");
            this.clientImp.setOnEventListenerImp(true);
        } else {
            Log.i(TAG, "disableListener listener");
            this.clientImp.setOnEventListenerImp(false);
        }
        this.mListerner = listener;
        Log.i(TAG, "mCallbackId = " + this.mCallbackId);
    }

    private static void postEventFromNative(Object tv_ref, int what, int arg1, int arg2, String arg3, Object obj) {
        Log.i(TAG, "postEventFromNative: what: " + Integer.toHexString(what) + " arg1: " + arg1 + " arg2 " + arg2 + " arg3: (" + arg3 + ")");
        VisdisplaySetting tv = (VisdisplaySetting) ((WeakReference) tv_ref).get();
        if (tv == null) {
            Log.i(TAG, "postEventFromNative: what: " + what + " **(tv == null)**");
        } else if (tv.mListerner != null) {
            tv.mListerner.onEvent(tv, what, arg1, arg2, arg3);
        } else {
            Log.i(TAG, "postEventFromNative: what: " + what + " **(tv.mListerner == null)**");
        }
    }

    public int invoke(Parcel request, Parcel reply) {
        Log.i(TAG, "invoke before native_invoke");
        int retcode = native_invoke(request, reply);
        Log.i(TAG, "invoke after native_invoke with retcode " + Integer.toHexString(retcode));
        reply.setDataPosition(0);
        if (retcode != 0) {
            Log.e(TAG, "invoke return fail w/ retcode " + Integer.toHexString(retcode));
        }
        return retcode;
    }

    public int enableDebug(int Enable) {
        return this.clientImp.setEnableDebugImp(Enable);
    }

    public int setMEMC_Interpolation(int enInterpolationMode) {
        return this.clientImp.setMEMC_InterpolationImp(enInterpolationMode);
    }

    public int setColorLite(ColorInfo ColorLiteInfor) {
        return this.clientImp.setColorLiteImp(ColorLiteInfor);
    }

    public int setCCE(int enCCEMode) {
        return this.clientImp.setCCEImp(enCCEMode);
    }

    public int setNR_ISO(int NRIso) {
        Log.i(TAG, "setNR_ISO start(" + mStrCaller + ")");
        return this.clientImp.setNR_ISOImp(NRIso);
    }

    public int setBIST(int InvokeID, int param1, int param2, int param3, int param4, int param5, int param6, int param7, int param8, int param9, int param10) {
        Log.i(TAG, "setBIST start(" + mStrCaller + ")");
        return this.clientImp.setBISTImp(InvokeID, param1, param2, param3, param4, param5, param6, param7, param8, param9, param10);
    }

    public int powerHW(int Enable) {
        Log.i(TAG, "enableHWPower Enable is " + Enable);
        return this.clientImp.powerHWImp(Enable);
    }

    public int setLUT3D(int LUT3DMode) {
        Log.i(TAG, "setLUT3D start(" + mStrCaller + ")");
        return this.clientImp.setLUT3DImp(LUT3DMode);
    }

    public int sendLUT3D9Data() {
        Log.i(TAG, "set3DLUT9x9 start");
        return this.clientImp.setLUT3D9DataImp();
    }

    public int setUIAlphaThreshold(int UIAlphaThresholdValue, int UIAlphaThresholdRatio) {
        Log.i(TAG, "setUIAlphaThreshold start(" + mStrCaller + ")");
        return this.clientImp.setUIAlphaThresholdImp(UIAlphaThresholdValue, UIAlphaThresholdRatio);
    }

    public int setPCC(int PCCMode) {
        Log.i(TAG, "setPCC start(" + mStrCaller + ")");
        return this.clientImp.setPCCImp(PCCMode);
    }

    public int setDSIClock(int DSIClockMode) {
        Log.i(TAG, "setDSIClock start(" + mStrCaller + ")");
        return this.clientImp.setDSIClockImp(DSIClockMode);
    }

    public int setLogOut(int Enable) {
        Log.i(TAG, "setLogOut Enable is " + Enable);
        return this.clientImp.setLogOutImp(Enable);
    }

    public int getASICCameraCaseMixerReady() {
        Log.i(TAG, "getASICCameraCaseMixerReady start(" + mStrCaller + ")");
        return this.clientImp.getASICCameraCaseMixerReadyImp();
    }

    public int setSRGainDisplay(int SRGainDisplay) {
        Log.i(TAG, "setSRGainDisplay start(" + mStrCaller + ")");
        return this.clientImp.setSRGainDisplayImp(SRGainDisplay);
    }

    public int getPowerStatus() {
        Log.i(TAG, "getPowerStatus start(" + mStrCaller + ")");
        return this.clientImp.getPowerStatusImp();
    }

    public int getSenceMode(String strCommand) {
        int ret = this.clientImp.getSceneModeImp(strCommand);
        if (ret == -1) {
            mSetUsecaseFailCount++;
            Log.i(TAG, "mSetUsecaseFailCount+1 in getSenceMode");
        } else {
            mSetUsecaseFailCount = 0;
        }
        return ret;
    }

    public int setParamters(String strCommand) {
        int ret = this.clientImp.setParametersImp(strCommand);
        Log.i(TAG, "setParamters: ret (" + Integer.toHexString(ret) + ")");
        if (ret != 0) {
            mSetUsecaseFailCount++;
            Log.i(TAG, "mSetUsecaseFailCount+1 in setParamters");
        } else {
            mSetUsecaseFailCount = 0;
        }
        return ret;
    }

    public int setUseCase(UsecaseInfo usecaseInfo) {
        int ret = this.clientImp.setUseCaseImp(usecaseInfo);
        if (ret != 0) {
            mSetUsecaseFailCount++;
            Log.i(TAG, "mSetUsecaseFailCount+1 in setUseCase");
        } else {
            mSetUsecaseFailCount = 0;
        }
        return ret;
    }

    public int setNR(int NRMode) {
        Log.i(TAG, "setNR start(" + mStrCaller + ")");
        return this.clientImp.setNRImp(NRMode);
    }

    public int setMEMC(int MEMCMode) {
        Log.i(TAG, "setMEMC start(" + mStrCaller + ")");
        return this.clientImp.setMEMCImp(MEMCMode);
    }

    public int setSDR2HDR(int SDR2HDRMode) {
        Log.i(TAG, "setSDR2HDR start(" + mStrCaller + ")");
        return this.clientImp.setSDR2HDRImp(SDR2HDRMode);
    }

    public ASICInfo getASICInfo() {
        Log.i(TAG, "getASICInfo start(" + mStrCaller + ")");
        return this.clientImp.getASICInfoImp();
    }

    public int setColor(ColorInfo colorInfor) {
        Log.i(TAG, "setColor start(" + mStrCaller + ")");
        return this.clientImp.setColorImp(colorInfor);
    }

    public int setWhiteBalance(WhiteBalanceInfo WhiteBalanceInfor) {
        Log.i(TAG, "setWhiteBalance start(" + mStrCaller + ")");
        return this.clientImp.setWhiteBalanceImp(WhiteBalanceInfor);
    }

    public int getMemcMode() {
        Log.i(TAG, "getMemcMode start(" + mStrCaller + ")");
        return this.clientImp.getMemcModeImp();
    }

    public int getPassthroughStatus() {
        Log.i(TAG, "getPassthroughStatus start(" + mStrCaller + ")");
        return this.clientImp.getPassthroughStatusImp();
    }

    public int getSDR2HDRMode() {
        Log.i(TAG, "(no implement)getSDR2HDRMode start(" + mStrCaller + ")");
        return 0;
    }

    public int getUsecaseID() {
        return this.clientImp.getUsecaseIDImp();
    }

    public int getMEMCFPS() {
        return this.clientImp.getMEMCFPSImp();
    }

    public int getTE() {
        return this.clientImp.getTEImp();
    }

    public int setColorHue(int colorHue) {
        Log.i(TAG, "setColorHue start(" + mStrCaller + ")");
        return this.clientImp.setColorHueImp(colorHue);
    }

    public int setLightPlus(int enHdrLightPlusMode, int enSdrNitsMaxCurrent, int enHdrNitsMaxTarget, int enSdr2HdrThreshold, int enHdrThreshold) {
        Log.i(TAG, "setLightPlus start");
        return this.clientImp.setLightPlusImp(enHdrLightPlusMode, enSdrNitsMaxCurrent, enHdrNitsMaxTarget, enSdr2HdrThreshold, enHdrThreshold);
    }

    public int enableLightPlus(int enable) {
        Log.i(TAG, "enableLightPlus start");
        return this.clientImp.enableLightPlusImp(enable);
    }

    public int setAISR(int AISRMode) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        Log.i(TAG, "setAISR start(" + mStrCaller + ")");
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(5);
            request.writeString("IE");
            request.writeInt(AISRMode);
            int ret = invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setPassThroughMode(int mode) {
        return this.clientImp.setPassThroughModeImp(mode);
    }

    public int setFramework(FrameworkInfo FrameworkInfor) throws RemoteException {
        int ret = -1;
        Log.i(TAG, "setFramework start(" + mStrCaller + ")");
        String BBK_PRODUCT_MODEL = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unknown");
        Log.i(TAG, "Get BBK_PRODUCT_MODEL (" + BBK_PRODUCT_MODEL + ") ");
        if (BBK_PRODUCT_MODEL != null && (BBK_PRODUCT_MODEL.contains("TD2103") || BBK_PRODUCT_MODEL.contains("PD2183") || BBK_PRODUCT_MODEL.contains("PD2183F_EX") || BBK_PRODUCT_MODEL.contains("PD2186") || BBK_PRODUCT_MODEL.contains("PD2302"))) {
            Log.i(TAG, "MODEL: (" + BBK_PRODUCT_MODEL + ") is not support setFramework feature..");
            return 0;
        }
        if (FrameworkInfor.getUsecaseID() == 61102 || FrameworkInfor.getUsecaseID() == 61103) {
            Log.i(TAG, "usecase is 2-Pass or ISP-Standby, skip set framework");
            return 0;
        }
        try {
            FrameworkInfor.showFrameworkInfo();
            IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
            if (flinger != null) {
                Parcel request = Parcel.obtain();
                Parcel reply = Parcel.obtain();
                request.writeInterfaceToken("android.ui.ISurfaceComposer");
                request.writeInt(FrameworkInfor.getUsecaseID());
                request.writeString(FrameworkInfor.getWhiteList());
                request.writeInt(FrameworkInfor.getFramerateThreshold());
                request.writeInt(FrameworkInfor.getResolutionThreshold());
                request.writeInt(FrameworkInfor.getRx1Resolution());
                request.writeInt(FrameworkInfor.getRepeatUIMode());
                request.writeInt(FrameworkInfor.getDestX());
                request.writeInt(FrameworkInfor.getDestY());
                request.writeInt(FrameworkInfor.getDestW());
                request.writeInt(FrameworkInfor.getDestH());
                request.writeInt(FrameworkInfor.getTx1Resolution());
                request.writeInt(FrameworkInfor.getOSDBit());
                request.writeInt(FrameworkInfor.getDisplayMode());
                flinger.transact(72325, request, reply, 0);
                reply.readInt();
                request.recycle();
                reply.recycle();
                ret = 0;
            }
            if (ret != 0) {
                mSetUsecaseFailCount++;
            } else {
                mSetUsecaseFailCount = 0;
            }
        } catch (RemoteException e) {
            Log.i(TAG, "setFramework catch exception");
        }
        return ret;
    }

    public int getPageClipCount() {
        boolean success;
        if (this.mSurfaceFlinger == null) {
            this.mSurfaceFlinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        }
        if (this.mSurfaceFlinger == null) {
            Log.e(TAG, "getPageClipCount SF null!");
            return 0;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        int pageFlipCnt = 0;
        try {
            try {
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeInt(0);
                success = this.mSurfaceFlinger.transact(CommandConstants.CMD_HIDL_ALBUM_AUTH, data, reply, 0);
                pageFlipCnt = reply.readInt();
            } catch (RemoteException | SecurityException e) {
                Log.e(TAG, "transact failed:", e);
                success = false;
            }
            if (success) {
                return pageFlipCnt;
            }
            return 0;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    public int getPageClipCount(int caseId) {
        boolean success;
        if (this.mSurfaceFlinger == null) {
            this.mSurfaceFlinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        }
        if (this.mSurfaceFlinger == null) {
            Log.e(TAG, "getPageClipCount SF null!");
            return 0;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        int pageFlipCnt = 0;
        try {
            try {
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeInt(0);
                success = this.mSurfaceFlinger.transact(caseId, data, reply, 0);
                pageFlipCnt = reply.readInt();
            } catch (RemoteException | SecurityException e) {
                Log.e(TAG, "transact failed:", e);
                success = false;
            }
            if (success) {
                return pageFlipCnt;
            }
            return 0;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    public int rePaint() throws RemoteException {
        boolean success;
        Log.i(TAG, "rePaint start");
        if (this.mSurfaceFlinger == null) {
            this.mSurfaceFlinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        }
        if (this.mSurfaceFlinger == null) {
            Log.e(TAG, "rePaint SF null!");
            return 0;
        }
        Parcel data = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeInt(0);
                success = this.mSurfaceFlinger.transact(1023, data, null, 0);
            } catch (RemoteException | SecurityException e) {
                Log.e(TAG, "rePaint transact failed:", e);
                success = false;
            }
            if (!success) {
                Log.i(TAG, "rePaint fail");
                return 0;
            }
            Log.i(TAG, "rePaint success");
            return 1;
        } finally {
            data.recycle();
        }
    }

    public int BIST_TriggerEvent(int EventLayer) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            if (EventLayer == 0) {
                request.writeInt(INVOKE_ID_BIST_EVENT_HAL);
            } else {
                request.writeInt(INVOKE_ID_BIST_EVENT_ASIC);
            }
            request.writeString("IIIIIE");
            request.writeInt(1);
            request.writeInt(3);
            request.writeInt(5);
            request.writeInt(1);
            request.writeInt(33333);
            invoke(request, reply);
            int ret = reply.readInt();
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setMEMCMetadata_VideoLocation(int StartX, int StartY, int EndX, int EndY) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(15);
            request.writeString("IIIIE");
            request.writeInt(StartX);
            request.writeInt(StartY);
            request.writeInt(EndX);
            request.writeInt(EndY);
            int ret = invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setMEMCMetadata_APKID(int APK_ID) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(16);
            request.writeString("IE");
            request.writeInt(APK_ID);
            int ret = invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setMEMCMetadata_UIonTop(int isUIOnTop) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(17);
            request.writeString("IE");
            request.writeInt(isUIOnTop);
            int ret = invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int setMEMCMetadata_GroupFlag(int Group1_Flag, int Group2_Flag, int Group3_Flag) {
        Parcel request = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            request.writeInterfaceToken(IVISDISPLAY_SERVICE);
            request.writeInt(18);
            request.writeString("IIIE");
            request.writeInt(Group1_Flag);
            request.writeInt(Group2_Flag);
            request.writeInt(Group3_Flag);
            int ret = invoke(request, reply);
            return ret;
        } finally {
            request.recycle();
            reply.recycle();
        }
    }

    public int resetHW() {
        Log.i(TAG, "resetHW start(" + mStrCaller + ")");
        return this.clientImp.resetHWImp();
    }

    public int enableWatchdog(int Enable) {
        Log.i(TAG, "enableWatchdog -> do invoke w/ Enable is " + Enable);
        int ret = this.clientImp.enableWatchdogImp(Enable);
        if (ret != 0) {
            mSetUsecaseFailCount++;
            Log.i(TAG, "mSetUsecaseFailCount+1 in enableWatchdog");
        } else {
            mSetUsecaseFailCount = 0;
        }
        return ret;
    }

    public int setSR(int SRMode) {
        Log.i(TAG, "setSR start(" + mStrCaller + ")");
        return this.clientImp.setSRImp(SRMode);
    }

    /* JADX WARN: Removed duplicated region for block: B:204:0x0603 A[Catch: all -> 0x08b2, TryCatch #2 {all -> 0x08b2, blocks: (B:7:0x00c1, B:9:0x00c9, B:11:0x00d1, B:14:0x00de, B:232:0x070c, B:234:0x0710, B:303:0x08e6, B:305:0x08f9, B:457:0x0e58, B:459:0x0e60, B:461:0x0e68, B:463:0x0e70, B:465:0x0e78, B:467:0x0e80, B:469:0x0e88, B:471:0x0e90, B:473:0x0e98, B:475:0x0ea0, B:477:0x0ea8, B:479:0x0eb0, B:481:0x0eb8, B:483:0x0ec0, B:485:0x0ec6, B:487:0x0ece, B:489:0x0ed6, B:491:0x0ede, B:493:0x0ee4, B:495:0x0eea, B:497:0x0ef2, B:499:0x0efa, B:501:0x0f00, B:503:0x0f06, B:505:0x0f0c, B:507:0x0f14, B:509:0x0f1a, B:511:0x0f20, B:513:0x0f28, B:515:0x0f30, B:517:0x0f38, B:519:0x0f40, B:522:0x0f4a, B:524:0x0f50, B:527:0x0f58, B:529:0x0f60, B:531:0x0f68, B:534:0x0f71, B:536:0x0f79, B:539:0x0f82, B:541:0x0f8a, B:544:0x0f93, B:545:0x0fbd, B:546:0x0fc3, B:547:0x0fc9, B:548:0x0fcf, B:549:0x0fd5, B:306:0x0958, B:308:0x095e, B:310:0x0966, B:312:0x0970, B:314:0x097a, B:456:0x0e04, B:317:0x0990, B:319:0x0998, B:321:0x09a0, B:323:0x09a8, B:325:0x09b0, B:327:0x09b8, B:329:0x09c0, B:331:0x09c8, B:333:0x09d0, B:335:0x09da, B:337:0x09e4, B:339:0x09ec, B:341:0x09f4, B:438:0x0d5c, B:440:0x0d67, B:442:0x0d6d, B:444:0x0d75, B:447:0x0d82, B:449:0x0ddb, B:344:0x0a04, B:346:0x0a0e, B:348:0x0a16, B:350:0x0a1e, B:432:0x0ceb, B:353:0x0a2a, B:355:0x0a32, B:357:0x0a3a, B:359:0x0a42, B:430:0x0c93, B:362:0x0a4e, B:364:0x0a56, B:365:0x0aad, B:367:0x0ab5, B:369:0x0abb, B:371:0x0ac3, B:373:0x0ac9, B:375:0x0acf, B:377:0x0ad5, B:379:0x0add, B:381:0x0ae3, B:383:0x0ae9, B:385:0x0af1, B:387:0x0af9, B:389:0x0b01, B:391:0x0b09, B:393:0x0b11, B:428:0x0c3b, B:396:0x0b1d, B:398:0x0b25, B:426:0x0be3, B:401:0x0b31, B:403:0x0b39, B:405:0x0b43, B:407:0x0b4d, B:414:0x0bbb, B:424:0x0bdb, B:410:0x0b5a, B:554:0x100d, B:556:0x101e, B:558:0x1024, B:560:0x102a, B:563:0x1032, B:565:0x1038, B:567:0x103e, B:569:0x1044, B:572:0x104b, B:585:0x10bf, B:587:0x10c7, B:589:0x10cf, B:591:0x10d7, B:593:0x10df, B:595:0x10e7, B:597:0x10ef, B:599:0x10f7, B:601:0x10ff, B:603:0x1107, B:605:0x110f, B:607:0x1117, B:609:0x111f, B:611:0x1127, B:613:0x112f, B:615:0x1135, B:617:0x113b, B:619:0x1141, B:621:0x1147, B:623:0x114f, B:625:0x1157, B:627:0x115d, B:629:0x1163, B:631:0x1169, B:633:0x1171, B:635:0x1179, B:637:0x117f, B:639:0x1187, B:642:0x1190, B:643:0x11ba, B:583:0x10b4, B:584:0x10b9, B:648:0x11d6, B:650:0x11e7, B:652:0x11ed, B:654:0x11f3, B:656:0x11f9, B:658:0x11ff, B:660:0x1205, B:662:0x120b, B:665:0x1212, B:667:0x1266, B:669:0x126e, B:671:0x1276, B:673:0x127e, B:675:0x1286, B:677:0x128e, B:679:0x1296, B:681:0x129e, B:683:0x12a6, B:685:0x12ae, B:687:0x12b6, B:689:0x12be, B:691:0x12c6, B:693:0x12ce, B:695:0x12d6, B:697:0x12e0, B:699:0x12e8, B:701:0x12ee, B:703:0x12f4, B:705:0x12fc, B:707:0x1304, B:709:0x130c, B:711:0x1316, B:713:0x131c, B:715:0x1322, B:717:0x132a, B:719:0x1332, B:721:0x1338, B:723:0x1340, B:725:0x1346, B:727:0x134c, B:729:0x1354, B:766:0x1403, B:732:0x135e, B:734:0x1366, B:736:0x136c, B:738:0x1372, B:740:0x1378, B:742:0x137e, B:744:0x1386, B:746:0x138c, B:748:0x1392, B:750:0x139a, B:752:0x13a2, B:754:0x13aa, B:756:0x13b2, B:758:0x13ba, B:761:0x13c3, B:762:0x13ed, B:666:0x1260, B:235:0x0720, B:237:0x0728, B:238:0x073a, B:240:0x074e, B:242:0x075f, B:246:0x078f, B:268:0x0821, B:270:0x0835, B:272:0x083b, B:274:0x0841, B:276:0x0847, B:278:0x084d, B:280:0x0853, B:282:0x0859, B:284:0x085f, B:286:0x0865, B:291:0x0888, B:293:0x0892, B:290:0x0875, B:251:0x07ab, B:256:0x07c6, B:261:0x07e1, B:266:0x07fc, B:267:0x080f, B:241:0x0757, B:81:0x01e1, B:83:0x01e5, B:84:0x020c, B:86:0x0218, B:87:0x0236, B:89:0x024e, B:91:0x0268, B:95:0x029a, B:100:0x02ba, B:101:0x02d2, B:90:0x025e, B:103:0x02f3, B:105:0x0309, B:106:0x0322, B:108:0x032a, B:110:0x0332, B:112:0x033a, B:114:0x0342, B:116:0x034a, B:118:0x0352, B:120:0x035a, B:122:0x0362, B:124:0x036a, B:126:0x0372, B:128:0x037a, B:130:0x0382, B:132:0x038a, B:134:0x0394, B:136:0x039e, B:138:0x03a6, B:140:0x03ae, B:202:0x05ff, B:204:0x0603, B:205:0x0613, B:207:0x061b, B:208:0x062d, B:210:0x0641, B:212:0x0652, B:216:0x0682, B:221:0x06a1, B:226:0x06c0, B:227:0x06d7, B:211:0x064a, B:143:0x03c2, B:145:0x03ca, B:147:0x03ce, B:148:0x03ec, B:150:0x03f4, B:151:0x0412, B:153:0x042a, B:155:0x0444, B:159:0x0474, B:164:0x0491, B:165:0x04a6, B:154:0x043a, B:167:0x04c4, B:169:0x04d2, B:174:0x04e9, B:176:0x04ed, B:177:0x0504, B:179:0x050c, B:180:0x0524, B:182:0x053a, B:184:0x0559, B:188:0x0589, B:193:0x05ab, B:194:0x05c5, B:183:0x054a), top: B:812:0x00c1 }] */
    /* JADX WARN: Removed duplicated region for block: B:205:0x0613 A[Catch: all -> 0x08b2, TryCatch #2 {all -> 0x08b2, blocks: (B:7:0x00c1, B:9:0x00c9, B:11:0x00d1, B:14:0x00de, B:232:0x070c, B:234:0x0710, B:303:0x08e6, B:305:0x08f9, B:457:0x0e58, B:459:0x0e60, B:461:0x0e68, B:463:0x0e70, B:465:0x0e78, B:467:0x0e80, B:469:0x0e88, B:471:0x0e90, B:473:0x0e98, B:475:0x0ea0, B:477:0x0ea8, B:479:0x0eb0, B:481:0x0eb8, B:483:0x0ec0, B:485:0x0ec6, B:487:0x0ece, B:489:0x0ed6, B:491:0x0ede, B:493:0x0ee4, B:495:0x0eea, B:497:0x0ef2, B:499:0x0efa, B:501:0x0f00, B:503:0x0f06, B:505:0x0f0c, B:507:0x0f14, B:509:0x0f1a, B:511:0x0f20, B:513:0x0f28, B:515:0x0f30, B:517:0x0f38, B:519:0x0f40, B:522:0x0f4a, B:524:0x0f50, B:527:0x0f58, B:529:0x0f60, B:531:0x0f68, B:534:0x0f71, B:536:0x0f79, B:539:0x0f82, B:541:0x0f8a, B:544:0x0f93, B:545:0x0fbd, B:546:0x0fc3, B:547:0x0fc9, B:548:0x0fcf, B:549:0x0fd5, B:306:0x0958, B:308:0x095e, B:310:0x0966, B:312:0x0970, B:314:0x097a, B:456:0x0e04, B:317:0x0990, B:319:0x0998, B:321:0x09a0, B:323:0x09a8, B:325:0x09b0, B:327:0x09b8, B:329:0x09c0, B:331:0x09c8, B:333:0x09d0, B:335:0x09da, B:337:0x09e4, B:339:0x09ec, B:341:0x09f4, B:438:0x0d5c, B:440:0x0d67, B:442:0x0d6d, B:444:0x0d75, B:447:0x0d82, B:449:0x0ddb, B:344:0x0a04, B:346:0x0a0e, B:348:0x0a16, B:350:0x0a1e, B:432:0x0ceb, B:353:0x0a2a, B:355:0x0a32, B:357:0x0a3a, B:359:0x0a42, B:430:0x0c93, B:362:0x0a4e, B:364:0x0a56, B:365:0x0aad, B:367:0x0ab5, B:369:0x0abb, B:371:0x0ac3, B:373:0x0ac9, B:375:0x0acf, B:377:0x0ad5, B:379:0x0add, B:381:0x0ae3, B:383:0x0ae9, B:385:0x0af1, B:387:0x0af9, B:389:0x0b01, B:391:0x0b09, B:393:0x0b11, B:428:0x0c3b, B:396:0x0b1d, B:398:0x0b25, B:426:0x0be3, B:401:0x0b31, B:403:0x0b39, B:405:0x0b43, B:407:0x0b4d, B:414:0x0bbb, B:424:0x0bdb, B:410:0x0b5a, B:554:0x100d, B:556:0x101e, B:558:0x1024, B:560:0x102a, B:563:0x1032, B:565:0x1038, B:567:0x103e, B:569:0x1044, B:572:0x104b, B:585:0x10bf, B:587:0x10c7, B:589:0x10cf, B:591:0x10d7, B:593:0x10df, B:595:0x10e7, B:597:0x10ef, B:599:0x10f7, B:601:0x10ff, B:603:0x1107, B:605:0x110f, B:607:0x1117, B:609:0x111f, B:611:0x1127, B:613:0x112f, B:615:0x1135, B:617:0x113b, B:619:0x1141, B:621:0x1147, B:623:0x114f, B:625:0x1157, B:627:0x115d, B:629:0x1163, B:631:0x1169, B:633:0x1171, B:635:0x1179, B:637:0x117f, B:639:0x1187, B:642:0x1190, B:643:0x11ba, B:583:0x10b4, B:584:0x10b9, B:648:0x11d6, B:650:0x11e7, B:652:0x11ed, B:654:0x11f3, B:656:0x11f9, B:658:0x11ff, B:660:0x1205, B:662:0x120b, B:665:0x1212, B:667:0x1266, B:669:0x126e, B:671:0x1276, B:673:0x127e, B:675:0x1286, B:677:0x128e, B:679:0x1296, B:681:0x129e, B:683:0x12a6, B:685:0x12ae, B:687:0x12b6, B:689:0x12be, B:691:0x12c6, B:693:0x12ce, B:695:0x12d6, B:697:0x12e0, B:699:0x12e8, B:701:0x12ee, B:703:0x12f4, B:705:0x12fc, B:707:0x1304, B:709:0x130c, B:711:0x1316, B:713:0x131c, B:715:0x1322, B:717:0x132a, B:719:0x1332, B:721:0x1338, B:723:0x1340, B:725:0x1346, B:727:0x134c, B:729:0x1354, B:766:0x1403, B:732:0x135e, B:734:0x1366, B:736:0x136c, B:738:0x1372, B:740:0x1378, B:742:0x137e, B:744:0x1386, B:746:0x138c, B:748:0x1392, B:750:0x139a, B:752:0x13a2, B:754:0x13aa, B:756:0x13b2, B:758:0x13ba, B:761:0x13c3, B:762:0x13ed, B:666:0x1260, B:235:0x0720, B:237:0x0728, B:238:0x073a, B:240:0x074e, B:242:0x075f, B:246:0x078f, B:268:0x0821, B:270:0x0835, B:272:0x083b, B:274:0x0841, B:276:0x0847, B:278:0x084d, B:280:0x0853, B:282:0x0859, B:284:0x085f, B:286:0x0865, B:291:0x0888, B:293:0x0892, B:290:0x0875, B:251:0x07ab, B:256:0x07c6, B:261:0x07e1, B:266:0x07fc, B:267:0x080f, B:241:0x0757, B:81:0x01e1, B:83:0x01e5, B:84:0x020c, B:86:0x0218, B:87:0x0236, B:89:0x024e, B:91:0x0268, B:95:0x029a, B:100:0x02ba, B:101:0x02d2, B:90:0x025e, B:103:0x02f3, B:105:0x0309, B:106:0x0322, B:108:0x032a, B:110:0x0332, B:112:0x033a, B:114:0x0342, B:116:0x034a, B:118:0x0352, B:120:0x035a, B:122:0x0362, B:124:0x036a, B:126:0x0372, B:128:0x037a, B:130:0x0382, B:132:0x038a, B:134:0x0394, B:136:0x039e, B:138:0x03a6, B:140:0x03ae, B:202:0x05ff, B:204:0x0603, B:205:0x0613, B:207:0x061b, B:208:0x062d, B:210:0x0641, B:212:0x0652, B:216:0x0682, B:221:0x06a1, B:226:0x06c0, B:227:0x06d7, B:211:0x064a, B:143:0x03c2, B:145:0x03ca, B:147:0x03ce, B:148:0x03ec, B:150:0x03f4, B:151:0x0412, B:153:0x042a, B:155:0x0444, B:159:0x0474, B:164:0x0491, B:165:0x04a6, B:154:0x043a, B:167:0x04c4, B:169:0x04d2, B:174:0x04e9, B:176:0x04ed, B:177:0x0504, B:179:0x050c, B:180:0x0524, B:182:0x053a, B:184:0x0559, B:188:0x0589, B:193:0x05ab, B:194:0x05c5, B:183:0x054a), top: B:812:0x00c1 }] */
    /* JADX WARN: Removed duplicated region for block: B:234:0x0710 A[Catch: all -> 0x08b2, TryCatch #2 {all -> 0x08b2, blocks: (B:7:0x00c1, B:9:0x00c9, B:11:0x00d1, B:14:0x00de, B:232:0x070c, B:234:0x0710, B:303:0x08e6, B:305:0x08f9, B:457:0x0e58, B:459:0x0e60, B:461:0x0e68, B:463:0x0e70, B:465:0x0e78, B:467:0x0e80, B:469:0x0e88, B:471:0x0e90, B:473:0x0e98, B:475:0x0ea0, B:477:0x0ea8, B:479:0x0eb0, B:481:0x0eb8, B:483:0x0ec0, B:485:0x0ec6, B:487:0x0ece, B:489:0x0ed6, B:491:0x0ede, B:493:0x0ee4, B:495:0x0eea, B:497:0x0ef2, B:499:0x0efa, B:501:0x0f00, B:503:0x0f06, B:505:0x0f0c, B:507:0x0f14, B:509:0x0f1a, B:511:0x0f20, B:513:0x0f28, B:515:0x0f30, B:517:0x0f38, B:519:0x0f40, B:522:0x0f4a, B:524:0x0f50, B:527:0x0f58, B:529:0x0f60, B:531:0x0f68, B:534:0x0f71, B:536:0x0f79, B:539:0x0f82, B:541:0x0f8a, B:544:0x0f93, B:545:0x0fbd, B:546:0x0fc3, B:547:0x0fc9, B:548:0x0fcf, B:549:0x0fd5, B:306:0x0958, B:308:0x095e, B:310:0x0966, B:312:0x0970, B:314:0x097a, B:456:0x0e04, B:317:0x0990, B:319:0x0998, B:321:0x09a0, B:323:0x09a8, B:325:0x09b0, B:327:0x09b8, B:329:0x09c0, B:331:0x09c8, B:333:0x09d0, B:335:0x09da, B:337:0x09e4, B:339:0x09ec, B:341:0x09f4, B:438:0x0d5c, B:440:0x0d67, B:442:0x0d6d, B:444:0x0d75, B:447:0x0d82, B:449:0x0ddb, B:344:0x0a04, B:346:0x0a0e, B:348:0x0a16, B:350:0x0a1e, B:432:0x0ceb, B:353:0x0a2a, B:355:0x0a32, B:357:0x0a3a, B:359:0x0a42, B:430:0x0c93, B:362:0x0a4e, B:364:0x0a56, B:365:0x0aad, B:367:0x0ab5, B:369:0x0abb, B:371:0x0ac3, B:373:0x0ac9, B:375:0x0acf, B:377:0x0ad5, B:379:0x0add, B:381:0x0ae3, B:383:0x0ae9, B:385:0x0af1, B:387:0x0af9, B:389:0x0b01, B:391:0x0b09, B:393:0x0b11, B:428:0x0c3b, B:396:0x0b1d, B:398:0x0b25, B:426:0x0be3, B:401:0x0b31, B:403:0x0b39, B:405:0x0b43, B:407:0x0b4d, B:414:0x0bbb, B:424:0x0bdb, B:410:0x0b5a, B:554:0x100d, B:556:0x101e, B:558:0x1024, B:560:0x102a, B:563:0x1032, B:565:0x1038, B:567:0x103e, B:569:0x1044, B:572:0x104b, B:585:0x10bf, B:587:0x10c7, B:589:0x10cf, B:591:0x10d7, B:593:0x10df, B:595:0x10e7, B:597:0x10ef, B:599:0x10f7, B:601:0x10ff, B:603:0x1107, B:605:0x110f, B:607:0x1117, B:609:0x111f, B:611:0x1127, B:613:0x112f, B:615:0x1135, B:617:0x113b, B:619:0x1141, B:621:0x1147, B:623:0x114f, B:625:0x1157, B:627:0x115d, B:629:0x1163, B:631:0x1169, B:633:0x1171, B:635:0x1179, B:637:0x117f, B:639:0x1187, B:642:0x1190, B:643:0x11ba, B:583:0x10b4, B:584:0x10b9, B:648:0x11d6, B:650:0x11e7, B:652:0x11ed, B:654:0x11f3, B:656:0x11f9, B:658:0x11ff, B:660:0x1205, B:662:0x120b, B:665:0x1212, B:667:0x1266, B:669:0x126e, B:671:0x1276, B:673:0x127e, B:675:0x1286, B:677:0x128e, B:679:0x1296, B:681:0x129e, B:683:0x12a6, B:685:0x12ae, B:687:0x12b6, B:689:0x12be, B:691:0x12c6, B:693:0x12ce, B:695:0x12d6, B:697:0x12e0, B:699:0x12e8, B:701:0x12ee, B:703:0x12f4, B:705:0x12fc, B:707:0x1304, B:709:0x130c, B:711:0x1316, B:713:0x131c, B:715:0x1322, B:717:0x132a, B:719:0x1332, B:721:0x1338, B:723:0x1340, B:725:0x1346, B:727:0x134c, B:729:0x1354, B:766:0x1403, B:732:0x135e, B:734:0x1366, B:736:0x136c, B:738:0x1372, B:740:0x1378, B:742:0x137e, B:744:0x1386, B:746:0x138c, B:748:0x1392, B:750:0x139a, B:752:0x13a2, B:754:0x13aa, B:756:0x13b2, B:758:0x13ba, B:761:0x13c3, B:762:0x13ed, B:666:0x1260, B:235:0x0720, B:237:0x0728, B:238:0x073a, B:240:0x074e, B:242:0x075f, B:246:0x078f, B:268:0x0821, B:270:0x0835, B:272:0x083b, B:274:0x0841, B:276:0x0847, B:278:0x084d, B:280:0x0853, B:282:0x0859, B:284:0x085f, B:286:0x0865, B:291:0x0888, B:293:0x0892, B:290:0x0875, B:251:0x07ab, B:256:0x07c6, B:261:0x07e1, B:266:0x07fc, B:267:0x080f, B:241:0x0757, B:81:0x01e1, B:83:0x01e5, B:84:0x020c, B:86:0x0218, B:87:0x0236, B:89:0x024e, B:91:0x0268, B:95:0x029a, B:100:0x02ba, B:101:0x02d2, B:90:0x025e, B:103:0x02f3, B:105:0x0309, B:106:0x0322, B:108:0x032a, B:110:0x0332, B:112:0x033a, B:114:0x0342, B:116:0x034a, B:118:0x0352, B:120:0x035a, B:122:0x0362, B:124:0x036a, B:126:0x0372, B:128:0x037a, B:130:0x0382, B:132:0x038a, B:134:0x0394, B:136:0x039e, B:138:0x03a6, B:140:0x03ae, B:202:0x05ff, B:204:0x0603, B:205:0x0613, B:207:0x061b, B:208:0x062d, B:210:0x0641, B:212:0x0652, B:216:0x0682, B:221:0x06a1, B:226:0x06c0, B:227:0x06d7, B:211:0x064a, B:143:0x03c2, B:145:0x03ca, B:147:0x03ce, B:148:0x03ec, B:150:0x03f4, B:151:0x0412, B:153:0x042a, B:155:0x0444, B:159:0x0474, B:164:0x0491, B:165:0x04a6, B:154:0x043a, B:167:0x04c4, B:169:0x04d2, B:174:0x04e9, B:176:0x04ed, B:177:0x0504, B:179:0x050c, B:180:0x0524, B:182:0x053a, B:184:0x0559, B:188:0x0589, B:193:0x05ab, B:194:0x05c5, B:183:0x054a), top: B:812:0x00c1 }] */
    /* JADX WARN: Removed duplicated region for block: B:235:0x0720 A[Catch: all -> 0x08b2, TryCatch #2 {all -> 0x08b2, blocks: (B:7:0x00c1, B:9:0x00c9, B:11:0x00d1, B:14:0x00de, B:232:0x070c, B:234:0x0710, B:303:0x08e6, B:305:0x08f9, B:457:0x0e58, B:459:0x0e60, B:461:0x0e68, B:463:0x0e70, B:465:0x0e78, B:467:0x0e80, B:469:0x0e88, B:471:0x0e90, B:473:0x0e98, B:475:0x0ea0, B:477:0x0ea8, B:479:0x0eb0, B:481:0x0eb8, B:483:0x0ec0, B:485:0x0ec6, B:487:0x0ece, B:489:0x0ed6, B:491:0x0ede, B:493:0x0ee4, B:495:0x0eea, B:497:0x0ef2, B:499:0x0efa, B:501:0x0f00, B:503:0x0f06, B:505:0x0f0c, B:507:0x0f14, B:509:0x0f1a, B:511:0x0f20, B:513:0x0f28, B:515:0x0f30, B:517:0x0f38, B:519:0x0f40, B:522:0x0f4a, B:524:0x0f50, B:527:0x0f58, B:529:0x0f60, B:531:0x0f68, B:534:0x0f71, B:536:0x0f79, B:539:0x0f82, B:541:0x0f8a, B:544:0x0f93, B:545:0x0fbd, B:546:0x0fc3, B:547:0x0fc9, B:548:0x0fcf, B:549:0x0fd5, B:306:0x0958, B:308:0x095e, B:310:0x0966, B:312:0x0970, B:314:0x097a, B:456:0x0e04, B:317:0x0990, B:319:0x0998, B:321:0x09a0, B:323:0x09a8, B:325:0x09b0, B:327:0x09b8, B:329:0x09c0, B:331:0x09c8, B:333:0x09d0, B:335:0x09da, B:337:0x09e4, B:339:0x09ec, B:341:0x09f4, B:438:0x0d5c, B:440:0x0d67, B:442:0x0d6d, B:444:0x0d75, B:447:0x0d82, B:449:0x0ddb, B:344:0x0a04, B:346:0x0a0e, B:348:0x0a16, B:350:0x0a1e, B:432:0x0ceb, B:353:0x0a2a, B:355:0x0a32, B:357:0x0a3a, B:359:0x0a42, B:430:0x0c93, B:362:0x0a4e, B:364:0x0a56, B:365:0x0aad, B:367:0x0ab5, B:369:0x0abb, B:371:0x0ac3, B:373:0x0ac9, B:375:0x0acf, B:377:0x0ad5, B:379:0x0add, B:381:0x0ae3, B:383:0x0ae9, B:385:0x0af1, B:387:0x0af9, B:389:0x0b01, B:391:0x0b09, B:393:0x0b11, B:428:0x0c3b, B:396:0x0b1d, B:398:0x0b25, B:426:0x0be3, B:401:0x0b31, B:403:0x0b39, B:405:0x0b43, B:407:0x0b4d, B:414:0x0bbb, B:424:0x0bdb, B:410:0x0b5a, B:554:0x100d, B:556:0x101e, B:558:0x1024, B:560:0x102a, B:563:0x1032, B:565:0x1038, B:567:0x103e, B:569:0x1044, B:572:0x104b, B:585:0x10bf, B:587:0x10c7, B:589:0x10cf, B:591:0x10d7, B:593:0x10df, B:595:0x10e7, B:597:0x10ef, B:599:0x10f7, B:601:0x10ff, B:603:0x1107, B:605:0x110f, B:607:0x1117, B:609:0x111f, B:611:0x1127, B:613:0x112f, B:615:0x1135, B:617:0x113b, B:619:0x1141, B:621:0x1147, B:623:0x114f, B:625:0x1157, B:627:0x115d, B:629:0x1163, B:631:0x1169, B:633:0x1171, B:635:0x1179, B:637:0x117f, B:639:0x1187, B:642:0x1190, B:643:0x11ba, B:583:0x10b4, B:584:0x10b9, B:648:0x11d6, B:650:0x11e7, B:652:0x11ed, B:654:0x11f3, B:656:0x11f9, B:658:0x11ff, B:660:0x1205, B:662:0x120b, B:665:0x1212, B:667:0x1266, B:669:0x126e, B:671:0x1276, B:673:0x127e, B:675:0x1286, B:677:0x128e, B:679:0x1296, B:681:0x129e, B:683:0x12a6, B:685:0x12ae, B:687:0x12b6, B:689:0x12be, B:691:0x12c6, B:693:0x12ce, B:695:0x12d6, B:697:0x12e0, B:699:0x12e8, B:701:0x12ee, B:703:0x12f4, B:705:0x12fc, B:707:0x1304, B:709:0x130c, B:711:0x1316, B:713:0x131c, B:715:0x1322, B:717:0x132a, B:719:0x1332, B:721:0x1338, B:723:0x1340, B:725:0x1346, B:727:0x134c, B:729:0x1354, B:766:0x1403, B:732:0x135e, B:734:0x1366, B:736:0x136c, B:738:0x1372, B:740:0x1378, B:742:0x137e, B:744:0x1386, B:746:0x138c, B:748:0x1392, B:750:0x139a, B:752:0x13a2, B:754:0x13aa, B:756:0x13b2, B:758:0x13ba, B:761:0x13c3, B:762:0x13ed, B:666:0x1260, B:235:0x0720, B:237:0x0728, B:238:0x073a, B:240:0x074e, B:242:0x075f, B:246:0x078f, B:268:0x0821, B:270:0x0835, B:272:0x083b, B:274:0x0841, B:276:0x0847, B:278:0x084d, B:280:0x0853, B:282:0x0859, B:284:0x085f, B:286:0x0865, B:291:0x0888, B:293:0x0892, B:290:0x0875, B:251:0x07ab, B:256:0x07c6, B:261:0x07e1, B:266:0x07fc, B:267:0x080f, B:241:0x0757, B:81:0x01e1, B:83:0x01e5, B:84:0x020c, B:86:0x0218, B:87:0x0236, B:89:0x024e, B:91:0x0268, B:95:0x029a, B:100:0x02ba, B:101:0x02d2, B:90:0x025e, B:103:0x02f3, B:105:0x0309, B:106:0x0322, B:108:0x032a, B:110:0x0332, B:112:0x033a, B:114:0x0342, B:116:0x034a, B:118:0x0352, B:120:0x035a, B:122:0x0362, B:124:0x036a, B:126:0x0372, B:128:0x037a, B:130:0x0382, B:132:0x038a, B:134:0x0394, B:136:0x039e, B:138:0x03a6, B:140:0x03ae, B:202:0x05ff, B:204:0x0603, B:205:0x0613, B:207:0x061b, B:208:0x062d, B:210:0x0641, B:212:0x0652, B:216:0x0682, B:221:0x06a1, B:226:0x06c0, B:227:0x06d7, B:211:0x064a, B:143:0x03c2, B:145:0x03ca, B:147:0x03ce, B:148:0x03ec, B:150:0x03f4, B:151:0x0412, B:153:0x042a, B:155:0x0444, B:159:0x0474, B:164:0x0491, B:165:0x04a6, B:154:0x043a, B:167:0x04c4, B:169:0x04d2, B:174:0x04e9, B:176:0x04ed, B:177:0x0504, B:179:0x050c, B:180:0x0524, B:182:0x053a, B:184:0x0559, B:188:0x0589, B:193:0x05ab, B:194:0x05c5, B:183:0x054a), top: B:812:0x00c1 }] */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 6 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public com.novatek.visdisplay.VisdisplaySetting.FactoryModeReturnInfo setFactoryTestMode(int r68, int r69, int r70) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 5379
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.novatek.visdisplay.VisdisplaySetting.setFactoryTestMode(int, int, int):com.novatek.visdisplay.VisdisplaySetting$FactoryModeReturnInfo");
    }

    public int getSetUsecaseFailCount() {
        Log.i(TAG, "getSetUsecaseFailCount mSetUsecaseFailCount is " + mSetUsecaseFailCount);
        return mSetUsecaseFailCount;
    }

    public int setMTKSprStatus(int SprEn) {
        Log.i(TAG, "setMTKSprStatus start(" + mStrCaller + ")");
        int ret = this.clientImp.setMTKSprStatusImp(SprEn);
        Log.i(TAG, "setMTKSprStatus return (" + ret + ")");
        return ret;
    }

    public int enterNovaTest() {
        setMTKSprStatus(0);
        return enableWatchdog(0);
    }

    public int exitNovaTest() {
        setMTKSprStatus(1);
        return enableWatchdog(1);
    }

    public int saveUserDefined_PTBeautyFilmLUT(int LUT_ID, byte[] Fore_Luts_content, byte[] Back_Luts_content) {
        Log.i(TAG, "saveUserDefined_PTBeautyFilmLUT start(" + mStrCaller + ")");
        return this.clientImp.savePTBeautyFilm_LUT(LUT_ID, Fore_Luts_content, Back_Luts_content);
    }

    public int getDisplayTestTx0Framerate() {
        int enTx0Framerate = 60994;
        String BBK_PRODUCT_MODEL = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unknown");
        Log.i(TAG, "Get BBK_PRODUCT_MODEL (" + BBK_PRODUCT_MODEL + ") ");
        if (BBK_PRODUCT_MODEL != null) {
            if (BBK_PRODUCT_MODEL.contains("PD2170")) {
                enTx0Framerate = 60993;
            } else if (BBK_PRODUCT_MODEL.contains("PD2266") || BBK_PRODUCT_MODEL.contains("PD2337") || BBK_PRODUCT_MODEL.contains("PD2337F_EX")) {
                enTx0Framerate = 60995;
            } else {
                enTx0Framerate = 60994;
            }
        }
        Log.i(TAG, "Factory DisplayTest enTx0Framerate(60993:60Hz 60994:90Hz 60995:120Hz 60996:144Hz):" + enTx0Framerate);
        return enTx0Framerate;
    }
}
