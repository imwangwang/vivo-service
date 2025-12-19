package com.android.server.display;

import android.content.Context;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.display.VivoDisplayStateInternal;
import android.os.Handler;
import android.os.IBinder;
import android.os.PowerManagerInternal;
import android.os.SystemClock;
import android.util.FtDeviceInfo;
import android.view.Display;
import android.view.SurfaceControl;
import com.android.server.LocalServices;
import com.android.server.display.LocalDisplayAdapter;
import com.android.server.display.brightness.VivoLcmBrightnessManager;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoDisplayEvent;
import com.android.server.display.common.utils.VivoDisplayState;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.policy.WindowManagerPolicy;
import com.android.server.power.PowerDataReport;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import com.vivo.fingerprint.ui.DisplayStateFetcher;
import com.vivo.fingerprint.ui.FingerprintUiManagerInternal;
import com.vivo.sensor.implement.SensorConfig;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLocalDisplayAdapterImpl implements IVivoLocalDisplayAdapter {
    private static final long BUILT_IN_DISPLAY_ID_QMAIN = SurfaceControl.getPrimaryPhysicalDisplayId();
    private static final String DEVICE_TYPE = FtDeviceInfo.getDeviceType();
    private static final String TAG = "VivoLocalDisplayAdapter";
    private int DISPLAY_ID_SECONDARY;
    private Context mContext;
    private DisplayManagerInternal mDisplayManagerInternal;
    private VivoLcmBrightnessManager mLcmBrightnessManager;
    private LocalDisplayAdapter mLocalDisplayAdapter;
    private Handler mLocalDisplayHandler;
    private PowerDataReport mPowerDataReport;
    private PowerManagerInternal mPowerManagerInternal;
    private VivoDisplayStateInternal mVivoDisplayStateInternal;
    private WindowManagerPolicy mWindowManagerPolicy;

    public VivoLocalDisplayAdapterImpl(Context context, Handler handler, LocalDisplayAdapter localDisplayAdapter) {
        this.DISPLAY_ID_SECONDARY = 4096;
        this.mLcmBrightnessManager = null;
        this.mContext = context;
        this.mLocalDisplayHandler = handler;
        this.mLocalDisplayAdapter = localDisplayAdapter;
        this.mLcmBrightnessManager = VivoLcmBrightnessManager.getInstance(context);
        LocalServices.addService(DisplayStateFetcher.class, new DisplayStateFetcher(this.mContext, handler));
        if (DeviceStateProviderImpl.mIsFlipPhone) {
            this.DISPLAY_ID_SECONDARY = 1;
        }
        this.mPowerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
    }

    public void onDisplayStateChangeStart(long physicalDisplayId, int state, float brightnessState) {
        int displayId;
        FingerprintUiManagerInternal fui = (FingerprintUiManagerInternal) LocalServices.getService(FingerprintUiManagerInternal.class);
        if (fui != null) {
            int displayId2 = getDisplayIdForDisplayDevice(physicalDisplayId);
            if (state == 1 && ((displayId2 == 1 || displayId2 == 2) && DeviceStateProviderImpl.mIsFoldPhone && !this.mPowerManagerInternal.isInteractive())) {
                displayId = 0;
            } else {
                displayId = displayId2;
            }
            fui.onDisplayStateChangeStart(physicalDisplayId, displayId, state, brightnessState);
        }
    }

    public void onDisplayStateChangeFinished(long physicalDisplayId, int state, float brightnessState) {
        int displayId;
        FingerprintUiManagerInternal fui = (FingerprintUiManagerInternal) LocalServices.getService(FingerprintUiManagerInternal.class);
        int displayId2 = getDisplayIdForDisplayDevice(physicalDisplayId);
        if (state == 1 && ((displayId2 == 1 || displayId2 == 2) && DeviceStateProviderImpl.mIsFoldPhone && !this.mPowerManagerInternal.isInteractive())) {
            displayId = 0;
        } else {
            displayId = displayId2;
        }
        if (fui != null) {
            fui.onDisplayStateChangeFinished(physicalDisplayId, displayId, state, brightnessState);
        }
        FingerprintKeyguardInternal fk = (FingerprintKeyguardInternal) LocalServices.getService(FingerprintKeyguardInternal.class);
        if (fk != null) {
            fk.onSystemSetBacklight(displayId, state, brightnessState);
        }
    }

    private int getDisplayIdForDisplayDevice(long physicalDisplayId) {
        int displayId = -1;
        if (this.mDisplayManagerInternal == null) {
            this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
        }
        if (this.mDisplayManagerInternal != null && this.mLocalDisplayAdapter != null && this.mLocalDisplayAdapter.mDevices != null) {
            DisplayManagerTracedLock syncRoot = this.mLocalDisplayAdapter.getSyncRoot();
            DisplayManagerService.boostPriorityForLockedSection();
            synchronized (syncRoot) {
                try {
                    LocalDisplayAdapter.LocalDisplayDevice localDisplayDevice = (LocalDisplayAdapter.LocalDisplayDevice) this.mLocalDisplayAdapter.mDevices.get(physicalDisplayId);
                    DisplayDeviceInfo deviceInfo = localDisplayDevice != null ? localDisplayDevice.getDisplayDeviceInfoLocked() : null;
                    if (deviceInfo != null) {
                        displayId = this.mDisplayManagerInternal.getDisplayIdForDisplayDevice(deviceInfo.uniqueId);
                    }
                } catch (Throwable th) {
                    DisplayManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            DisplayManagerService.resetPriorityAfterLockedSection();
        }
        return displayId;
    }

    public void sendPowerReport(int display, float backlight, float lastBacklight) {
        if (this.mPowerDataReport == null) {
            this.mPowerDataReport = PowerDataReport.getInstance();
        }
        if (("foldable".equals(DEVICE_TYPE) || "flip".equals(DEVICE_TYPE) || display == 0) && backlight > 0.0f && lastBacklight <= 0.0f) {
            this.mPowerDataReport.setStepTime(5, SystemClock.uptimeMillis());
            this.mPowerDataReport.sendPowerReport();
            this.mPowerDataReport.clearReasonOfScreenOn();
            this.mPowerDataReport.setStartTimeOfScreenOn(0L);
        }
    }

    private int getSleepReason() {
        if (this.mPowerManagerInternal == null) {
            this.mPowerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
        }
        if (this.mPowerManagerInternal == null) {
            return 0;
        }
        int reason = this.mPowerManagerInternal.getSleepReason();
        return reason;
    }

    public void requestDisplayOverlayShow(boolean show, long physicalDisplayId) {
        int displayId = getDisplayIdForDisplayDevice(physicalDisplayId);
        if (this.mVivoDisplayStateInternal == null) {
            this.mVivoDisplayStateInternal = (VivoDisplayStateInternal) LocalServices.getService(VivoDisplayStateInternal.class);
        }
        this.mVivoDisplayStateInternal.requestDisplayOverlayShow(show, displayId);
    }

    public void registerLcmCallback(IBinder displayToken) {
        if (this.mLcmBrightnessManager != null) {
            this.mLcmBrightnessManager.registerLcmCallback(displayToken);
        }
    }

    public boolean setLcmBacklight(IBinder displayToken, int display, float sdrBacklight, float sdrNits, float backlight, float nits) {
        if (this.mLcmBrightnessManager != null) {
            return this.mLcmBrightnessManager.setLcmBacklight(displayToken, display, sdrBacklight, sdrNits, backlight, nits);
        }
        return false;
    }

    public void registerSurfacecontrolProxy(IBinder displayToken, boolean isDefaultDisplay) {
        if (this.mLcmBrightnessManager != null) {
            this.mLcmBrightnessManager.registerSurfacecontrolProxy(displayToken, isDefaultDisplay);
        }
    }

    public void loadLcmConfig(IBinder displayToken) {
        VivoDisplayEvent.getInstance().loadLcmConfig(displayToken);
    }

    public void onBrightnessChanged(int displayId, float backlight, float sdrBacklight) {
        double nit = SensorConfig.lcmFloat2Nit(backlight);
        int lcmLevel = SensorConfig.nit2RealLcm(nit);
        VSlog.d(TAG, "onBrightnessChanged: backlight " + backlight + ", lcmLevel " + lcmLevel + ", brightnessNit " + ((int) nit));
        VivoBrightness.getInstance();
        VivoBrightness.onBrightnessNitChanged(displayId, nit);
        VivoBrightness.getInstance();
        VivoBrightness.onBrightnessChanged(displayId, lcmLevel);
    }

    public float adjustXdrBrightness(IBinder displayToken, float backlight) {
        return VivoDisplayEvent.getInstance().adjustXdrBrightness(displayToken, backlight);
    }

    public void handleHdrSdrNitsChanged(IBinder displayToken, float displayNits, float sdrNits) {
        VivoDisplayEvent.getInstance().handleHdrSdrNitsChanged(displayToken, displayNits, sdrNits);
    }

    public void onHotplug(long timestampNanos, IBinder displayToken, boolean connected) {
        VivoDisplayEvent.getInstance().onHotplug(timestampNanos, displayToken, connected);
    }

    public void onModeChanged(long timestampNanos, IBinder displayToken, int modeId, int width, int height) {
        VivoDisplayEvent.getInstance().onModeChanged(timestampNanos, displayToken, modeId, width, height);
    }

    public void notifyDisplayStateChanged(int state, float backlight, final long physicalDisplayId, boolean forceStateOn) {
        final int realState = forceStateOn ? 2 : state;
        SensorConfig.algo2Lcm4Light(backlight);
        final int displayId = BUILT_IN_DISPLAY_ID_QMAIN == physicalDisplayId ? 0 : this.DISPLAY_ID_SECONDARY;
        if (this.mLocalDisplayHandler != null) {
            this.mLocalDisplayHandler.post(new Runnable() { // from class: com.android.server.display.VivoLocalDisplayAdapterImpl.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoLocalDisplayAdapterImpl.this.notifyDisplayStateChangedInternal(displayId, physicalDisplayId, realState);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyDisplayStateChangedInternal(int displayId, long physicalDisplayId, int state) {
        VivoDisplayState displayState = VivoDisplayState.getInstance();
        if (displayState != null) {
            VSlog.d(TAG, String.format("notifyDisplayStateChangedInternal: displayId %d  state %d(%s)", Integer.valueOf(displayId), Integer.valueOf(state), Display.stateToString(state)));
            displayState.notifyDisplayState(displayId, state);
        }
    }
}
