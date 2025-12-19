package com.android.server.wm;

import android.content.Context;
import android.graphics.Rect;
import android.hardware.graphics.common.V1_0.Dataspace;
import android.os.Debug;
import android.os.IBinder;
import android.util.VivoMwUtils;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.multilandswin.config.VivoMultiLandsSpecialListManager;
import com.android.server.wm.ActivityRecord;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoMultiLandsScene {
    private static final String DEF_TAG = "VivoMultiLandsScene";
    private String TAG;
    protected Context mContext;
    protected VivoMultiLandsWindowService mService;
    protected IBinder mOrigActivityToken = null;
    private boolean isFocusSpecTransArInOpen = false;

    public VivoMultiLandsScene(VivoMultiLandsWindowService service, Context context) {
        this.TAG = DEF_TAG;
        this.mService = service;
        this.mContext = context;
        this.TAG = "VivoMultiLandsScene:" + service.mDisplayID;
    }

    public void setOrigActivityToken(ActivityRecord activityRecord) {
        if (activityRecord == null || this.mService.isSpecTransActivity(activityRecord)) {
            return;
        }
        this.mOrigActivityToken = activityRecord.appToken;
    }

    private void overrideIntentInner(ActivityRecord focus, final ActivityRecord next, boolean isNewTask, int mode) {
        int targetPosition = 3;
        boolean isSlaveToMaster = false;
        if (focus.inVivoMagicWindowingMode() && !isNewTask && (!this.mService.isVirtualDevice() || focus.getTask() == next.getTask())) {
            targetPosition = getTargetWindowPosition(focus, next, this.mService.getAppSupportMode(this.mService.getPackageName(focus)));
            boolean isFocusSpecTrans = this.mService.isSpecTransActivity(focus) && focus.mIsFinishAllRightBottom;
            boolean isLeftToRightLogin = this.mService.isLeftToRightLoginActivity(next);
            VSlog.d(this.TAG, "overrideIntentInner, targetPosition=" + targetPosition + ", isFocusSpecTrans=" + isFocusSpecTrans + ", mService.isMaster(focus)=" + this.mService.isMaster(focus) + ", targetPosition=" + targetPosition);
            if ((this.mService.isMaster(focus) || isFocusSpecTrans) && targetPosition == 2 && !isLeftToRightLogin && !this.mService.isUnAssociation(focus)) {
                next.mIsFinishAllRightBottom = true;
                if (VivoMultiLandsConstants.FINISH_EARLY_START_BY_MASTER_PKGS.contains(next.packageName) && next.occludesParent() && !next.mFinishMagicActivityWithSingleTop) {
                    this.mService.finishMagicWindow(next, false);
                }
                ActivityRecord slaveTop = this.mService.getActvityByPosition(focus, 2, 0);
                if (this.mService.isAttachedPage(slaveTop)) {
                    this.mService.setMultiLandsWindowToPause(slaveTop);
                }
            }
            this.mService.setIsMiddleOnClickBefore(this.mService.isMiddle(focus));
            boolean needMoveFocusToMaster = isMoveActivityToMaster(focus, next, targetPosition, mode);
            VSlog.d(this.TAG, "overrideIntentInner, needMoveFocusToMaster=" + needMoveFocusToMaster);
            if (needMoveFocusToMaster) {
                isSlaveToMaster = this.mService.isSlave(focus);
                next.mIsAniRunningBelow = true;
                if (this.mService.isMiddle(focus)) {
                    next.mMagicWindowPageType = 1;
                    VSlog.d(this.TAG, "Middle move to master, set first slave activity PAGE_TYPE_NORMAL");
                }
                this.mService.moveWindow(focus, 1);
                moveAllNeededActivitiesToMaster(focus);
                if (mode == 2) {
                    moveBelowActivityTogetherIfNotFull(focus, 2);
                }
            }
        }
        boolean isDialogWin = !next.occludesParent() && this.mService.isFull(focus);
        int focusPosition = this.mService.getBoundsPosition(focus, focus.getRequestedOverrideBounds());
        if (focus.inVivoMagicWindowingMode() && next.mIsFullScreenVideoInLandscape) {
            this.mService.isDelayRequestOrientaion = true;
            this.mService.mHandler.removeMessages(20);
            this.mService.mHandler.sendEmptyMessageDelayed(20, 1000L);
            targetPosition = 5;
        } else if ((focus.inVivoMagicWindowingMode() && isDialogWin) || this.mService.isPkgInLogoffStatus(this.mService.getPackageName(next), next.mUserId)) {
            targetPosition = 5;
        } else if (focus.inVivoMagicWindowingMode() && !isNewTask && this.mService.getConfig().isSupportAppTaskSplitScreen(this.mService.getPackageName(next)) && targetPosition == 3 && !this.mService.isDefaultFullscreenActivity(next) && (focusPosition == 1 || focusPosition == 2)) {
            targetPosition = focusPosition;
        } else if (!focus.inVivoMagicWindowingMode() || isNewTask || !this.mService.getConfig().isSupportAppTaskSplitScreen(this.mService.getPackageName(next)) || !this.mService.isDefaultFullscreenActivity(next)) {
            if (this.mService.getConfig().isSupportAppTaskSplitScreen(this.mService.getPackageName(next)) && targetPosition == 3 && this.mService.isPkgInLoginStatus(this.mService.getPackageName(next), next.mUserId)) {
                targetPosition = 5;
            }
        } else {
            targetPosition = 5;
        }
        if (targetPosition == 5 && this.mService.getConfig().isSupportAppTaskSplitScreen(this.mService.getPackageName(next)) && this.mService.isAttachedPage(next)) {
            targetPosition = 2;
        }
        ActivityRecord permissionPrevAr = focus.getTask() == null ? null : focus.getTask().getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsScene$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$overrideIntentInner$0(next, (ActivityRecord) obj);
            }
        }, true);
        int originAppMode = this.mService.getAppSupportMode(this.mService.getPackageName(permissionPrevAr));
        if ((targetPosition == 5 || (targetPosition == 3 && originAppMode != 0)) && focus.inVivoMagicWindowingMode() && VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(this.mService.getClassName(focus)) && permissionPrevAr != null && !this.mService.isDefaultFullscreenActivity(permissionPrevAr) && !this.mService.isDefaultFullscreenActivity(next)) {
            targetPosition = getTargetWindowPosition(permissionPrevAr, next, originAppMode);
        }
        if (this.mService.isHealthState(next)) {
            targetPosition = 5;
        }
        if (this.mService.isBallPanelState(next)) {
            targetPosition = 5;
        }
        if (!focus.inVivoMagicWindowingMode() && (next.mIsFullScreenVideoInLandscape || isDialogWin)) {
            Rect taskFull = this.mService.getBounds(next, 5);
            VSlog.d(this.TAG, "overrideIntent next:" + next + ", Bounds:" + taskFull + ", callers:" + Debug.getCallers(8));
            next.setBounds(taskFull);
        } else {
            setActivityBoundByPosition(next, targetPosition);
        }
        if (!this.isFocusSpecTransArInOpen) {
            int focusPos = this.mService.getBoundsPosition(focus, focus.getRequestedOverrideBounds());
            this.mService.setFocusBoundPos(focusPos);
        }
        if (!this.mService.getConfig().isSupportAppTaskSplitScreen(this.mService.getPackageName(focus))) {
            int boundsPosition = this.mService.getBoundsPosition(next, next.getRequestedOverrideBounds());
            this.mService.overrideStartActivityAnimation(boundsPosition, isSlaveToMaster, this.mService.isSpecTransActivity(focus), this.mService.getAllDrawnByActivity(focus.appToken), next.getTaskId());
        }
        this.isFocusSpecTransArInOpen = false;
        VSlog.d(this.TAG, "overrideIntent focus= " + focus + ", next = " + next + ", targetPosition = " + targetPosition + ", isNewTask = " + isNewTask + ", mode = " + mode);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$overrideIntentInner$0(ActivityRecord next, ActivityRecord r) {
        return (VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(this.mService.getClassName(r)) || r == next) ? false : true;
    }

    public void overrideIntent(ActivityRecord focus, ActivityRecord next, boolean isNewTask, int mode) {
        ActivityRecord origActivity = focus;
        if (mode == 3) {
            setOrigActivityToken(focus);
            if (focus.inVivoMagicWindowingMode()) {
                if (this.mService.isSpecTransActivityPreDefined(next)) {
                    Rect bounds = focus.getRequestedOverrideBounds();
                    VSlog.d(this.TAG, "overrideIntent next:" + next + " Bounds:" + bounds + " callers:" + Debug.getCallers(8));
                    next.setBounds(bounds);
                    return;
                } else if (this.mOrigActivityToken != null) {
                    origActivity = ActivityRecord.forTokenLocked(this.mOrigActivityToken);
                    if (origActivity == null) {
                        VSlog.w(this.TAG, "overrideIntent origActivity is null");
                        overrideIntentInner(focus, next, isNewTask, mode);
                        return;
                    }
                    next.setLastActivityHash(System.identityHashCode(origActivity));
                }
            }
            if (origActivity.getTaskId() != next.getTaskId()) {
                origActivity = focus;
            }
            if (origActivity != focus) {
                this.mService.setFocusBoundPos(this.mService.getBoundsPosition(focus, focus.getRequestedOverrideBounds()));
                this.isFocusSpecTransArInOpen = true;
                if (this.mService.isFullScreenBounds(focus.getTask(), focus.getRequestedOverrideBounds())) {
                    origActivity = focus;
                }
            }
        }
        overrideIntentInner(origActivity, next, isNewTask, mode);
    }

    private ActivityRecord getRightNeedFinishActivity(ActivityRecord finishActivity) {
        final int hashValue = System.identityHashCode(finishActivity);
        Task task = finishActivity.getTask();
        if (task != null) {
            return task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsScene$$ExternalSyntheticLambda1
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return this.f$0.lambda$getRightNeedFinishActivity$1(hashValue, (ActivityRecord) obj);
                }
            });
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$getRightNeedFinishActivity$1(int hashValue, ActivityRecord r) {
        return r != null && !r.finishing && this.mService.getBoundsPosition(r, r.getRequestedOverrideBounds()) == 2 && r.getLastActivityHash() == hashValue;
    }

    public void finishRightAfterFinishingLeft(ActivityRecord finishActivity, int mode) {
        ActivityRecord actvityByPosition;
        VSlog.i(this.TAG, "finishRightAfterFinishingLeft finishActivity = " + finishActivity + " mode = " + mode);
        if (mode == 2) {
            if (!isTranslucentAr(finishActivity) || this.mService.getActvityByPosition(finishActivity, 1, 1) == null) {
                this.mService.finishMagicWindow(finishActivity, true);
                return;
            }
            return;
        }
        if (mode != 3) {
            this.mService.finishMagicWindow(finishActivity, true);
            return;
        }
        if (finishActivity == null) {
            return;
        }
        ActivityRecord needFinishActivity = getRightNeedFinishActivity(finishActivity);
        VSlog.i(this.TAG, "finishRightAfterFinishingLeft needFinishActivity=" + needFinishActivity);
        if (needFinishActivity == null || 0 >= 10 || (actvityByPosition = this.mService.getActvityByPosition(finishActivity, 2, 0)) == null) {
            return;
        }
        if (needFinishActivity != actvityByPosition) {
            int i = 0 + 1;
            if (!this.mService.isRelatedInSlave(actvityByPosition)) {
                actvityByPosition.finishIfPossible(VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT, true);
            }
        }
        if (this.mService.isRelatedInSlave(needFinishActivity)) {
            return;
        }
        if (needFinishActivity.getTask() != null && needFinishActivity.isState(ActivityRecord.State.RESUMED) && needFinishActivity.getTask().getResumedActivity() != needFinishActivity) {
            needFinishActivity.setState(ActivityRecord.State.PAUSED, "activity finish for magicwindow");
        }
        needFinishActivity.finishIfPossible(VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT, true);
    }

    public boolean checkStatus(ActivityRecord focus, ActivityRecord next) {
        if (focus == null || next == null) {
            VSlog.w(this.TAG, "focus or next is a null, next = " + next);
            return false;
        }
        String pkgName = this.mService.getPackageName(next);
        if (this.mService.isFoldableDevice() && this.mService.getFoldMode() == 2) {
            VSlog.w(this.TAG, "checkStatus, device folded");
            return false;
        }
        if (this.mService.inDragFullscreenMode(next.getTask())) {
            next.mIsFullScreenVideoInLandscape = false;
            VSlog.w(this.TAG, "checkStatus, task in dragFullMode, next=" + next);
            return false;
        }
        if (!this.mService.isPackageEnableMultiLands(pkgName) || !this.mService.isPackageEnableMultiLands(this.mService.getRealPkgName(next)) || this.mService.isSkipEnterMultiLandsActivity(next)) {
            return false;
        }
        if (this.mService.isVirtualDevice() && !this.mService.isVirtualDisplaySizeReady()) {
            return false;
        }
        if (!this.mService.isFoldableDevice() || this.mService.isVirtualDevice()) {
            boolean isNextFullScreen = next.mIsFullScreenVideoInLandscape || next.info.screenOrientation == 3;
            if (this.mService.isNormalFullscreenMode(focus.getTask()) && focus.mIsFullScreenVideoInLandscape && isNextFullScreen) {
                VSlog.w(this.TAG, "do nothing when app is in fullscreen status and fullscreen mode");
                return false;
            }
            if (!this.mService.getConfig().isNeedRelaunch(pkgName) && !this.mService.isNeedRelaunchActivity(next)) {
                next.info.configChanges |= 3328;
            } else {
                next.info.configChanges &= -3330;
            }
        } else if (this.mService.getConfig().isInConfig(VivoMultiLandsSpecialListManager.NOT_RELAUNCH_ACTIVITIES_FOR_FOLD, this.mService.getClassName(next))) {
            next.info.configChanges |= 3328;
        }
        if (!VivoMwUtils.isInSuitableScene(true)) {
            VSlog.w(this.TAG, "the current status does not need to enter magic widnow");
            return false;
        }
        if (!this.mService.getModeSwitcher().getPolicy().checkWindowingModeContext(next.getTask())) {
            return false;
        }
        if (this.mService.isInMagicWinOrientation(next.getTask())) {
            return true;
        }
        VSlog.w(this.TAG, "orientation is not in magicWin orientation");
        return false;
    }

    public void addNewTaskFlag(ActivityRecord focus, ActivityRecord next) {
        boolean isNewTask = true;
        if (this.mService.isPackageEnableMultiLands(this.mService.getPackageName(next))) {
            ActivityRecord origActivity = ActivityRecord.forTokenLocked(this.mOrigActivityToken);
            boolean isStartWithTrans = this.mService.isSpecTransActivity(focus) && origActivity != null && (this.mService.isMaster(origActivity) || this.mService.isMiddle(origActivity));
            int targetPosition = getTargetWindowPosition(focus, next, this.mService.getAppSupportMode(this.mService.getPackageName(focus)));
            VSlog.v(this.TAG, " addNewTaskFlag isMiddle=" + this.mService.isMiddle(focus) + ", isMaster=" + this.mService.isMaster(focus) + ", isStartWithTrans=" + isStartWithTrans + ", targetPosition=" + targetPosition + ", isMainPage=" + this.mService.isMainPage(next));
            if (!this.mService.isMainPage(focus)) {
                boolean otherPkgMainPage = this.mService.isMainPage(next) && !this.mService.getRealPkgName(focus).equals(this.mService.getPackageName(next));
                if (!this.mService.isHomeActivity(next) && this.mService.isUnAssociation(focus) && next.launchMode != 0 && !otherPkgMainPage) {
                    VSlog.d(this.TAG, "force LAUNCH_MULTIPLE, next = " + next + ",launchMode = " + next.launchMode);
                    next.launchMode = 0;
                }
            }
            if ((this.mService.isMiddle(focus) || this.mService.isMaster(focus) || isStartWithTrans) && targetPosition == 2 && !this.mService.isMainPage(next)) {
                if ("com.sankuai.meituan".equals(this.mService.getPackageName(next)) && (next.intent.getFlags() & VivoLcmBrightnessController.SCENE_GESTURE_END) != 0) {
                    next.mFinishMagicActivityWithSingleTop = true;
                    VSlog.v(this.TAG, "we finish the activity because the intent with FLAG_ACTIVITY_SINGLE_TOP for activity: " + next);
                    this.mService.finishMagicWindow(focus, false);
                }
                next.intent.removeFlags(603979776);
                if (VivoMultiLandsConstants.SKIP_SINGLE_TOP_ACTIVITIES.contains(this.mService.getClassName(next))) {
                    return;
                }
                if (this.mService.isAttachedPage(next) && next.launchMode == 2) {
                    return;
                }
                if (next.launchMode == 1 || next.launchMode == 2) {
                    if (next.taskAffinity == null || next.taskAffinity.equals(focus.taskAffinity) || (268435456 & next.intent.getFlags()) == 0 || !this.mService.getPackageName(next).equals("com.baidu.searchbox")) {
                        isNewTask = false;
                    }
                    if (!isNewTask) {
                        if (next.launchMode == 2) {
                            next.launchMode = 1;
                            return;
                        } else {
                            next.launchMode = 0;
                            return;
                        }
                    }
                    return;
                }
                return;
            }
            return;
        }
        if (next.resultTo != null) {
            VSlog.d(this.TAG, "need to return result to another app, do not add the new task flag");
            return;
        }
        if (focus.info != null && focus.info.applicationInfo != null && next.launchedFromUid != focus.info.applicationInfo.uid) {
            VSlog.d(this.TAG, "need to return for not start from current app");
            return;
        }
        if (VivoMultiLandsConstants.SKIP_NEW_TASK_ACTIVITIES.contains(this.mService.getClassName(next))) {
            if (focus.getTask() != null && focus.getTask().getMlDivider() != null) {
                focus.getTask().getMlDivider().updateDividerVisible(false);
                return;
            }
            return;
        }
        if (this.mService.isPackageEnableMultiLands(this.mService.getClassName(next))) {
            next.intent.addFlags(Dataspace.RANGE_FULL);
        }
        next.intent.addFlags(268435456);
        next.mIsMwNewTask = true;
        VSlog.i(this.TAG, "add new task flag for next = " + next);
    }

    private int getTargetWindowPositionInner(ActivityRecord focus, ActivityRecord next) {
        String nextPkg = this.mService.getPackageName(next);
        boolean isLocalMainButNotMainAttached = this.mService.isLocalMains(nextPkg, this.mService.getClassName(next)) && !this.mService.getConfig().isSupportMainAttachedMode(this.mService.getFocusedStackPackageName());
        if (isLocalMainButNotMainAttached || this.mService.getConfig().getWindowMode(nextPkg) == 0) {
            return 3;
        }
        if (this.mService.isMainPage(next) || "com.tencent.qqmusic.activity.AppStarterActivity".equals(this.mService.getClassName(next))) {
            return 1;
        }
        int focusPosition = this.mService.getBoundsPosition(focus, focus.getRequestedOverrideBounds());
        VSlog.i(this.TAG, "getTargetWindowPositionInner focusPosition=" + focusPosition);
        if (this.mService.isSpecTransActivityPreDefined(next)) {
            return focusPosition;
        }
        if (this.mService.isAttachedPage(next)) {
            return 2;
        }
        if (this.mService.getConfig().isSupportAppTaskSplitScreen(nextPkg) && nextPkg.equals(this.mService.getPackageName(focus)) && focus.getTask() != next.getTask() && this.mService.getActvityByPosition(next, 1, 0) == null) {
            VSlog.i(this.TAG, "diff task one record return POS_FULL, next = " + next);
            return 5;
        }
        if (this.mService.isDefaultFullscreenActivity(next)) {
            return 5;
        }
        if (focusPosition != 0) {
            boolean isFull = true;
            if (focusPosition == 1 || focusPosition == 2) {
                return 2;
            }
            if (focusPosition == 5 && (!this.mService.isHomeActivity(focus) || !this.mService.isFoldableDevice())) {
                if (focus.getTask() != next.getTask() || VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(this.mService.getClassName(focus))) {
                    isFull = false;
                }
                return isFull ? 5 : 3;
            }
            if (this.mService.isVirtualDevice() && !this.mService.isSpecTransActivity(focus)) {
                this.mService.setAnalysisMainIfNeeded(focus);
            }
            if (this.mService.isSpecTransActivity(focus) || !this.mService.isLocalMains(this.mService.getPackageName(focus), this.mService.getClassName(focus))) {
                return 3;
            }
        } else if (!this.mService.isSlave(focus) || !this.mService.isFull(focus)) {
            return 3;
        }
        return 2;
    }

    public boolean isSpecPairActivities(ActivityRecord focusRecord, ActivityRecord targetRecord) {
        String focusPkg = this.mService.getPackageName(focusRecord);
        String focusCls = this.mService.getClassName(focusRecord);
        String targetName = this.mService.getClassName(targetRecord);
        if (focusPkg == null || focusPkg.equals(this.mService.getPackageName(targetRecord))) {
            return this.mService.getConfig().isActivitiesPair(focusPkg, focusCls, targetName);
        }
        return false;
    }

    private int getTargetWindowPosition(ActivityRecord focus, ActivityRecord next, int windowMode) {
        if (this.mService.isUnAssociation(next) && !this.mService.isAttachedPage(next) && !this.mService.isMainPage(next) && !this.mService.isMiddle(focus) && !this.mService.isDefaultFullscreenActivity(next)) {
            return this.mService.getBoundsPosition(focus, focus.getRequestedOverrideBounds());
        }
        if (windowMode == 2) {
            if (isTranslucentAr(next) && !VivoMultiLandsConstants.FULL_ACTIVITIES_IN_FACT.contains(this.mService.getClassName(next))) {
                int focusLastHash = focus.getLastActivityHash();
                VSlog.i(this.TAG, "getTargetWindowPosition focus " + focus + " next " + next + ", isSpecTransActivity " + this.mService.isSpecTransActivity(focus) + ", focusLastHash " + focusLastHash + ", identityHashCode " + System.identityHashCode(focus));
                if (this.mService.isSpecTransActivity(focus)) {
                    next.setLastActivityHash(focusLastHash);
                } else {
                    next.setLastActivityHash(System.identityHashCode(focus));
                }
                return this.mService.getBoundsPosition(focus, focus.getRequestedOverrideBounds());
            }
            return getTargetWindowPositionInner(focus, next);
        }
        if (windowMode == 3) {
            if (this.mService.isAttachedPage(next)) {
                return 2;
            }
            if (this.mService.isMainPage(next)) {
                return 1;
            }
            if (this.mService.isLocalMains(this.mService.getPackageName(next), this.mService.getClassName(next))) {
                return 3;
            }
            if (!this.mService.isMiddle(focus)) {
                return getTargetWindowPositionInner(focus, next);
            }
            if (this.mService.isDefaultFullscreenActivity(next)) {
                return 5;
            }
            if (isSpecPairActivities(focus, next)) {
                return 2;
            }
            return 3;
        }
        return getTargetWindowPositionInner(focus, next);
    }

    private boolean setActivityBoundAfterFinishing(ActivityRecord activity) {
        ArrayList<ActivityRecord> tempActivityList = this.mService.getAllActivities(activity.getTask());
        tempActivityList.remove(activity);
        return setActivityBoundForOpenEx(tempActivityList, this.mService.getRealPkgName(activity), true);
    }

    public void adjustWindowForFinish(ActivityRecord activity, String finishReason, int windowMode) {
        if (windowMode == 1) {
            if (this.mService.isSlave(activity) && !"com.kmxs.reader".equals(this.mService.getPackageName(activity))) {
                adjustWindowForDoubleWindows(activity, finishReason, windowMode);
                return;
            }
            return;
        }
        if (windowMode == 2) {
            if (!isTranslucentAr(activity) || !this.mService.isMaster(activity) || this.mService.getActvityByPosition(activity, 1, 1) == null) {
                adjustWindowForDoubleWindows(activity, finishReason, windowMode);
                return;
            }
            return;
        }
        if (windowMode == 3) {
            if (!this.mService.isSlave(activity) || this.mService.getActvityByPosition(activity, 2, 1) != null || !setActivityBoundAfterFinishing(activity)) {
                adjustWindowForDoubleWindows(activity, finishReason, windowMode);
            }
        }
    }

    private void setActivityBoundByMode(ArrayList<ActivityRecord> activities, String pkgName) {
        setActivityBoundMainRelatedIfNeed(activities, pkgName);
        boolean hasFullscreenActivity = false;
        for (int i = activities.size() - 1; i >= 0; i--) {
            ActivityRecord ar = activities.get(i);
            Rect bounds = this.mService.getBounds(ar, 3);
            if (this.mService.isFoldableDevice()) {
                if (VivoMwUtils.LOG_SWITCH) {
                    VSlog.d(this.TAG, "setActivityBoundByMode ar:" + ar + " Bounds: null ,callers:" + Debug.getCallers(8));
                }
                ar.setBounds((Rect) null);
            } else {
                if (VivoMwUtils.LOG_SWITCH) {
                    VSlog.d(this.TAG, "setActivityBoundByMode ar:" + ar + " Bounds:" + bounds + " callers:" + Debug.getCallers(8));
                }
                ar.setBounds(bounds);
            }
            hasFullscreenActivity = setFullscreenBoundsIfNeeded(ar, hasFullscreenActivity);
        }
    }

    private void setActivityBoundForOpenExInner(ArrayList<ActivityRecord> activities, String packageName, int leftIndex, int middleIndex, boolean isFromFinish) {
        Task leftActivityTask = activities.get(leftIndex).getTask();
        Rect middleBounds = this.mService.getBounds(leftActivityTask, 3);
        Rect fullbounds = this.mService.getBounds(leftActivityTask, 5);
        Rect masterBounds = this.mService.getBounds(leftActivityTask, 1);
        Rect slaveBounds = this.mService.getBounds(leftActivityTask, 2);
        if (isFromFinish || !this.mService.isNormalFullscreenMode(leftActivityTask)) {
            leftActivityTask.setWindowingMode(86);
        } else {
            leftActivityTask.setDeferEnsuringVisibility(true);
            leftActivityTask.setWindowingMode(86, false);
        }
        if (!leftActivityTask.getRequestedOverrideBounds().isEmpty()) {
            VSlog.d(this.TAG, "setActivityBoundForOpenExInner task:" + leftActivityTask + ", requestbounds=" + leftActivityTask.getRequestedOverrideBounds());
            leftActivityTask.resize((Rect) null, 2, false);
        }
        for (int index = 0; index < activities.size(); index++) {
            ActivityRecord activity = activities.get(index);
            if (activity.mIsFullScreenVideoInLandscape) {
                if (VivoMwUtils.LOG_SWITCH) {
                    VSlog.d(this.TAG, "setActivityBoundForOpenExInner activity:" + activity + " fullbounds:" + fullbounds + " callers:" + Debug.getCallers(8));
                }
                activity.setBounds(fullbounds);
            } else if (!activity.finishing) {
                if (index < middleIndex) {
                    Rect bounds = this.mService.isFoldableDevice() ? middleBounds : fullbounds;
                    if (VivoMwUtils.LOG_SWITCH) {
                        VSlog.d(this.TAG, "setActivityBoundForOpenExInner activity:" + activity + " Bounds:" + bounds + " callers:" + Debug.getCallers(8));
                    }
                    activity.setBounds(bounds);
                } else if (index < leftIndex) {
                    if (VivoMwUtils.LOG_SWITCH) {
                        VSlog.d(this.TAG, "setActivityBoundForOpenExInner activity:" + activity + " slaveBounds:" + slaveBounds + " callers:" + Debug.getCallers(8));
                    }
                    activity.setBounds(slaveBounds);
                } else if (index == leftIndex) {
                    if (VivoMwUtils.LOG_SWITCH) {
                        VSlog.d(this.TAG, "setActivityBoundForOpenExInner activity:" + activity + " masterBounds:" + masterBounds + " callers:" + Debug.getCallers(8));
                    }
                    activity.setBounds(masterBounds);
                } else {
                    if (this.mService.isInPadMode()) {
                        if (VivoMwUtils.LOG_SWITCH) {
                            VSlog.d(this.TAG, "setActivityBoundForOpenExInner activity:" + activity + " middleBounds:" + middleBounds + " callers:" + Debug.getCallers(8));
                        }
                        if (this.mService.isMainPage(activity) && this.mService.getConfig().isSupportMainAttachedMode(packageName)) {
                            activity.setBounds(masterBounds);
                        } else {
                            activity.setBounds(middleBounds);
                        }
                    }
                    VSlog.i(this.TAG, "setActivityBoundForOpenEx keep bound");
                }
            }
        }
    }

    /* JADX WARN: Incorrect condition in loop: B:15:0x0056 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setActivityBoundForOpenEx(java.util.ArrayList<com.android.server.wm.ActivityRecord> r14, java.lang.String r15, boolean r16) {
        /*
            Method dump skipped, instructions count: 329
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoMultiLandsScene.setActivityBoundForOpenEx(java.util.ArrayList, java.lang.String, boolean):boolean");
    }

    /* JADX WARN: Removed duplicated region for block: B:103:0x0260  */
    /* JADX WARN: Removed duplicated region for block: B:104:0x026c  */
    /* JADX WARN: Removed duplicated region for block: B:106:0x0279  */
    /* JADX WARN: Removed duplicated region for block: B:107:0x0284  */
    /* JADX WARN: Removed duplicated region for block: B:110:0x028a  */
    /* JADX WARN: Removed duplicated region for block: B:111:0x0307  */
    /* JADX WARN: Removed duplicated region for block: B:117:0x0319  */
    /* JADX WARN: Removed duplicated region for block: B:119:0x031c  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void setActivityBoundByMode(java.util.ArrayList<com.android.server.wm.ActivityRecord> r25, java.lang.String r26, int r27) {
        /*
            Method dump skipped, instructions count: 1205
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoMultiLandsScene.setActivityBoundByMode(java.util.ArrayList, java.lang.String, int):void");
    }

    private boolean isNoSlaveArExceptHome(ArrayList<ActivityRecord> activities, ActivityRecord homeActivity) {
        boolean isMainPage = homeActivity != null && this.mService.isMainPage(homeActivity);
        boolean isHomeArTop = homeActivity == null || homeActivity == homeActivity.getTask().getTopActivity(false, true);
        boolean isAllSpecTransOrFullExceptHome = true;
        Iterator<ActivityRecord> it = activities.iterator();
        while (it.hasNext()) {
            ActivityRecord ar = it.next();
            if (ar != homeActivity && !this.mService.isDefaultFullscreenActivity(ar) && !this.mService.isSpecTransActivityPreDefined(ar)) {
                isAllSpecTransOrFullExceptHome = false;
            }
        }
        return (isHomeArTop && !isMainPage) || isAllSpecTransOrFullExceptHome;
    }

    private Rect getRelativeHashActivityBounds(ArrayList<ActivityRecord> activities, ActivityRecord translucentAr) {
        Iterator<ActivityRecord> it = activities.iterator();
        while (it.hasNext()) {
            ActivityRecord ar = it.next();
            VSlog.i(this.TAG, " getRelativeHashActivityBounds ar " + ar + " identityHashCode " + System.identityHashCode(ar) + " translucentAr " + translucentAr + " getLastActivityHash " + translucentAr.getLastActivityHash());
            if (System.identityHashCode(ar) == translucentAr.getLastActivityHash()) {
                return ar.getRequestedOverrideBounds();
            }
        }
        return null;
    }

    private boolean setFullscreenBoundsIfNeeded(ActivityRecord ar, boolean isFullscreen) {
        if (!isFullscreen && !this.mService.isDefaultFullscreenActivity(ar) && !ar.mIsFullScreenVideoInLandscape) {
            return false;
        }
        Rect bounds = this.mService.getBounds(ar, 5);
        if (VivoMwUtils.LOG_SWITCH) {
            VSlog.d(this.TAG, "setFullscreenBoundsIfNeeded ar:" + ar + ", windowingmode = " + ar.getWindowingMode() + ", Bounds:" + bounds + ", callers:" + Debug.getCallers(8));
        }
        ar.setBounds(ar.inVivoMagicWindowingMode() ? bounds : null);
        return true;
    }

    public void setActivityBoundMainRelatedIfNeed(ArrayList<ActivityRecord> activities, String pkgName) {
        if (this.mService.isFoldedState() || !this.mService.getConfig().isSupportMainAttachedMode(pkgName) || !this.mService.isPackageEnableMultiLands(pkgName)) {
            VSlog.d(this.TAG, "activity is not A1A0 or folded, return");
            return;
        }
        boolean isMultiTask = true;
        if (activities.size() < 1) {
            VSlog.d(this.TAG, "there is not any activity in the list, return");
            return;
        }
        ActivityRecord mainActivity = activities.get(0);
        VSlog.d(this.TAG, "setActivityBoundMainRelatedIfNeed: activities=" + activities.toString());
        if (!this.mService.isMainPage(mainActivity)) {
            return;
        }
        Task task = mainActivity.getTask();
        activities.remove(0);
        task.setDeferEnsuringVisibility(true);
        task.setWindowingMode(86, false);
        task.resize((Rect) null, 2, false);
        Rect bounds = this.mService.getBounds(task, 1);
        if (VivoMwUtils.LOG_SWITCH) {
            VSlog.d(this.TAG, "setActivityBoundMainRelatedIfNeed mainActivity:" + mainActivity + " Bounds:" + bounds + " callers:" + Debug.getCallers(8));
        }
        mainActivity.setBounds(bounds);
        boolean isInTop = task == this.mService.getFocusedTopTask();
        if ((task.getRootTask() == null || !task.getRootTask().inVivoMultiTaskWindowingMode()) && !task.mTransitionController.isVivoMultiTaskEnterTransitionCollectingOrPlaying()) {
            isMultiTask = false;
        }
        if (isInTop || isMultiTask) {
            VSlog.d(this.TAG, "setActivityBoundMainRelatedIfNeed: " + mainActivity + ", inBackToFull=" + this.mService.getModeSwitcher().mIsBackFoldFull);
            this.mService.startAttachedPageIfNeed(mainActivity, false, isMultiTask ? VivoMultiLandsConstants.A0_REASON_ABORT_TO_FRONT : null, this.mService.getModeSwitcher().mIsBackFoldFull);
        }
    }

    private ActivityRecord getHomePageActivityRecord(ArrayList<ActivityRecord> activities) {
        Iterator<ActivityRecord> it = activities.iterator();
        while (it.hasNext()) {
            ActivityRecord ar = it.next();
            if (this.mService.isLocalMains(this.mService.getPackageName(ar), this.mService.getClassName(ar))) {
                return ar;
            }
        }
        return null;
    }

    private void adjustWindowForDoubleWindows(ActivityRecord activity, String finishReason, int windowMode) {
        int windowIndex;
        VSlog.i(this.TAG, "adjustWindowForDoubleWindows for activity is " + activity + ",isMaster is " + this.mService.isMaster(activity) + ",slaveNext is " + this.mService.getActvityByPosition(activity, 2, 1) + ",anan is " + this.mService.isSupportAnAnMode(this.mService.getPackageName(activity)) + ",aopen is " + this.mService.isSupportOpenMode(this.mService.getPackageName(activity)));
        if (!this.mService.isMaster(activity)) {
            ActivityRecord slaveNext = this.mService.getActvityByPosition(activity, 2, 1);
            ActivityRecord masterNext = this.mService.getActvityByPosition(activity, 1, 1);
            boolean isSupportAnAnMode = this.mService.isSupportAnAnMode(this.mService.getPackageName(activity));
            boolean isSlaveNextTrans = slaveNext != null && this.mService.isSpecTransActivity(slaveNext);
            boolean isLeftTopMove = (!this.mService.isAttachedPage(slaveNext) || isSlaveNextTrans || !isSupportAnAnMode || masterNext == null || isTranslucentAr(activity)) ? false : true;
            ActivityRecord masterTop = this.mService.getActvityByPosition(activity, 1, 0);
            boolean isFinishSpecPairAr = masterNext != null && this.mService.isSupportOpenMode(this.mService.getPackageName(activity)) && this.mService.isSlave(activity) && isSpecPairActivities(masterTop, activity) && masterTop.compareTo(slaveNext) > 0;
            if (slaveNext == null || isLeftTopMove || isFinishSpecPairAr) {
                windowIndex = 0;
            } else {
                VSlog.i(this.TAG, "adjustWindowForDoubleWindows abort because right index 1 have activity");
                return;
            }
        } else {
            if (!activity.isTopRunningActivity()) {
                moveRightActivityToMiddleIfNeeded(activity);
                return;
            }
            windowIndex = 1;
        }
        if (shouldStartRelatedActivityForFinish(activity, finishReason)) {
            return;
        }
        if (this.mService.isUnAssociation(activity)) {
            ActivityRecord masterTop2 = this.mService.getActvityByPosition(activity, 1, 0);
            ActivityRecord slaveTop = this.mService.getActvityByPosition(activity, 2, 0);
            if (activity == slaveTop && this.mService.getActvityByPosition(activity, 2, 1) == null && this.mService.getActvityByPosition(activity, 1, 1) != null) {
                VSlog.d(this.TAG, "adjustWindowForDoubleWindows move masterTop to slave, masterTop=" + masterTop2);
                this.mService.moveWindow(masterTop2, 2);
                return;
            } else if (activity.getTask() != null && activity.getTask().getNonFinishingActivityCount() > 2) {
                return;
            }
        }
        ActivityRecord ar = this.mService.getActvityByPosition(activity, 1, windowIndex);
        if (ar != null) {
            ActivityRecord masterNext2 = this.mService.getActvityByPosition(activity, 1, windowIndex + 1);
            if (masterNext2 == null || (this.mService.isHomeActivity(ar) && this.mService.getPackageName(ar).equals(this.mService.getRealPkgName(ar)))) {
                if (this.mService.getActvityByPosition(activity, 2, 0) != null && this.mService.isMaster(activity)) {
                    VSlog.i(this.TAG, "adjustWindowForDoubleWindows abort because have activity in slave!");
                    return;
                }
                activity.mIsAniRunningBelow = true;
                this.mService.moveWindow(ar, 3);
                if (masterNext2 != null) {
                    this.mService.moveWindow(masterNext2, 3);
                    return;
                }
                return;
            }
            if (!VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT.equals(finishReason)) {
                activity.mIsAniRunningBelow = true;
                this.mService.moveWindow(ar, 2);
                moveTransActivityToSlave(ar);
                if (windowMode == 2) {
                    if ((activity.resultTo == null || activity.resultTo == ar) && !VivoMultiLandsConstants.CLEAR_TASK_STACK.equals(finishReason)) {
                        if (ar.mTransitionController.isCollecting()) {
                            ar.setMoveToFrontAterAnimForMultiland(System.nanoTime());
                        } else {
                            ar.getTask().moveActivityToFront(ar);
                        }
                    }
                    moveBelowActivityTogetherIfNotFull(ar, 1);
                    return;
                }
                return;
            }
            return;
        }
        if (this.mService.isFoldableDevice()) {
            this.mService.getModeSwitcher().updateActivityToFullScreenConfiguration(this.mService.getActvityByPosition(activity, 0, 1));
        }
    }

    private void moveTransActivityToSlave(ActivityRecord slaveAr) {
        ActivityRecord masterNext;
        if (slaveAr == null) {
            return;
        }
        for (int index = 0; index < slaveAr.getTask().getChildCount() && (masterNext = this.mService.getActvityByPosition(slaveAr, 1, index)) != null && this.mService.isSpecTransActivityPreDefined(masterNext); index++) {
            this.mService.moveWindow(masterNext, 2);
        }
    }

    private void moveRightActivityToMiddleIfNeeded(ActivityRecord activity) {
        ActivityRecord leftNext = this.mService.getActvityByPosition(activity, 1, 1);
        ActivityRecord rightTop = this.mService.getActvityByPosition(activity, 2, 0);
        if (leftNext == null && rightTop != null) {
            activity.mIsAniRunningBelow = true;
            VivoMultiLandsWindowService.getInstance(activity.getDisplayId()).moveAllWindowsToFull(rightTop);
        }
    }

    private boolean shouldStartRelatedActivityForFinish(ActivityRecord activity, String finishReason) {
        boolean forceStart = false;
        if (!this.mService.isSupportMainAttachedMode(this.mService.getPackageName(activity)) || VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT.equals(finishReason)) {
            return false;
        }
        ArrayList<ActivityRecord> tempActivityList = this.mService.getAllActivities(activity.getTask());
        tempActivityList.remove(activity);
        VSlog.i(this.TAG, "shouldStartRelatedActivityForFinish tempActivityList=" + tempActivityList);
        if (tempActivityList.size() == 0 || this.mService.isAttachedPage(activity)) {
            return false;
        }
        ActivityRecord topActivity = tempActivityList.get(0);
        VSlog.i(this.TAG, "shouldStartRelatedActivityForFinish topActivity=" + topActivity + "，inVivoMagicWindowingMode=" + topActivity.inVivoMagicWindowingMode());
        if (!this.mService.isMainPage(topActivity) || !topActivity.inVivoMagicWindowingMode()) {
            return false;
        }
        if (tempActivityList.size() == 1) {
            forceStart = true;
        }
        this.mService.startAttachedPageIfNeed(topActivity, forceStart, finishReason);
        return true;
    }

    private boolean isMoveActivityToMaster(ActivityRecord focus, ActivityRecord next, int targetPosition, int mode) {
        VSlog.i(this.TAG, "isMoveActivityToMaster, focus = " + focus + ", next = " + next + ", targetPosition " + targetPosition + ", mode = " + mode);
        if (this.mService.isUnAssociation(next) && !this.mService.isMiddle(focus)) {
            return false;
        }
        if (mode == 1) {
            return !isSkippingMoveToMaster(focus, next) && targetPosition == 2 && this.mService.isMiddle(focus);
        }
        if (mode == 2) {
            if (isSkippingMoveToMaster(focus, next) || !next.occludesParent() || targetPosition != 2) {
                return false;
            }
            if (this.mService.isMiddle(focus) || this.mService.isSlave(focus)) {
                return true;
            }
            return this.mService.isFoldableDevice() && this.mService.isFull(focus) && (this.mService.isHomeActivity(focus) || this.mService.isMainPage(focus));
        }
        if (mode != 3 || isSkippingMoveToMaster(focus, next) || targetPosition != 2) {
            return false;
        }
        if ((this.mService.isMiddle(focus) || this.mService.isSlave(focus)) && isSpecPairActivities(focus, next)) {
            return true;
        }
        return this.mService.isFoldableDevice() && this.mService.isFull(focus) && (this.mService.isHomeActivity(focus) || this.mService.isMainPage(focus));
    }

    boolean shouldEnterMagicWinForTah(ActivityRecord focus, ActivityRecord next, int mode) {
        boolean isLocalMains = this.mService.isLocalMains(this.mService.getPackageName(focus), this.mService.getClassName(focus));
        if (mode == 2) {
            return (this.mService.isDefaultFullscreenActivity(next) || !isLocalMains || this.mService.isSpecTransActivityPreDefined(next)) ? false : true;
        }
        if (mode != 3) {
            return false;
        }
        setOrigActivityToken(focus);
        ActivityRecord origActivity = ActivityRecord.forTokenLocked(this.mOrigActivityToken);
        if (this.mService.isDefaultFullscreenActivity(next) || origActivity == null || origActivity.getTaskId() != next.getTaskId() || this.mService.isSpecTransActivityPreDefined(next)) {
            return false;
        }
        return isSpecPairActivities(origActivity, next);
    }

    boolean isSkippingMoveToMaster(ActivityRecord focus, ActivityRecord next) {
        boolean isSingleTaskOrSingleTop = next.info.launchMode == 2 || next.info.launchMode == 1;
        boolean isSameClassName = this.mService.getClassName(focus).equals(this.mService.getClassName(next));
        boolean isSamePkgName = this.mService.getPackageName(focus).equals(this.mService.getPackageName(next));
        boolean isSameClassAndPackName = isSameClassName && isSamePkgName;
        boolean skipMoveToMaster = (this.mService.isSpecTransActivity(focus) && !(this.mService.isMainPage(focus) && this.mService.isFull(focus))) || this.mService.isSpecTransActivityPreDefined(next) || (isSingleTaskOrSingleTop && isSameClassAndPackName) || this.mService.isAttachedPage(focus) || ((!this.mService.isMainPage(focus) && this.mService.isAttachedPage(next)) || this.mService.isHomeStackHotStart(focus, next));
        VSlog.d(this.TAG, "isSkippingMoveToMaster, skipMoveToMaster=" + skipMoveToMaster + ", special=" + this.mService.isSpecTransActivity(focus) + ", isMain=" + this.mService.isMainPage(focus) + ", isMiddle=" + this.mService.isMiddle(focus) + ", isFull = " + this.mService.isFull(focus));
        return skipMoveToMaster;
    }

    void setActivityBoundByPosition(ActivityRecord next, int position) {
        if (next == null) {
            return;
        }
        if (next.getTask() != null && !next.getTask().inVivoMagicWindowingMode() && !VivoMultiLandsConstants.SPECIAL_KEEP_WIN_MODE_ACTIVITIES.contains(this.mService.getClassName(next))) {
            next.getTask().setDeferEnsuringVisibility(true);
            next.getTask().setWindowingMode(86, false);
        }
        Rect bound = new Rect(this.mService.getBounds(next, position));
        if (VivoMwUtils.LOG_SWITCH) {
            VSlog.d(this.TAG, "setActivityBoundByPosition next:" + next + " position = " + position + " Bounds:" + bound + " callers:" + Debug.getCallers(8));
        }
        next.setBounds(bound);
    }

    private boolean isTranslucentAr(ActivityRecord activityRecord) {
        boolean isSpecTrans = this.mService.isSpecTransActivityPreDefined(activityRecord);
        if (activityRecord.occludesParent() || isSpecTrans || this.mService.isDefaultFullscreenActivity(activityRecord)) {
            return false;
        }
        return true;
    }

    private void moveBelowActivityTogetherIfNotFull(ActivityRecord movedActivity, int currentPosition) {
        ActivityRecord needMoveActivity;
        if (!isTranslucentAr(movedActivity)) {
            return;
        }
        if ((currentPosition == 1 && this.mService.getActvityByPosition(movedActivity, 1, 1) == null) || (needMoveActivity = this.mService.getActvityByPosition(movedActivity, currentPosition, 0)) == null || this.mService.isAttachedPage(needMoveActivity) || this.mService.isMainPage(needMoveActivity)) {
            return;
        }
        int targetPosition = currentPosition == 1 ? 2 : 1;
        this.mService.moveWindow(needMoveActivity, targetPosition);
    }

    private void moveAllNeededActivitiesToMaster(ActivityRecord focus) {
        if (focus == null || focus.getTask() == null) {
            return;
        }
        this.mService.getModeSwitcher().sortActivities(focus.getTask());
        for (int index = 0; index < focus.getTask().getChildCount(); index++) {
            ActivityRecord ar = focus.getTask().getChildAt(index).asActivityRecord();
            if (ar != focus && ar != null && this.mService.isSlave(ar) && !this.mService.isAttachedPage(ar) && !isTranslucentAr(ar)) {
                this.mService.moveWindow(ar, 1);
            }
        }
    }
}
