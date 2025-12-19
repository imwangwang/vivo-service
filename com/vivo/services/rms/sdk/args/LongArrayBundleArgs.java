package com.vivo.services.rms.sdk.args;

import android.os.Bundle;
import android.os.Parcel;
import com.vivo.services.rms.sdk.LongArrayFactory;

/* loaded from: classes.dex */
public class LongArrayBundleArgs extends Args {
    public Bundle mBundle;
    public long[] mLongArray0;

    @Override // com.vivo.services.rms.sdk.args.Args
    public void writeToParcel(Parcel dest) {
        writeLongArray(dest, this.mLongArray0);
        this.mBundle.writeToParcel(dest, 0);
    }

    @Override // com.vivo.services.rms.sdk.args.Args
    public void readFromParcel(Parcel data) {
        this.mLongArray0 = readLongArray(data);
        this.mBundle = new Bundle();
        this.mBundle.readFromParcel(data);
    }

    @Override // com.vivo.services.rms.sdk.args.Args
    public void recycle() {
        LongArrayFactory.recycle(this.mLongArray0);
        this.mLongArray0 = null;
        this.mBundle = null;
    }
}
