package com.android.server.wm;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.Region;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.VivoFreeformUtil;
import android.util.VivoMwUtils;
import android.view.DisplayCutout;
import android.view.IWindow;
import android.view.InsetsSource;
import android.view.InsetsState;
import android.view.SurfaceControl;
import android.view.WindowInsets;
import android.view.WindowManager;
import com.android.internal.os.ByteTransferPipe;
import com.android.internal.policy.NavigationBarPolicy;
import com.android.server.am.ActivityManagerService;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.android.server.policy.IVivoRatioControllerUtils;
import com.android.server.policy.VivoRatioControllerUtilsImpl;
import com.android.server.wm.ActivityRecord;
import com.vivo.common.utils.VLog;
import java.util.List;
import java.util.function.Predicate;
import vivo.app.VivoFrameworkFactory;
import vivo.app.nightmode.IVivoNightModeManager;
import vivo.app.nightmode.NightModeController;
import vivo.app.nightmode.NightModeUtils;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWindowStateImpl implements IVivoWindowState {
    private static final int FLAG_ALLOW_ONESIDE_COLOR = 64;
    private static final int FLAG_AVG_SIMPLE_COLOR = 512;
    private static final int FLAG_CHIN_EFFECT = 1;
    private static final int FLAG_CHIN_PARENT = 2;
    private static final int FLAG_DISABLE_BOOST = 256;
    private static final int FLAG_FORCE_DRAW_BLUR = 32;
    private static final int FLAG_FORCE_SIMPLE_COLOR = 16;
    private static final int FLAG_OPAQUE_COLOR = 8;
    private static final int FLAG_SKETCHY_COLOR_RANGE = 1024;
    private static final int FLAG_STRICT_COLOR = 4;
    static final String TAG = "VivoWindowStateImpl";
    boolean mActualAppOpVisibility;
    boolean mForceHide;
    private boolean mIsInLandFullAppList;
    private AbsVivoPerfManager mPerfAnim;
    private VivoRatioControllerUtilsImpl mVivoRatioControllerUtils;
    private WindowState mWindowState;
    private WindowManagerService mWmService;
    private MultiLandsWindowState multiLandsWindowState;
    private static final boolean SUPPORT_IMMERSIVE_V2 = FtFeature.isFeatureSupport("vivo.software.immersive.v2");
    public static final int ID_DISPLAY_CUTOUT_LEFT = InsetsSource.createId((Object) null, 0, WindowInsets.Type.displayCutout());
    public static final int ID_DISPLAY_CUTOUT_RIGHT = InsetsSource.createId((Object) null, 2, WindowInsets.Type.displayCutout());
    public static final int ID_DISPLAY_CUTOUT_TOP = InsetsSource.createId((Object) null, 1, WindowInsets.Type.displayCutout());
    public static final boolean FOLDABLE = "foldable".equals(FtDeviceInfo.getDeviceType());
    private static final boolean sForceDisableImmerseV2 = SystemProperties.getBoolean("debug.immersev2.forcedisable", false);
    private final Rect mTmpRect = new Rect();
    public boolean mNeedNote = true;
    public boolean mScaleEnabled = false;
    public float mScale = 1.0f;
    private int attachedSurfaceViewNum = 0;
    private boolean mHasShowGradientBlurImmerse = false;
    private String mNavColorPolicyV2 = "";
    private String mNavStyle = "";
    private boolean mNavUseLastColor = false;
    private boolean mAlreadyGetPolicy = false;
    private boolean mIsNotRaiseGesture = false;
    private int mNavColor = 0;
    private boolean mShouldApplyNavColor = false;
    private boolean mIsLayoutToNav = true;
    int mNavSize = 0;
    int mGestureSize = 0;
    int mBottomBarSize = 0;
    private int CHINBAR_SOLID_COLOR = 2;
    private int mChinbarType = -1;
    int mAspectRatioResizeType = 0;
    boolean mBlankInNav = true;
    Rect mFrameForLetterbox = new Rect();
    private int mRawVisibleTypes = WindowInsets.Type.defaultVisible();
    private boolean hasShirkInsets = false;
    boolean imeInsetsShow = false;
    private Rect mLastImmerseFrame = new Rect();
    private boolean mLastInNightMode = false;

    public boolean getHasShowGradientBlurImmerse() {
        return this.mHasShowGradientBlurImmerse;
    }

    public boolean notRaisedGestureBar() {
        return this.mIsNotRaiseGesture;
    }

    public VivoWindowStateImpl(WindowState windowState) {
        this.mWmService = null;
        this.mPerfAnim = null;
        this.multiLandsWindowState = null;
        this.mIsInLandFullAppList = false;
        if (windowState == null) {
            throw new IllegalArgumentException("windowState must be not null");
        }
        this.mWindowState = windowState;
        this.mWmService = this.mWindowState.mWmService;
        this.mVivoRatioControllerUtils = VivoRatioControllerUtilsImpl.getInstance();
        this.mPerfAnim = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        if (VivoMwUtils.isEnabled(this.mWindowState.getDisplayId())) {
            this.multiLandsWindowState = new MultiLandsWindowState(this.mWmService, this.mWindowState);
        }
        if (FOLDABLE) {
            this.mIsInLandFullAppList = isInLandFullAppList(this.mWindowState.mAttrs.packageName, this.mWindowState.mAttrs);
        }
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public boolean isAspectRestricted() {
        ActivityRecord activityRecord = this.mWindowState.mActivityRecord;
        if (activityRecord == null || this.mWindowState.inMultiWindowMode()) {
            return false;
        }
        if (activityRecord.matchParentBounds() && !this.mWindowState.inMultiWindowMode()) {
            return false;
        }
        if (!activityRecord.isFixedRotationTransforming()) {
            return true;
        }
        Rect appContainerBounds = activityRecord.getParent() != null ? new Rect(activityRecord.getParent().getBounds()) : new Rect();
        Rect overrideBounds = new Rect(activityRecord.getResolvedOverrideBounds());
        int appRotation = this.mWindowState.getDisplayContent().getRotation();
        int overrideRotation = activityRecord.mFixedRotationTransformState.mRotatedOverrideConfiguration.windowConfiguration.getRotation();
        this.mWindowState.getDisplayContent().rotateBounds(appRotation, overrideRotation, appContainerBounds);
        return true ^ appContainerBounds.equals(overrideBounds);
    }

    public void applyNavColor(int color, int chinbarType) {
        this.mNavColor = color;
        this.mChinbarType = chinbarType;
        this.mShouldApplyNavColor = true;
        ActivityRecord activityRecord = this.mWindowState.mActivityRecord;
    }

    private boolean isHomeIndicatorOn() {
        String navBarOverride = SystemProperties.get("qemu.hw.mainkeys", "1");
        if (WindowManagerDebugConfig.DEBUG) {
            VSlog.d(TAG, "DEBUG_ALIENSCREEN:isHomeIndicatorOn=" + navBarOverride);
        }
        return !"0".equals(navBarOverride);
    }

    private void updateBottomBarSize() {
        if (isHomeIndicatorOn()) {
            if (this.mWindowState.getDisplayContent().getDisplayPolicy().getBottomGestureBarSource() != null) {
                this.mGestureSize = this.mWindowState.getDisplayContent().getDisplayPolicy().getBottomGestureBarSource().getFrame().height();
            } else {
                this.mGestureSize = 0;
            }
            this.mBottomBarSize = this.mGestureSize;
            return;
        }
        this.mNavSize = 0;
        if (this.mWindowState.getDisplayContent().getDisplayPolicy().mNavigationBar != null) {
            WindowManager.LayoutParams lp = this.mWindowState.getDisplayContent().getDisplayPolicy().mNavigationBar.mAttrs.forRotation(0);
            if (lp.height > 0) {
                this.mNavSize = lp.height;
            }
        }
        this.mBottomBarSize = this.mNavSize;
    }

    void getInsetSize(Rect inset) {
        InsetsSourceProvider provider;
        updateBottomBarSize();
        int fringeCut = this.mVivoRatioControllerUtils.getAlienScreenCoverInsetTop();
        boolean isAspectRestricted = isAspectRestricted();
        int rotation = this.mWindowState.getDisplayInfo().rotation;
        DisplayContent displayContent = this.mWindowState.getDisplayContent();
        int dw = displayContent.getDisplayInfo().logicalWidth;
        int dh = displayContent.getDisplayInfo().logicalHeight;
        if (rotation == 1 || rotation == 3) {
            if (IVivoRatioControllerUtils.EAR_PHONE_SUPPORT || IVivoRatioControllerUtils.HOLE_SCREEN_SUPPORT) {
                if (shouldShowBackground()) {
                    int decorCropLeft = rotation == 1 ? fringeCut : this.mBottomBarSize;
                    int decorCropRight = rotation == 1 ? this.mBottomBarSize : fringeCut;
                    int appCropLeft = 0;
                    int appCropRight = 0;
                    if (this.mWindowState.mActivityRecord != null && !this.mWindowState.mActivityRecord.matchParentBounds()) {
                        this.mWindowState.mActivityRecord.getBounds(this.mTmpRect);
                        appCropLeft = this.mTmpRect.left;
                        appCropRight = dw - this.mTmpRect.right;
                    }
                    inset.left = Math.max(decorCropLeft, appCropLeft);
                    inset.right = Math.max(decorCropRight, appCropRight);
                    inset.bottom = 1;
                    inset.top = 1;
                } else {
                    inset.bottom = 1;
                    inset.right = 1;
                    inset.top = 1;
                    inset.left = 1;
                }
            } else {
                int i = this.mBottomBarSize;
                inset.right = i;
                inset.left = i;
            }
        } else {
            inset.right = 0;
            inset.left = 0;
            if (this.mWindowState.mAttrs.type == 1 && this.mWindowState.getDisplayContent().getDisplayPolicy().mStatusBar != null && (provider = this.mWindowState.getDisplayContent().getDisplayPolicy().mStatusBar.getControllableInsetProvider()) != null) {
                inset.top = provider.getSource().getFrame().bottom;
            }
            if (isAspectRestricted) {
                this.mWindowState.mActivityRecord.getBounds(this.mTmpRect);
                inset.bottom = dh - this.mTmpRect.bottom;
            } else {
                inset.bottom = this.mBottomBarSize;
            }
        }
        if (WindowManagerDebugConfig.DEBUG_SURFACE_TRACE) {
            VSlog.i(TAG, "getInsetSize, win = " + this.mWindowState + ", shouldShowBackground = " + shouldShowBackground() + ", inset = " + inset);
        }
    }

    private boolean shouldShowBackground() {
        Task task = this.mWindowState.getTask();
        if (task == null) {
            if (WindowManagerDebugConfig.DEBUG_SURFACE_TRACE) {
                VSlog.i(TAG, "getInsetSize, win = " + this.mWindowState + ", task == null");
            }
            return false;
        }
        if (WindowManagerDebugConfig.DEBUG_SURFACE_TRACE) {
            VSlog.i(TAG, "getInsetSize, mSystemUiVisibility = " + Integer.toHexString(this.mWindowState.mAttrs.subtreeSystemUiVisibility | this.mWindowState.mAttrs.subtreeSystemUiVisibility) + ", type = " + this.mWindowState.mAttrs.type + ", fillsParent = " + this.mWindowState.mActivityRecord.fillsParent() + ", format = " + this.mWindowState.mAttrs.format);
        }
        return this.mWindowState.mAttrs.type == 1;
    }

    public int getWindowNavColor() {
        if (!this.mIsLayoutToNav) {
            return VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR;
        }
        return this.mNavColor;
    }

    public int getChinbarType() {
        return this.mChinbarType;
    }

    /* JADX WARN: Removed duplicated region for block: B:157:0x0255  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int shouldApplyNavColor(com.android.server.wm.WindowState r24) {
        /*
            Method dump skipped, instructions count: 804
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWindowStateImpl.shouldApplyNavColor(com.android.server.wm.WindowState):int");
    }

    public int getAspectRatioResizeType() {
        return this.mAspectRatioResizeType;
    }

    public void setAspectRatioResizeType(int apr) {
        this.mAspectRatioResizeType = apr;
    }

    public void getAppBounds(Rect outBounds) {
        if (this.mWindowState.mActivityRecord != null) {
            this.mWindowState.mActivityRecord.getBounds(outBounds);
        } else {
            outBounds.setEmpty();
        }
    }

    public void recordRequestedVisibilities() {
        this.mRawVisibleTypes = this.mWindowState.getRequestedVisibleTypes();
    }

    public void adjustRequestedVisibilities(WindowProcessController wpc) {
        if (this.mWindowState.getDisplayId() == 1 && "flip".equals(FtDeviceInfo.getDeviceType())) {
            ApplicationInfo ai = null;
            if (wpc != null) {
                ai = wpc.mInfo;
            } else if (this.mWindowState.mActivityRecord != null) {
                ai = this.mWindowState.mActivityRecord.info.applicationInfo;
            }
            if (((ai != null && (ai.isSystemApp() || ai.isUpdatedSystemApp())) || (ai == null && (this.mWindowState.getUid() == 1000 || this.mWindowState.getPid() == ActivityManagerService.MY_PID))) && this.mWindowState.getAttrs().showStatusOnFlipDisplay) {
                this.mWindowState.mRequestedVisibleTypes |= WindowInsets.Type.statusBars();
                return;
            } else {
                this.mWindowState.mRequestedVisibleTypes &= ~WindowInsets.Type.statusBars();
                return;
            }
        }
        this.mWindowState.mRequestedVisibleTypes = this.mRawVisibleTypes;
    }

    public int getStatusBarMode(WindowProcessController wpc) {
        if (this.mWindowState.getDisplayId() == 1 && "flip".equals(FtDeviceInfo.getDeviceType())) {
            ApplicationInfo ai = null;
            if (wpc != null) {
                ai = wpc.mInfo;
            } else if (this.mWindowState.mActivityRecord != null) {
                ai = this.mWindowState.mActivityRecord.info.applicationInfo;
            }
            if (ai == null || (!ai.isSystemApp() && !ai.isUpdatedSystemApp())) {
                if (ai == null) {
                    if (this.mWindowState.getUid() != 1000 && this.mWindowState.getPid() != ActivityManagerService.MY_PID) {
                        return 0;
                    }
                } else {
                    return 0;
                }
            }
            return this.mWindowState.mAttrs.flipStatusBarMode;
        }
        return 0;
    }

    public int getTaskBarMode(WindowProcessController wpc) {
        if (this.mWindowState.getDisplayId() == 0 && "foldable".equals(FtDeviceInfo.getDeviceType())) {
            ApplicationInfo ai = null;
            if (wpc != null) {
                ai = wpc.mInfo;
            } else if (this.mWindowState.mActivityRecord != null) {
                ai = this.mWindowState.mActivityRecord.info.applicationInfo;
            }
            if (ai == null || (!ai.isSystemApp() && !ai.isUpdatedSystemApp())) {
                if (ai == null) {
                    if (this.mWindowState.getUid() != 1000 && this.mWindowState.getPid() != ActivityManagerService.MY_PID) {
                        return 0;
                    }
                } else {
                    return 0;
                }
            }
            return this.mWindowState.mAttrs.foldTaskBarMode;
        }
        return 0;
    }

    public boolean getNeedNote() {
        return this.mNeedNote;
    }

    public void setNeedNote(boolean needNote) {
        this.mNeedNote = needNote;
    }

    public boolean getForceHide() {
        return this.mForceHide;
    }

    public boolean updateActualOppVisibility(boolean appOpVisibility) {
        VSlog.i(TAG, this.mWindowState + " updateActualOppVisibility = " + appOpVisibility);
        this.mActualAppOpVisibility = appOpVisibility;
        return false;
    }

    public void setForceHide(boolean forceHide) {
        if (this.mForceHide != forceHide) {
            this.mForceHide = forceHide;
            VSlog.i(TAG, this.mWindowState + " set force hide = " + forceHide);
            if (this.mForceHide) {
                this.mActualAppOpVisibility = this.mWindowState.mAppOpVisibility;
                this.mWindowState.hide(false, false);
                this.mWindowState.mAppOpVisibility = false;
            } else {
                this.mWindowState.mAppOpVisibility = this.mActualAppOpVisibility;
                if (this.mActualAppOpVisibility) {
                    this.mWindowState.show(false, false);
                }
            }
        }
    }

    public void addWaitingForDrawn(List<WindowState> outWaitingForDrawn) {
        if (this.mWindowState.mActivityRecord == null || this.mWindowState.mWmService == null) {
            return;
        }
        try {
            if (this.mWindowState.mWmService.isGoogleUnlock()) {
                if ((this.mWindowState.mActivityRecord.isState(ActivityRecord.State.RESUMED) || this.mWindowState.mActivityRecord.isState(ActivityRecord.State.STARTED) || this.mWindowState.mActivityRecord.isTopRunningActivity()) && this.mWindowState.mAttrs != null && this.mWindowState.mAttrs.type == 1 && !this.mWindowState.mRemoved && !this.mWindowState.mRemoveOnExit) {
                    VSlog.v(TAG, "addWaitingForDrawn.. win = " + this.mWindowState);
                    this.mWindowState.mWinAnimator.mDrawState = 1;
                    this.mWindowState.forceReportingResized();
                    outWaitingForDrawn.add(this.mWindowState);
                }
            }
        } catch (Exception e) {
            VSlog.w(TAG, "Exception: ", e);
        }
    }

    public void notifyWallpaperClientUnlockPhase(String commandTag, String unlockPhase) {
        try {
            this.mWindowState.mClient.executeCommand(commandTag, unlockPhase, (ParcelFileDescriptor) null);
        } catch (RemoteException e) {
        }
    }

    public void surfaceViewAttached() {
        this.attachedSurfaceViewNum++;
    }

    public void surfaceViewDetached() {
        if (this.attachedSurfaceViewNum > 0) {
            this.attachedSurfaceViewNum--;
        }
    }

    public int getSurfaceViewNum() {
        return this.attachedSurfaceViewNum;
    }

    public int changeTransitWhenMinimizeingFreeform(int winTransit, boolean visible) {
        if (this.mWindowState.mWmService.isVivoFreeformValid() && this.mWindowState.mWmService.isInVivoFreeform() && this.mWindowState.getTask() != null && this.mWindowState.getTask().isFreeformAndMinimized() && this.mWindowState.inVivoFreeformWindowingMode() && !visible) {
            return 11;
        }
        return winTransit;
    }

    public boolean inVivoFreeform() {
        return this.mWindowState.mWmService.isVivoFreeformValid() && this.mWindowState.inVivoFreeformWindowingMode();
    }

    public boolean isExitingVivoFreeform() {
        Task task = this.mWindowState.mActivityRecord != null ? this.mWindowState.mActivityRecord.getTask() : null;
        if (task != null && task.getVivoInjectInstance() != null && task.getVivoInjectInstance().isExitingFreeform()) {
            return true;
        }
        return false;
    }

    public void adjustRegionForScaledFreeform(Region region) {
        if (inVivoFreeform()) {
            if ((this.mWindowState.getTask() != null ? this.mWindowState.getTask().getDisplayArea().getVivoFreeformTaskScale(this.mWindowState.getTask()) : this.mWmService.getPendingFreeformScale()) != 1.0f) {
                if (this.mWindowState.isChildWindow()) {
                    region.set(this.mWindowState.getFrame());
                    Rect frame = this.mWindowState.getFrame();
                    if (frame.left != 0 || frame.top != 0) {
                        region.translate(-frame.left, -frame.top);
                        return;
                    }
                    return;
                }
                Rect rect = new Rect();
                region.getBounds(rect);
                if (rect.left < 0) {
                    rect.right -= rect.left;
                    rect.left = 0;
                }
                if (rect.top < 0) {
                    rect.bottom -= rect.top;
                    rect.top = 0;
                }
                if (this.mWindowState.getDisplayContent() != null) {
                    Rect bounds = new Rect();
                    bounds.set(this.mWindowState.getBounds());
                    int width = bounds.width();
                    int height = bounds.height();
                    int baseDisplayWidth = this.mWindowState.getDisplayContent().mBaseDisplayWidth;
                    if (VivoFreeformUtils.sIsPadDevice || (VivoFreeformUtils.isFoldDev() && !"local:secondary".equals(this.mWindowState.getDisplayInfo().uniqueId))) {
                        baseDisplayWidth = (int) (baseDisplayWidth / (VivoFreeformUtils.sIsPadDevice ? 1.4f : 1.6f));
                    }
                    if (width > 0 && height > 0 && baseDisplayWidth > 0) {
                        if (width > height) {
                            float ratioFreeformLandscape = (height * 1.0f) / width;
                            rect.right = (int) ((baseDisplayWidth / ratioFreeformLandscape) + 0.5f);
                            rect.bottom = baseDisplayWidth;
                        } else {
                            float ratioFreeformPortrait = (height * 1.0f) / width;
                            rect.right = baseDisplayWidth;
                            rect.bottom = (int) ((baseDisplayWidth * ratioFreeformPortrait) + 0.5f);
                        }
                    }
                    DisplayMetrics displayMetrics = this.mWindowState.getDisplayContent().getDisplayMetrics();
                    int delta = WindowManagerService.dipToPixel(30, displayMetrics);
                    rect.inset(-delta, -delta);
                }
                region.set(rect);
            }
        }
    }

    public InsetsState adjustInsetsStateForVivoFreeformIfNeed(InsetsState insetsState, WindowState win) throws Resources.NotFoundException {
        if (insetsState != null && win != null && win.inVivoFreeformWindowingMode()) {
            Task rootTask = win.getRootTask();
            if (rootTask != null) {
                adjustDisplayCutOutForVivoFreeform(insetsState, rootTask, win);
                adjustImeInsetsForVivoFreeform(insetsState, rootTask, win);
                adjustStatusBarInsetsForVivoFreeform(insetsState, rootTask, win);
                adjustNavBarInsetsForVivoFreeform(insetsState, rootTask, win);
            }
            return insetsState;
        }
        if (win != null && win.mTransitionController != null && insetsState != null && "tv.danmaku.bili".equals(win.getOwningPackage())) {
            TransitionController controller = win.mTransitionController;
            Transition collectingTransition = controller.getCollectingTransition();
            InsetsSource source = insetsState.getSource(WindowInsets.Type.displayCutout());
            Task rootTask2 = win.getRootTask();
            if (source != null && win.getDisplayContent() != null && win.getDisplayContent().getAsyncRotationController() != null && ((collectingTransition != null && VivoFreeformUtil.isMaximizeTransition(collectingTransition.mType) && collectingTransition.isInTransition(rootTask2)) || controller.isFreeformMaximizeTransitionPlaying(rootTask2))) {
                insetsState.removeSource(source.getId());
            }
        }
        return insetsState;
    }

    private void adjustDisplayCutOutForVivoFreeform(InsetsState state, Task rootTask, WindowState win) {
        DisplayCutout displayCutout = state.getDisplayCutout();
        if (displayCutout == null) {
            return;
        }
        int rotation = win.getDisplayContent().getRotation();
        if (rotation == 1) {
            state.removeSource(DisplayFrames.ID_DISPLAY_CUTOUT_LEFT);
        } else if (rotation == 3) {
            state.removeSource(DisplayFrames.ID_DISPLAY_CUTOUT_RIGHT);
        }
        Rect safeInsets = displayCutout.getSafeInsets();
        boolean isOverseas = FtBuild.isOverSeas();
        int height = isOverseas ? 0 : getCutoutHeight(safeInsets);
        if (safeInsets.top == 0) {
            if (height == 0 && !isOverseas) {
                return;
            }
            String owningPackage = win.getOwningPackage();
            if (owningPackage != null && owningPackage.equals("com.tencent.mtt") && (rotation == 1 || rotation == 3)) {
                VSlog.d(TAG, "ignore adjust cutout for freeform in lands.");
                return;
            }
            Rect rect = new Rect(0, height, 0, 0);
            DisplayCutout replaced = displayCutout.replaceSafeInsets(rect);
            state.setDisplayCutout(replaced);
        }
    }

    private int getCutoutHeight(Rect safeInsets) {
        if (safeInsets == null) {
            return 0;
        }
        if (safeInsets.left != 0) {
            return safeInsets.left;
        }
        if (safeInsets.right != 0) {
            return safeInsets.right;
        }
        if (safeInsets.top != 0) {
            return safeInsets.top;
        }
        if (safeInsets.bottom == 0) {
            return 0;
        }
        return safeInsets.bottom;
    }

    private InsetsSource getNavBarInsetsSource(DisplayContent displayContent) {
        DisplayPolicy displayPolicy = displayContent != null ? displayContent.getDisplayPolicy() : null;
        if (displayPolicy == null) {
            return null;
        }
        IVivoDisplayPolicy vivoDisplayPolicy = displayPolicy.getVivoInjectInstance();
        InsetsSource bottomGestureBarSource = vivoDisplayPolicy.getBottomGestureBarSource();
        if (bottomGestureBarSource != null) {
            return bottomGestureBarSource;
        }
        WindowState navBar = displayPolicy.getNavigationBar();
        InsetsSourceProvider insetsSourceProvider = navBar != null ? navBar.getControllableInsetProvider() : null;
        if (insetsSourceProvider != null) {
            return insetsSourceProvider.getSource();
        }
        return null;
    }

    private void adjustNavBarInsetsForVivoFreeform(InsetsState state, Task rootTask, WindowState win) throws Resources.NotFoundException {
        if (FtBuild.isOverSeas() || !VivoFreeformUtil.isGestureMode(this.mWmService.mContext, this.mWmService.mAtmService.getCurrentUserId()) || !shouldAddNavBarInsets(win.mClient)) {
            state.removeSourceByType(WindowInsets.Type.navigationBars());
            return;
        }
        InsetsSource source = state.getSource(WindowInsets.Type.navigationBars());
        InsetsSource freeformImeSource = state.getSource(WindowInsets.Type.vivoFreeformIme());
        int shirkImeHeight = (!this.hasShirkInsets || freeformImeSource == null || freeformImeSource.getFrame() == null) ? 0 : freeformImeSource.getFrame().bottom;
        if (source == null) {
            source = getNavBarInsetsSource(rootTask.getDisplayContent());
        }
        if (source != null) {
            InsetsSource navBar = new InsetsSource(source);
            Rect taskBounds = rootTask.getBounds();
            int height = this.mWmService.mContext.getResources().getDimensionPixelSize(51118615);
            navBar.setFrame(taskBounds.left, (taskBounds.bottom - height) + shirkImeHeight, taskBounds.right, taskBounds.bottom + shirkImeHeight);
            navBar.setVisibleFrame(navBar.getFrame());
            navBar.setVisible(true);
            state.removeSourceByType(WindowInsets.Type.navigationBars());
            state.addSource(navBar);
            VSlog.d(TAG, "adjustNavBarInsetsForVivoFreeform " + navBar + " shirkImeHeight = " + shirkImeHeight + "  " + win);
        }
    }

    private boolean shouldAddNavBarInsets(IWindow client) {
        if (!this.mAlreadyGetPolicy) {
            String res = this.mWmService.getNavigationBarPolicy(client);
            String[] policyArray = res.split("/");
            String navPolicyV2 = (policyArray == null || policyArray.length <= 0) ? "" : policyArray[0];
            String[] policyStyleArray = navPolicyV2.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            this.mNavColorPolicyV2 = (policyStyleArray == null || policyStyleArray.length <= 0) ? "" : policyStyleArray[0];
            String navStyleForPolicy = (policyStyleArray == null || policyStyleArray.length <= 1) ? "" : policyStyleArray[1];
            this.mNavStyle = (navStyleForPolicy == null || navStyleForPolicy.length() != 7) ? "" : String.valueOf(navStyleForPolicy.charAt(6));
            this.mNavUseLastColor = navPolicyV2.contains("userLastColor");
            this.mAlreadyGetPolicy = true;
        }
        int sysUiFlag = this.mWindowState.mAttrs.systemUiVisibility | this.mWindowState.mAttrs.subtreeSystemUiVisibility;
        if (("IMMERSE_V2".equals(this.mNavColorPolicyV2) && "3".equals(this.mNavStyle) && this.mWindowState.mAttrs.type == 1) || ((sysUiFlag & 2) != 0 && (this.mWindowState.toString().contains("tv.danmaku.bili/tv.danmaku.bili.MainActivityV2") || this.mWindowState.toString().contains("com.xs.fm/com.dragon.read.reader.ReaderActivity")))) {
            VSlog.d(TAG, "shouldAddNavBarInsets false " + this.mWindowState);
            return false;
        }
        String windowTag = this.mWindowState.getWindowTag() != null ? this.mWindowState.getWindowTag().toString() : "";
        if (!VivoFreeformUtil.notAddNavInsetsForSpecial(this.mWindowState.getOwningPackage(), windowTag, this.mWindowState.isChildWindow(), this.mWindowState.getWindowType() == 2)) {
            return true;
        }
        VSlog.d(TAG, "shouldAddNavBarInsets false " + windowTag + "   " + this.mWindowState.isChildWindow());
        return false;
    }

    private InsetsSource getStatusBarInsetsSource(DisplayContent displayContent) {
        DisplayPolicy displayPolicy = displayContent != null ? displayContent.getDisplayPolicy() : null;
        WindowState statusBar = displayPolicy != null ? displayPolicy.getStatusBar() : null;
        InsetsSourceProvider insetsSourceProvider = statusBar != null ? statusBar.getControllableInsetProvider() : null;
        if (insetsSourceProvider != null) {
            return insetsSourceProvider.getSource();
        }
        return null;
    }

    private void adjustStatusBarInsetsForVivoFreeform(InsetsState state, Task rootTask, WindowState win) {
        InsetsSource statusBarSource;
        String basePackageName = rootTask != null ? rootTask.getBasePackageName() : "";
        String activityName = "";
        if (win != null && win.getActivityRecord() != null && win.getActivityRecord().mActivityComponent != null) {
            activityName = win.getActivityRecord().mActivityComponent.getClassName();
        }
        if ((!FtBuild.isOverSeas() || VivoFreeformUtil.overseasForceImmersive(basePackageName, activityName)) && (statusBarSource = getStatusBarInsetsSource(win.getDisplayContent())) != null) {
            InsetsSource tempBarSource = new InsetsSource(statusBarSource);
            String windowTag = win.getWindowTag() != null ? win.getWindowTag().toString() : "";
            boolean hasStatusBar = win.isRequestedVisible(WindowInsets.Type.statusBars()) || VivoFreeformUtil.ALWAYS_ADD_STATUS_BAR_WIN.contains(windowTag);
            if (rootTask != null && win.mAttrs.isFullscreen() && hasStatusBar && !win.isChildWindow() && !"com.tencent.open.agent.AgentActivity".equals(activityName)) {
                Rect bounds = new Rect();
                rootTask.getBounds(bounds);
                Rect frame = new Rect(tempBarSource.getFrame());
                frame.set(bounds.left, bounds.top, bounds.right, bounds.top + frame.height());
                tempBarSource.setFrame(frame);
                tempBarSource.setVisibleFrame(frame);
                tempBarSource.setVisible(true);
            } else {
                tempBarSource.setVisible(false);
            }
            VSlog.d(TAG, "hasStatusBar: " + hasStatusBar + "   " + win + "  " + tempBarSource);
            state.addSource(tempBarSource);
        }
    }

    private void adjustImeInsetsForVivoFreeform(InsetsState state, Task task, WindowState windowState) {
        boolean imeShowing;
        boolean z = false;
        try {
            this.hasShirkInsets = false;
            InsetsSource freeformImeSource = state.getSource(WindowInsets.Type.vivoFreeformIme());
            DisplayContent dc = task.getDisplayContent();
            if (dc == null || !dc.getInsetsStateController().getImeSourceProvider().isImeShowing()) {
                imeShowing = false;
            } else {
                imeShowing = true;
            }
            boolean isImeTarget = VivoFreeformUtils.checkIfIsImeTarget(windowState, task.mWmService);
            boolean imeOrSecImeShow = VivoFreeformUtil.isImeShowing(this.mWmService.mContext);
            if (isImeTarget && imeShowing && this.imeInsetsShow && imeOrSecImeShow && VivoFreeformUtils.hasImeInsets(state)) {
                VivoFreeformWindowManager.getInstance().dismissResizeGuideIfNeed();
                if (freeformImeSource != null && freeformImeSource.isVisible() && freeformImeSource.getFrame().bottom < 0) {
                    z = true;
                }
                this.hasShirkInsets = z;
                return;
            }
            if (freeformImeSource != null) {
                state.removeSource(freeformImeSource.getId());
            }
            if (imeShowing || imeOrSecImeShow) {
                VivoFreeformWindowManager.getInstance().dismissResizeGuideIfNeed();
            }
        } finally {
            state.removeSource(InsetsSource.ID_IME);
            state.removeSource(InsetsSource.ID_SEC_IME);
        }
    }

    public void setImeInsets(boolean show) {
        this.imeInsetsShow = show;
        if (!show && this.hasShirkInsets) {
            this.mWindowState.getRootTask().getVivoInjectInstance().setFreeformInsetsChanged(true);
            VSlog.d(TAG, "report freeform insets resize " + this.mWindowState);
            this.mWindowState.reportResized();
            this.mWindowState.getRootTask().getVivoInjectInstance().setFreeformInsetsChanged(false);
        }
    }

    public int getFreeformCaptionHeight() throws Resources.NotFoundException {
        if (VivoFreeformUtils.sIsPadDevice) {
            int height = this.mWmService.mContext.getResources().getDimensionPixelSize(51118699);
            return height;
        }
        int height2 = this.mWmService.mContext.getResources().getDimensionPixelSize(51118700);
        return height2;
    }

    public boolean skipReportDrawForVivoFreeform() {
        if (this.mWindowState.getDisplayContent() == null || this.mWindowState.getTask() == null || this.mWindowState.mWmService == null) {
            return false;
        }
        boolean isFoldSecondary = VivoFreeformUtils.isFoldDev() && "local:secondary".equals(this.mWindowState.getDisplayContent().getDisplayInfo().uniqueId);
        boolean isPhone = (VivoFreeformUtils.isFoldDev() || VivoFreeformUtils.sIsPadDevice) ? false : true;
        Task task = this.mWindowState.getTask();
        if (task.getTopMostActivity() == null || task.getTopMostActivity().mActivityComponent == null) {
            return false;
        }
        int requestedOrientation = task.getTopMostActivity().getRequestedOrientation();
        boolean isLandOrientation = requestedOrientation == 0 || requestedOrientation == 6 || requestedOrientation == 8 || requestedOrientation == 11;
        int sensorOrientation = this.mWindowState.mWmService.getSensorOrientation(this.mWindowState.getDisplayContent().mDisplayId);
        boolean isUnspecifiedOrientation = requestedOrientation == -1;
        boolean isLandSensorOrientation = sensorOrientation == 1 || sensorOrientation == 3;
        boolean isSpecialActivity = VivoFreeformUtil.SPECIAL_ACTIVITY_FOR_MAX_TRANSITION_FREEFORM.contains(task.getTopMostActivity().mActivityComponent.flattenToShortString());
        if (!this.mWindowState.isVisible() || this.mWindowState.getWindowingMode() != 1) {
            return false;
        }
        if ((!isFoldSecondary && !isPhone) || !this.mWindowState.mTransitionController.isLandscapeVivoFreeformAndInMaxTransition(this.mWindowState.getTask()) || this.mWindowState.getBounds().height() <= this.mWindowState.getBounds().width() || !isSpecialActivity) {
            return false;
        }
        if (!isLandOrientation && (!isLandSensorOrientation || !isUnspecifiedOrientation)) {
            return false;
        }
        VSlog.d(TAG, "skip report draw for : " + this.mWindowState);
        return true;
    }

    public int getCurrentSessionPid() {
        return this.mWindowState.mSession.mPid;
    }

    public ActivityRecord getActivityRecord() {
        return this.mWindowState.mActivityRecord;
    }

    public boolean isVisibleForPublic() {
        return this.mWindowState.isVisible();
    }

    public Rect getFrameForPublic() {
        return this.mWindowState.getFrame();
    }

    public int getDisplayIdForPublic() {
        return this.mWindowState.getDisplayId();
    }

    public int getOwningUidForPublic() {
        return this.mWindowState.getOwningUid();
    }

    public void appendWindowViewHierarchy(StringBuilder sb) {
        try {
            ByteTransferPipe pipe = new ByteTransferPipe();
            try {
                this.mWindowState.mClient.executeCommand("dump-view-hierarchy", (String) null, pipe.getWriteFd());
                String dump = new String(pipe.get());
                sb.append(dump);
                pipe.kill();
            } catch (Throwable th) {
                pipe.kill();
                throw th;
            }
        } catch (Exception e) {
            sb.append(e.getMessage());
        }
    }

    public boolean isLargeEnoughToEffectUserTouch() {
        int dw = this.mWindowState.getDisplayInfo().logicalWidth;
        int dh = this.mWindowState.getDisplayInfo().logicalHeight;
        WindowStateAnimator winAnim = this.mWindowState.mWinAnimator;
        if (winAnim != null && winAnim.getShown() && winAnim.mLastAlpha > 0.0f && !this.mWindowState.inFreeformWindowingMode() && !this.mWindowState.inVivoFreeformWindowingMode()) {
            Rect frame = this.mWindowState.getFrame();
            int windowWidth = frame.width();
            int windowHeight = frame.height();
            int midOfDisplayWidth = dw / 2;
            int midOfDisplayHeight = dh / 2;
            boolean touchable = (this.mWindowState.mAttrs.flags & 16) == 0;
            boolean trustedOverlay = this.mWindowState.mInputWindowHandle.isTrustedOverlay();
            if ((touchable || !trustedOverlay) && windowWidth * windowHeight >= midOfDisplayWidth * midOfDisplayHeight) {
                boolean exemptForTouchableRegion = false;
                boolean modal = (this.mWindowState.mAttrs.flags & 40) == 0;
                if (!modal && trustedOverlay) {
                    Region touchableRegion = this.mWindowState.mInputWindowHandle.getTouchableRegion();
                    Rect touchableRect = touchableRegion.getBounds();
                    int touchableWidth = touchableRect.width();
                    int touchableHeight = touchableRect.height();
                    int dw2 = midOfDisplayWidth * midOfDisplayHeight;
                    if (touchableWidth * touchableHeight < dw2) {
                        exemptForTouchableRegion = true;
                    }
                }
                return !exemptForTouchableRegion;
            }
        }
        return false;
    }

    public void dispatchTransparentWindowException(Bundle bundle) {
        try {
            this.mWindowState.mClient.dispatchTransparentWindowException(bundle);
        } catch (Exception e) {
            VLog.d(TAG, "dispatchTransparentWindowException cause exception: " + e);
        }
    }

    public InsetsState adjustImeSource(InsetsState state) {
        if (this.mWindowState.mActivityRecord == null || this.mWindowState.mStartingData != null) {
            return state;
        }
        boolean z = true;
        InsetsState copyState = new InsetsState(state, true);
        DisplayContent displayContent = this.mWindowState.getDisplayContent();
        InputTarget imeInputTarget = displayContent.getImeInputTarget();
        ActivityRecord imeInputTargetActivityRecord = imeInputTarget != null ? imeInputTarget.getActivityRecord() : null;
        boolean needImeSource = true;
        if (this.mWindowState.inSplitScreenWindowingMode() || this.mWindowState.mActivityRecord.isEmbedded() || this.mWindowState.getWindowingMode() == 86) {
            if (imeInputTargetActivityRecord != null && this.mWindowState.mActivityRecord != imeInputTargetActivityRecord) {
                z = false;
            }
            needImeSource = z;
        }
        if (this.mWindowState.mNeedImeSource != needImeSource) {
            this.mWindowState.mNeedImeSource = needImeSource;
            this.mWindowState.notifyInsetsChanged();
        }
        if (!needImeSource) {
            copyState.removeSource(InsetsSource.ID_IME);
            copyState.removeSource(InsetsSource.ID_SEC_IME);
        }
        return copyState;
    }

    public boolean promoteLayerOrderToImeInSplit() {
        Task topTask;
        return (this.mWindowState.mAttrs.type == 2005 || WindowManager.LayoutParams.isSystemAlertWindowType(this.mWindowState.mAttrs.type)) && this.mWmService.mAtmService != null && (this.mWmService.mAtmService.isSplitScreenModeActivated() || this.mWmService.mAtmService.isInVivoMultiLandsWindow(this.mWindowState.getDisplayId()) || (((topTask = this.mWmService.mAtmService.mRootWindowContainer.getTopFocusedTask()) != null && topTask.forAllLeafTaskFragments(new Predicate() { // from class: com.android.server.wm.VivoWindowStateImpl$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((TaskFragment) obj).isEmbeddedWithBoundsOverride();
            }
        })) || inputTargetInFixImeAnim())) && this.mWindowState != null && this.mWindowState.mActivityRecord == null && !winOrChildIsImeLayeringTarget(this.mWindowState) && this.mWindowState.getDisplayContent().mInputMethodWindow != null && this.mWindowState.getDisplayContent().mInputMethodWindow.compareTo(this.mWindowState) >= 0;
    }

    private boolean winOrChildIsImeLayeringTarget(WindowState win) {
        if (win.isImeLayeringTarget()) {
            return true;
        }
        for (int i = win.mChildren.size() - 1; i >= 0; i--) {
            WindowState childWindow = ((WindowState) win.mChildren.get(i)).asWindowState();
            if (childWindow != null && winOrChildIsImeLayeringTarget(childWindow)) {
                return true;
            }
        }
        return false;
    }

    private boolean inputTargetInFixImeAnim() {
        InputTarget target = this.mWindowState.getDisplayContent().getImeInputTarget();
        return (target == null || target.getWindowState() == null || !target.getWindowState().mAttrs.fixImeAnimForPad) ? false : true;
    }

    public boolean getScaleEnabled() {
        return this.mScaleEnabled;
    }

    public void setScaleEnabled(boolean scaleEnabled) {
        this.mScaleEnabled = scaleEnabled;
    }

    public float getScale() {
        return this.mScale;
    }

    public void transformFrameForMultiLandscape(int left, int top, Point outPoint, Point tmpPoint, WindowState ws) {
        if (ws.inVivoMagicWindowingMode() && VivoMultiLandsWindowService.getInstance(ws.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(ws.getDisplayId()).transformFrameForMultiLandscape(left, top, outPoint, tmpPoint, ws);
        }
    }

    public void setCornerRadiusForMultiLandscape(SurfaceControl sc, Rect rect) {
        if (VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId()).setCornerRadiusForMultiLandscape(this.mWindowState, sc, rect);
        }
    }

    public void reportWindowOpacityForMultilands(WindowState state, boolean isFromAppReport) {
        if (VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId()).reportWindowOpacityForMultilands(state, isFromAppReport);
        }
    }

    public boolean isMwScaleEnable() {
        Task task = this.mWindowState.getTask();
        if (task != null && VivoMwUtils.isEnabled(this.mWindowState.getDisplayId()) && task.getMultiLandsBoundsProvider() != null) {
            return task.getMultiLandsBoundsProvider().isScaleEnable();
        }
        return false;
    }

    public float getMwScaleRatio() {
        Task task = this.mWindowState.getTask();
        if (task != null && VivoMwUtils.isEnabled(this.mWindowState.getDisplayId()) && task.getMultiLandsBoundsProvider() != null) {
            return task.getMultiLandsBoundsProvider().getScaleRatio();
        }
        return 1.0f;
    }

    public boolean useWindowStateBounds(ActivityRecord record, Rect bounds) {
        if (VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId()).useWinBoundsForMultiLandscape(record, bounds);
        }
        return false;
    }

    public void createMagicWindowDimmer() {
        if (this.multiLandsWindowState != null) {
            this.multiLandsWindowState.createMagicWindowDimmer();
        }
    }

    public void destoryMagicWindowDimmer() {
        if (this.multiLandsWindowState != null) {
            this.multiLandsWindowState.destoryMagicWindowDimmer();
        }
    }

    public boolean hasMWDimmer() {
        if (this.multiLandsWindowState != null) {
            return this.multiLandsWindowState.hasMWDimmer();
        }
        return false;
    }

    public boolean isNeedMoveAnimation(WindowState windowState) {
        if (this.multiLandsWindowState != null) {
            return this.multiLandsWindowState.isNeedMoveAnimation(windowState);
        }
        return false;
    }

    public void stopMagicWindowDimmer() {
        if (this.multiLandsWindowState != null) {
            this.multiLandsWindowState.stopMagicWindowDimmer();
        }
    }

    public boolean updateMagicWindowDimmer() {
        if (this.multiLandsWindowState != null) {
            return this.multiLandsWindowState.updateMagicWindowDimmer();
        }
        return false;
    }

    public boolean isChangingMoveAnimSpecForMultiLands(int fromX, int toX, WindowState win) {
        if (VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId()).isChangingMoveAnimSpecForMultiLands(fromX, toX, win);
        }
        return false;
    }

    public void setScale(float scale) {
        this.mScale = scale;
    }

    public InsetsState adjustInsetsStateForMultiLandsIfNeed(InsetsState insetsState, WindowState windowState) {
        DisplayContent dc;
        if (!VivoMwUtils.isEnabled(windowState.getDisplayId()) || (dc = windowState.getDisplayContent()) == null) {
            return insetsState;
        }
        boolean isPackageEnableMultiLands = dc.mWmService.isPackageEnableMultiLands(this.mWindowState.getDisplayId(), windowState.getOwningPackage());
        boolean isEmbeddingScene = (windowState.mActivityRecord == null || windowState.mActivityRecord.getTask() == null || !windowState.mActivityRecord.getTask().hasChildInEmbeddingMode()) ? false : true;
        if (VivoMwUtils.IS_FOLD_SCREEN_DEVICE && ((isPackageEnableMultiLands || isEmbeddingScene) && !dc.isDefaultDisplaySecondScreen())) {
            int rotation = dc.getRotation();
            if (rotation == 1) {
                insetsState.removeSource(DisplayFrames.ID_DISPLAY_CUTOUT_LEFT);
            } else if (rotation == 3) {
                insetsState.removeSource(DisplayFrames.ID_DISPLAY_CUTOUT_RIGHT);
            }
        }
        insetsState.setCropNavForMultiLand(false);
        if (windowState.mActivityRecord != null && dc.getDisplayPolicy() != null && (windowState.inVivoMagicWindowingMode() || windowState.mActivityRecord.isEmbedded())) {
            adjustWindowCropNavForMW(insetsState, windowState, windowState.mAttrs.forRotation(dc.getRotation()), dc);
        }
        return insetsState;
    }

    private void adjustWindowCropNavForMW(InsetsState insetsState, WindowState win, WindowManager.LayoutParams attrs, DisplayContent dc) {
        VivoMultiLandsWindowService mwService = VivoMultiLandsWindowService.getInstance(win.getDisplayId());
        if (mwService != null && win.getTask() != null) {
            if (!win.mActivityRecord.inVivoMagicWindowingMode() || !mwService.isFullScreenActivity(win.mActivityRecord)) {
                if ((win.mActivityRecord.isEmbedded() && win.mActivityRecord.getWindowingMode() == 1) || mwService.getNavHeight() == 0) {
                    return;
                }
                if (win.getRootTask() != null && win.getRootTask().inVivoMultiTaskWindowingMode()) {
                    insetsState.setCropNavForMultiLand(false);
                    return;
                }
                if (dc.getDisplayPolicy().isEmbeddingScene(win)) {
                    insetsState.setCropNavForMultiLand(true);
                    return;
                }
                if (win.getDisplayContent().getDisplayPolicy().getNavBarPosition() == 1) {
                    if (mwService.isRtl()) {
                        if (!mwService.isSlave(win.mActivityRecord)) {
                            return;
                        }
                    } else if (!mwService.isMaster(win.mActivityRecord)) {
                        return;
                    }
                    insetsState.setCropNavForMultiLand(true);
                    return;
                }
                if (mwService.isFullScreenActivityInTaskBottom(win.mActivityRecord)) {
                    return;
                }
                int sysui = attrs.systemUiVisibility | attrs.subtreeSystemUiVisibility;
                boolean isSkipAdjustNav = (sysui & 512) != 0 && mwService.isMiddle(win.mActivityRecord);
                if (isSkipAdjustNav || mwService.isKeyguardLocked()) {
                    insetsState.setCropNavForMultiLand(false);
                } else {
                    insetsState.setCropNavForMultiLand(true);
                }
            }
        }
    }

    public void adjustTouchRegionForMagicWindowingMode(Rect outTmpRect) {
        VivoMultiLandsWindowService mws;
        if (this.mWindowState == null || !VivoMwUtils.isEnabled(this.mWindowState.getDisplayId()) || (mws = VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId())) == null || !this.mWindowState.inVivoMagicWindowingMode()) {
            return;
        }
        if (!VivoMwUtils.IS_TABLET) {
            outTmpRect.set(this.mWindowState.getBounds());
            return;
        }
        Task task = this.mWindowState.getTask();
        boolean isMiddle = task != null && task.isMiddle(this.mWindowState.mActivityRecord, (Rect) null);
        if (isMiddle && mws.getConfig() != null) {
            String packageName = this.mWindowState.mActivityRecord.packageName;
            boolean isScaled = mws.getConfig().isScaled(packageName);
            if (isScaled) {
                float scaleRatio = this.mWindowState.getMwScaleRatio();
                outTmpRect.left = -400;
                outTmpRect.top = 0;
                outTmpRect.right = (int) ((task.getBounds().right / scaleRatio) + 0.5d);
                outTmpRect.bottom = this.mWindowState.getBounds().bottom;
                return;
            }
            outTmpRect.set(task.getBounds());
            return;
        }
        outTmpRect.set(this.mWindowState.getBounds());
    }

    public void onStartingWindowExitAnimationDone() {
        VivoMultiLandsWindowService mws = VivoMultiLandsWindowService.getInstance(this.mWindowState.getDisplayId());
        ActivityRecord activity = this.mWindowState.mActivityRecord;
        if (mws == null || activity == null) {
            return;
        }
        mws.getUI().removeTasksHasSplashOrMiddleSnapshot(activity.getTask());
        boolean isUpdateMultiLandsUI = true;
        ActivityRecord topAr = activity.getTask().getTopActivity(false, true);
        ActivityRecord topMaster = mws.getActvityByPosition(activity, 1, 0);
        ActivityRecord topSlave = mws.getActvityByPosition(activity, 2, 0);
        if (!activity.inVivoMagicWindowingMode() || topAr == null || !topAr.isMasterOrSlaveForMultiLands(topAr) || (activity != topMaster && activity != topSlave)) {
            isUpdateMultiLandsUI = false;
        }
        if (isUpdateMultiLandsUI || mws.inDragFullscreenMode(activity.getTask())) {
            mws.updateMultiLandscapeUI(activity, false);
        }
    }

    public InsetsState adjustInsetsStateForFoldNotchIfNeed(InsetsState state, WindowState windowState) {
        if (!FOLDABLE) {
            return state;
        }
        boolean isInLandFullAppList = getIsInLandFullAppList();
        DisplayContent dc = windowState.getDisplayContent();
        if (isInLandFullAppList && !dc.isDefaultDisplaySecondScreen() && windowState.getWindowingMode() == 1) {
            VSlog.d(TAG, "adjustInsetsStateForFoldNotchIfNeed  isInAppList:" + isInLandFullAppList);
            int rotation = dc.getRotation();
            if (rotation == 1) {
                state.removeSource(ID_DISPLAY_CUTOUT_LEFT);
            } else if (rotation == 3) {
                state.removeSource(ID_DISPLAY_CUTOUT_RIGHT);
            }
        }
        if (this.mWindowState != null && (this.mWindowState.toString().contains("com.instagram.mainactivity.InstagramMainActivity") || this.mWindowState.toString().contains("com.instagram.modal.TransparentModalActivity"))) {
            VSlog.d(TAG, "remove cutout for ins");
            state.removeSource(ID_DISPLAY_CUTOUT_TOP);
        }
        return state;
    }

    public boolean isInLandFullAppList(String pkg, WindowManager.LayoutParams attrs) {
        if (attrs.keepFullScreen != 2) {
            return false;
        }
        boolean isSystemApp = true;
        ActivityRecord ac = this.mWindowState.mActivityRecord;
        if (ac != null && ac.info != null && ac.info.applicationInfo != null) {
            isSystemApp = ac.info.applicationInfo.isSystemApp() || ac.info.applicationInfo.isUpdatedSystemApp();
        }
        if (isSystemApp) {
            return false;
        }
        return true;
    }

    public boolean getIsInLandFullAppList() {
        return this.mIsInLandFullAppList;
    }

    public void dispatchWallpaperClientVisibility(boolean visible) {
        VSlog.v(TAG, "dispatchWallpaperClientVisibility " + visible + " orig = " + this.mWindowState.mToken.isClientVisible());
        if (!this.mWindowState.mToken.isClientVisible()) {
            return;
        }
        try {
            this.mWindowState.mClient.dispatchAppVisibility(visible);
        } catch (RemoteException e) {
        }
    }

    public boolean isTokenForceHidden() {
        return this.mWindowState.mActivityRecord == null && this.mWindowState.getDisplayContent().isFloatForceHidden(this.mWindowState.mToken);
    }

    public void startWindowAnimationBoost(int duration) {
        if (duration <= 0 || duration >= 1000) {
            VSlog.i(TAG, "startWindowAnimationBoost duration is too long" + duration);
        } else {
            this.mPerfAnim.perfLockAcquireAsync(duration, new int[]{-268172288, 3});
        }
    }

    public void adjustTouchRegionForSplitCompatMode(Rect outTmpRect) {
        if (this.mWindowState == null || !VivoMwUtils.IS_FOLD_SCREEN_DEVICE || this.mWindowState.getDisplayContent() == null || this.mWindowState.getDisplayContent().isDefaultDisplaySecondScreen() || this.mWindowState.getTask() == null || !this.mWindowState.inSplitScreenWindowingMode() || !this.mWindowState.mActivityRecord.inSplitScreenCompatMode()) {
            return;
        }
        Rect activityBounds = this.mWindowState.mActivityRecord.getBounds();
        Rect taskBounds = this.mWindowState.getTask().getBounds();
        if (activityBounds.left == taskBounds.left) {
            return;
        }
        if (this.mWindowState.mInvGlobalScale != 1.0f) {
            float scaleWidth = (outTmpRect.width() * this.mWindowState.mInvGlobalScale) + 0.5f;
            outTmpRect.left = (int) (taskBounds.left + ((taskBounds.width() - scaleWidth) / 2.0f));
            outTmpRect.right = (int) (outTmpRect.left + scaleWidth);
            return;
        }
        outTmpRect.set(taskBounds);
    }

    /* JADX WARN: Removed duplicated region for block: B:63:0x013e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void showOrHideGradientBlurImmerseIfNeed(android.view.SurfaceControl.Transaction r20, android.view.SurfaceControl r21, boolean r22) {
        /*
            Method dump skipped, instructions count: 548
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWindowStateImpl.showOrHideGradientBlurImmerseIfNeed(android.view.SurfaceControl$Transaction, android.view.SurfaceControl, boolean):void");
    }

    void showGradientBlurImmerse(SurfaceControl.Transaction t, SurfaceControl sc, int chinFlag, int vivoFlag, Point offset, boolean nowInNightMode, int realHeight) {
        if (sc != null && sc.isValid()) {
            int defaultColor = getDefaultNavColorConsideringNightMode(nowInNightMode);
            VSlog.i(TAG, "show BlurImmerse: " + this.mWindowState.toString() + ", show : " + this.mHasShowGradientBlurImmerse + ", last frame: " + this.mLastImmerseFrame.toString() + ", frame: " + this.mWindowState.getFrame().toString() + ", SurfaceInsets: " + this.mWindowState.mLastSurfaceInsets.toString() + ", offset: " + offset.toString() + ", chinFlag: " + chinFlag + ", flag: " + vivoFlag + ", nowInNightMode: " + nowInNightMode + ", defaultColor=0x" + Integer.toHexString(defaultColor) + ", realHeight: " + realHeight);
            this.mHasShowGradientBlurImmerse = true;
            this.mLastImmerseFrame.set(this.mWindowState.getFrame());
            this.mLastInNightMode = nowInNightMode;
            t.setChinEffect(sc, chinFlag, this.mWindowState.mLastSurfaceInsets, offset, defaultColor, realHeight);
            return;
        }
        VSlog.w(TAG, "show BlurImmerse failed");
    }

    boolean checkIsInNightMode() {
        if (this.mWindowState.getAttrs().nightMode == 1) {
            try {
                IVivoNightModeManager iNm = NightModeController.getInstance().getNightModeService();
                if (NightModeController.getInstance().isSupportVivoNightMode() && NightModeController.getInstance().isNightMode()) {
                    return !iNm.isDisableNightMode(this.mWindowState.getAttrs().packageName);
                }
                return false;
            } catch (Exception e) {
                return false;
            }
        }
        return false;
    }

    int getDefaultNavColorConsideringNightMode(boolean nowInNightMode) {
        int defaultColor = NavigationBarPolicy.DEFAULT_COLOR;
        if (this.mShouldApplyNavColor && this.mChinbarType == this.CHINBAR_SOLID_COLOR && this.mNavUseLastColor && this.mLastInNightMode == nowInNightMode) {
            int defaultColor2 = this.mNavColor;
            VSlog.d(TAG, "use last color. mNavColor=0x" + Integer.toHexString(this.mNavColor) + " this=" + this.mWindowState.toString());
            return defaultColor2;
        }
        if (nowInNightMode) {
            return NightModeUtils.invertStatusbarColor(defaultColor);
        }
        return defaultColor;
    }

    void hideGradientBlurImmerse(SurfaceControl.Transaction t, SurfaceControl sc) {
        if (this.mHasShowGradientBlurImmerse) {
            VSlog.i(TAG, "hide BlurImmerse: " + this.mWindowState.toString());
            this.mHasShowGradientBlurImmerse = false;
            if (sc != null && sc.isValid()) {
                t.setChinEffect(sc, 0);
            }
        }
    }

    public InsetsState adjustInsetsStateForImmerserRotation(InsetsState insetsState, WindowToken token) {
        this.mIsNotRaiseGesture = false;
        if (SUPPORT_IMMERSIVE_V2 && isHomeIndicatorOn() && !hasTaskBarAndVisible() && this.mWindowState.getDisplayContent().getDisplayPolicy().getBottomGestureBarSource() != null && token != null && (token.getFixedRotationTransformAppRotation() == 1 || token.getFixedRotationTransformAppRotation() == 3)) {
            this.mIsNotRaiseGesture = true;
            int i = insetsState.sourceSize() - 1;
            while (true) {
                if (i < 0) {
                    break;
                }
                InsetsSource source = insetsState.sourceAt(i);
                if (source.getId() != this.mWindowState.getDisplayContent().getDisplayPolicy().getBottomGestureBarSource().getId()) {
                    i--;
                } else {
                    insetsState.removeSource(source.getId());
                    break;
                }
            }
        }
        return insetsState;
    }

    public InsetsState adjustInsetsStateForImmerserInsets(InsetsState insetsState, IWindow client) {
        String navPolicyV2;
        String str;
        this.mIsNotRaiseGesture = false;
        if (!SUPPORT_IMMERSIVE_V2 || !isHomeIndicatorOn() || hasTaskBarAndVisible()) {
            return insetsState;
        }
        if (!this.mAlreadyGetPolicy) {
            String res = this.mWmService.getNavigationBarPolicy(client);
            String[] policyArray = res.split("/");
            String strValueOf = "";
            if (policyArray != null && policyArray.length > 0) {
                navPolicyV2 = policyArray[0];
            } else {
                navPolicyV2 = "";
            }
            String[] policyStyleArray = navPolicyV2.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            if (policyStyleArray != null && policyStyleArray.length > 0) {
                str = policyStyleArray[0];
            } else {
                str = "";
            }
            this.mNavColorPolicyV2 = str;
            String navStyleForPolicy = (policyStyleArray == null || policyStyleArray.length <= 1) ? "" : policyStyleArray[1];
            if (navStyleForPolicy != null && navStyleForPolicy.length() == 7) {
                strValueOf = String.valueOf(navStyleForPolicy.charAt(6));
            }
            this.mNavStyle = strValueOf;
            this.mNavUseLastColor = navPolicyV2.contains("userLastColor");
            this.mAlreadyGetPolicy = true;
        }
        int sysUiFlag = this.mWindowState.mAttrs.systemUiVisibility | this.mWindowState.mAttrs.subtreeSystemUiVisibility;
        if (this.mWindowState.getDisplayContent().getDisplayPolicy().getBottomGestureBarSource() != null && (("IMMERSE_V2".equals(this.mNavColorPolicyV2) && "3".equals(this.mNavStyle) && this.mWindowState.mAttrs.type == 1) || this.mWindowState.getWindowConfiguration().getRotation() == 1 || this.mWindowState.getWindowConfiguration().getRotation() == 3 || ((sysUiFlag & 2) != 0 && (this.mWindowState.toString().contains("tv.danmaku.bili/tv.danmaku.bili.MainActivityV2") || this.mWindowState.toString().contains("com.xs.fm/com.dragon.read.reader.ReaderActivity") || this.mWindowState.toString().contains("com.baidu.apollo.go/com.baidu.adt.hmi.taxihailingandroid.web.WebViewActivity") || "com.iqoo.engineermode".equals(this.mWindowState.mAttrs.packageName))))) {
            boolean hasVisibleIme = false;
            for (int i = insetsState.sourceSize() - 1; i >= 0; i--) {
                InsetsSource source = insetsState.sourceAt(i);
                if (source.getType() == WindowInsets.Type.ime() && source.isVisible() && !source.getFrame().isEmpty()) {
                    hasVisibleIme = true;
                }
            }
            this.mIsNotRaiseGesture = !hasVisibleIme;
            int i2 = insetsState.sourceSize() - 1;
            while (true) {
                if (i2 < 0 || hasVisibleIme) {
                    break;
                }
                InsetsSource source2 = insetsState.sourceAt(i2);
                if (source2.getId() == this.mWindowState.getDisplayContent().getDisplayPolicy().getBottomGestureBarSource().getId()) {
                    insetsState.removeSource(source2.getId());
                    break;
                }
                i2--;
            }
        }
        return insetsState;
    }

    /* JADX WARN: Removed duplicated region for block: B:15:0x0028  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isSystemApp() {
        /*
            r3 = this;
            r0 = 0
            com.android.server.wm.WindowState r1 = r3.mWindowState     // Catch: java.lang.Exception -> L2b
            com.android.server.wm.ActivityRecord r1 = r1.mActivityRecord     // Catch: java.lang.Exception -> L2b
            if (r1 == 0) goto L2c
            android.content.pm.ActivityInfo r2 = r1.info     // Catch: java.lang.Exception -> L2b
            if (r2 == 0) goto L2c
            android.content.pm.ActivityInfo r2 = r1.info     // Catch: java.lang.Exception -> L2b
            android.content.pm.ApplicationInfo r2 = r2.applicationInfo     // Catch: java.lang.Exception -> L2b
            if (r2 == 0) goto L2c
            android.content.pm.ActivityInfo r2 = r1.info     // Catch: java.lang.Exception -> L2b
            android.content.pm.ApplicationInfo r2 = r2.applicationInfo     // Catch: java.lang.Exception -> L2b
            boolean r2 = r2.isSystemApp()     // Catch: java.lang.Exception -> L2b
            if (r2 != 0) goto L28
            android.content.pm.ActivityInfo r2 = r1.info     // Catch: java.lang.Exception -> L2b
            android.content.pm.ApplicationInfo r2 = r2.applicationInfo     // Catch: java.lang.Exception -> L2b
            boolean r2 = r2.isUpdatedSystemApp()     // Catch: java.lang.Exception -> L2b
            if (r2 == 0) goto L26
            goto L28
        L26:
            r2 = 0
            goto L29
        L28:
            r2 = 1
        L29:
            r0 = r2
            goto L2c
        L2b:
            r1 = move-exception
        L2c:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoWindowStateImpl.isSystemApp():boolean");
    }

    private boolean hasTaskBarAndVisible() {
        if (this.mWindowState.getDisplayContent() != null && this.mWindowState.getDisplayContent().getDisplayPolicy() != null && this.mWindowState.getDisplayContent().getDisplayPolicy().getTaskBarSource() != null && this.mWindowState.getDisplayContent().getDisplayPolicy().getTaskBarSource().isVisible() && this.mWindowState.getDisplayContent().getDisplayPolicy().getTaskBarSource().getFrame().height() != 0) {
            return true;
        }
        return false;
    }

    public InsetsState adjustInsetsStateForInput(InsetsState insetsState) {
        if (this.mWindowState != null && this.mWindowState.mAttrs.type == 2011) {
            WindowState statusBar = this.mWindowState.getDisplayContent().getDisplayPolicy().getStatusBar();
            InsetsSourceProvider provider = statusBar != null ? statusBar.getControllableInsetProvider() : null;
            int i = insetsState.sourceSize() - 1;
            while (true) {
                if (i < 0) {
                    break;
                }
                if (insetsState.sourceAt(i).getType() != WindowInsets.Type.statusBars()) {
                    i--;
                } else if (provider != null && provider.getFakeControlTarget() == null && provider.getControlTarget() != null && !provider.getControlTarget().isRequestedVisible(WindowInsets.Type.statusBars())) {
                    insetsState.sourceAt(i).setVisible(false);
                    VSlog.i(TAG, "adjustInsetsStateForInput status bar insets visible set false. this:" + this.mWindowState.toString());
                }
            }
        }
        return insetsState;
    }
}
