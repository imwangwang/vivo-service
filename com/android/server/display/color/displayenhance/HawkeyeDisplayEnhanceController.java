package com.android.server.display.color.displayenhance;

import android.content.Context;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.database.ContentObserver;
import android.hardware.display.DisplayManagerGlobal;
import android.net.Uri;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.provider.Settings;
import android.view.DisplayInfo;
import com.android.server.FgThread;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.colormanager.VivoColorModeController;
import com.android.server.display.color.colormanager.VivoColorTemperatureController;
import com.android.server.display.common.VivoLtmController;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.vivo.services.rms.ProcessList;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class HawkeyeDisplayEnhanceController implements DisplayEnhanceListener {
    private static final String DISPLAY_ENHANCE_HAWKEYE_ACTIVATED = "gamecube_hawkeye_effective";
    private static final String SURFACE_FLINGER = "SurfaceFlinger";
    private static final int SURFACE_FLINGER_SET_3DLUT = 31025;
    static final String TAG = "HawkeyeDisplayEnhanceController";
    private static final int VIVO_COLOR_LUT_NATIVE = 1024;
    private static final int VIVO_COLOR_LUT_SRGB = 2;
    private static final int VIVO_COLOR_LUT_STD_P3 = 3;
    public static final int VIVO_COLOR_MODE_GAME_ENHANCED = 272;
    public static final int VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D65 = 313;
    public static final int VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D72 = 312;
    public static final int VIVO_COLOR_MODE_GAME_OFF = 200;
    public static final int VIVO_COLOR_MODE_GAME_ON = 258;
    public static final int VIVO_COLOR_MODE_GAME_PROFESSIONAL = 271;
    public static final int VIVO_COLOR_MODE_GAME_STANDARD = 270;
    public static final int VIVO_COLOR_MODE_GAME_ZEISS = 273;
    private static final int VIVO_DISPLAY_ENHANCE_IRIS_SUPPORT_WIDTH = 1080;
    private ApplicationPackageObserver mAppObserver;
    private Context mContext;
    private DisplayEnhanceIrisConfig mDisplayEnhanceConfig;
    private VivoColorManagerService mVivoColorManager;
    private VivoColorModeController mVivoColorModeController;
    private VivoColorTemperatureController mVivoColorTemperatureController;
    private VivoLtmController mVivoLtmController;
    private static boolean DBG = SystemProperties.getBoolean(LcmProperty.DISPLAY_ENHANCE_DEBUG, false);
    private static volatile HawkeyeDisplayEnhanceController mHawkeyeController = null;
    private static final boolean mSupportGameHdr = LcmFeature.mSupportGameHdr;
    private static final boolean mSupportHawkeye = LcmFeature.mSupportHawkeye;
    private static final boolean mMtkHawkeyeV2 = LcmFeature.mMtkHawkeyeV2;
    private boolean mHawkeyeActivated = false;
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private final HashMap<String, PackageHawkeyeInfo> mPackageHawkeyeMap = new HashMap<>();
    private List<String> mHawEyeWhiteList = new ArrayList();
    private boolean mSurpportHawEyeWhiteList = false;
    private volatile boolean mHawEyeNovaV3PlanBforLauncher = false;
    private boolean mSurpportHawEyeWhiteListForHighFps = false;
    private boolean mWhiteListHawkeyeEnabled = false;
    private List<String> mGameGamutWhiteList = new ArrayList();
    private Handler mHandler = new Handler(FgThread.get().getLooper());
    private final ContentObserver mContentObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.display.color.displayenhance.HawkeyeDisplayEnhanceController.2
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                if (HawkeyeDisplayEnhanceController.this.isDisplayEnhanceHawkeyeActivated() != HawkeyeDisplayEnhanceController.this.mHawkeyeActivated) {
                    HawkeyeDisplayEnhanceController.this.mHawkeyeActivated = HawkeyeDisplayEnhanceController.this.isDisplayEnhanceHawkeyeActivated();
                    HawkeyeDisplayEnhanceController.this.onDisplayEnhanceHawkeyeActivated(Boolean.valueOf(HawkeyeDisplayEnhanceController.this.mHawkeyeActivated));
                }
            } catch (Exception e) {
                VSlog.e(HawkeyeDisplayEnhanceController.TAG, "onChange: SettingNotFoundException:" + e.getMessage());
            }
        }
    };

    private HawkeyeDisplayEnhanceController(VivoColorManagerService colorManager, Context context) {
        this.mVivoLtmController = null;
        this.mAppObserver = null;
        this.mVivoColorManager = null;
        this.mDisplayEnhanceConfig = null;
        this.mVivoColorModeController = null;
        this.mVivoColorTemperatureController = null;
        this.mContext = context;
        this.mVivoColorManager = colorManager;
        this.mVivoLtmController = VivoLtmController.getInstance(context);
        this.mVivoLtmController.registUserInfo(1, "Hawkeye Game");
        this.mAppObserver = ApplicationPackageObserver.getInstance(context);
        if (mSupportGameHdr) {
            this.mDisplayEnhanceConfig = DisplayEnhanceIrisConfig.getInstance(context);
        }
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.displayenhance.HawkeyeDisplayEnhanceController.1
            @Override // java.lang.Runnable
            public void run() throws Resources.NotFoundException {
                HawkeyeDisplayEnhanceController.this.parserAppInfo();
            }
        });
        VivoDisplayEnhanceManagerService.registerDisplayEnhanceListener(this);
        this.mVivoColorModeController = this.mVivoColorManager.getColorModeControllerInstance();
        this.mVivoColorTemperatureController = this.mVivoColorManager.getColorTemperatureControllerInstance();
    }

    public static HawkeyeDisplayEnhanceController getInstance(VivoColorManagerService colorManager, Context context) {
        if (mHawkeyeController == null) {
            synchronized (HawkeyeDisplayEnhanceController.class) {
                if (mHawkeyeController == null) {
                    mHawkeyeController = new HawkeyeDisplayEnhanceController(colorManager, context);
                }
            }
        }
        return mHawkeyeController;
    }

    public void setUp(int userHandle) {
        if (mSupportHawkeye || mSupportGameHdr) {
            this.mCurrentUser = userHandle;
            if (this.mCurrentUser == -10000) {
                this.mCurrentUser = -2;
            }
            this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(DISPLAY_ENHANCE_HAWKEYE_ACTIVATED), false, this.mContentObserver, this.mCurrentUser);
        }
    }

    public void tearDown() {
        if ((mSupportHawkeye || mSupportGameHdr) && this.mContentObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mContentObserver);
        }
    }

    public void onStartUser(int userHandle) {
        if (mSupportHawkeye || mSupportGameHdr) {
            Settings.System.putIntForUser(this.mContext.getContentResolver(), DISPLAY_ENHANCE_HAWKEYE_ACTIVATED, 0, -2);
        }
    }

    private int getForegroundAppColorMode(String packageName) {
        PackageHawkeyeInfo info = this.mPackageHawkeyeMap.get(packageName);
        if (info == null) {
            return -1;
        }
        int colorMode = info.colorMode;
        return colorMode;
    }

    private float getForegroundAppEyeProRatio(String packageName) {
        PackageHawkeyeInfo info = this.mPackageHawkeyeMap.get(packageName);
        if (info == null) {
            return 0.7f;
        }
        float ratio = info.eyeProRatio;
        if (isDisplayEnhanceHawkeyeActivated()) {
            float ratio2 = info.hawkeyeProRatio;
            return ratio2;
        }
        return ratio;
    }

    private boolean isInForeground(String packageName) {
        PackageHawkeyeInfo info = this.mPackageHawkeyeMap.get(packageName);
        if (info != null) {
            return true;
        }
        return false;
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onScreenStateChanged(int state) {
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundPackageChanged(String name) {
        if (isInForeground(name)) {
            this.mVivoColorTemperatureController.setEyeProtectionGameRatio(getForegroundAppEyeProRatio(name));
        } else if (Float.compare(this.mVivoColorTemperatureController.getEyeProtectionGameRatio(), 0.7f) != 0) {
            this.mVivoColorTemperatureController.setEyeProtectionGameRatio(0.7f);
        }
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void onForegroundActivityChanged(String name, int state) {
    }

    @Override // com.android.server.display.color.displayenhance.DisplayEnhanceListener
    public void dump(PrintWriter pw) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isDisplayEnhanceHawkeyeActivated() {
        return Settings.System.getIntForUser(this.mContext.getContentResolver(), DISPLAY_ENHANCE_HAWKEYE_ACTIVATED, 0, -2) == 1;
    }

    private boolean getHawkeyeWhiteListState(String pkgName) {
        return LcmFeature.mSupportNovaV3PlanB || (LcmFeature.mSupportHawkeyeForHighFps && this.mHawEyeWhiteList.contains(pkgName)) || this.mWhiteListHawkeyeEnabled;
    }

    private boolean getPlatformGameSdr2HdrState(int width, String pkgName) {
        return (mSupportHawkeye && !mSupportGameHdr) || (LcmFeature.mSupportIrisGameSdr2Hdr && !LcmFeature.mSupportIrisGameSdr2HdrWidth.contains(String.valueOf(width))) || getHawkeyeWhiteListState(pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onDisplayEnhanceHawkeyeActivated(Boolean activated) {
        int targetColorMode;
        DisplayManagerGlobal dm = DisplayManagerGlobal.getInstance();
        DisplayInfo info = dm.getDisplayInfo(0);
        int width = info.getMode().getPhysicalWidth();
        String packageName = this.mAppObserver.getForegroundAppActivityObserver();
        VSlog.e(TAG, "current package name " + packageName);
        if (getPlatformGameSdr2HdrState(width, packageName)) {
            int targetColorMode2 = -1;
            if (!FtBuild.isMTKPlatform()) {
                this.mVivoLtmController.setLtmStatus(1, activated.booleanValue());
            }
            this.mVivoColorTemperatureController.setEyeProtectionGameRatio(getForegroundAppEyeProRatio(packageName));
            if (activated.booleanValue()) {
                targetColorMode = getForegroundAppColorMode(packageName);
                if (targetColorMode == -1 || (this.mVivoColorModeController.mDtm != null && !this.mVivoColorModeController.mDtm.isDisplayColorSupport(targetColorMode))) {
                    targetColorMode = 258;
                    int mode = this.mVivoColorModeController.getUserColorModeSetting() + 270;
                    if (this.mVivoColorModeController.mDtm != null && this.mVivoColorModeController.mDtm.isDisplayColorSupport(mode)) {
                        targetColorMode = mode;
                    }
                }
                if (LcmFeature.mGameAppGamut && this.mGameGamutWhiteList.contains(packageName)) {
                    int mode2 = this.mVivoColorModeController.getUserColorModeSetting();
                    if (mode2 == 2 || mode2 == 0) {
                        targetColorMode = VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D72;
                    } else if (mode2 == 1) {
                        targetColorMode = VIVO_COLOR_MODE_GAME_GAMUT_SRGB_D65;
                    }
                }
                this.mWhiteListHawkeyeEnabled = true;
            } else {
                if (FtBuild.isMTKPlatform() && !mMtkHawkeyeV2) {
                    targetColorMode2 = LcmFeature.mSupportColorManager ? this.mVivoColorModeController.getUserColorModeSetting() : 200;
                } else {
                    int currentColorMode = this.mVivoColorModeController.getActualColorModeSetting();
                    if (currentColorMode == 509) {
                        targetColorMode2 = currentColorMode;
                    } else if (currentColorMode >= 256 && currentColorMode <= 511) {
                        targetColorMode2 = this.mVivoColorModeController.getUserColorModeSetting();
                    }
                }
                this.mWhiteListHawkeyeEnabled = false;
                targetColorMode = targetColorMode2;
            }
            VSlog.d(TAG, "onDisplayEnhanceHawkeyeActivated: activated = " + activated + ", targetColorMode=" + targetColorMode);
            if (targetColorMode >= 0) {
                this.mVivoColorModeController.setActualColorModeSetting(targetColorMode);
                return;
            }
            return;
        }
        if (this.mDisplayEnhanceConfig != null) {
            if (!activated.booleanValue()) {
                this.mDisplayEnhanceConfig.setSdr2HdrMode(0);
                int memcMode = this.mDisplayEnhanceConfig.getMemcMode();
                if (memcMode == 0) {
                    this.mDisplayEnhanceConfig.setDisplayMode(1);
                }
                if (FtBuild.isMTKPlatform()) {
                    reset3DLutForExitGameHdr();
                }
            } else {
                int displayMode = this.mDisplayEnhanceConfig.getDisplayMode();
                if (displayMode != 0) {
                    this.mDisplayEnhanceConfig.setDisplayMode(0);
                }
                int sdr2hdrMode = this.mDisplayEnhanceConfig.getSdr2HdrMode();
                if (sdr2hdrMode == 0 && !DisplayEnhanceIrisConfig.getPqParameterState()) {
                    this.mDisplayEnhanceConfig.setSdr2HdrMode(3);
                }
            }
            VSlog.d(TAG, "onDisplayEnhanceHawkeyeActivated: activated = " + activated);
        }
    }

    private void reset3DLutForExitGameHdr() {
        int lut = 3;
        switch (this.mVivoColorModeController.getUserColorModeSetting()) {
            case 0:
                lut = 3;
                break;
            case 1:
                lut = 2;
                break;
            case 2:
                lut = 1024;
                break;
        }
        IBinder flinger = ServiceManager.getService("SurfaceFlinger");
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(lut);
            try {
                try {
                    flinger.transact(SURFACE_FLINGER_SET_3DLUT, data, null, 0);
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to setGpuFingerprintColorMatrix");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private class PackageHawkeyeInfo {
        private int colorMode;
        private float eyeProRatio;
        private float hawkeyeProRatio;

        private PackageHawkeyeInfo() {
            this.colorMode = -1;
            this.eyeProRatio = 0.7f;
            this.hawkeyeProRatio = 0.7f;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void parserAppInfo() throws Resources.NotFoundException {
        Resources res = this.mContext.getResources();
        if (res == null) {
            return;
        }
        try {
            XmlResourceParser xmlParser = res.getXml(51576836);
            try {
                PackageHawkeyeInfo info = null;
                if (DBG) {
                    VSlog.d(TAG, "paser PackageHawkeyeInfo start");
                }
                for (int event = xmlParser.getEventType(); event != 1; event = xmlParser.next()) {
                    switch (event) {
                        case 2:
                            if ("package".equals(xmlParser.getName())) {
                                String pkg = xmlParser.getAttributeValue(0);
                                if (DBG) {
                                    VSlog.d(TAG, "<<<== package : " + pkg + " ==>>>");
                                }
                                info = new PackageHawkeyeInfo();
                                this.mPackageHawkeyeMap.put(pkg, info);
                                break;
                            } else if (LcmContext.LCM_JSON_FEATURE_OBJ.equals(xmlParser.getName())) {
                                String feature = xmlParser.getAttributeValue(0);
                                if (info == null) {
                                    break;
                                } else if ("eye.pro.ratio".equals(feature)) {
                                    String featureState = xmlParser.nextText();
                                    try {
                                        info.eyeProRatio = Float.parseFloat(featureState);
                                        if (DBG) {
                                            VSlog.d(TAG, "feature : " + feature + ", eyeProRatio : " + info.eyeProRatio);
                                            break;
                                        } else {
                                            break;
                                        }
                                    } catch (NumberFormatException e) {
                                        break;
                                    }
                                } else if ("hawkeye.pro.ratio".equals(feature)) {
                                    String featureState2 = xmlParser.nextText();
                                    try {
                                        info.hawkeyeProRatio = Float.parseFloat(featureState2);
                                        if (DBG) {
                                            VSlog.d(TAG, "feature : " + feature + ", hawkeyeProRatio : " + info.hawkeyeProRatio);
                                            break;
                                        } else {
                                            break;
                                        }
                                    } catch (NumberFormatException e2) {
                                        break;
                                    }
                                } else if ("colorMode".equals(feature)) {
                                    String featureState3 = xmlParser.nextText();
                                    try {
                                        info.colorMode = Integer.parseInt(featureState3);
                                        if (DBG) {
                                            VSlog.d(TAG, "feature : " + feature + ", colorMode : " + info.colorMode);
                                            break;
                                        } else {
                                            break;
                                        }
                                    } catch (NumberFormatException e3) {
                                        break;
                                    }
                                } else {
                                    break;
                                }
                            } else if ("white_list_for_iris".equals(xmlParser.getName())) {
                                this.mSurpportHawEyeWhiteList = true;
                                VSlog.d(TAG, "Hawk eye white list state " + this.mSurpportHawEyeWhiteList);
                                break;
                            } else if ("packge_name".equals(xmlParser.getName())) {
                                if (this.mSurpportHawEyeWhiteList) {
                                    String pkgName = xmlParser.nextText();
                                    this.mHawEyeWhiteList.add(pkgName);
                                    VSlog.d(TAG, "Hawk eye white list item " + pkgName);
                                    break;
                                } else {
                                    break;
                                }
                            } else if ("white_list_for_iris_high_fps".equals(xmlParser.getName())) {
                                this.mSurpportHawEyeWhiteListForHighFps = true;
                                VSlog.d(TAG, "Hawk eye white list state for high fps " + this.mSurpportHawEyeWhiteListForHighFps);
                                break;
                            } else if ("packge_name_for_high_fps".equals(xmlParser.getName())) {
                                if (this.mSurpportHawEyeWhiteListForHighFps) {
                                    String pkgName2 = xmlParser.nextText();
                                    this.mHawEyeWhiteList.add(pkgName2);
                                    VSlog.d(TAG, "Hawk eye white list item " + pkgName2);
                                    break;
                                } else {
                                    break;
                                }
                            } else if ("packge_name_for_game_gamut".equals(xmlParser.getName())) {
                                String pkgName3 = xmlParser.nextText();
                                this.mGameGamutWhiteList.add(pkgName3);
                                VSlog.d(TAG, "Game gamut app:" + pkgName3);
                                break;
                            } else {
                                break;
                            }
                    }
                }
                if (DBG) {
                    VSlog.d(TAG, "paser PackageHawkeyeInfo end");
                }
            } catch (XmlPullParserException e4) {
                VivoLcmUtils.printStackTrace(e4);
            }
        } catch (Resources.NotFoundException e5) {
            VivoLcmUtils.printStackTrace(e5);
        } catch (IOException e6) {
            VivoLcmUtils.printStackTrace(e6);
        }
    }
}
