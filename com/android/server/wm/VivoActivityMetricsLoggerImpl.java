package com.android.server.wm;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.dex.ArtManagerInternal;
import android.content.pm.dex.PackageOptimizationInfo;
import com.android.server.LocalServices;
import com.android.server.wm.ActivityMetricsLogger;
import com.vivo.framework.vperf.VPerfControl;
import com.vivo.perf.bigdata.Jank;
import com.vivo.services.qos.QoSInjectorImpl;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoActivityMetricsLoggerImpl implements IVivoActivityMetricsLogger {
    private static final String TAG = "VivoActivityMetricsLoggerImpl";
    private ArtManagerInternal mArtManagerInternal;
    public static AbsVivoPerfManager mUxPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
    public static AbsVivoPerfManager mPerfBoost = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);

    private ArtManagerInternal getArtManagerInternal() {
        if (this.mArtManagerInternal == null) {
            this.mArtManagerInternal = (ArtManagerInternal) LocalServices.getService(ArtManagerInternal.class);
        }
        return this.mArtManagerInternal;
    }

    public void logAppDisplayedBoost(ActivityMetricsLogger.TransitionInfoSnapshot info, ActivityRecord mLaunchedActivity, int pid) throws NumberFormatException {
        PackageOptimizationInfo packageOptimizationInfo = info.getPackageOptimizationInfo(getArtManagerInternal());
        int missCount = -1;
        long delayTime = -1;
        long optimizeTime = -1;
        int fromCaller = -1;
        String[] record = QoSInjectorImpl.getInstance().getLastHistoryAppRecord(info.userId, info.packageName);
        if (record != null && record.length == 4) {
            try {
                missCount = Integer.parseInt(record[0]);
                delayTime = Long.parseLong(record[1]);
                optimizeTime = Long.parseLong(record[2]);
                fromCaller = Integer.parseInt(record[3]);
            } catch (Exception e) {
            }
        }
        int compilationFilter = packageOptimizationInfo.getCompilationFilter();
        if (packageOptimizationInfo.getCompilationFilter() == 12) {
            boolean isAppEasyShareNotCompiled = QoSInjectorImpl.getInstance().isAppEasyShareNotCompiled(info.packageName);
            if (isAppEasyShareNotCompiled) {
                compilationFilter += 100;
            }
        }
        VSlog.d(TAG, "reportAppDisplayedTime: packageName: " + info.packageName + ", type: " + info.type + ", compilerReason: " + packageOptimizationInfo.getCompilationReason() + ", compilerFilter: " + compilationFilter);
        Jank.getInstance().reportAppDisplayedTime(info.packageName, info.launchedActivityShortComponentName, info.launchedActivityName, info.applicationInfo.isSystemApp(), info.type, packageOptimizationInfo.getCompilationReason(), compilationFilter, info.startingWindowDelayMs, info.bindApplicationDelayMs, info.windowsDrawnDelayMs, missCount, delayTime, optimizeTime, fromCaller);
        if (mUxPerf != null && VPerfControl.isLessAndoidT()) {
            mUxPerf.perfUXEngine_events(3, 0, info.packageName, info.windowsDrawnDelayMs);
        }
        if (mUxPerf != null) {
            int isGame = mLaunchedActivity.isAppInfoGame();
            boolean isInBenchMarkMode = ActivityRecord.sQosInjector != null && ActivityRecord.sQosInjector.isInBenchMarkMode();
            if (!ActivityManager.isLowRamDeviceStatic()) {
                isGame = (mLaunchedActivity.isAppInfoGame() == 1 && !isInBenchMarkMode && mUxPerf.perfGetFeedback(5633, mLaunchedActivity.packageName) == 2) ? 1 : 0;
            }
            if (!isInBenchMarkMode) {
                mUxPerf.perfUXEngine_events(5, 0, info.packageName, isGame);
            }
        }
        if (mLaunchedActivity.mPerf != null && mLaunchedActivity.perfActivityBoostHandler > 0) {
            mLaunchedActivity.mPerf.perfLockReleaseHandler(mLaunchedActivity.perfActivityBoostHandler);
            mLaunchedActivity.perfActivityBoostHandler = -1;
        }
    }

    public void reportAppTransitionInfo(ActivityMetricsLogger.TransitionInfoSnapshot info, int compileReason, int compileFilter, int transitionDelayMs) {
        QoSInjectorImpl.getInstance().reportAppTransitionInfo(info.packageName, info.applicationInfo.isSystemApp(), info.applicationInfo.uid, info.type, info.launchedActivityName, compileReason, compileFilter, transitionDelayMs, info.startingWindowDelayMs, info.bindApplicationDelayMs, info.windowsDrawnDelayMs);
    }
}
