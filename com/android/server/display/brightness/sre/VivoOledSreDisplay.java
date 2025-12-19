package com.android.server.display.brightness.sre;

import android.app.AlarmManager;
import android.content.Context;
import android.content.IntentFilter;
import android.os.IBinder;
import android.os.Parcel;
import android.os.ServiceManager;
import com.android.server.display.brightness.VivoLcmBrightnessManager;
import com.android.server.display.color.VivoDispColor;
import com.android.server.display.common.callback.ILcmBrightnessCallback;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoLcmEventTransferUtils;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.VivoFrameworkFactory;
import vivo.app.pem.AbsVivoEventManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoOledSreDisplay extends VivoLcmSreDisplay {
    private static final int MAX_ORE_VALUE = 255;
    private static final int MIN_ORE_VALUE = 0;
    private static int ORE_LEVEL_MSLEEP_VALUE = LcmProperty.getInt(LcmProperty.ORE_MSLEEP, 8);
    private static int ORE_LEVEL_STEP_VALUE = LcmProperty.getInt(LcmProperty.ORE_STEP, 3600);
    private static final int PEAK_DEFAULT_OPR;
    private static final int PEAK_OFF = 25;
    private static final int PEAK_ON = 24;
    private boolean mAbortHbmBlDiming;
    private Object mAbortHbmBlDimingLock;
    private boolean mApDimingFromHbm;
    private int mBlLvlDimmingSleepTime;
    private int mBlLvlDimmingSpanValue;
    private int mCurHbmBrightness;
    private int mCurHbmLevel;
    private int mCurLcmHbmLevel;
    private boolean mDoHbmBlDiming;
    private int mGray255Bound;
    private float mGray255Percent;
    private boolean mHbmBlDimingEnable;
    private int mHbmMaxBrightness;
    private boolean mIsHdr;
    private boolean mIsPeakOn;
    private ILcmBrightnessCallback mLcmBrightnessCallback;
    private boolean mNeedHbmBlDiming;
    private VivoDispColor mVivoDispColor;
    private AbsVivoEventManager mVivoEventManager;

    static {
        PEAK_DEFAULT_OPR = LcmContext.mIsQcom ? 16 : 8;
    }

    public VivoOledSreDisplay(int display, Context context, VivoLcmSre sre) {
        super(display, context, sre);
        this.mCurHbmLevel = 0;
        this.mCurLcmHbmLevel = 0;
        this.mCurHbmBrightness = 0;
        this.mHbmMaxBrightness = 4095;
        this.mNeedHbmBlDiming = false;
        this.mApDimingFromHbm = false;
        this.mBlLvlDimmingSleepTime = 10;
        this.mBlLvlDimmingSpanValue = 400;
        this.mHbmBlDimingEnable = false;
        this.mAbortHbmBlDimingLock = new Object();
        this.mAbortHbmBlDiming = false;
        this.mDoHbmBlDiming = false;
        this.mLcmBrightnessCallback = null;
        this.mIsHdr = false;
        this.mIsPeakOn = false;
        this.mGray255Percent = 0.0f;
        this.mGray255Bound = 0;
        this.mVivoEventManager = null;
        this.mVivoDispColor = null;
        VSlog.d(TAG, "create VivoOledSreDisplay");
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public int init(JSONObject sreConfig, AlarmManager alarm, IntentFilter filter) throws JSONException {
        getSreDisplayConfig(sreConfig);
        this.mLcmSreEnable = isLcmSreEnable();
        if (!this.mLcmSreEnable) {
            VSlog.e(TAG, "This product have not enable sre for display:" + this.mDisplayId);
            return -2;
        }
        this.mHbmEnable = isHbmEnable();
        this.mSreEnable = isOreEnable();
        this.mHbmMaxBrightness = getMaxHbmBrightness();
        initAlarmTimer(alarm, filter);
        this.mVivoEventManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoEventManager((Context) null);
        this.mVivoDispColor = VivoDispColor.getInstance(this.mContext);
        return 0;
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    protected void getSreDisplayConfig(JSONObject sreConfig) throws JSONException {
        JSONArray hbmMapArray;
        try {
            JSONObject sreDisplayConfig = VivoLcmUtils.getJsonPanelObject(sreConfig, this.mDisplayId);
            if (sreDisplayConfig == null) {
                VSlog.e(TAG, "display:" + this.mDisplayId + " getSreDisplayConfig found empty object");
                return;
            }
            Object hbm_version = sreDisplayConfig.get("Version");
            if (hbm_version instanceof Integer) {
                this.mHbmVersion = sreDisplayConfig.getInt("Version");
            } else if (hbm_version instanceof String) {
                String hbmVersionString = sreDisplayConfig.getString("Version");
                this.mHbmVersion = Integer.parseInt(hbmVersionString);
            } else {
                VSlog.e(TAG, "display:" + this.mDisplayId + " getSreDisplayConfig Version is illegal!");
                return;
            }
            VSlog.d(TAG, "display:" + this.mDisplayId + " initSreCoeef Config file version " + this.mHbmVersion);
            if (sreDisplayConfig.has("needApDiming")) {
                this.mNeedHbmBlDiming = sreDisplayConfig.getBoolean("needApDiming");
                if (this.mNeedHbmBlDiming) {
                    this.mApDimingFromHbm = sreDisplayConfig.getBoolean("dimingFromHbm");
                    this.mBlLvlDimmingSleepTime = sreDisplayConfig.getInt("apDimingSleepTime");
                    this.mBlLvlDimmingSpanValue = sreDisplayConfig.getInt("apDimingSpanValue");
                }
            }
            if (sreDisplayConfig.has("hbmMap1") && this.mDisplayId == 1) {
                JSONArray hbmMapArray2 = sreDisplayConfig.getJSONArray("hbmMap1");
                if (hbmMapArray2 != null && hbmMapArray2.length() > 0) {
                    this.mHbmMapMaxLevel = hbmMapArray2.length() - 1;
                    this.mHbmMapLevel = new int[hbmMapArray2.length()];
                    for (int i = 0; i < hbmMapArray2.length(); i++) {
                        this.mHbmMapLevel[i] = hbmMapArray2.getInt(i);
                        VSlog.d(TAG, "display:" + this.mDisplayId + " mHbmMapLevel i=" + i + " value=" + this.mHbmMapLevel[i]);
                    }
                }
            } else if (sreDisplayConfig.has("hbmMap") && (hbmMapArray = sreDisplayConfig.getJSONArray("hbmMap")) != null && hbmMapArray.length() > 0) {
                this.mHbmMapMaxLevel = hbmMapArray.length() - 1;
                this.mHbmMapLevel = new int[hbmMapArray.length()];
                for (int i2 = 0; i2 < hbmMapArray.length(); i2++) {
                    this.mHbmMapLevel[i2] = hbmMapArray.getInt(i2);
                    VSlog.d(TAG, "display:" + this.mDisplayId + " mHbmMapLevel i=" + i2 + " value=" + this.mHbmMapLevel[i2]);
                }
            }
            if (this.mHbmVersion >= 4) {
                JSONArray hbmUpLuxLevelArray = sreDisplayConfig.getJSONArray("hbmUpLuxLevel");
                if (hbmUpLuxLevelArray != null && hbmUpLuxLevelArray.length() > 0) {
                    this.mAmblientUpLevels = new int[hbmUpLuxLevelArray.length()];
                    for (int i3 = 0; i3 < hbmUpLuxLevelArray.length(); i3++) {
                        this.mAmblientUpLevels[i3] = hbmUpLuxLevelArray.getInt(i3);
                        VSlog.d(TAG, "display:" + this.mDisplayId + " mAmblientUpLevels i=" + i3 + " value=" + this.mAmblientUpLevels[i3]);
                    }
                    this.mMaxLightLuxLevel = this.mAmblientUpLevels[hbmUpLuxLevelArray.length() - 1];
                }
                JSONArray hbmDownLuxLevelArray = sreDisplayConfig.getJSONArray("hbmDownLuxLevel");
                if (hbmDownLuxLevelArray != null && hbmDownLuxLevelArray.length() > 0) {
                    this.mAmblientDownLevels = new int[hbmDownLuxLevelArray.length()];
                    for (int i4 = 0; i4 < hbmDownLuxLevelArray.length(); i4++) {
                        this.mAmblientDownLevels[i4] = hbmDownLuxLevelArray.getInt(i4);
                        VSlog.d(TAG, "display:" + this.mDisplayId + " mAmblientDownLevels i=" + i4 + " value=" + this.mAmblientDownLevels[i4]);
                    }
                }
                this.mSreTimeoutConfig = sreDisplayConfig.getInt("hbmLimitTime");
                this.mSreTimeoutMinute = this.mSreTimeoutConfig;
            }
            if (!LcmFeature.mSupportBrUnifiedMapping && sreDisplayConfig.has("transitionPoint")) {
                this.mTransitionPoint = sreDisplayConfig.getInt("transitionPoint");
            } else if (LcmFeature.mSupportBrUnifiedMapping && this.mHbmMapLevel != null) {
                this.mNormalMaxBrightness = this.mHbmMapLevel[0];
                this.mTransitionPoint = this.mHbmMapLevel[0];
            }
            if (sreDisplayConfig.has("hbmDimmingTime")) {
                this.mHbmDimmingTime = sreDisplayConfig.getInt("hbmDimmingTime");
            }
            if (LcmFeature.mHbmPolicyPeak) {
                if (sreDisplayConfig.has("peakOprBound")) {
                    this.mGray255Bound = sreDisplayConfig.getInt("peakOprBound");
                } else {
                    this.mGray255Bound = PEAK_DEFAULT_OPR;
                }
            }
            this.mVivoSreDisplayPolicy = new VivoSreDisplayPolicy(this.mDisplayId, sreDisplayConfig);
            VSlog.d(TAG, "display:" + this.mDisplayId + " mTransitionPoint=" + this.mTransitionPoint + " mHbmDimmingTime=" + this.mHbmDimmingTime + " mGray255Bound=" + this.mGray255Bound);
        } catch (Exception e) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " Failed to parse sre config file, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
        }
    }

    private boolean isHbmEnable() {
        if (this.mDisplayId == 0) {
            boolean bHbmEnable = VivoLcmUtils.peekKernelNode(LcmContext.LCM_OLED_HBM_FRONT);
            return bHbmEnable;
        }
        boolean bHbmEnable2 = VivoLcmUtils.peekKernelNode(LcmContext.LCM_OLED_HBM_BACK_V2);
        return bHbmEnable2;
    }

    private boolean isOreEnable() {
        if (LcmFeature.mIsLtmAvailable) {
            return false;
        }
        if (this.mDisplayId == 0) {
            boolean bOreEnable = VivoLcmUtils.peekKernelNode(LcmContext.LCM_OLED_ORE_FRONT);
            return bOreEnable;
        }
        boolean bOreEnable2 = VivoLcmUtils.peekKernelNode(LcmContext.LCM_OLED_ORE_BACK_V2);
        return bOreEnable2;
    }

    private int getMaxHbmBrightness() throws NumberFormatException {
        String maxHbmBrightnessStr = null;
        if (this.mDisplayId == 0) {
            maxHbmBrightnessStr = VivoLcmUtils.readKernelNode(LcmContext.PATH_MAX_HBM_BRIGHTNESS);
        } else if (this.mDisplayId == 1) {
            maxHbmBrightnessStr = VivoLcmUtils.readKernelNode(LcmContext.PATH_MAX_HBM1_BRIGHTNESS);
        }
        if (maxHbmBrightnessStr == null) {
            return 4095;
        }
        try {
            int maxHbmBrightness = Integer.parseInt(maxHbmBrightnessStr);
            return maxHbmBrightness;
        } catch (Exception e) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " get max hbm brightness failed, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
            return 4095;
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    protected void parseCpuInfo(ArrayList<Integer> cpuList, long[] cpuMaxFreq) {
        if (this.mVivoSreDisplayPolicy != null) {
            this.mVivoSreDisplayPolicy.parseCpuInfo(cpuList, cpuMaxFreq);
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void setLcmBrightnessCallback(IBinder displayToken, ILcmBrightnessCallback sreLcmBrightnessCallback) {
        super.setLcmBrightnessCallback(displayToken, sreLcmBrightnessCallback);
        if (this.mLcmBrightnessCallback == null) {
            this.mLcmBrightnessCallback = sreLcmBrightnessCallback;
            VSlog.d(TAG, "display:" + this.mDisplayId + " set lcmBrightnessCallback");
        }
        if (this.mVivoSreDisplayPolicy != null && LcmFeature.mSupportBrUnifiedMapping && this.mVivoSreDisplayPolicy.isPulseLimitSupport()) {
            int curPulseLimitHbmBrightness = this.mVivoSreDisplayPolicy.getCurPulseLimitHbmLevel();
            this.mLcmBrightnessCallback.onHbmLimitBrightnessChanged(displayToken, curPulseLimitHbmBrightness);
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void clearLcmBrightnessCallback() {
        super.clearLcmBrightnessCallback();
        this.mLcmBrightnessCallback = null;
        VSlog.d(TAG, "display:" + this.mDisplayId + " clear lcmBrightnessCallback");
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void disableSre() throws InterruptedException {
        super.disableSre();
        if (this.mRestoreHbmLevel > 0) {
            this.mRestoreHbmLevel = 0;
        }
        if (this.mDisplaySensorBrightness > 0 && this.mPowerOn && (!LcmFeature.mSupportBrUnifiedMapping || this.mDisplayFinalBrightness > this.mNormalMaxBrightness)) {
            updateHbmToLcmWithDimming(0);
        } else {
            setHbmProperty(0);
            if (LcmFeature.mSupportHbmBlLvl) {
                setHbmState(0);
                this.mCurHbmBrightness = 0;
            } else {
                updateHbmToLcm(0);
            }
        }
        if (this.mSreEnable) {
            if (this.mRestoreSreLevel > 0) {
                this.mRestoreSreLevel = 0;
            }
            this.mCurSreUp = false;
            updateSreToLcm(0);
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void updateDisplayFinalBrightness(int brightness) {
        if (LcmFeature.mSupportBrUnifiedMapping && this.mDisplayFinalBrightness != brightness) {
            this.mDisplayFinalBrightness = brightness;
            VSlog.d(TAG, "display:" + this.mDisplayId + " updateDisplayFinalBrightness, brightness: " + brightness);
            if (this.mHbmMapLevel != null && brightness >= this.mHbmMapLevel[this.mHbmMapMaxLevel]) {
                updatePeakState();
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void hbmChanged(int hbm_level) throws InterruptedException {
        if (this.mLcmSreEnable) {
            updateHbmToLcmWithDimming(hbm_level);
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void sreChanged(int sre_level) throws Throwable {
        if (this.mSreEnable) {
            if (sre_level == 0) {
                this.mCurSreUp = false;
                lcmSreDimming(true);
            } else {
                this.mCurSreUp = true;
                lcmSreDimming(false);
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void setMaxHbm(int needMaxHbm) {
        if (!this.mLcmSreEnable || !LcmFeature.mSupportHbmBlLvl || this.mHbmMapLevel == null) {
            return;
        }
        if (needMaxHbm > 0) {
            setHbmBrightness(this.mHbmMaxBrightness);
        } else {
            setHbmBrightness(this.mHbmMapLevel[0]);
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void lcmLuxChanged(int lux) throws Throwable {
        if (!this.mLcmSreEnable || !this.mPowerOn || this.mDisplaySensorBrightness < this.mTransitionPoint) {
            return;
        }
        boolean bRaiseUp = lux > this.mCurLux;
        this.mCurLux = lux;
        boolean bSreChange = false;
        boolean bSreUp = false;
        int iHbmLevel = this.mCurHbmLevel;
        VSlog.d(TAG, "display:" + this.mDisplayId + " luxChangeForOled lux=" + lux + " mCurHbmLevel=" + this.mCurHbmLevel);
        if (bRaiseUp) {
            int iLength = this.mAmblientUpLevels.length;
            int i = 0;
            while (true) {
                if (i >= iLength) {
                    break;
                }
                if (i == iLength - 1) {
                    if (lux >= this.mAmblientUpLevels[i]) {
                        iHbmLevel = iLength;
                    }
                } else if (lux >= this.mAmblientUpLevels[i] && lux < this.mAmblientUpLevels[i + 1]) {
                    if (this.mCurHbmLevel < i + 1) {
                        iHbmLevel = i + 1;
                    }
                }
                i++;
            }
            if (iHbmLevel > 0 && !this.mBeingStrongSunlight) {
                this.mBeingStrongSunlight = true;
                startAlarm();
            }
            VSlog.d(TAG, "display:" + this.mDisplayId + " up iHbmLevel=" + iHbmLevel + " mHbmLimitLevel=" + this.mHbmLimitLevel);
            this.mRestoreHbmLevel = iHbmLevel;
            if (this.mHbmLimitLevel >= 0 && iHbmLevel > this.mHbmLimitLevel) {
                iHbmLevel = this.mHbmLimitLevel;
            }
            if (lux >= this.mSreLuxThresold && this.mSreEnable && !this.mCurSreUp) {
                bSreChange = true;
                bSreUp = true;
            }
        } else {
            int iLength2 = this.mAmblientDownLevels.length;
            int i2 = iLength2 - 1;
            int i3 = iLength2 - 1;
            while (true) {
                if (i3 < 0) {
                    break;
                }
                if (i3 == 0) {
                    if (lux <= this.mAmblientDownLevels[i3] && this.mBeingStrongSunlight) {
                        iHbmLevel = 0;
                        this.mBeingStrongSunlight = false;
                        stopAlarm();
                    }
                } else if (lux <= this.mAmblientDownLevels[i3] && lux > this.mAmblientDownLevels[i3 - 1]) {
                    if (this.mCurHbmLevel > i3) {
                        iHbmLevel = i3;
                    }
                }
                i3--;
            }
            VSlog.d(TAG, "display:" + this.mDisplayId + " down iHbmLevel=" + iHbmLevel + " mHbmLimitLevel=" + this.mHbmLimitLevel);
            this.mRestoreHbmLevel = iHbmLevel;
            if (this.mHbmLimitLevel >= 0 && iHbmLevel > this.mHbmLimitLevel) {
                iHbmLevel = this.mHbmLimitLevel;
            }
            if (lux < this.mSreLuxThresold && this.mSreEnable && this.mCurSreUp) {
                bSreUp = false;
                bSreChange = true;
            }
        }
        VSlog.d(TAG, "display:" + this.mDisplayId + " luxChangeForOled bSreUp=" + bSreUp + " bSreChange=" + bSreChange + " iHbmLevel=" + iHbmLevel + " mTimeOutState=" + this.mTimeOutState + " mBeingStrongSunlight=" + this.mBeingStrongSunlight);
        if (!this.mTimeOutState) {
            updateHbmToLcmWithDimming(iHbmLevel);
            if (this.mSreEnable && bSreChange) {
                lcmSreDimming(bSreUp);
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void lcmAlarmChanged() throws Throwable {
        if (!this.mLcmSreEnable) {
            return;
        }
        updateHbmToLcmWithDimming(0);
        if (this.mSreEnable) {
            lcmSreDimming(false);
        }
        super.lcmAlarmChanged();
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void hdrChanged(boolean isHdr) {
        if (this.mIsHdr != isHdr) {
            this.mIsHdr = isHdr;
            VSlog.d(TAG, "display:" + this.mDisplayId + " hdr_state=" + this.mIsHdr);
            updatePeakState();
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void batteryChanged(int batteryLevel) {
        if (this.mVivoSreDisplayPolicy != null) {
            this.mVivoSreDisplayPolicy.updateBatteryPercent(batteryLevel);
            if (this.mHbmMapLevel != null && this.mVivoSreDisplayPolicy.isBatteryLimitSupport() && this.mCurHbmLevel > 0) {
                int finalHbmBrightness = this.mVivoSreDisplayPolicy.mapToFinalHbmLevel(this.mHbmMapLevel[this.mCurHbmLevel]);
                setHbmBrightness(finalHbmBrightness);
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void batteryTemperatureChanged(int batteryTemperature) {
        if (this.mVivoSreDisplayPolicy != null) {
            this.mVivoSreDisplayPolicy.updateBatteryTemperature(batteryTemperature);
            if (this.mHbmMapLevel != null && this.mVivoSreDisplayPolicy.isBatteryTemperatureSupport() && this.mCurHbmLevel > 0) {
                int finalHbmBrightness = this.mVivoSreDisplayPolicy.mapToFinalHbmLevel(this.mHbmMapLevel[this.mCurHbmLevel]);
                setHbmBrightness(finalHbmBrightness);
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void boardTemperatureChanged(int boardTemperature) {
        if (this.mVivoSreDisplayPolicy != null) {
            this.mVivoSreDisplayPolicy.updateBoardTemperature(boardTemperature);
            if (this.mHbmMapLevel != null && this.mVivoSreDisplayPolicy.isBoardTemperatureLimitSupport() && this.mCurHbmLevel > 0) {
                int finalHbmBrightness = this.mVivoSreDisplayPolicy.mapToFinalHbmLevel(this.mHbmMapLevel[this.mCurHbmLevel]);
                setHbmBrightness(finalHbmBrightness);
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void packageChanged(String curPackage) {
        if (this.mVivoSreDisplayPolicy != null) {
            this.mVivoSreDisplayPolicy.updatePackage(curPackage);
            if (this.mHbmMapLevel != null && this.mVivoSreDisplayPolicy.isPackageLimitSupport() && this.mCurHbmLevel > 0) {
                int finalHbmBrightness = this.mVivoSreDisplayPolicy.mapToFinalHbmLevel(this.mHbmMapLevel[this.mCurHbmLevel]);
                setHbmBrightness(finalHbmBrightness);
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void pulseLevelChanged(int pulseLevel) {
        if (this.mVivoSreDisplayPolicy != null) {
            this.mVivoSreDisplayPolicy.updatePulseLevel(pulseLevel);
            int curPulseLimitHbmBrightness = this.mVivoSreDisplayPolicy.getCurPulseLimitHbmLevel();
            if (LcmFeature.mSupportBrUnifiedMapping && this.mDisplayToken != null && this.mLcmBrightnessCallback != null) {
                this.mLcmBrightnessCallback.onHbmLimitBrightnessChanged(this.mDisplayToken, curPulseLimitHbmBrightness);
            } else if (!LcmFeature.mSupportBrUnifiedMapping) {
                notifyXdrToLimitHbm(curPulseLimitHbmBrightness);
            }
            if (this.mHbmMapLevel != null && this.mVivoSreDisplayPolicy.isPulseLimitSupport() && this.mCurHbmLevel > 0) {
                int finalHbmBrightness = this.mVivoSreDisplayPolicy.mapToFinalHbmLevel(this.mHbmMapLevel[this.mCurHbmLevel]);
                setHbmBrightness(finalHbmBrightness);
            }
        }
    }

    private void notifyXdrToLimitHbm(int limitBrightness) {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(limitBrightness);
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_NOTIFY_XDR_LIMIT_HBM, data, null, 0);
                } catch (Exception ex) {
                    VSlog.e(TAG, "Failed to notifyXdrToLimitHbm");
                    VivoLcmUtils.printStackTrace(ex);
                }
            } finally {
                data.recycle();
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void hbmLimitChanged(int hbmLimitLevel) throws InterruptedException {
        if (!this.mLcmSreEnable || this.mHbmLimitLevel == hbmLimitLevel) {
            return;
        }
        this.mHbmLimitLevel = hbmLimitLevel;
        if (hbmLimitLevel >= 0 && this.mCurHbmLevel > hbmLimitLevel) {
            VSlog.d(TAG, "display:" + this.mDisplayId + " force change hbm from " + this.mCurHbmLevel + " to " + hbmLimitLevel);
            this.mRestoreHbmLevel = this.mCurHbmLevel;
            if (hbmLimitLevel == 0 && this.mCurHbmLevel > 0) {
                stopAlarm();
            }
            updateHbmToLcmWithDimming(hbmLimitLevel);
        }
        if (hbmLimitLevel == -1 && this.mCurHbmLevel != this.mRestoreHbmLevel && this.mRestoreHbmLevel != -1) {
            VSlog.d(TAG, "display:" + this.mDisplayId + " restore force change hbm from " + this.mCurHbmLevel + " to " + hbmLimitLevel);
            if (this.mCurHbmLevel <= 0 && this.mRestoreHbmLevel > 0) {
                startAlarm();
            }
            updateHbmToLcmWithDimming(this.mRestoreHbmLevel);
            this.mRestoreHbmLevel = -1;
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void sreLimitChanged(int lightLux) throws Throwable {
        if (!this.mSreEnable) {
            return;
        }
        if (isSreLimitActivated()) {
            lcmSreDimming(false);
        } else if (this.mMaxLightLuxLevel == lightLux) {
            lcmSreDimming(true);
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void sampleComponentChange(long[] sampleComponent) {
        long sum = 0;
        long sum255 = 0;
        float percent255 = 0.0f;
        for (long j : sampleComponent) {
            sum += j;
        }
        if (sum > 0) {
            for (int i = 0; i < sampleComponent.length; i++) {
                float percent = (i + 1) / sampleComponent.length;
                sum255 += (long) (sampleComponent[i] * percent);
            }
            percent255 = (sum255 / sum) * 100.0f;
        }
        if (this.mGray255Percent != percent255) {
            this.mGray255Percent = percent255;
            VSlog.d(TAG, "display:" + this.mDisplayId + " sampleComponentChange mGray255Percent=" + this.mGray255Percent);
            updatePeakState();
        }
    }

    private int mapLcmHbmLevel(int iHbmLevel) {
        int iLcmHbmLevel;
        int iLcmHbmLevel2 = this.mCurLcmHbmLevel;
        if (this.mCurHbmLevel == iHbmLevel) {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " mapLcmHbmLevel ignore same sre_level " + iHbmLevel);
            }
            return iLcmHbmLevel2;
        }
        this.mCurHbmLevel = iHbmLevel;
        if (this.mHbmVersion < 2 || iHbmLevel <= 3) {
            iLcmHbmLevel = iHbmLevel;
        } else {
            iLcmHbmLevel = iHbmLevel + 16;
        }
        VSlog.d(TAG, "display:" + this.mDisplayId + " mapLcmHbmLevel iHbmLevel=" + iHbmLevel + " iLcmHbmLevel=" + iLcmHbmLevel);
        return iLcmHbmLevel;
    }

    private void updateHbmToLcmWithDimming(int hbm_level) throws InterruptedException {
        if (this.mCurHbmLevel == hbm_level) {
            return;
        }
        setHbmProperty(hbm_level);
        if (LcmFeature.mNeedHbmBlDiming) {
            setHbmState(hbm_level);
            return;
        }
        if (this.mSre.mTestState) {
            checkAndUpdateHbmLevel(hbm_level);
            return;
        }
        if (this.mCurHbmLevel > hbm_level + 1 && this.mCurHbmLevel > 1) {
            for (int i = this.mCurHbmLevel - 1; i >= hbm_level && checkAndUpdateHbmLevel(i); i--) {
                if (i > hbm_level) {
                    try {
                        Thread.sleep(this.mHbmDimmingTime);
                    } catch (Exception e) {
                        VSlog.e(TAG, "display:" + this.mDisplayId + " hbm dimming sleep ERROR, exception: " + e);
                        VivoLcmUtils.printStackTrace(e);
                    }
                }
            }
            return;
        }
        if (this.mCurHbmLevel < hbm_level - 1 && hbm_level > 1) {
            for (int i2 = this.mCurHbmLevel + 1; i2 <= hbm_level && checkAndUpdateHbmLevel(i2); i2++) {
                if (i2 < hbm_level) {
                    try {
                        Thread.sleep(this.mHbmDimmingTime);
                    } catch (Exception e2) {
                        VSlog.e(TAG, "display:" + this.mDisplayId + " hbm dimming sleep ERROR, exception: " + e2);
                        VivoLcmUtils.printStackTrace(e2);
                    }
                }
            }
            return;
        }
        checkAndUpdateHbmLevel(hbm_level);
    }

    private boolean checkAndUpdateHbmLevel(int level) {
        if (this.mDisplaySensorBrightness > 0) {
            if (LcmFeature.mSupportHbmBlLvl) {
                setHbmState(level);
                return true;
            }
            updateHbmToLcm(level);
            return true;
        }
        if (LcmFeature.mSupportHbmBlLvl) {
            setHbmState(0);
        } else {
            updateHbmToLcm(0);
        }
        return false;
    }

    private void updateHbmToLcm(int hbm_level) {
        int iLcmHbmLevel = mapLcmHbmLevel(hbm_level);
        if (this.mCurLcmHbmLevel == iLcmHbmLevel) {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " updateSreToLcm ignore same sre_level " + iLcmHbmLevel);
                return;
            }
            return;
        }
        if (this.mSre.mTestState) {
            return;
        }
        if (this.mEtUtil != null) {
            long tempTime = System.currentTimeMillis();
            if (this.mCurLcmHbmLevel != 0) {
                if (this.mDisplayId == 0) {
                    this.mEtUtil.send(1, this.mHbmStartTime, tempTime - this.mHbmStartTime, this.mCurLcmHbmLevel);
                } else {
                    this.mEtUtil.send(2, this.mHbmStartTime, tempTime - this.mHbmStartTime, this.mCurLcmHbmLevel);
                }
            }
            this.mHbmStartTime = tempTime;
        }
        if (this.mDisplayId == 0) {
            VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + LcmContext.LCM_OLED_HBM_FRONT + " " + iLcmHbmLevel);
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_OLED_HBM_FRONT, Integer.toString(iLcmHbmLevel));
        } else {
            VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + LcmContext.LCM_OLED_HBM_BACK_V2 + " " + iLcmHbmLevel);
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_OLED_HBM_BACK_V2, Integer.toString(iLcmHbmLevel));
        }
        this.mCurLcmHbmLevel = iLcmHbmLevel;
    }

    private void updateSreToLcm(int sre_level) {
        if (this.mCurSreLevel == sre_level) {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " updateSreToLcm ignore same sre_level " + sre_level);
                return;
            }
            return;
        }
        if (this.mDisplayId == 0) {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + LcmContext.LCM_OLED_ORE_FRONT + " " + sre_level);
            }
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_OLED_ORE_FRONT, Integer.toString(sre_level));
        } else {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + LcmContext.LCM_OLED_ORE_BACK + " " + sre_level);
            }
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_OLED_ORE_BACK, Integer.toString(sre_level));
        }
        this.mCurSreLevel = sre_level;
    }

    private void setHbmState(int iHbmLevel) {
        VSlog.d(TAG, "display:" + this.mDisplayId + " setHbmState iHbmLevel=" + iHbmLevel);
        if (iHbmLevel == this.mCurHbmLevel || this.mHbmMapLevel == null || this.mHbmMapLevel.length == 0 || iHbmLevel > this.mHbmMapLevel.length || this.mCurHbmLevel > this.mHbmMapLevel.length || this.mHbmMapMaxLevel <= 0) {
            String content = TAG;
            VSlog.d(content, "display:" + this.mDisplayId + " invalid hbm level from " + this.mCurHbmLevel + " to " + iHbmLevel);
            return;
        }
        if (this.mEtUtil != null) {
            long tempTime = System.currentTimeMillis();
            if (this.mCurHbmLevel != 0) {
                if (this.mDisplayId == 0) {
                    this.mEtUtil.send(1, this.mHbmStartTime, tempTime - this.mHbmStartTime, this.mCurHbmLevel);
                } else {
                    this.mEtUtil.send(2, this.mHbmStartTime, tempTime - this.mHbmStartTime, this.mCurHbmLevel);
                }
            }
            this.mHbmStartTime = tempTime;
        }
        this.mCurHbmLevel = iHbmLevel;
        String content2 = "hbm=" + iHbmLevel;
        if (this.mVivoEventManager != null) {
            this.mVivoEventManager.noteEvent("POWER_ID_HBM_STATE", content2);
        }
        int finalHbmBrightness = this.mVivoSreDisplayPolicy != null ? this.mVivoSreDisplayPolicy.mapToFinalHbmLevel(this.mHbmMapLevel[iHbmLevel]) : this.mHbmMapLevel[iHbmLevel];
        if (!this.mSre.mTestState) {
            this.mVivoSreDisplayPolicy.updateCpuLimitFreq(finalHbmBrightness);
            setHbmBrightness(finalHbmBrightness);
            updatePeakState();
        }
    }

    private void setHbmBrightness(int hbmBrightness) {
        if (this.mCurHbmBrightness == hbmBrightness) {
            return;
        }
        if (LcmFeature.mSupportBrUnifiedMapping) {
            if (this.mDisplayToken != null && this.mLcmBrightnessCallback != null) {
                this.mLcmBrightnessCallback.onLcmBrightnessChanged(this.mDisplayToken, hbmBrightness);
            }
        } else {
            if (LcmContext.mIsFlip && this.mDisplayId == 1) {
                updateBlLevelToLcm(hbmBrightness);
            } else if (this.mHbmMapLevel != null) {
                VivoLcmBrightnessManager sLcmBrightnessManager = VivoLcmBrightnessManager.getInstance(this.mContext);
                sLcmBrightnessManager.setHbmState(this.mDisplayId, hbmBrightness > this.mHbmMapLevel[0], hbmBrightness);
            }
        }
        this.mCurHbmBrightness = hbmBrightness;
    }

    private void updatePeakState() {
        if (!LcmFeature.mHbmPolicyPeak || this.mHbmMapLevel == null) {
            return;
        }
        boolean isOprInBound = (this.mGray255Percent > 0.0f && this.mGray255Percent <= ((float) this.mGray255Bound)) || this.mGray255Bound < 0;
        if (this.mIsHdr && this.mCurHbmBrightness >= this.mHbmMapLevel[this.mHbmMapMaxLevel] && isOprInBound) {
            if (this.mIsPeakOn) {
                return;
            }
            if (LcmFeature.mSupportBrUnifiedMapping) {
                if (this.mDisplayFinalBrightness >= this.mHbmMapLevel[this.mHbmMapMaxLevel] && this.mDisplayToken != null && this.mLcmBrightnessCallback != null) {
                    this.mIsPeakOn = true;
                    if (this.mVivoDispColor != null) {
                        this.mVivoDispColor.setDispOddmr(11);
                    }
                    VivoBrightness.getInstance();
                    VivoBrightness.onPeakStateChanged(this.mDisplayId, 1);
                    this.mLcmBrightnessCallback.onLcmPeakChanged(this.mDisplayToken, true, this.mDisplaySensorBrightness > 0);
                    setPeakState(1);
                    VSlog.d(TAG, "display:" + this.mDisplayId + " updatePeakState peak_state=1");
                    return;
                }
                return;
            }
            this.mIsPeakOn = true;
            if (this.mVivoDispColor != null) {
                this.mVivoDispColor.setDispOddmr(11);
            }
            VivoBrightness.getInstance();
            VivoBrightness.onPeakStateChanged(this.mDisplayId, 1);
            setPeakState(1);
            VSlog.d(TAG, "display:" + this.mDisplayId + " updatePeakState peak_state=1");
            return;
        }
        if (!this.mIsPeakOn) {
            return;
        }
        this.mIsPeakOn = false;
        if (this.mVivoDispColor != null) {
            this.mVivoDispColor.setDispOddmr(10);
        }
        if (LcmFeature.mSupportBrUnifiedMapping && this.mDisplayToken != null && this.mLcmBrightnessCallback != null) {
            this.mLcmBrightnessCallback.onLcmPeakChanged(this.mDisplayToken, false, this.mDisplaySensorBrightness > 0);
        }
        setPeakState(0);
        VivoBrightness.getInstance();
        VivoBrightness.onPeakStateChanged(this.mDisplayId, 0);
        VSlog.d(TAG, "display:" + this.mDisplayId + " updatePeakState peak_state=0");
    }

    private void setPeakState(int peakState) {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(peakState);
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_PEAK_STATE, data, null, 0);
                } catch (Exception ex) {
                    VSlog.e(TAG, "Failed to set peak state by binder");
                    VivoLcmUtils.printStackTrace(ex);
                }
            } finally {
                data.recycle();
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    protected void lcmSreDimming(boolean bSreUp) throws Throwable {
        long iSreLevelSrc;
        long iSreLevelSrc2;
        int iSleep;
        int span_value;
        int cur_sre_level;
        int cur_sre_level2;
        long iSreLevelDst;
        long beginStartTime = System.currentTimeMillis();
        int cur_sre_level3 = ORE_LEVEL_MSLEEP_VALUE;
        int span_value2 = ORE_LEVEL_STEP_VALUE;
        if (bSreUp && !this.mCurSreUp) {
            this.mCurSreUp = true;
            iSreLevelSrc = 0;
            iSreLevelSrc2 = 255;
        } else if (!bSreUp && this.mCurSreUp) {
            this.mCurSreUp = false;
            iSreLevelSrc = 255;
            iSreLevelSrc2 = 0;
        } else {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " Ignore case");
                return;
            }
            return;
        }
        if (DEBUG) {
            VSlog.d(TAG, "display:" + this.mDisplayId + " From iSreLevelSrc=" + iSreLevelSrc + " to iSreLevelDst=" + iSreLevelSrc2);
        }
        int cnt = 0;
        long curIntervalTime = 0;
        int cur_sre_level4 = 0;
        while (true) {
            try {
                Thread.sleep(cur_sre_level3);
            } catch (Exception e) {
                VSlog.e(TAG, "display:" + this.mDisplayId + " sre dimming sleep ERROR, exception: " + e);
                VivoLcmUtils.printStackTrace(e);
            }
            long curIntervalTime2 = System.currentTimeMillis() - beginStartTime;
            if (iSreLevelSrc2 > iSreLevelSrc) {
                iSleep = cur_sre_level3;
                cur_sre_level = (int) (((curIntervalTime2 / span_value2) * (iSreLevelSrc2 - iSreLevelSrc)) + iSreLevelSrc);
                span_value = span_value2;
            } else {
                iSleep = cur_sre_level3;
                span_value = span_value2;
                cur_sre_level = (int) (iSreLevelSrc - ((curIntervalTime2 / span_value2) * (iSreLevelSrc - iSreLevelSrc2)));
            }
            if (cur_sre_level < 0) {
                cur_sre_level = 0;
            }
            if (cur_sre_level <= 255) {
                cur_sre_level2 = cur_sre_level;
            } else {
                cur_sre_level2 = 255;
            }
            updateSreToLcm(cur_sre_level2);
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " beginStartTime=" + beginStartTime + " curIntervalTime=" + curIntervalTime2);
                VSlog.d(TAG, "display:" + this.mDisplayId + " cnt=" + cnt + " cur_sre_level=" + cur_sre_level2);
            }
            int cnt2 = cnt + 1;
            synchronized (this.mPowerLock) {
                try {
                    if ((this.mCurSreUp && cur_sre_level2 == 255) || ((!this.mCurSreUp && cur_sre_level2 == 0) || !this.mPowerOn)) {
                        break;
                    }
                    iSreLevelDst = iSreLevelSrc2;
                    try {
                    } catch (Throwable th) {
                        th = th;
                        throw th;
                    }
                } catch (Throwable th2) {
                    th = th2;
                }
            }
            cur_sre_level4 = cur_sre_level2;
            cur_sre_level3 = iSleep;
            span_value2 = span_value;
            curIntervalTime = curIntervalTime2;
            iSreLevelSrc2 = iSreLevelDst;
            cnt = cnt2;
        }
        if (this.mEtUtil != null) {
            if (this.mSreLevel != 0) {
                if (this.mDisplayId != 0) {
                    this.mEtUtil.send(4, this.mSreStartTime, beginStartTime - this.mSreStartTime, this.mSreLevel);
                } else {
                    VivoLcmEventTransferUtils vivoLcmEventTransferUtils = this.mEtUtil;
                    try {
                        long curIntervalTime3 = this.mSreStartTime;
                        vivoLcmEventTransferUtils.send(3, curIntervalTime3, beginStartTime - this.mSreStartTime, this.mSreLevel);
                    } catch (Throwable th3) {
                        th = th3;
                        throw th;
                    }
                }
            }
            this.mSreLevel = cur_sre_level2;
            this.mSreStartTime = System.currentTimeMillis();
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void readyToHbmBrightness() throws InterruptedException {
        if (this.mNeedHbmBlDiming) {
            try {
                Thread.sleep(this.mBlLvlDimmingSpanValue * 2);
            } catch (Exception e) {
                VSlog.e(TAG, "display:" + this.mDisplayId + " ready to hbm sleep ERROR, exception: " + e);
                VivoLcmUtils.printStackTrace(e);
            }
            if (this.mApDimingFromHbm) {
                if (this.mDisplayId == 0) {
                    VSlog.d(TAG, " Main display: write node /sys/lcm/bl_level " + this.mHbmMapLevel[0]);
                    VivoLcmUtils.writeKernelNode("/sys/lcm/bl_level", Integer.toString(this.mHbmMapLevel[0]));
                } else {
                    VSlog.d(TAG, " Second display: write node /sys/lcm/bl_level " + this.mHbmMapLevel[0]);
                    VivoLcmUtils.writeKernelNode("/sys/lcm1/bl_level", Integer.toString(this.mHbmMapLevel[0]));
                }
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void updateBlLevelToLcm(int displayBacklightLevel) {
        if (this.mBlNodeLevel == displayBacklightLevel) {
            return;
        }
        this.mBlNodeLevel = displayBacklightLevel;
        if (this.mNeedHbmBlDiming && this.mDisplayId == 0) {
            if (!this.mHbmBlDimingEnable) {
                this.mHbmBlDimingEnable = true;
            }
            abortAndClearBlDiming();
            this.mSre.onBlLevelDimming(displayBacklightLevel, 0);
            return;
        }
        if (this.mDisplayId == 0) {
            VSlog.d(TAG, " Main display: write node /sys/lcm/bl_level " + displayBacklightLevel);
            VivoLcmUtils.writeKernelNode("/sys/lcm/bl_level", Integer.toString(displayBacklightLevel));
        } else {
            VSlog.d(TAG, " Second display: write node /sys/lcm1/bl_level " + displayBacklightLevel);
            VivoLcmUtils.writeKernelNode("/sys/lcm1/bl_level", Integer.toString(displayBacklightLevel));
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void blNodeLevelDimming(int bDisplayBlNodeLevel) throws InterruptedException, NumberFormatException {
        String lastBlNodeString;
        int cur_blNode_lvl;
        if (!this.mHbmBlDimingEnable) {
            return;
        }
        this.mDoHbmBlDiming = true;
        long beginStartTime = System.currentTimeMillis();
        boolean isReachBlLvl = false;
        if (this.mDisplayId == 0) {
            lastBlNodeString = VivoLcmUtils.readKernelNode("/sys/lcm/bl_level");
        } else {
            lastBlNodeString = VivoLcmUtils.readKernelNode("/sys/lcm1/bl_level");
        }
        try {
            int lastDisplayBlNodeLevel = Integer.parseInt(lastBlNodeString);
            do {
                synchronized (this.mAbortHbmBlDimingLock) {
                    if (this.mAbortHbmBlDiming) {
                        this.mAbortHbmBlDiming = false;
                        VSlog.d(TAG, "blNodeLevelDimming ABORT");
                        this.mDoHbmBlDiming = false;
                        return;
                    }
                    Thread.sleep(this.mBlLvlDimmingSleepTime);
                    long curIntervalTime = System.currentTimeMillis() - beginStartTime;
                    if (bDisplayBlNodeLevel < lastDisplayBlNodeLevel) {
                        cur_blNode_lvl = (int) (lastDisplayBlNodeLevel - ((curIntervalTime / this.mBlLvlDimmingSpanValue) * (lastDisplayBlNodeLevel - bDisplayBlNodeLevel)));
                        if (cur_blNode_lvl <= bDisplayBlNodeLevel) {
                            cur_blNode_lvl = bDisplayBlNodeLevel;
                            isReachBlLvl = true;
                        }
                    } else if (bDisplayBlNodeLevel > lastDisplayBlNodeLevel) {
                        cur_blNode_lvl = (int) (((curIntervalTime / this.mBlLvlDimmingSpanValue) * (bDisplayBlNodeLevel - lastDisplayBlNodeLevel)) + lastDisplayBlNodeLevel);
                        if (cur_blNode_lvl >= bDisplayBlNodeLevel) {
                            cur_blNode_lvl = bDisplayBlNodeLevel;
                            isReachBlLvl = true;
                        }
                    } else {
                        this.mDoHbmBlDiming = false;
                        return;
                    }
                    if (this.mDisplayId == 0) {
                        VSlog.d(TAG, " Main display: Write node /sys/lcm/bl_level " + cur_blNode_lvl);
                        VivoLcmUtils.writeKernelNode("/sys/lcm/bl_level", Integer.toString(cur_blNode_lvl));
                    } else {
                        VSlog.d(TAG, " Second display: Write node /sys/lcm1/bl_level " + cur_blNode_lvl);
                        VivoLcmUtils.writeKernelNode("/sys/lcm1/bl_level", Integer.toString(cur_blNode_lvl));
                    }
                }
            } while (!isReachBlLvl);
            this.mDoHbmBlDiming = false;
        } catch (Exception e) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " bl_lvl dimming ERROR, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void readyToNormalBrightness() throws InterruptedException, NumberFormatException {
        if (this.mNeedHbmBlDiming && this.mDisplayId == 0) {
            if (this.mHbmBlDimingEnable) {
                this.mHbmBlDimingEnable = false;
            }
            abortAndClearBlDiming();
            if (this.mApDimingFromHbm) {
                blLevelForceDiming(this.mHbmMapLevel[0]);
                try {
                    Thread.sleep(this.mBlLvlDimmingSpanValue);
                } catch (InterruptedException e) {
                    VSlog.e(TAG, "display:" + this.mDisplayId + " ready to normal sleep ERROR, exception: " + e);
                    VivoLcmUtils.printStackTrace(e);
                }
                if (this.mDisplayId == 0) {
                    VSlog.d(TAG, " Main display: write node /sys/lcm/bl_level " + this.mNormalMaxBrightness);
                    VivoLcmUtils.writeKernelNode("/sys/lcm/bl_level", Integer.toString(this.mNormalMaxBrightness));
                } else {
                    VSlog.d(TAG, " Second display: write node /sys/lcm1/bl_level " + this.mNormalMaxBrightness);
                    VivoLcmUtils.writeKernelNode("/sys/lcm1/bl_level", Integer.toString(this.mNormalMaxBrightness));
                }
            } else {
                blLevelForceDiming(this.mNormalMaxBrightness);
            }
        } else if (this.mDisplayId == 0) {
            VSlog.d(TAG, " Main display: write node /sys/lcm/bl_level " + this.mNormalMaxBrightness);
            VivoLcmUtils.writeKernelNode("/sys/lcm/bl_level", Integer.toString(this.mNormalMaxBrightness));
        } else {
            VSlog.d(TAG, " Second display: write node /sys/lcm1/bl_level " + this.mNormalMaxBrightness);
            VivoLcmUtils.writeKernelNode("/sys/lcm1/bl_level", Integer.toString(this.mNormalMaxBrightness));
        }
        this.mCurHbmBrightness = this.mNormalMaxBrightness;
        this.mBlNodeLevel = this.mNormalMaxBrightness;
    }

    private void blLevelForceDiming(int displayBacklightLevel) throws InterruptedException, NumberFormatException {
        String lastBlNodeString;
        long beginStartTime = System.currentTimeMillis();
        boolean isReachBlLvl = false;
        if (this.mDisplayId == 0) {
            lastBlNodeString = VivoLcmUtils.readKernelNode("/sys/lcm/bl_level");
        } else {
            lastBlNodeString = VivoLcmUtils.readKernelNode("/sys/lcm1/bl_level");
        }
        try {
            int lastDisplayBlNodeLevel = Integer.parseInt(lastBlNodeString);
            if (lastDisplayBlNodeLevel >= displayBacklightLevel && displayBacklightLevel > 0) {
                while (!isReachBlLvl && this.mDisplaySensorBrightness > 0) {
                    Thread.sleep(this.mBlLvlDimmingSleepTime);
                    long curIntervalTime = System.currentTimeMillis() - beginStartTime;
                    int cur_blNode_lvl = (int) (lastDisplayBlNodeLevel - ((curIntervalTime / this.mBlLvlDimmingSpanValue) * (lastDisplayBlNodeLevel - displayBacklightLevel)));
                    if (cur_blNode_lvl <= displayBacklightLevel) {
                        cur_blNode_lvl = displayBacklightLevel;
                        isReachBlLvl = true;
                    }
                    if (this.mDisplayId == 0) {
                        VSlog.d(TAG, " Main display: Write node /sys/lcm/bl_level " + cur_blNode_lvl);
                        VivoLcmUtils.writeKernelNode("/sys/lcm/bl_level", Integer.toString(cur_blNode_lvl));
                    } else {
                        VSlog.d(TAG, " Second display: Write node /sys/lcm1/bl_level " + cur_blNode_lvl);
                        VivoLcmUtils.writeKernelNode("/sys/lcm1/bl_level", Integer.toString(cur_blNode_lvl));
                    }
                }
                return;
            }
            VSlog.e(TAG, "blLevelForceDiming abort");
        } catch (Exception e) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " bl_lvl force dimming ERROR, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
        }
    }

    private void abortAndClearBlDiming() {
        synchronized (this.mAbortHbmBlDimingLock) {
            if (!this.mAbortHbmBlDiming && this.mNeedHbmBlDiming && this.mDoHbmBlDiming) {
                this.mAbortHbmBlDiming = true;
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    protected boolean needGraySample() {
        if (this.mGray255Bound > 0) {
            return true;
        }
        return false;
    }
}
