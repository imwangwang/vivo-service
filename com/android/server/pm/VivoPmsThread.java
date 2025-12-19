package com.android.server.pm;

import android.os.Handler;
import android.os.HandlerThread;

/* loaded from: classes.dex */
class VivoPmsThread {
    private static Handler sHandler;
    private static HandlerThread sHandlerThread;

    VivoPmsThread() {
    }

    private static void initThreadLocked() {
        if (sHandlerThread == null) {
            sHandlerThread = new HandlerThread("PmsUtilsHandlerThread");
            sHandlerThread.start();
            sHandler = new Handler(sHandlerThread.getLooper());
        }
    }

    static HandlerThread getHandlerThread() {
        HandlerThread handlerThread;
        synchronized (VivoPmsThread.class) {
            initThreadLocked();
            handlerThread = sHandlerThread;
        }
        return handlerThread;
    }

    static Handler getHandler() {
        Handler handler;
        synchronized (VivoPmsThread.class) {
            initThreadLocked();
            handler = sHandler;
        }
        return handler;
    }
}
