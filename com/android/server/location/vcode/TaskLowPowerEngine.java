package com.android.server.location.vcode;

import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import java.util.ArrayList;
import java.util.HashMap;

/* loaded from: classes.dex */
public class TaskLowPowerEngine extends TaskBase {
    public static final int DRAM_OP_TYPE_AIE_REQ = 100;
    public static final int DRAM_OP_TYPE_CONTINUOUS_LOC_FAIL_LONG = 4;
    public static final int DRAM_OP_TYPE_CONTINUOUS_LOC_FAIL_MEDIUM = 3;
    public static final int DRAM_OP_TYPE_CONTINUOUS_LOC_FAIL_SHORT = 2;
    public static final int DRAM_OP_TYPE_DRAM_BROKEN = 5;
    public static final int DRAM_OP_TYPE_FILE_INVALID = 1;
    public static final int DRAM_OP_TYPE_FILE_VALID = 0;
    public static final int DRAM_OP_TYPE_NONE = -1;
    public static final int DRAM_OP_TYPE_OUT_OF_ZOOM = 6;
    public static final int DRAM_OP_TYPE_POSTIONING_RECOVER = 10;
    public static final int DRAM_WRITE_STATUS_FAIL = 4;
    public static final int DRAM_WRITE_STATUS_IPC_FAIL = 0;
    public static final int DRAM_WRITE_STATUS_NO_CB = 1;
    public static final int DRAM_WRITE_STATUS_NO_WRITE = -1;
    public static final int DRAM_WRITE_STATUS_SH_DISABLE = 2;
    public static final int DRAM_WRITE_STATUS_SUCCESS = 3;
    private static final String EVENT_ID_DRAM_OP = "F500|10033";
    private static final String EVENT_ID_EXCEPTION = "F500|10032";
    private static final String EVENT_ID_LOW_ENGINE_STATUS = "F500|10030";
    private static final String EVENT_ID_REQUEST_HISTORY = "F500|10029";
    private static final String EVENT_ID_TRIGGER_HISTORY = "F500|10031";
    private static final int MAX_RECORD_SIZE = 1000;
    private static final String TAG = "vivo_fence";
    private static volatile TaskLowPowerEngine sInstance = null;
    private static final String version = "0";
    private ReportVCodeInterface mReportVCodeInterface;
    private DramOperation mCurrentDramOperation = null;
    private ArrayList<String> mDramOperateHistory = new ArrayList<>();
    private ArrayList<String> mFenceTriggerHistory = new ArrayList<>();
    private ArrayList<String> mFenceRequestHistory = new ArrayList<>();

    public interface ReportVCodeInterface {
        void requestReportVCode();
    }

    class DramOperation {
        public long timestamp = 0;
        public int op = -1;
        public int write_status = -1;

        DramOperation() {
        }
    }

    public static TaskLowPowerEngine getInstance() {
        if (sInstance == null) {
            synchronized (TaskLowPowerEngine.class) {
                if (sInstance == null) {
                    sInstance = new TaskLowPowerEngine();
                }
            }
        }
        return sInstance;
    }

    private TaskLowPowerEngine() {
    }

    public void setReportVCodeCallback(ReportVCodeInterface callback) {
        this.mReportVCodeInterface = callback;
    }

    public synchronized void recordDramWriteOp(int op) {
        if (this.mDramOperateHistory.size() > 1000) {
            VLog.e(TAG, "dram operation too frequence !");
            return;
        }
        if (this.mCurrentDramOperation != null) {
            if (op == 100) {
                VLog.e(TAG, "dram operation in process.");
                return;
            }
            this.mDramOperateHistory.add("" + this.mCurrentDramOperation.timestamp + "*" + this.mCurrentDramOperation.op + "*" + this.mCurrentDramOperation.write_status);
        }
        this.mCurrentDramOperation = new DramOperation();
        this.mCurrentDramOperation.timestamp = System.currentTimeMillis();
        this.mCurrentDramOperation.op = op;
    }

    public synchronized void recordDramWriteStatus(int status) {
        if (this.mDramOperateHistory.size() > 1000) {
            VLog.e(TAG, "dram operation too frequence !");
        } else {
            if (this.mCurrentDramOperation == null) {
                VLog.d(TAG, "current have no dram op record in process.");
                return;
            }
            this.mCurrentDramOperation.write_status = status;
            this.mDramOperateHistory.add("" + this.mCurrentDramOperation.timestamp + "*" + this.mCurrentDramOperation.op + "*" + this.mCurrentDramOperation.write_status);
            this.mCurrentDramOperation = null;
        }
    }

    public synchronized void recordFenceTrigger(long timestamp, int fence_type, int trigger_type, int loc_source, int wifi_source) {
        if (this.mFenceTriggerHistory.size() > 1000) {
            VLog.e(TAG, "fence trigger too frequence !");
        } else {
            this.mFenceTriggerHistory.add("" + timestamp + "*" + fence_type + "*" + trigger_type + "*" + loc_source + "*" + wifi_source);
        }
    }

    public synchronized void recordFenceRequest(long timestamp, String type, String req_var) {
        if (this.mFenceRequestHistory.size() > 1000) {
            VLog.e(TAG, "fence request too frequence !");
            return;
        }
        String pkg = SystemInfoHelper.getInstance().getPackageName();
        String pkg_ver = SystemInfoHelper.getInstance().getPackageVersion(pkg);
        this.mFenceRequestHistory.add("" + timestamp + "*" + pkg + "*" + pkg_ver + "*" + type + "*" + req_var);
    }

    public void requestReportVCode() {
        if (this.mReportVCodeInterface != null) {
            this.mReportVCodeInterface.requestReportVCode();
        }
        reportRequestHistory();
        reportTriggerHistory();
        reportDramOp();
    }

    public synchronized void reportRequestHistory() {
        if (this.mFenceRequestHistory.isEmpty()) {
            return;
        }
        HashMap<String, String> content = new HashMap<>();
        content.put("engine_ver", "0");
        content.put("info", this.mFenceRequestHistory.toString());
        reportVCode(EVENT_ID_REQUEST_HISTORY, content);
        this.mFenceRequestHistory.clear();
    }

    public synchronized void reportEngineStatus(HashMap<String, String> infos) {
        HashMap<String, String> content = new HashMap<>();
        content.put("engine_ver", "0");
        content.putAll(infos);
        reportVCode(EVENT_ID_LOW_ENGINE_STATUS, content);
    }

    public synchronized void reportTriggerHistory() {
        if (this.mFenceTriggerHistory.isEmpty()) {
            return;
        }
        HashMap<String, String> content = new HashMap<>();
        content.put("engine_ver", "0");
        content.put("info", this.mFenceTriggerHistory.toString());
        reportVCode(EVENT_ID_TRIGGER_HISTORY, content);
        this.mFenceTriggerHistory.clear();
    }

    public synchronized void reportException(long timestamp, int extType, int extCause) {
        HashMap<String, String> content = new HashMap<>();
        content.put("engine_ver", "0");
        content.put(VivoMediaMetricsHWContent.EVENTTIME, String.valueOf(timestamp));
        content.put("ext_type", String.valueOf(extType));
        content.put("ext_cause", String.valueOf(extCause));
        reportVCode(EVENT_ID_EXCEPTION, content);
    }

    public synchronized void reportDramOp() {
        if (this.mDramOperateHistory.isEmpty()) {
            return;
        }
        HashMap<String, String> content = new HashMap<>();
        content.put("engine_ver", "0");
        content.put("info", this.mDramOperateHistory.toString());
        reportVCode(EVENT_ID_DRAM_OP, content);
        this.mDramOperateHistory.clear();
    }

    public void debugReportEvent(String eventId) {
        if (EVENT_ID_REQUEST_HISTORY.contains(eventId)) {
            reportRequestHistory();
            return;
        }
        if (EVENT_ID_TRIGGER_HISTORY.contains(eventId)) {
            reportTriggerHistory();
            return;
        }
        if (EVENT_ID_DRAM_OP.contains(eventId)) {
            reportDramOp();
            return;
        }
        if (EVENT_ID_LOW_ENGINE_STATUS.contains(eventId)) {
            if (this.mReportVCodeInterface != null) {
                this.mReportVCodeInterface.requestReportVCode();
            }
        } else if (EVENT_ID_EXCEPTION.contains(eventId)) {
            reportException(System.currentTimeMillis(), -1, -1);
        }
    }
}
