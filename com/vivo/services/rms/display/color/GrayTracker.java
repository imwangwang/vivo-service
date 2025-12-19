package com.vivo.services.rms.display.color;

import android.os.IBinder;
import com.android.server.display.common.callback.IGrayTrackerCallBack;
import com.android.server.display.common.utils.VivoWindowGrayState;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.display.GlobalConfigs;

/* loaded from: classes.dex */
public class GrayTracker implements IGrayTrackerCallBack {
    private static final GrayTrackerManager GRAY_MANAGER = GrayTrackerManager.getInstance();
    private static final String TAG = "GrayTrackerManager";
    private IBinder mDisplayToken;
    private int mDefaultSampleGray = GRAY_MANAGER.getDefaultGrayThreshold();
    private int mSampleGray = this.mDefaultSampleGray;
    private boolean mColorSamplingEnabled = false;
    private int mCurrColorGray = 0;
    private boolean mIsLowGray = false;
    private int mCurrScreenBrightness = 0;

    public GrayTracker(IBinder token) {
        this.mDisplayToken = token;
    }

    public void setWindowBrightness(int screenBrightness) {
        this.mCurrScreenBrightness = screenBrightness;
    }

    public void setDefaultSampleGray(int defaultSampleGray) {
        this.mDefaultSampleGray = defaultSampleGray;
    }

    public boolean isCheckGray() {
        return this.mCurrScreenBrightness >= GlobalConfigs.getLowGrayBrightnessValue() && this.mCurrScreenBrightness <= GlobalConfigs.getHighGrayBrightnessValue();
    }

    public void setDisplayToken(IBinder displayToken) {
        this.mDisplayToken = displayToken;
    }

    public IBinder getDisplayToken() {
        return this.mDisplayToken;
    }

    public boolean isLowBrightnessForGray(int brightness) {
        if (brightness > GlobalConfigs.getHighGrayBrightnessValue() || getGrayThreshold() == -1) {
            return false;
        }
        return this.mIsLowGray;
    }

    public void startColorGrayTracker() {
        VLog.d("GrayTrackerManager", "startColorGrayTracker ");
        if (isCheckGray() && getGrayThreshold() != -1) {
            if (!this.mColorSamplingEnabled && VivoWindowGrayState.getInstance() != null) {
                VivoWindowGrayState.getInstance().registerWindowGrayStateListener(this);
                this.mColorSamplingEnabled = true;
                VLog.d("GrayTrackerManager", "registerWindowGrayStateListener ");
                return;
            }
            return;
        }
        if (this.mColorSamplingEnabled && VivoWindowGrayState.getInstance() != null) {
            VivoWindowGrayState.getInstance().unregisterWindowGrayStateListener(this);
            this.mColorSamplingEnabled = false;
            VLog.d("GrayTrackerManager", "unregisterWindowGrayStateListener ");
        }
    }

    public int getWindowGray() {
        return this.mCurrColorGray;
    }

    public boolean setWindowSampleGray(int sampleGray) {
        VLog.d("GrayTrackerManager", "设置阶阈值 ：" + sampleGray);
        if (sampleGray == 0) {
            this.mSampleGray = this.mDefaultSampleGray;
            return true;
        }
        if (sampleGray == -1) {
            this.mSampleGray = sampleGray;
            return true;
        }
        if (this.mSampleGray == sampleGray) {
            return false;
        }
        this.mSampleGray = sampleGray;
        return true;
    }

    public int getGrayThreshold() {
        return this.mSampleGray;
    }

    public boolean isGrayTrackerEnabled() {
        return this.mColorSamplingEnabled;
    }

    @Override // com.android.server.display.common.callback.IGrayTrackerCallBack
    public void onSampleComponentChange(int displayId, long[] sampleComponent) {
        int ret = 0;
        long sum = 0;
        if (sampleComponent == null || sampleComponent.length <= 0) {
            return;
        }
        for (long j : sampleComponent) {
            sum += j;
        }
        if (sum > 0) {
            for (int i = 0; i < sampleComponent.length; i++) {
                if (((i + 1) / sampleComponent.length) * 255.0f < 70.0d) {
                    ret += (int) ((sampleComponent[i] * 100) / sum);
                }
            }
            this.mCurrColorGray = ret;
            this.mIsLowGray = this.mCurrColorGray > getGrayThreshold();
        }
        VLog.d("GrayTrackerManager", "onSampleComponentChange  mCurrColorGray=" + this.mCurrColorGray + " mIsLowGray=" + this.mIsLowGray);
    }
}
