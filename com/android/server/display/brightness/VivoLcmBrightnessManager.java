package com.android.server.display.brightness;

import android.content.Context;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.view.Display;
import android.view.SurfaceControl;
import android.view.SurfaceControlHdrLayerInfoListener;
import android.view.WindowManager;
import com.android.internal.util.DumpUtils;
import com.android.server.display.brightness.dc.VivoLcmDcManager;
import com.android.server.display.brightness.sre.VivoLcmSre;
import com.android.server.display.color.AppHdrController;
import com.android.server.display.color.displayenhance.DisplayEnhanceIrisConfig;
import com.android.server.display.color.displayenhance.VivoDisplayEnhanceManagerService;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.LcmSensorManager;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.esd.VivoLcmEsd;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Map;
import vivo.common.ILcmBrightnessInterface;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLcmBrightnessManager {
    private static final int DEFAULT_DISPLAY_INDEX = 0;
    private static final float HDR_PERCENT_OF_SCREEN_REQUIRED = 0.2f;
    private static final int NON_DEFAULT_DISPLAY_INDEX = 1;
    public static final int SURFACE_FLINGER_TRANSACTION_MAP_SMOOTH_BRIGHTNESS = 31043;
    public static final int SURFACE_FLINGER_TRANSACTION_MARK_SMOOTH_RATIO = 31035;
    public static final int SURFACE_FLINGER_TRANSACTION_SMOOTH_BRIGHTNESS_ENABLE = 31040;
    static final String TAG = "VivoLcmBrightnessManager";
    private Context mContext;
    Display mDisplay;
    private Handler mHandler;
    private HdrListener mHdrListener;
    private int mHeight;
    private HandlerThread mThread;
    private VivoLcdHdrBrightness mVivoLcdHdrBrightness;
    private VivoSurfaceControlBrightness mVivoSurfaceControlBrightness;
    WindowManager mWM;
    private int mWidth;
    private static volatile VivoLcmBrightnessManager mLcmBrightnessManager = null;
    private static final boolean mSupportXdrVideo = LcmFeature.mSupportXdrVideo;
    private static final boolean mSupportXdrPhoto = LcmFeature.mSupportXdrPhoto;
    private static final boolean mSupportHdrRemap = LcmFeature.mSupportHdrRemap;
    private static final boolean mSupportHbmBlLvl = LcmFeature.mSupportHbmBlLvl;
    private static final boolean mSupportVSmoothBrightness = LcmFeature.mSupportVSmoothBrightness;
    private static final boolean mSupportSmoothBrightness = LcmFeature.mSupportSmoothBrightness;
    private static final boolean mSupportVivoSmoothBrightness = LcmFeature.mSurpportVivoSmoothBrightness;
    private final Map<IBinder, Boolean> mUseSurfaceControlList = new HashMap();
    private final Map<Integer, Boolean> mUseSurfaceControlDisplayIndexList = new HashMap();
    private VivoBrightnessPolicyService mBrightnessPolicyService = null;
    private VivoEssService mVivoEssService = null;
    private VivoPanelDimmingModeController mPanelDimmingModeController = null;
    private VivoPanelNodeController mVivoPanelNodeController = null;
    private VivoLcmSre mSre = null;
    private VivoLcmEsd mEsd = null;
    private VivoLcmDcManager mDcManager = null;
    private boolean mIsHdrLayerPresent = false;
    private DisplayEnhanceIrisConfig mDisplayEnhanceConfig = null;

    private VivoLcmBrightnessManager(Context context) {
        this.mVivoLcdHdrBrightness = null;
        this.mVivoSurfaceControlBrightness = null;
        this.mContext = context;
        if (!LcmFeature.mSupportBrUnifiedMapping && (mSupportXdrVideo || mSupportXdrPhoto || mSupportHdrRemap)) {
            this.mHdrListener = new HdrListener();
            startHdrListenerThread();
        }
        if (!LcmFeature.mSupportBrUnifiedMapping) {
            this.mVivoSurfaceControlBrightness = VivoSurfaceControlBrightness.getInstance(context);
        }
        if (mSupportHdrRemap && LcmProperty.mIsTft && !mSupportHbmBlLvl) {
            this.mVivoLcdHdrBrightness = VivoLcdHdrBrightness.getInstance();
        }
        getDisplayInfo();
    }

    public static VivoLcmBrightnessManager getInstance(Context context) {
        if (mLcmBrightnessManager == null) {
            synchronized (VivoLcmBrightnessManager.class) {
                if (mLcmBrightnessManager == null) {
                    mLcmBrightnessManager = new VivoLcmBrightnessManager(context);
                }
            }
        }
        return mLcmBrightnessManager;
    }

    private void startHdrListenerThread() {
        this.mThread = new HandlerThread("HdrListener");
        if (this.mThread != null) {
            this.mThread.start();
            this.mHandler = new Handler(this.mThread.getLooper());
        }
    }

    private void stopHdrListenerThread() {
        if (this.mThread != null) {
            this.mThread.quitSafely();
            try {
                this.mThread.join();
            } catch (InterruptedException e) {
                VSlog.e(TAG, "InterruptedException:", e);
            }
            this.mThread = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void getDisplayInfo() {
        this.mWM = (WindowManager) this.mContext.getSystemService("window");
        if (this.mWM != null) {
            this.mDisplay = this.mWM.getDefaultDisplay();
        }
        if (this.mDisplay != null) {
            this.mWidth = this.mDisplay.getWidth();
            this.mHeight = this.mDisplay.getHeight();
        }
    }

    private void registerBinderService(String name, IBinder service) {
        if (service != null) {
            try {
                ServiceManager.addService(name, service);
                VSlog.d(TAG, "register " + name + " service ok");
            } catch (Throwable e) {
                VSlog.e(TAG, "Failure add " + name + " service:" + e);
            }
        }
    }

    public void systemReady() {
        registerBinderService(LcmContext.VIVO_LCM_BRIGHTNESS_SERVICE, new BinderService());
        if (VivoDisplayEnhanceManagerService.isIrisAvailable()) {
            this.mDisplayEnhanceConfig = DisplayEnhanceIrisConfig.getInstance(this.mContext);
        }
        this.mSre = VivoLcmSre.getInstance(this.mContext);
        this.mEsd = VivoLcmEsd.getInstance(this.mContext);
        this.mBrightnessPolicyService = VivoBrightnessPolicyService.getInstance(this.mContext);
        if (this.mVivoSurfaceControlBrightness != null) {
            this.mVivoSurfaceControlBrightness.systemReady();
        }
        if (LcmFeature.mSupportESS2) {
            this.mVivoEssService = VivoEssService.getInstance(this.mContext);
        }
        if (LcmFeature.mSupportDcPulseSetting || LcmFeature.mSupportDcDimmingPwm) {
            this.mPanelDimmingModeController = VivoPanelDimmingModeController.getInstance(this.mContext);
        }
        if (LcmFeature.mSupportPanelNodeController) {
            this.mVivoPanelNodeController = VivoPanelNodeController.getInstance(this.mContext);
        }
    }

    class HdrListener extends SurfaceControlHdrLayerInfoListener {
        HdrListener() {
        }

        public void onHdrInfoChanged(IBinder displayToken, int numberOfHdrLayers, int maxW, int maxH, int flags, float maxDesiredHdrSdrRatio) {
            AppHdrController appHdrController;
            if (VivoLcmBrightnessManager.this.mWidth == 0 && VivoLcmBrightnessManager.this.mHeight == 0) {
                VivoLcmBrightnessManager.this.getDisplayInfo();
            }
            if (!LcmFeature.mSupportBrUnifiedMapping && ((VivoLcmBrightnessManager.mSupportXdrVideo || VivoLcmBrightnessManager.mSupportXdrPhoto) && (appHdrController = AppHdrController.getInstance()) != null)) {
                appHdrController.onHdrInfoChanged(displayToken, numberOfHdrLayers, maxW, maxH, flags, maxDesiredHdrSdrRatio);
            }
            boolean isHdrLayerPresent = numberOfHdrLayers > 0 && ((float) (maxW * maxH)) >= ((float) (VivoLcmBrightnessManager.this.mWidth * VivoLcmBrightnessManager.this.mHeight)) * 0.2f;
            VSlog.d(VivoLcmBrightnessManager.TAG, "onHdrInfoChanged isHdrLayerPresent = " + isHdrLayerPresent + ", " + VivoLcmBrightnessManager.this.mWidth + "x" + VivoLcmBrightnessManager.this.mHeight + " hdr width=" + maxW + " hdr height=" + maxH);
            if (VivoLcmBrightnessManager.this.mIsHdrLayerPresent != isHdrLayerPresent) {
                VivoLcmBrightnessManager.this.mIsHdrLayerPresent = isHdrLayerPresent;
                if (VivoLcmBrightnessManager.this.mSre != null) {
                    VivoLcmBrightnessManager.this.mSre.onHdrChanged(VivoLcmBrightnessManager.this.mIsHdrLayerPresent);
                }
                if (VivoIrisBrightness.getExistInstance() != null) {
                    VivoIrisBrightness.getExistInstance().onHdrChange(VivoLcmBrightnessManager.this.mIsHdrLayerPresent);
                    return;
                }
                if (!VivoLcmBrightnessManager.mSupportXdrVideo && !VivoLcmBrightnessManager.mSupportXdrPhoto && !VivoLcmBrightnessManager.mSupportVSmoothBrightness) {
                    boolean useSurfaceControl = ((Boolean) VivoLcmBrightnessManager.this.mUseSurfaceControlList.get(displayToken)).booleanValue();
                    if (useSurfaceControl) {
                        VivoLcmBrightnessManager.this.mVivoSurfaceControlBrightness.onHdrChange(VivoLcmBrightnessManager.this.mIsHdrLayerPresent);
                    } else if (VivoLcmBrightnessManager.this.mVivoLcdHdrBrightness != null) {
                        VivoLcmBrightnessManager.this.mVivoLcdHdrBrightness.onHdrChange(VivoLcmBrightnessManager.this.mIsHdrLayerPresent);
                    }
                }
            }
        }
    }

    public void registerLcmCallback(final IBinder displayToken) {
        if (displayToken != null) {
            if (mSupportHdrRemap || mSupportXdrVideo || mSupportXdrPhoto) {
                this.mIsHdrLayerPresent = false;
                if (this.mHandler != null) {
                    this.mHandler.post(new Runnable() { // from class: com.android.server.display.brightness.VivoLcmBrightnessManager.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoLcmBrightnessManager.this.mHdrListener.unregister(displayToken);
                            VivoLcmBrightnessManager.this.mHdrListener.register(displayToken);
                        }
                    });
                }
            }
        }
    }

    public void registerSurfacecontrolProxy(IBinder iBinder, boolean z) {
        if (this.mVivoSurfaceControlBrightness != null) {
            this.mVivoSurfaceControlBrightness.registerSurfacecontrolProxy(iBinder, z);
        }
        boolean displayBrightnessSupport = SurfaceControl.getDisplayBrightnessSupport(iBinder);
        VSlog.i(TAG, "DisplayToken " + iBinder + ", default display " + z + ", surface control light status " + displayBrightnessSupport);
        this.mUseSurfaceControlDisplayIndexList.put(Integer.valueOf(!z ? 1 : 0), Boolean.valueOf(displayBrightnessSupport));
        this.mUseSurfaceControlList.put(iBinder, Boolean.valueOf(displayBrightnessSupport));
    }

    private boolean vivoUseSurfaceControlBrighntness(boolean useSurfaceControl) {
        if (!useSurfaceControl || this.mVivoSurfaceControlBrightness == null) {
            return false;
        }
        if (mSupportXdrPhoto || mSupportHdrRemap || mSupportHbmBlLvl || mSupportVSmoothBrightness) {
            return true;
        }
        return false;
    }

    public synchronized boolean setLcmBacklight(IBinder displayToken, int display, float sdrBacklight, float sdrNits, float backlight, float nits) {
        if (!LcmContext.mIsFoldable && !LcmContext.mIsFlip && display != 0) {
            return false;
        }
        float brightness = backlight > 0.0f ? backlight : 0.0f;
        int HardwareBrightness = LcmSensorManager.lcmFloat2LcmInt(brightness);
        int lcmBrightness = 65535 & HardwareBrightness;
        boolean useSurfaceControl = this.mUseSurfaceControlList.get(displayToken).booleanValue();
        VSlog.i(TAG, "DisplayToken " + displayToken + ", setLcmBacklight lcmFloat = " + backlight + ", brightness = " + lcmBrightness + ", useSurfaceControl status " + useSurfaceControl);
        if ((mSupportSmoothBrightness && VivoIrisBrightness.getExistInstance() != null) || !vivoUseSurfaceControlBrighntness(useSurfaceControl)) {
            VivoBrightness.getInstance();
            VivoBrightness.onBrightnessChanged(display, lcmBrightness);
        }
        if (mSupportSmoothBrightness && VivoIrisBrightness.getExistInstance() != null) {
            VivoIrisBrightness.getExistInstance().setBrightness(lcmBrightness);
        } else {
            if (!vivoUseSurfaceControlBrighntness(useSurfaceControl)) {
                return this.mIsHdrLayerPresent && this.mVivoLcdHdrBrightness != null;
            }
            this.mVivoSurfaceControlBrightness.setBrightness(displayToken, display, lcmBrightness);
        }
        return true;
    }

    public boolean setHbmState(boolean bIsHbm, int hbmBrightness) {
        VSlog.d(TAG, "setHbmState bIsHbm=" + bIsHbm);
        if (VivoIrisBrightness.getExistInstance() != null) {
            return VivoIrisBrightness.getExistInstance().setHbmState(bIsHbm, hbmBrightness);
        }
        return false;
    }

    public boolean setHbmState(int displayIndex, boolean bIsHbm, int hbmBrightness) {
        VSlog.d(TAG, "setHbmState bIsHbm = " + bIsHbm + ", display index " + displayIndex);
        boolean useSurfaceControl = this.mUseSurfaceControlDisplayIndexList.get(Integer.valueOf(displayIndex)).booleanValue();
        if (VivoIrisBrightness.getExistInstance() != null) {
            return VivoIrisBrightness.getExistInstance().setHbmState(bIsHbm, hbmBrightness);
        }
        if (this.mVivoSurfaceControlBrightness != null && useSurfaceControl) {
            return this.mVivoSurfaceControlBrightness.setHbmState(displayIndex, bIsHbm, hbmBrightness);
        }
        this.mSre.updateBlLevelToLcm(displayIndex, hbmBrightness);
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dumpInternal(PrintWriter pw) {
        pw.println(" dumpsys (VIVO_LCM_BRIGHTNESS_SERVICE)");
    }

    public class BinderService extends ILcmBrightnessInterface.Stub {
        public BinderService() {
        }

        public boolean setIrisStateForUD(boolean bEnable, int brightness) {
            long token = Binder.clearCallingIdentity();
            try {
                if (!VivoLcmBrightnessManager.mSupportSmoothBrightness) {
                    VSlog.e(VivoLcmBrightnessManager.TAG, "Not support smooth brightness");
                    Binder.restoreCallingIdentity(token);
                    return false;
                }
                return VivoLcmBrightnessManager.this.mDisplayEnhanceConfig.setIrisStateForUD(bEnable, brightness);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public boolean setIrisBrightness(int brightness, int brightnessMode) {
            long token = Binder.clearCallingIdentity();
            try {
                if (!VivoLcmBrightnessManager.mSupportSmoothBrightness) {
                    VSlog.e(VivoLcmBrightnessManager.TAG, "Not support smooth brightness");
                    Binder.restoreCallingIdentity(token);
                    return false;
                }
                return VivoLcmBrightnessManager.this.mDisplayEnhanceConfig.setIrisBrightness(brightness, brightnessMode);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public boolean setIrisBrightnessV2(int brightness, int brightnessMode) {
            long token = Binder.clearCallingIdentity();
            try {
                if (!VivoLcmBrightnessManager.mSupportSmoothBrightness) {
                    VSlog.e(VivoLcmBrightnessManager.TAG, "Not support smooth brightness");
                    Binder.restoreCallingIdentity(token);
                    return false;
                }
                return VivoLcmBrightnessManager.this.mDisplayEnhanceConfig.setIrisBrightnessV2(brightness, brightnessMode);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int mapToLcmBrightness(int brightness) {
            if (!VivoLcmBrightnessManager.mSupportSmoothBrightness) {
                VSlog.e(VivoLcmBrightnessManager.TAG, "Not support smooth brightness");
                return 0;
            }
            return VivoLcmBrightnessManager.this.mDisplayEnhanceConfig.mapToLcmBrightness(brightness);
        }

        public int mapToIrisBrightness(int brightness) {
            if (!VivoLcmBrightnessManager.mSupportSmoothBrightness) {
                VSlog.e(VivoLcmBrightnessManager.TAG, "Not support smooth brightness");
                return 0;
            }
            return VivoLcmBrightnessManager.this.mDisplayEnhanceConfig.mapToIrisBrightness(brightness);
        }

        public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            if (!DumpUtils.checkDumpPermission(VivoLcmBrightnessManager.this.mContext, VivoLcmBrightnessManager.TAG, pw)) {
                return;
            }
            long token = Binder.clearCallingIdentity();
            try {
                VivoLcmBrightnessManager.this.dumpInternal(pw);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public boolean setBrightnessPolicyLimitPercent(float limitPercent) {
            long token = Binder.clearCallingIdentity();
            try {
                return VivoLcmBrightnessManager.this.mBrightnessPolicyService.setBrightnessPolicyLimitPercent(limitPercent);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public boolean setBrightnessPolicyLimitPercentV2(float limitPercent, String rules) {
            long token = Binder.clearCallingIdentity();
            try {
                return VivoLcmBrightnessManager.this.mBrightnessPolicyService.setBrightnessPolicyLimitPercentV2(limitPercent, rules);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int getBrightnessPolicyPercent(int brightnessNit, int envLux) {
            long token = Binder.clearCallingIdentity();
            try {
                return VivoLcmBrightnessManager.this.mBrightnessPolicyService.getBrightnessPolicyPercent(brightnessNit, envLux);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public int mapSmoothBrightnessToRealBrightness(int brightness) {
            long token = Binder.clearCallingIdentity();
            try {
                if (VivoLcmBrightnessManager.mSupportVivoSmoothBrightness) {
                    return !LcmFeature.mSupportBrUnifiedMapping ? VivoLcmBrightnessManager.this.mapSmoothBrightnessToRealBrightnessNative(brightness) : brightness;
                }
                VSlog.d(VivoLcmBrightnessManager.TAG, "Not vivo support smooth brightness");
                Binder.restoreCallingIdentity(token);
                return 0;
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }

        public void setSmoothBrightnessEnable(boolean enable, int brightness) {
            long token = Binder.clearCallingIdentity();
            try {
                if (!VivoLcmBrightnessManager.mSupportVivoSmoothBrightness) {
                    VSlog.d(VivoLcmBrightnessManager.TAG, "Not vivo support smooth brightness");
                }
                VivoLcmBrightnessManager.this.setSmoothBrightnessEnableNative(enable, brightness);
            } finally {
                Binder.restoreCallingIdentity(token);
            }
        }
    }

    public int mapSmoothBrightnessToRealBrightnessNative(int brightness) {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        int result = -1;
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeInt(brightness);
            try {
                try {
                    flinger.transact(SURFACE_FLINGER_TRANSACTION_MAP_SMOOTH_BRIGHTNESS, data, reply, 0);
                    result = reply.readInt();
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to setColorModeNative");
                }
            } finally {
                data.recycle();
            }
        }
        return result;
    }

    public void setSmoothBrightnessEnableNative(boolean enable, int brightness) {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            if (LcmFeature.mSupportBrUnifiedMapping) {
                data.writeInt(enable ? 0 : 1);
            } else {
                data.writeInt(!enable ? 0 : 1);
            }
            data.writeInt(brightness);
            try {
                try {
                    if (!LcmFeature.mSupportBrUnifiedMapping) {
                        flinger.transact(SURFACE_FLINGER_TRANSACTION_SMOOTH_BRIGHTNESS_ENABLE, data, reply, 0);
                    } else {
                        flinger.transact(SURFACE_FLINGER_TRANSACTION_MARK_SMOOTH_RATIO, data, reply, 0);
                    }
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to setColorModeNative");
                }
            } finally {
                data.recycle();
            }
        }
    }
}
