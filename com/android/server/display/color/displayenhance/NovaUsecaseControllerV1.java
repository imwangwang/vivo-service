package com.android.server.display.color.displayenhance;

import android.app.ActivityTaskManager;
import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.DisplayEventReceiver;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.display.color.VivoDispColor;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.color.displayenhance.DisplayEnhanceNovaWhiteList;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.ActivityTaskManagerService;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.novatek.visdisplay.VisdisplaySetting;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.SceneManager;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import vivo.common.IVivoDisplayEnhanceCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class NovaUsecaseControllerV1 implements DisplayEnhanceListener, PowerTemperatureListener {
    public static final int ACTIVITY_DISPLAY_CHANGED = 4;
    public static final int ACTIVITY_STATE_DIED = 3;
    public static final int ACTIVITY_STATE_FINISHED = 2;
    public static final int ACTIVITY_STATE_PAUSED = 1;
    public static final int ACTIVITY_STATE_RESUMED = 0;
    private static final String APPS_MEMC_TOAST_STATUS = "apps_memc_toast_status";
    private static final String APPS_NR_TOAST_STATUS = "apps_nr_toast_status";
    private static final String APPS_SDR2HDR_TOAST_STATUS = "apps_sdr2hdr_toast_status";
    private static final String BACKUP_DISPLAY_IC_FILE_PATH = "/data/bbkcore/vivo_displayic_policy.xml";
    private static final String CALLBACK_EVENT_TYPE = "callback_event_type";
    private static final String CALLBACK_SET_FRAMEWORK_RESULT = "set_framework_result";
    private static final String CALLBACK_UPDATE_USECASE_ID = "update_usecase_id";
    private static final String CALLBACK_UPDATE_USECASE_RESULT = "update_usecase_result";
    private static final String CALLBACK_UPDATE_USECASE_STATUS = "update_usecase_status";
    private static final String DEFAULT_DISPLAY_IC_FILE_PATH = "/system/etc/vivo_displayic_policy.xml";
    private static final String DISPLAY_ENHANCE_GAME_MEMC_ACTIVATED = "gamecube_memc_effective";
    private static final String DISPLAY_ENHANCE_GAME_SDR2HDR_ACTIVATED = "gamecube_hawkeye_effective";
    private static final int GAME_BYPASS_TYPE = 56;
    private static final int GAME_LDSR_TYPE = 9;
    private static final int GAME_MEMC_TYPE = 258;
    private static final int GAME_SDR2HDR_TYPE = 8;
    private static final String IC_POWER_STATUS = "ic_power_status";
    private static final String INIT_MAIN_SWITCH_SETTING = "init_main_switch_setting";
    private static final String MEMC_APPS_SWITCH_SETTING = "memc_apps_switch_setting";
    private static final String MEMC_MAIN_SWITCH_SETTING = "memc_main_switch_setting";
    private static final String MEMC_USER_SWITCH_SETTING = "memc_user_switch_setting";
    private static final int MESSAGE_ACTIVITY_STATUS = 100;
    private static final int MESSAGE_CPU_HANG = 107;
    private static final int MESSAGE_CPU_HANG_2PASS = 115;
    private static final int MESSAGE_DANMAKU_CHANGE = 116;
    private static final int MESSAGE_DANMAKU_CLOSE_TIME_OUT = 117;
    private static final int MESSAGE_GAME_EFFECTIVE = 111;
    private static final int MESSAGE_HW_RESET_COMPLETE = 108;
    private static final int MESSAGE_MINISCREEN_MODE = 114;
    private static final int MESSAGE_MULTI_WINDOW_CHANGE = 112;
    private static final int MESSAGE_SEND_COMMAND = 113;
    private static final int MESSAGE_SURFACEVIEW_CHANGE = 103;
    private static final int MESSAGE_UI_VISIBLE_CHANGE = 104;
    private static final int MSG_SET_DISPLAY_MODE = 3;
    private static final int MSG_SET_MEMC_MODE = 1;
    private static final int MSG_SET_SDR2HDR_MODE = 2;
    private static final String NR_APPS_SWITCH_SETTING = "nr_apps_switch_setting";
    private static final String NR_MAIN_SWITCH_SETTING = "nr_main_switch_setting";
    public static final int POWER_TYPE_LOW = 2;
    public static final int POWER_TYPE_MONSTER = 5;
    private static final int SCREEN_COLOR_MODE_BRIGHT = 2;
    private static final int SCREEN_COLOR_MODE_PROFESSIONAL = 1;
    private static final int SCREEN_COLOR_MODE_PROFESSIONAL_P3 = 9;
    private static final int SCREEN_COLOR_MODE_PROFESSIONAL_SRGB = 7;
    private static final int SCREEN_COLOR_MODE_STANDARD = 0;
    private static final String SDR2HDR_APPS_SWITCH_SETTING = "sdr2hdr_apps_switch_setting";
    private static final String SDR2HDR_MAIN_SWITCH_SETTING = "sdr2hdr_main_switch_setting";
    private static final int SF_GET_FRAMERATEHELPER_FPS = 110008;
    private static final String SPLIT_PANEL_MODE_CHANGE_URI = "in_multi_window";
    static final String TAG = "NovaUsecaseControllerV1";
    public static final int USECASE_EXECUTE_TIME_OUT = 0;
    private boolean ENABLE_IC;
    private ActivityTaskManagerService mAtms;
    private AudioManager mAudioManager;
    private Handler mCallbackHandler;
    private HandlerThread mCallbackHandlerThread;
    private Context mContext;
    private VisdisplaySetting.FrameworkInfo mCpuHangFrameworkInfo;
    private VisdisplaySetting.UsecaseInfo mCpuHangUsecaseInfo;
    private VisdisplaySetting.FrameworkInfo mCurFrameworkInfo;
    private VisdisplaySetting.UsecaseInfo mCurUsecaseInfo;
    private Thread mDanmakuThread;
    private DataReportNova mDataReportNova;
    private Display mDisplay;
    private DisplayEnhanceNovaWhiteList mDisplayEnhanceNovaWhiteList;
    private DisplayManager mDisplayManager;
    private CountDownLatch mFpsLatch;
    private Handler mHandler;
    private HandlerThread mHandlerThread;
    private int mIsVideoFullScreen;
    private int mIsVideoLandscape;
    private KeyguardManager mKeyguardManager;
    private VisdisplaySetting.FrameworkInfo mLastFrameworkInfo;
    private VisdisplaySetting.UsecaseInfo mLastUsecaseInfo;
    private final ContentObserver mMiniScreenStatusObserver;
    private final ContentObserver mSDR2HDRObserver;
    private int mTx1Format;
    private CountDownLatch mUsecaseLatch;
    private VisdisplaySetting mVisdisplaySetting;
    private VivoDispColor mVivoDispColor;
    private DisplayObserver sDisplayObserver;
    private static boolean DEBUG = SystemProperties.getBoolean(LcmProperty.DISPLAYIC_DEBUG, true);
    private static final String BBK_PRODUCT_MODEL = SystemProperties.get("ro.vivo.product.model");
    private static final String PLATFORM_INFO = SystemProperties.get(ISystemPropKey.PRODUCT_SOLUTION, "unknown");
    public static final Uri URI_TEST_TEMP_CHANGE = Settings.Global.getUriFor("setting_for_tempure_limit");
    public static final Uri URI_TEST_DANMAKU_CHANGE = Settings.Global.getUriFor("nova_video_memc_hasdanmaku");
    public static final Uri URI_SUP_POWER_SAVE_TYPE = Settings.Secure.getUriFor(SystemState.POWER_SAVE_STATE_TYPE);
    private final Object mUsecaseLock = new Object();
    private int TEMPERATURE_MAX = 99;
    private HashMap<String, HashMap<String, DisplayEnhanceNovaWhiteList.PackageCtrlInfo>> mPackageWhiteListMap = new HashMap<>();
    private final HashMap<String, HashMap<IBinder, RemoteCallbackWrapper>> mIcCallbackList = new HashMap<>();
    private int mTemperature = 18;
    private ContentResolver mContentResolver = null;
    private boolean mIsMultWindow = false;
    private boolean mIsMiniScreenMode = false;
    private boolean mNeedReleaseFps = false;
    private int mAccquireFps = -1;
    private int mRequestFpsConfigBits = -1;
    private int mActiveConfigBits = -1;
    private GameEnhanceState mGameEnhanceState = null;
    private boolean mDisableApSharpness = false;
    private long mHandle = -1;
    private long mTimeStartMemc = 0;
    private int mCategory = -1;
    private int mCurUsecaseId = -1;
    private boolean mHasDanmaku = false;
    private volatile boolean mStopListenFps = false;
    private int mLastFrameCount = 0;
    private int mMemcMinFps = 33;
    private int mMemcMaxFps = 55;
    private int mMemcFrameDelay = 4;
    private boolean mIsVideoPlaying = true;
    private List<String> mPlayingAppList = new ArrayList();
    private List<String> mUidList = new ArrayList();
    private HashMap<Integer, String> mMusicUidMap = new HashMap<>();
    private List<Integer> mTempFrameRateList = new ArrayList();
    private Map<String, Bundle> mAppCommandMap = new LinkedHashMap();
    private String mCurrentResumedActivityName = "";
    private DisplayEnhanceToast mDisplayEnhanceToast = null;
    private DisplayMetrics mDisplayMetrics = new DisplayMetrics();
    private int mScreenWidth = 1080;
    private int mScreenHeight = 1920;
    private int mUiVisible = 0;
    private int mBarrageVisible = 0;
    private boolean mIsVideo60Fps = false;
    private int mMemcMode = 0;
    private int mDisplayMode = 1;
    private int mSdr2HdrMode = 2;
    private int mMemcMainSwitchState = 0;
    private int mSdr2hdrMainSwitchState = 0;
    private int mNrMainSwitchState = 0;
    private int mGameSdr2hdrLevel = 0;
    private int mGameLdsr = 0;
    private boolean mGameFpsChanged = false;
    private boolean mIsGameAnalogBypass = false;
    private int mDisplayStatus = -1;
    private String mIcVersion = "";
    private int mGlobalFps = 60;
    private int mResetTemperature = 0;
    private boolean mSkipReleaseFpsInAb = false;
    private boolean mIsControllerByApp = false;
    private ApplicationPackageObserver mAppObserver = null;
    private VivoColorModeController mVivoColorModeController = null;
    private VivoColorManagerService mVivoColorManager = null;
    private int mCurrentColorMode = -1;
    private String mLastCalledPkg = "";
    private String mLastCalledMethod = "";
    private int mRx0_Resolution = 61104;
    private int mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_FHD_PLUS;
    private int mRx1_Resolution = 61120;
    private int mTx1_Resolution = VisdisplaySetting.EN_Tx1_Resolution_FHD_PLUS;
    private int mTx0_FrameRate = 60993;
    private final DisplayManager.DisplayListener mDisplayListener = new DisplayManager.DisplayListener() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1.1
        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            if (NovaUsecaseControllerV1.this.mDisplay == null) {
                return;
            }
            VSlog.e(NovaUsecaseControllerV1.TAG, "onDisplayChanged displayId:" + displayId + " cur displayId = " + NovaUsecaseControllerV1.this.mDisplay.getDisplayId());
            if (displayId == NovaUsecaseControllerV1.this.mDisplay.getDisplayId()) {
                if (NovaUsecaseControllerV1.this.mDisplay.getState() == 1) {
                    synchronized (NovaUsecaseControllerV1.this.mBlastScList) {
                        NovaUsecaseControllerV1.this.mBlastScList.clear();
                    }
                    NovaUsecaseControllerV1.this.stopMonitorThread();
                    if (!NovaUsecaseControllerV1.this.isAnalogBypass()) {
                        NovaUsecaseControllerV1.this.setAnalogBypassUseCaseLocked("screen off");
                        NovaUsecaseControllerV1.this.releaseFpsSafely("screen off");
                    }
                    if (NovaUsecaseControllerV1.this.mDisplayStatus != NovaUsecaseControllerV1.this.mDisplay.getState()) {
                        VSlog.e(NovaUsecaseControllerV1.TAG, "onDisplayChanged displayId:" + displayId + " STATE_OFF ");
                        NovaUsecaseControllerV1.this.mVisdisplaySetting.enableWatchdog(0);
                    }
                } else if (NovaUsecaseControllerV1.this.mDisplay.getState() == 2 && NovaUsecaseControllerV1.this.mDisplayStatus != NovaUsecaseControllerV1.this.mDisplay.getState()) {
                    VSlog.e(NovaUsecaseControllerV1.TAG, "onDisplayChanged displayId:" + displayId + " STATE_ON ");
                    NovaUsecaseControllerV1.this.mVisdisplaySetting.enableWatchdog(1);
                }
                NovaUsecaseControllerV1.this.mDisplayStatus = NovaUsecaseControllerV1.this.mDisplay.getState();
            }
        }
    };
    private VisdisplaySetting.OnEventListener mICListener = new VisdisplaySetting.OnEventListener() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1.4
        @Override // com.novatek.visdisplay.VisdisplaySetting.OnEventListener
        public void onEvent(VisdisplaySetting vis, int what, int arg1, int arg2, String arg3) {
            Message msg = NovaUsecaseControllerV1.this.mHandler.obtainMessage();
            switch (what) {
                case VisdisplaySetting.EVENT_ID_UI_DETECTION /* 60417 */:
                    if (!NovaUsecaseControllerV1.this.isGameInForeground()) {
                        NovaUsecaseControllerV1.this.mUiVisible = NovaUsecaseControllerV1.this.mBarrageVisible | arg1;
                        VSlog.i(NovaUsecaseControllerV1.TAG, "VisdisplaySetting.OnEventListener: UI " + what + " arg1 = " + arg1 + " arg2 = " + arg2 + " arg3 = " + arg3 + " mUiVisible = " + NovaUsecaseControllerV1.this.mUiVisible + " mBarrageVisible = " + NovaUsecaseControllerV1.this.mBarrageVisible);
                        msg.what = 104;
                        NovaUsecaseControllerV1.this.removeMessage(104);
                        NovaUsecaseControllerV1.this.mHandler.sendMessageDelayed(msg, 200L);
                        break;
                    }
                    break;
                case VisdisplaySetting.EVENT_ID_HW_RESET_COMPLETE /* 60418 */:
                    NovaUsecaseControllerV1.this.handleEsdRecovery(VisdisplaySetting.EVENT_ID_HW_RESET_COMPLETE);
                    break;
                case VisdisplaySetting.EVENT_ID_BARRAGE_DETECTION /* 60419 */:
                    if (!NovaUsecaseControllerV1.this.isGameInForeground()) {
                        NovaUsecaseControllerV1.this.mBarrageVisible = arg1;
                        NovaUsecaseControllerV1.this.mUiVisible |= arg1;
                        VSlog.i(NovaUsecaseControllerV1.TAG, "VisdisplaySetting.OnEventListener: Barrage " + what + " arg1 = " + arg1 + " arg2 =" + arg2 + " arg3 = " + arg3 + " mUiVisible = " + NovaUsecaseControllerV1.this.mUiVisible + " mBarrageVisible = " + NovaUsecaseControllerV1.this.mBarrageVisible);
                        msg.what = 104;
                        NovaUsecaseControllerV1.this.removeMessage(104);
                        NovaUsecaseControllerV1.this.mHandler.sendMessageDelayed(msg, 200L);
                        break;
                    }
                    break;
                case VisdisplaySetting.EVENT_ID_FRAMERATE_DETECTION /* 60420 */:
                    VSlog.i(NovaUsecaseControllerV1.TAG, "FRAMERATE_DETECTION " + what + " arg1  = " + arg1 + " arg2 = " + arg2);
                    if (NovaUsecaseControllerV1.this.mCurrentResumedActivityName != null) {
                        NovaUsecaseControllerV1.this.computeFrameRate(arg1);
                        break;
                    }
                    break;
                case VisdisplaySetting.EVENT_ID_CPU_HANG /* 60421 */:
                    msg.what = 107;
                    NovaUsecaseControllerV1.this.removeMessage(107);
                    NovaUsecaseControllerV1.this.mHandler.sendMessageDelayed(msg, 0L);
                    NovaUsecaseControllerV1.this.handleEsdRecovery(VisdisplaySetting.EVENT_ID_CPU_HANG);
                    break;
                case VisdisplaySetting.EVENT_ID_USECASE_DETECTION_START /* 60425 */:
                    NovaUsecaseControllerV1.this.handleSetUsecaseCallback(arg1, arg2, VisdisplaySetting.EVENT_ID_USECASE_DETECTION_START);
                    break;
                case VisdisplaySetting.EVENT_ID_USECASE_DETECTION_FINISH /* 60426 */:
                    NovaUsecaseControllerV1.this.handleSetUsecaseCallback(arg1, arg2, VisdisplaySetting.EVENT_ID_USECASE_DETECTION_FINISH);
                    try {
                        VSlog.i(NovaUsecaseControllerV1.TAG, "EVENT_ID_USECASE_DETECTION_FINISH  arg1  = " + arg1 + " arg2 = " + arg2);
                        if ((NovaUsecaseControllerV1.this.mCurUsecaseInfo == null || arg2 == NovaUsecaseControllerV1.this.mCurUsecaseInfo.mUsecaseID) && NovaUsecaseControllerV1.this.mUsecaseLatch != null) {
                            NovaUsecaseControllerV1.this.mUsecaseLatch.countDown();
                        }
                        if (arg1 == 0) {
                            NovaUsecaseControllerV1.this.mCurUsecaseId = arg2;
                            break;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        return;
                    }
                    break;
                case VisdisplaySetting.EVENT_ID_VIDEO_LOCATION /* 60427 */:
                    VSlog.i(NovaUsecaseControllerV1.TAG, "VisdisplaySetting.OnEventListener: location " + what + " arg1 " + arg1 + " arg2 " + arg2 + " arg3 = " + arg3);
                    break;
                case VisdisplaySetting.EVENT_ID_CPU_HANG_2PASS /* 60433 */:
                    msg.what = 115;
                    NovaUsecaseControllerV1.this.removeMessage(115);
                    NovaUsecaseControllerV1.this.mHandler.sendMessageDelayed(msg, 0L);
                    NovaUsecaseControllerV1.this.handleEsdRecovery(VisdisplaySetting.EVENT_ID_CPU_HANG_2PASS);
                    break;
            }
        }
    };
    private int mGameClientPid = -1;
    private int mGameFpsFlags = -1;
    private int mGameFpsFlag1 = -1;
    private int mGameFpsFlag2 = -1;
    private int mGameMemcFps = -1;
    private int mGameMemcDfps = -1;
    private int mGameMemcTargetFps = -1;
    private int mGameAccquireFps = -1;
    private HashMap<String, Rect> mBlastScList = new HashMap<>();

    /* JADX INFO: Access modifiers changed from: private */
    public int isGameSdr2hdrEnable() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), DISPLAY_ENHANCE_GAME_SDR2HDR_ACTIVATED, 0, -2);
    }

    private void setGameMemcFps(int targetFps) {
        Settings.System.putIntForUser(this.mContext.getContentResolver(), DISPLAY_ENHANCE_GAME_MEMC_ACTIVATED, targetFps, -2);
    }

    private int getGameMemcFps() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), DISPLAY_ENHANCE_GAME_MEMC_ACTIVATED, 0, -2);
    }

    public NovaUsecaseControllerV1(ActivityTaskManagerService atm, Context context) {
        this.ENABLE_IC = false;
        this.mTx1Format = VisdisplaySetting.EN_Tx1_Format_YUV422_8BIT;
        this.mDisplayEnhanceNovaWhiteList = null;
        this.mSDR2HDRObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) {
                try {
                    VSlog.e(NovaUsecaseControllerV1.TAG, "onChange: mGameSdr2hdrLevel:" + NovaUsecaseControllerV1.this.mGameSdr2hdrLevel + " isActivated = " + NovaUsecaseControllerV1.this.isGameSdr2hdrEnable());
                    NovaUsecaseControllerV1.this.isGameSdr2hdrEnable();
                    int unused = NovaUsecaseControllerV1.this.mGameSdr2hdrLevel;
                } catch (Exception e) {
                    VSlog.e(NovaUsecaseControllerV1.TAG, "onChange: SettingNotFoundException:" + e.getMessage());
                }
            }
        };
        this.mMiniScreenStatusObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1.3
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) {
                try {
                    ContentResolver resolver = NovaUsecaseControllerV1.this.mContext.getContentResolver();
                    NovaUsecaseControllerV1.this.mIsMiniScreenMode = Settings.System.getIntForUser(resolver, "minscreen_state_switch", 0, -2) == 1;
                    VSlog.d(NovaUsecaseControllerV1.TAG, "onChange: mIsMiniScreenMode :" + NovaUsecaseControllerV1.this.mIsMiniScreenMode);
                    if (NovaUsecaseControllerV1.this.mIsMiniScreenMode) {
                        Message msg = NovaUsecaseControllerV1.this.mHandler.obtainMessage();
                        msg.what = 114;
                        NovaUsecaseControllerV1.this.mHandler.sendMessageDelayed(msg, 0L);
                    }
                } catch (Exception e) {
                    VSlog.e(NovaUsecaseControllerV1.TAG, "onChange: SettingNotFoundException:" + e.getMessage());
                }
            }
        };
        this.mAtms = atm;
        this.mContext = context;
        this.mVisdisplaySetting = new VisdisplaySetting(context);
        this.ENABLE_IC = isNovaAvailable() && SystemProperties.getBoolean(LcmProperty.DISPLAYIC_ENABLE, true);
        VSlog.d(TAG, "init NovaUsecaseControllerV1 isNovaAvailable = " + isNovaAvailable() + "， ENABLE_IC = " + this.ENABLE_IC);
        if (this.ENABLE_IC) {
            if ("SAMSUNG".equals(PLATFORM_INFO)) {
                this.mTx1Format = VisdisplaySetting.EN_Tx1_Format_YUV420_8BIT;
            }
            this.mHandlerThread = new HandlerThread(TAG, 0);
            this.mHandlerThread.start();
            this.mCallbackHandlerThread = new HandlerThread("NovaDisplay_Callback", 0);
            this.mCallbackHandlerThread.start();
            this.mHandler = new UsecaseHandler(this.mHandlerThread.getLooper());
            this.mCallbackHandler = new UsecaseHandler(this.mCallbackHandlerThread.getLooper());
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
            this.mDisplayEnhanceNovaWhiteList = DisplayEnhanceNovaWhiteList.getInstance(context);
            VivoDisplayEnhanceManagerService.registerPowerTempListener(this);
        }
    }

    public void init() {
        if (this.ENABLE_IC) {
            this.mDisplayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
            this.mCallbackHandler.post(new Runnable() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$init$0();
                }
            });
            this.mDisplay = this.mDisplayManager.getDisplay(0);
            this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() throws IOException {
                    this.f$0.lambda$init$1();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$init$0() {
        this.mDisplayManager.registerDisplayListener(this.mDisplayListener, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$init$1() throws IOException {
        this.mVivoDispColor = VivoDispColor.getInstance(this.mContext);
        this.sDisplayObserver = new DisplayObserver(this.mCallbackHandler);
        this.mDisplayEnhanceNovaWhiteList.loadWhiteListFormDisk();
        this.mAppObserver = ApplicationPackageObserver.getInstance(this.mContext);
        registerSplitScreenModeObserver();
        this.mPackageWhiteListMap = this.mDisplayEnhanceNovaWhiteList.mPackageWhiteListMap;
        this.mGameMemcFps = getGameMemcFps();
        getMainSwitchState();
        this.mDataReportNova = new DataReportNova(this.mHandler);
        this.mDisplayEnhanceToast = DisplayEnhanceToast.getInstance(this.mContext);
        this.mDisplayEnhanceToast.initToastStatus(this.mDisplayEnhanceNovaWhiteList.mToastMap);
        SystemProperties.set(LcmProperty.DISPLAYIC_SUPPORT, LcmProperty.DEFAULT_DISPLAYIC_SUPPORT);
        this.mIcVersion = SystemProperties.get(LcmProperty.VIVO_NOVA_DISPLAY_VER, "NT72325_IC1.0_V2.0");
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(DISPLAY_ENHANCE_GAME_SDR2HDR_ACTIVATED), false, this.mSDR2HDRObserver, -1);
        setOnEventlistener(this.mICListener);
        setAnalogBypassUseCaseLocked("init");
        ContentObserver mSettingsObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1.5
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange, Uri uri) throws Settings.SettingNotFoundException {
                try {
                    if (NovaUsecaseControllerV1.URI_SUP_POWER_SAVE_TYPE.equals(uri)) {
                        if (!NovaUsecaseControllerV1.this.ENABLE_IC) {
                            return;
                        }
                        if (Settings.Secure.getIntForUser(NovaUsecaseControllerV1.this.mContext.getContentResolver(), SystemState.POWER_SAVE_STATE_TYPE, 0, -2) != 1) {
                            hasdanmanku = false;
                        }
                        boolean isInSuperSaveMode = hasdanmanku;
                        VSlog.d(NovaUsecaseControllerV1.TAG, "isInSuperSaveMode = " + isInSuperSaveMode);
                        if (isInSuperSaveMode) {
                            Settings.System.putIntForUser(NovaUsecaseControllerV1.this.mContext.getContentResolver(), NovaUsecaseControllerV1.MEMC_MAIN_SWITCH_SETTING, 0, -2);
                        } else {
                            Settings.System.putIntForUser(NovaUsecaseControllerV1.this.mContext.getContentResolver(), NovaUsecaseControllerV1.MEMC_MAIN_SWITCH_SETTING, NovaUsecaseControllerV1.this.mMemcMainSwitchState, -2);
                        }
                        return;
                    }
                    if (NovaUsecaseControllerV1.URI_TEST_TEMP_CHANGE.equals(uri)) {
                        int temp = Settings.Global.getInt(NovaUsecaseControllerV1.this.mContext.getContentResolver(), "setting_for_tempure_limit");
                        VSlog.d(NovaUsecaseControllerV1.TAG, "onChange: temp = " + temp + " max = " + NovaUsecaseControllerV1.this.TEMPERATURE_MAX);
                        NovaUsecaseControllerV1.this.onTemperatureChanged(temp);
                    } else if (NovaUsecaseControllerV1.URI_TEST_DANMAKU_CHANGE.equals(uri)) {
                        String value = Settings.Global.getString(NovaUsecaseControllerV1.this.mContext.getContentResolver(), "nova_video_memc_hasdanmaku");
                        VSlog.d(NovaUsecaseControllerV1.TAG, "onChange: value = " + value);
                        String[] data = value.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                        if (data.length > 1) {
                            hasdanmanku = Integer.parseInt(data[1]) != 0;
                            NovaUsecaseControllerV1.this.mMemcMinFps = SystemProperties.getInt("debug.memc.test.minfps", 35);
                            NovaUsecaseControllerV1.this.mMemcMaxFps = SystemProperties.getInt("debug.memc.test.maxfps", 50);
                            NovaUsecaseControllerV1.this.mMemcFrameDelay = SystemProperties.getInt("debug.memc.test.delaysecond", 4);
                            NovaUsecaseControllerV1.this.notifyDanmaku(hasdanmanku, data[0]);
                        }
                    }
                } catch (Exception e) {
                    VSlog.e(NovaUsecaseControllerV1.TAG, " exception = " + e.getMessage());
                }
            }
        };
        this.mContentResolver.registerContentObserver(URI_SUP_POWER_SAVE_TYPE, false, mSettingsObserver);
        this.mContentResolver.registerContentObserver(URI_TEST_TEMP_CHANGE, false, mSettingsObserver);
        this.mContentResolver.registerContentObserver(URI_TEST_DANMAKU_CHANGE, false, mSettingsObserver);
    }

    private void selectPanelResolution() {
        Display display;
        switch (this.mGlobalFps) {
            case 60:
                this.mTx0_FrameRate = 60993;
                break;
            case 90:
                this.mTx0_FrameRate = 60994;
                break;
            case 120:
                this.mTx0_FrameRate = 60995;
                break;
            case 144:
                this.mTx0_FrameRate = 60996;
                break;
        }
        if (this.mContext == null || (display = this.mContext.getDisplay()) == null) {
            return;
        }
        display.getRealMetrics(this.mDisplayMetrics);
        int orientation = this.mContext.getResources().getConfiguration().orientation;
        if (this.mDisplayMetrics == null) {
            return;
        }
        this.mScreenWidth = this.mDisplayMetrics.widthPixels;
        this.mScreenHeight = this.mDisplayMetrics.heightPixels;
        if (this.mScreenWidth > this.mScreenHeight) {
            this.mScreenWidth = this.mDisplayMetrics.heightPixels;
            this.mScreenHeight = this.mDisplayMetrics.widthPixels;
        }
        VSlog.d(TAG, "selectPanelResolution displayMetrics = " + this.mDisplayMetrics + "  orientation = " + orientation + "  mScreenWidth = " + this.mScreenWidth + " mScreenHeight = " + this.mScreenHeight + "  product = " + BBK_PRODUCT_MODEL);
        if (!TextUtils.isEmpty(BBK_PRODUCT_MODEL) && (BBK_PRODUCT_MODEL.contains("PD2241") || BBK_PRODUCT_MODEL.contains("PD2242") || BBK_PRODUCT_MODEL.contains("PD2302") || BBK_PRODUCT_MODEL.contains("PD2309") || BBK_PRODUCT_MODEL.contains("PD2359"))) {
            this.mRx0_Resolution = 61125;
            this.mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_1260_2800;
            this.mRx1_Resolution = 61141;
            return;
        }
        if (this.mScreenWidth == 1260 && this.mScreenHeight == 2800) {
            this.mRx0_Resolution = 61125;
            this.mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_1260_2800;
            this.mRx1_Resolution = 61141;
            return;
        }
        if (this.mScreenWidth == 1916 && this.mScreenHeight == 2160) {
            this.mRx0_Resolution = 61126;
            this.mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_2160_1916;
            this.mRx1_Resolution = VisdisplaySetting.EN_Rx1_Resolution_2160_1916;
            return;
        }
        if (this.mScreenWidth == 1080 && this.mScreenHeight == 2520) {
            this.mRx0_Resolution = 61127;
            this.mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_1080_2520;
            this.mRx1_Resolution = VisdisplaySetting.EN_Rx1_Resolution_1080_2520;
            return;
        }
        if (this.mScreenWidth == 1440 && this.mScreenHeight == 3200) {
            this.mRx0_Resolution = VisdisplaySetting.EN_Rx0_Resolution_WQHD_PLUS_PLUS;
            this.mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_WQHD_PLUS_PLUS;
            this.mRx1_Resolution = 61135;
            this.mTx1_Resolution = VisdisplaySetting.EN_Tx1_Resolution_WQHD_PLUS_PLUS;
            return;
        }
        if (this.mScreenWidth == 1440 && this.mScreenHeight == 3080) {
            this.mRx0_Resolution = 61124;
            this.mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_WQHD_1440_3080;
            this.mRx1_Resolution = 61140;
            this.mTx1_Resolution = VisdisplaySetting.EN_Tx1_Resolution_WQHD_1440_3080;
            return;
        }
        if (this.mScreenWidth == 1080 && this.mScreenHeight == 2400) {
            this.mRx0_Resolution = 61120;
            this.mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_FHD_PLUS_2400;
            this.mRx1_Resolution = 61136;
            this.mTx1_Resolution = VisdisplaySetting.EN_Tx1_Resolution_FHD_PLUS_2400;
            return;
        }
        if (this.mScreenWidth == 1080 && this.mScreenHeight == 2310) {
            this.mRx0_Resolution = 61123;
            this.mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_FHD_PLUS_2310;
            this.mRx1_Resolution = 61139;
            this.mTx1_Resolution = VisdisplaySetting.EN_Tx1_Resolution_FHD_PLUS_2310;
            return;
        }
        if (this.mScreenWidth == 1080) {
            this.mRx0_Resolution = 61104;
            this.mTx0_Resolution = VisdisplaySetting.EN_Tx0_Resolution_FHD_PLUS;
            this.mRx1_Resolution = 61120;
            this.mTx1_Resolution = VisdisplaySetting.EN_Tx1_Resolution_FHD_PLUS;
        }
    }

    private int selectPanelResolutionV3() {
        Display display;
        if (this.mContext == null || (display = this.mContext.getDisplay()) == null) {
            return 1;
        }
        display.getRealMetrics(this.mDisplayMetrics);
        int orientation = this.mContext.getResources().getConfiguration().orientation;
        if (this.mDisplayMetrics == null) {
            return 1;
        }
        if (orientation == 2) {
            this.mScreenWidth = this.mDisplayMetrics.heightPixels;
            this.mScreenHeight = this.mDisplayMetrics.widthPixels;
        } else {
            this.mScreenWidth = this.mDisplayMetrics.widthPixels;
            this.mScreenHeight = this.mDisplayMetrics.heightPixels;
        }
        VSlog.d(TAG, "selectPanelResolution displayMetrics = " + this.mDisplayMetrics + "  orientation = " + orientation + "  mScreenWidth = " + this.mScreenWidth + " mScreenHeight = " + this.mScreenHeight);
        if ((this.mScreenWidth == 1080 && this.mScreenHeight == 2400) || (this.mScreenWidth == 1440 && this.mScreenHeight == 3200)) {
            return 1;
        }
        if (this.mScreenWidth == 1080 && this.mScreenHeight == 2400) {
            return 2;
        }
        if (this.mScreenWidth == 1260 && this.mScreenHeight == 2800) {
            return 3;
        }
        if (this.mScreenWidth == 1080 && this.mScreenHeight == 2520) {
            return 4;
        }
        return (this.mScreenWidth == 1916 && this.mScreenHeight == 2160) ? 5 : 1;
    }

    private void getMainSwitchState() {
        this.mMemcMainSwitchState = Settings.System.getIntForUser(this.mContext.getContentResolver(), MEMC_USER_SWITCH_SETTING, 0, -2);
        this.mSdr2hdrMainSwitchState = Settings.System.getIntForUser(this.mContext.getContentResolver(), SDR2HDR_MAIN_SWITCH_SETTING, 0, -2);
        this.mNrMainSwitchState = Settings.System.getIntForUser(this.mContext.getContentResolver(), NR_MAIN_SWITCH_SETTING, 0, -2);
    }

    private final class UsecaseHandler extends Handler {
        public UsecaseHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws Throwable {
            int status = msg.what;
            switch (status) {
                case 100:
                    NovaUsecaseControllerV1.this.handleActivityState(msg);
                    break;
                case 103:
                    String pkgName = (String) msg.obj;
                    NovaUsecaseControllerV1.this.computeUsecaseForVideo(pkgName, "surfaceview change");
                    if (NovaUsecaseControllerV1.this.isVideoMemcEnable() && NovaUsecaseControllerV1.this.mBlastScList.size() > 0 && NovaUsecaseControllerV1.this.mVisdisplaySetting.getUsecaseID() != 61092) {
                        if (NovaUsecaseControllerV1.this.blockPowerStatusSuccee()) {
                            NovaUsecaseControllerV1.this.computeUsecaseForVideo(pkgName, "retry surfaceview change");
                        }
                        VSlog.e(NovaUsecaseControllerV1.TAG, "retry surfaceview change ic_power status = " + NovaUsecaseControllerV1.this.mVisdisplaySetting.getPowerStatus());
                        break;
                    }
                    break;
                case 104:
                    NovaUsecaseControllerV1.this.handleUiVisibleChange(msg);
                    break;
                case 107:
                    NovaUsecaseControllerV1.this.handleCpuHang();
                    break;
                case 108:
                    NovaUsecaseControllerV1.this.handleHwResetComplete();
                    break;
                case 113:
                    try {
                        NovaUsecaseControllerV1.this.handleAppCommand(msg);
                        break;
                    } catch (Exception e) {
                        VSlog.d(NovaUsecaseControllerV1.TAG, "handleAppCommand error!");
                        e.printStackTrace();
                        return;
                    }
                case 115:
                    NovaUsecaseControllerV1.this.handleCpuHang2Pass();
                    break;
                case 116:
                    NovaUsecaseControllerV1.this.computeUsecaseForVideo((String) msg.obj, "danmaku change");
                    break;
                case 117:
                    NovaUsecaseControllerV1.this.computeUsecaseForVideo((String) msg.obj, "danmaku close timeout");
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void removeMessage(int flag) {
        if (this.mHandler.hasMessages(flag)) {
            this.mHandler.removeMessages(flag);
        }
    }

    private void handleRecentAnimation(boolean isStart) {
        String currentResumedPackageName = getPkgNameFromComp(this.mCurrentResumedActivityName);
        DisplayEnhanceNovaWhiteList.PackageCtrlInfo pkgCtrlInfo = getPackageCtrlInfo(currentResumedPackageName, this.mCurrentResumedActivityName);
        if ((pkgCtrlInfo == null || pkgCtrlInfo.control_by_app != 1) && isStart) {
            setAnalogBypassUseCaseLocked("recent animation start");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void computeFrameRate(int fps) {
        if (fps > 55 && this.mTempFrameRateList.size() < 3) {
            this.mTempFrameRateList.add(Integer.valueOf(fps));
            if (this.mTempFrameRateList.size() >= 3) {
                this.mIsVideo60Fps = true;
                return;
            }
            return;
        }
        if (this.mTempFrameRateList.size() > 0 && this.mTempFrameRateList.size() < 3) {
            this.mTempFrameRateList.clear();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleHwResetComplete() throws RemoteException {
        VSlog.d(TAG, "handleHwResetComplete currentResumed = " + this.mCurrentResumedActivityName);
        if (this.mCurrentResumedActivityName != null && setUsecsaeInfoLocked(this.mCpuHangUsecaseInfo, "HW reset complete") == 0) {
            setFrameworkInfo(this.mCpuHangFrameworkInfo);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCpuHang() {
        VSlog.d(TAG, "handleCpuHang! ");
        setAnalogBypassUseCaseLocked("cpu hang");
        this.mVisdisplaySetting.resetHW();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCpuHang2Pass() {
        VSlog.d(TAG, "handleCpuHang2Pass! ");
        this.mVisdisplaySetting.resetHW();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleUiVisibleChange(Message msg) {
        VSlog.d(TAG, "handleUiVisibleChange UiVisible = " + msg.arg1 + ",currentResumed = " + this.mCurrentResumedActivityName);
        if (!this.ENABLE_IC || this.mCurrentResumedActivityName == null) {
            return;
        }
        if (this.mDisplay != null && this.mDisplay.getState() == 1) {
            return;
        }
        getForegroundAppPackageName();
    }

    private DisplayEnhanceNovaWhiteList.PackageCtrlInfo getPackageCtrlInfo(String packageName, String activityName) {
        HashMap<String, DisplayEnhanceNovaWhiteList.PackageCtrlInfo> activityList = this.mPackageWhiteListMap.get(packageName);
        if (activityList == null) {
            return null;
        }
        DisplayEnhanceNovaWhiteList.PackageCtrlInfo pkgCtrlInfo = activityList.get(activityName);
        return pkgCtrlInfo;
    }

    private String getTopActivityPackageName() {
        String topPackageName = "";
        try {
            ActivityTaskManager.RootTaskInfo stackInfo = this.mAtms.getFocusedRootTaskInfo();
            if (stackInfo == null) {
                VSlog.w(TAG, "runningTaskInfos == null");
            } else {
                ComponentName cn = stackInfo.topActivity;
                topPackageName = cn.getPackageName();
            }
            VSlog.i(TAG, "getTopActivityPackageName = " + topPackageName);
        } catch (Exception e) {
            VSlog.i(TAG, "am.getFocusedStackInfo failed " + e);
        }
        return topPackageName;
    }

    private String getTopActivityName() {
        String topActivityName = "";
        try {
            ActivityTaskManager.RootTaskInfo stackInfo = this.mAtms.getFocusedRootTaskInfo();
            if (stackInfo == null) {
                VSlog.w(TAG, "runningTaskInfos == null");
            } else {
                ComponentName cn = stackInfo.topActivity;
                topActivityName = cn.getShortClassName();
            }
            VSlog.i(TAG, "getTopActivityName = " + topActivityName);
        } catch (Exception e) {
            VSlog.i(TAG, "am.getFocusedStackInfo failed " + e);
        }
        return topActivityName;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleActivityState(Message msg) throws InterruptedException, RemoteException {
        if (this.mAudioManager == null) {
            this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
        }
        int state = msg.arg1;
        String name = (String) msg.obj;
        String topPackageName = getTopActivityPackageName();
        String topActivityName = getflattenString(topPackageName, getTopActivityName());
        String currentResumedPackageName = getPkgNameFromComp(this.mCurrentResumedActivityName);
        DisplayEnhanceNovaWhiteList.PackageCtrlInfo pkgCtrlInfo = getPackageCtrlInfo(currentResumedPackageName, this.mCurrentResumedActivityName);
        VSlog.d(TAG, "onForegroundActivityChanged: name=" + name + ", state=" + state + " topPackageName = " + topPackageName + " topActivityName = " + topActivityName + " pkgCtrlInfo = " + pkgCtrlInfo + " Enhance.enable = " + (this.mGameEnhanceState != null ? Boolean.valueOf(this.mGameEnhanceState.enable) : "false"));
        if (topPackageName == null || topActivityName == null) {
            return;
        }
        if (DEBUG) {
            VSlog.d(TAG, " activity state change state = " + state + " topPackageName = " + topPackageName + " resumedActivity = " + topActivityName);
        }
        switch (state) {
            case 0:
                if ((pkgCtrlInfo == null || pkgCtrlInfo.control_by_app != 1 || !topActivityName.equals(this.mCurrentResumedActivityName)) && topActivityName.equals(this.mCurrentResumedActivityName) && this.mGameMemcFps == 0 && this.mGameEnhanceState == null) {
                    setAnalogBypassUseCaseLocked("activity paused");
                    this.mCurrentResumedActivityName = "";
                    releaseFpsSafely("activity paused");
                    return;
                }
                return;
            case 1:
                this.mCurrentResumedActivityName = topActivityName;
                if (isLauncher(topPackageName)) {
                    synchronized (this.mBlastScList) {
                        this.mBlastScList.clear();
                    }
                    stopMonitorThread();
                }
                if (this.mBlastScList.size() > 0 && checkPackageEnable(topPackageName) && isAnalogBypass()) {
                    computeUsecaseForVideo(topPackageName, "resume activity");
                    return;
                }
                if (pkgCtrlInfo != null && pkgCtrlInfo.control_by_app == 1 && !checkPackageEnable(topPackageName)) {
                    if (isAnalogBypass()) {
                        releaseFpsSafely("resume other activity");
                        return;
                    } else {
                        this.mNeedReleaseFps = true;
                        return;
                    }
                }
                if (!checkPackageEnable(topPackageName) && this.mGameEnhanceState == null) {
                    if (!isAnalogBypass()) {
                        setAnalogBypassUseCaseLocked("resume other activity");
                    }
                    releaseFpsSafely("resume other activity");
                    this.mIsVideoFullScreen = 0;
                    return;
                }
                return;
            default:
                return;
        }
    }

    private void computeUsecaseForGame(String reason) throws Throwable {
        int sdr2hdrLevel;
        int memcLevel;
        int tx0_framerate;
        int colorMode;
        int usecaseID;
        if (!this.ENABLE_IC) {
            return;
        }
        VSlog.d(TAG, "computeUsecaseForGame mGameMemcFps = " + this.mGameMemcFps + ", mGameSdr2hdrLevel = " + this.mGameSdr2hdrLevel + ", mGameFpsChanged = " + this.mGameFpsChanged + ", multiWindow = " + this.mIsMultWindow + ", pinedMode = " + hasPinedMode());
        if ((this.mIsMultWindow || isTVmode() || hasPinedMode()) && this.mGameMemcFps != 0) {
            setAnalogBypassUseCaseLocked("in multi window");
            return;
        }
        this.mIsVideoFullScreen = 1;
        if (this.mGameSdr2hdrLevel == 0) {
            sdr2hdrLevel = 0;
        } else {
            int sdr2hdrLevel2 = this.mGameSdr2hdrLevel;
            sdr2hdrLevel = sdr2hdrLevel2;
        }
        if (this.mIsGameAnalogBypass) {
            memcLevel = 0;
            tx0_framerate = 60993;
        } else if (this.mGameMemcFps == 0) {
            int tx0_framerate2 = this.mCurUsecaseInfo == null ? 60993 : this.mCurUsecaseInfo.mTx0Framerate;
            memcLevel = 0;
            tx0_framerate = tx0_framerate2;
        } else if (this.mGameMemcFps == 30 || this.mGameMemcTargetFps == 60) {
            memcLevel = 61154;
            tx0_framerate = 60993;
        } else if (this.mGameMemcFps == 45 || this.mGameMemcTargetFps == 90) {
            memcLevel = 61154;
            tx0_framerate = 60994;
        } else if (this.mGameMemcFps == 60 || this.mGameMemcTargetFps == 120) {
            memcLevel = 61154;
            tx0_framerate = 60995;
        } else if (this.mGameMemcFps == 48 || this.mGameMemcTargetFps == 144 || this.mGameMemcFps == 72 || this.mGameMemcTargetFps == 144) {
            memcLevel = 61154;
            tx0_framerate = 60996;
        } else {
            memcLevel = 61154;
            tx0_framerate = 60993;
        }
        if (memcLevel == 0 && this.mGameEnhanceState != null && this.mGameEnhanceState.enable) {
            if (this.mVivoDispColor != null) {
                VSlog.d(TAG, "setSharpnessAndPartialUpdate SHARPNESS_STATE_OFF DISP_STATE_OFF");
                this.mVivoDispColor.updateDispStateForNovaIc(1, 1);
            }
            setDigitalBypassUseCaseLocked(reason);
            return;
        }
        if (this.mGameEnhanceState != null && this.mGameEnhanceState.enable) {
            colorMode = 60849;
        } else {
            colorMode = 60848;
        }
        if (sdr2hdrLevel == 0 && 0 == 0 && memcLevel == 0 && 0 == 0) {
            setAnalogBypassUseCaseLocked("all effect disable");
            return;
        }
        if (sdr2hdrLevel != 0 && 0 == 0 && memcLevel == 0 && 0 == 0) {
            usecaseID = 61089;
        } else {
            usecaseID = 61092;
        }
        selectPanelResolution();
        if (this.mVivoDispColor != null) {
            VSlog.d(TAG, "setSharpnessAndPartialUpdate SHARPNESS_STATE_OFF DISP_STATE_OFF");
            this.mVivoDispColor.updateDispStateForNovaIc(1, 1);
        }
        this.mCategory = 1;
        setUseCaseLocked(usecaseID, this.mRx0_Resolution, VisdisplaySetting.EN_Rx0_Format_RGB888, this.mRx1_Resolution, VisdisplaySetting.EN_Rx1_Format_RGB888, this.mTx0_Resolution, tx0_framerate, 60688, this.mTx1_Resolution, 60977, this.mTx1Format, VisdisplaySetting.EN_SCALE_2X_OFF, 0, memcLevel, 0, sdr2hdrLevel, 0, 0, this.mScreenWidth, this.mScreenHeight, VisdisplaySetting.EN_REPEAT_UI_OFF, VisdisplaySetting.EN_SR_OFF, VisdisplaySetting.EN_CCE_OFF, VisdisplaySetting.EN_LUT3D_MODE_OFF, VisdisplaySetting.EN_PCC_MODE_OFF, colorMode, reason, this.mCurrentResumedActivityName, VisdisplaySetting.EN_FREEZE_TX0_CAMERA_CASE_MODE_ON, 60880);
    }

    private boolean isInVivoFreeForm() {
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isVideoMemcEnable() {
        if (this.mAtms == null || isInVivoFreeForm() || hasPinedMode() || this.mIsMultWindow) {
            return false;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void computeUsecaseForVideo(String packageName, String reason) throws InterruptedException, RemoteException {
        int memcLevel;
        int nrLevel;
        int ret;
        VSlog.d(TAG, "computeUsecaseForVideo reason = " + reason + " temp = " + this.mTemperature + " fullscreen-size = " + this.mBlastScList.size() + " isFreeForm = " + isInVivoFreeForm() + "  mHasDanmaku = " + this.mHasDanmaku);
        if (this.ENABLE_IC) {
            if ((this.mGameEnhanceState == null || !this.mGameEnhanceState.enable) && this.mGameMemcFps == 0 && !isInVivoFreeForm()) {
                this.TEMPERATURE_MAX = 40;
                if (this.mTemperature >= this.TEMPERATURE_MAX) {
                    VSlog.e(TAG, "high temperature ! " + this.mTemperature);
                    return;
                }
                if (hasPinedMode()) {
                    VSlog.e(TAG, "hasPinedMode !!!");
                    return;
                }
                if (this.mIsMultWindow || isTVmode()) {
                    setAnalogBypassUseCaseLocked("in multi window");
                    return;
                }
                if (this.mBlastScList.size() <= 0 || this.mHasDanmaku) {
                    setAnalogBypassUseCaseLocked(reason);
                    releaseFpsSafely(reason);
                    return;
                }
                int sdr2hdrLevel = VisdisplaySetting.EN_SDR2HDR_OFF;
                int memcAppSwitchState = this.mDisplayEnhanceNovaWhiteList.mMemcAppSwitch.getOrDefault(packageName, 0).intValue();
                int sdr2hdrAppSwitchState = this.mDisplayEnhanceNovaWhiteList.mSdr2hdrAppSwitch.getOrDefault(packageName, 0).intValue();
                int nrAppSwitchState = this.mDisplayEnhanceNovaWhiteList.mNrAppSwitch.getOrDefault(packageName, 0).intValue();
                if (this.mMemcMainSwitchState != 0 && memcAppSwitchState != 0) {
                    memcLevel = 61154;
                } else {
                    memcLevel = 61152;
                }
                int memcLevel2 = this.mSdr2hdrMainSwitchState;
                if (memcLevel2 == 0 || sdr2hdrAppSwitchState == 0) {
                    sdr2hdrLevel = VisdisplaySetting.EN_SDR2HDR_OFF;
                }
                if (this.mNrMainSwitchState != 0 && nrAppSwitchState != 0) {
                    nrLevel = 61136;
                } else {
                    nrLevel = 61136;
                }
                VSlog.e(TAG, "computeUsecaseForVideo pkg = " + packageName + " mMemcMainSwitchState = " + this.mMemcMainSwitchState + " memcAppSwitchState = " + memcAppSwitchState + " mSdr2hdrMainSwitchState = " + this.mSdr2hdrMainSwitchState + " sdr2hdrSwitchState =" + sdr2hdrAppSwitchState + " mNrMainSwitchState= " + this.mNrMainSwitchState + " nrSwitchState = " + nrAppSwitchState);
                if (memcLevel == 61152 && sdr2hdrLevel == 61072 && nrLevel == 61136) {
                    setAnalogBypassUseCaseLocked("setting switch all closed!");
                    return;
                }
                if (isCameraModeNotExit()) {
                    if (blockUsecaseTarget(61088)) {
                        VSlog.d(TAG, "blockUsecaseTarget succee !");
                    } else {
                        setAnalogBypassUseCaseLocked("wait 2pass mode change timeout!");
                    }
                }
                accquireFpsSafely(60, 0, reason);
                selectPanelResolution();
                if (this.mVivoDispColor != null) {
                    VSlog.d(TAG, "setSharpnessAndPartialUpdate SHARPNESS_STATE_OFF DISP_STATE_OFF");
                    this.mVivoDispColor.updateDispStateForNovaIc(1, 1);
                }
                this.mCategory = 0;
                int i = this.mRx0_Resolution;
                int i2 = this.mRx1_Resolution;
                int sdr2hdrLevel2 = this.mTx0_Resolution;
                int sdr2hdrLevel3 = this.mTx1_Resolution;
                int sdr2hdrLevel4 = this.mTx1Format;
                int sdr2hdrLevel5 = this.mScreenWidth;
                int sdr2hdrLevel6 = this.mScreenHeight;
                VisdisplaySetting.UsecaseInfo usecaseInfo = new VisdisplaySetting.UsecaseInfo(VisdisplaySetting.EN_USECASE_ID_DISPLAY_2, i, VisdisplaySetting.EN_Rx0_Format_RGB888, i2, VisdisplaySetting.EN_Rx1_Format_RGB888, sdr2hdrLevel2, 60993, 60688, sdr2hdrLevel3, 60977, sdr2hdrLevel4, VisdisplaySetting.EN_SCALE_2X_OFF, nrLevel, memcLevel, 61168, sdr2hdrLevel, 0, 0, sdr2hdrLevel5, sdr2hdrLevel6, VisdisplaySetting.EN_REPEAT_UI_OFF, VisdisplaySetting.EN_SR_MEDIUM, VisdisplaySetting.EN_CCE_OFF, VisdisplaySetting.EN_LUT3D_MODE_OFF, VisdisplaySetting.EN_PCC_MODE_OFF, VisdisplaySetting.EN_COLOR_MODE_OFF, VisdisplaySetting.EN_FREEZE_TX0_CAMERA_CASE_MODE_OFF, 60880, VisdisplaySetting.EN_DEBUG_LINE_MODE_OFF, 61089, 61104, 60880, 80, VisdisplaySetting.EN_DISPLAY_MODE_VIDEO);
                if (this.mDisplayStatus == 1) {
                    setAnalogBypassUseCaseLocked("screen off");
                    releaseFpsSafely("screen off");
                    return;
                }
                int ret2 = setUsecsaeInfoLocked(usecaseInfo, reason);
                if (ret2 != 0) {
                    VSlog.e(TAG, "setUsecsaeInfo error！ret = " + ret2 + " reason = " + reason);
                    return;
                }
                if (this.mStopListenFps) {
                    startMonitorThread();
                }
                this.mTimeStartMemc = System.currentTimeMillis();
                if (!this.mIcVersion.contains("72325")) {
                    ret = ret2;
                } else {
                    ret = ret2;
                    VisdisplaySetting.FrameworkInfo frameworkInfo = new VisdisplaySetting.FrameworkInfo(VisdisplaySetting.EN_USECASE_ID_DISPLAY_2, this.mCurrentResumedActivityName, 0, 0, this.mRx1_Resolution, VisdisplaySetting.EN_REPEAT_UI_OFF, 0, 0, this.mScreenWidth, this.mScreenHeight, this.mTx1_Resolution, 60880, VisdisplaySetting.EN_DISPLAY_MODE_GAME);
                    this.mCpuHangFrameworkInfo = frameworkInfo;
                    setFrameworkInfo(frameworkInfo);
                }
                blockUsecaseChanging();
            }
        }
    }

    boolean blockPowerStatusSuccee() throws InterruptedException {
        int getStatusTimes = 0;
        while (getStatusTimes < 10) {
            VSlog.d(TAG, " status = " + this.mVisdisplaySetting.getPowerStatus());
            if (this.mVisdisplaySetting.getPowerStatus() == 61121) {
                return true;
            }
            getStatusTimes++;
            try {
                Thread.sleep(80L);
            } catch (Exception e) {
            }
        }
        return this.mVisdisplaySetting.getPowerStatus() == 61121;
    }

    private String generateUcCommand(VisdisplaySetting.UsecaseInfo usecaseInfo) {
        int memc;
        int nvt_aisr;
        int sharpness;
        int sdr2hdr;
        int dispres = selectPanelResolutionV3();
        int memc2 = usecaseInfo.mMemcMode;
        int nvt_aisr2 = usecaseInfo.mAISRMode;
        int sharpness2 = usecaseInfo.mSRMode;
        int sdr2hdr2 = usecaseInfo.mSDR2HDRMode;
        if (memc2 != 61152) {
            memc = 1;
        } else {
            memc = 0;
        }
        if (nvt_aisr2 != 61168) {
            nvt_aisr = 1;
        } else {
            nvt_aisr = 0;
        }
        if (sharpness2 != 60784) {
            sharpness = 1;
        } else {
            sharpness = 0;
        }
        if (sdr2hdr2 != 61072) {
            sdr2hdr = 1;
        } else {
            sdr2hdr = 0;
        }
        String result = "Category:" + this.mCategory + ",DispRes:" + dispres + ",MEMC:" + memc + ",vivo-AISR:0,NVT-AISR:" + nvt_aisr + ",LDSR:1,Sharpness:" + sharpness + ",SDR2HDR:" + sdr2hdr;
        if (usecaseInfo.mUsecaseID == 61088) {
            result = "Category:0,DispRes:0,MEMC:0,vivo-AISR:0,NVT-AISR:0,LDSR:0,Sharpness:0,SDR2HDR:0";
        }
        VSlog.d(TAG, "generateUcCommand prama = " + result);
        return result;
    }

    private int getActualColorMode() {
        return -1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:204:0x05ef  */
    /* JADX WARN: Removed duplicated region for block: B:210:0x0609  */
    /* JADX WARN: Removed duplicated region for block: B:217:0x061b  */
    /* JADX WARN: Removed duplicated region for block: B:225:0x0657  */
    /* JADX WARN: Removed duplicated region for block: B:226:0x065c  */
    /* JADX WARN: Removed duplicated region for block: B:227:0x0667  */
    /* JADX WARN: Removed duplicated region for block: B:228:0x0672  */
    /* JADX WARN: Removed duplicated region for block: B:229:0x067d  */
    /* JADX WARN: Removed duplicated region for block: B:34:0x0103  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void handleAppCommand(android.os.Message r71) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 2000
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1.handleAppCommand(android.os.Message):void");
    }

    private void setOnEventlistener(VisdisplaySetting.OnEventListener listener) {
        VSlog.d(TAG, "setOnEventlistener: ");
        this.mVisdisplaySetting.setOnEventListener(this.mICListener);
    }

    private void setFrameworkInfo(int usecaseID, String activityName, int framerateThreshold, int resolutionThreshold, int Rx1Resolution, int enRepeatUIMode, int DestX, int DestY, int DestW, int DestH, int enTx1Resolution) throws RemoteException {
        VSlog.d(TAG, "setFrameworkInfo:");
        VisdisplaySetting.FrameworkInfo frameworkInfo = new VisdisplaySetting.FrameworkInfo(usecaseID, this.mCurrentResumedActivityName, framerateThreshold, resolutionThreshold, Rx1Resolution, enRepeatUIMode, DestX, DestY, DestW, DestH, enTx1Resolution);
        this.mCpuHangFrameworkInfo = frameworkInfo;
        setFrameworkInfoUnLocked(frameworkInfo);
    }

    private void setFrameworkInfoUnLocked(VisdisplaySetting.FrameworkInfo frameworkInfo) throws RemoteException {
        if (frameworkInfo == null || this.mIcVersion.contains(LcmProperty.NOVA_VER_V2)) {
            VSlog.d(TAG, "setFrameworkInfo abort!");
            return;
        }
        int ret = -1;
        this.mLastFrameworkInfo = this.mCurFrameworkInfo;
        this.mCurFrameworkInfo = frameworkInfo;
        try {
            ret = this.mVisdisplaySetting.setFramework(frameworkInfo);
        } catch (Exception e) {
            VSlog.e(TAG, "setFramework error: -1");
            e.printStackTrace();
        }
        handleSetFrameworkCallback(ret, this.mCurUsecaseInfo == null ? 0 : this.mCurUsecaseInfo.mUsecaseID);
        VSlog.d(TAG, "setFrameworkInfo: after ret is " + ret);
    }

    private void setFrameworkInfo(VisdisplaySetting.FrameworkInfo frameworkInfo) throws RemoteException {
        if (frameworkInfo == null || this.mIcVersion.contains(LcmProperty.NOVA_VER_V2)) {
            VSlog.d(TAG, "setFrameworkInfo abort!");
            return;
        }
        synchronized (this.mUsecaseLock) {
            int ret = -1;
            this.mLastFrameworkInfo = this.mCurFrameworkInfo;
            this.mCurFrameworkInfo = frameworkInfo;
            try {
                ret = this.mVisdisplaySetting.setFramework(frameworkInfo);
            } catch (Exception e) {
                VSlog.e(TAG, "setFramework error: -1");
                e.printStackTrace();
            }
            handleSetFrameworkCallback(ret, this.mCurUsecaseInfo == null ? 0 : this.mCurUsecaseInfo.mUsecaseID);
            VSlog.d(TAG, "setFrameworkInfo: after ret is " + ret);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:84:0x01e4  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private boolean setUseCaseLocked(int r54, int r55, int r56, int r57, int r58, int r59, int r60, int r61, int r62, int r63, int r64, int r65, int r66, int r67, int r68, int r69, int r70, int r71, int r72, int r73, int r74, int r75, int r76, int r77, int r78, int r79, java.lang.String r80, java.lang.String r81, int r82, int r83) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 1086
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1.setUseCaseLocked(int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, int, java.lang.String, java.lang.String, int, int):boolean");
    }

    private String getAppName(String packageName) throws PackageManager.NameNotFoundException {
        try {
            PackageInfo pi = this.mContext.getPackageManager().getPackageInfo(packageName, 0);
            return pi.applicationInfo.loadLabel(this.mContext.getPackageManager()).toString();
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.e(TAG, "Can't get calling app package info");
            e.printStackTrace();
            return packageName;
        }
    }

    private int setUsecsaeInfoLocked(VisdisplaySetting.UsecaseInfo usecaseInfo, String reason) {
        synchronized (this.mUsecaseLock) {
            int ret = -1;
            if (usecaseInfo == null) {
                VSlog.e(TAG, "setUseCase is null！");
                return -1;
            }
            boolean isAnalog = usecaseInfo.mUsecaseID == 61088;
            String topApp = getTopActivityPackageName();
            if (isKeyguardLocked() && !isAnalog && !topApp.contains("com.android.camera")) {
                VSlog.e(TAG, "setUseCase keyguard lock!");
                return -1;
            }
            if (this.mVisdisplaySetting.getUsecaseID() == usecaseInfo.mUsecaseID && usecaseEquals(usecaseInfo, this.mCurUsecaseInfo) && !reason.contains("system window")) {
                if (reason.equals("handleAppCommand disable")) {
                    handleSetUsecaseCallback(0, usecaseInfo.mUsecaseID, VisdisplaySetting.EVENT_ID_USECASE_DETECTION_START);
                    handleSetUsecaseCallback(0, usecaseInfo.mUsecaseID, VisdisplaySetting.EVENT_ID_USECASE_DETECTION_FINISH);
                }
                VSlog.e(TAG, "same usecase :mCurUsecaseInfo id =  " + (this.mCurUsecaseInfo == null ? null : Integer.valueOf(this.mCurUsecaseInfo.mUsecaseID)) + " mLastUsecaseInfo id= " + (this.mLastUsecaseInfo != null ? Integer.valueOf(this.mLastUsecaseInfo.mUsecaseID) : null) + " usecaseInfo id= " + usecaseInfo.mUsecaseID + " reason = " + reason);
                return -1;
            }
            try {
                if (this.mVivoDispColor != null && usecaseInfo.mUsecaseID != 61088) {
                    VSlog.d(TAG, "setSharpnessAndPartialUpdate SHARPNESS_STATE_OFF DISP_STATE_OFF");
                    this.mVivoDispColor.updateDispStateForNovaIc(1, 1);
                }
                VSlog.e(TAG, "setUseCase fg-app = " + this.mCurrentResumedActivityName);
                this.mLastUsecaseInfo = this.mCurUsecaseInfo;
                this.mCurUsecaseInfo = usecaseInfo;
                this.mUsecaseLatch = new CountDownLatch(1);
            } catch (Exception e) {
                VSlog.e(TAG, "setUseCase error: -1");
                e.printStackTrace();
                if (BBK_PRODUCT_MODEL.contains("PD2309") || BBK_PRODUCT_MODEL.contains("PD2359")) {
                    this.mVisdisplaySetting.setMTKSprStatus(1);
                }
            }
            if ((BBK_PRODUCT_MODEL.contains("PD2309") || BBK_PRODUCT_MODEL.contains("PD2359")) && usecaseInfo.mUsecaseID != 61088 && this.mVisdisplaySetting.setMTKSprStatus(0) != 0) {
                VSlog.e(TAG, "setMTKSprStatus error!");
                return -1;
            }
            ret = this.mVisdisplaySetting.setUseCase(usecaseInfo);
            VSlog.e(TAG, "mCurUsecaseInfo id =  " + (this.mCurUsecaseInfo == null ? null : Integer.valueOf(this.mCurUsecaseInfo.mUsecaseID)) + " mLastUsecaseInfo id= " + (this.mLastUsecaseInfo != null ? Integer.valueOf(this.mLastUsecaseInfo.mUsecaseID) : null) + " usecaseInfo id= " + usecaseInfo.mUsecaseID + " reason = " + reason + " ret = " + ret);
            return ret;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSetUsecaseCallback(int result, int usecaseID, int status) {
        synchronized (this.mIcCallbackList) {
            for (String key : this.mIcCallbackList.keySet()) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
                if (pkgCallbackLists != null && !pkgCallbackLists.isEmpty()) {
                    for (IBinder binderKey : pkgCallbackLists.keySet()) {
                        IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                        Bundle bundle = new Bundle();
                        bundle.putInt(CALLBACK_UPDATE_USECASE_ID, usecaseID);
                        bundle.putInt(CALLBACK_UPDATE_USECASE_STATUS, status);
                        bundle.putInt(CALLBACK_UPDATE_USECASE_RESULT, result);
                        try {
                            VSlog.d(TAG, "handleSetUsecaseCallback data =  " + bundle + " package = " + key);
                            if (binderKey.isBinderAlive()) {
                                cb.sendResult(bundle);
                            } else {
                                VSlog.d(TAG, "handleSetUsecaseCallback binder dead! binder = " + binderKey);
                            }
                        } catch (RemoteException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        }
    }

    public void onBacklightStateChangedInternal(int displayId, int state, int brightness) {
        VSlog.d(TAG, "onBacklightStateChangedInternal displayId =  " + displayId + " state = " + state + " brightness = " + brightness);
        synchronized (this.mIcCallbackList) {
            int power_status = brightness <= 0 ? 0 : 1;
            for (String key : this.mIcCallbackList.keySet()) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
                for (IBinder binderKey : pkgCallbackLists.keySet()) {
                    IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                    Bundle bundle = new Bundle();
                    bundle.putInt(IC_POWER_STATUS, power_status);
                    try {
                        VSlog.d(TAG, "ic power status , data =  " + bundle);
                        if (binderKey.isBinderAlive()) {
                            cb.sendResult(bundle);
                        } else {
                            VSlog.d(TAG, "onBacklightStateChangedInternal binder dead! binder = " + binderKey);
                        }
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void handleSetFrameworkCallback(int result, int usecaseID) {
        synchronized (this.mIcCallbackList) {
            for (String key : this.mIcCallbackList.keySet()) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
                for (IBinder binderKey : pkgCallbackLists.keySet()) {
                    IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                    Bundle bundle = new Bundle();
                    bundle.putInt(CALLBACK_UPDATE_USECASE_ID, usecaseID);
                    bundle.putInt(CALLBACK_SET_FRAMEWORK_RESULT, result);
                    try {
                        VSlog.d(TAG, "handleSetFrameworkCallback data =  " + bundle);
                        if (binderKey.isBinderAlive()) {
                            cb.sendResult(bundle);
                        } else {
                            VSlog.d(TAG, "handleSetFrameworkCallback binder dead! binder = " + binderKey);
                        }
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleEsdRecovery(int type) {
        synchronized (this.mIcCallbackList) {
            for (String key : this.mIcCallbackList.keySet()) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
                for (IBinder binderKey : pkgCallbackLists.keySet()) {
                    IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                    Bundle bundle = new Bundle();
                    bundle.putInt(CALLBACK_EVENT_TYPE, type);
                    try {
                        VSlog.d(TAG, "handleEsdRecovery data =  " + bundle);
                        if (binderKey.isBinderAlive()) {
                            cb.sendResult(bundle);
                        } else {
                            VSlog.d(TAG, "handleEsdRecovery binder dead! binder = " + binderKey);
                        }
                    } catch (RemoteException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setAnalogBypassUseCaseLocked(String reason) {
        boolean resetColorMode;
        synchronized (this.mUsecaseLock) {
            if (this.mTimeStartMemc != 0) {
                long now = System.currentTimeMillis();
                long cost = now - this.mTimeStartMemc;
                long last = SystemProperties.getLong(LcmProperty.MEMC_ACCU_TIME, 0L);
                long total = last + cost;
                SystemProperties.set(LcmProperty.MEMC_ACCU_TIME, Long.toString(total));
                VSlog.d(TAG, "memc run duration: total=" + total + ", this=" + cost + ", last=" + last);
                this.mTimeStartMemc = 0L;
            }
            if (this.mIcVersion.contains("72325")) {
                resetColorMode = this.mCurrentColorMode > 0;
            } else {
                resetColorMode = this.mCurrentColorMode >= 0;
            }
            if (resetColorMode && this.mVivoColorModeController != null) {
                VSlog.e(TAG, "setAnalogBypassUseCase, setActualColorMode mCurrentColorMode= " + this.mCurrentColorMode);
                this.mVivoColorModeController.setActualColorModeSetting(this.mCurrentColorMode);
                this.mCurrentColorMode = -1;
            }
            if (this.mBlastScList.size() <= 0) {
                stopMonitorThread();
            }
            try {
                VSlog.e(TAG, "setAnalogBypassUseCase, currentUsecase = " + this.mVisdisplaySetting.getUsecaseID() + ", reason = " + reason + ", fps = " + this.mGlobalFps);
                this.TEMPERATURE_MAX = 99;
                if (this.mVisdisplaySetting.getUsecaseID() == 61088 && (this.mCurUsecaseInfo == null || (this.mCurUsecaseInfo != null && this.mCurUsecaseInfo.mUsecaseID == 61088))) {
                    if (reason.equals("handleAppCommand disable")) {
                        handleSetUsecaseCallback(0, this.mCurUsecaseInfo.mUsecaseID, VisdisplaySetting.EVENT_ID_USECASE_DETECTION_START);
                        handleSetUsecaseCallback(0, this.mCurUsecaseInfo.mUsecaseID, VisdisplaySetting.EVENT_ID_USECASE_DETECTION_FINISH);
                    }
                    return;
                }
                if (isCameraModeNotExit()) {
                    VSlog.e(TAG, "skip setAnalogBypassUseCase, currentUsecase = " + this.mVisdisplaySetting.getUsecaseID() + ", reason = " + reason + ", fps = " + this.mGlobalFps);
                    return;
                }
                this.mIsVideo60Fps = false;
                this.mUiVisible = 0;
                this.mTempFrameRateList.clear();
                boolean fixRate = false;
                if (this.mHandle < 0 && this.mVisdisplaySetting.getUsecaseID() == 61089 && !BBK_PRODUCT_MODEL.contains("PD2309") && !BBK_PRODUCT_MODEL.contains("PD2359")) {
                    accquireFpsSafely(this.mGlobalFps, 0, "before set analogBypass");
                    if (this.mAccquireFps > 0) {
                        fixRate = true;
                    }
                }
                selectPanelResolution();
                VisdisplaySetting.UsecaseInfo usecaseInfo = new VisdisplaySetting.UsecaseInfo(61088, this.mRx0_Resolution, VisdisplaySetting.EN_Rx0_Format_RGB888, this.mRx1_Resolution, VisdisplaySetting.EN_Rx1_Format_RGB888, this.mTx0_Resolution, this.mTx0_FrameRate, 60688, this.mTx1_Resolution, 60976, VisdisplaySetting.EN_Tx1_Format_YUV422_8BIT, VisdisplaySetting.EN_SCALE_2X_OFF, 61136, 61152, 61168, VisdisplaySetting.EN_SDR2HDR_OFF, 0, 0, 1080, 1920, VisdisplaySetting.EN_REPEAT_UI_OFF, VisdisplaySetting.EN_SR_OFF, VisdisplaySetting.EN_CCE_OFF, VisdisplaySetting.EN_LUT3D_MODE_OFF, VisdisplaySetting.EN_PCC_MODE_OFF, VisdisplaySetting.EN_COLOR_MODE_OFF, VisdisplaySetting.EN_FREEZE_TX0_CAMERA_CASE_MODE_ON);
                if (!this.mIcVersion.contains("72325")) {
                    setAnalogBypassFrameworkInfo();
                }
                if (setUsecsaeInfoLocked(usecaseInfo, reason) == 0) {
                    if (this.mIcVersion.contains("72325")) {
                        setAnalogBypassFrameworkInfo();
                    }
                    blockUsecaseChanging();
                }
                if (LcmFeature.mSupportNovaMemcAcqFpsV1 && this.mSkipReleaseFpsInAb) {
                    VSlog.d(TAG, "skip AB release fps when from memc to DB");
                    this.mSkipReleaseFpsInAb = false;
                } else if (fixRate || this.mVisdisplaySetting.getUsecaseID() != 61092) {
                    releaseFpsSafely("after set AB");
                }
                if (this.mVivoDispColor != null) {
                    VSlog.d(TAG, "setSharpnessAndPartialUpdate SHARPNESS_STATE_RESTORE DISP_STATE_RESTORE");
                    this.mVivoDispColor.updateDispStateForNovaIc(2, 2);
                }
                if (BBK_PRODUCT_MODEL.contains("PD2309") || BBK_PRODUCT_MODEL.contains("PD2359")) {
                    this.mVisdisplaySetting.setMTKSprStatus(1);
                }
                this.mDataReportNova.endCollectData(reason, this.mTemperature);
                this.mDataReportNova.postReportData();
            } catch (UnsatisfiedLinkError e) {
                e.printStackTrace();
            }
        }
    }

    private void setAnalogBypassFrameworkInfo() throws RemoteException {
        VSlog.e(TAG, "setAnalogBypassFrameworkInfo :");
        VisdisplaySetting.FrameworkInfo frameworkInfo = new VisdisplaySetting.FrameworkInfo(61088, "Null", 0, 0, this.mRx1_Resolution, VisdisplaySetting.EN_REPEAT_UI_OFF, -1, -1, -1, -1, this.mTx1_Resolution);
        setFrameworkInfoUnLocked(frameworkInfo);
    }

    private void setDigitalBypassUseCaseLocked(String reason) {
        synchronized (this.mUsecaseLock) {
            VSlog.e(TAG, "setDigitalBypassUseCase, reason = " + reason);
            if (this.mCurUsecaseInfo == null || this.mCurUsecaseInfo.mUsecaseID != 61089) {
                if (this.mVisdisplaySetting.getUsecaseID() != 61088) {
                    if (LcmFeature.mSupportNovaMemcAcqFpsV1 && this.mVisdisplaySetting.getUsecaseID() == 61092) {
                        this.mSkipReleaseFpsInAb = true;
                    }
                    setAnalogBypassUseCaseLocked("before set DB");
                }
                boolean fixRate = false;
                if (this.mHandle < 0 && this.mVisdisplaySetting.getUsecaseID() == 61088 && !BBK_PRODUCT_MODEL.contains("PD2309") && !BBK_PRODUCT_MODEL.contains("PD2359")) {
                    accquireFpsSafely(this.mGlobalFps, 0, "before set DISPLAY_1");
                    if (this.mAccquireFps > 0) {
                        fixRate = true;
                    }
                }
                selectPanelResolution();
                VisdisplaySetting.UsecaseInfo usecaseInfo = new VisdisplaySetting.UsecaseInfo(61089, this.mRx0_Resolution, VisdisplaySetting.EN_Rx0_Format_RGB888, this.mRx1_Resolution, VisdisplaySetting.EN_Rx1_Format_RGB888, this.mTx0_Resolution, this.mTx0_FrameRate, 60688, this.mTx1_Resolution, 60976, VisdisplaySetting.EN_Tx1_Format_YUV422_8BIT, VisdisplaySetting.EN_SCALE_2X_OFF, 61136, 61152, 61168, this.mGameSdr2hdrLevel, 0, 0, 1080, 1920, VisdisplaySetting.EN_REPEAT_UI_OFF, VisdisplaySetting.EN_SR_OFF, VisdisplaySetting.EN_CCE_OFF, VisdisplaySetting.EN_LUT3D_MODE_OFF, VisdisplaySetting.EN_PCC_MODE_OFF, VisdisplaySetting.EN_COLOR_MODE_1, VisdisplaySetting.EN_FREEZE_TX0_CAMERA_CASE_MODE_ON);
                if (setUsecsaeInfoLocked(usecaseInfo, reason) == 0) {
                    setDigitalBypassFrameworkInfo();
                    blockUsecaseChanging();
                }
                if (fixRate || this.mVisdisplaySetting.getUsecaseID() != 61092) {
                    releaseFpsSafely("after set DISPLAY_1");
                }
            }
        }
    }

    private void setDigitalBypassFrameworkInfo() throws RemoteException {
        VSlog.e(TAG, "setDigitalBypassFrameworkInfo");
        VisdisplaySetting.FrameworkInfo frameworkInfo = new VisdisplaySetting.FrameworkInfo(61089, "Null", 0, 0, this.mRx1_Resolution, VisdisplaySetting.EN_REPEAT_UI_OFF, -1, -1, -1, -1, this.mTx1_Resolution);
        frameworkInfo.mUsecaseID = 61089;
        setFrameworkInfo(frameworkInfo);
    }

    public void sendCommandToIC(String packageName, Bundle bundle) {
        VSlog.d(TAG, "sendCommandToIC package = " + packageName + " bundle = " + bundle + " ENABLE_IC = " + this.ENABLE_IC);
        if (packageName == null || !this.ENABLE_IC) {
            return;
        }
        if (!QoSConfigConstants.TAG_PHONE.equals(packageName) && !checkPackageEnable(packageName)) {
            return;
        }
        synchronized (this.mAppCommandMap) {
            bundle.putString("pkg", packageName);
            Message msg = this.mHandler.obtainMessage();
            msg.what = 113;
            msg.obj = bundle;
            String method_name = bundle.getString("method_name");
            if (method_name != null && this.mAppCommandMap.get(method_name) != null) {
                this.mHandler.removeEqualMessages(113, bundle);
            }
            this.mAppCommandMap.put(method_name, bundle);
            this.mHandler.sendMessageDelayed(msg, 0L);
        }
    }

    private final class RemoteCallbackWrapper implements IBinder.DeathRecipient {
        IBinder appBinder;
        IVivoDisplayEnhanceCallback enhanceCallback;
        String packageName;

        RemoteCallbackWrapper(String pkgName, IVivoDisplayEnhanceCallback callback) {
            VSlog.i(NovaUsecaseControllerV1.TAG, "New RemoteCallbackDeathRecipient " + this + ",binder = " + this.appBinder);
            this.appBinder = callback.asBinder();
            this.packageName = pkgName;
            this.enhanceCallback = callback;
        }

        public IVivoDisplayEnhanceCallback getCallback() {
            return this.enhanceCallback;
        }

        public void linkToDeath() throws RemoteException {
            try {
                this.appBinder.linkToDeath(this, 0);
            } catch (RemoteException e) {
                VSlog.e(NovaUsecaseControllerV1.TAG, "linkToDeath fail, binder = " + this.appBinder);
            }
        }

        public void unlinkToDeath() {
            this.appBinder.unlinkToDeath(this, 0);
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            synchronized (NovaUsecaseControllerV1.this.mIcCallbackList) {
                VSlog.i(NovaUsecaseControllerV1.TAG, "RemoteCallbackDeathRecipient dead " + this + ",binder = " + this.appBinder);
                NovaUsecaseControllerV1.this.clearDeadCallback(this.packageName);
            }
            NovaUsecaseControllerV1.this.setAnalogBypassUseCaseLocked("binder die:" + this.packageName);
        }
    }

    public void registerIcStateCallback(String packageName, IVivoDisplayEnhanceCallback callback) {
        synchronized (this.mIcCallbackList) {
            if (callback == null) {
                return;
            }
            VSlog.d(TAG, "registerIcStateCallback package = " + packageName + " callback = " + callback + " ENABLE_IC = " + this.ENABLE_IC + " binder = " + callback.asBinder());
            if (this.ENABLE_IC && !TextUtils.isEmpty(packageName)) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(packageName);
                if (pkgCallbackLists == null) {
                    pkgCallbackLists = new HashMap<>();
                    this.mIcCallbackList.put(packageName, pkgCallbackLists);
                }
                IBinder binder = callback.asBinder();
                RemoteCallbackWrapper currentCallback = pkgCallbackLists.get(binder);
                if (currentCallback != null) {
                    currentCallback.unlinkToDeath();
                    pkgCallbackLists.remove(binder);
                }
                RemoteCallbackWrapper remoteCallbackWrapper = new RemoteCallbackWrapper(packageName, callback);
                remoteCallbackWrapper.linkToDeath();
                pkgCallbackLists.put(binder, remoteCallbackWrapper);
                clearDeadCallback(packageName);
                printCallbacks();
            }
        }
    }

    public void unregisterIcStateCallback(String packageName, IVivoDisplayEnhanceCallback callback) {
        synchronized (this.mIcCallbackList) {
            if (callback == null) {
                return;
            }
            VSlog.d(TAG, "unregisterIcStateCallback package = " + packageName + " callback = " + callback + " ENABLE_IC = " + this.ENABLE_IC + " binder = " + callback.asBinder());
            if (this.ENABLE_IC && !TextUtils.isEmpty(packageName)) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(packageName);
                if (pkgCallbackLists == null) {
                    return;
                }
                IBinder binder = callback.asBinder();
                RemoteCallbackWrapper remoteCallbackWrapper = pkgCallbackLists.get(binder);
                remoteCallbackWrapper.unlinkToDeath();
                pkgCallbackLists.remove(binder);
                printCallbacks();
            }
        }
    }

    public void printCallbacks() {
        for (String key : this.mIcCallbackList.keySet()) {
            VSlog.d(TAG, "printCallbacks key = " + key);
            HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(key);
            for (IBinder binderKey : pkgCallbackLists.keySet()) {
                IVivoDisplayEnhanceCallback cb = pkgCallbackLists.get(binderKey).getCallback();
                VSlog.d(TAG, "printCallbacks  cb  =  " + cb + "  binder = " + cb.asBinder());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearDeadCallback(String packageName) {
        synchronized (this.mIcCallbackList) {
            HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mIcCallbackList.get(packageName);
            if (pkgCallbackLists == null) {
                return;
            }
            Iterator iterator = pkgCallbackLists.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<IBinder, RemoteCallbackWrapper> entry = iterator.next();
                RemoteCallbackWrapper remoteCallbackWrapper = entry.getValue();
                if (!entry.getKey().isBinderAlive() && remoteCallbackWrapper != null) {
                    remoteCallbackWrapper.unlinkToDeath();
                    iterator.remove();
                    VSlog.d(TAG, "clearDeadCallback packageName = " + packageName + " key = " + entry.getKey());
                }
            }
            if (pkgCallbackLists.size() == 0) {
                this.mIcCallbackList.remove(packageName);
            }
        }
    }

    private boolean checkPackageEnable(String packageName) {
        if (this.mGameMemcFps > 0 || (this.mGameEnhanceState != null && this.mGameEnhanceState.enable)) {
            return true;
        }
        if (!this.ENABLE_IC) {
            VSlog.d(TAG, " display ic is not enable!");
            return false;
        }
        if (packageName != null && packageName.contains("android.uid.system")) {
            return true;
        }
        if (packageName == null || !packageName.contains("android.uid.phone")) {
            return packageName != null && this.mPackageWhiteListMap.containsKey(packageName);
        }
        return true;
    }

    private String getflattenString(String packageName, String activityName) {
        if (activityName.length() > 0 && activityName.charAt(0) == '.') {
            return packageName + "/" + packageName + activityName;
        }
        return packageName + "/" + activityName;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getPkgNameFromComp(String ComponentName) {
        if (ComponentName == null) {
            return null;
        }
        int index = ComponentName.indexOf("/");
        if (index < 1) {
            return null;
        }
        return ComponentName.substring(0, ComponentName.indexOf("/"));
    }

    private boolean usecaseEquals(VisdisplaySetting.UsecaseInfo usecaseInfo1, VisdisplaySetting.UsecaseInfo usecaseInfo2) {
        if (usecaseInfo1 == null || usecaseInfo2 == null) {
            return false;
        }
        Parcel request = Parcel.obtain();
        usecaseInfo2.writeToParcel(request, 0);
        request.setDataPosition(0);
        int ret_compare_usecase_info = usecaseInfo1.CompareUsecaseInfo(request);
        VSlog.d(TAG, "Compare with previous Usecase Info: after ret is " + Integer.toBinaryString(ret_compare_usecase_info));
        request.recycle();
        return ret_compare_usecase_info == 0;
    }

    public List<String> getSupportList(int type) {
        VSlog.d(TAG, "getSupportList =======================  type = " + type);
        return this.mDisplayEnhanceNovaWhiteList.getSupportPkgList(type);
    }

    private void initMainSwitchState() {
        int isInited = Settings.System.getIntForUser(this.mContext.getContentResolver(), INIT_MAIN_SWITCH_SETTING, 0, -2);
        if (isInited == 1) {
            return;
        }
        setDisplayEnhanceState(0, 1);
        setDisplayEnhanceState(5, 0);
        setDisplayEnhanceState(1, 1);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), INIT_MAIN_SWITCH_SETTING, 1, -2);
    }

    public void setDisplayEnhanceState(int type, int state) {
        String key;
        switch (type) {
            case 0:
                key = MEMC_MAIN_SWITCH_SETTING;
                this.mMemcMainSwitchState = state;
                Settings.System.putIntForUser(this.mContext.getContentResolver(), MEMC_USER_SWITCH_SETTING, state, -2);
                break;
            case 1:
                key = SDR2HDR_MAIN_SWITCH_SETTING;
                this.mSdr2hdrMainSwitchState = state;
                break;
            case 5:
                key = NR_MAIN_SWITCH_SETTING;
                this.mNrMainSwitchState = state;
                break;
            default:
                return;
        }
        Settings.System.putIntForUser(this.mContext.getContentResolver(), key, state, -2);
    }

    public int getDisplayEnhanceState(int type) {
        String key;
        int result;
        VSlog.d(TAG, "getDisplayEnhanceState type = " + type + " mNrMainSwitchState = " + this.mNrMainSwitchState + " mMemcMainSwitchState = " + this.mMemcMainSwitchState + " mSdr2hdrMainSwitchState = " + this.mSdr2hdrMainSwitchState);
        switch (type) {
            case 0:
                key = MEMC_MAIN_SWITCH_SETTING;
                result = this.mMemcMainSwitchState;
                break;
            case 1:
                key = SDR2HDR_MAIN_SWITCH_SETTING;
                result = this.mSdr2hdrMainSwitchState;
                break;
            case 5:
                key = NR_MAIN_SWITCH_SETTING;
                result = this.mNrMainSwitchState;
                break;
            default:
                return 0;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), key, result, -2);
    }

    public int getPackageSettingState(int type, String name) {
        Integer state;
        Map<String, Integer> packageMap = this.mDisplayEnhanceNovaWhiteList.getAppSwitchList(type);
        if (packageMap == null || packageMap.isEmpty() || name == null || (state = packageMap.get(name)) == null) {
            return 0;
        }
        return state.intValue();
    }

    public void setPackageSettingState(int type, String name, int state) {
        Map<String, Integer> packageMap = this.mDisplayEnhanceNovaWhiteList.getAppSwitchList(type);
        if (name == null || packageMap == null) {
            return;
        }
        Integer oldStateInteger = packageMap.get(name);
        int oldState = oldStateInteger != null ? oldStateInteger.intValue() : 0;
        VSlog.d(TAG, "setPackageSettingState: name=" + name + ", state=" + state + ", oldState=" + oldState);
        if (oldState == state) {
            return;
        }
        packageMap.put(name, Integer.valueOf(state));
        this.mDisplayEnhanceNovaWhiteList.setPackageSettingState(type, name, state);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onScreenStateChanged(int state) {
        VSlog.d(TAG, "onScreenStateChanged: state=" + state);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundPackageChanged(String name) {
        VSlog.d(TAG, "onForegroundPackageChanged: name=" + name);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundActivityChanged(String name, int state) {
        if (name == null || !this.ENABLE_IC || this.mAppObserver == null) {
            return;
        }
        Message msg = this.mHandler.obtainMessage();
        msg.what = 100;
        msg.arg1 = state;
        msg.obj = name;
        removeMessage(100);
        this.mHandler.sendMessageDelayed(msg, 300L);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void dump(PrintWriter pw) {
    }

    private String getForegroundAppPackageName() {
        if (this.mAppObserver == null) {
            return "";
        }
        return this.mAppObserver.getForegroundAppPackageName();
    }

    private boolean isLauncher(String name) {
        if (name == null) {
            return false;
        }
        return name.contains("com.bbk.launcher2") || name.contains("com.android.launcher3");
    }

    public int setDisplayEnhanceConfigure(int type, int[] values, int count) throws Throwable {
        int i;
        Object obj;
        Object obj2 = this.mUsecaseLock;
        synchronized (obj2) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                VSlog.e(TAG, "setPackageSettingState, type=" + type + " count = " + count);
                for (int i2 = 0; i2 < count; i2++) {
                    VSlog.e(TAG, " values :" + values[i2]);
                }
                switch (type) {
                    case 8:
                        if (count < 10) {
                            i = 1;
                            obj = obj2;
                            break;
                        } else {
                            if (this.mGameMemcFps == 0 && this.mGameEnhanceState != null && values[0] != this.mGameEnhanceState.sdr2hdrmode) {
                                setAnalogBypassUseCaseLocked("sdr2hdr mode change!");
                            }
                            obj = obj2;
                            this.mGameEnhanceState = new GameEnhanceState(values[0], values[1], values[2], values[3], values[4], values[5], values[6], values[7], values[8], values[9]);
                            if ((this.mGameEnhanceState != null && this.mGameEnhanceState.enable) || (this.mGameMemcFps != 0 && values[0] != this.mGameSdr2hdrLevel)) {
                                this.mGameSdr2hdrLevel = values[0];
                                computeUsecaseForGame("game sdr2hdr change");
                                this.mGameEnhanceState.commitValue();
                                i = 1;
                                break;
                            } else {
                                this.mGameSdr2hdrLevel = 0;
                                if (this.mGameMemcFps == 0) {
                                    setAnalogBypassUseCaseLocked("sdr2hdr disable");
                                    i = 1;
                                    this.mGameEnhanceState = new GameEnhanceState(true);
                                    this.mGameEnhanceState.commitValue();
                                    this.mGameEnhanceState = null;
                                    break;
                                } else {
                                    i = 1;
                                    this.mGameEnhanceState = new GameEnhanceState(false);
                                    this.mGameEnhanceState.commitValue();
                                    this.mGameEnhanceState = null;
                                    break;
                                }
                            }
                        }
                    case 9:
                        this.mGameLdsr = values[0];
                        computeUsecaseForGame("Ldsr change");
                        i = 1;
                        obj = obj2;
                        break;
                    case 56:
                        if (count == 1 && values[0] == 1 && this.mGameSdr2hdrLevel == 0) {
                            setAnalogBypassUseCaseLocked("game memc disable");
                            if ((this.mGameEnhanceState == null || !this.mGameEnhanceState.enable) && this.mGameMemcFps == 0) {
                                this.mGameEnhanceState = new GameEnhanceState(true);
                                this.mGameEnhanceState.commitValue();
                                this.mGameEnhanceState = null;
                                i = 1;
                                obj = obj2;
                                break;
                            } else {
                                i = 1;
                                obj = obj2;
                                break;
                            }
                        } else if (this.mGameEnhanceState != null && this.mGameEnhanceState.enable) {
                            setDigitalBypassUseCaseLocked("game memc disable");
                            this.mGameEnhanceState.commitValue();
                            i = 1;
                            obj = obj2;
                            break;
                        } else {
                            i = 1;
                            obj = obj2;
                            break;
                        }
                        break;
                    case 258:
                        this.mGameMemcTargetFps = 0;
                        if (LcmFeature.mSupportNovaMemcAcqFpsV1) {
                            if (count == 1 && values[0] == 0) {
                                this.mGameMemcFps = 0;
                                this.mGameMemcTargetFps = 0;
                                this.mGameClientPid = -1;
                                this.mGameFpsFlags = -1;
                                this.mGameFpsFlag1 = -1;
                                this.mGameFpsFlag2 = -1;
                                this.mGameMemcDfps = -1;
                            } else if (count >= 7) {
                                this.mGameClientPid = values[0];
                                this.mGameFpsFlags = values[1];
                                this.mGameFpsFlag1 = values[2];
                                this.mGameFpsFlag2 = values[3];
                                this.mGameMemcFps = values[4];
                                this.mGameMemcDfps = values[5];
                                this.mGameMemcTargetFps = values[6];
                                if (count == 8) {
                                    this.mGameAccquireFps = values[7];
                                }
                            }
                        } else if (count == 1 && values[0] == 0) {
                            this.mGameMemcFps = 0;
                            this.mGameMemcTargetFps = 0;
                        } else if (count >= 7) {
                            this.mGameMemcFps = values[5];
                            this.mGameMemcTargetFps = values[6];
                        } else if (count >= 6) {
                            this.mGameMemcFps = values[5];
                        }
                        this.mGameFpsChanged = false;
                        if (getGameMemcFps() != this.mGameMemcFps) {
                            setGameMemcFps(this.mGameMemcFps);
                            this.mGameFpsChanged = true;
                        }
                        if (this.mGameFpsChanged && this.mGameMemcFps == 0) {
                            if (this.mGameEnhanceState == null || !this.mGameEnhanceState.enable) {
                                setAnalogBypassUseCaseLocked("game disable");
                            } else {
                                setDigitalBypassUseCaseLocked("game disable");
                                this.mGameEnhanceState.commitValue();
                            }
                            return 1;
                        }
                        if (this.mGameFpsChanged && this.mGameMemcFps != 0) {
                            computeUsecaseForGame("game memc change");
                            if (this.mGameEnhanceState == null || !this.mGameEnhanceState.enable || this.mGameEnhanceState == null) {
                                i = 1;
                                obj = obj2;
                                break;
                            } else {
                                this.mGameEnhanceState.commitValue();
                                i = 1;
                                obj = obj2;
                                break;
                            }
                        } else {
                            i = 1;
                            obj = obj2;
                            break;
                        }
                        break;
                    default:
                        i = 1;
                        obj = obj2;
                        break;
                }
                return i;
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    /* JADX WARN: Failed to find 'out' block for switch in B:5:0x0041. Please report as an issue. */
    public int getDisplayEnhanceConfigure(int type, int[] values, int count) {
        VSlog.e(TAG, "setPackageSettingState, type=" + type + " count = " + count);
        for (int i = 0; i < count; i++) {
            VSlog.e(TAG, " values :" + values[i]);
        }
        switch (type) {
        }
        return 1;
    }

    public int getCurrentIcState() {
        if (this.mVisdisplaySetting != null) {
            return this.mVisdisplaySetting.getUsecaseID();
        }
        return 61088;
    }

    private boolean blockFpsChanging(int rate) throws InterruptedException {
        try {
            Thread.sleep(50L);
        } catch (Exception e) {
        }
        VSlog.d(TAG, " blockFpsChanging start! rate = " + rate + ", globalFps = " + this.mGlobalFps + ", activityConfigBits = " + this.mActiveConfigBits + ", requestFpsConfigBit = " + this.mRequestFpsConfigBits);
        if (this.mGlobalFps == rate && this.mActiveConfigBits == this.mRequestFpsConfigBits) {
            return true;
        }
        if (this.mFpsLatch != null) {
            try {
                this.mFpsLatch.await(VivoNetEvolve.RETRY_INTERVAL_UNIT, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e2) {
                VSlog.d(TAG, " blockFpsChanging interrupted!");
            }
            VSlog.d(TAG, " blockFpsChanging end! curFps = " + this.mGlobalFps + " activityConfigBits = " + this.mActiveConfigBits);
            this.mFpsLatch = null;
            return this.mGlobalFps == rate && this.mActiveConfigBits == this.mRequestFpsConfigBits;
        }
        return false;
    }

    private boolean blockUsecaseChanging() throws InterruptedException {
        if (this.mCurUsecaseInfo == null || this.mVisdisplaySetting.getUsecaseID() == this.mCurUsecaseInfo.mUsecaseID) {
            return true;
        }
        try {
            VSlog.d(TAG, " blockUsecaseChanging start! ");
            if (this.mUsecaseLatch != null) {
                this.mUsecaseLatch.await(1000L, TimeUnit.MILLISECONDS);
            }
        } catch (InterruptedException e) {
            VSlog.d(TAG, " blockUsecaseChanging interrupted!");
        }
        VSlog.d(TAG, " blockUsecaseChanging end! ");
        this.mUsecaseLatch = null;
        if (this.mCurUsecaseInfo == null || this.mVisdisplaySetting.getUsecaseID() == this.mCurUsecaseInfo.mUsecaseID) {
            return true;
        }
        int getUsecaseTimes = 0;
        while (getUsecaseTimes < 10) {
            VSlog.d(TAG, "blockUsecaseChanging loop get usecsase = " + this.mVisdisplaySetting.getUsecaseID() + " ,mCurrentUsecase = " + (this.mCurUsecaseInfo == null ? null : Integer.valueOf(this.mCurUsecaseInfo.mUsecaseID)));
            if (this.mVisdisplaySetting.getUsecaseID() == this.mCurUsecaseInfo.mUsecaseID) {
                VSlog.d(TAG, "blockUsecaseChanging loop get final usecsase = " + this.mVisdisplaySetting.getUsecaseID() + " ,mCurrentUsecase = " + (this.mCurUsecaseInfo != null ? Integer.valueOf(this.mCurUsecaseInfo.mUsecaseID) : null));
                return true;
            }
            getUsecaseTimes++;
            try {
                Thread.sleep(80L);
            } catch (Exception e2) {
            }
        }
        return this.mVisdisplaySetting.getUsecaseID() == this.mCurUsecaseInfo.mUsecaseID;
    }

    private boolean blockUsecaseTarget(int targetId) throws InterruptedException {
        if (this.mVisdisplaySetting.getUsecaseID() == targetId) {
            return true;
        }
        int getUsecaseTimes = 0;
        while (getUsecaseTimes < 10) {
            if (this.mVisdisplaySetting.getUsecaseID() == targetId) {
                VSlog.d(TAG, "blockUsecaseTarget targetId = " + targetId);
                return true;
            }
            getUsecaseTimes++;
            try {
                Thread.sleep(80L);
            } catch (Exception e) {
            }
        }
        return this.mVisdisplaySetting.getUsecaseID() == targetId;
    }

    private void accquireFpsSafely(int rate, int reqDFps, String reason, int pid, int flags, int flag1, int flag2) throws InterruptedException {
        int reqConfigBits;
        PhysicalDisplay display = PhysicalDisplayManager.getInstance().getPhysicalDisplay(0);
        if (display == null) {
            reqConfigBits = 0;
        } else {
            int reqConfigBits2 = display.getFixedRefreshRateConfigBits(rate, 3);
            reqConfigBits = reqConfigBits2;
        }
        VSlog.d(TAG, "accquireFpsSafely   mHandle = " + this.mHandle + " accquireFps = " + rate + " curFps = " + this.mGlobalFps + ", reqConfigBits = " + reqConfigBits + " reason = " + reason);
        this.mRequestFpsConfigBits = reqConfigBits;
        if (this.mHandle < 0) {
            this.mFpsLatch = new CountDownLatch(1);
            int req_pid = pid == 0 ? Process.myPid() : pid;
            int req_flags = flags != 0 ? flags : 1;
            this.mHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(RefreshRateAdjuster.getInstance().nextHandle(), SceneManager.FIX_RATE_SCENE, "NovaMemcDisplayEnhance" + reason, -1, 0, rate, reqDFps, reqConfigBits, 0, 100, 0, 0, req_pid, req_flags | 2, flag1, flag2);
            if (this.mHandle >= 0) {
                this.mAccquireFps = rate;
                blockFpsChanging(rate);
            } else {
                VSlog.e(TAG, "acquireRefreshRate fail");
                this.mRequestFpsConfigBits = -1;
            }
        }
    }

    private void accquireFpsSafely(int rate, int reqDFps, String reason) throws InterruptedException {
        accquireFpsSafely(rate, reqDFps, reason, 0, 0, 0, 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void releaseFpsSafely(String reason) {
        VSlog.d(TAG, "releaseRefreshRate mHandle = " + this.mHandle + " reason = " + reason);
        if (this.mHandle > 0) {
            this.mRequestFpsConfigBits = -1;
            RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mHandle);
            this.mHandle = -1L;
            this.mAccquireFps = -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isGameInForeground() {
        DisplayEnhanceNovaWhiteList.PackageCtrlInfo pkgCtrlInfo;
        return (this.mCurrentResumedActivityName == null || (pkgCtrlInfo = getPackageCtrlInfo(getForegroundAppPackageName(), this.mCurrentResumedActivityName)) == null || pkgCtrlInfo.isGame != 1) ? false : true;
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onTemperatureChanged(int temperature) throws InterruptedException, RemoteException {
        if (!this.ENABLE_IC) {
            return false;
        }
        this.mTemperature = temperature;
        if (temperature >= this.TEMPERATURE_MAX) {
            VSlog.d(TAG, "checkTemperature: temperature is to high");
            if (!isAnalogBypass() && this.mBlastScList.size() > 0) {
                this.mResetTemperature = this.TEMPERATURE_MAX - 2;
                setAnalogBypassUseCaseLocked("high temperature " + temperature);
            }
        } else if (temperature < this.mResetTemperature) {
            VSlog.d(TAG, "checkTemperature: temperature is down");
            this.mResetTemperature = 0;
            if (this.mBlastScList.size() > 0 && isAnalogBypass()) {
                computeUsecaseForVideo(getForegroundAppPackageName(), "low temperature");
            }
        }
        return false;
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onPowerStateChanged(int state) {
        VSlog.d(TAG, "onPowerStateChanged: state = " + state + " memcSwitch = " + MEMC_MAIN_SWITCH_SETTING);
        if (!this.ENABLE_IC) {
            return false;
        }
        if (state == 2 || state == 5) {
            Settings.System.putIntForUser(this.mContext.getContentResolver(), MEMC_MAIN_SWITCH_SETTING, 0, -2);
        } else if (state != 2 && state != 5) {
            Settings.System.putIntForUser(this.mContext.getContentResolver(), MEMC_MAIN_SWITCH_SETTING, this.mMemcMainSwitchState, -2);
        }
        return false;
    }

    private void registerSplitScreenModeObserver() {
        this.mContentResolver = this.mContext.getContentResolver();
        if (this.mContentResolver != null) {
            SplitScreenModeObserver splitScreenModeObserver = new SplitScreenModeObserver(this.mHandler);
            this.mContentResolver.registerContentObserver(Settings.System.getUriFor(SPLIT_PANEL_MODE_CHANGE_URI), true, splitScreenModeObserver);
        } else {
            VSlog.e(TAG, "ContentResolver is null.");
        }
    }

    private class GameEnhanceState {
        float[] apColorInfo;
        public int colorHue;
        VisdisplaySetting.ColorInfo colorInfo;
        public boolean enable;
        public int sdr2hdrmode;
        public int sr_mode;
        VisdisplaySetting.WhiteBalanceInfo whiteBalanceInfo;

        public GameEnhanceState(boolean useApColorInfo) {
            this.enable = false;
            this.sdr2hdrmode = VisdisplaySetting.EN_SDR2HDR_OFF;
            this.colorInfo = new VisdisplaySetting.ColorInfo(0, 128, 512, 512, 128, 512);
            this.colorHue = 128;
            this.sr_mode = VisdisplaySetting.EN_SR_OFF;
            this.whiteBalanceInfo = new VisdisplaySetting.WhiteBalanceInfo(0, 512, 512, 512, 512, 512, 512, 60992);
            if (useApColorInfo) {
                this.apColorInfo = NovaUsecaseControllerV1.this.mVivoColorManager.getNightDisplayColorMatrix();
                if (this.apColorInfo.length >= 10) {
                    int enable = 1;
                    if (this.apColorInfo[0] == 1.0f && this.apColorInfo[5] == 1.0f && this.apColorInfo[10] == 1.0f) {
                        enable = 0;
                    }
                    this.whiteBalanceInfo = new VisdisplaySetting.WhiteBalanceInfo(enable, Math.round(this.apColorInfo[0] * 512.0f), Math.round(this.apColorInfo[10] * 512.0f), Math.round(this.apColorInfo[5] * 512.0f), 512, 512, 512, 60992);
                }
            }
        }

        public GameEnhanceState(int sdr2hdrmode, int brightness, int staturation, int contrast, int colorHue, int sr_mode, int sr_gain, int gain_r, int gain_g, int gain_b) {
            this.enable = false;
            this.sdr2hdrmode = VisdisplaySetting.EN_SDR2HDR_OFF;
            this.colorInfo = new VisdisplaySetting.ColorInfo(0, 128, 512, 512, 128, 512);
            this.colorHue = 128;
            this.sr_mode = VisdisplaySetting.EN_SR_OFF;
            this.whiteBalanceInfo = new VisdisplaySetting.WhiteBalanceInfo(0, 512, 512, 512, 512, 512, 512, 60992);
            this.sdr2hdrmode = sdr2hdrmode;
            this.colorInfo = new VisdisplaySetting.ColorInfo(1, brightness, staturation, contrast, 128, 512);
            this.colorHue = colorHue;
            this.sr_mode = sr_mode;
            this.whiteBalanceInfo = new VisdisplaySetting.WhiteBalanceInfo(1, gain_r, gain_b, gain_g, 512, 512, 512, 60992);
            this.enable = true;
            if (sdr2hdrmode == 61072 && brightness == 128) {
                if (staturation == 512) {
                    if (contrast == 512 && colorHue == 128 && sr_mode == 60784) {
                        if (sr_gain == 128) {
                            if (gain_r == 512) {
                                if (gain_g == 512) {
                                    if (gain_b == 512) {
                                        this.enable = false;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        public void commitValue() {
            VSlog.e(NovaUsecaseControllerV1.TAG, "commit sdr2hdr value. whiteBalanceInfo.mWhiteBalanceBlock = " + this.whiteBalanceInfo.mWhiteBalanceBlock);
            NovaUsecaseControllerV1.this.mVisdisplaySetting.setColor(this.colorInfo);
            NovaUsecaseControllerV1.this.mVisdisplaySetting.setColorHue(this.colorHue);
            NovaUsecaseControllerV1.this.mVisdisplaySetting.setSR(this.sr_mode);
            NovaUsecaseControllerV1.this.mVisdisplaySetting.setWhiteBalance(this.whiteBalanceInfo);
        }
    }

    private class SplitScreenModeObserver extends ContentObserver {
        public SplitScreenModeObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            try {
                boolean isSplitMode = Settings.System.getInt(NovaUsecaseControllerV1.this.mContentResolver, NovaUsecaseControllerV1.SPLIT_PANEL_MODE_CHANGE_URI, 0) == 1;
                NovaUsecaseControllerV1.this.mIsMultWindow = isSplitMode;
                int delay = 0;
                VSlog.e(NovaUsecaseControllerV1.TAG, "Split Mode change mIsMultWindow :" + NovaUsecaseControllerV1.this.mIsMultWindow + " foregroundActivity = " + NovaUsecaseControllerV1.this.mCurrentResumedActivityName);
                Message msg = NovaUsecaseControllerV1.this.mHandler.obtainMessage();
                msg.what = 112;
                if (!NovaUsecaseControllerV1.this.mIsMultWindow) {
                    delay = 1500;
                }
                NovaUsecaseControllerV1.this.mHandler.sendMessageDelayed(msg, delay);
            } catch (Exception e) {
                VSlog.e(NovaUsecaseControllerV1.TAG, "Split Mode Observer error cause:" + e);
            }
        }
    }

    boolean isAnalogBypass() {
        return this.mCurUsecaseInfo == null || this.mCurUsecaseInfo.mUsecaseID == 61088;
    }

    private boolean isKeyguardLocked() {
        if (this.mKeyguardManager == null && this.mContext != null) {
            this.mKeyguardManager = (KeyguardManager) this.mContext.getSystemService("keyguard");
        }
        if (this.mKeyguardManager != null) {
            return this.mKeyguardManager.isKeyguardLocked();
        }
        return false;
    }

    public void setVivoColorManager(VivoColorManagerService colorManager) {
        this.mVivoColorModeController = colorManager.getColorModeControllerInstance();
        this.mVivoColorManager = colorManager;
    }

    private boolean isTVmode() {
        return false;
    }

    private boolean hasPinedMode() {
        return this.mAtms.hasPinnedTask();
    }

    private boolean isLandscape() {
        return this.mContext != null && this.mContext.getResources().getConfiguration().orientation == 2;
    }

    public void notifyDanmaku(boolean hasDanmaku, String packageName) {
        VSlog.d(TAG, "notifyDanmaku hasDanmaku = " + hasDanmaku + ", packageName = " + packageName + " currentId = " + this.mCurUsecaseId);
        if (this.mBlastScList.size() > 0 && checkPackageEnable(packageName)) {
            boolean needUpdate = (this.mCurUsecaseId == 61088 && !hasDanmaku) || (this.mCurUsecaseId != 61088 && hasDanmaku);
            if (needUpdate) {
                this.mHasDanmaku = hasDanmaku;
                Message msg = this.mHandler.obtainMessage();
                msg.what = 116;
                msg.obj = packageName;
                removeMessage(116);
                this.mHandler.sendMessageDelayed(msg, 200L);
            }
        }
    }

    private String getBlastScPkg(String blastSc) {
        int startIndex = blastSc.indexOf("[");
        int endIndex = blastSc.indexOf("/");
        if (startIndex < endIndex) {
            return blastSc.substring(startIndex + 1, endIndex);
        }
        return "";
    }

    public void notifySurfaceViewChange(boolean visible, Rect frame, String blastSc) {
        boolean isFullScreenVisible;
        VSlog.d(TAG, "notifySurfaceViewChange visible = " + visible + " frame = " + frame + " islandScape = " + isLandscape() + " frame.width = " + frame.width() + " frame.height() = " + frame.height() + " mScreenWidth = " + this.mScreenWidth + " mScreenHeight " + this.mScreenHeight + " BlastSc = " + blastSc);
        if (!this.ENABLE_IC) {
            return;
        }
        selectPanelResolution();
        if ((frame.width() > this.mScreenHeight * 0.8d && frame.height() > this.mScreenWidth * 0.8d) || (frame.width() > this.mScreenWidth * 0.8d && frame.height() > this.mScreenHeight * 0.8d)) {
            isFullScreenVisible = visible;
        } else {
            isFullScreenVisible = false;
        }
        String packageName = getBlastScPkg(blastSc);
        int size = this.mBlastScList.size();
        synchronized (this.mBlastScList) {
            if (isFullScreenVisible) {
                this.mBlastScList.put(blastSc, frame);
            } else {
                this.mBlastScList.remove(blastSc);
            }
        }
        if (size == 0 || this.mBlastScList.size() == 0 || (isAnalogBypass() && this.mBlastScList.size() > 0)) {
            Message msg = this.mHandler.obtainMessage();
            msg.what = 103;
            if (this.mBlastScList.size() > 0) {
                Map.Entry entry = this.mBlastScList.entrySet().iterator().next();
                String key = entry.getKey();
                msg.obj = getBlastScPkg(key);
                VSlog.d(TAG, "notifySurfaceViewChange isFullScreenVisible = " + isFullScreenVisible + " key = " + key);
            } else {
                msg.obj = packageName;
            }
            removeMessage(103);
            this.mHandler.sendMessageDelayed(msg, 200L);
        }
    }

    public boolean isNovaAvailable() throws NumberFormatException {
        String extic_enable_str = VivoLcmUtils.readKernelNode("/sys/lcm/extic_enable");
        try {
            int enable = Integer.parseInt(extic_enable_str);
            boolean result = enable == 1;
            VSlog.d(TAG, "extic_enable_str = " + extic_enable_str);
            return result;
        } catch (Exception e) {
            VSlog.d(TAG, "parseInt error!");
            return false;
        }
    }

    private boolean isCameraModeNotExit() {
        return this.mVisdisplaySetting.getUsecaseID() == 61102 && !this.mCurrentResumedActivityName.contains("com.android.camera");
    }

    private final class DisplayObserver extends DisplayEventReceiver {
        public DisplayObserver(Handler handler) {
            super(handler.getLooper(), 0, 3);
        }

        public void onModeChanged(long timestampNanos, long physicalDisplayId, int configId, long renderPeriod) {
            try {
                PhysicalDisplay display = PhysicalDisplayManager.getInstance().getPhysicalDisplay(physicalDisplayId);
                if (display != null && display.isMultiConfig()) {
                    NovaUsecaseControllerV1.this.mGlobalFps = display.getSupportedConfigs().get(configId).fps;
                    NovaUsecaseControllerV1.this.mActiveConfigBits = display.getSupportedConfigs().get(configId).configBits;
                    if (NovaUsecaseControllerV1.this.mGlobalFps == NovaUsecaseControllerV1.this.mAccquireFps && NovaUsecaseControllerV1.this.mActiveConfigBits == NovaUsecaseControllerV1.this.mRequestFpsConfigBits && NovaUsecaseControllerV1.this.mFpsLatch != null) {
                        NovaUsecaseControllerV1.this.mFpsLatch.countDown();
                    }
                }
                VSlog.d(NovaUsecaseControllerV1.TAG, "onModeChanged curFps = " + NovaUsecaseControllerV1.this.mGlobalFps + " config.fps = " + GlobalConfigs.getVsyncRate() + " mAccquireFps = " + NovaUsecaseControllerV1.this.mAccquireFps + " configId = " + configId + " configBits = " + NovaUsecaseControllerV1.this.mActiveConfigBits);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        public void onFrameRateOverridesChanged(long timestampNanos, long physicalDisplayId, DisplayEventReceiver.FrameRateOverride[] overrides) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopMonitorThread() {
        VSlog.d(TAG, "stopMonitorThread min = " + this.mMemcMinFps + " max = " + this.mMemcMaxFps + " delay = " + this.mMemcFrameDelay);
        this.mStopListenFps = true;
        this.mHasDanmaku = false;
        if (this.mDanmakuThread != null) {
            this.mDanmakuThread.interrupt();
            this.mDanmakuThread = null;
        }
    }

    private void startMonitorThread() {
        this.mStopListenFps = false;
        this.mLastFrameCount = 0;
        VSlog.d(TAG, "statMonitorThread min = " + this.mMemcMinFps + " max = " + this.mMemcMaxFps + " delay = " + this.mMemcFrameDelay);
        this.mDanmakuThread = new Thread(new Runnable() { // from class: com.android.server.display.color.displayenhance.NovaUsecaseControllerV1.6
            @Override // java.lang.Runnable
            public void run() throws InterruptedException {
                while (!NovaUsecaseControllerV1.this.mStopListenFps) {
                    try {
                        int curCount = NovaUsecaseControllerV1.this.mVisdisplaySetting.getPageClipCount(NovaUsecaseControllerV1.SF_GET_FRAMERATEHELPER_FPS);
                        int fps = (curCount - NovaUsecaseControllerV1.this.mLastFrameCount) / NovaUsecaseControllerV1.this.mMemcFrameDelay;
                        VSlog.d(NovaUsecaseControllerV1.TAG, "cur count = " + curCount + " last = " + NovaUsecaseControllerV1.this.mLastFrameCount + " fps = " + fps);
                        if (fps == 0) {
                            NovaUsecaseControllerV1.this.notifyDanmaku(true, NovaUsecaseControllerV1.this.getPkgNameFromComp(NovaUsecaseControllerV1.this.mCurrentResumedActivityName));
                        } else if (fps < NovaUsecaseControllerV1.this.mMemcMinFps) {
                            NovaUsecaseControllerV1.this.notifyDanmaku(false, NovaUsecaseControllerV1.this.getPkgNameFromComp(NovaUsecaseControllerV1.this.mCurrentResumedActivityName));
                        } else if (fps > NovaUsecaseControllerV1.this.mMemcMaxFps) {
                            NovaUsecaseControllerV1.this.notifyDanmaku(true, NovaUsecaseControllerV1.this.getPkgNameFromComp(NovaUsecaseControllerV1.this.mCurrentResumedActivityName));
                        }
                        NovaUsecaseControllerV1.this.mLastFrameCount = curCount;
                        if (NovaUsecaseControllerV1.this.mBlastScList.size() <= 0 || !NovaUsecaseControllerV1.this.isVideoMemcEnable()) {
                            NovaUsecaseControllerV1.this.stopMonitorThread();
                        }
                        Thread.sleep(NovaUsecaseControllerV1.this.mMemcFrameDelay * 1000);
                    } catch (InterruptedException e) {
                        VSlog.d(NovaUsecaseControllerV1.TAG, "FpsMonitor sleep interrupt!");
                    }
                }
                VSlog.d(NovaUsecaseControllerV1.TAG, "FpsMonitorThread stoped!");
            }
        });
        this.mDanmakuThread.start();
    }
}
