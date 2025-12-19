package com.android.server.display.brightness.sre;

import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.display.common.utils.VivoTemperature;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoSreDisplayPolicy {
    private static final String TAG = "VivoSreDisplayPolicy";
    private int mDisplayId;
    private int mCurBatteryPercent = -1;
    private int mCurBatteryTemperature = 300;
    private int mCurBoardTemperature = -1;
    private String mCurPackage = "unknow";
    private int mCurPulseLevel = -1;
    private boolean mBatteryLimitSupport = false;
    private boolean mBatteryTemperatureSupport = false;
    private int mCurBatteryLimitHbmLevel = -1;
    private int[] mBatteryPercent = null;
    private int[] mBatteryLimitHbmLevel = null;
    private BatteryTemperatureUnit[] mBatteryTemperatureUnit = null;
    private boolean mPackageLimitSupport = false;
    private int mCurPackageLimitHbmLevel = -1;
    private HashMap<String, Integer> mPackageLimitMap = null;
    private boolean mBoardTemperatureLimitSupport = false;
    private int mCurBoardTemperatureLimitHbmLevel = -1;
    private int[] mHbmLimitBoardTemperature = null;
    private int[] mBoardTemperatureLimitHbmLevel = null;
    private boolean mPulseLimitSupport = false;
    private int mCurPulseLimitHbmLevel = -1;
    private int[] mPulseLevel = null;
    private int[] mPulseLimitHbmLevel = null;
    private boolean mCpuLimitFreqSupport = false;
    private ArrayList<Integer> mCpuList = null;
    private long[] mCpuMaxFreq = null;
    private boolean mIsCpuFreqLimited = false;
    private long mCurCpuLimitFreq = -1;
    private int[] mCpuLimitHbmBrightness = null;
    private long[] mCpuLimitFreq = null;

    private class BatteryTemperatureUnit {
        int[] sBatteryLimitHbmLevel;
        int[] sBatteryPercent;
        int sLowerLimitTemperature;
        int sUpperLimitTemperature;

        private BatteryTemperatureUnit() {
            this.sUpperLimitTemperature = 300;
            this.sLowerLimitTemperature = VivoTemperature.INVALID_TEMP_VALUE;
            this.sBatteryPercent = null;
            this.sBatteryLimitHbmLevel = null;
        }
    }

    public VivoSreDisplayPolicy(int displayId, JSONObject srePolicyConfig) throws JSONException {
        this.mDisplayId = -1;
        this.mDisplayId = displayId;
        initSreDisplayPolicy(srePolicyConfig);
    }

    private void initSreDisplayPolicy(JSONObject srePolicyConfig) throws JSONException {
        String str;
        String str2;
        String str3;
        String str4;
        String str5;
        JSONArray pulseLimitBrightness;
        JSONArray pulseLevel;
        JSONArray temperatureLimitHbmLevelArray;
        JSONArray hbmLimitTemperatureArray;
        JSONArray batteryLimitBrightnessArray;
        JSONArray batteryPercentArray;
        String str6;
        JSONArray batteryLimitBrightnessArray2;
        JSONArray batteryPercentArray2;
        String str7 = "lowerLimitTemperature";
        String str8 = "hbmLimitBoardTemperature";
        String str9 = "boardTemperatureLimit";
        try {
            if (!srePolicyConfig.has("batteryLimit")) {
                str = "boardTemperatureLimitHbmLevel";
                str2 = "pulseLevel";
                str3 = "hbmLimitBoardTemperature";
                str4 = "pulseLimit";
                str5 = "boardTemperatureLimit";
            } else {
                this.mBatteryLimitSupport = true;
                JSONObject batteryLimitObj = srePolicyConfig.getJSONObject("batteryLimit");
                str2 = "pulseLevel";
                if (batteryLimitObj.has("batteryTemperature")) {
                    str4 = "pulseLimit";
                    this.mBatteryTemperatureSupport = true;
                    str = "boardTemperatureLimitHbmLevel";
                    VSlog.d(TAG, "display:" + this.mDisplayId + "  batteryTemperature is supported");
                    JSONArray batteryTemperatureArray = batteryLimitObj.getJSONArray("batteryTemperature");
                    if (batteryTemperatureArray == null || batteryTemperatureArray.length() <= 0) {
                        str3 = "hbmLimitBoardTemperature";
                        str5 = "boardTemperatureLimit";
                    } else {
                        this.mBatteryTemperatureUnit = new BatteryTemperatureUnit[batteryTemperatureArray.length()];
                        int i = 0;
                        while (i < batteryTemperatureArray.length()) {
                            JSONObject obj = batteryTemperatureArray.getJSONObject(i);
                            JSONArray batteryTemperatureArray2 = batteryTemperatureArray;
                            String str10 = str8;
                            String str11 = str9;
                            this.mBatteryTemperatureUnit[i] = new BatteryTemperatureUnit();
                            if (obj.has("upperLimitTemperature")) {
                                this.mBatteryTemperatureUnit[i].sUpperLimitTemperature = obj.getInt("upperLimitTemperature");
                                VSlog.d(TAG, "display:" + this.mDisplayId + " sUpperLimitTemperature i=" + i + " value=" + this.mBatteryTemperatureUnit[i].sUpperLimitTemperature);
                            }
                            if (obj.has(str7)) {
                                this.mBatteryTemperatureUnit[i].sLowerLimitTemperature = obj.getInt(str7);
                                VSlog.d(TAG, "display:" + this.mDisplayId + " sLowerLimitTemperature i=" + i + " value=" + this.mBatteryTemperatureUnit[i].sLowerLimitTemperature);
                            }
                            if (!obj.has("batteryPercent") || (batteryPercentArray2 = obj.getJSONArray("batteryPercent")) == null || batteryPercentArray2.length() <= 0) {
                                str6 = str7;
                            } else {
                                this.mBatteryTemperatureUnit[i].sBatteryPercent = new int[batteryPercentArray2.length()];
                                int j = 0;
                                while (j < batteryPercentArray2.length()) {
                                    this.mBatteryTemperatureUnit[i].sBatteryPercent[j] = batteryPercentArray2.getInt(j);
                                    VSlog.d(TAG, "display:" + this.mDisplayId + " sBatteryPercent j=" + j + " value=" + this.mBatteryTemperatureUnit[i].sBatteryPercent[j]);
                                    j++;
                                    str7 = str7;
                                }
                                str6 = str7;
                            }
                            if (obj.has("batteryLimitBrightness") && (batteryLimitBrightnessArray2 = obj.getJSONArray("batteryLimitBrightness")) != null && batteryLimitBrightnessArray2.length() > 0) {
                                this.mBatteryTemperatureUnit[i].sBatteryLimitHbmLevel = new int[batteryLimitBrightnessArray2.length()];
                                for (int j2 = 0; j2 < batteryLimitBrightnessArray2.length(); j2++) {
                                    this.mBatteryTemperatureUnit[i].sBatteryLimitHbmLevel[j2] = batteryLimitBrightnessArray2.getInt(j2);
                                    VSlog.d(TAG, "display:" + this.mDisplayId + " sBatteryLimitHbmLevel j=" + j2 + " value=" + this.mBatteryTemperatureUnit[i].sBatteryLimitHbmLevel[j2]);
                                }
                            }
                            i++;
                            batteryTemperatureArray = batteryTemperatureArray2;
                            str8 = str10;
                            str9 = str11;
                            str7 = str6;
                        }
                        str3 = str8;
                        str5 = str9;
                    }
                } else {
                    str = "boardTemperatureLimitHbmLevel";
                    str3 = "hbmLimitBoardTemperature";
                    str4 = "pulseLimit";
                    str5 = "boardTemperatureLimit";
                    if (batteryLimitObj.has("batteryPercent") && (batteryPercentArray = batteryLimitObj.getJSONArray("batteryPercent")) != null && batteryPercentArray.length() > 0) {
                        this.mBatteryPercent = new int[batteryPercentArray.length()];
                        for (int i2 = 0; i2 < batteryPercentArray.length(); i2++) {
                            this.mBatteryPercent[i2] = batteryPercentArray.getInt(i2);
                            VSlog.d(TAG, "display:" + this.mDisplayId + " mBatteryPercent i=" + i2 + " value=" + this.mBatteryPercent[i2]);
                        }
                    }
                    if (batteryLimitObj.has("batteryLimitBrightness") && (batteryLimitBrightnessArray = batteryLimitObj.getJSONArray("batteryLimitBrightness")) != null && batteryLimitBrightnessArray.length() > 0) {
                        this.mBatteryLimitHbmLevel = new int[batteryLimitBrightnessArray.length()];
                        for (int i3 = 0; i3 < batteryLimitBrightnessArray.length(); i3++) {
                            this.mBatteryLimitHbmLevel[i3] = batteryLimitBrightnessArray.getInt(i3);
                            VSlog.d(TAG, "display:" + this.mDisplayId + " mBatteryLimitBrightness i=" + i3 + " value=" + this.mBatteryLimitHbmLevel[i3]);
                        }
                    }
                }
            }
            if (srePolicyConfig.has("packageLimit")) {
                this.mPackageLimitSupport = true;
                this.mPackageLimitMap = new HashMap<>();
                JSONArray packageLimitArray = srePolicyConfig.getJSONArray("packageLimit");
                for (int i4 = 0; i4 < packageLimitArray.length(); i4++) {
                    JSONObject packageLimitObj = packageLimitArray.getJSONObject(i4);
                    String hbmLimitPackage = packageLimitObj.getString("hbmLimitPackage");
                    int packageLimitHbmLevel = packageLimitObj.getInt("packageLimitHbmLevel");
                    this.mPackageLimitMap.put(hbmLimitPackage, Integer.valueOf(packageLimitHbmLevel));
                    VSlog.d(TAG, "display:" + this.mDisplayId + " package=" + hbmLimitPackage + " packageLimitHbmLevel=" + packageLimitHbmLevel);
                }
            }
            String str12 = str5;
            if (srePolicyConfig.has(str12)) {
                this.mBoardTemperatureLimitSupport = true;
                JSONObject boardTemperatureLimitObj = srePolicyConfig.getJSONObject(str12);
                String str13 = str3;
                if (boardTemperatureLimitObj.has(str13) && (hbmLimitTemperatureArray = boardTemperatureLimitObj.getJSONArray(str13)) != null && hbmLimitTemperatureArray.length() > 0) {
                    this.mHbmLimitBoardTemperature = new int[hbmLimitTemperatureArray.length()];
                    for (int i5 = 0; i5 < hbmLimitTemperatureArray.length(); i5++) {
                        this.mHbmLimitBoardTemperature[i5] = hbmLimitTemperatureArray.getInt(i5);
                        VSlog.d(TAG, "display:" + this.mDisplayId + " mHbmLimitBoardTemperature i=" + i5 + " value=" + this.mHbmLimitBoardTemperature[i5]);
                    }
                }
                String str14 = str;
                if (boardTemperatureLimitObj.has(str14) && (temperatureLimitHbmLevelArray = boardTemperatureLimitObj.getJSONArray(str14)) != null && temperatureLimitHbmLevelArray.length() > 0) {
                    this.mBoardTemperatureLimitHbmLevel = new int[temperatureLimitHbmLevelArray.length()];
                    for (int i6 = 0; i6 < temperatureLimitHbmLevelArray.length(); i6++) {
                        this.mBoardTemperatureLimitHbmLevel[i6] = temperatureLimitHbmLevelArray.getInt(i6);
                        VSlog.d(TAG, "display:" + this.mDisplayId + " mBoardTemperatureLimitHbmLevel i=" + i6 + " value=" + this.mBoardTemperatureLimitHbmLevel[i6]);
                    }
                }
            }
            String str15 = str4;
            if (srePolicyConfig.has(str15)) {
                this.mPulseLimitSupport = true;
                JSONObject pulseLimitObj = srePolicyConfig.getJSONObject(str15);
                String str16 = str2;
                if (pulseLimitObj.has(str16) && (pulseLevel = pulseLimitObj.getJSONArray(str16)) != null && pulseLevel.length() > 0) {
                    this.mPulseLevel = new int[pulseLevel.length()];
                    for (int i7 = 0; i7 < pulseLevel.length(); i7++) {
                        this.mPulseLevel[i7] = pulseLevel.getInt(i7);
                        VSlog.d(TAG, "display:" + this.mDisplayId + " mPulseLevel i=" + i7 + " value=" + this.mPulseLevel[i7]);
                    }
                }
                if (pulseLimitObj.has("pulseLimitBrightness") && (pulseLimitBrightness = pulseLimitObj.getJSONArray("pulseLimitBrightness")) != null && pulseLimitBrightness.length() > 0) {
                    this.mPulseLimitHbmLevel = new int[pulseLimitBrightness.length()];
                    for (int i8 = 0; i8 < pulseLimitBrightness.length(); i8++) {
                        this.mPulseLimitHbmLevel[i8] = pulseLimitBrightness.getInt(i8);
                        VSlog.d(TAG, "display:" + this.mDisplayId + " mPulseLimitHbmLevel i=" + i8 + " value=" + this.mPulseLimitHbmLevel[i8]);
                    }
                }
            }
            if (srePolicyConfig.has("cpuFreqLimit")) {
                this.mCpuLimitFreqSupport = true;
                JSONObject cpuFreqLimitObj = srePolicyConfig.getJSONObject("cpuFreqLimit");
                if (cpuFreqLimitObj.has("cpuLimitHbmBrightness")) {
                    JSONArray cpuLimitHbmBrightnessArray = cpuFreqLimitObj.getJSONArray("cpuLimitHbmBrightness");
                    int arraySize = cpuLimitHbmBrightnessArray.length();
                    if (cpuLimitHbmBrightnessArray != null && arraySize > 0) {
                        this.mCpuLimitHbmBrightness = new int[arraySize];
                        for (int i9 = 0; i9 < arraySize; i9++) {
                            this.mCpuLimitHbmBrightness[i9] = cpuLimitHbmBrightnessArray.getInt(i9);
                            VSlog.d(TAG, "display:" + this.mDisplayId + " mCpuLimitHbmBrightness i=" + i9 + " value=" + this.mCpuLimitHbmBrightness[i9]);
                        }
                    }
                }
                if (cpuFreqLimitObj.has("cpuLimitFreq")) {
                    JSONArray cpuLimitFreqArray = cpuFreqLimitObj.getJSONArray("cpuLimitFreq");
                    int arraySize2 = cpuLimitFreqArray.length();
                    if (cpuLimitFreqArray != null && arraySize2 > 0) {
                        this.mCpuLimitFreq = new long[arraySize2];
                        for (int i10 = 0; i10 < arraySize2; i10++) {
                            this.mCpuLimitFreq[i10] = cpuLimitFreqArray.getLong(i10);
                            VSlog.d(TAG, "display:" + this.mDisplayId + " mCpuLimitFreq i=" + i10 + " value=" + this.mCpuLimitFreq[i10]);
                        }
                    }
                }
            }
        } catch (JSONException e) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " init sreDisplayPolicy faily, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
        }
    }

    public void parseCpuInfo(ArrayList<Integer> cpuList, long[] cpuMaxFreq) {
        if (cpuList == null || cpuMaxFreq == null) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " parse cpu info faily");
            return;
        }
        this.mCpuList = new ArrayList<>(cpuList);
        this.mCpuMaxFreq = new long[cpuMaxFreq.length];
        for (int i = 0; i < cpuMaxFreq.length; i++) {
            this.mCpuMaxFreq[i] = cpuMaxFreq[i];
        }
    }

    public void updateBatteryPercent(int batteryPercent) {
        if (this.mCurBatteryPercent == batteryPercent) {
            return;
        }
        this.mCurBatteryPercent = batteryPercent;
        updateBatteryLimitHbm();
    }

    public void updateBatteryTemperature(int batteryTemperature) {
        if (this.mCurBatteryTemperature == batteryTemperature) {
            return;
        }
        this.mCurBatteryTemperature = batteryTemperature;
        updateBatteryLimitHbm();
    }

    public void updatePackage(String curPackage) {
        if (this.mCurPackage.equals(curPackage)) {
            return;
        }
        this.mCurPackage = curPackage;
        updatePackageLimitHbm();
    }

    public void updateBoardTemperature(int boardTemperature) {
        if (this.mCurBoardTemperature == boardTemperature) {
            return;
        }
        this.mCurBoardTemperature = boardTemperature;
        updateBoardTemperatureLimitHbm();
    }

    public void updatePulseLevel(int pulseLevel) {
        if (this.mCurPulseLevel != pulseLevel) {
            this.mCurPulseLevel = pulseLevel;
            updatePulseLimitHbm();
        }
    }

    private void updateBatteryLimitHbm() {
        if (!this.mBatteryLimitSupport) {
            return;
        }
        if (!this.mBatteryTemperatureSupport) {
            if (this.mBatteryPercent == null || this.mBatteryLimitHbmLevel == null) {
                return;
            }
            if (this.mCurBatteryPercent > this.mBatteryPercent[this.mBatteryPercent.length - 1]) {
                this.mCurBatteryLimitHbmLevel = -1;
                return;
            }
            for (int i = 0; i < this.mBatteryPercent.length; i++) {
                if (this.mCurBatteryPercent <= this.mBatteryPercent[i]) {
                    this.mCurBatteryLimitHbmLevel = this.mBatteryLimitHbmLevel[i];
                    return;
                }
            }
            return;
        }
        if (this.mBatteryTemperatureUnit == null) {
            return;
        }
        for (int i2 = 0; i2 < this.mBatteryTemperatureUnit.length; i2++) {
            if (this.mCurBatteryTemperature <= this.mBatteryTemperatureUnit[i2].sUpperLimitTemperature && this.mCurBatteryTemperature > this.mBatteryTemperatureUnit[i2].sLowerLimitTemperature) {
                if (this.mBatteryTemperatureUnit[i2].sBatteryPercent == null || this.mBatteryTemperatureUnit[i2].sBatteryLimitHbmLevel == null) {
                    VSlog.e(TAG, "display:" + this.mDisplayId + " mCurBatteryTemperature=" + this.mCurBatteryTemperature + ", get battery temperature config failed");
                    return;
                }
                if (this.mCurBatteryPercent > this.mBatteryTemperatureUnit[i2].sBatteryPercent[this.mBatteryTemperatureUnit[i2].sBatteryPercent.length - 1]) {
                    this.mCurBatteryLimitHbmLevel = -1;
                    return;
                }
                for (int j = 0; j < this.mBatteryTemperatureUnit[i2].sBatteryPercent.length; j++) {
                    if (this.mCurBatteryPercent <= this.mBatteryTemperatureUnit[i2].sBatteryPercent[j]) {
                        this.mCurBatteryLimitHbmLevel = this.mBatteryTemperatureUnit[i2].sBatteryLimitHbmLevel[j];
                        return;
                    }
                }
            }
        }
    }

    private void updatePackageLimitHbm() {
        if (this.mPackageLimitSupport && this.mPackageLimitMap != null && this.mPackageLimitMap.containsKey(this.mCurPackage)) {
            this.mCurPackageLimitHbmLevel = this.mPackageLimitMap.get(this.mCurPackage).intValue();
        }
    }

    private void updateBoardTemperatureLimitHbm() {
        if (!this.mBoardTemperatureLimitSupport) {
            return;
        }
        if (this.mCurBoardTemperature < this.mHbmLimitBoardTemperature[0]) {
            this.mCurBoardTemperatureLimitHbmLevel = -1;
            return;
        }
        for (int i = this.mHbmLimitBoardTemperature.length - 1; i >= 0; i--) {
            if (this.mCurBoardTemperature >= this.mHbmLimitBoardTemperature[i]) {
                this.mCurBoardTemperatureLimitHbmLevel = this.mBoardTemperatureLimitHbmLevel[i];
                return;
            }
        }
    }

    private void updatePulseLimitHbm() {
        if (!this.mPulseLimitSupport) {
            return;
        }
        if (this.mPulseLevel.length != this.mPulseLimitHbmLevel.length) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " hbm_pulse_limit config is illegal!");
            return;
        }
        for (int i = 0; i < this.mPulseLimitHbmLevel.length; i++) {
            if (this.mCurPulseLevel == this.mPulseLevel[i]) {
                this.mCurPulseLimitHbmLevel = this.mPulseLimitHbmLevel[i];
                return;
            }
        }
        this.mCurPulseLimitHbmLevel = -1;
    }

    public void updateCpuLimitFreq(int hbmBrightness) {
        if (!LcmFeature.mHbmPolicyCpuFreqLimit || !this.mCpuLimitFreqSupport || this.mCpuLimitHbmBrightness == null || this.mCpuLimitFreq == null || this.mCpuLimitHbmBrightness.length <= 0 || this.mCpuLimitFreq.length <= 0) {
            return;
        }
        if (hbmBrightness < this.mCpuLimitHbmBrightness[0]) {
            if (this.mIsCpuFreqLimited) {
                this.mIsCpuFreqLimited = false;
                this.mCurCpuLimitFreq = -1L;
                Iterator<Integer> it = this.mCpuList.iterator();
                while (it.hasNext()) {
                    int cpu = it.next().intValue();
                    String cpuPath = String.format("/sys/devices/system/cpu/cpu%d/cpufreq/scaling_max_freq", Integer.valueOf(cpu));
                    VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + cpuPath + " " + this.mCpuMaxFreq[cpu]);
                    VivoLcmUtils.writeKernelNode(cpuPath, Long.toString(this.mCpuMaxFreq[cpu]));
                }
                return;
            }
            return;
        }
        if (!this.mIsCpuFreqLimited) {
            this.mIsCpuFreqLimited = true;
        }
        long curCpuLimitFreq = this.mCurCpuLimitFreq;
        int i = 0;
        while (true) {
            if (i >= this.mCpuLimitHbmBrightness.length) {
                break;
            }
            if (i == this.mCpuLimitHbmBrightness.length - 1) {
                curCpuLimitFreq = this.mCpuLimitFreq[i];
            } else if (hbmBrightness >= this.mCpuLimitHbmBrightness[i] && hbmBrightness < this.mCpuLimitHbmBrightness[i + 1]) {
                curCpuLimitFreq = this.mCpuLimitFreq[i];
                break;
            }
            i++;
        }
        if (this.mIsCpuFreqLimited && curCpuLimitFreq != this.mCurCpuLimitFreq) {
            this.mCurCpuLimitFreq = curCpuLimitFreq;
            Iterator<Integer> it2 = this.mCpuList.iterator();
            while (it2.hasNext()) {
                int cpu2 = it2.next().intValue();
                String cpuPath2 = String.format("/sys/devices/system/cpu/cpu%d/cpufreq/scaling_max_freq", Integer.valueOf(cpu2));
                if (this.mCurCpuLimitFreq < this.mCpuMaxFreq[cpu2]) {
                    VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + cpuPath2 + " " + this.mCurCpuLimitFreq);
                    VivoLcmUtils.writeKernelNode(cpuPath2, Long.toString(this.mCurCpuLimitFreq));
                }
            }
        }
    }

    public int mapToFinalHbmLevel(int originHbmLevel) {
        int finalHbmLevel = originHbmLevel;
        if (this.mBatteryLimitSupport && this.mCurBatteryLimitHbmLevel > 0) {
            finalHbmLevel = finalHbmLevel < this.mCurBatteryLimitHbmLevel ? finalHbmLevel : this.mCurBatteryLimitHbmLevel;
        }
        if (this.mPackageLimitSupport && this.mCurPackageLimitHbmLevel > 0) {
            finalHbmLevel = finalHbmLevel < this.mCurPackageLimitHbmLevel ? finalHbmLevel : this.mCurPackageLimitHbmLevel;
        }
        if (this.mBoardTemperatureLimitSupport && this.mCurBoardTemperatureLimitHbmLevel > 0) {
            finalHbmLevel = finalHbmLevel < this.mCurBoardTemperatureLimitHbmLevel ? finalHbmLevel : this.mCurBoardTemperatureLimitHbmLevel;
        }
        if (this.mPulseLimitSupport && this.mCurPulseLimitHbmLevel > 0) {
            return finalHbmLevel < this.mCurPulseLimitHbmLevel ? finalHbmLevel : this.mCurPulseLimitHbmLevel;
        }
        return finalHbmLevel;
    }

    public boolean isBatteryLimitSupport() {
        return this.mBatteryLimitSupport;
    }

    public boolean isBatteryTemperatureSupport() {
        return this.mBatteryTemperatureSupport;
    }

    public boolean isPackageLimitSupport() {
        return this.mPackageLimitSupport;
    }

    public boolean isBoardTemperatureLimitSupport() {
        return this.mBoardTemperatureLimitSupport;
    }

    public boolean isPulseLimitSupport() {
        return this.mPulseLimitSupport;
    }

    public int getCurPulseLimitHbmLevel() {
        return this.mCurPulseLimitHbmLevel;
    }
}
