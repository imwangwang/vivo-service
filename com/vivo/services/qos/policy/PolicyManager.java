package com.vivo.services.qos.policy;

import android.content.Context;
import android.os.Handler;
import android.os.Process;
import android.util.SparseArray;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.list.ANRPolicy;
import com.vivo.services.qos.policy.list.AODPolicy;
import com.vivo.services.qos.policy.list.AppBigDataPolicy;
import com.vivo.services.qos.policy.list.AppBoostPolicy;
import com.vivo.services.qos.policy.list.BootUpPolicy;
import com.vivo.services.qos.policy.list.CGroupPolicy;
import com.vivo.services.qos.policy.list.CPUAffinityPolicy;
import com.vivo.services.qos.policy.list.CPUFreqPolicy;
import com.vivo.services.qos.policy.list.CPULimitPolicy;
import com.vivo.services.qos.policy.list.CarNetPolicy;
import com.vivo.services.qos.policy.list.ConsecutiveFramePolicy;
import com.vivo.services.qos.policy.list.DelayGCPolicy;
import com.vivo.services.qos.policy.list.DelayProcessStartPolicy;
import com.vivo.services.qos.policy.list.Dex2oatPolicy;
import com.vivo.services.qos.policy.list.DexoptOptimizerPolicy;
import com.vivo.services.qos.policy.list.FreezerPolicy;
import com.vivo.services.qos.policy.list.GPUPolicy;
import com.vivo.services.qos.policy.list.IoPreloadPolicy;
import com.vivo.services.qos.policy.list.MultiWindowPolicy;
import com.vivo.services.qos.policy.list.PreStartAppPolicy;
import com.vivo.services.qos.policy.list.QoSPolicy;
import com.vivo.services.qos.policy.list.RTPolicy;
import com.vivo.services.qos.policy.list.SVPPolicy;
import com.vivo.services.qos.policy.list.SlidePolicy;
import com.vivo.services.qos.policy.list.StateToGameWatchPolicy;
import com.vivo.services.qos.policy.list.StateToKernelPolicy;
import com.vivo.services.qos.policy.list.StateToOtherModulesPolicy;
import com.vivo.services.qos.policy.list.StateToPivotPolicy;
import com.vivo.services.qos.policy.list.StateToRMSPolicy;
import com.vivo.services.qos.policy.list.UIFirstPolicy;
import java.com.vivo.services.qos.policy.list.UnisocPolicy;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class PolicyManager {
    private static final String TAG = "PerfQoS[PolicyManager]";
    public static final SparseArray<BasePolicy> sPolicyInstanceMap = new SparseArray<>();
    private static volatile PolicyManager sPolicyManager;
    private final Context mContext = QoSManager.getInstance().getContext();
    private final Handler mHandler = QoSCoreThread.getInstance().getHandler();

    private PolicyManager() {
    }

    public static PolicyManager getInstance() {
        if (sPolicyManager == null) {
            synchronized (PolicyManager.class) {
                if (sPolicyManager == null) {
                    sPolicyManager = new PolicyManager();
                }
            }
        }
        return sPolicyManager;
    }

    public BasePolicy getBasePolicy(int policyId) {
        BasePolicy basePolicy = getBasePolicy(policyId, false);
        if (basePolicy != null && basePolicy.isActive()) {
            return basePolicy;
        }
        return null;
    }

    public void makeActive(final int policyId) {
        if (Process.myTid() == QoSCoreThread.getInstance().getQoSThreadTid()) {
            lambda$makeActive$0(policyId);
        } else {
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.policy.PolicyManager$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$makeActive$0(policyId);
                }
            });
        }
    }

    public void makeInactive(final int policyId) {
        if (Process.myTid() == QoSCoreThread.getInstance().getQoSThreadTid()) {
            lambda$makeInactive$1(policyId);
        } else {
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.policy.PolicyManager$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$makeInactive$1(policyId);
                }
            });
        }
    }

    public void dump(int policyId, FileDescriptor fd, PrintWriter pw, String[] args) {
        BasePolicy basePolicy = getBasePolicy(policyId, false);
        if (basePolicy != null && basePolicy.isActive()) {
            basePolicy.dump(fd, pw, args);
            return;
        }
        String description = "dump failed!!!This policy is not definition or inactive!!!PolicyId:" + policyId;
        VSlog.w(TAG, description);
        if (pw != null) {
            try {
                pw.println(description);
            } catch (Exception e) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: postActive, reason: merged with bridge method [inline-methods] */
    public void lambda$makeActive$0(int policyId) {
        BasePolicy basePolicy = getBasePolicy(policyId, true);
        if (basePolicy != null) {
            basePolicy.makeActive();
        } else {
            VSlog.w(TAG, "makeActive failed!!!This policy is not definition!!!PolicyId:" + policyId);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: postInactive, reason: merged with bridge method [inline-methods] */
    public void lambda$makeInactive$1(int policyId) {
        BasePolicy basePolicy = getBasePolicy(policyId, false);
        if (basePolicy != null) {
            basePolicy.makeInactive();
            removeBasePolicyCache(policyId);
        } else {
            VSlog.w(TAG, "makeInactive failed!!!This policy is not definition!!!PolicyId:" + policyId);
        }
    }

    private BasePolicy getBasePolicy(int policyId, boolean canNewBasePolicy) {
        BasePolicy basePolicy;
        if (this.mContext == null) {
            return null;
        }
        synchronized (sPolicyInstanceMap) {
            basePolicy = sPolicyInstanceMap.get(policyId);
        }
        if (basePolicy == null && canNewBasePolicy && Process.myTid() == QoSCoreThread.getInstance().getQoSThreadTid()) {
            if (policyId == 1) {
                basePolicy = new QoSPolicy(policyId, QoSPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 2) {
                basePolicy = new DelayGCPolicy(policyId, DelayGCPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 3) {
                basePolicy = new DelayProcessStartPolicy(policyId, DelayProcessStartPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 4) {
                basePolicy = new StateToRMSPolicy(policyId, StateToRMSPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 5) {
                basePolicy = new AODPolicy(policyId, AODPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 6) {
                basePolicy = new CPULimitPolicy(policyId, CPULimitPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 7) {
                basePolicy = new RTPolicy(policyId, RTPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 8) {
                basePolicy = new Dex2oatPolicy(policyId, Dex2oatPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 9) {
                basePolicy = new ANRPolicy(policyId, ANRPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 10) {
                basePolicy = new CPUAffinityPolicy(policyId, CPUAffinityPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 11) {
                basePolicy = new CPUFreqPolicy(policyId, CPUFreqPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 12) {
                basePolicy = new FreezerPolicy(policyId, FreezerPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 13) {
                basePolicy = new SVPPolicy(policyId, SVPPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 14) {
                basePolicy = new CGroupPolicy(policyId, CGroupPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 15) {
                basePolicy = new IoPreloadPolicy(policyId, IoPreloadPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 16) {
                basePolicy = new BootUpPolicy(policyId, BootUpPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 17) {
                basePolicy = new DexoptOptimizerPolicy(policyId, DexoptOptimizerPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 18) {
                basePolicy = new StateToKernelPolicy(policyId, StateToKernelPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 20) {
                basePolicy = new StateToGameWatchPolicy(policyId, StateToGameWatchPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 19) {
                basePolicy = new PreStartAppPolicy(policyId, PreStartAppPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 21) {
                basePolicy = new StateToOtherModulesPolicy(policyId, StateToOtherModulesPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 22) {
                basePolicy = new AppBoostPolicy(policyId, AppBoostPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 23) {
                basePolicy = new CarNetPolicy(policyId, CarNetPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 24) {
                basePolicy = new GPUPolicy(policyId, GPUPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 25) {
                basePolicy = new UIFirstPolicy(policyId, UIFirstPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 26) {
                basePolicy = new SlidePolicy(policyId, SlidePolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 27) {
                basePolicy = new MultiWindowPolicy(policyId, MultiWindowPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 28) {
                basePolicy = new AppBigDataPolicy(policyId, AppBigDataPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 29) {
                basePolicy = new GPUFreqPolicy(policyId, GPUFreqPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 30) {
                basePolicy = new StateToPivotPolicy(policyId, StateToPivotPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 31) {
                basePolicy = new UnisocPolicy(policyId, UnisocPolicy.class.getSimpleName(), this.mContext);
            } else if (policyId == 33) {
                basePolicy = new ConsecutiveFramePolicy(policyId, ConsecutiveFramePolicy.class.getSimpleName(), this.mContext);
            }
            if (basePolicy != null) {
                synchronized (sPolicyInstanceMap) {
                    sPolicyInstanceMap.put(policyId, basePolicy);
                }
            }
        }
        return basePolicy;
    }

    private void removeBasePolicyCache(int policyId) {
        synchronized (sPolicyInstanceMap) {
            sPolicyInstanceMap.remove(policyId);
        }
    }
}
