package com.android.server.display.brightness;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import com.android.server.display.brightness.VivoLcmBrightness;
import com.android.server.display.brightness.sre.VivoLcmSre;
import com.android.server.display.color.displayenhance.DisplayEnhanceIrisConfig;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.util.Map;
import java.util.Vector;
import org.json.JSONArray;
import org.json.JSONException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoIrisBrightness extends VivoLcmBrightness {
    private static final int COLOR_GAMUT_DEFAULT = 13;
    private static final int COLOR_GAMUT_P3 = 16;
    private static final int COLOR_GAMUT_SRGB = 4;
    private static final int DC_BRIGHTNESS_MODE = 1;
    private static final int DISABLE_FIXED_MODE_FOR_DC = 10002;
    private static final int DISABLE_FIXED_MODE_FOR_SMOOTH = 10001;
    private static final int ENABLE_FIXED_MODE = 10000;
    private static final int HBM_BRIGHTNESS_MODE = 3;
    private static final int INVALID_BRIGHTNESS_MODE = -1;
    private static final int IRIS_CM_COLOR_GAMUT = 516;
    private static final int IRIS_DISPLAY_BRIGHTNESS = 514;
    private static final int IRIS_PANEL_CALIBRATION = 515;
    private static final int MSG_HBM_CHANGE = 11;
    private static final int MSG_HDR_CHANGE = 12;
    private static final int MSG_SET_BRIGHTNESS = 1;
    private static final int MSG_SET_DC_STATE = 8;
    private static final int MSG_SET_IRIS_BRIGHTNESS = 2;
    private static final int MSG_SET_IRIS_BRIGHTNESS_V2 = 3;
    private static final int MSG_SET_IRIS_STATE_FOR_UD = 9;
    private static final int MSG_SET_SMOOTH_STATE = 10;
    private static final int SMOOTH_BRIGHTNESS_MODE = 0;
    private static final int UD_BRIGHTNESS_MODE = 2;
    private static final String VIVO_IRIS_ENTER_UD = "vivo_iris_enter_ud";
    private static final String VIVO_IRIS_EXIT_UD = "vivo_iris_exit_ud";
    private static final String VIVO_IRIS_SMOOTH_RBIGHTNESS_ENABLED = "vivo_iris_smooth_brightness_enabled";
    private static final String VIVO_IRIS_TUNNING_MODE_ENABLED = "vivo_iris_tunning_mode_enabled";
    private static final String VIVO_SET_IRIS_BRIGHTNESS = "vivo_set_iris_brightness";
    private Context mContext;
    private static int mCurSmoothBrightness = 0;
    private static int IRIS_SMOOTH_DIMMING_TIMEOUT = 2500;
    private static int IRIS_HBM_DIMMING_TIMEOUT = 600;
    private static volatile VivoIrisBrightness mVivoIrisBrightness = null;
    private static DisplayEnhanceIrisConfig mIrisConfig = null;
    private boolean mEnablePanelCali = false;
    private Vector<Integer> mIris2LcmMap = new Vector<>(0);
    private Vector<Integer> mLcm2IrisMap = new Vector<>(0);
    private int mMaxIrisBrightness = 16383;
    private int mMaxLcmBrightness = 4095;
    private int mMaxSreHbmValidLight = 15037;
    private ContentObserver mContentObserver = null;
    private final Object mIrisLock = new Object();
    private int mCurBrightnessMode = -1;
    private int mRawBrightnessMode = -1;
    private HandlerThread mHandlerThread = null;
    private Handler mIrisHandler = null;
    private VivoLcmBrightness.LightConfig mSreHbmConfig = null;
    private VivoLcmBrightness.LightConfig mHdrConfig = null;
    private VivoLcmBrightness.LightConfig mBacklightConfig = null;
    private VivoLcmBrightness.FinalConfig mFinalConfig = null;
    private VivoLcmBrightness.ModeConfig mSmoothConfig = null;
    private VivoLcmBrightness.ModeConfig mDcConfig = null;
    private final Object mSmoothDimmingLock = new Object();
    private final Object mHbmDimmingLock = new Object();
    private VivoLcmSre mSre = null;

    private VivoIrisBrightness(Context context, DisplayEnhanceIrisConfig irisConfig) throws JSONException {
        this.TAG = "VivoIrisBrightness";
        this.mContext = context;
        mIrisConfig = irisConfig;
        VSlog.d(this.TAG, "create VivoIrisBrightness");
        initIrisBrightnessContext();
    }

    public static VivoIrisBrightness getInstance(Context context, DisplayEnhanceIrisConfig irisConfig) {
        if (mVivoIrisBrightness == null && irisConfig != null) {
            synchronized (VivoIrisBrightness.class) {
                if (mVivoIrisBrightness == null) {
                    mVivoIrisBrightness = new VivoIrisBrightness(context, irisConfig);
                }
            }
        }
        return mVivoIrisBrightness;
    }

    public static synchronized VivoIrisBrightness getExistInstance() {
        return mVivoIrisBrightness;
    }

    public void setUp(int userHandle) {
        if (DEBUG) {
            VSlog.d(this.TAG, "setUp : " + userHandle);
        }
    }

    public void tearDown() {
        if (DEBUG) {
            VSlog.d(this.TAG, "tearDown");
        }
        if (this.mIrisHandler != null) {
            this.mIrisHandler.removeMessages(1);
            this.mIrisHandler.removeMessages(2);
            this.mIrisHandler.removeMessages(3);
        }
    }

    public void onStartUser(int userHandle) {
        if (DEBUG) {
            VSlog.d(this.TAG, "onStartUser : " + userHandle);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setColorGamutMode(int mode) {
        if (getColorGamutMode() == mode) {
            return;
        }
        if (DEBUG) {
            VSlog.d(this.TAG, "setColorGamutMode : " + mode);
        }
        int[] colorGameMode = {mode};
        mIrisConfig.irisConfigureSet(516, colorGameMode, colorGameMode.length);
    }

    public int getColorGamutMode() {
        int[] colorGameMode = {-1};
        mIrisConfig.irisConfigureGet(516, colorGameMode, colorGameMode.length);
        if (DEBUG) {
            VSlog.d(this.TAG, "getColorGamutMode :" + colorGameMode[0]);
        }
        return colorGameMode[0];
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setPanelCalibrationState(boolean z) {
        this.mEnablePanelCali = z;
        int[] iArr = {z ? 1 : 0};
        if (DEBUG) {
            VSlog.d(this.TAG, "setPanelCalibrationState : " + iArr[0]);
        }
        mIrisConfig.irisConfigureSet(515, iArr, iArr.length);
    }

    public boolean getPanelCalibrationState() {
        int[] state = new int[1];
        mIrisConfig.irisConfigureGet(515, state, state.length);
        if (DEBUG) {
            VSlog.d(this.TAG, "getPanelCalibrationState :" + state[0]);
        }
        return state[0] != 0;
    }

    public static boolean getSupportSmoothBrightness() {
        return LcmFeature.mSupportSmoothBrightness;
    }

    private void initIrisBrightnessContext() throws JSONException {
        VSlog.d(this.TAG, "initIrisBrightnessContext");
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.brightness.VivoIrisBrightness.1
                /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                /* JADX WARN: Removed duplicated region for block: B:28:0x006f  */
                @Override // android.database.ContentObserver
                /*
                    Code decompiled incorrectly, please refer to instructions dump.
                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                */
                public void onChange(boolean r11, android.net.Uri r12) throws java.lang.NumberFormatException {
                    /*
                        Method dump skipped, instructions count: 312
                        To view this dump change 'Code comments level' option to 'DEBUG'
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.brightness.VivoIrisBrightness.AnonymousClass1.onChange(boolean, android.net.Uri):void");
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_SET_IRIS_BRIGHTNESS), false, this.mContentObserver, -2);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_IRIS_ENTER_UD), false, this.mContentObserver, -2);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_IRIS_EXIT_UD), false, this.mContentObserver, -2);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_IRIS_SMOOTH_RBIGHTNESS_ENABLED), false, this.mContentObserver, -2);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_IRIS_TUNNING_MODE_ENABLED), false, this.mContentObserver, -2);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_IRIS_TUNNING_MODE_ENABLED, 0, -2);
        this.mSreHbmConfig = new VivoLcmBrightness.LightConfig();
        this.mSreHbmConfig.mEnable = LcmFeature.mSupportHbmBlLvl;
        this.mHdrConfig = new VivoLcmBrightness.LightConfig();
        this.mHdrConfig.mEnable = LcmFeature.mSupportHdrRemap;
        this.mBacklightConfig = new VivoLcmBrightness.LightConfig();
        this.mFinalConfig = new VivoLcmBrightness.FinalConfig();
        this.mSmoothConfig = new VivoLcmBrightness.ModeConfig();
        this.mDcConfig = new VivoLcmBrightness.ModeConfig();
        this.mCurBrightnessMode = isSettingsSmoothBrightnessEnabled() ? 0 : -1;
        this.mRawBrightnessMode = isSettingsSmoothBrightnessEnabled() ? 0 : -1;
        initIris2LcmMap();
        initLcm2IrisMap();
        setBl16kEnabled(1);
        startIrisBrightnessThread();
    }

    private void deInitIrisBrightnessContext() {
        if (this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
            this.mContentObserver = null;
        }
    }

    private void startIrisBrightnessThread() {
        this.mHandlerThread = new HandlerThread("VivoIrisBrightness", -4);
        if (this.mHandlerThread != null) {
            this.mHandlerThread.start();
            this.mIrisHandler = new IrisHandler(this.mHandlerThread.getLooper());
        }
    }

    private void stopIrisBrightnessThread() {
        if (this.mHandlerThread != null) {
            this.mHandlerThread.quitSafely();
            try {
                this.mHandlerThread.join();
            } catch (InterruptedException e) {
                VSlog.e(this.TAG, "InterruptedException:", e);
            }
            this.mHandlerThread = null;
        }
    }

    private void initIris2LcmMap() throws JSONException {
        JSONArray acIris2LcmMap = VivoLcmUtils.getLcmConfigTable(LcmContext.LCM_IRIS_BRIGHTNESS_PATH, "Iris2LcmMap", true);
        if (acIris2LcmMap != null && acIris2LcmMap.length() > 0) {
            this.mMaxIrisBrightness = acIris2LcmMap.length() - 1;
            for (int i = 0; i < acIris2LcmMap.length(); i++) {
                try {
                    this.mIris2LcmMap.add(Integer.valueOf(acIris2LcmMap.getString(i)));
                } catch (JSONException e) {
                    VSlog.e(this.TAG, "Failed to parse conf file,got exception:" + e);
                }
            }
        } else {
            useDefaultIris2LcmMap();
        }
        this.mMaxIrisBrightness = this.mIris2LcmMap.size() - 1;
        if (DEBUG) {
            VSlog.d(this.TAG, "initIris2LcmMap mMaxIrisBrightness=" + this.mMaxIrisBrightness);
        }
    }

    private void useDefaultIris2LcmMap() {
        for (int i = 0; i < 4096; i++) {
            for (int j = 0; j < 4; j++) {
                this.mIris2LcmMap.add(Integer.valueOf((i * 4) + j));
            }
        }
        if (DEBUG) {
            VSlog.d(this.TAG, "useDefaultIris2LcmMap");
        }
    }

    private void initLcm2IrisMap() throws JSONException {
        JSONArray acLcm2IrisMap = VivoLcmUtils.getLcmConfigTable(LcmContext.LCM_IRIS_BRIGHTNESS_PATH, "Lcm2IrisMap", true);
        if (acLcm2IrisMap != null && acLcm2IrisMap.length() > 0) {
            this.mMaxLcmBrightness = acLcm2IrisMap.length() - 1;
            for (int i = 0; i < acLcm2IrisMap.length(); i++) {
                try {
                    this.mLcm2IrisMap.add(Integer.valueOf(acLcm2IrisMap.getString(i)));
                } catch (JSONException e) {
                    VSlog.e(this.TAG, "Failed to parse conf file,got exception:" + e);
                }
            }
        } else {
            useDefaultLcm2IrisMap();
        }
        this.mMaxLcmBrightness = this.mLcm2IrisMap.size() - 1;
        if (DEBUG) {
            VSlog.d(this.TAG, "initLcm2IrisMap mMaxLcmBrightness=" + this.mMaxLcmBrightness);
        }
    }

    private void useDefaultLcm2IrisMap() {
        for (int i = 0; i < 4096; i++) {
            this.mLcm2IrisMap.add(Integer.valueOf(i * 4));
        }
        if (DEBUG) {
            VSlog.d(this.TAG, "useDefaultLcm2IrisMap");
        }
    }

    private final class IrisHandler extends Handler {
        public IrisHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoIrisBrightness.this.handleSetBrightness(msg);
                    break;
                case 2:
                    VivoIrisBrightness.this.handleSetIrisBrightness(msg);
                    break;
                case 3:
                    VivoIrisBrightness.this.handleSetIrisBrightnessV2(msg);
                    break;
                case 8:
                    VivoIrisBrightness.this.handleSetDcState(msg);
                    break;
                case 9:
                    VivoIrisBrightness.this.handleSetIrisStateForUd(msg);
                    break;
                case 10:
                    VivoIrisBrightness.this.handleSetSmoothState(msg);
                    break;
                case 11:
                    VivoIrisBrightness.this.handleHbmChange(msg);
                    break;
                case 12:
                    VivoIrisBrightness.this.handleHdrChange(msg);
                    break;
            }
        }
    }

    private void notifyDimming() {
        synchronized (this.mSmoothDimmingLock) {
            this.mSmoothDimmingLock.notifyAll();
        }
        synchronized (this.mHbmDimmingLock) {
            this.mHbmDimmingLock.notifyAll();
        }
    }

    @Override // com.android.server.display.brightness.VivoLcmBrightness
    public void onHdrChange(boolean bIsHdr) {
        VSlog.d(this.TAG, "onHdrChange bIsHdr=" + bIsHdr);
        Message message = this.mIrisHandler.obtainMessage();
        message.obj = Boolean.valueOf(bIsHdr);
        message.what = 12;
        this.mIrisHandler.sendMessage(message);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleHdrChange(Message msg) {
        this.mHdrConfig.mState = ((Boolean) msg.obj).booleanValue();
        this.mHdrConfig.configBrightness = this.mBacklightConfig.configBrightness;
        VSlog.d(this.TAG, "hanleHdrChange  mState=" + this.mHdrConfig.mState + " configBrightness=" + this.mHdrConfig.configBrightness);
        return __updateBrightness();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSettingsSmoothBrightnessEnabled() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_IRIS_SMOOTH_RBIGHTNESS_ENABLED, 1, -2) != 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSettingsTunningModeEnabled() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_IRIS_TUNNING_MODE_ENABLED, 0, -2) != 0;
    }

    public synchronized int mapToLcmBrightness(int brightness) {
        if (LcmFeature.mSupportSmoothBrightness && brightness >= 0 && brightness <= this.mMaxIrisBrightness) {
            int iLcmBrightness = this.mIris2LcmMap.get(brightness).intValue();
            if (DEBUG) {
                VSlog.d(this.TAG, "mapToLcmBrightness brightness=" + brightness + " ==> " + iLcmBrightness);
            }
            return iLcmBrightness;
        }
        VSlog.e(this.TAG, "mapToLcmBrightness: invalid brightness=" + brightness + " mMaxIrisBrightness=" + this.mMaxIrisBrightness);
        return -1;
    }

    public synchronized int mapToIrisBrightness(int brightness) {
        if (LcmFeature.mSupportSmoothBrightness && brightness >= 0 && brightness <= this.mMaxLcmBrightness) {
            int iIrisBrightness = this.mLcm2IrisMap.get(brightness).intValue();
            if (DEBUG) {
                VSlog.d(this.TAG, "mapToIrisBrightness brightness=" + brightness + " ==> " + iIrisBrightness);
            }
            return iIrisBrightness;
        }
        VSlog.e(this.TAG, "mapToIrisBrightness: invalid brightness=" + brightness + " mMaxLcmBrightness=" + this.mMaxLcmBrightness);
        return -1;
    }

    private void clearHbmChange() {
        notifyDimming();
        if (this.mIrisHandler != null) {
            this.mIrisHandler.removeMessages(11);
        }
    }

    @Override // com.android.server.display.brightness.VivoLcmBrightness
    public boolean setBrightness(int brightness) {
        if (DEBUG) {
            VSlog.d(this.TAG, "setBrightness brightness=" + brightness);
        }
        if (!LcmFeature.mSupportSmoothBrightness || this.mBacklightConfig == null || !this.mBacklightConfig.mEnable) {
            return false;
        }
        if (brightness == 0) {
            clearHbmChange();
        }
        Message message = this.mIrisHandler.obtainMessage();
        message.arg1 = brightness;
        message.what = 1;
        this.mIrisHandler.sendMessage(message);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleSetBrightness(Message msg) {
        int brightness = msg.arg1;
        if (DEBUG) {
            VSlog.d(this.TAG, "handleSetBrightness brightness=" + brightness);
        }
        if (brightness == 0) {
            if (this.mBacklightConfig.mState) {
                this.mBacklightConfig.mState = false;
                this.mBacklightConfig.mChangeState = true;
            } else if (this.mBacklightConfig.mChangeState) {
                this.mBacklightConfig.mChangeState = false;
            }
            if (this.mSreHbmConfig.mState) {
                this.mSreHbmConfig.mState = false;
                this.mSreHbmConfig.configBrightness = 0;
            }
        } else if (!this.mBacklightConfig.mState) {
            this.mBacklightConfig.mState = true;
            this.mBacklightConfig.mChangeState = false;
        } else if (this.mBacklightConfig.mChangeState) {
            this.mBacklightConfig.mChangeState = false;
        }
        this.mBacklightConfig.configBrightness = brightness;
        return __updateBrightness();
    }

    private boolean __updateBrightness() {
        if (this.mSreHbmConfig.mEnable) {
            updateSreHbm();
        }
        if (this.mHdrConfig.mEnable) {
            updateHdr10pMap();
        }
        if (this.mSmoothConfig.mEnable) {
            updateSmooth();
        }
        if (this.mDcConfig.mEnable) {
            updateDc();
        }
        boolean bStatus = _updateBrightness();
        return bStatus;
    }

    private boolean updateSreHbm() {
        if (this.mSreHbmConfig.mState) {
            this.mSreHbmConfig.set2kBrightness = this.mSreHbmConfig.configBrightness;
            this.mSreHbmConfig.mIsHbmOn = true;
        } else {
            this.mSreHbmConfig.set16kBrightness = 0;
            this.mSreHbmConfig.mIsHbmOn = false;
        }
        return true;
    }

    private boolean updateHdr10pMap() {
        if (this.mHdrConfig.mState) {
            int factor = this.mMaxIrisBrightness / this.mMaxLcmBrightness;
            this.mHdrConfig.set16kBrightness = this.mBacklightConfig.configBrightness;
            VSlog.d(this.TAG, "updateHdr10pMap set16kBrightness=" + this.mHdrConfig.set16kBrightness + " factor=" + factor);
            Map<Boolean, Integer> map = this.mHdr10PlusRemap.hdrMapBrightness(this.mHdrConfig.set16kBrightness / factor);
            if (map != null && map.keySet().iterator().hasNext()) {
                this.mHdrConfig.mIsHbmOn = map.keySet().iterator().next().booleanValue();
                this.mHdrConfig.set2kBrightness = map.get(Boolean.valueOf(this.mHdrConfig.mIsHbmOn)).intValue();
                if (!this.mHdrConfig.mIsHbmOn) {
                    this.mHdrConfig.set16kBrightness = this.mHdrConfig.set2kBrightness * factor;
                }
            } else {
                VSlog.d(this.TAG, "updateHdr10pMap hdrMapBrightness error, configBrightness=" + this.mBacklightConfig.configBrightness);
                return false;
            }
        } else {
            this.mHdrConfig.mIsHbmOn = false;
            this.mHdrConfig.set16kBrightness = 0;
        }
        return true;
    }

    private boolean updateSmooth() {
        if (this.mSmoothConfig.mState) {
            this.mSmoothConfig.set16kBrightness = this.mSmoothConfig.configBrightness;
        } else {
            this.mSmoothConfig.set2kBrightness = this.mSmoothConfig.configBrightness;
        }
        return true;
    }

    private boolean updateDc() {
        if (this.mDcConfig.mState) {
            this.mDcConfig.set16kBrightness = this.mDcConfig.configBrightness;
        } else {
            this.mDcConfig.set2kBrightness = this.mDcConfig.configBrightness;
        }
        return true;
    }

    private boolean updateFinalConfig() {
        boolean bLastIsHbmOn = this.mFinalConfig.mIsHbmOn;
        int iLastBrightnessMode = this.mCurBrightnessMode;
        int iLast2kBrightness = this.mFinalConfig.set2kBrightness;
        int iLast16kBrightness = this.mFinalConfig.set16kBrightness;
        this.mFinalConfig.mIsHbmOn = false;
        this.mFinalConfig.set16kBrightness = this.mBacklightConfig.configBrightness;
        this.mFinalConfig.set2kBrightness = mapToLcmBrightness(this.mBacklightConfig.configBrightness);
        if (this.mSreHbmConfig.mEnable) {
            if (this.mSreHbmConfig.mIsHbmOn && getHbmBrightnessBound(0) <= this.mFinalConfig.set16kBrightness) {
                this.mFinalConfig.mIsHbmOn = true;
                this.mFinalConfig.set2kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set2kBrightness, this.mSreHbmConfig.set2kBrightness);
            } else {
                this.mFinalConfig.set16kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set16kBrightness, this.mSreHbmConfig.set16kBrightness);
            }
        }
        if (this.mHdrConfig.mEnable) {
            if (this.mHdrConfig.mIsHbmOn) {
                this.mFinalConfig.mIsHbmOn = true;
                this.mFinalConfig.set2kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set2kBrightness, this.mHdrConfig.set2kBrightness);
            } else {
                this.mFinalConfig.set16kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set16kBrightness, this.mHdrConfig.set16kBrightness);
            }
        }
        if (bLastIsHbmOn != this.mFinalConfig.mIsHbmOn) {
            this.mFinalConfig.mChangeHbmState = true;
        }
        if (this.mSmoothConfig.mIsFingerUD || this.mDcConfig.mIsFingerUD) {
            this.mFinalConfig.mIsFingerUD = true;
        }
        if (this.mSmoothConfig.mEnable && this.mSmoothConfig.mChangeState) {
            if (this.mSmoothConfig.configBrightness < 0) {
                if (this.mSmoothConfig.mState) {
                    if (DEBUG) {
                        VSlog.d(this.TAG, "smooth curLcmBrightness=" + mapToLcmBrightness(this.mFinalConfig.set16kBrightness) + "==>iSetBrightness=" + this.mFinalConfig.set16kBrightness);
                    }
                } else {
                    int map2kBrightness = mapToLcmBrightness(this.mFinalConfig.set16kBrightness);
                    this.mFinalConfig.set2kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set2kBrightness, map2kBrightness);
                    if (DEBUG) {
                        VSlog.d(this.TAG, "smooth IrisBrightness=" + this.mFinalConfig.set16kBrightness + "==>iSetBrightness=" + this.mFinalConfig.set2kBrightness);
                    }
                }
            } else if (this.mSmoothConfig.mState) {
                this.mFinalConfig.set16kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set16kBrightness, this.mSmoothConfig.configBrightness);
            } else if (this.mSmoothConfig.mIsFingerUD) {
                this.mFinalConfig.set2kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set2kBrightness, this.mSmoothConfig.configBrightness);
            }
            if (this.mSmoothConfig.mIsFingerUD) {
                if (this.mSmoothConfig.mState) {
                    this.mCurBrightnessMode = 0;
                } else {
                    this.mCurBrightnessMode = 2;
                }
            } else if (this.mSmoothConfig.mState) {
                this.mCurBrightnessMode = 0;
                this.mRawBrightnessMode = 0;
            } else {
                VSlog.e(this.TAG, "invalid to disable smooth");
                this.mCurBrightnessMode = -1;
                this.mRawBrightnessMode = -1;
            }
            this.mSmoothConfig.mIsFingerUD = false;
            this.mSmoothConfig.mChangeState = false;
        }
        if (this.mDcConfig.mEnable && this.mDcConfig.mChangeState) {
            if (this.mDcConfig.configBrightness < 0) {
                if (this.mDcConfig.mState) {
                    if (DEBUG) {
                        VSlog.d(this.TAG, "dc curLcmBrightness=" + mapToLcmBrightness(this.mFinalConfig.set16kBrightness) + "==>iSetBrightness=" + this.mFinalConfig.set16kBrightness);
                    }
                } else {
                    int map2kBrightness2 = mapToLcmBrightness(this.mFinalConfig.set16kBrightness);
                    this.mFinalConfig.set2kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set2kBrightness, map2kBrightness2);
                    if (DEBUG) {
                        VSlog.d(this.TAG, "dc IrisBrightness=" + this.mFinalConfig.set16kBrightness + "==>iSetBrightness=" + this.mFinalConfig.set2kBrightness);
                    }
                }
            } else if (this.mDcConfig.mState) {
                this.mFinalConfig.set16kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set16kBrightness, this.mDcConfig.configBrightness);
            } else if (this.mDcConfig.mIsFingerUD) {
                this.mFinalConfig.set2kBrightness = VivoLcmUtils.getMaxVlaue(this.mFinalConfig.set2kBrightness, this.mDcConfig.configBrightness);
            }
            if (this.mDcConfig.mIsFingerUD) {
                if (this.mDcConfig.mState) {
                    this.mCurBrightnessMode = 1;
                } else {
                    this.mCurBrightnessMode = 2;
                }
            } else if (this.mDcConfig.mState) {
                this.mCurBrightnessMode = 1;
                this.mRawBrightnessMode = 1;
            } else {
                this.mCurBrightnessMode = 0;
                this.mRawBrightnessMode = 0;
            }
            this.mDcConfig.mIsFingerUD = false;
            this.mDcConfig.mChangeState = false;
        }
        VivoLcmUtils.getMinVlaue(this.mFinalConfig.set16kBrightness, this.mMaxIrisBrightness);
        VivoLcmUtils.getMinVlaue(this.mFinalConfig.set2kBrightness, this.mMaxLcmBrightness);
        if (iLastBrightnessMode != this.mCurBrightnessMode) {
            this.mFinalConfig.mChangeModeState = true;
        }
        VSlog.d(this.TAG, "updateFinalConfig mFinalConfig.mIsHbmOn=" + this.mFinalConfig.mIsHbmOn + " mHdrConfig.mIsHbmOn=" + this.mHdrConfig.mIsHbmOn + " mSreHbmConfig.mIsHbmOn=" + this.mSreHbmConfig.mIsHbmOn);
        VSlog.d(this.TAG, "updateFinalConfig 2k=" + this.mFinalConfig.set2kBrightness + " 16k=" + this.mFinalConfig.set16kBrightness + " mChangeState=" + this.mFinalConfig.mChangeState + " mChangeModeState=" + this.mFinalConfig.mChangeModeState);
        if (!this.mFinalConfig.mChangeHbmState && !this.mFinalConfig.mChangeModeState) {
            if (this.mFinalConfig.mIsHbmOn) {
                if (iLast2kBrightness == this.mFinalConfig.set2kBrightness) {
                    return false;
                }
            } else if (iLast16kBrightness == this.mFinalConfig.set16kBrightness) {
                return false;
            }
        } else {
            this.mFinalConfig.mChangeState = true;
        }
        return true;
    }

    private int getHbmBrightnessBound(int display) {
        this.mSre = VivoLcmSre.getExistInstance();
        if (this.mSre != null) {
            return this.mSre.getHbmBrightnessBound(display);
        }
        return 1700;
    }

    private boolean _updateBrightness() {
        if (!updateFinalConfig()) {
            return false;
        }
        boolean bStatus = updateBrightness();
        if (!bStatus) {
            VSlog.e(this.TAG, "updateBrightness err");
        }
        return bStatus;
    }

    private boolean updateBrightness() {
        boolean bStatus = true;
        if (this.mFinalConfig.mChangeState) {
            if (this.mFinalConfig.mChangeHbmState) {
                if (this.mFinalConfig.mIsHbmOn) {
                    onHbmOn();
                    if (1 == 0) {
                        VSlog.e(this.TAG, "_updateBrightness onHbmOn err");
                    }
                } else {
                    onHbmOff();
                    if (1 == 0) {
                        VSlog.e(this.TAG, "_updateBrightness onHbmOff err");
                    }
                }
                this.mFinalConfig.mChangeHbmState = false;
            }
            if (this.mFinalConfig.mChangeModeState) {
                bStatus = updateBrightnessForMode(true);
                if (!bStatus) {
                    VSlog.e(this.TAG, "_updateBrightness mChangeModeState updateBrightnessForMode err");
                }
                this.mFinalConfig.mIsFingerUD = false;
                this.mFinalConfig.mChangeModeState = false;
            }
            this.mFinalConfig.mChangeState = false;
        } else {
            bStatus = updateBrightnessForMode(false);
            if (!bStatus) {
                VSlog.e(this.TAG, "_updateBrightness updateBrightnessForMode err");
            }
        }
        return bStatus;
    }

    private boolean updateBrightnessForMode(boolean bModeChange) {
        boolean bStatus;
        if (this.mFinalConfig.mIsHbmOn && !bModeChange && this.mFinalConfig.set2kBrightness >= this.mMaxLcmBrightness) {
            bStatus = updateBlLevel(this.mFinalConfig.set2kBrightness);
            if (!bStatus) {
                VSlog.e(this.TAG, "updateBrightnessForMode updateBlLevel err");
            }
        } else if (this.mCurBrightnessMode == 2) {
            bStatus = updateBrightnessForLcm(this.mFinalConfig.set2kBrightness);
            if (!bStatus) {
                VSlog.e(this.TAG, "updateBrightnessForMode updateBrightnessForLcm err");
            }
        } else if (this.mCurBrightnessMode == 1) {
            if (this.mFinalConfig.mIsFingerUD) {
                bStatus = setFixedBrightnessModeV2(this.mFinalConfig.set16kBrightness, DISABLE_FIXED_MODE_FOR_DC);
            } else {
                bStatus = updateIrisBrightnessV2(this.mFinalConfig.set16kBrightness, 1);
            }
            if (!bStatus) {
                VSlog.e(this.TAG, "updateBrightnessForMode DC_BRIGHTNESS_MODE err, mIsFingerUD=" + this.mFinalConfig.mIsFingerUD);
            }
        } else if (this.mCurBrightnessMode == 0) {
            if (this.mFinalConfig.mIsFingerUD) {
                bStatus = setFixedBrightnessModeV2(this.mFinalConfig.set16kBrightness, DISABLE_FIXED_MODE_FOR_SMOOTH);
            } else {
                bStatus = updateIrisBrightnessV2(this.mFinalConfig.set16kBrightness, 0);
            }
            if (!bStatus) {
                VSlog.e(this.TAG, "updateBrightnessForMode SMOOTH_BRIGHTNESS_MODE err, mIsFingerUD=" + this.mFinalConfig.mIsFingerUD);
            }
        } else {
            VSlog.e(this.TAG, "updateBrightnessForMode do thing in mode=" + this.mCurBrightnessMode);
            return false;
        }
        return bStatus;
    }

    public boolean setIrisBrightness(int brightness) {
        return setIrisBrightness(brightness, 0);
    }

    public boolean setIrisBrightness(int brightness, int brightnessMode) {
        if (!LcmFeature.mSupportSmoothBrightness || this.mBacklightConfig == null || !this.mBacklightConfig.mEnable) {
            return false;
        }
        Message message = this.mIrisHandler.obtainMessage();
        message.arg1 = brightness;
        message.arg2 = brightnessMode;
        message.what = 2;
        this.mIrisHandler.sendMessage(message);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleSetIrisBrightness(Message msg) {
        this.mBacklightConfig.configBrightness = msg.arg1;
        return updateIrisBrightness(msg.arg1, msg.arg2);
    }

    private boolean updateIrisBrightness(int brightness, int brightnessMode) {
        synchronized (this.mIrisLock) {
            if (LcmFeature.mSupportSmoothBrightness && brightness >= 0 && brightness <= this.mMaxIrisBrightness) {
                if (DEBUG) {
                    VSlog.d(this.TAG, "handleSetIrisBrightness : brightnessMode=" + brightnessMode + " brightness=" + brightness);
                }
                int[] values = {brightness, brightnessMode};
                int ret = mIrisConfig.irisConfigureSet(514, values, values.length);
                return ret != -1;
            }
            VSlog.e(this.TAG, "handleSetIrisBrightness: failed with supportSmoothBrightness=" + LcmFeature.mSupportSmoothBrightness + " brightness=" + brightness + " mMaxIrisBrightness=" + this.mMaxIrisBrightness);
            return false;
        }
    }

    public boolean setIrisBrightnessV2(int brightness) {
        return setIrisBrightnessV2(brightness, 0);
    }

    public boolean setIrisBrightnessV2(int brightness, int brightnessMode) {
        if (!LcmFeature.mSupportSmoothBrightness || this.mBacklightConfig == null || !this.mBacklightConfig.mEnable) {
            return false;
        }
        Message message = this.mIrisHandler.obtainMessage();
        message.arg1 = brightness;
        message.arg2 = brightnessMode;
        message.what = 3;
        this.mIrisHandler.sendMessage(message);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleSetIrisBrightnessV2(Message msg) {
        this.mBacklightConfig.configBrightness = msg.arg1;
        VSlog.d(this.TAG, "handleSetIrisBrightnessV2 brightness=" + msg.arg1);
        return updateIrisBrightnessV2(msg.arg1, msg.arg2);
    }

    private boolean updateIrisBrightnessV2(int brightness, int brightnessMode) {
        synchronized (this.mIrisLock) {
            if (LcmFeature.mSupportSmoothBrightness && brightness >= 0 && brightness <= this.mMaxIrisBrightness) {
                if (DEBUG) {
                    VSlog.d(this.TAG, "updateIrisBrightnessV2 : brightnessMode=" + brightnessMode + " brightness=" + brightness);
                }
                int[] values = {0, brightness, brightnessMode};
                int ret = mIrisConfig.irisConfigureSet(514, values, values.length);
                return ret != -1;
            }
            VSlog.e(this.TAG, "updateIrisBrightnessV2: failed with supportSmoothBrightness=" + LcmFeature.mSupportSmoothBrightness + " brightness=" + brightness + " mMaxIrisBrightness=" + this.mMaxIrisBrightness);
            return false;
        }
    }

    public int getLcmBrightness() {
        int iCurLcmBrightness;
        if (!LcmFeature.mSupportSmoothBrightness) {
            return -1;
        }
        synchronized (this.mIrisLock) {
            iCurLcmBrightness = mapToLcmBrightness(this.mFinalConfig.set16kBrightness);
            if (DEBUG) {
                VSlog.d(this.TAG, "getLcmBrightness : " + iCurLcmBrightness);
            }
        }
        return iCurLcmBrightness;
    }

    public boolean setIrisStateForUD(boolean bEnable, int brightness) {
        if (!LcmFeature.mSupportSmoothBrightness) {
            return false;
        }
        notifyDimming();
        Message message = this.mIrisHandler.obtainMessage();
        message.obj = Boolean.valueOf(bEnable);
        message.arg1 = brightness;
        message.what = 9;
        this.mIrisHandler.sendMessage(message);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleSetIrisStateForUd(Message msg) {
        boolean bEnable = ((Boolean) msg.obj).booleanValue();
        int brightness = msg.arg1;
        VSlog.d(this.TAG, "handleSetIrisStateForUd  bEnable=" + bEnable + " brightness=" + brightness);
        if ((bEnable && this.mCurBrightnessMode != 2) || (!bEnable && this.mCurBrightnessMode == 2)) {
            VSlog.e(this.TAG, "invalid call from ud enable=" + bEnable + " mCurBrightnessMode=" + this.mCurBrightnessMode);
            return false;
        }
        if (this.mRawBrightnessMode == 1) {
            this.mDcConfig.mState = bEnable;
            this.mDcConfig.configBrightness = brightness;
            this.mDcConfig.mChangeState = true;
            this.mDcConfig.mIsFingerUD = true;
        } else if (this.mRawBrightnessMode == 0) {
            this.mSmoothConfig.mState = bEnable;
            this.mSmoothConfig.configBrightness = brightness;
            this.mSmoothConfig.mChangeState = true;
            this.mSmoothConfig.mIsFingerUD = true;
        } else {
            VSlog.e(this.TAG, "handleSetIrisStateForUd mRawBrightnessMode=" + this.mRawBrightnessMode + " is invalid");
            return false;
        }
        return __updateBrightness();
    }

    public boolean setSmoothBrightnessState(boolean bEnable, int brightness) {
        if (!LcmFeature.mSupportSmoothBrightness || this.mSmoothConfig == null || !this.mSmoothConfig.mEnable) {
            return false;
        }
        notifyDimming();
        Message message = this.mIrisHandler.obtainMessage();
        message.obj = Boolean.valueOf(bEnable);
        message.arg1 = brightness;
        message.what = 10;
        this.mIrisHandler.sendMessage(message);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleSetSmoothState(Message msg) {
        this.mSmoothConfig.mState = ((Boolean) msg.obj).booleanValue();
        this.mSmoothConfig.configBrightness = msg.arg1;
        this.mSmoothConfig.mChangeState = true;
        this.mSmoothConfig.mIsFingerUD = false;
        VSlog.d(this.TAG, "handleSetSmoothState  mState=" + this.mSmoothConfig.mState + " configBrightness=" + this.mSmoothConfig.configBrightness);
        return __updateBrightness();
    }

    @Override // com.android.server.display.brightness.VivoLcmBrightness
    public boolean setHbmState(boolean bIsHbm, int hbmBrightness) {
        if (!this.mSreHbmConfig.mEnable) {
            return false;
        }
        VSlog.d(this.TAG, "setHbmState bIsHbm=" + bIsHbm + " hbmBrightness=" + hbmBrightness);
        Message message = this.mIrisHandler.obtainMessage();
        message.obj = Boolean.valueOf(bIsHbm);
        message.arg1 = hbmBrightness;
        message.what = 11;
        this.mIrisHandler.sendMessage(message);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleHbmChange(Message msg) {
        this.mSreHbmConfig.mState = ((Boolean) msg.obj).booleanValue();
        this.mSreHbmConfig.configBrightness = msg.arg1;
        VSlog.d(this.TAG, "handleHbmChange  mState=" + this.mSmoothConfig.mState + " configBrightness=" + this.mSmoothConfig.configBrightness);
        return __updateBrightness();
    }

    private boolean onHbmOn() {
        boolean bStatus = true;
        if (DEBUG) {
            VSlog.d(this.TAG, "onHbmOn");
        }
        if (this.mCurBrightnessMode != 2) {
            if (mCurSmoothBrightness < this.mMaxIrisBrightness) {
                this.mFinalConfig.set16kBrightness = this.mMaxIrisBrightness;
                boolean bStatus2 = updateBrightnessForMode(true);
                if (!bStatus2) {
                    VSlog.e(this.TAG, "onHbmOn updateBrightnessForMode err");
                    return bStatus2;
                }
                synchronized (this.mSmoothDimmingLock) {
                    long start = System.currentTimeMillis();
                    try {
                        this.mSmoothDimmingLock.wait(IRIS_SMOOTH_DIMMING_TIMEOUT);
                    } catch (InterruptedException e) {
                        VivoLcmUtils.printStackTrace(e);
                    }
                    long now = System.currentTimeMillis();
                    long timeSoFar = now - start;
                    if (timeSoFar >= IRIS_SMOOTH_DIMMING_TIMEOUT) {
                        VSlog.e(this.TAG, "onHbmOn wait smooth dimming timeout");
                    }
                }
                bStatus = bStatus2;
            }
            VSlog.d(this.TAG, "onHbmOn wait smooth dimming finished");
        }
        if (this.mFinalConfig.set2kBrightness >= this.mMaxLcmBrightness && !(bStatus = updateBlLevel(this.mFinalConfig.set2kBrightness))) {
            VSlog.e(this.TAG, "onHbmOn updateBlLevel err");
        }
        return bStatus;
    }

    private boolean onHbmOff() {
        if (DEBUG) {
            VSlog.d(this.TAG, "onHbmOff");
        }
        if (this.mCurBrightnessMode != 2) {
            if (this.mFinalConfig.set16kBrightness != 0) {
                if (!updateBlLevel(this.mMaxLcmBrightness)) {
                    VSlog.e(this.TAG, "onHbmOff updateBlLevel err");
                }
                synchronized (this.mHbmDimmingLock) {
                    try {
                        this.mHbmDimmingLock.wait(IRIS_HBM_DIMMING_TIMEOUT);
                    } catch (InterruptedException e) {
                        VivoLcmUtils.printStackTrace(e);
                    }
                }
                VSlog.d(this.TAG, "onHbmOff wait hbm dimming finished");
                if (this.mCurBrightnessMode == 1) {
                    setFixedBrightnessModeV2(this.mMaxIrisBrightness, 1);
                } else if (this.mCurBrightnessMode == 0) {
                    setFixedBrightnessModeV2(this.mMaxIrisBrightness, 0);
                }
            } else if (this.mCurBrightnessMode == 1) {
                setFixedBrightnessModeV2(0, 1);
            } else if (this.mCurBrightnessMode == 0) {
                setFixedBrightnessModeV2(0, 0);
            }
        }
        boolean bStatus = updateBrightnessForMode(true);
        if (!bStatus) {
            VSlog.e(this.TAG, "onHbmOff updateBrightnessForMode err");
        }
        return bStatus;
    }

    public boolean setDcBrightnessState(boolean bEnable, int brightness) {
        if (!LcmFeature.mSupportSmoothBrightness || this.mDcConfig == null || !this.mDcConfig.mEnable) {
            return false;
        }
        notifyDimming();
        Message message = this.mIrisHandler.obtainMessage();
        message.obj = Boolean.valueOf(bEnable);
        message.arg1 = brightness;
        message.what = 8;
        this.mIrisHandler.sendMessage(message);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean handleSetDcState(Message msg) {
        this.mDcConfig.mState = ((Boolean) msg.obj).booleanValue();
        this.mDcConfig.configBrightness = msg.arg1;
        this.mDcConfig.mChangeState = true;
        this.mDcConfig.mIsFingerUD = false;
        VSlog.d(this.TAG, "handleSetDcState  mState=" + this.mDcConfig.mState + " brightness=" + this.mDcConfig.configBrightness);
        return __updateBrightness();
    }

    private boolean setFixedBrightnessMode(int fixMode, int brightnessMode, int brightness) {
        if (brightness < 0) {
            return false;
        }
        if (DEBUG) {
            VSlog.d(this.TAG, "setFixedBrightnessMode fixMode=" + fixMode + " brightnessMode=" + brightnessMode + " brightness=" + brightness);
        }
        int[] values = {fixMode, brightnessMode, brightness};
        int ret = mIrisConfig.irisConfigureSet(514, values, values.length);
        if (ret == -1) {
            return false;
        }
        return true;
    }

    private boolean setFixedBrightnessModeV2(int brightness, int fixMode) {
        if (brightness < 0) {
            return false;
        }
        if (DEBUG) {
            VSlog.d(this.TAG, "setFixedBrightnessModeV2 brightness=" + brightness + " fixMode=" + fixMode);
        }
        int[] values = {0, brightness, fixMode};
        int ret = mIrisConfig.irisConfigureSet(514, values, values.length);
        if (ret == -1) {
            return false;
        }
        return true;
    }

    private boolean updateBrightnessForLcm(int brightness) {
        return setFixedBrightnessModeV2(brightness, 10000);
    }

    public void setCurSmoothBrightness(int smoothrBightness) {
        synchronized (this.mSmoothDimmingLock) {
            mCurSmoothBrightness = smoothrBightness;
            if (mCurSmoothBrightness == this.mMaxIrisBrightness) {
                VSlog.d(this.TAG, "setCurSmoothBrightness: find max brightness=" + mCurSmoothBrightness);
                this.mSmoothDimmingLock.notifyAll();
            }
        }
    }
}
