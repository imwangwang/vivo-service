package com.android.server.policy;

import android.R;
import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.AlertDialog;
import android.app.IActivityManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.RotateDrawable;
import android.hardware.display.DisplayManager;
import android.multidisplay.MultiDisplayManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Debug;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.DisplayMetrics;
import android.util.FtFeature;
import android.util.SparseArray;
import android.view.Display;
import android.view.DisplayInfo;
import android.view.IWindowManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import com.android.server.LocalServices;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.policy.WindowManagerPolicy;
import com.android.server.wm.VivoDragDropReport;
import com.android.server.wm.VivoMultiWindowConfig;
import com.android.server.wm.VivoWindowPolicyControllerImpl;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowManagerInternal;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.adspcmd.VivoAdspCmdAnchor;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.vboost.VBoostConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import vendor.pixelworks.hardware.display.KernelConfig;
import vivo.app.VivoFrameworkFactory;
import vivo.app.themeicon.AbsThemeIconManager;
import vivo.util.VSlog;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
public class VivoRatioControllerUtilsImpl implements IVivoRatioControllerUtils {
    private static final String CURVEDCUTOUT_APP_MODIFIED_BY_USER = "curvedcutout_app_modified_by_user";
    public static final int CURVED_CUTOUT_POLICY_CLOSE = 0;
    public static final int CURVED_CUTOUT_POLICY_OPEN = 1;
    public static final String CUTOUT_SETTINGS_MODIFIED_BY_USER = "cutout_setting_modified_by_user";
    static final String ENGINE_VERSION = "1.0";
    private static final String FOLD_INNER_SCREEN_RATIO_MODIFIED_BY_USER = "fold_inner_screen_ratio_modified_by_user";
    private static final String FOLD_LIST_PKGNAME = "foldPackageName";
    private static final String FOLD_LIST_RATIO = "ratioValve";
    public static final int FOLD_RATIO_POLICY_16_9 = 2;
    public static final int FOLD_RATIO_POLICY_21_9 = 3;
    public static final int FOLD_RATIO_POLICY_2_1 = 4;
    public static final int FOLD_RATIO_POLICY_4_3 = 1;
    public static final int FOLD_RATIO_POLICY_FULL = 0;
    public static final String FULL_SCREEN_APP_MODIFIED_BY_USER = "full_screen_app_modified_by_user";
    public static final String FULL_SCREEN_APP_RUNNING_ABNORMALLY = "full_screen_app_running_abnormally";
    static final String MODULE_NAME = "MultiDisplayAdapter";
    public static final String NAVIGATION_GESTURE_ON = "navigation_gesture_on";
    private static final String PROP_DEVICE_MAXRATIO = "persist.vivo.device_max_ratio";
    static final String STAND_CONFIG_URI = "content://com.vivo.abe.unifiedconfig.provider/standard_config";
    public static final int TYPE_CURVED_CUTOUT = 2;
    public static final int TYPE_CUTOUT_SETTINGS = 1;
    public static final int TYPE_FOLD_RATIO = 3;
    public static final int TYPE_FULL_SCREEN = 0;
    private static boolean isTierProduct = false;
    static String mChangingPkg = null;
    static boolean mChangingStatus = false;
    private static int mCropWidth = 0;
    private static WindowManagerPolicy.WindowState mCurveCuttingWindow = null;
    private static final String sCurvedScreenBlackListUri = "content://com.vivo.settings.fullscreenprovider/curvedscreenblackpkg";
    private static final String sFoldScreenRatioListUri = "content://com.vivo.settings.fullscreenprovider/foldscreenlistpkg";
    private static Handler sHandler;
    private Context mContext;
    private Handler mHandler;
    private boolean mIsDefaultDisplay;
    PackageManager mPackageManager;
    public View mRatioSwitchView;
    private SettingsObserver mSettingsObserver;
    private AbsThemeIconManager mThemeIconManager;
    VivoListCenter mVivoListCenter;
    VivoWindowPolicyControllerImpl mVivoWindowPolicyController;
    private IWindowManager mWindowManager;
    private WindowManagerInternal mWindowManagerInternal;
    private int sCurrentInputMethodPid;
    private int sCurrentInputMethodUid;
    private int sNoneSecureInputMethodPid;
    private static String TAG = "VivoRatioControllerUtilsImpl";
    private static String TAG_MULTI = "MultiRatioController";
    private static Map<String, Integer> userModifiedPkgMapForCutout = new ArrayMap();
    private static ArrayList<String> sCurvedScreenBlackList = new ArrayList<>();
    private static Map<String, Integer> userModifiedPkgMapForCurvedCutout = new ArrayMap();
    static final boolean OVERSEA = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static VivoRatioControllerUtilsImpl sInstance = null;
    private static final SparseArray<Integer> mDisplayIdForPids = new SparseArray<>();
    private static final SparseArray<Integer> mDisplayIdForInputMethod = new SparseArray<>();
    private static final SparseArray<Integer> mUidForInputMethod = new SparseArray<>();
    private static final ArrayMap<OnRatioChangeListener, String> mCallbacks = new ArrayMap<>();
    public final int VALUE_GESTURE_ON_HOME_INDICATOR = 3;
    public final String COLON_SEPARATOR = VivoWmsFoldUiUtil.COLON_SEPARATOR;
    public final String COMMA_SEPARATOR = VivoWmsFoldUiUtil.COMMA_SEPARATOR;
    private Map<String, Integer> userModifiedPkgMapForRatio = new ArrayMap();
    private boolean is18to9 = false;
    private TextView mRatioSwitchButton = null;
    private TagView mRationTagView = null;
    private View mNaviCover = null;
    public Rect mAppBounds = new Rect();
    public String mCurrentPkg = null;
    public String mSwitchingPkg = null;
    public int mCurrentAppOrientation = -1;
    public int ratioViewMinHeight = 16;
    public boolean isLandscape = false;
    private final long delayLaunch = SystemProperties.getLong("persist.relaunchDelay.debug", 1200);
    private int mCurrentRestricHeight = -1;
    public AlertDialog mCurrentWarningDialog = null;
    public boolean mDialogChangeValue = true;
    public boolean mPendingFlag = false;
    public String mPendingChangePkg = null;
    public boolean mPendingChangeValue = false;
    public String mPendingRestartPkg = null;
    public boolean sIsRelaunching = false;
    private DisplayMetrics mMetrics = null;
    public int alienScreenCoverInsetTop = 0;
    public int alienScreenCoverInsetBottom = 24;
    public int alienScreenCoverInsetLand = 48;
    public int statusBarHeight = 32;
    public int navBarHeight = 42;
    public int gestrueBarHeight = 24;
    private final String sBlackListUri = "content://com.vivo.settings.fullscreenprovider/runningabnormallypkg";
    private final String sWhiteListUri = "content://com.vivo.settings.fullscreenprovider/runningnormallypkg";
    private final String sAdaptAlienScreenListUri = "content://com.vivo.settings.fullscreenprovider/adaptedirregularscreenpkg";
    private ArrayList<String> sBlackList = new ArrayList<>();
    private ArrayList<String> sWhiteList = new ArrayList<>();
    private ArrayList<String> sAdaptAlienScreenList = new ArrayList<>();
    private final String sUpdateUserListAction = "com.vivo.settings.update_database_finish";
    private final Uri mNavigationGestureOnUri = Settings.Secure.getUriFor("navigation_gesture_on");
    public boolean sGestureBarIsOn = false;
    public boolean sVivoHasNavBar = false;
    public float sDeviceRatio = 1.86f;
    public float sDeviceHeightPixel = 1920.0f;
    public float sDeviceWidthPixel = 1080.0f;
    public float sDeviceDensity = 3.0f;
    public int mLastRatioViewState = 3;
    private boolean isDualDisplay = false;
    private final Uri mCurvedCutoutUri = Settings.Secure.getUriFor(CURVEDCUTOUT_APP_MODIFIED_BY_USER);
    private boolean mIsDefaultCurveCut = false;
    private ArrayMap<String, Integer> sFoldScreenList = new ArrayMap<>();
    private final Uri mFoldRatioUri = Settings.Secure.getUriFor(FOLD_INNER_SCREEN_RATIO_MODIFIED_BY_USER);
    private Map<String, Integer> userModifiedPkgMapForFoldRatio = new ArrayMap();
    private final BroadcastReceiver mIntentReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action == null) {
                return;
            }
            if (IVivoRatioControllerUtils.DEBUG) {
                VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIODIALOG:RatioController Receive  action :" + action);
            }
            if (action.equals("android.intent.action.CLOSE_SYSTEM_DIALOGS")) {
                VivoRatioControllerUtilsImpl.this.dismissRatioSwitchDialog();
                return;
            }
            if (action.equals("android.intent.action.LOCALE_CHANGED")) {
                VivoRatioControllerUtilsImpl.this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.2.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (VivoRatioControllerUtilsImpl.this.mRatioSwitchButton != null) {
                            VivoRatioControllerUtilsImpl.this.mRationTagView.updateLanguage();
                        }
                    }
                });
                return;
            }
            if (action.equals("com.vivo.settings.update_database_finish")) {
                VSlog.e(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOLIST:sUpdateUserListAction ");
                VivoRatioControllerUtilsImpl.this.mIoHandler.removeCallbacks(VivoRatioControllerUtilsImpl.this.retriveListRunnable);
                VivoRatioControllerUtilsImpl.this.mIoHandler.postDelayed(VivoRatioControllerUtilsImpl.this.retriveListRunnable, 3000L);
            } else if ("android.intent.action.USER_SWITCHED".equals(action)) {
                VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOLIST:  Intent.ACTION_USER_SWITCHED");
                VivoRatioControllerUtilsImpl.this.handleRatioSettingsChangedLocked();
                VivoRatioControllerUtilsImpl.this.handleCutoutSettingsChangedLocked();
                VivoRatioControllerUtilsImpl.this.handleCurvedCutoutSettingsChangedLocked();
                VivoRatioControllerUtilsImpl.this.handleFoldRatioSettingsChangedLocked();
                VivoRatioControllerUtilsImpl.this.mIoHandler.removeCallbacks(VivoRatioControllerUtilsImpl.this.retriveListRunnable);
                VivoRatioControllerUtilsImpl.this.mIoHandler.postDelayed(VivoRatioControllerUtilsImpl.this.retriveListRunnable, VivoNetEvolve.RETRY_INTERVAL_UNIT);
            }
        }
    };
    public final boolean ALL_ADAPTER = SystemProperties.get("persist.debug.allAdapter", "false").equals("true");
    private boolean mInputMethodChange = false;
    private ComponentName sCurrentInputMethod = null;
    private ComponentName sNoneSecureInputMethod = null;
    private final String sSecureInputMethodPackageName = "com.vivo.secime.service";
    private final SparseArray<ApplicationInfo> mApplicationInfos = new SparseArray<>();
    ArrayMap<String, Integer> lastFoldRatioMap = new ArrayMap<>();
    private final Runnable mFreezeScreenRunable = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.6
        @Override // java.lang.Runnable
        public void run() {
            if (IVivoRatioControllerUtils.DEBUG) {
                VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOSWITCH:mFreezeScreenRunable");
            }
            try {
                VivoRatioControllerUtilsImpl.this.mWindowManager.startFreezingScreen(0, 0);
            } catch (Exception e) {
            }
        }
    };
    private final Runnable mUnfreezeScreenRunable = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.7
        @Override // java.lang.Runnable
        public void run() {
            if (IVivoRatioControllerUtils.DEBUG) {
                VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOSWITCH:mUnfreezeScreenRunable");
            }
            try {
                VivoRatioControllerUtilsImpl.this.mWindowManager.stopFreezingScreen();
            } catch (Exception e) {
            }
        }
    };
    private int mLastRatioState = -1;
    private int mLastRotation = -1;
    private int mLastRatioViewBound = -1;
    private final Runnable mShowRatioViewTransparent = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.11
        @Override // java.lang.Runnable
        public void run() {
            if (IVivoRatioControllerUtils.DEBUG) {
                VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOSWITCH:mShowRatioViewTransparent");
            }
            if (VivoRatioControllerUtilsImpl.this.mRatioSwitchView == null) {
                return;
            }
            VivoRatioControllerUtilsImpl.this.mRatioSwitchView.setBackgroundColor(0);
            VivoRatioControllerUtilsImpl.this.mRatioSwitchView.setVisibility(0);
        }
    };
    private final Runnable mShowRatioViewBlack = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.12
        @Override // java.lang.Runnable
        public void run() {
            if (IVivoRatioControllerUtils.DEBUG) {
                VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOSWITCH:mShowRatioViewBlack");
            }
            if (VivoRatioControllerUtilsImpl.this.mRatioSwitchView == null) {
                return;
            }
            VivoRatioControllerUtilsImpl.this.mRatioSwitchView.setBackgroundColor(VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR);
            VivoRatioControllerUtilsImpl.this.mRatioSwitchView.setVisibility(0);
        }
    };
    private final Runnable mShowRatioViewWhite = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.13
        @Override // java.lang.Runnable
        public void run() {
            if (IVivoRatioControllerUtils.DEBUG) {
                VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOSWITCH:mShowRatioViewWhite");
            }
            if (VivoRatioControllerUtilsImpl.this.mRatioSwitchView == null) {
                return;
            }
            VivoRatioControllerUtilsImpl.this.mRatioSwitchView.setBackgroundColor(-723724);
            VivoRatioControllerUtilsImpl.this.mRatioSwitchView.setVisibility(0);
        }
    };
    private final Runnable mShowRatioViewFollowSystem = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.14
        @Override // java.lang.Runnable
        public void run() {
            if (IVivoRatioControllerUtils.DEBUG) {
                VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOSWITCH:mShowRatioViewFollowSystem");
            }
            if (VivoRatioControllerUtilsImpl.this.mRatioSwitchView == null) {
                return;
            }
            VivoRatioControllerUtilsImpl.this.mRatioSwitchView.setVisibility(0);
        }
    };
    private final Runnable mHideRatioView = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.15
        @Override // java.lang.Runnable
        public void run() {
            if (IVivoRatioControllerUtils.DEBUG) {
                VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOSWITCH:hideRatioSwitch");
            }
            if (VivoRatioControllerUtilsImpl.this.mRatioSwitchView == null) {
                return;
            }
            VivoRatioControllerUtilsImpl.this.mRatioSwitchView.setVisibility(8);
        }
    };
    private Runnable retriveListRunnable = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.16
        @Override // java.lang.Runnable
        public void run() throws Throwable {
            VivoRatioControllerUtilsImpl.this.retriveListFromSettings("content://com.vivo.settings.fullscreenprovider/runningabnormallypkg", VivoRatioControllerUtilsImpl.this.sBlackList);
            VivoRatioControllerUtilsImpl.this.retriveListFromSettings("content://com.vivo.settings.fullscreenprovider/runningnormallypkg", VivoRatioControllerUtilsImpl.this.sWhiteList);
            VivoRatioControllerUtilsImpl.this.retriveListFromSettings("content://com.vivo.settings.fullscreenprovider/adaptedirregularscreenpkg", VivoRatioControllerUtilsImpl.this.sAdaptAlienScreenList);
            VivoRatioControllerUtilsImpl.this.retriveListFromSettings(VivoRatioControllerUtilsImpl.sCurvedScreenBlackListUri, VivoRatioControllerUtilsImpl.sCurvedScreenBlackList);
            if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT) {
                VivoRatioControllerUtilsImpl.this.retriveFoldListFromsettings(VivoRatioControllerUtilsImpl.sFoldScreenRatioListUri, VivoRatioControllerUtilsImpl.this.sFoldScreenList);
            }
            if (MultiDisplayManager.isMultiDisplay) {
                VivoRatioControllerUtilsImpl.this.retriveListFromSettings("content://com.vivo.settings.fullscreenprovider/adaptedbackscreenpkg", VivoRatioControllerUtilsImpl.this.sAdaptedBackScreenList);
                VivoRatioControllerUtilsImpl.this.retriveListMapFromSettings("content://com.vivo.settings.fullscreenprovider/adaptedbackscreenblackpkg", VivoRatioControllerUtilsImpl.this.mAdaptedBackScreenBlackMap);
            }
        }
    };
    public boolean sBackFullScreenIsOn = false;
    public final String BACK_FULL_SCREEN_HOLD = "back_full_screen_hold_enabled";
    private final Uri mBackFullScreenHoldUri = Settings.Secure.getUriFor("back_full_screen_hold_enabled");
    private final String sAdaptedBackScreenListUri = "content://com.vivo.settings.fullscreenprovider/adaptedbackscreenpkg";
    private ArrayList<String> sAdaptedBackScreenList = new ArrayList<>();
    private final String sAdaptedBackScreenBlackListUri = "content://com.vivo.settings.fullscreenprovider/adaptedbackscreenblackpkg";
    private HashMap<String, ArrayList<String>> mAdaptedBackScreenBlackMap = new HashMap<>();
    private ArrayMap<String, Integer> mUserSettingBackScreenMap = new ArrayMap<>();
    private ArrayMap<String, Integer> mLastUserSettingBackScreenMap = new ArrayMap<>();
    public final String BACK_SCREEN_DISPLAY_MODIFIED_BY_USER = "modified_back_screen_display_apps";
    private final Uri mBackScreenDisplayUri = Settings.Secure.getUriFor("modified_back_screen_display_apps");
    private ArrayList<String> sVivoSignaturesAppList = new ArrayList<>();
    private final Uri mFullScreenAppUri = Settings.Secure.getUriFor(FULL_SCREEN_APP_MODIFIED_BY_USER);
    private final Uri mCutoutSettingsUri = Settings.Secure.getUriFor(CUTOUT_SETTINGS_MODIFIED_BY_USER);
    public boolean mStoryCaptureUIError = true;
    private final String sUpdateStoryCaptureUIAdapter = "com.vivo.daemonService.unifiedconfig.update_finish_broadcast_MultiDisplayAdapter";
    private Runnable checkStoryCaptureUIRunnable = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.17
        @Override // java.lang.Runnable
        public void run() {
            VivoRatioControllerUtilsImpl.this.mStoryCaptureUIError = VivoRatioControllerUtilsImpl.this.checkStoryCaptureUINeedsAdapter(VivoRatioControllerUtilsImpl.STAND_CONFIG_URI, VivoRatioControllerUtilsImpl.MODULE_NAME, "1.0");
            VSlog.e("StoryCaptureUI", "DEBUG_RATIOLIST:UpdateStoryCaptureUIAdapter : mStoryCaptureUIError = " + VivoRatioControllerUtilsImpl.this.mStoryCaptureUIError);
        }
    };
    private Runnable retriveOnceListRunnable = new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.18
        @Override // java.lang.Runnable
        public void run() {
            VivoRatioControllerUtilsImpl.this.retriveVivoSignaturesAppList();
        }
    };
    private final ArrayList<String> mOtherGMSApp = new ArrayList<String>() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.19
        {
            add("com.android.vending");
            add("com.android.chrome");
        }
    };
    private final String mGMSAppPrefix = "com.google.android";
    private final Object mLock = new Object();
    private Handler mIoHandler = getRatioUtilHandlerInstance();

    public interface OnRatioChangeListener {
        void onRatioChange();
    }

    static {
        isTierProduct = FtBuild.getTierLevel() != 0;
    }

    public boolean getIs18to9() {
        return this.is18to9;
    }

    public VivoRatioControllerUtilsImpl() {
        VSlog.d(TAG, "CONSTURE of VivoRatioControllerUtilsImpl");
    }

    public static synchronized VivoRatioControllerUtilsImpl getInstance() {
        if (sInstance == null) {
            sInstance = new VivoRatioControllerUtilsImpl();
        }
        return sInstance;
    }

    public void init(Context context, Handler handler, IWindowManager wm, boolean isDefaultDisplay) throws Resources.NotFoundException {
        this.mContext = context;
        this.mHandler = handler;
        this.is18to9 = is18to9();
        this.mIsDefaultDisplay = isDefaultDisplay;
        this.mWindowManager = wm;
        this.mPackageManager = this.mContext.getPackageManager();
        this.mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        initDeviceInfo();
        if (CURVED_SCREEN_SUPPORT) {
            this.mIsDefaultCurveCut = "0".equals(FtFeature.getFeatureAttribute("vivo.hardware.curvedscreen", "is_defaultFullScreen", "1"));
        }
        if (this.mIsDefaultDisplay) {
            if (DEBUG) {
                VSlog.d(TAG, "before: " + SystemClock.elapsedRealtime());
            }
            this.userModifiedPkgMapForRatio = getUserModifiedPackageMapFromSettings(this.mContext, 0);
            userModifiedPkgMapForCutout = getUserModifiedPackageMapFromSettings(this.mContext, 1);
            this.userModifiedPkgMapForFoldRatio = getUserModifiedPackageMapFromSettings(this.mContext, 3);
            mCropWidth = context.getResources().getInteger(50987013);
            userModifiedPkgMapForCurvedCutout = getUserModifiedPackageMapFromSettings(this.mContext, 2);
            if (DEBUG) {
                VSlog.d(TAG, "middle: " + SystemClock.elapsedRealtime() + ",userModifiedPkgMapForRatio size: " + (this.userModifiedPkgMapForRatio != null ? Integer.valueOf(this.userModifiedPkgMapForRatio.size()) : "null"));
            }
            this.mSettingsObserver = new SettingsObserver(this.mHandler);
            this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoRatioControllerUtilsImpl.this.startObserver();
                }
            });
        }
        this.mVivoWindowPolicyController = VivoWindowPolicyControllerImpl.getInstance(context);
        this.mVivoListCenter = new VivoListCenter(context);
        VivoFrameworkFactory vivoFrameworkFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        if (vivoFrameworkFactory != null) {
            this.mThemeIconManager = vivoFrameworkFactory.getThemeIconManager();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startObserver() {
        ContentResolver resolver = this.mContext.getContentResolver();
        resolver.registerContentObserver(Settings.Secure.getUriFor(FULL_SCREEN_APP_MODIFIED_BY_USER), false, this.mSettingsObserver, -1);
        resolver.registerContentObserver(Settings.Secure.getUriFor(CUTOUT_SETTINGS_MODIFIED_BY_USER), false, this.mSettingsObserver, -1);
        resolver.registerContentObserver(Settings.Secure.getUriFor("navigation_gesture_on"), false, this.mSettingsObserver, -1);
        resolver.registerContentObserver(Settings.Secure.getUriFor(CURVEDCUTOUT_APP_MODIFIED_BY_USER), false, this.mSettingsObserver, -1);
        resolver.registerContentObserver(Settings.Secure.getUriFor(FOLD_INNER_SCREEN_RATIO_MODIFIED_BY_USER), false, this.mSettingsObserver, -1);
        this.sBackFullScreenIsOn = Settings.Secure.getInt(this.mContext.getContentResolver(), "back_full_screen_hold_enabled", 0) == 1;
        this.mUserSettingBackScreenMap = getUserSettingBackScreenMap(this.mContext);
        if (DEBUG) {
            VSlog.d(TAG_MULTI, "middle2: " + SystemClock.elapsedRealtime() + ",userModifiedPkgMapForRatio size: " + (this.userModifiedPkgMapForRatio != null ? Integer.valueOf(this.userModifiedPkgMapForRatio.size()) : "null"));
        }
        resolver.registerContentObserver(Settings.Secure.getUriFor("modified_back_screen_display_apps"), false, this.mSettingsObserver, -1);
        resolver.registerContentObserver(Settings.Secure.getUriFor("back_full_screen_hold_enabled"), false, this.mSettingsObserver, -1);
        IntentFilter ratioFilter = new IntentFilter();
        ratioFilter.addAction("android.intent.action.CLOSE_SYSTEM_DIALOGS");
        ratioFilter.addAction("android.intent.action.LOCALE_CHANGED");
        ratioFilter.addAction("com.vivo.settings.update_database_finish");
        ratioFilter.addAction("com.vivo.daemonService.unifiedconfig.update_finish_broadcast_MultiDisplayAdapter");
        ratioFilter.addAction("android.intent.action.BOOT_COMPLETED");
        ratioFilter.addAction("android.intent.action.USER_SWITCHED");
        try {
            this.mContext.unregisterReceiver(this.mIntentReceiver);
        } catch (Exception e) {
            VSlog.d(TAG, "StartObserver unregisterReceiver err!");
        }
        this.mContext.registerReceiverAsUser(this.mIntentReceiver, UserHandle.ALL, ratioFilter, null, this.mHandler, 2);
    }

    private void stopObserver() {
        ContentResolver resolver = this.mContext.getContentResolver();
        resolver.unregisterContentObserver(this.mSettingsObserver);
        this.mContext.unregisterReceiver(this.mIntentReceiver);
    }

    public void systemBooted() {
        if (MultiDisplayManager.isMultiDisplay) {
            this.mIoHandler.post(this.retriveOnceListRunnable);
        }
        this.mIoHandler.post(this.retriveListRunnable);
    }

    private void initDeviceInfo() throws Resources.NotFoundException {
        float ratio;
        DisplayMetrics metrics = new DisplayMetrics();
        DisplayManager displayManager = (DisplayManager) this.mContext.getSystemService("display");
        boolean z = false;
        displayManager.getDisplay(0).getMetrics(metrics);
        Display display = displayManager.getDisplay(4096);
        if (display != null) {
            this.isDualDisplay = true;
        }
        float width = metrics.widthPixels;
        float height = metrics.heightPixels;
        if (width != 0.0f && height != 0.0f && width < height) {
            ratio = height / width;
        } else {
            ratio = width / height;
        }
        float ratio2 = Math.round(ratio * 100.0f) / 100.0f;
        this.sDeviceHeightPixel = height;
        this.sDeviceWidthPixel = width;
        this.sDeviceRatio = ratio2;
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_RATIODIALOG:initDeviceMaxRatio ratio :" + ratio2);
        }
        SystemProperties.set(PROP_DEVICE_MAXRATIO, Float.toString(ratio2));
        float density = metrics.density;
        this.sDeviceDensity = density;
        this.statusBarHeight = this.mContext.getResources().getDimensionPixelSize(R.dimen.text_size_body_2_material);
        this.navBarHeight = this.mContext.getResources().getDimensionPixelSize(R.dimen.notification_badge_size);
        int dimensionPixelSize = this.mContext.getResources().getDimensionPixelSize(51118299);
        this.alienScreenCoverInsetBottom = dimensionPixelSize;
        this.gestrueBarHeight = dimensionPixelSize;
        this.alienScreenCoverInsetLand = (int) (this.alienScreenCoverInsetLand * density);
        this.ratioViewMinHeight = (int) (this.ratioViewMinHeight * density);
        if (Settings.Secure.getInt(this.mContext.getContentResolver(), "navigation_gesture_on", 3) == 3) {
            z = true;
        }
        this.sGestureBarIsOn = z;
        this.sVivoHasNavBar = !SystemProperties.get("qemu.hw.mainkeys", "1").equals("1");
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_WINDOWPOLICY:initDeviceInfo ratio:" + ratio2 + " density:" + density + " statusBarHeight:" + this.statusBarHeight + " navBarHeight:" + this.navBarHeight + " gestrueBarHeight:" + this.gestrueBarHeight + " alienScreenCoverInsetTop:" + this.alienScreenCoverInsetTop + " alienScreenCoverInsetBottom:" + this.alienScreenCoverInsetBottom + " alienScreenCoverInsetLand:" + this.alienScreenCoverInsetLand + " sGestureBarIsOn:" + this.sGestureBarIsOn);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleRatioSettingsChangedLocked() {
        synchronized (this.userModifiedPkgMapForRatio) {
            this.userModifiedPkgMapForRatio.clear();
            this.userModifiedPkgMapForRatio = getUserModifiedPackageMapFromSettings(this.mContext, 0);
            if (DEBUG) {
                VSlog.d(TAG, "handleRatioSettingsChangedLocked.userModifiedPkgMapForRatio size:" + (this.userModifiedPkgMapForRatio != null ? Integer.valueOf(this.userModifiedPkgMapForRatio.size()) : "null"));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCutoutSettingsChangedLocked() {
        synchronized (userModifiedPkgMapForCutout) {
            userModifiedPkgMapForCutout.clear();
            userModifiedPkgMapForCutout = getUserModifiedPackageMapFromSettings(this.mContext, 1);
            if (DEBUG) {
                VSlog.d(TAG, "handleCutoutSettingsChangedLocked.userModifiedPkgMapForCutout size:" + (userModifiedPkgMapForCutout != null ? Integer.valueOf(userModifiedPkgMapForCutout.size()) : "null"));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCurvedCutoutSettingsChangedLocked() {
        synchronized (userModifiedPkgMapForCurvedCutout) {
            userModifiedPkgMapForCurvedCutout.clear();
            userModifiedPkgMapForCurvedCutout = getUserModifiedPackageMapFromSettings(this.mContext, 2);
            if (DEBUG) {
                VSlog.d(TAG, "handleCurvedCutoutSettingsChangedLocked.userModifiedPkgMapForCurvedCutout size:" + (userModifiedPkgMapForCurvedCutout != null ? Integer.valueOf(userModifiedPkgMapForCurvedCutout.size()) : "null"));
            }
        }
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) throws PackageManager.NameNotFoundException {
            OnRatioChangeListener listener;
            if (VivoRatioControllerUtilsImpl.this.mNavigationGestureOnUri.equals(uri)) {
                VivoRatioControllerUtilsImpl.this.sGestureBarIsOn = Settings.Secure.getInt(VivoRatioControllerUtilsImpl.this.mContext.getContentResolver(), "navigation_gesture_on", 3) == 3;
                if (IVivoRatioControllerUtils.DEBUG) {
                    VSlog.d(VivoRatioControllerUtilsImpl.TAG, "onChange mGestureBarIsOn change to " + VivoRatioControllerUtilsImpl.this.sGestureBarIsOn);
                    return;
                }
                return;
            }
            if (VivoRatioControllerUtilsImpl.this.mFullScreenAppUri.equals(uri)) {
                VivoRatioControllerUtilsImpl.this.handleRatioSettingsChangedLocked();
                return;
            }
            if (VivoRatioControllerUtilsImpl.this.mCutoutSettingsUri.equals(uri)) {
                VivoRatioControllerUtilsImpl.this.handleCutoutSettingsChangedLocked();
                return;
            }
            if (VivoRatioControllerUtilsImpl.this.mBackScreenDisplayUri.equals(uri)) {
                VivoRatioControllerUtilsImpl.this.handleSettingsChangedForBackScreenLocked();
                return;
            }
            if (VivoRatioControllerUtilsImpl.this.mCurvedCutoutUri.equals(uri)) {
                VivoRatioControllerUtilsImpl.this.handleCurvedCutoutSettingsChangedLocked();
                return;
            }
            if (VivoRatioControllerUtilsImpl.this.mFoldRatioUri.equals(uri)) {
                VivoRatioControllerUtilsImpl.this.handleFoldRatioSettingsChangedLocked("onChanged");
                return;
            }
            if (VivoRatioControllerUtilsImpl.this.mBackFullScreenHoldUri.equals(uri)) {
                int fullScreenValue = Settings.Secure.getInt(VivoRatioControllerUtilsImpl.this.mContext.getContentResolver(), "back_full_screen_hold_enabled", 0);
                VivoRatioControllerUtilsImpl.this.sBackFullScreenIsOn = fullScreenValue == 1;
                synchronized (VivoRatioControllerUtilsImpl.mCallbacks) {
                    for (int i = 0; i < VivoRatioControllerUtilsImpl.mCallbacks.size(); i++) {
                        String pkgName = (String) VivoRatioControllerUtilsImpl.mCallbacks.valueAt(i);
                        ApplicationInfo appInfo = null;
                        try {
                            appInfo = VivoRatioControllerUtilsImpl.this.mPackageManager.getApplicationInfo(pkgName, 128);
                        } catch (Exception e) {
                        }
                        if (appInfo != null && !VivoRatioControllerUtilsImpl.this.isVivoApp(appInfo) && (listener = (OnRatioChangeListener) VivoRatioControllerUtilsImpl.mCallbacks.keyAt(i)) != null) {
                            listener.onRatioChange();
                        }
                    }
                }
            }
        }
    }

    public String getAlienScreenRatioPolicyForPackage(String pkg) {
        String res = "";
        synchronized (userModifiedPkgMapForCutout) {
            if (this.mVivoListCenter.isSystemOrVivoApp(pkg)) {
                res = "KEEPFULL";
            } else if (userModifiedPkgMapForCutout.keySet().contains(pkg)) {
                int isFullScreen = userModifiedPkgMapForCutout.get(pkg).intValue();
                if (isFullScreen == 2) {
                    res = "KEEPFULL";
                } else if (isFullScreen == 1) {
                    res = "NOTKEEPFULL";
                } else if (isFullScreen == 0) {
                    res = "AUTOMATCH";
                }
                if (DEBUG) {
                    VSlog.d(TAG, pkg + " AlienScreenRatioPolicy keepfull: " + res + ".in userModified.");
                }
            } else if (this.sAdaptAlienScreenList.contains(pkg)) {
                res = "KEEPFULL";
                if (DEBUG) {
                    VSlog.d(TAG, pkg + " AlienScreenRatioPolicy keepfull: " + res + ".in sAdaptAlienScreenList.");
                }
            }
        }
        return res;
    }

    public int getRatioPolicyForPackage(String pkg) {
        int res = 0;
        if (pkg == null || pkg.equals("")) {
            return 0;
        }
        if (this.mVivoListCenter.isSystemOrVivoApp(pkg)) {
            res = 1;
        } else if (this.userModifiedPkgMapForRatio.keySet().contains(pkg)) {
            int isFullScreen = this.userModifiedPkgMapForRatio.get(pkg).intValue();
            if (DEBUG) {
                VSlog.d(TAG, pkg + " isFullScreen: " + isFullScreen + ".in userModified.");
            }
            res = isFullScreen;
        } else if (this.mVivoListCenter.containsInArrayListTyped(VivoListCenter.VIVO_LIST_TYPE_RATIOCONTROL_WHITELIST, pkg)) {
            if (DEBUG) {
                VSlog.d(TAG, pkg + " contains in sInternalWhiteListForRatioControl");
            }
            res = 1;
        } else if (this.sWhiteList.contains(pkg)) {
            if (DEBUG) {
                VSlog.d(TAG, pkg + " isFullScreen: contains in sWhiteList.");
            }
            res = 1;
        }
        if (this.sBlackList.contains(pkg) && res == 0) {
            if (DEBUG) {
                VSlog.d(TAG, pkg + " isFullScreen: contains in sBlackList. NORMALIZE instead of APPSETTING");
            }
            res = 2;
        }
        if (DEBUG) {
            VSlog.d(TAG, "getRatioPolicyForPackage for " + pkg + " return " + res);
        }
        return res;
    }

    public int getCurrentMaxRestrictHeight() {
        this.sVivoHasNavBar = !SystemProperties.get("qemu.hw.mainkeys", "1").equals("1");
        int res = (int) this.sDeviceHeightPixel;
        if (this.sVivoHasNavBar && !this.sGestureBarIsOn) {
            res -= this.navBarHeight;
        }
        if (this.sGestureBarIsOn && !this.sVivoHasNavBar) {
            return res - this.gestrueBarHeight;
        }
        return res;
    }

    public DisplayInfo getRestrictedDisplayInfo(Context context, int uid, DisplayInfo info) {
        if (!EAR_PHONE_SUPPORT) {
            return info;
        }
        int i = info.appWidth;
        int i2 = info.appHeight;
        return info;
    }

    public DisplayInfo getRestrictedDisplayInfo(Context context, int pid, int uid, DisplayInfo info) {
        if (!EAR_PHONE_SUPPORT || info.appWidth < info.appHeight || uid < 10000) {
            return info;
        }
        getApplicationInfoForPid(context, pid, uid);
        return info;
    }

    private ApplicationInfo getApplicationInfoForPid(Context context, int pid, int uid) {
        ApplicationInfo appInfo;
        synchronized (this.mApplicationInfos) {
            appInfo = this.mApplicationInfos.get(pid);
        }
        if (appInfo == null && !isSystemServer(pid)) {
            VSlog.w(TAG, "getApplicationInfoForPid return null : PID = " + pid + " , uid = " + uid, new RuntimeException("here").fillInStackTrace());
        }
        return appInfo;
    }

    private static boolean isSystemServer(int pid) {
        return pid == Process.myPid();
    }

    public DisplayInfo getLetterboxedDisplayInfo(int displayId, Context context, int pid, int uid, DisplayInfo info) {
        boolean z = ENABLE_SECONDARY_DISPLAY_LETTERBOX;
        return info;
    }

    public int adjustDisplayIdForPid(Context context, int displayId, int pid, int uid) {
        ApplicationInfo appInfo;
        if (MultiDisplayManager.isBuiltInDisplayId(displayId) && (appInfo = getApplicationInfoForPid(context, pid, uid)) != null && ((!isVivoApp(appInfo) && !isAdaptedThirdPartApplication(appInfo)) || isInputMethodProcess(pid))) {
            synchronized (mDisplayIdForPids) {
                Integer runningDisplayId = mDisplayIdForPids.get(pid);
                if (runningDisplayId != null) {
                    int runningDisplayIdInt = runningDisplayId.intValue();
                    if (runningDisplayIdInt != displayId) {
                        VSlog.i(TAG, "adjustDisplayIdForPid, pid = " + pid + ", runningDisplayId = " + runningDisplayId + ", displayId = " + displayId + " ; packageName = " + appInfo.packageName);
                    }
                    return (runningDisplayIdInt == displayId || !MultiDisplayManager.isBuiltInDisplayId(runningDisplayIdInt)) ? displayId : runningDisplayIdInt;
                }
            }
        }
        return displayId;
    }

    private boolean isAdaptedThirdPartApplication(ApplicationInfo appInfo) {
        if (this.ALL_ADAPTER) {
            return true;
        }
        if (appInfo == null) {
            VSlog.d(TAG_MULTI, " isAdaptedThirdPartApplication : return false for NULL");
            return false;
        }
        if (DEBUG) {
            VSlog.d(TAG_MULTI, "isAdaptedThirdPartApplication:: " + appInfo.packageName + " ; sAdaptedBackScreenList.contains : " + this.sAdaptedBackScreenList.contains(appInfo.packageName) + " ; checkMetaData(appInfo) = " + checkMetaData(appInfo));
        }
        return this.sAdaptedBackScreenList.contains(appInfo.packageName) && checkMetaData(appInfo) && !isInAdaptedBackScreenBlackMap(appInfo);
    }

    private boolean checkMetaData(ApplicationInfo appInfo) {
        boolean multidisplaySupport = false;
        if (DEBUG && appInfo != null) {
            VSlog.d(TAG_MULTI, "checkMetaData , appInfo.metaData = " + appInfo.metaData + " ; packageName = " + appInfo.packageName);
        }
        if (appInfo != null && appInfo.metaData != null) {
            multidisplaySupport = appInfo.metaData.getBoolean("android.vivo_multidisplay_support", false);
            if (DEBUG) {
                VSlog.d(TAG_MULTI, "checkMetaData , multidisplaySupport = " + multidisplaySupport + " ; packageName = " + appInfo.packageName);
            }
        }
        return multidisplaySupport;
    }

    private boolean isInAdaptedBackScreenBlackMap(ApplicationInfo appInfo) {
        if (this.mAdaptedBackScreenBlackMap.keySet().contains(appInfo.packageName)) {
            int versionCode = appInfo.versionCode;
            String sVersionCode = String.valueOf(versionCode);
            ArrayList<String> versionList = this.mAdaptedBackScreenBlackMap.get(appInfo.packageName);
            if (DEBUG) {
                VSlog.d(TAG_MULTI, "isInAdaptedBackScreenBlackMap : contains " + appInfo.packageName + " ; versionCode = " + versionCode + " ; versionList = " + versionList);
            }
            if (versionList.contains(sVersionCode)) {
                if (DEBUG) {
                    VSlog.d(TAG_MULTI, "isInAdaptedBackScreenBlackMap true,  sVersionCode = " + sVersionCode + " ; packageName = " + appInfo.packageName);
                }
                return true;
            }
            Iterator<String> it = versionList.iterator();
            while (it.hasNext()) {
                String version = it.next();
                int indexPlus = version.indexOf("+");
                if (indexPlus >= 0) {
                    String sVersionNoPlus = version.substring(0, indexPlus) + version.substring(indexPlus + 1);
                    if (versionCode >= Integer.parseInt(sVersionNoPlus)) {
                        if (DEBUG) {
                            VSlog.d(TAG_MULTI, "isInAdaptedBackScreenBlackMap true,  versionCode = " + versionCode + " ; sVersionNoPlus = " + sVersionNoPlus + " ; packageName = " + appInfo.packageName);
                        }
                        return true;
                    }
                }
            }
        }
        if (DEBUG) {
            VSlog.d(TAG_MULTI, "isInAdaptedBackScreenBlackMap RETURN false for " + appInfo.packageName);
        }
        return false;
    }

    private boolean killInputMethodProcessIfNeeded(int pid, int uid, String reason) {
        ApplicationInfo appInfo;
        synchronized (this.mApplicationInfos) {
            appInfo = this.mApplicationInfos.get(pid);
        }
        VSlog.i(TAG, "killInputMethodProcessIfNeeded, pid = " + pid + ", appInfo = " + (appInfo != null ? appInfo.packageName : null) + " , current pid = " + Process.myPid() + ", isAdaptedApplication = " + (isVivoApp(appInfo) || isAdaptedThirdPartApplication(appInfo)) + ", reason = " + reason);
        if (appInfo == null || (!isVivoApp(appInfo) && !isAdaptedThirdPartApplication(appInfo) && !appInfo.packageName.contains("mockime"))) {
            int puid = Process.getUidForPid(pid);
            if (pid != Process.myPid() && puid == uid) {
                VSlog.d(TAG_MULTI, "real do it!  pid = " + pid + " , uid = " + uid + " , puid = " + puid);
                Process.killProcess(pid);
                return true;
            }
        }
        return false;
    }

    public void setCurrentInputMethod(ComponentName component) {
        VSlog.i(TAG, "setCurrentInputMethod, component = " + component);
        synchronized (mDisplayIdForPids) {
            if (component != null) {
                if (!component.equals(this.sCurrentInputMethod)) {
                    this.mInputMethodChange = true;
                    this.sCurrentInputMethod = component;
                    if (!"com.vivo.secime.service".equals(component.getPackageName())) {
                        this.sNoneSecureInputMethod = component;
                    }
                }
            }
        }
    }

    public void handleProcessStarted(int pid, int uid, int focusDisplayId, ComponentName componentName) {
        synchronized (mDisplayIdForPids) {
            if (componentName != null) {
                if (this.sCurrentInputMethod != null && componentName.equals(this.sCurrentInputMethod)) {
                    VSlog.i(TAG, "handleProcessStarted, input method pid = " + pid + ", componentName = " + componentName + " , uid = " + uid);
                    this.sCurrentInputMethodPid = pid;
                    if (!componentName.getPackageName().equals("com.vivo.secime.service")) {
                        this.sNoneSecureInputMethodPid = pid;
                    }
                    this.sCurrentInputMethodUid = uid;
                    addDisplayId(pid, uid, focusDisplayId, "startIME");
                }
            }
        }
    }

    public void handleInputMethodProcessMoved(int focusDisplayId) {
        VSlog.i(TAG, "handleInputMethodProcessMoved, input method pid = " + this.sCurrentInputMethodPid + ", focusDisplayId = " + focusDisplayId);
        addDisplayId(this.sCurrentInputMethodPid, this.sCurrentInputMethodUid, focusDisplayId, "moveIME");
    }

    public boolean isInputMethodProcess(int pid) {
        boolean z;
        synchronized (mDisplayIdForPids) {
            z = mDisplayIdForInputMethod.get(pid) != null;
        }
        return z;
    }

    public void addDisplayId(int pid, int displayId, String reason) {
        addDisplayId(pid, 0, displayId, reason);
    }

    public void addDisplayId(int pid, int uid, int displayId, String reason) {
        if (pid <= 0 || displayId < 0) {
            return;
        }
        VSlog.i(TAG_MULTI, "addDisplayId, pid = " + pid + ", displayId = " + displayId + ", reason = " + reason + " , uid = " + uid);
        synchronized (mDisplayIdForPids) {
            if ("moveIME".equals(reason) || "startIME".equals(reason)) {
                VSlog.i(TAG, "addDisplayId input method, pid = " + pid + ", displayId = " + displayId + ", reason = " + reason + ", caller = " + Debug.getCallers(3));
                if (isSystemServer(pid)) {
                    VSlog.e(TAG, "addDisplayId input method, pid = " + pid + " is System Server!");
                    return;
                }
                if (mDisplayIdForInputMethod.get(pid) != null) {
                    int oldDisplayId = mDisplayIdForInputMethod.get(pid).intValue();
                    if (oldDisplayId != displayId && ((oldDisplayId == 4096 || displayId == 4096) && killInputMethodProcessIfNeeded(pid, uid, reason))) {
                        return;
                    }
                } else if (this.mInputMethodChange && this.isDualDisplay) {
                    this.mInputMethodChange = false;
                    if (killInputMethodProcessIfNeeded(pid, uid, reason)) {
                        return;
                    }
                }
                mDisplayIdForInputMethod.put(pid, new Integer(displayId));
                mUidForInputMethod.put(pid, Integer.valueOf(uid));
            }
            mDisplayIdForPids.put(pid, new Integer(displayId));
        }
    }

    public void removeDisplayId(int pid) {
        synchronized (mDisplayIdForPids) {
            if (this.sNoneSecureInputMethodPid == pid) {
                this.sNoneSecureInputMethodPid = 0;
            }
        }
    }

    public void displayLetterBoxChanged() {
        synchronized (mDisplayIdForPids) {
            for (int i = 0; i < mDisplayIdForInputMethod.size(); i++) {
                int pid = mDisplayIdForInputMethod.keyAt(i);
                int displayId = mDisplayIdForInputMethod.valueAt(i).intValue();
                if (displayId == 4096) {
                    killInputMethodProcessIfNeeded(pid, mUidForInputMethod.valueAt(i).intValue(), "letterBoxChanged");
                }
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:12:0x0015  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isInputMethodPackageName(android.content.ComponentName r3) {
        /*
            r2 = this;
            android.util.SparseArray<java.lang.Integer> r0 = com.android.server.policy.VivoRatioControllerUtilsImpl.mDisplayIdForPids
            monitor-enter(r0)
            if (r3 == 0) goto L15
            android.content.ComponentName r1 = r2.sCurrentInputMethod     // Catch: java.lang.Throwable -> L13
            if (r1 == 0) goto L15
            android.content.ComponentName r1 = r2.sCurrentInputMethod     // Catch: java.lang.Throwable -> L13
            boolean r1 = r3.equals(r1)     // Catch: java.lang.Throwable -> L13
            if (r1 == 0) goto L15
            r1 = 1
            goto L16
        L13:
            r1 = move-exception
            goto L18
        L15:
            r1 = 0
        L16:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L13
            return r1
        L18:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> L13
            throw r1
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.VivoRatioControllerUtilsImpl.isInputMethodPackageName(android.content.ComponentName):boolean");
    }

    public String getCurrentInputMethodPackageName() {
        String packageName;
        synchronized (mDisplayIdForPids) {
            packageName = this.sCurrentInputMethod != null ? this.sCurrentInputMethod.getPackageName() : null;
        }
        return packageName;
    }

    public String getCurrentNoneSecureInputMethodPackageName() {
        String packageName;
        synchronized (mDisplayIdForPids) {
            packageName = this.sNoneSecureInputMethod != null ? this.sNoneSecureInputMethod.getPackageName() : null;
        }
        return packageName;
    }

    public boolean isRunningInputMethodAll(int pid) {
        boolean z;
        synchronized (mDisplayIdForPids) {
            z = this.sCurrentInputMethodPid == pid || this.sNoneSecureInputMethodPid == pid;
        }
        return z;
    }

    public boolean isCurrentInputMethodDisplayId(int pid, int displayId) {
        Integer runningDisplayId;
        synchronized (mDisplayIdForPids) {
            boolean z = true;
            if (this.sCurrentInputMethodPid == pid) {
                Integer runningDisplayId2 = mDisplayIdForPids.get(pid);
                if (runningDisplayId2 != null) {
                    if (runningDisplayId2.intValue() != displayId) {
                        z = false;
                    }
                    return z;
                }
            } else if (this.sNoneSecureInputMethodPid == pid && (runningDisplayId = mDisplayIdForPids.get(pid)) != null) {
                if (runningDisplayId.intValue() != displayId) {
                    z = false;
                }
                return z;
            }
            return false;
        }
    }

    public int adjustDisplayIdForIME(Context context, int displayId, int pid, int uid) {
        ApplicationInfo appInfo;
        if (!isSystemServer(pid) && isInputMethodProcess(pid) && (appInfo = getApplicationInfoForPid(context, pid, uid)) != null) {
            synchronized (mDisplayIdForPids) {
                Integer runningDisplayId = mDisplayIdForPids.get(pid);
                if (runningDisplayId != null) {
                    int runningDisplayIdInt = runningDisplayId.intValue();
                    if (runningDisplayIdInt != displayId) {
                        VSlog.i(TAG, "adjustDisplayIdForIME, pid = " + pid + ", runningDisplayId = " + runningDisplayId + ", displayId = " + displayId + " ; packageName = " + appInfo.packageName);
                    }
                    return runningDisplayIdInt;
                }
            }
        }
        return displayId;
    }

    public void handleProcessStartedLocked(String processName, int pid, String processType, String hostName) {
        String hostName2;
        ComponentName componentName;
        if (pid <= 0 || processType == null || !processType.equals("service") || hostName == null || hostName.length() <= 0 || (hostName2 = hostName.replace("{", "").replace("}", "")) == null || (componentName = ComponentName.unflattenFromString(hostName2)) == null || this.sCurrentInputMethod == null) {
            return;
        }
        synchronized (mDisplayIdForPids) {
            if (componentName != null) {
                if (this.sCurrentInputMethod != null && componentName.equals(this.sCurrentInputMethod)) {
                    VSlog.i(TAG, "handleProcessStartedLocked input method pid = " + pid + ", componentName = " + componentName);
                    this.sCurrentInputMethodPid = pid;
                    if (!componentName.getPackageName().equals("com.vivo.secime.service")) {
                        this.sNoneSecureInputMethodPid = pid;
                    }
                }
            }
        }
    }

    public void addApplicationInfo(int pid, ApplicationInfo appInfo) {
        synchronized (this.mApplicationInfos) {
            VSlog.i(TAG, "addApplicationInfo pid = " + pid + ", appInfo = " + appInfo);
            this.mApplicationInfos.put(pid, appInfo);
        }
    }

    public void removeApplicationInfo(int pid) {
        synchronized (this.mApplicationInfos) {
            ApplicationInfo appInfo = (ApplicationInfo) this.mApplicationInfos.removeReturnOld(pid);
            VSlog.i(TAG, "removeApplicationInfo, pid = " + pid + ", appInfo = " + appInfo);
        }
    }

    private ArrayList<String> getAbnormalPackageListFromSettings(Context context) {
        ArrayList<String> pkgList = new ArrayList<>();
        if (context == null) {
            return pkgList;
        }
        String settingsString = Settings.Secure.getString(context.getContentResolver(), FULL_SCREEN_APP_RUNNING_ABNORMALLY);
        if (TextUtils.isEmpty(settingsString)) {
            return pkgList;
        }
        String[] tempString = settingsString.replace(" ", "").split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
        if (tempString.length == 0) {
            return pkgList;
        }
        for (String pkg : tempString) {
            if (pkg.length() > 0 && !pkgList.contains(pkg)) {
                pkgList.add(pkg);
            }
        }
        if (DEBUG) {
            VSlog.d(TAG, "getAbnormalPackageListFromSettings: size is " + pkgList.size());
        }
        return pkgList;
    }

    private ArrayMap<String, Integer> getUserModifiedPackageMapFromSettings(Context context, int type) {
        return getUserModifiedPackageMapFromSettings(context, type, VivoMultiWindowConfig.KEY_DEFAULT);
    }

    /* JADX WARN: Removed duplicated region for block: B:110:0x0297  */
    /* JADX WARN: Removed duplicated region for block: B:119:0x02dc  */
    /* JADX WARN: Removed duplicated region for block: B:134:0x0302  */
    /* JADX WARN: Removed duplicated region for block: B:138:0x0327  */
    /* JADX WARN: Removed duplicated region for block: B:167:0x035d A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:97:0x0257  */
    /* JADX WARN: Removed duplicated region for block: B:98:0x025b A[Catch: Exception -> 0x02f4, TryCatch #8 {Exception -> 0x02f4, blocks: (B:95:0x0247, B:98:0x025b, B:101:0x026c, B:104:0x027f), top: B:163:0x0247 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private android.util.ArrayMap<java.lang.String, java.lang.Integer> getUserModifiedPackageMapFromSettings(android.content.Context r23, int r24, java.lang.String r25) {
        /*
            Method dump skipped, instructions count: 915
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.VivoRatioControllerUtilsImpl.getUserModifiedPackageMapFromSettings(android.content.Context, int, java.lang.String):android.util.ArrayMap");
    }

    public void updateUserModifiedSettings(final Context context, final String pkg, final boolean status) {
        AsyncTask.execute(new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.3
            @Override // java.lang.Runnable
            public void run() {
                if (context == null || TextUtils.isEmpty(pkg)) {
                    return;
                }
                String value = status ? "1" : "0";
                String tempStr = pkg + VivoWmsFoldUiUtil.COMMA_SEPARATOR;
                String userModifiedString = Settings.Secure.getStringForUser(context.getContentResolver(), VivoRatioControllerUtilsImpl.FULL_SCREEN_APP_MODIFIED_BY_USER, -2);
                if (TextUtils.isEmpty(userModifiedString)) {
                    userModifiedString = VivoWmsFoldUiUtil.COLON_SEPARATOR + tempStr + value + VivoWmsFoldUiUtil.COLON_SEPARATOR;
                } else if (!userModifiedString.contains(VivoWmsFoldUiUtil.COLON_SEPARATOR + tempStr)) {
                    userModifiedString = userModifiedString + tempStr + value + VivoWmsFoldUiUtil.COLON_SEPARATOR;
                } else {
                    try {
                        Pattern p = Pattern.compile(VivoWmsFoldUiUtil.COLON_SEPARATOR + pkg + ",[0,1]" + VivoWmsFoldUiUtil.COLON_SEPARATOR);
                        Matcher matcher = p.matcher(userModifiedString);
                        userModifiedString = matcher.replaceAll(VivoWmsFoldUiUtil.COLON_SEPARATOR + tempStr + value + VivoWmsFoldUiUtil.COLON_SEPARATOR);
                    } catch (PatternSyntaxException e) {
                        VLog.e(VivoRatioControllerUtilsImpl.TAG, "updateUserModifiedSettings: " + e);
                    }
                }
                if (IVivoRatioControllerUtils.DEBUG) {
                    VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIODIALOG:userModifiedString=" + userModifiedString);
                }
                VivoRatioControllerUtilsImpl.this.setUserModifiedPackageMapToSettings(context, userModifiedString);
            }
        });
    }

    public void setUserModifiedPackageMapToSettings(Context context, String settingsStr) {
        Settings.Secure.putStringForUser(context.getContentResolver(), FULL_SCREEN_APP_MODIFIED_BY_USER, settingsStr, -2);
    }

    private boolean is18to9() {
        DisplayMetrics metrics = new DisplayMetrics();
        DisplayManager displayManager = (DisplayManager) this.mContext.getSystemService("display");
        displayManager.getDisplay(0).getMetrics(metrics);
        float width = metrics.widthPixels;
        float height = metrics.heightPixels;
        return (width == 0.0f || height == 0.0f || width >= height) ? ((double) (width / height)) > 1.78d : ((double) (height / width)) > 1.78d;
    }

    public int getNavigationBarHeight() throws Resources.NotFoundException {
        Resources res = this.mContext.getResources();
        getRatioRestricHeight();
        int navHeight = res.getDimensionPixelSize(R.dimen.notification_badge_size);
        if (DEBUG) {
            VSlog.d(TAG, "getNavigationBarHeight navHeight:" + navHeight);
        }
        return navHeight;
    }

    public int getRatioRestricHeight() {
        if (this.mCurrentRestricHeight < 0 || !isValidHeight(this.mCurrentRestricHeight)) {
            DisplayMetrics metrics = new DisplayMetrics();
            DisplayManager displayManager = (DisplayManager) this.mContext.getSystemService("display");
            displayManager.getDisplay(0).getMetrics(metrics);
            int width = Math.round(metrics.widthPixels);
            int height = Math.round(metrics.heightPixels);
            if (width > height) {
                this.mCurrentRestricHeight = getStandardRatioHeight(height, width);
            } else {
                this.mCurrentRestricHeight = getStandardRatioHeight(width, height);
            }
        }
        if (DEBUG) {
            VSlog.d(TAG, "getRatioRestricHeight mCurrentRestricHeight:" + this.mCurrentRestricHeight);
        }
        return this.mCurrentRestricHeight;
    }

    public int getShrinkSize(int shortSize, int longSize) {
        return (longSize - getStandardRatioHeight(shortSize, longSize)) - getNavigationBarHeight();
    }

    private boolean isValidHeight(int height) {
        return height == 800 || height == 1280 || height == 1920 || height == 2560;
    }

    public int getStandardRatioHeight(int shortSize, int longSize) {
        switch (shortSize) {
            case ProcessList.NORMAL_PROTECT_PROCESS_ADJ /* 480 */:
                return ProcessList.SERVICE_B_ADJ;
            case 720:
                return 1280;
            case 1080:
                return 1920;
            case 1440:
                return 2560;
            default:
                return longSize;
        }
    }

    public void dismissRatioSwitchDialog() {
        if (this.mCurrentWarningDialog != null) {
            this.mCurrentWarningDialog.dismiss();
            this.mCurrentWarningDialog = null;
        }
    }

    public void pendingShowRatioSwitchDialog(boolean fullscreen, String pkg) {
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_RATIODIALOG:pendingShowRatioSwitchDialog fullscreen=" + fullscreen + " pkg=" + pkg);
        }
        this.mPendingFlag = true;
        this.mPendingChangeValue = fullscreen;
        this.mPendingChangePkg = pkg;
    }

    public void checkPendingDialog() {
        if (this.mPendingFlag && this.mCurrentPkg != null && this.mCurrentPkg.equals(this.mPendingChangePkg)) {
            showRatioSwitchDialog("pendingSwitch", this.mPendingChangeValue);
        }
    }

    public void showRatioSwitchDialog(final String source, final boolean fullscreen) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.4
            @Override // java.lang.Runnable
            public void run() {
                String path3;
                if (VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog != null) {
                    VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog.dismiss();
                    VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog = null;
                }
                if (IVivoRatioControllerUtils.DEBUG) {
                    VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIODIALOG:showRatioSwitchDialog source=" + source + "fullscreen=" + fullscreen);
                }
                VivoRatioControllerUtilsImpl.this.mDialogChangeValue = fullscreen;
                Display display = VivoRatioControllerUtilsImpl.this.mContext.getDisplay();
                if (display != null && (display.getDisplayId() == 0 || 4096 == display.getDisplayId())) {
                    ConfirmDialogListener listener = VivoRatioControllerUtilsImpl.this.new ConfirmDialogListener(VivoRatioControllerUtilsImpl.this.mContext, VivoRatioControllerUtilsImpl.this.mHandler);
                    String paddingString = "";
                    if (VivoRatioControllerUtilsImpl.this.getIsTierProduct()) {
                        VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog = new AlertDialog.Builder(VivoRatioControllerUtilsImpl.this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT)).setNegativeButton(R.string.cancel, listener).setPositiveButton(R.string.ok, listener).create();
                        paddingString = "\n";
                    } else {
                        VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog = new AlertDialog.Builder(VivoRatioControllerUtilsImpl.this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT)).setTitle(51249751).setNegativeButton(R.string.cancel, listener).setPositiveButton(R.string.ok, listener).create();
                    }
                    if (!"pendingSwitch".equals(source)) {
                        String path1 = VivoRatioControllerUtilsImpl.this.mContext.getString(51249752);
                        String path2 = VivoRatioControllerUtilsImpl.this.mContext.getString(51249753);
                        if (VivoRatioControllerUtilsImpl.this.isDualDisplay) {
                            path3 = VivoRatioControllerUtilsImpl.this.mContext.getString(51249755);
                        } else if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT) {
                            path2 = VivoRatioControllerUtilsImpl.this.mContext.getString(51249757);
                            path3 = VivoRatioControllerUtilsImpl.this.mContext.getString(51249756);
                        } else {
                            path3 = VivoRatioControllerUtilsImpl.this.mContext.getString(51249754);
                        }
                        VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog.setMessage(paddingString + VivoRatioControllerUtilsImpl.this.mContext.getString(51249748) + "\n\n" + String.format(VivoRatioControllerUtilsImpl.this.mContext.getString(51249749), path1, path2, path3));
                    } else {
                        VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog.setMessage(paddingString + VivoRatioControllerUtilsImpl.this.mContext.getString(51249748));
                    }
                    VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog.getWindow().setType(VivoAdspCmdAnchor.VIVO_AUDIO_MM_EVENTTYPE);
                    VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog.getWindow().getAttributes().setTitle("RatioSwitchAlert");
                    VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog.getWindow().setGravity(80);
                    WindowManager.LayoutParams lp = VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog.getWindow().getAttributes();
                    lp.privateFlags |= 16;
                    VivoRatioControllerUtilsImpl.this.mSwitchingPkg = VivoRatioControllerUtilsImpl.this.mCurrentPkg;
                    if (!VivoRatioControllerUtilsImpl.OVERSEA) {
                        VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog.setOnShowListener(new DialogInterface.OnShowListener() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.4.1
                            @Override // android.content.DialogInterface.OnShowListener
                            public void onShow(DialogInterface dialog) {
                                Button positiveButton = ((AlertDialog) dialog).getButton(-1);
                                Button negativeButton = ((AlertDialog) dialog).getButton(-2);
                                if (VivoRatioControllerUtilsImpl.this.mThemeIconManager != null) {
                                    int color = VivoRatioControllerUtilsImpl.this.mThemeIconManager.getSystemPrimaryColor();
                                    VSlog.i(VivoRatioControllerUtilsImpl.TAG, " color: " + Integer.toHexString(color));
                                    positiveButton.setTextColor(color);
                                    negativeButton.setTextColor(color);
                                }
                            }
                        });
                    }
                    VivoRatioControllerUtilsImpl.this.mCurrentWarningDialog.show();
                }
                VivoRatioControllerUtilsImpl.this.mPendingFlag = false;
            }
        });
    }

    public void reLaunchCurrentApplication(Context context, Handler handler, boolean landscape) {
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_RATIODIALOG:reLaunchCurrentApplication mCurrentPkg=" + this.mCurrentPkg + " mSwitchingPkg=" + this.mSwitchingPkg + " mCurrentAppOrientation=" + this.mCurrentAppOrientation);
        }
        try {
            if (this.mSwitchingPkg != null) {
                PackageManager pm = context.getPackageManager();
                int userId = ActivityManager.getCurrentUser();
                pm.getPackageInfoAsUser(this.mSwitchingPkg, 0, userId);
                this.sIsRelaunching = true;
                this.mPendingRestartPkg = this.mSwitchingPkg;
                Intent intent = getLaunchIntentForPackage(this.mSwitchingPkg, userId, context);
                if (DEBUG) {
                    VSlog.d(TAG, "DEBUG_RATIODIALOG:reLaunchCurrentApplication intent=" + intent);
                }
                if (intent != null) {
                    intent.addFlags(268435456);
                    intent.addFlags(2097152);
                    intent.addFlags(65536);
                    context.startActivityAsUser(intent, UserHandle.CURRENT);
                }
                handler.postDelayed(new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.5
                    @Override // java.lang.Runnable
                    public void run() {
                        VSlog.v(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIODIALOG:sIsRelaunching setting false");
                        VivoRatioControllerUtilsImpl.this.sIsRelaunching = false;
                    }
                }, 1000L);
            }
        } catch (Exception e) {
        }
    }

    private class ConfirmDialogListener implements DialogInterface.OnClickListener {
        Context listenerContext;
        Handler mHandler;

        ConfirmDialogListener(Context context, Handler handler) {
            this.listenerContext = null;
            this.mHandler = null;
            this.listenerContext = context;
            this.mHandler = handler;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialog, int which) {
            if (which == -1) {
                final boolean landscape = VivoRatioControllerUtilsImpl.this.isLandscape;
                if (IVivoRatioControllerUtils.DEBUG) {
                    VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIODIALOG:onClick " + dialog + " which=" + which + " mDialogChangeValue=" + VivoRatioControllerUtilsImpl.this.mDialogChangeValue + " ,delayLaunch=" + VivoRatioControllerUtilsImpl.this.delayLaunch + " landscape=" + landscape);
                }
                VivoRatioControllerUtilsImpl.this.updateUserModifiedSettings(this.listenerContext, VivoRatioControllerUtilsImpl.this.mCurrentPkg, VivoRatioControllerUtilsImpl.this.mDialogChangeValue);
                if (landscape) {
                    Intent intent = new Intent();
                    intent.setComponent(new ComponentName("com.vivo.daemonService", "com.vivo.daemonService.ratioapsect.RatioMaskActivity"));
                    try {
                        intent.addFlags(268435456);
                        intent.addFlags(2097152);
                        intent.addFlags(65536);
                        this.listenerContext.startActivity(intent);
                    } catch (Exception e) {
                        VSlog.e(VivoRatioControllerUtilsImpl.TAG, "start RatioMaskActivity err=" + e.getMessage());
                    }
                }
                IActivityManager am = ActivityManagerNative.getDefault();
                try {
                    am.forceStopPackageWithMode(VivoRatioControllerUtilsImpl.this.mSwitchingPkg, ActivityManager.getCurrentUser(), 1);
                } catch (Exception e2) {
                }
                if (IVivoRatioControllerUtils.DEBUG) {
                    VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIODIALOG: forceStopPackage end");
                }
                if (landscape) {
                    this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.ConfirmDialogListener.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoRatioControllerUtilsImpl.this.reLaunchCurrentApplication(ConfirmDialogListener.this.listenerContext, ConfirmDialogListener.this.mHandler, landscape);
                        }
                    }, VivoRatioControllerUtilsImpl.this.delayLaunch);
                    return;
                } else {
                    this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.ConfirmDialogListener.2
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoRatioControllerUtilsImpl.this.reLaunchCurrentApplication(ConfirmDialogListener.this.listenerContext, ConfirmDialogListener.this.mHandler, landscape);
                        }
                    }, 100L);
                    return;
                }
            }
            if (which != -2 || !IVivoRatioControllerUtils.DEBUG) {
                return;
            }
            VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIODIALOG:onClick " + dialog + " which=" + which);
        }
    }

    public boolean isNavigationBarGestureOff(Context context) {
        try {
            boolean isNavGestureOff = Settings.Secure.getInt(context.getContentResolver(), "navigation_gesture_on") == 0;
            return isNavGestureOff;
        } catch (Exception e) {
            if (DEBUG) {
                VSlog.w(TAG, "Get navigation bar settings error : SettingNotFoundException");
            }
            return true;
        }
    }

    public View addRatioSwitchView() {
        if (!this.mIsDefaultDisplay) {
            return null;
        }
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_RATIOSWITCH:addRatioSwitchView ");
        }
        if (this.mRatioSwitchView != null) {
            if (DEBUG) {
                VSlog.e(TAG, "DEBUG_RATIOSWITCH:addRatioSwitchView should be called once!");
            }
            return this.mRatioSwitchView;
        }
        LayoutInflater inflater = LayoutInflater.from(this.mContext);
        final View rootView = inflater.inflate(50528453, (ViewGroup) null);
        rootView.setBackgroundColor(0);
        rootView.setVisibility(8);
        this.mRatioSwitchButton = (TextView) rootView.findViewById(51183998);
        this.mRatioSwitchButton.setOnClickListener(new View.OnClickListener() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.8
            @Override // android.view.View.OnClickListener
            public void onClick(View v) {
                if (IVivoRatioControllerUtils.DEBUG) {
                    VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIODIALOG:onClick " + v + " mSwitchingPkg=" + VivoRatioControllerUtilsImpl.this.mSwitchingPkg);
                }
                VivoRatioControllerUtilsImpl.this.showRatioSwitchDialog("buttonTrigger", true);
            }
        });
        DisplayMetrics metrics = this.mContext.getResources().getDisplayMetrics();
        float density = metrics.density;
        int height = (int) (16.0f * density);
        int width = Math.min(metrics.heightPixels, metrics.widthPixels);
        this.mRationTagView = new TagView(this.mRatioSwitchButton, 51249747, width, height);
        this.mNaviCover = rootView.findViewById(51183906);
        this.mNaviCover.setVisibility(8);
        final WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1, -1, VBoostConstants.EVENT_ID_MAX, R.id.KEYCODE_MOVE_END, -2);
        lp.softInputMode = 32;
        lp.screenOrientation = 3;
        lp.privateFlags |= 16;
        lp.setTrustedOverlay();
        lp.setTitle("RatioSwitchButtonView");
        final WindowManager wm = (WindowManager) this.mContext.getSystemService("window");
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.9
            @Override // java.lang.Runnable
            public void run() {
                if (IVivoRatioControllerUtils.DEBUG) {
                    VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOSWITCH:addRatioSwitchView addView");
                }
                try {
                    wm.addView(rootView, lp);
                } catch (Exception e) {
                    if (IVivoRatioControllerUtils.DEBUG) {
                        VSlog.d(VivoRatioControllerUtilsImpl.TAG, "DEBUG_RATIOSWITCH:addRatioSwitchView fail, e:" + e);
                    }
                    VivoRatioControllerUtilsImpl.this.mRatioSwitchView = null;
                }
            }
        });
        this.mRatioSwitchView = rootView;
        return rootView;
    }

    public void updateCurrentWindowState(WindowManagerPolicy.WindowState win, WindowManager.LayoutParams attrs, Rect appBounds) {
        this.mCurrentPkg = attrs.packageName;
        this.mAppBounds.set(appBounds);
        this.mCurrentAppOrientation = -1;
    }

    public void resetCurrentAppBound() {
        this.mAppBounds.set(0, 0, 0, 0);
    }

    public void updateRatioView(int State, final int bgColor, final int rotation, final int ratioViewBound) {
        if (this.mRatioSwitchView == null) {
            addRatioSwitchView();
        }
        if (this.mNaviCover != null) {
            this.mNaviCover.setVisibility(8);
        }
        if (this.mLastRatioState != State) {
            this.mLastRatioState = State;
            switch (State) {
                case 0:
                    this.mHandler.post(this.mShowRatioViewTransparent);
                    break;
                case 1:
                    this.mHandler.post(this.mShowRatioViewTransparent);
                    break;
                case 2:
                    this.mHandler.post(this.mShowRatioViewTransparent);
                    break;
                case 3:
                    this.mHandler.post(this.mHideRatioView);
                    break;
            }
        }
        boolean z = true;
        if (rotation != 1 && rotation != 3) {
            z = false;
        }
        this.isLandscape = z;
        if (this.mLastRotation != rotation || this.mLastRatioViewBound != ratioViewBound) {
            this.mLastRotation = rotation;
            this.mLastRatioViewBound = ratioViewBound;
            this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoRatioControllerUtilsImpl.10
                @Override // java.lang.Runnable
                public void run() {
                    if (VivoRatioControllerUtilsImpl.this.mRatioSwitchButton != null) {
                        VivoRatioControllerUtilsImpl.this.mRationTagView.updateOrientation(rotation, ratioViewBound);
                        VivoRatioControllerUtilsImpl.this.mRationTagView.setTextColor(VivoRatioControllerUtilsImpl.this.isBgColorLight(bgColor, KernelConfig.DEMURA_ENABLE) ? -6184543 : -1711276033);
                    }
                }
            });
        }
    }

    private int getGrayValue(int color) {
        int r = (color >> 16) & 255;
        int g = (color >> 8) & 255;
        int b = color & 255;
        int gray = (int) ((r * 0.3d) + (b * 0.59d) + (g * 0.11d));
        return gray;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isBgColorLight(int bgColor, int threshold) {
        int gray = getGrayValue(bgColor);
        if (gray < threshold) {
            return false;
        }
        return true;
    }

    private void hideRatioView() {
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_RATIOSWITCH:hideRatioSwitch");
        }
        this.mRatioSwitchView.setVisibility(8);
    }

    private void showRatioViewFollowSystem() {
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_RATIOSWITCH:mShowRatioViewFollowSystem");
        }
        if (this.mRatioSwitchView == null) {
            return;
        }
        this.mRatioSwitchView.setVisibility(0);
    }

    private void showRatioViewWhite() {
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_RATIOSWITCH:mShowRatioViewWhite");
        }
        if (this.mRatioSwitchView == null) {
            return;
        }
        this.mRatioSwitchView.setBackgroundColor(-723724);
        this.mRatioSwitchView.setVisibility(0);
    }

    private void showRatioViewBlack() {
        if (DEBUG) {
            VSlog.d(TAG, "DEBUG_RATIOSWITCH:mShowRatioViewBlack");
        }
        if (this.mRatioSwitchView == null) {
            return;
        }
        this.mRatioSwitchView.setBackgroundColor(VivoMultiLandsAppConfig.DEFAULT_SPLIT_BAR_COLOR);
        this.mRatioSwitchView.setVisibility(0);
    }

    public DisplayMetrics getCurrentMetrics(Context context) {
        if (this.mMetrics == null) {
            DisplayMetrics metrics = new DisplayMetrics();
            DisplayManager displayManager = (DisplayManager) context.getSystemService("display");
            displayManager.getDisplay(0).getMetrics(metrics);
            this.mMetrics = metrics;
        }
        if (DEBUG) {
            VSlog.e(TAG, "getCurrentMetrics " + this.mMetrics);
        }
        return this.mMetrics;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void retriveListMapFromSettings(String uriString, HashMap<String, ArrayList<String>> map) {
        Cursor cursor;
        if (DEBUG) {
            VSlog.d(TAG_MULTI, "DEBUG_RATIOLIST:retriveListMapFromSettings from " + uriString);
        }
        if (map == null) {
            return;
        }
        map.clear();
        ContentResolver resolver = this.mContext.getContentResolver();
        Cursor cursor2 = null;
        try {
            try {
                cursor = resolver.query(Uri.parse(uriString), null, null, null, null);
                if (DEBUG) {
                    VSlog.d(TAG_MULTI, "DEBUG_RATIOLIST:retriveListMapFromSettings , cursor =  " + cursor);
                }
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (DEBUG) {
                        VSlog.d(TAG_MULTI, "DEBUG_RATIOLIST:retriveListMapFromSettings , cursor size =  " + cursor.getCount());
                    }
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            String pkg = cursor.getString(0);
                            String version = cursor.getString(1);
                            if (DEBUG) {
                                VSlog.d(TAG_MULTI, "DEBUG_RATIOLIST:retriveListMapFromSettings , pkg =  " + pkg + " ; version = " + version);
                            }
                            if (map.keySet().contains(pkg)) {
                                map.get(pkg).add(version);
                            } else {
                                ArrayList<String> versionList = new ArrayList<>();
                                versionList.add(version);
                                map.put(pkg, versionList);
                            }
                            cursor.moveToNext();
                        }
                    } else if (DEBUG) {
                        VSlog.d(TAG_MULTI, "retriveListMapFromSettings:no data!");
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG_MULTI, "retriveListMapFromSettings:open database error! " + e.fillInStackTrace());
                if (0 != 0) {
                    cursor2.close();
                }
            }
            if (cursor != null) {
                cursor.close();
            }
            if (DEBUG) {
                VSlog.d(TAG_MULTI, "retriveListMapFromSettings end  map=" + map);
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    cursor2.close();
                } catch (Exception e2) {
                }
            }
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:59:0x0118  */
    /* JADX WARN: Removed duplicated region for block: B:84:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void retriveListFromSettings(java.lang.String r20, java.util.ArrayList<java.lang.String> r21) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 336
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.VivoRatioControllerUtilsImpl.retriveListFromSettings(java.lang.String, java.util.ArrayList):void");
    }

    private void checkAddPkg(ArrayList<String> list, String pkgName) {
        if (!list.contains(pkgName)) {
            list.add(pkgName);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkStoryCaptureUINeedsAdapter(String uri, String moduleName, String engineVersion) {
        String[] selectionArgs;
        boolean isOn = true;
        ContentResolver resolver = this.mContext.getContentResolver();
        if (engineVersion == null || "".equals(engineVersion)) {
            String[] selectionArgs2 = {moduleName};
            selectionArgs = selectionArgs2;
        } else {
            String[] selectionArgs3 = {moduleName, engineVersion};
            selectionArgs = selectionArgs3;
        }
        Cursor cursor = null;
        try {
            try {
                cursor = resolver.query(Uri.parse(uri), null, null, selectionArgs, null);
                VSlog.d("StoryCaptureUI", "checkStoryCaptureUINeedsAdapter : cursor = " + cursor);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            int id = cursor.getInt(cursor.getColumnIndex(VivoDragDropReport.REPORT_ID_KEY));
                            String module = cursor.getString(cursor.getColumnIndex("module_name"));
                            String itemName = cursor.getString(cursor.getColumnIndex("item_name"));
                            String itemValue = cursor.getString(cursor.getColumnIndex("item_value"));
                            cursor.moveToNext();
                            VSlog.d("StoryCaptureUI", "id = " + id);
                            VSlog.d("StoryCaptureUI", "module = " + module);
                            VSlog.d("StoryCaptureUI", "itemName = " + itemName);
                            VSlog.d("StoryCaptureUI", "itemValue = " + itemValue);
                            if (Integer.parseInt(itemValue) == 0) {
                                isOn = false;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                VSlog.w(TAG, "Exception in checkStoryCaptureUINeedsAdapter", e);
                if (cursor != null) {
                }
            }
            return isOn;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    public boolean needsLetterBoxOnSecondaryDisplay(ApplicationInfo appInfo) {
        if (!MultiDisplayManager.isMultiDisplay || !ENABLE_SECONDARY_DISPLAY_LETTERBOX) {
            return false;
        }
        if (appInfo == null) {
            VSlog.d(TAG_MULTI, " needsLetterBoxOnSecondaryDisplay : return true for NULL");
            return true;
        }
        boolean isBackScreenSettingOnForPackage = isBackScreenSettingOnForPackage(appInfo);
        if (DEBUG) {
            VSlog.d(TAG_MULTI, " needsLetterBoxOnSecondaryDisplay : return " + (!isBackScreenSettingOnForPackage) + " for " + appInfo.packageName);
        }
        return !isBackScreenSettingOnForPackage;
    }

    private boolean isBackScreenSettingOnForPackage(ApplicationInfo appInfo) {
        if (isVivoApp(appInfo)) {
            if (DEBUG) {
                VSlog.d(TAG_MULTI, " isBackScreenOnForPackage : return TRUE due to isVivoApp for " + appInfo.packageName);
            }
            return true;
        }
        if (!isAdaptedThirdPartApplication(appInfo)) {
            if (DEBUG) {
                VSlog.d(TAG_MULTI, " isBackScreenOnForPackage : return FALSE due to !isAdaptedThirdPartApplication for " + appInfo.packageName);
            }
            return false;
        }
        if (this.sBackFullScreenIsOn) {
            if (DEBUG) {
                VSlog.d(TAG_MULTI, " isBackScreenOnForPackage : return TRUE due to sBackFullScreenIsOn for " + appInfo.packageName);
            }
            return true;
        }
        if (this.mUserSettingBackScreenMap.keySet().contains(appInfo.packageName)) {
            int isFullScreenForBack = this.mUserSettingBackScreenMap.get(appInfo.packageName).intValue();
            if (isFullScreenForBack == 1) {
                if (DEBUG) {
                    VSlog.d(TAG_MULTI, " isBackScreenOnForPackage : return TRUE due to user modify for " + appInfo.packageName);
                }
                return true;
            }
            if (DEBUG) {
                VSlog.d(TAG_MULTI, " isBackScreenOnForPackage : return FALSE due to user modify for " + appInfo.packageName);
            }
            return false;
        }
        if (DEBUG) {
            VSlog.d(TAG_MULTI, " isBackScreenOnForPackage : return TRUE due to isAdaptedThirdPartApplication for " + appInfo.packageName);
        }
        return true;
    }

    public boolean shouldRebootWhileSwitch(String pkgName) throws PackageManager.NameNotFoundException {
        ApplicationInfo aInfo = null;
        try {
            aInfo = this.mPackageManager.getApplicationInfo(pkgName, 128);
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.w(TAG, "Error while getApplicationInfo for " + pkgName, e);
        }
        if (aInfo != null) {
            return shouldRebootDueToDisplayChange(aInfo);
        }
        return true;
    }

    private boolean shouldRebootDueToDisplayChange(ApplicationInfo appInfo) {
        return (isVivoApp(appInfo) || isAdaptedThirdPartApplication(appInfo) || !isBackScreenSettingOnForPackage(appInfo)) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSettingsChangedForBackScreenLocked() {
        OnRatioChangeListener listener;
        this.mLastUserSettingBackScreenMap.putAll((ArrayMap<? extends String, ? extends Integer>) this.mUserSettingBackScreenMap);
        this.mUserSettingBackScreenMap.clear();
        if (DEBUG) {
            VLog.d(TAG_MULTI, "handleSettingsChangedForBackScreenLocked mLastUserSettingBackScreenMap size is:" + this.mLastUserSettingBackScreenMap.size());
        }
        mChangingPkg = null;
        this.mUserSettingBackScreenMap = getUserSettingBackScreenMap(this.mContext);
        if (DEBUG) {
            VSlog.d(TAG_MULTI, "handleSettingsChangedForBackScreenLocked.mUserSettingBackScreenMap size:" + (this.mUserSettingBackScreenMap != null ? Integer.valueOf(this.mUserSettingBackScreenMap.size()) : "null"));
        }
        if (mChangingPkg != null) {
            synchronized (mCallbacks) {
                for (int i = 0; i < mCallbacks.size(); i++) {
                    String pkgName = mCallbacks.valueAt(i);
                    if (mChangingPkg.equals(pkgName) && (listener = mCallbacks.keyAt(i)) != null) {
                        if (DEBUG) {
                            VSlog.d(TAG_MULTI, "handleSettingsChangedForBackScreenLocked :  ; mChangingPkg = " + mChangingPkg);
                        }
                        listener.onRatioChange();
                    }
                }
            }
        }
    }

    private ArrayMap<String, Integer> getUserSettingBackScreenMap(Context context) {
        ArrayMap<String, Integer> arrayMap = new ArrayMap<>();
        if (context == null) {
            return arrayMap;
        }
        String string = Settings.Secure.getString(context.getContentResolver(), "modified_back_screen_display_apps");
        if (TextUtils.isEmpty(string)) {
            return arrayMap;
        }
        String[] strArrSplit = string.replace(" ", "").split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
        if (strArrSplit.length == 0) {
            return arrayMap;
        }
        for (String str : strArrSplit) {
            if (str.length() > 0) {
                String str2 = "";
                int i = 0;
                try {
                    str2 = str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)[0];
                    i = "1".equals(str.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)[1]) ? 1 : 0;
                } catch (Exception e) {
                    if (DEBUG) {
                        VSlog.w(TAG_MULTI, "getUserSettingBackScreenMap: " + e);
                    }
                }
                if (!arrayMap.containsKey(str2)) {
                    arrayMap.put(str2, Integer.valueOf(i));
                    if (this.mLastUserSettingBackScreenMap.containsKey(str2)) {
                        if (this.mLastUserSettingBackScreenMap.get(str2).intValue() != i) {
                            mChangingPkg = str2;
                            mChangingStatus = i != 0;
                            if (DEBUG) {
                                VSlog.d(TAG_MULTI, "getUserSettingBackScreenMap : packageName change:" + str2 + ",status is:" + i);
                            }
                        }
                        this.mLastUserSettingBackScreenMap.remove(str2);
                    } else {
                        mChangingPkg = str2;
                        mChangingStatus = true;
                        if (DEBUG) {
                            VSlog.d(TAG_MULTI, "getUserSettingBackScreenMap : packageName ADD:" + str2 + ",status is:" + i);
                        }
                    }
                    if (DEBUG) {
                        VSlog.d(TAG_MULTI, "getUserSettingBackScreenMap : packageName is:" + str2 + ",status is:" + i);
                    }
                }
            }
        }
        this.mLastUserSettingBackScreenMap.clear();
        if (DEBUG) {
            VLog.d(TAG_MULTI, "getUserSettingBackScreenMap userModifiedMap size is:" + arrayMap.size());
        }
        return arrayMap;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isVivoApp(ApplicationInfo appInfo) {
        if (this.ALL_ADAPTER) {
            return true;
        }
        if (appInfo != null) {
            return (isSystemApp(appInfo) || this.sVivoSignaturesAppList.contains(appInfo.packageName)) && !isGMSApp(appInfo.packageName);
        }
        VSlog.d(TAG_MULTI, " isVivoApp : return false for NULL");
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void retriveVivoSignaturesAppList() {
        if (DEBUG) {
            VSlog.d(TAG_MULTI, "retriveVivoSignaturesAppList START.");
        }
        List<ApplicationInfo> apps = this.mPackageManager.getInstalledApplications(0);
        if (DEBUG) {
            VSlog.d(TAG_MULTI, "retriveVivoSignaturesAppList for COUNT : " + apps.size());
        }
        for (ApplicationInfo app : apps) {
            if (checkVivoSignaturesApp(app)) {
                if (DEBUG) {
                    VSlog.d(TAG_MULTI, "retriveVivoSignaturesAppList: add vivoApp " + app.packageName);
                }
                this.sVivoSignaturesAppList.add(app.packageName);
            }
        }
        if (DEBUG) {
            VSlog.d(TAG_MULTI, "retriveVivoSignaturesAppList END.");
        }
    }

    private boolean checkVivoSignaturesApp(ApplicationInfo appInfo) {
        return this.mPackageManager.checkSignatures(VivoPermissionUtils.OS_PKG, appInfo.packageName) == 0 || this.mPackageManager.checkSignatures("com.android.providers.contacts", appInfo.packageName) == 0 || this.mPackageManager.checkSignatures("com.android.providers.media", appInfo.packageName) == 0;
    }

    private boolean isSystemApp(ApplicationInfo appInfo) {
        if (appInfo == null) {
            return false;
        }
        return ((appInfo.flags & 1) == 0 && (appInfo.flags & 128) == 0) ? false : true;
    }

    private boolean isGMSApp(String pkgName) {
        if (pkgName != null) {
            if (this.mOtherGMSApp.contains(pkgName) || pkgName.contains("com.google.android")) {
                if (DEBUG) {
                    VSlog.d(TAG_MULTI, "isGMSApp : " + pkgName);
                    return true;
                }
                return true;
            }
            return false;
        }
        return false;
    }

    public void registerCallback(OnRatioChangeListener callback, String pkgName) {
        synchronized (mCallbacks) {
            if (mCallbacks.get(callback) != null) {
                return;
            }
            mCallbacks.put(callback, pkgName);
        }
    }

    public void unregisterCallback(OnRatioChangeListener callback) {
        if (callback == null) {
            throw new IllegalArgumentException("pkgName must not be null");
        }
        synchronized (mCallbacks) {
            String pkgName = mCallbacks.get(callback);
            if (DEBUG) {
                VSlog.d(TAG_MULTI, "unregisterCallback : pkgName = " + pkgName + " ; callback = " + callback);
            }
            mCallbacks.remove(callback);
        }
    }

    final class TagView {
        private Bitmap mBitmap;
        private Context mContext;
        private RotateDrawable mDrawable;
        private int mHeight;
        private StaticLayout.Builder mLayoutBuilder;
        private int mRotation;
        private int mSize;
        private CharSequence mText;
        private int mTextColor;
        private int mTextId;
        private float mTextSize;
        private View mView;
        private int mWidth;
        private int mLevel = 0;
        private final String TEXT_COLOR = "#FF818181";
        private final int TEXT_SIZE = 14;

        public TagView(View tag, int resId, int width, int height) {
            this.mView = tag;
            this.mTextId = resId;
            this.mContext = tag.getContext();
            float density = this.mContext.getResources().getDisplayMetrics().density;
            this.mTextSize = (int) (14.0f * density);
            this.mTextColor = Color.parseColor("#FF818181");
            this.mText = this.mContext.getString(this.mTextId);
            this.mDrawable = new RotateDrawable();
            this.mDrawable.setFromDegrees(0.0f);
            this.mDrawable.setToDegrees(360.0f);
            this.mDrawable.setPivotXRelative(false);
            this.mDrawable.setPivotYRelative(false);
            this.mView.setBackground(this.mDrawable);
            this.mBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888, true);
            onSizeChanged(0, 0, width, height);
        }

        private void createTextLayout(int color, float size, int width) {
            TextPaint paint = new TextPaint();
            paint.setTextSize(size);
            paint.setColor(color);
            paint.setAntiAlias(true);
            this.mLayoutBuilder = StaticLayout.Builder.obtain(new String(), 0, 0, paint, width);
            this.mLayoutBuilder.setEllipsize(TextUtils.TruncateAt.END);
            this.mLayoutBuilder.setMaxLines(1);
            this.mLayoutBuilder.setAlignment(Layout.Alignment.ALIGN_CENTER);
            this.mLayoutBuilder.setEllipsizedWidth(width);
        }

        private void createTextDrawable(CharSequence str, int height) {
            Canvas canvas = new Canvas(this.mBitmap);
            canvas.drawColor(0, PorterDuff.Mode.CLEAR);
            this.mLayoutBuilder.setText(str);
            StaticLayout layout = this.mLayoutBuilder.build();
            canvas.save();
            canvas.translate(0.0f, (height - layout.getHeight()) / 2);
            layout.draw(canvas);
            canvas.restore();
            BitmapDrawable drawable = new BitmapDrawable(this.mBitmap);
            drawable.setGravity(17);
            DisplayMetrics metrics = this.mContext.getResources().getDisplayMetrics();
            drawable.setTargetDensity(metrics.densityDpi);
            this.mDrawable.setDrawable(drawable);
        }

        private void updateTextAttribute() {
            updateTextAttribute(this.mTextColor, this.mTextSize, this.mText);
        }

        private void updateTextAttribute(int textColor) {
            updateTextAttribute(textColor, this.mTextSize, this.mText);
        }

        private void updateTextAttribute(float textSize) {
            updateTextAttribute(this.mTextColor, textSize, this.mText);
        }

        private void updateTextAttribute(int textColor, float textSize, CharSequence text) {
            createTextLayout(textColor, textSize, this.mWidth);
            createTextDrawable(text, this.mHeight);
        }

        private void onSizeChanged(int oldWidth, int oldHeight, int newWidth, int newHeight) {
            this.mHeight = newHeight;
            this.mWidth = newWidth;
            this.mBitmap.setWidth(this.mWidth);
            this.mBitmap.setHeight(this.mHeight);
            if (newWidth != oldWidth) {
                updateTextAttribute();
            } else if (newHeight != oldHeight) {
                createTextDrawable(this.mText, newHeight);
            }
        }

        public void setText(int resId) {
            if (resId == this.mTextId) {
                return;
            }
            this.mTextId = resId;
            this.mText = this.mContext.getString(this.mTextId);
            createTextDrawable(this.mText, this.mHeight);
        }

        public void setText(CharSequence str) {
            if (TextUtils.equals(str, this.mText)) {
                return;
            }
            this.mTextId = 0;
            this.mText = str;
            createTextDrawable(this.mText, this.mHeight);
        }

        public void setTextColor(int color) {
            if (this.mTextColor == color) {
                return;
            }
            this.mTextColor = color;
            updateTextAttribute(color);
        }

        public void setTextSize(float size) {
            if (size == this.mTextSize) {
                return;
            }
            this.mTextSize = size;
            updateTextAttribute(size);
        }

        public void setHeight(int height) {
            if (height == this.mHeight) {
                return;
            }
            onSizeChanged(this.mWidth, this.mHeight, this.mWidth, height);
        }

        public void setWidth(int width) {
            if (width == this.mWidth) {
                return;
            }
            onSizeChanged(this.mWidth, this.mHeight, width, this.mHeight);
        }

        public void onDestroy() {
            if (this.mBitmap != null && !this.mBitmap.isRecycled()) {
                this.mBitmap.recycle();
            }
        }

        public void updateOrientation(int rotation, int size) {
            int level;
            if (this.mRotation == rotation && this.mSize == size) {
                return;
            }
            this.mRotation = rotation;
            this.mSize = size;
            float pivotX = this.mWidth / 2;
            float pivotY = this.mHeight / 2;
            if (this.mRotation == 1 || this.mRotation == 3) {
                pivotX = this.mSize / 2;
                pivotY = this.mWidth / 2;
            }
            this.mDrawable.setPivotX(pivotX);
            this.mDrawable.setPivotY(pivotY);
            if (this.mRotation == 1) {
                level = 7500;
            } else {
                level = this.mRotation == 3 ? 2500 : 0;
            }
            this.mDrawable.setLevel(level);
        }

        public void updateLanguage() {
            if (this.mTextId == 0) {
                return;
            }
            this.mText = this.mContext.getString(this.mTextId);
            updateTextAttribute();
        }

        public void updateDensity(int density) {
            BitmapDrawable bitmapDrawable = (BitmapDrawable) this.mDrawable.getDrawable();
            bitmapDrawable.setTargetDensity(density);
        }
    }

    public void setAlienScreenCoverInsetTop(int top) {
        if (DEBUG) {
            VSlog.d(TAG, "setAlienScreenCoverInsetTop = " + top);
        }
        this.alienScreenCoverInsetTop = top;
    }

    public Rect getCurrentAppBound() {
        return this.mAppBounds;
    }

    public int getAlienScreenCoverInsetTop() {
        return this.alienScreenCoverInsetTop;
    }

    public boolean isHasNavBar() {
        return this.sVivoHasNavBar;
    }

    public boolean isGestureBarIsOn() {
        return this.sGestureBarIsOn;
    }

    public int getRatioViewMinHeight() {
        return this.ratioViewMinHeight;
    }

    public int getStatusBarHeight() {
        return this.statusBarHeight;
    }

    public float getDeviceRatio() {
        return this.sDeviceRatio;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v13, types: [int] */
    public boolean getCurvedCutoutPolicyForPackage(String str) {
        boolean zIntValue = this.mIsDefaultCurveCut;
        synchronized (userModifiedPkgMapForCurvedCutout) {
            if (this.mVivoListCenter.isSystemOrVivoApp(str)) {
                zIntValue = false;
            } else if (userModifiedPkgMapForCurvedCutout.keySet().contains(str)) {
                zIntValue = userModifiedPkgMapForCurvedCutout.get(str).intValue();
                if (DEBUG) {
                    VSlog.d(TAG, str + " CurvedCutoutPolicy ISCUTOUT: " + (zIntValue ? 1 : 0) + ".in userModified.");
                }
            } else if (sCurvedScreenBlackList.contains(str)) {
                zIntValue = true;
                zIntValue = true;
                if (DEBUG) {
                    VSlog.d(TAG, str + " CurvedCutoutPolicy ISCUTOUT: 1.in curvedScreenBlackList.");
                }
            }
        }
        return zIntValue;
    }

    public DisplayInfo getCurvedCutoutDisplayInfo(int displayId, Context context, int pid, int uid, DisplayInfo info) {
        ApplicationInfo appInfo;
        if (CURVED_SCREEN_SUPPORT && pid != Process.myPid() && (appInfo = getApplicationInfoForPid(context, pid, uid)) != null && getCurvedCutoutPolicyForPackage(appInfo.packageName) && (displayId != 0 || this.mWindowManagerInternal == null)) {
            DisplayInfo newInfo = new DisplayInfo(info);
            newInfo.appWidth -= info.logicalWidth < info.logicalHeight ? mCropWidth * 2 : 0;
            newInfo.appHeight -= info.logicalWidth < info.logicalHeight ? 0 : mCropWidth * 2;
            newInfo.logicalWidth -= info.logicalWidth < info.logicalHeight ? mCropWidth * 2 : 0;
            newInfo.logicalHeight -= info.logicalWidth < info.logicalHeight ? 0 : mCropWidth * 2;
            newInfo.largestNominalAppWidth -= info.logicalWidth < info.logicalHeight ? mCropWidth * 2 : 0;
            newInfo.smallestNominalAppWidth -= info.logicalWidth < info.logicalHeight ? mCropWidth * 2 : 0;
            newInfo.largestNominalAppHeight -= info.logicalWidth < info.logicalHeight ? 0 : mCropWidth * 2;
            newInfo.smallestNominalAppHeight -= info.logicalWidth >= info.logicalHeight ? mCropWidth * 2 : 0;
            if (DEBUG) {
                VSlog.d(TAG, "getCurvedCutoutDisplayInfo newInfo.appWidth=" + newInfo.appWidth + ",callingPid=" + pid);
            }
            return newInfo;
        }
        return info;
    }

    public WindowManagerPolicy.WindowState getCurvedCuttingWindow() {
        return mCurveCuttingWindow;
    }

    public void setCurvedCuttingWindow(WindowManagerPolicy.WindowState win) {
        mCurveCuttingWindow = win;
    }

    private static Intent getLaunchIntentForPackage(String packageName, int userId, Context context) {
        Intent intentToResolve = new Intent("android.intent.action.MAIN");
        intentToResolve.addCategory("android.intent.category.INFO");
        intentToResolve.setPackage(packageName);
        List<ResolveInfo> ris = context.getPackageManager().queryIntentActivitiesAsUser(intentToResolve, 0, userId);
        if (ris == null || ris.size() <= 0) {
            intentToResolve.removeCategory("android.intent.category.INFO");
            intentToResolve.addCategory("android.intent.category.LAUNCHER");
            intentToResolve.setPackage(packageName);
            ris = context.getPackageManager().queryIntentActivitiesAsUser(intentToResolve, 0, userId);
        }
        if (ris == null || ris.size() <= 0) {
            return null;
        }
        Intent intent = new Intent(intentToResolve);
        intent.setFlags(268435456);
        intent.setClassName(ris.get(0).activityInfo.packageName, ris.get(0).activityInfo.name);
        return intent;
    }

    public boolean getIsTierProduct() {
        return isTierProduct;
    }

    public float getRatioPolicyForFold(String pkg) {
        float res = getPadFoldFullRatio(this.mContext);
        int foldRatioPolicy = 0;
        if (pkg == null || pkg.equals("")) {
            return res;
        }
        if (!this.mVivoListCenter.isSystemOrVivoApp(pkg)) {
            if (this.userModifiedPkgMapForFoldRatio.keySet().contains(pkg)) {
                foldRatioPolicy = this.userModifiedPkgMapForFoldRatio.get(pkg).intValue();
                if (DEBUG) {
                    VSlog.d(TAG, pkg + " foldRatioPolicy: " + foldRatioPolicy + ".in userModified.");
                }
            } else if (this.sFoldScreenList.keySet().contains(pkg)) {
                if (DEBUG) {
                    VSlog.d(TAG, pkg + " isFullScreen: contains in sBlackList. NORMALIZE instead of APPSETTING");
                }
                foldRatioPolicy = this.sFoldScreenList.get(pkg).intValue();
            }
        }
        if (DEBUG) {
            VSlog.d(TAG, "getRatioPolicyForPackage for " + pkg + " return " + res);
        }
        if (foldRatioPolicy == 1) {
            return 1.3333334f;
        }
        if (foldRatioPolicy == 2) {
            return 1.7777778f;
        }
        if (foldRatioPolicy == 3) {
            return 2.3333333f;
        }
        if (foldRatioPolicy == 4) {
            return 2.0f;
        }
        return getPadFoldFullRatio(this.mContext);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFoldRatioSettingsChangedLocked() {
        handleFoldRatioSettingsChangedLocked(VivoMultiWindowConfig.KEY_DEFAULT);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFoldRatioSettingsChangedLocked(String reason) {
        synchronized (this.userModifiedPkgMapForFoldRatio) {
            this.userModifiedPkgMapForFoldRatio.clear();
            this.userModifiedPkgMapForFoldRatio = getUserModifiedPackageMapFromSettings(this.mContext, 3, reason);
            if (DEBUG) {
                VSlog.d(TAG, "handleFoldRatioSettingsChangedLocked.userModifiedPkgMapForFoldRatio size:" + (this.userModifiedPkgMapForFoldRatio != null ? Integer.valueOf(this.userModifiedPkgMapForFoldRatio.size()) : "null"));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void retriveFoldListFromsettings(String uriString, ArrayMap<String, Integer> list) {
        Cursor cursor;
        if (DEBUG) {
            VSlog.d(TAG_MULTI, "DEBUG_RATIOLIST:retriveFoldListFromSettings from " + uriString);
        }
        if (list == null) {
            return;
        }
        list.clear();
        ContentResolver resolver = this.mContext.getContentResolver();
        Cursor cursor2 = null;
        try {
            try {
                cursor = resolver.query(ContentProvider.maybeAddUserId(Uri.parse(uriString), ActivityManager.getCurrentUser()), null, null, null, null);
                if (cursor != null) {
                    cursor.moveToFirst();
                    if (cursor.getCount() > 0) {
                        while (!cursor.isAfterLast()) {
                            String pkg = cursor.getString(cursor.getColumnIndex(FOLD_LIST_PKGNAME));
                            int ratio_option = cursor.getInt(cursor.getColumnIndex(FOLD_LIST_RATIO));
                            cursor.moveToNext();
                            if (DEBUG) {
                                VSlog.d(TAG_MULTI, "DEBUG_RATIOLIST: get pkg = " + pkg);
                            }
                            list.put(pkg, Integer.valueOf(ratio_option));
                        }
                    } else if (DEBUG) {
                        VSlog.d(TAG_MULTI, "DEBUG_RATIOLIST:no data!");
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG_MULTI, "DEBUG_RATIOLIST:open database error! " + e.fillInStackTrace());
                if (0 != 0) {
                    cursor2.close();
                }
            }
            if (cursor != null) {
                cursor.close();
            }
            if (DEBUG) {
                VSlog.d(TAG_MULTI, "DEBUG_RATIOLIST:retriveListFromSettings end  list=" + list);
            }
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    cursor2.close();
                } catch (Exception e2) {
                }
            }
            throw th;
        }
    }

    Handler getRatioUtilHandlerInstance() {
        if (sHandler == null) {
            synchronized (this.mLock) {
                if (sHandler == null) {
                    HandlerThread thread = new HandlerThread("RatioUtilHandler");
                    thread.start();
                    sHandler = new Handler(thread.getLooper());
                }
            }
        }
        return sHandler;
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
}
