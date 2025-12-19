package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import com.android.server.am.HostingRecord;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.notification.VivoSuperXNotificationManager;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.util.JniTool;
import com.vivo.services.security.server.VivoPermissionService;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.HashSet;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class IoPreloadPolicy extends BasePolicy implements ISceneListener {
    private static final int COLD_STARTING = 1;
    private static final int FINISH_STARTING = 3;
    private static final int HOT_STARTING = 2;
    private static final int PERF_COLD_START = 1;
    private static final int PERF_EXIT_APP = 5;
    private static final int PERF_HOT_START = 2;
    private static final int PERF_IN_APP_JUMP = 0;
    private static final int START_TIMEOUT_TIME = 5000;
    private final AppManager mAppManager;
    private volatile int mAppStartState;
    private volatile int mIoPreloadPid;
    private final Runnable mTimeOutRunnable;
    private static final AbsVivoPerfManager sPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
    private static final HashSet<String> IO_PRELOAD_BLACK_LIST = new HashSet<String>(6) { // from class: com.vivo.services.qos.policy.list.IoPreloadPolicy.1
        {
            add("com.android.permissioncontroller");
            add(VivoFirewall.APP_FILTER_PKG);
            add("com.android.packageinstaller");
            add("com.android.intentresolver");
            add("com.android.vpndialogs");
            add("com.bbk.account");
            add("com.bbk.launcher2");
            add(VivoSuperXNotificationManager.ASSIST_PKG);
            add(QoSConstants.PKG_NAME_GLOBAL_SEARCH);
            add(VivoPermissionService.INTENT_PERMISSION_MANAGER);
            add("com.vos.user.vit");
            add("com.vivo.hybrid");
            add("com.vivo.systemuiplugin");
            add("com.android.bbklog");
            add("com.android.systemui");
            add("com.vivo.sdkplugin");
        }
    };

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        this.mAppStartState = 0;
    }

    public IoPreloadPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mAppStartState = 0;
        this.mTimeOutRunnable = new Runnable() { // from class: com.vivo.services.qos.policy.list.IoPreloadPolicy$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        };
        this.mIoPreloadPid = 0;
        this.mAppManager = AppManager.getInstance();
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 1) {
            handleAppStartChanged(begin, pid, type, pkgName, uid);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void handleAppStartChanged(boolean hasState, int pid, int type, String pkgName, int uid) {
        if (IO_PRELOAD_BLACK_LIST.contains(pkgName) || pid == AppManager.getInstance().getHomeProcessPid()) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "not allow due io preload pkgName=" + pkgName + " pid=" + pid);
                return;
            }
            return;
        }
        if (hasState) {
            if (this.mAppStartState == 1) {
                if (this.mIoPreloadPid == pid || pid == 0) {
                    return;
                }
                this.mAppStartState = 0;
                this.mScheduler.removeCallbacks(this.mTimeOutRunnable);
                setIoPreload(3, this.mIoPreloadPid, pkgName, uid);
                setPerfIoCalculate(this.mIoPreloadPid, pkgName, false, true);
            }
            if (type == 3 || type == 2) {
                this.mAppStartState = 2;
                this.mIoPreloadPid = pid;
                setIoPreload(2, pid, pkgName, uid);
                setPerfIoCalculate(pid, pkgName, true, false);
                this.mScheduler.removeCallbacks(this.mTimeOutRunnable);
                this.mScheduler.postDelayed(this.mTimeOutRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                return;
            }
            if (type == 5 || type == 6) {
                this.mAppStartState = 1;
                this.mIoPreloadPid = pid;
                setIoPreload(1, pid, pkgName, uid);
                setPerfIoCalculate(pid, pkgName, true, true);
                this.mScheduler.removeCallbacks(this.mTimeOutRunnable);
                this.mScheduler.postDelayed(this.mTimeOutRunnable, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                return;
            }
            return;
        }
        if ((this.mAppStartState == 2 || this.mAppStartState == 1) && pid == this.mIoPreloadPid) {
            this.mAppStartState = 0;
            this.mScheduler.removeCallbacks(this.mTimeOutRunnable);
            setIoPreload(3, pid, pkgName, uid);
            setPerfIoCalculate(pid, pkgName, false, true);
        }
    }

    public void perfAppLaunchIOBoost(int pid, String launchedFromPackage, String pkgName, int uid, String sourceDir, int startType) {
        int pid2;
        int bootStatus;
        ProcessInfo beforePi;
        ProcessInfo pi = this.mAppManager.getProcessInfo(uid, pkgName);
        if (pi == null) {
            pid2 = pid;
        } else {
            pid2 = pi.mPid;
        }
        if (IO_PRELOAD_BLACK_LIST.contains(pkgName) || pid2 == this.mAppManager.getHomeProcessPid()) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "not allow due io preload pkgName=" + pkgName + " pid=" + pid2);
                return;
            }
            return;
        }
        if (startType == 2 || (startType == 1 && !TextUtils.isEmpty(launchedFromPackage) && !TextUtils.equals(pkgName, launchedFromPackage))) {
            boolean isColdLaunch = pi == null || isPreStart(pi);
            int bootStatus2 = isColdLaunch ? 1 : 2;
            bootStatus = bootStatus2;
        } else {
            bootStatus = 0;
        }
        if (!TextUtils.isEmpty(launchedFromPackage) && !TextUtils.equals(pkgName, launchedFromPackage) && this.mIoPreloadPid != 0 && this.mIoPreloadPid != pid2 && (beforePi = this.mAppManager.getProcessInfo(this.mIoPreloadPid)) != null && beforePi.mParent.info != null) {
            setPerfIoBoost(5, this.mIoPreloadPid, beforePi.mPkgName, beforePi.mParent.info.sourceDir, uid);
        }
        setPerfIoBoost(bootStatus, pid2, pkgName, sourceDir, uid);
    }

    public void finishDrawingLocked(int pid) {
        if ((this.mAppStartState == 2 || this.mAppStartState == 1) && pid == this.mIoPreloadPid) {
            this.mAppStartState = 0;
            this.mScheduler.removeCallbacks(this.mTimeOutRunnable);
            ProcessInfo IoCaculatePi = this.mAppManager.getProcessInfo(pid);
            if (IoCaculatePi != null) {
                String pkg = IoCaculatePi.mPkgName;
                setIoPreload(3, pid, pkg, IoCaculatePi.mUid);
                setPerfIoCalculate(pid, pkg, false, true);
            }
        }
    }

    public void notifyStartHomeActivity() {
        if (sPerf != null && this.mIoPreloadPid != 0) {
            ProcessInfo pi = AppManager.getInstance().getProcessInfo(this.mIoPreloadPid);
            if (pi != null && pi.mParent.info != null) {
                setPerfIoBoost(5, this.mIoPreloadPid, pi.mPkgName, pi.mParent.info.sourceDir, pi.mUid);
            }
            this.mIoPreloadPid = 0;
        }
    }

    private boolean isPreStart(ProcessInfo pi) {
        HostingRecord hostingRecord;
        if (pi == null || pi.mParent == null || this.mAppStartState != 1 || (hostingRecord = pi.mParent.getHostingRecord()) == null) {
            return false;
        }
        String startReason = hostingRecord.getType();
        return !TextUtils.isEmpty(startReason) && startReason.contains("preStart");
    }

    private void setIoPreload(int state, int pid, String procName, int uid) {
        if (pid == 0) {
            return;
        }
        try {
            VSlog.i(this.TAG, "setIoPreload state=" + stateToString(state) + " pid=" + pid);
            if (state == 2) {
                JniTool.setIOFlag(procName, pid, uid, 3);
            } else if (state == 3) {
                JniTool.setIOFlag(procName, pid, uid, 0);
            } else if (state == 1) {
                JniTool.setIOFlag(procName, pid, uid, 1);
            }
        } catch (Exception e) {
        }
    }

    private void setPerfIoBoost(int state, int pid, String pkgName, String installPath, int uid) {
        if (sPerf != null && !TextUtils.isEmpty(pkgName) && !TextUtils.isEmpty(installPath)) {
            String appDirectory = installPath.substring(0, installPath.lastIndexOf(47));
            if (!TextUtils.isEmpty(appDirectory)) {
                if (QoSConfigManager.DEBUG) {
                    VSlog.d(this.TAG, "setPerfIoBoost pkgName=" + pkgName + " pid=" + pid + " state=" + perfStateToString(state));
                }
                sPerf.perfAppLaunchIOBoost(pid, pkgName, appDirectory, state, new int[]{uid});
            }
        }
    }

    private void setPerfIoCalculate(int pid, String pkgName, boolean is_start, boolean coldboot) {
        if (sPerf != null && !TextUtils.isEmpty(pkgName)) {
            sPerf.perfAppLaunchIOCaculate(pid, pkgName, is_start, coldboot);
        }
    }

    private String stateToString(int state) {
        switch (state) {
            case 1:
                return "coldStarting";
            case 2:
                return "hotStarting";
            case 3:
                return "finishStarting";
            default:
                return "unknown state";
        }
    }

    private String perfStateToString(int state) {
        switch (state) {
            case 0:
                return "inAppJump";
            case 1:
                return SceneConstants.NEW_ACTIVITY_START_REASON_COLD_START;
            case 2:
                return "hotStart";
            case 3:
            case 4:
            default:
                return "unknown state";
            case 5:
                return "exitApp";
        }
    }
}
