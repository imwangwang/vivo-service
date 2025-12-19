package com.android.server.location.vcode;

import android.content.Context;
import android.os.Handler;
import android.os.SystemProperties;
import com.android.server.location.VivoLocationDebugPanel;
import com.android.server.location.VivoLocationLogger;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;

/* loaded from: classes.dex */
public class TaskBase {
    private static final int CUR_MODEL = 100;
    private static final String DEBUG_PROP = "persist.vivo.location.vcode.log";
    public static final String LOC_VCODE_VERSION = "1";
    public static final int MILLILS_OF_DAY = 86400000;
    public static final int MILLILS_OF_WEEK = 604800000;
    public static final String TAG = "VivoLocationVCodeManager";
    public static VivoLocationLogger VLog = VivoLocationLogger.getInstance();
    private String mModuleName = "F500";
    private String mEventId = null;
    protected HashMap<String, String> mHashMap = new HashMap<>();
    public Context mContext = VivoLocationVCodeManager.getInstance().getContext();
    public Handler mHandler = VivoLocationVCodeManager.getInstance().getHandler();

    interface TimerCallback {
        void call();
    }

    public TaskBase() {
        scheduleVCode(86400000L, new TimerCallback() { // from class: com.android.server.location.vcode.TaskBase$$ExternalSyntheticLambda0
            @Override // com.android.server.location.vcode.TaskBase.TimerCallback
            public final void call() {
                this.f$0.reportSubVCode();
            }
        });
    }

    public void put(String key, String val) {
        this.mHashMap.put(key, val);
    }

    public String get(String key) {
        return this.mHashMap.get(key);
    }

    public void putAll(HashMap<String, String> val) {
        this.mHashMap.putAll(val);
    }

    public HashMap<String, String> getAll() {
        return this.mHashMap;
    }

    public void reportVCode(String eventId, HashMap<String, String> params) {
        HashMap<String, String> params1 = new HashMap<>();
        params1.put("uuid", UUID.randomUUID().toString());
        params1.put("ver", "1");
        params1.putAll(params);
        if ("1".equals(SystemProperties.get(DEBUG_PROP, "0"))) {
            VLog.d("VivoLocationVCodeManager", "uploadLocationVCode, eventId:" + eventId);
            String log = params1.toString();
            while (log.length() > 2000) {
                VLog.d("VivoLocationVCodeManager", "VCode:" + log.substring(0, 2000));
                log = log.substring(2000);
            }
            VLog.d("VivoLocationVCodeManager", "VCode:" + log);
        } else {
            EventTransfer.getInstance().singleEvent(this.mModuleName, eventId, System.currentTimeMillis(), 0L, params1);
        }
        VivoLocationDebugPanel.getInstance().reportVCode(eventId, params1);
    }

    protected Timer scheduleVCode(long interval, TimerCallback callback) {
        Timer timer = new Timer();
        ReportTask task = new ReportTask(callback);
        timer.schedule(task, interval, interval);
        return timer;
    }

    protected void reportSubVCode() {
        TaskAppRequest.getInstance().reportAppRequest();
        TaskAppRequest.getInstance().reportOtherIntf();
        TaskGpsSession.getInstance().reportGpsSession();
        TaskLocationSwitch.getInstance().reportStatus();
        TaskLocationSwitch.getInstance().reportChanges();
        TaskLowPowerEngine.getInstance().requestReportVCode();
        TaskMaps.getInstance().reportMapsData();
        TaskNetworkSession.getInstance().reportNetworkSession();
        TaskNonFramework.getInstance().reportNonFramework();
    }

    class ReportTask extends TimerTask {
        TimerCallback mCallback;

        public ReportTask(TimerCallback callback) {
            this.mCallback = callback;
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            if (this.mCallback != null) {
                this.mCallback.call();
            }
        }
    }

    public String toString() {
        return this.mEventId + this.mHashMap.toString();
    }
}
