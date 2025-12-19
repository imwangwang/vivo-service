package com.android.server.policy.motion;

import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.database.ContentObserver;
import android.database.SQLException;
import android.hardware.display.DisplayManager;
import android.hardware.display.DisplayManagerGlobal;
import android.net.Uri;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.DisplayMetrics;
import android.util.FtDeviceInfo;
import android.view.Display;
import android.view.DisplayInfo;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.WindowManagerPolicyConstants;
import com.android.server.LocalServices;
import com.android.server.UiThread;
import com.android.server.input.InputManagerInternal;
import com.android.server.policy.IVivoAdjustmentPolicy;
import com.android.server.policy.VivoPolicyUtil;
import com.android.server.policy.VivoWMPHook;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowManagerInternal;
import com.android.server.wm.WindowManagerService;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.smartmultiwindow.IVivoSmartMultiWindowHelper;
import com.vivo.smartmultiwindow.VivoSplitRequest;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/* loaded from: classes.dex */
public class ThreeFingerGesture implements WindowManagerPolicyConstants.PointerEventListener {
    public static final String ACTION_INTENT = "action_intent";
    public static final String ACTION_SMART_SHOT = "vivo.action.ACTION_FLOAT_MAIN_WINDOW";
    private static final int CHECK_INTERVAL_DELAY;
    private static final boolean DEBUG;
    private static final int DELAY_TIME = 100;
    private static final String DISABLE_SCREEN_CAPTURE_ON = "disable_screen_capture_on";
    private static int FINGER_DISTANCE_MAX_THRESHOLD = 0;
    private static int FINGER_DISTANCE_MAX_THRESHOLD_Y_LANDSCAPE = 0;
    private static int FINGER_DISTANCE_MIN_THRESHOLD = 0;
    private static int FINGER_ROTATION_THRESHOLD = 0;
    public static final boolean FOLDABLE_DEVICE_SUPPORT;
    private static final boolean IS_NEW_GESTURE_PRODUCT;
    public static boolean IS_VOS = false;
    private static final int MAX_TOUCHPOINTS = 3;
    public static final String SEND_PACKAGE_NAME_INTENT = "send_package_name_intent";
    public static final String SMART_SHOT_PKG_NAME = "com.vivo.smartshot";
    private static final String TAG = "ThreeFingerGesture";
    private static final int THREEPOINTER_TREND;
    private final boolean isLessThanRom13_5_domestic;
    private AccessibilityServicesObserver mAccessibilityServicesObserver;
    private String mComponentEnableAccessibility;
    private Context mContext;
    private float mCurrentDensity;
    private int mCurrentHeight;
    private int mCurrentWidth;
    private IBinder mDefaultPointerDispatcherToken;
    private final DisplayManager.DisplayListener mDisplayListener;
    private GameModeSettingObserver mGameModeSettingObserver;
    private boolean mIsSupportSmartMultiWindow;
    private boolean mIsSupportSmartShot;
    private MiniScreenStatusObserver mMiniScreenStatusObserver;
    private Runnable mResetThreeFingerGestureRunnable;
    private IBinder mSecondPointerDispatcherToken;
    private Runnable mShotResetRunnable;
    private ShotSettingsObserver mShotSettingsObserver;
    private boolean mSmartShotPending;
    private boolean mSmartShotTrigger;
    private int mTouchSlop;
    public IVivoAdjustmentPolicy mVivoPolicy;
    private VivoWMPHook mWMPHook;
    private boolean mThreePointerReady = false;
    private boolean mStartRecord = false;
    private int mPointerTrend = 0;
    private boolean mIsFilterEnable = false;
    private boolean mIsThreePointerEnable = false;
    private boolean mIsMiniScreen = false;
    private boolean mRegister = false;
    private boolean mFingerTooFar = false;
    private boolean mIsThreeFingerChangeDisplayEnabled = false;
    private boolean mDisableDuringGame = false;
    private boolean mTalkBackEnable = false;
    private boolean mTouchExplorationEnable = false;
    private int[] mFingerStartXs = new int[3];
    private int[] mFingerStartYs = new int[3];
    private int[] mFingerEndXs = new int[3];
    private int[] mFingerEndYs = new int[3];
    private int[] mDeltaXs = new int[3];
    private int[] mDeltaYs = new int[3];
    private ArrayMap<Integer, Integer> mFingerDownYs = new ArrayMap<>();
    private final int[] mSmartShotFingerEndXs = new int[3];
    private final int[] mSmartShotFingerEndYs = new int[3];
    private Handler mHandler = UiThread.getHandler();
    private IVivoSmartMultiWindowHelper mIVivoSmartMultiWindowHelper = null;
    private final SmartShotRunnable mSmartShotRunnable = new SmartShotRunnable();
    private DisplayManager mDisplayManager = null;

    static {
        DEBUG = SystemProperties.getInt("persist.vivo.shot.debug", 0) == 1;
        THREEPOINTER_TREND = SystemProperties.getInt("persist.vivo.shot.trend", 200);
        CHECK_INTERVAL_DELAY = SystemProperties.getInt("persist.vivo.shot.delay", 500);
        IS_NEW_GESTURE_PRODUCT = SystemProperties.getBoolean("persist.vivo.new_three_finger_gesture", true);
        FINGER_DISTANCE_MAX_THRESHOLD = 1080;
        FINGER_DISTANCE_MAX_THRESHOLD_Y_LANDSCAPE = 150;
        FINGER_DISTANCE_MIN_THRESHOLD = 200;
        FINGER_ROTATION_THRESHOLD = 20;
        FOLDABLE_DEVICE_SUPPORT = "foldable".equals(FtDeviceInfo.getDeviceType());
        IS_VOS = FtBuild.getOsName().equals("vos");
    }

    public ThreeFingerGesture(Context context, VivoWMPHook vivoWMPHook, IVivoAdjustmentPolicy vivoPolicy) {
        boolean z = false;
        if (!FtBuild.isOverSeas() && FtBuild.getRomVersion() < 13.5d) {
            z = true;
        }
        this.isLessThanRom13_5_domestic = z;
        this.mShotResetRunnable = new Runnable() { // from class: com.android.server.policy.motion.ThreeFingerGesture.1
            @Override // java.lang.Runnable
            public void run() {
                ThreeFingerGesture.this.log("reset screenshot state!");
                ThreeFingerGesture.this.mThreePointerReady = false;
            }
        };
        this.mDisplayListener = new DisplayManager.DisplayListener() { // from class: com.android.server.policy.motion.ThreeFingerGesture.2
            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayChanged(int displayId) {
                if (displayId == 0) {
                    int newWidth = ThreeFingerGesture.this.mContext.getResources().getDisplayMetrics().widthPixels;
                    int newHeight = ThreeFingerGesture.this.mContext.getResources().getDisplayMetrics().heightPixels;
                    float newdensity = ThreeFingerGesture.this.mContext.getResources().getDisplayMetrics().density;
                    if ((ThreeFingerGesture.FINGER_DISTANCE_MAX_THRESHOLD == ThreeFingerGesture.this.mCurrentWidth || ThreeFingerGesture.FINGER_DISTANCE_MAX_THRESHOLD == ThreeFingerGesture.this.mCurrentHeight) && newdensity != ThreeFingerGesture.this.mCurrentDensity) {
                        ThreeFingerGesture.this.mCurrentWidth = newWidth;
                        ThreeFingerGesture.this.mCurrentHeight = newHeight;
                        ThreeFingerGesture.this.mCurrentDensity = newdensity;
                        ThreeFingerGesture.FINGER_DISTANCE_MAX_THRESHOLD = Math.min(newWidth, newHeight);
                        ThreeFingerGesture.this.log("Resolution is changed" + ThreeFingerGesture.FINGER_DISTANCE_MAX_THRESHOLD);
                    }
                }
            }

            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayRemoved(int displayId) {
            }

            @Override // android.hardware.display.DisplayManager.DisplayListener
            public void onDisplayAdded(int displayId) {
            }
        };
        this.mResetThreeFingerGestureRunnable = new Runnable() { // from class: com.android.server.policy.motion.ThreeFingerGesture.3
            @Override // java.lang.Runnable
            public void run() {
                ThreeFingerGesture.this.log("reset three finger gesture");
                ThreeFingerGesture.this.mThreePointerReady = false;
                ThreeFingerGesture.this.mHandler.removeCallbacks(ThreeFingerGesture.this.mSmartShotRunnable);
            }
        };
        this.mContext = context;
        this.mWMPHook = vivoWMPHook;
        this.mVivoPolicy = vivoPolicy;
    }

    public void systemReady() {
        this.mCurrentWidth = this.mContext.getResources().getDisplayMetrics().widthPixels;
        this.mCurrentHeight = this.mContext.getResources().getDisplayMetrics().heightPixels;
        this.mCurrentDensity = this.mContext.getResources().getDisplayMetrics().density;
        FINGER_DISTANCE_MAX_THRESHOLD = SystemProperties.getInt("persist.vivo.finger.threshold", Math.min(this.mCurrentWidth, this.mCurrentHeight));
        DisplayMetrics displayMetrics = this.mContext.getResources().getDisplayMetrics();
        FINGER_DISTANCE_MAX_THRESHOLD_Y_LANDSCAPE = SystemProperties.getInt("persist.vivo.finger.ythreshold", (int) (displayMetrics.density * 250.0f));
        FINGER_ROTATION_THRESHOLD = SystemProperties.getInt("persist.vivo.finger.rotation", 0);
        log("FINGER_DISTANCE_MAX_THRESHOLD_Y_LANDSCAPE = " + FINGER_DISTANCE_MAX_THRESHOLD_Y_LANDSCAPE);
        this.mIsSupportSmartMultiWindow = isSupportSmartMultiWindow(this.mContext);
        this.mIVivoSmartMultiWindowHelper = IVivoSmartMultiWindowHelper.getInstance(this.mContext);
        log("is support smart multi window:" + this.mIsSupportSmartMultiWindow);
        this.mTouchSlop = ViewConfiguration.get(this.mContext).getScaledTouchSlop();
        this.mIsSupportSmartShot = isSupportSmartShot();
        log("is support smart shot:" + this.mIsSupportSmartShot);
        registerDisplayListener();
    }

    public void register() {
        if (this.mRegister) {
            return;
        }
        try {
            registerShotSettingObserver();
            WindowManagerService wms = ServiceManager.getService("window");
            wms.registerPointerEventListener(this, 0);
            this.mDefaultPointerDispatcherToken = ((WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class)).getPointerEventDispatcherToken(0);
            this.mRegister = true;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void unRegister() {
        if (!this.mRegister) {
            return;
        }
        this.mRegister = false;
        unregisterShotSettingObserver();
    }

    private void registerShotSettingObserver() {
        if (this.mShotSettingsObserver != null) {
            return;
        }
        ContentResolver resolver = this.mContext.getContentResolver();
        try {
            boolean z = true;
            if (Settings.System.getIntForUser(this.mContext.getContentResolver(), "smartkey_shot_switch", 1, -2) != 1) {
                z = false;
            }
            this.mIsThreePointerEnable = z;
            log("registerShotSettingObserver threePointerEnable = " + this.mIsThreePointerEnable);
            this.mShotSettingsObserver = new ShotSettingsObserver(this.mHandler);
            resolver.registerContentObserver(Settings.System.getUriFor("smartkey_shot_switch"), false, this.mShotSettingsObserver, -1);
            readGameModeSettings();
            this.mGameModeSettingObserver = new GameModeSettingObserver(this.mHandler);
            this.mGameModeSettingObserver.register(resolver);
            readMiniScreenStatus();
            this.mMiniScreenStatusObserver = new MiniScreenStatusObserver(this.mHandler);
            this.mMiniScreenStatusObserver.register(resolver);
            readAccessibilityServicesStatus();
            this.mAccessibilityServicesObserver = new AccessibilityServicesObserver(this.mHandler);
            this.mAccessibilityServicesObserver.register(resolver);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void unregisterShotSettingObserver() {
        if (this.mShotSettingsObserver == null) {
            return;
        }
        WindowManagerService wms = (WindowManagerService) this.mContext.getSystemService("window");
        wms.unregisterPointerEventListener(this, 0);
        ContentResolver resolver = this.mContext.getContentResolver();
        resolver.unregisterContentObserver(this.mShotSettingsObserver);
        this.mGameModeSettingObserver.unRegister(resolver);
        this.mMiniScreenStatusObserver.unregister(resolver);
        this.mShotSettingsObserver = null;
    }

    private void registerDisplayListener() {
        try {
            if (this.mDisplayManager == null) {
                this.mDisplayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
            }
            this.mDisplayManager.registerDisplayListener(this.mDisplayListener, this.mHandler);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void onInputEventNotify(MotionEvent event) {
        int pointerCount = event.getPointerCount();
        if (DEBUG) {
            log("processEvent4ThreePointer : action =" + MotionEvent.actionToString(event.getAction()) + " ,pointercount = " + event.getPointerCount());
        }
        switch (event.getAction() & 255) {
            case 0:
                if (DEBUG) {
                    log("processDown : " + event);
                }
                this.mThreePointerReady = true;
                this.mStartRecord = false;
                this.mSmartShotPending = false;
                this.mSmartShotTrigger = false;
                this.mHandler.removeCallbacks(this.mShotResetRunnable);
                this.mHandler.postDelayed(this.mShotResetRunnable, CHECK_INTERVAL_DELAY);
                this.mFingerDownYs.clear();
                this.mFingerDownYs.put(Integer.valueOf(event.getPointerId(event.getActionIndex())), Integer.valueOf((int) event.getY(event.getActionIndex())));
                break;
            case 1:
                if (DEBUG) {
                    log("processUp : " + event);
                }
                this.mThreePointerReady = false;
                this.mHandler.removeCallbacks(this.mShotResetRunnable);
                if (this.mIsThreePointerEnable && !this.mDisableDuringGame) {
                    updateInputFilter(false);
                }
                this.mFingerDownYs.clear();
                break;
            case 2:
                if (this.mThreePointerReady && pointerCount == 3) {
                    int i = 0;
                    while (true) {
                        if (i < pointerCount && i < 3) {
                            int locY = (int) event.getY(i);
                            int threshold = SystemProperties.getInt("persist.vivo.shot.threshold", 10);
                            if (DEBUG) {
                                log("break check because fling dis : " + (locY - this.mFingerStartYs[i]));
                            }
                            if (this.mFingerStartYs[i] - locY > threshold) {
                                this.mStartRecord = true;
                                this.mPointerTrend = -1;
                            } else if (locY - this.mFingerStartYs[i] <= threshold) {
                                i++;
                            } else {
                                this.mStartRecord = true;
                                this.mPointerTrend = 1;
                            }
                        }
                    }
                    if (this.mStartRecord && !this.mSmartShotPending && !this.mSmartShotTrigger && !this.mFingerTooFar) {
                        boolean slideUp = this.mPointerTrend == -1;
                        boolean takeScreenShot = IS_NEW_GESTURE_PRODUCT ^ slideUp;
                        if (takeScreenShot) {
                            boolean tmpY = true;
                            int[] tempFingerEndY = new int[3];
                            for (int i2 = 0; i2 < pointerCount && i2 < 3; i2++) {
                                tempFingerEndY[i2] = (int) event.getY(i2);
                                this.mDeltaYs[i2] = tempFingerEndY[i2] - this.mFingerStartYs[i2];
                                boolean isFlinger = this.mDeltaYs[i2] * this.mPointerTrend > THREEPOINTER_TREND;
                                if (DEBUG) {
                                    log(i2 + "mSmartShotRunnable ~startY : " + this.mFingerStartYs[i2] + " ,endY : " + tempFingerEndY[i2] + " ,isFlinger = " + isFlinger);
                                }
                                tmpY = tmpY && isFlinger;
                            }
                            if (tmpY) {
                                for (int i3 = 0; i3 < pointerCount && i3 < 3; i3++) {
                                    this.mSmartShotFingerEndXs[i3] = (int) event.getX(i3);
                                    this.mSmartShotFingerEndYs[i3] = (int) event.getY(i3);
                                }
                                int start = Math.min(Math.min(this.mFingerStartYs[0], this.mFingerStartYs[1]), this.mFingerStartYs[2]);
                                int end = Math.min(Math.min(tempFingerEndY[0], tempFingerEndY[1]), tempFingerEndY[2]);
                                if (this.isLessThanRom13_5_domestic) {
                                    this.mSmartShotRunnable.setSmartShotRegion(start, end, false);
                                } else {
                                    this.mSmartShotRunnable.setSmartShotRegion(start, end);
                                }
                                if (DEBUG) {
                                    log("ready to start smart shot tip delay " + this.mSmartShotRunnable);
                                }
                                this.mHandler.removeCallbacks(this.mSmartShotRunnable);
                                this.mHandler.postDelayed(this.mSmartShotRunnable, 600L);
                                this.mSmartShotPending = true;
                            }
                        }
                    }
                    boolean slideUp2 = this.mSmartShotPending;
                    if (slideUp2) {
                        double[] tempDeltas = new double[3];
                        for (int i4 = 0; i4 < 3; i4++) {
                            tempDeltas[i4] = Math.hypot(Math.abs(this.mSmartShotFingerEndXs[i4] - event.getX(i4)), Math.abs(this.mSmartShotFingerEndYs[i4] - event.getY(i4)));
                            if (tempDeltas[i4] > this.mTouchSlop) {
                                if (DEBUG) {
                                    log("cancel smart shot due to move too far " + this.mSmartShotRunnable);
                                }
                                this.mHandler.removeCallbacks(this.mSmartShotRunnable);
                                this.mSmartShotPending = false;
                                break;
                            }
                        }
                        break;
                    }
                }
                break;
            case 3:
                this.mFingerDownYs.clear();
                this.mHandler.removeCallbacks(this.mSmartShotRunnable);
                if (this.isLessThanRom13_5_domestic && this.mSmartShotTrigger) {
                    this.mSmartShotRunnable.cancel(true);
                    log("going to remove tips due to action cancel" + this.mSmartShotRunnable);
                    this.mHandler.post(this.mSmartShotRunnable);
                    break;
                }
                break;
            case 5:
                this.mFingerDownYs.put(Integer.valueOf(event.getPointerId(event.getActionIndex())), Integer.valueOf((int) event.getY(event.getActionIndex())));
                if (this.mThreePointerReady && pointerCount >= 3) {
                    if (pointerCount > 3) {
                        log("reset because down more than three pointers!");
                        this.mHandler.removeCallbacks(this.mSmartShotRunnable);
                        this.mThreePointerReady = false;
                        if (this.isLessThanRom13_5_domestic && this.mSmartShotTrigger) {
                            this.mSmartShotRunnable.cancel(true);
                            log("going to remove tips due to too many finger " + this.mSmartShotRunnable);
                            this.mHandler.post(this.mSmartShotRunnable);
                            break;
                        }
                    } else if (pointerCount == 3) {
                        if (!isFingerTooFar(event)) {
                            if (this.mIsThreePointerEnable && !this.mDisableDuringGame) {
                                updateInputFilter(true, event.getDisplayId());
                            }
                            this.mFingerTooFar = false;
                        } else {
                            this.mFingerTooFar = true;
                        }
                        this.mHandler.removeCallbacks(this.mShotResetRunnable);
                        for (int i5 = 0; i5 < pointerCount && i5 < 3; i5++) {
                            this.mFingerStartXs[i5] = (int) event.getX(i5);
                            this.mFingerStartYs[i5] = (int) event.getY(i5);
                        }
                    }
                }
                break;
            case 6:
                if (!this.isLessThanRom13_5_domestic) {
                    this.mHandler.removeCallbacks(this.mSmartShotRunnable);
                } else if (!this.mSmartShotRunnable.isCancel() && !this.mSmartShotRunnable.isFingerUp()) {
                    log("cancel smart shot due to pointer up " + this.mSmartShotRunnable);
                    this.mHandler.removeCallbacks(this.mSmartShotRunnable);
                }
                if (this.mThreePointerReady && this.mStartRecord) {
                    if (pointerCount != 3) {
                        log("reset because up not equals three pointers.");
                        this.mThreePointerReady = false;
                        break;
                    } else {
                        this.mThreePointerReady = false;
                        this.mHandler.removeCallbacks(this.mShotResetRunnable);
                        boolean tmpY2 = true;
                        boolean isSlideLeftToRight = true;
                        boolean isSlideRightToLeft = true;
                        for (int i6 = 0; i6 < pointerCount && i6 < 3; i6++) {
                            this.mFingerEndXs[i6] = (int) event.getX(i6);
                            this.mFingerEndYs[i6] = (int) event.getY(i6);
                            this.mDeltaXs[i6] = this.mFingerEndXs[i6] - this.mFingerStartXs[i6];
                            this.mDeltaYs[i6] = this.mFingerEndYs[i6] - this.mFingerStartYs[i6];
                            boolean isFlinger2 = this.mDeltaYs[i6] * this.mPointerTrend > THREEPOINTER_TREND;
                            isSlideLeftToRight &= this.mDeltaXs[i6] > THREEPOINTER_TREND;
                            isSlideRightToLeft &= this.mDeltaXs[i6] * (-1) > THREEPOINTER_TREND;
                            log(i6 + "~startY : " + this.mFingerStartYs[i6] + " ,endY : " + this.mFingerEndYs[i6] + " ,isFlinger = " + isFlinger2);
                            log(i6 + "~startX : " + this.mFingerStartXs[i6] + " ,endX : " + this.mFingerEndXs[i6] + " ,isSlideLeftToRight = " + isSlideLeftToRight + " isSlideRightToLeft = " + isSlideRightToLeft);
                            tmpY2 = tmpY2 && isFlinger2;
                        }
                        if (tmpY2) {
                            boolean handled = triggerScreenShotOrSplitScreenMode();
                            if (handled) {
                            }
                        }
                        boolean handled2 = this.isLessThanRom13_5_domestic;
                        if (handled2 && this.mSmartShotTrigger) {
                            this.mSmartShotRunnable.cancel(true);
                            log("going to remove tip due to pointer up " + this.mSmartShotRunnable);
                            this.mHandler.post(this.mSmartShotRunnable);
                        }
                        this.mFingerDownYs.remove(Integer.valueOf(event.getPointerId(event.getActionIndex())));
                        break;
                    }
                }
                break;
        }
    }

    private final class GameModeSettingObserver extends ContentObserver {
        private final Uri mGameModeDisable;

        public GameModeSettingObserver(Handler handler) {
            super(handler);
            this.mGameModeDisable = Settings.System.getUriFor(ThreeFingerGesture.DISABLE_SCREEN_CAPTURE_ON);
        }

        public void register(ContentResolver contentResolver) {
            contentResolver.registerContentObserver(this.mGameModeDisable, false, this, -1);
        }

        public void unRegister(ContentResolver contentResolver) {
            contentResolver.unregisterContentObserver(this);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            ThreeFingerGesture.this.readGameModeSettings();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readGameModeSettings() {
        try {
            ContentResolver resolver = this.mContext.getContentResolver();
            this.mDisableDuringGame = Settings.System.getIntForUser(resolver, DISABLE_SCREEN_CAPTURE_ON, 0, -2) == 1;
            log("Game Cube 8.1 readGameModeSettings mDisableDuringGame = " + this.mDisableDuringGame);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static List<String> getArrayListFromLongString(String longString) {
        String[] strTemp;
        List<String> result = new ArrayList<>();
        if (longString != null && (strTemp = longString.split(VivoWmsFoldUiUtil.COLON_SEPARATOR)) != null && strTemp.length > 0) {
            for (String str : strTemp) {
                if (!result.contains(str)) {
                    result.add(str);
                }
            }
        }
        return result;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readMiniScreenStatus() {
        try {
            ContentResolver resolver = this.mContext.getContentResolver();
            this.mIsMiniScreen = Settings.System.getIntForUser(resolver, "minscreen_state_switch", 0, -2) == 1;
            log("mIsMiniScreen = " + this.mIsMiniScreen);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    final class MiniScreenStatusObserver extends ContentObserver {
        private final Uri mMiniScreenStatusUri;

        public MiniScreenStatusObserver(Handler handler) {
            super(handler);
            this.mMiniScreenStatusUri = Settings.System.getUriFor("minscreen_state_switch");
        }

        public void register(ContentResolver contentResolver) {
            contentResolver.registerContentObserver(this.mMiniScreenStatusUri, false, this, -1);
        }

        public void unregister(ContentResolver contentResolver) {
            contentResolver.unregisterContentObserver(this);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            ThreeFingerGesture.this.readMiniScreenStatus();
        }
    }

    final class ShotSettingsObserver extends ContentObserver {
        public ShotSettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                ThreeFingerGesture threeFingerGesture = ThreeFingerGesture.this;
                boolean z = true;
                if (Settings.System.getIntForUser(ThreeFingerGesture.this.mContext.getContentResolver(), "smartkey_shot_switch", 1, -2) != 1) {
                    z = false;
                }
                threeFingerGesture.mIsThreePointerEnable = z;
                ThreeFingerGesture.this.log("onChange threePointerEnable = " + ThreeFingerGesture.this.mIsThreePointerEnable);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    final class AccessibilityServicesObserver extends ContentObserver {
        private final Uri mEnableAccessibilityServiceUri;
        private final Uri mTouchExplorationEnabledUri;

        public AccessibilityServicesObserver(Handler handler) {
            super(handler);
            this.mEnableAccessibilityServiceUri = Settings.Secure.getUriFor("enabled_accessibility_services");
            this.mTouchExplorationEnabledUri = Settings.Secure.getUriFor("touch_exploration_enabled");
        }

        public void register(ContentResolver contentResolver) {
            contentResolver.registerContentObserver(this.mEnableAccessibilityServiceUri, false, this, -1);
            contentResolver.registerContentObserver(this.mTouchExplorationEnabledUri, false, this, -1);
        }

        public void unregister(ContentResolver contentResolver) {
            contentResolver.unregisterContentObserver(this);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            ThreeFingerGesture.this.readAccessibilityServicesStatus();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readAccessibilityServicesStatus() {
        String settingValue = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), "enabled_accessibility_services", -2);
        Set<ComponentName> enableAccessibilityComponentSet = new HashSet<>();
        readComponentNamesFromStringLocked(settingValue, enableAccessibilityComponentSet, false);
        if (enableAccessibilityComponentSet.contains(new ComponentName("com.google.android.marvin.talkback", "com.google.android.marvin.talkback.TalkBackService"))) {
            this.mTalkBackEnable = true;
        } else {
            this.mTalkBackEnable = false;
        }
        this.mComponentEnableAccessibility = settingValue;
        this.mTouchExplorationEnable = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "touch_exploration_enabled", 0, -2) == 1;
    }

    private void readComponentNamesFromStringLocked(String names, Set<ComponentName> outComponentNames, boolean doMerge) {
        ComponentName enabledService;
        if (!doMerge) {
            outComponentNames.clear();
        }
        if (names != null) {
            TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
            splitter.setString(names);
            while (splitter.hasNext()) {
                String str = splitter.next();
                if (str != null && str.length() > 0 && (enabledService = ComponentName.unflattenFromString(str)) != null) {
                    outComponentNames.add(enabledService);
                }
            }
        }
    }

    private boolean triggerScreenShotOrSplitScreenMode() {
        if (this.mTalkBackEnable || this.mTouchExplorationEnable) {
            collectmodeData("F721", "F721|10007");
            log("ignore screenshot or splitScreen because mTalkBackEnable = " + this.mTalkBackEnable + ", touchExplorationEnabled = " + this.mTouchExplorationEnable);
            return false;
        }
        boolean slideUp = this.mPointerTrend == -1;
        boolean takeScreenShot = IS_NEW_GESTURE_PRODUCT ^ slideUp;
        log("Is new gesture = " + IS_NEW_GESTURE_PRODUCT + " slide up = " + slideUp + " takeScreenShot = " + takeScreenShot + " mFingerTooFar = " + this.mFingerTooFar + " mSmartShotTrigger = " + this.mSmartShotTrigger);
        if (takeScreenShot) {
            if (this.mFingerTooFar) {
                return true;
            }
            if (this.mSmartShotTrigger) {
                log("had trigger smart shot " + this.mSmartShotRunnable);
                if (this.isLessThanRom13_5_domestic) {
                    this.mSmartShotRunnable.setFingerState(true);
                    this.mHandler.post(this.mSmartShotRunnable);
                }
                return true;
            }
            log("requestScreenShot.");
            takescreenshot();
        } else {
            boolean inExcludeRegion = checkIsInGestureExcludeRegion();
            log("toggleSplitScreen mIsSupportSmartMultiWindow:" + this.mIsSupportSmartMultiWindow + " inExcludeRegion:" + inExcludeRegion);
            if (this.mIsSupportSmartMultiWindow && !inExcludeRegion) {
                VivoSplitRequest request = VivoSplitRequest.createBuilder().setRequestCode(1).setRequestWay(1).build();
                request.execute();
            }
        }
        return false;
    }

    private void takescreenshot() {
        if (this.mIsThreePointerEnable && !this.mDisableDuringGame) {
            if (FOLDABLE_DEVICE_SUPPORT && IS_VOS) {
                this.mVivoPolicy.takeScreenShotForFold(this.mFingerStartXs, this.mFingerStartYs);
                return;
            } else {
                this.mVivoPolicy.takeScreenShotForThreeFinger();
                return;
            }
        }
        log("mIsThreePointerEnable = " + this.mIsThreePointerEnable + " mDisableDuringGame = " + this.mDisableDuringGame);
    }

    private boolean isFingerTooFar(MotionEvent mv) {
        float minX = mv.getX(0);
        float maxX = minX;
        float minY = mv.getY(0);
        float maxY = minY;
        int minYIndex = 0;
        int maxYIndex = 0;
        for (int i = 0; i < 3; i++) {
            minX = Math.min(mv.getX(i), minX);
            maxX = Math.max(mv.getX(i), maxX);
            float tempMinY = minY;
            minY = Math.min(mv.getY(i), minY);
            if (tempMinY != minY) {
                minYIndex = i;
            }
            float tempMaxY = maxY;
            maxY = Math.max(mv.getY(i), maxY);
            if (maxY != tempMaxY) {
                maxYIndex = i;
            }
        }
        int rotation = getRotationBetweenLines(mv.getX(maxYIndex), mv.getY(maxYIndex), mv.getX(minYIndex), mv.getY(minYIndex));
        boolean isLandScape = this.mContext.getResources().getConfiguration().orientation == 2;
        float deltaX = Math.abs(minX - maxX);
        float deltaY = Math.abs(minY - maxY);
        int deltaXLimit = FINGER_DISTANCE_MAX_THRESHOLD;
        int deltaYLimit = FINGER_DISTANCE_MAX_THRESHOLD;
        if (!this.mIsThreeFingerChangeDisplayEnabled && isLandScape) {
            deltaYLimit = FINGER_DISTANCE_MAX_THRESHOLD_Y_LANDSCAPE;
        }
        if (!this.mIsThreeFingerChangeDisplayEnabled && (rotation < FINGER_ROTATION_THRESHOLD || rotation > 360 - FINGER_ROTATION_THRESHOLD)) {
            log("finger rotation too large: " + rotation);
            return true;
        }
        if (deltaX > deltaXLimit || deltaY > deltaYLimit) {
            log("finger too far: deltaX:" + deltaX + ", deltaY:" + deltaY + ", deltaXLimit:" + deltaXLimit + ", deltaYLimit:" + deltaYLimit);
            return true;
        }
        if (deltaXLimit < FINGER_DISTANCE_MIN_THRESHOLD && deltaYLimit < FINGER_DISTANCE_MIN_THRESHOLD) {
            log("finger too near");
            return true;
        }
        return false;
    }

    private static int getRotationBetweenLines(float centerX, float centerY, float xInView, float yInView) {
        double rotation = 0.0d;
        double k1 = (centerY - centerY) / ((2.0f * centerX) - centerX);
        double k2 = (yInView - centerY) / (xInView - centerX);
        double tmpDegree = (Math.atan(Math.abs(k1 - k2) / ((k1 * k2) + 1.0d)) / 3.141592653589793d) * 180.0d;
        if (xInView > centerX && yInView < centerY) {
            rotation = 90.0d - tmpDegree;
        } else if (xInView > centerX && yInView > centerY) {
            rotation = tmpDegree + 90.0d;
        } else if (xInView < centerX && yInView > centerY) {
            rotation = 270.0d - tmpDegree;
        } else if (xInView < centerX && yInView < centerY) {
            rotation = tmpDegree + 270.0d;
        } else if (xInView == centerX && yInView < centerY) {
            rotation = 0.0d;
        } else if (xInView == centerX && yInView > centerY) {
            rotation = 180.0d;
        }
        return (int) rotation;
    }

    public void updateSettings() {
        this.mIsThreePointerEnable = Settings.System.getIntForUser(this.mContext.getContentResolver(), "smartkey_shot_switch", 1, -2) == 1;
        readGameModeSettings();
        readMiniScreenStatus();
    }

    private void updateInputFilter(boolean enable) {
        updateInputFilter(enable, 0);
    }

    private void updateInputFilter(boolean enable, int displayId) {
        log("updateInputFilter enable = " + enable + " ,isFilterEnable = " + this.mIsFilterEnable + " ,isMiniscreen = " + this.mIsMiniScreen + " ,mTalkBackEnable = " + this.mTalkBackEnable + ", mTouchExplorationEnable = " + this.mTouchExplorationEnable);
        if (this.mIsMiniScreen || this.mTalkBackEnable || enable == this.mIsFilterEnable || this.mTouchExplorationEnable) {
            return;
        }
        this.mIsFilterEnable = enable;
        if (enable) {
            boolean shouldDisablePilferPointers = false;
            try {
                shouldDisablePilferPointers = ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).shouldDisablePilferPointers(null);
            } catch (Exception e) {
                log("shouldDisablePilferPointers cause exception: " + e);
            }
            if (!shouldDisablePilferPointers && displayId == 0) {
                if (this.mDefaultPointerDispatcherToken != null) {
                    ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).pilferPointersFromMonitor(this.mDefaultPointerDispatcherToken);
                } else {
                    log("default dispatcher token is null");
                }
            }
        }
    }

    public void onPointerEvent(MotionEvent motionEvent) {
        onInputEventNotify(motionEvent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String message) {
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, message);
        }
    }

    private boolean isSupportSmartMultiWindow(Context context) {
        List<PackageInfo> packageInfos = context.getPackageManager().getInstalledPackages(0);
        for (PackageInfo item : packageInfos) {
            String pkg = item.packageName;
            if ("com.vivo.smartmultiwindow".equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    public void startSmartShot(Context context, float start, float end) {
        this.mSmartShotTrigger = true;
        Intent intent = new Intent(ACTION_SMART_SHOT);
        intent.setPackage("com.vivo.smartshot");
        Bundle bundle = new Bundle();
        bundle.putString(SEND_PACKAGE_NAME_INTENT, this.mContext.getPackageName());
        bundle.putString(ACTION_INTENT, "launch_area_shot_tip");
        float[] position = {start, end};
        bundle.putFloatArray("coordinate", position);
        bundle.putBinder("token", this.mDefaultPointerDispatcherToken);
        intent.putExtras(bundle);
        log("startSmartShot start:" + start + " end:" + end);
        context.startServiceAsUser(intent, UserHandle.CURRENT);
    }

    public void startSmartShot(Context context, float start, float end, boolean fingerUp, boolean cancel) {
        Intent intent = new Intent(ACTION_SMART_SHOT);
        intent.setPackage("com.vivo.smartshot");
        Bundle bundle = new Bundle();
        bundle.putString(SEND_PACKAGE_NAME_INTENT, this.mContext.getPackageName());
        if (cancel) {
            bundle.putString(ACTION_INTENT, "remove_area_shot_tip");
        } else {
            if (fingerUp) {
                bundle.putString(ACTION_INTENT, "launch_area_shot");
            } else {
                bundle.putString(ACTION_INTENT, "launch_area_shot_tip");
                this.mSmartShotTrigger = true;
            }
            float[] position = {start, end};
            bundle.putFloatArray("coordinate", position);
        }
        intent.putExtras(bundle);
        log("startSmartShot fingerUp " + fingerUp + " cancel = " + cancel);
        context.startServiceAsUser(intent, UserHandle.CURRENT);
    }

    private boolean isSupportSmartShot() {
        try {
            if ("Funtouch".equals(FtBuild.getOsName())) {
                return Float.parseFloat(FtBuild.getOsVersion()) >= 13.0f;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private void collectmodeData(String moduleId, String eventId) {
        HashMap<String, String> params = new HashMap<>();
        params.put("mComponentEnableAccessibility", this.mComponentEnableAccessibility);
        params.put("mTouchExplorationEnable", this.mTouchExplorationEnable ? "1" : "0");
        params.put("mTalkBackEnable", this.mTalkBackEnable ? "1" : "0");
        try {
            EventTransfer.getInstance().singleEvent(moduleId, eventId, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            log("catch exception when transfer event.");
        }
    }

    class SmartShotRunnable implements Runnable {
        boolean mCancel;
        float mEnd;
        boolean mFingerUp;
        float mStart;

        SmartShotRunnable() {
        }

        public void setSmartShotRegion(float start, float end, boolean fingerUp) {
            this.mStart = start;
            this.mEnd = end;
            this.mFingerUp = fingerUp;
            this.mCancel = false;
        }

        public void setFingerState(boolean fingerUp) {
            this.mFingerUp = fingerUp;
            this.mCancel = false;
        }

        public void cancel(boolean cancel) {
            this.mCancel = cancel;
        }

        public boolean isCancel() {
            return this.mCancel;
        }

        public boolean isFingerUp() {
            return this.mFingerUp;
        }

        public void setSmartShotRegion(float start, float end) {
            this.mStart = start;
            this.mEnd = end;
        }

        @Override // java.lang.Runnable
        public void run() {
            if (ThreeFingerGesture.this.mIsSupportSmartShot && ThreeFingerGesture.this.mIsThreePointerEnable && !ThreeFingerGesture.this.mDisableDuringGame && !ThreeFingerGesture.this.mTalkBackEnable && !ThreeFingerGesture.this.mTouchExplorationEnable) {
                if (ThreeFingerGesture.this.isLessThanRom13_5_domestic) {
                    ThreeFingerGesture.this.startSmartShot(ThreeFingerGesture.this.mContext, this.mStart, this.mEnd, this.mFingerUp, this.mCancel);
                    return;
                } else {
                    ThreeFingerGesture.this.startSmartShot(ThreeFingerGesture.this.mContext, this.mStart, this.mEnd);
                    return;
                }
            }
            ThreeFingerGesture.this.log("mIsSupportSmartShot = " + ThreeFingerGesture.this.mIsSupportSmartShot + " mIsThreePointerEnable = " + ThreeFingerGesture.this.mIsThreePointerEnable + " mDisableDuringGame = " + ThreeFingerGesture.this.mDisableDuringGame + " mTalkBackEnable = " + ThreeFingerGesture.this.mTalkBackEnable + " mTouchExplorationEnable = " + ThreeFingerGesture.this.mTouchExplorationEnable);
        }

        public String toString() {
            return "SmartShotRunnable{mStart=" + this.mStart + ", mEnd=" + this.mEnd + (ThreeFingerGesture.this.isLessThanRom13_5_domestic ? ", mFingerUp=" + this.mFingerUp + ", mCancel=" + this.mCancel : "") + '}';
        }
    }

    private boolean checkIsInGestureExcludeRegion() {
        Display display = DisplayManagerGlobal.getInstance().getRealDisplay(0);
        DisplayInfo tmpDisplayInfo = new DisplayInfo();
        display.getDisplayInfo(tmpDisplayInfo);
        int screenHeight = tmpDisplayInfo.logicalHeight;
        int gestureHeightPx = dp2px(this.mContext, 18.0f);
        if (this.mFingerDownYs.size() <= 3) {
            for (int i = 0; i < this.mFingerDownYs.size(); i++) {
                if (this.mFingerDownYs.valueAt(i).intValue() > screenHeight - gestureHeightPx) {
                    log("i:" + i + " startY:" + this.mFingerDownYs.valueAt(i) + " pointerId:" + this.mFingerDownYs.keyAt(i) + " in exclude region. screenHeight:" + screenHeight + " gestureHeightPx:" + gestureHeightPx);
                    return true;
                }
            }
            return false;
        }
        log("not check, finger down count:" + this.mFingerDownYs.size());
        return false;
    }

    private static int dp2px(Context context, float dp) {
        float scale = context.getResources().getDisplayMetrics().density;
        return (int) ((dp * scale) + 0.5f);
    }

    public void resetThreeFingerGesture() {
        log("resetThreeFingerGesture");
        if (this.mHandler.hasCallbacks(this.mResetThreeFingerGestureRunnable)) {
            this.mHandler.removeCallbacks(this.mResetThreeFingerGestureRunnable);
            log("there has other reset runnable remove it");
        }
        this.mHandler.post(this.mResetThreeFingerGestureRunnable);
    }
}
