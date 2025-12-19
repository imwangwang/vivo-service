package com.android.server.wm;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.server.ServiceThread;

/* loaded from: classes.dex */
public final class VivoCastServiceThread extends ServiceThread {
    private static MainHandler sHandler;
    private static VivoCastServiceThread sInstance;

    public static final class MainHandler extends Handler {
        public MainHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
        }
    }

    private VivoCastServiceThread() {
        super("vivo.castservice", 0, false);
    }

    private static void ensureThreadLocked() {
        if (sInstance == null) {
            sInstance = new VivoCastServiceThread();
            sInstance.start();
            sHandler = new MainHandler(sInstance.getLooper());
        }
    }

    public static VivoCastServiceThread get() {
        VivoCastServiceThread vivoCastServiceThread;
        synchronized (VivoCastServiceThread.class) {
            ensureThreadLocked();
            vivoCastServiceThread = sInstance;
        }
        return vivoCastServiceThread;
    }

    public static Handler getHandler() {
        MainHandler mainHandler;
        synchronized (VivoCastServiceThread.class) {
            ensureThreadLocked();
            mainHandler = sHandler;
        }
        return mainHandler;
    }
}
