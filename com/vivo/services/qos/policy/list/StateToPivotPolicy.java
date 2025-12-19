package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.vpivot.VivoPivotImpl;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class StateToPivotPolicy extends BasePolicy implements ISceneListener {
    public StateToPivotPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSInjectorImpl.getInstance().registerScene(2, this);
        QoSInjectorImpl.getInstance().registerScene(4, this);
        QoSInjectorImpl.getInstance().registerScene(1, this);
        QoSInjectorImpl.getInstance().registerScene(3, this);
        QoSInjectorImpl.getInstance().registerScene(5, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSInjectorImpl.getInstance().unRegisterScene(2, this);
        QoSInjectorImpl.getInstance().unRegisterScene(4, this);
        QoSInjectorImpl.getInstance().unRegisterScene(1, this);
        QoSInjectorImpl.getInstance().unRegisterScene(3, this);
        QoSInjectorImpl.getInstance().unRegisterScene(5, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        Bundle bundle = new Bundle();
        bundle.putInt("sceneId", sceneId);
        bundle.putBoolean("begin", begin);
        bundle.putInt("uid", uid);
        bundle.putInt("pid", pid);
        bundle.putString("pkg", pkgName);
        bundle.putString("reason", reason);
        distributeSceneToPivot(bundle);
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    private void distributeSceneToPivot(final Bundle bundle) {
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.StateToPivotPolicy$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$distributeSceneToPivot$0(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$distributeSceneToPivot$0(Bundle bundle) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "distributeSceneToPivot() " + bundle);
        }
        VivoPivotImpl.getInstance().sendEventVPivot("qos_scene", bundle);
    }

    private final class H extends Handler {
        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int pid = msg.what;
            if (pid > 0) {
                int i = msg.arg1;
                int i2 = msg.arg2;
            }
        }
    }
}
