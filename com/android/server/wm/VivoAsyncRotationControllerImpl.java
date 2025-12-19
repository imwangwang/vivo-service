package com.android.server.wm;

import android.content.Context;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;

/* loaded from: classes.dex */
public class VivoAsyncRotationControllerImpl implements IVivoAsyncRotationController {
    private static final String TAG = "IVivoAsyncRotationController";
    private boolean mIsLatencyPerfLockAcquired = false;
    private AbsVivoPerfManager mPerf;

    public VivoAsyncRotationControllerImpl() {
        this.mPerf = null;
        this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
    }

    public void startBoost() {
        if (this.mPerf != null) {
            this.mPerf.perfHint(4233, (String) null);
            this.mIsLatencyPerfLockAcquired = true;
        }
    }

    public void completeRotationStopBoost() {
        if (this.mPerf != null && this.mIsLatencyPerfLockAcquired) {
            this.mPerf.perfLockRelease();
            this.mIsLatencyPerfLockAcquired = false;
        }
    }
}
