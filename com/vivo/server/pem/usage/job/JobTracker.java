package com.vivo.server.pem.usage.job;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.ArrayMap;
import android.util.ArraySet;
import android.util.SparseBooleanArray;
import android.util.SparseLongArray;
import com.android.server.AppSchedulingModuleThread;
import com.android.server.job.JobSchedulerService;
import com.android.server.job.controllers.JobStatus;
import com.vivo.server.pem.usage.URMessenger;
import com.vivo.server.pem.usage.job.JobTracker;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class JobTracker implements IJobTracker<JobStatus> {
    public static final String ALARM_TAG_PERIODIC_WIN = "JobRestriction.JobTracker.PERIODIC_STATS_WIN";
    public static final long STATS_WIN_INTERVAL_MS = 60000;
    public static final String TAG = "JobRestriction.JobTracker";
    private AlarmManager mAlarmManager;
    private final Context mContext;
    private final ExecutionWindow mExecWindow;
    private final JobRestrictionController mJRController;
    private final ThermalChangeStats mThermalChangeStats;
    private static final boolean DEBUG = JobSchedulerService.DEBUG;
    private static final ArraySet<JobStatus> mTopStartedJobs = new ArraySet<>();
    private static final ArraySet<Integer> mTopUid = new ArraySet<>();
    private static final ReentrantReadWriteLock sRWLock = new ReentrantReadWriteLock();
    private int mThermalStatus = 0;
    private long mWindowsCounts = 0;
    private final AlarmManager.OnAlarmListener mStatsWinExpiredListener = new AlarmManager.OnAlarmListener() { // from class: com.vivo.server.pem.usage.job.JobTracker.2
        @Override // android.app.AlarmManager.OnAlarmListener
        public void onAlarm() {
            VSlog.d(JobTracker.TAG, "statistics window expired");
            JobTracker.this.mHandler.obtainMessage(6).sendToTarget();
            JobTracker.this.scheduleStatWinPeriodicTimer();
        }
    };
    private final JtHandler mHandler = new JtHandler(AppSchedulingModuleThread.get().getLooper());
    private final JobStatsAgg mJobStatsAgg = new JobStatsAgg();

    JobTracker(Context context, JobRestrictionController controller) {
        this.mContext = context;
        this.mJRController = controller;
        this.mExecWindow = new ExecutionWindow(this.mHandler, new UidCpuReader(controller.mRestrictionManager), this.mJobStatsAgg);
        this.mThermalChangeStats = new ThermalChangeStats(this.mExecWindow);
    }

    static int getEffectiveProcessState(int procState) {
        if (procState == -1) {
            return 19;
        }
        if (procState <= 2) {
            return 2;
        }
        if (procState >= 7 && procState <= 8) {
            return 7;
        }
        if (procState > 11) {
            return procState < 20 ? 19 : 20;
        }
        return procState;
    }

    public void onSystemServicesReady() {
        PowerManager powerManager = (PowerManager) this.mContext.getSystemService(PowerManager.class);
        powerManager.addThermalStatusListener(new PowerManager.OnThermalStatusChangedListener() { // from class: com.vivo.server.pem.usage.job.JobTracker.1
            @Override // android.os.PowerManager.OnThermalStatusChangedListener
            public void onThermalStatusChanged(int status) {
                int preStatus = JobTracker.this.mThermalStatus;
                JobTracker.this.mThermalStatus = status;
                if (preStatus != status) {
                    JobTracker.this.mHandler.obtainMessage(5, preStatus, JobTracker.this.mThermalStatus).sendToTarget();
                }
            }
        });
        this.mAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
        scheduleStatWinPeriodicTimer();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scheduleStatWinPeriodicTimer() {
        this.mAlarmManager.set(3, SystemClock.elapsedRealtime() + 60000, ALARM_TAG_PERIODIC_WIN, this.mStatsWinExpiredListener, this.mHandler);
    }

    private int getUidState(int uid) {
        return this.mJRController.mRestrictionManager.getUidState(uid);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateTopStartedJob(JobStatus jobStatus, boolean isAdd) {
        sRWLock.writeLock().lock();
        try {
            if (isAdd) {
                if (mTopUid.contains(Integer.valueOf(jobStatus.getSourceUid()))) {
                    mTopStartedJobs.add(jobStatus);
                }
            } else {
                mTopStartedJobs.remove(jobStatus);
            }
        } finally {
            sRWLock.writeLock().unlock();
        }
    }

    public boolean isTopStartedJob(JobStatus jobStatus) {
        sRWLock.readLock().lock();
        try {
            return mTopStartedJobs.contains(jobStatus);
        } finally {
            sRWLock.readLock().unlock();
        }
    }

    public void onCheckJobRestrictionLocked(JobStatus jobStatus, boolean z) {
        this.mHandler.obtainMessage(4, z ? 1 : 0, 0, jobStatus).sendToTarget();
    }

    public void prepareForExecutionLocked(JobStatus jobStatus) {
        this.mHandler.obtainMessage(2, jobStatus).sendToTarget();
    }

    public void unprepareFromExecutionLocked(JobStatus jobStatus) {
        this.mHandler.obtainMessage(3, jobStatus).sendToTarget();
    }

    public void maybeStopTrackingJobLocked(JobStatus jobStatus, JobStatus incomingJob) {
        unprepareFromExecutionLocked(jobStatus);
    }

    public void onUidProcStateChanged(int uid, int procState) {
        sRWLock.writeLock().lock();
        try {
            if (procState <= 2) {
                mTopUid.add(Integer.valueOf(uid));
            } else {
                mTopUid.remove(Integer.valueOf(uid));
            }
            sRWLock.writeLock().unlock();
            this.mHandler.obtainMessage(1, uid, procState).sendToTarget();
        } catch (Throwable th) {
            sRWLock.writeLock().unlock();
            throw th;
        }
    }

    private class JtHandler extends Handler {
        static final int MSG_CHECK_JOB_RESTRICTION = 4;
        static final int MSG_JOB_START = 2;
        static final int MSG_JOB_STOP = 3;
        static final int MSG_STAT_WINDOW_TIME_EXPIRED = 6;
        static final int MSG_THERMAL_STATUS_CHANGED = 5;
        static final int MSG_UID_PROCESS_STATE_CHANGED = 1;

        JtHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    int uid = msg.arg1;
                    int effProcState = JobTracker.getEffectiveProcessState(msg.arg2);
                    JobTracker.this.handleUidStateChangedLocked(uid, effProcState);
                    break;
                case 2:
                    JobStatus jobStatus = (JobStatus) msg.obj;
                    JobTracker.this.updateTopStartedJob(jobStatus, true);
                    String pkgName = jobStatus.getJob().getService().getPackageName();
                    JobTracker.this.handleJobStartLocked(jobStatus, jobStatus.getUid(), pkgName);
                    break;
                case 3:
                    JobStatus jobStatus2 = (JobStatus) msg.obj;
                    JobTracker.this.updateTopStartedJob(jobStatus2, false);
                    String pkgName2 = jobStatus2.getJob().getService().getPackageName();
                    JobTracker.this.handleJobStopLocked(jobStatus2, jobStatus2.getUid(), pkgName2);
                    break;
                case 4:
                    JobStatus jobStatus3 = (JobStatus) msg.obj;
                    boolean isRestricted = msg.arg1 > 0;
                    String pkg = jobStatus3.getJob().getService().getPackageName();
                    int uid2 = jobStatus3.getUid();
                    JobTracker.this.handleCheckJobRestrictionLocked(jobStatus3, uid2, pkg, isRestricted);
                    break;
                case 5:
                    JobTracker.this.handleThermalStatusChangedLocked(msg.arg1, msg.arg2);
                    break;
                case 6:
                    JobTracker.this.handleStatsWindowTimeExpiredLocked();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleJobStartLocked(JobStatus jobStatus, final int uid, String pkgName) {
        UidJobStats uidJobStats = this.mExecWindow.mUidJobStats.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$$ExternalSyntheticLambda1
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return this.f$0.lambda$handleJobStartLocked$0(uid, (Integer) obj);
            }
        });
        uidJobStats.startTrackingJobLocked(jobStatus, pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ UidJobStats lambda$handleJobStartLocked$0(int uid, Integer u) {
        int uidState = getUidState(uid);
        return new UidJobStats(getEffectiveProcessState(uidState));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleUidStateChangedLocked(int uid, int effProcState) {
        this.mExecWindow.onUidProcStateChanged(uid, effProcState);
        UidJobStats uidJobStats = this.mExecWindow.mUidJobStats.get(Integer.valueOf(uid));
        if (uidJobStats == null) {
            return;
        }
        uidJobStats.onUidProcStateChangedLocked(effProcState);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleJobStopLocked(JobStatus jobStatus, int uid, String pkgName) {
        UidJobStats uidJobStats = this.mExecWindow.mUidJobStats.get(Integer.valueOf(uid));
        if (uidJobStats == null) {
            return;
        }
        uidJobStats.stopTrackingJobLocked(jobStatus, pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleCheckJobRestrictionLocked(JobStatus jobStatus, int uid, String pkgName, boolean isRestricted) {
        UidJobStats uidJobStats = this.mExecWindow.mUidJobStats.get(Integer.valueOf(uid));
        if (uidJobStats == null) {
            return;
        }
        uidJobStats.onCheckJobRestrictionLocked(jobStatus, pkgName, isRestricted);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleThermalStatusChangedLocked(int previous, int current) {
        if (DEBUG) {
            VSlog.d(TAG, "thermal status from " + previous + " to " + current);
        }
        this.mExecWindow.onThermalStatusChangedLocked(previous, current);
        Consumer<Bundle> statsconsumer = new Consumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$$ExternalSyntheticLambda0
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$handleThermalStatusChangedLocked$1((Bundle) obj);
            }
        };
        this.mThermalChangeStats.onThermalStatusChangedLocked(previous, current, statsconsumer);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleThermalStatusChangedLocked$1(Bundle bundle) {
        Message message = new Message();
        message.what = URMessenger.MSG_JOB_REPORT_THERMAL_CHANGE_STATS;
        message.setData(bundle);
        this.mJRController.sendMessageToPEM(message);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleStatsWindowTimeExpiredLocked() {
        this.mExecWindow.onWindowTimeExpiredLocked();
        this.mWindowsCounts++;
        if (this.mWindowsCounts % 10 == 0) {
            Bundle bundle = this.mJobStatsAgg.cutoff();
            Message message = new Message();
            message.what = URMessenger.MSG_JOB_REPORT_JOB_STATS;
            message.setData(bundle);
            this.mJRController.sendMessageToPEM(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class WindowStatsProcessor implements Runnable {
        static final String CHAR_NEW_LINE = "\n";
        static final String CHAR_SPACE = " ";
        static final String PERSIST_STAT_JOB_DIR = "/data/system/pem/vlog/1500/job";
        static final String TAG_EXPEDITED_JOB = "EJ";
        static final String TAG_JOB_SERVICE = "JS";
        static final String TAG_PACKAGED = "PK";
        static final String TAG_PERIOD_WINDOW = "P";
        static final String TAG_REGULAR_JOB = "RJ";
        static final String TAG_THERMAL_STATUS = "TM";
        static final String TAG_UID = "U";
        private final JobStatsAgg mJobStatsAgg;
        private final WindowStats mWinStats;
        private final SimpleDateFormat mTimeFormat = new SimpleDateFormat("MM-dd-HH:mm:ss", Locale.US);
        private final DateTimeFormatter mDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US);
        private boolean mHasValidStats = false;

        WindowStatsProcessor(WindowStats winStats, JobStatsAgg jobStatsAgg) {
            this.mWinStats = winStats;
            this.mJobStatsAgg = jobStatsAgg;
        }

        private String prepareStatFilePath() {
            LocalDate currentDate = LocalDate.now();
            String formattedDate = currentDate.format(this.mDateFormatter);
            File dir = new File(PERSIST_STAT_JOB_DIR);
            dir.mkdirs();
            if (!dir.exists()) {
                return null;
            }
            File[] files = dir.listFiles();
            if (files != null && files.length > 5) {
                Arrays.sort(files, new Comparator<File>() { // from class: com.vivo.server.pem.usage.job.JobTracker.WindowStatsProcessor.1
                    @Override // java.util.Comparator
                    public int compare(File f1, File f2) {
                        return f2.getName().compareTo(f1.getName());
                    }
                });
                int i = files.length;
                while (true) {
                    i--;
                    if (i < 4) {
                        break;
                    }
                    files[i].delete();
                }
            }
            return "/data/system/pem/vlog/1500/job/stat_" + formattedDate;
        }

        @Override // java.lang.Runnable
        public void run() throws IOException {
            VSlog.d(JobTracker.TAG, "process window statistics");
            try {
                StringBuilder builder = new StringBuilder();
                processStats(builder);
                String content = builder.toString();
                if (content.isEmpty()) {
                    return;
                }
                String filePath = prepareStatFilePath();
                if (filePath == null) {
                    VSlog.e(JobTracker.TAG, "failed to prepare stat file");
                    return;
                }
                BufferedWriter writer = new BufferedWriter(new FileWriter(filePath, true));
                writer.append((CharSequence) content);
                writer.close();
            } catch (Exception e) {
                VSlog.e(JobTracker.TAG, "process failed", e);
            }
        }

        public void processStats(final StringBuilder builder) {
            this.mHasValidStats = false;
            if (!this.mWinStats.mData.isEmpty()) {
                long winElapsedTimeMs = this.mWinStats.mTime[1] - this.mWinStats.mTime[0];
                final long winUpTimeMs = this.mWinStats.mTime[3] - this.mWinStats.mTime[2];
                if (winElapsedTimeMs <= 0 || winUpTimeMs <= 0) {
                    return;
                }
                builder.append(CHAR_NEW_LINE).append(TAG_PERIOD_WINDOW).append(CHAR_SPACE).append(this.mTimeFormat.format(new Date())).append(CHAR_SPACE).append(winElapsedTimeMs).append(CHAR_SPACE).append(winUpTimeMs).append(CHAR_SPACE).append(this.mWinStats.mTime[5]).append(CHAR_SPACE).append(this.mWinStats.mTime[6]).append(CHAR_SPACE).append(CHAR_NEW_LINE);
                this.mWinStats.mData.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStatsProcessor$$ExternalSyntheticLambda8
                    @Override // java.util.function.BiConsumer
                    public final void accept(Object obj, Object obj2) {
                        this.f$0.lambda$processStats$8(builder, winUpTimeMs, (Integer) obj, (ArrayMap) obj2);
                    }
                });
                if (!this.mHasValidStats) {
                    builder.setLength(0);
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$processStats$8(final StringBuilder builder, final long winUpTimeMs, final Integer thermal, ArrayMap uidStats) {
            builder.append(TAG_THERMAL_STATUS).append(CHAR_SPACE).append(thermal).append(CHAR_SPACE).append(this.mWinStats.mThermalStatusDuration.get(thermal)).append(CHAR_NEW_LINE);
            uidStats.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStatsProcessor$$ExternalSyntheticLambda4
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    this.f$0.lambda$processStats$7(builder, thermal, winUpTimeMs, (Integer) obj, (JobTracker.UidJobStats) obj2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$processStats$7(final StringBuilder builder, final Integer thermal, final long winUpTimeMs, Integer uid, UidJobStats uidStat) {
            final long uidCpuTimeUs = this.mWinStats.mUidCpuDurationUs.get(uid.intValue());
            builder.append(TAG_UID).append(CHAR_SPACE).append(uid).append(CHAR_SPACE).append(uidCpuTimeUs).append(CHAR_SPACE).append(CHAR_NEW_LINE);
            uidStat.mPkgStats.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStatsProcessor$$ExternalSyntheticLambda0
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    this.f$0.lambda$processStats$6(builder, thermal, uidCpuTimeUs, winUpTimeMs, (String) obj, (JobTracker.PkgStat) obj2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$processStats$6(final StringBuilder builder, Integer thermal, final long uidCpuTimeUs, final long winUpTimeMs, final String pkgName, PkgStat pkgStat) {
            builder.append(TAG_PACKAGED).append(CHAR_SPACE).append(pkgName).append(CHAR_NEW_LINE);
            PkgStatsAgg pkgAgg = this.mJobStatsAgg.mPkgStatsAgg.computeIfAbsent(pkgName, new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStatsProcessor$$ExternalSyntheticLambda1
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return JobTracker.WindowStatsProcessor.lambda$processStats$0((String) obj);
                }
            });
            final PkgStatsAgg.Stats pkgThmAgg = pkgAgg.mThmAgg.computeIfAbsent(thermal, new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStatsProcessor$$ExternalSyntheticLambda2
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return JobTracker.WindowStatsProcessor.lambda$processStats$1((Integer) obj);
                }
            });
            pkgStat.mJobSvcs.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStatsProcessor$$ExternalSyntheticLambda3
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    this.f$0.lambda$processStats$5(builder, pkgName, pkgThmAgg, uidCpuTimeUs, winUpTimeMs, (String) obj, (JobTracker.JobSvcStat) obj2);
                }
            });
        }

        static /* synthetic */ PkgStatsAgg lambda$processStats$0(String n) {
            return new PkgStatsAgg();
        }

        static /* synthetic */ PkgStatsAgg.Stats lambda$processStats$1(Integer s) {
            return new PkgStatsAgg.Stats();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$processStats$5(StringBuilder builder, String pkgName, PkgStatsAgg.Stats pkgThmAgg, long uidCpuTimeUs, long winUpTimeMs, String jsName, JobSvcStat svcStat) {
            JobSvcStat jobSvcStat = svcStat;
            builder.append(TAG_JOB_SERVICE).append(CHAR_SPACE).append(jsName.replace(pkgName, "^")).append(CHAR_NEW_LINE);
            PkgStatsAgg.Stats.JSvcAgg jSvcAgg = pkgThmAgg.mJSvcAgg.computeIfAbsent(jsName, new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStatsProcessor$$ExternalSyntheticLambda5
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return JobTracker.WindowStatsProcessor.lambda$processStats$2((String) obj);
                }
            });
            int i = 0;
            while (i < jobSvcStat.mJobExecStats.length) {
                ArrayMap<Integer, JobExecStat> exeStats = jobSvcStat.mJobExecStats[i];
                int procStateNum = exeStats.size();
                if (procStateNum != 0) {
                    this.mHasValidStats = true;
                    boolean isRegularJob = i == 0;
                    String jobTyeTag = isRegularJob ? TAG_REGULAR_JOB : TAG_EXPEDITED_JOB;
                    builder.append(jobTyeTag).append(CHAR_NEW_LINE);
                    ArrayMap<Integer, JobExecStat> jobAgg = isRegularJob ? jSvcAgg.mRJobAgg : jSvcAgg.mEJobAgg;
                    for (Map.Entry<Integer, JobExecStat> e : exeStats.entrySet()) {
                        int procState = e.getKey().intValue();
                        JobExecStat execStat = e.getValue();
                        boolean isRegularJob2 = isRegularJob;
                        builder.append(procState).append(CHAR_SPACE).append(execStat.mExecTime).append(CHAR_SPACE).append(execStat.mJobCount).append(CHAR_SPACE).append(execStat.mFlag).append(CHAR_SPACE).append(execStat.mAllowCount).append(CHAR_SPACE).append(execStat.mForbidCount).append(CHAR_NEW_LINE);
                        if (procStateNum == 1) {
                            PkgStatsAgg.Stats.CpuAgg cpuAgg = pkgThmAgg.mCpuAgg.computeIfAbsent(Integer.valueOf(procState), new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStatsProcessor$$ExternalSyntheticLambda6
                                @Override // java.util.function.Function
                                public final Object apply(Object obj) {
                                    return JobTracker.WindowStatsProcessor.lambda$processStats$3((Integer) obj);
                                }
                            });
                            long uidWinCpuUtil = (uidCpuTimeUs / winUpTimeMs) / 10;
                            cpuAgg.aggregate(uidWinCpuUtil);
                        }
                        JobExecStat agg = jobAgg.computeIfAbsent(Integer.valueOf(procState), new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStatsProcessor$$ExternalSyntheticLambda7
                            @Override // java.util.function.Function
                            public final Object apply(Object obj) {
                                return JobTracker.WindowStatsProcessor.lambda$processStats$4((Integer) obj);
                            }
                        });
                        agg.merge(execStat);
                        isRegularJob = isRegularJob2;
                    }
                }
                i++;
                jobSvcStat = svcStat;
            }
        }

        static /* synthetic */ PkgStatsAgg.Stats.JSvcAgg lambda$processStats$2(String n) {
            return new PkgStatsAgg.Stats.JSvcAgg();
        }

        static /* synthetic */ PkgStatsAgg.Stats.CpuAgg lambda$processStats$3(Integer s) {
            return new PkgStatsAgg.Stats.CpuAgg();
        }

        static /* synthetic */ JobExecStat lambda$processStats$4(Integer s) {
            return new JobExecStat();
        }
    }

    static String procThermalStatusToString(int status) {
        return status <= 0 ? "NONE" : status <= 1 ? "LIGHT" : status <= 2 ? "MODERATE" : status <= 3 ? "SEVERE" : status <= 4 ? "CRITICAL" : status <= 5 ? "EMERGENCY" : "SHUTDOWN";
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class JobStatsAgg {
        ArrayMap<String, PkgStatsAgg> mPkgStatsAgg;

        private JobStatsAgg() {
            this.mPkgStatsAgg = new ArrayMap<>();
        }

        Bundle cutoff() {
            final Bundle bundle = new Bundle();
            this.mPkgStatsAgg.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$JobStatsAgg$$ExternalSyntheticLambda2
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    JobTracker.JobStatsAgg.lambda$cutoff$5(bundle, (String) obj, (JobTracker.PkgStatsAgg) obj2);
                }
            });
            this.mPkgStatsAgg.clear();
            return bundle;
        }

        static /* synthetic */ void lambda$cutoff$5(Bundle bundle, String pkgName, PkgStatsAgg pkgStatsAgg) {
            final Bundle pkgBundle = new Bundle();
            pkgStatsAgg.mThmAgg.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$JobStatsAgg$$ExternalSyntheticLambda3
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    JobTracker.JobStatsAgg.lambda$cutoff$4(pkgBundle, (Integer) obj, (JobTracker.PkgStatsAgg.Stats) obj2);
                }
            });
            bundle.putBundle(pkgName, pkgBundle);
        }

        static /* synthetic */ void lambda$cutoff$4(Bundle pkgBundle, Integer thermal, PkgStatsAgg.Stats thmStats) {
            final Bundle thmBundle = new Bundle();
            thmStats.mCpuAgg.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$JobStatsAgg$$ExternalSyntheticLambda0
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    JobTracker.JobStatsAgg.lambda$cutoff$0(thmBundle, (Integer) obj, (JobTracker.PkgStatsAgg.Stats.CpuAgg) obj2);
                }
            });
            thmStats.mJSvcAgg.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$JobStatsAgg$$ExternalSyntheticLambda1
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    JobTracker.JobStatsAgg.lambda$cutoff$3(thmBundle, (String) obj, (JobTracker.PkgStatsAgg.Stats.JSvcAgg) obj2);
                }
            });
            pkgBundle.putBundle(JobTracker.procThermalStatusToString(thermal.intValue()), thmBundle);
        }

        static /* synthetic */ void lambda$cutoff$0(Bundle thmBundle, Integer procState, PkgStatsAgg.Stats.CpuAgg cpuAgg) {
            long[] cpuStat = {cpuAgg.utilMax, cpuAgg.utilSum, cpuAgg.utilCount};
            thmBundle.putLongArray("PS_" + ActivityManager.procStateToString(procState.intValue()), cpuStat);
        }

        static /* synthetic */ void lambda$cutoff$3(Bundle thmBundle, String jsName, PkgStatsAgg.Stats.JSvcAgg jsAgg) {
            final Bundle jsBundle = new Bundle();
            jsAgg.mRJobAgg.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$JobStatsAgg$$ExternalSyntheticLambda4
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    JobTracker.JobStatsAgg.lambda$cutoff$1(jsBundle, (Integer) obj, (JobTracker.JobExecStat) obj2);
                }
            });
            jsAgg.mEJobAgg.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$JobStatsAgg$$ExternalSyntheticLambda5
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    JobTracker.JobStatsAgg.lambda$cutoff$2(jsBundle, (Integer) obj, (JobTracker.JobExecStat) obj2);
                }
            });
            thmBundle.putBundle("JS_" + jsName, jsBundle);
        }

        static /* synthetic */ void lambda$cutoff$1(Bundle jsBundle, Integer procState, JobExecStat jeStat) {
            long[] execStat = {jeStat.mExecTime, jeStat.mJobCount, jeStat.mAllowCount, jeStat.mForbidCount, jeStat.mFlag};
            jsBundle.putLongArray("RJ_" + ActivityManager.procStateToString(procState.intValue()), execStat);
        }

        static /* synthetic */ void lambda$cutoff$2(Bundle jsBundle, Integer procState, JobExecStat jeStat) {
            long[] execStat = {jeStat.mExecTime, jeStat.mJobCount, jeStat.mAllowCount, jeStat.mForbidCount, jeStat.mFlag};
            jsBundle.putLongArray("EJ_" + ActivityManager.procStateToString(procState.intValue()), execStat);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class PkgStatsAgg {
        ArrayMap<Integer, Stats> mThmAgg;

        private PkgStatsAgg() {
            this.mThmAgg = new ArrayMap<>();
        }

        static class Stats {
            ArrayMap<Integer, CpuAgg> mCpuAgg = new ArrayMap<>();
            ArrayMap<String, JSvcAgg> mJSvcAgg = new ArrayMap<>();

            Stats() {
            }

            static class JSvcAgg {
                ArrayMap<Integer, JobExecStat> mRJobAgg = new ArrayMap<>();
                ArrayMap<Integer, JobExecStat> mEJobAgg = new ArrayMap<>();

                JSvcAgg() {
                }
            }

            static class CpuAgg {
                long utilMax = 0;
                long utilSum = 0;
                long utilCount = 0;

                CpuAgg() {
                }

                void aggregate(long cpuUtil) {
                    this.utilMax = Long.max(this.utilMax, cpuUtil);
                    this.utilSum += cpuUtil;
                    this.utilCount++;
                }
            }
        }
    }

    private static class ThermalChangeStats {
        final ExecutionWindow mExecWindow;
        long mLastChangedTime = SystemClock.elapsedRealtime();
        boolean mHeatedByFgUid = true;

        ThermalChangeStats(ExecutionWindow executionWindow) {
            this.mExecWindow = executionWindow;
        }

        void onThermalStatusChangedLocked(int previous, int current, Consumer<Bundle> statsconsumer) {
            long thermalRiseTime;
            long thermalDropTime;
            synchronized (this) {
                long nowTime = SystemClock.elapsedRealtime();
                long preStatusDuration = nowTime - this.mLastChangedTime;
                if (previous < current) {
                    this.mHeatedByFgUid = this.mExecWindow.mFgCpuTimeUs / 2 > this.mExecWindow.mBgCpuTimeUs;
                    if (this.mHeatedByFgUid) {
                        return;
                    }
                    long thermalRiseTime2 = nowTime - this.mLastChangedTime;
                    thermalRiseTime = thermalRiseTime2;
                    thermalDropTime = 0;
                } else {
                    if (this.mHeatedByFgUid && this.mExecWindow.mFgCpuTimeUs < this.mExecWindow.mBgCpuTimeUs / 2) {
                        return;
                    }
                    long thermalDropTime2 = nowTime - this.mLastChangedTime;
                    thermalRiseTime = 0;
                    thermalDropTime = thermalDropTime2;
                }
                this.mLastChangedTime = nowTime;
                noteThermalStatusStats(previous, preStatusDuration, current, thermalRiseTime, thermalDropTime, statsconsumer);
            }
        }

        void noteThermalStatusStats(int previous, long previousDuration, int current, long thermalRiseTime, long thermalDropTime, Consumer<Bundle> statsconsumer) {
            Bundle bundle = new Bundle();
            bundle.putString("previous", JobTracker.procThermalStatusToString(previous));
            bundle.putLong("previousDuration", previousDuration);
            bundle.putString("current", JobTracker.procThermalStatusToString(current));
            bundle.putLong("thermalRiseTime", thermalRiseTime);
            bundle.putLong("thermalDropTime", thermalDropTime);
            statsconsumer.accept(bundle);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class WindowStats {
        static final int IDX_BG_CPU_DURATION_US = 6;
        static final int IDX_FG_CPU_DURATION_US = 5;
        static final int IDX_THERMAL_STATUS_UPDATE_TIME = 4;
        static final int IDX_WIN_END_ELAPSED_TIME = 1;
        static final int IDX_WIN_END_UP_TIME = 3;
        static final int IDX_WIN_START_ELAPSED_TIME = 0;
        static final int IDX_WIN_START_UP_TIME = 2;
        final ArrayMap<Integer, ArrayMap<Integer, UidJobStats>> mData;
        final ArrayMap<Integer, Long> mThermalStatusDuration;
        final long[] mTime;
        SparseLongArray mUidCpuDurationUs;

        private WindowStats() {
            this.mTime = new long[7];
            this.mData = new ArrayMap<>();
            this.mThermalStatusDuration = new ArrayMap<>();
            this.mUidCpuDurationUs = new SparseLongArray();
        }

        void winBegin() {
            Arrays.fill(this.mTime, 0L);
            this.mTime[0] = SystemClock.elapsedRealtime();
            this.mTime[2] = SystemClock.uptimeMillis();
            this.mTime[4] = this.mTime[0];
        }

        void updateJobStat(int thermalStatus, final long now, ArrayMap<Integer, UidJobStats> newCutoff) {
            final ArrayMap<Integer, UidJobStats> uidStats = this.mData.computeIfAbsent(Integer.valueOf(thermalStatus), new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStats$$ExternalSyntheticLambda0
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return JobTracker.WindowStats.lambda$updateJobStat$0((Integer) obj);
                }
            });
            newCutoff.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStats$$ExternalSyntheticLambda1
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    uidStats.compute((Integer) obj, new BiFunction() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStats$$ExternalSyntheticLambda3
                        @Override // java.util.function.BiFunction
                        public final Object apply(Object obj3, Object obj4) {
                            return JobTracker.WindowStats.lambda$updateJobStat$1(uidJobStats, (Integer) obj3, (JobTracker.UidJobStats) obj4);
                        }
                    });
                }
            });
            this.mThermalStatusDuration.compute(Integer.valueOf(thermalStatus), new BiFunction() { // from class: com.vivo.server.pem.usage.job.JobTracker$WindowStats$$ExternalSyntheticLambda2
                @Override // java.util.function.BiFunction
                public final Object apply(Object obj, Object obj2) {
                    return this.f$0.lambda$updateJobStat$3(now, (Integer) obj, (Long) obj2);
                }
            });
            this.mTime[4] = now;
        }

        static /* synthetic */ ArrayMap lambda$updateJobStat$0(Integer s) {
            return new ArrayMap();
        }

        static /* synthetic */ UidJobStats lambda$updateJobStat$1(UidJobStats stat, Integer k, UidJobStats v) {
            return v == null ? stat : v.merge(stat);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ Long lambda$updateJobStat$3(long now, Integer k, Long v) {
            return Long.valueOf(((v == null ? 0L : v.longValue()) + now) - this.mTime[4]);
        }

        void updateCpuTime(long fgCpuDurationUs, long bgCpuDurationUs, SparseLongArray uidCpuDurationUs) {
            this.mTime[5] = fgCpuDurationUs;
            this.mTime[6] = bgCpuDurationUs;
            this.mUidCpuDurationUs = uidCpuDurationUs.clone();
        }

        void winEnd() {
            this.mTime[1] = SystemClock.elapsedRealtime();
            this.mTime[3] = SystemClock.uptimeMillis();
        }

        boolean empty() {
            return this.mData.isEmpty();
        }
    }

    private static class ExecutionWindow {
        final JtHandler mHandler;
        final JobStatsAgg mJobStatsAgg;
        int mThermalStatus;
        final UidCpuReader mUidCpuReader;
        WindowStats mWinStats = new WindowStats();
        SparseBooleanArray mWasFgUid = new SparseBooleanArray();
        SparseBooleanArray mIsFgUid = new SparseBooleanArray();
        SparseLongArray mUidCpuTimeUs = new SparseLongArray();
        long mFgCpuTimeUs = 0;
        long mBgCpuTimeUs = 0;
        final ArrayMap<Integer, UidJobStats> mUidJobStats = new ArrayMap<>();

        ExecutionWindow(JtHandler handler, UidCpuReader uidCpuReader, JobStatsAgg jobStatsAgg) {
            this.mHandler = handler;
            this.mUidCpuReader = uidCpuReader;
            this.mJobStatsAgg = jobStatsAgg;
            init();
        }

        void init() {
            this.mThermalStatus = 0;
            this.mUidCpuReader.readDeltaUs(this.mUidCpuTimeUs);
            this.mWinStats.winBegin();
        }

        void onWindowTimeExpiredLocked() {
            long now = SystemClock.elapsedRealtime();
            ArrayMap<Integer, UidJobStats> newCutoff = cutoffStatLocked(now);
            this.mWinStats.updateJobStat(this.mThermalStatus, now, newCutoff);
            updateWindowCpuTime(this.mWinStats);
            this.mWasFgUid.clear();
            this.mWinStats.winEnd();
            WindowStats cutoffStat = this.mWinStats;
            this.mWinStats = new WindowStats();
            this.mWinStats.winBegin();
            if (cutoffStat.empty()) {
                VSlog.d(JobTracker.TAG, "empty window statistics");
            } else {
                this.mHandler.post(new WindowStatsProcessor(cutoffStat, this.mJobStatsAgg));
            }
        }

        void updateWindowCpuTime(WindowStats winStats) {
            this.mUidCpuTimeUs.clear();
            this.mUidCpuReader.readDeltaUs(this.mUidCpuTimeUs);
            this.mBgCpuTimeUs = 0L;
            this.mFgCpuTimeUs = 0L;
            for (int i = 0; i < this.mUidCpuTimeUs.size(); i++) {
                int uid = this.mUidCpuTimeUs.keyAt(i);
                long cpuTime = this.mUidCpuTimeUs.valueAt(i);
                if (this.mWasFgUid.get(uid) || this.mIsFgUid.get(uid)) {
                    this.mFgCpuTimeUs += cpuTime;
                } else {
                    this.mBgCpuTimeUs += cpuTime;
                }
            }
            winStats.updateCpuTime(this.mFgCpuTimeUs, this.mBgCpuTimeUs, this.mUidCpuTimeUs);
        }

        void onThermalStatusChangedLocked(int previous, int current) {
            long now = SystemClock.elapsedRealtime();
            this.mThermalStatus = current;
            ArrayMap<Integer, UidJobStats> newCutoff = cutoffStatLocked(now);
            this.mWinStats.updateJobStat(previous, now, newCutoff);
        }

        void onUidProcStateChanged(int uid, int effProcState) {
            if (effProcState <= 4) {
                this.mWasFgUid.put(uid, true);
                this.mIsFgUid.put(uid, true);
            } else {
                this.mIsFgUid.delete(uid);
            }
        }

        ArrayMap<Integer, UidJobStats> cutoffStatLocked(long now) {
            ArrayMap<Integer, UidJobStats> cutoffUidStats = new ArrayMap<>();
            Iterator<Map.Entry<Integer, UidJobStats>> iterator = this.mUidJobStats.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<Integer, UidJobStats> entry = iterator.next();
                Integer uid = entry.getKey();
                UidJobStats uidJobStats = entry.getValue();
                UidJobStats cutoffUidStat = uidJobStats.cutoffStatLocked(now);
                cutoffUidStats.put(uid, cutoffUidStat);
                if (!uidJobStats.isActive()) {
                    iterator.remove();
                }
            }
            return cutoffUidStats;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class UidJobStats {
        UidStat mUidStat = new UidStat();
        ArrayMap<String, PkgStat> mPkgStats = new ArrayMap<>();

        UidJobStats(int initProcState) {
            this.mUidStat.mEffectProcState = initProcState;
        }

        UidJobStats() {
        }

        UidJobStats merge(UidJobStats stat) {
            stat.mPkgStats.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$UidJobStats$$ExternalSyntheticLambda0
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    this.f$0.lambda$merge$0((String) obj, (JobTracker.PkgStat) obj2);
                }
            });
            return this;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$merge$0(String pkgName, PkgStat pkgStat) {
            PkgStat my = this.mPkgStats.get(pkgName);
            if (my == null) {
                this.mPkgStats.put(pkgName, pkgStat);
            } else {
                my.merge(pkgStat);
            }
        }

        boolean isActive() {
            return !this.mPkgStats.isEmpty();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ PkgStat lambda$startTrackingJobLocked$1(String n) {
            return new PkgStat(this.mUidStat);
        }

        void startTrackingJobLocked(JobStatus jobStatus, String pkgName) {
            PkgStat pkgStat = this.mPkgStats.computeIfAbsent(pkgName, new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$UidJobStats$$ExternalSyntheticLambda1
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return this.f$0.lambda$startTrackingJobLocked$1((String) obj);
                }
            });
            pkgStat.startTrackingJobLocked(jobStatus);
        }

        void stopTrackingJobLocked(JobStatus jobStatus, String pkgName) {
            PkgStat pkgStat = this.mPkgStats.get(pkgName);
            if (pkgStat == null) {
                return;
            }
            pkgStat.stopTrackingJobLocked(jobStatus);
        }

        void onCheckJobRestrictionLocked(JobStatus jobStatus, String pkgName, boolean isRestricted) {
            PkgStat pkgStat = this.mPkgStats.get(pkgName);
            if (pkgStat == null) {
                return;
            }
            pkgStat.onCheckJobRestrictionLocked(jobStatus, isRestricted);
        }

        void onUidProcStateChangedLocked(int newEffProcState) {
            if (this.mUidStat.mEffectProcState == newEffProcState) {
                return;
            }
            final int preProcState = this.mUidStat.mEffectProcState;
            this.mUidStat.mEffectProcState = newEffProcState;
            this.mPkgStats.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$UidJobStats$$ExternalSyntheticLambda2
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    ((JobTracker.PkgStat) obj2).onUidProcStateChangedLocked(preProcState);
                }
            });
        }

        UidJobStats cutoffStatLocked(long now) {
            UidJobStats cutoffStat = new UidJobStats();
            Iterator<Map.Entry<String, PkgStat>> iterator = this.mPkgStats.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, PkgStat> entry = iterator.next();
                String pkgName = entry.getKey();
                PkgStat pkgStat = entry.getValue();
                PkgStat cutoffPkgStat = pkgStat.cutoffPastStatLocked(now);
                cutoffStat.mPkgStats.put(pkgName, cutoffPkgStat);
                if (!pkgStat.isActive()) {
                    iterator.remove();
                }
            }
            return cutoffStat;
        }
    }

    private static final class UidStat {
        int mEffectProcState;

        private UidStat() {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class JobExecStat {
        long mAllowCount;
        long mExecTime;
        long mFlag;
        long mForbidCount;
        long mJobCount;

        private JobExecStat() {
            this.mExecTime = 0L;
            this.mJobCount = 0L;
            this.mAllowCount = 0L;
            this.mForbidCount = 0L;
            this.mFlag = 0L;
        }

        void merge(JobExecStat stat) {
            this.mExecTime += stat.mExecTime;
            this.mJobCount += stat.mJobCount;
            this.mAllowCount += stat.mAllowCount;
            this.mForbidCount += stat.mForbidCount;
            this.mFlag |= stat.mFlag;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class JobSvcStat {
        static final int FLAG_BIT_PRIORITY_DEFAULT = 4;
        static final int FLAG_BIT_PRIORITY_HIGH = 8;
        static final int FLAG_BIT_PRIORITY_LOW = 2;
        static final int FLAG_BIT_PRIORITY_MIN = 1;
        static final int FLAG_BIT_TOP_STARTED = 32;
        static final int FLAG_BIT_USER_INITIATED = 16;
        static final int TYPE_EXPEDITED_JOB = 1;
        static final int TYPE_REGULAR_JOB = 0;
        final UidStat mUidStat;
        final ArrayMap<Integer, JobExecStat>[] mJobExecStats = {new ArrayMap<>(), new ArrayMap<>()};
        final ArraySet<JobStatus>[] mRunningJobs = {new ArraySet<>(), new ArraySet<>()};
        final long[] mBeginTime = {0, 0};
        final long[] mFlag = {0, 0};

        JobSvcStat(UidStat uidStat) {
            this.mUidStat = uidStat;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void merge(JobSvcStat stat) {
            merge(stat, 1);
            merge(stat, 0);
        }

        private void merge(JobSvcStat stat, final int jobType) {
            stat.mJobExecStats[jobType].forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$JobSvcStat$$ExternalSyntheticLambda0
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    this.f$0.lambda$merge$0(jobType, (Integer) obj, (JobTracker.JobExecStat) obj2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$merge$0(int jobType, Integer procState, JobExecStat exeStat) {
            JobExecStat my = this.mJobExecStats[jobType].get(procState);
            if (my == null) {
                this.mJobExecStats[jobType].put(procState, exeStat);
            } else {
                my.merge(exeStat);
            }
        }

        private int getJobType(JobStatus jobStatus) {
            return jobStatus.isRequestedExpeditedJob() ? 1 : 0;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onJobStart(JobStatus job) {
            int type = getJobType(job);
            this.mRunningJobs[type].add(job);
            updateFlag(job);
            if (this.mRunningJobs[type].size() == 1) {
                this.mBeginTime[type] = SystemClock.elapsedRealtime();
            }
            JobExecStat exeStat = this.mJobExecStats[type].computeIfAbsent(Integer.valueOf(this.mUidStat.mEffectProcState), new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$JobSvcStat$$ExternalSyntheticLambda1
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return JobTracker.JobSvcStat.lambda$onJobStart$1((Integer) obj);
                }
            });
            exeStat.mFlag |= this.mFlag[type];
            exeStat.mJobCount++;
        }

        static /* synthetic */ JobExecStat lambda$onJobStart$1(Integer s) {
            return new JobExecStat();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onJobStop(JobStatus job) {
            int type = getJobType(job);
            this.mRunningJobs[type].remove(job);
            this.mFlag[type] = 0;
            Iterator<JobStatus> it = this.mRunningJobs[type].iterator();
            while (it.hasNext()) {
                JobStatus js = it.next();
                updateFlag(js);
            }
            if (this.mRunningJobs[type].isEmpty()) {
                JobExecStat exeStat = this.mJobExecStats[type].get(Integer.valueOf(this.mUidStat.mEffectProcState));
                if (exeStat != null) {
                    exeStat.mExecTime += SystemClock.elapsedRealtime() - this.mBeginTime[type];
                }
                this.mBeginTime[type] = 0;
            }
        }

        private void onUidProcStateChanged(int lastState, long now, int jobType) {
            if (!hasRunningJob(jobType)) {
                return;
            }
            JobExecStat curExeStat = this.mJobExecStats[jobType].computeIfAbsent(Integer.valueOf(this.mUidStat.mEffectProcState), new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$JobSvcStat$$ExternalSyntheticLambda2
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return JobTracker.JobSvcStat.lambda$onUidProcStateChanged$2((Integer) obj);
                }
            });
            curExeStat.mFlag |= this.mFlag[jobType];
            JobExecStat lastExeStat = this.mJobExecStats[jobType].get(Integer.valueOf(lastState));
            if (lastExeStat != null) {
                lastExeStat.mExecTime += now - this.mBeginTime[jobType];
                this.mBeginTime[jobType] = now;
            }
        }

        static /* synthetic */ JobExecStat lambda$onUidProcStateChanged$2(Integer s) {
            return new JobExecStat();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onUidProcStateChanged(int lastState, long now) {
            onUidProcStateChanged(lastState, now, 1);
            onUidProcStateChanged(lastState, now, 0);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onCheckJobRestriction(JobStatus job, boolean isRestricted) {
            int type = getJobType(job);
            JobExecStat exeStat = this.mJobExecStats[type].get(Integer.valueOf(this.mUidStat.mEffectProcState));
            if (exeStat == null) {
                return;
            }
            if (isRestricted) {
                exeStat.mForbidCount++;
            } else {
                exeStat.mAllowCount++;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public JobSvcStat cutPastStat(long now) {
            JobSvcStat cutoff = new JobSvcStat(this.mUidStat);
            cutPastStat(now, 0, cutoff);
            cutPastStat(now, 1, cutoff);
            return cutoff;
        }

        private void cutPastStat(long now, int jobType, JobSvcStat cutoff) {
            cutoff.mJobExecStats[jobType].putAll((ArrayMap<? extends Integer, ? extends JobExecStat>) this.mJobExecStats[jobType]);
            this.mJobExecStats[jobType].clear();
            if (hasRunningJob(jobType)) {
                JobExecStat exeStat = cutoff.mJobExecStats[jobType].get(Integer.valueOf(this.mUidStat.mEffectProcState));
                if (exeStat != null) {
                    exeStat.mExecTime += now - this.mBeginTime[jobType];
                }
                JobExecStat newExeStat = new JobExecStat();
                newExeStat.mFlag = this.mFlag[jobType];
                this.mJobExecStats[jobType].put(Integer.valueOf(this.mUidStat.mEffectProcState), newExeStat);
                this.mBeginTime[jobType] = now;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean hasRunningJob() {
            return (this.mRunningJobs[0].isEmpty() && this.mRunningJobs[1].isEmpty()) ? false : true;
        }

        private boolean hasRunningJob(int jobType) {
            return !this.mRunningJobs[jobType].isEmpty();
        }

        private void updateFlag(JobStatus job) {
            int type = getJobType(job);
            int priority = job.getJob().getPriority();
            switch (priority) {
                case 100:
                    long[] jArr = this.mFlag;
                    jArr[type] = jArr[type] | 1;
                    break;
                case 200:
                    long[] jArr2 = this.mFlag;
                    jArr2[type] = jArr2[type] | 2;
                    break;
                case 300:
                    long[] jArr3 = this.mFlag;
                    jArr3[type] = jArr3[type] | 4;
                    break;
                case 400:
                    long[] jArr4 = this.mFlag;
                    jArr4[type] = jArr4[type] | 8;
                    break;
            }
            if (job.startedAsUserInitiatedJob) {
                long[] jArr5 = this.mFlag;
                jArr5[type] = jArr5[type] | 16;
            }
            JobTracker.sRWLock.readLock().lock();
            try {
                if (JobTracker.mTopStartedJobs.contains(job)) {
                    long[] jArr6 = this.mFlag;
                    jArr6[type] = jArr6[type] | 32;
                }
            } finally {
                JobTracker.sRWLock.readLock().unlock();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class PkgStat {
        final ArrayMap<String, JobSvcStat> mJobSvcs = new ArrayMap<>();
        final UidStat mUidStat;

        PkgStat(UidStat uidStat) {
            this.mUidStat = uidStat;
        }

        boolean isActive() {
            return !this.mJobSvcs.isEmpty();
        }

        void merge(PkgStat stat) {
            stat.mJobSvcs.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$PkgStat$$ExternalSyntheticLambda2
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    this.f$0.lambda$merge$0((String) obj, (JobTracker.JobSvcStat) obj2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$merge$0(String jsName, JobSvcStat jsSvcStat) {
            JobSvcStat l = this.mJobSvcs.get(jsName);
            if (l == null) {
                this.mJobSvcs.put(jsName, jsSvcStat);
            } else {
                l.merge(jsSvcStat);
            }
        }

        private JobSvcStat getJobSvcStat(JobStatus jobStatus, boolean autoCreate) {
            if (autoCreate) {
                return this.mJobSvcs.computeIfAbsent(jobStatus.getBatteryName(), new Function() { // from class: com.vivo.server.pem.usage.job.JobTracker$PkgStat$$ExternalSyntheticLambda0
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return this.f$0.lambda$getJobSvcStat$1((String) obj);
                    }
                });
            }
            return this.mJobSvcs.get(jobStatus.getBatteryName());
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ JobSvcStat lambda$getJobSvcStat$1(String n) {
            return new JobSvcStat(this.mUidStat);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void startTrackingJobLocked(JobStatus jobStatus) {
            JobSvcStat jsSvcStat = getJobSvcStat(jobStatus, true);
            if (jsSvcStat == null) {
                return;
            }
            jsSvcStat.onJobStart(jobStatus);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void stopTrackingJobLocked(JobStatus jobStatus) {
            JobSvcStat jsSvcStat = getJobSvcStat(jobStatus, false);
            if (jsSvcStat == null) {
                return;
            }
            jsSvcStat.onJobStop(jobStatus);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onCheckJobRestrictionLocked(JobStatus jobStatus, boolean isRestricted) {
            JobSvcStat jsvcStat = getJobSvcStat(jobStatus, false);
            if (jsvcStat == null) {
                return;
            }
            jsvcStat.onCheckJobRestriction(jobStatus, isRestricted);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void onUidProcStateChangedLocked(final int lastEffState) {
            this.mJobSvcs.forEach(new BiConsumer() { // from class: com.vivo.server.pem.usage.job.JobTracker$PkgStat$$ExternalSyntheticLambda1
                @Override // java.util.function.BiConsumer
                public final void accept(Object obj, Object obj2) {
                    ((JobTracker.JobSvcStat) obj2).onUidProcStateChanged(lastEffState, SystemClock.elapsedRealtime());
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public PkgStat cutoffPastStatLocked(long now) {
            PkgStat cutoffPkgStat = new PkgStat(this.mUidStat);
            Iterator<Map.Entry<String, JobSvcStat>> iterator = this.mJobSvcs.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, JobSvcStat> entry = iterator.next();
                String jobSvcName = entry.getKey();
                JobSvcStat jsvcStat = entry.getValue();
                if (!jsvcStat.hasRunningJob()) {
                    iterator.remove();
                }
                JobSvcStat cutoffSvcStat = jsvcStat.cutPastStat(now);
                cutoffPkgStat.mJobSvcs.put(jobSvcName, cutoffSvcStat);
            }
            return cutoffPkgStat;
        }
    }
}
