package com.vivo.server.pem.usage.job;

import android.content.Context;
import android.os.Bundle;
import android.os.Message;
import android.util.ArrayMap;
import com.android.server.AppSchedulingModuleThread;
import com.android.server.job.JobSchedulerService;
import com.android.server.job.controllers.JobStatus;
import com.vivo.server.pem.usage.URMessenger;
import com.vivo.server.pem.usage.UsageRestrictionController;
import com.vivo.server.pem.usage.UsageRestrictionManager;
import com.vivo.server.pem.usage.job.JobConstraints;
import com.vivo.server.pem.usage.job.JobRestrictionControllerInternal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Function;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class JobRestrictionController implements JobRestrictionControllerInternal, UsageRestrictionController {
    private static final boolean DEBUG = JobSchedulerService.DEBUG;
    private static final String TAG = "JobRestrictionController";
    private final Map<Class<?>, ArrayMap<JobRestrictionControllerInternal.ConstantsChangedListener, Executor>> mConstantsListeners = new ArrayMap();
    private final JobTracker mJobTracker;
    final UsageRestrictionManager mRestrictionManager;

    public JobRestrictionController(Context context, UsageRestrictionManager usageRestrictionManager) {
        this.mRestrictionManager = usageRestrictionManager;
        this.mJobTracker = new JobTracker(context, this);
    }

    private void handleUpdateConstantsMessage(Bundle constants) {
        Bundle thermalConstants = constants.getBundle(JobThermalConstants.CONSTRAINT_TYPE_JOB_THERMAL_RESTRICTION);
        if (thermalConstants != null) {
            VSlog.d(TAG, "handleUpdateConstantsMessage: JOB_THERMAL_RESTRICTION");
            updateThermalConstants(thermalConstants);
        }
    }

    private void updateThermalConstants(Bundle constants) {
        Executor executor;
        synchronized (this.mConstantsListeners) {
            ArrayMap<JobRestrictionControllerInternal.ConstantsChangedListener, Executor> listeners = this.mConstantsListeners.get(JobRestrictionControllerInternal.ThermalConstantsListener.class);
            if (listeners != null && listeners.size() != 0) {
                synchronized (listeners) {
                    List<JobConstraints.ThermalConstant> allowConstants = new ArrayList<>();
                    final List<JobConstraints.ThermalConstant> forbidConstants = new ArrayList<>();
                    JobThermalConstants.parseConstants(constants, allowConstants, forbidConstants);
                    final Map<List<String>, List<JobConstraints.ThermalConstant>> pkgAllowConstants = new ArrayMap<>();
                    final Map<List<String>, List<JobConstraints.ThermalConstant>> pkgForbidConstants = new ArrayMap<>();
                    final Map<String, List<JobConstraints.ThermalConstant>> jobSvcAllowConstants = new ArrayMap<>();
                    final Map<String, List<JobConstraints.ThermalConstant>> jobSvcForbidConstants = new ArrayMap<>();
                    JobThermalConstants.parseExtraConstants(constants, pkgAllowConstants, pkgForbidConstants, jobSvcAllowConstants, jobSvcForbidConstants);
                    int i = 0;
                    while (i < listeners.size()) {
                        final JobRestrictionControllerInternal.ThermalConstantsListener listener = listeners.keyAt(i);
                        Executor executor2 = listeners.valueAt(i);
                        if (executor2 != null) {
                            executor = executor2;
                        } else {
                            executor = AppSchedulingModuleThread.getExecutor();
                        }
                        final List<JobConstraints.ThermalConstant> list = allowConstants;
                        executor.execute(new Runnable() { // from class: com.vivo.server.pem.usage.job.JobRestrictionController$$ExternalSyntheticLambda2
                            @Override // java.lang.Runnable
                            public final void run() {
                                JobRestrictionController.lambda$updateThermalConstants$0(listener, list, forbidConstants, pkgAllowConstants, pkgForbidConstants, jobSvcAllowConstants, jobSvcForbidConstants);
                            }
                        });
                        i++;
                        allowConstants = allowConstants;
                        jobSvcForbidConstants = jobSvcForbidConstants;
                    }
                }
                return;
            }
            VSlog.d(TAG, "No thermal constants changed listener " + JobRestrictionControllerInternal.ThermalConstantsListener.class);
        }
    }

    static /* synthetic */ void lambda$updateThermalConstants$0(JobRestrictionControllerInternal.ThermalConstantsListener listener, List allowConstants, List forbidConstants, Map pkgAllowConstants, Map pkgForbidConstants, Map jobSvcAllowConstants, Map jobSvcForbidConstants) {
        listener.onConstantsUpdated(allowConstants, forbidConstants);
        listener.onExtraConstantsUpdatedWithPackage(pkgAllowConstants, pkgForbidConstants);
        listener.onExtraConstantsUpdatedWithJobService(jobSvcAllowConstants, jobSvcForbidConstants);
    }

    public void noteCheckJobThermalRestrictionLocked(Object jobStatus, boolean isRestricted) {
        this.mJobTracker.onCheckJobRestrictionLocked((JobStatus) jobStatus, isRestricted);
    }

    public void noteUidProcStateChanged(int uid, int procState) {
        this.mJobTracker.onUidProcStateChanged(uid, procState);
    }

    @Override // com.vivo.server.pem.usage.UsageRestrictionController
    public void handleUsageRestrictionMessage(Message message) {
        if (DEBUG) {
            VSlog.d(TAG, "handleUpdateConstantsMessage " + message.what);
        }
        switch (message.what) {
            case URMessenger.MSG_JOB_UPDATE_CONSTANTS /* 65537 */:
                handleUpdateConstantsMessage(message.getData());
                break;
        }
    }

    void sendMessageToPEM(Message message) {
        this.mRestrictionManager.sendMessageToPEM(message);
    }

    public void addConstantsChangedListener(Class<? extends JobRestrictionControllerInternal.ConstantsChangedListener> constantsType, JobRestrictionControllerInternal.ConstantsChangedListener listener, Executor executor) {
        Map<JobRestrictionControllerInternal.ConstantsChangedListener, Executor> listeners;
        synchronized (this.mConstantsListeners) {
            VSlog.d(TAG, "addConstantsChangedListener " + constantsType);
            listeners = this.mConstantsListeners.computeIfAbsent(constantsType, new Function() { // from class: com.vivo.server.pem.usage.job.JobRestrictionController$$ExternalSyntheticLambda1
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return JobRestrictionController.lambda$addConstantsChangedListener$1((Class) obj);
                }
            });
        }
        synchronized (listeners) {
            listeners.put(listener, executor);
        }
    }

    static /* synthetic */ ArrayMap lambda$addConstantsChangedListener$1(Class k) {
        return new ArrayMap();
    }

    public void removeConstantsChangedListener(Class<? extends JobRestrictionControllerInternal.ConstantsChangedListener> constantsType, JobRestrictionControllerInternal.ConstantsChangedListener listener) {
        Map<JobRestrictionControllerInternal.ConstantsChangedListener, Executor> listeners;
        synchronized (this.mConstantsListeners) {
            listeners = this.mConstantsListeners.computeIfAbsent(constantsType, new Function() { // from class: com.vivo.server.pem.usage.job.JobRestrictionController$$ExternalSyntheticLambda0
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return JobRestrictionController.lambda$removeConstantsChangedListener$2((Class) obj);
                }
            });
        }
        synchronized (listeners) {
            listeners.remove(listener);
        }
    }

    static /* synthetic */ ArrayMap lambda$removeConstantsChangedListener$2(Class k) {
        return new ArrayMap();
    }

    public <T> IJobTracker<T> getJobTracker(Class<T> type) {
        return this.mJobTracker;
    }

    public boolean isTopStartedJob(Object jobStatus) {
        return this.mJobTracker.isTopStartedJob((JobStatus) jobStatus);
    }
}
