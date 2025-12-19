package com.vivo.services.sensorhub;

import android.content.Context;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.sensor.brightness.info.BrightnessConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.sensor.proximity.ProxConfig;
import com.vivo.sensor.sensoroperate.FactoryOperationImpl;
import com.vivo.sensor.sensoroperate.SensorTestResult;
import com.vivo.sensor.sensoroperate.SensorTestResultCallback;
import com.vivo.sensor.sensoroperate.SensorTestResultV2;
import com.vivo.sensor.sensoroperate.VivoSensorTest;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;

/* loaded from: classes.dex */
public class VivoSensorHubController {
    private static final String ACC_CALI_OFFSET_FLAG = "persist.sys.gs_cal_flag";
    private static final int ACC_SET_OFFSET = 1536;
    private static final String ALS_CALI_LIGHT_THRESHOLD = "persist.sys.light_threshold";
    private static final int ALS_CHANNEL_SET_CALI_DATA = 1541;
    private static final int ALS_EXT_CCT_CHANNEL_SET_CALI_DATA = 1545;
    private static final int ALS_SET_BRIGHT_DATA = 551;
    private static final String BASE_THRESHOLD_SENSOR = "persist.sys.base_threshold_prox";
    private static final String BASE_THRESHOLD_SENSOR_B = "persist.sys.base_threshold_prox_b";
    private static final String BASE_THRESHOLD_SENSOR_LOW = "persist.sys.base_threshold_prox_low";
    private static final String BASE_THRESHOLD_SENSOR_SECOND = "persist.sys.ps_cali_data_short";
    private static final String BASE_THRESHOLD_SENSOR_SECOND_B = "persist.sys.ps_cali_data_short_b";
    private static final String CCT_CALI_FACTOR_B = "persist.sys.cali.factor_b";
    private static final String CCT_CALI_FACTOR_C = "persist.sys.cali.factor_c";
    private static final String CCT_CALI_FACTOR_G = "persist.sys.cali.factor_g";
    private static final String CCT_CALI_FACTOR_R = "persist.sys.cali.factor_r";
    private static final String CCT_CALI_FACTOR_WB = "persist.sys.cali.factor_w";
    private static final String CCT_CALI_OFFSET_FLAG = "persist.sys.cct_cali_flag";
    private static final String GYRO_CALI_OFFSET_FLAG = "persist.sys.gyroscope_cal_flag";
    private static final int GYRO_SET_OFFSET = 1537;
    protected static final int MSG_NOTIFY_ENG_MODE = 1;
    protected static final int MSG_UPDATE_SENSOR_CALI = 0;
    private static final int MULTI_CCT_CALI = 8453;
    private static final int POST_CCT_SET_OFFSET = 1539;
    private static final int PRE_CCT_SET_OFFSET = 1538;
    private static final String PROX_BASE_VALUE = "persist.vendor.ps_base_value_new";
    private static final int PROX_B_SET_CALI_OFFSET_DATA = 837;
    private static final String PS_CALI_FLAG = "persist.sys.ps_cali_flag";
    private static final String PS_CALI_FLAG_B = "persist.sys.ps_cali_flag_b";
    private static final String PS_CALI_FLAG_LOW = "persist.sys.ps_cali_flag_low";
    private static final String PS_CALI_OFFSET_DATA_H = "persist.sys.ps_cali_offset_data0";
    private static final String PS_CALI_OFFSET_FLAG = "persist.sys.ps_offset";
    private static final int PS_DRIVER_TEMP_CALI_BACK = 839;
    private static final int PS_NOTIFY_ENG_MODE = 530;
    private static final String PS_SECOND_TEMP_CALI_DATA = "persist.vendor.ps_second_temp_cali_data";
    private static final String PS_SECOND_TEMP_CALI_OFFSET = "persist.vendor.ps_second_temp_cali_offset";
    private static final int PS_SET_CALI_OFFSET_DATA = 524;
    private static final int PS_SET_ENG_CALI_DATA = 520;
    private static final int PS_SET_ENG_CALI_DATA_BACK = 834;
    private static final int PS_SET_ENG_CALI_DATA_FRONT_LOW = 529;
    private static final int SENSOR_COMMAND_PROXIMITY_ENG_MODE = 2063;
    private static final int SENSOR_COMMAND_SET_PS_CALI_DATA = 22;
    private static final int SENSOR_COMMAND_SET_PS_CALI_OFFSET_DATA = 24;
    protected static final String TAG = "VivoSensorHubService";
    private static final String Under_BASE_THRESHOLD_SENSOR = "persist.sys.base_threshold_prox_under";
    private static final String Under_BASE_THRESHOLD_SENSOR_SHORT = "persist.sys.ps_cali_data_short_under";
    private static final String Under_PS_CALI_FLAG = "persist.sys.ps_cali_flag_under";
    private Context mContext;
    private int mPsOffset = -1;
    public SensorTestResultCallback mSensorTestResultCallback = new SensorTestResultCallback() { // from class: com.vivo.services.sensorhub.VivoSensorHubController.1
        public void operateResult(SensorTestResult result) {
            VLog.d(VivoSensorHubController.TAG, "operateResult Enter mPsOffset " + VivoSensorHubController.this.mPsOffset + " ,result " + result.mTestVal[0]);
            if (VivoSensorHubController.this.mPsOffset != 1 && VivoSensorHubController.this.mPsOffset != ((int) result.mTestVal[0]) && ProxConfig.isSectionCaliWriteBackToNv()) {
                int psoffset = (int) result.mTestVal[0];
                NVItemSocketClient socketClient = new NVItemSocketClient();
                String updateMsg = "ps_cali_offset_nv " + psoffset;
                VLog.d(VivoSensorHubController.TAG, "operateResult offset " + psoffset);
                try {
                    socketClient.sendMessage(updateMsg);
                } catch (Exception e) {
                    VLog.e(VivoSensorHubController.TAG, "Fail to write back psCalioffset ");
                }
            }
        }
    };
    protected VivoSensorImpl mVivoSensorImpl;
    private static final String platform = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unkown").toLowerCase();
    private static final String factoryMode = SystemProperties.get(LcmProperty.FACTORY_MODE, LcmProperty.DEFAULT_SYS_LOG_CTRL);

    public VivoSensorHubController(Context context) {
        this.mVivoSensorImpl = null;
        this.mContext = context;
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(this.mContext);
    }

    public void handleSensorHubMessage(int msg, long delay) throws NumberFormatException {
        switch (msg) {
            case 0:
                sendCaliDataToDriver(delay);
                break;
        }
    }

    protected void sendCaliDataToDriver(long delay) throws NumberFormatException {
        if (this.mVivoSensorImpl == null) {
            VLog.e(TAG, "mVivoSensorImpl is null.");
            return;
        }
        sendProxiCaliData(delay);
        sendAccGyroCaliData(delay);
        sendAlsCaliData(delay);
        if (BrightnessConfig.isUseMultiCct()) {
            sendMultiCctCaliToDriver(delay);
        } else if (ProxConfig.isUseCCTCali()) {
            sendCctCaliData(delay);
        }
        if (ProxConfig.isUseFrontCctCali()) {
            sendFrontCctCaliToDriver(delay);
        }
        if (ProxConfig.isUseMagCali()) {
            sendMagCaliData(delay);
        }
    }

    private void sendProxiCaliData(long delay) {
        sendOpticsCaliData(delay);
        sendSectionCaliData(delay);
        if (ProxConfig.isDoubleUnderProx()) {
            sendDoubleUnderProxCaliData(delay);
            return;
        }
        if (ProxConfig.isSingleUnderProx()) {
            sendSingleUnderProxCaliData(delay);
        } else if (ProxConfig.isDoubleScreenUnderProx()) {
            sendDoubleScreenUnderProxCaliData(delay);
        } else {
            sendMicroProxCaliData(delay);
        }
    }

    private void sendOpticsCaliData(long delay) {
        if (ProxConfig.isUseOpticsCali()) {
            SensorTestResult tempRes = new SensorTestResult();
            int[] tempTestArg = {24, 24, -1};
            int psDoubleCaliFlag = SystemProperties.getInt(PS_CALI_FLAG_B, 0);
            int psSingleCaliFlag = SystemProperties.getInt(Under_PS_CALI_FLAG, 0);
            if (ProxConfig.isDoubleUnderProx() && psDoubleCaliFlag == 1) {
                tempTestArg[2] = SystemProperties.getInt(PS_CALI_OFFSET_FLAG, 0);
                this.mVivoSensorImpl.vivoSensorTest(PROX_B_SET_CALI_OFFSET_DATA, tempRes, tempTestArg, delay);
            } else if (ProxConfig.isSingleUnderProx() && psSingleCaliFlag == 1) {
                if (platform.equals(NetSchedConfigurator.SOLUTION_QCOM)) {
                    tempTestArg[2] = SystemProperties.getInt(PS_CALI_OFFSET_DATA_H, 0);
                } else {
                    int offsetValue = SystemProperties.getInt(PS_CALI_OFFSET_FLAG, 0);
                    int newOffset = SystemProperties.getInt(PS_SECOND_TEMP_CALI_OFFSET, 0);
                    if (newOffset != 0) {
                        VLog.d(TAG, "use new cali_off_data: " + newOffset + ", old data: " + offsetValue);
                        offsetValue = newOffset;
                    }
                    tempTestArg[2] = offsetValue;
                }
                this.mVivoSensorImpl.vivoSensorTest(524, tempRes, tempTestArg, delay);
            }
            VLog.d(TAG, "proximity optics offsetValue " + tempTestArg[2]);
        }
    }

    private void sendSectionCaliData(long delay) {
        int psCaliFlag = SystemProperties.getInt(PS_CALI_FLAG, 0);
        if (ProxConfig.isUseSectionCali() && psCaliFlag == 1) {
            SensorTestResult tempRes = new SensorTestResult();
            int[] tempTestArg = {24, 24, SystemProperties.getInt(PS_CALI_OFFSET_FLAG, 0)};
            this.mPsOffset = tempTestArg[2];
            this.mVivoSensorImpl.vivoSensorTest(524, tempRes, tempTestArg, delay, this.mSensorTestResultCallback);
            VLog.d(TAG, "proximity section offsetValue " + tempTestArg[2]);
        }
    }

    private void sendDoubleUnderProxCaliData(long delay) {
        int psCaliFlag_low = SystemProperties.getInt(PS_CALI_FLAG_LOW, 0);
        int psCaliFlag = SystemProperties.getInt(PS_CALI_FLAG_B, 0);
        int longBaseValue_Low = SystemProperties.getInt(BASE_THRESHOLD_SENSOR_LOW, ProxConfig.getDefaultBaseLowValue());
        int longBaseValueFront = SystemProperties.getInt(Under_BASE_THRESHOLD_SENSOR, ProxConfig.getDefaultLongBaseValueFrontValue());
        int longBaseValueBack = SystemProperties.getInt(BASE_THRESHOLD_SENSOR_B, ProxConfig.getDefaultLongBaseValueBackValue());
        int shortBaseValueFront = SystemProperties.getInt(Under_BASE_THRESHOLD_SENSOR_SHORT, ProxConfig.getDefaultShortBaseValueFrontValue());
        int shortBaseValueBack = SystemProperties.getInt(BASE_THRESHOLD_SENSOR_SECOND_B, ProxConfig.getDefaultShortBaseValueBackValue());
        int i = 1;
        if (psCaliFlag == 1) {
            SensorTestResult tempResFront = new SensorTestResult();
            int[] tempTestArgFront = {22, longBaseValueFront, shortBaseValueFront};
            this.mVivoSensorImpl.vivoSensorTest(520, tempResFront, tempTestArgFront, delay);
            VLog.d(TAG, "proximity cali_data front: data[0]" + tempTestArgFront[0] + " long " + tempTestArgFront[1] + " short " + tempTestArgFront[2]);
            SensorTestResult tempResBack = new SensorTestResult();
            int[] tempTestArgBack = {22, longBaseValueBack, shortBaseValueBack};
            this.mVivoSensorImpl.vivoSensorTest(PS_SET_ENG_CALI_DATA_BACK, tempResBack, tempTestArgBack, delay);
            i = 1;
            VLog.d(TAG, "proximity cali_data back: data[0]" + tempTestArgBack[0] + " long " + tempTestArgBack[1] + " short " + tempTestArgBack[2]);
        }
        if (psCaliFlag_low == i) {
            int[] tempTestArgLow = new int[3];
            SensorTestResult tempResLow = new SensorTestResult();
            tempTestArgLow[0] = 22;
            tempTestArgLow[i] = longBaseValue_Low;
            tempTestArgLow[2] = 0;
            this.mVivoSensorImpl.vivoSensorTest(529, tempResLow, tempTestArgLow, delay);
            VLog.d(TAG, "proximity cali_data front low : data[0]" + tempTestArgLow[0] + " long " + tempTestArgLow[1]);
        }
    }

    private void sendSingleUnderProxCaliData(long delay) {
        int psCaliFlag = SystemProperties.getInt(Under_PS_CALI_FLAG, 0);
        int psCaliFlag_low = SystemProperties.getInt(PS_CALI_FLAG_LOW, 0);
        int longBaseValue = SystemProperties.getInt(Under_BASE_THRESHOLD_SENSOR, ProxConfig.getDefaultLongBaseValueFrontValue());
        int shortBaseValue = SystemProperties.getInt(Under_BASE_THRESHOLD_SENSOR_SHORT, ProxConfig.getDefaultShortBaseValueFrontValue());
        int longBaseValue_Low = SystemProperties.getInt(BASE_THRESHOLD_SENSOR_LOW, ProxConfig.getDefaultBaseLowValue());
        if (psCaliFlag == 1) {
            SensorTestResult tempRes = new SensorTestResult();
            int[] tempTestArg = {22, longBaseValue, shortBaseValue};
            if (!platform.equals(NetSchedConfigurator.SOLUTION_QCOM)) {
                int newCaliData = SystemProperties.getInt(PS_SECOND_TEMP_CALI_DATA, 0);
                if (newCaliData != 0) {
                    VLog.d(TAG, "use new cali_data: " + newCaliData);
                    tempTestArg[1] = newCaliData;
                }
                int baseValue = SystemProperties.getInt(PROX_BASE_VALUE, 0);
                if (baseValue != 0) {
                    VLog.d(TAG, "baseValue: " + baseValue);
                    tempTestArg[2] = baseValue;
                }
            }
            this.mVivoSensorImpl.vivoSensorTest(520, tempRes, tempTestArg, delay);
            VLog.d(TAG, "proximity cali_data front: data[0]" + tempTestArg[0] + " long " + tempTestArg[1] + " short " + tempTestArg[2]);
        }
        if (psCaliFlag_low == 1) {
            SensorTestResult tempResLow = new SensorTestResult();
            int[] tempTestArgLow = {22, longBaseValue_Low, 0};
            this.mVivoSensorImpl.vivoSensorTest(529, tempResLow, tempTestArgLow, delay);
            VLog.d(TAG, "proximity cali_data front low : data[0]" + tempTestArgLow[0] + " long " + tempTestArgLow[1]);
        }
    }

    private void sendDoubleScreenUnderProxCaliData(long delay) {
        int psCaliFlag_Front = SystemProperties.getInt(Under_PS_CALI_FLAG, 0);
        int psCaliFlag_Back = SystemProperties.getInt(PS_CALI_FLAG_B, 0);
        int longBaseValueFront = SystemProperties.getInt(Under_BASE_THRESHOLD_SENSOR, ProxConfig.getDefaultLongBaseValueFrontValue());
        int longBaseValueBack = SystemProperties.getInt(BASE_THRESHOLD_SENSOR_B, ProxConfig.getDefaultLongBaseValueBackValue());
        int shortBaseValueFront = SystemProperties.getInt(Under_BASE_THRESHOLD_SENSOR_SHORT, ProxConfig.getDefaultShortBaseValueFrontValue());
        int shortBaseValueBack = SystemProperties.getInt(BASE_THRESHOLD_SENSOR_SECOND_B, ProxConfig.getDefaultShortBaseValueBackValue());
        if (psCaliFlag_Front == 1) {
            SensorTestResult tempResFront = new SensorTestResult();
            int[] tempTestArgFront = {22, longBaseValueFront, shortBaseValueFront};
            this.mVivoSensorImpl.vivoSensorTest(520, tempResFront, tempTestArgFront, delay);
            VLog.d(TAG, "proximity cali_data front: data[0]" + tempTestArgFront[0] + " long " + tempTestArgFront[1] + " short " + tempTestArgFront[2]);
        }
        if (psCaliFlag_Back == 1) {
            SensorTestResult tempResBack = new SensorTestResult();
            int[] tempTestArgBack = {22, longBaseValueBack, shortBaseValueBack};
            this.mVivoSensorImpl.vivoSensorTest(PS_SET_ENG_CALI_DATA_BACK, tempResBack, tempTestArgBack, delay);
            VLog.d(TAG, "proximity cali_data back: data[0]" + tempTestArgBack[0] + " long " + tempTestArgBack[1] + " short " + tempTestArgBack[2]);
        }
    }

    private void sendMicroProxCaliData(long delay) {
        int psCaliFlag = SystemProperties.getInt(PS_CALI_FLAG, 0);
        if (psCaliFlag == 1) {
            int[] tempTestArg = new int[3];
            SensorTestResult tempRes = new SensorTestResult();
            if (ProxConfig.isSendPsOffset()) {
                int[] tempTestArgFlag = new int[3];
                SensorTestResult tempResFlag = new SensorTestResult();
                int offsetFlag = SystemProperties.getInt(PS_CALI_OFFSET_FLAG, 0);
                if (offsetFlag == 1 || offsetFlag == ProxConfig.getExpectPsOffsetValue()) {
                    tempTestArgFlag[0] = 24;
                    tempTestArgFlag[1] = offsetFlag;
                    tempTestArgFlag[2] = 0;
                    this.mVivoSensorImpl.vivoSensorTest(524, tempResFlag, tempTestArgFlag, delay);
                    VLog.d(TAG, "proximity cali_off_data: data[0]" + tempTestArgFlag[0] + " offsetFlag " + tempTestArgFlag[1]);
                } else {
                    VLog.d(TAG, "proximity no need to send cali type to driver");
                }
            }
            int BaseValue = SystemProperties.getInt(BASE_THRESHOLD_SENSOR, ProxConfig.getDefaultBaseValue());
            tempTestArg[0] = 22;
            tempTestArg[1] = BaseValue;
            tempTestArg[2] = 0;
            this.mVivoSensorImpl.vivoSensorTest(520, tempRes, tempTestArg, delay);
            VLog.d(TAG, "proximity cali_data: data[0]" + tempTestArg[0] + " data[1] " + tempTestArg[1] + " data[2] " + tempTestArg[2]);
        }
    }

    private void sendAccGyroCaliData(long delay) throws NumberFormatException {
        int offsetX;
        int offsetY;
        String str;
        String str2;
        String str3;
        int offsetZ;
        String str4;
        String str5;
        int offsetX2;
        int offsetY2;
        int offsetX3;
        int offsetY3;
        int offsetZ2 = 0;
        int[] tempTestArgAcc = new int[3];
        SensorTestResult tempResAcc = new SensorTestResult();
        int[] tempTestArgGyro = new int[3];
        SensorTestResult tempResGyro = new SensorTestResult();
        int offsetFlag = SystemProperties.getInt(ACC_CALI_OFFSET_FLAG, 0);
        if (offsetFlag != 1) {
            offsetX = 0;
            offsetY = 0;
            str = "unknown";
            str2 = TAG;
            str3 = " Y ";
            offsetZ = 0;
            str4 = VivoWmsFoldUiUtil.COMMA_SEPARATOR;
            str5 = " Z ";
        } else {
            String caliOffsetDataStr = SystemProperties.get("persist.sys.gsensor_cal_xyz", "unknown");
            if (caliOffsetDataStr.equals("unknown")) {
                offsetX2 = 0;
                offsetY2 = 0;
            } else {
                String[] strs = caliOffsetDataStr.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                offsetX2 = 0;
                int offsetX4 = strs.length;
                offsetY2 = 0;
                if (offsetX4 == 3) {
                    offsetX3 = Integer.parseInt(strs[0].trim());
                    offsetY3 = Integer.parseInt(strs[1].trim());
                    offsetZ2 = Integer.parseInt(strs[2].trim());
                }
                tempTestArgAcc[0] = offsetX3;
                tempTestArgAcc[1] = offsetY3;
                tempTestArgAcc[2] = offsetZ2;
                offsetX = offsetX3;
                StringBuilder sbAppend = new StringBuilder().append("Acc cali_off_data: X");
                offsetY = offsetY3;
                int offsetY4 = tempTestArgAcc[0];
                VLog.d(TAG, sbAppend.append(offsetY4).append(" Y ").append(tempTestArgAcc[1]).append(" Z ").append(tempTestArgAcc[2]).toString());
                VivoSensorImpl vivoSensorImpl = this.mVivoSensorImpl;
                str = "unknown";
                str2 = TAG;
                str3 = " Y ";
                int offsetZ3 = offsetZ2;
                str4 = VivoWmsFoldUiUtil.COMMA_SEPARATOR;
                str5 = " Z ";
                vivoSensorImpl.vivoSensorTest(ACC_SET_OFFSET, tempResAcc, tempTestArgAcc, delay);
                offsetZ = offsetZ3;
            }
            offsetX3 = offsetX2;
            offsetY3 = offsetY2;
            tempTestArgAcc[0] = offsetX3;
            tempTestArgAcc[1] = offsetY3;
            tempTestArgAcc[2] = offsetZ2;
            offsetX = offsetX3;
            StringBuilder sbAppend2 = new StringBuilder().append("Acc cali_off_data: X");
            offsetY = offsetY3;
            int offsetY42 = tempTestArgAcc[0];
            VLog.d(TAG, sbAppend2.append(offsetY42).append(" Y ").append(tempTestArgAcc[1]).append(" Z ").append(tempTestArgAcc[2]).toString());
            VivoSensorImpl vivoSensorImpl2 = this.mVivoSensorImpl;
            str = "unknown";
            str2 = TAG;
            str3 = " Y ";
            int offsetZ32 = offsetZ2;
            str4 = VivoWmsFoldUiUtil.COMMA_SEPARATOR;
            str5 = " Z ";
            vivoSensorImpl2.vivoSensorTest(ACC_SET_OFFSET, tempResAcc, tempTestArgAcc, delay);
            offsetZ = offsetZ32;
        }
        int offsetFlag2 = SystemProperties.getInt(GYRO_CALI_OFFSET_FLAG, 0);
        if (offsetFlag2 == 1) {
            String caliOffsetDataStr2 = SystemProperties.get("persist.sys.gyroscope_cal_xyz", str);
            if (!caliOffsetDataStr2.equals(str)) {
                String[] strs2 = caliOffsetDataStr2.split(str4);
                if (strs2.length == 3) {
                    int offsetX5 = Integer.parseInt(strs2[0].trim());
                    int offsetY5 = Integer.parseInt(strs2[1].trim());
                    offsetZ = Integer.parseInt(strs2[2].trim());
                    offsetX = offsetX5;
                    offsetY = offsetY5;
                }
            }
            tempTestArgGyro[0] = offsetX;
            tempTestArgGyro[1] = offsetY;
            tempTestArgGyro[2] = offsetZ;
            VLog.d(str2, "Gyro cali_off_data: X" + tempTestArgGyro[0] + str3 + tempTestArgGyro[1] + str5 + tempTestArgGyro[2]);
            this.mVivoSensorImpl.vivoSensorTest(GYRO_SET_OFFSET, tempResGyro, tempTestArgGyro, delay);
        }
    }

    private void sendAlsCaliData(long delay) {
        int[] tempTestArgAls = new int[3];
        SensorTestResult tempResAls = new SensorTestResult();
        int lightThreshold = SystemProperties.getInt("persist.sys.light_threshold", -1);
        if (lightThreshold > 0) {
            tempTestArgAls[0] = lightThreshold;
            VLog.d(TAG, "Als cali data: " + tempTestArgAls[0]);
            this.mVivoSensorImpl.vivoSensorTest(ALS_SET_BRIGHT_DATA, tempResAls, tempTestArgAls, delay);
        }
    }

    private void sendCctCaliData(long delay) {
        int[] tempTestArgPre = new int[3];
        SensorTestResult tempResPre = new SensorTestResult();
        int[] tempTestArgPost = new int[3];
        SensorTestResult tempResPost = new SensorTestResult();
        String rcali = SystemProperties.get(CCT_CALI_FACTOR_R, "unknown");
        String gcali = SystemProperties.get(CCT_CALI_FACTOR_G, "unknown");
        String bcali = SystemProperties.get(CCT_CALI_FACTOR_B, "unknown");
        String ccali = SystemProperties.get(CCT_CALI_FACTOR_C, "unknown");
        String wbcali = SystemProperties.get(CCT_CALI_FACTOR_WB, "unknown");
        if (!rcali.equals("unknown") && !gcali.equals("unknown") && !bcali.equals("unknown")) {
            if (!ccali.equals("unknown") && !wbcali.equals("unknown")) {
                try {
                    tempTestArgPre[0] = (int) (Float.parseFloat(ccali.trim()) * 1000.0f);
                    tempTestArgPre[1] = (int) (Float.parseFloat(rcali.trim()) * 1000.0f);
                    tempTestArgPre[2] = (int) (Float.parseFloat(gcali.trim()) * 1000.0f);
                    VLog.d(TAG, "Cct cali_off_data: c " + tempTestArgPre[0] + " r " + tempTestArgPre[1] + " g " + tempTestArgPre[2]);
                    this.mVivoSensorImpl.vivoSensorTest(PRE_CCT_SET_OFFSET, tempResPre, tempTestArgPre, delay);
                    try {
                        tempTestArgPost[0] = (int) (Float.parseFloat(bcali.trim()) * 1000.0f);
                        tempTestArgPost[1] = (int) (Float.parseFloat(wbcali.trim()) * 1000.0f);
                        tempTestArgPost[2] = 0;
                        VLog.d(TAG, "Cct cali_off_data: b " + tempTestArgPost[0] + " wb " + tempTestArgPost[1]);
                        this.mVivoSensorImpl.vivoSensorTest(POST_CCT_SET_OFFSET, tempResPost, tempTestArgPost, delay);
                    } catch (Exception e) {
                        VLog.e(TAG, " NumberFormatException ");
                    }
                } catch (Exception e2) {
                    VLog.e(TAG, " NumberFormatException ");
                }
            }
        }
    }

    private void sendMagCaliData(long delay) {
        String mag_param = SystemProperties.get("persist.vendor.mag_calilib_param", "unknown").trim();
        parseMagCali(mag_param, 72, delay);
        String mag_offset = SystemProperties.get("persist.vendor.mag_calilib_offset", "unknown").trim();
        parseMagCali(mag_offset, 69, delay);
    }

    private void parseMagCali(String value, int type, long delay) {
        int[] tempTestArg = new int[3];
        SensorTestResult tempRes = new SensorTestResult();
        try {
            if (!value.equals("unknown")) {
                String[] cali = value.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                if (cali.length == 3) {
                    tempTestArg[0] = Integer.parseInt(cali[0]);
                    tempTestArg[1] = Integer.parseInt(cali[1]);
                    tempTestArg[2] = Integer.parseInt(cali[2]);
                    VLog.d(TAG, "mag cali_data: X " + tempTestArg[0] + " Y " + tempTestArg[1] + " Z " + tempTestArg[2]);
                    if (tempTestArg[0] != 0 || tempTestArg[1] != 0 || tempTestArg[2] != 0) {
                        this.mVivoSensorImpl.vivoSensorTest(type, tempRes, tempTestArg, delay);
                    }
                }
            }
        } catch (Exception e) {
            VLog.e(TAG, " get mag_cali_data failed.");
        }
    }

    protected void sendFactoryModeToDriver(long delay) {
        if (this.mVivoSensorImpl == null) {
            VLog.e(TAG, "mVivoSensorImpl is null.");
            return;
        }
        SensorTestResult tempRes = new SensorTestResult();
        int[] tempTestArg = {SENSOR_COMMAND_PROXIMITY_ENG_MODE, 0, 0};
        if (factoryMode.equals("yes")) {
            tempTestArg[1] = 1;
        }
        this.mVivoSensorImpl.vivoSensorTest(530, tempRes, tempTestArg, delay);
        VLog.d(TAG, "factory mode: " + tempTestArg[1]);
    }

    protected void notifyProxType() {
        if (this.mVivoSensorImpl != null) {
            int type = ProxConfig.isSingleUnderProx() ? 1 : 0;
            if (ProxConfig.isDoubleUnderProx()) {
                type = 2;
            }
            this.mVivoSensorImpl.notifyProxType(type);
        }
    }

    protected void sendMultiCctCaliToDriver(long delay) {
        try {
            final VivoSensorTest mVivoSensorTest = VivoSensorTest.getInstance();
            if (mVivoSensorTest == null) {
                VLog.d(TAG, "mVivoSensorTest is null ");
                return;
            }
            final SensorTestResultV2 tempRes = new SensorTestResultV2();
            final int[] tempTestArg = new int[32];
            tempTestArg[0] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_F1", "-1")) * 1000.0d);
            tempTestArg[1] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_F2", "-1")) * 1000.0d);
            tempTestArg[2] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_FZ", "-1")) * 1000.0d);
            tempTestArg[3] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_F3", "-1")) * 1000.0d);
            tempTestArg[4] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_F4", "-1")) * 1000.0d);
            tempTestArg[5] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_FY", "-1")) * 1000.0d);
            tempTestArg[6] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_F5", "-1")) * 1000.0d);
            tempTestArg[7] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_FXL", "-1")) * 1000.0d);
            tempTestArg[8] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_F6", "-1")) * 1000.0d);
            tempTestArg[9] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_F7", "-1")) * 1000.0d);
            tempTestArg[10] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_F8", "-1")) * 1000.0d);
            tempTestArg[11] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_NIR", "-1")) * 1000.0d);
            tempTestArg[12] = (int) (1000.0d * Double.parseDouble(SystemProperties.get("persist.sys.cali.factor_VIS", "-1")));
            try {
                if (tempTestArg[0] < 0 || tempTestArg[1] < 0 || tempTestArg[2] < 0 || tempTestArg[3] < 0 || tempTestArg[4] < 0 || tempTestArg[5] < 0 || tempTestArg[6] < 0 || tempTestArg[7] < 0 || tempTestArg[8] < 0 || tempTestArg[9] < 0 || tempTestArg[10] < 0 || tempTestArg[11] < 0 || tempTestArg[12] < 0) {
                    VLog.e(TAG, " sendMultiCctCaliToDriver data error.");
                } else {
                    VLog.d(TAG, " sendMultiCctCaliToDriver : " + tempTestArg[0] + ", " + tempTestArg[1] + ", " + tempTestArg[2] + ", " + tempTestArg[3] + ", " + tempTestArg[4] + ", " + tempTestArg[5] + ", " + tempTestArg[6] + ", " + tempTestArg[7] + ", " + tempTestArg[8] + ", " + tempTestArg[9] + ", " + tempTestArg[10] + ", " + tempTestArg[11] + ", " + tempTestArg[12]);
                    FactoryOperationImpl.getInstance(this.mContext).getHandler().post(new Runnable() { // from class: com.vivo.services.sensorhub.VivoSensorHubController$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            VivoSensorTest vivoSensorTest = mVivoSensorTest;
                            SensorTestResultV2 sensorTestResultV2 = tempRes;
                            int[] iArr = tempTestArg;
                            vivoSensorTest.vivoSensorTest(VivoSensorHubController.MULTI_CCT_CALI, sensorTestResultV2, iArr, iArr.length);
                        }
                    });
                }
            } catch (Exception e) {
                VLog.e(TAG, " get sendMultiCctCaliToDriver failed.");
            }
        } catch (Exception e2) {
        }
    }

    protected void sendFrontCctCaliToDriver(long delay) {
        try {
            final VivoSensorTest mVivoSensorTest = VivoSensorTest.getInstance();
            if (mVivoSensorTest == null) {
                VLog.d(TAG, "mVivoSensorTest is null ");
                return;
            }
            final SensorTestResultV2 tempRes = new SensorTestResultV2();
            final int[] tempTestArg = new int[32];
            tempTestArg[0] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.mscct.cali.factor_r", "-1")) * 1000.0d);
            tempTestArg[1] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.mscct.cali.factor_g", "-1")) * 1000.0d);
            tempTestArg[2] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.mscct.cali.factor_b", "-1")) * 1000.0d);
            tempTestArg[3] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.mscct.cali.factor_c", "-1")) * 1000.0d);
            tempTestArg[4] = (int) (Double.parseDouble(SystemProperties.get("persist.sys.mscct.cali.factor_w", "-1")) * 1000.0d);
            tempTestArg[5] = 1000;
            tempTestArg[6] = 1000;
            tempTestArg[7] = 1000;
            try {
                if (tempTestArg[0] < 0 || tempTestArg[1] < 0 || tempTestArg[2] < 0 || tempTestArg[3] < 0 || tempTestArg[4] < 0 || tempTestArg[5] < 0) {
                    VLog.e(TAG, " sendFrontCctCaliToDriver data error.");
                } else {
                    VLog.d(TAG, " sendFrontCctCaliToDriver : " + tempTestArg[0] + ", " + tempTestArg[1] + ", " + tempTestArg[2] + ", " + tempTestArg[3] + ", " + tempTestArg[4] + ", " + tempTestArg[5] + ", " + tempTestArg[6] + ", " + tempTestArg[7]);
                    FactoryOperationImpl.getInstance(this.mContext).getHandler().post(new Runnable() { // from class: com.vivo.services.sensorhub.VivoSensorHubController$$ExternalSyntheticLambda1
                        @Override // java.lang.Runnable
                        public final void run() {
                            VivoSensorTest vivoSensorTest = mVivoSensorTest;
                            SensorTestResultV2 sensorTestResultV2 = tempRes;
                            int[] iArr = tempTestArg;
                            vivoSensorTest.vivoSensorTest(VivoSensorHubController.ALS_EXT_CCT_CHANNEL_SET_CALI_DATA, sensorTestResultV2, iArr, iArr.length);
                        }
                    });
                }
            } catch (Exception e) {
                VLog.e(TAG, " get sendFrontCctCaliToDriver failed.");
            }
        } catch (Exception e2) {
        }
    }
}
