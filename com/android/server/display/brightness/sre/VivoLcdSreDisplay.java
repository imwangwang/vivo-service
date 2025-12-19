package com.android.server.display.brightness.sre;

import android.app.AlarmManager;
import android.content.Context;
import android.content.IntentFilter;
import com.android.server.display.brightness.VivoLcmBrightnessManager;
import com.android.server.display.brightness.sre.SreLimitList;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoLcdSreDisplay extends VivoLcmSreDisplay {
    private static final int ALL_FLAG = 2;
    private static final int HBM_FLAG = 0;
    private static final int HDR_FLAG = 1;
    private int mCurElecSreLevel;
    private int mCurHbmBrightness;
    private int mCurHbmLevel;
    private boolean mElecSreForce;
    private int mHbmElecSreLevel;
    private int mHdrElecSreLevel;
    private boolean mPackageHbmEnable;
    private SreLimitList mSreLimitList;
    private int mSreMaxLevel_test;
    private static final boolean mElecSreSupport = LcmProperty.getBoolean(LcmProperty.ELEC_SRE_SUPPORT);
    private static int SRE_LEVEL_MSLEEP_VALUE = LcmProperty.getInt(LcmProperty.SRE_MSLEEP, 8);
    private static int SRE_LEVEL_STEP_VALUE = LcmProperty.getInt(LcmProperty.SRE_STEP, 3600);

    public VivoLcdSreDisplay(int display, Context context, VivoLcmSre sre) {
        super(display, context, sre);
        this.mElecSreForce = false;
        this.mSreMaxLevel_test = 0;
        this.mCurHbmLevel = 0;
        this.mCurHbmBrightness = 0;
        this.mHbmElecSreLevel = 0;
        this.mHdrElecSreLevel = 0;
        this.mCurElecSreLevel = 0;
        this.mSreLimitList = null;
        this.mPackageHbmEnable = false;
        VSlog.d(TAG, "create VivoLcdSreDisplay");
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public int init(JSONObject sreConfig, AlarmManager alarm, IntentFilter filter) throws JSONException {
        initElecSreLimitList();
        getSreDisplayConfig(sreConfig);
        this.mLcmSreEnable = isLcmSreEnable();
        if (!this.mLcmSreEnable) {
            VSlog.e(TAG, "This product have not enable sre for display:" + this.mDisplayId);
            return -2;
        }
        this.mHbmEnable = isElecSreEnable();
        this.mSreEnable = isSreEnable();
        if (this.mSreEnable) {
            this.mSreMaxLevel = getLcmSreMaxLevel();
        }
        if (this.mHbmEnable) {
            this.mSreTimeoutMinute = this.mSreTimeoutConfig;
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " adjust sre timeout minute to " + this.mSreTimeoutMinute);
            }
        }
        if (mElecSreSupport && this.mLcmSreEnable && !LcmFeature.mHbmPolicyElecSre) {
            this.mPackageHbmEnable = true;
        }
        initAlarmTimer(alarm, filter);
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
            if (sreDisplayConfig.has("hbmMap") && this.mDisplayId == 0 && (hbmMapArray = sreDisplayConfig.getJSONArray("hbmMap")) != null && hbmMapArray.length() > 0) {
                this.mHbmMapMaxLevel = hbmMapArray.length() - 1;
                this.mHbmMapLevel = new int[hbmMapArray.length()];
                for (int i = 0; i < hbmMapArray.length(); i++) {
                    this.mHbmMapLevel[i] = hbmMapArray.getInt(i);
                    VSlog.d(TAG, "mHbmMapLevel i=" + i + " value=" + this.mHbmMapLevel[i]);
                }
            }
            if (this.mHbmVersion >= 4) {
                JSONArray hbmUpLuxLevelArray = sreDisplayConfig.getJSONArray("hbmUpLuxLevel");
                if (hbmUpLuxLevelArray != null && hbmUpLuxLevelArray.length() > 0) {
                    this.mAmblientUpLevels = new int[hbmUpLuxLevelArray.length()];
                    for (int i2 = 0; i2 < hbmUpLuxLevelArray.length(); i2++) {
                        this.mAmblientUpLevels[i2] = hbmUpLuxLevelArray.getInt(i2);
                        VSlog.d(TAG, "mAmblientUpLevels i=" + i2 + " value=" + this.mAmblientUpLevels[i2]);
                    }
                    this.mMaxLightLuxLevel = this.mAmblientUpLevels[hbmUpLuxLevelArray.length() - 1];
                }
                JSONArray hbmDownLuxLevelArray = sreDisplayConfig.getJSONArray("hbmDownLuxLevel");
                if (hbmDownLuxLevelArray != null && hbmDownLuxLevelArray.length() > 0) {
                    this.mAmblientDownLevels = new int[hbmDownLuxLevelArray.length()];
                    for (int i3 = 0; i3 < hbmDownLuxLevelArray.length(); i3++) {
                        this.mAmblientDownLevels[i3] = hbmDownLuxLevelArray.getInt(i3);
                        VSlog.d(TAG, "mAmblientDownLevels i=" + i3 + " value=" + this.mAmblientDownLevels[i3]);
                    }
                }
                if (sreDisplayConfig.has("hbmLimitTime")) {
                    this.mSreTimeoutConfig = sreDisplayConfig.getInt("hbmLimitTime");
                }
            }
            if (sreDisplayConfig.has("transitionPoint")) {
                this.mTransitionPoint = sreDisplayConfig.getInt("transitionPoint");
            }
            this.mVivoSreDisplayPolicy = new VivoSreDisplayPolicy(this.mDisplayId, sreDisplayConfig);
            VSlog.d(TAG, "display:" + this.mDisplayId + " mTransitionPoint=" + this.mTransitionPoint);
        } catch (Exception e) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " Failed to parse sre config file, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
        }
    }

    private void initElecSreLimitList() {
        this.mSreLimitList = SreLimitList.getInstance(this.mContext);
        this.mSreLimitList.parserAppInfo();
        if (LcmFeature.mHbmPolicyElecSre) {
            sreConfigChanged(this.mSreLimitList.getTimeoutValue(), this.mSreLimitList.getThresold());
        }
        this.mSreLimitList.setSreLimitListUpdateListener(new SreLimitList.SreLimitListUpdateListener() { // from class: com.android.server.display.brightness.sre.VivoLcdSreDisplay.1
            @Override // com.android.server.display.brightness.sre.SreLimitList.SreLimitListUpdateListener
            public void updateSreLimitList() {
                if (LcmFeature.mHbmPolicyElecSre) {
                    VivoLcdSreDisplay.this.sreConfigChanged(VivoLcdSreDisplay.this.mSreLimitList.getTimeoutValue(), VivoLcdSreDisplay.this.mSreLimitList.getThresold());
                }
            }
        });
    }

    private boolean isSreEnable() {
        if (LcmFeature.mIsLtmAvailable) {
            return false;
        }
        if (this.mDisplayId == 0) {
            boolean bSreLevelEnable = VivoLcmUtils.peekKernelNode(LcmContext.LCM_LCD_SRE_LEVEL_FRONT);
            return bSreLevelEnable;
        }
        boolean bSreLevelEnable2 = VivoLcmUtils.peekKernelNode(LcmContext.LCM_LCD_SRE_LEVEL_BACK);
        return bSreLevelEnable2;
    }

    private boolean isElecSreEnable() {
        if (!mElecSreSupport) {
            return false;
        }
        if (this.mDisplayId == 0) {
            boolean bElecSreEnable = VivoLcmUtils.peekKernelNode(LcmContext.LCM_ELEC_SRE_LEVEL_FRONT);
            return bElecSreEnable;
        }
        boolean bElecSreEnable2 = VivoLcmUtils.peekKernelNode(LcmContext.LCM_ELEC_SRE_LEVEL_BACK);
        return bElecSreEnable2;
    }

    private int getLcmSreMaxLevel() throws NumberFormatException {
        String sre_max_str;
        if (this.mDisplayId == 0) {
            sre_max_str = VivoLcmUtils.readKernelNode(LcmContext.LCM_LCD_SRE_MAX_LEVEL_FRONT);
        } else {
            sre_max_str = VivoLcmUtils.readKernelNode(LcmContext.LCM_LCD_SRE_MAX_LEVEL_BACK);
        }
        if (sre_max_str == null) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " read sre max failed");
            return -1;
        }
        String sre_max_str2 = sre_max_str.replace("\n", "");
        int iLen = sre_max_str2.length() <= 2 ? sre_max_str2.length() : 2;
        try {
            int iSreMaxLevel = Integer.parseInt(sre_max_str2.substring(0, iLen), 16);
            return iSreMaxLevel;
        } catch (Exception e) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " read sre max failed, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
            return -1;
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void disableSre() throws InterruptedException {
        if (!this.mLcmSreEnable) {
            return;
        }
        super.disableSre();
        if (this.mHbmEnable) {
            if (this.mRestoreHbmLevel > 0) {
                this.mRestoreHbmLevel = 0;
            }
            if (this.mDisplaySensorBrightness > 0 && this.mHbmVersion >= 4) {
                updateHbmToLcmWithDimming(0, 0);
            } else {
                if (this.mHbmVersion >= 4) {
                    setElecSreLevel(0, 2);
                }
                setHbmProperty(0);
                if (!LcmFeature.mSupportHbmBlLvl) {
                    updateElecSreToLcm(0);
                }
            }
            this.mCurHbmLevel = 0;
            this.mCurHbmBrightness = 0;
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
    public void hbmChanged(int hbm_level) throws InterruptedException {
        if (this.mHbmEnable) {
            if (this.mCurElecSreLevel != hbm_level) {
                if (hbm_level <= 0) {
                    stopAlarm();
                }
                if (this.mCurElecSreLevel <= 0) {
                    startAlarm();
                }
            }
            updateHbmToLcmWithDimming(hbm_level < 0 ? 0 : hbm_level, 2);
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void sreChanged(int sre_level) throws Throwable {
        if (this.mSreEnable) {
            if (sre_level == 0) {
                this.mSreMaxLevel_test = this.mSreMaxLevel;
                this.mSreMaxLevel = 255;
                updateSreToLcm(0);
            } else if (sre_level == 1) {
                this.mCurSreUp = true;
                lcmSreDimming(false);
            } else if (sre_level == 2) {
                this.mCurSreUp = false;
                lcmSreDimming(true);
            } else if (sre_level == 3) {
                this.mSreMaxLevel = this.mSreMaxLevel_test;
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void lcmLuxChanged(int lux) throws Throwable {
        if (!this.mLcmSreEnable || !this.mPowerOn || this.mDisplaySensorBrightness < this.mTransitionPoint) {
            return;
        }
        boolean bRaiseUp = lux > this.mCurLux;
        this.mCurLux = lux;
        int iHbmLevel = this.mRestoreHbmLevel;
        boolean hbmActive = this.mHbmEnable && this.mPackageHbmEnable;
        boolean bSreChange = false;
        boolean bSreUp = false;
        VSlog.d(TAG, "display:" + this.mDisplayId + " luxChangeForLcd hbmActive=" + hbmActive + " mHbmElecSreLevel=" + this.mHbmElecSreLevel + " mCurElecSreLevel=" + this.mCurElecSreLevel);
        if (bRaiseUp) {
            if (this.mHbmVersion >= 4) {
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
                        if (this.mRestoreHbmLevel < i + 1) {
                            iHbmLevel = i + 1;
                        }
                    }
                    i++;
                }
            } else {
                int iLength2 = this.mHbmLuxThresold;
                if (lux >= iLength2) {
                    iHbmLevel = 1;
                }
            }
            VSlog.d(TAG, "display:" + this.mDisplayId + " up iHbmLevel=" + iHbmLevel);
            this.mRestoreHbmLevel = iHbmLevel;
            if (lux >= this.mSreLuxThresold && this.mSreEnable && !this.mCurSreUp) {
                bSreUp = true;
                bSreChange = true;
            }
        } else {
            if (this.mHbmVersion >= 4) {
                int iLength3 = this.mAmblientDownLevels.length;
                int i2 = iLength3 - 1;
                while (true) {
                    if (i2 < 0) {
                        break;
                    }
                    if (i2 == 0) {
                        if (lux < this.mAmblientDownLevels[i2]) {
                            iHbmLevel = 0;
                        }
                    } else if (lux <= this.mAmblientDownLevels[i2] && lux > this.mAmblientDownLevels[i2 - 1]) {
                        if (this.mRestoreHbmLevel > i2) {
                            iHbmLevel = i2;
                        }
                    }
                    i2--;
                }
            } else {
                int iLength4 = this.mHbmLuxThresold;
                if (lux < iLength4) {
                    iHbmLevel = 0;
                }
            }
            VSlog.d(TAG, "display:" + this.mDisplayId + " down iHbmLevel=" + iHbmLevel);
            this.mRestoreHbmLevel = iHbmLevel;
            if (lux < this.mSreLuxThresold && this.mSreEnable && this.mCurSreUp) {
                bSreUp = false;
                bSreChange = true;
            }
        }
        if (hbmActive) {
            if (this.mHbmLimitLevel >= 0 && iHbmLevel > this.mHbmLimitLevel) {
                iHbmLevel = this.mHbmLimitLevel;
            }
            if (iHbmLevel > 0 && !this.mBeingStrongSunlight) {
                this.mBeingStrongSunlight = true;
                startAlarm();
            }
            if (iHbmLevel <= 0 && this.mBeingStrongSunlight) {
                this.mBeingStrongSunlight = false;
                stopAlarm();
            }
        }
        VSlog.d(TAG, "display:" + this.mDisplayId + ", luxChangeForLcd bSreUp=" + bSreUp + ", bSreChange=" + bSreChange + ", mTimeOutState=" + this.mTimeOutState + ", mBeingStrongSunlight=" + this.mBeingStrongSunlight + ", mHbmLimitLevel=" + this.mHbmLimitLevel + ", mSreEnable=" + this.mSreEnable);
        if (!this.mTimeOutState) {
            if (hbmActive) {
                checkAndUpdateHbmLevel(iHbmLevel);
            }
            if (this.mSreEnable && bSreChange) {
                lcmSreDimming(bSreUp);
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void lcmAlarmChanged() throws Throwable {
        if (this.mHbmEnable) {
            updateHbmToLcmWithDimming(0, 0);
        }
        if (this.mSreEnable) {
            lcmSreDimming(false);
        }
        if (this.mLcmSreEnable) {
            super.lcmAlarmChanged();
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void batteryChanged(int batteryLevel) throws InterruptedException {
        if (this.mVivoSreDisplayPolicy != null) {
            this.mVivoSreDisplayPolicy.updateBatteryPercent(batteryLevel);
            if (this.mHbmVersion >= 4) {
                updateHbmToLcmWithDimming(this.mCurHbmLevel, 0);
            }
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void batteryTemperatureChanged(int batteryTemperature) {
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void boardTemperatureChanged(int boardTemperature) {
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void shellTemperatureChanged(int shellTemperature) {
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void packageChanged(String curPackage) throws InterruptedException {
        boolean packageHbmEnable;
        if (curPackage != null && mElecSreSupport && LcmFeature.mHbmPolicyElecSre && this.mPackageHbmEnable != (packageHbmEnable = this.mSreLimitList.getElecSreWhiteListContains(curPackage))) {
            VSlog.d(TAG, "packageHbmLimitChanged packageHbmEnable=" + packageHbmEnable);
            if (this.mBeingStrongSunlight && !packageHbmEnable) {
                this.mBeingStrongSunlight = false;
                stopAlarm();
                VSlog.d(TAG, "display:" + this.mDisplayId + " packageChanged disable elec_sre");
                checkAndUpdateHbmLevel(0);
            } else if (packageHbmEnable && !this.mBeingStrongSunlight && this.mRestoreHbmLevel > 0) {
                int curHbmLevel = (this.mHbmLimitLevel < 0 || this.mRestoreHbmLevel <= this.mHbmLimitLevel) ? this.mRestoreHbmLevel : this.mHbmLimitLevel;
                if (curHbmLevel > 0) {
                    this.mBeingStrongSunlight = true;
                    startAlarm();
                    VSlog.d(TAG, "display:" + this.mDisplayId + " packageChanged enable elec_sre");
                }
                if (!this.mTimeOutState) {
                    checkAndUpdateHbmLevel(curHbmLevel);
                }
            }
            this.mPackageHbmEnable = packageHbmEnable;
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void hbmLimitChanged(int hbmLimitLevel) throws InterruptedException {
        if (this.mHbmEnable && this.mHbmLimitLevel != hbmLimitLevel && hbmLimitLevel <= this.mHbmMapMaxLevel) {
            VSlog.d(TAG, "display:" + this.mDisplayId + " updateElecSreLimit hbmLimitLevel=" + hbmLimitLevel + ", hbmEnable=" + this.mHbmEnable);
            if (this.mBeingStrongSunlight && hbmLimitLevel >= 0) {
                if (hbmLimitLevel == 0) {
                    this.mBeingStrongSunlight = false;
                    stopAlarm();
                }
                if (!this.mTimeOutState) {
                    checkAndUpdateHbmLevel(hbmLimitLevel);
                }
            } else if (hbmLimitLevel < 0 && this.mRestoreHbmLevel > 0 && this.mPackageHbmEnable) {
                if (this.mHbmLimitLevel == 0) {
                    this.mBeingStrongSunlight = true;
                    startAlarm();
                }
                if (!this.mTimeOutState) {
                    checkAndUpdateHbmLevel(this.mRestoreHbmLevel);
                }
            }
            this.mHbmLimitLevel = hbmLimitLevel;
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
    public void notifyHdrRemapToHbm(int hbm_level) throws InterruptedException {
        if (this.mLcmSreEnable && !LcmFeature.mSupportHbmBlLvl) {
            updateElecSreToLcmWithDimming(hbm_level, 1);
        }
    }

    private void updateSreToLcm(int sre_level) {
        if (this.mCurSreLevel == sre_level) {
            if (DEBUG) {
                VSlog.d(TAG, "updateSreToLcm display=" + this.mDisplayId + " ignore same sre_level " + sre_level);
                return;
            }
            return;
        }
        if (this.mDisplayId == 0) {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + LcmContext.LCM_LCD_SRE_LEVEL_FRONT + " " + sre_level);
            }
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_LCD_SRE_LEVEL_FRONT, Integer.toString(sre_level));
        } else {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + LcmContext.LCM_LCD_SRE_LEVEL_BACK + " " + sre_level);
            }
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_LCD_SRE_LEVEL_BACK, Integer.toString(sre_level));
        }
        this.mCurSreLevel = sre_level;
    }

    private void checkAndUpdateHbmLevel(int iHbmLevel) throws InterruptedException {
        VSlog.d(TAG, "display:" + this.mDisplayId + " Update hbm_level to " + iHbmLevel);
        if (this.mHbmVersion >= 4) {
            updateHbmToLcmWithDimming(iHbmLevel, 0);
        } else {
            setHbmProperty(iHbmLevel);
            updateElecSreToLcm(iHbmLevel);
        }
    }

    private void updateHbmToLcmWithDimming(int iHbmLevel, int hbm_flag) throws InterruptedException {
        if (this.mHbmMapLevel == null || this.mHbmMapLevel.length <= 0 || iHbmLevel > this.mHbmMapMaxLevel) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " invalid hbm level from " + this.mCurHbmLevel + " to " + iHbmLevel);
            return;
        }
        int finalHbmBrightness = this.mVivoSreDisplayPolicy != null ? this.mVivoSreDisplayPolicy.mapToFinalHbmLevel(this.mHbmMapLevel[iHbmLevel]) : this.mHbmMapLevel[iHbmLevel];
        if (LcmFeature.mSupportHbmBlLvl) {
            if (this.mCurHbmLevel != iHbmLevel) {
                setHbmProperty(iHbmLevel);
                this.mCurHbmLevel = iHbmLevel;
            }
            setHbmBrightness(finalHbmBrightness);
            return;
        }
        updateElecSreToLcmWithDimming(finalHbmBrightness, hbm_flag);
    }

    private void setElecSreLevel(int elec_sre_level, int hbm_flag) {
        if (hbm_flag == 0) {
            if (this.mHbmElecSreLevel != elec_sre_level) {
                this.mHbmElecSreLevel = elec_sre_level;
            }
        } else if (hbm_flag == 1) {
            if (this.mHdrElecSreLevel != elec_sre_level) {
                this.mHdrElecSreLevel = elec_sre_level;
            }
        } else {
            this.mHbmElecSreLevel = elec_sre_level;
            this.mHdrElecSreLevel = elec_sre_level;
        }
    }

    private void updateElecSreToLcmWithDimming(int elec_sre_level, int hbm_flag) throws InterruptedException {
        setElecSreLevel(elec_sre_level, hbm_flag);
        int finalElecSreLevel = this.mHbmElecSreLevel >= this.mHdrElecSreLevel ? this.mHbmElecSreLevel : this.mHdrElecSreLevel;
        setHbmProperty(finalElecSreLevel);
        VSlog.d(TAG, "display:" + this.mDisplayId + " updateElecSreToLcmWithDimming elec_sre_level=" + finalElecSreLevel);
        if (this.mSre.mTestState) {
            updateElecSreToLcm(finalElecSreLevel);
            return;
        }
        if (finalElecSreLevel > this.mCurElecSreLevel) {
            for (int i = this.mCurElecSreLevel + 1; i <= finalElecSreLevel; i++) {
                updateElecSreToLcm(i);
                if (i < finalElecSreLevel) {
                    try {
                        Thread.sleep(this.mHbmDimmingTime);
                    } catch (Exception e) {
                        VSlog.e(TAG, "display:" + this.mDisplayId + "else_sre dimming sleep ERROR, exception: " + e);
                        VivoLcmUtils.printStackTrace(e);
                    }
                }
            }
            return;
        }
        if (finalElecSreLevel < this.mCurElecSreLevel) {
            for (int i2 = this.mCurElecSreLevel - 1; i2 >= finalElecSreLevel; i2--) {
                updateElecSreToLcm(i2);
                if (i2 > finalElecSreLevel) {
                    try {
                        Thread.sleep(this.mHbmDimmingTime);
                    } catch (Exception e2) {
                        VSlog.e(TAG, "display:" + this.mDisplayId + "else_sre dimming sleep ERROR, exception: " + e2);
                        VivoLcmUtils.printStackTrace(e2);
                    }
                }
            }
        }
    }

    private void updateElecSreToLcm(int elec_sre_level) {
        if (this.mCurElecSreLevel == elec_sre_level) {
            return;
        }
        this.mCurElecSreLevel = elec_sre_level;
        if (this.mSre.mTestState) {
            return;
        }
        if (this.mDisplayId == 0) {
            VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + LcmContext.LCM_ELEC_SRE_LEVEL_FRONT + " " + elec_sre_level);
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_ELEC_SRE_LEVEL_FRONT, Integer.toString(elec_sre_level));
        } else {
            VSlog.d(TAG, "display:" + this.mDisplayId + " Write node " + LcmContext.LCM_ELEC_SRE_LEVEL_BACK + " " + elec_sre_level);
            VivoLcmUtils.writeKernelNode(LcmContext.LCM_ELEC_SRE_LEVEL_BACK, Integer.toString(elec_sre_level));
        }
    }

    private int caculateDimmingLevel(int hbmBrightness) {
        for (int i = 0; i < this.mHbmMapLevel.length; i++) {
            if (this.mHbmMapLevel[i] >= hbmBrightness) {
                int dimmingLevel = i;
                return dimmingLevel;
            }
        }
        return 0;
    }

    private void setHbmBrightness(int hbmBrightness) throws InterruptedException {
        if (this.mCurHbmBrightness == hbmBrightness) {
            return;
        }
        VSlog.d(TAG, "display:" + this.mDisplayId + " setHbmBrightness: " + hbmBrightness);
        if (!this.mSre.mTestState && this.mHbmMapLevel != null && this.mHbmMapLevel.length > 0) {
            VivoLcmBrightnessManager sVivoLcmBrightnessManager = VivoLcmBrightnessManager.getInstance(this.mContext);
            if (hbmBrightness > this.mCurHbmBrightness) {
                int i = caculateDimmingLevel(this.mCurHbmBrightness);
                while (i < caculateDimmingLevel(hbmBrightness)) {
                    sVivoLcmBrightnessManager.setHbmState(this.mDisplayId, i > 0, this.mHbmMapLevel[i]);
                    try {
                        Thread.sleep(this.mHbmDimmingTime);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    i++;
                }
            } else {
                int i2 = caculateDimmingLevel(this.mCurHbmBrightness) - 1;
                while (i2 >= caculateDimmingLevel(hbmBrightness)) {
                    sVivoLcmBrightnessManager.setHbmState(this.mDisplayId, i2 > 0, this.mHbmMapLevel[i2]);
                    try {
                        Thread.sleep(this.mHbmDimmingTime);
                    } catch (Exception e2) {
                        e2.printStackTrace();
                    }
                    i2--;
                }
            }
            int i3 = this.mDisplayId;
            sVivoLcmBrightnessManager.setHbmState(i3, hbmBrightness > this.mHbmMapLevel[0], hbmBrightness);
        }
        this.mCurHbmBrightness = hbmBrightness;
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void updateBlLevelToLcm(int displayBacklightLevel) {
        if (this.mBlNodeLevel == displayBacklightLevel) {
            return;
        }
        this.mBlNodeLevel = displayBacklightLevel;
        if (this.mDisplayId == 0) {
            VSlog.d(TAG, " Main display: write node /sys/lcm/bl_level " + displayBacklightLevel);
            VivoLcmUtils.writeKernelNode("/sys/lcm/bl_level", Integer.toString(displayBacklightLevel));
        } else {
            VSlog.d(TAG, " Second display: write node /sys/lcm1/bl_level " + displayBacklightLevel);
            VivoLcmUtils.writeKernelNode("/sys/lcm1/bl_level", Integer.toString(displayBacklightLevel));
        }
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    public void readyToNormalBrightness() {
        updateBlLevelToLcm(this.mNormalMaxBrightness);
    }

    @Override // com.android.server.display.brightness.sre.VivoLcmSreDisplay
    protected void lcmSreDimming(boolean bSreUp) throws Throwable {
        long iSreLevelSrc;
        long iSreLevelSrc2;
        int iSleep;
        int iSleep2;
        int cur_sre_level;
        int cur_sre_level2;
        int cur_sre_level3;
        long beginStartTime = System.currentTimeMillis();
        int iSleep3 = SRE_LEVEL_MSLEEP_VALUE;
        int span_value = SRE_LEVEL_STEP_VALUE;
        long j = this.mSreMaxLevel;
        if (bSreUp && !this.mCurSreUp) {
            long iSreLevelDst = this.mSreMaxLevel;
            this.mCurSreUp = true;
            iSreLevelSrc = 0;
            iSreLevelSrc2 = iSreLevelDst;
        } else if (!bSreUp && this.mCurSreUp) {
            long iSreLevelSrc3 = this.mSreMaxLevel;
            this.mCurSreUp = false;
            iSreLevelSrc = iSreLevelSrc3;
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
        if (this.mSreMaxLevel > 2) {
            iSleep = iSleep3;
            iSleep2 = 0;
            cur_sre_level = 0;
        } else {
            span_value = 30;
            iSleep = 5;
            iSleep2 = 0;
            cur_sre_level = 0;
        }
        while (true) {
            try {
                Thread.sleep(iSleep);
            } catch (Exception e) {
                VSlog.e(TAG, "display:" + this.mDisplayId + "sre dimming sleep ERROR, exception: " + e);
                VivoLcmUtils.printStackTrace(e);
            }
            long curIntervalTime = System.currentTimeMillis() - beginStartTime;
            if (iSreLevelSrc2 > iSreLevelSrc) {
                cur_sre_level2 = (int) (((curIntervalTime / span_value) * (iSreLevelSrc2 - iSreLevelSrc)) + iSreLevelSrc);
            } else {
                cur_sre_level2 = (int) (iSreLevelSrc - ((curIntervalTime / span_value) * (iSreLevelSrc - iSreLevelSrc2)));
            }
            if (cur_sre_level2 < 0) {
                cur_sre_level2 = 0;
            }
            if (cur_sre_level2 <= this.mSreMaxLevel) {
                cur_sre_level3 = cur_sre_level2;
            } else {
                int cur_sre_level4 = this.mSreMaxLevel;
                cur_sre_level3 = cur_sre_level4;
            }
            updateSreToLcm(cur_sre_level3);
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " beginStartTime=" + beginStartTime + " curIntervalTime=" + curIntervalTime);
                VSlog.d(TAG, "display:" + this.mDisplayId + " cnt=" + iSleep2 + " cur_sre_level=" + cur_sre_level3);
            }
            int cnt = iSleep2 + 1;
            synchronized (this.mPowerLock) {
                try {
                    if (this.mCurSreUp) {
                        try {
                            if (cur_sre_level3 == this.mSreMaxLevel) {
                                break;
                            }
                        } catch (Throwable th) {
                            th = th;
                            throw th;
                        }
                    }
                    if ((!this.mCurSreUp && cur_sre_level3 == 0) || !this.mPowerOn) {
                        break;
                    }
                    try {
                    } catch (Throwable th2) {
                        th = th2;
                        throw th;
                    }
                } catch (Throwable th3) {
                    th = th3;
                }
            }
            cur_sre_level = cur_sre_level3;
            iSleep2 = cnt;
        }
        if (this.mEtUtil != null) {
            if (this.mSreLevel != 0 && this.mDisplayId == 0) {
                this.mEtUtil.send(5, this.mSreStartTime, beginStartTime - this.mSreStartTime, this.mSreLevel);
            }
            this.mSreLevel = cur_sre_level3;
            this.mSreStartTime = System.currentTimeMillis();
        }
    }
}
