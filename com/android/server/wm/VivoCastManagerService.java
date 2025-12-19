package com.android.server.wm;

import android.app.ActivityManagerInternal;
import android.app.ActivityOptions;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.hardware.usb.AccessoryFilter;
import android.hardware.usb.UsbAccessory;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.ResultReceiver;
import android.os.SystemProperties;
import android.provider.Settings;
import android.view.IWindow;
import android.view.InputEvent;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.inputmethod.CursorAnchorInfo;
import com.android.internal.inputmethod.IRemoteInputConnection;
import com.android.server.LocalServices;
import com.android.server.SystemService;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.ProcessRecord;
import com.android.server.display.DisplayDevice;
import com.android.server.display.DisplayPowerControllerInterface;
import com.android.server.display.LogicalDisplay;
import com.android.server.inputmethod.ClientState;
import com.android.server.wm.ActivityStarter;
import com.android.server.wm.LaunchParamsController;
import com.android.server.wm.RootWindowContainer;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import vivo.app.vivocast.IGptCallback;
import vivo.app.vivocast.ITransitionCompatCallback;
import vivo.app.vivocast.IVivoActivityObserver;
import vivo.app.vivocast.IVivoCarCallback;
import vivo.app.vivocast.IVivoCastActivityController;
import vivo.app.vivocast.IVivoCastManager;
import vivo.app.vivocast.IVivoDragEventListener;
import vivo.app.vivocast.IVivoFocusedWindowObserver;
import vivo.app.vivocast.IVivoSystemEventCallback;
import vivo.app.vivocast.VivoCastUtils;
import vivo.util.CastLog;

/* loaded from: classes.dex */
public class VivoCastManagerService extends IVivoCastManager.Stub {
    private static final String TAG = "CastService";
    private static final int VIVO_CAST_DISPLAY_VERSION = 101;
    private ActivityManagerInternal mActivityManagerInternal;
    private ActivityTaskManagerInternal mActivityTaskManagerInternal;
    public ActivityManagerService mAms;
    public ActivityTaskManagerService mAtms;
    public Context mContext;
    private WindowManagerGlobalLock mGlobalLock;
    public RootWindowContainer mRoot;
    private final Object mSystemLock;
    private VivoCastConfigManager mVivoCastConfigManager;
    private VivoCastManagerPolicy mVivoCastManagerPolicy;
    private VivoCastModuleImpl mVivoCastModuleImpl;
    private VivoCastProcessController mVivoCastProcessController;
    private VivoEasyShareManager mVivoEasyShareManager;
    private VivoSystemEventHelper mVivoSystemEventHelper;
    private WindowManagerInternal mWindowManagerInternal;
    public WindowManagerService mWms;
    private boolean sSystemReady;

    public static final class Lifecycle extends SystemService {
        private final VivoCastManagerService mService;

        public Lifecycle(Context context) {
            super(context);
            this.mService = new VivoCastManagerService(context);
        }

        public void onStart() {
            LocalServices.addService(VivoCastManagerInternal.class, new VivoCastManagerInternal() { // from class: com.android.server.wm.VivoCastManagerService.Lifecycle.1
                public boolean isSystemReady() {
                    return Lifecycle.this.mService.isSystemReady();
                }

                public void deliverDisplayEvent(int displayId, int event) {
                    Lifecycle.this.mService.mVivoCastManagerPolicy.deliverDisplayEvent(displayId, event);
                }

                public int assignDisplayIdForCast(String pkg, String name, int nonDefaultDisplayId) {
                    return Lifecycle.this.mService.mVivoCastManagerPolicy.assignDisplayIdForCast(pkg, name, nonDefaultDisplayId);
                }

                public void processAddOrRemove(Task task, boolean add) {
                }

                public boolean ignoreRequestPermission(String packageName) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.ignoreRequestPermission(packageName);
                }

                public boolean accessoryMatches4CarNetworking(Context context, UsbAccessory accessory) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.accessoryMatches4CarNetworking(context, accessory);
                }

                public boolean matchSpecialAccessory(ArrayList<AccessoryFilter> accessoryFilters, String packageName) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.matchSpecialAccessory(accessoryFilters, packageName);
                }

                public boolean notifyAccessoryDetached(Context context, UsbAccessory accessory) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.notifyAccessoryDetached(context, accessory);
                }

                public void noteProcessExit(ProcessRecord proc) {
                    Lifecycle.this.mService.mVivoCastProcessController.noteProcessExit(proc);
                }

                public void updateVivoActivityState(ActivityRecord activity, int state) {
                    Lifecycle.this.mService.mVivoCastProcessController.updateVivoActivityState(activity, state);
                }

                public void noteDisplayChanged(ActivityRecord record, DisplayContent dc, DisplayContent prev) {
                    Lifecycle.this.mService.mVivoCastProcessController.noteDisplayChanged(record, dc, prev);
                }

                public void noteTaskDisplayChanged(Task task, int sourceId, int targetId) {
                    Lifecycle.this.mService.mVivoCastProcessController.noteTaskDisplayChanged(task, sourceId, targetId);
                }

                public void mirrorDisplay(int displayId) {
                    Lifecycle.this.mService.mVivoCastProcessController.mirrorDisplay(displayId);
                }

                public boolean startActivityForFreeform(ActivityStarter starter, Intent intent, ActivityOptions options) {
                    return Lifecycle.this.mService.mVivoCastProcessController.startActivityForFreeform(starter, intent, options);
                }

                public boolean startActivityForCast(ActivityStarter starter, ActivityRecord sourceRecord, ActivityRecord reusedActivity, Intent intent) {
                    return Lifecycle.this.mService.mVivoCastProcessController.startActivityForCast(starter, sourceRecord, reusedActivity, intent);
                }

                public TaskDisplayArea getCastLaunchTaskDisplayArea(int displayId, LaunchParamsController.LaunchParams launchParams) {
                    return Lifecycle.this.mService.mVivoCastProcessController.getCastLaunchTaskDisplayArea(displayId, launchParams);
                }

                public void anyRecentTaskForCast(Task task, ActivityOptions aOptions) {
                    Lifecycle.this.mService.mVivoCastProcessController.anyRecentTaskForCast(task, aOptions);
                }

                public RootWindowContainer.SleepToken getSpecTokenForDisplay(int displayId) {
                    return Lifecycle.this.mService.mVivoCastProcessController.getSpecTokenForDisplay(displayId);
                }

                public TaskDisplayArea getCastPreferredDisplayArea(ActivityRecord activityRecord) {
                    return Lifecycle.this.mService.mVivoCastProcessController.getCastPreferredDisplayArea(activityRecord);
                }

                public int shouldSleepForCast(int displayId, int taskCount) {
                    return Lifecycle.this.mService.mVivoCastProcessController.shouldSleepForCast(displayId, taskCount);
                }

                public int rotationForCast(DisplayContent displayContent) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.rotationForCast(displayContent);
                }

                public void notifyDisplayRemoved(int displayId) {
                    Lifecycle.this.mService.mVivoCastProcessController.notifyDisplayRemoved(displayId);
                }

                public void adjustOomForCast(ProcessRecord app) {
                    Lifecycle.this.mService.mVivoCastProcessController.adjustOomForCast(app);
                }

                public void updateProcessDisplayInfo(ActivityRecord activity) {
                    Lifecycle.this.mService.mVivoCastProcessController.updateProcessDisplayInfo(activity);
                }

                public void adjustConfigIfNeed(ActivityRecord r, Configuration globalConfiguration, Configuration overrideConfiguration) {
                    Lifecycle.this.mService.mVivoCastProcessController.adjustConfigIfNeed(r, globalConfiguration, overrideConfiguration);
                }

                public void setCastOrientation(int displayId, int requestedOrientation) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.setCastOrientation(displayId, requestedOrientation);
                }

                public int getCastOrientation(int displayId) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.getCastOrientation(displayId);
                }

                public void setRequestedOrientation(ActivityRecord r, int requestedOrientation) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.setRequestedOrientation(r, requestedOrientation);
                }

                public boolean isSkipPackage(int callingUid, int callingPid, int displayId) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.isSkipPackage(callingUid, callingPid, displayId);
                }

                public int registerVirtualDisplayInfo(String pkg, String name, int flags) {
                    return Lifecycle.this.mService.mVivoCastManagerPolicy.registerVirtualDisplayInfo(pkg, name, flags);
                }

                public boolean removeDisplayAreaForCast(Task task, TaskDisplayArea fromDisplayArea, TaskDisplayArea toDisplayArea) {
                    return Lifecycle.this.mService.mVivoCastProcessController.removeDisplayAreaForCast(task, fromDisplayArea, toDisplayArea);
                }

                public void recordInputMethodUid(String packageName, int displayId) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.recordInputMethodUid(packageName, displayId);
                }

                public Intent cloneImeBindingIntent(int displayId, Intent intent) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.cloneImeBindingIntent(displayId, intent);
                }

                public int currentInputMethodDisplay(int uid) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.currentInputMethodDisplay(uid);
                }

                public String switchInputMethodId(int displayId, String curMethodId) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.switchInputMethodId(displayId, curMethodId);
                }

                public boolean isCarInputMethod(String methodId) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.isCarInputMethod(methodId);
                }

                public boolean shouldSkipRelaunchForCast(ActivityRecord activity, int changes, int allChanges) {
                    return Lifecycle.this.mService.mVivoCastProcessController.shouldSkipRelaunchForCast(activity, changes, allChanges);
                }

                public void adjustNightModeForCast(int displayId, Configuration config) {
                    Lifecycle.this.mService.mVivoCastProcessController.adjustNightModeForCast(displayId, config);
                }

                public void leaveCastFocusedMode() {
                    Lifecycle.this.mService.mVivoCastProcessController.leaveCastFocusedMode();
                }

                public void notifyFocusedWindowChanged() {
                    Lifecycle.this.mService.mVivoCastProcessController.notifyFocusedWindowChanged();
                }

                public void updateWpcDisplay(WindowProcessController proc, boolean update) {
                    Lifecycle.this.mService.mVivoCastProcessController.updateWpcDisplay(proc, update);
                }

                public boolean isForceBrightnessOff(int displayId) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.isForceBrightnessOff(displayId);
                }

                public void setPowerModeForCast(int displayId) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.setPowerModeForCast(displayId);
                }

                public void addDisplayPowerState(int displayId, DisplayPowerControllerInterface dpc) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.addDisplayPowerState(displayId, dpc);
                }

                public boolean handleForceBrightnessOff(boolean off) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.handleForceBrightnessOff(off);
                }

                public boolean interceptPowerKeyDown() {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.interceptPowerKeyDown();
                }

                public boolean interceptPowerKeyUp() {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.interceptPowerKeyUp();
                }

                public void notifySecureWindowChanged(boolean isSecure) {
                    Lifecycle.this.mService.mVivoSystemEventHelper.notifySecureWindow();
                }

                public void notifySurfaceChanged(String packagename) {
                    Lifecycle.this.mService.mVivoSystemEventHelper.notifySurfaceChanged();
                }

                public void notifyWindowDrawnIfNeeded(WindowState win) {
                    Lifecycle.this.mService.mVivoSystemEventHelper.notifyWindowDrawnIfNeeded(win);
                }

                public void notifyLightStatusBarAppearanceIfNeeded(WindowState win, int appearance) {
                    Lifecycle.this.mService.mVivoSystemEventHelper.notifyLightStatusBarAppearanceIfNeeded(win, appearance);
                }

                public void notifyTransitionFinished(Transition tr) {
                    Lifecycle.this.mService.mVivoSystemEventHelper.notifyTransitionFinished(tr);
                }

                public boolean shouldSkipSoftwareLock(ActivityOptions checkedOptions, String callingPackage, int callingUid) {
                    return Lifecycle.this.mService.mVivoCastProcessController.shouldSkipSoftwareLock(checkedOptions, callingPackage, callingUid);
                }

                public boolean skipFirewall(boolean isCallerVisible, ActivityOptions checkedOptions, String callingPackage, int callingUid) {
                    return Lifecycle.this.mService.mVivoCastProcessController.skipFirewall(isCallerVisible, checkedOptions, callingPackage, callingUid);
                }

                public void handleAppCrashTooMuch(ProcessRecord app) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.handleAppCrashTooMuch(app);
                }

                public void snapshotForCast(ActivityRecord activity) {
                    Lifecycle.this.mService.mVivoCastProcessController.snapshotForCast(activity);
                }

                public int blockActivityStartByController(ActivityRecord r, int preferredDisplayId) {
                    return Lifecycle.this.mService.mVivoCastProcessController.blockActivityStartByController(r, preferredDisplayId);
                }

                public void notifyWindowDrawn(WindowState w) {
                    Lifecycle.this.mService.mVivoSystemEventHelper.notifyWindowDrawn(w);
                }

                public void notifyExitingActivityResumed(ActivityRecord r) {
                    Lifecycle.this.mService.mVivoCastProcessController.notifyExitingActivityResumed(r);
                }

                public void addForRecentTask(Task task) {
                    Lifecycle.this.mService.mVivoCastProcessController.addForRecentTask(task);
                }

                public void takeScreenshot() {
                    Lifecycle.this.mService.mVivoSystemEventHelper.notifySnapshots();
                }

                public boolean adjustCastAppConfiguration(WindowProcessController app, Configuration tmpConfig) {
                    return Lifecycle.this.mService.mVivoCastProcessController.adjustCastAppConfiguration(app, tmpConfig);
                }

                public int adjustDisplayIdForCast(Session session, IWindow client, int displayId) {
                    return Lifecycle.this.mService.mVivoCastProcessController.adjustDisplayIdForCast(session, client, displayId);
                }

                public void noteWindowAdded(int displayId, WindowState win) {
                    Lifecycle.this.mService.mVivoCastProcessController.noteWindowAdded(displayId, win);
                }

                public boolean blockedForAdbShell(PrintWriter pw, Intent intent) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.blockedForAdbShell(pw, intent);
                }

                public boolean isSpecificDisplayDevice(DisplayDevice device, int flag) {
                    return Lifecycle.this.mService.mVivoCastManagerPolicy.isSpecificDisplayDevice(device, flag);
                }

                public boolean isAITaskRunning() {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.isAITaskRunning();
                }

                public boolean isAppInAITask(WindowContainer container) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.isAppInAITask(container);
                }

                public boolean isWindowInAITask(IBinder windowToken) {
                    return Lifecycle.this.mService.mVivoCastProcessController.isWindowInAITask(windowToken);
                }

                public void notifyActivityRelaunch(ActivityRecord r) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.notifyActivityRelaunch(r);
                }

                public IBinder getTopWindowTokenInDisplay(int displayId) {
                    return Lifecycle.this.mService.mVivoCastProcessController.getTopWindowTokenInDisplay(displayId);
                }

                public Animation loadAnimationAttr(WindowManager.LayoutParams lp, int animAttr, int transit, DisplayContent displayContent) {
                    return Lifecycle.this.mService.mVivoCastManagerPolicy.loadAnimationAttr(lp, animAttr, transit, displayContent);
                }

                public Animation loadAnimation(WindowState win, Animation anim) {
                    return Lifecycle.this.mService.mVivoCastManagerPolicy.loadAnimation(win, anim);
                }

                public void waitForSyncFinishedIfNeed(boolean callerFromIndependentDisplay, ActivityStarter.Request request) {
                    Lifecycle.this.mService.mVivoCastProcessController.waitForSyncFinishedIfNeed(callerFromIndependentDisplay, request);
                }

                public void notifySyncFinished() {
                    Lifecycle.this.mService.mVivoCastProcessController.notifySyncFinished();
                }

                public boolean reparentOrAbortStartIfNeed(ActivityStarter.Request request, int taskId) {
                    return Lifecycle.this.mService.mVivoCastProcessController.reparentOrAbortStartIfNeed(request, taskId);
                }

                public void notifyActivityStopped(ActivityRecord r) {
                    Lifecycle.this.mService.mVivoCastProcessController.notifyActivityStopped(r);
                }

                public boolean isTransitionIndependent(Transition running, Transition incoming) {
                    return Lifecycle.this.mService.mVivoCastProcessController.isTransitionIndependent(running, incoming);
                }

                public boolean shouldUseSnapShot(ActivityRecord r) {
                    return Lifecycle.this.mService.mVivoCastProcessController.shouldUseSnapShot(r);
                }

                public void finishDrawingWindow(WindowState win) {
                    Lifecycle.this.mService.mVivoCastProcessController.finishDrawingWindow(win);
                }

                public void reportClientState(IRemoteInputConnection inputConnection, ClientState cs) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.reportClientState(inputConnection, cs);
                }

                public void updateCursorAnchorInfo(CursorAnchorInfo cursorAnchorInfo) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.updateCursorAnchorInfo(cursorAnchorInfo);
                }

                public boolean reparentTaskForCast(TaskDisplayArea targetDisplay, Task task) {
                    return Lifecycle.this.mService.mVivoCastProcessController.reparentTaskForCast(targetDisplay, task);
                }

                public void reportFreezingDisplay(boolean frozen) {
                    Lifecycle.this.mService.mVivoCastProcessController.reportFreezingDisplay(frozen);
                }

                public boolean isInEasySharing(int feature) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.isInEasySharing(feature);
                }

                public boolean isForceKeptAwake() {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.isForceKeptAwake();
                }

                public void notifyDeviceStateChanged(int state) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.notifyDeviceStateChanged(state);
                }

                public void notifyTouchDeviceChanged(MotionEvent event) {
                    Lifecycle.this.mService.mVivoEasyShareManager.notifyTouchDeviceChanged(event);
                }

                public void notifyInsetsControlChanged(WindowState win) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.notifyInsetsControlChanged(win);
                }

                public void notifyKeyguardShownChanged(int displayId, boolean keyguardShow, boolean occluded) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.notifyKeyguardShownChanged(displayId, keyguardShow, occluded);
                }

                public void installCastProviders() {
                    Lifecycle.this.mService.mVivoEasyShareManager.installProviders();
                }

                public boolean skipWhenFinishKeyguardDrawn() {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.skipWhenFinishKeyguardDrawn();
                }

                public IBinder reportDropWindow(float x, float y, float rawX, float rawY, ClipData data, WindowState touchedWin) {
                    return Lifecycle.this.mService.mVivoEasyShareManager.reportDropWindow(x, y, rawX, rawY, data, touchedWin);
                }

                public boolean isSkipWindowAnimaton(WindowState win) {
                    return Lifecycle.this.mService.mVivoCastProcessController.isSkipWindowAnimaton(win);
                }

                public boolean notifyDragStartedFromRemote(float x, float y, ClipData data) {
                    return Lifecycle.this.mService.mVivoEasyShareManager.notifyDragStartedFromRemote(x, y, data);
                }

                public boolean isMotionEventFromRemote() {
                    return Lifecycle.this.mService.mVivoEasyShareManager.isMotionEventFromRemote();
                }

                public void updateScreenWakelock(boolean hold, boolean virtual) {
                    Lifecycle.this.mService.mVivoCastProcessController.updateScreenWakelock(hold, virtual);
                }

                public void reportAppStartupPhase(ActivityRecord activity, int phase) {
                    Lifecycle.this.mService.mVivoCastProcessController.reportAppStartupPhase(activity, phase);
                }

                public LogicalDisplay getCastConfigureDisplay(LogicalDisplay display, LogicalDisplay defaultDisplay) {
                    return Lifecycle.this.mService.mVivoCastProcessController.getCastConfigureDisplay(display, defaultDisplay);
                }

                public void notifyDisplayChanged(int displayId) {
                    Lifecycle.this.mService.mVivoCastProcessController.notifyDisplayChanged(displayId);
                }

                public boolean isDisplayFrozenByCast() {
                    return Lifecycle.this.mService.mVivoCastProcessController.isDisplayFrozenByCast();
                }

                public void notifyDisplayAdded(DisplayContent display) {
                    Lifecycle.this.mService.mVivoCastProcessController.notifyDisplayAdded(display);
                }

                public void notifyDisplayStateChanged(boolean on) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.notifyDisplayStateChanged(on);
                }

                public void noteWindowingModeChanged(Task task, int preferredWindowingMode, int currentWindowingMode) {
                    Lifecycle.this.mService.mVivoCastProcessController.noteWindowingModeChanged(task, preferredWindowingMode, currentWindowingMode);
                }

                public void noteInputMethodTokenState(IBinder windowToken, boolean showed) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.noteInputMethodTokenState(windowToken, showed);
                }

                public boolean shouldSkipMirrorLayer(String layer) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.shouldSkipMirrorLayer(layer);
                }

                public void updateVHiddenWhenRelayout(WindowState win, int flagChanges) {
                    Lifecycle.this.mService.mVivoCastModuleImpl.updateVHiddenWhenRelayout(win, flagChanges);
                }

                public boolean shouldSkipAnimationLeashLayer(WindowContainer wc) {
                    return Lifecycle.this.mService.mVivoCastModuleImpl.shouldSkipAnimationLeashLayer(wc);
                }
            });
            publishBinderService("vivo_cast_service", this.mService);
        }

        public VivoCastManagerService getService() {
            return this.mService;
        }
    }

    private VivoCastManagerService(Context context) {
        this.sSystemReady = false;
        this.mSystemLock = new Object();
        CastLog.D(TAG, "VivoCastManagerService...");
        this.mContext = context;
    }

    private void init(ActivityManagerService ams) {
        CastLog.D(TAG, "init!");
        this.mAms = ams;
        this.mAtms = ams.mActivityTaskManager;
        this.mWms = ams.mWindowManager;
        this.mActivityManagerInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        this.mActivityTaskManagerInternal = (ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class);
        this.mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        this.mGlobalLock = this.mAtms.getGlobalLock();
        this.mVivoCastManagerPolicy = VivoCastManagerPolicy.getInstance();
        this.mVivoCastConfigManager = VivoCastConfigManager.getInstance();
        this.mVivoSystemEventHelper = VivoSystemEventHelper.getInstance();
        this.mVivoEasyShareManager = VivoEasyShareManager.getInstance();
        this.mVivoEasyShareManager.init(ams, this.mContext);
        this.mVivoCastModuleImpl = VivoCastModuleImpl.getInstance();
        this.mVivoCastModuleImpl.init(ams, this.mContext);
        this.mVivoCastProcessController = new VivoCastProcessController(this);
        VivoCastServiceThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoCastManagerService.1
            @Override // java.lang.Runnable
            public void run() {
                SystemProperties.set("sys.castdisplay.support", "yes");
                SystemProperties.set("sys.castdisplay.plus.support", "yes");
                Settings.Secure.putInt(VivoCastManagerService.this.mContext.getContentResolver(), "vscreen_bg_mirroring", 0);
                VivoCastManagerService.this.mVivoEasyShareManager.installProviders();
                VivoCastManagerService.this.mVivoCastModuleImpl.systemReady();
            }
        });
        this.sSystemReady = true;
        CastLog.D(TAG, "systemReady!");
    }

    public void systemReady(ActivityManagerService ams) {
        synchronized (this.mSystemLock) {
            init(ams);
        }
    }

    public boolean isSystemReady() {
        return this.sSystemReady;
    }

    public WindowManagerGlobalLock getGlobalLock() {
        return this.mGlobalLock;
    }

    public int getSDKVersion() {
        return 101;
    }

    public IBinder getWmShellInterface() {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "getWmShellInterface()");
        CastLog.D(TAG, "getWmShellInterface:" + this.mAtms.mTransitionBinder);
        return this.mAtms.mTransitionBinder;
    }

    public boolean supportFeature(String name) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "supportFeature()");
        return this.mVivoCastConfigManager.supportFeature(name);
    }

    public void setFeature(String name, boolean enable) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setFeature()");
        this.mVivoCastConfigManager.setFeature(name, enable);
    }

    public void boostStartingAnim(boolean enable) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "boostStartingAnim()");
        CastLog.D(TAG, "boostStartingAnim " + enable);
        VivoCastUtils.sBoostStartingAnimEnabled = enable;
    }

    public boolean deleteSplash(String packageName) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "deleteSplash()");
        return this.mVivoCastModuleImpl.deleteSplash(packageName);
    }

    public void setCastConfigs(int type, List<String> config) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setCastConfigs()");
        this.mVivoCastConfigManager.updateConfigs(type, config);
    }

    public void setCustomConfig(Bundle config) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setCustomConfig()");
        this.mVivoCastConfigManager.setCustomConfig(config);
    }

    public void setPrivacyProtectionL(int displayId, List<String> layers) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setPrivacyProtectionL()");
        this.mVivoCastModuleImpl.setPrivacyProtectionL(displayId, layers);
    }

    public int registerVirtualDisplayInfo(String pkg, String name, int flags) {
        return registerDisplayInfo(pkg, name, flags);
    }

    public int registerDisplayInfo(String pkg, String name, long flags) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "registerDisplayInfo()");
        return this.mVivoCastManagerPolicy.registerDisplayInfo(pkg, name, flags);
    }

    public void setFrameRate(int displayId, int rate) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setFrameRate()");
        CastLog.D(TAG, "setFrameRate displayId = " + displayId + " ,rate = " + rate);
        this.mVivoCastManagerPolicy.setFrameRate(displayId, rate);
    }

    public void setFilterLayers(int displayId, List<String> layers) {
    }

    public void setSupportApps(int displayId, List<String> apps) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setSupportApps()");
        this.mVivoCastConfigManager.setSupportApps(displayId, apps);
    }

    public void acquireSpecTokenForDisplay(int displayId, boolean acquire) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "acquireSpecTokenForDisplay()");
        CastLog.D(TAG, "acquireSpecTokenForDisplay displayId = " + displayId + " ,acquire = " + acquire);
        this.mVivoCastProcessController.acquireSpecTokenForDisplay(displayId, acquire);
    }

    public boolean moveAppToDisplay(int targetId, int sourceId, boolean onTop, String pkg) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "moveAppToDisplay()");
        CastLog.D(TAG, "moveAppToDisplay targetId = " + targetId + " ,sourceId = " + sourceId + " ,pkg: " + pkg + ",callingPid = " + Binder.getCallingPid() + ".callingUid = " + Binder.getCallingUid());
        return this.mVivoCastProcessController.moveAppToDisplay(targetId, sourceId, onTop, pkg);
    }

    public ComponentName getForegroundApp(int displayId) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "getForegroundApp()");
        return this.mVivoCastProcessController.getForegroundApp(displayId);
    }

    public long getFlags(int displayId) {
        return VivoCastManagerPolicy.getFlags(displayId);
    }

    public int getCastDisplayId(int type) {
        return this.mVivoCastManagerPolicy.getCastDisplayId(type);
    }

    public int getMeetingDisplayId(String params) {
        return this.mVivoCastProcessController.getMeetingDisplayId(params);
    }

    public Bitmap captureDisplay(int displayId) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "captureDisplay()");
        return this.mVivoCastModuleImpl.captureDisplay(displayId);
    }

    public void setFreezingScreen(boolean enabled, int exitAnim, int enterAnim) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setFreezingScreen()");
        this.mVivoCastProcessController.setFreezingScreen(enabled, exitAnim, enterAnim);
    }

    public void setRequestOrientation(int displayId, int requestedOrientation) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setRequestOrientation()");
        this.mVivoCastModuleImpl.setCastOrientation(displayId, requestedOrientation);
    }

    public int getCurrentFocusedWindow() {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "getCurrentFocusedWindow()");
        return this.mVivoCastProcessController.getFocusedWindowForCast();
    }

    public boolean updateFocusedWindowForCast(int zone) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "updateFocusedWindow()");
        return this.mVivoCastProcessController.updateFocusedWindowForCast(zone);
    }

    public boolean isInputMethodShownForDisplay(int displayId) {
        return this.mVivoCastModuleImpl.isInputMethodShownForDisplay(displayId);
    }

    public boolean hideSoftInputFromCast(int flags, ResultReceiver resultReceiver) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "hideSoftInputFromCast()");
        return this.mVivoCastModuleImpl.hideSoftInputFromCast();
    }

    public void forbidUseHardware(int displayId, int type) {
    }

    public void commitInputText(String text, int newCursorPosition) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "commitInputText()");
        this.mVivoCastModuleImpl.commitInputText(text, newCursorPosition);
    }

    public void setComposingText(String text, int newCursorPosition) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setComposingText()");
        this.mVivoCastModuleImpl.setComposingText(text, newCursorPosition);
    }

    public void deleteSurroundingText(int beforeLength, int afterLength) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "deleteSurroundingText()");
        this.mVivoCastModuleImpl.deleteSurroundingText(beforeLength, afterLength);
    }

    public void updateCursorAnchorInfo(CursorAnchorInfo cursorAnchorInfo) {
        this.mVivoSystemEventHelper.notifyCursorAnchorInfo(cursorAnchorInfo);
    }

    public void setFakePowerMode(boolean enable, String name) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setFakePowerMode()");
        this.mVivoCastModuleImpl.setFakePowerMode(enable, name);
    }

    public void setPowerSavedTimeout(boolean enable, long delayed_time) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setPowerSaveTimeout()");
        this.mVivoCastModuleImpl.setPowerSavedTimeout(enable, delayed_time);
    }

    public boolean isFakePowerMode() {
        return this.mVivoCastModuleImpl.isFakePowerMode();
    }

    public boolean isSecureWindow(int displayId) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "isSecureWindow()");
        return this.mVivoSystemEventHelper.isSecureWindow(displayId);
    }

    public boolean isPasswordWindow(int displayId) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "isPasswordWindow()");
        return this.mVivoSystemEventHelper.isPasswordWindow(displayId);
    }

    public void dispatchDragEvent(int what, int x, int y, ClipDescription desc, ClipData data, String window) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "dispatchInputEvent()");
        this.mVivoCastProcessController.dispatchDragEvent(what, x, y, desc, data, window);
    }

    public String getRemoteWindowAtPoint(int x, int y) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "getRemoteWindowAtPoint()");
        return this.mVivoCastProcessController.getRemoteWindowAtPoint(x, y);
    }

    public void notifyDragResult(int action, boolean result, String packageName) {
        this.mVivoEasyShareManager.notifyDragResult(action, result, packageName);
    }

    public boolean dispatchInputEvent(int displayId, InputEvent event) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "dispatchInputEvent()");
        return this.mVivoCastProcessController.dispatchInputEvent(displayId, event);
    }

    public int injectInputEvent(InputEvent event, String targetPackage, int windowId) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "injectInputEvent()");
        return this.mVivoCastProcessController.injectInputEvent(event, targetPackage, windowId);
    }

    public boolean setAITaskStatus(boolean running, IGptCallback callback) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setAITaskStatus()");
        return this.mVivoCastModuleImpl.setAITaskStatus(running, callback);
    }

    public boolean addAIRunningPackages(List<String> packageNames) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "addAIRunningPackages()");
        return this.mVivoCastModuleImpl.addAIRunningPackages(packageNames);
    }

    public boolean addAIRunningTaskId(String packageName, int taskId) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "addAIRunningTaskId()");
        return this.mVivoCastModuleImpl.addAIRunningTaskId(packageName, taskId);
    }

    public void computeWindowsForAccessibility(int displayId) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "computeWindowsForAccessibility()");
        this.mVivoCastProcessController.computeWindowsForAccessibility(displayId);
    }

    public void updateAccessory4CarNetworking() {
        this.mVivoCastModuleImpl.updateAccessory4CarNetworking();
    }

    public void monitorEnabled4CarNetworking(boolean enable) {
        this.mVivoCastModuleImpl.monitorEnabled4CarNetworking(enable);
    }

    public void removeAllTask(int displayId, boolean destroyContentOnRemoval) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "removeAllTask()");
        this.mVivoCastProcessController.removeAllTask(displayId, destroyContentOnRemoval);
    }

    public boolean moveTaskToBack(int taskId) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "moveTaskToBack()");
        return this.mVivoCastProcessController.moveTaskToBack(taskId);
    }

    public boolean finishTopActivity(int displayId, boolean finishTask) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "finishTopActivity()");
        return this.mVivoCastProcessController.finishTopActivity(displayId, finishTask);
    }

    public boolean isFeatureSupport(String feature) {
        return this.mVivoCastConfigManager.isFeatureSupport(feature);
    }

    public void setDisplayForcedSize(int width, int height, boolean customized) {
        this.mVivoCastProcessController.setVForcedSize(width, height, customized);
    }

    public boolean isAWCDragMode() {
        return this.mVivoEasyShareManager.isAWCDragMode();
    }

    public int customAction(Bundle data) {
        return 0;
    }

    public void registerVivoActivityObserver(IVivoActivityObserver observer) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "registerVivoActivityObserver()");
        this.mVivoSystemEventHelper.registerVivoActivityObserver(observer);
    }

    public void unregisterVivoActivityObserver(IVivoActivityObserver observer) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "unregisterVivoActivityObserver()");
        this.mVivoSystemEventHelper.unregisterVivoActivityObserver(observer);
    }

    public void registerVivoFocusedWindowObserver(IVivoFocusedWindowObserver observer) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "registerVivoFocusedWindowObserver()");
        this.mVivoSystemEventHelper.registerVivoFocusedWindowObserver(observer);
    }

    public void unregisterVivoFocusedWindowObserver(IVivoFocusedWindowObserver observer) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "unregisterVivoFocusedWindowObserver()");
        this.mVivoSystemEventHelper.unregisterVivoFocusedWindowObserver(observer);
    }

    public void registerVivoSystemEventCallback(IVivoSystemEventCallback callback) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "registerVivoSystemEventCallback()");
        this.mVivoSystemEventHelper.registerVivoSystemEventCallback(callback);
    }

    public void unregisterVivoSystemEventCallback(IVivoSystemEventCallback callback) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "unregisterVivoSystemEventCallback()");
        this.mVivoSystemEventHelper.unregisterVivoSystemEventCallback(callback);
    }

    public void registerVivoDragEventListener(IVivoDragEventListener listener) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "registerVivoDragEventListener()");
        this.mVivoSystemEventHelper.registerVivoDragEventListener(listener);
    }

    public void unregisterVivoDragEventListener(IVivoDragEventListener listener) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "unregisterVivoDragEventListener()");
        this.mVivoSystemEventHelper.unregisterVivoDragEventListener(listener);
    }

    public void setVivoCastActivityController(IVivoCastActivityController controller) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setVivoCastActivityController()");
        this.mVivoSystemEventHelper.setVivoCastActivityController(controller);
    }

    public void registerTransitionCompatCallBack(ITransitionCompatCallback cb) {
        ActivityTaskManagerService.enforceTaskPermission("registerTransitionCompatCallBack()");
        this.mVivoSystemEventHelper.registerTransitionCompatCallBack(cb);
    }

    public void setVivoCarCallback(IVivoCarCallback callback) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setVivoCarCallback()");
        this.mVivoSystemEventHelper.setVivoCarCallback(callback);
    }

    public void setDisplayNightMode(int displayId, int on) {
        this.mAms.enforceCallingPermission("com.vivo.permission.ACCESS_VIVO_CAST_DISPLAY", "setDisplayNightMode()");
        this.mVivoCastProcessController.setDisplayNightMode(displayId, on);
    }
}
