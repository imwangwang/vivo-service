package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.util.QoSUtils;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class StateToKernelPolicy extends BasePolicy implements ISceneListener {
    public StateToKernelPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(1, this);
        QoSManager.getInstance().registerScene(2, this);
        QoSManager.getInstance().registerScene(4, this);
        QoSManager.getInstance().registerScene(6, this);
        QoSManager.getInstance().registerScene(8, this);
        QoSManager.getInstance().registerScene(9, this);
        QoSManager.getInstance().registerScene(12, this);
        QoSManager.getInstance().registerScene(13, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId != 1) {
            if (sceneId != 2) {
                if (sceneId != 4) {
                    if (sceneId == 6) {
                        QoSUtils.setQoSRscUxState(4, begin);
                        return;
                    }
                    return;
                }
                QoSUtils.setQoSRscUxState(3, begin);
                return;
            }
            QoSUtils.setQoSRscUxState(2, begin);
            return;
        }
        QoSUtils.setQoSRscUxState(1, begin);
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }
}
