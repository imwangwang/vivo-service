package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.os.PowerManagerInternal;
import android.os.Process;
import com.android.server.LocalServices;
import com.android.server.ThreadPriorityBooster;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneConstants;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SVPPolicy extends BasePolicy implements ISceneListener {
    private final Runnable mBoostPMSTidToSVPTimeout;
    private int mPowerManagerThreadId;

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        boostPMSTidToSVP(false);
    }

    public SVPPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mBoostPMSTidToSVPTimeout = new Runnable() { // from class: com.vivo.services.qos.policy.list.SVPPolicy$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        };
        this.mPowerManagerThreadId = -1;
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    public void active() {
        QoSManager.getInstance().registerScene(9, this);
        QoSManager.getInstance().registerScene(24, this);
        try {
            ((PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class)).getPowerThreadHandler().post(new Runnable() { // from class: com.vivo.services.qos.policy.list.SVPPolicy$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$active$1();
                }
            });
        } catch (Exception e) {
            VSlog.e(this.TAG, "get PowerManagerThreadId failed!!!", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$active$1() {
        this.mPowerManagerThreadId = Process.myTid();
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(9, this);
        QoSManager.getInstance().unRegisterScene(24, this);
        this.mPowerManagerThreadId = -1;
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 9 && SceneConstants.SCAN_REASON_NET_BOOST.equals(reason)) {
            ThreadPriorityBooster.setSvpThread(tid, 3, begin);
        } else if (sceneId == 24) {
            ThreadPriorityBooster.setSvpThread(tid, 2, begin);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void onScreenChanged(int screenState) {
        if (this.mPowerManagerThreadId != -1 && 2 == screenState) {
            boostPMSTidToSVP(true);
        }
    }

    private void boostPMSTidToSVP(boolean boost) {
        if (this.mPowerManagerThreadId == -1) {
            return;
        }
        if (!boost) {
            ThreadPriorityBooster.setSvpThread(this.mPowerManagerThreadId, 2, false);
            return;
        }
        if (this.mScheduler.hasCallbacks(this.mBoostPMSTidToSVPTimeout)) {
            this.mScheduler.removeCallbacks(this.mBoostPMSTidToSVPTimeout);
            ThreadPriorityBooster.setSvpThread(this.mPowerManagerThreadId, 2, false);
        }
        ThreadPriorityBooster.setSvpThread(this.mPowerManagerThreadId, 2, true);
        this.mScheduler.postDelayed(this.mBoostPMSTidToSVPTimeout, 500L);
    }
}
