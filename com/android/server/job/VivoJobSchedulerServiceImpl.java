package com.android.server.job;

import android.app.job.JobInfo;
import android.content.Context;
import android.os.Binder;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import com.android.server.SystemService;
import com.android.server.job.controllers.JobStatus;
import com.android.server.notification.VivoSuperXNotificationManager;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.security.server.VivoPermissionService;
import com.vivo.services.security.server.VivoPermissionUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoJobSchedulerServiceImpl implements IVivoJobSchedulerService {
    private static final ArrayMap<Integer, String> JOBID_TO_PACKAGENAME = new ArrayMap<>();
    static final String TAG = "VivoJobSchedulerServiceImpl";
    private final Context mContext;
    final Object mLock = new Object();
    private final JobSchedulerService mService;

    public VivoJobSchedulerServiceImpl(Context context, SystemService service) {
        this.mContext = context;
        this.mService = (JobSchedulerService) service;
        QoSInjectorImpl.getInstance().notifyInitJobService(this.mService);
    }

    public int onFrozenPackage(String packageName, int uid, boolean isFrozen) {
        int callingUid;
        if (TextUtils.isEmpty(packageName) || (callingUid = Binder.getCallingUid()) != 1000 || !isFrozen) {
            return 0;
        }
        synchronized (this.mService.mLock) {
            ArraySet<JobStatus> jobs = this.mService.mJobs.getJobsByUid(uid);
            if (jobs != null && !jobs.isEmpty()) {
                int count = 0;
                for (int i = jobs.size() - 1; i >= 0; i--) {
                    JobStatus job = jobs.valueAt(i);
                    if (packageName.equals(job.getSourcePackageName()) && !this.mService.isCurrentlyRunningLocked(job) && this.mService.cancelJob(job.getUid(), job.getNamespace(), job.getJobId(), callingUid, 13)) {
                        VSlog.i(TAG, "Cancel Job of frozen package [" + packageName + ", " + uid + "], jobInfo = " + job.getJob());
                        count++;
                    }
                }
                return count;
            }
            return 0;
        }
    }

    static {
        JOBID_TO_PACKAGENAME.put(Integer.valueOf(ProcessList.SERVICE_B_ADJ), VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(801, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(808, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(811, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(812, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(1145656139, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(13254266, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(882313, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(27042305, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(2030028, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(203142925, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(882313, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(191934935, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(3923512, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(546357475, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(546378950, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(204561367, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(765123, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(100500, VivoPermissionUtils.OS_PKG);
        JOBID_TO_PACKAGENAME.put(991, "com.vivo.abe");
        JOBID_TO_PACKAGENAME.put(992, "com.vivo.abe");
        JOBID_TO_PACKAGENAME.put(993, "com.vivo.abe");
        JOBID_TO_PACKAGENAME.put(994, "com.vivo.abe");
        JOBID_TO_PACKAGENAME.put(995, "com.vivo.abe");
        JOBID_TO_PACKAGENAME.put(6666, "com.vivo.vms");
        JOBID_TO_PACKAGENAME.put(3345678, "com.android.networkstack.inprocess");
        JOBID_TO_PACKAGENAME.put(1001001, "com.vivo.globalanimation");
        JOBID_TO_PACKAGENAME.put(1, "com.android.providers.settings");
        JOBID_TO_PACKAGENAME.put(6020071, VivoPermissionService.INTENT_PERMISSION_MANAGER);
        JOBID_TO_PACKAGENAME.put(100, "com.android.settings");
        JOBID_TO_PACKAGENAME.put(101, "com.android.settings");
        JOBID_TO_PACKAGENAME.put(111, VivoSuperXNotificationManager.ASSIST_PKG);
        JOBID_TO_PACKAGENAME.put(10001, VivoSuperXNotificationManager.ASSIST_PKG);
        JOBID_TO_PACKAGENAME.put(200001, "com.vivo.daemonService");
        JOBID_TO_PACKAGENAME.put(200002, "com.vivo.daemonService");
    }

    public void checkJobidIfConflicting(JobInfo job, String packageName) {
        String packageValue;
        synchronized (this.mLock) {
            if (JOBID_TO_PACKAGENAME.containsKey(Integer.valueOf(job.getId())) && (packageValue = JOBID_TO_PACKAGENAME.get(Integer.valueOf(job.getId()))) != null && packageName != null && !packageValue.equals(packageName)) {
                VSlog.v(TAG, "checkJobidIfConflicting: Both " + packageValue + " and " + packageName + " use the same jobid " + job.getId());
            }
        }
    }
}
