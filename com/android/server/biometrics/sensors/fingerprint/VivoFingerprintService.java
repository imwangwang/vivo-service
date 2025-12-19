package com.android.server.biometrics.sensors.fingerprint;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.hardware.display.DisplayManagerGlobal;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.fingerprint.FingerprintSensorPropertiesInternal;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.DisplayInfo;
import com.android.server.LocalServices;
import com.vivo.fingerprint.DeviceStateMonitor;
import com.vivo.fingerprint.FingerprintAnalysis;
import com.vivo.fingerprint.FingerprintConfig;
import com.vivo.fingerprint.Slog;
import com.vivo.fingerprint.ui.FingerprintUiManagerInternal;
import java.util.Hashtable;

/* loaded from: classes.dex */
public final class VivoFingerprintService implements IVivoFingerprintService {
    private static final String TAG = "VivoFingerprintService";
    private Context mContext;
    private DeviceStateMonitor.IDeviceStateListener mDeviceStateListener;
    private DisplayManager.DisplayListener mDisplayListener;
    private FingerprintService mFps;
    private final Object mCancelLock = new Object();
    private Handler mHandler = new Handler(Looper.getMainLooper());
    private FingerprintAnalysis mFpAnalysis = FingerprintAnalysis.getInstance();
    private OnCancelListener mOnCancelListener = new OnCancelListener();

    public VivoFingerprintService(Context context, FingerprintService fingerprintService) {
        this.mContext = context;
        this.mFps = fingerprintService;
        if (PropertiesCreator.isAnyUdfpsType(getSensorTypeEarly())) {
            byte b = 0;
            this.mDisplayListener = new MyDisplayListener();
            registerDisplayListener();
            if (FingerprintConfig.isFoldableDevice()) {
                DeviceStateMonitor deviceStateMonitor = DeviceStateMonitor.getInstance(this.mContext);
                this.mDeviceStateListener = new MyDeviceStateListener();
                deviceStateMonitor.registerDeviceStateListener(this.mDeviceStateListener);
            }
        }
    }

    private void registerDisplayListener() {
        DisplayManager displayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class);
        displayManager.registerDisplayListener(this.mDisplayListener, this.mHandler);
    }

    public void updateSensorProperties() {
        if (this.mFps != null && this.mFps.mRegistry != null) {
            this.mFps.mRegistry.updateSensorProps(this.mFps.mRegistry.getProviders());
        }
        FingerprintUiManagerInternal fui = (FingerprintUiManagerInternal) LocalServices.getService(FingerprintUiManagerInternal.class);
        if (fui != null) {
            fui.onFingerprintSensorPropertiesChanged();
        }
    }

    private class MyDisplayListener implements DisplayManager.DisplayListener {
        private Hashtable<String, DisplayMetrics> mDmTable;

        private MyDisplayListener() {
            this.mDmTable = new Hashtable<>();
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            DisplayInfo di;
            DisplayManagerInternal dmi = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
            if (dmi != null) {
                di = new DisplayInfo();
                dmi.getNonOverrideDisplayInfo(displayId, di);
            } else {
                di = DisplayManagerGlobal.getInstance().getDisplayInfo(displayId);
            }
            if (di != null && di.type == 1) {
                DisplayMetrics dm = PropertiesCreator.getDisplayMetricsFromDi(VivoFingerprintService.this.mContext, di);
                DisplayMetrics cachedDm = this.mDmTable.get(di.uniqueId);
                if (cachedDm == null || PropertiesCreator.isDisplayResolutionChanged(dm, cachedDm)) {
                    Slog.info(VivoFingerprintService.TAG, String.format("displayId=%d, dm=%s", Integer.valueOf(displayId), dm));
                    this.mDmTable.put(di.uniqueId, dm);
                    VivoFingerprintService.this.updateSensorProperties();
                }
            }
        }
    }

    private class MyDeviceStateListener implements DeviceStateMonitor.IDeviceStateListener {
        private MyDeviceStateListener() {
        }

        public void onStateChanged(int deviceState) {
            Slog.info(VivoFingerprintService.TAG, "device state changed to " + deviceState);
            VivoFingerprintService.this.updateSensorProperties();
        }
    }

    public void authenticateAnalysis(String pkgName, String provider) {
        if (this.mFpAnalysis != null) {
            this.mFpAnalysis.setAuthPackageName(pkgName);
            this.mFpAnalysis.setAuthProvider(provider);
        }
    }

    public void authenticateWithPrompt(IBinder token, CancellationSignal cancel) {
        synchronized (this.mCancelLock) {
            if (this.mOnCancelListener != null) {
                Slog.info(TAG, "authenticateWithPrompt token:" + token);
                this.mOnCancelListener.setDialogPrepared(false);
                this.mOnCancelListener.setToken(token);
                this.mOnCancelListener.setCancellationSignal(cancel);
            }
        }
    }

    public void cancelAuthentication(IBinder token) {
        CancellationSignal cancel = null;
        synchronized (this.mCancelLock) {
            if (token != null) {
                if (this.mOnCancelListener != null && this.mOnCancelListener.getToken() == token && this.mOnCancelListener.isDialogPrepared()) {
                    Slog.info(TAG, "cancelAuthentication token:" + token);
                    cancel = this.mOnCancelListener.getCancellationSignal();
                }
            }
        }
        if (cancel != null) {
            cancel.cancel();
        }
    }

    public int getSensorTypeEarly() {
        return PropertiesCreator.getSensorTypeEarly(this.mContext);
    }

    public FingerprintSensorPropertiesInternal getFingerprintSensorPropertiesDefault() {
        return PropertiesCreator.getFpSensorPropertiesDefault(this.mContext);
    }

    public void startPreparedClient() {
        if (this.mOnCancelListener != null) {
            this.mOnCancelListener.setDialogPrepared(true);
        }
    }

    private class OnCancelListener {
        CancellationSignal mCancel;
        boolean mDialogPrepared;
        IBinder mToken;

        OnCancelListener() {
        }

        public void setToken(IBinder token) {
            this.mToken = token;
        }

        public void setCancellationSignal(CancellationSignal cancel) {
            this.mCancel = cancel;
        }

        public IBinder getToken() {
            return this.mToken;
        }

        public CancellationSignal getCancellationSignal() {
            return this.mCancel;
        }

        public void setDialogPrepared(boolean prepared) {
            this.mDialogPrepared = prepared;
        }

        public boolean isDialogPrepared() {
            return this.mDialogPrepared;
        }
    }
}
