package com.android.server;

import android.util.FtDeviceInfo;

/* loaded from: classes.dex */
public class SwitchThread extends ServiceThread {
    public static final boolean NEED_NEW_SWITCH_THREAD;
    private static SwitchThread sInstance;

    static {
        NEED_NEW_SWITCH_THREAD = "foldable".equals(FtDeviceInfo.getDeviceType()) || "flip".equals(FtDeviceInfo.getDeviceType());
    }

    private SwitchThread() {
        super("vivo.switch", -19, false);
    }

    private static void ensureThreadLocked() {
        if (NEED_NEW_SWITCH_THREAD && sInstance == null) {
            sInstance = new SwitchThread();
            sInstance.start();
        }
    }

    public static SwitchThread get() {
        SwitchThread switchThread;
        synchronized (SwitchThread.class) {
            ensureThreadLocked();
            switchThread = sInstance;
        }
        return switchThread;
    }
}
