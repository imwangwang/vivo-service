package com.vivo.services.aod.device;

import com.vivo.services.aod.DebugConfig;
import java.io.PrintWriter;
import java.nio.ByteBuffer;
import vendor.vivoservices.x.com.google.common.base.Ascii;

/* loaded from: classes.dex */
public abstract class BaseStorage {
    protected static final int CAPACITY_SIZE = 4;
    protected static final int SIGNATURE_SIZE = 16;
    protected static final int USED_SIZE_SIZE = 4;
    protected ByteBuffer data;
    protected int mAddress;
    protected static final boolean loggable = DebugConfig.LOGGABLE;
    protected static final byte[] READABLE = {1, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, Ascii.VT, Ascii.FF, Ascii.CR, Ascii.SO, Ascii.SI};
    protected static final byte[] UNREADABLE = {17, 17, Ascii.DC2, 19, Ascii.DC4, Ascii.NAK, Ascii.SYN, Ascii.ETB, Ascii.CAN, Ascii.EM, Ascii.SUB, Ascii.ESC, Ascii.FS, Ascii.GS, Ascii.RS, Ascii.US};

    protected abstract void dump(PrintWriter printWriter, String[] strArr);

    protected void reset() {
        this.data.clear();
        this.data.putInt(this.data.capacity());
        this.data.putInt(4);
    }

    protected void signature(boolean readable) {
    }

    protected void addUsedSize(int size) {
        this.data.putInt(4, this.data.getInt(4) + size);
    }

    protected int getBodySize() {
        return this.data.getInt(4) - 4;
    }

    protected int getAddress() {
        return this.mAddress;
    }
}
