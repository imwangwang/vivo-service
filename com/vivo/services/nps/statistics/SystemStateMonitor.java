package com.vivo.services.nps.statistics;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.icu.text.DateFormat;
import android.icu.text.DisplayContext;
import android.os.Debug;
import android.os.Process;
import android.os.ServiceManager;
import android.text.TextUtils;
import com.android.internal.os.BackgroundThread;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.vivo.services.daemon.VivoDmServiceProxy;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SystemStateMonitor {
    private static final String ACTION_WAKEUP_SYSTEMMONITOR = "vivo.intent.action.wakeup_systemmonitor";
    private static final String TAG = "SystemStateMonitor";
    private AlarmManager mAlarmManager;
    private Context mContext;
    private DateFormat mDateFormat;
    private String mDatePattern;
    private String mLastText;
    private final Date mCurrentTime = new Date();
    private final String[] mZygoteProcess = {"zygote"};
    private final String[] mZygote64Process = {"zygote64"};
    private int[] mZygotePids = Process.getPidsForCommands(this.mZygoteProcess);
    private int[] mZygote64Pids = Process.getPidsForCommands(this.mZygote64Process);

    public SystemStateMonitor(Context context) {
        this.mContext = context;
        this.mAlarmManager = (AlarmManager) context.getSystemService("alarm");
    }

    public void start() {
        registerDateChangeBroadcast(this.mContext);
        registerWakuSystemMonitorReceiver();
    }

    private void registerWakuSystemMonitorReceiver() {
        try {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction(ACTION_WAKEUP_SYSTEMMONITOR);
            BroadcastReceiver mIntentReceiver = new BroadcastReceiver() { // from class: com.vivo.services.nps.statistics.SystemStateMonitor.1
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    String action = intent.getAction();
                    if (SystemStateMonitor.ACTION_WAKEUP_SYSTEMMONITOR.equals(action)) {
                        VSlog.d(SystemStateMonitor.TAG, "NPS_STABILITY: registerWakuSystemMonitorReceiver:" + action);
                        SystemStateMonitor.this.collectMemoryInfo();
                        SystemStateMonitor.this.collectCpuInfo();
                    }
                }
            };
            this.mContext.registerReceiver(mIntentReceiver, intentFilter, null, BackgroundThread.getHandler(), 4);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void registerDateChangeBroadcast(Context context) {
        VSlog.d(TAG, "NPS_STABILITY: registerDateChangeBroadcast");
        BroadcastReceiver mIntentReceiver = new BroadcastReceiver() { // from class: com.vivo.services.nps.statistics.SystemStateMonitor.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                if ("android.intent.action.DATE_CHANGED".equals(action)) {
                    VSlog.d(SystemStateMonitor.TAG, "NPS_STABILITY: ACTION_DATE_CHANGED:" + action);
                    SystemStateMonitor.this.updateClockLocked();
                }
            }
        };
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.DATE_CHANGED");
        context.registerReceiver(mIntentReceiver, filter, null, BackgroundThread.getHandler(), 2);
    }

    protected void updateClockLocked() {
        String text = getFormattedDateLocked();
        VSlog.d(TAG, "NPS_STABILITY: updateClockLocked text:" + text);
        if (!text.equals(this.mLastText)) {
            this.mLastText = text;
            notifyChange();
        }
    }

    protected String getFormattedDateLocked() {
        if (this.mDateFormat == null) {
            Locale l = Locale.getDefault();
            DateFormat format = DateFormat.getInstanceForSkeleton("EEEMMMd", l);
            format.setContext(DisplayContext.CAPITALIZATION_FOR_STANDALONE);
            this.mDateFormat = format;
        }
        this.mCurrentTime.setTime(System.currentTimeMillis());
        return this.mDateFormat.format(this.mCurrentTime);
    }

    protected void notifyChange() {
        SimpleDateFormat format0 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String time = format0.format(Long.valueOf(System.currentTimeMillis()));
        VSlog.d(TAG, "NPS_STABILITY: notifyChange time:" + time);
        long randomSleepTime = ThreadLocalRandom.current().nextLong(1L, 86400L);
        VSlog.d(TAG, "NPS_STABILITY: notifyChange: randomSleepTime=" + randomSleepTime);
        Intent intent = new Intent(ACTION_WAKEUP_SYSTEMMONITOR);
        PendingIntent WakeupIntent = PendingIntent.getBroadcast(this.mContext, 0, intent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        this.mAlarmManager.setAndAllowWhileIdle(1, System.currentTimeMillis() + (1000 * randomSleepTime), WakeupIntent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void collectMemoryInfo() {
        try {
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy != null) {
                SystemMemInfo systemMemMonitor = new SystemMemInfo();
                long pss = Debug.getPss(Process.myPid(), null, null);
                systemMemMonitor.mSystemMem = Long.toString(pss);
                if (this.mZygotePids != null && this.mZygotePids.length > 0) {
                    long pss_zygote = Debug.getPss(this.mZygotePids[0], null, null);
                    systemMemMonitor.mZygoteMem = Long.toString(pss_zygote);
                }
                if (this.mZygote64Pids != null && this.mZygote64Pids.length > 0) {
                    for (int i = 0; i < this.mZygote64Pids.length; i++) {
                        long pss_zygote64 = Debug.getPss(this.mZygote64Pids[i], null, null);
                        VSlog.d(TAG, "NPS_STABILITY: zygote64MemInfo:[" + i + "]:" + pss_zygote64);
                        systemMemMonitor.setZygote64Mem(Long.toString(pss_zygote64), i);
                    }
                }
                VSlog.d(TAG, "NPS_STABILITY: systemMemMonitor:" + systemMemMonitor);
                systemMemMonitor.report();
            }
        } catch (Exception e) {
            VSlog.d(TAG, "NPS_STABILITY: collectMemoryInfo:" + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void collectCpuInfo() {
        try {
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy != null) {
                SystemCPUInfo systemCPUMonitor = new SystemCPUInfo();
                String totalCPU = vivoDmSrvProxy.runShellWithResult("YEMngsDtwALSRGMd/BuKVxm3MEtry4nT/tndAZPRC98OMIEiW+GaCqKAJ9omVBYwnbrMaxc3w8xouBSakYvGn7XXSjWVr67Og56o13dfM7N3T54oBzelwb5c2p0rAs4CHipNJ7YxgV8Rr9j6p2wv6dQQI4PibVLco0kHmHZkkiTjyalSEysxvvgklQnJaossBLtK1GCr2eF7sAdRxPfISfWqjaHeC05YDujen6VftQcnXxQ/fm3IjoywSADqZFzW3LN8gTjJgqBrJexg4oAInRH5sVfVR9v32HzKCdJ5/D8jfduw6CDAz4De6Smd8mYFDBPLrU8kAbLUtbMpnK9YQg==");
                VSlog.d(TAG, "collectCpuInfo totalCPU=" + totalCPU);
                if (!TextUtils.isEmpty(totalCPU)) {
                    String totalCPU2 = totalCPU.trim();
                    String[] res = totalCPU2.split("%");
                    VSlog.d(TAG, "res.length res.length=" + res.length);
                    for (int i = 0; i < res.length; i++) {
                        VSlog.d(TAG, "NPS_STABILITY: res[" + i + "]=" + res[i]);
                    }
                    if (TextUtils.isEmpty(totalCPU2) || res.length != 3) {
                        VSlog.e(TAG, "collectCpuInfo error res=" + res);
                    } else {
                        systemCPUMonitor.mTotalCPU = res[0];
                        systemCPUMonitor.mUserCPU = res[1];
                        systemCPUMonitor.mKernelCPU = res[2];
                        systemCPUMonitor.report();
                    }
                    VSlog.d(TAG, "NPS_STABILITY: systemCPUMonitor:" + systemCPUMonitor);
                }
            }
        } catch (Exception e) {
            VSlog.d(TAG, "NPS_STABILITY: collectMemoryInfo:" + e.getMessage());
        }
    }
}
