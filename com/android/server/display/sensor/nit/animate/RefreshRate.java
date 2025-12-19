package com.android.server.display.sensor.nit.animate;

import android.os.Process;
import com.vivo.sensor.common.SElog;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.SceneManager;

/* loaded from: classes.dex */
public class RefreshRate {
    private static final String TAG = "VRampAnimator";
    private static final RefreshRate instance = new RefreshRate();
    private long mRefreshRateHandle = -1;

    public static RefreshRate getInstance() {
        return instance;
    }

    private RefreshRate() {
    }

    public void acquireRefreshRate(int rate) {
        if (this.mRefreshRateHandle < 0) {
            this.mRefreshRateHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.ANIMATION_SCENE, "SensorBrightness", -1, 0, rate, 0, 0, 0, 100, 0, 0, Process.myPid(), 0);
            if (this.mRefreshRateHandle < 0) {
                SElog.e(TAG, "acquireRefreshRate fail");
            }
        }
    }

    public void releaseRefreshRate() {
        if (this.mRefreshRateHandle > 0) {
            RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mRefreshRateHandle);
            this.mRefreshRateHandle = -1L;
        }
    }
}
