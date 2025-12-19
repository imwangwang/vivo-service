package com.android.server.display.color.colormanager;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.opengl.Matrix;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.color.ColorDisplayService;
import com.android.server.display.color.TintController;
import com.android.server.display.color.VivoDispColor;
import com.android.server.display.color.colormanager.FrontAndRearCctFusion;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLcmEventTransferUtils;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.freezer.FreezeResourceManager;
import com.vivo.services.rms.ProcessList;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Vector;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vendor.vivo.hardware.vivodispcolor.ISttDataCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoAutoColorTempController extends TintController implements PackageActivityListener {
    private static final int CCTV2_ANIMATESTATE_DARK = 3;
    private static final int CCTV2_ANIMATESTATE_IMMEDIATE = 0;
    private static final int CCTV2_ANIMATESTATE_SENSOR = 1;
    private static final int CCTV2_ANIMATESTATE_SWITCH = 2;
    private static final String COLOR_TEMPERATURE_COEF = "color_temperature_coef";
    private static final String LCM_AUTOCCT_FILE = "LcmAutoCct.json";
    private static final String LCM_AUTO_CCT_PATH = "/system/etc/LcmConfig/LcmAutoCct.json";
    public static final int LCM_FAILED = -1;
    public static final int LCM_SUCCESS = 0;
    public static final int LCM_UNSUPPORT = -2;
    private static final int MSG_ACC_CHANGE = 4;
    private static final int MSG_ACC_ENABLE_CHANGE = 5;
    private static final int MSG_CCT_COLORMODE_CHANGE = 13;
    private static final int MSG_CCT_ET_CHANGE = 17;
    private static final int MSG_CCT_FACTOR_CHANGE = 7;
    private static final int MSG_CCT_INVERSION_CHANGE = 14;
    private static final int MSG_CCT_LIGHTSENSOR_SIMULATION = 10;
    private static final int MSG_CCT_NOTIFICATION_CHANGE = 9;
    private static final int MSG_CCT_RGB_CHANGE = 8;
    private static final int MSG_CCT_STT_CHANGE = 15;
    private static final int MSG_ENTER_DARK = 11;
    private static final int MSG_FOREGROUND_PACKAGE_CHANGE = 16;
    private static final int MSG_INIT_CCT = 12;
    private static final int MSG_POWER_OFF = 3;
    private static final int MSG_POWER_ON = 2;
    private static final int MSG_PROX_CHANGE = 6;
    private static final int NOT_SET = -1;
    private static final String SYSTEM_LCM_AUTO_CCT_PATH = "/system/etc/LcmConfig/LcmAutoCct.json";
    static final String TAG = "VivoAutoColorTempController";
    private static final float TYPICAL_PROXIMITY_THRESHOLD = 5.0f;
    private static final String VENDOR_LCM_AUTO_CCT_PATH = "/vendor/etc/LcmConfig/LcmAutoCct.json";
    private static final String VIVO_AUTO_CCT_NOTIFICATION = "vivo_auto_cct_notification";
    private static final String VIVO_AUTO_EYE_CCT_ENABLE = "vivo_auto_eye_cct_enable";
    private static final String VIVO_AUTO_EYE_CCT_VALUE = "vivo_auto_eye_cct_value";
    public static final String VIVO_COLOR_CCT_STATUS_CHANGE = "vivo_color_cct_status_change";
    private static final String VIVO_DEBUG_CCT_B = "vivo_debug_cct_b";
    private static final String VIVO_DEBUG_CCT_FACTOR = "vivo_debug_cct_factor";
    private static final String VIVO_DEBUG_CCT_G = "vivo_debug_cct_g";
    private static final String VIVO_DEBUG_CCT_R = "vivo_debug_cct_r";
    private static final String VIVO_DEBUG_SENSOR_SIMULATION = "vivo_debug_sensor_simulation";
    private static final int VIVO_EYE_CARE_MODE = 1;
    private static final String VIVO_NIGHT_DISPLAY_ANIMATION = "vivo_night_display_animation";
    private static final int VIVO_NORMAL_MODE = 0;
    private ActHandler mActHandler;
    private HandlerThread mActThread;
    private VivoLcmUtils.ColorDisplayValueAnimator mAnimator;
    private Integer[][] mAutoCctLevel;
    private float[][] mAutoCctLevelV2;
    private ColorDisplayService mColorDisplayService;
    public ColorModeChangedListener mColorModeListener;
    private ContentObserver mContentObserver;
    private final Context mContext;
    private Sensor mLightSensor;
    private float mLightThreshold;
    private float mProximityThreshold;
    private ScreenStatusReceiver mScreenStatusReceiver;
    private int[][] mSegmentLuxCctStep;
    private VivoAutoCctNotification mVivoAutoCctNotification;
    private static final Boolean SUPPORT_AUTO_EYE_CCT = LcmFeature.SUPPORT_AUTO_EYE_CCT;
    private static final Boolean SUPPORT_AUTO_EYE_CCT_V2 = LcmFeature.SUPPORT_AUTO_EYE_CCT_V2;
    private static final int CCT_V2_DIMMING_STEP = LcmFeature.CCT_V2_DIMMING_STEP;
    private static final int CCT_TRANSTION_TIME = LcmFeature.CCT_TRANSTION_TIME;
    private static volatile VivoAutoColorTempController mAutoColorTempController = null;
    private final String mProductModel = SystemProperties.get(LcmProperty.VIVO_PRODUCT_MODEL_BBK, "unkown").toLowerCase();
    private boolean mNear = false;
    private final float[] mMatrix = new float[16];
    private final float[] MATRIX_IDENTITY = new float[16];
    private Vector<String> mReadModeWhite = new Vector<>();
    private boolean mSTTEnable = false;
    private float mBcRatio = 1.0f;
    private int[] mETSensorCCTLevelArray = {2500, 3500, 5000, 6500, 8000};
    private int[] mETDisplayCCTLevelArray = {5000, 5500, 6000, 6500, 7000, 7500};
    private int mETPreSensorCCTLevel = 0;
    private long mETPreSensorCCTTime = 0;
    private String mPanelName = "unknown";
    private SensorManager mSensorManager = null;
    private int mLuxlevel = 0;
    private int mCctlevel = 0;
    private Sensor mProximitySensor = null;
    private boolean mEnableLightSensor = false;
    private boolean mEnableProxSensor = false;
    private Object mLock = new Object();
    private Object mUnitTestLock = new Object();
    public Object mUnitTestParseJsonLock = new Object();
    public Object mUnitTestSensorUpdateLock = new Object();
    private boolean mEnableLightSensorFortest = false;
    private boolean mEnableProxSensorFortest = false;
    private int mInitResult = 0;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private VivoDispColor mVivoDispColor = null;
    private int mSettingsColorMode = 0;
    private boolean mPowerOn = false;
    private Object mPowerLock = new Object();
    private boolean mEnableListenPower = false;
    private Vector<Double> mCctMap = new Vector<>(0);
    private int VIVO_CCT_BOUND = 0;
    private int mCurLevel = -1;
    private int mLastAccLevel = -1;
    private int mLastForSimuAppleLevel = -1;
    private int mMaxAutoCctLevel = 17;
    private int mMaxAutoCctLevelV2 = 17;
    private int mLuxStart = 1500;
    private int mLuxEnd = 10000;
    private int mLuxStep = 500;
    private int mCctStart = 2500;
    private int mCctEnd = 10500;
    private int mCctStep = 1000;
    private int mCctSize = ((this.mCctEnd - this.mCctStart) / this.mCctStep) + 1;
    private int mCctSensorValue = -1;
    private int[] mDarkSimuAppRgb = {255, 238, 213};
    private long mDarkTime = 15000;
    private int mDarkCct = 5000;
    private int mDarkThresholdLux = 5;
    private boolean mIsLowerLux = false;
    private boolean mIsDark = false;
    private int mUpStep = LcmFeature.CCT_UP_CCT_STEP;
    private int mDownStep = LcmFeature.CCT_DOWN_CCT_STEP;
    private int mIndex = 0;
    private boolean mIsSetedMatrix = false;
    private long mDebounceTime = 0;
    private long mDebounceCctSensorTime = 0;
    private int mDebouncedCct = -1;
    private int mDebouncedLux = -1;
    private float mSubCctRatio = 0.0f;
    private boolean mNotificationEnable = false;
    private boolean mProvisioned = false;
    private boolean DEBUG = LcmFeature.CCT_DEBUG;
    private boolean mFirstTime = true;
    private Object mCalibrationLock = new Object();
    private boolean mEnableCct = false;
    private boolean mBkEnableCct = false;
    private boolean mCalibrationMode = false;
    private boolean mNeedRestore = false;
    private boolean mEnterDark = false;
    private boolean mInitCctMapSuccess = false;
    private float mAccTempFortest = -1.0f;
    private float mSensorTempFortest = -1.0f;
    private VivoLcmEventTransferUtils mEtUtil = null;
    private Boolean mNightDisplayActivated = false;
    private boolean mNeedGammaSwitch = LcmFeature.CCT_GAMMA_SWITCH;
    private FrontAndRearCctFusion mFrontAndRearCctFusion = null;
    private ApplicationPackageObserver mAppObserver = null;
    private float[] mLinearMatrix3x3 = {1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f};
    private float[] mCat02InverseMatrix = {1.862069f, -1.01125f, 0.149186f, 0.3875267f, 0.621447f, -0.008974f, -0.01584f, -0.034123f, 1.049964f};
    private float[] mCat02Matrix = {0.401288f, 0.650172f, -0.051461f, -0.250268f, 1.204414f, 0.045854f, -0.002079f, 0.048952f, 0.953127f};
    private float[][] mRgb2xyzInverseMatrixArray = {new float[]{2.55732f, -0.95522f, -0.41301f, -0.8382f, 1.7811f, 0.02387f, 0.0308f, -0.0655f, 0.82324f}, new float[]{2.493478f, -0.93156f, -0.40266f, -0.82962f, 1.762854f, 0.0236f, 0.035842f, -0.07616f, 0.956927f}, new float[]{2.1109f, -0.6304f, -0.3278f, -0.76525f, 1.6928f, 0.038f, 0.0252f, -0.0584f, 0.82192f}};
    private float[][] mRgb2xyzMatrixArray = {new float[]{0.47443f, 0.26292f, 0.2304f, 0.22326f, 0.68458f, 0.09216f, 0.0f, 0.04465f, 1.21342f}, new float[]{0.4866f, 0.2657f, 0.1982f, 0.229f, 0.6917f, 0.0793f, 0.0f, 0.0451f, 1.0439f}, new float[]{0.54781f, 0.2112f, 0.20872f, 0.24763f, 0.68528f, 0.06709f, 8.0E-4f, 0.0422f, 1.21502f}};
    private float[][] mLmsMatrixArray = {new float[]{0.9738f, 1.0199f, 1.246f}, new float[]{0.9755f, 1.0165f, 1.085f}, new float[]{0.9738f, 1.0199f, 1.246f}};
    public VDataCallback mDataCallback = null;
    private int mCCT = 0;
    private SensorEventListener mSensorEventListener = new SensorEventListener() { // from class: com.android.server.display.color.colormanager.VivoAutoColorTempController.2
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            int iCct;
            int level;
            synchronized (VivoAutoColorTempController.this.mLock) {
                VivoAutoColorTempController.this.mUpStep = LcmFeature.CCT_UP_CCT_STEP;
                VivoAutoColorTempController.this.mDownStep = LcmFeature.CCT_DOWN_CCT_STEP;
                int lowerLuxLimit = 50;
                if (event.values.length < 7) {
                    VSlog.e(VivoAutoColorTempController.TAG, "onSensorChanged: invalid length=" + event.values.length);
                    return;
                }
                if (LcmFeature.CCT_USE_HIGHINFRARED && event.values[0] > LcmFeature.CCT_HIGHINFRARED_LUX_LIMIT && event.values[2] != 0.0f && event.values[4] / event.values[2] > LcmFeature.CCT_HIGHINFRARED_RATIO_LIMIT) {
                    VivoAutoColorTempController.this.mUpStep = LcmFeature.CCT_UP_CCT_HIGHINFRARED_STEP;
                    VivoAutoColorTempController.this.mDownStep = LcmFeature.CCT_DOWN_CCT_HIGHINFRARED_STEP;
                    VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: High Infrared");
                }
                if (VivoAutoColorTempController.this.mFrontAndRearCctFusion != null && VivoAutoColorTempController.this.mFrontAndRearCctFusion.isCctFusion()) {
                    if (VivoAutoColorTempController.this.mLuxStart < VivoAutoColorTempController.this.mFrontAndRearCctFusion.getRearLuxThreshold()) {
                        lowerLuxLimit = VivoAutoColorTempController.this.mFrontAndRearCctFusion.getRearLuxThreshold();
                    } else {
                        lowerLuxLimit = VivoAutoColorTempController.this.mLuxStart;
                    }
                    if (VivoAutoColorTempController.this.DEBUG) {
                        VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: lowerLuxLimit =" + lowerLuxLimit);
                    }
                }
                int lux = VivoAutoColorTempController.this.getRectifiedLux(event.values[0]);
                if (VivoAutoColorTempController.this.DEBUG) {
                    VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: lux =" + lux);
                }
                if (VivoAutoColorTempController.this.mSegmentLuxCctStep != null) {
                    for (int j = 0; j < VivoAutoColorTempController.this.mSegmentLuxCctStep.length; j++) {
                        if (lux >= VivoAutoColorTempController.this.mSegmentLuxCctStep[j][0] && ((j < VivoAutoColorTempController.this.mSegmentLuxCctStep.length - 1 && lux < VivoAutoColorTempController.this.mSegmentLuxCctStep[j + 1][0]) || j == VivoAutoColorTempController.this.mSegmentLuxCctStep.length - 1)) {
                            VivoAutoColorTempController.this.mUpStep = VivoAutoColorTempController.this.mSegmentLuxCctStep[j][1];
                            VivoAutoColorTempController.this.mDownStep = VivoAutoColorTempController.this.mSegmentLuxCctStep[j][2];
                            break;
                        }
                        if (lux < VivoAutoColorTempController.this.mSegmentLuxCctStep[j][0]) {
                            break;
                        }
                    }
                    if (VivoAutoColorTempController.this.DEBUG) {
                        VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: mUpStep = " + VivoAutoColorTempController.this.mUpStep + ", mDownStep = " + VivoAutoColorTempController.this.mDownStep);
                    }
                }
                VivoAutoColorTempController.this.mIsLowerLux = false;
                VivoAutoColorTempController.this.mIsDark = false;
                if (VivoAutoColorTempController.SUPPORT_AUTO_EYE_CCT_V2.booleanValue()) {
                    if (!VivoAutoColorTempController.this.mInitCctMapSuccess) {
                        return;
                    }
                    if (lux <= lowerLuxLimit && lux > VivoAutoColorTempController.this.mDarkThresholdLux) {
                        VivoAutoColorTempController.this.mIsLowerLux = true;
                        if (VivoAutoColorTempController.this.mEnterDark && VivoAutoColorTempController.this.mActHandler.hasMessages(11)) {
                            VivoAutoColorTempController.this.mActHandler.removeMessages(11);
                            VivoAutoColorTempController.this.mEnterDark = false;
                        }
                    } else if (lux <= VivoAutoColorTempController.this.mDarkThresholdLux) {
                        VivoAutoColorTempController.this.mIsDark = true;
                    } else if (VivoAutoColorTempController.this.mEnterDark && VivoAutoColorTempController.this.mActHandler.hasMessages(11)) {
                        VivoAutoColorTempController.this.mActHandler.removeMessages(11);
                        VivoAutoColorTempController.this.mEnterDark = false;
                    }
                } else if (lux <= 50) {
                    VivoAutoColorTempController.this.mIsLowerLux = true;
                }
                if (VivoAutoColorTempController.this.mIsLowerLux) {
                    if (VivoAutoColorTempController.this.DEBUG) {
                        VSlog.e(VivoAutoColorTempController.TAG, "onSensorChanged: lower lux=" + lux);
                    }
                    return;
                }
                if (VivoAutoColorTempController.this.mIsDark) {
                    VivoAutoColorTempController.this.onEnterDark();
                } else {
                    int subcct = 0;
                    if (VivoAutoColorTempController.SUPPORT_AUTO_EYE_CCT_V2.booleanValue() && VivoAutoColorTempController.this.mFrontAndRearCctFusion != null && VivoAutoColorTempController.this.mFrontAndRearCctFusion.isCctFusion() && VivoAutoColorTempController.this.mCctSensorValue != -1) {
                        iCct = VivoAutoColorTempController.this.mCctSensorValue;
                    } else {
                        iCct = (int) event.values[6];
                    }
                    if (VivoAutoColorTempController.this.DEBUG) {
                        VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: iCct=" + iCct);
                    }
                    if (iCct <= 0) {
                        VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: invalid cct");
                        return;
                    }
                    if (iCct > LcmFeature.CCT_MAX_VALUE) {
                        iCct = LcmFeature.CCT_MAX_VALUE;
                        VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: limit cct to " + iCct);
                    }
                    if (VivoAutoColorTempController.this.mLastAccLevel == -1) {
                        VivoAutoColorTempController.this.mDebouncedCct = iCct;
                        VivoAutoColorTempController.this.mDebouncedLux = lux;
                    } else {
                        long currentTime = System.currentTimeMillis();
                        long debounceTime = VivoAutoColorTempController.this.mDebounceTime + LcmFeature.CCT_DEBOUNCE_TIME;
                        if (VivoAutoColorTempController.this.DEBUG) {
                            VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: debounceTime=" + debounceTime + " currentTime=" + currentTime);
                        }
                        boolean bCctChange = false;
                        if (iCct <= VivoAutoColorTempController.this.mDebouncedCct) {
                            if (iCct < VivoAutoColorTempController.this.mDebouncedCct) {
                                int debounceCct = VivoAutoColorTempController.this.mDebouncedCct - iCct;
                                if (debounceCct >= VivoAutoColorTempController.this.mDownStep) {
                                    bCctChange = true;
                                }
                            } else {
                                VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: same cct");
                            }
                        } else {
                            int debounceCct2 = iCct - VivoAutoColorTempController.this.mDebouncedCct;
                            if (debounceCct2 >= VivoAutoColorTempController.this.mUpStep) {
                                bCctChange = true;
                            }
                        }
                        boolean bLuxChange = VivoAutoColorTempController.this.isLuxChanged(lux);
                        if (currentTime < debounceTime) {
                            return;
                        }
                        VivoAutoColorTempController.this.mDebounceTime = currentTime;
                        if (VivoAutoColorTempController.SUPPORT_AUTO_EYE_CCT_V2.booleanValue() && !VivoAutoColorTempController.this.isSimuApple()) {
                            if (!bCctChange && !bLuxChange) {
                                return;
                            }
                        } else if (!bCctChange) {
                            return;
                        }
                        subcct = Math.abs(VivoAutoColorTempController.this.mDebouncedCct - iCct);
                        VivoAutoColorTempController.this.mDebouncedCct = iCct;
                        VivoAutoColorTempController.this.mDebouncedLux = lux;
                    }
                    VivoAutoColorTempController.this.sendETSensorCCT(lux, iCct, LcmFeature.CCT_UP_DELAY);
                    int level2 = 0;
                    int levelForSimuApple = 0;
                    if (VivoAutoColorTempController.SUPPORT_AUTO_EYE_CCT_V2.booleanValue()) {
                        VivoAutoColorTempController.this.mLuxlevel = VivoAutoColorTempController.this.findLevel(VivoAutoColorTempController.this.mDebouncedLux, VivoAutoColorTempController.this.mLuxStart, VivoAutoColorTempController.this.mLuxEnd, VivoAutoColorTempController.this.mLuxStep);
                        VivoAutoColorTempController.this.mCctlevel = VivoAutoColorTempController.this.findLevel(VivoAutoColorTempController.this.mDebouncedCct, VivoAutoColorTempController.this.mCctStart, VivoAutoColorTempController.this.mCctEnd, VivoAutoColorTempController.this.mCctStep);
                        level = (VivoAutoColorTempController.this.mLuxlevel * VivoAutoColorTempController.this.mCctSize) + VivoAutoColorTempController.this.mCctlevel;
                        if (LcmFeature.CCT_V2_SIMULATE_APPLE) {
                            for (int j2 = 0; j2 < VivoAutoColorTempController.this.mMaxAutoCctLevel; j2++) {
                                if (VivoAutoColorTempController.this.mDebouncedCct < VivoAutoColorTempController.this.mAutoCctLevel[j2][1].intValue() || ((j2 >= VivoAutoColorTempController.this.mAutoCctLevel.length - 1 || VivoAutoColorTempController.this.mDebouncedCct >= VivoAutoColorTempController.this.mAutoCctLevel[j2 + 1][1].intValue()) && j2 != VivoAutoColorTempController.this.mAutoCctLevel.length - 1)) {
                                    if (VivoAutoColorTempController.this.mDebouncedCct < VivoAutoColorTempController.this.mAutoCctLevel[j2][1].intValue()) {
                                        break;
                                    }
                                } else {
                                    levelForSimuApple = VivoAutoColorTempController.this.mAutoCctLevel[j2][0].intValue();
                                    break;
                                }
                            }
                        }
                        if (VivoAutoColorTempController.this.DEBUG) {
                            VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: mLuxStart = " + VivoAutoColorTempController.this.mLuxStart + ", mLuxEnd=" + VivoAutoColorTempController.this.mLuxEnd + ", mLuxStep=" + VivoAutoColorTempController.this.mLuxStep + ", mCctStart=" + VivoAutoColorTempController.this.mCctStart + ", mCctEnd=" + VivoAutoColorTempController.this.mCctEnd + ", mCctStep=" + VivoAutoColorTempController.this.mCctStep);
                        }
                        VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: mDebouncedCct = " + VivoAutoColorTempController.this.mDebouncedCct + ", mDebouncedLux=" + VivoAutoColorTempController.this.mDebouncedLux + ", level=" + level + ", mLuxlevel=" + VivoAutoColorTempController.this.mLuxlevel + ", mCctlevel=" + VivoAutoColorTempController.this.mCctlevel + ", levelForSimuApple=" + levelForSimuApple);
                    } else {
                        for (int j3 = 0; j3 < VivoAutoColorTempController.this.mMaxAutoCctLevel; j3++) {
                            if (VivoAutoColorTempController.this.mDebouncedCct < VivoAutoColorTempController.this.mAutoCctLevel[j3][1].intValue() || ((j3 >= VivoAutoColorTempController.this.mAutoCctLevel.length - 1 || VivoAutoColorTempController.this.mDebouncedCct >= VivoAutoColorTempController.this.mAutoCctLevel[j3 + 1][1].intValue()) && j3 != VivoAutoColorTempController.this.mAutoCctLevel.length - 1)) {
                                if (VivoAutoColorTempController.this.mDebouncedCct < VivoAutoColorTempController.this.mAutoCctLevel[j3][1].intValue()) {
                                    break;
                                }
                            } else {
                                level2 = VivoAutoColorTempController.this.mAutoCctLevel[j3][0].intValue();
                                break;
                            }
                        }
                        VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged: mDebouncedCct = " + VivoAutoColorTempController.this.mDebouncedCct + " level=" + level2);
                        level = level2;
                    }
                    VivoAutoColorTempController.this.onAccChange(level, levelForSimuApple, subcct);
                }
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private SensorEventListener mProximityListener = new SensorEventListener() { // from class: com.android.server.display.color.colormanager.VivoAutoColorTempController.3
        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent event) {
            synchronized (VivoAutoColorTempController.this.mLock) {
                boolean bNear = false;
                float distance = event.values[0];
                if (distance >= 0.0f && distance < VivoAutoColorTempController.this.mProximityThreshold) {
                    bNear = true;
                }
                VSlog.d(VivoAutoColorTempController.TAG, "onSensorChanged distance=" + distance + " bNear=" + bNear);
                VivoAutoColorTempController.this.onProxChange(bNear);
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };
    private CctFusionListener mCctFusionListener = new CctFusionListener();
    private VivoLcmUtils.ColorDisplayEvaluator mEvaluator = new VivoLcmUtils.ColorDisplayEvaluator(new float[9]);

    private VivoAutoColorTempController(ColorDisplayService colorDisplayService, Context context) throws JSONException {
        this.mLightThreshold = 500.0f;
        this.mVivoAutoCctNotification = null;
        this.mContext = context;
        this.mColorDisplayService = colorDisplayService;
        try {
            this.mLightThreshold = Float.parseFloat(SystemProperties.get(LcmProperty.LIGHT_THRESHOLD, LcmProperty.DEFAULT_LIGHT_THRESHOLD));
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
        if (LcmFeature.mNavSupport) {
            this.mVivoAutoCctNotification = new VivoAutoCctNotification();
        }
        init();
    }

    public static VivoAutoColorTempController getInstance(ColorDisplayService colorDisplayService, Context context) {
        if (!SUPPORT_AUTO_EYE_CCT.booleanValue()) {
            return null;
        }
        if (mAutoColorTempController == null) {
            synchronized (VivoAutoColorTempController.class) {
                if (mAutoColorTempController == null) {
                    mAutoColorTempController = new VivoAutoColorTempController(colorDisplayService, context);
                }
            }
        }
        return mAutoColorTempController;
    }

    private int init() throws JSONException {
        this.mSensorManager = (SensorManager) this.mContext.getSystemService("sensor");
        if (this.mSensorManager == null) {
            VSlog.e(TAG, "mSensorManager is null");
            this.mInitResult = -1;
            return this.mInitResult;
        }
        this.mLightSensor = getLightSensor();
        if (this.mLightSensor == null) {
            VSlog.e(TAG, "light sensor not support");
            this.mInitResult = -2;
            return this.mInitResult;
        }
        this.mProximitySensor = this.mSensorManager.getDefaultSensor(8);
        if (this.mProximitySensor != null) {
            this.mProximityThreshold = Math.min(this.mProximitySensor.getMaximumRange(), TYPICAL_PROXIMITY_THRESHOLD);
            VSlog.d(TAG, "mProximityThreshold = " + this.mProximityThreshold);
        } else {
            VSlog.e(TAG, "mProximitySensor is null");
        }
        startActThread();
        if (VivoLcmUtils.isOdmSupport(LCM_AUTOCCT_FILE)) {
            VSlog.d(TAG, "using odm cct parser");
            parseOdmCct();
        } else {
            VSlog.d(TAG, "using non-odm cct parser");
            if (SUPPORT_AUTO_EYE_CCT_V2.booleanValue() && this.mActHandler != null) {
                this.mActHandler.sendEmptyMessageDelayed(12, 0L);
            } else {
                initCctAlpha();
            }
        }
        this.mEtUtil = VivoLcmEventTransferUtils.getInstance();
        this.mEtUtil.initAutoCctEventTransfer(SUPPORT_AUTO_EYE_CCT_V2.booleanValue() ? this.mMaxAutoCctLevelV2 : this.mMaxAutoCctLevel, this.mContext);
        VSlog.d(TAG, "init auto cct success");
        VSlog.d(TAG, "default_eye_ratio=" + LcmFeature.DEFAULT_AUTO_EYE_CCT_RATIO);
        VSlog.d(TAG, "cct_max_value=" + LcmFeature.CCT_MAX_VALUE);
        VSlog.d(TAG, "cct_up_delay=" + LcmFeature.CCT_UP_DELAY);
        VSlog.d(TAG, "cct_down_delay=" + LcmFeature.CCT_DOWN_DELAY);
        VSlog.d(TAG, "cct_debounce_time=" + LcmFeature.CCT_DEBOUNCE_TIME);
        VSlog.d(TAG, "cct_up_cct_step=" + LcmFeature.CCT_UP_CCT_STEP);
        VSlog.d(TAG, "cct_down_cct_step=" + LcmFeature.CCT_DOWN_CCT_STEP);
        if (isAccessiblityAutoEyeCctEnabled()) {
            updateGammaMode(true);
        } else {
            updateGammaMode(false);
        }
        this.mAppObserver = ApplicationPackageObserver.getInstance(this.mContext);
        this.mPanelName = VivoLcmUtils.getLcmPanelName();
        if (SUPPORT_AUTO_EYE_CCT_V2.booleanValue()) {
            this.mVivoDispColor = VivoDispColor.getInstance(this.mContext);
            this.mColorModeListener = new ColorModeChangedListener();
            if (LcmFeature.CCT_V2_SENSOR_FUSION) {
                this.mFrontAndRearCctFusion = new FrontAndRearCctFusion(this.mContext, this.mSensorManager, this.mActThread);
            }
            if (LcmFeature.CCT_V2_READ_MODE) {
                this.mDataCallback = new VDataCallback();
                this.mAppObserver.registerListener(this);
            }
        }
        return this.mInitResult;
    }

    private int deInit() {
        sendAccEnableMsg(false);
        this.mInitResult = quitActThread();
        return this.mInitResult;
    }

    private void initDefaultStatus() {
        Matrix.setIdentityM(this.MATRIX_IDENTITY, 0);
        Matrix.setIdentityM(this.mMatrix, 0);
        setDefaultValue();
        if (Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_auto_eye_cct_enable", -1, this.mCurrentUser) == -1) {
            setAutoEyeCctEnabled(LcmFeature.mEnableCctDefault ? 1 : 0);
        }
        if (this.mVivoAutoCctNotification != null && this.mVivoAutoCctNotification.isNotificationEnable() && this.mCurrentUser == 0) {
            setAutoCctNotificationEnable(true);
        }
        setActivated(Boolean.valueOf(isAccessiblityAutoEyeCctEnabled()));
    }

    private void setDefaultValue() {
        synchronized (this.mLock) {
            this.mCurLevel = -1;
            this.mLastAccLevel = -1;
            this.mDebouncedCct = -1;
            this.mDebouncedLux = -1;
            this.mDebounceTime = 0L;
            this.mDebounceCctSensorTime = 0L;
            this.mIsSetedMatrix = false;
        }
    }

    public void setAutoCctNotificationEnable(Boolean enable) {
        if (this.mVivoAutoCctNotification == null || this.mNotificationEnable == enable.booleanValue()) {
            return;
        }
        this.mNotificationEnable = enable.booleanValue();
        VSlog.d(TAG, "setAutoCctNotificationEnable: " + enable);
        if (enable.booleanValue()) {
            this.mVivoAutoCctNotification.onStart();
        } else {
            this.mVivoAutoCctNotification.setNotificationCount(0);
            this.mVivoAutoCctNotification.removeNotification();
        }
    }

    private final class VivoAutoCctNotification {
        private static final String CHANNEL_ID = "Cct";
        private static final int NOTIFICATION_STATE_INIT = 0;
        private static final int NOTIFICATION_STATE_PEND_SEND = 2;
        private static final int NOTIFICATION_STATE_REMOVED = 3;
        private static final int NOTIFICATION_STATE_SENDED = 1;
        static final String TAG = "VivoAutoCctNotification";
        private static final String VIVO_ACTION_NOTIFICATION_CLICK = "vivo.autocct.action.notification.click";
        private static final String VIVO_ACTION_NOTIFICATION_DELETED = "vivo.autocct.action.notification.deleted";
        private static final int VIVO_AUTO_CCT_NOTIFICATION_ID = 1;
        private static final String VIVO_CCT_NOTIFICATION_COUNT = "persist.sys.cct_notification.count";
        private static final String VIVO_CCT_NOTIFICATION_MAX_TIME = "persist.sys.cct_notification.max_time";
        private final int MAX_NOTIFICATION_TIME = SystemProperties.getInt("persist.sys.cct_notification.max_time", 1);
        private BroadcastReceiver mBroadcastReceiver = null;
        private int mNotificationCount;
        private NotificationManager mNotificationManager;
        private boolean mNotificationStart;
        private int mNotificationState;
        private Resources mResources;

        public VivoAutoCctNotification() {
            this.mResources = VivoAutoColorTempController.this.mContext.getResources();
            this.mNotificationManager = (NotificationManager) VivoAutoColorTempController.this.mContext.getSystemService("notification");
            registerNotificationChannel();
        }

        public void onStart() {
            this.mNotificationStart = true;
            IntentFilter filter = new IntentFilter("vivo.autocct.action.notification.deleted");
            filter.addAction("vivo.autocct.action.notification.click");
            this.mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.display.color.colormanager.VivoAutoColorTempController.VivoAutoCctNotification.1
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    if (intent == null || context == null) {
                        return;
                    }
                    VSlog.d(VivoAutoCctNotification.TAG, "onReceive: " + intent);
                    if (intent.getAction().equals("vivo.autocct.action.notification.deleted")) {
                        VivoAutoColorTempController.this.setAutoCctNotificationEnable(false);
                        return;
                    }
                    if (intent.getAction().equals("vivo.autocct.action.notification.click")) {
                        VivoAutoColorTempController.this.setAutoCctNotificationEnable(false);
                        Intent startActivityIntent = new Intent();
                        ComponentName component = new ComponentName("com.android.settings", "com.vivo.settings.VivoSubSettings");
                        startActivityIntent.setComponent(component);
                        startActivityIntent.setAction("android.intent.action.MAIN");
                        startActivityIntent.putExtra(":settings:show_fragment", "com.vivo.settings.display.ColorTempertureRegulationFragment");
                        context.startActivityAsUser(startActivityIntent, UserHandle.CURRENT);
                    }
                }
            };
            VivoAutoColorTempController.this.mContext.registerReceiver(this.mBroadcastReceiver, filter, 4);
            this.mNotificationCount = getNotificationCount();
            VSlog.d(TAG, "onStart: notification remaining count=" + this.mNotificationCount);
        }

        public void onStop() {
            if (this.mNotificationStart) {
                VSlog.d(TAG, "onStop");
                if (this.mBroadcastReceiver != null) {
                    VivoAutoColorTempController.this.mContext.unregisterReceiver(this.mBroadcastReceiver);
                    this.mBroadcastReceiver = null;
                }
                this.mNotificationStart = false;
            }
        }

        private PendingIntent pendingBroadcast(String action) {
            return PendingIntent.getBroadcastAsUser(VivoAutoColorTempController.this.mContext, 0, new Intent(action).setPackage(VivoAutoColorTempController.this.mContext.getPackageName()).setFlags(268435456), VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ, UserHandle.CURRENT);
        }

        public void sendNotification() {
            Bundle bundle = new Bundle();
            bundle.putInt("vivo.summaryIconRes", 50463919);
            bundle.putString("android.substName", this.mResources.getString(51250362));
            Notification.Builder builder = new Notification.Builder(VivoAutoColorTempController.this.mContext, CHANNEL_ID).setSmallIcon(50463918).setContentTitle(this.mResources.getString(51250099)).setContentText(this.mResources.getString(51250098)).setWhen(System.currentTimeMillis()).setShowWhen(true).setStyle(new Notification.BigTextStyle()).setAutoCancel(true).setDeleteIntent(pendingBroadcast("vivo.autocct.action.notification.deleted")).setContentIntent(pendingBroadcast("vivo.autocct.action.notification.click")).setExtras(bundle).setVisibility(1);
            Notification notification = builder.build();
            this.mNotificationManager.notify(1, notification);
            this.mNotificationState = 1;
            this.mNotificationCount = getNotificationCount();
            this.mNotificationCount--;
            setNotificationCount(this.mNotificationCount);
            VSlog.d(TAG, "sendNotification: notificationCount=" + this.mNotificationCount);
        }

        public void removeNotification() {
            if (this.mNotificationState == 1) {
                VSlog.d(TAG, "removeNotification");
                this.mNotificationManager.cancel(1);
                this.mNotificationState = 3;
                if (this.mNotificationCount == 0) {
                    onStop();
                }
            }
        }

        public boolean isNotificationPending() {
            return this.mNotificationState == 2;
        }

        public boolean isNotificationEnable() {
            int notificationCount = getNotificationCount();
            VSlog.d(TAG, "isNotificationEnable:" + (notificationCount > 0) + " notificationCount=" + notificationCount);
            return notificationCount > 0;
        }

        public void setNotificationCount(int count) {
            SystemProperties.set("persist.sys.cct_notification.count", Integer.toString(count));
            this.mNotificationCount = count;
        }

        public int getNotificationCount() {
            return SystemProperties.getInt("persist.sys.cct_notification.count", this.MAX_NOTIFICATION_TIME);
        }

        private void registerNotificationChannel() {
            NotificationChannel notificationChannel = this.mNotificationManager.getNotificationChannel(CHANNEL_ID);
            if (notificationChannel == null) {
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID, CHANNEL_ID, 4);
                channel.enableLights(false);
                this.mNotificationManager.createNotificationChannel(channel);
            }
        }
    }

    public void onStartUser(int userHandle) {
        VSlog.d(TAG, "onStartUser: userHandle=" + userHandle);
        if (this.mInitResult != 0) {
            return;
        }
        this.mCurrentUser = userHandle;
        if (this.mFirstTime) {
            initDefaultStatus();
        }
        this.mNightDisplayActivated = Boolean.valueOf(Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "night_display_activated", 0, this.mCurrentUser) == 1);
        if (this.mEtUtil != null) {
            this.mEtUtil.updateETdataForAcc(Boolean.valueOf(isActivated()), this.mNightDisplayActivated, this.mCurLevel);
            this.mEtUtil.setAccState(Boolean.valueOf(isActivated()));
        }
    }

    public void onSetUser(int userHandle) {
        VSlog.d(TAG, "onSetUser: userHandle=" + userHandle);
        if (this.mInitResult != 0) {
            return;
        }
        this.mCurrentUser = userHandle;
    }

    public void setUp(Context context, boolean needsLinear) {
        VSlog.d(TAG, "setUp");
        if (this.mInitResult != 0) {
            return;
        }
        if (this.mFirstTime) {
            this.mFirstTime = false;
        } else {
            initDefaultStatus();
        }
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(this.mColorDisplayService.mHandler) { // from class: com.android.server.display.color.colormanager.VivoAutoColorTempController.1
                /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                /* JADX WARN: Removed duplicated region for block: B:35:0x0086  */
                @Override // android.database.ContentObserver
                /*
                    Code decompiled incorrectly, please refer to instructions dump.
                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                */
                public void onChange(boolean r4, android.net.Uri r5) {
                    /*
                        r3 = this;
                        super.onChange(r4, r5)
                        if (r5 != 0) goto L7
                        r0 = 0
                        goto Lb
                    L7:
                        java.lang.String r0 = r5.getLastPathSegment()
                    Lb:
                        java.lang.StringBuilder r1 = new java.lang.StringBuilder
                        r1.<init>()
                        java.lang.String r2 = "onChange: setting="
                        java.lang.StringBuilder r1 = r1.append(r2)
                        java.lang.StringBuilder r1 = r1.append(r0)
                        java.lang.String r1 = r1.toString()
                        java.lang.String r2 = "VivoAutoColorTempController"
                        vivo.util.VSlog.d(r2, r1)
                        if (r0 == 0) goto Laf
                        int r1 = r0.hashCode()
                        switch(r1) {
                            case -1154343379: goto L7b;
                            case -750604455: goto L70;
                            case -318931208: goto L65;
                            case -318931203: goto L5a;
                            case -318931192: goto L4f;
                            case 800115245: goto L44;
                            case 1243373683: goto L39;
                            case 1598826617: goto L2e;
                            default: goto L2d;
                        }
                    L2d:
                        goto L86
                    L2e:
                        java.lang.String r1 = "vivo_debug_cct_factor"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L2d
                        r1 = 2
                        goto L87
                    L39:
                        java.lang.String r1 = "vivo_auto_cct_notification"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L2d
                        r1 = 1
                        goto L87
                    L44:
                        java.lang.String r1 = "night_display_activated"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L2d
                        r1 = 7
                        goto L87
                    L4f:
                        java.lang.String r1 = "vivo_debug_cct_r"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L2d
                        r1 = 3
                        goto L87
                    L5a:
                        java.lang.String r1 = "vivo_debug_cct_g"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L2d
                        r1 = 4
                        goto L87
                    L65:
                        java.lang.String r1 = "vivo_debug_cct_b"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L2d
                        r1 = 5
                        goto L87
                    L70:
                        java.lang.String r1 = "vivo_auto_eye_cct_enable"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L2d
                        r1 = 0
                        goto L87
                    L7b:
                        java.lang.String r1 = "vivo_debug_sensor_simulation"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L2d
                        r1 = 6
                        goto L87
                    L86:
                        r1 = -1
                    L87:
                        switch(r1) {
                            case 0: goto La9;
                            case 1: goto La3;
                            case 2: goto L9d;
                            case 3: goto L97;
                            case 4: goto L97;
                            case 5: goto L97;
                            case 6: goto L91;
                            case 7: goto L8b;
                            default: goto L8a;
                        }
                    L8a:
                        goto Laf
                    L8b:
                        com.android.server.display.color.colormanager.VivoAutoColorTempController r1 = com.android.server.display.color.colormanager.VivoAutoColorTempController.this
                        com.android.server.display.color.colormanager.VivoAutoColorTempController.m1223$$Nest$monNightDisplayActivatedChange(r1)
                        goto Laf
                    L91:
                        com.android.server.display.color.colormanager.VivoAutoColorTempController r1 = com.android.server.display.color.colormanager.VivoAutoColorTempController.this
                        com.android.server.display.color.colormanager.VivoAutoColorTempController.m1222$$Nest$monLightSensorSimulation(r1)
                        goto Laf
                    L97:
                        com.android.server.display.color.colormanager.VivoAutoColorTempController r1 = com.android.server.display.color.colormanager.VivoAutoColorTempController.this
                        com.android.server.display.color.colormanager.VivoAutoColorTempController.m1218$$Nest$monCctRgbChanged(r1)
                        goto Laf
                    L9d:
                        com.android.server.display.color.colormanager.VivoAutoColorTempController r1 = com.android.server.display.color.colormanager.VivoAutoColorTempController.this
                        com.android.server.display.color.colormanager.VivoAutoColorTempController.m1216$$Nest$monCctFactorChanged(r1)
                        goto Laf
                    La3:
                        com.android.server.display.color.colormanager.VivoAutoColorTempController r1 = com.android.server.display.color.colormanager.VivoAutoColorTempController.this
                        com.android.server.display.color.colormanager.VivoAutoColorTempController.m1217$$Nest$monCctNotificationChanged(r1)
                        goto Laf
                    La9:
                        com.android.server.display.color.colormanager.VivoAutoColorTempController r1 = com.android.server.display.color.colormanager.VivoAutoColorTempController.this
                        com.android.server.display.color.colormanager.VivoAutoColorTempController.m1215$$Nest$monAutoEyeCctEnableChanged(r1)
                    Laf:
                        return
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoAutoColorTempController.AnonymousClass1.onChange(boolean, android.net.Uri):void");
                }
            };
        }
        ContentResolver cr = context.getContentResolver();
        cr.registerContentObserver(Settings.System.getUriFor("vivo_auto_eye_cct_enable"), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_DEBUG_CCT_FACTOR), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_DEBUG_CCT_R), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_DEBUG_CCT_G), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_DEBUG_CCT_B), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_DEBUG_SENSOR_SIMULATION), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.System.getUriFor(VIVO_AUTO_CCT_NOTIFICATION), false, this.mContentObserver, this.mCurrentUser);
        cr.registerContentObserver(Settings.Secure.getUriFor("night_display_activated"), false, this.mContentObserver, this.mCurrentUser);
    }

    public void tearDown() {
        VSlog.d(TAG, "tearDown: currentUser=" + this.mCurrentUser);
        if (this.mInitResult != 0) {
            return;
        }
        sendAccEnableMsg(false);
        if (this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
        }
        if (this.mVivoAutoCctNotification != null && this.mCurrentUser == 0) {
            this.mVivoAutoCctNotification.onStop();
        }
    }

    public boolean setCalibrationForAutoCct(boolean bCalibrationMode) {
        VSlog.d(TAG, "setCalibrationForAutoCct: currentUser=" + this.mCurrentUser + " calibrationMode=" + bCalibrationMode);
        if (this.mInitResult != 0) {
            return false;
        }
        synchronized (this.mCalibrationLock) {
            if (this.mEnableCct && bCalibrationMode) {
                sendAccEnableMsg(false, true);
                this.mBkEnableCct = true;
                this.mNeedRestore = true;
            }
            this.mCalibrationMode = bCalibrationMode;
            if (!bCalibrationMode && this.mNeedRestore) {
                sendAccEnableMsg(this.mBkEnableCct, true);
                this.mNeedRestore = false;
            }
        }
        return true;
    }

    private boolean isColorTempActivated() {
        return this.mCurrentUser == -10000 || Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "night_display_activated", 0, this.mCurrentUser) == 0;
    }

    private double[] getCctColorTempFactor(int level) {
        double[] retVal = {1.0d, 1.0d, 1.0d};
        if (level <= 0 || level > this.mMaxAutoCctLevel) {
            VSlog.d(TAG, "getCctColorTempFactor invalid level=" + level);
            return retVal;
        }
        retVal[0] = this.mAutoCctLevel[level - 1][2].intValue() / 255.0d;
        retVal[1] = this.mAutoCctLevel[level - 1][3].intValue() / 255.0d;
        retVal[2] = this.mAutoCctLevel[level - 1][4].intValue() / 255.0d;
        VSlog.d(TAG, "getCctColorTempFactor level=" + level + " r=" + retVal[0] + " g=" + retVal[1] + " b=" + retVal[2]);
        if (this.mAutoCctLevel[level - 1].length >= 6) {
            VSlog.d(TAG, "getCctColorTempFactor colortemp=" + this.mAutoCctLevel[level - 1][5]);
        }
        return retVal;
    }

    private double[] getCctColorTempFactorV2(int level) {
        double[] retVal = {0.9684d, 1.0d, 1.1322d};
        if (level < 0 || this.mAutoCctLevelV2 == null || level > (this.mMaxAutoCctLevelV2 * this.mAutoCctLevelV2[0].length) - 1) {
            VSlog.d(TAG, "getCctColorTempFactorV2 invalid level=" + level + ", mMaxAutoCctLevelV2=" + this.mMaxAutoCctLevelV2 + ", mAutoCctLevelV2[0].length=" + (this.mAutoCctLevelV2 == null ? -1 : this.mAutoCctLevelV2[0].length));
            return retVal;
        }
        int luxlevel = level / this.mCctSize;
        int cctlevel = level % this.mCctSize;
        float colorTemp = this.mAutoCctLevelV2[luxlevel][cctlevel];
        VSlog.d(TAG, "getCctColorTempFactorV2 colorTemp:" + colorTemp + " mCCT:" + this.mCCT);
        double[] retVal2 = cct2Xyz(colorTemp + this.mCCT);
        return retVal2;
    }

    /* JADX WARN: Removed duplicated region for block: B:13:0x002d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private double[] cct2Xyz(float r17) {
        /*
            Method dump skipped, instructions count: 638
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoAutoColorTempController.cct2Xyz(float):double[]");
    }

    private int updateDebugCctProperty(float[] matrix) {
        if (matrix.length < 16) {
            return -1;
        }
        VSlog.d(TAG, "updateDebugCctProperty r=" + matrix[0] + " g=" + matrix[5] + " b=" + matrix[10]);
        SystemProperties.set(LcmProperty.VIVO_TEMP_COLOR_R, String.format("%.2f", Float.valueOf(matrix[0])));
        SystemProperties.set(LcmProperty.VIVO_TEMP_COLOR_G, String.format("%.2f", Float.valueOf(matrix[5])));
        SystemProperties.set(LcmProperty.VIVO_TEMP_COLOR_B, String.format("%.2f", Float.valueOf(matrix[10])));
        return 0;
    }

    private double[] getColorTempRGBFactor(int factor) {
        double ratio_r;
        double ratio_g;
        double ratio_b;
        double factor_g;
        double[] retVal = {0.0d, 0.0d, 0.0d};
        int min_colortemp_r = SystemProperties.getInt(LcmProperty.AUTOCCT_MINRED, 255);
        double factor_r = 1.0d;
        int min_colortemp_g = SystemProperties.getInt(LcmProperty.AUTOCCT_MINGREEN, 241);
        int min_colortemp_b = SystemProperties.getInt(LcmProperty.AUTOCCT_MINBLUE, 198);
        int max_colortemp_r = SystemProperties.getInt(LcmProperty.AUTOCCT_MAXRED, 238);
        int max_colortemp_g = SystemProperties.getInt(LcmProperty.AUTOCCT_MAXGREEN, 243);
        double factor_b = 1.0d;
        int max_colortemp_b = SystemProperties.getInt(LcmProperty.AUTOCCT_MAXBLUE, 255);
        if (factor < 0 || factor > 127) {
            ratio_r = 1.0d;
            ratio_g = 1.0d;
            ratio_b = 1.0d;
            if (factor > 127 && factor <= 255) {
                double factor_r2 = (255.0d - (((255.0d - min_colortemp_r) / 127.0d) * (factor - 128))) / 255.0d;
                double factor_g2 = (255.0d - (((255.0d - min_colortemp_g) / 127.0d) * (factor - 128))) / 255.0d;
                factor_r = factor_r2;
                factor_g = factor_g2;
                factor_b = (255.0d - (((255.0d - min_colortemp_b) / 127.0d) * (factor - 128))) / 255.0d;
            } else {
                factor_g = 1.0d;
            }
        } else {
            ratio_b = 1.0d;
            ratio_g = 1.0d;
            ratio_r = 1.0d;
            double factor_r3 = (max_colortemp_r + (((255.0d - max_colortemp_r) / 127.0d) * factor)) / 255.0d;
            double factor_g3 = (max_colortemp_g + (((255.0d - max_colortemp_g) / 127.0d) * factor)) / 255.0d;
            double factor_g4 = factor;
            factor_b = (max_colortemp_b + (((255.0d - max_colortemp_b) / 127.0d) * factor_g4)) / 255.0d;
            factor_g = factor_g3;
            factor_r = factor_r3;
        }
        retVal[0] = factor_r * ratio_r;
        retVal[1] = factor_g * ratio_g;
        retVal[2] = factor_b * ratio_b;
        return retVal;
    }

    public void setMatrix(int level) {
        if (SUPPORT_AUTO_EYE_CCT_V2.booleanValue()) {
            return;
        }
        if (this.mMatrix.length != 16) {
            VSlog.d(TAG, "The display transformation matrix must be 4x4");
            return;
        }
        if (this.mCurLevel == level) {
            VSlog.d(TAG, "Ignore same level=" + level);
            return;
        }
        Matrix.setIdentityM(this.mMatrix, 0);
        double[] dArr = {0.0d, 0.0d, 0.0d};
        double[] RGB = getCctColorTempFactor(level);
        this.mCurLevel = level;
        this.mMatrix[0] = (float) RGB[0];
        this.mMatrix[5] = (float) RGB[1];
        this.mMatrix[10] = (float) RGB[2];
        updateDebugCctProperty(this.mMatrix);
        VSlog.d(TAG, "setMatrix mMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
    }

    private void setFactorMatrix(int value) {
        if (this.mMatrix.length != 16) {
            VSlog.d(TAG, "The display transformation matrix must be 4x4");
            return;
        }
        VSlog.d(TAG, "setFactorMatrix value=" + value);
        Matrix.setIdentityM(this.mMatrix, 0);
        double[] dArr = {0.0d, 0.0d, 0.0d};
        double[] RGB = getColorTempRGBFactor(value);
        this.mMatrix[0] = (float) RGB[0];
        this.mMatrix[5] = (float) RGB[1];
        this.mMatrix[10] = (float) RGB[2];
        updateDebugCctProperty(this.mMatrix);
        VSlog.d(TAG, "setFactorMatrix mMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
    }

    private void setRgbMatrix(int r, int g, int b) {
        if (this.mMatrix.length != 16) {
            VSlog.d(TAG, "The display transformation matrix must be 4x4");
            return;
        }
        VSlog.d(TAG, "setRgbMatrix r=" + r + " g=" + g + " b=" + b);
        Matrix.setIdentityM(this.mMatrix, 0);
        double[] RGB = {r / 255.0d, g / 255.0d, b / 255.0d};
        this.mMatrix[0] = (float) RGB[0];
        this.mMatrix[5] = (float) RGB[1];
        this.mMatrix[10] = (float) RGB[2];
        updateDebugCctProperty(this.mMatrix);
        VSlog.d(TAG, "setRgbMatrix mMatrix R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
    }

    public float[] getMatrix() {
        VSlog.d(TAG, "getMatrix autoCctMatrix active=" + isActivated() + " R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
        return isActivated() ? this.mMatrix : this.MATRIX_IDENTITY;
    }

    public float[] getLinearMatrix() {
        VSlog.d(TAG, "getLinearMatrix R=" + this.mLinearMatrix3x3[0] + " G=" + this.mLinearMatrix3x3[4] + " B=" + this.mLinearMatrix3x3[8]);
        return this.mLinearMatrix3x3;
    }

    private int getCctSetting() {
        return this.mCurLevel;
    }

    public void setActivated(Boolean activated) {
        synchronized (this.mCalibrationLock) {
            if (activated == null) {
                super.setActivated((Boolean) null);
                return;
            }
            boolean activationStateChanged = activated.booleanValue() != isActivated();
            if (isActivatedStateNotSet() || activationStateChanged) {
                super.setActivated(activated);
                this.mEtUtil.updateETdataForAcc(activated, this.mNightDisplayActivated, this.mCurLevel);
                this.mEtUtil.setAccState(activated);
                this.mEnableCct = activated.booleanValue();
                VSlog.d(TAG, activated.booleanValue() ? "Turning on auto color temperature" : "Turning off auto color temperature");
                if (activated.booleanValue()) {
                    updateCctStatusChange();
                    enableSensorListen();
                    enablePowerListen();
                    setDefaultValue();
                    setMatrix(0);
                    updateGammaMode(true);
                } else {
                    setAutoCctNotificationEnable(false);
                    disableSensorListen();
                    disablePowerListen();
                    updateDebugCctProperty(this.MATRIX_IDENTITY);
                    updateCctStatusChange();
                    setMatrix(0);
                    applyColorMatrix(true, SUPPORT_AUTO_EYE_CCT_V2.booleanValue() ? (LcmFeature.CCT_V2_SWITCH_DIMMING_STEP * 1000) / 60 : CCT_TRANSTION_TIME);
                    updateGammaMode(false);
                }
                VSlog.d(TAG, "setActivated auto cct R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
            }
        }
    }

    public void setActivatedImediate(Boolean activated) {
        VSlog.d(TAG, activated.booleanValue() ? "Turning on auto color temperature" : "Turning off auto color temperature");
        this.mEtUtil.updateETdataForAcc(activated, this.mNightDisplayActivated, this.mCurLevel);
        this.mEtUtil.setAccState(activated);
        if (activated.booleanValue()) {
            enableSensorListen();
            enablePowerListen();
            setDefaultValue();
            setMatrix(0);
            updateGammaMode(true);
        } else {
            disableSensorListen();
            disablePowerListen();
            updateDebugCctProperty(this.MATRIX_IDENTITY);
            applyColorMatrix(false, SUPPORT_AUTO_EYE_CCT_V2.booleanValue() ? (LcmFeature.CCT_V2_SWITCH_DIMMING_STEP * 1000) / 60 : CCT_TRANSTION_TIME);
            updateGammaMode(false);
        }
        VSlog.d(TAG, "setActivatedImediate auto cct R=" + this.mMatrix[0] + " G=" + this.mMatrix[5] + " B=" + this.mMatrix[10]);
    }

    private void updateCctStatusChange() {
        int iLastState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_CCT_STATUS_CHANGE, 0, this.mCurrentUser);
        int iChange = iLastState == 0 ? 1 : 0;
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_CCT_STATUS_CHANGE, iChange, this.mCurrentUser);
    }

    private void updateGammaMode(boolean enable) {
        if (this.mNeedGammaSwitch) {
            if (enable) {
                VSlog.d(TAG, " Write node /sys/lcm/panel_info switch_gamma_b=0");
                VivoLcmUtils.writeKernelNode(LcmContext.LCM_PANEL_INFO_PATH, "switch_gamma_b=0");
            } else {
                VSlog.d(TAG, " Write node /sys/lcm/panel_info switch_gamma_b=1");
                VivoLcmUtils.writeKernelNode(LcmContext.LCM_PANEL_INFO_PATH, "switch_gamma_b=1");
            }
        }
    }

    public void updateDemoAutoCCT() {
        if (isAccessiblityAutoEyeCctEnabled()) {
            setAutoEyeCctEnabled(0);
        }
    }

    private void enableSensorListen() {
        enableLightSensorListen();
        if (this.mProximitySensor != null) {
            enableProxSensorListen();
        }
    }

    private void disableSensorListen() {
        disableLightSensorListen();
        if (this.mProximitySensor != null) {
            disableProxSensorListen();
        }
    }

    private void enableLightSensorListen() {
        if (!this.mEnableLightSensor) {
            if (this.mFrontAndRearCctFusion != null && this.mFrontAndRearCctFusion.isCctFusion()) {
                this.mFrontAndRearCctFusion.registerFrontAndRearCctFusionListener(this.mCctFusionListener);
            }
            this.mSensorManager.registerListener(this.mSensorEventListener, this.mLightSensor, 2);
            this.mEnableLightSensor = true;
            synchronized (this.mUnitTestLock) {
                this.mEnableLightSensorFortest = true;
            }
            this.mNear = false;
            this.mETPreSensorCCTTime = 0L;
            this.mETPreSensorCCTLevel = 0;
            if (this.mDebouncedLux != -1 && this.mDebouncedCct != -1) {
                sendETSensorCCT(-1, this.mDebouncedCct, 0L);
            }
        }
    }

    private void disableLightSensorListen() {
        if (this.mEnableLightSensor) {
            if (this.mFrontAndRearCctFusion != null && this.mFrontAndRearCctFusion.isCctFusion()) {
                this.mFrontAndRearCctFusion.unregisterFrontAndRearCctFusionListener();
            }
            this.mSensorManager.unregisterListener(this.mSensorEventListener);
            this.mEnableLightSensor = false;
            synchronized (this.mUnitTestLock) {
                this.mEnableLightSensorFortest = false;
            }
            sendETSensorCCT(-1, this.mDebouncedCct, 0L);
        }
    }

    private void enableProxSensorListen() {
        if (!this.mEnableProxSensor) {
            this.mSensorManager.registerListener(this.mProximityListener, this.mProximitySensor, 2);
            this.mEnableProxSensor = true;
            synchronized (this.mUnitTestLock) {
                this.mEnableProxSensorFortest = true;
            }
            this.mNear = false;
        }
    }

    public boolean testIsSensorListen() {
        boolean z;
        synchronized (this.mUnitTestLock) {
            z = this.mEnableLightSensorFortest && this.mEnableProxSensorFortest;
        }
        return z;
    }

    private void disableProxSensorListen() {
        if (this.mEnableProxSensor) {
            this.mSensorManager.unregisterListener(this.mProximityListener);
            this.mEnableProxSensor = false;
            synchronized (this.mUnitTestLock) {
                this.mEnableProxSensorFortest = false;
            }
        }
    }

    public int getLevel() {
        return 130;
    }

    public boolean isAvailable(Context context) {
        return SUPPORT_AUTO_EYE_CCT.booleanValue();
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        if (LcmFeature.CCT_V2_READ_MODE && !isSimuApple() && isActivated()) {
            this.mActHandler.removeMessages(16);
            Message message = this.mActHandler.obtainMessage();
            message.what = 16;
            message.obj = name;
            this.mActHandler.sendMessage(message);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    private int getDebugCctFactor() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DEBUG_CCT_FACTOR, 0, this.mCurrentUser);
    }

    private int getDebugRed() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DEBUG_CCT_R, 255, this.mCurrentUser);
    }

    private int getDebugGreen() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DEBUG_CCT_G, 255, this.mCurrentUser);
    }

    private int getDebugBlue() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DEBUG_CCT_B, 255, this.mCurrentUser);
    }

    private String getDebugSimulationCct() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_DEBUG_SENSOR_SIMULATION, this.mCurrentUser);
    }

    private boolean setDebugSimulationCct(String simulation) {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.putStringForUser(this.mContext.getContentResolver(), VIVO_DEBUG_SENSOR_SIMULATION, simulation, this.mCurrentUser);
    }

    public boolean isAccessiblityAutoEyeCctEnabled() {
        if (!SUPPORT_AUTO_EYE_CCT.booleanValue()) {
            return false;
        }
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_auto_eye_cct_enable", 0, this.mCurrentUser) != 0;
    }

    public void setAutoEyeCctEnabled(int value) {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        Settings.System.putIntForUser(this.mContext.getContentResolver(), "vivo_auto_eye_cct_enable", value, this.mCurrentUser);
    }

    private boolean isAccessiblityCctNotiFicationEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_AUTO_CCT_NOTIFICATION, 0, this.mCurrentUser) != 0;
    }

    private void applyColorMatrix(boolean bAnimated, int duration) {
        int i;
        VSlog.d(TAG, "applyColorMatrix bAnimated=" + bAnimated);
        Handler handler = this.mColorDisplayService.mHandler;
        if (bAnimated) {
            i = 15;
        } else {
            i = 14;
        }
        handler.removeMessages(i);
        Message message = this.mColorDisplayService.mHandler.obtainMessage();
        message.arg1 = duration;
        message.what = bAnimated ? 15 : 14;
        this.mColorDisplayService.mHandler.sendMessage(message);
        this.mIsSetedMatrix = true;
    }

    private Sensor getLightSensor() {
        return this.mSensorManager.getDefaultSensor(5);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getRectifiedLux(float light) {
        float rectifiedLux = light;
        if (this.mLightThreshold > 0.0f) {
            rectifiedLux = (500.0f * light) / this.mLightThreshold;
        }
        return Math.round(rectifiedLux);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isLuxChanged(int lux) {
        if (lux > this.mDebouncedLux) {
            int debounceLuxRatio = (int) (((lux - this.mDebouncedLux) * 100.0f) / this.mDebouncedLux);
            if (debounceLuxRatio < LcmFeature.CCT_UP_LUX_STEP) {
                return false;
            }
            return true;
        }
        if (lux < this.mDebouncedLux) {
            int debounceLuxRatio2 = (int) (((this.mDebouncedLux - lux) * 100.0f) / this.mDebouncedLux);
            if (debounceLuxRatio2 < LcmFeature.CCT_DOWN_LUX_STEP) {
                return false;
            }
            return true;
        }
        VSlog.d(TAG, "isLuxChanged: same lux");
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int findLevel(int cur, int start, int end, int step) {
        if (cur < start) {
            return 0;
        }
        if (cur > end) {
            int level = (end - start) / step;
            return level;
        }
        int quotient = (cur - start) / step;
        int remainder = (cur - start) % step;
        if (step / 2 >= remainder) {
            return quotient;
        }
        int level2 = quotient + 1;
        return level2;
    }

    public void testOnSensorChanged(SensorEvent event) throws InterruptedException {
        this.mSensorManager.unregisterListener(this.mSensorEventListener);
        if (this.mFrontAndRearCctFusion != null && this.mFrontAndRearCctFusion.isCctFusion()) {
            this.mFrontAndRearCctFusion.unregisterFrontAndRearCctFusionListener();
        }
        try {
            Thread.sleep(LcmFeature.CCT_DEBOUNCE_TIME);
        } catch (InterruptedException e) {
            VSlog.e(TAG, "InterruptedException:", e);
        }
        synchronized (this.mUnitTestLock) {
            this.mSensorTempFortest = event.values[6];
        }
        if (this.mCctSensorValue != -1) {
            this.mCctSensorValue = (int) event.values[6];
        }
        this.mSensorEventListener.onSensorChanged(event);
    }

    public class VDataCallback extends ISttDataCallback.Stub {
        public VDataCallback() {
        }

        @Override // vendor.vivo.hardware.vivodispcolor.ISttDataCallback
        public void DataCallback(int cct) throws RemoteException {
            VSlog.d(VivoAutoColorTempController.TAG, "DataCallback " + cct);
            if (LcmFeature.CCT_V2_READ_MODE && !VivoAutoColorTempController.this.isSimuApple() && VivoAutoColorTempController.this.isActivated()) {
                VivoAutoColorTempController.this.mActHandler.removeMessages(15);
                Message message = VivoAutoColorTempController.this.mActHandler.obtainMessage();
                message.what = 15;
                message.arg1 = cct;
                VivoAutoColorTempController.this.mActHandler.sendMessageDelayed(message, LcmFeature.CCT_UP_DELAY);
            }
        }

        @Override // vendor.vivo.hardware.vivodispcolor.ISttDataCallback
        public String getInterfaceHash() {
            return "";
        }

        @Override // vendor.vivo.hardware.vivodispcolor.ISttDataCallback
        public int getInterfaceVersion() {
            return 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code restructure failed: missing block: B:16:0x0051, code lost:
    
        r4 = r5 + 1;
     */
    /* JADX WARN: Code restructure failed: missing block: B:46:0x00c7, code lost:
    
        r10 = r12 + 1;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void handleETSensorCCT(android.os.Message r19) {
        /*
            Method dump skipped, instructions count: 420
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoAutoColorTempController.handleETSensorCCT(android.os.Message):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendETSensorCCT(int lux, int cct, long delay) {
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(17);
            Message message = this.mActHandler.obtainMessage();
            message.arg1 = lux;
            message.arg2 = cct;
            message.what = 17;
            this.mActHandler.sendMessageDelayed(message, delay);
        }
    }

    private class CctFusionListener implements FrontAndRearCctFusion.FrontAndRearCctFusionListener {
        private CctFusionListener() {
        }

        @Override // com.android.server.display.color.colormanager.FrontAndRearCctFusion.FrontAndRearCctFusionListener
        public void onCctChanged(float cct, float x, float y, float z) {
            synchronized (VivoAutoColorTempController.this.mLock) {
                if (cct <= 0.0f) {
                    return;
                }
                if (VivoAutoColorTempController.this.DEBUG) {
                    VSlog.d(VivoAutoColorTempController.TAG, "CctFusionListener cct = " + cct + ", x = " + x + ", y = " + y + ", z = " + z);
                }
                VivoAutoColorTempController.this.mCctSensorValue = (int) cct;
                VivoAutoColorTempController.this.onCctSensorChanged();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onCctSensorChanged() {
        if (!this.mInitCctMapSuccess || this.mIsDark || this.mIsLowerLux || this.mDebouncedLux == -1) {
            return;
        }
        int subcct = 0;
        int iCct = this.mCctSensorValue;
        if (this.DEBUG) {
            VSlog.d(TAG, "onCctSensorChanged: iCct=" + iCct);
        }
        if (iCct <= 0) {
            VSlog.d(TAG, "onCctSensorChanged: invalid cct");
            return;
        }
        if (iCct > LcmFeature.CCT_MAX_VALUE) {
            iCct = LcmFeature.CCT_MAX_VALUE;
            VSlog.d(TAG, "onCctSensorChanged: limit cct to " + iCct);
        }
        if (this.mLastAccLevel == -1) {
            this.mDebouncedCct = iCct;
        } else {
            long currentTime = System.currentTimeMillis();
            long debounceTime = this.mDebounceCctSensorTime + LcmFeature.CCT_DEBOUNCE_TIME;
            if (this.DEBUG) {
                VSlog.d(TAG, "onCctSensorChanged: debounceTime=" + debounceTime + " currentTime=" + currentTime);
            }
            boolean bCctChange = false;
            if (iCct > this.mDebouncedCct) {
                int debounceCct = iCct - this.mDebouncedCct;
                if (debounceCct >= this.mUpStep) {
                    bCctChange = true;
                }
            } else if (iCct < this.mDebouncedCct) {
                int debounceCct2 = this.mDebouncedCct - iCct;
                if (debounceCct2 >= this.mDownStep) {
                    bCctChange = true;
                }
            } else {
                VSlog.d(TAG, "onCctSensorChanged: same cct");
            }
            if (currentTime < debounceTime) {
                return;
            }
            this.mDebounceCctSensorTime = currentTime;
            if (!bCctChange) {
                return;
            }
            subcct = Math.abs(this.mDebouncedCct - iCct);
            this.mDebouncedCct = iCct;
        }
        sendETSensorCCT(this.mDebouncedLux, iCct, LcmFeature.CCT_UP_DELAY);
        int levelForSimuApple = 0;
        this.mCctlevel = findLevel(this.mDebouncedCct, this.mCctStart, this.mCctEnd, this.mCctStep);
        if (LcmFeature.CCT_V2_SIMULATE_APPLE) {
            for (int j = 0; j < this.mMaxAutoCctLevel; j++) {
                if (this.mDebouncedCct >= this.mAutoCctLevel[j][1].intValue() && ((j < this.mAutoCctLevel.length - 1 && this.mDebouncedCct < this.mAutoCctLevel[j + 1][1].intValue()) || j == this.mAutoCctLevel.length - 1)) {
                    levelForSimuApple = this.mAutoCctLevel[j][0].intValue();
                    break;
                } else {
                    if (this.mDebouncedCct < this.mAutoCctLevel[j][1].intValue()) {
                        break;
                    }
                }
            }
            if (this.DEBUG) {
                VSlog.d(TAG, "onSensorChanged: mDebouncedCct = " + this.mDebouncedCct + " levelForSimuApple=" + levelForSimuApple);
            }
        }
        int level = (this.mLuxlevel * this.mCctSize) + this.mCctlevel;
        if (this.DEBUG) {
            VSlog.d(TAG, "onCctSensorChanged: mDebouncedCct = " + this.mDebouncedCct + ", level=" + level + ", mLuxlevel=" + this.mLuxlevel + ", mCctlevel=" + this.mCctlevel);
        }
        onAccChange(level, levelForSimuApple, subcct);
    }

    private void startActThread() {
        this.mActThread = new HandlerThread("VivoActThread");
        if (this.mActThread != null) {
            this.mActThread.start();
            this.mActHandler = new ActHandler(this.mActThread.getLooper());
        }
    }

    private int quitActThread() {
        int iRet = 0;
        if (this.mActThread != null) {
            this.mActThread.quitSafely();
            try {
                this.mActThread.join();
            } catch (InterruptedException e) {
                VSlog.e(TAG, "InterruptedException:", e);
                iRet = -1;
            }
            this.mActThread = null;
        }
        return iRet;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String msgToString(int msg) {
        switch (msg) {
            case 2:
                return "MSG_POWER_ON";
            case 3:
                return "MSG_POWER_OFF";
            case 4:
                return "MSG_ACC_CHANGE";
            case 5:
                return "MSG_ACC_ENABLE_CHANGE";
            case 6:
                return "MSG_PROX_CHANGE";
            case 7:
                return "MSG_CCT_FACTOR_CHANGE";
            case 8:
                return "MSG_CCT_RGB_CHANGE";
            case 9:
                return "MSG_CCT_NOTIFICATION_CHANGE";
            case 10:
                return "MSG_CCT_LIGHTSENSOR_SIMULATION";
            case 11:
                return "MSG_ENTER_DARK";
            case 12:
                return "MSG_INIT_CCT";
            case 13:
                return "MSG_CCT_COLORMODE_CHANGE";
            case 14:
                return "MSG_CCT_INVERSION_CHANGE";
            case 15:
                return "MSG_CCT_STT_CHANGE";
            case 16:
                return "MSG_FOREGROUND_PACKAGE_CHANGE";
            case 17:
                return "MSG_CCT_ET_CHANGE";
            default:
                return "unkown";
        }
    }

    private class ActHandler extends Handler {
        public ActHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            VSlog.d(VivoAutoColorTempController.TAG, "handleMessage " + VivoAutoColorTempController.msgToString(msg.what));
            switch (msg.what) {
                case 2:
                    VivoAutoColorTempController.this.handlePowerOn();
                    break;
                case 3:
                    VivoAutoColorTempController.this.handlePowerOff();
                    break;
                case 4:
                    VivoAutoColorTempController.this.handleAccChange(msg);
                    break;
                case 5:
                    VivoAutoColorTempController.this.handleAccEnableChange(msg);
                    break;
                case 6:
                    VivoAutoColorTempController.this.handleProxChange(msg);
                    break;
                case 7:
                    VivoAutoColorTempController.this.handleCctFactorChange(msg);
                    break;
                case 8:
                    VivoAutoColorTempController.this.handleCctRgbChange(msg);
                    break;
                case 9:
                    VivoAutoColorTempController.this.handleCctNotificationChange(msg);
                    break;
                case 10:
                    VivoAutoColorTempController.this.handleCctLightSensorSimulation(msg);
                    break;
                case 11:
                    VivoAutoColorTempController.this.handleEnterDark();
                    break;
                case 12:
                    VivoAutoColorTempController.this.handleInitCct(msg);
                    break;
                case 13:
                    VivoAutoColorTempController.this.handleColorModeChange(msg);
                    break;
                case 14:
                    VivoAutoColorTempController.this.handleInversionChange(msg);
                    break;
                case 15:
                    VivoAutoColorTempController.this.handleSTTChange(msg);
                    break;
                case 16:
                    VivoAutoColorTempController.this.handleForegroundPackageChange(msg);
                    break;
                case 17:
                    VivoAutoColorTempController.this.handleETSensorCCT(msg);
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onPowerOn() {
        VSlog.d(TAG, "power on");
        synchronized (this.mPowerLock) {
            this.mPowerOn = true;
        }
        if (this.mActHandler != null) {
            this.mActHandler.sendEmptyMessage(2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onPowerOff() {
        VSlog.d(TAG, "power off");
        synchronized (this.mPowerLock) {
            this.mPowerOn = false;
        }
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(11);
            this.mEnterDark = false;
            this.mActHandler.sendEmptyMessage(3);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAccChange(int level, int levelForSimuApple, int subcct) {
        if (this.mLastAccLevel == level) {
            VSlog.d(TAG, "onAccChange: same level=" + level);
            return;
        }
        int delay = 0;
        if (this.mLastAccLevel != -1) {
            delay = level > this.mLastAccLevel ? LcmFeature.CCT_UP_DELAY : LcmFeature.CCT_DOWN_DELAY;
        }
        int subDelay = delay;
        if (subcct >= LcmFeature.CCT_UP_CCT_STEP) {
            int subDelay2 = (int) (delay + ((subcct - LcmFeature.CCT_UP_CCT_STEP) * this.mSubCctRatio));
            subDelay = Math.min(Math.max(subDelay2, delay), 20000);
        }
        VSlog.d(TAG, "onAccChange: update level=" + level + " subDelay =" + subDelay);
        this.mEtUtil.updateETdataForAcc(true, this.mNightDisplayActivated, this.mCurLevel);
        this.mLastAccLevel = level;
        this.mLastForSimuAppleLevel = levelForSimuApple;
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(11);
            this.mEnterDark = false;
            this.mActHandler.removeMessages(4);
            Message message = this.mActHandler.obtainMessage();
            message.arg1 = level;
            message.arg2 = levelForSimuApple;
            message.what = 4;
            this.mActHandler.sendMessageDelayed(message, subDelay);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onEnterDark() {
        if (this.mEnterDark) {
            return;
        }
        VSlog.d(TAG, "onEnterDark");
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(4);
            Message message = this.mActHandler.obtainMessage();
            message.what = 11;
            if (!this.mIsSetedMatrix) {
                this.mActHandler.sendMessage(message);
            } else {
                this.mActHandler.sendMessageDelayed(message, this.mDarkTime);
            }
            this.mEnterDark = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onColorModeChange(int mode) {
        VSlog.d(TAG, "onColorModeChange mode = " + mode);
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(4);
            Message message = this.mActHandler.obtainMessage();
            message.obj = Integer.valueOf(mode);
            message.what = 13;
            this.mActHandler.sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onCctFactorChanged() {
        int factor = getDebugCctFactor();
        VSlog.d(TAG, "onCctFactorChanged factor=" + factor);
        if (factor < 0 || factor > 255) {
            VSlog.e(TAG, "invalid factor");
            return;
        }
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(4);
            Message message = this.mActHandler.obtainMessage();
            message.obj = Integer.valueOf(factor);
            message.what = 7;
            this.mActHandler.sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onCctRgbChanged() {
        VSlog.d(TAG, "onCctRgbChanged");
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(4);
            Message message = this.mActHandler.obtainMessage();
            message.what = 8;
            this.mActHandler.sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onLightSensorSimulation() {
        VSlog.d(TAG, "onLightSensorSimulation");
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(4);
            Message message = this.mActHandler.obtainMessage();
            message.what = 10;
            this.mActHandler.sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onCctNotificationChanged() {
        boolean bEnable = isAccessiblityCctNotiFicationEnabled();
        VSlog.d(TAG, "onCctNotificationChanged enable=" + bEnable);
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(4);
            Message message = this.mActHandler.obtainMessage();
            message.obj = Boolean.valueOf(bEnable);
            message.what = 9;
            this.mActHandler.sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAutoEyeCctEnableChanged() {
        boolean bAutoEyeEnable = isAccessiblityAutoEyeCctEnabled();
        VSlog.d(TAG, "onAutoEyeCctEnableChanged bAutoEyeEnable=" + bAutoEyeEnable);
        sendAccEnableMsg(bAutoEyeEnable);
    }

    private void sendAccEnableMsg(boolean bEnable) {
        VSlog.d(TAG, "sendAccEnableMsg");
        synchronized (this.mCalibrationLock) {
            sendAccEnableMsg(bEnable, true);
        }
    }

    private void sendAccEnableMsg(boolean z, boolean z2) {
        if (this.mCalibrationMode) {
            VSlog.d(TAG, "don't deal cct enable msg since it still in calibration mode");
            this.mBkEnableCct = z;
        } else if (this.mActHandler != null) {
            this.mActHandler.removeMessages(4);
            this.mActHandler.removeMessages(11);
            Message messageObtainMessage = this.mActHandler.obtainMessage();
            messageObtainMessage.arg1 = z2 ? 1 : 0;
            messageObtainMessage.obj = Boolean.valueOf(z);
            messageObtainMessage.what = 5;
            this.mActHandler.sendMessage(messageObtainMessage);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onProxChange(boolean bNear) {
        if (this.mNear == bNear) {
            VSlog.d(TAG, "onProxChange same bNear=" + bNear);
            return;
        }
        VSlog.d(TAG, "onProxChange bNear=" + bNear);
        this.mNear = bNear;
        if (this.mActHandler != null) {
            this.mActHandler.removeMessages(4);
            Message message = this.mActHandler.obtainMessage();
            message.obj = Boolean.valueOf(bNear);
            message.what = 6;
            this.mActHandler.sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onNightDisplayActivatedChange() {
        if (this.mCurrentUser == -10000) {
            return;
        }
        if (isActivated()) {
            this.mEtUtil.updateETdataForAcc(true, this.mNightDisplayActivated, this.mCurLevel);
        }
        this.mNightDisplayActivated = Boolean.valueOf(Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "night_display_activated", 0, this.mCurrentUser) == 1);
    }

    private synchronized void setSTTEnable(Boolean enable) {
        if (LcmFeature.CCT_V2_READ_MODE && this.mSTTEnable != enable.booleanValue()) {
            VSlog.d(TAG, "setSTTEnable: " + enable + "  mSTTEnable = " + this.mSTTEnable);
            if (this.mVivoDispColor != null && this.mDataCallback != null) {
                if (enable.booleanValue()) {
                    this.mCCT = 0;
                    this.mVivoDispColor.registerSttDataCallback(this.mDataCallback);
                } else {
                    this.mVivoDispColor.unRegisterSttDataCallback();
                    if (isActivated() && this.mEnableLightSensor) {
                        this.mActHandler.removeMessages(15);
                        Message message = this.mActHandler.obtainMessage();
                        message.what = 15;
                        message.arg1 = 0;
                        this.mActHandler.sendMessage(message);
                    }
                }
            }
            this.mSTTEnable = enable.booleanValue();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePowerOn() {
        VSlog.d(TAG, "handlePowerOn");
        enableSensorListen();
        this.mEtUtil.updateETdataForAcc(true, this.mNightDisplayActivated, this.mCurLevel);
        if (this.mAppObserver != null) {
            onForegroundPackageChanged(this.mAppObserver.getForegroundAppPackageName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleEnterDark() {
        if (!isActivated()) {
            VSlog.d(TAG, "handleEnterDark isActivated is false");
            return;
        }
        VSlog.d(TAG, "handleEnterDark");
        if (isSimuApple()) {
            double[] RGB = {1.0d, 1.0d, 1.0d};
            RGB[0] = this.mDarkSimuAppRgb[0] / 255.0d;
            RGB[1] = this.mDarkSimuAppRgb[1] / 255.0d;
            RGB[2] = this.mDarkSimuAppRgb[2] / 255.0d;
            setColorTransformSimuApple(RGB, 3);
            return;
        }
        double[] dArr = {0.9684d, 1.0d, 1.1322d};
        float[] fArr = new float[9];
        double[] xyz = cct2Xyz(this.mDarkCct);
        float[] temp3x3 = xyz2LinearCcorrMatrix(xyz);
        setColorTransform(temp3x3, 3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePowerOff() {
        VSlog.d(TAG, "handlePowerOff");
        disableSensorListen();
        this.mEtUtil.updateETdataForAcc(false, this.mNightDisplayActivated, this.mCurLevel);
        setSTTEnable(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAccChange(Message msg) {
        if (!isActivated()) {
            VSlog.d(TAG, "handleAccChange isActivated is false");
            return;
        }
        int level = msg.arg1;
        int levelForSimuApple = msg.arg2;
        VSlog.d(TAG, "handleAccChange level=" + level);
        if (this.mVivoAutoCctNotification != null && this.mVivoAutoCctNotification.isNotificationEnable() && this.mCurrentUser == 0) {
            this.mVivoAutoCctNotification.sendNotification();
        }
        if (SUPPORT_AUTO_EYE_CCT_V2.booleanValue()) {
            setAutoCctV2(level, levelForSimuApple, true, false);
        } else {
            setMatrix(level);
            applyColorMatrix(true, CCT_TRANSTION_TIME);
        }
        synchronized (this.mUnitTestLock) {
            this.mAccTempFortest = this.mSensorTempFortest;
        }
        synchronized (this.mUnitTestSensorUpdateLock) {
            this.mUnitTestSensorUpdateLock.notifyAll();
        }
    }

    private void setAutoCctV2(int level, int levelForSimuApple, boolean animate, boolean isRefresh) {
        double[] dArr = {0.0d, 0.0d, 0.0d};
        float[] fArr = new float[9];
        boolean isSwitchSet = false;
        if (this.mCurLevel == level && !isRefresh) {
            VSlog.d(TAG, "setAutoCctV2 Ignore same level=" + level);
            return;
        }
        if (!this.mIsSetedMatrix) {
            isSwitchSet = true;
        }
        if (isSimuApple()) {
            double[] RGB = getCctColorTempFactor(levelForSimuApple);
            this.mCurLevel = levelForSimuApple;
            setColorTransformSimuApple(RGB, isSwitchSet ? 2 : 1);
            return;
        }
        double[] xyz = getCctColorTempFactorV2(level);
        float[] temp3x3 = xyz2LinearCcorrMatrix(xyz);
        this.mCurLevel = level;
        if (this.DEBUG) {
            for (int i = 0; i < temp3x3.length; i++) {
                VSlog.d(TAG, "setAutoCctV2 temp3x3[" + i + "] = " + temp3x3[i]);
            }
        }
        setColorTransform(temp3x3, isSwitchSet ? 2 : 1);
    }

    private void setColorTransformSimuApple(double[] RGB, int animateState) {
        float maxLc = (float) Math.pow(1.0d / RGB[1], 2.2d);
        setAutoTempLcCoefSetting(maxLc);
        if (this.DEBUG) {
            VSlog.d(TAG, "setColorTransformSimuApple normalized noLinear RGB R=" + RGB[0] + " G=" + RGB[1] + " B=" + RGB[2] + " maxLc=" + maxLc);
        }
        if (LcmFeature.CCT_V2_USE_NOLINEAR) {
            Matrix.setIdentityM(this.mMatrix, 0);
            this.mMatrix[0] = (float) RGB[0];
            this.mMatrix[5] = (float) RGB[1];
            this.mMatrix[10] = (float) RGB[2];
            updateDebugCctProperty(this.mMatrix);
            applyColorMatrix(animateState != 0, getAnimateStepOrTime(animateState));
            return;
        }
        for (int j = 0; j < RGB.length; j++) {
            RGB[j] = Math.pow(RGB[j], 2.2d);
            if (Double.isNaN(RGB[j])) {
                RGB[j] = 1.0d;
            }
        }
        if (this.DEBUG) {
            VSlog.d(TAG, "setColorTransformSimuApple Linear RGB R=" + RGB[0] + " G=" + RGB[1] + " B=" + RGB[2]);
        }
        float[] temp3x3 = new float[9];
        temp3x3[0] = (float) RGB[0];
        temp3x3[4] = (float) RGB[1];
        temp3x3[8] = (float) RGB[2];
        setColorTransformLinear(temp3x3, animateState);
    }

    private void setColorTransform(float[] matrix, int animateState) {
        if (LcmFeature.CCT_V2_USE_NOLINEAR) {
            float[] fArr = new float[3];
            float[] rgbIn = {1.0f, 1.0f, 1.0f};
            Matrix.setIdentityM(this.mMatrix, 0);
            float[] rgbOut = multiplyMM(matrix, 3, 3, rgbIn, 3, 1);
            for (int i = 0; i < rgbOut.length; i++) {
                if (this.DEBUG) {
                    VSlog.d(TAG, "setColorTransform rgbOuts[" + i + "] = " + rgbOut[i]);
                }
                rgbOut[i] = (float) Math.pow(rgbOut[i], 0.45454545454545453d);
                if (Float.isNaN(rgbOut[i])) {
                    rgbOut[i] = 1.0f;
                }
            }
            this.mMatrix[0] = rgbOut[0];
            this.mMatrix[5] = rgbOut[1];
            this.mMatrix[10] = rgbOut[2];
            applyColorMatrix(animateState != 0, getAnimateStepOrTime(animateState));
            return;
        }
        setColorTransformLinear(matrix, animateState);
    }

    private void setColorTransformLinear(float[] matrix, int animateState) {
        int ret = getAnimateStepOrTime(animateState);
        if (LcmFeature.CCT_V2_LINEAR_VIVOANIMATE) {
            float[] oldValue = this.mLinearMatrix3x3;
            if (!Arrays.equals(oldValue, matrix)) {
                System.arraycopy(matrix, 0, oldValue, 0, matrix.length);
            }
            applyTint(true, ret);
        } else if (this.mVivoDispColor != null) {
            this.mVivoDispColor.setColorTransformLinear(matrix, ret);
            float[] oldValue2 = this.mLinearMatrix3x3;
            if (!Arrays.equals(oldValue2, matrix)) {
                System.arraycopy(matrix, 0, oldValue2, 0, matrix.length);
            }
        }
        this.mIsSetedMatrix = true;
        VivoColorTemperatureController colorTempController = VivoColorTemperatureController.getInstance(this.mColorDisplayService, this.mContext);
        if (colorTempController != null) {
            colorTempController.sendRGB2Sensor();
        }
    }

    private int getAnimateStepOrTime(int animateState) {
        int ret = 1;
        if (LcmFeature.CCT_V2_USE_NOLINEAR || LcmFeature.CCT_V2_LINEAR_VIVOANIMATE) {
            switch (animateState) {
                case 0:
                    ret = 1;
                    break;
                case 1:
                    ret = CCT_TRANSTION_TIME;
                    break;
                case 2:
                    ret = (LcmFeature.CCT_V2_SWITCH_DIMMING_STEP * 1000) / 60;
                    break;
                case 3:
                    ret = this.mIsSetedMatrix ? LcmFeature.CCT_V2_DARK_TRANSTIONTIME : (LcmFeature.CCT_V2_SWITCH_DIMMING_STEP * 1000) / 60;
                    break;
            }
        } else {
            switch (animateState) {
                case 0:
                    ret = 1;
                    break;
                case 1:
                    ret = CCT_V2_DIMMING_STEP;
                    break;
                case 2:
                    ret = LcmFeature.CCT_V2_SWITCH_DIMMING_STEP;
                    break;
                case 3:
                    ret = this.mIsSetedMatrix ? (LcmFeature.CCT_V2_DARK_TRANSTIONTIME * 60) / 1000 : LcmFeature.CCT_V2_SWITCH_DIMMING_STEP;
                    break;
            }
        }
        VSlog.d(TAG, "getAnimateStepOrTime ret " + ret);
        return ret;
    }

    private float[] xyz2LinearCcorrMatrix(double[] xyz) {
        float[] fArr = new float[9];
        float[] fArr2 = new float[3];
        float[] fArr3 = new float[3];
        float[] lms3x3 = new float[9];
        float[] lc3x3 = new float[9];
        float[] xyzFloat = new float[3];
        float[] rgbIn = {1.0f, 1.0f, 1.0f};
        for (int i = 0; i < xyz.length; i++) {
            xyzFloat[i] = (float) xyz[i];
        }
        float[] lms = multiplyMM(this.mCat02Matrix, 3, 3, xyzFloat, 3, 1);
        lms3x3[0] = lms[0] / this.mLmsMatrixArray[this.mSettingsColorMode][0];
        lms3x3[4] = lms[1] / this.mLmsMatrixArray[this.mSettingsColorMode][1];
        lms3x3[8] = lms[2] / this.mLmsMatrixArray[this.mSettingsColorMode][2];
        float[] temp3x3 = multiplyMM(multiplyMM(multiplyMM(multiplyMM(this.mRgb2xyzInverseMatrixArray[this.mSettingsColorMode], 3, 3, this.mCat02InverseMatrix, 3, 3), 3, 3, lms3x3, 3, 3), 3, 3, this.mCat02Matrix, 3, 3), 3, 3, this.mRgb2xyzMatrixArray[this.mSettingsColorMode], 3, 3);
        float[] lc = multiplyMM(temp3x3, 3, 3, rgbIn, 3, 1);
        Arrays.sort(lc);
        float maxLc = lc[lc.length - 1];
        setAutoTempLcCoefSetting(maxLc);
        lc3x3[0] = 1.0f / maxLc;
        lc3x3[4] = 1.0f / maxLc;
        lc3x3[8] = 1.0f / maxLc;
        if (this.DEBUG) {
            for (int i2 = 0; i2 < lc.length; i2++) {
                VSlog.d(TAG, "xyz2LinearCcorrMatrix lc[" + i2 + "] = " + lc[i2]);
            }
            VSlog.d(TAG, "xyz2LinearCcorrMatrix maxLc = " + maxLc);
        }
        return multiplyMM(temp3x3, 3, 3, lc3x3, 3, 3);
    }

    private boolean setAutoTempLcCoefSetting(float coef) {
        float coef2 = coef * this.mBcRatio;
        if (coef2 < 1.0f) {
            coef2 = 1.0f;
        } else if (coef2 > 1.4f) {
            coef2 = 1.4f;
        }
        float beforeValue = Settings.Secure.getFloatForUser(this.mContext.getContentResolver(), COLOR_TEMPERATURE_COEF, 1.0f, -2);
        if (Math.abs(coef2 - beforeValue) < LcmFeature.CCT_LC_CHANGE_THRESHOLD) {
            return false;
        }
        boolean success = Settings.Secure.putFloatForUser(this.mContext.getContentResolver(), COLOR_TEMPERATURE_COEF, coef2, -2);
        return success;
    }

    private float[] multiplyMM(float[] matrix_a, int a_r, int a_c, float[] matrix_b, int b_r, int b_c) {
        float[] result = new float[a_r * b_c];
        if (a_c != b_r || matrix_a.length != a_r * a_c || matrix_b.length != b_r * b_c) {
            return result;
        }
        for (int i = 0; i < a_r; i++) {
            for (int j = 0; j < b_c; j++) {
                for (int k = 0; k < a_c; k++) {
                    int i2 = (i * b_c) + j;
                    result[i2] = result[i2] + (matrix_a[(i * a_r) + k] * matrix_b[(k * b_c) + j]);
                }
            }
        }
        return result;
    }

    private void setDefaultColorTransform(int animateState) {
        if (isSimuApple()) {
            double[] RGB = {1.0d, 1.0d, 1.0d};
            setColorTransformSimuApple(RGB, animateState);
        } else {
            float[] temp3x3 = {1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, 0.0f, 1.0f};
            setColorTransform(temp3x3, animateState);
            setAutoTempLcCoefSetting(1.0f);
        }
        this.mEnterDark = false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSimuApple() {
        return LcmFeature.CCT_V2_SIMULATE_APPLE && this.mSettingsColorMode == 1;
    }

    public void setSensorTempFortest(float temp) {
        synchronized (this.mUnitTestLock) {
            this.mSensorTempFortest = temp;
        }
    }

    public float getAccTempFortest() {
        float f;
        synchronized (this.mUnitTestLock) {
            f = this.mAccTempFortest;
        }
        return f;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAccEnableChange(Message msg) {
        int animated = msg.arg1;
        boolean enable = ((Boolean) msg.obj).booleanValue();
        VSlog.d(TAG, "handleAccEnableChange enable=" + enable);
        if (SUPPORT_AUTO_EYE_CCT_V2.booleanValue() && !enable) {
            setDefaultColorTransform(2);
        }
        if (animated == 0) {
            if (isActivated()) {
                setActivatedImediate(Boolean.valueOf(enable));
            }
        } else {
            setActivated(Boolean.valueOf(enable));
        }
        if (enable) {
            if (this.mAppObserver != null) {
                onForegroundPackageChanged(this.mAppObserver.getForegroundAppPackageName());
            }
        } else {
            setSTTEnable(false);
        }
        if (!enable && this.mActHandler != null) {
            this.mActHandler.removeMessages(4);
            this.mActHandler.removeMessages(11);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleProxChange(Message msg) {
        boolean near = ((Boolean) msg.obj).booleanValue();
        VSlog.d(TAG, "handleProxChange near=" + near);
        if (near) {
            disableLightSensorListen();
            return;
        }
        enableLightSensorListen();
        this.mCurLevel = -1;
        this.mLastAccLevel = -1;
        this.mDebouncedCct = -1;
        this.mDebouncedLux = -1;
        this.mDebounceTime = 0L;
        this.mDebounceCctSensorTime = 0L;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCctFactorChange(Message msg) {
        int factor = ((Integer) msg.obj).intValue();
        VSlog.d(TAG, "handleCctFactorChange factor=" + factor);
        setFactorMatrix(factor);
        applyColorMatrix(true, CCT_TRANSTION_TIME);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCctRgbChange(Message msg) {
        int r = getDebugRed();
        int g = getDebugGreen();
        int b = getDebugBlue();
        VSlog.d(TAG, "handleRgbChange rgb=(" + r + VivoWmsFoldUiUtil.COMMA_SEPARATOR + g + ",b" + b);
        if (r < 0 || r > 255 || g < 0 || g > 255 || b < 0 || b > 255) {
            VSlog.e(TAG, "invalid rgb=(" + r + VivoWmsFoldUiUtil.COMMA_SEPARATOR + g + ",b" + b);
        } else {
            setRgbMatrix(r, g, b);
            applyColorMatrix(true, CCT_TRANSTION_TIME);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCctNotificationChange(Message msg) {
        boolean bEnable = ((Boolean) msg.obj).booleanValue();
        VSlog.d(TAG, "handleCctNotificationChange enable =" + bEnable);
        if (bEnable) {
            if (this.mVivoAutoCctNotification != null && this.mVivoAutoCctNotification.isNotificationEnable() && this.mCurrentUser == 0) {
                setAutoCctNotificationEnable(true);
                this.mVivoAutoCctNotification.sendNotification();
                return;
            }
            return;
        }
        setAutoCctNotificationEnable(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleInitCct(Message msg) throws JSONException {
        initCctAlpha();
        this.mInitCctMapSuccess = true;
        synchronized (this.mUnitTestParseJsonLock) {
            this.mUnitTestParseJsonLock.notifyAll();
            VSlog.d(TAG, "mUnitTestParseJsonLock notifyAll");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleColorModeChange(Message msg) {
        if (msg.obj != null) {
            int mode = ((Integer) msg.obj).intValue();
            VSlog.d(TAG, "handleColorModeChange mSettingsColorMode = " + this.mSettingsColorMode + ", mLastAccLevel = " + this.mLastAccLevel + ", mode = " + mode);
            if (this.mEnterDark && !this.mActHandler.hasMessages(11)) {
                handleEnterDark();
            } else if (this.mLastAccLevel != -1) {
                setAutoCctV2(this.mLastAccLevel, this.mLastForSimuAppleLevel, true, true);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleInversionChange(Message msg) {
        VSlog.d(TAG, "handleInversionChange mSettingsColorMode = " + this.mSettingsColorMode + ", mLastAccLevel = " + this.mLastAccLevel + ", InversionEnabled = " + isAccessiblityInversionEnabled() + ", mEnterDark = " + this.mEnterDark);
        if (this.mEnterDark && !this.mActHandler.hasMessages(11)) {
            handleEnterDark();
        } else if (this.mLastAccLevel != -1) {
            setAutoCctV2(this.mLastAccLevel, this.mLastForSimuAppleLevel, true, true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSTTChange(Message msg) {
        this.mCCT = msg.arg1;
        if (this.mEnterDark && !this.mActHandler.hasMessages(11)) {
            handleEnterDark();
        } else if (this.mLastAccLevel != -1) {
            setAutoCctV2(this.mLastAccLevel, this.mLastForSimuAppleLevel, true, true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleForegroundPackageChange(Message msg) {
        if (this.mReadModeWhite != null && !this.mReadModeWhite.isEmpty()) {
            String name = (String) msg.obj;
            VSlog.d(TAG, "handleForegroundPackageChange = " + name);
            if (this.mReadModeWhite.contains(name)) {
                setSTTEnable(true);
            } else {
                setSTTEnable(false);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCctLightSensorSimulation(Message msg) {
        String cct = getDebugSimulationCct();
        if (cct != null) {
            VSlog.d(TAG, "handleCctLightSensorSimulation cct = " + cct);
            String[] valueString = cct.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
            float[] value = new float[5];
            for (int i = 0; i < valueString.length && i < value.length; i++) {
                try {
                    value[i] = Float.parseFloat(valueString[i]);
                } catch (Exception e) {
                    VivoLcmUtils.printStackTrace(e);
                }
            }
            if (value[0] == -1.0f && value[1] == -1.0f) {
                this.mSensorManager.unregisterListener(this.mSensorEventListener);
                if (this.mFrontAndRearCctFusion != null && this.mFrontAndRearCctFusion.isCctFusion()) {
                    this.mFrontAndRearCctFusion.unregisterFrontAndRearCctFusionListener();
                }
                this.mSensorManager.unregisterListener(this.mProximityListener);
                return;
            }
            if (this.mCctSensorValue != -1) {
                this.mCctSensorValue = (int) value[1];
            }
            this.mSensorEventListener.onSensorChanged(createLightSensorEvent(value[0], value[1]));
        }
    }

    private static SensorEvent createLightSensorEvent(float lux, float cct) throws IllegalAccessException, NoSuchMethodException, InstantiationException, SecurityException, IllegalArgumentException, InvocationTargetException {
        try {
            Constructor<SensorEvent> constr = SensorEvent.class.getDeclaredConstructor(Integer.TYPE);
            constr.setAccessible(true);
            SensorEvent event = constr.newInstance(7);
            event.values[0] = lux;
            event.values[6] = cct;
            event.values[4] = 4.0f;
            event.values[2] = 2.0f;
            return event;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static SensorEvent createCctSensorEvent(float cct, float x, float y, float z) throws IllegalAccessException, NoSuchMethodException, InstantiationException, SecurityException, IllegalArgumentException, InvocationTargetException {
        try {
            Constructor<SensorEvent> constr = SensorEvent.class.getDeclaredConstructor(Integer.TYPE);
            constr.setAccessible(true);
            SensorEvent event = constr.newInstance(4);
            event.values[0] = cct;
            event.values[1] = x;
            event.values[2] = y;
            event.values[3] = z;
            return event;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    class ScreenStatusReceiver extends BroadcastReceiver {
        ScreenStatusReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.intent.action.SCREEN_ON".equals(action)) {
                VSlog.d(VivoAutoColorTempController.TAG, "receive: " + action);
                VivoAutoColorTempController.this.onPowerOn();
            } else if ("android.intent.action.SCREEN_OFF".equals(action)) {
                VSlog.d(VivoAutoColorTempController.TAG, "receive: " + action);
                VivoAutoColorTempController.this.onPowerOff();
            }
        }
    }

    public void testPowerState(Context context, Intent intent) {
        this.mScreenStatusReceiver.onReceive(context, intent);
    }

    private void enablePowerListen() {
        if (!this.mEnableListenPower) {
            this.mScreenStatusReceiver = new ScreenStatusReceiver();
            IntentFilter screenStatusIF = new IntentFilter();
            screenStatusIF.addAction("android.intent.action.SCREEN_ON");
            screenStatusIF.addAction("android.intent.action.SCREEN_OFF");
            this.mContext.registerReceiver(this.mScreenStatusReceiver, screenStatusIF, 4);
            this.mEnableListenPower = true;
        }
    }

    private void disablePowerListen() {
        if (this.mEnableListenPower) {
            VSlog.d(TAG, "disablePowerListen");
            if (this.mScreenStatusReceiver != null) {
                this.mContext.unregisterReceiver(this.mScreenStatusReceiver);
                this.mScreenStatusReceiver = null;
            }
            this.mEnableListenPower = false;
        }
    }

    private boolean parseOdmCct() throws JSONException {
        JSONObject rawObj = VivoLcmUtils.getObjectByFile(LCM_AUTOCCT_FILE);
        if (rawObj != null) {
            JSONObject obj = VivoLcmUtils.getJsonPanelObject(rawObj);
            JSONArray acAutoCctMap = VivoLcmUtils.getArrayByObj(obj, "AutoCctMap");
            if (acAutoCctMap != null && acAutoCctMap.length() > 0) {
                this.mMaxAutoCctLevel = acAutoCctMap.length();
                this.mAutoCctLevel = new Integer[this.mMaxAutoCctLevel][];
                for (int i = 0; i < acAutoCctMap.length(); i++) {
                    try {
                        JSONArray subArr = acAutoCctMap.getJSONArray(i);
                        if (subArr != null && subArr.length() > 0) {
                            this.mAutoCctLevel[i] = new Integer[subArr.length()];
                            for (int j = 0; j < subArr.length(); j++) {
                                this.mAutoCctLevel[i][j] = Integer.valueOf(subArr.getString(j));
                                if (this.DEBUG) {
                                    VSlog.d(TAG, "mAutoCctLevel[" + j + "]=" + this.mAutoCctLevel[i][j]);
                                }
                            }
                        }
                    } catch (Exception e) {
                        VivoLcmUtils.printStackTrace(e);
                        return false;
                    }
                }
                return true;
            }
            return false;
        }
        return false;
    }

    private JSONArray getTable(JSONObject obj, String title) throws JSONException {
        if (obj != null) {
            try {
                if (!obj.has(title)) {
                    return null;
                }
                JSONArray outputTable = obj.getJSONArray(title);
                if (outputTable != null) {
                    return outputTable;
                }
                return null;
            } catch (JSONException e) {
                VSlog.e(TAG, "getTable: Failed to getJSONArray,got exception:" + e);
                return null;
            }
        }
        return null;
    }

    /* JADX WARN: Removed duplicated region for block: B:116:0x033f  */
    /* JADX WARN: Removed duplicated region for block: B:136:0x03a1  */
    /* JADX WARN: Removed duplicated region for block: B:140:0x03af  */
    /* JADX WARN: Removed duplicated region for block: B:160:0x0411  */
    /* JADX WARN: Removed duplicated region for block: B:164:0x0420  */
    /* JADX WARN: Removed duplicated region for block: B:171:0x043e  */
    /* JADX WARN: Removed duplicated region for block: B:175:0x044c  */
    /* JADX WARN: Removed duplicated region for block: B:191:0x04a3  */
    /* JADX WARN: Removed duplicated region for block: B:195:0x04b1  */
    /* JADX WARN: Removed duplicated region for block: B:202:0x04cf  */
    /* JADX WARN: Removed duplicated region for block: B:239:0x0585  */
    /* JADX WARN: Removed duplicated region for block: B:243:0x0591  */
    /* JADX WARN: Removed duplicated region for block: B:285:0x0653 A[Catch: Exception -> 0x0667, TRY_LEAVE, TryCatch #20 {Exception -> 0x0667, blocks: (B:283:0x064d, B:285:0x0653), top: B:361:0x064d }] */
    /* JADX WARN: Removed duplicated region for block: B:290:0x066d  */
    /* JADX WARN: Removed duplicated region for block: B:319:0x06f5  */
    /* JADX WARN: Removed duplicated region for block: B:409:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void initCctAlpha() throws org.json.JSONException {
        /*
            Method dump skipped, instructions count: 1790
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoAutoColorTempController.initCctAlpha():void");
    }

    void useDefaultAutoCctMap() {
        if (SUPPORT_AUTO_EYE_CCT_V2.booleanValue()) {
            this.mAutoCctLevelV2 = new float[][]{new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}, new float[]{4500.0f, 5000.0f, 5500.0f, 6000.0f, 6500.0f, 7000.0f, 7500.0f, 8000.0f, 8500.0f}};
            this.mMaxAutoCctLevelV2 = this.mAutoCctLevelV2.length;
            if (LcmFeature.CCT_V2_SIMULATE_APPLE) {
                useDefaultAutoCctLevel();
            }
            VSlog.d(TAG, "useDefaultAutoCctMap mMaxAutoCctLevelV2=" + this.mMaxAutoCctLevelV2);
            return;
        }
        useDefaultAutoCctLevel();
    }

    void useDefaultAutoCctLevel() {
        Integer numValueOf = Integer.valueOf(LcmProperty.DEFAULT_BLUELIGHT_MINRED);
        Integer[] numArr = {1, 0, 255, numValueOf, 217};
        Integer[] numArr2 = {2, 3500, 255, numValueOf, 220};
        Integer[] numArr3 = {3, 4000, 255, numValueOf, 222};
        Integer numValueOf2 = Integer.valueOf(AnimationUtils.INDICATOR_HIDE_DURATION);
        Integer numValueOf3 = Integer.valueOf(LcmProperty.DEFAULT_RGBGAIN_RATIOGREEN);
        Integer numValueOf4 = Integer.valueOf(FreezeResourceManager.FLAG_FROZEN_RELEASE_DEFAULT);
        this.mAutoCctLevel = new Integer[][]{numArr, numArr2, numArr3, new Integer[]{4, 4500, 255, numValueOf2, 227}, new Integer[]{5, 5000, 255, numValueOf3, 232}, new Integer[]{6, 5500, 255, numValueOf3, 236}, new Integer[]{7, 6000, 255, numValueOf3, 240}, new Integer[]{8, 6500, 255, 255, 243}, new Integer[]{9, 7000, 255, 255, 247}, new Integer[]{10, 7500, 255, 254, 249}, new Integer[]{11, 8000, 255, 255, numValueOf3}, new Integer[]{12, 8500, 255, 255, 254}, new Integer[]{13, 9000, numValueOf4, 255, 254}, new Integer[]{14, 9500, numValueOf4, 255, 255}, new Integer[]{15, 10000, 251, 254, 255}, new Integer[]{16, 10500, numValueOf2, 254, 255}, new Integer[]{17, 11000, 255, 255, 255}};
        this.mMaxAutoCctLevel = this.mAutoCctLevel.length;
        VSlog.d(TAG, "useDefaultAutoCctMap mMaxAutoCctLevel=" + this.mMaxAutoCctLevel);
    }

    private void endCctAnimator() {
        if (Looper.myLooper() != this.mColorDisplayService.mHandler.getLooper()) {
            this.mColorDisplayService.mHandler.post(new Runnable() { // from class: com.android.server.display.color.colormanager.VivoAutoColorTempController.4
                @Override // java.lang.Runnable
                public void run() {
                    VSlog.d(VivoAutoColorTempController.TAG, "endAnimator in other thread");
                    VivoAutoColorTempController.this.endAnimator();
                }
            });
        } else {
            VSlog.d(TAG, "endAnimator in display service thread");
            endAnimator();
        }
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (args.length >= 1) {
            if ("--autocctdump".equals(args[0])) {
                pw.println("********************* VIVO LCM AUTOCCT *********************");
                pw.println("Feature : FEATURE_AUTO_EYE_CCT");
                pw.println("    SUPPORT_AUTO_EYE_CCT_V2 : " + SUPPORT_AUTO_EYE_CCT_V2);
                pw.println("mSettingsColorMode : " + this.mSettingsColorMode);
                pw.println("Settings : ");
                pw.println("    VIVO_AUTO_EYE_CCT_ENABLE : " + isAccessiblityAutoEyeCctEnabled());
                pw.println("    VIVO_AUTO_CCT_NOTIFICATION: " + isAccessiblityCctNotiFicationEnabled());
                pw.println("    VIVO_DEBUG_CCT_FACTOR : " + getDebugCctFactor());
                pw.println("    VIVO_DEBUG_CCT_R : " + getDebugRed());
                pw.println("    VIVO_DEBUG_CCT_G: " + getDebugGreen());
                pw.println("    VIVO_DEBUG_CCT_B : " + getDebugBlue());
                pw.println("    VIVO_DEBUG_SENSOR_SIMULATION : " + getDebugSimulationCct());
                if (SUPPORT_AUTO_EYE_CCT_V2.booleanValue()) {
                    pw.println("mLinearMatrix3x3 : ");
                    StringBuilder matrixString = new StringBuilder();
                    matrixString.append("[");
                    for (int i = 0; i < this.mLinearMatrix3x3.length; i++) {
                        if (i == this.mLinearMatrix3x3.length - 1) {
                            matrixString.append(this.mLinearMatrix3x3[i]);
                            matrixString.append("]");
                        } else {
                            matrixString.append(this.mLinearMatrix3x3[i]);
                            matrixString.append(", ");
                        }
                    }
                    pw.println(matrixString);
                    return;
                }
                return;
            }
            if ("--autocctsimulation".equals(args[0])) {
                setDebugSimulationCct(args[1]);
                return;
            }
            if ("--registerSTT".equals(args[0])) {
                setSTTEnable(Boolean.valueOf(Boolean.parseBoolean(args[1])));
            } else if ("--autocctdebug".equals(args[0])) {
                this.DEBUG = Boolean.parseBoolean(args[1]);
                FrontAndRearCctFusion.DEBUG = Boolean.parseBoolean(args[1]);
            }
        }
    }

    private boolean isAccessiblityInversionEnabled() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_inversion_enabled", 0, this.mCurrentUser) != 0;
    }

    public boolean onInversionChanged() {
        if (SUPPORT_AUTO_EYE_CCT_V2.booleanValue() && isActivated()) {
            VSlog.d(TAG, "onInversionChanged");
            if (this.mActHandler != null) {
                this.mActHandler.removeMessages(4);
                Message message = this.mActHandler.obtainMessage();
                message.what = 14;
                this.mActHandler.sendMessage(message);
                return true;
            }
            return true;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    class ColorModeChangedListener implements VivoColorModeController.OnColorModeChangedListener {
        private ColorModeChangedListener() {
        }

        @Override // com.android.server.display.color.colormanager.VivoColorModeController.OnColorModeChangedListener
        public void onModeChanged(int mode) {
            if (VivoAutoColorTempController.SUPPORT_AUTO_EYE_CCT_V2.booleanValue() && mode <= 2) {
                if (VivoAutoColorTempController.this.mSettingsColorMode == mode) {
                    VSlog.d(VivoAutoColorTempController.TAG, "onModeChanged ignore same colormode");
                    return;
                }
                VivoAutoColorTempController.this.mSettingsColorMode = mode;
                if (VivoAutoColorTempController.this.isActivated()) {
                    VivoAutoColorTempController.this.onColorModeChange(mode);
                }
            }
        }

        @Override // com.android.server.display.color.colormanager.VivoColorModeController.OnColorModeChangedListener
        public void onFingerprintStateChanged(boolean fpstate) {
        }
    }

    private void applyTint(boolean animate, int duration) {
        if (this.mAnimator != null) {
            this.mAnimator.cancel();
        }
        if (this.mVivoDispColor == null) {
            return;
        }
        float[] tint_from = this.mVivoDispColor.getColorTransformLinear();
        float[] from = tint_from == null ? null : Arrays.copyOf(tint_from, tint_from.length);
        float[] tint_to = this.mLinearMatrix3x3;
        if (tint_to == null) {
            VSlog.e(TAG, "target matrix is null");
            return;
        }
        final float[] to = (float[]) tint_to.clone();
        if (from != null && to != null) {
            VSlog.d(TAG, " from: R=" + from[0] + " G=" + from[4] + " B=" + from[8] + " animate:" + animate + " duration=" + duration + " LcmFeature.CCT_INTERPOLATOR=" + LcmFeature.CCT_INTERPOLATOR);
            VSlog.d(TAG, " to: R=" + to[0] + " G=" + to[4] + " B=" + to[8]);
        }
        if (!animate) {
            this.mVivoDispColor.setColorTransformLinear(to, 1);
            return;
        }
        this.mAnimator = VivoLcmUtils.ColorDisplayValueAnimator.ofMatrix(this.mEvaluator, from, to);
        this.mAnimator.setDuration(duration);
        this.mAnimator.setInterpolator(android.view.animation.AnimationUtils.loadInterpolator(this.mContext, LcmFeature.CCT_INTERPOLATOR));
        this.mAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.display.color.colormanager.VivoAutoColorTempController$$ExternalSyntheticLambda0
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) {
                this.f$0.lambda$applyTint$0(valueAnimator);
            }
        });
        this.mAnimator.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.display.color.colormanager.VivoAutoColorTempController.5
            private boolean mIsCancelled;

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationCancel(Animator animator) {
                this.mIsCancelled = true;
            }

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) {
                if (!this.mIsCancelled) {
                    VivoAutoColorTempController.this.mVivoDispColor.setColorTransformLinear(to, 1);
                }
                VivoAutoColorTempController.this.mAnimator = null;
            }
        });
        this.mAnimator.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyTint$0(ValueAnimator animator) {
        float[] value = (float[]) animator.getAnimatedValue();
        this.mVivoDispColor.setColorTransformLinear(value, 1);
        ((VivoLcmUtils.ColorDisplayValueAnimator) animator).updateMinMaxComponents();
    }
}
