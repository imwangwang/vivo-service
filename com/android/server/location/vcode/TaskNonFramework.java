package com.android.server.location.vcode;

import java.util.ArrayList;
import java.util.HashMap;

/* loaded from: classes.dex */
public class TaskNonFramework extends TaskBase {
    private static final String EVENT_ID = "F500|10023";
    private static final int MAX_SIZE = 50;
    private static final String TAG = "TaskNonFramework";
    private static volatile TaskNonFramework sInstance = null;
    private ArrayList<String> mNfwNotificationList = new ArrayList<>();

    class NfwSession {
        public boolean inEmergencyMode;
        public boolean isCachedLocation;
        public String otherProtocolStackName;
        public String pacakgeName;
        public byte protocolStack;
        public byte requestor;

        NfwSession() {
        }
    }

    public static TaskNonFramework getInstance() {
        if (sInstance == null) {
            synchronized (TaskNonFramework.class) {
                if (sInstance == null) {
                    sInstance = new TaskNonFramework();
                }
            }
        }
        return sInstance;
    }

    private TaskNonFramework() {
    }

    public synchronized void reportNfwNotification(String proxyAppPackageName, byte protocolStack, String otherProtocolStackName, byte requestor, String requestorId, byte responseType, boolean inEmergencyMode, boolean isCachedLocation) {
        VLog.d(TAG, "reportNfwNotification, pacakgename:" + proxyAppPackageName + " protocolStack:" + ((int) protocolStack) + " otherProtocolStackName:" + otherProtocolStackName + " requestor:" + ((int) requestor) + " requestorId:" + requestorId + " responseType:" + ((int) responseType) + " inEmergencyMode:" + inEmergencyMode + " isCachedLocation:" + isCachedLocation);
        StringBuffer sb = new StringBuffer();
        sb.append("et:").append(System.currentTimeMillis()).append(";");
        sb.append("pk:").append(proxyAppPackageName).append(";");
        sb.append("ps:").append((int) protocolStack).append(";");
        sb.append("opsn:").append(otherProtocolStackName).append(";");
        sb.append("req:").append((int) requestor).append(";");
        sb.append("req_id:").append(requestorId).append(";");
        sb.append("resp:").append((int) responseType).append(";");
        sb.append("e:").append(inEmergencyMode).append(";");
        sb.append("c:").append(isCachedLocation).append(";");
        this.mNfwNotificationList.add(sb.toString());
        if (this.mNfwNotificationList.size() > 50) {
            reportNonFramework();
        }
    }

    public synchronized void reportNonFramework() {
        if (this.mNfwNotificationList.size() == 0) {
            return;
        }
        HashMap<String, String> content = new HashMap<>();
        content.put("info", this.mNfwNotificationList.toString());
        reportVCode(EVENT_ID, content);
        this.mNfwNotificationList.clear();
    }

    public void debugReportEvent(String eventId) {
        if (EVENT_ID.contains(eventId)) {
            reportNonFramework();
        }
    }
}
