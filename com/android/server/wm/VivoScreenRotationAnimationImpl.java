package com.android.server.wm;

import android.content.Context;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;

/* loaded from: classes.dex */
public class VivoScreenRotationAnimationImpl implements IVivoScreenRotationAnimation {
    private static final String TAG = "VivoActivityMetricsLoggerImpl";
    private boolean mIsPerfLockAcquired = false;
    private AbsVivoPerfManager mPerf;

    public VivoScreenRotationAnimationImpl() {
        this.mPerf = null;
        this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
    }

    public void startAnimationBoost() {
        if (this.mPerf != null && !this.mIsPerfLockAcquired) {
            this.mPerf.perfHint(4240, (String) null);
            this.mIsPerfLockAcquired = true;
        }
    }

    public void startAnimationRelease() {
        if (this.mPerf != null && this.mIsPerfLockAcquired) {
            this.mPerf.perfLockRelease();
            this.mIsPerfLockAcquired = false;
        }
    }

    public boolean getRotationAnimaForMW(DisplayContent dc, ScreenRotationAnimation anim, int delta, int originalRotation, int originalHeight, int finalHeight) {
        if (dc != null && VivoMultiLandsWindowService.getInstance(dc.mDisplayId) != null) {
            return VivoMultiLandsWindowService.getInstance(dc.mDisplayId).getRotationAnimaForMW(anim, delta, originalRotation, originalHeight, finalHeight);
        }
        return false;
    }
}
