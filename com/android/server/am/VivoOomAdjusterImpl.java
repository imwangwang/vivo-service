package com.android.server.am;

import android.content.Context;
import android.util.Slog;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;

/* loaded from: classes.dex */
public class VivoOomAdjusterImpl implements IVivoOomAdjuster {
    static final String TAG = "VivoOomAdjusterImpl";
    boolean mEnableBgt;
    private static AbsVivoPerfManager mPerf = null;
    public static AbsVivoPerfManager mPerfBoost = null;
    public static int mPerfHandle = -1;
    public static int mCurRenderThreadTid = -1;
    public static boolean mIsTopAppRenderThreadBoostEnabled = false;

    public VivoOomAdjusterImpl() {
        this.mEnableBgt = false;
        if (mPerf == null || mPerfBoost == null) {
            mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
            mPerfBoost = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        if (mPerf != null) {
            mIsTopAppRenderThreadBoostEnabled = false;
            this.mEnableBgt = false;
        }
    }

    public void computeOomAdjLockedTopAppRenderBoost(ProcessRecord app) {
        if (mIsTopAppRenderThreadBoostEnabled && mCurRenderThreadTid != app.getRenderThreadTid() && app.getRenderThreadTid() > 0) {
            mCurRenderThreadTid = app.getRenderThreadTid();
            if (mPerfBoost != null) {
                Slog.d(TAG, "TOP-APP: pid:" + app.getPid() + ", processName: " + app.processName + ", renderThreadTid: " + app.getRenderThreadTid());
                if (mPerfHandle >= 0) {
                    mPerfBoost.perfLockRelease();
                    mPerfHandle = -1;
                }
                mPerfHandle = mPerfBoost.perfHint(4246, app.processName, app.getRenderThreadTid(), 1);
                Slog.d(TAG, "VENDOR_HINT_BOOST_RENDERTHREAD perfHint was called. mPerfHandle: " + mPerfHandle);
            }
        }
    }

    public void applyOomAdjLockedBgtBoost(ProcessStateRecord state, ProcessRecord app) {
        if (this.mEnableBgt) {
            if (state.getSetAdj() >= 900 && state.getSetAdj() <= 999 && state.getCurAdj() == 0 && state.hasForegroundActivities()) {
                Slog.d(TAG, "App adj change from cached state to fg state : " + app.getPid() + " " + app.processName);
                if (mPerf != null) {
                    int[] fgAppPerfLockArgs = {1115815936, app.getPid()};
                    mPerf.perfLockAcquire(10, fgAppPerfLockArgs);
                }
            }
            if (state.getSetAdj() == 700 && state.getCurAdj() >= 900 && state.getCurAdj() <= 999 && app.hasActivities()) {
                Slog.d(TAG, "App adj change from previous state to cached state : " + app.getPid() + " " + app.processName);
                if (mPerf != null) {
                    int[] bgAppPerfLockArgs = {1115832320, app.getPid()};
                    mPerf.perfLockAcquire(10, bgAppPerfLockArgs);
                }
            }
        }
    }
}
