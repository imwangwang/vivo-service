package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import com.android.server.am.frozen.policy.BenchMarkMode;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.util.JniTool;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class CGroupPolicy extends BasePolicy implements ISceneListener {
    private final AppManager mAppManager;
    private final Runnable mBoostCgrpOnActivityTimeOut;
    private ProcessInfo mBoostCgrpProc;
    private final Runnable mCgrpLimitGalleryTimeOut;
    private Runnable mCloseSceneCgroupTask;
    private ProcessInfo mExitAppProc;
    private boolean mGameForegroundOpt;
    private boolean mLimitGallery;
    private int mThermalProcessPid;

    public CGroupPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mGameForegroundOpt = false;
        this.mLimitGallery = false;
        this.mBoostCgrpOnActivityTimeOut = new Runnable() { // from class: com.vivo.services.qos.policy.list.CGroupPolicy.1
            @Override // java.lang.Runnable
            public void run() {
                AppManager.getInstance().requestCloseSceneCgrp(CGroupPolicy.this.mBoostCgrpProc);
                VSlog.i(CGroupPolicy.this.TAG, "boostCgroupOnActivity timeOut");
            }
        };
        this.mCgrpLimitGalleryTimeOut = new Runnable() { // from class: com.vivo.services.qos.policy.list.CGroupPolicy.2
            @Override // java.lang.Runnable
            public void run() {
                CGroupPolicy.this.notifySetGalleryGroup(false);
            }
        };
        this.mThermalProcessPid = -1;
        this.mAppManager = AppManager.getInstance();
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(8, this);
        QoSManager.getInstance().registerScene(3, this);
        QoSManager.getInstance().registerScene(1, this);
        QoSManager.getInstance().registerScene(4, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(8, this);
        QoSManager.getInstance().unRegisterScene(3, this);
        QoSManager.getInstance().unRegisterScene(1, this);
        QoSManager.getInstance().unRegisterScene(4, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int startType, String reason, long timeout) {
        ProcessInfo pi;
        final ProcessInfo launcherInfo;
        if (sceneId == 8) {
            switch (startType) {
                case 0:
                    notifySetGalleryGroup(begin);
                    if (begin) {
                        this.mScheduler.postDelayed(this.mCgrpLimitGalleryTimeOut, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                        break;
                    } else if (this.mScheduler.hasCallbacks(this.mCgrpLimitGalleryTimeOut)) {
                        this.mScheduler.removeCallbacks(this.mCgrpLimitGalleryTimeOut);
                        break;
                    }
                    break;
                case 99:
                    ProcessInfo cameraInfo = AppManager.getInstance().getProcessInfo(uid, "com.android.camera");
                    if (cameraInfo != null) {
                        if (begin) {
                            AppManager.getInstance().requestOpenSceneCgrp(cameraInfo, 6);
                            break;
                        } else {
                            AppManager.getInstance().requestCloseSceneCgrp(cameraInfo);
                            break;
                        }
                    }
                    break;
            }
        }
        if (sceneId == 3) {
            if (startType == 0 && pid == AppManager.getInstance().getHomeProcessPid() && (launcherInfo = AppManager.getInstance().getProcessInfo(pid)) != null) {
                if (!begin) {
                    this.mCloseSceneCgroupTask = new Runnable() { // from class: com.vivo.services.qos.policy.list.CGroupPolicy$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$onSceneStateChange$0(launcherInfo);
                        }
                    };
                    this.mScheduler.postDelayed(this.mCloseSceneCgroupTask, BenchMarkMode.getInstance().isInBenchmarkMode() ? 300L : 50L);
                    return;
                } else {
                    if (this.mCloseSceneCgroupTask != null) {
                        this.mScheduler.removeCallbacks(this.mCloseSceneCgroupTask);
                        this.mCloseSceneCgroupTask = null;
                    }
                    AppManager.getInstance().requestOpenSceneCgrp(launcherInfo, 7);
                    return;
                }
            }
            return;
        }
        if (sceneId == 1) {
            if (pid == AppManager.getInstance().getHomeProcessPid() || "com.android.permissioncontroller".equals(pkgName)) {
                return;
            }
            if (this.mLimitGallery && begin && "com.vivo.gallery".equals(pkgName)) {
                notifySetGalleryGroup(false);
                if (this.mScheduler.hasCallbacks(this.mCgrpLimitGalleryTimeOut)) {
                    this.mScheduler.removeCallbacks(this.mCgrpLimitGalleryTimeOut);
                }
            }
            switch (startType) {
                case 1:
                    switchThermalProcessCpuSet(begin);
                    break;
                case 3:
                    switchThermalProcessCpuSet(begin);
                    boostCgroupOnActivityStart(begin, pid);
                    break;
                case 5:
                    boostCgroupOnActivityStart(begin, pid);
                    break;
            }
        }
        if (sceneId == 4) {
            if (SceneConstants.GAME_REASON_HANG_UP_SWITCH.equals(reason)) {
                ProcessInfo pi2 = AppManager.getInstance().getProcessInfo(pid);
                if (pi2 != null) {
                    if (begin) {
                        VSlog.d(this.TAG, "set game cgrp visible=" + pi2.isVisible());
                        if (!pi2.isVisible()) {
                            AppManager.getInstance().requestOpenSceneCgrp(pi2, 3);
                            return;
                        }
                        return;
                    }
                    AppManager.getInstance().requestCloseSceneCgrp(pi2);
                    VSlog.d(this.TAG, "restore game cgrp");
                    return;
                }
                return;
            }
            if (SceneConstants.GAME_REASON_LIVE_GAME.equals(reason)) {
                if (begin && (pi = AppManager.getInstance().getProcessInfo(pid)) != null) {
                    AppManager.getInstance().requestUpdateCgrp(pi);
                    return;
                }
                return;
            }
            if (SceneConstants.GAME_REASON_SCENE_SWITCH.equals(reason)) {
                if (begin) {
                    this.mGameForegroundOpt = true;
                    setForegroundCpusAvoidPrimeCores(true);
                } else {
                    this.mGameForegroundOpt = false;
                    setForegroundCpusAvoidPrimeCores(false);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSceneStateChange$0(ProcessInfo launcherInfo) {
        AppManager.getInstance().requestCloseSceneCgrp(launcherInfo);
        this.mCloseSceneCgroupTask = null;
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void notifyFocusApp(int pid) {
        try {
            if (GameOptManager.isGamePlaying()) {
                boolean isFocusGame = pid == GameOptManager.getGamePid();
                if (isFocusGame) {
                    if (!this.mGameForegroundOpt) {
                        this.mGameForegroundOpt = true;
                        setForegroundCpusAvoidPrimeCores(true);
                    }
                } else if (this.mGameForegroundOpt) {
                    this.mGameForegroundOpt = false;
                    setForegroundCpusAvoidPrimeCores(false);
                }
            }
        } catch (Exception e) {
        }
    }

    public void notifyDragDropAnimation(int pid, boolean start) {
        ProcessInfo pi = AppManager.getInstance().getProcessInfo(pid);
        if (pi == null) {
            return;
        }
        if (start) {
            AppManager.getInstance().requestOpenSceneCgrp(pi, 7);
        } else {
            AppManager.getInstance().requestCloseSceneCgrp(pi);
        }
    }

    public void notifyOCRRuntime(String processName, boolean start, int callingPid, String callingPkg) {
        ProcessInfo pi;
        if (processName.equals(callingPkg)) {
            pi = AppManager.getInstance().getProcessInfo(callingPid);
        } else {
            pi = getFirstProcessInfo(processName);
        }
        if (pi == null) {
            VSlog.e(this.TAG, "ProcessInfo is null for process name: " + processName);
            return;
        }
        AppManager appManager = AppManager.getInstance();
        if (start) {
            appManager.requestOpenSceneCgrp(pi, 6);
        } else {
            appManager.requestCloseSceneCgrp(pi);
        }
    }

    private ProcessInfo getFirstProcessInfo(String processName) {
        List<ProcessInfo> processInfoList = AppManager.getInstance().getProcessInfoListForProcName(processName);
        if (processInfoList.isEmpty()) {
            VSlog.e(this.TAG, "ProcessInfo list is empty for process name: " + processName);
            return null;
        }
        return processInfoList.get(0);
    }

    public void boostCgroupOnActivityStart(boolean begin, int pid) {
        ProcessInfo pi = AppManager.getInstance().getProcessInfo(pid);
        if (pi == null) {
            VSlog.i(this.TAG, "boostCgroupOnActivityStart pi is null pid=" + pid);
            JniTool.writeFile("/dev/cpuset/top-app/cgroup.procs", String.valueOf(pid));
            return;
        }
        if (begin && !SceneStateManager.getInstance().hasState(4)) {
            this.mBoostCgrpProc = pi;
            AppManager.getInstance().requestOpenSceneCgrp(pi, 7);
            this.mScheduler.postDelayed(this.mBoostCgrpOnActivityTimeOut, 400L);
            VSlog.i(this.TAG, "boostCgroupOnActivityStart pid=" + pid);
            return;
        }
        if (pi.mSceneGroup != -1) {
            AppManager.getInstance().requestCloseSceneCgrp(pi);
            VSlog.d(this.TAG, "boostCgroupOnActivityEnd pid=" + pid);
        }
    }

    public void boostCgroupOnUpActivityStart(int uid, String processName) {
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(uid, processName);
        VSlog.i(this.TAG, "boostCgroupOnUpActivityStart processInfo=" + processInfo);
        if (processInfo != null && processInfo.mParent != null && !SceneStateManager.getInstance().hasState(4)) {
            this.mBoostCgrpProc = processInfo;
            AppManager.getInstance().requestOpenSceneCgrp(processInfo, 7);
            this.mScheduler.postDelayed(this.mBoostCgrpOnActivityTimeOut, 400L);
            VSlog.i(this.TAG, "boostCgroupOnUpActivityStart pid=" + processInfo.mPid);
        }
    }

    public void startAnimationToHomeActivity(boolean begin) {
        if (begin) {
            if (this.mExitAppProc == null) {
                int focusPid = SceneStateManager.getFocusAppPid();
                ProcessInfo pi = this.mAppManager.getProcessInfo(focusPid);
                this.mExitAppProc = pi;
                VSlog.d(this.TAG, "open start animation to home set group pid=" + focusPid);
                AppManager.getInstance().requestOpenSceneCgrp(pi, 6);
                return;
            }
            return;
        }
        if (this.mExitAppProc != null) {
            AppManager.getInstance().requestCloseSceneCgrp(this.mExitAppProc);
            VSlog.d(this.TAG, "close start animation to home reset group  pid=" + this.mExitAppProc.mPid);
            this.mExitAppProc = null;
        }
    }

    private void setForegroundCpusAvoidPrimeCores(boolean start) {
        int[] bigCoreData = Platform.getBigCore();
        if (bigCoreData == null) {
            return;
        }
        if (start) {
            JniTool.writeFile("/dev/cpuset/foreground/cpus", "0-" + bigCoreData[1]);
        } else {
            JniTool.writeFile("/dev/cpuset/foreground/cpus", "0-7");
        }
    }

    private void switchThermalProcessCpuSet(boolean begin) {
        String cmdline;
        if (this.mThermalProcessPid < 0 || (cmdline = ProcessUtils.getCmdline(this.mThermalProcessPid)) == null) {
            getThermalProcessPid();
        } else if (DeviceUtils.isMTK()) {
            if (!cmdline.startsWith(QoSConfigConstants.CMDLINE_PREFIX_THERMAL_ENGINE_MTK)) {
                getThermalProcessPid();
            }
        } else if (DeviceUtils.isQCOM() && !cmdline.startsWith(QoSConfigConstants.CMDLINE_PREFIX_THERMAL_ENGINE_QCOM)) {
            getThermalProcessPid();
        }
        if (this.mThermalProcessPid < 0) {
            return;
        }
        VSlog.d(this.TAG, "switchThermalProcessCpuSet pid=" + this.mThermalProcessPid + " begin=" + begin);
        if (begin) {
            JniTool.writeFile(QoSConstants.CGROUP_CPUSET_L_FOREGROUND, String.valueOf(this.mThermalProcessPid));
        } else {
            JniTool.writeFile(QoSConstants.CGROUP_CPUSET_ROOT, String.valueOf(this.mThermalProcessPid));
        }
    }

    private void getThermalProcessPid() {
        if (QoSUtils.SUPPORT_QOS) {
            QoSConfigManager.QoSProcess thermalProcess = QoSConfigManager.getInstance().getQoSProcess(QoSConfigConstants.TAG_THERMAL_ENGINE);
            if (thermalProcess != null) {
                this.mThermalProcessPid = thermalProcess.mPid;
                return;
            }
            return;
        }
        if (!DeviceUtils.isMTK() && DeviceUtils.isQCOM()) {
            this.mThermalProcessPid = ProcessUtils.getPidForQoSProcess(QoSConfigConstants.CMDLINE_PREFIX_THERMAL_ENGINE_QCOM, null, false);
        }
    }

    public void notifySetGalleryGroup(boolean start) {
        List<ProcessInfo> galleryList;
        if (!QoSConfigManager.sCGroupLimitSupport) {
            return;
        }
        if ((!start && !this.mLimitGallery) || (galleryList = AppManager.getInstance().getProcessInfoListForPkgName("com.vivo.gallery")) == null) {
            return;
        }
        if (this.mScheduler.hasCallbacks(this.mCgrpLimitGalleryTimeOut)) {
            this.mScheduler.removeCallbacks(this.mCgrpLimitGalleryTimeOut);
        }
        if (start) {
            for (int i = 0; i < galleryList.size(); i++) {
                ProcessInfo pi = galleryList.get(i);
                VSlog.i(this.TAG, "set gallery cgroup =  pid = " + pi.mPid);
                AppManager.getInstance().requestOpenSceneCgrp(pi, 2);
                this.mLimitGallery = true;
            }
            return;
        }
        for (int i2 = 0; i2 < galleryList.size(); i2++) {
            ProcessInfo pi2 = galleryList.get(i2);
            VSlog.i(this.TAG, "reset gallery cgroup,  pid = " + pi2.mPid);
            AppManager.getInstance().requestCloseSceneCgrp(pi2);
            this.mLimitGallery = false;
        }
    }
}
