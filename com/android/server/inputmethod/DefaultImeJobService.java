package com.android.server.inputmethod;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.view.inputmethod.InputMethodInfo;
import com.android.server.wm.VCD_FF_1;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import java.util.UUID;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DefaultImeJobService extends JobService {
    private static final long ONE_DAY_MILLIS = 86400000;
    private static final int REPORT_IME_DATA_JOB_ID = 777777;
    private static InputMethodManagerService mImms;

    @Override // android.app.job.JobService
    public boolean onStartJob(JobParameters params) {
        collectDefaultImeData();
        mImms.mWindowManagerInternal.reportRotationInfo();
        return false;
    }

    private void collectDefaultImeData() {
        int N;
        InputMethodInfo defaultImeInfo = null;
        StringBuilder download_input = new StringBuilder();
        synchronized (ImfLock.class) {
            String defaultImiId = mImms.InputMethodSettingsRepository.get(mImms.mCurrentUserId).getSelectedInputMethod();
            N = mImms.InputMethodSettingsRepository.get(mImms.mCurrentUserId).getMethodList().size();
            if (defaultImiId != null) {
                for (int i = 0; i < N; i++) {
                    InputMethodInfo imi = (InputMethodInfo) mImms.InputMethodSettingsRepository.get(mImms.mCurrentUserId).getMethodList().get(i);
                    String imiId = imi.getId();
                    if (imiId.equals(defaultImiId)) {
                        defaultImeInfo = imi;
                    }
                    if (i != N - 1) {
                        download_input.append(imi.getPackageName()).append("|");
                    } else {
                        download_input.append(imi.getPackageName());
                    }
                }
            }
        }
        if (defaultImeInfo != null) {
            String packageName = defaultImeInfo.getPackageName();
            PackageInfo packageInfo = mImms.mPackageManagerInternal.getPackageInfo(packageName, 0L, 1000, mImms.mCurrentUserId);
            String versionName = packageInfo == null ? "" : packageInfo.versionName;
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put("def_input", packageName);
            params.put("download_input", download_input.toString());
            params.put("download_input_cnt", String.valueOf(N));
            params.put("def_input_version", versionName + "");
            EventTransfer.getInstance().singleEvent("F296", "F296|10003", System.currentTimeMillis(), 0L, params);
        }
    }

    @Override // android.app.job.JobService
    public boolean onStopJob(JobParameters params) {
        return false;
    }

    public static void scheduleJob(InputMethodManagerService imms, Context context) {
        mImms = imms;
        JobScheduler jobScheduler = (JobScheduler) context.getSystemService("jobscheduler");
        if (jobScheduler == null) {
            return;
        }
        JobInfo pendingJob = jobScheduler.getPendingJob(REPORT_IME_DATA_JOB_ID);
        if (pendingJob != null) {
            return;
        }
        ComponentName componentName = new ComponentName(context, (Class<?>) DefaultImeJobService.class);
        jobScheduler.schedule(new JobInfo.Builder(REPORT_IME_DATA_JOB_ID, componentName).setPeriodic(86400000L).setRequiredNetworkType(1).build());
    }

    public static void reportImeNavigationClickInfo(int button_name, int click_way, int screen_type) {
        HashMap<String, String> params = new HashMap<>();
        params.put(VCD_FF_1.KEY_BUTTON_NAME, String.valueOf(button_name));
        params.put("click_way", String.valueOf(click_way));
        params.put(VCD_FF_1.KEY_SCREEN_TYPE, String.valueOf(screen_type));
        VSlog.d("InputMethodReport", "reportImeNavigationClickInfo button_name=" + button_name + " , click_way =" + click_way + " , screen_type =" + screen_type);
        EventTransfer.getInstance().singleEvent("A274", "A274|10326", System.currentTimeMillis(), 0L, params);
    }

    public static void reportSelectInputMethodDialogInfo(int popSource, int turnUpWay, boolean fromNavi) {
        HashMap<String, String> params = new HashMap<>();
        params.put("uuid", UUID.randomUUID().toString());
        params.put("pop_source", String.valueOf(popSource));
        params.put("turnn_up_way", String.valueOf(turnUpWay));
        VSlog.d("InputMethodReport", "reportSelectInputMethodDialogInfo pop_source=" + popSource + " , turnn_up_way =" + turnUpWay + " , fromNavi =" + fromNavi);
        if (fromNavi) {
            EventTransfer.getInstance().singleEvent("A274", "A274|10326", System.currentTimeMillis(), 0L, params);
        } else {
            EventTransfer.getInstance().singleEvent("F296", "F296|10006", System.currentTimeMillis(), 0L, params);
        }
    }

    public static void reprotSelectInputMethodItemInfo(int popSource, String originInput, String selectInput, int selectWay) {
        HashMap<String, String> params = new HashMap<>();
        if (mImms == null) {
            return;
        }
        int N = mImms.InputMethodSettingsRepository.get(mImms.mCurrentUserId).getMethodList().size();
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < N; i++) {
            InputMethodInfo imi = (InputMethodInfo) mImms.InputMethodSettingsRepository.get(mImms.mCurrentUserId).getMethodList().get(i);
            if (imi != null) {
                builder.append(imi.getPackageName()).append(";");
            }
        }
        params.put("uuid", UUID.randomUUID().toString());
        params.put("pop_source", String.valueOf(popSource));
        params.put("origin_input", originInput);
        params.put("select_input", selectInput);
        params.put("select_way", String.valueOf(selectWay));
        VSlog.d("InputMethodReport", "reprotSelectInputMethodItemInfo pop_source=" + popSource + " , origin_input =" + originInput + " select_input =" + selectInput + " select_way =" + selectWay + " , N =" + N + " methods =" + builder.toString());
        EventTransfer.getInstance().singleEvent("F296", "F296|10007", System.currentTimeMillis(), 0L, params);
    }
}
