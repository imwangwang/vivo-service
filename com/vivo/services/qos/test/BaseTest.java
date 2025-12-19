package com.vivo.services.qos.test;

import android.content.Context;
import android.os.Handler;
import android.os.Process;
import com.vivo.services.qos.QoSCoreThread;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.concurrent.atomic.AtomicBoolean;

/* loaded from: classes.dex */
public abstract class BaseTest {
    protected final Context mContext;
    private final AtomicBoolean mActive = new AtomicBoolean();
    protected final String TAG = "PerfQoS[" + getClass().getSimpleName() + "]";
    protected Handler mScheduler = QoSCoreThread.getInstance().getHandler();

    protected abstract void active();

    protected abstract void dump(FileDescriptor fileDescriptor, PrintWriter printWriter, String[] strArr);

    protected abstract void inactive();

    public BaseTest(Context context) {
        this.mContext = context;
    }

    public boolean isActive() {
        return this.mActive.get();
    }

    public void makeActive() {
        if (!this.mActive.get() && Process.myTid() == QoSCoreThread.getInstance().getQoSThreadTid()) {
            active();
            this.mActive.set(true);
        }
    }

    public void makeInactive() {
        if (this.mActive.get() && Process.myTid() == QoSCoreThread.getInstance().getQoSThreadTid()) {
            inactive();
            this.mActive.set(false);
        }
    }

    protected void setScheduler(Handler scheduler) {
        if (scheduler != null) {
            this.mScheduler = scheduler;
        }
    }
}
