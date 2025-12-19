package com.android.server.policy.key;

import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Handler;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.UserManager;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.IWindowManager;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import com.android.internal.policy.IKeyguardDismissCallback;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.android.server.policy.IVivoAdjustmentPolicy;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.policy.WindowManagerPolicy;
import com.vivo.common.utils.VLog;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.capacitykey.CapacityKeyService;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import vivo.app.VivoFrameworkFactory;

/* loaded from: classes.dex */
public class VivoGamepadKeyHandler extends AVivoInterceptKeyCallback {
    private static final String GAME_CENTER = "com.vivo.game";
    private static final String GAME_SPACE = "com.vivo.gamespace";
    private static final boolean IS_SUPPORT_LRA;
    private static final String SUPPORT_DEEPPRESS = "persist.vivo.support.deeppress";
    private static boolean SUPPORT_DEEP_PRESS = false;
    private static final String TAG = "VivoGamepadKeyHandler";
    private static final String VFORCE_GET_FORCEDATA_PATH = "/sys/vforce/get_forcedata";
    private Context mContext;
    private GameStatusObserver mGameStatusObserver;
    private PowerManager.WakeLock mGamepadKeyLock;
    private boolean mIsFbeProject;
    private boolean mIsSupportCamera;
    private int mPointerCount;
    private PowerManager mPowerManager;
    private UserManager mUserManager;
    private Vibrator mVibrator;
    private IVivoAdjustmentPolicy mVivoPolicy;
    private IWindowManager mWindowManager;
    private WindowManagerPolicy.WindowManagerFuncs mWindowManagerFuncs;
    private static int GAME_ZONE_TRIGGER_THREHOLD = 500;
    private static int GAME_ZONE_TRIGGER_PRESS_THREHOLD = 200;
    private static int CAMERA_TRIGGER_INTERVAL = 1000;
    private boolean mGamepadLeftDown = false;
    private boolean mGamepadRightDown = false;
    private long mGamepadLeftDownTime = 0;
    private long mGamepadRightDownTime = 0;
    private long mLastTriggerCameraTime = 0;
    private boolean mIsGameMode = false;
    private boolean mIsStartCamera = false;
    private Handler mHandler = new Handler();
    private Runnable mStartGameZoneRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoGamepadKeyHandler.1
        @Override // java.lang.Runnable
        public void run() {
            VivoGamepadKeyHandler.this.startGameZone();
        }
    };
    private Runnable mStartCameraRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoGamepadKeyHandler.3
        @Override // java.lang.Runnable
        public void run() {
            long now = SystemClock.uptimeMillis();
            if (now - VivoGamepadKeyHandler.this.mLastTriggerCameraTime < VivoGamepadKeyHandler.CAMERA_TRIGGER_INTERVAL) {
                VLog.d(VivoGamepadKeyHandler.TAG, "prevent a short continuous trigger, drop it.");
                return;
            }
            VivoGamepadKeyHandler.this.mLastTriggerCameraTime = now;
            boolean userKeyUnlocked = VivoGamepadKeyHandler.this.mUserManager.isUserUnlocked();
            VLog.d(VivoGamepadKeyHandler.TAG, "start camera. mIstFbeProject = " + VivoGamepadKeyHandler.this.mIsFbeProject + " userKeyUnlocked = " + userKeyUnlocked);
            if (VivoGamepadKeyHandler.this.mIsFbeProject && !userKeyUnlocked) {
                try {
                    PowerManager.WakeLock wakeLock = VivoGamepadKeyHandler.this.mPowerManager.newWakeLock(268435466, "GamepadKey");
                    wakeLock.acquire(VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    VivoGamepadKeyHandler.this.mWindowManager.dismissKeyguard((IKeyguardDismissCallback) null, (CharSequence) null);
                    return;
                } catch (RemoteException e) {
                    VLog.d(VivoGamepadKeyHandler.TAG, "Fbe project an unlocked, dismiss keyguard cause exception: " + e);
                    return;
                }
            }
            VivoGamepadKeyHandler.this.mGamepadKeyLock.acquire(VivoNetEvolve.RETRY_INTERVAL_UNIT);
            try {
                VivoGamepadKeyHandler.this.performHapticFeedback();
                Intent intent = VivoGamepadKeyHandler.this.getCameraIntent(VivoGamepadKeyHandler.this.isKeyguardSecureLocked());
                VivoGamepadKeyHandler.this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
            } catch (Exception e2) {
                VLog.e(VivoGamepadKeyHandler.TAG, "start camera activity cause exception:" + e2);
            }
        }
    };

    static {
        IS_SUPPORT_LRA = SystemProperties.getInt(Vivo4DGameVibratorService.PROP_DEVICE_SUPPORT_GAME_EFFECT, 0) == 1;
    }

    public VivoGamepadKeyHandler(Context context, IVivoAdjustmentPolicy vivoPolicy, IWindowManager windowManager, WindowManagerPolicy.WindowManagerFuncs windowManagerFuncs) throws IOException {
        int newProp;
        boolean z;
        this.mIsSupportCamera = false;
        this.mIsFbeProject = false;
        int IsSupport = CapacityIsSupport();
        if (IsSupport <= 0) {
            newProp = 0;
        } else {
            newProp = 1;
        }
        int oldProp = SystemProperties.getInt(SUPPORT_DEEPPRESS, 0);
        VLog.d(TAG, "old properties:" + oldProp + " new properties:" + newProp);
        SystemProperties.set(SUPPORT_DEEPPRESS, (newProp > 0 || oldProp > 0) ? "1" : "0");
        VLog.d(TAG, "write sys properties:" + SystemProperties.getInt(SUPPORT_DEEPPRESS, 0));
        if (SystemProperties.getInt(SUPPORT_DEEPPRESS, 0) != 1) {
            z = false;
        } else {
            z = true;
        }
        SUPPORT_DEEP_PRESS = z;
        this.mContext = context;
        this.mPowerManager = (PowerManager) context.getSystemService("power");
        this.mGamepadKeyLock = this.mPowerManager.newWakeLock(1, "VivoGamepadKeyHandler.mGamepadKeyLock");
        this.mGamepadKeyLock.setReferenceCounted(true);
        this.mWindowManager = windowManager;
        this.mVivoPolicy = vivoPolicy;
        this.mWindowManagerFuncs = windowManagerFuncs;
        this.mIsSupportCamera = SystemProperties.getInt("ro.vivo.camera.pressgamekey", 0) == 1;
        this.mIsFbeProject = "file".equals(SystemProperties.get("ro.crypto.type", "unknow"));
        this.mUserManager = (UserManager) this.mContext.getSystemService("user");
        this.mVibrator = (Vibrator) this.mContext.getSystemService(Vibrator.class);
        if (SUPPORT_DEEP_PRESS) {
            this.mWindowManagerFuncs.registerPointerEventListener(new WindowManagerPolicyConstants.PointerEventListener() { // from class: com.android.server.policy.key.VivoGamepadKeyHandler.2
                public void onPointerEvent(MotionEvent motionEvent) {
                    VivoGamepadKeyHandler.this.mPointerCount = motionEvent.getPointerCount();
                }
            }, 0);
        }
        if (this.mIsSupportCamera) {
            this.mGameStatusObserver = new GameStatusObserver(this.mHandler);
            this.mGameStatusObserver.register(this.mContext.getContentResolver());
            this.mGameStatusObserver.onChange(false);
        }
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public boolean onCheckForward(int keyCode, KeyEvent event) {
        if (this.mIsScreenOn && this.mKeyInterceptionInfo != null && this.mKeyInterceptionInfo.receiveGamepadKey) {
            if (this.mState == 1) {
                VLog.d(TAG, "window: " + this.mKeyInterceptionInfo + " need to receive gamepad key.");
            }
            return true;
        }
        if (this.mKeyInterceptionInfo != null && "com.android.camera".equals(this.mKeyInterceptionInfo.mOwningPackage) && this.mKeyInterceptionInfo.mLayoutTitle.contains("com.android.camera.CameraActivity") && this.mIsScreenOn && this.mState == 1) {
            VLog.d(TAG, "in camera, drop the event.");
            return true;
        }
        return false;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) {
        switch (this.mState) {
            case 0:
                VivoFrameworkFactory.getFrameworkFactoryImpl().getCapacityKeyManager().transCapacityInfo(String.valueOf(keyCode));
                return -1;
            case 1:
                boolean isScreenLocked = isScreenLocked();
                if (event.getRepeatCount() == 0) {
                    this.mGamepadKeyLock.acquire(GAME_ZONE_TRIGGER_PRESS_THREHOLD);
                }
                if (VivoPolicyConstant.KEYCODE_GAME_PAD_LEFT == keyCode) {
                    if (event.getRepeatCount() == 0) {
                        this.mGamepadLeftDown = true;
                        this.mGamepadLeftDownTime = event.getDownTime();
                        if (this.mIsSupportCamera && (!this.mIsScreenOn || isScreenLocked)) {
                            triggerCamera();
                        } else {
                            triggerGameZone();
                        }
                    }
                } else if (VivoPolicyConstant.KEYCODE_GAME_PAD_RIGHT == keyCode && event.getRepeatCount() == 0) {
                    this.mGamepadRightDown = true;
                    this.mGamepadRightDownTime = event.getDownTime();
                    if (this.mIsSupportCamera && (!this.mIsScreenOn || isScreenLocked)) {
                        triggerCamera();
                    } else {
                        triggerGameZone();
                    }
                }
                return -1;
            default:
                return -1;
        }
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) {
        switch (this.mState) {
            case 1:
                if (this.mGamepadKeyLock.isHeld()) {
                    this.mGamepadKeyLock.release();
                }
                if (VivoPolicyConstant.KEYCODE_GAME_PAD_LEFT == keyCode) {
                    this.mGamepadLeftDown = false;
                    this.mHandler.removeCallbacks(this.mStartGameZoneRunnable);
                    this.mHandler.removeCallbacks(this.mStartCameraRunnable);
                } else if (VivoPolicyConstant.KEYCODE_GAME_PAD_RIGHT == keyCode) {
                    this.mGamepadRightDown = false;
                    this.mHandler.removeCallbacks(this.mStartGameZoneRunnable);
                    this.mHandler.removeCallbacks(this.mStartCameraRunnable);
                }
            case 0:
            default:
                return -1;
        }
    }

    private void triggerGameZone() {
        VLog.d(TAG, "triggerGameZone mGamepadLeftDown = " + this.mGamepadLeftDown + " mGamepadRightDown = " + this.mGamepadRightDown + " mIsGameMode = " + this.mIsGameMode);
        long now = SystemClock.uptimeMillis();
        if (!this.mIsGameMode && this.mGamepadLeftDown && this.mGamepadRightDown && now - this.mGamepadLeftDownTime <= GAME_ZONE_TRIGGER_THREHOLD && now - this.mGamepadRightDownTime <= GAME_ZONE_TRIGGER_THREHOLD) {
            if (this.mKeyInterceptionInfo != null && this.mKeyInterceptionInfo.mLayoutTitle.contains("com.ndt.sidekey.hwtest.core.HwTestActivity")) {
                VLog.d(TAG, "triggerGameZone skip HwTestActivity");
            } else {
                this.mHandler.postDelayed(this.mStartGameZoneRunnable, GAME_ZONE_TRIGGER_PRESS_THREHOLD);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startGameZone() {
        if (SUPPORT_DEEP_PRESS && (!inLauncher() || this.mPointerCount != 2)) {
            VLog.d(TAG, "KeyInterceptionInfo: " + this.mKeyInterceptionInfo + " current pointer count = " + this.mPointerCount);
            return;
        }
        if (isGameCenterOrGameSpaceExisted("com.vivo.game")) {
            startGameZoneForPackage("com.vivo.game");
        } else if (isGameCenterOrGameSpaceExisted(GAME_SPACE)) {
            startGameZoneForPackage(GAME_SPACE);
        } else {
            VLog.d(TAG, "If nothing exists, do nothing");
        }
    }

    private void startGameZoneForPackage(String packageName) {
        Intent intent = new Intent(VivoAIKeyShortPress.ACTION);
        intent.setPackage(packageName);
        intent.putExtra("keyEvent", SUPPORT_DEEP_PRESS ? "double_finger_press" : "touch_key_up");
        VivoFrameworkFactory.getFrameworkFactoryImpl().getCapacityKeyManager().transCapacityInfo(CapacityKeyService.PRESS_TRIGGER_GAMEZONE);
        try {
            this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
            VLog.d(TAG, "start game zone for package: " + packageName);
        } catch (Exception e) {
            VLog.d(TAG, "start game zone for package " + packageName + " cause exception: " + e);
        }
    }

    private boolean isGameCenterOrGameSpaceExisted(String packageName) throws PackageManager.NameNotFoundException {
        PackageManager packageManager = this.mContext.getPackageManager();
        ApplicationInfo appInfo = null;
        try {
            appInfo = packageManager.getApplicationInfo(packageName, 128);
        } catch (Exception e) {
            VLog.d(TAG, "start game zone cause exception: " + e);
        }
        if (appInfo == null || !GAME_SPACE.equals(appInfo.packageName) || appInfo.metaData == null) {
            return appInfo != null;
        }
        int value = appInfo.metaData.getInt("SUPPORT_SPACE_DP", 0);
        if (value != 1) {
            VLog.d(TAG, "Old gamespace version does not start");
            return false;
        }
        return true;
    }

    class GameStatusObserver extends ContentObserver {
        private final Uri mGameStatusUri;
        private final Uri mIsStartCameraUri;

        public GameStatusObserver(Handler handler) {
            super(handler);
            this.mGameStatusUri = Settings.System.getUriFor("is_game_mode");
            this.mIsStartCameraUri = Settings.System.getUriFor("cam_press_gameKey_open_when_screen_off");
        }

        public void register(ContentResolver contentObserver) {
            contentObserver.registerContentObserver(this.mGameStatusUri, false, this, -1);
            contentObserver.registerContentObserver(this.mIsStartCameraUri, false, this, -1);
        }

        public void unregister(ContentResolver contentResolver) {
            contentResolver.unregisterContentObserver(this);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            try {
                VivoGamepadKeyHandler.this.mIsGameMode = "1".equals(Settings.System.getStringForUser(VivoGamepadKeyHandler.this.mContext.getContentResolver(), "is_game_mode", -2));
                VivoGamepadKeyHandler.this.mIsStartCamera = Settings.System.getInt(VivoGamepadKeyHandler.this.mContext.getContentResolver(), "cam_press_gameKey_open_when_screen_off", 0) == 1;
            } catch (Exception e) {
                VLog.d(VivoGamepadKeyHandler.TAG, "read game status cause exception: " + e);
            }
        }
    }

    private void triggerCamera() {
        VLog.d(TAG, "triggerCamera mGamepadLeftDown = " + this.mGamepadLeftDown + " mGamepadRightDown = " + this.mGamepadRightDown + " mIsStartCamera = " + this.mIsStartCamera);
        long now = SystemClock.uptimeMillis();
        if (this.mIsStartCamera && this.mGamepadLeftDown && this.mGamepadRightDown && now - this.mGamepadLeftDownTime <= GAME_ZONE_TRIGGER_THREHOLD && now - this.mGamepadRightDownTime <= GAME_ZONE_TRIGGER_THREHOLD) {
            this.mHandler.postDelayed(this.mStartCameraRunnable, GAME_ZONE_TRIGGER_PRESS_THREHOLD);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Intent getCameraIntent(boolean isSecureLocked) {
        Intent intent = new Intent();
        if (isSecureLocked) {
            intent.addFlags(270647296);
            intent.setAction(VivoCameraKeyHandler.ACTION_START_CAMERA_SECURE);
            intent.putExtra("presskey_open_application", 0);
        } else {
            intent.setAction("android.intent.action.MAIN");
            intent.addFlags(807419904);
            intent.addCategory("android.intent.category.LAUNCHER");
            intent.setComponent(new ComponentName("com.android.camera", "com.android.camera.CameraActivity"));
            intent.putExtra("presskey_open_application", 1);
        }
        intent.putExtra("SlideToCamera", "wakeup");
        return intent;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isKeyguardSecureLocked() {
        KeyguardManager mKeyguardManager = (KeyguardManager) this.mContext.getSystemService("keyguard");
        if (mKeyguardManager.isKeyguardSecure() && mKeyguardManager.isKeyguardLocked()) {
            return true;
        }
        return false;
    }

    private boolean isScreenLocked() {
        KeyguardManager mKeyguardManager = (KeyguardManager) this.mContext.getSystemService("keyguard");
        if (mKeyguardManager.isKeyguardLocked()) {
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performHapticFeedback() throws NoSuchMethodException, SecurityException {
        AudioManager mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
        if (mAudioManager.getRingerMode() == 0) {
            VLog.d(TAG, "in silent mode.");
            return;
        }
        if (IS_SUPPORT_LRA) {
            Class clazz = this.mVibrator.getClass();
            try {
                Method method = clazz.getDeclaredMethod("vibratorPro", Integer.TYPE, Long.TYPE, Integer.TYPE);
                if (method != null) {
                    ((Long) method.invoke(this.mVibrator, 0, -1, -1)).longValue();
                    return;
                }
                return;
            } catch (Exception e) {
                VLog.e(TAG, "vibrate cause exception:", e);
                return;
            }
        }
        this.mVivoPolicy.performHapticFeedback(0, true, true);
    }

    private boolean inLauncher() {
        if (this.mKeyInterceptionInfo != null) {
            if (!"com.bbk.launcher2".equals(this.mKeyInterceptionInfo.mOwningPackage) || !this.mKeyInterceptionInfo.mLayoutTitle.contains("com.bbk.launcher2.Launcher")) {
                if ("com.android.launcher3".equals(this.mKeyInterceptionInfo.mOwningPackage) && this.mKeyInterceptionInfo.mLayoutTitle.contains("com.android.launcher3.Launcher")) {
                    return true;
                }
                return false;
            }
            return true;
        }
        return false;
    }

    private int CapacityIsSupport() throws IOException {
        int length;
        try {
            FileInputStream fin = new FileInputStream(VFORCE_GET_FORCEDATA_PATH);
            length = fin.available();
            fin.close();
        } catch (Exception e) {
            length = 0;
            VLog.e(TAG, "not spport Capacity", e);
        }
        VLog.d(TAG, "CapacityIsSupport " + length);
        return length;
    }
}
