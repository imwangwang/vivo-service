package com.android.server.display.brightness.dc;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.provider.Settings;
import com.android.server.FgThread;
import com.android.server.display.brightness.dc.DcLimitList;
import com.android.server.display.color.ColorDisplayService;
import com.android.server.display.color.TintController;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.color.colormanager.VivoColorTemperatureController;
import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.callback.IPowerStateCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoPowerState;
import com.android.server.display.fps.ltpo.VivoRefreshRatePolicyService;
import com.vivo.services.rms.ProcessList;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLcmDcManager extends Binder implements IDcCallback, PackageActivityListener, IPowerStateCallback, IBrightnessCallback {
    private static final int ENTER_HDR_TRANSACTION = 1000;
    private static final int ENTER_XDR_TRANSACTION = 1002;
    private static final int EXIT_HDR_TRANSACTION = 1001;
    private static final int EXIT_XDR_TRANSACTION = 1003;
    private static final int MSG_ACTIVITY_CHANGE = 3;
    private static final int MSG_INIT_DC_LIST = 0;
    private static final int MSG_UPDATE_DC_LIST = 1;
    private static final int POWER_STATE_FINISH_SLEEP = 4;
    private static final int POWER_STATE_FINISH_WAKE_UP = 2;
    private static final int POWER_STATE_START_SLEEP = 3;
    private static final int POWER_STATE_START_UNKNOW = 0;
    private static final int POWER_STATE_START_WAKE_UP = 1;
    private static final String SPLIT_ACTIVITY_NAME = "com.vivo.smartmultiwindow";
    static final String TAG = "VivoLcmDcManager";
    public static final String VIVO_DARK_COLOR = "vivo_nightmode_used";
    public static final String VIVO_DARK_COLOR_FOR_VOS = "vos_nightmode_state";
    private static final String VIVO_DC_DIMMING_ACTIVE = "vivo_dc_dimming_active";
    public static final String VIVO_DC_DIMMING_SET = "vivo_dc_dimming_enabled";
    private static final String VIVO_DISPLAY_INVERSION = "accessibility_display_inversion_enabled";
    public static final String VIVO_ITHEME_DC_LIMIT = "vivo_itheme_dc_limit_used";
    public static final String VIVO_LIGHT_MATRIX_ENABLED = "vivo_light_matrix_enabled";
    public static final String VIVO_SET_LIGHT_MATRIX = "vivo_set_light_matrix";
    private ApplicationPackageObserver mAppObserver;
    private ColorDisplayService mColorDisplayService;
    public ColorModeChangedListener mColorModeListener;
    private final Context mContext;
    private VivoDcIris mDcIris;
    private DcLayer mDcLayer;
    private DcLimitList mDcLimitList;
    private LightColorMatrix mDcTint;
    private Handler mHandler;
    private Binder mHdrBinder;
    private LcdLightColorMatrix mLcdTint;
    private LightColorMatrix mLmTint;
    private boolean mSupportLcdLm;
    private boolean mSupportLm;
    private IThemeReceiver mThemeReceiver;
    private VivoColorManagerService mVivoColorManager;
    private Binder mXdrBinder;
    private static boolean DBG = LcmProperty.getBoolean(LcmProperty.DC_DEBUG);
    public static final boolean mIsVos = "vos".equals(LcmContext.mOsName);
    private static VivoLcmDcManager mLmControl = null;
    private static Object mPowerScreenLock = new Object();
    private static int mPowerState = 0;
    private static boolean mPowerScreenOn = true;
    private static Object mSplitLock = new Object();
    private static boolean mFirstBrightness = true;
    public static String DATA_THEME_PATH = "/data/bbkcore/theme/";
    private final boolean mSupportDc = LcmFeature.mSupportDc;
    private final boolean mSupportDcIris = LcmFeature.mSupportDcIris;
    private final boolean mSupportDcMatrix = LcmFeature.mSupportDcMatrix;
    private final boolean mSupportDcLayer = LcmFeature.mSupportDcLayer;
    private final boolean mDcHdrLimit = LcmFeature.mDcHdrLimit;
    private final boolean mAppDcLimit = LcmFeature.mAppDcLimit;
    private final boolean mThemeLimit = LcmFeature.mThemeLimit;
    private final boolean mSupportDcNightModeExclusion = LcmFeature.mSupportDcNightModeExclusion;
    private final boolean mSupportXdrVideo = LcmFeature.mSupportXdrVideo;
    private ContentObserver mContentObserver = null;
    private boolean mFirstTime = true;
    private Object mLock = new Object();
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private boolean mDcEnable = false;
    private boolean mLmDebug = false;
    private int mCurBrightness = -1;
    private int mLastBrightnessBeforeSleep = -1;
    private boolean mInvertColorDirty = false;
    private boolean mDcLimit = false;
    private boolean mSplitMode = false;
    private final Object mActivityDcListLock = new Object();
    private volatile HashMap<String, Integer> mActivityDcListMap = null;
    private Handler mLmHandler = new LmHandler(FgThread.get().getLooper());
    private final IBinder.DeathRecipient mHdrBinderDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.display.brightness.dc.VivoLcmDcManager.3
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VivoLcmDcManager.this.mHdrBinder.unlinkToDeath(this, 0);
            VivoLcmDcManager.this.mHdrBinder = null;
            VivoLcmDcManager.this.restoreDc();
        }
    };
    private final IBinder.DeathRecipient mXdrBinderDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.display.brightness.dc.VivoLcmDcManager.4
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VivoLcmDcManager.this.mXdrBinder.unlinkToDeath(this, 0);
            VivoLcmDcManager.this.mXdrBinder = null;
            VivoLcmDcManager.this.restoreDc();
        }
    };

    private VivoLcmDcManager(VivoColorManagerService colorManager, ColorDisplayService colorDisplayService, Context context) {
        this.mSupportLm = LcmFeature.mSupportLm;
        this.mSupportLcdLm = LcmFeature.mSupportLcdLm;
        this.mHdrBinder = null;
        this.mXdrBinder = null;
        this.mVivoColorManager = null;
        this.mAppObserver = null;
        this.mDcLimitList = null;
        this.mDcIris = null;
        this.mVivoColorManager = colorManager;
        this.mContext = context;
        this.mColorDisplayService = colorDisplayService;
        VivoBrightness.registerBrightnessListener(this);
        if (this.mSupportDcMatrix) {
            this.mDcTint = new LightColorMatrix(401, colorManager, colorDisplayService);
            VSlog.d(TAG, "Support dc matrix");
        }
        boolean isLcd = "tft".equals(LcmProperty.getString(LcmProperty.PANEL_TYPE));
        if (isLcd) {
            if (this.mSupportLm) {
                if (!this.mSupportLcdLm) {
                    this.mSupportLcdLm = true;
                    VSlog.d(TAG, "Support Dark reader mode");
                }
                this.mSupportLm = false;
            }
            if (this.mSupportLcdLm) {
                this.mLcdTint = LcdLightColorMatrix.getInstance(400, colorDisplayService);
                VSlog.d(TAG, "Support lcd light matrix");
            }
        } else if (this.mSupportLm) {
            this.mLmTint = new LightColorMatrix(400, colorManager, colorDisplayService);
            VSlog.d(TAG, "Support oled light matrix");
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer = new DcLayer(context);
            VSlog.d(TAG, "Support dc layer");
        }
        if (LcmFeature.mSupportDcIris) {
            this.mDcIris = VivoDcIris.getInstance(context);
        }
        if (this.mDcHdrLimit) {
            this.mHdrBinder = new HdrBinder();
            if (this.mHdrBinder != null) {
                this.mHdrBinder.linkToDeath(this.mHdrBinderDeathRecipient, 0);
                setHdrBinderForSf();
            }
        }
        if (this.mSupportXdrVideo && this.mSupportDc) {
            this.mXdrBinder = new xdrBinder();
            if (this.mXdrBinder != null) {
                this.mXdrBinder.linkToDeath(this.mXdrBinderDeathRecipient, 0);
                setXdrBinderForSf();
            }
        }
        if (this.mAppDcLimit) {
            this.mAppObserver = ApplicationPackageObserver.getInstance(context);
            this.mAppObserver.registerListener(this);
            this.mHandler = new DcHandler(FgThread.get().getLooper());
            this.mDcLimitList = DcLimitList.getInstance(context);
            this.mDcLimitList.setDcLimitListUpdataeListener(new DcLimitList.DcLimitListUpdataeListener() { // from class: com.android.server.display.brightness.dc.VivoLcmDcManager.1
                @Override // com.android.server.display.brightness.dc.DcLimitList.DcLimitListUpdataeListener
                public void updateDcLimitList(HashMap<String, Integer> hashMap) {
                    Message msg = VivoLcmDcManager.this.mHandler.obtainMessage();
                    msg.what = 1;
                    msg.obj = hashMap;
                    VivoLcmDcManager.this.mHandler.sendMessage(msg);
                }
            });
            this.mHandler.sendEmptyMessage(0);
        }
        VivoPowerState.getInstance(context);
        VivoPowerState.registerPowerListener(this);
        this.mColorModeListener = new ColorModeChangedListener();
        VivoColorModeController colorModeController = VivoColorModeController.getInstance(colorDisplayService, context);
        colorModeController.setOnColorModeChangedListener(this.mColorModeListener);
    }

    public static synchronized VivoLcmDcManager getInstance(VivoColorManagerService colorManager, ColorDisplayService colorDisplayService, Context context) {
        if (mLmControl == null) {
            mLmControl = new VivoLcmDcManager(colorManager, colorDisplayService, context);
        }
        return mLmControl;
    }

    public static synchronized VivoLcmDcManager getExistInstance() {
        return mLmControl;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onStartUser(int userHandle) {
        VSlog.d(TAG, "onStartUser: userHandle=" + userHandle);
        if (userHandle == 999) {
            return;
        }
        if (this.mSupportDcMatrix) {
            this.mDcTint.onStartUser(userHandle);
        }
        if (this.mSupportLm) {
            this.mLmTint.onStartUser(userHandle);
        }
        if (this.mSupportLcdLm && this.mLcdTint != null) {
            this.mLcdTint.onStartUser(userHandle);
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer.onStartUser(userHandle);
        }
        if (this.mFirstTime) {
            setUserHandle(userHandle);
            initDefaultStatus();
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onSetUser(int userHandle) {
        if (this.mSupportDcMatrix) {
            this.mDcTint.onSetUser(userHandle);
        }
        if (this.mSupportLm) {
            this.mLmTint.onSetUser(userHandle);
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer.onSetUser(userHandle);
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setUp(final int userHandle) {
        setUserHandle(userHandle);
        VSlog.d(TAG, "setUp userHandle=" + userHandle + " mSupportDcMatrix=" + this.mSupportDcMatrix + " mSupportLm=" + this.mSupportLm + "mSupportLcdLm=" + this.mSupportLcdLm);
        if (this.mFirstTime) {
            this.mFirstTime = false;
        } else {
            initDefaultStatus();
        }
        if (this.mContentObserver == null) {
            this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.brightness.dc.VivoLcmDcManager.2
                /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
                /* JADX WARN: Removed duplicated region for block: B:29:0x0070  */
                @Override // android.database.ContentObserver
                /*
                    Code decompiled incorrectly, please refer to instructions dump.
                    To view partially-correct code enable 'Show inconsistent code' option in preferences
                */
                public void onChange(boolean r5, android.net.Uri r6) throws java.lang.NumberFormatException {
                    /*
                        r4 = this;
                        super.onChange(r5, r6)
                        if (r6 != 0) goto L7
                        r0 = 0
                        goto Lb
                    L7:
                        java.lang.String r0 = r6.getLastPathSegment()
                    Lb:
                        java.lang.StringBuilder r1 = new java.lang.StringBuilder
                        r1.<init>()
                        java.lang.String r2 = "onChange: setting="
                        java.lang.StringBuilder r1 = r1.append(r2)
                        java.lang.StringBuilder r1 = r1.append(r0)
                        java.lang.String r1 = r1.toString()
                        java.lang.String r2 = "VivoLcmDcManager"
                        vivo.util.VSlog.d(r2, r1)
                        if (r0 == 0) goto Lba
                        int r1 = r0.hashCode()
                        java.lang.String r2 = "vivo_set_light_matrix"
                        switch(r1) {
                            case -1395004363: goto L65;
                            case -1291154694: goto L5d;
                            case 252330130: goto L52;
                            case 807527615: goto L47;
                            case 811641768: goto L3c;
                            case 1888121780: goto L31;
                            default: goto L30;
                        }
                    L30:
                        goto L70
                    L31:
                        java.lang.String r1 = "vivo_nightmode_used"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L30
                        r1 = 0
                        goto L71
                    L3c:
                        java.lang.String r1 = "vos_nightmode_state"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L30
                        r1 = 1
                        goto L71
                    L47:
                        java.lang.String r1 = "vivo_light_matrix_enabled"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L30
                        r1 = 4
                        goto L71
                    L52:
                        java.lang.String r1 = "vivo_dc_dimming_enabled"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L30
                        r1 = 3
                        goto L71
                    L5d:
                        boolean r1 = r0.equals(r2)
                        if (r1 == 0) goto L30
                        r1 = 5
                        goto L71
                    L65:
                        java.lang.String r1 = "vivo_itheme_dc_limit_used"
                        boolean r1 = r0.equals(r1)
                        if (r1 == 0) goto L30
                        r1 = 2
                        goto L71
                    L70:
                        r1 = -1
                    L71:
                        switch(r1) {
                            case 0: goto L91;
                            case 1: goto L91;
                            case 2: goto L91;
                            case 3: goto L91;
                            case 4: goto L8b;
                            case 5: goto L75;
                            default: goto L74;
                        }
                    L74:
                        goto Lba
                    L75:
                        com.android.server.display.brightness.dc.VivoLcmDcManager r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.this
                        android.content.Context r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.m930$$Nest$fgetmContext(r1)
                        android.content.ContentResolver r1 = r1.getContentResolver()
                        int r3 = r3
                        java.lang.String r1 = android.provider.Settings.System.getStringForUser(r1, r2, r3)
                        com.android.server.display.brightness.dc.VivoLcmDcManager r2 = com.android.server.display.brightness.dc.VivoLcmDcManager.this
                        com.android.server.display.brightness.dc.VivoLcmDcManager.m948$$Nest$monSetLmChanged(r2, r1)
                        goto Lba
                    L8b:
                        com.android.server.display.brightness.dc.VivoLcmDcManager r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.this
                        com.android.server.display.brightness.dc.VivoLcmDcManager.m947$$Nest$monLmChanged(r1)
                        goto Lba
                    L91:
                        com.android.server.display.brightness.dc.VivoLcmDcManager r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.this
                        boolean r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.m935$$Nest$fgetmSupportDcIris(r1)
                        if (r1 == 0) goto L9f
                        com.android.server.display.brightness.dc.VivoLcmDcManager r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.this
                        com.android.server.display.brightness.dc.VivoLcmDcManager.m944$$Nest$monDcIrisChanged(r1)
                        goto Lba
                    L9f:
                        com.android.server.display.brightness.dc.VivoLcmDcManager r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.this
                        boolean r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.m937$$Nest$fgetmSupportDcMatrix(r1)
                        if (r1 == 0) goto Lad
                        com.android.server.display.brightness.dc.VivoLcmDcManager r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.this
                        com.android.server.display.brightness.dc.VivoLcmDcManager.m943$$Nest$monDcChanged(r1)
                        goto Lba
                    Lad:
                        com.android.server.display.brightness.dc.VivoLcmDcManager r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.this
                        boolean r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.m936$$Nest$fgetmSupportDcLayer(r1)
                        if (r1 == 0) goto Lba
                        com.android.server.display.brightness.dc.VivoLcmDcManager r1 = com.android.server.display.brightness.dc.VivoLcmDcManager.this
                        com.android.server.display.brightness.dc.VivoLcmDcManager.m945$$Nest$monDcStateChanged(r1)
                    Lba:
                        return
                    */
                    throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.brightness.dc.VivoLcmDcManager.AnonymousClass2.onChange(boolean, android.net.Uri):void");
                }
            };
        }
        ContentResolver cr = this.mContext.getContentResolver();
        if (this.mSupportDcMatrix || this.mSupportDcLayer || this.mSupportDcIris) {
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_DC_DIMMING_SET), false, this.mContentObserver, userHandle);
            if (this.mSupportDcNightModeExclusion) {
                if (mIsVos) {
                    cr.registerContentObserver(Settings.System.getUriFor(VIVO_DARK_COLOR_FOR_VOS), false, this.mContentObserver, userHandle);
                } else {
                    cr.registerContentObserver(Settings.System.getUriFor(VIVO_DARK_COLOR), false, this.mContentObserver, userHandle);
                }
            }
            if (this.mThemeLimit) {
                cr.registerContentObserver(Settings.System.getUriFor(VIVO_ITHEME_DC_LIMIT), false, this.mContentObserver, this.mCurrentUser);
                registThemeReceiver();
            }
        }
        if (this.mSupportLm) {
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_LIGHT_MATRIX_ENABLED), false, this.mContentObserver, userHandle);
        }
        if (this.mSupportDcMatrix || this.mSupportLm) {
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_SET_LIGHT_MATRIX), false, this.mContentObserver, userHandle);
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void tearDown() {
        VSlog.d(TAG, "tearDown: currentUser=" + getUserHandle());
        if (this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
        }
        if (this.mSupportDcMatrix) {
            this.mDcTint.tearDown();
        }
        if (this.mSupportLm) {
            this.mLmTint.tearDown();
        }
        if (this.mSupportLcdLm && this.mLcdTint != null) {
            this.mLcdTint.tearDown();
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer.tearDown();
        }
        if (this.mDcIris != null) {
            this.mDcIris.tearDown();
        }
        if (this.mThemeLimit) {
            unregistThemeReceiver();
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onScreenOn() {
        if (this.mSupportDcMatrix) {
            this.mDcTint.onScreenOn();
        }
        if (this.mSupportLm) {
            this.mLmTint.onScreenOn();
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer.onScreenOn();
        }
        if (this.mDcIris != null) {
            this.mDcIris.onScreenOn();
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onScreenOff() {
        if (this.mSupportDcMatrix) {
            this.mDcTint.onScreenOff();
        }
        if (this.mSupportLm) {
            this.mLmTint.onScreenOff();
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer.onScreenOff();
        }
        if (this.mDcIris != null) {
            this.mDcIris.onScreenOff();
        }
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOn() {
        onScreenOn();
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onPowerOff() {
        onScreenOff();
    }

    @Override // com.android.server.display.common.callback.IPowerStateCallback
    public void onScreenStatusChanged(Context context, Intent intent) {
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onBrightnessChanged(int display, int brightness) {
        if (brightness == 0) {
            setLastBrightnessBeforeSleep(getBrightness());
        }
        setBrightness(brightness);
        if (!this.mSupportDcLayer || !getDcEnable()) {
            if (this.mSupportDcMatrix) {
                this.mDcTint.onBrightnessChanged(display, brightness);
            }
            if (this.mSupportLm) {
                this.mLmTint.onBrightnessChanged(display, brightness);
            }
        }
        if (this.mDcIris != null) {
            this.mDcIris.onBrightnessChanged(brightness);
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer.onBrightnessChanged(display, brightness);
        }
        if (this.mSupportLcdLm && this.mLcdTint != null) {
            this.mLcdTint.onBrightnessChanged(display, brightness);
        }
    }

    @Override // com.android.server.display.common.callback.IBrightnessCallback
    public void onBrightnessNitChanged(int display, double brightnessNit) {
    }

    public boolean onInversionChanged() {
        VSlog.d(TAG, "onInversionChanged");
        setInvertColorDirty(false);
        if (this.mSupportDcMatrix) {
            onDcChanged(true);
        } else if (this.mSupportDcLayer) {
            onDcStateChanged(true);
        }
        if (this.mSupportLm) {
            onLmChanged(true);
        }
        if (this.mSupportLcdLm && this.mLcdTint != null) {
            onInversionColorChangedForLcd();
            return false;
        }
        if (!getInvertColorDirty()) {
            setInvertColorMatrix();
        }
        return true;
    }

    public void onColorModeChanged(int colorMode) {
        if (this.mSupportLcdLm && this.mLcdTint != null) {
            int settingMode = Settings.System.getIntForUser(this.mContext.getContentResolver(), VivoColorTemperatureController.VIVO_DISPLAY_COLOR_MODE_SETTING, -1, -2);
            this.mLcdTint.onColorModeChanged(settingMode);
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setFeatureEnable(boolean isFeatureEnable) {
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public boolean isFeatureEnable() {
        return false;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public int getLightBound() {
        return 0;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:37:0x0072  */
    @Override // com.android.server.display.brightness.dc.IDcCallback
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int onCommand(java.lang.String r7, com.android.server.display.brightness.dc.DcShellCommand r8) {
        /*
            r6 = this;
            r0 = -1
            java.lang.String r1 = "VivoLcmDcManager"
            r2 = -1
            if (r8 != 0) goto Ld
            java.lang.String r3 = "shell is null"
            vivo.util.VSlog.e(r1, r3)
            return r2
        Ld:
            boolean r3 = r6.mSupportDcMatrix
            if (r3 == 0) goto L17
            com.android.server.display.brightness.dc.LightColorMatrix r3 = r6.mDcTint
            int r0 = r3.onCommand(r7, r8)
        L17:
            if (r0 >= 0) goto L23
            boolean r3 = r6.mSupportLm
            if (r3 == 0) goto L23
            com.android.server.display.brightness.dc.LightColorMatrix r3 = r6.mLmTint
            int r0 = r3.onCommand(r7, r8)
        L23:
            if (r0 >= 0) goto L2f
            boolean r3 = r6.mSupportDcLayer
            if (r3 == 0) goto L2f
            com.android.server.display.brightness.dc.DcLayer r3 = r6.mDcLayer
            int r0 = r3.onCommand(r7, r8)
        L2f:
            r3 = 0
            if (r0 >= 0) goto L98
            int r4 = r7.hashCode()
            r5 = 1
            switch(r4) {
                case -959676593: goto L67;
                case -905836852: goto L5c;
                case -699268452: goto L51;
                case 366823057: goto L46;
                case 1767515034: goto L3b;
                default: goto L3a;
            }
        L3a:
            goto L72
        L3b:
            java.lang.String r4 = "dc-disable"
            boolean r4 = r7.equals(r4)
            if (r4 == 0) goto L3a
            r4 = 4
            goto L73
        L46:
            java.lang.String r4 = "dc-enable"
            boolean r4 = r7.equals(r4)
            if (r4 == 0) goto L3a
            r4 = 3
            goto L73
        L51:
            java.lang.String r4 = "lm-disable"
            boolean r4 = r7.equals(r4)
            if (r4 == 0) goto L3a
            r4 = r5
            goto L73
        L5c:
            java.lang.String r4 = "set-lm"
            boolean r4 = r7.equals(r4)
            if (r4 == 0) goto L3a
            r4 = 2
            goto L73
        L67:
            java.lang.String r4 = "lm-enable"
            boolean r4 = r7.equals(r4)
            if (r4 == 0) goto L3a
            r4 = r3
            goto L73
        L72:
            r4 = r2
        L73:
            switch(r4) {
                case 0: goto L94;
                case 1: goto L90;
                case 2: goto L7f;
                case 3: goto L7b;
                case 4: goto L77;
                default: goto L76;
            }
        L76:
            return r2
        L77:
            r6.setDcEnabled(r3)
            goto L98
        L7b:
            r6.setDcEnabled(r5)
            goto L98
        L7f:
            java.lang.String r3 = r8.getNextArg()
            if (r3 != 0) goto L8b
            java.lang.String r4 = "Error: light factor specified"
            vivo.util.VSlog.e(r1, r4)
            return r2
        L8b:
            int r1 = r6.onSetLmChanged(r3)
            return r1
        L90:
            r6.setLmEnabled(r3)
            goto L98
        L94:
            r6.setLmEnabled(r5)
        L98:
            return r3
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.brightness.dc.VivoLcmDcManager.onCommand(java.lang.String, com.android.server.display.brightness.dc.DcShellCommand):int");
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void onHelp(PrintWriter pw) {
        pw.println("Dc Shell manager commands:");
        pw.println("  help");
        pw.println("    Print this help text.");
        pw.println();
        pw.println("  lm-enable");
        pw.println("    Enable light matrix featur.");
        pw.println("  lm-disable");
        pw.println("    Disable light matrix feature.");
        pw.println("  set-lm");
        pw.println("    set light matrix factor for debug. (1-1000)");
        pw.println("  dc-enable");
        pw.println("    Disable dc feature.");
        pw.println("  dc-disable");
        pw.println("    Enable dc feature.");
        pw.println();
        if (this.mSupportDcMatrix) {
            this.mDcTint.onHelp(pw);
        }
        if (this.mSupportLm) {
            this.mLmTint.onHelp(pw);
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer.onHelp(pw);
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void dump(PrintWriter pw) {
        long token = Binder.clearCallingIdentity();
        try {
            dumpInternal(pw);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private final class LmHandler extends Handler {
        public LmHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 3:
                    if (VivoLcmDcManager.DBG) {
                        VSlog.d(VivoLcmDcManager.TAG, "handle MSG_ACTIVITY_CHANGE");
                    }
                    VivoLcmDcManager.this.handleActivityChange(msg);
                    break;
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        VSlog.d(TAG, "onForegroundPackageChanged package=" + name);
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
        if (DBG) {
            VSlog.d(TAG, "onForegroundActivityChanged activity=" + name + " state=" + state);
        }
        Message message = this.mLmHandler.obtainMessage();
        message.obj = name;
        message.what = 3;
        this.mLmHandler.sendMessage(message);
    }

    void handleActivityChange(Message msg) {
        String name = (String) msg.obj;
        if (name == null) {
            return;
        }
        if (!this.mAppDcLimit || name.contains("com.vivo.smartmultiwindow")) {
            VSlog.d(TAG, "onForegroundActivityChanged split mode");
            return;
        }
        synchronized (this.mActivityDcListLock) {
            if (getDcLimit() && this.mActivityDcListMap != null) {
                for (String key : this.mActivityDcListMap.keySet()) {
                    Integer dcLimit = this.mActivityDcListMap.get(key);
                    if (dcLimit.intValue() == 1 && this.mAppObserver.isActivityInSplitMode(key)) {
                        if (DBG) {
                            VSlog.d(TAG, "handleActivityChange isActivityInSplitMode");
                        }
                        return;
                    }
                }
            }
            if (this.mActivityDcListMap != null && this.mActivityDcListMap.containsKey(name) && this.mActivityDcListMap.get(name).intValue() == 1) {
                boolean dc_diming_enable_state = isAccessiblityDcEnabled();
                if (dc_diming_enable_state) {
                    if (DBG) {
                        VSlog.d(TAG, "handleActivityChange forceDisableDc");
                    }
                    forceDisableDc();
                }
            } else {
                boolean dc_diming_enable_state2 = getDcLimit();
                if (dc_diming_enable_state2) {
                    if (DBG) {
                        VSlog.d(TAG, "handleActivityChange restoreDc");
                    }
                    restoreDc();
                }
            }
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
        VSlog.d(TAG, "onSplitModeChanged isSplitMode=" + isSplitMode + " getForegroundActivityName=" + this.mAppObserver.getForegroundActivityName());
        setSplitMode(isSplitMode);
        if (!isSplitMode && getDcLimit()) {
            String activityName = this.mAppObserver.getForegroundActivityName();
            synchronized (this.mActivityDcListLock) {
                if (this.mActivityDcListMap == null || activityName == null || !this.mActivityDcListMap.containsKey(activityName) || this.mActivityDcListMap.get(activityName).intValue() != 1) {
                    restoreDc();
                }
            }
        }
    }

    private void setSplitMode(boolean isSplitMode) {
        synchronized (mSplitLock) {
            this.mSplitMode = isSplitMode;
        }
    }

    private boolean getSplitMode() {
        boolean z;
        synchronized (mSplitLock) {
            z = this.mSplitMode;
        }
        return z;
    }

    private void updateDcState() {
        synchronized (mPowerScreenLock) {
            if (getBrightness() > 0 && mPowerScreenOn) {
                if (this.mSupportDcLayer) {
                    onDcStateChanged();
                } else if (this.mSupportDcMatrix) {
                    onDcChanged();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void forceDisableDc() {
        if (!getDcLimit()) {
            setDcLimit(true);
            updateDcState();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void restoreDc() {
        if (getDcLimit()) {
            setDcLimit(false);
            updateDcState();
        }
    }

    class IThemeReceiver extends BroadcastReceiver {
        IThemeReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            VSlog.d(VivoLcmDcManager.TAG, "receive1: " + action);
            if ("intent.action.theme.changed".equals(action)) {
                VSlog.d(VivoLcmDcManager.TAG, "receive: " + action);
                if (VivoLcmDcManager.isWholeTheme()) {
                    VSlog.d(VivoLcmDcManager.TAG, "is whole theme");
                } else {
                    VSlog.d(VivoLcmDcManager.TAG, "is no whole theme");
                }
                if (VivoLcmDcManager.this.mDcTint != null) {
                    VivoLcmDcManager.this.onDcChanged();
                } else if (VivoLcmDcManager.this.mSupportDcLayer) {
                    VivoLcmDcManager.this.onDcStateChanged(false);
                }
            }
        }
    }

    private void registThemeReceiver() {
        VSlog.d(TAG, "registThemeReceiver");
        this.mThemeReceiver = new IThemeReceiver();
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("intent.action.theme.changed");
        this.mContext.registerReceiver(this.mThemeReceiver, intentFilter, 2);
    }

    private void unregistThemeReceiver() {
        if (this.mThemeReceiver != null) {
            this.mContext.unregisterReceiver(this.mThemeReceiver);
        }
    }

    public static boolean isWholeTheme() {
        boolean ret = false;
        File file = new File(DATA_THEME_PATH + File.separator + "vivo");
        if (file.exists()) {
            ret = true;
        }
        VSlog.d(TAG, "isWholeTheme=" + ret);
        return ret;
    }

    public int handleShellCommand(FileDescriptor in, FileDescriptor out, FileDescriptor err, String[] args) {
        return new DcShellCommand(this).exec(this, in, out, err, args);
    }

    public static void onStartedWakingUp(int why) {
        VSlog.d(TAG, "onStartedWakingUp: why=" + why);
        synchronized (mPowerScreenLock) {
            mPowerState = 1;
            mPowerScreenOn = true;
        }
    }

    public static void onFinishedWakingUp() {
        VSlog.d(TAG, "onFinishedWakingUp");
        synchronized (mPowerScreenLock) {
            mPowerState = 2;
        }
    }

    public static void onStartedGoingToSleep(int why) {
        VSlog.d(TAG, "onStartedGoingToSleep: why=" + why);
        synchronized (mPowerScreenLock) {
            mPowerState = 3;
            mPowerScreenOn = false;
        }
    }

    public static void onFinishedGoingToSleep(int why) {
        VSlog.d(TAG, "onFinishedGoingToSleep: why=" + why);
        synchronized (mPowerScreenLock) {
            mPowerState = 4;
        }
    }

    public TintController getLightTintController(int level) {
        if (level == 400) {
            if (this.mSupportLm) {
                return this.mLmTint;
            }
            return this.mLcdTint;
        }
        if (level == 401) {
            return this.mDcTint;
        }
        VSlog.e(TAG, "leve is invalid=" + level);
        return null;
    }

    public void onAutoBrightness(int lcmBrightness) {
        VSlog.d(TAG, "onAutoBrightness lcmBrightness=" + lcmBrightness);
        if (lcmBrightness != 0) {
            VSlog.d(TAG, "get auto brightness=" + lcmBrightness + " ahead.");
            onBrightnessChanged(0, lcmBrightness);
        }
    }

    public void notifyUdSnapshot() {
        int curBrightness = getBrightness();
        int lastBrightnessBeforeSleep = getLastBrightnessBeforeSleep();
        VSlog.d(TAG, "notifyUdSnapshot curBrightness=" + curBrightness + " lastBrightnessBeforeSleep=" + lastBrightnessBeforeSleep);
        if (curBrightness == 0 && lastBrightnessBeforeSleep > 0) {
            onBrightnessChanged(0, lastBrightnessBeforeSleep);
        }
    }

    private void initDefaultStatus() {
        int userHandle;
        synchronized (this.mLock) {
            this.mDcEnable = false;
            this.mLastBrightnessBeforeSleep = -1;
            userHandle = this.mCurrentUser;
            this.mDcLimit = false;
        }
        if (this.mSupportDcMatrix) {
            this.mDcTint.onSetUser(userHandle);
            this.mDcTint.setBrightness(getBrightness());
            this.mDcTint.setUp(this.mContext, false);
        }
        if (this.mSupportLm) {
            this.mLmTint.onSetUser(userHandle);
            this.mLmTint.setBrightness(getBrightness());
            this.mLmTint.setUp(this.mContext, false);
        }
        if (this.mSupportLcdLm && this.mLcdTint != null) {
            this.mLcdTint.onSetUser(userHandle);
            this.mLcdTint.setBrightness(getBrightness());
            this.mLcdTint.setUp(this.mContext, false);
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer.onSetUser(userHandle);
            this.mDcLayer.setBrightness(getBrightness());
            this.mDcLayer.setUp(userHandle);
            onDcStateChanged();
        }
        if (this.mSupportDcMatrix) {
            onDcChanged();
        }
        if (this.mSupportLm) {
            onLmChanged();
        }
        if (this.mDcIris != null) {
            onDcIrisChanged();
        }
    }

    private void dumpInternal(PrintWriter pw) {
        pw.println("********************* VIVO LCM DC MANAGER *********************");
        pw.println("Feature:");
        pw.println("    FEATURE_DC_DIMING: " + this.mSupportDc);
        if (this.mSupportDcMatrix) {
            pw.println("            DC VERSION: v2.0");
        } else {
            pw.println("            DC VERSION: v1.0");
        }
        if (this.mDcHdrLimit) {
            pw.println("            HDR LIMIT: true");
        } else {
            pw.println("            HDR LIMIT: false");
        }
        pw.println("    FEATURE_LIGHT_MATRIX: " + this.mSupportLm);
        pw.println("Settings:");
        pw.println("    vivo_dc_dimming_enabled: " + isAccessiblityDcEnabled());
        pw.println("    vivo_light_matrix_enabled: " + isAccessiblityLightMatrixEnabled());
        pw.println("    accessibility_display_inversion_enabled: " + isAccessiblityInversionEnabled());
        pw.println("    Dc limit activity: ");
        synchronized (this.mActivityDcListLock) {
            if (this.mActivityDcListMap != null && !this.mActivityDcListMap.isEmpty()) {
                for (Map.Entry<String, Integer> entry : this.mActivityDcListMap.entrySet()) {
                    pw.println("        " + entry.getKey() + ", " + entry.getValue());
                }
            }
        }
        if (this.mSupportDcMatrix) {
            this.mDcTint.dump(pw);
        }
        if (this.mSupportLm) {
            this.mLmTint.dump(pw);
        }
        if (this.mSupportDcLayer) {
            this.mDcLayer.dump(pw);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDcStateChanged() {
        onDcStateChanged(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public synchronized void onDcStateChanged(boolean bInversion) {
        boolean dc_diming_enable_state = isAccessiblityDcEnabled();
        boolean display_inversion_state = isAccessiblityInversionEnabled();
        boolean nightmode_state = isAccessiblityDarkColorEnabled();
        boolean final_dc_state = false;
        boolean original_dc_state = this.mDcLayer.isFeatureEnable();
        int userHandle = getUserHandle();
        int curBrightness = getBrightness();
        if (this.mSupportDcNightModeExclusion) {
            if (nightmode_state) {
                if (dc_diming_enable_state) {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_SET, 0, userHandle);
                    dc_diming_enable_state = false;
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_ACTIVE, 1, userHandle);
                }
            } else {
                int dimming_active_state = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_ACTIVE, 0, userHandle);
                if (dimming_active_state == 1 && !dc_diming_enable_state) {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_SET, 1, userHandle);
                    dc_diming_enable_state = true;
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_ACTIVE, 0, userHandle);
                }
            }
        }
        VSlog.d(TAG, "Setting dcdiming original state=" + original_dc_state + " dc_diming_enable_state=" + dc_diming_enable_state + " display_inversion_state=" + display_inversion_state + " mSupportDcNightModeExclusion=" + this.mSupportDcNightModeExclusion + " nightmode_state=" + nightmode_state + " mThemeLimit=" + this.mThemeLimit);
        if (dc_diming_enable_state && !display_inversion_state && ((!this.mSupportDcNightModeExclusion || !nightmode_state) && ((!this.mThemeLimit || !isWholeTheme()) && !getDcLimit()))) {
            final_dc_state = true;
        }
        VSlog.d(TAG, "Setting dcdiming state from " + original_dc_state + " to " + final_dc_state);
        if (original_dc_state != final_dc_state) {
            if (this.mSupportLm) {
                VSlog.d(TAG, " mLightMartrixEnable=" + this.mLmTint.isActivated());
            }
            VivoRefreshRatePolicyService bVivoRefreshRatePolicyService = VivoRefreshRatePolicyService.getExistInstance();
            if (bVivoRefreshRatePolicyService != null && LcmFeature.mDcFpsLimit) {
                bVivoRefreshRatePolicyService.requestMinFps("120", 1000);
            }
            setDcEnable(final_dc_state);
            boolean bLmEnable = isAccessiblityLightMatrixEnabled();
            if (this.mSupportLm && bLmEnable && this.mLmTint.isAvailableBrightness() && !display_inversion_state && ((!this.mSupportDcNightModeExclusion || !nightmode_state) && (!this.mThemeLimit || !isWholeTheme()))) {
                if (!final_dc_state && !this.mLmTint.isActivated()) {
                    this.mLmTint.endLmAnimator();
                    this.mLmTint.setActivated(true);
                    this.mLmTint.updateDtmColorMatrix();
                    int lightBound = this.mLmTint.getLightBound();
                    VSlog.d(TAG, "dc disable brightnessMatrix");
                    this.mDcLayer.onDisableDcLayer(lightBound, this.mLmTint.getRawMatrix());
                    return;
                }
                if (final_dc_state && this.mLmTint.isActivated()) {
                    this.mLmTint.endLmAnimator();
                    this.mLmTint.getRawMatrix();
                    VSlog.d(TAG, "dc enable brightnessMatrix");
                    this.mDcLayer.onEnableDcLayer(curBrightness, this.mLmTint.getRawMatrix());
                    this.mLmTint.setActivated(false);
                    this.mLmTint.updateDtmColorMatrix();
                    return;
                }
            }
            if (this.mSupportLm && bInversion && curBrightness > 0 && curBrightness <= this.mDcLayer.getLightBound()) {
                if (final_dc_state && !display_inversion_state) {
                    this.mDcLayer.onEnableDcLayerForInvert(curBrightness, this.mLmTint.getRawMatrix());
                    updateInvertColorMatrix();
                    setInvertColorDirty(true);
                    return;
                } else if (!final_dc_state && display_inversion_state) {
                    this.mDcLayer.onDisableDcLayerForInvert(curBrightness, this.mLmTint.getRawMatrix());
                    updateInvertColorMatrix();
                    setInvertColorDirty(true);
                    return;
                }
            }
            this.mDcLayer.setFeatureEnable(final_dc_state);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean onDcIrisChanged() {
        boolean final_dc_state;
        boolean dc_diming_enable_state = isAccessiblityDcEnabled();
        boolean display_inversion_state = isAccessiblityInversionEnabled();
        boolean nightmode_state = isAccessiblityDarkColorEnabled();
        boolean original_dc_sate = this.mDcIris.isFeatureEnable();
        if (this.mSupportDcNightModeExclusion) {
            if (nightmode_state) {
                if (dc_diming_enable_state) {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_SET, 0, this.mCurrentUser);
                    dc_diming_enable_state = false;
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_ACTIVE, 1, this.mCurrentUser);
                }
            } else {
                int dimming_active_state = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_ACTIVE, 0, this.mCurrentUser);
                if (dimming_active_state == 1 && !dc_diming_enable_state) {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_SET, 1, this.mCurrentUser);
                    dc_diming_enable_state = true;
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_ACTIVE, 0, this.mCurrentUser);
                }
            }
        }
        VSlog.d(TAG, "Setting dcdiming original state=" + original_dc_sate + " dc_diming_enable_state=" + dc_diming_enable_state + " display_inversion_state=" + display_inversion_state + " mSupportDcNightModeExclusion=" + this.mSupportDcNightModeExclusion + " nightmode_state=" + nightmode_state);
        if (dc_diming_enable_state && !display_inversion_state && (!this.mSupportDcNightModeExclusion || !nightmode_state)) {
            final_dc_state = true;
        } else {
            final_dc_state = false;
        }
        VSlog.d(TAG, "Setting dcdiming state from " + original_dc_sate + " to " + final_dc_state);
        isAccessiblityLightMatrixEnabled();
        if (original_dc_sate != final_dc_state) {
            if (final_dc_state) {
                this.mDcIris.onEnable();
            } else {
                this.mDcIris.onDisable();
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDcChanged() {
        onDcChanged(false);
    }

    private synchronized void onDcChanged(boolean bInversion) {
        boolean dc_diming_enable_state = isAccessiblityDcEnabled();
        boolean display_inversion_state = isAccessiblityInversionEnabled();
        boolean nightmode_state = isAccessiblityDarkColorEnabled();
        boolean final_dc_state = false;
        boolean original_dc_sate = this.mDcTint.isFeatureEnable();
        int userHandle = getUserHandle();
        if (this.mSupportDcNightModeExclusion) {
            if (nightmode_state) {
                if (dc_diming_enable_state) {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_SET, 0, userHandle);
                    dc_diming_enable_state = false;
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_ACTIVE, 1, userHandle);
                }
            } else {
                int dimming_active_state = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_ACTIVE, 0, userHandle);
                if (dimming_active_state == 1 && !dc_diming_enable_state) {
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_SET, 1, userHandle);
                    dc_diming_enable_state = true;
                    Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_ACTIVE, 0, userHandle);
                }
            }
        }
        VSlog.d(TAG, "Setting dcdiming original state=" + original_dc_sate + " dc_diming_enable_state=" + dc_diming_enable_state + " display_inversion_state=" + display_inversion_state + " mSupportDcNightModeExclusion=" + this.mSupportDcNightModeExclusion + " nightmode_state=" + nightmode_state + " mThemeLimit=" + this.mThemeLimit);
        if (dc_diming_enable_state && !display_inversion_state && ((!this.mSupportDcNightModeExclusion || !nightmode_state) && !getDcLimit() && ((!this.mThemeLimit || !isWholeTheme()) && !getLmDebug()))) {
            final_dc_state = true;
        }
        VSlog.d(TAG, "Setting dcdiming state from " + original_dc_sate + " to " + final_dc_state);
        if (this.mSupportLm) {
            VSlog.d(TAG, "isAvailableBrightness = " + this.mLmTint.isAvailableBrightness());
        }
        if (original_dc_sate != final_dc_state) {
            setDcEnable(final_dc_state);
            boolean bLmEnable = isAccessiblityLightMatrixEnabled();
            if (this.mSupportLm && this.mLmTint.isAvailableBrightness() && !display_inversion_state && bLmEnable) {
                if (final_dc_state) {
                    VSlog.d(TAG, "enable dc");
                    float[] revertMatrix = this.mLmTint.onDisable(false);
                    this.mDcTint.onEnable(revertMatrix);
                } else {
                    VSlog.d(TAG, "disable dc");
                    float[] revertMatrix2 = this.mDcTint.onDisable(false);
                    this.mLmTint.onEnable(revertMatrix2);
                }
            } else if (bInversion && this.mDcTint.isAvailableBrightness()) {
                if (final_dc_state && !display_inversion_state) {
                    this.mDcTint.onDisableInversionColor(null);
                    updateInvertColorMatrix();
                    setInvertColorDirty(true);
                } else if (!final_dc_state && display_inversion_state) {
                    this.mDcTint.onEnableInversionColor();
                    updateInvertColorMatrix();
                    setInvertColorDirty(true);
                }
            } else if (final_dc_state) {
                this.mDcTint.onEnable(null);
                if (this.mLmTint != null) {
                    this.mLmTint.setFeatureEnable(false);
                }
            } else {
                this.mDcTint.onDisable(true);
                if (this.mLmTint != null) {
                    this.mLmTint.setFeatureEnable(true);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onLmChanged() {
        onLmChanged(false);
    }

    private synchronized void onLmChanged(boolean bInversion) {
        boolean bLmEnable;
        boolean bLmEnable2 = isAccessiblityLightMatrixEnabled();
        boolean display_inversion_state = isAccessiblityInversionEnabled();
        if (this.mLmTint == null) {
            return;
        }
        boolean bLmFeatureEnable = this.mLmTint.isFeatureEnable();
        VSlog.d(TAG, "onLmChanged bLmFeatureEnable=" + bLmFeatureEnable + " bLmEnable=" + bLmEnable2 + " mDcEnable=" + getDcEnable());
        if (!getDcEnable() && this.mSupportLm) {
            if (bLmEnable2 && !display_inversion_state && !getLmDebug()) {
                bLmEnable = true;
            } else {
                bLmEnable = false;
            }
            if (bLmEnable != bLmFeatureEnable) {
                if (bLmEnable) {
                    if (!bInversion || display_inversion_state || !this.mLmTint.isAvailableBrightness()) {
                        this.mLmTint.onEnable(null);
                    } else {
                        this.mLmTint.onDisableInversionColor(null);
                        updateInvertColorMatrix();
                        setInvertColorDirty(true);
                    }
                } else if (!bInversion || !display_inversion_state || !this.mLmTint.isAvailableBrightness()) {
                    this.mLmTint.onDisable(true);
                } else {
                    updateInvertColorMatrix();
                    this.mLmTint.onEnableInversionColor();
                    setInvertColorDirty(true);
                }
            }
        }
    }

    private void onInversionColorChangedForLcd() {
        boolean display_inversion_state = isAccessiblityInversionEnabled();
        if (this.mLcdTint != null) {
            this.mLcdTint.onInversionColorChanged(display_inversion_state);
        }
    }

    private final class DcHandler extends Handler {
        public DcHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    synchronized (VivoLcmDcManager.this.mActivityDcListLock) {
                        VivoLcmDcManager.this.mActivityDcListMap = VivoLcmDcManager.this.mDcLimitList.parserAppInfo();
                    }
                    return;
                case 1:
                    if (msg.obj != null) {
                        synchronized (VivoLcmDcManager.this.mActivityDcListLock) {
                            VivoLcmDcManager.this.mActivityDcListMap = (HashMap) msg.obj;
                        }
                        return;
                    }
                    return;
                default:
                    return;
            }
        }
    }

    class HdrBinder extends Binder {
        HdrBinder() {
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            switch (code) {
                case 1000:
                    VSlog.d(VivoLcmDcManager.TAG, "ENTER_HDR_TRANSACTION mPowerScreenOn=" + VivoLcmDcManager.mPowerScreenOn);
                    VivoLcmDcManager.this.forceDisableDc();
                    break;
                case 1001:
                    VSlog.d(VivoLcmDcManager.TAG, "EXIT_HDR_TRANSACTION mPowerScreenOn=" + VivoLcmDcManager.mPowerScreenOn);
                    VivoLcmDcManager.this.restoreDc();
                    break;
                default:
                    VSlog.d(VivoLcmDcManager.TAG, "error code=" + code);
                    break;
            }
            return super.onTransact(code, data, reply, flags);
        }
    }

    private void setHdrBinderForSf() {
        VSlog.d(TAG, "setHdrBinderForSf");
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeStrongBinder(this.mHdrBinder);
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_HDR_BINDER, data, null, 0);
                } catch (Exception e) {
                    VSlog.e(TAG, "Failed to set setHdrBinderForSf");
                }
            } finally {
                data.recycle();
            }
        }
    }

    class xdrBinder extends Binder {
        xdrBinder() {
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            switch (code) {
                case 1002:
                    VSlog.d(VivoLcmDcManager.TAG, "ENTER_XDR_TRANSACTION mPowerScreenOn=" + VivoLcmDcManager.mPowerScreenOn);
                    VivoLcmDcManager.this.forceDisableDc();
                    break;
                case 1003:
                    VSlog.d(VivoLcmDcManager.TAG, "EXIT_XDR_TRANSACTION mPowerScreenOn=" + VivoLcmDcManager.mPowerScreenOn);
                    VivoLcmDcManager.this.restoreDc();
                    break;
                default:
                    VSlog.d(VivoLcmDcManager.TAG, "error code=" + code);
                    break;
            }
            return super.onTransact(code, data, reply, flags);
        }
    }

    private void setXdrBinderForSf() {
        VSlog.d(TAG, "setXdrBinderForSf");
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeStrongBinder(this.mXdrBinder);
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_SET_XDR_BINDER, data, null, 0);
                } catch (Exception e) {
                    VSlog.e(TAG, "Failed to set setXdrBinderForSf");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private void updateInvertColorMatrix() {
        VSlog.d(TAG, "updateInvertColorMatrix");
        if (this.mColorDisplayService != null) {
            this.mColorDisplayService.mHandler.sendEmptyMessage(26);
        }
    }

    private void setInvertColorMatrix() {
        VSlog.d(TAG, "setInvertColorMatrix");
        if (this.mColorDisplayService != null) {
            this.mColorDisplayService.mHandler.sendEmptyMessage(27);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int onSetLmChanged(String factor_str) throws NumberFormatException {
        try {
            int factor = Integer.parseInt(factor_str);
            VSlog.d(TAG, "onSetLmChanged factor=" + factor);
            if (!this.mSupportLm && !this.mSupportDcMatrix) {
                VSlog.e(TAG, "onSetLmChanged failed: not enable dc/lm");
                return -1;
            }
            if (factor >= 0) {
                setLmDebug(true);
                VSlog.d(TAG, "onSetLmChanged disable lm");
                if (this.mSupportDcMatrix) {
                    this.mDcTint.setLmDebug(true);
                    onDcChanged();
                    this.mDcTint.setFactorMatrix(factor);
                    if (this.mColorDisplayService != null) {
                        this.mColorDisplayService.mHandler.sendEmptyMessage(23);
                    }
                } else if (this.mSupportLm) {
                    this.mLmTint.setLmDebug(true);
                    onLmChanged();
                    this.mLmTint.setFactorMatrix(factor);
                    if (this.mColorDisplayService != null) {
                        this.mColorDisplayService.mHandler.sendEmptyMessage(20);
                    }
                } else {
                    VSlog.e(TAG, "onSetLmChanged failed");
                    return -1;
                }
            } else {
                setLmDebug(false);
                if (this.mSupportDcMatrix) {
                    this.mDcTint.setLmDebug(false);
                    onDcChanged();
                } else if (this.mSupportLm) {
                    this.mLmTint.setLmDebug(false);
                    onLmChanged();
                } else {
                    VSlog.e(TAG, "onSetLmChanged failed");
                    return -1;
                }
                VSlog.d(TAG, "onSetLmChanged enable lm");
            }
            return 0;
        } catch (NumberFormatException e) {
            VSlog.d(TAG, "onSetLmChanged invalid factor=" + factor_str);
            return -1;
        }
    }

    private void setDcEnable(boolean enable) {
        synchronized (this.mLock) {
            this.mDcEnable = enable;
            VSlog.d(TAG, "setDcEnable: " + enable);
        }
    }

    public boolean getDcEnable() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mDcEnable;
        }
        return z;
    }

    private void setLmDebug(boolean enable) {
        synchronized (this.mLock) {
            this.mLmDebug = enable;
        }
    }

    private boolean getLmDebug() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mLmDebug;
        }
        return z;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setBrightness(int brightness) {
        synchronized (this.mLock) {
            this.mCurBrightness = brightness;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public int getBrightness() {
        int i;
        synchronized (this.mLock) {
            i = this.mCurBrightness;
        }
        return i;
    }

    private void setLastBrightnessBeforeSleep(int brightness) {
        synchronized (this.mLock) {
            this.mLastBrightnessBeforeSleep = brightness;
        }
    }

    private int getLastBrightnessBeforeSleep() {
        int i;
        synchronized (this.mLock) {
            i = this.mLastBrightnessBeforeSleep;
        }
        return i;
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public void setUserHandle(int userHandle) {
        synchronized (this.mLock) {
            this.mCurrentUser = userHandle;
        }
    }

    @Override // com.android.server.display.brightness.dc.IDcCallback
    public int getUserHandle() {
        int i;
        synchronized (this.mLock) {
            if (this.mCurrentUser == -10000) {
                this.mCurrentUser = -2;
            }
            i = this.mCurrentUser;
        }
        return i;
    }

    private void setLmEnabled(boolean z) {
        Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_LIGHT_MATRIX_ENABLED, z ? 1 : 0, getUserHandle());
    }

    private void setDcEnabled(boolean z) {
        Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_SET, z ? 1 : 0, getUserHandle());
    }

    private boolean getInvertColorDirty() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mInvertColorDirty;
        }
        return z;
    }

    private void setInvertColorDirty(boolean bInvertColorDiry) {
        synchronized (this.mLock) {
            this.mInvertColorDirty = bInvertColorDiry;
        }
    }

    private boolean getDcLimit() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mDcLimit;
        }
        return z;
    }

    private void setDcLimit(boolean bDcLimit) {
        synchronized (this.mLock) {
            this.mDcLimit = bDcLimit;
        }
    }

    private boolean isAccessiblityInversionEnabled() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), VIVO_DISPLAY_INVERSION, 0, getUserHandle()) != 0;
    }

    private boolean isAccessiblityDcEnabled() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DC_DIMMING_SET, 0, getUserHandle()) != 0;
    }

    private boolean isAccessiblityDarkColorEnabled() {
        return mIsVos ? Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DARK_COLOR_FOR_VOS, 0, getUserHandle()) == 1 : Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_DARK_COLOR, 0, getUserHandle()) == 1;
    }

    private boolean isThemeLimitEnabled() {
        if (this.mCurrentUser == -10000) {
            this.mCurrentUser = -2;
        }
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_ITHEME_DC_LIMIT, 0, this.mCurrentUser) == 1;
    }

    private boolean isAccessiblityLightMatrixEnabled() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_LIGHT_MATRIX_ENABLED, 1, getUserHandle()) != 0;
    }

    private class ColorModeChangedListener implements VivoColorModeController.OnColorModeChangedListener {
        private ColorModeChangedListener() {
        }

        @Override // com.android.server.display.color.colormanager.VivoColorModeController.OnColorModeChangedListener
        public void onModeChanged(int mode) {
            VivoLcmDcManager.this.onColorModeChanged(mode);
        }

        @Override // com.android.server.display.color.colormanager.VivoColorModeController.OnColorModeChangedListener
        public void onFingerprintStateChanged(boolean fpstate) {
        }
    }
}
