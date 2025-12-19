package com.android.server.display;

import android.hardware.display.DisplayManagerInternal;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.os.IBinder;
import android.os.Trace;
import android.view.Display;
import android.view.SurfaceControl;
import com.android.server.LocalServices;
import com.android.server.display.LocalDisplayAdapter;
import com.android.server.display.color.displayenhance.DisplayEnhanceNovaUsecaseController;
import com.android.server.display.color.displayenhance.VivoDisplayEnhanceManagerService;
import com.android.server.display.common.utils.VivoBrightness;
import com.android.server.display.common.utils.VivoDisplayEvent;
import com.android.server.policy.DeviceStateProviderImpl;
import com.vivo.fingerprint.analysis.AnalysisManager;
import com.vivo.fingerprint.external.VSlog;
import com.vivo.sensor.implement.SensorConfig;

/* loaded from: classes.dex */
public class VivoLocalDisplayDeviceImpl implements IVivoLocalDisplayDevice {
    static final String TAG = "VivoLocalDisplayDeviceImpl";
    private LocalDisplayAdapter.LocalDisplayDevice mLocalDisplayDevice;
    private DisplayEnhanceNovaUsecaseController mNovaUsecaseController = DisplayEnhanceNovaUsecaseController.getInstance();
    private int mLastState = -1;
    private int mLastMode = -1;
    private boolean mIsFirstSetDoze = true;
    private final long mPhysicalDiaplayIdMain = SurfaceControl.getPrimaryPhysicalDisplayId();
    private DisplayManagerInternal mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);

    public VivoLocalDisplayDeviceImpl(LocalDisplayAdapter.LocalDisplayDevice localDisplayDevice) {
        this.mLocalDisplayDevice = localDisplayDevice;
    }

    public void setPowerModeForMemc(int state) {
        if (VivoDisplayEnhanceManagerService.isNovaAvailable() && this.mNovaUsecaseController != null) {
            this.mNovaUsecaseController.setPowerModeForStateInternal(getPowerModeForState(state));
        }
    }

    public synchronized void setPowerModeForState(int state, long physicalDisplayId, boolean forceStateChanged) {
        int state2;
        int state3;
        int mode;
        IBinder token = this.mLocalDisplayDevice.getDisplayTokenLocked();
        int lastState = this.mLastState;
        if (!this.mLocalDisplayDevice.mForceStateOn) {
            state2 = state;
        } else {
            state2 = state;
            if (state2 == 2) {
                this.mLocalDisplayDevice.mForceStateOn = false;
                this.mLocalDisplayDevice.mLastForceState = false;
                VSlog.d("shuangping1025", "The real state has been changed to ON !");
            } else {
                state2 = 2;
            }
        }
        if (this.mLastState == 2 && ((state2 == 4 || state2 == 3) && !forceStateChanged)) {
            VSlog.d(TAG, "Can not allow set DOZE because current state is ON");
            return;
        }
        if ((DeviceStateProviderImpl.mIsFoldPhone || DeviceStateProviderImpl.mIsFlipPhone) && this.mDisplayManagerInternal != null && !this.mDisplayManagerInternal.getLogicalDisplayEnable(this.mLocalDisplayDevice.getUniqueId())) {
            VSlog.d(TAG, "only allow set OFF because the display phase is not enabled");
            state3 = 1;
        } else {
            state3 = state2;
        }
        if (this.mLastState == state3) {
            VSlog.d(TAG, "setPowerModeForState return");
            return;
        }
        this.mLastState = state3;
        boolean isMainDisplay = physicalDisplayId == this.mPhysicalDiaplayIdMain;
        if (forceStateChanged && isMainDisplay) {
            if (this.mDisplayManagerInternal == null) {
                this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
            }
            if (this.mDisplayManagerInternal != null) {
                if (state3 == 2 && lastState == 1) {
                    this.mDisplayManagerInternal.requestDraw(true);
                } else {
                    this.mDisplayManagerInternal.requestDraw(false);
                }
            }
        } else if (isMainDisplay && state3 == 1 && this.mDisplayManagerInternal != null) {
            this.mDisplayManagerInternal.requestDraw(false);
        }
        Trace.traceBegin(BufferUsage.CAMERA_OUTPUT, "setDisplayState(id=" + physicalDisplayId + ", state=" + Display.stateToString(state3) + ")");
        int mode2 = getPowerModeForState(state3);
        if (DeviceStateProviderImpl.mIsFlipPhone && !isMainDisplay && lastState == 2 && state3 == 1 && this.mDisplayManagerInternal != null && this.mDisplayManagerInternal.getFlipKeyguardNightOpen(DeviceStateProviderImpl.mFlipOuterDisplayId) && !forceStateChanged) {
            mode = 1;
        } else {
            mode = mode2;
        }
        this.mLocalDisplayDevice.onDisplayStateChangeStart(state3, -2.0f, false);
        if (state3 == 2) {
            AnalysisManager.trace("displayInit");
        }
        VSlog.d(TAG, Display.stateToString(lastState) + " setPowerModeForState:" + Display.stateToString(state3) + ", realMode = " + mode + ", lastRealMode = " + this.mLastMode + ", isMainDisplay=" + isMainDisplay + ", " + forceStateChanged);
        this.mLastMode = mode;
        try {
            SurfaceControl.setDisplayPowerMode(token, mode);
            Trace.traceCounter(BufferUsage.CAMERA_OUTPUT, "DisplayPowerMode", mode);
            if (state3 == 2) {
                AnalysisManager.trace("displayInit");
            }
            if (DeviceStateProviderImpl.mIsFoldPhone && !isMainDisplay && mode == 1 && this.mIsFirstSetDoze) {
                this.mLocalDisplayDevice.scheduleVsync();
                this.mIsFirstSetDoze = false;
                vivo.util.VSlog.d(TAG, "the second display has already set doze, IsFirstSetDoze = false");
            } else if (DeviceStateProviderImpl.mIsFoldPhone && !isMainDisplay && mode == 2 && this.mIsFirstSetDoze) {
                this.mIsFirstSetDoze = false;
                vivo.util.VSlog.d(TAG, "the second display has already set on, IsFirstSetDoze = false");
            }
            this.mLocalDisplayDevice.onDisplayStateChangeFinished(state3, -2.0f, false);
        } finally {
            Trace.traceEnd(BufferUsage.CAMERA_OUTPUT);
        }
    }

    static int getPowerModeForState(int state) {
        switch (state) {
            case 1:
                return 0;
            case 2:
            case 5:
            default:
                return 2;
            case 3:
                return 1;
            case 4:
                return 3;
            case 6:
                return 4;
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
}
