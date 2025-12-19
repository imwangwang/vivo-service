package com.vivo.services.rms.display;

/* loaded from: classes.dex */
public class FramePacingConfig {
    private static final int PRIORITY_INDEX = 1;
    private static final int VALUE_INDEX = 0;
    private int mPid;
    private int[] mAppFps = {0, 0};
    private int[] mLimitFps = {0, 0};
    private int mFlags = 0;

    public FramePacingConfig(int inPid) {
        this.mPid = inPid;
    }

    public int getPid() {
        return this.mPid;
    }

    public void setAppFps(int appFps, int priority) {
        if (this.mAppFps[1] < priority) {
            this.mAppFps[0] = appFps;
            this.mAppFps[1] = priority;
        }
    }

    public int getAppFps() {
        return this.mAppFps[0];
    }

    public void setLimitFps(int limitFps, int priority) {
        if (this.mLimitFps[1] < priority) {
            this.mLimitFps[0] = limitFps;
            this.mLimitFps[1] = priority;
        }
    }

    public int getLimitFps() {
        return this.mLimitFps[0];
    }

    public void setFlags(int flags, int mask) {
        this.mFlags = (this.mFlags & (~mask)) | (flags & mask);
    }

    public int getFlags() {
        return this.mFlags;
    }

    public void apply() {
        if (this.mFlags != 0) {
            SfUtils.setAppFpsInfo(getPid(), getAppFps(), getLimitFps(), getFlags());
        } else {
            SfUtils.setAppFpsInfo(getPid(), 0, 0, 0);
        }
    }

    public void remove() {
        SfUtils.setAppFpsInfo(getPid(), 0, 0, 0);
    }

    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        FramePacingConfig config = (FramePacingConfig) o;
        if (config.getPid() == getPid() && config.getAppFps() == getAppFps() && config.getLimitFps() == getLimitFps() && config.getFlags() == getFlags()) {
            return true;
        }
        return false;
    }

    public String toString() {
        return "{pid=" + this.mPid + ",appFps=" + String.format("[%d, %d]", Integer.valueOf(this.mAppFps[0]), Integer.valueOf(this.mAppFps[1])) + ",limitFps=" + String.format("[%d, %d]", Integer.valueOf(this.mLimitFps[0]), Integer.valueOf(this.mLimitFps[1])) + ",flags=" + String.format("0x%x", Integer.valueOf(this.mFlags)) + "}";
    }
}
