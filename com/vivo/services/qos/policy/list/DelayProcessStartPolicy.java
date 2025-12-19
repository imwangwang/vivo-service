package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.job.JobSchedulerService;
import com.android.server.job.controllers.JobStatus;
import com.vivo.services.proxy.appstart.AppStartSceneProxyManager;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.HashSet;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DelayProcessStartPolicy extends BasePolicy implements ISceneListener {
    private static final HashSet<Integer> mDelayedTypes = new HashSet<>();
    private static boolean mAppStarting = false;
    private static int mAppStartType = 0;
    private static String mPkgName = null;
    private static int mUid = -1;
    private static JobSchedulerService mJobSchedulerService = null;

    public DelayProcessStartPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(1, this);
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int startType, String reason, long timeout) {
        Log.e(this.TAG, "onSceneStateChange: sceneId = " + sceneId + " begin = " + begin + " reason = " + reason + " startType = " + startType);
        if (sceneId == 1 && startType != 4) {
            if (begin) {
                mAppStarting = true;
                mAppStartType = startType;
                mUid = uid;
                mPkgName = pkgName;
                return;
            }
            mAppStarting = false;
            mAppStartType = 0;
            mUid = -1;
            mPkgName = null;
            AppStartSceneProxyManager.onAppStartEnd();
            rescheduleJobServiceIfNeeded();
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    public void initService(JobSchedulerService service) {
        mJobSchedulerService = service;
    }

    public boolean delayProcessStartForQoS(int type, String pkgName, int uid) {
        if (mJobSchedulerService == null || SystemState.getInstance().maybeInCtsMode() || maybeCtsPackage(pkgName)) {
            return false;
        }
        boolean delayProcStart = false;
        if (mAppStarting && mAppStartType != 2 && (pkgName == null || !pkgName.equals(mPkgName) || uid != mUid)) {
            delayProcStart = true;
        }
        if (delayProcStart) {
            onProcessDelayStart(type, pkgName, uid);
        }
        return delayProcStart;
    }

    private void rescheduleJobServiceIfNeeded() {
        boolean reschedule;
        synchronized (mDelayedTypes) {
            reschedule = mDelayedTypes.contains(2);
            mDelayedTypes.clear();
        }
        if (reschedule) {
            VSlog.i(this.TAG, "rescheduleJobService.");
            if (mJobSchedulerService != null) {
                mJobSchedulerService.onRunJobNow((JobStatus) null);
            } else {
                VSlog.w(this.TAG, "rescheduleJobService: mJobSchedulerService is null!");
            }
        }
    }

    private void onProcessDelayStart(int type, String pkgName, int uid) {
        if (type == 2) {
            synchronized (mDelayedTypes) {
                mDelayedTypes.add(Integer.valueOf(type));
            }
        }
    }

    private boolean maybeCtsPackage(String pkgName) {
        return pkgName != null && pkgName.contains(".cts");
    }
}
