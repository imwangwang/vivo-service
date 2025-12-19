package com.vivo.services.rms;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemProperties;
import android.os.Trace;
import android.util.ArraySet;
import android.view.IWindow;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import com.android.server.IVivoRmsInjector;
import com.android.server.RmsKeepQuietListener;
import com.android.server.ServiceThread;
import com.android.server.am.ProcessRecord;
import com.android.server.am.RMProcHelper;
import com.android.server.am.RMProcInfo;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import com.vivo.perf.bigdata.JavaHeapGcWatcher;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.services.freezer.FreezeResourceManager;
import com.vivo.services.freezer.FreezeStateSupervisor;
import com.vivo.services.proxy.game.GameSceneProxyManager;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.appmng.DeathReason;
import com.vivo.services.rms.appmng.namelist.WidgetList;
import com.vivo.services.rms.appmng.oom.OomManager;
import com.vivo.services.rms.cgrp.BinderGroupController;
import com.vivo.services.rms.cgrp.CgrpController;
import com.vivo.services.rms.cgrp.CgrpUtils;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PromotionSettings;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.WindowRequestManager;
import com.vivo.services.rms.freezer.AppQuickFreezer;
import com.vivo.services.rms.memcg.AppMemcgController;
import com.vivo.services.rms.proxy.VivoBinderProxy;
import com.vivo.services.rms.sp.SpManagerImpl;
import vivo.app.vivocast.VivoCastManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class RmsInjectorImpl implements IVivoRmsInjector {
    public static final int MY_PID = Process.myPid();
    private static final boolean USE_GLOBAL_INPUT = SystemProperties.getBoolean("persist.debug.use_global_input", false);
    String TAG;
    private Context mContext;
    private Handler mHandler;
    private boolean mInited;
    private Looper mLooper;
    private boolean mMonkeyState;

    private static class Instance {
        private static final RmsInjectorImpl INSTANCE = new RmsInjectorImpl();

        private Instance() {
        }
    }

    private RmsInjectorImpl() {
        this.mMonkeyState = false;
        this.mInited = false;
        this.TAG = "RMS-Preload";
        ServiceThread thread = new ServiceThread("rms_main", -8, false);
        thread.start();
        this.mLooper = thread.getLooper();
        this.mHandler = new Handler(this.mLooper);
        QoSInjectorImpl.getInstance().setThreadQoS((int) thread.getId(), 160, true);
    }

    public static RmsInjectorImpl getInstance() {
        return Instance.INSTANCE;
    }

    public void initialize(Context context) {
        SpManagerImpl.getInstance().initialize(context);
        RMProcHelper.initialize();
        RMServer.publish(context);
        CgrpController.getInstance().initialize();
        AppManager.getInstance().initialize(this.mLooper);
        AppQuickFreezer.getInstance().publish(context);
        FreezeResourceManager.getInstance().initialize(context);
        AppMemcgController.getInstance().initialize(context);
        RmsSceneProxy.getInstance().initialize(this.mLooper);
        RmsKillingSkipServer.getInstance().initialize(this.mLooper);
        AppGcWaitListener.getInstance().initialize(context);
        this.mContext = context;
        this.mInited = true;
    }

    public void startCoreServices() {
        SpManagerImpl.getInstance().publish();
    }

    public void startOtherServices() {
        SpManagerImpl.getInstance().startSps();
    }

    public void systemReady() {
        SpManagerImpl.getInstance().systemReady();
        Config.onSystemReady();
        RMServer.getInstance().startRms();
        BinderGroupController.getInstance().onSystemReady();
        GameOptManager.resetStatus();
        JavaHeapGcWatcher.addGcWatcher(new Runnable() { // from class: com.vivo.services.rms.RmsInjectorImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                JavaHeapGcWatcher.getInstance().dealGC();
            }
        });
    }

    public static RmsInjectorImpl self() {
        return getInstance();
    }

    public void notifyRmsActivityStart2(int displayId, int callingUid, int callingPid, int requestUid, int requestPid, String requestPkgName, String requestProcName, String requestComponentName, boolean finished, boolean timeout, long launchLatencyMs) {
        String str = this.TAG;
        Integer numValueOf = Integer.valueOf(displayId);
        Integer numValueOf2 = Integer.valueOf(callingUid);
        Integer numValueOf3 = Integer.valueOf(callingPid);
        Integer numValueOf4 = Integer.valueOf(requestUid);
        Integer numValueOf5 = Integer.valueOf(requestPid);
        String str2 = "";
        String str3 = (finished && timeout) ? "timeout" : "";
        if (finished) {
            str2 = "took " + launchLatencyMs + "ms";
        }
        VSlog.d(str, String.format("displayId=%d, callingUid=%d, callingPid=%d, requestUid=%d, requestPid=%d, requestPkgName=%s, requestProcName=%s, requestComponentName=%s %s %s %s.", numValueOf, numValueOf2, numValueOf3, numValueOf4, numValueOf5, requestPkgName, requestProcName, requestComponentName, str3, str2, finished ? "finished" : "starter"));
        FreezeStateSupervisor.getInstance().onActivityStart(displayId, callingUid, callingPid, requestUid, requestPid, requestPkgName, requestProcName, finished);
        if (!finished) {
            ProcessInfo pi = AppManager.getInstance().getProcessInfo(requestUid, requestProcName);
            if (pi != null) {
                BinderGroupController.getInstance().setProcessGroup(pi, 2);
            }
            if (displayId == 0 && pi != null) {
                GameOptManager.onActivityStart(requestUid, requestPid, requestPkgName, requestProcName, pi);
            }
        }
        EventDispatcher.getInstance().onActivityStart(displayId, callingUid, callingPid, requestUid, requestPid, requestPkgName, requestProcName, requestComponentName, finished, timeout, launchLatencyMs);
    }

    public RMProcInfo newProcInfo(ProcessRecord parent, int uid, String pkgName, int flags, String procName, String primaryCpuAbi) {
        return new ProcessInfo(parent, uid, pkgName, flags, procName, primaryCpuAbi);
    }

    public void addProcess(RMProcInfo pi) {
        if (pi.mPid > 0) {
            AppManager.getInstance().add((ProcessInfo) pi);
        }
    }

    public void removeProcess(RMProcInfo pi) {
        if (pi.mPid > 0) {
            DeathReason.fillReason((ProcessInfo) pi);
            AppManager.getInstance().remove((ProcessInfo) pi);
        }
    }

    public void addDepPkg(RMProcInfo pi, String pkg) {
        AppManager.getInstance().addDepPkg((ProcessInfo) pi, pkg);
    }

    public void addPkg(RMProcInfo pi, String pkg) {
        AppManager.getInstance().addPkg((ProcessInfo) pi, pkg);
    }

    public void modifyOomAdj(ProcessRecord app) {
        OomManager.getInstance().modifyOomAdj(app);
    }

    public void applyOomAdjLocked(ProcessRecord app) {
        boolean z;
        boolean adjChanged;
        boolean procStateChanged;
        int group;
        ProcessInfo pi = (ProcessInfo) RMProcHelper.getInfo(app);
        if (pi != null) {
            int curAdj = RMProcHelper.getInt(app, 0);
            int curProcState = RMProcHelper.getInt(app, 2);
            int curSchedGroup = RMProcHelper.getInt(app, 1);
            int oldSchedGroup = RMProcHelper.getInt(app, 14);
            String curAdjType = RMProcHelper.getString(app, 10);
            boolean foregroundActivities = RMProcHelper.getBoolean(app, 5);
            boolean foregroundServices = RMProcHelper.getBoolean(app, 6);
            int adjSource = RMProcHelper.getInt(app, 3);
            boolean hasActivity = RMProcHelper.getBoolean(app, 8);
            ArraySet<?> svcs = RMProcHelper.getArraySet(app, 9);
            AppManager appmng = AppManager.getInstance();
            synchronized (appmng) {
                if (!foregroundActivities) {
                    try {
                        z = "pers-top-activity".equals(curAdjType);
                    } catch (Throwable th) {
                        throw th;
                    }
                }
                appmng.setFgActivityLocked(pi, z);
                appmng.setFgServiceLocked(pi, foregroundServices);
                appmng.setHasActivityLocked(pi, hasActivity);
                appmng.setHasServiceLocked(pi, svcs.size() > 0);
                appmng.setPausingLocked(pi, curAdjType != null && curAdjType.contains("pause"));
                appmng.setOomLocked(pi, adjSource);
                adjChanged = appmng.setAdjLocked(pi, curAdj);
                procStateChanged = appmng.setCurProcState(pi, curProcState);
                appmng.setAdjTypeLocked(pi, curAdjType);
                appmng.setSchedGroupLocked(pi, curSchedGroup);
                group = BinderGroupController.getInstance().computeGroupLocked(pi);
            }
            if (adjChanged) {
                FreezeStateSupervisor.getInstance().onProcessAdjChanged(pi, curAdj);
            }
            if (procStateChanged) {
                FreezeStateSupervisor.getInstance().onProcessStateChanged(pi, curSchedGroup);
            }
            BinderGroupController.getInstance().setProcessGroup(pi, group);
            if (curSchedGroup != oldSchedGroup || adjChanged || procStateChanged) {
                CgrpController.getInstance().applyCgrpPolicy(pi);
            }
        }
    }

    public void updateOomAdjLocked() {
        AppManager.getInstance().applyPenddings();
    }

    public boolean isMonkey() {
        return this.mMonkeyState;
    }

    public String getPkgNameByPid(int pid) {
        ProcessInfo info = AppManager.getInstance().getProcessInfo(pid);
        if (info != null) {
            return info.mPkgName;
        }
        return String.valueOf(pid);
    }

    public RMProcInfo getProcByPid(int pid) {
        return AppManager.getInstance().getProcessInfo(pid);
    }

    public boolean isRefreshRateAdjusterSupported() {
        return GlobalConfigs.isFeatureSupportedV2();
    }

    public boolean isCgrpFeatureEnable() {
        return CgrpUtils.isFeatureEnable();
    }

    public String wrapReason(String reason, int callingPid) {
        if (callingPid <= 0 || callingPid == MY_PID) {
            return reason;
        }
        String pkgName = getPkgNameByPid(callingPid);
        return reason + " by " + pkgName;
    }

    public void addWidget(String pkg) {
        if (this.mInited) {
            WidgetList.addWidget(pkg);
        }
    }

    public void removeWidget(String pkg) {
        if (this.mInited) {
            WidgetList.removeWidget(pkg);
        }
    }

    public void addVirtualDisplay(String pkgName, int uid) {
        if (this.mInited) {
            AppManager.getInstance().addVirtualDisplay(pkgName, uid);
            QoSInjectorImpl.getInstance().notifyVirtualDisplayChanged(pkgName, uid, true);
        }
    }

    public void removeVirtualDisplay(String pkgName, int uid, int displayId) {
        if (this.mInited) {
            AppManager.getInstance().removeVirtualDisplay(pkgName, uid);
            QoSInjectorImpl.getInstance().notifyVirtualDisplayChanged(pkgName, uid, false);
            if (VivoCastManager.isUIPreloadDisplay(displayId)) {
                PreloadedAppRecordMgr.getInstance().clearUiPreloadMute();
            }
        }
    }

    public void updateWindowFocus(int displayId, WindowState newFocus, WindowState oldFocus) {
        if (this.mInited) {
            AppManager.getInstance().updateWindowFocus(newFocus, oldFocus);
            WindowRequestManager.getInstance().updateFocus(displayId, newFocus, oldFocus);
        }
    }

    public void applyWindowRefreshRate(int displayId) {
        if (this.mInited) {
            WindowRequestManager.getInstance().applyWindowRefreshRate(displayId);
        }
    }

    public void setRmsPreload(String pkgName, int uid, boolean isRmsPreload, boolean keepQuiet) {
        if (this.mInited) {
            PreloadedAppRecordMgr.getInstance().setRmsPreload(pkgName, uid, isRmsPreload, keepQuiet);
        }
    }

    public boolean isRmsPreload(String pkgName, int uid) {
        if (!this.mInited) {
            return false;
        }
        return PreloadedAppRecordMgr.getInstance().isRmsPreload(pkgName, uid);
    }

    public boolean isRmsPreload(int pid, int uid) {
        RMProcInfo rmp;
        if (this.mInited && (rmp = getProcByPid(pid)) != null) {
            return PreloadedAppRecordMgr.getInstance().isRmsPreload(rmp.mPkgName, uid);
        }
        return false;
    }

    public boolean isRmsUIPreload(String pkgName, int uid) {
        if (!this.mInited) {
            return false;
        }
        return PreloadedAppRecordMgr.getInstance().isRmsUIPreload(pkgName, uid);
    }

    public void updateGameScene(String pkg, int pid, boolean state) {
        if (this.mInited && isCgrpFeatureEnable()) {
            AppManager.getInstance().requestUpdateCgrp("game-scene");
        }
        if (!state) {
            GameSceneProxyManager.onGameExit();
        }
    }

    public long onTransitionStart(int displayId, int syncId, int type, String reason) {
        if (GlobalConfigs.isFeatureSupported()) {
            return WindowRequestManager.getInstance().onTransitionStart(displayId, reason, 0);
        }
        return 0L;
    }

    public void onTransitionEnd(long handle, int syncId) {
        if (GlobalConfigs.isFeatureSupported()) {
            WindowRequestManager.getInstance().releaseRefreshRate(handle);
        }
    }

    public long acquireRefreshRate(String sceneName, String reason, int fps, int priority, int duration, int forWho, String pkgName) {
        if (GlobalConfigs.isFeatureSupported()) {
            return WindowRequestManager.getInstance().acquireRefreshRate(sceneName, reason, fps, priority, duration, forWho, pkgName);
        }
        return -1L;
    }

    public void releaseRefreshRate(long handle) {
        if (GlobalConfigs.isFeatureSupported()) {
            WindowRequestManager.getInstance().releaseRefreshRate(handle);
        }
    }

    public void showWindow(int pid, WindowState win) {
        ProcessInfo pi;
        if (this.mInited && (pi = AppManager.getInstance().addWindow(pid, win)) != null) {
            WindowRequestManager.getInstance().addWindow(pi, win);
        }
    }

    public void hideWindow(int pid, WindowState win) {
        if (this.mInited) {
            ProcessInfo pi = AppManager.getInstance().removeWindow(pid, win);
            WindowRequestManager.getInstance().removeWindow(pi, win);
        }
    }

    public void addWindow(int pid, WindowState win) {
        ProcessInfo pi;
        if (this.mInited && (pi = AppManager.getInstance().getProcessInfo(pid)) != null && !pi.hasShownUi()) {
            VivoBinderProxy.getInstance().reportHasShownUi(pid);
        }
    }

    public boolean needKeepQuiet(int pid, int uid, int flag) {
        if (!this.mInited) {
            return false;
        }
        return PreloadedAppRecordMgr.getInstance().needKeepQuiet(pid, uid, flag);
    }

    public boolean needKeepQuiet(String pkgName, int userId, int uid, int flag) {
        if (!this.mInited) {
            return false;
        }
        return PreloadedAppRecordMgr.getInstance().needKeepQuiet(pkgName, userId, uid, flag);
    }

    public void setNeedKeepQuiet(int pid, int uid, boolean keepQuiet) {
        if (this.mInited) {
            PreloadedAppRecordMgr.getInstance().setNeedKeepQuiet(pid, uid, keepQuiet);
        }
    }

    public void setNeedKeepQuiet(String pkgName, int userId, int uid, boolean keepQuiet) {
        if (this.mInited) {
            PreloadedAppRecordMgr.getInstance().setNeedKeepQuiet(pkgName, userId, uid, keepQuiet);
        }
    }

    public void registerListener(RmsKeepQuietListener listener) {
        if (this.mInited) {
            PreloadedAppRecordMgr.getInstance().registerListener(listener);
        }
    }

    public void unRegisterListener(RmsKeepQuietListener listener) {
        if (this.mInited) {
            PreloadedAppRecordMgr.getInstance().unRegisterListener(listener);
        }
    }

    public void setMonkeyState(boolean z) {
        if (this.mInited && this.mMonkeyState != z) {
            EventDispatcher.getInstance().setMonkeyState(z ? 1 : 0);
            this.mMonkeyState = z;
        }
    }

    public void setHomeProcess(int homeProcessPid) {
        AppManager.getInstance().setHomeProcessPid(homeProcessPid);
    }

    public Bundle getAppCoreSettings(ProcessRecord app, Bundle coreSettings, ApplicationInfo info, String procName) {
        ProcessInfo pi = app != null ? (ProcessInfo) RMProcHelper.getInfo(app) : null;
        VspaConfigs.initAppCoreSettings(pi, coreSettings, info);
        PromotionSettings.initAppCoreSettings(pi, coreSettings, info);
        return coreSettings;
    }

    public Handler getHandler() {
        return this.mHandler;
    }

    public Context getContext() {
        return this.mContext;
    }

    public boolean isGamePlayingNow() {
        return GameOptManager.isGamePlaying();
    }

    public boolean isGameSceneOpt() {
        return CgrpUtils.isGameSceneOpt();
    }

    public int getGamingUid() {
        return GameOptManager.getGamingUid();
    }

    public Looper getLooper() {
        return this.mLooper;
    }

    public boolean procCanBeKilledForRms(ProcessRecord proc, int reasonCode) {
        if (this.mInited && proc != null && proc.info != null) {
            return RmsKillingSkipServer.getInstance().isPkgCanBeKilledForRms(proc.info.packageName, reasonCode);
        }
        return true;
    }

    public void setAlwaysRespectAppRequestedMode(boolean enabled) {
        RefreshRateAdjuster.getInstance().setAlwaysRespectAppRequestedMode(enabled);
    }

    public void setModeSwitchingType(int newValue) {
        RefreshRateAdjuster.getInstance().setModeSwitchingType(newValue);
    }

    public void onScreenBrightnessChanged(int displayId, float screenBrightness, int screenState) {
        if (SensorConfig.supportUnifiedMapping()) {
            screenBrightness = SensorConfig.nitFloat2Algo(screenBrightness);
        }
        int brightness = SensorConfig.algoFloatMap255(SensorConfig.lcm2Algo(SensorConfig.algo2Lcm4Light(screenBrightness)));
        if (brightness <= 0) {
            brightness = 0;
        }
        GlobalConfigs.onScreenBrightnessChanged(displayId, brightness, screenState);
    }

    public boolean rejectDisplayMode(SurfaceControl.DisplayMode mode) {
        return RefreshRateAdjuster.getInstance().rejectDisplayMode(mode);
    }

    public void onInterceptKeyBeforeQueueing(KeyEvent event, int policyFlags) {
        if (!USE_GLOBAL_INPUT) {
            RefreshRateAdjuster.getInstance().notifyInputEvent(event);
        }
    }

    public void onMotionEventBeforeQueueing(MotionEvent event) {
        if (!USE_GLOBAL_INPUT) {
            try {
                Trace.traceBegin(4L, "onMotionEventBeforeQueueing");
                RefreshRateAdjuster.getInstance().notifyInputEvent(event);
            } finally {
                Trace.traceEnd(4L);
            }
        }
    }

    public void updateNonHighRefreshRatePackage(String packageName, boolean added) {
        WindowRequestManager.getInstance().updateNonHighRefreshRatePackage(packageName, added);
    }

    public void onProcessExceptionOccurred(int exceptionId, int uid, int pid, Bundle extra) {
        if (!this.mInited || uid <= 0 || pid <= 0 || extra == null) {
            return;
        }
        EventDispatcher.getInstance().onProcessExceptionOccurred(exceptionId, uid, pid, extra);
    }

    public boolean isNeedRespectApp(String packageName) {
        return GlobalConfigs.isNeedRespectApp(packageName);
    }

    public void notifySurfaceViewChange(IWindow window, boolean visible, Rect frame, String blastSc) {
        if (blastSc == null) {
            return;
        }
        String activityName = "";
        int startIndex = blastSc.indexOf("[");
        int endIndex = blastSc.indexOf("]");
        if (startIndex < endIndex) {
            activityName = blastSc.substring(startIndex + 1, endIndex);
        }
        if (GlobalConfigs.isDebug()) {
            VLog.d(this.TAG, "notifySurfaceViewChange, activityName[" + activityName + "], width[" + frame.width() + "], height[" + frame.height() + "]");
        }
        if (GlobalConfigs.ADJUST_ACTIVITY_FPS_BY_ORIENTATION.contains(activityName)) {
            WindowRequestManager.getInstance().notifySurfaceViewChange(activityName, frame.width(), frame.height());
        }
    }
}
