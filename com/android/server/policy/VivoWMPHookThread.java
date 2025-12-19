package com.android.server.policy;

import android.os.Handler;
import android.os.HandlerThread;

/* loaded from: classes.dex */
public class VivoWMPHookThread extends HandlerThread {
    private static Handler sHandler;
    private static VivoWMPHookThread sInstance;

    private VivoWMPHookThread() {
        super("vivo_wmp_hook");
    }

    private static void ensureThreadLocked() {
        if (sInstance == null) {
            sInstance = new VivoWMPHookThread();
            sInstance.start();
            sHandler = new Handler(sInstance.getLooper());
        }
    }

    public static HandlerThread getHandlerThread() {
        VivoWMPHookThread vivoWMPHookThread;
        synchronized (VivoWMPHookThread.class) {
            ensureThreadLocked();
            vivoWMPHookThread = sInstance;
        }
        return vivoWMPHookThread;
    }

    public static Handler getHandler() {
        Handler handler;
        synchronized (VivoWMPHookThread.class) {
            ensureThreadLocked();
            handler = sHandler;
        }
        return handler;
    }
}
