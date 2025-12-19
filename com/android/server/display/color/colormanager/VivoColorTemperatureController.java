package com.android.server.display.color.colormanager;

import android.R;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.hardware.display.DisplayManager;
import android.opengl.Matrix;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.view.Display;
import android.view.animation.AnimationUtils;
import com.android.server.LocalServices;
import com.android.server.accessibility.VivoAccessibilityNotificationManagerImpl;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.color.ColorDisplayService;
import com.android.server.display.color.DisplayTransformManager;
import com.android.server.display.color.VivoDispColor;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.color.displayenhance.VivoDisplayEnhanceManagerService;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.twilight.TwilightListener;
import com.android.server.twilight.TwilightManager;
import com.android.server.twilight.TwilightState;
import com.android.server.wm.VivoMultiWindowConfig;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.novatek.visdisplay.VisdisplaySetting;
import com.vivo.services.rms.ProcessList;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Iterator;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vendor.pixelworks.hardware.display.KernelConfig;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoColorTemperatureController implements AlarmManager.OnAlarmListener, TwilightListener, PackageActivityListener {
    private static final int CALIBRATION_VERSION_VIVO = 5;
    public static final int CCR_Deuteranomaly = 12;
    public static final int CCR_ElderMode = 14;
    public static final int CCR_Protanomaly = 11;
    public static final int CCR_Tritanomaly = 13;
    public static final String CHILD_MODE_EYE_PROTECTION_KEY = "children_mode_eyeprotection_key";
    private static final int COLOR_MODE_COLORTEMP = 4;
    private static final int COLOR_MODE_EYE_CARE = 1;
    private static final String COLOR_TEMPERATURE_COEF_SBD = "color_temperature_coef_sbd";
    public static final String COORDINATE_DATA_KEY = "coordinate_data_key";
    private static final int CT_STATE_AUTO_CCT = 8;
    private static final int CT_STATE_COLOR_TEMPERATURE_BAR = 6;
    private static final int CT_STATE_COLOR_TEMPERATURE_CIRCLE = 7;
    private static final int CT_STATE_DEMO_MODE = 9;
    private static final int CT_STATE_EYE_PROTECTION_CHILEDREN_KEY_MODE = 10;
    private static final int CT_STATE_EYE_PROTECTION_CHILEDREN_MODE = 3;
    private static final int CT_STATE_GAME_EYE_PROTECTION = 2;
    private static final int CT_STATE_NIGHTDISPLAY = 0;
    private static final int CT_STATE_NIGHTDISPLAY_PREVIEW = 1;
    private static final int CT_STATE_SLEEP_COLOR_TEMPERATURE = 5;
    private static final int CT_STATE_SMART_EYE_PROTECTION = 4;
    private static final int MSG_COLORMODE_CHANGE = 80;
    private static final int MSG_COLORTEMP_COORDINATE_CHANGE = 83;
    private static final int MSG_DEMO_TEMP_CHANGE = 84;
    private static final int MSG_EYEPROTECTION_PREVIEW_CHANGE = 82;
    private static final int MSG_FINGERSTATE_CHANGE = 81;
    private static final int MSG_INIT_HADFP_MODE = 20;
    private static final int MSG_SBDMATRIX_TO_SENSOR = 17;
    private static final int MSG_SET_GPU_MATRIX = 18;
    private static final int MSG_SET_NOVA_WHITEBALANC = 16;
    private static final int MSG_UPDATE_COLORTEMP = 86;
    private static final int MSG_VICOSLEEP_TEMP_CHANGE = 85;
    private static final int NOT_SET = -1;
    static final String TAG = "VivoColorTemperatureController";
    private static final int VICO_MODE_AUTO_LOW_BLUELIGHT = 1;
    private static final int VICO_MODE_DISABLE_LOW_BLUELIGHT = 0;
    private static final int VICO_MODE_MANUAL_LOW_BLUELIGHT = 2;
    public static final String VIVO_AUTO_EYE_CCT_ENABLE = "vivo_auto_eye_cct_enable";
    public static final String VIVO_AUTO_EYE_CCT_RATIO = "vivo_auto_eye_cct_ratio";
    public static final String VIVO_CCR_DEUTERANMALY_LEVEL = "accessibility_display_daltonizer_deuteranomaly_level";
    public static final String VIVO_CCR_ELDERMODE_LEVEL = "accessibility_display_daltonizer_elder_level";
    public static final String VIVO_CCR_PERSONALIZED_LEVEL = "accessibility_display_daltonizer_personalized_level";
    public static final String VIVO_CCR_PROTANOMALY_LEVEL = "accessibility_display_daltonizer_protanomaly_level";
    public static final String VIVO_CCR_TRITANOMALY_LEVEL = "accessibility_display_daltonizer_tritanomaly_level";
    private static final int VIVO_COLORTEMP_3DLUT = 2;
    private static final int VIVO_COLORTEMP_MATRIX = 1;
    private static final int VIVO_COLORTEMP_TYPE_BAR = 1;
    private static final int VIVO_COLORTEMP_TYPE_CIRCLE = 2;
    public static final String VIVO_COLOR_TEMPERATURE_COORDINATE_X = "vivo_color_temperature_coordinate_x";
    public static final String VIVO_COLOR_TEMPERATURE_COORDINATE_Y = "vivo_color_temperature_coordinate_y";
    public static final String VIVO_COLOR_TEMPERATURE_TYPE = "vivo_color_temperature_type";
    public static final String VIVO_DISPLAY_COLOR_MODE = "vivo_display_color_mode";
    public static final String VIVO_DISPLAY_COLOR_MODE_SETTING = "vivo_display_color_mode_setting";
    public static final String VIVO_NIGHT_DISPLAY_CHILD_MODE = "vivo_children_mode_enable";
    public static final String VIVO_NIGHT_DISPLAY_COLOR_TEMPERATURE = "vivo_night_display_color_temperature";
    public static final String VIVO_NIGHT_DISPLAY_EYECARE = "vivo_night_display_eyecare";
    public static final String VIVO_NIGHT_DISPLAY_EYEPROTECTION_RATIO = "vivo_night_display_eyeprotection_ratio";
    public static final String VIVO_NIGHT_DISPLAY_GAME_MODE = "is_game_mode";
    public static final String VIVO_NIGHT_DISPLAY_USER_AUTO_MODE = "vivo_night_display_user_auto_mode";
    public static final String VIVO_VICO_COLOR_TEMPERATURE_MODE = "vivo_vico_color_temperature_mode";
    public static final String VIVO_VICO_SLEEP_COLOR_TEMPERATURE = "vivo_vico_sleep_color_temperature";
    public static final String VIVO_VICO_SLEEP_COLOR_TEMPERATURE_EFFECT = "vivo_vico_sleep_color_temperature_effect";
    private AlarmManager mAlarmManager;
    private VivoLcmUtils.ColorDisplayValueAnimator mAnimator;
    private ApplicationPackageObserver mAppObserver;
    private VivoAutoColorTempController mAutoColorTempController;
    private int mCCRdefaultLevel;
    private int mCCRdeuteranomalyLevel;
    private int mCCRelderModeLevel;
    private int mCCRpersonalizedLevel;
    private int mCCRprotanomalyLevel;
    private boolean mCCRtest;
    private int mCCRtritanomalyLevel;
    private float mCTcoordinateX;
    private float mCTcoordinateY;
    private int mCircleColorTemperatureType;
    private ColorDisplayService mColorDisplayService;
    public VivoColorTemperatureFactor mColorFactor;
    private ColorHandler mColorHandler;
    public ColorModeChangedListener mColorModeListener;
    private boolean mColorTempEnable;
    private ColorTempHandler mColorTempHandler;
    private HandlerThread mColorTempThread;
    private BitSet mColorTemperatureState;
    private int mColorTemperatureType;
    private ContentObserver mContentObserver;
    private final Context mContext;
    private int mCurDaltonizerMode;
    private boolean mDemoEnable;
    private VivoLcmUtils.ColorDisplayEvaluator mEvaluator;
    private boolean mFactoryMode;
    private BroadcastReceiver mTimeChangedReceiver;
    private final TwilightManager mTwilightManager;
    private VivoDispColor mVivoDispColor;
    private VivoNightDisplayNotification mVivoNightDisplayNotification;
    private float[] mVivoReduceBrightFactor;
    private static volatile VivoColorTemperatureController mColorTemperatureController = null;
    protected static boolean mTestState = false;
    private static final int mCalibrationVersion = SystemProperties.getInt(LcmProperty.PANEL_CALIBRATION, 0);
    private static final boolean sIsQCOMPlatform = LcmContext.mIsQcom;
    public DisplayTransformManager mDtm = null;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private int mAutoMode = -1;
    private int mColorTemp = -1;
    private int mColorEyePro = -1;
    private Object mUnitTestLock = new Object();
    private int mColorMode = -1;
    private int mSettingsColorMode = 0;
    private int mVicoMode = -1;
    private boolean mEyeProEnable = true;
    private boolean mNotificationEnable = false;
    private final float[] mMatrix = new float[16];
    private final float[] mVicoSleepTempMatrix = new float[16];
    private int[] mVicoSleepOriginFactor = {255, 255, 255};
    private final float[] mGpuMatrix = new float[16];
    private int mGpuColorTemp = 127;
    private float[] mVivoCalibrationNovaRgbFactor = {1.0f, 0.968f, 0.898f};
    private boolean mHadFingerprintMode = false;
    private boolean mInitHadFpMode = false;
    private boolean mBackupInversionColorForAod = false;
    private boolean mFingerprintStateOn = false;
    private boolean mAutoAdaptiveColorTempEnable = false;
    private boolean mIsVicoSleepTempEnabledEffect = false;
    private boolean mIsSBD2SensorTaskCancel = true;
    private float[] mSBDCcorrColorMatrix = {1.0f, 1.0f, 1.0f};
    private boolean mIsSystemChildSettings = false;
    private String mCurForegroundPackageName = VivoMultiWindowConfig.KEY_DEFAULT;
    private volatile boolean mScreenOn = true;
    private Object mEyeProPreviewLock = new Object();
    private final Object mInversionColorLock = new Object();

    private VivoColorTemperatureController(ColorDisplayService colorDisplayService, Context context) {
        boolean z;
        this.mColorDisplayService = null;
        this.mColorHandler = null;
        this.mVivoNightDisplayNotification = null;
        this.mColorFactor = null;
        this.mAlarmManager = null;
        this.mAppObserver = null;
        if (LcmProperty.getInt(LcmProperty.VIVO_DEMO_MODEL, 0) != 1) {
            z = false;
        } else {
            z = true;
        }
        this.mDemoEnable = z;
        this.mFactoryMode = LcmProperty.getBoolean(LcmProperty.FACTORY_MODE);
        this.mVivoDispColor = null;
        this.mCurDaltonizerMode = -1;
        this.mCCRdeuteranomalyLevel = 9;
        this.mCCRprotanomalyLevel = 9;
        this.mCCRtritanomalyLevel = 9;
        this.mCCRelderModeLevel = 9;
        this.mCCRpersonalizedLevel = 9;
        this.mCCRdefaultLevel = 5;
        this.mCCRtest = false;
        this.mColorTemperatureType = LcmFeature.mColorTemperatureType;
        this.mCircleColorTemperatureType = (!this.mDemoEnable || this.mFactoryMode) ? LcmFeature.mCircleColorTemperature : 1;
        this.mCTcoordinateX = 0.0f;
        this.mCTcoordinateY = 0.0f;
        this.mColorTempEnable = false;
        this.mAutoColorTempController = null;
        this.mColorTemperatureState = new BitSet();
        this.mEvaluator = new VivoLcmUtils.ColorDisplayEvaluator(new float[1]);
        this.mContext = context;
        this.mColorDisplayService = colorDisplayService;
        this.mColorHandler = new ColorHandler(this.mColorDisplayService.mHandler.getLooper());
        if ("vos".equals(LcmContext.mOsName) || LcmContext.mRomVersion < 13.0f) {
            this.mVivoNightDisplayNotification = new VivoNightDisplayNotification();
        } else {
            VSlog.d(TAG, "No need to create mVivoNightDisplayNotification on version:" + LcmContext.mRomVersion + " osName:" + LcmContext.mOsName);
        }
        startColorTempThread();
        this.mColorFactor = new VivoColorTemperatureFactor();
        this.mColorModeListener = new ColorModeChangedListener();
        if (LcmFeature.SUPPORT_AUTO_EYE_CCT.booleanValue()) {
            this.mAutoColorTempController = VivoAutoColorTempController.getInstance(colorDisplayService, context);
        }
        if (LcmFeature.mSuppoerVivoColorCorrection || LcmFeature.mSupportVicoModeColorTemp || this.mColorTemperatureType > 1) {
            this.mVivoDispColor = VivoDispColor.getInstance(context);
        }
        if (LcmFeature.mSupportSBDV1 || LcmFeature.mGameEyeproV2) {
            this.mAppObserver = ApplicationPackageObserver.getInstance(context);
            this.mAppObserver.registerListener(this);
        }
        if (LcmFeature.mSupportVicoSleepColorTemp) {
            this.mAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
        }
        this.mTwilightManager = (TwilightManager) LocalServices.getService(TwilightManager.class);
        Matrix.setIdentityM(this.mMatrix, 0);
    }

    public static VivoColorTemperatureController getInstance(ColorDisplayService colorDisplayService, Context context) {
        if (mColorTemperatureController == null) {
            synchronized (VivoColorTemperatureController.class) {
                if (mColorTemperatureController == null) {
                    mColorTemperatureController = new VivoColorTemperatureController(colorDisplayService, context);
                }
            }
        }
        return mColorTemperatureController;
    }

    public void setUp(int userHandle) {
        this.mCurrentUser = userHandle;
        VSlog.d(TAG, "setUp: currentUser=" + this.mCurrentUser + " mUserActivated=" + isActivatedSetting() + " mAutoMode=" + this.mAutoMode);
        this.mAutoMode = getNightDisplayAutoModeSetting();
        this.mColorTemp = getColorTemperatureSetting();
        this.mColorEyePro = getEyeProtectionSetting();
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(this.mColorDisplayService.mHandler) { // from class: com.android.server.display.color.colormanager.VivoColorTemperatureController.1
                /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                /* JADX WARN: Removed duplicated region for block: B:68:0x0118  */
                @Override // android.database.ContentObserver
                /*
                    Code decompiled incorrectly, please refer to instructions dump.
                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                */
                public void onChange(boolean r17, android.net.Uri r18) throws org.json.JSONException, android.os.RemoteException {
                    /*
                        Method dump skipped, instructions count: 1520
                        To view this dump change 'Code comments level' option to 'DEBUG'
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoColorTemperatureController.AnonymousClass1.onChange(boolean, android.net.Uri):void");
                }
            };
        }
        ArrayList<String> secureList = new ArrayList<>();
        ArrayList<String> systemList = new ArrayList<>();
        secureList.add(VIVO_NIGHT_DISPLAY_COLOR_TEMPERATURE);
        secureList.add(VIVO_NIGHT_DISPLAY_EYECARE);
        systemList.add(CHILD_MODE_EYE_PROTECTION_KEY);
        systemList.add("is_game_mode");
        if (LcmFeature.mGameEyeproV1) {
            secureList.add(VIVO_NIGHT_DISPLAY_EYEPROTECTION_RATIO);
        }
        if (LcmFeature.SUPPORT_AUTO_EYE_CCT.booleanValue()) {
            secureList.add(VivoAutoColorTempController.VIVO_COLOR_CCT_STATUS_CHANGE);
            secureList.add(VIVO_AUTO_EYE_CCT_RATIO);
        }
        if (Settings.Secure.getStringForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_CHILD_MODE, this.mCurrentUser) == null) {
            systemList.add(VIVO_NIGHT_DISPLAY_CHILD_MODE);
            this.mIsSystemChildSettings = true;
        } else {
            secureList.add(VIVO_NIGHT_DISPLAY_CHILD_MODE);
            this.mIsSystemChildSettings = false;
        }
        if (LcmFeature.mSupportVicoSleepColorTemp) {
            secureList.add(VIVO_VICO_SLEEP_COLOR_TEMPERATURE);
            secureList.add(VIVO_VICO_SLEEP_COLOR_TEMPERATURE_EFFECT);
        }
        if (LcmFeature.mSupportVicoModeColorTemp) {
            secureList.add(VIVO_VICO_COLOR_TEMPERATURE_MODE);
        }
        if (LcmFeature.mColorTemperatureType == 3) {
            secureList.add(VIVO_COLOR_TEMPERATURE_TYPE);
        }
        if (LcmFeature.mSuppoerVivoColorCorrection) {
            this.mCurDaltonizerMode = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer", -1, this.mCurrentUser);
            this.mCCRdeuteranomalyLevel = initCCRLevel(VIVO_CCR_DEUTERANMALY_LEVEL);
            this.mCCRprotanomalyLevel = initCCRLevel(VIVO_CCR_PROTANOMALY_LEVEL);
            this.mCCRtritanomalyLevel = initCCRLevel(VIVO_CCR_TRITANOMALY_LEVEL);
            this.mCCRelderModeLevel = initCCRLevel(VIVO_CCR_ELDERMODE_LEVEL);
            this.mCCRpersonalizedLevel = initCCRLevel(VIVO_CCR_PERSONALIZED_LEVEL);
            secureList.add("accessibility_display_daltonizer_enabled");
            secureList.add("accessibility_display_daltonizer");
            secureList.add(VIVO_CCR_DEUTERANMALY_LEVEL);
            secureList.add(VIVO_CCR_PROTANOMALY_LEVEL);
            secureList.add(VIVO_CCR_TRITANOMALY_LEVEL);
            secureList.add(VIVO_CCR_ELDERMODE_LEVEL);
            secureList.add(VIVO_CCR_PERSONALIZED_LEVEL);
            onAccessibilityDaltonizerChanged();
        }
        registerDispColorContentObserver(secureList, systemList);
        if (this.mVivoNightDisplayNotification != null && this.mVivoNightDisplayNotification.isNotificationEnable() && userHandle == 0) {
            setNightDisplayNotificationEnable(true);
        }
        if (LcmFeature.mSupportVicoSleepColorTemp) {
            vicoSleepColorTempStop();
            if (isVicoSleepTempEnabledSetting()) {
                vicoSleepColorTempStart();
            }
        }
        if (this.mAutoColorTempController != null) {
            boolean cct = this.mAutoColorTempController.isAccessiblityAutoEyeCctEnabled();
            updateColorTemperatureState(8, cct);
        }
        boolean cct2 = isChildrenMode();
        if (cct2) {
            VSlog.i(TAG, "SetUp Finished isChildrenMode");
            updateColorTemperatureState(3, true);
            updateColorTemperatureState(10, isChildrenModeEyeProtectionKeyOn());
        } else {
            updateColorTemperatureState(3, false);
            updateDemoTemp();
        }
        if (updateNightDisplayColorMatirx() == 1) {
            applyNightDisplayColorMatrix(false);
        }
    }

    private void startColorTempThread() {
        this.mColorTempThread = new HandlerThread("VivoColorTempThread");
        if (this.mColorTempThread != null) {
            this.mColorTempThread.start();
            this.mColorTempHandler = new ColorTempHandler(this.mColorTempThread.getLooper());
        }
    }

    private void quitColorTempThread() {
        if (this.mColorTempThread != null) {
            this.mColorTempThread.quitSafely();
            try {
                this.mColorTempThread.join();
            } catch (InterruptedException e) {
                VSlog.e(TAG, "InterruptedException:", e);
            }
            this.mColorTempThread = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateColorTemperatureState(int state, boolean activated) {
        this.mColorTemperatureState.set(state, activated);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int updateNightDisplayColorMatirx() throws JSONException {
        double[] RGB = {1.0d, 1.0d, 1.0d};
        int needUpdate = 0;
        float ratio = 1.0f;
        if (LcmFeature.mGameEyeproV1 && this.mColorTemperatureState.get(2)) {
            ratio = getEyeProtectionGameRatio();
        }
        if (this.mColorTemperatureState.get(8)) {
            float cct_ratio = getAutoEyeCctRatio();
            ratio *= cct_ratio;
            VSlog.d(TAG, "cct support cct_ratio=" + cct_ratio + ", ratio=" + ratio);
        }
        int mode = sIsQCOMPlatform ? this.mSettingsColorMode : this.mColorMode;
        boolean lutColorTemperatureOn = false;
        if (this.mColorTemperatureState.get(3)) {
            if (this.mColorTemperatureState.get(10)) {
                RGB = this.mColorFactor.getBlueLightRGBFactor((int) (this.mColorEyePro * ratio), mode);
            } else if (this.mColorTemperatureState.get(7)) {
                if (this.mCircleColorTemperatureType == 1) {
                    RGB = this.mColorFactor.getCircleColorRGB(this.mCTcoordinateX, this.mCTcoordinateY, this.mSettingsColorMode);
                } else {
                    Arrays.fill(RGB, 1.0d);
                    lutColorTemperatureOn = true;
                }
            } else if (this.mColorTemperatureState.get(6)) {
                this.mGpuColorTemp = this.mColorTemp;
                RGB = this.mColorFactor.getColorTempRGBFactor(this.mColorTemp, mode);
            }
        } else if (this.mColorTemperatureState.get(1)) {
            RGB = this.mColorFactor.getBlueLightRGBFactor((int) (this.mColorEyePro * ratio), mode);
        } else if (this.mColorTemperatureState.get(5)) {
            RGB[0] = 1.0f - ((1.0f - this.mVicoSleepTempMatrix[0]) * ratio);
            RGB[1] = 1.0f - ((1.0f - this.mVicoSleepTempMatrix[5]) * ratio);
            RGB[2] = 1.0f - ((1.0f - this.mVicoSleepTempMatrix[10]) * ratio);
        } else if (this.mColorTemperatureState.get(0)) {
            if (!LcmFeature.mGameEyeproV2 || !this.mColorTemperatureState.get(2)) {
                this.mGpuColorTemp = ((int) ratio) * this.mColorEyePro;
                RGB = this.mColorFactor.getBlueLightRGBFactor((int) (this.mColorEyePro * ratio), mode);
            } else {
                RGB = this.mColorFactor.getGameV2RGBArray(this.mSettingsColorMode);
            }
        } else if (this.mColorTemperatureState.get(4)) {
            if (LcmFeature.mGameEyeproV2 && this.mColorTemperatureState.get(2)) {
                RGB = this.mColorFactor.getGameV2RGBArray(this.mSettingsColorMode);
            } else if (!LcmFeature.mSupportSBDV3) {
                RGB = this.mColorFactor.getSBD5200KColorTempFactor(mode, ratio);
            }
        } else if (this.mColorTemperatureState.get(8)) {
            Arrays.fill(RGB, 1.0d);
        } else if (this.mColorTemperatureState.get(9)) {
            RGB = this.mColorFactor.getColorTempRGBFactor(this.mColorTemp, mode);
        } else if (this.mColorTemperatureState.get(7)) {
            if (this.mCircleColorTemperatureType == 1) {
                RGB = this.mColorFactor.getCircleColorRGB(this.mCTcoordinateX, this.mCTcoordinateY, this.mSettingsColorMode);
            } else {
                Arrays.fill(RGB, 1.0d);
                lutColorTemperatureOn = true;
            }
        } else if (this.mColorTemperatureState.get(6)) {
            this.mGpuColorTemp = this.mColorTemp;
            RGB = this.mColorFactor.getColorTempRGBFactor(this.mColorTemp, mode);
        }
        if (Math.abs(this.mMatrix[0] - RGB[0]) > 1.0E-5d || Math.abs(this.mMatrix[5] - RGB[1]) > 1.0E-5d || Math.abs(this.mMatrix[10] - RGB[2]) > 1.0E-5d) {
            Matrix.setIdentityM(this.mMatrix, 0);
            this.mMatrix[0] = (float) RGB[0];
            this.mMatrix[5] = (float) RGB[1];
            this.mMatrix[10] = (float) RGB[2];
            needUpdate = 1;
            onNovaWhiteBalanceChange();
            onGpuFingerprintColorMatrixChange();
            if (this.mAutoAdaptiveColorTempEnable) {
                notifyColorTempMatrixForSBD();
            }
        }
        if (this.mCircleColorTemperatureType == 2 && lutColorTemperatureOn != this.mColorTempEnable) {
            this.mColorTempEnable = lutColorTemperatureOn;
            this.mVivoDispColor.setColorTemperatureCoordinate(lutColorTemperatureOn, true, this.mCTcoordinateX, this.mCTcoordinateY, this.mSettingsColorMode);
        }
        VSlog.d(TAG, "updateNightDisplayColorMatirx:" + this.mMatrix[0] + " " + this.mMatrix[5] + " " + this.mMatrix[10] + ", " + this.mColorTemperatureState.toString() + "; color mode:" + mode + ",needUpdate: " + needUpdate);
        return needUpdate;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyNightDisplayColorMatrix(boolean immediate) {
        if (immediate) {
            this.mColorDisplayService.mHandler.sendEmptyMessage(2);
        } else {
            this.mColorDisplayService.mHandler.sendEmptyMessage(3);
        }
    }

    private void onNovaWhiteBalanceChange() {
        if (this.mColorTempHandler != null) {
            this.mColorTempHandler.removeMessages(16);
            Message message = this.mColorTempHandler.obtainMessage();
            message.what = 16;
            this.mColorTempHandler.sendMessage(message);
        }
    }

    private void onGpuFingerprintColorMatrixChange() {
        if (sIsQCOMPlatform) {
            if (!this.mInitHadFpMode) {
                if (this.mColorTempHandler != null) {
                    this.mColorTempHandler.removeMessages(20);
                    Message message = this.mColorTempHandler.obtainMessage();
                    message.what = 20;
                    this.mColorTempHandler.sendMessage(message);
                    return;
                }
                return;
            }
            if (this.mHadFingerprintMode && this.mColorTempHandler != null) {
                this.mColorTempHandler.removeMessages(18);
                Message message2 = this.mColorTempHandler.obtainMessage();
                message2.what = 18;
                this.mColorTempHandler.sendMessage(message2);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setGpuFingerprintColorMatrix() throws JSONException {
        double[] RGB;
        double[] dArr = {1.0d, 1.0d, 1.0d};
        if (this.mColorTemperatureState.get(0)) {
            RGB = this.mColorFactor.getBlueLightRGBFactor(this.mGpuColorTemp, VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT);
        } else if (this.mColorTemperatureState.get(6)) {
            RGB = this.mColorFactor.getColorTempRGBFactor(this.mGpuColorTemp, VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT);
        } else {
            return;
        }
        VSlog.d(TAG, "setGpuFingerprintColorMatrix " + RGB[0] + "  " + RGB[1] + "  " + RGB[2]);
        Matrix.setIdentityM(this.mGpuMatrix, 0);
        this.mGpuMatrix[0] = (float) RGB[0];
        this.mGpuMatrix[5] = (float) RGB[1];
        this.mGpuMatrix[10] = (float) RGB[2];
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            for (int i = 0; i < 16; i++) {
                data.writeFloat(this.mGpuMatrix[i]);
            }
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_GPU_COLORMATRIX, data, null, 1);
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to setGpuFingerprintColorMatrix");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private void registerDispColorContentObserver(ArrayList<String> secureList, ArrayList<String> systemList) {
        ContentResolver cr = this.mContext.getContentResolver();
        Iterator<String> it = secureList.iterator();
        while (it.hasNext()) {
            String secureName = it.next();
            cr.registerContentObserver(Settings.Secure.getUriFor(secureName), false, this.mContentObserver, this.mCurrentUser);
        }
        Iterator<String> it2 = systemList.iterator();
        while (it2.hasNext()) {
            String sysName = it2.next();
            cr.registerContentObserver(Settings.System.getUriFor(sysName), false, this.mContentObserver, this.mCurrentUser);
        }
    }

    private boolean isReduceBrightEnabled() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VivoAccessibilityNotificationManagerImpl.REDUCE_BRIGHT_COLORS_ACTIVATED, 0, this.mCurrentUser) != 0;
    }

    private void setReduceBrightEnable(boolean z) {
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VivoAccessibilityNotificationManagerImpl.REDUCE_BRIGHT_COLORS_ACTIVATED, z ? 1 : 0, -2);
    }

    private boolean isAccessiblityDaltonizerEnabled() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer_enabled", 0, this.mCurrentUser) != 0;
    }

    private void setAccessiblityDaltonizerEnable(boolean z) {
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer_enabled", z ? 1 : 0, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAccessibilityDaltonizerChanged() {
        int daltonizerMode;
        if (this.mCurrentUser == -10000) {
            return;
        }
        if (isAccessiblityDaltonizerEnabled()) {
            daltonizerMode = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_daltonizer", 0, this.mCurrentUser);
        } else {
            daltonizerMode = -1;
        }
        int level = 0;
        if (daltonizerMode == 12) {
            level = this.mCCRdeuteranomalyLevel;
        } else if (daltonizerMode == 11) {
            level = this.mCCRprotanomalyLevel;
        } else if (daltonizerMode == 13) {
            level = this.mCCRtritanomalyLevel;
        } else if (daltonizerMode == 14) {
            level = this.mCCRelderModeLevel;
        }
        int mode = daltonizerMode;
        if (daltonizerMode > 1023) {
            daltonizerMode -= 1024;
            level = this.mCCRpersonalizedLevel;
        }
        if (daltonizerMode == 0 || daltonizerMode == -1) {
            if (this.mVivoDispColor != null) {
                this.mVivoDispColor.updateColorCorrection(0, level);
            }
            this.mCurDaltonizerMode = -1;
        } else if (this.mVivoDispColor != null) {
            if (LcmContext.mIsTablet && mode == 1037 && this.mCCRtest) {
                this.mVivoDispColor.updateColorCorrectionDelayed(daltonizerMode, level, 400);
            } else {
                this.mVivoDispColor.updateColorCorrection(daltonizerMode, level);
            }
            this.mCurDaltonizerMode = daltonizerMode;
        }
        if (daltonizerMode == -1) {
            this.mCCRtest = true;
        } else {
            this.mCCRtest = false;
        }
    }

    private int initCCRLevel(String name) {
        int level = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), name, -1, this.mCurrentUser);
        if (level == -1) {
            int level2 = this.mCCRdefaultLevel;
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), name, this.mCCRdefaultLevel, this.mCurrentUser);
            return level2;
        }
        return level;
    }

    public void tearDown() {
        if (this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
        }
        if (this.mVivoNightDisplayNotification != null && this.mCurrentUser == 0) {
            this.mVivoNightDisplayNotification.onStop();
        }
    }

    public void onStartUser(int userHandle, DisplayTransformManager dtm) {
        this.mCurrentUser = userHandle;
        this.mDtm = dtm;
        int activated = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "night_display_activated", -1, -2);
        int factor = getEyeProtectionSetting();
        if (factor == -1) {
            this.mColorEyePro = 127;
            setEyeProtectionSetting(this.mColorEyePro);
            VSlog.d(TAG, "vivo night display first init, mColorEyePro=" + this.mColorEyePro);
        } else {
            this.mColorEyePro = factor;
        }
        int factor2 = getColorTemperatureSetting();
        if (factor2 == -1) {
            this.mColorTemp = 127;
            setColorTemperatureSetting(this.mColorTemp);
            VSlog.d(TAG, "vivo night display first init, mColorTemp=" + this.mColorTemp);
        } else {
            this.mColorTemp = factor2;
        }
        if (!LcmFeature.mSupportVicoModeColorTemp) {
            updateColorTemperatureState(0, activated == 1);
        } else {
            int vicoMode = getVicoTempModeSetting();
            if (vicoMode == -1) {
                if (LcmFeature.IS_DEFAULT_SBD) {
                    this.mVicoMode = 1;
                } else {
                    this.mVicoMode = 2;
                }
                setVicoTempModeSetting(this.mVicoMode);
                VSlog.d(TAG, "vivo night display first init, mVicoMode=" + this.mVicoMode);
            } else {
                this.mVicoMode = vicoMode;
            }
            updateColorTemperatureState(0, activated == 1 && this.mVicoMode == 2);
            updateColorTemperatureState(4, activated == 1 && this.mVicoMode == 1);
        }
        if (this.mColorTemperatureType == 3) {
            this.mColorTemperatureType = getColorTemperatureTypeSetting();
        }
        this.mCTcoordinateX = Settings.Secure.getFloatForUser(this.mContext.getContentResolver(), VIVO_COLOR_TEMPERATURE_COORDINATE_X, 0.0f, this.mCurrentUser);
        this.mCTcoordinateY = Settings.Secure.getFloatForUser(this.mContext.getContentResolver(), VIVO_COLOR_TEMPERATURE_COORDINATE_Y, 0.0f, this.mCurrentUser);
        if (this.mColorTemperatureType == 2 && this.mVivoDispColor != null) {
            Boolean enable = Boolean.valueOf((isVicoSleepTempEnabledEffectSetting() || isActivatedSetting()) ? false : true);
            this.mColorTempEnable = enable.booleanValue();
            if (this.mCircleColorTemperatureType == 2) {
                this.mVivoDispColor.setColorTemperatureCoordinate(enable.booleanValue(), false, this.mCTcoordinateX, this.mCTcoordinateY, this.mSettingsColorMode);
            }
        }
        if (this.mColorTemperatureType == 2) {
            updateColorTemperatureState(7, true);
        } else {
            updateColorTemperatureState(6, true);
        }
        if (updateNightDisplayColorMatirx() == 1) {
            applyNightDisplayColorMatrix(false);
        }
        updateSBDState();
    }

    public static synchronized void setTestState(boolean isTestState) {
        mTestState = isTestState;
    }

    public void updateDemoTemp() {
        if (isDemoTemp()) {
            if (isAccessiblityDaltonizerEnabled()) {
                setAccessiblityDaltonizerEnable(false);
            }
            if (isInversionColorEnabled()) {
                setInversionColorEnabled(false);
            }
            if (isReduceBrightEnabled()) {
                setReduceBrightEnable(false);
            }
        }
        if (this.mColorHandler != null) {
            this.mColorHandler.removeMessages(84);
            Message message = this.mColorHandler.obtainMessage();
            message.what = 84;
            this.mColorHandler.sendMessage(message);
        }
    }

    public void onColorManageReset(int flag) {
        if (LcmFeature.mDemoColorMode != 0 && LcmFeature.mDemoColorMode == getUserColorModeSetting()) {
            int mode = LcmFeature.mDemoColorMode;
            if (flag == 1) {
                mode = 0;
            } else if (flag == 0) {
                mode = LcmFeature.mDemoColorMode;
            }
            if (this.mColorHandler != null) {
                this.mColorHandler.removeMessages(80);
                Message message = this.mColorHandler.obtainMessage();
                message.obj = Integer.valueOf(mode);
                message.what = 80;
                this.mColorHandler.sendMessage(message);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isDemoTemp() {
        return this.mDemoEnable && !this.mFactoryMode;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setNovaWhiteBalance(float R, float G, float B) {
        if (VivoLcmUtils.isNeedSetNovaWhiteBalance() && !mTestState) {
            int useCase = -1;
            VivoDisplayEnhanceManagerService vivoDisplayEnhanceManagerService = VivoDisplayEnhanceManagerService.getExistInstance();
            if (vivoDisplayEnhanceManagerService != null && vivoDisplayEnhanceManagerService.mBinderService != null) {
                useCase = vivoDisplayEnhanceManagerService.mBinderService.getCurrentIcState();
            }
            VSlog.d(TAG, "getCurrentIcState useCase = " + useCase);
            if (useCase != 61092 && useCase != 61089) {
                VisdisplaySetting mVisdisplaySetting = new VisdisplaySetting();
                int enable = 1;
                if (R == 1.0f && G == 1.0f && B == 1.0f) {
                    enable = 0;
                }
                VisdisplaySetting.WhiteBalanceInfo whiteBalanceInfor = new VisdisplaySetting.WhiteBalanceInfo(enable, Math.round(R * 512.0f), Math.round(B * 512.0f), Math.round(512.0f * G), 512, 512, 512, 60992);
                mVisdisplaySetting.setWhiteBalance(whiteBalanceInfor);
                VSlog.d(TAG, "setNovaWhiteBalance: onoff=" + enable + ", R= " + R + ", G=" + G + ", B=" + B);
            }
        }
    }

    public int getUserColorModeSetting() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DISPLAY_COLOR_MODE_SETTING, -1, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onVicoModeChanged(int vicoMode) {
        VSlog.d(TAG, "onVicoModeChanged: vicoMode=" + vicoMode);
        updateColorTemperatureState(0, vicoMode == 2);
        updateColorTemperatureState(4, vicoMode == 1);
        if (updateNightDisplayColorMatirx() == 1) {
            applyNightDisplayColorMatrix(false);
        }
        updateSBDState();
    }

    private void updateVicoSleepTempTwilightState(TwilightState state) throws JSONException {
        if (state == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime sunrise = state.sunrise();
        LocalDateTime sunset = state.sunset();
        boolean isSunset = state.isNight();
        VSlog.d(TAG, " updateVicoSleepTempTwilightState now=" + now + " sunrise=" + sunrise + " sunset=" + sunset + " isSunset=" + isSunset);
        updateVicoSleepTemp(false);
    }

    private void updateVicoSleepTemp(boolean immediate) throws JSONException {
        Matrix.setIdentityM(this.mVicoSleepTempMatrix, 0);
        if (isVicoSleepTempEnabledSetting()) {
            LocalDateTime now = LocalDateTime.now();
            Integer[][] vicoRgbMap = this.mColorFactor.getVicoSleepRGBArray(this.mColorMode);
            TwilightState state = null;
            if (this.mTwilightManager != null) {
                state = this.mTwilightManager.getLastTwilightState();
            }
            if (state != null) {
                LocalDateTime timeStartVicoSleepTemp = state.sunset();
                LocalDateTime timeEndVicoSleepTemp = state.sunrise();
                updateVicoSleepMatrixAndAlarm(timeStartVicoSleepTemp, timeEndVicoSleepTemp, vicoRgbMap, now);
            } else {
                setNoVicoMatrix();
            }
        } else {
            setNoVicoMatrix();
        }
        updateColorTemperatureState(5, this.mIsVicoSleepTempEnabledEffect);
        setVicoSleepTempEnabledEffectSetting(Boolean.valueOf(this.mIsVicoSleepTempEnabledEffect));
        if (updateNightDisplayColorMatirx() == 1) {
            applyNightDisplayColorMatrix(immediate);
        }
        updateSBDState();
        VSlog.d(TAG, "updateVicoSleepTemp mVicoSleepTempMatrix R=" + this.mVicoSleepTempMatrix[0] + " G=" + this.mVicoSleepTempMatrix[5] + " B=" + this.mVicoSleepTempMatrix[10]);
    }

    private void updateVicoSleepMatrixAndAlarm(LocalDateTime timeStartVicoSleepTemp, LocalDateTime timeEndVicoSleepTemp, Integer[][] vicoRgbMap, LocalDateTime now) {
        int timeSpan;
        LocalDateTime nextAlarmtime;
        LocalDateTime nextAlarmtime2;
        LocalDateTime.now();
        Duration duration = Duration.between(timeStartVicoSleepTemp, now);
        Duration start2EndDuration = Duration.between(timeStartVicoSleepTemp, timeEndVicoSleepTemp);
        int minutesDuration = (int) duration.toMinutes();
        int start2EndMinutesDuration = (int) start2EndDuration.toMinutes();
        int timeLevelMax = vicoRgbMap.length;
        if (start2EndMinutesDuration >= 0 && start2EndMinutesDuration < 240) {
            timeSpan = start2EndMinutesDuration / timeLevelMax;
        } else {
            timeSpan = 240 / timeLevelMax;
        }
        if (minutesDuration >= 0) {
            int timeLevel = minutesDuration / timeSpan;
            if (timeLevel >= timeLevelMax) {
                timeLevel = timeLevelMax;
                nextAlarmtime2 = timeEndVicoSleepTemp;
            } else {
                nextAlarmtime2 = timeStartVicoSleepTemp.plusMinutes((timeLevel + 1) * timeSpan);
            }
            VSlog.d(TAG, "updateVicoSleepMatrixAndAlarm nextAlarmtime = " + nextAlarmtime2 + " timeStartVicoSleepTemp = " + timeStartVicoSleepTemp + " timeEndVicoSleepTemp = " + timeEndVicoSleepTemp);
            double[] dArr = {0.0d, 0.0d, 0.0d};
            this.mIsVicoSleepTempEnabledEffect = true;
            double[] RGB = getvicoSleepColorTempFactor(timeLevel, vicoRgbMap);
            VSlog.d(TAG, "RGB R=" + RGB[0] + " G=" + RGB[1] + " B=" + RGB[2]);
            this.mVicoSleepTempMatrix[0] = (float) RGB[0];
            this.mVicoSleepTempMatrix[5] = (float) RGB[1];
            this.mVicoSleepTempMatrix[10] = (float) RGB[2];
            nextAlarmtime = nextAlarmtime2;
        } else {
            setNoVicoMatrix();
            nextAlarmtime = timeStartVicoSleepTemp;
        }
        if (nextAlarmtime.isAfter(now)) {
            updateNextAlarm(now, nextAlarmtime);
        }
    }

    private void setNoVicoMatrix() {
        this.mIsVicoSleepTempEnabledEffect = false;
    }

    public double[] getvicoSleepColorTempFactor(int timeLevel, Integer[][] vicoRgbMap) {
        int R;
        int G;
        int B;
        double[] retVal = {1.0d, 1.0d, 1.0d};
        int realLevel = 0;
        int i = 1;
        if (isVicoSleepTempEffect()) {
            R = this.mVicoSleepOriginFactor[0];
            G = this.mVicoSleepOriginFactor[1];
            B = this.mVicoSleepOriginFactor[2];
        } else if (LcmFeature.mSupportSBDV3 && this.mColorTemperatureState.get(4)) {
            R = (int) (this.mSBDCcorrColorMatrix[0] * 255.0f);
            G = (int) (this.mSBDCcorrColorMatrix[1] * 255.0f);
            B = (int) (this.mSBDCcorrColorMatrix[2] * 255.0f);
            this.mVicoSleepOriginFactor[0] = (int) (this.mSBDCcorrColorMatrix[0] * 255.0f);
            this.mVicoSleepOriginFactor[1] = (int) (this.mSBDCcorrColorMatrix[1] * 255.0f);
            this.mVicoSleepOriginFactor[2] = (int) (this.mSBDCcorrColorMatrix[2] * 255.0f);
        } else {
            R = (int) (this.mMatrix[0] * 255.0f);
            G = (int) (this.mMatrix[5] * 255.0f);
            B = (int) (this.mMatrix[10] * 255.0f);
            this.mVicoSleepOriginFactor[0] = (int) (this.mMatrix[0] * 255.0f);
            this.mVicoSleepOriginFactor[1] = (int) (this.mMatrix[5] * 255.0f);
            this.mVicoSleepOriginFactor[2] = (int) (this.mMatrix[10] * 255.0f);
        }
        if (R >= B && R >= G) {
            int j = 0;
            while (true) {
                if (j >= vicoRgbMap.length) {
                    break;
                }
                if (B >= vicoRgbMap[j][4].intValue()) {
                    realLevel = j;
                    break;
                }
                if (j != vicoRgbMap.length - i) {
                    j++;
                    i = 1;
                } else {
                    if (isVicoSleepTempEffect()) {
                        retVal[0] = this.mVicoSleepOriginFactor[0] / 255.0d;
                        retVal[i] = this.mVicoSleepOriginFactor[i] / 255.0d;
                        retVal[2] = this.mVicoSleepOriginFactor[2] / 255.0d;
                    } else {
                        retVal[0] = this.mMatrix[0];
                        retVal[1] = this.mMatrix[5];
                        retVal[2] = this.mMatrix[10];
                    }
                    return retVal;
                }
            }
        } else {
            realLevel = 0;
        }
        if (timeLevel + realLevel < vicoRgbMap.length) {
            retVal[0] = vicoRgbMap[r2][2].intValue() / 255.0d;
            retVal[1] = vicoRgbMap[r2][3].intValue() / 255.0d;
            retVal[2] = vicoRgbMap[r2][4].intValue() / 255.0d;
        } else {
            retVal[0] = vicoRgbMap[vicoRgbMap.length - 1][2].intValue() / 255.0d;
            retVal[1] = vicoRgbMap[vicoRgbMap.length - 1][3].intValue() / 255.0d;
            retVal[2] = vicoRgbMap[vicoRgbMap.length - 1][4].intValue() / 255.0d;
        }
        VSlog.d(TAG, "vicoRgbMap R=" + (retVal[0] * 255.0d) + " G=" + (retVal[1] * 255.0d) + " B=" + (retVal[2] * 255.0d));
        return retVal;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void vicoSleepColorTempStart() throws JSONException {
        this.mTimeChangedReceiver = new BroadcastReceiver() { // from class: com.android.server.display.color.colormanager.VivoColorTemperatureController.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                VSlog.d(VivoColorTemperatureController.TAG, "mTimeChangedReceiver onReceive");
                if (VivoColorTemperatureController.this.mColorHandler != null) {
                    VivoColorTemperatureController.this.mColorHandler.removeMessages(85);
                    Message message = VivoColorTemperatureController.this.mColorHandler.obtainMessage();
                    message.obj = false;
                    message.what = 85;
                    VivoColorTemperatureController.this.mColorHandler.sendMessage(message);
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter("android.intent.action.TIME_SET");
        intentFilter.addAction("android.intent.action.TIMEZONE_CHANGED");
        this.mContext.registerReceiver(this.mTimeChangedReceiver, intentFilter, 4);
        if (this.mTwilightManager != null) {
            this.mTwilightManager.registerListener(this, this.mColorDisplayService.mHandler);
        }
        updateVicoSleepTemp(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void vicoSleepColorTempStop() throws JSONException {
        if (this.mAlarmManager != null) {
            this.mAlarmManager.cancel(this);
        }
        if (this.mTimeChangedReceiver != null) {
            this.mContext.unregisterReceiver(this.mTimeChangedReceiver);
            this.mTimeChangedReceiver = null;
        }
        if (this.mTwilightManager != null) {
            this.mTwilightManager.unregisterListener(this);
        }
        updateVicoSleepTemp(false);
    }

    public void onTwilightStateChanged(TwilightState state) throws JSONException {
        VSlog.d(TAG, "onTwilightStateChanged: isNight=" + (state == null ? null : Boolean.valueOf(state.isNight())));
        updateVicoSleepTempTwilightState(state);
    }

    /* JADX WARN: Type inference failed for: r0v1, types: [java.time.ZonedDateTime] */
    private void updateNextAlarm(LocalDateTime now, LocalDateTime nextAlarmtime) {
        long millis = nextAlarmtime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        if (this.mAlarmManager != null) {
            this.mAlarmManager.set(1, millis, TAG, this, null);
        }
        VSlog.d(TAG, "updateNextAlarm=" + nextAlarmtime);
    }

    @Override // android.app.AlarmManager.OnAlarmListener
    public void onAlarm() {
        VSlog.d(TAG, "onAlarm");
        if (this.mColorHandler != null) {
            this.mColorHandler.removeMessages(85);
            Message message = this.mColorHandler.obtainMessage();
            message.obj = false;
            message.what = 85;
            this.mColorHandler.sendMessage(message);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        if (LcmFeature.mGameEyeproV2) {
            if ((this.mAppObserver != null && !this.mAppObserver.isMultWindow()) || !this.mColorTemperatureState.get(2)) {
                this.mCurForegroundPackageName = name;
            }
            if (this.mColorTemperatureState.get(2) && this.mColorHandler != null) {
                this.mColorHandler.removeMessages(86);
                Message message = this.mColorHandler.obtainMessage();
                message.what = 86;
                this.mColorHandler.sendMessage(message);
            }
        }
        if (LcmFeature.mSupportVicoModeColorTemp && LcmFeature.mSupportSBDV1) {
            if (this.mColorFactor.mVicoModeWhite != null && !this.mColorFactor.mVicoModeWhite.isEmpty() && isActivatedSetting() && this.mVicoMode == 1 && !isVicoSleepTempEffect() && this.mVivoDispColor != null) {
                if (this.mColorFactor.mVicoModeWhite.contains(name)) {
                    setAutoAdaptiveColorTempEnable(true);
                    return;
                } else {
                    setAutoAdaptiveColorTempEnable(false);
                    return;
                }
            }
            setAutoAdaptiveColorTempEnable(false);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSBDState() {
        if (!LcmFeature.mSupportSBDV1) {
            if (!this.mColorTemperatureState.get(4) || this.mColorTemperatureState.get(5) || (LcmFeature.mGameEyeproV2 && this.mColorTemperatureState.get(2))) {
                setAutoAdaptiveColorTempEnable(false);
                if (this.mVivoDispColor != null) {
                    this.mVivoDispColor.setMatrix2BlueLightRatioEnable(false);
                    return;
                }
                return;
            }
            if (this.mVivoDispColor != null) {
                this.mVivoDispColor.setMatrix2BlueLightRatioEnable(true);
            }
            notifyColorTempMatrixForSBD();
            setAutoAdaptiveColorTempEnable(true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getSBDCcorrColorMatrix2Sensor() {
        float[] SBDCcorrColorMatrix = {1.0f, 1.0f, 1.0f};
        if (this.mVivoDispColor != null) {
            try {
                SBDCcorrColorMatrix = this.mVivoDispColor.getSBDCcorrColorMatrix();
            } catch (Exception e) {
                VivoLcmUtils.printStackTrace(e);
            }
        }
        if (SBDCcorrColorMatrix[0] != this.mSBDCcorrColorMatrix[0] || SBDCcorrColorMatrix[1] != this.mSBDCcorrColorMatrix[1] || SBDCcorrColorMatrix[2] != this.mSBDCcorrColorMatrix[2]) {
            this.mSBDCcorrColorMatrix[0] = SBDCcorrColorMatrix[0];
            this.mSBDCcorrColorMatrix[1] = SBDCcorrColorMatrix[1];
            this.mSBDCcorrColorMatrix[2] = SBDCcorrColorMatrix[2];
            sendRGB2Sensor();
            float coef = (float) Math.pow(1.0d / this.mSBDCcorrColorMatrix[1], 2.2d);
            if (LcmFeature.SBD_BRIGHT_COMPENSATE) {
                setLcCoefSetting(coef);
            }
            if (this.mColorTempHandler != null && !this.mIsSBD2SensorTaskCancel) {
                this.mColorTempHandler.removeMessages(17);
                Message message = this.mColorTempHandler.obtainMessage();
                message.what = 17;
                this.mColorTempHandler.sendMessageDelayed(message, this.mColorFactor.mSBDCcorrColorMatrix2SensorPeriod);
                return;
            }
            return;
        }
        if (this.mColorTempHandler != null && !this.mIsSBD2SensorTaskCancel) {
            this.mColorTempHandler.removeMessages(17);
            Message message2 = this.mColorTempHandler.obtainMessage();
            message2.what = 17;
            this.mColorTempHandler.sendMessageDelayed(message2, this.mColorFactor.mSBDCcorrColorMatrix2SensorPeriod);
        }
    }

    public void sendRGB2Sensor() {
        float[] autoCctRGB = {1.0f, 1.0f, 1.0f};
        float[] RGB = {1.0f, 1.0f, 1.0f};
        if (this.mAutoColorTempController != null) {
            if (LcmFeature.SUPPORT_AUTO_EYE_CCT_V2.booleanValue() && !LcmFeature.CCT_V2_USE_NOLINEAR) {
                float[] fArr = {1.0f, 1.0f, 1.0f};
                float[] rgbIn = {1.0f, 1.0f, 1.0f};
                float[] rgbOut = this.mColorFactor.multiplyMM(this.mAutoColorTempController.getLinearMatrix(), 3, 3, rgbIn, 3, 1);
                for (int i = 0; i < rgbOut.length; i++) {
                    rgbOut[i] = (float) Math.pow(rgbOut[i], 0.45454545454545453d);
                    if (Float.isNaN(rgbOut[i])) {
                        rgbOut[i] = 1.0f;
                    }
                }
                autoCctRGB[0] = rgbOut[0];
                autoCctRGB[1] = rgbOut[1];
                autoCctRGB[2] = rgbOut[2];
            } else {
                float[] autoMatrix = this.mAutoColorTempController.getMatrix();
                autoCctRGB[0] = autoMatrix[0];
                autoCctRGB[1] = autoMatrix[5];
                autoCctRGB[2] = autoMatrix[10];
            }
        }
        if (LcmFeature.mIsLinearMatrix) {
            RGB[0] = (float) Math.pow(this.mMatrix[0], 0.45454545454545453d);
            RGB[1] = (float) Math.pow(this.mMatrix[5], 0.45454545454545453d);
            RGB[2] = (float) Math.pow(this.mMatrix[10], 0.45454545454545453d);
        } else {
            RGB[0] = this.mMatrix[0];
            RGB[1] = this.mMatrix[5];
            RGB[2] = this.mMatrix[10];
        }
        IBinder sensor = ServiceManager.getService("sensorservice");
        if (sensor != null) {
            Parcel data = Parcel.obtain();
            data.writeDouble(this.mSBDCcorrColorMatrix[0] * RGB[0] * autoCctRGB[0]);
            data.writeDouble(this.mSBDCcorrColorMatrix[1] * RGB[1] * autoCctRGB[1]);
            data.writeDouble(this.mSBDCcorrColorMatrix[2] * RGB[2] * autoCctRGB[2]);
            try {
                try {
                    VSlog.d(TAG, "sendRGB2Sensor transact mSBDCcorrColorMatrix=" + this.mSBDCcorrColorMatrix[0] + " : " + this.mSBDCcorrColorMatrix[1] + " : " + this.mSBDCcorrColorMatrix[2] + " mMatrix=" + this.mMatrix[0] + " : " + this.mMatrix[5] + " : " + this.mMatrix[10] + " RGB=" + RGB[0] + " : " + RGB[1] + " : " + RGB[2] + " autoCctRGB=" + autoCctRGB[0] + " : " + autoCctRGB[1] + " : " + autoCctRGB[2]);
                    sensor.transact(1001, data, null, 1);
                } catch (Exception e) {
                    VSlog.e(TAG, "Failed to sendRGB2Sensor");
                }
            } finally {
                data.recycle();
            }
        }
    }

    public void setNightDisplayColorMatrix(int cct) {
        if (isActivatedSetting()) {
            int mode = getVicoTempModeSetting();
            if (mode == 1) {
                updateColorTemperatureState(4, true);
            } else {
                updateColorTemperatureState(0, true);
            }
        } else {
            updateColorTemperatureState(0, false);
            updateColorTemperatureState(4, false);
        }
        updateNightDisplayColorMatirx();
        updateSBDState();
    }

    public float[] getNightDisplayColorMatrix() {
        return this.mMatrix;
    }

    public int getColorTemperature() {
        return isChildrenMode() ? isChildrenModeEyeProtectionKeyOn() ? getEyeProtectionSetting() : getColorTemperatureSetting() : isActivatedSetting() ? getEyeProtectionSetting() : getColorTemperatureSetting();
    }

    public boolean setColorTemperature(int temperature) {
        return isActivatedSetting() ? setEyeProtectionSetting(temperature) : setColorTemperatureSetting(temperature);
    }

    private int getRefreshRate() {
        DisplayManager dm = (DisplayManager) this.mContext.getSystemService("display");
        Display display = dm.getDisplay(0);
        return (int) display.getRefreshRate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getSBDStep() {
        int step = getRefreshRate();
        return (LcmFeature.SBD_TRANSTION_TIME * step) / 1000;
    }

    private synchronized void setAutoAdaptiveColorTempEnable(Boolean enable) {
        int errorint = 0;
        if (LcmFeature.mSupportVicoSleepColorTemp && isVicoSleepTempEnabledSetting() && isVicoSleepTempEnabledEffectSetting()) {
            enable = false;
        }
        if (this.mAutoAdaptiveColorTempEnable != enable.booleanValue()) {
            VSlog.d(TAG, "setAutoAdaptiveColorTempEnable: " + enable + "  mAutoAdaptiveColorTempEnable = " + this.mAutoAdaptiveColorTempEnable);
            if (this.mVivoDispColor != null) {
                try {
                    if (!LcmFeature.mSupportSBDV3) {
                        errorint = this.mVivoDispColor.setSBDEnable(enable.booleanValue());
                    } else {
                        int strength = 255;
                        if (this.mColorTemperatureState.get(8)) {
                            strength = (int) (getAutoEyeCctRatio() * 255.0f);
                        }
                        if (!LcmFeature.SBD_SUPPORT_VIVOANIMATE) {
                            errorint = this.mVivoDispColor.setSBDEnableStepStrength(enable.booleanValue() ? 1 : 0, getSBDStep(), strength);
                        } else {
                            final int strengthFi = strength;
                            final boolean enableFi = enable.booleanValue();
                            if (Looper.myLooper() != this.mColorDisplayService.mHandler.getLooper()) {
                                this.mColorDisplayService.mHandler.post(new Runnable() { // from class: com.android.server.display.color.colormanager.VivoColorTemperatureController.3
                                    @Override // java.lang.Runnable
                                    public void run() throws RemoteException {
                                        VivoColorTemperatureController vivoColorTemperatureController = VivoColorTemperatureController.this;
                                        boolean z = enableFi;
                                        vivoColorTemperatureController.applySBDTint(true, z ? 1 : 0, strengthFi);
                                    }
                                });
                            } else {
                                applySBDTint(true, enable.booleanValue() ? 1 : 0, strength);
                            }
                            errorint = 1;
                        }
                    }
                    if (errorint == 1) {
                        if (enable.booleanValue()) {
                            startSBDColorMatrix2SensorTask();
                            if (LcmFeature.mSupportSBDV3) {
                                this.mSBDCcorrColorMatrix[0] = 1.0f;
                                this.mSBDCcorrColorMatrix[1] = 0.947f;
                                this.mSBDCcorrColorMatrix[2] = 0.846f;
                                sendRGB2Sensor();
                            }
                        } else {
                            stopSBDColorMatrix2SensorTask();
                            if (LcmFeature.SBD_BRIGHT_COMPENSATE) {
                                setLcCoefSetting(1.0f);
                            }
                            this.mSBDCcorrColorMatrix[0] = 1.0f;
                            this.mSBDCcorrColorMatrix[1] = 1.0f;
                            this.mSBDCcorrColorMatrix[2] = 1.0f;
                            sendRGB2Sensor();
                        }
                    }
                } catch (Exception e) {
                    VivoLcmUtils.printStackTrace(e);
                }
            }
            if (errorint == 1) {
                this.mAutoAdaptiveColorTempEnable = enable.booleanValue();
            }
        }
    }

    private boolean setLcCoefSetting(float coef) {
        if (coef < 1.0f || coef > 1.4f) {
            return false;
        }
        float beforeValue = Settings.Secure.getFloatForUser(this.mContext.getContentResolver(), COLOR_TEMPERATURE_COEF_SBD, 1.0f, -2);
        if (Math.abs(coef - beforeValue) < LcmFeature.CCT_LC_CHANGE_THRESHOLD) {
            return false;
        }
        boolean success = Settings.Secure.putFloatForUser(this.mContext.getContentResolver(), COLOR_TEMPERATURE_COEF_SBD, coef, -2);
        return success;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isChildrenMode() {
        String result;
        if (this.mIsSystemChildSettings) {
            result = Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_CHILD_MODE, -2);
        } else {
            result = Settings.Secure.getStringForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_CHILD_MODE, -2);
        }
        VSlog.d(TAG, "isChildrenMode: " + result);
        return "true".equals(result);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isChildrenModeEyeProtectionKeyOn() {
        int key = Settings.System.getIntForUser(this.mContext.getContentResolver(), CHILD_MODE_EYE_PROTECTION_KEY, 1, -2);
        VSlog.d(TAG, "isChildrenModeEyeProtectionKeyOn: " + key);
        return key == 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isGameMode() {
        int result = Settings.System.getIntForUser(this.mContext.getContentResolver(), "is_game_mode", 0, -2);
        return 1 == result;
    }

    public boolean isActivatedSetting() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "night_display_activated", 0, -2) == 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isVicoSleepTempEnabledEffectSetting() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_VICO_SLEEP_COLOR_TEMPERATURE_EFFECT, 0, -2) == 1;
    }

    public void setActivated(Boolean bool) {
        VSlog.d(TAG, "setActivated: " + bool);
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "night_display_activated", bool.booleanValue() ? 1 : 0, -2);
    }

    private boolean setVicoSleepTempEnabledEffectSetting(Boolean bool) {
        VSlog.d(TAG, "setVicoSleepTempEnabledEffectSetting: " + bool);
        return Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_VICO_SLEEP_COLOR_TEMPERATURE_EFFECT, bool.booleanValue() ? 1 : 0, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isVicoSleepTempEnabledSetting() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_VICO_SLEEP_COLOR_TEMPERATURE, 0, -2) == 1;
    }

    private boolean setVicoSleepTempEnabledSetting(Boolean bool) {
        VSlog.d(TAG, "setVicoSleepTempEnabledSetting: " + bool);
        return Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_VICO_SLEEP_COLOR_TEMPERATURE, bool.booleanValue() ? 1 : 0, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getVicoTempModeSetting() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_VICO_COLOR_TEMPERATURE_MODE, -1, -2);
    }

    private boolean setVicoTempModeSetting(int vicomode) {
        return Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_VICO_COLOR_TEMPERATURE_MODE, vicomode, -2);
    }

    private boolean setNightDisplayAutoMode(int autoMode) {
        VSlog.d(TAG, "setNightDisplayAutoMode: " + autoMode);
        return Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "night_display_auto_mode", autoMode, -2);
    }

    private int getNightDisplayAutoModeSetting() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "night_display_auto_mode", 0, -2);
    }

    private boolean saveNightDisplayUserAutoModeSetting(int autoMode) {
        return Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_USER_AUTO_MODE, autoMode, -2);
    }

    private int getNightDisplayUserAutoModeSetting() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_USER_AUTO_MODE, 0, -2);
    }

    public float getEyeProtectionGameRatio() {
        return Settings.Secure.getFloatForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_EYEPROTECTION_RATIO, 0.7f, -2);
    }

    public void setEyeProtectionGameRatio(float ratio) {
        VSlog.d(TAG, "setEyeProtectionGameRatio: " + ratio);
        Settings.Secure.putFloatForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_EYEPROTECTION_RATIO, ratio, -2);
    }

    public float getAutoEyeCctRatio() {
        return Settings.Secure.getFloatForUser(this.mContext.getContentResolver(), VIVO_AUTO_EYE_CCT_RATIO, LcmFeature.DEFAULT_AUTO_EYE_CCT_RATIO, -2);
    }

    public void setAutoEyeCctRatio(float ratio) {
        VSlog.d(TAG, "setAutoEyeCctRatio: " + ratio);
        Settings.Secure.putFloatForUser(this.mContext.getContentResolver(), VIVO_AUTO_EYE_CCT_RATIO, ratio, -2);
    }

    private boolean setEyeProtectionSetting(int temperature) {
        boolean success = Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_EYECARE, temperature, -2);
        return success;
    }

    public int getEyeProtectionSetting() {
        int temperature = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_EYECARE, -1, -2);
        return temperature;
    }

    private boolean setColorTemperatureSetting(int temperature) {
        boolean success = Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_COLOR_TEMPERATURE, temperature, -2);
        return success;
    }

    public int getColorTemperatureSetting() {
        int temperature = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_NIGHT_DISPLAY_COLOR_TEMPERATURE, -1, -2);
        return temperature;
    }

    private boolean isInversionColorEnabled() {
        return (this.mCurrentUser == -10000 || Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "accessibility_display_inversion_enabled", 0, this.mCurrentUser) == 0) ? false : true;
    }

    private void setInversionColorEnabled(boolean z) {
        if (this.mCurrentUser == -10000) {
            return;
        }
        Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "accessibility_display_inversion_enabled", z ? 1 : 0, this.mCurrentUser);
    }

    private boolean setColorTemperatureTypeSetting(int type) {
        boolean success = Settings.Secure.putIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_TEMPERATURE_TYPE, type, -2);
        return success;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getColorTemperatureTypeSetting() {
        int type = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_COLOR_TEMPERATURE_TYPE, 1, -2);
        return type;
    }

    private boolean setColorTemperatureCoordinateSetting(float x, float y) {
        Settings.Secure.putFloatForUser(this.mContext.getContentResolver(), VIVO_COLOR_TEMPERATURE_COORDINATE_X, x, -2);
        boolean success = Settings.Secure.putFloatForUser(this.mContext.getContentResolver(), VIVO_COLOR_TEMPERATURE_COORDINATE_Y, y, -2);
        return success;
    }

    /* JADX WARN: Removed duplicated region for block: B:38:0x0064 A[Catch: all -> 0x0066, DONT_GENERATE, TryCatch #2 {, blocks: (B:4:0x0007, B:6:0x0011, B:8:0x0017, B:10:0x001d, B:11:0x0022, B:13:0x0026, B:15:0x002a, B:38:0x0064, B:18:0x002f, B:19:0x0033, B:21:0x003b, B:23:0x0041, B:25:0x0045, B:27:0x0049, B:29:0x004f, B:30:0x0054, B:32:0x0058, B:34:0x005c, B:37:0x0061), top: B:47:0x0007, inners: #0, #1 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onScreenStatusChanged(android.content.Context r6, android.content.Intent r7) {
        /*
            r5 = this;
            java.lang.String r0 = r7.getAction()
            java.lang.Object r1 = r5.mInversionColorLock
            monitor-enter(r1)
            java.lang.String r2 = "android.intent.action.SCREEN_OFF"
            boolean r2 = r2.equals(r0)     // Catch: java.lang.Throwable -> L66
            r3 = 1
            r4 = 0
            if (r2 == 0) goto L33
            r5.mScreenOn = r4     // Catch: java.lang.Throwable -> L66
            boolean r2 = com.android.server.display.common.config.LcmProperty.mIsTft     // Catch: java.lang.Throwable -> L66
            if (r2 != 0) goto L22
            boolean r2 = r5.isInversionColorEnabled()     // Catch: java.lang.Throwable -> L66
            if (r2 == 0) goto L22
            r5.setInversionColorEnabled(r4)     // Catch: java.lang.Throwable -> L66
            r5.mBackupInversionColorForAod = r3     // Catch: java.lang.Throwable -> L66
        L22:
            boolean r2 = com.android.server.display.common.config.LcmFeature.mSupportVicoModeColorTemp     // Catch: java.lang.Throwable -> L66
            if (r2 == 0) goto L64
            boolean r2 = r5.mAutoAdaptiveColorTempEnable     // Catch: java.lang.Exception -> L2e java.lang.Throwable -> L66
            if (r2 == 0) goto L2d
            r5.stopSBDColorMatrix2SensorTask()     // Catch: java.lang.Exception -> L2e java.lang.Throwable -> L66
        L2d:
            goto L64
        L2e:
            r2 = move-exception
            com.android.server.display.common.utils.VivoLcmUtils.printStackTrace(r2)     // Catch: java.lang.Throwable -> L66
            goto L2d
        L33:
            java.lang.String r2 = "android.intent.action.SCREEN_ON"
            boolean r2 = r2.equals(r0)     // Catch: java.lang.Throwable -> L66
            if (r2 == 0) goto L64
            r5.mScreenOn = r3     // Catch: java.lang.Throwable -> L66
            boolean r2 = com.android.server.display.common.config.LcmProperty.mIsTft     // Catch: java.lang.Throwable -> L66
            if (r2 != 0) goto L54
            boolean r2 = r5.mFingerprintStateOn     // Catch: java.lang.Throwable -> L66
            if (r2 != 0) goto L54
            boolean r2 = r5.mBackupInversionColorForAod     // Catch: java.lang.Throwable -> L66
            if (r2 == 0) goto L54
            boolean r2 = r5.isInversionColorEnabled()     // Catch: java.lang.Throwable -> L66
            if (r2 != 0) goto L54
            r5.setInversionColorEnabled(r3)     // Catch: java.lang.Throwable -> L66
            r5.mBackupInversionColorForAod = r4     // Catch: java.lang.Throwable -> L66
        L54:
            boolean r2 = com.android.server.display.common.config.LcmFeature.mSupportVicoModeColorTemp     // Catch: java.lang.Throwable -> L66
            if (r2 == 0) goto L64
            boolean r2 = r5.mAutoAdaptiveColorTempEnable     // Catch: java.lang.Exception -> L60 java.lang.Throwable -> L66
            if (r2 == 0) goto L5f
            r5.startSBDColorMatrix2SensorTask()     // Catch: java.lang.Exception -> L60 java.lang.Throwable -> L66
        L5f:
            goto L64
        L60:
            r2 = move-exception
            com.android.server.display.common.utils.VivoLcmUtils.printStackTrace(r2)     // Catch: java.lang.Throwable -> L66
        L64:
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L66
            return
        L66:
            r2 = move-exception
            monitor-exit(r1)     // Catch: java.lang.Throwable -> L66
            throw r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoColorTemperatureController.onScreenStatusChanged(android.content.Context, android.content.Intent):void");
    }

    private void startSBDColorMatrix2SensorTask() {
        if (this.mScreenOn) {
            this.mIsSBD2SensorTaskCancel = false;
            if (this.mColorTempHandler != null) {
                this.mColorTempHandler.removeMessages(17);
                Message message = this.mColorTempHandler.obtainMessage();
                message.what = 17;
                this.mColorTempHandler.sendMessageDelayed(message, this.mColorFactor.mSBDCcorrColorMatrix2SensorPeriod);
            }
        }
    }

    private void stopSBDColorMatrix2SensorTask() {
        this.mIsSBD2SensorTaskCancel = true;
        if (this.mColorTempHandler != null) {
            this.mColorTempHandler.removeMessages(17);
        }
    }

    private void updateInversionColor() {
        synchronized (this.mInversionColorLock) {
            if (this.mBackupInversionColorForAod && !isInversionColorEnabled()) {
                setInversionColorEnabled(true);
                this.mBackupInversionColorForAod = false;
            }
        }
    }

    public boolean setEyeProtection(int temperature) {
        return setEyeProtectionSetting(temperature);
    }

    public boolean setColorTemp(int temperature) {
        return setColorTemperatureSetting(temperature);
    }

    public boolean setEyeProtectionPreview(int i, boolean z) {
        if (this.mColorHandler != null) {
            this.mColorHandler.removeMessages(82);
            Message messageObtainMessage = this.mColorHandler.obtainMessage();
            messageObtainMessage.arg1 = i;
            messageObtainMessage.arg2 = z ? 1 : 0;
            messageObtainMessage.what = 82;
            this.mColorHandler.sendMessage(messageObtainMessage);
        }
        if (z) {
            synchronized (this.mEyeProPreviewLock) {
                try {
                    this.mEyeProPreviewLock.wait(50L);
                } catch (InterruptedException e) {
                    VivoLcmUtils.printStackTrace(e);
                }
            }
            return true;
        }
        return true;
    }

    public boolean setEyeProtectionEnabled(boolean enable) {
        this.mEyeProEnable = enable;
        if (this.mAutoColorTempController != null) {
            this.mAutoColorTempController.setCalibrationForAutoCct(!enable);
        }
        if (enable) {
            if (updateNightDisplayColorMatirx() == 1) {
                applyNightDisplayColorMatrix(true);
            }
        } else {
            Matrix.setIdentityM(this.mMatrix, 0);
            applyNightDisplayColorMatrix(true);
        }
        return true;
    }

    public boolean setVicoSleepTempEnabled(boolean enable) {
        if (LcmFeature.mSupportVicoSleepColorTemp) {
            return setVicoSleepTempEnabledSetting(Boolean.valueOf(enable));
        }
        return false;
    }

    public boolean setVicoTempMode(int vicomode) {
        if (LcmFeature.mSupportVicoModeColorTemp) {
            return setVicoTempModeSetting(vicomode);
        }
        return false;
    }

    public boolean isVicoSleepTempEnabled() {
        if (LcmFeature.mSupportVicoSleepColorTemp) {
            return isVicoSleepTempEnabledSetting();
        }
        return false;
    }

    public boolean isVicoSleepTempEffect() {
        return LcmFeature.mSupportVicoSleepColorTemp && isVicoSleepTempEnabledSetting() && isVicoSleepTempEnabledEffectSetting();
    }

    public int getVicoTempMode() {
        if (LcmFeature.mSupportVicoModeColorTemp) {
            return getVicoTempModeSetting();
        }
        return 2;
    }

    public boolean updateActivatedForAutoMode(Boolean activated) {
        if (LcmFeature.mSupportVicoSleepColorTemp && activated.booleanValue() && ((getNightDisplayAutoModeSetting() == 2 && isVicoSleepTempEnabled()) || isVicoSleepTempEffect())) {
            return false;
        }
        return activated.booleanValue();
    }

    public boolean setNightDisplayActivated(Boolean activated) {
        if (LcmFeature.mSupportVicoSleepColorTemp && activated.booleanValue() && isVicoSleepTempEffect()) {
            return setVicoSleepTempEnabled(false);
        }
        return activated.booleanValue();
    }

    public void notifyColorTempMatrixForSBD() {
        if (!LcmFeature.mSupportSBDV1) {
            float[] notifyMatrix = {1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f};
            notifyMatrix[3] = this.mMatrix[0];
            notifyMatrix[4] = this.mMatrix[5];
            notifyMatrix[5] = this.mMatrix[10];
            if (this.mAutoColorTempController != null) {
                if (LcmFeature.SUPPORT_AUTO_EYE_CCT_V2.booleanValue() && !LcmFeature.CCT_V2_USE_NOLINEAR) {
                    float[] autoMatrix = this.mAutoColorTempController.getLinearMatrix();
                    notifyMatrix[0] = autoMatrix[0];
                    notifyMatrix[1] = autoMatrix[4];
                    notifyMatrix[2] = autoMatrix[8];
                    if (this.mVivoDispColor != null) {
                        this.mVivoDispColor.setMatrix2BlueLightRatio(notifyMatrix, 2);
                        return;
                    }
                    return;
                }
                float[] autoMatrix2 = this.mAutoColorTempController.getMatrix();
                notifyMatrix[0] = autoMatrix2[0];
                notifyMatrix[1] = autoMatrix2[5];
                notifyMatrix[2] = autoMatrix2[10];
                if (this.mVivoDispColor != null) {
                    this.mVivoDispColor.setMatrix2BlueLightRatio(notifyMatrix, 3);
                    return;
                }
                return;
            }
            if (this.mVivoDispColor != null) {
                this.mVivoDispColor.setMatrix2BlueLightRatio(notifyMatrix, 3);
            }
        }
    }

    public boolean isNightDisplayActivated() {
        if (isVicoSleepTempEffect()) {
            return false;
        }
        return true;
    }

    public boolean setColorTemperatureCoordinate(float x, float y) {
        if (this.mColorHandler != null) {
            float[] data = {x, y};
            this.mColorHandler.removeMessages(83);
            Message message = this.mColorHandler.obtainMessage();
            Bundle bundle = new Bundle();
            bundle.putFloatArray(COORDINATE_DATA_KEY, data);
            message.setData(bundle);
            message.what = 83;
            this.mColorHandler.sendMessage(message);
        }
        return true;
    }

    public float[] getColorTemperatureCoordinate() {
        float[] coordinate = {this.mCTcoordinateX, this.mCTcoordinateY};
        return coordinate;
    }

    public boolean setColorTemperatureType(int type) {
        setColorTemperatureTypeSetting(type);
        return true;
    }

    public int getColorTemperatureType() {
        return this.mColorTemperatureType;
    }

    /* JADX INFO: Access modifiers changed from: private */
    class ColorModeChangedListener implements VivoColorModeController.OnColorModeChangedListener {
        private ColorModeChangedListener() {
        }

        @Override // com.android.server.display.color.colormanager.VivoColorModeController.OnColorModeChangedListener
        public void onModeChanged(int mode) {
            if (VivoColorTemperatureController.this.mColorHandler != null) {
                VivoColorTemperatureController.this.mColorHandler.removeMessages(80);
                Message message = VivoColorTemperatureController.this.mColorHandler.obtainMessage();
                message.obj = Integer.valueOf(mode);
                message.what = 80;
                VivoColorTemperatureController.this.mColorHandler.sendMessage(message);
            }
        }

        @Override // com.android.server.display.color.colormanager.VivoColorModeController.OnColorModeChangedListener
        public void onFingerprintStateChanged(boolean fpstate) {
            if (VivoColorTemperatureController.this.mColorHandler != null) {
                VivoColorTemperatureController.this.mColorHandler.removeMessages(81);
                Message message = VivoColorTemperatureController.this.mColorHandler.obtainMessage();
                message.obj = Boolean.valueOf(fpstate);
                message.what = 81;
                VivoColorTemperatureController.this.mColorHandler.sendMessage(message);
            }
        }
    }

    public class VivoColorTemperatureFactor {
        private static final int DEF_COLOR_B_INDEX = 5;
        private static final int DEF_COLOR_G_INDEX = 4;
        private static final int DEF_COLOR_R_INDEX = 3;
        private static final String DEVICE_TYPE_TABLET = "tablet";
        private static final String LCM_RGB_FILE = "ColorRGBFactor.json";
        private static final int MAX_COLOR_B_INDEX = 8;
        private static final int MAX_COLOR_G_INDEX = 7;
        private static final int MAX_COLOR_R_INDEX = 6;
        private static final int MIN_COLOR_B_INDEX = 2;
        private static final int MIN_COLOR_G_INDEX = 1;
        private static final int MIN_COLOR_R_INDEX = 0;
        private static final String RGB_FACTOR_CONFIG_BLUE_LIGHT = "RgbFactorBlueLight";
        private static final String RGB_FACTOR_CONFIG_COLOR_TEMP = "RgbFactorColorTemp";
        private static final String RGB_FACTOR_CONFIG_DEBUG = "Debug";
        private static final String RGB_FACTOR_CONFIG_FACTOR_ARRAY = "RgbFactorArray";
        private static final String RGB_FACTOR_CONFIG_PATH = "/system/etc/LcmConfig/ColorRGBFactor.json";
        private static final String RGB_FACTOR_CONFIG_RATIO = "RgbRatio";
        private static final String RGB_FACTOR_CONFIG_RATIO_ARRAY = "RgbRatioArray";
        private static final String RGB_FACTOR_CONFIG_USE_CONFIG = "UseConfig";
        private static final String STRING_COLOR_MODE_ENHANCED = "COLOR_MODE_ENHANCED";
        private static final String STRING_COLOR_MODE_MANAGED = "COLOR_MODE_PROFESSIONAL";
        private static final String STRING_COLOR_MODE_STANDARD = "COLOR_MODE_STANDARD";
        private static final String STRING_HAD_FINGERPRINT_MODE = "HadFingerprintMode";
        private static final String STRING_PANEL_NAME = "panelName";
        private static final String STRING_USE_PANEL_NAME = "UsePanelName";
        private static final String STRING_VALUE_DEFAULT = "default";
        private static final String STRING_VIVO_COLOR_MODE_FINGERPRINT = "VIVO_COLOR_MODE_FINGERPRINT";
        private static final String VIVO_MULTI_PANEL_PROPERTY = "MultiPanelProperty";
        private String mPanelTypeString;
        private JSONObject mRGBFactorJsonObject;
        private boolean mRGBFactorUseConfig;
        private boolean mUsePanelName = false;
        private String mPanelName = "unknown";
        private String[] mDisplayColor = {"persist.color.red.x", "persist.color.red.y", "persist.color.green.x", "persist.color.green.y", "persist.color.blue.x", "persist.color.blue.y"};
        private final String STRING_FORMULA_ONE = "OledBlueLightFormulaOne";
        private boolean mOledBlueLightFormulaOne = false;
        private boolean mRGBFactorDebug = false;
        private boolean mSupportColorManager = LcmFeature.mSupportColorManager;
        private String mDeviceType = LcmContext.mDeviceType;
        private boolean mHasDemoRgbFactorArrayIndex = false;
        private long mSBDCcorrColorMatrix2SensorPeriod = 3000;
        private ConcurrentHashMap<String, int[]> mBlueLightFactorMap = new ConcurrentHashMap<>();
        private ConcurrentHashMap<String, int[]> mColorTempFactorMap = new ConcurrentHashMap<>();
        private ConcurrentHashMap<String, double[]> mColorTempRatioMap = new ConcurrentHashMap<>();
        private ConcurrentHashMap<String, double[]> mCircleColorFactorMap = new ConcurrentHashMap<>();
        private ConcurrentHashMap<String, Integer[][]> mVicoSleepColormodeMap = new ConcurrentHashMap<>();
        private ConcurrentHashMap<String, int[]> m5200KColorTemp = new ConcurrentHashMap<>();
        private Vector<String> mVicoModeWhite = new Vector<>();
        private ConcurrentHashMap<String, double[]> mDemoCirclePointMap = new ConcurrentHashMap<>();
        private ConcurrentHashMap<String, int[]> mGameV2ColorTempMap = new ConcurrentHashMap<>();
        private float[][] mColorTransformMatrix = {new float[]{1.784211f, -0.66645f, -0.28816f, -0.83158f, 1.767105f, 0.023684f, 0.047368f, -0.10066f, 1.264474f}, new float[]{0.68f, 0.265f, 0.15f, 0.32f, 0.69f, 0.06f, 0.0f, 0.045f, 0.79f}, new float[]{2.535183f, -0.94695f, -0.4094433f, -0.83698f, 1.778583f, 0.023838043f, 0.031847f, -0.06767f, 0.850131f}, new float[]{2.088353f, -0.99063f, -0.32129f, -1.15529f, 2.236055f, 0.049531f, 0.066934f, -0.24543f, 1.271754f}, new float[]{0.64f, 0.3f, 0.15f, 0.33f, 0.6f, 0.06f, 0.03f, 0.1f, 0.79f}, new float[]{3.240625f, -1.53721f, -0.4986286f, -0.96893f, 1.875756f, 0.041517522f, 0.05571f, -0.20402f, 1.056996f}, new float[]{1.6877704f, -0.5174425f, -0.26135328f, -0.7210904f, 1.5950944f, 0.035795584f, 0.033320054f, -0.07765195f, 1.2255577f}, new float[]{0.688f, 0.23f, 0.14f, 0.311f, 0.73f, 0.045f, 0.001f, 0.04f, 0.815f}, new float[]{2.1299f, -0.6529922f, -0.3298176f, -0.7647364f, 1.691642f, 0.037962213f, 0.022989351f, -0.05357638f, 0.84558016f}};

        public VivoColorTemperatureFactor() {
            this.mRGBFactorUseConfig = false;
            this.mPanelTypeString = "";
            this.mRGBFactorUseConfig = loadRGBFactorConfig("/system/etc/LcmConfig/ColorRGBFactor.json");
            this.mPanelTypeString = converPropertyPanelType(LcmProperty.mPanelType, LcmProperty.mSupportSuperLcd);
        }

        private int[] updateBlueLightRGBFactorFromProperties(String panelType, String deviceType, String colorModeString, boolean supportColorManager, int[] tempRGBFactorArray) {
            String[] propertyArray = {"persist.sys.bluelight.minred", "persist.sys.bluelight.mingreen", "persist.sys.bluelight.minblue", "persist.sys.bluelight.defred", "persist.sys.bluelight.defgreen", "persist.sys.bluelight.defblue", LcmProperty.BLUELIGHT_MAXRED, LcmProperty.BLUELIGHT_MAXGREEN, LcmProperty.BLUELIGHT_MAXBLUE};
            int[] tempArray = {255, 230, 145, 255, 255, 255, LcmProperty.DEFAULT_COLORTEMP_STANDARD_MAXRED, 233, 255};
            if ((panelType.equals("oled") || panelType.equals("e1pro")) && supportColorManager) {
                if (colorModeString.equals(STRING_COLOR_MODE_MANAGED)) {
                    propertyArray[0] = LcmProperty.BLUELIGHT_MANAGE_MINRED;
                    propertyArray[1] = LcmProperty.BLUELIGHT_MANAGE_MINGREEN;
                    propertyArray[2] = LcmProperty.BLUELIGHT_MANAGE_MINBLUE;
                    propertyArray[3] = LcmProperty.BLUELIGHT_MANAGE_DEFRED;
                    propertyArray[4] = LcmProperty.BLUELIGHT_MANAGE_DEFGREEN;
                    propertyArray[5] = LcmProperty.BLUELIGHT_MANAGE_DEFBLUE;
                } else if (colorModeString.equals(STRING_VIVO_COLOR_MODE_FINGERPRINT)) {
                    propertyArray = new String[]{LcmProperty.BLUELIGHT_FINGERPRINT_MINRED, LcmProperty.BLUELIGHT_FINGERPRINT_MINGREEN, LcmProperty.BLUELIGHT_FINGERPRINT_MINBLUE, LcmProperty.BLUELIGHT_FINGERPRINT_DEFRED, LcmProperty.BLUELIGHT_FINGERPRINT_DEFGREEN, LcmProperty.BLUELIGHT_FINGERPRINT_DEFBLUE, LcmProperty.BLUELIGHT_FINGERPRINT_MAXRED, LcmProperty.BLUELIGHT_FINGERPRINT_MAXGREEN, LcmProperty.BLUELIGHT_FINGERPRINT_MAXBLUE};
                } else {
                    propertyArray = new String[]{LcmProperty.BLUELIGHT_STANDARD_MINRED, LcmProperty.BLUELIGHT_STANDARD_MINGREEN, LcmProperty.BLUELIGHT_STANDARD_MINBLUE, LcmProperty.BLUELIGHT_STANDARD_DEFRED, LcmProperty.BLUELIGHT_STANDARD_DEFGREEN, LcmProperty.BLUELIGHT_STANDARD_DEFBLUE, "persist.sys.bluelight.standard.maxred", LcmProperty.BLUELIGHT_MINGREEN, "persist.sys.bluelight.standard.maxblue"};
                }
            } else {
                propertyArray[0] = "persist.sys.bluelight.minred";
                propertyArray[1] = "persist.sys.bluelight.mingreen";
                propertyArray[2] = "persist.sys.bluelight.minblue";
                if (deviceType.equals(DEVICE_TYPE_TABLET) && colorModeString.equals(STRING_COLOR_MODE_MANAGED)) {
                    propertyArray[0] = LcmProperty.BLUELIGHT_MANAGE_MINRED;
                    propertyArray[1] = LcmProperty.BLUELIGHT_MANAGE_MINGREEN;
                    propertyArray[2] = LcmProperty.BLUELIGHT_MANAGE_MINBLUE;
                }
                if (panelType.equals("e1pro") && !colorModeString.equals(STRING_VIVO_COLOR_MODE_FINGERPRINT)) {
                    propertyArray[0] = LcmProperty.BLUELIGHT_E1PRO_MINRED;
                    propertyArray[1] = LcmProperty.BLUELIGHT_E1PRO_MINGREEN;
                    propertyArray[2] = LcmProperty.BLUELIGHT_E1PRO_MINBLUE;
                }
            }
            for (int i = 0; i < propertyArray.length; i++) {
                tempArray[i] = SystemProperties.getInt(propertyArray[i], tempRGBFactorArray[i]);
            }
            if (this.mRGBFactorDebug) {
                VSlog.d(VivoColorTemperatureController.TAG, "updateBlueLightRGBFactorFromProperties() property array: " + Arrays.toString(propertyArray));
                VSlog.d(VivoColorTemperatureController.TAG, "updateBlueLightRGBFactorFromProperties() property array value: " + Arrays.toString(tempArray));
            }
            return tempArray;
        }

        private int[] updateColorTempRGBFactorFromProperties(String panelType, String deviceType, String colorModeString, boolean supportColorManager, int[] tempRGBFactorArray) {
            String[] propertyArray = {LcmProperty.COLORTEMP_MINRED, LcmProperty.COLORTEMP_MINGREEN, LcmProperty.COLORTEMP_MINBLUE, LcmProperty.COLORTEMP_DEFRED, LcmProperty.COLORTEMP_DEFGREEN, LcmProperty.COLORTEMP_DEFBLUE, LcmProperty.COLORTEMP_MAXRED, LcmProperty.COLORTEMP_MAXGREEN, LcmProperty.COLORTEMP_MAXBLUE};
            int[] tempArray = {LcmProperty.DEFAULT_BLUELIGHT_STANDARD_MINRED, 165, 75, 240, 200, 145, 255, 255, 255};
            if ((panelType.equals("oled") || panelType.equals("e1pro")) && supportColorManager) {
                if (colorModeString.equals(STRING_COLOR_MODE_MANAGED)) {
                    propertyArray[0] = LcmProperty.COLORTEMP_MANAGE_MINRED;
                    propertyArray[1] = LcmProperty.COLORTEMP_MANAGE_MINGREEN;
                    propertyArray[2] = LcmProperty.COLORTEMP_MANAGE_MINBLUE;
                    propertyArray[6] = LcmProperty.COLORTEMP_MANAGE_MAXRED;
                    propertyArray[7] = LcmProperty.COLORTEMP_MANAGE_MAXGREEN;
                    propertyArray[8] = LcmProperty.COLORTEMP_MANAGE_MAXBLUE;
                } else if (colorModeString.equals(STRING_VIVO_COLOR_MODE_FINGERPRINT)) {
                    propertyArray = new String[]{LcmProperty.COLORTEMP_FINGERPRINT_MINRED, LcmProperty.COLORTEMP_FINGERPRINT_MINGREEN, LcmProperty.COLORTEMP_FINGERPRINT_MINBLUE, LcmProperty.COLORTEMP_FINGERPRINT_DEFRED, LcmProperty.COLORTEMP_FINGERPRINT_DEFGREEN, LcmProperty.COLORTEMP_FINGERPRINT_DEFBLUE, LcmProperty.COLORTEMP_FINGERPRINT_MAXRED, LcmProperty.COLORTEMP_FINGERPRINT_MAXGREEN, LcmProperty.COLORTEMP_FINGERPRINT_MAXBLUE};
                } else {
                    propertyArray = new String[]{LcmProperty.COLORTEMP_STANDARD_MINRED, LcmProperty.COLORTEMP_STANDARD_MINGREEN, LcmProperty.COLORTEMP_STANDARD_MINBLUE, LcmProperty.COLORTEMP_STANDARD_DEFRED, LcmProperty.COLORTEMP_STANDARD_DEFGREEN, LcmProperty.COLORTEMP_STANDARD_DEFBLUE, LcmProperty.COLORTEMP_STANDARD_MAXRED, LcmProperty.COLORTEMP_STANDARD_MAXGREEN, LcmProperty.COLORTEMP_STANDARD_MAXBLUE};
                }
            } else if (!panelType.equals("e1pro") || colorModeString.equals(STRING_VIVO_COLOR_MODE_FINGERPRINT)) {
                if (panelType.equals("super_lcd") && colorModeString.equals(STRING_COLOR_MODE_MANAGED)) {
                    if (deviceType.equals(DEVICE_TYPE_TABLET)) {
                        propertyArray = new String[]{LcmProperty.COLORTEMP_MANAGE_MINRED, LcmProperty.COLORTEMP_MANAGE_MINGREEN, LcmProperty.COLORTEMP_MANAGE_MINBLUE, LcmProperty.COLORTEMP_MANAGE_DEFRED, LcmProperty.COLORTEMP_MANAGE_DEFGREEN, LcmProperty.COLORTEMP_MANAGE_DEFBLUE, LcmProperty.COLORTEMP_MANAGE_MAXRED, LcmProperty.COLORTEMP_MANAGE_MAXGREEN, LcmProperty.COLORTEMP_MANAGE_MAXBLUE};
                    }
                }
            } else {
                propertyArray[0] = LcmProperty.COLORTEMP_E1PRO_MINRED;
                propertyArray[1] = LcmProperty.COLORTEMP_E1PRO_MINGREEN;
                propertyArray[2] = LcmProperty.COLORTEMP_E1PRO_MINBLUE;
                propertyArray[6] = LcmProperty.COLORTEMP_E1PRO_MAXRED;
                propertyArray[7] = LcmProperty.COLORTEMP_E1PRO_MAXGREEN;
                propertyArray[8] = LcmProperty.COLORTEMP_E1PRO_MAXBLUE;
            }
            for (int i = 0; i < propertyArray.length; i++) {
                tempArray[i] = SystemProperties.getInt(propertyArray[i], tempRGBFactorArray[i]);
            }
            if (this.mRGBFactorDebug) {
                VSlog.d(VivoColorTemperatureController.TAG, "updateColorTempRGBFactorFromProperties() property array: " + Arrays.toString(propertyArray));
                VSlog.d(VivoColorTemperatureController.TAG, "updateColorTempRGBFactorFromProperties() property array value: " + Arrays.toString(tempArray));
            }
            return tempArray;
        }

        /* JADX WARN: Code restructure failed: missing block: B:40:0x00c6, code lost:
        
            r0 = r15.getInt("rgbRatioArrayIndex");
         */
        /* JADX WARN: Code restructure failed: missing block: B:41:0x00ca, code lost:
        
            r14 = r7;
            r7 = r0;
         */
        /* JADX WARN: Incorrect condition in loop: B:75:0x019f */
        /* JADX WARN: Removed duplicated region for block: B:45:0x00d5  */
        /* JADX WARN: Removed duplicated region for block: B:66:0x0182  */
        /* JADX WARN: Removed duplicated region for block: B:76:0x01a1  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        private double[] getRGBRatioArray(java.lang.String r23, java.lang.String r24) throws org.json.JSONException {
            /*
                Method dump skipped, instructions count: 462
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoColorTemperatureController.VivoColorTemperatureFactor.getRGBRatioArray(java.lang.String, java.lang.String):double[]");
        }

        private boolean isConfigMode(String configPart, String panelType, int colorMode) throws JSONException {
            boolean isConfig = false;
            String supportColorManager = this.mSupportColorManager ? "true" : "false";
            String str = this.mDeviceType;
            String str2 = DEVICE_TYPE_TABLET;
            if (!DEVICE_TYPE_TABLET.equals(str)) {
                str2 = "default";
            }
            String deviceType = str2;
            String colorModeString = getColorModeString(colorMode);
            if (this.mRGBFactorUseConfig) {
                try {
                    JSONArray RgbBoundaryColorTempArray = this.mRGBFactorJsonObject.getJSONObject(configPart).getJSONArray(panelType);
                    int i = 0;
                    while (true) {
                        if (i >= RgbBoundaryColorTempArray.length()) {
                            break;
                        }
                        JSONObject obj = RgbBoundaryColorTempArray.getJSONObject(i);
                        if (deviceType.equals(obj.getString(VivoMultiLandsConstants.DEVICE_TYPE)) && supportColorManager.equals(obj.getString("supportColorManager")) && colorModeString.equals(obj.getString("colorMode"))) {
                            boolean matched = this.mUsePanelName ? getPanelNameMatched(obj) : true;
                            if (matched) {
                                isConfig = true;
                                break;
                            }
                        }
                        i++;
                    }
                } catch (JSONException e) {
                    VSlog.e(VivoColorTemperatureController.TAG, "Failed to isConfigMode, exception: " + e);
                }
            }
            VSlog.d(VivoColorTemperatureController.TAG, "isConfigMode, isConfig = " + isConfig);
            return isConfig;
        }

        /* JADX WARN: Code restructure failed: missing block: B:46:0x00d3, code lost:
        
            r7 = r15.getInt("rgbFactorArrayIndex");
         */
        /* JADX WARN: Code restructure failed: missing block: B:48:0x00da, code lost:
        
            if (r21.this$0.isDemoTemp() == false) goto L53;
         */
        /* JADX WARN: Code restructure failed: missing block: B:50:0x00e0, code lost:
        
            if (r15.has("demoRgbFactorArrayIndex") == false) goto L53;
         */
        /* JADX WARN: Code restructure failed: missing block: B:51:0x00e2, code lost:
        
            r21.mHasDemoRgbFactorArrayIndex = true;
         */
        /* JADX WARN: Code restructure failed: missing block: B:52:0x00e9, code lost:
        
            r10 = r8;
            r8 = r15.getInt("demoRgbFactorArrayIndex");
         */
        /* JADX WARN: Code restructure failed: missing block: B:53:0x00ec, code lost:
        
            r10 = r8;
            r8 = r17;
         */
        /* JADX WARN: Code restructure failed: missing block: B:54:0x00f0, code lost:
        
            r0 = e;
         */
        /* JADX WARN: Removed duplicated region for block: B:34:0x00ae A[Catch: JSONException -> 0x0110, TryCatch #5 {JSONException -> 0x0110, blocks: (B:19:0x0075, B:21:0x007d, B:23:0x0083, B:32:0x00a4, B:34:0x00ae, B:36:0x00b8, B:38:0x00c2, B:40:0x00c6), top: B:89:0x0075 }] */
        /* JADX WARN: Removed duplicated region for block: B:59:0x00ff  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        private int[] getRGBFactorArrayFromConfig(java.lang.String r22, java.lang.String r23, java.lang.String r24, java.lang.String r25, java.lang.String r26) throws org.json.JSONException {
            /*
                Method dump skipped, instructions count: 462
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoColorTemperatureController.VivoColorTemperatureFactor.getRGBFactorArrayFromConfig(java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String):int[]");
        }

        /* JADX INFO: Access modifiers changed from: private */
        public float[] multiplyMM(float[] matrix_a, int a_r, int a_c, float[] matrix_b, int b_r, int b_c) {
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

        private double[] getCircleColorMatrix(float x, float y, int colorMode, double centerX, double centerY, int R, int angle) {
            int i;
            float a = (float) ((x / R) + centerX);
            float b = (float) ((y / R) + centerY);
            float c_ = (float) ((angle * (-3.141592653589793d)) / 180.0d);
            float u = (float) ((((a - centerX) * Math.cos(c_)) - ((b - centerY) * Math.sin(c_))) + centerX);
            float v = (float) (((b - centerY) * Math.cos(c_)) + ((a - centerX) * Math.sin(c_)) + centerY);
            float target_x = (9.0f * u) / (((u * 6.0f) - (v * 16.0f)) + 12.0f);
            float target_y = (4.0f * v) / (((6.0f * u) - (16.0f * v)) + 12.0f);
            double[] RGB = {1.0d, 1.0d, 1.0d};
            if (colorMode > 2) {
                return RGB;
            }
            float[] matrix_trans = new float[9];
            float[] W_inRgb = {1.0f, 1.0f, 1.0f};
            float[] matrix_A = (float[]) this.mColorTransformMatrix[colorMode * 3].clone();
            float[] matrix_B = (float[]) this.mColorTransformMatrix[(colorMode * 3) + 1].clone();
            float[] matrix_C = (float[]) this.mColorTransformMatrix[(colorMode * 3) + 2].clone();
            float[] rgb = {target_x / target_y, 1.0f, ((1.0f - target_x) - target_y) / target_y};
            Boolean.valueOf(true);
            float[] rgb2 = multiplyMM(matrix_A, 3, 3, rgb, 3, 1);
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    matrix_trans[(r * 3) + c] = matrix_B[(r * 3) + c] * rgb2[c];
                }
            }
            float[] matrix_trans2 = multiplyMM(matrix_C, 3, 3, matrix_trans, 3, 3);
            float[] fArr = new float[3];
            float[] W_outRgb = multiplyMM(matrix_trans2, 3, 3, W_inRgb, 3, 1);
            float out_max = W_outRgb[0] > W_outRgb[1] ? W_outRgb[0] : W_outRgb[1];
            float out_max2 = out_max > W_outRgb[2] ? out_max : W_outRgb[2];
            if (out_max2 <= 1.0f) {
                i = 3;
            } else {
                float gain = 1.0f / out_max2;
                float[] rgb_ = {(target_x / target_y) * gain, gain, (((1.0f - target_x) - target_y) / target_y) * gain};
                i = 3;
                float[] rgb_2 = multiplyMM(matrix_A, 3, 3, rgb_, 3, 1);
                for (int r2 = 0; r2 < 3; r2++) {
                    for (int c2 = 0; c2 < 3; c2++) {
                        matrix_trans2[(r2 * 3) + c2] = matrix_B[(r2 * 3) + c2] * rgb_2[c2];
                    }
                }
                matrix_trans2 = multiplyMM(matrix_C, 3, 3, matrix_trans2, 3, 3);
            }
            float[] fArr2 = new float[i];
            float[] W_outRgb_2 = multiplyMM(matrix_trans2, 3, 3, W_inRgb, 3, 1);
            RGB[0] = Math.pow(W_outRgb_2[0], 0.45454545454545453d);
            RGB[1] = Math.pow(W_outRgb_2[1], 0.45454545454545453d);
            RGB[2] = Math.pow(W_outRgb_2[2], 0.45454545454545453d);
            if (Double.isNaN(RGB[0]) || RGB[0] < 0.1d) {
                RGB[0] = 1.0d;
            }
            if (Double.isNaN(RGB[1]) || RGB[1] < 0.1d) {
                RGB[1] = 1.0d;
            }
            if (Double.isNaN(RGB[2]) || RGB[2] < 0.1d) {
                RGB[2] = 1.0d;
            }
            return RGB;
        }

        /* JADX WARN: Removed duplicated region for block: B:57:0x020d A[Catch: Exception -> 0x0267, TryCatch #1 {Exception -> 0x0267, blocks: (B:54:0x01f4, B:55:0x0202, B:58:0x0215, B:57:0x020d), top: B:74:0x01f4 }] */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public double[] getCircleColorRGB(float r31, float r32, int r33) throws org.json.JSONException {
            /*
                Method dump skipped, instructions count: 818
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoColorTemperatureController.VivoColorTemperatureFactor.getCircleColorRGB(float, float, int):double[]");
        }

        public double[] getColorTempRGBFactor(int factor, int colorMode) throws JSONException {
            String supportColorManager;
            int[] rgbFactorArray;
            double[] rgb_ratio_array;
            double[] retVal;
            double[] retVal2 = {1.0d, 1.0d, 1.0d};
            if (!VivoColorTemperatureController.this.mEyeProEnable) {
                return retVal2;
            }
            String colorModeString = getColorModeString(colorMode);
            double factor_r = 1.0d;
            double factor_g = 1.0d;
            double factor_b = 1.0d;
            double[] dArr = {1.0d, 1.0d, 1.0d};
            int[] iArr = {0, 0, 0, 0, 0, 0, 0, 0, 0};
            if (!this.mRGBFactorDebug) {
                if (!this.mColorTempFactorMap.containsKey(colorModeString) || !this.mColorTempRatioMap.containsKey(colorModeString)) {
                    supportColorManager = this.mSupportColorManager ? "true" : "false";
                    String deviceType = DEVICE_TYPE_TABLET.equals(this.mDeviceType) ? DEVICE_TYPE_TABLET : "default";
                    this.mRGBFactorUseConfig = loadRGBFactorConfig("/system/etc/LcmConfig/ColorRGBFactor.json");
                    int[] rgbFactorArrayTemp = getRGBFactorArrayFromConfig(RGB_FACTOR_CONFIG_COLOR_TEMP, this.mPanelTypeString, deviceType, supportColorManager, colorModeString);
                    rgbFactorArray = updateColorTempRGBFactorFromProperties(this.mPanelTypeString, deviceType, colorModeString, this.mSupportColorManager, rgbFactorArrayTemp);
                    this.mColorTempFactorMap.put(colorModeString, rgbFactorArray);
                    double[] rgb_ratio_array2 = getRGBRatioArray(this.mPanelTypeString, colorModeString);
                    this.mColorTempRatioMap.put(colorModeString, rgb_ratio_array2);
                    rgb_ratio_array = rgb_ratio_array2;
                } else {
                    rgbFactorArray = this.mColorTempFactorMap.get(colorModeString);
                    rgb_ratio_array = this.mColorTempRatioMap.get(colorModeString);
                }
            } else {
                supportColorManager = this.mSupportColorManager ? "true" : "false";
                String deviceType2 = DEVICE_TYPE_TABLET.equals(this.mDeviceType) ? DEVICE_TYPE_TABLET : "default";
                this.mRGBFactorUseConfig = loadRGBFactorConfig("/system/etc/LcmConfig/ColorRGBFactor.json");
                int[] rgbFactorArrayTemp2 = getRGBFactorArrayFromConfig(RGB_FACTOR_CONFIG_COLOR_TEMP, this.mPanelTypeString, deviceType2, supportColorManager, colorModeString);
                rgbFactorArray = updateColorTempRGBFactorFromProperties(this.mPanelTypeString, deviceType2, colorModeString, this.mSupportColorManager, rgbFactorArrayTemp2);
                rgb_ratio_array = getRGBRatioArray(this.mPanelTypeString, colorModeString);
            }
            if (rgb_ratio_array == null) {
                return retVal2;
            }
            if (rgbFactorArray == null) {
                return retVal2;
            }
            if (factor < 0 || factor > 127) {
                retVal = retVal2;
                if (factor > 127 && factor <= 255) {
                    factor_r = (255.0d - (((rgbFactorArray[3] - rgbFactorArray[0]) / 127.0d) * (factor - 128))) / 255.0d;
                    factor_g = (255.0d - (((rgbFactorArray[4] - rgbFactorArray[1]) / 127.0d) * (factor - 128))) / 255.0d;
                    factor_b = (255.0d - (((rgbFactorArray[5] - rgbFactorArray[2]) / 127.0d) * (factor - 128))) / 255.0d;
                }
            } else {
                retVal = retVal2;
                factor_r = (rgbFactorArray[6] + (((rgbFactorArray[3] - rgbFactorArray[6]) / 127.0d) * factor)) / 255.0d;
                factor_g = (rgbFactorArray[7] + (((rgbFactorArray[4] - rgbFactorArray[7]) / 127.0d) * factor)) / 255.0d;
                factor_b = (rgbFactorArray[8] + (((rgbFactorArray[5] - rgbFactorArray[8]) / 127.0d) * factor)) / 255.0d;
            }
            if (VivoColorTemperatureController.this.isDemoTemp() && this.mHasDemoRgbFactorArrayIndex && factor > 127 && factor <= 255) {
                factor_r = (rgbFactorArray[3] + (((rgbFactorArray[0] - rgbFactorArray[3]) / 127.0d) * (factor - 128))) / 255.0d;
                factor_g = (rgbFactorArray[4] + (((rgbFactorArray[1] - rgbFactorArray[4]) / 127.0d) * (factor - 128))) / 255.0d;
                factor_b = (rgbFactorArray[5] + (((rgbFactorArray[2] - rgbFactorArray[5]) / 127.0d) * (factor - 128))) / 255.0d;
            }
            retVal[0] = rgb_ratio_array[0] * factor_r;
            retVal[1] = rgb_ratio_array[1] * factor_g;
            retVal[2] = rgb_ratio_array[2] * factor_b;
            return retVal;
        }

        public double[] getBlueLightRGBFactor(int factor, int colorMode) throws JSONException {
            int factor2;
            double factor_r;
            int i;
            String supportColorManager;
            int[] rgbFactorArray;
            double[] rgb_ratio_array;
            double factor_r2;
            double[] retVal = {0.0d, 0.0d, 0.0d};
            double factor_g = 1.0d;
            double factor_b = 1.0d;
            int[] iArr = {0, 0, 0, 0, 0, 0, 0, 0, 0};
            double[] dArr = {1.0d, 1.0d, 1.0d};
            String colorModeString = getColorModeString(colorMode);
            int eye_ratio = SystemProperties.getInt(LcmProperty.BLUELIGHT_RATIO, 255);
            int factor3 = (int) (factor * (eye_ratio / 255.0d));
            if (!this.mRGBFactorDebug) {
                factor2 = factor3;
                factor_r = 1.0d;
                i = 255;
                if (!this.mBlueLightFactorMap.containsKey(colorModeString) || !this.mColorTempRatioMap.containsKey(colorModeString)) {
                    supportColorManager = this.mSupportColorManager ? "true" : "false";
                    String deviceType = DEVICE_TYPE_TABLET.equals(this.mDeviceType) ? DEVICE_TYPE_TABLET : "default";
                    this.mRGBFactorUseConfig = loadRGBFactorConfig("/system/etc/LcmConfig/ColorRGBFactor.json");
                    int[] rgbFactorArrayTemp = getRGBFactorArrayFromConfig(RGB_FACTOR_CONFIG_BLUE_LIGHT, this.mPanelTypeString, deviceType, supportColorManager, colorModeString);
                    rgbFactorArray = updateBlueLightRGBFactorFromProperties(this.mPanelTypeString, deviceType, colorModeString, this.mSupportColorManager, rgbFactorArrayTemp);
                    this.mBlueLightFactorMap.put(colorModeString, rgbFactorArray);
                    double[] rgb_ratio_array2 = getRGBRatioArray(this.mPanelTypeString, colorModeString);
                    this.mColorTempRatioMap.put(colorModeString, rgb_ratio_array2);
                    rgb_ratio_array = rgb_ratio_array2;
                } else {
                    rgbFactorArray = this.mBlueLightFactorMap.get(colorModeString);
                    rgb_ratio_array = this.mColorTempRatioMap.get(colorModeString);
                }
            } else {
                supportColorManager = this.mSupportColorManager ? "true" : "false";
                String deviceType2 = DEVICE_TYPE_TABLET.equals(this.mDeviceType) ? DEVICE_TYPE_TABLET : "default";
                this.mRGBFactorUseConfig = loadRGBFactorConfig("/system/etc/LcmConfig/ColorRGBFactor.json");
                int[] rgbFactorArrayTemp2 = getRGBFactorArrayFromConfig(RGB_FACTOR_CONFIG_BLUE_LIGHT, this.mPanelTypeString, deviceType2, supportColorManager, colorModeString);
                factor2 = factor3;
                factor_r = 1.0d;
                rgbFactorArray = updateBlueLightRGBFactorFromProperties(this.mPanelTypeString, deviceType2, colorModeString, this.mSupportColorManager, rgbFactorArrayTemp2);
                rgb_ratio_array = getRGBRatioArray(this.mPanelTypeString, colorModeString);
                i = 255;
            }
            if (rgb_ratio_array == null || rgbFactorArray == null) {
                return retVal;
            }
            if ((this.mPanelTypeString.equals("oled") || this.mPanelTypeString.equals("e1pro")) && (this.mSupportColorManager || this.mOledBlueLightFormulaOne)) {
                if (factor2 < 0 || factor2 > 127) {
                    int[] rgbFactorArray2 = rgbFactorArray;
                    if (factor2 > 127 && factor2 <= i) {
                        factor_g = (rgbFactorArray2[4] - (((rgbFactorArray2[4] - rgbFactorArray2[1]) / 127.0d) * (factor2 - 128))) / 255.0d;
                        factor_b = (rgbFactorArray2[5] - (((rgbFactorArray2[5] - rgbFactorArray2[2]) / 127.0d) * (factor2 - 128))) / 255.0d;
                        factor_r = (rgbFactorArray2[3] - (((rgbFactorArray2[3] - rgbFactorArray2[0]) / 127.0d) * (factor2 - 128))) / 255.0d;
                    }
                } else {
                    int[] rgbFactorArray3 = rgbFactorArray;
                    factor_g = (rgbFactorArray[7] - (((rgbFactorArray[7] - rgbFactorArray[4]) / 127.0d) * factor2)) / 255.0d;
                    factor_b = (rgbFactorArray3[8] - (((rgbFactorArray3[8] - rgbFactorArray3[5]) / 127.0d) * factor2)) / 255.0d;
                    factor_r = (rgbFactorArray[6] - (((rgbFactorArray[6] - rgbFactorArray[3]) / 127.0d) * factor2)) / 255.0d;
                }
            } else {
                int factor4 = 255 - factor2;
                double temp_r = rgbFactorArray[0];
                double temp_g = rgbFactorArray[1];
                double temp_b = rgbFactorArray[2];
                if (factor4 == i) {
                    factor_r2 = 1.0d;
                } else {
                    factor_r2 = temp_r / 255.0d;
                }
                double temp_r2 = factor4;
                factor_g = (temp_g + (((255.0d - temp_g) * temp_r2) / 255.0d)) / 255.0d;
                factor_b = ((((255.0d - temp_b) * factor4) / 255.0d) + temp_b) / 255.0d;
                factor_r = factor_r2;
            }
            retVal[0] = rgb_ratio_array[0] * factor_r;
            retVal[1] = rgb_ratio_array[1] * factor_g;
            retVal[2] = rgb_ratio_array[2] * factor_b;
            return retVal;
        }

        public Integer[][] getVicoSleepRGBArray(int mode) throws JSONException {
            boolean panelNameMatched;
            String colorModeString = getColorModeString(mode);
            Integer[][] vicoRgbMap = {new Integer[]{1, 6000, 255, 241, 238}, new Integer[]{2, 5750, 255, 239, 231}, new Integer[]{3, 5500, 255, 238, 223}, new Integer[]{4, 5250, 255, 233, 215}, new Integer[]{5, 5000, 255, 230, Integer.valueOf(ProcessList.WORKING_STATE_APP_ADJ)}, new Integer[]{6, 4750, 255, 225, Integer.valueOf(KernelConfig.FRC_PQ_LEVEL)}, new Integer[]{7, 4500, 255, 221, Integer.valueOf(KernelConfig.SDR2HDR_AI_TM)}, new Integer[]{8, 4250, 255, Integer.valueOf(LcmProperty.DEFAULT_COLORTEMP_STANDARD_MAXRED), 173}};
            if (VivoColorTemperatureController.this.mColorFactor.mRGBFactorDebug || !this.mVicoSleepColormodeMap.containsKey(colorModeString)) {
                VivoColorTemperatureFactor vivoColorTemperatureFactor = VivoColorTemperatureController.this.mColorFactor;
                VivoColorTemperatureFactor vivoColorTemperatureFactor2 = VivoColorTemperatureController.this.mColorFactor;
                this.mRGBFactorUseConfig = vivoColorTemperatureFactor.loadRGBFactorConfig("/system/etc/LcmConfig/ColorRGBFactor.json");
                int vicoSleepColorTempIndex = 0;
                Boolean matched = false;
                if (VivoColorTemperatureController.this.mColorFactor.mRGBFactorUseConfig) {
                    try {
                        JSONArray vicoRgbJSONArray = VivoColorTemperatureController.this.mColorFactor.mRGBFactorJsonObject.getJSONArray("VicoColorTempFactor");
                        int i = 0;
                        while (true) {
                            if (i >= vicoRgbJSONArray.length()) {
                                break;
                            }
                            JSONObject obj = vicoRgbJSONArray.getJSONObject(i);
                            VivoColorTemperatureFactor vivoColorTemperatureFactor3 = VivoColorTemperatureController.this.mColorFactor;
                            if ("default".equals(obj.getString("colorMode"))) {
                                vicoSleepColorTempIndex = obj.getInt("VicoColorTempIndex");
                            }
                            if (colorModeString.equals(obj.getString("colorMode"))) {
                                if (VivoColorTemperatureController.this.mColorFactor.mUsePanelName) {
                                    panelNameMatched = VivoColorTemperatureController.this.mColorFactor.getPanelNameMatched(obj);
                                } else {
                                    panelNameMatched = true;
                                }
                                matched = Boolean.valueOf(panelNameMatched);
                                if (matched.booleanValue()) {
                                    int vicoSleepColorTempIndex2 = obj.getInt("VicoColorTempIndex");
                                    vicoSleepColorTempIndex = vicoSleepColorTempIndex2;
                                    break;
                                }
                            }
                            i++;
                        }
                        VSlog.d(VivoColorTemperatureController.TAG, "VICO RGB matched status " + matched + ", color mode " + colorModeString + ", use array index " + vicoSleepColorTempIndex);
                        JSONArray vicoRgbArrayIntJSONArray = VivoColorTemperatureController.this.mColorFactor.mRGBFactorJsonObject.getJSONArray("VicoColorTempFactorArray").getJSONObject(vicoSleepColorTempIndex).getJSONArray("vicoFactorMap");
                        if (vicoRgbArrayIntJSONArray != null && vicoRgbArrayIntJSONArray.length() > 0) {
                            int vicoMaxLevel = vicoRgbArrayIntJSONArray.length();
                            vicoRgbMap = new Integer[vicoMaxLevel][];
                            for (int i2 = 0; i2 < vicoRgbArrayIntJSONArray.length(); i2++) {
                                JSONArray subArr = vicoRgbArrayIntJSONArray.getJSONArray(i2);
                                if (subArr != null && subArr.length() > 0) {
                                    vicoRgbMap[i2] = new Integer[subArr.length()];
                                    for (int j = 0; j < subArr.length(); j++) {
                                        vicoRgbMap[i2][j] = Integer.valueOf(subArr.getString(j));
                                    }
                                }
                            }
                        }
                    } catch (JSONException e) {
                        VSlog.e(VivoColorTemperatureController.TAG, "Failed to get VICO RGB array, exception: " + e);
                    }
                }
                this.mVicoSleepColormodeMap.put(colorModeString, vicoRgbMap);
                return vicoRgbMap;
            }
            return this.mVicoSleepColormodeMap.get(colorModeString);
        }

        /* JADX WARN: Code restructure failed: missing block: B:17:0x0059, code lost:
        
            r11 = r10.getJSONArray("GameV2ColorTempRGB");
         */
        /* JADX WARN: Code restructure failed: missing block: B:18:0x005f, code lost:
        
            if (r11 == null) goto L37;
         */
        /* JADX WARN: Code restructure failed: missing block: B:20:0x0065, code lost:
        
            if (r11.length() <= 0) goto L37;
         */
        /* JADX WARN: Code restructure failed: missing block: B:21:0x0067, code lost:
        
            r12 = 0;
         */
        /* JADX WARN: Code restructure failed: missing block: B:23:0x006c, code lost:
        
            if (r12 >= r11.length()) goto L58;
         */
        /* JADX WARN: Code restructure failed: missing block: B:24:0x006e, code lost:
        
            r13 = r11.getJSONArray(r12);
         */
        /* JADX WARN: Code restructure failed: missing block: B:25:0x0072, code lost:
        
            if (r13 == null) goto L34;
         */
        /* JADX WARN: Code restructure failed: missing block: B:27:0x0078, code lost:
        
            if (r13.length() <= 0) goto L34;
         */
        /* JADX WARN: Code restructure failed: missing block: B:28:0x007a, code lost:
        
            r14 = r13.length() - r7;
            r15 = r13.getString(r5);
            r7 = new int[r14];
            r5 = 1;
         */
        /* JADX WARN: Code restructure failed: missing block: B:30:0x008d, code lost:
        
            if (r5 >= r13.length()) goto L61;
         */
        /* JADX WARN: Code restructure failed: missing block: B:31:0x008f, code lost:
        
            r7[r5 - 1] = java.lang.Integer.valueOf(r13.getString(r5)).intValue();
            vivo.util.VSlog.d(com.android.server.display.color.colormanager.VivoColorTemperatureController.TAG, "subRGB[" + (r5 - 1) + "]=" + r7[r5 - 1]);
            r5 = r5 + 1;
            r0 = r0;
         */
        /* JADX WARN: Code restructure failed: missing block: B:32:0x00ce, code lost:
        
            r17 = r0;
            vivo.util.VSlog.d(com.android.server.display.color.colormanager.VivoColorTemperatureController.TAG, "getGameV2RGBArray pcg = " + r15);
            r18.mGameV2ColorTempMap.put(r15, r7);
         */
        /* JADX WARN: Code restructure failed: missing block: B:34:0x00ed, code lost:
        
            r17 = r0;
         */
        /* JADX WARN: Code restructure failed: missing block: B:35:0x00ef, code lost:
        
            r12 = r12 + 1;
            r0 = r17;
            r5 = 0;
            r7 = 1;
         */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public double[] getGameV2RGBArray(int r19) throws org.json.JSONException {
            /*
                Method dump skipped, instructions count: 434
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoColorTemperatureController.VivoColorTemperatureFactor.getGameV2RGBArray(int):double[]");
        }

        private boolean getPropertyValueBoolean(String propertyName, boolean defaultReturnValue) {
            try {
                if (this.mRGBFactorJsonObject.has(propertyName)) {
                    VSlog.d(VivoColorTemperatureController.TAG, "Config has property " + propertyName);
                    return this.mRGBFactorJsonObject.getString(propertyName).equals("true");
                }
            } catch (JSONException e) {
                VSlog.e(VivoColorTemperatureController.TAG, "Failed to get property value, exception: " + e);
            }
            return defaultReturnValue;
        }

        private boolean getPanelNameMatched(JSONObject obj) {
            try {
                if (this.mPanelName != null && obj.has(STRING_PANEL_NAME)) {
                    if (obj.getString(STRING_PANEL_NAME).contains(this.mPanelName)) {
                        return true;
                    }
                    return false;
                }
                return false;
            } catch (JSONException e) {
                VSlog.e(VivoColorTemperatureController.TAG, "Failed to get panel name, exception: " + e);
                return false;
            }
        }

        public double[] getSBD5200KColorTempFactor(int colorMode, float ratio) throws JSONException {
            double[] retVal = {1.0d, 1.0d, 1.0d};
            String colorModeString = getColorModeString(colorMode);
            if (this.mRGBFactorDebug || !this.m5200KColorTemp.containsKey(colorModeString)) {
                this.mRGBFactorUseConfig = loadRGBFactorConfig("/system/etc/LcmConfig/ColorRGBFactor.json");
                initVicoModeConfig();
            }
            int[] ret = this.m5200KColorTemp.get(colorModeString);
            if (ret != null) {
                retVal[0] = 1.0f - ((1.0f - (ret[0] / 255.0f)) * ratio);
                retVal[1] = 1.0f - ((1.0f - (ret[1] / 255.0f)) * ratio);
                retVal[2] = 1.0f - ((1.0f - (ret[2] / 255.0f)) * ratio);
            } else {
                retVal[0] = VivoColorTemperatureController.this.mMatrix[0];
                retVal[1] = VivoColorTemperatureController.this.mMatrix[5];
                retVal[2] = VivoColorTemperatureController.this.mMatrix[10];
            }
            return retVal;
        }

        private void initVicoModeConfig() throws JSONException {
            if (this.mRGBFactorUseConfig) {
                try {
                    if (this.mRGBFactorJsonObject.has("VicoModeConfig")) {
                        JSONObject vicoModeConfig = this.mRGBFactorJsonObject.getJSONObject("VicoModeConfig");
                        if (vicoModeConfig.has("VicoModeWhiteList")) {
                            JSONArray vicoModeWhiteList = vicoModeConfig.getJSONArray("VicoModeWhiteList");
                            for (int i = 0; i < vicoModeWhiteList.length(); i++) {
                                this.mVicoModeWhite.add(vicoModeWhiteList.get(i).toString());
                            }
                        }
                        if (vicoModeConfig.has("SBDCcorrColorMatrix2SensorPeriod")) {
                            this.mSBDCcorrColorMatrix2SensorPeriod = vicoModeConfig.getLong("SBDCcorrColorMatrix2SensorPeriod");
                        }
                        if (vicoModeConfig.has("5200KColorModeTempArray")) {
                            JSONArray fix5200KColorModeTempArray = vicoModeConfig.getJSONArray("5200KColorModeTempArray");
                            for (int i2 = 0; i2 < fix5200KColorModeTempArray.length(); i2++) {
                                int[] retint = {255, 244, 201};
                                JSONObject fix5200KColorModeTemp = fix5200KColorModeTempArray.getJSONObject(i2);
                                JSONArray colorModeTemp = fix5200KColorModeTemp.getJSONArray("array");
                                for (int j = 0; j < colorModeTemp.length(); j++) {
                                    retint[j] = colorModeTemp.optInt(j);
                                }
                                VSlog.d(VivoColorTemperatureController.TAG, "colorMode : " + fix5200KColorModeTemp.getString("colorMode") + "array : " + retint[0] + VivoWmsFoldUiUtil.COLON_SEPARATOR + retint[1] + VivoWmsFoldUiUtil.COLON_SEPARATOR + retint[2]);
                                this.m5200KColorTemp.put(fix5200KColorModeTemp.getString("colorMode"), retint);
                            }
                        }
                    }
                } catch (JSONException e) {
                    VSlog.e(VivoColorTemperatureController.TAG, "Failed to get Vicomode White, exception: " + e);
                }
            }
        }

        private boolean loadRGBFactorConfig(String configPath) {
            String fileContent;
            boolean isOdmSupport = VivoLcmUtils.isOdmSupport(LCM_RGB_FILE);
            if (isOdmSupport) {
                configPath = "/odm/etc/LcmConfig/ColorRGBFactor.json";
            }
            if (VivoLcmUtils.isFileExist(configPath)) {
                if (isOdmSupport) {
                    fileContent = VivoLcmUtils.readJsonByLcmCtl(configPath);
                } else {
                    fileContent = VivoLcmUtils.readJson(configPath);
                }
                try {
                    this.mRGBFactorJsonObject = new JSONObject(fileContent);
                    this.mRGBFactorDebug = this.mRGBFactorJsonObject.getString(RGB_FACTOR_CONFIG_DEBUG).equals("true");
                    this.mOledBlueLightFormulaOne = getPropertyValueBoolean("OledBlueLightFormulaOne", false);
                    this.mUsePanelName = getPropertyValueBoolean(STRING_USE_PANEL_NAME, false);
                    if (!this.mUsePanelName) {
                        return true;
                    }
                    this.mPanelName = VivoLcmUtils.getLcmPanelName();
                    setMultiScreenProperties(this.mPanelName);
                    if (!this.mRGBFactorDebug) {
                        return true;
                    }
                    VSlog.d(VivoColorTemperatureController.TAG, "Get panel name: " + this.mPanelName);
                    return true;
                } catch (JSONException e) {
                    VSlog.e(VivoColorTemperatureController.TAG, "Failed to load color config file, exception: " + e);
                    return false;
                }
            }
            VSlog.e(VivoColorTemperatureController.TAG, "Color config file does not exist.");
            return false;
        }

        private void setMultiScreenProperties(String mPanelName) throws JSONException {
            try {
                if (this.mRGBFactorJsonObject.has(VIVO_MULTI_PANEL_PROPERTY)) {
                    JSONArray MulitPanelPropJSONArray = this.mRGBFactorJsonObject.getJSONArray(VIVO_MULTI_PANEL_PROPERTY);
                    for (int i = 0; i < MulitPanelPropJSONArray.length(); i++) {
                        JSONObject obj = MulitPanelPropJSONArray.getJSONObject(i);
                        if (mPanelName != null && mPanelName.equals(obj.getString(STRING_PANEL_NAME))) {
                            if (this.mRGBFactorDebug) {
                                VSlog.d(VivoColorTemperatureController.TAG, "Json panel name: " + obj.getString(STRING_PANEL_NAME));
                            }
                            setDisplayColorProperties(obj);
                            return;
                        }
                    }
                }
            } catch (JSONException e) {
                VSlog.e(VivoColorTemperatureController.TAG, "Failed to set multiScreenProperties, exception: " + e);
            }
        }

        private void setDisplayColorProperties(JSONObject obj) {
            VSlog.i(VivoColorTemperatureController.TAG, "Successfully entered setDisplayColorProperties.");
            for (int j = 0; j < this.mDisplayColor.length; j++) {
                try {
                    if (obj.has(this.mDisplayColor[j])) {
                        SystemProperties.set(this.mDisplayColor[j], Integer.toString(obj.getInt(this.mDisplayColor[j])));
                    }
                } catch (JSONException e) {
                    VSlog.e(VivoColorTemperatureController.TAG, "parseConf missing mMultiScreenProp, exception: " + e);
                    return;
                }
            }
        }

        private String converPropertyPanelType(String panelType, boolean supportSuperLcd) {
            return !panelType.startsWith("tft") ? supportSuperLcd ? "e1pro" : "oled" : supportSuperLcd ? "super_lcd" : "lcd";
        }

        /* JADX INFO: Access modifiers changed from: private */
        public String getColorModeString(int colorMode) {
            switch (colorMode) {
                case 0:
                    return STRING_COLOR_MODE_STANDARD;
                case 1:
                    return STRING_COLOR_MODE_MANAGED;
                case 2:
                    return STRING_COLOR_MODE_ENHANCED;
                case 3:
                    return STRING_COLOR_MODE_MANAGED;
                case VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT /* 509 */:
                    return STRING_VIVO_COLOR_MODE_FINGERPRINT;
                default:
                    return "default";
            }
        }

        /* JADX WARN: Code restructure failed: missing block: B:19:0x0052, code lost:
        
            r8 = r7.getJSONArray("ReduceBrightFactor");
         */
        /* JADX WARN: Code restructure failed: missing block: B:20:0x0058, code lost:
        
            if (r8 == null) goto L33;
         */
        /* JADX WARN: Code restructure failed: missing block: B:22:0x005e, code lost:
        
            if (r8.length() <= 0) goto L33;
         */
        /* JADX WARN: Code restructure failed: missing block: B:23:0x0060, code lost:
        
            r9 = new float[r8.length()];
            r10 = 0;
         */
        /* JADX WARN: Code restructure failed: missing block: B:25:0x006b, code lost:
        
            if (r10 >= r8.length()) goto L50;
         */
        /* JADX WARN: Code restructure failed: missing block: B:26:0x006d, code lost:
        
            r9[r10] = java.lang.Float.valueOf(r8.getString(r10)).floatValue();
            vivo.util.VSlog.d(com.android.server.display.color.colormanager.VivoColorTemperatureController.TAG, "getReduceBrightFactor factor[" + r10 + "]=" + r9[r10]);
            r10 = r10 + 1;
         */
        /* JADX WARN: Code restructure failed: missing block: B:27:0x00a1, code lost:
        
            r13.this$0.mVivoReduceBrightFactor = r9;
         */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public float getReduceBrightFactor(int r14) throws org.json.JSONException {
            /*
                Method dump skipped, instructions count: 318
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.colormanager.VivoColorTemperatureController.VivoColorTemperatureFactor.getReduceBrightFactor(int):float");
        }
    }

    private final class VivoNightDisplayNotification implements TwilightListener {
        private static final String CHANNEL_ID = "Eye";
        private static final int NOTIFICATION_MAX_COUNT = 3;
        private static final int NOTIFICATION_STATE_INIT = 0;
        private static final int NOTIFICATION_STATE_PEND_SEND = 2;
        private static final int NOTIFICATION_STATE_REMOVED = 3;
        private static final int NOTIFICATION_STATE_SENDED = 1;
        private static final String VIVO_ACTION_NOTIFICATION_CLICK = "vivo.night.display.action.notification.click";
        private static final String VIVO_ACTION_NOTIFICATION_DELETED = "vivo.night.display.action.notification.deleted";
        private static final int VIVO_NIGHT_DISPLAY_NOTIFICATION_ID = 1;
        private static final String VIVO_NOTIFICATION_COUNT = "persist.sys.notification.count";
        private BroadcastReceiver mBroadcastReceiver = null;
        private int mNotificationCount;
        private NotificationManager mNotificationManager;
        private boolean mNotificationStart;
        private int mNotificationState;
        private Resources mResources;

        public VivoNightDisplayNotification() {
            this.mResources = VivoColorTemperatureController.this.mContext.getResources();
            this.mNotificationManager = (NotificationManager) VivoColorTemperatureController.this.mContext.getSystemService("notification");
            registerNotificationChannel();
        }

        public TwilightState getTwilightState() {
            if (VivoColorTemperatureController.this.mTwilightManager == null) {
                return null;
            }
            TwilightState state = VivoColorTemperatureController.this.mTwilightManager.getLastTwilightState();
            return state;
        }

        public void updateNotification(TwilightState state) {
            if (state == null) {
                return;
            }
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime sunrise = state.sunrise();
            LocalDateTime sunset = state.sunset();
            boolean isSunset = state.isNight();
            VSlog.d(VivoColorTemperatureController.TAG, " updateNotification now=" + now + " sunrise=" + sunrise + " sunset=" + sunset + " isSunset=" + isSunset);
            if (!isSunset || this.mNotificationCount <= 0) {
                if (this.mNotificationState == 2) {
                    this.mNotificationState = 0;
                    return;
                } else {
                    removeNotification();
                    return;
                }
            }
            if (!VivoColorTemperatureController.this.isGameMode()) {
                VSlog.d(VivoColorTemperatureController.TAG, "SystemClock.elapsedRealtime() = " + SystemClock.elapsedRealtime());
                if (SystemClock.elapsedRealtime() > 10800000) {
                    sendNotification();
                    return;
                }
                return;
            }
            VSlog.d(VivoColorTemperatureController.TAG, "Foregound is game, pend send notification!");
            this.mNotificationState = 2;
        }

        public void onStart() {
            if (VivoColorTemperatureController.this.mTwilightManager != null) {
                VivoColorTemperatureController.this.mTwilightManager.registerListener(this, VivoColorTemperatureController.this.mColorDisplayService.mHandler);
            }
            this.mNotificationStart = true;
            IntentFilter filter = new IntentFilter("vivo.night.display.action.notification.deleted");
            filter.addAction("vivo.night.display.action.notification.click");
            this.mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.display.color.colormanager.VivoColorTemperatureController.VivoNightDisplayNotification.1
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    if (intent == null || context == null) {
                        return;
                    }
                    VSlog.d(VivoColorTemperatureController.TAG, "onReceive: " + intent);
                    if (intent.getAction().equals("vivo.night.display.action.notification.deleted")) {
                        VivoColorTemperatureController.this.setNightDisplayNotificationEnable(false);
                        return;
                    }
                    if (intent.getAction().equals("vivo.night.display.action.notification.click")) {
                        VivoColorTemperatureController.this.setNightDisplayNotificationEnable(false);
                        Intent startActivityIntent = new Intent();
                        startActivityIntent.setPackage("com.android.settings");
                        startActivityIntent.setAction("android.settings.NIGHT_DISPLAY_SETTINGS");
                        startActivityIntent.putExtra("comefrom", "push");
                        context.startActivityAsUser(startActivityIntent, UserHandle.CURRENT);
                    }
                }
            };
            VivoColorTemperatureController.this.mContext.registerReceiver(this.mBroadcastReceiver, filter, 4);
            this.mNotificationCount = getNotificationCount();
            VSlog.d(VivoColorTemperatureController.TAG, "onStart: notification remaining count=" + this.mNotificationCount);
        }

        public void onStop() {
            if (this.mNotificationStart) {
                VSlog.d(VivoColorTemperatureController.TAG, "onStop");
                if (this.mBroadcastReceiver != null) {
                    VivoColorTemperatureController.this.mContext.unregisterReceiver(this.mBroadcastReceiver);
                    this.mBroadcastReceiver = null;
                }
                if (VivoColorTemperatureController.this.mTwilightManager != null) {
                    VivoColorTemperatureController.this.mTwilightManager.unregisterListener(this);
                }
                this.mNotificationStart = false;
            }
        }

        public void onTwilightStateChanged(TwilightState state) {
            VSlog.d(VivoColorTemperatureController.TAG, "onTwilightStateChanged: isNight=" + (state == null ? null : Boolean.valueOf(state.isNight())));
            updateNotification(state);
        }

        private PendingIntent pendingBroadcast(String action) {
            return PendingIntent.getBroadcastAsUser(VivoColorTemperatureController.this.mContext, 0, new Intent(action).setPackage(VivoColorTemperatureController.this.mContext.getPackageName()).setFlags(268435456), VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ, UserHandle.CURRENT);
        }

        private void sendNotification() {
            Bundle bundle = new Bundle();
            bundle.putInt("vivo.summaryIconRes", 50463921);
            bundle.putBoolean("custom_force_show_notification_on_keyguard", true);
            Notification.Builder builder = new Notification.Builder(VivoColorTemperatureController.this.mContext, CHANNEL_ID).setSmallIcon(50463920).setContentText(this.mResources.getString(51250278)).setStyle(new Notification.BigTextStyle()).setAutoCancel(true).setDeleteIntent(pendingBroadcast("vivo.night.display.action.notification.deleted")).setContentIntent(pendingBroadcast("vivo.night.display.action.notification.click")).setExtras(bundle).setVisibility(1);
            if (("vos".equals(LcmContext.mOsName) && this.mResources.getConfiguration().locale.getCountry().equals("CN")) || LcmContext.mRomVersion >= 12.0f) {
                bundle.putString("android.substName", this.mResources.getString(51250280));
            } else {
                bundle.putString("android.substName", this.mResources.getString(51250279));
            }
            Notification notification = builder.build();
            this.mNotificationManager.notify(1, notification);
            this.mNotificationState = 1;
            this.mNotificationCount--;
            setNotificationCount(this.mNotificationCount);
            VSlog.d(VivoColorTemperatureController.TAG, "sendNotification: notification send count= " + (3 - this.mNotificationCount));
        }

        public void removeNotification() {
            if (this.mNotificationState == 1) {
                VSlog.d(VivoColorTemperatureController.TAG, "removeNotification");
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
            VSlog.d(VivoColorTemperatureController.TAG, "isNotificationEnable:" + (notificationCount > 0) + " notificationCount=" + notificationCount);
            return notificationCount > 0;
        }

        public void setNotificationCount(int count) {
            SystemProperties.set("persist.sys.notification.count", Integer.toString(count));
        }

        public int getNotificationCount() {
            return SystemProperties.getInt("persist.sys.notification.count", 3);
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

    public void setNightDisplayNotificationEnable(Boolean enable) {
        if (this.mVivoNightDisplayNotification == null || this.mNotificationEnable == enable.booleanValue()) {
            return;
        }
        this.mNotificationEnable = enable.booleanValue();
        VSlog.d(TAG, "setNightDisplayNotificationEnable: " + enable);
        if (enable.booleanValue()) {
            this.mVivoNightDisplayNotification.onStart();
            return;
        }
        this.mVivoNightDisplayNotification.setNotificationCount(0);
        this.mVivoNightDisplayNotification.removeNotification();
        this.mVivoNightDisplayNotification.onStop();
    }

    private class ColorTempHandler extends Handler {
        public ColorTempHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            VSlog.d(VivoColorTemperatureController.TAG, "ColorTempHandler handleMessage " + VivoColorTemperatureController.msgToString(msg.what));
            switch (msg.what) {
                case 16:
                    VivoColorTemperatureController.this.setNovaWhiteBalance(VivoColorTemperatureController.this.mMatrix[0], VivoColorTemperatureController.this.mMatrix[5], VivoColorTemperatureController.this.mMatrix[10]);
                    break;
                case 17:
                    VivoColorTemperatureController.this.getSBDCcorrColorMatrix2Sensor();
                    break;
                case 18:
                    VivoColorTemperatureController.this.setGpuFingerprintColorMatrix();
                    break;
                case 20:
                    if (VivoColorTemperatureController.this.mDtm != null && VivoColorTemperatureController.this.mDtm.isDisplayColorSupport(VivoColorModeController.VIVO_COLOR_MODE_FINGERPRINT)) {
                        VivoColorTemperatureController.this.mHadFingerprintMode = true;
                    }
                    VSlog.d(VivoColorTemperatureController.TAG, "mHadFingerprintMode " + VivoColorTemperatureController.this.mHadFingerprintMode);
                    VivoColorTemperatureController.this.mInitHadFpMode = true;
                    if (VivoColorTemperatureController.this.mHadFingerprintMode) {
                        VivoColorTemperatureController.this.setGpuFingerprintColorMatrix();
                        break;
                    }
                    break;
            }
        }
    }

    private class ColorHandler extends Handler {
        public ColorHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            VSlog.d(VivoColorTemperatureController.TAG, "ColorHandler handleMessage " + VivoColorTemperatureController.msgToString(msg.what));
            switch (msg.what) {
                case 80:
                    VivoColorTemperatureController.this.handleColorModeChange(msg);
                    break;
                case 81:
                    VivoColorTemperatureController.this.handleFingerStateChange(msg);
                    break;
                case 82:
                    VivoColorTemperatureController.this.handleEyeProPreviewChange(msg);
                    break;
                case 83:
                    VivoColorTemperatureController.this.handleColorTempCoordinateChange(msg);
                    break;
                case 84:
                    VivoColorTemperatureController.this.handleDemoTempChange(msg);
                    break;
                case 85:
                    VivoColorTemperatureController.this.handleVicoSleepTempChange(msg);
                    break;
                case 86:
                    if (VivoColorTemperatureController.this.updateNightDisplayColorMatirx() == 1) {
                        VivoColorTemperatureController.this.applyNightDisplayColorMatrix(false);
                        break;
                    }
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleColorModeChange(Message msg) throws JSONException {
        if (msg.obj != null) {
            int mode = ((Integer) msg.obj).intValue();
            VSlog.d(TAG, "handleColorModeChange mode = " + mode);
            if (mode <= 3) {
                this.mSettingsColorMode = mode;
            }
            if (mode <= 3 || mode == 509) {
                this.mColorMode = mode;
                if (LcmFeature.mSupportVicoSleepColorTemp && isVicoSleepTempEffect()) {
                    updateVicoSleepTemp(true);
                }
                if (updateNightDisplayColorMatirx() == 1) {
                    applyNightDisplayColorMatrix(true);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleFingerStateChange(Message msg) {
        if (msg.obj != null) {
            boolean fpstate = ((Boolean) msg.obj).booleanValue();
            VSlog.d(TAG, "handleFingerStateChange fpstate = " + fpstate);
            this.mFingerprintStateOn = fpstate;
            if (!fpstate) {
                updateInversionColor();
            }
            if (this.mVivoDispColor != null && !isVicoSleepTempEnabledEffectSetting() && !isActivatedSetting() && this.mColorTemperatureType == 2 && this.mCircleColorTemperatureType == 2) {
                boolean enable = this.mColorTempEnable;
                if (this.mCTcoordinateX == 0.0f && this.mCTcoordinateY == 0.0f) {
                    enable = false;
                }
                this.mVivoDispColor.setColorTemperatureCoordinate(!fpstate && enable, false, this.mCTcoordinateX, this.mCTcoordinateY, this.mSettingsColorMode);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleEyeProPreviewChange(Message msg) {
        int temperature = msg.arg1;
        boolean previewing = msg.arg2 == 1;
        if (previewing) {
            setNightDisplayNotificationEnable(false);
            this.mColorEyePro = temperature;
            updateColorTemperatureState(1, true);
            if (updateNightDisplayColorMatirx() == 1) {
                applyNightDisplayColorMatrix(true);
            }
            synchronized (this.mEyeProPreviewLock) {
                this.mEyeProPreviewLock.notifyAll();
            }
            return;
        }
        updateColorTemperatureState(1, false);
        if (updateNightDisplayColorMatirx() == 1) {
            applyNightDisplayColorMatrix(false);
        }
        setEyeProtectionSetting(temperature);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleColorTempCoordinateChange(Message msg) {
        Boolean enable;
        Bundle data = msg.getData();
        float[] coordinate = data.getFloatArray(COORDINATE_DATA_KEY);
        float x = coordinate[0];
        float y = coordinate[1];
        if ((Math.abs(x - this.mCTcoordinateX) > 1.0E-4d || Math.abs(y - this.mCTcoordinateY) > 1.0E-4d) && this.mColorTemperatureType == 2) {
            this.mCTcoordinateX = x;
            this.mCTcoordinateY = y;
            if (this.mVivoDispColor != null && !isActivatedSetting()) {
                if (this.mCircleColorTemperatureType == 1) {
                    if (updateNightDisplayColorMatirx() == 1) {
                        applyNightDisplayColorMatrix(true);
                    }
                } else if (this.mCircleColorTemperatureType == 2) {
                    if (this.mCTcoordinateX == 0.0f && this.mCTcoordinateY == 0.0f) {
                        enable = false;
                    } else {
                        enable = true;
                    }
                    this.mVivoDispColor.setColorTemperatureCoordinate(enable.booleanValue(), false, x, y, this.mSettingsColorMode);
                }
            }
            setColorTemperatureCoordinateSetting(x, y);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDemoTempChange(Message msg) {
        if (isDemoTemp()) {
            if (isVicoSleepTempEnabled()) {
                setVicoSleepTempEnabled(false);
            }
            if (isActivatedSetting()) {
                setActivated(false);
            }
            if (getEyeProtectionSetting() != 127) {
                this.mColorEyePro = 127;
                setEyeProtectionSetting(127);
            }
            if (!isActivatedSetting() && !isVicoSleepTempEffect()) {
                String colorModeString = this.mColorFactor.getColorModeString(this.mSettingsColorMode);
                double[] demoCirclePoint = {0.0d, 0.0d};
                if (this.mColorFactor.mDemoCirclePointMap.containsKey(colorModeString)) {
                    demoCirclePoint = (double[]) this.mColorFactor.mDemoCirclePointMap.get(colorModeString);
                }
                setColorTemperatureCoordinate((float) demoCirclePoint[0], (float) demoCirclePoint[1]);
                if (getColorTemperatureSetting() != 127) {
                    this.mColorTemp = 127;
                    setColorTemperatureSetting(127);
                    if (updateNightDisplayColorMatirx() == 1) {
                        applyNightDisplayColorMatrix(false);
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleVicoSleepTempChange(Message msg) throws JSONException {
        if (msg.obj != null) {
            boolean immediate = ((Boolean) msg.obj).booleanValue();
            updateVicoSleepTemp(immediate);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String msgToString(int msg) {
        switch (msg) {
            case 16:
                return "MSG_SET_NOVA_WHITEBALANC";
            case 17:
                return "MSG_SBDMATRIX_TO_SENSOR";
            case 18:
                return "MSG_SET_GPU_MATRIX";
            case 20:
                return "MSG_INIT_HADFP_MODE";
            case 80:
                return "MSG_COLORMODE_CHANGE";
            case 81:
                return "MSG_FINGERSTATE_CHANGE";
            case 82:
                return "MSG_EYEPROTECTION_PREVIEW_CHANGE";
            case 83:
                return "MSG_COLORTEMP_COORDINATE_CHANGE";
            case 84:
                return "MSG_DEMO_TEMP_CHANGE";
            case 85:
                return "MSG_VICOSLEEP_TEMP_CHANGE";
            case 86:
                return "MSG_UPDATE_COLORTEMP";
            default:
                return "unknow";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applySBDTint(boolean animate, final int enable, int strength) throws RemoteException {
        if (this.mAnimator != null) {
            this.mAnimator.cancel();
        }
        if (this.mVivoDispColor == null) {
            return;
        }
        float[] tint_to = new float[1];
        float[] from = {this.mVivoDispColor.getSBDStrength()};
        if (enable != 0) {
            tint_to[0] = strength;
        } else {
            tint_to[0] = 0.0f;
        }
        if (strength < 0 || strength > 255) {
            VSlog.e(TAG, "tint_to strength is error");
            return;
        }
        final float[] to = (float[]) tint_to.clone();
        if (to != null) {
            VSlog.d(TAG, "applySBDTint from[0]=" + from[0] + " to[0]=" + to[0] + " animate=" + animate);
        }
        if (!animate) {
            this.mVivoDispColor.setSBDEnableStepStrength(enable, 1, Math.round(to[0]));
            return;
        }
        this.mAnimator = VivoLcmUtils.ColorDisplayValueAnimator.ofMatrix(this.mEvaluator, from, to);
        this.mAnimator.setDuration(LcmFeature.SBD_TRANSTION_TIME);
        this.mAnimator.setInterpolator(AnimationUtils.loadInterpolator(this.mContext, R.interpolator.linear));
        this.mAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { // from class: com.android.server.display.color.colormanager.VivoColorTemperatureController$$ExternalSyntheticLambda0
            @Override // android.animation.ValueAnimator.AnimatorUpdateListener
            public final void onAnimationUpdate(ValueAnimator valueAnimator) throws RemoteException {
                this.f$0.lambda$applySBDTint$0(valueAnimator);
            }
        });
        this.mAnimator.addListener(new AnimatorListenerAdapter() { // from class: com.android.server.display.color.colormanager.VivoColorTemperatureController.4
            private boolean mIsCancelled;

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationStart(Animator animation) throws RemoteException {
                if (enable == 1) {
                    VivoColorTemperatureController.this.mVivoDispColor.setSBDEnableStepStrength(1, 1, 0);
                }
            }

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationCancel(Animator animator) {
                this.mIsCancelled = true;
            }

            @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
            public void onAnimationEnd(Animator animator) throws RemoteException {
                if (!this.mIsCancelled) {
                    VivoColorTemperatureController.this.mVivoDispColor.setSBDEnableStepStrength(-1, 1, Math.round(to[0]));
                    if (enable == 0) {
                        VivoColorTemperatureController.this.mVivoDispColor.setSBDEnableStepStrength(0, 1, 0);
                    } else {
                        VivoColorTemperatureController.this.mVivoDispColor.setSBDEnableStepStrength(-1, 120, Math.round(to[0]));
                    }
                }
                VivoColorTemperatureController.this.mAnimator = null;
            }
        });
        this.mAnimator.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applySBDTint$0(ValueAnimator animator) throws RemoteException {
        float[] value = (float[]) animator.getAnimatedValue();
        this.mVivoDispColor.setSBDEnableStepStrength(-1, 1, Math.round(value[0]));
        ((VivoLcmUtils.ColorDisplayValueAnimator) animator).updateMinMaxComponents();
    }
}
