package com.android.server.am.frozen;

import android.content.ComponentName;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.IRemoteCallback;
import android.os.Process;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.FtFeature;
import com.android.server.IVivoFrozenInjector;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.ProcessRecord;
import com.android.server.am.RMProcInfo;
import com.android.server.am.frozen.netdata.FrozenDataInfo;
import com.android.server.am.frozen.policy.FrozenImApp;
import com.android.server.am.frozen.policy.FrozenQuicker;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.am.frozen.state.WorkingStateManager;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.vivo.services.freezer.FreezeAppType;
import com.vivo.services.freezer.FreezeStateSupervisor;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.proxy.VivoBinderProxy;
import java.io.PrintWriter;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FrozenInjectorImpl implements IVivoFrozenInjector {
    public static final int MY_PID = Process.myPid();
    private static FrozenInjectorImpl INSTANCE = null;
    private FrozenQuicker mFrozenQuicker = FrozenQuicker.getInstance();
    private WorkingStateManager mWorkingStateManager = WorkingStateManager.getInstance();
    private SystemState mSystemState = SystemState.getInstance();
    private FrozenConfig mFrozenConfig = FrozenConfig.getInstance();
    private FrozenImApp mFrozenIMApp = FrozenImApp.getInstance();
    private boolean mInited = false;
    private int mAccelerometerHandle = -1;

    private FrozenInjectorImpl() {
    }

    public static synchronized FrozenInjectorImpl getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new FrozenInjectorImpl();
        }
        return INSTANCE;
    }

    public void initialize(Context context) {
        this.mFrozenConfig.setAospFrozenSupport(FtFeature.isFeatureSupport("vivo.opt.frozen.am_freeze"));
        this.mFrozenQuicker.initialize(context);
        this.mWorkingStateManager.init(context);
        this.mInited = true;
    }

    public void setHomeProcess(int pid) {
        if (!this.mInited) {
            return;
        }
        this.mFrozenQuicker.setHomeProcess(pid);
    }

    public int getHomeUid() {
        if (!this.mInited) {
            return -1;
        }
        return this.mFrozenQuicker.getHomeUid();
    }

    public void removeProcess(ProcessInfo proc) {
        this.mFrozenQuicker.removeProcess(proc);
    }

    public void addProcess(ProcessInfo proc) {
        this.mFrozenQuicker.addProcess(proc);
    }

    public void addVirtualDisplay(String pkgName, int uid) {
        this.mFrozenQuicker.addVirtualDisplay(pkgName, uid);
    }

    public void removeVirtualDisplay(String pkgName, int uid) {
        this.mFrozenQuicker.removeVirtualDisplay(pkgName, uid);
    }

    public void notifyFrozenSpecial(int type) {
        this.mFrozenConfig.setQuickFrozenEnable(false, 2048L);
    }

    public void reportFreezeStatus(int uid, String procName, int pid, boolean allowFreeze, int procState) {
        if (!this.mInited) {
            return;
        }
        this.mFrozenQuicker.reportFreezeStatusAsync(procName, pid, allowFreeze, procState);
    }

    public void setWorkingState(int model, int state, int uid) {
        if (model == 512) {
            if (state == 1) {
                FrozenImApp.getInstance().handleAlarmEvent(true, uid);
            } else if (state == 0) {
                FrozenImApp.getInstance().handleAlarmEvent(false, uid);
            }
        }
        this.mWorkingStateManager.setState(model, state, uid);
    }

    public void setWorkingState(int model, int state, int uid, String packageName) {
        this.mWorkingStateManager.setState(model, state, uid, packageName);
    }

    public void setWorkingState(int model, int state, int uid, int pid) {
        this.mWorkingStateManager.setState(model, state, uid, pid);
    }

    public void setWorkingStateFromSensor(int state, int uid, int sensor, Context context) {
        if (this.mAccelerometerHandle == -1) {
            SensorManager sm = (SensorManager) context.getSystemService("sensor");
            Sensor sensorAccelerometer = sm.getDefaultSensor(1);
            if (sensorAccelerometer != null) {
                this.mAccelerometerHandle = sensorAccelerometer.getHandle();
            }
        }
        boolean isOverseas = FtBuild.isOverSeas();
        if (!isOverseas || sensor == this.mAccelerometerHandle) {
            this.mWorkingStateManager.setState(isOverseas ? 16777216 : 64, state, uid);
        }
    }

    public void reportWallPaperService(String wallpaperPackage, boolean add) {
        this.mSystemState.reportWallPaperService(wallpaperPackage, add);
    }

    public boolean isWallpaperService(String pkgName) {
        return this.mSystemState.isWallpaperService(pkgName);
    }

    public void setPhoneState(int state) {
    }

    public boolean isAudioOn(int uid, String pkgName) {
        return this.mFrozenQuicker.isAudioOn(uid, pkgName);
    }

    public boolean isCurrentInputMethod(String pkgName) {
        return this.mSystemState.isCurrentInputMethod(pkgName);
    }

    public boolean isInBlackList(String packageName) {
        return this.mFrozenConfig.isInBlackList(packageName);
    }

    public boolean isSystemLikedAppInFrozen(ProcessRecord app) {
        return this.mFrozenConfig.isCtsPackage(app.info.packageName) || (this.mFrozenConfig.getAospFrozenSupport() && SystemState.isTreatAsSystemApp((ProcessInfo) app.getVivoInjectInstance().getRMProcInfo()) && !this.mFrozenQuicker.isManagedSystemApp(app.info.packageName) && app.isSystemOlated);
    }

    public void setQuickFrozenEnable(boolean frozenEnable, long downloadThd) {
        this.mFrozenConfig.setQuickFrozenEnable(frozenEnable, downloadThd);
    }

    public void notifyQuickFrozenPause(boolean pause) {
        this.mSystemState.notifyQuickFrozenPause(pause);
        FreezeAppType.getInstance().notifyEasyShareState(pause);
        QoSInjectorImpl.getInstance().notifyEasyShareState(pause);
    }

    public void notifyUnFreezePerSupport(String type, boolean support) {
        this.mFrozenConfig.notifyUnFreezePerSupport(type, support);
    }

    public void setKeepUnfreezeApp(String callingPkgName, String unFreezePkgName, int unFreezeUid, boolean start) {
        if (!this.mInited) {
            return;
        }
        this.mFrozenQuicker.setKeepUnfreezeApp(callingPkgName, unFreezePkgName, unFreezeUid, start);
    }

    public HashSet<String> getDefaultBackList() {
        return this.mFrozenConfig.getDefaultBackList();
    }

    public void dumpQuickFrozenInformation(PrintWriter pw, String[] args, int opti) {
        if (!this.mInited) {
            return;
        }
        this.mFrozenQuicker.dumpQuickFrozenInformation(pw, args, opti);
    }

    public void reportAnr(RMProcInfo procInfo, String reason) {
        if (!this.mInited) {
            return;
        }
        this.mFrozenQuicker.reportAnr((ProcessInfo) procInfo, reason);
    }

    public boolean setFrozenPkgBlacklist(List<String> pkgNames, int len) {
        return this.mFrozenConfig.setFrozenPkgBlacklist(pkgNames, len);
    }

    public boolean setFrozenPkgWhitelist(List<String> pkgNames, int len) {
        return this.mFrozenConfig.setFrozenPkgWhitelist(pkgNames, len);
    }

    public boolean setPackageList(String type, Bundle data) {
        return this.mFrozenConfig.setPackageList(type, data);
    }

    public void setFrozenFeature(String feature, String value) {
        this.mFrozenConfig.setFrozenFeature(feature, value);
    }

    public void systemReady() {
        this.mFrozenQuicker.systemReady();
        this.mWorkingStateManager.systemReady();
    }

    public void onSessionPlaybackStateChanged(String packageName, int uid, int state) {
        this.mWorkingStateManager.setAudioBufferingState(packageName, uid, state == 6);
    }

    public void addWindow(String pkgName, int uid) {
        this.mFrozenQuicker.addWindow(pkgName, uid);
    }

    public void updateNotification(String pkgName, int uid) {
        this.mFrozenQuicker.updateNotification(pkgName, uid);
    }

    public void updateAppWidget(String pkgName, int uid, boolean add) {
        this.mFrozenQuicker.updateAppWidget(pkgName, uid, add);
    }

    public boolean vPushLongLinkStateChanged(Bundle data, int type) {
        return this.mFrozenIMApp.vPushLongLinkStateChanged(data, type);
    }

    public void registerCallbackForFrozen(IRemoteCallback callback, int type) {
        if (type == 1) {
            this.mFrozenIMApp.registerCallbackForFrozen(callback);
        }
    }

    public void notifyIMFrozenSupport(boolean support) {
        this.mFrozenIMApp.setImFrozenSupport(support);
    }

    public void notifyIMFrozenAlarmSupport(boolean support) {
        this.mFrozenIMApp.notifyIMFrozenAlarmSupport(support);
    }

    public void updateUiSpecialList(int uid, String pkgName) {
        VivoBinderProxy.getInstance().updateUiSpecialList(uid, pkgName);
    }

    public void notifyMuteCheckSupport(boolean support) {
        this.mFrozenConfig.setMuteCheckSupport(support);
    }

    public void setAospFrozenEnable(boolean support) {
        this.mFrozenConfig.setAospFrozenSupport(support);
        VSlog.d("FrozenInjectorImpl", "setAospFrozenEnable support = " + support);
    }

    public void setRmsDumpState(int state, int uid, String packageName) {
        VSlog.d("FrozenInjectorImpl", "setRmsDumpState state = " + state + " uid = " + uid + " packageName = " + packageName);
        this.mWorkingStateManager.setState(4194304, state, uid, packageName);
    }

    public void onSpecialServiceStateChanged(String packageName, String action, int uid, boolean binding) {
        this.mWorkingStateManager.onSpecialServiceStateChanged(packageName, action, uid, binding);
    }

    public void onDeviceAdminStateChanged(String packageName, int uid, boolean enabled) {
        this.mFrozenQuicker.triggerDeviceAdminStateChanged(packageName, uid, enabled);
    }

    public void reportDumpingProcess(int i, String str, boolean z) {
        if (!z) {
            this.mFrozenQuicker.handleThawForSpecialReason(i, str, "dumping");
        }
        this.mWorkingStateManager.setState(VivoLcmBrightnessController.SCENE_GESTURE_END, !z ? 1 : 0, i, str);
    }

    public void notifyBackupState(String str, int i, boolean z) {
        if (!z) {
            this.mFrozenQuicker.handleThawForSpecialReason(i, str, "backing up");
        }
        this.mWorkingStateManager.setState(33554432, !z ? 1 : 0, i, str);
    }

    public boolean isAppInAospFrozenExemptList(ProcessRecord app) {
        return this.mFrozenConfig.isAppInAospFrozenExemptList(app);
    }

    public boolean isAppInVgcFrozenExemptList(ProcessRecord app) {
        return this.mFrozenConfig.isAppInVgcFrozenExemptList(app);
    }

    public boolean isCtsPackage(ProcessRecord app) {
        return this.mFrozenConfig.isCtsPackage(app.info.packageName);
    }

    public void registerBinderStateFunction(Function<Integer, Boolean> function) {
        FreezeStateSupervisor.getInstance().registerBinderStateFunction(function);
    }

    public boolean isInWidgetComponetFrozenExemptList(ComponentName name) {
        return this.mFrozenConfig.isInWidgetComponetFrozenExemptList(name);
    }

    public void onUserSwitch(int userIdentifier) {
        SystemState.getInstance().onUserSwitch(userIdentifier);
    }

    public boolean reportEventToFrozen(int eventType, Bundle message) {
        int callingUid = Binder.getCallingUid();
        if (!isValidCaller(callingUid) || message == null) {
            return false;
        }
        if (SystemState.DEBUG) {
            VSlog.d(FrozenQuicker.TAG, "Event: " + eventType + " from pid: " + Binder.getCallingPid());
        }
        switch (eventType) {
            case 1:
                if (this.mFrozenConfig.isBLEModernUpdateEnabled()) {
                    String packageName = message.getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME);
                    int uid = message.getInt("uid");
                    if (!TextUtils.isEmpty(packageName) && uid > 0) {
                        FreezeStateHelperImpl.getInstance().isKeepFrozen(packageName, uid, "internal app " + Binder.getCallingPid() + " called", callingUid, 100, true, FrozenDataInfo.convertUnfrozenReason(33));
                    }
                    return true;
                }
                break;
            case 2:
                break;
            default:
                return false;
        }
        FrozenConfig.getInstance().setBLEModernUpdateEnabled(message.getBoolean("bluetooth_modern_update", false));
        return true;
    }

    private boolean isValidCaller(int callingUid) {
        return UserHandle.isCore(callingUid);
    }

    public void notifyTTSBindState(int i, int i2, boolean z, String str) {
        this.mWorkingStateManager.setState(1048576, z ? 1 : 0, i);
        this.mFrozenQuicker.notifyTTSServicePackage(i, str, z);
    }

    public boolean shouldSkipAnr(ProcessRecord processRecord) {
        return this.mFrozenQuicker.shouldSkipAnr(processRecord);
    }
}
