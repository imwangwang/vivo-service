package com.android.server.policy;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.database.SQLException;
import android.hardware.display.DisplayManager;
import android.media.AudioManager;
import android.media.AudioSystem;
import android.media.session.MediaSessionLegacyHelper;
import android.os.Build;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.PowerManagerInternal;
import android.os.Process;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.Vibrator;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.text.TextUtils;
import android.util.FtDeviceInfo;
import android.view.Display;
import android.view.IWindowManager;
import android.view.KeyEvent;
import android.widget.Toast;
import com.android.internal.policy.KeyInterceptionInfo;
import com.android.internal.statusbar.IStatusBarService;
import com.android.internal.telecom.ITelecomService;
import com.android.server.LocalServices;
import com.android.server.accessibility.AccessibilityWaterMark;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoInputState;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.notification.NotificationManagerInternal;
import com.android.server.policy.VivoWMPHook;
import com.android.server.policy.WindowManagerPolicy;
import com.android.server.policy.key.VDC_KEY_J_2;
import com.android.server.policy.key.VivoAIKeyExtend;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.ActivityTaskManagerInternal;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import com.vivo.face.internal.data.CommandConstants;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import com.vivo.services.vivolight.VivoLightManagerInternal;
import com.vivo.vivoaudiopolicy.VivoAudioPolicyManager;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vgc.AbsVivoVgcManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoInputPolicy implements IVivoAdjustmentPolicy {
    private static final String ACTION_AI_KEY_AUTO_TEST = "vivo.intent.action.AI_KEY_AUTO_TEST";
    private static final String ACTION_FACTORY_INT_KEY_TEST = "vivo.intent.action.INT_TEST";
    private static final String ACTION_GAME_PAD_LEFT_KEY_TEST = "vivo.intent.action.GAME_PAD_LEFT_KEY_TEST";
    private static final String ACTION_GAME_PAD_RIGHT_KEY_TEST = "vivo.intent.action.GAME_PAD_RIGHT_KEY_TEST";
    private static final String ACTION_MENU_KEY_AUTO_TEST = "vivo.intent.action..MENU_KEY_AUTO_TEST";
    private static final String ACTION_POWER_KEY_AUTO_TEST = "vivo.intent.action.POWER_KEY_AUTO_TEST";
    private static final String ACTION_TOP_POWER_KEY_TEST = "vivo.intent.action.TOP_POWER_KEY_TEST";
    private static final String ACTION_VOLUME_DOWN_SIDE_KEY_TEST = "vivo.intent.action.VOLUME_DOWN_SIDE_KEY_TEST";
    private static final String ACTION_VOLUME_UP_SIDE_KEY_TEST = "vivo.intent.action.VOLUME_UP_SIDE_KEY_TEST";
    private static final int DISABLE_TOUCH_PAD_SCANCODE = 192;
    private static final int ENABLE_TOUCH_PAD_SCANCODE = 193;
    private static final String GPT_ACTION = "copilot_support_jovi_action";
    private static final String GPT_BASE_CLIENT_PKG = "com.vivo.ai.base.copilot";
    private static final String GPT_CLIENT_PKG = "com.vivo.ai.copilot";
    private static final int JOVI_VOICE_TRIGGER_TIME_OUT = 500;
    private static final String KEY_VIB_MODEL = "EXP1933";
    private static final int MSG_AI_KEY_LONG_PRESS = 104;
    private static final int MSG_NOTIFY_ORITATION_CHANGE = 101;
    private static final int MSG_NOTIFY_SCREEN_OFF = 102;
    private static final int MSG_START_JOVI_VOICE = 103;
    private static final long SCREENSHOT_HANDLER_DELAY_MILLIS = SystemProperties.getInt("persist.vivo.volumekey.delay", 1000);
    private static final String TAG = "VivoInputPolicy";
    private static final long VIVO_SCREENSHOT_CHORD_DEBOUNCE_DELAY_MILLIS = 500;
    private static final long VIVO_SCREENSHOT_CHORD_LONGPRESS_DELAY_MILLIS = 50;
    private static final long VIVO_SCREENSHOT_CHORD_VOLUME_DELAY_MILLIS = 150;
    private boolean getScreenStatus;
    AccessibilityWaterMark mA11WaterMark;
    private ActivityTaskManagerInternal mActivityTaskManagerInternal;
    private AudioManager mAudioManager;
    private Context mContext;
    private boolean mGlobalAiKeyHandled;
    private boolean mGlobalAiKeyTriggered;
    private long mGlobalAiKeyTriggeredTime;
    private boolean mGlobalPowerKeyTriggered;
    private boolean mGlobalVolumeDownKeyTriggered;
    private boolean mGlobalVolumeUpKeyTriggered;
    private Handler mHandler;
    private boolean mHasMultiDisplay;
    private boolean mHasPressurePowerkey;
    private boolean mIsExport;
    private boolean mIsSupportAiKey;
    private boolean mJoviGuideShown;
    private long mMonsterAiKeyDownTime;
    private long mMonsterGamePadKeyDownTime;
    private NotificationManagerInternal mNotificationManager;
    private PhoneWindowManager mPhoneWindowManager;
    private volatile boolean mPowerKeyHandledByJovi;
    private boolean mPowerKeyTriggerJoviVoiceEnabled;
    private PowerManagerInternal mPowerManager;
    private boolean mShouldShowJoviGuide;
    private boolean mSupportFeedbackLra;
    private boolean mTopPowerKeyHandled;
    Vibrator mVibrator;
    private VivoLightManagerInternal mVivoLightManagerInternal;
    private boolean mVivoScreenshotChordEnabled;
    private VivoWMPHook mVivoWMPHook;
    private byte[] mLock = new byte[0];
    private boolean mIsInterceptByCall = false;
    private boolean mInterceptWhenAlarm = false;
    private int mLastDoubleKey = 0;
    private int mKeyDoubleCount = 0;
    private boolean mShouldSnoozeAlarm = true;
    private int mDebugCount = 0;
    private boolean mDisplayChangeAnimating = false;
    private boolean mIsGameRunning = false;
    private long mLastTime = -1;
    private boolean mComboKeyScreenshotEnabled = true;
    private boolean mIsAiKeyHandled = false;
    private boolean mMonsterAiKeyTriggered = false;
    private boolean mMonsterGamePadKeyTriggered = false;
    private boolean mMonsterKeyEnabled = false;
    private boolean mMonsterModeEnabled = false;
    private int mLastKeyCode = 0;
    private boolean mSupportKeyVibrate = false;
    private boolean mInterceptInputHomeKey = false;
    private boolean mInterceptInputBackKey = false;
    private KeyEvent mInterceptedBackEventDown = null;
    private boolean mIsFamilyCare = false;
    private VivoTouchPadControl mVivoTouchPadControl = null;
    private VivoKeyBoardControl mVivoKeyBoardControl = null;
    private boolean mSupportEse = false;
    private boolean mSupportPowerDobuleClickWallet = false;
    private int mDefaultPowerDobuleClickWallet = 0;
    private boolean mIsSNewProduct = false;
    private boolean mIsPowerLongPressGoogleAssistGuideShow = false;
    boolean mSupportPowerLongPressStartGoogleAssistByVgc = false;
    private boolean mNewProjectForGemini = false;
    private boolean mUnSupportGemini = false;
    private List mUnSupportGeminiCountry = Arrays.asList("HK", "MO", "CU", "IR", "KP", "RU", "SY", "UA");
    private boolean mFirstUseGemini = false;
    private Runnable mKeyDoubleClick = new Runnable() { // from class: com.android.server.policy.VivoInputPolicy.1
        @Override // java.lang.Runnable
        public void run() {
            VivoInputPolicy.this.mKeyDoubleCount = 0;
            long now = SystemClock.elapsedRealtime();
            if (VivoInputPolicy.this.mLastTime != -1 && now - VivoInputPolicy.this.mLastTime < VivoNetEvolve.RETRY_INTERVAL_UNIT) {
                VLog.d(VivoInputPolicy.TAG, "Cancel showtoast!");
                return;
            }
            VLog.d(VivoInputPolicy.TAG, "showtoast:" + (SystemClock.elapsedRealtime() - VivoInputPolicy.this.mLastTime));
            VivoInputPolicy.this.mLastTime = now;
            Toast.makeText(VivoInputPolicy.this.mContext, VivoInputPolicy.this.mContext.getResources().getString(51250215), 0).show();
        }
    };
    private boolean mInBSPTestMode = false;
    private int mPressKeyCount = 0;
    private Runnable mResetPressKeyCountRunnable = new Runnable() { // from class: com.android.server.policy.VivoInputPolicy.2
        @Override // java.lang.Runnable
        public void run() {
            VivoInputPolicy.this.mPressKeyCount = 0;
        }
    };
    private boolean mCopilotInstalled = true;
    private Runnable mTriggerMonsterModeRunnable = new Runnable() { // from class: com.android.server.policy.VivoInputPolicy.6
        @Override // java.lang.Runnable
        public void run() {
            VivoInputPolicy.this.changeMonsterStatus();
        }
    };
    private BroadcastReceiver mPowerLongPressForGoogleAssistGuidReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.VivoInputPolicy.7
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent != null && "vivo.intent.action.START_GOOGLE_ASSIST_AND_GLOBAL_ACTIONS".equals(intent.getAction())) {
                VLog.d(VivoInputPolicy.TAG, "receiver broadcast, start google assist and global actions");
                VivoInputPolicy.this.mPhoneWindowManager.startGoogleAssist();
            }
        }
    };
    private boolean mIsPowerLongPressGeminiGuideShow = false;
    private BroadcastReceiver mPowerLongPressForGeminiGuidReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.VivoInputPolicy.8
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent != null && "vivo.intent.action.START_GEMINI_AND_GLOBAL_ACTIONS".equals(intent.getAction())) {
                VLog.d(VivoInputPolicy.TAG, "receiver broadcast, start gemini and global actions");
                VivoInputPolicy.this.mPhoneWindowManager.startGoogleAssist();
            }
        }
    };
    private BroadcastReceiver mPackageChangeReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.VivoInputPolicy.9
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.intent.action.PACKAGE_ADDED".equals(action) || "android.intent.action.PACKAGE_REPLACED".equals(action) || "android.intent.action.PACKAGE_REMOVED".equals(action)) {
                String pkgName = intent.getData().getSchemeSpecificPart();
                if ("com.vivo.wallet".equals(pkgName)) {
                    VivoInputPolicy.this.mHandler.removeCallbacks(VivoInputPolicy.this.mRunnableUpdateVivoPay);
                    VivoInputPolicy.this.mHandler.post(VivoInputPolicy.this.mRunnableUpdateVivoPay);
                }
            }
        }
    };
    private Runnable mRunnableUpdateVivoPay = new Runnable() { // from class: com.android.server.policy.VivoInputPolicy.10
        @Override // java.lang.Runnable
        public void run() {
            VivoInputPolicy.this.updateVivoPayState();
        }
    };
    private boolean walletHasInstalled = false;
    private boolean baseAppInstalled = false;
    private boolean mSupportVosAccessCard = false;
    private Runnable mRunnableUpdateAccessCard = new Runnable() { // from class: com.android.server.policy.VivoInputPolicy.11
        @Override // java.lang.Runnable
        public void run() {
            VivoInputPolicy.this.updateAccessCardState();
        }
    };
    private BroadcastReceiver mJoviChangeReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.VivoInputPolicy.12
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.intent.action.PACKAGE_ADDED".equals(action) || "android.intent.action.PACKAGE_REPLACED".equals(action) || "android.intent.action.PACKAGE_REMOVED".equals(action)) {
                String pkgName = intent.getData().getSchemeSpecificPart();
                if (QoSConstants.PKG_AGENT.equals(pkgName)) {
                    VivoInputPolicy.this.mHandler.removeCallbacks(VivoInputPolicy.this.mRunnableUpdateJoviVoice);
                    VivoInputPolicy.this.mHandler.post(VivoInputPolicy.this.mRunnableUpdateJoviVoice);
                }
            }
        }
    };
    private Runnable mRunnableUpdateJoviVoice = new Runnable() { // from class: com.android.server.policy.VivoInputPolicy.13
        @Override // java.lang.Runnable
        public void run() {
            VivoInputPolicy.this.updateJoviVoiceState();
        }
    };
    boolean mJoviHasInstalled = false;
    boolean mSupportUninstallProject = SystemProperties.getBoolean("ro.vivo.uninstallable.in.launcher.support", false);
    private boolean mInUnderWaterCamera = false;
    ArrayList<KeyState> mKeyDirectList = new ArrayList<>();

    public VivoInputPolicy(PhoneWindowManager phoneWindowManager, Context context, Handler handler) {
        this.mPhoneWindowManager = phoneWindowManager;
        this.mContext = context;
        this.mHandler = handler;
    }

    public void initVivoInputPolicy(Context context, IWindowManager windowManager, WindowManagerPolicy.WindowManagerFuncs windowManagerFuncs) {
        String str;
        VSlog.i(TAG, "initForVivo");
        this.mVivoScreenshotChordEnabled = true;
        this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
        this.mVivoWMPHook = VivoWMPHookCreator.createInstance(context, windowManager, windowManagerFuncs, this);
        this.mIsExport = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
        this.mHasPressurePowerkey = SystemProperties.getInt("persist.vivo.support_press_key", 0) == 1;
        this.mIsSupportAiKey = SystemProperties.getInt("persist.vivo.support.aikey", 0) != 0;
        this.mSupportEse = SystemProperties.getBoolean("persist.vendor.vivo.support.ese", false);
        VivoPayObserver vivoPayObserver = new VivoPayObserver(this.mHandler);
        vivoPayObserver.observe();
        IntentFilter pkgfilter = new IntentFilter("android.intent.action.PACKAGE_ADDED");
        pkgfilter.addAction("android.intent.action.PACKAGE_CHANGED");
        pkgfilter.addAction("android.intent.action.PACKAGE_REMOVED");
        pkgfilter.addDataScheme("package");
        context.registerReceiverAsUser(this.mPackageChangeReceiver, UserHandle.ALL, pkgfilter, null, null, 2);
        this.mHandler.post(this.mRunnableUpdateVivoPay);
        if (SystemProperties.getInt("persist.vivo.support.double_pay_nonnfc", 0) != 1) {
            SystemProperties.set("persist.vivo.support.double_pay_nonnfc", "1");
        }
        if ("vos".equals(FtBuild.getOsName())) {
            AccessCardObserver accessCardObserver = new AccessCardObserver(this.mHandler);
            accessCardObserver.observe();
            this.mHandler.post(this.mRunnableUpdateAccessCard);
        }
        pkgfilter.addAction("android.intent.action.PACKAGE_REMOVED");
        context.registerReceiver(this.mJoviChangeReceiver, pkgfilter, 2);
        this.mHandler.post(this.mRunnableUpdateJoviVoice);
        PowerKeyTriggerJoviVoiceObserver powerKeyTriggerJoviVoiceObserver = new PowerKeyTriggerJoviVoiceObserver(this.mHandler);
        powerKeyTriggerJoviVoiceObserver.observe();
        NavBarLandScapePositionObserver navBarLandScapePositionObserver = new NavBarLandScapePositionObserver(this.mHandler);
        navBarLandScapePositionObserver.observe();
        if (!hasNavigationBar() && SystemProperties.getInt("persist.vivo.game_no_disturb", 0) == 1) {
            GameModeObserver gameModeObserver = new GameModeObserver(this.mHandler);
            gameModeObserver.observe();
        }
        if (this.mHasPressurePowerkey) {
            ComboKeyStatusObserver comboKeyStatusObserver = new ComboKeyStatusObserver(this.mHandler);
            comboKeyStatusObserver.observe();
        }
        MonsterModeObserver monsterModeObserver = new MonsterModeObserver(this.mHandler);
        monsterModeObserver.observe();
        this.mHasMultiDisplay = hasMultiDisplay();
        String product = SystemProperties.get("ro.vivo.product.model", "");
        if (!product.equals("") && KEY_VIB_MODEL.contains(product)) {
            this.mSupportKeyVibrate = true;
            VLog.d(TAG, "interceptKeyBeforeQueueingForVivo key vibrate product = " + product + "mSupportKeyVibrate = " + this.mSupportKeyVibrate);
        } else {
            this.mSupportKeyVibrate = false;
        }
        this.mSupportFeedbackLra = SystemProperties.getInt(Vivo4DGameVibratorService.PROP_DEVICE_SUPPORT_GAME_EFFECT, 0) == 1;
        FamilyCareObserver familyCareObserver = new FamilyCareObserver(this.mHandler);
        familyCareObserver.observe();
        this.mA11WaterMark = new AccessibilityWaterMark(this.mContext, this.mHandler);
        this.mIsSNewProduct = Build.VERSION.DEVICE_INITIAL_SDK_INT / 31 >= 1;
        this.mSupportPowerLongPressStartGoogleAssistByVgc = isSupportPowerLongStartGooleAssistPressByvgc();
        VLog.d(TAG, "mIsSNewProject:" + this.mIsSNewProduct + " mSupportPowerLongPressStartGoogleAssistByVgc:" + this.mSupportPowerLongPressStartGoogleAssistByVgc);
        if (!"vos".equals(FtBuild.getOsName())) {
            str = "";
        } else if (this.mIsSNewProduct || this.mSupportPowerLongPressStartGoogleAssistByVgc) {
            VivoPowerLongPressObserver vivoPowerLongPressObserver = new VivoPowerLongPressObserver(this.mHandler);
            vivoPowerLongPressObserver.observe();
            IntentFilter filter = new IntentFilter();
            filter.addAction("vivo.intent.action.START_GOOGLE_ASSIST_AND_GLOBAL_ACTIONS");
            str = "";
            context.registerReceiver(this.mPowerLongPressForGoogleAssistGuidReceiver, filter, "com.vivo.permission.START_GOOGLE_ASSIST_AND_GLOBAL_ACTIONS", null, 2);
        } else {
            str = "";
        }
        this.mNewProjectForGemini = Build.VERSION.DEVICE_INITIAL_SDK_INT / 35 >= 1;
        String region = SystemProperties.get("ro.product.country.region", str);
        if (this.mUnSupportGeminiCountry.contains(region)) {
            this.mUnSupportGemini = true;
        }
        if ("vos".equals(FtBuild.getOsName()) && this.mNewProjectForGemini && !this.mUnSupportGemini) {
            VivoPowerGeminiObserver vivoPowerGeminiObserver = new VivoPowerGeminiObserver(this.mHandler);
            vivoPowerGeminiObserver.observe();
            IntentFilter filter1 = new IntentFilter();
            filter1.addAction("vivo.intent.action.START_GEMINI_AND_GLOBAL_ACTIONS");
            context.registerReceiver(this.mPowerLongPressForGeminiGuidReceiver, filter1, "com.vivo.permission.START_GEMINI_AND_GLOBAL_ACTIONS", null, 2);
        }
        this.mFirstUseGemini = Settings.Global.getInt(this.mContext.getContentResolver(), "first_add_gemini_guide", 0) == 0;
        VivoInputState.getInstance().initializeVivoInputState(windowManagerFuncs);
        this.mInBSPTestMode = SystemProperties.getInt("ro.factory.bsptmode", 0) == 1;
        this.mActivityTaskManagerInternal = (ActivityTaskManagerInternal) LocalServices.getService(ActivityTaskManagerInternal.class);
        UnderWaterCameraObserver underWaterCameraObserver = new UnderWaterCameraObserver(this.mHandler);
        underWaterCameraObserver.observe();
        if ("tablet".equals(FtDeviceInfo.getDeviceType())) {
            this.mVivoTouchPadControl = new VivoTouchPadControl(context, this.mHandler);
            this.mVivoKeyBoardControl = new VivoKeyBoardControl(context, this.mHandler, this.mPhoneWindowManager);
        }
    }

    public boolean isMusicActive() {
        if (this.mAudioManager != null) {
            return this.mAudioManager.isMusicActive() || this.mAudioManager.isMusicActiveRemotely() || AudioSystem.isStreamActive(0, 50);
        }
        VLog.w("WindowManager", "isMusicActive: couldn't get AudioManager reference");
        return false;
    }

    public boolean isAlarmActive() {
        return AudioSystem.isStreamActive(4, 0);
    }

    private boolean waitForVivo(final WindowManagerPolicy.ScreenOnListener screenOnListener) {
        if (screenOnListener != null) {
            boolean hasWindow = this.mVivoWMPHook.onScreenTurnedOn(new VivoWMPHook.ShowListener() { // from class: com.android.server.policy.VivoInputPolicy.3
                @Override // com.android.server.policy.VivoWMPHook.ShowListener
                public void onShown(IBinder windowToken) {
                    VivoInputPolicy.this.waitForWindowDrawn(windowToken, screenOnListener);
                }
            });
            return hasWindow;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void waitForWindowDrawn(IBinder windowToken, WindowManagerPolicy.ScreenOnListener screenOnListener) {
    }

    public void finishScreenTurningOn() {
        this.mVivoWMPHook.onScreenTurnedOn(new VivoWMPHook.ShowListener() { // from class: com.android.server.policy.VivoInputPolicy.4
            @Override // com.android.server.policy.VivoWMPHook.ShowListener
            public void onShown(IBinder windowToken) {
                if (windowToken != null) {
                    VivoInputPolicy.this.mVivoWMPHook.finishScreenTurningOn(windowToken);
                }
            }
        });
    }

    private void notifyWindowsDrawn(IBinder appToken) {
        this.mVivoWMPHook.notifyWindowsDrawn(appToken);
    }

    private void performAudioFeedback() {
        AudioManager audioManager = (AudioManager) this.mContext.getSystemService("audio");
        if (audioManager == null) {
            VLog.w(TAG, "Couldn't get audio manager");
        } else {
            audioManager.playSoundEffect(0);
        }
    }

    private ITelecomService getITelecom() {
        return ITelecomService.Stub.asInterface(ServiceManager.getService("telecom"));
    }

    /* JADX WARN: Removed duplicated region for block: B:397:0x07e5  */
    /* JADX WARN: Removed duplicated region for block: B:400:0x07f5  */
    /* JADX WARN: Removed duplicated region for block: B:404:0x0809  */
    /* JADX WARN: Removed duplicated region for block: B:411:0x0821  */
    /* JADX WARN: Removed duplicated region for block: B:418:0x0849  */
    /* JADX WARN: Removed duplicated region for block: B:427:0x089e A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:444:0x08e7  */
    /* JADX WARN: Removed duplicated region for block: B:446:0x0907  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int interceptKeyBeforeQueueing(android.view.KeyEvent r34, int r35, boolean r36, boolean r37) {
        /*
            Method dump skipped, instructions count: 2449
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.VivoInputPolicy.interceptKeyBeforeQueueing(android.view.KeyEvent, int, boolean, boolean):int");
    }

    /* JADX WARN: Unreachable blocks removed: 2, instructions: 3 */
    public int interceptKeyBeforeDispatching(KeyInterceptionInfo keyInterceptionInfo, KeyEvent event, int policyFlags, boolean keyguardOn) throws Throwable {
        int result;
        int keyCode = event.getKeyCode();
        int repeatCount = event.getRepeatCount();
        event.getMetaState();
        event.getFlags();
        boolean down = event.getAction() == 0;
        boolean up = event.getAction() == 1;
        boolean canceled = event.isCanceled();
        boolean isLongPress = event.isLongPress();
        VLog.d(TAG, "interceptKeyTi keyCode=" + keyCode + " down=" + down + " repeatCount=" + repeatCount + " keyguardOn=" + keyguardOn + " canceled=" + canceled);
        VLog.d(TAG, "intercept win = " + keyInterceptionInfo);
        synchronized (this.mLock) {
            try {
                IVivoKeyBeforeDispatchingListener listener = this.mVivoWMPHook.getKeyBeforeDispatchingListener().get(keyCode);
                if (listener != null) {
                    try {
                        int indeResult = listener.onInterceptKeyBeforeDispatching(keyInterceptionInfo, event, policyFlags, keyguardOn);
                        if (indeResult != -100) {
                            try {
                                VLog.i(TAG, listener + " handled keyCode=" + keyCode);
                                return indeResult;
                            } catch (Throwable th) {
                                th = th;
                                while (true) {
                                    try {
                                        throw th;
                                    } catch (Throwable th2) {
                                        th = th2;
                                    }
                                }
                            }
                        }
                    } catch (Throwable th3) {
                        th = th3;
                    }
                }
                try {
                    switch (keyCode) {
                        case 24:
                        case 25:
                            MediaSessionLegacyHelper.getHelper(this.mContext).sendVolumeKeyEvent_cust(event);
                            if (down) {
                                this.getScreenStatus = this.mPhoneWindowManager.isScreenOn();
                            } else if (up && this.mPhoneWindowManager.isScreenOn() != this.getScreenStatus) {
                                VLog.d(TAG, "getScreenStatus is different");
                            }
                            if (!this.getScreenStatus) {
                                boolean isMusicActive = this.mAudioManager.isMusicActive() || this.mAudioManager.isMusicActiveRemotely();
                                boolean isVoiceCall = AudioSystem.isStreamActive(0, 50);
                                boolean isBeepAlert = AudioSystem.isStreamActive(4, 50);
                                if (isMusicActive || isVoiceCall || isBeepAlert) {
                                    VLog.d(TAG, "sendVolumeKeyEvent. isMusicActive:" + isMusicActive + " isVoiceCall:" + isVoiceCall + " isBeepAlert:" + isBeepAlert);
                                    MediaSessionLegacyHelper.getHelper(this.mContext).sendVolumeKeyEvent(event, Integer.MIN_VALUE, (isVoiceCall || isBeepAlert) ? false : true);
                                    return -1;
                                }
                            }
                            StringBuilder keycodeinfo = new StringBuilder();
                            if (keyInterceptionInfo != null && !TextUtils.isEmpty(keyInterceptionInfo.mOwningPackage)) {
                                keycodeinfo.append("RecordLKBVolumeKeyEvent");
                                keycodeinfo.append(",pkgName:").append(keyInterceptionInfo.mOwningPackage);
                                keycodeinfo.append(",keyCode:").append(keyCode);
                                keycodeinfo.append(",down:").append(down);
                                VivoAudioPolicyManager.getInstance().setVivoAudioPolicyParameters(keycodeinfo.toString());
                                break;
                            }
                            break;
                        case 51:
                            if (!"tablet".equals(FtDeviceInfo.getDeviceType()) || !down || repeatCount != 0 || !event.isMetaPressed()) {
                                break;
                            } else {
                                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(10, keyInterceptionInfo != null ? keyInterceptionInfo.mOwningPackage : null, event.getDeviceId());
                                break;
                            }
                        case 59:
                        case 60:
                            if ("tablet".equals(FtDeviceInfo.getDeviceType()) && !down && this.mLastKeyCode == keyCode && !event.isCtrlPressed() && !event.isAltPressed() && !event.isMetaPressed()) {
                                VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(VDC_FOR_PAD_J_1.getInstance().isMacMode() ? 42 : 7, keyInterceptionInfo != null ? keyInterceptionInfo.mOwningPackage : null, event.getDeviceId());
                                break;
                            } else {
                                break;
                            }
                            break;
                    }
                    if ("tablet".equals(FtDeviceInfo.getDeviceType()) && down && repeatCount == 0 && event.isAltPressed() && event.isShiftPressed()) {
                        VDC_FOR_PAD_J_1.getInstance().recordForKeyboardShortcut(9, keyInterceptionInfo != null ? keyInterceptionInfo.mOwningPackage : null, event.getDeviceId());
                    }
                    if (keyCode == 3 && isLongPress) {
                        int privateFlags = keyInterceptionInfo != null ? keyInterceptionInfo.layoutParamsPrivateFlags : 0;
                        boolean isDisableLongPress = (VivoPolicyConstant.PRIVATE_FLAG_DISABLE_HOMEKEY_LONGPRESS & privateFlags) != 0;
                        if (!isDisableLongPress) {
                            isDisableLongPress = VivoPolicyUtil.isSPSMode() || VivoPolicyUtil.isDrivingMode();
                        }
                        if (isDisableLongPress) {
                            VLog.i("WindowManager", "Home key long press is disabled.");
                            return -1;
                        }
                    }
                    if (this.mVivoKeyBoardControl == null || (result = this.mVivoKeyBoardControl.interceptKeyBeforeDispatching(keyInterceptionInfo, event, policyFlags, keyguardOn)) == -100) {
                        return -100;
                    }
                    VLog.d(TAG, "VivoKeyBoardControl BeforeDispatching handled keyCode=" + keyCode + " result:" + result);
                    return result;
                } catch (Throwable th4) {
                    th = th4;
                    while (true) {
                        throw th;
                    }
                }
            } catch (Throwable th5) {
                th = th5;
            }
        }
    }

    public void interceptScreenshotChord(long delay) {
        if (this.mVivoScreenshotChordEnabled) {
            if (this.mComboKeyScreenshotEnabled) {
                VLog.d(TAG, "interceptScreenshotChord postScreenshot. delay:" + delay);
                WindowState focusedWindow = this.mPhoneWindowManager.mDefaultDisplayPolicy.getFocusedWindow();
                String wins = focusedWindow != null ? focusedWindow.toString() : " ";
                if (wins != null && wins.contains("com.ndt.sidekey.hwtest.core.HwTestActivity")) {
                    VLog.w(TAG, "interceptScreenshotChordForVivo HwTestActivity skip Screenshot. ");
                    return;
                }
                if (this.mPowerManager == null) {
                    this.mPowerManager = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
                }
                if (this.mPowerManager.getLastModeStatus() == 1) {
                    VLog.d(TAG, "LastMode not support for ScreenShot");
                    return;
                } else {
                    if (this.mInUnderWaterCamera && topActivityIsCamera()) {
                        VLog.d(TAG, "underwater camera not support key combination screenshot");
                        return;
                    }
                    this.mPhoneWindowManager.takeScreenshot(1, delay);
                }
            }
            this.mShouldSnoozeAlarm = false;
        }
    }

    private void changeUpslideState(boolean down, boolean canceled) {
        try {
            IStatusBarService sbs = this.mPhoneWindowManager.getStatusBarService();
            if (sbs != null) {
                VivoPolicyUtil.invokeMethod(sbs, "changeUpslideState", new Class[]{Boolean.TYPE, Boolean.TYPE}, new Object[]{Boolean.valueOf(down), Boolean.valueOf(canceled)});
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean checkBaseRequirement(KeyEvent event, boolean down, int keyCode, int policyFlags) {
        boolean isInjected = (16777216 & policyFlags) != 0 && (policyFlags & 2) == 0;
        VLog.d(TAG, "checkBaseRequirement inJected : " + isInjected);
        if (isInjected || 501 == keyCode || !down || event.getRepeatCount() != 0) {
            return false;
        }
        if ((policyFlags & 2) != 0 || 82 == keyCode || 3 == keyCode || 4 == keyCode) {
            return true;
        }
        return false;
    }

    private void performVirtualKeyHapticFeedback(KeyEvent event, int policyFlags, boolean isScreenOn, boolean keyguardActive) {
        boolean down = event.getAction() == 0;
        int keyCode = event.getKeyCode();
        boolean alwaysWhenEnable = 3 == keyCode;
        if ((!keyguardActive || alwaysWhenEnable) && checkBaseRequirement(event, down, keyCode, policyFlags)) {
            int effectId = 1;
            if (this.mSupportFeedbackLra && (82 == keyCode || 3 == keyCode || 4 == keyCode)) {
                effectId = 133;
            }
            performHapticFeedback(effectId, false, alwaysWhenEnable);
        }
    }

    private void performVirtualKeyAudioFeedback(KeyEvent event, int policyFlags, boolean isScreenOn, boolean keyguardActive) {
        boolean isInjected = (16777216 & policyFlags) != 0 && (policyFlags & 2) == 0;
        int keyCode = event.getKeyCode();
        boolean down = event.getAction() == 0;
        if (!down || event.getRepeatCount() != 0 || isInjected || keyguardActive) {
            return;
        }
        AudioManager audioManager = (AudioManager) this.mContext.getSystemService("audio");
        if (audioManager == null) {
            VLog.w(TAG, "Couldn't get audio manager");
        }
        switch (keyCode) {
            case 3:
            case 4:
            case 82:
                audioManager.playSoundEffect(0);
                break;
        }
    }

    public boolean checkDisableGlobalActionsDialog() {
        boolean disabled = this.mVivoWMPHook.checkDisableGlobalActionsDialog();
        if (disabled) {
            VLog.w(TAG, "checkDisableGlobalActionsDialog is true, return here!");
        }
        return disabled;
    }

    public void screenTurningOff(int displayId) {
        this.mVivoWMPHook.onScreenTurnedOff(displayId);
        if (this.mA11WaterMark != null) {
            this.mA11WaterMark.screenTurnedOff(displayId);
        }
        if (this.mVivoTouchPadControl != null) {
            this.mVivoTouchPadControl.onScreenOff();
        }
    }

    public void screenTurnedOn(int displayId) {
        this.mVivoWMPHook.screenTurnedOn(displayId);
        if (this.mA11WaterMark != null) {
            this.mA11WaterMark.screenTurnedOn(displayId);
        }
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public void sendMediaKeyEvent(KeyEvent event) {
        this.mPhoneWindowManager.sendMediaKeyEvent(event);
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public boolean performHapticFeedback(int effectId, boolean always, boolean alwaysWhenEnable) {
        if (!always) {
            boolean hapticsDisabled = Settings.System.getIntForUser(this.mContext.getContentResolver(), "haptic_feedback_enabled", 0, -2) == 0;
            if (!hapticsDisabled && alwaysWhenEnable) {
                always = true;
            }
        }
        return this.mPhoneWindowManager.performHapticFeedback(Process.myUid(), this.mContext.getOpPackageName(), effectId, always, "Vivo Policy", false);
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public void handleMetaKeyEvent() {
        this.mPhoneWindowManager.handleMetaKeyEvent();
    }

    private void printf(String msg) {
        VivoWMPHook.printf(msg);
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public Display getDisplay() {
        return this.mPhoneWindowManager.mDefaultDisplay;
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public boolean isAIKeyHandled() {
        return this.mGlobalAiKeyHandled || this.mIsAiKeyHandled || this.mMonsterGamePadKeyTriggered;
    }

    public void onUserSwitched() {
        this.mVivoWMPHook.onUserSwitched();
        updateMonsterModeSettings();
        updateComboKeyStatus();
        updateGameSetting();
        updateVivoPaySettings();
        updatePowerKeyTriggerJoviVoiceSettings();
        updateVivoPowerLongPressSettings();
        updateUnderWaterCameraSetting();
        this.mA11WaterMark.onUserSwitched();
        updateVivoGeminiSettings();
        updateVivoPayState();
        if ("vos".equals(FtBuild.getOsName())) {
            updateAccessCardSettings();
        }
        if (this.mVivoTouchPadControl != null) {
            this.mVivoTouchPadControl.onUserChange();
        }
        if (this.mVivoKeyBoardControl != null) {
            this.mVivoKeyBoardControl.onUserChange();
        }
    }

    public void onKeyGuardChange(boolean isShowing) {
        this.mA11WaterMark.onKeyGuardChange(isShowing);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateGameSetting() {
        try {
            ContentResolver resolver = this.mContext.getContentResolver();
            boolean isGameModeOn = Settings.System.getIntForUser(resolver, VivoAIKeyExtend.GAME_DISTURB_ENABLED, 0, -2) == 1;
            String curActiveGame = Settings.System.getStringForUser(resolver, "current_game_package", -2);
            String gameList = Settings.System.getStringForUser(resolver, "enabled_shield_bottom_button", -2);
            if (isGameModeOn && !"".equals(curActiveGame) && gameList != null && curActiveGame != null && gameList.contains(curActiveGame)) {
                this.mIsGameRunning = true;
            } else {
                this.mIsGameRunning = false;
            }
            VLog.d(TAG, "updateGameSetting gameModeOn = " + isGameModeOn + " ,activeGame = [" + curActiveGame + "] ,gameList = [" + gameList + "] ,isGameRunning = " + this.mIsGameRunning);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void startVivoPay() {
        if (!this.mPhoneWindowManager.isUserSetupComplete()) {
            VLog.d(TAG, "device is not ready for startVivoPay");
            return;
        }
        if (this.mNotificationManager == null) {
            this.mNotificationManager = (NotificationManagerInternal) LocalServices.getService(NotificationManagerInternal.class);
        }
        if (this.mNotificationManager.isMeditationMode()) {
            VLog.d(TAG, "MeditationMode not support for doubleclick vivopay");
            return;
        }
        if (this.mPowerManager == null) {
            this.mPowerManager = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
        }
        if (this.mPowerManager.getLastModeStatus() == 1) {
            VLog.d(TAG, "LastMode not support for doubleclick vivopay");
            return;
        }
        if (this.mInUnderWaterCamera && topActivityIsCamera()) {
            VLog.d(TAG, "underwater camera not support startvivopay");
            return;
        }
        VLog.d(TAG, "Starting vivo pay, walletHasInstalled is " + this.walletHasInstalled + ", baseAppInstalled = " + this.baseAppInstalled);
        if ("vos".equals(FtBuild.getOsName())) {
            VLog.d(TAG, "Vos Starting AccessCard");
            Intent intent = new Intent();
            intent.setAction("vivo.intent.action.NFC_BUS_SWINGSPLASH");
            intent.putExtra("lb_from", "2");
            this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
            return;
        }
        try {
            Intent intent2 = new Intent();
            if (this.walletHasInstalled) {
                intent2.setAction("vivo.intent.action.NFC_BUS_SWINGSPLASH");
            } else if (this.baseAppInstalled) {
                intent2.setAction("vivo.intent.action.NFC_BASEAPP_SWIPE_ACTIVITY");
            }
            intent2.putExtra("lb_from", "2");
            this.mContext.startActivityAsUser(intent2, UserHandle.CURRENT);
        } catch (Exception e) {
            VLog.d(TAG, "VIVO PAY: start vivo pay cause exception: " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVivoPaySettings() {
        ContentResolver resolver = this.mContext.getContentResolver();
        boolean doublePressOnPowerStartVivoPayEnable = Settings.System.getIntForUser(resolver, "com_vivo_wallet_nfc_support_double_click", this.mDefaultPowerDobuleClickWallet, -2) == 1;
        if (!this.mSupportPowerDobuleClickWallet) {
            VLog.d(TAG, "not support dobule click wallet support:" + doublePressOnPowerStartVivoPayEnable);
            doublePressOnPowerStartVivoPayEnable = false;
        }
        if (doublePressOnPowerStartVivoPayEnable) {
            this.mPhoneWindowManager.mDoublePressOnPowerBehavior = 4;
        } else {
            this.mPhoneWindowManager.mDoublePressOnPowerBehavior = 0;
        }
    }

    private final class AccessCardObserver extends ContentObserver {
        public AccessCardObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Secure.getUriFor("settings_secure_double_click_to_open_access_card"), false, this, -1);
            VivoInputPolicy.this.updateAccessCardSettings();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateAccessCardSettings();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAccessCardSettings() {
        ContentResolver resolver = this.mContext.getContentResolver();
        boolean doubleVosPressOnPowerStartVivoPayEnable = Settings.Secure.getIntForUser(resolver, "settings_secure_double_click_to_open_access_card", 1, -2) == 1;
        VLog.d(TAG, "update AccessCard settings is " + doubleVosPressOnPowerStartVivoPayEnable + ", apk support is " + this.mSupportVosAccessCard);
        if (!this.mSupportVosAccessCard) {
            VLog.d(TAG, "not support dobule AccessCard because metadata");
            doubleVosPressOnPowerStartVivoPayEnable = false;
        }
        this.mPhoneWindowManager.updateAccessCardSettings(doubleVosPressOnPowerStartVivoPayEnable);
        if (doubleVosPressOnPowerStartVivoPayEnable) {
            this.mPhoneWindowManager.mDoublePressOnPowerBehavior = 4;
        } else {
            this.mPhoneWindowManager.mDoublePressOnPowerBehavior = 0;
        }
    }

    private TelecomManager getTelecommService() {
        return (TelecomManager) this.mContext.getSystemService("telecom");
    }

    private boolean checkAppInstalled(String packageName) throws PackageManager.NameNotFoundException {
        PackageInfo pkgInfo;
        PackageManager packageManager = this.mContext.getPackageManager();
        try {
            pkgInfo = packageManager.getPackageInfo(packageName, 0);
        } catch (Exception e) {
            VLog.w(TAG, "VivoInputPolicy getPackageInfo " + e.toString());
        }
        if (pkgInfo == null) {
            return false;
        }
        return true;
    }

    private boolean checkAppMetaData(String packageName, String appdata) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = this.mContext.getPackageManager();
        try {
            PackageInfo pkgInfo = packageManager.getPackageInfo(packageName, 128);
            if (pkgInfo == null || pkgInfo.applicationInfo.metaData == null) {
                return false;
            }
            boolean supportMetaData = pkgInfo.applicationInfo.metaData.getBoolean(appdata);
            VLog.d(TAG, " support meta is " + supportMetaData + ", package is " + packageName);
            return supportMetaData;
        } catch (Exception e) {
            VLog.w(TAG, "VivoInputPolicy checkAppMetaData " + e.toString());
        }
        return false;
    }

    private boolean checkJoviVoiceInstalled() throws PackageManager.NameNotFoundException {
        boolean mIsOS5 = FtBuild.getRomVersion() >= 15.0f;
        boolean isCopilotBaseInstalled = checkAppInstalled(GPT_BASE_CLIENT_PKG);
        this.mCopilotInstalled = checkAppInstalled("com.vivo.ai.copilot");
        boolean supportMetaData = checkAppMetaData(GPT_BASE_CLIENT_PKG, GPT_ACTION);
        int isCopilotSupportJoviVersion = SystemProperties.getInt("persist.vivo.jovi_in_copilot", 0);
        VLog.d(TAG, "need check joviVoice installed is " + this.mCopilotInstalled + ", base app installed is " + isCopilotBaseInstalled + ", support is " + supportMetaData + ", isCopilotSupportJoviVersion is " + isCopilotSupportJoviVersion);
        return mIsOS5 && (this.mCopilotInstalled || isCopilotBaseInstalled) && (supportMetaData || isCopilotSupportJoviVersion > 0);
    }

    private void startJoviVoice(int keyCode) {
        if (this.mNotificationManager == null) {
            this.mNotificationManager = (NotificationManagerInternal) LocalServices.getService(NotificationManagerInternal.class);
        }
        if (this.mNotificationManager.isMeditationMode()) {
            VLog.d(TAG, "MeditationMode not support for doubleclick JoviVoice");
            return;
        }
        if (this.mPowerManager == null) {
            this.mPowerManager = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
        }
        if (this.mPowerManager.getLastModeStatus() == 1) {
            VLog.d(TAG, "LastMode not support for doubleclick JoviVoice");
            return;
        }
        if (this.mIsSupportAiKey) {
            VLog.d(TAG, "device has AI key");
            return;
        }
        if (!this.mPhoneWindowManager.isUserSetupComplete()) {
            VLog.e(TAG, "device not setup!");
            return;
        }
        if (this.mInUnderWaterCamera && topActivityIsCamera()) {
            VLog.d(TAG, "underwater camera not support startJoviVoice");
            return;
        }
        if (!this.mPowerKeyTriggerJoviVoiceEnabled && this.mShouldShowJoviGuide && !this.mJoviGuideShown) {
            boolean isStartGuide = startJoviVoiceGudie();
            if (isStartGuide) {
                if (keyCode == 26) {
                    this.mPowerKeyHandledByJovi = true;
                    return;
                }
                return;
            }
            VLog.d(TAG, "to start jovi guide failed.");
            return;
        }
        boolean isStartGuide2 = this.mPowerKeyTriggerJoviVoiceEnabled;
        if (!isStartGuide2) {
            VLog.d(TAG, "power key trigger jovi voice not enable");
            return;
        }
        if (keyCode == 26) {
            this.mPowerKeyHandledByJovi = true;
        }
        Intent intent = new Intent("com.vivo.intent.action.WAKEUP_AGENT_BY_POWER");
        if (checkJoviVoiceInstalled()) {
            if (this.mCopilotInstalled) {
                intent.setPackage("com.vivo.ai.copilot");
            } else {
                intent.setPackage(GPT_BASE_CLIENT_PKG);
            }
        } else if (this.mJoviHasInstalled) {
            intent.setPackage(QoSConstants.PKG_AGENT);
        } else if (this.mSupportUninstallProject) {
            intent.setPackage("com.vivo.base.agent");
        }
        try {
            VLog.d(TAG, "startJoviVoice mJoviHasInstalled is " + this.mJoviHasInstalled + ", mSupportUninstallProject is " + this.mSupportUninstallProject + ", mCopilotInstalled is " + this.mCopilotInstalled);
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
            VDC_KEY_J_2.VDC_KEY_FUNCTION(1);
        } catch (Exception e) {
            VLog.e(TAG, "startJoviVoice failed : " + e);
        }
    }

    private boolean startJoviVoiceGudie() {
        Intent intent = new Intent("com.vivo.intent.action.POWER_KEY_GUIDE");
        if (checkJoviVoiceInstalled()) {
            if (this.mCopilotInstalled) {
                intent.setPackage("com.vivo.ai.copilot");
            } else {
                intent.setPackage(GPT_BASE_CLIENT_PKG);
            }
        } else if (this.mJoviHasInstalled) {
            intent.setPackage(QoSConstants.PKG_AGENT);
        } else if (this.mSupportUninstallProject) {
            intent.setPackage("com.vivo.base.agent");
        }
        try {
            VLog.d(TAG, "startJoviVoiceGudie mJoviHasInstalled is " + this.mJoviHasInstalled + ", mSupportUninstallProject is " + this.mSupportUninstallProject);
            ComponentName componentName = this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
            if (componentName != null) {
                return true;
            }
            return false;
        } catch (Exception e) {
            VLog.e(TAG, "startJoviVoiceGudie failed : " + e);
            return false;
        }
    }

    private void processRotation(int rotation) {
    }

    public boolean getInterceptWhenAlarm() {
        return this.mInterceptWhenAlarm;
    }

    public void setInterceptWhenAlarm(boolean intercept) {
        this.mInterceptWhenAlarm = intercept;
    }

    public void notifyScreenOff() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.policy.VivoInputPolicy.5
            @Override // java.lang.Runnable
            public void run() {
                VLog.d(VivoInputPolicy.TAG, "sendPowerKeyScreenOffBroadcast.");
                VivoPolicyUtil.sendPowerKeyScreenOffBroadcast(VivoInputPolicy.this.mContext);
            }
        });
    }

    public boolean isSupportForLongPressHome() {
        if (!this.mIsExport) {
            VLog.w(TAG, "Not support longpress home");
        }
        return this.mIsExport;
    }

    public boolean interceptHomeKey() {
        if (VivoPolicyUtil.isSPSMode()) {
            VivoPolicyUtil.launchSPS(this.mContext);
            VLog.d(TAG, "launchSPS.");
            return true;
        }
        if (VivoPolicyUtil.isDrivingMode()) {
            VivoPolicyUtil.launchDrivingMode(this.mContext);
            VLog.d(TAG, "launchDriving.");
            return true;
        }
        if (VivoPolicyUtil.isMotorMode(this.mContext)) {
            VivoPolicyUtil.launchMotorMode(this.mContext);
            VLog.d(TAG, "launchMotorMode.");
            return true;
        }
        if (this.mIsFamilyCare) {
            VivoPolicyUtil.launchFamilyCareRemindActivity(this.mContext);
            VLog.d(TAG, "launchFamilyCareRemindActivity.");
            return true;
        }
        return false;
    }

    public int interceptPowerKeyDown(KeyEvent event, boolean interactive, boolean hungUp, boolean interceptedByKeyCombination) {
        SystemClock.uptimeMillis();
        boolean z = false;
        this.mPhoneWindowManager.mPowerKeyHandled = this.mPhoneWindowManager.mPowerKeyHandled || this.mIsInterceptByCall;
        VLog.d(TAG, "powerKeyHandled=" + this.mPhoneWindowManager.mPowerKeyHandled + ", hungUp=" + hungUp + ", interceptedByKeyCombination=" + interceptedByKeyCombination + ", interceptByCall = " + this.mIsInterceptByCall + ", mHasMultiDisplay= " + this.mHasMultiDisplay);
        if (interactive && !this.mPhoneWindowManager.isKeyguardLocked() && !this.mPhoneWindowManager.mPowerKeyHandled) {
            z = true;
        }
        this.mShouldShowJoviGuide = z;
        return -100;
    }

    public boolean startJoviVoiceByPowerKey() {
        this.mPowerKeyHandledByJovi = false;
        startJoviVoice(26);
        VLog.d(TAG, "startJoviVoiceByPowerKey mPowerKeyHandledByJovi=" + this.mPowerKeyHandledByJovi);
        return this.mPowerKeyHandledByJovi;
    }

    public int handleHomeButton(KeyInterceptionInfo keyInterceptionInfo) {
        if (keyInterceptionInfo == null || (keyInterceptionInfo.vivoFlags & 1) == 0) {
            return 1;
        }
        VLog.i(TAG, "Dispatching home key to app window:" + keyInterceptionInfo);
        return 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePowerKeyTriggerJoviVoiceSettings() {
        ContentResolver resolver = this.mContext.getContentResolver();
        this.mPowerKeyTriggerJoviVoiceEnabled = Settings.System.getIntForUser(resolver, "vivo_jovi_power_wakeup_switch", 0, -2) == 1;
        if (checkAppMetaData(GPT_BASE_CLIENT_PKG, GPT_ACTION)) {
            this.mJoviGuideShown = Settings.Global.getInt(resolver, "vivo_jovi_power_wakeup_guide_shown", 0) == 1;
        } else {
            this.mJoviGuideShown = Settings.System.getIntForUser(resolver, "vivo_jovi_power_wakeup_guide_shown", 0, -2) == 1;
        }
    }

    private final class GameModeObserver extends ContentObserver {
        public GameModeObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.System.getUriFor(VivoAIKeyExtend.GAME_DISTURB_ENABLED), false, this, -1);
            resolver.registerContentObserver(Settings.System.getUriFor("current_game_package"), false, this, -1);
            resolver.registerContentObserver(Settings.System.getUriFor("enabled_shield_bottom_button"), false, this, -1);
            VivoInputPolicy.this.updateGameSetting();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateGameSetting();
        }
    }

    private final class VivoPayObserver extends ContentObserver {
        public VivoPayObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.System.getUriFor("com_vivo_wallet_nfc_support_double_click"), false, this, -1);
            VivoInputPolicy.this.updateVivoPaySettings();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateVivoPaySettings();
        }
    }

    private final class PowerKeyTriggerJoviVoiceObserver extends ContentObserver {
        public PowerKeyTriggerJoviVoiceObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.System.getUriFor("vivo_jovi_power_wakeup_switch"), false, this, -1);
            resolver.registerContentObserver(Settings.Global.getUriFor("vivo_jovi_power_wakeup_guide_shown"), false, this, -1);
            resolver.registerContentObserver(Settings.System.getUriFor("vivo_jovi_power_wakeup_guide_shown"), false, this, -1);
            VivoInputPolicy.this.updatePowerKeyTriggerJoviVoiceSettings();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updatePowerKeyTriggerJoviVoiceSettings();
        }
    }

    private final class NavBarLandScapePositionObserver extends ContentObserver {
        public NavBarLandScapePositionObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Secure.getUriFor("nav_bar_landscape_position"), false, this, -1);
            VivoInputPolicy.this.updateNavBarLandScapePosition();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateNavBarLandScapePosition();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNavBarLandScapePosition() {
    }

    class ComboKeyStatusObserver extends ContentObserver {
        public ComboKeyStatusObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.System.getUriFor("combo_keys_press_shot_switch"), false, this, -1);
            VivoInputPolicy.this.updateComboKeyStatus();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateComboKeyStatus();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateComboKeyStatus() {
        this.mComboKeyScreenshotEnabled = Settings.System.getIntForUser(this.mContext.getContentResolver(), "combo_keys_press_shot_switch", 1, -2) == 1;
    }

    private final class DisplayChangeAnimatingObserver extends ContentObserver {
        public DisplayChangeAnimatingObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.System.getUriFor("multidisplay_transition_showing"), false, this, -1);
            VivoInputPolicy.this.updateDisplayChangeAnimatingStatus();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateDisplayChangeAnimatingStatus();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateDisplayChangeAnimatingStatus() {
        ContentResolver resolver = this.mContext.getContentResolver();
        this.mDisplayChangeAnimating = Settings.System.getIntForUser(resolver, "multidisplay_transition_showing", 0, -2) == 1;
        VLog.d(TAG, "update mDisplayChangeAnimating = " + this.mDisplayChangeAnimating);
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public void takeScreenShotForThreeFinger() {
        VLog.d(TAG, "take screen shot.");
        this.mPhoneWindowManager.takeScreenshot(99, 0L);
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public void takeScreenShotForFold(int[] downXs, int[] downYs) {
        VLog.d(TAG, "take screen shot for FOLD");
    }

    private boolean hasNavigationBar() {
        return this.mPhoneWindowManager.mDefaultDisplayPolicy != null && this.mPhoneWindowManager.mDefaultDisplayPolicy.hasNavigationBar();
    }

    private boolean isTopPowerKey(KeyEvent event) {
        if (this.mHasPressurePowerkey && event.getKeyCode() == 26 && event.getScanCode() == 699) {
            return true;
        }
        return false;
    }

    private void interceptTopPowerKeyDown(KeyEvent event, boolean interactive) {
        if (!this.mPhoneWindowManager.mPowerKeyWakeLock.isHeld()) {
            this.mPhoneWindowManager.mPowerKeyWakeLock.acquire(10000L);
        }
        if (!interactive) {
            this.mPhoneWindowManager.wakeUpFromWakeKey(event);
        }
    }

    private void interceptTopPowerKeyUp(KeyEvent event, boolean interactive, boolean canceled) {
        if (!this.mTopPowerKeyHandled) {
            Message msg = this.mHandler.obtainMessage(102);
            msg.setAsynchronous(true);
            msg.sendToTarget();
        }
        this.mPhoneWindowManager.finishPowerKeyPress();
    }

    private boolean shouldDispatchToKeyGuide(KeyEvent event, String windowName, boolean interactive) {
        int keycode = event.getKeyCode();
        if (!this.mHasPressurePowerkey || !interactive || windowName == null || !windowName.contains("com.vivo.capacitykeysettings.NewerGuideActivity")) {
            return false;
        }
        if (keycode == 26 || keycode == 25 || keycode == 24) {
            return true;
        }
        return false;
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public boolean isAIKeyTriggered() {
        long now = SystemClock.uptimeMillis();
        return this.mGlobalAiKeyTriggered && now - this.mGlobalAiKeyTriggeredTime < 60000;
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public boolean isRightSideKeyTriggered() {
        return this.mGlobalPowerKeyTriggered || this.mGlobalVolumeUpKeyTriggered || this.mGlobalVolumeDownKeyTriggered;
    }

    private boolean isRightSideKey(KeyEvent event) {
        int keycode = event.getKeyCode();
        if ((keycode == 26 && !isTopPowerKey(event)) || keycode == 24 || keycode == 25) {
            return true;
        }
        return false;
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public int getLastKeyCode() {
        return this.mLastKeyCode;
    }

    class MonsterModeObserver extends ContentObserver {
        public MonsterModeObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.System.getUriFor("monster_key_start"), false, this, -1);
            resolver.registerContentObserver(Settings.System.getUriFor("power_save_type"), false, this, -1);
            VivoInputPolicy.this.updateMonsterModeSettings();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateMonsterModeSettings();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateMonsterModeSettings() {
        this.mMonsterKeyEnabled = Settings.System.getIntForUser(this.mContext.getContentResolver(), "monster_key_start", 0, -2) == 1;
        this.mMonsterModeEnabled = Settings.System.getIntForUser(this.mContext.getContentResolver(), "power_save_type", 1, -2) == 5;
    }

    private void triggerMonsterMode() {
        VLog.d(TAG, "mMonsterAiKeyTriggered = " + this.mMonsterAiKeyTriggered + " mMonsterGamePadKeyTriggered = " + this.mMonsterGamePadKeyTriggered);
        if (this.mMonsterAiKeyTriggered && this.mMonsterGamePadKeyTriggered) {
            long now = SystemClock.uptimeMillis();
            boolean aiKeyLongPressed = now - this.mMonsterAiKeyDownTime > 500;
            this.mHandler.postDelayed(this.mTriggerMonsterModeRunnable, aiKeyLongPressed ? 1200L : 200L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void changeMonsterStatus() {
        if (!this.mPhoneWindowManager.isUserSetupComplete()) {
            VLog.d(TAG, "ignored change monster mode when user setup not complete");
            return;
        }
        if (VivoPolicyUtil.isSPSMode()) {
            VLog.d(TAG, "ignore change monster mode when in super power save mode");
            return;
        }
        try {
            Intent intent = new Intent("intent.action.POWER_MODE_CHANGE_SERVICE");
            intent.setPackage("com.iqoo.powersaving");
            intent.putExtra("command", this.mMonsterModeEnabled ? CommandConstants.CMD_HIDL_ALBUM_AUTH : CommandConstants.CMD_HIDL_OPEN_IR);
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
            this.mIsAiKeyHandled = true;
            VLog.d(TAG, "changeMonsterStatus");
        } catch (Exception e) {
            VLog.d(TAG, "change monster mode cause exception: " + e.fillInStackTrace());
        }
    }

    private boolean sosCountDownShown(ActivityRecord activity) {
        if (activity != null && "com.vivo.sos".equals(activity.packageName)) {
            if (activity.toString().contains("sosmode.SosCountdownActivity") || activity.toString().contains("sosmode.SosCountdownSecondaryActivity") || activity.toString().contains("sosmode.SosFailedActivity ")) {
                return true;
            }
            return false;
        }
        return false;
    }

    private boolean hasMultiDisplay() {
        DisplayManager displayManager = (DisplayManager) this.mContext.getSystemService("display");
        Display secondDisplay = displayManager.getDisplay(4096);
        return secondDisplay != null;
    }

    private void sendShowRebootMenuBroadcast() {
        Intent intent = new Intent("com.vivo.intent.action.SHOW_REBOOT_MENU");
        this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
    }

    private void triggerSwitchAwake() {
        VLog.d(TAG, "triggerSwitchAwake");
        try {
            Intent intent = new Intent("com.vivo.backtoolbar.multidisplay.ROTATE_WITH_KEY");
            intent.setComponent(new ComponentName("com.vivo.backtoolbar", "com.vivo.backtoolbar.service.ToolbarService"));
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void systemReady() {
        if (this.mVivoWMPHook != null) {
            this.mVivoWMPHook.systemReady();
        }
        if (this.mA11WaterMark != null) {
            this.mA11WaterMark.onSystemReady();
        }
        if (this.mVivoTouchPadControl != null) {
            this.mVivoTouchPadControl.systemReady();
        }
        if (this.mVivoKeyBoardControl != null) {
            this.mVivoKeyBoardControl.onSystemReady();
        }
    }

    public void dump(String prefix, PrintWriter pw) {
        if (this.mVivoKeyBoardControl != null) {
            this.mVivoKeyBoardControl.dump(prefix, pw);
        }
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public WindowState getFocusedWindow() {
        return this.mPhoneWindowManager.mDefaultDisplayPolicy.getFocusedWindow();
    }

    public void vibratorPro(int effectId) {
        try {
            Vibrator vibrator = (Vibrator) this.mContext.getSystemService("vibrator");
            Class clazz = vibrator.getClass();
            Method method = clazz.getDeclaredMethod("vibratorPro", Integer.TYPE, Long.TYPE, Integer.TYPE);
            if (method != null) {
                long playMillis = ((Long) method.invoke(vibrator, Integer.valueOf(effectId), -1, -1)).longValue();
                VLog.i(TAG, "vibratorPro effect will play millis:" + playMillis);
            }
        } catch (Exception e) {
            VLog.e(TAG, "Exception:", e);
        }
    }

    public void setInterceptInputKeyStatus(boolean homeEnable, boolean backEnable) {
        if (this.mInterceptInputHomeKey != homeEnable) {
            this.mInterceptInputHomeKey = homeEnable;
            VSlog.d(TAG, "setInterceptInputKeyStatus homeEnable =" + this.mInterceptInputHomeKey);
        }
        if (this.mInterceptInputBackKey != backEnable) {
            this.mInterceptInputBackKey = backEnable;
            VSlog.d(TAG, "setInterceptInputKeyStatus backEnable =" + this.mInterceptInputBackKey);
        }
    }

    private boolean interceptKeyToLauncher(KeyEvent event, int policyFlags, boolean isScreenOn, boolean keyguardActive) {
        int keyCode = event.getKeyCode();
        int keyAction = event.getAction();
        boolean notifyLauncherOk = false;
        String reason = null;
        if (keyCode == 4) {
            if (this.mInterceptInputBackKey) {
                notifyLauncherOk = this.mPhoneWindowManager.mWindowManagerInternal.interceptKeyeventToLauncher(event);
                reason = "interceptBackToLauncher";
            } else if (keyAction == 1 && this.mInterceptedBackEventDown != null && event.getDownTime() == this.mInterceptedBackEventDown.getDownTime()) {
                notifyLauncherOk = true;
                this.mInterceptedBackEventDown.recycle();
                this.mInterceptedBackEventDown = null;
                reason = "interceptNextActionUpOfBackKey";
            } else {
                notifyLauncherOk = this.mPhoneWindowManager.mWindowManagerInternal.interceptBackKey(this.mInterceptInputHomeKey);
                reason = "interceptBackKey";
            }
            if (notifyLauncherOk && keyAction == 0) {
                this.mInterceptedBackEventDown = KeyEvent.obtain(event);
            }
        } else if (keyCode == 3 && this.mInterceptInputHomeKey) {
            notifyLauncherOk = this.mPhoneWindowManager.mWindowManagerInternal.interceptKeyeventToLauncher(event);
            reason = "interceptHomeToLauncher";
        }
        if (keyCode == 4 || keyCode == 3) {
            VSlog.d(TAG, "VivoInputPolicy interceptKeyeventToLauncher keyEvent=" + event + " ,notifyLauncherOk=" + notifyLauncherOk + " reason:" + reason);
        }
        if (notifyLauncherOk) {
            if (!hasNavigationBar()) {
                performVirtualKeyHapticFeedback(event, policyFlags, isScreenOn, keyguardActive);
                performVirtualKeyAudioFeedback(event, policyFlags, isScreenOn, keyguardActive);
            } else if (hasNavigationBar()) {
                performVirtualKeyHapticFeedback(event, policyFlags, isScreenOn, keyguardActive);
            }
            return true;
        }
        return false;
    }

    private final class FamilyCareObserver extends ContentObserver {
        public FamilyCareObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Secure.getUriFor("family_care_remind_type"), false, this, -1);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.mIsFamilyCare = Settings.Secure.getInt(VivoInputPolicy.this.mContext.getContentResolver(), "family_care_remind_type", 0) == 1;
        }
    }

    public boolean isDisableShortPressHomeKey() throws SecurityException {
        AbsVivoVgcManager vivoVgcManager = null;
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            vivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        List<String> vgcAppList = null;
        if (vivoVgcManager != null && vivoVgcManager.isVgcActivated()) {
            vgcAppList = vivoVgcManager.getStringList("input_disable_short_press_home_key_apps", (List) null);
        }
        if (vgcAppList == null || vgcAppList.isEmpty()) {
            return false;
        }
        String topApp = getTopApp();
        if (!vgcAppList.contains(topApp)) {
            return false;
        }
        VLog.d(TAG, "topApp:" + topApp + " disable short press home key by vgc");
        return true;
    }

    private String getTopApp() throws SecurityException {
        ActivityManager am = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        List<ActivityManager.RunningTaskInfo> runningTasks = am.getRunningTasks(1);
        if (runningTasks == null || runningTasks.isEmpty()) {
            return "";
        }
        ActivityManager.RunningTaskInfo taskInfo = runningTasks.get(0);
        String topActivity = taskInfo.baseActivity.getPackageName();
        return topActivity;
    }

    private final class VivoPowerLongPressObserver extends ContentObserver {
        public VivoPowerLongPressObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Global.getUriFor("google_assit_guide_isshow"), false, this, -1);
            VivoInputPolicy.this.updateVivoPowerLongPressSettings();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateVivoPowerLongPressSettings();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVivoPowerLongPressSettings() {
        this.mIsPowerLongPressGoogleAssistGuideShow = Settings.Global.getInt(this.mContext.getContentResolver(), "google_assit_guide_isshow", 0) == 1;
        VLog.d(TAG, "mIsPowerLongPressGoogleAssistGuideShow:" + this.mIsPowerLongPressGoogleAssistGuideShow);
    }

    public boolean isShowGoogleAssistGuide() {
        boolean showGuide = false;
        String mDefaultASSISTANT = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "assistant", -2);
        if (mDefaultASSISTANT != null && !mDefaultASSISTANT.contains("com.google.android.googlequicksearchbox")) {
            VLog.d(TAG, "only default GoogleAssist support show GoogleAssisGuide , current assistant is " + mDefaultASSISTANT);
            return false;
        }
        if ((this.mIsSNewProduct || this.mSupportPowerLongPressStartGoogleAssistByVgc) && "vos".equals(FtBuild.getOsName()) && !this.mIsPowerLongPressGoogleAssistGuideShow) {
            showGuide = true;
            Intent intent = new Intent();
            try {
                VLog.d(TAG, "startGoogleAssisGuide");
                intent.setAction("com.android.systemui.googleassitguide.START");
                intent.setPackage("com.android.systemui");
                intent.setComponent(new ComponentName("com.android.systemui", "com.vivo.systemui.assitguide.VivoGoogleAssitGuideActivity"));
                this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
            } catch (Exception e) {
                VLog.e(TAG, "startGooleAssisGuide failed : " + e);
            }
        }
        return showGuide;
    }

    private final class VivoPowerGeminiObserver extends ContentObserver {
        public VivoPowerGeminiObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Global.getUriFor("gemini_assit_guide_isshow"), false, this, -1);
            VivoInputPolicy.this.updateVivoGeminiSettings();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateVivoGeminiSettings();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVivoGeminiSettings() {
        this.mIsPowerLongPressGeminiGuideShow = Settings.Global.getInt(this.mContext.getContentResolver(), "gemini_assit_guide_isshow", 0) == 1;
        VLog.d(TAG, "mIsPowerLongPressGeminiGuideShow:" + this.mIsPowerLongPressGeminiGuideShow);
    }

    public boolean isShowGeminiAssistGuide() {
        boolean showGuide = false;
        String mDefaultASSISTANT = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "assistant", -2);
        if (mDefaultASSISTANT != null && !mDefaultASSISTANT.contains("com.google.android.googlequicksearchbox")) {
            VLog.d(TAG, "only default GoogleAssist support show GoogleAssisGuide , current assistant is " + mDefaultASSISTANT);
            return false;
        }
        if (this.mNewProjectForGemini && "vos".equals(FtBuild.getOsName()) && !this.mIsPowerLongPressGeminiGuideShow && !this.mUnSupportGemini && this.mFirstUseGemini) {
            showGuide = true;
            Intent intent = new Intent();
            try {
                VLog.d(TAG, "startGeminiGuide");
                intent.setAction("com.vivo.systemui.geminiassitguide.START");
                intent.setPackage("com.android.systemui");
                intent.setComponent(new ComponentName("com.android.systemui", "com.vivo.systemui.assitguide.VivoGeminiAssitGuideActivity"));
                this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
                Settings.Global.putInt(this.mContext.getContentResolver(), "first_add_gemini_guide", 1);
                this.mFirstUseGemini = false;
            } catch (Exception e) {
                VLog.e(TAG, "startGooleAssisGuide failed : " + e);
            }
        }
        return showGuide;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateVivoPayState() {
        PackageManager packageManager = this.mContext.getPackageManager();
        if (packageManager == null) {
            VLog.d(TAG, "VIVO PAY: PackageManager null");
            return;
        }
        boolean z = false;
        int i = 0;
        Iterator it = packageManager.getInstalledPackagesAsUser(128, ActivityManager.getCurrentUser()).iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            PackageInfo packageInfo = (PackageInfo) it.next();
            String str = packageInfo.packageName;
            if ("com.vivo.wallet".equals(str) && packageInfo.applicationInfo.metaData != null) {
                this.walletHasInstalled = true;
                boolean z2 = packageInfo.applicationInfo.metaData.getBoolean("com.vivo.wallet.support.nfc");
                boolean z3 = packageInfo.applicationInfo.metaData.getBoolean("com.vivo.wallet.nfc.CommonSupportDoubleClick");
                boolean z4 = packageInfo.applicationInfo.metaData.getBoolean("com.vivo.wallet.nfc.SupportDoubleClick");
                z = this.mSupportEse ? z2 : z3;
                i = (z3 || z4) ? 1 : 0;
                VLog.d(TAG, "VIVO PAY: supportNFC:" + z2 + " nonNFCSupportDoubleClickDefault:" + z3 + " NFCSupportDoubleClickDefault:" + z4);
            } else if ("com.vivo.nfcbaseapp".equals(str)) {
                this.baseAppInstalled = true;
                this.walletHasInstalled = false;
            }
        }
        if (z != this.mSupportPowerDobuleClickWallet || i != this.mDefaultPowerDobuleClickWallet || this.baseAppInstalled) {
            VLog.d(TAG, "VIVO PAY: mSupportPowerDobuleClickWallet change " + this.mSupportPowerDobuleClickWallet + " to " + z + " mDefaultPowerDobuleClickWallet change " + this.mDefaultPowerDobuleClickWallet + " to " + i);
            this.mSupportPowerDobuleClickWallet = z || this.baseAppInstalled;
            this.mDefaultPowerDobuleClickWallet = this.baseAppInstalled ? 1 : i;
            updateVivoPaySettings();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAccessCardState() {
        PackageManager pm = this.mContext.getPackageManager();
        if (pm == null) {
            VLog.d(TAG, "AccessCard: PackageManager null");
            return;
        }
        List<PackageInfo> pakageinfos = pm.getInstalledPackagesAsUser(128, ActivityManager.getCurrentUser());
        for (PackageInfo item : pakageinfos) {
            String pkg = item.packageName;
            if ("com.vivo.seclient".equals(pkg) && item.applicationInfo.metaData != null) {
                this.mSupportVosAccessCard = item.applicationInfo.metaData.getInt("com.vivo.seclient.func_version") == 1;
                VLog.d(TAG, "AccessCard: mSupportVosAccessCard = " + this.mSupportVosAccessCard);
            }
        }
        updateAccessCardSettings();
    }

    private boolean isSupportPowerLongStartGooleAssistPressByvgc() {
        int vgcValue;
        AbsVivoVgcManager vivoVgcManager = null;
        if (VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            vivoVgcManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoVgcManager();
        }
        if (vivoVgcManager == null || (vgcValue = vivoVgcManager.getInt("power_button_long_press", -1)) == -1) {
            return false;
        }
        VLog.d(TAG, "support power long press to start google assistant by vgc, value:" + vgcValue);
        return true;
    }

    public void resetThreeFingerGesture() {
        this.mVivoWMPHook.resetThreeFingerGesture();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateJoviVoiceState() {
        this.mJoviHasInstalled = false;
        VLog.d(TAG, "will update mJoviHasInstalled = " + this.mJoviHasInstalled);
        PackageManager pm = this.mContext.getPackageManager();
        if (pm == null) {
            VLog.d(TAG, "JoviVoice : PackageManager null");
            return;
        }
        List<PackageInfo> pakageinfos = pm.getInstalledPackages(0);
        for (PackageInfo item : pakageinfos) {
            String pkg = item.packageName;
            if (QoSConstants.PKG_AGENT.equals(pkg)) {
                VLog.d(TAG, "has install and will update mJoviHasInstalled = " + this.mJoviHasInstalled);
                this.mJoviHasInstalled = true;
            }
        }
    }

    public void updateTopResumeInfo(String topResumePkg) {
        if (this.mVivoKeyBoardControl != null) {
            this.mVivoKeyBoardControl.updateTopResumeInfo(topResumePkg);
        }
    }

    public boolean isShowingInputMethodPicker() {
        return false;
    }

    private final class UnderWaterCameraObserver extends ContentObserver {
        public UnderWaterCameraObserver(Handler handler) {
            super(handler);
        }

        void observe() {
            ContentResolver resolver = VivoInputPolicy.this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Global.getUriFor("cam_under_water_mode"), false, this, -1);
            VivoInputPolicy.this.updateUnderWaterCameraSetting();
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            VivoInputPolicy.this.updateUnderWaterCameraSetting();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateUnderWaterCameraSetting() {
        this.mInUnderWaterCamera = Settings.Global.getInt(this.mContext.getContentResolver(), "cam_under_water_mode", 0) == 1;
        this.mVivoWMPHook.setUnderWaterSetting(this.mInUnderWaterCamera);
        VLog.d(TAG, "underwater camera status changed to " + this.mInUnderWaterCamera);
    }

    private boolean topActivityIsCamera() {
        return "com.android.camera".equals(getTopApp());
    }

    private static class KeyState {
        int deviceId;
        int keycode;

        public KeyState(int deviceId, int keycode) {
            this.deviceId = deviceId;
            this.keycode = keycode;
        }

        boolean isSameDeviceKey(KeyEvent event) {
            if (this.deviceId == event.getDeviceId() && this.keycode == event.getKeyCode()) {
                return true;
            }
            return false;
        }

        public boolean equals(Object obj) {
            if (obj == null || !(obj instanceof KeyState)) {
                return false;
            }
            KeyState other = (KeyState) obj;
            if (other.deviceId != this.deviceId || other.keycode != this.keycode) {
                return false;
            }
            return true;
        }
    }

    public boolean checkNeedRepeatButNotDispatchAPP(KeyEvent event) {
        boolean needRepeat = false;
        if (event.getAction() == 0) {
            if (event.getRepeatCount() == 0) {
                boolean inRecentAnimation = this.mPhoneWindowManager.mWindowManagerInternal.isRecentTransitionPlaying();
                if (!inRecentAnimation) {
                    return false;
                }
                VLog.d(TAG, "in recent animation, change volume directly");
                KeyState keyState = new KeyState(event.getDeviceId(), event.getKeyCode());
                if (this.mKeyDirectList.contains(keyState)) {
                    VLog.w(TAG, "previous KeyState not clear. deviceId:" + keyState.deviceId + " keycode:" + keyState.keycode);
                } else {
                    this.mKeyDirectList.add(keyState);
                }
                return true;
            }
            if (!this.mKeyDirectList.contains(new KeyState(event.getDeviceId(), event.getKeyCode()))) {
                return false;
            }
            return true;
        }
        Iterator<KeyState> iterator = this.mKeyDirectList.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().isSameDeviceKey(event)) {
                needRepeat = true;
                iterator.remove();
            }
        }
        return needRepeat;
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public boolean isKeyguardShowing() {
        return this.mPhoneWindowManager.isKeyguardShowing();
    }

    @Override // com.android.server.policy.IVivoAdjustmentPolicy
    public boolean isProximitySwitchOn() {
        return this.mVivoWMPHook.getProximitySwitchOn();
    }
}
