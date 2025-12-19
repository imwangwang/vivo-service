package com.android.server.location.vcode;

import com.android.server.multilandswin.VivoMultiLandsConstants;
import java.util.ArrayList;
import java.util.HashMap;

/* loaded from: classes.dex */
public class TaskLocationSwitch extends TaskBase {
    private static final String EVENT_ID_CHANGE = "F500|10021";
    private static final String EVENT_ID_STATUS = "F500|10020";
    private static volatile TaskLocationSwitch sInstance = null;
    private boolean mCurrentEnable;
    private ArrayList<String> mOperateHistory = new ArrayList<>();

    public static TaskLocationSwitch getInstance() {
        if (sInstance == null) {
            synchronized (TaskLocationSwitch.class) {
                if (sInstance == null) {
                    sInstance = new TaskLocationSwitch();
                }
            }
        }
        return sInstance;
    }

    private TaskLocationSwitch() {
        this.mCurrentEnable = false;
        this.mCurrentEnable = SystemInfoHelper.getInstance().getLocationEnable();
    }

    public void onLocationModeChanged(boolean enable, int userId) {
        VLog.d("VivoLocationVCodeManager", "onLocationModeChanged, enable:" + enable + " userId:" + userId);
        if (userId == 0) {
            this.mCurrentEnable = enable;
        }
    }

    public synchronized void setLocationMode(boolean enable, int userId) {
        VLog.d("VivoLocationVCodeManager", "setLocationMode, enable:" + enable + " userId:" + userId);
        StringBuffer operator = new StringBuffer();
        operator.append("enable:").append(enable).append(";");
        operator.append("user:").append(userId).append(";");
        operator.append("module:").append(SystemInfoHelper.getInstance().getPackageName()).append(";");
        operator.append("time:").append(System.currentTimeMillis()).append(";");
        this.mOperateHistory.add(operator.toString());
    }

    public synchronized void reportStatus() {
        HashMap<String, String> content = new HashMap<>();
        content.put(VivoMultiLandsConstants.CLIENT_ENABLE, String.valueOf(this.mCurrentEnable));
        reportVCode(EVENT_ID_STATUS, content);
    }

    public synchronized void reportChanges() {
        if (this.mOperateHistory.isEmpty()) {
            return;
        }
        HashMap<String, String> content = new HashMap<>();
        content.put("change", this.mOperateHistory.toString());
        reportVCode(EVENT_ID_CHANGE, content);
        this.mOperateHistory.clear();
    }

    public void debugReportEvent(String eventId) {
        if (EVENT_ID_STATUS.contains(eventId)) {
            reportStatus();
        } else if (EVENT_ID_CHANGE.contains(eventId)) {
            reportChanges();
        }
    }
}
