package com.android.server.display.fps.ltpo;

import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoRrpDisplay {
    private static final String LTPO_MIN_FPS = "ltpo_min_fps";
    private static final String TAG = "VivoRefreshRatePolicyService";
    private int mDisplayId;
    private boolean mSupportLtpoNode;
    private RrpPanelInfo mRrpPanelInfo = null;
    private String mCurRefreshRatebottom = null;
    private String mLastRefreshRatebottom = "unknown";
    private int mActiveFps = -1;
    private boolean mCurPackageInRrp = false;
    private boolean mIsLtpoModeSettingEnabled = false;
    private int mCurDisplayState = 0;
    private int mCurDisplayBrightness = -1;
    private float[] mSampleComponentPercent = null;
    private int mGrayState = 0;
    private int mInputMethodState = 0;

    public VivoRrpDisplay(int displayId) {
        this.mDisplayId = -1;
        this.mSupportLtpoNode = false;
        this.mDisplayId = displayId;
        if (this.mDisplayId == 0) {
            this.mSupportLtpoNode = VivoLcmUtils.peekKernelNode(LcmContext.VIVO_LCM_RRP);
        } else if (this.mDisplayId == 1) {
            this.mSupportLtpoNode = VivoLcmUtils.peekKernelNode(LcmContext.VIVO_LCM1_RRP);
        }
    }

    protected void setActiveFps(int activeFps) {
        if (this.mActiveFps != activeFps) {
            this.mActiveFps = activeFps;
            VSlog.d(TAG, "display[" + this.mDisplayId + "] updateActiveFpsMode active fps: " + this.mActiveFps);
        }
    }

    protected void initRrpPanelInfo(RrpConfigList rrpConfigList) {
        this.mRrpPanelInfo = rrpConfigList.getPresentPanelInfo(this.mDisplayId);
    }

    protected void displayLtpoChange() {
        boolean darkColorEnable = VivoRefreshRatePolicyService.mDarkColorEnable;
        int curAppType = VivoRefreshRatePolicyService.mCurAppType;
        int refreshRateMode = VivoRefreshRatePolicyService.mRrpConfigVersion > 1 ? this.mActiveFps : VivoRefreshRatePolicyService.mRefreshRateMode;
        String curPackage = VivoRefreshRatePolicyService.mCurPackage;
        String curActivity = VivoRefreshRatePolicyService.mCurActivity;
        if (this.mCurDisplayBrightness <= 0 || this.mRrpPanelInfo == null || refreshRateMode <= 0) {
            if (this.mCurDisplayBrightness < 0) {
                VSlog.e(TAG, "display[" + this.mDisplayId + "] illegal nitBrightness: " + this.mCurDisplayBrightness);
                return;
            } else if (this.mRrpPanelInfo == null) {
                VSlog.e(TAG, "display[" + this.mDisplayId + "] rrpPanelInfo is null");
                return;
            } else {
                if (refreshRateMode <= 0) {
                    VSlog.e(TAG, "display[" + this.mDisplayId + "] refreshRate is illegal");
                    return;
                }
                return;
            }
        }
        checkAndUpdateGrayState(darkColorEnable, this.mCurDisplayBrightness);
        if (darkColorEnable) {
            RrpPackageInfo bRrpPackageInfo = this.mRrpPanelInfo.getRrpPackageInfoWithNightModeOn(curPackage, curActivity, curAppType, this.mCurDisplayBrightness, refreshRateMode, this.mSampleComponentPercent);
            if (bRrpPackageInfo != null) {
                this.mCurRefreshRatebottom = bRrpPackageInfo.getBottomFps(this.mInputMethodState);
                this.mCurPackageInRrp = true;
            } else {
                this.mCurPackageInRrp = false;
            }
        } else {
            RrpPackageInfo bRrpPackageInfo2 = this.mRrpPanelInfo.getRrpPackageInfoWithNightModeOff(curPackage, curActivity, curAppType, this.mCurDisplayBrightness, refreshRateMode, this.mSampleComponentPercent);
            if (bRrpPackageInfo2 != null) {
                this.mCurRefreshRatebottom = bRrpPackageInfo2.getBottomFps(this.mInputMethodState);
                this.mCurPackageInRrp = true;
            } else {
                this.mCurPackageInRrp = false;
            }
        }
        setRefreshRateBottom(false);
    }

    protected void displayBrightnessChange(int brightness) {
        int brightnessNit = LcmFeature.mSupportBrUnifiedMapping ? brightness : LcmSensorManager.lcm2nit(brightness);
        if (this.mCurDisplayBrightness == brightnessNit) {
            return;
        }
        VSlog.d(TAG, "display[" + this.mDisplayId + "]  displayBrightnessChange brightness(nit): " + brightnessNit);
        this.mCurDisplayBrightness = brightnessNit;
        displayLtpoChange();
    }

    protected void displayStateChange(int displayState) {
        if (this.mCurDisplayState == displayState) {
            return;
        }
        VSlog.d(TAG, "display[" + this.mDisplayId + "]  displayStateChange display_state: " + displayState);
        this.mCurDisplayState = displayState;
        if (displayState == 2) {
            setRefreshRateBottom(true);
        }
    }

    protected void displaySampleComponentChange(long[] sampleComponent) {
        long sum = 0;
        if (sampleComponent == null || sampleComponent.length <= 0) {
            VSlog.e(TAG, "display[" + this.mDisplayId + "] sampleComponent is empty, please check it");
            return;
        }
        if (VivoRefreshRatePolicyService.DBG) {
            VSlog.d(TAG, "display[" + this.mDisplayId + "] colorSampleComponent length: " + sampleComponent.length);
        }
        if (this.mSampleComponentPercent == null) {
            this.mSampleComponentPercent = new float[sampleComponent.length];
        }
        for (long j : sampleComponent) {
            sum += j;
        }
        if (sum > 0) {
            for (int i = 0; i < sampleComponent.length; i++) {
                this.mSampleComponentPercent[i] = (sampleComponent[i] / sum) * 100.0f;
                if (VivoRefreshRatePolicyService.DBG) {
                    VSlog.d(TAG, "display[" + this.mDisplayId + "] mSampleComponentPercent[" + i + "]=" + this.mSampleComponentPercent[i]);
                }
            }
            displayLtpoChange();
        }
    }

    protected void displayActiveFpsChange(int activeFps) {
        setActiveFps(activeFps);
        if (this.mActiveFps < 0) {
            VSlog.e(TAG, "display[" + this.mDisplayId + "] Active Fps: " + this.mActiveFps);
        } else if (VivoRefreshRatePolicyService.mRrpConfigVersion > 1) {
            displayLtpoChange();
        } else {
            setRefreshRateBottom(false);
        }
    }

    protected void updateLtpoModeFps(String minFpsMode) {
        if (minFpsMode == null || minFpsMode.equals("null")) {
            this.mIsLtpoModeSettingEnabled = false;
            setRefreshRateBottom(true);
        } else {
            this.mIsLtpoModeSettingEnabled = true;
            updateLtpoModeNode(minFpsMode);
        }
    }

    protected void setRefreshRateBottom(boolean isForceSet) {
        if (!this.mSupportLtpoNode) {
            VSlog.e(TAG, "display[" + this.mDisplayId + "] fail to find the kernel_node of ltpo, cannot set");
            return;
        }
        if (this.mIsLtpoModeSettingEnabled || VivoRefreshRatePolicyService.mIsRequestMinFpsEnabled) {
            return;
        }
        if (this.mCurRefreshRatebottom != null && !this.mCurRefreshRatebottom.equals("-1") && this.mRrpPanelInfo != null && this.mCurPackageInRrp && VivoRefreshRatePolicyService.mRrpState && !VivoRefreshRatePolicyService.mEngineermodeOn && LcmFeature.mLtpoMinFpsEnable) {
            if (!this.mLastRefreshRatebottom.equals(this.mCurRefreshRatebottom) || isForceSet) {
                updateLtpoModeNode(this.mCurRefreshRatebottom);
                return;
            }
            return;
        }
        if (this.mActiveFps > 0) {
            if (!this.mLastRefreshRatebottom.equals(Integer.toString(this.mActiveFps)) || isForceSet) {
                updateLtpoModeNode(Integer.toString(this.mActiveFps));
                return;
            }
            return;
        }
        VSlog.e(TAG, "display[" + this.mDisplayId + "] fail to get correct fresh rate");
    }

    protected void updateLtpoModeNode(String refreshRateBottom) {
        if (getAutoMode() <= 0) {
            return;
        }
        if (this.mDisplayId == 0) {
            VSlog.d(TAG, "display[" + this.mDisplayId + "] writeKernelNode " + refreshRateBottom + " into " + LcmContext.VIVO_LCM_RRP);
            VivoLcmUtils.writeKernelNode(LcmContext.VIVO_LCM_RRP, refreshRateBottom);
        } else if (this.mDisplayId == 1) {
            VSlog.d(TAG, "display[" + this.mDisplayId + "] writeKernelNode " + refreshRateBottom + " into " + LcmContext.VIVO_LCM1_RRP);
            VivoLcmUtils.writeKernelNode(LcmContext.VIVO_LCM1_RRP, refreshRateBottom);
        }
        this.mLastRefreshRatebottom = refreshRateBottom;
    }

    protected void updateInputMethodState(int state) {
        if (this.mInputMethodState != state) {
            this.mInputMethodState = state;
            displayLtpoChange();
        }
    }

    private void checkAndUpdateGrayState(boolean darkColorEnable, int brightnessNit) {
        if (!LcmFeature.mLtpoGrayLimit || this.mRrpPanelInfo == null || brightnessNit < 0) {
            return;
        }
        int[] grayBrightnessNitBound = this.mRrpPanelInfo.getGrayBrightnessNitBound(darkColorEnable);
        if (brightnessNit <= grayBrightnessNitBound[0] && brightnessNit >= grayBrightnessNitBound[1]) {
            this.mGrayState = 1;
        } else {
            this.mSampleComponentPercent = null;
            this.mGrayState = 0;
        }
    }

    private int getAutoMode() throws NumberFormatException {
        String ltpoNodeStr = null;
        if (this.mDisplayId == 0) {
            ltpoNodeStr = VivoLcmUtils.readKernelNode(LcmContext.VIVO_LCM_RRP);
        } else if (this.mDisplayId == 1) {
            ltpoNodeStr = VivoLcmUtils.readKernelNode(LcmContext.VIVO_LCM1_RRP);
        }
        StringBuffer strBuf = new StringBuffer(1);
        if (ltpoNodeStr == null) {
            VSlog.d(TAG, "display[" + this.mDisplayId + "] Fail to get ltpo_node_string");
            return -1;
        }
        int i = 0;
        while (true) {
            if (i >= ltpoNodeStr.length()) {
                break;
            }
            char cur = ltpoNodeStr.charAt(i);
            if (!Character.isDigit(cur)) {
                i++;
            } else {
                strBuf.append(cur);
                break;
            }
        }
        int i2 = strBuf.length();
        if (i2 <= 0) {
            VSlog.d(TAG, "display[" + this.mDisplayId + "] Fail to get auto_mode");
            return -1;
        }
        try {
            int autoMode = Integer.parseInt(strBuf.toString());
            return autoMode;
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
            return -1;
        }
    }

    private int getLtpoMode() throws NumberFormatException {
        String ltpoNodeStr = null;
        if (this.mDisplayId == 0) {
            ltpoNodeStr = VivoLcmUtils.readKernelNode(LcmContext.VIVO_LCM_RRP);
        } else if (this.mDisplayId == 1) {
            ltpoNodeStr = VivoLcmUtils.readKernelNode(LcmContext.VIVO_LCM1_RRP);
        }
        StringBuffer strBuf = new StringBuffer(3);
        int ltpoModeIndex = ltpoNodeStr.indexOf(LTPO_MIN_FPS);
        if (ltpoNodeStr == null || ltpoModeIndex < 0) {
            VSlog.d(TAG, "display[" + this.mDisplayId + "] fail to get ltpo_node_string");
            return -1;
        }
        for (int i = LTPO_MIN_FPS.length() + ltpoModeIndex; i < ltpoNodeStr.length(); i++) {
            char cur = ltpoNodeStr.charAt(i);
            if (Character.isDigit(cur)) {
                strBuf.append(cur);
            } else if (strBuf.length() > 0) {
                break;
            }
        }
        int i2 = strBuf.length();
        if (i2 <= 0) {
            VSlog.d(TAG, "display[" + this.mDisplayId + "] fail to get ltpo_min_fps");
            return -1;
        }
        try {
            int ltpoMinFps = Integer.parseInt(strBuf.toString());
            return ltpoMinFps;
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
            return -1;
        }
    }

    protected int getGrayState() {
        return this.mGrayState;
    }

    public void dump(PrintWriter pw) {
        pw.println("");
        pw.println(" ---------- VivoRrpDisplay ----------- ");
        pw.println("Display id: " + this.mDisplayId);
        pw.println("Display state: " + this.mCurDisplayState);
        pw.println("Display brightness: " + this.mCurDisplayBrightness);
        pw.println("Active fps: " + this.mActiveFps);
        pw.println("Auto mode: " + getAutoMode());
        pw.println("Min fps mode: " + this.mCurRefreshRatebottom);
        pw.println(" -----------------------");
        pw.println("");
    }
}
