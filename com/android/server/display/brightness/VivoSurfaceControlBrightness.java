package com.android.server.display.brightness;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.ServiceManager;
import android.provider.Settings;
import android.util.FtFeature;
import android.view.Choreographer;
import android.view.SurfaceControl;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.display.brightness.sre.VivoLcmSre;
import com.android.server.display.color.AppHdrController;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.vivo.sensor.implement.SensorConfig;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.VivoFrameworkFactory;
import vivo.app.pem.AbsVivoEventManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSurfaceControlBrightness extends VivoLcmBrightness {
    private static final int MSG_DEFAULT_DISPLAY_HBM_CHANGE = 1;
    private static final int MSG_HDR_CHANGE = 4;
    private static final int MSG_NON_DEFAULT_DISPLAY_HBM_CHANGE = 2;
    private static final int MSG_SET_BRIGHTNESS = 3;
    private static final String VIVO_SMOOTH_DOWN_STEP = "vivo_smooth_down_step";
    private static final String VIVO_SMOOTH_UP_STEP = "vivo_smooth_up_step";
    private static final String VIVO_TEST_SMOOTH_DOWN = "vivo_test_smooth_down";
    private static final String VIVO_TEST_SMOOTH_DOWN_BEGIN = "vivo_test_smooth_down_begin";
    private static final String VIVO_TEST_SMOOTH_DOWN_END = "vivo_test_smooth_down_end";
    private static final String VIVO_TEST_SMOOTH_UP = "vivo_test_smooth_up";
    private static final String VIVO_TEST_SMOOTH_UP_BEGIN = "vivo_test_smooth_up_begin";
    private static final String VIVO_TEST_SMOOTH_UP_END = "vivo_test_smooth_up_end";
    private Context mContext;
    private Choreographer.FrameCallback mFrameCallback;
    private float mHbmMaxBrightness;
    private float mHdrFactor;
    private float mMaxNormalBacklightLevel;
    private float mTransitionPoint;
    private AbsVivoEventManager mVivoEventManager;
    private Handler mVivoSurfacecontrolBrightnessHandler;
    private HandlerThread mVivoSurfacecontrolBrightnessThread;
    private static volatile VivoSurfaceControlBrightness mSurfaceControlBrightness = null;
    private static volatile int[] mCurrentSdrBacklightLevel = {-1, -1};
    private static volatile int[] mCurrentBacklightLevel = {-1, -1};
    private static boolean mWritingBacklightLevel = false;
    private static int mXdrNormalSwitchToHbmTime = 500;
    private static boolean mWritingMaxBrightnessWithHbmOn = false;
    private static final String mProductModel = LcmProperty.getString("ro.vivo.product.model");
    private final int DISPLAY_NUM = 2;
    private final int INDEX_DEFAULT_DISPLAY = 0;
    private final int INDEX_NON_DEFAULT_DISPLAY = 1;
    private final int NORMAL_MAX_BACKLIGHT_LEVEL = 4095;
    private float mHbmMaxBrightness1 = VivoLcmUtils.getKernelNodeInteger(LcmContext.PATH_MAX_HBM1_BRIGHTNESS);
    private final float DEFAULT_GRADIENT = 0.1f;
    private int mCurrentDisplayIndex = 0;
    private IBinder[] mDisplayTokenArray = new IBinder[2];
    private BrightnessMode brightnessModeHdr = new BrightnessMode();
    private BrightnessMode brightnessModeHbm = new BrightnessMode();
    private BrightnessMode brightnessModeHbm1 = new BrightnessMode();
    private BrightnessMode brightnessModeNormal = new BrightnessMode();
    private VivoLcmSre mSre = null;
    private boolean mMtkPlatform = FtBuild.isMTKPlatform();
    private volatile boolean mReadyToExitHbmState = false;
    private long mTimeStartToExitHbmState = 0;
    private Queue<Integer> mBacklightQueueDefault = new LinkedList();
    private Queue<Integer> mBacklightQueueSecondary = new LinkedList();
    private int mCurrentBacklightDisplay = -1;
    private int EXIT_HBM_CACHE_BRIGHTNESS_TIME = FrozenUtils.ONE_MIN;
    private int MAX_BRIGHTNESS_LEVEL_FOR_16K = 16383;
    private long lastFrameTimeNanos = -1;
    private long lastUpdateSettingsTime = -1;
    private int mCurrentLcm = -1;
    private int mUpStep = 20;
    private int mDownStep = 20;
    private int mTargetLcm = -1;
    private final Object mLock = new Object();
    private final Object mCacheBrightnessQueueLock = new Object();
    private final long TIME_THRESH = 30000000;
    private boolean mLoopRunning = false;
    private ContentObserver mContentObserver = null;
    private VivoRefreshRatePolicyService mVivoRefreshRatePolicyService = null;
    private int mLastNits = 0;
    private int mCurNits = 0;
    private long mLastTime = 0;
    private Runnable mNitReportRun = new Runnable() { // from class: com.android.server.display.brightness.VivoSurfaceControlBrightness.4
        @Override // java.lang.Runnable
        public void run() {
            String content = "nits=" + VivoSurfaceControlBrightness.this.mCurNits;
            VSlog.d(VivoSurfaceControlBrightness.this.TAG, "updateSurfaceControlBrightness content = " + content);
            if (VivoSurfaceControlBrightness.this.mVivoEventManager != null) {
                VivoSurfaceControlBrightness.this.mVivoEventManager.noteEvent("POWER_ID_NITS", content);
            }
        }
    };

    class BrightnessMode {
        private volatile boolean mState = false;
        private int mBrightness = 0;

        BrightnessMode() {
        }

        public void setState(boolean targetState) {
            this.mState = targetState;
        }

        public boolean getState() {
            return this.mState;
        }

        public void setBrightness(int brightnessValue) {
            this.mBrightness = brightnessValue;
        }

        public int getBrightness() {
            return this.mBrightness;
        }
    }

    private float checkAndSetValueUnderLimit(float inputValue, float limit, float defaultValue) {
        if (inputValue < limit) {
            VSlog.d(this.TAG, "Check value " + inputValue + " is invalid, return default value " + defaultValue);
            return defaultValue;
        }
        return inputValue;
    }

    private int getMaxHardwareBrightness() {
        return LcmSensorManager.lcmFloat2LcmInt(1.0f) & 65535;
    }

    private void loadConfig() throws JSONException {
        if (!VivoLcmUtils.isFileExist(LcmContext.VIVO_LCM_MAP_NIT_CONFIG_PATH)) {
            VSlog.d(this.TAG, "Config  /system/etc/LcmConfig/LcmMapNit.json does not exist.");
            return;
        }
        try {
            String fileContent = VivoLcmUtils.readJson(LcmContext.VIVO_LCM_MAP_NIT_CONFIG_PATH);
            JSONObject configObject = new JSONObject(fileContent);
            String panelName = VivoLcmUtils.getLcmPanelName();
            JSONArray panelArray = configObject.getJSONArray(LcmContext.LCM_JSON_PANEL_OBJ);
            for (int index = 0; index < panelArray.length(); index++) {
                JSONObject obj = panelArray.getJSONObject(index);
                if (obj.has("panel_name") && obj.getString("panel_name").equals(panelName)) {
                    this.mMaxNormalBacklightLevel = obj.getJSONObject(VivoMultiLandsConstants.CLIENT_CONFIG).getInt("normal_brightness_max");
                    this.mHbmMaxBrightness = obj.getJSONObject(VivoMultiLandsConstants.CLIENT_CONFIG).getInt("hbm_brightness_max");
                    VSlog.d(this.TAG, "Get max normal brightness " + this.mMaxNormalBacklightLevel + ", HBM max brightness " + this.mHbmMaxBrightness);
                    return;
                }
            }
        } catch (JSONException e) {
            VSlog.e(this.TAG, "Failed to parse config file, exception: " + e);
        }
    }

    private VivoSurfaceControlBrightness(Context context) throws JSONException {
        this.mHbmMaxBrightness = VivoLcmUtils.getKernelNodeInteger(LcmContext.PATH_MAX_HBM_BRIGHTNESS);
        this.mHdrFactor = 1.0f;
        this.mTransitionPoint = 0.4998779f;
        this.mMaxNormalBacklightLevel = 2047.0f;
        this.TAG = "VivoSurfaceControlBrightness";
        this.mContext = context;
        if (!LcmFeature.mSupportVSmoothBrightness) {
            this.mMaxNormalBacklightLevel = getMaxHardwareBrightness();
        }
        loadConfig();
        this.mHbmMaxBrightness = checkAndSetValueUnderLimit(this.mHbmMaxBrightness, 1.0f, 4095.0f);
        this.mMaxNormalBacklightLevel = checkAndSetValueUnderLimit(this.mMaxNormalBacklightLevel, 1.0f, 2047.0f);
        float f = this.mMaxNormalBacklightLevel / this.mHbmMaxBrightness;
        this.mTransitionPoint = f;
        this.mHdrFactor = f;
        VSlog.d(this.TAG, "Create VivoSurfaceControlBrightness, max normal backlight level " + this.mMaxNormalBacklightLevel + ", HBM max brightness " + this.mHbmMaxBrightness + ", HDR factor " + this.mHdrFactor);
        try {
            mXdrNormalSwitchToHbmTime = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.display.xdr", "xdr_switch_time", LcmProperty.DEFAULT_LIGHT_THRESHOLD));
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
        if (LcmFeature.mSupportVSmoothBrightness) {
            try {
                mXdrNormalSwitchToHbmTime = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.hardware.display.vivo_smoothbrightness", "normal_switch_hbm_time", "1500"));
            } catch (Exception e2) {
                VivoLcmUtils.printStackTrace(e2);
            }
        }
        startSurfaceControlBrightnessThread();
        this.mVivoEventManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoEventManager((Context) null);
    }

    public static VivoSurfaceControlBrightness getInstance(Context context) {
        if (mSurfaceControlBrightness == null) {
            synchronized (VivoSurfaceControlBrightness.class) {
                if (mSurfaceControlBrightness == null) {
                    mSurfaceControlBrightness = new VivoSurfaceControlBrightness(context);
                }
            }
        }
        return mSurfaceControlBrightness;
    }

    public static synchronized VivoSurfaceControlBrightness getExistInstance() {
        return mSurfaceControlBrightness;
    }

    public void systemReady() {
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(this.mVivoSurfacecontrolBrightnessHandler) { // from class: com.android.server.display.brightness.VivoSurfaceControlBrightness.1
                /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                /* JADX WARN: Removed duplicated region for block: B:11:0x0039  */
                @Override // android.database.ContentObserver
                /*
                    Code decompiled incorrectly, please refer to instructions dump.
                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                */
                public void onChange(boolean r9, android.net.Uri r10) {
                    /*
                        Method dump skipped, instructions count: 368
                        To view this dump change 'Code comments level' option to 'DEBUG'
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.brightness.VivoSurfaceControlBrightness.AnonymousClass1.onChange(boolean, android.net.Uri):void");
                }
            };
        }
        this.mUpStep = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_SMOOTH_UP_STEP, 20, -2);
        this.mDownStep = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_SMOOTH_DOWN_STEP, 20, -2);
        ContentResolver cr = this.mContext.getContentResolver();
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_TEST_SMOOTH_UP), false, this.mContentObserver, -2);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_TEST_SMOOTH_DOWN), false, this.mContentObserver, -2);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_SMOOTH_UP_STEP), false, this.mContentObserver, -2);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_SMOOTH_DOWN_STEP), false, this.mContentObserver, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onTestSmooth(boolean bUp, boolean bStart) {
        if (bUp) {
            int begin = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_TEST_SMOOTH_UP_BEGIN, 0, -2);
            int end = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_TEST_SMOOTH_UP_END, 16383, -2);
            this.mCurrentLcm = begin;
            if (bStart) {
                this.mTargetLcm = end;
            } else {
                this.mTargetLcm = this.mCurrentLcm;
            }
        } else {
            int begin2 = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_TEST_SMOOTH_DOWN_BEGIN, 16383, -2);
            int end2 = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_TEST_SMOOTH_DOWN_END, 0, -2);
            this.mCurrentLcm = begin2;
            if (bStart) {
                this.mTargetLcm = end2;
            } else {
                this.mTargetLcm = this.mCurrentLcm;
            }
        }
        callRefeshCallBack();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setLoopRunningFlag(boolean flag) {
        VSlog.d(this.TAG, "setLoopRunningFlag = " + flag);
        this.mLoopRunning = flag;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean getLoopRunningFlag() {
        return this.mLoopRunning;
    }

    private void callRefeshCallBack() {
        VSlog.d(this.TAG, "callRefeshCallBack, " + getLoopRunningFlag());
        if (this.mFrameCallback == null) {
            this.mFrameCallback = new Choreographer.FrameCallback() { // from class: com.android.server.display.brightness.VivoSurfaceControlBrightness.2
                @Override // android.view.Choreographer.FrameCallback
                public void doFrame(long frameTimeNanos) {
                    int next_step;
                    VSlog.d(VivoSurfaceControlBrightness.this.TAG, "RefeshCallBack " + frameTimeNanos + ", " + VivoSurfaceControlBrightness.this.getLoopRunningFlag() + "[" + VivoSurfaceControlBrightness.this.mCurrentLcm + ", " + VivoSurfaceControlBrightness.this.mTargetLcm + "]");
                    if (VivoSurfaceControlBrightness.this.lastFrameTimeNanos != frameTimeNanos) {
                        VivoSurfaceControlBrightness.this.lastFrameTimeNanos = frameTimeNanos;
                        synchronized (VivoSurfaceControlBrightness.this.mLock) {
                            if (VivoSurfaceControlBrightness.this.mCurrentLcm != VivoSurfaceControlBrightness.this.mTargetLcm) {
                                if (VivoSurfaceControlBrightness.this.getLoopRunningFlag()) {
                                    Choreographer.getInstance().postFrameCallback(this);
                                }
                                if (VivoSurfaceControlBrightness.this.mTargetLcm > VivoSurfaceControlBrightness.this.mCurrentLcm) {
                                    next_step = VivoSurfaceControlBrightness.this.mCurrentLcm + VivoSurfaceControlBrightness.this.mUpStep;
                                    if (next_step > VivoSurfaceControlBrightness.this.mTargetLcm) {
                                        next_step = VivoSurfaceControlBrightness.this.mTargetLcm;
                                    }
                                } else {
                                    next_step = VivoSurfaceControlBrightness.this.mCurrentLcm - VivoSurfaceControlBrightness.this.mDownStep;
                                    if (next_step < VivoSurfaceControlBrightness.this.mTargetLcm) {
                                        next_step = VivoSurfaceControlBrightness.this.mTargetLcm;
                                    }
                                }
                                VSlog.d(VivoSurfaceControlBrightness.this.TAG, "RefeshCallBack next_step =" + next_step + " mUpStep=" + VivoSurfaceControlBrightness.this.mUpStep + " mDownStep=" + VivoSurfaceControlBrightness.this.mDownStep);
                                VivoSurfaceControlBrightness.this.setSmoothBrightnessForSf(next_step);
                                VivoSurfaceControlBrightness.this.mCurrentLcm = next_step;
                            } else {
                                VSlog.d(VivoSurfaceControlBrightness.this.TAG, "RefeshCallBack loop stop! mTargetLcm " + VivoSurfaceControlBrightness.this.mTargetLcm + ", mCurrentLcm " + VivoSurfaceControlBrightness.this.mCurrentLcm);
                                VivoSurfaceControlBrightness.this.setLoopRunningFlag(false);
                            }
                        }
                    }
                }
            };
        }
        if (!getLoopRunningFlag()) {
            setLoopRunningFlag(true);
            Choreographer.getInstance().postFrameCallback(this.mFrameCallback);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setSmoothBrightnessForSf(int brightness) {
        VSlog.d(this.TAG, "setSmoothBrightnessForSf brightness=" + brightness);
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(brightness);
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_SMOOTH_BRIGHTNESS, data, null, 0);
                } catch (Exception e) {
                    VSlog.e(this.TAG, "Failed to set setHdrBinderForSf");
                }
            } finally {
                data.recycle();
            }
        }
    }

    @Override // com.android.server.display.brightness.VivoLcmBrightness
    public void onHdrChange(boolean bIsHdr) {
        VSlog.d(this.TAG, "HDR event, target status " + bIsHdr);
        Message message = this.mVivoSurfacecontrolBrightnessHandler.obtainMessage();
        message.obj = Boolean.valueOf(bIsHdr);
        message.what = 4;
        this.mVivoSurfacecontrolBrightnessHandler.sendMessage(message);
    }

    @Override // com.android.server.display.brightness.VivoLcmBrightness
    public boolean setBrightness(int brightness) {
        return false;
    }

    @Override // com.android.server.display.brightness.VivoLcmBrightness
    public boolean setHbmState(boolean bIsHbm, int hbmBrightness) {
        return false;
    }

    public boolean setHbmState(int displayIndex, boolean bIsHbm, int hbmBrightness) {
        VSlog.d(this.TAG, "setHbmState, display: " + displayIndex + ", HBM status " + bIsHbm + ", brightness " + hbmBrightness);
        Message message = this.mVivoSurfacecontrolBrightnessHandler.obtainMessage();
        message.obj = Boolean.valueOf(bIsHbm);
        message.arg1 = hbmBrightness;
        message.what = displayIndex == 0 ? 1 : 2;
        this.mVivoSurfacecontrolBrightnessHandler.sendMessage(message);
        return true;
    }

    private void clearAllMsg() {
        if (this.mVivoSurfacecontrolBrightnessHandler != null) {
            this.mVivoSurfacecontrolBrightnessHandler.removeMessages(1);
            this.mVivoSurfacecontrolBrightnessHandler.removeMessages(2);
            this.mVivoSurfacecontrolBrightnessHandler.removeMessages(3);
            this.mVivoSurfacecontrolBrightnessHandler.removeMessages(4);
        }
    }

    private void resetBrightnessState() {
        this.brightnessModeHdr.setState(false);
        this.brightnessModeHbm.setState(false);
        this.brightnessModeHbm1.setState(false);
        this.mReadyToExitHbmState = false;
        clearBacklightQueue(0);
        clearBacklightQueue(1);
        mWritingBacklightLevel = false;
        LcmSensorManager.notifyHBMState(false);
    }

    private boolean getDisplayHbmState(int displayIndex) {
        return (displayIndex == 1 ? this.brightnessModeHbm1 : this.brightnessModeHbm).getState();
    }

    private int getDisplayHbmLevel(int displayIndex) {
        return (displayIndex == 1 ? this.brightnessModeHbm1 : this.brightnessModeHbm).getBrightness();
    }

    private void setDisplayHbmState(int displayIndex, boolean state) {
        if (displayIndex == 1) {
            this.brightnessModeHbm1.setState(state);
        } else {
            this.brightnessModeHbm.setState(state);
        }
    }

    private void setDisplayHbmLevel(int displayIndex, int lcmLevel) {
        if (displayIndex == 1) {
            this.brightnessModeHbm1.setBrightness(lcmLevel);
        } else {
            this.brightnessModeHbm.setBrightness(lcmLevel);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean getBacklightQueueEmptyState(int displayIndex) {
        if (displayIndex == 0) {
            return this.mBacklightQueueDefault.isEmpty();
        }
        return this.mBacklightQueueSecondary.isEmpty();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getBacklightQueueElement(int displayIndex) {
        synchronized (this.mCacheBrightnessQueueLock) {
            if (displayIndex == 0) {
                try {
                    if (!this.mBacklightQueueDefault.isEmpty()) {
                        if (this.mBacklightQueueDefault.peek() == null) {
                            return -1;
                        }
                        return this.mBacklightQueueDefault.poll().intValue();
                    }
                } catch (Throwable th) {
                    throw th;
                }
            }
            if (displayIndex != 1 || this.mBacklightQueueSecondary.isEmpty()) {
                return -1;
            }
            if (this.mBacklightQueueSecondary.peek() == null) {
                return -1;
            }
            return this.mBacklightQueueSecondary.poll().intValue();
        }
    }

    private void clearBacklightQueue(int displayIndex) {
        synchronized (this.mCacheBrightnessQueueLock) {
            if (displayIndex == 0) {
                this.mBacklightQueueDefault.clear();
            } else {
                this.mBacklightQueueSecondary.clear();
            }
        }
    }

    private void checkExitHbmState(int displayIndex) {
        if (this.mReadyToExitHbmState) {
            long exitTime = System.currentTimeMillis() - this.mTimeStartToExitHbmState;
            if (exitTime >= this.EXIT_HBM_CACHE_BRIGHTNESS_TIME || getBacklightQueueEmptyState(displayIndex)) {
                this.mTimeStartToExitHbmState = 0L;
                this.mReadyToExitHbmState = false;
                VSlog.d(this.TAG, "set exitting HBM state to false");
            }
        }
    }

    private void processBrightnessDuringExitHbmState(int brightness, int displayIndex) {
        int maxHardwareBrightness = getMaxHardwareBrightness();
        if (LcmFeature.mSupportVSmoothBrightness && getDisplayHbmState(displayIndex) && mCurrentSdrBacklightLevel[displayIndex] == maxHardwareBrightness && brightness < maxHardwareBrightness && brightness > 0 && !this.mReadyToExitHbmState) {
            VivoBrightness.getInstance();
            VivoBrightness.onBrightnessChanged(displayIndex, brightness);
            clearBacklightQueue(displayIndex);
            this.mReadyToExitHbmState = true;
            this.mTimeStartToExitHbmState = System.currentTimeMillis();
            VSlog.d(this.TAG, "set exitting HBM state to true");
        }
    }

    private void callRefeshCallBackSetBrightness(int displayIndex) {
        VSlog.d(this.TAG, "callRefeshCallBackSetBrightness display index " + displayIndex);
        this.mCurrentBacklightDisplay = displayIndex;
        if (this.mFrameCallback == null) {
            this.mFrameCallback = new Choreographer.FrameCallback() { // from class: com.android.server.display.brightness.VivoSurfaceControlBrightness.3
                @Override // android.view.Choreographer.FrameCallback
                public void doFrame(long frameTimeNanos) {
                    int brightness;
                    if (VivoSurfaceControlBrightness.this.lastFrameTimeNanos != frameTimeNanos) {
                        try {
                            VivoSurfaceControlBrightness.this.lastFrameTimeNanos = frameTimeNanos;
                            if (VivoSurfaceControlBrightness.this.mReadyToExitHbmState && !VivoSurfaceControlBrightness.this.getBacklightQueueEmptyState(VivoSurfaceControlBrightness.this.mCurrentBacklightDisplay) && (brightness = VivoSurfaceControlBrightness.this.getBacklightQueueElement(VivoSurfaceControlBrightness.this.mCurrentBacklightDisplay)) > 0) {
                                VSlog.d(VivoSurfaceControlBrightness.this.TAG, "RefeshCallBack " + frameTimeNanos + ", set brightness " + brightness);
                                VivoSurfaceControlBrightness.this.sendSetBrightness(VivoSurfaceControlBrightness.this.mDisplayTokenArray[VivoSurfaceControlBrightness.this.mCurrentBacklightDisplay], VivoSurfaceControlBrightness.this.mCurrentBacklightDisplay, brightness);
                            }
                        } catch (Exception e) {
                            VivoLcmUtils.printStackTrace(e);
                        }
                    }
                    if (VivoSurfaceControlBrightness.this.mReadyToExitHbmState && !VivoSurfaceControlBrightness.this.getBacklightQueueEmptyState(VivoSurfaceControlBrightness.this.mCurrentBacklightDisplay)) {
                        Choreographer.getInstance().postFrameCallback(VivoSurfaceControlBrightness.this.mFrameCallback);
                    }
                }
            };
        }
        if (!getBacklightQueueEmptyState(this.mCurrentBacklightDisplay)) {
            Choreographer.getInstance().postFrameCallback(this.mFrameCallback);
        }
    }

    private boolean handleSetBrightness(int brightness, int displayIndex) {
        this.brightnessModeNormal.setBrightness(brightness);
        return processUpdateBacklight(displayIndex);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendSetBrightness(IBinder displayToken, int displayIndex, int brightness) {
        VivoBrightness.getInstance();
        VivoBrightness.onBrightnessChanged(displayIndex, brightness);
        Message message = this.mVivoSurfacecontrolBrightnessHandler.obtainMessage();
        message.obj = displayToken;
        message.arg1 = brightness;
        message.arg2 = displayIndex;
        message.what = 3;
        this.mVivoSurfacecontrolBrightnessHandler.sendMessage(message);
    }

    public boolean setBrightness(IBinder displayToken, int displayIndex, int brightness) {
        if (this.mVivoSurfacecontrolBrightnessHandler == null) {
            VSlog.d(this.TAG, "mVivoSurfacecontrolBrightnessHandler is null");
            return false;
        }
        int tempIndex = displayIndex != 0 ? 1 : 0;
        if (displayToken != this.mDisplayTokenArray[tempIndex]) {
            this.mDisplayTokenArray[tempIndex] = displayToken;
        }
        if (brightness == 0) {
            clearAllMsg();
            resetBrightnessState();
            VSlog.d(this.TAG, "Brightness is set to 0, reset state.");
        }
        checkExitHbmState(displayIndex);
        processBrightnessDuringExitHbmState(brightness, tempIndex);
        if (this.mReadyToExitHbmState) {
            synchronized (this.mCacheBrightnessQueueLock) {
                if (tempIndex == 0) {
                    this.mBacklightQueueDefault.offer(Integer.valueOf(brightness));
                } else {
                    this.mBacklightQueueSecondary.offer(Integer.valueOf(brightness));
                }
            }
            return true;
        }
        sendSetBrightness(displayToken, tempIndex, brightness);
        return true;
    }

    private int getHbmBrightnessBound(int display) {
        this.mSre = VivoLcmSre.getExistInstance();
        if (this.mSre != null) {
            return this.mSre.getHbmBrightnessBound(display);
        }
        return 1700;
    }

    public void registerSurfacecontrolProxy(IBinder iBinder, boolean z) {
        this.mDisplayTokenArray[!z ? 1 : 0] = iBinder;
    }

    private void startSurfaceControlBrightnessThread() {
        this.mVivoSurfacecontrolBrightnessThread = new HandlerThread(this.TAG);
        if (this.mVivoSurfacecontrolBrightnessThread != null) {
            this.mVivoSurfacecontrolBrightnessThread.start();
            this.mVivoSurfacecontrolBrightnessHandler = new VivoSurfacecontrolBrightnessHandler(this.mVivoSurfacecontrolBrightnessThread.getLooper());
        }
    }

    private void stopSurfaceControlBrightnessThread() {
        if (this.mVivoSurfacecontrolBrightnessThread != null) {
            this.mVivoSurfacecontrolBrightnessThread.quitSafely();
            try {
                this.mVivoSurfacecontrolBrightnessThread.join();
            } catch (InterruptedException e) {
                VSlog.e(this.TAG, "InterruptedException:", e);
            }
            this.mVivoSurfacecontrolBrightnessThread = null;
        }
    }

    private class VivoSurfacecontrolBrightnessHandler extends Handler {
        public VivoSurfacecontrolBrightnessHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoSurfaceControlBrightness.this.handleSetHbmBrightness(0, msg);
                    break;
                case 2:
                    VivoSurfaceControlBrightness.this.handleSetHbmBrightness(1, msg);
                    break;
                case 3:
                    VivoSurfaceControlBrightness.this.handleSetBrightness(msg);
                    break;
                case 4:
                    VivoSurfaceControlBrightness.this.handleHdrChange(msg);
                    break;
            }
        }
    }

    private boolean getXdrSurpportState(int displayIndex) {
        if ((displayIndex == 0 && (LcmFeature.mSupportXdrPhoto || LcmFeature.mSurpportVivoSmoothBrightness)) || (displayIndex == 1 && LcmFeature.mSupportXdrPhotoFoldable)) {
            return true;
        }
        return false;
    }

    private boolean processUpdateBacklight(int displayIndex) {
        if (getXdrSurpportState(displayIndex)) {
            return updateXdrBacklight(displayIndex);
        }
        return updateBacklight(displayIndex);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleSetHbmBrightness(int displayIndex, Message msg) {
        boolean hbmState = ((Boolean) msg.obj).booleanValue();
        int brightnessValue = msg.arg1;
        setDisplayHbmState(displayIndex, hbmState);
        setDisplayHbmLevel(displayIndex, brightnessValue);
        boolean setState = processUpdateBacklight(displayIndex);
        if (!hbmState) {
            callRefeshCallBackSetBrightness(displayIndex);
        }
        return setState;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleSetBrightness(Message msg) {
        int brightnessValue = msg.arg1;
        this.mCurrentDisplayIndex = msg.arg2;
        this.brightnessModeNormal.setBrightness(brightnessValue);
        return processUpdateBacklight(this.mCurrentDisplayIndex);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleHdrChange(Message msg) {
        boolean hdrStatus = ((Boolean) msg.obj).booleanValue();
        if (this.brightnessModeHdr.getState() && !hdrStatus && this.mSre != null && LcmProperty.mIsTft) {
            this.mSre.notifyHdrRemapToHbmForLcd(0, 0);
        }
        this.brightnessModeHdr.setState(hdrStatus);
        return processUpdateBacklight(this.mCurrentDisplayIndex);
    }

    private boolean lcmBacklightLevelNeedUpdate(int displayIndex, float backlight, int sdrBacklightLevel, int backlightLevel) {
        if (displayIndex < 0 || displayIndex >= 2) {
            VSlog.d(this.TAG, "Invalid display index  " + displayIndex);
            return false;
        }
        if (backlightLevel == mCurrentBacklightLevel[displayIndex] && mCurrentSdrBacklightLevel[displayIndex] == sdrBacklightLevel) {
            VSlog.d(this.TAG, "Backlight level is already set to  " + backlightLevel + ", sdr " + sdrBacklightLevel);
            return false;
        }
        return true;
    }

    private float checkAndSetValue(float inputValue, float downLimit, float upLimit) {
        if (inputValue < downLimit) {
            VSlog.d(this.TAG, "Value " + inputValue + " is invalid, return value " + downLimit);
            return downLimit;
        }
        if (inputValue > upLimit) {
            VSlog.d(this.TAG, "Value " + inputValue + " is invalid, return value " + upLimit);
            return upLimit;
        }
        return inputValue;
    }

    private boolean updateSurfaceControlBrightness(int displayIndex, float inputSdrBacklight, float inputBacklight, int sdrBacklightLevel, int backlightLevel) {
        float sdrBacklight = checkAndSetValue(inputSdrBacklight, 0.0f, 1.0f);
        float backlight = checkAndSetValue(inputBacklight, 0.0f, 1.0f);
        if (!lcmBacklightLevelNeedUpdate(displayIndex, backlight, sdrBacklightLevel, backlightLevel)) {
            return false;
        }
        float sdrNits = LcmSensorManager.lcm2nit(sdrBacklightLevel);
        LcmSensorManager.lcm2nit(backlightLevel);
        try {
            VSlog.d(this.TAG, "updateSurfaceControlBrightness, sdrBacklight " + sdrBacklight + ", sdr nit " + sdrNits + ", backlight " + backlight + ", nit  " + sdrNits + "@" + this.mDisplayTokenArray[displayIndex]);
            SurfaceControl.setDisplayBrightness(this.mDisplayTokenArray[displayIndex], sdrBacklight, sdrNits, backlight, sdrNits);
            mCurrentSdrBacklightLevel[displayIndex] = sdrBacklightLevel;
            mCurrentBacklightLevel[displayIndex] = backlightLevel;
            if (!LcmFeature.mSupportBrUnifiedMapping) {
                this.mCurNits = (int) sdrNits;
                if (this.mCurNits != this.mLastNits) {
                    this.mLastNits = this.mCurNits;
                    long curTime = System.currentTimeMillis();
                    if (this.mVivoSurfacecontrolBrightnessHandler != null) {
                        this.mVivoSurfacecontrolBrightnessHandler.removeCallbacks(this.mNitReportRun);
                        if (Math.abs(curTime - this.mLastTime) <= 500) {
                            this.mVivoSurfacecontrolBrightnessHandler.postDelayed(this.mNitReportRun, 500L);
                            return true;
                        }
                        this.mLastTime = curTime;
                        this.mVivoSurfacecontrolBrightnessHandler.postDelayed(this.mNitReportRun, 0L);
                        return true;
                    }
                    VSlog.e(this.TAG, "mVivoSurfacecontrolBrightnessHandler is null!");
                    return true;
                }
                return true;
            }
            return true;
        } catch (Exception e) {
            VSlog.d(this.TAG, "Failed to set brightness value: " + sdrBacklight + ", " + backlight);
            return false;
        }
    }

    private void sleepTime(int miliSecond) throws InterruptedException {
        try {
            Thread.sleep(miliSecond);
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
    }

    private boolean updateXdrBacklight(int displayIndex) throws InterruptedException {
        int hdrBacklightLevel;
        int backlightLevel;
        float backlight;
        float f = this.mTransitionPoint - 0.1f;
        int maxHardwareBrightness = getMaxHardwareBrightness();
        int sdrBacklightLevel = this.brightnessModeNormal.getBrightness();
        float sdrBacklight = sdrBacklightLevel / maxHardwareBrightness;
        int backlightLevel2 = sdrBacklightLevel;
        if (LcmFeature.mSupportVSmoothBrightness || this.MAX_BRIGHTNESS_LEVEL_FOR_16K == maxHardwareBrightness) {
            backlightLevel2 = sdrBacklightLevel / 8;
        }
        float backlight2 = backlightLevel2 / this.mHbmMaxBrightness;
        if (this.brightnessModeHdr.getState() && this.mHdr10PlusRemap != null) {
            Map<Boolean, Integer> map = this.mHdr10PlusRemap.hdrMapBrightness(sdrBacklightLevel);
            if (map != null && map.keySet().iterator().hasNext()) {
                boolean mapKey = map.keySet().iterator().next().booleanValue();
                int hdrBacklightLevel2 = map.get(Boolean.valueOf(mapKey)).intValue();
                backlightLevel2 = hdrBacklightLevel2;
                if (mapKey) {
                    backlight2 = backlightLevel2 / this.mHbmMaxBrightness;
                } else {
                    backlight2 = backlightLevel2 / maxHardwareBrightness;
                }
                hdrBacklightLevel = hdrBacklightLevel2;
            } else {
                VSlog.d(this.TAG, "updateXdrBacklight, HDR error, sdr brightness " + sdrBacklightLevel);
                hdrBacklightLevel = 0;
            }
        } else {
            hdrBacklightLevel = 0;
        }
        if (!getDisplayHbmState(displayIndex)) {
            backlightLevel = backlightLevel2;
            backlight = backlight2;
        } else {
            int hbmBacklightLevel = getDisplayHbmLevel(displayIndex);
            int backlightLevel3 = hdrBacklightLevel > hbmBacklightLevel ? hdrBacklightLevel : hbmBacklightLevel;
            float backlight3 = backlightLevel3 / this.mHbmMaxBrightness;
            backlightLevel = backlightLevel3;
            backlight = backlight3;
        }
        if (backlight > this.mTransitionPoint) {
            if (!mWritingBacklightLevel) {
                mWritingBacklightLevel = true;
                if (sdrBacklightLevel != maxHardwareBrightness && updateSurfaceControlBrightness(displayIndex, 1.0f, this.mTransitionPoint - 0.1f, maxHardwareBrightness, (int) this.mMaxNormalBacklightLevel)) {
                    sleepTime(mXdrNormalSwitchToHbmTime);
                }
                LcmSensorManager.notifyHBMState(true);
                VSlog.d(this.TAG, "notifyHBMState to true.");
            }
            if (this.brightnessModeHdr.getState() && !getDisplayHbmState(displayIndex)) {
                LcmSensorManager.notifyHBMState(false);
                VSlog.d(this.TAG, "HBM state is false. notifyHBMState to false.");
            }
        } else if (mWritingBacklightLevel) {
            mWritingBacklightLevel = false;
            if (backlight > 0.0f) {
                if (this.mVivoRefreshRatePolicyService == null) {
                    this.mVivoRefreshRatePolicyService = VivoRefreshRatePolicyService.getExistInstance();
                }
                if (this.mVivoRefreshRatePolicyService != null) {
                    VSlog.d(this.TAG, "request min fps 60.");
                    this.mVivoRefreshRatePolicyService.requestMinFps("60", 2000);
                }
                if (updateSurfaceControlBrightness(displayIndex, 1.0f, this.mTransitionPoint - 0.1f, maxHardwareBrightness, (int) this.mMaxNormalBacklightLevel)) {
                    sleepTime(mXdrNormalSwitchToHbmTime);
                }
            }
            LcmSensorManager.notifyHBMState(false);
            VSlog.d(this.TAG, "notifyHBMState to false.");
        }
        updateSurfaceControlBrightness(displayIndex, sdrBacklight, backlight, sdrBacklightLevel, backlightLevel);
        AppHdrController appHdrController = AppHdrController.getInstance();
        if (appHdrController != null && !appHdrController.isHdrVideoStage()) {
            appHdrController.setCurLcmNit((int) SensorConfig.lcm2nit(backlightLevel));
        }
        return true;
    }

    private boolean updateBacklight(int displayIndex) throws InterruptedException {
        int displayBacklightLevel;
        int displayBacklightLevel2 = this.brightnessModeNormal.getBrightness();
        int maxHardwareBrightness = getMaxHardwareBrightness();
        if (this.mSre == null) {
            this.mSre = VivoLcmSre.getExistInstance();
        }
        if (this.brightnessModeHdr.getState() && this.mHdr10PlusRemap != null) {
            Map<Boolean, Integer> map = this.mHdr10PlusRemap.hdrMapBrightness(displayBacklightLevel2);
            if (map != null && map.keySet().iterator().hasNext()) {
                boolean mapKey = map.keySet().iterator().next().booleanValue();
                displayBacklightLevel2 = map.get(Boolean.valueOf(mapKey)).intValue();
                VSlog.d(this.TAG, "HDR remap level " + displayBacklightLevel2 + ", high brightness state " + mapKey);
                if (this.mSre != null && LcmProperty.mIsTft && mapKey && !LcmFeature.mSupportHbmBlLvl) {
                    this.mSre.notifyHdrRemapToHbmForLcd(displayIndex, displayBacklightLevel2);
                    return true;
                }
            } else {
                VSlog.d(this.TAG, "HDR error, sdr brightness " + displayBacklightLevel2);
            }
        }
        if (!getDisplayHbmState(displayIndex)) {
            displayBacklightLevel = displayBacklightLevel2;
        } else {
            int hbmBacklightLevel = getDisplayHbmLevel(displayIndex);
            displayBacklightLevel = displayBacklightLevel2 > hbmBacklightLevel ? displayBacklightLevel2 : hbmBacklightLevel;
        }
        if (displayBacklightLevel > maxHardwareBrightness) {
            if (!mWritingBacklightLevel) {
                mWritingBacklightLevel = true;
                updateSurfaceControlBrightness(displayIndex, 1.0f, 1.0f, maxHardwareBrightness, (int) this.mMaxNormalBacklightLevel);
                VSlog.d(this.TAG, "backlight 1.0, 1.0, backlight level " + maxHardwareBrightness);
                sleepTime(17);
                if (this.mSre != null && displayIndex == 0) {
                    this.mSre.readyToHbmBrightness(displayIndex);
                }
            }
            if (this.mSre != null) {
                this.mSre.updateBlLevelToLcm(displayIndex, displayBacklightLevel);
            }
        } else {
            float backlight = displayBacklightLevel / maxHardwareBrightness;
            if (mWritingBacklightLevel) {
                mWritingBacklightLevel = false;
                if (this.mSre != null && displayBacklightLevel > 0) {
                    this.mSre.readyToNormalBrightness(displayIndex);
                }
            }
            updateSurfaceControlBrightness(displayIndex, backlight, backlight, displayBacklightLevel, displayBacklightLevel);
        }
        return true;
    }
}
