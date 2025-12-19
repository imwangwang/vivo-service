package com.vivo.services.vpivot;

/* loaded from: classes.dex */
public class PivotJniHandler {
    static final String TAG = "VP_JniHandler";
    private static PivotJniHandler mInstance;

    public static native int closeDevice(int i);

    public static native int openDevice(String str);

    public static native int sendEvent(String str);

    public static native int sendIoctl(int i, int i2, int i3);

    public static native int setThreadPriority(long j, int i);

    private PivotJniHandler() {
    }

    public static final PivotJniHandler getInstance() {
        if (mInstance == null) {
            synchronized (PivotJniHandler.class) {
                if (mInstance == null) {
                    mInstance = new PivotJniHandler();
                }
            }
        }
        return mInstance;
    }
}
