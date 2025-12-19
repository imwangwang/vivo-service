package com.android.server.display.color.displayenhance;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.IBinder;
import android.os.Parcel;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.provider.Settings;
import com.android.server.FgThread;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.display.color.VivoDispColor;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.color.colormanager.VivoColorTemperatureController;
import com.android.server.display.common.VivoLtmController;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLcmUtils;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class Sdr2HdrSwDisplayEnhanceController extends DisplayEnhanceController implements DisplayEnhanceListener, PowerTemperatureListener {
    private static final String SDR2HDR_SOFTWARE_APPS_SWITCH_SETTING = "sdr2hdr_software_apps_switch_setting";
    private static final String SDR2HDR_SOFTWARE_MAIN_SWITCH_SETTING = "sdr2hdr_main_switch_setting";
    private static final String SDR2HDR_SOFTWARE_USER_SWITCH_SETTING = "sdr2hdr_software_user_switch_setting";
    static final String TAG = "Sdr2HdrSwDisplayEnhanceController";
    public static final int VIVO_COLOR_MODE_VIDEO_ENHANCED = 269;
    public static final int VIVO_COLOR_MODE_VIDEO_LAYER_SDR2HDR = 319;
    public static final int VIVO_COLOR_MODE_VIDEO_PROFESSIONAL = 268;
    public static final int VIVO_COLOR_MODE_VIDEO_STANDARD = 259;
    public static final int VIVO_COLOR_MODE_VIDEO_ZEISS = 274;
    private static final String VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING = "smartmultiwindow_freeform";
    private static final String VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING = "in_multi_window";
    private boolean mAppHDRenable;
    private ApplicationPackageObserver mAppObserver;
    private ContentObserver mContentObserver;
    private Context mContext;
    private DisplayEnhanceToast mDisplayEnhanceToast;
    private Handler mHandler;
    private final HashMap<String, String> mLayerSdr2HdrActicityMap;
    private final ArrayList<String> mLayerSdr2HdrPackageList;
    private final HashMap<String, String> mLayerSdr2HdrPackageMap;
    private final HashMap<String, PackageSdr2HdrSwInfo> mPackageSdr2HdrSwMap;
    private boolean mSdr2HdrActivated;
    private long mTimeStartHdr;
    private VivoColorManagerService mVivoColorManager;
    private VivoColorModeController mVivoColorModeController;
    private VivoColorTemperatureController mVivoColorTemperatureController;
    private VivoLtmController mVivoLtmController;
    private static boolean DBG = SystemProperties.getBoolean(LcmProperty.DISPLAY_ENHANCE_DEBUG, false);
    private static boolean mMultiWindowFreeformState = false;
    private static boolean mSplitModeState = false;
    private static volatile Sdr2HdrSwDisplayEnhanceController mSdr2HdrSwController = null;
    private static boolean mRestoreColorMode = false;
    private static String mCurrentPackage = "unknown";

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ boolean checkLowPowerStatus(int i) {
        return super.checkLowPowerStatus(i);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ boolean checkTemperature(int i) {
        return super.checkTemperature(i);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ int getHighTempSetting() {
        return super.getHighTempSetting();
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ int getPackageSettingState(String str) {
        return super.getPackageSettingState(str);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ List getSupportAppList() {
        return super.getSupportAppList();
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ void initAppSwitch(String str) {
        super.initAppSwitch(str);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ boolean isMainSwitchOpen() {
        return super.isMainSwitchOpen();
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public /* bridge */ /* synthetic */ void putHighTempSetting(int i) {
        super.putHighTempSetting(i);
    }

    private Sdr2HdrSwDisplayEnhanceController(VivoColorManagerService colorManager, Context context) {
        super(context);
        this.mTimeStartHdr = 0L;
        this.mPackageSdr2HdrSwMap = new HashMap<>();
        this.mLayerSdr2HdrPackageMap = new HashMap<>();
        this.mLayerSdr2HdrActicityMap = new HashMap<>();
        this.mLayerSdr2HdrPackageList = new ArrayList<>();
        this.mContentObserver = null;
        this.mVivoLtmController = null;
        this.mAppObserver = null;
        this.mVivoColorManager = null;
        this.mDisplayEnhanceToast = null;
        this.mVivoColorModeController = null;
        this.mVivoColorTemperatureController = null;
        this.mAppHDRenable = false;
        this.mSdr2HdrActivated = false;
        this.mContext = context;
        this.mVivoColorManager = colorManager;
        this.mHandler = new Handler(FgThread.get().getLooper());
        this.mVivoLtmController = VivoLtmController.getInstance(context);
        this.mVivoLtmController.registUserInfo(2, "Sdr2Hdr Video");
        this.mAppObserver = ApplicationPackageObserver.getInstance(context);
        this.mDisplayEnhanceToast = DisplayEnhanceToast.getInstance(context);
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController.1
            @Override // java.lang.Runnable
            public void run() throws Resources.NotFoundException {
                Sdr2HdrSwDisplayEnhanceController.this.parserAppInfo();
            }
        });
        VivoDisplayEnhanceManagerService.registerPowerTempListener(this);
        getDataEventObserver();
        this.isUserMainSwitchOpen = getUserSwitchSetting() == 1;
        this.isMainSwitchOpen = getMainSwitchSetting() == 1;
        if (this.isMainSwitchOpen) {
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
        }
        this.mVivoColorModeController = this.mVivoColorManager.getColorModeControllerInstance();
        this.mVivoColorTemperatureController = this.mVivoColorManager.getColorTemperatureControllerInstance();
    }

    public static Sdr2HdrSwDisplayEnhanceController getInstance(VivoColorManagerService colorManager, Context context) {
        if (mSdr2HdrSwController == null) {
            synchronized (Sdr2HdrSwDisplayEnhanceController.class) {
                if (mSdr2HdrSwController == null) {
                    mSdr2HdrSwController = new Sdr2HdrSwDisplayEnhanceController(colorManager, context);
                }
            }
        }
        return mSdr2HdrSwController;
    }

    private void putMainSwitchSetting(int value) {
        if (value == 1) {
            VSlog.d(TAG, "The main switch is ON");
            VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
        } else {
            VSlog.d(TAG, "The main switch is OFF");
            VivoDisplayEnhanceManagerService.unregisterDisplayEnhanceListener(this);
        }
        Settings.System.putIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_MAIN_SWITCH_SETTING, value, -2);
    }

    private int getMainSwitchSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_MAIN_SWITCH_SETTING, 0, -2);
        return value;
    }

    private void putAppSwitchSetting() {
        try {
            JSONObject object = new JSONObject(this.mAppSwitch);
            VSlog.d(TAG, "App display enhancement switch status:" + object.toString());
            Settings.System.putStringForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_APPS_SWITCH_SETTING, object.toString(), -2);
        } catch (Exception e) {
            VSlog.e(TAG, "putAppSwitchSetting: json exception ");
        }
    }

    private String getAppSwitchSetting() {
        return Settings.System.getStringForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_APPS_SWITCH_SETTING, -2);
    }

    private void putUserSwitchSetting(int value) {
        VSlog.d(TAG, "Display enhancement user switch setting status: " + value);
        Settings.System.putIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_USER_SWITCH_SETTING, value, -2);
    }

    public int getUserSwitchSetting() {
        int value = Settings.System.getIntForUser(this.mContext.getContentResolver(), SDR2HDR_SOFTWARE_USER_SWITCH_SETTING, 0, -2);
        return value;
    }

    private int getVideoMode(int defaultMode) {
        int mode = defaultMode;
        if (mode != 319) {
            int userColorMode = this.mVivoColorModeController.getUserColorModeSetting();
            mode = 259;
            if (userColorMode == 1) {
                mode = 268;
            } else if (userColorMode == 2) {
                mode = 269;
            } else if (userColorMode == 3) {
                mode = VIVO_COLOR_MODE_VIDEO_ZEISS;
            }
        }
        if (this.mVivoColorModeController.mDtm != null && this.mVivoColorModeController.mDtm.isDisplayColorSupport(mode)) {
            return mode;
        }
        return defaultMode;
    }

    private int getForegroundAppColorMode(String packageName) {
        int colorMode = -1;
        PackageSdr2HdrSwInfo info = this.mPackageSdr2HdrSwMap.get(packageName);
        if (info != null && info.colorModeConfig) {
            colorMode = info.colorMode;
        }
        if (LcmFeature.mVideoSdr2HdrLayerSdr2Hdr && this.mLayerSdr2HdrPackageList.contains(packageName)) {
            return VIVO_COLOR_MODE_VIDEO_LAYER_SDR2HDR;
        }
        return colorMode;
    }

    private boolean isInForeground(String packageName) {
        PackageSdr2HdrSwInfo info = this.mPackageSdr2HdrSwMap.get(packageName);
        if (info != null) {
            return true;
        }
        return false;
    }

    private boolean getSmartMultiWindowState() {
        return mMultiWindowFreeformState || mSplitModeState;
    }

    private boolean getSystemSettingStateForInt(String settingUri, int enableValue) {
        return enableValue == Settings.System.getIntForUser(this.mContext.getContentResolver(), settingUri, 0, -2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSplitModeChanged() {
        mSplitModeState = getSystemSettingStateForInt(VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING, 1);
        VSlog.d(TAG, "Smart multi window split mode state " + mSplitModeState);
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController.2
            @Override // java.lang.Runnable
            public void run() {
                Sdr2HdrSwDisplayEnhanceController.this.onForegroundPackageChanged(Sdr2HdrSwDisplayEnhanceController.mCurrentPackage);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSmartMultiWindowFreeformChanged() {
        mMultiWindowFreeformState = getSystemSettingStateForInt(VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING, 1);
        VSlog.d(TAG, "Smart multi window free form state " + mMultiWindowFreeformState);
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController.3
            @Override // java.lang.Runnable
            public void run() {
                Sdr2HdrSwDisplayEnhanceController.this.onForegroundPackageChanged(Sdr2HdrSwDisplayEnhanceController.mCurrentPackage);
            }
        });
    }

    private void getDataEventObserver() {
        VSlog.d(TAG, "Get observer for date mode event.");
        ContentResolver cr = this.mContext.getContentResolver();
        this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController.4
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:16:0x002b  */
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
                    if (r0 == 0) goto L3c
                    int r1 = r0.hashCode()
                    switch(r1) {
                        case -1277978225: goto L20;
                        case 166265488: goto L15;
                        default: goto L14;
                    }
                L14:
                    goto L2b
                L15:
                    java.lang.String r1 = "in_multi_window"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 1
                    goto L2c
                L20:
                    java.lang.String r1 = "smartmultiwindow_freeform"
                    boolean r1 = r0.equals(r1)
                    if (r1 == 0) goto L14
                    r1 = 0
                    goto L2c
                L2b:
                    r1 = -1
                L2c:
                    switch(r1) {
                        case 0: goto L36;
                        case 1: goto L30;
                        default: goto L2f;
                    }
                L2f:
                    goto L3c
                L30:
                    com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController r1 = com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController.this
                    com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController.m1534$$Nest$monSplitModeChanged(r1)
                    goto L3c
                L36:
                    com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController r1 = com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController.this
                    com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController.m1533$$Nest$monSmartMultiWindowFreeformChanged(r1)
                L3c:
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController.AnonymousClass4.onChange(boolean, android.net.Uri):void");
            }
        };
        if (this.mContentObserver != null) {
            mSplitModeState = getSystemSettingStateForInt(VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING, 1);
            mMultiWindowFreeformState = getSystemSettingStateForInt(VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING, 1);
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING), false, this.mContentObserver, -2);
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING), false, this.mContentObserver, -2);
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onScreenStateChanged(int state) {
        int targetColorMode;
        boolean activated = state == VivoDisplayEnhanceManagerService.USER_PRESENT;
        int targetColorMode2 = -1;
        String packageName = this.mAppObserver.getForegroundAppPackageName();
        if (packageName == null || !isInForeground(packageName) || getPackageSettingState(packageName) != 1) {
            return;
        }
        if (LcmContext.mIsQcom && LcmFeature.mVideoSdr2HdrUseLTM) {
            this.mVivoLtmController.setLtmStatus(2, activated);
        }
        if (activated && !getSmartMultiWindowState()) {
            int targetColorMode3 = getForegroundAppColorMode(packageName);
            if (this.mVivoColorModeController.mDtm != null && !this.mVivoColorModeController.mDtm.isDisplayColorSupport(targetColorMode3)) {
                return;
            }
            targetColorMode = getVideoMode(targetColorMode3);
            recordAccurateTimeStart();
        } else {
            int currentColorMode = this.mVivoColorModeController.getActualColorModeSetting();
            if (currentColorMode == 509) {
                targetColorMode2 = currentColorMode;
            } else if (currentColorMode >= 256 && currentColorMode <= 511) {
                targetColorMode2 = this.mVivoColorModeController.getUserColorModeSetting();
            }
            recordAccurateTimeEnd();
            targetColorMode = targetColorMode2;
        }
        VSlog.d(TAG, "onScreenStateChanged: activated=" + activated + ", targetColorMode=" + targetColorMode);
        if (targetColorMode >= 0) {
            this.mVivoColorModeController.setActualColorModeSetting(targetColorMode);
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundPackageChanged(String name) {
        int colorModeSetting = this.mVivoColorModeController.getUserColorModeSetting();
        int actualColorMode = this.mVivoColorModeController.getActualColorModeSetting();
        int colorModeApp = getForegroundAppColorMode(name);
        int targetMode = -1;
        if (name != null) {
            mCurrentPackage = name;
        }
        if (isInForeground(name) && getPackageSettingState(name) == 1 && !getSmartMultiWindowState()) {
            if (colorModeApp != -1 && actualColorMode != colorModeApp) {
                if (this.mVivoColorModeController.mDtm != null && !this.mVivoColorModeController.mDtm.isDisplayColorSupport(colorModeApp)) {
                    VSlog.d(TAG, "color mode " + colorModeApp + " is not supported.");
                    return;
                }
                mRestoreColorMode = true;
                targetMode = getVideoMode(colorModeApp);
                if (!this.mAppHDRenable) {
                    this.mVivoColorModeController.setActualColorModeSetting(targetMode);
                }
                if (LcmContext.mIsQcom && LcmFeature.mVideoSdr2HdrUseLTM) {
                    this.mVivoLtmController.setLtmStatus(2, true);
                }
                recordAccurateTimeStart();
                if (this.mDisplayEnhanceToast.getPackageToastStatus(name) == 0) {
                    this.mDisplayEnhanceToast.showDisplayEnhanceActivatedToast();
                    this.mDisplayEnhanceToast.setPackageToastStatus(name, 1);
                }
            }
        } else if (actualColorMode != 509 && mRestoreColorMode) {
            mRestoreColorMode = false;
            targetMode = colorModeSetting;
            this.mVivoColorModeController.setActualColorModeSetting(colorModeSetting);
            if (LcmContext.mIsQcom && LcmFeature.mVideoSdr2HdrUseLTM) {
                this.mVivoLtmController.setLtmStatus(2, false);
            }
            recordAccurateTimeEnd();
        }
        VSlog.d(TAG, "onForegroundPackageChanged, app name " + name + ", targetColorMode " + targetMode + ", apphdr " + this.mAppHDRenable);
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundActivityChanged(String name, int state) {
        if (LcmFeature.mVideoSdr2HdrLayerSdr2Hdr && state == 1) {
            VSlog.d(TAG, "onForegroundActivityChanged   name=" + name);
            String packageName = this.mLayerSdr2HdrPackageMap.get(name);
            String layerName = this.mLayerSdr2HdrActicityMap.get(name);
            boolean enable = isWhitelist(name) && getPackageSettingState(packageName) == 1 && !getSmartMultiWindowState();
            if (this.mSdr2HdrActivated) {
                if (!enable) {
                    updateSdrVideoLayerName("", false);
                    this.mSdr2HdrActivated = false;
                    return;
                }
                return;
            }
            if (enable && layerName != null) {
                updateSdrVideoLayerName(layerName, true);
                this.mSdr2HdrActivated = true;
            }
        }
    }

    private boolean isWhitelist(String activity) {
        if (this.mLayerSdr2HdrActicityMap.get(activity) == null) {
            return false;
        }
        return true;
    }

    private void updateSdrVideoLayerName(String layerName, boolean enable) {
        VSlog.d(TAG, "updateSdrVideoLayerName  layer: " + layerName + " enable: " + enable);
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            if (enable) {
                data.writeInt(1);
                data.writeString(layerName);
            } else {
                data.writeInt(0);
                data.writeString(layerName);
            }
            try {
                try {
                    flinger.transact(LcmContext.SURFACE_FLINGER_TRANSACTION_UPDATE_SDR_VIDEO_LAYER_NAME, data, null, 1);
                } catch (Exception e) {
                    VivoLcmUtils.printStackTrace(e);
                }
            } finally {
                data.recycle();
            }
        }
        VivoDispColor dispColor = VivoDispColor.getInstance(this.mContext);
        if (dispColor != null) {
            dispColor.setLayerColor(layerName, enable);
        }
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onTemperatureChanged(int temperature) {
        if (DBG) {
            VSlog.d(TAG, "onTemperatureChanged: " + temperature);
        }
        synchronized (this.mMainSwitchLock) {
            boolean needUpdate = super.checkTemperature(temperature);
            if (needUpdate) {
                putMainSwitchSetting(this.isMainSwitchOpen ? 1 : 0);
                checkMainSwitchState();
            }
        }
        return this.isHighTemp;
    }

    @Override // com.android.server.display.color.displayenhance.PowerTemperatureListener
    public boolean onPowerStateChanged(int state) {
        boolean needUpdate;
        if (DBG) {
            VSlog.d(TAG, "onPowerStateChanged: " + state);
        }
        synchronized (this.mMainSwitchLock) {
            needUpdate = super.checkLowPowerStatus(state);
            if (needUpdate) {
                putMainSwitchSetting(this.isMainSwitchOpen ? 1 : 0);
                checkMainSwitchState();
            }
        }
        return needUpdate;
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void dump(PrintWriter pw) {
        pw.println("Sdr2HdrSw display enhance:");
        for (String key : this.mPackageSdr2HdrSwMap.keySet()) {
            PackageSdr2HdrSwInfo info = this.mPackageSdr2HdrSwMap.get(key);
            Integer state = this.mAppSwitch.get(key);
            int appSwitchState = state != null ? state.intValue() : 0;
            pw.println("    Package: " + key + ", " + appSwitchState);
            pw.println("        color mode: " + info.colorMode);
        }
    }

    public void enterAppHDR() {
        this.mAppHDRenable = true;
        this.mVivoColorModeController.setActualColorModeSetting(304);
        VSlog.d(TAG, "enterAppHDR");
    }

    public void exitAppHDR() {
        this.mAppHDRenable = false;
        int actualColorMode = this.mVivoColorModeController.getActualColorModeSetting();
        if (actualColorMode == 304) {
            if (mRestoreColorMode) {
                int targetColorMode = getVideoMode(259);
                this.mVivoColorModeController.setActualColorModeSetting(targetColorMode);
            } else {
                int colorModeSetting = this.mVivoColorModeController.getUserColorModeSetting();
                this.mVivoColorModeController.setActualColorModeSetting(colorModeSetting);
            }
        }
        VSlog.d(TAG, "exitAppHDR, sdr2hdr enable: " + mRestoreColorMode + ", actualColorMode = " + actualColorMode);
    }

    private class PackageSdr2HdrSwInfo {
        private int colorMode;
        boolean colorModeConfig;

        private PackageSdr2HdrSwInfo() {
            this.colorModeConfig = false;
            this.colorMode = 0;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parserAppInfo() throws Resources.NotFoundException {
        Resources res = this.mContext.getResources();
        if (res == null) {
            return;
        }
        try {
            XmlResourceParser xmlParser = res.getXml(51576840);
            try {
                PackageSdr2HdrSwInfo info = null;
                String pkg = null;
                String activity = null;
                if (DBG) {
                    VSlog.d(TAG, "paser PackageSdr2HdrSwInfo start");
                }
                for (int event = xmlParser.getEventType(); event != 1; event = xmlParser.next()) {
                    switch (event) {
                        case 2:
                            if ("package".equals(xmlParser.getName())) {
                                pkg = xmlParser.getAttributeValue(0);
                                if (DBG) {
                                    VSlog.d(TAG, "<<<== package : " + pkg + " ==>>>");
                                }
                                info = new PackageSdr2HdrSwInfo();
                                this.mPackageSdr2HdrSwMap.put(pkg, info);
                                this.mAppPackageList.add(pkg);
                                this.mAppSwitch.put(pkg, 1);
                                break;
                            } else if (LcmContext.LCM_JSON_FEATURE_OBJ.equals(xmlParser.getName())) {
                                String feature = xmlParser.getAttributeValue(0);
                                if (info == null || !"colorMode".equals(feature)) {
                                    break;
                                } else {
                                    String featureState = xmlParser.nextText();
                                    try {
                                        info.colorMode = Integer.parseInt(featureState);
                                        info.colorModeConfig = true;
                                        if (DBG) {
                                            VSlog.d(TAG, "feature : " + feature + ", colorMode : " + info.colorMode);
                                            break;
                                        } else {
                                            break;
                                        }
                                    } catch (NumberFormatException e) {
                                        break;
                                    }
                                }
                            } else if (VivoFirewall.TYPE_ACTIVITY.equals(xmlParser.getName())) {
                                activity = xmlParser.getAttributeValue(0);
                                if (DBG) {
                                    VSlog.d(TAG, "<<<== activity : " + activity + " ==>>>");
                                }
                                if (activity != null && pkg != null) {
                                    this.mLayerSdr2HdrPackageMap.put(activity, pkg);
                                    this.mLayerSdr2HdrPackageList.add(pkg);
                                    break;
                                } else {
                                    break;
                                }
                            } else if ("layer".equals(xmlParser.getName())) {
                                String layer = xmlParser.getAttributeValue(0);
                                if (DBG) {
                                    VSlog.d(TAG, "<<<== layer : " + layer + " ==>>>");
                                }
                                if (activity != null && layer != null) {
                                    this.mLayerSdr2HdrActicityMap.put(activity, layer);
                                }
                                break;
                            } else {
                                break;
                            }
                    }
                }
                if (DBG) {
                    VSlog.d(TAG, "paser PackageSdr2HdrSwInfo end");
                }
                initAppSwitch();
                this.mDisplayEnhanceToast.initToastStatus(this.mAppSwitch);
            } catch (XmlPullParserException e2) {
                VivoLcmUtils.printStackTrace(e2);
            }
        } catch (Resources.NotFoundException e3) {
            VivoLcmUtils.printStackTrace(e3);
        } catch (IOException e4) {
            VivoLcmUtils.printStackTrace(e4);
        }
    }

    private void initAppSwitch() {
        String appSwitch = getAppSwitchSetting();
        if (appSwitch != null) {
            super.initAppSwitch(appSwitch);
        }
        putAppSwitchSetting();
    }

    private void recordAccurateTimeStart() {
        this.mTimeStartHdr = System.currentTimeMillis();
        VSlog.d(TAG, "Enable display enhancement");
    }

    private void recordAccurateTimeEnd() {
        long cost = System.currentTimeMillis() - this.mTimeStartHdr;
        long last = SystemProperties.getLong(LcmProperty.SDR2HDR_ACCU_TIME, 0L);
        long total = last + cost;
        SystemProperties.set(LcmProperty.SDR2HDR_ACCU_TIME, Long.toString(total));
        VSlog.d(TAG, "Disable display enhancement. sw sdr2hdr run duration: total=" + total + ", this=" + cost + ", last=" + last);
    }

    private void checkMainSwitchState() {
        String packageName = this.mAppObserver.getForegroundAppPackageName();
        boolean enable = false;
        if (getPackageSettingState(packageName) == 1) {
            int colorModeSetting = this.mVivoColorModeController.getUserColorModeSetting();
            int actualColorMode = this.mVivoColorModeController.getActualColorModeSetting();
            int colorModeApp = getVideoMode(getForegroundAppColorMode(packageName));
            boolean hdrEnable = actualColorMode == colorModeApp;
            int targetMode = -1;
            if ((!this.isMainSwitchOpen && hdrEnable) || getSmartMultiWindowState()) {
                targetMode = colorModeSetting;
                this.mVivoColorModeController.setActualColorModeSetting(colorModeSetting);
                if (LcmContext.mIsQcom && LcmFeature.mVideoSdr2HdrUseLTM) {
                    this.mVivoLtmController.setLtmStatus(2, false);
                }
                recordAccurateTimeEnd();
            } else if (this.isMainSwitchOpen && !hdrEnable) {
                targetMode = colorModeApp;
                this.mVivoColorModeController.setActualColorModeSetting(colorModeApp);
                if (LcmContext.mIsQcom && LcmFeature.mVideoSdr2HdrUseLTM) {
                    this.mVivoLtmController.setLtmStatus(2, true);
                }
                recordAccurateTimeStart();
            }
            if (targetMode >= 0) {
                VSlog.d(TAG, "check main switch state, target mode " + targetMode);
            }
        }
        if (LcmFeature.mVideoSdr2HdrLayerSdr2Hdr) {
            if (this.isMainSwitchOpen) {
                String activityName = this.mAppObserver.getForegroundActivityName();
                String layerName = this.mLayerSdr2HdrActicityMap.get(activityName);
                if (isWhitelist(activityName) && getPackageSettingState(packageName) == 1 && !getSmartMultiWindowState()) {
                    enable = true;
                }
                if (!this.mSdr2HdrActivated && enable && layerName != null) {
                    updateSdrVideoLayerName(layerName, true);
                    this.mSdr2HdrActivated = true;
                    return;
                }
                return;
            }
            if (this.mSdr2HdrActivated) {
                updateSdrVideoLayerName("", false);
                this.mSdr2HdrActivated = false;
            }
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public void setDisplayEnhanceState(int state) {
        synchronized (this.mMainSwitchLock) {
            putMainSwitchSetting(state);
            putUserSwitchSetting(state);
            super.setDisplayEnhanceState(state);
            checkMainSwitchState();
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public int getDisplayEnhanceState() {
        return getMainSwitchSetting();
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceController
    public void setPackageSettingState(String name, int state) {
        super.setPackageSettingState(name, state);
        putAppSwitchSetting();
    }
}
