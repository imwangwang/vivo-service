package com.android.server.wm;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.servertransaction.ActivityResultItem;
import android.app.servertransaction.ResumeActivityItem;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.ContentObserver;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.hardware.camera2.CameraManager;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.FtFeature;
import android.util.Slog;
import android.util.SparseArray;
import android.util.VivoMwUtils;
import android.view.Display;
import android.view.InsetsSource;
import android.view.MotionEvent;
import android.view.SurfaceControl;
import android.view.WindowManager;
import android.view.WindowManagerPolicyConstants;
import android.view.animation.Animation;
import android.window.TaskSnapshot;
import com.android.internal.os.BackgroundThread;
import com.android.internal.os.PerfThread;
import com.android.server.FgThread;
import com.android.server.am.ActivityManagerService;
import com.android.server.inputmethod.InputMethodManagerInternal;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.multilandswin.VivoMultiLandsWinAnimation;
import com.android.server.multilandswin.config.VivoMultiLandsAppConfig;
import com.android.server.multilandswin.config.VivoMultiLandsBaseConfig;
import com.android.server.multilandswin.config.VivoMultiLandsConfigManager;
import com.android.server.multilandswin.config.VivoMultiLandsSpecialListManager;
import com.android.server.multilandswin.db.DragRatioSpUtil;
import com.android.server.pm.UserManagerService;
import com.android.server.policy.IVivoRatioControllerUtils;
import com.android.server.uri.NeededUriGrants;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.Transition;
import com.android.server.wm.VivoMultiLandsWinSplitAnimation;
import com.android.server.wm.WindowManagerInternal;
import com.vivo.multilands.NotifyMlDividerType;
import com.vivo.multilands.ui.AppFullscreenFloatingConfig;
import com.vivo.multilands.util.MultiLandsTaskScene;
import com.vivo.multilands.util.VivoMultiLandsVCodeTracker;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.policy.PolicyConstants;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.vboost.VBoostThread;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.VivoFrameworkFactory;
import vivo.app.configuration.AbsConfigurationManager;
import vivo.app.configuration.ConfigurationObserver;
import vivo.app.configuration.ContentValuesList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoMultiLandsWindowService {
    private static final String ACTION_BBKLOG_CHANGED = "android.vivo.bbklog.action.CHANGED";
    private static final String DARK_MODE_STATUS_KEY = "@int:darkModeStatus";
    private static final String DB_WECHAT_DARK_MODE_STATUS = "wechat_dark_mode_status";
    private static final String DEF_TAG = "VivoMultiLandsWindowService";
    private static final String FIRST_MULTILANDS_KEY = "first_use_multilands_key";
    private static final int FLOATING_BALL_PANEL_OPEN = 1;
    private static final float FOLDABLE_LARGE_SCREEN_RATIO = 0.6f;
    private static final String FUNC_SET_WECHAT_DARKMODE_STATUS = "setWechatDarkModeStatus";
    private static final int HEALTH_WINDOW_STATUS_OPEN = 2;
    private static final String MULTILANDS_DIALOG_TYPE = "multilands_dialog_type";
    private static final int MULTILANDS_DIALOG_TYPE_DISMISS = 2;
    private static final int MULTILANDS_DIALOG_TYPE_SHOW = 1;
    private static final String MULTILANDS_POSITION_VIRTUAL_KEY = "multilands_position_virtual_key";
    private static final String PROPERTY_ALLOW_SYSTEM_OVERRIDE = "android.window.PROPERTY_ACTIVITY_EMBEDDING_ALLOW_SYSTEM_OVERRIDE";
    public static final int STATUS_WECHAT_DARK_MODE_DARK = 1;
    public static final int STATUS_WECHAT_DARK_MODE_FOLLOW_SYSTEM = 2;
    public static final int STATUS_WECHAT_DARK_MODE_LIGHT = 0;
    private static final int TIME_REGION = 1200;
    private static final float TRANS_WINDOW_THRESHOLD = 0.9f;
    private String TAG;
    private VivoMultiLandsConfigManager mConfig;
    private DisplayContent mDisplayContent;
    public int mDisplayID;
    public String mDisplayName;
    private Context mDividerContext;
    private int mLastDensityDpi;
    private int mLastTopActivityPosition;
    private boolean mLastTopActivityVisible;
    private int mLastTopActivityWindowingMode;
    private VivoMultiLandsScene mMLScene;
    private VivoMultiLandsModeSwitcher mModeSwitcher;
    private SettingsObserver mSettingsObserver;
    private SnapshotWindow mSnapshotWin;
    private VivoMultiLandsUIManager mUI;
    private VivoMultiLandsWinAnimation mWinAnimation;
    private VivoMultiLandsWinSplitManager mWinSplitMng;
    private static final Rect CLIP_RECT_FOR_CLEAR = new Rect(0, 0, -1, -1);
    static final int FOLDABLE_INTERNAL_SCREEN_WIDTH = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.roundphone", "screenwidthforopen", "-1"));
    static final int FOLDABLE_INTERNAL_SCREEN_HEIGHT = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.roundphone", "screenhightforopen", "-1"));
    private static VivoMultiLandsWindowService sService = null;
    private static HashMap<Integer, VivoMultiLandsWindowService> sServiceMap = null;
    public static WindowManagerService mWms = null;
    public static ActivityManagerService mAms = null;
    public static ActivityTaskManagerService mAtms = null;
    public static Context mContext = null;
    public static boolean IS_VIVO_SUPPORT_ADAPTIVE_UI = FtFeature.isFeatureSupport("vivo.software.adaptiveui");
    private static BroadcastReceiver sStaticAppRatioConfigClearReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoMultiLandsWindowService.10
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String bcAction = intent.getAction();
            if ((!"android.intent.action.PACKAGE_REMOVED".equals(bcAction) && !"android.intent.action.PACKAGE_DATA_CLEARED".equals(bcAction)) || !VivoMultiLandsWindowService.isIntentNeedRemoveAppRatioConfig(context, intent)) {
                return;
            }
            String packageName = intent.getData().getSchemeSpecificPart();
            int userId = intent.getIntExtra("android.intent.extra.user_handle", 0);
            VSlog.i(VivoMultiLandsWindowService.class.getSimpleName(), "StaticAppRatioConfigClearReceiver, packageName: " + packageName + ", userId=" + userId + ",bcAction=" + bcAction);
            String defaultKey = packageName + VivoWmsFoldUiUtil.COLON_SEPARATOR + userId;
            String vivoCarKey = defaultKey + VivoWmsFoldUiUtil.COLON_SEPARATOR + "vivo_car_screen";
            DragRatioSpUtil.removeRatioRecords(context, Arrays.asList(defaultKey, vivoCarKey));
        }
    };
    public boolean isDelayRequestOrientaion = false;
    private boolean mIsInited = false;
    private boolean mDmInit = false;
    private DisplayMetrics mDm = new DisplayMetrics();
    public boolean mLastRotateCamera = false;
    private int mUserRotation = 0;
    private int mUserRotationMode = 0;
    private int mFoldMode = 1;
    private int mLastFoldMode = 0;
    private String mOpenCameraPkgName = null;
    private boolean mFirstMultiLandsWindow = true;
    private Map<Integer, Integer> mWechatDarkMode = new HashMap();
    private AbsConfigurationManager mConfigurationManager = null;
    private ContentValuesList mOnlineLocalAppLists = null;
    private DeviceStateManager deviceStateManager = null;
    private CameraManager mCameraManager = null;
    private WindowManagerInternal.AppTransitionListener appTransitionListener = null;
    private WindowManagerPolicyConstants.PointerEventListener pointerEventListener = null;
    private boolean mRecentsAnimRunning = false;
    private boolean mIsFinishLeftAndRight = false;
    private List<String> mCameraNotRotateList = null;
    public int mNavHeightOnLeft = 0;
    public int mLastNavHeightOnLeft = 0;
    public int mLastNavBarPosition = 4;
    private BroadcastReceiver mBBKLogReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoMultiLandsWindowService.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VSlog.i(VivoMultiLandsWindowService.this.TAG, "mBBKLogReceiver onReceive: " + (intent != null ? intent.getAction() : null));
            if (intent != null && "android.vivo.bbklog.action.CHANGED".equals(intent.getAction())) {
                VivoMwUtils.updateDebugConfig();
            }
        }
    };
    private final CameraManager.AvailabilityCallback mAvailabilityCallback = new CameraManager.AvailabilityCallback() { // from class: com.android.server.wm.VivoMultiLandsWindowService.5
        public void onCameraOpened(String cameraId, String packageName) {
            VSlog.i(VivoMultiLandsWindowService.this.TAG, " onCameraOpened cameraId " + cameraId + " packageId " + packageName);
            VivoMultiLandsWindowService.this.mOpenCameraPkgName = packageName;
            VivoMultiLandsWindowService.this.needRotateCameraForWeChatFloatWin(packageName);
        }

        public void onCameraClosed(String cameraId) {
            VSlog.i(VivoMultiLandsWindowService.this.TAG, " onCameraClosed cameraId " + cameraId);
            VivoMultiLandsWindowService.this.mOpenCameraPkgName = null;
        }
    };
    private BroadcastReceiver mLocaleChangedReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoMultiLandsWindowService.7
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VivoMultiLandsWindowService.this.adjustForLocale();
        }
    };
    private DeviceStateManager.DeviceStateCallback mDisplayStateCallback = new DeviceStateManager.DeviceStateCallback() { // from class: com.android.server.wm.VivoMultiLandsWindowService.8
        public void onDeviceStateChanged(DeviceState deviceState) {
            if (VivoMultiLandsWindowService.this.isVirtualDevice()) {
                VSlog.d(VivoMultiLandsWindowService.this.TAG, "onStateChanged virtual display skip");
                return;
            }
            int state = deviceState.getIdentifier();
            boolean folded = state == 0 || state == 101 || state == 102 || state == 103 || state == 104 || state == 105 || state == 106;
            VSlog.d(VivoMultiLandsWindowService.this.TAG, "receive display fold change to: " + folded + ", state=" + state);
            VivoMultiLandsWindowService.this.mFoldMode = folded ? 2 : 1;
            if (VivoMultiLandsWindowService.this.mFoldMode != VivoMultiLandsWindowService.this.mLastFoldMode) {
                VSlog.d(VivoMultiLandsWindowService.this.TAG, "mFoldMode = " + VivoMultiLandsWindowService.this.mFoldMode);
                if (VivoMultiLandsWindowService.this.mFoldMode == 1) {
                    Slog.d(VivoMultiLandsWindowService.this.TAG, "case VivoMwUtils.MSG_BACK_TO_FOLD_FULL_DISPLAY mDisplayID:" + VivoMultiLandsWindowService.this.mDisplayID);
                    VivoMultiLandsWindowService.this.initMultiLandsDisplayMetrics();
                } else if (VivoMultiLandsWindowService.this.mFoldMode == 2) {
                    Slog.i(VivoMultiLandsWindowService.this.TAG, "case VivoMwUtils.MSG_MOVE_LATEST_TO_TOP:");
                    VivoMultiLandsWindowService.this.initMultiLandsDisplayMetrics();
                }
                VivoMultiLandsWindowService.this.mLastFoldMode = VivoMultiLandsWindowService.this.mFoldMode;
            }
        }
    };
    private BroadcastReceiver mAppConfigUpdateReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoMultiLandsWindowService.9
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VivoMultiLandsWindowService.this.processUpdateConfig(intent);
        }
    };
    private BroadcastReceiver mAppRatioConfigClearReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoMultiLandsWindowService.11
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String bcAction = intent.getAction();
            if ((!"android.intent.action.PACKAGE_REMOVED".equals(bcAction) && !"android.intent.action.PACKAGE_DATA_CLEARED".equals(bcAction)) || !VivoMultiLandsWindowService.isIntentNeedRemoveAppRatioConfig(context, intent)) {
                return;
            }
            String packageName = intent.getData().getSchemeSpecificPart();
            int userId = intent.getIntExtra("android.intent.extra.user_handle", 0);
            VSlog.i(VivoMultiLandsWindowService.this.TAG, "remove drag ratio config, packageName: " + packageName + ", userId=" + userId + ",bcAction=" + bcAction);
            VivoMultiLandsWindowService.this.getConfig().removeAppPlBoundsConfigMap(packageName, userId);
        }
    };
    private ConfigurationObserver mOnlineLocalAppListsObserver = new AnonymousClass12();
    public final Handler mHandler = new Handler(BackgroundThread.getHandler().getLooper()) { // from class: com.android.server.wm.VivoMultiLandsWindowService.13
        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoMultiLandsWindowService.this.mUI.loadWallpaper();
                    break;
                case 2:
                    Slog.i(VivoMultiLandsWindowService.this.TAG, "case VivoMwUtils.MSG_UPDATE_MAGIC_WINDOW_CONFIG:");
                    break;
                case 3:
                    try {
                        SystemProperties.set(VivoMultiLandsConstants.MUlTIWIN_FOR_CAMERA_PROP_KEY, String.format(Locale.ROOT, "%d", msg.obj));
                        break;
                    } catch (Exception e) {
                        VSlog.e(VivoMultiLandsWindowService.this.TAG, "failed to set up sys.multiwin_for_camera: " + e);
                        return;
                    }
                case 4:
                    Slog.i(VivoMultiLandsWindowService.this.TAG, "Update config at idle time.");
                    break;
                case 5:
                    Slog.i(VivoMultiLandsWindowService.this.TAG, "case VivoMwUtils.MSG_USER_SWITCH:");
                    VivoMultiLandsWindowService.this.mConfig.onUserSwitch();
                    VivoMultiLandsWindowService.this.updateSettings();
                    VivoMultiLandsWindowService.this.registerMultiWindowReceiver();
                    break;
                case 6:
                    Slog.i(VivoMultiLandsWindowService.this.TAG, "case VivoMwUtils.MSG_FORCE_STOP_PACKAGE:");
                    VivoMultiLandsWindowService.this.removeRecentMultiLandsWindowApp((String) msg.obj);
                    break;
                case 7:
                    Slog.i(VivoMultiLandsWindowService.this.TAG, "case VivoMwUtils.MSG_UPDATE_APP_CONFIG:");
                    String name = (String) msg.obj;
                    int mode = msg.arg1;
                    VivoMultiLandsWindowService.this.updateClientConfig(name, mode);
                    break;
                case 9:
                    Slog.i(VivoMultiLandsWindowService.this.TAG, "case VivoMwUtils.MSG_REPORT_USAGE_STATISTICS:");
                    break;
                case 10:
                    if (msg.obj instanceof ActivityRecord) {
                        VivoMultiLandsWindowService.this.updateStackVisibility((ActivityRecord) msg.obj, false);
                        break;
                    }
                    break;
                case 11:
                    Slog.i(VivoMultiLandsWindowService.this.TAG, "case VivoMwUtils.MSG_START_RELATE_ACT");
                    VivoMultiLandsWindowService.this.startAttachedPage(msg.obj, msg.arg1);
                    break;
                case 12:
                    VivoMultiLandsWindowService.this.updateSystemBoundSize();
                    break;
                case 13:
                    VivoMultiLandsWindowService.this.processLocaleChange(msg.arg1);
                    break;
                case 19:
                    VivoMultiLandsWindowService.this.initLeftNavHeight();
                    break;
                case 20:
                    VivoMultiLandsWindowService.this.isDelayRequestOrientaion = false;
                    break;
                case 21:
                    VivoMultiLandsWindowService.this.dismissDialogForMultiLands();
                    break;
                case 22:
                    VivoMultiLandsWindowService.this.createDialogForMultiLands();
                    break;
            }
        }
    };
    private final Handler mPrefHandler = new Handler(VBoostThread.getVBoostHandler().getLooper()) { // from class: com.android.server.wm.VivoMultiLandsWindowService.14
        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (msg.what == 11) {
                Slog.i(VivoMultiLandsWindowService.this.TAG, "case VivoMwUtils.MSG_START_RELATE_ACT");
                VivoMultiLandsWindowService.this.startAttachedPage(msg.obj, msg.arg1);
            }
        }
    };
    private boolean mIsPrimaryScreen = false;
    private int uid_global = 0;
    private final String action = "com.vivo.car.networking.theme.updated";
    private final String keyThemeBG = "themeBG";
    private String mWallperPathForVirtual = null;
    private BroadcastReceiver mVirtualDeviceWallperReceiver = null;

    public static VivoMultiLandsWindowService getInstance() {
        VivoMultiLandsWindowService vivoMultiLandsWindowService;
        synchronized (VivoMultiLandsWindowService.class) {
            vivoMultiLandsWindowService = sService;
        }
        return vivoMultiLandsWindowService;
    }

    public static void removeVirtualDisplay(int displayId) {
        synchronized (VivoMultiLandsWindowService.class) {
            if (sServiceMap != null) {
                sServiceMap.remove(Integer.valueOf(displayId));
            }
            if (displayId >= 90000) {
                VivoMwUtils.setProcessVirtualDisplayId(ProcessList.INVALID_ADJ);
            }
        }
    }

    public static VivoMultiLandsWindowService getInstance(int displayId) {
        VivoMultiLandsWindowService service;
        synchronized (VivoMultiLandsWindowService.class) {
            service = null;
            if (sServiceMap != null) {
                service = sServiceMap.get(Integer.valueOf(displayId));
            }
        }
        return service;
    }

    public static ArrayList<VivoMultiLandsWindowService> getServiceList() {
        ArrayList<VivoMultiLandsWindowService> serviceList;
        synchronized (VivoMultiLandsWindowService.class) {
            serviceList = new ArrayList<>();
            if (sServiceMap != null) {
                for (Map.Entry<Integer, VivoMultiLandsWindowService> entry : sServiceMap.entrySet()) {
                    if (entry.getValue() != null) {
                        serviceList.add(entry.getValue());
                    }
                }
            }
        }
        return serviceList;
    }

    public static HashMap<Integer, VivoMultiLandsWindowService> getServiceMap() {
        return sServiceMap;
    }

    public static void notifyRestoreCompleteForMultiLands() {
        if (sServiceMap != null) {
            VSlog.i(VivoMultiLandsWindowService.class.getSimpleName(), "notifyRestoreCompleteForMultiLands");
            for (Map.Entry<Integer, VivoMultiLandsWindowService> entry : sServiceMap.entrySet()) {
                VivoMultiLandsWindowService service = entry.getValue();
                if (service != null) {
                    service.getConfig().getDragRatioSpUtil().reloadOnNextInit(true);
                }
            }
        }
    }

    public VivoMultiLandsWindowService(Context context, ActivityManagerService ams, int displayId, String displayName) {
        this.TAG = DEF_TAG;
        this.mDisplayID = -1;
        synchronized (VivoMultiLandsWindowService.class) {
            if (sServiceMap == null) {
                sServiceMap = new HashMap<>();
            }
            if (sServiceMap.get(Integer.valueOf(displayId)) != null) {
                return;
            }
            this.mDisplayID = displayId;
            this.mDisplayName = displayName;
            this.TAG = "VivoMultiLandsWindowService:" + this.mDisplayID;
            init(context, ams);
            synchronized (VivoMultiLandsWindowService.class) {
                if (displayId == 0) {
                    sService = this;
                } else {
                    VivoMwUtils.setProcessVirtualDisplayId(displayId);
                }
                sServiceMap.put(Integer.valueOf(displayId), this);
            }
        }
    }

    private void init(Context context, ActivityManagerService ams) {
        if (this.mIsInited) {
            return;
        }
        if (mContext == null) {
            mContext = context;
        }
        if (mAms == null) {
            mAms = ams;
        }
        if (mWms == null) {
            mWms = ams.mWindowManager;
        }
        if (mAtms == null) {
            mAtms = mAms.mActivityTaskManager;
        }
        VSlog.i(this.TAG, "service init 00 completed!");
        this.mDisplayContent = mAtms.mRootWindowContainer.getDisplayContent(this.mDisplayID);
        this.mConfig = new VivoMultiLandsConfigManager(mContext, this);
        this.mWinSplitMng = new VivoMultiLandsWinSplitManager();
        this.mModeSwitcher = new VivoMultiLandsModeSwitcher();
        if (isVirtualDevice()) {
            if (this.mVirtualDeviceWallperReceiver == null) {
                this.mVirtualDeviceWallperReceiver = new BroadcastReceiver() { // from class: com.android.server.wm.VivoMultiLandsWindowService.1
                    @Override // android.content.BroadcastReceiver
                    public void onReceive(Context context2, Intent intent) {
                        VSlog.d(VivoMultiLandsWindowService.this.TAG, "mVirtualDeviceWallperReceiver onReceive .... ");
                        String uri = intent != null ? intent.getStringExtra("themeBG") : null;
                        VivoMultiLandsWindowService.this.mWallperPathForVirtual = uri;
                        VivoMultiLandsWindowService.this.loadWallpaper();
                    }
                };
            }
            this.mFirstMultiLandsWindow = false;
            registerVirtualDeviceWallperReceiver();
        } else {
            this.mFirstMultiLandsWindow = Settings.Global.getInt(mContext.getContentResolver(), FIRST_MULTILANDS_KEY, 1) == 1;
        }
        VSlog.i(this.TAG, "service init 01 completed! mDisplayContent:" + this.mDisplayContent);
        this.mUI = new VivoMultiLandsUIManager(isVirtualDevice() ? this.mDisplayContent.getDisplayUiContext() : mContext, this);
        this.mModeSwitcher.init(this, mAms);
        this.mWinSplitMng.init(mAms, this);
        this.mWinAnimation = new VivoMultiLandsWinAnimation(mContext, this, mWms);
        this.mMLScene = new VivoMultiLandsScene(this, mContext);
        initUnifiedConfigObserver();
        if (isVirtualDevice()) {
            initMultiLandsDisplayMetricsForVirtual();
            if (this.mDisplayContent.getDisplayPolicy().mNavigationBar == null) {
                this.mHandler.removeMessages(19);
                this.mHandler.sendEmptyMessageDelayed(19, 500L);
            }
        } else {
            initMultiLandsDisplayMetrics();
        }
        VSlog.i(this.TAG, "service init 02 completed!");
        this.mHandler.sendEmptyMessageDelayed(1, 500L);
        registerFoldDisplayReceiver();
        registerBBKLogReceiver();
        registerMultiWindowReceiver();
        if (this.mDisplayID == 0) {
            registerLocaleChangeReceiver();
        }
        registerAppTransitionListener();
        registerPointerEventListener();
        registerCameraStateListener();
        VSlog.i(this.TAG, "service init 03 completed!");
        this.mSettingsObserver = new SettingsObserver(new Handler());
        this.mSettingsObserver.observe();
        this.mIsInited = true;
        initWechatDarkMode();
        if (isCarVirtual()) {
            boolean isRtl = Settings.Global.getInt(mContext.getContentResolver(), new StringBuilder().append("multilands_position_virtual_key_").append(this.mDisplayID).toString(), 1) == 1;
            adjustVirtualDeviceForPosition(isRtl);
        }
        VSlog.i(this.TAG, "service init completed!");
        if (this.mSnapshotWin == null) {
            this.mSnapshotWin = SnapshotWindow.getInstance(mWms.mContext);
        }
        this.mDividerContext = isVirtualDevice() ? this.mDisplayContent.getDisplayUiContext().createConfigurationContext(this.mDisplayContent.getConfiguration()) : mContext;
    }

    public void Deinit() {
        if (!this.mIsInited) {
            return;
        }
        if (this.mOnlineLocalAppLists != null && this.mOnlineLocalAppListsObserver != null) {
            this.mConfigurationManager.unregisterObserver(this.mOnlineLocalAppLists, this.mOnlineLocalAppListsObserver);
        }
        if (this.deviceStateManager != null) {
            this.deviceStateManager.unregisterCallback(this.mDisplayStateCallback);
        }
        if (this.mAppConfigUpdateReceiver != null) {
            mContext.unregisterReceiver(this.mAppConfigUpdateReceiver);
        }
        if (this.mCameraManager != null) {
            this.mCameraManager.unregisterAvailabilityCallback(this.mAvailabilityCallback);
        }
        if (this.mAppRatioConfigClearReceiver != null) {
            mContext.unregisterReceiver(this.mAppRatioConfigClearReceiver);
        }
        if (this.mBBKLogReceiver != null) {
            unregisterBBKLogReceiver();
        }
        if (this.mDisplayID == 0) {
            mContext.unregisterReceiver(this.mLocaleChangedReceiver);
        }
        if (this.appTransitionListener != null) {
            this.mDisplayContent.mAppTransition.unregisterListener(this.appTransitionListener);
            this.mDisplayContent.mTransitionController.unregisterLegacyListener(this.appTransitionListener);
        }
        if (this.pointerEventListener != null) {
            try {
                mWms.unregisterPointerEventListener(this.pointerEventListener, this.mDisplayID);
            } catch (IllegalStateException e) {
                VSlog.e(this.TAG, "unregisterPointerEventListener failed ! e : " + e.getMessage());
            }
            this.pointerEventListener = null;
        }
        if (this.mVirtualDeviceWallperReceiver != null) {
            mContext.unregisterReceiver(this.mVirtualDeviceWallperReceiver);
        }
        this.mIsInited = false;
    }

    public boolean isInited() {
        return this.mIsInited;
    }

    private void registerBBKLogReceiver() {
        if (mContext == null) {
            return;
        }
        mContext.registerReceiver(this.mBBKLogReceiver, new IntentFilter("android.vivo.bbklog.action.CHANGED"));
    }

    private void unregisterBBKLogReceiver() {
        if (mContext == null) {
            return;
        }
        mContext.unregisterReceiver(this.mBBKLogReceiver);
    }

    private int getNavHeightOnLeft() {
        if (this.mDisplayContent.getDisplayPolicy().getNavBarPosition() != 1) {
            return 0;
        }
        WindowState navBar = this.mDisplayContent.getDisplayPolicy().mNavigationBar;
        if (this.mConfig == null || navBar == null || navBar.mRequestedWidth <= 0) {
            return 0;
        }
        int navHeightOnLeft = navBar.mRequestedWidth;
        return navHeightOnLeft;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initLeftNavHeight() {
        if (this.mDisplayContent.getDisplayPolicy().getNavBarPosition() == 1) {
            WindowState navBar = this.mDisplayContent.getDisplayPolicy().mNavigationBar;
            if (this.mConfig != null && navBar != null && navBar.mRequestedWidth > 0) {
                this.mNavHeightOnLeft = navBar.mRequestedWidth;
            } else {
                this.mHandler.removeMessages(19);
                this.mHandler.sendEmptyMessageDelayed(19, 500L);
            }
        } else {
            this.mNavHeightOnLeft = 0;
        }
        VSlog.d(this.TAG, "initLeftNavHeight mNavHeightOnLeft:" + this.mNavHeightOnLeft);
    }

    private void registerAppTransitionListener() {
        if (this.mDisplayContent == null) {
            return;
        }
        this.appTransitionListener = new AnonymousClass3();
        this.mDisplayContent.mTransitionController.registerLegacyListener(this.appTransitionListener);
        if (!this.mDisplayContent.mTransitionController.isShellTransitionsEnabled()) {
            this.mDisplayContent.mAppTransition.registerListenerLocked(this.appTransitionListener);
        }
    }

    /* renamed from: com.android.server.wm.VivoMultiLandsWindowService$3, reason: invalid class name */
    class AnonymousClass3 extends WindowManagerInternal.AppTransitionListener {
        AnonymousClass3() {
        }

        public void onAppTransitionCancelledLocked(boolean keyguardGoingAwayCancelled) {
            VivoMultiLandsWindowService.this.moveToFrontAfterAnim();
        }

        public void onAppTransitionStartingLockedForMultiLands(int type, WindowContainer wc) {
            VSlog.i(VivoMultiLandsWindowService.this.TAG, "onAppTransitionStartingLockedForMultiLands type: " + WindowManager.transitTypeToString(type) + ", wc: " + wc);
            ActivityRecord activity = wc.asActivityRecord();
            if (VivoMultiLandsWindowService.this.isMiddle(activity) && VivoMultiLandsWindowService.this.mDisplayContent.mTransitionController.isMultiLandsMoveAnim(activity)) {
                VivoMultiLandsWindowService.this.updateMultiLandscapeUI(activity, false);
            }
            Task task = wc.asTask();
            TaskFragment taskFragment = wc.asTaskFragment();
            if (task == null && taskFragment != null && taskFragment.getTask() != null && taskFragment.getTask().hasChildInEmbeddingMode()) {
                Bundle bundle = new Bundle();
                bundle.putInt("transType", type);
                VivoMultiLandsWindowService.mWms.notifyMlDividerTaskState(taskFragment.getTask().mTaskId, NotifyMlDividerType.TYPE_TASK_FRAGMENT_TRANSITION_STARTED, bundle);
            }
            if (activity != null && activity.getTask() != null && type == 1 && VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(VivoMultiLandsWindowService.this.getClassName(activity))) {
                Bundle bundle2 = new Bundle();
                bundle2.putBoolean("permissionActivityStarted", true);
                VivoMultiLandsWindowService.mWms.notifyMlDividerTaskState(activity.getTask().mTaskId, NotifyMlDividerType.TYPE_PERMISSION_ACTIVITY_STARTED, bundle2);
            }
        }

        public void onAppTransitionFinishedLockedForMultiLands(int type, WindowContainer wc) {
            VSlog.i(VivoMultiLandsWindowService.this.TAG, "onAppTransitionFinishedLockedForMultiLands type: " + WindowManager.transitTypeToString(type) + ", wc: " + wc);
            ActivityRecord activity = wc.asActivityRecord();
            Task task = wc.asTask();
            TaskFragment taskFragment = wc.asTaskFragment();
            if (task != null && !task.isVisible()) {
                Task topLeafTask = task.getTopLeafTask();
                if (topLeafTask.getMlTaskBgController() != null) {
                    topLeafTask.getMlTaskBgController().clearTaskBackground();
                }
                if (topLeafTask.getMlDivider() != null) {
                    topLeafTask.getMlDivider().updateTaskVisibility(false);
                }
            }
            if (activity != null && activity.getTask() != null) {
                onTransitionFinished(activity.getTask());
                boolean isCloseCurrentPermission = type == 2 && VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(VivoMultiLandsWindowService.this.getClassName(activity));
                ActivityRecord topActivity = activity.getTask().getTopActivity(false, true);
                boolean isOpenNewPermission = topActivity != null && activity != topActivity && VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(VivoMultiLandsWindowService.this.getClassName(topActivity)) && topActivity.mTransitionController.inTransition(topActivity);
                if (isCloseCurrentPermission && !isOpenNewPermission) {
                    Bundle bundle = new Bundle();
                    bundle.putBoolean("permissionActivityStarted", false);
                    VivoMultiLandsWindowService.mWms.notifyMlDividerTaskState(activity.getTask().mTaskId, NotifyMlDividerType.TYPE_PERMISSION_ACTIVITY_STARTED, bundle);
                    return;
                }
                return;
            }
            if (task == null && taskFragment != null && taskFragment.getTask() != null && taskFragment.getTask().hasChildInEmbeddingMode()) {
                Bundle bundle2 = new Bundle();
                bundle2.putInt("transType", type);
                VivoMultiLandsWindowService.mWms.notifyMlDividerTaskState(taskFragment.getTask().mTaskId, NotifyMlDividerType.TYPE_TASK_FRAGMENT_TRANSITION_FINISHED, bundle2);
            }
        }

        private void onTransitionFinished(Task targetTask) {
            VivoMultiLandsWindowService.this.updateMultiLandscapeUI(targetTask.getTopActivity(false, true), false, true);
            VivoMultiLandsWindowService.this.moveToFrontAfterAnim();
            final boolean[] hasArInTransition = {false};
            targetTask.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$3$$ExternalSyntheticLambda0
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$onTransitionFinished$0(hasArInTransition, (ActivityRecord) obj);
                }
            });
            if (!hasArInTransition[0] && targetTask.getMlDivider() != null) {
                targetTask.getMlDivider().updateDividerSurfaceVisibility(true);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onTransitionFinished$0(boolean[] hasArInTransition, ActivityRecord r) {
            if (VivoMultiLandsWindowService.this.mDisplayContent.mTransitionController.inTransition(r)) {
                hasArInTransition[0] = true;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void moveToFrontAfterAnim() {
        ArrayList<ActivityRecord> allActivity = getAllActivities(getFocusedTopTask());
        Comparator<ActivityRecord> moveToFrontComputor = new Comparator<ActivityRecord>() { // from class: com.android.server.wm.VivoMultiLandsWindowService.4
            @Override // java.util.Comparator
            public int compare(ActivityRecord activity1, ActivityRecord activity2) {
                if (activity1.getMoveToFrontAterAnimForMultiland() > activity2.getMoveToFrontAterAnimForMultiland()) {
                    return 1;
                }
                return -1;
            }
        };
        allActivity.sort(moveToFrontComputor);
        Iterator<ActivityRecord> it = allActivity.iterator();
        while (it.hasNext()) {
            ActivityRecord ar = it.next();
            if (ar.getMoveToFrontAterAnimForMultiland() != -1 && ar.inVivoMagicWindowingMode() && !ar.mTransitionController.inTransition()) {
                ar.getTask().moveActivityToFront(ar);
                VSlog.i(this.TAG, "move activity to front after anim :" + ar);
                ar.setMoveToFrontAterAnimForMultiland(-1L);
            }
        }
    }

    private void registerCameraStateListener() {
        if (mWms == null) {
            return;
        }
        this.mCameraManager = (CameraManager) mWms.mContext.getSystemService(CameraManager.class);
        this.mCameraManager.registerAvailabilityCallback(mWms.mContext.getMainExecutor(), this.mAvailabilityCallback);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void needRotateCameraForWeChatFloatWin(final String packageName) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda39
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$needRotateCameraForWeChatFloatWin$0(packageName);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$needRotateCameraForWeChatFloatWin$0(String packageName) {
        WindowManagerGlobalLock windowManagerGlobalLock = mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                ActivityRecord topActivity = getTopActivity();
                if (topActivity != null && packageName != null) {
                    boolean isWeChatPkg = "com.tencent.mm".equals(packageName);
                    if (isNeedRotateCameraInner(topActivity) && hasWeChatFloatWindow(topActivity) && !isWeChatPkg && !this.mLastRotateCamera) {
                        VSlog.i(this.TAG, "needRotateCameraForWeChatFloatWin !");
                        sendMessageForSetMultiWinCameraProp(true);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    } else {
                        hasMultilandWeChatInFreeformOpenCamera(isWeChatPkg);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private void hasMultilandWeChatInFreeformOpenCamera(boolean isWeChatPkg) {
        if (getTopFocusRootTask() != null && getTopFocusRootTask().inVivoFreeformWindowingMode() && isWeChatPkg && this.mLastRotateCamera) {
            VSlog.i(this.TAG, "hasMultilandWeChatInFreeformOpenCamera !");
            sendMessageForSetMultiWinCameraProp(false);
        }
    }

    private Task getTopFocusRootTask() {
        TaskDisplayArea taskDisplayArea;
        if (this.mDisplayContent == null || (taskDisplayArea = this.mDisplayContent.getDefaultTaskDisplayArea()) == null) {
            return null;
        }
        return taskDisplayArea.getTopRootTask();
    }

    private void registerPointerEventListener() {
        if (mWms == null) {
            return;
        }
        this.pointerEventListener = new WindowManagerPolicyConstants.PointerEventListener() { // from class: com.android.server.wm.VivoMultiLandsWindowService.6
            public void onPointerEvent(MotionEvent motionEvent) {
                VivoMultiLandsWindowService.this.handleRegisteredPointerEvent(motionEvent);
            }
        };
        mWms.registerPointerEventListener(this.pointerEventListener, this.mDisplayID);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleRegisteredPointerEvent(MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() != 0 && motionEvent.getActionMasked() != 10) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowState focus = mWms.getFocusedWindowLocked();
                if (focus != null && focus.getAppToken() != null) {
                    if (VivoMwUtils.LOG_SWITCH) {
                        VSlog.i(this.TAG, "onPointerEvent down for focus: " + focus.mActivityRecord);
                    }
                    setWindowType(focus.getAppToken(), 1);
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

    private void setWindowType(IBinder token, int type) {
        ActivityRecord activity = ActivityRecord.forTokenLocked(token);
        if (VivoMwUtils.LOG_SWITCH) {
            VSlog.i(this.TAG, "magic meddle for setWindowType focus: " + activity + " type:" + type);
        }
        if (activity != null) {
            activity.mMagicWindowPageType = type;
        }
    }

    private void registerLocaleChangeReceiver() {
        mContext.registerReceiverAsUser(this.mLocaleChangedReceiver, UserHandle.CURRENT, new IntentFilter("android.intent.action.LOCALE_CHANGED"), null, null, 2);
    }

    private void registerFoldDisplayReceiver() {
        if (!isFoldableDevice() || isVirtualDevice()) {
            return;
        }
        this.deviceStateManager = new DeviceStateManager();
        this.deviceStateManager.registerCallback(FgThread.getExecutor(), this.mDisplayStateCallback);
    }

    public static void staticRegisterAppRatioReceiver(Context context) {
        try {
            IntentFilter appRatioConfigClearFilter = new IntentFilter();
            appRatioConfigClearFilter.addAction("android.intent.action.PACKAGE_DATA_CLEARED");
            appRatioConfigClearFilter.addAction("android.intent.action.PACKAGE_REMOVED");
            appRatioConfigClearFilter.addDataScheme("package");
            context.registerReceiverAsUser(sStaticAppRatioConfigClearReceiver, UserHandle.CURRENT, appRatioConfigClearFilter, "", null, 2);
        } catch (IllegalArgumentException e) {
            VSlog.e(VivoMultiLandsWindowService.class.getSimpleName(), "register AppConfig Update fail");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean isIntentNeedRemoveAppRatioConfig(Context context, Intent intent) {
        String bcAction = intent.getAction();
        int state = Settings.Global.getInt(context.getContentResolver(), "easy_share_exchange_state", 0);
        if (intent.getData() == null || state == 4 || state == 3) {
            return false;
        }
        String packageName = intent.getData().getSchemeSpecificPart();
        boolean appUpdate = "android.intent.action.PACKAGE_REMOVED".equals(bcAction) && !intent.getBooleanExtra("android.intent.extra.DATA_REMOVED", true) && intent.getBooleanExtra("android.intent.extra.REPLACING", false);
        if (!appUpdate) {
            return true;
        }
        VSlog.i(VivoMultiLandsWindowService.class.getSimpleName(), "not remove drag ration for app is upgrading bcAction = " + bcAction + ",packageName=" + packageName + ",state=" + state);
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processUpdateConfig(Intent intent) {
        Bundle params;
        if (intent == null || (params = intent.getBundleExtra(VivoMultiLandsConstants.KEY_UPDATE_PARAMS)) == null) {
            return;
        }
        VSlog.i(this.TAG, "processUpdateConfig, App Receive Config Update and loadAppAdapterInfo, params = " + params);
        int mode = params.getInt("mode", 0);
        String name = params.getString(VivoMultiLandsConstants.KEY_APP_PACKAGES);
        if (TextUtils.isEmpty(name)) {
            return;
        }
        Message msg = this.mHandler.obtainMessage(7);
        msg.obj = name;
        msg.arg1 = mode;
        this.mHandler.sendMessage(msg);
    }

    private void registerAppConfigUpdateReceiver() {
        try {
            if (this.mIsInited) {
                mContext.unregisterReceiver(this.mAppConfigUpdateReceiver);
                mContext.unregisterReceiver(this.mAppRatioConfigClearReceiver);
            }
            IntentFilter appConfigUpdateFilter = new IntentFilter();
            appConfigUpdateFilter.addAction(VivoMultiLandsConstants.UPDATE_CONFIG_ACTION);
            mContext.registerReceiverAsUser(this.mAppConfigUpdateReceiver, UserHandle.CURRENT, appConfigUpdateFilter, "", null, 2);
            IntentFilter appRatioConfigClearFilter = new IntentFilter();
            appRatioConfigClearFilter.addAction("android.intent.action.PACKAGE_DATA_CLEARED");
            appRatioConfigClearFilter.addAction("android.intent.action.PACKAGE_REMOVED");
            appRatioConfigClearFilter.addDataScheme("package");
            mContext.registerReceiverAsUser(this.mAppRatioConfigClearReceiver, UserHandle.CURRENT, appRatioConfigClearFilter, "", null, 2);
        } catch (IllegalArgumentException e) {
            VSlog.e(this.TAG, "register AppConfig Update fail");
        }
    }

    public void registerMultiWindowReceiver() {
        if (isSupportOpenCapability()) {
            registerAppConfigUpdateReceiver();
            this.mConfig.loadAllAppConfig();
        }
    }

    private void initUnifiedConfigObserver() {
        VivoFrameworkFactory vff = VivoFrameworkFactory.getFrameworkFactoryImpl();
        if (vff == null) {
            return;
        }
        this.mConfigurationManager = vff.getConfigurationManager();
        if (this.mConfigurationManager == null) {
            return;
        }
        if (isCarVirtual()) {
            this.mOnlineLocalAppLists = this.mConfigurationManager.getContentValuesList(VivoMultiLandsConstants.UNIFIED_LOCAL_CONFIG_FILE_VIRTUALDISPLAY, "package");
        } else if (isFoldableDevice()) {
            this.mOnlineLocalAppLists = this.mConfigurationManager.getContentValuesList(VivoMultiLandsConstants.UNIFIED_LOCAL_CONFIG_FILE_FOLD, "package");
        } else if (isInPadMode()) {
            this.mOnlineLocalAppLists = this.mConfigurationManager.getContentValuesList(VivoMultiLandsConstants.UNIFIED_LOCAL_CONFIG_FILE, "package");
        }
        this.mConfigurationManager.registerObserver(this.mOnlineLocalAppLists, this.mOnlineLocalAppListsObserver);
        this.mConfig.loadOnlineLocalAppList(this.mOnlineLocalAppLists, this.mConfigurationManager);
    }

    /* renamed from: com.android.server.wm.VivoMultiLandsWindowService$12, reason: invalid class name */
    class AnonymousClass12 extends ConfigurationObserver {
        AnonymousClass12() {
        }

        public void onConfigChange(String file, final String name) {
            VivoMultiLandsWindowService.this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWindowService$12$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConfigChange$0(name);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConfigChange$0(String name) {
            VSlog.d(VivoMultiLandsWindowService.this.TAG, "localconfig app list changes, name = " + name + " , mDisplayID = " + VivoMultiLandsWindowService.this.mDisplayID);
            if (VivoMultiLandsWindowService.this.isVirtualDevice()) {
                VivoMultiLandsWindowService.this.mOnlineLocalAppLists = VivoMultiLandsWindowService.this.mConfigurationManager.getContentValuesList(VivoMultiLandsConstants.UNIFIED_LOCAL_CONFIG_FILE_VIRTUALDISPLAY, "package");
            } else if (VivoMultiLandsWindowService.this.isFoldableDevice()) {
                VivoMultiLandsWindowService.this.mOnlineLocalAppLists = VivoMultiLandsWindowService.this.mConfigurationManager.getContentValuesList(VivoMultiLandsConstants.UNIFIED_LOCAL_CONFIG_FILE_FOLD, "package");
            } else if (VivoMultiLandsWindowService.this.isPadDevice()) {
                VivoMultiLandsWindowService.this.mOnlineLocalAppLists = VivoMultiLandsWindowService.this.mConfigurationManager.getContentValuesList(VivoMultiLandsConstants.UNIFIED_LOCAL_CONFIG_FILE, "package");
            }
        }
    }

    private class SettingsObserver extends ContentObserver {
        SettingsObserver(Handler handler) {
            super(handler);
        }

        public void observe() {
            ContentResolver resolver = VivoMultiLandsWindowService.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.System.getUriFor("accelerometer_rotation"), false, this, -1);
            resolver.registerContentObserver(Settings.System.getUriFor("user_rotation"), false, this, -1);
            resolver.registerContentObserver(Settings.Global.getUriFor("debug.force_rtl"), false, this, -1);
            VivoMultiLandsWindowService.this.updateSettings();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoMultiLandsWindowService.this.updateSettings();
        }
    }

    public void updateSettings() {
        ContentResolver resolver = mContext.getContentResolver();
        this.mUserRotation = Settings.System.getIntForUser(resolver, "user_rotation", 0, -2);
        this.mUserRotationMode = Settings.System.getIntForUser(resolver, "accelerometer_rotation", 0, -2) == 0 ? 1 : 0;
        if (this.mDisplayID == 0) {
            adjustForLocale();
        }
    }

    private void initMultiLandsDisplayMetricsForVirtual() {
        initMultiLandsDisplayMetricsForVirtual(false);
    }

    private void initMultiLandsDisplayMetricsForVirtual(boolean force) {
        if (this.mDmInit && this.mIsInited && !force) {
            return;
        }
        try {
            DisplayManager displayManager = (DisplayManager) mContext.getSystemService("display");
            Display display = displayManager.getDisplay(this.mDisplayID);
            display.getRealMetrics(this.mDm);
            this.mLastDensityDpi = this.mDm.densityDpi;
            VSlog.i(this.TAG, "initMultiLandsDisplayMetrics DisplayMetrics:" + this.mDm);
            this.mDmInit = true;
        } catch (Exception e) {
            VSlog.e(this.TAG, "initMultiLandsDisplayMetrics DisplayMetrics e:" + e);
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initMultiLandsDisplayMetrics() {
        initMultiLandsDisplayMetrics(false);
    }

    public void initMultiLandsDisplayMetrics(boolean force) {
        if (this.mDmInit && this.mIsInited && !force) {
            return;
        }
        try {
            DisplayManager displayManager = (DisplayManager) mContext.getSystemService("display");
            if (displayManager == null) {
                return;
            }
            Display[] displays = displayManager.getDisplays("android.hardware.display.category.ALL_INCLUDING_DISABLED");
            for (Display display : displays) {
                int width = display.getMode().getPhysicalWidth();
                int height = display.getMode().getPhysicalHeight();
                if (width <= 0 || height <= 0) {
                    VSlog.i(this.TAG, "initMultiLandsDisplayMetrics, display size error, width=" + width + ", height=" + height);
                } else if (display.getType() != 1) {
                    VSlog.i(this.TAG, "initMultiLandsDisplayMetrics, not internal display, display=" + display);
                } else {
                    float ratio = (width * 1.0f) / height;
                    if (isFoldableDevice() && ratio <= FOLDABLE_LARGE_SCREEN_RATIO) {
                        VSlog.i(this.TAG, "initMultiLandsDisplayMetrics, display ratio not match, ratio=" + ratio);
                    } else {
                        display.getRealMetrics(this.mDm);
                        boolean portrait = display.getRotation() == 0 || display.getRotation() == 2;
                        this.mDm.widthPixels = portrait ? width : height;
                        this.mDm.heightPixels = portrait ? height : width;
                        this.mLastDensityDpi = this.mDm.densityDpi;
                        VSlog.i(this.TAG, "initMultiLandsDisplayMetrics DisplayMetrics:" + this.mDm + ", display = " + display);
                        this.mDmInit = true;
                        return;
                    }
                }
            }
        } catch (Exception e) {
            VSlog.e(this.TAG, "initMultiLandsDisplayMetrics DisplayMetrics e:" + e);
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateClientConfig(String request, int mode) {
        VSlog.i(this.TAG, "updateClientConfig, request: " + request + ", mode:" + mode);
        if ("*".equals(request)) {
            HashMap<String, VivoMultiLandsAppConfig> tempMap = new HashMap<>(this.mConfig.getAppConfigs());
            this.mConfig.loadAllAppConfig();
            for (Map.Entry<String, VivoMultiLandsAppConfig> entry : tempMap.entrySet()) {
                if (entry.getValue() != null && entry.getValue().isEnable() && !this.mConfig.getAppConfigs().containsKey(entry.getKey())) {
                    scheduleForceStopPackage(entry.getKey());
                }
            }
            return;
        }
        String[] packages = request.split(";");
        if (packages != null && packages.length > 0) {
            int i = 0;
            if (1 == mode) {
                int length = packages.length;
                while (i < length) {
                    String packageName = packages[i];
                    this.mConfig.addAppConfig(packageName);
                    i++;
                }
                return;
            }
            if (3 == mode) {
                int length2 = packages.length;
                while (i < length2) {
                    String packageName2 = packages[i];
                    this.mConfig.removeAppConfig(packageName2);
                    i++;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void adjustForLocale() {
        if (isVirtualDevice()) {
            return;
        }
        boolean forceRtl = Settings.Global.getInt(mContext.getContentResolver(), "debug.force_rtl", 0) == 1;
        int ld = TextUtils.getLayoutDirectionFromLocale(Locale.getDefault());
        boolean isRtl = ld == 1 || forceRtl;
        VSlog.i(this.TAG, "LocaleChanged, currentRtl=" + this.mConfig.isRtl() + ", isRtl=" + isRtl + ",forceRtl=" + forceRtl);
        boolean isRtlChanged = this.mConfig.isRtl() != isRtl;
        if (isRtlChanged) {
            this.mConfig.updateRtl(isRtl);
        }
        Message msg = this.mHandler.obtainMessage();
        msg.what = 13;
        if (isRtlChanged) {
            msg.arg1 = 1;
        }
        this.mHandler.sendMessage(msg);
    }

    public void adjustVirtualDeviceForPosition(boolean z) {
        if (this.mConfig.isRtl() != z) {
            VSlog.i(this.TAG, "LocaleChanged, isRtl changed to " + z);
            this.mConfig.updateRtlForVirtualDevice(z);
            Message messageObtainMessage = this.mHandler.obtainMessage();
            messageObtainMessage.what = 13;
            messageObtainMessage.arg1 = 1;
            this.mHandler.sendMessage(messageObtainMessage);
            savePositionForVirtualDevices(MULTILANDS_POSITION_VIRTUAL_KEY, z ? 1 : 0);
        }
    }

    public Map<String, Boolean> getVivoMultiLandsApps() {
        if (this.mIsInited) {
            return this.mConfig.getMultiLandsApps();
        }
        VSlog.w(this.TAG, "Get multi-lands apps but service is not ready now.");
        return new HashMap();
    }

    private void enforceSystemUid() {
        if (Binder.getCallingUid() != 1000) {
            throw new SecurityException("Only available to system processes");
        }
    }

    public void setVivoMultiLandsAppEnable(String packageName, boolean enable) {
        if (!isVirtualDevice()) {
            enforceSystemUid();
        }
        if (this.mConfig == null) {
            VSlog.e(this.TAG, "config is not init, return");
            return;
        }
        VSlog.i(this.TAG, "setVivoMultiLandsAppEnable: packageName: " + packageName + ", enable: " + enable);
        this.mConfig.onAppEnableChanged(packageName, enable);
        if (isVirtualDevice()) {
            this.mConfig.saveVivoMultiLandsAppEnableForVirtual(packageName, enable);
        }
    }

    public int initOverrideConfigsFromVirtualModule(Map<String, Bundle> overrideConfig, String localAppListString) {
        if (!isVirtualDevice()) {
            enforceSystemUid();
        }
        if (!this.mIsInited) {
            return 103;
        }
        if (this.mConfig == null) {
            VSlog.e(this.TAG, "initOverrideConfigsFromVirtualModule, config is not init, return");
            return 103;
        }
        return this.mConfig.initOverrideConfigsFromVirtualModule(overrideConfig, localAppListString);
    }

    VivoMultiLandsUIManager getUI() {
        return this.mUI;
    }

    VivoMultiLandsScene getMLScene() {
        return this.mMLScene;
    }

    public VivoMultiLandsConfigManager getConfig() {
        return this.mConfig;
    }

    VivoMultiLandsWinSplitManager getWinSplitMng() {
        return this.mWinSplitMng;
    }

    public VivoMultiLandsModeSwitcher getModeSwitcher() {
        return this.mModeSwitcher;
    }

    public boolean isSupportMultiResume(String pkg) {
        return isPackageEnableMultiLands(pkg) && isSupportMultiResumeMetaData(pkg) && !this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.FORBID_MULTI_RESUME, pkg);
    }

    private boolean isSupportMultiResumeMetaData(String packageName) throws PackageManager.NameNotFoundException {
        try {
            ApplicationInfo appInfo = mContext.getPackageManager().getApplicationInfo(packageName, 128);
            if (appInfo.metaData != null) {
                if (!appInfo.metaData.getBoolean(VivoMultiLandsConstants.KEY_MULTI_RESUME, true)) {
                    return false;
                }
            }
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.e(this.TAG, "isSupportMultiResume:package name no found !");
            return false;
        }
    }

    public Rect getBounds(Task task, int position) {
        if (task == null || task.getMultiLandsBoundsProvider() == null) {
            return new Rect();
        }
        return task.getMultiLandsBoundsProvider().getBounds(position);
    }

    public Rect getBounds(ActivityRecord ar, int position) {
        if (ar == null) {
            return new Rect();
        }
        return getBounds(ar.getTask(), position);
    }

    public boolean isMaster(ActivityRecord ar) {
        return checkPosition(ar, 1);
    }

    public boolean isSlave(ActivityRecord ar) {
        return checkPosition(ar, 2);
    }

    public boolean isMiddle(ActivityRecord ar) {
        return checkPosition(ar, 3);
    }

    public boolean isMiddle(ActivityRecord activity, Rect middleRect) {
        return checkPosition(activity, 3);
    }

    public boolean isFull(ActivityRecord ar) {
        return checkPosition(ar, 5);
    }

    public ActivityRecord getActivityRecordBeside(ActivityRecord activityRecord) {
        int pos = getBoundsPosition(activityRecord, activityRecord.getRequestedOverrideBounds());
        if (pos == 1) {
            ActivityRecord activityRecordBeside = getActvityByPosition(activityRecord, 2, 0);
            return activityRecordBeside;
        }
        if (pos != 2) {
            return null;
        }
        ActivityRecord activityRecordBeside2 = getActvityByPosition(activityRecord, 1, 0);
        return activityRecordBeside2;
    }

    public boolean inTopDoubleWindow(ActivityRecord ar) {
        ActivityRecord topMaster = getActvityByPosition(ar, 1, 0);
        ActivityRecord topSlave = getActvityByPosition(ar, 2, 0);
        if (topMaster == null || topSlave == null) {
            return false;
        }
        return topMaster.isRelaunching() && topSlave.isRelaunching() && (topMaster == ar || topSlave == ar);
    }

    private boolean checkPosition(ActivityRecord ar, int pos) {
        return ar != null && getBoundsPosition(ar, ar.getRequestedOverrideBounds()) == pos;
    }

    public boolean checkPosition(Task task, Rect bound, int pos) {
        return getBoundsPosition(task, bound) == pos;
    }

    public int getBoundsPosition(Task task, Rect bounds) {
        if (task == null || task.getMultiLandsBoundsProvider() == null) {
            return 0;
        }
        return task.getMultiLandsBoundsProvider().getPosition(bounds);
    }

    public int getBoundsPosition(WindowState windowState, Rect bounds) {
        if (windowState == null || windowState.mActivityRecord == null) {
            return 0;
        }
        return getBoundsPosition(windowState.mActivityRecord, bounds);
    }

    public int getBoundsPosition(ActivityRecord topActivity, Rect bounds) {
        Task task = topActivity != null ? topActivity.getTask() : null;
        return getBoundsPosition(task, bounds);
    }

    public int getAppSupportMode(String packageName) {
        if (this.mConfig == null) {
            return -1;
        }
        return this.mConfig.getWindowMode(packageName);
    }

    public boolean isAppSupportMagicWin(String packageName) {
        return this.mConfig != null && getAppSupportMode(packageName) >= 0;
    }

    public boolean isSupportOpenCapability() {
        return true;
    }

    public boolean isLocalMains(String pkg, String component) {
        if (this.mConfig == null) {
            return false;
        }
        return this.mConfig.isLocalMains(pkg, component);
    }

    public boolean isAnalysisMains(String pkg, String component) {
        if (this.mConfig == null || component == null || component.isEmpty()) {
            return false;
        }
        return getConfig().isAnalysisMains(pkg, component);
    }

    public void setAnalysisMains(String pkg, String homeActivity) {
        if (this.mConfig == null) {
            return;
        }
        this.mConfig.addAnalysisMains(pkg, homeActivity);
    }

    public boolean hasAnalysisMains(String pkg) {
        if (this.mConfig == null) {
            return false;
        }
        return this.mConfig.hasAnalysisMains(pkg);
    }

    public boolean isTaskHasAnalysisMain(ActivityRecord ar) {
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task rootTask = ar.getRootTask();
                if (rootTask == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return false;
                }
                final boolean[] isTaskHasAnalysisMain = {false};
                rootTask.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda12
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        this.f$0.lambda$isTaskHasAnalysisMain$1(isTaskHasAnalysisMain, (ActivityRecord) obj);
                    }
                });
                VSlog.i(this.TAG, "isTaskHasAnalysisMain: " + isTaskHasAnalysisMain[0] + ", app: " + getPackageName(ar));
                boolean z = isTaskHasAnalysisMain[0];
                WindowManagerService.resetPriorityAfterLockedSection();
                return z;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$isTaskHasAnalysisMain$1(boolean[] isTaskHasAnalysisMain, ActivityRecord r) {
        if (!r.finishing && !isSpecTransActivity(r) && isAnalysisMains(getPackageName(r), getClassName(r))) {
            isTaskHasAnalysisMain[0] = true;
        }
    }

    public boolean isNeedDect(String pkg) {
        if (this.mConfig == null) {
            return false;
        }
        return this.mConfig.isMainsNeedAnalysis(pkg);
    }

    public boolean isSupportAnAnMode(String pkg) {
        return this.mConfig != null && 2 == this.mConfig.getWindowMode(pkg);
    }

    public boolean isSupportOpenMode(String pkg) {
        return this.mConfig != null && this.mConfig.getWindowMode(pkg) == 3;
    }

    public boolean hasMultiLandsConfig(String pkg) {
        return this.mIsInited && this.mConfig.hasMultiLandsConfig(pkg);
    }

    public boolean isPackageEnableMultiLands(String pkg) {
        return this.mIsInited && this.mConfig.isPackageEnable(pkg) && isAllowSystemOverride(pkg);
    }

    public boolean isPackageEnableMultiLands(Task task) {
        if (isMultiTaskContainer(task)) {
            return false;
        }
        String pkgName = getRealPkgName(task);
        return isPackageEnableMultiLands(pkgName);
    }

    private boolean isMultiTaskContainer(Task task) {
        if (task.isRootTask() && task.inVivoMultiTaskWindowingMode()) {
            return true;
        }
        IVivoSplitScreenManager ssm = task.mAtmService.getVivoSplitScreenManager();
        if (ssm == null || !(ssm.isSplitRootStageTask(task) || ssm.isSplitMainStageTask(task) || ssm.isSplitSideStageTask(task))) {
            return task.isRootTask() && task.inVivoFreeformWindowingMode();
        }
        return true;
    }

    public boolean isNeedStartByNewTaskActivity(ActivityRecord ar) {
        if (this.mIsInited && ar != null) {
            if ("com.tencent.mm.plugin.finder.ui.FinderHomeAffinityUI".equals(getClassName(ar))) {
                return true;
            }
            return this.mConfig.isPackageEnable(getPackageName(ar)) && this.mConfig.isNeedStartByNewTaskActivity(getPackageName(ar), getClassName(ar));
        }
        return false;
    }

    public boolean isPackageEnableForEmbedding(String pkg) {
        return this.mIsInited && this.mConfig.isPackageEnable(pkg);
    }

    public boolean isSupportMainAttachedMode(String packageName) {
        if (this.mConfig == null) {
            return false;
        }
        return this.mConfig.isSupportMainAttachedMode(packageName);
    }

    public boolean isMainPage(ActivityRecord activity) {
        if (this.mConfig == null) {
            return false;
        }
        return this.mConfig.isMainPage(getPackageName(activity), getClassName(activity));
    }

    public boolean isAttachedPage(ActivityRecord activity) {
        if (this.mConfig == null) {
            return false;
        }
        return this.mConfig.isAttachedPage(getPackageName(activity), getClassName(activity));
    }

    public boolean isScaleApp(String packageName) {
        if (this.mConfig == null) {
            return false;
        }
        return this.mConfig.isScaled(packageName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void processLocaleChange(int argRtl) {
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            final boolean isRtlChanged = argRtl == 1;
            if (isRtlChanged) {
                try {
                    this.mModeSwitcher.changeLayoutDirection(this.mConfig.isRtl());
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            TaskDisplayArea tda = this.mDisplayContent.getDefaultTaskDisplayArea();
            tda.forAllLeafTasks(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda48
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$processLocaleChange$2(isRtlChanged, (Task) obj);
                }
            }, true);
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$processLocaleChange$2(boolean isRtlChanged, Task t) {
        if (t.getMlDivider() == null) {
            return;
        }
        if (isRtlChanged) {
            t.getMlDivider().changeLayoutDirection(this.mConfig.isRtl());
        }
        t.getMlDivider().changeTipsLanguage();
    }

    public void loadWallpaper() {
        this.mHandler.removeMessages(1);
        this.mHandler.sendEmptyMessageDelayed(1, 100L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSystemBoundSize() {
        this.mUI.updateWallpaperIfNeed();
        final Set<String> tempApps = new HashSet<>();
        this.mConfig.forEachConfig(new BiConsumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda4
            @Override // java.util.function.BiConsumer
            public final void accept(Object obj, Object obj2) {
                VivoMultiLandsWindowService.lambda$updateSystemBoundSize$3(tempApps, (String) obj, (VivoMultiLandsBaseConfig) obj2);
            }
        });
        removeCachedMultiLandsWindowApps(tempApps);
    }

    static /* synthetic */ void lambda$updateSystemBoundSize$3(Set tempApps, String packageName, VivoMultiLandsBaseConfig config) {
        if (config.isEnable() && !tempApps.contains(packageName)) {
            tempApps.add(packageName);
        }
    }

    public int getCurrentUserId() {
        return mAms.getCurrentUser().id;
    }

    String getFocusedStackPackageName() {
        String realPkgName;
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task focusedStack = getFocusedTopTask();
                realPkgName = focusedStack == null ? null : getRealPkgName(focusedStack.getTopActivity(false, true));
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return realPkgName;
    }

    private void moveRightActivitiesToFront(ActivityRecord focus) {
        Task task = focus.getTask();
        VSlog.d(this.TAG, "moveRightActivitiesToFront, focus:" + focus + ", resume:" + task.getResumedActivity() + ", list is " + getAllActivities(task));
        ActivityRecord leftAr = focus.getTask().getResumedActivity();
        this.mModeSwitcher.adjustActivitiesOrder(leftAr, getAllActivities(focus.getTask()));
        if ((leftAr != null && leftAr.isTopRunningActivity() && leftAr.createTime > focus.createTime && focus.isState(ActivityRecord.State.RESUMED)) || isUnAssociation(focus)) {
            focus.getTask().moveActivityToFront(focus);
        }
        if (!focus.isState(ActivityRecord.State.RESUMED)) {
            mAtms.mRootWindowContainer.resumeFocusedTasksTopActivities();
        }
        checkResumeStateForMagicWindow(focus);
    }

    void checkResumeStateForMagicWindow(ActivityRecord focus) {
        if (isSupportMultiResume(getPackageName(focus)) && focus.isVisible() && focus.isTopRunningActivity() && focus.getTask() != null && focus.getTask().getResumedActivity() != focus && focus.isState(ActivityRecord.State.RESUMED)) {
            focus.getTask().onActivityStateChanged(focus, ActivityRecord.State.RESUMED, "checkResumeStateForMagicWindow");
        }
    }

    private void moveToFrontIfNeeded(ActivityRecord top, int windowPosition, int touchDownX, int touchDownY) {
        boolean downInActivityRegion = false;
        ActivityRecord activity = getActvityByPosition(top, windowPosition, 0);
        if (activity != null && activity.getRequestedOverrideBounds().contains(touchDownX, touchDownY)) {
            downInActivityRegion = true;
        }
        if (downInActivityRegion) {
            activity.mMagicWindowPageType = 1;
            moveToFrontInner(activity);
            activity.resumeKeyDispatchingLocked();
        }
    }

    void moveToFrontInner(ActivityRecord activity) {
        activity.getTask().moveActivityToFront(activity);
        if (!activity.isState(ActivityRecord.State.RESUMED)) {
            mAtms.mRootWindowContainer.resumeFocusedTasksTopActivities();
        }
        checkResumeStateForMagicWindow(activity);
    }

    public Task getTask(ActivityRecord ar) {
        if (ar != null) {
            return ar.getTask();
        }
        return null;
    }

    public ActivityRecord getTopActivity() {
        try {
            Task topFocus = getFocusedTopTask();
            if (topFocus != null) {
                return topFocus.getTopActivity(false, true);
            }
            return null;
        } catch (Exception e) {
            VSlog.e(this.TAG, "getTopActivity failed callers:" + Debug.getCallers(5) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + e);
            return null;
        }
    }

    public Task getFocusedTopTask() {
        return getFilteredTopFocusedTask(this.mDisplayContent.getDefaultTaskDisplayArea(), Arrays.asList(2, 5, 106));
    }

    private Task getFilteredTopFocusedTask(TaskDisplayArea displayArea, final List<Integer> ignoreWindowModes) {
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (displayArea == null) {
                    VSlog.i(this.TAG, "getFilteredTopRootTask activityDisplay null, no TopStack");
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return null;
                }
                Task topRootTask = displayArea.getRootTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda34
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoMultiLandsWindowService.lambda$getFilteredTopFocusedTask$4(ignoreWindowModes, (Task) obj);
                    }
                });
                if (topRootTask != null && topRootTask.inVivoMultiTaskWindowingMode()) {
                    Task topLeafTask = topRootTask.getTopLeafTask();
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return topLeafTask;
                }
                if (topRootTask == null || !topRootTask.inVivoFreeformWindowingMode() || topRootTask.isLeafTask()) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return topRootTask;
                }
                Task topLeafTask2 = topRootTask.getTopLeafTask();
                WindowManagerService.resetPriorityAfterLockedSection();
                return topLeafTask2;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    static /* synthetic */ boolean lambda$getFilteredTopFocusedTask$4(List ignoreWindowModes, Task t) {
        if (ignoreWindowModes == null || !ignoreWindowModes.contains(Integer.valueOf(t.getWindowingMode()))) {
            return true;
        }
        if (t.isLeafTask() || !t.inVivoFreeformWindowingMode()) {
            return false;
        }
        return t.getTopLeafTask() != null && t.getTopLeafTask().inVivoMagicWindowingMode();
    }

    public ArrayList<ActivityRecord> getAllActivities(Task task) {
        final ArrayList<ActivityRecord> outActivities = new ArrayList<>();
        if (task == null) {
            return outActivities;
        }
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda24
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                VivoMultiLandsWindowService.lambda$getAllActivities$5(outActivities, (ActivityRecord) obj);
            }
        });
        return outActivities;
    }

    static /* synthetic */ void lambda$getAllActivities$5(ArrayList outActivities, ActivityRecord r) {
        if (!r.finishing) {
            outActivities.add(r);
        }
    }

    void clearTaskForException(ActivityRecord activityRecord, String reason) {
        clearTaskForException(activityRecord, reason, true);
    }

    private void clearTaskForException(final ActivityRecord activityRecord, String reason, final boolean includeSelf) {
        final Task task;
        if (activityRecord == null || (task = activityRecord.getTask()) == null) {
            return;
        }
        task.setMlandsAssoState(true);
        VSlog.w(this.TAG, "clearTaskForException, reason=" + reason + ",activityRecord=" + activityRecord);
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda1
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                VivoMultiLandsWindowService.lambda$clearTaskForException$6(includeSelf, activityRecord, task, (ActivityRecord) obj);
            }
        });
    }

    static /* synthetic */ void lambda$clearTaskForException$6(boolean includeSelf, ActivityRecord activityRecord, Task task, ActivityRecord r) {
        if (!r.finishing) {
            if (!includeSelf && activityRecord == r) {
                return;
            }
            if (r.isState(ActivityRecord.State.RESUMED) && r != task.getResumedActivity()) {
                r.setState(ActivityRecord.State.PAUSED, VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT);
            }
            r.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, "clearTaskForException", false);
        }
    }

    public void adjustBoundsForMultiLandsMoveActivityToPinned(Task task) {
        if (task.getChildCount() == 1 && task.inVivoMagicWindowingMode()) {
            adjustWindowPositionInner(task.getTopActivity(false, true));
        }
    }

    private void adjustWindowPositionForResume(ActivityRecord activity) {
        if (activity == null || this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.TRANSITION_ACTIVITIES, getClassName(activity))) {
            return;
        }
        if (isUnAssociation(activity) && !isAttachedPage(activity)) {
            return;
        }
        adjustWindowPositionInner(activity);
    }

    private void adjustWindowPositionInner(ActivityRecord activity) {
        if (activity == null) {
            return;
        }
        ActivityRecord topSlave = getActvityByPosition(activity, 2, 0);
        ActivityRecord topMaster = getActvityByPosition(activity, 1, 0);
        ActivityRecord secondMaster = getActvityByPosition(activity, 1, 1);
        boolean isMasterNonFinishingResumed = isMaster(activity) && !activity.finishing;
        boolean isSlaveFinishingResumed = isSlave(activity) && activity.finishing;
        boolean isSlaveNonFinishingResumed = isSlave(activity) && !activity.finishing;
        boolean onlyMasterHasActivitys = topSlave == null && topMaster != null && (isMasterNonFinishingResumed || isSlaveFinishingResumed);
        boolean onlySlaveHasActivitys = topMaster == null && topSlave != null && isSlaveNonFinishingResumed;
        ActivityRecord topAr = activity.getTask().getTopActivity(false, true);
        if (topAr == null || topAr == activity || !topAr.mIsFullScreenVideoInLandscape || !onlyMasterHasActivitys) {
            if (onlyMasterHasActivitys) {
                ActivityRecord targetMoveActivity = isMaster(activity) ? activity : topMaster;
                if (isMainPage(targetMoveActivity) || secondMaster == null) {
                    VSlog.i(this.TAG, "adjustWindowForResume, move to POS_MIDDLE: activity=" + activity);
                    moveWindow(targetMoveActivity, 3);
                    return;
                } else {
                    moveWindow(targetMoveActivity, 2);
                    return;
                }
            }
            if (onlySlaveHasActivitys) {
                ActivityRecord middle = getActvityByPosition(activity, 3, 0);
                if (middle != null) {
                    moveWindow(middle, 1);
                } else {
                    moveAllWindowsToFull(activity);
                }
            }
        }
    }

    void moveAllWindowsToFull(final ActivityRecord activityRecord) {
        Task task;
        if (activityRecord == null || (task = activityRecord.getTask()) == null) {
            return;
        }
        VSlog.i(this.TAG, "moveAllWindowsToFull task=" + task);
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda15
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$moveAllWindowsToFull$7(activityRecord, (ActivityRecord) obj);
            }
        });
        moveWindow(activityRecord, 3);
        updateMultiLandscapeUI(activityRecord, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$moveAllWindowsToFull$7(ActivityRecord activityRecord, ActivityRecord r) {
        if (!r.finishing && r != activityRecord) {
            if (isInPadMode() && !VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(getClassName(r))) {
                moveWindow(r, 3);
            } else {
                r.setBounds((Rect) null);
            }
        }
    }

    private void adjustWindowPositionForFinish(ActivityRecord activity, String finishReason) {
        if (this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.TRANSITION_ACTIVITIES, getClassName(activity)) || activity.mIsFullScreenVideoInLandscape || isMiddle(activity) || isFull(activity)) {
            return;
        }
        this.mMLScene.adjustWindowForFinish(activity, finishReason, getAppSupportMode(getRealPkgName(activity)));
    }

    private void adjustWindowPositionForMiddle(ActivityRecord activity) {
        if (!isDefaultFullscreenActivity(activity) && isMiddle(activity)) {
            if (getActvityByPosition(activity, 1, 0) != null) {
                moveWindow(activity, 2);
            } else if (getActvityByPosition(activity, 2, 0) != null) {
                moveWindow(activity, 1);
            }
        }
    }

    public boolean isKeyguardLockedAndOccluded() {
        return !isVirtualDevice() && mAtms.mTaskSupervisor.getKeyguardController().isKeyguardLocked(this.mDisplayID) && mAms.mWindowManager.mPolicy.isKeyguardOccluded();
    }

    public boolean isKeyguardLocked() {
        if (isVirtualDevice()) {
            return false;
        }
        return mAtms.mTaskSupervisor.getKeyguardController().isKeyguardLocked(this.mDisplayID);
    }

    public boolean isKeyguardGoingAway() {
        if (isVirtualDevice()) {
            return false;
        }
        return mAtms.mTaskSupervisor.getKeyguardController().isKeyguardGoingAway(this.mDisplayID);
    }

    boolean isRelatedInSlave(ActivityRecord ar) {
        return isAttachedPage(ar) && isSlave(ar);
    }

    private boolean isNormalPage(ActivityRecord current) {
        boolean normal = false;
        if (current == null) {
            return false;
        }
        ActivityRecord top = current.getTask() != null ? current.getTask().getTopActivity(false, true) : null;
        boolean topIsFullActivity = top != null && isFullScreenActivity(top);
        boolean currentIsMasterTop = current == getActvityByPosition(current, 1, 0);
        boolean currentIsSlaveTop = current == getActvityByPosition(current, 2, 0);
        if (topIsFullActivity || (!currentIsMasterTop && !currentIsSlaveTop)) {
            VSlog.w(this.TAG, "isNormalPage, is not top Activity");
            return false;
        }
        if (!isFoldableDevice() ? !isSpecTransActivity(current) : !isSpecTransActivityPreDefined(current)) {
            normal = true;
        }
        VSlog.i(this.TAG, "isNormalPage, normal = " + normal);
        return normal;
    }

    boolean isHomeActivity(ActivityRecord ar) {
        return ar != null && getConfig().isLocalMains(getPackageName(ar), getClassName(ar));
    }

    void removeAttachedActivity(Task task) {
        removeAttachedActivity(task, isFoldedState());
    }

    void removeAttachedActivity(Task task, boolean setBoundsBeforeFinish) {
        removeAttachedActivity(task, setBoundsBeforeFinish, false);
    }

    void removeAttachedActivity(Task task, final boolean setBoundsBeforeFinish, final boolean isRemoveImmediately) {
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda16
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$removeAttachedActivity$8(setBoundsBeforeFinish, isRemoveImmediately, (ActivityRecord) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$removeAttachedActivity$8(boolean setBoundsBeforeFinish, boolean isRemoveImmediately, ActivityRecord r) {
        if (r.finishing || !isAttachedPage(r)) {
            return;
        }
        Task rt = r.getTask();
        if (r.isState(ActivityRecord.State.RESUMED) && rt != null && r != rt.getResumedActivity()) {
            r.setState(ActivityRecord.State.PAUSED, VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT);
        } else if (r.isState(ActivityRecord.State.STARTED) && !isSupportMultiResume(getPackageName(r)) && rt != null && r != rt.getResumedActivity()) {
            VSlog.d(this.TAG, "removeAttachedActivity, stop before finish when state is started");
            r.stopIfPossible();
        }
        VSlog.i(this.TAG, "removeAttachedActivity, r = " + r + " ,finishReason=" + VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT + " callers:" + Debug.getCallers(8));
        if (setBoundsBeforeFinish) {
            r.setBounds((Rect) null);
            r.ensureActivityConfiguration();
        }
        r.finishIfPossible(VivoMultiLandsConstants.MAGIC_ATTACH_WINDOW_FINISH_EVENT, true);
        if (isRemoveImmediately) {
            r.removeIfPossible();
        }
    }

    boolean isNeedRotateCamera() {
        ActivityRecord topActivity = getTopActivity();
        if (topActivity == null) {
            return false;
        }
        if (VivoMultiLandsConstants.CANCEL_SEND_ROTATE_TO_CAMERA.contains(getPackageName(topActivity))) {
            VSlog.d(this.TAG, "cancel Send Rotate to Camera PackageName " + getPackageName(topActivity));
            return false;
        }
        boolean isWeChatOpenCamera = "com.tencent.mm".equals(this.mOpenCameraPkgName);
        if (hasWeChatFloatWindow(topActivity) && isWeChatOpenCamera) {
            return false;
        }
        if (getTopFocusRootTask() != null && getTopFocusRootTask().inVivoFreeformWindowingMode() && isNeedRotateCameraInner(topActivity) && isWeChatOpenCamera) {
            return false;
        }
        return isNeedRotateCameraInner(topActivity);
    }

    private boolean isNeedRotateCameraInner(ActivityRecord topActivity) {
        boolean isFullScreen = isFullScreenActivity(topActivity);
        if (!topActivity.inVivoMagicWindowingMode() || isFullScreen) {
            return false;
        }
        return true;
    }

    private boolean hasWeChatFloatWindow(ActivityRecord ar) {
        if (this.mDisplayContent == null) {
            return false;
        }
        WindowState weChatFloatWindow = this.mDisplayContent.getWindow(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda2
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoMultiLandsWindowService.lambda$hasWeChatFloatWindow$9((WindowState) obj);
            }
        });
        return weChatFloatWindow != null;
    }

    static /* synthetic */ boolean lambda$hasWeChatFloatWindow$9(WindowState w) {
        return w.mAttrs.type == 2038 && "com.tencent.mm".equals(w.getAttrs().packageName);
    }

    void sendMessageForSetMultiWinCameraProp(boolean isNeedRotateCamera) {
        this.mLastRotateCamera = isNeedRotateCamera;
        Message msg = this.mHandler.obtainMessage(3);
        msg.obj = Integer.valueOf(isNeedRotateCamera ? getCurrentDefaultRotation() : -1);
        this.mHandler.removeMessages(3);
        this.mHandler.sendMessage(msg);
    }

    boolean isFullScreenActivity(ActivityRecord ar) {
        return isFullScreenBounds(ar.getTask(), ar.getRequestedOverrideBounds());
    }

    boolean isFullScreenBounds(Task task, Rect bounds) {
        return getBoundsPosition(task, bounds) == 5;
    }

    boolean isHomeStackHotStart(ActivityRecord focus, ActivityRecord next) {
        if (focus == null || focus.info == null || focus.info.applicationInfo == null || next == null || next.info == null || next.info.applicationInfo == null || !next.inVivoMagicWindowingMode()) {
            return false;
        }
        boolean launchFromOther = next.launchedFromUid != next.info.applicationInfo.uid && focus.info.applicationInfo.uid == next.info.applicationInfo.uid;
        if (!launchFromOther) {
            return false;
        }
        int homeUid = -1;
        Task homeTask = this.mDisplayContent.getDefaultTaskDisplayArea().getRootHomeTask();
        ActivityRecord homeActivity = homeTask != null ? homeTask.getTopActivity(false, true) : null;
        if (homeActivity != null && homeActivity.info != null && homeActivity.info.applicationInfo != null) {
            homeUid = homeActivity.info.applicationInfo.uid;
        }
        VSlog.d(this.TAG, "isHomeStackHotStart, focus=" + focus + " next=" + next + " homeUid=" + homeUid + " next.launchedFromUid=" + next.launchedFromUid);
        return homeUid != -1 && homeUid == next.launchedFromUid;
    }

    private boolean isOtherMultiWinOptions(ActivityOptions options, ActivityRecord next, ActivityRecord focus) {
        int windowMode;
        if (options == null) {
            windowMode = next.getWindowingMode();
        } else {
            windowMode = options.getLaunchWindowingMode();
        }
        if ((106 == windowMode && getPackageName(next) != null && getPackageName(next).equals(getRealPkgName(focus)) && focus.inVivoMagicWindowingMode() && focus.mUserId == next.mUserId) || 106 != windowMode) {
            return false;
        }
        return true;
    }

    public ActivityRecord getActvityByPosition(ActivityRecord arContext, int position) {
        return getActvityByPosition(arContext, position, 0);
    }

    public ActivityRecord getActvityByPosition(Task task, int position) {
        return getActvityByPosition(task, position, 0, false);
    }

    public ActivityRecord getActvityByPosition(ActivityRecord arContext, int windowPosition, int windowIndex) {
        return getActvityByPosition(arContext, windowPosition, windowIndex, false);
    }

    public ActivityRecord getActvityByPosition(ActivityRecord arContext, int windowPosition, int windowIndex, boolean includeFinishing) {
        return getActvityByPosition(arContext != null ? arContext.getTask() : null, windowPosition, windowIndex, includeFinishing);
    }

    public ActivityRecord getActvityByPosition(Task task, final int windowPosition, final int windowIndex, final boolean includeFinishing) {
        ActivityRecord activity;
        if (task == null) {
            return null;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                final int[] offsetIndex = new int[1];
                activity = task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda49
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return this.f$0.lambda$getActvityByPosition$10(includeFinishing, windowPosition, offsetIndex, windowIndex, (ActivityRecord) obj);
                    }
                });
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return activity;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$getActvityByPosition$10(boolean includeFinishing, int windowPosition, int[] offsetIndex, int windowIndex, ActivityRecord r) {
        if (r.finishing && !includeFinishing) {
            return false;
        }
        Rect bounds = r.getRequestedOverrideBounds();
        if (windowPosition != getBoundsPosition(r, bounds)) {
            return false;
        }
        if (offsetIndex[0] == windowIndex) {
            return true;
        }
        offsetIndex[0] = offsetIndex[0] + 1;
        return false;
    }

    public List<ActivityRecord> getActivitiesByPosition(Task task, final int windowPosition) {
        final ArrayList<ActivityRecord> list;
        if (task == null) {
            return null;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                list = new ArrayList<>();
                task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda43
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        this.f$0.lambda$getActivitiesByPosition$11(windowPosition, list, (ActivityRecord) obj);
                    }
                }, false);
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return list;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$getActivitiesByPosition$11(int windowPosition, ArrayList list, ActivityRecord r) {
        if (r.finishing) {
            return;
        }
        Rect bounds = r.getRequestedOverrideBounds();
        if (windowPosition == getBoundsPosition(r, bounds)) {
            list.add(r);
        }
    }

    void finishMagicWindow(ActivityRecord current, boolean isFinishAll) {
        if (current == null) {
            return;
        }
        boolean isFinishActivity = isFinishAll;
        boolean hasActivityFinished = false;
        Iterator<ActivityRecord> it = getAllActivities(current.getTask()).iterator();
        while (it.hasNext()) {
            ActivityRecord r = it.next();
            if (!isFinishActivity || isRelatedInSlave(r)) {
                if (current == r) {
                    isFinishActivity = true;
                }
            } else if (isFinishActivity) {
                boolean isSlaveOrPreSlave = isSlave(r) || (r.mLastPosInMultiLands == 2 && isFull(r));
                if (isSlaveOrPreSlave && !"com.tencent.mm.plugin.walletlock.fingerprint.ui.FingerprintWalletLockUI".equals(getClassName(r))) {
                    r.mInMagicWindowFinishLooper = isFinishAll;
                    r.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT, true);
                    r.mInMagicWindowFinishLooper = false;
                    hasActivityFinished = true;
                }
            }
        }
        if (hasActivityFinished) {
            mAtms.mTaskSupervisor.scheduleIdle();
        }
    }

    boolean moveWindow(ActivityRecord targetActivity, int position) {
        if (targetActivity == null) {
            return false;
        }
        if (isMainPage(targetActivity) && position == 3) {
            return false;
        }
        VSlog.d(this.TAG, "moveWindow targetActivity:" + targetActivity + " position:" + position + ", caller=" + Debug.getCallers(5));
        if (isFoldableDevice() && position == 3) {
            this.mModeSwitcher.updateActivityToFullScreenConfiguration(targetActivity);
            return true;
        }
        setWindowBoundsLocked(targetActivity, getBounds(targetActivity, position));
        return true;
    }

    public String getComponentName(ActivityRecord r) {
        if (r == null || r.mActivityComponent == null) {
            return null;
        }
        return r.mActivityComponent.flattenToString();
    }

    public String getRealPkgName(ActivityRecord ar) {
        if (ar == null) {
            return null;
        }
        return getRealPkgName(ar.getTask());
    }

    public String getRealPkgName(Task task) {
        if (task == null || task.realActivity == null) {
            return null;
        }
        return task.realActivity.getPackageName();
    }

    public String getClassName(ActivityRecord r) {
        if (r == null || r.intent == null || r.intent.getComponent() == null) {
            return null;
        }
        return r.intent.getComponent().getClassName();
    }

    private String getClassName(Intent intent) {
        if (intent == null || intent.getComponent() == null) {
            return null;
        }
        return intent.getComponent().getClassName();
    }

    public String getPackageName(ActivityRecord r) {
        if (r == null || r.intent == null || r.intent.getComponent() == null) {
            return null;
        }
        return r.intent.getComponent().getPackageName();
    }

    public String getPackageName(Intent intent) {
        if (intent == null || intent.getComponent() == null) {
            return null;
        }
        return intent.getComponent().getPackageName();
    }

    public String getTopPackageName(Task task) {
        if (task == null) {
            return null;
        }
        return getPackageName(task.getTopActivity(false, true));
    }

    void setWindowBoundsLocked(ActivityRecord record, Rect bounds) {
        boolean isFull = isFull(record);
        VSlog.d(this.TAG, "setWindowBoundsLocked record:" + record + " Bounds:" + bounds + ", isFull = " + isFull + " callers:" + Debug.getCallers(4));
        if (!isFull) {
            record.mLastBound = new Rect(record.getRequestedOverrideBounds());
            record.mLastPosInMultiLands = getBoundsPosition(record, record.getRequestedOverrideBounds());
        }
        record.setBounds(bounds);
    }

    private void collectWmShellIfNeed(ActivityRecord record, Rect bounds) {
        if (isFullScreenActivity(record) || bounds == null || isFullScreenBounds(record.getTask(), bounds)) {
            return;
        }
        if (record.mTransitionController.isCollecting()) {
            record.mTransitionController.collect(record);
            return;
        }
        Transition transition = record.mTransitionController.requestTransitionIfNeeded(6, 0, record, record);
        if (transition != null) {
            transition.collect(record);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateStackVisibility(ActivityRecord activity, boolean isWallpaperVisible) {
        if (activity == null) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (activity.getTask() != null) {
                    activity.getTask().ensureActivitiesVisible((ActivityRecord) null);
                }
                ActivityRecord master = getActvityByPosition(activity, 1, 0);
                if (master != null && isWallpaperVisible && !isSupportMultiResume(activity.packageName)) {
                    setMultiLandsWindowToPauseInner(master);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    void scheduleForceStopPackage(String packageName) {
        if (packageName != null) {
            Message msg = this.mHandler.obtainMessage(6);
            msg.obj = packageName;
            this.mHandler.sendMessage(msg);
        }
    }

    private void removeCachedMultiLandsWindowApps(Set<String> apps) {
        ActivityRecord activityRecord;
        List<ActivityManager.RunningAppProcessInfo> processes = mAms.getRunningAppProcesses();
        if (processes == null) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                activityRecord = getTopActivity();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        for (ActivityManager.RunningAppProcessInfo info : processes) {
            for (String pkgName : info.pkgList) {
                if (apps.contains(pkgName)) {
                    if (activityRecord != null && activityRecord.packageName != null && activityRecord.packageName.equals(pkgName)) {
                        VSlog.d(this.TAG, "skip remove MultiLandsWindowApp for it is on top, pkgName = " + pkgName);
                    } else {
                        removeRecentMultiLandsWindowApp(pkgName);
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeRecentMultiLandsWindowApp(String pkgName) {
        if (pkgName == null) {
            return;
        }
        mAms.forceStopPackageWithMode(pkgName, mAms.getCurrentUser().id, 1);
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                List<ActivityManager.RecentTaskInfo> recentTasks = mAms.getRecentTasks(100, 1, mAms.getCurrentUser().id).getList();
                if (recentTasks == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return;
                }
                for (ActivityManager.RecentTaskInfo info : recentTasks) {
                    if (info.realActivity != null && pkgName.equals(info.realActivity.getPackageName())) {
                        mAms.removeTask(info.persistentId);
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    private void overrideFinishForAnalysisMains(ActivityRecord ar) {
        String pkgName = getPackageName(ar);
        if (!isAnalysisMains(pkgName, getClassName(ar)) || getAppSupportMode(pkgName) == 0) {
            return;
        }
        if (isAutoFinish(ar)) {
            analysisMainsAutoFinish(ar);
        } else {
            analysisMains(ar);
        }
    }

    private boolean isAutoFinish(ActivityRecord ar) {
        Task task = ar.getTask();
        if (task == null) {
            return false;
        }
        ActivityRecord top = task.getTopActivity(false, true);
        if (top != null && getClassName(ar).equals(getClassName(top))) {
            return false;
        }
        return true;
    }

    private void analysisMains(ActivityRecord ar) {
        VSlog.i(this.TAG, "analysisMains, back key judgeHost " + ar);
        Task task = ar.getTask();
        if (task != null && task.getChildCount() > 1) {
            ActivityRecord activityRecordAsActivityRecord = task.getChildAt(0).asActivityRecord();
            ActivityRecord realHost = activityRecordAsActivityRecord;
            if (activityRecordAsActivityRecord != null) {
                int position = getBoundsPosition(realHost, realHost.getRequestedOverrideBounds());
                if (isSlave(ar)) {
                    if (position == 3) {
                        return;
                    }
                    if (isFoldableDevice() && position == 5) {
                        return;
                    }
                }
                ActivityRecord masterNext = getActvityByPosition(ar, 1, 1);
                if (isMaster(ar) && masterNext != null) {
                    realHost = masterNext;
                }
                String pkgName = getPackageName(realHost);
                String clsName = getClassName(realHost);
                VSlog.i(this.TAG, "analysisMains, JudgeHost set new host " + realHost);
                setAnalysisMains(pkgName, clsName);
            }
        }
    }

    private void analysisMainsAutoFinish(ActivityRecord ar) {
        if (ar == null || ar.getTask() == null) {
            return;
        }
        VSlog.i(this.TAG, "analysisMainsAutoFinish: " + ar);
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Iterator<ActivityRecord> it = getAllActivities(ar.getTask()).iterator();
                while (it.hasNext()) {
                    ActivityRecord top = it.next();
                    if (!isAttachedPage(top)) {
                        VSlog.i(this.TAG, "analysisMainsAutoFinish set new host: " + top);
                        setAnalysisMains(getPackageName(top), getClassName(top));
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    boolean isSpecTransActivityPreDefined(ActivityRecord activity) {
        String clasName = getClassName(activity);
        if (activity == null || this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.TRANSITION_ACTIVITIES, getClassName(activity))) {
            return true;
        }
        String pkg = getRealPkgName(activity);
        if (!isSupportOpenCapability() || getConfig().getAppConfig(pkg) == null) {
            return false;
        }
        return getConfig().isTransitActivity(pkg, clasName);
    }

    boolean isSpecTransActivity(ActivityRecord activity) {
        return isSpecTransActivityPreDefined(activity) || activity.mMagicWindowPageType != 1;
    }

    boolean isFoldedState() {
        return isFoldableDevice() && getFoldMode() == 2;
    }

    boolean isInMagicWinOrientation(Task task) {
        return isFoldableDevice() ? !isFoldedState() : isLandScapeOrientation(task);
    }

    void setMultiLandsWindowToPause(ActivityRecord activity) {
        if (activity.isState(ActivityRecord.State.RESUMED) && isSupportMultiResume(getPackageName(activity))) {
            setMultiLandsWindowToPauseInner(activity);
        }
    }

    void setMultiLandsWindowToPauseInner(ActivityRecord activity) {
        if (activity == null || activity.getTask() == null) {
            return;
        }
        Task task = activity.getTask();
        if (task.getPausingActivity() != null) {
            VSlog.w(this.TAG, "setMultiLandsWindowToPause: t = " + task + ", pause ar = " + task.getPausingActivity());
            return;
        }
        VSlog.w(this.TAG, "setMultiLandsWindowToPause:" + activity);
        task.setPendingPauseRecord(activity);
        task.startPausing(false, (ActivityRecord) null, (String) null);
        task.setPendingPauseRecord((ActivityRecord) null);
    }

    private boolean isInVivoDoubleWindow(Task task) {
        ActivityRecord top = task.getTopActivity(false, true);
        if (top == null) {
            return false;
        }
        if (isMaster(top) || isSlave(top)) {
            return true;
        }
        if (top.inVivoMagicWindowingMode()) {
            Rect newBounds = top.getRequestedOverrideBounds();
            Rect oldBounds = top.mLastBound;
            VSlog.i(this.TAG, "isInVivoDoubleWindow newBounds " + newBounds + " oldBounds " + oldBounds + " getBoundsPosition " + getBoundsPosition(top, oldBounds));
            if (oldBounds != null) {
                boolean isMasterDrag = newBounds.left == oldBounds.left && newBounds.right != oldBounds.right && getBoundsPosition(top, oldBounds) == 1;
                boolean isSlaveDrag = newBounds.left != oldBounds.left && newBounds.right == oldBounds.right && getBoundsPosition(top, oldBounds) == 2;
                return isMasterDrag || isSlaveDrag;
            }
        }
        return false;
    }

    public boolean isInVivoMultiLandsWindow() {
        return isInVivoMultiLandsWindow(false);
    }

    public boolean isInVivoMultiLandsWindow(boolean checkVisible) {
        boolean hasVisible;
        ActivityRecord topActivity = getTopActivity();
        if (topActivity == null) {
            return false;
        }
        if (checkVisible) {
            if (getFocusedTopTask() == null || !getFocusedTopTask().hasVisibleChildren()) {
                hasVisible = false;
            } else {
                hasVisible = true;
            }
            if (!hasVisible) {
                return false;
            }
        }
        boolean isFullScreen = isFullScreenActivity(topActivity);
        if (!topActivity.inVivoMagicWindowingMode() || isFullScreen) {
            return false;
        }
        return true;
    }

    public Rect[] getMultiLandsWindowBounds() {
        Rect[] rects = new Rect[2];
        ActivityRecord topActivity = getTopActivity();
        if (topActivity == null) {
            return null;
        }
        boolean isRootMultiLandsTask = topActivity.getTask() != null && topActivity.getTask().isRootTask();
        boolean isFullScreen = isFullScreenActivity(topActivity);
        if (!topActivity.inVivoMagicWindowingMode() || !isRootMultiLandsTask || isFullScreen || isMiddle(topActivity)) {
            return null;
        }
        boolean isRtl = getConfig().isRtl();
        String pkgName = getRealPkgName(topActivity);
        WindowState mainWindow = topActivity.findMainWindow();
        Rect masterBounds = new Rect(getBounds(topActivity, 1));
        Rect slaveBounds = new Rect(getBounds(topActivity, 2));
        if (this.mConfig.isScaled(pkgName) && mainWindow != null && mainWindow.mWinAnimator.isMagicWindowScale()) {
            float scale = mainWindow.getMwScaleRatio();
            int masterWidth = (int) ((masterBounds.width() * scale) + 0.5f);
            int masterHeight = (int) ((masterBounds.height() * scale) + 0.5f);
            int slaveWidth = (int) ((slaveBounds.width() * scale) + 0.5f);
            int slaveHeight = (int) ((slaveBounds.height() * scale) + 0.5f);
            masterBounds.set(masterBounds.left, masterBounds.top, masterBounds.left + masterWidth, masterBounds.top + masterHeight);
            slaveBounds.set(slaveBounds.left, slaveBounds.top, slaveBounds.left + slaveWidth, slaveBounds.top + slaveHeight);
        }
        rects[0] = isRtl ? slaveBounds : masterBounds;
        rects[1] = isRtl ? masterBounds : slaveBounds;
        return rects;
    }

    public boolean withSecureWindowInMultiLands(Task task) {
        ActivityRecord top = task.getTopActivity(false, true);
        if (top == null) {
            return false;
        }
        ActivityRecord second = null;
        if (isMaster(top)) {
            second = getActvityByPosition(top, 2, 0);
        } else if (isSlave(top)) {
            second = getActvityByPosition(top, 1, 0);
        }
        WindowState w = second != null ? second.findMainWindow() : null;
        return w != null && w.isSecureLocked();
    }

    public boolean isSpecSystemUiActOnTopInMultiLands() {
        ActivityRecord topActivity = getTopActivity();
        if (topActivity == null) {
            return false;
        }
        return VivoMultiLandsConstants.SYSTEMUI_ACTIVITIES.contains(getClassName(topActivity));
    }

    public boolean isSupportAppTaskSplitScreen() {
        ActivityRecord topActivity = getTopActivity();
        if (topActivity == null) {
            return false;
        }
        return getConfig().isSupportAppTaskSplitScreen(getRealPkgName(topActivity));
    }

    private ActivityRecord getActivityByNameOnTask(final ActivityRecord focus, final String actName) {
        if (actName.isEmpty()) {
            return null;
        }
        return focus.getTask().getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda30
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoMultiLandsWindowService.lambda$getActivityByNameOnTask$12(focus, actName, (ActivityRecord) obj);
            }
        });
    }

    static /* synthetic */ boolean lambda$getActivityByNameOnTask$12(ActivityRecord focus, String actName, ActivityRecord r) {
        return focus.mUserId == r.mUserId && r.intent != null && r.intent.getComponent() != null && actName.equals(r.intent.getComponent().getClassName());
    }

    private boolean isNeedStartOrMoveRight(ActivityRecord resumeActivity, String pkgName) {
        boolean functionEnabled = isPackageEnableMultiLands(pkgName) && getConfig().isSupportMainAttachedMode(pkgName);
        if (pkgName == null || !functionEnabled || isPkgInLogoffStatus(pkgName, resumeActivity.mUserId)) {
            VSlog.i(this.TAG, "isNeedStartOrMoveRight return for package");
            return false;
        }
        Task resumeTask = resumeActivity.getTask();
        if (resumeTask != null) {
            VSlog.d(this.TAG, "isNeedStartOrMoveRight, " + resumeTask + ", windowingMode = " + resumeTask.getWindowingMode());
        }
        if (resumeTask != null && !isNormalFullscreenMode(resumeTask) && !resumeTask.inVivoMagicWindowingMode()) {
            return false;
        }
        if (resumeTask == null || !resumeTask.inSplitScreenWindowingMode()) {
            return isInMagicWinOrientation(resumeTask) || resumeActivity.inVivoMagicWindowingMode();
        }
        VSlog.i(this.TAG, "isNeedStartOrMoveRight, inSplitScreenWindowingMode enter...");
        return false;
    }

    public boolean startAttachedPageIfNeed(ActivityRecord resumeActivity, boolean forceStart) {
        return startAttachedPageIfNeed(resumeActivity, forceStart, (String) null);
    }

    public boolean startAttachedPageIfNeed(ActivityRecord resumeActivity, boolean forceStart, boolean needSync) {
        return startAttachedPageIfNeed(resumeActivity, forceStart, null, needSync);
    }

    public boolean startAttachedPageIfNeed(ActivityRecord resumeActivity, boolean forceStart, String startReason) {
        return startAttachedPageIfNeed(resumeActivity, forceStart, startReason, false);
    }

    public boolean startAttachedPageIfNeed(ActivityRecord resumeActivity, boolean forceStart, String startReason, boolean needSync) {
        String pkgName = getPackageName(resumeActivity);
        if (!isNeedStartOrMoveRight(resumeActivity, pkgName) || resumeActivity.mIsFullScreenVideoInLandscape) {
            return false;
        }
        String relateActName = getConfig().getAttachedPage(pkgName);
        ActivityRecord relatedAr = getActivityByNameOnTask(resumeActivity, relateActName);
        ActivityRecord slaveAr = getActvityByPosition(resumeActivity, 2, 0);
        boolean isRelatedActivityFinishing = relatedAr != null && relatedAr.finishing;
        VSlog.i(this.TAG, "startAttachedPageIfNeed: resumeActivity=" + resumeActivity + ", related name = " + relateActName + " slaveAr = " + slaveAr + ", isRelatedActivityFinishing = " + isRelatedActivityFinishing);
        boolean coldStartAttached = forceStart || ((relatedAr == null || isRelatedActivityFinishing) && slaveAr == null && isMainPage(resumeActivity)) || isNotHasSlaveAndTopMasterTransitionAr(resumeActivity);
        if (coldStartAttached) {
            scheduleStartMainsAttachedPage(pkgName, relateActName, resumeActivity, startReason, needSync);
            return true;
        }
        if (relatedAr != null) {
            VSlog.d(this.TAG, "startAttachedPageIfNeed no existing right activity, move empty activity to right");
            Rect slaveBound = getBounds(relatedAr, 2);
            if (getBoundsPosition(relatedAr, relatedAr.getRequestedOverrideBounds()) != 2) {
                VSlog.d(this.TAG, "startAttachedPageIfNeed relatedAr:" + relatedAr + " slaveBounds:" + slaveBound + " callers:" + Debug.getCallers(8));
                relatedAr.setBounds(slaveBound);
            }
        }
        return false;
    }

    private void scheduleStartMainsAttachedPage(String pkgName, String relateActName, ActivityRecord mainAr, String startReason) {
        scheduleStartMainsAttachedPage(pkgName, relateActName, mainAr, startReason, false);
    }

    private void scheduleStartMainsAttachedPage(String pkgName, String relateActName, ActivityRecord mainAr, String startReason, boolean needSync) {
        scheduleStartMainsAttachedPage(pkgName, relateActName, mainAr, startReason, needSync, false);
    }

    public void scheduleStartMainsAttachedPage(String pkgName, String relateActName, ActivityRecord mainAr, String startReason, boolean needSync, boolean isStartBottom) {
        if (hasAttachedInSplitTask(pkgName, mainAr)) {
            return;
        }
        boolean skipTaskToFront = VivoMultiLandsConstants.A0_REASON_ABORT_TO_FRONT.equals(startReason);
        if (getTask(mainAr) != getFocusedTopTask() && !skipTaskToFront) {
            VSlog.w(this.TAG, "startMainsAttachedPage: not focused top task");
            return;
        }
        Intent intent = new Intent();
        Bundle attachPageBundle = getConfig().getAttachedBundle(pkgName);
        if (attachPageBundle != null) {
            intent.putExtras(attachPageBundle);
        }
        intent.setClassName(pkgName, relateActName);
        intent.setFlags(268435456);
        intent.putExtra("startReason", startReason);
        intent.putExtra("isStartBottom", isStartBottom);
        Handler handler = !isVirtualDevice() ? this.mPrefHandler : this.mHandler;
        TaskIntent taskIntent = new TaskIntent(mainAr.getTaskId(), intent);
        handler.removeEqualMessages(11, taskIntent);
        Message msg = handler.obtainMessage(11);
        msg.obj = taskIntent;
        msg.arg1 = mainAr.mUserId;
        if (needSync) {
            startAttachedPage(msg.obj, msg.arg1);
        } else {
            handler.sendMessage(msg);
        }
        VSlog.i(this.TAG, "scheduleStartMainsAttachedPage: userid: " + mainAr.mUserId + ", pkg = " + pkgName + ", main record = " + mainAr + ",needSync = " + needSync + ", callers=" + Debug.getCallers(8));
    }

    private static class TaskIntent {
        Intent intent;
        int taskId;

        TaskIntent(int taskId, Intent intent) {
            this.taskId = taskId;
            this.intent = intent;
        }

        public boolean equals(Object obj) {
            return (obj instanceof TaskIntent) && this.taskId == ((TaskIntent) obj).taskId;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startAttachedPage(Object obj, int userId) {
        if (mContext == null || !(obj instanceof TaskIntent)) {
            return;
        }
        try {
            TaskIntent taskIntent = (TaskIntent) obj;
            String startReason = taskIntent.intent.getStringExtra("startReason");
            VSlog.d(this.TAG, "startAttachedPage, reason=" + startReason);
            int taskId = taskIntent.taskId;
            WindowManagerGlobalLock windowManagerGlobalLock = mWms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    Task launchTask = mAtms.mRootWindowContainer.anyTaskForId(taskId);
                    if (taskId != -1 && launchTask != null && launchTask.inVivoMagicWindowingMode()) {
                        if (hasAttachedPage(launchTask)) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                        if ("clear-task-top".equals(startReason)) {
                            ActivityRecord slaveTop = getActvityByPosition(launchTask, 2);
                            ActivityRecord masterTop = getActvityByPosition(launchTask, 1);
                            if (slaveTop != null && masterTop != null) {
                                VSlog.w(this.TAG, "startAttachedPage, no need to start attached.");
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                        }
                        ActivityOptions options = ActivityOptions.makeBasic();
                        options.skipMultiWindowRootTask();
                        options.setLaunchTaskDisplayArea(getDisplayContent().getDefaultTaskDisplayArea().mRemoteToken.toWindowContainerToken());
                        if (launchTask.getRootTask() != null) {
                            launchTask.getRootTask().inVivoMultiTaskWindowingMode();
                        }
                        VSlog.d(this.TAG, "startAttachedPage: notMainInMultiTask: false, launchTask=" + launchTask + ", launchTask.getRootTask()=" + launchTask.getRootTask());
                        if (VivoMultiLandsConstants.A0_REASON_ABORT_TO_FRONT.equals(startReason) || 0 != 0) {
                            VSlog.d(this.TAG, "startAttachedPage launchTask: " + launchTask);
                            options.setAvoidMoveToFront();
                        }
                        options.setLaunchTaskId(taskId);
                        WindowManagerService.resetPriorityAfterLockedSection();
                        if (options != null) {
                            mContext.startActivityAsUser(taskIntent.intent, options.toBundle(), UserHandle.of(userId));
                            return;
                        }
                        return;
                    }
                    VSlog.w(this.TAG, "startAttachedPage, no task: " + taskId);
                    WindowManagerService.resetPriorityAfterLockedSection();
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
        } catch (ActivityNotFoundException e) {
            VSlog.e(this.TAG, "startAttachedPage, can't find the attached");
        } catch (Exception e2) {
            VSlog.e(this.TAG, "startAttachedPage, start attached exception");
        }
    }

    public void replaceAttachPage(String pkgName, String attachPage, Bundle bundle) {
        if (bundle != null) {
            VSlog.i(this.TAG, "replaceAttachPage pkgName " + pkgName + " attachPage " + attachPage + " bundle " + bundle.toString());
        }
        VSlog.i(this.TAG, "replaceAttachPage pkgName " + pkgName + " attachPage " + attachPage);
        getConfig().replaceAttachPage(pkgName, attachPage, bundle);
    }

    private boolean hasAttachedInSplitTask(String pkg, ActivityRecord ar) {
        if (!getConfig().isSupportAppTaskSplitScreen(pkg)) {
            return false;
        }
        return hasAttachedPage(ar.getTask());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$hasAttachedPage$13(ActivityRecord r) {
        return !r.finishing && isAttachedPage(r);
    }

    public boolean hasAttachedPage(Task task) {
        return task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda47
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$hasAttachedPage$13((ActivityRecord) obj);
            }
        }) != null;
    }

    public boolean hasMainPage(Task task) {
        return getMainPage(task) != null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$getMainPage$14(ActivityRecord r) {
        return !r.finishing && isMainPage(r);
    }

    public ActivityRecord getMainPage(Task task) {
        return task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda41
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$getMainPage$14((ActivityRecord) obj);
            }
        });
    }

    public boolean isPkgInLoginStatus(String pkgName, int userId) {
        if (sService == null) {
            return false;
        }
        VivoMultiLandsConfigManager config = sService.getConfig();
        return config.isInLoginStatus(getJoinStr(pkgName, userId)) && config.isSupportAppTaskSplitScreen(pkgName);
    }

    public boolean isPkgInLogoffStatus(String pkgName, int userId) {
        if (sService == null) {
            return false;
        }
        VivoMultiLandsConfigManager config = sService.getConfig();
        return !config.isInLoginStatus(getJoinStr(pkgName, userId)) && config.isSupportAppTaskSplitScreen(pkgName);
    }

    private void executeDragWindow(Task task, final Rect leftBounds, final Rect rightBounds) {
        final String[] dragPkgName = new String[1];
        final Rect tmpLeftBounds = new Rect();
        final Rect tmpRightBounds = new Rect();
        final boolean isRtl = getConfig().isRtl();
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda6
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        this.f$0.lambda$executeDragWindow$15(tmpLeftBounds, isRtl, rightBounds, leftBounds, tmpRightBounds, dragPkgName, (ActivityRecord) obj);
                    }
                });
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$executeDragWindow$15(Rect tmpLeftBounds, boolean isRtl, Rect rightBounds, Rect leftBounds, Rect tmpRightBounds, String[] dragPkgName, ActivityRecord r) {
        if (r.app == null || r.finishing) {
            return;
        }
        if (isMaster(r)) {
            tmpLeftBounds.set(isRtl ? rightBounds : leftBounds);
            setWindowBoundsLocked(r, tmpLeftBounds);
        } else if (isSlave(r)) {
            tmpRightBounds.set(isRtl ? leftBounds : rightBounds);
            setWindowBoundsLocked(r, tmpRightBounds);
        }
        r.ensureActivityConfiguration(true);
        dragPkgName[0] = r.packageName;
    }

    public void resizeMagicWindowBounds(Task stack, Rect leftBounds, Rect rightBounds) {
        executeDragWindow(stack, leftBounds, rightBounds);
    }

    public boolean isDefaultFullscreenActivity(ActivityRecord ar) {
        return this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.DEFAULT_FULLSCREEN_ACTIVITIES, getClassName(ar)) || VivoMultiLandsConstants.DEFAULT_FULLSCREEN_ACTIVITYCOMPONENT.contains(getComponentName(ar)) || getConfig().isFullscreenActivity(getRealPkgName(ar), getClassName(ar));
    }

    public int getFoldMode() {
        return this.mFoldMode;
    }

    public void overrideFinishActivityAnimation(int boundsPosition, boolean isMoveToMiddleOrRight, boolean isTransition, boolean isRightEmpty, boolean isFinishLeftAndRight, boolean isUnAsso) {
        if (this.mWinAnimation != null) {
            this.mWinAnimation.overrideFinishActivityAnimation(boundsPosition, isMoveToMiddleOrRight, isTransition, isRightEmpty, isFinishLeftAndRight, isUnAsso);
        }
    }

    public void setFocusBoundPos(int focusBoundPos) {
        if (this.mWinAnimation != null) {
            this.mWinAnimation.setFocusBoundPos(focusBoundPos);
        }
    }

    public void setIsMiddleOnClickBefore(boolean isMiddle) {
        if (this.mWinAnimation != null) {
            this.mWinAnimation.setIsMiddleOnClickBefore(isMiddle);
        }
    }

    public void overrideStartActivityAnimation(int nextPosition, boolean isRightToLeft, boolean isTransition, boolean allDrawn, int taskId) {
        if (this.mWinAnimation != null) {
            this.mWinAnimation.checkStartAnimRunningTask(taskId);
            this.mWinAnimation.overrideStartActivityAnimation(nextPosition, isRightToLeft, isTransition, allDrawn);
        }
    }

    public void setOpenAppAnimation() {
        if (this.mWinAnimation != null) {
            this.mWinAnimation.setOpenAppAnimation();
        }
    }

    public boolean getRotationAnimaForMW(ScreenRotationAnimation anim, int delta, int originalRotation, int originalHeight, int finalHeight) {
        if (anim == null) {
            return false;
        }
        boolean rotation = false;
        Animation[] mAnim = new Animation[2];
        Integer[] mInt = {Integer.valueOf(originalRotation), Integer.valueOf(delta), Integer.valueOf(originalHeight), Integer.valueOf(finalHeight)};
        boolean isLocked = isKeyguardLocked();
        if (this.mWinAnimation != null && !isLocked) {
            rotation = this.mWinAnimation.getRotationAnim(mInt, mAnim);
            this.mWinAnimation.resetParamsForRotation();
        }
        if (rotation) {
            anim.mRotateExitAnimation = mAnim[0];
            anim.mRotateEnterAnimation = mAnim[1];
        }
        return rotation;
    }

    public void setRotationAnimation(Rect focusBounds, int focusMode, int focusPos) {
        if (this.mWinAnimation != null) {
            this.mWinAnimation.setParamsForRotation(focusBounds, focusMode, focusPos);
        }
    }

    public void updateLayoutWindowLwForMultiLandscape(WindowState win, Rect[] windowFrame, WindowState naviBar, boolean hasNavigationBar) {
        adjustWindowFrame(win, windowFrame, naviBar, hasNavigationBar);
    }

    private void adjustWindowFrame(WindowState win, Rect[] windowFrame, WindowState naviBar, boolean hasNavigationBar) {
        boolean isForceUseArBoundsForMultiLands = false;
        Rect df = windowFrame[0];
        Rect pf = windowFrame[1];
        Rect rect = windowFrame[2];
        Rect rect2 = windowFrame[3];
        Rect rect3 = windowFrame[4];
        Rect bounds = new Rect(win.getBounds());
        if (win.mAttrs.type == 3) {
            if (win.mStartingData != null && win.mStartingData.mIsForceUseArBoundsForMultiLands) {
                isForceUseArBoundsForMultiLands = true;
            }
            if (win.getTask() != null && !isForceUseArBoundsForMultiLands) {
                bounds = new Rect(win.getTask().getBounds());
                win.getMergedOverrideConfiguration().setTo(win.getTask().getMergedOverrideConfiguration());
            }
            df.set(bounds);
            pf.set(bounds);
            windowFrame[5].set(bounds);
            windowFrame[6].set(bounds);
            windowFrame[7].set(bounds);
            VSlog.d(this.TAG, "adjustWindowFrame win:" + win + ", starting type, bounds = " + bounds);
            return;
        }
        if (win.mActivityRecord != null && getConfig().isSupportAppTaskSplitScreen(getPackageName(win.mActivityRecord))) {
            WindowState ime = mWms.mRoot.getCurrentInputMethodWindow();
            if (ime != null && ime.isVisible() && "com.vivo.vtouch".equals(ime.getAttrs().packageName)) {
                if (!this.mLastRotateCamera) {
                    VSlog.i(this.TAG, " sendCameraOrientation for WeChat when vtouch inputMethod show !");
                    sendMessageForSetMultiWinCameraProp(true);
                    return;
                }
                return;
            }
            if (this.mLastRotateCamera) {
                sendMessageForSetMultiWinCameraProp(false);
            }
        }
    }

    boolean getAllDrawnByActivity(IBinder binder) {
        ActivityRecord wtoken = ActivityRecord.forTokenLocked(binder);
        if (wtoken != null) {
            return (wtoken.allDrawn && !wtoken.isRelaunching()) || wtoken.isStartingWindowDisplayed() || wtoken.startingMoved;
        }
        return true;
    }

    public void setBoundsForMultiLands(ActivityRecord currentActivity, Rect newBounds) {
        VSlog.d(this.TAG, "setBoundsForMultiLands currentActivity: " + currentActivity + ", newBounds: " + newBounds + ", caller=" + Debug.getCallers(5));
        if (isKeyguardLocked() || currentActivity.getTask() == null || !currentActivity.getTask().isVisible()) {
            VSlog.i(this.TAG, "setBoundsForMultiLands No animation required");
            return;
        }
        if (currentActivity.mMultiLandsEnteringPip) {
            VSlog.i(this.TAG, "setBoundsForMultiLands mMultiLandsEnteringPip !");
            return;
        }
        if (startMoveAnimationWithFullScreen(currentActivity, newBounds)) {
            return;
        }
        int position = getBoundsPosition(currentActivity, newBounds);
        boolean isMasterToSlave = isMaster(currentActivity) && position == 2;
        boolean isSlaveToMaster = isSlave(currentActivity) && position == 1;
        boolean isMiddleToOther = isInPadMode() && isMiddle(currentActivity) && (position == 1 || position == 2);
        boolean isOtherToMiddle = isInPadMode() && (isMaster(currentActivity) || isSlave(currentActivity)) && position == 3;
        boolean isMove = isMasterToSlave || isSlaveToMaster || isMiddleToOther || isOtherToMiddle;
        boolean isCollectMoveAnimation = isMove && !currentActivity.mTransitionController.isCollecting(currentActivity);
        Rect currentBounds = currentActivity.getRequestedOverrideBounds();
        if (isMove) {
            if (isCollectMoveAnimation) {
                collectWmShellIfNeed(currentActivity, newBounds);
            }
            boolean isToMiddleDoAnim = isOtherToMiddle && currentBounds.width() > newBounds.width();
            if (isSlaveToMaster || isMasterToSlave || isToMiddleDoAnim) {
                boolean diffWidth = newBounds != null && Math.abs(currentBounds.width() - newBounds.width()) > 3;
                boolean hasSameSideTopInMoving = hasSameSideTopInMoving(currentActivity, currentBounds);
                if (!hasSameSideTopInMoving && diffWidth) {
                    currentActivity.mIsMoveAnimFreezeForMW = true;
                    currentActivity.initializeChangeTransition(currentActivity.getBounds());
                    currentActivity.mIsMoveAnimFreezeForMW = false;
                }
            }
            if (currentActivity.getTask().getMlDivider() != null) {
                currentActivity.getTask().getMlDivider().updateDividerSurfaceVisibility(false);
            }
        }
    }

    private boolean hasSameSideTopInMoving(ActivityRecord ar, Rect currentBounds) {
        Transition curTransition = ar.mTransitionController.getCollectingTransition();
        if (curTransition != null) {
            for (Transition.ChangeInfo change : curTransition.mChanges.values()) {
                if (change.mAbsoluteBounds.equals(currentBounds) && change.mSnapshot != null && change.mVisible && change.mContainer.asActivityRecord() != null && change.mContainer.asActivityRecord() != ar && !change.mContainer.asActivityRecord().finishing && change.mContainer.asActivityRecord().getBounds().left != change.mAbsoluteBounds.left) {
                    VSlog.d(this.TAG, "hasSameSideTopInMoving, top = " + change.mContainer.asActivityRecord() + ", ar = " + ar + ", start bounds = " + currentBounds + ", end bounds = " + change.mContainer.asActivityRecord().getBounds());
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    private boolean isDoubleWindowToSingle(ActivityRecord currentActivity, ActivityRecord otherTop, Rect newRect) {
        if (isFoldableDevice() && !isVirtualDevice() && newRect == null) {
            return isMaster(currentActivity) || isSlave(currentActivity);
        }
        return false;
    }

    private boolean isSingelWindowToDouble(ActivityRecord currentActivity, Rect newBounds) {
        Rect currenBounds = currentActivity.getRequestedOverrideBounds();
        int position = getBoundsPosition(currentActivity, newBounds);
        boolean isSingleToDouble = currenBounds.isEmpty() && position == 1 && currentActivity.getTask() != null && currentActivity.getTask().getTopNonFinishingActivity() != currentActivity;
        return isSingleToDouble && isFoldableDevice();
    }

    private boolean isDoubleToFullScreen(ActivityRecord currentActivity, Rect newBounds) {
        ActivityRecord topActivity = currentActivity.getTask() == null ? null : currentActivity.getTask().getTopActivity(true, true);
        if (isMaster(currentActivity) && topActivity != null && topActivity.isFinishing() && isFullScreenActivity(topActivity)) {
            return false;
        }
        int position = getBoundsPosition(currentActivity, newBounds);
        boolean isDoubleToFullSreen = (isMaster(currentActivity) || isSlave(currentActivity)) && position == 5;
        boolean isPadDCInTransition = isPadDevice() && this.mDisplayContent.inTransition();
        return isDoubleToFullSreen && !isPadDCInTransition;
    }

    private boolean isExitFullScreenVideoActivity(ActivityRecord currentActivity, Rect newBounds) {
        int position = getBoundsPosition(currentActivity, newBounds);
        boolean isFullScreenToDouble = isFull(currentActivity) && !currentActivity.isState(ActivityRecord.State.INITIALIZING) && (position == 2 || position == 1) && currentActivity.isTopRunningActivity();
        boolean isPadDCInTransition = isPadDevice() && this.mDisplayContent.inTransition();
        return isFullScreenToDouble && !isPadDCInTransition;
    }

    private boolean startMoveAnimationWithFullScreen(ActivityRecord currentActivity, Rect newBounds) {
        ActivityRecord otherTop = getActvityByPosition(currentActivity, isMaster(currentActivity) ? 2 : 1, 0);
        if (!this.mModeSwitcher.mIsEnableStartMoveAnimWithFullScreen || this.mDisplayContent.isRotationChanging()) {
            return false;
        }
        if (otherTop != null && isDoubleWindowToSingle(currentActivity, otherTop, newBounds)) {
            startMoveAnimationWithFullScreen(currentActivity, otherTop, true, false);
            VSlog.i(this.TAG, " startMoveAnimationWithFullScreen, isDoubleWindowToSingle currentActivity " + currentActivity + " newBounds " + newBounds);
            return true;
        }
        if (isSingelWindowToDouble(currentActivity, newBounds)) {
            startMoveAnimationWithFullScreen(currentActivity, null, false, false);
            VSlog.i(this.TAG, " startMoveAnimationWithFullScreen, isSingelWindowToDouble currentActivity " + currentActivity + " newBounds " + newBounds);
            return true;
        }
        if (isExitFullScreenVideoActivity(currentActivity, newBounds)) {
            VSlog.i(this.TAG, " startMoveAnimationWithFullScreen, isExitFullScreenVideoActivity currentActivity " + currentActivity + " newBounds " + newBounds);
            int position = getBoundsPosition(currentActivity, newBounds);
            startMoveAnimationWithFullScreen(currentActivity, null, false, position == 2);
            return true;
        }
        if (!isDoubleToFullScreen(currentActivity, newBounds)) {
            return false;
        }
        VSlog.i(this.TAG, " startMoveAnimationWithFullScreen, isDoubleToFullScreen currentActivity " + currentActivity + " newBounds " + newBounds);
        startMoveAnimationWithFullScreen(currentActivity, currentActivity, true, false);
        return true;
    }

    public void startMoveAnimationWithFullScreen(ActivityRecord focus, ActivityRecord next, boolean fullscreen, boolean isVideoExitMax) {
        Rect rect;
        if (focus == null || focus.getTask() == null) {
            return;
        }
        boolean isVideoEnterOrExit = (focus.mIsFullScreenVideoInLandscape && fullscreen) || isVideoExitMax;
        if (getConfig().isSupportAppTaskSplitScreen(getPackageName(focus)) && !isVideoEnterOrExit) {
            return;
        }
        Rect parentBounds = focus.getTask().getBounds();
        Rect startBounds = focus.getBounds();
        if (fullscreen) {
            rect = parentBounds;
        } else {
            rect = new Rect(getBounds(focus, isVideoExitMax ? 2 : 1));
        }
        Rect endBounds = rect;
        VSlog.d(this.TAG, "startMoveAnimationFullScreen, fullscreen: " + fullscreen + ", startBounds: " + startBounds + ", endBounds: " + endBounds + ", focus " + focus + ",next " + next);
        mWms.setMagicWindowAnimation(this.mDisplayID, true, (Animation) null, (Animation) null);
        mWms.setMagicWindowAnimation(this.mDisplayID, false, (Animation) null, (Animation) null);
        getDisplayContent().setActivityTransitionMwMode(1, true);
        getDisplayContent().setActivityTransitionMwMode(1, false);
        float cornerRadius = supportCornerRadius() ? getConfig().getCornerRadius() : 0.0f;
        VivoMultiLandsWinAnimation.AnimationParams animParams = this.mWinAnimation.getFullscreenAnimation(startBounds, endBounds, parentBounds, fullscreen);
        if (fullscreen) {
            Rect existStartBounds = new Rect(getBounds(focus, 2));
            VivoMultiLandsWinAnimation.AnimationParams exitAnimParams = this.mWinAnimation.getExitActivityRecordAnimation(existStartBounds, parentBounds);
            new VivoMultiLandsWinSplitAnimation.SplitScreenAnimation().startMoveAnimationToFullScreen(focus, next, animParams, exitAnimParams, cornerRadius);
            if (focus.getTask().getMlDivider() != null) {
                focus.getTask().getMlDivider().updateDividerVisible(false);
            }
            return;
        }
        final Task task = focus.getTask();
        Runnable finishCallBack = new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$startMoveAnimationWithFullScreen$16(task);
            }
        };
        Runnable startCallBack = new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$startMoveAnimationWithFullScreen$17();
            }
        };
        new VivoMultiLandsWinSplitAnimation.SplitScreenAnimation().startMoveAnimationFromFullScreen(focus, animParams, false, cornerRadius, finishCallBack, startCallBack);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startMoveAnimationWithFullScreen$16(Task task) {
        getUI().setInSingleToDoubleAnimating(false);
        if (task != null && task.getMlDivider() != null) {
            task.getMlDivider().updateDividerVisible(true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startMoveAnimationWithFullScreen$17() {
        getUI().setInSingleToDoubleAnimating(true);
    }

    public void startFullScreenAnim(ActivityRecord ar) {
        if (ar == null) {
            return;
        }
        float cornerRadius = supportCornerRadius() ? getConfig().getCornerRadius() : 0.0f;
        Rect fullscreenBounds = getBounds(ar, 5);
        VivoMultiLandsWinAnimation.AnimationParams animParams = this.mWinAnimation.getFullscreenAnimation(fullscreenBounds, fullscreenBounds, fullscreenBounds, true);
        new VivoMultiLandsWinSplitAnimation.SplitScreenAnimation().startFullScreenAnim(ar, animParams, cornerRadius);
    }

    public void hideIme(Task task) {
        InputTarget imeInputTarget = mAtms.mWindowManager.getDefaultDisplayContentLocked().getImeInputTarget();
        Task imeTarget = (imeInputTarget == null || imeInputTarget.getWindowState() == null) ? null : imeInputTarget.getWindowState().getTask();
        if (imeTarget != null && imeTarget == task) {
            VSlog.d(this.TAG, "hide ime for multilands");
            InputMethodManagerInternal.get().hideAllInputMethods(4, task.getDisplayId());
        }
    }

    public boolean onBackPressedForMultiLandscape(IBinder token) {
        ActivityRecord ar = ActivityRecord.isInRootTaskLocked(token);
        if (!this.mConfig.isSupportMainAttachedMode(getPackageName(ar)) || !isAttachedPage(ar)) {
            return false;
        }
        ActivityRecord masterTop = getActvityByPosition(ar, 1, 0);
        ActivityRecord slaveTop = getActvityByPosition(ar, 2, 0);
        if (isUnAssociation(ar) && ar == slaveTop && getActvityByPosition(ar, 2, 1) == null) {
            ActivityRecord masterNext = getActvityByPosition(ar, 1, 1);
            if (masterNext != null) {
                VSlog.d(this.TAG, "onBackPressed activity: " + ar);
                return false;
            }
        }
        VSlog.i(this.TAG, "onBackPressed, activity: " + ar + ", request bounds is " + ar.getRequestedOverrideBounds() + ", masterTop is " + masterTop + ", slaveTop is " + slaveTop);
        if (!isMainPage(masterTop) || !isAttachedPage(slaveTop)) {
            return false;
        }
        VSlog.i(this.TAG, "onBackPressed, move task to back, activity = " + ar);
        mAtms.mActivityClientController.moveActivityTaskToBack(token, true);
        return true;
    }

    public void dispatchActivityLifeStateForMultiLandscape(final ActivityRecord record, String state) {
        Task task = record.getTask();
        if (task == null) {
            return;
        }
        if (task.inSplitScreenWindowingMode() || mWms.mVivoSplitScreenManager.isMultiWindowEnterJustWithDisplay()) {
            if (getConfig().isSupportAppTaskSplitScreen(record.packageName)) {
                this.mWinSplitMng.addOrUpdateMainActivityStat(record);
            }
        } else {
            ActivityRecord resumeActivity = record;
            if (VivoMultiLandsConstants.PERMISSION_ACTIVITY.contains(record.info.name)) {
                resumeActivity = task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda22
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoMultiLandsWindowService.lambda$dispatchActivityLifeStateForMultiLandscape$18(record, (ActivityRecord) obj);
                    }
                });
            }
            dispatchActivityOnResumed(resumeActivity);
        }
    }

    static /* synthetic */ boolean lambda$dispatchActivityLifeStateForMultiLandscape$18(ActivityRecord record, ActivityRecord r) {
        return (r.finishing || r == record) ? false : true;
    }

    private void dispatchActivityOnResumed(final ActivityRecord resumeActivity) {
        if (resumeActivity == null || resumeActivity.getTask() == null) {
            return;
        }
        VSlog.i(this.TAG, "dispatchActivityOnResumed, activity=" + resumeActivity + ", occludesParent=" + resumeActivity.occludesParent() + ", req bounds = " + resumeActivity.getRequestedOverrideBounds() + ", WindowingMode = " + resumeActivity.getWindowingMode() + ", ar magic type = " + resumeActivity.mMagicWindowPageType);
        String pkg = getRealPkgName(resumeActivity);
        if (isNeedRotateCamera() != this.mLastRotateCamera) {
            sendMessageForSetMultiWinCameraProp(isNeedRotateCamera());
        }
        requestRotation(resumeActivity);
        if (getConfig().isSupportAppTaskSplitScreen(pkg)) {
            this.mWinSplitMng.addOrUpdateMainActivityStat(resumeActivity);
        }
        if (!isHealthState(resumeActivity)) {
            startRightWhenOnResume(resumeActivity, pkg);
        }
        Rect taskFullScreen = getBounds(resumeActivity, 5);
        if (isBallPanelState(resumeActivity) && isSlave(resumeActivity)) {
            resumeActivity.setBounds(taskFullScreen);
        }
        final Task task = resumeActivity.getTask();
        boolean taskInDragFull = inDragFullscreenMode(task) && !isDefaultFullscreenActivity(resumeActivity);
        boolean isResumeFull = isFull(resumeActivity);
        VSlog.i(this.TAG, "dispatchActivityOnResumed taskInDragFull: " + taskInDragFull + ", isResumeFull: " + isResumeFull);
        if (isResumeFull && !taskInDragFull && task.getMlDivider() != null) {
            task.getMlDivider().updateDividerVisible(false);
        }
        if (!resumeActivity.inVivoMagicWindowingMode()) {
            return;
        }
        adjustBoundsForProcDied(resumeActivity);
        if (getConfig().isSupportAppTaskSplitScreen(pkg) && isAttachedPage(resumeActivity) && isFullScreenActivity(resumeActivity)) {
            Rect bound = getBounds(resumeActivity, 2);
            VSlog.i(this.TAG, "dispatchActivityOnResumed, resumeActivity:" + resumeActivity + " slave Bounds:" + bound);
            resumeActivity.setBounds(bound);
        }
        onResumeStartAttachIfNeeded(resumeActivity);
        ActivityRecord topActivity = (task == null || task.getChildCount() != 2) ? null : task.getChildAt(1).asActivityRecord();
        if (topActivity != null && topActivity.finishing && isSlave(topActivity)) {
            VSlog.d(this.TAG, "dispatchActivityOnResumed, call scheduleIdleLocked");
            mAtms.mTaskSupervisor.scheduleIdle();
        }
        adjustWindowPositionForResume(resumeActivity);
        checkResumeStateForMagicWindow(resumeActivity);
        boolean canShowWhileOccluded = mAms.mWindowManager.mPolicy.isKeyguardOccluded();
        if (canShowWhileOccluded && resumeActivity.isTopRunningActivity() && resumeActivity.nowVisible) {
            boolean isKeyguardLocked = isKeyguardLocked();
            VSlog.d(this.TAG, "dispatchActivityOnResumed, canShow Occluded:" + canShowWhileOccluded + " isKeyguardLocked, :" + isKeyguardLocked);
            boolean isWeChatVideo = "com.tencent.mm.plugin.voip.ui.VideoActivity".equals(getClassName(resumeActivity));
            if (isKeyguardLocked && !isWeChatVideo) {
                Rect bounds = getBounds(resumeActivity, 3);
                resumeActivity.setBounds(bounds);
            } else {
                adjustWindowPositionForMiddle(resumeActivity);
            }
        }
        ActivityRecord topAr = task.getTopActivity(false, true);
        ActivityRecord belowResume = task.getActivityBelow(resumeActivity);
        boolean isNextSlaveTrans = resumeActivity.mMagicWindowPageType != 1 && topAr == resumeActivity && isSlave(resumeActivity) && isSlave(belowResume);
        VSlog.d(this.TAG, "dispatchActivityOnResumed, mIsFinishAllRightBottom " + resumeActivity.mIsFinishAllRightBottom + ", occludesParent " + resumeActivity.occludesParent() + ", !resumeActivity.mFinishMagicActivityWithSingleTop " + (!resumeActivity.mFinishMagicActivityWithSingleTop) + ", isNextSlaveTrans " + isNextSlaveTrans + ",r=" + resumeActivity);
        if (!resumeActivity.occludesParent()) {
            resumeActivity.mIsWindowOpacityFinishRightBottom = resumeActivity.mIsFinishAllRightBottom;
        }
        if (resumeActivity.mIsFinishAllRightBottom && !isNextSlaveTrans && resumeActivity.occludesParent() && !resumeActivity.mFinishMagicActivityWithSingleTop) {
            VSlog.d(this.TAG, "dispatchActivityOnResumed, resume for mIsFinishAllRightBottom,r=" + resumeActivity);
            if (!isJDFultterActivity(resumeActivity)) {
                finishMagicWindow(resumeActivity, false);
            }
        }
        if (VivoMultiLandsConstants.FINISH_MAGIC_WINDOW_NOT_KEEP_RELATE.contains(getClassName(resumeActivity)) && isSlave(resumeActivity) && !isAttachedPage(resumeActivity)) {
            removeAttachedActivity(task, false);
        }
        if (getConfig().isSupportAppTaskSplitScreen(pkg) && isAttachedPage(resumeActivity) && this.mFoldMode == 2) {
            VSlog.d(this.TAG, "dispatchActivityOnResumed, wechat finishMagicWindow,r=" + resumeActivity);
            finishMagicWindow(resumeActivity, false);
        }
        if ("com.tencent.mm.plugin.base.stub.WXBizEntryActivity".equals(getClassName(resumeActivity))) {
            Slog.i(this.TAG, "resumeActivityForVivoMagicWin, doublecode resumeTask:" + task);
            task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda13
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$dispatchActivityOnResumed$19(resumeActivity, (ActivityRecord) obj);
                }
            });
        }
        resumeActivity.mIsFinishAllRightBottom = false;
        if (isMaster(resumeActivity)) {
            resumeUnusualActivity(resumeActivity, 2);
        }
        if (isSlave(resumeActivity)) {
            resumeUnusualActivity(resumeActivity, 1);
        }
        final ActivityRecord taskTopActivity = task.getTopActivity(false, true);
        if (taskTopActivity != null) {
            task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda14
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$dispatchActivityOnResumed$20(taskTopActivity, resumeActivity, task, (ActivityRecord) obj);
                }
            });
        }
        if (resumeActivity.intent != null) {
            boolean isAttachStartBottom = resumeActivity.intent.getBooleanExtra("isStartBottom", false);
            if (isAttachedPage(resumeActivity) && resumeActivity == topAr && isAttachStartBottom && isSlave(resumeActivity)) {
                VSlog.i(this.TAG, "move AttachPage to bottom !");
                resumeActivity.intent.putExtra("isStartBottom", false);
                task.positionChildAt(1, resumeActivity, false);
                task.ensureActivitiesVisible((ActivityRecord) null);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dispatchActivityOnResumed$19(ActivityRecord resumeActivity, ActivityRecord r) {
        if (!r.finishing) {
            Slog.i(this.TAG, "resumeActivityForVivoMagicWin, doublecode record :" + r);
            if (resumeActivity != r) {
                if (r.toString().contains("plugin.appbrand.ui.AppBrandPluginUI") || r.toString().contains("stub.WXBizEntryActivity")) {
                    r.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT, true);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dispatchActivityOnResumed$20(ActivityRecord taskTopActivity, ActivityRecord resumeActivity, Task task, ActivityRecord r) {
        if (!VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(getClassName(taskTopActivity)) && getPackageName(taskTopActivity) != null) {
            if ((getPackageName(taskTopActivity).equals(getRealPkgName(taskTopActivity)) || !isFullScreenActivity(taskTopActivity)) && !getConfig().isSupportAppTaskSplitScreen(getRealPkgName(resumeActivity)) && VivoMultiLandsConstants.PERMISSION_ACTIVITY.contains(r.info.name) && !r.isTopRunningActivity() && !r.finishing) {
                VSlog.i(this.TAG, "move permission activity to top !");
                task.moveActivityToFront(r);
                mAtms.mRootWindowContainer.resumeFocusedTasksTopActivities();
            }
        }
    }

    private void onResumeStartAttachIfNeeded(ActivityRecord resumeActivity) {
        if ((isNotHasSlaveAndTopMasterTransitionAr(resumeActivity) || (isMainPage(resumeActivity) && isMaster(resumeActivity))) && !getConfig().isSupportAppTaskSplitScreen(getPackageName(resumeActivity))) {
            String startReason = inVivoMultiTaskWindowingMode() ? VivoMultiLandsConstants.A0_REASON_ABORT_TO_FRONT : null;
            startAttachedPageIfNeed(resumeActivity, false, startReason);
        }
    }

    private boolean isNotHasSlaveAndTopMasterTransitionAr(ActivityRecord resumeActivity) {
        Task task = resumeActivity.getTask();
        ActivityRecord masterTop = getActvityByPosition(task.getTopActivity(false, true), 1, 0);
        ActivityRecord slaveTop = getActvityByPosition(task.getTopActivity(false, true), 2, 0);
        String pkgName = getRealPkgName(resumeActivity);
        return masterTop == resumeActivity && slaveTop == null && hasMainPage(task) && isSpecTransActivity(masterTop) && getConfig().isSupportMainAttachedMode(pkgName);
    }

    private void adjustBoundsForProcDied(ActivityRecord resumeActivity) {
        ActivityRecord topMaster = getActvityByPosition(resumeActivity, 1, 0);
        ActivityRecord topSlave = getActvityByPosition(resumeActivity, 2, 0);
        if (topMaster != null && topSlave != null) {
            if (topMaster.isState(ActivityRecord.State.DESTROYED) || topSlave.isState(ActivityRecord.State.DESTROYED)) {
                if (resumeActivity == topMaster || resumeActivity == topSlave) {
                    Task task = resumeActivity.getTask();
                    int destroyCount = 0;
                    for (int i = 0; i < task.getChildCount(); i++) {
                        ActivityRecord record = task.getChildAt(i).asActivityRecord();
                        if (record != null && record.isState(ActivityRecord.State.DESTROYED)) {
                            destroyCount++;
                        }
                    }
                    int i2 = task.getChildCount();
                    if (i2 - 1 == destroyCount) {
                        Rect bounds = getBounds(resumeActivity, 3);
                        VSlog.i(this.TAG, "adjust slave or master to middle for process died if one of the two Activities in the Destroyed");
                        resumeActivity.setBounds(bounds);
                        updateMultiLandscapeUI(resumeActivity, false);
                    }
                }
            }
        }
    }

    private boolean isJDFultterActivity(ActivityRecord r) {
        ComponentName component;
        return r != null && (component = r.mActivityComponent) != null && "com.jingdong.app.mall".equals(component.getPackageName()) && component.getClassName().contains("JDFlutterMainActivity");
    }

    private void requestRotation(ActivityRecord activity) {
        if (isFoldableDevice() && !isVirtualDevice() && isNormalFullscreenMode(activity.getTask()) && !activity.mIsFullScreenVideoInLandscape && getFoldMode() == 1 && isLandScapeOrientation(activity.getTask()) && isPackageEnableMultiLands(getRealPkgName(activity))) {
            activity.setRequestedOrientation(1);
        }
    }

    boolean isNormalFullscreenMode(Task task) {
        if (task == null || task.getRootTask() == null) {
            return false;
        }
        Task taskRoot = task.getRootTask();
        boolean normalFull = (taskRoot.getWindowingMode() == 1 || taskRoot.getWindowingMode() == 0) && !taskRoot.inSplitScreenWindowingMode();
        boolean inMultiTask = taskRoot.inVivoMultiTaskWindowingMode() && task.inVivoMultiTaskWindowingMode();
        boolean inFreeForm = this.mModeSwitcher.getPolicy().isSupportFreeFormContext(task);
        return normalFull || inMultiTask || inFreeForm;
    }

    private void startRightWhenOnResume(ActivityRecord resumeAr, String pkg) {
        Task task;
        if (!isPkgInLoginStatus(pkg, resumeAr.mUserId) || !isNeedStartOrMoveRight(resumeAr, pkg) || (task = resumeAr.getTask()) == null || task.getRootTask() == null) {
            return;
        }
        boolean resumeArIsFocused = task == getFocusedTopTask();
        boolean onlyMainInMultiTask = !resumeArIsFocused && (task.getRootTask().inVivoMultiTaskWindowingMode() || this.mModeSwitcher.getPolicy().isSupportFreeFormContext(task)) && task.getTask().getNonFinishingActivityCount() == 1;
        VSlog.d(this.TAG, "startRightWhenOnResume, resumeAr=" + resumeAr + ", resumeArIsFocused=" + resumeArIsFocused + ", onlyMainInMultiTask=" + onlyMainInMultiTask + ", taskchildcount=" + task.getChildCount() + ", nonfinishcount=" + task.getTask().getNonFinishingActivityCount());
        if (isMainPage(resumeAr) && (resumeArIsFocused || onlyMainInMultiTask)) {
            VSlog.w(this.TAG, "startRightWhenOnResume, resumeAr on the top");
            startAttachedPageAndSetMainMode(resumeAr, pkg);
        } else if (isAttachedPage(resumeAr)) {
            ActivityRecord preAr = getActvityByPosition(resumeAr, 0, 1);
            if (isMiddle(preAr) && isSlave(resumeAr)) {
                task.moveActivityToFront(preAr);
                VSlog.i(this.TAG, "startRightWhenOnResume, start right resume move the middle to top");
            }
        }
    }

    private void startAttachedPageAndSetMainMode(ActivityRecord mainAr, String pkgName) {
        final ArrayList<ActivityRecord> otherArList = new ArrayList<>();
        mainAr.getTask().forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda3
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$startAttachedPageAndSetMainMode$21(otherArList, (ActivityRecord) obj);
            }
        });
        if (!isMaster(mainAr) || !mainAr.inVivoMagicWindowingMode()) {
            this.mWinSplitMng.addOrUpdateMainActivityStat(mainAr);
            if (mainAr.getTask().getMlTaskBgController() != null) {
                mainAr.getTask().getMlTaskBgController().fillTaskBackground();
            }
            updateActivityModeAndBounds(mainAr, getBounds(mainAr, 1));
        }
        boolean isNeedCreateAttachForColdLaunch = otherArList.size() == 1 && !hasAttachedInSplitTask(pkgName, mainAr) && mainAr.isTopRunningActivity() && mainAr.createTime > otherArList.get(0).createTime;
        VSlog.i(this.TAG, "startAttachedPageAndSetMainMode, start other activity size " + otherArList.size() + ", isNeedCreateAttachForColdLaunch " + isNeedCreateAttachForColdLaunch);
        if (otherArList.size() == 0 || isNeedCreateAttachForColdLaunch) {
            String relateActName = getConfig().getAttachedPage(pkgName);
            VSlog.i(this.TAG, "startAttachedPageAndSetMainMode, size-0, relateActName" + relateActName);
            if (!TextUtils.isEmpty(relateActName)) {
                inVivoMultiTaskWindowingMode();
                scheduleStartMainsAttachedPage(pkgName, relateActName, mainAr, null, true);
                return;
            }
            return;
        }
        Iterator<ActivityRecord> it = otherArList.iterator();
        while (it.hasNext()) {
            ActivityRecord otherAr = it.next();
            VSlog.i(this.TAG, "startAttachedPageAndSetMainMode, loop other=" + otherAr);
            if (!isSlave(otherAr) && !isMaster(otherAr) && !VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(getClassName(otherAr)) && !otherAr.isPasswordActivity() && (!getConfig().isSupportAppTaskSplitScreen(pkgName) || !isDefaultFullscreenActivity(otherAr))) {
                updateActivityModeAndBounds(otherAr, getBounds(otherAr, 2));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startAttachedPageAndSetMainMode$21(ArrayList otherArList, ActivityRecord r) {
        if (!r.finishing && !isMainPage(r)) {
            otherArList.add(r);
        }
    }

    private void updateActivityModeAndBounds(ActivityRecord record, Rect bounds) {
        if (record == null) {
            return;
        }
        Task task = record.getTask();
        if (task != null && !task.inVivoMagicWindowingMode()) {
            this.mModeSwitcher.setTaskWindowingMode(task, 86, true);
        }
        VSlog.d(this.TAG, "updateActivityModeAndBounds, record:" + record + ", Bounds:" + bounds + " callers:" + Debug.getCallers(8));
        record.setWindowingMode(86);
        record.setBounds(bounds);
    }

    private void resumeUnusualActivity(ActivityRecord resumeActivity, int windowPosition) {
        ActivityRecord activity = getActvityByPosition(resumeActivity, windowPosition, 0);
        Task task = resumeActivity.getTask();
        if (activity == null) {
            return;
        }
        if (resumeActivity.finishing || resumeActivity.isState(ActivityRecord.State.PAUSED, ActivityRecord.State.PAUSING)) {
            VSlog.d(this.TAG, "resumeUnusualActivity, resumeActivity is finishing or pausing return !");
            return;
        }
        VSlog.d(this.TAG, "resumeUnusualActivity, activity: " + activity + ", resumeActivity: " + resumeActivity + ", state: " + activity.getState() + ", windowPosition: " + windowPosition);
        boolean isNeedResume = isNeedResumeState(activity);
        boolean isNoMainWindow = isNoMainWindowInNormalState(activity);
        ActivityRecord topAr = task.getTopActivity(false, true);
        if (VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(getClassName(topAr)) && topAr.isTopRunningActivity() && !topAr.finishing) {
            return;
        }
        if (getConfig().isSupportAppTaskSplitScreen(getPackageName(resumeActivity)) && isMainPage(activity) && windowPosition == 1 && (activity.isState(ActivityRecord.State.PAUSED, ActivityRecord.State.DESTROYED) || (activity.isState(ActivityRecord.State.STARTED) && !activity.isVisible()))) {
            isNeedResume = true;
            VSlog.i(this.TAG, "resumeUnusualActivity, AppTask, unusualActivity = " + activity);
        }
        if ("com.wuba".equals(getPackageName(resumeActivity)) && isMainPage(activity) && isNoMainWindow && windowPosition == 1 && activity.isState(ActivityRecord.State.PAUSED)) {
            int count = 0;
            for (int i = task.getChildCount() - 1; i >= 0; i--) {
                if (isMainPage((ActivityRecord) task.getChildAt(i))) {
                    count++;
                }
                if (count > 1) {
                    return;
                }
            }
        }
        if (activity == topAr && activity.isState(ActivityRecord.State.STARTED) && resumeActivity.mIsSetResumeFromMultiLands) {
            return;
        }
        if ((isNeedResume || isNoMainWindow) && isSupportMultiResume(getPackageName(resumeActivity))) {
            VSlog.i(this.TAG, "resumeUnusualActivity, minimalResumeActivityLocked unusualActivity = " + activity);
            setActivityResumeAndNotifyClient(activity);
        }
    }

    private boolean isNeedResumeState(ActivityRecord activity) {
        return activity.isState(ActivityRecord.State.STARTED, ActivityRecord.State.PAUSING, ActivityRecord.State.PAUSED);
    }

    private boolean isNoMainWindowInNormalState(ActivityRecord activity) {
        return activity != null && activity.findMainWindow() == null && activity.isState(ActivityRecord.State.STARTED, ActivityRecord.State.RESUMED, ActivityRecord.State.PAUSING, ActivityRecord.State.PAUSED);
    }

    public void onFirstWindowDrawn(ActivityRecord activity, WindowState win) {
        Task task = activity.getTask();
        if (task == null) {
            return;
        }
        if (activity.isEmbedded() && task.getMlTaskBgController() != null) {
            if (!task.getMlTaskBgController().hasBackground()) {
                task.fillTaskBackgroundForEmbedding();
            }
            if (!task.getMlTaskBgController().hasNavDim()) {
                task.getMlTaskBgController().changeTaskBackgroundAlphaForEmbedding(1.0f);
            }
        }
        if (win == activity.findMainWindow() && task.inVivoMagicWindowingMode() && activity.inVivoMagicWindowingMode()) {
            updateMultiLandscapeUI(task.getTopActivity(false, true), false, false);
            ActivityRecord masterTop = getActvityByPosition(activity, 1);
            ActivityRecord slaveTop = getActvityByPosition(activity, 2);
            if (masterTop == activity && slaveTop != null && isSupportMultiResume(getPackageName(activity)) && slaveTop.isState(ActivityRecord.State.RESUMED) && isNeedResumeState(activity) && !isAttachedPage(slaveTop)) {
                VSlog.i(this.TAG, "onFirstWindowDrawn check master state, minimalResumeActivityLocked activity = " + activity);
                setActivityResumeAndNotifyClient(activity);
            }
        }
        if (win == activity.findMainWindow() && inDragFullscreenMode(task) && task.getTopActivity(false, true) == activity && !activity.mTransitionController.isCollecting(activity)) {
            updateMultiLandscapeUI(activity, false, false);
            if (task.getMlTaskBgController() != null) {
                task.getMlTaskBgController().clearTaskBackground();
            }
        }
        if (win.mAttrs.type == 1 && shouldHideBlur(activity)) {
            hideBlur(task);
        }
    }

    private void setActivityResumeAndNotifyClient(ActivityRecord activity) {
        if (activity == null || activity.finishing || activity.getTask() == null || !activity.attachedToProcess()) {
            return;
        }
        ActivityRecord topResume = activity.getTask().getResumedActivity();
        activity.setState(ActivityRecord.State.RESUMED, "ActivityResumeForMultiLands");
        if (activity.results != null && activity.results.size() > 0) {
            ActivityResultItem activityResultItem = ActivityResultItem.obtain(activity.token, activity.results);
            try {
                mAtms.getLifecycleManager().scheduleTransactionItem(activity.app.getThread(), activityResultItem);
            } catch (RemoteException e) {
                VSlog.i(this.TAG, "send result error activity:" + activity);
            }
        }
        activity.completeResumeLocked();
        activity.mIsSetResumeFromMultiLands = true;
        VSlog.i(this.TAG, "setActivityResumeAndNotifyClient activity " + activity + " topResume " + topResume);
        if (topResume != null && topResume != activity) {
            activity.getTask().onActivityStateChanged(topResume, ActivityRecord.State.RESUMED, "checkResumeStateForMagicWindowDoubleResume");
        }
        ResumeActivityItem activityResultItem2 = ResumeActivityItem.obtain(activity.token, this.mDisplayContent.isNextTransitionForward(), activity.shouldSendCompatFakeFocus());
        try {
            mAtms.getLifecycleManager().scheduleTransactionItem(activity.app.getThread(), activityResultItem2);
        } catch (RemoteException e2) {
            VSlog.i(this.TAG, "setActivityResumeAndNotifyClient error activity:" + activity);
        }
    }

    public boolean isNotYetVisibleForMultiLand(ActivityRecord finishActivity) {
        ActivityRecord topActivity;
        Task task = finishActivity.getTask();
        if (task == null || (topActivity = task.getTopActivity(false, false)) == null) {
            return false;
        }
        if (isMiddle(topActivity)) {
            return (topActivity.isVisible() && topActivity.isVisibleRequested()) ? false : true;
        }
        ActivityRecord masterTop = getActvityByPosition(topActivity, 1);
        ActivityRecord slaveTop = getActvityByPosition(topActivity, 2);
        if (masterTop == null || slaveTop == null) {
            return false;
        }
        return (masterTop.isVisible() && masterTop.isVisibleRequested() && slaveTop.isVisible() && slaveTop.isVisibleRequested()) ? false : true;
    }

    public void updateFocusActivityForMultiLandscape(ActivityRecord record) {
        if (record == null || record.getTask() == null) {
            return;
        }
        if (this.mRecentsAnimRunning) {
            VSlog.w(this.TAG, "updateFocusActivity, record=" + record + ", in recent, return");
            return;
        }
        VSlog.i(this.TAG, "updateFocusActivity, record " + record);
        if (isSlave(record)) {
            moveRightActivitiesToFront(record);
        } else {
            moveToFrontInner(record);
        }
    }

    public boolean updateRotationForMultiLandscape(int rotation) {
        boolean isRotationLand = true;
        if (!VivoMwUtils.isInSuitableScene(true) || isVirtualDevice()) {
            return false;
        }
        boolean isRotationChanged = rotation != getCurrentDefaultRotation();
        if (getConfig() != null) {
            VSlog.d(this.TAG, "update deviceRotation: " + rotation);
            getConfig().deviceRotation = rotation;
        }
        if (rotation != 1 && rotation != 3) {
            isRotationLand = false;
        }
        if (this.mFirstMultiLandsWindow && isPadDevice() && isRotationChanged && isPackageEnableMultiLands(getRealPkgName(getTopActivity()))) {
            updateGuideDialogForRotationChange(isRotationLand);
        }
        VSlog.i(this.TAG, "### Execute -> updateRotationForMultiLandscape, rotation:" + rotation);
        return false;
    }

    private int getCurrentDefaultRotation() {
        if (this.mDisplayID == 0) {
            return mAms.mWindowManager.getDefaultDisplayRotation();
        }
        return 1;
    }

    public boolean shouldSkipPausingForMultiLandscape(ActivityRecord resumedActivity, ActivityRecord next) {
        if (!isSupportMultiResume(getPackageName(next))) {
            VSlog.i(this.TAG, "shouldSkipPausing: app is not support multi-resume");
            return false;
        }
        if (this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.SUPPORT_MULTI_RESUME_BUT_NOT_SKIP_PAUSE, getPackageName(resumedActivity))) {
            VSlog.i(this.TAG, "shouldSkipPausing: app is support multi-resume but not skip pause");
            return false;
        }
        if (resumedActivity.finishing) {
            VSlog.i(this.TAG, "shouldSkipPausing: app is finishing");
            return false;
        }
        VSlog.i(this.TAG, "shouldSkipPausing, resumed:" + resumedActivity + " next:" + next);
        boolean isFocusSlaveChangeToMaster = isSlave(resumedActivity) && isMaster(next);
        boolean isFocusMasterChangeToSlave = isMaster(resumedActivity) && isSlave(next);
        if (isFocusSlaveChangeToMaster || isFocusMasterChangeToSlave) {
            VSlog.i(this.TAG, "shouldSkipPausing: skipped, isFocusSlaveChangeToMaster:" + isFocusSlaveChangeToMaster + ", isFocusMasterChangeToSlave:" + isFocusMasterChangeToSlave);
            return true;
        }
        ActivityRecord leftAr = getActvityByPosition(resumedActivity, 1);
        ActivityRecord topAr = resumedActivity.getTask().topRunningActivity(true);
        boolean leftIsPaused = leftAr != null && leftAr.isState(ActivityRecord.State.PAUSED);
        boolean rightIsPausedOrFinishing = topAr != null && topAr == resumedActivity && (topAr.isState(ActivityRecord.State.PAUSED) || topAr.isState(ActivityRecord.State.FINISHING));
        if (!isSlave(resumedActivity) || !leftIsPaused || !rightIsPausedOrFinishing) {
            return false;
        }
        VSlog.i(this.TAG, "shouldSkipPausing: skipped for outofstack");
        return true;
    }

    public void setPrevActivityToPauseForMultiLands(ActivityRecord top) {
        ActivityRecord prevActivity = getActvityByPosition(top, getBoundsPosition(top, top.getRequestedOverrideBounds()), 1);
        if (prevActivity == null || prevActivity.finishing || top.finishing) {
            return;
        }
        VSlog.i(this.TAG, "setPrevActivityToPauseForMultiLands prevActivity " + prevActivity);
        setMultiLandsWindowToPause(prevActivity);
    }

    public void reportWindowOpacityForMultilands(WindowState state, boolean isFromAppReport) {
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                if (state.mActivityRecord != null && state.mActivityRecord.inVivoMagicWindowingMode()) {
                    if (!state.mActivityRecord.occludesParent()) {
                        Rect parentFrame = state.getParentFrame();
                        Rect frame = state.getFrame();
                        if (parentFrame.width() != frame.width() || parentFrame.height() < frame.height() * TRANS_WINDOW_THRESHOLD) {
                            VSlog.i(this.TAG, "reportWindowOpacityForMultilands state " + state);
                            state.mActivityRecord.mIsWindowOpacity = false;
                        }
                    }
                    if (isFromAppReport) {
                        state.mActivityRecord.mIsWindowOpacity = true;
                        finishForWindowOpacityInMultilands(state.mActivityRecord);
                    }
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

    private void finishForWindowOpacityInMultilands(ActivityRecord activityRecord) {
        ActivityRecord topAr = getTopActivity();
        ActivityRecord slaveNext = getActvityByPosition(activityRecord, 2, 1);
        VSlog.i(this.TAG, "finishForWindowOpacityInMultilands activityRecord " + activityRecord + ", slaveNext " + slaveNext + ", topAr " + topAr + ", mIsWindowOpacity" + activityRecord.mIsWindowOpacity + ", slaveNext.finishing " + (slaveNext != null ? Boolean.valueOf(slaveNext.finishing) : "") + ", activityRecord.finishing " + activityRecord.finishing + ", mIsWindowOpacityFinishRightBottom " + activityRecord.mIsWindowOpacityFinishRightBottom + ", isSlave " + isSlave(activityRecord));
        if (slaveNext != null && !slaveNext.finishing && !activityRecord.finishing && topAr == activityRecord && isSlave(activityRecord) && !isAttachedPage(slaveNext) && activityRecord.mIsWindowOpacityFinishRightBottom && activityRecord.mIsWindowOpacity) {
            slaveNext.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT, true);
        }
    }

    public void finishActivityForMultiLandscape(final ActivityRecord finishActivity, String finishReason) {
        ActivityRecord slave2AR;
        if (VivoMultiLandsConstants.FINISH_REASON_CRASH.equals(finishReason) || finishActivity == null) {
            return;
        }
        final Task task = finishActivity.getTask();
        boolean z = false;
        if (task != null) {
            final ActivityRecord topActivity = task.getTopActivity(false, true);
            if (isInFloatingManagerConfig(task) && topActivity == finishActivity) {
                finishAllDragFullActivitiesIfNeed(finishActivity);
                return;
            }
            if ((isInFloatingManagerConfig(task) || task.inVivoMagicWindowingMode()) && finishActivity != topActivity && ((isFullScreenActivity(topActivity) || isMiddle(topActivity)) && getClassName(topActivity).equals(VivoMultiLandsConstants.SS_ARTICLE_MAIN_ACTIVITY) && getClassName(finishActivity).equals(VivoMultiLandsConstants.SS_ARTICLE_MAIN_ACTIVITY) && "app-request".equals(finishReason))) {
                task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda20
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        VivoMultiLandsWindowService.lambda$finishActivityForMultiLandscape$22(finishActivity, topActivity, task, (ActivityRecord) obj);
                    }
                });
                if (task.inVivoMagicWindowingMode() && !isInPadMode()) {
                    this.mModeSwitcher.setTaskWindowingMode(task, 0, true);
                    return;
                }
                return;
            }
        }
        overrideFinishForAnalysisMains(finishActivity);
        String pkgName = getPackageName(finishActivity);
        if ((!isFoldableDevice() || isVirtualDevice()) && !finishActivity.inVivoMagicWindowingMode() && isNormalFullscreenMode(finishActivity.getTask()) && finishActivity.mIsFullScreenVideoInLandscape && isPackageEnableMultiLands(pkgName) && isLandScapeOrientation(task) && finishActivity.isTopRunningActivity()) {
            this.mModeSwitcher.moveAppToMagicWinWhenFinishingFullscreen(finishActivity);
            VSlog.i(this.TAG, "finishActivityForVivoMagicWin, moveToMagic from fullscreen, r=" + finishActivity);
            return;
        }
        if (!finishActivity.inVivoMagicWindowingMode()) {
            return;
        }
        if (isUnAssociation(finishActivity) && !isAttachedPage(finishActivity)) {
            letSameSideNextArBeNextLayer(finishActivity);
        }
        boolean isFullScreen = isFull(finishActivity);
        boolean isRootActivity = (task == null || task.getRootActivity() == null || finishActivity != task.getRootActivity()) ? false : true;
        if (task != null && isFullScreen && !isRootActivity && finishActivity == getTopActivity() && task.getMlTaskBgController() != null) {
            task.getMlTaskBgController().setWallpaperBackgroundVisibility(!isKeyguardLocked());
        }
        Task finishTask = finishActivity.getTask();
        if (isMainPage(finishActivity) && finishTask != null) {
            if (task != null && task.mInRemoveTask) {
                VSlog.d(this.TAG, "finishActivityForMultiLandscape, taskInRemove, t=" + task);
                return;
            }
            if (finishActivity.isTopRunningActivity()) {
                if ("clear-task-all".equals(finishReason) && task != null && task.isClearingToReuseTask()) {
                    return;
                }
                finishTask.moveTaskToBack(finishTask);
                clearTaskForException(finishActivity, "finishActivity", false);
                return;
            }
            removeAttachedActivity(finishTask);
        }
        VSlog.i(this.TAG, "finishActivityForVivoMagicWin, r=" + finishActivity + ", finishReason=" + finishReason + ", isFullScreen=" + isFullScreen + ", isRootActivity=" + isRootActivity);
        ActivityRecord slave2AR2 = getActvityByPosition(finishActivity, 2, 1);
        boolean masterHasManyAcitivies = getActvityByPosition(finishActivity, 1, 1) != null;
        boolean isEmptyInSlave = slave2AR2 == null;
        boolean isMoveToMiddleOrSlave = isEmptyInSlave || !finishActivity.isTopRunningActivity() || (masterHasManyAcitivies && isAttachedPage(slave2AR2));
        VSlog.i(this.TAG, "finishActivityForVivoMagicWin, slave2AR=" + slave2AR2 + ", masterHasMany=" + masterHasManyAcitivies + ", isMoveToMiddleOrSlave=" + isMoveToMiddleOrSlave);
        if (isEmptyInSlave || slave2AR2 == finishActivity) {
            finishActivity.mIsAniRunningBelow = true;
        }
        if (getConfig().isSupportAppTaskSplitScreen(pkgName)) {
            slave2AR = slave2AR2;
        } else if (isSpecTransActivity(finishActivity) && "com.ss.android.article.base.feature.app.schema.AdsAppActivity".equals(getClassName(finishActivity))) {
            slave2AR = slave2AR2;
        } else {
            int boundsPosition = getBoundsPosition(finishActivity, finishActivity.getRequestedOverrideBounds());
            slave2AR = slave2AR2;
            overrideFinishActivityAnimation(boundsPosition, isMoveToMiddleOrSlave, isSpecTransActivity(finishActivity), isEmptyInSlave, this.mIsFinishLeftAndRight, isUnAssociation(finishActivity));
        }
        if (finishActivity.app != null) {
            finishActivity.app.pauseConfigurationDispatch();
        }
        boolean theOnlySlaveOneFinishWhenUnasso = isSlave(finishActivity) && isUnAssociation(finishActivity) && slave2AR == null;
        if (isNormalPage(finishActivity) || theOnlySlaveOneFinishWhenUnasso) {
            if (isMaster(finishActivity) && !VivoMultiLandsConstants.CLEAR_TASK_STACK.equals(finishReason) && !isAttachedPage(finishActivity) && ((!isUnAssociation(finishActivity) || getActvityByPosition(finishActivity, 1, 1) == null) && finishActivity.isTopRunningActivity())) {
                this.mIsFinishLeftAndRight = true;
                this.mMLScene.finishRightAfterFinishingLeft(finishActivity, getAppSupportMode(pkgName));
                if (finishActivity.getTask() != null) {
                    finishActivity.getTask().ensureActivitiesVisible((ActivityRecord) null);
                }
                this.mIsFinishLeftAndRight = false;
            }
            boolean isMeituanMain = isMainPage(finishActivity) && "com.sankuai.meituan".equals(pkgName);
            if (!isMeituanMain && !VivoMultiLandsConstants.KEEP_BOTTOM_ACTIVITY_STATE_WHEN_TOP.contains(getClassName(finishActivity))) {
                z = true;
            }
            boolean needAdjust = z;
            if (needAdjust) {
                adjustWindowPositionForFinish(finishActivity, finishReason);
            }
        }
        if (finishActivity.app != null) {
            finishActivity.app.resumeConfigurationDispatch();
        }
    }

    static /* synthetic */ void lambda$finishActivityForMultiLandscape$22(ActivityRecord finishActivity, ActivityRecord topActivity, Task task, ActivityRecord r) {
        if (r.finishing || r == finishActivity || r == topActivity) {
            return;
        }
        r.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, task.inVivoMagicWindowingMode() ? VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT : VivoMultiLandsConstants.DRAG_FULL_WINDOW_FINISH_EVENT, true);
    }

    public boolean resizeSpecialVideoForMultiLandscape(ActivityRecord record, int[] requestedOri) {
        if (record.inVivoMagicWindowingMode() && getConfig().isSupportAppTaskSplitScreen(getPackageName(record))) {
            if ("com.tencent.mm/.plugin.voip.ui.VideoActivity".equals(record.shortComponentName)) {
                return false;
            }
            if (!this.mWinSplitMng.isMainStack(getPackageName(record), record.getTask()) && isCustomOrientationActivity(record)) {
                VSlog.i(this.TAG, "WeChat applet custom orientation");
                return false;
            }
            VSlog.i(this.TAG, "resizeSpecialVideo, AppTask, return directly");
            return true;
        }
        int requestedOrientation = requestedOri[0];
        if (this.isDelayRequestOrientaion) {
            return true;
        }
        if (!isPackageEnableMultiLands(getPackageName(record)) || record != getTopActivity() || record.isRelaunching()) {
            return false;
        }
        record.mMagicWindowPageType = 1;
        if (isDefaultFullscreenActivity(record)) {
            VSlog.i(this.TAG, "resizeSpecialVideo, defaultFullscreenActivity");
            return false;
        }
        if (isPadDevice() && ActivityInfo.isFixedOrientationPortrait(requestedOrientation) && record.mIsFullScreenVideoInLandscape && this.mUserRotationMode != 1 && this.mDisplayContent.getDisplayRotation().mLastSensorRotation == 0) {
            if (!VivoMultiLandsConstants.SENSOR_CHANGE_REQUEST_ORIENTATION_ACTIVITY.contains(getClassName(record))) {
                record.mIsFullScreenVideoInLandscape = false;
            }
            VSlog.i(this.TAG, "sensor ori is port and exit full video so not resize ,record = " + record);
            return false;
        }
        if (ActivityInfo.isFixedOrientationLandscape(requestedOrientation) && !inDragFullscreenMode(record.getTask())) {
            record.mIsFullScreenVideoInLandscape = true;
            VSlog.d(this.TAG, "resizeSpecialVideoForMultiLandscape set mIsFullScreenVideoInLandscape true, record:" + record);
        } else {
            record.mIsFullScreenVideoInLandscape = false;
            VSlog.d(this.TAG, "resizeSpecialVideoForMultiLandscape set mIsFullScreenVideoInLandscape false, record:" + record);
        }
        if (isBelowFullScreen(record)) {
            VSlog.i(this.TAG, "resizeSpecialVideo, prev is full screen.");
            return false;
        }
        if (isPadDevice() && record.mIsFullScreenVideoInLandscape && record.getDisplayContent() != null && record.getDisplayContent().getDisplayRotation().isSensorRotationToPortraitOfJust()) {
            Slog.i(this.TAG, "resizeSpecialVideoInMagicWindowMode, activity is full and sensor change, record = " + record);
            return false;
        }
        if (isPadDevice() && record.mIsFullScreenVideoInLandscape && isTaskExitDragFullOfJust(record)) {
            Slog.i(this.TAG, "resizeSpecialVideoInMagicWindowMode, task is just exit dragfull: " + record);
            return false;
        }
        boolean isVideoFullPakcage = getConfig().isVideoAutoFullscreen(record.packageName) || VivoMultiLandsConstants.VIDEO_FULLSCREEN_PACKAGENAME.contains(record.packageName);
        VSlog.i(this.TAG, "resizeSpecialVideo, record: " + record + ", requested orientation:" + requestedOrientation + ", isVideoFullPakcage:" + isVideoFullPakcage + ", record in mw: " + record.inVivoMagicWindowingMode());
        if (record.inVivoMagicWindowingMode() && (isFoldableDevice() || isVideoFullPakcage)) {
            int realRotation = mAtms.mRootWindowContainer.getDefaultDisplay().getDisplayRotation().getRotation();
            boolean isFullScreenActivity = isFullScreenActivity(record);
            if (!isFullScreenActivity && realRotation == 3 && requestedOrientation == 0) {
                VSlog.i(this.TAG, "resizeSpecialVideo, reverse landscape.");
                requestedOri[0] = 8;
            }
            resizeActivityInMagicWindowMode(record, requestedOrientation);
            if (record.getTask() != null && isSupportRemoveMlandsAsso(getPackageName(record))) {
                record.getTask().dispatchTaskInfoChangedIfNeeded(true);
            }
        }
        return false;
    }

    private boolean isBelowFullScreen(ActivityRecord record) {
        ActivityRecord prev;
        return (record.getTask() == null || (prev = record.getTask().getActivityBelow(record)) == null || !isFullScreenActivity(prev) || prev.isFinishing()) ? false : true;
    }

    private boolean isTaskExitDragFullOfJust(ActivityRecord activity) {
        return (activity == null || activity.getTask() == null || System.currentTimeMillis() - activity.getTask().mExitDragFullTime >= 1200) ? false : true;
    }

    private void resizeActivityInMagicWindowMode(ActivityRecord record, int requestedOrientation) {
        boolean isInFullScreen = isFull(record);
        boolean isEnterMwOrientation = ActivityInfo.isFixedOrientationLandscape(requestedOrientation);
        boolean isExitMwOrientation = ActivityInfo.isFixedOrientationPortrait(requestedOrientation) || -1 == requestedOrientation;
        Rect taskFull = getBounds(record, 5);
        VSlog.i(this.TAG, "resizeActivityInMagicWindowMode, record:" + record + ", requestedOrientation:" + requestedOrientation + ", lastBound:" + record.mLastBound + ", lastPos=" + record.mLastPosInMultiLands + ", fullbounds:" + taskFull + ", bounds: " + record.getBounds());
        boolean enterFullScreenScene = !isInFullScreen && isEnterMwOrientation;
        boolean exitFullScreenScene = isInFullScreen && isExitMwOrientation;
        if (!enterFullScreenScene && !exitFullScreenScene) {
            VSlog.w(this.TAG, "resizeActivityInMagicWindowMode, not suitable scene.");
            return;
        }
        if (enterFullScreenScene) {
            if (record.mTransitionController.inPlayingTransition(record) && !record.mTransitionController.mValidateActivityCompat.contains(record)) {
                record.mTransitionController.mValidateActivityCompat.add(record);
            }
            sendMessageForSetMultiWinCameraProp(false);
            setWindowBoundsLocked(record, taskFull);
            record.getMergedOverrideConfiguration().orientation = 2;
            updateMultiLandscapeUI(record, false);
            this.mHandler.removeMessages(10);
            Message msg = this.mHandler.obtainMessage(10);
            msg.obj = record;
            this.mHandler.sendMessageDelayed(msg, 50L);
        } else if (exitFullScreenScene) {
            sendMessageForSetMultiWinCameraProp(true);
            checkLastPosition(record);
            if (getActvityByPosition(record, 1, 0) == null && (getActvityByPosition(record, 2, 0) != null || record.mLastPosInMultiLands == 2)) {
                moveWindow(getActvityByPosition(record, 3, 0), 1);
            }
            setWindowBoundsLocked(record, getBounds(record, record.mLastPosInMultiLands));
            record.getMergedOverrideConfiguration().orientation = 1;
            updateStackVisibility(record, true);
            startAttachedPageIfNeed(record, false);
            if (checkPosition(record, 3)) {
                updateMultiLandscapeUI(record, false, false);
            } else if (isSupportMainAttachedMode(getPackageName(record))) {
                updateMultiLandscapeUI(record, false);
            }
        }
        record.ensureActivityConfiguration();
    }

    private void checkLastPosition(final ActivityRecord record) {
        boolean z = true;
        if (record.mLastPosInMultiLands != 1 && record.mLastPosInMultiLands != 2 && record.mLastPosInMultiLands != 3) {
            z = false;
        }
        boolean isSplitBounds = z;
        if (!isSplitBounds) {
            record.mLastPosInMultiLands = 3;
            record.getTask().forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda17
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$checkLastPosition$23(record, (ActivityRecord) obj);
                }
            });
            VSlog.i(this.TAG, "resizeActivityInMagicWindowMode checkLastPosition, lastpos=" + record.mLastPosInMultiLands);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkLastPosition$23(ActivityRecord record, ActivityRecord r) {
        if (isCanToDoubleWindow(r, record)) {
            record.mLastPosInMultiLands = 2;
        }
    }

    public void changeOrientationForMultiWin(Task task, Configuration inOutConfig, float density) {
        Rect mRect = inOutConfig.windowConfiguration.getBounds();
        if (mRect.width() == 0 || mRect.height() == 0) {
            return;
        }
        inOutConfig.screenWidthDp = (int) (mRect.width() / density);
        inOutConfig.screenHeightDp = (int) (mRect.height() / density);
        Rect appBounds = new Rect(mRect);
        if (mRect.left == 0 && this.mNavHeightOnLeft != 0 && this.mDisplayContent.getDisplayPolicy().getNavBarPosition() == 1) {
            appBounds.left += this.mNavHeightOnLeft;
        }
        inOutConfig.windowConfiguration.setAppBounds(appBounds);
        VSlog.i(this.TAG, "changeOrientationForMultiWin, : " + inOutConfig);
        if (isInVivoDoubleWindow(task) && !isSupportAppTaskSplitScreen()) {
            inOutConfig.smallestScreenWidthDp = inOutConfig.screenHeightDp > inOutConfig.screenWidthDp ? inOutConfig.screenWidthDp : inOutConfig.screenHeightDp;
            inOutConfig.orientation = 1;
        } else {
            if (inOutConfig.screenWidthDp > inOutConfig.screenHeightDp) {
                inOutConfig.smallestScreenWidthDp = inOutConfig.screenHeightDp;
                if (isVirtualDevice() && !isFullScreenBounds(task, mRect)) {
                    inOutConfig.orientation = 1;
                    return;
                } else {
                    inOutConfig.orientation = 2;
                    return;
                }
            }
            inOutConfig.smallestScreenWidthDp = inOutConfig.screenWidthDp;
            inOutConfig.orientation = 1;
        }
    }

    public int getOrientationForMultiLandscape(ActivityRecord ar, int defaultValue) {
        if (isPadDevice() && VivoMultiLandsConstants.WECHAT_FACE_FLASH_UI_ACTIVITY.equals(getClassName(ar))) {
            VSlog.d(this.TAG, "face ui need to keep origin ori, ar = " + ar);
            return defaultValue;
        }
        if (!VivoMwUtils.isInSuitableScene(true)) {
            VSlog.w(this.TAG, "it is in PC mode or mmi test!");
            return defaultValue;
        }
        if (ar != null && isPackageEnableMultiLands(getRealPkgName(ar)) && shouldOverrideOrientation(ar)) {
            return checkMagicOrientationInner(getRealPkgName(ar), ar.getOverrideOrientation(), ar.inVivoMagicWindowingMode(), ar);
        }
        return defaultValue;
    }

    private boolean shouldOverrideOrientation(ActivityRecord ar) {
        if (isFoldableDevice()) {
            if (VivoMultiLandsConstants.KEEP_ORIGIN_ORI_ACTIVITIES.contains(getClassName(ar)) && ar.getDisplayContent() != null && ar.getDisplayContent().getDisplayPolicy().getRefreshRatePolicy().isAppUsingCamer(ar.packageName)) {
                VSlog.i(this.TAG, "not override orientation for app is using camera ar = " + ar);
                return false;
            }
            if (keepOrientationForCamera(ar)) {
                return false;
            }
        }
        if (ar.mActivityComponent != null && isPadDevice() && VivoMultiLandsConstants.USE_DEFAULT_ORIENTATION.contains(ar.mActivityComponent.flattenToShortString())) {
            return false;
        }
        if (!ar.mTransitionController.isShellTransitionsEnabled()) {
            return (!ar.getDisplayContent().mClosingApps.contains(ar) && (ar.isVisible() || ar.getDisplayContent().mOpeningApps.contains(ar))) || ar.inVivoMagicWindowingMode();
        }
        Transition transition = ar.mTransitionController.getCollectingTransition();
        boolean solidVisible = transition == null && ar.isVisible();
        boolean arWillVisibleSoon = false;
        if (transition != null) {
            Transition.ChangeInfo change = (Transition.ChangeInfo) transition.mChanges.get(ar);
            int mode = change != null ? change.getTransitMode(ar) : 0;
            boolean forwardMode = mode == 1 || mode == 3;
            boolean backwardMode = mode == 2 || mode == 4;
            arWillVisibleSoon = !ar.isVisible() && ar.isVisibleRequested() && transition.isInTransition(ar) && forwardMode;
            solidVisible = ar.isVisible() && !(transition.isInTransition(ar) && backwardMode);
        }
        return ar.inVivoMagicWindowingMode() || solidVisible || arWillVisibleSoon;
    }

    private boolean keepOrientationForCamera(ActivityRecord ar) {
        if (ar.mActivityComponent == null) {
            return false;
        }
        Rect bounds = ar.getRequestedOverrideBounds();
        Rect fullscreenBounds = getBounds(ar, 5);
        boolean isCheckFullBounds = fullscreenBounds.width() == bounds.height() && fullscreenBounds.height() == bounds.width();
        boolean isFullScreenBounds = isCheckFullBounds || fullscreenBounds.equals(bounds);
        if (isCheckFullBounds && ar.inVivoMagicWindowingMode()) {
            VSlog.i(this.TAG, "keepOrientationForCamera ar " + ar + ", fullscreenBounds " + fullscreenBounds + ", getRequestedOverrideBounds " + bounds);
        }
        boolean notMagicOrMagicFull = !ar.inVivoMagicWindowingMode() || (ar.inVivoMagicWindowingMode() && isFullScreenBounds);
        if (notMagicOrMagicFull) {
            if (this.mCameraNotRotateList == null) {
                this.mCameraNotRotateList = VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLD_CAMERA_NOT_ROTATE);
            }
            for (String activityName : this.mCameraNotRotateList) {
                if (activityName.equals(ar.mActivityComponent.flattenToShortString())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isDefaultLandOrientation(int orientation) {
        return ActivityInfo.isFixedOrientationLandscape(orientation);
    }

    private int checkMagicOrientationInner(String pkgName, int orientation, boolean magicMode, ActivityRecord ar) {
        if (isFoldableDevice() && getFoldMode() == 2) {
            return -3;
        }
        if (!isFull(ar)) {
            ar.mIsFullScreenVideoInLandscape = false;
            VSlog.d(this.TAG, "checkMagicOrientationInner set mIsFullScreenVideoInLandscape false, ar:" + ar);
        }
        if (isCustomOrientationActivity(ar)) {
            VSlog.d(this.TAG, "checkMagicOrientationInner activity is custom orientation : " + ar + " orientation = " + orientation);
            return orientation;
        }
        if (isDefaultLandOrientation(orientation)) {
            if (!isFoldableDevice() || isVirtualDevice()) {
                return -3;
            }
            if (IVivoRatioControllerUtils.FOLDABLE_DEVICE_SUPPORT) {
                for (String app : VivoWmsConfigManager.getInstance().getSupportFunctionList(VivoWmsConfigManager.FUN_FOLDABLE_ROTATION_LIST)) {
                    if (app.equals(pkgName)) {
                        return 2;
                    }
                }
            }
        }
        boolean isLandScape = isLandScapeOrientation(ar.getTask());
        if (isInPadMode() && isLandScape && !magicMode && ar.mIsFullScreenVideoInLandscape) {
            return -3;
        }
        if (isFoldableDevice() && (this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.NOT_ROTATE_LIST, getPackageName(ar)) || ar.mNotRoateForEmbeddingOrMultiLands)) {
            return 1;
        }
        if ((VivoMultiLandsConstants.PERMISSION_ACTIVITY.equals(getClassName(getTopActivity())) || VivoMultiLandsConstants.WECHAT_PERMISSION_ACTIVITY.equals(getClassName(getTopActivity()))) && "com.tencent.mm".equals(getRealPkgName(ar))) {
            Task task = ar.getTask();
            for (int i = 0; i < task.getChildCount(); i++) {
                if (task.getChildAt(i) != null && task.getChildAt(i).asActivityRecord() != null && VivoMultiLandsConstants.WECHAT_CAMERA_ACTIVITY.equals(getClassName(task.getChildAt(i).asActivityRecord()))) {
                    VSlog.i(this.TAG, "Use default orientation if WeChatCameraActivity is not top !");
                    return -3;
                }
            }
        }
        int rotation = getOrientation();
        VSlog.i(this.TAG, "checkMagicRotation, pkgName = " + pkgName + ", orientation = " + orientation + ", magicMode = " + magicMode + ", return :" + rotation);
        return rotation;
    }

    public boolean isLandScapeOrientation(Task task) {
        if (task == null) {
            return false;
        }
        if (getModeSwitcher().getPolicy().isSupportFreeFormContext(task)) {
            return true;
        }
        if (isVirtualDevice()) {
            return isVirtualLand();
        }
        return mWms.mRoot.getConfiguration().orientation == 2;
    }

    private int getOrientation() {
        if (isVirtualDevice()) {
            return (isVirtualDisplaySizeReady() && isVirtualLand()) ? 0 : -3;
        }
        if (this.mUserRotationMode != 1) {
            return 4;
        }
        return (this.mUserRotation == 0 || this.mUserRotation == 2) ? -3 : -1;
    }

    public boolean isFoldDevicePrimaryScreen() {
        return (this.mDisplayContent == null || !this.mDisplayContent.isDefaultDisplay || this.mDisplayContent.isDefaultDisplaySecondScreen()) ? false : true;
    }

    boolean useSyncWhenChangedToFoldedScreen(String pkgName) {
        return "com.achievo.vipshop".equals(pkgName);
    }

    public void updateConfigurationForMultiLandscape(int oldOrientation, Configuration newConfig, IBinder token) {
        if (this.mModeSwitcher == null) {
            return;
        }
        if (!VivoMwUtils.isInSuitableScene(true)) {
            VSlog.w(this.TAG, "it is in PC mode or mmi test !");
            return;
        }
        if (isVirtualDevice()) {
            this.mDividerContext.getResources().updateConfiguration(newConfig, this.mDisplayContent.getDisplayMetrics());
        }
        if (!isVirtualDisplaySizeReady() && newConfig.orientation == 2) {
            VSlog.i(this.TAG, "updateConfiguration no really enter full, old ori:" + oldOrientation + ", new ori:" + newConfig.orientation + ", token:" + token);
        } else {
            int newOrientation = newConfig.orientation;
            VSlog.i(this.TAG, "updateConfiguration, old ori:" + oldOrientation + ", new ori:" + newOrientation + ", token:" + token);
        }
    }

    public void overrideIntentFlagForMultiLandscape(ActivityRecord next, ActivityRecord source, ActivityOptions options) {
        Set<String> categories;
        ActivityRecord focus = getTopActivity();
        VSlog.i(this.TAG, "overrideIntentFlag, next:" + next + ", focus: " + focus + ", source: " + source + ", getWindowingMode: " + (focus != null ? Integer.valueOf(focus.getWindowingMode()) : " null ") + ", options:" + options);
        if (isJDFultterActivity(next) && !isUnAssociation(focus)) {
            finishMagicWindow(focus, false);
        }
        if (focus == null || next == null) {
            VSlog.e(this.TAG, "overrideIntentFlag, focus or next is null!");
            return;
        }
        if (isOtherMultiWinOptions(options, next, focus)) {
            VSlog.e(this.TAG, "overrideIntentFlag, next is other win modes!");
            return;
        }
        if (focus.isActivityTypeHome() && next.intent != null && (categories = next.intent.getCategories()) != null && categories.contains("android.intent.category.LAUNCHER")) {
            next.setIsStartFromLauncher(true);
        }
        if (focus.inVivoMagicWindowingMode()) {
            this.mMLScene.addNewTaskFlag(focus, next);
            ActivityRecord ar = getActvityByPosition(focus, 2, 0);
            if (isMaster(focus) && ar != null) {
                ar.mMagicWindowPageType = 1;
            }
            if (VivoMultiLandsConstants.NORMAL_ACTIVITIES.contains(getClassName(next))) {
                next.mMagicWindowPageType = 1;
            }
            if (isDefaultFullscreenActivity(next)) {
                next.mMagicWindowPageType = 1;
            }
        } else if (isFoldableDevice() && VivoMultiLandsConstants.NORMAL_ACTIVITIES.contains(getClassName(next))) {
            next.mMagicWindowPageType = 1;
        }
        if (focus.isActivityTypeHome() && isPackageEnableMultiLands(getPackageName(next)) && (!isFoldableDevice() || isVirtualDevice())) {
            setOpenAppAnimation();
        }
        if (isDefaultLandOrientation(next.info.screenOrientation)) {
            next.mIsFullScreenVideoInLandscape = true;
            VSlog.d(this.TAG, "overrideIntentFlagForMultiLandscape set mIsFullScreenVideoInLandscape true, next:" + next);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:105:0x028a  */
    /* JADX WARN: Removed duplicated region for block: B:121:0x02d0  */
    /* JADX WARN: Removed duplicated region for block: B:134:0x0337  */
    /* JADX WARN: Removed duplicated region for block: B:144:0x035b  */
    /* JADX WARN: Removed duplicated region for block: B:155:0x038c  */
    /* JADX WARN: Removed duplicated region for block: B:162:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void overrideIntentForMultiLandscape(com.android.server.wm.ActivityRecord r21, com.android.server.wm.ActivityRecord r22, com.android.server.wm.ActivityRecord r23, boolean r24, android.app.ActivityOptions r25) {
        /*
            Method dump skipped, instructions count: 917
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoMultiLandsWindowService.overrideIntentForMultiLandscape(com.android.server.wm.ActivityRecord, com.android.server.wm.ActivityRecord, com.android.server.wm.ActivityRecord, boolean, android.app.ActivityOptions):void");
    }

    public boolean overrideArgsForMultiLandsWin(String packageName, String[] args, String hostingType) {
        float scaleRatio;
        if (packageName == null || !VivoMwUtils.isInSuitableScene(true)) {
            return false;
        }
        if (args == null || args.length < 5) {
            VSlog.w(this.TAG, "overrideArgsForMultiLandsWin args is not valid");
            return false;
        }
        if (!isPackageEnableMultiLands(packageName)) {
            return false;
        }
        TaskDisplayArea taskDisplayArea = this.mDisplayContent.getDefaultTaskDisplayArea();
        Task focusStack = null;
        if (taskDisplayArea != null) {
            focusStack = taskDisplayArea.getTopRootTask();
        }
        ActivityRecord focusActivity = focusStack != null ? focusStack.getRootActivity() : null;
        boolean normalStartProcess = true;
        if (focusActivity != null) {
            String focusPk = getPackageName(focusActivity);
            boolean startSpecialWeChatProcess = "com.tencent.mm".equals(packageName) && "com.bbk.launcher2".equals(focusPk);
            boolean isPreStartApp = PolicyConstants.PRE_START_DOWN.equals(hostingType) || PolicyConstants.PRE_START_UP.equals(hostingType);
            VSlog.w(this.TAG, "overrideArgs, focusPk:" + focusPk + " packageName:" + packageName + " startSpecialWeChatProcess " + startSpecialWeChatProcess + " hostingType " + hostingType);
            if ("com.android.bankabc".equals(packageName)) {
                return false;
            }
            if (!packageName.equals(focusPk) && !startSpecialWeChatProcess && !isPreStartApp) {
                VSlog.w(this.TAG, "overrideArgs, packageName:" + focusPk);
                normalStartProcess = false;
            }
        }
        boolean isFreeformMode = focusStack != null && focusStack.inVivoFreeformWindowingMode();
        boolean supportMainAttached = isFoldableDevice() && this.mFoldMode == 1 && isSupportMainAttachedMode(packageName) && !getConfig().isSupportAppTaskSplitScreen(packageName) && !isFreeformMode;
        boolean isMagicMode = (supportMainAttached || (focusStack != null && focusStack.inVivoMagicWindowingMode())) && normalStartProcess;
        VSlog.w(this.TAG, "overrideArgs, packageName:" + packageName + ", supportMainAttached =" + supportMainAttached + ", isMagicMode= " + isMagicMode + ", focusStack = " + focusStack);
        args[0] = String.valueOf(true);
        int targetPosition = (!VivoMultiLandsConstants.ARGS_NEED_MIDDLE_BOUNDS.contains(packageName) && supportMainAttached) ? 1 : 3;
        Rect bound = new Rect();
        float scaleRatio2 = 1.0f;
        if (focusStack != null) {
            if (!this.mConfig.isScaled(packageName)) {
                scaleRatio = 1.0f;
            } else {
                float scaleRatio3 = VivoMultiLandsBoundsProvider.getScaleRatioDefault(focusStack, this);
                scaleRatio = scaleRatio3;
            }
            bound = VivoMultiLandsBoundsProvider.getBoundsDefault(focusStack, this, targetPosition, scaleRatio);
            scaleRatio2 = scaleRatio;
        }
        VSlog.w(this.TAG, "overrideArgs, packageName:" + packageName + ", bound = " + bound);
        args[1] = String.valueOf(String.valueOf(bound.width()));
        args[2] = String.valueOf(String.valueOf(bound.height()));
        if (isMagicMode) {
            args[3] = String.valueOf(86);
        } else {
            args[3] = String.valueOf(0);
        }
        args[4] = String.valueOf(this.mConfig.isDraggable(packageName));
        args[5] = String.valueOf((focusStack == null || focusStack.getDisplayId() < 0) ? 0 : focusStack.getDisplayId());
        args[6] = String.valueOf(scaleRatio2);
        return true;
    }

    public boolean checkTaskIntentForMultiLandscape(Task targetTask, ActivityRecord targetTaskTop, ActivityRecord startActivity) {
        VSlog.i(this.TAG, "checkTaskIntent");
        if (targetTaskTop == null || startActivity == null) {
            VSlog.i(this.TAG, "checkTaskIntent, topActivity or startActivity is null");
            return false;
        }
        if (!isAppSupportMagicWin(getPackageName(targetTaskTop))) {
            VSlog.i(this.TAG, "isAppSupportMagicWin false");
            return false;
        }
        if (targetTask.inVivoMagicWindowingMode()) {
            return false;
        }
        VSlog.i(this.TAG, "isNotInMagicWindowingMode");
        return false;
    }

    public void dumpMgcForMultiLandscape(PrintWriter pw, String mgs) {
        if (VivoMultiLandsConstants.DUMP_TOP_APP_CONFIGS_ARGS.equals(mgs)) {
            String topPackage = getPackageName(getTopActivity());
            getConfig().dump(pw, topPackage);
        } else {
            getConfig().dump(pw, mgs);
        }
    }

    public boolean isStartAbortedForMultilands(ActivityRecord focus, ActivityRecord next, boolean newTask) {
        Task focusTask = getFocusedTopTask();
        if (focusTask != null && focusTask.inVivoMagicWindowingMode() && newTask) {
            TextUtils.equals(getPackageName(next), getRealPkgName(focusTask.getTopMostActivity()));
        }
        if ("com.tencent.mm".equals(getPackageName(next)) && isAttachedPage(next) && Binder.getCallingUid() != 1000) {
            VSlog.d(this.TAG, "isStartAbortedForMultilands, abort by multiLands, callinguid=" + Binder.getCallingUid());
            return true;
        }
        ActivityRecord masterNext = getActvityByPosition(focus, 1, 1);
        if (focus == null || !focus.inVivoMagicWindowingMode() || masterNext != null) {
            return false;
        }
        if (isAttachedPage(next) && newTask) {
            return true;
        }
        return isMaster(focus) && focus.isRelaunching() && "com.kwai.videoeditor.ksad.SdkSplashActivity".equals(getClassName(next));
    }

    public boolean isFinishCancelForMultiLands(ActivityRecord finishActivity) {
        ActivityRecord masterNext = getActvityByPosition(finishActivity, 1, 1);
        if (!isFoldableDevice() || masterNext != null || !finishActivity.inVivoMagicWindowingMode() || !isMaster(finishActivity) || !finishActivity.isRelaunching()) {
            return false;
        }
        VSlog.i(this.TAG, "isFinishCancelForMultiLands finishActivity " + finishActivity);
        return true;
    }

    public void transformFrameForMultiLandscape(int left, int top, Point outPoint, Point tmpPoint, WindowState ws) {
        boolean needScale = false;
        outPoint.offset((int) ((-tmpPoint.x) * ws.mMwUsedScaleFactor), (int) ((-tmpPoint.y) * ws.mMwUsedScaleFactor));
        IVivoMultiLandsBoundsProvider boundsProvider = ws.getTask() != null ? ws.getTask().getMultiLandsBoundsProvider() : null;
        if (boundsProvider != null) {
            boolean normalSlaveWin = false;
            Rect normalMiddleBounds = boundsProvider.getBoundsSpecScaled(3, 0);
            boolean normalMiddleWin = normalMiddleBounds.left == left && normalMiddleBounds.top == top;
            Rect normalSlaveBounds = boundsProvider.getBoundsSpecScaled(2, 0);
            if (normalSlaveBounds.left == left && normalSlaveBounds.top == top) {
                normalSlaveWin = true;
            }
            if (!normalMiddleWin && !normalSlaveWin) {
                needScale = true;
            }
        }
        if (needScale) {
            outPoint.x = (int) (outPoint.x * ws.mMwUsedScaleFactor);
            outPoint.y = (int) (outPoint.y * ws.mMwUsedScaleFactor);
        }
    }

    public boolean useWinBoundsForMultiLandscape(ActivityRecord record, Rect bounds) {
        return record != null && bounds != null && getAppSupportMode(getRealPkgName(record)) == 2 && getBoundsPosition(record, bounds) == 3;
    }

    public boolean isChangingMoveAnimSpecForMultiLands(int fromX, int toX, WindowState win) {
        if (getBoundsPosition(win, win.getBounds()) == 5) {
            return false;
        }
        if (win.mActivityRecord != null && win.mActivityRecord.mIsFullScreenVideoInLandscape) {
            return false;
        }
        getPackageName(win.mActivityRecord);
        int midLeft = getBounds(win.mActivityRecord, 3).left;
        int primaryLeft = getBounds(win.mActivityRecord, 1).left;
        int secondaryLeft = getBounds(win.mActivityRecord, 2).left;
        return midLeft - primaryLeft == fromX - toX || secondaryLeft - primaryLeft == fromX - toX;
    }

    public void setCornerRadiusForMultiLandscape(WindowState ws, SurfaceControl sc, Rect rect) {
        Task task = ws.getTask();
        if (task == null) {
            return;
        }
        WindowManager.LayoutParams attrs = ws.getAttrs();
        if (getConfig().isSupportAppTaskSplitScreen(attrs.packageName)) {
            return;
        }
        if (ws.isChildWindow() && attrs.getTitle().toString().contains("PopupWindow")) {
            return;
        }
        if (!ws.inVivoMagicWindowingMode()) {
            if (ws.mMwIsCornerCropSet) {
                ws.getPendingTransaction().setWindowCrop(sc, CLIP_RECT_FOR_CLEAR);
                if (supportCornerRadius()) {
                    ws.getPendingTransaction().setCornerRadius(sc, 0.0f);
                }
                ws.mMwIsCornerCropSet = false;
                return;
            }
            return;
        }
        if (ws.getBounds().equals(task.getBounds())) {
            ws.getPendingTransaction().setWindowCrop(sc, CLIP_RECT_FOR_CLEAR);
            if (supportCornerRadius()) {
                ws.getPendingTransaction().setCornerRadius(sc, 0.0f);
                return;
            }
            return;
        }
        ws.getPendingTransaction().setWindowCrop(sc, rect);
        if (supportCornerRadius()) {
            ws.getPendingTransaction().setCornerRadius(sc, getConfig().getCornerRadius());
        }
        ws.mMwIsCornerCropSet = true;
        if (ws.mWinAnimator != null) {
            ws.mWinAnimator.setOpaqueLocked(false);
        }
    }

    private boolean supportCornerRadius() {
        return VivoMultiLandsWindowFeature.IS_VIVO_MULTILANDS_SUPPORT_CORNER_RADIUS;
    }

    public boolean updateVisibilityForMultiLandscape(ActivityRecord top, ActivityRecord current, boolean originalVisible, EnsureActivitiesVisibleHelper visibleHelper) {
        if (current == null || top == null) {
            VSlog.w(this.TAG, "updateVisibility, r or top is null");
            return originalVisible;
        }
        VSlog.i(this.TAG, "updateVisibility, r=" + current + ", top=" + top + ", originalVisible=" + originalVisible + ", isSleeping:" + this.mDisplayContent.isSleeping() + ", isfulltop:" + isFullScreenActivity(top));
        if (VivoMultiLandsConstants.KEEP_BOTTOM_ACTIVITY_STATE_WHEN_TOP.contains(getClassName(top)) && getBoundsPosition(top, top.getRequestedOverrideBounds()) == getBoundsPosition(current, current.getRequestedOverrideBounds())) {
            return originalVisible;
        }
        boolean isKeyguardLocked = isKeyguardLocked();
        if (this.mDisplayContent.isSleeping()) {
            return originalVisible;
        }
        String topPackageName = getRealPkgName(top);
        String rPackageName = getRealPkgName(current);
        if (rPackageName == null || topPackageName == null) {
            VSlog.w(this.TAG, "updateVisibility, rPackageName or topPackageName is null");
            return originalVisible;
        }
        if (getAppSupportMode(rPackageName) <= 0) {
            return originalVisible;
        }
        if (isKeyguardLockedAndOccluded() && current != top && !isVirtualDevice()) {
            return false;
        }
        if (isKeyguardLocked && !current.canShowWhenLocked() && !isVirtualDevice()) {
            return false;
        }
        if (visibleHelper.mBehindFullOccludedForMultiLands) {
            VSlog.i(this.TAG, "updateVisibility,  current " + current + " mBehindFullOccludedForMultiLands is true !");
            return false;
        }
        if ((isMiddle(current) || isFullScreenActivity(current)) && current.occludesParent()) {
            VSlog.i(this.TAG, "updateVisibility, current " + current + ", occludesParent " + current.occludesParent());
            visibleHelper.mBehindFullOccludedForMultiLands = true;
            return originalVisible;
        }
        if (isMaster(current)) {
            if (visibleHelper.mBehindMasterOccludedForMultiLands) {
                return false;
            }
            if (current.occludesParent()) {
                visibleHelper.mBehindMasterOccludedForMultiLands = true;
            }
            return true;
        }
        if (isSlave(current)) {
            if (visibleHelper.mBehindSlaveOccludedForMultiLands) {
                return false;
            }
            if (current.occludesParent()) {
                visibleHelper.mBehindSlaveOccludedForMultiLands = true;
            }
            return true;
        }
        return originalVisible;
    }

    public boolean updateVisibilityForDragFull(ActivityRecord top, ActivityRecord current, boolean originalVisible) {
        if (current == null || top == null) {
            VSlog.w(this.TAG, "updateVisibility, r or top is null");
            return originalVisible;
        }
        if (top != current && this.mModeSwitcher.mDragFullSideChanging) {
            VSlog.w(this.TAG, "updateVisibility, changing dragfull side");
            return true;
        }
        return originalVisible;
    }

    boolean clearAnimationForMultiLandscape(final ActivityRecord record, boolean enter, int transit) {
        ActivityRecord ar;
        if (!isMaster(record) || transit != 6) {
            return false;
        }
        VSlog.i(this.TAG, "clearAnimation, record:" + record + ", transit:" + transit + ", enter:" + enter);
        Task task = record.getTask();
        boolean isClearAnimation = !enter;
        if (enter && task != null && (ar = task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda31
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$clearAnimationForMultiLandscape$24(record, (ActivityRecord) obj);
            }
        })) != null) {
            VSlog.i(this.TAG, "clearAnimation, clear, ar:" + ar);
            return true;
        }
        return isClearAnimation;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$clearAnimationForMultiLandscape$24(ActivityRecord record, ActivityRecord r) {
        return !r.mIsExiting && r.isClientVisible() && isMaster(r) && record.getLastLayer() < r.getLastLayer();
    }

    public boolean inVivoMultiLandsForMultiTaskTop(Task task) {
        return task != null && task.getRootTask() != null && task.getRootTask().inVivoMultiTaskWindowingMode() && (task.inVivoMagicWindowingMode() || inDragFullscreenMode(task));
    }

    public boolean inVivoMultiTaskWindowingMode() {
        Task task = getFocusedTopTask();
        return (task == null || task.getRootTask() == null || !task.getRootTask().inVivoMultiTaskWindowingMode()) ? false : true;
    }

    public boolean inDragFullscreenMode(Task task) {
        return inDragFullscreenMode(task, false, false);
    }

    public boolean inDragFullscreenMode(Task task, boolean backingToFull) {
        return inDragFullscreenMode(task, backingToFull, false);
    }

    public boolean inDragFullscreenMode(Task task, boolean backingToFull, boolean exitFromSplit) {
        boolean inFullscreen = true;
        ActivityRecord top = task != null ? task.getTopActivity(false, true) : null;
        if (top == null) {
            return false;
        }
        boolean isPackageEnableReal = this.mIsInited && this.mConfig.isPackageEnable(getRealPkgName(top));
        if (!isPackageEnableReal) {
            return false;
        }
        if ((isFoldedState() && !backingToFull) || !isInMagicWinOrientation(task)) {
            return false;
        }
        if (!isNormalFullscreenMode(task) && !exitFromSplit && !this.mModeSwitcher.getPolicy().inSupportMultiWindowContext(task)) {
            inFullscreen = false;
        }
        if (inFullscreen) {
            return isInFloatingManagerConfig(task);
        }
        return false;
    }

    public String genDragFullscreenKeyByTask(Task task) {
        if (task.realActivity == null) {
            return null;
        }
        return AppFullscreenFloatingConfig.genKey(task.mTaskId, task.realActivity.getPackageName(), task.mUserId, task.getDisplayId());
    }

    public boolean isInFloatingManagerConfig(Task task) {
        String key = genDragFullscreenKeyByTask(task);
        return (TextUtils.isEmpty(key) || this.mConfig.getFloatingManager().getConfig(key) == null) ? false : true;
    }

    public boolean isOverrideConfigForMultiLandscape(Configuration config) {
        if (config == null) {
            return false;
        }
        scheduleUpdateSystemBounds(config);
        Configuration configSmall = new Configuration(config);
        Task focusedTopTask = getFocusedTopTask();
        Rect smallLeftBound = getBounds(focusedTopTask, 1);
        overrideConfigInMagicWinInner(configSmall, smallLeftBound.width(), smallLeftBound.height());
        Configuration configLarger = new Configuration(config);
        if (focusedTopTask != null && focusedTopTask.getMultiLandsBoundsProvider() != null) {
            Rect largerLeftBound = focusedTopTask.getMultiLandsBoundsProvider().getBoundsSpecScaled(1, 1);
            overrideConfigInMagicWinInner(configLarger, largerLeftBound.width(), largerLeftBound.height());
        }
        SparseArray<WindowProcessController> pidMap = mAtms.getMagicPidMap();
        for (int i = pidMap.size() - 1; i >= 0; i--) {
            WindowProcessController app = pidMap.get(pidMap.keyAt(i));
            boolean scaled = getConfig().isScaled(app.mInfo.packageName);
            Configuration cn = scaled ? configLarger : configSmall;
            VSlog.d(this.TAG, "Update process config of " + app.mName + ", scaled: " + scaled + ", to new config " + cn);
            app.onConfigurationChanged(cn);
        }
        boolean isNightMode = getTopActivity() != null ? isNightMode(getTopActivity()) : config.isNightModeActive();
        updateNavBarDimIfNeed(getTopActivity(), isNightMode);
        return true;
    }

    private void updateNavBarDimIfNeed(ActivityRecord top, boolean isNight) {
        if (top == null || top.getTask() == null) {
            return;
        }
        Task topTask = top.getTask();
        if (isFoldableDevice() && top.inVivoMagicWindowingMode() && topTask.getMlTaskBgController() != null) {
            topTask.getMlTaskBgController().updateNavBarDim(isNight, isMiddle(top));
        }
        int navHeight = getNavHeight();
        int navPos = getNavigationBarPos(this.mDisplayID);
        boolean navVisible = isNavigationBarVisible(this.mDisplayID);
        if (topTask.getMlDivider() != null) {
            topTask.getMlDivider().onNavHeightChanged(navHeight, navPos, navVisible);
        }
        Bundle data = new Bundle();
        data.putInt("navHeight", navHeight);
        data.putInt("navPos", navPos);
        data.putBoolean("navVisible", navVisible);
        mWms.notifyMlDividerTaskState(topTask.mTaskId, NotifyMlDividerType.TYPE_NAV_HEIGHT_CHANGED, data);
    }

    private void scheduleUpdateSystemBounds(Configuration config) {
        if (!isFoldableDevice() || config.densityDpi == this.mLastDensityDpi) {
            return;
        }
        VSlog.i(this.TAG, "scheduleUpdateSystemBounds: update system bound size when resolution change mLastDensityDpi=" + this.mLastDensityDpi + ", new config=" + config);
        this.mLastDensityDpi = config.densityDpi;
        this.mConfig.updateSystemBounds();
        Message msg = this.mHandler.obtainMessage(12);
        this.mHandler.removeMessages(12);
        this.mHandler.sendMessage(msg);
    }

    private void overrideConfigInMagicWinInner(Configuration config, int width, int height) {
        float density = config.densityDpi / 160.0f;
        config.orientation = 1;
        int widthDp = (int) (width / density);
        config.screenWidthDp = widthDp;
        config.compatScreenWidthDp = widthDp;
        config.smallestScreenWidthDp = widthDp;
        config.compatSmallestScreenWidthDp = widthDp;
        int heightDp = (int) (height / density);
        config.screenHeightDp = heightDp;
        config.compatScreenHeightDp = heightDp;
        config.screenLayout = Configuration.reduceScreenLayout(Configuration.resetScreenLayout(config.screenLayout), config.screenHeightDp, config.screenWidthDp);
        config.windowConfiguration.setWindowingMode(86);
        config.windowConfiguration.setBounds(new Rect(0, 0, width, height));
        config.windowConfiguration.setAppBounds(new Rect(0, 0, width, height));
        VSlog.d(this.TAG, "overrideConfigInMagicWinInner config:" + config);
    }

    public boolean clearTaskForMultiLandscape(ActivityRecord newR, ActivityRecord boundaryActivity, int launchMode, ActivityRecord currentActivity) {
        VSlog.i(this.TAG, "clearTaskForMultiLandscape, currentActivity: " + currentActivity + ", boundaryActivity:" + boundaryActivity);
        if (boundaryActivity == null || currentActivity == null) {
            return false;
        }
        if (isMainPage(currentActivity)) {
            boundaryActivity.mIsSingleTaskArMoveToFront = true;
            return true;
        }
        if (isSpecialBackPkg(currentActivity)) {
            return false;
        }
        boolean isClear = false;
        if ((67108864 & launchMode) != 0 || newR.launchMode == 2) {
            isClear = true;
        }
        if (!getConfig().isSupportAppTaskSplitScreen(getPackageName(currentActivity))) {
            boolean olderThanBoundary = currentActivity.createTime < boundaryActivity.createTime;
            if (isClear && !isMainPage(boundaryActivity) && (isHomeActivity(currentActivity) || olderThanBoundary)) {
                boundaryActivity.mIsSingleTaskArMoveToFront = true;
                VSlog.i(this.TAG, "clearTaskForMultiLandscape, current: " + currentActivity + ", will not be cleared");
                return true;
            }
            if (currentActivity.isState(ActivityRecord.State.RESUMED) && currentActivity != currentActivity.getTask().getResumedActivity()) {
                currentActivity.setState(ActivityRecord.State.PAUSED, VivoMultiLandsConstants.CLEAR_TASK_STACK);
            }
            return false;
        }
        boolean isClearTaskForAppTaskSplit = clearTaskForAppTaskSplit(boundaryActivity, launchMode, currentActivity);
        if (isClearTaskForAppTaskSplit) {
            boundaryActivity.mIsSingleTaskArMoveToFront = true;
        }
        return isClearTaskForAppTaskSplit;
    }

    public void moveSingleTaskToFrontForMultiLands(ActivityRecord singleTaskActivity) {
        if (!singleTaskActivity.mIsSingleTaskArMoveToFront) {
            return;
        }
        VSlog.i(this.TAG, "moveSingleTaskToFrontForMultiLands singleTaskActivity" + singleTaskActivity + ", State " + singleTaskActivity.getState());
        if (singleTaskActivity.isState(ActivityRecord.State.STOPPED)) {
            singleTaskActivity.getTask().moveActivityToFront(singleTaskActivity);
        }
        singleTaskActivity.mIsSingleTaskArMoveToFront = false;
    }

    public void changeTaskDragFullSideIfNeed(Task task, ActivityRecord boundaryActivity) {
        if (TextUtils.isEmpty(genDragFullscreenKeyByTask(task))) {
            return;
        }
        boolean resetDragFullSide = false;
        int i = task.mChildren.size() - 1;
        while (true) {
            if (i >= 0 && task.mChildren.get(i) != boundaryActivity) {
                ActivityRecord r = task.mChildren.get(i) instanceof ActivityRecord ? (ActivityRecord) task.mChildren.get(i) : null;
                if (r == null || r.mLPosition == boundaryActivity.mLPosition) {
                    i--;
                } else {
                    resetDragFullSide = true;
                    break;
                }
            } else {
                break;
            }
        }
        if (!resetDragFullSide) {
            return;
        }
        String key = genDragFullscreenKeyByTask(task);
        AppFullscreenFloatingConfig config = this.mConfig.getFloatingManager().getConfig(key);
        this.mModeSwitcher.changeTaskDragFullSide(task, !config.isPrimaryMax, config);
        if (task.getMlDivider() != null) {
            task.getMlDivider().updateDividerVisible(true, key);
        }
    }

    private boolean clearTaskForAppTaskSplit(ActivityRecord boundaryActivity, int launchMode, ActivityRecord currentActivity) {
        if (isMainPage(currentActivity) || isAttachedPage(currentActivity)) {
            VSlog.i(this.TAG, "clearTaskForAppTaskSplit, isMainPage:" + isMainPage(currentActivity) + ", attached:" + isAttachedPage(currentActivity));
            return true;
        }
        ArrayList<ActivityRecord> tempActivityList = getAllActivities(currentActivity.getTask());
        for (int index = 0; index < tempActivityList.size(); index++) {
            ActivityRecord record = tempActivityList.get(index);
            VSlog.i(this.TAG, "clearTaskForAppTaskSplit, loop one: record = " + record);
            if (record != null && record != currentActivity) {
                if (record == boundaryActivity || isAttachedPage(record)) {
                    VSlog.i(this.TAG, "clearTaskForAppTaskSplit, loop one: boundard or attached.");
                    break;
                }
                if (!isMainPage(record)) {
                    record.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT, true);
                }
            }
        }
        int count = 0;
        for (int index2 = 0; index2 < tempActivityList.size(); index2++) {
            ActivityRecord record2 = tempActivityList.get(index2);
            if (record2 != null && isAttachedPage(record2)) {
                count++;
                VSlog.i(this.TAG, "clearTaskForAppTaskSplit, loop two: record = " + record2 + ", count: " + count);
                if (count > 1) {
                    record2.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT, true);
                }
            }
        }
        return false;
    }

    public boolean needStartingWindowForTransferToAttachPage(ActivityRecord ar, boolean windowIsTranslucent) {
        if (!windowIsTranslucent || ar.getTask() == null || !isSupportMainAttachedMode(ar.packageName) || !isSlave(ar) || !ar.inVivoMagicWindowingMode() || !isAttachedPage(ar) || !isMainPage(getActvityByPosition(ar, 1, 0))) {
            return false;
        }
        ActivityRecord mainWhoHasStarting = ar.getTask().getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda21
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$needStartingWindowForTransferToAttachPage$25((ActivityRecord) obj);
            }
        });
        if (mainWhoHasStarting != null) {
            VSlog.d(this.TAG, "needStartingWindowForTransferToAttachPage, find, a0=" + ar + ", main=" + mainWhoHasStarting + ", mainNeed=" + mainWhoHasStarting.mNeedReplaceSplash);
        }
        if (mainWhoHasStarting == null || !mainWhoHasStarting.mNeedReplaceSplash) {
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$needStartingWindowForTransferToAttachPage$25(ActivityRecord r) {
        return (r == null || !isMainPage(r) || (r.mStartingSurface == null && r.mStartingData == null)) ? false : true;
    }

    public void removeStartingWindowForMultiLandscape(final ActivityRecord activity, boolean firstWindowDrawn) {
        if (activity.getTask() == null || !isSupportMainAttachedMode(activity.packageName) || (!isMaster(activity) && !isSlave(activity))) {
            removeStartingWindow(activity, firstWindowDrawn);
            return;
        }
        if (!isMainPage(activity) && !isAttachedPage(activity) && !isMainPage(getActvityByPosition(activity, 1, 0))) {
            removeStartingWindow(activity, firstWindowDrawn);
            return;
        }
        if (isMainPage(activity)) {
            String pkgName = getPackageName(activity);
            String relateActName = getConfig().getAttachedPage(pkgName);
            ActivityRecord relatedAr = getActivityByNameOnTask(activity, relateActName);
            ActivityRecord slaveAr = getActvityByPosition(activity, 2, 0);
            if ((relatedAr != null && relatedAr.firstWindowDrawn) || (slaveAr != null && slaveAr.firstWindowDrawn)) {
                activity.removeStartingWindow();
                if (relatedAr != null) {
                    relatedAr.removeStartingWindow();
                }
                if (slaveAr != null) {
                    slaveAr.removeStartingWindow();
                }
            }
        }
        if (isAttachedPage(activity) || isSlave(activity)) {
            activity.getTask().forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda38
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$removeStartingWindowForMultiLandscape$26(activity, (ActivityRecord) obj);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$removeStartingWindowForMultiLandscape$26(ActivityRecord activity, ActivityRecord r) {
        if (r != null && isMainPage(r) && r.firstWindowDrawn) {
            if (r.mStartingSurface != null || r.mStartingData != null) {
                r.removeStartingWindow();
            }
            if (activity.mStartingSurface != null || activity.mStartingData != null) {
                activity.removeStartingWindow();
            }
        }
    }

    private void removeStartingWindow(ActivityRecord activity, boolean firstWindowDrawn) {
        if (firstWindowDrawn) {
            activity.removeStartingWindow();
        } else {
            activity.removeStartingWindowAnimation(false);
        }
    }

    public SurfaceControl getMultiLandsAppAnimationLayer(ActivityRecord activity) {
        if (activity.getTask() == null || activity.getTask().getMlTaskBgController() == null) {
            return null;
        }
        return activity.getTask().getMlTaskBgController().getAppAnimationLayer();
    }

    public void notifyRecentsAnimationStatus(boolean start, boolean mIsToHomeOrRecentCard) {
        boolean masterReady;
        boolean slaveReady;
        boolean masterReadyOrTrans;
        boolean slaveReadyOrTrans;
        ActivityRecord topActivity = getTopActivity();
        boolean isLock = isKeyguardLocked();
        VSlog.d(this.TAG, "notifyRecentsAnimationStatus, start: " + start + ", mIsToHomeOrRecentCard: " + mIsToHomeOrRecentCard + ", isKeyGuardLock: " + isLock + ", topActivity= " + topActivity + ", caller=" + Debug.getCallers(5));
        this.mRecentsAnimRunning = start;
        if (topActivity == null || topActivity.getTask() == null) {
            return;
        }
        Task topTask = topActivity.getTask();
        if (!start && topTask.getMlDivider() != null) {
            topTask.getMlDivider().unBlockDividerMotionEvent();
        }
        boolean stillMiddle = true;
        if (!start && mIsToHomeOrRecentCard) {
            if (this.mSnapshotWin != null) {
                this.mSnapshotWin.onCheckTopAppChanged();
            }
            TaskDisplayArea tda = this.mDisplayContent.getDefaultTaskDisplayArea();
            tda.forAllLeafTasks(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda27
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    VivoMultiLandsWindowService.lambda$notifyRecentsAnimationStatus$27((Task) obj);
                }
            }, true);
        }
        if (!topActivity.inVivoMagicWindowingMode() || topTask.getMlTaskBgController() == null) {
            return;
        }
        String packageName = getPackageName(topActivity);
        boolean supportAppTaskSplit = getConfig().isSupportAppTaskSplitScreen(packageName);
        if (supportAppTaskSplit && this.mWinSplitMng.SplitStack == null) {
            topTask.getMlTaskBgController().fillTaskBackground();
            topTask.getMlTaskBgController().changeTaskBackgroundAlphaNoAnimForWx();
        }
        ActivityRecord masterTop = getActvityByPosition(topActivity, 1, 0);
        ActivityRecord slaveTop = getActvityByPosition(topActivity, 2, 0);
        if (masterTop != null && masterTop.isVisible()) {
            masterReady = true;
        } else {
            masterReady = false;
        }
        if (slaveTop != null && slaveTop.isVisible()) {
            slaveReady = true;
        } else {
            slaveReady = false;
        }
        if (start) {
            if (masterReady && slaveReady) {
                stillMiddle = false;
            }
            if (!supportAppTaskSplit) {
                if (!isLock && !isVirtualDevice()) {
                    topTask.getMlTaskBgController().fillTaskBackground();
                    topTask.getMlTaskBgController().changeTaskBackgroundAlpha(stillMiddle, false);
                } else if (isVirtualDevice()) {
                    topTask.getMlTaskBgController().fillTaskBackground();
                }
            }
        } else {
            if (mIsToHomeOrRecentCard) {
                return;
            }
            if (!supportAppTaskSplit && ((!isLock && !isVirtualDevice()) || isVirtualDevice())) {
                topTask.getMlTaskBgController().fillTaskBackground();
            }
            if (isMaster(topActivity) || isSlave(topActivity)) {
                if (masterTop != null && (masterTop.isVisible() || !masterTop.occludesParent())) {
                    masterReadyOrTrans = true;
                } else {
                    masterReadyOrTrans = false;
                }
                if (slaveTop != null && (slaveTop.isVisible() || !slaveTop.occludesParent())) {
                    slaveReadyOrTrans = true;
                } else {
                    slaveReadyOrTrans = false;
                }
                if (masterReadyOrTrans && slaveReadyOrTrans) {
                    stillMiddle = false;
                }
                if (!supportAppTaskSplit) {
                    topTask.getMlTaskBgController().changeTaskBackgroundAlpha(stillMiddle, false);
                }
            } else if (isMiddle(topActivity)) {
                if (!supportAppTaskSplit) {
                    topTask.getMlTaskBgController().changeTaskBackgroundAlpha(true, false);
                }
            } else if (!supportAppTaskSplit) {
                topTask.getMlTaskBgController().changeTaskBackgroundAlpha(false, false);
            }
        }
        if (isLock && !isVirtualDevice()) {
            topTask.getMlTaskBgController().clearTaskBackground();
        }
    }

    static /* synthetic */ void lambda$notifyRecentsAnimationStatus$27(Task task) {
        if (task != null && task.getTopLeafTask() == task && !task.isVisible()) {
            if (task.getMlTaskBgController() != null) {
                task.getMlTaskBgController().clearTaskBackground();
            }
            if (task.getMlDivider() != null) {
                task.getMlDivider().updateTaskVisibility(false);
            }
        }
    }

    public void updateMultiLandsUIForAppDied(ActivityRecord activity) {
        updateMultiLandscapeUI(activity, false);
    }

    public boolean shouldSkipRelaunchForMultiLands(ActivityRecord currentActivity, Configuration lastReportedConfig, int changes) {
        boolean bSkipRelaunch = false;
        if (this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.SKIP_RELAUNCH_ACTIVITIES, currentActivity.shortComponentName)) {
            bSkipRelaunch = true;
            VSlog.i(this.TAG, "SkipRelaunch for login " + currentActivity);
        }
        if (this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.ENTER_EXIT_ML_NO_RELAUNCH_PKGS, currentActivity.packageName) && ((currentActivity.inVivoMagicWindowingMode() && currentActivity.mLastIsReadyToMagicPrimary) || currentActivity.mIsFromMagicToFull)) {
            VSlog.i(this.TAG, "SkipRelaunch " + currentActivity + ",mLastIsReadyToMagicPrimary=" + currentActivity.mLastIsReadyToMagicPrimary + ",mIsFromMagicToFull=" + currentActivity.mIsFromMagicToFull);
            bSkipRelaunch = true;
            currentActivity.mLastIsReadyToMagicPrimary = false;
        }
        if (lastReportedConfig != null) {
            if (!currentActivity.inVivoMagicWindowingMode() && this.mFoldMode != this.mLastFoldMode && lastReportedConfig.windowConfiguration.inVivoMagicWindowingMode() && ((currentActivity.info.configChanges & 2048) == 0 || (currentActivity.info.configChanges & 256) == 0)) {
                VSlog.i(this.TAG, "SkipRelaunch currentActivity " + currentActivity + " for fold state change");
                bSkipRelaunch = true;
            }
            if (currentActivity.inVivoMagicWindowingMode() && this.mFoldMode == this.mLastFoldMode && !this.mModeSwitcher.mOtherModeToMultiLands) {
                int finalChanges = (~currentActivity.info.getRealConfigChanged()) & changes;
                if ((finalChanges & 2048) != 0 && (finalChanges & 1024) == 0 && (finalChanges & 256) == 0) {
                    VSlog.i(this.TAG, "shouldSkipRelaunchForMultiLands finalChanges " + finalChanges);
                    bSkipRelaunch = true;
                }
            }
        }
        if (this.mFoldMode != this.mLastFoldMode && VivoMultiLandsConstants.SKIP_RELAUNCH_FOR_FOLD_STATE_CHANGE.contains(currentActivity.shortComponentName)) {
            if (currentActivity.inVivoMagicWindowingMode() || isNormalFullscreenMode(currentActivity.getTask())) {
                VSlog.i(this.TAG, "shouldSkipRelaunchForMultiLands mFoldMode " + this.mFoldMode + " mLastFoldMode " + this.mLastFoldMode);
                return true;
            }
            return bSkipRelaunch;
        }
        return bSkipRelaunch;
    }

    public void updateMultiLandscapeUI(ActivityRecord topActivity, boolean skipVisibleCheck) {
        updateMultiLandscapeUI(topActivity, skipVisibleCheck, true);
    }

    public void updateMultiLandscapeUI(ActivityRecord topActivity, boolean skipVisibleCheck, boolean isNeedShowDivider) {
        boolean secondaryReady;
        if (topActivity == null || topActivity.getTask() == null) {
            return;
        }
        Task topTask = topActivity.getTask();
        if (topTask.getMlTaskBgController() != null && topTask.getMlDivider() != null) {
            if (!topActivity.isVisible() && !skipVisibleCheck) {
                return;
            }
            int windowingMode = topActivity.getWindowingMode();
            int position = getBoundsPosition(topActivity, topActivity.getRequestedOverrideBounds());
            boolean isLock = isKeyguardLocked();
            if (windowingMode == 86) {
                VSlog.d(this.TAG, "updateMultiLandscapeUI, topActivity=" + topActivity + ", windowingMode: " + windowingMode + ", lastTopActivityWindowingMode: " + this.mLastTopActivityWindowingMode + ", position: " + position + ", lastTopActivityPosition: " + this.mLastTopActivityPosition + ", isVisible: " + topActivity.isVisible() + ", isKeyGuardLock: " + isLock + ", lastTopActivityVisible: " + this.mLastTopActivityVisible);
            }
            int lastTopActivityPosition = this.mLastTopActivityPosition;
            this.mLastTopActivityWindowingMode = windowingMode;
            this.mLastTopActivityPosition = position;
            if (windowingMode == 86) {
                if (position == 2 || position == 1) {
                    ActivityRecord primaryActivity = getActvityByPosition(topActivity, 1, 0);
                    ActivityRecord secondaryActivity = getActvityByPosition(topActivity, 2, 0);
                    ActivityRecord secondaryIncludeFinishing = getActvityByPosition(topActivity, 2, 0, true);
                    boolean primaryReady = primaryActivity != null && primaryActivity.isVisible();
                    boolean secondaryReady2 = secondaryActivity != null && secondaryActivity.isVisible();
                    boolean existSecondaryNonFinishing = (secondaryIncludeFinishing == null || secondaryActivity == secondaryIncludeFinishing || !secondaryIncludeFinishing.finishing) ? false : true;
                    boolean scheduleAttached = position == 1 && secondaryActivity == null && isMainPage(primaryActivity) && getConfig().isSupportMainAttachedMode(getPackageName(primaryActivity));
                    boolean secondaryPendingReady = existSecondaryNonFinishing || scheduleAttached;
                    if (VivoMwUtils.LOG_SWITCH) {
                        secondaryReady = secondaryReady2;
                        VSlog.d(this.TAG, "updateMultiLandscapeUI, primaryActivity=" + primaryActivity + ", secondaryActivity: " + secondaryActivity + ", skipVisibleCheck: " + skipVisibleCheck + ", primaryReady: " + primaryReady + ", secondaryReady: " + secondaryReady + ", secondaryPendingReady: " + secondaryPendingReady);
                    } else {
                        secondaryReady = secondaryReady2;
                    }
                    if (position == 1 && !secondaryReady && !secondaryPendingReady) {
                        boolean withAnim = lastTopActivityPosition == 2 || lastTopActivityPosition == 1;
                        fillBackgroundInner(topTask, true, withAnim);
                        topTask.getMlDivider().updateDividerVisible(false);
                    } else if (primaryReady && (secondaryReady || secondaryPendingReady)) {
                        boolean withAnim2 = (lastTopActivityPosition == 1 || lastTopActivityPosition == 3) && !isSupportMainAttachedMode(getPackageName(topActivity));
                        fillBackgroundInner(topTask, false, withAnim2);
                        if (isNeedShowDivider) {
                            topTask.getMlDivider().updateDividerVisible(true);
                        }
                    } else if (primaryActivity == null && secondaryReady) {
                        topTask.getMlDivider().updateDividerVisible(false);
                        topTask.getMlTaskBgController().changeTaskBackgroundAlpha(true, false);
                    }
                } else if (position == 3) {
                    boolean withAnim3 = lastTopActivityPosition == 2 || lastTopActivityPosition == 1;
                    fillBackgroundInner(topTask, true, withAnim3);
                    topTask.getMlDivider().updateDividerVisible(false);
                } else {
                    boolean withAnim4 = lastTopActivityPosition == 1 || lastTopActivityPosition == 2;
                    boolean isMiddle = position == 5 && !topActivity.occludesParent() && isMiddle(topTask.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda40
                        @Override // java.util.function.Predicate
                        public final boolean test(Object obj) {
                            return ((ActivityRecord) obj).occludesParent();
                        }
                    }, true));
                    fillBackgroundInner(topTask, isMiddle, withAnim4);
                    topTask.getMlDivider().updateDividerVisible(false);
                }
            } else if (!"com.tencent.mm.app.WeChatSplashActivity".equals(getClassName(topActivity)) || !topActivity.isVisible() || !isNormalFullscreenMode(topTask)) {
                if (inDragFullscreenMode(topActivity.getTask())) {
                    topTask.getMlDivider().updateDividerVisible(shouldShowFloatingInDragFull(topActivity), genDragFullscreenKeyByTask(topTask));
                } else {
                    topTask.getMlDivider().updateDividerVisible(false);
                }
            } else {
                fillBackgroundInner(topTask, false, false);
            }
            if (isLock && !isVirtualDevice()) {
                topTask.getMlTaskBgController().clearTaskBackground();
            }
        }
    }

    boolean isLeftToRightLoginActivity(ActivityRecord ar) {
        return VivoMultiLandsConstants.LEFTTORIGHT_LOGIN_SDK_ACTIVITIES.contains(getClassName(ar));
    }

    private boolean isSpecialBackPkg(ActivityRecord ar) {
        return VivoMultiLandsConstants.SPECIAL_BACK_PKGS.contains(getPackageName(ar));
    }

    public boolean isNeedRelaunchActivity(ActivityRecord ar) {
        return VivoMultiLandsConstants.SPECIAL_NEEDRELAUNCH_ACTIVITIES.contains(getClassName(ar));
    }

    boolean isSkipEnterMultiLandsActivity(ActivityRecord ar) {
        return VivoMultiLandsConstants.SKIP_ENTER_MULTILANDS_ACTIVITIES.contains(getClassName(ar));
    }

    public boolean isTaskSupportMultiLands(IBinder token) {
        Task task;
        ActivityRecord topActivity;
        if (token == null || (task = WindowContainer.fromBinder(token).asTask()) == null || (topActivity = task.getTopActivity(false, true)) == null) {
            return false;
        }
        return this.mConfig.isPackageEnable(getPackageName(topActivity));
    }

    public WindowState setTopMLSWindowStateForMultiLandscape(WindowState win) {
        if (win != null && win.inVivoMagicWindowingMode() && isSupportAppTaskSplitScreen()) {
            if (getBoundsPosition(win, win.getBounds()) == 2 || getBoundsPosition(win, win.getBounds()) == 3) {
                return win.getParentWindow() != null ? win.getParentWindow() : win;
            }
            return null;
        }
        return null;
    }

    public boolean changeStatusIconForMultiLandscapeOrNot(WindowState win) {
        if (win != null && win.inVivoMagicWindowingMode() && isSupportAppTaskSplitScreen()) {
            return true;
        }
        return false;
    }

    public void saveFirstKey() {
        VSlog.i(this.TAG, "saveFirstKey");
        Settings.Global.putInt(mContext.getContentResolver(), FIRST_MULTILANDS_KEY, 0);
        this.mFirstMultiLandsWindow = false;
    }

    private void postCreateGuideDialog() {
        if (VivoMwUtils.IS_OVERSEAS || isVirtualDevice()) {
            return;
        }
        this.mHandler.removeMessages(22);
        this.mHandler.sendEmptyMessage(22);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void createDialogForMultiLands() {
        try {
            VSlog.i(this.TAG, "createDialogForMultiLands");
            Intent intent = new Intent();
            Bundle bundle = new Bundle();
            intent.setAction("com.vivo.smartmultiwindow.multiwindow.multi_lands_config");
            bundle.putInt(MULTILANDS_DIALOG_TYPE, 1);
            intent.putExtras(bundle);
            intent.setPackage("com.vivo.smartmultiwindow");
            mContext.startService(intent);
        } catch (Exception e) {
            VSlog.i(this.TAG, "createDialogForMultiLands, error: " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dismissDialogForMultiLands() {
        try {
            VSlog.i(this.TAG, "dismissDialogForMultiLands");
            Intent intent = new Intent();
            Bundle bundle = new Bundle();
            intent.setAction("com.vivo.smartmultiwindow.multiwindow.multi_lands_config");
            bundle.putInt(MULTILANDS_DIALOG_TYPE, 2);
            intent.putExtras(bundle);
            intent.setPackage("com.vivo.smartmultiwindow");
            mContext.startService(intent);
        } catch (Exception e) {
            VSlog.i(this.TAG, "createDialogForMultiLands, error: " + e);
        }
    }

    private void updateGuideDialogForRotationChange(boolean isRotationLand) {
        VSlog.i(this.TAG, "updateGuideDialogForRotationChange, isRotationLand = " + isRotationLand);
        if (!isRotationLand) {
            this.mHandler.removeMessages(21);
            this.mHandler.sendEmptyMessage(21);
        } else {
            postCreateGuideDialog();
        }
    }

    public DisplayContent getDisplayContent() {
        return this.mDisplayContent;
    }

    public int getNavHeight() {
        WindowState navBar;
        WindowState taskBar = this.mDisplayContent.getDisplayPolicy().getTaskBar();
        if (taskBar != null && taskBar.isVisible()) {
            InsetsSource source = this.mDisplayContent.getDisplayPolicy().getTaskBarSource();
            return (source == null ? taskBar.getFrame() : source.getFrame()).height();
        }
        if (this.mDisplayContent.getDisplayPolicy().getNavBarPosition() == 4 && (navBar = this.mDisplayContent.getDisplayPolicy().getNavigationBar()) != null && navBar.isVisible() && navBar.getControllableInsetProvider() != null) {
            InsetsSourceProvider provider = navBar.getControllableInsetProvider();
            InsetsSource source2 = provider.getSource();
            return (source2 == null ? navBar.getFrame() : source2.getFrame()).height();
        }
        return 0;
    }

    public void notifyNavBarInsetsChangedForMultiLands() {
        TaskDisplayArea tda = this.mDisplayContent.getDefaultTaskDisplayArea();
        final boolean isNavChange = (this.mLastNavBarPosition == this.mDisplayContent.getDisplayPolicy().getNavBarPosition() && this.mLastNavHeightOnLeft == getNavHeightOnLeft()) ? false : true;
        final HashMap<ActivityRecord, Integer> tempPositionMap = new HashMap<>();
        if (isNavChange) {
            tda.forAllLeafTasks(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda44
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$notifyNavBarInsetsChangedForMultiLands$29(tempPositionMap, (Task) obj);
                }
            }, true);
            this.mLastNavBarPosition = this.mDisplayContent.getDisplayPolicy().getNavBarPosition();
            initLeftNavHeight();
            this.mLastNavHeightOnLeft = this.mNavHeightOnLeft;
        }
        tda.forAllLeafTasks(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda45
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$notifyNavBarInsetsChangedForMultiLands$30(isNavChange, tempPositionMap, (Task) obj);
            }
        }, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyNavBarInsetsChangedForMultiLands$29(final HashMap tempPositionMap, final Task t) {
        if (t.inVivoMagicWindowingMode()) {
            t.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda32
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$notifyNavBarInsetsChangedForMultiLands$28(tempPositionMap, t, (ActivityRecord) obj);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyNavBarInsetsChangedForMultiLands$28(HashMap tempPositionMap, Task t, ActivityRecord ar) {
        tempPositionMap.put(ar, new Integer(getBoundsPosition(t, ar.getRequestedOverrideBounds())));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyNavBarInsetsChangedForMultiLands$30(boolean isNavChange, HashMap tempPositionMap, Task t) {
        if (t == null || t.getTopActivity(false, true) == null) {
            return;
        }
        ActivityRecord topActivity = t.getTopActivity(false, true);
        updateNavBarDimIfNeed(topActivity, isNightMode(topActivity));
        if (t.inVivoMagicWindowingMode() && isNavChange) {
            this.mModeSwitcher.resizeBoundsForNavPosChange(t, tempPositionMap);
            if (t.getMlDivider() != null) {
                t.getMlDivider().updateDividerVisible(false);
            }
        }
    }

    public void resetTaskResumeActivityForMultiLands(ActivityRecord activityRecord) {
        Task task = activityRecord.getTask();
        if (task != null && isSupportMultiResume(getPackageName(activityRecord))) {
            ActivityRecord topResume = task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda26
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoMultiLandsWindowService.lambda$resetTaskResumeActivityForMultiLands$31((ActivityRecord) obj);
                }
            });
            if (task.getResumedActivity() == null) {
                task.setResumedActivity(topResume, "resetResumeActivityForMultilands");
            }
        }
    }

    static /* synthetic */ boolean lambda$resetTaskResumeActivityForMultiLands$31(ActivityRecord ar) {
        if (ar.isState(ActivityRecord.State.RESUMED)) {
            return true;
        }
        return false;
    }

    public boolean isVirtualDevice() {
        return this.mDisplayID >= 90000;
    }

    public boolean isCarVirtual() {
        return isVirtualDevice() && "vivo_car_screen".equals(this.mDisplayContent.getDisplayInfo().name);
    }

    public boolean isPadVirtual() {
        String name = this.mDisplayContent.getDisplayInfo().name;
        return isVirtualDevice() && name != null && name.startsWith("vivomirrorscreen");
    }

    public boolean isPadDevice() {
        return VivoMwUtils.IS_TABLET;
    }

    public boolean isFoldableDevice() {
        return VivoMwUtils.IS_FOLD_SCREEN_DEVICE && this.mDisplayID == 0;
    }

    public boolean isInPadMode() {
        return isPadDevice() || isVirtualDevice();
    }

    public void clearMultiLandsAttatchActivitysForCastProcess(Task task) {
        ActivityRecord r;
        if (task == null || (r = task.getTopActivity(false, true)) == null || !getConfig().isSupportMainAttachedMode(getRealPkgName(r))) {
            VSlog.e(this.TAG, "will not clearMultiLandsAttatchActivitysForCastProcess for task" + task);
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowManagerService.boostPriorityForLockedSection();
                ArrayList<ActivityRecord> records = getAllActivities(task);
                for (int index = 0; index < records.size(); index++) {
                    ActivityRecord record = records.get(index);
                    if (isAttachedPage(record)) {
                        record.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, VivoMultiLandsConstants.MAGIC_WINDOW_FINISH_EVENT, true);
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public void handleAppDiedLockedForMultiLands(int uid, int pid, String pkg) {
        int userId;
        ArrayList<ActivityRecord> allActivities;
        if (!getConfig().isSupportAppTaskSplitScreen(pkg)) {
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                WindowProcessController processController = mAtms.getProcessController(pid, uid);
                if (processController != null) {
                    userId = processController.mUserId;
                    allActivities = processController.mActivities;
                } else {
                    userId = UserHandle.getUserId(uid);
                    allActivities = getAllActivities(this.mWinSplitMng.getMainActivityStack(pkg, userId));
                }
                removeLoginStatus(getJoinStr(pkg, userId));
                Iterator<ActivityRecord> it = allActivities.iterator();
                while (it.hasNext()) {
                    ActivityRecord ar = it.next();
                    if (isAttachedPage(ar)) {
                        ar.makeFinishingLocked();
                    } else {
                        isMainPage(ar);
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public int getTaskPosition(final String pkg, final int taskId) {
        boolean isInMagicWinOri = (isFoldableDevice() && !isFoldedState()) || (isVirtualDevice() && isVirtualLand()) || (!isVirtualDevice() && mWms.mRoot.getConfiguration().orientation == 2);
        boolean isSupportSplit = getConfig().isSupportAppTaskSplitScreen(pkg) && isInMagicWinOri;
        if (!isSupportSplit) {
            return -1;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                TaskDisplayArea tda = this.mDisplayContent.getDefaultTaskDisplayArea();
                Task found = tda.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda18
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return this.f$0.lambda$getTaskPosition$32(taskId, pkg, (Task) obj);
                    }
                });
                if (found == null) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return -1;
                }
                VSlog.d(this.TAG, "getTaskPosition " + found + " isVisible " + found.isVisible() + " isVisibleRequested " + found.isVisibleRequested());
                if (!found.isVisible() && !found.isVisibleRequested()) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return -1;
                }
                int position = -1;
                if (found.inVivoMagicWindowingMode()) {
                    if (found.getTopMostActivity() != null) {
                        getBoundsPosition(found, found.getTopMostActivity().getRequestedOverrideBounds());
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return 0;
                }
                if (found.inSplitScreenWindowingMode() && isNeedStartByNewTaskActivity(found.getTopActivity(false, true))) {
                    int dockside = mAtms.mVivoSplitScreenManager.getDockSide(found);
                    position = (dockside == 2 || dockside == 1) ? 1 : 2;
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return position;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$getTaskPosition$32(int taskId, String pkg, Task t) {
        String taskPkg = getRealPkgName(t.getTopActivity(false, true));
        return t.isLeafTask() && t.isTaskId(taskId) && pkg.equals(taskPkg);
    }

    void setTaskPosition(String pkg, final int taskId, int targetPosition) {
        Task task = getFocusedTopTask();
        if (task == null || pkg == null) {
            return;
        }
        if (targetPosition == 1) {
            VSlog.i(this.TAG, "setTaskPosition : return for move left on task");
            return;
        }
        boolean isInStackLoced = false;
        if (!task.isLeafTask()) {
            Task found = task.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda25
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((Task) obj).isTaskId(taskId);
                }
            });
            isInStackLoced = found != null;
        } else if (task.isTaskId(taskId)) {
            isInStackLoced = true;
        }
        if (pkg.equals(getRealPkgName(task.getTopActivity(false, true))) && isInStackLoced) {
            VSlog.i(this.TAG, "setTaskPosition function: call resizeStack");
            this.mWinSplitMng.setTaskPosition(pkg, taskId, targetPosition);
        }
    }

    public String getJoinStr(String pkg, int userId) {
        if (pkg == null) {
            return "" + userId;
        }
        return pkg + userId;
    }

    public boolean goTosetTaskPositionOrNot(final int taskId) {
        boolean result = false;
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                TaskDisplayArea tda = this.mDisplayContent.getDefaultTaskDisplayArea();
                Task t = tda.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda19
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoMultiLandsWindowService.lambda$goTosetTaskPositionOrNot$34(taskId, (Task) obj);
                    }
                });
                if (t != null) {
                    if (t.inVivoMagicWindowingMode()) {
                        result = true;
                    } else if (t.inSplitScreenWindowingMode() && isNeedStartByNewTaskActivity(t.getTopActivity(false, true))) {
                        result = true;
                    }
                }
                if (result && inVivoMultiTaskWindowingMode()) {
                    result = false;
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
        return result;
    }

    static /* synthetic */ boolean lambda$goTosetTaskPositionOrNot$34(int taskId, Task task) {
        return task.isLeafTask() && task.isTaskId(taskId);
    }

    public boolean isInMagicWindowMode(final int taskId) {
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                TaskDisplayArea tda = this.mDisplayContent.getDefaultTaskDisplayArea();
                Task t = tda.getTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda36
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoMultiLandsWindowService.lambda$isInMagicWindowMode$35(taskId, (Task) obj);
                    }
                });
                if (t != null) {
                    if (t.inVivoMagicWindowingMode()) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return true;
                    }
                    if (t.inSplitScreenWindowingMode() && isNeedStartByNewTaskActivity(t.getTopActivity(false, true))) {
                        WindowManagerService.resetPriorityAfterLockedSection();
                        return true;
                    }
                }
                WindowManagerService.resetPriorityAfterLockedSection();
                return false;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    static /* synthetic */ boolean lambda$isInMagicWindowMode$35(int taskId, Task task) {
        return task.isLeafTask() && task.isTaskId(taskId);
    }

    private void setLoginStatus(String pkg, int status, int uid) {
        if (sService == null) {
            return;
        }
        VivoMultiLandsConfigManager config = sService.getConfig();
        if (config.isSupportAppTaskSplitScreen(pkg)) {
            config.setLoginStatus(getJoinStr(pkg, UserHandle.getUserId(uid)), status);
        }
    }

    private void removeLoginStatus(String jinStr) {
        if (sService == null) {
            return;
        }
        VivoMultiLandsConfigManager config = sService.getConfig();
        config.removeReportLoginStatus(jinStr);
    }

    private int parseIntParama(String paramsStr, String key) {
        try {
            return new JSONObject(paramsStr).getInt(key);
        } catch (JSONException e) {
            VSlog.e(this.TAG, "parseIntParamas fail ");
            return -1;
        }
    }

    private String getCallingPackageName() {
        String[] packages = mContext.getPackageManager().getPackagesForUid(Binder.getCallingUid());
        if (packages != null && packages.length > 0) {
            return packages[0];
        }
        return "unknown";
    }

    public Bundle invokeSync(String packageName, String method, String params, Bundle objects) {
        VSlog.i(this.TAG, "EasyGo Binder invokeSync, packageName: " + packageName + " method " + method + " params " + params);
        Bundle result = new Bundle();
        if (method == null || packageName == null || !packageName.equals(getCallingPackageName())) {
            return result;
        }
        int uid = Binder.getCallingUid();
        this.uid_global = UserHandle.getUserId(uid);
        long ident = Binder.clearCallingIdentity();
        try {
            if (method.equals(VivoMultiLandsConstants.FUNC_IS_MULTI_LANDS_ENABLE)) {
                result.putBoolean(VivoMultiLandsConstants.BUNDLE_IS_IN_MAGIC_WIN_MODE, VivoMwUtils.ENABLED);
                return result;
            }
            if (method.equals(VivoMultiLandsConstants.FUNC_IS_DEVICE_FOLD)) {
                result.putBoolean(VivoMultiLandsConstants.BUNDLE_IS_IN_MAGIC_WIN_MODE, getFoldMode() == 2);
                return result;
            }
            if (params == null) {
                return result;
            }
            if (method.equals(VivoMultiLandsConstants.FUNC_SET_LOGIN_STATUS)) {
                setLoginStatus(packageName, parseIntParama(params, VivoMultiLandsConstants.LOGIN_STATUS_KEY), uid);
                return result;
            }
            if (method.equals(FUNC_SET_WECHAT_DARKMODE_STATUS)) {
                setWechatDarkModeStatus(packageName, parseIntParama(params, DARK_MODE_STATUS_KEY));
                return result;
            }
            int taskId = parseIntParama(params, VivoMultiLandsConstants.TASK_ID_KEY);
            if (taskId < 0) {
                Binder.restoreCallingIdentity(ident);
                return result;
            }
            if (method.equals(VivoMultiLandsConstants.FUNC_SET_TASK_POS)) {
                if (goTosetTaskPositionOrNot(taskId)) {
                    setTaskPosition(packageName, taskId, parseIntParama(params, VivoMultiLandsConstants.TARGET_POS_KEY));
                } else {
                    VSlog.d(this.TAG, "setTaskPosition task is not multilands.");
                }
            } else if (method.equals(VivoMultiLandsConstants.FUNC_GET_TASK_POS)) {
                int pos = getTaskPosition(packageName, taskId);
                VSlog.d(this.TAG, "getTaskPosition taskId: " + taskId + " pos:" + pos);
                result.putInt(VivoMultiLandsConstants.BUNDLE_GET_POS_INT, pos);
            } else if (method.equals(VivoMultiLandsConstants.FUNC_IS_IN_MAGIC_WIN_MODE)) {
                result.putBoolean(VivoMultiLandsConstants.BUNDLE_IS_IN_MAGIC_WIN_MODE, isInMagicWindowMode(taskId));
            } else {
                VSlog.e(this.TAG, "no such funtion");
            }
            Binder.restoreCallingIdentity(ident);
            return result;
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public boolean shouldShowStatusBar() {
        ActivityRecord topActivity = getTopActivity();
        if (topActivity == null) {
            return false;
        }
        return this.mWinSplitMng.isMainStack(getRealPkgName(topActivity), topActivity.getTask());
    }

    private boolean isWechatStateValid(int state) {
        return state >= 0 && state <= 2;
    }

    public void setWechatDarkModeStatus(String pkg, int status) {
        ContentResolver cr;
        long token = Binder.clearCallingIdentity();
        try {
            try {
                String pkg2 = pkg.contains("com.tencent.mm") ? "com.tencent.mm" : pkg;
                if ("com.tencent.mm".equals(pkg2) && isWechatStateValid(status) && sService.getConfig().isSupportAppTaskSplitScreen(pkg2) && mContext != null && (cr = mContext.getContentResolver()) != null) {
                    Settings.System.putIntForUser(cr, DB_WECHAT_DARK_MODE_STATUS, status, this.uid_global);
                    this.mWechatDarkMode.put(Integer.valueOf(this.uid_global), Integer.valueOf(status));
                    VSlog.d(this.TAG, "save multi mm db, status = " + status + ", uid = " + this.uid_global);
                }
            } catch (Exception e) {
                VSlog.w(this.TAG, "save multi mm db error," + e);
            }
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private boolean isCanToDoubleWindow(ActivityRecord focus, ActivityRecord current) {
        int mode = getAppSupportMode(getRealPkgName(focus));
        if (mode == 0 || focus == null || current == null || focus == current || isSpecTransActivity(focus) || isSpecTransActivity(current)) {
            return false;
        }
        if (mode == 3) {
            return this.mMLScene.isSpecPairActivities(focus, current);
        }
        if (mode != 1 && mode != 2) {
            return false;
        }
        return true;
    }

    private void initWechatDarkMode() {
        try {
            ContentResolver cr = mContext.getContentResolver();
            if (cr != null) {
                int[] uid = UserManagerService.getInstance().getUserIdsIncludingPreCreated();
                for (int i = 0; i < uid.length; i++) {
                    int wechatDarkMode = Settings.System.getIntForUser(cr, DB_WECHAT_DARK_MODE_STATUS, 2, uid[i]);
                    this.mWechatDarkMode.put(Integer.valueOf(uid[i]), Integer.valueOf(wechatDarkMode));
                    VSlog.d(this.TAG, "init wechatDarkMode = " + wechatDarkMode + ", uid = " + uid[i]);
                }
            }
        } catch (Exception e) {
            VSlog.w(this.TAG, "init mWechatDarkMode error," + e);
        }
    }

    public boolean isNightMode(ActivityRecord activity) {
        Integer wechatDarkMode;
        boolean isNight = activity.getConfiguration().isNightModeActive();
        if ("com.tencent.mm".equals(activity.packageName) && mContext != null && (wechatDarkMode = this.mWechatDarkMode.get(Integer.valueOf(activity.mUserId))) != null && wechatDarkMode.intValue() != 2) {
            return wechatDarkMode.intValue() == 1;
        }
        return isNight;
    }

    public boolean isHealthState(ActivityRecord ar) {
        if (getConfig().isSupportAppTaskSplitScreen(getPackageName(ar)) && isHealthRunning()) {
            int healthWindowState = Settings.System.getInt(mContext.getContentResolver(), "healthcode_state", 0);
            if (healthWindowState == 2) {
                return true;
            }
        }
        return false;
    }

    private boolean isHealthRunning() {
        SparseArray<WindowProcessController> procs = (SparseArray) mAtms.mProcessNames.getMap().get("com.vivo.healthcode");
        if (procs == null) {
            return false;
        }
        for (int i = 0; i < procs.size(); i++) {
            WindowProcessController proc = procs.valueAt(i);
            if (proc != null && proc.hasThread()) {
                return true;
            }
        }
        return false;
    }

    public boolean isBallPanelState(ActivityRecord ar) {
        int ballPanelState = Settings.System.getInt(mContext.getContentResolver(), "floating_ball_widget_mix_panel_show", -1);
        return getConfig().isSupportAppTaskSplitScreen(getPackageName(ar)) && ballPanelState == 1;
    }

    public boolean isChildProcessNotRunnStratingWindowTypeNone(String mainProcessName, String childProcessName, boolean isProcessRunning, ActivityRecord currenAr) {
        ActivityRecord topMaster = getActvityByPosition(currenAr, 1, 0);
        ActivityRecord topSlave = getActvityByPosition(currenAr, 2, 0);
        if (topMaster == null || topSlave == null || childProcessName.equals(mainProcessName) || !childProcessName.contains(mainProcessName) || !childProcessName.contains(VivoWmsFoldUiUtil.COLON_SEPARATOR) || isProcessRunning) {
            return false;
        }
        VSlog.i(this.TAG, "isChildProcessNotRunnStratingWindowTypeNone mainProcessName " + mainProcessName + " childProcessName " + childProcessName + " isProcessRunning " + isProcessRunning + " currenAr " + currenAr);
        return true;
    }

    public boolean allowPassthroughInputForMultiLands(ActivityRecord activity, ActivityRecord activityBelow, boolean originAllowPassthrough) {
        if (getConfig() == null) {
            return false;
        }
        ActivityRecord topMaster = getActvityByPosition(activity, 1, 0);
        ActivityRecord topSlave = getActvityByPosition(activity, 2, 0);
        boolean isTopDoubleActivities = (topMaster == null || topSlave == null || ((topMaster != activity || topSlave != activityBelow) && (topMaster != activityBelow || topSlave != activity))) ? false : true;
        return activityBelow != null && activityBelow.getTask() == activity.getTask() && isTopDoubleActivities && !originAllowPassthrough;
    }

    public String getWallperPathForVirtual() {
        return this.mWallperPathForVirtual;
    }

    private void registerVirtualDeviceWallperReceiver() {
        try {
            IntentFilter virtualFilter = new IntentFilter();
            virtualFilter.addAction("com.vivo.car.networking.theme.updated");
            mContext.registerReceiverAsUser(this.mVirtualDeviceWallperReceiver, UserHandle.CURRENT, virtualFilter, "com.vivo.car.networking.CAR_PERMISSION", null, 2);
        } catch (IllegalArgumentException e) {
            VSlog.e(this.TAG, "register VirtualDeviceWallper receiver fail");
        }
    }

    private void savePositionForVirtualDevices(String key, int value) {
        Settings.Global.putInt(mContext.getContentResolver(), "multilands_position_virtual_key_" + this.mDisplayID, value);
    }

    public boolean isAllowSystemOverride(String pkgName) throws PackageManager.NameNotFoundException {
        if (this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.ACTIVITY_EMBEDDING_BLACKLIST, pkgName)) {
            return true;
        }
        if (this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.ACTIVITY_EMBEDDING_WHITELIST, pkgName)) {
            return false;
        }
        if (!this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.ACTIVITY_EMBEDDING_ALLOW_READ_PROPERTY_LIST, pkgName) || isVirtualDevice()) {
            return true;
        }
        try {
            PackageManager.Property property = mContext.getPackageManager().getProperty(PROPERTY_ALLOW_SYSTEM_OVERRIDE, pkgName);
            boolean isAllowSystemOverride = property.getBoolean();
            return isAllowSystemOverride;
        } catch (PackageManager.NameNotFoundException e) {
            if (!VivoMwUtils.LOG_SWITCH) {
                return true;
            }
            VSlog.i(this.TAG, "Not found EMBEDDING_ALLOW_SYSTEM_OVERRIDE property in Manifest pkg " + pkgName);
            return true;
        }
    }

    public Bundle getMultiLandsPackageInfoForEmbedding(String pkg) {
        Bundle bundle = new Bundle();
        bundle.putBoolean("hasMultiLandsConfig", hasMultiLandsConfig(pkg));
        bundle.putBoolean("isPkgEnableMultiLandsForEmbedding", isPackageEnableForEmbedding(pkg));
        bundle.putInt(VBoostEventConstants.BUNDLE_KEY_DISPLAY_ID, this.mDisplayID);
        return bundle;
    }

    public void notifyRelaunchForMultiLands() {
        PerfThread.getHandler().post(new Runnable() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda33
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyRelaunchForMultiLands$36();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyRelaunchForMultiLands$36() {
        WindowManagerGlobalLock globalLock = mAtms.getGlobalLock();
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (globalLock) {
            try {
                ActivityRecord topAr = getTopActivity();
                ActivityRecord masterTop = getActvityByPosition(topAr, 1, 0);
                ActivityRecord slaveTop = getActvityByPosition(topAr, 2, 0);
                if (masterTop != null && slaveTop != null && topAr == slaveTop && masterTop.isState(ActivityRecord.State.STARTED) && slaveTop.isState(ActivityRecord.State.RESUMED)) {
                    moveToFrontInner(masterTop);
                    VSlog.i(this.TAG, "Master top is started, resume it." + masterTop);
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public Configuration getTargetConfigFromDa(DisplayArea<?> da, final String pkg) {
        if (da == null || da.getDisplayContent() == null) {
            return null;
        }
        Task targetTask = da.getRootTask(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda5
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoMultiLandsWindowService.lambda$getTargetConfigFromDa$37(pkg, (Task) obj);
            }
        });
        if (!VivoMultiLandsConstants.UPDATE_MULTI_LANDS_CONFIG_FROM_DA.contains(pkg) || targetTask == null || targetTask.topRunningActivity() == null) {
            return null;
        }
        Configuration targetConfig = new Configuration(da.getConfiguration());
        targetConfig.windowConfiguration.setWindowingMode(86);
        targetConfig.screenWidthDp = targetTask.topRunningActivity().getConfiguration().screenWidthDp;
        return targetConfig;
    }

    static /* synthetic */ boolean lambda$getTargetConfigFromDa$37(String pkg, Task t) {
        return pkg != null && t.topRunningActivity() != null && pkg.equals(t.topRunningActivity().packageName) && t.topRunningActivity().inVivoMagicWindowingMode();
    }

    public boolean skipCollectingWhenDiedAlreadyInVirtual(Transition transition, ActivityRecord collecting) {
        if (!isVirtualDevice() || transition == null || collecting == null || !collecting.inVivoMagicWindowingMode() || !collecting.mAlreadyGoCloseAnimInVirtualWhenDied) {
            return false;
        }
        boolean hasSameAppInTransition = false;
        Iterator it = transition.mParticipants.iterator();
        while (true) {
            if (it.hasNext()) {
                WindowContainer wc = (WindowContainer) it.next();
                if (wc.asActivityRecord() == null || !wc.asActivityRecord().mAlreadyGoCloseAnimInVirtualWhenDied) {
                    DisplayContent dc = wc.getDisplayContent();
                    if (dc == null) {
                        continue;
                    } else {
                        if (VivoMwUtils.isVirtualDisplay(dc.getDisplayId())) {
                            return false;
                        }
                        if (!hasSameAppInTransition && wc.asActivityRecord() != null && wc.asActivityRecord().inVivoMagicWindowingMode() && TextUtils.equals(getRealPkgName(wc.asActivityRecord()), getRealPkgName(collecting))) {
                            Transition.ChangeInfo info = (Transition.ChangeInfo) transition.mChanges.get(wc);
                            hasSameAppInTransition = info != null && info.getTransitMode(wc) == 1;
                            VSlog.d(this.TAG, "skipCollectingWhenDiedAlreadyInVirtual, hasSameAppInTransition wc=" + wc);
                        }
                    }
                }
            } else {
                if (!hasSameAppInTransition) {
                    return false;
                }
                collecting.mAlreadyGoCloseAnimInVirtualWhenDied = false;
                VSlog.d(this.TAG, "skipCollectingWhenDiedAlreadyInVirtual!!!!!!!!!!!!!!!!!!, collecting r=" + collecting);
                return true;
            }
        }
    }

    public void calculateTargetsForMultiLands(ArrayList<Transition.ChangeInfo> infos, int transitType, ArrayList<Transition.ChangeInfo> baseInfos) {
        final Task taskInVirtual;
        Task topFocusTask;
        Iterator<Transition.ChangeInfo> it = infos.iterator();
        while (it.hasNext()) {
            Transition.ChangeInfo info = it.next();
            if (info.mContainer.asWallpaperToken() != null && info.getTransitMode(info.mContainer) == 4 && (topFocusTask = getFocusedTopTask()) != null && topFocusTask.inVivoMagicWindowingMode()) {
                info.setMwMode(11);
                return;
            }
            DisplayContent dc = info.mContainer.asDisplayContent();
            if (transitType == 6 && dc != null && info.mRotation != dc.getRotation()) {
                return;
            }
        }
        restoreSurfaceWhenDisplayChanged(transitType, infos);
        checkTaskForVirtualDevice(infos);
        Iterator<Transition.ChangeInfo> it2 = infos.iterator();
        while (it2.hasNext()) {
            final Transition.ChangeInfo info2 = it2.next();
            ActivityRecord changeActivity = info2.mContainer.asActivityRecord();
            if (isAttachedPage(changeActivity) && infos.size() == 1 && info2.getTransitMode(changeActivity) == 1) {
                baseInfos.remove(info2);
            } else if (changeActivity == null) {
                if (isVirtualDevice() && (taskInVirtual = info2.mContainer.asTask()) != null && taskInVirtual.inVivoMagicWindowingMode() && transitType == 2 && taskInVirtual.realActivity != null && "com.dianping.v1".equals(taskInVirtual.realActivity.getPackageName())) {
                    taskInVirtual.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda37
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            this.f$0.lambda$calculateTargetsForMultiLands$38(info2, taskInVirtual, (ActivityRecord) obj);
                        }
                    });
                }
            } else if (changeActivity.inVivoMagicWindowingMode()) {
                int mwMode = getTransitionMwMode(info2, changeActivity, transitType);
                if (info2.getTransitMode(changeActivity) == 1 && mwMode == 1) {
                    VSlog.d(this.TAG, "calculateTargetsForMultiLands, TRANSIT_OPEN set StartAbsBounds from " + info2.mAbsoluteBounds + " to " + changeActivity.getBounds());
                    info2.mAbsoluteBounds.set(changeActivity.getBounds());
                }
                info2.setMwMode(mwMode);
                info2.setMwRtl(this.mConfig.isRtl());
                boolean isRunningBelow = isActivityAnimRunningBelow(changeActivity, info2, mwMode);
                if (VivoMwUtils.LOG_SWITCH) {
                    VSlog.i(this.TAG, "isRunningBelow = " + isRunningBelow + " " + changeActivity);
                }
                changeActivity.mIsAniRunningBelow = false;
                if (isRunningBelow) {
                    changeActivity.mTransitionController.setMultilandsRunBelow(changeActivity);
                }
                setAnimNotDependentIfNeed(info2, changeActivity);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$calculateTargetsForMultiLands$38(Transition.ChangeInfo info, Task taskInVirtual, ActivityRecord r) {
        if (r != null && r.app == null && r.getState() == ActivityRecord.State.DESTROYED && info.getTransitMode(taskInVirtual) == 4) {
            VSlog.d(this.TAG, "calculateTargetsForMultiLands, virtual task remove = " + info + ", r=" + r);
            r.mAlreadyGoCloseAnimInVirtualWhenDied = true;
        }
    }

    private void setAnimNotDependentIfNeed(Transition.ChangeInfo info, ActivityRecord activityRecord) {
        Transition transition = activityRecord.mTransitionController.getCollectingTransition();
        WindowContainer parent = activityRecord.getParent();
        if (transition != null && parent != null) {
            Transition.ChangeInfo parentInfo = (Transition.ChangeInfo) transition.mChanges.get(parent);
            boolean isParentChange = info.mStartParent != info.mEndParent;
            if (parentInfo != null && transition.mParticipants.contains(parent) && !isParentChange && parentInfo.getTransitMode(parent) == 6) {
                activityRecord.mTransitionController.setMultiLandsNotDependent(activityRecord);
                VSlog.d(this.TAG, "setAnimNotDependentIfNeed, ar=" + activityRecord + ", parent=" + parent + ", parentInfo=" + parentInfo);
            }
        }
    }

    private void checkTaskForVirtualDevice(ArrayList<Transition.ChangeInfo> infos) {
        Task task;
        Iterator<Transition.ChangeInfo> it = infos.iterator();
        while (it.hasNext()) {
            Transition.ChangeInfo info = it.next();
            if (isVirtualDevice() && (task = info.mContainer.asTask()) != null && info.getTransitMode(task) == 4 && "com.vivo.carlauncher".equals(task.getBasePackageName())) {
                ActivityRecord master = getActvityByPosition(task, 1);
                ActivityRecord slave = getActvityByPosition(task, 2);
                ActivityRecord middle = getActvityByPosition(task, 3);
                if ((master != null && slave != null) || middle != null) {
                    updateMultiLandscapeUI(master, true);
                }
            }
        }
    }

    public void handleDisplayChangeEndToApp() {
        if (isPackageEnableMultiLands(getPackageName(getTopActivity()))) {
            VivoSystemEventHelper.getInstance().handleDisplayChangeEndToApp();
        }
    }

    private void restoreSurfaceWhenDisplayChanged(int transitType, ArrayList<Transition.ChangeInfo> infos) {
        if (transitType != 6) {
            return;
        }
        Task task = null;
        Iterator<Transition.ChangeInfo> it = infos.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            Transition.ChangeInfo changeInfo = it.next();
            Task t = changeInfo.mContainer.asTask();
            if (t != null && t.isVisibleRequested() && t.inVivoMagicWindowingMode()) {
                task = t;
                break;
            }
        }
        Transition collecting = task != null ? task.mTransitionController.getCollectingTransition() : null;
        if (task != null && collecting != null && isDefaultDisplayScreenChanged(collecting)) {
            VSlog.d(this.TAG, "restoreSurfaceWhenDisplayChanged, restore task:" + task + ", trConfig:" + task.getConfiguration());
            task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda28
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$restoreSurfaceWhenDisplayChanged$39((ActivityRecord) obj);
                }
            });
        }
    }

    /* renamed from: restoreArSurfaceWhenDisplayChanged, reason: merged with bridge method [inline-methods] */
    public void lambda$restoreSurfaceWhenDisplayChanged$39(ActivityRecord r) {
        if (r != null && !r.finishing && r.isVisible() && r.inVivoMagicWindowingMode()) {
            SurfaceControl.Transaction activityT = r.getPendingTransaction();
            SurfaceControl target = r.getSurfaceControl();
            if (target == null) {
                return;
            }
            activityT.setWindowCrop(target, -1, -1);
            Point tmpPos = new Point();
            r.getRelativePosition(tmpPos);
            activityT.setPosition(target, tmpPos.x, tmpPos.y);
            activityT.show(target);
            VSlog.d(this.TAG, "restoreArSurfaceWhenDisplayChanged, restore r:" + r + ", pos=" + tmpPos + ", rb=" + r.getBounds());
        }
    }

    public boolean isDefaultDisplayScreenChanged(Transition transition) {
        Transition.ChangeInfo displayChangeInfo;
        boolean isDefaultDisplayScreenChanged = false;
        if (transition.mType != 6) {
            return false;
        }
        DisplayContent defaultDisplay = null;
        int i = 0;
        while (true) {
            if (i >= transition.mParticipants.size()) {
                break;
            }
            WindowContainer<?> participant = (WindowContainer) transition.mParticipants.valueAt(i);
            if (participant.asDisplayContent() == null || participant.asDisplayContent().getDisplayId() != 0) {
                i++;
            } else {
                defaultDisplay = participant.asDisplayContent();
                break;
            }
        }
        if (defaultDisplay == null || (displayChangeInfo = (Transition.ChangeInfo) transition.mChanges.get(defaultDisplay)) == null) {
            return false;
        }
        Rect startBounds = displayChangeInfo.mAbsoluteBounds;
        Rect endBounds = defaultDisplay.getBounds();
        if (startBounds.width() != endBounds.width() && startBounds.height() != endBounds.height() && startBounds.width() != endBounds.height()) {
            isDefaultDisplayScreenChanged = true;
        }
        VSlog.d(this.TAG, "isDefaultDisplayScreenChanged, screenChanged=" + isDefaultDisplayScreenChanged + ", startBounds=" + startBounds + ", endBounds=" + endBounds);
        return isDefaultDisplayScreenChanged;
    }

    private boolean isActivityAnimRunningBelow(ActivityRecord ar, Transition.ChangeInfo info, int mwMode) {
        int mode = info.getTransitMode(ar);
        if (mwMode == 8) {
            boolean isBoundsChange = !info.mAbsoluteBounds.equals(ar.getBounds());
            if (mode == 1 || mode == 4 || mode == 3) {
                return (mode == 3 && isBoundsChange) ? false : true;
            }
            if (mode == 2 && isBoundsChange) {
                return true;
            }
        }
        if (mwMode == 9 && (mode == 4 || mode == 2)) {
            return true;
        }
        if (mwMode == 1 && mode == 4) {
            return true;
        }
        if (mwMode == 2 && mode == 3) {
            return true;
        }
        if (mwMode == 3 && mode == 4) {
            return true;
        }
        if (mwMode == 7 && mode == 3) {
            return true;
        }
        if (mwMode == 10) {
            return false;
        }
        return mwMode == 12 ? mode == 6 || mode == 1 || mode == 3 : ar.mIsAniRunningBelow;
    }

    private int getTransitionMwMode(Transition.ChangeInfo changeInfo, ActivityRecord ar, int transitType) {
        int defualtMode;
        int changeMode = changeInfo.getTransitMode(ar);
        boolean isToMiddleDoAnim = false;
        boolean enter = changeMode == 1 || changeMode == 3;
        VSlog.i(this.TAG, "getTransitionMwMode, ar=" + ar + " changeMode = " + changeMode);
        if (changeMode == 5) {
            return 0;
        }
        int changeFlags = changeInfo.getChangeFlags(ar);
        if ((changeFlags & 16384) != 0) {
            return 1;
        }
        if ((changeInfo.mWindowingMode != 86 && changeInfo.mWindowingMode != 0) || getConfig().isSupportAppTaskSplitScreen(getRealPkgName(ar))) {
            return 1;
        }
        if (VivoMultiLandsConstants.KEEP_BOTTOM_ACTIVITY_STATE_WHEN_TOP.contains(getClassName(ar))) {
            VSlog.i(this.TAG, "getTransitionMwMode, translucent, use origin animation, ar=" + ar);
            return 0;
        }
        if (clearAnimationForMultiLandscapeForShell(ar, enter, changeMode)) {
            return 1;
        }
        if (isFullScreenActivity(ar)) {
            return 0;
        }
        boolean isStart = transitType == 1;
        boolean isFinish = transitType == 2;
        int startMode = getDisplayContent().getActivityTransitionMwMode(true);
        int finishMode = getDisplayContent().getActivityTransitionMwMode(false);
        if (isFinish) {
            defualtMode = finishMode;
        } else if (!isStart && finishMode != 0) {
            defualtMode = finishMode;
        } else {
            defualtMode = startMode;
        }
        if (defualtMode != 12 && changeMode == 6 && !ar.getBounds().equals(changeInfo.mAbsoluteBounds)) {
            if (ar.getBounds().left == changeInfo.mAbsoluteBounds.left) {
                return 1;
            }
            boolean isMasterToMiddle = isMiddle(ar) && checkPosition(ar.getTask(), changeInfo.mAbsoluteBounds, 1);
            if (isMasterToMiddle && ar.getBounds().width() < changeInfo.mAbsoluteBounds.width()) {
                isToMiddleDoAnim = true;
            }
            if (isToMiddleDoAnim) {
                ar.mTransitionController.setMultiLandsMiddleMoveAnim(ar);
                return 10;
            }
            return 10;
        }
        if (defualtMode == 7 && VivoMultiLandsConstants.USE_OWN_SELF_ANIM_ACTIVITIES.contains(getClassName(ar))) {
            return 0;
        }
        if (defualtMode == 9 && isMaster(ar) && changeMode == 3) {
            return 1;
        }
        return defualtMode;
    }

    boolean clearAnimationForMultiLandscapeForShell(final ActivityRecord record, boolean enter, int mode) {
        ActivityRecord ar;
        if (!isMaster(record)) {
            return false;
        }
        if (mode != 1 && mode != 4) {
            return false;
        }
        VSlog.i(this.TAG, "clearAnimationForShell, record:" + record + ", mode:");
        Task task = record.getTask();
        boolean isClearAnimation = mode == 4;
        if (mode != 4 && task != null && (ar = task.getActivity(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda7
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$clearAnimationForMultiLandscapeForShell$40(record, (ActivityRecord) obj);
            }
        })) != null) {
            VSlog.i(this.TAG, "clearAnimation, clear, ar:" + ar);
            return true;
        }
        return isClearAnimation;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$clearAnimationForMultiLandscapeForShell$40(ActivityRecord record, ActivityRecord r) {
        return !r.mIsExiting && r.isClientVisible() && isMaster(r) && record.getLastLayer() < r.getLastLayer();
    }

    public boolean isShellTransitionsEnabled() {
        return this.mDisplayContent != null && this.mDisplayContent.mTransitionController.isShellTransitionsEnabled();
    }

    public boolean isSupportRemoveMlandsAsso(String pkgName) {
        return this.mConfig.isInConfig(VivoMultiLandsSpecialListManager.SUPPORT_REMOVE_MULTILANDS_ASSOCIATION, pkgName);
    }

    public void setMlandsAssoState(int taskId, int state) {
        boolean isLand;
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task task = mAtms.mRootWindowContainer.anyTaskForId(taskId);
                if (task != null && task.getTopLeafTask().inVivoMagicWindowingMode()) {
                    Task topLeafTask = task.getTopLeafTask();
                    VSlog.i(this.TAG, "setMlandsAssoState state =" + state + ", topLeafTask:" + topLeafTask);
                    topLeafTask.setMlandsAssoState(state == 1);
                    if (isVirtualDevice()) {
                        isLand = isVirtualLand();
                    } else {
                        isLand = mWms.mRoot.getConfiguration().orientation == 2;
                    }
                    VivoMultiLandsVCodeTracker.getInstance().trackClickAssoBtn(topLeafTask.realActivity.getPackageName(), isVirtualDevice(), isLand, state == 1, getMultiLandsTaskScene(topLeafTask));
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public int getMlandsAssoState(int taskId) {
        WindowManagerGlobalLock windowManagerGlobalLock = mAtms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Task task = mAtms.mRootWindowContainer.anyTaskForId(taskId);
                if (task == null || !task.inVivoMagicWindowingMode()) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    return 0;
                }
                int i = task.isMlandsAsso() ? 1 : 0;
                WindowManagerService.resetPriorityAfterLockedSection();
                return i;
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public boolean isUnAssociation(ActivityRecord ar) {
        boolean isTaskAsso = true;
        Task task = ar != null ? ar.getTask() : null;
        if (task != null) {
            isTaskAsso = task.isMlandsAsso();
        }
        return !isTaskAsso;
    }

    public void onTaskRemoved(Task task) {
        task.setMlandsAssoState(true);
        if (isInFloatingManagerConfig(task)) {
            VivoMultiLandsVCodeTracker.getInstance().trackExitDragFull(task.realActivity.getPackageName(), isVirtualDevice(), VivoMultiLandsVCodeTracker.ExitDragFullWay.PROCESS_DIED, task.mTotalDragFullModeDuration, getMultiLandsTaskScene(task));
        }
        this.mConfig.getFloatingManager().onTaskRemovedOrEmpty(genDragFullscreenKeyByTask(task));
        if (task.getMlDivider() != null) {
            task.getMlDivider().updateDividerDragFullKey((String) null);
            task.getMlDivider().updateDividerVisible(false);
        }
        if (task.getMlTaskBgController() != null) {
            task.getMlTaskBgController().removeDrawBackgroundRunnable();
            task.getMlTaskBgController().clearTaskBackground();
        }
        getUI().removeTasksHasSplashOrMiddleSnapshot(task);
    }

    public void recordPositionForMlands(Task task) {
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda42
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$recordPositionForMlands$41((ActivityRecord) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$recordPositionForMlands$41(ActivityRecord r) {
        if (r != null) {
            r.mLPosition = getBoundsPosition(r, r.getRequestedOverrideBounds());
            VSlog.d(this.TAG, "recordPositionForMlands position = " + r.mLPosition + ",r=" + r + ", requestbounds=" + r.getRequestedOverrideBounds());
        }
    }

    public boolean interceptFinishForMlands(ActivityRecord r) {
        ActivityRecord topAr;
        if (r.isVisible() && isUnAssociation(r) && r.getTask() != null && (topAr = r.getTask().topRunningActivity()) != null && r != topAr && getClassName(r).equals(getClassName(topAr)) && topAr.isState(ActivityRecord.State.RESUMED) && !topAr.allDrawn) {
            VSlog.d(this.TAG, "interceptFinishForMlands r = " + r);
            return true;
        }
        return false;
    }

    public void letSameSideNextArBeNextLayer(ActivityRecord focus) {
        Task task = focus.getTask();
        if (task != null && task.getTopActivity(false, true) == focus) {
            int resumedArPos = getBoundsPosition(focus, focus.getRequestedOverrideBounds());
            ActivityRecord samePosNextAr = getActvityByPosition(focus, resumedArPos, 1);
            if (samePosNextAr != null) {
                task.mChildren.remove(samePosNextAr);
                int resumedArIndex = focus.getTask().mChildren.indexOf(focus);
                task.mChildren.add(resumedArIndex, samePosNextAr);
            }
        }
    }

    public boolean shouldHideBlur(ActivityRecord ar) {
        if (ar.getTask() != null && ar.getTask().getMlDivider() != null && !ar.getTask().getMlDivider().canHideBlur()) {
            VSlog.d(this.TAG, "shouldHideBlur, can hide blur, ar=" + ar);
            return false;
        }
        if (ar.inVivoMagicWindowingMode()) {
            ActivityRecord topMaster = getActvityByPosition(ar, 1, 0);
            ActivityRecord topSlave = getActvityByPosition(ar, 2, 0);
            boolean isTopSingleWindow = isMiddle(ar) && ar == ar.getTask().topRunningActivity();
            boolean isTopDoubleWindow = topMaster == ar || topSlave == ar;
            if (!isTopSingleWindow && !isTopDoubleWindow) {
                return false;
            }
            if (isMiddle(ar) && ar.findMainWindow(false) != null) {
                return ar.findMainWindow(false).isDrawn();
            }
            if ((isMaster(ar) || isSlave(ar)) && topMaster != null && topSlave != null && topMaster.findMainWindow(false) != null && topSlave.findMainWindow(false) != null) {
                return topMaster.findMainWindow(false).isDrawn() && topSlave.findMainWindow(false).isDrawn();
            }
        }
        if (inDragFullscreenMode(ar.getTask())) {
            boolean isTopSingleWindow2 = isFull(ar) && ar == ar.getTask().topRunningActivity();
            if (isTopSingleWindow2 && ar.findMainWindow(false) != null) {
                return ar.findMainWindow(false).isDrawn();
            }
        }
        return false;
    }

    public void hideBlur(Task task) {
        if (task.getMlDivider() != null) {
            task.getMlDivider().hideBlurAsync();
        }
    }

    private boolean shouldShowFloatingInDragFull(ActivityRecord activity) {
        if (activity == null || activity.getTask() == null || !inDragFullscreenMode(activity.getTask())) {
            VSlog.d(this.TAG, "shouldShowFloatingInDragFull not in dragfull");
            return false;
        }
        final int[] count = {0};
        Task task = activity.getTask();
        final ActivityRecord[] nonSupportDragFullActivity = {null};
        final ActivityRecord[] pairFromActivity = {null};
        final ActivityRecord[] mainActivity = {null};
        task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda0
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$shouldShowFloatingInDragFull$42(count, mainActivity, pairFromActivity, nonSupportDragFullActivity, (ActivityRecord) obj);
            }
        });
        boolean noMainPage = mainActivity[0] == null;
        boolean onlyMainPage = count[0] == 1 && mainActivity[0] != null;
        boolean noFromPage = pairFromActivity[0] == null;
        boolean onlyFromPage = count[0] == 1 && pairFromActivity[0] != null;
        int appMode = getAppSupportMode(getPackageName(activity));
        if ((appMode == 1 || appMode == 2) && (noMainPage || onlyMainPage)) {
            VSlog.d(this.TAG, "shouldShowFloatingInDragFull mode " + (appMode == 1 ? "a1an" : "anan") + ", noMainPage: " + noMainPage + ", onlyMainPage: " + onlyMainPage);
            return false;
        }
        if (appMode == 3 && (noFromPage || onlyFromPage)) {
            VSlog.d(this.TAG, "shouldShowFloatingInDragFull mode open, noFromPage: " + noFromPage + ", onlyFromPage: " + onlyFromPage);
            return false;
        }
        if (nonSupportDragFullActivity[0] == null) {
            return true;
        }
        VSlog.d(this.TAG, "shouldShowFloatingInDragFull: has nonSupportDragFullActivity");
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shouldShowFloatingInDragFull$42(int[] count, ActivityRecord[] mainActivity, ActivityRecord[] pairFromActivity, ActivityRecord[] nonSupportDragFullActivity, ActivityRecord r) {
        if (!r.finishing) {
            count[0] = count[0] + 1;
            String packageName = getPackageName(r);
            if (isMainPage(r) || isLocalMains(getPackageName(r), getClassName(r))) {
                mainActivity[0] = r;
            }
            if (getConfig().isActivityPairFrom(packageName, getClassName(r))) {
                pairFromActivity[0] = r;
            }
            if (isDefaultFullscreenActivity(r) || !isPackageEnableMultiLands(packageName)) {
                nonSupportDragFullActivity[0] = r;
            }
        }
    }

    private void finishAllDragFullActivitiesIfNeed(final ActivityRecord finishActivity) {
        if (finishActivity == null || finishActivity.getTask() == null) {
            return;
        }
        Task task = finishActivity.getTask();
        boolean shouldFinishAll = false;
        int appMode = getAppSupportMode(getPackageName(finishActivity));
        switch (appMode) {
            case 1:
                if (finishActivity.mLPosition == 1) {
                    shouldFinishAll = true;
                    break;
                }
                break;
            case 2:
                if (isMainPage(finishActivity) || isLocalMains(getPackageName(finishActivity), getClassName(finishActivity))) {
                    shouldFinishAll = true;
                    break;
                }
                break;
            case 3:
                if (getConfig().isActivityPairFrom(getPackageName(finishActivity), getClassName(finishActivity))) {
                    final ArrayList<ActivityRecord> pairFromList = new ArrayList<>();
                    task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda10
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            this.f$0.lambda$finishAllDragFullActivitiesIfNeed$43(pairFromList, (ActivityRecord) obj);
                        }
                    });
                    if (pairFromList.size() != 0) {
                        ActivityRecord mainActivity = pairFromList.get(0);
                        Iterator<ActivityRecord> it = pairFromList.iterator();
                        while (it.hasNext()) {
                            ActivityRecord pairFrom = it.next();
                            if (pairFrom.createTime < mainActivity.createTime) {
                                mainActivity = pairFrom;
                            }
                        }
                        if (mainActivity == finishActivity) {
                            shouldFinishAll = true;
                            break;
                        }
                    }
                }
                break;
        }
        if (shouldFinishAll) {
            task.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda11
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    VivoMultiLandsWindowService.lambda$finishAllDragFullActivitiesIfNeed$44(finishActivity, (ActivityRecord) obj);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$finishAllDragFullActivitiesIfNeed$43(ArrayList pairFromList, ActivityRecord r) {
        if (getConfig().isActivityPairFrom(getPackageName(r), getClassName(r))) {
            pairFromList.add(r);
        }
    }

    static /* synthetic */ void lambda$finishAllDragFullActivitiesIfNeed$44(ActivityRecord finishActivity, ActivityRecord r) {
        if (r.finishing || r == finishActivity) {
            return;
        }
        r.finishIfPossible(0, (Intent) null, (NeededUriGrants) null, VivoMultiLandsConstants.DRAG_FULL_WINDOW_FINISH_EVENT, true);
    }

    public boolean isRtl() {
        return getConfig().isRtl();
    }

    /* JADX WARN: Removed duplicated region for block: B:18:0x0060  */
    /* JADX WARN: Removed duplicated region for block: B:22:0x007b A[LOOP:0: B:10:0x0045->B:22:0x007b, LOOP_END] */
    /* JADX WARN: Removed duplicated region for block: B:25:0x0064 A[SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public static android.graphics.Rect getFoldLargeScreenSize(android.content.Context r13) {
        /*
            int r0 = com.android.server.wm.VivoMultiLandsWindowService.FOLDABLE_INTERNAL_SCREEN_WIDTH
            int r1 = com.android.server.wm.VivoMultiLandsWindowService.FOLDABLE_INTERNAL_SCREEN_HEIGHT
            java.lang.String r2 = "VivoMultiLandsWindowService"
            r3 = 0
            if (r0 <= 0) goto L29
            if (r1 <= 0) goto L29
            android.graphics.Rect r4 = new android.graphics.Rect
            r4.<init>(r3, r3, r0, r1)
            r3 = r4
            java.lang.StringBuilder r4 = new java.lang.StringBuilder
            r4.<init>()
            java.lang.String r5 = "getFoldLargeScreenSize 1 rect = "
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.StringBuilder r4 = r4.append(r3)
            java.lang.String r4 = r4.toString()
            vivo.util.VSlog.i(r2, r4)
            return r3
        L29:
            android.graphics.Rect r4 = new android.graphics.Rect
            r5 = 1916(0x77c, float:2.685E-42)
            r6 = 2160(0x870, float:3.027E-42)
            r4.<init>(r3, r3, r5, r6)
            java.lang.String r5 = "display"
            java.lang.Object r5 = r13.getSystemService(r5)
            android.hardware.display.DisplayManager r5 = (android.hardware.display.DisplayManager) r5
            java.lang.String r6 = "android.hardware.display.category.ALL_INCLUDING_DISABLED"
            android.view.Display[] r6 = r5.getDisplays(r6)
            if (r6 == 0) goto L7e
            int r7 = r6.length
            r8 = r3
        L45:
            if (r8 >= r7) goto L7e
            r9 = r6[r8]
            java.lang.String r10 = r9.getUniqueId()
            if (r10 == 0) goto L60
            java.lang.String r11 = "local:secondary"
            boolean r11 = r10.equals(r11)
            if (r11 != 0) goto L60
            int r11 = r9.getType()
            r12 = 1
            if (r11 != r12) goto L60
            goto L61
        L60:
            r12 = r3
        L61:
            r11 = r12
            if (r11 == 0) goto L7b
            android.graphics.Rect r7 = new android.graphics.Rect
            android.view.Display$Mode r8 = r9.getMode()
            int r8 = r8.getPhysicalWidth()
            android.view.Display$Mode r12 = r9.getMode()
            int r12 = r12.getPhysicalHeight()
            r7.<init>(r3, r3, r8, r12)
            r4 = r7
            goto L7e
        L7b:
            int r8 = r8 + 1
            goto L45
        L7e:
            java.lang.StringBuilder r3 = new java.lang.StringBuilder
            r3.<init>()
            java.lang.String r7 = "getFoldLargeScreenSize 2 rect = "
            java.lang.StringBuilder r3 = r3.append(r7)
            java.lang.StringBuilder r3 = r3.append(r4)
            java.lang.String r3 = r3.toString()
            vivo.util.VSlog.i(r2, r3)
            return r4
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoMultiLandsWindowService.getFoldLargeScreenSize(android.content.Context):android.graphics.Rect");
    }

    private void recordTaskDragFullDuration(final Task task) {
        if (task == null || this.mDisplayContent == null || task != getFocusedTopTask()) {
            return;
        }
        if (inDragFullscreenMode(task)) {
            task.mDragFullStartTime = System.currentTimeMillis();
        }
        TaskDisplayArea tda = this.mDisplayContent.getDefaultTaskDisplayArea();
        tda.forAllLeafTasks(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda29
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$recordTaskDragFullDuration$45(task, (Task) obj);
            }
        }, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$recordTaskDragFullDuration$45(Task task, Task t) {
        if (t != task && inDragFullscreenMode(t) && t.mDragFullStartTime != 0) {
            t.mTotalDragFullModeDuration += System.currentTimeMillis() - t.mDragFullStartTime;
            t.mDragFullStartTime = 0L;
        }
    }

    void onTaskPositionToTop(Task topRootTask) {
        if (!topRootTask.inVivoMagicWindowingMode() && !inDragFullscreenMode(topRootTask)) {
            getUI().setInSingleToDoubleAnimating(false);
        }
        recordTaskDragFullDuration(topRootTask);
        if (topRootTask.inVivoMultiTaskWindowingMode()) {
            VSlog.d(this.TAG, "onMultiTaskPositionToTop, topRootTask=" + topRootTask);
            topRootTask.forAllLeafTasks(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda23
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    this.f$0.lambda$onTaskPositionToTop$46((Task) obj);
                }
            }, true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onTaskPositionToTop$46(Task task) {
        if (!task.inVivoMagicWindowingMode()) {
            return;
        }
        VSlog.d(this.TAG, "onMultiTaskPositionToTop, multilands task=" + task + ", topAr=" + task.getTopNonFinishingActivity());
        startAttachedPageIfNeed(task.getTopNonFinishingActivity(), false, VivoMultiLandsConstants.A0_REASON_ABORT_TO_FRONT, false);
    }

    public void onTaskParentChangedForMultiLands(Task task, WindowContainer newParent, WindowContainer oldParent, boolean displayChanged) {
        boolean isFoldableDeviceExpand = false;
        if (displayChanged) {
            if (isFoldableDevice() && !isFoldedState()) {
                isFoldableDeviceExpand = true;
            }
            if (isFoldableDeviceExpand && task.inVivoMagicWindowingMode() && task.getNonFinishingActivityCount() == 1) {
                VSlog.d(this.TAG, "onTaskParentChangedForMultiLands, exitMultiLandsMode task=" + task);
                this.mModeSwitcher.exitMultiLandsMode(task);
                return;
            }
            return;
        }
        if (newParent != null && oldParent != null && task == getFocusedTopTask() && task.inVivoMagicWindowingMode()) {
            boolean exitMultiTask = !newParent.inVivoMultiTaskWindowingMode() && oldParent.inVivoMultiTaskWindowingMode();
            if (exitMultiTask) {
                ActivityRecord top = task.getTopActivity(false, true);
                updateNavBarDimIfNeed(top, isNightMode(top));
            }
        }
    }

    public void onPreSetTaskWindowingMode(Task task, int newWindowingMode) {
        VSlog.d(this.TAG, "onPreSetTaskWindowingMode, task=" + task + ", currentMode=" + task.getWindowingMode() + ", newWindowingMode=" + newWindowingMode + ", setByMe=" + task.mIsSettingWinModeByMultiLands + ", isLeaf=" + task.isLeafTask() + ", callers=" + Debug.getCallers(15));
        if (task.isLeafTask() && task.inVivoMagicWindowingMode() && newWindowingMode != 86 && !task.mIsSettingWinModeByMultiLands) {
            recordPositionForMlands(task);
            this.mModeSwitcher.exitMultiLandsMode(task);
        }
    }

    public void onPreTaskDispatchConfigurationChanged(Task task, Rect prevBounds, int prevWinMode, boolean prevNightModeActive, int prevOrientation, int prevLayoutDirection) {
        if (!task.mIsSettingWinModeByMultiLands) {
            int policy = this.mModeSwitcher.getPolicy().getPolicyWhenConfigChanged(task, task.getConfiguration(), prevBounds, prevWinMode, prevOrientation, prevLayoutDirection);
            VSlog.d(this.TAG, "onPreTaskDispatchConfigurationChanged, policy=" + policy);
            if ((this.mModeSwitcher.getPolicy().ACTION_EXIT & policy) != 0) {
                recordPositionForMlands(task);
                this.mModeSwitcher.preExitMultiLandsMode(task);
            }
        }
    }

    public void onPostTaskConfigurationChanged(Task task, Rect prevBounds, int prevWinMode, boolean prevNightModeActive, int prevOrientation, int prevLayoutDirection) {
        int i;
        VSlog.d(this.TAG, "onTaskConfigurationChanged, task=" + task + ", currentConfig=" + task.getConfiguration() + ", prevBounds=" + prevBounds + ", prevWinMode=" + prevWinMode + ", prevNightModeActive=" + prevNightModeActive + ", prevOrientation=" + prevOrientation + ", callers=" + Debug.getCallers(15));
        ActivityRecord topActivity = task.getTopActivity(false, true);
        if (task.inVivoMagicWindowingMode() && prevWinMode != 86 && getRealPkgName(topActivity) != null) {
            VivoMultiLandsVCodeTracker.getInstance().trackSwitchToMultiLands(getRealPkgName(topActivity), isVirtualDevice(), getMultiLandsTaskScene(task));
        }
        if (task.mIsSettingWinModeByMultiLands) {
            i = 86;
        } else {
            i = 86;
            int policy = this.mModeSwitcher.getPolicy().getPolicyWhenConfigChanged(task, task.getConfiguration(), prevBounds, prevWinMode, prevOrientation, prevLayoutDirection);
            VSlog.d(this.TAG, "onTaskConfigurationChanged, policy=" + policy);
            if ((this.mModeSwitcher.getPolicy().ACTION_ENTER & policy) != 0) {
                this.mModeSwitcher.enterMultiLandsModeIfNeeded(task);
            } else if ((this.mModeSwitcher.getPolicy().ACTION_EXIT & policy) != 0) {
                this.mModeSwitcher.exitMultiLandsMode(task);
            } else if ((this.mModeSwitcher.getPolicy().ACTION_UPDATE_SIZE & policy) != 0) {
                this.mModeSwitcher.resizeActivityOnTaskSizeChanged(task);
            }
        }
        if (task.inVivoMagicWindowingMode() || inDragFullscreenMode(task)) {
            boolean boundsChanged = (prevBounds.equals(task.getBounds()) || task.getBounds().isEmpty()) ? false : true;
            boolean nightModeChanged = prevNightModeActive != task.getConfiguration().isNightModeActive();
            boolean modeChanged = (prevWinMode == i || task.mInDragBackToMultiLands) ? false : true;
            if ((boundsChanged || nightModeChanged || modeChanged) && task.getMlDivider() != null) {
                task.getMlDivider().updateDividerVisible((task.inVivoMagicWindowingMode() && (isMaster(topActivity) || isSlave(topActivity))) || shouldShowFloatingInDragFull(topActivity), task.inVivoMagicWindowingMode() ? null : genDragFullscreenKeyByTask(task));
            }
        } else if (task.getMlDivider() != null) {
            task.getMlDivider().updateDividerVisible(false);
        }
        if (!task.inVivoMagicWindowingMode() && !inDragFullscreenMode(task) && prevWinMode == i) {
            if (task.getMlTaskBgController() != null) {
                task.getMlTaskBgController().clearTaskBackground();
            }
        } else if (task.inVivoMagicWindowingMode()) {
            boolean boundsChanged2 = (prevBounds.equals(task.getBounds()) || task.getBounds().isEmpty()) ? false : true;
            if (boundsChanged2) {
                fillBackgroundInner(task, isMiddle(topActivity), false);
            }
        }
    }

    private boolean isCustomOrientationActivity(ActivityRecord ar) {
        String className = getClassName(ar);
        boolean isWechatAppBrandUI = className.contains("plugin.appbrand.ui.AppBrandUI") || className.contains("plugin.appbrand.launching.AppBrandLaunchProxyUI") || className.contains("plugin.appbrand.ui.AppBrandPluginUI");
        boolean isCustomOrientation = ar.intent != null && ar.intent.getBooleanExtra("VIVO_MULTILAND_CUSTOM_ORIENTATION", false);
        return isFullScreenActivity(ar) && (isWechatAppBrandUI || isCustomOrientation);
    }

    public boolean topArLaunchInDiffOrientationForMultiLands(ActivityRecord r, int dcOrientation) {
        return isFoldableDevice() && !isVirtualDevice() && r.inVivoMagicWindowingMode() && r.mIsFullScreenVideoInLandscape && !isCustomOrientationActivity(r) && ActivityInfo.isFixedOrientationLandscape(dcOrientation);
    }

    public boolean isFullScreenActivityInTaskBottom(ActivityRecord activityRecord) {
        ActivityRecord master = getActvityByPosition(activityRecord, 1);
        ActivityRecord slave = getActvityByPosition(activityRecord, 2);
        return isFullScreenActivity(activityRecord) && !((master == null && slave == null) || activityRecord.getTask() == null || activityRecord.getTask().getBottomMostActivity() != activityRecord);
    }

    public void onDisplayChangedForForMultiLands() {
        VSlog.i(this.TAG, "notifyDisplayChangedMultiLands mDisplayContent = " + this.mDisplayContent);
        if (isVirtualDevice() && isVirtualDisplaySizeReady()) {
            reComputeMultiLandsConfig();
        }
    }

    private boolean isValidPosition(ActivityRecord activityRecord) {
        ActivityRecord masterTop = getActvityByPosition(activityRecord, 1, 0);
        ActivityRecord middle = getActvityByPosition(activityRecord, 3, 0);
        return middle == null && masterTop == null;
    }

    public void setAnalysisMainIfNeeded(ActivityRecord topAr) {
        ActivityRecord rootActivity;
        boolean hasValidMain = false;
        String mainPkgName = getPackageName(topAr);
        String mainClassName = this.mConfig.getAnalysisMains().get(mainPkgName);
        Task task = topAr.getTask();
        if (task == null) {
            return;
        }
        if (mainClassName != null) {
            ComponentName cn = new ComponentName(mainPkgName, mainClassName);
            ActivityRecord historyAr = task.findActivityInHistory(cn, topAr.mUserId);
            if (historyAr != null) {
                setAnalysisMains(getPackageName(historyAr), getClassName(historyAr));
                hasValidMain = true;
            }
        }
        if (!hasValidMain && (rootActivity = getTaskRootActivity(task)) != null) {
            setAnalysisMains(getPackageName(rootActivity), getClassName(rootActivity));
            rootActivity.mMagicWindowPageType = 1;
            VSlog.i(this.TAG, "notifyDisplayChangedMultiLands setAnalysisMains rootActivity=" + rootActivity);
        }
    }

    public void reComputeMultiLandsConfig() {
        VSlog.i(this.TAG, "reComputeMultiLandsConfig");
        initMultiLandsDisplayMetricsForVirtual(true);
        initLeftNavHeight();
    }

    public boolean isVirtualLand() {
        int orientation = this.mDisplayContent.getConfiguration().orientation;
        return isVirtualDevice() && orientation == 2;
    }

    public boolean isDefaultDisplayLand() {
        return mAtms.mRootWindowContainer.getDisplayContent(0).getConfiguration().orientation == 2;
    }

    public boolean isVirtualDisplaySizeReady() {
        if (!isVirtualDevice()) {
            return false;
        }
        int vW = Math.max(this.mDisplayContent.getDisplayInfo().logicalWidth, this.mDisplayContent.getBounds().width());
        return this.mConfig.minWidthForVirtualMlands != -1 && vW >= this.mConfig.minWidthForVirtualMlands;
    }

    private ActivityRecord getTaskRootActivity(Task task) {
        if (task == null) {
            return null;
        }
        final ActivityRecord[] rootAr = new ActivityRecord[1];
        task.getRootTask().forAllActivities(new Predicate() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda46
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$getTaskRootActivity$47(rootAr, (ActivityRecord) obj);
            }
        });
        return rootAr[0];
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$getTaskRootActivity$47(ActivityRecord[] rootAr, ActivityRecord r) {
        if (!r.finishing && !isSpecTransActivityPreDefined(r)) {
            if (rootAr[0] == null) {
                rootAr[0] = r;
            } else {
                rootAr[0] = r.createTime < rootAr[0].createTime ? r : rootAr[0];
            }
        }
        return false;
    }

    void clearUIForTaskReparent(Task task) {
        if (task.getMlTaskBgController() != null) {
            task.getMlTaskBgController().clearTaskBackground();
        }
        if (task.getMlDivider() != null) {
            task.getMlDivider().updateDividerVisible(false);
        }
    }

    public boolean isTopInVideoFullScreen() {
        ActivityRecord top = getTopActivity();
        return top != null && ActivityInfo.isFixedOrientationLandscape(top.getRequestedOrientation()) && isFullScreenActivity(top);
    }

    public boolean canUseUnAssociationLayer(ArrayList<ActivityRecord> activityRecords) {
        boolean hasPrimary = false;
        boolean hasSecondary = false;
        Iterator<ActivityRecord> it = activityRecords.iterator();
        while (it.hasNext()) {
            ActivityRecord ar = it.next();
            if (ar.mLPosition == 1) {
                hasPrimary = true;
            } else if (ar.mLPosition == 2 || isAttachedPage(ar)) {
                hasSecondary = true;
            }
        }
        return hasPrimary && hasSecondary;
    }

    public boolean isInVivoMultiLandsConfig(String key, String packageName) {
        if (this.mConfig != null) {
            return this.mConfig.isInConfig(key, packageName);
        }
        return false;
    }

    public BitmapDrawable getWallPaper() {
        return getUI().getWallPaper();
    }

    public void drawBackground(boolean postDraw) {
        Task focusedTopTask = getFocusedTopTask();
        if (focusedTopTask != null && focusedTopTask.getMlTaskBgController() != null) {
            focusedTopTask.getMlTaskBgController().drawBackground(focusedTopTask.getBounds().width(), focusedTopTask.getBounds().height(), postDraw);
        }
    }

    public void responseToKeyguardForMultiLandsBg(final boolean keyguardShowing) {
        TaskDisplayArea tda = this.mDisplayContent.getDefaultTaskDisplayArea();
        tda.forAllLeafTasks(new Consumer() { // from class: com.android.server.wm.VivoMultiLandsWindowService$$ExternalSyntheticLambda35
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                VivoMultiLandsWindowService.lambda$responseToKeyguardForMultiLandsBg$48(keyguardShowing, (Task) obj);
            }
        }, true);
    }

    static /* synthetic */ void lambda$responseToKeyguardForMultiLandsBg$48(boolean keyguardShowing, Task task) {
        if (!task.inVivoMagicWindowingMode() || task.getMlTaskBgController() == null) {
            return;
        }
        task.getMlTaskBgController().responseToKeyguardForMultiLandsBg(keyguardShowing);
    }

    void fillBackgroundInner(Task task, boolean isMiddle, boolean withAnim) {
        if (task == null || task.getMlTaskBgController() == null) {
            return;
        }
        boolean isLock = isKeyguardLocked();
        if ((!isLock && !isVirtualDevice()) || isVirtualDevice()) {
            task.getMlTaskBgController().fillTaskBackground();
        }
        if (this.mConfig.isSupportAppTaskSplitScreen(getRealPkgName(task))) {
            task.getMlTaskBgController().changeTaskBackgroundAlphaNoAnimForWx();
        } else {
            task.getMlTaskBgController().changeTaskBackgroundAlpha(isMiddle, withAnim);
        }
    }

    public boolean isNeedSkipIgnoreAppRotation(ActivityRecord activity) {
        if (activity == null || activity.getTask() == null || activity.getTask().getTopResumedActivity() == null) {
            return false;
        }
        return "com.ss.android.ugc.detail.activity.TikTokActivity".equals(getClassName(activity.getTask().getTopResumedActivity()));
    }

    public boolean isNavigationBarVisible(int displayId) {
        DisplayPolicy displayPolicy;
        DisplayContent displayContent = mAtms.mRootWindowContainer.getDisplayContent(displayId);
        return (displayContent == null || (displayPolicy = displayContent.getDisplayPolicy()) == null || displayPolicy.mNavigationBar == null || !displayPolicy.mNavigationBar.isVisible()) ? false : true;
    }

    public int getNavigationBarPos(int displayId) {
        DisplayPolicy displayPolicy;
        DisplayContent displayContent = mAtms.mRootWindowContainer.getDisplayContent(displayId);
        if (displayContent == null || (displayPolicy = displayContent.getDisplayPolicy()) == null) {
            return 0;
        }
        return displayPolicy.getNavBarPosition();
    }

    public int getLeftNavMargin(int navPos) {
        if (navPos == 1) {
            return this.mNavHeightOnLeft;
        }
        return 0;
    }

    public Context getDividerContext() {
        return this.mDividerContext;
    }

    public void removeDividerForStartingWindowIfNeed(ActivityRecord activity, WindowState startingWindow) {
        if (activity.getTask() == null || activity.getTask().getMlDivider() == null || startingWindow.mAttrs.type != 3) {
            return;
        }
        TaskSnapshot snapshot = mWms.mTaskSnapshotController.getSnapshot(activity.getTask().mTaskId, activity.getTask().mUserId, false, false);
        ActivityRecord topActivity = activity.getTask().getTopActivity(false, true);
        boolean shouldRemoveDividerForSplash = startingWindow.mStartingData instanceof SplashScreenStartingData;
        boolean shouldRemoveDividerForSnapShot = (startingWindow.mStartingData instanceof SnapshotStartingData) && (isMaster(topActivity) || isSlave(topActivity)) && snapshot.isMultiLandsMiddle();
        if (shouldRemoveDividerForSplash || shouldRemoveDividerForSnapShot) {
            activity.getTask().getMlDivider().updateDividerVisible(false);
            getUI().setTasksHasSplashOrMiddleSnapshot(activity.getTask());
        }
    }

    public void removeDividerForStartingSurfaceIfNeed(ActivityRecord activity, TaskSnapshot snapshot, int type) {
        if (activity.getTask() == null || activity.getTask().getMlDivider() == null || snapshot == null) {
            return;
        }
        ActivityRecord topActivity = activity.getTask().getTopActivity(false, true);
        boolean shouldRemoveDividerForSplash = type == 2;
        boolean shouldRemoveDividerForSnapShot = type == 1 && (isMaster(topActivity) || isSlave(topActivity)) && snapshot.isMultiLandsMiddle();
        if (shouldRemoveDividerForSplash || shouldRemoveDividerForSnapShot) {
            activity.getTask().getMlDivider().updateDividerVisible(false);
            getUI().setTasksHasSplashOrMiddleSnapshot(activity.getTask());
        }
    }

    public MultiLandsTaskScene getMultiLandsTaskScene(Task task) {
        if (task == null) {
            return MultiLandsTaskScene.SCENE_NORMAL;
        }
        if (inVivoMultiLandsForMultiTaskTop(task)) {
            return MultiLandsTaskScene.SCENE_VIVO_MULTI_TASK;
        }
        if (task.inSplitScreenWindowingMode() && getModeSwitcher().getPolicy().inSupportMultiWindowContext(task)) {
            return MultiLandsTaskScene.SCENE_VERTICAL_SPLIT_SCREEN;
        }
        if (getModeSwitcher().getPolicy().isSupportFreeFormContext(task)) {
            Transition collecting = task.getRootTask().mTransitionController.getCollectingTransition();
            boolean isMaximizingFreeForm = collecting != null && collecting.mType == 1503;
            return isMaximizingFreeForm ? MultiLandsTaskScene.SCENE_NORMAL : MultiLandsTaskScene.SCENE_FREE_FORM;
        }
        return MultiLandsTaskScene.SCENE_NORMAL;
    }

    public boolean shouldForceDividerInVisible(Task task) {
        if (task == null) {
            return false;
        }
        boolean singleToDoubleAnimating = getUI().inSingleToDoubleAnimating();
        boolean isTopArAndDCInTransitClose = false;
        Transition collecting = this.mDisplayContent.mTransitionController.getCollectingTransition();
        ActivityRecord topActivity = task.getTopActivity(true, true);
        if (isInPadMode() && collecting != null && collecting.mType == 2 && topActivity != null && topActivity.finishing && this.mDisplayContent.mTransitionController.isCollecting(this.mDisplayContent) && this.mDisplayContent.mTransitionController.isCollecting(topActivity)) {
            isTopArAndDCInTransitClose = true;
        }
        boolean isTaskHasSplashOrMiddleSnapshot = getUI().isTaskHasSplashOrMiddleSnapshot(task);
        VSlog.i(this.TAG, "shouldForceDividerInVisible singleToDoubleAnimating: " + singleToDoubleAnimating + ", isTopArAndDCInTransitClose: " + isTopArAndDCInTransitClose + ", isTaskHasSplashOrMiddleSnapshot: " + isTaskHasSplashOrMiddleSnapshot);
        if (!singleToDoubleAnimating && !isTopArAndDCInTransitClose && !isTaskHasSplashOrMiddleSnapshot) {
            return false;
        }
        return true;
    }

    public int getMultiLandsBgDimColor(String packageName, boolean isNight) {
        return getUI().getMultiLandsBgDimColor(packageName, isNight);
    }
}
