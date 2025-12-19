package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.text.TextUtils;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.am.frozen.policy.SceneFreezer;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.Task;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.rms.ProcessInfo;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Locale;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ActivityStartScene extends BaseScene {
    private static final String ACTIVITY_SWITCH_SCENE_ENTER_REASON_ACTIVITY_SWITCH = "activity switch";
    private static final String ACTIVITY_SWITCH_SCENE_EXIT_REASON_ACTIVITY_IDLE = "activity idle";
    private static final String ACTIVITY_SWITCH_SCENE_EXIT_REASON_ACTIVITY_SWITCH = "activity switch";
    private static final String ACTIVITY_SWITCH_SCENE_EXIT_REASON_GO_HOME = "go home";
    private static final String ACTIVITY_SWITCH_SCENE_EXIT_REASON_TIMEOUT = "timeout";
    private static final String APP_START_SCENE_EXIT_REASON_ACTIVITY_IDLE = "activity idle";
    private static final String APP_START_SCENE_EXIT_REASON_APP_SWITCH = "app switch";
    private static final String APP_START_SCENE_EXIT_REASON_DELAY_IDLE = "delay from idle timeout";
    private static final String APP_START_SCENE_EXIT_REASON_GO_HOME = "go home";
    private static final String APP_START_SCENE_EXIT_REASON_TIMEOUT = "timeout";
    private static final Object sLock = new Object();
    private boolean bSendContinuousStartScene;
    private boolean mActivityNewCreated;
    private final Runnable mActivitySwitchDelayIdleTimeoutRunnable;
    private final Runnable mActivitySwitchTimeoutRunnable;
    private boolean mActivitySwitching;
    private final Runnable mAppStartDelayIdleTimeoutRunnable;
    private final Runnable mAppStartTimeoutRunnable;
    private int mAppStartType;
    private boolean mAppStarting;
    private String mClassName;
    private int mContinuousStartCount;
    private Task mDefaultDisplayLastFocusedTask;
    private final Runnable mExitContinousStartSceneRunnable;
    private long mLastActivityStartTime;
    private String mLastResumedPkg;
    private int mLastResumedUid;
    private String mLastStartActivity;
    private int mPid;
    private String mPkgName;
    private String mProcessName;
    private int mUid;

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        exitAppStartScene("timeout");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1() {
        exitAppStartScene("delay from idle timeout");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$2() {
        exitActivitySwitchScene("timeout");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$3() {
        exitActivitySwitchScene("delay from idle timeout");
    }

    public ActivityStartScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mAppStarting = false;
        this.mActivitySwitching = false;
        this.mAppStartType = 0;
        this.mPkgName = null;
        this.mProcessName = null;
        this.mUid = -1;
        this.mPid = -1;
        this.mClassName = null;
        this.mActivityNewCreated = false;
        this.mLastStartActivity = null;
        this.mDefaultDisplayLastFocusedTask = null;
        this.mLastResumedPkg = null;
        this.mLastResumedUid = -1;
        this.mLastActivityStartTime = -1L;
        this.mContinuousStartCount = 0;
        this.bSendContinuousStartScene = false;
        this.mAppStartTimeoutRunnable = new Runnable() { // from class: com.vivo.services.qos.scene.list.ActivityStartScene$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        };
        this.mAppStartDelayIdleTimeoutRunnable = new Runnable() { // from class: com.vivo.services.qos.scene.list.ActivityStartScene$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$1();
            }
        };
        this.mActivitySwitchTimeoutRunnable = new Runnable() { // from class: com.vivo.services.qos.scene.list.ActivityStartScene$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$2();
            }
        };
        this.mActivitySwitchDelayIdleTimeoutRunnable = new Runnable() { // from class: com.vivo.services.qos.scene.list.ActivityStartScene$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$3();
            }
        };
        this.mExitContinousStartSceneRunnable = new Runnable() { // from class: com.vivo.services.qos.scene.list.ActivityStartScene$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.exitContinueStartScene();
            }
        };
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    public void onActivityStart(int displayId, String launchedFromPackage, int launchedFromUid, int launchedFromPid, String pkgName, int uid, int pid, ProcessInfo processInfo, String processName, String name, ActivityRecord r) {
        if (displayId != 0 || TextUtils.isEmpty(pkgName) || uid < 1000 || TextUtils.isEmpty(name)) {
            VSlog.i(this.TAG, String.format(Locale.US, "onActivityStart return: [%s, %s, %s, %s, %s]", name, processName, Integer.valueOf(uid), Integer.valueOf(pid), Integer.valueOf(displayId)));
            return;
        }
        boolean appSwitch = !activitySwitchInApp(launchedFromPackage, launchedFromUid, launchedFromPid, pkgName, uid, pid);
        int type = appSwitch ? computeStartType(processInfo) : 4;
        VSlog.i(this.TAG, String.format(Locale.US, "onActivityStart: [%s, %s, %s, %s, %s]", name, processName, Integer.valueOf(uid), Integer.valueOf(pid), typeToString(type)));
        synchronized (sLock) {
            judgeContinueStartScene(pkgName, uid, pid);
            this.mLastResumedPkg = pkgName;
            this.mLastResumedUid = uid;
            this.mLastStartActivity = name;
            this.mLastActivityStartTime = System.currentTimeMillis();
            if (this.mAppStarting) {
                if (!appSwitch) {
                    return;
                } else {
                    exitAppStartScene(APP_START_SCENE_EXIT_REASON_APP_SWITCH);
                }
            } else if (this.mActivitySwitching) {
                if (!appSwitch) {
                    return;
                } else {
                    exitActivitySwitchScene("activity switch");
                }
            }
            if (appSwitch) {
                enterAppStartScene(pkgName, processName, uid, pid, type, launchedFromPackage);
            } else {
                enterActivitySwitchScene(pkgName, uid, pid, name, true);
            }
        }
    }

    public void onActivityResumed(int displayId, String pkgName, int uid, String name, ActivityRecord r) {
        if (displayId == 0 && !TextUtils.isEmpty(pkgName) && uid >= 1000 && !TextUtils.isEmpty(name) && pkgName.equals(this.mLastResumedPkg) && !this.mLastStartActivity.equals(name)) {
            sendActivitySwitchStatus(true, pkgName, uid, this.mPid, name, false, "B->A");
        }
    }

    public void onActivityIdle(int displayId, String pkgName, int uid, String name, ActivityRecord r) {
        if (displayId != 0 || TextUtils.isEmpty(pkgName) || uid < 1000 || TextUtils.isEmpty(name) || "com.bbk.launcher2".equals(pkgName)) {
            return;
        }
        VSlog.i(this.TAG, String.format(Locale.US, "onActivityIdle: [%s, %s, %d]", name, pkgName, Integer.valueOf(uid)));
        if (!name.equals(this.mLastStartActivity)) {
            return;
        }
        synchronized (sLock) {
            if (pkgName.equals(this.mPkgName) && uid == this.mUid) {
                long minDelayTime = getMinDelayedTime(this.mAppStartType);
                long nowTime = System.currentTimeMillis();
                long leftTime = 0;
                if (this.mLastActivityStartTime + minDelayTime > nowTime) {
                    leftTime = (this.mLastActivityStartTime + minDelayTime) - nowTime;
                }
                if (this.mAppStarting) {
                    if (leftTime > 0 && leftTime < VivoNetEvolve.RETRY_INTERVAL_UNIT) {
                        this.mScheduler.removeCallbacks(this.mAppStartTimeoutRunnable);
                        this.mScheduler.postDelayed(this.mAppStartDelayIdleTimeoutRunnable, leftTime);
                    } else if (this.mAppStartType == 2 || name.equals(this.mLastStartActivity)) {
                        exitAppStartScene(SceneFreezer.REASON_APP_START_IDLE);
                    }
                } else if (this.mActivitySwitching) {
                    if (leftTime <= 0 || leftTime >= VivoNetEvolve.RETRY_INTERVAL_UNIT) {
                        exitActivitySwitchScene(SceneFreezer.REASON_APP_START_IDLE);
                    } else {
                        this.mScheduler.removeCallbacks(this.mActivitySwitchTimeoutRunnable);
                        this.mScheduler.postDelayed(this.mActivitySwitchDelayIdleTimeoutRunnable, leftTime);
                    }
                }
            }
        }
    }

    public void onProcessStart(int pid, int uid, String processName, String pkgName, String hostingType, String hostingName) {
        if (!isActivity(hostingType) || pid <= 0 || uid < 1000) {
            return;
        }
        if (TextUtils.isEmpty(processName)) {
            return;
        }
        VSlog.i(this.TAG, String.format(Locale.US, "onProcessStart: [%s, %s, %s, %s, %s]", processName, Integer.valueOf(pid), Integer.valueOf(uid), hostingType, hostingName));
        synchronized (sLock) {
            if (this.mAppStarting && this.mPid == 0 && this.mUid == uid && TextUtils.equals(this.mProcessName, processName)) {
                this.mPid = pid;
                sendAppStartStatus(true, this.mPkgName, this.mUid, this.mPid, 5, null, null);
            }
        }
    }

    public void onFocusedTaskChanged(int userId, int displayId, Task prevFocusedTask, Task currentFocusedTask, String reason) {
        if (displayId != 0 || currentFocusedTask == null || this.mDefaultDisplayLastFocusedTask == currentFocusedTask) {
            return;
        }
        if (this.mDefaultDisplayLastFocusedTask == null) {
            this.mDefaultDisplayLastFocusedTask = currentFocusedTask;
            return;
        }
        boolean goHome = !this.mDefaultDisplayLastFocusedTask.isActivityTypeHome() && currentFocusedTask.isActivityTypeHome();
        VSlog.i(this.TAG, "onFocusedTaskChanged: cur=" + currentFocusedTask + ", prev=" + prevFocusedTask + ", reason=" + reason + ", goHome=" + goHome);
        this.mDefaultDisplayLastFocusedTask = currentFocusedTask;
        if (!goHome) {
            return;
        }
        synchronized (sLock) {
            if (this.mAppStarting) {
                exitAppStartScene("go home");
            } else if (this.mActivitySwitching) {
                exitActivitySwitchScene("go home");
            }
        }
    }

    private void exitActivitySwitchScene(String reason) {
        synchronized (sLock) {
            if (this.mActivitySwitching) {
                this.mScheduler.removeCallbacks(this.mActivitySwitchTimeoutRunnable);
                sendActivitySwitchStatus(false, this.mPkgName, this.mUid, this.mPid, this.mClassName, this.mActivityNewCreated, reason);
                setActivitySwitchInfo(false, null, -1, -1, null, false);
            }
        }
    }

    private boolean activitySwitchInApp(String launchedFromPackage, int launchedFromUid, int launchedFromPid, String pkgName, int uid, int pid) {
        String activityName = SceneStateManager.getFocusAppActivity();
        return (activityName == null || !activityName.startsWith("com.tencent.mm.plugin.appbrand.ui.AppBrandUI")) ? launchedFromUid == uid && TextUtils.equals(launchedFromPackage, pkgName) && uid == this.mLastResumedUid && TextUtils.equals(pkgName, this.mLastResumedPkg) : launchedFromUid == uid && TextUtils.equals(launchedFromPackage, pkgName) && launchedFromPid == pid && uid == this.mLastResumedUid && TextUtils.equals(pkgName, this.mLastResumedPkg);
    }

    private void enterAppStartScene(String pkgName, String processName, int uid, int pid, int appStartType, String launchedFromPackage) {
        if (!this.mAppStarting) {
            setAppStartInfo(true, pkgName, processName, uid, pid, appStartType);
            sendAppStartStatus(true, pkgName, uid, pid, appStartType, null, launchedFromPackage);
            this.mScheduler.postDelayed(this.mAppStartTimeoutRunnable, getMaxDelayedTime(appStartType));
        }
    }

    private void enterActivitySwitchScene(String pkgName, int uid, int pid, String className, boolean newCreate) {
        if (!this.mActivitySwitching) {
            setActivitySwitchInfo(true, pkgName, uid, pid, className, newCreate);
            sendActivitySwitchStatus(true, pkgName, uid, pid, className, newCreate, "activity switch");
            this.mScheduler.postDelayed(this.mActivitySwitchTimeoutRunnable, VivoNetEvolve.RETRY_INTERVAL_UNIT);
        }
    }

    private void setActivitySwitchInfo(boolean start, String pkgName, int uid, int pid, String className, boolean newCreate) {
        this.mActivitySwitching = start;
        this.mPkgName = pkgName;
        this.mUid = uid;
        this.mPid = pid;
        this.mClassName = className;
        this.mActivityNewCreated = newCreate;
    }

    private void exitAppStartScene(String reason) {
        synchronized (sLock) {
            if (this.mAppStarting) {
                this.mScheduler.removeCallbacks(this.mAppStartTimeoutRunnable);
                sendAppStartStatus(false, this.mPkgName, this.mUid, this.mPid, this.mAppStartType, reason, null);
                setAppStartInfo(false, null, null, -1, -1, 0);
            }
        }
    }

    private void setAppStartInfo(boolean start, String pkgName, String processName, int uid, int pid, int appStartType) {
        this.mAppStarting = start;
        this.mPkgName = pkgName;
        this.mProcessName = processName;
        this.mUid = uid;
        this.mPid = pid;
        this.mAppStartType = appStartType;
    }

    private void judgeContinueStartScene(String pkgName, int uid, int pid) {
        if (this.mLastActivityStartTime == -1) {
            return;
        }
        long currentTime = System.currentTimeMillis();
        if (!this.mLastResumedPkg.equals(pkgName)) {
            if (currentTime - this.mLastActivityStartTime < 10000) {
                this.mContinuousStartCount++;
            }
            if (this.mContinuousStartCount > 5 && !this.bSendContinuousStartScene) {
                this.bSendContinuousStartScene = true;
                VSlog.i(this.TAG, "judgeContinueStartScene: enter continue start scene " + pkgName + ", uid=" + uid + ", pid=" + pid);
                this.mScheduler.postDelayed(this.mExitContinousStartSceneRunnable, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
                onSceneChangeNotify(-1, -1, true, uid, pid, -1, pkgName, pkgName, this.mLastStartActivity, 7, "continue start", -1L);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void exitContinueStartScene() {
        if (this.mContinuousStartCount > 5 && this.bSendContinuousStartScene) {
            long currentTime = System.currentTimeMillis();
            long nextCheckTime = (this.mLastActivityStartTime + VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL) - currentTime;
            VSlog.e(this.TAG, "checkNeedExitMode nextCheckTime = " + nextCheckTime);
            if (nextCheckTime > 0) {
                this.mScheduler.postDelayed(this.mExitContinousStartSceneRunnable, nextCheckTime);
                return;
            }
            this.mContinuousStartCount = 0;
            this.bSendContinuousStartScene = false;
            onSceneChangeNotify(-1, -1, false, this.mUid, this.mPid, -1, this.mPkgName, this.mPkgName, this.mLastStartActivity, 7, "continue start", -1L);
        }
    }

    private void sendAppStartStatus(boolean begin, String pkgName, int uid, int pid, int appStartType, String reason, String launchedFromPackage) {
        onSceneChangeNotify(-1, -1, begin, uid, pid, -1, pkgName, pkgName, this.mLastStartActivity, appStartType, reason, -1L);
    }

    private void sendActivitySwitchStatus(boolean begin, String pkgName, int uid, int pid, String className, boolean newCreate, String reason) {
        if (newCreate) {
            onSceneChangeNotify(-1, -1, begin, uid, pid, -1, pkgName, pkgName, this.mLastStartActivity, 4, "AtoB", -1L);
        } else {
            onSceneChangeNotify(-1, -1, begin, uid, pid, -1, pkgName, pkgName, this.mLastStartActivity, 4, "BtoA", -1L);
        }
    }

    private String typeToString(int type) {
        switch (type) {
            case 1:
                return "cold start";
            case 2:
                return "hot start";
            case 3:
                return "warm start";
            case 4:
                return "activity switch";
            default:
                return "none start";
        }
    }

    private int computeStartType(ProcessInfo processInfo) {
        if (processInfo == null || processInfo.mPid <= 0) {
            return 1;
        }
        return processInfo.hasShownUi() ? 2 : 3;
    }

    private boolean isActivity(String hostingType) {
        return hostingType != null && (hostingType.contains(VivoFirewall.TYPE_ACTIVITY) || hostingType.contains("preStart"));
    }

    private long getMaxDelayedTime(int appStartType) {
        switch (appStartType) {
            case 1:
            case 3:
                return 3000L;
            case 2:
                return 1500L;
            case 4:
                return 1500L;
            default:
                return 1000L;
        }
    }

    private long getMinDelayedTime(int appStartType) {
        switch (appStartType) {
            case 1:
            case 3:
                return VivoNetEvolve.RETRY_INTERVAL_UNIT;
            case 2:
                return 1000L;
            case 4:
                return 1500L;
            default:
                return 1000L;
        }
    }

    private void onActivityPaused(int displayId, String pkgName, int uid, String name, ActivityRecord r, int pid) {
        if (displayId == 0 && !TextUtils.isEmpty(pkgName) && uid >= 1000 && !TextUtils.isEmpty(name) && pkgName.equals(this.mLastResumedPkg) && !this.mLastStartActivity.equals(name)) {
            sendActivitySwitchStatus(true, pkgName, uid, pid, name, false, "B->A");
        }
    }
}
