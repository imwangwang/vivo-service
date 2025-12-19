package com.android.server.wm;

import android.app.ActivityManager;
import android.app.ActivityTaskManager;
import android.app.UserSwitchObserver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.input.InputManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.VivoFreeformUtil;
import android.view.Display;
import android.view.KeyEvent;
import android.widget.Toast;
import android.window.ScreenCapture;
import android.window.TaskSnapshot;
import com.android.server.LocalServices;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.inputmethod.InputMethodManagerInternal;
import com.android.server.wm.LaunchParamsController;
import com.android.server.wm.VivoFreeformTask;
import com.vivo.services.aod.Constants;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.proxcali.GameSdkInfoListener;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.smartmultiwindow.IVivoSmartMultiWindowHelper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import vivo.app.vivofreeform.VivoFreeformDebugConfig;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFreeformActivityManager {
    static final String FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED = "freeform_drag_resize_guide_is_disabled";
    static final String FREEFORM_RESIZE = "freeform_resize";
    private static final String TAG = "VivoFreeformActivityManager";
    private boolean isFreeformMin;
    private boolean isVivoFreeformListValid;
    private ActivityTaskManagerService mActivityTaskManagerService;
    private boolean mAuthorizedLoginFreeFormEnable;
    private boolean mCurrentRotationHasResized;
    private boolean mDisableFreeformForPayJoy;
    private boolean mDragDeleteUpSlide;
    private ArrayList<String> mForceFullscreenActivity;
    private ArrayList<String> mFreeFormGameCubeData;
    private ArrayList<String> mFreeFormHighLoadGameApp;
    private ArrayList<String> mFreeformAlwaysDarkActivity;
    private ArrayList<String> mFreeformAlwaysLightActivity;
    private ArrayList<String> mFreeformAlwaysNeedApplyInsetsActivity;
    private ArrayList<String> mFreeformCompatibilityToastApp;
    private ArrayList<String> mFreeformCompatibilityToastGame;
    private ArrayList<String> mFreeformDarkShadeActivity;
    private ArrayList<String> mFreeformEmergentActivity;
    private ArrayList<String> mFreeformEnabledApp;
    private ArrayList<String> mFreeformForceRelaunchApp;
    private ArrayList<String> mFreeformFullScreenApp;
    private int mFreeformFullScreenAppSize;
    private ArrayList<String> mFreeformGameApp;
    private ArrayList<String> mFreeformGameChanel;
    private ArrayList<String> mFreeformIgnoreRelaunchActivity;
    private int mFreeformMiniWindowGuideLimitedTimes;
    private ArrayList<String> mFreeformNeedRelaunchApp;
    private ArrayList<String> mFreeformNotApplyCaptionInsetsActivities;
    private ArrayList<String> mFreeformNotApplyCaptionInsetsApp;
    private ArrayList<String> mFreeformNotOverlayAppContentActivity;
    private ArrayList<String> mFreeformNotSupportVideoLandscapeModeApp;
    private String mFreeformPkg;
    private VivoFreeformMultiWindowConfig mFreeformSmartMultiWindowConfig;
    private ActivityTaskManager.RootTaskInfo mFreeformTaskInfo;
    private ArrayList<String> mFreeformUnEnabledApp;
    UserSwitchObserver mFreeformUserSwitchObserver;
    private boolean mIgnoreResetState;
    private boolean mIsFirstTimeUnlock;
    private boolean mIsStartingEmergent;
    private boolean mIsStartingPassword;
    private boolean mIsStartingPasswordOnHome;
    private boolean mIsStartingRecentOnHome;
    private boolean mIsSupportBlackList;
    private boolean mIsSupportBlackListInited;
    private boolean mIsUnlockingToFreeform;
    private boolean mLastExitFromDirectFreeform;
    private ArrayList<String> mOverlayLandscapeAppPackage;
    private Task mPrevVivoFreeformTask;
    private boolean mSendBroNotifyMultiWindowWhenConfigEmpty;
    private boolean mSystemShareFreeFormEnable;
    private VivoFreeformMultiWindowObserver mVivoFreeformMultiWindowObserver;
    private VivoFreeformWindowManager mVivoFreeformWindowManager;
    private boolean resizeTaskFreeform;
    static final String FREEFORM_MINIMIZE = "freeform_minimize";
    private static final Uri FREEFORM_MINIMIZE_URI = Uri.parse(Settings.System.CONTENT_URI + "/" + FREEFORM_MINIMIZE);
    private static final Uri FREEFORM_RESIZE_URI = Uri.parse(Settings.System.CONTENT_URI + "/freeform_resize");
    private static final Uri FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED_URI = Uri.parse(Settings.System.CONTENT_URI + "/freeform_drag_resize_guide_is_disabled");
    private static final Uri AUTHORIZED_LOGIN_FREEFORM_URI = Settings.System.getUriFor(VivoFreeformUtils.AUTHORIZED_LOGIN_FREEFORM);
    private static final Uri SYSTEM_SHARE_FREEFORM_URI = Settings.System.getUriFor(VivoFreeformUtils.SYSTEM_SHARE_FREEFORM);
    private static final Uri DISABLE_FREEFORM_FOR_PAYJOY_URI = Settings.Global.getUriFor(VivoFreeformUtils.DISABLE_SMALL_WINDOW);
    private static final Uri FREEFORM_DRAG_DELETE_UP_SLIDE_URI = Settings.System.getUriFor("freeform_gesture_mode");
    private static final String MULTI_WINDOW_WHITELIST_SWITCH_FREEFORM = "com.vivo.smartmultiwindow.whitelist.switch.freeform";
    private static final Uri MULTI_WINDOW_WHITELIST_URI_FREEFORM = Uri.parse(Settings.System.CONTENT_URI + "/" + MULTI_WINDOW_WHITELIST_SWITCH_FREEFORM);
    public static final boolean mIsExport = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));

    public boolean isCurrentRotationHasResized() {
        return this.mCurrentRotationHasResized;
    }

    public void setCurrentRotationHasResized(boolean currentRotationHasResized) {
        this.mCurrentRotationHasResized = currentRotationHasResized;
    }

    private VivoFreeformActivityManager() {
        this.mFreeformTaskInfo = new ActivityTaskManager.RootTaskInfo();
        this.resizeTaskFreeform = false;
        this.isFreeformMin = false;
        this.mAuthorizedLoginFreeFormEnable = false;
        this.mSystemShareFreeFormEnable = false;
        this.mDisableFreeformForPayJoy = false;
        this.mDragDeleteUpSlide = false;
        this.mFreeformEnabledApp = new ArrayList<>();
        this.mFreeformCompatibilityToastApp = new ArrayList<>();
        this.mFreeformCompatibilityToastGame = new ArrayList<>();
        this.mFreeformGameChanel = new ArrayList<>();
        this.mOverlayLandscapeAppPackage = new ArrayList<>();
        this.mFreeformUnEnabledApp = new ArrayList<>();
        this.mFreeformEmergentActivity = new ArrayList<>();
        this.mFreeformNeedRelaunchApp = new ArrayList<>();
        this.mFreeformForceRelaunchApp = new ArrayList<>();
        this.mFreeformIgnoreRelaunchActivity = new ArrayList<>();
        this.mFreeformNotSupportVideoLandscapeModeApp = new ArrayList<>();
        this.mFreeformGameApp = new ArrayList<>();
        this.mFreeformFullScreenApp = new ArrayList<>();
        this.mForceFullscreenActivity = new ArrayList<>();
        this.mFreeformNotApplyCaptionInsetsApp = new ArrayList<>();
        this.mFreeformNotApplyCaptionInsetsActivities = new ArrayList<>();
        this.mFreeformNotOverlayAppContentActivity = new ArrayList<>();
        this.mFreeformDarkShadeActivity = new ArrayList<>();
        this.mFreeformAlwaysLightActivity = new ArrayList<>();
        this.mFreeformAlwaysDarkActivity = new ArrayList<>();
        this.mFreeformAlwaysNeedApplyInsetsActivity = new ArrayList<>();
        this.mFreeFormHighLoadGameApp = new ArrayList<>();
        this.mFreeFormGameCubeData = new ArrayList<>();
        this.mFreeformSmartMultiWindowConfig = VivoFreeformMultiWindowConfig.getInstance();
        this.isVivoFreeformListValid = true;
        this.mFreeformFullScreenAppSize = 0;
        this.mIsStartingPassword = false;
        this.mIsStartingPasswordOnHome = false;
        this.mIsStartingRecentOnHome = false;
        this.mLastExitFromDirectFreeform = false;
        this.mIsStartingEmergent = false;
        this.mIsFirstTimeUnlock = false;
        this.mFreeformPkg = null;
        this.mIsUnlockingToFreeform = false;
        this.mPrevVivoFreeformTask = null;
        this.mIsSupportBlackList = false;
        this.mIsSupportBlackListInited = false;
        this.mIgnoreResetState = false;
        this.mSendBroNotifyMultiWindowWhenConfigEmpty = false;
        this.mCurrentRotationHasResized = false;
        this.mFreeformUserSwitchObserver = new UserSwitchObserver() { // from class: com.android.server.wm.VivoFreeformActivityManager.1
            public void onUserSwitchComplete(int newUserId) {
                VSlog.d(VivoFreeformActivityManager.TAG, "switch Complete " + newUserId);
                try {
                    boolean z = true;
                    Settings.System.putIntForUser(VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_drag_resize_guide_is_disabled", 1, newUserId);
                    VivoFreeformActivityManager.this.mSystemShareFreeFormEnable = Settings.System.getIntForUser(VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver(), VivoFreeformUtils.SYSTEM_SHARE_FREEFORM, 0, -2) == 1;
                    VivoFreeformActivityManager vivoFreeformActivityManager = VivoFreeformActivityManager.this;
                    if (Settings.System.getIntForUser(VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_gesture_mode", 0, newUserId) != 1) {
                        z = false;
                    }
                    vivoFreeformActivityManager.mDragDeleteUpSlide = z;
                } catch (Exception e) {
                    VSlog.e(VivoFreeformActivityManager.TAG, "[onUserSwitchComplete] putIntForUser FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED_URI Exception");
                }
                VivoFreeformActivityManager.this.getMultiWindowConnection();
                VivoFreeformWindowManager.getInstance().notifyUserSwitchComplete();
            }
        };
        this.mFreeformMiniWindowGuideLimitedTimes = 3;
    }

    private static class VivoFreeformActivityManagerHolder {
        private static final VivoFreeformActivityManager sVivoFreeformActivityManager = new VivoFreeformActivityManager();

        private VivoFreeformActivityManagerHolder() {
        }
    }

    public static VivoFreeformActivityManager getInstance() {
        return VivoFreeformActivityManagerHolder.sVivoFreeformActivityManager;
    }

    void init(ActivityTaskManagerService atm) {
        this.mActivityTaskManagerService = atm;
    }

    void onSystemReady() {
        this.mAuthorizedLoginFreeFormEnable = Settings.System.getInt(this.mActivityTaskManagerService.mContext.getContentResolver(), VivoFreeformUtils.AUTHORIZED_LOGIN_FREEFORM, 0) == 1;
        this.mSystemShareFreeFormEnable = Settings.System.getInt(this.mActivityTaskManagerService.mContext.getContentResolver(), VivoFreeformUtils.SYSTEM_SHARE_FREEFORM, 0) == 1;
        this.mDisableFreeformForPayJoy = Settings.Global.getInt(this.mActivityTaskManagerService.mContext.getContentResolver(), VivoFreeformUtils.DISABLE_SMALL_WINDOW, 0) == 1;
        try {
            int currentUserId = this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
            Settings.System.putIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_drag_resize_guide_is_disabled", 1, currentUserId);
            this.mDragDeleteUpSlide = Settings.System.getIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_gesture_mode", 0, currentUserId) == 1;
        } catch (Exception e) {
            VSlog.e(TAG, "[onSystemReady] putIntForUser FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED_URI Exception");
        }
    }

    boolean isResizeTaskFreeform() {
        return this.resizeTaskFreeform;
    }

    void setResizeTaskFreeform(boolean resizeTaskFreeform) {
        this.resizeTaskFreeform = resizeTaskFreeform;
    }

    ArrayList<String> getFreeformEnabledApp() {
        return this.mFreeformEnabledApp;
    }

    ArrayList<String> getFreeformCompatibilityToastApp() {
        return this.mFreeformCompatibilityToastApp;
    }

    ArrayList<String> getFreeformUnEnabledApp() {
        return this.mFreeformUnEnabledApp;
    }

    ArrayList<String> getFreeformEmergentActivity() {
        return this.mFreeformEmergentActivity;
    }

    ArrayList<String> getFreeformNeedRelaunchApp() {
        return this.mFreeformNeedRelaunchApp;
    }

    ArrayList<String> getFreeformForceRelaunchApp() {
        return this.mFreeformForceRelaunchApp;
    }

    ArrayList<String> getFreeformIgnoreRelaunchActivity() {
        return this.mFreeformIgnoreRelaunchActivity;
    }

    ArrayList<String> getFreeFormHighLoadGameApp() {
        return this.mFreeFormHighLoadGameApp;
    }

    boolean isHighLoadGameApp(String pkg) {
        return pkg != null && this.mFreeFormHighLoadGameApp.contains(pkg);
    }

    ArrayList<String> getFreeformNotSupportVideoLandscapeModeApp() {
        return this.mFreeformNotSupportVideoLandscapeModeApp;
    }

    public boolean inForcedOrientationFreeFormMode(String packageName, String componentName, boolean portrait) {
        if (TextUtils.isEmpty(packageName) || TextUtils.isEmpty(componentName)) {
            return false;
        }
        ArrayList<String> set = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(portrait ? 36 : 37);
        return set.contains(packageName) || set.contains(componentName);
    }

    boolean isInLandscapeWhiteListFreeform(List<String> packageNames) {
        if (packageNames != null) {
            return this.mFreeformGameApp.containsAll(packageNames);
        }
        return false;
    }

    ArrayList<String> getFreeformGameApp() {
        return this.mFreeformGameApp;
    }

    ArrayList<String> getFreeformFullScreenApp() {
        return this.mFreeformFullScreenApp;
    }

    ArrayList<String> getForceFullScreenActivityListFreeform() {
        return this.mForceFullscreenActivity;
    }

    ArrayList<String> getFreeformNotApplyCaptionInsetsApp() {
        return this.mFreeformNotApplyCaptionInsetsApp;
    }

    ArrayList<String> getFreeformNotApplyCaptionInsetsActivities() {
        return this.mFreeformNotApplyCaptionInsetsActivities;
    }

    ArrayList<String> getFreeformNotOverlayAppContentActivity() {
        return this.mFreeformNotOverlayAppContentActivity;
    }

    ArrayList<String> getFreeformDarkShadeActivity() {
        return this.mFreeformDarkShadeActivity;
    }

    ArrayList<String> getFreeformAlwaysDarkActivity() {
        return this.mFreeformAlwaysDarkActivity;
    }

    ArrayList<String> getFreeformAlwaysLightActivity() {
        return this.mFreeformAlwaysLightActivity;
    }

    ArrayList<String> getFreeformAlwaysNeedApplyInsetsActivity() {
        return this.mFreeformAlwaysNeedApplyInsetsActivity;
    }

    boolean isStartingPassword() {
        return this.mIsStartingPassword;
    }

    void setIsStartingPassword(boolean isStartingPassword) {
        this.mIsStartingPassword = isStartingPassword;
    }

    boolean isStartingPasswordOnHome() {
        return this.mIsStartingPasswordOnHome;
    }

    void setIsStartingPasswordOnHome(boolean isStartingPasswordOnHome) {
        this.mIsStartingPasswordOnHome = isStartingPasswordOnHome;
    }

    boolean isStartingRecentOnHome() {
        return this.mIsStartingRecentOnHome;
    }

    void setIsStartingRecentOnHome(boolean isStartingRecentOnHome) {
        this.mIsStartingRecentOnHome = isStartingRecentOnHome;
    }

    boolean isLastExitFromDirectFreeform() {
        return this.mLastExitFromDirectFreeform;
    }

    void setLastExitFromDirectFreeform(boolean lastExitFromDirectFreeform) {
        this.mLastExitFromDirectFreeform = lastExitFromDirectFreeform;
    }

    boolean isStartingEmergent() {
        return this.mIsStartingEmergent;
    }

    void setIsStartingEmergent(boolean isStartingEmergent) {
        this.mIsStartingEmergent = isStartingEmergent;
    }

    boolean isFirstTimeUnlock() {
        return this.mIsFirstTimeUnlock;
    }

    void setIsFirstTimeUnlock(boolean isFirstTimeUnlock) {
        this.mIsFirstTimeUnlock = isFirstTimeUnlock;
    }

    boolean isUnlockingToFreeform() {
        return this.mIsUnlockingToFreeform;
    }

    void setIsUnlockingToFreeform(boolean isUnlockingToFreeform) {
        this.mIsUnlockingToFreeform = isUnlockingToFreeform;
    }

    void miniMizeWindowVivoFreeformMode(IBinder token, boolean mini) {
        miniMizeWindowVivoFreeformMode(token, mini, false);
    }

    void miniMizeWindowVivoFreeformMode(IBinder token, boolean mini, boolean upSlideDelete) {
        IBinder token2;
        int i;
        int i2;
        Task topTask;
        ActivityRecord freeformTaskTopActivity;
        IBinder token3;
        if (token != null) {
            token2 = token;
        } else {
            Task freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.getTopVivoFreeformTask();
            if (freeformTask != null && freeformTask.isVisible() && (freeformTaskTopActivity = freeformTask.getTopMostActivity()) != null && (token3 = freeformTaskTopActivity.appToken) != null) {
                token2 = token3;
            } else {
                return;
            }
        }
        ActivityRecord r = ActivityRecord.forTokenLocked(token2);
        if (r == null) {
            VSlog.e(TAG, "miniMizeWindowVivoFreeformMode: No activity record matching token = " + token2 + ", caller = " + Debug.getCallers(10));
            return;
        }
        Task rootTask = ActivityRecord.getRootTask(token2);
        if (rootTask == null || !rootTask.inVivoFreeformWindowingMode() || rootTask.getDisplayContent() == null) {
            VSlog.e(TAG, "miniMizeWindowVivoFreeformMode: You can only go fullscreen from freeform., caller = " + Debug.getCallers(10));
            return;
        }
        DisplayContent freeformDisplay = rootTask.getDisplayContent();
        this.mActivityTaskManagerService.mWindowManager.removeShowingFreeformResizeGuide(rootTask);
        rootTask.setClosingFreeform(!mini);
        VivoFreeformDebugConfig.LogVivoFreeform.d("VivoFreeform_Minimize_Key", "miniMizeWindowVivoFreeformMode r:" + r + " rootTask:" + rootTask + " mini:" + mini);
        if (!mini) {
            boolean miniwindow = this.mActivityTaskManagerService.mWindowManager.isVivoFreeformMiniWindowMode(token2);
            i = 1;
            minOrCloseOrMaxVcode(mini, r.packageName, freeformDisplay.getRotation(), miniwindow, false, "-1", upSlideDelete);
            if ((rootTask.getVivoFreeFormTaskStartMode() == 1 || (rootTask.getVivoFreeFormTaskStartMode() == 2 && "com.eg.android.AlipayGphone".endsWith(r.packageName))) && !upSlideDelete) {
                if (!VivoFreeformUtils.AUTHORIZED_LOGIN_SDK_UI.contains(r.mActivityComponent.flattenToShortString()) || miniwindow) {
                    rootTask.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoFreeformActivityManager$$ExternalSyntheticLambda2
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            this.f$0.lambda$miniMizeWindowVivoFreeformMode$0((ActivityRecord) obj);
                        }
                    });
                    return;
                }
                if (GameSdkInfoListener.GAME_PUBG_PKG.endsWith(rootTask.mCallingPackage)) {
                    VSlog.d(TAG, "reset closingFreeform flag for pubg temporarily.");
                    rootTask.setClosingFreeform(false);
                }
                sendDownUpEvents(4, freeformDisplay.getDisplay().getDisplayId());
                return;
            }
            if (rootTask.getDisplayArea() == null) {
                i2 = 0;
            } else {
                hideImeForVivoFreeformIfNeed(rootTask);
                VSlog.d(TAG, "exit freeform");
                rootTask.mNeedsZBoost = true;
                rootTask.setAlwaysOnTop(false);
                rootTask.setIsFreeformAndMinimized(false);
                if (rootTask.mTransitionController.isShellTransitionsEnabled()) {
                    if (!upSlideDelete) {
                        this.mActivityTaskManagerService.mActivityClientController.moveActivityTaskToBack(token2, true);
                        i2 = 0;
                    } else {
                        this.mActivityTaskManagerService.mWindowManager.mTaskSnapshotController.recordSnapshot(rootTask);
                        rootTask.setBounds((Rect) null);
                        i2 = 0;
                        rootTask.setIsFreeformAndMinimized(false);
                        rootTask.moveToBack("exitFreeformToBack", (Task) null);
                        rootTask.startPausing(false, false, (ActivityRecord) null, "exitFreeformToBack");
                        rootTask.setWindowingMode(1);
                        rootTask.setClosingFreeform(false);
                    }
                } else {
                    i2 = 0;
                    rootTask.moveToBack("exitFreeformToBack", (Task) null);
                    freeformDisplay.prepareAppTransition(4, 0);
                    this.mActivityTaskManagerService.mRootWindowContainer.ensureActivitiesVisible();
                    this.mActivityTaskManagerService.mRootWindowContainer.resumeFocusedTasksTopActivities();
                    rootTask.startPausing(false, false, (ActivityRecord) null, "exitFreeformToBack");
                }
            }
        } else {
            minOrCloseOrMaxVcode(mini, r.packageName, freeformDisplay.getRotation(), false, false, "-1", false);
            rootTask.mNeedsZBoost = true;
            rootTask.setAlwaysOnTop(false);
            if (freeformDisplay.getFocusedRootTask() != rootTask && (topTask = rootTask.getTopMostTask()) != null) {
                this.mActivityTaskManagerService.setFocusedTask(topTask.mTaskId);
            }
            minimizeVivoFreeForm(token2, (rootTask.getBaseIntent() == null || rootTask.getBaseIntent().getComponent() == null) ? null : rootTask.getBaseIntent().getComponent().getPackageName(), null, true);
            i2 = 0;
            i = 1;
        }
        try {
            int currentUserId = this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
            Settings.System.putIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), FREEFORM_MINIMIZE, mini ? i : i2, currentUserId);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$miniMizeWindowVivoFreeformMode$0(ActivityRecord activityRecord) {
        this.mActivityTaskManagerService.mActivityClientController.finishActivity(activityRecord.appToken, 0, (Intent) null, 0);
    }

    public boolean minimizeVivoFreeForm(IBinder token, String packageName, Bundle bundle, boolean nonRoot) {
        ActivityRecord record = null;
        if (token != null) {
            record = ActivityRecord.forTokenLocked(token);
        } else {
            if (TextUtils.isEmpty(packageName)) {
                return false;
            }
            ActivityRecord lastResumed = this.mActivityTaskManagerService.mLastResumedActivity;
            if (lastResumed != null && packageName.equals(lastResumed.packageName) && lastResumed.appToken != null) {
                record = lastResumed;
            }
        }
        if (record == null || !record.inVivoFreeformWindowingMode()) {
            return false;
        }
        Task task = record.getRootTask();
        if (task != null) {
            Rect bounds = task.getDisplayArea().getVivoFreeformTaskDisplayBounds(task);
            if (task.isVivoFreeformMiniWindowMode()) {
                VivoFreeformTaskBoundsUtils.updateMiniFreeformTaskBounds(task, bounds, true);
            } else {
                VivoFreeformTaskBoundsUtils.updateRegularFreeformTaskBounds(task, bounds, true);
            }
        }
        this.mActivityTaskManagerService.mWindowManager.setMinimizeFreeFormAnimInfo(record.appToken, bundle);
        return this.mActivityTaskManagerService.mActivityClientController.moveActivityTaskToBack(record.appToken, nonRoot);
    }

    private void sendDownUpEvents(int keyCode, int displayId) {
        long downTime = SystemClock.uptimeMillis();
        sendKeyEvent(keyCode, 0, downTime, downTime, displayId);
        sendKeyEvent(keyCode, 1, downTime, SystemClock.uptimeMillis(), displayId);
    }

    private void sendKeyEvent(int keyCode, int action, long downTime, long time, int displayId) {
        KeyEvent event = KeyEvent.obtain(downTime, time, action, keyCode, 0, 0, -1, 0, 8, 257, null);
        if (displayId != -1) {
            event.setDisplayId(displayId);
        }
        InputManager.getInstance().injectInputEvent(event, 0);
        event.recycle();
    }

    void updateGameCubeDataFreeform(List<String> gameCubeList) {
        if (gameCubeList == null || gameCubeList.isEmpty()) {
            VSlog.d(TAG, "[updateGameCubeDataFreeform] gameCubeList is null!");
        } else {
            VSlog.d(TAG, "[updateGameCubeDataFreeform] gameCubeList.size() = " + gameCubeList.size());
            this.mFreeFormGameCubeData = (ArrayList) gameCubeList;
        }
    }

    public Bitmap loadFreeformTaskThumbnail(int taskId, float scale) {
        TaskSnapshot taskSnapshot = this.mActivityTaskManagerService.getTaskSnapshot(taskId, true);
        if (taskSnapshot == null) {
            VSlog.e(TAG, "loadFreeformTaskThumbnail taskSnapshot == null");
            return null;
        }
        Bitmap bitmap = null;
        try {
            bitmap = Bitmap.wrapHardwareBuffer(taskSnapshot.getHardwareBuffer(), taskSnapshot.getColorSpace());
        } catch (IllegalArgumentException e) {
            VSlog.e(TAG, "loadFreeformTaskThumbnail usage flags must contain USAGE_GPU_SAMPLED_IMAGE.");
        }
        if (bitmap != null) {
            return Bitmap.createScaledBitmap(bitmap, (int) (bitmap.getWidth() * scale), (int) (bitmap.getHeight() * scale), true);
        }
        return bitmap;
    }

    public Bitmap takeSnapShotForThumbnailBlur(int displayId, Rect rect, float scale) {
        Bitmap outBitmap = null;
        try {
            ScreenCapture.CaptureArgs captureArgs = new ScreenCapture.CaptureArgs.Builder().setSourceCrop(rect).setFrameScale(scale).build();
            ScreenCapture.SynchronousScreenCaptureListener captureListener = ScreenCapture.createSyncCaptureListener();
            this.mActivityTaskManagerService.mWindowManager.captureDisplayExcludeLayers(displayId, captureArgs, captureListener, new String[]{"FreeFormMinimizeView"});
            ScreenCapture.ScreenshotHardwareBuffer screenshotBuffer = captureListener.getBuffer();
            Bitmap srcBitmap = screenshotBuffer.asBitmap();
            if (srcBitmap.getConfig() == Bitmap.Config.HARDWARE) {
                outBitmap = srcBitmap.copy(Bitmap.Config.ARGB_8888, true);
                srcBitmap.recycle();
                return outBitmap;
            }
            return srcBitmap;
        } catch (Exception e) {
            VSlog.e(TAG, "takeSnapShotForThumbnailBlur fail! " + e);
            return outBitmap;
        }
    }

    void updateVivoFreeformConfig(Map configsMap) {
        if (configsMap == null) {
            VSlog.d(TAG, "updateVivoFreeformConfig config is null!");
            return;
        }
        this.mFreeformSmartMultiWindowConfig.setMultiWindowConfig(configsMap);
        this.mFreeformEnabledApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(11);
        this.mFreeformCompatibilityToastApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(31);
        this.mFreeformCompatibilityToastGame = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(33);
        this.mFreeformGameChanel = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(34);
        this.mOverlayLandscapeAppPackage = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(35);
        this.mFreeFormHighLoadGameApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(32);
        this.mFreeformUnEnabledApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(16);
        this.mFreeformFullScreenApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(10);
        this.mFreeformEmergentActivity = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(12);
        this.mFreeformNeedRelaunchApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(17);
        this.mFreeformForceRelaunchApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(18);
        this.mFreeformIgnoreRelaunchActivity = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(19);
        this.mForceFullscreenActivity = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(21);
        this.mFreeformNotSupportVideoLandscapeModeApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(26);
        this.mFreeformGameApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(27);
        this.mFreeformNotApplyCaptionInsetsApp = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(22);
        this.mFreeformNotApplyCaptionInsetsActivities = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(23);
        this.mFreeformNotOverlayAppContentActivity = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(24);
        this.mFreeformDarkShadeActivity = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(25);
        this.mFreeformAlwaysDarkActivity = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(29);
        this.mFreeformAlwaysLightActivity = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(28);
        this.mFreeformAlwaysNeedApplyInsetsActivity = this.mFreeformSmartMultiWindowConfig.getMultiWindowConfig(30);
        this.mFreeformFullScreenAppSize = this.mFreeformFullScreenApp.size();
        this.mActivityTaskManagerService.mWindowManager.updateFreeformForceList(this.mForceFullscreenActivity);
        this.mVivoFreeformMultiWindowObserver.VivoFreeformListChanged(this.mActivityTaskManagerService.mContext);
        VSlog.d(TAG, "[updateVivoFreeformConfig] mFreeFormHighLoadGameApp :" + this.mFreeFormHighLoadGameApp);
    }

    boolean isInVivoFreeformMode(IBinder token) {
        ActivityRecord r = ActivityRecord.isInRootTaskLocked(token);
        return r != null && r.getTask() != null && r.getDisplayArea() != null && isVivoFreeformValid() && r.inVivoFreeformWindowingMode() && r.getDisplayArea().isVivoFreeformRootTask(r.getTask());
    }

    boolean isMultiDisplayPhone() {
        Display display = this.mActivityTaskManagerService.mRootWindowContainer.mDisplayManager.getDisplay(4096);
        return display != null;
    }

    void moveFreeformTaskToSecondDisplay(IBinder token) {
        ActivityRecord r = ActivityRecord.forTokenLocked(token);
        if (r == null) {
            throw new IllegalArgumentException("moveFreeformTaskToSecondDisplay: No activity record matching token=" + token);
        }
        Task rootTask = r.getRootTask();
        if (rootTask == null || !rootTask.inVivoFreeformWindowingMode() || rootTask.getDisplayContent() == null) {
            throw new IllegalStateException("moveFreeformTaskToSecondDisplay: You can only go fullscreen from freeform.");
        }
        if (ActivityTaskManagerDebugConfig.DEBUG_ROOT_TASK) {
            VSlog.d(TAG, "moveFreeformTaskToSecondDisplay: " + r);
        }
        if (!isMultiDisplayPhone() || !isVivoFreeformValid() || !isInVivoFreeform()) {
            return;
        }
        Task task = r.getTask();
        boolean isInDirectFreeform = this.mActivityTaskManagerService.isVivoFreeformTypeNormal(rootTask);
        DisplayContent targetDisplay = this.mActivityTaskManagerService.mRootWindowContainer.getDisplayContent(4096);
        Task targetRootTask = targetDisplay != null ? targetDisplay.getDefaultTaskDisplayArea().getOrCreateRootTask(1, 1, true) : null;
        if (rootTask == null || targetRootTask == null) {
            return;
        }
        if (targetRootTask.getWindowingMode() == 106) {
            targetRootTask.setWindowingMode(1);
        }
        task.reparent(targetRootTask, true, 1, true, false, "moveFreeformTaskToSecondDisplay");
        VCD_FF_1.VCD_FF_6(this.mActivityTaskManagerService.mContext, isInDirectFreeform);
    }

    public boolean isVivoFreeformValid() {
        return VivoFreeformMultiWindowConfig.IS_VIVO_FREEFORM_SUPPORT;
    }

    public boolean isVivoFreeformTypeNormal(Task task) {
        return (task == null || task.getDisplayArea() == null || VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskType(task) != VivoFreeformTask.Type.NORMAL.ordinal()) ? false : true;
    }

    public boolean isVivoFreeformTypeGamePIP(Task task) {
        return (task == null || task.getDisplayArea() == null || VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskType(task) != VivoFreeformTask.Type.GAMEPIP.ordinal()) ? false : true;
    }

    public boolean isInVivoFreeform() {
        return this.mActivityTaskManagerService.mWindowManager.isInVivoFreeform();
    }

    public boolean isVivoFreeformListValid() {
        return this.isVivoFreeformListValid;
    }

    public int getDisplayRotation(DisplayContent display) {
        synchronized (this) {
            long ident = Binder.clearCallingIdentity();
            if (display == null) {
                return 0;
            }
            try {
                return display.getRotation();
            } finally {
                Binder.restoreCallingIdentity(ident);
            }
        }
    }

    public boolean isAuthorizedLoginFreeFormEnable() {
        return this.mAuthorizedLoginFreeFormEnable;
    }

    public boolean isSystemShareFreeFormEnable() {
        return this.mSystemShareFreeFormEnable;
    }

    public boolean isDisableFreeformForPayJoy() {
        return this.mDisableFreeformForPayJoy;
    }

    public boolean isDragDeleteUpSlide() {
        return this.mDragDeleteUpSlide;
    }

    class VivoFreeformMultiWindowObserver extends ContentObserver {
        VivoFreeformMultiWindowObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (uri == null) {
                return;
            }
            if (VivoFreeformActivityManager.MULTI_WINDOW_WHITELIST_URI_FREEFORM.equals(uri)) {
                VivoFreeformListChanged(VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext);
            }
            if (VivoFreeformActivityManager.FREEFORM_MINIMIZE_URI.equals(uri)) {
                if (VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver() == null) {
                    return;
                }
                try {
                    VivoFreeformActivityManager.this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
                } catch (Exception e) {
                    VSlog.e(VivoFreeformActivityManager.TAG, "VivoFreeformMultiWindowObserver FREEFORM_MINIMIZE_URI Exception in AMS");
                    return;
                }
            }
            boolean z = true;
            if (VivoFreeformActivityManager.FREEFORM_RESIZE_URI.equals(uri)) {
                ContentResolver cr = VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver();
                if (cr == null) {
                    return;
                }
                try {
                    int currentUserId = VivoFreeformActivityManager.this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
                    VivoFreeformActivityManager.this.mActivityTaskManagerService.mWindowManager.setFreeformResizing(Settings.System.getIntForUser(cr, "freeform_resize", 0, currentUserId) == 1);
                } catch (Exception e2) {
                    VSlog.e(VivoFreeformActivityManager.TAG, "VivoFreeformMultiWindowObserver FREEFORM_RESIZE_URI Exception in AMS");
                    return;
                }
            }
            if (VivoFreeformActivityManager.FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED_URI.equals(uri)) {
                ContentResolver cr2 = VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver();
                if (cr2 == null) {
                    return;
                }
                try {
                    int currentUserId2 = VivoFreeformActivityManager.this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
                    VivoFreeformUtils.isFreeformDragResizeGuideDisabled = Settings.System.getIntForUser(cr2, "freeform_drag_resize_guide_is_disabled", 0, currentUserId2) == 1;
                    VSlog.d(VivoFreeformActivityManager.TAG, "get isFreeformDragResizeGuideDisabled:" + VivoFreeformUtils.isFreeformDragResizeGuideDisabled);
                } catch (Exception e3) {
                    VSlog.e(VivoFreeformActivityManager.TAG, "VivoFreeformMultiWindowObserver FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED_URI Exception in AMS");
                    return;
                }
            }
            boolean zEquals = VivoFreeformActivityManager.AUTHORIZED_LOGIN_FREEFORM_URI.equals(uri);
            String str = Constants.Metadata.ENABLED;
            if (zEquals) {
                try {
                    VivoFreeformActivityManager.this.mAuthorizedLoginFreeFormEnable = Settings.System.getIntForUser(VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver(), VivoFreeformUtils.AUTHORIZED_LOGIN_FREEFORM, 0, -2) == 1;
                    VSlog.d(VivoFreeformActivityManager.TAG, "authorized login freeform is " + (VivoFreeformActivityManager.this.mAuthorizedLoginFreeFormEnable ? Constants.Metadata.ENABLED : "disabled"));
                } catch (Exception e4) {
                    VSlog.e(VivoFreeformActivityManager.TAG, "settings is not found for: freeform_jump_enable");
                    return;
                }
            }
            if (VivoFreeformActivityManager.SYSTEM_SHARE_FREEFORM_URI.equals(uri)) {
                try {
                    VivoFreeformActivityManager.this.mSystemShareFreeFormEnable = Settings.System.getIntForUser(VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver(), VivoFreeformUtils.SYSTEM_SHARE_FREEFORM, 0, -2) == 1;
                    VSlog.d(VivoFreeformActivityManager.TAG, "system share in freeform is " + (VivoFreeformActivityManager.this.mSystemShareFreeFormEnable ? Constants.Metadata.ENABLED : "disabled"));
                } catch (Exception e5) {
                    VSlog.e(VivoFreeformActivityManager.TAG, "getIntForUser SYSTEM_SHARE_FREEFORM Exception");
                    return;
                }
            }
            if (VivoFreeformActivityManager.DISABLE_FREEFORM_FOR_PAYJOY_URI.equals(uri)) {
                try {
                    VivoFreeformActivityManager.this.mDisableFreeformForPayJoy = Settings.Global.getInt(VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver(), VivoFreeformUtils.DISABLE_SMALL_WINDOW, 0) == 1;
                    VSlog.d(VivoFreeformActivityManager.TAG, "disable freeform for payJoy is " + (VivoFreeformActivityManager.this.mDisableFreeformForPayJoy ? Constants.Metadata.ENABLED : "disabled"));
                } catch (Exception e6) {
                    VSlog.e(VivoFreeformActivityManager.TAG, "settings is not found for: disable_small_window");
                    return;
                }
            }
            if (VivoFreeformActivityManager.FREEFORM_DRAG_DELETE_UP_SLIDE_URI.equals(uri)) {
                try {
                    int currentUserId3 = VivoFreeformActivityManager.this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
                    VivoFreeformActivityManager vivoFreeformActivityManager = VivoFreeformActivityManager.this;
                    if (Settings.System.getIntForUser(VivoFreeformActivityManager.this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_gesture_mode", 0, currentUserId3) != 1) {
                        z = false;
                    }
                    vivoFreeformActivityManager.mDragDeleteUpSlide = z;
                    StringBuilder sbAppend = new StringBuilder().append("drag delete freeform by upSlide is ");
                    if (!VivoFreeformActivityManager.this.mDragDeleteUpSlide) {
                        str = "disabled";
                    }
                    VSlog.d(VivoFreeformActivityManager.TAG, sbAppend.append(str).toString());
                } catch (Exception e7) {
                    VSlog.e(VivoFreeformActivityManager.TAG, "settings is not found for: freeform_gesture_mode");
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void VivoFreeformListChanged(Context context) {
            ContentResolver cr;
            if (context == null || (cr = context.getContentResolver()) == null) {
                return;
            }
            try {
                int currentUserId = VivoFreeformActivityManager.this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
                String value = Settings.System.getStringForUser(cr, VivoFreeformActivityManager.MULTI_WINDOW_WHITELIST_SWITCH_FREEFORM, currentUserId);
                setVivoFreeformWhiteListSwitchValue(value);
            } catch (Exception e) {
                VSlog.e(VivoFreeformActivityManager.TAG, "VivoFreeformMultiWindowObserver VivoFreeformListChanged Exception in AMS");
                setVivoFreeformWhiteListSwitchValue("on");
                e.printStackTrace();
            }
        }

        private void setVivoFreeformWhiteListSwitchValue(String switchValue) {
            synchronized (this) {
                long ident = Binder.clearCallingIdentity();
                try {
                    if (!"on".equals(switchValue) && SystemAutoRecoverService.VALUE_SWITCH_OFF.equals(switchValue)) {
                        VivoFreeformActivityManager.this.mActivityTaskManagerService.mWindowManager.setVivoFreeformWhiteListSwitchValue(false);
                        VivoFreeformActivityManager.this.isVivoFreeformListValid = false;
                    } else {
                        VivoFreeformActivityManager.this.mActivityTaskManagerService.mWindowManager.setVivoFreeformWhiteListSwitchValue(true);
                        VivoFreeformActivityManager.this.isVivoFreeformListValid = true;
                    }
                } finally {
                    Binder.restoreCallingIdentity(ident);
                }
            }
        }
    }

    void registerFreeformMultiWindowObserver() {
        this.mVivoFreeformMultiWindowObserver = new VivoFreeformMultiWindowObserver(this.mActivityTaskManagerService.mH);
        this.mActivityTaskManagerService.mContext.getContentResolver().registerContentObserver(MULTI_WINDOW_WHITELIST_URI_FREEFORM, false, this.mVivoFreeformMultiWindowObserver, -1);
        this.mActivityTaskManagerService.mContext.getContentResolver().registerContentObserver(FREEFORM_MINIMIZE_URI, false, this.mVivoFreeformMultiWindowObserver, -1);
        this.mActivityTaskManagerService.mContext.getContentResolver().registerContentObserver(FREEFORM_RESIZE_URI, false, this.mVivoFreeformMultiWindowObserver, -1);
        this.mActivityTaskManagerService.mContext.getContentResolver().registerContentObserver(FREEFORM_DRAG_RESIZE_GUIDE_IS_DISABLED_URI, false, this.mVivoFreeformMultiWindowObserver, -1);
        this.mActivityTaskManagerService.mContext.getContentResolver().registerContentObserver(AUTHORIZED_LOGIN_FREEFORM_URI, false, this.mVivoFreeformMultiWindowObserver, -1);
        this.mActivityTaskManagerService.mContext.getContentResolver().registerContentObserver(SYSTEM_SHARE_FREEFORM_URI, false, this.mVivoFreeformMultiWindowObserver, -1);
        this.mActivityTaskManagerService.mContext.getContentResolver().registerContentObserver(DISABLE_FREEFORM_FOR_PAYJOY_URI, false, this.mVivoFreeformMultiWindowObserver, -1);
        this.mActivityTaskManagerService.mContext.getContentResolver().registerContentObserver(FREEFORM_DRAG_DELETE_UP_SLIDE_URI, false, this.mVivoFreeformMultiWindowObserver, -1);
    }

    void getMultiWindowConnection() {
        try {
            IVivoSmartMultiWindowHelper.getInstance(this.mActivityTaskManagerService.mContext).bind();
        } catch (Exception e) {
            VSlog.e(TAG, "getMultiWindowConnection Exception in AMS");
            e.printStackTrace();
        }
    }

    public void setNormalFreezingAnimation(IBinder token) {
    }

    public void setShortFreezingAnimation(IBinder token) {
    }

    public void ensureFocusForVivoFreeform(ActivityRecord r) {
        if (isVivoFreeformValid() && isInVivoFreeform() && this.mActivityTaskManagerService.mWindowManager != null && r.getRootTask().getDisplayContent() != null) {
            if (r.getRootTask().getDisplayContent().setFocusedApp(r)) {
                this.mActivityTaskManagerService.mWindowManager.updateFocusedWindowLocked(0, true);
            }
            Task freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.getTopVivoFreeformTask();
            if (freeformTask != null) {
                freeformTask.resetCheckFocusState();
            }
        }
    }

    public void moveFreeformWindowToTopWhenSetFocusTask(ActivityRecord r) {
        Task freeformTask;
        if (isVivoFreeformValid() && isInVivoFreeform() && r.getDisplayArea() != null && r.getDisplayArea().hasVisibleVivoFreeformTask() && r.getWindowingMode() == 1 && (freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.getTopVivoFreeformTask()) != null) {
            freeformTask.moveFreeformWindowStateToTop();
        }
    }

    public void getFreeformPkg() {
        ActivityTaskManager.RootTaskInfo freeformTaskInfo;
        if (isVivoFreeformValid() && isInVivoFreeform() && (freeformTaskInfo = this.mActivityTaskManagerService.getRootTaskInfo(106, 1)) != null && freeformTaskInfo.topActivity != null) {
            this.mFreeformPkg = freeformTaskInfo.topActivity.getPackageName();
        }
    }

    public boolean updateFreeformAppConfig(WindowProcessController app, Configuration tempConfig) {
        if (this.mFreeformPkg != null && this.mFreeformPkg.equals(app.mName)) {
            this.mFreeformPkg = null;
            Configuration freeFormConfig = new Configuration(tempConfig);
            freeFormConfig.windowConfiguration.setWindowingMode(106);
            app.onConfigurationChanged(freeFormConfig);
            VSlog.d(TAG, "updateGlobalConfigurationLocked change freeform mode");
            return true;
        }
        return false;
    }

    public void exitFreeformWhenLockTask() {
        if (this.mActivityTaskManagerService.isVivoFreeformValid()) {
            Task freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.getTopVivoFreeformTask();
            if (this.mActivityTaskManagerService.isInVivoFreeform() && freeformTask != null && freeformTask.getDisplayArea() != null) {
                freeformTask.getDisplayArea().exitAllVisibleVivoFreeformTasks(this.mActivityTaskManagerService.mRootWindowContainer.getTopDisplayFocusedRootTask() == freeformTask);
            }
        }
    }

    public void sendProcessChangeForGame() {
        DisplayContent topFocusDisplay = this.mActivityTaskManagerService.mRootWindowContainer.getTopFocusedDisplayContent();
        if (topFocusDisplay == null) {
            VSlog.d(TAG, "sendProcessChangeForGame focus display is null.");
            return;
        }
        Task fullscreenTask = topFocusDisplay.getRootTask(1, 1);
        ActivityRecord fullscreenTop = fullscreenTask != null ? fullscreenTask.topRunningActivityLocked() : null;
        if (fullscreenTop != null && fullscreenTop.nowVisible && fullscreenTop.app != null && fullscreenTop.getDisplayArea().hasVisibleVivoFreeformTask()) {
            this.mActivityTaskManagerService.mAmInternal.sendProcessActivityChangeMessageOnce(fullscreenTop.app.getPid(), fullscreenTop.info.applicationInfo.uid);
        }
    }

    public void checkAndExitFreeformWhenSlideToHome(int targetActivityType, ActivityRecord launchedTargetActivity, int reorderMode) {
        DisplayContent defaultDisplay;
        ActivityRecord targetActivity;
        if (!isVivoFreeformValid() || !isInVivoFreeform() || (defaultDisplay = this.mActivityTaskManagerService.mRootWindowContainer.getDefaultDisplay()) == null) {
            return;
        }
        Task targetTask = defaultDisplay.getRootTask(0, targetActivityType);
        if (targetTask != null && targetTask.getTopVisibleActivity() != null && "com.bbk.launcher2/com.android.quickstep.recents.RecentsNoDisplayActivity".equals(targetTask.getTopVisibleActivity().shortComponentName)) {
            launchedTargetActivity = targetTask.getTopVisibleActivity();
        }
        if (targetTask != null) {
            targetActivity = targetTask.isInTask(launchedTargetActivity);
        } else {
            targetActivity = null;
        }
        if (reorderMode == 1 && targetActivity != null && targetTask.isActivityTypeHome()) {
            VivoFreeformWindowManager.getInstance().setSlidingTargetActvity(targetActivity);
            this.mActivityTaskManagerService.mRootWindowContainer.getDefaultTaskDisplayArea().exitAllPipVivoFreeformTasks(false);
            ActivityRecord topResume = this.mActivityTaskManagerService.mRootWindowContainer.getTopResumedActivity();
            if (topResume != null && topResume.isPasswordActivity()) {
                this.mActivityTaskManagerService.mRootWindowContainer.getDefaultTaskDisplayArea().exitAllVisibleVivoFreeformTasks(false);
            }
        }
    }

    boolean ignoreAlwaysCreateRootTaskForVivoFreeform(int windowingMode, int activityType) {
        return activityType == 1 && windowingMode == 106 && isVivoFreeformValid() && isInVivoFreeform();
    }

    private boolean checkIfNeedToSet(Task task) {
        if (task != null && task.toString().contains("com.eg.android.AlipayGphone:lite")) {
            return false;
        }
        return true;
    }

    public Task getPrevVivoFreeformTask() {
        return this.mPrevVivoFreeformTask;
    }

    public void setPrevVivoFreeformTask(Task prevVivoFreeformTask) {
        if (!checkIfNeedToSet(prevVivoFreeformTask)) {
            return;
        }
        this.mPrevVivoFreeformTask = prevVivoFreeformTask;
    }

    public void exitCurrentFreeformTaskForTransitToNext(ActivityRecord source, Task next, LaunchParamsController.LaunchParams launchParams, Bundle bundle) {
        Task sourceTask = null;
        Task rootTask = source != null ? source.getRootTask() : null;
        if (isVivoFreeformValid() && isInVivoFreeform() && rootTask != null && rootTask.inVivoFreeformWindowingMode() && isVivoFreeformTypeNormal(rootTask) && launchParams.mWindowingMode == 106) {
            if (next.isFreeformEnabledApps()) {
                if (launchParams.mPreferredTaskDisplayArea != null && launchParams.mPreferredTaskDisplayArea == source.getDisplayArea()) {
                    TaskDisplayArea displayArea = rootTask.getDisplayArea();
                    float freeformScale = displayArea != null ? displayArea.getVivoFreeformTaskScale(rootTask) : 1.0f;
                    Rect displayBounds = displayArea != null ? displayArea.getVivoFreeformTaskDisplayBounds(rootTask) : new Rect();
                    bundle.putFloat("pending_scale", freeformScale);
                    bundle.putParcelable("vivofreeform_display_bounds", displayBounds);
                    Task preTask = getPrevVivoFreeformTask();
                    if (preTask != next) {
                        setPrevVivoFreeformTask(source.getTask());
                    }
                    Settings.System.putIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), VivoFreeformUtils.VIVO_SETTINGS_IN_FREEFORM_TRANSIT, 1, this.mActivityTaskManagerService.mAmInternal.getCurrentUserId());
                    return;
                }
                return;
            }
            launchParams.mWindowingMode = 1;
            return;
        }
        if (launchParams.mWindowingMode == 106) {
            if (source != null && source.inVivoFreeformWindowingMode()) {
                sourceTask = rootTask;
            }
            boolean isGamePIP = isVivoFreeformTypeGamePIP(next);
            if (!"com.vivo.smartmultiwindow".equals(next.mCallingPackage)) {
                if (!isVivoFreeformValid() || !next.isFreeformEnabledApps() || isGamePIP) {
                    if (!isVivoFreeformValid() || !next.isFreeformEnabledApps() || !isGamePIP || (next != sourceTask && sourceTask != null)) {
                        launchParams.mWindowingMode = 1;
                    }
                }
            }
        }
    }

    private void adjustBoundsForLaunchingFreeFormTaskIfNeeded(Rect outBounds, Task sourceTask, float freeformScale) {
        if (VivoFreeformUtils.isFoldDev() && sourceTask != null && sourceTask.getDisplayArea() != null && !VivoFreeformUtils.notSupportMultiVisibleFreeform(sourceTask.getDisplayArea()) && sourceTask.getDisplayArea().getConfiguration() != null && sourceTask.getDisplayArea().getConfiguration().windowConfiguration != null && sourceTask.getDisplayArea().getConfiguration().windowConfiguration.getBounds() != null) {
            Rect onScreenFreeFormRect = new Rect(sourceTask.getBounds());
            Point screenSize = new Point(sourceTask.getDisplayArea().getConfiguration().windowConfiguration.getBounds().width(), sourceTask.getDisplayArea().getConfiguration().windowConfiguration.getBounds().height());
            outBounds.set(onScreenFreeFormRect);
            Rect scaledLaunchingFreeFormRect = new Rect(outBounds);
            int heightScaledBack = (int) ((scaledLaunchingFreeFormRect.height() * freeformScale) + 0.5f);
            int widthScaledBack = (int) ((scaledLaunchingFreeFormRect.width() * freeformScale) + 0.5f);
            scaledLaunchingFreeFormRect.set(scaledLaunchingFreeFormRect.left, scaledLaunchingFreeFormRect.top, scaledLaunchingFreeFormRect.left + widthScaledBack, scaledLaunchingFreeFormRect.top + heightScaledBack);
            if (!outBounds.isEmpty()) {
                int middleScreenX = screenSize.x / 2;
                int middleScreenY = screenSize.y / 2;
                int middleLeftHalfScreenX = middleScreenX / 2;
                int middleRightHalfScreenX = middleScreenX + middleLeftHalfScreenX;
                int middleOnScreenFreeFormRectX = onScreenFreeFormRect.centerX();
                int middleLaunchingFreeFormRectX = scaledLaunchingFreeFormRect.centerX();
                int middleLaunchingFreeFormRectY = scaledLaunchingFreeFormRect.centerY();
                if (middleOnScreenFreeFormRectX <= middleScreenX) {
                    outBounds.offset(middleRightHalfScreenX - middleLaunchingFreeFormRectX, middleScreenY - middleLaunchingFreeFormRectY);
                } else {
                    outBounds.offset(middleLeftHalfScreenX - middleLaunchingFreeFormRectX, middleScreenY - middleLaunchingFreeFormRectY);
                }
            }
        }
    }

    public void setFreeformResizedInCurrentRotationIfNeed(Task task) {
        if (!this.mCurrentRotationHasResized && task != null && task.inVivoFreeformWindowingMode()) {
            this.mCurrentRotationHasResized = true;
            int currentUserId = this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
            Settings.System.putIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), VivoFreeformUtils.VIVO_SETTINGS_FREEFORM_RESIZED_IN_CURRENT_ROTATION, 1, currentUserId);
        }
    }

    public void registerFreeformUserSwitchObserver() {
        try {
            VSlog.d(TAG, "register Freeform User Switch Observer.");
            unregisterFreeformUserSwitchObserver();
            ActivityManager.getService().registerUserSwitchObserver(this.mFreeformUserSwitchObserver, TAG);
        } catch (Exception e) {
            VSlog.e(TAG, "register Freeform User Switch Observer failed ! e : " + e.getMessage());
        }
    }

    public void unregisterFreeformUserSwitchObserver() {
        try {
            VSlog.d(TAG, "unregister Freeform User Switch Observer.");
            ActivityManager.getService().unregisterUserSwitchObserver(this.mFreeformUserSwitchObserver);
        } catch (Exception e) {
            VSlog.e(TAG, "unregister Freeform User Switch Observer failed ! e : " + e.getMessage());
        }
    }

    public Rect getTopVisibleVivoFreeformBounds() {
        List<Task> visibleFreeformTask;
        TaskDisplayArea taskDisplayArea = this.mActivityTaskManagerService.mRootWindowContainer.getDefaultTaskDisplayArea();
        if (taskDisplayArea != null && (visibleFreeformTask = taskDisplayArea.getVisibleFreeformTasks()) != null && !visibleFreeformTask.isEmpty()) {
            int size = visibleFreeformTask.size();
            Task topVisibleTask = visibleFreeformTask.get(size - 1);
            if (topVisibleTask != null) {
                Rect bounds = new Rect(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(topVisibleTask));
                return bounds;
            }
            return null;
        }
        return null;
    }

    public List<Rect> getVisibleVivoFreeformBounds() {
        List<Task> visibleFreeformTasks;
        TaskDisplayArea taskDisplayArea = this.mActivityTaskManagerService.mRootWindowContainer.getDefaultTaskDisplayArea();
        List<Rect> freeformBoundsList = new ArrayList<>();
        if (taskDisplayArea != null && (visibleFreeformTasks = taskDisplayArea.getVisibleFreeformTasks()) != null && !visibleFreeformTasks.isEmpty()) {
            for (Task topVisibleTask : visibleFreeformTasks) {
                if (topVisibleTask != null) {
                    Rect bounds = new Rect(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getVivoFreeformTaskDisplayBounds(topVisibleTask));
                    freeformBoundsList.add(bounds);
                }
            }
            return freeformBoundsList;
        }
        return null;
    }

    boolean isVivoFreeformMiniWindowMode(IBinder token) {
        ActivityRecord activityRecord = ActivityRecord.forTokenLocked(token);
        if (activityRecord == null) {
            VSlog.d(TAG, "isVivoFreeformMiniWindowMode: No activity record matching token = " + token);
            return false;
        }
        Task rootTask = ActivityRecord.getRootTask(token);
        if (rootTask == null) {
            VSlog.d(TAG, "isVivoFreeformMiniWindowMode: No root task matching token = " + token);
            return false;
        }
        if (rootTask.getDisplayContent() == null) {
            VSlog.d(TAG, "isVivoFreeformMiniWindowMode: No task display content matching token = " + token);
            return false;
        }
        if (!rootTask.inVivoFreeformWindowingMode()) {
            VSlog.d(TAG, "isVivoFreeformMiniWindowMode: No freeform task matching token = " + token);
            return false;
        }
        if (activityRecord.appToken == null) {
            VSlog.d(TAG, "isVivoFreeformMiniWindowMode: No activity token matching");
            return false;
        }
        return this.mActivityTaskManagerService.mWindowManager.isVivoFreeformMiniWindowMode(activityRecord.appToken);
    }

    void setVivoFreeformMiniWindowMode(IBinder token, String activityName, String packageName, int taskId, boolean freeformMiniWindowMode) {
        if (token == null) {
            Task freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.anyTaskForId(taskId);
            if (freeformTask == null) {
                VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No freeform task matching");
                return;
            }
            ActivityRecord freeformTaskTopActivity = freeformTask.getTopMostActivity();
            if (freeformTaskTopActivity == null) {
                VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No freeform top activity matching");
                return;
            }
            if (freeformTaskTopActivity.mActivityComponent == null || freeformTaskTopActivity.packageName == null || !freeformTaskTopActivity.packageName.equals(packageName)) {
                VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No freeform top activity or package  matching");
                return;
            }
            token = freeformTaskTopActivity.appToken;
            if (token == null) {
                VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No freeform top activity token matching");
                return;
            }
        }
        ActivityRecord activityRecord = ActivityRecord.forTokenLocked(token);
        if (activityRecord == null) {
            VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No activity record matching token = " + token);
            return;
        }
        Task rootTask = ActivityRecord.getRootTask(token);
        if (rootTask == null) {
            VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No root task matching token = " + token);
            return;
        }
        if (rootTask.getDisplayContent() == null) {
            VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No task display content matching token = " + token);
            return;
        }
        if (!rootTask.inVivoFreeformWindowingMode()) {
            VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No freeform task matching token = " + token);
        } else if (activityRecord.appToken == null) {
            VSlog.d(TAG, "setVivoFreeformMiniWindowMode: No activity token matching");
        } else {
            this.mActivityTaskManagerService.mWindowManager.setVivoFreeformMiniWindowMode(activityRecord.appToken, activityName, packageName, freeformMiniWindowMode);
        }
    }

    private void hideImeForVivoFreeformIfNeed(Task freeformTask) {
        InputTarget imeInputTarget = this.mActivityTaskManagerService.mWindowManager.getDefaultDisplayContentLocked().getImeInputTarget();
        Task imeTarget = (imeInputTarget == null || imeInputTarget.getWindowState() == null) ? null : imeInputTarget.getWindowState().getRootTask();
        if (imeTarget != null && imeTarget == freeformTask) {
            VSlog.d(TAG, "hide ime for freeform ");
            InputMethodManagerInternal inputMethodManagerInternal = (InputMethodManagerInternal) LocalServices.getService(InputMethodManagerInternal.class);
            if (inputMethodManagerInternal != null) {
                inputMethodManagerInternal.hideAllInputMethods(4, freeformTask.getDisplayId());
            }
        }
    }

    public boolean ignoreResetForAppLock() {
        return this.mIgnoreResetState;
    }

    public void setIgnoreResetForAppLock(boolean ignore) {
        this.mIgnoreResetState = ignore;
    }

    public Bundle getVivoFreeformMiniWindowGuideInfo(IBinder token) {
        Bundle bundle = new Bundle();
        int freeformMiniWindowGuideTimes = 0;
        int freeformMiniWindowGuideDisableStatus = 0;
        int currentUserId = this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
        try {
            freeformMiniWindowGuideTimes = Settings.System.getIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_mini_window_guide_times", 0, currentUserId);
            freeformMiniWindowGuideDisableStatus = Settings.System.getIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_mini_window_guide_disable_status", 0, currentUserId);
        } catch (Exception e) {
            VSlog.e(TAG, "getVivoFreeformMiniWindowGuideInfo Exception");
        }
        bundle.putInt("freeform_mini_window_guide_times", freeformMiniWindowGuideTimes);
        bundle.putInt("freeform_mini_window_guide_disable_status", freeformMiniWindowGuideDisableStatus);
        return bundle;
    }

    public void setVivoFreeformMiniWindowGuideInfo(IBinder token, Bundle bundle) {
        int currentUserId = this.mActivityTaskManagerService.mAmInternal.getCurrentUserId();
        int freeformMiniWindowGuideTimes = bundle.getInt("freeform_mini_window_guide_times", 0);
        int freeformMiniWindowGuideDisableStatus = bundle.getInt("freeform_mini_window_guide_disable_status", 0);
        try {
            int lastFreeformMiniWindowGuideDisableStatus = Settings.System.getIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_mini_window_guide_disable_status", 0, currentUserId);
            if (lastFreeformMiniWindowGuideDisableStatus == 1) {
                return;
            }
            if (freeformMiniWindowGuideTimes > this.mFreeformMiniWindowGuideLimitedTimes) {
                VSlog.e(TAG, "mini window guide times are more than limited Exception");
                return;
            }
            if (freeformMiniWindowGuideTimes == this.mFreeformMiniWindowGuideLimitedTimes) {
                freeformMiniWindowGuideDisableStatus = 1;
            }
            Settings.System.putIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_mini_window_guide_times", freeformMiniWindowGuideTimes, currentUserId);
            Settings.System.putIntForUser(this.mActivityTaskManagerService.mContext.getContentResolver(), "freeform_mini_window_guide_disable_status", freeformMiniWindowGuideDisableStatus, currentUserId);
        } catch (Exception e) {
            VSlog.e(TAG, "setVivoFreeformMiniWindowGuideInfo Exception");
        }
    }

    public boolean isVivoFreeformSupportBlackList() throws PackageManager.NameNotFoundException {
        if (this.mIsSupportBlackListInited) {
            if (VivoFreeformUtil.DEBUG) {
                VSlog.d(TAG, "isVivoFreeformSupportBlackList inited mIsSupportBlackList:" + this.mIsSupportBlackList);
            }
            return this.mIsSupportBlackList;
        }
        try {
            PackageManager pm = this.mActivityTaskManagerService.mContext.getPackageManager();
            if (pm != null) {
                ApplicationInfo appInfo = pm.getApplicationInfo("com.vivo.smartmultiwindow", 128);
                this.mIsSupportBlackList = appInfo.metaData.getBoolean("freeform_support_blacklist", false);
                this.mIsSupportBlackListInited = true;
                VSlog.d(TAG, "isVivoFreeformSupportBlackList = " + this.mIsSupportBlackList);
            }
        } catch (Exception e) {
            this.mIsSupportBlackList = false;
            VSlog.e(TAG, "isVivoFreeformSupportBlackList error " + e.getMessage());
        }
        return this.mIsSupportBlackList;
    }

    private void minOrCloseOrMaxVcode(boolean isMin, String pkg, int rotation, boolean isMiniWindow, boolean isMax, String maxWay, boolean upSlideDelete) {
        String bgPkg;
        Rect bounds;
        String crossType;
        int screenW;
        int screenH;
        int mode;
        int x;
        int y;
        String windowType;
        String way;
        bgPkg = "";
        String windowState = "";
        if (VivoFreeformUtils.isRom13() || VivoFreeformUtils.sIsPadDevice || VivoFreeformUtils.isFos14()) {
            List<ActivityManager.RunningTaskInfo> tasks = this.mActivityTaskManagerService.getTasks(4, false, false);
            if (tasks != null) {
                for (ActivityManager.RunningTaskInfo runningTask : tasks) {
                    if (runningTask == null || runningTask.configuration.windowConfiguration.getWindowingMode() != 106) {
                        if (runningTask == null || runningTask.isVisible) {
                            int windowMode = runningTask.configuration.windowConfiguration.getWindowingMode();
                            bgPkg = runningTask.topActivity != null ? runningTask.topActivity.getPackageName() : "";
                            if (windowMode == 6) {
                                if (this.mActivityTaskManagerService.mWindowManager.isInVivoSplitHoverMode()) {
                                    windowState = "3";
                                } else {
                                    windowState = "1";
                                }
                                ActivityTaskManager.RootTaskInfo mainStageRootTaskInfo = this.mActivityTaskManagerService.getMainStageRootTaskInfo();
                                ActivityTaskManager.RootTaskInfo sideStageRootTaskInfo = this.mActivityTaskManagerService.getSideStageRootTaskInfo();
                                if (mainStageRootTaskInfo != null && sideStageRootTaskInfo != null && mainStageRootTaskInfo.topActivity != null && sideStageRootTaskInfo.topActivity != null) {
                                    bgPkg = mainStageRootTaskInfo.topActivity.getPackageName() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + sideStageRootTaskInfo.topActivity.getPackageName();
                                }
                            } else if (windowMode == 86) {
                                windowState = "2";
                            }
                        }
                    }
                }
            }
            if (isMin) {
                VCD_FF_1.VCD_FF_7(pkg, rotation, bgPkg, windowState);
                return;
            }
            Rect bounds2 = new Rect();
            Task freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.getTopVivoFreeformTask();
            if (freeformTask == null) {
                bounds = bounds2;
            } else {
                Rect bounds3 = freeformTask.getDisplayArea().getVivoFreeformTaskDisplayBounds(freeformTask);
                bounds = bounds3;
            }
            if (bounds.height() < bounds.width()) {
                crossType = "0";
            } else {
                crossType = "1";
            }
            TaskDisplayArea taskDisplayArea = this.mActivityTaskManagerService.mRootWindowContainer.getDefaultTaskDisplayArea();
            if (taskDisplayArea != null && taskDisplayArea.getBounds() != null) {
                int screenW2 = taskDisplayArea.getBounds().width();
                int screenH2 = taskDisplayArea.getBounds().height();
                int mode2 = taskDisplayArea.getSpecialVivoFreeformMode(freeformTask);
                screenW = screenW2;
                screenH = screenH2;
                mode = mode2;
            } else {
                screenW = 0;
                screenH = 0;
                mode = 0;
            }
            if (screenW != 0 && screenH != 0) {
                int x2 = (bounds.centerX() * 100) / screenW;
                int y2 = (bounds.centerY() * 100) / screenH;
                x = x2;
                y = y2;
            } else {
                x = 0;
                y = 0;
            }
            if (isMiniWindow) {
                windowType = "2";
                way = upSlideDelete ? "4" : "2";
            } else if (upSlideDelete) {
                windowType = "1";
                way = "4";
            } else if (VivoFreeformWindowManager.getInstance().isFreeFromRemoveForDraggingToDeleteArea()) {
                windowType = "1";
                way = "2";
            } else {
                windowType = "1";
                way = "1";
            }
            String centerPostion = "X:" + x + "&Y:" + y;
            VCD_FF_1.VCD_FF_4(crossType, pkg, bgPkg, windowState, rotation, windowType, centerPostion, bounds, way, this.mActivityTaskManagerService.mContext, mode);
        }
    }

    private Rect getRealFreeformBounds(Rect bounds, Task freeformTask) {
        Rect bounds2 = freeformTask.getBounds();
        float freeformScale = freeformTask.getDisplayArea() != null ? freeformTask.getDisplayArea().getVivoFreeformTaskScale(freeformTask) : 1.0f;
        int heigthScaledBack = (int) ((bounds2.height() * freeformScale) + 0.5f);
        int widthScaledBack = (int) ((bounds2.width() * freeformScale) + 0.5f);
        bounds2.set(bounds2.left, bounds2.top, bounds2.left + widthScaledBack, bounds2.top + heigthScaledBack);
        return bounds2;
    }

    IBinder maxiMizeWindowVivoFreeformMode(IBinder token, boolean maxi, String way) {
        Task rootTask;
        Task freeformTask;
        ActivityRecord freeformTaskTopActivity;
        if ((token == null && ((freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.getTopVivoFreeformTask()) == null || !freeformTask.isVisible() || (freeformTaskTopActivity = freeformTask.getTopMostActivity()) == null || (token = freeformTaskTopActivity.appToken) == null)) || (rootTask = ActivityRecord.getRootTask(token)) == null || !rootTask.inVivoFreeformWindowingMode()) {
            return null;
        }
        rootTask.setIsFreeformMaximizing(maxi);
        ActivityRecord r = ActivityRecord.forTokenLocked(token);
        if (r == null) {
            VSlog.e(TAG, "maxiMizeWindowVivoFreeformMode: No activity record matching token = " + token + ", caller = " + Debug.getCallers(10));
            return null;
        }
        DisplayContent freeformDisplay = rootTask.getDisplayContent();
        minOrCloseOrMaxVcode(false, r.packageName, freeformDisplay.getRotation(), false, true, way, false);
        return token;
    }

    public void moveFreeFormToSplitScreenMode(IBinder token, boolean primary) {
        Task rootFreeFormTask;
        ActivityRecord r = ActivityRecord.forTokenLocked(token);
        if (r == null || r.finishing || (rootFreeFormTask = ActivityRecord.getRootTask(token)) == null || !rootFreeFormTask.inVivoFreeformWindowingMode() || rootFreeFormTask.getDisplayContent() == null) {
            return;
        }
        TaskDisplayArea displayArea = rootFreeFormTask.getDisplayArea();
        if (displayArea == null) {
            return;
        }
        IVivoSplitScreenManager splitScreenManager = this.mActivityTaskManagerService.mVivoSplitScreenManager;
        int dockside = splitScreenManager.getDockSide(splitScreenManager.getMainStageTask());
        if (dockside != 1 && dockside != 2) {
            boolean z = !primary;
        }
        Task mainStageTask = splitScreenManager.getMainStageTask();
        Task sideStageTask = splitScreenManager.getSideStageTask();
        if (mainStageTask.getTopMostTask() != splitScreenManager.getMiniLauncherTask() && sideStageTask.getTopMostTask() == splitScreenManager.getMiniLauncherTask()) {
        }
    }

    public boolean isNeedCompatibilityToast(String packageName) {
        if (this.mFreeformCompatibilityToastApp == null || this.mFreeformCompatibilityToastGame == null) {
            return false;
        }
        if (this.mFreeformCompatibilityToastApp.isEmpty() && this.mFreeformCompatibilityToastGame.isEmpty()) {
            VSlog.d(TAG, "[isNeedCompatibilityToast] FreeformCompatibilityToastAppGame all isEmpty");
            return false;
        }
        if (this.mFreeformCompatibilityToastApp.contains(packageName)) {
            VSlog.d(TAG, "[isNeedCompatibilityToast] in FreeformCompatibilityToastApp packageName = " + packageName);
            return true;
        }
        String tempPkgName = getPkgNameWithoutChanel(packageName);
        Iterator<String> it = this.mFreeformCompatibilityToastGame.iterator();
        while (it.hasNext()) {
            String pkgName = it.next();
            if (pkgName.contains(tempPkgName)) {
                VSlog.d(TAG, "[isNeedCompatibilityToast] in FreeformCompatibilityToastGame packageName = " + packageName);
                return true;
            }
        }
        VSlog.d(TAG, "[isNeedCompatibilityToast] packageName = " + packageName + ", tempPkgName = " + tempPkgName);
        return false;
    }

    public String getPkgNameWithoutChanel(String pkgName) {
        if (pkgName == null) {
            return null;
        }
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "FreeformGameChanel = " + this.mFreeformGameChanel);
        }
        Iterator<String> it = this.mFreeformGameChanel.iterator();
        while (it.hasNext()) {
            String channel = it.next();
            if (channel != null && pkgName.contains(channel) && pkgName.indexOf(channel) + channel.length() == pkgName.length()) {
                String tempPkgName = pkgName.replace(LcmContext.LCM_JSON_DELIMITER_OBJ + channel, "");
                return tempPkgName;
            }
        }
        return pkgName;
    }

    public boolean isOverlayLandscapeAppWithoutChanel(String packageName) {
        if (this.mOverlayLandscapeAppPackage == null) {
            return false;
        }
        if (this.mOverlayLandscapeAppPackage.size() == 0) {
            VSlog.d(TAG, "[isOverlayLandscapeAppWithoutChanel] mOverlayLandscapeAppPackage isEmpty");
            return false;
        }
        if (this.mOverlayLandscapeAppPackage.contains(packageName)) {
            VSlog.d(TAG, "[isOverlayLandscapeAppWithoutChanel] in mOverlayLandscapeAppPackage packageName = " + packageName);
            return true;
        }
        String tempPkgName = getPkgNameWithoutChanel(packageName);
        Iterator<String> it = this.mOverlayLandscapeAppPackage.iterator();
        while (it.hasNext()) {
            String pkgName = it.next();
            if ("com".equals(tempPkgName)) {
                break;
            }
            if (pkgName.contains(tempPkgName)) {
                VSlog.d(TAG, "[isOverlayLandscapeAppWithoutChanel] in mOverlayLandscapeAppPackage packageName = " + packageName);
                return true;
            }
        }
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "[isOverlayLandscapeAppWithoutChanel] packageName = " + packageName + ", tempPkgName = " + tempPkgName);
        }
        return false;
    }

    /* JADX WARN: Removed duplicated region for block: B:77:0x025a  */
    /* JADX WARN: Removed duplicated region for block: B:80:0x0262  */
    /* JADX WARN: Removed duplicated region for block: B:81:0x0277  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void startActivityToVivoFreeformTask(java.lang.String r23, android.content.Intent r24, java.lang.String r25, int r26) throws android.content.res.Resources.NotFoundException, android.content.pm.PackageManager.NameNotFoundException {
        /*
            Method dump skipped, instructions count: 754
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFreeformActivityManager.startActivityToVivoFreeformTask(java.lang.String, android.content.Intent, java.lang.String, int):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startActivityToVivoFreeformTask$1() {
        Toast.makeText(this.mActivityTaskManagerService.mContext, 51249224, 0).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startActivityToVivoFreeformTask$2(String toastStr) {
        Toast.makeText(this.mActivityTaskManagerService.mContext, toastStr, 0).show();
    }

    private String loadAppName(String pkgName) throws PackageManager.NameNotFoundException {
        if (!TextUtils.isEmpty(pkgName)) {
            try {
                PackageManager mPackageManager = this.mActivityTaskManagerService.mContext.getPackageManager();
                PackageInfo packageInfo = mPackageManager.getPackageInfo(pkgName, 0);
                String appName = packageInfo.applicationInfo.loadLabel(mPackageManager).toString();
                return appName;
            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }
        return null;
    }

    public boolean isInWhiteListFreeForm(String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            VSlog.e(TAG, "[isInWhiteListFreeForm] context or packageName is null!");
            return false;
        }
        if (this.mFreeformEnabledApp.isEmpty()) {
            VSlog.e(TAG, "[isInWhiteListFreeForm] mFreeformEnabledApp is empty!");
            sendBroNotifyMultiWindowWhenConfigEmpty();
            return false;
        }
        if (FtBuild.isOverSeas() || !isVivoFreeformSupportBlackList()) {
            return this.mFreeformEnabledApp.contains(packageName);
        }
        String tempPkgName = getPkgNameWithoutChanel(packageName);
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "[isInWhiteListFreeForm] mFreeformEnabledApp.size = " + this.mFreeformEnabledApp.size() + ", packageName = " + packageName + ", tempPkgName = " + tempPkgName);
        }
        for (int i = 0; i < this.mFreeformEnabledApp.size(); i++) {
            String pkgName = this.mFreeformEnabledApp.get(i);
            if (pkgName != null && pkgName.contains(tempPkgName)) {
                return true;
            }
        }
        return false;
    }

    public boolean isVivoFreeFormSupportsApp(String packageName) throws PackageManager.NameNotFoundException {
        if (TextUtils.isEmpty(packageName)) {
            VSlog.e(TAG, "[isVivoFreeFormSupportsApp] context or packageName is null!");
            return false;
        }
        if (this.mFreeformEnabledApp.isEmpty()) {
            VSlog.e(TAG, "[isVivoFreeFormSupportsApp] mFreeformEnabledApp is empty!");
            sendBroNotifyMultiWindowWhenConfigEmpty();
            return false;
        }
        if (FtBuild.isOverSeas() || !isVivoFreeformSupportBlackList()) {
            return this.mFreeformEnabledApp.contains(packageName);
        }
        if (this.mFreeformUnEnabledApp.isEmpty()) {
            VSlog.e(TAG, "[isVivoFreeFormSupportsApp] mFreeformUnEnabledApp is empty!");
            sendBroNotifyMultiWindowWhenConfigEmpty();
            return false;
        }
        String tempPkgName = getPkgNameWithoutChanel(packageName);
        boolean isSystemApp = isSystemApp(packageName);
        if (VivoFreeformUtil.DEBUG) {
            VSlog.d(TAG, "[isVivoFreeFormSupportsApp] mFreeformEnabledApp.size = " + this.mFreeformEnabledApp.size() + ", mFreeformUnEnabledApp.size() = " + this.mFreeformUnEnabledApp.size() + ", mFreeFormGameCubeData.size() = " + this.mFreeFormGameCubeData.size() + ", packageName = " + packageName + ", tempPkgName = " + tempPkgName + ", isSystemApp = " + isSystemApp);
        }
        boolean isInWhiteList = false;
        for (int i = 0; i < this.mFreeformEnabledApp.size(); i++) {
            String pkgName = this.mFreeformEnabledApp.get(i);
            if (pkgName != null && pkgName.contains(tempPkgName)) {
                isInWhiteList = isSystemApp ? TextUtils.equals(packageName, pkgName) : true;
                if (isInWhiteList) {
                    break;
                }
            }
        }
        if (isInWhiteList) {
            if (VivoFreeformUtil.DEBUG) {
                VSlog.d(TAG, "[isVivoFreeFormSupportsApp] in whitelist");
            }
            if ("com.vivo.gallery".equals(packageName)) {
                return isResizeableTopResumedActivity();
            }
            return true;
        }
        boolean inInBlacklist = false;
        int i2 = 0;
        while (true) {
            if (i2 >= this.mFreeformUnEnabledApp.size()) {
                break;
            }
            String pkgName2 = this.mFreeformUnEnabledApp.get(i2);
            if (pkgName2 == null || !pkgName2.contains(tempPkgName)) {
                i2++;
            } else {
                inInBlacklist = true;
                break;
            }
        }
        if (inInBlacklist) {
            VSlog.d(TAG, "[isVivoFreeFormSupportsApp] in blacklist");
            return false;
        }
        if (this.mFreeFormGameCubeData.size() > 0 && this.mFreeFormGameCubeData.contains(tempPkgName)) {
            VSlog.d(TAG, "[isVivoFreeFormSupportsApp] in game cube");
            return false;
        }
        if (isSystemApp) {
            if (VivoFreeformUtil.DEBUG) {
                VSlog.d(TAG, "[isVivoFreeFormSupportsApp] isSystemApp");
            }
            return false;
        }
        boolean isResizeable = isResizeableApp(packageName);
        VSlog.d(TAG, "[isVivoFreeFormSupportsApp] isResizeable = " + isResizeable);
        return isResizeable;
    }

    private void sendBroNotifyMultiWindowWhenConfigEmpty() {
        if (!this.mSendBroNotifyMultiWindowWhenConfigEmpty) {
            try {
                this.mActivityTaskManagerService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoFreeformActivityManager$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$sendBroNotifyMultiWindowWhenConfigEmpty$3();
                    }
                });
                this.mSendBroNotifyMultiWindowWhenConfigEmpty = true;
                this.mActivityTaskManagerService.mH.postDelayed(new Runnable() { // from class: com.android.server.wm.VivoFreeformActivityManager$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$sendBroNotifyMultiWindowWhenConfigEmpty$4();
                    }
                }, 3000L);
            } catch (Exception e) {
                VSlog.e(TAG, "[isVivoFreeFormSupportsApp],sendBroadCast error. Exception:" + e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendBroNotifyMultiWindowWhenConfigEmpty$3() {
        Intent intent = new Intent("com.vivo.smartmultiwindow.intent.action.UPDATE_VIVO_FREEFORM_CONFIG");
        intent.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        this.mActivityTaskManagerService.mContext.sendBroadcast(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendBroNotifyMultiWindowWhenConfigEmpty$4() {
        this.mSendBroNotifyMultiWindowWhenConfigEmpty = false;
        VSlog.d(TAG, "[isVivoFreeFormSupportsApp]: set mSendBroNotifyMultiWindowWhenConfigEmpty is false delay 3000 millis");
    }

    protected boolean isSystemApp(String packageName) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = this.mActivityTaskManagerService.mContext.getPackageManager();
        try {
            ApplicationInfo info = packageManager.getApplicationInfo(packageName, 4096);
            if (info == null) {
                return false;
            }
            if ((info.flags & 1) == 0 && (info.flags & 128) == 0) {
                if (info.uid >= 10000) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            VSlog.e(TAG, "[isSystemApp] e is :" + e.getMessage());
            return false;
        }
    }

    public boolean isResizeableApp(String packageName) {
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.LAUNCHER");
        intent.setPackage(packageName);
        List<ResolveInfo> resolveInfos = this.mActivityTaskManagerService.mContext.getPackageManager().queryIntentActivities(intent, 0);
        if (resolveInfos == null || resolveInfos.isEmpty()) {
            VSlog.w(TAG, "[isResizeableApp] infos.size() == 0! ");
            return false;
        }
        Iterator<ResolveInfo> it = resolveInfos.iterator();
        if (!it.hasNext()) {
            return false;
        }
        ResolveInfo info = it.next();
        if (info == null || info.activityInfo == null || info.activityInfo.packageName == null) {
            VSlog.w(TAG, "[isResizeableApp]get one of apps info failed");
            return false;
        }
        ActivityInfo actInfo = info.activityInfo;
        ApplicationInfo appInfo = info.activityInfo.applicationInfo;
        if ((appInfo.privateFlags & 1024) == 0 && (appInfo.privateFlags & 4096) == 0) {
            return false;
        }
        return actInfo.resizeMode == 2 || actInfo.resizeMode == 1;
    }

    public boolean isResizeableTopResumedActivity() {
        ActivityRecord topResume = this.mActivityTaskManagerService.mRootWindowContainer.getTopResumedActivity();
        if (topResume == null || !topResume.nowVisible || (topResume != null && !"com.vivo.gallery".equals(topResume.packageName))) {
            VSlog.d(TAG, "isResizeableTopActivity topResumeActivity:" + topResume);
            return true;
        }
        boolean isResizeableActivity = ActivityInfo.isResizeableMode(topResume.info.resizeMode);
        VSlog.d(TAG, "isResizeableTopActivity isResizeActivity :" + isResizeableActivity + "  ,topResume = " + topResume);
        return isResizeableActivity;
    }

    void indicatorClickVcode(IBinder token) {
        Task rootTask;
        ActivityRecord r;
        String crossType;
        Task freeformTask;
        ActivityRecord freeformTaskTopActivity;
        if ((token == null && ((freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.getTopVivoFreeformTask()) == null || (freeformTaskTopActivity = freeformTask.getTopMostActivity()) == null || !freeformTaskTopActivity.nowVisible || (token = freeformTaskTopActivity.appToken) == null)) || (rootTask = ActivityRecord.getRootTask(token)) == null || !rootTask.inVivoFreeformWindowingMode() || (r = ActivityRecord.forTokenLocked(token)) == null) {
            return;
        }
        DisplayContent freeformDisplay = rootTask.getDisplayContent();
        String bgPkg = getBackgroundPackageName();
        Rect bounds = getRealFreeformBounds(new Rect(), rootTask);
        if (bounds.height() < bounds.width()) {
            crossType = "0";
        } else {
            crossType = "1";
        }
        String screenType = "0";
        if (VivoFreeformUtil.IS_FOLD_SECONDARY(freeformDisplay.mCurrentUniqueDisplayId)) {
            screenType = "1";
        }
        VCD_FF_1.VCD_FF_17(r.packageName, bgPkg, freeformDisplay.getRotation(), crossType, screenType);
    }

    public String getBackgroundPackageName() {
        String bgPkg = "";
        List<ActivityManager.RunningTaskInfo> tasks = this.mActivityTaskManagerService.getTasks(4, true, false);
        if (tasks != null && tasks.size() > 1) {
            for (ActivityManager.RunningTaskInfo backgroundTask : tasks) {
                if (backgroundTask == null || backgroundTask.configuration.windowConfiguration.getWindowingMode() != 106) {
                    if (backgroundTask == null || backgroundTask.isVisible) {
                        int windowMode = backgroundTask.configuration.windowConfiguration.getWindowingMode();
                        if (windowMode != 6) {
                            if (backgroundTask.topActivity != null) {
                                bgPkg = backgroundTask.topActivity.getPackageName();
                            }
                        } else {
                            ActivityTaskManager.RootTaskInfo mainStageRootTaskInfo = this.mActivityTaskManagerService.getMainStageRootTaskInfo();
                            ActivityTaskManager.RootTaskInfo sideStageRootTaskInfo = this.mActivityTaskManagerService.getSideStageRootTaskInfo();
                            if (mainStageRootTaskInfo != null && sideStageRootTaskInfo != null && mainStageRootTaskInfo.topActivity != null && sideStageRootTaskInfo.topActivity != null) {
                                bgPkg = mainStageRootTaskInfo.topActivity.getPackageName() + VivoWmsFoldUiUtil.COMMA_SEPARATOR + sideStageRootTaskInfo.topActivity.getPackageName();
                            }
                        }
                    }
                }
            }
        }
        return bgPkg;
    }

    public void showFreeformResizeGuideTip(IBinder token, int type) {
        Task freeformTask;
        ActivityRecord freeformTaskTopActivity;
        if (token == null && ((freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.getTopVivoFreeformTask()) == null || (freeformTaskTopActivity = freeformTask.getTopMostActivity()) == null || !freeformTaskTopActivity.nowVisible || (token = freeformTaskTopActivity.appToken) == null)) {
            return;
        }
        VSlog.d(TAG, "[showFreeformResizeGuideTip] type = " + type);
        if (type == 1 || type == 2 || type == 4) {
            this.mActivityTaskManagerService.mWindowManager.showFreeformResizeGuide(token, type);
        }
    }

    public void removeShowingFreeformGuideWhenMinimize() {
        if (FtBuild.getRomVersion() >= 14.0f || VivoFreeformUtils.isFos15()) {
            Task freeformTask = this.mActivityTaskManagerService.mRootWindowContainer.getTopVivoFreeformTask();
            VSlog.d(TAG, "[removeShowingFreeformGuideWhenMinimize] freeformTask = " + freeformTask);
            if (freeformTask != null) {
                this.mActivityTaskManagerService.mWindowManager.removeShowingFreeformResizeGuide(freeformTask);
            }
        }
    }

    public void notifyVivoMiniFreeformChangeStatus(int taskId, int operationType) {
        Task task;
        VSlog.d(TAG, "notifyVivoMiniFreeformChangeStatus:type = " + operationType);
        if (taskId != -1 && (task = this.mActivityTaskManagerService.mRootWindowContainer.anyTaskForId(taskId)) != null) {
            VivoFreeformWindowManager.getInstance().notifyVivoMiniFreeformChangeStatus(task, operationType);
        }
    }

    public boolean isVivoFreeFormSupportsTask(int taskId) throws PackageManager.NameNotFoundException {
        Task task = this.mActivityTaskManagerService.mRootWindowContainer.anyTaskForId(taskId, 0);
        if (task == null || TextUtils.isEmpty(task.getBasePackageName()) || "com.android.camera".equals(task.getBasePackageName()) || "com.vivo.vtouch".equals(task.getBasePackageName())) {
            VSlog.d(TAG, "isVivoFreeFormSupportsTask: No task matching! or getBasePackage is wrong! or in camera/vtouch scene!");
            return false;
        }
        boolean isTopPackageSupportFreeform = false;
        boolean isForceFullscreenActivity = false;
        VSlog.d(TAG, "isVivoFreeFormSupportsTask taskId = " + taskId + " ,task = " + task);
        ActivityRecord topActivity = task.getTopMostActivity();
        boolean isBasePackageSupportFreeform = isVivoFreeFormSupportsApp(task.getBasePackageName());
        if (topActivity != null) {
            isTopPackageSupportFreeform = isVivoFreeFormSupportsApp(topActivity.packageName);
            isForceFullscreenActivity = this.mForceFullscreenActivity.contains(topActivity.shortComponentName);
            VSlog.d(TAG, "isVivoFreeFormSupportsTask：topActivity is " + topActivity + " ,isTopPackageSupportFreeform" + isTopPackageSupportFreeform + " ,isForceFullscreenActivity = " + isForceFullscreenActivity);
        }
        if (FtBuild.isOverSeas() || !isVivoFreeformSupportBlackList()) {
            if (topActivity.packageName.equals(task.getBasePackageName())) {
                return this.mFreeformEnabledApp.contains(task.getBasePackageName());
            }
            return isBasePackageSupportFreeform && isTopPackageSupportFreeform;
        }
        if (!"com.android.settings".equals(task.getBasePackageName()) && !"com.vivo.gallery".equals(task.getBasePackageName())) {
            return isBasePackageSupportFreeform && isTopPackageSupportFreeform && !isForceFullscreenActivity;
        }
        if (topActivity == null) {
            return true;
        }
        boolean isResizeableActivity = ActivityInfo.isResizeableMode(topActivity.info.resizeMode);
        VSlog.d(TAG, "isVivoFreeFormSupportsTask：in settings or gallery and top is " + topActivity + " ,isResizeableActivity = " + isResizeableActivity);
        return isResizeableActivity;
    }
}
