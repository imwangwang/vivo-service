package com.android.server.display.common.utils;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import com.android.internal.os.BackgroundThread;
import com.android.server.FgThread;
import com.android.server.display.common.config.LcmProperty;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/* loaded from: classes.dex */
public class VivoLcmThread {
    private static final String TAG = "VivoLcmThread";
    private static final boolean DEBUG = LcmProperty.getBoolean(LcmProperty.LCMUTILS_DEBUG, false);
    public static final Handler mBackHandler = new Handler(BackgroundThread.get().getLooper());
    public static final Handler mFgHandler = new Handler(FgThread.get().getLooper());
    private static HandlerThread mLcmCommonHanlderThread = null;
    private static Handler mLcmCommonHandler = null;
    private static Handler mMainHandler = null;
    public static final ScheduledExecutorService mScheduledService = Executors.newScheduledThreadPool(3);

    public static Handler getMainHandler(Context context) {
        if (mMainHandler != null) {
            return mMainHandler;
        }
        if (context != null) {
            mMainHandler = new Handler(context.getMainLooper());
        }
        return mMainHandler;
    }

    public static ExecutorService newFixedThreadPool(int nThreads) {
        return new ThreadPoolExecutor(nThreads, nThreads, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue());
    }

    public static ExecutorService newCachedThreadPool() {
        return new ThreadPoolExecutor(0, Integer.MAX_VALUE, 60L, TimeUnit.SECONDS, new SynchronousQueue());
    }

    public static Handler getLcmCommonHandler() {
        if (mLcmCommonHandler != null) {
            return mLcmCommonHandler;
        }
        getLcmCommonHandlerThread();
        mLcmCommonHandler = new Handler(mLcmCommonHanlderThread.getLooper());
        return mLcmCommonHandler;
    }

    public static HandlerThread getLcmCommonHandlerThread() {
        if (mLcmCommonHanlderThread == null) {
            mLcmCommonHanlderThread = new HandlerThread("LcmCommonThread");
            mLcmCommonHanlderThread.start();
        }
        return mLcmCommonHanlderThread;
    }
}
