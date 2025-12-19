package com.vivo.services.freezer;

import com.vivo.services.freezer.FreezerHandle;

/* loaded from: classes.dex */
public class FreezeRequest {
    private boolean isActive;
    protected long mDuration;
    protected FreezerHandle.Owner mOwner;
    protected FreezerHandle.Params mParams;
    protected long mRequestTime;
    protected int mResFlags;

    protected FreezeRequest(FreezerHandle.Owner owner, FreezerHandle.Params mParams) {
        this.mOwner = owner;
        this.mParams = mParams == null ? new FreezerHandle.Params() : mParams;
        this.mResFlags = -1;
    }

    protected boolean isActive() {
        return this.isActive;
    }

    protected void makeActive() {
        this.isActive = true;
    }

    protected void makeInactive() {
        this.isActive = false;
        this.mResFlags = -1;
    }

    public long getDuration() {
        return this.mDuration;
    }

    public int hashCode() {
        return this.mOwner.getFlag();
    }

    public boolean equals(Object obj) {
        if (obj instanceof FreezeRequest) {
            return this.mOwner.equals(((FreezeRequest) obj).mOwner);
        }
        return false;
    }
}
