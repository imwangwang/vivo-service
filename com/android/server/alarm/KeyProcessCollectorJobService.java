package com.android.server.alarm;

import android.app.job.JobParameters;
import android.app.job.JobService;

/* loaded from: classes.dex */
public class KeyProcessCollectorJobService extends JobService {
    @Override // android.app.job.JobService
    public boolean onStartJob(JobParameters params) {
        VivoAlarmMgrServiceImpl.getInstance().onJobStart();
        return false;
    }

    @Override // android.app.job.JobService
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
