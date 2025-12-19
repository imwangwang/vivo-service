package com.vivo.services.rms.display;

import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class VivoVsyncRateConfig {
    private static final String TAG;
    private int mPid;
    private int mVivoVsyncRate = 0;

    static {
        VivoVsyncRateManager.getInstance();
        TAG = VivoVsyncRateManager.TAG;
    }

    public VivoVsyncRateConfig(int inPid) {
        this.mPid = inPid;
    }

    public int getPid() {
        return this.mPid;
    }

    public void setVivoVsyncRate(int vivoVsyncRate) {
        this.mVivoVsyncRate = vivoVsyncRate;
    }

    public int getVivoVsyncRate() {
        return this.mVivoVsyncRate;
    }

    public void apply() {
        VLog.d(TAG, "setVivoVSyncRate pid[" + this.mPid + "], vivoVsyncRate[" + this.mVivoVsyncRate + "]");
        SfUtils.setVivoVSyncRate(this.mPid, this.mVivoVsyncRate);
    }

    public void remove() {
        SfUtils.setVivoVSyncRate(getPid(), 0);
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        VivoVsyncRateConfig config = (VivoVsyncRateConfig) o;
        if (config.getPid() == getPid() && config.getVivoVsyncRate() == getVivoVsyncRate()) {
            return true;
        }
        return false;
    }

    public String toString() {
        return "{pid=" + this.mPid + ",vivoVsyncRate=" + getVivoVsyncRate() + "}";
    }
}
