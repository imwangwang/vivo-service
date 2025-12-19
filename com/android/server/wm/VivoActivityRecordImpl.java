package com.android.server.wm;

import android.app.ActivityTaskManager;
import android.app.ActivityThread;
import android.app.AppGlobals;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.IPackageManager;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Debug;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.MergedConfiguration;
import android.util.Slog;
import android.util.VivoFreeformUtil;
import android.util.VivoMwUtils;
import android.view.SurfaceControl;
import android.view.WindowManager;
import android.widget.IVigourTierConfig;
import android.window.TaskSnapshot;
import com.android.internal.os.PerfThread;
import com.android.internal.policy.AttributeCache;
import com.android.internal.util.ToBooleanFunction;
import com.android.server.am.AmsConfigManager;
import com.android.server.policy.IVivoRatioControllerUtils;
import com.android.server.policy.VivoRatioControllerUtilsImpl;
import com.android.server.uri.NeededUriGrants;
import com.android.server.wm.ActivityRecord;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import vivo.app.VivoFrameworkFactory;
import vivo.app.adaptiveui.manager.AdaptiveUiManager;
import vivo.app.vivofreeform.VivoFreeformTaskInfo;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.content.res.VivoThemeResources;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoActivityRecordImpl implements IVivoActivityRecord {
    private static final float ASPECT_RATIO_ROUNDING_TOLERANCE = 0.005f;
    private static final int DEFAULT_VALUE_INT = -1;
    private static final ArrayList<String> IGNORE_RELAUNCH_ACTIVITIES_EXITING_FREEFORM_FROM_SHARE_LOGIN;
    private static final ArrayList<String> IGNORE_RELAUNCH_ACTIVITY_LIST_WHEN_ENTER_FREEFORM;
    private static final String NOTIFICATION_REPORT = "android.intent.action.NOTIFICATION_REPORT";
    private static final String NOTIFICATION_REPORT_PERMISSION = "android.permission.SET_ACTIVITY_WATCHER";
    private static final ArrayList<String> NO_ASSET_RELAUNCH_ACTIVITY;
    private static final ArrayList<ComponentName> NO_RELAUNCH_ACTIVITY_LIST;
    private static ArrayList<ComponentName> NO_RELAUNCH_ACTIVITY_LIST_GLOBAL_THEME = null;
    private static final ArrayList<String> NO_RELAUNCH_PACKAGE_LIST;
    private static final ArrayList<String> NO_RELAUNCH_PACKAGE_LIST_GLOBAL_THEME;
    private static final ArrayList<String> ORIGIN_MW_Pkg;
    private static final String PASSWORDMWUD_CLASS_NAME = "com.vivo.settings.secret.PasswordActivityMultiWindowUD";
    public static final String PASSWORDMW_CLASS_NAME = "com.vivo.settings.secret.PasswordActivityMultiWindow";
    private static final String PASSWORDUD_CLASS_NAME = "com.vivo.settings.secret.PasswordActivityUD";
    private static final ArrayList<String> PASSWORD_ACTIVITY;
    private static final String PASSWORD_AUTHEN_CLASS_NAME = "com.vivo.settings.secret.SecretAuthentication";
    private static final String PASSWORD_CLASS_NAME = "com.vivo.settings.secret.PasswordActivity";
    private static final String PASSWORD_CONFIRMTIP_CLASS_NAME = "com.vivo.settings.password.ConfirmTipProblem";
    private static final String PASSWORD_SETPATTERN_CLASS_NAME = "com.vivo.settings.secret.SetSecretPattern";
    private static final String PASSWORD_SETSECRET_CLASS_NAME = "com.vivo.settings.secret.SetSecretPin";
    private static final ArrayList<String> RELAUNCH_PACKAGE_LIST;
    private static final ArrayList<String> RELAUNCH_PACKAGE_LIST_GLOBAL_THEME;
    private static final boolean ROM13;
    static final String TAG = "VivoActivityRecordImpl";
    private static final String VIVO_ASSETSPATHS_RELAUNCH = "android.vivo_assetspaths_relaunch";
    private static final String VIVO_GLOBALTHEME_RELAUNCH = "android.vivo_globaltheme_relaunch";
    private static final String VIVO_GLOBALTHEME_RELAUNCH_REMOVE = "android.vivo_globaltheme_relaunch_remove";
    private static final String VIVO_SPACESYSTEM_RELAUNCH = "vivo.dynamicBlurRelaunch";
    private static final String VIVO_THEMEPARAMETER_RELAUNCH = "android.vivo_themeparameter_relaunch";
    private static final boolean mSupportGlobalTheme;
    private static Set<String> mSupportGlobalThemeAppSet;
    boolean foldStateChangeRebootEnable;
    private final ComponentName mActivityComponent;
    private ActivityRecord mActivityRecord;
    private ApplicationInfo mAppInfo;
    private ActivityTaskManagerService mAtmService;
    private Configuration mBeforeEnterSplitConfig;
    boolean mHasNavBar;
    private boolean mHasWallpaper;
    private boolean mInActivityStartingForSplit;
    private boolean mIsFromFreeform;
    private boolean mIsTranslucent;
    private boolean mIsUsingCamera;
    private boolean mIsWeiboUseCamera;
    private String mLastUniqueId;
    public AbsVivoPerfManager mPerf;
    private SnapshotWindow mSnapshotWin;
    private IVivoRatioControllerUtils mVivoRatioControllerUtils;
    public static final boolean FOLDABLE = "foldable".equals(FtDeviceInfo.getDeviceType());
    public static final boolean PAD_DEVICE = "tablet".equals(FtDeviceInfo.getDeviceType());
    private static final boolean FLIP = "flip".equals(FtDeviceInfo.getDeviceType());
    private static boolean IS_VOS = FtBuild.getOsName().equals("vos");
    public AbsVivoPerfManager mPerf_iop = null;
    private Rect mContainingAppBoundsForSmalllScreen = new Rect();
    boolean mVivoOccludeKeyguard = false;
    private int lastUiMode = 0;
    private int vivoCardUiMode = 0;
    private boolean mSkipedRelaunchForSpecial = false;
    private boolean mIgnoreRelaunch = false;
    private final Configuration mTempConfig = new Configuration();
    private boolean mIsRequestActivityRelaunch = false;
    private boolean mLaunchFromSoftware = false;
    private int mStartMode = -1;
    private long mMoveToFrontAterAnimForMultiland = -1;
    private Runnable mUpdateRotationInWeibo = new Runnable() { // from class: com.android.server.wm.VivoActivityRecordImpl.2
        @Override // java.lang.Runnable
        public void run() {
            synchronized (VivoActivityRecordImpl.class) {
                VivoActivityRecordImpl.this.mIsWeiboUseCamera = false;
            }
            WindowManagerGlobalLock windowManagerGlobalLock = VivoActivityRecordImpl.this.mActivityRecord.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (VivoActivityRecordImpl.this.mActivityRecord != null && VivoActivityRecordImpl.this.mActivityRecord.mDisplayContent != null && VivoActivityRecordImpl.this.mActivityRecord.mWmService != null) {
                        VivoActivityRecordImpl.this.mActivityRecord.mDisplayContent.pendingLayoutChanges |= 2;
                        VivoActivityRecordImpl.this.mActivityRecord.mWmService.requestTraversal();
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
    };
    private Runnable mNotUpdateRotationCameraOpen = new Runnable() { // from class: com.android.server.wm.VivoActivityRecordImpl.3
        @Override // java.lang.Runnable
        public void run() {
            synchronized (VivoActivityRecordImpl.class) {
                VivoActivityRecordImpl.this.mIsUsingCamera = false;
            }
            WindowManagerGlobalLock windowManagerGlobalLock = VivoActivityRecordImpl.this.mActivityRecord.mWmService.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    if (VivoActivityRecordImpl.this.mActivityRecord != null && VivoActivityRecordImpl.this.mActivityRecord.mDisplayContent != null && VivoActivityRecordImpl.this.mActivityRecord.mWmService != null) {
                        VivoActivityRecordImpl.this.mActivityRecord.mDisplayContent.pendingLayoutChanges |= 2;
                        VivoActivityRecordImpl.this.mActivityRecord.mWmService.requestTraversal();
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
    };
    private Rect mSplitCompatScaleBounds = new Rect();
    private float mSplitScreenCompatScale = 1.0f;

    static {
        mSupportGlobalTheme = FtFeature.isFeatureSupport("vivo.software.globaltheme") && !IVigourTierConfig.VIGOUR_TIER1_GLOBAL_THEME;
        ROM13 = "Funtouch".equalsIgnoreCase(FtBuild.getOsName()) && FtBuild.getRomVersion() >= 13.0f;
        RELAUNCH_PACKAGE_LIST = new ArrayList<>();
        RELAUNCH_PACKAGE_LIST.add("com.android.vending");
        RELAUNCH_PACKAGE_LIST.add("com.google.android.gm");
        RELAUNCH_PACKAGE_LIST.add("com.google.android.gms");
        RELAUNCH_PACKAGE_LIST.add("com.douban.frodo");
        RELAUNCH_PACKAGE_LIST.add("com.instagram.android");
        RELAUNCH_PACKAGE_LIST.add("jp.naver.line.android");
        NO_RELAUNCH_PACKAGE_LIST = new ArrayList<>();
        NO_RELAUNCH_PACKAGE_LIST.add("com.ximalaya.ting.android");
        NO_RELAUNCH_PACKAGE_LIST.add("com.microsoft.office.word");
        NO_RELAUNCH_PACKAGE_LIST.add("com.vivo.car.networking");
        NO_RELAUNCH_PACKAGE_LIST.add("com.microsoft.office.excel");
        NO_RELAUNCH_ACTIVITY_LIST = new ArrayList<>();
        NO_RELAUNCH_ACTIVITY_LIST.add(new ComponentName("com.twitter.android", "com.twitter.camera.controller.root.CameraActivity"));
        NO_RELAUNCH_ACTIVITY_LIST.add(new ComponentName("com.facebook.katana", "com.facebook.inspiration.activity.InspirationCameraActivity"));
        NO_RELAUNCH_ACTIVITY_LIST.add(new ComponentName("cn.wps.moffice_eng", "cn.wps.moffice.spreadsheet.multiactivity.Spreadsheet1"));
        NO_RELAUNCH_ACTIVITY_LIST.add(new ComponentName(PivotConstant.PKG_TAOBAO, "com.alibaba.triver.container.TriverMainActivity"));
        NO_ASSET_RELAUNCH_ACTIVITY = new ArrayList<>();
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.android.launcher3/.Launcher");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.launcher2/.Launcher");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.vivo.gallery/com.android.gallery3d.vivo.GalleryTabActivity");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.vivo.gallery/com.android.gallery3d.vivo.NewPageActivity");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.ResPreviewOnline");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.ResPreviewLocal");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.ResPreviewDLOnline");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.tryuse.ResTryUseEndActivity");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.overseas.ResFullPreviewOverseas");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.overseas.LocalLiveWallpaperPreviewOverseas");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.overseas.WallpaperPreviewOverseas");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.ResPreview");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.ResFullPreview");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.livewallpaper.LocalLiveWallpaperPreview");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.livewallpaper.LiveWallpaperChange");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.livewallpaper.ResVideoDetailActivity");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.wallpaper.behavior.online.BehaviorWallpaperPreview");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.wallpaper.local.FullScreenPaper");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.wallpaper.online.WallpaperPreviewOnline");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.wallpaper.local.WallpaperPreview");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.tryuse.ThemeRestoreDefaultActivity");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.GuideActivity");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.ResLiveWallpaperPreviewActivity");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.SetThemeBlankActivity");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.ResCropActivity");
        NO_ASSET_RELAUNCH_ACTIVITY.add("com.bbk.theme/.ResVideoCropActivity");
        PASSWORD_ACTIVITY = new ArrayList<>();
        PASSWORD_ACTIVITY.add("com.android.settings/com.vivo.settings.secret.PasswordActivity");
        PASSWORD_ACTIVITY.add("com.android.settings/com.vivo.settings.secret.PasswordActivityUD");
        PASSWORD_ACTIVITY.add(FingerprintIconWindow.STR_APP_ENCRYPTION_MULTI);
        PASSWORD_ACTIVITY.add("com.android.settings/com.vivo.settings.secret.PasswordActivityMultiWindowUD");
        PASSWORD_ACTIVITY.add("com.vivo.fliplauncher/com.vivo.fliplauncher.FlipToContinue");
        PASSWORD_ACTIVITY.add("com.vivo.fliplauncher/.FlipToContinue");
        mSupportGlobalThemeAppSet = new HashSet();
        if (mSupportGlobalTheme) {
            if (IVigourTierConfig.VIGOUR_OVER_SEAS_VOS2) {
                mSupportGlobalThemeAppSet.addAll(Arrays.asList(VivoThemeResources.mSupportGlobalThemePackagesVos));
                mSupportGlobalThemeAppSet.addAll(Arrays.asList(VivoThemeResources.mIsolateSystemResPackagesVos));
            } else if ("Funtouch".equals(FtBuild.getOsName())) {
                mSupportGlobalThemeAppSet.addAll(Arrays.asList(VivoThemeResources.mSupportGlobalThemePackagesFos));
                mSupportGlobalThemeAppSet.addAll(Arrays.asList(VivoThemeResources.mIsolateSystemResPackagesFos));
            }
        }
        RELAUNCH_PACKAGE_LIST_GLOBAL_THEME = new ArrayList<>();
        NO_RELAUNCH_PACKAGE_LIST_GLOBAL_THEME = new ArrayList<>();
        NO_RELAUNCH_ACTIVITY_LIST_GLOBAL_THEME = new ArrayList<>();
        IGNORE_RELAUNCH_ACTIVITIES_EXITING_FREEFORM_FROM_SHARE_LOGIN = new ArrayList<>();
        IGNORE_RELAUNCH_ACTIVITIES_EXITING_FREEFORM_FROM_SHARE_LOGIN.add("ccom.tencent.mm.ui.transmit.SendAppMessageWrapperUI");
        IGNORE_RELAUNCH_ACTIVITIES_EXITING_FREEFORM_FROM_SHARE_LOGIN.add("com.tencent.mm.ui.chatting.ChattingUI");
        IGNORE_RELAUNCH_ACTIVITIES_EXITING_FREEFORM_FROM_SHARE_LOGIN.add("com.tencent.mm.plugin.wallet_index.ui.OrderHandlerUI");
        IGNORE_RELAUNCH_ACTIVITY_LIST_WHEN_ENTER_FREEFORM = new ArrayList<>();
        IGNORE_RELAUNCH_ACTIVITY_LIST_WHEN_ENTER_FREEFORM.add("com.tencent.mm/.plugin.appbrand.ui.AppBrandUI");
        IGNORE_RELAUNCH_ACTIVITY_LIST_WHEN_ENTER_FREEFORM.add("com.tencent.mm/.plugin.appbrand.launching.AppBrandLaunchProxyUI");
        IGNORE_RELAUNCH_ACTIVITY_LIST_WHEN_ENTER_FREEFORM.add("com.tencent.mm/.plugin.finder.ui.FinderHomeAffinityUI");
        ORIGIN_MW_Pkg = new ArrayList<>();
        ORIGIN_MW_Pkg.add("me.ele");
        ORIGIN_MW_Pkg.add("jp.naver.line.android");
    }

    public VivoActivityRecordImpl(ActivityRecord activityRecord, ActivityTaskManagerService atmService, ComponentName activityComponent) {
        this.mPerf = null;
        this.foldStateChangeRebootEnable = false;
        this.mActivityRecord = activityRecord;
        this.mAtmService = atmService;
        this.mActivityComponent = activityComponent;
        if (this.mPerf == null) {
            this.mPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
        }
        this.mVivoRatioControllerUtils = VivoRatioControllerUtilsImpl.getInstance();
        if (this.mActivityRecord != null) {
            this.mSnapshotWin = SnapshotWindow.getInstance(this.mActivityRecord.mWmService.mContext);
        }
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT) {
            for (String app : VivoWmsConfigManager.getInstance().getFoldStateChangeRebootList()) {
                VSlog.i(TAG, "ar created complete , app = " + app + "  mActivityRecord.packageName = " + this.mActivityRecord.packageName);
                if (app.equals(this.mActivityRecord.packageName)) {
                    this.foldStateChangeRebootEnable = true;
                }
            }
        }
    }

    /* JADX WARN: Can't wrap try/catch for region: R(24:5|150|6|7|(32:138|9|10|(1:12)(1:13)|14|(1:16)|21|136|22|23|148|24|25|134|26|27|(3:32|(1:36)|37)|(1:48)(5:42|43|142|44|45)|49|(2:50|(2:52|(2:153|54)(1:55))(1:152))|56|(2:57|(2:59|(2:155|61)(1:62))(1:154))|(1:64)(1:65)|66|(1:68)|69|79|(1:86)(1:85)|87|(6:140|89|90|(5:92|93|144|94|(6:96|97|132|98|(4:100|101|146|102)(1:103)|104)(1:107))(1:110)|111|(1:121)(3:115|(1:117)(1:118)|119))(1:129)|130|131)(1:19)|20|21|136|22|23|148|24|25|134|26|27|(1:38)(10:29|30|32|(3:34|36|37)(0)|79|(1:86)(1:86)|87|(0)(0)|130|131)|(10:40|48|49|(3:50|(0)(0)|55)|56|(3:57|(0)(0)|62)|(0)(0)|66|(0)|69)(0)|79|(0)(0)|87|(0)(0)|130|131) */
    /* JADX WARN: Code restructure failed: missing block: B:70:0x011e, code lost:
    
        r0 = e;
     */
    /* JADX WARN: Code restructure failed: missing block: B:71:0x011f, code lost:
    
        r7 = r16;
        r8 = r21;
     */
    /* JADX WARN: Code restructure failed: missing block: B:72:0x0124, code lost:
    
        r0 = e;
     */
    /* JADX WARN: Code restructure failed: missing block: B:73:0x0125, code lost:
    
        r7 = r16;
        r8 = r21;
     */
    /* JADX WARN: Code restructure failed: missing block: B:74:0x012c, code lost:
    
        r0 = e;
     */
    /* JADX WARN: Code restructure failed: missing block: B:75:0x012d, code lost:
    
        r7 = r16;
        r8 = r21;
     */
    /* JADX WARN: Removed duplicated region for block: B:129:0x02a9  */
    /* JADX WARN: Removed duplicated region for block: B:140:0x01a9 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:152:0x00ed A[EDGE_INSN: B:152:0x00ed->B:56:0x00ed BREAK  A[LOOP:0: B:50:0x00d8->B:55:0x00ec], SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:154:0x0108 A[EDGE_INSN: B:154:0x0108->B:63:0x0108 BREAK  A[LOOP:1: B:57:0x00f3->B:62:0x0107], SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:36:0x00a6  */
    /* JADX WARN: Removed duplicated region for block: B:48:0x00d0  */
    /* JADX WARN: Removed duplicated region for block: B:52:0x00de A[Catch: Exception -> 0x011e, TryCatch #1 {Exception -> 0x011e, blocks: (B:26:0x0082, B:30:0x008e, B:32:0x0092, B:34:0x009c, B:40:0x00af, B:42:0x00b3, B:49:0x00d2, B:50:0x00d8, B:52:0x00de, B:56:0x00ed, B:57:0x00f3, B:59:0x00f9, B:64:0x010a, B:66:0x0110), top: B:134:0x0082 }] */
    /* JADX WARN: Removed duplicated region for block: B:59:0x00f9 A[Catch: Exception -> 0x011e, TryCatch #1 {Exception -> 0x011e, blocks: (B:26:0x0082, B:30:0x008e, B:32:0x0092, B:34:0x009c, B:40:0x00af, B:42:0x00b3, B:49:0x00d2, B:50:0x00d8, B:52:0x00de, B:56:0x00ed, B:57:0x00f3, B:59:0x00f9, B:64:0x010a, B:66:0x0110), top: B:134:0x0082 }] */
    /* JADX WARN: Removed duplicated region for block: B:64:0x010a A[Catch: Exception -> 0x011e, TryCatch #1 {Exception -> 0x011e, blocks: (B:26:0x0082, B:30:0x008e, B:32:0x0092, B:34:0x009c, B:40:0x00af, B:42:0x00b3, B:49:0x00d2, B:50:0x00d8, B:52:0x00de, B:56:0x00ed, B:57:0x00f3, B:59:0x00f9, B:64:0x010a, B:66:0x0110), top: B:134:0x0082 }] */
    /* JADX WARN: Removed duplicated region for block: B:65:0x010f  */
    /* JADX WARN: Removed duplicated region for block: B:68:0x0118  */
    /* JADX WARN: Removed duplicated region for block: B:81:0x0193 A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:82:0x0195 A[ADDED_TO_REGION] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int getConfigChangedFromNightMode(java.lang.String r25, android.content.pm.ActivityInfo r26, android.util.MergedConfiguration r27, int r28, int r29) {
        /*
            Method dump skipped, instructions count: 772
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoActivityRecordImpl.getConfigChangedFromNightMode(java.lang.String, android.content.pm.ActivityInfo, android.util.MergedConfiguration, int, int):int");
    }

    public boolean shouldAssetRelaunch(String shortComponentName) {
        if (shortComponentName == null) {
            return false;
        }
        return NO_ASSET_RELAUNCH_ACTIVITY.contains(shortComponentName) || shortComponentName.contains("com.vivo.bsptest") || shortComponentName.contains("com.iqoo.user.engineermode") || shortComponentName.contains("com.iqoo.engineermode");
    }

    public boolean isIncallUIFullscreen(String className, AttributeCache.Entry ent) {
        boolean z = true;
        if ("com.android.incallui.InCallActivity".equals(className) || "com.vivo.flip.FlipCallActivity".equals(className) || "com.android.incallui.LandCallActivity".equals(className)) {
            if (ent.array.getBoolean(4, false) && !ent.array.getBoolean(14, false)) {
                z = false;
            }
            boolean mOccludesParent = z;
            return mOccludesParent;
        }
        if (ActivityInfo.isTranslucentOrFloating(ent.array) && !ent.array.getBoolean(14, false)) {
            z = false;
        }
        boolean mOccludesParent2 = z;
        return mOccludesParent2;
    }

    public ActivityRecord getInterceptedResultRecord() {
        return VivoSoftwareLock.getInterceptedResultRecord();
    }

    public IBinder getInterceptedResultTo() {
        return VivoSoftwareLock.getInterceptedResultTo();
    }

    public String getInterceptedResultWho() {
        return VivoSoftwareLock.getInterceptedResultWho();
    }

    public int getInterceptedRequestCode() {
        return VivoSoftwareLock.getInterceptedRequestCode();
    }

    public int getInterceptedCallingUid() {
        return VivoSoftwareLock.getInterceptedCallingUid();
    }

    public void setInterceptedCallingUid(int uid) {
        VivoSoftwareLock.setInterceptedCallingUid(uid);
    }

    public void setInterceptedResultValue(ActivityRecord resultRecord, IBinder resultTo, String resultWho, int requestcode, int uid, NeededUriGrants neededUriGrants, String callingPackage) {
        if (VivoSoftwareLock.isSecureController) {
            VivoSoftwareLock.setInterceptedResultValue(resultRecord, resultTo, resultWho, requestcode);
            VivoSoftwareLock.setInterceptedCallingUid(uid);
            VivoSoftwareLock.setInterceptedNeededUriGrants(neededUriGrants);
            VivoSoftwareLock.setInterceptedCallingPackage(callingPackage);
            VivoSoftwareLock.setInterceptedRecord(false);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:103:0x015c A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:112:0x0175  */
    /* JADX WARN: Removed duplicated region for block: B:113:0x0177  */
    /* JADX WARN: Removed duplicated region for block: B:41:0x0093  */
    /* JADX WARN: Removed duplicated region for block: B:45:0x00b6  */
    /* JADX WARN: Removed duplicated region for block: B:82:0x0129 A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:83:0x012b A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:88:0x013b  */
    /* JADX WARN: Removed duplicated region for block: B:89:0x013d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int getConfigChangedFromGlobalTheme(android.content.pm.ActivityInfo r21, int r22, int r23) {
        /*
            Method dump skipped, instructions count: 486
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoActivityRecordImpl.getConfigChangedFromGlobalTheme(android.content.pm.ActivityInfo, int, int):int");
    }

    public boolean changeSupportsFreeform() {
        return (this.mAtmService.mSupportsFreeformWindowManagement || this.mAtmService.isVivoFreeformValid()) && changeSupportsResizeableMultiWindow();
    }

    private boolean changeSupportsResizeableMultiWindow() {
        return this.mAtmService.mSupportsMultiWindow && !this.mActivityRecord.isActivityTypeHome() && (ActivityInfo.isResizeableMode(this.mActivityRecord.info.resizeMode) || this.mAtmService.mForceResizableActivities || this.mAtmService.isVivoFreeformValid());
    }

    public boolean isPasswordActivity() {
        return (this.mActivityRecord.mActivityComponent == null || this.mActivityRecord.mActivityComponent.getClassName() == null || (!this.mActivityRecord.mActivityComponent.getClassName().equals(PASSWORD_CLASS_NAME) && !this.mActivityRecord.mActivityComponent.getClassName().equals(PASSWORDUD_CLASS_NAME) && !this.mActivityRecord.mActivityComponent.getClassName().equals("com.vivo.settings.secret.PasswordActivityMultiWindow") && !this.mActivityRecord.mActivityComponent.getClassName().equals(PASSWORDMWUD_CLASS_NAME))) ? false : true;
    }

    public boolean isPasswordAuthenActivity() {
        if (this.mActivityRecord.mActivityComponent == null || this.mActivityRecord.mActivityComponent.getClassName() == null) {
            return false;
        }
        return this.mActivityRecord.mActivityComponent.getClassName().equals(PASSWORD_AUTHEN_CLASS_NAME) || this.mActivityRecord.mActivityComponent.getClassName().equals(PASSWORD_CONFIRMTIP_CLASS_NAME) || this.mActivityRecord.mActivityComponent.getClassName().equals(PASSWORD_SETSECRET_CLASS_NAME) || this.mActivityRecord.mActivityComponent.getClassName().equals(PASSWORD_SETPATTERN_CLASS_NAME);
    }

    public boolean changeResizeableForVivoFreeform(ActivityInfo info) {
        boolean isFreeformEnableApps = this.mAtmService.isFreeformEnableApps(this.mActivityRecord);
        boolean isDirectFreeformEnableApps = isDirectFreeformEnableApps(this.mActivityRecord);
        return this.mAtmService.isVivoFreeformValid() && this.mActivityRecord.inVivoFreeformWindowingMode() && (isFreeformEnableApps || isDirectFreeformEnableApps);
    }

    private boolean isDirectFreeformEnableApps(ActivityRecord activityRecord) {
        boolean isFreeformTaskTopRun = this.mAtmService.isFreeformTaskTopRun(activityRecord);
        return this.mAtmService.isVivoFreeformTypeNormal(activityRecord.getTask()) && (activityRecord.inVivoFreeformWindowingMode() || isFreeformTaskTopRun) && activityRecord.supportsFreeform();
    }

    public boolean isEmergentActivity() {
        return this.mActivityRecord.mActivityComponent != null && this.mAtmService.getFreeformEmergentActivity().contains(this.mActivityRecord.mActivityComponent.flattenToShortString());
    }

    public boolean isNeedExitFreeformActivity() {
        return "com.facebook.katana/.dbl.activity.FacebookLoginActivity".contains(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.android.vending/com.google.android.finsky.activities.MainActivity".contains(this.mActivityRecord.mActivityComponent.flattenToShortString());
    }

    public boolean isShareChooserActivity() {
        return this.mActivityRecord.mActivityComponent != null && "com.android.internal.app.ChooserActivity".equals(this.mActivityRecord.mActivityComponent.getClassName());
    }

    public boolean isVivoEditWidgetActivity() {
        return this.mActivityRecord.mActivityComponent != null && ("com.android.notes/.EditWidget".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.vivo.notes/.EditWidget".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()));
    }

    public boolean isVivoBillEditActivity() {
        return this.mActivityRecord.mActivityComponent != null && ("com.android.notes/.NotesBillEditActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.vivo.notes/.NotesBillEditActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || isSpecialUnresizeableActivity());
    }

    private boolean isSpecialUnresizeableActivity() {
        return this.mActivityRecord.mActivityComponent != null && ("com.ss.android.article.video/.activity.SplashActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.chaoxing.mobile/.study.account.LoginActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.chaoxing.mobile/.main.ui.MainTabActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.tencent.weishi/com.tencent.oscar.module.main.MainActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.baidu.BaiduMap/com.baidu.baidumaps.MapsActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "ctrip.android.view/ctrip.business.splash.CtripSplashActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "ctrip.android.view/ctrip.android.publicproduct.home.view.CtripHomeActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()));
    }

    public boolean isVivoRecentFilesActivity() {
        return this.mActivityRecord.mActivityComponent != null && "com.android.filemanager/.recent.litefiles.view.activity.LiteRecentFilesClassifyActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString());
    }

    public boolean isWhatsAppRegisterActivity() {
        return this.mActivityRecord.mActivityComponent != null && "com.whatsapp/.registration.EULA".equals(this.mActivityRecord.mActivityComponent.flattenToShortString());
    }

    public boolean isSpecialVideoActivityCantDeliverIntent() {
        return this.mActivityRecord.mActivityComponent != null && ("com.sohu.sohuvideo/.mvp.ui.activity.VideoDetailActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "in.amazon.mShop.android.shopping/com.amazon.mShop.home.web.MShopWebGatewayMigrationActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "jp.naver.line.android/com.linecorp.voip2.service.VoIPServiceActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.facebook.orca/com.facebook.rtc.activities.InCallActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.tencent.qqlive/.ona.activity.SplashVideoDetailActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()));
    }

    public boolean isSpecialVideoActivityCantGoLandMode() {
        VSlog.d(TAG, "[isSpecialVideoActivityCantGoLandMode] mActivityRecord = " + this.mActivityRecord);
        return this.mActivityRecord.mActivityComponent != null && ("com.netease.gl/.service.cg.CloudGameActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.google.android.youtube".equals(this.mActivityRecord.packageName) || "com.tencent.mm/.ui.LauncherUI".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.tencent.mm/.ui.chatting.ChattingUI".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()));
    }

    public boolean isSpecialFullscreenActivity() {
        return (this.mActivityRecord.packageName.equals("com.vivo.gallery") || this.mActivityRecord.packageName.equals("com.vivo.videoeditor")) && !ActivityInfo.isResizeableMode(this.mActivityRecord.info.resizeMode);
    }

    public void reUpdateConfigurationForVivoFreeform(Task task) {
        if (task != null && this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform()) {
            if (this.mAtmService.mWindowManager.isEnteringFreeform() || (this.mActivityRecord.getRootTask() != null && this.mActivityRecord.getRootTask().inVivoFreeformWindowingMode())) {
                if (isVivoEditWidgetActivity() || isVivoRecentFilesActivity() || isVivoBillEditActivity() || task.realActivity.flattenToShortString().contains("EditWidget")) {
                    task.onRequestedOverrideConfigurationChanged(task.getRequestedOverrideConfiguration());
                }
            }
        }
    }

    public void ensureTargetTaskInFrontAndGetFocused(Task task, String reason) {
        if (this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform() && task.getWindowingMode() == 1 && task.getActivityType() == 1) {
            if (task.getDisplayArea().hasVisibleVivoFreeformTask() && ("finishActivity adjustFocus".equals(reason) || "moveTaskToBackLocked(freeform) adjustFocus".equals(reason) || "bringingFoundTaskToFront".equals(reason))) {
                task.moveToFront("", this.mActivityRecord.getTask());
            } else if (!task.getDisplayArea().hasVisibleVivoFreeformTask() && "setFocusedTask".equals(reason) && task.getDisplayContent().setFocusedApp(this.mActivityRecord)) {
                this.mAtmService.mWindowManager.updateFocusedWindowLocked(0, true);
            }
        }
    }

    public boolean ignoreCreateCompatDisplayInsetsForFreeform() {
        Task task = this.mActivityRecord.getTask();
        if (task != null) {
            task.topRunningActivityLocked();
        }
        if (task != null && task.inVivoFreeformWindowingMode() && task.getVivoInjectInstance() != null && task.getVivoInjectInstance().isExitingFreeform()) {
            return true;
        }
        return false;
    }

    public boolean ignoreRelaunchWhenTaskBoundsNotChangeInFreeform() {
        Task task;
        if (this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform() && (task = this.mActivityRecord.getTask()) != null && this.mActivityRecord.getRootTask() != null && task.getLastBounds() != null && task.inVivoFreeformWindowingMode() && task.equivalentRequestedOverrideBounds(task.getLastBounds()) && !getIsRequestActivityRelaunch()) {
            return true;
        }
        return false;
    }

    private boolean isNeedNormalRelaunch(ComponentName activityComponent) {
        if (activityComponent != null) {
            String pkg = activityComponent.getPackageName();
            if (FtBuild.isOverSeas() || !this.mAtmService.isVivoFreeformSupportBlackList()) {
                if ("com.vivo.calculator".equals(pkg) && "com.vivo.calculator.ExchangeActivity".equals(activityComponent.getClassName())) {
                    return false;
                }
                if ("com.tencent.mm".equals(pkg) || "com.android.bbkcalculator".equals(pkg) || "com.vivo.calculator".equals(pkg) || "com.google.android.apps.magazines".equals(pkg) || isNeedRelaunchForFreeformIfNeed(activityComponent)) {
                    return true;
                }
            } else {
                if (PivotConstant.PKG_TAOBAO.equals(pkg) && VivoFreeformUtil.IS_FOLD_OR_PAD) {
                    return true;
                }
                if (("com.ss.android.auto".equals(pkg) && VivoFreeformUtil.IS_TABLET && this.mActivityRecord.getOrientation() == 2) || this.mAtmService.getFreeformNeedRelaunchApp().contains(pkg) || this.mAtmService.getFreeformForceRelaunchApp().contains(pkg)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean ignoreRelaunchForVivoFreeform(MergedConfiguration lastReportedConfiguration, Configuration newMergedOverrideConfig) {
        TransitionController transitionController = this.mAtmService.getTransitionController();
        Task rootTask = this.mActivityRecord.getRootTask();
        int transitionType = transitionController.getCollectingTransitionType();
        boolean inMaxTransition = VivoFreeformUtil.isMaximizeTransition(transitionType) || transitionController.isFreeformMaximizeTransitionPlaying(rootTask);
        if (("com.tencent.mm/.ui.chatting.ChattingUI".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.tencent.mm/.ui.tools.ShareImgUI".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.tencent.mm/.plugin.account.ui.WelcomeActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString())) && (this.mAtmService.mWindowManager.isRemovingFreeform() || this.mAtmService.mWindowManager.isEnteringFreeform() || this.mIgnoreRelaunch || inMaxTransition)) {
            this.mIgnoreRelaunch = false;
            VSlog.i(TAG, "ignoreRelaunchForVivoFreeform " + this.mActivityRecord);
            return true;
        }
        if (this.mAtmService.isVivoFreeformValid() && this.mActivityRecord.inVivoFreeformWindowingMode() && isNeedNormalRelaunch(this.mActivityRecord.mActivityComponent)) {
            VSlog.d(TAG, "ignoreRelaunchForVivoFreeform need normal relaunch:" + this.mActivityRecord);
            return false;
        }
        if (lastReportedConfiguration != null && newMergedOverrideConfig != null) {
            Configuration lastMergedOverrideConfig = lastReportedConfiguration.getMergedConfiguration();
            VSlog.d(TAG, "lastMergedOverrideConfig:" + lastMergedOverrideConfig + " newMergedOverrideConfig:" + newMergedOverrideConfig + " isExiting:" + this.mAtmService.mWindowManager.isRemovingFreeform() + " isexittofullscreeen: isfromfreeform:" + this.mActivityRecord.getIsFromFreeform() + " this:" + this.mActivityRecord);
            if (((lastMergedOverrideConfig == null || lastMergedOverrideConfig.windowConfiguration == null || lastMergedOverrideConfig.windowConfiguration.getWindowingMode() != 106 || newMergedOverrideConfig.windowConfiguration.getWindowingMode() != 1 || !this.mActivityRecord.getIsFromFreeform() || isNeedNormalRelaunch(this.mActivityRecord.mActivityComponent)) && (!this.mAtmService.mWindowManager.isVivoFreeformFeatureSupport() || newMergedOverrideConfig.windowConfiguration == null || newMergedOverrideConfig.windowConfiguration.getWindowingMode() != 106)) || newMergedOverrideConfig.uiMode != lastMergedOverrideConfig.uiMode || newMergedOverrideConfig.densityDpi != lastMergedOverrideConfig.densityDpi || newMergedOverrideConfig.fontScale != lastMergedOverrideConfig.fontScale || newMergedOverrideConfig.ssMode != lastMergedOverrideConfig.ssMode) {
                return false;
            }
            if (newMergedOverrideConfig.getLocales() != null && lastMergedOverrideConfig.getLocales() != null) {
                Locale newLocale = newMergedOverrideConfig.getLocales().get(0);
                Locale lastLocale = lastMergedOverrideConfig.getLocales().get(0);
                if (newLocale != null && lastLocale != null) {
                    String newLanguage = newLocale.getLanguage();
                    String lastLanguage = lastLocale.getLanguage();
                    if (!TextUtils.isEmpty(newLanguage) && !TextUtils.isEmpty(lastLanguage)) {
                        VSlog.d(TAG, " new = " + newLanguage);
                        VSlog.d(TAG, " last = " + lastLanguage);
                        if (!newLanguage.equals(lastLanguage)) {
                            Slog.i(TAG, "Language changed - need relaunch");
                            return false;
                        }
                    }
                }
            }
            VSlog.d(TAG, "not relaunch activity:" + this.mActivityRecord);
            return true;
        }
        return false;
    }

    public boolean stopFreezingForVivoFreeform() {
        if (this.mAtmService != null && this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform()) {
            Task rootTask = this.mActivityRecord.getRootTask();
            Handler handler = rootTask != null ? rootTask.getHandler() : null;
            if (rootTask != null && this.mAtmService.mWindowManager.isScreenRotating(rootTask.getDisplayContent()) && handler != null) {
                handler.removeMessages(108);
                Message msg = handler.obtainMessage(108);
                msg.obj = this.mActivityRecord;
                msg.arg1 = 1;
                handler.sendMessageDelayed(msg, 1000L);
            }
            if (this.mSkipedRelaunchForSpecial) {
                this.mSkipedRelaunchForSpecial = false;
                return true;
            }
        }
        return false;
    }

    public boolean notRelaunchForSpecialInFreeform(Task task, boolean andResume) {
        if ((this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform()) || (this.mAtmService.mWindowManager.isRemovingFreeform() && this.mIgnoreRelaunch)) {
            if (task != null) {
                task.getRequestedOverrideConfiguration();
            }
            if (("com.viber.voip".equals(this.mActivityRecord.mActivityComponent.getPackageName()) && this.mAtmService.mWindowManager.isScreenRotating(this.mActivityRecord.getRootTask().getDisplayContent())) || (("com.tencent.mobileqq".equals(this.mActivityRecord.mActivityComponent.getPackageName()) && this.mAtmService.mWindowManager.isEnteringFreeform() && andResume) || this.mIgnoreRelaunch)) {
                this.mIgnoreRelaunch = false;
                this.mSkipedRelaunchForSpecial = true;
                return true;
            }
        }
        if (!this.mAtmService.isVivoFreeformValid() || !this.mAtmService.isInVivoFreeform() || !andResume || !"com.tencent.mm".equals(this.mActivityRecord.mActivityComponent.getPackageName()) || !"com.tencent.mm/.framework.app.UIPageFragmentActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || !this.mAtmService.mWindowManager.isEnteringFreeform()) {
            return task != null && task.isExitingFreeformToFullScreen(1) && IGNORE_RELAUNCH_ACTIVITIES_EXITING_FREEFORM_FROM_SHARE_LOGIN.contains(this.mActivityRecord.mActivityComponent.getClassName());
        }
        this.mIgnoreRelaunch = false;
        this.mSkipedRelaunchForSpecial = true;
        return true;
    }

    public void setRequestActivityRelaunch(boolean request) {
        this.mIsRequestActivityRelaunch = request;
    }

    public boolean getIsRequestActivityRelaunch() {
        return this.mIsRequestActivityRelaunch;
    }

    public void setLaunchFromSoftware(boolean launchFromSoftware) {
        this.mLaunchFromSoftware = launchFromSoftware;
    }

    public boolean isLaunchFromSoftware() {
        return this.mLaunchFromSoftware;
    }

    public boolean skipMoveFreeformToFrontWhenGoingToMinimize(Task task, String reason) {
        if (this.mAtmService.mWindowManager.isVivoFreeformFeatureSupport() && this.mAtmService.isInVivoFreeform() && task.getWindowingMode() == 106 && task.isFreeformMinimizing() && "setFocusedTask".equals(reason)) {
            return true;
        }
        return false;
    }

    public void updateFreeformTaskSnapShotIfNeed(Task task) {
        if (this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform() && task != null && task.inVivoFreeformWindowingMode() && !this.mActivityRecord.isVisible()) {
            if (this.mAtmService.mRootWindowContainer.topRunningActivity() == null || !this.mAtmService.mRootWindowContainer.topRunningActivity().isPasswordActivity()) {
                this.mAtmService.mWindowManager.updateFreeformTaskSnapshot(task);
            }
        }
    }

    public boolean skipMoveFreeformToFrontWhenClickToExit(Task task, String reason) {
        if (this.mAtmService.mWindowManager.isSettingFreeformTaskFocused()) {
            this.mAtmService.mWindowManager.setSettingFreeformTaskFocused(false);
            if (this.mAtmService.mWindowManager.isVivoFreeformFeatureSupport() && "setFocusedTask".equals(reason) && this.mAtmService.mWindowManager.isRemovingFreeform() && task != null && !task.inVivoFreeformWindowingMode()) {
                return true;
            }
        }
        return false;
    }

    public boolean notShowSnapshotStartingWindowInFreeform() {
        if (this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform() && this.mActivityRecord.inVivoFreeformWindowingMode()) {
            VSlog.d(TAG, "Don't show snapshot starting window when in freeform mode");
            return true;
        }
        return false;
    }

    public void scheduleIdleToEnsureFreeformFinishIfNeed() {
        if (this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform() && this.mActivityRecord.getState() == ActivityRecord.State.STOPPING && this.mActivityRecord.finishing && this.mActivityRecord.getTask().inVivoFreeformWindowingMode()) {
            VSlog.d(TAG, "windowsGone --- correct the state of activity in Freeform mode.");
            this.mActivityRecord.mTaskSupervisor.scheduleIdle();
        }
    }

    public boolean shouldIgnoreShowStartingWindowForFreeform() {
        if (this.mAtmService.mWindowManager.isVivoFreeformFeatureSupport() && this.mAtmService.isInVivoFreeform() && this.mActivityRecord.getWindowingMode() == 106) {
            VSlog.d(TAG, "shouldIgnoreShowStartingWindowForFreeform : " + this.mActivityRecord);
            return true;
        }
        return false;
    }

    public void setIsFromFreeform(boolean fromFreeform) {
        this.mIsFromFreeform = fromFreeform;
    }

    public boolean getIsFromFreeform() {
        return this.mIsFromFreeform;
    }

    public boolean isIgnoreRelaunch() {
        return this.mIgnoreRelaunch;
    }

    public void setIgnoreRelaunch(boolean ignoreRelaunch) {
        this.mIgnoreRelaunch = ignoreRelaunch;
    }

    public void updateRequestOverrideConfigUseBounds(Rect bounds) {
        Configuration overrideConfig = this.mTempConfig;
        overrideConfig.unset();
        overrideConfig.windowConfiguration.setBounds(bounds);
        this.mActivityRecord.onRequestedOverrideConfigurationChanged(overrideConfig);
    }

    public boolean skipGetOrientationFromLauncherInFreeform() {
        boolean isRecent = this.mActivityRecord.mDisplayContent.getUpdateOrientationToken() != null && this.mActivityRecord.mDisplayContent.getUpdateOrientationToken().toString().contains("com.vivo.upslide/.recents.RecentsActivity");
        boolean isFreeformApp = false;
        if (this.mActivityRecord.mDisplayContent.getUpdateOrientationToken() != null && this.mActivityRecord.mDisplayContent.getUpdateOrientationToken().getRootTask() != null) {
            isFreeformApp = this.mActivityRecord.mDisplayContent.getUpdateOrientationToken().getRootTask().inVivoFreeformWindowingMode();
        }
        if (!this.mActivityRecord.mWmService.isVivoFreeformValid() || !this.mActivityRecord.mWmService.isInVivoFreeform() || !toString().contains("com.bbk.launcher2/.Launcher") || this.mActivityRecord.mDisplayContent.getLastOrientation() == this.mActivityRecord.getOverrideOrientation() || (!isRecent && !isFreeformApp)) {
            return false;
        }
        VSlog.d(TAG, "Skip getOrientaton from launcher for vivo freeform mode mOrientation:" + this.mActivityRecord.getOverrideOrientation());
        return true;
    }

    public boolean ignoreGetOrientationFromFreeformApp() {
        if (this.mActivityRecord.mWmService.isVivoFreeformValid() && this.mActivityRecord.inVivoFreeformWindowingMode() && this.mActivityRecord.mWmService.isEnteringFreeform() && !this.mActivityRecord.isVisibleRequested() && !this.mActivityRecord.getDisplayContent().mOpeningApps.contains(this.mActivityRecord)) {
            VSlog.d(TAG, "do not get orientation for: " + this.mActivityRecord);
            return true;
        }
        if ("com.tencent.tmgp.pubgmhd/.wxapi.WXEntryActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString())) {
            if (!this.mActivityRecord.getDisplayContent().mClosingApps.isEmpty()) {
                for (int i = 0; i < this.mActivityRecord.getDisplayContent().mClosingApps.size(); i++) {
                    ActivityRecord r = (ActivityRecord) this.mActivityRecord.mDisplayContent.mClosingApps.valueAtUnchecked(i);
                    Slog.d(TAG, "cancel authorize rotation mClosingApps r:" + r + " infreeform:" + r.inVivoFreeformWindowingMode());
                    if ((r.inVivoFreeformWindowingMode() && ("com.tencent.mm/.plugin.webview.ui.tools.SDKOAuthUI".equals(r.mActivityComponent.flattenToShortString()) || "com.tencent.mm/com.tencent.mm.plugin.account.ui.SimpleLoginUI".equals(r.mActivityComponent.flattenToShortString()) || "com.tencent.mm/.ui.chatting.ChattingUI".equals(r.mActivityComponent.flattenToShortString()))) || "com.tencent.mm/.ui.transmit.SelectConversationUI".equals(r.mActivityComponent.flattenToShortString())) {
                        this.mAtmService.mWindowManager.freezingMultiWindow(300);
                        return true;
                    }
                }
            } else if (VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController() != null) {
                Task vivoFreeformTask = VivoFreeformWindowManager.getInstance().getVivoFreeformTaskController().getTopVivoFreeformRootTask();
                ActivityRecord top = vivoFreeformTask != null ? vivoFreeformTask.getTopMostActivity() : null;
                if (top != null && top.inVivoFreeformWindowingMode() && ("com.tencent.mm/.plugin.base.stub.WXEntryActivity".equals(top.mActivityComponent.flattenToShortString()) || "com.tencent.mm/.ui.transmit.SendAppMessageWrapperUI".equals(top.mActivityComponent.flattenToShortString()))) {
                    Slog.d(TAG, "cancel authorize rotation top:" + top + " infreeform:" + top.inVivoFreeformWindowingMode());
                    this.mAtmService.mWindowManager.freezingMultiWindow(300);
                    return true;
                }
            }
        }
        return this.mAtmService.isAuthorizedLoginFreeFormEnable() && this.mActivityComponent.flattenToShortString().endsWith("com.tencent.tmgp.pubgmhd/com.tencent.connect.common.AssistActivity");
    }

    public boolean notFinishNoHistoryForFreeform() {
        ActivityRecord topRunning = this.mActivityRecord.mAtmService.mRootWindowContainer.topRunningActivity();
        boolean topIsRecent = this.mActivityRecord.getState() == ActivityRecord.State.PAUSED && topRunning != null && topRunning.isActivityTypeRecents();
        if (!this.mActivityRecord.mAtmService.isVivoFreeformValid() || !this.mActivityRecord.mAtmService.isInVivoFreeform() || this.mActivityRecord.getTask() == null) {
            return false;
        }
        if ((!this.mActivityRecord.getTask().isFreeformMinimizing() && !this.mActivityRecord.getTask().isFreeformAndMinimized() && !topIsRecent) || !this.mActivityRecord.inVivoFreeformWindowingMode()) {
            return false;
        }
        return true;
    }

    public boolean isFinishFreeformNotes() {
        if (!this.mActivityRecord.mAtmService.isVivoFreeformValid() || !this.mActivityRecord.mAtmService.isInVivoFreeform() || !this.mActivityRecord.inVivoFreeformWindowingMode()) {
            return false;
        }
        if (!isVivoEditWidgetActivity() && !isVivoBillEditActivity()) {
            return false;
        }
        return true;
    }

    public void scheduleIdleWhenFreeformActivityRemovedIfNeed() {
        boolean inFreeform = this.mActivityRecord.mAtmService.isVivoFreeformValid() && this.mActivityRecord.mAtmService.isInVivoFreeform();
        if (inFreeform && this.mActivityRecord.inVivoFreeformWindowingMode()) {
            TaskDisplayArea taskDisplayArea = this.mActivityRecord.getDisplayArea();
            ActivityRecord topRun = taskDisplayArea != null ? taskDisplayArea.topRunningActivity() : null;
            boolean noFocusedRootTask = (taskDisplayArea == null || this.mActivityRecord.getRootTask() == null || this.mActivityRecord.getRootTask() == taskDisplayArea.getFocusedRootTask()) ? false : true;
            boolean lastActivity = this.mActivityRecord.getTask() != null && this.mActivityRecord.getTask().getChildCount() == 0;
            if (noFocusedRootTask && !lastActivity && this.mActivityRecord.getRootTask().topRunningActivityLocked() == null && topRun != null && topRun.isState(ActivityRecord.State.RESUMED)) {
                this.mActivityRecord.mAtmService.mTaskSupervisor.scheduleIdle();
            }
        }
    }

    public boolean checkWhenEnterFreeformRelaunchIfNeed(Configuration lastConfig, Configuration currentConfig) {
        boolean needForceRelaunch;
        boolean needIgnoreRelaunch;
        if (this.mActivityRecord != null && this.mActivityRecord.mWmService.isVivoFreeformValid() && this.mActivityRecord.mWmService.isInVivoFreeform() && this.mActivityRecord.mWmService.isEnteringFreeform() && this.mActivityRecord.inVivoFreeformWindowingMode()) {
            if (this.mAtmService.mIsOverseas || !this.mAtmService.isVivoFreeformSupportBlackList()) {
                needForceRelaunch = "com.xingin.xhs".equals(this.mActivityRecord.packageName);
                needIgnoreRelaunch = IGNORE_RELAUNCH_ACTIVITY_LIST_WHEN_ENTER_FREEFORM.contains(this.mActivityRecord.mActivityComponent.flattenToShortString());
            } else {
                needForceRelaunch = this.mAtmService.getFreeformForceRelaunchApp().contains(this.mActivityRecord.packageName);
                if ("com.ss.android.auto".equals(this.mActivityRecord.packageName) && VivoFreeformUtil.IS_TABLET && this.mActivityRecord.getOrientation() == 2) {
                    needForceRelaunch = true;
                }
                needIgnoreRelaunch = this.mAtmService.getFreeformIgnoreRelaunchActivity().contains(this.mActivityRecord.mActivityComponent.flattenToShortString());
            }
            if (needForceRelaunch) {
                VSlog.d(TAG, "We need relaunch the app to start in freeform mode");
                if (this.mActivityRecord.mActivityComponent == null || !this.mActivityRecord.nowVisible || !needIgnoreRelaunch) {
                    return true;
                }
                VSlog.d(TAG, "Ignore relaunch " + this.mActivityRecord.mActivityComponent + ", when starting to freeform mode.");
                return false;
            }
        }
        if (this.mActivityRecord != null && this.mActivityRecord.mWmService.isVivoFreeformValid() && lastConfig != null && currentConfig != null) {
            boolean freeformChanged = lastConfig.windowConfiguration.getWindowingMode() != currentConfig.windowConfiguration.getWindowingMode() && (lastConfig.windowConfiguration.inVivoFreeformWindowingMode() || currentConfig.windowConfiguration.inVivoFreeformWindowingMode());
            if (freeformChanged && "com.android.bbkcalculator".equals(this.mActivityRecord.packageName)) {
                return true;
            }
        }
        return false;
    }

    public boolean canUpdateForVivoFreeformInSameProcess(ActivityRecord target) {
        if (this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform() && this.mActivityRecord.inVivoFreeformWindowingMode() && target != null && !target.inVivoFreeformWindowingMode() && target.packageName != null && target.packageName.equals(this.mActivityRecord.packageName) && target.getPid() == this.mActivityRecord.getPid()) {
            VSlog.d(TAG, "canUpdateForVivoFreeformInSameProcess - true this: " + this.mActivityRecord + ", target: " + target);
            return true;
        }
        VSlog.d(TAG, "canUpdateForVivoFreeformInSameProcess - false this: " + (this.mActivityRecord == null ? "null" : this.mActivityRecord) + ", target: " + (target != null ? target : "null"));
        return false;
    }

    public boolean canUpdateForVivoFreeform(ActivityRecord activity, String updateReason) {
        if ((this.mActivityRecord.inVivoFreeformWindowingMode() && !activity.inVivoFreeformWindowingMode() && updateReason.endsWith("resumed")) || (!this.mActivityRecord.inVivoFreeformWindowingMode() && activity.inVivoFreeformWindowingMode() && updateReason.endsWith("None"))) {
            VSlog.d(TAG, "skip pausing " + this.mActivityRecord + ", for: " + activity);
            return false;
        }
        return true;
    }

    public void forceIgnoreRelaunchForSpecialIfNeed() {
        if (this.mActivityRecord.mActivityComponent != null && this.mAtmService.mWindowManager.isRemovingFreeform() && "com.tencent.mm/.plugin.appbrand.launching.AppBrandLaunchProxyUI".equals(this.mActivityRecord.mActivityComponent.flattenToShortString())) {
            setIgnoreRelaunch(true);
            return;
        }
        if (this.mActivityRecord.mActivityComponent != null && this.mAtmService.mWindowManager.isEnteringFreeform() && this.mActivityRecord.nowVisible && "com.tencent.mm/.plugin.voip.ui.VideoActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString())) {
            setIgnoreRelaunch(true);
            return;
        }
        if (this.mActivityRecord.mActivityComponent != null && this.mActivityRecord.nowVisible && "com.tencent.mm/.ui.chatting.ChattingUI".equals(this.mActivityRecord.mActivityComponent.flattenToShortString())) {
            setIgnoreRelaunch(true);
        } else if (this.mActivityRecord.mActivityComponent != null && this.mActivityRecord.nowVisible && "com.tencent.mm/.ui.chatting.ChattingUI".equals(this.mActivityRecord.mActivityComponent.flattenToShortString())) {
            setIgnoreRelaunch(true);
        }
    }

    public int checkConfigChangesInResizingFreeFormTask(int configChanged, int changes) {
        if (!this.mAtmService.isVivoFreeformValid() || !this.mAtmService.isInVivoFreeform() || !this.mActivityRecord.inVivoFreeformWindowingMode() || !this.mAtmService.mWindowManager.isResizingTask() || !this.mAtmService.isResizeTaskFreeform()) {
            return changes;
        }
        if ((!TextUtils.equals("com.handsgo.jiakao.android", this.mActivityRecord.packageName) && !TextUtils.equals("com.tmri.app.main", this.mActivityRecord.packageName)) || (changes & 1024) == 0 || (configChanged & 1024) != 0) {
            return changes;
        }
        int changesLocal = changes & (-1025);
        return changesLocal;
    }

    public void setVivoFreeFormStartMode(int mode) {
        this.mStartMode = mode;
    }

    public int getVivoFreeFormStartMode() {
        return this.mStartMode;
    }

    public boolean isSpecialVideoActivityDontNeedChangeLandscape() {
        return this.mActivityRecord.mActivityComponent != null && ("com.tencent.qqlive/.ona.activity.VideoDetailActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.tencent.qqlive/.ona.activity.SplashHomeActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.netflix.mediaclient/.ui.player.PlayerActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()) || "com.netflix.mediaclient/o.cmG".equals(this.mActivityRecord.mActivityComponent.flattenToShortString()));
    }

    public boolean isWpsInfreeform() {
        List<Bundle> tasksBundle;
        ActivityTaskManager.RootTaskInfo taskInfo;
        if (this.mActivityRecord.getTaskDisplayArea() != null && (tasksBundle = VivoFreeformWindowManager.getInstance().getVivoFreeformTasks()) != null) {
            for (Bundle taskBundle : tasksBundle) {
                if (taskBundle.getParcelable("vivo_freeform_task_info") != null && (taskInfo = taskBundle.getParcelable("vivo_freeform_task_info")) != null && taskInfo.realActivity != null && "cn.wps.moffice_eng".equals(taskInfo.realActivity.getPackageName())) {
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    public int adjustOrientationForFreeformIfNeed() {
        if (this.mActivityRecord.mActivityComponent != null && this.mAtmService.getTransitionController() != null && "com.google.android.youtube/com.google.android.apps.youtube.app.watchwhile.MainActivity".equals(this.mActivityRecord.mActivityComponent.flattenToShortString())) {
            if (this.mAtmService.getTransitionController().getCollectingTransitionType() == 1503 || this.mAtmService.getTransitionController().getCollectingTransitionType() == 1505) {
                return 1;
            }
            return -2;
        }
        return -2;
    }

    public boolean isNeedRelaunchForFreeformIfNeed(ComponentName activityComponent) {
        if (activityComponent != null) {
            String pkg = activityComponent.getPackageName();
            TransitionController transitionController = this.mAtmService.getTransitionController();
            int transitionType = transitionController.getCollectingTransitionType();
            Task rootTask = this.mActivityRecord.getRootTask();
            if ("com.myntra.android".equals(pkg) && "com.myntra.android/.activities.react.ReactActivity".equals(activityComponent.flattenToShortString()) && transitionType == 1500 && transitionController.isCollecting(rootTask) && this.mActivityRecord.inVivoFreeformWindowingMode()) {
                return true;
            }
            return false;
        }
        return false;
    }

    public void setVivoOccludeKeyguard(boolean occlude) {
        this.mVivoOccludeKeyguard = occlude;
    }

    public boolean isVivoOccludeKeyguard() {
        return this.mVivoOccludeKeyguard;
    }

    public boolean canShowWhenLockedWithoutFlag() {
        return this.mVivoOccludeKeyguard && this.mAtmService.mKeyguardController.isKeyguardLocked(0) && this.mAtmService.vivoCanOccludeKeyguard(this.mActivityRecord.packageName, this.mVivoOccludeKeyguard);
    }

    public void updateVivoOccludeStatus(String packageName, boolean lastOcclude) {
        if (this.mAtmService.mKeyguardController.isKeyguardLocked(0) && this.mAtmService.vivoCanOccludeKeyguard(this.mActivityRecord.packageName, this.mVivoOccludeKeyguard)) {
            setVivoOccludeKeyguard(true);
        }
    }

    public void showFreeformResizeGuide() {
        if (this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform() && this.mActivityRecord != null) {
            Task task = this.mActivityRecord.getTask();
            this.mAtmService.mWindowManager.showFreeformResizeGuideWhenVisible(task);
        }
    }

    public void limitFreeformBoundsForException() {
        if (this.mAtmService.isVivoFreeformValid() && this.mAtmService.isInVivoFreeform()) {
            Task task = this.mActivityRecord.getTask();
            Rect temp = new Rect();
            DisplayContent displayContent = this.mActivityRecord.getDisplayContent();
            if (displayContent != null && (displayContent.isRotationChanging() || displayContent.getAsyncRotationController() != null)) {
                VSlog.d(TAG, "in rotation changing");
                return;
            }
            TransitionController transitionController = this.mAtmService.getTransitionController();
            Transition collectingTransition = transitionController.getCollectingTransition();
            boolean isDisplayChange = VivoFreeformUtil.IS_FOLD_SCREEN_DEVICE && collectingTransition != null && collectingTransition.mType == 6 && (collectingTransition.getFlags() & 4194304) != 0;
            if (isDisplayChange) {
                VSlog.d(TAG, "in display change transition: " + collectingTransition);
                return;
            }
            List<Task> visibleVivoFreeformTasks = null;
            if (task != null && task.getDisplayArea() != null) {
                visibleVivoFreeformTasks = task.getDisplayArea().getVisibleFreeformTasks();
            }
            if (visibleVivoFreeformTasks == null || visibleVivoFreeformTasks.size() <= 0) {
                return;
            }
            for (int i = 0; i < visibleVivoFreeformTasks.size(); i++) {
                Task freeformVisibleTask = visibleVivoFreeformTasks.get(i);
                if (freeformVisibleTask != null) {
                    Rect displayBounds = task.getDisplayArea().getVivoFreeformTaskDisplayBounds(freeformVisibleTask);
                    temp.set(displayBounds);
                    this.mAtmService.mWindowManager.limitFreeformBoundsForException(freeformVisibleTask, temp);
                    if (!temp.equals(displayBounds)) {
                        VSlog.d(TAG, "limitFreeformBoundsForException resize freeformVisibleTask:" + freeformVisibleTask + " to bounds:" + temp);
                        VivoFreeformTaskInfo vivoFreeformTaskInfo = new VivoFreeformTaskInfo();
                        vivoFreeformTaskInfo.mTaskId = freeformVisibleTask.mTaskId;
                        vivoFreeformTaskInfo.mDisplayBounds.set(temp);
                        vivoFreeformTaskInfo.freeformScale = this.mAtmService.mWindowManager.getPendingFreeformScale();
                        task.getTaskDisplayArea().updateVivoFreeformTaskInfo(freeformVisibleTask, vivoFreeformTaskInfo);
                        freeformVisibleTask.updateShadowsRadiusForVivoFreeform((SurfaceControl.Transaction) null);
                        freeformVisibleTask.dispatchTaskInfoChangedIfNeeded(true);
                    }
                }
            }
        }
    }

    private int getNavigationBarHeight(DisplayPolicy displayPolicy, int rotation) {
        WindowState navBar = displayPolicy.getNavigationBar();
        if (navBar != null) {
            WindowManager.LayoutParams lp = navBar.getAttrs().forRotation(rotation);
            if (lp.height > 0) {
                return lp.height;
            }
            return 0;
        }
        return 0;
    }

    public boolean shouldUpdateSizeCompatMode(DisplayContent displayContent, Configuration newParentConfig) {
        DisplayPolicy displayPolicy;
        Configuration activityConfiguration;
        if (!AmsConfigManager.getInstance().isSizeCompatModeOptEnabled() || (displayPolicy = displayContent.getDisplayPolicy()) == null) {
            return false;
        }
        DisplayMetrics displayMetrics = displayContent.getDisplayMetrics();
        boolean navBarChange = displayPolicy.getVivoHasNavBar() != this.mHasNavBar;
        this.mHasNavBar = displayPolicy.getVivoHasNavBar();
        if (!IS_VOS && displayMetrics != null && this.mActivityRecord.info != null && this.mActivityRecord.mCompatDisplayInsets != null && displayContent.mDisplayId == 0 && (activityConfiguration = this.mActivityRecord.getConfiguration()) != null && newParentConfig != null && activityConfiguration.orientation == newParentConfig.orientation) {
            float navHeightDp = getNavigationBarHeight(displayPolicy, displayContent.getRotation()) / displayMetrics.density;
            int lastScreenHeight = activityConfiguration.screenHeightDp;
            int lastScreenWidth = activityConfiguration.screenWidthDp;
            int screenHeight = newParentConfig.screenHeightDp;
            int screenWidth = newParentConfig.screenWidthDp;
            boolean updateSizeCompatMode = false;
            if (activityConfiguration.orientation == 1) {
                if (screenWidth == lastScreenWidth && Math.abs(screenHeight - lastScreenHeight) <= navHeightDp) {
                    updateSizeCompatMode = true;
                }
            } else if (activityConfiguration.orientation == 2 && screenHeight == lastScreenHeight && Math.abs(screenWidth - lastScreenWidth) <= navHeightDp) {
                updateSizeCompatMode = true;
            }
            if (updateSizeCompatMode) {
                float aspectRatio = (Math.max(screenWidth, screenHeight) + 0.5f) / Math.min(screenWidth, screenHeight);
                float mMaxAspectRatio = this.mActivityRecord.info.getMaxAspectRatio();
                float mMinAspectRatio = this.mActivityRecord.info.getMinAspectRatio();
                if (mMaxAspectRatio > 0.0f && aspectRatio >= mMaxAspectRatio) {
                    updateSizeCompatMode = false;
                }
                if (mMinAspectRatio > 0.0f && aspectRatio <= mMinAspectRatio) {
                    updateSizeCompatMode = false;
                }
            }
            if (navBarChange && updateSizeCompatMode) {
                VSlog.d(TAG, "shouldUpdateSizeCompatMode activityConfiguration : " + activityConfiguration + " newParentConfig:" + newParentConfig + " mVisibleRequested: " + this.mActivityRecord.mVisibleRequested + " " + this.mActivityRecord);
                return true;
            }
            return false;
        }
        return false;
    }

    public void handleNotificationReport(final Intent intent) {
        if (intent != null && intent.getVivoNotificationKey() != null) {
            this.mAtmService.mH.post(new Runnable() { // from class: com.android.server.wm.VivoActivityRecordImpl.1
                @Override // java.lang.Runnable
                public void run() {
                    Intent broadcastIntent = new Intent(VivoActivityRecordImpl.NOTIFICATION_REPORT);
                    broadcastIntent.putExtra("vivo_notification_key", intent.getVivoNotificationKey());
                    broadcastIntent.putExtra("component", intent.getComponent().toString());
                    broadcastIntent.addFlags(1073741824);
                    VivoActivityRecordImpl.this.mAtmService.mContext.sendBroadcastAsUser(broadcastIntent, UserHandle.ALL, VivoActivityRecordImpl.NOTIFICATION_REPORT_PERMISSION);
                    VSlog.d(VivoActivityRecordImpl.TAG, "handleNotificationReport: ");
                }
            });
        }
    }

    public boolean isBBKLauncher() {
        return "vos".equals(FtBuild.getOsName()) ? getActivityComponent().getClassName() != null && "com.android.launcher3.Launcher".equals(getActivityComponent().getClassName()) : getActivityComponent().getClassName() != null && "com.bbk.launcher2.Launcher".equals(getActivityComponent().getClassName());
    }

    public boolean isFreezeForUiModeChange(int configChanges) {
        boolean isUiModeChangedAnim = false;
        try {
            String osName = FtBuild.getOsName();
            String osVersion = FtBuild.getOsVersion();
            boolean isAboveRom13 = false;
            boolean z = true;
            if (osName != null && osVersion != null) {
                isAboveRom13 = "Funtouch".equals(osName) && Float.valueOf(osVersion).floatValue() >= 13.0f;
            }
            boolean isUiModeChange = (configChanges & 512) != 0;
            if (!isAboveRom13 || !isUiModeChange) {
                z = false;
            }
            isUiModeChangedAnim = z;
            VSlog.d(TAG, "isFreezeForUiModeChange, uimodeChange = " + isUiModeChange + ", rom13 = " + isAboveRom13 + " configChanges: " + configChanges);
            return isUiModeChangedAnim;
        } catch (Exception e) {
            VSlog.e(TAG, "isFreezeForUiModeChange error " + e);
            return isUiModeChangedAnim;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:70:0x01ac  */
    /* JADX WARN: Removed duplicated region for block: B:82:0x01e1  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean applyAspectRatioForVivo(android.graphics.Rect r39, android.graphics.Rect r40, android.graphics.Rect r41, float r42, android.content.pm.ActivityInfo r43) {
        /*
            Method dump skipped, instructions count: 1608
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoActivityRecordImpl.applyAspectRatioForVivo(android.graphics.Rect, android.graphics.Rect, android.graphics.Rect, float, android.content.pm.ActivityInfo):boolean");
    }

    public boolean isSecondfoldScreen() {
        return this.mAtmService.mRootWindowContainer.getDisplayContent(0).isDefaultDisplaySecondScreen();
    }

    boolean applyFoldRatioPolicy(Rect outBounds, float figRatio, Rect containingBounds, Rect containingAppBounds, float containingRatio, int containingWidth, int containingHeight) {
        int requestedOrientation;
        boolean adjustWidth;
        int figHeight = containingHeight;
        int figWidth = containingWidth;
        if (containingRatio > figRatio) {
            if (containingWidth < containingHeight) {
                figHeight = (int) ((figWidth * figRatio) + 0.5f);
            } else {
                figWidth = (int) ((figHeight * figRatio) + 0.5f);
            }
        } else if (containingRatio < figRatio) {
            if (this.mActivityRecord.mIsModifyBySetting) {
                VSlog.i(TAG, "applyFoldRatioPolicy requestFoldRotate ORIENTATION_UNDEFINED activity=" + this.mActivityComponent);
                requestedOrientation = 0;
            } else {
                requestedOrientation = this.mActivityRecord.getRequestedConfigurationOrientation();
            }
            switch (requestedOrientation) {
                case 1:
                    adjustWidth = true;
                    break;
                case 2:
                    adjustWidth = false;
                    break;
                default:
                    if (containingWidth < containingHeight) {
                        adjustWidth = true;
                        break;
                    } else {
                        adjustWidth = false;
                        break;
                    }
            }
            if (adjustWidth) {
                figWidth = (int) ((figHeight / figRatio) + 0.5f);
            } else {
                figHeight = (int) ((figWidth / figRatio) + 0.5f);
            }
        }
        if (containingWidth <= figWidth && containingHeight <= figHeight) {
            VSlog.i(TAG, "applyFoldRatioPolicy exceed containing return false");
            return false;
        }
        int right = containingBounds.left + figWidth;
        int bottom = containingBounds.top + figHeight;
        outBounds.set(containingBounds.left, containingBounds.top, right, bottom);
        int pos = this.mActivityRecord.getTask().mFoldPos;
        if (figRatio != getPadFoldFullRatio(this.mAtmService.mContext) && outBounds.height() < outBounds.width()) {
            float positionMultiplier = 0.5f;
            if (this.mActivityRecord.isInFoldRatioMode) {
                if (pos == 1) {
                    positionMultiplier = 0.0f;
                } else if (pos != 2 && pos == 3) {
                    positionMultiplier = 1.0f;
                }
            }
            int offsetY = (int) (((containingBounds.height() - outBounds.height()) * positionMultiplier) + 0.5f);
            this.mActivityRecord.mIsVertCenteredForFold = true;
            outBounds.offset(0, offsetY);
            if (WindowManagerDebugConfig.DEBUG_DISPLAY) {
                VSlog.d(TAG, "DEBUG_FOLD_RATIO: land pos=" + pos + " positionMultiplier=" + positionMultiplier + " offsetY=" + offsetY);
            }
        }
        if (IVivoRatioControllerUtils.DEBUG) {
            VSlog.d(TAG, "DEBUG_FOLD_RATIO: applyFoldRatioPolicy final out=" + outBounds + " containingWidth=" + containingWidth + " containingHeight=" + containingHeight + " figRatio=" + figRatio);
            return true;
        }
        return true;
    }

    public boolean foldStateChangeShouldReboot() {
        return IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT && this.foldStateChangeRebootEnable && !this.mAtmService.mVivoSplitScreenManager.isInMultiWindowDefaultDisplay();
    }

    public boolean shouldSkipFoldRatioPolicy(String packageName) {
        if (VivoMwUtils.isEnabled(this.mActivityRecord.getDisplayId()) && VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null && packageName != null && VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).isPackageEnableMultiLands(packageName)) {
            VSlog.i(TAG, "shouldSkipFoldRatioPolicy because in multilands list, packageName:" + packageName);
            return true;
        }
        if (packageName != null && ORIGIN_MW_Pkg.contains(packageName)) {
            return true;
        }
        if (packageName != null) {
            if (packageName.contains("server.wm.app") || packageName.contains("server.wm.cts")) {
                VSlog.i(TAG, "shouldSkipFoldRatioPolicy packageName:" + packageName);
                return true;
            }
            return false;
        }
        return false;
    }

    float getActivityRatioPolicy() {
        return 0.0f;
    }

    public boolean shouldSkipNormalRatioPolicy(String packageName) {
        if (packageName != null) {
            if (packageName.contains("server.wm.app") || packageName.contains("server.wm.cts")) {
                VSlog.i(TAG, "shouldSkipNormalRatioPolicy packageName:" + packageName);
                return true;
            }
            return false;
        }
        return false;
    }

    public boolean canUpdateForVivoEmbedding(ActivityRecord target) {
        if (target == null || !"com.alibaba.android.rimet".equals(target.packageName) || !"com.alibaba.android.rimet".equals(this.mActivityRecord.packageName)) {
            return false;
        }
        TaskFragment parent = this.mActivityRecord.getTaskFragment();
        TaskFragment targetsParent = target.getTaskFragment();
        if (parent == null || targetsParent == null || !parent.getConfiguration().windowConfiguration.isEmbedding() || !targetsParent.getConfiguration().windowConfiguration.isEmbedding()) {
            return false;
        }
        VSlog.d(TAG, "canUpdateForVivoEmbedding: embedding, and adjacent=" + (parent.getAdjacentTaskFragment() == targetsParent));
        return parent.getAdjacentTaskFragment() == targetsParent;
    }

    public void changeRequestedOrientationIfPossible(int requestedOrientation) {
        if (VivoMwUtils.IS_TABLET && !"tv.danmaku.bili".equals(this.mActivityRecord.packageName) && this.mActivityRecord.mIsFullScreenVideoInLandscape && ActivityInfo.isFixedOrientationLandscape(requestedOrientation) && this.mActivityRecord.inVivoMagicWindowingMode()) {
            this.mActivityRecord.setOrientation(4);
        }
    }

    public void finishActivityForMultiLandscape(ActivityRecord finishActivity, String finishReason) {
        if (finishActivity != null && VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).finishActivityForMultiLandscape(finishActivity, finishReason);
        }
    }

    public boolean isFinishCancelForMultiLands(ActivityRecord finishActivity) {
        if (finishActivity != null && VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).isFinishCancelForMultiLands(finishActivity);
        }
        return false;
    }

    public boolean resizeSpecialVideoForMultiLandscape(ActivityRecord activityRecord, int[] requestedOrientation) {
        if (activityRecord == null || VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) == null || !VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).resizeSpecialVideoForMultiLandscape(activityRecord, requestedOrientation)) {
            return false;
        }
        VSlog.i(TAG, "resizeSpecialVideoForMultiLandscape, ar:" + activityRecord + ", returnOrientation:" + requestedOrientation[0]);
        return true;
    }

    public int getOrientationForMultiLandscape(ActivityRecord ar, int defaultValue) {
        if (ar != null && VivoMultiLandsWindowService.getInstance(ar.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(ar.getDisplayId()).getOrientationForMultiLandscape(ar, defaultValue);
        }
        return defaultValue;
    }

    public boolean isFullScreenActivityForMultiLandscape(ActivityRecord ar) {
        if (ar != null && VivoMultiLandsWindowService.getInstance(ar.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(ar.getDisplayId()).isFullScreenActivity(ar);
        }
        return true;
    }

    public boolean isMiddleActivityForMultiLandscape() {
        if (this.mActivityRecord != null && VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).isMiddle(this.mActivityRecord);
        }
        return false;
    }

    public void setBoundsForMultiLands(ActivityRecord currentActivity, Rect newBounds) {
        VivoMultiLandsWindowService vivoMLService = VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId());
        if (vivoMLService != null) {
            vivoMLService.setBoundsForMultiLands(currentActivity, newBounds);
        }
    }

    public boolean isMasterOrSlaveForMultiLands(ActivityRecord r) {
        if (r == null || !VivoMwUtils.isEnabled(r.getDisplayId()) || VivoMultiLandsWindowService.getInstance(r.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(r.getDisplayId()).isSlave(r) || VivoMultiLandsWindowService.getInstance(r.getDisplayId()).isMaster(r);
    }

    public void removeStartingWindowIfNeeded(ActivityRecord activity, boolean firstWindowDrawn) {
        if (activity != null && VivoMultiLandsWindowService.getInstance(activity.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(activity.getDisplayId()).removeStartingWindowForMultiLandscape(activity, firstWindowDrawn);
        }
    }

    public boolean needStartingWindowForTransferToAttachPage(ActivityRecord ar, boolean windowIsTranslucent) {
        if (ar != null && VivoMultiLandsWindowService.getInstance(ar.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(ar.getDisplayId()).needStartingWindowForTransferToAttachPage(ar, windowIsTranslucent);
        }
        return false;
    }

    public void transferStartingWindowForMultiLands() {
        ActivityRecord topAr;
        VivoMultiLandsWindowService vivoMLService = VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId());
        if (VivoMwUtils.ENABLED && vivoMLService != null && this.mActivityRecord.mStartingData != null && vivoMLService.isAttachedPage(this.mActivityRecord) && this.mActivityRecord.getTask() != null && (topAr = this.mActivityRecord.getTask().topRunningActivity()) != null && vivoMLService.isMainPage(topAr) && !topAr.firstWindowDrawn) {
            VSlog.i(TAG, "transferStartingWindow from " + this.mActivityRecord + ",to " + topAr);
            topAr.transferStartingWindow(this.mActivityRecord);
        }
    }

    public void onStartingWindowAttached(WindowState startingWindow) {
        if (this.mActivityRecord == null || VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) == null) {
            return;
        }
        VivoMultiLandsWindowService mws = VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId());
        mws.removeDividerForStartingWindowIfNeed(this.mActivityRecord, startingWindow);
    }

    public void onStartingSurfaceAdded(TaskSnapshot snapshot, int type) {
        if (this.mActivityRecord == null || VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) == null) {
            return;
        }
        VivoMultiLandsWindowService mws = VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId());
        mws.removeDividerForStartingSurfaceIfNeed(this.mActivityRecord, snapshot, type);
    }

    public boolean isVirtualDeviceForMultilands(int displayId) {
        if (!VivoMwUtils.isEnabled(displayId) || VivoMultiLandsWindowService.getInstance(displayId) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(displayId).isVirtualDevice();
    }

    public boolean allowPassthroughForMultiLands(ActivityRecord activity, ActivityRecord activityBelow, boolean allowPassthrough) {
        if (activity != null && VivoMwUtils.isEnabled(activity.getDisplayId()) && VivoMultiLandsWindowService.getInstance(activity.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(activity.getDisplayId()).allowPassthroughInputForMultiLands(activity, activityBelow, allowPassthrough);
        }
        return false;
    }

    public boolean inTopDoubleWindowMultiLands() {
        if (this.mActivityRecord != null && VivoMwUtils.isEnabled(this.mActivityRecord.getDisplayId()) && VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).inTopDoubleWindow(this.mActivityRecord);
        }
        return false;
    }

    public void restoreArSurfaceWhenDisplayChanged() {
        if (this.mActivityRecord != null && VivoMwUtils.isEnabled(this.mActivityRecord.getDisplayId()) && VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).lambda$restoreSurfaceWhenDisplayChanged$39(this.mActivityRecord);
        }
    }

    public ActivityRecord getActivityRecordBesideForMw() {
        if (this.mActivityRecord != null && VivoMwUtils.isEnabled(this.mActivityRecord.getDisplayId()) && VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).getActivityRecordBeside(this.mActivityRecord);
        }
        return null;
    }

    public void updateMultiLandsUIForAppDied(ActivityRecord activity) {
        if (VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).updateMultiLandsUIForAppDied(activity);
        }
    }

    public boolean isChildProcessNotRunnStratingWindowTypeNone(String mainProcessName, String childProcessName, boolean isProcessRunning, ActivityRecord currenAr) {
        if (!VivoMwUtils.isEnabled(this.mActivityRecord.getDisplayId()) || VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).isChildProcessNotRunnStratingWindowTypeNone(mainProcessName, childProcessName, isProcessRunning, currenAr);
    }

    public void moveSingleTaskToFrontForMultiLands(ActivityRecord ar) {
        if (VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null) {
            VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).moveSingleTaskToFrontForMultiLands(ar);
        }
    }

    public boolean shouldSkipRelaunchForMultiLands(Configuration lastReportedConfig, int changes) {
        if (VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) != null) {
            return VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).shouldSkipRelaunchForMultiLands(this.mActivityRecord, lastReportedConfig, changes);
        }
        return false;
    }

    public void onFirstWindowDrawn(WindowState win) {
        if (!VivoMwUtils.isEnabled(this.mActivityRecord.getDisplayId()) || VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) == null) {
            return;
        }
        VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).onFirstWindowDrawn(this.mActivityRecord, win);
    }

    public boolean isNotYetVisibleForMultiLand(ActivityRecord activity) {
        if (!VivoMwUtils.isEnabled(activity.getDisplayId()) || VivoMultiLandsWindowService.getInstance(activity.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(activity.getDisplayId()).isNotYetVisibleForMultiLand(activity);
    }

    public long getMoveToFrontAterAnimForMultiland() {
        return this.mMoveToFrontAterAnimForMultiland;
    }

    public void setMoveToFrontAterAnimForMultiland(long moveToFrontAterAnimForMultiland) {
        this.mMoveToFrontAterAnimForMultiland = moveToFrontAterAnimForMultiland;
    }

    public void resetTaskResumeActivityForMultiLands() {
        if (!VivoMwUtils.isEnabled(this.mActivityRecord.getDisplayId()) || VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) == null) {
            return;
        }
        VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).resetTaskResumeActivityForMultiLands(this.mActivityRecord);
    }

    public boolean skipCollectingWhenDiedAlreadyInVirtual(Transition transition, ActivityRecord collecting) {
        if (collecting == null) {
            return false;
        }
        Slog.d(TAG, "skipCollectingWhenDiedAlreadyInVirtual. collecting=" + collecting + ", collecting.getDisplayId()=" + collecting.getDisplayId());
        if (!VivoMwUtils.isEnabled(collecting.getDisplayId()) || VivoMultiLandsWindowService.getInstance(collecting.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(collecting.getDisplayId()).skipCollectingWhenDiedAlreadyInVirtual(transition, collecting);
    }

    public boolean containsDismissKeyguardWindowForEmbedding() {
        ActivityRecord adjustAr = (ActivityRecord) Optional.ofNullable(this.mActivityRecord.getTaskFragment()).map(new Function() { // from class: com.android.server.wm.VivoActivityRecordImpl$$ExternalSyntheticLambda2
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return ((TaskFragment) obj).getAdjacentTaskFragment();
            }
        }).map(new Function() { // from class: com.android.server.wm.VivoActivityRecordImpl$$ExternalSyntheticLambda3
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return ((TaskFragment) obj).getTopActivity(false, true);
            }
        }).orElse(null);
        return adjustAr != null && isDismissKeyguardAr(this.mActivityRecord) && isDismissKeyguardAr(adjustAr);
    }

    private boolean isDismissKeyguardAr(ActivityRecord ar) {
        if (ar.isRelaunching()) {
            return ar.getLastContainsDismissKeyguardWindow();
        }
        for (int i = ar.mChildren.size() - 1; i >= 0; i--) {
            if ((((WindowState) ar.mChildren.get(i)).mAttrs.flags & 4194304) != 0) {
                return true;
            }
        }
        return false;
    }

    public void finishActivityResults(String shortComponentName) {
        if (PASSWORD_ACTIVITY.contains(shortComponentName) && getInterceptedResultRecord() != null && getInterceptedResultTo() != null) {
            this.mActivityRecord.resultTo = getInterceptedResultRecord();
            this.mActivityRecord.resultWho = getInterceptedResultWho();
            this.mActivityRecord.requestCode = getInterceptedRequestCode();
            if (ActivityTaskManagerDebugConfig.DEBUG_RESULTS) {
                VSlog.i(TAG, "PasswordActivity finish and change result to " + this.mActivityRecord.resultTo + " who=" + this.mActivityRecord.resultWho + " req=" + this.mActivityRecord.requestCode);
            }
            setInterceptedResultValue(null, null, null, -1, -1, null, null);
        }
    }

    public ComponentName getActivityComponent() {
        return this.mActivityRecord.mActivityComponent;
    }

    public IBinder getActivityToken() {
        return this.mActivityRecord.token;
    }

    public WindowProcessController getApp() {
        return this.mActivityRecord.app;
    }

    public int getUidForPublic() {
        return this.mActivityRecord.getUid();
    }

    public void loadInfoFromTheme(AttributeCache.Entry ent) {
        if (ent != null) {
            this.mIsTranslucent = ent.array.getBoolean(5, false);
            this.mHasWallpaper = ent.array.getBoolean(14, false);
        }
    }

    public boolean isWindowOpaque() {
        return (this.mIsTranslucent || this.mHasWallpaper) ? false : true;
    }

    public int getPidForPublic() {
        return this.mActivityRecord.getPid();
    }

    public boolean shouldUseSnapshot(TaskSnapshot snapshot) {
        VivoMultiLandsWindowService mLandService;
        ActivityRecord activityRecordBeside;
        int targetRotation;
        if (IVivoWmsFoldUiUtil.FUNCENABLED && this.mActivityRecord.inFoldRatioWindowingMode()) {
            int rotation = this.mActivityRecord.mDisplayContent.rotationForActivityInDifferentOrientation(this.mActivityRecord);
            int displayRotation = this.mActivityRecord.mDisplayContent.getRotation();
            int snapRotation = snapshot.getRotation();
            if (rotation != -1) {
                targetRotation = rotation;
            } else {
                targetRotation = displayRotation;
            }
            boolean mayRotate = (targetRotation == displayRotation || snapRotation != targetRotation || ((targetRotation - displayRotation) + 4) % 2 == 0) ? false : true;
            if (mayRotate) {
                VSlog.d(TAG, "not use snap for mayRotate,  rotation=" + rotation + " displayRotation=" + displayRotation + " snapRotation=" + snapRotation + " targetRotation=" + targetRotation + "appWin = " + this.mActivityRecord);
                return false;
            }
        }
        boolean containSecureWindow = this.mActivityRecord.forAllWindows(new ToBooleanFunction() { // from class: com.android.server.wm.VivoActivityRecordImpl$$ExternalSyntheticLambda4
            public final boolean apply(Object obj) {
                return VivoActivityRecordImpl.lambda$shouldUseSnapshot$1((WindowState) obj);
            }
        }, true) || this.mActivityRecord.mDisplayContent.forAllImeWindows(new ToBooleanFunction() { // from class: com.android.server.wm.VivoActivityRecordImpl$$ExternalSyntheticLambda5
            public final boolean apply(Object obj) {
                return VivoActivityRecordImpl.lambda$shouldUseSnapshot$2((WindowState) obj);
            }
        }, true);
        boolean isCamera = "com.android.camera".equals(this.mActivityRecord.packageName);
        if (!containSecureWindow && this.mActivityRecord.inVivoMagicWindowingMode() && (mLandService = VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId())) != null && (activityRecordBeside = mLandService.getActivityRecordBeside(this.mActivityRecord)) != null && (containSecureWindow = containSecureWindow(activityRecordBeside))) {
            VSlog.d(TAG, "shouldUseSnapshot, activity beside containSecureWindow:" + activityRecordBeside);
        }
        if (WindowManagerDebugConfig.DEBUG_SNAPSHOT_STARTING_WINDOW && !isCamera && 0 == 0 && !containSecureWindow) {
            if (WindowManagerDebugConfig.DEBUG_DISPLAY) {
                VSlog.d(TAG, "useSnapshotStartingWindow.");
            }
            return true;
        }
        if (WindowManagerDebugConfig.DEBUG_DISPLAY) {
            VSlog.d(TAG, "Not useSnapshotStartingWindow, appWin = " + this.mActivityRecord + ", due to , isCamera = " + isCamera + ", globalConfigurationChanged=false, containSecureWindow = " + containSecureWindow);
        }
        return false;
    }

    static /* synthetic */ boolean lambda$shouldUseSnapshot$1(WindowState w) {
        if (w.isSecureLocked()) {
            VSlog.d(TAG, "Not useSnapshotStartingWindow because of secure window: " + w);
            return true;
        }
        return false;
    }

    static /* synthetic */ boolean lambda$shouldUseSnapshot$2(WindowState w) {
        if (w.mViewVisibility == 0 && w.isSecureLocked()) {
            VSlog.d(TAG, "Not useSnapshotStartingWindow because of secure ime window: " + w);
            return true;
        }
        return false;
    }

    public boolean isFrozenProcess(WindowProcessController app, PrintWriter pw) {
        if (app != null && app.isFrozen()) {
            if (pw != null && app.mInfo != null && app.mInfo.packageName != null) {
                pw.println("\n** this package: " + app.mInfo.packageName + " has been frozen **");
                return true;
            }
            return true;
        }
        return false;
    }

    public boolean containSecureWindow(ActivityRecord activityRecord) {
        WindowState mainWindow = activityRecord.findMainWindow(false);
        return (mainWindow == null || (mainWindow.mAttrs.flags & 8192) == 0) ? false : true;
    }

    public void onCheckTopAppChanged() {
        if (this.mSnapshotWin != null) {
            this.mSnapshotWin.onCheckTopAppChanged();
        }
    }

    public boolean fastUnlockAddOpeningApps(AppTransition appTransition, boolean visible, DisplayContent displayContent) {
        if (!visible || this.mSnapshotWin == null || !this.mSnapshotWin.snapshotWinIsVisible() || appTransition == null || displayContent == null) {
            return false;
        }
        int transit = appTransition.getFirstAppTransition();
        if (!AppTransition.isKeyguardGoingAwayTransitOld(transit) && transit != 7) {
            return false;
        }
        VSlog.d(TAG, "fastUnlockAddOpeningApps " + this.mActivityRecord);
        displayContent.mOpeningApps.add(this.mActivityRecord);
        this.mActivityRecord.mEnteringAnimation = true;
        return true;
    }

    public void releaseActivityBoost(final int handler) {
        if (this.mPerf != null && handler > 0) {
            PerfThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoActivityRecordImpl$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$releaseActivityBoost$3(handler);
                }
            });
        } else if (handler > 0) {
            Slog.w(TAG, "activity didn't release as expected");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$releaseActivityBoost$3(int handler) {
        this.mPerf.perfLockReleaseHandler(handler);
    }

    public int acquireActivityBoost(String packageName) {
        if (this.mPerf == null) {
            return -1;
        }
        int handler = this.mPerf.perfHint(4225, packageName, -1, 1);
        return handler;
    }

    public boolean getWeiboCameraState() {
        return this.mIsWeiboUseCamera;
    }

    private ApplicationInfo getAppInfo() {
        ApplicationInfo applicationInfo;
        synchronized (VivoActivityRecordImpl.class) {
            try {
            } catch (Exception e) {
                VSlog.e(TAG, "load meta-data rotate app fail", e);
            }
            if (this.mAppInfo == null) {
                this.mAppInfo = this.mAtmService.mContext.getPackageManager().getApplicationInfo(this.mActivityRecord.packageName, 128);
                applicationInfo = this.mAppInfo;
            } else {
                applicationInfo = this.mAppInfo;
            }
        }
        return applicationInfo;
    }

    private boolean supportRotateInMetaDataForVivoApp() {
        if (!isFoldableBigDefaultDisplayAndFullScreenMode()) {
            return false;
        }
        try {
            ApplicationInfo appInfo = getAppInfo();
            if (appInfo != null && appInfo.metaData != null) {
                if (appInfo.metaData.getBoolean("support_vivo_foldable_rotate", false)) {
                    return true;
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "load meta-data rotate app fail");
        }
        return false;
    }

    public boolean foldableIgnoreAppRotation() {
        ApplicationInfo appInfo;
        boolean supportCameraRotate;
        if (!isFoldableBigDefaultDisplayAndFullScreenMode()) {
            return false;
        }
        int orientation = this.mActivityRecord.getOverrideOrientation();
        boolean isPadDragFullMode = IVivoRatioControllerUtils.PAD_DEVICE_SUPPORT && this.mActivityRecord.getTask() != null && this.mActivityRecord.getTask().inMultiLandsDragFullMode();
        if (!ActivityInfo.isFixedOrientationLandscape(orientation) && !ActivityInfo.isFixedOrientationPortrait(orientation) && !isPadDragFullMode) {
            return false;
        }
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT) {
            for (String activityName : VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLD_CAMERA_NOT_ROTATE)) {
                if (activityName.equals(this.mActivityComponent.flattenToShortString())) {
                    return false;
                }
            }
        }
        if (IVivoRatioControllerUtils.PAD_DEVICE_SUPPORT) {
            for (String activityName2 : VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_PAD_CAMERA_NOT_ROTATE)) {
                if (activityName2.equals(this.mActivityComponent.flattenToShortString())) {
                    return false;
                }
            }
        }
        if (this.mActivityComponent.flattenToShortString().contains("com.tencent.mm/.plugin.appbrand.ui.AppBrandUI") || this.mActivityComponent.flattenToShortString().contains("com.tencent.mm/.plugin.appbrand.launching.AppBrandLaunchProxyUI") || this.mActivityComponent.flattenToShortString().contains("com.tencent.mm/.plugin.appbrand.ui.AppBrandPluginUI")) {
            return false;
        }
        boolean isWeiboComponent = "com.sina.weibo/.MainTabActivity".equals(this.mActivityComponent.flattenToShortString());
        boolean isUsingCamera = this.mActivityRecord.getDisplayContent().getDisplayPolicy().getRefreshRatePolicy().isAppUsingCamer(this.mActivityRecord.packageName);
        try {
            appInfo = getAppInfo();
            supportCameraRotate = (appInfo == null || appInfo.metaData == null || !appInfo.metaData.getBoolean("support_vivo_foldable_camera_rotate", false)) ? false : true;
        } catch (Exception e) {
            VSlog.e(TAG, "load meta-data rotate app fail");
        }
        if (isUsingCamera && !supportCameraRotate && appInfo != null && !appInfo.isSystemApp() && !appInfo.isUpdatedSystemApp()) {
            synchronized (VivoActivityRecordImpl.class) {
                if (isWeiboComponent) {
                    this.mActivityRecord.mWmService.mH.removeCallbacks(this.mUpdateRotationInWeibo);
                    this.mIsWeiboUseCamera = true;
                } else {
                    this.mIsUsingCamera = true;
                    this.mActivityRecord.mWmService.mH.removeCallbacks(this.mNotUpdateRotationCameraOpen);
                    this.mActivityRecord.mWmService.mH.postDelayed(this.mNotUpdateRotationCameraOpen, 1500L);
                }
            }
            return false;
        }
        if (this.mIsWeiboUseCamera && isWeiboComponent) {
            this.mActivityRecord.mWmService.mH.removeCallbacks(this.mUpdateRotationInWeibo);
            this.mActivityRecord.mWmService.mH.postDelayed(this.mUpdateRotationInWeibo, 500L);
            return false;
        }
        if (this.mIsUsingCamera) {
            return false;
        }
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT && appInfo != null && appInfo.metaData != null && appInfo.metaData.getBoolean("support_vivo_foldable_rotate", false)) {
            return true;
        }
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT) {
            for (String app : VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLDABLE_ROTATION_LIST)) {
                if (app.equals(this.mActivityRecord.packageName) && !this.mIsWeiboUseCamera) {
                    return true;
                }
            }
        }
        if (IVivoRatioControllerUtils.PAD_DEVICE_SUPPORT) {
            if (AdaptiveUiManager.getInstance().isAppAdaptived(this.mActivityRecord.packageName)) {
                return true;
            }
            for (String app2 : VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_PAD_ROTATION_LIST)) {
                if (app2.equals(this.mActivityRecord.packageName)) {
                    return true;
                }
            }
            return isPadDragFullMode && !isNeedSkipIgnoreAppRotationSpec();
        }
        return false;
    }

    private boolean isNeedSkipIgnoreAppRotationSpec() {
        if (!VivoMwUtils.isEnabled(this.mActivityRecord.getDisplayId()) || VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()) == null) {
            return false;
        }
        return VivoMultiLandsWindowService.getInstance(this.mActivityRecord.getDisplayId()).isNeedSkipIgnoreAppRotation(this.mActivityRecord);
    }

    public boolean foldSpecialAppRotationForcePort() {
        if (!isFoldableBigDefaultDisplayAndFullScreenMode()) {
            return false;
        }
        boolean inRotationList = false;
        boolean inCameraList = false;
        boolean isRequestedBehind = this.mActivityRecord.getOverrideOrientation() == 3;
        Iterator<String> it = VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLDABLE_ROTATION_LIST).iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            String app = it.next();
            if (app.equals(this.mActivityRecord.packageName)) {
                inRotationList = true;
                break;
            }
        }
        Iterator<String> it2 = VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_PAD_ROTATION_LIST).iterator();
        while (true) {
            if (!it2.hasNext()) {
                break;
            }
            String app2 = it2.next();
            if (app2.equals(this.mActivityRecord.packageName)) {
                inRotationList = true;
                break;
            }
        }
        Iterator<String> it3 = VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLD_CAMERA_NOT_ROTATE).iterator();
        while (true) {
            if (!it3.hasNext()) {
                break;
            }
            String activityName = it3.next();
            if (activityName.equals(this.mActivityComponent.flattenToShortString())) {
                inCameraList = true;
                break;
            }
        }
        if (!inRotationList || !inCameraList || !isRequestedBehind) {
            return false;
        }
        VSlog.d(TAG, this.mActivityRecord + " is requesting behind and force portrait in camera list");
        return true;
    }

    public void updateFoldUniqueIdForActivity(DisplayContent dc) {
        if (dc != null && dc.isDefaultDisplay) {
            if (this.mActivityRecord.getDisplayContent() == null || !this.mActivityRecord.getDisplayContent().isDefaultDisplay) {
                this.mLastUniqueId = dc.mCurrentUniqueDisplayId;
            }
        }
    }

    public boolean foldStateChangeSkipRelaunch() {
        if (!IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT) {
            return false;
        }
        DisplayContent dc = this.mActivityRecord.getDisplayContent();
        if (!dc.isDefaultDisplay) {
            return false;
        }
        if ((this.mActivityRecord.getWindowingMode() != 0 && this.mActivityRecord.getWindowingMode() != 1 && this.mActivityRecord.getWindowingMode() != 92) || dc.mCurrentUniqueDisplayId.equals(this.mLastUniqueId)) {
            return false;
        }
        this.mLastUniqueId = dc.mCurrentUniqueDisplayId;
        for (String app : VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLD_STATE_CHANGE_SKIP_RELAUNCH_LIST)) {
            if (app.equals(this.mActivityRecord.packageName)) {
                return true;
            }
        }
        if (VivoWmsConfigManager.getInstance().getFoldStateChangeSkipActivityRelaunchList().contains(this.mActivityRecord.mActivityComponent.getClassName())) {
            return true;
        }
        String skipRelaunchPkg = SystemProperties.get("debug.vivo.foldStateSkipRelaunch", (String) null);
        if (skipRelaunchPkg == null || !skipRelaunchPkg.equals(this.mActivityRecord.packageName)) {
            return false;
        }
        VSlog.d(TAG, this.mActivityRecord.packageName + " is debugged to fold state change skip relaunch");
        return true;
    }

    public Configuration foldChangeToAdjustConfigInRotationList(Configuration overrideConfig) {
        if (this.mActivityRecord == null || this.mActivityRecord.mDisplayContent == null || this.mActivityRecord.info == null || this.mActivityRecord.info.applicationInfo.isSystemApp() || this.mActivityRecord.info.applicationInfo.isUpdatedSystemApp() || supportRotateInMetaDataForVivoApp() || !foldableIgnoreAppRotation()) {
            return overrideConfig;
        }
        int orientation = this.mActivityRecord.getOverrideOrientation();
        DisplayContent displayContent = this.mActivityRecord.mDisplayContent;
        Configuration modifyConfig = new Configuration(overrideConfig);
        ActivityRecord lastOrientationSource = displayContent.getLastOrientationSource();
        boolean arIsOrientationSource = (lastOrientationSource == null || lastOrientationSource.asActivityRecord() == null || lastOrientationSource != this.mActivityRecord) ? false : true;
        boolean changeToAdjustPortConfig = ActivityInfo.isFixedOrientationPortrait(orientation) && arIsOrientationSource;
        boolean changeToAdjustLandConfig = ActivityInfo.isFixedOrientationLandscape(orientation) && arIsOrientationSource;
        boolean isPadDragFullMode = IVivoRatioControllerUtils.PAD_DEVICE_SUPPORT && this.mActivityRecord.getTask() != null && this.mActivityRecord.getTask().inMultiLandsDragFullMode();
        if (changeToAdjustPortConfig || isPadDragFullMode) {
            modifyConfig.orientation = 1;
            modifyConfig.windowConfiguration.setRotation(orientation == 9 ? 2 : 0);
            VSlog.d(TAG, "modify port config to activity, " + this.mActivityRecord + " config=" + modifyConfig + " Caller=" + Debug.getCallers(5));
            return modifyConfig;
        }
        if (!changeToAdjustLandConfig) {
            return overrideConfig;
        }
        modifyConfig.orientation = 2;
        modifyConfig.windowConfiguration.setRotation(orientation == 8 ? 3 : 1);
        VSlog.d(TAG, "modify land config to activity, " + this.mActivityRecord + " config=" + modifyConfig + " Caller=" + Debug.getCallers(5));
        return modifyConfig;
    }

    public boolean isFoldChangingOrientation() {
        if (this.mActivityRecord == null || this.mActivityRecord.appToken == null || this.mActivityRecord.mDisplayContent == null || this.mActivityRecord.info == null || this.mActivityRecord.info.applicationInfo.isSystemApp() || this.mActivityRecord.info.applicationInfo.isUpdatedSystemApp() || supportRotateInMetaDataForVivoApp()) {
            return false;
        }
        int orientation = this.mActivityRecord.getOverrideOrientation();
        return ActivityInfo.isFixedOrientationPortrait(orientation) ? this.mActivityRecord.getConfiguration().orientation != 1 : ActivityInfo.isFixedOrientationLandscape(orientation) && this.mActivityRecord.getConfiguration().orientation != 2;
    }

    public boolean foldRotationForceRelaunch(int changes) {
        if (!isFoldableBigDefaultDisplayAndFullScreenMode()) {
            return false;
        }
        boolean inFoldRotateRelaunchAppList = false;
        boolean inFoldRotationAppList = false;
        Iterator<String> it = VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLD_ROTATE_RELAUNCH_LIST).iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            String app = it.next();
            if (app.equals(this.mActivityRecord.packageName)) {
                inFoldRotateRelaunchAppList = true;
                break;
            }
        }
        Iterator<String> it2 = VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLDABLE_ROTATION_LIST).iterator();
        while (true) {
            if (!it2.hasNext()) {
                break;
            }
            String app2 = it2.next();
            if (app2.equals(this.mActivityRecord.packageName)) {
                inFoldRotationAppList = true;
                break;
            }
        }
        return inFoldRotateRelaunchAppList && inFoldRotationAppList && (changes & 128) != 0;
    }

    public boolean foldRotationForceNotRelaunch(int changes) {
        if (!isFoldableBigDefaultDisplayAndFullScreenMode()) {
            return false;
        }
        boolean inFoldRotateNotRelaunchAppList = false;
        boolean inFoldRotationAppList = false;
        Iterator<String> it = VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLD_ROTATE_NOT_RELAUNCH_LIST).iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            String app = it.next();
            if (app.equals(this.mActivityRecord.packageName)) {
                inFoldRotateNotRelaunchAppList = true;
                break;
            }
        }
        Iterator<String> it2 = VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLDABLE_ROTATION_LIST).iterator();
        while (true) {
            if (!it2.hasNext()) {
                break;
            }
            String app2 = it2.next();
            if (app2.equals(this.mActivityRecord.packageName)) {
                inFoldRotationAppList = true;
                break;
            }
        }
        return inFoldRotateNotRelaunchAppList && inFoldRotationAppList && (changes & 128) != 0;
    }

    private boolean isFoldableBigDefaultDisplayAndFullScreenMode() {
        if (IVivoRatioControllerUtils.FOLDABLE_OR_PAD && this.mActivityRecord.getDisplayContent() != null && this.mActivityRecord.getDisplayContent().isDefaultDisplay && !this.mActivityRecord.getDisplayContent().isDefaultDisplaySecondScreen()) {
            return this.mActivityRecord.getWindowingMode() == 0 || this.mActivityRecord.getWindowingMode() == 1;
        }
        return false;
    }

    public int getFlipAppOrientation() {
        if ("com.android.camera".equals(this.mActivityRecord.packageName)) {
            return 4;
        }
        if ("com.tencent.mm".equals(this.mActivityRecord.packageName)) {
            String component = this.mActivityComponent.flattenToShortString();
            boolean isLandMMRecordUI = component.contains("com.tencent.mm/.plugin.recordvideo.activity.MMRecordUI") && this.mActivityRecord.resultTo != null && (this.mActivityRecord.resultTo.mActivityComponent.flattenToShortString().contains("FinderPostRouterUI") || this.mActivityRecord.resultTo.mActivityComponent.flattenToShortString().contains("SettingSnsBackgroundUI"));
            boolean isPortMMRecordUI = component.contains("com.tencent.mm/.plugin.recordvideo.activity.MMRecordUI") && (this.mActivityRecord.resultTo == null || !isLandMMRecordUI);
            if (isLandMMRecordUI || component.contains("com.tencent.mm/.plugin.voip.ui.VideoActivity") || component.contains("com.tencent.mm/.plugin.finder.feed.ui.FinderLiveAnchorWithoutAffinityUI") || component.contains("com.tencent.mm/.plugin.multitalk.ui.MultiTalkMainUI") || component.contains("com.tencent.mm/.plugin.finder.feed.ui.FinderLiveAnchorAffinityUI")) {
                return 0;
            }
            if (component.contains("com.tencent.mm/.plugin.account.ui.LoginVoiceUI") || component.contains("com.tencent.mm/.plugin.webview.ui.tools.MMWebViewUI") || component.contains("com.tencent.mm/.plugin.setting.ui.setting.ColorfulSelfQRCodeUI") || component.contains("com.tencent.mm/.plugin.voiceprint.ui.VoiceLoginUI") || component.contains("com.tencent.mm/.plugin.voiceprint.ui.VoiceCreateUI") || component.contains("com.tencent.mm/.plugin.finder.nearby.NearbyUI") || component.contains("com.tencent.mm/.plugin.pwdgroup.ui.FacingCreateChatRoomAllInOneUI") || component.contains("com.tencent.mm/.plugin.radar.ui.RadarSearchUI") || component.contains("com.tencent.mm/.plugin.topstory.ui.home.TopStoryHomeUI")) {
                return 12;
            }
            if (isPortMMRecordUI || component.contains("com.tencent.mm/.plugin.finder.ui.FinderHomeAffinityUI") || component.contains("com.tencent.mm/.plugin.scanner.ui.BaseScanUI") || component.contains("com.tencent.mm/.plugin.flash.FaceFlashUI")) {
                return 1;
            }
            if (component.contains("com.tencent.mm/.plugin.appbrand.ui.AppBrandUI") || component.contains("com.tencent.mm/.plugin.appbrand.launching.AppBrandLaunchProxyUI") || component.contains("com.tencent.mm/.plugin.appbrand.ui.AppBrandPluginUI") || component.contains("com.tencent.mm/.plugin.setting.ui.setting.SettingsAliasUI") || component.contains("com.tencent.mm/.plugin.setting.ui.setting.SettingsModifyPatSuffixUI") || component.contains("com.tencent.mm/.plugin.shake.ui.ShakeReportUI") || component.contains("com.tencent.mm/.plugin.finder.nearby.newlivesquare.FinderLiveSquareNewEntranceUI") || component.contains("com.tencent.mm/.framework.app.UIPageFragmentActivity") || component.contains("com.tencent.mm/.plugin.collect.ui.WalletCollectQrCodeUI") || component.contains("com.tencent.mm/.plugin.mall.ui.MallIndexUIv2") || component.contains("com.tencent.mm/.plugin.wallet.wecoin.ui.WeCoinRechargeView") || component.contains("com.tencent.mm/.plugin.finder.feed.ui.FinderLiveVisitorWithoutAffinityUI") || component.contains("com.tencent.mm/.plugin.game.ui.chat_tab.GameWebTabUI") || component.contains("com.tencent.mm/.plugin.finder.ui.FinderShareFeedRelUI") || component.contains("com.tencent.mm/.plugin.finder.feed.ui.FinderProfileTimeLineUI") || component.contains("com.tencent.mm/.plugin.luckymoney.ui.LuckyMoneyPrepareUI") || component.contains("com.tencent.mm/.plugin.remittance.ui.RemittanceUI") || component.contains("com.tencent.mm/.ui.chatting.gallery.ImageGalleryUI") || component.contains("com.tencent.mm/.plugin.walletlock.gesture.ui.GestureGuardLogicUI") || component.contains("com.tencent.mm/.plugin.finder.nearby.live.square.find.FinderLiveFindPageUI") || component.contains("com.tencent.mm/.plugin.webview.ui.tools.WebViewDownloadUI")) {
                if (ActivityInfo.isFixedOrientationLandscape(this.mActivityRecord.getOverrideOrientation())) {
                    return 11;
                }
                return ActivityInfo.isFixedOrientationPortrait(this.mActivityRecord.getOverrideOrientation()) ? 12 : 2;
            }
            return 2;
        }
        for (String app : VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FLIP_ROTATION_LIST)) {
            if (app.equals(this.mActivityRecord.packageName)) {
                if (ActivityInfo.isFixedOrientationLandscape(this.mActivityRecord.getOverrideOrientation())) {
                    return 11;
                }
                if (ActivityInfo.isFixedOrientationPortrait(this.mActivityRecord.getOverrideOrientation())) {
                    return 12;
                }
            }
        }
        return this.mActivityRecord.getOverrideOrientation();
    }

    private float getPadFoldFullRatio(Context mContext) {
        float mWidth = mContext.getResources().getDisplayMetrics().widthPixels;
        float mHeight = mContext.getResources().getDisplayMetrics().heightPixels;
        if (mWidth == 0.0f || mHeight == 0.0f) {
            return 0.0f;
        }
        float ratio = mWidth > mHeight ? mWidth / mHeight : mHeight / mWidth;
        return ratio;
    }

    public boolean skipRelaunchForThirdApps(WindowProcessController app, String configChanges, String pkgName, Intent intent) {
        if (configChanges != null && (((!app.mInfo.isSystemApp() && !app.mInfo.isUpdatedSystemApp()) || "com.chaozh.iReader".equals(pkgName)) && configChanges.contains("CONFIG_KEYBOARD"))) {
            VSlog.d(TAG, "skipRelaunchForThirdApps for CONFIG_KEYBOARD = " + intent.getComponent().flattenToShortString());
            return true;
        }
        if (IVivoRatioControllerUtils.PAD_DEVICE_SUPPORT && VivoWmsConfigManager.getInstance().getPadRotationChangeSkipRelaunchList().contains(pkgName)) {
            VSlog.d(TAG, "skipRelaunchForThirdApps for pad rotation change = " + pkgName);
            return true;
        }
        if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT) {
            if (!configChanges.contains("CONFIG_ORIENTATION") || !this.mActivityRecord.mActivityComponent.getClassName().equals("com.tmri.app.ui.activity.main.MainTabHostNewActivity")) {
                return intent.getComponent().flattenToShortString().contains("plugin.webview.ui.tools.MMWebViewUI");
            }
            VSlog.d(TAG, "Fold skipRelaunchForThirdApps for CONFIG_ORIENTATION changes = " + this.mActivityRecord.mActivityComponent.getClassName());
            return true;
        }
        return false;
    }

    public boolean appOrientationForcePortForPad() {
        if (IVivoRatioControllerUtils.PAD_DEVICE_SUPPORT && VivoWmsConfigManager.getInstance().getPadRotationForcePortList().contains(this.mActivityRecord.packageName)) {
            VSlog.d(TAG, "appOrientationForcePortForPad  = " + this.mActivityRecord.packageName);
            return true;
        }
        return false;
    }

    public void setActivityStarting(boolean inStarting) {
        this.mInActivityStartingForSplit = inStarting;
    }

    public boolean inActivityStarting() {
        return this.mInActivityStartingForSplit;
    }

    public void setBeforeEnterSplitConfiguration(Configuration configuration) {
        if (this.mBeforeEnterSplitConfig == null && configuration != null && configuration.windowConfiguration.getBounds() != null && !configuration.windowConfiguration.getBounds().isEmpty()) {
            int activityOrientation = this.mActivityRecord.getOrientation();
            if (activityOrientation != -2 && activityOrientation != -1) {
                this.mBeforeEnterSplitConfig = new Configuration(configuration);
                return;
            }
            return;
        }
        if (configuration == null) {
            this.mBeforeEnterSplitConfig = null;
        }
    }

    public Configuration getBeforeEnterSplitConfiguration() {
        return this.mBeforeEnterSplitConfig;
    }

    public float getSplitScreenCompatScale() {
        return this.mSplitScreenCompatScale;
    }

    public void updateSplitScreenCompatMode() {
        if (this.mAtmService.getVivoSplitScreenManager() == null) {
            return;
        }
        this.mSplitScreenCompatScale = this.mActivityRecord.inSplitScreenWindowingMode() ? this.mAtmService.getVivoSplitScreenManager().getActivitySplitCompatScale(this.mActivityRecord, this.mSplitCompatScaleBounds) : 1.0f;
        boolean splitCompatMode = (this.mSplitScreenCompatScale == 0.0f || this.mSplitScreenCompatScale == 1.0f) ? false : true;
        boolean splitCompatChanged = this.mActivityRecord.setSplitScreenCompatMode(splitCompatMode);
        if (splitCompatChanged || this.mActivityRecord.inSplitScreenCompatMode()) {
            this.mActivityRecord.forAllWindows(new Consumer() { // from class: com.android.server.wm.VivoActivityRecordImpl$$ExternalSyntheticLambda0
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    VivoActivityRecordImpl.lambda$updateSplitScreenCompatMode$4((WindowState) obj);
                }
            }, false);
        }
        this.mAtmService.getVivoSplitScreenManager().onActivitySplitCompatModeChanged(this.mActivityRecord);
    }

    static /* synthetic */ void lambda$updateSplitScreenCompatMode$4(WindowState w) {
        if (w.mAttrs.type != 3) {
            w.updateGlobalScale();
            w.mLayoutNeeded = true;
        }
    }

    public void resolveSplitScreenCompatMode(Configuration resolvedConfig, Configuration newParentConfiguration) {
        if (this.mActivityRecord.inSplitScreenWindowingMode() && this.mActivityRecord.inSplitScreenCompatMode() && !this.mSplitCompatScaleBounds.isEmpty()) {
            this.mAtmService.getVivoSplitScreenManager().overrideSplitCompatScaleConfig(this.mSplitCompatScaleBounds, resolvedConfig, newParentConfiguration, this.mActivityRecord);
        }
        resolvedConfig.windowConfiguration.setSplitCompatScale(this.mSplitScreenCompatScale);
    }

    public boolean shouldSsModeRelaunch(ActivityRecord ar) {
        ComponentName componentName;
        try {
            ActivityInfo info = ar.info;
            if (((info.applicationInfo.flags & 129) != 0 || AppGlobals.getPackageManager().checkUidSignatures(info.applicationInfo.uid, 1000) == 0) && (componentName = info.getComponentName()) != null) {
                IPackageManager pm = ActivityThread.getPackageManager();
                ActivityInfo actIn = pm.getActivityInfo(componentName, 128L, ar.mUserId);
                if (actIn != null) {
                    if (actIn.metaData != null && actIn.metaData.get(VIVO_SPACESYSTEM_RELAUNCH) != null) {
                        return actIn.metaData.getBoolean(VIVO_SPACESYSTEM_RELAUNCH, false);
                    }
                    if (actIn.applicationInfo != null && actIn.applicationInfo.metaData != null) {
                        return actIn.applicationInfo.metaData.getBoolean(VIVO_SPACESYSTEM_RELAUNCH, false);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return false;
    }
}
