package com.android.server.wm;

import android.content.Context;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;

/* loaded from: classes.dex */
public class VivoTransitionImpl implements IVivoTransition {
    private static final String TAG = "VivoTransitionImpl";
    private boolean mIsAnimationPerfLockAcquired = false;
    private AbsVivoPerfManager mPerf;

    public VivoTransitionImpl() {
        this.mPerf = null;
        this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
    }

    public void startBoost() {
        if (this.mPerf != null) {
            this.mPerf.perfHint(4240, (String) null);
            this.mIsAnimationPerfLockAcquired = true;
        }
    }

    public void finishTransitionStopBoost() {
        if (this.mPerf != null && this.mIsAnimationPerfLockAcquired) {
            this.mPerf.perfLockRelease();
            this.mIsAnimationPerfLockAcquired = false;
        }
    }
}
