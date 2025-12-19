package com.android.server.display.fps.ltpo;

import java.util.ArrayList;

/* loaded from: classes.dex */
public class RrpPanelInfo {
    private int mDisplayId;
    private ArrayList<RrpPackageInfo> mRrpPackageWithNightModeOffList;
    private ArrayList<RrpPackageInfo> mRrpPackageWithNightModeOnList;
    private int[] mGrayBrightnessNitBoundWithNightModeOn = {-1, -1};
    private int[] mGrayBrightnessNitBoundWithNightModeOff = {-1, -1};

    public RrpPanelInfo(int displayId) {
        this.mRrpPackageWithNightModeOnList = null;
        this.mRrpPackageWithNightModeOffList = null;
        this.mDisplayId = displayId;
        this.mRrpPackageWithNightModeOnList = new ArrayList<>();
        this.mRrpPackageWithNightModeOffList = new ArrayList<>();
    }

    public int getDisplayId() {
        return this.mDisplayId;
    }

    public void setGrayBrightnessNitBound(boolean isNightModeOn, int grayBrightnessTop, int grayBrightnessBottom) {
        if (isNightModeOn) {
            this.mGrayBrightnessNitBoundWithNightModeOn[0] = grayBrightnessTop;
            this.mGrayBrightnessNitBoundWithNightModeOn[1] = grayBrightnessBottom;
        } else {
            this.mGrayBrightnessNitBoundWithNightModeOff[0] = grayBrightnessTop;
            this.mGrayBrightnessNitBoundWithNightModeOff[1] = grayBrightnessBottom;
        }
    }

    public int[] getGrayBrightnessNitBound(boolean isNightModeOn) {
        if (isNightModeOn) {
            return this.mGrayBrightnessNitBoundWithNightModeOn;
        }
        return this.mGrayBrightnessNitBoundWithNightModeOff;
    }

    public void putRrpPackageWithNightModeOnList(RrpPackageInfo bPackage) {
        this.mRrpPackageWithNightModeOnList.add(bPackage);
    }

    public RrpPackageInfo getRrpPackageInfoWithNightModeOn(String bPackageName, String bActivityName, int bAppType, int bBrightnessAsNit, int bRefreshRateMode, float[] sampleComponentPercent) {
        for (int i = 0; i < this.mRrpPackageWithNightModeOnList.size(); i++) {
            RrpPackageInfo iPackageInfo = this.mRrpPackageWithNightModeOnList.get(i);
            if (iPackageInfo.isMatchPackageInfo(bPackageName, bActivityName, bAppType, bBrightnessAsNit, bRefreshRateMode, sampleComponentPercent)) {
                return iPackageInfo;
            }
        }
        return null;
    }

    public void putRrpPackageWithNightModeOffList(RrpPackageInfo bPackage) {
        this.mRrpPackageWithNightModeOffList.add(bPackage);
    }

    public RrpPackageInfo getRrpPackageInfoWithNightModeOff(String bPackageName, String bActivityName, int bAppType, int bBrightnessAsNit, int bRefreshRateMode, float[] sampleComponentPercent) {
        for (int i = 0; i < this.mRrpPackageWithNightModeOffList.size(); i++) {
            RrpPackageInfo iPackageInfo = this.mRrpPackageWithNightModeOffList.get(i);
            if (iPackageInfo.isMatchPackageInfo(bPackageName, bActivityName, bAppType, bBrightnessAsNit, bRefreshRateMode, sampleComponentPercent)) {
                return iPackageInfo;
            }
        }
        return null;
    }

    public ArrayList<RrpPackageInfo> getRrpPackageList(boolean isNightMode) {
        if (isNightMode) {
            return this.mRrpPackageWithNightModeOnList;
        }
        return this.mRrpPackageWithNightModeOffList;
    }
}
