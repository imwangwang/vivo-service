package com.android.server.display.brightness;

import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.hardware.SensorEvent;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.PowerManager;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.provider.Settings;
import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.callback.IBrightnessPercentCallback;
import com.android.server.display.common.callback.ILightSensorCallback;
import com.android.server.display.common.callback.ILowPowerCallback;
import com.android.server.display.common.callback.IPowerStateCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.display.common.utils.VivoLowPower;
import com.android.server.display.common.utils.VivoPowerState;
import com.android.server.display.common.utils.VivoTemperature;
import com.android.server.display.common.utils.apptype.AppTypeCallback;
import com.android.server.display.common.utils.apptype.AppTypeInfo;
import com.android.server.display.common.utils.apptype.AppTypeManager;
import com.android.server.wm.VivoDragStateImpl;
import com.vivo.services.rms.ProcessList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import org.json.JSONException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBrightnessPolicyService implements PackageActivityListener, ILightSensorCallback, IPowerStateCallback, IBrightnessCallback, ILowPowerCallback {
    private static final int BRIGHTNESS_INDOOR_LUX_THRESHOLD = 1000;
    private static final float BRIGHTNESS_LIMIT_PERCENT_MAX = 100.0f;
    private static final float BRIGHTNESS_LIMIT_PERCENT_MIN = 0.0f;
    private static final String BRIGHTNESS_MAX_FROM_USER = "vivo_brightness_max_from_user";
    private static final String BRIGHTNESS_POLICY_DISABLE = "vivo_lcm_brightness_policy_disable";
    private static final String BRIGHTNESS_POLICY_TARGETPERCENT_DATA = "brightness_for_test";
    private static final String DC_PULSE_SETTING_KEY = "vivo_dc_18_pulse_state";
    private static final int DEVICE_STATE_FOLDED = 0;
    private static final int DEVICE_STATE_UNFOLDED = 1;
    private static final int HIGH_POWER_BATTERY_LEVEL = 80;
    private static final int LOW_POWER_BATTERY_LEVEL = 20;
    private static final int MSG_BRIGHTNESS_ACTIVITY_CHANGE = 2;
    private static final int MSG_BRIGHTNESS_APP_CHANGE = 3;
    private static final int MSG_BRIGHTNESS_CONTROL_MODE_CHANGE = 6;
    private static final int MSG_BRIGHTNESS_DISABLE_SET_PERCENT = 16;
    private static final int MSG_BRIGHTNESS_GET_TARGET_PERCENT = 10;
    private static final int MSG_BRIGHTNESS_HBM_STATUS_CHANGE = 9;
    private static final int MSG_BRIGHTNESS_INIT = 0;
    private static final int MSG_BRIGHTNESS_MAX_NIT_CHANGE = 5;
    private static final int MSG_BRIGHTNESS_PHONE_BRIGHTNESS_CHANGE = 1;
    private static final int MSG_BRIGHTNESS_POLICY_ACTUAL_NIT_CHANGED = 14;
    private static final int MSG_BRIGHTNESS_POLICY_DISABLE_STATUS = 13;
    private static final int MSG_BRIGHTNESS_POWER_CHANGE = 8;
    private static final int MSG_BRIGHTNESS_SCREEN_LOCK = 4;
    private static final int MSG_BRIGHTNESS_UPDATE_AOD_STYLE_ID = 15;
    private static final int MSG_BRIGHTNESS_UPDATE_LIMIT_PERCENT = 7;
    private static final int MSG_BRIGHTNESS_UPDATE_TARGET_PERCENT = 12;
    private static final int MSG_DELAY_TIME = 12000;
    private static final int OLED_430_NIT_TYPE = 430;
    private static final int OLED_500_NIT_TYPE = 500;
    private static final int OLED_600_NIT_TYPE = 600;
    private static final int OLED_800_NIT_TYPE = 800;
    private static final String SCREEN_OFF_REMIND_STYLE = "screen_off_remind_style";
    private static final int TABLET_TEMPERATURE_THRESHOLD = 43;
    static final String TAG = "VivoBrightnessPolicyService";
    private static final String USE_SPECIAL_MAX_NIT_STATE = "use_special_max_nit_state";
    private static final String VIVO_DARK_COLOR = "vivo_nightmode_used";
    private static final String VIVO_DARK_COLOR_FOR_VOS = "vos_nightmode_state";
    private ApplicationPackageObserver mAppObserver;
    private AppTypeManager mAppTypeManager;
    private IdentityHashMap<IBinder, IBrightnessPercentCallback> mBrightnessPercentCallbacks;
    private HandlerThread mBrightnessPolicyThread;
    private float mBrightnessScreenSettingDefault;
    private final Context mContext;
    private LcmSensorManager mLcmSensorManager;
    private VivoTemperature mTemperatureObserver;
    private VivoLowPower mVivoLowPower;
    private static volatile VivoBrightnessPolicyService mBrightnessPolicyService = null;
    private static VivoBrightnessPolicyConfig mBrightnessPolicyConfig = null;
    private static boolean mBrightnessPolicyServiceEnableStatus = false;
    private static final int mPanelMaxNit = LcmProperty.getInt(LcmProperty.PANEL_MAX_NIT);
    private static int mBrightnessMaxNit = mPanelMaxNit;
    private static int mBrightnessPolicyLevel = 0;
    private static String mBrightnessControlMode = "automatic";
    private static volatile int mBrightnesEnvLux = 0;
    private static volatile int mBrightnessPhoneNit = 0;
    private static int mBrightnessCurrentBr255 = 0;
    private static int mBrightnessPolicyCoeffIntervalIndex = 0;
    private static int mBrightnessPolicyCoeffArrayIndex = 0;
    private static String mBrightnessCurrentActivity = "unknown";
    private static String mBrightnessCurrentPackage = "unknown";
    private static int mBrightnessTargetPercent = 0;
    private static volatile int mBrightnessLimitPercent = 0;
    private static boolean mBrightnessFactoryMode = LcmProperty.getBoolean(LcmProperty.FACTORY_MODE);
    private static String mPanelType = LcmProperty.getString(LcmProperty.PANEL_TYPE).toLowerCase();
    private static String[] inputAppInfoList = {"unknown", "-1", "-1", "-1"};
    private static boolean mUsePolicyV2 = false;
    private static int mOledHighBrightnessStartPoint = VivoDragStateImpl.VIEW_DURATION;
    private static int mActualPanelMaxNit = 500;
    private static float mBrightnessCurrentFloat = 0.0f;
    private static boolean mPowerStatus = false;
    private static boolean mHbmStatus = false;
    private static int mMaxBacklightLevel = 2047;
    private static final boolean mIsVos = "vos".equals(LcmContext.mOsName);
    private static boolean mDarkColorModeState = false;
    private static int mBrightnessMinNit = 0;
    private static int mCurrentTemperature = 0;
    private static boolean mIsFolded = false;
    private static boolean mBrightnessPolicyDisableStatus = false;
    private static float mCurrentLimitPercent = 0.0f;
    private static String mIsHighTemperature = "false";
    private static int mBrightnessStartPoint = -1;
    private static int ACTUAL_BRIGHTNESS_NIT_SKIP_POLICY = 5;
    private static volatile int mBrightnessActualPhoneNit = ACTUAL_BRIGHTNESS_NIT_SKIP_POLICY + 1;
    private static boolean mDcPulseState = false;
    private static int mMaxContrlModeLevel = -1;
    private static boolean mUseNoteScreenBrightness = false;
    private static ArrayList<BrightnessPolicyListener> mBrightnessPolicylistener = new ArrayList<>();
    private static int mBrightnessMaxNitTemperaturePolicy = mPanelMaxNit;
    private static boolean mAdjustedAtLowBrightness = false;
    private static boolean mDisableSetPercent = false;
    private static boolean mIsLowPower = false;
    private static boolean mUseSpecialMaxNit = false;
    private static boolean mIsBrightnessMaxFromUser = false;
    private static final boolean mFoldLimit = LcmFeature.mFoldLimit;
    private BrightnessPolicyHandler mBrightnessPolicyHandler = null;
    private ContentObserver mContentObserver = null;
    private int mBrightnessCurrentUser = ProcessList.INVALID_ADJ;
    private final int DISPLAY_NUM = 2;
    private final Map<Integer, String> mAppUidNamelMap = new HashMap();
    private int[] READY_TO_HBM_STATE_THRESHOLD = new int[2];
    private int TYPE_ACTIVITY = VivoBrightnessPolicyConfig.BRIGHTNESS_POLICY_TYPE_NAME_ACTIVITY;
    private int TYPE_APP = VivoBrightnessPolicyConfig.BRIGHTNESS_POLICY_TYPE_NAME_APP;
    private String BRIGHTNESS_CONTROL_MODE_AUTOMIC = "automatic";
    private String BRIGHTNESS_CONTROL_MODE_MANUAL = "manual";
    private String BRIGHTNESS_POLICY_DATA_FOR_SENSOR = "brightness_for_pem";
    private String BRIGHTNESS_POLICY_GLOBAL_DATA_RATE_FOR_SENSOR = "pem_brightness_rate";
    private String mForegroundAppActivityObserver = "unknown";
    private String TEMPERATURE_POLICY_RULE_SCALE = "true";
    private IBinder[] mDisplayTokenArray = new IBinder[2];
    private int mDisplayId = 0;
    private boolean mSplitModeState = false;
    private final Object mBrightnessPercentCallbackLock = new Object();
    private final int MAX_NIT_LOWER_BOUND = 150;
    private AppTypeCallback mAppTypeCallback = new AppTypeCallback() { // from class: com.android.server.display.brightness.VivoBrightnessPolicyService.2
        @Override // com.android.server.display.common.utils.apptype.AppTypeCallback
        public void notifyAppType(int uid, AppTypeInfo info) {
            int infoPropertySize = info.subType.length + 3;
            int policyLevel = -1;
            String[] appInfoList = new String[infoPropertySize];
            appInfoList[0] = (String) VivoBrightnessPolicyService.this.mAppUidNamelMap.get(Integer.valueOf(uid));
            if (!VivoBrightnessPolicyService.mBrightnessCurrentPackage.equals(appInfoList[0])) {
                appInfoList[0] = VivoBrightnessPolicyService.mBrightnessCurrentPackage;
                VSlog.d(VivoBrightnessPolicyService.TAG, "App name from pem: " + ((String) VivoBrightnessPolicyService.this.mAppUidNamelMap.get(Integer.valueOf(uid))) + ", but current package: " + VivoBrightnessPolicyService.mBrightnessCurrentPackage + ", so use current package: " + VivoBrightnessPolicyService.mBrightnessCurrentPackage);
            }
            for (int i = 1; i < infoPropertySize - 2; i++) {
                appInfoList[i] = String.valueOf(info.subType[i - 1]);
            }
            appInfoList[infoPropertySize - 2] = String.valueOf(info.type);
            appInfoList[infoPropertySize - 1] = String.valueOf(info.superType);
            for (int i2 = 0; i2 < infoPropertySize; i2++) {
                policyLevel = VivoBrightnessPolicyService.mBrightnessPolicyConfig.getSingleAppInfoPolicyLevel(appInfoList[i2]);
                if (policyLevel >= 0) {
                    break;
                }
            }
            int policyLevel2 = policyLevel < 0 ? VivoBrightnessPolicyService.mBrightnessPolicyConfig.getSingleAppInfoPolicyLevel("others") : policyLevel;
            VSlog.d(VivoBrightnessPolicyService.TAG, "App name info " + Arrays.toString(appInfoList) + "(policy level " + policyLevel2 + ", brightness " + VivoBrightnessPolicyService.mBrightnessPhoneNit + " nit, current target percent " + (VivoBrightnessPolicyService.mBrightnessTargetPercent / VivoBrightnessPolicyService.BRIGHTNESS_LIMIT_PERCENT_MAX) + "%).");
            VivoBrightnessPolicyService.this.updatePolicyLevel(policyLevel2);
            VivoBrightnessPolicyService.inputAppInfoList = appInfoList;
            VivoBrightnessPolicyService.this.updateMaxNit();
        }
    };

    public interface BrightnessPolicyListener {
        void onBrightnessPolicyMaxNitChanged(int i, IBinder iBinder, int i2);
    }

    private VivoBrightnessPolicyService(Context context) {
        this.mBrightnessScreenSettingDefault = 0.39763778f;
        this.mAppObserver = null;
        this.mAppTypeManager = null;
        this.mLcmSensorManager = null;
        this.mTemperatureObserver = null;
        this.mVivoLowPower = null;
        VSlog.i(TAG, "Init starts");
        this.mContext = context;
        this.mBrightnessPercentCallbacks = new IdentityHashMap<>();
        if (!LcmFeature.mSupportBrightnessPolicy || mBrightnessFactoryMode) {
            VSlog.i(TAG, "Brightness policy feature status: " + LcmFeature.mSupportBrightnessPolicy + ", factory mode " + mBrightnessFactoryMode);
            return;
        }
        startBrightnessPolicyThread();
        initExpandState();
        mBrightnessPolicyConfig = VivoBrightnessPolicyConfig.getInstance();
        if (!mBrightnessPolicyConfig.getPolicyEnableStatus()) {
            VSlog.e(TAG, "Brightness policy configure file init failed.");
            return;
        }
        mUsePolicyV2 = mBrightnessPolicyConfig.getBrightnessPolicyV2Flag();
        if ((mUsePolicyV2 && (mPanelMaxNit == 500 || mPanelMaxNit == 600)) || mPanelMaxNit == 800) {
            mOledHighBrightnessStartPoint = 400;
        }
        mActualPanelMaxNit = getBrightnessNit(1.0f);
        VSlog.d(TAG, "Using policy V2 flag " + mUsePolicyV2 + ", actual panel max nit " + mActualPanelMaxNit);
        getBrightStateThresholdLux();
        this.mLcmSensorManager = LcmSensorManager.getInstance(this.mContext);
        if (this.mLcmSensorManager == null) {
            VSlog.e(TAG, "mLcmSensorManager is null");
            return;
        }
        VivoPowerState.getInstance(context);
        VivoPowerState.registerPowerListener(this);
        this.mTemperatureObserver = VivoTemperature.getInstance(context);
        this.mAppTypeManager = AppTypeManager.getInstance(context, this.mBrightnessPolicyThread.getLooper(), this.mAppTypeCallback);
        mBrightnessControlMode = brightnessAutoMode() ? "automatic" : "manual";
        PowerManager pm = (PowerManager) context.getSystemService("power");
        if (pm != null) {
            this.mBrightnessScreenSettingDefault = pm.getBrightnessConstraint(2);
            VSlog.d(TAG, "mScreenBrightnessSettingDefault=" + this.mBrightnessScreenSettingDefault);
        }
        getBrightnessEventObserver();
        this.mAppObserver = ApplicationPackageObserver.getInstance(context);
        this.mAppObserver.registerListener(this);
        mPanelType = !mPanelType.startsWith("tft") ? "oled" : "lcd";
        mMaxBacklightLevel = LcmSensorManager.algo2Lcm(1.0f);
        mBrightnessPolicyServiceEnableStatus = true;
        setPanelNameMaxNit();
        mBrightnessMaxNitTemperaturePolicy = mActualPanelMaxNit;
        onAodScreenOffRemindStyleChanged();
        onDisableStatusChanged();
        onPowerOn();
        onScreenBrightnessChanged();
        onDarkColorModeChanged();
        onDcPulseChanged();
        if (LcmFeature.mSupportBrUnifiedMapping) {
            VivoBrightness.registerBrightnessListener(this);
        }
        mMaxContrlModeLevel = mBrightnessPolicyConfig.getMaxControlModeLevel();
        if (mFoldLimit) {
            getSpecialMaxNitState();
            this.mVivoLowPower = VivoLowPower.getInstance(this.mContext);
            VivoLowPower.registerLowPowerListener(this);
            this.mVivoLowPower.registBatteryRecevier();
        }
        VSlog.i(TAG, "Init ends, max control mode level " + mMaxContrlModeLevel);
    }

    private void setPanelNameMaxNit() {
        if (mBrightnessPolicyConfig.getPanelNameMaxNit() == -1) {
            return;
        }
        SystemProperties.set(LcmProperty.PANEL_MAX_NIT, Integer.toString(mBrightnessPolicyConfig.getPanelNameMaxNit()));
    }

    private void getBrightStateThresholdLux() {
        this.READY_TO_HBM_STATE_THRESHOLD[0] = mBrightnessPolicyConfig.getDisplayThresholdLux(0);
        this.READY_TO_HBM_STATE_THRESHOLD[1] = mBrightnessPolicyConfig.getDisplayThresholdLux(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDisableStatusChange(Message msg) throws JSONException {
        boolean brightnessPolicyDisableStatus = ((Boolean) msg.obj).booleanValue();
        mBrightnessPolicyDisableStatus = brightnessPolicyDisableStatus;
        if (mBrightnessPolicyDisableStatus) {
            handleBrightnessEvent(msg, 0);
        } else {
            int targetPercent = getBrightnessPercent();
            handleBrightnessEvent(msg, targetPercent);
        }
    }

    private void proessDisableStatusChange(Boolean brightnessPolicyDisableStatus) {
        processMsg("proessBrightnessPolicySwitch", 13, brightnessPolicyDisableStatus);
    }

    private void processBrightnessFloat(float brightnessFloat) {
        int brightnessLcm = LcmSensorManager.algo2Lcm(brightnessFloat);
        int brightnessNit = LcmSensorManager.lcm2nit(brightnessLcm);
        int br255 = LcmSensorManager.algoMap255(brightnessFloat);
        if (mBrightnessPhoneNit != brightnessNit) {
            mBrightnessCurrentBr255 = br255;
            mBrightnessCurrentFloat = brightnessFloat;
            updatePhoneBrightness(brightnessNit);
        }
    }

    private void initExpandState() {
        DeviceStateManager dm;
        if (LcmContext.mIsFlip || LcmContext.mIsFoldable) {
            VSlog.d(TAG, "mIsFlip " + LcmContext.mIsFlip);
            if (this.mContext != null && (dm = (DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class)) != null) {
                dm.registerCallback(new HandlerExecutor(this.mBrightnessPolicyHandler), new ExpandStateCallback());
            }
        }
    }

    private final class ExpandStateCallback implements DeviceStateManager.DeviceStateCallback {
        private ExpandStateCallback() {
        }

        public void onDeviceStateChanged(DeviceState state) {
        }

        public void onFoldStatusChanged(int state) {
            if (1 == state) {
                VivoBrightnessPolicyService.mIsFolded = false;
                VivoBrightnessPolicyService.this.mDisplayId = 0;
            } else if (state == 0) {
                VivoBrightnessPolicyService.mIsFolded = true;
                VivoBrightnessPolicyService.this.mDisplayId = 1;
            }
            VSlog.d(VivoBrightnessPolicyService.TAG, "onFoldStatusChanged " + state + ", active display " + VivoBrightnessPolicyService.this.mDisplayId);
        }
    }

    private void getBrightnessEventObserver() {
        VSlog.d(TAG, "Get observer for brightness mode event.");
        ContentResolver cr = this.mContext.getContentResolver();
        this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.brightness.VivoBrightnessPolicyService.1
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:34:0x006d  */
            @Override // android.database.ContentObserver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onChange(boolean r3, android.net.Uri r4) {
                /*
                    r2 = this;
                    super.onChange(r3, r4)
                    if (r4 != 0) goto L7
                    r0 = 0
                    goto Lb
                L7:
                    java.lang.String r0 = r4.getLastPathSegment()
                Lb:
                    if (r0 == 0) goto La2
                    int r1 = r0.hashCode()
                    switch(r1) {
                        case -693072130: goto L62;
                        case -613628659: goto L57;
                        case -544061718: goto L4c;
                        case -245918400: goto L41;
                        case -208332230: goto L36;
                        case -16943007: goto L2b;
                        case 811641768: goto L20;
                        case 1888121780: goto L15;
                        default: goto L14;
                    }
                L14:
                    goto L6d
                L15:
                    java.lang.String r1 = "vivo_nightmode_used"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 3
                    goto L6e
                L20:
                    java.lang.String r1 = "vos_nightmode_state"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 2
                    goto L6e
                L2b:
                    java.lang.String r1 = "screen_brightness_float"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 1
                    goto L6e
                L36:
                    java.lang.String r1 = "screen_off_remind_style"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 6
                    goto L6e
                L41:
                    java.lang.String r1 = "vivo_dc_18_pulse_state"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 5
                    goto L6e
                L4c:
                    java.lang.String r1 = "vivo_brightness_max_from_user"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 7
                    goto L6e
                L57:
                    java.lang.String r1 = "vivo_lcm_brightness_policy_disable"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 4
                    goto L6e
                L62:
                    java.lang.String r1 = "screen_brightness_mode"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 0
                    goto L6e
                L6d:
                    r1 = -1
                L6e:
                    switch(r1) {
                        case 0: goto L9c;
                        case 1: goto L90;
                        case 2: goto L8a;
                        case 3: goto L8a;
                        case 4: goto L84;
                        case 5: goto L7e;
                        case 6: goto L78;
                        case 7: goto L72;
                        default: goto L71;
                    }
                L71:
                    goto La2
                L72:
                    com.android.server.display.brightness.VivoBrightnessPolicyService r1 = com.android.server.display.brightness.VivoBrightnessPolicyService.this
                    com.android.server.display.brightness.VivoBrightnessPolicyService.m762$$Nest$monBrightnessMaxFromUserChanged(r1)
                    goto La2
                L78:
                    com.android.server.display.brightness.VivoBrightnessPolicyService r1 = com.android.server.display.brightness.VivoBrightnessPolicyService.this
                    com.android.server.display.brightness.VivoBrightnessPolicyService.m761$$Nest$monAodScreenOffRemindStyleChanged(r1)
                    goto La2
                L7e:
                    com.android.server.display.brightness.VivoBrightnessPolicyService r1 = com.android.server.display.brightness.VivoBrightnessPolicyService.this
                    com.android.server.display.brightness.VivoBrightnessPolicyService.m765$$Nest$monDcPulseChanged(r1)
                    goto La2
                L84:
                    com.android.server.display.brightness.VivoBrightnessPolicyService r1 = com.android.server.display.brightness.VivoBrightnessPolicyService.this
                    com.android.server.display.brightness.VivoBrightnessPolicyService.m766$$Nest$monDisableStatusChanged(r1)
                    goto La2
                L8a:
                    com.android.server.display.brightness.VivoBrightnessPolicyService r1 = com.android.server.display.brightness.VivoBrightnessPolicyService.this
                    com.android.server.display.brightness.VivoBrightnessPolicyService.m764$$Nest$monDarkColorModeChanged(r1)
                    goto La2
                L90:
                    boolean r1 = com.android.server.display.brightness.VivoBrightnessPolicyService.m776$$Nest$sfgetmUseNoteScreenBrightness()
                    if (r1 != 0) goto La2
                    com.android.server.display.brightness.VivoBrightnessPolicyService r1 = com.android.server.display.brightness.VivoBrightnessPolicyService.this
                    com.android.server.display.brightness.VivoBrightnessPolicyService.m767$$Nest$monScreenBrightnessChanged(r1)
                    goto La2
                L9c:
                    com.android.server.display.brightness.VivoBrightnessPolicyService r1 = com.android.server.display.brightness.VivoBrightnessPolicyService.this
                    com.android.server.display.brightness.VivoBrightnessPolicyService.m763$$Nest$monBrightnessModeChanged(r1)
                La2:
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.brightness.VivoBrightnessPolicyService.AnonymousClass1.onChange(boolean, android.net.Uri):void");
            }
        };
        if (this.mContentObserver != null) {
            cr.registerContentObserver(Settings.System.getUriFor("screen_brightness_mode"), false, this.mContentObserver, -1);
            cr.registerContentObserver(Settings.System.getUriFor("screen_brightness_float"), false, this.mContentObserver, -1);
            if (mIsVos) {
                cr.registerContentObserver(Settings.System.getUriFor("vos_nightmode_state"), false, this.mContentObserver, -2);
            } else {
                cr.registerContentObserver(Settings.System.getUriFor("vivo_nightmode_used"), false, this.mContentObserver, -2);
            }
            cr.registerContentObserver(Settings.System.getUriFor(BRIGHTNESS_POLICY_DISABLE), false, this.mContentObserver, -1);
            if (LcmFeature.mSupportDcPulseSetting) {
                cr.registerContentObserver(Settings.Secure.getUriFor("vivo_dc_18_pulse_state"), false, this.mContentObserver, -2);
            }
            if (LcmFeature.mSupportSetAodRemindStyle) {
                cr.registerContentObserver(Settings.System.getUriFor(SCREEN_OFF_REMIND_STYLE), false, this.mContentObserver, -1);
            }
            if (mFoldLimit) {
                cr.registerContentObserver(Settings.Secure.getUriFor(BRIGHTNESS_MAX_FROM_USER), false, this.mContentObserver, -1);
            }
        }
    }

    private boolean isDarkColorEnabled() {
        return mIsVos ? Settings.System.getIntForUser(this.mContext.getContentResolver(), "vos_nightmode_state", 0, -2) == 1 : Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_nightmode_used", 0, -2) == 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDarkColorModeChanged() {
        mDarkColorModeState = isDarkColorEnabled();
        VSlog.d(TAG, "Dark color mode state " + mDarkColorModeState);
        updateMaxNit();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDcPulseChanged() {
        if (this.mBrightnessCurrentUser == -10000) {
            this.mBrightnessCurrentUser = -2;
        }
        mDcPulseState = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "vivo_dc_18_pulse_state", 0, this.mBrightnessCurrentUser) == 1;
        updateMaxNit();
    }

    public static synchronized VivoBrightnessPolicyService getInstance(Context context) {
        if (mBrightnessPolicyService == null) {
            synchronized (VivoBrightnessPolicyService.class) {
                if (mBrightnessPolicyService == null) {
                    mBrightnessPolicyService = new VivoBrightnessPolicyService(context);
                }
            }
        }
        return mBrightnessPolicyService;
    }

    public static synchronized VivoBrightnessPolicyService getExistInstance() {
        return mBrightnessPolicyService;
    }

    private boolean skipLimitPercent() {
        if ((LcmContext.mIsTablet && mHbmStatus) || mBrightnessPolicyDisableStatus) {
            mCurrentTemperature = this.mTemperatureObserver != null ? this.mTemperatureObserver.getCurrentTemperature() : 0;
            VSlog.d(TAG, "Tablet temperature " + mCurrentTemperature);
            if (mCurrentTemperature < 43) {
                return true;
            }
        }
        return false;
    }

    public boolean setBrightnessPolicyLimitPercentV2(float limitPercent, String rules) {
        VSlog.i(TAG, "Set limit percent V2 " + limitPercent + "%, rules " + rules);
        mIsHighTemperature = "false";
        if (this.TEMPERATURE_POLICY_RULE_SCALE.equals(rules)) {
            mCurrentLimitPercent = limitPercent;
            mIsHighTemperature = rules;
            if (mBrightnesEnvLux >= 30000) {
                float adjustLimitPercent = (((1.33f * limitPercent) / BRIGHTNESS_LIMIT_PERCENT_MAX) - 0.33f) * BRIGHTNESS_LIMIT_PERCENT_MAX;
                VSlog.i(TAG, "lux " + mBrightnesEnvLux + ", adjust limit percent to " + adjustLimitPercent + "%.");
                return setBrightnessPolicyLimitPercent(adjustLimitPercent);
            }
        }
        return setBrightnessPolicyLimitPercent(limitPercent);
    }

    public boolean setBrightnessPolicyLimitPercent(float limitPercent) {
        if (!mBrightnessPolicyServiceEnableStatus) {
            VSlog.e(TAG, "Brightness policy service is disabled.");
            return false;
        }
        if (limitPercent < 0.0f || limitPercent > BRIGHTNESS_LIMIT_PERCENT_MAX) {
            VSlog.e(TAG, "Invalid parameter.");
            return false;
        }
        if (((int) (limitPercent * BRIGHTNESS_LIMIT_PERCENT_MAX)) == mBrightnessLimitPercent) {
            return true;
        }
        mBrightnessLimitPercent = (int) (BRIGHTNESS_LIMIT_PERCENT_MAX * limitPercent);
        mBrightnessMaxNitTemperaturePolicy = getTemperaturePolicyMaxNit();
        boolean maxNitChanged = getMaxNitValueChangedState();
        VSlog.i(TAG, "Set brightness policy limit percent to " + limitPercent + "%., max nit " + mBrightnessMaxNit);
        processMsg("UpdateBrightnessLimit", 7);
        if (maxNitChanged) {
            onMaxNitChanged(this.mDisplayId, mBrightnessMaxNit);
        }
        return true;
    }

    private int getBrightnessNit(float brightness) {
        int brightnessLcm = LcmSensorManager.algo2Lcm(brightness);
        return LcmSensorManager.lcm2nit(brightnessLcm);
    }

    private void clearBrightnessMsg(int msgType) {
        if (this.mBrightnessPolicyHandler != null) {
            this.mBrightnessPolicyHandler.removeMessages(msgType);
        }
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOn() {
        if (!mBrightnessPolicyServiceEnableStatus) {
            return;
        }
        VSlog.d(TAG, "PowerOn event, current package: " + mBrightnessCurrentPackage);
        processMsg("PowerOn", 8, (Object) true);
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOff() {
        if (!mBrightnessPolicyServiceEnableStatus) {
            return;
        }
        VSlog.d(TAG, "Screen lock event, current package: " + mBrightnessCurrentPackage);
        if (!"com.vivo.demovideo".equals(mBrightnessCurrentPackage) && !LcmFeature.mSupportBrUnifiedMapping) {
            resetState();
            processMsg("UpdateScreenLock", 4);
        }
        processMsg("PowerOff", 8, (Object) false);
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onScreenStatusChanged(Context context, Intent intent) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onScreenBrightnessChanged() {
        if (this.mBrightnessCurrentUser == -10000) {
            this.mBrightnessCurrentUser = -2;
        }
        float brightnessFloat = Settings.System.getFloatForUser(this.mContext.getContentResolver(), "screen_brightness_float", this.mBrightnessScreenSettingDefault, this.mBrightnessCurrentUser);
        processBrightnessFloat(brightnessFloat);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onBrightnessModeChanged() {
        String controlMode = brightnessAutoMode() ? "automatic" : "manual";
        updateControlMode(controlMode);
    }

    private boolean brightnessAutoMode() {
        if (this.mBrightnessCurrentUser == -10000) {
            this.mBrightnessCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), "screen_brightness_mode", 0, this.mBrightnessCurrentUser) != 0;
    }

    @Override // com.android.server.display.common.callback.ILightSensorCallback
    public void onLightSensorChanged(SensorEvent event) {
        int envLightLux = (int) event.values[0];
        updateEnvLux(envLightLux);
    }

    private boolean getBrightStateEnabled() {
        return mBrightnesEnvLux > this.READY_TO_HBM_STATE_THRESHOLD[this.mDisplayId] && mBrightnessPolicyConfig.getBrightStatePolicyEnabled(this.TYPE_ACTIVITY, mBrightnessCurrentActivity) && mBrightnessPolicyConfig.getBrightStatePolicyEnabled(this.TYPE_APP, mBrightnessCurrentPackage);
    }

    private void updateEnvLux(int envLightLux) {
        mBrightnesEnvLux = envLightLux;
        boolean hbmState = getBrightStateEnabled();
        processHbmStatusChange(Boolean.valueOf(hbmState));
        updateMaxNit();
        processLuxChange();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDisableStatusChanged() {
        if (this.mBrightnessCurrentUser == -10000) {
            this.mBrightnessCurrentUser = -2;
        }
        boolean brightnessPolicyDisableState = Settings.System.getIntForUser(this.mContext.getContentResolver(), BRIGHTNESS_POLICY_DISABLE, 0, this.mBrightnessCurrentUser) == 1;
        VSlog.d(TAG, "brightnessPolicyDisableState = " + Settings.System.getIntForUser(this.mContext.getContentResolver(), BRIGHTNESS_POLICY_DISABLE, 0, this.mBrightnessCurrentUser));
        proessDisableStatusChange(Boolean.valueOf(brightnessPolicyDisableState));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAodScreenOffRemindStyleChanged() {
        if (this.mBrightnessCurrentUser == -10000) {
            this.mBrightnessCurrentUser = -2;
        }
        int aodStypeId = Settings.System.getIntForUser(this.mContext.getContentResolver(), SCREEN_OFF_REMIND_STYLE, 0, this.mBrightnessCurrentUser);
        processMsg("UpdateAodStyleId", 15, Integer.valueOf(aodStypeId));
    }

    private void updatePhoneBrightness(int phoneNit) {
        if (mBrightnessPhoneNit != phoneNit && phoneNit >= 0) {
            mBrightnessPhoneNit = phoneNit;
            clearBrightnessMsg(1);
            if (mBrightnessLimitPercent > 0) {
                mBrightnessMaxNitTemperaturePolicy = getTemperaturePolicyMaxNit();
                getMaxNitValueChangedState();
            }
            processMsg("UpdatePhoneBrightness", 1);
        }
    }

    private int checkMaxNitLowerBound(int maxNit) {
        if (maxNit > 150) {
            return maxNit;
        }
        return 150;
    }

    private int getMaxNit() {
        int maxNit = mBrightnessPolicyConfig.getMaxNitLimit(mBrightnessControlMode, mBrightnessCurrentActivity, inputAppInfoList, mBrightnesEnvLux, mUseSpecialMaxNit);
        if (LcmContext.mIsFlip && mIsFolded && this.BRIGHTNESS_CONTROL_MODE_AUTOMIC.equals(mBrightnessControlMode) && mBrightnesEnvLux < 1000) {
            maxNit = 430;
        }
        if (LcmFeature.mDcPulseLimitMaxBrightness && mDcPulseState) {
            int dcPulseAppMaxNit = mBrightnessPolicyConfig.getDcPulseAppMaxNit(inputAppInfoList, mBrightnesEnvLux);
            maxNit = dcPulseAppMaxNit < maxNit ? dcPulseAppMaxNit : maxNit;
            if ("com.vivo.gallery".equals(mBrightnessCurrentPackage)) {
                maxNit = LcmFeature.mDcPulseSwitchPoint > 0 ? LcmFeature.mDcPulseSwitchPoint : maxNit;
            }
            VSlog.d(TAG, "DcPulseState " + mDcPulseState + ". Current max nit " + maxNit);
        }
        if (mBrightnessMaxNitTemperaturePolicy < maxNit) {
            maxNit = mBrightnessMaxNitTemperaturePolicy;
            VSlog.d(TAG, "max nit is limited to " + maxNit);
        }
        return checkMaxNitLowerBound(maxNit);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateMaxNit() {
        boolean maxNitChanged = getMaxNitValueChangedState();
        int minNit = mBrightnessPolicyConfig.getMinNitLimit(mBrightnessControlMode, mBrightnessCurrentActivity, inputAppInfoList, mDarkColorModeState);
        if (maxNitChanged || (minNit != mBrightnessMinNit && minNit >= 0)) {
            mBrightnessMinNit = minNit;
            VSlog.d(TAG, "Enviroment lux " + mBrightnesEnvLux + ". Current max nit " + mBrightnessMaxNit + ", min nit " + minNit);
            processMsg("UpdateMaxNit", 5);
            if (maxNitChanged) {
                onMaxNitChanged(this.mDisplayId, mBrightnessMaxNit);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePolicyLevel(int policyLevel) {
        if (mBrightnessPolicyLevel != policyLevel && policyLevel >= 0) {
            boolean brightnessRiseAfterAppSwitch = mBrightnessPolicyLevel > policyLevel;
            mBrightnessPolicyLevel = policyLevel;
            mBrightnessPolicyCoeffArrayIndex = mBrightnessPolicyConfig.getCoeffInfoIndex(mBrightnessControlMode, mBrightnessPolicyLevel);
            mBrightnessPolicyCoeffIntervalIndex = mBrightnessPolicyConfig.getPolicyCoeffIntervalIndex(mBrightnessPolicyCoeffArrayIndex, mBrightnessPhoneNit);
            if (brightnessRiseAfterAppSwitch) {
                VSlog.d(TAG, "APP SWITCH RAISE BRIGHTNESS event, policy level " + policyLevel);
                processMsg("UpadtePolicyLevel", 3, MSG_DELAY_TIME);
            } else {
                processMsg("UpadtePolicyLevel", 3);
            }
        }
        if (policyLevel < 0) {
            VSlog.d(TAG, "Invalid policy level " + policyLevel);
        }
    }

    private void updateControlMode(String controlMode) {
        if (!mBrightnessControlMode.equals(controlMode)) {
            mBrightnessControlMode = controlMode;
            boolean maxNitChanged = getMaxNitValueChangedState();
            VSlog.d(TAG, "Brightness mode change event, control mode: " + mBrightnessControlMode + ", max nit " + mBrightnessMaxNit);
            mBrightnessPolicyCoeffArrayIndex = mBrightnessPolicyConfig.getCoeffInfoIndex(mBrightnessControlMode, mBrightnessPolicyLevel);
            mBrightnessPolicyCoeffIntervalIndex = mBrightnessPolicyConfig.getPolicyCoeffIntervalIndex(mBrightnessPolicyCoeffArrayIndex, mBrightnessPhoneNit);
            if (mBrightnessControlMode.equals(this.BRIGHTNESS_CONTROL_MODE_AUTOMIC)) {
                mDisableSetPercent = true;
                processMsg("UpdateDisableSetPercentState", 16, 6000);
            }
            processMsg("UpdateControlMode", 6);
            if (maxNitChanged) {
                onMaxNitChanged(this.mDisplayId, mBrightnessMaxNit);
            }
        }
    }

    private void startBrightnessPolicyThread() {
        this.mBrightnessPolicyThread = new HandlerThread(TAG);
        if (this.mBrightnessPolicyThread != null) {
            this.mBrightnessPolicyThread.start();
            this.mBrightnessPolicyHandler = new BrightnessPolicyHandler(this.mBrightnessPolicyThread.getLooper());
        }
    }

    private void stopBrightnessPolicyThread() {
        if (this.mBrightnessPolicyThread != null) {
            this.mBrightnessPolicyThread.quitSafely();
            try {
                this.mBrightnessPolicyThread.join();
            } catch (InterruptedException e) {
                VSlog.e(TAG, "InterruptedException:", e);
            }
            this.mBrightnessPolicyThread = null;
        }
    }

    private void processMsg(String name, int what, Object obj) {
        if (this.mBrightnessPolicyHandler == null) {
            return;
        }
        if (this.mBrightnessPolicyHandler.hasMessages(what)) {
            this.mBrightnessPolicyHandler.removeMessages(what);
        }
        Message msg = this.mBrightnessPolicyHandler.obtainMessage();
        msg.what = what;
        msg.obj = obj;
        this.mBrightnessPolicyHandler.sendMessage(msg);
    }

    private void processMsg(String name, int what) {
        if (this.mBrightnessPolicyHandler == null) {
            return;
        }
        if (this.mBrightnessPolicyHandler.hasMessages(what)) {
            this.mBrightnessPolicyHandler.removeMessages(what);
        }
        this.mBrightnessPolicyHandler.sendEmptyMessage(what);
    }

    private void processMsg(String name, int what, int delayTime) {
        if (this.mBrightnessPolicyHandler == null) {
            return;
        }
        if (this.mBrightnessPolicyHandler.hasMessages(what)) {
            this.mBrightnessPolicyHandler.removeMessages(what);
        }
        this.mBrightnessPolicyHandler.sendEmptyMessageDelayed(what, delayTime);
    }

    private class BrightnessPolicyHandler extends Handler {
        public BrightnessPolicyHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            int targetPercent;
            if (!VivoBrightnessPolicyService.mBrightnessPolicyServiceEnableStatus) {
                VSlog.e(VivoBrightnessPolicyService.TAG, "handleMessage. Brightness policy service is disabled.");
            }
            switch (msg.what) {
                case 1:
                case 2:
                case 3:
                case 5:
                case 6:
                case 7:
                case 12:
                    if (!VivoBrightnessPolicyService.mPowerStatus) {
                        targetPercent = 0;
                        VSlog.d(VivoBrightnessPolicyService.TAG, "Current power status " + VivoBrightnessPolicyService.mPowerStatus + ". Adjust target percent to 0%");
                    } else {
                        targetPercent = VivoBrightnessPolicyService.this.getBrightnessPercent();
                    }
                    VivoBrightnessPolicyService.this.handleBrightnessEvent(msg, targetPercent);
                    break;
                case 4:
                    VivoBrightnessPolicyService.this.handleBrightnessEvent(msg, 0);
                    break;
                case 8:
                    VivoBrightnessPolicyService.this.handlePowerChange(msg);
                    break;
                case 9:
                    VivoBrightnessPolicyService.this.handleHbmStatusChange(msg);
                    break;
                case 10:
                    int targetPercent2 = ((Integer) msg.obj).intValue();
                    VivoBrightnessPolicyService.this.handleBrightnessEvent(msg, targetPercent2);
                    break;
                case 13:
                    VivoBrightnessPolicyService.this.handleDisableStatusChange(msg);
                    break;
                case 14:
                    VivoBrightnessPolicyService.this.handleActualNitChange(msg);
                    break;
                case 15:
                    int aodStypeId = ((Integer) msg.obj).intValue();
                    VivoBrightnessPolicyService.this.handleAodStyleIdChange(aodStypeId);
                    break;
                case 16:
                    VivoBrightnessPolicyService.mDisableSetPercent = false;
                    if (VivoBrightnessPolicyService.mPowerStatus) {
                        int targetPercent3 = VivoBrightnessPolicyService.this.getBrightnessPercent();
                        VivoBrightnessPolicyService.this.handleBrightnessEvent(msg, targetPercent3);
                        break;
                    }
                    break;
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) throws PackageManager.NameNotFoundException {
        int uid;
        if (name == null || !mBrightnessPolicyServiceEnableStatus || mBrightnessCurrentPackage.equals(name)) {
            return;
        }
        mBrightnessCurrentPackage = name;
        VSlog.d(TAG, "onForegroundPackageChanged, switch to app " + name);
        if (this.mSplitModeState) {
            VSlog.d(TAG, "Split mode state " + this.mSplitModeState + ", skip it");
            return;
        }
        try {
            uid = this.mContext.getPackageManager().getPackageUid(name, 0);
            if (!this.mAppUidNamelMap.containsKey(Integer.valueOf(uid))) {
                VSlog.d(TAG, "add uid " + uid + ", name " + name + " to list");
                this.mAppUidNamelMap.put(Integer.valueOf(uid), name);
            }
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.d(TAG, "Exception " + e + ", uid -1");
            uid = -1;
        }
        this.mAppTypeManager.getAppType(uid, name);
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
        if (name != null && mBrightnessPolicyServiceEnableStatus && 1 == state) {
            mBrightnessCurrentActivity = name;
            updateMaxNit();
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
        this.mSplitModeState = isSplitMode;
        VSlog.d(TAG, "onSplitModeChanged : " + this.mSplitModeState);
    }

    private void setPercentForBrightnessUnifiedMapping(int targetPercent) {
        if (!mBrightnessPolicyServiceEnableStatus) {
            VSlog.e(TAG, "Brightness policy service is disabled.");
            return;
        }
        float percentForBrightness = (10000 - targetPercent) / 10000.0f;
        float percentForBrightness2 = percentForBrightness > 0.0f ? percentForBrightness : 1.0f;
        VSlog.d(TAG, "coefficient for brightness : " + percentForBrightness2 + ", display token " + this.mDisplayTokenArray[this.mDisplayId]);
        synchronized (this.mBrightnessPercentCallbackLock) {
            if (this.mBrightnessPercentCallbacks.get(this.mDisplayTokenArray[this.mDisplayId]) != null) {
                this.mBrightnessPercentCallbacks.get(this.mDisplayTokenArray[this.mDisplayId]).onBrightnessPercentChanged(this.mDisplayTokenArray[this.mDisplayId], percentForBrightness2);
            }
        }
        Settings.System.putIntForUser(this.mContext.getContentResolver(), BRIGHTNESS_POLICY_TARGETPERCENT_DATA, targetPercent, ActivityManager.getCurrentUser());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleBrightnessEvent(Message msg, int targetPercent) {
        if (mDisableSetPercent) {
            VSlog.d(TAG, "Switch to automatic mode, disable set percent 6S");
        } else if (LcmFeature.mSupportBrUnifiedMapping) {
            mBrightnessTargetPercent = targetPercent;
            setPercentForBrightnessUnifiedMapping(targetPercent);
        } else {
            setBrightnessPercent(targetPercent);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlePowerChange(Message msg) {
        mPowerStatus = ((Boolean) msg.obj).booleanValue();
        VSlog.d(TAG, "handlePowerChange power=" + mPowerStatus);
        updatePowerStatus(mPowerStatus);
    }

    private void resetState() {
        mHbmStatus = false;
        mDisableSetPercent = false;
        VSlog.d(TAG, "reset state");
    }

    private void updatePowerStatus(boolean bPowerOn) {
        if (bPowerOn) {
            this.mLcmSensorManager.registerLightSensorListener(this, false);
        } else {
            resetState();
            this.mLcmSensorManager.unregisterLightSensorListener(this);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getBrightnessPercent() throws JSONException {
        int targetPercent = getBrightnessPolicyPercent();
        if (mBrightnessLimitPercent > 0 && targetPercent >= 0 && !skipLimitPercent()) {
            int targetPercent2 = targetPercent > mBrightnessLimitPercent ? targetPercent : mBrightnessLimitPercent;
            VSlog.d(TAG, "Min limit percent: " + (mBrightnessLimitPercent / BRIGHTNESS_LIMIT_PERCENT_MAX) + "%. Adjust target percent to " + (targetPercent2 / BRIGHTNESS_LIMIT_PERCENT_MAX) + "%.");
            return targetPercent2;
        }
        return targetPercent;
    }

    private int getBrightnessPolicyPercent() throws JSONException {
        if ("com.iqoo.aftersale.engineermode".equals(mBrightnessCurrentPackage) || "com.vos.as.vit".equals(mBrightnessCurrentPackage)) {
            VSlog.d(TAG, "Brightness nit " + mBrightnessPhoneNit + ". Adjust target percent to 0%");
            return 0;
        }
        if (mHbmStatus || getBrightStateEnabled() || mBrightnessPolicyDisableStatus) {
            VSlog.d(TAG, "bright state " + mHbmStatus + ", policy disable state " + mBrightnessPolicyDisableStatus + ", lux " + mBrightnesEnvLux + ", adjust target percent to 0%");
            return 0;
        }
        if (LcmContext.mIsFoldable || LcmContext.mIsFlip) {
            mActualPanelMaxNit = getBrightnessNit(1.0f);
            mBrightnessPhoneNit = getBrightnessNit(mBrightnessCurrentFloat);
        }
        mBrightnessPolicyCoeffArrayIndex = mBrightnessPolicyConfig.getCoeffInfoIndex(mBrightnessControlMode, mBrightnessPolicyLevel);
        mBrightnessPolicyCoeffIntervalIndex = mBrightnessPolicyConfig.getPolicyCoeffIntervalIndex(mBrightnessPolicyCoeffArrayIndex, mBrightnessPhoneNit);
        String[] twoCoeffValue = {"0", "0"};
        mBrightnessPolicyConfig.getPolicyTwoCoeff(mBrightnessPolicyCoeffArrayIndex, mBrightnessPolicyCoeffIntervalIndex, twoCoeffValue);
        mBrightnessStartPoint = mBrightnessPolicyConfig.getOledHighBrightnessStartPoint();
        float valueX = mBrightnessPhoneNit;
        if (mUsePolicyV2 && ((mBrightnessPolicyCoeffIntervalIndex == 3 || mBrightnessPolicyCoeffIntervalIndex == 4) && mActualPanelMaxNit != mOledHighBrightnessStartPoint)) {
            if (mBrightnessPhoneNit > mActualPanelMaxNit) {
                VSlog.e(TAG, "Update max panel nit to  " + mBrightnessPhoneNit + " nit.");
                mActualPanelMaxNit = mBrightnessPhoneNit;
            }
            if (LcmProperty.getInt(LcmProperty.PANEL_MAX_NIT) == 430 || ((LcmProperty.getInt(LcmProperty.PANEL_MAX_NIT) == 500 && mBrightnessStartPoint == 400) || ((LcmProperty.getInt(LcmProperty.PANEL_MAX_NIT) == 600 && mMaxContrlModeLevel < 5) || (LcmProperty.getInt(LcmProperty.PANEL_MAX_NIT) == 800 && mMaxContrlModeLevel < 5)))) {
                valueX = (mActualPanelMaxNit - mBrightnessPhoneNit) / (mActualPanelMaxNit - mOledHighBrightnessStartPoint);
            }
        }
        float percent = 0.0f;
        try {
            percent = (Float.parseFloat(twoCoeffValue[0]) * valueX) + Float.parseFloat(twoCoeffValue[1]);
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
        }
        int targetBrightness = (int) (mBrightnessPhoneNit * (1.0f - (percent / BRIGHTNESS_LIMIT_PERCENT_MAX)));
        if (targetBrightness > mBrightnessMaxNit || targetBrightness < mBrightnessMinNit) {
            targetBrightness = targetBrightness > mBrightnessMaxNit ? mBrightnessMaxNit : mBrightnessMinNit;
            if (targetBrightness == mBrightnessMaxNit) {
                percent = ((mBrightnessPhoneNit - targetBrightness) / mBrightnessPhoneNit) * BRIGHTNESS_LIMIT_PERCENT_MAX;
            } else if (targetBrightness == mBrightnessMinNit) {
                int brightnessLcm = LcmSensorManager.algo2Lcm(mBrightnessCurrentFloat);
                float currentNit = (float) LcmSensorManager.lcm2NitDouble(brightnessLcm);
                float percent2 = ((currentNit - targetBrightness) / currentNit) * BRIGHTNESS_LIMIT_PERCENT_MAX;
                VSlog.d(TAG, "turn " + mBrightnessCurrentFloat + " to " + currentNit + "from sensor ");
                percent = percent2;
            }
            VSlog.d(TAG, "Adjust target brightness to " + targetBrightness);
        }
        VSlog.d(TAG, "Get target percent " + percent + "%(current nit " + mBrightnessPhoneNit + ", target nit " + targetBrightness + ", control mode " + mBrightnessControlMode + ", policy level " + mBrightnessPolicyLevel + ", lux " + mBrightnesEnvLux + ")., config level max value " + mMaxContrlModeLevel);
        return (int) (BRIGHTNESS_LIMIT_PERCENT_MAX * percent);
    }

    private void setBrightnessPercent(int targetPercent) {
        try {
            if (mBrightnessTargetPercent == targetPercent) {
                VSlog.d(TAG, "Target percent is already set to " + (targetPercent / BRIGHTNESS_LIMIT_PERCENT_MAX) + "%.");
                return;
            }
            mBrightnessTargetPercent = targetPercent;
            if (!mBrightnessPolicyServiceEnableStatus) {
                VSlog.d(TAG, "Policy service status is disabled.");
                return;
            }
            int rateForSensor = 0;
            if (targetPercent < 0) {
                rateForSensor = 1;
                VSlog.d(TAG, "Set brightness policy rate to 1");
            }
            Settings.Global.putInt(this.mContext.getContentResolver(), this.BRIGHTNESS_POLICY_GLOBAL_DATA_RATE_FOR_SENSOR, rateForSensor);
            VSlog.d(TAG, "Set target percent to " + (targetPercent / BRIGHTNESS_LIMIT_PERCENT_MAX) + "%.");
            Settings.System.putIntForUser(this.mContext.getContentResolver(), this.BRIGHTNESS_POLICY_DATA_FOR_SENSOR, targetPercent, ActivityManager.getCurrentUser());
        } catch (Exception e) {
            VSlog.e(TAG, "Falied to set target percent as " + e);
        }
    }

    private boolean getUsingBrightEnvFlag() {
        return mUsePolicyV2 && mBrightnesEnvLux >= 1000;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleHbmStatusChange(Message msg) throws JSONException {
        boolean hbmStatus = ((Boolean) msg.obj).booleanValue();
        if (hbmStatus == mHbmStatus) {
            VSlog.d(TAG, "bright state is already set to " + hbmStatus);
            return;
        }
        VSlog.d(TAG, "bright state is set to " + hbmStatus);
        mHbmStatus = hbmStatus;
        int targetPercent = getBrightnessPercent();
        handleBrightnessEvent(msg, targetPercent);
    }

    private void processHbmStatusChange(Boolean hbmStatus) {
        if (!mBrightnessPolicyServiceEnableStatus || hbmStatus.booleanValue() == mHbmStatus) {
            VSlog.d(TAG, "bright state old value " + mHbmStatus + ", new value " + hbmStatus);
            return;
        }
        Message msg = this.mBrightnessPolicyHandler.obtainMessage();
        msg.what = 9;
        msg.obj = hbmStatus;
        if (hbmStatus.booleanValue()) {
            this.mBrightnessPolicyHandler.sendMessage(msg);
        } else {
            this.mBrightnessPolicyHandler.sendMessageDelayed(msg, 3000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleActualNitChange(Message msg) throws JSONException {
        boolean adjustedState = ((Boolean) msg.obj).booleanValue();
        int targetPercent = 0;
        if (adjustedState == mAdjustedAtLowBrightness) {
            VSlog.d(TAG, "adjusted state is already set to " + adjustedState);
            return;
        }
        VSlog.d(TAG, "adjusted state is set to " + adjustedState);
        mAdjustedAtLowBrightness = adjustedState;
        if (!mAdjustedAtLowBrightness) {
            targetPercent = getBrightnessPercent();
        }
        handleBrightnessEvent(msg, targetPercent);
    }

    private void processLuxChange() {
        if (mBrightnessPolicyServiceEnableStatus && this.TEMPERATURE_POLICY_RULE_SCALE.equals(mIsHighTemperature)) {
            setBrightnessPolicyLimitPercentV2(mCurrentLimitPercent, mIsHighTemperature);
            VSlog.d(TAG, "Lux changed, Set limit percent V2 " + mCurrentLimitPercent + "%, rules " + mIsHighTemperature);
        }
    }

    public int getBrightnessPolicyPercent(int brightnessNit, int envLux) throws JSONException {
        if (!mBrightnessPolicyServiceEnableStatus) {
            VSlog.e(TAG, "Brightness policy service is disabled.");
            return 0;
        }
        processMsg("PowerOn", 8, (Object) true);
        if (mBrightnessControlMode.equals(this.BRIGHTNESS_CONTROL_MODE_MANUAL)) {
            mBrightnessPhoneNit = brightnessNit;
        } else {
            mBrightnessPhoneNit = brightnessNit;
            mBrightnesEnvLux = envLux;
        }
        boolean maxNitChanged = getMaxNitValueChangedState();
        int targetPercent = getBrightnessPercent();
        mBrightnessActualPhoneNit = mBrightnessPhoneNit;
        VSlog.i(TAG, "Brightness mode " + mBrightnessControlMode + ". Paramter " + brightnessNit + " nit, lux " + mBrightnesEnvLux + ", return target percent " + (targetPercent / BRIGHTNESS_LIMIT_PERCENT_MAX) + "%.");
        if (LcmFeature.mSupportBrUnifiedMapping) {
            mBrightnessTargetPercent = targetPercent;
            setPercentForBrightnessUnifiedMapping(targetPercent);
        } else {
            processMsg("GetTargetPercent", 10, Integer.valueOf(targetPercent));
        }
        if (maxNitChanged) {
            onMaxNitChanged(this.mDisplayId, mBrightnessMaxNit);
        }
        return targetPercent;
    }

    public void setActiveDisplayInfo(int displayId) {
        if (displayId >= 2 || displayId < 0) {
            VSlog.d(TAG, "Invalid display id " + displayId);
            return;
        }
        VSlog.d(TAG, "setActiveDisplayInfo " + displayId);
        this.mDisplayId = displayId;
        if (mBrightnessPolicyServiceEnableStatus) {
            processMsg("UpdateTargetPercent", 12);
        }
    }

    public void registerBrightnessPercentCallback(int displayId, IBinder displayToken, IBrightnessPercentCallback callback) {
        if (displayId >= 2 || displayId < 0) {
            VSlog.d(TAG, "Invalid display id " + displayId);
            return;
        }
        synchronized (this.mBrightnessPercentCallbackLock) {
            this.mDisplayTokenArray[displayId] = displayToken;
            this.mBrightnessPercentCallbacks.put(displayToken, callback);
        }
        VSlog.d(TAG, "register Callback, display " + displayId + ", token " + displayToken);
    }

    public void unregisterBrightnessPercentCallback(IBinder displayToken) {
        synchronized (this.mBrightnessPercentCallbackLock) {
            this.mBrightnessPercentCallbacks.remove(displayToken);
        }
        VSlog.d(TAG, "unregister Callback, token " + displayToken);
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessChanged(int display, int brightness) {
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessNitChanged(int display, double nits) {
        boolean adjustedState;
        if (!LcmFeature.mSupportBrUnifiedMapping) {
            return;
        }
        int actualNit = (int) nits;
        mBrightnessActualPhoneNit = actualNit;
        if (getAdjustStateAtLowBrightness()) {
            adjustedState = true;
            VSlog.d(TAG, "Get adjusted state true");
        } else {
            adjustedState = false;
        }
        if (mBrightnessPolicyServiceEnableStatus) {
            clearBrightnessMsg(14);
            Message msg = this.mBrightnessPolicyHandler.obtainMessage();
            msg.what = 14;
            msg.obj = Boolean.valueOf(adjustedState);
            this.mBrightnessPolicyHandler.sendMessageDelayed(msg, 3000);
        }
    }

    private boolean getAdjustStateAtLowBrightness() {
        return mBrightnessActualPhoneNit <= ACTUAL_BRIGHTNESS_NIT_SKIP_POLICY && mBrightnessActualPhoneNit > 0 && mBrightnessPhoneNit > 0 && mBrightnessTargetPercent > 0 && mBrightnessLimitPercent == 0;
    }

    public void useNoteScreenBrightness(boolean state) {
        mUseNoteScreenBrightness = state;
        VSlog.d(TAG, "Uset note screen brightness state " + mUseNoteScreenBrightness);
    }

    public void noteScreenBrightnessChanged(float screenBrightness) {
        if (!mBrightnessPolicyServiceEnableStatus) {
            return;
        }
        VSlog.d(TAG, "noteScreenBrightnessChanged " + screenBrightness + ", note state " + mUseNoteScreenBrightness);
        processBrightnessFloat(screenBrightness);
    }

    private boolean getMaxNitValueChangedState() {
        int maxNit = getMaxNit();
        if (maxNit == mBrightnessMaxNit || maxNit <= 0) {
            return false;
        }
        mBrightnessMaxNit = maxNit;
        return true;
    }

    private int getTemperaturePolicyMaxNit() {
        int targetMaxNit = mBrightnessMaxNit;
        if (mBrightnessLimitPercent > 0 && mBrightnessPhoneNit != 0) {
            float percent = mBrightnessLimitPercent / BRIGHTNESS_LIMIT_PERCENT_MAX;
            targetMaxNit = (int) (mBrightnessPhoneNit * (1.0f - (percent / BRIGHTNESS_LIMIT_PERCENT_MAX)));
        } else if (mBrightnessLimitPercent == 0) {
            targetMaxNit = mActualPanelMaxNit;
        }
        return checkMaxNitLowerBound(targetMaxNit);
    }

    private void onMaxNitChanged(int display, int maxNits) {
        if (display >= 2 || display < 0 || this.mDisplayTokenArray[display] == null) {
            VSlog.d(TAG, "Invalid display " + display + ", token " + this.mDisplayTokenArray[display]);
            return;
        }
        synchronized (this.mBrightnessPercentCallbackLock) {
            int listenerCount = mBrightnessPolicylistener.size();
            for (int i = 0; i < listenerCount; i++) {
                mBrightnessPolicylistener.get(i).onBrightnessPolicyMaxNitChanged(display, this.mDisplayTokenArray[display], maxNits);
            }
        }
    }

    public void registerBrightnessPolicyListener(BrightnessPolicyListener listener) {
        synchronized (this.mBrightnessPercentCallbackLock) {
            if (!mBrightnessPolicylistener.contains(listener)) {
                mBrightnessPolicylistener.add(listener);
                VSlog.d(TAG, "registerBrightnessPolicyListener:  " + listener);
            }
        }
    }

    public void unregisterBrightnessPolicyListener(BrightnessPolicyListener listener) {
        synchronized (this.mBrightnessPercentCallbackLock) {
            if (mBrightnessPolicylistener.contains(listener)) {
                mBrightnessPolicylistener.remove(listener);
                VSlog.d(TAG, "unregisterBrightnessPolicyListener:  " + listener);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAodStyleIdChange(int styleId) {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(styleId);
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_AOD_REMIND_STYLE, data, null, 1);
                } catch (Exception e) {
                    VSlog.d(TAG, "Failed to set handleAodStyleIdChange");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private void getSpecialMaxNitState() {
        if (this.mBrightnessCurrentUser == -10000) {
            this.mBrightnessCurrentUser = -2;
        }
        mUseSpecialMaxNit = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), USE_SPECIAL_MAX_NIT_STATE, 0, this.mBrightnessCurrentUser) == 1;
        VSlog.d(TAG, "Current special max nit state: " + mUseSpecialMaxNit);
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onBatteryLevelChanged(int i) {
        boolean z;
        VSlog.d(TAG, "onBatteryLevelChanged: " + i);
        if (i <= 20) {
            z = true;
        } else if (i >= 80) {
            z = false;
        } else {
            return;
        }
        if (z != mIsLowPower) {
            mIsLowPower = z;
            mUseSpecialMaxNit = mIsLowPower;
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), USE_SPECIAL_MAX_NIT_STATE, mUseSpecialMaxNit ? 1 : 0, this.mBrightnessCurrentUser);
            VSlog.d(TAG, "Current battery level is " + i + "%, low power state " + mIsLowPower + ", specail max nit state " + mUseSpecialMaxNit);
            updateMaxNit();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onBrightnessMaxFromUserChanged() {
        mIsBrightnessMaxFromUser = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), BRIGHTNESS_MAX_FROM_USER, 0, -2) == 1;
        if (mIsBrightnessMaxFromUser) {
            mUseSpecialMaxNit = false;
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), USE_SPECIAL_MAX_NIT_STATE, mUseSpecialMaxNit ? 1 : 0, this.mBrightnessCurrentUser);
            updateMaxNit();
            VSlog.d(TAG, "Brightness max from user, special max nit state " + mUseSpecialMaxNit);
        }
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onBatteryTemperatureChanged(int batteryTemperature) {
    }

    @Override // com.android.server.display.common.callback.ILowPowerCallback
    public void onLowPowerChanged(int lowPowerLevel) {
    }
}
