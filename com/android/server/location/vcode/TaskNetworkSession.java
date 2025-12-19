package com.android.server.location.vcode;

import android.location.Location;
import android.location.LocationResult;
import android.location.provider.ProviderRequest;
import android.os.Bundle;
import android.telephony.CellInfo;
import com.android.server.location.vcode.SystemInfoHelper;
import java.util.HashMap;
import java.util.List;

/* loaded from: classes.dex */
public class TaskNetworkSession extends TaskBase {
    private static final String EVENT_ID = "F500|10025";
    private static final String TAG = "TaskNetworkSession";
    private static volatile TaskNetworkSession sInstance = null;
    private NetworkSession mSession;
    private HashMap<String, String> mSessionHistory = new HashMap<>();
    private float mLastSvCn0 = 0.0f;
    private long mLastSvTime = 0;

    class NetworkSession {
        public float mSceneCn0;
        public long mSceneCn0Time;
        public int mSceneWifiCount;
        public long mStartTime;
        public String mWorkSource;
        public String mSessionId = "";
        public long mDuration = 0;
        public long mTTFF = 0;
        public String mLocType = "";
        public long mScanSpendTime = 0;
        public String mSceneRGC = "";
        public int mSceneCellCount = 0;
        private String mFailReason = "";

        public NetworkSession(String packageName) {
            this.mWorkSource = "";
            this.mStartTime = 0L;
            this.mSceneCn0 = 0.0f;
            this.mSceneCn0Time = 0L;
            this.mSceneWifiCount = 0;
            this.mWorkSource = packageName;
            this.mStartTime = System.currentTimeMillis();
            this.mSceneCn0 = TaskNetworkSession.this.mLastSvCn0;
            this.mSceneCn0Time = TaskNetworkSession.this.mLastSvTime;
            this.mSceneWifiCount = SystemInfoHelper.getInstance().getCurrentWifiCnt();
            SystemInfoHelper.getInstance().addListener(new SystemInfoHelper.CellListener() { // from class: com.android.server.location.vcode.TaskNetworkSession.NetworkSession.1
                @Override // com.android.server.location.vcode.SystemInfoHelper.CellListener
                public void onCellInfoUpdated(List<CellInfo> cellInfo) {
                    if (cellInfo == null) {
                        NetworkSession.this.mSceneCellCount = 0;
                        TaskBase.VLog.d(TaskNetworkSession.TAG, "cell null");
                    } else {
                        NetworkSession.this.mSceneCellCount = cellInfo.size();
                        TaskBase.VLog.d(TaskNetworkSession.TAG, "cell: " + cellInfo.toString());
                    }
                    SystemInfoHelper.getInstance().removeListener(this);
                }
            });
        }

        public void stop() {
            this.mDuration = Math.abs(System.currentTimeMillis() - this.mStartTime);
            this.mScanSpendTime = SystemInfoHelper.getInstance().getLastScanSpendTime();
            if (this.mTTFF == 0) {
                if (this.mDuration < 500) {
                    this.mFailReason = "early_exit";
                    return;
                }
                if (!SystemInfoHelper.getInstance().getNetworkAvailable()) {
                    this.mFailReason = "no_net";
                    return;
                }
                if (this.mSceneWifiCount == 0 && this.mSceneCellCount == 0) {
                    this.mFailReason = "no_wifi_cell";
                } else if (this.mSceneWifiCount == 0) {
                    this.mFailReason = "no_wifi";
                } else {
                    this.mFailReason = "unknow";
                }
            }
        }

        public void updateCn0(float top6Cn0, long time) {
            this.mSceneCn0 = top6Cn0;
            this.mSceneCn0Time = time;
        }

        public String getTime() {
            return String.valueOf(this.mStartTime);
        }

        public String getData() {
            StringBuffer sb = new StringBuffer();
            sb.append("et:").append(this.mStartTime).append(";");
            sb.append("ws:").append(this.mWorkSource).append(";");
            sb.append("dur:").append(this.mDuration).append(";");
            sb.append("ttff:").append(this.mTTFF).append(";");
            sb.append("lt:").append(this.mLocType).append(";");
            sb.append("wifi_cnt:").append(this.mSceneWifiCount).append(";");
            sb.append("cell_cnt:").append(this.mSceneCellCount).append(";");
            sb.append("scan_t:").append(this.mScanSpendTime).append(";");
            sb.append("scene:").append(this.mSceneRGC).append(";");
            if (Math.abs(this.mSceneCn0Time - this.mStartTime) < 60000) {
                sb.append("cn0:").append(this.mSceneCn0).append(";");
            }
            sb.append("cause:").append(this.mFailReason).append(";");
            return sb.toString();
        }
    }

    public static TaskNetworkSession getInstance() {
        if (sInstance == null) {
            synchronized (TaskNetworkSession.class) {
                if (sInstance == null) {
                    sInstance = new TaskNetworkSession();
                }
            }
        }
        return sInstance;
    }

    private TaskNetworkSession() {
    }

    public synchronized void startLocating(ProviderRequest request) {
        if (this.mSession == null && request != null && request.getWorkSource() != null) {
            this.mSession = new NetworkSession(request.getWorkSource().getPackageName(0));
        }
    }

    public synchronized void stopLocating() {
        if (this.mSession != null) {
            this.mSession.stop();
            this.mSessionHistory.put(this.mSession.getTime(), this.mSession.getData());
            this.mSession = null;
            if (this.mSessionHistory.size() > 100) {
                reportNetworkSession();
            }
        }
    }

    public synchronized void onReportLocation(LocationResult locationResult) {
        if (this.mSession != null && locationResult != null) {
            if (this.mSession.mTTFF == 0) {
                this.mSession.mTTFF = Math.abs(System.currentTimeMillis() - this.mSession.mStartTime);
            }
            Location location = locationResult.get(0);
            Bundle bundle = location.getExtras();
            if (bundle != null) {
                if ("wf".equals(bundle.getString("netType")) || "-1".equals(bundle.getString("reType"))) {
                    this.mSession.mLocType = "wf";
                } else if ("cl".equals(bundle.getString("netType")) || "3".equals(bundle.getString("reType"))) {
                    this.mSession.mLocType = "cl";
                }
            }
        }
    }

    public void onSvStatusChanged(float top6Cn0) {
        this.mLastSvCn0 = top6Cn0;
        this.mLastSvTime = System.currentTimeMillis();
        if (this.mSession != null) {
            this.mSession.updateCn0(this.mLastSvCn0, this.mLastSvTime);
        }
    }

    public synchronized void reportNetworkSession() {
        if (this.mSessionHistory.size() == 0) {
            return;
        }
        HashMap<String, String> content = new HashMap<>();
        content.put("info", this.mSessionHistory.toString());
        reportVCode(EVENT_ID, content);
        this.mSessionHistory.clear();
    }

    public void debugReportEvent(String eventId) {
        if (EVENT_ID.contains(eventId)) {
            reportNetworkSession();
        }
    }
}
