package com.android.server.wm;

import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.ColorSpace;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.HardwareBuffer;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.InputConstants;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.Trace;
import android.util.ArraySet;
import android.util.Pair;
import android.util.RotationUtils;
import android.util.SparseArray;
import android.util.proto.ProtoOutputStream;
import android.view.IRotationWatcher;
import android.view.InputApplicationHandle;
import android.view.InputWindowHandle;
import android.view.InsetsSource;
import android.view.InsetsState;
import android.view.RemoteAnimationTarget;
import android.view.Surface;
import android.view.SurfaceControl;
import android.view.WindowInsets;
import android.window.ScreenCapture;
import android.window.TransitionInfo;
import android.window.WindowContainerToken;
import android.window.WindowContainerTransaction;
import com.android.internal.statusbar.IStatusBarService;
import com.android.server.ThreadPriorityBooster;
import com.android.server.wm.SurfaceAnimator;
import com.android.server.wm.Transition;
import com.android.server.wm.WindowContainer;
import com.android.server.wm.WindowToken;
import com.vivo.services.qos.QoSConstants;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class BarAnimController {
    private static final int ANIMATION_MODE_FOR_FAKE_GESTURE = 6;
    private static final int ANIMATION_MODE_FOR_FAKE_STATUS = 4;
    private static final int ANIMATION_MODE_FOR_GESTURE = 5;
    private static final int ANIMATION_MODE_FOR_STATUS = 3;
    public static final int BAR_ANIM_Z_OF_DISPLAY_AREA = 2147483644;
    private static final String BLANK_ACTIVITY_SHORT_COMP_FOS = "com.bbk.launcher2/com.android.quickstep.recents.RecentsNoDisplayActivity";
    private static final String BLANK_ACTIVITY_SHORT_COMP_VOS = "com.android.launcher3/com.android.quickstep.recents.RecentsNoDisplayActivity";
    private static final String LAUNCHER_ACTIVITY_SHORT_COMP_FOS = "com.bbk.launcher2/.Launcher";
    private static final String LAUNCHER_ACTIVITY_SHORT_COMP_VOS = "com.android.launcher3/.Launcher";
    private static final int STATE_REMOTE_ANIM_BACK_HOME_INITIAL = 2;
    private static final int STATE_REMOTE_ANIM_FROM_HOME_INITIAL = 1;
    private static final int STATE_REMOTE_ANIM_NONE = 0;
    private static final int STATE_REMOTE_ANIM_ROTATE = 3;
    private static final int STATE_TRANSITION_IDEL = 0;
    private static final int STATE_TRANSITION_INITIAL = 1;
    private static final int STATE_TRANSITION_READY = 2;
    static final String TAG = "BarAnimController";
    private static final long TIME_OUT_FOR_CAPTURE = 25;
    private static final long TIME_OUT_FOR_ROTATION = 500;
    private static final int TYPE_FAKE_GESTURE = 1;
    private static final int TYPE_FAKE_STATUS = 0;
    private DisplayContent mDisplayContent;
    private FakeBarSurfaceControl mFakeGesture;
    private FakeBarSurfaceControl mFakeStatus;
    private Handler mHandler;
    private Handler mHandlerForCapture;
    private HandlerThread mHandlerThread;
    private HandlerThread mHandlerThreadForCapture;
    private ArrayList<RemoteAnimationTarget> mPendingBarAnimTargets;
    private SurfaceControl.Transaction mTmpTransaction;
    private ActivityRecord mTopClosingApp;
    private ActivityRecord mTopOpeningApp;
    private final boolean DEBUG_COLOR = SystemProperties.getBoolean("persist.bar.anim.color", false);
    private Point mTmpPointForFakeGesture = null;
    private int mTransitionState = 0;
    private int mRemoteAnimState = 0;
    private Transition mRecentsTransition = null;
    private Transition mReadyTransition = null;
    private Transition mLastTransitionCapturedFor = null;
    private Transition mPlayingTransition = null;
    private Transition mLastTransition = null;
    private ArraySet<Transition> mPlayingTransitionSet = new ArraySet<>();
    private ArraySet<Transition> mTransitionSet = new ArraySet<>();
    private Transition mTransitionForTransferStarting = null;
    private ActivityRecord mLastTransferFromActivity = null;
    private ActivityRecord mLastTransferToActivity = null;
    private boolean mRemoteAnimStart = false;
    private boolean mWaitingForSideSlideRemote = false;
    private boolean mIsSideSlideRemote = false;
    private boolean mIsBackToRecents = false;
    private boolean mIsChangeToFreeForm = false;
    private boolean mIsLandscapeGesture = false;
    private boolean mOpenFromBlank = false;
    private boolean mOpenLandFromLauncherBlank = false;
    private ArraySet<ActivityRecord> mOpeningList = new ArraySet<>();
    private ArraySet<ActivityRecord> mClosingList = new ArraySet<>();
    private boolean mOpenAnotherAppInRecents = false;
    private boolean mExchangeSurface = false;
    private ActivityRecord mRealStatusParent = null;
    private ActivityRecord mRealGestureParent = null;
    private ActivityRecord mFakeStatusParent = null;
    private ActivityRecord mFakeGestureParent = null;
    boolean mRealReparentToTask = false;
    boolean mFakeReparentToTask = false;
    boolean mRealReparentToPairTask = false;
    boolean mFakeReparentToPairTask = false;
    private ActivityRecord mActivtityResponsibleForStatus = null;
    private ActivityRecord mActivtityResponsibleForNav = null;
    private ActivityRecord mActivtityResponsibleForColor = null;
    private WindowState mLastWinForStatus = null;
    private boolean mBarsFinalShowingIsFake = false;
    private ArrayList<AnimationAdapter> mPendingBarsAnimations = new ArrayList<>();
    private boolean mIsFakeOnHome = false;
    private boolean mHasCaptureReady = false;
    private boolean mHasCapturedWhenStartActivity = false;
    private long mLastCaptureTimeWhenStartActivity = -1;
    private boolean mLastTimeNotReady = false;
    private int mRotationChangeDelayTimes = 0;
    private ActivityRecord mActivtityResponsibleForFakeBar = null;
    private boolean mRecentsFromRemoteForBackOrHome = false;
    private boolean mRecentsAnimationStateToAPP = false;
    private boolean mRecentsAnimationStateToHome = false;
    private boolean mOpenAnotherAppForBar = false;
    private boolean mOldTransitIsTranslucentActivityOpen = false;
    private boolean mOldTransitIsTranslucentActivityClose = false;
    private Runnable mCaptureTimeout = new Runnable() { // from class: com.android.server.wm.BarAnimController$$ExternalSyntheticLambda1
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$0();
        }
    };
    private Runnable mRotationTimeout = new Runnable() { // from class: com.android.server.wm.BarAnimController.2
        @Override // java.lang.Runnable
        public void run() {
            WindowManagerGlobalLock windowManagerGlobalLock = BarAnimController.this.mDisplayContent.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (BarAnimController.this.mRotationChangeDelayTimes < 6 && BarAnimController.this.mTopOpeningApp != null && BarAnimController.this.mDisplayContent.getRotation() != BarAnimController.this.mTopOpeningApp.getWindowConfiguration().getRotation()) {
                        BarAnimController.this.mRotationChangeDelayTimes++;
                        BarAnimController.this.mHandler.postDelayed(this, 500L);
                    } else {
                        VSlog.d(BarAnimController.TAG, "mRotationTimeout");
                        BarAnimController.this.onRotationChanged(BarAnimController.this.mDisplayContent.getPendingTransaction(), BarAnimController.this.mDisplayContent.getWindowConfiguration().getDisplayRotation());
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    };
    boolean mNeedPreChangeColorForNav = true;
    private SurfaceAnimator.OnAnimationFinishedCallback mOnStatusBarAnimationFinishedCallback = new SurfaceAnimator.OnAnimationFinishedCallback() { // from class: com.android.server.wm.BarAnimController.3
        public void onAnimationFinished(int type, AnimationAdapter anim) {
            WindowState status;
            if (BarAnimController.this.mRealStatusParent != null && (status = BarAnimController.this.getRealBarFromFakeBarType(0)) != null && status.mToken != null) {
                BarAnimController.this.assignLayerForBars(status.mToken.getSyncTransaction());
            }
        }
    };
    private SurfaceAnimator.OnAnimationFinishedCallback mOnGestureBarAnimationFinishedCallback = new SurfaceAnimator.OnAnimationFinishedCallback() { // from class: com.android.server.wm.BarAnimController.4
        public void onAnimationFinished(int type, AnimationAdapter anim) {
            WindowState gesture;
            if (BarAnimController.this.mRealGestureParent != null && (gesture = BarAnimController.this.getRealBarFromFakeBarType(1)) != null && gesture.mToken != null) {
                BarAnimController.this.assignLayerForBars(gesture.mToken.getSyncTransaction());
            }
        }
    };
    private ArraySet<IRotationWatcher> mGestureRotationWatchers = new ArraySet<>();
    private boolean mLastRecentsConusmerShown = false;
    private boolean mLastFakeBarConsumeRecents = false;
    private boolean mCancelBarFixedRotationStateWhenLayout = false;
    private Rect mTmpSavedStatusInsetsFrame = new Rect();
    private boolean mTmpSavedStatusVisible = true;
    private Rect mTmpSavedGestureInsetsFrame = new Rect();
    private boolean mTmpSavedGestureVisible = true;
    private final SparseArray<Rect> mOverrideFramesForStatus = new SparseArray<>();
    private final SparseArray<Rect> mOverrideFramesForGesture = new SparseArray<>();
    private int mGestureLastFixedRotation = -1;
    private Runnable mResetRunnable = new Runnable() { // from class: com.android.server.wm.BarAnimController$$ExternalSyntheticLambda2
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$3();
        }
    };
    private boolean mInFillFakeBarsContent = false;
    private long mLastCaptureTime = -1;
    private boolean mCanSkipCaptureBeforeAnim = false;
    private Runnable mCaptureRunnable = new Runnable() { // from class: com.android.server.wm.BarAnimController$$ExternalSyntheticLambda3
        @Override // java.lang.Runnable
        public final void run() {
            this.f$0.lambda$new$4();
        }
    };

    public BarAnimController(DisplayContent dc) {
        VSlog.d(TAG, "create BarAnimController");
        this.mDisplayContent = dc;
        this.mFakeStatus = new FakeBarSurfaceControl(2000);
        this.mFakeGesture = new FakeBarSurfaceControl(2024);
        this.mTmpTransaction = (SurfaceControl.Transaction) this.mDisplayContent.mWmService.mTransactionFactory.get();
        this.mHandlerThread = new HandlerThread(TAG);
        this.mHandlerThread.start();
        this.mHandler = new Handler(this.mHandlerThread.getLooper());
        this.mHandlerThreadForCapture = new HandlerThread("BarAnimController.capture", -4);
        this.mHandlerThreadForCapture.start();
        this.mHandlerForCapture = new Handler(this.mHandlerThreadForCapture.getLooper());
        this.mHandlerForCapture.post(new Runnable() { // from class: com.android.server.wm.BarAnimController.1
            @Override // java.lang.Runnable
            public void run() {
                Process.setThreadGroupAndCpuset(BarAnimController.this.mHandlerThreadForCapture.getThreadId(), 5);
                ThreadPriorityBooster.setSvpThread(BarAnimController.this.mHandlerThreadForCapture.getThreadId(), 3, true);
            }
        });
    }

    public boolean isBarAnimReady() {
        if ((this.mTransitionState != 1 || ((Boolean) checkClosingApps().second).booleanValue()) && this.mRemoteAnimState != 1 && this.mRemoteAnimState != 2) {
            return true;
        }
        if (!this.mHasCaptureReady && this.mHandlerForCapture.getLooper().getQueue().isPolling()) {
            this.mHasCaptureReady = true;
        }
        if (!this.mHasCaptureReady) {
            this.mLastTimeNotReady = true;
            Trace.asyncTraceBegin(64L, "isBarAnimReady", 0);
        } else if (this.mLastTimeNotReady) {
            this.mLastTimeNotReady = false;
            Trace.asyncTraceEnd(64L, "isBarAnimReady", 0);
        }
        VSlog.d(TAG, "isBarAnimReady = " + this.mHasCaptureReady);
        return this.mHasCaptureReady;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        VSlog.d(TAG, "mCaptureTimeout force capture ready");
        this.mHasCaptureReady = true;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mDisplayContent.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mDisplayContent.mWmService.requestTraversal();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void notifyStartActivity(Intent intent, ActivityRecord sourceRecord) {
        if (sourceRecord != null && sourceRecord.isBBKLauncher() && intent != null && ActivityRecord.isMainIntent(intent)) {
            VSlog.d(TAG, "notifyStartActivity " + intent + " checked mainIntent from launcher , mTransitionState=" + this.mTransitionState + " mFakeStatusParent=" + this.mFakeStatusParent);
            if (this.mFakeStatusParent != null && this.mFakeStatusParent.isBBKLauncher()) {
                VSlog.d(TAG, "notifyStartActivity, fakebar is on launcher, skip capture for now");
                return;
            }
            fillFakeBarsWithContent();
            this.mLastCaptureTimeWhenStartActivity = SystemClock.elapsedRealtime();
            this.mHasCapturedWhenStartActivity = true;
        }
    }

    public void notifyStartActivityFromRecents(Task task, String callingPkg) {
        if ("com.bbk.launcher2".equals(callingPkg) || "com.android.launcher3".equals(callingPkg)) {
            VSlog.d(TAG, "notifyStartActivityFromRecents " + task + " checked from launcher , mTransitionState=" + this.mTransitionState + " mFakeStatusParent=" + this.mFakeStatusParent);
            if (this.mFakeStatusParent != null && this.mFakeStatusParent.isBBKLauncher()) {
                VSlog.d(TAG, "notifyStartActivityAsUser, fakebar is on launcher, skip capture for now");
                return;
            }
            fillFakeBarsWithContent();
            this.mLastCaptureTimeWhenStartActivity = SystemClock.elapsedRealtime();
            this.mHasCapturedWhenStartActivity = true;
        }
    }

    public void prepareTransition() {
        int transit = 0;
        Transition transition = null;
        if (this.mDisplayContent.mTransitionController.isShellTransitionsEnabled()) {
            transition = this.mDisplayContent.mTransitionController.getCollectingTransition();
            this.mLastTransition = transition;
            if (transition != null) {
                VSlog.d(TAG, "prepareTransition shell transition: " + transition);
                transit = transition.mType;
            }
        } else {
            transit = this.mDisplayContent.mAppTransition.getFirstAppTransition();
            VSlog.d(TAG, "prepareTransition transitType=" + transit + " mTransitionState=" + this.mTransitionState);
        }
        if (transition != null) {
            if (this.mTransitionSet.contains(transition)) {
                if (this.mLastTransitionCapturedFor == transition) {
                    VSlog.d(TAG, "prepareTransition, already collecting and trigger capture, return");
                    return;
                }
            } else {
                this.mTransitionSet.add(transition);
            }
        }
        if (this.mTransitionState == 2 || this.mRemoteAnimState == 1 || this.mRemoteAnimState == 2) {
            VSlog.d(TAG, "prepareTransition, already in transit, skip capture for now");
            return;
        }
        if (this.mHasCapturedWhenStartActivity) {
            long curTime = SystemClock.elapsedRealtime();
            if (curTime - this.mLastCaptureTimeWhenStartActivity < 160) {
                VSlog.d(TAG, "prepareAppTransition, hasCapturedWhenStartActivity, skip capture for now");
                return;
            }
            this.mHasCapturedWhenStartActivity = false;
        }
        if (AppTransition.isNormalTransit(transit)) {
            this.mLastTransitionCapturedFor = transition;
            fillFakeBarsWithContent();
        }
    }

    public void setActivityVisibilityBeforeCommit() {
        if ((this.mTransitionState == 0 || !this.mRemoteAnimStart) && this.mRemoteAnimState != 0) {
            return;
        }
        updateActivityRecordList(null);
        this.mTopOpeningApp = getTopApp(getActivityRecordList(true));
        this.mTopClosingApp = getTopApp(getActivityRecordList(false));
        VSlog.d(TAG, "setActivityVisibilityBeforeCommit " + this.mTopOpeningApp + " " + this.mTopClosingApp);
    }

    public void transitionStateReadyOrTimeout() {
        Transition transition = null;
        if (this.mDisplayContent.mTransitionController.isShellTransitionsEnabled()) {
            transition = this.mDisplayContent.mTransitionController.getCollectingTransition();
        }
        transitionStateReadyOrTimeout(transition);
    }

    private void transitionStateReadyOrTimeout(Transition transition) {
        int transitType = 0;
        int oldTransit = 0;
        updateActivityRecordList(null);
        if (this.mDisplayContent.mTransitionController.isShellTransitionsEnabled()) {
            if (transition != null) {
                if (transition == this.mReadyTransition) {
                    return;
                }
                transitType = transition.mType;
                oldTransit = getSimplifiedTransitCompatType(transition, this.mOpeningList, this.mClosingList);
            }
        } else {
            transitType = this.mDisplayContent.mAppTransition.getFirstAppTransition();
            oldTransit = AppTransitionController.getTransitCompatType(this.mDisplayContent.mAppTransition, this.mDisplayContent.mOpeningApps, this.mDisplayContent.mClosingApps, this.mDisplayContent.mChangingContainers, (WindowState) null, (WindowState) null, false);
        }
        boolean isLandTranslucentBackToLauncher = false;
        if ((oldTransit == 0 || oldTransit == 25) && AppTransition.isNormalTransit(transitType)) {
            boolean launcherFixedOpen = false;
            ArraySet<ActivityRecord> tempSet = getActivityRecordList(true);
            Iterator<ActivityRecord> it = tempSet.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                ActivityRecord ar = it.next();
                if (ar.isBBKLauncher() && ar.isFixedRotationTransforming() && ar.getFixedRotationTransformAppRotation() != this.mDisplayContent.getRotation()) {
                    launcherFixedOpen = true;
                    break;
                }
            }
            if (launcherFixedOpen) {
                ArraySet<ActivityRecord> tempSet2 = getActivityRecordList(false);
                Iterator<ActivityRecord> it2 = tempSet2.iterator();
                while (true) {
                    if (!it2.hasNext()) {
                        break;
                    } else if (it2.next().isNoDisplayActivity()) {
                        isLandTranslucentBackToLauncher = true;
                        break;
                    }
                }
            }
        }
        VSlog.d(TAG, "transitionStateReadyOrTimeout oldTransit=" + oldTransit + ", state=" + this.mTransitionState + ", isLandTranslucentBackToLauncher=" + isLandTranslucentBackToLauncher + " transition=" + transition);
        ArraySet<ActivityRecord> openApps = getActivityRecordList(true);
        ArraySet<ActivityRecord> closeApps = getActivityRecordList(false);
        ActivityRecord topOpenApp = getTopApp(openApps);
        ActivityRecord topCloseApp = getTopApp(closeApps);
        if ((this.mTransitionState == 0 || this.mTransitionState == 2) && (AppTransition.isTaskTransitOld(oldTransit) || isLandTranslucentBackToLauncher || ((oldTransit == 24 && getOpenAppWithLauncher(openApps) != null && topOpenApp != null && !isSystemAppOrUpdateedSystemApp(topOpenApp.info)) || (oldTransit == 25 && topOpenApp != null && topOpenApp.isBBKLauncher() && topCloseApp != null && !isSystemAppOrUpdateedSystemApp(topCloseApp.info))))) {
            if (!isStateSuitable()) {
                return;
            }
            clearResetRunnable();
            this.mTransitionState = 1;
            this.mReadyTransition = transition;
            this.mOldTransitIsTranslucentActivityOpen = false;
            this.mOldTransitIsTranslucentActivityClose = false;
            this.mTopOpeningApp = topOpenApp;
            this.mTopClosingApp = topCloseApp;
            if (oldTransit == 24) {
                this.mOldTransitIsTranslucentActivityOpen = true;
                this.mTopClosingApp = getOpenAppWithLauncher(openApps);
            } else if (oldTransit == 25) {
                this.mOldTransitIsTranslucentActivityClose = true;
            }
            VSlog.d(TAG, "STATE_TRANSITION_INITIAL update topOpening = " + this.mTopOpeningApp + " topClosing = " + this.mTopClosingApp);
            boolean topOpenTaskIsRealBarParent = false;
            boolean topOpenTaskIsFakeBarParent = false;
            if (this.mRealStatusParent != null && this.mTopOpeningApp != null) {
                topOpenTaskIsRealBarParent = this.mRealReparentToTask ? this.mRealStatusParent.getTask() == this.mTopOpeningApp.getTask() : this.mRealStatusParent.getRootTask() == this.mTopOpeningApp.getRootTask();
            }
            if (this.mFakeStatusParent != null && this.mTopOpeningApp != null) {
                topOpenTaskIsFakeBarParent = this.mFakeReparentToTask ? this.mFakeStatusParent.getTask() == this.mTopOpeningApp.getTask() : this.mFakeStatusParent.getRootTask() == this.mTopOpeningApp.getRootTask();
            }
            if (!this.mHasCaptureReady || ((this.mLastTransitionCapturedFor != transition && transitType == 1 && this.mRealStatusParent != null && this.mRealStatusParent.isBBKLauncher() && !topOpenTaskIsFakeBarParent && !topOpenTaskIsRealBarParent) || (this.mRemoteAnimState == 2 && !this.mOpenAnotherAppInRecents && !this.mHasCapturedWhenStartActivity && ((this.mTopClosingApp == this.mRealStatusParent || this.mTopClosingApp == this.mFakeStatusParent) && this.mTopOpeningApp != this.mRealStatusParent && this.mTopOpeningApp != this.mFakeStatusParent && !topOpenTaskIsRealBarParent && !topOpenTaskIsFakeBarParent)))) {
                fillFakeBarsWithContent();
            }
        } else if (transition == null && this.mTransitionState > 0 && !AppTransition.isTaskTransitOld(oldTransit) && oldTransit != 25 && oldTransit != 24) {
            this.mTransitionState = 0;
            judgeStateIsResetNeeded();
        }
        if (this.mRealStatusParent != null && this.mRealStatusParent.getWindowingMode() == 2) {
            WindowState status = getRealBarFromFakeBarType(0, false);
            this.mDisplayContent.getPendingTransaction().hide(status.mToken.getSurfaceControl());
            VSlog.d(TAG, "transitionStateReadyOrTimeout. hide status because of parent is in pip");
        }
        if (this.mFakeStatusParent != null && this.mFakeStatusParent.getWindowingMode() == 2) {
            this.mDisplayContent.getPendingTransaction().hide(this.mFakeStatus.getSurfaceControl());
            VSlog.d(TAG, "transitionStateReadyOrTimeout. hide fake status because of parent is in pip");
        }
        if (this.mDisplayContent.mAtmService.mMainTaskIdFromUpSlide != -1 && this.mFakeStatusParent != null && this.mFakeStatusParent.getTask() != null && this.mFakeStatusParent.getTask().mTaskId == this.mDisplayContent.mAtmService.mMainTaskIdFromUpSlide) {
            this.mDisplayContent.getPendingTransaction().hide(this.mFakeStatus.getSurfaceControl());
            VSlog.d(TAG, "transitionStateReadyOrTimeout. hide fake status because enter split from upslide on fold large screen");
        }
    }

    public void transferStartingWindow(ActivityRecord toActivity) {
        transferStartingWindow(this.mRealStatusParent, toActivity);
    }

    public void transferStartingWindow(ActivityRecord fromActivity, ActivityRecord toActivity) {
        VSlog.d(TAG, "transferStartingWindow fromActivity = " + fromActivity + " toActivity = " + toActivity);
        if (fromActivity != null && toActivity != null) {
            if ((this.mPlayingTransition != null && this.mPlayingTransition.getIsRecentsFromRemoteForBackOrHome() && !toActivity.isBBKLauncher()) || fromActivity.isBBKLauncher()) {
                VSlog.d(TAG, "cancel transferStartingWindow because now recents animation is to home and toActivity is not BBKLauncher");
                return;
            }
            this.mLastTransferFromActivity = fromActivity;
            this.mLastTransferToActivity = toActivity;
            Transition transition = this.mDisplayContent.mTransitionController.getCollectingTransition();
            if (transition != null && transition.mType == 10) {
                VSlog.d(TAG, "cancel transferStartingWindow because of pip");
            } else if (transition != null) {
                this.mTransitionForTransferStarting = transition;
            } else {
                this.mTransitionForTransferStarting = null;
                excuteTransfer(fromActivity, toActivity);
            }
        }
    }

    private void excuteTransfer(ActivityRecord fromActivity, ActivityRecord toActivity) {
        WindowState gesture;
        WindowState status;
        VSlog.d(TAG, "excuteTransfer fromActivity = " + fromActivity + " toActivity = " + toActivity);
        if (fromActivity != null && toActivity != null) {
            SurfaceControl.Transaction t = this.mDisplayContent.getPendingTransaction();
            if (this.mTransitionForTransferStarting != null && this.mTransitionForTransferStarting.getStartTransaction() != null) {
                t = this.mTransitionForTransferStarting.getStartTransaction();
            }
            ActivityRecord task = toActivity;
            if (fromActivity.getTask() != null && fromActivity.getTask() == toActivity.getTask() && fromActivity.isEmbedded()) {
                task = toActivity.getTask();
            }
            if (fromActivity == this.mRealStatusParent) {
                if (!this.mRealReparentToTask && !this.mRealReparentToPairTask && (status = getRealBarFromFakeBarType(0)) != null && status.mToken != null && task.getSurfaceControl() != null) {
                    if (this.mExchangeSurface && this.mFakeStatus.getAnimationLeash() != null) {
                        t.reparent(this.mFakeStatus.getAnimationLeash(), task.getSurfaceControl());
                    } else {
                        status.mToken.mSurfaceAnimator.reparent(t, task.getSurfaceControl());
                    }
                    t.show(status.mToken.getSurfaceControl());
                }
                this.mRealStatusParent = toActivity;
            }
            if (fromActivity == this.mRealGestureParent) {
                if (!this.mRealReparentToTask && !this.mRealReparentToPairTask && (gesture = getRealBarFromFakeBarType(1)) != null && gesture.mToken != null && task.getSurfaceControl() != null) {
                    if (this.mExchangeSurface && this.mFakeGesture.getAnimationLeash() != null) {
                        t.reparent(this.mFakeGesture.getAnimationLeash(), task.getSurfaceControl());
                    } else {
                        gesture.mToken.mSurfaceAnimator.reparent(t, task.getSurfaceControl());
                    }
                    t.show(gesture.mToken.getSurfaceControl());
                }
                this.mRealGestureParent = toActivity;
            }
            if (toActivity == this.mRealStatusParent && task.asTask() != null) {
                this.mRealReparentToPairTask = true;
                VSlog.d(TAG, "transferStartingWindow mRealReparentToPairTask = true");
            }
            if (fromActivity == this.mFakeStatusParent && !this.mFakeReparentToTask && !this.mFakeReparentToPairTask) {
                this.mFakeStatus.reparentTo(toActivity);
                this.mFakeStatusParent = toActivity;
            }
            if (fromActivity == this.mFakeGestureParent && !this.mFakeReparentToTask && !this.mFakeReparentToPairTask) {
                this.mFakeGesture.reparentTo(toActivity);
                this.mFakeGestureParent = toActivity;
            }
            if (this.mActivtityResponsibleForStatus == fromActivity) {
                this.mActivtityResponsibleForStatus = toActivity;
            }
            if (this.mActivtityResponsibleForColor == fromActivity) {
                this.mActivtityResponsibleForColor = toActivity;
            }
            if (this.mActivtityResponsibleForNav == fromActivity) {
                this.mActivtityResponsibleForNav = toActivity;
            }
        }
    }

    public void handleTransitionReady(int transit, Transition transition) {
        ActivityRecord app;
        Intent intent;
        VSlog.d(TAG, "handleTransitionReady mTransitionState = " + this.mTransitionState + " mRemoteAnimState = " + this.mRemoteAnimState + " transit = " + transit);
        this.mHasCapturedWhenStartActivity = false;
        if (transition != null && (transition.getFlags() & 128) != 0) {
            this.mReadyTransition = null;
            this.mRemoteAnimState = 2;
            this.mIsLandscapeGesture = transition.getIsLandscapeGesture();
            String callerPkgName = null;
            if (transition.mLogger.mStartWCT != null) {
                int callingPid = transition.mLogger.mStartWCT.getCallingPid();
                int callingUid = transition.mLogger.mStartWCT.getCallingUid();
                WindowProcessController proc = this.mDisplayContent.mAtmService.mProcessMap.getProcess(callingPid);
                if (proc != null && proc.mUid == callingUid) {
                    callerPkgName = proc.mInfo.packageName;
                }
            }
            VSlog.d(TAG, "callerPkgName = " + callerPkgName);
            if (callerPkgName != null && "com.vivo.smartmultiwindow".equals(callerPkgName)) {
                this.mNeedPreChangeColorForNav = false;
            } else {
                this.mNeedPreChangeColorForNav = true;
            }
            this.mRemoteAnimStart = true;
            this.mOpenAnotherAppInRecents = false;
            this.mOpenAnotherAppForBar = false;
            String targetAppPkg = null;
            if (transition.mLogger.mStartWCT != null) {
                List<WindowContainerTransaction.HierarchyOp> hops = transition.mLogger.mStartWCT.getHierarchyOps();
                int hopSize = hops.size();
                int i = 0;
                while (true) {
                    if (i >= hopSize) {
                        break;
                    }
                    WindowContainerTransaction.HierarchyOp op = (WindowContainerTransaction.HierarchyOp) transition.mLogger.mStartWCT.getHierarchyOps().get(i);
                    if (op.getType() != 7 || (intent = op.getActivityIntent()) == null) {
                        i++;
                    } else {
                        targetAppPkg = intent.getPackage();
                        break;
                    }
                }
            }
            if (targetAppPkg != null) {
                this.mOpeningList.clear();
                this.mClosingList.clear();
                ArraySet<WindowContainer> participants = transition.mParticipants;
                Iterator<WindowContainer> it = participants.iterator();
                while (it.hasNext()) {
                    WindowContainer wc = it.next();
                    if (wc.getDisplayContent() == this.mDisplayContent && wc.getParent() != null) {
                        if (wc.asActivityRecord() != null) {
                            if (!wc.asActivityRecord().isNoDisplayActivity()) {
                                if (targetAppPkg.equals(wc.asActivityRecord().packageName)) {
                                    this.mOpeningList.add(wc.asActivityRecord());
                                } else {
                                    this.mClosingList.add(wc.asActivityRecord());
                                }
                            }
                        } else if (wc.asTask() != null && (app = getTopApp(new ArraySet<>((Collection) wc.asTask().mChildren))) != null) {
                            if (targetAppPkg.equals(wc.asTask().getBasePackageName())) {
                                this.mOpeningList.add(app);
                            } else {
                                this.mClosingList.add(app);
                            }
                        }
                    }
                }
            }
            this.mTopOpeningApp = getTopApp(getActivityRecordList(true));
            this.mTopClosingApp = getTopApp(getActivityRecordList(false));
            this.mBarsFinalShowingIsFake = false;
            notifyRemoteAnimationStart(transition);
            this.mTransitionState = 2;
            return;
        }
        if (this.mTransitionState == 0) {
            transitionStateReadyOrTimeout(transition);
        }
        if ((transition == null && this.mTransitionState == 0) || transition != this.mReadyTransition) {
            getTopApp(getActivityRecordList(true));
            if (transition != null && this.mTransitionForTransferStarting == transition) {
                excuteTransfer(this.mLastTransferFromActivity, this.mLastTransferToActivity);
                this.mTransitionForTransferStarting = null;
                return;
            }
            return;
        }
        this.mReadyTransition = null;
        updateActivityRecordList(transition);
        if (transition == null) {
            Pair<Boolean, Boolean> result = checkClosingApps();
            ((Boolean) result.first).booleanValue();
            if (((Boolean) result.second).booleanValue()) {
                VSlog.d(TAG, "handleTransitionReady, closing app has launcher, wait for recentsAnimation");
                return;
            } else if (this.mRemoteAnimState == 1 && !this.mRemoteAnimStart) {
                VSlog.d(TAG, "handleTransitionReady, closing app is launcher, in recentsAnimation");
                return;
            }
        }
        this.mOpenLandFromLauncherBlank = false;
        this.mWaitingForSideSlideRemote = false;
        ActivityRecord openApp = this.mTopOpeningApp;
        ActivityRecord closeApp = this.mTopClosingApp;
        ActivityRecord closeLauncher = null;
        if (transition != null) {
            openApp = getTopApp(getActivityRecordList(true));
            closeApp = getTopApp(getActivityRecordList(false));
            VSlog.d(TAG, "handleTransitionReady, initial openApp:" + openApp + " closeApp:" + closeApp);
            this.mOpenFromBlank = false;
            ArraySet<WindowContainer> participants2 = transition.mParticipants;
            Iterator<WindowContainer> it2 = participants2.iterator();
            while (it2.hasNext()) {
                WindowContainer wc2 = it2.next();
                if (wc2.asActivityRecord() != null && wc2.getDisplayContent() == this.mDisplayContent && wc2.getParent() != null && !wc2.isVisibleRequested()) {
                    if (wc2.asActivityRecord().isNoDisplayActivity()) {
                        this.mTopClosingApp = wc2.asActivityRecord();
                        closeApp = this.mTopClosingApp;
                        this.mOpenFromBlank = true;
                        VSlog.d(TAG, "handleTransitionReady, blank activity close");
                    } else if (wc2.asActivityRecord().isBBKLauncher()) {
                        closeLauncher = wc2.asActivityRecord();
                        this.mTmpPointForFakeGesture = new Point(this.mFakeGesture.mTmpPoint);
                        VSlog.d(TAG, "handleTransitionReady, launcher close");
                    }
                } else if (wc2.getDisplayContent() == null && wc2.asActivityRecord() != null && wc2.asActivityRecord().isNoDisplayActivity()) {
                    this.mOpenFromBlank = true;
                    VSlog.d(TAG, "handleTransitionReady, blank activity close and remove");
                }
            }
            if (closeApp != null && closeApp.isBBKLauncher() && ActivityInfo.isFixedOrientationPortrait(closeApp.getOverrideOrientation()) && ActivityInfo.isFixedOrientationLandscape(closeApp.getLauncherOverrideOrientation()) && (this.mDisplayContent.getRotation() == 1 || this.mDisplayContent.getRotation() == 3)) {
                VSlog.d(TAG, "handleTransitionReady blank activity close");
                this.mOpenFromBlank = true;
            }
        }
        if (this.mRemoteAnimState == 2 && !this.mOpenAnotherAppInRecents && ((closeApp == this.mRealStatusParent || closeApp == this.mFakeStatusParent || closeApp == null) && openApp != this.mRealStatusParent)) {
            this.mTopClosingApp = this.mRealStatusParent;
            closeApp = this.mTopClosingApp;
            this.mOpenAnotherAppInRecents = true;
            this.mOpenAnotherAppForBar = true;
            VSlog.d(TAG, "handleAppTransitionReady, has task transition in back home recents, should be sideslide or open another app, closing app set to launcher");
        } else if (this.mRemoteAnimState == 1 || (this.mRemoteAnimState == 2 && this.mOpenAnotherAppInRecents)) {
            if (openApp == null || openApp.isBBKLauncher()) {
                VSlog.d(TAG, "handleAppTransitionReady, no open or open launcher in remote recents, skip reparent");
                closeApp = this.mFakeStatusParent;
                openApp = this.mRealStatusParent;
            } else if (openApp != null) {
                this.mTopClosingApp = this.mFakeStatusParent;
                closeApp = this.mTopClosingApp;
                this.mOpenAnotherAppInRecents = true;
                this.mOpenAnotherAppForBar = true;
                if (this.mTmpPointForFakeGesture != null) {
                    this.mFakeGesture.mTmpPoint = this.mTmpPointForFakeGesture;
                }
                VSlog.d(TAG, "handleAppTransitionReady, has task transition in recents, should be open another app, closing app set to launcher");
            }
        } else if ((closeLauncher != null || this.mOpenFromBlank) && (closeApp == null || !QoSConstants.PKG_NAME_GLOBAL_SEARCH.equals(closeApp.packageName))) {
            if (!this.mOpenFromBlank) {
                closeApp = closeLauncher;
                this.mTopClosingApp = closeApp;
                int launcherRotation = closeLauncher.getFixedRotationTransformAppRotation();
                int openAppRotation = openApp != null ? openApp.getWindowConfiguration().getRotation() : -1;
                if (launcherRotation != -1 && openAppRotation != -1 && launcherRotation != openAppRotation && openAppRotation == this.mDisplayContent.getRotation()) {
                    this.mOpenFromBlank = true;
                    VSlog.d(TAG, "handleTransitionReady, open land app with blank activity not participate");
                }
                if (!isAppFull(openApp)) {
                    openApp = null;
                }
            }
        } else {
            if (!isAppFull(closeApp)) {
                closeApp = null;
            }
            if (!isAppFull(openApp) && !QoSConstants.PKG_NAME_GLOBAL_SEARCH.equals(openApp.packageName)) {
                openApp = null;
            }
        }
        if (this.mOldTransitIsTranslucentActivityOpen || this.mOldTransitIsTranslucentActivityClose) {
            openApp = this.mTopOpeningApp;
            closeApp = this.mTopClosingApp;
            this.mOldTransitIsTranslucentActivityOpen = false;
            this.mOldTransitIsTranslucentActivityClose = false;
        }
        this.mTransitionState = 2;
        this.mBarsFinalShowingIsFake = false;
        this.mNeedPreChangeColorForNav = true;
        try {
            notifyBarReparent(openApp, closeApp, transition);
        } catch (Exception e) {
            VSlog.e(TAG, "handleTransitionReady " + e.toString());
            e.printStackTrace();
        }
    }

    public void transitionFinished(Transition transition) {
        VSlog.d(TAG, "transitionFinished " + transition);
        this.mTransitionSet.remove(transition);
        this.mPlayingTransitionSet.remove(transition);
        if (this.mRecentsTransition != null && transition == this.mRecentsTransition) {
            notifyRemoteAnimationFinished(false, 0);
        }
        Iterator<Transition> iterator = this.mTransitionSet.iterator();
        while (iterator.hasNext()) {
            Transition t = iterator.next();
            if (t.isFinished() || t.isAborted()) {
                iterator.remove();
            }
        }
        Iterator<Transition> iterator2 = this.mPlayingTransitionSet.iterator();
        while (iterator2.hasNext()) {
            Transition t2 = iterator2.next();
            if (t2.isFinished() || t2.isAborted()) {
                iterator2.remove();
            }
        }
        if ((this.mPlayingTransition != null && transition != null && this.mPlayingTransition.getSyncId() == transition.getSyncId()) || this.mPlayingTransitionSet.isEmpty()) {
            this.mPlayingTransition = null;
            this.mTransitionState = 0;
            this.mCanSkipCaptureBeforeAnim = false;
            judgeStateIsResetNeeded();
            if (!this.mTransitionSet.isEmpty() && !this.mTransitionSet.contains(this.mLastTransitionCapturedFor) && !this.mHasCapturedWhenStartActivity) {
                Iterator<Transition> it = this.mTransitionSet.iterator();
                while (it.hasNext()) {
                    Transition t3 = it.next();
                    if (AppTransition.isNormalTransit(t3.mType)) {
                        this.mLastTransitionCapturedFor = t3;
                        fillFakeBarsWithContent();
                        return;
                    }
                }
            }
        }
    }

    public void onRotationChanged(SurfaceControl.Transaction transaction, int rotation) {
        VSlog.d(TAG, "onRotationChanged mRemoteAnimState = " + this.mRemoteAnimState);
        this.mHandler.removeCallbacks(this.mRotationTimeout);
        this.mRotationChangeDelayTimes = 0;
        if (this.mBarsFinalShowingIsFake && this.mFakeStatusParent != null && this.mFakeReparentToTask) {
            this.mFakeStatus.updateSurfaceRotation(transaction, this.mFakeStatusParent, rotation);
            this.mFakeGesture.updateSurfaceRotation(transaction, this.mFakeStatusParent, rotation);
        }
        if (this.mDisplayContent.getDisplayPolicy().getSmartIsland() != null && rotation == 0) {
            changeSmartIslandVisibility();
            VSlog.d(TAG, "onRotationChanged show smart island");
        }
        if (this.mRemoteAnimState == 3) {
            this.mRemoteAnimState = 0;
            if (this.mDisplayContent.getVivoTopFixedLaunchingApp() != null && this.mRealStatusParent != null && this.mDisplayContent.getVivoTopFixedLaunchingApp() == this.mRealStatusParent && this.mDisplayContent.mTransitionController.getCollectingTransition() != null) {
                VSlog.d(TAG, "onRotationChanged cancel reset");
            } else {
                judgeStateIsResetNeeded();
            }
        }
    }

    public void notifyRemoteAnimationInitial(ArrayList<Task> visibleTasks, ActivityRecord homeApp, boolean isFromRemote, boolean isLandscapeGesture) {
        ActivityRecord app;
        if (this.mDisplayContent.mTransitionController.isShellTransitionsEnabled()) {
            return;
        }
        VSlog.d(TAG, "notifyRemoteAnimationInitial homeApp=" + homeApp + " isFromRemote=" + isFromRemote + " isLandscapeGesture=" + isLandscapeGesture);
        if (!isStateSuitable()) {
            return;
        }
        clearResetRunnable();
        if (isFromRemote) {
            this.mRemoteAnimState = 1;
            if (this.mTransitionState == 0) {
                fillFakeBarsWithContent();
            }
            if (this.mTopClosingApp == null || !this.mTopClosingApp.isNoDisplayActivity()) {
                this.mTopClosingApp = homeApp;
            }
            this.mOpenFromBlank = this.mTopClosingApp.isNoDisplayActivity();
            this.mIsSideSlideRemote = this.mWaitingForSideSlideRemote;
            this.mWaitingForSideSlideRemote = false;
            this.mNeedPreChangeColorForNav = true;
        } else {
            this.mRemoteAnimState = 2;
            ActivityRecord topActivity = null;
            int taskCount = visibleTasks.size();
            int i = 0;
            while (true) {
                if (i >= taskCount) {
                    break;
                }
                Task task = visibleTasks.get(i);
                if ((task.getConfiguration().windowConfiguration.getWindowingMode() != 1 && task.getConfiguration().windowConfiguration.getWindowingMode() != 6 && task.getConfiguration().windowConfiguration.getWindowingMode() != 86) || (app = getTopApp(new ArraySet<>((Collection) task.mChildren))) == null) {
                    i++;
                } else {
                    topActivity = app;
                    break;
                }
            }
            this.mTopClosingApp = topActivity == homeApp ? null : topActivity;
            this.mTopOpeningApp = homeApp;
            this.mIsLandscapeGesture = isLandscapeGesture;
            String callerPkgName = this.mDisplayContent.mAtmService.getRecentsAnimCallerPkgName();
            VSlog.d(TAG, "callerPkgName = " + callerPkgName);
            if (callerPkgName != null && "com.vivo.smartmultiwindow".equals(callerPkgName)) {
                this.mNeedPreChangeColorForNav = false;
            } else {
                this.mNeedPreChangeColorForNav = true;
            }
        }
        this.mRemoteAnimStart = false;
    }

    public void setRecentsFromRemote(Transition transition, boolean forBackOrHome) {
        VSlog.d(TAG, "setRecentsFromRemote  transition=" + transition + " forBackOrHome=" + forBackOrHome);
        if (this.mPlayingTransitionSet.contains(transition)) {
            this.mRemoteAnimState = forBackOrHome ? 2 : 1;
            this.mRecentsFromRemoteForBackOrHome = forBackOrHome;
            if (forBackOrHome) {
                changeSmartIslandVisibility();
            }
            this.mRemoteAnimStart = true;
            this.mNeedPreChangeColorForNav = true;
            this.mWaitingForSideSlideRemote = false;
            this.mRecentsTransition = transition;
            this.mOpenAnotherAppInRecents = false;
            this.mOpenAnotherAppForBar = false;
        }
    }

    public void notifyRemoteAnimationStart() {
        notifyRemoteAnimationStart(null);
    }

    private void notifyRemoteAnimationStart(Transition transition) {
        VSlog.d(TAG, "notifyRemoteAnimationStart");
        if (this.mRemoteAnimState != 1 && this.mRemoteAnimState != 2) {
            return;
        }
        this.mRemoteAnimStart = true;
        this.mRecentsTransition = transition;
        notifyBarReparent(this.mTopOpeningApp, this.mTopClosingApp, transition);
    }

    public void notifyRemoteAnimationFinished(int reorderMode, int behavMode) {
        boolean isToOrigin = false;
        if ((this.mRemoteAnimState == 2 && reorderMode != 2) || (this.mRemoteAnimState == 1 && reorderMode == 2)) {
            isToOrigin = false;
        } else if ((this.mRemoteAnimState == 2 && reorderMode == 2) || (this.mRemoteAnimState == 1 && reorderMode != 2)) {
            isToOrigin = true;
        }
        notifyRemoteAnimationFinished(isToOrigin, behavMode);
    }

    public void notifyRemoteAnimationFinished(Transition transition, WindowContainerTransaction t) {
        boolean isFromHome = t.getIsRecentsFromHome();
        if ((transition.getFlags() & 128) != 0 || isFromHome) {
            int behavMode = t.getBehavMode();
            boolean toHome = t.isToHome();
            if (this.mOpenAnotherAppInRecents) {
                isFromHome = true;
            }
            notifyRemoteAnimationFinished(isFromHome == toHome, behavMode);
        }
    }

    public void notifyRemoteAnimationFinished(boolean isToOrigin, int behavMode) {
        int rotation;
        VSlog.d(TAG, "notifyRemoteAnimationFinished " + this.mRemoteAnimState + " isToOrigin=" + isToOrigin + " behavMode=" + behavMode);
        this.mRemoteAnimStart = false;
        this.mRecentsTransition = null;
        this.mIsBackToRecents = behavMode == 2;
        this.mIsChangeToFreeForm = behavMode == 3 || behavMode == 5;
        boolean isCircleSearch = behavMode == 7;
        this.mOpenLandFromLauncherBlank = false;
        this.mCanSkipCaptureBeforeAnim = false;
        this.mOpenAnotherAppInRecents = false;
        this.mWaitingForSideSlideRemote = behavMode == 1;
        if (this.mTopOpeningApp != null && this.mTopOpeningApp.isBBKLauncher() && ((ActivityInfo.isFixedOrientationPortrait(this.mTopOpeningApp.getOverrideOrientation()) || this.mTopOpeningApp.isLauncherInRecents()) && ActivityInfo.isFixedOrientationLandscape(this.mTopOpeningApp.getLauncherOverrideOrientation()) && (this.mDisplayContent.getRotation() == 1 || this.mDisplayContent.getRotation() == 3))) {
            VSlog.d(TAG, "notifyRemoteAnimationFinished mIsLandscapeGesture = " + this.mIsLandscapeGesture);
            this.mIsLandscapeGesture = true;
        }
        if (!isToOrigin) {
            this.mBarsFinalShowingIsFake = false;
            if (this.mIsLandscapeGesture && this.mIsBackToRecents) {
                this.mActivtityResponsibleForStatus = null;
                this.mActivtityResponsibleForNav = null;
                this.mActivtityResponsibleForFakeBar = null;
                this.mCancelBarFixedRotationStateWhenLayout = true;
                this.mDisplayContent.getDisplayPolicy().updateSystemBarAttributes();
                this.mDisplayContent.setLayoutNeeded();
            }
            if (this.mTopClosingApp != null && this.mTopOpeningApp != null) {
                int rotation2 = this.mTopOpeningApp.getWindowConfiguration().getRotation();
                if (this.mOpenFromBlank && (rotation2 == 1 || rotation2 == 3)) {
                    VSlog.d(TAG, "notifyRemoteAnimationFinished, open land app from launcher black activity");
                    this.mOpenLandFromLauncherBlank = true;
                }
            }
            if ((!this.mIsLandscapeGesture || !this.mIsBackToRecents) && this.mTopOpeningApp != null && this.mDisplayContent.getRotation() != this.mTopOpeningApp.getWindowConfiguration().getRotation()) {
                this.mRemoteAnimState = 3;
                this.mHandler.removeCallbacks(this.mRotationTimeout);
                this.mHandler.postDelayed(this.mRotationTimeout, 500L);
                VSlog.d(TAG, "notifyRemoteAnimationFinished mRemoteAnimState set to STATE_REMOTE_ANIM_ROTATE");
                return;
            }
        } else if (behavMode == 4) {
            this.mOpenLandFromLauncherBlank = true;
        } else if (behavMode != 1) {
            this.mBarsFinalShowingIsFake = true;
            this.mActivtityResponsibleForFakeBar = this.mActivtityResponsibleForStatus;
            this.mActivtityResponsibleForStatus = this.mFakeStatusParent;
            this.mActivtityResponsibleForColor = this.mFakeStatusParent;
            this.mActivtityResponsibleForNav = this.mFakeGestureParent;
            updateStatusFixedRotationTransform(null);
            updateGestureRotation(null);
            this.mDisplayContent.getDisplayPolicy().updateSystemBarAttributes();
            this.mDisplayContent.setLayoutNeeded();
        } else if (this.mTopOpeningApp != null && ((rotation = this.mTopOpeningApp.getWindowConfiguration().getRotation()) == 1 || rotation == 3)) {
            VSlog.d(TAG, "notifyRemoteAnimationFinished, open land app from side slide");
            this.mOpenLandFromLauncherBlank = true;
        }
        this.mRemoteAnimState = 0;
        if (isCircleSearch) {
            resetFakeBarForType(1, this.mDisplayContent.getPendingTransaction());
        }
        judgeStateIsResetNeeded();
    }

    public void notifyWindowRemoved(WindowState win) {
        VSlog.d(TAG, "notifyWindowRemoved  " + win);
        if (win == getRealBarFromFakeBarType(0) && this.mRealStatusParent != null) {
            resetFakeBarForType(getFakeBarTypeFromRealBarType(win.getAttrs().type));
        } else if (win == getRealBarFromFakeBarType(1) && this.mRealStatusParent != null) {
            resetFakeBarForType(getFakeBarTypeFromRealBarType(win.getAttrs().type));
        }
    }

    public void onTaskRemoved(Task task) {
        VSlog.d(TAG, "onTaskRemoved  " + task);
        if (this.mRealReparentToPairTask && task.isRootTask()) {
            if (this.mRealStatusParent != null && this.mRealStatusParent.getRootTask() == task) {
                resetRealBarForType(0);
            }
            if (this.mRealGestureParent != null && this.mRealGestureParent.getRootTask() == task) {
                resetRealBarForType(1);
            }
        }
        if (this.mFakeReparentToPairTask && task.isRootTask()) {
            if (this.mFakeStatusParent != null && this.mFakeStatusParent.getRootTask() == task) {
                resetFakeBarForType(0, !this.mBarsFinalShowingIsFake);
            }
            if (this.mFakeGestureParent != null && this.mFakeGestureParent.getRootTask() == task) {
                resetFakeBarForType(1, !this.mBarsFinalShowingIsFake);
            }
        }
        if (this.mRealReparentToTask) {
            if (this.mRealStatusParent != null && this.mRealStatusParent.getTask() == task) {
                resetRealBarForType(0);
            }
            if (this.mRealGestureParent != null && this.mRealGestureParent.getTask() == task) {
                resetRealBarForType(1);
            }
        }
        if (this.mFakeReparentToTask) {
            if (this.mFakeStatusParent != null && this.mFakeStatusParent.getTask() == task) {
                resetFakeBarForType(0, !this.mBarsFinalShowingIsFake);
            }
            if (this.mFakeGestureParent != null && this.mFakeGestureParent.getTask() == task) {
                resetFakeBarForType(1, !this.mBarsFinalShowingIsFake);
            }
        }
    }

    public void onTaskPrepareSurfaces(Task task) {
        boolean hasShowingActivity = task.forAllActivities(new Predicate() { // from class: com.android.server.wm.BarAnimController$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return BarAnimController.lambda$onTaskPrepareSurfaces$1((ActivityRecord) obj);
            }
        });
        if (hasShowingActivity) {
            return;
        }
        if (this.mRealReparentToTask || this.mRealReparentToPairTask) {
            if (this.mRealStatusParent != null && this.mRealStatusParent.getTask() == task) {
                resetRealBarForType(0, true);
            }
            if (this.mRealGestureParent != null && this.mRealGestureParent.getTask() == task) {
                resetRealBarForType(1, true);
            }
        }
        if (this.mFakeReparentToTask || this.mFakeReparentToPairTask) {
            if (this.mFakeStatusParent != null && this.mFakeStatusParent.getTask() == task) {
                resetFakeBarForType(0);
            }
            if (this.mFakeGestureParent != null && this.mFakeGestureParent.getTask() == task) {
                resetFakeBarForType(1);
            }
        }
    }

    static /* synthetic */ boolean lambda$onTaskPrepareSurfaces$1(ActivityRecord r) {
        if (r.isSurfaceShowing()) {
            return true;
        }
        return false;
    }

    public void notifyAppRemoved(ActivityRecord token) {
        VSlog.d(TAG, "notifyAppRemoved  " + token);
        if (!this.mRealReparentToTask && !this.mRealReparentToPairTask && token == this.mRealStatusParent) {
            resetRealBarForType(0, true);
        }
        if (!this.mRealReparentToTask && !this.mRealReparentToPairTask && token == this.mRealGestureParent) {
            resetRealBarForType(1, true);
        }
        if (!this.mFakeReparentToTask && !this.mFakeReparentToPairTask && token == this.mFakeStatusParent) {
            resetFakeBarForType(0);
        }
        if (!this.mFakeReparentToTask && !this.mFakeReparentToPairTask && token == this.mFakeGestureParent) {
            resetFakeBarForType(1);
        }
        if (token == this.mTopOpeningApp) {
            this.mTopOpeningApp = null;
        }
        if (token == this.mTopClosingApp) {
            this.mTopClosingApp = null;
        }
    }

    public DisplayFrames getFixedDisplayFrames(WindowContainer win, DisplayFrames displayFrames) {
        WindowState status = getRealBarFromFakeBarType(0, false);
        WindowState gesture = getRealBarFromFakeBarType(1, false);
        DisplayFrames fixed = null;
        if (win == status && this.mActivtityResponsibleForStatus != null) {
            if (this.mActivtityResponsibleForStatus.isFixedRotationTransforming() && this.mActivtityResponsibleForStatus.getFixedRotationTransformAppRotation() != this.mDisplayContent.getRotation()) {
                fixed = this.mActivtityResponsibleForStatus.getFixedRotationTransformDisplayFrames();
            }
            if (this.mRealStatusParent == this.mActivtityResponsibleForStatus && fixed != null && status.mToken.mFixedRotationTransformState == null) {
                updateStatusFixedRotationTransform(this.mRealStatusParent);
            }
        }
        if (win == gesture && this.mActivtityResponsibleForNav != null) {
            if (this.mActivtityResponsibleForNav.isFixedRotationTransforming() && this.mActivtityResponsibleForNav.getFixedRotationTransformAppRotation() != this.mDisplayContent.getRotation()) {
                fixed = this.mActivtityResponsibleForNav.getFixedRotationTransformDisplayFrames();
            }
            if (this.mRealGestureParent == this.mActivtityResponsibleForNav && fixed != null && gesture.mToken.mFixedRotationTransformState == null) {
                updateGestureRotation(this.mRealGestureParent);
            }
        }
        if (fixed != null) {
            VSlog.d(TAG, "getFixedDisplayFrames " + fixed.mUnrestricted + " for " + win);
            return fixed;
        }
        return displayFrames;
    }

    public InsetsState mayFixedState(InsetsState state, int type) {
        InsetsSource statusSource = null;
        InsetsSource gestureSource = null;
        WindowState status = getRealBarFromFakeBarType(0, false);
        if (status != null && ((status.mToken != null && status.mToken.mFixedRotationTransformState != null) || (this.mBarsFinalShowingIsFake && !this.mTmpSavedStatusInsetsFrame.isEmpty()))) {
            InsetsSourceProvider provider = status.getControllableInsetProvider();
            InsetsSource sourceFromProvider = provider != null ? provider.getSource() : null;
            InsetsSource source = null;
            if (sourceFromProvider != null) {
                source = state.peekSource(sourceFromProvider.getId());
            }
            if (source != null) {
                statusSource = new InsetsSource(source);
                if (this.mOverrideFramesForStatus.contains(type)) {
                    statusSource.setFrame(this.mOverrideFramesForStatus.get(type));
                } else {
                    statusSource.setFrame(this.mTmpSavedStatusInsetsFrame);
                }
                statusSource.setVisible(this.mTmpSavedStatusVisible);
            }
        }
        WindowState gesture = getRealBarFromFakeBarType(1, false);
        if (gesture != null && gesture == this.mDisplayContent.getDisplayPolicy().getNavigationBar() && gesture.mToken != null && gesture.mToken.mFixedRotationTransformState != null) {
            InsetsSourceProvider provider2 = gesture.getControllableInsetProvider();
            InsetsSource sourceFromProvider2 = provider2 != null ? provider2.getSource() : null;
            InsetsSource source2 = null;
            if (sourceFromProvider2 != null) {
                source2 = state.peekSource(sourceFromProvider2.getId());
            }
            if (source2 != null) {
                gestureSource = new InsetsSource(source2);
                if (this.mOverrideFramesForGesture.contains(type)) {
                    gestureSource.setFrame(this.mOverrideFramesForGesture.get(type));
                } else {
                    gestureSource.setFrame(this.mTmpSavedGestureInsetsFrame);
                }
                gestureSource.setVisible(this.mTmpSavedGestureVisible);
            }
        }
        if (statusSource != null || gestureSource != null) {
            state = new InsetsState(state);
            if (statusSource != null) {
                state.addSource(statusSource);
            }
            if (gestureSource != null) {
                state.addSource(gestureSource);
            }
        }
        return state;
    }

    public WindowState getWindowContainerForSysControl() {
        ActivityRecord token = this.mActivtityResponsibleForColor;
        WindowState topFocus = getTopFocusableWin(token);
        if (this.DEBUG_COLOR) {
            VSlog.d(TAG, "getWindowContainerForSysControl " + topFocus + " " + this.mActivtityResponsibleForColor);
        }
        return topFocus;
    }

    public WindowState getWindowContainerForStatus(WindowState wc, boolean ignoreBarAnim) {
        WindowState focusedWin;
        ActivityRecord token = this.mActivtityResponsibleForColor;
        if (wc == this.mLastWinForStatus) {
            this.mLastWinForStatus = null;
        }
        if (token == null && this.mLastWinForStatus != null && wc != null && this.mLastWinForStatus.mActivityRecord == wc.mActivityRecord) {
            token = wc.mActivityRecord;
        }
        if (ignoreBarAnim && ((this.mRecentsAnimationStateToAPP && this.mActivtityResponsibleForFakeBar != null && !this.mActivtityResponsibleForFakeBar.isBBKLauncher()) || (this.mRecentsAnimationStateToHome && this.mActivtityResponsibleForFakeBar != null && this.mActivtityResponsibleForFakeBar.isBBKLauncher()))) {
            token = this.mActivtityResponsibleForFakeBar;
        }
        WindowState top = getTopFullWin(token);
        if (top != null) {
            this.mLastWinForStatus = top;
        }
        if (this.mWaitingForSideSlideRemote && (focusedWin = this.mDisplayContent.getDisplayPolicy().mFocusedWindow) != null && this.mTopOpeningApp != null && focusedWin.mActivityRecord == this.mTopOpeningApp) {
            if (this.DEBUG_COLOR) {
                VSlog.d(TAG, "getWindowContainerForStatus " + focusedWin + " as is waiting for side-slide");
            }
            return focusedWin;
        }
        if (this.DEBUG_COLOR) {
            VSlog.d(TAG, "getWindowContainerForStatus " + top + ", default:" + wc + " mActivtityResponsibleForStatus=" + this.mActivtityResponsibleForStatus);
        }
        return top != null ? top : wc;
    }

    public WindowState getWindowContainerForGesture(WindowState wc) {
        if (!this.mNeedPreChangeColorForNav && getRealBarFromFakeBarType(1, false) == null) {
            return wc;
        }
        ActivityRecord token = this.mActivtityResponsibleForNav;
        WindowState gesture = getRealBarFromFakeBarType(1);
        if (gesture == null && ((this.mRecentsAnimationStateToAPP && this.mActivtityResponsibleForFakeBar != null && !this.mActivtityResponsibleForFakeBar.isBBKLauncher()) || (this.mRecentsAnimationStateToHome && this.mActivtityResponsibleForFakeBar != null && this.mActivtityResponsibleForFakeBar.isBBKLauncher()))) {
            token = this.mActivtityResponsibleForFakeBar;
        }
        WindowState top = getTopFullWin(token);
        if (this.DEBUG_COLOR) {
            VSlog.d(TAG, "getWindowContainerForGesture " + top + ", default:" + wc);
        }
        return top != null ? top : wc;
    }

    public WindowState getWindowContainerForNavigation(WindowState wc) {
        ActivityRecord token = this.mActivtityResponsibleForNav;
        if ((this.mRecentsAnimationStateToAPP && this.mActivtityResponsibleForFakeBar != null && !this.mActivtityResponsibleForFakeBar.isBBKLauncher()) || (this.mRecentsAnimationStateToHome && this.mActivtityResponsibleForFakeBar != null && this.mActivtityResponsibleForFakeBar.isBBKLauncher())) {
            token = this.mActivtityResponsibleForFakeBar;
        }
        WindowState top = getTopFullWin(token);
        if (this.DEBUG_COLOR) {
            VSlog.d(TAG, "getWindowContainerForNavigation " + top + ", default:" + wc);
        }
        return top != null ? top : wc;
    }

    public boolean isInBarAnim(WindowContainer wc) {
        WindowState status = getRealBarFromFakeBarType(0);
        WindowState gesture = getRealBarFromFakeBarType(1);
        if ((this.mRealStatusParent == null || (wc != status && (status == null || wc != status.mToken))) && (this.mRealGestureParent == null || (wc != gesture && (gesture == null || wc != gesture.mToken)))) {
            return false;
        }
        return true;
    }

    public boolean shouldChangeDrawState(WindowState win) {
        WindowState status = getRealBarFromFakeBarType(0, false);
        WindowState gesture = getRealBarFromFakeBarType(1, false);
        if (status != win && gesture != win) {
            return true;
        }
        VSlog.d(TAG, "shouldChangeDrawState, return false for " + win);
        return false;
    }

    public RemoteAnimationTarget[] startRemoteAnimationForBars(long durationHint, long statusBarTransitionDelay, Consumer<AnimationAdapter> animationCanceledRunnable, ArrayList<AnimationAdapter> adaptersOut) {
        return startRemoteAnimationForBars(durationHint, statusBarTransitionDelay, animationCanceledRunnable, adaptersOut, this.mDisplayContent.getPendingTransaction());
    }

    private RemoteAnimationTarget[] startRemoteAnimationForBars(long durationHint, long statusBarTransitionDelay, Consumer<AnimationAdapter> animationCanceledRunnable, ArrayList<AnimationAdapter> adaptersOut, SurfaceControl.Transaction t) {
        int i;
        AsyncRotationController controller;
        if (this.mRemoteAnimState == 0 && this.mTransitionState == 0) {
            return null;
        }
        boolean isRecents = this.mRemoteAnimState != 0;
        VSlog.d(TAG, "startRemoteAnimationForBars");
        if (adaptersOut != null && this.mPendingBarAnimTargets != null && this.mPendingBarAnimTargets.size() > 0) {
            VSlog.d(TAG, "startRemoteAnimationForBars re-use old");
            ArrayList<RemoteAnimationTarget> targets = this.mPendingBarAnimTargets;
            if (this.mPendingBarsAnimations != null && this.mPendingBarsAnimations != adaptersOut) {
                adaptersOut.addAll(this.mPendingBarsAnimations);
            }
            if (!isRecents) {
                this.mPendingBarsAnimations.clear();
                this.mPendingBarAnimTargets.clear();
            }
            return (RemoteAnimationTarget[]) targets.toArray(new RemoteAnimationTarget[targets.size()]);
        }
        if (adaptersOut == null && !this.mPendingBarsAnimations.isEmpty()) {
            VSlog.d(TAG, "startRemoteAnimationForBars re-use old");
            if (this.mFakeStatus.mSurfaceAnimator.mLeash != null) {
                t.show(this.mFakeStatus.mSurfaceAnimator.mLeash);
            }
            if (this.mFakeGesture.mSurfaceAnimator.mLeash != null) {
                t.show(this.mFakeGesture.mSurfaceAnimator.mLeash);
            }
            return null;
        }
        ArrayList<RemoteAnimationTarget> targets2 = new ArrayList<>();
        AsyncRotationController controller2 = this.mDisplayContent.getAsyncRotationController();
        WindowState status = getRealBarFromFakeBarType(0, false);
        if (status == null || status.mToken == null || this.mFakeStatus == null) {
            i = 16;
            controller = controller2;
        } else {
            WindowToken statusToken = status.mToken;
            i = 16;
            controller = controller2;
            BarAnimationAdapter barAdapter = new BarAnimationAdapter(statusToken, durationHint, statusBarTransitionDelay, animationCanceledRunnable, false);
            BarAnimationAdapter barAdapterForFake = new BarAnimationAdapter(statusToken, durationHint, statusBarTransitionDelay, animationCanceledRunnable, true);
            statusToken.startAnimation(t, barAdapter, false, 16, this.mOnStatusBarAnimationFinishedCallback);
            if (controller != null && controller.isTargetToken(statusToken)) {
                controller.removeTarget(statusToken);
            }
            this.mFakeStatus.mSurfaceAnimator.startAnimation(t, barAdapterForFake, this.mFakeStatus.mCaptureWhenInvisible, 16);
            if (this.mFakeStatus.mCaptureWhenInvisible && this.mFakeStatus.mSurfaceAnimator.mLeash != null) {
                t.hide(this.mFakeStatus.mSurfaceAnimator.mLeash);
                if (this.mFakeStatusParent != null && this.mFakeStatusParent.isBBKLauncher()) {
                    this.mFakeStatus.show(t, true);
                }
            }
            if (adaptersOut != null) {
                targets2.add(barAdapter.createRemoteAnimationTarget(3));
                targets2.add(barAdapterForFake.createRemoteAnimationTarget(4));
                adaptersOut.add(barAdapter);
                adaptersOut.add(barAdapterForFake);
            } else {
                this.mPendingBarsAnimations.add(barAdapter);
                this.mPendingBarsAnimations.add(barAdapterForFake);
            }
        }
        WindowState gesture = getRealBarFromFakeBarType(1, false);
        if (gesture != null && gesture.mToken != null && this.mFakeGesture != null) {
            WindowToken gestureToken = gesture.mToken;
            BarAnimationAdapter barAdapter2 = new BarAnimationAdapter(gestureToken, durationHint, statusBarTransitionDelay, animationCanceledRunnable, false);
            BarAnimationAdapter barAdapterForFake2 = new BarAnimationAdapter(gestureToken, durationHint, statusBarTransitionDelay, animationCanceledRunnable, true);
            gestureToken.startAnimation(t, barAdapter2, false, 16, this.mOnGestureBarAnimationFinishedCallback);
            if (controller != null && controller.isTargetToken(gestureToken)) {
                controller.removeTarget(gestureToken);
            }
            this.mFakeGesture.mSurfaceAnimator.startAnimation(t, barAdapterForFake2, false, i);
            if (adaptersOut != null) {
                targets2.add(barAdapter2.createRemoteAnimationTarget(5));
                targets2.add(barAdapterForFake2.createRemoteAnimationTarget(6));
                adaptersOut.add(barAdapter2);
                adaptersOut.add(barAdapterForFake2);
            } else {
                this.mPendingBarsAnimations.add(barAdapter2);
                this.mPendingBarsAnimations.add(barAdapterForFake2);
            }
        }
        if (isRecents && adaptersOut != null) {
            this.mPendingBarAnimTargets = targets2;
            this.mPendingBarsAnimations = adaptersOut;
        }
        return (RemoteAnimationTarget[]) targets2.toArray(new RemoteAnimationTarget[targets2.size()]);
    }

    public SurfaceControl getParentSurfaceControlForToken(WindowToken token) {
        WindowState gesture;
        if (token.windowType == 2000) {
            WindowState status = getRealBarFromFakeBarType(0);
            if (status == null || status.mToken != token || this.mRealStatusParent == null) {
                return null;
            }
            if (this.mRealReparentToTask && this.mRealStatusParent.getTask() != null) {
                return this.mRealStatusParent.getTask().getSurfaceControl();
            }
            if (this.mRealReparentToPairTask && this.mRealStatusParent.getRootTask() != null) {
                return this.mRealStatusParent.getRootTask().getSurfaceControl();
            }
            return this.mRealStatusParent.getSurfaceControl();
        }
        if ((token.windowType != 2024 && token.windowType != 2019) || (gesture = getRealBarFromFakeBarType(1)) == null || gesture.mToken != token || this.mRealGestureParent == null) {
            return null;
        }
        if (this.mRealReparentToTask && this.mRealGestureParent.getTask() != null) {
            return this.mRealGestureParent.getTask().getSurfaceControl();
        }
        if (this.mRealReparentToPairTask && this.mRealGestureParent.getRootTask() != null) {
            return this.mRealGestureParent.getRootTask().getSurfaceControl();
        }
        return this.mRealGestureParent.getSurfaceControl();
        return null;
    }

    public void assignLayerForBars(SurfaceControl.Transaction t) {
        TaskDisplayArea defaultTaskDisplayArea = this.mDisplayContent.getDefaultTaskDisplayArea();
        SurfaceControl daSurfaceControl = defaultTaskDisplayArea != null ? defaultTaskDisplayArea.getSurfaceControl() : null;
        SurfaceControl targetSc = null;
        if (this.mExchangeSurface) {
            targetSc = daSurfaceControl;
        }
        VSlog.d(TAG, "assignLayerForBars fakbar targetSc=" + targetSc);
        this.mFakeStatus.setLayer(t, BAR_ANIM_Z_OF_DISPLAY_AREA);
        this.mFakeGesture.setLayer(t, BAR_ANIM_Z_OF_DISPLAY_AREA);
        if (targetSc != null) {
            this.mFakeStatus.assignRelativeLayer(t, targetSc, BAR_ANIM_Z_OF_DISPLAY_AREA);
            this.mFakeGesture.assignRelativeLayer(t, targetSc, BAR_ANIM_Z_OF_DISPLAY_AREA);
        }
        WindowState status = getRealBarFromFakeBarType(0, false);
        WindowState gesture = getRealBarFromFakeBarType(1, false);
        SurfaceControl targetSc2 = null;
        if (this.mRemoteAnimState == 1) {
            targetSc2 = daSurfaceControl;
        }
        VSlog.d(TAG, "assignLayerForBars realbar targetSc=" + targetSc2);
        if (status != null) {
            if (status.mToken.getSurfaceControl() != null) {
                t.setLayer(status.mToken.getSurfaceControl(), BAR_ANIM_Z_OF_DISPLAY_AREA);
            }
            if (status.mToken.getAnimationLeash() != null) {
                t.setLayer(status.mToken.getAnimationLeash(), BAR_ANIM_Z_OF_DISPLAY_AREA);
            }
        }
        if (gesture != null) {
            if (gesture.mToken.getSurfaceControl() != null) {
                t.setLayer(gesture.mToken.getSurfaceControl(), BAR_ANIM_Z_OF_DISPLAY_AREA);
            }
            if (gesture.mToken.getAnimationLeash() != null) {
                t.setLayer(gesture.mToken.getAnimationLeash(), BAR_ANIM_Z_OF_DISPLAY_AREA);
            }
        }
        if (targetSc2 != null) {
            if (status != null) {
                status.mToken.assignRelativeLayer(t, targetSc2, BAR_ANIM_Z_OF_DISPLAY_AREA);
            }
            if (gesture != null) {
                gesture.mToken.assignRelativeLayer(t, targetSc2, BAR_ANIM_Z_OF_DISPLAY_AREA);
            }
        }
    }

    public boolean shouldAssignLayerForWindowContainer(WindowContainer wc) {
        WindowState status;
        WindowState gesture;
        boolean buildingFinishLayers = this.mDisplayContent.mTransitionController.mBuildingFinishLayers;
        if ((this.mRealStatusParent != null || buildingFinishLayers) && (status = getRealBarFromFakeBarType(0)) != null && status.mToken == wc) {
            return false;
        }
        return (this.mRealGestureParent == null && !buildingFinishLayers) || (gesture = getRealBarFromFakeBarType(1)) == null || gesture.mToken != wc;
    }

    public SurfaceControl[] getBarsLayers() {
        ArrayList<SurfaceControl> barsLayers = new ArrayList<>();
        barsLayers.add(this.mFakeStatus.mSurfaceControl);
        barsLayers.add(this.mFakeGesture.mSurfaceControl);
        WindowState status = getRealBarFromFakeBarType(0);
        if (status != null) {
            barsLayers.add(status.mToken.mSurfaceControl);
        }
        WindowState gesture = getRealBarFromFakeBarType(1);
        if (gesture != null) {
            barsLayers.add(gesture.mToken.mSurfaceControl);
        }
        return (SurfaceControl[]) barsLayers.toArray(new SurfaceControl[barsLayers.size()]);
    }

    public void notifyRotationWatcher(IRotationWatcher watcher, int pid) {
        WindowState gesture = this.mDisplayContent.getDisplayPolicy().getBottomGestureBar();
        if (gesture != null) {
            if (gesture.mSession.mPid == pid) {
                this.mGestureRotationWatchers.add(watcher);
            }
        } else {
            WindowProcessController app = this.mDisplayContent.mWmService.mAtmService.mProcessMap.getProcess(pid);
            if (app != null && app.mName != null && app.mName.equals("com.vivo.upslide")) {
                this.mGestureRotationWatchers.add(watcher);
            }
        }
    }

    public void notifyRotationWatcherRemoved(IRotationWatcher watcher) {
        this.mGestureRotationWatchers.remove(watcher);
    }

    public boolean shouldFadeRotationAnimateForBar() {
        if (this.mTransitionState == 0 && this.mRemoteAnimState == 0) {
            int oldTransit = 0;
            updateActivityRecordList(null);
            if (this.mDisplayContent.mTransitionController.isShellTransitionsEnabled()) {
                if (this.mDisplayContent.mTransitionController.isRecentTransitionCollecting() || this.mDisplayContent.mTransitionController.isRecentTransitionPlaying()) {
                    return false;
                }
                Transition transition = this.mDisplayContent.mTransitionController.getCollectingTransition();
                if (transition != null) {
                    oldTransit = getSimplifiedTransitCompatType(transition, this.mOpeningList, this.mClosingList);
                }
            } else {
                if (this.mDisplayContent.mWmService.getRecentsAnimationController() != null) {
                    return false;
                }
                oldTransit = AppTransitionController.getTransitCompatType(this.mDisplayContent.mAppTransition, this.mDisplayContent.mOpeningApps, this.mDisplayContent.mClosingApps, this.mDisplayContent.mChangingContainers, (WindowState) null, (WindowState) null, false);
            }
            if ((this.mRealStatusParent == null || !this.mRealStatusParent.isBBKLauncher() || !this.mIsBackToRecents) && !AppTransition.isTaskTransitOld(oldTransit)) {
                return true;
            }
        }
        return false;
    }

    public boolean isInFakeBarCapture(WindowState wc) {
        if (wc == getRealBarFromFakeBarType(0) && this.mFakeStatus.mInCapture) {
            return true;
        }
        return wc == getRealBarFromFakeBarType(1) && this.mFakeGesture.mInCapture;
    }

    public void updateRecentsAnimInputConsumer(SurfaceControl.Transaction t, SurfaceControl sc, boolean show) {
        WindowState status;
        TaskDisplayArea defaultTaskDisplayArea = this.mDisplayContent.getDefaultTaskDisplayArea();
        if (defaultTaskDisplayArea != null) {
            sc = defaultTaskDisplayArea.getSurfaceControl();
        }
        if (t == null || sc == null) {
            return;
        }
        try {
            if (this.mLastRecentsConusmerShown == show) {
                if (!show) {
                    return;
                }
                if (this.mLastFakeBarConsumeRecents && this.mFakeStatusParent != null && this.mFakeStatusParent.isBBKLauncher()) {
                    return;
                }
                if (!this.mLastFakeBarConsumeRecents && this.mRealStatusParent != null && this.mRealStatusParent.isBBKLauncher()) {
                    return;
                }
            }
            this.mLastRecentsConusmerShown = show;
            assignLayerForBars(t);
            if (show) {
                if (this.mExchangeSurface) {
                    this.mLastFakeBarConsumeRecents = true;
                    return;
                }
                if (this.mFakeStatusParent != null && this.mFakeStatusParent.isBBKLauncher()) {
                    if (!this.mInFillFakeBarsContent) {
                        this.mFakeStatus.assignRelativeLayer(t, sc, Integer.MAX_VALUE);
                        this.mLastFakeBarConsumeRecents = true;
                        return;
                    }
                    return;
                }
                if (this.mRealStatusParent != null && this.mRealStatusParent.isBBKLauncher() && (status = getRealBarFromFakeBarType(0)) != null) {
                    status.mToken.assignRelativeLayer(t, sc, Integer.MAX_VALUE);
                    this.mLastFakeBarConsumeRecents = false;
                }
            }
        } catch (Exception e) {
            VSlog.w(TAG, e.toString());
        }
    }

    public void beginLayoutLw() {
        if (this.mCancelBarFixedRotationStateWhenLayout) {
            this.mCancelBarFixedRotationStateWhenLayout = false;
            updateStatusFixedRotationTransform(null);
            updateGestureRotation(null);
        }
    }

    private void updateActivityRecordList(Transition transition) {
        if (this.mDisplayContent.mTransitionController.isShellTransitionsEnabled()) {
            if (transition == null) {
                transition = this.mDisplayContent.mTransitionController.getCollectingTransition();
            }
            if (transition != null) {
                VSlog.d(TAG, "updateActivityRecordList");
                this.mOpeningList.clear();
                this.mClosingList.clear();
                ArraySet<WindowContainer> participants = transition.mParticipants;
                Iterator<WindowContainer> it = participants.iterator();
                while (it.hasNext()) {
                    WindowContainer wc = it.next();
                    if (wc.getDisplayContent() == this.mDisplayContent && wc.getParent() != null) {
                        int originWindowMode = ((Transition.ChangeInfo) transition.mChanges.get(wc)).mWindowingMode;
                        if (originWindowMode != 6) {
                            ActivityRecord ar = null;
                            if (wc.asActivityRecord() != null) {
                                ar = wc.asActivityRecord();
                            } else if (wc.asTask() != null) {
                                ar = wc.asTask().getTopNonFinishingActivity();
                            }
                            if (ar != null) {
                                if (ar.isVisibleRequested()) {
                                    this.mOpeningList.add(ar);
                                } else {
                                    this.mClosingList.add(ar);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private ArraySet<ActivityRecord> getActivityRecordList(boolean opening) {
        if (this.mDisplayContent.mTransitionController.isShellTransitionsEnabled()) {
            return opening ? this.mOpeningList : this.mClosingList;
        }
        DisplayContent displayContent = this.mDisplayContent;
        return opening ? displayContent.mOpeningApps : displayContent.mClosingApps;
    }

    private int getSimplifiedTransitCompatType(Transition transition, ArraySet<ActivityRecord> openingApps, ArraySet<ActivityRecord> closingApps) {
        if (!AppTransition.isNormalTransit(transition.mType) && transition.mType != 6) {
            return 0;
        }
        VSlog.d(TAG, "getSimplifiedTransitCompatType:");
        Iterator<ActivityRecord> it = openingApps.iterator();
        while (it.hasNext()) {
            ActivityRecord ar = it.next();
            VSlog.d(TAG, "  opening:" + ar);
        }
        Iterator<ActivityRecord> it2 = closingApps.iterator();
        while (it2.hasNext()) {
            ActivityRecord ar2 = it2.next();
            VSlog.d(TAG, "  closing:" + ar2);
        }
        ActivityRecord topOpeningApp = AppTransitionController.getTopApp(openingApps, false);
        ActivityRecord topClosingApp = AppTransitionController.getTopApp(closingApps, true);
        if (topOpeningApp != null && topOpeningApp.getActivityType() == 5) {
            return 31;
        }
        if (topClosingApp != null && topClosingApp.getActivityType() == 5) {
            return 32;
        }
        int flags = transition.getFlags();
        int transitType = transition.mType;
        if ((flags & 16) != 0) {
            return 26;
        }
        boolean allOpeningVisible = true;
        boolean allTranslucentOpeningApps = !openingApps.isEmpty();
        for (int i = openingApps.size() - 1; i >= 0; i--) {
            ActivityRecord activity = openingApps.valueAt(i);
            if (!activity.isVisible()) {
                allOpeningVisible = false;
                if (activity.fillsParent()) {
                    allTranslucentOpeningApps = false;
                }
            }
        }
        boolean allTranslucentClosingApps = !closingApps.isEmpty();
        int i2 = closingApps.size() - 1;
        while (true) {
            if (i2 < 0) {
                break;
            }
            if (closingApps.valueAt(i2).fillsParent()) {
                allTranslucentClosingApps = false;
                break;
            }
            i2--;
        }
        if (allTranslucentClosingApps && allOpeningVisible) {
            return 25;
        }
        if (allTranslucentOpeningApps && closingApps.isEmpty()) {
            return 24;
        }
        Task openTask = null;
        Task closeTask = null;
        Iterator<ActivityRecord> it3 = openingApps.iterator();
        while (it3.hasNext()) {
            ActivityRecord ar3 = it3.next();
            openTask = ar3.getTask();
            if (openTask != null) {
                break;
            }
        }
        Iterator<ActivityRecord> it4 = closingApps.iterator();
        while (it4.hasNext()) {
            ActivityRecord ar4 = it4.next();
            closeTask = ar4.getTask();
            if (closeTask != null) {
                break;
            }
        }
        VSlog.d(TAG, "  openTask=" + openTask + " closeTask=" + closeTask);
        if (openTask != null && closeTask != null && openTask == closeTask) {
            return 0;
        }
        if ((transitType == 6 || transitType == 3) && openTask != null) {
            if (topOpeningApp != null && topOpeningApp.isActivityTypeHome()) {
                return 11;
            }
            return 10;
        }
        if (transitType != 4 || closeTask == null) {
            return (transitType != 1 || openTask == null) ? (transitType != 2 || closeTask == null) ? 0 : 9 : (flags & 32) != 0 ? 16 : 8;
        }
        return 11;
    }

    private Pair<Boolean, Boolean> checkClosingApps() {
        boolean closingHasLauncher = false;
        boolean closingHasSearch = false;
        Iterator<ActivityRecord> it = getActivityRecordList(false).iterator();
        while (it.hasNext()) {
            ActivityRecord record = it.next();
            if (record != null && record.isBBKLauncher()) {
                if (record.getRemoteAnimationDefinition() != null) {
                    closingHasLauncher = true;
                }
            } else if (record != null && "com.vivo.globalsearch/.SearchActivity".equals(record.shortComponentName)) {
                closingHasSearch = true;
            }
        }
        if (!closingHasLauncher || closingHasSearch) {
            return Pair.create(Boolean.valueOf(closingHasLauncher), false);
        }
        return Pair.create(Boolean.valueOf(closingHasLauncher), true);
    }

    private boolean isAppFull(ActivityRecord topApp) {
        Task task = null;
        if (topApp != null) {
            if (topApp.getConfiguration().windowConfiguration.getWindowingMode() == 6 && topApp.getRootTask() != null) {
                task = topApp.getRootTask();
            } else {
                task = topApp.getTask();
            }
        }
        if (task == null) {
            return true;
        }
        boolean result = task.forAllActivities(new Predicate() { // from class: com.android.server.wm.BarAnimController$$ExternalSyntheticLambda4
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return BarAnimController.lambda$isAppFull$2((ActivityRecord) obj);
            }
        });
        return result;
    }

    static /* synthetic */ boolean lambda$isAppFull$2(ActivityRecord r) {
        if (r != null) {
            if ((r.fillsParent() || "com.tencent.mm/.plugin.voip.ui.VideoActivity".equals(r.mActivityComponent.flattenToShortString())) && r.isVisible()) {
                return true;
            }
            return false;
        }
        return false;
    }

    /* JADX WARN: Removed duplicated region for block: B:40:0x00a3  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private com.android.server.wm.ActivityRecord getTopApp(android.util.ArraySet<? extends com.android.server.wm.WindowContainer> r8) {
        /*
            r7 = this;
            r0 = -2147483648(0xffffffff80000000, float:-0.0)
            r1 = 0
            int r2 = r8.size()
            r3 = 1
            int r2 = r2 - r3
        L9:
            if (r2 < 0) goto Laf
            java.lang.Object r4 = r8.valueAt(r2)
            com.android.server.wm.WindowContainer r4 = (com.android.server.wm.WindowContainer) r4
            com.android.server.wm.ActivityRecord r4 = com.android.server.wm.AppTransitionController.getAppFromContainer(r4)
            if (r4 == 0) goto Lab
            boolean r5 = r4.mIsExiting
            if (r5 == 0) goto L1d
            goto Lab
        L1d:
            boolean r5 = r4.isNoDisplayActivity()
            if (r5 == 0) goto L25
            goto Lab
        L25:
            android.content.ComponentName r5 = r4.mActivityComponent
            java.lang.String r5 = r5.flattenToShortString()
            java.lang.String r6 = "com.tencent.mm/.plugin.finder.ui.FinderHomeAffinityUI"
            boolean r5 = r6.equals(r5)
            if (r5 == 0) goto L35
            goto Lab
        L35:
            android.content.res.Configuration r5 = r4.getConfiguration()
            android.app.WindowConfiguration r5 = r5.windowConfiguration
            int r5 = r5.getWindowingMode()
            if (r5 == r3) goto L8c
            android.content.res.Configuration r5 = r4.getConfiguration()
            android.app.WindowConfiguration r5 = r5.windowConfiguration
            int r5 = r5.getWindowingMode()
            boolean r5 = android.app.WindowConfiguration.isVivoMagicWindowingMode(r5)
            if (r5 == 0) goto L67
            int r5 = r4.getDisplayId()
            com.android.server.wm.VivoMultiLandsWindowService r5 = com.android.server.wm.VivoMultiLandsWindowService.getInstance(r5)
            if (r5 == 0) goto Lab
            android.graphics.Rect r6 = r4.getRequestedOverrideBounds()
            int r6 = r5.getBoundsPosition(r4, r6)
            if (r6 == r3) goto L66
            goto Lab
        L66:
            goto La3
        L67:
            android.content.res.Configuration r5 = r4.getConfiguration()
            android.app.WindowConfiguration r5 = r5.windowConfiguration
            int r5 = r5.getWindowingMode()
            r6 = 6
            if (r5 != r6) goto Lab
            com.android.server.wm.Task r5 = r4.getTask()
            if (r5 == 0) goto La3
            com.android.server.wm.Task r5 = r4.getTask()
            android.graphics.Rect r5 = r5.getBounds()
            int r6 = r5.top
            if (r6 != 0) goto Lab
            int r6 = r5.left
            if (r6 == 0) goto L8b
            goto Lab
        L8b:
            goto La3
        L8c:
            com.android.server.wm.WindowContainer r5 = r4.getParent()
            if (r5 == 0) goto La3
            com.android.server.wm.WindowContainer r5 = r4.getParent()
            android.content.res.Configuration r5 = r5.getConfiguration()
            android.app.WindowConfiguration r5 = r5.windowConfiguration
            int r5 = r5.getWindowingMode()
            if (r5 == r3) goto La3
            goto Lab
        La3:
            int r5 = r4.getPrefixOrderIndex()
            if (r5 <= r0) goto Lab
            r0 = r5
            r1 = r4
        Lab:
            int r2 = r2 + (-1)
            goto L9
        Laf:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.BarAnimController.getTopApp(android.util.ArraySet):com.android.server.wm.ActivityRecord");
    }

    /* JADX WARN: Removed duplicated region for block: B:213:0x048f  */
    /* JADX WARN: Removed duplicated region for block: B:244:0x0577  */
    /* JADX WARN: Removed duplicated region for block: B:251:0x05a4  */
    /* JADX WARN: Removed duplicated region for block: B:256:0x05af  */
    /* JADX WARN: Removed duplicated region for block: B:258:0x05bf  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void notifyBarReparent(com.android.server.wm.ActivityRecord r26, com.android.server.wm.ActivityRecord r27, com.android.server.wm.Transition r28) {
        /*
            Method dump skipped, instructions count: 1509
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.BarAnimController.notifyBarReparent(com.android.server.wm.ActivityRecord, com.android.server.wm.ActivityRecord, com.android.server.wm.Transition):void");
    }

    private TransitionInfo.Change createChange(int flag, SurfaceControl sc, WindowContainer parent) {
        TransitionInfo.Change change = new TransitionInfo.Change((WindowContainerToken) null, sc);
        change.setMode(6);
        change.setDisplayId(0, 0);
        WindowContainer.RemoteToken remoteToken = parent.mRemoteToken;
        if (parent.mRemoteToken == null) {
            remoteToken = new WindowContainer.RemoteToken(parent);
        }
        change.setParent(remoteToken.toWindowContainerToken());
        change.setFlags(flag);
        boolean isParentOnHome = false;
        String parentPackage = null;
        if (parent.asActivityRecord() != null) {
            parentPackage = parent.asActivityRecord().packageName;
        } else if (parent.asTask() != null) {
            parentPackage = parent.asTask().getBasePackageName();
        }
        if (parentPackage != null) {
            isParentOnHome = "com.bbk.launcher2".equals(parentPackage) || "com.android.launcher3".equals(parentPackage);
            if ((83886080 & flag) != 0) {
                this.mIsFakeOnHome = isParentOnHome;
            }
        }
        change.setIsOnHome(isParentOnHome);
        return change;
    }

    private WindowState getTopFullWin(ActivityRecord app) {
        if (app != null) {
            WindowList<WindowState> children = app.mChildren;
            for (int i = children.size() - 1; i >= 0; i--) {
                WindowState child = (WindowState) children.get(i);
                if (this.DEBUG_COLOR) {
                    VSlog.d(TAG, "getTopFullWin " + child + " " + child.getAttrs().isFullscreen() + " " + (!child.mAnimatingExit));
                }
                if ((child.getAttrs().isFullscreen() || child.isDimming()) && !child.isFullyTransparent() && !child.mAnimatingExit && (child.getAttrs().type != 3 || !(child.mStartingData instanceof SnapshotStartingData))) {
                    return child;
                }
            }
            return null;
        }
        return null;
    }

    private WindowState getTopFocusableWin(ActivityRecord app) {
        if (app != null) {
            WindowList<WindowState> children = app.mChildren;
            for (int i = children.size() - 1; i >= 0; i--) {
                WindowState child = (WindowState) children.get(i);
                if (child.canReceiveKeys()) {
                    return child;
                }
            }
            return null;
        }
        return null;
    }

    public void notifyTokenFixedRotationStateChanged(WindowToken token, boolean isFixedRotation) {
        notifyTokenFixedRotationStateChanged(token, isFixedRotation, false);
    }

    public void notifyTokenFixedRotationStateChanged(WindowToken token, boolean isFixedRotation, boolean transitionFinished) {
        WindowState statusBar = getRealBarFromFakeBarType(0);
        if (token == null || statusBar == null || statusBar.mToken != token) {
            return;
        }
        int rotation = -1;
        WindowToken.FixedRotationTransformState state = token.mFixedRotationTransformState;
        if (isFixedRotation && state != null) {
            rotation = state.mDisplayInfo.rotation;
        }
        if (!isFixedRotation && !transitionFinished) {
            rotation = statusBar.getWindowConfiguration().getRotation();
        }
        boolean isFixedRotation2 = isFixedRotation || !transitionFinished;
        try {
            IStatusBarService statusBarService = this.mDisplayContent.mWmService.mPolicy.getStatusBarService();
            if (statusBarService != null && this.mRealStatusParent != null) {
                statusBarService.notifyFixedRotationWithBounds(isFixedRotation2, rotation, this.mRealStatusParent.getConfiguration().windowConfiguration.getMaxBounds());
                VSlog.d(TAG, "notifyFixedRotation to statusbar isFixedRotation=" + isFixedRotation2 + " rotation=" + rotation + " maxBounds=" + this.mRealStatusParent.getConfiguration().windowConfiguration.getMaxBounds());
            }
        } catch (RemoteException e) {
        }
    }

    private void updateStatusFixedRotationTransform(ActivityRecord parent) {
        WindowToken.FixedRotationTransformState state = parent == null ? null : parent.mFixedRotationTransformState;
        WindowState status = getRealBarFromFakeBarType(0);
        if (status != null) {
            WindowToken.FixedRotationTransformState lastFixedTransform = status.mToken.mFixedRotationTransformState;
            status.mToken.mFixedRotationTransformState = null;
            if (state == null || parent.getFixedRotationTransformAppRotation() == this.mDisplayContent.getRotation()) {
                VSlog.d(TAG, "updateStatusFixedRotationTransform cancel");
                boolean transitionFinished = false;
                if (this.mPlayingTransition == null) {
                    transitionFinished = true;
                }
                notifyTokenFixedRotationStateChanged(status.mToken, false, transitionFinished);
                if (lastFixedTransform != null) {
                    lastFixedTransform.disassociate(status.mToken);
                }
                status.mToken.cancelFixedRotationTransform();
                if (!this.mBarsFinalShowingIsFake) {
                    this.mTmpSavedStatusInsetsFrame.setEmpty();
                    return;
                }
                return;
            }
            VSlog.d(TAG, "updateStatusFixedRotationTransform rotation = " + state.mDisplayInfo.rotation);
            if (status.mToken.mFixedRotationTransformState == null) {
                InsetsSourceProvider provider = status.getControllableInsetProvider();
                InsetsSource source = provider != null ? provider.getSource() : null;
                if (source != null) {
                    this.mTmpSavedStatusInsetsFrame.set(source.getFrame());
                    SparseArray<Rect> of = provider.mOverrideFrames;
                    for (int i = 0; i < of.size(); i++) {
                        this.mOverrideFramesForStatus.put(of.keyAt(i), new Rect(of.valueAt(i)));
                    }
                    this.mTmpSavedStatusVisible = source.isVisible();
                    if (parent == this.mRealStatusParent && this.mRealStatusParent.isBBKLauncher() && this.mFakeStatusParent != null && getTopFullWin(this.mFakeStatusParent) != null && this.mBarsFinalShowingIsFake) {
                        this.mTmpSavedStatusVisible = getTopFullWin(this.mFakeStatusParent).isRequestedVisible(source.getType());
                    }
                } else {
                    this.mTmpSavedStatusInsetsFrame.setEmpty();
                    this.mOverrideFramesForStatus.clear();
                    this.mTmpSavedStatusVisible = true;
                }
            }
            status.mToken.linkFixedRotationTransform(parent);
        }
    }

    private void updateGestureRotation(ActivityRecord parent) {
        WindowToken.FixedRotationTransformState state = parent == null ? null : parent.mFixedRotationTransformState;
        WindowState gesture = getRealBarFromFakeBarType(1);
        if (gesture == null) {
            return;
        }
        WindowToken.FixedRotationTransformState lastFixedTransform = gesture.mToken.mFixedRotationTransformState;
        gesture.mToken.mFixedRotationTransformState = null;
        if (gesture != this.mDisplayContent.getDisplayPolicy().getNavigationBar()) {
            if (!this.mGestureRotationWatchers.isEmpty()) {
                int rotation = state != null ? state.mDisplayInfo.rotation : this.mDisplayContent.getRotation();
                if ((state != null && rotation != this.mDisplayContent.getRotation()) || (this.mGestureLastFixedRotation != -1 && rotation != this.mGestureLastFixedRotation)) {
                    try {
                        Iterator<IRotationWatcher> it = this.mGestureRotationWatchers.iterator();
                        while (it.hasNext()) {
                            IRotationWatcher watcher = it.next();
                            watcher.onRotationChanged(rotation);
                            VSlog.d(TAG, "updateGestureRotation to " + rotation + " " + watcher);
                        }
                    } catch (Exception e) {
                    }
                }
                this.mGestureLastFixedRotation = state != null ? rotation : -1;
            }
            if (state == null || parent.getFixedRotationTransformAppRotation() == this.mDisplayContent.getRotation()) {
                VSlog.d(TAG, "updateGestureRotation cancel");
                if (lastFixedTransform != null) {
                    lastFixedTransform.disassociate(gesture.mToken);
                }
                gesture.mToken.cancelFixedRotationTransform();
                return;
            }
            gesture.mToken.linkFixedRotationTransform(parent);
            return;
        }
        if (state == null || parent.getFixedRotationTransformAppRotation() == this.mDisplayContent.getRotation()) {
            VSlog.d(TAG, "updateGestureRotation cancel");
            if (lastFixedTransform != null) {
                lastFixedTransform.disassociate(gesture.mToken);
            }
            gesture.mToken.cancelFixedRotationTransform();
            return;
        }
        VSlog.d(TAG, "updateGestureRotation rotation = " + state.mDisplayInfo.rotation);
        if (gesture.mToken.mFixedRotationTransformState == null) {
            InsetsSourceProvider provider = gesture.getControllableInsetProvider();
            InsetsSource source = provider != null ? provider.getSource() : null;
            if (source != null) {
                this.mTmpSavedGestureInsetsFrame.set(source.getFrame());
                SparseArray<Rect> of = provider.mOverrideFrames;
                for (int i = 0; i < of.size(); i++) {
                    this.mOverrideFramesForGesture.put(of.keyAt(i), new Rect(of.valueAt(i)));
                }
                this.mTmpSavedGestureVisible = source.isVisible();
            } else {
                this.mTmpSavedGestureInsetsFrame.setEmpty();
                this.mOverrideFramesForGesture.clear();
                this.mTmpSavedGestureVisible = true;
            }
        }
        gesture.mToken.linkFixedRotationTransform(parent);
    }

    private void clearResetRunnable() {
        this.mDisplayContent.mWmService.getHandler().removeCallbacks(this.mResetRunnable);
    }

    private void judgeStateIsResetNeeded() {
        if (this.mDisplayContent.mTransitionController.isInRotationChangingTransition()) {
            VSlog.d(TAG, "judgeStateIsResetNeeded. cancel reset because now is in rotation");
            return;
        }
        Transition transition = this.mDisplayContent.mTransitionController.getCollectingTransition();
        if (transition != null && (transition.mType == 10 || transition.mType == 1500)) {
            VSlog.d(TAG, "cancel judgeStateIsResetNeeded because of pip or freeform");
            return;
        }
        if (this.mTransitionState == 0 && this.mRemoteAnimState == 0) {
            clearResetRunnable();
            if (!this.mWaitingForSideSlideRemote && !this.mIsBackToRecents && !this.mOpenLandFromLauncherBlank && !this.mIsChangeToFreeForm && !this.mExchangeSurface) {
                removeRemoteAnimations();
            }
            this.mDisplayContent.mWmService.getHandler().postDelayed(this.mResetRunnable, this.mOpenLandFromLauncherBlank ? 800L : 500L);
        }
    }

    private void removeRemoteAnimations() {
        for (int i = this.mPendingBarsAnimations.size() - 1; i >= 0; i--) {
            BarAnimationAdapter adapter = (BarAnimationAdapter) this.mPendingBarsAnimations.get(i);
            if (adapter == null) {
                return;
            }
            VSlog.d(TAG, "removeBarsAnimation for type=" + adapter.getToken().windowType);
            adapter.getLeashFinishedCallback().onAnimationFinished(adapter.getLastAnimationType(), adapter);
            this.mPendingBarsAnimations.remove(adapter);
        }
        this.mPendingBarAnimTargets = null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: reset, reason: merged with bridge method [inline-methods] */
    public void lambda$new$3() {
        reset(false);
    }

    private void reset(boolean ignoreState) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mDisplayContent.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (this.mTransitionState == 0 && this.mRemoteAnimState == 0) {
                    VSlog.d(TAG, "reset");
                    removeRemoteAnimations();
                    resetRealBars(this.mDisplayContent.getPendingTransaction());
                    resetFakeBars(this.mDisplayContent.getPendingTransaction());
                    this.mTopOpeningApp = null;
                    this.mTopClosingApp = null;
                    this.mBarsFinalShowingIsFake = false;
                    this.mActivtityResponsibleForStatus = null;
                    this.mActivtityResponsibleForColor = null;
                    this.mActivtityResponsibleForNav = null;
                    this.mActivtityResponsibleForFakeBar = null;
                    this.mRecentsAnimationStateToAPP = false;
                    this.mRecentsAnimationStateToHome = false;
                    this.mRecentsFromRemoteForBackOrHome = false;
                    this.mOpenAnotherAppForBar = false;
                    this.mLastTransitionCapturedFor = null;
                    this.mHasCaptureReady = false;
                    this.mExchangeSurface = false;
                    this.mDisplayContent.mWmService.requestTraversal();
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private void resetFakeBars(SurfaceControl.Transaction t) {
        VSlog.d(TAG, "resetFakeBars ");
        resetFakeBarForType(0, t);
        resetFakeBarForType(1, t);
    }

    private void resetRealBars(SurfaceControl.Transaction t) {
        VSlog.d(TAG, "resetRealBars ");
        resetRealBarForType(0, t);
        resetRealBarForType(1, t);
    }

    private void resetRealBarForType(int type) {
        resetRealBarForType(type, false);
    }

    private void resetRealBarForType(int type, boolean hideIfHasAppParent) {
        resetRealBarForType(type, null, hideIfHasAppParent);
    }

    private void resetRealBarForType(int type, SurfaceControl.Transaction t) {
        resetRealBarForType(type, t, false);
    }

    private void resetRealBarForType(int type, SurfaceControl.Transaction t, boolean hideIfHasAppParent) {
        VSlog.d(TAG, "resetRealBarForType " + getFakeBarNameFromType(type));
        if (t == null) {
            t = this.mDisplayContent.getPendingTransaction();
        }
        switch (type) {
            case 0:
                WindowState status = getRealBarFromFakeBarType(0);
                updateStatusFixedRotationTransform(null);
                if (status != null) {
                    if (!hideIfHasAppParent) {
                        t.show(status.mToken.getSurfaceControl());
                        if (this.mDisplayContent.getDisplayPolicy().getSmartIsland() != null) {
                            t.show(this.mDisplayContent.getDisplayPolicy().getSmartIsland().mToken.getSurfaceControl());
                            VSlog.d(TAG, "resetRealBarForType show smart island");
                        }
                    }
                    WindowContainer originParent = status.mToken.getParent();
                    if (this.mRealStatusParent != null) {
                        this.mRealStatusParent = null;
                        if (originParent != null) {
                            status.mToken.mSurfaceAnimator.reparent(t, originParent.mSurfaceControl);
                            if (status.mToken.getSyncTransaction() != t) {
                                status.mToken.mSurfaceAnimator.reparent(status.mToken.getSyncTransaction(), originParent.mSurfaceControl);
                            }
                        }
                        if (hideIfHasAppParent) {
                            t.hide(status.mToken.getSurfaceControl());
                        }
                    }
                    if (originParent != null) {
                        status.mToken.mNeedAssignLayerForBar = true;
                        originParent.assignChildLayers();
                        status.mToken.mNeedAssignLayerForBar = false;
                    }
                }
                this.mRealStatusParent = null;
                break;
            case 1:
                WindowState gesture = getRealBarFromFakeBarType(1);
                updateGestureRotation(null);
                if (gesture != null) {
                    if (!hideIfHasAppParent) {
                        t.show(gesture.mToken.getSurfaceControl());
                    }
                    WindowContainer originParent2 = gesture.mToken.getParent();
                    if (this.mRealGestureParent != null) {
                        this.mRealGestureParent = null;
                        if (originParent2 != null) {
                            gesture.mToken.mSurfaceAnimator.reparent(t, originParent2.mSurfaceControl);
                            if (gesture.mToken.getSyncTransaction() != t) {
                                gesture.mToken.mSurfaceAnimator.reparent(gesture.mToken.getSyncTransaction(), originParent2.mSurfaceControl);
                            }
                        }
                        if (hideIfHasAppParent) {
                            t.hide(gesture.mToken.getSurfaceControl());
                        }
                    }
                    if (originParent2 != null) {
                        gesture.mToken.mNeedAssignLayerForBar = true;
                        originParent2.assignChildLayers();
                        gesture.mToken.mNeedAssignLayerForBar = false;
                    }
                }
                this.mRealGestureParent = null;
                this.mTmpPointForFakeGesture = null;
                break;
        }
    }

    private void resetFakeBarForType(int type) {
        resetFakeBarForType(type, true);
    }

    private void resetFakeBarForType(int type, boolean hide) {
        resetFakeBarForType(type, null, hide);
    }

    private void resetFakeBarForType(int type, SurfaceControl.Transaction t) {
        resetFakeBarForType(type, t, true);
    }

    private void resetFakeBarForType(int type, SurfaceControl.Transaction t, boolean hide) {
        VSlog.d(TAG, "resetFakeBarForType " + getFakeBarNameFromType(type));
        if (t == null) {
            t = this.mDisplayContent.getPendingTransaction();
        }
        switch (type) {
            case 0:
                if (hide) {
                    this.mFakeStatus.hide(t);
                }
                if (this.mFakeStatusParent != null) {
                    this.mFakeStatus.reparentBack();
                }
                this.mFakeStatusParent = null;
                break;
            case 1:
                if (hide) {
                    this.mFakeGesture.hide(t);
                }
                if (this.mFakeGestureParent != null) {
                    this.mFakeGesture.reparentBack();
                }
                this.mFakeGestureParent = null;
                break;
        }
    }

    private void fillFakeBarsWithContent() {
        if (this.mBarsFinalShowingIsFake || (this.mFakeStatusParent != null && this.mFakeStatusParent.isBBKLauncher())) {
            this.mFakeStatus.mCaptureWhenInvisible = !this.mFakeStatus.isShown();
            this.mHasCaptureReady = true;
            return;
        }
        if (this.mHandlerForCapture.getLooper().getQueue().isPolling()) {
            long currentTime = SystemClock.elapsedRealtime();
            if (this.mCanSkipCaptureBeforeAnim && this.mHasCaptureReady && this.mLastCaptureTime != -1 && currentTime - this.mLastCaptureTime < 160 && this.mRemoteAnimState != 2 && this.mRemoteAnimState != 1 && this.mTransitionState != 2) {
                VSlog.d(TAG, "fillFakeBarsWithContent skip capture as last capture time is in 100ms with animation has not been started");
                return;
            }
            this.mHasCaptureReady = false;
            this.mInFillFakeBarsContent = true;
            this.mLastTimeNotReady = false;
            this.mFakeStatus.preCapture();
            this.mFakeGesture.preCapture();
            this.mCanSkipCaptureBeforeAnim = true;
            this.mLastCaptureTime = currentTime;
            this.mHandlerForCapture.post(this.mCaptureRunnable);
            this.mHandler.removeCallbacks(this.mCaptureTimeout);
            this.mHandler.postDelayed(this.mCaptureTimeout, TIME_OUT_FOR_CAPTURE);
        }
        VSlog.d(TAG, "fillFakeBarsWithContent");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$4() {
        VSlog.d(TAG, "mCaptureRunnable run");
        Trace.traceBegin(64L, "BarAnimController.mCaptureRunnable");
        this.mFakeStatus.capture();
        this.mFakeGesture.capture();
        this.mHasCaptureReady = true;
        this.mHandler.removeCallbacks(this.mCaptureTimeout);
        VSlog.d(TAG, "mCaptureRunnable done");
        WindowManagerGlobalLock windowManagerGlobalLock = this.mDisplayContent.mWmService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mInFillFakeBarsContent = false;
                this.mFakeStatus.onCaptureDone();
                this.mFakeGesture.onCaptureDone();
                this.mDisplayContent.mWmService.requestTraversal();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        Trace.traceEnd(64L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getFakeBarTypeFromRealBarType(int type) {
        switch (type) {
            case 2000:
                return 0;
            case 2024:
                return 1;
            default:
                return -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public WindowState getRealBarFromFakeBarType(int type) {
        return getRealBarFromFakeBarType(type, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public WindowState getRealBarFromFakeBarType(int type, boolean ignoreMode) {
        switch (type) {
            case 0:
                return this.mDisplayContent.getDisplayPolicy().getStatusBar();
            case 1:
                if (this.mDisplayContent.mWmService.getIsVosProduct() && ignoreMode) {
                    return this.mDisplayContent.getDisplayPolicy().getNavigationBar();
                }
                return this.mDisplayContent.getDisplayPolicy().getBottomGestureBar();
            default:
                return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getFakeBarNameFromType(int type) {
        switch (type) {
            case 0:
                return "FakeStatusBar";
            case 1:
                return "FakeGestureBar";
            default:
                return "";
        }
    }

    private boolean isStateSuitable() {
        VSlog.d(TAG, "isStateSuitable splitMode = false, getStartingPairTask = false,  hasPairRecentsAnimation = false, isFreeformPerform = false");
        return !false;
    }

    class FakeBarSurfaceControl implements SurfaceAnimator.Animatable {
        InputApplicationHandle mApplicationHandle;
        boolean mCaptureWhenInvisible;
        boolean mCaptureWithTransient;
        boolean mHasReparent;
        WindowContainer mParentContainer;
        SurfaceControl.Transaction mPendingTransaction;
        SurfaceControl mRealBarSurface;
        SurfaceAnimator mSurfaceAnimator;
        SurfaceControl mSurfaceControl;
        int mType;
        InputWindowHandle mWindowHandle;
        String mTag = "FakeBarSurfaceControl";
        boolean mShowInputHandle = false;
        int mHeight = 99;
        int mWidth = 1080;
        Point mRealPos = new Point();
        Rect mCrop = new Rect();
        Point mTmpPoint = new Point();
        int mLastDeltaRotation = 0;
        Object mCaptureLock = new Object();
        final int STATE_HIDDEN = 0;
        final int STATE_SHOWN = 1;
        int mShownState = 0;
        final int STATE_CAPTURE_NONE = 0;
        final int STATE_CAPTURE_READY = 1;
        final int STATE_CAPTURE_DONE = 2;
        int mCaptureState = 0;
        boolean mInCapture = false;
        int mLastLayer = 0;

        public FakeBarSurfaceControl(int type) {
            this.mType = BarAnimController.this.getFakeBarTypeFromRealBarType(type);
            this.mPendingTransaction = (SurfaceControl.Transaction) BarAnimController.this.mDisplayContent.mWmService.mTransactionFactory.get();
            this.mParentContainer = BarAnimController.this.mDisplayContent;
            String name = BarAnimController.this.getFakeBarNameFromType(this.mType);
            this.mTag += "-" + name;
            try {
                SurfaceControl.Builder bc = this.mParentContainer.makeChildSurface((WindowContainer) null).setParent(this.mParentContainer.getSurfaceControl()).setName(BarAnimController.this.getFakeBarNameFromType(this.mType)).setBufferSize(this.mWidth, this.mHeight).setFormat(-3).setMetadata(2, type).setMetadata(1, BarAnimController.this.mDisplayContent.mWmService.mCurrentUserId);
                this.mSurfaceControl = bc.build();
                this.mPendingTransaction.setTrustedOverlay(this.mSurfaceControl, true);
                if (this.mType == 0 && VivoCastConfigManager.getInstance().isFeatureSupport(VivoCastConfigManager.VIVO_SYNC_MEETING_CAST)) {
                    this.mPendingTransaction.setVHidden(this.mSurfaceControl, true);
                }
            } catch (Exception e) {
                VSlog.e(this.mTag, "new FakeBarSurfaceControl error");
                e.printStackTrace();
            }
            this.mSurfaceAnimator = new SurfaceAnimator(this, new SurfaceAnimator.OnAnimationFinishedCallback() { // from class: com.android.server.wm.BarAnimController$FakeBarSurfaceControl$$ExternalSyntheticLambda0
                public final void onAnimationFinished(int i, AnimationAdapter animationAdapter) {
                    this.f$0.onAnimationFinished(i, animationAdapter);
                }
            }, BarAnimController.this.mDisplayContent.mWmService);
            VSlog.e(this.mTag, "create success " + this.mType);
        }

        public boolean isShown() {
            return this.mShownState == 1;
        }

        public void show(SurfaceControl.Transaction t) {
            show(t, false);
        }

        public void show(SurfaceControl.Transaction t, boolean ignoreVisibility) {
            WindowState realWin = BarAnimController.this.getRealBarFromFakeBarType(this.mType, false);
            if (realWin == null) {
                return;
            }
            if (this.mCaptureWithTransient && !isInTransientState()) {
                return;
            }
            if (!ignoreVisibility && this.mCaptureWhenInvisible) {
                return;
            }
            this.mShownState = 1;
            t.show(this.mSurfaceControl);
            if (this.mType == 0) {
                if (this.mWindowHandle == null) {
                    this.mApplicationHandle = new InputApplicationHandle(new Binder(), BarAnimController.this.getFakeBarNameFromType(this.mType), InputConstants.DEFAULT_DISPATCHING_TIMEOUT_MILLIS);
                    this.mWindowHandle = new InputWindowHandle(this.mApplicationHandle, 0);
                    this.mWindowHandle.name = BarAnimController.this.getFakeBarNameFromType(this.mType);
                    this.mWindowHandle.layoutParamsType = 2022;
                    this.mWindowHandle.layoutParamsFlags = 0;
                    this.mWindowHandle.ownerPid = Process.myPid();
                    this.mWindowHandle.ownerUid = Process.myUid();
                    this.mWindowHandle.scaleFactor = 1.0f;
                    this.mWindowHandle.inputConfig = 4;
                }
                this.mWindowHandle.token = realWin.mInputChannel.getToken();
                this.mWindowHandle.touchableRegion.set(new Rect(0, 0, this.mWidth, this.mHeight));
                VSlog.d(this.mTag, "mWindowHandle = " + this.mWindowHandle);
            }
            updateInputHandle(this.mShowInputHandle, t);
            VSlog.d(this.mTag, "show");
        }

        private void updateInputHandle(boolean show, SurfaceControl.Transaction t) {
            if (this.mWindowHandle != null && this.mShownState == 1) {
                if (!show) {
                    this.mWindowHandle.token = null;
                } else {
                    WindowState realWin = BarAnimController.this.getRealBarFromFakeBarType(this.mType, false);
                    if (realWin != null) {
                        this.mWindowHandle.token = realWin.mInputChannel.getToken();
                        this.mWindowHandle.layoutParamsFlags = realWin.getAttrs().flags;
                        this.mWindowHandle.dispatchingTimeoutMillis = realWin.getInputDispatchingTimeoutMillis();
                    }
                }
                t.setInputWindowInfo(this.mSurfaceControl, this.mWindowHandle);
                VSlog.d(this.mTag, "updateInputHandle show = " + show);
            }
        }

        private boolean isInTransientState() {
            if (this.mType == 0 && BarAnimController.this.mDisplayContent.getInsetsPolicy().isTransient(WindowInsets.Type.statusBars())) {
                return true;
            }
            return false;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void preCapture() {
            WindowState realWin = BarAnimController.this.getRealBarFromFakeBarType(this.mType);
            if (realWin != null && realWin.mHasSurface) {
                this.mCaptureWhenInvisible = !realWin.isVisible();
                if (isInTransientState()) {
                    this.mCaptureWithTransient = true;
                } else {
                    this.mCaptureWithTransient = false;
                }
                synchronized (this.mCaptureLock) {
                    this.mWidth = realWin.getFrame().width();
                    this.mHeight = realWin.getFrame().height();
                    this.mRealPos = realWin.mSurfacePosition;
                    this.mCrop.set(0, 0, realWin.getFrame().width(), realWin.getFrame().height());
                    this.mRealBarSurface = realWin.getSurfaceControl();
                    VSlog.d(this.mTag, "preCapture, w=" + this.mWidth + " h=" + this.mHeight + " posx=" + this.mRealPos.x + " posy=" + this.mRealPos.y + " crop=" + this.mCrop);
                }
                this.mCaptureState = 1;
                return;
            }
            this.mCaptureWhenInvisible = true;
            hide();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void capture() {
            int width;
            int height;
            Rect crop;
            SurfaceControl realBarSurface;
            if (this.mCaptureState != 1) {
                return;
            }
            synchronized (this.mCaptureLock) {
                width = this.mWidth;
                height = this.mHeight;
                this.mTmpPoint = this.mRealPos;
                crop = this.mCrop;
                realBarSurface = this.mRealBarSurface;
            }
            this.mInCapture = true;
            try {
                try {
                    if (this.mCaptureWhenInvisible) {
                        this.mShownState = 0;
                        this.mPendingTransaction.hide(this.mSurfaceControl);
                        VSlog.d(this.mTag, "capture when bar is invisible, hide it first");
                    }
                    this.mPendingTransaction.setBufferSize(this.mSurfaceControl, width, height);
                    this.mPendingTransaction.setWindowCrop(this.mSurfaceControl, crop);
                    this.mPendingTransaction.setPosition(this.mSurfaceControl, this.mTmpPoint.x, this.mTmpPoint.y);
                    this.mPendingTransaction.setLayer(this.mSurfaceControl, this.mLastLayer);
                    this.mPendingTransaction.apply();
                    Surface surface = new Surface();
                    surface.copyFrom(this.mSurfaceControl);
                    ScreenCapture.ScreenshotHardwareBuffer buffer = ScreenCapture.captureLayers(realBarSurface, crop, 1.0f);
                    HardwareBuffer hardwareBuffer = buffer.getHardwareBuffer();
                    surface.attachAndQueueBufferWithColorSpace(hardwareBuffer, ColorSpace.get(ColorSpace.Named.SRGB));
                    surface.release();
                    this.mInCapture = false;
                    this.mCaptureState = 2;
                } catch (Exception e) {
                    VSlog.d(this.mTag, "capture error");
                    e.printStackTrace();
                    this.mInCapture = false;
                }
            } catch (Throwable th) {
                this.mInCapture = false;
                throw th;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onCaptureDone() {
            WindowState realWin = BarAnimController.this.getRealBarFromFakeBarType(this.mType);
            if (realWin != null) {
                realWin.onExitAnimationDone();
            }
        }

        public void hide() {
            hide(getPendingTransaction());
        }

        public void hide(SurfaceControl.Transaction t) {
            updateInputHandle(false, t);
            this.mShownState = 0;
            t.hide(this.mSurfaceControl);
            VSlog.d(this.mTag, "hide");
        }

        public void setParent(WindowContainer wc) {
            if (wc == null) {
                return;
            }
            this.mParentContainer = wc;
            VSlog.d(this.mTag, "setParent " + this.mParentContainer);
        }

        public void reparentTo(WindowContainer token) {
            reparentTo(token, getPendingTransaction());
        }

        public void reparentTo(WindowContainer token, SurfaceControl.Transaction t) {
            if (token == null) {
                return;
            }
            this.mParentContainer = token;
            if (token.getActivityType() == 2) {
                this.mShowInputHandle = true;
            } else {
                this.mShowInputHandle = false;
            }
            if (this.mShownState == 1) {
                updateInputHandle(this.mShowInputHandle, t);
            }
            SurfaceControl parentSc = this.mParentContainer.getSurfaceControl();
            this.mSurfaceAnimator.reparent(t, parentSc);
            this.mHasReparent = true;
            VSlog.d(this.mTag, "reparentTo " + this.mParentContainer);
        }

        public void reparentBack() {
            if (!this.mHasReparent) {
                return;
            }
            this.mParentContainer = BarAnimController.this.mDisplayContent;
            this.mSurfaceAnimator.reparent(getPendingTransaction(), this.mParentContainer.getSurfaceControl());
            this.mHasReparent = false;
            VSlog.d(this.mTag, "reparentBack");
        }

        void updateSurfaceRotation(SurfaceControl.Transaction t, WindowToken parent, int rotation) {
            if (this.mSurfaceControl == null) {
                return;
            }
            if (parent.isFixedRotationTransforming()) {
                rotation = parent.getFixedRotationTransformAppRotation();
            }
            int deltaRotation = RotationUtils.deltaRotation(rotation, rotation);
            VSlog.d(this.mTag, "updateSurfaceRotation rotation=" + rotation + " displayRotation=" + rotation + " deltaRotation=" + deltaRotation);
            if (deltaRotation == this.mLastDeltaRotation) {
                return;
            }
            this.mLastDeltaRotation = deltaRotation;
            if (deltaRotation != 0) {
                RotationUtils.rotateSurface(t, this.mSurfaceControl, deltaRotation);
                t.setFixedTransformHint(this.mSurfaceControl, rotation);
            } else {
                t.setMatrix(this.mSurfaceControl, 1.0f, 0.0f, 0.0f, 1.0f);
                t.unsetFixedTransformHint(this.mSurfaceControl);
            }
            Rect parentBounds = BarAnimController.this.mDisplayContent.getBounds();
            boolean flipped = deltaRotation % 2 != 0;
            RotationUtils.rotatePoint(this.mTmpPoint, deltaRotation, flipped ? parentBounds.height() : parentBounds.width(), flipped ? parentBounds.width() : parentBounds.height());
            t.setPosition(this.mSurfaceControl, this.mTmpPoint.x, this.mTmpPoint.y);
        }

        public void setLayer(SurfaceControl.Transaction t, int layer) {
            this.mSurfaceAnimator.setLayer(t, layer);
            t.setLayer(this.mSurfaceControl, layer);
            this.mLastLayer = layer;
        }

        void assignRelativeLayer(SurfaceControl.Transaction t, SurfaceControl relativeTo, int layer) {
            if (getAnimationLeash() != null) {
                t.setRelativeLayer(getAnimationLeash(), relativeTo, layer);
            } else {
                t.setRelativeLayer(this.mSurfaceControl, relativeTo, layer);
            }
        }

        public SurfaceControl.Transaction getSyncTransaction() {
            return getPendingTransaction();
        }

        public SurfaceControl.Transaction getPendingTransaction() {
            if (BarAnimController.this.mDisplayContent != null) {
                return BarAnimController.this.mDisplayContent.getPendingTransaction();
            }
            return this.mPendingTransaction;
        }

        public SurfaceControl.Builder makeAnimationLeash() {
            DisplayContent displayContent = this.mParentContainer;
            if (displayContent.getParent() == null) {
                displayContent = BarAnimController.this.mDisplayContent;
            }
            return displayContent.makeChildSurface((WindowContainer) null);
        }

        public void commitPendingTransaction() {
            this.mParentContainer.scheduleAnimation();
        }

        public SurfaceControl getAnimationLeash() {
            return this.mSurfaceAnimator.mLeash;
        }

        public void onAnimationLeashCreated(SurfaceControl.Transaction t, SurfaceControl leash) {
        }

        public void onAnimationLeashLost(SurfaceControl.Transaction t) {
        }

        protected void onAnimationFinished(int type, AnimationAdapter anim) {
            BarAnimController.this.mDisplayContent.mWmService.onAnimationFinished();
        }

        public SurfaceControl getAnimationLeashParent() {
            return getParentSurfaceControl();
        }

        public SurfaceControl getSurfaceControl() {
            return this.mSurfaceControl;
        }

        public SurfaceControl getParentSurfaceControl() {
            SurfaceControl parentSc = this.mParentContainer.getSurfaceControl();
            return parentSc;
        }

        public int getSurfaceWidth() {
            return BarAnimController.this.mDisplayContent.getSurfaceWidth();
        }

        public int getSurfaceHeight() {
            return BarAnimController.this.mDisplayContent.getSurfaceHeight();
        }
    }

    public class BarAnimationAdapter implements AnimationAdapter {
        private final String TAG = "BarAnimationAdapter";
        private Consumer<AnimationAdapter> mAnimationCanceledRunnable;
        private SurfaceControl mCapturedLeash;
        private SurfaceAnimator.OnAnimationFinishedCallback mCapturedLeashFinishCallback;
        private long mDurationHint;
        private final boolean mIsForFake;
        private int mLastAnimationType;
        private long mStatusBarTransitionDelay;
        private RemoteAnimationTarget mTarget;
        private final WindowToken mWindowToken;

        BarAnimationAdapter(WindowToken windowToken, long durationHint, long statusBarTransitionDelay, Consumer<AnimationAdapter> animationCanceledRunnable, boolean forFake) {
            this.mWindowToken = windowToken;
            this.mIsForFake = forFake;
            this.mDurationHint = durationHint;
            this.mStatusBarTransitionDelay = statusBarTransitionDelay;
            this.mAnimationCanceledRunnable = animationCanceledRunnable;
        }

        RemoteAnimationTarget createRemoteAnimationTarget(int mode) {
            this.mTarget = new RemoteAnimationTarget(-1, mode, getLeash(), false, (Rect) null, (Rect) null, this.mWindowToken.getPrefixOrderIndex(), new Point(), (Rect) null, (Rect) null, this.mWindowToken.getWindowConfiguration(), true, (SurfaceControl) null, (Rect) null, (ActivityManager.RunningTaskInfo) null, false);
            return this.mTarget;
        }

        SurfaceControl getLeash() {
            return this.mCapturedLeash;
        }

        SurfaceAnimator.OnAnimationFinishedCallback getLeashFinishedCallback() {
            return this.mCapturedLeashFinishCallback;
        }

        int getLastAnimationType() {
            return this.mLastAnimationType;
        }

        WindowToken getToken() {
            return this.mWindowToken;
        }

        public boolean getShowWallpaper() {
            return false;
        }

        public void startAnimation(SurfaceControl animationLeash, SurfaceControl.Transaction t, int type, SurfaceAnimator.OnAnimationFinishedCallback finishCallback) {
            VSlog.d("BarAnimationAdapter", "startAnimation for " + animationLeash);
            t.setLayer(animationLeash, BarAnimController.BAR_ANIM_Z_OF_DISPLAY_AREA);
            this.mCapturedLeash = animationLeash;
            this.mCapturedLeashFinishCallback = finishCallback;
            this.mLastAnimationType = type;
        }

        public void onAnimationCancelled(SurfaceControl animationLeash) {
            VSlog.d("BarAnimationAdapter", "onAnimationCancelled " + animationLeash);
            if (this.mAnimationCanceledRunnable != null) {
                this.mAnimationCanceledRunnable.accept(this);
            }
        }

        public long getDurationHint() {
            return this.mDurationHint;
        }

        public long getStatusBarTransitionsStartTime() {
            return SystemClock.uptimeMillis() + this.mStatusBarTransitionDelay;
        }

        public void dump(PrintWriter pw, String prefix) {
            pw.print(prefix);
            pw.print("token=");
            pw.println(this.mWindowToken);
            if (this.mTarget != null) {
                pw.print(prefix);
                pw.println("Target:");
                this.mTarget.dump(pw, prefix + "  ");
            } else {
                pw.print(prefix);
                pw.println("Target: null");
            }
        }

        public void dumpDebug(ProtoOutputStream proto) {
            long token = proto.start(1146756268034L);
            if (this.mTarget != null) {
                this.mTarget.dumpDebug(proto, 1146756268033L);
            }
            proto.end(token);
        }
    }

    private ActivityRecord getOpenAppWithLauncher(ArraySet<? extends WindowContainer> apps) {
        for (int i = apps.size() - 1; i >= 0; i--) {
            ActivityRecord app = AppTransitionController.getAppFromContainer(apps.valueAt(i));
            if (app.isBBKLauncher()) {
                return app;
            }
        }
        return null;
    }

    private boolean isSystemAppOrUpdateedSystemApp(ActivityInfo info) {
        return info.applicationInfo != null && (info.applicationInfo.isSystemApp() || info.applicationInfo.isUpdatedSystemApp());
    }

    public Transition getPlayingTransition() {
        return this.mPlayingTransition;
    }

    public Transition getLastTransition() {
        return this.mLastTransition;
    }

    public void setRecentsAnimationStateForBar() {
        if (ReversibleAnimationController.getInstance().isRecentsAnimationToHome()) {
            this.mRecentsAnimationStateToAPP = false;
            this.mRecentsAnimationStateToHome = true;
        } else {
            this.mRecentsAnimationStateToAPP = true;
            this.mRecentsAnimationStateToHome = false;
        }
        this.mDisplayContent.mWmService.requestTraversal();
    }

    public void childDisplayChanged(WindowContainer wc) {
        if (wc.asTask() != null) {
            onTaskRemoved(wc.asTask());
        }
    }

    public void changeSmartIslandVisibility() {
        if (this.mRealStatusParent != null && this.mDisplayContent.getDisplayPolicy().getSmartIsland() != null && this.mRealStatusParent.isBBKLauncher()) {
            if (ActivityInfo.isFixedOrientationPortrait(this.mRealStatusParent.getOverrideOrientation()) && ((this.mDisplayContent.getRotation() == 1 || this.mDisplayContent.getRotation() == 3) && this.mDisplayContent.getRotation() != this.mRealStatusParent.getWindowConfiguration().getRotation())) {
                this.mDisplayContent.getPendingTransaction().hide(this.mDisplayContent.getDisplayPolicy().getSmartIsland().mToken.getSurfaceControl());
                VSlog.d(TAG, "changeSmartIslandVisibility hide smart island");
            } else {
                this.mDisplayContent.getPendingTransaction().show(this.mDisplayContent.getDisplayPolicy().getSmartIsland().mToken.getSurfaceControl());
                VSlog.d(TAG, "changeSmartIslandVisibility show smart island");
            }
        }
    }
}
