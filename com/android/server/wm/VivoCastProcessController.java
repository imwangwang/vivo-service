package com.android.server.wm;

import android.app.ActivityOptions;
import android.app.WindowConfiguration;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.graphics.Region;
import android.hardware.display.DisplayManagerInternal;
import android.media.AudioManager;
import android.media.AudioSystem;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.IntArray;
import android.util.MergedConfiguration;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.view.DisplayInfo;
import android.view.IWindow;
import android.view.InputEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.window.RemoteTransition;
import android.window.TransitionRequestInfo;
import com.android.internal.app.ProcessMap;
import com.android.server.AccessibilityManagerInternal;
import com.android.server.LocalServices;
import com.android.server.am.ProcessList;
import com.android.server.am.ProcessRecord;
import com.android.server.am.VivoAmsUtils;
import com.android.server.display.LogicalDisplay;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.ActivityStarter;
import com.android.server.wm.LaunchParamsController;
import com.android.server.wm.RootWindowContainer;
import com.android.server.wm.VivoSystemEventHelper;
import com.google.android.collect.Sets;
import com.vivo.services.rms.RmsInjectorImpl;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import vivo.app.vivocast.VivoCastManager;
import vivo.app.vivocast.VivoCastUtils;
import vivo.util.CastLog;

/* loaded from: classes.dex */
public class VivoCastProcessController {
    private static final long CAST_ACTIVITY_CONTROL_DURATION_WARING = 100;
    private static final long CAST_ACTIVITY_CONTROL_TIMEOUT = 10000;
    private static final int CAST_ACTIVITY_CONTROL_TIMEOUT_MSG = 203;
    private static final int MAX_SYNC_WAIT_NUM = 2;
    static final int POSITION_BOTTOM = Integer.MIN_VALUE;
    private static final int REPARENT_WAIT_TIMEOUT = 2000;
    private static final int SYNC_WAIT_TIMEOUT = 3000;
    private static final String TAG = "ProcessController";
    private static final String WECHAT_PACKAGE = "com.tencent.mm";
    private AudioManager mAudioManager;
    private VivoCastManagerService mCms;
    private Context mContext;
    private KillHandler mKillHandler;
    private RootWindowContainer mRoot;
    private Task mTaskStartFromRecent;
    private int mVivoDisplayId = -1;
    private final SparseArray<RootWindowContainer.SleepToken> mVirtualSleepTokens = new SparseArray<>();
    private final ArrayMap<IBinder, Integer> mRelaunchMaps = new ArrayMap<>();
    private final ArrayMap<IBinder, Integer> mUseSnapShotMaps = new ArrayMap<>();
    private final SparseIntArray mNightMap = new SparseIntArray();
    final ProcessMap<Integer> mProcDisplayMaps = new ProcessMap<>();
    private final Object mMirraLock = new Object();
    private String mMirraPackage = null;
    private final Object mSyncLock = new Object();
    private int mSycnWaitNum = 0;
    private final SparseArray<ActivityRecord> mWaitingToBackRecords = new SparseArray<>();
    private final SparseArray<Object> mReparentWaitLocks = new SparseArray<>();
    DisplayManagerInternal mDisplayManagerInternal = null;
    private boolean mIsMiracasting = false;
    private String mMiracastPackage = null;
    private long mDisplayChangedTime = -1;
    int vdPhysWidth = 0;
    int vdPhysHeight = 0;
    int vdPhysDensity = 0;
    boolean mDelayedRestoreDisplaySize = false;
    private int mCurrentMeetingDisplayId = -1;
    private final HashMap<Integer, String> mMeetingDisplayMaps = new HashMap<>();
    Runnable mUpdateMetricsRunnable = new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.8
        @Override // java.lang.Runnable
        public void run() {
            WindowManagerGlobalLock globalLock = VivoCastProcessController.this.mCms.getGlobalLock();
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (globalLock) {
                try {
                    DisplayContent dc = VivoCastProcessController.this.mRoot.getDisplayContent(VivoCastManagerPolicy.getMirrcastDisplayId());
                    if (dc != null) {
                        dc.updateVirtualDisplayMetrics();
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    };
    boolean mLastFrozenByCast = false;
    private int mGlobalFocusedZone = 0;
    private WindowState topWindow = null;
    private WindowState mFoundDropWindow = null;
    private boolean mVirtualHoldScreen = false;
    private boolean mLocalHoldScreen = false;
    private Handler mHandler = VivoCastServiceThread.getHandler();

    private static class AudioFocusListener implements AudioManager.OnAudioFocusChangeListener {
        @Override // android.media.AudioManager.OnAudioFocusChangeListener
        public void onAudioFocusChange(int focusChange) {
        }
    }

    public VivoCastProcessController(VivoCastManagerService cms) {
        this.mCms = cms;
        this.mContext = cms.mContext;
        this.mRoot = cms.mAtms.mRootWindowContainer;
        ProcessList processList = cms.mAms.mProcessList;
        this.mKillHandler = new KillHandler(ProcessList.sKillThread.getLooper());
        this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
    }

    public DisplayManagerInternal getDisplayManagerInternal() {
        if (this.mDisplayManagerInternal == null) {
            this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        }
        return this.mDisplayManagerInternal;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void snapshotInternal(Task task) {
        ArraySet<Task> tasks = Sets.newArraySet(new Task[]{task});
        this.mCms.mWms.mTaskSnapshotController.snapshotTasks(tasks);
        CastLog.d(TAG, "snapshotInternal task=" + task);
    }

    public void snapshotForCast(final ActivityRecord activity) {
        if (!VivoCastManager.isVivoDisplay(activity.getDisplayId()) || !VivoCastManagerPolicy.isCarDisplay(activity.getDisplayId()) || activity.mSnapshotDone) {
            return;
        }
        activity.mSnapshotDone = true;
        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.1
            @Override // java.lang.Runnable
            public void run() {
                WindowManagerGlobalLock globalLock = VivoCastProcessController.this.mCms.getGlobalLock();
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (globalLock) {
                    try {
                        Task task = activity.getTask();
                        if (CastLog.DEBUG) {
                            CastLog.d(VivoCastProcessController.TAG, "snapshotForCast " + task);
                        }
                        if (task != null) {
                            VivoCastProcessController.this.snapshotInternal(task);
                        }
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            }
        }, 250L);
    }

    private boolean isUidPresentOnDisplay(int uid, DisplayContent dc) {
        IntArray displayUIDs;
        return (dc == null || uid < 0 || (displayUIDs = dc.getPresentUIDs()) == null || displayUIDs.indexOf(uid) == -1) ? false : true;
    }

    public void updateCastMergedConfiguration(int displayId, MergedConfiguration outConfig) {
        DisplayContent dc;
        if (!VivoCastManager.isVivoDisplay(displayId) || (dc = this.mRoot.getDisplayContent(displayId)) == null) {
            return;
        }
        outConfig.setGlobalConfiguration(dc.getConfiguration());
        if (CastLog.DEBUG) {
            CastLog.D(TAG, "updateMergedConfiguration: " + displayId + " ,newConfig: " + outConfig);
        }
    }

    public boolean removeDisplayAreaForCast(Task task, TaskDisplayArea fromDisplayArea, TaskDisplayArea toDisplayArea) {
        if (!VivoCastManager.isVivoDisplay(fromDisplayArea.getDisplayId())) {
            return false;
        }
        CastLog.D(TAG, "removeDisplayAreaForCast : " + task);
        if (fromDisplayArea.mDisplayContent.shouldDestroyContentOnRemove() || task.getTopNonFinishingActivity() == null) {
            task.remove(false, "removeDisplayAreaCast");
            return true;
        }
        task.reparent(toDisplayArea, Integer.MIN_VALUE);
        task.setWindowingMode(0);
        this.mCms.mAtms.mTaskSupervisor.scheduleIdle();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean equalsPkg(String packageName) {
        return (packageName == null || this.mMiracastPackage == null || !packageName.equals(this.mMiracastPackage)) ? false : true;
    }

    public void updateMiracastState(int displayId) {
        updateMiracastState(displayId, false);
    }

    public void updateMiracastState(final int displayId, final boolean forceUpdate) {
        if (!VivoCastManager.isMiracastDisplay(displayId)) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.2
            @Override // java.lang.Runnable
            public void run() {
                DisplayContent display;
                boolean exit;
                String packageName = null;
                WindowManagerGlobalLock globalLock = VivoCastProcessController.this.mCms.getGlobalLock();
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (globalLock) {
                    try {
                        display = VivoCastProcessController.this.mRoot.getDisplayContent(displayId);
                        if (display == null || display.getDefaultTaskDisplayArea() == null) {
                            CastLog.D(VivoCastProcessController.TAG, "updateMiracastState couldn't find display " + displayId);
                            exit = true;
                        } else {
                            exit = display.getDefaultTaskDisplayArea().getChildCount() <= 0;
                            Task topTask = display.getDefaultTaskDisplayArea().getTopRootTask();
                            if (!exit && topTask != null && topTask.getTopNonFinishingActivity() != null) {
                                packageName = topTask.getTopNonFinishingActivity().packageName;
                            }
                        }
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                if (forceUpdate && VivoCastProcessController.this.equalsPkg(packageName)) {
                    exit = true;
                    packageName = null;
                }
                CastLog.D(VivoCastProcessController.TAG, "updateMiracastState " + displayId + " ,exit = " + exit + " ,packageName = " + packageName);
                if (VivoCastProcessController.this.mIsMiracasting == (!exit) && VivoCastProcessController.this.equalsPkg(packageName)) {
                    return;
                }
                CastLog.D(VivoCastProcessController.TAG, "updateMiracastState data.");
                VivoCastProcessController.this.mIsMiracasting = !exit;
                VivoCastProcessController.this.mMiracastPackage = packageName;
                AudioSystem.setParameters("APPSharePck=" + (packageName != null ? packageName : "NULL"));
                SystemProperties.set("sys.vivo.bg.mirroring", packageName != null ? "1" : "0");
                Settings.Secure.putInt(VivoCastProcessController.this.mContext.getContentResolver(), "vscreen_bg_mirroring", packageName != null ? 1 : 0);
                VivoCastProcessController.this.getDisplayManagerInternal().notifyCastDisplayChanged();
                if (display == null || display.getDefaultTaskDisplayArea() == null) {
                    VivoCastProcessController.this.mAudioManager.abandonAudioFocus(null);
                    return;
                }
                if (packageName != null) {
                    VivoCastProcessController.this.mAudioManager.requestAudioFocus(new AudioFocusListener(), 3, 1);
                    return;
                }
                VivoCastProcessController.this.mAudioManager.abandonAudioFocus(null);
                if (VivoEasyShareManager.getInstance().isInPhoneSharing()) {
                    VivoCastModuleImpl.getInstance().setCastOrientation(VivoCastManagerPolicy.getMirrcastDisplayId(), -1);
                    return;
                }
                VivoCastModuleImpl.getInstance().setCastOrientation(VivoCastManagerPolicy.getMirrcastDisplayId(), 0);
                if (forceUpdate && VivoCastProcessController.this.mDelayedRestoreDisplaySize) {
                    CastLog.D(VivoCastProcessController.TAG, "updateMiracastState restoreDisplaySize.");
                    VivoCastProcessController.this.mDelayedRestoreDisplaySize = false;
                    VivoCastProcessController.this.mirrorDisplay(displayId);
                }
            }
        });
    }

    public void mirrorDisplay(final int displayId) {
        if (!VivoCastManager.isMiracastDisplay(displayId)) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.3
            @Override // java.lang.Runnable
            public void run() {
                WindowManagerGlobalLock globalLock = VivoCastProcessController.this.mCms.getGlobalLock();
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (globalLock) {
                    try {
                        DisplayContent display = VivoCastProcessController.this.mRoot.getDisplayContent(displayId);
                        if (display == null) {
                            CastLog.D(VivoCastProcessController.TAG, "mirrorDisplay couldn't find display " + displayId);
                            return;
                        }
                        WindowManagerService.resetPriorityAfterLockedSection();
                        CastLog.D(VivoCastProcessController.TAG, "mirrorDisplay: " + displayId);
                        if (VivoEasyShareManager.getInstance().isInPhoneSharing()) {
                            VivoCastModuleImpl.getInstance().setCastOrientation(VivoCastManagerPolicy.getMirrcastDisplayId(), -1);
                            display.updateOrientation();
                            return;
                        }
                        if (display.getDefaultTaskDisplayArea() == null || display.getDefaultTaskDisplayArea().getChildCount() <= 0) {
                            VivoCastModuleImpl.getInstance().setCastOrientation(VivoCastManagerPolicy.getMirrcastDisplayId(), 0);
                            if (VivoCastProcessController.this.vdPhysWidth > 0 && VivoCastProcessController.this.vdPhysHeight > 0) {
                                WindowManagerGlobalLock globalLock2 = VivoCastProcessController.this.mCms.getGlobalLock();
                                WindowManagerService.boostPriorityForLockedSection();
                                synchronized (globalLock2) {
                                    try {
                                        CastLog.D(VivoCastProcessController.TAG, "mirrorDisplay restoreForcedSize " + VivoCastProcessController.this.vdPhysWidth + " - " + VivoCastProcessController.this.vdPhysHeight + " ,density: " + VivoCastProcessController.this.vdPhysDensity);
                                        VivoCastProcessController.this.mDelayedRestoreDisplaySize = false;
                                        display.setForcedDensity(VivoCastProcessController.this.vdPhysDensity, -2);
                                        display.setForcedSize(VivoCastProcessController.this.vdPhysWidth, VivoCastProcessController.this.vdPhysHeight, 300.0f, 300.0f);
                                        boolean rotationChanged = display.updateRotationUnchecked();
                                        if (rotationChanged) {
                                            CastLog.D(VivoCastProcessController.TAG, "mirrorDisplay rotationChagnedAndsendConfiguration!");
                                            display.sendNewConfiguration();
                                        }
                                        VivoCastProcessController.this.mCms.mWms.requestTraversal();
                                    } finally {
                                    }
                                }
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            return;
                        }
                        CastLog.D(VivoCastProcessController.TAG, "mirrorDisplay delayRestoreDisplaySize!");
                        VivoCastProcessController.this.mDelayedRestoreDisplaySize = true;
                    } finally {
                        WindowManagerService.resetPriorityAfterLockedSection();
                    }
                }
            }
        });
    }

    private void resetVdInfoForMiracast(int displayId) {
        if (VivoCastManager.isMiracastDisplay(displayId)) {
            CastLog.D(TAG, "resetVdInfoForMiracast: " + displayId);
            this.vdPhysWidth = 0;
            this.vdPhysHeight = 0;
            this.vdPhysDensity = 0;
        }
    }

    public void setVForcedSize(int width, int height, boolean customized) {
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent displayContent = this.mRoot.getDisplayContent(VivoCastManagerPolicy.getMirrcastDisplayId());
                if (displayContent != null) {
                    CastLog.D(TAG, "setVForcedSize: " + width + "x" + height + " ,customized = " + customized);
                    VivoCastModuleImpl.getInstance().setDisplaySizeCustomized(customized);
                    displayContent.setVForcedSize(width, height, customized);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void noteProcessExit(ProcessRecord proc) {
        if (proc == null) {
            return;
        }
        if (proc.info != null) {
            VivoSystemEventHelper.ActivityStateData data = new VivoSystemEventHelper.ActivityStateData(proc.info.uid, proc.getPid(), 0, proc.processName, null, false);
            VivoSystemEventHelper.getInstance().publishActivityState(3, data);
        }
        VivoCastModuleImpl.getInstance().noteProcessExit(proc);
        VivoEasyShareManager.getInstance().noteProcessExit(proc);
        if (CastLog.DEBUG) {
            CastLog.D(TAG, "noteProcessExit miracasting = " + this.mIsMiracasting + " ,miracastPackage = " + this.mMiracastPackage + " ,proc = " + proc);
        }
        if (this.mIsMiracasting && this.mMiracastPackage != null && this.mMiracastPackage.equals(proc.processName)) {
            updateMiracastState(VivoCastManagerPolicy.getMirrcastDisplayId(), true);
        }
        clearAllForPackage(proc.processName);
    }

    public void updateVivoActivityState(ActivityRecord activity, int state) {
        if (activity != null && state == 2) {
            this.mRelaunchMaps.remove(activity.token);
            this.mUseSnapShotMaps.remove(activity.token);
            if (this.mIsMiracasting && this.mMiracastPackage != null && this.mMiracastPackage.equals(activity.packageName)) {
                updateMiracastState(VivoCastManagerPolicy.getMirrcastDisplayId());
            }
        } else if (state == 0 && activity != null && VivoCastManager.isMiracastDisplay(activity.getDisplayId())) {
            updateMiracastState(activity.getDisplayId(), false);
        } else if (state == 0 && activity != null && activity.getTask() != null && activity.inVivoFreeformWindowingMode()) {
            if (VivoCastManager.isMeetingDisplayRunning()) {
                VivoCastModuleImpl.getInstance().updateFreeformTaskSharedFlags(activity.getTask(), VivoEasyShareManager.getInstance().skipScreenShareForFreeform());
            } else if (activity.getTask().mHiddenTaskForMeeting) {
                VivoCastModuleImpl.getInstance().updateFreeformTaskSharedFlags(activity.getTask(), false);
            }
        }
        if (activity == null || activity.app == null || activity.getTask() == null || activity.getTask().getWindowingMode() == 106) {
            return;
        }
        VivoSystemEventHelper.ActivityStateData data = new VivoSystemEventHelper.ActivityStateData(activity.app.mUid, activity.app.getPid(), activity.getDisplayId(), activity.app.mName, activity.mActivityComponent, false);
        VivoSystemEventHelper.getInstance().publishActivityState(state, data);
    }

    public RootWindowContainer.SleepToken getSpecTokenForDisplay(int displayId) {
        return this.mVirtualSleepTokens.get(displayId);
    }

    public void acquireSpecTokenForDisplay(final int displayId, final boolean acquire) {
        if (!VivoCastManager.isVivoDisplay(displayId)) {
            return;
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$acquireSpecTokenForDisplay$0(acquire, displayId);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$acquireSpecTokenForDisplay$0(boolean acquire, int displayId) {
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                CastLog.D(TAG, "updateSpecToken acquire: " + acquire + " ,displayId: " + displayId + " ,token: " + this.mVirtualSleepTokens.get(displayId));
                try {
                    if (acquire) {
                        if (!VivoCastManager.isDisplayRunning(displayId)) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        } else if (!this.mVirtualSleepTokens.contains(displayId)) {
                            RootWindowContainer.SleepToken token = this.mRoot.createSleepToken("VivoToken-" + displayId, displayId);
                            if (token != null) {
                                this.mVirtualSleepTokens.append(displayId, token);
                            }
                        }
                    } else if (this.mVirtualSleepTokens.contains(displayId)) {
                        this.mRoot.removeSleepToken(this.mVirtualSleepTokens.get(displayId));
                        this.mVirtualSleepTokens.remove(displayId);
                    }
                    this.mCms.mAtms.updateSleepIfNeededLocked();
                } catch (Exception ex) {
                    CastLog.W(TAG, "Exception thrown during acquireSpecToken", ex);
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public ComponentName getForegroundApp(int displayId) {
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent display = this.mRoot.getDisplayContent(displayId);
                if (display == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                ActivityRecord activity = display.topRunningActivity();
                ComponentName componentName = activity != null ? activity.mActivityComponent : null;
                WindowManagerService.resetPriorityAfterLockedSection();
                return componentName;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public int adjustDisplayIdForCast(Session session, IWindow client, int displayId) {
        if (displayId != 0 || UserHandle.getAppId(session.mUid) < 10000 || !VivoEasyShareManager.getInstance().isInPhoneSharing()) {
            return displayId;
        }
        int mirrcastDisplayId = VivoCastManagerPolicy.getMirrcastDisplayId();
        if (isUidPresentOnDisplay(session.mUid, this.mRoot.getDisplayContent(mirrcastDisplayId))) {
            CastLog.D(TAG, "adjustDisplayIdForCast to = " + mirrcastDisplayId + " ,session = " + session);
            return mirrcastDisplayId;
        }
        return displayId;
    }

    public void noteWindowAdded(int displayId, WindowState win) {
    }

    public boolean adjustCastAppConfiguration(WindowProcessController app, Configuration tmpConfig) {
        for (int i = 0; i < app.mActivities.size(); i++) {
            ActivityRecord activityRecord = (ActivityRecord) app.mActivities.get(i);
            if (activityRecord != null) {
                int displayId = activityRecord.getDisplayId();
                if (!VivoCastManager.isVivoDisplay(displayId)) {
                    return false;
                }
                Configuration configCopy = new Configuration(tmpConfig);
                Configuration overrideConfig = getDisplayOverrideConfiguration(displayId);
                if (overrideConfig == null) {
                    return false;
                }
                configCopy.updateFrom(overrideConfig);
                app.onConfigurationChanged(configCopy);
                return true;
            }
        }
        return false;
    }

    public LogicalDisplay getCastConfigureDisplay(LogicalDisplay display, LogicalDisplay defaultDisplay) {
        if (display != null && VivoCastManager.isMiracastDisplay(display.getDisplayIdLocked()) && SystemClock.uptimeMillis() - this.mDisplayChangedTime < 1000) {
            CastLog.D(TAG, "Configure with default display!");
            return defaultDisplay;
        }
        return display;
    }

    WindowState getCanMoveWindow(DisplayContent dc, final String movedPkg) {
        if (dc == null || movedPkg == null) {
            return null;
        }
        WindowState win = dc.getWindow(new Predicate() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda10
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoCastProcessController.lambda$getCanMoveWindow$1(movedPkg, (WindowState) obj);
            }
        });
        return win;
    }

    static /* synthetic */ boolean lambda$getCanMoveWindow$1(String movedPkg, WindowState w) {
        if (w.mActivityRecord != null || !w.isVisible() || w.getWindowType() == 2037) {
            return false;
        }
        String packageName = w.mAttrs.packageName;
        return movedPkg.equals(packageName);
    }

    private void updateInsetsControl(int targetId, DisplayContent targetDisplay) {
        if (VivoCastManager.isMiracastDisplay(targetId)) {
            WindowState win = targetDisplay.getWindow(new Predicate() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda1
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoCastProcessController.lambda$updateInsetsControl$2((WindowState) obj);
                }
            });
            VivoCastModuleImpl.getInstance().notifyInsetsControlChanged(win);
        }
    }

    static /* synthetic */ boolean lambda$updateInsetsControl$2(WindowState w) {
        if (VivoCastManager.isMiracastDisplay(w.getDisplayId()) && w.isVisible() && w.mViewVisibility == 0) {
            return true;
        }
        return false;
    }

    public boolean moveAppToDisplay(int targetId, final int sourceId, boolean onTop, String pkg) {
        Task topTask;
        long ident;
        int i;
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent targetDisplay = this.mRoot.getDisplayContent(targetId);
                final DisplayContent sourceDisplay = this.mRoot.getDisplayContent(sourceId);
                if (targetDisplay != null && sourceDisplay != null) {
                    if (this.mCms.mWms.isInVivoSplitHoverMode()) {
                        topTask = this.mCms.mAtms.mVivoSplitScreenManager.getMainStageTask().getTopLeafTask();
                        if (topTask == null) {
                            CastLog.D(TAG, "Couldn't find MainStageTask!");
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                        this.mCms.mWms.exitVivoSplitHover(false);
                        topTask.reparent(sourceDisplay.getDefaultTaskDisplayArea(), true);
                    } else {
                        topTask = sourceDisplay.getTopRootTask();
                    }
                    if (topTask != null && !topTask.isActivityTypeHome()) {
                        ActivityRecord currentTop = topTask.getTopNonFinishingActivity();
                        if (currentTop == null) {
                            CastLog.D(TAG, "Couldn't find running of stack : " + topTask);
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                        if (pkg != null && !pkg.equals(currentTop.packageName)) {
                            CastLog.D(TAG, "Not target package : " + currentTop.packageName);
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return false;
                        }
                        try {
                            long ident2 = Binder.clearCallingIdentity();
                            this.mCms.mAtms.deferWindowLayout();
                            try {
                                try {
                                    if (VivoCastManager.isMiracastDisplay(targetId)) {
                                        if (VivoCastManagerInternal.get().isInEasySharing(0)) {
                                            ident = ident2;
                                        } else {
                                            DisplayInfo vdinfo = new DisplayInfo();
                                            getDisplayManagerInternal().getNonOverrideDisplayInfo(targetDisplay.getDisplayId(), vdinfo);
                                            if (vdinfo.logicalWidth > vdinfo.logicalHeight) {
                                                try {
                                                    i = vdinfo.logicalWidth;
                                                } catch (Exception e) {
                                                    e = e;
                                                    ident = ident2;
                                                    CastLog.W(TAG, " moveToDisplay expt!", e);
                                                    this.mCms.mAtms.continueWindowLayout();
                                                    Binder.restoreCallingIdentity(ident);
                                                    WindowManagerService.resetPriorityAfterLockedSection();
                                                    return true;
                                                } catch (Throwable th) {
                                                    th = th;
                                                    ident = ident2;
                                                    this.mCms.mAtms.continueWindowLayout();
                                                    Binder.restoreCallingIdentity(ident);
                                                    throw th;
                                                }
                                            } else {
                                                i = vdinfo.logicalHeight;
                                            }
                                            this.vdPhysWidth = i;
                                            this.vdPhysHeight = vdinfo.logicalWidth > vdinfo.logicalHeight ? vdinfo.logicalHeight : vdinfo.logicalWidth;
                                            this.vdPhysDensity = vdinfo.logicalDensityDpi;
                                            DisplayInfo maininfo = sourceDisplay.getDisplayInfo();
                                            int logicalWidth = maininfo.rotation == 0 ? maininfo.logicalWidth : maininfo.logicalHeight;
                                            int logicalHeight = maininfo.rotation == 0 ? maininfo.logicalHeight : maininfo.logicalWidth;
                                            ident = ident2;
                                            targetDisplay.setForcedDensity(maininfo.logicalDensityDpi, -2);
                                            targetDisplay.setForcedSize(logicalWidth, logicalHeight, 300.0f, 300.0f);
                                            CastLog.D(TAG, "setForcedSize " + logicalWidth + " - " + logicalHeight + " ,density: " + maininfo.logicalDensityDpi);
                                            this.mDelayedRestoreDisplaySize = false;
                                            targetDisplay.setDisplayContent(false);
                                            VivoCastModuleImpl.getInstance().setCastOrientation(targetId, 1);
                                            if (sourceDisplay.getRotation() == 1 || sourceDisplay.getRotation() == 3) {
                                                VivoCastModuleImpl.getInstance().setCastOrientation(targetId, 0);
                                            }
                                        }
                                        snapshotInternal(currentTop.getTask());
                                        if (targetDisplay.getTopRootTask() != null) {
                                            removeAllTask(targetId, false);
                                        }
                                        if (VivoEasyShareManager.getInstance().isInPhoneSharing()) {
                                            CastLog.D(TAG, "moveAppToDisplay targetId = " + targetId + " and startTransition!");
                                            Transition transition = new Transition(1, 0, topTask.mTransitionController, topTask.mTransitionController.mSyncEngine);
                                            topTask.mTransitionController.moveToCollecting(transition);
                                            topTask.mTransitionController.requestStartTransition(transition, topTask, (RemoteTransition) null, (TransitionRequestInfo.DisplayChange) null);
                                            topTask.mTransitionController.collect(topTask);
                                        }
                                    } else {
                                        ident = ident2;
                                        if (VivoCastManager.isMiracastDisplay(sourceId)) {
                                            this.mDisplayChangedTime = SystemClock.uptimeMillis();
                                            getDisplayManagerInternal().notifyCastDisplayChanged();
                                        }
                                    }
                                    this.mLastFrozenByCast = true;
                                    this.mCms.mWms.startFreezingDisplay(0, 0, sourceDisplay);
                                    this.mRoot.moveRootTaskToTaskDisplayArea(topTask.getRootTaskId(), targetDisplay.getDefaultTaskDisplayArea(), onTop, true);
                                    this.mRoot.ensureVisibilityAndConfig(currentTop, currentTop.mDisplayContent, false);
                                    if (currentTop.isInterestingToUserLocked()) {
                                        topTask.moveToFront("moveDisplay");
                                        if (VivoCastManager.isMiracastDisplay(targetId) || VivoCastManager.isMiracastDisplay(sourceId)) {
                                            WindowState win = getCanMoveWindow(sourceDisplay, currentTop.packageName);
                                            CastLog.D(TAG, "pkg:" + currentTop.packageName + " getMoveWindow = " + win);
                                            if (win != null && win.getParent() != null) {
                                                win.getParent().onDisplayChanged(targetDisplay);
                                            }
                                        }
                                        updateInsetsControl(targetId, targetDisplay);
                                    }
                                    if (VivoCastManager.isMiracastDisplay(sourceId) && this.mCms.mWms.mDisplayFrozen) {
                                        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.4
                                            @Override // java.lang.Runnable
                                            public void run() {
                                                WindowManagerGlobalLock windowManagerGlobalLock = VivoCastProcessController.this.mCms.mAtms.mGlobalLock;
                                                WindowManagerService.boostPriorityForLockedSection();
                                                synchronized (windowManagerGlobalLock) {
                                                    try {
                                                        CastLog.D(VivoCastProcessController.TAG, "forcestopFreezingDisplay " + sourceId);
                                                        try {
                                                            VivoCastProcessController.this.mCms.mWms.stopFreezingDisplayLocked();
                                                        } catch (Exception ex) {
                                                            CastLog.W(VivoCastProcessController.TAG, "stopFreezing exception!", ex);
                                                        }
                                                    } catch (Throwable th2) {
                                                        WindowManagerService.resetPriorityAfterLockedSection();
                                                        throw th2;
                                                    }
                                                }
                                                WindowManagerService.resetPriorityAfterLockedSection();
                                            }
                                        }, CAST_ACTIVITY_CONTROL_DURATION_WARING);
                                    }
                                    if (0 != 0) {
                                        this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.5
                                            @Override // java.lang.Runnable
                                            public void run() {
                                                WindowManagerGlobalLock globalLock2 = VivoCastProcessController.this.mCms.getGlobalLock();
                                                WindowManagerService.boostPriorityForLockedSection();
                                                synchronized (globalLock2) {
                                                    try {
                                                        sourceDisplay.setDisplayContent(false);
                                                        VivoCastProcessController.this.mCms.mWms.requestTraversal();
                                                    } catch (Throwable th2) {
                                                        WindowManagerService.resetPriorityAfterLockedSection();
                                                        throw th2;
                                                    }
                                                }
                                                WindowManagerService.resetPriorityAfterLockedSection();
                                            }
                                        }, 1000L);
                                    }
                                    CastLog.D(TAG, "Finish moveToDisplay top: " + onTop + " ,topActivity: " + currentTop);
                                    if (onTop && topTask.getDisplayId() == targetId) {
                                        CastLog.D(TAG, "Move from resume-to-resume " + currentTop);
                                        targetDisplay.getInputMonitor().updateInputWindowsLw(true);
                                        updateVivoActivityState(currentTop, 0);
                                        if (currentTop.app != null) {
                                            this.mCms.mAms.sendProcessChangeMessage(currentTop.app.mUid, currentTop.app.getPid());
                                        }
                                    }
                                    this.mCms.mAtms.continueWindowLayout();
                                } catch (Exception e2) {
                                    e = e2;
                                }
                            } catch (Exception e3) {
                                e = e3;
                                ident = ident2;
                            } catch (Throwable th2) {
                                th = th2;
                                ident = ident2;
                            }
                            Binder.restoreCallingIdentity(ident);
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return true;
                        } catch (Throwable th3) {
                            th = th3;
                        }
                    }
                    if (topTask == null) {
                        CastLog.D(TAG, "Couldn't find any stack of display : " + sourceDisplay.getDisplayId());
                    } else {
                        CastLog.D(TAG, "Skip movehome task : " + topTask);
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                CastLog.D(TAG, "Couldn't find display : " + targetDisplay + "  ||  " + sourceDisplay);
                WindowManagerService.resetPriorityAfterLockedSection();
                return false;
            } catch (Throwable th4) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th4;
            }
        }
    }

    public TaskDisplayArea getCastPreferredDisplayArea(ActivityRecord activityRecord) {
        if (activityRecord == null) {
            return null;
        }
        TaskDisplayArea taskDisplayArea = null;
        int[] displayIds = VivoCastManagerPolicy.getRunningDisplayIds();
        if (displayIds != null) {
            int uid = activityRecord.getUid();
            int callerUid = activityRecord.launchedFromUid;
            int length = displayIds.length;
            int i = 0;
            while (true) {
                if (i >= length) {
                    break;
                }
                int id = displayIds[i];
                DisplayContent dc = this.mRoot.getDisplayContent(id);
                if (dc != null) {
                    if (VivoCastManager.isSpecDisplay(id, 32768)) {
                        if (isUidPresentOnDisplay(uid, dc)) {
                            taskDisplayArea = this.mRoot.mWindowManager.getDefaultDisplayContentLocked().getDefaultTaskDisplayArea();
                            CastLog.D(TAG, "getCastPreferredDisplayArea VIVO_TARGET_DEFAULT_DISPLAY return default!!!");
                            break;
                        }
                    } else if (UserHandle.getAppId(callerUid) >= 10000 && isUidPresentOnDisplay(callerUid, dc)) {
                        taskDisplayArea = dc.getDefaultTaskDisplayArea();
                        break;
                    }
                }
                i++;
            }
        }
        if (taskDisplayArea != null) {
            CastLog.D(TAG, "display-from-vivocast=" + taskDisplayArea.getDisplayId());
        }
        return taskDisplayArea;
    }

    public void updateWpcDisplay(WindowProcessController proc, boolean update) {
        if (!update && proc != null) {
            int displayId = proc.getVivoDisplayId();
            if (VivoCastManager.isVivoDisplay(displayId)) {
                VivoCastManagerPolicy.getInstance().removeProcInDisplay(displayId, proc, true);
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:16:0x00a0  */
    /* JADX WARN: Removed duplicated region for block: B:19:0x00ad  */
    /* JADX WARN: Removed duplicated region for block: B:25:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void updateWpcDisplayInternal(final com.android.server.wm.WindowProcessController r21, final int r22) throws java.lang.NumberFormatException {
        /*
            r20 = this;
            r1 = r20
            r2 = r21
            r12 = r22
            android.content.pm.ApplicationInfo r0 = r2.mInfo
            java.lang.String r13 = r0.packageName
            boolean r14 = r1.isNavHideForbidden(r13)
            boolean r15 = r1.dispatchSensorEvent(r13, r12)
            int r11 = r1.getDpi(r12, r13)
            float r10 = r1.getCarDpiRadio(r12, r13)
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r3 = "updateWpcDisplay display: "
            java.lang.StringBuilder r0 = r0.append(r3)
            java.lang.StringBuilder r0 = r0.append(r12)
            java.lang.String r3 = " for app: "
            java.lang.StringBuilder r0 = r0.append(r3)
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.String r3 = " navHideForbidden="
            java.lang.StringBuilder r0 = r0.append(r3)
            java.lang.StringBuilder r0 = r0.append(r14)
            java.lang.String r3 = " shouldDispatchSensorEvent="
            java.lang.StringBuilder r0 = r0.append(r3)
            java.lang.StringBuilder r0 = r0.append(r15)
            java.lang.String r3 = " dpi="
            java.lang.StringBuilder r0 = r0.append(r3)
            java.lang.StringBuilder r0 = r0.append(r11)
            java.lang.String r3 = ",carDpiRadio:"
            java.lang.StringBuilder r0 = r0.append(r3)
            java.lang.StringBuilder r0 = r0.append(r10)
            java.lang.String r0 = r0.toString()
            java.lang.String r9 = "ProcessController"
            vivo.util.CastLog.D(r9, r0)
            r21.setVivoDisplay(r22)
            android.content.res.Configuration r16 = r1.getDisplayOverrideConfiguration(r12)
            if (r16 != 0) goto L6f
            return
        L6f:
            android.app.IApplicationThread r3 = r21.getThread()     // Catch: java.lang.Exception -> L8d
            long r5 = com.android.server.wm.VivoCastManagerPolicy.getFlags(r22)     // Catch: java.lang.Exception -> L8d
            r4 = r22
            r7 = r16
            r8 = r11
            r17 = r13
            r13 = r9
            r9 = r14
            r18 = r10
            r10 = r15
            r19 = r11
            r11 = r18
            r3.updateCastDisplayInfo(r4, r5, r7, r8, r9, r10, r11)     // Catch: java.lang.Exception -> L8b
            goto L9a
        L8b:
            r0 = move-exception
            goto L95
        L8d:
            r0 = move-exception
            r18 = r10
            r19 = r11
            r17 = r13
            r13 = r9
        L95:
            java.lang.String r3 = "Exception thrown updateWpcDisplay "
            vivo.util.CastLog.W(r13, r3, r0)
        L9a:
            boolean r0 = vivo.app.vivocast.VivoCastManager.isVivoDisplay(r22)
            if (r0 == 0) goto La7
            com.android.server.wm.VivoCastManagerPolicy r0 = com.android.server.wm.VivoCastManagerPolicy.getInstance()
            r0.addProcInDisplay(r12, r2)
        La7:
            boolean r0 = com.android.server.wm.VivoCastManagerPolicy.shouldRevisedContext(r22)
            if (r0 == 0) goto Lbb
            com.android.server.wm.VivoCastManagerService r0 = r1.mCms
            com.android.server.wm.ActivityTaskManagerService r0 = r0.mAtms
            com.android.server.wm.ActivityTaskManagerService$UiHandler r0 = r0.mUiHandler
            com.android.server.wm.VivoCastProcessController$6 r3 = new com.android.server.wm.VivoCastProcessController$6
            r3.<init>()
            r0.post(r3)
        Lbb:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoCastProcessController.updateWpcDisplayInternal(com.android.server.wm.WindowProcessController, int):void");
    }

    private float getCarDpiRadio(int pDisplayId, String pName) throws NumberFormatException {
        List<String> list = VivoCastConfigManager.getInstance().getConfig(17);
        if (list != null && list.size() > 0) {
            for (String str : list) {
                String packageName = null;
                float carDpiRadio = 1.0f;
                int displayId = -1;
                try {
                    String[] strs = str.split("_");
                    packageName = strs[0];
                    displayId = Integer.parseInt(strs[1]);
                    carDpiRadio = Float.parseFloat(strs[2]);
                } catch (Exception e) {
                    CastLog.W(TAG, "getCarDpiRadio exception", e);
                }
                if (packageName != null && packageName.equals(pName) && pDisplayId == displayId) {
                    return carDpiRadio;
                }
            }
            return -1.0f;
        }
        return -1.0f;
    }

    public void noteDisplayChanged(ActivityRecord activity, DisplayContent dc, DisplayContent prev) {
        if (dc == prev) {
            return;
        }
        if (dc != null && VivoCastManagerPolicy.isMirrocastDisplay(dc.mDisplayId)) {
            activity.mStartFromMirracast = true;
        }
        if ((dc != null && VivoCastManager.isVivoDisplay(dc.getDisplayId())) || (prev != null && VivoCastManager.isVivoDisplay(prev.getDisplayId()))) {
            int displayId = dc != null ? dc.getDisplayId() : -1;
            WindowProcessController proc = activity.app;
            CastLog.D(TAG, "noteDisplayChanged display: " + displayId + " ,proc: " + proc + " ,this: " + activity);
            if (prev != null) {
                int prevDisplayId = prev.getDisplayId();
                this.mRelaunchMaps.put(activity.token, Integer.valueOf(prevDisplayId));
                if (VivoCastManager.isCompatibleDefaultDisplay(displayId) && VivoCastManager.isUIPreloadDisplay(prevDisplayId)) {
                    this.mUseSnapShotMaps.put(activity.token, Integer.valueOf(prevDisplayId));
                }
            }
            if (proc == null || proc.getVivoDisplayId() == displayId) {
                if (proc != null) {
                    CastLog.D(TAG, "noteDisplayChanged from display " + proc.getVivoDisplayId() + " to display " + displayId);
                }
            } else if (activity.attachedToProcess()) {
                updateWpcDisplayInternal(proc, displayId);
                int prevDisplayId2 = prev.getDisplayId();
                if (VivoCastManager.isVivoDisplay(prevDisplayId2) && !VivoCastManager.isVivoDisplay(displayId)) {
                    VivoCastManagerPolicy.getInstance().removeProcInDisplay(prevDisplayId2, proc, false);
                }
                VivoSystemEventHelper.ActivityStateData data = new VivoSystemEventHelper.ActivityStateData(activity.app.mUid, activity.app.getPid(), activity.getDisplayId(), activity.app.mName, activity.mActivityComponent, false);
                VivoSystemEventHelper.getInstance().publishActivityState(4, data);
            }
        }
    }

    public boolean shouldSkipRelaunchForCast(ActivityRecord activity, int changes, int allChanges) throws NumberFormatException {
        boolean skip;
        boolean skip2;
        boolean skip3 = false;
        int displayId = activity.getDisplayId();
        Integer value = this.mRelaunchMaps.remove(activity.token);
        int lastDisplayId = value != null ? value.intValue() : -1;
        if (VivoCastManager.isVivoDisplay(displayId) || VivoCastManager.isVivoDisplay(lastDisplayId)) {
            if (changes != 0) {
                CastLog.D(TAG, " shouldSkipRelaunchForCast activity = " + activity + ", displayId = " + displayId + ", lastDisplayId = " + lastDisplayId + ", changes=" + Configuration.configurationDiffToString(changes) + ", allChanges=" + Configuration.configurationDiffToString(allChanges));
            }
            char c = 1;
            if ((allChanges & 1032) != 0) {
                activity.notifyWindowDrawnForCast = true;
            }
            if (VivoCastManagerPolicy.isCarDisplay(displayId) || VivoCastManagerPolicy.isCarDisplay(lastDisplayId)) {
                int exemptChanges = 0;
                String packageName = activity.packageName;
                List<String> list = VivoCastConfigManager.getInstance().getConfig(12);
                if (list != null && list.size() > 0) {
                    Iterator<String> it = list.iterator();
                    int exemptChanges2 = 0;
                    while (true) {
                        if (!it.hasNext()) {
                            exemptChanges = exemptChanges2;
                            break;
                        }
                        String str = it.next();
                        String pName = null;
                        try {
                            String[] strs = str.split("_");
                            pName = strs[0];
                            int exemptChanges3 = Integer.parseInt(strs[c]);
                            exemptChanges2 = exemptChanges3;
                            skip2 = skip3;
                        } catch (Exception e) {
                            skip2 = skip3;
                            CastLog.W(TAG, "get relaunch config list exception for " + str, e);
                        }
                        if (pName != null && pName.equals(packageName) && exemptChanges2 != 0) {
                            CastLog.W(TAG, "VIVO_CONFIG_CAR_RELAUNCH_CONFIG packageName=" + packageName + " exemptChanges=" + Configuration.configurationDiffToString(exemptChanges2));
                            exemptChanges = exemptChanges2;
                            break;
                        }
                        skip3 = skip2;
                        c = 1;
                    }
                }
                if ((changes & (~exemptChanges)) == 0) {
                    skip = true;
                } else {
                    skip = false;
                }
                skip3 = skip;
            } else if (VivoCastManager.notSkipRelaunch(lastDisplayId) || VivoCastManager.notSkipRelaunch(displayId) || (VivoCastManager.isUIPreloadDisplay(lastDisplayId) && !VivoCastManager.isUIPreloadDisplay(displayId) && "com.tencent.mm".equals(activity.packageName))) {
                int exemptChanges4 = 16392;
                if (VivoCastManager.isFlipExteriorDisplay(displayId)) {
                    exemptChanges4 = 16392 | 4096;
                }
                int otherChanges = changes & (~exemptChanges4);
                if (otherChanges != 0) {
                    CastLog.D(TAG, "ShouldSkipRelaunch activity:" + activity + " otherChanges = " + Configuration.configurationDiffToString(otherChanges));
                } else {
                    skip3 = true;
                }
            } else {
                skip3 = true;
            }
            if (!skip3 && changes != 0) {
                activity.notifyWindowDrawnForCast = true;
            }
        }
        if (skip3) {
            CastLog.D(TAG, "Skip relaunch " + activity);
        }
        return skip3;
    }

    public void updateProcessDisplayInfo(ActivityRecord activity) {
        int displayId = activity.getDisplayId();
        if (VivoCastManager.isVivoDisplay(displayId) && activity.attachedToProcess()) {
            WindowProcessController proc = activity.app;
            CastLog.D(TAG, "updateProcessDisplayInfo from display " + proc.getVivoDisplayId() + " to display " + displayId + " ,proc = " + proc);
            if (proc.getVivoDisplayId() == displayId) {
                return;
            }
            updateWpcDisplayInternal(proc, displayId);
        }
    }

    private boolean dispatchSensorEvent(String packageName, int displayId) throws NumberFormatException {
        List<String> list = VivoCastConfigManager.getInstance().getConfig(19);
        if (list != null && list.size() > 0) {
            for (String str : list) {
                String pName = null;
                int pDisplayId = -1;
                try {
                    String[] strs = str.split("_");
                    pName = strs[0];
                    pDisplayId = Integer.parseInt(strs[1]);
                } catch (Exception e) {
                    CastLog.W(TAG, "get sensor config list exception for " + str, e);
                }
                if (pName != null && pName.equals(packageName) && pDisplayId == displayId) {
                    CastLog.W(TAG, "VIVO_CONFIG_DISPATCH_SENSOR_EVENT packageName=" + packageName + " displayId=" + displayId);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isNavHideForbidden(String packageName) {
        List<String> list;
        return VivoCastManagerPolicy.isCarDisplayRunning() && (list = VivoCastConfigManager.getInstance().getConfig(11)) != null && list.contains(packageName);
    }

    private int getDpi(int pDisplayId, String pName) throws NumberFormatException {
        List<String> list;
        if (VivoCastManager.supportAssignAppDpi(pDisplayId) && (list = VivoCastConfigManager.getInstance().getConfig(10)) != null && list.size() > 0) {
            for (String str : list) {
                String packageName = null;
                int dpi = 0;
                int displayId = -1;
                try {
                    String[] strs = str.split("_");
                    packageName = strs[0];
                    displayId = Integer.parseInt(strs[1]);
                    dpi = Integer.parseInt(strs[2]);
                } catch (Exception e) {
                    CastLog.W(TAG, "getDpi exception", e);
                }
                if (packageName != null && packageName.equals(pName) && pDisplayId == displayId && dpi > 0) {
                    return dpi;
                }
            }
        }
        return 0;
    }

    public void adjustConfigIfNeed(ActivityRecord r, Configuration globalConfiguration, Configuration overrideConfiguration) {
        int dpi = getDpi(r.getDisplayId(), r.packageName);
        if (dpi > 0) {
            VivoCastUtils.adjustConfig(globalConfiguration, dpi);
            VivoCastUtils.adjustConfig(overrideConfiguration, dpi);
        }
    }

    public boolean shouldSkipSoftwareLock(ActivityOptions checkedOptions, String callingPackage, int callingUid) {
        boolean preloadSkip = false;
        int preferredDisplayId = checkedOptions != null ? checkedOptions.getLaunchDisplayId() : -1;
        if ((VivoCastManager.isUIPreloadDisplay(preferredDisplayId) && ("com.vivo.abe".equals(callingPackage) || "com.vivo.sps".equals(callingPackage))) || RmsInjectorImpl.getInstance().isRmsPreload(callingPackage, callingUid)) {
            preloadSkip = true;
        }
        if (preloadSkip) {
            CastLog.D(TAG, "Skip showsoftlock because of prelaod :" + callingPackage);
        }
        return preloadSkip;
    }

    /* JADX WARN: Removed duplicated region for block: B:40:0x00f5 A[Catch: all -> 0x0132, Exception -> 0x0134, Merged into TryCatch #0 {all -> 0x0132, Exception -> 0x0134, blocks: (B:8:0x001b, B:10:0x0023, B:49:0x0112, B:13:0x002d, B:15:0x0064, B:17:0x0070, B:20:0x007a, B:22:0x0081, B:37:0x00e6, B:38:0x00ec, B:40:0x00f5, B:41:0x00f8, B:25:0x008a, B:27:0x0098, B:31:0x00a2, B:33:0x00d2, B:35:0x00d8, B:57:0x0135), top: B:69:0x001b, outer: #1 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void removeAllTask(int r18, boolean r19) {
        /*
            Method dump skipped, instructions count: 336
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoCastProcessController.removeAllTask(int, boolean):void");
    }

    public boolean moveTaskToBack(int taskId) {
        Task rootTask;
        long origId = Binder.clearCallingIdentity();
        try {
            WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (globalLock) {
                try {
                    Task task = this.mRoot.anyTaskForId(taskId);
                    if (task != null && (rootTask = task.getRootTask()) != null) {
                        boolean zMoveTaskToBack = rootTask.moveTaskToBack(task);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return zMoveTaskToBack;
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    Binder.restoreCallingIdentity(origId);
                    return false;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        } finally {
            Binder.restoreCallingIdentity(origId);
        }
    }

    public boolean finishTopActivity(int displayId, boolean finishTask) {
        if (!VivoCastManager.isVivoDisplay(displayId)) {
            return false;
        }
        ActivityRecord topActivity = null;
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent display = this.mRoot.getDisplayContent(displayId);
                if (display != null) {
                    topActivity = display.topRunningActivity();
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (topActivity == null || topActivity.token == null) {
            return false;
        }
        int finishTaskType = finishTask ? 2 : 0;
        CastLog.D(TAG, "finishTopActivity displayId=" + displayId + " finishTask=" + finishTask + " topActivity=" + topActivity);
        return this.mCms.mAms.finishActivity(topActivity.token, 0, (Intent) null, finishTaskType);
    }

    public boolean skipFirewall(boolean isCallerVisible, ActivityOptions checkedOptions, String callingPackage, int callingUid) {
        Set<Integer> allVivoFirewallExemptDisplayIds;
        if (VivoCastManagerPolicy.isAnyDisplayRunning() && (allVivoFirewallExemptDisplayIds = VivoCastManagerPolicy.getInstance().getSpecFunctionDisplay(256)) != null && !allVivoFirewallExemptDisplayIds.isEmpty()) {
            int specifiedDisplayId = checkedOptions != null ? checkedOptions.getLaunchDisplayId() : -1;
            if (allVivoFirewallExemptDisplayIds.contains(Integer.valueOf(specifiedDisplayId))) {
                CastLog.D(TAG, "Skip vivo firewall check pkg= " + callingPackage + ", specifiedDisplayId=" + specifiedDisplayId);
                if (this.mContext.getPackageManager().checkSignatures(callingUid, 1000) == 0) {
                    return true;
                }
            }
            Iterator<Integer> it = allVivoFirewallExemptDisplayIds.iterator();
            while (it.hasNext()) {
                int displayId = it.next().intValue();
                DisplayContent dc = this.mRoot.getDisplayContent(displayId);
                if (dc != null && isUidPresentOnDisplay(callingUid, dc)) {
                    CastLog.D(TAG, "Skip vivo firewall check pkg= " + callingPackage + ", displayId=" + displayId + ", isCallerVisible=" + isCallerVisible);
                    if (isCallerVisible) {
                        return true;
                    }
                }
            }
            return false;
        }
        return false;
    }

    public void adjustOomForCast(ProcessRecord app) {
        List<String> pList;
        if (VivoCastManagerPolicy.isCarDisplayRunning() && (pList = VivoCastConfigManager.getInstance().getConfig(0)) != null && pList.size() > 0 && app.info != null && pList.contains(app.info.packageName)) {
            app.mState.setCurAdj(0);
        }
    }

    public boolean startActivityForFreeform(ActivityStarter starter, Intent intent, ActivityOptions options) {
        Task task;
        if (intent == null || options == null || options.getLaunchWindowingMode() != 106) {
            return false;
        }
        String startPkg = intent.getComponent().getPackageName();
        int[] displayIds = VivoCastManagerPolicy.getRunningDisplayIds();
        if (startPkg != null && displayIds != null) {
            for (int displayId : displayIds) {
                WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (globalLock) {
                    try {
                        DisplayContent dc = this.mRoot.getDisplayContent(displayId);
                        if (dc != null && (task = dc.getTopRootTask()) != null) {
                            ActivityRecord resumedActivity = task.getTopResumedActivity();
                            CastLog.D(TAG, "startActivityForFreeform resumedActivity = " + resumedActivity);
                            if (resumedActivity != null && startPkg.equals(resumedActivity.packageName)) {
                                CastLog.D(TAG, "reparent = " + task);
                                task.reparent(this.mRoot.getDefaultTaskDisplayArea(), Integer.MIN_VALUE);
                                task.setWindowingMode(0);
                            }
                        }
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            }
            return true;
        }
        return true;
    }

    public boolean startActivityForCast(ActivityStarter starter, ActivityRecord sourceRecord, ActivityRecord reusedActivity, Intent intent) {
        ActivityRecord top;
        int preferredDisplayId = starter.mPreferredTaskDisplayArea != null ? starter.mPreferredTaskDisplayArea.getDisplayId() : -1;
        CastLog.D("ModuleManager", "startActivity preferredDisplayId=" + preferredDisplayId + " ,sourceRecord=" + sourceRecord + " ,lastActivity=" + reusedActivity + " ,intent=" + intent);
        if (VivoCastManager.isMiracastDisplay(preferredDisplayId)) {
            String component = intent.getComponent() != null ? intent.getComponent().flattenToShortString() : "None";
            if (component.contains("com.vivo.settings.secret")) {
                CastLog.D(TAG, "force moveToDefaultArea r: " + component);
                starter.mPreferredTaskDisplayArea = this.mRoot.getDefaultTaskDisplayArea();
                Task rootTask = reusedActivity.getTask();
                if (rootTask != null) {
                    CastLog.D(TAG, "reparentToDefaultArea r: " + reusedActivity);
                    rootTask.reparent(this.mRoot.getDefaultTaskDisplayArea(), true);
                }
                return false;
            }
        }
        if (reusedActivity == null || preferredDisplayId == -1 || reusedActivity.getDisplayId() == -1 || preferredDisplayId == reusedActivity.getDisplayId() || !((VivoCastManager.isCompatibleDefaultDisplay(preferredDisplayId) || VivoCastManager.isVivoDisplay(preferredDisplayId)) && (VivoCastManager.isCompatibleDefaultDisplay(reusedActivity.getDisplayId()) || VivoCastManager.isVivoDisplay(reusedActivity.getDisplayId())))) {
            return false;
        }
        if (preferredDisplayId == 0 && VivoCastManager.isMiracastDisplay(reusedActivity.getDisplayId()) && !VivoCastModuleImpl.getInstance().isInEasySharing(0)) {
            return moveAppToDisplay(preferredDisplayId, reusedActivity.getDisplayId(), true, null);
        }
        if (preferredDisplayId == 0 && VivoCastManager.isUIPreloadDisplay(reusedActivity.getDisplayId())) {
            boolean topRunning = reusedActivity.isState(ActivityRecord.State.INITIALIZING) || reusedActivity.isInterestingToUserLocked();
            Task rootTask2 = reusedActivity.getRootTask();
            if (!topRunning && rootTask2 != null && (top = rootTask2.topRunningActivity()) != null) {
                topRunning = top.isState(ActivityRecord.State.INITIALIZING) || top.isInterestingToUserLocked();
                if (topRunning) {
                    CastLog.D(TAG, "UIPreload topRuning app: " + top);
                }
            }
            boolean isTopRootTask = rootTask2 != null && rootTask2.isTopRootTaskInDisplayArea();
            if (topRunning && isTopRootTask) {
                CastLog.D(TAG, "Foreground move from: " + reusedActivity.getDisplayId());
                boolean ret = moveAppToDisplay(preferredDisplayId, reusedActivity.getDisplayId(), true, null);
                WindowProcessController proc = reusedActivity.app;
                if (proc != null) {
                    CastLog.D(TAG, "Reset UIPreload flag, proc: " + proc);
                    proc.mStartFromPreloaded = false;
                }
                return ret;
            }
        }
        Task startedTask = reusedActivity.getTask();
        if (startedTask == null) {
            CastLog.W(TAG, "skip because stack is null!");
            return false;
        }
        TaskDisplayArea taskDisplayArea = null;
        DisplayContent displayContent = this.mRoot.getDisplayContent(preferredDisplayId);
        if (displayContent != null) {
            taskDisplayArea = displayContent.getDefaultTaskDisplayArea();
        }
        CastLog.D(TAG, "reparent to display " + (taskDisplayArea != null ? taskDisplayArea.getDisplayId() : -1) + " ,task: " + startedTask);
        if (taskDisplayArea != null) {
            int acDisplayId = reusedActivity.getDisplayId();
            if (((preferredDisplayId == 0 && VivoCastManager.isMiracastDisplay(acDisplayId)) || VivoCastManager.isFloatingWindowFollowing(preferredDisplayId) || VivoCastManager.isFloatingWindowFollowing(acDisplayId)) && reusedActivity.getDisplayArea() != null && taskDisplayArea.getDisplayContent() != null) {
                WindowState win = getCanMoveWindow(reusedActivity.getDisplayArea().getDisplayContent(), reusedActivity.packageName);
                CastLog.D(TAG, "pkg:" + reusedActivity.packageName + " getMoveWindow = " + win);
                if (win != null && win.getParent() != null) {
                    win.getParent().onDisplayChanged(taskDisplayArea.getDisplayContent());
                }
            }
            boolean fromResume = reusedActivity.isState(ActivityRecord.State.RESUMED);
            starter.mMovedToFront = true;
            startedTask.reparent(taskDisplayArea, true);
            if (!fromResume && VivoCastManager.isCompatibleDefaultDisplay(preferredDisplayId)) {
                reusedActivity.getDisplayContent().prepareAppTransition(3);
            }
            DisplayContent targetDisplay = taskDisplayArea.getDisplayContent();
            if (targetDisplay != null && VivoCastManager.isVivoDisplay(preferredDisplayId) && targetDisplay.topRunningActivity() == reusedActivity) {
                targetDisplay.setFocusedApp(reusedActivity);
            }
        }
        return false;
    }

    public TaskDisplayArea getCastLaunchTaskDisplayArea(int displayId, LaunchParamsController.LaunchParams launchParams) {
        DisplayContent dc;
        TaskDisplayArea container = null;
        int preferredDisplayId = -1;
        if (launchParams != null && launchParams.hasPreferredTaskDisplayArea()) {
            preferredDisplayId = launchParams.mPreferredTaskDisplayArea.getDisplayId();
        } else if (displayId != -1) {
            preferredDisplayId = displayId;
        }
        if (VivoCastManager.isVivoDisplay(preferredDisplayId) && (dc = this.mRoot.getDisplayContent(preferredDisplayId)) != null) {
            container = dc.getDefaultTaskDisplayArea();
        }
        CastLog.D(TAG, "Display#" + preferredDisplayId + " ,result display: " + ((container == null || container.mDisplayContent == null) ? "NULL" : Integer.valueOf(container.mDisplayContent.mDisplayId)));
        return container;
    }

    public void anyRecentTaskForCast(Task task, ActivityOptions aOptions) {
        int preferredDisplayId;
        DisplayContent dc;
        TaskDisplayArea taskDisplayArea;
        int historyId = task.getDisplayId();
        if (aOptions == null || aOptions.getLaunchDisplayId() == -1) {
            preferredDisplayId = 0;
        } else {
            preferredDisplayId = aOptions.getLaunchDisplayId();
        }
        CastLog.D(TAG, "anyRecentTaskForCast preferreddisplay = " + preferredDisplayId + " ,task = " + task);
        if (VivoCastManager.isMiracastDisplay(preferredDisplayId) && task != null) {
            this.mTaskStartFromRecent = task;
            return;
        }
        if (historyId != preferredDisplayId && VivoCastManager.isVivoDisplay(historyId) && (dc = this.mRoot.getDisplayContent(preferredDisplayId)) != null && (taskDisplayArea = dc.getDefaultTaskDisplayArea()) != null) {
            if ((aOptions == null || aOptions.getLaunchWindowingMode() != 106) && VivoCastManager.isMiracastDisplay(historyId)) {
                moveAppToDisplay(preferredDisplayId, historyId, true, null);
            } else {
                task.reparent(taskDisplayArea, true);
            }
            CastLog.D(TAG, "anyRecentTaskForCast from " + historyId + " to " + preferredDisplayId + " ,task = " + task);
            if (VivoCastManager.isMiracastDisplay(historyId) && task.getDisplayId() == 0 && task.topRunningActivity() != null && task.topRunningActivity().app != null) {
                ActivityRecord top = task.topRunningActivity();
                VivoSystemEventHelper.ActivityStateData data = new VivoSystemEventHelper.ActivityStateData(top.app.mUid, top.app.getPid(), top.getDisplayId(), top.app.mName, top.mActivityComponent, false);
                VivoSystemEventHelper.getInstance().publishActivityState(0, data);
                CastLog.D(TAG, "Move resume-to-resume " + top);
                this.mRoot.ensureActivitiesVisible();
            }
        }
    }

    public void reportAppStartupPhase(ActivityRecord activity, int phase) {
        if (this.mTaskStartFromRecent != null && phase == 200) {
            final String pkgname = activity.packageName;
            CastLog.D(TAG, "reportAppStartupPhase " + pkgname + " and activity : " + activity + " ,rootTask : " + activity.getRootTask() + " ,taskFromRecent : " + this.mTaskStartFromRecent);
            if (pkgname != null && activity.getDisplayId() == 0 && this.mTaskStartFromRecent.getRootTaskId() == activity.getRootTaskId()) {
                this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.7
                    @Override // java.lang.Runnable
                    public void run() {
                        CastLog.D(VivoCastProcessController.TAG, "moveAppToDisplay displayid: " + VivoCastManagerPolicy.getMirrcastDisplayId() + " ,pkgname: " + pkgname);
                        VivoCastProcessController.this.moveAppToDisplay(VivoCastManagerPolicy.getMirrcastDisplayId(), 0, true, pkgname);
                    }
                });
            }
            this.mTaskStartFromRecent = null;
        }
    }

    private void noteForRecentTask(Task task, int targetId) {
        if (VivoCastManager.isSpecDisplay(targetId, 512)) {
            task.mCastHiden = true;
        } else if (task.mCastHiden && !task.mUIPreload && targetId != -1) {
            task.mCastHiden = false;
        }
        if (task.mCastExludeFromRecents && targetId != -1 && !VivoCastManager.isSpecDisplay(targetId, 1024)) {
            task.mCastExludeFromRecents = false;
        } else if (isExludeTask(task, targetId)) {
            task.mCastExludeFromRecents = true;
        }
    }

    private boolean isExludeTask(Task task, int targetId) {
        Intent intent;
        return VivoCastManager.isSpecDisplay(targetId, 1024) && (intent = task.getBaseIntent()) != null && (intent.getFlags() & 8388608) == 8388608;
    }

    private void reparentForMiracast(int displayId, int targetDisplayId, ActivityRecord resumedActivity) {
        if (VivoCastManager.isMiracastDisplay(displayId) && targetDisplayId == 0) {
            updateMiracastState(displayId);
            return;
        }
        if (VivoCastManager.isMiracastDisplay(targetDisplayId) && displayId == 0) {
            updateMiracastState(targetDisplayId);
            DisplayContent display = this.mRoot.getDisplayContent(displayId);
            if (display != null) {
                display.getDefaultTaskDisplayArea().moveHomeRootTaskToFront("reparentForMiracast");
            }
        }
    }

    public void notifyExitingActivityResumed(ActivityRecord r) {
        Task task = r.getTask();
        int displayId = r.getDisplayId();
        if (task != null && task.mUIPreload && displayId != -1) {
            if (!VivoCastManagerPolicy.isUIPreloadDisplay(displayId)) {
                task.mUIPreload = false;
                task.mCastHiden = false;
                WindowProcessController wpc = r.app;
                if (wpc != null) {
                    RmsInjectorImpl.getInstance().setRmsPreload(r.packageName, wpc.mUid, false, false);
                    RmsInjectorImpl.getInstance().notifyRmsActivityStart2(displayId, wpc.mUid, wpc.getPid(), wpc.mUid, wpc.getPid(), r.packageName, r.processName, r.shortComponentName, false, false, 0L);
                    CastLog.D(TAG, "Exit preload: " + r + " change to top: " + wpc.mOwner);
                    RmsInjectorImpl.getInstance().applyOomAdjLocked((ProcessRecord) wpc.mOwner);
                }
            }
        }
    }

    public void addForRecentTask(Task task) {
        if (VivoCastManager.isSpecDisplay(task.getDisplayId(), 512)) {
            task.mCastHiden = true;
        }
        if (isExludeTask(task, task.getDisplayId())) {
            task.mCastExludeFromRecents = true;
        }
    }

    private boolean isInMultiWindowDefaultDisplay() {
        return false;
    }

    public boolean reparentTaskForCast(TaskDisplayArea targetDisplay, Task task) {
        return false;
    }

    public void noteTaskDisplayChanged(Task task, int sourceId, int targetId) {
        if (!VivoCastManager.isVivoDisplay(sourceId) && !VivoCastManager.isVivoDisplay(targetId)) {
            return;
        }
        CastLog.D(TAG, "noteTaskDisplayChanged from " + sourceId + " to " + targetId);
        noteForRecentTask(task, targetId);
        if (VivoCastManagerPolicy.isUIPreloadDisplay(targetId)) {
            task.mUIPreload = true;
        }
        reparentForMiracast(sourceId, targetId, task.getResumedActivity());
    }

    public int shouldSleepForCast(int displayId, int taskCount) {
        if (!VivoCastManager.isVivoDisplay(displayId) || VivoCastManager.isMiracastDisplay(displayId)) {
            return -1;
        }
        if (taskCount == 0 || getSpecTokenForDisplay(displayId) != null) {
            return 1;
        }
        return 0;
    }

    public void recordMeetingDisplayId(Integer displayId, String packageName) {
        synchronized (this.mMeetingDisplayMaps) {
            this.mCurrentMeetingDisplayId = displayId.intValue();
            this.mMeetingDisplayMaps.put(displayId, packageName);
            VivoCastManager.recordMeetingDisplayId(displayId);
        }
        VivoCastModuleImpl.getInstance().notifyScreenShareFlagsChanged(VivoEasyShareManager.getInstance().skipScreenShareForFreeform());
        CastLog.D(TAG, "recordMeetingDisplayId display = " + displayId + " ,currentMeetingDisplayId = " + this.mCurrentMeetingDisplayId);
    }

    private void resetMeetingDisplayId(Integer displayId) {
        synchronized (this.mMeetingDisplayMaps) {
            if (displayId.intValue() == this.mCurrentMeetingDisplayId) {
                this.mCurrentMeetingDisplayId = -1;
            }
            if (this.mMeetingDisplayMaps.containsKey(displayId)) {
                this.mMeetingDisplayMaps.remove(displayId);
            }
            VivoCastManager.resetMeetingDisplayId(displayId);
        }
        if (this.mMeetingDisplayMaps.size() <= 0) {
            VivoCastModuleImpl.getInstance().resetScreenShareFlags();
        }
        CastLog.D(TAG, "resetMeetingDisplayId display = " + displayId + " ,currentMeetingDisplayId = " + this.mCurrentMeetingDisplayId);
    }

    private void clearAllForPackage(final String packageName) {
        if (packageName == null || this.mMeetingDisplayMaps.size() <= 0) {
            return;
        }
        List<String> appList = VivoCastConfigManager.getInstance().getConfig(9);
        if (appList.size() > 0 && appList.contains(packageName)) {
            final ArrayList<Integer> keys = new ArrayList<>();
            synchronized (this.mMeetingDisplayMaps) {
                this.mMeetingDisplayMaps.forEach(new BiConsumer() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda5
                    @Override // java.util.function.BiConsumer
                    public final void accept(Object obj, Object obj2) {
                        VivoCastProcessController.lambda$clearAllForPackage$3(packageName, keys, (Integer) obj, (String) obj2);
                    }
                });
            }
            Iterator<Integer> it = keys.iterator();
            while (it.hasNext()) {
                Integer key = it.next();
                resetMeetingDisplayId(key);
            }
        }
    }

    static /* synthetic */ void lambda$clearAllForPackage$3(String packageName, ArrayList keys, Integer key, String value) {
        if (packageName.equals(value)) {
            CastLog.D(TAG, "clearForPackage " + value + " : " + key);
            keys.add(key);
        }
    }

    private int getMeetingDisplayInternal(String params) {
        if (TextUtils.isEmpty(params)) {
            return this.mCurrentMeetingDisplayId;
        }
        synchronized (this.mMeetingDisplayMaps) {
            for (Map.Entry<Integer, String> e : this.mMeetingDisplayMaps.entrySet()) {
                if (params.equals(e.getValue())) {
                    return e.getKey().intValue();
                }
            }
            return -1;
        }
    }

    public int getMeetingDisplayId(String params) {
        int id = getMeetingDisplayInternal(params);
        if (CastLog.DEBUG) {
            CastLog.D(TAG, "getMeetingDisplayId = " + id + " ,currentId = " + this.mCurrentMeetingDisplayId + " with params:" + params);
        }
        return id;
    }

    private class MeetingRunnable implements Runnable {
        int mMeetingDisplayId;
        String mPkg;
        int mRetry;

        private MeetingRunnable() {
            this.mMeetingDisplayId = -1;
        }

        void setMeetingInfo(int displayId, String pkg) {
            this.mRetry = 0;
            this.mPkg = pkg;
            this.mMeetingDisplayId = displayId;
        }

        int getMeetingDisplayId() {
            return this.mMeetingDisplayId;
        }

        @Override // java.lang.Runnable
        public void run() {
            IBinder displayToken = VivoCastProcessController.this.getDisplayManagerInternal().getDisplayTokenForCast(this.mMeetingDisplayId);
            if (displayToken != null) {
                CastLog.D(VivoCastProcessController.TAG, "setPrivacyProtectionEnabled of display " + this.mMeetingDisplayId + " ,pkg = " + this.mPkg);
                VivoCastModuleImpl.getInstance().transferToSF(displayToken, "MEETING");
                VivoCastProcessController.this.recordMeetingDisplayId(Integer.valueOf(this.mMeetingDisplayId), this.mPkg);
                return;
            }
            CastLog.D(VivoCastProcessController.TAG, "setPrivacyProtectionEnabled none display = " + this.mMeetingDisplayId);
        }
    }

    public void notifyDisplayAdded(DisplayContent display) {
        DisplayInfo info = display.getDisplayInfo();
        int displayId = display.getDisplayId();
        List<String> appList = VivoCastConfigManager.getInstance().getConfig(9);
        if (info != null && info.type == 5 && appList != null && appList.size() > 0 && appList.contains(info.ownerPackageName)) {
            MeetingRunnable runnable = new MeetingRunnable();
            runnable.setMeetingInfo(displayId, info.ownerPackageName);
            this.mHandler.post(runnable);
        }
        VivoEasyShareManager.getInstance().sendDisplayEvent(displayId, 1);
        VivoSystemEventHelper.getInstance().notifyDisplayAdded(displayId);
    }

    public void notifyDisplayRemoved(int displayId) {
        if (VivoCastManager.isVivoDisplay(displayId)) {
            CastLog.D(TAG, "notifyDisplayRemoved " + displayId);
            WindowManagerGlobalLock windowManagerGlobalLock = this.mCms.mAtms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    this.mNightMap.delete(displayId);
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            acquireSpecTokenForDisplay(displayId, false);
            VivoCastConfigManager.getInstance().clearSupportApps(displayId);
            updateMiracastState(displayId);
            resetVdInfoForMiracast(displayId);
            VivoEasyShareManager.getInstance().setRunningProcess(displayId, null);
        }
        resetMeetingDisplayId(Integer.valueOf(displayId));
        VivoCastModuleImpl.getInstance().notifyDisplayRemoved(displayId);
        VivoEasyShareManager.getInstance().sendDisplayEvent(displayId, 3);
        if (VivoCastManager.isCarMainDisplay(displayId)) {
            VivoSystemEventHelper.getInstance().notifyCastEnd();
        }
    }

    public void noteWindowingModeChanged(Task task, int preferredWindowingMode, int currentWindowingMode) {
        CastLog.D(TAG, "noteWindowingModeChanged to " + WindowConfiguration.windowingModeToString(preferredWindowingMode) + " from " + WindowConfiguration.windowingModeToString(currentWindowingMode));
        if (preferredWindowingMode == 106 && currentWindowingMode != preferredWindowingMode) {
            if (VivoCastManager.isMeetingDisplayRunning() && VivoEasyShareManager.getInstance().skipScreenShareForFreeform()) {
                VivoCastModuleImpl.getInstance().updateFreeformTaskSharedFlags(task, true);
                return;
            }
            return;
        }
        if (currentWindowingMode == 106 && currentWindowingMode != preferredWindowingMode && task.mHiddenTaskForMeeting) {
            VivoCastModuleImpl.getInstance().updateFreeformTaskSharedFlags(task, false);
        }
    }

    public void notifyDisplayChanged(int displayId) {
        if (VivoCastManager.isMiracastDisplay(displayId) && VivoEasyShareManager.getInstance().isInPhoneSharing()) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$notifyDisplayChanged$4();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyDisplayChanged$4() {
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                CastLog.D(TAG, "update virtualdisplay Rotation!");
                this.mCms.mWms.updateRotation(false, false);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void setFreezingScreen(boolean enabled, int exitAnim, int enterAnim) {
        CastLog.D("VivoDisplay", "setFreezingScreen " + enabled);
        if (enabled) {
            this.mCms.mWms.mDisplayFrozenByPad = true;
            this.mCms.mWms.startFreezingScreen(exitAnim, enterAnim);
        } else {
            this.mCms.mWms.stopFreezingScreen();
            this.mCms.mWms.mDisplayFrozenByPad = false;
        }
    }

    public boolean isSkipWindowAnimaton(WindowState win) {
        if (VivoEasyShareManager.getInstance().isInPadSharing() && "PadCastScreen".equals(win.getWindowTag())) {
            CastLog.D(TAG, "skip anim for " + win);
            return true;
        }
        return false;
    }

    public void finishDrawingWindow(WindowState win) {
        if (win != null && win == this.mRoot.getDefaultDisplay().getDisplayPolicy().getNotificationShade()) {
            VivoCastModuleImpl.getInstance().notifyKeyguardFinishDrawn();
        }
        if (win != null) {
            if (win.getDisplayId() == 0 || VivoCastManager.isMiracastDisplay(win.getDisplayId())) {
                if ((win.isVisible() && win.mViewVisibility == 0) || VivoEasyShareManager.getInstance().isInPhoneSharing()) {
                    VivoSystemEventHelper.getInstance().notifySecureWindow();
                }
            }
        }
    }

    public void reportFreezingDisplay(boolean frozen) {
        if (!frozen && this.mLastFrozenByCast) {
            CastLog.D(TAG, "reportFreezingDisplay and requestTraversal!");
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.9
                @Override // java.lang.Runnable
                public void run() {
                    WindowManagerGlobalLock globalLock = VivoCastProcessController.this.mCms.getGlobalLock();
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (globalLock) {
                        try {
                            VivoCastProcessController.this.mCms.mWms.requestTraversal();
                        } catch (Throwable th) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            throw th;
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            });
            this.mLastFrozenByCast = false;
        }
    }

    public boolean isDisplayFrozenByCast() {
        return this.mLastFrozenByCast;
    }

    private boolean isSpecialWindow(WindowState w) {
        return (w == null || w.mAttrs.type == 2024 || w.mAttrs.type == 2019 || w.mAttrs.type == 2009 || w.mAttrs.type == 2000) ? false : true;
    }

    WindowState getTouchableWinAtPoint(DisplayContent dc, final List<String> layers, float xf, float yf) {
        final int x = (int) xf;
        final int y = (int) yf;
        final Rect tmpRect = new Rect();
        final Region tmpRegion = new Region();
        WindowState touchedWin = dc.getWindow(new Predicate() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda8
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$getTouchableWinAtPoint$5(layers, tmpRect, x, y, tmpRegion, (WindowState) obj);
            }
        });
        return touchedWin;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$getTouchableWinAtPoint$5(List layers, Rect tmpRect, int x, int y, Region tmpRegion, WindowState w) {
        int flags = w.mAttrs.flags;
        int i = flags & 40;
        if ((w.getParent() == null || w.mActivityRecord == null) && !isSpecialWindow(w)) {
            boolean isSpecialApplication = w.toString().contains("com.vivo.floatingball") || w.toString().contains("com.android.BBKClock") || w.toString().contains("com.vivo.upslide.navigation.settings.settings.NavigationSettingsActivity");
            if (!isSpecialApplication) {
                return false;
            }
        }
        if (layers != null && isSpecialWindow(w)) {
            Iterator it = layers.iterator();
            while (it.hasNext()) {
                String layer = (String) it.next();
                if (layer.contains(w.getWindowTag())) {
                    if (CastLog.DEBUG) {
                        CastLog.D(TAG, "skip win: " + w);
                    }
                    return false;
                }
            }
        }
        if (!w.isVisible() || (flags & 16) != 0) {
            return false;
        }
        w.getVisibleBounds(tmpRect);
        tmpRect.contains(x, y);
        w.getTouchableRegion(tmpRegion);
        return tmpRegion.contains(x, y);
    }

    public boolean dispatchInputEvent(int displayId, InputEvent event) {
        if (CastLog.DEBUG) {
            CastLog.D(TAG, "dispatchInputEvent fd = " + displayId + " ev = " + event);
        }
        if (event == null || !(event instanceof MotionEvent)) {
            return false;
        }
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent dc = this.mRoot.getDefaultDisplay();
                if (dc == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                List<String> filterLayers = VivoCastModuleImpl.getInstance().getLayerFilter(displayId);
                if (filterLayers == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                final MotionEvent mevent = (MotionEvent) event;
                final MotionEvent revent = MotionEvent.obtain(mevent);
                final WindowState win = getTouchableWinAtPoint(dc, filterLayers, mevent.getX(), mevent.getY());
                if (win == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                Rect frame = win.getFrame();
                if (frame != null && (frame.top != 0 || frame.left != 0)) {
                    if (CastLog.DEBUG) {
                        CastLog.D(TAG, "offset x:" + frame.left + " ,y:" + frame.top);
                    }
                    mevent.offsetLocation(-frame.left, -frame.top);
                }
                if (win.mGlobalScale != 1.0d) {
                    mevent.scale(1.0f / win.mGlobalScale);
                }
                this.mCms.mAtms.mUiHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.10
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            VivoFreeformWindowManager.getInstance().sendPointerEventForFreeformWindow(revent);
                        } catch (Exception e) {
                            CastLog.W(VivoCastProcessController.TAG, "dispatchInputEvent exception", e);
                        }
                    }
                });
                this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.11
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            CastLog.D(VivoCastProcessController.TAG, "dispatchInputEvent " + MotionEvent.actionToString(mevent.getAction()) + " to " + win);
                            win.mClient.dispatchInputEventForCast(mevent);
                        } catch (RemoteException e) {
                            CastLog.W(VivoCastProcessController.TAG, "dispatchInputEvent win " + win + " error!!");
                        }
                    }
                });
                WindowManagerService.resetPriorityAfterLockedSection();
                return true;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private boolean isParentAnimating(WindowState w) {
        Task task = w.getTask();
        if (task != null) {
            boolean taskAnimating = task.isAnimating();
            boolean taskInTransition = task.inTransition();
            if (taskAnimating || taskInTransition) {
                CastLog.W("AI_Agent", "isTaskAnimating animating=" + taskAnimating + ", inTransition=" + taskInTransition + ", win=" + w);
                return true;
            }
        }
        if (w.mActivityRecord != null) {
            boolean activityAnimating = w.mActivityRecord.isAnimating();
            boolean activityInTransition = w.mActivityRecord.inTransition();
            if (activityAnimating || activityInTransition) {
                CastLog.W("AI_Agent", "isActivityAnimating animating=" + activityAnimating + ", inTransition=" + activityInTransition + ", win=" + w);
                return true;
            }
            return false;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: isValidTouchableWin, reason: merged with bridge method [inline-methods] */
    public boolean lambda$injectInputEvent$6(WindowState w, String packageName, float xf, float yf) {
        if (w.getParent() == null || !(packageName == null || packageName.equals(w.mAttrs.packageName))) {
            return false;
        }
        if (isParentAnimating(w)) {
            return true;
        }
        if (!w.isVisible()) {
            if (CastLog.DEBUG) {
                CastLog.D("AI_Agent", "isValidTouchableWin notVisible w= " + w);
            }
            return false;
        }
        if ((w.mAttrs.flags & 16) != 0) {
            if (CastLog.DEBUG) {
                CastLog.D("AI_Agent", "isValidTouchableWin NOT_TOUCHABLE w= " + w);
            }
            return false;
        }
        Region tmpRegion = new Region();
        w.getTouchableRegion(tmpRegion);
        if (tmpRegion.getBounds().isEmpty()) {
            if (CastLog.DEBUG) {
                CastLog.D("AI_Agent", "isValidTouchableWin TouchableRegion empty w= " + w + ", tmpRegion=" + tmpRegion);
            }
            return false;
        }
        int x = (int) xf;
        int y = (int) yf;
        Rect tmpRect = new Rect();
        w.getVisibleBounds(tmpRect);
        boolean found = tmpRect.contains(x, y);
        if (CastLog.DEBUG) {
            CastLog.D("AI_Agent", "isValidTouchableWin w= " + w + ", tmpRect=" + tmpRect + ", tmpRegion=" + tmpRegion + ", found=" + found);
        }
        return found;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: canReceiveKeys, reason: merged with bridge method [inline-methods] */
    public boolean lambda$injectInputEvent$7(WindowState w, String packageName) {
        if (w.getParent() == null || !(packageName == null || packageName.equals(w.mAttrs.packageName))) {
            return false;
        }
        if (isParentAnimating(w)) {
            return true;
        }
        if (!w.isVisible()) {
            if (CastLog.DEBUG) {
                CastLog.D("AI_Agent", "canReceiveKeys notVisible w= " + w);
            }
            return false;
        }
        if ((w.mAttrs.flags & 8) == 0) {
            return true;
        }
        if (CastLog.DEBUG) {
            CastLog.D("AI_Agent", "canReceiveKeys FLAG_NOT_FOCUSABLE w= " + w);
        }
        return false;
    }

    public int injectInputEvent(final InputEvent event, final String packageName, int windowId) throws Throwable {
        WindowState win;
        final float yf;
        Rect frame;
        float scale;
        int offsetLeft;
        int offsetLeft2;
        CastLog.D("AI_Agent", "injectInputEvent ev = " + event + ", packageName=" + packageName + ", windowId=" + windowId);
        if (event == null || packageName == null) {
            return -1;
        }
        IBinder windowToken = null;
        boolean fromWindowId = windowId != -1;
        if (fromWindowId && (windowToken = AccessibilityManagerInternal.get().getWindowToken(windowId, 0)) == null) {
            CastLog.E("AI_Agent", "dispatchInputEvent cannot find windowToken by windowId " + windowId);
            return -1;
        }
        int displayId = event.getDisplayId();
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                if (windowToken != null) {
                    try {
                        win = (WindowState) this.mCms.mAtms.mWindowManager.mWindowMap.get(windowToken);
                    } catch (Throwable th) {
                        th = th;
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                } else {
                    win = null;
                }
                if (fromWindowId) {
                    if (win != null) {
                        if (!packageName.equals(win.mAttrs.packageName)) {
                            CastLog.E("AI_Agent", "Window not match packageName=" + packageName + ", window:" + win);
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return -1;
                        }
                        if (displayId != win.getDisplayId()) {
                            CastLog.E("AI_Agent", "DisplayId not match inputEventDisplayId=" + displayId + ", windowDisplayId=" + win.getDisplayId() + " , window:" + win);
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return -1;
                        }
                    } else {
                        CastLog.E("AI_Agent", "dispatchInputEvent cannot find WindowState by " + windowToken);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return -1;
                    }
                }
            } catch (Throwable th2) {
                th = th2;
            }
            try {
                DisplayContent dc = this.mRoot.getDisplayContent(displayId);
                if (dc == null) {
                    CastLog.E("AI_Agent", "Display not exist displayId = " + displayId);
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return -1;
                }
                if (event instanceof MotionEvent) {
                    MotionEvent mevent = (MotionEvent) event;
                    final float xf = mevent.getX();
                    float yf2 = mevent.getY();
                    if (win == null) {
                        yf = yf2;
                        win = dc.getWindow(new Predicate() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda11
                            @Override // java.util.function.Predicate
                            public final boolean test(Object obj) {
                                return this.f$0.lambda$injectInputEvent$6(packageName, xf, yf, (WindowState) obj);
                            }
                        });
                    } else {
                        yf = yf2;
                        if (!lambda$injectInputEvent$6(win, null, xf, yf)) {
                            win = null;
                        }
                    }
                    if (win != null) {
                        if (isParentAnimating(win)) {
                            CastLog.E("AI_Agent", "dispatchMotionEvent animating " + win);
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return 0;
                        }
                        int offsetTop = 0;
                        float scale2 = 1.0f;
                        Rect frame2 = win.getFrame();
                        if (win.inVivoFreeformWindowingMode()) {
                            Task rootTask = win.mActivityRecord != null ? win.mActivityRecord.getRootTask() : null;
                            if (rootTask != null && rootTask.getTaskDisplayArea() != null) {
                                Rect bound = rootTask.getTaskDisplayArea().getVivoFreeformTaskDisplayBounds(rootTask);
                                scale2 = rootTask.getTaskDisplayArea().getVivoFreeformTaskScale(rootTask);
                                if (bound == null) {
                                    offsetLeft2 = 0;
                                } else {
                                    int offsetLeft3 = bound.left;
                                    int offsetLeft4 = bound.top;
                                    offsetTop = offsetLeft4;
                                    offsetLeft2 = offsetLeft3;
                                }
                            } else {
                                offsetLeft2 = 0;
                            }
                            offsetLeft = offsetLeft2;
                            scale = scale2;
                            frame = frame2;
                        } else {
                            frame = frame2;
                            if (frame != null && (frame.top != 0 || frame.left != 0)) {
                                offsetLeft = frame.left;
                                offsetTop = frame.top;
                                scale = 1.0f;
                            } else {
                                scale = 1.0f;
                                offsetLeft = 0;
                            }
                        }
                        if (CastLog.DEBUG) {
                            CastLog.D("AI_Agent", "offset x=" + offsetLeft + " ,y=" + offsetTop + ", scale=" + scale);
                        }
                        mevent.offsetLocation(-offsetLeft, -offsetTop);
                        if (win.mGlobalScale != 1.0d) {
                            CastLog.D("AI_Agent", "mGlobalScale= " + win.mGlobalScale);
                            mevent.scale(1.0f / win.mGlobalScale);
                        }
                        if (scale != 1.0d) {
                            CastLog.D("AI_Agent", "scale = " + scale);
                            mevent.scale(1.0f / scale);
                        }
                    }
                } else if (event instanceof KeyEvent) {
                    if (win == null) {
                        win = dc.getWindow(new Predicate() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda12
                            @Override // java.util.function.Predicate
                            public final boolean test(Object obj) {
                                return this.f$0.lambda$injectInputEvent$7(packageName, (WindowState) obj);
                            }
                        });
                    } else if (!lambda$injectInputEvent$7(win, null)) {
                        win = null;
                    }
                    if (win != null && isParentAnimating(win)) {
                        CastLog.E("AI_Agent", "dispatchKeyEvent animating " + win);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return 0;
                    }
                }
                final WindowState targetWin = win;
                if (targetWin != null) {
                    Task targetTask = targetWin.getTask();
                    if (targetTask != null) {
                        boolean animating = targetTask.isAnimating();
                        boolean inTransition = targetTask.inTransition();
                        if (animating || inTransition) {
                            CastLog.E("AI_Agent", "dispatchInputEvent animating " + targetWin);
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return 0;
                        }
                    }
                    this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController.12
                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                CastLog.D("AI_Agent", "dispatchInputEvent to " + targetWin + ", event: " + event);
                                targetWin.mClient.dispatchInputEventForCast(event);
                            } catch (RemoteException e) {
                                CastLog.W("AI_Agent", "dispatchInputEvent targetWin " + targetWin + " error!!");
                            }
                        }
                    });
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return 1;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return -1;
            } catch (Throwable th3) {
                th = th3;
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public boolean isWindowInAITask(IBinder windowToken) {
        WindowState windowState;
        WindowState win;
        if (!VivoCastModuleImpl.getInstance().isAITaskRunning()) {
            return false;
        }
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            if (windowToken == null) {
                windowState = null;
            } else {
                try {
                    windowState = (WindowState) this.mCms.mAtms.mWindowManager.mWindowMap.get(windowToken);
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            win = windowState;
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return VivoCastModuleImpl.getInstance().isAppInAITask(win);
    }

    public void computeWindowsForAccessibility(int displayId) {
        CastLog.D("AI_Agent", "computeWindowsForAccessibility displayId=" + displayId);
        AccessibilityManagerInternal allM = (AccessibilityManagerInternal) LocalServices.getService(AccessibilityManagerInternal.class);
        allM.triggerClientChanged();
        WindowManagerInternal wm = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        wm.computeWindowsForAccessibility(displayId);
    }

    /* JADX WARN: Removed duplicated region for block: B:37:0x00ee  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int blockActivityStartByController(com.android.server.wm.ActivityRecord r19, int r20) {
        /*
            Method dump skipped, instructions count: 261
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoCastProcessController.blockActivityStartByController(com.android.server.wm.ActivityRecord, int):int");
    }

    final class KillHandler extends Handler {
        public KillHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 203:
                    VivoCastProcessController.this.handleCastActivityControllerTimeout();
                    break;
                default:
                    super.handleMessage(msg);
                    break;
            }
        }
    }

    void handleCastActivityControllerTimeout() {
        int castControllerPid = VivoSystemEventHelper.getInstance().mControllerPid;
        int castControllerUid = VivoSystemEventHelper.getInstance().mControllerUid;
        CastLog.I(TAG, "VivoCastControllerPid: " + castControllerPid + " VivoCastControllerUid:" + castControllerUid);
        if (castControllerPid <= 0) {
            return;
        }
        CastLog.I(TAG, "kill vivo cast activity controller because of timeout!");
        if (!VivoAmsUtils.ensureCorrectProcess(castControllerPid, castControllerUid)) {
            return;
        }
        Process.killProcess(castControllerPid);
    }

    public void waitForSyncFinishedIfNeed(boolean targetIndependentDisplay, ActivityStarter.Request request) {
        ActivityOptions activityOptions;
        if (!VivoCastManagerPolicy.isAnyDisplayRunning()) {
            return;
        }
        Transition collectingTransition = null;
        if (request != null) {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mCms.mAtms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    SafeActivityOptions safeActivityOptions = request.activityOptions;
                    if (safeActivityOptions == null) {
                        activityOptions = null;
                    } else {
                        activityOptions = safeActivityOptions.getOptions(this.mCms.mAtms.mTaskSupervisor);
                    }
                    ActivityRecord sr = ActivityRecord.forTokenLocked(request.resultTo);
                    boolean srIndependent = sr != null && VivoCastManager.isTransitionIndependent(sr.getDisplayId());
                    boolean launchDisplayIdIndependent = activityOptions != null && VivoCastManager.isTransitionIndependent(activityOptions.getLaunchDisplayId());
                    targetIndependentDisplay = srIndependent || launchDisplayIdIndependent;
                    if (CastLog.DEBUG) {
                        CastLog.D(TAG, "startActivity options:" + activityOptions + " intent:" + request.intent + " sr:" + sr + " targetIndependentDisplay=" + targetIndependentDisplay);
                    }
                } finally {
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
        boolean waitForSyncFinished = false;
        TransitionController transitionController = this.mCms.mAtms.getTransitionController();
        WindowManagerGlobalLock windowManagerGlobalLock2 = this.mCms.mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock2) {
            if (transitionController != null) {
                try {
                    collectingTransition = transitionController.getCollectingTransition();
                } catch (Throwable th) {
                    throw th;
                }
            }
            int collectingDisplayId = collectingTransition != null ? collectingTransition.getDisplayIdForCast() : -1;
            if (this.mCms.mAtms.mWindowManager.mSyncEngine.hasActiveSync() && collectingTransition != null) {
                boolean isCollectingIndependent = VivoCastManager.isTransitionIndependent(collectingDisplayId);
                if (targetIndependentDisplay) {
                    if (!isCollectingIndependent) {
                        CastLog.D(TAG, "Wait because caller from independentDisplay collectingDisplayId=" + collectingDisplayId + " collectingTransition:" + collectingTransition);
                        waitForSyncFinished = true;
                    }
                } else if (isCollectingIndependent) {
                    CastLog.D(TAG, "Wait because independentDisplay collecting collectingDisplayId=" + collectingDisplayId + " collectingTransition:" + collectingTransition);
                    waitForSyncFinished = true;
                }
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (waitForSyncFinished) {
            this.mSycnWaitNum++;
            try {
                synchronized (this.mSyncLock) {
                    if (this.mSycnWaitNum > 2) {
                        this.mSyncLock.notifyAll();
                    } else {
                        this.mSyncLock.wait(3000L);
                    }
                }
            } catch (InterruptedException e) {
            }
            this.mSycnWaitNum = 0;
            CastLog.D(TAG, "Wake!!! as SyncEngine has no ActiveSync");
        }
    }

    public void notifySyncFinished() {
        synchronized (this.mSyncLock) {
            this.mSyncLock.notifyAll();
        }
        if (CastLog.DEBUG) {
            CastLog.D(TAG, "BLASTSyncEngine notifyAll!!!");
        }
    }

    public boolean isTransitionIndependent(Transition running, Transition incoming) {
        int runningDisplayId = running.getDisplayIdForCast();
        int incomingDisplayId = incoming.getDisplayIdForCast();
        if (runningDisplayId != -1 && incomingDisplayId != -1 && runningDisplayId != incomingDisplayId) {
            if (VivoCastManager.isTransitionIndependent(runningDisplayId) || VivoCastManager.isTransitionIndependent(incomingDisplayId)) {
                CastLog.D(TAG, "forceIndependent!!!! runningDisplayId=" + runningDisplayId + " incomingDisplayId=" + incomingDisplayId);
                return true;
            }
            return false;
        }
        return false;
    }

    /* JADX WARN: Finally extract failed */
    /* JADX WARN: Removed duplicated region for block: B:119:0x0100 A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:68:0x00f9 A[Catch: all -> 0x01c4, TryCatch #1 {all -> 0x01c4, blocks: (B:41:0x0078, B:42:0x007c, B:44:0x0082, B:46:0x00ad, B:49:0x00b6, B:51:0x00ba, B:53:0x00c2, B:56:0x00cc, B:60:0x00d9, B:68:0x00f9, B:70:0x0100, B:72:0x010d, B:73:0x0131, B:77:0x0139, B:66:0x00ea, B:80:0x016c), top: B:113:0x0078 }] */
    /* JADX WARN: Removed duplicated region for block: B:78:0x0162  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean reparentOrAbortStartIfNeed(com.android.server.wm.ActivityStarter.Request r19, int r20) {
        /*
            Method dump skipped, instructions count: 460
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoCastProcessController.reparentOrAbortStartIfNeed(com.android.server.wm.ActivityStarter$Request, int):boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reparentOrAbortStartIfNeed$9(int displayId) {
        removeAllTask(displayId, false);
    }

    private Object getReparentWaitLock(int displayId) {
        Object obj;
        synchronized (this.mReparentWaitLocks) {
            obj = this.mReparentWaitLocks.get(displayId);
        }
        return obj;
    }

    private void setReparentWaitLockIfNeed(int displayId) {
        synchronized (this.mReparentWaitLocks) {
            if (!this.mReparentWaitLocks.contains(displayId)) {
                this.mReparentWaitLocks.put(displayId, new Object());
            }
        }
    }

    public void notifyActivityStopped(ActivityRecord r) {
        VivoSystemEventHelper.getInstance().notifyActivityStopped(r);
        notifyReparentFinishedIfNeed(r);
    }

    private void notifyReparentFinishedIfNeed(ActivityRecord r) {
        int index;
        if (this.mWaitingToBackRecords.size() > 0 && (index = this.mWaitingToBackRecords.indexOfValue(r)) >= 0) {
            int displayId = this.mWaitingToBackRecords.keyAt(index);
            CastLog.D(TAG, "notifyReparentFinishedIfNeed r:" + r + " lastDisplayId:" + displayId);
            Object lock = getReparentWaitLock(displayId);
            synchronized (lock) {
                lock.notifyAll();
            }
            this.mWaitingToBackRecords.removeAt(index);
        }
    }

    public boolean shouldUseSnapShot(ActivityRecord r) {
        if (this.mUseSnapShotMaps.remove(r.token) != null) {
            CastLog.D(TAG, "Skip snapShot by UIPreload for: " + r);
            return false;
        }
        return true;
    }

    public void leaveCastFocusedMode() {
        if (this.mGlobalFocusedZone == 0) {
            return;
        }
        this.mGlobalFocusedZone = 0;
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$leaveCastFocusedMode$10();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$leaveCastFocusedMode$10() {
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                if (!VivoCastManagerPolicy.isCarDisplayRunning()) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                DisplayContent dc = this.mRoot.getDisplayContent(VivoCastManagerPolicy.getCarDisplayId());
                if (dc != null && dc.updateFocusedZone(0)) {
                    CastLog.D(TAG, "leaveCastFocusedMode update!");
                    this.mCms.mWms.updateFocusedWindowLocked(0, true);
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public int getFocusedWindowForCast() {
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                WindowState win = this.mRoot.getTopFocusedDisplayContent().mCurrentFocus;
                if (win == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return -1;
                }
                if (win.getName().contains("VivoCarToolBar")) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return 1;
                }
                if (VivoCastManagerPolicy.isCarDisplay(win.getDisplayId())) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return 0;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return 2;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public boolean updateFocusedWindowForCast(int zone) {
        if (!VivoCastManagerPolicy.isCarDisplayRunning()) {
            return false;
        }
        CastLog.D(TAG, "setFocusedZone = " + zone);
        this.mGlobalFocusedZone = zone;
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent dc = this.mRoot.getDisplayContent(VivoCastManagerPolicy.getCarDisplayId());
                if (dc != null && dc.updateFocusedZone(zone)) {
                    if (dc.getDisplayId() != this.mRoot.getTopFocusedDisplayContent().getDisplayId()) {
                        CastLog.D(TAG, "updateFocusedWindow not in vivodisplay!");
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return false;
                    }
                    CastLog.D(TAG, "setFocusedZone update!");
                    this.mCms.mWms.updateFocusedWindowLocked(0, true);
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return true;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void notifyFocusedWindowChanged() {
        VivoSystemEventHelper.getInstance().publishFocusedWindowChanged(getFocusedWindowForCast());
    }

    public IBinder getTopWindowTokenInDisplay(int displayId) {
        WindowManagerGlobalLock globalLock = this.mCms.mAtms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent displayContent = this.mRoot.getDisplayContent(displayId);
                if (displayContent == null) {
                    CastLog.W(TAG, "Invalid displayId " + displayId + " for topWindow!");
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                this.topWindow = null;
                displayContent.forAllWindows(new Consumer() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda9
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        this.f$0.lambda$getTopWindowTokenInDisplay$11((WindowState) obj);
                    }
                }, true);
                if (this.topWindow == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                CastLog.I(TAG, "Accessibility top win: " + this.topWindow);
                IBinder iBinderAsBinder = this.topWindow.mClient.asBinder();
                WindowManagerService.resetPriorityAfterLockedSection();
                return iBinderAsBinder;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$getTopWindowTokenInDisplay$11(WindowState w) {
        if (this.topWindow == null && w.getParent() != null && (w.getParent() instanceof ActivityRecord) && w.isVisible() && w.canReceiveKeys()) {
            this.topWindow = w;
        }
    }

    Configuration getDisplayOverrideConfiguration(int displayId) {
        DisplayContent displayContent = this.mRoot.getDisplayContent(displayId);
        if (displayContent == null) {
            CastLog.D(TAG, "Couldn't find display " + displayId);
            return null;
        }
        return displayContent.getRequestedOverrideConfiguration();
    }

    public void setDisplayNightMode(int displayId, int on) {
        CastLog.D(TAG, "setDisplayNightMode displayId= " + displayId + " on= " + on + " callingPid=" + Binder.getCallingPid());
        if (!VivoCastManager.independentNightMode(displayId)) {
            CastLog.W(TAG, "setDisplayNightMode without VIVO_INDEPENDENT_NIGHT_MODE_DISPLAY displayId= " + displayId);
            return;
        }
        long origId = Binder.clearCallingIdentity();
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mCms.mAtms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    this.mCms.mAtms.deferWindowLayout();
                    try {
                        DisplayContent displayContent = this.mRoot.getDisplayContent(displayId);
                        if (displayContent == null) {
                            CastLog.W(TAG, "setDisplayNightMode display not exist displayId= " + displayId);
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                        this.mNightMap.put(displayId, on);
                        Configuration tempConfig = new Configuration();
                        if (on != 0) {
                            tempConfig.setTo(displayContent.getConfiguration());
                        } else {
                            tempConfig.setTo(this.mCms.mAtms.getGlobalConfiguration());
                        }
                        tempConfig.seq = this.mCms.mAtms.increaseConfigurationSeqLocked();
                        adjustNightModeForCast(displayId, tempConfig);
                        displayContent.performDisplayOverrideConfigUpdate(tempConfig);
                        ActivityRecord topActivity = displayContent.topRunningActivity();
                        if (topActivity != null) {
                            topActivity.ensureActivityConfiguration();
                        }
                        WindowManagerService.resetPriorityAfterLockedSection();
                    } finally {
                        this.mCms.mAtms.continueWindowLayout();
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        } finally {
            Binder.restoreCallingIdentity(origId);
        }
    }

    public void adjustNightModeForCast(int displayId, Configuration config) {
        int nightMode;
        if (!VivoCastManager.independentNightMode(displayId) || config == null) {
            return;
        }
        int nightModeOn = this.mNightMap.get(displayId);
        if (CastLog.DEBUG) {
            CastLog.D(TAG, "adjustNightModeForCast displayId= " + displayId + " config.uiMode=0x" + Integer.toHexString(config.uiMode) + " nightModeOn=" + nightModeOn);
        }
        if (nightModeOn > 0) {
            nightMode = 32;
        } else if (nightModeOn < 0) {
            nightMode = 16;
        } else {
            return;
        }
        int currentUiMode = config.uiMode;
        int currentNightMode = currentUiMode & 48;
        int validNightMode = nightMode & 48;
        if (currentNightMode == validNightMode) {
            return;
        }
        config.uiMode = (currentUiMode & (-49)) | validNightMode;
        if (CastLog.DEBUG) {
            CastLog.D(TAG, "Night mode changed displayId= " + displayId + " isNightMode=0x" + Integer.toHexString(config.uiMode));
        }
    }

    private WindowState findDragDropWindow(DisplayContent displaycontent, final String windowTitle) {
        this.mFoundDropWindow = null;
        displaycontent.forAllWindows(new Consumer() { // from class: com.android.server.wm.VivoCastProcessController$$ExternalSyntheticLambda3
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$findDragDropWindow$12(windowTitle, (WindowState) obj);
            }
        }, true);
        return this.mFoundDropWindow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$findDragDropWindow$12(String windowTitle, WindowState w) {
        if (this.mFoundDropWindow == null && w.isVisible()) {
            if (windowTitle.equals(w.toString()) || windowTitle.equals(w.getWindowTag())) {
                this.mFoundDropWindow = w;
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:73:0x0235 A[Catch: all -> 0x023a, TryCatch #4 {all -> 0x023a, blocks: (B:14:0x006e, B:16:0x0078, B:17:0x0080, B:20:0x0085, B:22:0x008b, B:25:0x009c, B:26:0x00a4, B:29:0x00a9, B:30:0x00ca, B:41:0x01b4, B:42:0x01bc, B:55:0x01e6, B:57:0x01f0, B:67:0x0225, B:64:0x021a, B:71:0x022b, B:73:0x0235, B:75:0x0239, B:32:0x00d6, B:33:0x00fd, B:36:0x013f, B:37:0x0142, B:38:0x0171, B:39:0x0197, B:23:0x0092), top: B:83:0x006e }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void dispatchDragEvent(int r49, int r50, int r51, android.content.ClipDescription r52, android.content.ClipData r53, java.lang.String r54) {
        /*
            Method dump skipped, instructions count: 588
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoCastProcessController.dispatchDragEvent(int, int, int, android.content.ClipDescription, android.content.ClipData, java.lang.String):void");
    }

    public String getRemoteWindowAtPoint(int x, int y) {
        WindowManagerGlobalLock globalLock = this.mCms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                DisplayContent displayContent = this.mRoot.getDisplayContent(0);
                if (displayContent == null) {
                    CastLog.D(TAG, "getTouchableWindowTitleAtPoint: display content is null");
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                WindowState targetWindow = displayContent.getTouchableWinAtPointLocked(x, y);
                if (targetWindow == null) {
                    CastLog.D(TAG, "getTouchableWindowTitleAtPoint: touched window is null");
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                String string = targetWindow.toString();
                WindowManagerService.resetPriorityAfterLockedSection();
                return string;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void updateScreenWakelock(boolean hold, boolean virtual) {
        if (virtual) {
            this.mVirtualHoldScreen = hold;
        } else {
            this.mLocalHoldScreen = hold;
        }
        VivoSystemEventHelper.getInstance().notifyScreenWakelock(this.mVirtualHoldScreen | this.mLocalHoldScreen);
    }
}
