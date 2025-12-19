package com.vivo.services.qos;

import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.rms.util.JniTool;

/* loaded from: classes.dex */
public class QoSCoreThread {
    private static final String THREAD_NAME = "QoSCoreThread";
    private static volatile QoSCoreThread sQoSCoreThread;
    private final Handler mHandler;
    private final Looper mLooper;
    private int mQoSThreadTid;

    private QoSCoreThread() {
        HandlerThread handlerThread = new HandlerThread(THREAD_NAME);
        handlerThread.start();
        this.mLooper = handlerThread.getLooper();
        this.mHandler = new Handler(this.mLooper);
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.QoSCoreThread$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        this.mQoSThreadTid = Process.myTid();
        if ("SM8750".equals(DeviceUtils.getPlatform())) {
            JniTool.setAffinity(this.mQoSThreadTid, 0, 5);
        } else {
            JniTool.setAffinity(this.mQoSThreadTid, 0, 6);
        }
    }

    public static QoSCoreThread getInstance() {
        if (sQoSCoreThread == null) {
            synchronized (QoSCoreThread.class) {
                if (sQoSCoreThread == null) {
                    sQoSCoreThread = new QoSCoreThread();
                }
            }
        }
        return sQoSCoreThread;
    }

    public int getQoSThreadTid() {
        return this.mQoSThreadTid;
    }

    public Looper getLooper() {
        return this.mLooper;
    }

    public Handler getHandler() {
        return this.mHandler;
    }
}
