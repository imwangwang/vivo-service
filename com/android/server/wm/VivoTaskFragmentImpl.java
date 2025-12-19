package com.android.server.wm;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.os.SystemProperties;
import android.util.VivoMwUtils;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.vivo.framework.systemdefence.SystemDefenceManager;
import com.vivo.framework.vperf.ActivityTrigger;
import com.vivo.framework.vperf.VPerfControl;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;

/* loaded from: classes.dex */
public class VivoTaskFragmentImpl implements IVivoTaskFragment {
    public AbsVivoPerfManager mPerf;
    private static int[] aBoostCamera_launch_9815 = {MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 2400, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 2400};
    private static int[] aBoostOther_launch_9815 = {MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 2101, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 2101};
    private static final ActivityTrigger mActivityTrigger = new ActivityTrigger();
    private static final boolean PLATFORM_IS_QCOM = "QCOM".equals(SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION));

    public VivoTaskFragmentImpl() {
        this.mPerf = null;
        if (this.mPerf == null) {
            this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
    }

    public void resumeTopActivityInnerLockedBoost(String packageName) {
        if (VPerfControl.isSamSungPlatform()) {
            if ("com.android.camera".equals(packageName)) {
                this.mPerf.perfLockAcquire(600, aBoostCamera_launch_9815);
                return;
            } else {
                this.mPerf.perfLockAcquire(600, aBoostOther_launch_9815);
                return;
            }
        }
        this.mPerf.perfHintAsync(4227, packageName, -1, 4);
    }

    public void resumeTopActivityInnerLockedBoost(String packageName, int type) {
        this.mPerf.perfHintAsync(4227, packageName, -1, type);
    }

    public boolean shouldSkipPausingForMultiLandscape(ActivityRecord resumedActivity, ActivityRecord next) {
        if (resumedActivity == null || next == null) {
            return false;
        }
        int displayId = resumedActivity.getDisplayId();
        if (!VivoMwUtils.isEnabled(displayId) || !resumedActivity.inVivoMagicWindowingMode() || VivoMultiLandsWindowService.getInstance(displayId) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(displayId).shouldSkipPausingForMultiLandscape(resumedActivity, next);
    }

    public void setPrevActivityToPauseForMultiLands(ActivityRecord resumedActivity, ActivityRecord top) {
        VivoMultiLandsWindowService service;
        if (resumedActivity != null && top != null && resumedActivity.inVivoMagicWindowingMode() && (service = VivoMultiLandsWindowService.getInstance(resumedActivity.getDisplayId())) != null) {
            service.setPrevActivityToPauseForMultiLands(top);
        }
    }

    public void onSetActivityResumed(String packageName, String recordInfo, int pid, ApplicationInfo appInfo) {
        SystemDefenceManager.getInstance().onSetActivityResumed(packageName, recordInfo, pid, appInfo);
    }

    public void activityResumeTrigger(Intent intent, ActivityInfo acInfo, ApplicationInfo appInfo, boolean IsInFullScreen) {
        if (PLATFORM_IS_QCOM && mActivityTrigger != null) {
            mActivityTrigger.activityResumeTrigger(intent, acInfo, appInfo, IsInFullScreen);
        }
    }

    public void activityPauseTrigger(Intent intent, ActivityInfo acInfo, ApplicationInfo appInfo) {
        if (PLATFORM_IS_QCOM && mActivityTrigger != null) {
            mActivityTrigger.activityPauseTrigger(intent, acInfo, appInfo);
        }
    }
}
