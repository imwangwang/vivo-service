package com.android.server.display.brightness.sre;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.IBinder;
import android.os.SystemProperties;
import android.provider.Settings;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.callback.ILcmBrightnessCallback;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoLcmEventTransferUtils;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.location.scenedetect.VivoWeakSigSceneDetector;
import com.vivo.services.rms.display.SceneManager;
import java.util.ArrayList;
import java.util.Calendar;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VivoLcmSreDisplay {
    public static final int BACK_DISPLAY = 1;
    protected static final int HBM_DIMMING_MSLEEP = 30;
    public static final int MAIN_DISPLAY = 0;
    protected static final int SRE_DEFAULT_LIMIT_TIME = 10;
    protected int[] mAmblientDownLevels;
    protected int[] mAmblientUpLevels;
    protected final Context mContext;
    protected int mDisplayId;
    protected VivoLcmEventTransferUtils mEtUtil;
    protected int mHbmDimmingTime;
    protected int mNormalMaxBrightness;
    protected PendingIntent mPendingIntent;
    protected VivoLcmSre mSre;
    protected int mTransitionPoint;
    public static String TAG = "VivoLcmSreDisplay";
    protected static final boolean DEBUG = VivoLcmSre.DEBUG;
    protected static boolean mDsdHbmLimit = false;
    protected IBinder mDisplayToken = null;
    protected VivoSreDisplayPolicy mVivoSreDisplayPolicy = null;
    public volatile boolean mPowerOn = false;
    protected Object mPowerLock = new Object();
    protected volatile int mDisplaySensorBrightness = 0;
    protected volatile int mDisplayFinalBrightness = 0;
    protected boolean mLcmSreEnable = false;
    protected int mCurLux = 0;
    protected int mMaxLightLuxLevel = 29900;
    protected boolean mBeingStrongSunlight = false;
    public boolean mHbmEnable = false;
    protected int mHbmVersion = 0;
    protected long mHbmStartTime = System.currentTimeMillis();
    protected int mHbmLuxThresold = 10000;
    protected int mHbmMapMaxLevel = 0;
    protected int[] mHbmMapLevel = null;
    protected Object mTransitionPointLock = new Object();
    protected int mHbmLimitLevel = -1;
    protected int mRestoreHbmLevel = 0;
    protected volatile int mHbmLevel = 0;
    protected int mBlNodeLevel = 0;
    public boolean mSreEnable = false;
    protected long mSreStartTime = System.currentTimeMillis();
    protected int mSreLuxThresold = 10000;
    protected boolean mCurSreUp = false;
    protected int mSreLevel = 0;
    protected int mSreMaxLevel = 0;
    protected int mCurSreLevel = 0;
    protected int mRestoreSreLevel = 0;
    protected AlarmManager mAlarm = null;
    protected IntentFilter mFilter = null;
    protected int mSreTimeoutConfig = 10;
    protected int mSreTimeoutMinute = this.mSreTimeoutConfig;
    protected boolean mTimerStart = false;
    protected boolean mTimeOutState = false;

    public VivoLcmSreDisplay(int display, Context context, VivoLcmSre sre) {
        this.mDisplayId = -1;
        this.mSre = null;
        this.mNormalMaxBrightness = 2047;
        this.mTransitionPoint = 1700;
        this.mHbmDimmingTime = 0;
        this.mEtUtil = null;
        this.mDisplayId = display;
        this.mContext = context;
        this.mSre = sre;
        if (!LcmFeature.mSupportBrUnifiedMapping) {
            this.mNormalMaxBrightness = LcmSensorManager.lcmFloat2LcmInt(1.0f);
            this.mTransitionPoint = this.mNormalMaxBrightness;
        }
        this.mHbmDimmingTime = LcmFeature.mSupportXdrPhoto ? 200 : 30;
        this.mEtUtil = VivoLcmEventTransferUtils.getInstance();
    }

    public int init(JSONObject sreConfig, AlarmManager alarm, IntentFilter filter) {
        return -2;
    }

    public void setLcmBrightnessCallback(IBinder displayToken, ILcmBrightnessCallback sreLcmBrightnessCallback) {
        if (this.mDisplayToken == null) {
            this.mDisplayToken = displayToken;
        }
    }

    public void clearLcmBrightnessCallback() {
        this.mDisplayToken = null;
    }

    protected void getSreDisplayConfig(JSONObject sreConfig) {
    }

    protected void parseCpuInfo(ArrayList<Integer> cpuList, long[] cpuMaxFreq) {
    }

    protected boolean isLcmSreEnable() {
        if (this.mHbmVersion > 0) {
            VSlog.d(TAG, "display:" + this.mDisplayId + " sre enable version = " + this.mHbmVersion);
            if (!LcmFeature.mSupportHbmBlLvl) {
                return true;
            }
            String sre_enable_str = null;
            if (this.mDisplayId == 0) {
                sre_enable_str = VivoLcmUtils.readKernelNode("/sys/lcm/bl_level");
            } else if (this.mDisplayId == 1) {
                sre_enable_str = VivoLcmUtils.readKernelNode("/sys/lcm1/bl_level");
            }
            return sre_enable_str != null;
        }
        String sre_enable_str2 = null;
        if (this.mDisplayId == 0) {
            sre_enable_str2 = VivoLcmUtils.readKernelNode(LcmContext.LCM_SRE_ENABLE_FRONT);
        } else if (this.mDisplayId == 1) {
            sre_enable_str2 = VivoLcmUtils.readKernelNode(LcmContext.LCM_SRE_ENABLE_BACK_V2);
        }
        if (sre_enable_str2 != null) {
            String sre_enable_str3 = sre_enable_str2.replace("\n", "");
            int iLen = sre_enable_str3.length() <= 2 ? sre_enable_str3.length() : 2;
            try {
                this.mHbmVersion = Integer.parseInt(sre_enable_str3.substring(0, iLen), 10);
            } catch (Exception e) {
                VSlog.e(TAG, "display:" + this.mDisplayId + " get sre enable version failed, exception: " + e);
                VivoLcmUtils.printStackTrace(e);
            }
        }
        VSlog.d(TAG, "display:" + this.mDisplayId + " sre enable version = " + this.mHbmVersion);
        return this.mHbmVersion > 0;
    }

    public int getTransitionPoint() {
        return this.mTransitionPoint;
    }

    public boolean updateDisplaySensorBrightness(int brightness) {
        boolean brightnessStatusChanged = false;
        if (this.mDisplaySensorBrightness == brightness) {
            return false;
        }
        if ((this.mDisplaySensorBrightness < this.mTransitionPoint && brightness >= this.mTransitionPoint) || (this.mDisplaySensorBrightness >= this.mTransitionPoint && brightness < this.mTransitionPoint)) {
            brightnessStatusChanged = true;
        }
        this.mDisplaySensorBrightness = brightness;
        if (LcmFeature.mSupportBrUnifiedMapping) {
            VSlog.d(TAG, "updateDisplaySensorBrightness display: " + this.mDisplayId + ", brightness: " + brightness);
        }
        return brightnessStatusChanged;
    }

    public void updateDisplayFinalBrightness(int brightness) {
        if (LcmFeature.mSupportBrUnifiedMapping && this.mDisplayFinalBrightness != brightness) {
            this.mDisplayFinalBrightness = brightness;
            VSlog.d(TAG, "updateDisplayFinalBrightness display: " + this.mDisplayId + ", brightness: " + brightness);
        }
    }

    public boolean updateDisplayState(int displayState) {
        boolean displayStateChanged;
        if (displayState == 1) {
            if (!this.mPowerOn) {
                return false;
            }
            this.mPowerOn = false;
            displayStateChanged = true;
        } else {
            if (displayState != 2 || this.mPowerOn) {
                return false;
            }
            this.mPowerOn = true;
            displayStateChanged = true;
        }
        VSlog.d(TAG, "display:" + this.mDisplayId + " updateDisplayState displayState=" + this.mPowerOn);
        return displayStateChanged;
    }

    public void updateLuxTable(int maxSensorLightLux) {
        if (this.mHbmVersion >= 4) {
            this.mMaxLightLuxLevel = this.mAmblientUpLevels[this.mAmblientUpLevels.length - 1];
            this.mMaxLightLuxLevel = maxSensorLightLux >= this.mMaxLightLuxLevel ? this.mMaxLightLuxLevel : maxSensorLightLux;
            return;
        }
        int i = this.mHbmVersion;
        int i2 = SceneManager.ANIMATION_PRIORITY;
        int i3 = VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME;
        if (i == 3) {
            if (LcmProperty.mLowNitProject) {
                this.mAmblientUpLevels = new int[]{30000, VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME};
                this.mAmblientDownLevels = new int[]{20000, 30000};
                if (maxSensorLightLux < 40000) {
                    i3 = maxSensorLightLux;
                }
                this.mMaxLightLuxLevel = i3;
                return;
            }
            this.mAmblientUpLevels = new int[]{30000, VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME, 50000, FrozenUtils.ONE_MIN, SceneManager.INTERACTION_PRIORITY, SceneManager.APP_REQUEST_PRIORITY, SceneManager.ANIMATION_PRIORITY};
            this.mAmblientDownLevels = new int[]{20000, 30000, VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME, 50000, FrozenUtils.ONE_MIN, SceneManager.INTERACTION_PRIORITY, SceneManager.APP_REQUEST_PRIORITY};
            if (maxSensorLightLux < 100000) {
                i2 = maxSensorLightLux;
            }
            this.mMaxLightLuxLevel = i2;
            return;
        }
        if (this.mHbmVersion == 2) {
            if (LcmProperty.mLowNitProject) {
                this.mAmblientUpLevels = new int[]{30000, VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME};
                this.mAmblientDownLevels = new int[]{20000, 30000};
                if (maxSensorLightLux < 40000) {
                    i3 = maxSensorLightLux;
                }
                this.mMaxLightLuxLevel = i3;
                return;
            }
            this.mAmblientUpLevels = new int[]{30000, VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME, 50000, FrozenUtils.ONE_MIN, SceneManager.INTERACTION_PRIORITY, SceneManager.APP_REQUEST_PRIORITY};
            this.mAmblientDownLevels = new int[]{20000, 30000, VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME, 50000, FrozenUtils.ONE_MIN, SceneManager.INTERACTION_PRIORITY};
            int i4 = SceneManager.APP_REQUEST_PRIORITY;
            if (maxSensorLightLux < 80000) {
                i4 = maxSensorLightLux;
            }
            this.mMaxLightLuxLevel = i4;
            return;
        }
        this.mAmblientUpLevels = new int[]{25000, 29900, SceneManager.ANIMATION_PRIORITY};
        this.mAmblientDownLevels = new int[]{3500, 21000, 25000};
        if (LcmProperty.mLowNitProject) {
            this.mMaxLightLuxLevel = maxSensorLightLux > 29900 ? 29900 : maxSensorLightLux;
            VSlog.d(TAG, "display:" + this.mDisplayId + " limit maxLightLuxSensorSupport to " + maxSensorLightLux + " for low nit project.");
        }
        if (maxSensorLightLux >= 21000) {
            this.mMaxLightLuxLevel = maxSensorLightLux;
            if (this.mMaxLightLuxLevel == 100000) {
                this.mAmblientUpLevels[0] = 50000;
                this.mAmblientUpLevels[1] = 65000;
                this.mAmblientUpLevels[2] = this.mMaxLightLuxLevel;
                this.mAmblientDownLevels[0] = 29900;
                this.mAmblientDownLevels[1] = 50000;
                this.mAmblientDownLevels[2] = 65000;
                return;
            }
            if (this.mMaxLightLuxLevel >= 29900) {
                this.mAmblientUpLevels[0] = 25000;
                this.mAmblientUpLevels[1] = 29900;
                if (this.mMaxLightLuxLevel == 29900) {
                    this.mAmblientUpLevels[2] = 50000;
                } else {
                    this.mAmblientUpLevels[2] = this.mMaxLightLuxLevel;
                }
                this.mAmblientDownLevels[0] = 3500;
                this.mAmblientDownLevels[1] = 21000;
                this.mAmblientDownLevels[2] = 25000;
                return;
            }
            if (this.mMaxLightLuxLevel >= 25000) {
                this.mAmblientUpLevels[0] = 21000;
                this.mAmblientUpLevels[1] = 25000;
                if (this.mMaxLightLuxLevel == 25000) {
                    this.mAmblientUpLevels[2] = 29900;
                } else {
                    this.mAmblientUpLevels[2] = this.mMaxLightLuxLevel;
                }
                this.mAmblientDownLevels[0] = 3500;
                this.mAmblientDownLevels[1] = 15000;
                this.mAmblientDownLevels[2] = 25000;
                return;
            }
            this.mAmblientUpLevels[0] = 18000;
            this.mAmblientUpLevels[1] = 21000;
            if (this.mMaxLightLuxLevel == 21000) {
                this.mAmblientUpLevels[2] = 25000;
            } else {
                this.mAmblientUpLevels[2] = this.mMaxLightLuxLevel;
            }
            this.mAmblientDownLevels[0] = 3500;
            this.mAmblientDownLevels[1] = 12000;
            this.mAmblientDownLevels[2] = 25000;
        }
    }

    public void initAlarmTimer(AlarmManager alarm, IntentFilter filter) {
        Intent alarmIntent;
        this.mAlarm = alarm;
        this.mFilter = filter;
        try {
            if (this.mDisplayId == 0) {
                alarmIntent = new Intent(LcmContext.SRE_TIMEOUT_FRONT_ACTION).addFlags(1342177280);
            } else {
                alarmIntent = new Intent(LcmContext.SRE_TIMEOUT_BACK_ACTION).addFlags(1342177280);
            }
            this.mPendingIntent = PendingIntent.getBroadcast(this.mContext, 0, alarmIntent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        } catch (Exception e) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " init alarm ERROR, exception: " + e);
            VivoLcmUtils.printStackTrace(e);
        }
        if (this.mDisplayId == 0) {
            this.mFilter.addAction(LcmContext.SRE_TIMEOUT_FRONT_ACTION);
        } else {
            this.mFilter.addAction(LcmContext.SRE_TIMEOUT_BACK_ACTION);
        }
    }

    protected void startAlarm() {
        if (DEBUG) {
            VSlog.d(TAG, "display:" + this.mDisplayId + " startAlarm");
        }
        if (this.mTimerStart) {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " startAlarm: already start timer");
            }
        } else {
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(System.currentTimeMillis());
            calendar.add(12, this.mSreTimeoutMinute);
            this.mTimerStart = true;
            this.mAlarm.setExact(0, calendar.getTimeInMillis(), this.mPendingIntent);
        }
    }

    protected void stopAlarm() {
        if (DEBUG) {
            VSlog.d(TAG, "display:" + this.mDisplayId + " stopAlarm");
        }
        if (!this.mTimerStart) {
            if (DEBUG) {
                VSlog.d(TAG, "display:" + this.mDisplayId + " stopAlarm: already stop timer");
            }
        } else {
            this.mTimerStart = false;
            this.mTimeOutState = false;
            this.mAlarm.cancel(this.mPendingIntent);
        }
    }

    public void updateSreStatus(int lightLux) {
        if (this.mPowerOn && this.mDisplaySensorBrightness >= this.mTransitionPoint && !mDsdHbmLimit) {
            enableSre(lightLux);
        } else if (!this.mPowerOn || this.mDisplaySensorBrightness < this.mTransitionPoint || mDsdHbmLimit) {
            disableSre();
        }
    }

    public void enableSre(int lightLux) {
        lcmLuxChanged(lightLux);
    }

    public void disableSre() {
        this.mBeingStrongSunlight = false;
        this.mCurLux = 0;
        stopAlarm();
    }

    public void lcmLuxChanged(int lux) {
        this.mCurLux = lux;
    }

    public void lcmAlarmChanged() {
        this.mTimeOutState = true;
    }

    public void hbmLimitChanged(int hbmLimitLevel) {
    }

    public void sreLimitChanged(int lightLux) {
    }

    public void alarmTimeLimitChanged() {
        if (isAlarmTimeLimitActivated()) {
            this.mSreTimeoutMinute = getAlarmTimeLimit();
            if (this.mBeingStrongSunlight) {
                stopAlarm();
                startAlarm();
                return;
            }
            return;
        }
        this.mSreTimeoutMinute = this.mSreTimeoutConfig;
        if (this.mBeingStrongSunlight) {
            stopAlarm();
            startAlarm();
        }
    }

    public void hdrChanged(boolean isHdr) {
    }

    public void batteryChanged(int batteryLevel) {
    }

    public void batteryTemperatureChanged(int batteryTemperature) {
    }

    public void boardTemperatureChanged(int boardTemperature) {
    }

    public void shellTemperatureChanged(int shellTemperature) {
    }

    public void packageChanged(String curPackage) {
    }

    public void sampleComponentChange(long[] sampleComponent) {
    }

    public void pulseLevelChanged(int pulseLevel) {
    }

    protected void setHbmProperty(int hbm_level) {
        this.mHbmLevel = hbm_level;
        try {
            SystemProperties.set(LcmProperty.HBM_LEVEL_PROPERTY, Integer.toString(hbm_level));
        } catch (Exception ex) {
            VSlog.e(TAG, "display:" + this.mDisplayId + " set " + LcmProperty.HBM_LEVEL_PROPERTY + " exception happen");
            VivoLcmUtils.printStackTrace(ex);
        }
    }

    public int getHbmLevel() {
        return this.mHbmLevel;
    }

    public void hbmChanged(int hbm_level) {
    }

    public void sreChanged(int sre_level) {
    }

    public void setMaxHbm(int needMaxHbm) {
    }

    public void sreConfigChanged(int sreConfigMinute, int hbmLuxThresold) {
        this.mSreTimeoutConfig = sreConfigMinute;
        this.mHbmLuxThresold = hbmLuxThresold;
    }

    protected void lcmSreDimming(boolean bSreUp) {
    }

    public int getMaxLightLuxLevel() {
        return this.mMaxLightLuxLevel;
    }

    public void readyToHbmBrightness() {
    }

    public void updateBlLevelToLcm(int displayBacklightLevel) {
    }

    public void blNodeLevelDimming(int bDisplayBlNodeLevel) {
    }

    public void readyToNormalBrightness() {
    }

    public void notifyHdrRemapToHbm(int level) {
    }

    protected boolean isAlarmTimeLimitActivated() {
        return 10 != Settings.System.getIntForUser(this.mContext.getContentResolver(), VivoLcmSre.VIVO_ALARM_TIME_LIMIT, 10, 0);
    }

    protected int getAlarmTimeLimit() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VivoLcmSre.VIVO_ALARM_TIME_LIMIT, 10, 0);
    }

    protected boolean isSreLimitActivated() {
        return 1 == Settings.System.getIntForUser(this.mContext.getContentResolver(), VivoLcmSre.VIVO_SRE_LIMIT, 0, 0);
    }

    protected boolean needGraySample() {
        return false;
    }
}
