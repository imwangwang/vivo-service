package com.vivo.services.qos;

import android.app.AlarmManager;
import android.app.WallpaperInfo;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.os.Process;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.MotionEvent;
import com.android.server.IVivoQosInjector;
import com.android.server.am.HostingRecord;
import com.android.server.am.ProcessRecord;
import com.android.server.am.VivoAmsImpl;
import com.android.server.am.frozen.policy.BenchMarkMode;
import com.android.server.job.JobSchedulerService;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.Task;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.event.VBoostEventManager;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.qos.util.RTUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.util.JniTool;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class QoSInjectorImpl implements IVivoQosInjector {
    private final QoSManager mQoSManager;
    private final VBoostEventManager mVBoostEventManager;

    private QoSInjectorImpl() {
        this.mQoSManager = QoSManager.getInstance();
        this.mVBoostEventManager = new VBoostEventManager(this.mQoSManager);
    }

    public static QoSInjectorImpl getInstance() {
        return QosInjectorImplInstance.INSTANCE;
    }

    public void initialize(Context context) {
        this.mQoSManager.initialize(context);
    }

    public void systemReady(VivoAmsImpl impl) {
        this.mQoSManager.systemReady(impl);
    }

    public void notifyFocusedApp(String pkgName, int uid, int pid) {
        this.mQoSManager.notifyFocusedApp(pkgName, uid, pid);
    }

    public void notifyScrollStatus(int status, int timeout, boolean fromApp) {
        this.mQoSManager.notifyScrollStatus(status, timeout, fromApp);
    }

    public void notifyCameraScene(String sceneName, String pkgName, int sceneType, int timeout) {
    }

    public void notifyFaceUnlockState(String callingPackageName, int callingUid, int callingPid, boolean start, boolean succeeded) {
        this.mQoSManager.notifyFaceUnlockState(callingPackageName, callingUid, callingPid, start, succeeded);
    }

    public void notifyFingerprintAuthenticationState(String callingPackageName, int callingUid, int callingPid, boolean authenticate, boolean justRecord) {
        this.mQoSManager.notifyFingerprintAuthenticationState(callingPackageName, callingUid, callingPid, authenticate, justRecord);
    }

    public void notifyFingerprintVerifyState(boolean start, boolean succeeded) {
        this.mQoSManager.notifyFingerprintVerifyState(start, succeeded);
    }

    public void notifyKeyEvent(KeyEvent event) {
        this.mQoSManager.notifyKeyEvent(event);
    }

    public int ifNeedDelayedStart(String processName) {
        return this.mQoSManager.ifNeedDelayedStart(processName);
    }

    public void notifyRefreshRateMode(int mUserRefreshRateMode) {
        this.mQoSManager.notifyRefreshRateMode(mUserRefreshRateMode);
    }

    public void notifyProcessStart(ProcessRecord app, HostingRecord hostingRecord, Process.ProcessStartResult startResult) {
        this.mQoSManager.notifyProcessStart(app, hostingRecord, startResult);
    }

    public void notifyProcessStartByRms(ProcessInfo pi) {
        this.mQoSManager.notifyProcessStartByRms(pi);
    }

    public void notifyProcessActive(Object app) {
        this.mQoSManager.notifyProcessActive((ProcessRecord) app);
    }

    public void notifiyPreStartApp(String callingPackage, String pkgName, int uid) {
        this.mQoSManager.notifyPreStartApp(callingPackage, pkgName, uid);
    }

    public void notifyPreActivityStart(int displayId, String callingPackage, int callingPid, int callingUid, String pkgName, String activityName, int uid, String processName, String path, ComponentName componentName) {
        this.mQoSManager.notifyPreActivityStart(displayId, callingPackage, callingPid, callingUid, pkgName, activityName, uid, processName, path, componentName);
    }

    public void notifyPreActivityStartEnd(int tid) {
        this.mQoSManager.notifyPreActivityFinish(tid);
    }

    public void notifyActivityStart(int displayId, String launchedFromPackage, int launchedFromUid, int launchedFromPid, String pkgName, int uid, int pid, String processName, String name, ActivityRecord r, int startType) {
        this.mQoSManager.notifyActivityStart(displayId, launchedFromPackage, launchedFromUid, launchedFromPid, pkgName, uid, pid, processName, name, r, startType);
    }

    public void notifyActivityResumed(int displayId, String launchedFromPackage, int launchedFromUid, int launchedFromPid, String pkgName, int uid, int pid, String processName, String name, ActivityRecord r) {
        SceneStateManager.getInstance().setFocusAppActivity(name);
        this.mQoSManager.notifyActivityResumed(displayId, launchedFromPackage, launchedFromUid, launchedFromPid, pkgName, uid, pid, processName, name, r);
    }

    public void notifyActivityPaused(boolean begin) {
        this.mQoSManager.notifyActivityPaused(begin);
    }

    public void notifyActivityIdle(int displayId, String launchedFromPackage, int launchedFromUid, int launchedFromPid, String pkgName, int uid, int pid, String processName, String name, ActivityRecord r) {
        this.mQoSManager.notifyActivityIdle(displayId, pkgName, uid, pid, processName, name, r);
    }

    public void notifyFinishDrawingLocked(int uid, int pid, String pkgName) {
        this.mQoSManager.notifyFinishDrawingLocked(uid, pid, pkgName);
    }

    public void notifyFocusedTaskChanged(int userId, int displayId, Task prevFocusedTask, Task currentFocusedTask, String reason) {
        this.mQoSManager.notifyFocusedTaskChanged(userId, displayId, prevFocusedTask, currentFocusedTask, reason);
    }

    public boolean delayProcStartForQoS(int type, String pkgName, int uid) {
        return this.mQoSManager.delayProcessStartForQoS(type, pkgName, uid);
    }

    public void updateAnimationStatus(String processName, int uid, int pid, String reason, boolean start, boolean fromApp) {
        this.mQoSManager.notifyStartAnimation(processName, uid, pid, reason, start, fromApp);
    }

    public void notifySwipeFromEdge(int position) {
    }

    public void notifyMotionEvent(MotionEvent ev) {
        this.mQoSManager.notifyMotionEvent(ev);
    }

    public void notifyDisplaySize(int width, int height, boolean rotated) {
        this.mQoSManager.notifyDisplaySize(width, height, rotated);
    }

    public void onPreFaceUnlock(int reason, Bundle extras) {
        this.mQoSManager.onPreFaceUnlock(reason, extras);
    }

    public void notifySmartWindowStatus(ActivityRecord r, int windowMode, boolean started, boolean visible) {
        this.mQoSManager.notifySmartWindowStatus(r, windowMode, started, visible);
    }

    public void notifyAudioStateChanged(int uid, int pid, boolean start) {
        this.mQoSManager.notifyAudioStateChanged(uid, pid, start);
    }

    public void notifyRecordStateChanged(int uid, int pid, boolean start) {
        this.mQoSManager.notifyRecordStateChanged(uid, pid, start);
    }

    public void notifyVideoStateChanged(int uid, boolean start) {
        this.mQoSManager.notifyVideoStateChanged(uid, start);
    }

    public void notifyMediaCodecStatus(int uid, int start) {
        this.mQoSManager.notifyMediaCodecStatus(uid, start);
    }

    public void setLockQoS(String param, int index) {
        JniTool.setLockQoS(param, index);
    }

    public void setQoS(String param) {
        JniTool.setQoS(param);
    }

    public void writeFile(String path, String value) {
        JniTool.writeFile(path, value);
    }

    public void notifySmartWindowStatus(int pid, int uid, int windowMode, int windowType, String processName, boolean started) {
        this.mQoSManager.notifySmartWindowStatus(pid, uid, windowMode, windowType, processName, started, false);
    }

    public void notifyExecService(int pid, boolean execFg, ProcessRecord processRecord, boolean begin) {
        this.mQoSManager.notifyExecService(pid, execFg, processRecord, begin);
    }

    public void notifyReceiveBroadcast(int pid, boolean fg, ProcessRecord processRecord, boolean begin) {
        this.mQoSManager.notifyReceiveBroadcast(pid, fg, processRecord, begin);
    }

    public void notifyMonitorInput(int pid, String name, boolean begin) {
        this.mQoSManager.notifyMonitorInput(pid, name, begin);
    }

    public void notifyInputMethodStatus(String pkgName, int uid, boolean isConnected, boolean showing, int reason) {
        this.mQoSManager.notifyInputMethodStatus(pkgName, uid, isConnected, showing, reason);
    }

    public void notifyBootCompleted() {
        this.mQoSManager.notifyBootCompleted();
    }

    public void notifyDeliverAlarm(String pkg, int uid, int type, int flags, boolean wakeup, AlarmManager.AlarmClockInfo alarmClock) {
    }

    public void notifyStartHomeActivity() {
        this.mQoSManager.notifyStartHomeActivity();
    }

    public void notifyRecentAnimationClose() {
        this.mQoSManager.notifyRecentAnimationClose();
    }

    public void notifyAddStartingWindow(boolean start) {
        this.mQoSManager.notifyAddStartingWindow(start);
    }

    public void notifyDex2oatScene(int reason, boolean start) {
        this.mQoSManager.notifyDex2oatScene(reason, start);
    }

    public void notifyCompileState(boolean start) {
        this.mQoSManager.notifyCompileState(start);
    }

    public void notifyFaceTimeState(int state) {
        this.mQoSManager.notifyFaceTimeState(state);
    }

    public void notifyVideoCallState(int state) {
        this.mQoSManager.notifyVideoCallState(state);
    }

    public boolean isHighConcurrencyOrTelephone() {
        return false;
    }

    public void showWindow(int pid, boolean show, String pkgName) {
        this.mQoSManager.showWindow(pid, show, pkgName);
    }

    public void registerScene(int sceneId, ISceneListener listener) {
        this.mQoSManager.registerScene(sceneId, listener);
    }

    public void unRegisterScene(int sceneId, ISceneListener listener) {
        this.mQoSManager.unRegisterScene(sceneId, listener);
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        this.mQoSManager.dump(fd, pw, args);
    }

    public void notifyGPSStateChanged(int uid, boolean start) {
        this.mQoSManager.notifyGPSStateChanged(uid, start);
    }

    public void notifyVirtualDisplayChanged(String pkgName, int uid, boolean start) {
        this.mQoSManager.notifyVirtualDisplayChanged(pkgName, uid, start);
    }

    public void notifyGameStateChanged(String pkg, int pid, int uid, boolean start) {
        this.mQoSManager.notifyGameStateChanged(pkg, pid, uid, start);
    }

    public void notifyGameHangUpStatus(int state, int uid, int pid, boolean start) {
        this.mQoSManager.notifyGameHangUpStatus(state, uid, pid, start);
    }

    public boolean isGameHangUp(int pid) {
        return SceneStateManager.getInstance().isGameHangUp(pid);
    }

    public void notifyScanStateChanged(boolean start) {
        this.mQoSManager.notifyScanStateChanged(start);
    }

    public void reportAppTransitionInfo(String pkg, boolean isSystemApp, int uid, int type, String activityName, int compileReason, int compileFilter, int transitionDelayMs, int startingWindowDelayMs, int bindApplicationDelayMs, int windowsDrawnDelayMs) {
        this.mQoSManager.reportAppTransitionInfo(pkg, isSystemApp, uid, type, activityName, compileReason, compileFilter, transitionDelayMs, startingWindowDelayMs, bindApplicationDelayMs, windowsDrawnDelayMs);
    }

    public void notifyInitJobService(JobSchedulerService service) {
        this.mQoSManager.notifyInitJobService(service);
    }

    public void reportCompileAppInfo(String packageName, boolean isSystemApp, String filter, int source, int failReason) {
        this.mQoSManager.reportCompileAppInfo(packageName, isSystemApp, filter, source, failReason);
    }

    public void notifyStartCompileScene(boolean isBootCompleted) {
        this.mQoSManager.notifyStartCompileScene(isBootCompleted);
    }

    public void reportDexOptEnd(boolean done, int dexOptScene, boolean isForPrimaryDex, int numAll, int numDexOpt, int abortReason, int bbl, int ebl, int bbt, int ebt) {
        this.mQoSManager.reportDexOptEnd(done, dexOptScene, isForPrimaryDex, numAll, numDexOpt, abortReason, bbl, ebl, bbt, ebt);
    }

    public void onProcessDied(ProcessInfo info) {
        this.mQoSManager.onProcessDied(info);
    }

    public boolean isAppInFreeform(String processName, int uid) {
        return this.mQoSManager.isAppInFreeform(processName, uid);
    }

    public boolean inSystemCameraScene() {
        return SceneStateManager.getInstance().hasState(8);
    }

    public boolean isGameProxyApp(String pkgName) {
        return QoSConfigManager.getInstance().isGameProxyApp(pkgName);
    }

    public void setEnableQoS(boolean enable) {
        QoSUtils.setEnableQoS(enable);
    }

    public void setProcessQoS(int pid, int qos, boolean enable) {
        QoSUtils.setProcessQoS(pid, qos, enable);
    }

    public boolean supportQoS() {
        return QoSUtils.SUPPORT_QOS;
    }

    public int getQoSForTid(int tid) {
        return QoSUtils.getQoSForTid(tid);
    }

    public void setThreadQoS(int tid, int qos, boolean enable) {
        QoSUtils.setThreadQoS(tid, qos, enable);
    }

    public void notifyDownLoadState(int uid, boolean isDownload) {
        this.mQoSManager.notifyDownLoadState(uid, isDownload);
    }

    public void notifyEasyShareState(boolean pause) {
        this.mQoSManager.notifyEasyShareState(pause);
    }

    public void notifyExitContinousStart() {
        this.mQoSManager.notifyExitContinueStart();
    }

    public void notifySmartWindowTransitionAnim(boolean begin, int tid, int windowMode, int qosLevel) {
        this.mQoSManager.notifySmartWindowTransitionAnim(begin, tid, windowMode, qosLevel);
    }

    public int reportEvent(int callingUid, int callingPid, String callingPkg, int eventId, boolean begin, Bundle params) {
        return this.mVBoostEventManager.reportEvent(callingUid, callingPid, callingPkg, eventId, begin, params);
    }

    public Bundle onBridge(int callingUid, int callingPid, int bridgeId, boolean begin, Bundle bundle) {
        return this.mVBoostEventManager.onBridge(callingUid, callingPid, bridgeId, begin, bundle);
    }

    public void setQoSTestEnable(boolean enable) {
        this.mQoSManager.setQoSTestEnable(enable);
    }

    public boolean setThreadRT(boolean set, int type, int option, int timeout, int pid, int... tidList) {
        return RTUtils.setThreadRT(set, type, option, timeout, pid, tidList);
    }

    public void onStartSpecificActivity(int uid, String processName) {
        this.mQoSManager.onStartSpecificActivity(uid, processName);
    }

    public String[] getLastHistoryAppRecord(int userId, String pkgName) {
        return this.mQoSManager.getLastHistoryAppRecord(userId, pkgName);
    }

    public boolean isInputBoostEnable(int uid, int pid, String packageName, String className) {
        return this.mQoSManager.isInputBoostEnable(uid, pid, packageName, className);
    }

    public void reportAppNeedDexOpt(String pkgName, boolean isPrior) {
        this.mQoSManager.reportAppNeedDexOpt(pkgName, isPrior);
    }

    public void setConfig(Bundle data) {
        this.mQoSManager.setConfig(data);
    }

    public boolean isInBenchMarkMode() {
        return BenchMarkMode.getInstance().isInBenchmarkMode();
    }

    public boolean isInInterruptScene() {
        return SceneStateManager.isInterruptState();
    }

    private static class QosInjectorImplInstance {
        private static final QoSInjectorImpl INSTANCE = new QoSInjectorImpl();

        private QosInjectorImplInstance() {
        }
    }

    public void reportAppNotCompiled(String packageName) {
        this.mQoSManager.reportAppNotCompiled(packageName);
    }

    public boolean isAppEasyShareNotCompiled(String packageName) {
        return this.mQoSManager.isAppEasyShareNotCompiled(packageName);
    }

    public void notifyCgroupChange(int pid, int group, int oldGroup, String reason, int uid, String pkgName, boolean visible) {
        this.mQoSManager.notifyCgroupStateChange(pid, group, oldGroup, reason, uid, pkgName, visible);
    }

    public void notifyAppStartTime(String packageName, String startTagName, long time, int uid) {
        this.mQoSManager.notifyAppStartTime(packageName, startTagName, time, uid);
    }

    public void notifyAppStartParameter(String packageName, String startTagName, int value, Bundle bundle) {
        this.mQoSManager.notifyAppStartParameter(packageName, startTagName, value, bundle);
    }

    public void notifyChangeMaxMinPolicy(int sceneId, int maxPolicy, int minPolicy) {
        this.mQoSManager.notifyChangeMaxMinPolicy(sceneId, maxPolicy, minPolicy);
    }

    public boolean isAllowActivityStarting(String packageName) {
        boolean isHealthTimeControlOpen = QoSConfigManager.getInstance().isHealthTimeControlOpen();
        boolean isAppLockPackage = false;
        boolean isNeedGmsCheck = false;
        boolean isAndroidAuto = false;
        if (!TextUtils.isEmpty(packageName)) {
            isAppLockPackage = QoSConfigManager.getInstance().isAppLockPackage(packageName);
            if (!DeviceUtils.isOverSea()) {
                isNeedGmsCheck = packageName.startsWith("com.google") || packageName.startsWith("com.android.vending");
                isAndroidAuto = "com.google.android.projection.gearhead".equals(packageName);
            }
        }
        if (isInInterruptScene()) {
            if (!isInInterruptScene() && !isInBenchMarkMode()) {
                return false;
            }
            if (!isHealthTimeControlOpen && !isAppLockPackage && !isNeedGmsCheck && !isAndroidAuto) {
                return false;
            }
        }
        return true;
    }

    public void notifyWallpaperChanged(WallpaperInfo info) {
        this.mQoSManager.notifyWallpaperChanged(info);
    }
}
