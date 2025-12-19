package com.android.server.display.fps.ltpo;

import com.android.server.display.common.config.LcmFeature;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class RrpPackageInfo {
    private String[] mActivity;
    private int mAppType;
    private String mBottomFps;
    private int mConfRefreshRateMode;
    private int mGrayLevelBottom;
    private int mGrayLevelTop;
    private String mInputMethodBottomFps;
    private boolean mIsOtherPackages;
    private int mLcmBrightnessInBetter;
    private int mLcmBrightnessInLess;
    private int mLimitGrayPercent;
    private String[] mPackages;

    public RrpPackageInfo(String[] bPackages, String[] bActivity, boolean bIsOtherPackages, int[] parameters, String[] bBottomFps) {
        this.mPackages = null;
        this.mActivity = null;
        if (bPackages != null) {
            this.mPackages = new String[bPackages.length];
            for (int i = 0; i < bPackages.length; i++) {
                this.mPackages[i] = bPackages[i];
            }
        }
        if (bActivity != null) {
            this.mActivity = new String[bActivity.length];
            for (int i2 = 0; i2 < bActivity.length; i2++) {
                this.mActivity[i2] = bActivity[i2];
            }
        }
        this.mIsOtherPackages = bIsOtherPackages;
        this.mAppType = parameters[0];
        this.mLcmBrightnessInBetter = parameters[1];
        this.mLcmBrightnessInLess = parameters[2];
        this.mConfRefreshRateMode = parameters[3];
        this.mGrayLevelTop = parameters[4];
        this.mGrayLevelBottom = parameters[5];
        this.mLimitGrayPercent = parameters[6];
        this.mBottomFps = bBottomFps[0];
        this.mInputMethodBottomFps = bBottomFps[1];
    }

    public boolean isMatchPackageInfo(String bPackageName, String bActivityName, int bAppType, int bBrightnessAsNit, int bRefreshRateMode, float[] sampleComponentPercent) {
        if (this.mConfRefreshRateMode != bRefreshRateMode || bBrightnessAsNit >= this.mLcmBrightnessInBetter || bBrightnessAsNit < this.mLcmBrightnessInLess || this.mAppType != bAppType) {
            return false;
        }
        if (LcmFeature.mLtpoGrayLimit && this.mGrayLevelBottom >= 0) {
            if (sampleComponentPercent == null) {
                return false;
            }
            float sumOfGrayPercent = 0.0f;
            if (sampleComponentPercent.length <= this.mGrayLevelTop) {
                VSlog.e("VivoRefreshRatePolicyService", "gray level overflow, please check the profile");
                return false;
            }
            for (int i = this.mGrayLevelBottom; i <= this.mGrayLevelTop; i++) {
                sumOfGrayPercent += sampleComponentPercent[i];
            }
            int i2 = this.mLimitGrayPercent;
            if (sumOfGrayPercent < i2) {
                return false;
            }
        }
        if (this.mIsOtherPackages) {
            if (this.mPackages != null) {
                for (int i3 = 0; i3 < this.mPackages.length; i3++) {
                    if (bPackageName.equals(this.mPackages[i3])) {
                        return false;
                    }
                }
            }
            if (this.mActivity != null) {
                for (int i4 = 0; i4 < this.mActivity.length; i4++) {
                    if (bActivityName.equals(this.mActivity[i4])) {
                        return false;
                    }
                }
            }
            return true;
        }
        if (this.mPackages != null) {
            for (int i5 = 0; i5 < this.mPackages.length; i5++) {
                if (bPackageName.equals(this.mPackages[i5])) {
                    return true;
                }
            }
        }
        if (this.mActivity != null) {
            for (int i6 = 0; i6 < this.mActivity.length; i6++) {
                if (bActivityName.equals(this.mActivity[i6])) {
                    return true;
                }
            }
        }
        return false;
    }

    public int getAppType() {
        return this.mAppType;
    }

    public String[] getConfPackages() {
        return this.mPackages;
    }

    public String[] getConfActivity() {
        return this.mActivity;
    }

    public boolean IsOtherPackages() {
        return this.mIsOtherPackages;
    }

    public int getLcmBrightnessInBetter() {
        return this.mLcmBrightnessInBetter;
    }

    public int getLcmBrightnessInLess() {
        return this.mLcmBrightnessInLess;
    }

    public int getConfRefreshRateMode() {
        return this.mConfRefreshRateMode;
    }

    public int getGrayLevelTop() {
        return this.mGrayLevelTop;
    }

    public int getGrayLevelBottom() {
        return this.mGrayLevelBottom;
    }

    public int getLimitGrayPercent() {
        return this.mLimitGrayPercent;
    }

    public String getBottomFps(int inputMethodState) {
        if (inputMethodState > 0 && this.mInputMethodBottomFps != null) {
            return this.mInputMethodBottomFps;
        }
        return this.mBottomFps;
    }
}
