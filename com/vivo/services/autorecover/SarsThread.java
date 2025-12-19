package com.vivo.services.autorecover;

import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.HandlerThread;
import android.os.Looper;
import java.util.concurrent.Executor;

/* loaded from: classes.dex */
public final class SarsThread extends HandlerThread {
    private static final long SLOW_DELIVERY_THRESHOLD_MS = 500;
    private static final long SLOW_DISPATCH_THRESHOLD_MS = 500;
    private static Handler sHandler;
    private static HandlerExecutor sHandlerExecutor;
    private static SarsThread sInstance;

    private SarsThread() {
        super("system_auto_recover", 10);
    }

    private static void ensureThreadLocked() {
        if (sInstance == null) {
            sInstance = new SarsThread();
            sInstance.start();
            Looper looper = sInstance.getLooper();
            looper.setTraceTag(524288L);
            looper.setSlowLogThresholdMs(500L, 500L);
            sHandler = new Handler(sInstance.getLooper());
            sHandlerExecutor = new HandlerExecutor(sHandler);
        }
    }

    public static SarsThread get() {
        SarsThread sarsThread;
        synchronized (SarsThread.class) {
            ensureThreadLocked();
            sarsThread = sInstance;
        }
        return sarsThread;
    }

    public static Handler getHandler() {
        Handler handler;
        synchronized (SarsThread.class) {
            ensureThreadLocked();
            handler = sHandler;
        }
        return handler;
    }

    public static Executor getExecutor() {
        HandlerExecutor handlerExecutor;
        synchronized (SarsThread.class) {
            ensureThreadLocked();
            handlerExecutor = sHandlerExecutor;
        }
        return handlerExecutor;
    }
}
