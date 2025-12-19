package com.android.server.location;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;

/* loaded from: classes.dex */
public final class VivoLocThread {
    private static VivoLocThread sVivoLocThread = null;
    private Context mContext = null;
    private Looper mLocationServiceLooper = null;
    private Looper mGnssProviderLooper = null;
    private Handler mDiagnosticThreadHandler = null;
    private Looper mCoreLocationLooper = null;
    private Looper mDebugPanelLooper = null;
    private Looper mBigdataLooper = null;
    private Looper mLowPowerLooper = null;

    public static synchronized VivoLocThread getInstance() {
        if (sVivoLocThread == null) {
            sVivoLocThread = new VivoLocThread();
        }
        return sVivoLocThread;
    }

    private VivoLocThread() {
    }

    public void setLocationMainContext(Context context) {
        this.mContext = context;
    }

    public Context getLocationMainContext() {
        return this.mContext;
    }

    public Looper getLocationServiceLooper() {
        if (this.mLocationServiceLooper == null) {
            HandlerThread thread = new HandlerThread("VivoLocationManagerServiceExt");
            thread.start();
            this.mLocationServiceLooper = thread.getLooper();
        }
        return this.mLocationServiceLooper;
    }

    public Looper getGnssProviderLooper() {
        if (this.mGnssProviderLooper == null) {
            HandlerThread thread = new HandlerThread("vivo_gnss_provider_thread");
            thread.start();
            this.mGnssProviderLooper = thread.getLooper();
        }
        return this.mGnssProviderLooper;
    }

    public Handler getDiagnosticThreadHandler() {
        if (this.mDiagnosticThreadHandler == null) {
            HandlerThread thread = new HandlerThread("vivo_loc_diag_thread");
            thread.start();
            this.mDiagnosticThreadHandler = thread.getThreadHandler();
        }
        return this.mDiagnosticThreadHandler;
    }

    public Looper getCoreLocationLooper() {
        if (this.mCoreLocationLooper == null) {
            HandlerThread thread = new HandlerThread("VivoCoreLocationManager");
            thread.start();
            this.mCoreLocationLooper = thread.getLooper();
        }
        return this.mCoreLocationLooper;
    }

    public Looper getDebugPanelLooper() {
        if (this.mDebugPanelLooper == null) {
            HandlerThread thread = new HandlerThread("VivoLocationDebugPanel");
            thread.start();
            this.mDebugPanelLooper = thread.getLooper();
        }
        return this.mDebugPanelLooper;
    }

    public Looper getBigdataLooper() {
        if (this.mBigdataLooper == null) {
            HandlerThread thread = new HandlerThread("VivoLocationBigData");
            thread.start();
            this.mBigdataLooper = thread.getLooper();
        }
        return this.mBigdataLooper;
    }

    public Looper getLowPowerLooper() {
        if (this.mLowPowerLooper == null) {
            HandlerThread thread = new HandlerThread("vivo_fence");
            thread.start();
            this.mLowPowerLooper = thread.getLooper();
        }
        return this.mLowPowerLooper;
    }
}
