package com.android.server.wm;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.ColorSpace;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.hardware.display.DisplayManager;
import android.hardware.display.DisplayManagerInternal;
import android.os.FileUtils;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.view.Display;
import android.view.SurfaceControl;
import android.view.WindowManager;
import android.widget.ImageView;
import android.window.TaskSnapshot;
import com.android.server.LocalServices;
import com.android.server.biometrics.sensors.face.FaceInternal;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.android.server.policy.WindowManagerPolicy;
import com.android.server.power.stats.dev.WifiCalc$$ExternalSyntheticLambda0;
import com.android.server.wm.SnapshotWindowSettingsMonitor;
import com.vivo.fastunlock.SnapshotConfig;
import com.vivo.fingerprint.FingerprintConfig;
import com.vivo.fingerprint.FingerprintHelper;
import com.vivo.fingerprint.SurfaceFlingerChannel;
import com.vivo.fingerprint.analysis.AnalysisManager;
import com.vivo.sensor.implement.VivoSensorImpl;
import com.vivo.services.game.memc.MEMCController;
import com.vivo.services.mediametrics.audio.buscc.VivoBusCcAnchor;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.ListIterator;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import vivo.common.VivoColorManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SnapshotWindow {
    private static final String AOD_SILENT_WINDOW_TITLE = "AOD_SILENT_VIEW";
    private static final String AOD_WINDOW_TITLE = "AOD";
    private static final String BLACK_WINDOW_SECONDARY_TITLE = "SecondaryDisplayOverlay";
    private static final String BLACK_WINDOW_TITLE = "VivoDisplayOverlay";
    private static final long DELAY_CREATED_REMOVE_LONG = 5000;
    private static final long DELAY_CREATED_REMOVE_SHORT = 3000;
    private static final int DELAY_RESTRORE_SHOW_AOD = 1400;
    private static final int DELAY_RESTRORE_SHOW_KEYGUARD_BY_FACE = 800;
    private static final int DELAY_RESTRORE_SHOW_KEYGUARD_GOOGLE = 1500;
    private static final int DELAY_RESTRORE_SHOW_KEYGUARD_HWC = 300;
    private static final int DELAY_RESTRORE_SHOW_LAUNCHER = 50;
    private static final int DELAY_RESTRORE_SHOW_WALLPAPER = 2000;
    private static final long DELAY_UNLOCKED_REMOVE_MAX = 600;
    private static final long DELAY_UNLOCKED_REMOVE_PLUS = 50;
    private static final int FLAG_UNLOCK_REMOVE_BLACK_WINDOW = 1;
    private static final String FLIP_KEYGUARD_WINDOW_TITLE = "FlipKeyguardWindow";
    private static final String FLIP_SYSTEMUI_WINDOW_TITLE = "FlipSystemUIWindow";
    private static final String FP_UI_ICON_WINDOW_TITLE = "UDfinger";
    private static final int GOOGLE_SPEED_OFF = 3;
    private static final int GOOGLE_SPEED_OFF_DRAWN = 4;
    private static final int GOOGLE_SPEED_ON = 1;
    private static final int GOOGLE_SPEED_ON_DRAWN = 2;
    private static final String KEYGUARD_TOP_SECURITY = "KeyguardTopSecurity";
    private static final String KEYGUARD_WINDOW_TITLE = "NotificationShade";
    private static final int KEYGURADVIEW_DISMISS = -200;
    private static final int KEYGURADVIEW_SHOW = 200;
    public static final int MODULE_SNAPSHOT_FACE = 1;
    public static final int MODULE_SNAPSHOT_FINGERPRINT = 2;
    public static final int MODULE_SNAPSHOT_KEYGUARD = 4;
    public static final int MODULE_SNAPSHOT_NOT_REQUIRED = 0;
    private static final int OTHER_FULLOPAQUEWIN_MAX_NUM = 4;
    private static final long SIZE_MISMATCH_MINIMUM_TIME_MS = 550;
    private static final float SNAPSHOTWINDOW_ZERO_ALPHA = 0.0f;
    private static final int STATE_CHANG = 1;
    private static final int STATE_INIT = 0;
    private static final String TAG = "SnapshotWindow";
    public static final int USE_GOOGLE = 2;
    public static final int USE_SNAPSHOT = 3;
    private static final boolean USE_TOPLEVEL = true;
    private static final int WAIT_INIT = 0;
    private static final int WAIT_ON = 1;
    private static final int WAIT_ON_SHOW_SNAPSHOT = 2;
    private static SnapshotWindow mInstance;
    private boolean IS_CAPACITIVE;
    private boolean IS_UDFINGERPRINT;
    private boolean IS_ULTRASONIC;
    private boolean hasMultiFullOpaqueWinShowOnScreen;
    private boolean mAfterUnlockFocusWindowGainedFocus;
    private boolean mAppAuthRuquestShow;
    private boolean mAuthInteractive;
    private Drawable mBackgroundDrawable;
    private int mCheckNum;
    private ColorSpace mColorSpace;
    private Context mContext;
    private int mDebugUnlock;
    private float mDisplayBrightness;
    private DisplayManager mDisplayManager;
    private DisplayManagerInternal mDisplayManagerInternal;
    private int mDisplayRotation;
    private int mDisplayState;
    private int mDisplayStateStart;
    private boolean mDumpSnapshotFile;
    private FaceInternal mFaceInternal;
    private boolean mFakeScreenOff;
    private boolean mFastunlockShowingSnapshot;
    private WindowState mFlipKeyguardWin;
    private WindowState mFlipSystemUiWin;
    private boolean mFpAuthSuccess;
    private FingerprintIconWindow mFpIconWinManager;
    private int mGoogleSpeedAnalysis;
    private Handler mHandler;
    private boolean mHasSurfaceView;
    private boolean mHideAod;
    private SnapshotWindowInputMonitor mInputMonitor;
    private boolean mIsFixedOrientationLandscape;
    private boolean mKeyguardShowing;
    private Bitmap mLandscapeBitmap;
    private CountDownLatch mLatch;
    private SnapshotWindowLauncher mLauncherState;
    private boolean mLockScreenShown;
    private boolean mNotificationShadeHidden;
    private WindowState mRecordFinishDrawingWin;
    private WindowState mRecordFocusedWin;
    private SurfaceControl mSC;
    private ActivityRecord mScreenOffActivity;
    private boolean mScreenOffGameRotation;
    private boolean mScreenOnUseGoogle;
    private Context mSecondContext;
    private WindowManager mSecondWindowManager;
    private boolean mSetStatusBarColor;
    private SnapshotWindowSettingsMonitor mSettingsMonitor;
    private boolean mShowWinBlack;
    private long mShownTime;
    private boolean mSkipFreezingDisplay;
    private volatile Bitmap mSnapshotBmp;
    private boolean mSnapshotDrawn;
    private boolean mSnapshotUnlockClosedTransitionAnim;
    private ImageView mSnapshotView;
    private SnapshotWindowDim mSnapshotWindowDim;
    private SnapshotWindowFold mSnapshotWindowFold;
    private int mStatusBarColorLog;
    private boolean mSupportLocalHbm;
    private int mSysUiVis;
    private ActivityRecord mTopActivity;
    private boolean mTopActivityDrawn;
    private WindowState mTopFullscreenOpaqueWin;
    private ActivityRecord mUnlockActivity;
    private VivoColorManager mVivoColorManager;
    private WindowManagerService mWMS;
    private boolean mWakeUpByFp;
    private SnapshotWindowWallpaper mWallpaperState;
    private boolean mWallpaperVisible;
    private WindowState mWinAod;
    private WindowState mWinAodSilent;
    private WindowState mWinBlack;
    private WindowState mWinBlackSecondary;
    private WindowState mWinFingerprintUiIcon;
    private WindowState mWinKeyguardTopSecurity;
    private WindowState mWinNotificationShade;
    private WindowState mWinSnapshot;
    private WindowState mWinTopReparent;
    private WindowState mWinUsedForCapture;
    private WindowState mWinWallpaper;
    private WindowManager.LayoutParams mWindowLp;
    private WindowManager mWindowManager;
    private WindowManagerPolicy mWindowManagerPolicy;
    private int mWindowingMode;
    private static final boolean DEBUG_SNAPSHOT = SystemProperties.getBoolean("sys.fingerprint.snapshot.debug", false);
    private static final String PLATFORM = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM, "unknown");
    private static long DELAY_SF_REMOVE = 300;
    private static final long WAIT_SNAPSHOTWIN_FINISHDRAW_TIMEOUT = 200;
    private static long DELAY_UNLOCKED_REMOVE = SystemProperties.getLong("sys.fingerprint.keyguard.timeout", WAIT_SNAPSHOTWIN_FINISHDRAW_TIMEOUT);
    private static long DELAY_UNLOCKED_REMOVE_LANDSCAPE = DELAY_UNLOCKED_REMOVE + 100;
    private static long DELAY_CHECK_TOPAPP = 100;
    private static int CHECK_TOPAPP_RETRY_NUM = 7;
    private static int REPARENT_TYPE_SNAPSHOT = 0;
    private static int REPARENT_TYPE_UD_FINGER = 1;
    private static int REPARENT_TYPE_AOD = 2;
    private static int REPARENT_TYPE_WIN_BLACK = 3;
    private int mSnapshotCreate = 0;
    private long mStartRemoveWinTime = 0;
    private long mUnlockAndDrawnTime = 0;
    private long mKeyguardExitTime = 0;
    private boolean mDeviceInteractive = true;
    private boolean mDeviceFinishedGoingToSleep = false;
    private int mUnlockModule = 0;
    private boolean mSnapshotPortrait = true;
    private boolean mImeWindowVisible = false;
    private boolean mIsHardwareAccelerated = true;
    private String mGoogleReason = null;
    private boolean mIsScreenRotating = false;
    private final ArrayList<WaitingWindowState> mWinList = new ArrayList<>();
    private boolean mDialogInKeyguard = true;
    private int mSkipLog = 0;
    private ArrayList<WindowState> mOtherFullOpaqueWindows = null;
    private int mWaitOnState = 0;
    private boolean mTopAcitivityChanged = false;
    private SurfaceControl mLastNotificationShade = null;
    private int mNotificationShadeLastLayer = -1;
    private volatile boolean mIsNotificationShadeParentVivoDisplayOverlay = false;
    private final int LAYER_NOTIFICATION_ORIGIN = 0;
    private final int LAYER_NOTIFICATION_OTHER = 1;
    private boolean needWallpaper = false;
    SnapshotWindowSettingsMonitor.SettingsListener mSettingsListener = new SnapshotWindowSettingsMonitor.SettingsListener() { // from class: com.android.server.wm.SnapshotWindow.1
        @Override // com.android.server.wm.SnapshotWindowSettingsMonitor.SettingsListener
        public void onLauncherAnimEnable(boolean enable) {
            if (SnapshotWindow.this.mLauncherState != null) {
                SnapshotWindow.this.mLauncherState.SetIconAnimEnable(enable);
            }
        }

        @Override // com.android.server.wm.SnapshotWindowSettingsMonitor.SettingsListener
        public void onNightModeChanged(int newValue) {
            SnapshotWindow.this.mHandler.obtainMessage(30, 1, -1, "night_mode").sendToTarget();
        }

        @Override // com.android.server.wm.SnapshotWindowSettingsMonitor.SettingsListener
        public void onKeyguardAodChanged(boolean enable) {
            if (enable) {
                SnapshotWindow.this.updateNotificationShadeLayer(1);
                if (SnapshotWindow.this.mWinBlack != null && !SnapshotWindow.this.isSupportFullScreen()) {
                    WindowManagerGlobalLock windowManagerGlobalLock = SnapshotWindow.this.mWMS.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            SnapshotWindow.this.surfaceAlphaForceApply(SnapshotWindow.this.mWinBlack, 0.0f, true);
                        } finally {
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    VSlog.i("SnapshotWindow", "overlay alpha reset to 0");
                    return;
                }
                return;
            }
            SnapshotWindow.this.updateNotificationShadeLayer(0);
            if (SnapshotWindow.this.mWinBlack != null && !SnapshotWindow.this.isSupportFullScreen()) {
                WindowManagerGlobalLock windowManagerGlobalLock2 = SnapshotWindow.this.mWMS.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock2) {
                    try {
                        SnapshotWindow.this.surfaceAlphaForceApply(SnapshotWindow.this.mWinBlack, 1.0f, true);
                    } finally {
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                VSlog.i("SnapshotWindow", "overlay alpha reset to 1");
            }
        }
    };
    private VivoSensorImpl mVivoSensorImpl = null;
    int mFrozenDisplayId = -1;
    long mStartFreezeTime = -1;
    private String mAodDispInfo = null;

    public static SnapshotWindow getInstance(Context context) {
        SnapshotWindow snapshotWindow;
        synchronized (SnapshotWindow.class) {
            if (mInstance == null) {
                mInstance = new SnapshotWindow(context);
            }
            snapshotWindow = mInstance;
        }
        return snapshotWindow;
    }

    private SnapshotWindow(Context context) {
        this.mContext = context;
        this.mWindowManager = (WindowManager) this.mContext.getSystemService("window");
        HandlerThread handlerThread = new HandlerThread("SnapshotWindow");
        handlerThread.start();
        this.mHandler = new AsyncHandler(handlerThread.getLooper());
        this.mLauncherState = new SnapshotWindowLauncher(context);
        this.mWallpaperState = new SnapshotWindowWallpaper(context);
        this.mSnapshotWindowDim = new SnapshotWindowDim(context, this.mHandler);
        if (FingerprintConfig.isFoldableDevice() || FingerprintConfig.isFlipDevice()) {
            this.mSnapshotWindowFold = new SnapshotWindowFold(context);
        }
        this.mSettingsMonitor = new SnapshotWindowSettingsMonitor(context, this.mSettingsListener);
        this.mFpIconWinManager = new FingerprintIconWindow(context);
        this.mInputMonitor = new SnapshotWindowInputMonitor();
    }

    public void setWindowManagerService(WindowManagerService service) {
        this.mWMS = service;
        this.mSnapshotWindowDim.setWindowManagerService(service);
        this.mFpIconWinManager.setWindowManagerService(service);
        this.mInputMonitor.setWindowManagerService(service);
    }

    public void systemReady() {
        this.mHandler.sendEmptyMessage(2);
        this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        this.mWindowManagerPolicy = (WindowManagerPolicy) LocalServices.getService(WindowManagerPolicy.class);
        int type = FingerprintHelper.getFingerprintSensorType(this.mContext);
        if (type == 3) {
            this.IS_UDFINGERPRINT = true;
        } else if (type == 2 || type == 6) {
            this.IS_ULTRASONIC = true;
        } else {
            this.IS_CAPACITIVE = true;
        }
        getFaceInternal();
        this.mIsHardwareAccelerated = ActivityManager.isHighEndGfx();
        this.mInputMonitor.enableInputMonitor();
        this.mVivoSensorImpl = VivoSensorImpl.getInstance(this.mContext);
        this.mVivoColorManager = new VivoColorManager();
    }

    public void createSnapshotWindow(int module) {
        if (!checkPermission()) {
            return;
        }
        this.mHandler.obtainMessage(101, module, 0).sendToTarget();
    }

    public void setSnapshotVisibility(int i, boolean z) throws InterruptedException {
        DisplayContent displayContentDefaultDisplayContentLw;
        if (!checkPermission()) {
            return;
        }
        if (z && i == 2 && this.mVivoSensorImpl != null) {
            this.mVivoSensorImpl.notifyFingerState(true);
        }
        if (this.mAppAuthRuquestShow == z) {
            warning("alpha is already set " + z, new Object[0]);
            return;
        }
        if (z && TextUtils.equals(this.mGoogleReason, "force_google")) {
            info("has set force google unlock, remove snapshot window if created.", new Object[0]);
            this.mStartRemoveWinTime = SystemClock.elapsedRealtime();
            this.mHandler.removeMessages(50);
            this.mHandler.sendMessage(Message.obtain(this.mHandler, 50, 1, 0));
            return;
        }
        if (FingerprintConfig.isPadDevice() && (displayContentDefaultDisplayContentLw = defaultDisplayContentLw()) != null && displayContentDefaultDisplayContentLw.getRotation() != this.mDisplayRotation) {
            this.mGoogleReason = "pad_rotation_change";
            info("set google unlock, reason: " + this.mGoogleReason, new Object[0]);
        }
        updateGoogleReason();
        this.mWaitOnState = 0;
        if (this.IS_ULTRASONIC && z && this.mDisplayState != 2 && !useGoogle() && i == 2) {
            this.mGoogleReason = "ultr_doze";
            info("set google unlock, reason: " + this.mGoogleReason, new Object[0]);
        }
        if (this.IS_CAPACITIVE && z && !this.mLockScreenShown && !this.mDeviceInteractive) {
            this.mGoogleReason = "lock_delay";
            info("set google unlock, reason: " + this.mGoogleReason + ", keyguard lock screen After wake up", new Object[0]);
        }
        float f = z ? 1.0f : 0.0f;
        this.mAuthInteractive = this.mDeviceInteractive;
        this.mFpAuthSuccess = i == 2;
        this.mSkipFreezingDisplay = z && i == 2;
        if (z) {
            if (useGoogle()) {
                info("google unlock, reason: " + this.mGoogleReason, new Object[0]);
            }
            String str = "null";
            if (this.mGoogleReason != null) {
                str = this.mGoogleReason;
            } else if (this.mScreenOnUseGoogle) {
                str = "unlockAnim";
            }
            AnalysisManager.trace("google_reason", str);
            AnalysisManager.trace("speedPkg", toSubString(toActivityString(this.mScreenOffActivity)));
            AnalysisManager.trace("unlockPkg", toSubString(toActivityString(this.mUnlockActivity)));
            AnalysisManager.trace("lanAnim", String.valueOf(this.mLauncherState.IconAnimIsEnable()));
            this.mUnlockModule = i;
            if (!useGoogle() && this.mSnapshotView != null) {
                notifyStatusBarSetColor();
            }
        }
        setAlpha(f, i);
        int i2 = this.mDisplayRotation;
        if (!useGoogle() && this.mSnapshotView != null && z && !this.mSnapshotPortrait && (i2 == 1 || i2 == 3)) {
            snapshotUnlockCloseAnim(true);
        }
        this.mHandler.sendMessage(Message.obtain(this.mHandler, 102, i, z ? 1 : 0));
    }

    public int useSnapshotState(int module) {
        if (useGoogle()) {
            info("not use snapshot, module: %s", moduleToStr(module));
            return 2;
        }
        info("use snapshot, module: %s", moduleToStr(module));
        return 3;
    }

    public void setUnlockWay(boolean googleUnlock, int module) {
        if (useGoogle() == googleUnlock) {
            return;
        }
        if (!googleUnlock && TextUtils.equals(this.mGoogleReason, "force_google")) {
            info("setUnlockWay, google unlock set to false, module: %s", moduleToStr(module));
            this.mGoogleReason = null;
        } else if (googleUnlock && !this.mFastunlockShowingSnapshot) {
            info("setUnlockWay, google unlock set to true, module: %s", moduleToStr(module));
            this.mGoogleReason = "force_google";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void createSnapshotWindowInternal(int module) throws InterruptedException {
        DisplayContent displayContent;
        int rota;
        this.mWallpaperState.notifyWallpaper(getWallpaper(), SnapshotWindowWallpaper.PHASE_UNLOCK_START, this.mDeviceInteractive);
        if (!FingerprintConfig.isPadDevice() && this.IS_CAPACITIVE && (displayContent = defaultDisplayContentLw()) != null && ((rota = displayContent.getRotation()) == 1 || rota == 3)) {
            warning("not createWindow rota:" + rota, new Object[0]);
            return;
        }
        if (!this.mAppAuthRuquestShow) {
            timeoutCreateWindow(module);
        }
        this.mSnapshotCreate |= module;
        info("createWindow(module:%s, snapshotPortrait:%b, created module:%s)", moduleToStr(module), Boolean.valueOf(this.mSnapshotPortrait), createdModule(module));
        if (this.mDeviceInteractive && !FtBuild.isOverSeas()) {
            this.mScreenOnUseGoogle = true;
        }
        updateGoogleReason();
        if (useGoogle()) {
            info("google unlock, reason: " + this.mGoogleReason, new Object[0]);
            return;
        }
        if (this.mSnapshotView != null) {
            warning("mSnapshotView exist", new Object[0]);
            return;
        }
        if (FingerprintConfig.isFlipDevice() && this.mSecondWindowManager == null) {
            this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
            Display smallDisplay = this.mDisplayManager.getDisplay(1);
            if (smallDisplay == null) {
                warning("display is null", new Object[0]);
                return;
            } else {
                this.mSecondContext = this.mContext.createDisplayContext(smallDisplay);
                this.mSecondWindowManager = (WindowManager) this.mSecondContext.getSystemService("window");
            }
        }
        Context context = this.mContext;
        if (isFlipDeviceAndFold() && this.mSecondContext != null) {
            context = this.mSecondContext;
        }
        this.mSettingsMonitor.updateLauncherAnimSetting();
        this.mLatch = new CountDownLatch(1);
        this.mFastunlockShowingSnapshot = false;
        this.mSnapshotView = new ImageView(context);
        this.mWindowLp = new WindowManager.LayoutParams();
        this.mWindowLp.width = -1;
        this.mWindowLp.height = -1;
        this.mWindowLp.format = -3;
        this.mWindowLp.setTitle("SnapshotWindow");
        this.mWindowLp.flags = 1792;
        if (SystemProperties.getInt("persist.snapshot.dbg.size", 0) == 1) {
            info("debug enable, change the size to small !!!", new Object[0]);
            this.mWindowLp.width = 500;
            this.mWindowLp.height = 1200;
        }
        if (isFlipDeviceAndFold()) {
            this.mWindowLp.layoutInDisplayCutoutMode = 1;
        } else {
            this.mWindowLp.layoutInDisplayCutoutMode = 3;
        }
        this.mWindowLp.setFitInsetsTypes(0);
        this.mWindowLp.alpha = 0.0f;
        this.mWindowLp.systemUiVisibility = this.mSysUiVis;
        this.mWindowLp.privateFlags = 536870928;
        this.mWindowLp.flags |= 24;
        this.mWindowLp.type = VivoBusCcAnchor.VIVO_AUDIO_MM_EVENTTYPE;
        this.needWallpaper = false;
        if (this.mWallpaperState.isPicture()) {
            this.mSnapshotView.setBackgroundColor(0);
            WindowManager.LayoutParams layoutParams = this.mWindowLp;
            layoutParams.flags = 1048576 | layoutParams.flags;
        } else if (this.mWallpaperState.isLive() && !isFlipDeviceAndFold()) {
            if (FingerprintConfig.isFoldableDevice()) {
                this.needWallpaper = true;
            } else {
                WindowManager.LayoutParams layoutParams2 = this.mWindowLp;
                layoutParams2.flags = 1048576 | layoutParams2.flags;
            }
            this.mSnapshotView.setBackgroundColor(0);
        } else if (this.mBackgroundDrawable != null) {
            this.mSnapshotView.setBackground(this.mBackgroundDrawable);
        } else {
            this.mSnapshotView.setBackgroundColor(VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR);
        }
        if (!this.mLauncherState.isHomePageWithAnim()) {
            if (!this.mSnapshotPortrait && !FingerprintConfig.isPadDevice()) {
                if (this.mLandscapeBitmap != null) {
                    this.mSnapshotView.setImageBitmap(this.mLandscapeBitmap);
                }
            } else if (this.mSnapshotBmp != null) {
                this.mSnapshotView.setImageBitmap(this.mSnapshotBmp);
            }
        }
        if (SystemProperties.getInt("persist.snapshot.dbg", 0) == 1) {
            this.mSnapshotView.setImageAlpha(60);
            this.mSnapshotView.setBackgroundColor(2013200384);
        }
        info("add view (wallpaperType:%s, isHomePage:%b, isHomePageWithAnim:%b)", this.mWallpaperState.getTypeStr(), Boolean.valueOf(this.mLauncherState.isHomePage()), Boolean.valueOf(this.mLauncherState.isHomePageWithAnim()));
        this.mSnapshotDrawn = false;
        this.mAppAuthRuquestShow = false;
        getWindowManager().addView(this.mSnapshotView, this.mWindowLp);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSnapshotVisibilityInternal(int module, boolean show) {
        if (!useGoogle() && this.mSnapshotView != null && this.mWindowLp != null) {
            info("snapshot set setVisibility(module:%s, show:%b)", moduleToStr(module), Boolean.valueOf(show));
            this.mShownTime = SystemClock.elapsedRealtime();
            this.mFastunlockShowingSnapshot = show;
            if (this.mLauncherState.isHomePageWithAnim() && show) {
                this.mWindowLp.alpha = 0.0f;
            } else {
                this.mWindowLp.alpha = show ? 1.0f : 0.0f;
            }
            if (show && !isFlipDeviceAndFold() && !FingerprintConfig.isPadDevice()) {
                if (!this.mSnapshotPortrait) {
                    if (this.mDisplayRotation == 3) {
                        debug("updateLayoutLandscape REVERSE_LANDSCAPE", new Object[0]);
                        this.mWindowLp.screenOrientation = 8;
                    } else {
                        debug("updateLayoutLandscape LANDSCAPE", new Object[0]);
                        this.mWindowLp.screenOrientation = 0;
                    }
                } else {
                    this.mWindowLp.screenOrientation = 1;
                }
            }
            if (show && this.needWallpaper) {
                this.mWindowLp.flags |= 1048576;
            }
            if (FingerprintConfig.isPadDevice()) {
                if (this.mDisplayRotation == 1) {
                    this.mWindowLp.screenOrientation = 0;
                } else if (this.mDisplayRotation == 2) {
                    this.mWindowLp.screenOrientation = 9;
                } else if (this.mDisplayRotation == 3) {
                    this.mWindowLp.screenOrientation = 8;
                } else {
                    this.mWindowLp.screenOrientation = 1;
                }
            }
            if (isUseP3DisplayList(this.mTopActivity)) {
                setColorSpace(this.mWinSnapshot);
            }
            getWindowManager().updateViewLayout(this.mSnapshotView, this.mWindowLp);
            return;
        }
        if (show && module == 2) {
            this.mGoogleSpeedAnalysis = this.mAuthInteractive ? 1 : 3;
            try {
                ActivityRecord activityRecord = getTopRunningActivity();
                if (activityRecord != null) {
                    this.mRecordFinishDrawingWin = activityRecord.findMainWindow();
                    this.mHandler.sendEmptyMessageDelayed(16, DELAY_CREATED_REMOVE_SHORT);
                }
            } catch (Exception e) {
                warning("Exception: ", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeWindow(boolean isUnlock) throws InterruptedException {
        if (this.mSnapshotView != null) {
            long curTime = SystemClock.elapsedRealtime();
            long diffTime = curTime - this.mStartRemoveWinTime;
            info("After " + diffTime + "ms remove SnapshotWindow. unlock=" + isUnlock, new Object[0]);
            if (this.mShownTime != 0) {
                long keyguardExitToRemoveTime = curTime - this.mKeyguardExitTime;
                long showTime = curTime - this.mShownTime;
                info("show:" + showTime + ", unlock diff:" + keyguardExitToRemoveTime, new Object[0]);
            }
            this.mLatch = null;
            this.mFastunlockShowingSnapshot = false;
            this.mStartRemoveWinTime = 0L;
            this.mUnlockAndDrawnTime = 0L;
            this.mKeyguardExitTime = 0L;
            this.mShownTime = 0L;
            this.mAfterUnlockFocusWindowGainedFocus = false;
            snapshotUnlockCloseAnim(false);
            this.mSnapshotCreate = 0;
            setSnapshotVisibility(0, false);
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    VSlog.d("SnapshotWindow", "hide mSC");
                    try {
                        SurfaceControl.Transaction transaction = getSyncTransaction();
                        if (this.mSC != null && transaction != null) {
                            transaction.hide(this.mSC);
                        }
                    } catch (Exception e) {
                        VSlog.w("SnapshotWindow", "hide mSC err :  " + e);
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            getWindowManager().removeView(this.mSnapshotView);
            this.mSnapshotView.setImageDrawable(null);
            this.mSnapshotView = null;
        }
        if (isUnlock) {
            this.mHandler.sendEmptyMessage(19);
            debug("clear state", new Object[0]);
            this.mSnapshotBmp = null;
            this.mLandscapeBitmap = null;
            this.mBackgroundDrawable = null;
            this.mHasSurfaceView = false;
            if (this.mHandler.hasMessages(17)) {
                restoreShowKeyguardDelay(300);
            }
        }
        this.mAppAuthRuquestShow = false;
        this.mSkipFreezingDisplay = false;
        if (FingerprintConfig.isPadDevice()) {
            snapshotUnlockCloseAnim(false);
        }
    }

    private void firstFastLightLcd() {
        if ((this.IS_CAPACITIVE || this.IS_ULTRASONIC) && this.mDisplayManagerInternal != null) {
            this.mDisplayManagerInternal.unlockFastSetBrightness(isFlipDeviceAndFold() ? 1 : 0);
        }
    }

    private void hideWinUponSnapshotWin(int module) {
        WindowState keyguardWallpaper;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (!isFlipDeviceAndFold()) {
                    WindowState wallPaperWin = getWallpaper();
                    this.mWallpaperState.notifyWallpaper(wallPaperWin, SnapshotWindowWallpaper.PHASE_UNLOCK_SUCCESS, this.mDeviceInteractive);
                    if (!this.mWallpaperState.noWallpaper()) {
                        surfaceAlpha(wallPaperWin, 1.0f);
                        surfaceShow(wallPaperWin);
                    }
                    if (!FtBuild.isOverSeas() && !this.mDeviceInteractive && this.mWallpaperState.isLive() && wallPaperWin != (keyguardWallpaper = getKeyguardWallpaper())) {
                        surfaceHide(keyguardWallpaper, false);
                    }
                }
                this.mNotificationShadeHidden = true;
                if (isFlipDeviceAndFold()) {
                    surfaceHide(this.mFlipKeyguardWin, false);
                } else {
                    surfaceHide(this.mWinNotificationShade, false);
                }
                surfaceAlpha(this.mWinAod, 0.0f);
                surfaceAlpha(this.mWinAodSilent, 0.0f);
                if ((this.IS_UDFINGERPRINT || this.IS_ULTRASONIC) && (module == 1 || (module == 2 && !this.mSnapshotPortrait))) {
                    surfaceHide(this.mWinFingerprintUiIcon, false);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void setAlpha(float alpha, int module) throws InterruptedException {
        boolean useGoogleUnlock = useGoogle();
        int i = this.mDisplayRotation;
        boolean alphaShow = alpha == 1.0f;
        if (!useGoogleUnlock && 1.0f == alpha && !this.mSnapshotDrawn) {
            if (this.mLatch == null) {
                warning("set useGoogleUnlock", new Object[0]);
                useGoogleUnlock = true;
            } else {
                warning("wait SnapshotDrawn in", new Object[0]);
                try {
                    this.mLatch.await(WAIT_SNAPSHOTWIN_FINISHDRAW_TIMEOUT, TimeUnit.MILLISECONDS);
                } catch (InterruptedException e1) {
                    warning("sleep " + e1, new Object[0]);
                    try {
                        Thread.sleep(WAIT_SNAPSHOTWIN_FINISHDRAW_TIMEOUT);
                    } catch (Exception e2) {
                        warning("sleep2 " + e2, new Object[0]);
                    }
                }
                warning("wait SnapshotDrawn end", new Object[0]);
            }
        }
        if (!useGoogleUnlock && surfaceControlNotNull(this.mWinSnapshot)) {
            info("setVisibility setAlpha start, alpha: " + alpha + ", isHomePageWithAnim: " + this.mLauncherState.isHomePageWithAnim(), new Object[0]);
            this.mAppAuthRuquestShow = 1.0f == alpha;
            if (1.0f == alpha) {
                hideWinUponSnapshotWin(module);
                restoreShowKeyguardDelay(3000);
                if (this.mDeviceFinishedGoingToSleep && module == 2 && this.mWaitOnState != 1) {
                    firstFastLightLcd();
                }
                WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
                WindowManagerService.boostPriorityForLockedSection();
                synchronized (windowManagerGlobalLock) {
                    try {
                        SurfaceControl.Transaction transaction = getSyncTransaction();
                        if (this.mWinUsedForCapture != null && this.mWinUsedForCapture.getRootTask() != null && this.mWinUsedForCapture.getRootTask().getSurfaceControl() != null && transaction != null) {
                            info("To snapshotUnlock successfully, need to set the Task layer to show", new Object[0]);
                            transaction.show(this.mWinUsedForCapture.getRootTask().getSurfaceControl());
                        }
                        if (transaction != null && this.mWMS != null && this.mWMS.mRoot != null && this.mWMS.mRoot.getDefaultTaskDisplayArea() != null && this.mWMS.mRoot.getDefaultTaskDisplayArea().getSurfaceControl() != null) {
                            info("To snapshotUnlock successfully, need to set DefaultTaskDisplayArea show", new Object[0]);
                            transaction.show(this.mWMS.mRoot.getDefaultTaskDisplayArea().getSurfaceControl());
                        }
                    } finally {
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                AnalysisManager.trace("reqSnapshot");
            }
            WindowManagerGlobalLock windowManagerGlobalLock2 = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock2) {
                try {
                    if (this.mLauncherState.isHomePageWithAnim() && alpha == 1.0f) {
                        surfaceAlpha(this.mWinSnapshot, 0.0f);
                    } else {
                        surfaceAlpha(this.mWinSnapshot, alpha);
                    }
                    if (isModuleCreate(2) && ((this.IS_CAPACITIVE || this.IS_ULTRASONIC) && alpha == 1.0f)) {
                        WindowState winBlack = isFlipDeviceAndFold() ? this.mWinBlackSecondary : this.mWinBlack;
                        boolean hasWinBlack = surfaceControlNotNull(winBlack);
                        if (hasWinBlack) {
                            surfaceShow(this.mWinSnapshot, false);
                        } else {
                            surfaceShow(this.mWinSnapshot, true);
                        }
                        if (this.mWaitOnState == 1) {
                            this.mWaitOnState = 2;
                        } else if ((FingerprintConfig.isFlipDevice() || (FingerprintConfig.isFoldableDevice() && this.IS_CAPACITIVE)) && this.mDisplayStateStart == 3) {
                            info("Doze is starting, don't hide overlay", new Object[0]);
                        } else {
                            surfaceAlphaForceApply(winBlack, 0.0f, true);
                        }
                    } else {
                        surfaceShow(this.mWinSnapshot, alphaShow);
                    }
                } finally {
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            info("setVisibility setAlpha end", new Object[0]);
            if (1.0f == alpha) {
                AnalysisManager.trace("showSnapshot");
                if ((this.IS_CAPACITIVE || this.IS_ULTRASONIC) && this.mAuthInteractive) {
                    AnalysisManager.trace("onSpeedExit");
                }
            }
        } else if (module == 2 && 1.0f == alpha && !this.mDeviceInteractive && ((!this.IS_CAPACITIVE || this.mDisplayBrightness <= 0.0f) && !this.mFakeScreenOff)) {
            info("goolge setAlpha 1.0, useGoogle=" + (useGoogle() ? "true" : "surfaceControl Null") + ", winSnapshot:" + this.mWinSnapshot, new Object[0]);
            WindowManagerGlobalLock windowManagerGlobalLock3 = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock3) {
                try {
                    if (this.mSupportLocalHbm) {
                        surfaceAlpha(this.mWinAod, 0.0f);
                        surfaceAlpha(this.mWinAodSilent, 0.0f);
                    }
                    this.mNotificationShadeHidden = true;
                    WindowState keyguardWin = isFlipDeviceAndFold() ? this.mFlipKeyguardWin : this.mWinNotificationShade;
                    if (this.mSettingsMonitor.getKeyguarAodOpen() && !isSupportFullScreen() && !this.mShowWinBlack) {
                        surfaceAlpha(this.mWinBlack, 1.0f);
                    }
                    surfaceHide(keyguardWin, true);
                    restoreShowKeyguardDelay(3000);
                    if (isPrivacyActivity(getTopRunningActivity()) && module == 2 && !isFlipDeviceAndFold()) {
                        surfaceHide(getWallpaper(), false);
                        restoreShowWallpaperDelay(2000);
                    }
                    if (FingerprintConfig.isFoldableDevice() && !this.IS_CAPACITIVE && !this.mSnapshotPortrait) {
                        this.mHandler.removeMessages(19);
                        this.mHandler.sendEmptyMessageDelayed(19, 1000L);
                        surfaceHide(this.mWinFingerprintUiIcon, false);
                    }
                } finally {
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
        if (getFaceInternal() != null) {
            getFaceInternal().systemTime(SystemClock.elapsedRealtime(), 1);
        }
    }

    public void notifyRotationChanged(int rotation) {
        if (!checkPermission()) {
            return;
        }
        this.mHandler.obtainMessage(11, rotation, 0).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyRotationChangedInternal(int rotation) {
        debug("onRotationChanged=" + rotation, new Object[0]);
        boolean rot = true;
        if (rotation != 1 && rotation != 3) {
            rot = false;
        }
        if (this.mSnapshotView != null && rot) {
            if (DEBUG_SNAPSHOT) {
                this.mSnapshotView.setBackgroundColor(2012217344);
            }
            if (this.mSnapshotBmp != null) {
                debug("rotation change. setImageBitmap", new Object[0]);
                this.mSnapshotView.setImageBitmap(this.mSnapshotBmp);
            } else {
                warning("mSnapshotBmp is null", new Object[0]);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void snapshotUnlockCloseAnim(boolean closeAnim) {
        debug("snapshotUnlockCloseAnim:" + closeAnim, new Object[0]);
        this.mSnapshotUnlockClosedTransitionAnim = closeAnim;
        this.mHandler.removeMessages(25);
        if (closeAnim) {
            this.mHandler.sendEmptyMessageDelayed(25, DELAY_CREATED_REMOVE_SHORT);
        }
    }

    public void notifykeyguardViewVisibleChange(int state) {
        if (checkPermission() && state == -200 && this.mHandler.hasMessages(17)) {
            restoreShowKeyguardDelay(300);
        }
    }

    public boolean transitionAnimIsClosed() {
        if (this.mSnapshotPortrait) {
            return false;
        }
        debug("transitionAnimIsClosed:" + this.mSnapshotUnlockClosedTransitionAnim, new Object[0]);
        return this.mSnapshotUnlockClosedTransitionAnim;
    }

    public boolean notShowStartingWindows() {
        if (this.mLauncherState == null || !this.mLauncherState.isHomePage()) {
            return this.mFastunlockShowingSnapshot || isIMEWindowShowingWhenFingerOrFaceUnlock();
        }
        debug("current is home page", new Object[0]);
        return true;
    }

    public boolean snapshotWinIsVisible() {
        return this.mFastunlockShowingSnapshot;
    }

    public boolean isFpAuthSuccess() {
        return this.mFpAuthSuccess;
    }

    public boolean needCancleAnim() {
        return this.mFastunlockShowingSnapshot;
    }

    public void onFreezingDisplay(boolean start, int frozenDisplayId, long startFreezeTime) {
        this.mIsScreenRotating = !this.mKeyguardShowing && start;
        if (start && transitionAnimIsClosed()) {
            debug("onFreezingDisplay " + start + ", " + frozenDisplayId + ", " + startFreezeTime, new Object[0]);
            this.mFrozenDisplayId = frozenDisplayId;
            this.mStartFreezeTime = startFreezeTime;
        } else if (!start && this.mFrozenDisplayId == frozenDisplayId && this.mStartFreezeTime == startFreezeTime) {
            debug("onFreezingDisplay " + start + ", " + frozenDisplayId + ", " + startFreezeTime, new Object[0]);
            snapshotUnlockCloseAnim(false);
        }
        if (start && this.mUnlockModule == 2 && this.mAppAuthRuquestShow && this.mSnapshotPortrait) {
            surfaceHide(this.mWinFingerprintUiIcon, true);
            debug("Portrait freezing hide FingerprintUiIcon", new Object[0]);
        }
    }

    public float showDimLayerGetForceAlpha(WindowState w, WindowContainer host, float alpha) {
        return this.mSnapshotWindowDim.showDimLayerGetForceAlpha(w, host, alpha);
    }

    public boolean fastUnlockForceShowDimLayer(WindowState w) {
        return this.mSnapshotWindowDim.fastUnlockForceShowDimLayer(w, this.mSnapshotView != null, this.mWinUsedForCapture);
    }

    private void needTraversal() {
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    DisplayContent displayContent = this.mWMS.getDefaultDisplayContentLocked();
                    displayContent.setLayoutNeeded();
                    this.mWMS.requestTraversal();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } catch (Exception e) {
            warning("requestTraversal ", e);
        }
    }

    public int unlockEarlySetStatusBarColor(boolean isKeyguardShowing, WindowState focusedWindow) {
        if (!checkPermission() || !this.mSetStatusBarColor || !this.mAppAuthRuquestShow || this.mWinSnapshot == null || useGoogle()) {
            return 0;
        }
        if (!isKeyguardShowing && this.mStatusBarColorLog > 0) {
            this.mStatusBarColorLog = 0;
        }
        this.mStatusBarColorLog++;
        if ((this.mStatusBarColorLog & 15) == 1) {
            debug("unlockEarlySetStatusBarColor " + isKeyguardShowing + " " + focusedWindow, new Object[0]);
            return 8;
        }
        return 8;
    }

    public WindowState unlockAcquireStatusBarColorWindowState(boolean isKeyguardShowing, WindowState focusedWindow) {
        if (!checkPermission() || !this.mSetStatusBarColor || !this.mAppAuthRuquestShow || this.mWinSnapshot == null || useGoogle()) {
            return null;
        }
        return this.mWinSnapshot;
    }

    private boolean getTopHasSurfaceView() {
        ActivityRecord focusApp = this.mTopActivity;
        boolean hasSurfaceView = false;
        try {
            int surfaceViewNum = this.mWinUsedForCapture.getSurfaceViewNum();
            if (focusApp != null) {
                boolean z = !focusApp.isActivityTypeHome() && surfaceViewNum > 0;
                hasSurfaceView = z;
                int windowMode = focusApp.getWindowingMode();
                info("getTopHasSurfaceView windowMode=" + windowMode + ",hasSurfaceView=" + hasSurfaceView + " " + surfaceViewNum, new Object[0]);
            } else {
                warning("getTopHasSurfaceView focusApp is null", new Object[0]);
            }
        } catch (Exception e) {
            warning("getTopHasSurfaceView. Exception: ", e);
        }
        return hasSurfaceView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSnapshotUsedWindow(WindowState w) {
        this.mWinUsedForCapture = w;
        this.mLauncherState.checkLauncherLeftPage(w);
        info("setSnapshotUsedWindow=" + w, new Object[0]);
    }

    private TaskSnapshot findAlpha255TopFullscreenOpaqueWinLw(ActivityRecord activityRecord) {
        TaskSnapshot taskSnapshot = this.mWMS.mTaskSnapshotController.fingerprintGetSnapshot(activityRecord);
        if (taskSnapshot == null) {
            return null;
        }
        int alpha = this.mLauncherState.getGraphicBufferAlpha(taskSnapshot.getHardwareBuffer(), taskSnapshot.getColorSpace(), 1);
        if (alpha < 0) {
            warning("google : topFullOpaqueWin alpha " + alpha, new Object[0]);
            return null;
        }
        if (alpha == 255 || activityRecord.isActivityTypeHome()) {
            return taskSnapshot;
        }
        TaskSnapshot shot = null;
        int size = this.mOtherFullOpaqueWindows.size();
        ActivityRecord fullOpaqueR = null;
        WindowState fullOpaqueW = null;
        int i = 0;
        while (i < size) {
            WindowState fullOpaqueW2 = this.mOtherFullOpaqueWindows.get(i);
            fullOpaqueW = fullOpaqueW2;
            if (fullOpaqueW != null) {
                try {
                    fullOpaqueR = fullOpaqueW.mActivityRecord;
                } catch (Exception ex) {
                    fullOpaqueR = null;
                    warning("no Activity of " + fullOpaqueW + ".  " + ex, new Object[0]);
                }
            }
            if (fullOpaqueR != null) {
                shot = this.mWMS.mTaskSnapshotController.fingerprintGetSnapshot(fullOpaqueR);
                if (shot == null) {
                    return null;
                }
                if (fullOpaqueR.isActivityTypeHome()) {
                    break;
                }
                int alpha2 = this.mLauncherState.getGraphicBufferAlpha(shot.getHardwareBuffer(), shot.getColorSpace(), 1);
                if (alpha2 < 0) {
                    warning("google : ext topFullOpaqueWin alpha " + alpha2 + ", " + fullOpaqueW, new Object[0]);
                    return null;
                }
                if (alpha2 == 255) {
                    break;
                }
            }
            i++;
        }
        if (fullOpaqueR != null) {
            this.mTopActivity = fullOpaqueR;
            this.mUnlockActivity = this.mTopActivity;
            setSnapshotUsedWindow(fullOpaqueW);
            debug("topFullscreenOpaqueWin to [" + i + "] " + fullOpaqueW, new Object[0]);
        }
        return shot;
    }

    private TaskSnapshot doSnapshot(ActivityRecord activityRecord) {
        if (activityRecord == null || this.mWMS.mTaskSnapshotController == null) {
            warning("getSnapshot. Class is null " + activityRecord, new Object[0]);
            this.mGoogleReason = "class";
            return null;
        }
        int winMode = activityRecord.getWindowingMode();
        if (winMode == 2 || winMode == 5 || ((winMode == 6 || winMode == 86 || winMode == 90) && !this.mSettingsMonitor.isMultiWindowMode())) {
            debug("getSnapshot screen mode:%d", Integer.valueOf(winMode));
        } else if (winMode != 1) {
            this.mGoogleReason = "split";
            warning("getSnapshot. Not full screen. mode:%d, mGoogleReason:%s", Integer.valueOf(winMode), this.mGoogleReason);
            return null;
        }
        long startSnapshot = 0;
        if (DEBUG_SNAPSHOT) {
            startSnapshot = SystemClock.elapsedRealtime();
        }
        TaskSnapshot taskSnapshot = null;
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    t1 = DEBUG_SNAPSHOT ? SystemClock.elapsedRealtime() : 0L;
                    if (!this.hasMultiFullOpaqueWinShowOnScreen) {
                        taskSnapshot = this.mWMS.mTaskSnapshotController.fingerprintGetSnapshot(activityRecord);
                    } else {
                        taskSnapshot = findAlpha255TopFullscreenOpaqueWinLw(activityRecord);
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } catch (Exception e) {
            warning("getSnapshot. Exception: " + e, new Object[0]);
        }
        if (taskSnapshot == null) {
            this.mGoogleReason = "snapshot_null";
            warning("doSnapshot(), mGoogleReason:%s", this.mGoogleReason);
        }
        if (DEBUG_SNAPSHOT) {
            long t2 = SystemClock.elapsedRealtime();
            if (t2 - startSnapshot > 100) {
                warning("capturetime " + (t2 - startSnapshot) + ", wait lock " + (t2 - t1), new Object[0]);
            }
        }
        if (taskSnapshot != null && checkHasSecureWindow(activityRecord)) {
            taskSnapshot = null;
        }
        if (this.mSnapshotWindowFold != null && taskSnapshot != null && this.mSnapshotWindowFold.isSplitVieAndGoogleActivity(taskSnapshot.getTopActivityComponent(), SnapshotConfig.USE_GOOGLE_ACTIVITY_LIST)) {
            this.mGoogleReason = "splitview";
            warning("doSnapshot(), mGoogleReason:%s", this.mGoogleReason);
            return null;
        }
        return taskSnapshot;
    }

    private boolean checkHasSecureWindow(ActivityRecord snapshotActivity) {
        WindowManagerGlobalLock windowManagerGlobalLock;
        boolean ret = false;
        WindowState recordFocusedWin = this.mRecordFocusedWin;
        if (recordFocusedWin != null && recordFocusedWin.isSecureLocked()) {
            this.mGoogleReason = MEMCController.KEY_SECURE;
            debug("focus window is Secured: " + recordFocusedWin + ", mGoogleReason: " + this.mGoogleReason, new Object[0]);
            return true;
        }
        try {
            windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
        } catch (Exception e) {
            warning("checkHasSecureWindow. Exception: " + e, new Object[0]);
        }
        synchronized (windowManagerGlobalLock) {
            try {
                Task rootTask = snapshotActivity.getRootTask();
                if (checkHasSecureWindowInternalLocked(rootTask)) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return true;
                }
                Task task = snapshotActivity.getTask();
                if (task != null && !task.equals(rootTask)) {
                    ret = checkHasSecureWindowInternalLocked(task);
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return ret;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private boolean checkHasSecureWindowInternalLocked(Task task) {
        WindowState w;
        int count = task.getChildCount();
        for (int i = count - 1; i >= 0; i--) {
            ActivityRecord r = task.getChildAt(i).asActivityRecord();
            if (r != null && (w = r.findMainWindow()) != null && w.isSecureLocked()) {
                this.mGoogleReason = MEMCController.KEY_SECURE;
                debug(i + "/" + count + ", isSecureLocked : " + w + ", mGoogleReason: " + this.mGoogleReason, new Object[0]);
                return true;
            }
        }
        return false;
    }

    private void updateTopActivity(ActivityRecord snapshotActivity, WindowState snapshotWindow) {
        this.mWinList.clear();
        if (snapshotActivity == null || snapshotWindow == null) {
            return;
        }
        try {
            if (snapshotActivity.mChildren != null) {
                ArrayList<WindowState> children = new ArrayList<>((Collection<? extends WindowState>) snapshotActivity.mChildren);
                for (int i = 0; i < children.size(); i++) {
                    WindowState w = children.get(i);
                    if (w != null && w.mAttrs != null && snapshotWindow.mAttrs != null && w.mWinAnimator != null && ((this.mLauncherState.isHiBoard(w) || TextUtils.equals(w.mAttrs.getTitle(), snapshotWindow.mAttrs.getTitle())) && w.mWinAnimator.mShownAlpha > 0.0f)) {
                        debug("add waiting windowState: " + w, new Object[0]);
                        this.mWinList.add(new WaitingWindowState(w, false));
                    }
                }
            }
        } catch (Exception e) {
            warning("updateTopActivity. Exception: ", e);
        }
    }

    private String toActivityString(ActivityRecord r) {
        if (r != null && r.mActivityComponent != null) {
            return r.mActivityComponent.flattenToShortString();
        }
        return "";
    }

    private String toSubString(String str) {
        if (str.isEmpty()) {
            return "";
        }
        return str.substring(0, Math.min(100, str.length()));
    }

    private boolean focusAppIsInActivityList(String[] activityList) {
        String focusActivity = toActivityString(this.mTopActivity);
        if (!focusActivity.isEmpty()) {
            for (String item : activityList) {
                if (focusActivity.startsWith(item)) {
                    info("In use activity list", new Object[0]);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isGalleryActivity(ActivityRecord r) {
        String topActivity = toActivityString(r);
        if (!topActivity.isEmpty() && topActivity.startsWith("com.vivo.gallery")) {
            return true;
        }
        return false;
    }

    private boolean isUseP3DisplayList(ActivityRecord r) {
        return isGalleryActivity(r) || (focusAppIsInActivityList(SnapshotConfig.LAUNCHER_ACTIVITY_LIST) && !this.mLauncherState.IconAnimIsEnable() && this.mVivoColorManager != null && this.mVivoColorManager.isWideColorGamutSupport());
    }

    private boolean isPrivacyActivity(ActivityRecord r) {
        String topActivity = toActivityString(r);
        if (!topActivity.isEmpty() && topActivity.startsWith("com.android.settings/com.vivo.settings.secret.PasswordActivity")) {
            return true;
        }
        return false;
    }

    private boolean isWechatActivity(ActivityRecord r) {
        String topActivity = toActivityString(r);
        if (!topActivity.isEmpty() && topActivity.startsWith("com.tencent.mm")) {
            return true;
        }
        return false;
    }

    private void getDefaultDisplayRotation() {
        DisplayContent displayContent = defaultDisplayContentLw();
        if (displayContent != null) {
            this.mDisplayRotation = displayContent.getRotation();
        }
        debug("getDefaultDisplayRotation:" + this.mDisplayRotation, new Object[0]);
    }

    private boolean isDisplayLandscape() {
        return this.mDisplayRotation == 1 || this.mDisplayRotation == 3;
    }

    private void getAppFixOrientation(ActivityRecord activityRecord) {
        if (activityRecord != null && activityRecord.info != null) {
            int orientation = activityRecord.info.screenOrientation;
            ActivityInfo activityInfo = activityRecord.info;
            this.mIsFixedOrientationLandscape = ActivityInfo.isFixedOrientationLandscape(orientation);
            info("getAppFixOrientation=" + orientation + ", fixedLandscape=" + this.mIsFixedOrientationLandscape, new Object[0]);
        }
    }

    public void onStartedRemovingBlackWin() {
        if (this.IS_CAPACITIVE || !this.mSettingsMonitor.FingerprintEnabled()) {
            return;
        }
        debug("onStartedRemovingBlackWin()", new Object[0]);
        if (isOtherTargetWindowEmpty()) {
            Handler handler = this.mHandler;
            int i = REPARENT_TYPE_UD_FINGER;
            Objects.requireNonNull(this.mFpIconWinManager);
            handler.obtainMessage(20, i, 1).sendToTarget();
        }
    }

    public void setCurrentUser(int newUserId) {
        this.mHandler.sendEmptyMessage(6);
    }

    public void notifyWakeUp(String wakeUpDetails) {
        if (!checkPermission()) {
            return;
        }
        debug("notifyWakeUp:" + wakeUpDetails, new Object[0]);
        this.mWakeUpByFp = TextUtils.equals(wakeUpDetails, "android.policy:BIOMETRIC");
    }

    public void onStartedWakingUp(int why) {
        if (!checkPermission()) {
            return;
        }
        this.mHandler.sendEmptyMessage(7);
    }

    public void onFinishedWakingUp() {
        if (!checkPermission()) {
            return;
        }
        this.mFpAuthSuccess = false;
        this.mWaitOnState = 0;
        this.mHandler.sendEmptyMessage(3);
    }

    public void onStartedGoingToSleep() {
        if (!checkPermission()) {
            return;
        }
        boolean z = false;
        this.mNotificationShadeHidden = false;
        this.mFastunlockShowingSnapshot = false;
        this.mFpAuthSuccess = false;
        this.mHideAod = false;
        this.mSkipFreezingDisplay = false;
        this.mScreenOnUseGoogle = false;
        if (this.mWindowManagerPolicy != null && this.mWindowManagerPolicy.getKeyguardAodOpen()) {
            z = true;
        }
        this.mFakeScreenOff = z;
        this.mSnapshotWindowDim.onStartedGoingToSleep();
        getTopFullscreenOpaqueWinBeforeLock();
        WindowState win = this.mTopFullscreenOpaqueWin;
        this.mHandler.obtainMessage(4, win).sendToTarget();
    }

    public void onFinishedGoingToSleep() {
        if (!checkPermission()) {
            return;
        }
        this.mHandler.sendEmptyMessage(5);
    }

    private void checkUnlockEndAndRemoveSnapshot(boolean unlockOrDrawn) throws InterruptedException {
        if (!this.mFastunlockShowingSnapshot) {
            return;
        }
        boolean unlockEnd = false;
        boolean z = false;
        if (!this.mWallpaperState.noWallpaper()) {
            if (this.mAfterUnlockFocusWindowGainedFocus && this.mTopActivityDrawn && !this.mKeyguardShowing) {
                z = true;
            }
            unlockEnd = z;
        } else if (unlockOrDrawn) {
            if (this.mTopActivityDrawn && !this.mKeyguardShowing) {
                z = true;
            }
            unlockEnd = z;
        }
        if (unlockEnd) {
            timeoutRemoveSnapshot(getUnlockRemoveTime(), true);
            this.mUnlockAndDrawnTime = SystemClock.elapsedRealtime();
        }
        debug("KeyguardShown:%b, topActivityDrawn:%b, GainedFocus:%b", Boolean.valueOf(this.mKeyguardShowing), Boolean.valueOf(this.mTopActivityDrawn), Boolean.valueOf(this.mAfterUnlockFocusWindowGainedFocus));
    }

    public void onKeyguardShown(boolean showing) throws InterruptedException {
        if (!checkPermission()) {
            return;
        }
        debug("onKeyguardShown(showing:%b, topActivityDrawn:%b) %s", Boolean.valueOf(showing), Boolean.valueOf(this.mTopActivityDrawn), (showing || !this.mSetStatusBarColor) ? "" : "end unlockEarlySetStatusBarColor");
        this.mKeyguardShowing = showing;
        if (!this.mKeyguardShowing) {
            this.mGoogleReason = null;
            this.mScreenOffActivity = null;
            this.mSetStatusBarColor = false;
            this.mScreenOffGameRotation = false;
            this.mIsScreenRotating = false;
            this.mSkipFreezingDisplay = false;
            this.mSettingsMonitor.unlockClearState();
            this.mKeyguardExitTime = SystemClock.elapsedRealtime();
            AnalysisManager.trace("keyguardShownFalse");
            if (this.mHandler.hasMessages(17)) {
                restoreShowKeyguardDelay(DELAY_RESTRORE_SHOW_KEYGUARD_GOOGLE);
            }
            if (this.mSnapshotView != null) {
                timeoutRemoveSnapshot(DELAY_UNLOCKED_REMOVE_MAX, true);
            }
            checkUnlockEndAndRemoveSnapshot(true);
            if (this.mGoogleSpeedAnalysis == 2) {
                googleSpeedExit("onSpeedExit");
            }
            restoreShowWallpaperDelay(0);
            this.mHandler.obtainMessage(30, 0, -1, "").sendToTarget();
            this.mHandler.sendEmptyMessage(26);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onKeyguardShownInternal() {
        if (this.mSnapshotView == null) {
            debug("keyguard exit clear state", new Object[0]);
            this.mSnapshotBmp = null;
            this.mLandscapeBitmap = null;
            this.mHasSurfaceView = false;
        }
    }

    public void setLockScreenShown(boolean keyguardShowing) {
        this.mLockScreenShown = keyguardShowing;
    }

    private void notifyStatusBarSetColor() {
        DisplayContent displayContent;
        if (this.mSetStatusBarColor && (displayContent = defaultDisplayContentLw()) != null) {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    displayContent.getDisplayPolicy().updateSystemBarAttributes();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    }

    private void getTopFullscreenOpaqueWinBeforeLock() {
        DisplayContent displayContent;
        if (this.mKeyguardShowing) {
            warning("KeyguardShowing TopFullscreenOpaqueWin invalid", new Object[0]);
            return;
        }
        int num = 0;
        this.hasMultiFullOpaqueWinShowOnScreen = false;
        boolean holdsLock = false;
        try {
            displayContent = defaultDisplayContentLw();
        } catch (Exception ex) {
            warning("getTopFullscreenOpaqueWindowForFingerprint Exception: " + ex, new Object[0]);
        }
        if (displayContent == null) {
            warning("displayContent null.", new Object[0]);
            return;
        }
        holdsLock = Thread.holdsLock(this.mWMS.mGlobalLock);
        DisplayPolicy policy = displayContent.getDisplayPolicy();
        if (holdsLock) {
            num = getFullscreenOpaqueWin(policy);
        } else {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    num = getFullscreenOpaqueWin(policy);
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
        this.mSetStatusBarColor = false;
        if (this.mTopFullscreenOpaqueWin != null) {
            int tmpVisibility = getSystemUiVisibility(this.mTopFullscreenOpaqueWin);
            if ((tmpVisibility & 8192) != 0) {
                this.mSetStatusBarColor = true;
                this.mStatusBarColorLog = 0;
            }
        } else {
            warning("TopFullscreenOpaqueWin null", new Object[0]);
        }
        debug("get topFullscreenOpaqueWin, holds=" + holdsLock + ", statusBar invert color=" + this.mSetStatusBarColor + ", fullW num=" + num, new Object[0]);
    }

    private int getFullscreenOpaqueWin(DisplayPolicy policy) {
        this.hasMultiFullOpaqueWinShowOnScreen = false;
        WindowState w = policy.getTopFullscreenOpaqueWindowForFingerprint();
        this.mTopFullscreenOpaqueWin = w;
        if (this.mLauncherState.isHiBoardOrHome(w)) {
            return 1;
        }
        int size = 0;
        try {
            this.mOtherFullOpaqueWindows = policy.getOtherFullscreenOpaqueWindowsLw();
        } catch (Exception ex) {
            warning("get OtherFullscreenOpaqueWin Exception: " + ex, new Object[0]);
        }
        if (this.mOtherFullOpaqueWindows != null && !this.mOtherFullOpaqueWindows.isEmpty() && (size = this.mOtherFullOpaqueWindows.size()) != 0 && size <= 4) {
            this.hasMultiFullOpaqueWinShowOnScreen = true;
            return size + 1;
        }
        return 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onStartedGoingToSleepInternal() throws InterruptedException, IOException {
        this.mDeviceInteractive = false;
        this.mAuthInteractive = false;
        this.mTopActivityDrawn = false;
        this.mImeWindowVisible = false;
        this.mAfterUnlockFocusWindowGainedFocus = false;
        this.mSnapshotUnlockClosedTransitionAnim = false;
        this.mUnlockModule = 0;
        if (!this.mKeyguardShowing) {
            this.mGoogleReason = null;
            this.mRecordFinishDrawingWin = null;
            this.mGoogleSpeedAnalysis = 0;
            this.mSnapshotPortrait = true;
            this.mTopAcitivityChanged = false;
            this.mHandler.removeMessages(16);
            this.mHandler.removeMessages(25);
            timeoutRemoveSnapshot(0L, true);
            getDefaultDisplayRotation();
            this.mTopActivity = activityOfWindow(this.mWinUsedForCapture);
            this.mScreenOffActivity = this.mTopActivity;
            this.mUnlockActivity = this.mTopActivity;
            this.mScreenOffGameRotation = this.mSettingsMonitor.isLockGameRotation();
            getAppFixOrientation(this.mTopActivity);
            if (this.mSnapshotWindowFold != null) {
                this.mSnapshotWindowFold.setScreenOffDeviceState();
            }
            this.mWallpaperState.checkWallpaperType(this.mWinUsedForCapture);
            if (setGoogleUnlock()) {
                info("setGoogleUnlock, reason: " + this.mGoogleReason, new Object[0]);
            } else {
                TaskSnapshot snapshot = doSnapshot(this.mTopActivity);
                setSnapshotBmp(snapshot);
            }
        } else {
            timeoutRemoveSnapshot(0L);
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mNotificationShadeHidden = false;
                surfaceShow(this.mWinFingerprintUiIcon);
                if (this.mHandler.hasMessages(17)) {
                    this.mHandler.removeMessages(17);
                    surfaceShow(this.mWinNotificationShade);
                    if (FingerprintConfig.isFlipDevice()) {
                        surfaceShow(this.mFlipKeyguardWin);
                    }
                }
                restoreShowWallpaperDelay(0);
                info("StartedGoingToSleep show end", new Object[0]);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private boolean setGoogleUnlock() {
        boolean isAppExitingOrOpening = false;
        try {
            if (this.mWMS.getRecentsAnimationController() != null) {
                isAppExitingOrOpening = this.mWMS.getRecentsAnimationController().isAnimRunning();
            }
        } catch (Exception e) {
            warning("RecentsAnimationController == null," + e, new Object[0]);
        }
        DisplayContent displayContent = defaultDisplayContentLw();
        if (this.mWMS.isVivoFreeformValid() && this.mWMS.isInVivoFreeform() && displayContent != null && displayContent.getDefaultTaskDisplayArea().hasVisibleVivoFreeformTask()) {
            info("multi windows", new Object[0]);
            this.mGoogleReason = "multi_window";
            return true;
        }
        if (isAppExitingOrOpening && !this.mLauncherState.isHomePageWithAnim()) {
            info("google activity " + isAppExitingOrOpening, new Object[0]);
            this.mGoogleReason = "recent_exit";
            return true;
        }
        if (isGoogleActivity()) {
            return true;
        }
        if (isIMEWindowShowing()) {
            info("ime window showing", new Object[0]);
            this.mImeWindowVisible = true;
            this.mGoogleReason = "input";
            return true;
        }
        if (this.mInputMonitor.isActionMove() && (this.mLauncherState.isHomePage() || this.mLauncherState.isLeftPage())) {
            info("unpredict launcher state", new Object[0]);
            this.mGoogleReason = "launcher_move";
            return true;
        }
        if (this.mIsScreenRotating) {
            info("screen rotating", new Object[0]);
            this.mGoogleReason = "rotation";
            return true;
        }
        if (isFlipDeviceAndFold() && this.mDisplayRotation == 1) {
            info("flip rotation is 90", new Object[0]);
            this.mGoogleReason = "flip_90";
            return true;
        }
        if (FtBuild.isOverSeas() || !this.mSettingsMonitor.isRealTimeBlurEnable() || !this.mLauncherState.isHomePage() || this.mLauncherState.IconAnimIsEnable() || !this.mWallpaperState.isLive()) {
            return false;
        }
        info("home page, no icon anim and dynamic wallpaper", new Object[0]);
        this.mGoogleReason = "home_dynamic";
        return true;
    }

    private boolean isIMEWindowShowing() {
        DisplayContent dc = defaultDisplayContentLw();
        return (dc == null || dc.mInputMethodWindow == null || !dc.mInputMethodWindow.isVisible()) ? false : true;
    }

    private boolean isIMEWindowShowingWhenFingerOrFaceUnlock() {
        return this.mImeWindowVisible && (this.mUnlockModule == 1 || this.mUnlockModule == 2 || this.mUnlockModule == 4);
    }

    private boolean rCanShowWhenLocked(ActivityRecord r) {
        boolean ret = false;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                try {
                    ret = r.canShowWhenLocked();
                } catch (Exception e) {
                    VSlog.w("SnapshotWindow", "rCanShowWhenLocked err :  " + e);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return ret;
    }

    private boolean winCanShowWhenLocked(WindowState w) {
        boolean ret = false;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                try {
                    ret = w.canShowWhenLocked();
                } catch (Exception e) {
                    VSlog.w("SnapshotWindow", "winCanShowWhenLocked err :  " + e);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return ret;
    }

    private boolean isGoogleActivity() {
        if (focusAppIsInActivityList(SnapshotConfig.USE_GOOGLE_ACTIVITY_LIST)) {
            this.mGoogleReason = "list";
            return true;
        }
        if (this.mWinUsedForCapture != null) {
            if (winCanShowWhenLocked(this.mWinUsedForCapture)) {
                this.mGoogleReason = "lock_show";
                return true;
            }
            if (this.mWinUsedForCapture.isSecureLocked()) {
                this.mGoogleReason = MEMCController.KEY_SECURE;
                return true;
            }
            if (!FingerprintConfig.isPadDevice() && this.mLauncherState.isHiBoardOrHome(this.mWinUsedForCapture) && (this.mDisplayRotation == 1 || this.mDisplayRotation == 3)) {
                debug("launcher is Landscape " + this.mDisplayRotation, new Object[0]);
                this.mGoogleReason = "launcher_land";
                return true;
            }
        }
        return false;
    }

    private int getSystemUiVisibility(WindowState win) {
        if (win == null) {
            return 0;
        }
        try {
            if (win.mAttrs == null) {
                return 0;
            }
            WindowManager.LayoutParams attrs = win.mAttrs;
            int vis = attrs.systemUiVisibility | attrs.subtreeSystemUiVisibility;
            return vis;
        } catch (Exception e) {
            warning("getSystemUiVisibility. Exception: ", e);
            return 0;
        }
    }

    private void setSnapshotBmp(TaskSnapshot snapshot) throws IOException {
        if (snapshot == null) {
            warning("snapshot == null " + this.mTopActivity, new Object[0]);
            return;
        }
        info("snapshot=" + snapshot, new Object[0]);
        updateTopActivity(this.mTopActivity, this.mWinUsedForCapture);
        this.mWindowingMode = snapshot.getWindowingMode();
        debug("setSnapshotBmp() snapshot getWindowingMode: " + this.mWindowingMode, new Object[0]);
        boolean needSnapshot = true;
        if (isFlipDeviceAndFold()) {
            this.mSnapshotPortrait = 2 == snapshot.getOrientation();
        } else {
            this.mSnapshotPortrait = 1 == snapshot.getOrientation();
        }
        info("snapshotPortrait:%b, realSnapshot:%b, displayLandscape:%b, appFixedLandscape:%b", Boolean.valueOf(this.mSnapshotPortrait), Boolean.valueOf(snapshot.isRealSnapshot()), Boolean.valueOf(isDisplayLandscape()), Boolean.valueOf(this.mIsFixedOrientationLandscape));
        if (this.mSnapshotPortrait && isDisplayLandscape()) {
            if (this.mIsFixedOrientationLandscape == isDisplayLandscape()) {
                this.mSnapshotPortrait = false;
            } else {
                needSnapshot = false;
            }
        }
        if (this.mSnapshotWindowFold != null && !this.mSnapshotWindowFold.screenLayoutMatchDevice(snapshot.getConfiguration()) && !this.mLauncherState.isHomePageWithAnim()) {
            needSnapshot = false;
            this.mGoogleReason = "device_change";
            info("setSnapshotBmp(), google reason: " + this.mGoogleReason + ", snapshot screenLayout is not match device", new Object[0]);
        }
        if (FingerprintConfig.isFlipDevice() && !this.mSnapshotPortrait && this.mLauncherState.isLauncherPkg(toActivityString(this.mTopActivity))) {
            this.mGoogleReason = "launcher_land";
            info("setSnapshotBmp(), google reason: " + this.mGoogleReason, new Object[0]);
            return;
        }
        if (this.mWindowingMode == 2) {
            this.mGoogleReason = "app_pinned";
            info("setSnapshotBmp(), google reason: " + this.mGoogleReason + ", window is in pinned mode", new Object[0]);
            return;
        }
        if (needSnapshot && snapshot.isRealSnapshot()) {
            Bitmap bmp = snapshotToBitmap(snapshot);
            write2file(bmp);
            if (!this.mLauncherState.IconAnimIsEnable() && this.mLauncherState.isLaunchDrawer(snapshot) && !FingerprintConfig.isFlipDevice()) {
                this.mHasSurfaceView = false;
                setSnapshotUsedWindow(null);
                this.mGoogleReason = "lan_alpha";
                info("setSnapshotBmp(), google reason: " + this.mGoogleReason, new Object[0]);
                return;
            }
            if (!this.mSnapshotPortrait && !this.mIsFixedOrientationLandscape && isWechatActivity(this.mTopActivity)) {
                this.mHasSurfaceView = false;
                setSnapshotUsedWindow(null);
                this.mGoogleReason = "app_not_fixed_landscape";
                info("setSnapshotBmp(), google reason: " + this.mGoogleReason, new Object[0]);
                return;
            }
            if (bmp != null) {
                this.mSnapshotBmp = bmp;
                this.mGoogleReason = null;
                this.mSysUiVis = getSystemUiVisibility(this.mWinUsedForCapture);
                info("snapshot is ok", new Object[0]);
            } else {
                this.mGoogleReason = "bmp_null";
                info("setSnapshotBmp(), google reason: " + this.mGoogleReason, new Object[0]);
            }
        }
        if (!FingerprintConfig.isPadDevice() && !this.mSnapshotPortrait) {
            drawLandscapeBitmap();
        }
        this.mHasSurfaceView = getTopHasSurfaceView();
    }

    private void drawLandscapeBitmap() {
        if (this.mSnapshotBmp != null) {
            Matrix matrix = new Matrix();
            matrix.postRotate(this.mDisplayRotation == 3 ? 270.0f : 90.0f);
            int width = this.mSnapshotBmp.getWidth();
            int height = this.mSnapshotBmp.getHeight();
            try {
                this.mLandscapeBitmap = Bitmap.createBitmap(this.mSnapshotBmp, 0, 0, width, height, matrix, true);
                info("Landscape snapshot is ok", new Object[0]);
            } catch (IllegalArgumentException e) {
                warning("IllegalArgumentException", new Object[0]);
            }
        }
    }

    public void notifySetShown(WindowState win) {
        if (!checkPermission()) {
            return;
        }
        this.mHandler.obtainMessage(12, win).sendToTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void finishDrawingInternal(WindowState win) throws InterruptedException {
        if (this.mWinSnapshot != null && win != null) {
            WindowManager.LayoutParams attr = win.mAttrs;
            CharSequence title = attr != null ? attr.getTitle() : null;
            if (this.mLatch != null && TextUtils.equals(title, "SnapshotWindow")) {
                debug("SnapshotDrawn", new Object[0]);
                try {
                    this.mLatch.countDown();
                } catch (Exception e) {
                    warning("countDown Exception: " + e, new Object[0]);
                }
                this.mSnapshotDrawn = true;
                return;
            }
        }
        if (this.mSnapshotView != null && win != null && this.mFastunlockShowingSnapshot) {
            if (!this.mWinList.isEmpty()) {
                if (!this.mTopActivityDrawn) {
                    boolean defaultAllActivityDrawn = true;
                    try {
                        ListIterator<WaitingWindowState> it = this.mWinList.listIterator();
                        while (it.hasNext()) {
                            WaitingWindowState wws = it.next();
                            if (activityHasWindow(wws.win)) {
                                if (wws.win == win) {
                                    wws.drawn = true;
                                    it.set(wws);
                                    info("finishDrawingInternal=" + wws + ", allDrawn=" + defaultAllActivityDrawn + ", keyguardShowing=" + this.mKeyguardShowing, new Object[0]);
                                }
                                defaultAllActivityDrawn &= wws.drawn;
                            } else {
                                it.remove();
                            }
                        }
                        if (defaultAllActivityDrawn) {
                            this.mTopActivityDrawn = true;
                            checkUnlockEndAndRemoveSnapshot(true);
                            return;
                        }
                        return;
                    } catch (Exception e2) {
                        warning("Exception: ", e2);
                        return;
                    }
                }
                return;
            }
            if (this.mWinUsedForCapture != null && this.mWinUsedForCapture == win) {
                info("finishDrawingLocked=" + win + ", mKeyguardShowing=" + this.mKeyguardShowing, new Object[0]);
                this.mTopActivityDrawn = true;
                checkUnlockEndAndRemoveSnapshot(true);
                return;
            }
            return;
        }
        if (this.mSnapshotView == null && this.mRecordFinishDrawingWin != null && this.mRecordFinishDrawingWin == win) {
            info("finishDrawingLocked=" + win + ", mKeyguardShowing=" + this.mKeyguardShowing, new Object[0]);
            this.mHandler.removeMessages(16);
            AnalysisManager.trace("finishDrawing");
            if (this.mGoogleSpeedAnalysis == 3) {
                if (this.mDisplayBrightness > 0.0f) {
                    googleSpeedExit("offSpeedExit");
                    return;
                } else {
                    this.mGoogleSpeedAnalysis = 4;
                    return;
                }
            }
            if (this.mGoogleSpeedAnalysis == 1) {
                if (!this.mKeyguardShowing) {
                    googleSpeedExit("onSpeedExit");
                } else {
                    this.mGoogleSpeedAnalysis = 2;
                }
            }
        }
    }

    private boolean activityHasWindow(WindowState win) {
        if (win != null && this.mTopActivity != null && this.mTopActivity.mChildren != null) {
            try {
                ArrayList<WindowState> children = new ArrayList<>((Collection<? extends WindowState>) this.mTopActivity.mChildren);
                for (int i = 0; i < children.size(); i++) {
                    WindowState w = children.get(i);
                    if (win == w) {
                        return true;
                    }
                }
                return false;
            } catch (Exception e) {
                warning("activityHasWindow. Exception: ", e);
                return false;
            }
        }
        return false;
    }

    public void addSnapshotWinLocked(WindowState win) throws InterruptedException {
        if (!checkPermission()) {
            return;
        }
        if (this.mHandler.getLooper().isCurrentThread()) {
            addSnapshotWinInternal(win);
        } else {
            this.mHandler.obtainMessage(13, win).sendToTarget();
        }
    }

    public void removeSnapshotWinLocked(WindowState win) {
        if (!checkPermission() && isWindowNull(win)) {
            return;
        }
        if (win != null && win.mAttrs != null && win.mAttrs.getTitle() != null) {
            String title = win.mAttrs.getTitle().toString();
            if (BLACK_WINDOW_TITLE.equals(title)) {
                updateNotificationShadeLayer(0);
            }
        }
        if (this.mHandler.getLooper().isCurrentThread()) {
            removeSnapshotWinInternal(win);
        } else {
            this.mHandler.obtainMessage(14, win).sendToTarget();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reparentSurfaceControlToFocusTask(int type, int arg2, Object obj) {
        SurfaceControl.Transaction transaction = getSyncTransaction();
        if (type == REPARENT_TYPE_SNAPSHOT) {
            WindowState win = this.mWinSnapshot;
            if (win == null || this.mWinUsedForCapture == null || this.mWinUsedForCapture.getRootTask() == null || this.mWinUsedForCapture.getRootTask().getSurfaceControl() == null || transaction == null) {
                return;
            }
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    try {
                        debug("reparent: " + this.mWinUsedForCapture.getRootTask().getSurfaceControl(), new Object[0]);
                        this.mWinUsedForCapture.mToken.getPendingTransaction().reparent(this.mSC, this.mWinUsedForCapture.getRootTask().getSurfaceControl());
                        win.mToken.getPendingTransaction().reparent(win.getSurfaceControl(), this.mSC);
                        transaction.setLayer(this.mSC, 2147483645);
                        transaction.show(this.mSC);
                    } catch (Exception e) {
                        VSlog.w("SnapshotWindow", "reparent err :  ", e);
                    }
                } finally {
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            return;
        }
        if (type == REPARENT_TYPE_UD_FINGER) {
            this.mFpIconWinManager.reparent(this.mWinFingerprintUiIcon, (WindowState) obj, arg2);
            return;
        }
        if (type == REPARENT_TYPE_AOD) {
            if (this.mWinAod == null || this.mWinBlack == null || this.mWinAod.getSurfaceControl() == null || this.mWinBlack.getSurfaceControl() == null || transaction == null) {
                debug("reparent REPARENT_TYPE_AOD: mWinAod = " + this.mWinAod + " mWinBlack = " + this.mWinBlack, new Object[0]);
                return;
            }
            WindowManagerGlobalLock windowManagerGlobalLock2 = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock2) {
                try {
                    try {
                        debug("reparent: " + this.mWinAod.getSurfaceControl() + " to " + this.mWinBlack.getSurfaceControl(), new Object[0]);
                        transaction.reparent(this.mWinAod.getSurfaceControl(), this.mWinBlack.getSurfaceControl());
                        transaction.setLayer(this.mWinAod.getSurfaceControl(), BarAnimController.BAR_ANIM_Z_OF_DISPLAY_AREA);
                    } catch (Exception e2) {
                        VSlog.w("SnapshotWindow", "reparent err :  ", e2);
                    }
                } finally {
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addSnapshotWinInternal(WindowState win) throws InterruptedException {
        int displayId;
        if (!surfaceControlNotNull(win)) {
            return;
        }
        if (win.mAttrs != null && win.mAttrs.getTitle() != null) {
            String title = win.mAttrs.getTitle().toString();
            if (SystemProperties.getInt("persist.snapshot.dbg.print", 0) == 1) {
                debug("addSnapshotWinInternal, win title = " + title, new Object[0]);
            }
            if ("SnapshotWindow".equals(title) && this.mWinSnapshot == null) {
                this.mWinSnapshot = win;
                this.mHandler.obtainMessage(20, REPARENT_TYPE_SNAPSHOT, 0).sendToTarget();
            } else if (AOD_WINDOW_TITLE.equals(title) && this.mWinAod == null) {
                this.mWinAod = win;
                debug("addSnapshotWinInternal, win title = " + title, new Object[0]);
                if ((isSupport8T() && !this.IS_CAPACITIVE) || this.mSettingsMonitor.combineEnabled()) {
                    this.mHandler.obtainMessage(20, REPARENT_TYPE_AOD, 0).sendToTarget();
                }
            } else if (BLACK_WINDOW_TITLE.equals(title) && this.mWinBlack == null) {
                debug("addSnapshotWinInternal, win title = " + title, new Object[0]);
                if ((isSupport8T() && !this.IS_CAPACITIVE) || this.mSettingsMonitor.combineEnabled()) {
                    this.mHandler.obtainMessage(20, REPARENT_TYPE_AOD, 0).sendToTarget();
                }
                this.mWinBlack = win;
                updateNotificationShadeLayer(1);
                if (this.mFpIconWinManager.isWinAdded(this.mWinBlack, this.mWinFingerprintUiIcon)) {
                    Handler handler = this.mHandler;
                    int i = REPARENT_TYPE_UD_FINGER;
                    Objects.requireNonNull(this.mFpIconWinManager);
                    handler.obtainMessage(20, i, 0, this.mWinBlack).sendToTarget();
                }
            } else if (BLACK_WINDOW_SECONDARY_TITLE.equals(title) && this.mWinBlackSecondary == null) {
                debug("addSnapshotWinInternal, win title = " + title, new Object[0]);
                this.mWinBlackSecondary = win;
            } else if (KEYGUARD_WINDOW_TITLE.equals(title) && this.mWinNotificationShade == null) {
                this.mWinNotificationShade = win;
            } else if (FLIP_KEYGUARD_WINDOW_TITLE.equals(title) && this.mFlipKeyguardWin == null) {
                this.mFlipKeyguardWin = win;
            } else if (FLIP_SYSTEMUI_WINDOW_TITLE.equals(title) && this.mFlipSystemUiWin == null) {
                this.mFlipSystemUiWin = win;
            } else if (win.mAttrs != null && win.mAttrs.type == 2013 && win != this.mWinWallpaper) {
                if (FingerprintConfig.isFlipDevice()) {
                    WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            displayId = win.getDisplayId();
                        } catch (Throwable th) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            throw th;
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    if (displayId == 0) {
                        debug("wallPaper:" + win + ", displayId:" + displayId, new Object[0]);
                        this.mWinWallpaper = win;
                        this.mWallpaperState.setWindowState(win);
                    }
                } else {
                    this.mWinWallpaper = win;
                    this.mWallpaperState.setWindowState(win);
                }
            } else if (FP_UI_ICON_WINDOW_TITLE.equals(title) && this.mWinFingerprintUiIcon == null) {
                WindowState targetWindow = getFpIconTargetWindow();
                debug("addSnapshotWinInternal, win title = " + title + ", target win: " + targetWindow, new Object[0]);
                this.mWinFingerprintUiIcon = win;
                if (targetWindow != null) {
                    Handler handler2 = this.mHandler;
                    int i2 = REPARENT_TYPE_UD_FINGER;
                    Objects.requireNonNull(this.mFpIconWinManager);
                    handler2.obtainMessage(20, i2, 0, targetWindow).sendToTarget();
                }
            } else if (title.startsWith(KEYGUARD_TOP_SECURITY) && this.mWinKeyguardTopSecurity == null) {
                debug("addSnapshotWinInternal, win title = " + title, new Object[0]);
                this.mWinKeyguardTopSecurity = win;
                if (this.mFpIconWinManager.isWinAdded(this.mWinFingerprintUiIcon, this.mWinKeyguardTopSecurity)) {
                    Handler handler3 = this.mHandler;
                    int i3 = REPARENT_TYPE_UD_FINGER;
                    Objects.requireNonNull(this.mFpIconWinManager);
                    handler3.obtainMessage(20, i3, 0, this.mWinKeyguardTopSecurity).sendToTarget();
                }
            } else if (isInReparentWindowList(title) && System.identityHashCode(win) != System.identityHashCode(this.mWinTopReparent) && shouldUpdateTopReparentWin(win, title, this.mWinTopReparent)) {
                debug("new top reparent win, title = " + title + ", dialogInKeyguard: " + this.mDialogInKeyguard, new Object[0]);
                this.mWinTopReparent = win;
                if (this.mFpIconWinManager.isWinAdded(this.mWinFingerprintUiIcon, this.mWinTopReparent) && !this.mDialogInKeyguard) {
                    Handler handler4 = this.mHandler;
                    int i4 = REPARENT_TYPE_UD_FINGER;
                    Objects.requireNonNull(this.mFpIconWinManager);
                    handler4.obtainMessage(20, i4, 0, this.mWinTopReparent).sendToTarget();
                }
            } else if (AOD_SILENT_WINDOW_TITLE.equals(title) && this.mWinAodSilent == null) {
                this.mWinAodSilent = win;
            }
        }
        if (this.mSnapshotView != null && this.mWinUsedForCapture != null && this.mWinUsedForCapture == win && this.mFastunlockShowingSnapshot && this.mTopActivityDrawn && isDisplayLandscape() && this.mUnlockAndDrawnTime > 0) {
            long diffTime = SystemClock.elapsedRealtime() - this.mUnlockAndDrawnTime;
            if (diffTime > 0 && diffTime < getUnlockRemoveTime()) {
                long totalDelay = (getUnlockRemoveTime() + DELAY_UNLOCKED_REMOVE_PLUS) - diffTime;
                debug("addSnapshotWinLocked:diffTime=" + diffTime + ",delay=" + totalDelay, new Object[0]);
                timeoutRemoveSnapshot(totalDelay, true);
                this.mUnlockAndDrawnTime = 0L;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeSnapshotWinInternal(WindowState win) {
        if (win != null && win.mAttrs != null && win.mAttrs.getTitle() != null) {
            String title = win.mAttrs.getTitle().toString();
            if (SystemProperties.getInt("persist.snapshot.dbg.print", 0) == 1) {
                debug("removeSnapshotWinInternal, win title = " + title, new Object[0]);
            }
            if ("SnapshotWindow".equals(title)) {
                this.mWinSnapshot = null;
                return;
            }
            if (AOD_WINDOW_TITLE.equals(title)) {
                this.mWinAod = null;
                return;
            }
            if (BLACK_WINDOW_TITLE.equals(title)) {
                this.mWinBlack = null;
                boolean targetWinEmpty = isAllFpIconTargetWindowEmpty();
                debug("remove black window: " + win + ", all target win empty: " + targetWinEmpty, new Object[0]);
                if (targetWinEmpty) {
                    Handler handler = this.mHandler;
                    int i = REPARENT_TYPE_UD_FINGER;
                    Objects.requireNonNull(this.mFpIconWinManager);
                    handler.obtainMessage(20, i, 1).sendToTarget();
                    return;
                }
                return;
            }
            if (title.startsWith(KEYGUARD_TOP_SECURITY)) {
                this.mWinKeyguardTopSecurity = null;
                boolean targetWinEmpty2 = isAllFpIconTargetWindowEmpty();
                debug("remove keyguard top security window: " + win + ", all target win empty: " + targetWinEmpty2, new Object[0]);
                if (targetWinEmpty2) {
                    Handler handler2 = this.mHandler;
                    int i2 = REPARENT_TYPE_UD_FINGER;
                    Objects.requireNonNull(this.mFpIconWinManager);
                    handler2.obtainMessage(20, i2, 1).sendToTarget();
                    return;
                }
                return;
            }
            if (isInReparentWindowList(title)) {
                WindowState topMainWin = getTopRunningActivityMainWindow();
                if (topMainWin != null && topMainWin.mAttrs != null && topMainWin.mAttrs.getTitle() != null) {
                    String winTitle = topMainWin.mAttrs.getTitle().toString();
                    if (isInReparentWindowList(winTitle) && shouldUpdateTopReparentWin(topMainWin, winTitle, this.mWinTopReparent)) {
                        debug("top reparent win change to " + winTitle, new Object[0]);
                        this.mWinTopReparent = topMainWin;
                        if (this.mFpIconWinManager.isWinAdded(this.mWinFingerprintUiIcon, this.mWinTopReparent)) {
                            Handler handler3 = this.mHandler;
                            int i3 = REPARENT_TYPE_UD_FINGER;
                            Objects.requireNonNull(this.mFpIconWinManager);
                            handler3.obtainMessage(20, i3, 0, this.mWinTopReparent).sendToTarget();
                            return;
                        }
                        return;
                    }
                    return;
                }
                Handler handler4 = this.mHandler;
                int i4 = REPARENT_TYPE_UD_FINGER;
                Objects.requireNonNull(this.mFpIconWinManager);
                handler4.obtainMessage(20, i4, 1).sendToTarget();
                this.mWinTopReparent = null;
                return;
            }
            if (BLACK_WINDOW_SECONDARY_TITLE.equals(title)) {
                debug("remove black window :" + win, new Object[0]);
                this.mWinBlackSecondary = null;
                return;
            }
            if (KEYGUARD_WINDOW_TITLE.equals(title)) {
                debug("remove mWinNotificationShade:" + win, new Object[0]);
                this.mWinNotificationShade = null;
                this.mLastNotificationShade = null;
                this.mNotificationShadeLastLayer = -1;
                this.mIsNotificationShadeParentVivoDisplayOverlay = false;
                return;
            }
            if (FLIP_KEYGUARD_WINDOW_TITLE.equals(title)) {
                debug("remove Keyguard Win:" + win, new Object[0]);
                this.mFlipKeyguardWin = null;
                return;
            }
            if (FLIP_SYSTEMUI_WINDOW_TITLE.equals(title)) {
                debug("remove SystemUi Win:" + win, new Object[0]);
                this.mFlipSystemUiWin = null;
                return;
            }
            if (win.mAttrs != null && win.mAttrs.type == 2013 && win == this.mWinWallpaper) {
                debug("remove mWinWallpaper: " + win, new Object[0]);
                this.mWinWallpaper = null;
                return;
            }
            if (FP_UI_ICON_WINDOW_TITLE.equals(title)) {
                debug("remove UDfinger:" + win, new Object[0]);
                this.mWinFingerprintUiIcon = null;
            } else if ((win.mAttrs.flags & 2) != 0 && win.mAttrs.dimAmount > 0.01f) {
                this.mSnapshotWindowDim.removeDimLayerWin(win);
            } else if (AOD_SILENT_WINDOW_TITLE.equals(title)) {
                this.mWinAodSilent = null;
            }
        }
    }

    private boolean isWindowNull(WindowState win) {
        if (win != null && win.mAttrs != null && win.mAttrs.getTitle() != null) {
            String title = win.mAttrs.getTitle().toString();
            if ("SnapshotWindow".equals(title) && this.mWinSnapshot != null) {
                return false;
            }
            if (AOD_WINDOW_TITLE.equals(title) && this.mWinAod != null) {
                return false;
            }
            if (BLACK_WINDOW_TITLE.equals(title) && this.mWinBlack != null) {
                return false;
            }
            if (BLACK_WINDOW_SECONDARY_TITLE.equals(title) && this.mWinBlackSecondary != null) {
                return false;
            }
            if (KEYGUARD_WINDOW_TITLE.equals(title) && this.mWinNotificationShade != null) {
                return false;
            }
            if (FLIP_KEYGUARD_WINDOW_TITLE.equals(title) && this.mFlipKeyguardWin != null) {
                return false;
            }
            if (FLIP_SYSTEMUI_WINDOW_TITLE.equals(title) && this.mFlipSystemUiWin != null) {
                return false;
            }
            if (win.mAttrs != null && win.mAttrs.type == 2013 && this.mWinWallpaper != null) {
                return false;
            }
            if (!FP_UI_ICON_WINDOW_TITLE.equals(title) || this.mWinFingerprintUiIcon == null) {
                return !AOD_SILENT_WINDOW_TITLE.equals(title) || this.mWinAodSilent == null;
            }
            return false;
        }
        return true;
    }

    private WindowState getFpIconTargetWindow() {
        if (this.mDialogInKeyguard) {
            if (this.mWinBlack != null) {
                return this.mWinBlack;
            }
            if (this.mWinKeyguardTopSecurity != null) {
                return this.mWinKeyguardTopSecurity;
            }
            return null;
        }
        if (this.mWinTopReparent != null) {
            return this.mWinTopReparent;
        }
        return null;
    }

    private boolean isAllFpIconTargetWindowEmpty() {
        return this.mWinBlack == null && this.mWinKeyguardTopSecurity == null;
    }

    private boolean isOtherTargetWindowEmpty() {
        return this.mWinKeyguardTopSecurity == null;
    }

    private WindowState getTopRunningActivityMainWindow() {
        ActivityRecord activityRecord = getTopRunningActivity();
        if (activityRecord == null) {
            return null;
        }
        try {
            WindowState mainWin = activityRecord.findMainWindow();
            return mainWin;
        } catch (Exception e) {
            warning("Exception: " + e, new Object[0]);
            return null;
        }
    }

    private boolean isInReparentWindowList(String winTitle) {
        if (winTitle == null) {
            return false;
        }
        return FingerprintIconWindow.STR_BIOMETRIC_PROMPT.equals(winTitle) || winTitle.endsWith(FingerprintIconWindow.STR_BIOMETRIC_PROMPT) || winTitle.endsWith("com.android.settings/com.vivo.settings.secret.PasswordActivity") || winTitle.endsWith(FingerprintIconWindow.STR_APP_ENCRYPTION_MULTI) || winTitle.endsWith(FingerprintIconWindow.STR_APP_ENCRYPTION_VERIFY) || winTitle.endsWith(FingerprintIconWindow.STR_ENROLL) || FingerprintIconWindow.STR_SETTINGS_VERIFY.equals(winTitle) || FingerprintIconWindow.STR_CHILDREN_VERIFY.equals(winTitle);
    }

    private boolean shouldUpdateTopReparentWin(WindowState win, String winTitle, WindowState curTopReparentWin) {
        WindowState topMainWin;
        if (win == null || winTitle == null) {
            return false;
        }
        if (curTopReparentWin == null) {
            return true;
        }
        String endsWithTitle = getTargetEndsWithTitle(winTitle);
        if (endsWithTitle != null && curTopReparentWin.mAttrs != null && curTopReparentWin.mAttrs.getTitle() != null) {
            String curTopReparentWinTitle = curTopReparentWin.mAttrs.getTitle().toString();
            if (curTopReparentWinTitle.endsWith(endsWithTitle)) {
                int winLayer = 0;
                if (win.mPolicy != null) {
                    winLayer = win.mPolicy.getWindowLayerLw(win);
                }
                int curTopReparentWinLayer = 0;
                if (curTopReparentWin.mPolicy != null) {
                    curTopReparentWinLayer = curTopReparentWin.mPolicy.getWindowLayerLw(curTopReparentWin);
                }
                debug("shouldUpdateTopReparentWin, winLayer:%d, curWinLayer:%d", Integer.valueOf(winLayer), Integer.valueOf(curTopReparentWinLayer));
                if (winLayer < curTopReparentWinLayer) {
                    return false;
                }
                return true;
            }
        }
        String curTopReparentWinTitle2 = FingerprintIconWindow.STR_SETTINGS_VERIFY;
        if ((winTitle.equals(curTopReparentWinTitle2) || winTitle.endsWith(FingerprintIconWindow.STR_ENROLL)) && (topMainWin = getTopRunningActivityMainWindow()) != null && System.identityHashCode(topMainWin) == System.identityHashCode(curTopReparentWin)) {
            return false;
        }
        return true;
    }

    private String getTargetEndsWithTitle(String winTitle) {
        if (winTitle != null) {
            if (winTitle.endsWith("com.android.settings/com.vivo.settings.secret.PasswordActivity")) {
                return "com.android.settings/com.vivo.settings.secret.PasswordActivity";
            }
            if (winTitle.endsWith(FingerprintIconWindow.STR_APP_ENCRYPTION_MULTI)) {
                return FingerprintIconWindow.STR_APP_ENCRYPTION_MULTI;
            }
            if (winTitle.endsWith(FingerprintIconWindow.STR_APP_ENCRYPTION_VERIFY)) {
                return FingerprintIconWindow.STR_APP_ENCRYPTION_VERIFY;
            }
            return null;
        }
        return null;
    }

    public void vivoOnWindowFocusChanged(int displayId, WindowState oldFocus, WindowState newFocus) {
        if (!checkPermission() || displayId != 0) {
            return;
        }
        this.mRecordFocusedWin = newFocus;
        if (!this.mDeviceInteractive || this.mKeyguardShowing || this.mFastunlockShowingSnapshot) {
            FocusChangedWindowState focusChangedWins = new FocusChangedWindowState(oldFocus, newFocus);
            this.mHandler.obtainMessage(15, focusChangedWins).sendToTarget();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFocusWindowInternal(WindowState oldFocus, WindowState newFocus) throws InterruptedException {
        ActivityRecord focusActivityRecord;
        if (this.mWinSnapshot != null && newFocus != null && (focusActivityRecord = newFocus.mActivityRecord) != null && this.mTopActivity != null && this.mTopActivity == focusActivityRecord) {
            this.mAfterUnlockFocusWindowGainedFocus = true;
            checkUnlockEndAndRemoveSnapshot(false);
        }
        checkTopActivityChanged();
        if (newFocus != null && this.mHandler.hasMessages(24) && !isPrivacyActivity(newFocus.mActivityRecord)) {
            restoreShowWallpaperDelay(0);
            debug("restore hide wallpaper", new Object[0]);
        }
    }

    private void checkTopActivityChanged() throws InterruptedException {
        if (this.mSnapshotView != null && this.mFastunlockShowingSnapshot) {
            if (!this.mKeyguardShowing) {
                ActivityRecord activityRecord = getTopRunningActivity();
                boolean isFullScreenActivity = isFullScreenActivity(activityRecord);
                boolean isLauncherActivity = this.mLauncherState.isLauncherPkg(toActivityString(activityRecord));
                debug("new focus =" + activityRecord + " , isFullScreenActivity = " + isFullScreenActivity + " , isLauncherActivity = " + isLauncherActivity, new Object[0]);
                if (this.mTopActivity == null || activityRecord == null || this.mTopActivity == activityRecord) {
                    return;
                }
                if (isFullScreenActivity || isLauncherActivity) {
                    timeoutRemoveSnapshot(0L, true);
                    return;
                }
                return;
            }
            return;
        }
        checkSnapshotWinChanged(false);
    }

    private boolean isFullScreenActivity(ActivityRecord activityRecord) {
        DisplayContent displayContent = defaultDisplayContentLw();
        if (displayContent == null) {
            warning("displayContent null.", new Object[0]);
            return false;
        }
        DisplayPolicy policy = displayContent.getDisplayPolicy();
        WindowState w = policy.getTopFullscreenOpaqueWindowForFingerprint();
        if (w == null) {
            return false;
        }
        ActivityRecord topFullscreenActivity = w.getActivityRecord();
        if (topFullscreenActivity != activityRecord) {
            return false;
        }
        return true;
    }

    public void onCheckTopAppChanged() {
        if (!checkPermission()) {
            return;
        }
        if (!this.mDeviceInteractive || this.mKeyguardShowing || this.mFastunlockShowingSnapshot) {
            this.mHandler.removeMessages(18);
            this.mHandler.sendEmptyMessage(18);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAppChangedInternal() throws InterruptedException {
        checkTopActivityChanged();
    }

    private ActivityRecord activityOfWindow(WindowState w) {
        if (this.mWMS == null || this.mWMS.mRoot == null || w == null) {
            return null;
        }
        try {
            ActivityRecord r = w.mActivityRecord;
            return r;
        } catch (Exception ex) {
            warning("get OpaqueWin Activity. Exception: ", ex);
            return null;
        }
    }

    private ActivityRecord getTopRunningActivity() {
        if (this.mWMS == null || this.mWMS.mRoot == null) {
            return null;
        }
        try {
            ActivityRecord r = this.mWMS.mRoot.topRunningActivity();
            return r;
        } catch (Exception ex) {
            warning("get TopRunningActivity. Exception: ", ex);
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public ActivityRecord checkSnapshotWinChanged(boolean isRecheck) {
        if (this.mWMS == null || this.mWMS.mRoot == null || this.mWinUsedForCapture == null) {
            return null;
        }
        this.mCheckNum = isRecheck ? this.mCheckNum + 1 : 0;
        boolean snapshotUsedWindowVisible = false;
        try {
            snapshotUsedWindowVisible = this.mWinUsedForCapture.getTask().shouldBeVisible((ActivityRecord) null);
        } catch (Exception e) {
            warning("window task beVisible. Exception: ", new Object[0]);
        }
        ActivityRecord r = null;
        try {
            r = this.mWMS.mRoot.topRunningActivity();
            this.mUnlockActivity = r;
        } catch (Exception ex) {
            warning("get TopRunningActivity. Exception: " + ex, new Object[0]);
        }
        if ((r == null || (snapshotUsedWindowVisible && (r.isEmpty() || r.getChildCount() == 0))) && this.mCheckNum < CHECK_TOPAPP_RETRY_NUM) {
            warning("empty retry " + this.mCheckNum + " " + r, new Object[0]);
            if (this.mHandler.hasMessages(21)) {
                this.mCheckNum = this.mCheckNum > 0 ? this.mCheckNum - 1 : 0;
                this.mHandler.removeMessages(21);
            }
            this.mHandler.sendEmptyMessageDelayed(21, DELAY_CHECK_TOPAPP);
            return null;
        }
        info("snapshotUsedWindowVisible: " + snapshotUsedWindowVisible + ", top: " + toActivityString(r), new Object[0]);
        WindowState rMainWin = null;
        if (r != null) {
            try {
                rMainWin = r.findMainWindow();
            } catch (Exception e2) {
                warning("Exception: " + e2, new Object[0]);
            }
        }
        boolean needGoogleUnlock = false;
        if (snapshotUsedWindowVisible) {
            if (r != null) {
                if ((rMainWin != null && winCanShowWhenLocked(rMainWin)) || (rMainWin == null && rCanShowWhenLocked(r))) {
                    debug("new win show on keyguard, " + r, new Object[0]);
                    needGoogleUnlock = true;
                } else if (useGoogle() && this.mSnapshotBmp != null && !this.mLauncherState.isLeftPage() && (this.mUnlockModule != 2 || this.mAuthInteractive)) {
                    if (!this.mTopAcitivityChanged) {
                        this.mGoogleReason = null;
                        info("restore snapshot r:" + r, new Object[0]);
                    }
                } else if (!useGoogle() && !this.mLauncherState.isHiBoard(this.mWinUsedForCapture) && !isWinActivitySame(this.mWinUsedForCapture, rMainWin)) {
                    debug("top activity changed.", new Object[0]);
                    this.mTopAcitivityChanged = true;
                    needGoogleUnlock = true;
                }
                if (isPrivacyActivity(r)) {
                    this.mGoogleReason = "privacy_activity";
                    info("google reason: " + this.mGoogleReason, new Object[0]);
                }
            }
        } else if (isLauncherAndAnimEnable(r) && !this.mLauncherState.isSettingsLauncherPage(rMainWin) && !isDisplayLandscape() && !isFlipDeviceAndFold() && !this.mLauncherState.isHiBoard(this.mWinUsedForCapture)) {
            backToLauncherSnapshotUnlock(r);
            this.mWallpaperState.checkLauncherWallpaperType();
        } else {
            needGoogleUnlock = true;
        }
        if (needGoogleUnlock && !useGoogle()) {
            this.mGoogleReason = "app_change";
            info("google reason: " + this.mGoogleReason + ", snapshotUsedWindowVisible: " + snapshotUsedWindowVisible + ", " + r, new Object[0]);
        }
        return r;
    }

    private boolean isWinActivitySame(WindowState winForCapture, WindowState winTopRunning) {
        if (winForCapture == null || winForCapture.mAttrs == null || winTopRunning == null || winTopRunning.mAttrs == null) {
            return false;
        }
        CharSequence winForCaptureActivity = winForCapture.mAttrs.getTitle();
        CharSequence winTopRunningActivity = winTopRunning.mAttrs.getTitle();
        info("winForCaptureActivity:" + ((Object) winForCaptureActivity) + ", winTopRunningActivity:" + ((Object) winTopRunningActivity), new Object[0]);
        if (!TextUtils.equals(winForCaptureActivity, winTopRunningActivity)) {
            return false;
        }
        return true;
    }

    private void backToLauncherSnapshotUnlock(ActivityRecord topRunningActivity) {
        debug("back to launcher from " + this.mTopActivity, new Object[0]);
        this.mTopActivity = topRunningActivity;
        this.mUnlockActivity = this.mTopActivity;
        this.mGoogleReason = null;
        this.mSnapshotPortrait = true;
        try {
            WindowState w = topRunningActivity.findMainWindow();
            this.mTopFullscreenOpaqueWin = w;
            setSnapshotUsedWindow(w);
        } catch (Exception e) {
            warning("findMainWindow. Exception: " + e, new Object[0]);
        }
        updateTopActivity(topRunningActivity, this.mWinUsedForCapture);
        this.mWallpaperState.checkWallpaperType(this.mWinUsedForCapture);
        this.mHasSurfaceView = false;
    }

    private DisplayContent defaultDisplayContentLw() {
        DisplayContent displayContent = null;
        try {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    displayContent = this.mWMS.getDefaultDisplayContentLocked();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } catch (Exception ex) {
            warning("getDefaultDisplayContentLocked Exception : " + ex, new Object[0]);
        }
        return displayContent;
    }

    private String createdModule(int newModule) {
        String createdModule = "";
        if (newModule != 2 && isModuleCreate(2)) {
            createdModule = "fingerprint,";
        }
        if (newModule != 1 && isModuleCreate(1)) {
            createdModule = createdModule + "face,";
        }
        if (newModule != 4 && isModuleCreate(4)) {
            createdModule = createdModule + "keyguard,";
        }
        int length = createdModule.length();
        if (length == 0) {
            return "null";
        }
        if (createdModule.endsWith(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) {
            return createdModule.substring(0, length - 1);
        }
        return createdModule;
    }

    private boolean isModuleCreate(int module) {
        return (this.mSnapshotCreate & module) != 0;
    }

    private void updateGoogleReason() {
        if (this.mDebugUnlock != 0) {
            info("current is using debug unlock, don't update google reason", new Object[0]);
            return;
        }
        if (isDisplayLandscape() && !FingerprintConfig.isPadDevice()) {
            this.mGoogleReason = "landscape";
            return;
        }
        if (this.mSettingsMonitor.KeyguardOpenAppAfterUnlock() && this.mDeviceInteractive) {
            this.mGoogleReason = "keyguard_app";
            return;
        }
        if (isFlipDeviceAndFold() && this.mLauncherState != null && this.mLauncherState.isLauncherPkg(toActivityString(this.mTopActivity))) {
            this.mGoogleReason = "flip_launcher";
            return;
        }
        if (this.mSnapshotWindowFold != null && this.mSnapshotWindowFold.isScreenOffDeviceChange() && (!isLauncherAndAnimEnable(this.mTopActivity) || this.mLauncherState.isLeftPage())) {
            this.mGoogleReason = "device_change";
            return;
        }
        if (this.mScreenOffGameRotation && TextUtils.equals(toActivityString(this.mScreenOffActivity), toActivityString(this.mTopActivity))) {
            this.mGoogleReason = "game_rotation";
        } else if (this.mSnapshotBmp == null && this.mLauncherState != null && !this.mLauncherState.isHomePageWithAnim() && this.mGoogleReason == null) {
            this.mGoogleReason = "no_snapshotBmp";
        }
    }

    private boolean useGoogle() {
        if (this.mDebugUnlock == 3 && this.mSnapshotBmp != null) {
            return false;
        }
        if (this.mDebugUnlock == 2 || this.mGoogleReason != null) {
            return true;
        }
        if (!this.mScreenOnUseGoogle) {
            return false;
        }
        info("screen is on", new Object[0]);
        return true;
    }

    public boolean isGoogleUnlock() {
        if (!checkPermission()) {
            return false;
        }
        if (this.mDebugUnlock == 2) {
            return true;
        }
        return useGoogle() && this.mFpAuthSuccess;
    }

    public void focusAppHasDrawn(WindowState win, SurfaceControl.Transaction t) {
        if (this.mAppAuthRuquestShow && this.mWinSnapshot != null && win != null && this.mLauncherState.isHomePage() && this.mWinUsedForCapture == win) {
            try {
                if (surfaceControlNotNull(this.mWinSnapshot) && t != null) {
                    debug("hide snapshot cause launcher show. win= " + win, new Object[0]);
                    t.hide(this.mSC);
                }
            } catch (Exception e) {
                warning("hide err:", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void focusAppHasDrawnSetSnapshotAlpha() {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (surfaceControlNotNull(this.mWinSnapshot)) {
                    debug("Set snapshotWindow alpha to invisible when using blurred launcher.", new Object[0]);
                    surfaceAlpha(this.mWinSnapshot, 0.0f);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public boolean isHideByBiometric(WindowState win, float shownAlpha) {
        if (this.mSkipLog > 0 && ((!this.mAppAuthRuquestShow || !this.mNotificationShadeHidden) && isKeyguardWindow(win))) {
            this.mSkipLog = 0;
            warning("prepareToShowInTransaction setalpha:" + shownAlpha + ", " + win, new Object[0]);
            return false;
        }
        if (this.mAppAuthRuquestShow && ((this.mNotificationShadeHidden && isKeyguardWindow(win)) || win == this.mWinAod || win == this.mWinBlack)) {
            if ((this.mSkipLog & 15) == 0) {
                warning("skip setAlpha:" + shownAlpha + ", " + win, new Object[0]);
            }
            this.mSkipLog = isKeyguardWindow(win) ? this.mSkipLog + 1 : 0;
            return true;
        }
        if (win != this.mWinAod || !this.mHideAod) {
            return false;
        }
        warning("skip setAlpha:" + shownAlpha + ", " + win, new Object[0]);
        return true;
    }

    private boolean isKeyguardWindow(WindowState win) {
        return FingerprintConfig.isFlipDevice() ? win == this.mWinNotificationShade || win == this.mFlipKeyguardWin : win == this.mWinNotificationShade;
    }

    public void recentsAnimHideFocusActivity(Task restoreTargetBehindRootTask) {
        if (!checkPermission() || this.mWinUsedForCapture == null || !surfaceControlNotNull(this.mWinSnapshot)) {
            return;
        }
        ActivityRecord r = restoreTargetBehindRootTask.topRunningActivity();
        if (r == this.mWinUsedForCapture.mActivityRecord) {
            debug("focusActivityRecord hide", new Object[0]);
            this.mWinUsedForCapture.mToken.getPendingTransaction().hide(this.mSC);
        }
    }

    public void onDisplayStateChangeStart(long displayId, float brightness, int state) {
        if (displayId != 0 && !FingerprintConfig.isFlipDevice()) {
            return;
        }
        this.mDisplayStateStart = state;
    }

    public void onDisplayStateChangeFinished(long displayId, float brightness, int state) {
        if (displayId != 0 && !FingerprintConfig.isFlipDevice()) {
            return;
        }
        if (this.mDisplayBrightness <= 0.0f && brightness > 0.0f) {
            this.mHandler.sendEmptyMessage(23);
        }
        this.mDisplayBrightness = brightness;
        this.mDisplayState = state;
        if (state != 2) {
            this.mFakeScreenOff = false;
        }
        if (checkPermission() && brightness <= 0.0f && state == 2) {
            info("onDisplayStateChangeFinished, brightness:%f, displayState:%d, mWaitOnState:%s", Float.valueOf(brightness), Integer.valueOf(state), waitOnStateToStr(this.mWaitOnState));
            if (this.mWaitOnState == 2) {
                this.mWaitOnState = 0;
                long startTime = SystemClock.elapsedRealtime();
                firstFastLightLcd();
                if (this.mWMS != null) {
                    WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            surfaceAlphaForceApply(this.mWinBlack, 0.0f, false);
                        } catch (Throwable th) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            throw th;
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
                info("onDisplayStateChangeFinished time:" + (SystemClock.elapsedRealtime() - startTime), new Object[0]);
            }
            this.mWaitOnState = 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDisplayStateChangeFinishedInternal() {
        AnalysisManager.trace("fraLight");
        if (this.mGoogleSpeedAnalysis == 4 || (FingerprintConfig.isFlipDevice() && this.mWakeUpByFp)) {
            googleSpeedExit("offSpeedExit");
        }
    }

    private void googleSpeedExit(String speedExit) {
        AnalysisManager.trace(speedExit);
        this.mGoogleSpeedAnalysis = 0;
        this.mRecordFinishDrawingWin = null;
    }

    private void timeoutCreateWindow(int module) throws InterruptedException {
        if (module == 1) {
            timeoutRemoveSnapshot(5000L);
            return;
        }
        if (module == 4) {
            timeoutRemoveSnapshot(5000L);
        } else if (module == 2) {
            if (isModuleCreate(1)) {
                timeoutRemoveSnapshot(5000L);
            } else {
                timeoutRemoveSnapshot(DELAY_CREATED_REMOVE_SHORT);
            }
        }
    }

    private long getUnlockRemoveTime() {
        boolean sizeMismatch = false;
        long remainingtime = 0;
        if (this.mWinSnapshot != null && this.mWinSnapshot.mToken != null && this.mSnapshotBmp != null) {
            Rect frame = this.mWinSnapshot.mToken.getBounds();
            sizeMismatch = (frame.width() == this.mSnapshotBmp.getWidth() && frame.height() == this.mSnapshotBmp.getHeight()) ? false : true;
        }
        if (sizeMismatch) {
            remainingtime = SIZE_MISMATCH_MINIMUM_TIME_MS - (SystemClock.elapsedRealtime() - this.mShownTime);
        }
        String focusActivity = toActivityString(this.mTopActivity);
        long ms = SnapshotConfig.specialAppsDelay(focusActivity);
        if (ms > 0) {
            debug("specialAppsDelay " + ms, new Object[0]);
            return ms;
        }
        long ms2 = DELAY_UNLOCKED_REMOVE;
        if (!this.mSnapshotPortrait) {
            ms2 = DELAY_UNLOCKED_REMOVE_LANDSCAPE;
        } else if (this.mUnlockModule == 1 && focusAppIsInActivityList(SnapshotConfig.DELAY_REMOVE_SNAPSHOT_ACTIVITY_LIST_FOR_FACE)) {
            ms2 += DELAY_UNLOCKED_REMOVE_PLUS;
        }
        if (this.mHasSurfaceView) {
            ms2 += DELAY_SF_REMOVE;
        }
        return Math.max(ms2, remainingtime);
    }

    private void timeoutRemoveSnapshot(long timeout) throws InterruptedException {
        timeoutRemoveSnapshot(timeout, false);
    }

    private void timeoutRemoveSnapshot(long j, boolean z) throws InterruptedException {
        this.mStartRemoveWinTime = SystemClock.elapsedRealtime();
        this.mHandler.removeMessages(50);
        if (j == 0) {
            removeWindow(z);
        } else {
            this.mHandler.sendMessageDelayed(Message.obtain(this.mHandler, 50, z ? 1 : 0, 0), j);
        }
    }

    private boolean surfaceControlNotNull(WindowState win) {
        if (win != null) {
            try {
                if (win.mWinAnimator == null || win.mWinAnimator.mSurfaceController == null) {
                    return false;
                }
                return win.mWinAnimator.mSurfaceController.mSurfaceControl != null;
            } catch (Exception e) {
                warning("surfaceControlNotNull:" + win, new Object[0]);
                return false;
            }
        }
        return false;
    }

    private void surfaceShow(WindowState win) {
        surfaceShow(win, false);
    }

    private void surfaceShow(WindowState win, boolean forceApply) {
        try {
            SurfaceControl.Transaction transaction = getSyncTransaction();
            if (transaction != null && surfaceControlNotNull(win)) {
                debug("show " + win + ", forceApply: " + forceApply, new Object[0]);
                transaction.show(win.mWinAnimator.mSurfaceController.mSurfaceControl);
                if (isModuleCreate(1) && this.mWinSnapshot != null && win == this.mWinSnapshot && !this.mWallpaperState.isLive()) {
                    transaction.addTransactionCommittedListener(new WifiCalc$$ExternalSyntheticLambda0(), new SurfaceControl.TransactionCommittedListener() { // from class: com.android.server.wm.SnapshotWindow$$ExternalSyntheticLambda0
                        @Override // android.view.SurfaceControl.TransactionCommittedListener
                        public final void onTransactionCommitted() {
                            this.f$0.lambda$surfaceShow$0();
                        }
                    });
                }
                if (forceApply) {
                    transaction.addTransactionCommittedListener(new WifiCalc$$ExternalSyntheticLambda0(), new SurfaceControl.TransactionCommittedListener() { // from class: com.android.server.wm.SnapshotWindow$$ExternalSyntheticLambda1
                        @Override // android.view.SurfaceControl.TransactionCommittedListener
                        public final void onTransactionCommitted() {
                            SnapshotWindow.debug("surfaceShow transaction apply already callback", new Object[0]);
                        }
                    }).apply();
                }
            }
        } catch (Exception e) {
            warning("force show(" + forceApply + "), " + win + "; " + e, new Object[0]);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$surfaceShow$0() {
        debug("face unblockScreenOn", new Object[0]);
        this.mDisplayManagerInternal.faceBlockScreenOn(false);
    }

    private void surfaceHide(WindowState win, boolean forceApply) {
        try {
            SurfaceControl.Transaction transaction = getSyncTransaction();
            if (transaction != null && surfaceControlNotNull(win)) {
                debug("hide " + win + ", forceApply: " + forceApply + ", shown:" + win.mWinAnimator.mSurfaceController.getShown(), new Object[0]);
                transaction.hide(win.mWinAnimator.mSurfaceController.mSurfaceControl);
                if (forceApply) {
                    transaction.addTransactionCommittedListener(new WifiCalc$$ExternalSyntheticLambda0(), new SurfaceControl.TransactionCommittedListener() { // from class: com.android.server.wm.SnapshotWindow$$ExternalSyntheticLambda2
                        @Override // android.view.SurfaceControl.TransactionCommittedListener
                        public final void onTransactionCommitted() {
                            SnapshotWindow.debug("surfaceHide transaction apply already callback", new Object[0]);
                        }
                    }).apply();
                }
            }
        } catch (Exception e) {
            warning("force hide(" + forceApply + "), " + win + "; " + e, new Object[0]);
        }
    }

    private void surfaceAlpha(WindowState win, float alpha) {
        surfaceAlphaForceApply(win, alpha, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void surfaceAlphaForceApply(WindowState win, float alpha, boolean forceApply) {
        try {
            SurfaceControl.Transaction transaction = getSyncTransaction();
            if (transaction != null && surfaceControlNotNull(win)) {
                debug("setAlpha forceApply=" + forceApply + ", " + win + ", alpha: " + alpha, new Object[0]);
                transaction.setAlpha(win.mWinAnimator.mSurfaceController.mSurfaceControl, alpha);
                if (forceApply) {
                    transaction.addTransactionCommittedListener(new WifiCalc$$ExternalSyntheticLambda0(), new SurfaceControl.TransactionCommittedListener() { // from class: com.android.server.wm.SnapshotWindow$$ExternalSyntheticLambda3
                        @Override // android.view.SurfaceControl.TransactionCommittedListener
                        public final void onTransactionCommitted() {
                            SnapshotWindow.debug("surfaceAlphaForceApply transaction apply already callback", new Object[0]);
                        }
                    }).apply();
                }
            }
        } catch (Exception e) {
            warning("force alpha(" + forceApply + "), " + win + "; " + e, new Object[0]);
        }
    }

    private void setColorSpace(WindowState win) {
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                try {
                    SurfaceControl.Transaction transaction = getSyncTransaction();
                    if (transaction != null && surfaceControlNotNull(win) && this.mColorSpace != null) {
                        debug("setColorSpace " + win + ", mColorSpace:" + this.mColorSpace, new Object[0]);
                        transaction.setColorSpace(win.mWinAnimator.mSurfaceController.mSurfaceControl, this.mColorSpace);
                    }
                } catch (Exception e) {
                    warning("setColorSpace " + e, new Object[0]);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    private void restoreShowKeyguardDelay(int ms) {
        debug("restore NotificationShade delay : " + ms, new Object[0]);
        if (this.mHandler.hasMessages(17)) {
            this.mHandler.removeMessages(17);
        }
        this.mHandler.sendEmptyMessageDelayed(17, ms);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restoreShowKeyguard() {
        boolean surfaceShown = false;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                this.mNotificationShadeHidden = false;
                if (this.mWinNotificationShade != null && this.mWinNotificationShade.mWinAnimator != null) {
                    try {
                        surfaceShown = this.mWinNotificationShade.mWinAnimator.mSurfaceController.getShown();
                    } catch (Exception e) {
                    }
                    debug("restore NotificationShade show : " + surfaceShown, new Object[0]);
                    if (surfaceShown) {
                        surfaceShow(this.mWinNotificationShade, false);
                    }
                }
                if (this.mFlipKeyguardWin != null && this.mFlipKeyguardWin.mWinAnimator != null) {
                    try {
                        surfaceShown = this.mFlipKeyguardWin.mWinAnimator.mSurfaceController.getShown();
                    } catch (Exception e2) {
                    }
                    debug("restore KeyguardWin show : " + surfaceShown, new Object[0]);
                    if (surfaceShown) {
                        surfaceShow(this.mFlipKeyguardWin, false);
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (surfaceShown && this.mWMS != null) {
            debug("restore NotificationShade requestTraversal", new Object[0]);
            needTraversal();
        }
    }

    private void restoreShowWallpaperDelay(int ms) {
        if (ms == 0) {
            if (this.mHandler.hasMessages(24)) {
                this.mHandler.removeMessages(24);
                this.mHandler.sendEmptyMessage(24);
                return;
            }
            return;
        }
        this.mHandler.removeMessages(24);
        this.mHandler.sendEmptyMessageDelayed(24, ms);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restoreShowWallpaper() {
        boolean surfaceShown = false;
        if (this.mWMS == null) {
            return;
        }
        WindowState win = getWallpaper();
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            if (win != null) {
                try {
                    if (win.mWinAnimator != null) {
                        try {
                            surfaceShown = win.mWinAnimator.mSurfaceController.getShown();
                        } catch (Exception e) {
                        }
                        debug("restore Wallpaper show : " + surfaceShown, new Object[0]);
                        if (surfaceShown) {
                            surfaceShow(win, false);
                        }
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        if (surfaceShown && this.mWMS != null) {
            debug("restore Wallpaper requestTraversal", new Object[0]);
            needTraversal();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restoreFingerprintUiIcon() {
        if (this.IS_CAPACITIVE) {
            return;
        }
        boolean surfaceShown = false;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (this.mWinFingerprintUiIcon != null && this.mWinFingerprintUiIcon.mWinAnimator != null && this.mWinFingerprintUiIcon.mWinAnimator.mSurfaceController != null) {
                    try {
                        surfaceShown = this.mWinFingerprintUiIcon.mWinAnimator.mSurfaceController.getShown();
                    } catch (Exception e) {
                    }
                    debug("restore fingerprintUiIcon show : " + surfaceShown, new Object[0]);
                    if (surfaceShown) {
                        surfaceShow(this.mWinFingerprintUiIcon, false);
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restoreShowAod() {
        debug("restore aod show", new Object[0]);
        this.mHideAod = false;
        SurfaceFlingerChannel.setAodToSf(false);
    }

    private boolean checkPermission() {
        return true;
    }

    private Bitmap snapshotToBitmap(TaskSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        try {
            ColorSpace sRgb = snapshot.getColorSpace();
            if (sRgb != null && TextUtils.equals(sRgb.getName(), "Display P3") && isUseP3DisplayList(this.mTopActivity)) {
                this.mColorSpace = sRgb;
                sRgb = ColorSpace.get(ColorSpace.Named.SRGB);
            } else {
                this.mColorSpace = null;
            }
            debug("ColorSpace: snapshot:" + snapshot.getColorSpace() + ", sRgb:" + sRgb, new Object[0]);
            Bitmap hardwareBitmap = Bitmap.wrapHardwareBuffer(snapshot.getHardwareBuffer(), sRgb);
            if (!this.mIsHardwareAccelerated) {
                return hardwareBitmap.copy(Bitmap.Config.ARGB_8888, false);
            }
            return hardwareBitmap;
        } catch (IllegalArgumentException e) {
            warning("IllegalArgumentException", new Object[0]);
            return null;
        }
    }

    public void setUnlockFlags(int module, int flags) {
        if ((flags & 1) == 1) {
            debug("setUnlockFlags:" + flags + ", support local hbm", new Object[0]);
            this.mSupportLocalHbm = true;
        }
    }

    public void hideNightClock(int i, boolean z) {
        if (!checkPermission()) {
            return;
        }
        this.mHandler.obtainMessage(103, i, z ? 1 : 0).sendToTarget();
    }

    public void setDialogInKeyguard(boolean inKeyguard) {
        debug("setDialogInKeyguard: " + inKeyguard, new Object[0]);
        this.mDialogInKeyguard = inKeyguard;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hideNightClockInternal(boolean hide) {
        debug("hideNightClockInternal, hide:" + hide, new Object[0]);
        if (!this.mSettingsMonitor.getKeyguarAodOpen() || isSupportFullScreen()) {
            if (hide) {
                this.mHandler.removeMessages(27);
                this.mHandler.sendEmptyMessageDelayed(27, 1400L);
                this.mHideAod = true;
                SurfaceFlingerChannel.setAodToSf(true);
                return;
            }
            this.mHideAod = false;
            this.mHandler.removeMessages(27);
            SurfaceFlingerChannel.setAodToSf(false);
            return;
        }
        if (hide) {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    this.mShowWinBlack = this.mWinBlack != null;
                    surfaceAlphaForceApply(this.mWinBlack, 1.0f, true);
                } finally {
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock2 = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock2) {
            try {
                this.mShowWinBlack = false;
                surfaceAlphaForceApply(this.mWinBlack, 0.0f, true);
            } finally {
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initSurfaceControl() {
        this.mSC = new SurfaceControl.Builder().setContainerLayer().setName("SnapshotWindowParent").build();
    }

    private SurfaceControl.Transaction getSyncTransaction() {
        DisplayContent displayContent = defaultDisplayContentLw();
        if (displayContent == null) {
            return null;
        }
        SurfaceControl.Transaction transaction = displayContent.getSyncTransaction();
        return transaction;
    }

    private FaceInternal getFaceInternal() {
        if (this.mFaceInternal == null) {
            this.mFaceInternal = (FaceInternal) LocalServices.getService(FaceInternal.class);
        }
        return this.mFaceInternal;
    }

    private boolean isLauncherAndAnimEnable(ActivityRecord activity) {
        return this.mLauncherState != null && this.mLauncherState.IconAnimIsEnable() && this.mLauncherState.isLauncherPkg(toActivityString(activity));
    }

    private boolean isFlipDeviceAndFold() {
        return FingerprintConfig.isFlipDevice() && this.mSnapshotWindowFold != null && this.mSnapshotWindowFold.isDeviceFold();
    }

    private WindowManager getWindowManager() {
        if (isFlipDeviceAndFold()) {
            return this.mSecondWindowManager;
        }
        return this.mWindowManager;
    }

    private WindowState getWallpaper() {
        return getWallpaperWindow(false);
    }

    private WindowState getKeyguardWallpaper() {
        return getWallpaperWindow(true);
    }

    private WindowState getWallpaperWindow(boolean isKeyguard) {
        WindowState windowState = null;
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                DisplayContent dc = this.mWMS.getDefaultDisplayContentLocked();
                if (dc != null && dc.mWallpaperController != null) {
                    WallpaperWindowToken wpForDisplay = dc.mWallpaperController.getWpForDisplay(this.mSnapshotWindowFold != null && this.mSnapshotWindowFold.isDeviceFold(), isKeyguard);
                    if (wpForDisplay != null && ((WindowToken) wpForDisplay).mChildren != null) {
                        for (int i = ((WindowToken) wpForDisplay).mChildren.size() - 1; i >= 0; i--) {
                            windowState = (WindowState) ((WindowToken) wpForDisplay).mChildren.get(i);
                        }
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        debug("WallpaperWindow:" + windowState, new Object[0]);
        return windowState;
    }

    private static class WaitingWindowState {
        boolean drawn;
        WindowState win;

        WaitingWindowState(WindowState win, boolean drawn) {
            this.win = win;
            this.drawn = drawn;
        }

        public String toString() {
            return "window:" + this.win + ", drawn:" + this.drawn;
        }
    }

    private static class FocusChangedWindowState {
        WindowState newFocus;
        WindowState oldFocus;

        FocusChangedWindowState(WindowState oldFocus, WindowState newFocus) {
            this.oldFocus = oldFocus;
            this.newFocus = newFocus;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void extSetGoogleUnlock(boolean setGoogleUnlcok, String reason) {
        if (setGoogleUnlcok) {
            boolean worktime = !this.mDeviceInteractive || this.mKeyguardShowing;
            if (worktime && !this.mLauncherState.isHomePage()) {
                this.mGoogleReason = reason;
                info("extSetGoogleUnlock(), google reason: " + this.mGoogleReason, new Object[0]);
                return;
            }
            return;
        }
        if (TextUtils.equals(this.mGoogleReason, "night_mode")) {
            this.mGoogleReason = null;
            info("extSetGoogleUnlock(), reset google reason", new Object[0]);
        }
    }

    public boolean isFingerprintUnlock() {
        return this.mUnlockModule == 2;
    }

    public boolean skipStartFreezingDisplay() {
        return FingerprintConfig.isFoldableDevice() && !this.IS_CAPACITIVE && this.mSkipFreezingDisplay;
    }

    final class AsyncHandler extends Handler {
        public static final int MSG_APP_CHANGED = 18;
        public static final int MSG_CLEAR_ROTA_ANIM = 25;
        public static final int MSG_CLEAR_UNLOCK_FINISH_DRAWING = 16;
        public static final int MSG_CREATE_WINDOW = 101;
        public static final int MSG_DISPLAY_STATE_FINISHED = 23;
        public static final int MSG_EXT_SET_GOOGLE_UNLOCK = 30;
        public static final int MSG_FINISHED_GOINGTO_SLEEP = 5;
        public static final int MSG_FINISHED_WAKING_UP = 3;
        public static final int MSG_FINISH_DRAWING = 12;
        public static final int MSG_HIDE_LAUNCHER_SC = 28;
        public static final int MSG_HIDE_NIGHT_CLOCK = 103;
        public static final int MSG_KEYGUARD_SHOWN = 26;
        public static final int MSG_RECHECK_ACTIVITY_WIN = 21;
        public static final int MSG_REMOVE_WINDOW = 50;
        public static final int MSG_REPARENT = 20;
        public static final int MSG_RESTORE_AOD_WIN = 27;
        public static final int MSG_RESTORE_FINGERPRINTUI_ICON_WIN = 19;
        public static final int MSG_RESTORE_SHOW_KEYGUARD_WIN = 17;
        public static final int MSG_RESTORE_SHOW_WALLPAPER_WIN = 24;
        public static final int MSG_SET_CURRENT_USER = 6;
        public static final int MSG_SHOW_WINDOW = 102;
        public static final int MSG_STARTED_WAKING_UP = 7;
        public static final int MSG_START_GOINGTO_SLEEP = 4;
        public static final int MSG_STOP_SHOW_DIM = 22;
        public static final int MSG_SYSTEM_READY = 2;
        public static final int MSG_UPDATE_COLORFADE_SURFACE = 104;
        public static final int MSG_UPDATE_FOCUS_WIN = 15;
        public static final int MSG_WINDOW_ROTATION = 11;
        public static final int MSG_WIN_RELAYOUT_SURFACECONTROL_CREATE = 13;
        public static final int MSG_WIN_REMOVE = 14;

        public AsyncHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws InterruptedException, IOException {
            boolean show;
            switch (msg.what) {
                case 2:
                    SnapshotWindow.this.mWallpaperState.registerWallpaperVisibilityListener(SnapshotWindow.this.mWMS);
                    SnapshotWindow.this.mSettingsMonitor.registerObserve();
                    SnapshotWindow.this.mLauncherState.onSystemReady();
                    SnapshotWindow.this.initSurfaceControl();
                    break;
                case 3:
                    SnapshotWindow.this.mDeviceInteractive = true;
                    break;
                case 4:
                    WindowState w = (WindowState) msg.obj;
                    SnapshotWindow.this.setSnapshotUsedWindow(w);
                    SnapshotWindow.this.onStartedGoingToSleepInternal();
                    break;
                case 5:
                    SnapshotWindow.this.mDeviceFinishedGoingToSleep = true;
                    break;
                case 6:
                    SnapshotWindow.this.mSettingsMonitor.updateSettingsForUser();
                    break;
                case 7:
                    SnapshotWindow.this.mDeviceFinishedGoingToSleep = false;
                    SnapshotWindow.this.mFakeScreenOff = false;
                    break;
                case 11:
                    int rotation = msg.arg1;
                    SnapshotWindow.this.notifyRotationChangedInternal(rotation);
                    break;
                case 12:
                    WindowState win = (WindowState) msg.obj;
                    SnapshotWindow.this.finishDrawingInternal(win);
                    break;
                case 13:
                    WindowState win2 = (WindowState) msg.obj;
                    SnapshotWindow.this.addSnapshotWinInternal(win2);
                    break;
                case 14:
                    WindowState win3 = (WindowState) msg.obj;
                    SnapshotWindow.this.removeSnapshotWinInternal(win3);
                    break;
                case 15:
                    FocusChangedWindowState focusChangedWins = (FocusChangedWindowState) msg.obj;
                    SnapshotWindow.this.updateFocusWindowInternal(focusChangedWins.oldFocus, focusChangedWins.newFocus);
                    break;
                case 16:
                    SnapshotWindow.this.mRecordFinishDrawingWin = null;
                    break;
                case 17:
                    SnapshotWindow.this.restoreShowKeyguard();
                    break;
                case 18:
                    SnapshotWindow.this.onAppChangedInternal();
                    break;
                case 19:
                    SnapshotWindow.this.restoreFingerprintUiIcon();
                    break;
                case 20:
                    int type = msg.arg1;
                    int arg2 = msg.arg2;
                    Object obj = msg.obj;
                    SnapshotWindow.this.reparentSurfaceControlToFocusTask(type, arg2, obj);
                    break;
                case 21:
                    SnapshotWindow.this.checkSnapshotWinChanged(true);
                    break;
                case 22:
                    SnapshotWindow.this.mSnapshotWindowDim.showDimTimeOut();
                    break;
                case 23:
                    SnapshotWindow.this.onDisplayStateChangeFinishedInternal();
                    break;
                case 24:
                    SnapshotWindow.this.restoreShowWallpaper();
                    break;
                case 25:
                    SnapshotWindow.this.snapshotUnlockCloseAnim(false);
                    break;
                case 26:
                    SnapshotWindow.this.onKeyguardShownInternal();
                    break;
                case 27:
                    SnapshotWindow.this.restoreShowAod();
                    break;
                case 28:
                    SnapshotWindow.this.focusAppHasDrawnSetSnapshotAlpha();
                    break;
                case 30:
                    SnapshotWindow snapshotWindow = SnapshotWindow.this;
                    show = msg.arg1 == 1;
                    snapshotWindow.extSetGoogleUnlock(show, (String) msg.obj);
                    break;
                case 50:
                    show = msg.arg1 == 1;
                    boolean isUnlock = show;
                    SnapshotWindow.this.removeWindow(isUnlock);
                    break;
                case 101:
                    int module = msg.arg1;
                    SnapshotWindow.this.createSnapshotWindowInternal(module);
                    break;
                case 102:
                    int module2 = msg.arg1;
                    show = msg.arg2 == 1;
                    SnapshotWindow.this.setSnapshotVisibilityInternal(module2, show);
                    break;
                case 103:
                    show = msg.arg2 == 1;
                    boolean hide = show;
                    SnapshotWindow.this.hideNightClockInternal(hide);
                    break;
                case 104:
                    Object obj2 = msg.obj;
                    SnapshotWindow.this.mFpIconWinManager.setColorfadeSurface((SurfaceControl) obj2);
                    break;
            }
        }
    }

    private String moduleToStr(int module) {
        switch (module) {
            case 0:
                return VivoMultiWindowConfig.KEY_DEFAULT;
            case 1:
                return "face";
            case 2:
                return "fingerprint";
            case 3:
            default:
                String str = Integer.toString(module);
                return str;
            case 4:
                return "keyguard";
        }
    }

    private String waitOnStateToStr(int waitOnState) {
        switch (waitOnState) {
            case 0:
                return "wait_init";
            case 1:
                return "wait_on";
            case 2:
                return "wait_on_show_snapshot";
            default:
                String str = Integer.toString(waitOnState);
                return str;
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:11:0x0043  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void dumpSnapshot(java.lang.String r4, java.lang.String r5) {
        /*
            r3 = this;
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r1 = "dumpSnapshot:"
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.StringBuilder r0 = r0.append(r4)
            java.lang.String r1 = ", arg1:"
            java.lang.StringBuilder r0 = r0.append(r1)
            java.lang.StringBuilder r0 = r0.append(r5)
            java.lang.String r0 = r0.toString()
            r1 = 0
            java.lang.Object[] r2 = new java.lang.Object[r1]
            info(r0, r2)
            int r0 = r4.hashCode()
            r2 = 1
            switch(r0) {
                case 737795554: goto L38;
                case 1419093465: goto L2d;
                default: goto L2c;
            }
        L2c:
            goto L43
        L2d:
            java.lang.String r0 = "unlock-dumpfile"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L2c
            r0 = r2
            goto L44
        L38:
            java.lang.String r0 = "unlock-solution"
            boolean r0 = r4.equals(r0)
            if (r0 == 0) goto L2c
            r0 = r1
            goto L44
        L43:
            r0 = -1
        L44:
            switch(r0) {
                case 0: goto L5e;
                case 1: goto L50;
                default: goto L47;
            }
        L47:
            java.lang.String r0 = "dumpSnapshot:unknown"
            java.lang.Object[] r1 = new java.lang.Object[r1]
            info(r0, r1)
            goto L83
        L50:
            java.lang.String r0 = "1"
            boolean r0 = android.text.TextUtils.equals(r5, r0)
            if (r0 == 0) goto L5b
            r3.mDumpSnapshotFile = r2
            goto L83
        L5b:
            r3.mDumpSnapshotFile = r1
            goto L83
        L5e:
            java.lang.String r0 = "snapshot"
            boolean r0 = android.text.TextUtils.equals(r5, r0)
            if (r0 == 0) goto L6b
            r0 = 3
            r3.mDebugUnlock = r0
            goto L83
        L6b:
            java.lang.String r0 = "google"
            boolean r0 = android.text.TextUtils.equals(r5, r0)
            if (r0 == 0) goto L78
            r0 = 2
            r3.mDebugUnlock = r0
            goto L83
        L78:
            java.lang.String r0 = "reset"
            boolean r0 = android.text.TextUtils.equals(r5, r0)
            if (r0 == 0) goto L83
            r3.mDebugUnlock = r1
        L83:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.SnapshotWindow.dumpSnapshot(java.lang.String, java.lang.String):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void debug(String format, Object... args) {
        VSlog.d("SnapshotWindow", String.format(format, args));
    }

    private static void info(String format, Object... args) {
        VSlog.i("SnapshotWindow", String.format(format, args));
    }

    private static void warning(String format, Object... args) {
        VSlog.w("SnapshotWindow", String.format(format, args));
    }

    private boolean write2file(Bitmap bitmap) throws IOException {
        if (!this.mDumpSnapshotFile) {
            return false;
        }
        if (bitmap == null) {
            VSlog.e("SnapshotWindow", "write2file bitmap == null");
            return false;
        }
        Bitmap swBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, false);
        File file = new File("/data/system_ce/0/snapshots/", "app.png");
        try {
            FileOutputStream fos = new FileOutputStream(file);
            swBitmap.compress(Bitmap.CompressFormat.PNG, 95, fos);
            fos.close();
            swBitmap.recycle();
            return true;
        } catch (IOException e) {
            VSlog.e("SnapshotWindow", "Unable to open " + file + " for persisting.", e);
            return false;
        }
    }

    private boolean isSupport8T() {
        if (this.mAodDispInfo != null) {
            VSlog.v("SnapshotWindow", "mAodDispInfo = " + this.mAodDispInfo);
            return this.mAodDispInfo.contains("support_1hz=2");
        }
        File file = new File("/sys/lcm/aod_disp_info");
        try {
            String aod_disp_info = FileUtils.readTextFile(file, 0, null);
            this.mAodDispInfo = aod_disp_info;
        } catch (IOException e) {
            VSlog.e("SnapshotWindow", "Unable to open " + file + " for isSupport8T.", e);
        }
        VSlog.d("SnapshotWindow", "init mAodDispInfo = " + this.mAodDispInfo);
        return this.mAodDispInfo != null && this.mAodDispInfo.contains("support_1hz=2");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:9:0x0018 A[Catch: all -> 0x00d9, TryCatch #1 {all -> 0x00d9, blocks: (B:5:0x000a, B:7:0x0012, B:37:0x00c7, B:9:0x0018, B:11:0x001d, B:16:0x002a, B:18:0x002e, B:20:0x0032, B:23:0x003b, B:25:0x0041, B:26:0x0082, B:27:0x008a, B:31:0x0091, B:33:0x0095, B:35:0x009b, B:40:0x00cc, B:41:0x00d4), top: B:52:0x000a, outer: #0 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void updateNotificationShadeLayer(int r7) {
        /*
            r6 = this;
            com.android.server.wm.WindowManagerService r0 = r6.mWMS     // Catch: java.lang.Exception -> Ldf
            com.android.server.wm.WindowManagerGlobalLock r0 = r0.mGlobalLock     // Catch: java.lang.Exception -> Ldf
            com.android.server.wm.WindowManagerService.boostPriorityForLockedSection()     // Catch: java.lang.Exception -> Ldf
            monitor-enter(r0)     // Catch: java.lang.Exception -> Ldf
            if (r7 == 0) goto L18
            com.android.server.wm.SnapshotWindowSettingsMonitor r1 = r6.mSettingsMonitor     // Catch: java.lang.Throwable -> Ld9
            boolean r1 = r1.getKeyguarAodOpen()     // Catch: java.lang.Throwable -> Ld9
            if (r1 == 0) goto Lc7
            boolean r1 = r6.isSupportFullScreen()     // Catch: java.lang.Throwable -> Ld9
            if (r1 == 0) goto Lc7
        L18:
            com.android.server.wm.WindowState r1 = r6.mWinNotificationShade     // Catch: java.lang.Throwable -> Ld9
            r2 = 0
            if (r1 == 0) goto Lcc
            com.android.server.wm.WindowState r1 = r6.mWinNotificationShade     // Catch: java.lang.Throwable -> Ld9
            android.view.SurfaceControl r1 = r1.getSurfaceControl()     // Catch: java.lang.Throwable -> Ld9
            if (r1 != 0) goto L27
            goto Lcc
        L27:
            r1 = 1
            if (r7 != r1) goto L8f
            boolean r3 = r6.mIsNotificationShadeParentVivoDisplayOverlay     // Catch: java.lang.Throwable -> Ld9
            if (r3 != 0) goto L8f
            com.android.server.wm.WindowState r3 = r6.mWinBlack     // Catch: java.lang.Throwable -> Ld9
            if (r3 == 0) goto L82
            com.android.server.wm.WindowState r3 = r6.mWinBlack     // Catch: java.lang.Throwable -> Ld9
            android.view.SurfaceControl r3 = r3.getSurfaceControl()     // Catch: java.lang.Throwable -> Ld9
            if (r3 != 0) goto L3b
            goto L82
        L3b:
            android.view.SurfaceControl$Transaction r3 = r6.getSyncTransaction()     // Catch: java.lang.Throwable -> Ld9
            if (r3 == 0) goto Lc6
            com.android.server.wm.WindowState r4 = r6.mWinNotificationShade     // Catch: java.lang.Throwable -> Ld9
            android.view.SurfaceControl r4 = r4.getSurfaceControl()     // Catch: java.lang.Throwable -> Ld9
            com.android.server.wm.WindowState r5 = r6.mWinBlack     // Catch: java.lang.Throwable -> Ld9
            android.view.SurfaceControl r5 = r5.getSurfaceControl()     // Catch: java.lang.Throwable -> Ld9
            r3.setRelativeLayer(r4, r5, r1)     // Catch: java.lang.Throwable -> Ld9
            r6.mIsNotificationShadeParentVivoDisplayOverlay = r1     // Catch: java.lang.Throwable -> Ld9
            java.lang.StringBuilder r1 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Ld9
            r1.<init>()     // Catch: java.lang.Throwable -> Ld9
            java.lang.String r4 = "set NotificationShade relative layer: "
            java.lang.StringBuilder r1 = r1.append(r4)     // Catch: java.lang.Throwable -> Ld9
            com.android.server.wm.WindowState r4 = r6.mWinNotificationShade     // Catch: java.lang.Throwable -> Ld9
            android.view.SurfaceControl r4 = r4.getSurfaceControl()     // Catch: java.lang.Throwable -> Ld9
            java.lang.StringBuilder r1 = r1.append(r4)     // Catch: java.lang.Throwable -> Ld9
            java.lang.String r4 = " to "
            java.lang.StringBuilder r1 = r1.append(r4)     // Catch: java.lang.Throwable -> Ld9
            com.android.server.wm.WindowState r4 = r6.mWinBlack     // Catch: java.lang.Throwable -> Ld9
            android.view.SurfaceControl r4 = r4.getSurfaceControl()     // Catch: java.lang.Throwable -> Ld9
            java.lang.StringBuilder r1 = r1.append(r4)     // Catch: java.lang.Throwable -> Ld9
            java.lang.String r1 = r1.toString()     // Catch: java.lang.Throwable -> Ld9
            java.lang.Object[] r2 = new java.lang.Object[r2]     // Catch: java.lang.Throwable -> Ld9
            debug(r1, r2)     // Catch: java.lang.Throwable -> Ld9
            goto Lc6
        L82:
            java.lang.String r1 = "skip update NotificationShade layer, WinBlack is null"
            java.lang.Object[] r2 = new java.lang.Object[r2]     // Catch: java.lang.Throwable -> Ld9
            debug(r1, r2)     // Catch: java.lang.Throwable -> Ld9
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld9
            com.android.server.wm.WindowManagerService.resetPriorityAfterLockedSection()
            return
        L8f:
            if (r7 != 0) goto Lc6
            boolean r1 = r6.mIsNotificationShadeParentVivoDisplayOverlay     // Catch: java.lang.Throwable -> Ld9
            if (r1 == 0) goto Lc6
            android.view.SurfaceControl$Transaction r1 = r6.getSyncTransaction()     // Catch: java.lang.Throwable -> Ld9
            if (r1 == 0) goto Lc7
            com.android.server.wm.WindowState r3 = r6.mWinNotificationShade     // Catch: java.lang.Throwable -> Ld9
            android.view.SurfaceControl r3 = r3.getSurfaceControl()     // Catch: java.lang.Throwable -> Ld9
            r1.setLayer(r3, r2)     // Catch: java.lang.Throwable -> Ld9
            r6.mIsNotificationShadeParentVivoDisplayOverlay = r2     // Catch: java.lang.Throwable -> Ld9
            java.lang.StringBuilder r3 = new java.lang.StringBuilder     // Catch: java.lang.Throwable -> Ld9
            r3.<init>()     // Catch: java.lang.Throwable -> Ld9
            java.lang.String r4 = "restore NotificationShade layer:"
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Ld9
            com.android.server.wm.WindowState r4 = r6.mWinNotificationShade     // Catch: java.lang.Throwable -> Ld9
            android.view.SurfaceControl r4 = r4.getSurfaceControl()     // Catch: java.lang.Throwable -> Ld9
            java.lang.StringBuilder r3 = r3.append(r4)     // Catch: java.lang.Throwable -> Ld9
            java.lang.String r3 = r3.toString()     // Catch: java.lang.Throwable -> Ld9
            java.lang.Object[] r2 = new java.lang.Object[r2]     // Catch: java.lang.Throwable -> Ld9
            debug(r3, r2)     // Catch: java.lang.Throwable -> Ld9
            goto Lc7
        Lc6:
        Lc7:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld9
            com.android.server.wm.WindowManagerService.resetPriorityAfterLockedSection()     // Catch: java.lang.Exception -> Ldf
            goto Le8
        Lcc:
            java.lang.String r1 = "skip update NotificationShade layer, WinNotificationShade is null"
            java.lang.Object[] r2 = new java.lang.Object[r2]     // Catch: java.lang.Throwable -> Ld9
            debug(r1, r2)     // Catch: java.lang.Throwable -> Ld9
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld9
            com.android.server.wm.WindowManagerService.resetPriorityAfterLockedSection()
            return
        Ld9:
            r1 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld9
            com.android.server.wm.WindowManagerService.resetPriorityAfterLockedSection()     // Catch: java.lang.Exception -> Ldf
            throw r1     // Catch: java.lang.Exception -> Ldf
        Ldf:
            r0 = move-exception
            java.lang.String r1 = "SnapshotWindow"
            java.lang.String r2 = "update NotificationShade layer failed:"
            vivo.util.VSlog.e(r1, r2, r0)
        Le8:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.SnapshotWindow.updateNotificationShadeLayer(int):void");
    }

    public boolean setColorfadeSurface(SurfaceControl surfaceControl) {
        if (this.IS_CAPACITIVE || !this.mSettingsMonitor.FingerprintEnabled()) {
            return false;
        }
        if (this.mFpIconWinManager != null && surfaceControl != null) {
            this.mHandler.obtainMessage(104, surfaceControl).sendToTarget();
            Handler handler = this.mHandler;
            int i = REPARENT_TYPE_UD_FINGER;
            Objects.requireNonNull(this.mFpIconWinManager);
            handler.obtainMessage(20, i, 2).sendToTarget();
            return true;
        }
        if (this.mFpIconWinManager == null || surfaceControl != null) {
            return false;
        }
        Handler handler2 = this.mHandler;
        int i2 = REPARENT_TYPE_UD_FINGER;
        Objects.requireNonNull(this.mFpIconWinManager);
        handler2.obtainMessage(20, i2, 3).sendToTarget();
        this.mHandler.obtainMessage(104, null).sendToTarget();
        return true;
    }

    public boolean isSupportFullScreen() {
        if (this.mAodDispInfo != null) {
            VSlog.v("SnapshotWindow", "mAodDispInfo = " + this.mAodDispInfo);
            return this.mAodDispInfo.contains("support_full_screen=1");
        }
        File file = new File("/sys/lcm/aod_disp_info");
        try {
            String aod_disp_info = FileUtils.readTextFile(file, 0, null);
            this.mAodDispInfo = aod_disp_info;
        } catch (IOException e) {
            VSlog.e("SnapshotWindow", "Unable to open " + file + " for isSupportFullScreen.", e);
        }
        VSlog.d("SnapshotWindow", "init mAodDispInfo = " + this.mAodDispInfo);
        return this.mAodDispInfo == null || this.mAodDispInfo.contains("support_full_screen=1");
    }

    public boolean isKeyguardAodOpen() {
        return this.mSettingsMonitor.getKeyguarAodOpen();
    }
}
