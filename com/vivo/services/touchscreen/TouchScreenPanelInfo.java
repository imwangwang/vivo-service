package com.vivo.services.touchscreen;

import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class TouchScreenPanelInfo {
    private static final String TAG = "BBKTouchScreenServiceServicePanelInfo";
    private static ArrayList<TouchScreenPanelInfo> instance = new ArrayList<>();
    private String mFwVer;
    private int mHighRateSupport;
    private int mHighResolution;
    private int mIndex;
    private String mLcmid;
    private int mResolutionX;
    private int mResolutionY;
    private int mRxNum;
    private int mTxNum;

    public TouchScreenPanelInfo(int index) {
        screenInfoInit(index);
    }

    public static TouchScreenPanelInfo getInstance(int index) {
        synchronized (TouchScreenPanelInfo.class) {
            int i = 0;
            while (i < instance.size()) {
                if (instance.get(i).getIndex() != index) {
                    i++;
                } else {
                    return instance.get(i);
                }
            }
            instance.add(new TouchScreenPanelInfo(index));
            return instance.get(i);
        }
    }

    private void screenInfoInit(int screen) {
        try {
            this.mIndex = screen;
            this.mLcmid = TouchScreenHalInterface.vtsSysFileRead(this.mIndex, "properties/lcmid").replaceAll("[\\r\\n]", "");
            this.mFwVer = TouchScreenHalInterface.vtsSysFileRead(this.mIndex, "version").replaceAll("[\\r\\n]", "");
            this.mTxNum = Integer.parseInt(TouchScreenHalInterface.touchScreenGetDevicesInfo(this.mIndex, "vts-tx-sensors"));
            this.mRxNum = Integer.parseInt(TouchScreenHalInterface.touchScreenGetDevicesInfo(this.mIndex, "vts-rx-sensors"));
            this.mHighResolution = Integer.parseInt(TouchScreenHalInterface.touchScreenGetDevicesInfo(this.mIndex, "vts-resolution-adjust"));
            if (this.mHighResolution != 0) {
                this.mResolutionX = Integer.parseInt(TouchScreenHalInterface.touchScreenGetDevicesInfo(this.mIndex, "vts-display-x"));
                this.mResolutionY = Integer.parseInt(TouchScreenHalInterface.touchScreenGetDevicesInfo(this.mIndex, "vts-display-y"));
            } else {
                this.mResolutionX = Integer.parseInt(TouchScreenHalInterface.touchScreenGetDevicesInfo(this.mIndex, "vts-dimention-x"));
                this.mResolutionY = Integer.parseInt(TouchScreenHalInterface.touchScreenGetDevicesInfo(this.mIndex, "vts-dimention-y"));
            }
            this.mHighRateSupport = Integer.parseInt(TouchScreenHalInterface.touchScreenGetDevicesInfo(0, "vts-high-rate-support"));
        } catch (NumberFormatException e) {
            VSlog.e(TAG, "device info parse int fail!");
        }
    }

    public int getIndex() {
        return this.mIndex;
    }

    public String getLcmid() {
        return this.mLcmid;
    }

    public String getFwVer() {
        return this.mFwVer;
    }

    public int getTxNum() {
        return this.mTxNum;
    }

    public int getRxNum() {
        return this.mRxNum;
    }

    public int getResolutionX() {
        return this.mResolutionX;
    }

    public int getResolutionY() {
        return this.mResolutionY;
    }

    public int getHighRateSupport() {
        return this.mHighRateSupport;
    }
}
