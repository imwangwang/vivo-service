package com.android.server.display.color;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.IRemoteCallback;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.provider.Settings;
import com.android.server.display.DisplayControl;
import com.android.server.display.brightness.VivoPanelDimmingModeController;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.color.displayenhance.Sdr2HdrSwDisplayEnhanceController;
import com.android.server.display.common.callback.IVivoDisplayEventCallback;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.utils.ApplicationPackageObserver;
import com.android.server.display.common.utils.VivoDisplayEvent;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.SceneManager;
import java.util.HashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppHdrController implements PackageActivityListener, IVivoDisplayEventCallback {
    public static final int COLOR_MODE_APP_HDR = 304;
    public static final int HDR_NULL = 0;
    public static final int HDR_VIDEO = 1;
    private static final float IMAGE_PERCENT_OF_SCREEN_REQUIRED = 0.0f;
    private static final int MSG_ACQUIRE_FIX_FPS = 2;
    private static final int MSG_LCM_NIT = 1;
    private static final int MSG_LCM_NIT_MILLIS = 100;
    private static final int MSG_RELEASE_FIX_FPS = 3;
    private static final int MSG_REQUEST_UPDATE_LCM_BRIGHTNESS = 4;
    private static final int MSG_UPDATE_COLOR_MODE = 5;
    private static final int MSG_UPDATE_COLOR_MODE_DELAYED = 6;
    public static final int POWER_OFF = 0;
    public static final int POWER_ON = 1;
    public static final int SCENE_SNAPSHOT_WINDOW = 2097152;
    private static final int SURFACE_FLINGER_TRANSACTION_HDR_VIDEO_BRIGHTNESS_LEVEL = 1004;
    private static final int SURFACE_FLINGER_TRANSACTION_HDR_VIDEO_STATUS = 1005;
    private static final int SURFACE_FLINGER_TRANSACTION_POWER_STATE = 1007;
    private static final int SURFACE_FLINGER_TRANSACTION_SET_APP_HDR_BINDER = 31036;
    private static final int SURFACE_FLINGER_TRANSACTION_SET_XDR_ENABLE = 31030;
    private static final int SURFACE_FLINGER_TRANSACTION_VIDEO_BRIGHTNE_MULTIPLE = 31035;
    private static final int SURFACE_FLINGER_TRANSACTION_XDR_CONFIG = 1008;
    private static final int SURFACE_FLINGER_TRANSACTION_XDR_STATE = 1006;
    static final String TAG = "AppHdrController";
    private static final float VIDEO_PERCENT_OF_SCREEN_REQUIRED = 0.0f;
    private static final String VIVO_LCM_CURRENT_NIT = "vivo_lcm_current_nit";
    private static final String VIVO_LTPO_SETTING = "vivo_ltpo_setting";
    public static final String VIVO_SET_APP_HDR_DEBUG = "vivo_set_app_hdr_debug";
    private static final int XDR_BRIGHTESS_REFRESH_RATE = 120;
    public static final int XDR_PHOTO = 4;
    private static final int XDR_STATE_DECLINE = -1;
    private static final int XDR_STATE_HBM_DECLINING = 5;
    private static final int XDR_STATE_HBM_RISING = 3;
    private static final int XDR_STATE_IDLE = 0;
    private static final int XDR_STATE_NORMAL_DECLINING = 4;
    private static final int XDR_STATE_NORMAL_RISING = 2;
    private static final int XDR_STATE_RISE = 1;
    private static final int XDR_STATE_RISE_STEADY = 6;
    public static final int XDR_VIDEO = 2;
    private static volatile AppHdrController mAppHdrController = null;
    private static PhysicalDisplayManager mPhysicalDisplayManager = null;
    private Context mContext;
    private XdrConfig mCurXdrConfig;
    private String mCurrentActivityName;
    private VivoDispColor mDispColor;
    private Handler mHandler;
    private HandlerThread mHandlerThread;
    private boolean mLtpoEnabled;
    private int mReqConfigBits;
    private VivoColorManagerService mVivoColorManager;
    private boolean mAppHdrStatus = false;
    private int mBackModeForAppHDR = 0;
    private String mCurrentPackageName = "";
    private String mPrePackageName = "";
    private ContentObserver mContentObserver = null;
    private Sdr2HdrSwDisplayEnhanceController mSdr2HdrSwController = null;
    private final Object mHdrVideoLock = new Object();
    private final Object mObjectLock = new Object();
    private Binder mAppHdrBinder = null;
    private boolean mInHdrVideoStage = false;
    private final HashMap<String, HashMap<IBinder, RemoteCallbackWrapper>> mAppHdrCallbackList = new HashMap<>();
    private long mHandle = -1;
    private int mActiveRefreshRate = 120;
    private int mActiveConfigBits = 0;
    private int mXdrFixFrameRate = 120;
    public final Object mLock = new Object();
    private int mWidth = 0;
    private int mHeight = 0;
    private boolean mIsHdrLayerPresent = false;
    private int mHdrType = 0;
    private int mHdrInfoFlags = 0;
    private int mPowerState = 1;
    private boolean mWaitToRequestXdrFps = false;
    private boolean mSyncBrightnessEnable = false;
    private boolean mXdrFpsEnable = false;
    private HashMap<IBinder, XdrConfig> mDisplayXdrConfigs = new HashMap<>();
    private boolean mNeedRetryUpdateColor = true;
    private final IBinder.DeathRecipient mAppHdrBinderDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.display.color.AppHdrController.1
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            if (AppHdrController.this.mAppHdrBinder != null) {
                AppHdrController.this.mAppHdrBinder.unlinkToDeath(this, 0);
                AppHdrController.this.mAppHdrBinder = null;
            }
        }
    };

    private AppHdrController(Context context, VivoColorManagerService colorManager) {
        this.mVivoColorManager = null;
        this.mReqConfigBits = 0;
        this.mLtpoEnabled = false;
        this.mDispColor = null;
        this.mContext = context.getApplicationContext();
        this.mVivoColorManager = colorManager;
        if (!LcmFeature.mSupportBrUnifiedMapping) {
            initAppHdrBinder();
        }
        ApplicationPackageObserver.getInstance(context).registerListener(this);
        VivoDisplayEvent.getInstance();
        VivoDisplayEvent.registerDisplayEventListener(this);
        startAppHdrControllerThread();
        mPhysicalDisplayManager = PhysicalDisplayManager.getInstance();
        this.mLtpoEnabled = isLtpoLowerLimitFrameRateEnable();
        if (this.mSyncBrightnessEnable) {
            this.mReqConfigBits = RefreshRateAdjuster.getInstance().getFixedRefreshRateConfigBits(this.mXdrFixFrameRate, 0);
        }
        this.mDispColor = VivoDispColor.getInstance(this.mContext);
    }

    public static AppHdrController getInstance(Context context, VivoColorManagerService colorManager) {
        if (mAppHdrController == null) {
            synchronized (AppHdrController.class) {
                if (mAppHdrController == null) {
                    mAppHdrController = new AppHdrController(context, colorManager);
                }
            }
        }
        return mAppHdrController;
    }

    public static AppHdrController getInstance() {
        if (mAppHdrController != null) {
            return mAppHdrController;
        }
        return null;
    }

    private void startAppHdrControllerThread() {
        this.mHandlerThread = new HandlerThread(TAG, 0);
        if (this.mHandlerThread != null) {
            this.mHandlerThread.start();
            this.mHandler = new AppHdrControllerHandler(this.mHandlerThread.getLooper());
        }
    }

    private void stopAppHdrControllerThread() {
        if (this.mHandlerThread != null) {
            this.mHandlerThread.quitSafely();
        }
        try {
            this.mHandlerThread.join();
        } catch (InterruptedException e) {
            VSlog.e(TAG, "InterruptedException:", e);
        }
        this.mHandlerThread = null;
    }

    private final class XdrConfig {
        public boolean mSyncBrightnessEnable;
        public boolean mXdrFpsEnable;

        private XdrConfig() {
            this.mSyncBrightnessEnable = false;
            this.mXdrFpsEnable = false;
        }
    }

    public void onHdrInfoChanged(final IBinder displayToken, final int numberOfHdrLayers, final int maxW, final int maxH, final int flags, final float maxDesiredHdrSdrRatio) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.display.color.AppHdrController$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onHdrInfoChanged$0(flags, displayToken, numberOfHdrLayers, maxW, maxH, maxDesiredHdrSdrRatio);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onHdrInfoChanged$0(int flags, IBinder displayToken, int numberOfHdrLayers, int maxW, int maxH, float maxDesiredHdrSdrRatio) {
        synchronized (this.mLock) {
            if ((2097152 & flags) != 0) {
                VSlog.i(TAG, "snapshot window appears, suspend XDR activation");
                return;
            }
            XdrConfig config = this.mDisplayXdrConfigs.get(displayToken);
            if (config != null) {
                this.mCurXdrConfig = config;
                this.mSyncBrightnessEnable = config.mSyncBrightnessEnable;
                this.mXdrFpsEnable = config.mXdrFpsEnable;
            }
            boolean isHdrLayerPresent = numberOfHdrLayers > 0 && ((float) (maxW * maxH)) >= ((float) (this.mWidth * this.mHeight)) * 0.0f;
            VSlog.i(TAG, "maxW " + maxW + ", maxH " + maxH + ", isHdr " + isHdrLayerPresent + ", flags " + flags + ", desired ratio " + maxDesiredHdrSdrRatio + ", areal percent 0.0");
            if (this.mIsHdrLayerPresent != isHdrLayerPresent) {
                this.mIsHdrLayerPresent = isHdrLayerPresent;
                boolean requestXdrFps = false;
                if ((flags & 4) != 0) {
                    this.mHdrType = 4;
                    requestXdrFps = this.mXdrFpsEnable;
                } else if ((flags & 2) != 0) {
                    this.mHdrType = 2;
                    requestXdrFps = this.mXdrFpsEnable;
                } else if ((flags & 1) != 0) {
                    this.mHdrType = 1;
                } else {
                    this.mHdrType = 0;
                    if ((this.mHdrInfoFlags & 4) != 0 || (this.mHdrInfoFlags & 2) != 0) {
                        requestXdrFps = this.mXdrFpsEnable;
                    }
                }
                synchronized (this.mLock) {
                    if (this.mPowerState == 1) {
                        if (requestXdrFps) {
                            requestXdrBrightnessRefreshRate();
                        } else {
                            setXdrEnabled(isHdrLayerPresent);
                        }
                    } else if (requestXdrFps && isHdrLayerPresent) {
                        this.mWaitToRequestXdrFps = true;
                    } else {
                        setXdrEnabled(isHdrLayerPresent);
                    }
                }
            } else if ((1 & this.mHdrInfoFlags) != 0 && (flags & 1) == 0 && (flags & 4) != 0) {
                VSlog.i(TAG, "Hdr video switch to xdr photo case");
                this.mHdrType = 4;
                setXdrEnabled(false);
                requestXdrBrightnessRefreshRate();
            }
            this.mHdrInfoFlags = flags;
        }
    }

    private long getPhysicalDisplayIdByToken(IBinder displayToken) {
        long[] physicalDisplayIds = DisplayControl.getPhysicalDisplayIds();
        if (physicalDisplayIds == null || physicalDisplayIds.length == 0) {
            return 0L;
        }
        for (int i = 0; i < physicalDisplayIds.length; i++) {
            if (displayToken == DisplayControl.getPhysicalDisplayToken(physicalDisplayIds[i])) {
                return physicalDisplayIds[i];
            }
        }
        return 0L;
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayEventCallback
    public void onLcmConfigLoaded(IBinder displayToken, VivoDisplayEvent.LcmConfig config) {
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayEventCallback
    public void handleHdrSdrNitsChanged(IBinder displayToken, float displayNits, float sdrNits) {
        if (LcmFeature.mSupportBrUnifiedMapping) {
            setCurLcmNit((int) displayNits);
        }
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayEventCallback
    public void onHotplug(long timestampNanos, IBinder displayToken, boolean connected) {
    }

    @Override // com.android.server.display.common.callback.IVivoDisplayEventCallback
    public void onModeChanged(long timestampNanos, IBinder displayToken, int modeId, int width, int height) {
        if (this.mWidth != width || this.mHeight != height) {
            this.mWidth = width;
            this.mHeight = height;
            VSlog.i(TAG, "modeId " + modeId + ", width " + width + ", height " + height);
        }
        if (mPhysicalDisplayManager == null && !this.mSyncBrightnessEnable) {
            return;
        }
        synchronized (this.mLock) {
            if (GlobalConfigs.IS_SUPPORTED) {
                long physicalDisplayId = getPhysicalDisplayIdByToken(displayToken);
                PhysicalDisplay display = mPhysicalDisplayManager.getPhysicalDisplay(physicalDisplayId);
                if (display != null && display.isMultiConfig()) {
                    this.mActiveRefreshRate = display.getSupportedConfigs().get(modeId).fps;
                    this.mActiveConfigBits = display.getSupportedConfigs().get(modeId).configBits;
                    if (this.mActiveRefreshRate == this.mXdrFixFrameRate && this.mActiveConfigBits == this.mReqConfigBits && this.mHandle > 0) {
                        if (this.mHandler.hasMessages(4)) {
                            this.mHandler.removeMessages(4);
                        }
                        this.mHandler.sendEmptyMessage(4);
                    }
                }
            }
        }
    }

    public void ltpoLowerLimitFrameRateInit(boolean enabled) {
        this.mLtpoEnabled = enabled;
        VSlog.i(TAG, "AppHdrController init, ltpoEnabled " + this.mLtpoEnabled);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isLtpoLowerLimitFrameRateEnable() {
        if (!LcmFeature.mSupportLtpoMinFps) {
            return false;
        }
        int ltpoState = Settings.System.getIntForUser(this.mContext.getContentResolver(), VIVO_LTPO_SETTING, 0, -2);
        return ltpoState == 1;
    }

    private void setLtpoLowerLimitFrameRateEnable(boolean z) {
        if (LcmFeature.mSupportLtpoMinFps) {
            VSlog.i(TAG, "setLtpoLowerLimitFrameRateEnable: " + z);
            Settings.System.putIntForUser(this.mContext.getContentResolver(), VIVO_LTPO_SETTING, z ? 1 : 0, -2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestXdrBrightnessRefreshRate() {
        if (this.mHandler.hasMessages(3)) {
            VSlog.d(TAG, "Has msg relase xdr fix frame rate,remove it!");
            this.mHandler.removeMessages(3);
        }
        if (this.mHandler.hasMessages(2)) {
            VSlog.d(TAG, "Has msg acquire xdr fix frame rate,remove it!");
            this.mHandler.removeMessages(2);
        }
        VSlog.i(TAG, "requestXdrBrightnessRefreshRate, ltpoEnabled " + this.mLtpoEnabled);
        if (this.mLtpoEnabled) {
            this.mHandler.sendEmptyMessageDelayed(2, 16L);
        } else {
            this.mHandler.sendEmptyMessage(2);
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundPackageChanged(String name) {
        synchronized (this.mObjectLock) {
            this.mPrePackageName = this.mCurrentPackageName;
            this.mCurrentPackageName = name;
        }
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onSplitModeChanged(boolean isSplitMode) {
    }

    @Override // com.android.server.display.common.callback.PackageActivityListener
    public void onForegroundActivityChanged(String name, int state) {
        if (state == 1) {
            synchronized (this.mObjectLock) {
                this.mCurrentActivityName = name;
            }
        }
    }

    public void updateAppHDRState(boolean isOpenHdr) {
        if (this.mHandler.hasMessages(5)) {
            this.mHandler.removeMessages(5);
            this.mHandler.sendMessage(this.mHandler.obtainMessage(5, Boolean.valueOf(isOpenHdr)));
        } else {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(5, Boolean.valueOf(isOpenHdr)));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlerAppHdrColorMode(boolean isOpenHdr) {
        VSlog.i(TAG, " isOpenHdr =" + isOpenHdr + " retry = " + this.mNeedRetryUpdateColor);
        if (!LcmFeature.mSupportVideoHdrSw) {
            if (!isOpenHdr) {
                if (this.mVivoColorManager.getColorModeControllerInstance().getActualColorModeSetting() == 304) {
                    this.mVivoColorManager.getColorModeControllerInstance().setActualColorModeSetting(this.mBackModeForAppHDR);
                    return;
                }
                return;
            } else {
                if (isWhiteListPackage()) {
                    int curColorMode = this.mVivoColorManager.getColorModeControllerInstance().getActualColorModeSetting();
                    VSlog.i(TAG, " curColorMode =" + curColorMode);
                    if (curColorMode != 304) {
                        this.mBackModeForAppHDR = curColorMode;
                        this.mVivoColorManager.getColorModeControllerInstance().setActualColorModeSetting(304);
                        return;
                    }
                    return;
                }
                return;
            }
        }
        if (this.mSdr2HdrSwController == null) {
            this.mSdr2HdrSwController = Sdr2HdrSwDisplayEnhanceController.getInstance(this.mVivoColorManager, this.mContext);
        }
        if (this.mSdr2HdrSwController != null) {
            if (isOpenHdr) {
                if (isWhiteListPackage()) {
                    this.mSdr2HdrSwController.enterAppHDR();
                    return;
                } else {
                    if (this.mNeedRetryUpdateColor) {
                        this.mNeedRetryUpdateColor = false;
                        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(6, Boolean.valueOf(isOpenHdr)), 500L);
                        return;
                    }
                    return;
                }
            }
            this.mSdr2HdrSwController.exitAppHDR();
            this.mNeedRetryUpdateColor = true;
        }
    }

    public boolean getAppHdrDebugState() {
        String debug = Settings.System.getStringForUser(this.mContext.getContentResolver(), VIVO_SET_APP_HDR_DEBUG, -2);
        if (debug == null) {
            return false;
        }
        return debug.equals("true");
    }

    public void setCurLcmNit(int brightnessNit) {
        if (this.mHandler.hasMessages(1)) {
            this.mHandler.removeMessages(1);
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(1, brightnessNit, 0), 100L);
        } else {
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(1, brightnessNit, 0), 100L);
        }
    }

    public void setAppHdrStatus(int value) {
        updateAppHDRState(value == 1);
    }

    public boolean isSupportAppHdr() {
        return LcmFeature.mSupportAppHdr;
    }

    public boolean isHdrVideoStage() {
        boolean z;
        synchronized (this.mHdrVideoLock) {
            z = this.mInHdrVideoStage;
        }
        return z;
    }

    public void setXdrEnabled(boolean z) {
        IBinder service = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (service != null) {
            Parcel parcelObtain = Parcel.obtain();
            Parcel parcelObtain2 = Parcel.obtain();
            parcelObtain.writeInterfaceToken("android.ui.ISurfaceComposer");
            parcelObtain.writeInt(z ? 1 : 0);
            parcelObtain.writeInt(this.mHdrType);
            try {
                try {
                    service.transact(SURFACE_FLINGER_TRANSACTION_SET_XDR_ENABLE, parcelObtain, parcelObtain2, 0);
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to triggerXdrBrightness");
                }
            } finally {
                parcelObtain.recycle();
            }
        }
    }

    public void setVideoBrightenMultiple(float multiple) {
        IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
        if (flinger != null) {
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            data.writeInterfaceToken("android.ui.ISurfaceComposer");
            data.writeFloat(multiple);
            try {
                try {
                    flinger.transact(31035, data, reply, 0);
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Failed to setVideoBrightenMultiple");
                }
            } finally {
                data.recycle();
            }
        }
    }

    private void initAppHdrBinder() {
        this.mAppHdrBinder = new AppHdrBinder();
        if (this.mAppHdrBinder != null) {
            this.mAppHdrBinder.linkToDeath(this.mAppHdrBinderDeathRecipient, 0);
            IBinder flinger = ServiceManager.getService(LcmContext.SURFACE_FLINGER);
            if (flinger != null) {
                Parcel data = Parcel.obtain();
                Parcel reply = Parcel.obtain();
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeStrongBinder(this.mAppHdrBinder);
                try {
                    try {
                        flinger.transact(SURFACE_FLINGER_TRANSACTION_SET_APP_HDR_BINDER, data, reply, 0);
                    } catch (RemoteException e) {
                        VSlog.e(TAG, "Failed to initAppHdrBinder");
                    }
                } finally {
                    data.recycle();
                }
            }
        }
    }

    public void onXdrRegionsChanged(boolean changed) {
        if (this.mXdrFpsEnable) {
            if (!changed) {
                if (this.mHandler.hasMessages(3)) {
                    this.mHandler.removeMessages(3);
                    this.mHandler.sendEmptyMessage(3);
                    return;
                }
                return;
            }
            if (this.mHandler.hasMessages(3)) {
                this.mHandler.removeMessages(3);
                this.mHandler.sendEmptyMessageDelayed(3, 100L);
            }
        }
    }

    public void registerAppHdrCallBack(String packageName, IRemoteCallback callBack) {
        synchronized (this.mAppHdrCallbackList) {
            HashMap<IBinder, RemoteCallbackWrapper> packageCallBackList = this.mAppHdrCallbackList.get(packageName);
            if (packageCallBackList == null) {
                packageCallBackList = new HashMap<>();
                this.mAppHdrCallbackList.put(packageName, packageCallBackList);
            }
            RemoteCallbackWrapper remoteCallbackWrapper = new RemoteCallbackWrapper(packageName, callBack);
            packageCallBackList.put(callBack.asBinder(), remoteCallbackWrapper);
            remoteCallbackWrapper.linkToDeath();
            VSlog.i(TAG, "registerAppHdrCallBack: packageName = " + packageName + ": registerAppHdrCallBack  successfully");
        }
    }

    public void unregisterAppHdrCallBack(String packageName, IRemoteCallback callBack) {
        synchronized (this.mAppHdrCallbackList) {
            HashMap<IBinder, RemoteCallbackWrapper> packageCallBackList = this.mAppHdrCallbackList.get(packageName);
            if (packageCallBackList == null) {
                return;
            }
            IBinder iBinder = callBack.asBinder();
            RemoteCallbackWrapper remoteCallbackWrapper = packageCallBackList.get(iBinder);
            if (remoteCallbackWrapper != null) {
                remoteCallbackWrapper.unlinkToDeath();
                packageCallBackList.remove(iBinder);
            }
            VSlog.i(TAG, "registerAppHdrCallBack: packageName = " + packageName + ": unregisterAppHdrCallBack  successfully");
        }
    }

    private final class RemoteCallbackWrapper implements IBinder.DeathRecipient {
        IBinder appBinder;
        IRemoteCallback mCallback;
        String packageName;

        RemoteCallbackWrapper(String pkgName, IRemoteCallback callback) {
            this.appBinder = callback.asBinder();
            this.packageName = pkgName;
            this.mCallback = callback;
        }

        public IRemoteCallback getCallback() {
            return this.mCallback;
        }

        public void linkToDeath() throws RemoteException {
            try {
                this.appBinder.linkToDeath(this, 0);
            } catch (RemoteException e) {
                VSlog.e(AppHdrController.TAG, "linkToDeath fail, binder = " + this.appBinder);
            }
        }

        public void unlinkToDeath() {
            this.appBinder.unlinkToDeath(this, 0);
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            synchronized (AppHdrController.this.mAppHdrCallbackList) {
                VSlog.i(AppHdrController.TAG, "RemoteCallbackDeathRecipient dead " + this + ",binder = " + this.appBinder);
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = (HashMap) AppHdrController.this.mAppHdrCallbackList.get(this.packageName);
                unlinkToDeath();
                pkgCallbackLists.remove(this.appBinder);
                if (pkgCallbackLists.size() <= 0) {
                    AppHdrController.this.updateAppHDRState(false);
                }
            }
        }
    }

    public boolean isWhiteListActivity() {
        boolean z;
        synchronized (this.mObjectLock) {
            z = "com.youku.ui.activity.DetailActivity".equals(this.mCurrentActivityName) || "com.youku.android.smallvideo.entry.SmallVideoLandingActivity".equals(this.mCurrentActivityName) || "com.youku.zrealauth.activity.MainActivity".equals(this.mCurrentActivityName) || "com.youku.zrealauth.activity.OprPlayer2VActivity".equals(this.mCurrentActivityName) || "com.x.youku_test.MainActivity".equals(this.mCurrentActivityName) || "com.example.youkutestapp.MainActivity".equals(this.mCurrentActivityName) || getAppHdrDebugState();
        }
        return z;
    }

    private boolean isWhiteListPackage() {
        boolean z;
        synchronized (this.mObjectLock) {
            z = "com.youku.phone".equals(this.mCurrentPackageName) || ("com.bbk.launcher2".equals(this.mCurrentPackageName) && "com.youku.phone".equals(this.mPrePackageName));
        }
        return z;
    }

    private class AppHdrControllerHandler extends Handler {
        public AppHdrControllerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    AppHdrController.this.handlerSendResult(msg.arg1);
                    break;
                case 2:
                    AppHdrController.this.acquireRefreshRate(AppHdrController.this.mXdrFixFrameRate);
                    AppHdrController.this.mHandler.sendEmptyMessageDelayed(4, 100L);
                    break;
                case 3:
                    AppHdrController.this.releaseRefreshRate();
                    if (!AppHdrController.this.isLtpoLowerLimitFrameRateEnable()) {
                        boolean unused = AppHdrController.this.mLtpoEnabled;
                        break;
                    }
                    break;
                case 4:
                    AppHdrController.this.setXdrEnabled(AppHdrController.this.mIsHdrLayerPresent);
                    break;
                case 5:
                case 6:
                    AppHdrController.this.handlerAppHdrColorMode(((Boolean) msg.obj).booleanValue());
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlerSendResult(int lcmNit) {
        synchronized (this.mAppHdrCallbackList) {
            if (this.mAppHdrCallbackList.isEmpty()) {
                return;
            }
            Bundle bundle = new Bundle();
            bundle.putInt("LcmNit", lcmNit);
            for (String packageName : this.mAppHdrCallbackList.keySet()) {
                HashMap<IBinder, RemoteCallbackWrapper> pkgCallbackLists = this.mAppHdrCallbackList.get(packageName);
                for (IBinder iBinder : pkgCallbackLists.keySet()) {
                    RemoteCallbackWrapper remoteCallbackWrapper = pkgCallbackLists.get(iBinder);
                    if (remoteCallbackWrapper != null) {
                        try {
                            if (remoteCallbackWrapper.getCallback() != null) {
                                remoteCallbackWrapper.getCallback().sendResult(bundle);
                            }
                        } catch (RemoteException e) {
                            VSlog.i(TAG, e.toString());
                        }
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acquireRefreshRate(int rate) {
        synchronized (this.mLock) {
            if (this.mHandle < 0) {
                Process.myPid();
                if (this.mSyncBrightnessEnable) {
                    this.mReqConfigBits = RefreshRateAdjuster.getInstance().getFixedRefreshRateConfigBits(this.mXdrFixFrameRate, 0);
                }
                VSlog.d(TAG, "acquire refresh rate to " + rate + ", reqconfigBits " + this.mReqConfigBits + ", mLtpoEnabled " + this.mLtpoEnabled);
                this.mHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.POWER_SCENE, "XdrBrightness", -1, 0, 500, 0, this.mReqConfigBits, 0, 100, 0, 0, Process.myPid(), 0);
                if (this.mHandle < 0) {
                    VSlog.e(TAG, "acquireRefreshRate fail");
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void releaseRefreshRate() {
        synchronized (this.mLock) {
            if (this.mHandle > 0) {
                VSlog.i(TAG, "releaseRefreshRate");
                RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mHandle);
                this.mHandle = -1L;
            }
        }
    }

    class AppHdrBinder extends Binder {
        AppHdrBinder() {
        }

        @Override // android.os.Binder
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            switch (code) {
                case 1004:
                    int brightnessNit = data.readInt();
                    AppHdrController.this.setCurLcmNit(brightnessNit);
                    if (!LcmFeature.mSupportHighBrightnessLut && AppHdrController.this.mDispColor != null) {
                        AppHdrController.this.mDispColor.onBrightnessNitsChanged(brightnessNit);
                    }
                    if (LcmFeature.mDcPulseSwitchPoint > 0 && VivoPanelDimmingModeController.getExistInstance() != null) {
                        VivoPanelDimmingModeController.getExistInstance().onBrightnessNitChanged(brightnessNit);
                        break;
                    }
                    break;
                case 1005:
                    synchronized (AppHdrController.this.mHdrVideoLock) {
                        AppHdrController.this.mInHdrVideoStage = data.readBoolean();
                        AppHdrController.this.updateAppHDRState(AppHdrController.this.mInHdrVideoStage);
                    }
                    break;
                case 1006:
                    int xdrState = data.readInt();
                    if ((AppHdrController.this.mXdrFpsEnable && xdrState == 0) || xdrState == 6) {
                        AppHdrController.this.mHandler.sendEmptyMessageDelayed(3, 100L);
                        break;
                    }
                    break;
                case 1007:
                    synchronized (AppHdrController.this.mLock) {
                        int state = data.readInt();
                        if (AppHdrController.this.mXdrFpsEnable && AppHdrController.this.mPowerState == 0 && state == 1 && AppHdrController.this.mWaitToRequestXdrFps) {
                            AppHdrController.this.mWaitToRequestXdrFps = false;
                            AppHdrController.this.requestXdrBrightnessRefreshRate();
                        }
                        AppHdrController.this.mPowerState = state;
                    }
                    break;
                case 1008:
                    IBinder token = data.readStrongBinder();
                    XdrConfig config = (XdrConfig) AppHdrController.this.mDisplayXdrConfigs.get(token);
                    if (config == null) {
                        config = new XdrConfig();
                    }
                    config.mSyncBrightnessEnable = data.readBoolean();
                    config.mXdrFpsEnable = data.readBoolean();
                    AppHdrController.this.mDisplayXdrConfigs.put(token, config);
                    AppHdrController.this.mCurXdrConfig = config;
                    AppHdrController.this.mSyncBrightnessEnable = config.mSyncBrightnessEnable;
                    AppHdrController.this.mXdrFpsEnable = config.mXdrFpsEnable;
                    VSlog.i(AppHdrController.TAG, "init xdr config XdrFpsEnable " + AppHdrController.this.mXdrFpsEnable);
                    break;
                default:
                    VSlog.i(AppHdrController.TAG, "error code = " + code);
                    break;
            }
            return super.onTransact(code, data, reply, flags);
        }
    }
}
