package com.android.server.am;

import android.content.pm.ApplicationInfo;
import android.text.TextUtils;
import android.util.FtFeature;
import com.android.internal.os.TransferPipe;
import com.android.server.Watchdog;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoProcessErrorStateRecordImpl implements IVivoProcessErrorStateRecord {
    private final List<String> anrTraceDisallowedList;
    private final ActivityManagerService mAms;
    private final ProcessRecord mApp;
    private final boolean mIsSupportEpm = FtFeature.isFeatureSupport("vivo.opt.exceptionpolicymanager");

    public VivoProcessErrorStateRecordImpl(ProcessRecord app) {
        this.mAms = app.mService;
        this.mApp = app;
        this.anrTraceDisallowedList = this.mAms.getAnrDumpTraceDisallowedProcesses();
    }

    public boolean onLruProcessesForDump(String processName, boolean isPhoneANR, ArrayList<Integer> firstPids, int myPid) {
        if (!TextUtils.isEmpty(processName) && this.anrTraceDisallowedList != null && this.anrTraceDisallowedList.contains(processName)) {
            if (ActivityManagerDebugConfig.DEBUG_ANR) {
                VSlog.i(ProcessFreezeManager.TAG, "skip proc which cost a long time: " + processName);
            }
            return true;
        }
        if (isPhoneANR && "com.qualcomm.qcrilmsgtunnel".equals(processName)) {
            firstPids.add(Integer.valueOf(myPid));
            return true;
        }
        return false;
    }

    public void reportAnrEvent(final String annotation, final boolean interestingForBackgroundTraces, ApplicationInfo aInfo, String activityShortComponentName) {
        if (this.mIsSupportEpm) {
            this.mAms.mHandler.post(new Runnable() { // from class: com.android.server.am.VivoProcessErrorStateRecordImpl$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$reportAnrEvent$0(annotation, interestingForBackgroundTraces);
                }
            });
        }
        this.mAms.mHandler.post(new Runnable() { // from class: com.android.server.am.VivoProcessErrorStateRecordImpl$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$reportAnrEvent$1();
            }
        });
        if (this.mApp.getVivoProcessRecord() != null && aInfo != null && aInfo.packageName != null && aInfo.processName != null) {
            this.mApp.getVivoProcessRecord().onProcAnr(aInfo.packageName, aInfo.processName, activityShortComponentName, annotation);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reportAnrEvent$0(String annotation, boolean interestingForBackgroundTraces) {
        this.mAms.reportAnrEvent(annotation, this.mApp.info, interestingForBackgroundTraces);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reportAnrEvent$1() {
        try {
            this.mAms.reportExceptionInfo(this.mApp, 1);
        } catch (Exception e) {
            VSlog.w(ProcessFreezeManager.TAG, "Failed to reportExceptionInfo " + this.mApp.processName, e);
        }
    }

    public String[] moreNativeProcsForNotSystemApp(String[] nativeProcs, boolean notSystemApp) {
        String[] anrTraceNativeList = this.mAms.getAnrDumpTraceNativeProcesses();
        if (notSystemApp && anrTraceNativeList != null && anrTraceNativeList.length != 0) {
            int length = anrTraceNativeList.length;
            if (Arrays.stream(anrTraceNativeList).anyMatch(new Predicate() { // from class: com.android.server.am.VivoProcessErrorStateRecordImpl$$ExternalSyntheticLambda3
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return this.f$0.lambda$moreNativeProcsForNotSystemApp$2((String) obj);
                }
            })) {
                length++;
            }
            String[] res = (String[]) Arrays.copyOf(anrTraceNativeList, length);
            res[length - 1] = this.mApp.processName;
            return res;
        }
        return nativeProcs;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$moreNativeProcsForNotSystemApp$2(String pre) {
        return TextUtils.equals(pre, this.mApp.processName);
    }

    public Function<String, Void> appendingLogOfANRManager() {
        try {
            final TransferPipe tp = new TransferPipe();
            this.mAms.appendLogOfANRManager(this.mApp, tp);
            return new Function() { // from class: com.android.server.am.VivoProcessErrorStateRecordImpl$$ExternalSyntheticLambda0
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return VivoProcessErrorStateRecordImpl.lambda$appendingLogOfANRManager$3(tp, (String) obj);
                }
            };
        } catch (IOException e) {
            VSlog.e(ProcessFreezeManager.TAG, "failed to create tp", e);
            return null;
        }
    }

    static /* synthetic */ Void lambda$appendingLogOfANRManager$3(TransferPipe tp, String filePath) {
        try {
            try {
                FileOutputStream fileOutputStream = new FileOutputStream(filePath, true);
                try {
                    tp.go(fileOutputStream.getFD());
                    fileOutputStream.close();
                    if (tp != null) {
                        tp.close();
                        return null;
                    }
                    return null;
                } finally {
                }
            } catch (IOException e) {
                VSlog.w(ProcessFreezeManager.TAG, "Exception writing ANRManager message to ANR dump file:", e);
                return null;
            }
        } finally {
        }
    }

    public void appendFirstPidsInSilentAnr(boolean shouldAppend, ArrayList<Integer> firstPids) {
        if (shouldAppend && ActivityManagerService.MY_PID != this.mApp.getPid()) {
            firstPids.add(Integer.valueOf(ActivityManagerService.MY_PID));
        }
    }

    public String[] getDebugNativeProcesses(boolean isBbkLogOn) {
        String[] anrTraceNativeList = this.mAms.getAnrDumpTraceNativeProcesses();
        if (isBbkLogOn || anrTraceNativeList == null || anrTraceNativeList.length == 0) {
            return Watchdog.NATIVE_STACKS_OF_INTEREST;
        }
        return anrTraceNativeList;
    }
}
