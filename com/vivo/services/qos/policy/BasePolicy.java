package com.vivo.services.qos.policy;

import android.content.Context;
import android.os.Handler;
import com.vivo.services.qos.QoSCoreThread;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.concurrent.atomic.AtomicBoolean;

/* loaded from: classes.dex */
public abstract class BasePolicy {
    protected final String TAG;
    protected final Context mContext;
    protected final int mPolicyId;
    public final String mPolicyName;
    private final AtomicBoolean mActive = new AtomicBoolean();
    protected volatile Handler mScheduler = QoSCoreThread.getInstance().getHandler();

    protected abstract void active();

    protected abstract void dump(FileDescriptor fileDescriptor, PrintWriter printWriter, String[] strArr);

    protected abstract void inactive();

    public BasePolicy(int policyId, String policyName, Context context) {
        this.TAG = "PerfQoS[" + policyName + "]";
        this.mPolicyId = policyId;
        this.mPolicyName = policyName;
        this.mContext = context;
    }

    public boolean isActive() {
        return this.mActive.get();
    }

    public void makeActive() {
        if (!this.mActive.get()) {
            active();
            this.mActive.set(true);
        }
    }

    public void makeInactive() {
        if (this.mActive.get()) {
            inactive();
            this.mActive.set(false);
        }
    }

    public void post(Runnable runnable) {
        if (runnable == null) {
            return;
        }
        this.mScheduler.post(runnable);
    }

    protected void setScheduler(Handler scheduler) {
        if (scheduler != null) {
            this.mScheduler = scheduler;
        }
    }
}
