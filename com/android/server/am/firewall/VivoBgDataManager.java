package com.android.server.am.firewall;

import android.app.ActivityThread;
import android.content.Context;
import android.os.SystemClock;
import android.util.ArrayMap;
import com.android.server.UnifiedConfigThread;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.VivoCloudData;
import java.util.ArrayList;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBgDataManager {
    private static final String EVENT_ID = "00098|012";
    private static final int MODULE_ID = 5140;
    private static final long UPLOAD_PERIOD = 600000;
    private static VivoBgDataManager sInstance = null;
    private VivoCloudData mVivoCloudData;
    private final String TAG = "VivoBgDataManager";
    private final Object mLock = new Object();
    long blockTime = -1;
    private ArrayMap<String, BgStartRecord> mBlockPackageMap = new ArrayMap<>();
    private Context mContext = ActivityThread.currentActivityThread().getSystemContext();

    private VivoBgDataManager() {
        this.mVivoCloudData = null;
        this.mVivoCloudData = VivoCloudData.getInstance(this.mContext);
    }

    public static synchronized VivoBgDataManager getInstance() {
        if (sInstance == null) {
            sInstance = new VivoBgDataManager();
        }
        return sInstance;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportBgStartBlockEvent() {
        ArrayMap<String, BgStartRecord> reportMap = new ArrayMap<>();
        synchronized (this.mLock) {
            if (this.mBlockPackageMap.size() > 0) {
                reportMap.putAll(this.mBlockPackageMap);
                this.mBlockPackageMap.clear();
                this.blockTime = -1L;
            }
        }
        VSlog.d("VivoBgDataManager", "reportBgStartBlockEvent, size=" + reportMap.size());
        try {
            if (reportMap.size() > 0) {
                ArrayList<String> dataList = new ArrayList<>();
                for (BgStartRecord bsr : reportMap.values()) {
                    reportBgStartBlockEventSingly(bsr, dataList);
                }
                if (this.mVivoCloudData != null) {
                    this.mVivoCloudData.sendData(MODULE_ID, dataList);
                }
            }
        } catch (Exception e) {
            VSlog.e("VivoBgDataManager", "reportBgStartBlockEvent, e: " + e);
        }
    }

    private void reportBgStartBlockEventSingly(BgStartRecord bsr, ArrayList<String> data) throws JSONException {
        try {
            JSONObject dt = new JSONObject();
            dt.put("otime", System.currentTimeMillis());
            dt.put("callerPkg", bsr.callerPackage);
            dt.put("calledPkg", bsr.calledPkg);
            dt.put("calledActivity", bsr.calledActivity);
            dt.put("callingUid", bsr.callingUid);
            dt.put("realCallingUid", bsr.realCallingUid);
            dt.put("topPkg", bsr.topPkg);
            dt.put("startReason", bsr.startReason);
            dt.put("vivoWidget", bsr.vivoWidget);
            dt.put("screenLock", bsr.screenLock);
            dt.put("vivoWidget", bsr.vivoWidget);
            dt.put("block", bsr.block);
            dt.put("reason", bsr.reason);
            dt.put("windowType", bsr.windowType);
            dt.put("times", bsr.times);
            data.add(VivoCloudData.initOneData(EVENT_ID, dt));
        } catch (JSONException e) {
            VSlog.d("VivoBgDataManager", "reportBgStartBlockEventSingly, json e:" + e);
        }
    }

    public void reportBgStartEvent(BgStartRecord bsr) {
        if (bsr != null) {
            synchronized (this.mLock) {
                String cmpKey = bsr.calledPkg + VivoWmsFoldUiUtil.COLON_SEPARATOR + bsr.calledActivity + VivoWmsFoldUiUtil.COLON_SEPARATOR + String.valueOf(bsr.block);
                BgStartRecord bsrr = this.mBlockPackageMap.get(cmpKey);
                if (bsrr == null) {
                    this.mBlockPackageMap.put(cmpKey, bsr);
                } else {
                    bsrr.times++;
                }
                if (this.blockTime == -1) {
                    this.blockTime = SystemClock.elapsedRealtime();
                    UnifiedConfigThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.am.firewall.VivoBgDataManager.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoBgDataManager.this.reportBgStartBlockEvent();
                        }
                    }, 600000L);
                } else if (SystemClock.elapsedRealtime() - this.blockTime > 1200000) {
                    UnifiedConfigThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.am.firewall.VivoBgDataManager.2
                        @Override // java.lang.Runnable
                        public void run() {
                            VivoBgDataManager.this.reportBgStartBlockEvent();
                        }
                    }, 1000L);
                }
            }
        }
    }

    public static class BgStartRecord {
        boolean block;
        String calledActivity;
        String calledPkg;
        String callerPackage;
        int callingUid;
        int realCallingUid;
        String reason;
        boolean screenLock;
        String startReason;
        public int times;
        String topPkg;
        String vivoWidget;
        String windowType;

        public BgStartRecord(String _callerPackage, String _calledPkg, String _calledActivity, int _callingUid, int _realCallingUid, String _topPkg, String _startReason, String _vivoWidget, boolean _screenLock, boolean _block, String _reason, String _windowType, int _times) {
            this.callerPackage = _callerPackage;
            this.calledPkg = _calledPkg;
            this.calledActivity = _calledActivity;
            this.callingUid = _callingUid;
            this.realCallingUid = _realCallingUid;
            this.topPkg = _topPkg;
            this.startReason = _startReason;
            this.vivoWidget = _vivoWidget;
            this.screenLock = _screenLock;
            this.block = _block;
            this.reason = _reason;
            this.windowType = _windowType;
            this.times = _times;
        }
    }
}
