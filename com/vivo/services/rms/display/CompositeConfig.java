package com.vivo.services.rms.display;

import android.os.IBinder;

/* loaded from: classes.dex */
public class CompositeConfig {
    private IBinder mDisplaytoken;
    private int mFps;
    private int mId;
    private int mSupportPhysicalDisplay;

    public CompositeConfig(int id) {
        this.mId = id;
    }

    public int getId() {
        return this.mId;
    }

    public int getFps() {
        return this.mFps;
    }

    public IBinder getDisplayToken() {
        return this.mDisplaytoken;
    }

    public int isSupportPhysicalDisplay() {
        return this.mSupportPhysicalDisplay;
    }

    public void setDisplaytoken(IBinder token) {
        this.mDisplaytoken = token;
    }

    public void setFps(int fps) {
        this.mFps = fps;
    }

    public void setSupportPhysicalDisplay(int supportPhysicalDisplay) {
        this.mSupportPhysicalDisplay = supportPhysicalDisplay;
    }

    public void apply() {
        SfUtils.setCompositeInfo(getDisplayToken(), getFps(), isSupportPhysicalDisplay());
    }

    public void remove() {
        SfUtils.setCompositeInfo(getDisplayToken(), 0, 0);
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        CompositeConfig config = (CompositeConfig) o;
        if (config.getId() == getId() && config.getDisplayToken() == getDisplayToken() && config.getFps() == getFps() && config.isSupportPhysicalDisplay() == isSupportPhysicalDisplay()) {
            return true;
        }
        return false;
    }

    public String toString() {
        return "{id=" + this.mId + ",fps=" + String.format("[%d]", Integer.valueOf(this.mFps)) + ",supportPhysicalDisplay = " + String.format("[%d]", Integer.valueOf(this.mSupportPhysicalDisplay)) + "}";
    }
}
