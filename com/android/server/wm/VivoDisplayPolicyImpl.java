package com.android.server.wm;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Region;
import android.multidisplay.MultiDisplayManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Debug;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.VivoMwUtils;
import android.view.InsetsSource;
import android.view.WindowLayout;
import android.view.WindowManager;
import android.window.ClientWindowFrames;
import com.android.internal.policy.DrawableUtils;
import com.android.internal.policy.NavigationBarPolicy;
import com.android.internal.statusbar.IStatusBarService;
import com.android.internal.view.AppearanceRegion;
import com.android.server.LocalServices;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.android.server.multilandswin.config.VivoMultiLandsSpecialListManager;
import com.android.server.policy.VivoRatioControllerUtilsImpl;
import com.android.server.policy.WindowManagerPolicy;
import com.vivo.services.touchscreen.SideSimple;
import com.vivo.services.vboost.VBoostConstants;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import vivo.app.VivoFrameworkFactory;
import vivo.app.nightmode.IVivoNightModeManager;
import vivo.app.nightmode.NightModeController;
import vivo.app.vivocast.VivoCastManager;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDisplayPolicyImpl implements IVivoDisplayPolicy {
    private static final String CONFIG_URI_SOGOU_SWITCH = "content://com.sohu.sogou.inputmethod.gameprovider/switch";
    private static final int DETECTED_DIALOG_TYPE_NONE = 0;
    private static final int DETECTED_DIALOG_TYPE_NORMAL = 1;
    private static final int DETECTED_DIALOG_TYPE_UPSLIDE_OR_FULLSCREEN = 2;
    private static final String DIMLAYER_HOST_NAME = "WindowedMagnification:";
    private static final int MSG_NOTIFY_FULLSCREEN_CHANGE = 101;
    static final int NOTIFY_SYSTEMUI_REASON_UPDATA_COLOR = 1;
    static final String TAG = "VivoDisplayPolicyImpl";
    private WindowState mBottomGestureBar;
    private Context mContext;
    private WindowState mDimmingWindowState;
    private boolean mForcingShowNavBarForSecureMethod;
    private final Handler mHandler;
    private boolean mIsPerfBoostFlingAcquired;
    private int mLastFullscreenTaskSysUiAppearanceForFreeform;
    private boolean mLastIsGame;
    private String mLastTopAppName;
    private WindowManagerPolicy mPhoneWindowManager;
    private DisplayPolicy mPolicy;
    private WindowManagerService mService;
    private WindowState mSmartIsland;
    private int mSogouImeGameSwitchEnable;
    private SogouImeGameSwitchObserver mSogouImeGameSwitchObserver;
    private WindowState mTaskBar;
    private InsetsSource mTaskBarSource;
    private VivoFoldRebootUtilImpl mVivoFoldRebootUtilImpl;
    boolean mVivoHasNavBar;
    private VivoRatioControllerUtilsImpl mVivoRatioControllerUtils;
    private WindowState mVivoStatusBar;
    private VivoSwipeObserver mVivoSwipeObserver;
    private WindowState mWinResponsibleForGesture;
    private static boolean sDEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static boolean SCROLL_BOOST_SS_ENABLE = false;
    private static boolean SILKY_SCROLLS_ENABLE = false;
    private static final boolean SUPPORT_IMMERSIVE_V2 = FtFeature.isFeatureSupport("vivo.software.immersive.v2");
    public static boolean IS_VOS = FtBuild.getOsName().equals("vos");
    static final Rect mTmpRatioSwitchFrame = new Rect();
    private static final ClientWindowFrames sTmpClientFrames = new ClientWindowFrames();
    int mLastIconColor = -2;
    int mLastKeyguardisShowing = -2;
    int mLastStatusBarColor = -2;
    int mLastNavBarColor = -2;
    int mLastRatioViewState = 3;
    int mHiddenKGDelayTimes = -2;
    boolean mForceShowNavBar = false;
    boolean mInputmethodTop = false;
    boolean mSystemDialogTop = false;
    boolean mLastInputmethodTop = false;
    int mLastHomeIndicatorState = -1;
    String mLastTopAppPkgName = "";
    int mDialogTopType = 0;
    WindowManager.LayoutParams mDialogTopAttrs = null;
    WindowState mDialogTopWindow = null;
    boolean mSwipeGestureForStatusBar = false;
    boolean mPendingSwipeHideForStatusBar = false;
    boolean mSwipeGestureForNavBar = false;
    boolean mPendingSwipeHideForNavBar = false;
    WindowState mTopFullWin = null;
    WindowState mLastTopFullWin = null;
    WindowState mBottomFullWin = null;
    WindowState mLastBottomFullWin = null;
    boolean mSwipeFromTopGesture = false;
    boolean mPendingSwipeHide = false;
    private WindowState mLastWinForSysUiVis = null;
    private boolean mVivoChangeNavPosition = true;
    boolean mVivoForceHideNavBar = false;
    private final ArrayList<ForceHideNavBarToken> mForceHideNavBarTokens = new ArrayList<>();
    boolean mLastInLight = false;
    int mLastBottomCoverColor = 0;
    private final ArrayList<WindowState> mOtherFullOpaqueWindows = new ArrayList<>();
    AbsVivoPerfManager mPerfBoostDrag = null;
    AbsVivoPerfManager mPerfBoostFling = null;
    AbsVivoPerfManager mPerfBoostPrefling = null;
    AbsVivoPerfManager mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
    WindowState mNavBarColorWindowCandidate = null;
    WindowState mLastmNavBarColorWindowCandidate = null;
    boolean mLastEnableRegionSample = false;
    private InsetsSource mBottomGestureBarSource = null;
    private boolean mLastKeyguardShowing = false;
    private final ArrayList<Integer> navColors = new ArrayList<>();
    private boolean mEnableRegionSample = false;
    private boolean mLastStatusVisible = true;
    private boolean mNeedUpdateForFocusGained = true;
    private boolean ARDBG = SystemProperties.getBoolean("persist.vivopolicy.debug", false);
    private final Rect mRestrictedFrame = new Rect();
    private final Rect mTmpRect = new Rect();
    private final WindowLayout mWindowLayout = new WindowLayout();
    private DisplayFrames mDisplayFrames = null;
    WindowState mRatioSwitch = null;
    private WindowState mCurrentTopFullWin = null;
    private int mCurDisplayRotation = -1;
    private Rect mLastTopWinBounds = new Rect();
    private int mFreeformIndicatorWidth = 0;
    private int mCaptionHeight = 0;

    private class VivoPolicyHandler extends Handler {
        VivoPolicyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 101:
                    Settings.System.putIntForUser(VivoDisplayPolicyImpl.this.mContext.getContentResolver(), "vivo_fullscreen_flag", msg.arg1, -2);
                    break;
            }
        }
    }

    public VivoDisplayPolicyImpl(DisplayPolicy policy, WindowManagerService service, WindowManagerPolicy manager, Context context, final Handler handler, boolean isDefaultDisplay) throws Resources.NotFoundException {
        this.mPolicy = policy;
        this.mService = service;
        this.mPhoneWindowManager = manager;
        this.mContext = context;
        this.mHandler = new VivoPolicyHandler(handler.getLooper());
        if (isDefaultDisplay) {
            Message msg = this.mHandler.obtainMessage(101, 0, 0);
            msg.sendToTarget();
        }
        int displayId = this.mPolicy.getDisplayId();
        if (displayId == 0) {
            handler.post(new Runnable() { // from class: com.android.server.wm.VivoDisplayPolicyImpl$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$new$0(handler);
                }
            });
        }
        initFreeformConstants(context);
        this.mVivoRatioControllerUtils = VivoRatioControllerUtilsImpl.getInstance();
        if (isDefaultDisplay) {
            this.mVivoRatioControllerUtils.init(this.mContext, handler, service, isDefaultDisplay);
        }
        if (this.mPerf != null) {
            SCROLL_BOOST_SS_ENABLE = Boolean.parseBoolean(this.mPerf.perfGetProp("vendor.perf.gestureflingboost.enable", "true"));
            SILKY_SCROLLS_ENABLE = Boolean.parseBoolean(this.mPerf.perfGetProp("ro.vendor.perf.ss", "false"));
        }
        this.mVivoFoldRebootUtilImpl = VivoFoldRebootUtilImpl.getInstance();
        if (isDefaultDisplay) {
            this.mVivoFoldRebootUtilImpl.init(this.mContext, handler, isDefaultDisplay);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(Handler handler) {
        this.mVivoSwipeObserver = new VivoSwipeObserver(handler);
        this.mVivoSwipeObserver.observe();
        this.mSogouImeGameSwitchObserver = new SogouImeGameSwitchObserver(handler);
        this.mSogouImeGameSwitchObserver.observe();
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public WindowState getTaskBar() {
        return this.mTaskBar;
    }

    public InsetsSource getTaskBarSource() {
        return this.mTaskBarSource;
    }

    public WindowState getSmartIsland() {
        return this.mSmartIsland;
    }

    public InsetsSource getBottomGestureBarSource() {
        return this.mBottomGestureBarSource;
    }

    public boolean addWindowLw(WindowState win) {
        win.getProcess().markFloatWindow(win, true);
        if (!this.mService.getIsVosProduct() ? "com.vivo.upslide".equals(win.getAttrs().packageName) : "com.android.systemui".equals(win.getAttrs().packageName)) {
            if (win.getWindowTag().toString().contains(SideSimple.GESTURE_BOTTOM)) {
                this.mBottomGestureBar = win;
                if (!this.mService.getIsVosProduct()) {
                    InsetsSourceProvider provider = this.mBottomGestureBar.getControllableInsetProvider();
                    this.mBottomGestureBarSource = provider != null ? provider.getSource() : null;
                }
            }
        }
        if ("com.android.systemui".equals(win.getAttrs().packageName) && win.getWindowTag().toString().equals("FlipSystemUIWindow")) {
            this.mVivoStatusBar = win;
        }
        this.mPolicy.mDisplayContent.bindWindowToActivityRecordIfNeeded(win);
        if (("com.bbk.launcher2".equals(win.getAttrs().packageName) || "com.android.launcher3".equals(win.getAttrs().packageName)) && win.getWindowTag().toString().equals("Taskbar")) {
            this.mTaskBar = win;
            InsetsSourceProvider provider2 = this.mTaskBar.getControllableInsetProvider();
            this.mTaskBarSource = provider2 != null ? provider2.getSource() : null;
        }
        if ("SystemUI".equals(win.getAttrs().packageName) && win.getWindowTag().toString().equals("SmartIsland")) {
            this.mSmartIsland = win;
        }
        switch (win.getAttrs().type) {
            case VBoostConstants.EVENT_ID_MAX /* 2999 */:
                if (this.mRatioSwitch != null) {
                    return false;
                }
                this.mRatioSwitch = win;
                VSlog.d(TAG, "DEBUG_RATIOSWITCH:prepareAddWindowLw mRatioSwitch=" + this.mRatioSwitch);
            default:
                return true;
        }
    }

    public WindowState getBottomGestureBar() {
        if (!this.mService.getIsVosProduct()) {
            if (this.mVivoHasNavBar) {
                return null;
            }
            return this.mBottomGestureBar;
        }
        int mode = this.mService.getVivoNavBarMode();
        if (mode != 0) {
            return this.mPolicy.mNavigationBar;
        }
        return null;
    }

    public WindowState getVivoStatusBar() {
        if (this.mPolicy.getDisplayId() == 1 && "flip".equals(FtDeviceInfo.getDeviceType())) {
            return this.mVivoStatusBar;
        }
        return this.mPolicy.getStatusBar();
    }

    public void removeWindowLw(WindowState win) {
        win.getProcess().markFloatWindow(win, false);
        if (win.getAttrs().type > 2000) {
            this.mPolicy.mDisplayContent.notifyWindowRemoved(win);
        }
        if (this.mRatioSwitch == win) {
            this.mRatioSwitch = null;
            return;
        }
        if (this.mBottomGestureBar == win) {
            this.mBottomGestureBar = null;
            this.mBottomGestureBarSource = null;
        } else {
            if (this.mVivoStatusBar == win) {
                this.mVivoStatusBar = null;
                return;
            }
            if (this.mTaskBar == win) {
                this.mTaskBar = null;
                this.mTaskBarSource = null;
            } else if (this.mSmartIsland == win) {
                this.mSmartIsland = null;
            }
        }
    }

    public void beginPostLayoutPolicyLw() {
        this.mInputmethodTop = false;
        this.mForceShowNavBar = false;
        this.mDialogTopType = 0;
        this.mDialogTopAttrs = null;
        this.mDialogTopWindow = null;
        if (this.mTopFullWin != null) {
            this.mLastTopFullWin = this.mTopFullWin;
            this.mTopFullWin = null;
        }
        if (this.mBottomFullWin != null) {
            this.mLastBottomFullWin = this.mBottomFullWin;
            this.mBottomFullWin = null;
        }
        beginSystemUIColor();
        this.mDimmingWindowState = null;
        this.mOtherFullOpaqueWindows.clear();
        if (this.mNavBarColorWindowCandidate != null) {
            this.mLastmNavBarColorWindowCandidate = this.mNavBarColorWindowCandidate;
            this.mNavBarColorWindowCandidate = null;
        }
    }

    public void applyPostLayoutPolicyLw(WindowState win, WindowManager.LayoutParams attrs) {
        if (this.mDimmingWindowState == null && attrs.dimAmount > 0.001f && (attrs.flags & 2) != 0 && win.getWindowingMode() == 1) {
            String str = win.getDimmer().getHost() + "";
            if (str.contains(DIMLAYER_HOST_NAME) && win.showToCurrentUser()) {
                this.mDimmingWindowState = win;
            }
        }
        applySystemUIColor(win, attrs);
    }

    public int finishPostLayoutPolicyLw() {
        applySystemUiNotify();
        updateRatioView();
        return 0;
    }

    public void beginLayoutLw(DisplayFrames displayFrames) {
        this.mDisplayFrames = displayFrames;
        layoutRatioView(displayFrames);
    }

    public boolean layoutWindowLw(WindowState win, WindowState attached) {
        if (this.ARDBG) {
            VSlog.d(TAG, "DEBUG_ASPECT_RATIO:layoutWindowLw win=" + win + " attached=" + attached);
        }
        if (win == this.mRatioSwitch) {
            return true;
        }
        return false;
    }

    public void dump(String prefix, PrintWriter pw) {
        pw.print(prefix);
        pw.print("mVivoHasNavBar=");
        pw.println(this.mVivoHasNavBar);
        pw.print(prefix);
        pw.print("mVivoForceHideNavBar=");
        pw.println(this.mVivoForceHideNavBar);
        if (this.mForceHideNavBarTokens.size() > 0) {
            pw.print(prefix);
            pw.println("ForceHideNavBarTokens:");
            for (int i = 0; i < this.mForceHideNavBarTokens.size(); i++) {
                pw.print(prefix);
                pw.print(prefix);
                pw.println(this.mForceHideNavBarTokens.get(i));
            }
        }
    }

    public void setInputmethodTop(boolean inputmethodTop) {
        this.mInputmethodTop = inputmethodTop;
    }

    public int adjustLightStatusBarAppearance(int appearance, WindowState win) {
        boolean noLimit = "com.android.incallui/com.android.incallui.InCallActivity".equals(win.getAttrs().getTitle().toString());
        if ((appearance & 8) != 0 && win.getAttrs().nightMode == 1) {
            try {
                IVivoNightModeManager iNm = NightModeController.getInstance().getNightModeService();
                if (NightModeController.getInstance().isSupportVivoNightMode() && NightModeController.getInstance().isNightMode()) {
                    if (!iNm.isDisableNightMode(win.getAttrs().packageName) && !noLimit) {
                        appearance &= -9;
                    }
                }
            } catch (Exception e) {
            }
        }
        VivoCastManagerInternal.get().notifyLightStatusBarAppearanceIfNeeded(win, appearance);
        return appearance;
    }

    /* JADX WARN: Removed duplicated region for block: B:103:0x01d1  */
    /* JADX WARN: Removed duplicated region for block: B:116:0x0203  */
    /* JADX WARN: Removed duplicated region for block: B:124:0x0228  */
    /* JADX WARN: Removed duplicated region for block: B:127:0x0236  */
    /* JADX WARN: Removed duplicated region for block: B:132:0x0252  */
    /* JADX WARN: Removed duplicated region for block: B:137:0x027b  */
    /* JADX WARN: Removed duplicated region for block: B:141:0x028c A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:144:0x0291  */
    /* JADX WARN: Removed duplicated region for block: B:145:0x0294  */
    /* JADX WARN: Removed duplicated region for block: B:148:0x02a1  */
    /* JADX WARN: Removed duplicated region for block: B:165:0x02f0  */
    /* JADX WARN: Removed duplicated region for block: B:207:0x0372  */
    /* JADX WARN: Removed duplicated region for block: B:208:0x0377  */
    /* JADX WARN: Removed duplicated region for block: B:211:0x038a  */
    /* JADX WARN: Removed duplicated region for block: B:215:0x0398  */
    /* JADX WARN: Removed duplicated region for block: B:218:0x039d  */
    /* JADX WARN: Removed duplicated region for block: B:220:0x03a3 A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:233:0x03be  */
    /* JADX WARN: Removed duplicated region for block: B:234:0x03c0  */
    /* JADX WARN: Removed duplicated region for block: B:237:0x03c5  */
    /* JADX WARN: Removed duplicated region for block: B:241:0x03d5  */
    /* JADX WARN: Removed duplicated region for block: B:245:0x03e8  */
    /* JADX WARN: Removed duplicated region for block: B:246:0x03ea  */
    /* JADX WARN: Removed duplicated region for block: B:249:0x03f7  */
    /* JADX WARN: Removed duplicated region for block: B:256:0x0415  */
    /* JADX WARN: Removed duplicated region for block: B:260:0x041d  */
    /* JADX WARN: Removed duplicated region for block: B:263:0x0426  */
    /* JADX WARN: Removed duplicated region for block: B:264:0x0428  */
    /* JADX WARN: Removed duplicated region for block: B:267:0x0432  */
    /* JADX WARN: Removed duplicated region for block: B:268:0x0436  */
    /* JADX WARN: Removed duplicated region for block: B:271:0x043e  */
    /* JADX WARN: Removed duplicated region for block: B:272:0x0444  */
    /* JADX WARN: Removed duplicated region for block: B:275:0x0458  */
    /* JADX WARN: Removed duplicated region for block: B:276:0x05f2  */
    /* JADX WARN: Removed duplicated region for block: B:288:0x0650 A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:312:0x068a  */
    /* JADX WARN: Removed duplicated region for block: B:315:0x06b0  */
    /* JADX WARN: Removed duplicated region for block: B:316:0x06c9  */
    /* JADX WARN: Removed duplicated region for block: B:319:0x06f5  */
    /* JADX WARN: Removed duplicated region for block: B:320:0x06fc  */
    /* JADX WARN: Removed duplicated region for block: B:50:0x00d1  */
    /* JADX WARN: Removed duplicated region for block: B:81:0x014e A[Catch: Exception -> 0x01a5, TryCatch #3 {Exception -> 0x01a5, blocks: (B:66:0x0117, B:68:0x011f, B:81:0x014e, B:86:0x015c, B:88:0x0163, B:85:0x0158, B:73:0x0130, B:75:0x0136, B:77:0x013e), top: B:329:0x0117 }] */
    /* JADX WARN: Removed duplicated region for block: B:84:0x0156  */
    /* JADX WARN: Removed duplicated region for block: B:85:0x0158 A[Catch: Exception -> 0x01a5, TryCatch #3 {Exception -> 0x01a5, blocks: (B:66:0x0117, B:68:0x011f, B:81:0x014e, B:86:0x015c, B:88:0x0163, B:85:0x0158, B:73:0x0130, B:75:0x0136, B:77:0x013e), top: B:329:0x0117 }] */
    /* JADX WARN: Removed duplicated region for block: B:88:0x0163 A[Catch: Exception -> 0x01a5, TRY_LEAVE, TryCatch #3 {Exception -> 0x01a5, blocks: (B:66:0x0117, B:68:0x011f, B:81:0x014e, B:86:0x015c, B:88:0x0163, B:85:0x0158, B:73:0x0130, B:75:0x0136, B:77:0x013e), top: B:329:0x0117 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void applySystemUiNotify() {
        /*
            Method dump skipped, instructions count: 1800
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoDisplayPolicyImpl.applySystemUiNotify():void");
    }

    private void notifySystemUI(int reason, Bundle infos) {
        if (this.mPolicy.mStatusBar == null) {
            return;
        }
        try {
            IStatusBarService statusbar = this.mPhoneWindowManager.getStatusBarService();
            if (statusbar != null) {
                if (sDEBUG) {
                    VSlog.d(TAG, "DEBUG_SYSTEMUI: notifySystemUI fired infos=" + infos);
                }
                statusbar.notifyInfo(reason, infos);
            }
        } catch (RemoteException e) {
        }
    }

    private void beginSystemUIColor() {
        this.navColors.clear();
        this.mEnableRegionSample = false;
        this.mWinResponsibleForGesture = this.mPolicy.mDisplayContent.getWindowContainerForGesture((WindowState) null);
    }

    private void applySystemUIColor(WindowState win, WindowManager.LayoutParams attrs) {
        if (this.mEnableRegionSample) {
            return;
        }
        if (this.mWinResponsibleForGesture != null && this.mWinResponsibleForGesture.getTask() != win.getTask()) {
            if (WindowManagerDebugConfig.DEBUG) {
                VSlog.i(TAG, "applySystemUIColor, skip win = " + win + ", return as task different");
                return;
            }
            return;
        }
        if (!NavigationBarPolicy.hasNavigationBarWindow(win, attrs) && (attrs.flags & 2) == 0) {
            return;
        }
        int shouldApply = win.shouldApplyNavColor(this.mWinResponsibleForGesture);
        if (shouldApply == NavigationBarPolicy.APPLY_COLOR_NONE) {
            if (WindowManagerDebugConfig.DEBUG) {
                VSlog.i(TAG, "applySystemUIColor, skip win = " + win + ", color = " + Integer.toHexString(win.getWindowNavColor()) + ", shouldApply = " + win.shouldApplyNavColor(this.mWinResponsibleForGesture) + ", visible = " + win.isVisible() + ", animating = " + win.isAnimatingLw());
                return;
            }
            return;
        }
        if (shouldApply == NavigationBarPolicy.APPLY_COLOR_FULL) {
            int navcolor = win.getWindowNavColor();
            if (this.navColors.isEmpty() && (((navcolor == 0 && !win.isSystemApp()) || (win.getHasShowGradientBlurImmerse() && win.getChinbarType() != 2 && win.getChinbarType() != -1)) && !"com.tencent.mm".equals(win.mAttrs.packageName))) {
                if (WindowManagerDebugConfig.DEBUG) {
                    VSlog.i(TAG, "applySystemUIColor, win = " + win + ", mEnableRegionSample set to true, color = " + Integer.toHexString(navcolor) + ", showGradientBlurImmerse = " + win.getHasShowGradientBlurImmerse() + ", getChinbarType = " + win.getChinbarType() + ", notRaisedGestureBar = " + win.notRaisedGestureBar());
                }
                this.mEnableRegionSample = true;
                return;
            } else {
                if (!PixelFormat.formatHasAlpha(attrs.format)) {
                    navcolor |= VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR;
                }
                if (attrs.alpha < 1.0f) {
                    navcolor = DrawableUtils.blendAlpha(navcolor, attrs.alpha);
                }
                if (WindowManagerDebugConfig.DEBUG) {
                    VSlog.i(TAG, "applySystemUIColor, win = " + win + ", color = " + Integer.toHexString(navcolor));
                }
                this.navColors.add(Integer.valueOf(navcolor));
            }
        }
        if ((attrs.flags & 2) != 0) {
            this.navColors.add(Integer.valueOf(Color.argb((int) (attrs.dimAmount * 255.0f), 0, 0, 0)));
        }
    }

    private int computeNavColor() {
        int color = VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR;
        int count = this.navColors.size();
        for (int i = count - 1; i >= 0; i--) {
            int maskColor = this.navColors.get(i).intValue();
            color = DrawableUtils.blendColor(color, maskColor);
        }
        return color;
    }

    public void adjustFullScreenFlag(boolean z) {
        if (z != this.mLastStatusVisible) {
            this.mLastStatusVisible = z;
            this.mHandler.removeMessages(101);
            this.mHandler.obtainMessage(101, !z ? 1 : 0, 0).sendToTarget();
        }
    }

    public void initVivoNavBar() {
        if (VivoCastManager.isVivoDisplay(this.mPolicy.getDisplayId())) {
            this.mPolicy.mHasStatusBar = false;
            this.mPolicy.mHasNavigationBar = true;
            return;
        }
        String valueForNav = "1";
        String navBarOverride = SystemProperties.get("qemu.hw.mainkeys.vivo", "1");
        if ("0".equals(navBarOverride)) {
            this.mPolicy.mHasNavigationBar = true;
        } else {
            this.mPolicy.mHasNavigationBar = false;
        }
        int gesture = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "navigation_gesture_on", getDefaultNavBar(), -2);
        boolean hasNoBar = gesture != 0;
        if (!"1".equals(navBarOverride) && !hasNoBar) {
            valueForNav = "0";
        }
        try {
            SystemProperties.set("qemu.hw.mainkeys", valueForNav);
        } catch (Exception e) {
            VSlog.d(TAG, "set property:qemu.hw.mainkeys, error");
        }
        if ("0".equals(valueForNav)) {
            this.mVivoHasNavBar = true;
        } else {
            this.mVivoHasNavBar = false;
        }
    }

    private int getDefaultNavBar() {
        boolean isOverseas = FtBuild.isOverSeas();
        boolean isVosProduct = this.mService.getIsVosProduct();
        if (isOverseas || isVosProduct) {
            VSlog.i(TAG, "getDefaultNavBar = 0, isOverseas = " + isOverseas + " isVosProduct = " + isVosProduct);
            return 0;
        }
        float romVersion = FtBuild.getRomVersion();
        if (romVersion != 11.5f) {
            VSlog.i(TAG, "getDefaultNavBar = 1, as rom version = " + romVersion);
            return 1;
        }
        VSlog.i(TAG, "getDefaultNavBar = 0, as rom version = " + romVersion);
        return 0;
    }

    public void setVivoNavBar(boolean hasNav) {
        if (VivoCastManager.isVivoDisplay(this.mPolicy.getDisplayId())) {
            this.mVivoHasNavBar = hasNav;
            return;
        }
        if (!MultiDisplayManager.isMultiDisplay && !this.mPolicy.mDisplayContent.isDefaultDisplay) {
            return;
        }
        this.mVivoHasNavBar = hasNav;
        String value = hasNav ? "0" : "1";
        try {
            SystemProperties.set("qemu.hw.mainkeys", value);
        } catch (Exception e) {
            VSlog.d(TAG, "set property:qemu.hw.mainkeys, error");
        }
        VSlog.i(TAG, "setVivoNavBar " + hasNav + " " + Debug.getCallers(3));
        if (MultiDisplayManager.isMultiDisplay) {
            int curDisplayId = this.mPolicy.getDisplayId();
            this.mService.mRoot.getDisplayContent(curDisplayId == 0 ? 4096 : 0).getDisplayPolicy().setVivoNavBarAsMultiSync(hasNav);
        }
    }

    public void setVivoNavBarAsMultiSync(boolean hasNav) {
        this.mVivoHasNavBar = hasNav;
        if (hasNav) {
        }
        VSlog.i(TAG, "setVivoNavBarAsMultiSync " + hasNav);
    }

    public void notifyFocusGained() {
        this.mNeedUpdateForFocusGained = true;
    }

    public boolean getVivoHasNavBar() {
        return this.mVivoHasNavBar;
    }

    public WindowState getStatusControlTargetInMultiLands(WindowState focusedWin) {
        VivoMultiLandsWindowService mwService;
        Task task;
        if (!VivoMwUtils.isEnabled(focusedWin.getDisplayId()) || (mwService = VivoMultiLandsWindowService.getInstance(focusedWin.getDisplayId())) == null || (task = focusedWin.getTask()) == null) {
            return focusedWin;
        }
        ActivityRecord masterAr = mwService.getActvityByPosition(task, 1);
        ActivityRecord slaveAr = mwService.getActvityByPosition(task, 2);
        if (masterAr == null || slaveAr == null) {
            return focusedWin;
        }
        masterAr.findMainWindow();
        slaveAr.findMainWindow();
        return focusedWin;
    }

    private boolean isHomeIndicatorOn() {
        return !this.mVivoHasNavBar;
    }

    public void changeNavigationBarPosition(boolean changed) {
        this.mVivoChangeNavPosition = changed;
    }

    public int navigationBarPositionForLand(int displayRotation) {
        if (VivoCastManager.isVivoDisplay(this.mPolicy.getDisplayId())) {
            return 1;
        }
        if (this.mVivoChangeNavPosition && !this.mService.getIsVosProduct()) {
            return 2;
        }
        if (displayRotation == 3) {
            return 1;
        }
        return displayRotation == 1 ? 2 : -1;
    }

    public boolean canShowConfirm(WindowState win) {
        int layer = this.mService.mPolicy.getWindowLayerLw(win);
        int confirmLayer = this.mService.mPolicy.getWindowLayerFromTypeLw(2017);
        if (layer <= confirmLayer) {
            if (win != null && "com.bbk.updater".equals(win.mAttrs.packageName)) {
                return false;
            }
            return true;
        }
        return false;
    }

    public boolean getVivoForceHideNavBar() {
        return this.mVivoForceHideNavBar;
    }

    /* JADX WARN: Removed duplicated region for block: B:23:0x0074  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void forceHideNavBar(android.os.IBinder r11, boolean r12) {
        /*
            r10 = this;
            r0 = 0
            com.android.server.wm.DisplayPolicy r1 = r10.mPolicy
            int r1 = r1.getDisplayId()
            boolean r1 = vivo.app.vivocast.VivoCastManager.isVivoDisplay(r1)
            r2 = 0
            if (r1 == 0) goto L11
            r10.mVivoForceHideNavBar = r2
            return
        L11:
            java.util.ArrayList<com.android.server.wm.VivoDisplayPolicyImpl$ForceHideNavBarToken> r1 = r10.mForceHideNavBarTokens
            monitor-enter(r1)
            java.lang.String r3 = "VivoDisplayPolicyImpl"
            java.lang.StringBuilder r4 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> L9b
            r4.<init>()     // Catch: java.lang.Throwable -> L9b
            java.lang.String r5 = "pwm state is "
            java.lang.StringBuilder r4 = r4.append(r5)     // Catch: java.lang.Throwable -> L9b
            java.lang.StringBuilder r4 = r4.append(r12)     // Catch: java.lang.Throwable -> L9b
            java.lang.String r4 = r4.toString()     // Catch: java.lang.Throwable -> L9b
            vivo.util.VSlog.d(r3, r4)     // Catch: java.lang.Throwable -> L9b
            boolean r3 = r10.mVivoForceHideNavBar     // Catch: java.lang.Throwable -> L9b
            r10.mVivoForceHideNavBar = r12     // Catch: java.lang.Throwable -> L9b
            int r4 = android.os.Binder.getCallingPid()     // Catch: java.lang.Throwable -> L9b
            java.util.ArrayList<com.android.server.wm.VivoDisplayPolicyImpl$ForceHideNavBarToken> r5 = r10.mForceHideNavBarTokens     // Catch: java.lang.Throwable -> L9b
            java.util.Iterator r5 = r5.iterator()     // Catch: java.lang.Throwable -> L9b
        L3b:
            boolean r6 = r5.hasNext()     // Catch: java.lang.Throwable -> L9b
            if (r6 == 0) goto L55
            java.lang.Object r6 = r5.next()     // Catch: java.lang.Throwable -> L9b
            com.android.server.wm.VivoDisplayPolicyImpl$ForceHideNavBarToken r6 = (com.android.server.wm.VivoDisplayPolicyImpl.ForceHideNavBarToken) r6     // Catch: java.lang.Throwable -> L9b
            int r7 = r6.pid     // Catch: java.lang.Throwable -> L9b
            if (r7 != r4) goto L54
            android.os.IBinder r7 = r6.token     // Catch: java.lang.Throwable -> L9b
            r7.unlinkToDeath(r6, r2)     // Catch: java.lang.Throwable -> L9b
            r5.remove()     // Catch: java.lang.Throwable -> L9b
            goto L55
        L54:
            goto L3b
        L55:
            if (r11 == 0) goto L70
            com.android.server.wm.VivoDisplayPolicyImpl$1 r6 = new com.android.server.wm.VivoDisplayPolicyImpl$1     // Catch: java.lang.Throwable -> L9b
            r6.<init>(r4, r11, r12)     // Catch: java.lang.Throwable -> L9b
            r11.linkToDeath(r6, r2)     // Catch: android.os.RemoteException -> L65 java.lang.Throwable -> L9b
            java.util.ArrayList<com.android.server.wm.VivoDisplayPolicyImpl$ForceHideNavBarToken> r7 = r10.mForceHideNavBarTokens     // Catch: android.os.RemoteException -> L65 java.lang.Throwable -> L9b
            r7.add(r6)     // Catch: android.os.RemoteException -> L65 java.lang.Throwable -> L9b
            goto L70
        L65:
            r7 = move-exception
            java.lang.String r8 = "VivoDisplayPolicyImpl"
            java.lang.String r9 = "pwm hang: given caller IBinder is already dead."
            vivo.util.VSlog.w(r8, r9)     // Catch: java.lang.Throwable -> L9b
            r10.mVivoForceHideNavBar = r3     // Catch: java.lang.Throwable -> L9b
        L70:
            boolean r6 = r10.mVivoForceHideNavBar     // Catch: java.lang.Throwable -> L9b
            if (r3 == r6) goto L75
            r2 = 1
        L75:
            r0 = r2
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L9b
            if (r0 == 0) goto L9a
            com.android.server.wm.WindowManagerService r1 = r10.mService
            com.android.server.wm.WindowManagerGlobalLock r1 = r1.mGlobalLock
            com.android.server.wm.WindowManagerService.boostPriorityForLockedSection()
            monitor-enter(r1)
            com.android.server.wm.DisplayPolicy r2 = r10.mPolicy     // Catch: java.lang.Throwable -> L94
            com.android.server.wm.DisplayContent r2 = r2.mDisplayContent     // Catch: java.lang.Throwable -> L94
            r2.setLayoutNeeded()     // Catch: java.lang.Throwable -> L94
            com.android.server.wm.WindowManagerService r2 = r10.mService     // Catch: java.lang.Throwable -> L94
            com.android.server.wm.WindowSurfacePlacer r2 = r2.mWindowPlacerLocked     // Catch: java.lang.Throwable -> L94
            r2.requestTraversal()     // Catch: java.lang.Throwable -> L94
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L94
            com.android.server.wm.WindowManagerService.resetPriorityAfterLockedSection()
            goto L9a
        L94:
            r2 = move-exception
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L94
            com.android.server.wm.WindowManagerService.resetPriorityAfterLockedSection()
            throw r2
        L9a:
            return
        L9b:
            r2 = move-exception
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L9b
            throw r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoDisplayPolicyImpl.forceHideNavBar(android.os.IBinder, boolean):void");
    }

    abstract class ForceHideNavBarToken implements IBinder.DeathRecipient {
        final boolean forceHide;
        final int pid;
        final IBinder token;

        ForceHideNavBarToken(int _pid, IBinder _token, boolean _hide) {
            this.pid = _pid;
            this.token = _token;
            this.forceHide = _hide;
        }

        public String toString() {
            return "ForceHideNavBarToken{" + Integer.toHexString(System.identityHashCode(this)) + " " + this.pid + " " + this.token + " " + this.forceHide + " }";
        }
    }

    public WindowState getFocusedWindow() {
        return this.mPolicy.mFocusedWindow;
    }

    private final class VivoSwipeObserver extends ContentObserver {
        VivoSwipeObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            VivoDisplayPolicyImpl.this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("gamecube_shorten_status_bar_trigger_area_on"), true, this, -1);
            VivoDisplayPolicyImpl.this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("is_game_mode"), true, this, -1);
            if (VivoDisplayPolicyImpl.IS_VOS) {
                VivoDisplayPolicyImpl.this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor("shrink_indicator_in_game"), true, this, -1);
            }
            onChange(false);
        }

        void unObserve() {
            try {
                VivoDisplayPolicyImpl.this.mContext.getContentResolver().unregisterContentObserver(this);
            } catch (Exception e) {
                VSlog.e(VivoDisplayPolicyImpl.TAG, "VivoSwipeObserver unObserve cause exception", e);
            }
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            boolean shortenBottomWindowTriggerArea = false;
            boolean shortenStatusBarTriggerArea = Settings.System.getIntForUser(VivoDisplayPolicyImpl.this.mContext.getContentResolver(), "gamecube_shorten_status_bar_trigger_area_on", 0, -2) == 1;
            boolean shortenBottomWindowTriggerArea2 = Settings.System.getIntForUser(VivoDisplayPolicyImpl.this.mContext.getContentResolver(), "shrink_indicator_in_game", 0, -2) == 1;
            boolean isGameMode = Settings.System.getIntForUser(VivoDisplayPolicyImpl.this.mContext.getContentResolver(), "is_game_mode", 0, -2) == 1;
            VSlog.d(VivoDisplayPolicyImpl.TAG, "gamecube_shorten:" + shortenStatusBarTriggerArea + " isGameMode:" + isGameMode + ", shortenBottomWindowTriggerArea :" + shortenBottomWindowTriggerArea2);
            boolean shortenStatusBarTriggerArea2 = isGameMode && shortenStatusBarTriggerArea;
            if (VivoDisplayPolicyImpl.IS_VOS) {
                if (isGameMode && shortenBottomWindowTriggerArea2) {
                    shortenBottomWindowTriggerArea = true;
                }
                VivoDisplayPolicyImpl.this.mPolicy.setBottomGesturesGameModeRejectionEnable(shortenBottomWindowTriggerArea);
            }
            VivoDisplayPolicyImpl.this.mPolicy.setSystemGesturesGameModeRejectionEnable(shortenStatusBarTriggerArea2);
        }
    }

    public void unRegisterContentDetection() {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDisplayPolicyImpl$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$unRegisterContentDetection$1();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unRegisterContentDetection$1() {
        if (this.mVivoSwipeObserver != null) {
            this.mVivoSwipeObserver.unObserve();
        }
    }

    private boolean isInVivoMultiWindowConsiderVisibilityFocusedDisplay() {
        return false;
    }

    private void updateRatioView() {
        int newRatioViewState = 3;
        if (this.mPolicy.getDisplayId() != 0) {
            if (this.ARDBG) {
                VSlog.d(TAG, "updateRatioView not in default display");
                return;
            }
            return;
        }
        if (this.mPolicy.mTopFullscreenOpaqueWindowState == null) {
            if (this.ARDBG) {
                VSlog.d(TAG, "updateRatioView mTopFullscreenOpaqueWindowState is null");
            }
            this.mVivoRatioControllerUtils.resetCurrentAppBound();
            this.mCurrentTopFullWin = null;
            return;
        }
        if (this.mPolicy.mTopFullscreenOpaqueWindowState.getDisplayId() != 0) {
            if (this.ARDBG) {
                VSlog.d(TAG, "updateRatioView mTopFullscreenOpaqueWindowState is not in default display!");
            }
            this.mVivoRatioControllerUtils.resetCurrentAppBound();
            return;
        }
        boolean maybeCovered = this.mDialogTopWindow != null && this.mDialogTopType == 2;
        WindowManagerPolicy.WindowState windowState = this.mPolicy.mTopFullscreenOpaqueWindowState;
        if (windowState != null) {
            Rect appBounds = new Rect();
            this.mLastTopWinBounds = appBounds;
            if (((WindowState) windowState).mActivityRecord != null) {
                ((WindowState) windowState).mActivityRecord.getBounds(appBounds);
            } else {
                appBounds.setEmpty();
            }
            if (!appBounds.isEmpty() && !maybeCovered) {
                newRatioViewState = 1;
            }
            ActivityRecord activityRecord = ((WindowState) windowState).mActivityRecord;
            if (activityRecord != null && (activityRecord.mDisableShowRatioView || activityRecord.inSizeCompatMode() || activityRecord.mSizeCompatForLagerWidth || activityRecord.inMultiWindowMode())) {
                newRatioViewState = 3;
            }
            this.mLastRatioViewState = newRatioViewState;
            this.mVivoRatioControllerUtils.updateCurrentWindowState(windowState, windowState.getAttrs(), appBounds);
            if (this.ARDBG) {
                VSlog.d(TAG, "DEBUG_RATIODIALOG: UPDATE mCurrentPkg=" + windowState.getAttrs().packageName + " newRatioViewState = " + newRatioViewState + " appRestricSize= 0appBounds=" + appBounds + " maybeCovered=" + maybeCovered + " activityRecord.mDisableShowRatioView=" + (activityRecord != null && activityRecord.mDisableShowRatioView) + " activityRecord.inSizeCompatMode=" + (activityRecord != null && activityRecord.inSizeCompatMode()) + " activityRecord.mSizeCompatForLagerWidth=" + (activityRecord != null && activityRecord.mSizeCompatForLagerWidth));
            }
            this.mVivoRatioControllerUtils.checkPendingDialog();
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:149:0x05c1  */
    /* JADX WARN: Removed duplicated region for block: B:155:0x05e2  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void layoutRatioView(com.android.server.wm.DisplayFrames r35) {
        /*
            Method dump skipped, instructions count: 1578
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoDisplayPolicyImpl.layoutRatioView(com.android.server.wm.DisplayFrames):void");
    }

    int getNavigationBarHeight(int rotation) {
        if (this.mPolicy.mNavigationBar != null) {
            WindowManager.LayoutParams lp = this.mPolicy.mNavigationBar.mAttrs.forRotation(rotation);
            if (lp.height > 0) {
                return lp.height;
            }
            return 0;
        }
        return 0;
    }

    public int unlockEarlySetStatusBarColor() {
        SnapshotWindow mSnapshotWindow = SnapshotWindow.getInstance(this.mContext);
        if (mSnapshotWindow == null) {
            return 0;
        }
        int fullscreenVisibilityT = mSnapshotWindow.unlockEarlySetStatusBarColor(this.mPolicy.isKeyguardShowing(), this.mPolicy.mFocusedWindow);
        return fullscreenVisibilityT;
    }

    public WindowState unlockAcquireStatusBarColorWindowState() {
        SnapshotWindow mSnapshotWindow = SnapshotWindow.getInstance(this.mContext);
        if (mSnapshotWindow == null) {
            return null;
        }
        WindowState snapshotWindowState = mSnapshotWindow.unlockAcquireStatusBarColorWindowState(this.mPolicy.isKeyguardShowing(), this.mPolicy.mFocusedWindow);
        return snapshotWindowState;
    }

    public WindowState getDimmingWindowLw() {
        WindowState w;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mService.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                w = this.mDimmingWindowState;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return w;
    }

    public void recordOtherFullscreenOpaqueWinLw(WindowState win) {
        this.mOtherFullOpaqueWindows.add(win);
    }

    public ArrayList<WindowState> getOtherFullscreenOpaqueWindowsLw() {
        return this.mOtherFullOpaqueWindows;
    }

    public void updateLayoutWindowLwForMultiLandscape(WindowState win, Rect[] windowFrame, WindowState naviBar, WindowManager.LayoutParams attrs) {
        VivoMultiLandsWindowService mwService = VivoMultiLandsWindowService.getInstance(win.getDisplayId());
        if (mwService == null) {
            return;
        }
        if (win.inVivoMagicWindowingMode() || "MagicWindowGuideDialog".equals(attrs.getTitle())) {
            mwService.updateLayoutWindowLwForMultiLandscape(win, windowFrame, naviBar, this.mVivoHasNavBar);
        }
    }

    public boolean changeStatusIconForMultiLandscapeOrNot(WindowState win) {
        VivoMultiLandsWindowService mwService;
        if (VivoMwUtils.isEnabled(win.getDisplayId()) && (mwService = VivoMultiLandsWindowService.getInstance(win.getDisplayId())) != null) {
            return mwService.changeStatusIconForMultiLandscapeOrNot(win);
        }
        return false;
    }

    public WindowState setTopMLSWindowStateForMultiLandscape(WindowState win) {
        VivoMultiLandsWindowService mwService;
        if (VivoMwUtils.isEnabled(win.getDisplayId()) && (mwService = VivoMultiLandsWindowService.getInstance(win.getDisplayId())) != null) {
            return mwService.setTopMLSWindowStateForMultiLandscape(win);
        }
        return null;
    }

    public boolean onSwipeFromTopInMinimizedSplit(SystemGesturesPointerEventListener systemGestures) {
        return false;
    }

    public void notifyNavBarInsetsChangedForMultiLands() {
        VivoMultiLandsWindowService mwService;
        this.mPolicy.mDisplayContent.forAllRootTasks(new Consumer() { // from class: com.android.server.wm.VivoDisplayPolicyImpl$$ExternalSyntheticLambda1
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                VivoDisplayPolicyImpl.lambda$notifyNavBarInsetsChangedForMultiLands$2((Task) obj);
            }
        });
        if (VivoMwUtils.isEnabled(this.mPolicy.getDisplayId()) && (mwService = VivoMultiLandsWindowService.getInstance(this.mPolicy.getDisplayId())) != null) {
            mwService.notifyNavBarInsetsChangedForMultiLands();
        }
    }

    static /* synthetic */ void lambda$notifyNavBarInsetsChangedForMultiLands$2(Task task) {
        if (task.hasChildInEmbeddingMode()) {
            task.updateNavDimForEmbbeding();
        }
    }

    public ArrayList<AppearanceRegion> getMultilandAppearanceRegion(int displayId, WindowState win) {
        VivoMultiLandsWindowService mwService = VivoMultiLandsWindowService.getInstance(displayId);
        if (mwService == null || this.mPolicy.mTopFullscreenOpaqueWindowState == null) {
            return null;
        }
        if (this.mPolicy.mDisplayContent.getWindowContainerForStatus((WindowState) null, false) != null) {
            if (this.mPolicy.mDisplayContent.mAppTransition.isRunning()) {
                return null;
            }
            if ((this.mService.getRecentsAnimationController() != null && this.mService.getRecentsAnimationController().isAnimRunning()) || this.mPolicy.mDisplayContent.mTransitionController.isRecentTransitionPlaying()) {
                return null;
            }
        }
        ArrayList<AppearanceRegion> multiLandsAppearanceRegionList = new ArrayList<>();
        ActivityRecord focus = win.mActivityRecord;
        if (focus != null && mwService.isMiddle(focus) && VivoMwUtils.IS_TABLET && !mwService.isSupportAppTaskSplitScreen()) {
            multiLandsAppearanceRegionList.add(new AppearanceRegion(0, mwService.getBounds(win.getTask(), 5)));
            VSlog.d(TAG, "Middle activity set appearance to 0x0:" + focus);
            return multiLandsAppearanceRegionList;
        }
        ActivityRecord leftAr = mwService.getActvityByPosition(focus, 1);
        ActivityRecord rightAr = mwService.getActvityByPosition(focus, 2);
        if (!mwService.isInVivoMultiLandsWindow(true) && focus != null) {
            leftAr = mwService.getActvityByPosition(focus, 1, 0);
            rightAr = mwService.getActvityByPosition(focus, 2, 0);
        }
        if (leftAr == null || rightAr == null || (focus != null && mwService.isFullScreenActivity(focus))) {
            return null;
        }
        WindowState leftMainWindow = leftAr.findMainWindow();
        WindowState rightMainWindow = rightAr.findMainWindow();
        AppearanceRegion[] lastStatusBarAppearanceRegions = this.mPolicy.getLastStatusBarAppearanceRegions();
        int leftLastAppearance = 8;
        int rightLastAppearance = 8;
        if (lastStatusBarAppearanceRegions != null && lastStatusBarAppearanceRegions.length > 1) {
            leftLastAppearance = lastStatusBarAppearanceRegions[0].getAppearance();
            rightLastAppearance = lastStatusBarAppearanceRegions[1].getAppearance();
        }
        int leftAppearance = leftMainWindow != null ? leftMainWindow.mAttrs.insetsFlags.appearance & 8 : leftLastAppearance;
        int rightAppearance = rightMainWindow != null ? rightMainWindow.mAttrs.insetsFlags.appearance & 8 : rightLastAppearance;
        int leftAppearance2 = leftMainWindow != null ? adjustLightStatusBarAppearance(leftAppearance, leftMainWindow) : leftAppearance;
        int rightAppearance2 = rightMainWindow != null ? adjustLightStatusBarAppearance(rightAppearance, rightMainWindow) : rightAppearance;
        multiLandsAppearanceRegionList.add(new AppearanceRegion(rightAppearance2, rightAr.getBounds()));
        multiLandsAppearanceRegionList.add(new AppearanceRegion(leftAppearance2, leftAr.getBounds()));
        VSlog.d(TAG, "Multilands double window activity set appearance to: leftAppearance = " + leftAppearance2 + " rightAppearance = " + rightAppearance2);
        return multiLandsAppearanceRegionList;
    }

    public boolean isInMultilandsSlavePos(WindowState win) {
        VivoMultiLandsWindowService mwService = VivoMultiLandsWindowService.getInstance(win.getDisplayId());
        return mwService != null && mwService.getBoundsPosition(win, win.getBounds()) == 2;
    }

    public int getLastFullscreenTaskSysUiAppearanceForFreeform() {
        return this.mLastFullscreenTaskSysUiAppearanceForFreeform;
    }

    public void setLastFullscreenTaskSysUiAppearanceForFreeform(int appearance) {
        this.mLastFullscreenTaskSysUiAppearanceForFreeform = appearance;
    }

    private final class SogouImeGameSwitchObserver extends ContentObserver {
        public SogouImeGameSwitchObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            try {
                ContentResolver resolver = VivoDisplayPolicyImpl.this.mContext.getContentResolver();
                resolver.registerContentObserver(Uri.parse(VivoDisplayPolicyImpl.CONFIG_URI_SOGOU_SWITCH), true, this);
                VivoDisplayPolicyImpl.this.updateGameSwitchState();
            } catch (Exception e) {
                e.printStackTrace();
                VSlog.e(VivoDisplayPolicyImpl.TAG, "SogouImeGameSwitchObserver observe!!! e=" + e);
            }
        }

        void unObserve() {
            try {
                ContentResolver resolver = VivoDisplayPolicyImpl.this.mContext.getContentResolver();
                resolver.unregisterContentObserver(this);
            } catch (Exception e) {
                e.printStackTrace();
                VSlog.e(VivoDisplayPolicyImpl.TAG, "SogouImeGameSwitchObserver unObserve!!! e=" + e);
            }
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VSlog.d(VivoDisplayPolicyImpl.TAG, "SogouImeGameSwitchObserver onChange...");
            VivoDisplayPolicyImpl.this.updateGameSwitchState();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateGameSwitchState() {
        VSlog.d(TAG, "updateGameSwitchState...");
        ContentResolver cr = this.mContext.getContentResolver();
        Cursor cursor = null;
        try {
            try {
                cursor = cr.query(Uri.parse(CONFIG_URI_SOGOU_SWITCH), null, null, null, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        this.mSogouImeGameSwitchEnable = cursor.getInt(0);
                    }
                } else {
                    this.mSogouImeGameSwitchEnable = 0;
                }
                if (cursor == null) {
                    return;
                }
            } catch (Exception e) {
                e.printStackTrace();
                VSlog.e(TAG, "updateGameSwitchState!!! e=" + e);
                if (0 == 0) {
                    return;
                }
            }
            cursor.close();
        } catch (Throwable th) {
            if (0 != 0) {
                cursor.close();
            }
            throw th;
        }
    }

    public boolean isForcingShowNavBarForSecureMethod() {
        return this.mForcingShowNavBarForSecureMethod;
    }

    public void setForcingShowNavBarForSecureMethod(boolean forcingShowNavBarForSecureMethod) {
        this.mForcingShowNavBarForSecureMethod = forcingShowNavBarForSecureMethod;
    }

    public int getSogouImeGameSwitchEnable() {
        return this.mSogouImeGameSwitchEnable;
    }

    public boolean isNavigationbarVisible() {
        return this.mPolicy.getNavigationBar() != null && this.mPolicy.getNavigationBar().isVisible();
    }

    public boolean directFreeformNeed() {
        boolean isInDirectFreeform = this.mService != null && this.mService.mAtmService.isVivoFreeformTypeNormal(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask());
        if (isInDirectFreeform && !this.mPolicy.mStatusBar.isVisible()) {
            return false;
        }
        return isInDirectFreeform;
    }

    public boolean isFreeformVisible() {
        return this.mPolicy.mDisplayContent != null && this.mPolicy.mDisplayContent.getDefaultTaskDisplayArea().isRootTaskVisible(106);
    }

    public boolean setDisplayFrameDisplayCutoutSafeTopUnrestricted(DisplayFrames displayFrames) {
        if (this.mService == null || !this.mService.isVivoFreeformValid() || !this.mService.isInVivoFreeform()) {
            return false;
        }
        boolean isInDirectFreeform = directFreeformNeed();
        return isFreeformVisible() && displayFrames.mDisplayCutoutSafe.top == Integer.MIN_VALUE && !isInDirectFreeform;
    }

    public boolean ignoreForceShowSystemBarsInFreeform(int disableFlags, boolean freeformTaskVisible) {
        boolean isInDirectFreeform = this.mService != null && this.mService.mAtmService.isVivoFreeformTypeNormal(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask());
        int lastFullscreenAppearance = 0;
        if (this.mPolicy.mTopFullscreenOpaqueWindowState != null) {
            lastFullscreenAppearance = this.mPolicy.mTopFullscreenOpaqueWindowState.mAttrs.insetsFlags.appearance;
        }
        boolean currentWinOrLastWinSetFullscreen = ((disableFlags | lastFullscreenAppearance) & 1540) != 0;
        if (!isInDirectFreeform || currentWinOrLastWinSetFullscreen) {
        }
        return this.mService != null && this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && freeformTaskVisible;
    }

    public void setForcingShowNavBar(WindowState win, WindowManager.LayoutParams attrs) {
        if (win.toString().contains("SecureInputMethod") || getSogouImeGameSwitchEnable() == 0) {
            setForcingShowNavBarForSecureMethod(true);
        }
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && "com.emoji.keyboard.touchpal.vivo".equals(attrs.packageName)) {
            setForcingShowNavBarForSecureMethod(false);
        }
    }

    public boolean shouldHideStatusBarByVivoFreeform() {
        return this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform();
    }

    public boolean hideStatusBarInFreeform() {
        if (this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()) {
            return true;
        }
        return false;
    }

    public boolean notHideStatusBarInFreeformInSpecial() {
        if (!this.mPolicy.mDisplayContent.getDefaultTaskDisplayArea().isRootTaskVisible(106) || this.mService.mAtmService.isVivoFreeformTypeNormal(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask())) {
            return true;
        }
        return false;
    }

    public boolean changeOutInsetsInFreeform() {
        boolean isFreeformVisible = this.mPolicy.mDisplayContent != null && this.mPolicy.mDisplayContent.getDefaultTaskDisplayArea().isRootTaskVisible(106);
        boolean isInDirectFreeform = this.mService != null && this.mService.mAtmService.isVivoFreeformTypeNormal(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask());
        return this.mPolicy.mStatusBar != null && this.mService != null && this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && isFreeformVisible && !isInDirectFreeform;
    }

    public boolean changeAppearanceInVivoFreeform(boolean forceShowNavBar, int appearance, WindowState win) {
        boolean isInDirectFreeform = this.mService != null && this.mService.mAtmService.isVivoFreeformTypeNormal(VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask());
        if (isInDirectFreeform && (appearance & 4) != 0) {
            isInDirectFreeform = false;
        }
        int lastFullscreenTaskSysUiAppearanceForFreeform = getLastFullscreenTaskSysUiAppearanceForFreeform();
        boolean lastImmersive = (lastFullscreenTaskSysUiAppearanceForFreeform & 2048) != 0;
        boolean lastImmersiveSticky = (lastFullscreenTaskSysUiAppearanceForFreeform & 4096) != 0;
        boolean lastNavAllowedHidden = lastImmersive || lastImmersiveSticky;
        boolean portrait = this.mPolicy.mDisplayContent.getRotation() == 0 || this.mPolicy.mDisplayContent.getRotation() == 2;
        this.mPolicy.mDisplayContent.getDefaultTaskDisplayArea().isRootTaskVisible(106);
        return this.mService != null && this.mService.isInVivoFreeform() && win != null && win.inVivoFreeformWindowingMode() && win.isVisible() && lastNavAllowedHidden && (!portrait ? isForcingShowNavBarForSecureMethod() : forceShowNavBar) && !isInDirectFreeform;
    }

    public boolean ignoreSetNavBarOpaqueFlagInFreeform() {
        if (this.mService != null && this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform()) {
            return true;
        }
        return false;
    }

    public void unRegisterSogouImeObserver() {
        if (this.mHandler != null) {
            this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoDisplayPolicyImpl$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$unRegisterSogouImeObserver$3();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$unRegisterSogouImeObserver$3() {
        if (this.mSogouImeGameSwitchObserver != null) {
            this.mSogouImeGameSwitchObserver.unObserve();
        }
    }

    private void initFreeformConstants(Context context) {
        if (VivoFreeformUtils.sIsPadDevice) {
            this.mFreeformIndicatorWidth = context.getResources().getDimensionPixelSize(51118704);
            this.mCaptionHeight = context.getResources().getDimensionPixelSize(51118687);
        } else if (FtBuild.getRomVersion() >= 13.0f || VivoFreeformUtils.isFos14()) {
            this.mFreeformIndicatorWidth = context.getResources().getDimensionPixelSize(51118705);
            this.mCaptionHeight = VivoFreeformUtils.isFos14() ? context.getResources().getDimensionPixelSize(51118686) : context.getResources().getDimensionPixelSize(51118688);
        } else {
            this.mFreeformIndicatorWidth = context.getResources().getDimensionPixelSize(51118703);
            this.mCaptionHeight = context.getResources().getDimensionPixelSize(51118685);
        }
    }

    public boolean onSwipeFromTopInFreeform(SystemGesturesPointerEventListener systemGestures) {
        VivoDisplayPolicyImpl vivoDisplayPolicyImpl = this;
        if (!vivoDisplayPolicyImpl.mService.isVivoFreeformValid()) {
            return false;
        }
        TaskDisplayArea taskDisplayArea = vivoDisplayPolicyImpl.mPolicy.mDisplayContent.getDefaultTaskDisplayArea();
        List<Task> visibleFreeformTasks = taskDisplayArea != null ? taskDisplayArea.getVisibleFreeformTasks() : null;
        if (visibleFreeformTasks == null || visibleFreeformTasks.isEmpty()) {
            return false;
        }
        int size = visibleFreeformTasks.size();
        boolean needExclude = false;
        int i = 0;
        while (i < size) {
            Region excludeRegion = new Region();
            Task task = visibleFreeformTasks.get(i);
            Rect displayBounds = taskDisplayArea.getVivoFreeformTaskDisplayBounds(task);
            float taskScale = taskDisplayArea.getVivoFreeformTaskScale(task);
            int freeformWidth = displayBounds.width();
            int height = (int) (vivoDisplayPolicyImpl.mCaptionHeight * taskScale);
            int middle = displayBounds.left + (freeformWidth / 2);
            int indicatorWidth = (int) (vivoDisplayPolicyImpl.mFreeformIndicatorWidth * taskScale);
            TaskDisplayArea taskDisplayArea2 = taskDisplayArea;
            excludeRegion.set(middle - (indicatorWidth / 2), displayBounds.top, middle + (indicatorWidth / 2), displayBounds.top + height);
            if (!excludeRegion.isEmpty()) {
                if (systemGestures.currentGestureStartedInRegion(excludeRegion)) {
                    needExclude = true;
                }
                VSlog.d(TAG, "onSwipeFromTopInFreeform needExclude = " + needExclude + " excludeRegion = " + excludeRegion + "  taskScale =  " + taskScale + "   " + task);
                excludeRegion.recycle();
            }
            i++;
            vivoDisplayPolicyImpl = this;
            taskDisplayArea = taskDisplayArea2;
        }
        return needExclude;
    }

    private boolean isTopAppGame() {
        try {
            ActivityTaskManagerInternal mAtmInternal = (ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class);
            ActivityRecord topActivity = mAtmInternal.getTopActivityRecord();
            String topAppName = topActivity.packageName;
            boolean isGame = topActivity.isAppInfoGame() != 0;
            if ((SCROLL_BOOST_SS_ENABLE || SILKY_SCROLLS_ENABLE) && !isGame && topAppName != null && this.mPerf != null) {
                if (topAppName.equals(this.mLastTopAppName)) {
                    isGame = this.mLastIsGame;
                } else {
                    isGame = this.mPerf.perfGetFeedback(5633, topAppName) == 2;
                    this.mLastTopAppName = topAppName;
                    this.mLastIsGame = isGame;
                }
            }
            if (topAppName != null && topAppName.equals("com.kurogame.mingchao")) {
                return true;
            }
            return isGame;
        } catch (Exception e) {
            return false;
        }
    }

    public void onVerticalFlingBoost(int duration) {
        String currentPackage = this.mContext.getPackageName();
        if (isTopAppGame() && !isNotificationShadeOnTop()) {
            VSlog.i(TAG, "isTopAppGame is true");
            return;
        }
        if (SCROLL_BOOST_SS_ENABLE) {
            if (this.mPerfBoostFling == null) {
                this.mPerfBoostFling = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
                this.mIsPerfBoostFlingAcquired = false;
            }
            if (this.mPerfBoostFling == null) {
                VSlog.e(TAG, "Error: boost object null");
            } else {
                this.mPerfBoostFling.perfHint(4224, currentPackage, duration + 160, 1);
                this.mIsPerfBoostFlingAcquired = true;
            }
        }
    }

    private boolean isNotificationShadeOnTop() {
        String windowName = "";
        if (this.mPolicy.mFocusedWindow != null && this.mPolicy.mFocusedWindow.mAttrs != null) {
            windowName = this.mPolicy.mFocusedWindow.mAttrs.getTitle().toString();
        }
        return "NotificationShade".equals(windowName);
    }

    public void onScrollBoost(boolean started) {
        String currentPackage = this.mContext.getPackageName();
        boolean isGame = isTopAppGame();
        boolean notificationShadeTop = isNotificationShadeOnTop();
        if (this.mPerfBoostDrag == null) {
            this.mPerfBoostDrag = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        if (this.mPerfBoostDrag == null) {
            VSlog.e(TAG, "Error: boost object null");
            return;
        }
        if (SCROLL_BOOST_SS_ENABLE && (!isGame || notificationShadeTop)) {
            if (this.mPerfBoostPrefling == null) {
                this.mPerfBoostPrefling = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
            }
            if (this.mPerfBoostPrefling == null) {
                VSlog.e(TAG, "Error: boost object null");
                return;
            }
            this.mPerfBoostPrefling.perfHint(4224, currentPackage, -1, 4);
        }
        if ((!isGame || notificationShadeTop) && started) {
            if (SILKY_SCROLLS_ENABLE) {
                this.mPerfBoostDrag.perfEvent(4177, currentPackage);
            }
            this.mPerfBoostDrag.perfHint(4231, currentPackage, -1, 1);
        } else {
            if (SILKY_SCROLLS_ENABLE) {
                this.mPerfBoostDrag.perfEvent(4178, currentPackage);
            }
            this.mPerfBoostDrag.perfLockRelease();
        }
    }

    public void onHorizontalFlingBoost(int duration) {
        String currentPackage = this.mContext.getPackageName();
        if (isTopAppGame()) {
            VSlog.i(TAG, "isScrollBoostBlackListGame is true");
            return;
        }
        if (SCROLL_BOOST_SS_ENABLE) {
            if (this.mPerfBoostFling == null) {
                this.mPerfBoostFling = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
                this.mIsPerfBoostFlingAcquired = false;
            }
            if (this.mPerfBoostFling == null) {
                VSlog.e(TAG, "Error: boost object null");
            } else {
                this.mPerfBoostFling.perfHint(4224, currentPackage, duration + 160, 2);
                this.mIsPerfBoostFlingAcquired = true;
            }
        }
    }

    public void onDownBoostRelease() {
        if (SCROLL_BOOST_SS_ENABLE && this.mPerfBoostFling != null && this.mIsPerfBoostFlingAcquired) {
            this.mPerfBoostFling.perfLockRelease();
            this.mIsPerfBoostFlingAcquired = false;
        }
    }

    public boolean isEmbeddingScene(WindowState win) {
        VivoMultiLandsWindowService mwService;
        if (win == null || win.mActivityRecord == null || (mwService = VivoMultiLandsWindowService.getInstance(win.getDisplayId())) == null || !mwService.isInVivoMultiLandsConfig(VivoMultiLandsSpecialListManager.AE_FREE_DRAG_WHITELIST, win.getOwningPackage())) {
            return false;
        }
        return win.getConfiguration().windowConfiguration.isEmbedding();
    }

    public boolean getkeyguardAodOpen() {
        if (this.mPhoneWindowManager != null) {
            return this.mPhoneWindowManager.getKeyguardAodOpen();
        }
        return false;
    }

    public boolean getKeyguardAnimateEnd() {
        if (this.mPhoneWindowManager != null) {
            return this.mPhoneWindowManager.getKeyguardAnimateEnd();
        }
        return false;
    }
}
