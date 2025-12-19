package com.android.server.wm;

import android.os.SystemClock;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.power.PowerManagerService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDisplayRotationImpl implements IVivoDisplayRotation {
    static final String TAG = "VivoDisplayRotationImpl";
    private DisplayRotation mDisplayRotation;
    private WindowManagerService mService;
    private boolean mRotationChanging = false;
    private int lastRotation = -1;
    private long lastUpdateTime = 0;
    private final int TIME_REGION = 200;

    public VivoDisplayRotationImpl(DisplayRotation displayRotation, WindowManagerService service) {
        if (displayRotation == null) {
            VSlog.i(TAG, "container is " + displayRotation);
        }
        this.mDisplayRotation = displayRotation;
        this.mService = service;
    }

    public void dummy() {
        VSlog.i(TAG, "dummy, this=" + this);
    }

    public boolean directReturnLastRotationInFreeform(int lastRotation) {
        if (this.mService != null && this.mService.isVivoFreeformValid() && this.mService.isInVivoFreeform() && this.mDisplayRotation.isAnyPortrait(lastRotation)) {
            return true;
        }
        return false;
    }

    public int getSensorOrientation() {
        if (this.mDisplayRotation.mOrientationListener == null) {
            return -1;
        }
        return this.mDisplayRotation.mOrientationListener.getProposedRotation();
    }

    public boolean isRotationChanging() {
        return this.mRotationChanging;
    }

    public void setRotationChanging(boolean rotationChanging) {
        this.mRotationChanging = rotationChanging;
        if (rotationChanging) {
            this.mService.mAtmService.setCurrentRotationHasResized(false);
        }
    }

    public void updateProposedSensorRotation(int rotation) {
        boolean changed = this.lastRotation != rotation;
        this.lastRotation = rotation;
        if (changed) {
            this.lastUpdateTime = SystemClock.uptimeMillis();
        }
    }

    public boolean isSensorRotationChangedOfJust() {
        return SystemClock.uptimeMillis() - this.lastUpdateTime < 200;
    }

    public boolean isSensorRotationToPortraitOfJust() {
        return this.lastRotation == 0 && SystemClock.uptimeMillis() - this.lastUpdateTime < VivoNetEvolve.RETRY_INTERVAL_UNIT;
    }

    public boolean isSensorRotationToPortrait() {
        return this.lastRotation == 0;
    }

    public boolean updateRotationForMultiLandscape(boolean isDefaultDisplay, int rotation) {
        VivoMultiLandsWindowService mws = VivoMultiLandsWindowService.getInstance(this.mDisplayRotation.mDisplayContent.getDisplayId());
        if (isDefaultDisplay && mws != null && mws.updateRotationForMultiLandscape(rotation)) {
            VSlog.d(TAG, "updateRotationForMultiLandscape, skip rotation");
            return true;
        }
        return false;
    }

    public boolean isShuttingdown() {
        if (PowerManagerService.mIsShutdown) {
            VSlog.d(TAG, "device is shutting down, forbid changing orientation by sensor!");
            return true;
        }
        return false;
    }
}
