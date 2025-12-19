package com.android.server.display.brightness;

import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.vivo.services.rms.ProcessList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBrightnessPolicyConfig {
    private static final String BRIGHTNESS_CONFIG_OBJECT_APP_POLICY = "AppPolicy";
    private static final String BRIGHTNESS_CONFIG_OBJECT_BRIGHT_STATE_POLICY = "BrightStatePolicy";
    private static final String BRIGHTNESS_CONFIG_OBJECT_DEVICE_POLICY = "DeviceBrightnessPolicy";
    private static final String BRIGHTNESS_CONFIG_OBJECT_POLICY_COEFF = "PolicyCoeff";
    private static final String BRIGHTNESS_CONFIG_PROPERTY_ACTUAL_PANEL_MAX_NIT = "actualPanelMaxNit";
    private static final int BRIGHTNESS_LCD_MAX_NIT = 2000;
    static final String TAG = "VivoBrightnessPolicyConfig";
    private static JSONObject mConfigObject;
    private static String mDeviceType = LcmContext.mDeviceType;
    private static String mPanelType = LcmProperty.getString(LcmProperty.PANEL_TYPE, "unknown");
    private static int mPanelMaxNit = LcmProperty.getInt(LcmProperty.PANEL_MAX_NIT);
    private static volatile VivoBrightnessPolicyConfig mBrightnessPolicyConfig = null;
    private static boolean mDebug = false;
    private static boolean mPolicyConfigStatus = false;
    private static String mConfigVersion = "0.1";
    public static int BRIGHTNESS_POLICY_TYPE_NAME_ACTIVITY = 0;
    public static int BRIGHTNESS_POLICY_TYPE_NAME_APP = 1;
    private PolicyCoeff mPolicyCoeff = null;
    private AppPolicy mAppPolicy = null;
    private DeviceBrightnessPolicy mDeviceBrightnessPolicy = null;
    private PanelMaxNitList mPanelMaxNitList = null;
    private BrightStatePolicy mBrightStatePolicy = null;
    private int MAX_DISPLAY_NUM = 2;
    private int DEFAULT_BRIGHT_STATE_THRESHOLD_LUX = 20000;

    public static synchronized VivoBrightnessPolicyConfig getInstance() {
        if (mBrightnessPolicyConfig == null) {
            synchronized (VivoBrightnessPolicyConfig.class) {
                if (mBrightnessPolicyConfig == null) {
                    mBrightnessPolicyConfig = new VivoBrightnessPolicyConfig();
                }
            }
        }
        return mBrightnessPolicyConfig;
    }

    private VivoBrightnessPolicyConfig() {
        mPanelType = !mPanelType.startsWith("tft") ? "oled" : "lcd";
        mDeviceType = !mDeviceType.startsWith("tablet") ? "phone" : "tablet";
        if ("lcd".equals(mPanelType) && "tablet".equals(mDeviceType)) {
            VSlog.d(TAG, "device type " + mDeviceType);
            mDeviceType = "phone";
        }
        loadConfig();
    }

    private void loadConfig() {
        try {
            String fileContent = VivoLcmUtils.readJson(LcmContext.VIVO_BRIGHTNESS_POLICY_CONFIG_PATH);
            mConfigObject = new JSONObject(fileContent);
            mConfigVersion = mConfigObject.getString("Version");
            if (mConfigVersion != null && mConfigObject.getString("Debug") != null) {
                mDebug = mConfigObject.getString("Debug").equals("true");
            }
            VSlog.d(TAG, "Config file version " + mConfigVersion + ", debug status " + mDebug);
            if ("lcd".equals(mPanelType)) {
                mPanelMaxNit = 2000;
            }
            VSlog.d(TAG, "Max nit property value: " + mPanelMaxNit + ", device type " + mDeviceType);
            this.mDeviceBrightnessPolicy = new DeviceBrightnessPolicy(mConfigObject, mDeviceType, mPanelType, mPanelMaxNit);
            mPolicyConfigStatus = this.mDeviceBrightnessPolicy.getDeviceBrightnessPolicyStatus();
            if (!mPolicyConfigStatus) {
                VSlog.e(TAG, "Failed to parse device brightness policy content.");
                return;
            }
            int appPolicyIndex = this.mDeviceBrightnessPolicy.getAppPolicyIndex();
            this.mAppPolicy = new AppPolicy(mConfigObject, appPolicyIndex);
            mPolicyConfigStatus = this.mAppPolicy.getAppPolicyConfigStatus();
            if (!mPolicyConfigStatus) {
                VSlog.e(TAG, "Failed to parse app policy content.");
                return;
            }
            this.mPolicyCoeff = new PolicyCoeff(mConfigObject);
            mPolicyConfigStatus = this.mPolicyCoeff.getPolicyCoeffConfigStatus();
            if (!mPolicyConfigStatus) {
                VSlog.e(TAG, "Failed to parse policy coeff content.");
                return;
            }
            mPolicyConfigStatus = true;
            if (mConfigObject.has("panelMaxNitList")) {
                this.mPanelMaxNitList = new PanelMaxNitList();
            }
            if (mConfigObject.has(BRIGHTNESS_CONFIG_OBJECT_BRIGHT_STATE_POLICY)) {
                this.mBrightStatePolicy = new BrightStatePolicy(mConfigObject);
            }
        } catch (JSONException e) {
            VSlog.e(TAG, "Failed to parse config file, exception: " + e);
            mPolicyConfigStatus = false;
        }
    }

    public int getPanelNameMaxNit() {
        if (this.mPanelMaxNitList != null) {
            return this.mPanelMaxNitList.getPanelNameMaxNit();
        }
        return -1;
    }

    public int getCoeffInfoIndex(String controlMode, int level) {
        return this.mDeviceBrightnessPolicy.getCoeffInfoIndex(controlMode, level);
    }

    public boolean getBrightnessPolicyV2Flag() {
        return LcmFeature.mSupportBrightnessPolicyV2;
    }

    public int getAppPolicyLevel(String[] inputAppTypeList) {
        return this.mAppPolicy.getAppPolicyLevel(inputAppTypeList);
    }

    public int getSingleAppInfoPolicyLevel(String infoProperty) {
        return this.mAppPolicy.getSingleAppInfoPolicyLevel(infoProperty);
    }

    public int getMaxNitLimit(String controlMode, String inputAppActivity, String[] inputAppInfoList, int lux, boolean useSpecialMaxNit) {
        return this.mDeviceBrightnessPolicy.getMaxNitLimit(controlMode, inputAppActivity, inputAppInfoList, lux, useSpecialMaxNit);
    }

    public int getMinNitLimit(String controlMode, String inputAppActivity, String[] inputAppInfoList, boolean darkColorModeState) {
        return this.mDeviceBrightnessPolicy.getMinNitLimit(controlMode, inputAppActivity, inputAppInfoList, darkColorModeState);
    }

    public void getPolicyTwoCoeff(int coeffArrayIndex, int coeffIntervalIndex, String[] twoCoeff) throws JSONException {
        this.mPolicyCoeff.getPolicyTwoCoeff(coeffArrayIndex, coeffIntervalIndex, twoCoeff);
    }

    public int getPolicyCoeffIntervalIndex(int coeffArrayIndex, int nitValue) {
        return this.mPolicyCoeff.getPolicyCoeffIntervalIndex(coeffArrayIndex, nitValue);
    }

    public boolean getPolicyEnableStatus() {
        return mPolicyConfigStatus;
    }

    public int getOledHighBrightnessStartPoint() {
        return this.mDeviceBrightnessPolicy.getOledHighBrightnessStartPoint();
    }

    public int getDisplayThresholdLux(int displayIndex) {
        int value = this.DEFAULT_BRIGHT_STATE_THRESHOLD_LUX;
        if (this.mBrightStatePolicy != null) {
            int value2 = this.mBrightStatePolicy.getDisplayThresholdLux(displayIndex);
            return value2;
        }
        return value;
    }

    public boolean getBrightStatePolicyEnabled(int type, String name) {
        if (this.mBrightStatePolicy == null) {
            return true;
        }
        boolean state = this.mBrightStatePolicy.getBrightStatePolicyEnabled(type, name);
        return state;
    }

    public int getMaxControlModeLevel() {
        return this.mDeviceBrightnessPolicy.getMaxControlModeLevel();
    }

    class PanelMaxNitList {
        private static final String PANEL_MAX_NIT_LIST = "panelMaxNitList";
        private JSONArray mPanelMaxNitListArray;

        PanelMaxNitList() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public int getPanelNameMaxNit() throws JSONException {
            int maxNit = -1;
            String panelName = VivoLcmUtils.getLcmPanelName();
            try {
                this.mPanelMaxNitListArray = VivoBrightnessPolicyConfig.mConfigObject.getJSONArray(PANEL_MAX_NIT_LIST);
                for (int i = 0; i < this.mPanelMaxNitListArray.length(); i++) {
                    JSONObject obj = this.mPanelMaxNitListArray.getJSONObject(i);
                    if (panelName.equals(obj.getString("panelName"))) {
                        maxNit = obj.getInt("maxNit");
                        VSlog.d(VivoBrightnessPolicyConfig.TAG, "set max nit = " + maxNit);
                        if (VivoBrightnessPolicyConfig.mDebug) {
                            VSlog.d(VivoBrightnessPolicyConfig.TAG, "Get panel name = " + VivoLcmUtils.getLcmPanelName());
                        }
                        return maxNit;
                    }
                }
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Exception " + e + " when get panel max nit List.");
            }
            return maxNit;
        }
    }

    public int getDcPulseAppMaxNit(String[] inputAppInfoList, int lux) {
        return this.mDeviceBrightnessPolicy.getDcPulseAppMaxNit(inputAppInfoList, lux);
    }

    class AppPolicy {
        private boolean mAppPolicyConfigStatus;
        private JSONArray mAppPolicyInfoArray;
        private final Map<String, Integer> mAppPolicyLevelMap = new HashMap();
        private String[] mAppTypeList = {"appName", "appSubtype", "appType", "appSupertype"};

        public AppPolicy(JSONObject configObject, int policyIndex) throws JSONException {
            this.mAppPolicyConfigStatus = false;
            try {
                JSONArray appPolicyArray = configObject.getJSONArray(VivoBrightnessPolicyConfig.BRIGHTNESS_CONFIG_OBJECT_APP_POLICY);
                if (policyIndex >= appPolicyArray.length()) {
                    VSlog.e(VivoBrightnessPolicyConfig.TAG, "App policy level index " + policyIndex + " is out of range.");
                    this.mAppPolicyConfigStatus = false;
                    return;
                }
                this.mAppPolicyInfoArray = appPolicyArray.getJSONObject(policyIndex).getJSONArray("appPolicyInfo");
                for (int i = 0; i < this.mAppPolicyInfoArray.length(); i++) {
                    for (int j = 0; j < this.mAppTypeList.length; j++) {
                        if (processAppPolicyInfo(i, this.mAppTypeList[j]) != 0) {
                            VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to parse app policy info, index " + i + ", type " + this.mAppTypeList[j]);
                            this.mAppPolicyConfigStatus = false;
                            return;
                        }
                    }
                }
                this.mAppPolicyConfigStatus = true;
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to init AppPolicy, exception: " + e);
                this.mAppPolicyConfigStatus = false;
            }
        }

        public int getAppPolicyLevel(String[] inputAppTypeList) {
            if (inputAppTypeList.length > this.mAppTypeList.length) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Invalid parameter.");
                return -1;
            }
            for (int i = 0; i < inputAppTypeList.length; i++) {
                if (this.mAppPolicyLevelMap.containsKey(inputAppTypeList[i])) {
                    return this.mAppPolicyLevelMap.get(inputAppTypeList[i]).intValue();
                }
            }
            if (this.mAppPolicyLevelMap.get("others") != null) {
                return this.mAppPolicyLevelMap.get("others").intValue();
            }
            return -1;
        }

        private int processAppPolicyInfo(int infoIndex, String infoProperty) throws JSONException {
            try {
                JSONObject obj = this.mAppPolicyInfoArray.getJSONObject(infoIndex);
                int level = obj.getInt("level");
                if (obj.has(infoProperty)) {
                    JSONArray appPropertyArray = obj.getJSONArray(infoProperty);
                    for (int i = 0; i < appPropertyArray.length(); i++) {
                        String key = appPropertyArray.getString(i);
                        if (this.mAppPolicyLevelMap.containsKey(key)) {
                            VSlog.d(VivoBrightnessPolicyConfig.TAG, "Property key " + key + " already exists, please check config.");
                        }
                        this.mAppPolicyLevelMap.put(key, Integer.valueOf(level));
                    }
                    return 0;
                }
                return 0;
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to parse AppPolicyInfo, exception: " + e);
                return -1;
            }
        }

        public int getSingleAppInfoPolicyLevel(String infoProperty) {
            if (this.mAppPolicyLevelMap.containsKey(infoProperty)) {
                return this.mAppPolicyLevelMap.get(infoProperty).intValue();
            }
            return -1;
        }

        public boolean getAppPolicyConfigStatus() {
            return this.mAppPolicyConfigStatus;
        }
    }

    class DeviceBrightnessPolicy {
        private static final String DELIMITER = "_";
        private static final String DEVICE_OBJECT_KEY_APP_MAX_NIT_LIMIT = "appMaxNitLimit";
        private static final String DEVICE_OBJECT_KEY_APP_MAX_NIT_LIMIT_SPECIAL = "appMaxNitLimitSpecial";
        private static final String DEVICE_OBJECT_KEY_APP_MAX_NIT_LIMIT_STATUS = "appMaxNitLimitStatus";
        private static final String DEVICE_OBJECT_KEY_APP_MIN_NIT_LIMIT = "appMinNitLimit";
        private static final String DEVICE_OBJECT_KEY_APP_POLICY_INDEX = "appPolicyIndex";
        private static final String DEVICE_OBJECT_KEY_BRIGHTNESS_START_POINT = "oledHighBrightnessStartPoint";
        private static final String DEVICE_OBJECT_KEY_COEFF_INFO = "coeffInfo";
        private static final String DEVICE_OBJECT_KEY_DARK_MODE_MAX_NIT_LIMIT = "darkModeMaxNitLimit";
        private static final String DEVICE_OBJECT_KEY_DC_APP_MAX_NIT_LIMIT = "dcAppMaxNitLimit";
        private static final String DEVICE_OBJECT_KEY_DC_APP_MAX_NIT_LIMIT_STATUS = "dcAppMaxNitLimitStatus";
        private static final String DEVICE_OBJECT_KEY_DEVICE_TYPE = "deviceType";
        private static final String DEVICE_OBJECT_KEY_INDOOR_MAX_NIT_LIMIT = "indoorMaxNitLimit";
        private static final String DEVICE_OBJECT_KEY_MAX_NIT_LIMIT = "controlModeMaxNitLimit";
        private static final String DEVICE_OBJECT_KEY_MAX_NIT_LIMIT_SPECIAL = "controlModeMaxNitLimitSpecial";
        private static final String DEVICE_OBJECT_KEY_PANEL_MAX_NIT = "panelMaxNit";
        private static final String DEVICE_OBJECT_KEY_PANEL_TYPE = "panelType";
        private static final String DEVICE_OBJECT_KEY_POLICY_VERSION = "policyVersion";
        private int mAppPolicyIndex;
        private int mBrightnessStartPoint;
        private int mDarkModeMaxNitLimit;
        private int mDcPulseDefaultMaxnit;
        private boolean mDeviceBrightnessPolicyStatus;
        private JSONObject mDeviceObject;
        private String mDeviceType;
        private int mPanelMaxNit;
        private String mPanelType;
        private static String[] mOthersAppInfoList = {"others", "-1", "-1", "-1"};
        private static int mMaxControlModeLevel = -1;
        private final Map<String, Integer> mCoefficientIndexMap = new HashMap();
        private String[] mAppTypeList = {"appName", "appSubtype", "appType", "appSupertype"};
        private int mDefaultIndoorMaxNitLimit = 500;
        private int mIndoorMaxNitLimit = -1;

        /* JADX WARN: Unreachable blocks removed: 2, instructions: 2 */
        public DeviceBrightnessPolicy(JSONObject configObject, String deviceType, String panelType, int panelMaxNit) throws JSONException {
            this.mDeviceBrightnessPolicyStatus = false;
            this.mBrightnessStartPoint = -1;
            this.mDcPulseDefaultMaxnit = ProcessList.SERVICE_B_ADJ;
            this.mDeviceType = deviceType;
            this.mPanelType = panelType;
            this.mPanelMaxNit = panelMaxNit;
            boolean matched = false;
            try {
                JSONArray deviceArray = configObject.getJSONArray(VivoBrightnessPolicyConfig.BRIGHTNESS_CONFIG_OBJECT_DEVICE_POLICY);
                for (int i = 0; i < deviceArray.length(); i++) {
                    JSONObject obj = deviceArray.getJSONObject(i);
                    if (this.mDeviceType.equals(obj.getString("deviceType")) && this.mPanelType.equals(obj.getString(DEVICE_OBJECT_KEY_PANEL_TYPE)) && this.mPanelMaxNit == obj.getInt(DEVICE_OBJECT_KEY_PANEL_MAX_NIT)) {
                        if (LcmFeature.mSupportBrightnessPolicyV2) {
                            if ((obj.has(DEVICE_OBJECT_KEY_POLICY_VERSION) && LcmFeature.BRIGHTNESS_POLICY_VERSION_2.equals(obj.getString(DEVICE_OBJECT_KEY_POLICY_VERSION))) || "lcd".equals(this.mPanelType)) {
                                VSlog.d(VivoBrightnessPolicyConfig.TAG, "Policy version 2.0 matched.");
                            }
                        }
                        this.mDeviceObject = obj;
                        matched = true;
                        VSlog.i(VivoBrightnessPolicyConfig.TAG, "DeviceBrightnessPolicy Config matched, index: " + i);
                        break;
                    }
                }
                if (!matched) {
                    VSlog.i(VivoBrightnessPolicyConfig.TAG, "DeviceBrightnessPolicy Config failed to matched, use default index: 0");
                    this.mDeviceObject = deviceArray.getJSONObject(0);
                }
                if (this.mDeviceObject.has(VivoBrightnessPolicyConfig.BRIGHTNESS_CONFIG_PROPERTY_ACTUAL_PANEL_MAX_NIT)) {
                    this.mPanelMaxNit = this.mDeviceObject.getInt(VivoBrightnessPolicyConfig.BRIGHTNESS_CONFIG_PROPERTY_ACTUAL_PANEL_MAX_NIT);
                    VSlog.d(VivoBrightnessPolicyConfig.TAG, "Config has property actualPanelMaxNit, value " + this.mPanelMaxNit);
                }
                if (this.mDeviceObject.has(DEVICE_OBJECT_KEY_BRIGHTNESS_START_POINT)) {
                    this.mBrightnessStartPoint = this.mDeviceObject.getInt(DEVICE_OBJECT_KEY_BRIGHTNESS_START_POINT);
                }
                this.mDeviceBrightnessPolicyStatus = init();
                this.mDcPulseDefaultMaxnit = getDcPulseAppMaxNit(mOthersAppInfoList, 1000);
                VSlog.i(VivoBrightnessPolicyConfig.TAG, "Get DC state app max default value " + this.mDcPulseDefaultMaxnit);
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to parse DeviceBrightnessPolicy, exception: " + e);
                this.mDeviceBrightnessPolicyStatus = false;
            }
        }

        private boolean init() {
            try {
                this.mAppPolicyIndex = this.mDeviceObject.getInt(DEVICE_OBJECT_KEY_APP_POLICY_INDEX);
                this.mDarkModeMaxNitLimit = this.mDeviceObject.getInt(DEVICE_OBJECT_KEY_DARK_MODE_MAX_NIT_LIMIT);
                if (this.mDeviceObject.has(DEVICE_OBJECT_KEY_INDOOR_MAX_NIT_LIMIT)) {
                    getIndoorMaxNitLimit();
                } else if ("oled".equals(this.mPanelType)) {
                    this.mIndoorMaxNitLimit = this.mDefaultIndoorMaxNitLimit;
                } else if ("lcd".equals(this.mPanelType)) {
                    this.mIndoorMaxNitLimit = 2000;
                }
                boolean ret = initCoeffInfo();
                return ret;
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to parse properties, exception: " + e);
                return false;
            }
        }

        private boolean initCoeffInfo() throws JSONException {
            try {
                JSONArray coeffInfoArray = this.mDeviceObject.getJSONArray(DEVICE_OBJECT_KEY_COEFF_INFO);
                for (int i = 0; i < coeffInfoArray.length(); i++) {
                    JSONObject obj = coeffInfoArray.getJSONObject(i);
                    String controlMode = obj.getString("controlMode");
                    int level = obj.getInt("level");
                    int coeffIndex = obj.getInt("coeffIndex");
                    String mapKey = controlMode + DELIMITER + Integer.toString(level);
                    if (this.mCoefficientIndexMap.containsKey(mapKey)) {
                        VSlog.d(VivoBrightnessPolicyConfig.TAG, "Properties control mode " + controlMode + ", level " + level + ", already exist, please check.");
                    }
                    this.mCoefficientIndexMap.put(mapKey, Integer.valueOf(coeffIndex));
                    mMaxControlModeLevel = mMaxControlModeLevel < level ? level : mMaxControlModeLevel;
                }
                return true;
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to parse properties, exception: " + e);
                return false;
            }
        }

        /* JADX WARN: Removed duplicated region for block: B:7:0x0013  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        private int getControlModeMaxNitLimit(java.lang.String r8, int r9, boolean r10) throws org.json.JSONException {
            /*
                r7 = this;
                int r0 = r7.mPanelMaxNit
                java.lang.String r1 = "VivoBrightnessPolicyConfig"
                java.lang.String r2 = "controlModeMaxNitLimitSpecial"
                if (r10 == 0) goto L13
                org.json.JSONObject r3 = r7.mDeviceObject     // Catch: org.json.JSONException -> L62
                boolean r3 = r3.has(r2)     // Catch: org.json.JSONException -> L62
                if (r3 == 0) goto L13
                r3 = r2
                goto L16
            L13:
                java.lang.String r3 = "controlModeMaxNitLimit"
            L16:
                if (r10 == 0) goto L25
                org.json.JSONObject r4 = r7.mDeviceObject     // Catch: org.json.JSONException -> L62
                boolean r2 = r4.has(r2)     // Catch: org.json.JSONException -> L62
                if (r2 == 0) goto L25
                java.lang.String r2 = "Get control mode special max nit limit."
                vivo.util.VSlog.d(r1, r2)     // Catch: org.json.JSONException -> L62
            L25:
                org.json.JSONObject r2 = r7.mDeviceObject     // Catch: org.json.JSONException -> L62
                org.json.JSONArray r2 = r2.getJSONArray(r3)     // Catch: org.json.JSONException -> L62
                r4 = 0
            L2c:
                int r5 = r2.length()     // Catch: org.json.JSONException -> L62
                if (r4 >= r5) goto L61
                org.json.JSONObject r5 = r2.getJSONObject(r4)     // Catch: org.json.JSONException -> L62
                java.lang.String r6 = "controlMode"
                java.lang.String r6 = r5.getString(r6)     // Catch: org.json.JSONException -> L62
                boolean r6 = r8.equals(r6)     // Catch: org.json.JSONException -> L62
                if (r6 == 0) goto L5e
                java.lang.String r6 = "luxLowerLimit"
                int r6 = r5.getInt(r6)     // Catch: org.json.JSONException -> L62
                if (r9 < r6) goto L5e
                java.lang.String r6 = "luxUpperLimit"
                int r6 = r5.getInt(r6)     // Catch: org.json.JSONException -> L62
                if (r9 > r6) goto L5e
                java.lang.String r6 = "maxNit"
                int r1 = r5.getInt(r6)     // Catch: org.json.JSONException -> L62
                r0 = r1
                goto L61
            L5e:
                int r4 = r4 + 1
                goto L2c
            L61:
                goto L83
            L62:
                r2 = move-exception
                java.lang.StringBuilder r3 = new java.lang.StringBuilder
                r3.<init>()
                java.lang.String r4 = "Exception "
                java.lang.StringBuilder r3 = r3.append(r4)
                java.lang.StringBuilder r3 = r3.append(r2)
                java.lang.String r4 = " when getting control mode max nit. Use default value "
                java.lang.StringBuilder r3 = r3.append(r4)
                java.lang.StringBuilder r3 = r3.append(r0)
                java.lang.String r3 = r3.toString()
                vivo.util.VSlog.e(r1, r3)
            L83:
                return r0
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.brightness.VivoBrightnessPolicyConfig.DeviceBrightnessPolicy.getControlModeMaxNitLimit(java.lang.String, int, boolean):int");
        }

        private void getIndoorMaxNitLimit() {
            try {
                this.mIndoorMaxNitLimit = this.mDeviceObject.getInt(DEVICE_OBJECT_KEY_INDOOR_MAX_NIT_LIMIT);
                if (this.mIndoorMaxNitLimit < 1) {
                    VSlog.d(VivoBrightnessPolicyConfig.TAG, "IndoorMaxNitLimit: " + this.mIndoorMaxNitLimit + ",value looks unusual. Use default value: " + this.mDefaultIndoorMaxNitLimit);
                    this.mIndoorMaxNitLimit = this.mDefaultIndoorMaxNitLimit;
                }
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Exception " + e + "when getting indoor max nit");
            }
        }

        /* JADX WARN: Multi-variable type inference failed */
        /* JADX WARN: Removed duplicated region for block: B:13:0x0032  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        private int getAppMaxNitLimit(java.lang.String r23, java.lang.String[] r24, int r25, boolean r26) throws org.json.JSONException {
            /*
                Method dump skipped, instructions count: 449
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.brightness.VivoBrightnessPolicyConfig.DeviceBrightnessPolicy.getAppMaxNitLimit(java.lang.String, java.lang.String[], int, boolean):int");
        }

        /* JADX INFO: Access modifiers changed from: private */
        public int getDcPulseAppMaxNit(String[] inputAppInfoList, int lux) throws JSONException {
            String dcAppMaxNitStatus;
            String dcAppMaxNitStatus2;
            int dcPulseAppMaxNit = this.mPanelMaxNit;
            int i = this.mPanelMaxNit;
            try {
                dcAppMaxNitStatus = this.mDeviceObject.has(DEVICE_OBJECT_KEY_DC_APP_MAX_NIT_LIMIT_STATUS) ? this.mDeviceObject.getString(DEVICE_OBJECT_KEY_DC_APP_MAX_NIT_LIMIT_STATUS) : "false";
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Exception " + e + " when getting app dc max nit. Use default value " + dcPulseAppMaxNit);
            }
            if (!dcAppMaxNitStatus.equals("true")) {
                return dcPulseAppMaxNit;
            }
            JSONArray dcAppMaxNitInfoArray = this.mDeviceObject.getJSONArray(DEVICE_OBJECT_KEY_DC_APP_MAX_NIT_LIMIT);
            for (int i2 = 0; i2 < dcAppMaxNitInfoArray.length(); i2++) {
                JSONObject obj = dcAppMaxNitInfoArray.getJSONObject(i2);
                int luxLowerLimit = obj.getInt("luxLowerLimit");
                int luxUpperLimit = obj.getInt("luxUpperLimit");
                int j = 0;
                while (j < this.mAppTypeList.length) {
                    if (!obj.has(this.mAppTypeList[j])) {
                        dcAppMaxNitStatus2 = dcAppMaxNitStatus;
                    } else {
                        JSONArray appInfoArray = obj.getJSONArray(this.mAppTypeList[j]);
                        int m = 0;
                        while (m < appInfoArray.length()) {
                            String dcAppMaxNitStatus3 = dcAppMaxNitStatus;
                            if (!appInfoArray.getString(m).equals(inputAppInfoList[j]) || lux < luxLowerLimit || lux > luxUpperLimit) {
                                m++;
                                dcAppMaxNitStatus = dcAppMaxNitStatus3;
                            } else {
                                int dcPulseAppMaxNit2 = obj.getInt("maxNit");
                                VSlog.d(VivoBrightnessPolicyConfig.TAG, "Get matched dcPulseAppMaxNit " + dcPulseAppMaxNit2 + " for APP type " + this.mAppTypeList[j] + ", lux " + lux);
                                return dcPulseAppMaxNit2;
                            }
                        }
                        dcAppMaxNitStatus2 = dcAppMaxNitStatus;
                    }
                    j++;
                    dcAppMaxNitStatus = dcAppMaxNitStatus2;
                }
            }
            if (0 == 0 && lux >= 0 && lux <= 1999) {
                return this.mDcPulseDefaultMaxnit;
            }
            return dcPulseAppMaxNit;
        }

        public int getMaxNitLimit(String controlMode, String inputAppActivity, String[] inputAppInfoList, int lux, boolean useSpecialMaxNit) throws JSONException {
            int maxNit = this.mPanelMaxNit;
            int controlModeMaxNit = getControlModeMaxNitLimit(controlMode, lux, useSpecialMaxNit);
            int appMaxNit = getAppMaxNitLimit(inputAppActivity, inputAppInfoList, lux, useSpecialMaxNit);
            int maxNit2 = controlModeMaxNit < maxNit ? controlModeMaxNit : maxNit;
            return appMaxNit < maxNit2 ? appMaxNit : maxNit2;
        }

        private int getAppMinNitLimit(String inputAppActivity, String[] inputAppInfoList, boolean darkColorModeState) throws JSONException {
            String str = "appActivity";
            try {
            } catch (JSONException e) {
                e = e;
            }
            if (!this.mDeviceObject.has(DEVICE_OBJECT_KEY_APP_MIN_NIT_LIMIT)) {
                return 0;
            }
            JSONArray appMinNitInfoArray = this.mDeviceObject.getJSONArray(DEVICE_OBJECT_KEY_APP_MIN_NIT_LIMIT);
            for (int i = 0; i < appMinNitInfoArray.length(); i++) {
                JSONObject obj = appMinNitInfoArray.getJSONObject(i);
                boolean darkColorModeStateFromConfig = "true".equals(obj.getString("darkColorModeState"));
                if (obj.has(str)) {
                    JSONArray appActivityArray = obj.getJSONArray(str);
                    for (int j = 0; j < appActivityArray.length(); j++) {
                        try {
                            if (inputAppActivity.equals(appActivityArray.getString(j)) && darkColorModeStateFromConfig == darkColorModeState) {
                                int appMinNit = obj.getInt("minNit");
                                VSlog.d(VivoBrightnessPolicyConfig.TAG, "Get matched min nit limit " + appMinNit + " for activity , dark color mode state  " + darkColorModeState);
                                return appMinNit;
                            }
                        } catch (JSONException e2) {
                            e = e2;
                            VSlog.e(VivoBrightnessPolicyConfig.TAG, "Exception " + e + " when getting app min nit. Use default value 0");
                            return 0;
                        }
                    }
                }
                int k = 0;
                while (k < this.mAppTypeList.length) {
                    if (obj.has(this.mAppTypeList[k])) {
                        JSONArray appInfoArray = obj.getJSONArray(this.mAppTypeList[k]);
                        int m = 0;
                        while (m < appInfoArray.length()) {
                            String str2 = str;
                            if (!appInfoArray.getString(m).equals(inputAppInfoList[k]) || darkColorModeStateFromConfig != darkColorModeState) {
                                m++;
                                str = str2;
                            } else {
                                int appMinNit2 = obj.getInt("minNit");
                                VSlog.d(VivoBrightnessPolicyConfig.TAG, "Get matched min nit limit " + appMinNit2 + " for APP info " + this.mAppTypeList[k] + ", dark color mode state " + darkColorModeState);
                                return appMinNit2;
                            }
                        }
                    }
                    k++;
                    str = str;
                }
            }
            return 0;
        }

        public int getMinNitLimit(String controlMode, String inputAppActivity, String[] inputAppInfoList, boolean darkColorModeState) throws JSONException {
            int appMinNit = getAppMinNitLimit(inputAppActivity, inputAppInfoList, darkColorModeState);
            return appMinNit;
        }

        public int getCoeffInfoIndex(String controlMode, int level) {
            String mapKey = controlMode + DELIMITER + Integer.toString(level);
            if (this.mCoefficientIndexMap.get(mapKey) != null) {
                return this.mCoefficientIndexMap.get(mapKey).intValue();
            }
            return -1;
        }

        public int getAppPolicyIndex() {
            return this.mAppPolicyIndex;
        }

        public boolean getDeviceBrightnessPolicyStatus() {
            return this.mDeviceBrightnessPolicyStatus;
        }

        public int getOledHighBrightnessStartPoint() {
            return this.mBrightnessStartPoint;
        }

        public int getMaxControlModeLevel() {
            return mMaxControlModeLevel;
        }
    }

    class PolicyCoeff {
        private JSONArray mPolicyCoeffArray;
        int mPolicyCoeffArrayLength;
        private boolean mPolicyCoeffConfigStatus;

        public PolicyCoeff(JSONObject configObject) {
            this.mPolicyCoeffConfigStatus = false;
            try {
                this.mPolicyCoeffArray = configObject.getJSONArray(VivoBrightnessPolicyConfig.BRIGHTNESS_CONFIG_OBJECT_POLICY_COEFF);
                this.mPolicyCoeffArrayLength = this.mPolicyCoeffArray.length();
                this.mPolicyCoeffConfigStatus = true;
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to parse PolicyCoeff, exception: " + e);
                this.mPolicyCoeffConfigStatus = false;
            }
        }

        public void getPolicyTwoCoeff(int coeffArrayIndex, int coeffIntervalIndex, String[] twoCoeff) throws JSONException {
            try {
                JSONArray coeffArray = this.mPolicyCoeffArray.getJSONObject(coeffArrayIndex).getJSONArray("coeff");
                JSONObject obj = coeffArray.getJSONObject(coeffIntervalIndex);
                twoCoeff[0] = obj.getString("coeffA");
                twoCoeff[1] = obj.getString("coeffB");
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to get policy coeffs, exception: " + e);
            }
        }

        public int getPolicyCoeffIntervalIndex(int coeffArrayIndex, int nitValue) throws JSONException {
            try {
                JSONArray coeffArray = this.mPolicyCoeffArray.getJSONObject(coeffArrayIndex).getJSONArray("coeff");
                for (int i = 0; i < coeffArray.length(); i++) {
                    JSONObject obj = coeffArray.getJSONObject(i);
                    if (nitValue >= obj.getInt("nitLowerLimit") && nitValue <= obj.getInt("nitUpperLimit")) {
                        return i;
                    }
                }
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to get policy coeff interval index for array " + coeffArrayIndex + ", exception: " + e);
            }
            VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to get policy coeff interval index for array " + coeffArrayIndex + ", nit " + nitValue);
            return -1;
        }

        public boolean getPolicyCoeffConfigStatus() {
            return this.mPolicyCoeffConfigStatus;
        }
    }

    class BrightStatePolicy {
        private static final String BRIGHTNESS_CONFIG_PROPERTY_BRIGHTHT_STATE_ACTIVITY = "brightStatePolicyActivityBlackList";
        private static final String BRIGHTNESS_CONFIG_PROPERTY_BRIGHTHT_STATE_APP_NAME = "brightStatePolicyAppNameBlackList";
        private static final String BRIGHTNESS_CONFIG_PROPERTY_DISPLAY_0_THRESHOLD_LUX = "primaryDisplayThresholdLux";
        private static final String BRIGHTNESS_CONFIG_PROPERTY_DISPLAY_1_THRESHOLD_LUX = "secondaryDisplayThresholdLux";
        private List<String> mBrightStatePolicyActivityBlackList;
        private List<String> mBrightStatePolicyAppBlackList;
        private JSONObject mBrightStatePolicyObject;
        private int primaryDisplayThresholdLux;
        private int secondaryDisplayThresholdLux;

        public BrightStatePolicy(JSONObject configObject) {
            this.primaryDisplayThresholdLux = VivoBrightnessPolicyConfig.this.DEFAULT_BRIGHT_STATE_THRESHOLD_LUX;
            this.secondaryDisplayThresholdLux = VivoBrightnessPolicyConfig.this.DEFAULT_BRIGHT_STATE_THRESHOLD_LUX;
            this.mBrightStatePolicyActivityBlackList = new ArrayList();
            this.mBrightStatePolicyAppBlackList = new ArrayList();
            try {
                this.mBrightStatePolicyObject = configObject.getJSONObject(VivoBrightnessPolicyConfig.BRIGHTNESS_CONFIG_OBJECT_BRIGHT_STATE_POLICY);
                this.primaryDisplayThresholdLux = this.mBrightStatePolicyObject.getInt(BRIGHTNESS_CONFIG_PROPERTY_DISPLAY_0_THRESHOLD_LUX);
                this.secondaryDisplayThresholdLux = this.mBrightStatePolicyObject.getInt(BRIGHTNESS_CONFIG_PROPERTY_DISPLAY_1_THRESHOLD_LUX);
                this.mBrightStatePolicyActivityBlackList = getConfigList(this.mBrightStatePolicyObject, BRIGHTNESS_CONFIG_PROPERTY_BRIGHTHT_STATE_ACTIVITY);
                this.mBrightStatePolicyAppBlackList = getConfigList(this.mBrightStatePolicyObject, BRIGHTNESS_CONFIG_PROPERTY_BRIGHTHT_STATE_APP_NAME);
                VSlog.d(VivoBrightnessPolicyConfig.TAG, "display 0 lux threshold " + this.primaryDisplayThresholdLux + ", display 1 lux threshold " + this.secondaryDisplayThresholdLux);
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to parse bright state policy, exception: " + e);
            }
        }

        private List<String> getConfigList(JSONObject configObject, String arrayListName) throws JSONException {
            List<String> resultList = new ArrayList<>();
            try {
                JSONArray nameList = configObject.getJSONArray(arrayListName);
                for (int i = 0; i < nameList.length(); i++) {
                    resultList.add(nameList.getString(i));
                    VSlog.d(VivoBrightnessPolicyConfig.TAG, "Get name " + nameList.getString(i));
                }
            } catch (JSONException e) {
                VSlog.e(VivoBrightnessPolicyConfig.TAG, "Failed to parse config list name, exception: " + e);
            }
            return resultList;
        }

        public int getDisplayThresholdLux(int displayIndex) {
            if (displayIndex >= 0 && displayIndex < VivoBrightnessPolicyConfig.this.MAX_DISPLAY_NUM) {
                return displayIndex == 0 ? this.primaryDisplayThresholdLux : this.secondaryDisplayThresholdLux;
            }
            VSlog.d(VivoBrightnessPolicyConfig.TAG, "Invalid display index " + displayIndex);
            return VivoBrightnessPolicyConfig.this.DEFAULT_BRIGHT_STATE_THRESHOLD_LUX;
        }

        public boolean getBrightStatePolicyEnabled(int type, String name) {
            if (VivoBrightnessPolicyConfig.BRIGHTNESS_POLICY_TYPE_NAME_ACTIVITY == type) {
                return !this.mBrightStatePolicyActivityBlackList.contains(name);
            }
            if (VivoBrightnessPolicyConfig.BRIGHTNESS_POLICY_TYPE_NAME_APP == type) {
                return !this.mBrightStatePolicyAppBlackList.contains(name);
            }
            return true;
        }
    }
}
