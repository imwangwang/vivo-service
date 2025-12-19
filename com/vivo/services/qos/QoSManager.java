package com.vivo.services.qos;

import android.app.WallpaperInfo;
import android.content.ComponentName;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Process;
import android.os.UserHandle;
import android.text.TextUtils;
import android.view.Display;
import android.view.KeyEvent;
import android.view.MotionEvent;
import com.android.server.am.HostingRecord;
import com.android.server.am.ProcessRecord;
import com.android.server.am.VivoAmsImpl;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.job.JobSchedulerService;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.Task;
import com.vivo.services.qos.config.PolicyConfigManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.policy.PolicyManager;
import com.vivo.services.qos.policy.list.ANRPolicy;
import com.vivo.services.qos.policy.list.AODPolicy;
import com.vivo.services.qos.policy.list.AppBigDataPolicy;
import com.vivo.services.qos.policy.list.AppBoostPolicy;
import com.vivo.services.qos.policy.list.BootUpPolicy;
import com.vivo.services.qos.policy.list.CGroupPolicy;
import com.vivo.services.qos.policy.list.CPUAffinityPolicy;
import com.vivo.services.qos.policy.list.CPUFreqPolicy;
import com.vivo.services.qos.policy.list.CarNetPolicy;
import com.vivo.services.qos.policy.list.ConsecutiveFramePolicy;
import com.vivo.services.qos.policy.list.DelayGCPolicy;
import com.vivo.services.qos.policy.list.DelayProcessStartPolicy;
import com.vivo.services.qos.policy.list.Dex2oatPolicy;
import com.vivo.services.qos.policy.list.DexoptOptimizerPolicy;
import com.vivo.services.qos.policy.list.FreezerPolicy;
import com.vivo.services.qos.policy.list.GPUPolicy;
import com.vivo.services.qos.policy.list.IoPreloadPolicy;
import com.vivo.services.qos.policy.list.MultiWindowPolicy;
import com.vivo.services.qos.policy.list.PreStartAppPolicy;
import com.vivo.services.qos.policy.list.QoSPolicy;
import com.vivo.services.qos.policy.list.RTPolicy;
import com.vivo.services.qos.policy.list.SVPPolicy;
import com.vivo.services.qos.policy.list.SlidePolicy;
import com.vivo.services.qos.policy.list.StateToGameWatchPolicy;
import com.vivo.services.qos.policy.list.StateToOtherModulesPolicy;
import com.vivo.services.qos.policy.list.StateToRMSPolicy;
import com.vivo.services.qos.policy.list.UIFirstPolicy;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneManager;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.scene.list.ActivityStartScene;
import com.vivo.services.qos.scene.list.AnimationScene;
import com.vivo.services.qos.scene.list.AppStartInterruptScene;
import com.vivo.services.qos.scene.list.AudioScene;
import com.vivo.services.qos.scene.list.BluetoothScene;
import com.vivo.services.qos.scene.list.CameraScene;
import com.vivo.services.qos.scene.list.CompileScene;
import com.vivo.services.qos.scene.list.FaceUnlockScene;
import com.vivo.services.qos.scene.list.FingerUnlockScene;
import com.vivo.services.qos.scene.list.GPSScene;
import com.vivo.services.qos.scene.list.GameScene;
import com.vivo.services.qos.scene.list.InputMethodScene;
import com.vivo.services.qos.scene.list.NewActivityStartScene;
import com.vivo.services.qos.scene.list.ScanScene;
import com.vivo.services.qos.scene.list.ScrollScene;
import com.vivo.services.qos.scene.list.SmartWindowScene;
import com.vivo.services.qos.scene.list.VideoCallScene;
import com.vivo.services.qos.scene.list.VideoScene;
import com.vivo.services.qos.scene.list.WebGraphicScene;
import com.vivo.services.qos.service.QoSServer;
import com.vivo.services.qos.test.QoSTestManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.FileUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.qos.util.RTUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.VspaConfigs;
import com.vivo.services.rms.appmng.AppManager;
import java.com.vivo.services.qos.policy.list.UnisocPolicy;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Objects;
import vivo.app.vivocast.VivoCastUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class QoSManager implements DisplayManager.DisplayListener {
    private static final String TAG = "PerfQoS[QoSManager]";
    private Context mContext;
    private Display mDefaultDisplay;
    private DisplayManager mDisplayManager;
    private final Handler mHandler;
    private PolicyConfigManager mPolicyConfigManager;
    private PolicyManager mPolicyManager;
    private QoSTestManager mQoSTestManager;
    private SceneManager mSceneManager;
    private JobSchedulerService mService;
    private String mTouchDownPreloadApp;

    private QoSManager() {
        this.mDefaultDisplay = null;
        this.mHandler = QoSCoreThread.getInstance().getHandler();
    }

    public static QoSManager getInstance() {
        return QoSManagerInstance.INSTANCE;
    }

    public void initialize(Context context) {
        VSlog.i(TAG, "initialize");
        this.mContext = context;
        this.mPolicyConfigManager = PolicyConfigManager.getInstance();
        this.mSceneManager = SceneManager.getInstance();
        this.mPolicyManager = PolicyManager.getInstance();
        this.mQoSTestManager = QoSTestManager.getInstance();
        QoSServer.getInstance().publish();
        FileUtils.getCpuSupperCore();
    }

    public Context getContext() {
        return this.mContext;
    }

    public void systemReady(final VivoAmsImpl impl) {
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda128
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$systemReady$0(impl);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$systemReady$0(VivoAmsImpl impl) {
        VSlog.i(TAG, "systemReady");
        registerDisplayListener();
        QoSConfigManager.getInstance().initialize(this.mContext);
        SceneStateManager.getInstance().initialize(this.mContext);
        if (this.mPolicyConfigManager != null) {
            this.mPolicyConfigManager.initialize();
            this.mPolicyConfigManager.initPolicy();
        }
        if (this.mPolicyManager != null) {
            BasePolicy patt0$temp = this.mPolicyManager.getBasePolicy(19);
            if (patt0$temp instanceof PreStartAppPolicy) {
                PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) patt0$temp;
                preStartAppPolicy.systemReady(impl);
            }
            BasePolicy patt1$temp = this.mPolicyManager.getBasePolicy(16);
            if (patt1$temp instanceof BootUpPolicy) {
                BootUpPolicy bootUpPolicy = (BootUpPolicy) patt1$temp;
                bootUpPolicy.systemReady();
            }
            BasePolicy patt2$temp = this.mPolicyManager.getBasePolicy(3);
            if (patt2$temp instanceof DelayProcessStartPolicy) {
                DelayProcessStartPolicy delayProcessStartPolicy = (DelayProcessStartPolicy) patt2$temp;
                delayProcessStartPolicy.initService(this.mService);
            }
        }
        if (this.mQoSTestManager != null) {
            this.mQoSTestManager.initialize(this.mContext);
        }
    }

    public void notifyBootCompleted() {
        VSlog.i(TAG, "notifyBootCompleted");
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(16);
            if (basePolicy instanceof BootUpPolicy) {
                final BootUpPolicy bootUpPolicy = (BootUpPolicy) basePolicy;
                Objects.requireNonNull(bootUpPolicy);
                bootUpPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda10
                    @Override // java.lang.Runnable
                    public final void run() {
                        bootUpPolicy.bootCompleted();
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(10);
            if (basePolicy2 instanceof CPUAffinityPolicy) {
                final CPUAffinityPolicy cpuAffinityPolicy = (CPUAffinityPolicy) basePolicy2;
                Objects.requireNonNull(cpuAffinityPolicy);
                cpuAffinityPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda11
                    @Override // java.lang.Runnable
                    public final void run() {
                        cpuAffinityPolicy.bootCompleted();
                    }
                });
            }
        }
    }

    public void registerScene(int sceneId, ISceneListener listener) {
        if (this.mSceneManager != null) {
            this.mSceneManager.registerScene(sceneId, listener);
        }
    }

    public void unRegisterScene(int sceneId, ISceneListener listener) {
        if (this.mSceneManager != null) {
            this.mSceneManager.unRegisterScene(sceneId, listener);
        }
    }

    public void notifyFocusedApp(final String pkgName, final int uid, final int pid) {
        SceneStateManager.setFocusApp(pid, pkgName);
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(2);
            if (baseScene instanceof ScrollScene) {
                final ScrollScene scrollScene = (ScrollScene) baseScene;
                scrollScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda13
                    @Override // java.lang.Runnable
                    public final void run() {
                        scrollScene.notifyFocusApp(pkgName, uid, pid);
                    }
                });
            }
            BaseScene baseScene2 = this.mSceneManager.getBaseScene(4);
            if (baseScene2 instanceof GameScene) {
                final GameScene gameScene = (GameScene) baseScene2;
                gameScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda14
                    @Override // java.lang.Runnable
                    public final void run() {
                        gameScene.notifyFocusApp(pkgName, uid, pid);
                    }
                });
            }
        }
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(24);
            if (basePolicy instanceof GPUPolicy) {
                final GPUPolicy gpuPolicy = (GPUPolicy) basePolicy;
                gpuPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda15
                    @Override // java.lang.Runnable
                    public final void run() {
                        gpuPolicy.onFocusChange(pid);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(14);
            if (basePolicy2 instanceof CGroupPolicy) {
                final CGroupPolicy cgroupPolicy = (CGroupPolicy) basePolicy2;
                cgroupPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda16
                    @Override // java.lang.Runnable
                    public final void run() {
                        cgroupPolicy.notifyFocusApp(pid);
                    }
                });
            }
        }
    }

    public void notifyFocusedTaskChanged(final int userId, final int displayId, final Task prevFocusedTask, final Task currentFocusedTask, final String reason) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(1);
            if (baseScene instanceof ActivityStartScene) {
                final ActivityStartScene activityStartScene = (ActivityStartScene) baseScene;
                activityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda144
                    @Override // java.lang.Runnable
                    public final void run() {
                        activityStartScene.onFocusedTaskChanged(userId, displayId, prevFocusedTask, currentFocusedTask, reason);
                    }
                });
            }
        }
    }

    public void notifyCarNetChanged(final boolean begin, final int protocolPid, final String protocolPkgName, final Bundle params) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(23);
            if (basePolicy instanceof CarNetPolicy) {
                final CarNetPolicy carNetPolicy = (CarNetPolicy) basePolicy;
                carNetPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda18
                    @Override // java.lang.Runnable
                    public final void run() {
                        carNetPolicy.onStateChanged(begin, protocolPid, protocolPkgName, params);
                    }
                });
            }
        }
    }

    public void notifyARChanged(final int pid, final boolean begin, final int renderTid) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(7);
            if (basePolicy instanceof RTPolicy) {
                final RTPolicy rtPolicy = (RTPolicy) basePolicy;
                rtPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        rtPolicy.notifyARChanged(begin, pid, renderTid);
                    }
                });
            }
        }
    }

    public void notifyCallStateChanged(final int callState) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(1);
            if (basePolicy instanceof QoSPolicy) {
                final QoSPolicy qosPolicy = (QoSPolicy) basePolicy;
                qosPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda6
                    @Override // java.lang.Runnable
                    public final void run() {
                        qosPolicy.notifyCallStateChanged(callState);
                    }
                });
            }
        }
    }

    public void notifyPreStartApp(String callingPackage, final String pkgName, int uid) {
        if (this.mPolicyManager != null) {
            if (!"com.bbk.launcher2".equals(callingPackage) && !"com.android.launcher3".equals(callingPackage)) {
                if (VivoCastUtils.sBoostStartingAnimEnabled) {
                    if (!"com.vivo.carlauncher".equals(callingPackage) && !"com.vivo.car.networking".equals(callingPackage)) {
                        return;
                    }
                } else {
                    return;
                }
            }
            final int finalUserId = UserHandle.getUserId(uid);
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(19);
            if (basePolicy instanceof PreStartAppPolicy) {
                final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy;
                preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda7
                    @Override // java.lang.Runnable
                    public final void run() {
                        preStartAppPolicy.notifyPreStartApp(finalUserId, pkgName, 1);
                    }
                });
            }
            if (!TextUtils.equals(pkgName, this.mTouchDownPreloadApp)) {
                BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(28);
                if (basePolicy2 instanceof AppBigDataPolicy) {
                    final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy2;
                    appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda8
                        @Override // java.lang.Runnable
                        public final void run() {
                            appBigDataPolicy.notifyPreStartAppTime(finalUserId, pkgName, 1);
                        }
                    });
                }
            }
            BasePolicy basePolicy3 = this.mPolicyManager.getBasePolicy(10);
            if (basePolicy3 instanceof CPUAffinityPolicy) {
                CPUAffinityPolicy cpuAffinityPolicy = (CPUAffinityPolicy) basePolicy3;
                cpuAffinityPolicy.setAffinityAndRTInStartInner(Process.myTid(), true);
            }
        }
    }

    public void notifyPreActivityStart(final int displayId, final String callingPackage, final int callingPid, final int callingUid, final String pkgName, final String activityName, final int uid, final String processName, final String path, final ComponentName componentName) {
        int finalUid;
        String finalProcessName;
        final ProcessInfo processInfo;
        final boolean isActivitySwitchInApp = callingUid == uid && TextUtils.equals(callingPackage, pkgName);
        if (this.mPolicyManager == null) {
            finalUid = uid;
            finalProcessName = processName;
        } else {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(15);
            if (basePolicy instanceof IoPreloadPolicy) {
                final IoPreloadPolicy ioPreloadPolicy = (IoPreloadPolicy) basePolicy;
                ioPreloadPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda113
                    @Override // java.lang.Runnable
                    public final void run() {
                        ioPreloadPolicy.perfAppLaunchIOBoost(0, callingPackage, pkgName, uid, path, 1);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(11);
            if (basePolicy2 instanceof CPUFreqPolicy) {
                final CPUFreqPolicy cpuFreqPolicy = (CPUFreqPolicy) basePolicy2;
                cpuFreqPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda114
                    @Override // java.lang.Runnable
                    public final void run() {
                        cpuFreqPolicy.boostAppForColdOrWarmStart(callingPackage, pkgName, uid);
                    }
                });
                if (isActivitySwitchInApp) {
                    cpuFreqPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda115
                        @Override // java.lang.Runnable
                        public final void run() {
                            cpuFreqPolicy.disableCoreControl(5000, FileUtils.VPERF_VIVO_CPU_SUPPER_BIG_CORE);
                        }
                    });
                }
            }
            if (TextUtils.equals(pkgName, this.mTouchDownPreloadApp)) {
                BasePolicy basePolicy3 = this.mPolicyManager.getBasePolicy(14);
                if (basePolicy3 instanceof CGroupPolicy) {
                    final CGroupPolicy cgroupPolicy = (CGroupPolicy) basePolicy3;
                    cgroupPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda116
                        @Override // java.lang.Runnable
                        public final void run() {
                            cgroupPolicy.boostCgroupOnUpActivityStart(uid, processName);
                        }
                    });
                }
            }
            if (isActivitySwitchInApp) {
                BasePolicy basePolicy4 = this.mPolicyManager.getBasePolicy(10);
                if (basePolicy4 instanceof CPUAffinityPolicy) {
                    CPUAffinityPolicy cpuAffinityPolicy = (CPUAffinityPolicy) basePolicy4;
                    cpuAffinityPolicy.setAffinityAndRTInStartInner(Process.myTid(), true);
                }
            }
            BasePolicy basePolicy5 = this.mPolicyManager.getBasePolicy(28);
            if (!(basePolicy5 instanceof AppBigDataPolicy)) {
                finalUid = uid;
                finalProcessName = processName;
            } else {
                final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy5;
                finalUid = uid;
                finalProcessName = processName;
                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda117
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy.notifyStartActivity(pkgName, uid, activityName, isActivitySwitchInApp, componentName, callingPackage);
                    }
                });
            }
        }
        if (this.mSceneManager != null && isActivitySwitchInApp && (processInfo = AppManager.getInstance().getProcessInfo(uid, finalProcessName)) != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(1);
            if (baseScene instanceof ActivityStartScene) {
                final ActivityStartScene activityStartScene = (ActivityStartScene) baseScene;
                final int i = finalUid;
                final String str = finalProcessName;
                activityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda118
                    @Override // java.lang.Runnable
                    public final void run() {
                        ActivityStartScene activityStartScene2 = activityStartScene;
                        int i2 = displayId;
                        String str2 = callingPackage;
                        int i3 = callingUid;
                        int i4 = callingPid;
                        String str3 = pkgName;
                        int i5 = i;
                        ProcessInfo processInfo2 = processInfo;
                        activityStartScene2.onActivityStart(i2, str2, i3, i4, str3, i5, processInfo2.mPid, processInfo2, str, activityName, null);
                    }
                });
            }
        }
        if (this.mQoSTestManager != null) {
            this.mQoSTestManager.notifyAppStart(pkgName);
        }
        this.mTouchDownPreloadApp = null;
    }

    public void notifyPreActivityFinish(int tid) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(10);
            if (basePolicy instanceof CPUAffinityPolicy) {
                CPUAffinityPolicy cpuAffinityPolicy = (CPUAffinityPolicy) basePolicy;
                cpuAffinityPolicy.setAffinityAndRTInStartInner(tid, false);
            }
        }
    }

    public void onAnimationScene(final boolean begin, final int displayId, final String reason) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(4);
            if (basePolicy instanceof StateToRMSPolicy) {
                final StateToRMSPolicy stateToRMSPolicy = (StateToRMSPolicy) basePolicy;
                stateToRMSPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda28
                    @Override // java.lang.Runnable
                    public final void run() {
                        stateToRMSPolicy.distributeSceneToRefreshRateManager(begin, displayId, reason);
                    }
                });
            }
        }
    }

    public void notifyActivityStart(final int displayId, final String launchedFromPackage, final int launchedFromUid, final int launchedFromPid, final String pkgName, final int uid, int pid, final String processName, final String name, final ActivityRecord r, final int startType) {
        int pid2;
        final int finalUid;
        final String finalPkgName;
        int finalPid;
        final int finalUid2;
        final int finalPid2;
        if (displayId == 0) {
            final ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(uid, pkgName);
            if (pid == 0 && processInfo != null) {
                pid2 = processInfo.mPid;
            } else {
                pid2 = pid;
            }
            final int finalPid3 = pid2;
            if (startType == 2 && r.info.applicationInfo != null) {
                if (this.mPolicyManager != null) {
                    BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(15);
                    if (basePolicy instanceof IoPreloadPolicy) {
                        final IoPreloadPolicy ioPreloadPolicy = (IoPreloadPolicy) basePolicy;
                        final String finalSourceDir = r.info.applicationInfo.sourceDir;
                        ioPreloadPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda51
                            @Override // java.lang.Runnable
                            public final void run() {
                                ioPreloadPolicy.perfAppLaunchIOBoost(finalPid3, launchedFromPackage, pkgName, uid, finalSourceDir, startType);
                            }
                        });
                    }
                }
                if (this.mQoSTestManager != null) {
                    this.mQoSTestManager.notifyAppStart(pkgName);
                }
            }
            if (this.mSceneManager != null) {
                final boolean coldStart = processInfo == null || processInfo.mPid <= 0 || !processInfo.hasShownUi();
                BaseScene baseScene = this.mSceneManager.getBaseScene(23);
                if (baseScene instanceof NewActivityStartScene) {
                    final NewActivityStartScene newActivityStartScene = (NewActivityStartScene) baseScene;
                    newActivityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda52
                        @Override // java.lang.Runnable
                        public final void run() {
                            newActivityStartScene.startFromUnKnown(launchedFromPackage, uid, finalPid3, pkgName, name, coldStart);
                        }
                    });
                }
                BaseScene baseScene2 = this.mSceneManager.getBaseScene(1);
                if (!(baseScene2 instanceof ActivityStartScene)) {
                    finalUid = uid;
                    finalPkgName = pkgName;
                    finalPid = finalPid3;
                } else {
                    final ActivityStartScene activityStartScene = (ActivityStartScene) baseScene2;
                    finalUid = uid;
                    finalPkgName = pkgName;
                    finalPid = finalPid3;
                    activityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda53
                        @Override // java.lang.Runnable
                        public final void run() {
                            activityStartScene.onActivityStart(displayId, launchedFromPackage, launchedFromUid, launchedFromPid, pkgName, finalUid, finalPid3, processInfo, processName, name, r);
                        }
                    });
                }
                BaseScene baseScene3 = this.mSceneManager.getBaseScene(8);
                if (!(baseScene3 instanceof CameraScene)) {
                    finalUid2 = finalUid;
                    finalPid2 = finalPid;
                } else {
                    final CameraScene cameraScene = (CameraScene) baseScene3;
                    finalUid2 = finalUid;
                    finalPid2 = finalPid;
                    cameraScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda54
                        @Override // java.lang.Runnable
                        public final void run() {
                            cameraScene.onActivityStart(finalPkgName, finalUid2, finalPid2);
                        }
                    });
                }
                BaseScene baseScene4 = this.mSceneManager.getBaseScene(24);
                if (baseScene4 instanceof WebGraphicScene) {
                    final WebGraphicScene webGraphicScene = (WebGraphicScene) baseScene4;
                    webGraphicScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda55
                        @Override // java.lang.Runnable
                        public final void run() {
                            webGraphicScene.onActivityStart(finalPkgName, finalUid2, finalPid2);
                        }
                    });
                }
            }
        }
    }

    public void notifyActivityIdle(final int displayId, final String pkgName, final int uid, int pid, String processName, final String name, final ActivityRecord r) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(1);
            if (baseScene instanceof ActivityStartScene) {
                final ActivityStartScene activityStartScene = (ActivityStartScene) baseScene;
                activityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda129
                    @Override // java.lang.Runnable
                    public final void run() {
                        activityStartScene.onActivityIdle(displayId, pkgName, uid, name, r);
                    }
                });
            }
        }
    }

    public boolean delayProcessStartForQoS(int type, String pkgName, int uid) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(3);
            if (basePolicy instanceof DelayProcessStartPolicy) {
                DelayProcessStartPolicy delayProcessStartPolicy = (DelayProcessStartPolicy) basePolicy;
                return delayProcessStartPolicy.delayProcessStartForQoS(type, pkgName, uid);
            }
            return false;
        }
        return false;
    }

    public void notifyInitJobService(JobSchedulerService service) {
        this.mService = service;
    }

    public void notifyFinishDrawingLocked(final int uid, final int pid, final String pkgName) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(15);
            if (basePolicy instanceof IoPreloadPolicy) {
                final IoPreloadPolicy ioPreloadPolicy = (IoPreloadPolicy) basePolicy;
                ioPreloadPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda106
                    @Override // java.lang.Runnable
                    public final void run() {
                        ioPreloadPolicy.finishDrawingLocked(pid);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(28);
            if (basePolicy2 instanceof AppBigDataPolicy) {
                final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy2;
                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda107
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy.finishDrawing(uid, pid, pkgName);
                    }
                });
            }
        }
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(23);
            if (baseScene instanceof NewActivityStartScene) {
                final NewActivityStartScene newActivityStartScene = (NewActivityStartScene) baseScene;
                newActivityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda108
                    @Override // java.lang.Runnable
                    public final void run() {
                        newActivityStartScene.finishDrawing(uid, pid, pkgName);
                    }
                });
            }
        }
    }

    public void notifyAudioStateChanged(final int uid, final int pid, final boolean start) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(6);
            if (baseScene instanceof AudioScene) {
                final AudioScene audioScene = (AudioScene) baseScene;
                audioScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        audioScene.onStateChanged(start, uid, pid, "audio");
                    }
                });
            }
        }
    }

    public void notifyRecordStateChanged(final int uid, final int pid, final boolean start) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(6);
            if (baseScene instanceof AudioScene) {
                final AudioScene audioScene = (AudioScene) baseScene;
                audioScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda145
                    @Override // java.lang.Runnable
                    public final void run() {
                        audioScene.onStateChanged(start, uid, pid, "record");
                    }
                });
            }
            BaseScene baseScene2 = this.mSceneManager.getBaseScene(4);
            if (baseScene2 instanceof GameScene) {
                final GameScene gameScene = (GameScene) baseScene2;
                gameScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda146
                    @Override // java.lang.Runnable
                    public final void run() {
                        gameScene.notifyRecordStateChange(pid, uid, start);
                    }
                });
            }
        }
    }

    public void notifyVideoStateChanged(final int uid, final boolean start) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(7);
            if (baseScene instanceof VideoScene) {
                final VideoScene videoScene = (VideoScene) baseScene;
                videoScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda130
                    @Override // java.lang.Runnable
                    public final void run() {
                        videoScene.onStateChanged(start, uid);
                    }
                });
            }
        }
    }

    public void notifyLiveWallpaperStateChanged(final int uid, final boolean start, final int pid) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(1);
            if (basePolicy instanceof QoSPolicy) {
                final QoSPolicy qosPolicy = (QoSPolicy) basePolicy;
                qosPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda75
                    @Override // java.lang.Runnable
                    public final void run() {
                        qosPolicy.onVideoScene(start, uid, pid);
                    }
                });
            }
        }
    }

    public void notifyMediaCodecStatus(int uid, final int start) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(1);
            if (basePolicy instanceof QoSPolicy) {
                final QoSPolicy qosPolicy = (QoSPolicy) basePolicy;
                qosPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda33
                    @Override // java.lang.Runnable
                    public final void run() {
                        qosPolicy.onMediaCodecScene(start == 1);
                    }
                });
            }
        }
    }

    public void notifyGPSStateChanged(final int uid, final boolean start) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(11);
            if (baseScene instanceof GPSScene) {
                final GPSScene gpsScene = (GPSScene) baseScene;
                gpsScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda154
                    @Override // java.lang.Runnable
                    public final void run() {
                        gpsScene.onStateChanged(start, uid);
                    }
                });
            }
        }
    }

    public void notifyFingerprintAuthenticationState(final String callingPackageName, final int callingUid, final int callingPid, final boolean authenticate, final boolean justRecord) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(12);
            if (baseScene instanceof FingerUnlockScene) {
                final FingerUnlockScene fingerUnlockScene = (FingerUnlockScene) baseScene;
                fingerUnlockScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda140
                    @Override // java.lang.Runnable
                    public final void run() {
                        fingerUnlockScene.onAuthenticationStateChanged(callingPackageName, callingUid, callingPid, authenticate, justRecord);
                    }
                });
            }
        }
    }

    public void notifyFingerprintVerifyState(final boolean start, final boolean succeeded) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(12);
            if (baseScene instanceof FingerUnlockScene) {
                final FingerUnlockScene fingerUnlockScene = (FingerUnlockScene) baseScene;
                fingerUnlockScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda67
                    @Override // java.lang.Runnable
                    public final void run() {
                        fingerUnlockScene.onVerifyStateChanged(start, succeeded);
                    }
                });
            }
        }
    }

    public void notifyKeyEvent(final KeyEvent event) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(13);
            if (baseScene instanceof FaceUnlockScene) {
                final FaceUnlockScene faceUnlockScene = (FaceUnlockScene) baseScene;
                faceUnlockScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda58
                    @Override // java.lang.Runnable
                    public final void run() {
                        faceUnlockScene.onKeyEvent(event, 1);
                    }
                });
            }
            BaseScene baseScene2 = this.mSceneManager.getBaseScene(12);
            if (baseScene2 instanceof FingerUnlockScene) {
                final FingerUnlockScene fingerUnlockScene = (FingerUnlockScene) baseScene2;
                fingerUnlockScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda59
                    @Override // java.lang.Runnable
                    public final void run() {
                        fingerUnlockScene.onKeyEvent(event);
                    }
                });
            }
        }
    }

    public void onPreFaceUnlock(final int reason, final Bundle extras) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(13);
            if (baseScene instanceof FaceUnlockScene) {
                final FaceUnlockScene faceUnlockScene = (FaceUnlockScene) baseScene;
                faceUnlockScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda112
                    @Override // java.lang.Runnable
                    public final void run() {
                        faceUnlockScene.onPreFaceUnlock(reason, 2, extras);
                    }
                });
            }
        }
    }

    public void notifyFaceUnlockState(final String callingPackageName, final int callingUid, final int callingPid, final boolean start, final boolean succeeded) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(13);
            if (baseScene instanceof FaceUnlockScene) {
                final FaceUnlockScene faceUnlockScene = (FaceUnlockScene) baseScene;
                faceUnlockScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda109
                    @Override // java.lang.Runnable
                    public final void run() {
                        faceUnlockScene.onFaceUnlockStateChanged(callingPackageName, callingUid, callingPid, 3, start, succeeded);
                    }
                });
            }
        }
    }

    public void notifyDex2oatScene(final int optId, final boolean start) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(8);
            if (basePolicy instanceof Dex2oatPolicy) {
                final Dex2oatPolicy dex2oatPolicy = (Dex2oatPolicy) basePolicy;
                dex2oatPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda139
                    @Override // java.lang.Runnable
                    public final void run() {
                        dex2oatPolicy.notifyDex2oatScene(optId, start);
                    }
                });
            }
        }
    }

    public void notifyCompileState(final boolean start) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(8);
            if (basePolicy instanceof Dex2oatPolicy) {
                final Dex2oatPolicy dex2oatPolicy = (Dex2oatPolicy) basePolicy;
                dex2oatPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda70
                    @Override // java.lang.Runnable
                    public final void run() {
                        dex2oatPolicy.notifyCompileState(start);
                    }
                });
            }
        }
    }

    public void notifyVirtualDisplayChanged(final String pkgName, final int uid, final boolean start) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(21);
            if (basePolicy instanceof StateToOtherModulesPolicy) {
                final StateToOtherModulesPolicy stateToOtherModulesPolicy = (StateToOtherModulesPolicy) basePolicy;
                stateToOtherModulesPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda23
                    @Override // java.lang.Runnable
                    public final void run() {
                        stateToOtherModulesPolicy.notifyVirtualDisplayDeviceChanged(pkgName, uid, start);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(20);
            if (basePolicy2 instanceof StateToGameWatchPolicy) {
                final StateToGameWatchPolicy stateToGameWatchPolicy = (StateToGameWatchPolicy) basePolicy2;
                stateToGameWatchPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda24
                    @Override // java.lang.Runnable
                    public final void run() {
                        stateToGameWatchPolicy.notifyVirtualDisplayDeviceChanged(pkgName, uid, start);
                    }
                });
            }
            BasePolicy basePolicy3 = this.mPolicyManager.getBasePolicy(1);
            if (basePolicy3 instanceof QoSPolicy) {
                final QoSPolicy stateToQosPolicy = (QoSPolicy) basePolicy3;
                stateToQosPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda25
                    @Override // java.lang.Runnable
                    public final void run() {
                        stateToQosPolicy.onVirtualDisplayDeviceChanged(pkgName, uid, start);
                    }
                });
            }
        }
    }

    public void notifyGameStateChanged(final String pkg, final int pid, final int uid, final boolean start) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(4);
            if (baseScene instanceof GameScene) {
                final GameScene gameScene = (GameScene) baseScene;
                gameScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda60
                    @Override // java.lang.Runnable
                    public final void run() {
                        gameScene.onStateChanged(pkg, pid, uid, start);
                    }
                });
            }
        }
    }

    public void notifyGameHangUpStatus(final int state, final int uid, final int pid, final boolean start) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(4);
            if (baseScene instanceof GameScene) {
                final GameScene gameScene = (GameScene) baseScene;
                gameScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda57
                    @Override // java.lang.Runnable
                    public final void run() {
                        gameScene.notifyGameHangUpStatus(state, uid, pid, start);
                    }
                });
            }
        }
    }

    public void notifyScanStateChanged(final boolean start) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(9);
            if (baseScene instanceof ScanScene) {
                final ScanScene scanScene = (ScanScene) baseScene;
                scanScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda73
                    @Override // java.lang.Runnable
                    public final void run() {
                        scanScene.onStateChanged(start);
                    }
                });
            }
        }
    }

    public int ifNeedDelayedStart(String processName) {
        return UnisocPolicy.ifNeedDelayedStart(processName);
    }

    public void notifyRefreshRateMode(final int mUserRefreshRateMode) {
        if (this.mPolicyManager != null && DeviceUtils.isUNISOC()) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(31);
            if (basePolicy instanceof UnisocPolicy) {
                final UnisocPolicy unisocPolicy = (UnisocPolicy) basePolicy;
                unisocPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda147
                    @Override // java.lang.Runnable
                    public final void run() {
                        unisocPolicy.refreshRateModeChange(mUserRefreshRateMode);
                    }
                });
            }
        }
    }

    public void notifyProcessStart(ProcessRecord app, HostingRecord hostingRecord, Process.ProcessStartResult startResult) {
        if (this.mPolicyManager != null && startResult != null && app.info != null) {
            final int finalPid = startResult.pid;
            final int finalUid = app.info.uid;
            final String finalProcessName = app.processName;
            final String finalProcessName2 = app.info.processName;
            final String finalPackageName = app.info.packageName;
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(9);
            if (basePolicy instanceof ANRPolicy) {
                final ANRPolicy anrPolicy = (ANRPolicy) basePolicy;
                anrPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda131
                    @Override // java.lang.Runnable
                    public final void run() {
                        anrPolicy.onProcessStart(finalPid, finalUid, finalProcessName);
                    }
                });
            }
            String reason = hostingRecord != null ? hostingRecord.getType() : "";
            String callerPackage = hostingRecord != null ? hostingRecord.getHostingCallerPackage() : "";
            if (reason.contains("preStart") || reason.contains(VivoFirewall.TYPE_ACTIVITY)) {
                BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(19);
                if (basePolicy2 instanceof PreStartAppPolicy) {
                    final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy2;
                    preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda132
                        @Override // java.lang.Runnable
                        public final void run() {
                            preStartAppPolicy.notifyProcessStarted(finalPid, finalUid, finalProcessName2);
                        }
                    });
                }
                BasePolicy basePolicy3 = this.mPolicyManager.getBasePolicy(15);
                if (basePolicy3 instanceof IoPreloadPolicy) {
                    final IoPreloadPolicy ioPreloadPolicy = (IoPreloadPolicy) basePolicy3;
                    ioPreloadPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda133
                        @Override // java.lang.Runnable
                        public final void run() {
                            ioPreloadPolicy.handleAppStartChanged(true, finalPid, 6, finalPackageName, finalUid);
                        }
                    });
                }
                BasePolicy basePolicy4 = this.mPolicyManager.getBasePolicy(14);
                if (basePolicy4 instanceof CGroupPolicy) {
                    final CGroupPolicy cgroupPolicy = (CGroupPolicy) basePolicy4;
                    cgroupPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda134
                        @Override // java.lang.Runnable
                        public final void run() {
                            cgroupPolicy.boostCgroupOnActivityStart(true, finalPid);
                        }
                    });
                    return;
                }
                return;
            }
            if (reason.contains("content provider") && QoSConstants.PKG_MSM_SMART.equals(finalProcessName)) {
                BasePolicy basePolicy5 = this.mPolicyManager.getBasePolicy(1);
                if (basePolicy5 instanceof QoSPolicy) {
                    final QoSPolicy qoSPolicy = (QoSPolicy) basePolicy5;
                    qoSPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda135
                        @Override // java.lang.Runnable
                        public final void run() {
                            qoSPolicy.notifyMmsScene(finalPid);
                        }
                    });
                    return;
                }
                return;
            }
            if ((reason.contains("content provider") && QoSConstants.PKG_SMART_ANSWER.equals(finalProcessName) && callerPackage.equals(QoSConstants.PKG_CALLER_UI)) || (reason.contains("service") && QoSConstants.PKG_AGENT.equals(finalProcessName) && callerPackage.equals(QoSConstants.PKG_SMART_ANSWER))) {
                BasePolicy basePolicy6 = this.mPolicyManager.getBasePolicy(1);
                if (basePolicy6 instanceof QoSPolicy) {
                    final QoSPolicy qoSPolicy2 = (QoSPolicy) basePolicy6;
                    qoSPolicy2.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda136
                        @Override // java.lang.Runnable
                        public final void run() {
                            qoSPolicy2.notifyCallingUIScene(finalPid, finalProcessName);
                        }
                    });
                }
            }
        }
    }

    public void notifyProcessStartByRms(ProcessInfo pi) {
        if (pi == null) {
            return;
        }
        HostingRecord hostingRecord = pi.mParent.getHostingRecord();
        if (this.mSceneManager != null) {
            final int pid = pi.mPid;
            final int uid = pi.mUid;
            final String procName = pi.mProcName;
            if (hostingRecord != null) {
                final String pkgName = pi.mPkgName;
                final String hostingType = hostingRecord.getType();
                final String hostingName = hostingRecord.getName();
                BaseScene baseScene = this.mSceneManager.getBaseScene(1);
                if (baseScene instanceof ActivityStartScene) {
                    final ActivityStartScene activityStartScene = (ActivityStartScene) baseScene;
                    activityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda49
                        @Override // java.lang.Runnable
                        public final void run() {
                            activityStartScene.onProcessStart(pid, uid, procName, pkgName, hostingType, hostingName);
                        }
                    });
                }
            }
            BaseScene baseScene2 = this.mSceneManager.getBaseScene(5);
            if (baseScene2 instanceof SmartWindowScene) {
                final SmartWindowScene smartWindowScene = (SmartWindowScene) baseScene2;
                smartWindowScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda50
                    @Override // java.lang.Runnable
                    public final void run() {
                        smartWindowScene.onProcessStart(pid, uid, procName);
                    }
                });
            }
        }
    }

    public void onStartSpecificActivity(final int uid, final String processName) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(19);
            if (basePolicy instanceof PreStartAppPolicy) {
                final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy;
                preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda141
                    @Override // java.lang.Runnable
                    public final void run() {
                        preStartAppPolicy.notifyStartProcessOriginalTime(uid, processName);
                    }
                });
            }
        }
    }

    public void reportCompileAppInfo(final String packageName, final boolean isSystemApp, final String filter, final int source, final int failReason) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(14);
            if (baseScene instanceof CompileScene) {
                final CompileScene compileScene = (CompileScene) baseScene;
                compileScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda152
                    @Override // java.lang.Runnable
                    public final void run() {
                        compileScene.reportCompileAppInfo(packageName, isSystemApp, filter, source, failReason);
                    }
                });
            }
        }
    }

    public void notifyStartCompileScene(final boolean isBootCompleted) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(14);
            if (baseScene instanceof CompileScene) {
                final CompileScene compileScene = (CompileScene) baseScene;
                compileScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda151
                    @Override // java.lang.Runnable
                    public final void run() {
                        compileScene.notifyStartCompileScene(isBootCompleted);
                    }
                });
            }
        }
    }

    public void reportDexOptEnd(final boolean done, final int dexOptScene, final boolean isForPrimaryDex, final int numAll, final int numDexOpt, final int abortReason, final int bbl, final int ebl, final int bbt, final int ebt) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(14);
            if (baseScene instanceof CompileScene) {
                final CompileScene compileScene = (CompileScene) baseScene;
                compileScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda17
                    @Override // java.lang.Runnable
                    public final void run() {
                        compileScene.reportDexOptEndInternal(done, dexOptScene, isForPrimaryDex, numAll, numDexOpt, abortReason, bbl, ebl, bbt, ebt);
                    }
                });
            }
        }
    }

    private void registerDisplayListener() {
        if (this.mDisplayManager == null) {
            this.mDisplayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
        }
        if (this.mDisplayManager != null) {
            this.mDisplayManager.registerDisplayListener(this, this.mHandler);
        }
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        int length;
        if (pw == null) {
            return;
        }
        try {
            if (DeviceUtils.canQoSDump()) {
                if (this.mSceneManager != null && this.mPolicyManager != null && this.mQoSTestManager != null && (length = args.length) >= 2) {
                    String firstCmd = args[0];
                    int secondCmd = Integer.parseInt(args[1]);
                    String[] newArgs = new String[length - 2];
                    if (length >= 3) {
                        System.arraycopy(args, 2, newArgs, 0, newArgs.length);
                    }
                    if ("s".equals(firstCmd)) {
                        synchronized (SceneManager.sSceneInstanceMap) {
                            if (secondCmd == 0) {
                                int size = SceneManager.sSceneInstanceMap.size();
                                for (int i = 0; i < size; i++) {
                                    int sceneId = SceneManager.sSceneInstanceMap.keyAt(i);
                                    String sceneName = SceneManager.sSceneInstanceMap.get(sceneId).mSceneName;
                                    pw.println("---------------------" + sceneId + " " + sceneName + "---------------------");
                                    this.mSceneManager.dump(sceneId, fd, pw, newArgs);
                                }
                                return;
                            }
                            if (SceneManager.sSceneInstanceMap.contains(secondCmd)) {
                                this.mSceneManager.dump(secondCmd, fd, pw, newArgs);
                                return;
                            }
                        }
                    } else if ("p".equals(firstCmd)) {
                        synchronized (PolicyManager.sPolicyInstanceMap) {
                            if (secondCmd == 0) {
                                int size2 = PolicyManager.sPolicyInstanceMap.size();
                                for (int i2 = 0; i2 < size2; i2++) {
                                    int policyId = PolicyManager.sPolicyInstanceMap.keyAt(i2);
                                    String policyName = PolicyManager.sPolicyInstanceMap.get(policyId).mPolicyName;
                                    pw.println("---------------------" + policyId + " " + policyName + "---------------------");
                                    this.mPolicyManager.dump(policyId, fd, pw, newArgs);
                                }
                                return;
                            }
                            if (PolicyManager.sPolicyInstanceMap.contains(secondCmd)) {
                                this.mPolicyManager.dump(secondCmd, fd, pw, newArgs);
                                return;
                            }
                        }
                    } else if ("t".equals(firstCmd)) {
                        this.mQoSTestManager.dump(secondCmd, fd, pw, newArgs);
                        return;
                    } else if ("u".equals(firstCmd)) {
                        if (secondCmd == 0) {
                            QoSUtils.dump(fd, pw, newArgs);
                            return;
                        } else if (secondCmd == 1) {
                            RTUtils.dump(fd, pw, newArgs);
                            return;
                        }
                    }
                }
                dumpHelp(pw);
                return;
            }
            pw.println("---------------------persist.vivo.qos.dump false---------------------");
        } catch (Exception e) {
            VSlog.e(TAG, "dump failed!!!");
        }
    }

    private void dumpHelp(PrintWriter pw) {
        pw.println("---------------------QoS commands---------------------");
        pw.println("qos [s or p or t] [id] [params...]");
        pw.println("eg. commands: qos s 1         mean: dumpsys ActivityStartScene");
        pw.println("eg. commands: qos p 1 xxx...  mean: dumpsys and set params xxx... to QoSPolicy");
        pw.println("eg. commands: qos t 0 true    mean: open all qos test case");
        pw.println("eg. commands: qos u 0         mean: dumpsys QoSUtils info");
        pw.println("---------------------scene list (s)---------------------");
        pw.println(" 0 ------ DumpAllScene");
        synchronized (SceneManager.sSceneInstanceMap) {
            int size = SceneManager.sSceneInstanceMap.size();
            for (int i = 0; i < size; i++) {
                int sceneId = SceneManager.sSceneInstanceMap.keyAt(i);
                String sceneName = SceneManager.sSceneInstanceMap.get(sceneId).mSceneName;
                if (!TextUtils.isEmpty(sceneName)) {
                    if (String.valueOf(sceneId).matches("[0-9]")) {
                        pw.println(" " + sceneId + " ------ " + sceneName);
                    } else if (String.valueOf(sceneId).matches("[0-9]{2}$")) {
                        pw.println(sceneId + " ------ " + sceneName);
                    }
                }
            }
        }
        pw.println("---------------------policy list (p)---------------------");
        pw.println(" 0 ------ DumpAllPolicy");
        synchronized (PolicyManager.sPolicyInstanceMap) {
            int size2 = PolicyManager.sPolicyInstanceMap.size();
            for (int i2 = 0; i2 < size2; i2++) {
                int policyId = PolicyManager.sPolicyInstanceMap.keyAt(i2);
                String policyName = PolicyManager.sPolicyInstanceMap.get(policyId).mPolicyName;
                if (!TextUtils.isEmpty(policyName)) {
                    if (String.valueOf(policyId).matches("[0-9]")) {
                        pw.println(" " + policyId + " ------ " + policyName);
                    } else if (String.valueOf(policyId).matches("[0-9]{2}$")) {
                        pw.println(policyId + " ------ " + policyName);
                    }
                }
            }
        }
        pw.println("---------------------test list (t)---------------------");
        pw.println(" 0 ------ EnableAllTest");
        pw.println(" 1 ------ QoSTest");
        pw.println(" 2 ------ AppLaunchTimeTest");
        pw.println("---------------------utils list (u)---------------------");
        pw.println(" 0 ------ QoSUtils");
        pw.println(" 1 ------ RTUtils");
        pw.println(" 2 ------ SVPUtils");
    }

    public void onProcessDied(final ProcessInfo info) {
        if (info == null) {
            return;
        }
        final int finalPid = info.mPid;
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda100
            @Override // java.lang.Runnable
            public final void run() {
                QoSUtils.onProcessDied(finalPid);
            }
        });
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(4);
            if (basePolicy instanceof StateToRMSPolicy) {
                final StateToRMSPolicy stateToRMSPolicy = (StateToRMSPolicy) basePolicy;
                stateToRMSPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda101
                    @Override // java.lang.Runnable
                    public final void run() {
                        stateToRMSPolicy.onProcessDied(finalPid);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(9);
            if (basePolicy2 instanceof ANRPolicy) {
                final ANRPolicy anrPolicy = (ANRPolicy) basePolicy2;
                anrPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda102
                    @Override // java.lang.Runnable
                    public final void run() {
                        anrPolicy.onProcessDied(finalPid);
                    }
                });
            }
            BasePolicy basePolicy3 = this.mPolicyManager.getBasePolicy(27);
            if (basePolicy3 instanceof MultiWindowPolicy) {
                final MultiWindowPolicy multiWindowPolicy = (MultiWindowPolicy) basePolicy3;
                multiWindowPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda103
                    @Override // java.lang.Runnable
                    public final void run() {
                        multiWindowPolicy.onProcessDied(info);
                    }
                });
            }
            if (DeviceUtils.isUNISOC()) {
                BasePolicy basePolicy4 = this.mPolicyManager.getBasePolicy(31);
                if (basePolicy4 instanceof UnisocPolicy) {
                    final UnisocPolicy unisocPolicy = (UnisocPolicy) basePolicy4;
                    unisocPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda104
                        @Override // java.lang.Runnable
                        public final void run() {
                            unisocPolicy.handleProcessDied(info.mPid);
                        }
                    });
                }
            }
        }
        if (this.mSceneManager != null) {
            final String finalProcName = info.mProcName;
            BaseScene baseScene = this.mSceneManager.getBaseScene(4);
            if (baseScene instanceof GameScene) {
                final GameScene gameScene = (GameScene) baseScene;
                gameScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda105
                    @Override // java.lang.Runnable
                    public final void run() {
                        gameScene.onProcessDied(finalPid, finalProcName);
                    }
                });
            }
        }
    }

    @Override // android.hardware.display.DisplayManager.DisplayListener
    public void onDisplayAdded(int displayId) {
    }

    @Override // android.hardware.display.DisplayManager.DisplayListener
    public void onDisplayRemoved(int displayId) {
    }

    @Override // android.hardware.display.DisplayManager.DisplayListener
    public void onDisplayChanged(int displayId) {
        final int screenState;
        if (displayId == 0) {
            if (this.mDefaultDisplay == null) {
                this.mDefaultDisplay = this.mDisplayManager.getDisplay(displayId);
            }
            if (this.mDefaultDisplay != null && (screenState = this.mDefaultDisplay.getState()) != DeviceUtils.getScreenState()) {
                DeviceUtils.setScreenState(screenState);
                if (this.mPolicyManager != null) {
                    BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(13);
                    if (basePolicy instanceof SVPPolicy) {
                        final SVPPolicy svpPolicy = (SVPPolicy) basePolicy;
                        svpPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda83
                            @Override // java.lang.Runnable
                            public final void run() {
                                svpPolicy.onScreenChanged(screenState);
                            }
                        });
                    }
                    BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(19);
                    if (basePolicy2 instanceof PreStartAppPolicy) {
                        final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy2;
                        preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda84
                            @Override // java.lang.Runnable
                            public final void run() {
                                preStartAppPolicy.notifyScreenState(screenState);
                            }
                        });
                    }
                    BasePolicy basePolicy3 = this.mPolicyManager.getBasePolicy(17);
                    if (basePolicy3 instanceof DexoptOptimizerPolicy) {
                        final DexoptOptimizerPolicy dexoptOptimizerPolicy = (DexoptOptimizerPolicy) basePolicy3;
                        dexoptOptimizerPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda85
                            @Override // java.lang.Runnable
                            public final void run() {
                                dexoptOptimizerPolicy.notifyScreenState(screenState);
                            }
                        });
                    }
                    BasePolicy basePolicy4 = this.mPolicyManager.getBasePolicy(16);
                    if (basePolicy4 instanceof BootUpPolicy) {
                        final BootUpPolicy bootUpPolicy = (BootUpPolicy) basePolicy4;
                        bootUpPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda86
                            @Override // java.lang.Runnable
                            public final void run() {
                                bootUpPolicy.noteScreenState(screenState);
                            }
                        });
                    }
                    BasePolicy basePolicy5 = this.mPolicyManager.getBasePolicy(8);
                    if (basePolicy5 instanceof Dex2oatPolicy) {
                        final Dex2oatPolicy dex2oatPolicy = (Dex2oatPolicy) basePolicy5;
                        dex2oatPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda87
                            @Override // java.lang.Runnable
                            public final void run() {
                                dex2oatPolicy.notifyScreenState(screenState);
                            }
                        });
                    }
                    BasePolicy basePolicy6 = this.mPolicyManager.getBasePolicy(5);
                    if (basePolicy6 instanceof AODPolicy) {
                        final AODPolicy aodPolicy = (AODPolicy) basePolicy6;
                        aodPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda88
                            @Override // java.lang.Runnable
                            public final void run() {
                                aodPolicy.notifyScreenChange(screenState);
                            }
                        });
                    }
                }
                if (this.mSceneManager != null) {
                    BaseScene baseScene = this.mSceneManager.getBaseScene(14);
                    if (baseScene instanceof CompileScene) {
                        final CompileScene compileScene = (CompileScene) baseScene;
                        compileScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda89
                            @Override // java.lang.Runnable
                            public final void run() {
                                compileScene.notifyScreenState(screenState);
                            }
                        });
                    }
                    BaseScene baseScene2 = this.mSceneManager.getBaseScene(10);
                    if (baseScene2 instanceof BluetoothScene) {
                        final BluetoothScene bluetoothScene = (BluetoothScene) baseScene2;
                        bluetoothScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda90
                            @Override // java.lang.Runnable
                            public final void run() {
                                bluetoothScene.notifyScreenState(screenState);
                            }
                        });
                    }
                }
            }
        }
    }

    public void notifyStartAnimation(final String processName, final int uid, final int pid, final String reason, final boolean start, boolean fromApp) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(3);
            if (baseScene instanceof AnimationScene) {
                final AnimationScene animationScene = (AnimationScene) baseScene;
                animationScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda64
                    @Override // java.lang.Runnable
                    public final void run() {
                        animationScene.notifyStartAnimation(processName, uid, pid, reason, start);
                    }
                });
            }
        }
        if (!start) {
            SceneStateManager.setExitAppStatue(false);
        }
    }

    public void notifyDragDropAnimation(final int pid, final boolean start) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(14);
            if (basePolicy instanceof CGroupPolicy) {
                final CGroupPolicy cgroupPolicy = (CGroupPolicy) basePolicy;
                cgroupPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda9
                    @Override // java.lang.Runnable
                    public final void run() {
                        cgroupPolicy.notifyDragDropAnimation(pid, start);
                    }
                });
            }
        }
    }

    public void notifyOCRRuntime(final String processName, final boolean start, final int callingPid, final String callingPkg) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(14);
            if (basePolicy instanceof CGroupPolicy) {
                final CGroupPolicy cgroupPolicy = (CGroupPolicy) basePolicy;
                cgroupPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda71
                    @Override // java.lang.Runnable
                    public final void run() {
                        cgroupPolicy.notifyOCRRuntime(processName, start, callingPid, callingPkg);
                    }
                });
            }
        }
    }

    public void notifySmartWindowStatus(final int pid, final int uid, final int windowMode, final int windowType, final String processName, final boolean started, final boolean visible) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(5);
            if (baseScene instanceof SmartWindowScene) {
                final SmartWindowScene smartWindowScene = (SmartWindowScene) baseScene;
                smartWindowScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda29
                    @Override // java.lang.Runnable
                    public final void run() {
                        smartWindowScene.notifySmartWindowStatus(pid, uid, windowMode, windowType, processName, started, visible);
                    }
                });
            }
        }
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(28);
            if (basePolicy instanceof AppBigDataPolicy) {
                final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy;
                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda30
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy.notifySmartWindowStatus(pid, uid, windowMode, windowType, processName, started, visible);
                    }
                });
            }
        }
    }

    public void notifySmartWindowStatus(ActivityRecord r, int windowMode, boolean started, boolean visible) {
        if (r != null && r.info.applicationInfo != null) {
            int pid = r.app != null ? r.app.getPid() : 0;
            notifySmartWindowStatus(pid, r.info.applicationInfo.uid, windowMode, 0, r.info.applicationInfo.processName, started, visible);
        }
    }

    public void notifyInputMethodStatus(final String packageName, final int uid, final boolean isConnected, final boolean showing, final int reason) {
        if (this.mSceneManager != null) {
            final int stateId = reason < 0 ? 0 : 1;
            BaseScene baseScene = this.mSceneManager.getBaseScene(17);
            if (baseScene instanceof InputMethodScene) {
                final InputMethodScene inputMethodScene = (InputMethodScene) baseScene;
                inputMethodScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda69
                    @Override // java.lang.Runnable
                    public final void run() {
                        inputMethodScene.notifySceneState(stateId, packageName, uid, isConnected, showing, reason);
                    }
                });
            }
        }
    }

    public void notifyScrollStatus(final int status, final int timeout, boolean fromApp) {
        if (this.mSceneManager != null) {
            if (fromApp && Binder.getCallingPid() != SceneStateManager.getFocusAppPid()) {
                return;
            }
            BaseScene baseScene = this.mSceneManager.getBaseScene(2);
            if (baseScene instanceof ScrollScene) {
                final ScrollScene scrollScene = (ScrollScene) baseScene;
                scrollScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda142
                    @Override // java.lang.Runnable
                    public final void run() {
                        scrollScene.handleScrollStatus(status, timeout);
                    }
                });
            }
        }
        if (this.mTouchDownPreloadApp != null && status == 2) {
            this.mTouchDownPreloadApp = null;
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(19);
            if (basePolicy instanceof PreStartAppPolicy) {
                final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy;
                Objects.requireNonNull(preStartAppPolicy);
                preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda143
                    @Override // java.lang.Runnable
                    public final void run() {
                        preStartAppPolicy.notifyScoll();
                    }
                });
            }
        }
    }

    public void notifyStartHomeActivity() {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(8);
            if (baseScene instanceof CameraScene) {
                final CameraScene cameraScene = (CameraScene) baseScene;
                Objects.requireNonNull(cameraScene);
                cameraScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda91
                    @Override // java.lang.Runnable
                    public final void run() {
                        cameraScene.notifyStartHomeActivity();
                    }
                });
            }
        }
        SceneStateManager.setExitAppStatue(true);
    }

    public void notifyRecentAnimationClose() {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(19);
            if (basePolicy instanceof PreStartAppPolicy) {
                final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy;
                Objects.requireNonNull(preStartAppPolicy);
                preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        preStartAppPolicy.notifyStartHomeActivity();
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(15);
            if (basePolicy2 instanceof IoPreloadPolicy) {
                final IoPreloadPolicy ioPreloadPolicy = (IoPreloadPolicy) basePolicy2;
                Objects.requireNonNull(ioPreloadPolicy);
                ioPreloadPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        ioPreloadPolicy.notifyStartHomeActivity();
                    }
                });
            }
        }
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(23);
            if (baseScene instanceof NewActivityStartScene) {
                final NewActivityStartScene newActivityStartScene = (NewActivityStartScene) baseScene;
                Objects.requireNonNull(newActivityStartScene);
                newActivityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        newActivityStartScene.notifyRecentAnimationClose();
                    }
                });
            }
            BaseScene baseScene2 = this.mSceneManager.getBaseScene(25);
            if (baseScene2 instanceof AppStartInterruptScene) {
                final AppStartInterruptScene appStartInterruptScene = (AppStartInterruptScene) baseScene2;
                Objects.requireNonNull(appStartInterruptScene);
                appStartInterruptScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda5
                    @Override // java.lang.Runnable
                    public final void run() {
                        appStartInterruptScene.notifyStartHome();
                    }
                });
            }
        }
    }

    public void notifyStartAnimationToHomeActivity(final boolean begin) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(14);
            if (basePolicy instanceof CGroupPolicy) {
                final CGroupPolicy cgroupPolicy = (CGroupPolicy) basePolicy;
                cgroupPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda68
                    @Override // java.lang.Runnable
                    public final void run() {
                        cgroupPolicy.startAnimationToHomeActivity(begin);
                    }
                });
            }
        }
    }

    public void notifyAddStartingWindow(final boolean start) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(3);
            if (baseScene instanceof AnimationScene) {
                final AnimationScene animationScene = (AnimationScene) baseScene;
                animationScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda74
                    @Override // java.lang.Runnable
                    public final void run() {
                        animationScene.notifyAddStartingWindow(start);
                    }
                });
            }
        }
    }

    public void notifyDisplaySize(int width, int height, boolean rotated) {
        DeviceUtils.setDisplayState(width, height, rotated);
    }

    public void notifyMotionEvent(final MotionEvent ev) {
        if (this.mPolicyManager != null && ev != null) {
            if (ev.getAction() == 0 || ev.getAction() == 1 || ev.getAction() == 3) {
                SceneStateManager.setMotionEvent(ev);
                BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(8);
                if (basePolicy instanceof Dex2oatPolicy) {
                    final Dex2oatPolicy dex2oatPolicy = (Dex2oatPolicy) basePolicy;
                    dex2oatPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda92
                        @Override // java.lang.Runnable
                        public final void run() {
                            dex2oatPolicy.notifyInputEvent(ev);
                        }
                    });
                }
            }
            if (ev.getAction() == 1) {
                BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(28);
                if (basePolicy2 instanceof AppBigDataPolicy) {
                    final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy2;
                    appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda93
                        @Override // java.lang.Runnable
                        public final void run() {
                            appBigDataPolicy.notifyMotionEvent(ev);
                        }
                    });
                }
                BasePolicy basePolicy3 = this.mPolicyManager.getBasePolicy(22);
                if (basePolicy3 instanceof AppBoostPolicy) {
                    final AppBoostPolicy appBoostPolicy = (AppBoostPolicy) basePolicy3;
                    Objects.requireNonNull(appBoostPolicy);
                    appBoostPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda94
                        @Override // java.lang.Runnable
                        public final void run() {
                            appBoostPolicy.onActivityClickBoost();
                        }
                    });
                }
            }
            if (ev.getAction() == 1 || ev.getAction() == 0) {
                BasePolicy basePolicy4 = this.mPolicyManager.getBasePolicy(33);
                if (basePolicy4 instanceof ConsecutiveFramePolicy) {
                    final ConsecutiveFramePolicy consecutiveFramePolicy = (ConsecutiveFramePolicy) basePolicy4;
                    consecutiveFramePolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda95
                        @Override // java.lang.Runnable
                        public final void run() {
                            consecutiveFramePolicy.notifyMotionEvent(ev);
                        }
                    });
                }
            }
        }
    }

    public void notifyFaceTimeState(final int state) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(19);
            if (baseScene instanceof VideoCallScene) {
                final VideoCallScene videoCallScene = (VideoCallScene) baseScene;
                videoCallScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda80
                    @Override // java.lang.Runnable
                    public final void run() {
                        videoCallScene.notifyFaceTimeState(state);
                    }
                });
            }
        }
    }

    public void notifyVideoCallState(final int state) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(19);
            if (baseScene instanceof VideoCallScene) {
                final VideoCallScene videoCallScene = (VideoCallScene) baseScene;
                videoCallScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda44
                    @Override // java.lang.Runnable
                    public final void run() {
                        videoCallScene.notifyVideoCallState(state);
                    }
                });
            }
        }
    }

    public void notifyActivityResumed(final int displayId, String launchedFromPackage, int launchedFromUid, int launchedFromPid, final String pkgName, final int uid, final int pid, String processName, final String name, final ActivityRecord r) {
        final int finalPid;
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(1);
            if (baseScene instanceof ActivityStartScene) {
                final ActivityStartScene activityStartScene = (ActivityStartScene) baseScene;
                activityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda122
                    @Override // java.lang.Runnable
                    public final void run() {
                        activityStartScene.onActivityResumed(displayId, pkgName, uid, name, r);
                    }
                });
            }
            BaseScene baseScene2 = this.mSceneManager.getBaseScene(23);
            if (baseScene2 instanceof NewActivityStartScene) {
                final NewActivityStartScene newActivityStartScene = (NewActivityStartScene) baseScene2;
                newActivityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda123
                    @Override // java.lang.Runnable
                    public final void run() {
                        newActivityStartScene.activityResume(uid, pid, pkgName, name);
                    }
                });
            }
        }
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(8);
            if (basePolicy instanceof Dex2oatPolicy) {
                final Dex2oatPolicy dex2oatPolicy = (Dex2oatPolicy) basePolicy;
                dex2oatPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda124
                    @Override // java.lang.Runnable
                    public final void run() {
                        dex2oatPolicy.notifyTopAppChangeIfNeed(pkgName);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(28);
            if (!(basePolicy2 instanceof AppBigDataPolicy)) {
                finalPid = pid;
            } else {
                final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy2;
                finalPid = pid;
                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda125
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy.onActivityResumed(displayId, pkgName, uid, name, r);
                    }
                });
            }
            BasePolicy basePolicy3 = this.mPolicyManager.getBasePolicy(19);
            if (basePolicy3 instanceof PreStartAppPolicy) {
                final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy3;
                preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda126
                    @Override // java.lang.Runnable
                    public final void run() {
                        preStartAppPolicy.notifyActivityResume(finalPid, pkgName);
                    }
                });
            }
        }
    }

    public void notifyActivityPaused(boolean begin) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(10);
            if (basePolicy instanceof CPUAffinityPolicy) {
                CPUAffinityPolicy cpuAffinityPolicy = (CPUAffinityPolicy) basePolicy;
                cpuAffinityPolicy.setAffinityAndRTInStartInner(Process.myTid(), begin);
            }
        }
    }

    public void notifyExecService(final int pid, final boolean execFg, final ProcessRecord processRecord, final boolean begin) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(9);
            if (basePolicy instanceof ANRPolicy) {
                final ANRPolicy anrPolicy = (ANRPolicy) basePolicy;
                anrPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda153
                    @Override // java.lang.Runnable
                    public final void run() {
                        anrPolicy.onExecService(pid, execFg, processRecord, begin);
                    }
                });
            }
        }
    }

    public void notifyReceiveBroadcast(final int pid, final boolean fg, final ProcessRecord processRecord, final boolean begin) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(9);
            if (basePolicy instanceof ANRPolicy) {
                final ANRPolicy anrPolicy = (ANRPolicy) basePolicy;
                anrPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda150
                    @Override // java.lang.Runnable
                    public final void run() {
                        anrPolicy.onReceiveBroadcast(pid, fg, processRecord, begin);
                    }
                });
            }
        }
    }

    public void notifyMonitorInput(final int pid, final String name, final boolean begin) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(9);
            if (basePolicy instanceof ANRPolicy) {
                final ANRPolicy anrPolicy = (ANRPolicy) basePolicy;
                anrPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda56
                    @Override // java.lang.Runnable
                    public final void run() {
                        anrPolicy.onMonitorInput(pid, name, begin);
                    }
                });
            }
        }
    }

    public void notifyProcessActive(ProcessRecord app) {
        if (this.mPolicyManager != null && app != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(2);
            if (basePolicy instanceof DelayGCPolicy) {
                final DelayGCPolicy delayGCPolicy = (DelayGCPolicy) basePolicy;
                final String finalProcessName = app.processName;
                final int finalPid = app.getPid();
                final int finalUid = app.uid;
                delayGCPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda45
                    @Override // java.lang.Runnable
                    public final void run() {
                        delayGCPolicy.notifyProcessActive(finalProcessName, finalPid, finalUid);
                    }
                });
            }
        }
    }

    public void notifyDownLoadState(final int uid, final boolean isDownload) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(4);
            if (basePolicy instanceof StateToRMSPolicy) {
                final StateToRMSPolicy stateToRMSPolicy = (StateToRMSPolicy) basePolicy;
                stateToRMSPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda138
                    @Override // java.lang.Runnable
                    public final void run() {
                        stateToRMSPolicy.notifyDownLoadState(uid, isDownload);
                    }
                });
            }
        }
    }

    public void notifyEasyShareState(final boolean pause) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(4);
            if (basePolicy instanceof StateToRMSPolicy) {
                final StateToRMSPolicy stateToRMSPolicy = (StateToRMSPolicy) basePolicy;
                stateToRMSPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda110
                    @Override // java.lang.Runnable
                    public final void run() {
                        stateToRMSPolicy.notifyEasyShareState(pause);
                    }
                });
            }
            if (pause) {
                BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(17);
                if (basePolicy2 instanceof DexoptOptimizerPolicy) {
                    final DexoptOptimizerPolicy dexoptOptimizerPolicy = (DexoptOptimizerPolicy) basePolicy2;
                    Objects.requireNonNull(dexoptOptimizerPolicy);
                    dexoptOptimizerPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda111
                        @Override // java.lang.Runnable
                        public final void run() {
                            dexoptOptimizerPolicy.notifyEasySharing();
                        }
                    });
                }
            }
        }
    }

    public void notifyExitContinueStart() {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(4);
            if (basePolicy instanceof StateToRMSPolicy) {
                final StateToRMSPolicy stateToRMSPolicy = (StateToRMSPolicy) basePolicy;
                Objects.requireNonNull(stateToRMSPolicy);
                stateToRMSPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda21
                    @Override // java.lang.Runnable
                    public final void run() {
                        stateToRMSPolicy.notifyExitContinueStart();
                    }
                });
            }
        }
    }

    public void showWindow(final int pid, final boolean show, final String pkgName) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(4);
            if (basePolicy instanceof StateToRMSPolicy) {
                final StateToRMSPolicy stateToRMSPolicy = (StateToRMSPolicy) basePolicy;
                stateToRMSPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda148
                    @Override // java.lang.Runnable
                    public final void run() {
                        stateToRMSPolicy.showWindow(pid, show);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(20);
            if (basePolicy2 instanceof StateToGameWatchPolicy) {
                final StateToGameWatchPolicy stateToGameWatchPolicy = (StateToGameWatchPolicy) basePolicy2;
                if (VspaConfigs.isWindowShowNotify(pkgName)) {
                    stateToGameWatchPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda149
                        @Override // java.lang.Runnable
                        public final void run() {
                            stateToGameWatchPolicy.distributeSceneToGameWatch(22, show, pid, pkgName);
                        }
                    });
                }
            }
        }
    }

    public void reportAppNeedDexOpt(final String pkgName, final boolean isPrior) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(17);
            if (basePolicy instanceof DexoptOptimizerPolicy) {
                final DexoptOptimizerPolicy dexoptOptimizerPolicy = (DexoptOptimizerPolicy) basePolicy;
                dexoptOptimizerPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda82
                    @Override // java.lang.Runnable
                    public final void run() {
                        dexoptOptimizerPolicy.reportAppNeedDexOpt(pkgName, isPrior);
                    }
                });
            }
        }
    }

    public void setConfig(final Bundle data) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(26);
            if (basePolicy instanceof SlidePolicy) {
                final SlidePolicy slidePolicy = (SlidePolicy) basePolicy;
                slidePolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda31
                    @Override // java.lang.Runnable
                    public final void run() {
                        slidePolicy.initConfig(data);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(33);
            if (basePolicy2 instanceof ConsecutiveFramePolicy) {
                final ConsecutiveFramePolicy consecutiveFramePolicy = (ConsecutiveFramePolicy) basePolicy2;
                consecutiveFramePolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda32
                    @Override // java.lang.Runnable
                    public final void run() {
                        consecutiveFramePolicy.initConfig(data);
                    }
                });
            }
        }
    }

    public void reportAppNotCompiled(final String packageName) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(17);
            if (basePolicy instanceof DexoptOptimizerPolicy) {
                final DexoptOptimizerPolicy dexoptOptimizerPolicy = (DexoptOptimizerPolicy) basePolicy;
                dexoptOptimizerPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda137
                    @Override // java.lang.Runnable
                    public final void run() {
                        dexoptOptimizerPolicy.reportAppNotCompiled(packageName);
                    }
                });
            }
        }
    }

    public boolean isAppEasyShareNotCompiled(String packageName) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(17);
            if (basePolicy instanceof DexoptOptimizerPolicy) {
                DexoptOptimizerPolicy dexoptOptimizerPolicy = (DexoptOptimizerPolicy) basePolicy;
                return dexoptOptimizerPolicy.isAppEasyShareNotCompiled(packageName);
            }
            return false;
        }
        return false;
    }

    public void notifySmartWindowTransitionAnim(final boolean begin, final int tid, final int windowMode, final int qosLevel) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(1);
            if (basePolicy instanceof QoSPolicy) {
                final QoSPolicy qosPolicy = (QoSPolicy) basePolicy;
                qosPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda121
                    @Override // java.lang.Runnable
                    public final void run() {
                        qosPolicy.setSmartWindowAnimQoS(begin, tid, windowMode, qosLevel);
                    }
                });
            }
        }
    }

    public void reportAppTransitionInfo(final String pkg, final boolean isSystemApp, final int uid, final int type, String activityName, int compileReason, final int compileFilter, int transitionDelayMs, int startingWindowDelayMs, int bindApplicationDelayMs, int windowsDrawnDelayMs) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(17);
            if (basePolicy instanceof DexoptOptimizerPolicy) {
                final DexoptOptimizerPolicy dexoptOptimizerPolicy = (DexoptOptimizerPolicy) basePolicy;
                dexoptOptimizerPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda65
                    @Override // java.lang.Runnable
                    public final void run() {
                        dexoptOptimizerPolicy.addAppLaunchInf(pkg, uid, type, compileFilter, isSystemApp);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(28);
            if (basePolicy2 instanceof AppBigDataPolicy) {
                final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy2;
                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda66
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy.notifyStartDexCompileFilter(pkg, uid, compileFilter);
                    }
                });
            }
        }
    }

    public void setQoSTestEnable(boolean enable) {
        if (this.mQoSTestManager != null) {
            this.mQoSTestManager.setQoSTestEnable(enable);
        }
    }

    public void notifyTouchAppFromLauncher(final boolean begin, final int appUid, final String packageName, int type, long time, final long animStartTime, final long animEndTime, final float realAnimDurationMS, final float expectedAnimDurationMS, final float maxFrameIntervalMS, final boolean isSwitchFRate, final int animType, final int animScene) {
        if (type == -1) {
            if (this.mPolicyManager != null) {
                BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(22);
                if (basePolicy instanceof AppBoostPolicy) {
                    final AppBoostPolicy appBoostPolicy = (AppBoostPolicy) basePolicy;
                    appBoostPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda34
                        @Override // java.lang.Runnable
                        public final void run() {
                            appBoostPolicy.onLauncherTouchIcon(begin);
                        }
                    });
                }
                BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(19);
                if (basePolicy2 instanceof PreStartAppPolicy) {
                    final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy2;
                    if (preStartAppPolicy.isInTopNList(packageName)) {
                        this.mTouchDownPreloadApp = packageName;
                        final int finalUserId = UserHandle.getUserId(appUid);
                        preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda35
                            @Override // java.lang.Runnable
                            public final void run() {
                                preStartAppPolicy.notifyPreStartApp(finalUserId, packageName, 0);
                            }
                        });
                        BasePolicy basePolicy3 = this.mPolicyManager.getBasePolicy(28);
                        if (basePolicy3 instanceof AppBigDataPolicy) {
                            final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy3;
                            final long currentTime = System.currentTimeMillis();
                            appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda36
                                @Override // java.lang.Runnable
                                public final void run() {
                                    appBigDataPolicy.notifyAppStartTime(packageName, AppBigDataPolicy.LAUNCH_DOWN_TIME, currentTime, appUid);
                                }
                            });
                            if (TextUtils.equals(packageName, this.mTouchDownPreloadApp)) {
                                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda37
                                    @Override // java.lang.Runnable
                                    public final void run() {
                                        appBigDataPolicy.notifyPreStartAppTime(finalUserId, packageName, 0);
                                    }
                                });
                            }
                        }
                    }
                }
            }
            if (this.mSceneManager != null) {
                BaseScene baseScene = this.mSceneManager.getBaseScene(25);
                if (baseScene instanceof AppStartInterruptScene) {
                    final AppStartInterruptScene appStartInterruptScene = (AppStartInterruptScene) baseScene;
                    Objects.requireNonNull(appStartInterruptScene);
                    appStartInterruptScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda38
                        @Override // java.lang.Runnable
                        public final void run() {
                            appStartInterruptScene.notifyDownEvent();
                        }
                    });
                    return;
                }
                return;
            }
            return;
        }
        if (type == 0) {
            if (this.mPolicyManager != null) {
                BasePolicy basePolicy4 = this.mPolicyManager.getBasePolicy(22);
                if (basePolicy4 instanceof AppBoostPolicy) {
                    final AppBoostPolicy appBoostPolicy2 = (AppBoostPolicy) basePolicy4;
                    appBoostPolicy2.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda39
                        @Override // java.lang.Runnable
                        public final void run() {
                            appBoostPolicy2.onLauncherTouchIcon(begin);
                        }
                    });
                }
                BasePolicy basePolicy5 = this.mPolicyManager.getBasePolicy(28);
                if (basePolicy5 instanceof AppBigDataPolicy) {
                    final AppBigDataPolicy appBigDataPolicy2 = (AppBigDataPolicy) basePolicy5;
                    final long currentTime2 = System.currentTimeMillis();
                    appBigDataPolicy2.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda40
                        @Override // java.lang.Runnable
                        public final void run() {
                            appBigDataPolicy2.notifyAppStartTime(packageName, AppBigDataPolicy.LAUNCH_UP_TIME, currentTime2, appUid);
                        }
                    });
                }
            }
            if (this.mSceneManager != null && appUid >= 1000 && !TextUtils.isEmpty(packageName)) {
                ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(appUid, packageName);
                final boolean coldStart = processInfo == null || processInfo.mPid <= 0 || !processInfo.hasShownUi();
                BaseScene baseScene2 = this.mSceneManager.getBaseScene(23);
                if (baseScene2 instanceof NewActivityStartScene) {
                    final NewActivityStartScene newActivityStartScene = (NewActivityStartScene) baseScene2;
                    newActivityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda41
                        @Override // java.lang.Runnable
                        public final void run() {
                            newActivityStartScene.startFromLauncher(appUid, packageName, coldStart);
                        }
                    });
                }
            }
            if (this.mQoSTestManager != null) {
                this.mQoSTestManager.notifyAppStartP0Start();
                return;
            }
            return;
        }
        if (type == 1) {
            VSlog.d(TAG, "notifyTouchAppFromLauncher: WIN_ANIM_FIRST_FRAME");
            if (this.mQoSTestManager != null) {
                this.mQoSTestManager.notifyAppStartP0End();
                return;
            }
            return;
        }
        if (type == 2) {
            BasePolicy basePolicy6 = this.mPolicyManager.getBasePolicy(28);
            if (basePolicy6 instanceof AppBigDataPolicy) {
                final AppBigDataPolicy appBigDataPolicy3 = (AppBigDataPolicy) basePolicy6;
                appBigDataPolicy3.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda42
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy3.notifyLauncherParameter(animStartTime, animEndTime, realAnimDurationMS, expectedAnimDurationMS, maxFrameIntervalMS, isSwitchFRate, animType, animScene);
                    }
                });
            }
        }
    }

    public void onCameraScene(final boolean begin, final int uid, final int pid, final String pkgName, final int actionType, final String actionReason) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(8);
            if (baseScene instanceof CameraScene) {
                final CameraScene cameraScene = (CameraScene) baseScene;
                cameraScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda47
                    @Override // java.lang.Runnable
                    public final void run() {
                        cameraScene.onCameraStateChange(begin, uid, pid, pkgName, actionType, actionReason);
                    }
                });
            }
        }
    }

    public void setQoSForCamera(final boolean begin, final Bundle qosLists) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(1);
            if (basePolicy instanceof QoSPolicy) {
                final QoSPolicy qosPolicy = (QoSPolicy) basePolicy;
                qosPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda96
                    @Override // java.lang.Runnable
                    public final void run() {
                        qosPolicy.setQoSForCamera(begin, qosLists);
                    }
                });
            }
        }
    }

    public void setFreezeForCamera(final boolean begin, final int timeout, final String reason) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(12);
            if (basePolicy instanceof FreezerPolicy) {
                final FreezerPolicy freezerPolicy = (FreezerPolicy) basePolicy;
                freezerPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda26
                    @Override // java.lang.Runnable
                    public final void run() {
                        freezerPolicy.setFreezeForCamera(begin, timeout, reason);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(14);
            if (basePolicy2 instanceof CGroupPolicy) {
                final CGroupPolicy cgroupPolicy = (CGroupPolicy) basePolicy2;
                cgroupPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda27
                    @Override // java.lang.Runnable
                    public final void run() {
                        cgroupPolicy.notifySetGalleryGroup(begin);
                    }
                });
            }
        }
    }

    public void notifyHiBoardTop(final boolean begin, final int hiBoardPid) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(1);
            if (basePolicy instanceof QoSPolicy) {
                final QoSPolicy qosPolicy = (QoSPolicy) basePolicy;
                qosPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda48
                    @Override // java.lang.Runnable
                    public final void run() {
                        qosPolicy.setQoSForHiboard(begin, hiBoardPid);
                    }
                });
            }
        }
    }

    public void notifyConsecutiveFrame(boolean start) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(33);
            if (basePolicy instanceof ConsecutiveFramePolicy) {
                ConsecutiveFramePolicy consecutiveFramePolicy = (ConsecutiveFramePolicy) basePolicy;
                consecutiveFramePolicy.notifyConsecutiveFrame(start);
            }
        }
    }

    public Bundle notifyAppSlide(int uid, int pid, String packageName, String processName, String activityName, String viewRootTitle, String viewName, final boolean start, boolean hardwareAccelerated, int renderThreadTid) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(26);
            if (basePolicy instanceof SlidePolicy) {
                SlidePolicy slidePolicy = (SlidePolicy) basePolicy;
                BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(33);
                if (basePolicy2 instanceof ConsecutiveFramePolicy) {
                    final ConsecutiveFramePolicy consecutiveFramePolicy = (ConsecutiveFramePolicy) basePolicy2;
                    consecutiveFramePolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda72
                        @Override // java.lang.Runnable
                        public final void run() {
                            consecutiveFramePolicy.notifySlideStatusToConsecutiveFrame(start);
                        }
                    });
                }
                return slidePolicy.notifyAppSlide(uid, pid, packageName, processName, activityName, viewRootTitle, viewName, start, hardwareAccelerated, renderThreadTid);
            }
            return null;
        }
        return null;
    }

    public void onSlideUpScene(final boolean begin, final int callingUid, final int callingPid, final int routeId, final int actionId, final String target) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(22);
            if (basePolicy instanceof AppBoostPolicy) {
                final AppBoostPolicy appBoostPolicy = (AppBoostPolicy) basePolicy;
                appBoostPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda97
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBoostPolicy.onSlideUpSceneBoost(begin, callingUid, callingPid, routeId, actionId, target);
                    }
                });
            }
            BasePolicy basePolicy2 = this.mPolicyManager.getBasePolicy(25);
            if (basePolicy2 instanceof UIFirstPolicy) {
                final UIFirstPolicy uiFirstPolicy = (UIFirstPolicy) basePolicy2;
                uiFirstPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda98
                    @Override // java.lang.Runnable
                    public final void run() {
                        uiFirstPolicy.onSlideUpSceneBoost(routeId, actionId, target);
                    }
                });
            }
        }
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(23);
            if (baseScene instanceof NewActivityStartScene) {
                final NewActivityStartScene newActivityStartScene = (NewActivityStartScene) baseScene;
                newActivityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda99
                    @Override // java.lang.Runnable
                    public final void run() {
                        newActivityStartScene.onSlideUpScene(routeId, target);
                    }
                });
            }
        }
    }

    public void onLauncherIconAnimation(final boolean begin, final int callingUid, final int callingPid, final boolean isStartApp, final int appUid, final String appPkgName) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(22);
            if (basePolicy instanceof AppBoostPolicy) {
                final AppBoostPolicy appBoostPolicy = (AppBoostPolicy) basePolicy;
                appBoostPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda78
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBoostPolicy.onLauncherIconAnimationBoost(begin, callingUid, callingPid, isStartApp, appUid, appPkgName);
                    }
                });
            }
        }
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(23);
            if (baseScene instanceof NewActivityStartScene) {
                final NewActivityStartScene newActivityStartScene = (NewActivityStartScene) baseScene;
                newActivityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda79
                    @Override // java.lang.Runnable
                    public final void run() {
                        newActivityStartScene.onLauncherIconAnimation(begin, isStartApp);
                    }
                });
            }
        }
    }

    public void onStartAppFromRecentTasks(final boolean begin, final int callingUid, final int callingPid, final int appUid, final String appPkgName) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(22);
            if (basePolicy instanceof AppBoostPolicy) {
                final AppBoostPolicy appBoostPolicy = (AppBoostPolicy) basePolicy;
                appBoostPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda119
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBoostPolicy.onStartAppFromRecentTasksBoost(begin, callingUid, callingPid, appUid, appPkgName);
                    }
                });
            }
        }
        if (this.mSceneManager != null) {
            if (begin && appUid >= 1000 && !TextUtils.isEmpty(appPkgName)) {
                ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(appUid, appPkgName);
                final boolean coldStart = processInfo == null || processInfo.mPid <= 0 || !processInfo.hasShownUi();
                BaseScene baseScene = this.mSceneManager.getBaseScene(23);
                if (baseScene instanceof NewActivityStartScene) {
                    final NewActivityStartScene newActivityStartScene = (NewActivityStartScene) baseScene;
                    newActivityStartScene.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda120
                        @Override // java.lang.Runnable
                        public final void run() {
                            newActivityStartScene.startFromRecentTasks(appUid, appPkgName, coldStart);
                        }
                    });
                }
            }
        }
    }

    public void notifyUIFirstMessageScene(final boolean begin, final int eventId, final int callingUid, final int callingPid, final int appPid, final String appPkgName, final int appTid, final int type, final long time) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(25);
            if (basePolicy instanceof UIFirstPolicy) {
                final UIFirstPolicy uiFirstPolicy = (UIFirstPolicy) basePolicy;
                uiFirstPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda43
                    @Override // java.lang.Runnable
                    public final void run() {
                        uiFirstPolicy.onUiFirstMessageScene(begin, eventId, callingUid, callingPid, appPid, appPkgName, appTid, type, time);
                    }
                });
            }
        }
    }

    public String[] getLastHistoryAppRecord(int userId, String pkgName) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(19);
            if (basePolicy instanceof PreStartAppPolicy) {
                PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy;
                return preStartAppPolicy.getLastHistoryAppRecord(userId, pkgName);
            }
        }
        return new String[0];
    }

    public boolean isInputBoostEnable(int uid, int pid, String packageName, String className) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(26);
            if (basePolicy instanceof SlidePolicy) {
                SlidePolicy slidePolicy = (SlidePolicy) basePolicy;
                return slidePolicy.isInputBoostEnable(uid, pid, packageName, className);
            }
            return false;
        }
        return false;
    }

    public Bundle setThreadRT(final boolean set, final int type, final int timeout, final int pid, final int tid) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(10);
            if (basePolicy instanceof CPUAffinityPolicy) {
                final CPUAffinityPolicy cpuAffinityPolicy = (CPUAffinityPolicy) basePolicy;
                cpuAffinityPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda77
                    @Override // java.lang.Runnable
                    public final void run() {
                        cpuAffinityPolicy.setThreadRT(set, type, timeout, pid, tid);
                    }
                });
                return null;
            }
            return null;
        }
        return null;
    }

    public boolean isAppInFreeform(String processName, int uid) {
        if (this.mSceneManager != null) {
            BaseScene baseScene = this.mSceneManager.getBaseScene(5);
            if (baseScene instanceof SmartWindowScene) {
                SmartWindowScene smartWindowScene = (SmartWindowScene) baseScene;
                return smartWindowScene.isAppInFreeform(processName, uid);
            }
            return false;
        }
        return false;
    }

    public void notifyAppStartTime(final String packageName, final String startTagName, final long time, final int uid) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(28);
            if (basePolicy instanceof AppBigDataPolicy) {
                final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy;
                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda76
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy.notifyAppStartTime(packageName, startTagName, time, uid);
                    }
                });
            }
        }
    }

    public void notifyAppStartParameter(final String packageName, final String startTagName, final int value, final Bundle bundle) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(28);
            if (basePolicy instanceof AppBigDataPolicy) {
                final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy;
                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda81
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy.notifyActivitySwitchParameter(packageName, startTagName, value, bundle);
                    }
                });
            }
        }
    }

    public Bundle notifyAppLaunch(final int callingUid, final int callingPid, final String packageName, final long bindApplicationBegin, final long bindApplicationEnd, final long firstFrameDuration, final long doFrameEnd, boolean begin) {
        int uid;
        int uid2;
        String pkgName;
        QoSManager qoSManager = this;
        if (qoSManager.mPolicyManager != null) {
            if (begin) {
                BasePolicy basePolicy = qoSManager.mPolicyManager.getBasePolicy(19);
                if (basePolicy instanceof PreStartAppPolicy) {
                    final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy;
                    preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda61
                        @Override // java.lang.Runnable
                        public final void run() {
                            preStartAppPolicy.handleBindApplicationEnd(callingUid, callingPid, packageName);
                        }
                    });
                }
            } else {
                BasePolicy basePolicy2 = qoSManager.mPolicyManager.getBasePolicy(28);
                if (!(basePolicy2 instanceof AppBigDataPolicy)) {
                    uid = callingUid;
                    uid2 = 19;
                    pkgName = packageName;
                } else {
                    final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy2;
                    uid = callingUid;
                    uid2 = 19;
                    pkgName = packageName;
                    appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda62
                        @Override // java.lang.Runnable
                        public final void run() {
                            appBigDataPolicy.notifyAppLaunch(callingUid, callingPid, packageName, bindApplicationBegin, bindApplicationEnd, firstFrameDuration, doFrameEnd);
                        }
                    });
                }
                qoSManager = this;
                BasePolicy basePolicy3 = qoSManager.mPolicyManager.getBasePolicy(uid2);
                if (basePolicy3 instanceof PreStartAppPolicy) {
                    final PreStartAppPolicy preStartAppPolicy2 = (PreStartAppPolicy) basePolicy3;
                    final int uid3 = uid;
                    final String pkgName2 = pkgName;
                    preStartAppPolicy2.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda63
                        @Override // java.lang.Runnable
                        public final void run() {
                            preStartAppPolicy2.handleFirstFrameEnd(uid3, callingPid, pkgName2);
                        }
                    });
                }
            }
        }
        if (qoSManager.mQoSTestManager != null && doFrameEnd > 0) {
            qoSManager.mQoSTestManager.notifyAppFirstFrameEnd();
            return null;
        }
        return null;
    }

    public Bundle activitySwitchAnim(final String pkgName, final long beginTime, final long endTime) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(28);
            if (basePolicy instanceof AppBigDataPolicy) {
                final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy;
                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda12
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy.notifyActivitySwitchAnim(pkgName, beginTime, endTime);
                    }
                });
                return null;
            }
            return null;
        }
        return null;
    }

    public Bundle boostThread(final int pid, final int tid, int type, final boolean enable, final boolean isSetSvp, final int svpFunc, final boolean isSetRT, final int rtFunc, final int timeout) {
        VSlog.i(TAG, "boostThread: " + tid + " setsvp:" + isSetSvp + " svpFunc:" + svpFunc + " setrt:" + isSetRT + " callingby:" + Binder.getCallingPid());
        if (type != 1) {
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda20
                @Override // java.lang.Runnable
                public final void run() {
                    QoSUtils.boosThread(pid, tid, enable, isSetSvp, svpFunc, isSetRT, rtFunc, timeout);
                }
            });
            return null;
        }
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(19);
            if (basePolicy instanceof PreStartAppPolicy) {
                final PreStartAppPolicy preStartAppPolicy = (PreStartAppPolicy) basePolicy;
                preStartAppPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda19
                    @Override // java.lang.Runnable
                    public final void run() {
                        preStartAppPolicy.setRenderThreadSVP(tid, svpFunc, isSetSvp);
                    }
                });
            }
            return null;
        }
        return null;
    }

    public void notifyChangeMaxMinPolicy(final int sceneId, final int maxPolicy, final int minPolicy) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(8);
            if (basePolicy instanceof Dex2oatPolicy) {
                final Dex2oatPolicy dex2oatPolicy = (Dex2oatPolicy) basePolicy;
                dex2oatPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda46
                    @Override // java.lang.Runnable
                    public final void run() {
                        dex2oatPolicy.notifyChangeMaxMinPolicy(sceneId, maxPolicy, minPolicy);
                    }
                });
            }
        }
    }

    public void notifyWallpaperChanged(WallpaperInfo info) {
        SceneStateManager.setWallpaper(info);
    }

    public void notifySystemInteraction(int eventId, int type, Bundle params) {
        final long touchDownTime = params.getLong(VBoostEventConstants.BUNDLE_KEY_TOUCH_DOWN_TIME);
        final long touchTriggerTime = params.getLong(VBoostEventConstants.BUNDLE_KEY_TOUCH_TRIGGER_TIME);
        final long touchUpTime = params.getLong(VBoostEventConstants.BUNDLE_KEY_TOUCH_UP_TIME);
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(28);
            if (basePolicy instanceof AppBigDataPolicy) {
                final AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy;
                appBigDataPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda22
                    @Override // java.lang.Runnable
                    public final void run() {
                        appBigDataPolicy.notifyMotionEventFromLauncher(touchDownTime, touchTriggerTime, touchUpTime);
                    }
                });
            }
        }
    }

    public void notifySystemInteractionPara(Bundle params) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(28);
            if (basePolicy instanceof AppBigDataPolicy) {
                AppBigDataPolicy appBigDataPolicy = (AppBigDataPolicy) basePolicy;
                appBigDataPolicy.notifySystemInteractionParaFromApp(params);
            }
        }
    }

    private static class QoSManagerInstance {
        private static final QoSManager INSTANCE = new QoSManager();

        private QoSManagerInstance() {
        }
    }

    public void notifyCgroupStateChange(final int pid, final int group, final int oldGroup, final String reason, final int uid, final String pkgName, final boolean visible) {
        if (this.mPolicyManager != null) {
            BasePolicy basePolicy = this.mPolicyManager.getBasePolicy(31);
            if (basePolicy instanceof UnisocPolicy) {
                final UnisocPolicy unisocPolicy = (UnisocPolicy) basePolicy;
                unisocPolicy.post(new Runnable() { // from class: com.vivo.services.qos.QoSManager$$ExternalSyntheticLambda127
                    @Override // java.lang.Runnable
                    public final void run() {
                        unisocPolicy.setGroup(pid, group, oldGroup, reason, uid, pkgName, visible);
                    }
                });
            }
        }
    }
}
