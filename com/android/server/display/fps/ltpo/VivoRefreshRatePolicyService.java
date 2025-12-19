package com.android.server.display.fps.ltpo;

import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.os.FileObserver;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.view.DisplayEventReceiver;
import com.android.server.display.color.AppHdrController;
import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.callback.IGrayTrackerCallBack;
import com.android.server.display.common.callback.IVivoDisplayStateCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoDisplayState;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.display.common.utils.VivoWindowGrayState;
import com.android.server.display.common.utils.apptype.AppTypeCallback;
import com.android.server.display.common.utils.apptype.AppTypeInfo;
import com.android.server.display.common.utils.apptype.AppTypeManager;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import java.io.PrintWriter;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoRefreshRatePolicyService implements PackageActivityListener, IVivoDisplayStateCallback, IGrayTrackerCallBack, IBrightnessCallback {
    protected static final int BACK_DISPLAY = 1;
    private static final int DEFAULT_SYS_ENGINEER_MODE = 0;
    private static final int FPS_MODE_120 = 120;
    private static final int FPS_MODE_60 = 60;
    private static final int FPS_MODE_AUTO = 1;
    protected static final int MAIN_DISPLAY = 0;
    private static final int MSG_ACTIVEFPS_CHANGE = 6;
    private static final int MSG_ACTIVITY_CHANGE = 5;
    private static final int MSG_DISPALY_BRIGHTNESS_CHANGE = 8;
    private static final int MSG_DISPALY_STATE_CHANGE = 2;
    private static final int MSG_INPUT_METHOD_STATE_CHANGE = 11;
    private static final int MSG_LTPO_MODE_CHANGE = 9;
    private static final int MSG_MODE_CHANGE = 1;
    private static final int MSG_PACKAGE_CHANGE = 3;
    private static final int MSG_REQUEST_MIN_FPS = 10;
    private static final int MSG_RRPCONFIG_CHANGE = 4;
    private static final int MSG_SAMPLE_COMPONENT_CHANGE = 7;
    protected static final String PRIMARY_DISPLAY = "primary";
    protected static final String SECONDARY_DISPLAY = "secondary";
    private static final String SYS_ENGINEER_MODE = "ro.factory.authorized";
    protected static final String TAG = "VivoRefreshRatePolicyService";
    private static final String VIVO_COLOR_DITHER_ENABLE = "vivo_color_dither_sample_enable";
    private static final String VIVO_DARK_COLOR = "vivo_nightmode_used";
    private static final String VIVO_DARK_COLOR_FOR_VOS = "vos_nightmode_state";
    private static final String VIVO_INPUT_METHOD_STATE = "input_method_state";
    private static final String VIVO_LTPO1_MIN_FPS = "vivo_ltpo1_min_fps";
    private static final String VIVO_LTPO_MIN_FPS = "vivo_ltpo_min_fps";
    private static final String VIVO_LTPO_SETTING = "vivo_ltpo_setting";
    private static final String VIVO_REFRESH_RATE_POLICY_DBG = "vivo_rrp_debug";
    private static final String VIVO_SCREEN_REFRESH_RATE = "vivo_screen_refresh_rate_mode";
    private static final String VIVO_SECURE_INPUT_METHOD_STATE = "secure_input_method_state";
    private static final float defaultBrightnessScreenSetting = 0.39763778f;
    private Context mContext;
    protected static boolean DBG = false;
    private static PhysicalDisplayManager mPhysicalDisplayManager = null;
    private static volatile VivoRefreshRatePolicyService mVivoRefreshRatePolicyService = null;
    private static final boolean mIsVos = "vos".equals(FtBuild.getOsName());
    protected static boolean mRrpState = true;
    protected static boolean mIsRequestMinFpsEnabled = false;
    protected static int mRrpConfigVersion = 0;
    protected static int mRefreshRateMode = -1;
    protected static boolean mDarkColorEnable = false;
    protected static int mCurAppType = -1;
    protected static String mCurPackage = "";
    protected static String mCurActivity = "";
    protected static boolean mEngineermodeOn = false;
    private ContentObserver mContentObserver = null;
    private ApplicationPackageObserver mAppObserver = null;
    private AppTypeManager mAppTypeManager = null;
    private AppTypeCallback mAppTypeCallback = null;
    private RefreshRateListener mRefreshRateListener = null;
    private VivoDisplayState mVivoDisplayStateManager = null;
    private int mMaxDisplayNum = 1;
    private VivoWindowGrayState mVivoWindowGrayState = null;
    private boolean mIsGrayListening = false;
    private VivoBrightness mVivoBrightness = null;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private RrpHandler mRrpHandler = null;
    private HandlerThread mRrpThread = null;
    private boolean mRrpConfigState = false;
    private RrpConfigList mRrpConfigList = null;
    private RrpConfigListUpdateListener mListener = null;
    private VivoRrpDisplay[] mVivoRrpDisplay = null;

    private VivoRefreshRatePolicyService(Context context) {
        this.mContext = null;
        this.mContext = context;
        init();
    }

    public static synchronized VivoRefreshRatePolicyService getInstance(Context context) {
        if (mVivoRefreshRatePolicyService == null && LcmFeature.mSupportRefreshRatePolicy) {
            mVivoRefreshRatePolicyService = new VivoRefreshRatePolicyService(context);
        } else {
            VSlog.e(TAG, "ltpo refreshRate policy is not supported");
        }
        return mVivoRefreshRatePolicyService;
    }

    public static synchronized VivoRefreshRatePolicyService getExistInstance() {
        return mVivoRefreshRatePolicyService;
    }

    private void init() {
        startRrpThread();
        initRrpDisplay();
        mPhysicalDisplayManager = PhysicalDisplayManager.getInstance();
        initDefaultActiveFps();
        this.mRefreshRateListener = new RefreshRateListener(this.mRrpThread.getLooper());
        this.mVivoDisplayStateManager = VivoDisplayState.getInstance();
        VivoDisplayState.registerDisplayStateListener(this);
        this.mVivoBrightness = VivoBrightness.getInstance();
        VivoBrightness.registerBrightnessListener(this, true);
        this.mAppObserver = ApplicationPackageObserver.getInstance(this.mContext);
        if (this.mAppObserver != null) {
            this.mAppObserver.registerListener(this);
        }
        registerContentObserver();
        this.mAppTypeCallback = new AppTypeCallback() { // from class: com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.1
            @Override // com.android.server.display.common.utils.apptype.AppTypeCallback
            public void notifyAppType(int uid, AppTypeInfo info) {
                int supType = info.superType;
                if (VivoRefreshRatePolicyService.DBG) {
                    VSlog.d(VivoRefreshRatePolicyService.TAG, "Present app info: type_supId = " + supType);
                }
                if (supType == 1000) {
                    VivoRefreshRatePolicyService.mCurAppType = supType;
                    VivoRefreshRatePolicyService.this.onRrpModeChanged();
                } else {
                    VivoRefreshRatePolicyService.mCurAppType = -1;
                }
            }
        };
        this.mAppTypeManager = AppTypeManager.getInstance(this.mContext, this.mRrpThread.getLooper(), this.mAppTypeCallback);
        if (LcmFeature.mLtpoGrayLimit) {
            this.mVivoWindowGrayState = VivoWindowGrayState.getInstance();
        }
        this.mRrpConfigList = RrpConfigList.getInstance();
        this.mRrpConfigState = this.mRrpConfigList.isRrpConfigInitSuccess();
        if (this.mRrpConfigState) {
            this.mListener = new RrpConfigListUpdateListener(LcmContext.RRP_CONFIG_JSON_PATH);
            if (this.mListener != null) {
                this.mListener.startWatching();
            }
            mRrpConfigVersion = this.mRrpConfigList.getRrpConfigVersion();
            initRrpPanelInfo();
        }
        mEngineermodeOn = 1 == SystemProperties.getInt(SYS_ENGINEER_MODE, 0);
        mRefreshRateMode = getSettingsRefreshRateMode();
        mDarkColorEnable = isAccessiblityDarkColorEnabled();
        VSlog.d(TAG, "rrp_config_state=" + this.mRrpConfigState + " rrp_config_version=" + mRrpConfigVersion + " factory_mode=" + mEngineermodeOn);
    }

    private void deInit() {
        if (this.mAppObserver != null) {
            this.mAppObserver.unregisterListener(this);
        }
        unRegisterContentObserver();
        if (this.mListener != null) {
            this.mListener.stopWatching();
        }
    }

    private void registerContentObserver() {
        AppHdrController appHdrController;
        VSlog.d(TAG, "registerContentObserver");
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.2
                /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                /* JADX WARN: Removed duplicated region for block: B:37:0x007b  */
                @Override // android.database.ContentObserver
                /*
                    Code decompiled incorrectly, please refer to instructions dump.
                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                */
                public void onChange(boolean r5, android.net.Uri r6) {
                    /*
                        r4 = this;
                        super.onChange(r5, r6)
                        if (r6 != 0) goto L7
                        r0 = 0
                        goto Lb
                    L7:
                        java.lang.String r0 = r6.getLastPathSegment()
                    Lb:
                        if (r0 == 0) goto La9
                        int r1 = r0.hashCode()
                        r2 = 0
                        r3 = 1
                        switch(r1) {
                            case -2147268656: goto L6f;
                            case -1661058978: goto L64;
                            case -947150927: goto L59;
                            case -899993740: goto L4e;
                            case 811641768: goto L43;
                            case 875927048: goto L38;
                            case 1013716855: goto L2d;
                            case 1888121780: goto L22;
                            case 1935424587: goto L17;
                            default: goto L16;
                        }
                    L16:
                        goto L7b
                    L17:
                        java.lang.String r1 = "vivo_ltpo_setting"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L16
                        r1 = 4
                        goto L7c
                    L22:
                        java.lang.String r1 = "vivo_nightmode_used"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L16
                        r1 = 2
                        goto L7c
                    L2d:
                        java.lang.String r1 = "vivo_ltpo_min_fps"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L16
                        r1 = 5
                        goto L7c
                    L38:
                        java.lang.String r1 = "input_method_state"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L16
                        r1 = 7
                        goto L7c
                    L43:
                        java.lang.String r1 = "vos_nightmode_state"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L16
                        r1 = r3
                        goto L7c
                    L4e:
                        java.lang.String r1 = "vivo_ltpo1_min_fps"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L16
                        r1 = 6
                        goto L7c
                    L59:
                        java.lang.String r1 = "vivo_rrp_debug"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L16
                        r1 = 3
                        goto L7c
                    L64:
                        java.lang.String r1 = "vivo_screen_refresh_rate_mode"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L16
                        r1 = r2
                        goto L7c
                    L6f:
                        java.lang.String r1 = "secure_input_method_state"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L16
                        r1 = 8
                        goto L7c
                    L7b:
                        r1 = -1
                    L7c:
                        switch(r1) {
                            case 0: goto L9e;
                            case 1: goto La3;
                            case 2: goto La3;
                            case 3: goto L98;
                            case 4: goto L92;
                            case 5: goto L8c;
                            case 6: goto L86;
                            case 7: goto L80;
                            case 8: goto L80;
                            default: goto L7f;
                        }
                    L7f:
                        goto La9
                    L80:
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService r1 = com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.this
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.m1687$$Nest$monInputMethodStateChanged(r1)
                        goto La9
                    L86:
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService r1 = com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.this
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.m1688$$Nest$monLtpoModeChanged(r1, r3)
                        goto La9
                    L8c:
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService r1 = com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.this
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.m1688$$Nest$monLtpoModeChanged(r1, r2)
                        goto La9
                    L92:
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService r1 = com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.this
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.m1696$$Nest$mupdateRrpState(r1)
                        goto La9
                    L98:
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService r1 = com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.this
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.m1693$$Nest$mupdateDebugState(r1)
                        goto La9
                    L9e:
                        int r1 = com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.mRrpConfigVersion
                        if (r1 <= r3) goto La3
                        goto La9
                    La3:
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService r1 = com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.this
                        com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.m1689$$Nest$monRrpModeChanged(r1)
                    La9:
                        return
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService.AnonymousClass2.onChange(boolean, android.net.Uri):void");
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        if (this.mContentObserver != null) {
            cr.registerContentObserver(Settings.Global.getUriFor(VIVO_SCREEN_REFRESH_RATE), false, this.mContentObserver, -2);
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_REFRESH_RATE_POLICY_DBG), false, this.mContentObserver, -2);
            Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_LTPO_SETTING, 1, -2);
            if (!LcmFeature.mSupportBrUnifiedMapping && ((LcmFeature.mSupportXdrVideo || LcmFeature.mSupportXdrPhoto) && (appHdrController = AppHdrController.getInstance()) != null)) {
                appHdrController.ltpoLowerLimitFrameRateInit(true);
            }
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_LTPO_SETTING), false, this.mContentObserver, -2);
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_LTPO_MIN_FPS), false, this.mContentObserver, -2);
            if (LcmContext.mIsFoldable) {
                cr.registerContentObserver(Settings.System.getUriFor(VIVO_LTPO1_MIN_FPS), false, this.mContentObserver, -2);
            }
            if (mIsVos) {
                cr.registerContentObserver(Settings.System.getUriFor("vos_nightmode_state"), false, this.mContentObserver, -2);
            } else {
                cr.registerContentObserver(Settings.System.getUriFor("vivo_nightmode_used"), false, this.mContentObserver, -2);
            }
            cr.registerContentObserver(Settings.System.getUriFor("input_method_state"), false, this.mContentObserver, -2);
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_SECURE_INPUT_METHOD_STATE), false, this.mContentObserver, -2);
        }
    }

    private void unRegisterContentObserver() {
        if (this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
        }
    }

    private void startRrpThread() {
        this.mRrpThread = new HandlerThread(TAG);
        if (this.mRrpThread != null) {
            this.mRrpThread.start();
            this.mRrpHandler = new RrpHandler(this.mRrpThread.getLooper());
        }
    }

    private void initRrpDisplay() {
        if (LcmContext.mIsFoldable) {
            this.mMaxDisplayNum = 2;
        }
        this.mVivoRrpDisplay = new VivoRrpDisplay[this.mMaxDisplayNum];
        for (int i = 0; i < this.mMaxDisplayNum; i++) {
            this.mVivoRrpDisplay[i] = new VivoRrpDisplay(i);
        }
    }

    private void initRrpPanelInfo() {
        for (int i = 0; i < this.mVivoRrpDisplay.length; i++) {
            this.mVivoRrpDisplay[i].initRrpPanelInfo(this.mRrpConfigList);
        }
    }

    private void clearRrpMsg() {
        if (this.mRrpHandler != null) {
            this.mRrpHandler.removeMessages(1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String msgToString(int msg) {
        switch (msg) {
            case 1:
                return "MSG_MODE_CHANGE";
            case 2:
                return "MSG_DISPALY_STATE_CHANGE";
            case 3:
                return "MSG_PACKAGE_CHANGE";
            case 4:
                return "MSG_RRPCONFIG_CHANGE";
            case 5:
                return "MSG_ACTIVITY_CHANGE";
            case 6:
                return "MSG_ACTIVEFPS_CHANGE";
            case 7:
                return "MSG_SAMPLE_COMPONENT_CHANGE";
            case 8:
                return "MSG_DISPALY_BRIGHTNESS_CHANGE";
            case 9:
                return "MSG_LTPO_MODE_CHANGE";
            case 10:
                return "MSG_REQUEST_MIN_FPS";
            case 11:
                return "MSG_INPUT_METHOD_STATE_CHANGE";
            default:
                return "unknown";
        }
    }

    public int getSettingsRefreshRateMode() {
        int fps = Settings.Global.getInt(this.mContext.getContentResolver(), VIVO_SCREEN_REFRESH_RATE, 1);
        if (fps < 59 || fps > 63) {
            return fps == 1 ? 1 : 120;
        }
        return 60;
    }

    private boolean isAccessiblityDarkColorEnabled() {
        return mIsVos ? Settings.System.getIntForUser(this.mContext.getContentResolver(), "vos_nightmode_state", 0, -2) == 1 : Settings.System.getIntForUser(this.mContext.getContentResolver(), "vivo_nightmode_used", 0, -2) == 1;
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessChanged(int displayId, int brightness) {
        if (!LcmFeature.mSupportBrUnifiedMapping && this.mRrpHandler != null && this.mRrpConfigState) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 8;
            msg.arg1 = displayId;
            msg.arg2 = brightness;
            this.mRrpHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessNitChanged(int displayId, double brightnessNit) {
        if (LcmFeature.mSupportBrUnifiedMapping && this.mRrpHandler != null && this.mRrpConfigState) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 8;
            msg.arg1 = displayId;
            msg.arg2 = (int) brightnessNit;
            this.mRrpHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayStateCallback
    public void onDisplayStateChanged(int displayId, int state) {
        int display = 0;
        if ((LcmContext.mIsFoldable && displayId == 4096) || (LcmContext.mIsFlip && displayId == 1)) {
            display = 1;
        }
        if (this.mRrpHandler != null && this.mRrpConfigState) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 2;
            msg.arg1 = display;
            msg.arg2 = state;
            this.mRrpHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.IGrayTrackerCallBack
    public void onSampleComponentChange(int displayId, long[] sampleComponent) {
        if (this.mRrpHandler != null && this.mRrpConfigState && LcmFeature.mLtpoGrayLimit) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 7;
            msg.arg1 = displayId;
            msg.obj = sampleComponent;
            this.mRrpHandler.sendMessage(msg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onRrpModeChanged() {
        if (this.mRrpHandler != null && this.mRrpConfigState) {
            this.mRrpHandler.sendEmptyMessage(1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onActiveRefreshRateChanged(int displayId, int activeRefreshRate) {
        if (this.mRrpHandler != null && this.mRrpConfigState && displayId >= 0) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 6;
            msg.arg1 = displayId;
            msg.arg2 = activeRefreshRate;
            this.mRrpHandler.sendMessage(msg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onLtpoModeChanged(int display) {
        if (this.mRrpHandler != null && this.mRrpConfigState) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.arg1 = display;
            msg.what = 9;
            this.mRrpHandler.sendMessage(msg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onInputMethodStateChanged() {
        int normalState = Settings.System.getIntForUser(this.mContext.getContentResolver(), "input_method_state", 0, -2);
        int secureState = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_SECURE_INPUT_METHOD_STATE, 0, -2);
        int finalState = normalState | secureState;
        if (this.mRrpHandler != null && this.mRrpConfigState) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 11;
            msg.arg1 = finalState;
            this.mRrpHandler.sendMessage(msg);
        }
    }

    public void requestMinFps(String minFps, int duration) {
        if (this.mRrpHandler != null && this.mRrpConfigState) {
            this.mRrpHandler.removeMessages(10);
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 10;
            msg.arg1 = duration;
            msg.obj = minFps;
            this.mRrpHandler.sendMessage(msg);
        }
    }

    private void restoreMinFps(int delay) {
        if (this.mRrpHandler != null && this.mRrpConfigState) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 10;
            msg.arg1 = delay;
            msg.obj = "null";
            this.mRrpHandler.sendMessageDelayed(msg, delay);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateDebugState() {
        int debugState = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_REFRESH_RATE_POLICY_DBG, 0, -2);
        DBG = debugState > 0;
    }

    class RrpHandler extends Handler {
        public RrpHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (VivoRefreshRatePolicyService.DBG) {
                VSlog.d(VivoRefreshRatePolicyService.TAG, "handleMessage " + VivoRefreshRatePolicyService.msgToString(msg.what));
            }
            switch (msg.what) {
                case 1:
                    VivoRefreshRatePolicyService.this.handleModeChanged();
                    break;
                case 2:
                    VivoRefreshRatePolicyService.this.handleDisplayStateChange(msg);
                    break;
                case 3:
                    VivoRefreshRatePolicyService.this.updateCurPackage(msg);
                    break;
                case 4:
                    VivoRefreshRatePolicyService.this.updateRrpConfigList();
                    break;
                case 5:
                    VivoRefreshRatePolicyService.this.updateCurActivity(msg);
                    break;
                case 6:
                    VivoRefreshRatePolicyService.this.updateActiveFps(msg);
                    break;
                case 7:
                    VivoRefreshRatePolicyService.this.handleSampleComponentChange(msg);
                    break;
                case 8:
                    VivoRefreshRatePolicyService.this.handleDisplayBrightnessChange(msg);
                    break;
                case 9:
                    VivoRefreshRatePolicyService.this.updateLtpoModeFps(msg);
                    break;
                case 10:
                    VivoRefreshRatePolicyService.this.handleRequestMinFps(msg);
                    break;
                case 11:
                    VivoRefreshRatePolicyService.this.handleInputMethodChange(msg);
                    break;
            }
        }
    }

    private void allDisplayLtpoChange() {
        for (int i = 0; i < this.mVivoRrpDisplay.length; i++) {
            this.mVivoRrpDisplay[i].displayLtpoChange();
        }
    }

    private void checkAndUpdateRrpGrayStatus() {
        if (!LcmFeature.mLtpoGrayLimit || this.mVivoWindowGrayState == null) {
            return;
        }
        int needDisplayGray = 0;
        for (int i = 0; i < this.mVivoRrpDisplay.length; i++) {
            needDisplayGray += this.mVivoRrpDisplay[i].getGrayState();
        }
        if (needDisplayGray > 0 && !this.mIsGrayListening) {
            this.mVivoWindowGrayState.registerWindowGrayStateListener(this);
            this.mIsGrayListening = true;
        } else if (needDisplayGray <= 0 && this.mIsGrayListening) {
            this.mVivoWindowGrayState.unregisterWindowGrayStateListener(this);
            this.mIsGrayListening = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleModeChanged() {
        mRefreshRateMode = getSettingsRefreshRateMode();
        mDarkColorEnable = isAccessiblityDarkColorEnabled();
        allDisplayLtpoChange();
        checkAndUpdateRrpGrayStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDisplayBrightnessChange(Message msg) {
        int display = msg.arg1;
        int brightness = msg.arg2;
        if (display < 0 || display >= this.mMaxDisplayNum) {
            return;
        }
        if (this.mVivoRrpDisplay[display] != null) {
            this.mVivoRrpDisplay[display].displayBrightnessChange(brightness);
        }
        checkAndUpdateRrpGrayStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleDisplayStateChange(Message msg) {
        int display = msg.arg1;
        int state = msg.arg2;
        if (display < 0 || display >= this.mMaxDisplayNum) {
            return;
        }
        if (this.mVivoRrpDisplay[display] != null) {
            this.mVivoRrpDisplay[display].displayStateChange(state);
        }
        checkAndUpdateRrpGrayStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSampleComponentChange(Message msg) {
        if (!LcmFeature.mLtpoGrayLimit) {
            return;
        }
        int display = msg.arg1;
        long[] sampleComponent = (long[]) msg.obj;
        if (display < 0 || display >= this.mMaxDisplayNum) {
            return;
        }
        if (this.mVivoRrpDisplay[display] != null) {
            this.mVivoRrpDisplay[display].displaySampleComponentChange(sampleComponent);
        }
        checkAndUpdateRrpGrayStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleRequestMinFps(Message msg) {
        int duration = msg.arg1;
        String minFps = (String) msg.obj;
        if (minFps == null || minFps.equals("null")) {
            VSlog.d(TAG, "handleRequestMinFps restore");
            mIsRequestMinFpsEnabled = false;
            for (int i = 0; i < this.mVivoRrpDisplay.length; i++) {
                this.mVivoRrpDisplay[i].setRefreshRateBottom(true);
            }
            return;
        }
        VSlog.d(TAG, "handleRequestMinFps minFps: " + minFps + "    duration: " + duration + "ms");
        mIsRequestMinFpsEnabled = true;
        for (int i2 = 0; i2 < this.mVivoRrpDisplay.length; i2++) {
            this.mVivoRrpDisplay[i2].updateLtpoModeNode(minFps);
        }
        restoreMinFps(duration);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleInputMethodChange(Message msg) {
        int state = msg.arg1;
        VSlog.d(TAG, "handleInputMethodChange state=" + state);
        for (int i = 0; i < this.mVivoRrpDisplay.length; i++) {
            this.mVivoRrpDisplay[i].updateInputMethodState(state);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateRrpState() {
        int rrpState = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_LTPO_SETTING, 1, -2);
        VSlog.d(TAG, "vivo_ltpo_setting into " + rrpState);
        if (rrpState < 1) {
            mRrpState = false;
        } else {
            mRrpState = true;
        }
        for (int i = 0; i < this.mVivoRrpDisplay.length; i++) {
            this.mVivoRrpDisplay[i].setRefreshRateBottom(true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCurPackage(Message msg) {
        String packageName = (String) msg.obj;
        if (mCurPackage != packageName) {
            mCurPackage = packageName;
            allDisplayLtpoChange();
            checkAndUpdateRrpGrayStatus();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCurActivity(Message msg) {
        String activityName = (String) msg.obj;
        int state = msg.arg1;
        if (mCurActivity != activityName && state > 0) {
            mCurActivity = activityName;
            allDisplayLtpoChange();
            checkAndUpdateRrpGrayStatus();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateActiveFps(Message msg) {
        int display = msg.arg1;
        int activeRefreshRate = msg.arg2;
        if (display >= 0 && display < this.mMaxDisplayNum && this.mVivoRrpDisplay[display] != null) {
            this.mVivoRrpDisplay[display].displayActiveFpsChange(activeRefreshRate);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateLtpoModeFps(Message msg) {
        int display = msg.arg1;
        if (display < 0 || display >= this.mMaxDisplayNum) {
            return;
        }
        String minFpsMode = display == 0 ? Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_LTPO_MIN_FPS, -2) : Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_LTPO1_MIN_FPS, -2);
        if (this.mVivoRrpDisplay[display] != null) {
            this.mVivoRrpDisplay[display].updateLtpoModeFps(minFpsMode);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateRrpConfigList() {
        synchronized (VivoRefreshRatePolicyService.class) {
            this.mRrpConfigList.reloadRrpConfigInfo();
            this.mRrpConfigState = this.mRrpConfigList.isRrpConfigInitSuccess();
            if (this.mRrpConfigState) {
                initRrpPanelInfo();
            }
        }
    }

    private final class RefreshRateListener extends DisplayEventReceiver {
        public RefreshRateListener(Looper looper) {
            super(looper, 0, 1);
        }

        public void onModeChanged(long timestampNanos, long physicalDisplayId, int configId, long renderPeriod) {
            PhysicalDisplay display;
            int displayId = -1;
            int activeRefreshRate = -1;
            if (VivoRefreshRatePolicyService.mPhysicalDisplayManager == null) {
                return;
            }
            if (GlobalConfigs.IS_SUPPORTED && (display = VivoRefreshRatePolicyService.mPhysicalDisplayManager.getPhysicalDisplay(physicalDisplayId)) != null && display.isMultiConfig()) {
                activeRefreshRate = display.getSupportedConfigs().get(configId).fps;
                if ("primary".equals(display.getName())) {
                    displayId = 0;
                } else if ("secondary".equals(display.getName())) {
                    displayId = 1;
                }
            }
            if (activeRefreshRate > 0) {
                VSlog.d(VivoRefreshRatePolicyService.TAG, "onModeChanged display=" + displayId + " activeRefreshRate=" + activeRefreshRate);
                VivoRefreshRatePolicyService.this.onActiveRefreshRateChanged(displayId, activeRefreshRate);
            } else {
                VSlog.e(VivoRefreshRatePolicyService.TAG, "onModeChanged::error display=" + displayId + " activeRefreshRate=" + activeRefreshRate);
            }
        }
    }

    private void initDefaultActiveFps() {
        if (mPhysicalDisplayManager != null && GlobalConfigs.IS_SUPPORTED) {
            Iterator<PhysicalDisplay> it = mPhysicalDisplayManager.getPhysicalDisplays().iterator();
            while (it.hasNext()) {
                PhysicalDisplay display = it.next();
                if ("primary".equals(display.getName())) {
                    this.mVivoRrpDisplay[0].setActiveFps(display.getActiveFps());
                } else if (this.mVivoRrpDisplay.length > 1 && "secondary".equals(display.getName())) {
                    this.mVivoRrpDisplay[1].setActiveFps(display.getActiveFps());
                }
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) throws PackageManager.NameNotFoundException {
        int uid;
        try {
            uid = this.mContext.getPackageManager().getPackageUid(name, 0);
        } catch (PackageManager.NameNotFoundException e) {
            VSlog.d(TAG, "Exception " + e + ", uid -1");
            VivoLcmUtils.printStackTrace(e);
            uid = -1;
        }
        if (DBG) {
            VSlog.d(TAG, "onForegroundPackageChanged package=" + name);
        }
        if (this.mRrpHandler != null && this.mRrpConfigState) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 3;
            msg.obj = name;
            this.mRrpHandler.sendMessage(msg);
        }
        if (this.mAppTypeManager != null) {
            this.mAppTypeManager.getAppType(uid, name);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
        if (DBG) {
            VSlog.d(TAG, "onForegroundActivityChanged activity=" + name + " state=" + state);
        }
        if (this.mRrpHandler != null && this.mRrpConfigState) {
            Message msg = this.mRrpHandler.obtainMessage();
            msg.what = 5;
            msg.obj = name;
            msg.arg1 = state;
            this.mRrpHandler.sendMessage(msg);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    public class RrpConfigListUpdateListener extends FileObserver {
        public RrpConfigListUpdateListener(String path) {
            super(path);
        }

        @Override // android.os.FileObserver
        public void onEvent(int event, String path) {
            switch (event) {
                case 2:
                    VSlog.d(VivoRefreshRatePolicyService.TAG, "modify path:" + path);
                    if (VivoRefreshRatePolicyService.this.mRrpHandler != null && VivoRefreshRatePolicyService.this.mRrpConfigState) {
                        Message msg = VivoRefreshRatePolicyService.this.mRrpHandler.obtainMessage();
                        msg.what = 4;
                        VivoRefreshRatePolicyService.this.mRrpHandler.sendMessage(msg);
                        break;
                    }
                    break;
            }
        }
    }

    public void dump(PrintWriter pw) {
        pw.println("");
        pw.println(" ---------- VivoRefreshRatePolicyService ----------- ");
        pw.println("");
        pw.println("Engineer mode: " + mEngineermodeOn);
        pw.println("");
        pw.println("RrpConfig Version: " + mRrpConfigVersion);
        pw.println("");
        pw.println("Debug log state: " + DBG);
        pw.println("");
        pw.println("Dark color mode: " + isAccessiblityDarkColorEnabled());
        pw.println("");
        pw.println("Refresh rate setting (intelligent mode = 1): " + getSettingsRefreshRateMode());
        pw.println("");
        pw.println("Ltpo min fps setting: " + mRrpState);
        pw.println("");
        pw.println("Ltpo config state: " + this.mRrpConfigState);
        pw.println("");
        pw.println("Ltpo min fps enable: " + LcmFeature.mLtpoMinFpsEnable);
        pw.println("");
        for (int i = 0; i < this.mVivoRrpDisplay.length; i++) {
            this.mVivoRrpDisplay[i].dump(pw);
        }
        pw.println("");
        pw.println(" ---------- dump end ----------");
        pw.println("");
    }

    public RrpConfigList getRrpConfigList() {
        return this.mRrpConfigList;
    }
}
