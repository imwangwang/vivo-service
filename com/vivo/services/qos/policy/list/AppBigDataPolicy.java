package com.vivo.services.qos.policy.list;

import android.app.AppGlobals;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.os.Trace;
import android.os.UserHandle;
import android.text.TextUtils;
import android.view.MotionEvent;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.wm.ActivityRecord;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.sdk.RmsSceneType;
import com.vivo.statistics.sdk.perf.PerfDataReporter;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppBigDataPolicy extends BasePolicy implements ISceneListener {
    private static final int DATA_VERSION = 1;
    public static final String LAUNCH_DOWN_TIME = "launch_down_time";
    public static final String LAUNCH_UP_TIME = "launch_up_time";
    private static final String SCENE_ID_APP_TO_RECENT_TASK = "111702";
    private static final String SCENE_ID_LAUNCHER_TO_RECENT_TASK = "211703";
    private static final String SCENE_ID_RECENT_TASK_START_APP = "111704";
    private static final String SCENE_ID_SCREEN_SHOT = "403401";
    private static final String SCENE_ID_UP_SLIDE_TO_LAUNCHER = "111701";
    private static final int SCENE_ID_UP_SLIDE_TO_LAUNCHER_2 = 203;
    private static final int SCENE_ID_UP_SLIDE_TO_LAUNCHER_3 = 204;
    private static final String TAG_APP_LAUNCH = "app_launch";
    private static final String TAG_APP_SYSTEM_INTERACTION = "app_interaction";
    private static final String TAG_APP_TRANSITION = "app_transition";
    private static final String TAG_IS_ANI_OPTIMIZED = "is_ani_optimized";
    private static final String TAG_IS_EXCEPTION = "is_exception";
    public static final String TRANSITION_READY = "transition_ready";
    private long mAnimationFrameRealTime;
    public final HashMap<String, AppStartInfo> mAppLaunchData;
    private String mCurrentPkg;
    public final HashMap<String, AppStartInfo> mHistoryData;
    private boolean mIsSystemInteractionScene;
    private long mMotionUpTime;
    private String mSlideUpExitPkg;
    private long mTouchDownTime;
    private long mTouchTriggerTime;
    private long mTouchUpTime;
    private final SimpleDateFormat sdf;
    private static boolean sInDebug = false;
    private static final HashSet<String> SPECIAL_LIST = new HashSet<String>() { // from class: com.vivo.services.qos.policy.list.AppBigDataPolicy.1
        {
            add(QoSConstants.PKG_CALLER_UI);
            add("com.android.contacts");
        }
    };

    public AppBigDataPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mAppLaunchData = new HashMap<>();
        this.mHistoryData = new HashMap<>();
        this.sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault());
        this.mMotionUpTime = 0L;
        this.mIsSystemInteractionScene = false;
        this.mTouchDownTime = 0L;
        this.mTouchTriggerTime = 0L;
        this.mTouchUpTime = 0L;
        this.mAnimationFrameRealTime = 0L;
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSInjectorImpl.getInstance().registerScene(3, this);
        QoSInjectorImpl.getInstance().registerScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        VSlog.d(this.TAG, "notifyPolicyState: dump args.length " + args.length);
        if (args.length >= 1) {
            VSlog.d(this.TAG, "notifyPolicyState: dump args[0] " + args[0]);
            if ("--test".equals(args[0])) {
                pw.println("---------------------App Launch Data---------------------");
                pw.println(" size : " + this.mHistoryData.size());
                for (Map.Entry<String, AppStartInfo> entry : this.mHistoryData.entrySet()) {
                    String key = entry.getKey();
                    pw.println("---------------------" + key + "---------------------");
                    AppStartInfo value = entry.getValue();
                    pw.println(value.toString() + " \n");
                }
            }
            if (args.length > 1 && "--testSetDebug".equals(args[0])) {
                VSlog.d(this.TAG, "testSetDebug: value = " + args[1]);
                sInDebug = Boolean.parseBoolean(args[1]);
            }
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:29:0x00a7  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void notifyAppStartTime(java.lang.String r6, java.lang.String r7, long r8, int r10) {
        /*
            Method dump skipped, instructions count: 360
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.policy.list.AppBigDataPolicy.notifyAppStartTime(java.lang.String, java.lang.String, long, int):void");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:22:0x0086  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void notifyActivitySwitchParameter(java.lang.String r5, java.lang.String r6, int r7, android.os.Bundle r8) {
        /*
            r4 = this;
            boolean r0 = isAllowCollectBigData()
            if (r0 == 0) goto Lae
            boolean r0 = android.text.TextUtils.isEmpty(r5)
            if (r0 == 0) goto L16
            java.lang.String r0 = r4.mCurrentPkg
            boolean r0 = android.text.TextUtils.isEmpty(r0)
            if (r0 == 0) goto L16
            goto Lae
        L16:
            boolean r0 = com.vivo.services.qos.config.QoSConfigManager.DEBUG
            if (r0 != 0) goto L1e
            boolean r0 = com.vivo.services.qos.policy.list.AppBigDataPolicy.sInDebug
            if (r0 == 0) goto L61
        L1e:
            java.lang.String r0 = r4.TAG
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "notifyActivitySwitchParameter for launch, packageName = "
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r5)
            java.lang.String r2 = " mCurrentPkg = "
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.String r2 = r4.mCurrentPkg
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.String r2 = " tagName = "
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r6)
            java.lang.String r2 = " value = "
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r7)
            java.lang.String r2 = " bundle = "
            java.lang.StringBuilder r1 = r1.append(r2)
            java.lang.StringBuilder r1 = r1.append(r8)
            java.lang.String r1 = r1.toString()
            vivo.util.VSlog.d(r0, r1)
        L61:
            java.util.HashMap<java.lang.String, com.vivo.services.qos.policy.list.AppBigDataPolicy$AppStartInfo> r0 = r4.mAppLaunchData
            monitor-enter(r0)
            r1 = 0
            java.util.HashMap<java.lang.String, com.vivo.services.qos.policy.list.AppBigDataPolicy$AppStartInfo> r2 = r4.mAppLaunchData     // Catch: java.lang.Throwable -> Lab
            java.lang.Object r2 = r2.get(r5)     // Catch: java.lang.Throwable -> Lab
            com.vivo.services.qos.policy.list.AppBigDataPolicy$AppStartInfo r2 = (com.vivo.services.qos.policy.list.AppBigDataPolicy.AppStartInfo) r2     // Catch: java.lang.Throwable -> Lab
            r1 = r2
            if (r1 != 0) goto L7f
            com.vivo.services.qos.policy.list.AppBigDataPolicy$AppStartInfo r2 = new com.vivo.services.qos.policy.list.AppBigDataPolicy$AppStartInfo     // Catch: java.lang.Throwable -> Lab
            r3 = 0
            r2.<init>()     // Catch: java.lang.Throwable -> Lab
            r1 = r2
            java.util.HashMap<java.lang.String, com.vivo.services.qos.policy.list.AppBigDataPolicy$AppStartInfo> r2 = r4.mAppLaunchData     // Catch: java.lang.Throwable -> Lab
            r2.put(r5, r1)     // Catch: java.lang.Throwable -> Lab
            com.vivo.services.qos.policy.list.AppBigDataPolicy.AppStartInfo.m5140$$Nest$fputpackageName(r1, r5)     // Catch: java.lang.Throwable -> Lab
        L7f:
            int r2 = r6.hashCode()     // Catch: java.lang.Throwable -> Lab
            switch(r2) {
                case -2003015633: goto L92;
                case 170519418: goto L87;
                default: goto L86;
            }     // Catch: java.lang.Throwable -> Lab
        L86:
            goto L9d
        L87:
            java.lang.String r2 = "is_exception"
            boolean r2 = r6.equals(r2)     // Catch: java.lang.Throwable -> Lab
            if (r2 == 0) goto L86
            r2 = 0
            goto L9e
        L92:
            java.lang.String r2 = "is_ani_optimized"
            boolean r2 = r6.equals(r2)     // Catch: java.lang.Throwable -> Lab
            if (r2 == 0) goto L86
            r2 = 1
            goto L9e
        L9d:
            r2 = -1
        L9e:
            switch(r2) {
                case 0: goto La6;
                case 1: goto La2;
                default: goto La1;
            }     // Catch: java.lang.Throwable -> Lab
        La1:
            goto La9
        La2:
            com.vivo.services.qos.policy.list.AppBigDataPolicy.AppStartInfo.m5116$$Nest$fputanimationOptimizedFlag(r1, r7)     // Catch: java.lang.Throwable -> Lab
            goto La9
        La6:
            com.vivo.services.qos.policy.list.AppBigDataPolicy.AppStartInfo.m5114$$Nest$fputanimationLoadExceptionState(r1, r7)     // Catch: java.lang.Throwable -> Lab
        La9:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Lab
            return
        Lab:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Lab
            throw r1
        Lae:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.policy.list.AppBigDataPolicy.notifyActivitySwitchParameter(java.lang.String, java.lang.String, int, android.os.Bundle):void");
    }

    public void notifyActivitySwitchAnim(String packageName, long animBeginTime, long animEndTime) {
        if (isAllowCollectBigData()) {
            if (TextUtils.isEmpty(packageName) && TextUtils.isEmpty(this.mCurrentPkg)) {
                return;
            }
            synchronized (this.mAppLaunchData) {
                AppStartInfo appStartInfo = this.mAppLaunchData.get(this.mCurrentPkg);
                if (appStartInfo == null) {
                    appStartInfo = new AppStartInfo();
                    this.mAppLaunchData.put(packageName, appStartInfo);
                    appStartInfo.packageName = packageName;
                }
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, "notifyActivitySwitchAnim packageName = " + packageName + " mCurrentPkg = " + this.mCurrentPkg + " animBeginTime = " + animBeginTime + "(" + covertCurrentTimeToDateString(animBeginTime) + ") animEndTime = " + animBeginTime + "(" + covertCurrentTimeToDateString(animEndTime) + ") firstFrameEnd = " + appStartInfo.firstFrameEnd + "(" + covertCurrentTimeToDateString(appStartInfo.firstFrameEnd) + ") mMotionUpTime = " + this.mMotionUpTime + "(" + covertCurrentTimeToDateString(this.mMotionUpTime) + ")");
                }
                appStartInfo.isActivitySwitchInApp = true;
                appStartInfo.animationBegin = animBeginTime;
                appStartInfo.animationEnd = animEndTime;
                if (appStartInfo.finishDraw > 0 && appStartInfo.firstFrameDuration > 0 && appStartInfo.firstFrameEnd - this.mMotionUpTime > 0) {
                    reportData(appStartInfo);
                }
            }
        }
    }

    public void notifyPreStartAppTime(int userId, String packageName, int preStartType) {
        if (!isAllowCollectBigData()) {
            return;
        }
        synchronized (this.mAppLaunchData) {
            AppStartInfo appStartInfo = this.mAppLaunchData.get(packageName);
            if (appStartInfo == null) {
                appStartInfo = new AppStartInfo();
                this.mAppLaunchData.put(packageName, appStartInfo);
                appStartInfo.packageName = packageName;
            }
            ProcessInfo processInfo = getProcessInfo(packageName, userId);
            appStartInfo.launchType = computeStartType(processInfo);
            appStartInfo.isPreStart = true;
            this.mCurrentPkg = packageName;
            appStartInfo.preStartType = preStartType;
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, "notifyPreStartAppTime packageName = " + packageName + " launchType = " + appStartInfo.launchType + " pid = " + (processInfo != null ? Integer.valueOf(processInfo.mPid) : "-1") + " processInfo.packageName = " + (processInfo != null ? processInfo.mPkgName : "-1"));
            }
        }
    }

    public void notifyStartActivity(String packageName, int uid, String activityName, boolean isActivitySwitchInApp, ComponentName componentName, String callingPackage) {
        if (!isAllowCollectBigData()) {
            return;
        }
        synchronized (this.mAppLaunchData) {
            AppStartInfo appStartInfo = this.mAppLaunchData.get(packageName);
            if (appStartInfo == null) {
                appStartInfo = new AppStartInfo();
                this.mAppLaunchData.put(packageName, appStartInfo);
                appStartInfo.packageName = packageName;
            }
            this.mCurrentPkg = packageName;
            if (isActivitySwitchInApp && !appStartInfo.isUploadAppStart && !SPECIAL_LIST.contains(packageName)) {
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, "notifyStartActivity auto start scene, lastActivityName = " + appStartInfo.lastActivityName + " currentActivityName = " + appStartInfo.currentActivityName + " activityName = " + activityName + " isActivitySwitchInApp = " + isActivitySwitchInApp + " callingPackage = " + callingPackage + " packageName = " + packageName + " appStartInfo.isStartFromLauncher = " + appStartInfo.isStartFromLauncher);
                }
                return;
            }
            appStartInfo.startActivityBegin = System.currentTimeMillis();
            appStartInfo.isActivitySwitchInApp = isActivitySwitchInApp;
            if (!isActivitySwitchInApp) {
                appStartInfo.isUploadAppStart = false;
                if (!"com.bbk.launcher2".equals(callingPackage)) {
                    appStartInfo.isStartFromLauncher = false;
                }
            } else {
                this.mIsSystemInteractionScene = false;
            }
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, "notifyStartActivity lastActivityName = " + appStartInfo.lastActivityName + " currentActivityName = " + appStartInfo.currentActivityName + " activityName = " + activityName + " isActivitySwitchInApp = " + isActivitySwitchInApp + " callingPackage = " + callingPackage + " packageName = " + packageName + " appStartInfo.isStartFromLauncher = " + appStartInfo.isStartFromLauncher);
            }
            appStartInfo.lastComponentName = appStartInfo.currentComponentName;
            appStartInfo.currentComponentName = componentName != null ? componentName.toString() : "null";
            appStartInfo.lastPackageName = callingPackage;
            appStartInfo.executeStartActivity = true;
        }
    }

    public void onActivityResumed(int displayId, String packageName, int uid, String activityName, ActivityRecord r) {
        if (!isAllowCollectBigData()) {
            return;
        }
        synchronized (this.mAppLaunchData) {
            AppStartInfo appStartInfo = this.mAppLaunchData.get(packageName);
            if (appStartInfo == null) {
                appStartInfo = new AppStartInfo();
                this.mAppLaunchData.put(packageName, appStartInfo);
                appStartInfo.packageName = packageName;
            }
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, " onActivityResumed, packageName = " + packageName + ", mCurrentPkg = " + this.mCurrentPkg + " name = " + activityName + " lastActivityName = " + appStartInfo.lastActivityName);
            }
            appStartInfo.resumeActivityBegin = System.currentTimeMillis();
            if (appStartInfo.isActivitySwitchInApp) {
                if (!appStartInfo.executeStartActivity || TextUtils.equals(appStartInfo.lastActivityName, activityName)) {
                    appStartInfo.activitySwitchType = 1;
                } else {
                    appStartInfo.activitySwitchType = 0;
                }
            }
            appStartInfo.lastActivityName = appStartInfo.currentActivityName;
            appStartInfo.currentActivityName = activityName;
            if (!TextUtils.equals(packageName, this.mCurrentPkg)) {
                appStartInfo.lastPackageName = this.mCurrentPkg;
                this.mCurrentPkg = packageName;
            }
            ProcessInfo processInfo = getProcessInfo(packageName, UserHandle.getUserId(uid));
            if (!appStartInfo.isPreStart) {
                appStartInfo.launchType = computeStartType(processInfo);
            }
        }
    }

    public void notifyStartDexCompileFilter(String packageName, int compileReason, int compileFilter) {
        if (!isAllowCollectBigData()) {
            return;
        }
        synchronized (this.mAppLaunchData) {
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, " notifyStartDexCompileFilter, compileReason = " + compileReason + ", compileFilter = " + compileFilter);
            }
            AppStartInfo appStartInfo = this.mAppLaunchData.get(packageName);
            if (appStartInfo == null) {
                appStartInfo = new AppStartInfo();
                this.mAppLaunchData.put(packageName, appStartInfo);
                appStartInfo.packageName = packageName;
            }
            appStartInfo.dexCompileFilter = compileFilter;
            appStartInfo.dexCompileReason = compileReason;
        }
    }

    public void notifyAppLaunch(int uid, int pid, String packageName, long bindApplicationBegin, long bindApplicationEnd, long firstFrameDuration, long doFrameEnd) {
        if (isAllowCollectBigData()) {
            if (TextUtils.isEmpty(packageName) && TextUtils.isEmpty(this.mCurrentPkg)) {
                return;
            }
            ProcessInfo info = AppManager.getInstance().getProcessInfo(pid);
            if (info == null || !TextUtils.equals(info.mPkgName, packageName)) {
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, " notifyAppLaunch, error!! calling package is not launch package , info.mPkgName = " + (info == null ? "null" : info.mPkgName) + " packageName = " + packageName + " mCurrentPkg = " + this.mCurrentPkg);
                    return;
                }
                return;
            }
            synchronized (this.mAppLaunchData) {
                AppStartInfo appStartInfo = this.mAppLaunchData.get(packageName);
                if (appStartInfo == null) {
                    appStartInfo = new AppStartInfo();
                    this.mAppLaunchData.put(packageName, appStartInfo);
                    appStartInfo.packageName = packageName;
                }
                this.mCurrentPkg = packageName;
                if (bindApplicationBegin > 0 && bindApplicationEnd > 0) {
                    appStartInfo.bindApplicationBegin = bindApplicationBegin;
                    appStartInfo.bindApplicationEnd = bindApplicationEnd;
                }
                appStartInfo.firstFrameDuration = firstFrameDuration;
                appStartInfo.firstFrameEnd = doFrameEnd;
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, " notifyAppLaunch, packageName = " + packageName + ", bindApplicationBegin = " + bindApplicationBegin + "(" + covertCurrentTimeToDateString(bindApplicationBegin) + "), bindApplicationEnd = " + bindApplicationEnd + "(" + covertCurrentTimeToDateString(bindApplicationEnd) + "), firstFrameDuration = " + firstFrameDuration + ", doFrameEnd = " + doFrameEnd + "(" + covertCurrentTimeToDateString(doFrameEnd) + "), finishDraw = " + appStartInfo.finishDraw + "(" + covertCurrentTimeToDateString(appStartInfo.finishDraw) + "), animationBegin = " + appStartInfo.animationBegin + "(" + covertCurrentTimeToDateString(appStartInfo.animationBegin) + "), animationEnd = " + appStartInfo.animationEnd + "(" + covertCurrentTimeToDateString(appStartInfo.animationEnd) + ")");
                }
                if (appStartInfo.finishDraw > 0 && appStartInfo.animationEnd > 0) {
                    reportData(appStartInfo);
                }
            }
        }
    }

    public void notifyMotionEvent(MotionEvent event) {
        if (isAllowCollectBigData() && !TextUtils.isEmpty(this.mCurrentPkg)) {
            if (QoSConfigManager.DEBUG || sInDebug) {
                Trace.traceBegin(64L, "notifyMotionEvent up: " + this.mCurrentPkg);
            }
            synchronized (this.mAppLaunchData) {
                AppStartInfo appStartInfo = this.mAppLaunchData.get(this.mCurrentPkg);
                if (appStartInfo == null) {
                    appStartInfo = new AppStartInfo();
                    this.mAppLaunchData.put(this.mCurrentPkg, appStartInfo);
                }
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, " notifyMotionEvent, mCurrentPkg = " + this.mCurrentPkg + " appStartInfo.isActivitySwitchInApp = " + appStartInfo.isActivitySwitchInApp + " appStartInfo.inputUpTime = " + appStartInfo.inputUpTime + " appStartInfo.isPreStart = " + appStartInfo.isPreStart);
                }
                long currentTime = System.currentTimeMillis();
                if (appStartInfo.isActivitySwitchInApp) {
                    appStartInfo.resetData();
                    appStartInfo.inputUpTime = currentTime;
                }
                this.mMotionUpTime = currentTime;
            }
            if (QoSConfigManager.DEBUG || sInDebug) {
                Trace.traceEnd(64L);
            }
        }
    }

    public void notifyLauncherParameter(long animStartTime, long animEndTime, float realAnimDurationMS, float expectedAnimDurationMS, float maxFrameIntervalMS, boolean isSwitchFRate, int animType, int animScene) {
        if (isAllowCollectBigData() && !TextUtils.isEmpty(this.mCurrentPkg)) {
            synchronized (this.mAppLaunchData) {
                try {
                } catch (Throwable th) {
                    th = th;
                }
                try {
                    if (QoSConfigManager.DEBUG || sInDebug) {
                        VSlog.d(this.TAG, " notifyLauncherParameter, mCurrentPkg = " + this.mCurrentPkg + " animStartTime = " + animStartTime + " animEndTime = " + animEndTime + " realAnimDurationMS = " + realAnimDurationMS + " expectedAnimDurationMS = " + expectedAnimDurationMS + " maxFrameIntervalMS = " + maxFrameIntervalMS + " isSwitchFRate = " + isSwitchFRate + " animType = " + animType + " animScene = " + animScene);
                    }
                    AppStartInfo appStartInfo = this.mAppLaunchData.get(this.mCurrentPkg);
                    if (appStartInfo == null) {
                        appStartInfo = new AppStartInfo();
                        this.mAppLaunchData.put(this.mCurrentPkg, appStartInfo);
                    }
                    appStartInfo.animationFrameRealTime = realAnimDurationMS;
                    appStartInfo.animationFrameTheoryTime = expectedAnimDurationMS;
                    appStartInfo.animationMaxFrameInterval = maxFrameIntervalMS;
                    appStartInfo.animationType = animType;
                    appStartInfo.isFpsChange = isSwitchFRate;
                    if (this.mIsSystemInteractionScene) {
                        this.mAnimationFrameRealTime = (long) realAnimDurationMS;
                    }
                    if (appStartInfo.animationBegin <= 0) {
                        appStartInfo.animationBegin = animStartTime;
                    }
                    if (appStartInfo.animationEnd <= 0) {
                        appStartInfo.animationEnd = animEndTime;
                    }
                    if (appStartInfo.finishDraw > 0 && appStartInfo.firstFrameEnd > 0) {
                        reportData(appStartInfo);
                    }
                } catch (Throwable th2) {
                    th = th2;
                    throw th;
                }
            }
        }
    }

    public void notifyMotionEventFromLauncher(long touchDownTime, long touchTriggerTime, long touchUpTime) {
        this.mTouchDownTime = touchDownTime;
        this.mTouchTriggerTime = touchTriggerTime;
        this.mTouchUpTime = touchUpTime;
        synchronized (this.mAppLaunchData) {
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, "notifyMotionEventFromLauncher mTouchDownTime " + this.mTouchDownTime + " mTouchTriggerTime = " + this.mTouchTriggerTime + " mTouchUpTime = " + this.mTouchUpTime + " mCurrentPkg = " + this.mCurrentPkg);
            }
            AppStartInfo appStartInfo = this.mAppLaunchData.get(this.mCurrentPkg);
            if (appStartInfo != null) {
                reportData(appStartInfo);
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:27:0x00b5 A[Catch: all -> 0x0106, TryCatch #0 {, blocks: (B:24:0x00a5, B:25:0x00aa, B:27:0x00b5, B:28:0x00c1, B:29:0x00d6), top: B:45:0x00a5 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void notifySystemInteractionParaFromApp(android.os.Bundle r17) {
        /*
            Method dump skipped, instructions count: 265
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.policy.list.AppBigDataPolicy.notifySystemInteractionParaFromApp(android.os.Bundle):void");
    }

    public void notifySmartWindowStatus(int pid, int uid, int windowMode, int windowType, String processName, boolean started, boolean visible) {
        if (!isAllowCollectBigData()) {
            return;
        }
        if (QoSConfigManager.DEBUG || sInDebug) {
            VSlog.d(this.TAG, "notifySmartWindowStatus, windowMode = " + windowMode + " windowType = " + windowType + " processName = " + processName + " started = " + started + " visible = " + started);
        }
        synchronized (this.mAppLaunchData) {
            AppStartInfo appStartInfo = this.mAppLaunchData.get(processName);
            if (appStartInfo == null) {
                appStartInfo = new AppStartInfo();
                this.mAppLaunchData.put(processName, appStartInfo);
            }
            int windowState = getWindowMode(windowMode);
            if (windowState < 0) {
                windowState = getWindowType(windowType);
            }
            appStartInfo.windowState = windowState;
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, "notifySmartWindowStatus, windowState = " + windowState + " appStartInfo.animationBegin = " + appStartInfo.animationBegin + " appStartInfo.animationEnd = " + appStartInfo.animationEnd + " appStartInfo.animationFromSystemUIBegin = " + appStartInfo.animationFromSystemUIBegin + " appStartInfo.animationFromSystemUIEnd = " + appStartInfo.animationFromSystemUIEnd + " appStartInfo.finishDraw = " + appStartInfo.finishDraw + " processName = " + processName);
            }
            if (windowState > 0 && (appStartInfo.animationBegin <= 0 || appStartInfo.animationEnd <= 0)) {
                appStartInfo.animationBegin = appStartInfo.animationFromSystemUIBegin;
                appStartInfo.animationEnd = appStartInfo.animationFromSystemUIEnd;
            }
            if (appStartInfo.finishDraw > 0 && appStartInfo.firstFrameEnd > 0 && appStartInfo.animationEnd > 0) {
                reportData(appStartInfo);
            }
        }
    }

    public void finishDrawing(int uid, int pid, String pkgName) {
        if (!isAllowCollectBigData() || (TextUtils.isEmpty(pkgName) && TextUtils.isEmpty(this.mCurrentPkg))) {
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, "finishDrawing return, uid = " + uid + " pid = " + pid + " pkgName = " + pkgName);
                return;
            }
            return;
        }
        synchronized (this.mAppLaunchData) {
            AppStartInfo appStartInfo = this.mAppLaunchData.get(pkgName);
            if (appStartInfo == null) {
                return;
            }
            if (appStartInfo.finishDraw > 0) {
                return;
            }
            appStartInfo.finishDraw = System.currentTimeMillis();
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, " finishDrawing, packageName = " + pkgName + ", bindApplicationBegin = " + appStartInfo.bindApplicationBegin + "(" + covertCurrentTimeToDateString(appStartInfo.bindApplicationBegin) + "), bindApplicationEnd = " + appStartInfo.bindApplicationEnd + "(" + covertCurrentTimeToDateString(appStartInfo.bindApplicationEnd) + "), firstFrameDuration = " + appStartInfo.firstFrameDuration + ", doFrameEnd = " + appStartInfo.firstFrameEnd + "(" + covertCurrentTimeToDateString(appStartInfo.firstFrameEnd) + "), finishDraw = " + appStartInfo.finishDraw + "(" + covertCurrentTimeToDateString(appStartInfo.finishDraw) + "), animationBegin = " + appStartInfo.animationBegin + "(" + covertCurrentTimeToDateString(appStartInfo.animationBegin) + "), animationEnd = " + appStartInfo.animationEnd + "(" + covertCurrentTimeToDateString(appStartInfo.animationEnd) + ")");
            }
            if (appStartInfo.firstFrameEnd > 0) {
                if (appStartInfo.isActivitySwitchInApp && appStartInfo.animationEnd > 0) {
                    reportData(appStartInfo);
                } else if (appStartInfo.animationBegin > 0 && appStartInfo.animationEnd > 0 && appStartInfo.animationEnd > appStartInfo.animationBegin) {
                    reportData(appStartInfo);
                }
            }
        }
    }

    private int getWindowMode(int mode) {
        if (mode == 1) {
            return 0;
        }
        if (mode == 106) {
            return 2;
        }
        if (mode == 6) {
            return 1;
        }
        return -1;
    }

    private int getWindowType(int type) {
        if (type == 2038) {
            return 0;
        }
        return -1;
    }

    private static boolean isAllowCollectBigData() {
        return QoSConfigManager.mAppBigDataSupport || sInDebug;
    }

    private int computeStartType(ProcessInfo processInfo) {
        return (processInfo == null || processInfo.mPid <= 0 || !processInfo.hasShownUi()) ? 1 : 2;
    }

    private String covertCurrentTimeToDateString(long timestamp) {
        try {
            Date date = new Date(timestamp);
            return this.sdf.format(date);
        } catch (Exception e) {
            VSlog.e(this.TAG, "covertCurrentTimeToDateString Exception = " + e);
            return "";
        }
    }

    private ProcessInfo getProcessInfo(String packageName, int userId) {
        try {
            ApplicationInfo appInfo = AppGlobals.getPackageManager().getApplicationInfo(packageName, RmsSceneType.TYPE_RMS_FLING, userId);
            if (appInfo != null) {
                return AppManager.getInstance().getProcessInfo(appInfo.uid, appInfo.packageName);
            }
            return null;
        } catch (Exception e) {
            VSlog.d(this.TAG, "getProcessInfo Exception = " + e);
            return null;
        }
    }

    private void reportData(AppStartInfo appStartInfo) {
        if (!isAllowCollectBigData()) {
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, " app data update controller is close");
                return;
            }
            return;
        }
        if (appStartInfo == null) {
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, " app data update controller is failed");
                return;
            }
            return;
        }
        boolean useMotionUpTime = (TextUtils.equals(appStartInfo.lastPackageName, "com.bbk.launcher2") && appStartInfo.launchUpTime == 0) || !TextUtils.equals(appStartInfo.lastPackageName, "com.bbk.launcher2") || TextUtils.equals(appStartInfo.lastPackageName, appStartInfo.packageName) || SPECIAL_LIST.contains(appStartInfo.packageName);
        if (this.mIsSystemInteractionScene) {
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, "upload system interaction data, pkg = " + (TextUtils.equals(VivoJumpPromptController.DeepLinkCheckStatus.REASON_NO_CERT, appStartInfo.scenedId) ? this.mSlideUpExitPkg : appStartInfo.packageName) + " currentActivityName = " + appStartInfo.currentActivityName + " mTouchDownTime = " + this.mTouchDownTime + "(" + covertCurrentTimeToDateString(this.mTouchDownTime) + ") mTouchTriggerTime = " + this.mTouchTriggerTime + "(" + covertCurrentTimeToDateString(this.mTouchTriggerTime) + ") mTouchUpTime = " + this.mTouchUpTime + "(" + covertCurrentTimeToDateString(this.mTouchUpTime) + ") firstFrameDuration = " + appStartInfo.firstFrameDuration + " first_frame_time_end = " + appStartInfo.firstFrameEnd + "(" + covertCurrentTimeToDateString(appStartInfo.firstFrameEnd) + ") launch_type = " + appStartInfo.launchType + " window_mode = " + appStartInfo.windowState + " animation_begin = " + appStartInfo.animationBegin + "(" + covertCurrentTimeToDateString(appStartInfo.animationBegin) + ") animation_end = " + appStartInfo.animationEnd + "(" + covertCurrentTimeToDateString(appStartInfo.animationEnd) + ") stutter_time = " + (TextUtils.equals(VivoJumpPromptController.DeepLinkCheckStatus.REASON_NO_CERT, appStartInfo.scenedId) ? this.mAnimationFrameRealTime : appStartInfo.stutterTime) + " max_frame_interval = " + appStartInfo.animationMaxFrameInterval + " scendId = " + appStartInfo.scenedId);
            }
            PerfDataReporter.getInstance().reportOnce(TAG_APP_SYSTEM_INTERACTION, 1, new Object[]{Long.valueOf(this.mTouchDownTime), Long.valueOf(this.mTouchTriggerTime), 0L, Long.valueOf(appStartInfo.animationBegin), Long.valueOf(appStartInfo.animationEnd), Long.valueOf(this.mTouchUpTime), Long.valueOf(TextUtils.equals(VivoJumpPromptController.DeepLinkCheckStatus.REASON_NO_CERT, appStartInfo.scenedId) ? this.mAnimationFrameRealTime : appStartInfo.stutterTime), Float.valueOf(appStartInfo.animationMaxFrameInterval), appStartInfo.scenedId, TextUtils.equals(VivoJumpPromptController.DeepLinkCheckStatus.REASON_NO_CERT, appStartInfo.scenedId) ? this.mSlideUpExitPkg : appStartInfo.packageName, appStartInfo.currentActivityName, Integer.valueOf(appStartInfo.launchType), -1, 0});
        } else {
            if (!appStartInfo.isActivitySwitchInApp) {
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, "upload app launch data, pkg = " + appStartInfo.packageName + " start_time = " + appStartInfo.launchDownTime + "(" + covertCurrentTimeToDateString(appStartInfo.launchDownTime) + ") end_time = " + appStartInfo.launchUpTime + "(" + covertCurrentTimeToDateString(appStartInfo.launchUpTime) + ") mMotionUpTime = " + this.mMotionUpTime + "(" + covertCurrentTimeToDateString(this.mMotionUpTime) + ") firstFrameDuration = " + appStartInfo.firstFrameDuration + " first_frame_time_end = " + appStartInfo.firstFrameEnd + "(" + covertCurrentTimeToDateString(appStartInfo.firstFrameEnd) + ") finishDraw = " + appStartInfo.finishDraw + "(" + covertCurrentTimeToDateString(appStartInfo.finishDraw) + ") launch_type = " + appStartInfo.launchType + " window_mode = " + appStartInfo.windowState + " compile_mode = " + appStartInfo.dexCompileFilter + " compile_reason = " + appStartInfo.dexCompileReason + " preStart_type = " + appStartInfo.preStartType + " startActivity_begin = " + appStartInfo.startActivityBegin + "(" + covertCurrentTimeToDateString(appStartInfo.startActivityBegin) + ") resumeActivity_begin = " + appStartInfo.resumeActivityBegin + "(" + covertCurrentTimeToDateString(appStartInfo.resumeActivityBegin) + ") transition_ready = " + appStartInfo.transitionReady + "(" + covertCurrentTimeToDateString(appStartInfo.transitionReady) + ") bindApplication_begin = " + appStartInfo.bindApplicationBegin + "(" + covertCurrentTimeToDateString(appStartInfo.bindApplicationBegin) + ") bindApplication_end = " + appStartInfo.bindApplicationEnd + "(" + covertCurrentTimeToDateString(appStartInfo.bindApplicationEnd) + ") animation_begin = " + appStartInfo.animationBegin + "(" + covertCurrentTimeToDateString(appStartInfo.animationBegin) + ") animation_end = " + appStartInfo.animationEnd + "(" + covertCurrentTimeToDateString(appStartInfo.animationEnd) + ") frame_real_time = " + appStartInfo.animationFrameRealTime + " frame_theory_time = " + appStartInfo.animationFrameTheoryTime + " max_frame_interval = " + appStartInfo.animationMaxFrameInterval + " ani_type = " + appStartInfo.animationType + " callerPkg = " + appStartInfo.lastPackageName + " isFpsChange = " + appStartInfo.isFpsChange + " useMotionUpTime = " + useMotionUpTime);
                }
                if (!useMotionUpTime && appStartInfo.launchUpTime <= 0) {
                    if (QoSConfigManager.DEBUG || sInDebug) {
                        VSlog.d(this.TAG, "not allow to upload app launch data");
                        return;
                    }
                    return;
                }
                if (TextUtils.equals(appStartInfo.packageName, "com.bbk.launcher2") || TextUtils.equals(appStartInfo.packageName, "com.android.launcher3")) {
                    if (QoSConfigManager.DEBUG || sInDebug) {
                        VSlog.d(this.TAG, "not allow to upload launcher data");
                        return;
                    }
                    return;
                }
                if (appStartInfo.animationBegin - (useMotionUpTime ? this.mMotionUpTime : appStartInfo.launchUpTime) >= 0) {
                    if (appStartInfo.firstFrameEnd - (useMotionUpTime ? this.mMotionUpTime : appStartInfo.launchUpTime) >= 0) {
                        appStartInfo.isUploadAppStart = true;
                        PerfDataReporter.getInstance().reportOnce(TAG_APP_LAUNCH, 1, new Object[]{appStartInfo.packageName, Long.valueOf(appStartInfo.launchDownTime), Long.valueOf(useMotionUpTime ? this.mMotionUpTime : appStartInfo.launchUpTime), Long.valueOf(appStartInfo.firstFrameDuration), Long.valueOf(Math.max(appStartInfo.firstFrameEnd, appStartInfo.finishDraw)), Integer.valueOf(appStartInfo.launchType), -1, 0, Integer.valueOf(appStartInfo.dexCompileFilter), Integer.valueOf(appStartInfo.dexCompileReason), Integer.valueOf(appStartInfo.preStartType), Long.valueOf(appStartInfo.startActivityBegin <= 0 ? appStartInfo.resumeActivityBegin : appStartInfo.startActivityBegin), Long.valueOf(appStartInfo.transitionReady), Long.valueOf(appStartInfo.bindApplicationBegin), Long.valueOf(appStartInfo.bindApplicationEnd), Long.valueOf(appStartInfo.animationBegin), Long.valueOf(appStartInfo.animationEnd), Float.valueOf(appStartInfo.animationFrameRealTime), Float.valueOf(appStartInfo.animationFrameTheoryTime), Float.valueOf(appStartInfo.animationMaxFrameInterval), Integer.valueOf(appStartInfo.animationType), appStartInfo.lastPackageName, Boolean.valueOf(appStartInfo.isFpsChange)});
                    }
                }
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, "app launch error");
                    return;
                }
                return;
            }
            if (TextUtils.equals(appStartInfo.lastPackageName, appStartInfo.currentActivityName) && TextUtils.equals(appStartInfo.lastActivityName, appStartInfo.packageName)) {
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, "upload app transition data, lastActivityName = " + appStartInfo.lastActivityName + " currentActivityName " + appStartInfo.currentActivityName + " lastActivityName " + appStartInfo.lastActivityName + " packageName " + appStartInfo.packageName);
                    return;
                }
                return;
            }
            if (QoSConfigManager.DEBUG || sInDebug) {
                VSlog.d(this.TAG, "upload app transition data, lastPackageName = " + appStartInfo.lastPackageName + " lastActivityName = " + appStartInfo.lastActivityName + " currentActivityName = " + appStartInfo.currentActivityName + " lastComponentName = " + appStartInfo.lastComponentName + " window_mode = " + appStartInfo.windowState + " multiWindowEnable = " + appStartInfo.multiWindowEnable + " targetPkg = " + appStartInfo.packageName + " launchType = " + appStartInfo.launchType + " inputUpTime = " + appStartInfo.inputUpTime + "(" + covertCurrentTimeToDateString(appStartInfo.inputUpTime) + ") mMotionUpTime = " + this.mMotionUpTime + "(" + covertCurrentTimeToDateString(this.mMotionUpTime) + ") startActivityTime = " + appStartInfo.startActivityBegin + "(" + covertCurrentTimeToDateString(appStartInfo.startActivityBegin) + ") firstFrameDuration = " + appStartInfo.firstFrameDuration + " firstFrameEndTime = " + appStartInfo.firstFrameEnd + "(" + covertCurrentTimeToDateString(appStartInfo.firstFrameEnd) + ") finishDraw = " + appStartInfo.finishDraw + "(" + covertCurrentTimeToDateString(appStartInfo.finishDraw) + ") animStartTime = " + appStartInfo.animationBegin + "(" + covertCurrentTimeToDateString(appStartInfo.animationBegin) + ") animEndTime = " + appStartInfo.animationEnd + "(" + covertCurrentTimeToDateString(appStartInfo.animationEnd) + ") frame_real_time = " + appStartInfo.animationFrameRealTime + " maxFrameInterval = " + appStartInfo.animationMaxFrameInterval + " optimizedFlag = " + appStartInfo.animationOptimizedFlag + " loadExceptionState = " + appStartInfo.animationLoadExceptionState + " isFpsChange = " + appStartInfo.isFpsChange + " switchType = " + appStartInfo.activitySwitchType + " ani_type = " + appStartInfo.animationType + " useMotionUpTime = " + useMotionUpTime);
            }
            if (this.mMotionUpTime <= 0) {
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, "mMotionUpTime is error, not report");
                    return;
                }
                return;
            }
            if (appStartInfo.animationBegin - this.mMotionUpTime < 0) {
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, "activity switch P0 error");
                    return;
                }
                return;
            }
            if (appStartInfo.firstFrameEnd - this.mMotionUpTime < 0) {
                if (QoSConfigManager.DEBUG || sInDebug) {
                    VSlog.d(this.TAG, "activity switch P1 error");
                    return;
                }
                return;
            }
            PerfDataReporter.getInstance().reportOnce(TAG_APP_TRANSITION, 1, new Object[]{appStartInfo.lastPackageName, appStartInfo.lastActivityName, appStartInfo.currentActivityName, appStartInfo.lastComponentName, -1, 0, Integer.valueOf(appStartInfo.multiWindowEnable), appStartInfo.packageName, Integer.valueOf(appStartInfo.launchType), Long.valueOf(useMotionUpTime ? this.mMotionUpTime : appStartInfo.inputUpTime), Long.valueOf(appStartInfo.startActivityBegin <= 0 ? appStartInfo.resumeActivityBegin : appStartInfo.startActivityBegin), Long.valueOf(appStartInfo.firstFrameDuration), Long.valueOf(Math.max(appStartInfo.firstFrameEnd, appStartInfo.finishDraw)), Long.valueOf(appStartInfo.animationBegin), Long.valueOf(appStartInfo.animationEnd), Float.valueOf(appStartInfo.animationFrameRealTime), Float.valueOf(appStartInfo.animationMaxFrameInterval), Integer.valueOf(appStartInfo.animationOptimizedFlag), Integer.valueOf(appStartInfo.animationLoadExceptionState), Boolean.valueOf(appStartInfo.isFpsChange), Integer.valueOf(appStartInfo.activitySwitchType), Integer.valueOf(appStartInfo.animationType)});
        }
        synchronized (this.mHistoryData) {
            this.mHistoryData.put(appStartInfo.packageName, appStartInfo);
        }
        appStartInfo.resetData();
        resetData();
    }

    public void resetData() {
        this.mMotionUpTime = 0L;
        this.mTouchDownTime = 0L;
        this.mTouchTriggerTime = 0L;
        this.mTouchUpTime = 0L;
        this.mAnimationFrameRealTime = 0L;
        this.mIsSystemInteractionScene = false;
    }

    private static class AppStartInfo {
        private int activitySwitchType;
        private long animationBegin;
        private long animationEnd;
        private float animationFrameRealTime;
        private float animationFrameTheoryTime;
        private long animationFromSystemUIBegin;
        private long animationFromSystemUIEnd;
        private int animationLoadExceptionState;
        private float animationMaxFrameInterval;
        private int animationOptimizedFlag;
        private int animationType;
        private long bindApplicationBegin;
        private long bindApplicationEnd;
        private String currentActivityName;
        private String currentComponentName;
        private int dexCompileFilter;
        private int dexCompileReason;
        private boolean executeStartActivity;
        private long exitAnimation;
        private long finishDraw;
        private long firstFrameDuration;
        private long firstFrameEnd;
        private long inputUpTime;
        private boolean isActivitySwitchInApp;
        private boolean isFpsChange;
        private boolean isPreStart;
        private boolean isStartFromLauncher;
        private boolean isUploadAppStart;
        private String lastActivityName;
        private String lastComponentName;
        private String lastPackageName;
        private long launchDownTime;
        private int launchType;
        private long launchUpTime;
        private int multiWindowEnable;
        private String packageName;
        private int preStartType;
        private long resumeActivityBegin;
        private String scenedId;
        private long startActivityBegin;
        private long stutterTime;
        private long transitionReady;
        private int windowState;

        private AppStartInfo() {
            this.preStartType = -1;
            this.animationOptimizedFlag = -1;
            this.animationLoadExceptionState = -1;
            this.windowState = 0;
            this.multiWindowEnable = 0;
            this.isActivitySwitchInApp = false;
            this.isStartFromLauncher = true;
            this.executeStartActivity = false;
            this.isUploadAppStart = false;
            this.isPreStart = false;
        }

        public String toString() {
            return "upload app data, lastPackageName = " + this.lastPackageName + " lastActivityName = " + this.lastActivityName + " currentActivityName = " + this.currentActivityName + " lastComponentName = " + this.lastComponentName + " window_mode = " + this.windowState + " multiWindowEnable = " + this.multiWindowEnable + " targetPkg = " + this.packageName + " launchType = " + this.launchType + " inputUpTime = " + this.inputUpTime + " startActivityTime = " + this.startActivityBegin + " firstFrameDuration = " + this.firstFrameDuration + " firstFrameEndTime = " + this.firstFrameEnd + " animStartTime = " + this.animationBegin + " animEndTime = " + this.animationEnd + " frame_real_time = " + this.animationFrameRealTime + " maxFrameInterval = " + this.animationMaxFrameInterval + " optimizedFlag = " + this.animationOptimizedFlag + " loadExceptionState = " + this.animationLoadExceptionState + " isFpsChange = " + this.isFpsChange + " switchType = " + this.activitySwitchType + " exitAnimation = " + this.exitAnimation + " ani_type = " + this.animationType;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void resetData() {
            this.firstFrameDuration = 0L;
            this.firstFrameEnd = 0L;
            this.finishDraw = 0L;
            this.animationBegin = 0L;
            this.animationEnd = 0L;
            this.animationFromSystemUIBegin = 0L;
            this.animationFromSystemUIEnd = 0L;
            this.animationOptimizedFlag = -1;
            this.animationLoadExceptionState = -1;
            this.inputUpTime = 0L;
            this.animationFrameRealTime = 0.0f;
            this.animationMaxFrameInterval = 0.0f;
            this.bindApplicationBegin = 0L;
            this.bindApplicationEnd = 0L;
            this.startActivityBegin = 0L;
            this.launchUpTime = 0L;
            this.launchDownTime = 0L;
            this.executeStartActivity = false;
            this.isStartFromLauncher = true;
            this.isPreStart = false;
            this.isActivitySwitchInApp = false;
        }
    }
}
