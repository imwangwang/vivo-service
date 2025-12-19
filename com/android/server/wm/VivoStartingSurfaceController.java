package com.android.server.wm;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.XmlResourceParser;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.view.WindowManager;
import android.window.TransitionInfo;
import android.window.WindowAnimBoostManager;
import com.android.internal.util.XmlUtils;
import com.android.server.IVivoQosInjector;
import com.android.server.LocalServices;
import com.android.server.UiModeManagerInternal;
import com.android.server.VivoSystemServiceFactory;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.android.server.wm.Transition;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoStartingSurfaceController {
    public static final String ACTION_THEME_CHANGE = "intent.action.theme.changed";
    private static final String ATTRIBUTE_CONFIG = "config";
    private static final String ATTRIBUTE_ENABLE = "enable";
    private static final String ATTRIBUTE_PACKAGE = "package";
    private static final long BACKOFF_MILLIS = 1000;
    private static final String KEY_ACTIVITY_CONFIGS = "activityConfigs";
    private static final String KEY_FORBIDDEN_ACTIVITY = "forbiddenActivities";
    private static final long MAX_BACKOFF_MILLIS = 300000;
    private static final String SETTINGS_KEY_NIGHT_MODE = "vivo_nightmode_used";
    private static final String SETTINGS_KEY_VOS_NIGHT_MODE = "vos_nightmode_state";
    private static final String TAG = "VivoStaringSurfaceController";
    public static final String TAG_GLOBAL_THEME = "whole";
    private static final String TAG_ITEM = "item";
    private static final String TAG_ITEMS = "items";
    private static final int TYPE_SECURE = 1;
    private static final int TYPE_SYSTEM = 0;
    private Handler mCaptureHandler;
    private ActivityRecord mCurrentTopResumed;
    private BroadcastReceiver mGlobalThemeChangedReceiver;
    private int mLoadConfigBackoffAttempts;
    private boolean mNightMode;
    private UiModeManagerInternal mUiModeMgr;
    private WindowManagerService mWmService;
    private final Map<IBinder, WindowDrawnTimeoutRunnable> mWindowDrawnTimeoutRunnables = new ArrayMap(2);
    private final Runnable mLoadConfigsRunnable = new Runnable() { // from class: com.android.server.wm.VivoStartingSurfaceController$$ExternalSyntheticLambda2
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.tryLoadAnimationBoostConfig();
        }
    };
    private final ActivityManager.TaskDescription mCurrentTaskDescription = new ActivityManager.TaskDescription();
    private final Map<String, WindowAnimBoostManager.AnimBoostConfig> mAnimBoostConfigSet = new ArrayMap();
    private final Map<String, WindowAnimBoostManager.StartingSurfaceInfo> mStartingSurfaceInfoSet = new FixedLengthLinkedHashMap(1000);
    private final Map<Integer, AnimBoostChangingInfo> mAnimBoostChangingInfoSet = new FixedLengthLinkedHashMap(10);
    private final Map<String, Boolean> mSupportedActivityCache = new FixedLengthLinkedHashMap(1000);
    private IVivoQosInjector mQosInjector = null;
    private final CopyOnWriteArrayList<String> NoAnimationActivity = new CopyOnWriteArrayList<>();
    private boolean isUseGlobalTheme = false;

    private static class VivoStartingSurfaceControllerHolder {
        private static final VivoStartingSurfaceController S_VIVO_STARTING_SURFACE_CONTROLLER = new VivoStartingSurfaceController();

        private VivoStartingSurfaceControllerHolder() {
        }
    }

    public static VivoStartingSurfaceController getInstance() {
        return VivoStartingSurfaceControllerHolder.S_VIVO_STARTING_SURFACE_CONTROLLER;
    }

    void systemReady(WindowManagerService service) {
        this.mWmService = service;
        this.mCaptureHandler = service.getCaptureHanderInstance();
        this.mUiModeMgr = (UiModeManagerInternal) LocalServices.getService(UiModeManagerInternal.class);
        tryLoadAnimationBoostConfig();
        registerNightModeChange();
        registerGlobalThemeChanged();
        VivoSystemServiceFactory vivoSystemServiceFactory = VivoSystemServiceFactory.getSystemServiceFactoryImpl();
        if (vivoSystemServiceFactory != null) {
            this.mQosInjector = vivoSystemServiceFactory.createVivoQosInjector();
        }
    }

    void registerNightModeChange() {
        ContentResolver resolver = this.mWmService.mContext.getContentResolver();
        ContentObserver nightModeContentObserver = new NightModeContentObserver(this.mCaptureHandler);
        Uri nightModeUri = settingsGetUriFor("vivo_nightmode_used", 0);
        Uri vosNightModeUri = settingsGetUriFor("vos_nightmode_state", 0);
        if (nightModeUri != null) {
            resolver.registerContentObserver(nightModeUri, true, nightModeContentObserver, -1);
        } else {
            VSlog.d(TAG, "nightModeUri is null");
        }
        if (vosNightModeUri != null) {
            resolver.registerContentObserver(vosNightModeUri, true, nightModeContentObserver, -1);
        } else {
            VSlog.d(TAG, "vosNightModeUri is null");
        }
        refreshNightMode();
        VSlog.d(TAG, "registerNightModeChange");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Uri settingsGetUriFor(String name, int type) {
        try {
            switch (type) {
                case 0:
                    return Settings.System.getUriFor(name);
                case 1:
                    return Settings.Secure.getUriFor(name);
                default:
                    return null;
            }
        } catch (Exception e) {
            VSlog.e(TAG, "get settings Uri failed, name: " + name);
            return null;
        }
    }

    void informActivityCreated(IBinder token, WindowAnimBoostManager.WindowAnimBoostInfo animBoostInfo) {
        ActivityRecord a = ActivityRecord.forTokenLocked(token);
        if (a == null) {
            return;
        }
        if (animBoostInfo == null || !validateAnimationSettings()) {
            VSlog.e(TAG, "ShellStartingSurface: invalid parameter on activity created: " + a);
            return;
        }
        if (!supportsAnimationBoost(a) || a.isRelaunching()) {
            return;
        }
        a.mWindowAnimBoostInfo.nightMode = animBoostInfo.nightMode;
        a.mWindowAnimBoostInfo.activityCreatedAttr = animBoostInfo.activityCreatedAttr;
        a.mWindowAnimBoostInfo.activityCreated = true;
        WindowAnimBoostManager.StartingSurfaceInfo info = getStartingSurfaceInfo(a);
        if (info == null) {
            info = createStartingSurfaceInfo(a);
        }
        info.nightMode = animBoostInfo.nightMode;
        info.autoNightMode = animBoostInfo.activityCreatedAttr.nightMode == 1;
        info.animation = animBoostInfo.activityCreatedAttr.windowAnimations;
        VSlog.d(TAG, "ShellStartingSurface: informActivityCreated, Activity:" + a + ", info:" + info);
        if (getAnimBoostStrategy(a, WindowAnimBoostManager.AnimBoostStrategy.ADAPTIVE) == WindowAnimBoostManager.AnimBoostStrategy.WAIT_CREATED && a.mWindowAnimBoostInfo.timeOut) {
            if (this.mQosInjector != null) {
                this.mQosInjector.notifyAppStartParameter(a.packageName, "is_exception", 1, (Bundle) null);
            }
            Runnable r = this.mWindowDrawnTimeoutRunnables.get(a.token);
            if (r != null) {
                this.mCaptureHandler.removeCallbacks(r);
            }
            this.mCaptureHandler.post(new Runnable() { // from class: com.android.server.wm.VivoStartingSurfaceController$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$informActivityCreated$0();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$informActivityCreated$0() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mWmService.mWindowPlacerLocked.performSurfacePlacement(false);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void reportMainColor(WindowState w, int mainColor) {
        ActivityRecord r;
        if (w != null && !(w.mStartingData instanceof SplashScreenStartingData) && !w.isChildWindow() && (r = w.mActivityRecord) != null) {
            r.mWindowAnimBoostInfo.mainColor.setOriginColor(mainColor);
            WindowAnimBoostManager.StartingSurfaceInfo surfaceInfo = getStartingSurfaceInfo(r);
            if (surfaceInfo == null) {
                surfaceInfo = createStartingSurfaceInfo(r);
            }
            surfaceInfo.mainColor.setOriginColor(mainColor);
            VSlog.d(TAG, "ShellStartingSurface: reportMainColor, Activity:" + r + ", mainColor: 0x" + Integer.toHexString(mainColor));
        }
    }

    void calculateAnimBoostChangeInfo(Transition t, ArrayList<Transition.ChangeInfo> infos) {
        WindowAnimBoostManager.StartingSurfaceColor showSurfaceColor;
        WindowAnimBoostManager.StartingSurfaceColor hideSurfaceColor;
        WindowAnimBoostManager.StartingSurfaceColor.ColorMode hideActivityColorMode;
        AnimBoostChangingInfo curAnimBoostChangingInfo = this.mAnimBoostChangingInfoSet.remove(Integer.valueOf(t.getSyncId()));
        if (!WindowAnimBoostManager.TRANSITION_STARTING_SURFACE_ENABLE || !WindowAnimBoostManager.isOpenTransition(t.mType) || !validateAnimationSettings() || infos == null || curAnimBoostChangingInfo == null) {
            return;
        }
        Transition.ChangeInfo showInfo = null;
        ActivityRecord hideActivity = curAnimBoostChangingInfo.mHideActivity;
        ActivityRecord showActivity = curAnimBoostChangingInfo.mShowActivity;
        if (!supportsAnimationBoost(showActivity)) {
            return;
        }
        Iterator<Transition.ChangeInfo> it = infos.iterator();
        while (it.hasNext()) {
            Transition.ChangeInfo changeInfo = it.next();
            if (changeInfo != null && changeInfo.mContainer != null && WindowAnimBoostManager.isOpenTransition(changeInfo.getTransitMode(changeInfo.mContainer))) {
                showInfo = changeInfo;
            }
        }
        WindowAnimBoostManager.StartingSurfaceInfo showSurfaceInfo = getStartingSurfaceInfo(showActivity);
        WindowAnimBoostManager.StartingSurfaceInfo hideSurfaceInfo = getStartingSurfaceInfo(hideActivity);
        if (showInfo != null && hideActivity != null && showActivity != null && supportsAnimationBoost(showActivity)) {
            WindowAnimBoostManager.WindowAnimBoostInfo finalStartingSurfaceInfo = new WindowAnimBoostManager.WindowAnimBoostInfo();
            finalStartingSurfaceInfo.coverFrom(showActivity.mWindowAnimBoostInfo);
            WindowAnimBoostManager.StartingSurfaceMode showSurfaceInfoMode = getStartingSurfaceMode(showActivity, WindowAnimBoostManager.StartingSurfaceMode.ADAPTIVE);
            if (showSurfaceInfo == null) {
                showSurfaceInfo = createStartingSurfaceInfo(showActivity);
            }
            if (showSurfaceInfo != null && WindowAnimBoostManager.StartingSurfaceColor.ColorMode.UNKNOWN != showSurfaceInfo.mainColor.getColorMode()) {
                showSurfaceColor = showSurfaceInfo.mainColor;
            } else {
                showSurfaceColor = WindowAnimBoostManager.StartingSurfaceColor.ColorMode.UNKNOWN != showActivity.mWindowAnimBoostInfo.mainColor.getColorMode() ? showActivity.mWindowAnimBoostInfo.mainColor : WindowAnimBoostManager.StartingSurfaceColor.UNKNOWN_COLOR;
            }
            WindowAnimBoostManager.StartingSurfaceColor.ColorMode showSurfaceColorMode = showSurfaceColor.getColorMode();
            if (hideSurfaceInfo != null && WindowAnimBoostManager.StartingSurfaceColor.ColorMode.UNKNOWN != hideSurfaceInfo.mainColor.getColorMode()) {
                hideSurfaceColor = hideSurfaceInfo.mainColor;
            } else {
                hideSurfaceColor = WindowAnimBoostManager.StartingSurfaceColor.ColorMode.UNKNOWN != hideActivity.mWindowAnimBoostInfo.mainColor.getColorMode() ? hideActivity.mWindowAnimBoostInfo.mainColor : WindowAnimBoostManager.StartingSurfaceColor.UNKNOWN_COLOR;
            }
            WindowAnimBoostManager.StartingSurfaceColor.ColorMode hideSurfaceColorMode = hideSurfaceColor.getColorMode();
            if (showSurfaceInfoMode == WindowAnimBoostManager.StartingSurfaceMode.ADAPTIVE) {
                if (showSurfaceColorMode == WindowAnimBoostManager.StartingSurfaceColor.ColorMode.UNKNOWN || (hideSurfaceColorMode != WindowAnimBoostManager.StartingSurfaceColor.ColorMode.UNKNOWN && showSurfaceInfo != null && showSurfaceInfo.formActivityColorMode != hideSurfaceColorMode)) {
                    finalStartingSurfaceInfo.mainColor.setOriginColor(hideSurfaceColor.getFinalColor());
                } else if (showSurfaceColorMode != WindowAnimBoostManager.StartingSurfaceColor.ColorMode.UNKNOWN && hideSurfaceColorMode != WindowAnimBoostManager.StartingSurfaceColor.ColorMode.UNKNOWN && showSurfaceInfo != null && showSurfaceInfo.formActivityColorMode == hideSurfaceColorMode) {
                    finalStartingSurfaceInfo.mainColor.setOriginColor(showSurfaceColor.getFinalColor());
                }
            } else if (showSurfaceInfoMode == WindowAnimBoostManager.StartingSurfaceMode.PRE_COLOR) {
                finalStartingSurfaceInfo.mainColor.setOriginColor(hideSurfaceColor.getFinalColor());
            } else if (showSurfaceInfoMode == WindowAnimBoostManager.StartingSurfaceMode.ALWAYS_LIGHT) {
                finalStartingSurfaceInfo.mainColor = WindowAnimBoostManager.StartingSurfaceColor.LIGHT_COLOR;
            } else if (showSurfaceInfoMode == WindowAnimBoostManager.StartingSurfaceMode.ALWAYS_DARK) {
                finalStartingSurfaceInfo.mainColor = WindowAnimBoostManager.StartingSurfaceColor.DARK_COLOR;
            } else if (showSurfaceInfoMode == WindowAnimBoostManager.StartingSurfaceMode.NIGHT_MODE) {
                finalStartingSurfaceInfo.mainColor = this.mNightMode ? WindowAnimBoostManager.StartingSurfaceColor.DARK_COLOR : WindowAnimBoostManager.StartingSurfaceColor.LIGHT_COLOR;
            }
            if (showSurfaceInfo != null && (hideActivityColorMode = hideActivity.mWindowAnimBoostInfo.mainColor.getColorMode()) != WindowAnimBoostManager.StartingSurfaceColor.ColorMode.UNKNOWN) {
                showSurfaceInfo.formActivityColorMode = hideActivityColorMode;
            }
            if (finalStartingSurfaceInfo.mainColor.getOriginColor() == 0) {
                finalStartingSurfaceInfo.mainColor.setOriginColor(this.mNightMode ? VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR : -1);
            }
            fillAnimBoostInfo(showActivity, finalStartingSurfaceInfo);
            showInfo.setWindowAnimBoostInfo(finalStartingSurfaceInfo);
        }
        VSlog.d(TAG, "ShellStartingSurface: calculateAnimBoostChangeInfo, t:" + t + ", show:" + showActivity + ", showInfo:" + (showActivity != null ? showActivity.mWindowAnimBoostInfo : "null") + ", showSurfaceInfo:" + showSurfaceInfo + ", hide:" + hideActivity + ", hideInfo:" + (hideActivity != null ? hideActivity.mWindowAnimBoostInfo : "null") + ", hideSurfaceInfo:" + hideSurfaceInfo);
    }

    private void fillAnimBoostInfo(ActivityRecord activity, WindowAnimBoostManager.WindowAnimBoostInfo out) {
        if (out == null || activity == null) {
            return;
        }
        out.theme = activity.info.theme;
        out.packageName = activity.packageName;
        out.userId = activity.mUserId;
    }

    public void resolveMainColorForAnimBoost(ActivityRecord activity) {
    }

    public void notifyTopResumedActivityChanged(ActivityRecord r, boolean onTop) {
        if (r == null) {
            return;
        }
        Task task = r.getTask();
        if (onTop) {
            String callingPkg = r.getCallingPackage();
            if (WindowAnimBoostManager.SYSTEM_LAUNCHER_ENTRY.contains(callingPkg)) {
                checkAndSetRequestResolveMainColor(r);
            }
            String componentString = r.mActivityComponent != null ? r.mActivityComponent.flattenToString() : "null";
            if (task != null && task.realActivity != null && componentString.equals(task.realActivity.flattenToShortString())) {
                checkAndSetRequestResolveMainColor(r);
                return;
            }
            return;
        }
        r.mWindowAnimBoostInfo.needResolveMainColor = false;
    }

    /* JADX WARN: Removed duplicated region for block: B:207:0x03c7  */
    /* JADX WARN: Removed duplicated region for block: B:210:0x03d3  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onOpenTransitionSetReady(com.android.server.wm.Transition r24, android.util.ArrayMap<com.android.server.wm.WindowContainer, com.android.server.wm.Transition.ChangeInfo> r25) {
        /*
            Method dump skipped, instructions count: 1090
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoStartingSurfaceController.onOpenTransitionSetReady(com.android.server.wm.Transition, android.util.ArrayMap):void");
    }

    private void checkAndSetRequestResolveMainColor(ActivityRecord activity) {
        if (activity == null) {
            return;
        }
        if (activity.isBBKLauncher() || activity.isActivityTypeDream() || activity.isActivityTypeHomeOrRecents()) {
            activity.mWindowAnimBoostInfo.needResolveMainColor = false;
        } else {
            activity.mWindowAnimBoostInfo.needResolveMainColor = true;
        }
    }

    private boolean validateAnimationSettings() {
        float[] animationScales = this.mWmService.getAnimationScales();
        return animationScales.length == 3 && animationScales[0] >= 1.0f && animationScales[1] >= 1.0f && animationScales[2] >= 1.0f;
    }

    private boolean identicalTaskDescription(ActivityManager.TaskDescription t1, ActivityManager.TaskDescription t2) {
        return t1 != null && t2 != null && t1.getBackgroundColor() == t2.getBackgroundColor() && t1.getBackgroundColorFloating() == t2.getBackgroundColorFloating() && t1.getPrimaryColor() == t2.getPrimaryColor() && t1.getNavigationBarColor() == t2.getNavigationBarColor() && t1.getStatusBarColor() == t2.getStatusBarColor();
    }

    public boolean validateOverrideAnimOptions(TransitionInfo.AnimationOptions options) {
        int type = options.getType();
        if (type == -1 || type == 0 || type == 5 || type == 6 || type == 13 || type == 50 || type == 1009 || type == 1010 || type == 2 || type == 3 || type == 4) {
            return false;
        }
        return (type == 1 && (options.getEnterResId() == 0 || options.getExitResId() == 0)) ? false : true;
    }

    public void notifyStartingSurfaceDrawn(WindowState windowState) {
        if (!WindowAnimBoostManager.TRANSITION_STARTING_SURFACE_ENABLE || windowState == null || !validateAnimationSettings() || !windowState.mTransitionController.isShellTransitionsEnabled() || windowState.mActivityRecord == null) {
            return;
        }
        this.mCurrentTopResumed = windowState.mActivityRecord;
        Task task = this.mCurrentTopResumed.getTask();
        if (task != null && task.getTaskDescription() != null) {
            this.mCurrentTaskDescription.copyFrom(task.getTaskDescription());
        }
        if (!supportsAnimationBoost(windowState.mActivityRecord) || windowState.mWinAnimator.mDrawState != 3) {
            return;
        }
        try {
            ActivityRecord r = windowState.mActivityRecord;
            if (WindowAnimBoostManager.isOpenTransition(windowState.mTransitionController.getCollectingTransitionType()) && windowState.mTransitionController.inCollectingTransition(windowState.mActivityRecord) && removeWindowDrawnTimeoutCallbacks(r.token)) {
                VSlog.d(TAG, "ShellStartingSurface: boosting open transition is no longer needed.");
                return;
            }
            ActivityRecord activityRecord = windowState.mActivityRecord;
            TaskFragment taskFragment = activityRecord.getTaskFragment();
            Runnable rnb = this.mWindowDrawnTimeoutRunnables.remove(activityRecord.token);
            if (rnb != null) {
                this.mCaptureHandler.removeCallbacks(rnb);
            }
            activityRecord.mWindowAnimBoostInfo.timeOut = false;
            String taskLeash = null;
            String activityRecordLeash = activityRecord.mSurfaceControl != null ? activityRecord.mSurfaceControl.getName() : null;
            String taskFragmentLeash = (taskFragment == null || taskFragment.mSurfaceControl == null) ? null : taskFragment.mSurfaceControl.getName();
            if (task != null && task.mSurfaceControl != null) {
                taskLeash = task.mSurfaceControl.getName();
            }
            VSlog.d(TAG, "ShellStartingSurface: notifyStartingSurfaceDrawn, windowState:" + windowState + ", activityRecordLeash:" + activityRecordLeash + ", taskFragmentLeash:" + taskFragmentLeash + ", taskLeash:" + taskLeash);
            windowState.mTransitionController.getTransitionPlayer().notifySurfaceDrawn(taskLeash, taskFragmentLeash, activityRecordLeash);
        } catch (Exception e) {
            VSlog.e(TAG, "ShellStartingSurface: notify surface drawn: " + e);
        }
    }

    public void informNightModeChangedByUserSwitch() {
        refreshNightMode();
    }

    public void informActivityAnimationResult(String activityName, boolean hasAnimation) {
        Boolean supported = this.mSupportedActivityCache.get(activityName);
        if (supported == null || !supported.booleanValue()) {
            return;
        }
        if (!hasAnimation) {
            this.NoAnimationActivity.add(activityName);
        } else {
            this.NoAnimationActivity.remove(activityName);
        }
        VSlog.w(TAG, "ShellStartingSurface:NoAnimationActivity update,\t" + activityName + "\thasAnimation=" + hasAnimation);
    }

    public boolean removeWindowDrawnTimeoutCallbacks(IBinder token) {
        ActivityRecord r = ActivityRecord.forTokenLocked(token);
        if (r == null || !this.mWindowDrawnTimeoutRunnables.containsKey(token)) {
            return false;
        }
        WindowDrawnTimeoutRunnable runnable = this.mWindowDrawnTimeoutRunnables.remove(token);
        if (!this.mCaptureHandler.hasCallbacks(runnable)) {
            return false;
        }
        this.mCaptureHandler.removeCallbacks(runnable);
        return true;
    }

    private AnimBoostChangingInfo getChangingActivities(Transition t, ArrayList<Transition.ChangeInfo> changeInfos) {
        AnimBoostChangingInfo animBoostChangingInfo = new AnimBoostChangingInfo();
        Transition.ChangeInfo showInfo = null;
        Transition.ChangeInfo hideInfo = null;
        ActivityRecord showActivity = null;
        ActivityRecord hideActivity = null;
        List<Task> changingTasks = new ArrayList<>();
        List<TaskFragment> changingFragments = new ArrayList<>();
        Iterator<Transition.ChangeInfo> it = changeInfos.iterator();
        while (it.hasNext()) {
            Transition.ChangeInfo changeInfo = it.next();
            if (changeInfo != null && changeInfo.mContainer != null) {
                ActivityRecord changingActivity = changeInfo.mContainer.asActivityRecord();
                if (changingActivity != null && t.mParticipants.contains(changingActivity)) {
                    int mode = changeInfo.getTransitMode(changeInfo.mContainer);
                    if (WindowAnimBoostManager.isOpenTransition(mode)) {
                        showInfo = changeInfo;
                        showActivity = changingActivity;
                    }
                    if (WindowAnimBoostManager.isCloseTransition(mode)) {
                        hideInfo = changeInfo;
                        hideActivity = changingActivity;
                    }
                }
                if (changeInfo.mContainer instanceof TaskFragment) {
                    changingFragments.add(changeInfo.mContainer);
                }
                if (changeInfo.mContainer instanceof Task) {
                    changingTasks.add(changeInfo.mContainer);
                }
            }
        }
        Task showTask = showActivity != null ? showActivity.getTask() : null;
        if (!changingTasks.contains(showTask)) {
            showTask = null;
        }
        Task hideTask = hideActivity != null ? hideActivity.getTask() : null;
        if (!changingTasks.contains(hideTask)) {
            hideTask = null;
        }
        TaskFragment showTaskFragment = showActivity != null ? showActivity.getTaskFragment() : null;
        if (!changingFragments.contains(showTaskFragment)) {
            showTaskFragment = null;
        }
        TaskFragment hideTaskFragment = hideActivity != null ? hideActivity.getTaskFragment() : null;
        if (!changingFragments.contains(hideTaskFragment)) {
            hideTaskFragment = null;
        }
        if (showActivity != null && hideActivity != null) {
            if (showTaskFragment != null && showTaskFragment == hideTaskFragment) {
                animBoostChangingInfo.mChangingType = WindowAnimBoostManager.ChangingType.CHANGING_ACTIVITY;
            } else if (showTask != null && showTask == hideTask) {
                animBoostChangingInfo.mChangingType = WindowAnimBoostManager.ChangingType.CHANGING_ACTIVITY;
            } else if (showTask != null && hideTask != null && showTask != hideTask) {
                animBoostChangingInfo.mChangingType = WindowAnimBoostManager.ChangingType.CHANGING_TASK;
            } else if (showTaskFragment != null && hideTaskFragment != null && showTaskFragment != hideTaskFragment) {
                animBoostChangingInfo.mChangingType = WindowAnimBoostManager.ChangingType.CHANGING_TASKFRAGMENT;
            } else if (showTaskFragment != null && hideTaskFragment == null && hideTask != null) {
                animBoostChangingInfo.mChangingType = WindowAnimBoostManager.ChangingType.CHANGING_TASKFRAGMENT;
            } else if (hideTaskFragment != null && showTaskFragment == null && showTask != null) {
                animBoostChangingInfo.mChangingType = WindowAnimBoostManager.ChangingType.CHANGING_TASK;
            }
        }
        animBoostChangingInfo.mShowActivity = showActivity;
        animBoostChangingInfo.mHideActivity = hideActivity;
        animBoostChangingInfo.mShowInfo = showInfo;
        animBoostChangingInfo.mHideInfo = hideInfo;
        return animBoostChangingInfo;
    }

    final class WindowDrawnTimeoutRunnable implements Runnable {
        WindowAnimBoostManager.ChangingType mChangingType;
        WindowAnimBoostManager.StartingSurfaceInfo mHideSurfaceInfo;
        final IBinder mToken;

        WindowDrawnTimeoutRunnable(IBinder token, WindowAnimBoostManager.ChangingType changingType, WindowAnimBoostManager.StartingSurfaceInfo hideSurfaceInfo) {
            this.mToken = token;
            this.mChangingType = changingType;
            this.mHideSurfaceInfo = hideSurfaceInfo;
        }

        @Override // java.lang.Runnable
        public void run() {
            WindowManagerGlobalLock windowManagerGlobalLock = VivoStartingSurfaceController.this.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (VivoStartingSurfaceController.this.mWmService.hasRecentAnimation()) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                    ActivityRecord r = ActivityRecord.forTokenLocked(this.mToken);
                    if (r != null && WindowAnimBoostManager.isOpenTransition(r.mTransitionController.getCollectingTransitionType()) && r.mTransitionController.inCollectingTransition(r)) {
                        WindowAnimBoostManager.StartingSurfaceInfo info = VivoStartingSurfaceController.this.getStartingSurfaceInfo(r);
                        WindowAnimBoostManager.AnimBoostStrategy strategy = VivoStartingSurfaceController.this.getAnimBoostStrategy(r, WindowAnimBoostManager.AnimBoostStrategy.ADAPTIVE);
                        boolean validStartingSurfaceInfo = false;
                        if (strategy == WindowAnimBoostManager.AnimBoostStrategy.ADAPTIVE) {
                            validStartingSurfaceInfo = (info == null || (info.animation == 0 && this.mChangingType == WindowAnimBoostManager.ChangingType.CHANGING_ACTIVITY)) ? false : true;
                        } else if (strategy == WindowAnimBoostManager.AnimBoostStrategy.IMMEDIATELY) {
                            validStartingSurfaceInfo = true;
                        } else if (strategy == WindowAnimBoostManager.AnimBoostStrategy.WAIT_CREATED) {
                            r.mWindowAnimBoostInfo.timeOut = true;
                        }
                        VSlog.d(VivoStartingSurfaceController.TAG, "ShellStartingSurface: WindowDrawnTimeoutRunnable timeout, Activity:" + r + ", strategy:" + strategy + ", validStartingSurfaceInfo:" + validStartingSurfaceInfo + ", info:" + info);
                        if (validStartingSurfaceInfo) {
                            r.mWindowAnimBoostInfo.timeOut = true;
                            r.mWindowAnimBoostInfo.activityCreated = true;
                            if (r.mWindowAnimBoostInfo.activityCreatedAttr == null) {
                                r.mWindowAnimBoostInfo.activityCreatedAttr = new WindowManager.LayoutParams();
                            }
                            if (r.mWindowAnimBoostInfo.activityCreatedAttr.windowAnimations == 0) {
                                r.mWindowAnimBoostInfo.activityCreatedAttr.windowAnimations = info.animation;
                            }
                            VivoStartingSurfaceController.this.mWmService.mWindowPlacerLocked.performSurfacePlacement(false);
                            if (VivoStartingSurfaceController.this.mQosInjector != null) {
                                VivoStartingSurfaceController.this.mQosInjector.notifyAppStartParameter(r.packageName, "is_exception", 1, (Bundle) null);
                            }
                        } else if (VivoStartingSurfaceController.this.mQosInjector != null) {
                            VivoStartingSurfaceController.this.mQosInjector.notifyAppStartParameter(r.packageName, "is_exception", 0, (Bundle) null);
                        }
                        VivoStartingSurfaceController.this.mWindowDrawnTimeoutRunnables.remove(this.mToken);
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
    }

    public WindowAnimBoostManager.StartingSurfaceMode getStartingSurfaceMode(ActivityRecord activityRecord, WindowAnimBoostManager.StartingSurfaceMode defaultSurfaceMode) {
        WindowAnimBoostManager.AnimBoostConfig config;
        if (activityRecord != null && activityRecord.mActivityComponent != null && (config = this.mAnimBoostConfigSet.get(activityRecord.mActivityComponent.getPackageName())) != null) {
            return (WindowAnimBoostManager.StartingSurfaceMode) config.activityStartingSurfaceMode.getOrDefault(activityRecord.mActivityComponent.getShortClassName(), defaultSurfaceMode);
        }
        return defaultSurfaceMode;
    }

    public WindowAnimBoostManager.AnimBoostStrategy getAnimBoostStrategy(ActivityRecord activityRecord, WindowAnimBoostManager.AnimBoostStrategy defaultStrategy) {
        WindowAnimBoostManager.AnimBoostConfig config;
        if (activityRecord != null && activityRecord.mActivityComponent != null && (config = this.mAnimBoostConfigSet.get(activityRecord.mActivityComponent.getPackageName())) != null) {
            return (WindowAnimBoostManager.AnimBoostStrategy) config.activityStartingStrategy.getOrDefault(activityRecord.mActivityComponent.getShortClassName(), defaultStrategy);
        }
        return defaultStrategy;
    }

    public boolean supportsAnimationBoost(ActivityRecord activityRecord) {
        if (activityRecord == null || activityRecord.mActivityComponent == null) {
            return false;
        }
        String packageName = activityRecord.mActivityComponent.getPackageName();
        String className = activityRecord.mActivityComponent.getShortClassName();
        Boolean supported = this.mSupportedActivityCache.get(className);
        if (supported != null) {
            return supported.booleanValue();
        }
        boolean windowTranslucent = !activityRecord.occludesParent() || activityRecord.mIsWinTranslucent;
        activityRecord.mWindowAnimBoostInfo.translucent = windowTranslucent;
        boolean notSupportedActivityType = windowTranslucent;
        WindowAnimBoostManager.AnimBoostConfig config = this.mAnimBoostConfigSet.get(packageName);
        this.mSupportedActivityCache.put(className, false);
        if (config == null || config.forbiddenActivities.contains(className)) {
            return false;
        }
        boolean hasSpecificConfig = config.activityStartingStrategy.containsKey(className) || config.activityStartingSurfaceMode.containsKey(className);
        if (!hasSpecificConfig) {
            if (WindowAnimBoostManager.TRANSITION_STARTING_SURFACE_STRICT_POLICY || notSupportedActivityType || WindowAnimBoostManager.ROUTER_ACTIVITY_COMPONENT.contains(className)) {
                return false;
            }
            for (String pattern : WindowAnimBoostManager.ROUTER_ACTIVITY_PATTERN) {
                if (Pattern.compile(pattern.toLowerCase()).matcher(className.toLowerCase()).find()) {
                    return false;
                }
            }
        }
        this.mSupportedActivityCache.put(className, true);
        return true;
    }

    public WindowAnimBoostManager.StartingSurfaceInfo createStartingSurfaceInfo(ActivityRecord activityRecord) {
        WindowAnimBoostManager.StartingSurfaceInfo info = new WindowAnimBoostManager.StartingSurfaceInfo();
        info.captureTime = SystemClock.elapsedRealtime() / 1000;
        putStartingSurfaceInfo(activityRecord, info);
        return info;
    }

    public WindowAnimBoostManager.StartingSurfaceInfo getStartingSurfaceInfo(ActivityRecord activityRecord) {
        if (activityRecord == null || activityRecord.mActivityComponent == null) {
            return null;
        }
        return this.mStartingSurfaceInfoSet.get(activityRecord.mActivityComponent.flattenToShortString());
    }

    public void putStartingSurfaceInfo(ActivityRecord activityRecord, WindowAnimBoostManager.StartingSurfaceInfo info) {
        if (activityRecord == null || info == null || activityRecord.mActivityComponent == null) {
            return;
        }
        this.mStartingSurfaceInfoSet.put(activityRecord.mActivityComponent.flattenToShortString(), info);
    }

    public void clearStartingSurfaceInfo() {
        this.mStartingSurfaceInfoSet.clear();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void tryLoadAnimationBoostConfig() {
        this.mCaptureHandler.removeCallbacks(this.mLoadConfigsRunnable);
        if (!loadAnimationBoostConfig()) {
            retryLoadConfigsWithBackoff();
        }
        SystemProperties.set("debug.animboost.shellstartingsurface", "true");
    }

    private void retryLoadConfigsWithBackoff() {
        if (this.mLoadConfigBackoffAttempts >= 10 || this.mCaptureHandler.hasCallbacks(this.mLoadConfigsRunnable)) {
            return;
        }
        long timeoutMs = (long) Math.min(Math.scalb(1000.0f, this.mLoadConfigBackoffAttempts), 300000.0f);
        this.mCaptureHandler.postDelayed(this.mLoadConfigsRunnable, timeoutMs);
        this.mLoadConfigBackoffAttempts++;
        VSlog.w(TAG, "ShellStartingSurface: Failed to load on attempt " + this.mLoadConfigBackoffAttempts + " will try again in " + timeoutMs + "ms");
    }

    private boolean loadAnimationBoostConfig() {
        long start = System.currentTimeMillis();
        XmlResourceParser parser = null;
        try {
            try {
                parser = this.mWmService.mContext.getResources().getXml(51576849);
                XmlUtils.beginDocument(parser, TAG_ITEMS);
                while (true) {
                    XmlUtils.nextElement(parser);
                    if (parser.getEventType() == 1 || !TAG_ITEM.equals(parser.getName())) {
                        break;
                    }
                    if (XmlUtils.readIntAttribute(parser, "enable", 0) == 1) {
                        String packageName = parser.getAttributeValue(null, "package");
                        if (!TextUtils.isEmpty(packageName)) {
                            String configs = parser.getAttributeValue(null, "config");
                            if (!TextUtils.isEmpty(configs)) {
                                configs = configs.replace('*', '\"');
                            }
                            WindowAnimBoostManager.AnimBoostConfig animBoostConfig = buildAnimBoostConfig(packageName, configs);
                            if (animBoostConfig != null) {
                                this.mAnimBoostConfigSet.put(packageName, animBoostConfig);
                            }
                        }
                    }
                }
                if (parser != null) {
                    parser.close();
                }
                VSlog.d(TAG, "ShellStartingSurface: loading boost animation config cost " + (System.currentTimeMillis() - start) + " ms.");
                return !this.mAnimBoostConfigSet.isEmpty();
            } catch (IOException | XmlPullParserException e) {
                VSlog.e(TAG, "ShellStartingSurface: Error when parsing anim boost config " + e);
                if (parser != null) {
                    parser.close();
                }
                return false;
            }
        } catch (Throwable th) {
            if (parser != null) {
                parser.close();
            }
            throw th;
        }
    }

    WindowAnimBoostManager.AnimBoostConfig buildAnimBoostConfig(String packageName, String config) {
        try {
            List<String> forbiddenActivities = new ArrayList<>();
            Map<String, WindowAnimBoostManager.StartingSurfaceMode> activityStartingSurfaceMode = new LinkedHashMap<>();
            Map<String, WindowAnimBoostManager.AnimBoostStrategy> activityStartingStrategy = new LinkedHashMap<>();
            if (TextUtils.isEmpty(config)) {
                return new WindowAnimBoostManager.AnimBoostConfig(packageName, forbiddenActivities, activityStartingSurfaceMode, activityStartingStrategy);
            }
            try {
                JSONObject obj = new JSONObject(config);
                JSONArray forbiddenActivitiesArray = obj.optJSONArray(KEY_FORBIDDEN_ACTIVITY);
                if (forbiddenActivitiesArray != null) {
                    for (int i = 0; i < forbiddenActivitiesArray.length(); i++) {
                        String activity = forbiddenActivitiesArray.optString(i);
                        if (!TextUtils.isEmpty(activity)) {
                            forbiddenActivities.add(activity);
                        }
                    }
                }
                JSONArray activityStartingSurfaceModeArray = obj.optJSONArray(KEY_ACTIVITY_CONFIGS);
                if (activityStartingSurfaceModeArray != null) {
                    for (int i2 = 0; i2 < activityStartingSurfaceModeArray.length(); i2++) {
                        JSONObject item = activityStartingSurfaceModeArray.optJSONObject(i2);
                        if (item != null) {
                            Iterator<String> it = item.keys();
                            while (it.hasNext()) {
                                String activity2 = it.next();
                                if (!TextUtils.isEmpty(activity2)) {
                                    int val = item.optInt(activity2);
                                    int colorMode = val / 10;
                                    int strategy = val % 10;
                                    activityStartingSurfaceMode.put(activity2, WindowAnimBoostManager.StartingSurfaceMode.values()[colorMode]);
                                    activityStartingStrategy.put(activity2, WindowAnimBoostManager.AnimBoostStrategy.values()[strategy]);
                                }
                            }
                        }
                    }
                }
                return new WindowAnimBoostManager.AnimBoostConfig(packageName, forbiddenActivities, activityStartingSurfaceMode, activityStartingStrategy);
            } catch (NullPointerException | JSONException e) {
                e = e;
                VSlog.e(TAG, "ShellStartingSurface: parse config failed " + e);
                return null;
            }
        } catch (NullPointerException | JSONException e2) {
            e = e2;
        }
    }

    private static final class FixedLengthLinkedHashMap<K, V> extends LinkedHashMap<K, V> {
        private long mSize;

        public FixedLengthLinkedHashMap(long mSize) {
            this.mSize = 100L;
            this.mSize = mSize;
        }

        @Override // java.util.LinkedHashMap
        protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
            return ((long) size()) > this.mSize;
        }
    }

    public static class AnimBoostChangingInfo {
        public WindowAnimBoostManager.ChangingType mChangingType = WindowAnimBoostManager.ChangingType.CHANGING_ACTIVITY;
        public ActivityRecord mHideActivity;
        public Transition.ChangeInfo mHideInfo;
        public ActivityRecord mShowActivity;
        public Transition.ChangeInfo mShowInfo;

        public boolean equals(AnimBoostChangingInfo o) {
            if (this == o) {
                return true;
            }
            if (o == null) {
                return false;
            }
            if (this.mChangingType == o.mChangingType && this.mShowActivity == o.mShowActivity && this.mHideActivity == o.mHideActivity) {
                return true;
            }
            return false;
        }
    }

    private class NightModeContentObserver extends ContentObserver {
        NightModeContentObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (uri == null) {
                return;
            }
            if (uri.equals(VivoStartingSurfaceController.this.settingsGetUriFor("vivo_nightmode_used", 0)) || uri.equals(VivoStartingSurfaceController.this.settingsGetUriFor("vos_nightmode_state", 0))) {
                VSlog.w(VivoStartingSurfaceController.TAG, "ShellStartingSurface: NightMode has changed,need clear startingSurfaceInfo");
                WindowManagerGlobalLock windowManagerGlobalLock = VivoStartingSurfaceController.this.mWmService.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        VivoStartingSurfaceController.this.refreshNightMode();
                        VivoStartingSurfaceController.this.clearStartingSurfaceInfo();
                    } catch (Throwable th) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        throw th;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshNightMode() {
        Runnable nightModeRunnable = new Runnable() { // from class: com.android.server.wm.VivoStartingSurfaceController$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$refreshNightMode$1();
            }
        };
        this.mCaptureHandler.post(nightModeRunnable);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshNightMode$1() {
        this.mNightMode = this.mUiModeMgr.isNightMode();
        VSlog.w(TAG, "ShellStartingSurface: NightMode has changed,need clear startingSurfaceInfo\t" + this.mNightMode);
    }

    private void registerGlobalThemeChanged() {
        String themeStyle = Settings.System.getString(this.mWmService.mContext.getContentResolver(), "theme_style");
        this.isUseGlobalTheme = TAG_GLOBAL_THEME.equals(themeStyle);
        this.mGlobalThemeChangedReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoStartingSurfaceController.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                if ("intent.action.theme.changed".equals(intent.getAction())) {
                    String themeType = intent.getStringExtra("style");
                    VivoStartingSurfaceController.this.isUseGlobalTheme = VivoStartingSurfaceController.TAG_GLOBAL_THEME.equals(themeType);
                    VSlog.w(VivoStartingSurfaceController.TAG, "ShellStartingSurface:Global Theme has changed,\t" + themeType);
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("intent.action.theme.changed");
        this.mWmService.mContext.registerReceiver(this.mGlobalThemeChangedReceiver, intentFilter, 2);
    }
}
