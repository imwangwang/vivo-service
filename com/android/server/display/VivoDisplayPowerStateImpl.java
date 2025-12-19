package com.android.server.display;

import android.content.Context;
import android.database.ContentObserver;
import android.hardware.biometrics.face.FaceKeyguardInternal;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.display.VivoDisplayStateInternal;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.Trace;
import android.provider.Settings;
import android.util.FtFeature;
import android.view.DisplayInfo;
import com.android.server.LocalServices;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.policy.WindowManagerPolicy;
import com.android.server.power.PowerDataReport;
import com.android.server.power.PowerManagerService;
import com.vivo.fingerprint.external.VSlog;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import java.util.concurrent.ConcurrentHashMap;
import vivo.app.VivoFrameworkFactory;

/* loaded from: classes.dex */
public class VivoDisplayPowerStateImpl implements IVivoDisplayPowerState {
    private static boolean DEBUG = false;
    private static final boolean IS_ENG = Build.TYPE.equals("eng");
    private static final boolean IS_LOG_CTRL_OPEN = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final String KEY_VIVO_LOG_CTRL = "persist.sys.log.ctrl";
    private static final String NIGHTPEARL_IS_SHOWING = "nightpearl_is_showing";
    private static final String TAG = "VivoDisplayPowerState";
    private Context mContext;
    private Handler mDisplayManagerHandler;
    private DisplayManagerInternal mDisplayManagerInternal;
    DisplayPowerState mDisplayPowerState;
    private FaceKeyguardInternal mFaceUnlockController;
    private FingerprintDisplayPowerState mFpDisplayPowerState;
    private Handler mHandler;
    private boolean mIsNightpearlEnabled;
    private SettingsObserver mSettingsObserver;
    private IBinder mSurfaceFlinger;
    private VivoDisplayStateInternal mVivoDisplayStateInternal;
    private WindowManagerPolicy mWindowManagerPolicy;
    private boolean mIsNightpearlSupport = FtFeature.isFeatureSupport("vivo.software.nightpearl");
    IBinder.DeathRecipient mDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.display.VivoDisplayPowerStateImpl.1
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VSlog.w(VivoDisplayPowerStateImpl.TAG, "binderDied");
            VivoDisplayPowerStateImpl.this.mSurfaceFlinger = null;
        }
    };
    private final ConcurrentHashMap<String, Integer> mLastBacklightMap = new ConcurrentHashMap<>();
    private PowerDataReport mPowerDataReport = PowerDataReport.getInstance();

    static {
        DEBUG = IS_LOG_CTRL_OPEN || IS_ENG;
    }

    public VivoDisplayPowerStateImpl(DisplayPowerState displayPowerState, Context context, Handler handler) {
        this.mIsNightpearlEnabled = true;
        this.mContext = context;
        this.mHandler = handler;
        this.mDisplayPowerState = displayPowerState;
        this.mFpDisplayPowerState = new FingerprintDisplayPowerState(this.mContext, this.mDisplayPowerState);
        this.mSettingsObserver = new SettingsObserver(this.mHandler);
        this.mIsNightpearlEnabled = 1 == Settings.System.getIntForUser(this.mContext.getContentResolver(), NIGHTPEARL_IS_SHOWING, 0, -2);
        this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(NIGHTPEARL_IS_SHOWING), false, this.mSettingsObserver, -1);
        this.mVivoDisplayStateInternal = (VivoDisplayStateInternal) LocalServices.getService(VivoDisplayStateInternal.class);
        this.mWindowManagerPolicy = (WindowManagerPolicy) LocalServices.getService(WindowManagerPolicy.class);
        this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        if (this.mDisplayManagerInternal != null) {
            this.mDisplayManagerHandler = this.mDisplayManagerInternal.getDisplayManagerHandler();
        }
        this.mFaceUnlockController = (FaceKeyguardInternal) LocalServices.getService(FaceKeyguardInternal.class);
    }

    public void setDebug() {
        DisplayPowerState.DEBUG = DEBUG;
    }

    public void setIsScreenOnAnimation(boolean screenOnAnimation) {
        if (this.mDisplayPowerState.mColorFade != null) {
            this.mDisplayPowerState.mColorFade.setIsScreenOnAnimation(screenOnAnimation);
        }
    }

    public void setColorFadeStyle(int colorFadeStyle) {
        if (this.mDisplayPowerState.mColorFade != null) {
            this.mDisplayPowerState.mColorFade.setColorFadeStyle(colorFadeStyle);
        }
    }

    public void setOffReason(int offReason) {
        if (this.mDisplayPowerState.mColorFade != null) {
            this.mDisplayPowerState.mColorFade.setOffReason(offReason);
        }
    }

    public float judgeBrightness() {
        if (this.mDisplayPowerState.mScreenState == 1 || this.mDisplayPowerState.mColorFadeLevel <= 0.05f) {
            return -1.0f;
        }
        float brightness = this.mDisplayPowerState.mScreenBrightness;
        return brightness;
    }

    public void setWakeReason(String reason) {
        if (this.mDisplayPowerState.mColorFade != null) {
            this.mDisplayPowerState.mColorFade.setWakeReason(reason);
        }
    }

    public void setKeyguardColorFadeGlobal(boolean keyguardColorFadeGlobal) {
        if (this.mDisplayPowerState.mColorFade != null) {
            this.mDisplayPowerState.mColorFade.setKeyguardColorFadeGlobal(keyguardColorFadeGlobal);
        }
    }

    public boolean isNeedBlockBrightness() {
        return this.mFpDisplayPowerState.isNeedBlockBrightness();
    }

    public void setForceDisplayStateIfNeed(int actualState) {
        this.mFpDisplayPowerState.setForceDisplayStateIfNeed(actualState);
    }

    public void updateForceScreenState(int actualState) {
        this.mFpDisplayPowerState.updateForceScreenState(actualState);
    }

    public void setForceDisplayState(Object lock, int actualState, int pendingState) {
        this.mFpDisplayPowerState.setForceDisplayState(lock, actualState, pendingState);
    }

    public float getLcmBrightnessInvisible(float brightness, boolean invisibleBrightChange, int displayID) {
        return VivoSensorImpl.getInstance(this.mContext).getLcmBrightnessInvisible(brightness, invisibleBrightChange, displayID);
    }

    public void dummy() {
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoDisplayPowerStateImpl.this.mIsNightpearlEnabled = 1 == Settings.System.getIntForUser(VivoDisplayPowerStateImpl.this.mContext.getContentResolver(), VivoDisplayPowerStateImpl.NIGHTPEARL_IS_SHOWING, 0, -2);
            VSlog.i(VivoDisplayPowerStateImpl.TAG, "Nightpearl status changed to:" + VivoDisplayPowerStateImpl.this.mIsNightpearlEnabled);
        }
    }

    public boolean isNightpearlEnabled() {
        if (DeviceStateProviderImpl.mIsFoldPhone || DeviceStateProviderImpl.mIsFlipPhone) {
            return true;
        }
        return this.mIsNightpearlSupport && this.mIsNightpearlEnabled;
    }

    public void stopObserver() {
        if (this.mSettingsObserver != null) {
            this.mContext.getContentResolver().unregisterContentObserver(this.mSettingsObserver);
        }
    }

    public void setStepTime(int stage, long time) {
        if (this.mPowerDataReport == null) {
            this.mPowerDataReport = PowerDataReport.getInstance();
        }
        this.mPowerDataReport.setStepTime(stage, time);
    }

    public void notifyDisplayStateOrBrightnessChangedBegin(int displayId, int state, float brightnessState, float sdrBrightnessState, boolean stateChanged, boolean backlightChanged) {
        int mappedBacklight = SensorConfig.algo2Lcm4Light(brightnessState);
        if (stateChanged) {
            notifyNightPeal(displayId, state);
            hideVivoDisplayOverlayLayerAndAOD(displayId, state);
        }
        notifyBacklightOrStateChangeBegin(displayId, state, mappedBacklight);
        if (this.mFaceUnlockController != null) {
            this.mFaceUnlockController.onDisplayStateChanged(displayId, state, mappedBacklight);
        } else {
            VSlog.w(TAG, "notify face service proxy failed");
        }
    }

    public void notifyDisplayStateOrBrightnessChangedEnd(int displayId, int state, float brightnessState, float sdrBrightnessState, boolean stateChanged, boolean backlightChanged) {
        int mappedBacklight = SensorConfig.algo2Lcm4Light(brightnessState);
        notifyBacklightOrStateChangeEnd(displayId, state, mappedBacklight);
        notifyWindowPolicyBacklightOrStateChange(displayId, state, mappedBacklight);
        notifyTouchScreenService(displayId, state, brightnessState, stateChanged, backlightChanged);
    }

    private void notifyNightPeal(int displayId, int state) {
        if (isNightpearlEnabled()) {
            if ((displayId == 0 || (displayId == DeviceStateProviderImpl.mFlipOuterDisplayId && DeviceStateProviderImpl.mIsFlipPhone)) && VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
                try {
                    int mappedBacklight = SensorConfig.algo2Lcm4Light(state);
                    VivoFrameworkFactory.getFrameworkFactoryImpl().getNightPearlManager().onBacklightStateChanged(state == 2 ? state : 1, mappedBacklight);
                } catch (Exception e) {
                }
            }
        }
    }

    private void hideVivoDisplayOverlayLayerAndAOD(int displayId, int state) {
        if (state == 2 && isNightpearlEnabled()) {
            try {
                sendTransaction(30003, 3, false, 0.0f);
            } catch (Exception e) {
                VSlog.e(TAG, "sendTransaction failed ! Exception is : " + e);
            }
        }
    }

    private boolean sendTransaction(int transaction, int value, boolean withFloat, float floatValue) throws RemoteException {
        boolean success;
        IBinder surfaceFlinger = checkSFService();
        if (surfaceFlinger == null) {
            VSlog.w(TAG, "operation denied/invalid instance");
            return false;
        }
        if (DEBUG) {
            VSlog.d(TAG, String.format("update %d, value:%d, withFloat:%b, floatValue:%f", Integer.valueOf(transaction), Integer.valueOf(value), Boolean.valueOf(withFloat), Float.valueOf(floatValue)));
        }
        Trace.traceBegin(2L, "sendTransaction-dismissAod");
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeInt(value);
                data.writeInt(1);
                if (withFloat) {
                    data.writeFloat(floatValue);
                }
                success = surfaceFlinger.transact(transaction, data, reply, 0);
            } catch (RemoteException e) {
                VSlog.e(TAG, "operation exception");
                success = false;
            }
            return success;
        } finally {
            data.recycle();
            reply.recycle();
            Trace.traceEnd(2L);
        }
    }

    private IBinder checkSFService() throws RemoteException {
        if (this.mSurfaceFlinger != null) {
            return this.mSurfaceFlinger;
        }
        IBinder surfaceFlinger = ServiceManager.checkService(LcmContext.SURFACE_FLINGER);
        if (surfaceFlinger == null) {
            VSlog.w(TAG, "preparation denied/invalid instance");
            return null;
        }
        try {
            surfaceFlinger.linkToDeath(this.mDeathRecipient, 0);
            this.mSurfaceFlinger = surfaceFlinger;
        } catch (RemoteException e) {
            VSlog.e(TAG, "preparation exception");
        }
        return this.mSurfaceFlinger;
    }

    private void notifyBacklightOrStateChangeBegin(int displayId, int state, int mappedBacklight) {
        if (this.mVivoDisplayStateInternal != null) {
            this.mVivoDisplayStateInternal.onBacklightStateBeginChange(displayId, state, mappedBacklight);
        } else {
            VSlog.w(TAG, "notifyDisplayStateBeginChange failed/vivo display state internal is invalid");
        }
    }

    private void notifyBacklightOrStateChangeEnd(int displayId, int state, int mappedBacklight) {
        if (this.mVivoDisplayStateInternal != null) {
            this.mVivoDisplayStateInternal.onBacklightStateChanged(displayId, state, mappedBacklight);
        } else {
            VSlog.w(TAG, "notifyDisplayStateChanged failed/vivo display state internal is invalid");
        }
    }

    private void notifyWindowPolicyBacklightOrStateChange(int displayId, int state, int mappedBacklight) {
        if (this.mWindowManagerPolicy != null) {
            this.mWindowManagerPolicy.onBacklightStateChanged(displayId, state, mappedBacklight);
        } else {
            VSlog.w(TAG, "notifyDisplayStateChanged failed/WindowManagerPolicy is invalid");
        }
    }

    private void notifyTouchScreenService(int displayId, final int state, float brightnessState, boolean stateChanged, boolean backlightChanged) {
        final DisplayInfo info;
        if (backlightChanged && VivoFrameworkFactory.getFrameworkFactoryImpl() != null) {
            VivoFrameworkFactory.getFrameworkFactoryImpl().getTouchScreenManager().TouchscreenLcdBacklightStateSet(brightnessState != -1.0f);
            VivoFrameworkFactory.getFrameworkFactoryImpl().getCapacityKeyManager().CapacityLcdBacklightStateSet(brightnessState != -1.0f);
        }
        if (this.mDisplayManagerInternal == null || this.mDisplayManagerHandler == null || (info = this.mDisplayManagerInternal.getDisplayInfo(displayId)) == null || info.uniqueId == null || info.type == 5) {
            return;
        }
        final int mappedBacklight = SensorConfig.algo2Lcm4Light(brightnessState);
        this.mDisplayManagerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayPowerStateImpl.2
            @Override // java.lang.Runnable
            public void run() {
                String uniqueId = null;
                if (info != null) {
                    uniqueId = info.uniqueId;
                }
                if (uniqueId != null && VivoFrameworkFactory.getFrameworkFactoryImpl() != null && !PowerManagerService.mIsShutdown) {
                    boolean existed = VivoDisplayPowerStateImpl.this.mLastBacklightMap.containsKey(uniqueId);
                    if (!existed) {
                        VivoDisplayPowerStateImpl.this.mLastBacklightMap.put(uniqueId, -1);
                        vivo.util.VSlog.d(VivoDisplayPowerStateImpl.TAG, "uniqueId = " + uniqueId + ", backlight = " + VivoDisplayPowerStateImpl.this.mLastBacklightMap.get(uniqueId));
                    }
                    if (mappedBacklight > 0 && ((Integer) VivoDisplayPowerStateImpl.this.mLastBacklightMap.get(uniqueId)).intValue() > 0) {
                        VivoDisplayPowerStateImpl.this.mLastBacklightMap.put(uniqueId, Integer.valueOf(mappedBacklight));
                        return;
                    }
                    if (info != null) {
                        VSlog.d(VivoDisplayPowerStateImpl.TAG, "display Info : uniqueId = " + uniqueId + ", state = " + state + ", DisplayInfo state = " + info.state + ", backlight = " + mappedBacklight);
                        VivoFrameworkFactory.getFrameworkFactoryImpl().getTouchScreenManager().TouchscreenLcdBacklightStateSet(uniqueId, state, mappedBacklight);
                    }
                    VivoDisplayPowerStateImpl.this.mLastBacklightMap.put(uniqueId, Integer.valueOf(mappedBacklight));
                }
            }
        });
    }

    private boolean checkVaildDisplay(int displayId) {
        if ((!DeviceStateProviderImpl.mIsFlipPhone && displayId != 0) || (DeviceStateProviderImpl.mIsFlipPhone && displayId != 0 && DeviceStateProviderImpl.mFlipOuterDisplayId != displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return false;
        }
        return true;
    }

    public void setInStaticWallpaper(boolean isStaticWallpaper) {
        if (this.mDisplayPowerState.mColorFade != null) {
            this.mDisplayPowerState.mColorFade.setInStaticWallpaper(isStaticWallpaper);
        }
    }
}
