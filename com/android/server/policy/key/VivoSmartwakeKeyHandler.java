package com.android.server.policy.key;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.ActivityTaskManager;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.ContentObserver;
import android.graphics.Point;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.DisplayManagerInternal;
import android.media.AudioManager;
import android.multidisplay.MultiDisplayManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.FileObserver;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.PowerManager;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.UserManager;
import android.os.storage.StorageManager;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.view.Display;
import android.view.IWindowManager;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.WindowManager;
import com.android.internal.policy.IKeyguardDismissCallback;
import com.android.server.LocalServices;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.android.server.policy.IVivoAdjustmentPolicy;
import com.android.server.policy.IVivoWindowListener;
import com.android.server.policy.key.VivoSmartwakeCharContainer;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.framework.scenerecognize.SceneEvent;
import com.vivo.framework.scenerecognize.SceneEventListener;
import com.vivo.framework.scenerecognize.SceneParams;
import com.vivo.framework.scenerecognize.SceneRecognizeManager;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import vendor.pixelworks.hardware.display.Vendor2Config;
import vendor.vivoservices.x.com.android.net.module.util.netlink.xfrm.StructXfrmUsersaInfo;
import vivo.app.VivoFrameworkFactory;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoSmartwakeKeyHandler extends AVivoInterceptKeyCallback implements IVivoWindowListener {
    private static final String ACTION_SMART_WAKE_DISMISS = "com.vivo.smartwake.dismiss";
    private static final String ACTION_SUPER_POWER_SAVE_MODE = "intent.action.super_power_save_send";
    private static final String BBK_SCREEN_DISABLE_CARD_SLIDE_SETTING = "bbk_screen_disable_card_slide_setting";
    private static final String CHILED_ENABLE = "vivo_children_mode_enable";
    private static final String EXTRA_USER_PRESENT_DELAY = "user_present_delay";
    public static final int FORWARD = -100;
    private static final String GESTURE_POINT_PATH = "/sys/touchscreen/gesture_point";
    public static final int HANDLED = 0;
    public static final int HANDLED_PASS_TO_USER = 1;
    private static final String INPUT_DEVICE_NAME_PEN = "vivo_ts_pen";
    private static final String INPUT_DEVICE_NAME_PRIMARY = "vivo_ts";
    private static final String INPUT_DEVICE_NAME_SECONDARY = "vivo_ts_second";
    private static final String KEY_SUPER_POWER_SAVE = "sps_action";
    private static final int LOW_BATTERY_MODE_CAPACITY = 10;
    private static final String META_DATA_CONTAINS_DIALER = "vivo.contacts.contains_dialer";
    private static final int MSG_DCLICK_DATA_VCODE_COLLECT = 13;
    private static final int MSG_START_ALPHA_ANIMATION = 9;
    private static final int MSG_VSW_CAMERA_VIEW_DISABLE = 12;
    private static final int MSG_VSW_DISPLAY_SCREEN_WAKE_UP = 10;
    private static final int MSG_VSW_MEDIA_WAKELOCK = 5;
    private static final int MSG_VSW_VIEW_DISABLE = 4;
    private static final int MSG_VSW_VIEW_ENABLE = 1;
    private static final int MSG_VSW_VIEW_LIGHT = 2;
    private static final int MSG_VSW_VIEW_START = 3;
    private static final int MSG_VSW_VIEW_START_TIMEOUT = 11;
    private static final String PKG_BACK_PIC = "com.vivo.lockscreen.play";
    private static final String PKG_BROWSER = "com.vivo.browser";
    private static final String PKG_CAMERA = "com.android.camera";
    private static final String PKG_CARD_PACKAGE = "com.vivo.upslide";
    private static final String PKG_CONTACTS = "com.android.contacts";
    private static final String PKG_DIALER = "com.android.dialer";
    private static final String PKG_EMAIL = "com.vivo.email";
    private static final String PKG_FACEBOOK = "com.facebook.katana";
    private static final String PKG_GOOGLE_DIALER = "com.google.android.dialer";
    private static final String PKG_MOBILEQQ = "com.tencent.mobileqq";
    private static final String PKG_NOTES_FOS = "com.android.notes";
    private static final String PKG_NOTES_VOS = "com.vivo.notes";
    private static final String PKG_PAIR_SCRAWL = "com.vivo.scrawl.pair";
    private static final String PKG_WECHAT = "com.tencent.mm";
    private static final String PKG_WHATSAPP = "com.whatsapp";
    static final String PROP_DISMISS = "sys.smartwake.dismiss";
    private static final int SENSOR_CHANGED_COUNT = 3;
    private static final String START_SERVICE_ACTION = "intent.action.custom.gesture";
    static final String TAG = "smartwake ";
    private static final String VALUE_SUPER_POWER_SAVE_VALUE_ENTER = "entered";
    private static final String VALUE_SUPER_POWER_SAVE_VALUE_EXIT = "exited";
    static final String VCD_EID_DCLICK = "1008";
    static final String VCD_EID_MOOD_TRANSMIT = "518";
    static final String VCD_EID_SMARTWAKE = "1006";
    static final String VCD_ELABEL_A = "100621";
    static final String VCD_ELABEL_C = "10064";
    static final String VCD_ELABEL_DCLICK = "10082";
    static final String VCD_ELABEL_DOWN = "10063";
    static final String VCD_ELABEL_E = "10067";
    static final String VCD_ELABEL_F = "100622";
    static final String VCD_ELABEL_H = "5185";
    static final String VCD_ELABEL_LEFT = "10066";
    static final String VCD_ELABEL_M = "10065";
    static final String VCD_ELABEL_O = "10068";
    static final String VCD_ELABEL_RIGHT = "10066";
    static final String VCD_ELABEL_UP = "10062";
    static final String VCD_ELABEL_V = "5187";
    static final String VCD_ELABEL_W = "10069";
    private static final String VTS_ETC_FILE_PATH_CONFIG = "/data/bbkcore/com_vivo_touch_dclick_area.xml";
    private static final int WORK_SCREEN_BOTH = 2;
    private static final int WORK_SCREEN_PRIMARY_ONLY = 0;
    private static final int WORK_SCREEN_SECONDARY_ONLY = 1;
    private static String mInputDeviceName;
    private Sensor mACCSensor;
    private AudioManager mAudioManager;
    private Context mContext;
    private DisplayManager mDisplayManager;
    private boolean mIsFbeProject;
    private KeyguardManager mKeyguardManager;
    private MultiDisplayManager mMultiDisplayManager;
    private Handler mNewHandler;
    private Intent mPendingIntent;
    private PowerManager mPowerManager;
    private SceneRecognizeManager mSceneRecognizeManager;
    private SensorManager mSensorManager;
    private VivoSmartwakeView mSmartWakeView;
    private TelecomManager mTelecomManager;
    private String mTouchScreenDeviceType;
    private VivoFrameworkFactory mVivoFactory;
    private IVivoAdjustmentPolicy mVivoPolicy;
    private IWindowManager mWMS;
    private PowerManager.WakeLock mWakeLock;
    private Method mWakeUpByDoubleTap;
    private static final boolean doubleScreenSupport = SystemProperties.get("ro.vivo.touch.support_double_screen", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final String SETTING_KEY_PAIR_SCRAWL = "vivo_scrawl_gesture_mode";
    private static final Uri URI_PAIR_SCRAWL = Settings.System.getUriFor(SETTING_KEY_PAIR_SCRAWL);
    private static final String SETTING_KEY_BACK_PIC = "vivo_mood_picture_gesture_mode";
    private static final Uri URI_BACK_PIC = Settings.System.getUriFor(SETTING_KEY_BACK_PIC);
    private static int mDisableRejectFromXml = 0;
    private int eSettingKeyCode = 0;
    private int eSettingUserId = 0;
    private int mPairScrawlWorkScreen = 0;
    private int mBackPicWorkScreen = 0;
    private int mDisplayMode = -1;
    private int mDisplayID = -1;
    private boolean mSupportMultiResolution = false;
    private int mMaxWidth = 0;
    private int mMaxHeight = 0;
    private int mSysWidth = 0;
    private int mSysHeight = 0;
    private boolean mFocusModeOn = false;
    private ContentObserver mContentObserver = null;
    public Map<String, String> vcodeParams = new ConcurrentHashMap();
    private final String DCCLICK_TIME_STAMP_PATH = "/sys/touchscreen/gesture_time_stamp";
    private final String VCD_TOUCH_MODULE_ID = VtsVcdLabel.Module_Vcode_Vts;
    private final String VCD_GESTURE_EVENT_ID = "K322|10036";
    private boolean DropEventFlag = false;
    private int mCurKeyCode = 0;
    private boolean mInPocket = false;
    private boolean isPocketListenerRegister = false;
    private final Object mPocketSensorLock = new Object();
    private final ContentObserver mFocusModeObserver = new ContentObserver(new Handler()) { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.1
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (Settings.Global.getUriFor("zen_mode").equals(uri) || Settings.Global.getUriFor("current_focus_mode").equals(uri)) {
                int mode_on = Settings.Global.getInt(VivoSmartwakeKeyHandler.this.mContext.getContentResolver(), "zen_mode", -1);
                int focusId = Settings.Global.getInt(VivoSmartwakeKeyHandler.this.mContext.getContentResolver(), "current_focus_mode", -1);
                if (focusId == 6) {
                    VivoSmartwakeKeyHandler.this.mFocusModeOn = mode_on >= 1;
                }
            }
        }
    };
    private SensorEventListener mACCListener = new SensorEventListener() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.2
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];
            int count = VivoSmartwakeKeyHandler.this.mGDataCount.incrementAndGet();
            if (!VivoSmartwakeKeyHandler.this.mHasGdataRefresh && count > 3) {
                VSlog.i(VivoSmartwakeKeyHandler.TAG, "x is " + x + " y is " + y + " z is " + z);
                VivoSmartwakeKeyHandler.this.vcodeParams.put("acc_x", String.valueOf(x));
                VivoSmartwakeKeyHandler.this.vcodeParams.put("acc_y", String.valueOf(y));
                VivoSmartwakeKeyHandler.this.vcodeParams.put("acc_z", String.valueOf(z));
                if (y < -6.0f) {
                    VivoSmartwakeKeyHandler.this.mIsPhoneHeadStand = true;
                    if ("flip".equals(VivoSmartwakeKeyHandler.this.mTouchScreenDeviceType)) {
                        DisplayManagerInternal mdisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
                        int devicestate = mdisplayManagerInternal.getDeviceState();
                        if (devicestate == 0) {
                            VivoSmartwakeKeyHandler.this.mIsPhoneHeadStand = false;
                        }
                    } else if ("tablet".equals(VivoSmartwakeKeyHandler.this.mTouchScreenDeviceType)) {
                        VivoSmartwakeKeyHandler.this.mIsPhoneHeadStand = false;
                    }
                } else {
                    VivoSmartwakeKeyHandler.this.mIsPhoneHeadStand = false;
                }
                VivoSmartwakeKeyHandler.this.mHasGdataRefresh = true;
                VivoSmartwakeKeyHandler.this.mNeedReject = VivoSmartwakeKeyHandler.this.NeedRejectDoubleClick(x, y, z);
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
            VSlog.i(VivoSmartwakeKeyHandler.TAG, "accuracy changed " + accuracy);
        }
    };
    private boolean mIsSensorRegistered = false;
    private volatile boolean mHasGdataRefresh = false;
    private volatile int mKeyCode = 0;
    private int mCameraTimeoutRecord = 0;
    private Handler mHandler = new Handler() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.3
        @Override // android.os.Handler
        public void handleMessage(Message msg) throws NoSuchMethodException, IOException, SecurityException {
            switch (msg.what) {
                case 1:
                    boolean isSecure = VivoSmartwakeKeyHandler.this.getKeyguardManager().isKeyguardSecure();
                    boolean isLocked = VivoSmartwakeKeyHandler.this.getKeyguardManager().isKeyguardLocked();
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "enable " + msg.arg1 + VivoWmsFoldUiUtil.COMMA_SEPARATOR + msg.arg2 + VivoWmsFoldUiUtil.COMMA_SEPARATOR + isSecure + VivoWmsFoldUiUtil.COMMA_SEPARATOR + isLocked);
                    VivoSmartwakeKeyHandler.this.mKeyCode = msg.arg1;
                    if (msg.arg2 != -1) {
                        VivoSmartwakeKeyHandler.this.mHandler.removeMessages(4);
                        Message lightMsg = VivoSmartwakeKeyHandler.this.mHandler.obtainMessage(4);
                        VivoSmartwakeKeyHandler.this.mHandler.sendMessageDelayed(lightMsg, 3000L);
                        if (VivoSmartwakeKeyHandler.this.mHandler.hasMessages(2)) {
                            VivoSmartwakeKeyHandler.this.mHandler.removeMessages(2);
                            VSlog.i(VivoSmartwakeKeyHandler.TAG, "prepare remove. before enable.");
                            VivoSmartwakeKeyHandler.this.mWakeLock.release();
                        }
                        VivoSmartwakeKeyHandler.this.viewEnable(msg.arg1, true, true);
                        if (50 != VivoSmartwakeKeyHandler.this.mKeyCode && !VivoSmartwakeKeyHandler.this.isFbeLocked()) {
                            VivoSmartwakeKeyHandler.this.launchApp(VivoSmartwakeKeyHandler.this.mKeyCode, isSecure, isLocked);
                        }
                    } else {
                        VivoSmartwakeKeyHandler.this.launchApp(msg.arg1, isSecure, isLocked);
                        VivoSmartwakeKeyHandler.this.mKeyCode = 0;
                    }
                    VivoSmartwakeKeyHandler.this.mWakeLock.release();
                    break;
                case 2:
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "prepare " + msg.arg1);
                    VivoSmartwakeKeyHandler.this.wakeupByPM();
                    VivoSmartwakeKeyHandler.this.mWakeLock.release();
                    break;
                case 3:
                    boolean isSecure2 = VivoSmartwakeKeyHandler.this.getKeyguardManager().isKeyguardSecure();
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "start " + isSecure2 + VivoWmsFoldUiUtil.COMMA_SEPARATOR + VivoSmartwakeKeyHandler.this.getKeyguardManager().isKeyguardLocked());
                    VivoSmartwakeKeyHandler.this.mHandler.removeMessages(4);
                    Message disableMsg = VivoSmartwakeKeyHandler.this.mHandler.obtainMessage(4);
                    VivoSmartwakeKeyHandler.this.mHandler.sendMessageDelayed(disableMsg, 6000L);
                    VivoSmartwakeKeyHandler.this.viewUpdateDisappearTime(VivoSmartwakeKeyHandler.this.mKeyCode, isSecure2);
                    VivoSmartwakeKeyHandler.this.viewStart(isSecure2);
                    break;
                case 4:
                    if ("com.android.camera".equals(VivoSmartwakeKeyHandler.this.mLaunchPkgName)) {
                        boolean isForeground = VivoSmartwakeKeyHandler.this.isRunningForeground("com.android.camera");
                        if (isForeground || VivoSmartwakeKeyHandler.this.mCameraTimeoutRecord >= 1500) {
                            VSlog.i(VivoSmartwakeKeyHandler.TAG, " isForeground : " + isForeground + ", showDuration : " + VivoSmartwakeKeyHandler.this.mCameraTimeoutRecord + ", will wait 500ms");
                            VivoSmartwakeKeyHandler.this.mCameraTimeoutRecord = 0;
                            VivoSmartwakeKeyHandler.this.sendCameraViewDisable(1200L);
                            break;
                        } else {
                            VivoSmartwakeKeyHandler.this.mCameraTimeoutRecord += 100;
                            VSlog.i(VivoSmartwakeKeyHandler.TAG, " isForeground : " + isForeground + ", wait for another 100ms");
                            VivoSmartwakeKeyHandler.this.sendViewDisable(100L);
                            break;
                        }
                    } else {
                        VivoSmartwakeKeyHandler.this.viewTimeoutDisable();
                        break;
                    }
                case 5:
                    VivoSmartwakeKeyHandler.this.mWakeLock.release();
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "media wakelock timeout " + VivoSmartwakeKeyHandler.this.mWakeLock.toString());
                    break;
                case 9:
                    VivoSmartwakeKeyHandler.this.startAlphaAnimation();
                    break;
                case 10:
                    VivoSmartwakeKeyHandler.this.wakeupByPM();
                    break;
                case 11:
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "view start timeout");
                    VivoSmartwakeKeyHandler.this.mWaitOffDisplayID = -1;
                    VivoSmartwakeKeyHandler.this.sendViewStartMsg(0L);
                    break;
                case 12:
                    VivoSmartwakeKeyHandler.this.viewTimeoutDisable();
                    break;
                case 13:
                    VivoSmartwakeKeyHandler.this.douleClickDataCollect();
                    break;
            }
        }
    };
    private ScreenTurningOnListener mScreenTurningOnListener = null;
    private int mWaitOffDisplayID = -1;
    private boolean isWaitWindowsDrawn = true;
    private boolean mIsCharAnimationPlaying = false;
    private String mLaunchPkgName = null;
    private boolean mDismissKeyguard = false;
    private Runnable mUserPresentRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.5
        @Override // java.lang.Runnable
        public void run() throws NoSuchMethodException, SecurityException {
            if (VivoSmartwakeKeyHandler.this.mPendingIntent == null) {
                return;
            }
            int visitMode = Settings.System.getInt(VivoSmartwakeKeyHandler.this.mContext.getContentResolver(), "visit_mode", 0);
            VSlog.i(VivoSmartwakeKeyHandler.TAG, "user event present trigger " + visitMode);
            if (visitMode == 0 && !VivoSmartwakeKeyHandler.this.isFbeLocked()) {
                VivoSmartwakeKeyHandler.this.startActivity(VivoSmartwakeKeyHandler.this.mPendingIntent);
            }
            VivoSmartwakeKeyHandler.this.mPendingIntent = null;
        }
    };
    private BroadcastReceiver mReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.6
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.intent.action.SCREEN_OFF".equals(action)) {
                VSlog.i(VivoSmartwakeKeyHandler.TAG, "screen off...");
                VivoSmartwakeKeyHandler.this.mHasReportedSmartwakeKey = false;
                VivoSmartwakeKeyHandler.this.mPendingIntent = null;
                VivoSmartwakeKeyHandler.this.mHandler.removeCallbacks(VivoSmartwakeKeyHandler.this.mUserPresentRunnable);
                return;
            }
            if ("android.intent.action.SCREEN_ON".equals(action)) {
                if (VivoSmartwakeKeyHandler.this.mHandler.hasMessages(2)) {
                    VivoSmartwakeKeyHandler.this.mHandler.removeMessages(2);
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "prepare removed... " + VivoSmartwakeKeyHandler.this.mKeyCode);
                    VivoSmartwakeKeyHandler.this.mWakeLock.release();
                    return;
                }
                VSlog.i(VivoSmartwakeKeyHandler.TAG, "screen on... " + VivoSmartwakeKeyHandler.this.mKeyCode);
                return;
            }
            VSlog.i(VivoSmartwakeKeyHandler.TAG, "wrong action !" + action);
        }
    };
    private BroadcastReceiver mUserPresentReceiver = new BroadcastReceiver() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.7
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.intent.action.USER_PRESENT".equals(action)) {
                VSlog.i(VivoSmartwakeKeyHandler.TAG, "user present " + VivoSmartwakeKeyHandler.this.mDismissKeyguard);
                if (VivoSmartwakeKeyHandler.this.mPendingIntent != null) {
                    String mPendingPackage = VivoSmartwakeKeyHandler.this.mPendingIntent.getComponent().getPackageName();
                    if (VivoSmartwakeKeyHandler.this.isRunningForeground(mPendingPackage)) {
                        VivoSmartwakeKeyHandler.this.mPendingIntent = null;
                        VSlog.i(VivoSmartwakeKeyHandler.TAG, "no longer start " + mPendingPackage + " after " + action);
                    }
                }
                if (VivoSmartwakeKeyHandler.this.mPendingIntent != null) {
                    int delay = VivoSmartwakeKeyHandler.this.mPendingIntent.getIntExtra(VivoSmartwakeKeyHandler.EXTRA_USER_PRESENT_DELAY, 0);
                    VivoSmartwakeKeyHandler.this.mHandler.removeCallbacks(VivoSmartwakeKeyHandler.this.mUserPresentRunnable);
                    VivoSmartwakeKeyHandler.this.mHandler.postDelayed(VivoSmartwakeKeyHandler.this.mUserPresentRunnable, delay);
                }
                if (VivoSmartwakeKeyHandler.this.mDismissKeyguard) {
                    VivoSmartwakeKeyHandler.this.mDismissKeyguard = false;
                    SystemProperties.set(VivoSmartwakeKeyHandler.PROP_DISMISS, "0");
                }
            }
        }
    };
    private BroadcastReceiver mReceivers = new BroadcastReceiver() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.8
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            char c;
            String action = intent.getAction();
            switch (action.hashCode()) {
                case 798292259:
                    if (action.equals("android.intent.action.BOOT_COMPLETED")) {
                        c = 0;
                        break;
                    }
                default:
                    c = 65535;
                    break;
            }
            switch (c) {
                case 0:
                    VivoSmartwakeKeyHandler.this.registerContentObserver();
                    VivoSmartwakeKeyHandler.this.updateScrawlStatus();
                    VivoSmartwakeKeyHandler.this.registerScreenDisplayListener();
                    break;
            }
        }
    };
    private boolean mIsPhoneHeadStand = false;
    private AtomicInteger mGDataCount = new AtomicInteger(0);
    private volatile boolean mHasReportedSmartwakeKey = false;
    private boolean mIsSmartkeyDownReported = false;
    private int mRatioX = 4;
    private int mRatioY = 5;
    private float maccXLevel = 3.0f;
    public Handler mFileChangeHandler = null;
    public FWFileObserver mFwListener = null;
    public boolean mNeedReject = false;
    private final Runnable rewatchRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.9
        @Override // java.lang.Runnable
        public void run() {
            VivoSmartwakeKeyHandler.this.startFWfileObserverWorking();
        }
    };
    private final Runnable reloadRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.10
        @Override // java.lang.Runnable
        public void run() throws IOException {
            VSlog.i(VivoSmartwakeKeyHandler.TAG, "parse ratio x and y from file");
            VivoSmartwakeKeyHandler.this.getDclickParamsFromFile(VivoSmartwakeKeyHandler.VTS_ETC_FILE_PATH_CONFIG);
        }
    };
    private SceneEventListener mSceneListener = new SceneEventListener() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.11
        public void onSceneStatusChanged(int sceneType, SceneEvent event) {
            synchronized (VivoSmartwakeKeyHandler.this.mPocketSensorLock) {
                VLog.d(VivoSmartwakeKeyHandler.TAG, "sceneType: " + sceneType);
                VLog.d(VivoSmartwakeKeyHandler.TAG, "event values data: " + event.values[0]);
                if (event.values[0] > 0.0f) {
                    VivoSmartwakeKeyHandler.this.mInPocket = true;
                    VLog.d(VivoSmartwakeKeyHandler.TAG, "mInPocket: 1");
                } else {
                    VivoSmartwakeKeyHandler.this.mInPocket = false;
                    VLog.d(VivoSmartwakeKeyHandler.TAG, "mInPocket: 0");
                }
            }
        }

        public void onAccuracyChanged(int type, int accuracy) {
        }
    };
    private HandlerThread mNewThread = new HandlerThread("smartwake");

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver() {
            super(new Handler());
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoSmartwakeKeyHandler.this.printf("onChange: selfChange = " + selfChange + ", uri = " + uri);
            if (VivoSmartwakeKeyHandler.URI_PAIR_SCRAWL.equals(uri)) {
                VivoSmartwakeKeyHandler.this.printf("pair scrawl changed.");
                VivoSmartwakeKeyHandler.this.mPairScrawlWorkScreen = Settings.System.getIntForUser(VivoSmartwakeKeyHandler.this.mContext.getContentResolver(), VivoSmartwakeKeyHandler.SETTING_KEY_PAIR_SCRAWL, 0, -2);
                VivoSmartwakeKeyHandler.this.printf("pair scrawl changed,now: " + VivoSmartwakeKeyHandler.this.mPairScrawlWorkScreen);
                return;
            }
            if (VivoSmartwakeKeyHandler.URI_BACK_PIC.equals(uri)) {
                VivoSmartwakeKeyHandler.this.printf("back pic changed.");
                VivoSmartwakeKeyHandler.this.mBackPicWorkScreen = Settings.System.getIntForUser(VivoSmartwakeKeyHandler.this.mContext.getContentResolver(), VivoSmartwakeKeyHandler.SETTING_KEY_BACK_PIC, 0, -2);
                VivoSmartwakeKeyHandler.this.printf("back pic changed,now: " + VivoSmartwakeKeyHandler.this.mBackPicWorkScreen);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerContentObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        this.mContentObserver = new SettingsObserver();
        cr.registerContentObserver(URI_PAIR_SCRAWL, true, this.mContentObserver, -2);
        cr.registerContentObserver(URI_BACK_PIC, true, this.mContentObserver, -2);
        printf("register content observer complete");
    }

    public VivoSmartwakeKeyHandler(Context context, IVivoAdjustmentPolicy vivoPolicy) throws IOException {
        this.mTouchScreenDeviceType = null;
        this.mContext = context;
        this.mVivoPolicy = vivoPolicy;
        this.mNewThread.start();
        this.mNewHandler = new Handler(this.mNewThread.getLooper());
        this.mIsFbeProject = StorageManager.isFileEncrypted();
        VSlog.i(TAG, "is fbe project : " + this.mIsFbeProject);
        this.mPowerManager = (PowerManager) context.getSystemService("power");
        this.mWakeLock = this.mPowerManager.newWakeLock(1, "VivoSmartwakeKeyHandler");
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        this.mMultiDisplayManager = (MultiDisplayManager) this.mContext.getSystemService("multidisplay");
        this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
        this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
        this.mTelecomManager = (TelecomManager) this.mContext.getSystemService("telecom");
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("zen_mode"), false, this.mFocusModeObserver, -1);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor("current_focus_mode"), false, this.mFocusModeObserver, -1);
        registerReceiver();
        this.mVivoFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
        getDclickParamsFromFile(VTS_ETC_FILE_PATH_CONFIG);
        startFWfileObserverWorking();
        this.mTouchScreenDeviceType = FtDeviceInfo.getDeviceType();
    }

    private static int getMainProximityType() throws NoSuchFieldException, ClassNotFoundException {
        try {
            Class<?> sensorClass = Class.forName("android.hardware.Sensor");
            Field field = sensorClass.getDeclaredField("TYPE_PROXIMITYFRONT");
            return field.getInt(sensorClass);
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    private int getBackProximityType() throws NoSuchFieldException, ClassNotFoundException {
        try {
            Class<?> sensorClass = Class.forName("android.hardware.Sensor");
            Field field = sensorClass.getDeclaredField("TYPE_PROXIMITY_B");
            return field.getInt(sensorClass);
        } catch (Exception e) {
            printf("get secondary proximity sensor type exception: " + e.toString());
            e.printStackTrace();
            return -1;
        }
    }

    private boolean isDoubleScreenProject() {
        return doubleScreenSupport;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public boolean onCheckForward(int keyCode, KeyEvent event) {
        switch (this.mState) {
            case 0:
                boolean isDrop = checkForwardDeforeQueueing(keyCode, this.mPolicyFlags, event);
                return isDrop;
            default:
                return false;
        }
    }

    private boolean checkForwardDeforeQueueing(int keyCode, int policyFlags, KeyEvent event) {
        boolean isDrop = false;
        if (this.mPowerManager.isInteractive() && 224 == keyCode) {
            return true;
        }
        String inputDeviceName = getInputDeviceName(event);
        if (!INPUT_DEVICE_NAME_PRIMARY.equals(inputDeviceName) && !INPUT_DEVICE_NAME_SECONDARY.equals(inputDeviceName) && !INPUT_DEVICE_NAME_PEN.equals(inputDeviceName)) {
            VSlog.i(TAG, "input device name: " + inputDeviceName + ", not intercept");
            return true;
        }
        if (this.mFocusModeOn) {
            if (keyCode == 224) {
                isDrop = false;
            } else {
                VSlog.i(TAG, "in foucs mode not respond keycode: " + keyCode);
                return true;
            }
        }
        switch (keyCode) {
            case 19:
            case 21:
            case 22:
            case 29:
            case 31:
            case 33:
            case 34:
            case 36:
            case 41:
            case 43:
            case 50:
            case 51:
                if ((33554432 & policyFlags) == 0) {
                }
                break;
        }
        return true;
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        switch (this.mState) {
            case 0:
                getDisplayInfor(event);
                int result = interceptKeyBeforeQueueing(true, keyCode, event, this.mIsScreenOn);
                VSlog.i(TAG, "onKeyDown " + result);
                return result;
            case 1:
                if (keyCode != 224) {
                    return -100;
                }
                if (this.mKeyInterceptionInfo != null && (("com.iqoo.engineermode".equals(this.mKeyInterceptionInfo.mOwningPackage) || "com.huaqin.factory".equals(this.mKeyInterceptionInfo.mOwningPackage)) && (this.mKeyInterceptionInfo.mLayoutTitle.contains("com.iqoo.engineermode.WakeupTest") || this.mKeyInterceptionInfo.mLayoutTitle.contains("com.huaqin.factory.DoubleWakeUpTestActivity")))) {
                    printf("mOwningPackage = " + this.mKeyInterceptionInfo.mOwningPackage + " mLayoutTitle= " + this.mKeyInterceptionInfo.mLayoutTitle);
                    return -100;
                }
                printf("not in factory mode ,need drop wake up key ");
                return -1;
            default:
                return -100;
        }
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        switch (this.mState) {
            case 0:
                int result = interceptKeyBeforeQueueing(false, keyCode, event, this.mIsScreenOn);
                VSlog.i(TAG, "onKeyUp " + result);
                return result;
            case 1:
            default:
                return -100;
        }
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public void onKeyLongPress(int keyCode, KeyEvent event) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void printf(String msg) {
        VLog.d("VivoSmartwakeKeyHandler", msg);
    }

    private void registerAccSensor() {
        if (this.mSensorManager == null) {
            return;
        }
        Sensor accSensor = this.mSensorManager.getDefaultSensor(1);
        if (accSensor == null) {
            printf("no accelerometer sensor");
            return;
        }
        this.mIsSensorRegistered = true;
        this.mGDataCount.set(0);
        VSlog.i(TAG, "registerAccSensor");
        this.mSensorManager.registerListener(this.mACCListener, accSensor, 0);
    }

    private void unregisterAccSensor() {
        if (this.mSensorManager == null || !this.mIsSensorRegistered) {
            printf("no sensor registerred.");
        } else {
            this.mSensorManager.unregisterListener(this.mACCListener);
            this.mIsSensorRegistered = false;
        }
    }

    private boolean responseForKey(int keyCode) {
        boolean response = false;
        if (!this.mPowerManager.isInteractive()) {
            if (50 != keyCode && 36 != keyCode) {
                response = true;
            } else if (50 == keyCode) {
                response = isWorkScreen(this.mBackPicWorkScreen);
            } else if (36 == keyCode) {
                response = isWorkScreen(this.mPairScrawlWorkScreen);
            }
            long start = System.currentTimeMillis();
            if (2 == this.mTelecomManager.getCallState()) {
                int deviceType = this.mAudioManager.getDevicesForStream(0);
                VSlog.i(TAG, "current device type : " + deviceType);
                if (deviceType == 1) {
                    response = false;
                }
            }
            long end = System.currentTimeMillis();
            if (end - start > 50) {
                VLog.d(TAG, "get device type and call state cost more than 50ms : " + (end - start));
            }
        } else {
            VSlog.i(TAG, "PowerManager isInteractive");
        }
        VSlog.i(TAG, "keycode : " + keyCode + " ,response: " + response);
        return response;
    }

    private boolean isWorkScreen(int workScreen) {
        VSlog.i(TAG, "work screen: " + workScreen);
        if (2 == workScreen) {
            return true;
        }
        int displayID = getDisplayID();
        boolean isWorkScreen = false;
        switch (workScreen) {
            case 0:
                isWorkScreen = displayID == 0;
                break;
            case 1:
                isWorkScreen = 4096 == displayID;
                break;
        }
        VSlog.i(TAG, "isWorkScreen: " + isWorkScreen + " ,displayID: " + displayID);
        return isWorkScreen;
    }

    private int interceptKeyBeforeQueueing(boolean down, int keyCode, KeyEvent event, boolean isScreenOn) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        boolean vibra;
        int repeatCount = event.getRepeatCount();
        int reject_type = 0;
        VSlog.i(TAG, "interceptKeyBeforeQueueing " + keyCode + VivoWmsFoldUiUtil.COMMA_SEPARATOR + down + VivoWmsFoldUiUtil.COMMA_SEPARATOR + repeatCount);
        this.mCurKeyCode = keyCode;
        if (!responseForKey(keyCode)) {
            VSlog.i(TAG, "just shield the key");
            return 0;
        }
        String os = getOsType();
        if ("vos".equals(os) && ((keyCode == 51 && !isPackageExist(PKG_WHATSAPP)) || (keyCode == 34 && !isPackageExist(PKG_FACEBOOK)))) {
            VSlog.i(TAG, "Package not exist: " + getPackageName(keyCode));
            return 0;
        }
        if (this.mSmartWakeView != null) {
            VSlog.i(TAG, "smartwake view showing, not response.");
            return 0;
        }
        if (this.mDisplayManager.getDisplay(getDisplayID()) == null) {
            VSlog.i(TAG, "event screen not exists, do nothing.");
            return 0;
        }
        if (repeatCount == 0) {
            if (this.mHasReportedSmartwakeKey) {
                VSlog.i(TAG, "Has reported smartwake key " + down);
            } else if (down) {
                this.mHasGdataRefresh = false;
                this.mWakeLock.acquire();
                registerAccSensor();
                int waitCount = 0;
                while (!this.mHasGdataRefresh && waitCount < 40) {
                    waitCount++;
                    SystemClock.sleep(5L);
                }
                this.mWakeLock.release();
                unregisterAccSensor();
                if (waitCount == 40) {
                    VSlog.i(TAG, "wait gsensor data timeout!!");
                }
                this.DropEventFlag = updateDropEventflag();
                this.vcodeParams.put("keycode", Integer.toString(keyCode));
                reject_type = 0;
                if (this.mIsPhoneHeadStand || ((keyCode == 224 && this.DropEventFlag) || this.mNeedReject)) {
                    if (this.DropEventFlag) {
                        reject_type = 0 | 2;
                    }
                    if (this.mIsPhoneHeadStand) {
                        reject_type |= 1;
                    }
                    if (this.mNeedReject) {
                        reject_type |= 4;
                    }
                    this.vcodeParams.put("headstand", Integer.toString(reject_type));
                    VSlog.i(TAG, "drop ts wakeup key, down, reject type: " + reject_type);
                    sendDclickDataCollect(0L);
                    return 0;
                }
                this.mIsSmartkeyDownReported = true;
                VSlog.i(TAG, "Phone direction is normal down");
                this.vcodeParams.put("headstand", "0");
                sendDclickDataCollect(0L);
            } else {
                if (!this.mIsSmartkeyDownReported || this.mIsPhoneHeadStand || ((keyCode == 224 && this.DropEventFlag) || this.mNeedReject)) {
                    VSlog.i(TAG, "Phone is headstand, drop ts wakeup key, up");
                    return 0;
                }
                VSlog.i(TAG, "Phone direction is normal up");
                this.mHasReportedSmartwakeKey = true;
                this.mIsSmartkeyDownReported = false;
            }
        }
        switch (keyCode) {
            case 19:
            case 29:
            case 31:
            case 33:
            case 34:
            case 36:
            case 43:
            case 50:
            case 51:
            case 502:
            case Vendor2Config.PANEL_POWER_MODE /* 522 */:
                if (isFbeLocked() && keyCode == 502) {
                    sendDisplayScreenWakeUp(200L);
                    break;
                } else if (down && repeatCount == 0) {
                    boolean isIdle = false;
                    boolean isRinging = false;
                    if (this.mTelecomManager != null) {
                        isRinging = this.mTelecomManager.isRinging();
                        isIdle = this.mTelecomManager.getCallState() == 0;
                    }
                    if (isIdle) {
                        this.mHandler.removeMessages(4);
                        if (this.mHandler.hasMessages(2)) {
                            VSlog.i(TAG, "prepare removed. hasMessages...");
                        }
                        this.mWakeLock.acquire();
                        Message msg = this.mHandler.obtainMessage(1);
                        msg.arg1 = keyCode;
                        msg.arg2 = 0;
                        this.mHandler.sendMessageDelayed(msg, 0L);
                        vibra = true;
                    } else if (isRinging) {
                        wakeupByPM(event.getEventTime());
                        vibra = true;
                    } else {
                        this.mWakeLock.acquire();
                        Message msg2 = this.mHandler.obtainMessage(1);
                        msg2.arg1 = keyCode;
                        msg2.arg2 = -1;
                        this.mHandler.sendMessageDelayed(msg2, 0L);
                        wakeupByPM(event.getEventTime());
                        vibra = true;
                    }
                    if (vibra) {
                        performHapticFeedback(keyCode);
                        break;
                    }
                }
                break;
            case 21:
            case 22:
            case 41:
                if (isFbeLocked()) {
                    if (keyCode != 22 && keyCode != 21) {
                        if (keyCode == 41) {
                            sendDisplayScreenWakeUp(200L);
                            break;
                        }
                    }
                }
                if (down && repeatCount == 0) {
                    boolean isIdle2 = false;
                    if (this.mTelecomManager != null) {
                        isIdle2 = this.mTelecomManager.getCallState() == 0;
                    }
                    if (isIdle2) {
                        int mediaKeyCode = 0;
                        boolean vibra2 = false;
                        int cardSwitch = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "bbk_screen_disable_card_slide_setting", 0, -2);
                        int leftSwitch = Settings.System.getIntForUser(this.mContext.getContentResolver(), "bbk_screen_disable_change_music_setting", 0, -2);
                        VSlog.i(TAG, " cardSwitch is: " + cardSwitch + " leftSwitch is: " + leftSwitch);
                        if (keyCode == 21) {
                            if (cardSwitch == 1 && leftSwitch == 0) {
                                boolean isSecure = getKeyguardManager().isKeyguardSecure();
                                boolean isLocked = getKeyguardManager().isKeyguardLocked();
                                VSlog.i(TAG, "card package keycode: " + keyCode + " isSecure: " + isSecure + " isLocked:" + isLocked);
                                if (!isFbeLocked()) {
                                    sendDisplayScreenWakeUp(0L);
                                    launchApp(keyCode, isSecure, isLocked);
                                    break;
                                } else {
                                    break;
                                }
                            } else if (isMusicActive()) {
                                mediaKeyCode = 88;
                            }
                        } else if (keyCode == 22) {
                            if (cardSwitch != 1 || leftSwitch != 0) {
                                if (isMusicActive()) {
                                    mediaKeyCode = 87;
                                }
                            }
                        } else {
                            mediaKeyCode = 85;
                            vibra2 = true;
                        }
                        sendSimulatedMediaButtonEvent(mediaKeyCode);
                        if (vibra2) {
                            performHapticFeedback(keyCode);
                        }
                    }
                }
                this.mHasReportedSmartwakeKey = false;
                break;
            case StructXfrmUsersaInfo.STRUCT_SIZE /* 224 */:
                if (down && repeatCount == 0) {
                    if (getDisplayID() == 4096) {
                        notifyProcessByDoubleTap();
                    }
                    performHapticFeedback(keyCode);
                    wakeupByWho(event.getEventTime());
                }
                break;
            case 503:
                VLog.i("CUSTOM_SmartwakeHandler", "KEYCODE_CUSTOM_GESTURE");
                if (!down || repeatCount != 0) {
                    break;
                } else {
                    startCustomGestureService();
                    break;
                }
        }
        return 0;
    }

    public boolean isPackageExist(String packageName) throws PackageManager.NameNotFoundException {
        PackageManager pm = this.mContext.getPackageManager();
        try {
            pm.getApplicationInfo(packageName, 8192);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    @Override // com.android.server.policy.IVivoWindowListener
    public IBinder getWindowToken() {
        IBinder windowToken = null;
        if (this.mSmartWakeView != null && (windowToken = this.mSmartWakeView.getWindowToken()) == null) {
            VSlog.i(TAG, "window failed...");
        }
        return windowToken;
    }

    private class ScreenTurningOnListener implements DisplayManager.DisplayListener {
        private ScreenTurningOnListener() {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            if (VivoSmartwakeKeyHandler.this.getDisplayID() == displayId && VivoSmartwakeKeyHandler.this.isScreenOn(displayId)) {
                if (VivoSmartwakeKeyHandler.this.mHandler.hasMessages(2)) {
                    VivoSmartwakeKeyHandler.this.mHandler.removeMessages(2);
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "remove light msg");
                    VivoSmartwakeKeyHandler.this.mWakeLock.release();
                } else {
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "screen on: " + displayId);
                }
                VivoSmartwakeKeyHandler.this.onFinishScreenTurningOn();
                VivoSmartwakeKeyHandler.this.unregisterScreenTurningOnListener();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isScreenOn(int displayID) {
        return checkScreenStatus(displayID, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean checkScreenStatus(int displayID, int displayState) {
        Display display = this.mDisplayManager.getDisplay(displayID);
        return display != null && displayState == display.getState();
    }

    private void registerScreenTurningOnListener() {
        if (this.mScreenTurningOnListener == null) {
            this.mScreenTurningOnListener = new ScreenTurningOnListener();
            this.mDisplayManager.registerDisplayListener(this.mScreenTurningOnListener, this.mHandler);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unregisterScreenTurningOnListener() {
        if (this.mScreenTurningOnListener != null) {
            this.mDisplayManager.unregisterDisplayListener(this.mScreenTurningOnListener);
            this.mScreenTurningOnListener = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerScreenDisplayListener() {
        this.mDisplayManager.registerDisplayListener(new ScreenDisplayListener(), this.mHandler);
    }

    private class ScreenDisplayListener implements DisplayManager.DisplayListener {
        private ScreenDisplayListener() {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            WindowManager wm = (WindowManager) VivoSmartwakeKeyHandler.this.mContext.getSystemService(WindowManager.class);
            DisplayMetrics dm = new DisplayMetrics();
            Display display = wm.getDefaultDisplay();
            if (!VivoSmartwakeKeyHandler.this.isPocketListenerRegister) {
                VivoSmartwakeKeyHandler.this.mSceneRecognizeManager = (SceneRecognizeManager) VivoSmartwakeKeyHandler.this.mContext.getSystemService("vivo_scene_recognize");
                VivoSmartwakeKeyHandler.this.RegisterPocketListener();
            } else {
                VLog.e(VivoSmartwakeKeyHandler.TAG, "PocketListener is Register");
            }
            VivoSmartwakeKeyHandler.this.mMaxWidth = 1;
            VivoSmartwakeKeyHandler.this.mMaxWidth = 1;
            display.getRealMetrics(dm);
            VivoSmartwakeKeyHandler.this.mSysWidth = Math.min(dm.widthPixels, dm.heightPixels);
            VivoSmartwakeKeyHandler.this.mSysHeight = Math.max(dm.widthPixels, dm.heightPixels);
            Display.Mode[] supportMode = display.getSupportedModes();
            if (supportMode.length > 1) {
                VivoSmartwakeKeyHandler.this.mSupportMultiResolution = true;
                for (int i = 0; i < supportMode.length; i++) {
                    try {
                        int tempWidth = supportMode[i].getPhysicalWidth();
                        int tempHeight = supportMode[i].getPhysicalHeight();
                        if (tempWidth > VivoSmartwakeKeyHandler.this.mMaxWidth) {
                            VivoSmartwakeKeyHandler.this.mMaxWidth = tempWidth;
                            VivoSmartwakeKeyHandler.this.mMaxHeight = tempHeight;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
            VSlog.i(VivoSmartwakeKeyHandler.TAG, "mMaxWidth: " + VivoSmartwakeKeyHandler.this.mMaxWidth + " mMaxHeight: " + VivoSmartwakeKeyHandler.this.mMaxHeight);
            if (VivoSmartwakeKeyHandler.this.mWaitOffDisplayID == displayId) {
                if (VivoSmartwakeKeyHandler.this.checkScreenStatus(displayId, 1) || VivoSmartwakeKeyHandler.this.checkScreenStatus(displayId, 2)) {
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "Screen " + displayId + " changed to OFF/ON, start smartwake anim.");
                    VivoSmartwakeKeyHandler.this.mWaitOffDisplayID = -1;
                    VivoSmartwakeKeyHandler.this.mHandler.removeMessages(11);
                    VivoSmartwakeKeyHandler.this.sendViewStartMsg(0L);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendViewStartMsg(long delayMillis) {
        this.mHandler.removeMessages(4);
        Message msg = this.mHandler.obtainMessage(3);
        this.mHandler.sendMessageDelayed(msg, delayMillis);
    }

    @Override // com.android.server.policy.IVivoWindowListener
    public void onFinishScreenTurningOn() {
        VSlog.i(TAG, "onFinishScreenTurningOn " + this.mKeyCode);
        if (this.mKeyCode != 0) {
            sendViewStartMsg(0L);
            if (this.mKeyCode != 50) {
                this.mKeyCode = 0;
                return;
            }
            return;
        }
        sendViewDisable(0L);
    }

    @Override // com.android.server.policy.IVivoWindowListener
    public void notifyWindowsDrawn(IBinder appToken) {
        VSlog.i(TAG, "notifyWindowsDrawn " + appToken);
        String tokenStr = appToken.toString();
        if (this.mSmartWakeView != null && tokenStr != null && this.mLaunchPkgName != null && tokenStr.contains(this.mLaunchPkgName) && this.isWaitWindowsDrawn) {
            this.isWaitWindowsDrawn = false;
            if (!this.mIsCharAnimationPlaying) {
                VSlog.i(TAG, "WindowsDrawn startAlphaAnimation...");
                sendAlphaAnimation(0L);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendCameraViewDisable(long delay) {
        this.mHandler.removeMessages(12);
        Message msg = this.mHandler.obtainMessage(12);
        this.mHandler.sendMessageDelayed(msg, delay);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendViewDisable(long delay) {
        this.mHandler.removeMessages(4);
        Message msg = this.mHandler.obtainMessage(4);
        this.mHandler.sendMessageDelayed(msg, delay);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendAlphaAnimation(long delay) {
        this.mHandler.removeMessages(9);
        Message msg = this.mHandler.obtainMessage(9);
        this.mHandler.sendMessageDelayed(msg, delay);
    }

    private void sendDisplayScreenWakeUp(long delay) {
        this.mHandler.removeMessages(10);
        Message msg = this.mHandler.obtainMessage(10);
        this.mHandler.sendMessageDelayed(msg, delay);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startAlphaAnimation() {
        if (this.mSmartWakeView != null) {
            this.mSmartWakeView.startAlphaAnimation();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void viewEnable(int keyCode, boolean visible, boolean wakeup) {
        if (this.mSmartWakeView == null) {
            if (this.mDisplayManager.getDisplay(getDisplayID()) == null) {
                VSlog.i(TAG, "show smartwake view screen not exists, do nothing.");
                return;
            }
            if (this.mPowerManager.isInteractive() && isDoubleScreenProject()) {
                registerScreenTurningOnListener();
            }
            logoutAntiMisoperation();
            this.mSmartWakeView = new VivoSmartwakeView(this.mContext);
            if (this.mSupportMultiResolution) {
                this.mSmartWakeView.setResolutionIndex(this.mMaxWidth, this.mMaxHeight, this.mSysWidth, this.mSysHeight);
            }
            this.mSmartWakeView.setmKeyCode(keyCode);
            this.mSmartWakeView.setAnimEndlistener(new VivoSmartwakeCharContainer.SmartWakeCallback() { // from class: com.android.server.policy.key.VivoSmartwakeKeyHandler.4
                @Override // com.android.server.policy.key.VivoSmartwakeCharContainer.SmartWakeCallback
                public void AllAnimationEnd() {
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "AllAnimationEnd...");
                    VivoSmartwakeKeyHandler.this.mHandler.removeMessages(4);
                    VivoSmartwakeKeyHandler.this.viewDisable();
                }

                @Override // com.android.server.policy.key.VivoSmartwakeCharContainer.SmartWakeCallback
                public void charAnimationEnd() throws NoSuchMethodException, SecurityException {
                    VSlog.i(VivoSmartwakeKeyHandler.TAG, "charAnimationEnd, waitWindowDrawn: " + VivoSmartwakeKeyHandler.this.isWaitWindowsDrawn);
                    VivoSmartwakeKeyHandler.this.mIsCharAnimationPlaying = false;
                    if (VivoSmartwakeKeyHandler.this.isWaitWindowsDrawn) {
                        if ("com.android.camera".equals(VivoSmartwakeKeyHandler.this.mLaunchPkgName)) {
                            VivoSmartwakeKeyHandler.this.sendViewDisable(0L);
                        } else {
                            VivoSmartwakeKeyHandler.this.sendAlphaAnimation(500L);
                        }
                    } else {
                        VivoSmartwakeKeyHandler.this.sendAlphaAnimation(0L);
                    }
                    if (50 == VivoSmartwakeKeyHandler.this.mKeyCode) {
                        if (!VivoSmartwakeKeyHandler.this.isFbeLocked()) {
                            VivoSmartwakeKeyHandler.this.offScreen();
                            boolean isSecure = VivoSmartwakeKeyHandler.this.getKeyguardManager().isKeyguardSecure();
                            boolean isLocked = VivoSmartwakeKeyHandler.this.getKeyguardManager().isKeyguardLocked();
                            VSlog.i(VivoSmartwakeKeyHandler.TAG, "start back screen pic: " + isSecure + VivoWmsFoldUiUtil.COMMA_SEPARATOR + isLocked);
                            VivoSmartwakeKeyHandler.this.launchApp(VivoSmartwakeKeyHandler.this.mKeyCode, isSecure, isLocked);
                        }
                        VivoSmartwakeKeyHandler.this.mKeyCode = 0;
                    }
                }
            });
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1, -1);
            lp.type = 2021;
            lp.flags = 525592;
            if (ActivityManager.isHighEndGfx()) {
                lp.flags |= 16777216;
                lp.privateFlags = 2 | lp.privateFlags;
            }
            if (522 != this.mKeyCode) {
                lp.screenOrientation = 1;
            }
            lp.format = 1;
            lp.preferedDisplay = getWMPreferedDisplay();
            VSlog.i(TAG, "add view display id: " + lp.preferedDisplay);
            lp.layoutInDisplayCutoutMode = 3;
            lp.setTitle("VivoSmartwakeView");
            WindowManager wm = (WindowManager) this.mContext.getSystemService("window");
            lp.inputFeatures |= 1;
            lp.setFitInsetsTypes(0);
            if (!isScreenOn(0) && !isScreenOn(4096)) {
                sendDisplayScreenWakeUp(400L);
            }
            wm.addView(this.mSmartWakeView, lp);
            wm.updateViewLayout(this.mSmartWakeView, lp);
            this.mSmartWakeView.setVisibility(visible ? 0 : 8);
            this.mSmartWakeView.invalidate();
            return;
        }
        this.mSmartWakeView.setmKeyCode(keyCode);
        this.mSmartWakeView.setVisibility(visible ? 0 : 8);
        if (wakeup) {
            wakeupByPM();
            if (this.mHandler.hasMessages(2)) {
                this.mHandler.removeMessages(2);
                VSlog.i(TAG, "enabled wakeup... removed...");
                this.mWakeLock.release();
                return;
            }
            VSlog.i(TAG, "enabled wakeup...");
            return;
        }
        VSlog.i(TAG, "enabled not wakeup...");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void viewStart(boolean isSecure) throws IOException {
        if (this.mSmartWakeView != null) {
            this.mSmartWakeView.startTrackAnimation(isSecure);
            this.mIsCharAnimationPlaying = true;
        } else {
            VSlog.i(TAG, "disabled...");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void viewTimeoutDisable() {
        VSlog.i(TAG, "disable timeout.");
        unregisterScreenTurningOnListener();
        viewDisable();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void viewDisable() {
        if (this.mSmartWakeView != null) {
            WindowManager wm = (WindowManager) this.mContext.getSystemService("window");
            wm.removeView(this.mSmartWakeView);
            this.mSmartWakeView = null;
            VSlog.i(TAG, "disable " + this.mWakeLock.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void viewUpdateDisappearTime(int keyCode, boolean isSecure) {
        if (this.mSmartWakeView != null) {
            this.mSmartWakeView.updateDisappearTime(keyCode, isSecure);
        }
    }

    private void performHapticFeedback(int keyCode) {
        this.mVivoPolicy.performHapticFeedback(1, false, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public KeyguardManager getKeyguardManager() {
        if (this.mKeyguardManager == null) {
            this.mKeyguardManager = (KeyguardManager) this.mContext.getSystemService("keyguard");
        }
        return this.mKeyguardManager;
    }

    private boolean isMusicActive() {
        AudioManager am = (AudioManager) this.mContext.getSystemService("audio");
        if (am == null) {
            VSlog.i(TAG, "isMusicActive: couldn't get AudioManager reference");
            return false;
        }
        return am.isMusicActive();
    }

    private void sendSimulatedMediaButtonEvent(int keyCode) {
        if (keyCode == 0) {
            return;
        }
        VSlog.i(TAG, "simulated music " + keyCode);
        long time = SystemClock.uptimeMillis();
        KeyEvent keyEvent = new KeyEvent(time, time, 0, keyCode, 0);
        this.mVivoPolicy.sendMediaKeyEvent(keyEvent);
        KeyEvent keyEvent2 = new KeyEvent(time, time, 1, keyCode, 0);
        this.mVivoPolicy.sendMediaKeyEvent(keyEvent2);
        if (this.mHandler.hasMessages(5)) {
            this.mHandler.removeMessages(5);
            this.mWakeLock.release();
            VSlog.i(TAG, "media wakelock removed.");
        }
        this.mWakeLock.acquire();
        Message msg = this.mHandler.obtainMessage(5);
        this.mHandler.sendMessageDelayed(msg, VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    private IWindowManager getWMS() {
        if (this.mWMS == null) {
            this.mWMS = IWindowManager.Stub.asInterface(ServiceManager.getService("window"));
        }
        return this.mWMS;
    }

    private void dismissKeyguard() {
        SystemProperties.set(PROP_DISMISS, "1");
        this.mDismissKeyguard = true;
        try {
            VSlog.i(TAG, "dismissKeyguard ");
            getWMS().dismissKeyguard((IKeyguardDismissCallback) null, "smartwake");
        } catch (RemoteException e) {
            VSlog.i(TAG, "dismissKeyguard " + e.toString());
        }
    }

    private void getDisplayInfor(KeyEvent event) {
        this.mDisplayMode = getDisplayMode(event);
        this.mDisplayID = getDisplayID(event);
        VSlog.i(TAG, "display mode: " + this.mDisplayMode + " ,display id:" + this.mDisplayID);
    }

    private int getDisplayMode() {
        return this.mDisplayMode;
    }

    private int getAnotherDisplayMode(int mode) {
        return mode == 0 ? 1 : 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getDisplayID() {
        return this.mDisplayID;
    }

    private String getInputDeviceName(KeyEvent event) {
        InputDevice inputDevice = InputDevice.getDevice(event.getDeviceId());
        if (inputDevice == null) {
            return null;
        }
        String inputDeviceName = inputDevice.getName();
        return inputDeviceName;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:14:0x0048  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int getDisplayMode(android.view.KeyEvent r6) {
        /*
            r5 = this;
            r0 = -1
            java.lang.String r1 = r5.getInputDeviceName(r6)
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            java.lang.String r3 = "display mode input device name: "
            java.lang.StringBuilder r2 = r2.append(r3)
            java.lang.StringBuilder r2 = r2.append(r1)
            java.lang.String r2 = r2.toString()
            java.lang.String r3 = "smartwake "
            vivo.util.VSlog.i(r3, r2)
            int r2 = r1.hashCode()
            switch(r2) {
                case -1550123444: goto L3d;
                case -153483679: goto L32;
                case 469690098: goto L27;
                default: goto L26;
            }
        L26:
            goto L48
        L27:
            java.lang.String r2 = "vivo_ts"
            boolean r2 = r1.equals(r2)
            if (r2 == 0) goto L26
            r2 = 0
            goto L49
        L32:
            java.lang.String r2 = "vivo_ts_second"
            boolean r2 = r1.equals(r2)
            if (r2 == 0) goto L26
            r2 = 2
            goto L49
        L3d:
            java.lang.String r2 = "vivo_ts_pen"
            boolean r2 = r1.equals(r2)
            if (r2 == 0) goto L26
            r2 = 1
            goto L49
        L48:
            r2 = -1
        L49:
            switch(r2) {
                case 0: goto L65;
                case 1: goto L65;
                case 2: goto L63;
                default: goto L4c;
            }
        L4c:
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            java.lang.String r4 = " unknown input device name: "
            java.lang.StringBuilder r2 = r2.append(r4)
            java.lang.StringBuilder r2 = r2.append(r1)
            java.lang.String r2 = r2.toString()
            vivo.util.VSlog.i(r3, r2)
            goto L67
        L63:
            r0 = 0
            goto L67
        L65:
            r0 = 0
        L67:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.key.VivoSmartwakeKeyHandler.getDisplayMode(android.view.KeyEvent):int");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:16:0x0054  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private int getDisplayID(android.view.KeyEvent r7) {
        /*
            r6 = this;
            r0 = -1
            int r1 = r7.getDeviceId()
            android.view.InputDevice r1 = android.view.InputDevice.getDevice(r1)
            java.lang.String r2 = "smartwake "
            if (r1 == 0) goto L75
            java.lang.String r3 = r1.getName()
            java.lang.StringBuilder r4 = new java.lang.StringBuilder
            r4.<init>()
            java.lang.String r5 = "display id input device name: "
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.StringBuilder r4 = r4.append(r3)
            java.lang.String r4 = r4.toString()
            vivo.util.VSlog.i(r2, r4)
            com.android.server.policy.key.VivoSmartwakeKeyHandler.mInputDeviceName = r3
            int r4 = r3.hashCode()
            switch(r4) {
                case -1550123444: goto L49;
                case -153483679: goto L3e;
                case 469690098: goto L33;
                default: goto L32;
            }
        L32:
            goto L54
        L33:
            java.lang.String r4 = "vivo_ts"
            boolean r4 = r3.equals(r4)
            if (r4 == 0) goto L32
            r4 = 0
            goto L55
        L3e:
            java.lang.String r4 = "vivo_ts_second"
            boolean r4 = r3.equals(r4)
            if (r4 == 0) goto L32
            r4 = 2
            goto L55
        L49:
            java.lang.String r4 = "vivo_ts_pen"
            boolean r4 = r3.equals(r4)
            if (r4 == 0) goto L32
            r4 = 1
            goto L55
        L54:
            r4 = -1
        L55:
            switch(r4) {
                case 0: goto L72;
                case 1: goto L72;
                case 2: goto L70;
                default: goto L58;
            }
        L58:
            java.lang.StringBuilder r4 = new java.lang.StringBuilder
            r4.<init>()
            java.lang.String r5 = "unknown input device name: "
            java.lang.StringBuilder r4 = r4.append(r5)
            java.lang.StringBuilder r4 = r4.append(r3)
            java.lang.String r4 = r4.toString()
            vivo.util.VSlog.i(r2, r4)
            goto L74
        L70:
            r0 = 0
            goto L74
        L72:
            r0 = 0
        L74:
            goto L7b
        L75:
            java.lang.String r3 = "inputdevice is null"
            vivo.util.VSlog.i(r2, r3)
        L7b:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.policy.key.VivoSmartwakeKeyHandler.getDisplayID(android.view.KeyEvent):int");
    }

    private int getWMPreferedDisplay() {
        int wmPreferedDisplay = -1;
        int displayID = getDisplayID();
        switch (displayID) {
            case 0:
                wmPreferedDisplay = 1;
                break;
            case 4096:
                wmPreferedDisplay = 1;
                break;
            default:
                VSlog.i(TAG, "unknown display id: " + displayID);
                break;
        }
        VSlog.i(TAG, "getWMPreferedDisplay ,wmPreferedDisplay: " + wmPreferedDisplay + " ,displayID: " + displayID);
        return wmPreferedDisplay;
    }

    private void requestMultiDisplayState() {
        int mode = getDisplayMode();
        requestMultiDisplayState(mode);
    }

    private void requestMultiDisplayState(int mode) {
        if (isDoubleScreenProject() && this.mDisplayManager.getDisplay(getDisplayID()) != null) {
            VSlog.i(TAG, "requestMultiDisplayState mode: " + mode);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void offScreen() {
        offScreen(getDisplayMode());
    }

    private void offScreen(int mode) {
        VSlog.i(TAG, "offscreen mode: " + mode);
        requestMultiDisplayState(mode);
        this.mPowerManager.goToSleep(SystemClock.uptimeMillis());
    }

    private void wakeupByPM(long time) {
        requestMultiDisplayState();
        this.mPowerManager.wakeUp(time);
    }

    private void wakeupByWho(long time) {
        VSlog.i(TAG, "wakeupByWho is called");
        requestMultiDisplayState();
        if (!isDoubleScreenProject() || getDisplayID() == 4096) {
            this.mPowerManager.wakeUp(time, 0, "double-tap");
        } else {
            this.mPowerManager.wakeUp(time, 0, "double-tap-primary");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void wakeupByPM() {
        VSlog.i(TAG, "wakeupByPM is called");
        requestMultiDisplayState();
        PowerManager.WakeLock pmWakeLock = this.mPowerManager.newWakeLock(268435466, "SmartWake");
        pmWakeLock.acquire(VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
    }

    private void logoutAntiMisoperation() {
        PowerManager.WakeLock pmWakeLock = this.mPowerManager.newWakeLock(1, "SmartWakeLogoutAntiMisoperation");
        pmWakeLock.acquire(1000L);
    }

    private void keyguardGoingAway() {
        try {
            ActivityTaskManager.getService().keyguardGoingAway(4);
        } catch (RemoteException e) {
            VSlog.i(TAG, "keyguardGoingAway " + e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void launchApp(int keyCode, boolean isSecure, boolean isLocked) throws NoSuchMethodException, SecurityException {
        this.mPendingIntent = null;
        this.mHandler.removeCallbacks(this.mUserPresentRunnable);
        this.mLaunchPkgName = getPackageName(keyCode);
        this.isWaitWindowsDrawn = true;
        switch (keyCode) {
            case 0:
                VSlog.i(TAG, "an unknown key...");
                break;
            case 19:
            case 21:
            case 29:
            case 31:
            case 33:
            case 34:
            case 36:
            case 43:
            case 50:
            case 51:
            case Vendor2Config.PANEL_POWER_MODE /* 522 */:
                launchAppInternal(keyCode, isSecure, isLocked);
                break;
            case 502:
                launchCamera(isSecure, isLocked);
                break;
        }
    }

    private void launchAppInternal(int keyCode, boolean isSecure, boolean isLocked) throws NoSuchMethodException, SecurityException {
        boolean isSetLss = isRunningForeground(keyCode);
        ComponentName cn = getComponentName(keyCode);
        VSlog.i(TAG, "launchAppInternal keyCode: " + keyCode + ",isSecure: " + isSecure + ",isLocked: " + isLocked + ",isSetLss: " + isSetLss);
        if (isSetLss || isSecure || cn == null) {
            this.isWaitWindowsDrawn = false;
        }
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addFlags(874577920);
        intent.setComponent(cn);
        intent.addCategory("android.intent.category.LAUNCHER");
        if (keyCode == 33) {
            intent.putExtra("start-mode", "smartwake");
        } else if (keyCode == 522) {
            intent.putExtra("come_from", "com.android.smartwake");
        }
        if (cn == null) {
            if (!isSecure) {
                dismissKeyguard();
                return;
            } else {
                if (isLocked) {
                    broadcastKeyguardDismiss();
                    return;
                }
                return;
            }
        }
        if (this.mKeyCode != 50) {
            if (keyCode != 21) {
                if (isSecure && isLocked) {
                    this.mPendingIntent = intent;
                    broadcastKeyguardDismiss();
                } else if (isLocked) {
                    dismissKeyguard();
                    keyguardGoingAway();
                }
            }
            VSlog.i(TAG, "launchapp: " + this.mLaunchPkgName);
            this.eSettingKeyCode = keyCode;
            startActivity(intent);
            if (keyCode == 43) {
                this.mPendingIntent = intent;
                this.mPendingIntent.putExtra(EXTRA_USER_PRESENT_DELAY, 200);
            }
        }
    }

    private void launchCamera(boolean isSecure, boolean isLocked) throws NoSuchMethodException, SecurityException {
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addFlags(807469056);
        intent.putExtra("SlideToCamera", "wakeup");
        boolean isForeground = isRunningForeground("com.android.camera");
        boolean childrenMode = isInChildrenMode();
        VSlog.i(TAG, "launchCamera isForeground: " + isForeground + ", childrenMode: " + childrenMode);
        if ((isForeground && !isSecure) || childrenMode) {
            this.isWaitWindowsDrawn = false;
        }
        if (isForeground) {
            if (isSecure && isLocked) {
                intent.setFlags(268533760);
            } else {
                intent.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
            }
        } else {
            intent.setFlags(268533760);
        }
        if (!isSecure || !isLocked) {
            intent.setClassName("com.android.camera", "com.android.camera.CameraActivity");
            intent.addCategory("android.intent.category.LAUNCHER");
            intent.putExtra("wave_open_application", "1");
        } else {
            intent.addFlags(8388608);
            intent.setAction(VivoCameraKeyHandler.ACTION_START_CAMERA_SECURE);
            intent.putExtra("wave_open_application", "0");
        }
        if (isLocked && !isSecure) {
            dismissKeyguard();
            keyguardGoingAway();
        }
        startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isFbeLocked() {
        ((UserManager) this.mContext.getSystemService(UserManager.class)).isUserUnlocked(Process.myUserHandle());
        boolean isSecure = getKeyguardManager().isKeyguardSecure();
        return isFbeLocked(isSecure);
    }

    private boolean isFbeLocked(boolean isSecure) {
        boolean isFbeUserUnloced = ((UserManager) this.mContext.getSystemService(UserManager.class)).isUserUnlocked(Process.myUserHandle());
        VSlog.i(TAG, "isFbeUserUnloced: " + isFbeUserUnloced + ", isSecure: " + isSecure + ", mIsFbeProject: " + this.mIsFbeProject);
        return this.mIsFbeProject && isSecure && !isFbeUserUnloced;
    }

    private boolean isInChildrenMode() {
        return "true".equals(Settings.System.getString(this.mContext.getContentResolver(), "vivo_children_mode_enable"));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startActivity(Intent intent) throws NoSuchMethodException, SecurityException {
        startActivity(intent, getDisplayID());
    }

    private void startActivity(Intent intent, int displayID) throws NoSuchMethodException, SecurityException {
        String os = getOsType();
        String version = getOsVersion();
        Float Version = Float.valueOf(Float.parseFloat(version));
        try {
            ActivityOptions options = ActivityOptions.makeBasic();
            if (isDoubleScreenProject()) {
                options.setLaunchDisplayId(displayID);
            }
            if ("vos".equals(os) && Version.floatValue() >= 3.0d && this.eSettingKeyCode == 33 && this.eSettingUserId == 999) {
                this.mContext.startActivityAsUser(intent, options.toBundle(), UserHandle.of(this.eSettingUserId));
            } else {
                this.mContext.startActivityAsUser(intent, options.toBundle(), UserHandle.CURRENT);
            }
            VSlog.i(TAG, "start activity, userID: " + this.eSettingUserId);
        } catch (Exception e) {
            VSlog.i(TAG, "startActivity " + e.toString());
        }
    }

    public boolean isDialContacts() throws PackageManager.NameNotFoundException {
        Bundle metaData;
        try {
            ApplicationInfo applicationInfo = this.mContext.getPackageManager().getApplicationInfo(PKG_CONTACTS, 128);
            if (applicationInfo != null && (metaData = applicationInfo.metaData) != null) {
                return metaData.getBoolean(META_DATA_CONTAINS_DIALER, false);
            }
            return false;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean isRunningForeground(int keyCode) throws NoSuchMethodException, SecurityException {
        String os = getOsType();
        String version = getOsVersion();
        Float Version = Float.valueOf(Float.parseFloat(version));
        String country = SystemProperties.get("ro.product.customize.bbk");
        switch (keyCode) {
            case 29:
                boolean foreground = isRunningForeground(PKG_EMAIL);
                return foreground;
            case 31:
                if (!"ID".equals(country) && !"RU".equals(country) && "2.1".equals(version) && isPackageExist(PKG_GOOGLE_DIALER)) {
                    boolean foreground2 = isRunningForeground(PKG_GOOGLE_DIALER);
                    return foreground2;
                }
                if (!isDialContacts()) {
                    boolean foreground3 = isRunningForeground(PKG_DIALER);
                    return foreground3;
                }
                boolean foreground4 = isRunningForeground(PKG_CONTACTS);
                return foreground4;
            case 33:
                boolean foreground5 = isRunningForeground(PKG_BROWSER);
                if ("vos".equals(os) && Version.floatValue() >= 3.0d) {
                    String settingPkg = Settings.System.getStringForUser(this.mContext.getContentResolver(), "bbk_screen_disable_wake_browser_setting", -2);
                    if (!"1".equals(settingPkg)) {
                        String[] pkgRes = settingPkg.split(";");
                        boolean foreground6 = isRunningForeground(pkgRes[0]);
                        return foreground6;
                    }
                    return foreground5;
                }
                return foreground5;
            case 34:
                boolean foreground7 = isRunningForeground(PKG_FACEBOOK);
                return foreground7;
            case 36:
                boolean foreground8 = isRunningForeground(PKG_PAIR_SCRAWL);
                return foreground8;
            case 43:
                boolean foreground9 = isRunningForeground(PKG_MOBILEQQ);
                return foreground9;
            case 50:
                boolean foreground10 = isRunningForeground(PKG_BACK_PIC);
                return foreground10;
            case 51:
                if ("IN".equals(country) || "ID".equals(country) || "MY".equals(country) || "vos".equals(os)) {
                    boolean foreground11 = isRunningForeground(PKG_WHATSAPP);
                    return foreground11;
                }
                boolean foreground12 = isRunningForeground("com.tencent.mm");
                return foreground12;
            case Vendor2Config.PANEL_POWER_MODE /* 522 */:
                if ("vos".equals(os)) {
                    boolean foreground13 = isRunningForeground(PKG_NOTES_VOS);
                    return foreground13;
                }
                boolean foreground14 = isRunningForeground(PKG_NOTES_FOS);
                return foreground14;
            default:
                return false;
        }
    }

    private ComponentName getComponentName(int keyCode) throws NoSuchMethodException, SecurityException {
        String pkgName = null;
        String clsName = null;
        String os = getOsType();
        String version = getOsVersion();
        Float Version = Float.valueOf(Float.parseFloat(version));
        String country = SystemProperties.get("ro.product.customize.bbk");
        VSlog.i(TAG, " " + os + version);
        switch (keyCode) {
            case 21:
                pkgName = PKG_CARD_PACKAGE;
                clsName = "com.vivo.card.ui.TransparentForCardActivity";
                break;
            case 29:
                pkgName = PKG_EMAIL;
                clsName = getMainActivityClass(PKG_EMAIL);
                break;
            case 31:
                if (!"ID".equals(country) && !"RU".equals(country) && "2.1".equals(version) && isPackageExist(PKG_GOOGLE_DIALER)) {
                    pkgName = PKG_GOOGLE_DIALER;
                } else if (!isDialContacts()) {
                    pkgName = PKG_DIALER;
                } else {
                    pkgName = PKG_CONTACTS;
                    clsName = "com.android.dialer.TwelveKeyDialer";
                    break;
                }
                clsName = getMainActivityClass(pkgName);
                break;
            case 33:
                pkgName = PKG_BROWSER;
                clsName = "com.vivo.browser.BrowserActivity";
                if ("vos".equals(os) && Version.floatValue() >= 3.0d) {
                    String settingPkg = Settings.System.getStringForUser(this.mContext.getContentResolver(), "bbk_screen_disable_wake_browser_setting", -2);
                    this.eSettingUserId = 0;
                    if (!"1".equals(settingPkg)) {
                        String[] pkgRes = settingPkg.split(";");
                        pkgName = pkgRes[0];
                        clsName = getMainActivityClass(pkgName);
                        if (pkgRes.length > 1) {
                            this.eSettingUserId = Integer.parseInt(pkgRes[1]);
                        }
                    }
                    VSlog.i(TAG, " " + this.eSettingUserId);
                    break;
                }
                break;
            case 34:
                pkgName = PKG_FACEBOOK;
                clsName = getMainActivityClass(PKG_FACEBOOK);
                break;
            case 36:
                pkgName = PKG_PAIR_SCRAWL;
                clsName = "com.vivo.scrawl.pair.MainActivity";
                break;
            case 43:
                pkgName = PKG_MOBILEQQ;
                clsName = getMainActivityClass(PKG_MOBILEQQ);
                break;
            case 50:
                pkgName = PKG_BACK_PIC;
                clsName = "com.vivo.lockscreen.play.ui.lockActicity.LockScreenActivity";
                break;
            case 51:
                if ("IN".equals(country) || "ID".equals(country) || "MY".equals(country) || "vos".equals(os)) {
                    pkgName = PKG_WHATSAPP;
                } else {
                    pkgName = "com.tencent.mm";
                }
                clsName = getMainActivityClass(pkgName);
                break;
            case Vendor2Config.PANEL_POWER_MODE /* 522 */:
                if ("vos".equals(os)) {
                    pkgName = PKG_NOTES_VOS;
                    clsName = getMainActivityClass(PKG_NOTES_VOS);
                    break;
                } else {
                    pkgName = PKG_NOTES_FOS;
                    clsName = getMainActivityClass(PKG_NOTES_FOS);
                    break;
                }
        }
        VSlog.i(TAG, "getComponentName clsName: " + clsName);
        if (clsName != null && !clsName.isEmpty()) {
            return new ComponentName(pkgName, clsName);
        }
        return null;
    }

    private String getPackageName(int keyCode) throws NoSuchMethodException, SecurityException {
        String os = getOsType();
        String version = getOsVersion();
        Float Version = Float.valueOf(Float.parseFloat(version));
        String country = SystemProperties.get("ro.product.customize.bbk");
        switch (keyCode) {
            case 21:
                break;
            case 29:
                break;
            case 31:
                if ("ID".equals(country) || "RU".equals(country) || !"2.1".equals(version) || !isPackageExist(PKG_GOOGLE_DIALER)) {
                    if (!isDialContacts()) {
                    }
                }
                break;
            case 33:
                if ("vos".equals(os) && Version.floatValue() >= 3.0d) {
                    String settingPkg = Settings.System.getStringForUser(this.mContext.getContentResolver(), "bbk_screen_disable_wake_browser_setting", -2);
                    this.eSettingUserId = 0;
                    if (!"1".equals(settingPkg)) {
                        String[] pkgRes = settingPkg.split(";");
                        String pkgName = pkgRes[0];
                        if (pkgRes.length > 1) {
                            this.eSettingUserId = Integer.parseInt(pkgRes[1]);
                            break;
                        }
                    }
                }
                break;
            case 34:
                break;
            case 36:
                break;
            case 43:
                break;
            case 50:
                break;
            case 51:
                if ("IN".equals(country) || "ID".equals(country) || "MY".equals(country) || "vos".equals(os)) {
                }
                break;
            case 502:
                break;
        }
        return PKG_BROWSER;
    }

    private String getMainActivityClass(String pkg) {
        String pkgName;
        int userID = ActivityManager.getCurrentUser();
        PackageManager pm = this.mContext.getPackageManager();
        Intent intent = new Intent("android.intent.action.MAIN");
        intent.addCategory("android.intent.category.LAUNCHER");
        List<ResolveInfo> resolveInfos = pm.queryIntentActivitiesAsUser(intent, 0, userID);
        for (ResolveInfo resolveInfo : resolveInfos) {
            if (resolveInfo.activityInfo != null && (pkgName = resolveInfo.activityInfo.packageName) != null && pkgName.equals(pkg)) {
                String clsName = resolveInfo.activityInfo.name;
                return clsName;
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isRunningForeground(String packageName) {
        ActivityManager am = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        try {
            ComponentName componentName = am.getRunningTasks(1).get(0).topActivity;
            if (componentName != null) {
                String currentPackageName = componentName.getPackageName();
                if (!TextUtils.isEmpty(currentPackageName) && currentPackageName.equals(packageName)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            VSlog.i(TAG, packageName + " is running foreground exception...");
            e.printStackTrace();
            return false;
        }
    }

    private void broadcastKeyguardDismiss() {
        Intent intent = new Intent(ACTION_SMART_WAKE_DISMISS);
        this.mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateScrawlStatus() {
        try {
            this.mPairScrawlWorkScreen = Settings.System.getIntForUser(this.mContext.getContentResolver(), SETTING_KEY_PAIR_SCRAWL, 0, -2);
            this.mBackPicWorkScreen = Settings.System.getIntForUser(this.mContext.getContentResolver(), SETTING_KEY_BACK_PIC, 0, -2);
            printf("init scrawl : " + this.mPairScrawlWorkScreen + ", mood : " + this.mBackPicWorkScreen);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void registerReceiver() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.SCREEN_OFF");
        intentFilter.addAction("android.intent.action.SCREEN_ON");
        this.mContext.registerReceiver(this.mReceiver, intentFilter, null, this.mHandler, 2);
        IntentFilter intentFilter2 = new IntentFilter();
        intentFilter2.addAction("android.intent.action.USER_PRESENT");
        this.mContext.registerReceiver(this.mUserPresentReceiver, intentFilter2, null, this.mHandler, 2);
        IntentFilter intentFilter3 = new IntentFilter();
        intentFilter3.addAction("android.intent.action.BOOT_COMPLETED");
        this.mContext.registerReceiver(this.mReceivers, intentFilter3, null, this.mHandler, 2);
    }

    private void startCustomGestureService() {
        Intent intent = new Intent(START_SERVICE_ACTION).setPackage("com.vivo.smartwakecustomgesture");
        this.mContext.startService(intent);
    }

    private void notifyProcessByDoubleTap() throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        try {
            if (this.mWakeUpByDoubleTap == null) {
                this.mWakeUpByDoubleTap = IVivoAdjustmentPolicy.class.getDeclaredMethod("wakeupByDoubleTap", new Class[0]);
            }
            if (this.mWakeUpByDoubleTap != null) {
                this.mWakeUpByDoubleTap.invoke(this.mVivoPolicy, new Object[0]);
            }
        } catch (Exception e) {
            e.printStackTrace();
            VLog.e(TAG, "notifyProcessByDoubleTap: ", e);
        }
    }

    public String getOsType() throws NoSuchMethodException, SecurityException {
        try {
            Method method = FtBuild.class.getDeclaredMethod("getOsName", new Class[0]);
            method.setAccessible(true);
            return (String) method.invoke(null, new Object[0]);
        } catch (Exception e) {
            VLog.e(TAG, "getOsName error:", e);
            return null;
        }
    }

    public String getOsVersion() throws NoSuchMethodException, SecurityException {
        try {
            Method method = FtBuild.class.getDeclaredMethod("getOsVersion", new Class[0]);
            method.setAccessible(true);
            return (String) method.invoke(null, new Object[0]);
        } catch (Exception e) {
            VLog.e(TAG, "getOsVersion error:", e);
            return null;
        }
    }

    private void sendDclickDataCollect(long delay) {
        this.mHandler.removeMessages(13);
        Message msg = this.mHandler.obtainMessage(13);
        this.mHandler.sendMessageDelayed(msg, delay);
    }

    private String getDoubleClickTimeStamp() throws IOException {
        String timestamp = new String("000");
        String str = new String();
        try {
            FileInputStream fin = new FileInputStream("/sys/touchscreen/gesture_time_stamp");
            while (true) {
                int b = fin.read();
                if (-1 == b) {
                    break;
                }
                str = str + Character.toString((char) b);
            }
            String[] strsplit = str.split(":|\n");
            for (int i = 0; i < strsplit.length - 1; i++) {
                if (strsplit[i].equals(mInputDeviceName)) {
                    timestamp = strsplit[i + 1];
                }
            }
            fin.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return timestamp;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void douleClickDataCollect() throws IOException {
        String triggert = getDoubleClickTimeStamp();
        LinkedHashMap<String, String> vcodeBuff = new LinkedHashMap<>();
        VLog.i(TAG, "trigger_t: " + triggert);
        String configFlag = getReceivedForceEnableConfigFlag();
        this.vcodeParams.put("uuid", UUID.randomUUID().toString());
        this.vcodeParams.put("trigger_t", triggert);
        this.vcodeParams.put("InPocket", Boolean.toString(this.mInPocket));
        if (configFlag == null) {
            this.vcodeParams.put("config_flag", "255");
        } else {
            this.vcodeParams.put("config_flag", configFlag);
        }
        vcodeBuff.putAll(this.vcodeParams);
        EventTransfer.getInstance().singleEvent(VtsVcdLabel.Module_Vcode_Vts, "K322|10036", System.currentTimeMillis(), 0L, vcodeBuff);
        this.vcodeParams.clear();
    }

    private String getReceivedForceEnableConfigFlag() {
        if (this.mVivoFactory == null) {
            this.mVivoFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
            if (this.mVivoFactory == null) {
                VSlog.i(TAG, "mvivoFactory is null");
                return null;
            }
        }
        try {
            String result = this.mVivoFactory.getTouchScreenManager().touchServiceInformationGet("receive_config");
            VSlog.i(TAG, "config receive flag = " + result);
            return result;
        } catch (Exception e) {
            VLog.e(TAG, "get config file flag error:", e);
            return null;
        }
    }

    private boolean updateDropEventflag() {
        if (this.mVivoFactory == null) {
            this.mVivoFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
            if (this.mVivoFactory == null) {
                VSlog.i(TAG, "mvivoFactory is null");
                return false;
            }
        }
        try {
            String result = this.mVivoFactory.getTouchScreenManager().touchServiceInformationGet("drop_event");
            if (result != null) {
                if (Integer.parseInt(result) > 0) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean NeedRejectDoubleClick(float acc_x, float acc_y, float acc_z) throws IOException {
        if (this.mCurKeyCode != 224) {
            return false;
        }
        new Point();
        Point trackWPoints = readPointsFromFile();
        this.vcodeParams.put("point_x", Integer.toString(trackWPoints.x));
        this.vcodeParams.put("point_y", Integer.toString(trackWPoints.y));
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startFWfileObserverWorking() {
        if (this.mFwListener != null) {
            this.mFwListener.stopWatching();
        }
        VSlog.i(TAG, "FWFileObserver register start ");
        File listFile = new File(VTS_ETC_FILE_PATH_CONFIG);
        if (!listFile.exists()) {
            VSlog.i(TAG, "need create FW file .");
            try {
                if (!listFile.createNewFile()) {
                    VSlog.e(TAG, "create FW file failed.");
                    return;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "create FW file failed.", e);
                return;
            }
        }
        this.mFwListener = new FWFileObserver(VTS_ETC_FILE_PATH_CONFIG);
        this.mFwListener.startWatching();
        VSlog.i(TAG, "FWFileObserver register end");
    }

    public class FWFileObserver extends FileObserver {
        public FWFileObserver(String path) {
            super(path, 1544);
            if (VivoSmartwakeKeyHandler.this.mFileChangeHandler == null) {
                VivoSmartwakeKeyHandler.this.mFileChangeHandler = VivoSmartwakeKeyHandler.this.mNewHandler;
            }
            VSlog.i(VivoSmartwakeKeyHandler.TAG, "FWFileObserver register ");
        }

        @Override // android.os.FileObserver
        public void onEvent(int event, String path) {
            VSlog.i(VivoSmartwakeKeyHandler.TAG, "FWFileObserver on Event " + event);
            switch (event) {
                case 8:
                    VivoSmartwakeKeyHandler.this.mFileChangeHandler.removeCallbacks(VivoSmartwakeKeyHandler.this.rewatchRunnable);
                    VivoSmartwakeKeyHandler.this.mFileChangeHandler.removeCallbacks(VivoSmartwakeKeyHandler.this.reloadRunnable);
                    VivoSmartwakeKeyHandler.this.mFileChangeHandler.post(VivoSmartwakeKeyHandler.this.reloadRunnable);
                    break;
                case 512:
                case 1024:
                    VivoSmartwakeKeyHandler.this.mFileChangeHandler.removeCallbacks(VivoSmartwakeKeyHandler.this.reloadRunnable);
                    VivoSmartwakeKeyHandler.this.mFileChangeHandler.removeCallbacks(VivoSmartwakeKeyHandler.this.rewatchRunnable);
                    VivoSmartwakeKeyHandler.this.mFileChangeHandler.postDelayed(VivoSmartwakeKeyHandler.this.rewatchRunnable, 100L);
                    break;
            }
        }

        @Override // android.os.FileObserver
        protected void finalize() {
            VSlog.e(VivoSmartwakeKeyHandler.TAG, "FWFileObserver finalize call");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getDclickParamsFromFile(String filePath) throws IOException {
        if (filePath == null) {
            return;
        }
        File file = new File(filePath);
        if (file.isDirectory()) {
            VSlog.d(TAG, filePath + " is directory");
            return;
        }
        try {
            InputStream is = new FileInputStream(file);
            InputStreamReader isr = new InputStreamReader(is);
            BufferedReader br = new BufferedReader(isr);
            int i = 0;
            while (true) {
                String line = br.readLine();
                if (line == null) {
                    break;
                }
                if (i == 0) {
                    this.mRatioX = Integer.valueOf(line).intValue();
                }
                if (i == 1) {
                    this.mRatioY = Integer.valueOf(line).intValue();
                }
                if (i == 2) {
                    this.maccXLevel = Float.parseFloat(line);
                }
                i++;
            }
            if (i > 0) {
                VSlog.d(TAG, "update reject config from xml file ");
            }
            VSlog.i(TAG, "ratio x = " + this.mRatioX + "ratio y = " + this.mRatioY + "acc_x_level = " + this.maccXLevel);
            if (this.mRatioX != 0 && this.mRatioY != 0 && this.maccXLevel != 0.0f) {
                if (getWakeupSwitchSettings() == 1) {
                    VSlog.i(TAG, "need register sensor");
                    mDisableRejectFromXml = 0;
                    return;
                }
                return;
            }
            VSlog.i(TAG, "need disable reject policy from xml");
            mDisableRejectFromXml = 1;
        } catch (FileNotFoundException e) {
            VSlog.d(TAG, filePath + " doesn't found!");
        } catch (IOException e2) {
            VSlog.d(TAG, filePath + " read exception, " + e2.getMessage());
        } catch (NumberFormatException e3) {
            VSlog.d(TAG, filePath + " xml format err!");
        } catch (Exception e4) {
            VSlog.d(TAG, filePath + " has other exception!");
        }
    }

    private int getWakeupSwitchSettings() {
        try {
            int TempSetting = Settings.System.getIntForUser(this.mContext.getContentResolver(), "bbk_smart_wakeup", 0, -2);
            if (TempSetting != 1) {
                if (!this.DropEventFlag) {
                    return 0;
                }
            }
            return 1;
        } catch (Exception e) {
            VSlog.e(TAG, "error :" + e.toString());
            return 0;
        }
    }

    private Point readPointsFromFile() throws IOException {
        int value;
        VLog.d(TAG, "Animation readPointsFromFile");
        Point trackWPoint = new Point();
        try {
            FileInputStream fin = new FileInputStream(GESTURE_POINT_PATH);
            int length = fin.available();
            byte[] buffer = new byte[length];
            int count = fin.read(buffer);
            if (count > 0) {
                String sourceString = new String(buffer, "UTF-8");
                String[] arrayStrings = sourceString.split(" ");
                int x = 0;
                int y = 0;
                for (int i = 0; i != arrayStrings.length && i < 2 && (value = Integer.valueOf(arrayStrings[i]).intValue()) != 65535; i++) {
                    if (i % 2 == 0) {
                        x = Integer.valueOf(value).intValue();
                    } else {
                        y = Integer.valueOf(value).intValue();
                    }
                }
                VLog.i(TAG, "read dclick x:" + x + " y:" + y);
                trackWPoint.x = x;
                trackWPoint.y = y;
            }
            fin.close();
        } catch (Exception e) {
            VSlog.e(TAG, "error :" + e.toString());
        }
        return trackWPoint;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void RegisterPocketListener() {
        if (this.mSceneRecognizeManager == null) {
            VLog.e(TAG, "mSceneRecognizeManager is null");
            return;
        }
        VLog.e(TAG, "mSceneRecognizeManager is not null");
        SceneParams paras = new SceneParams(4, 2, 0);
        float[] values = {1.234f, 3.456f, 78.89f};
        paras.setParams(values);
        if (this.mSceneRecognizeManager != null && !this.isPocketListenerRegister) {
            boolean isSuccessRegister = this.mSceneRecognizeManager.registerSceneListener(this.mSceneListener, paras, false);
            this.isPocketListenerRegister = isSuccessRegister;
        }
    }
}
