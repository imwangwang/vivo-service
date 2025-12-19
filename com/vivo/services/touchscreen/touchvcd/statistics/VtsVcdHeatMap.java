package com.vivo.services.touchscreen.touchvcd.statistics;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.vivo.services.touchscreen.TouchScreenPanelInfo;
import com.vivo.services.touchscreen.touchvcd.AbsVtsVcdEvent;
import com.vivo.services.touchscreen.touchvcd.VtsVcdInjector;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.services.touchscreen.touchvcd.VtsVcdManager;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL1Cache;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL2Cache;
import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VtsVcdHeatMap {
    private static final int FINGER_MAX = 10;
    private static final int MSG_START_REPORT = 1;
    private static final String TAG = "BBKTouchScreenServiceServiceHeatMap";
    private String mFwVer;
    private Handler mHandler;
    private int mIndex;
    private String mLcmid;
    private int mResolutionX;
    private int mResolutionY;
    private int mRxNum;
    private int mTxNum;
    private VtsVcdManager mVtsVcdManager;
    private int[][] matrix;
    private HashMap<String, String> mHeatMapStatistics = new HashMap<>();
    private int[] mLastState = new int[10];
    private int[] mX = new int[10];
    private VtsVcdMonitor.DispatchCache mListener = new VtsVcdMonitor.DispatchCache() { // from class: com.vivo.services.touchscreen.touchvcd.statistics.VtsVcdHeatMap.1
        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.DispatchCache
        public void ReceiveMessage(int event, int screen, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (event != 1001) {
                return;
            }
            VtsVcdL1Cache cache = VtsVcdL1Cache.obtain();
            cache.initialize(vcdL1Cache);
            VtsVcdInjector.getInstance().getVtsVcdMonitor().dumpFrameData(event, screen, cache, false);
            Message msg = Message.obtain();
            msg.what = event;
            msg.obj = cache;
            msg.arg1 = screen;
            VtsVcdHeatMap.this.mHandler.sendMessage(msg);
        }
    };

    public VtsVcdHeatMap(Looper looper, VtsVcdManager manager, int screen) {
        this.mVtsVcdManager = null;
        this.mVtsVcdManager = manager;
        this.mHandler = new WorkerHandler(looper);
        screenInfoInit(screen);
        VtsVcdInjector.getInstance().getVtsVcdMonitor().registerCacheListener(this.mListener, screen);
    }

    private void screenInfoInit(int screen) {
        TouchScreenPanelInfo mTouchScreenPanelInfo = TouchScreenPanelInfo.getInstance(screen);
        if (mTouchScreenPanelInfo != null) {
            this.mIndex = screen;
            this.mLcmid = mTouchScreenPanelInfo.getLcmid();
            this.mFwVer = mTouchScreenPanelInfo.getFwVer();
            this.mTxNum = mTouchScreenPanelInfo.getTxNum();
            this.mRxNum = mTouchScreenPanelInfo.getRxNum();
            this.mResolutionX = mTouchScreenPanelInfo.getResolutionX();
            this.mResolutionY = mTouchScreenPanelInfo.getResolutionY();
            if (this.mRxNum <= 0 || this.mTxNum <= 0) {
                return;
            }
            this.matrix = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, this.mRxNum, this.mTxNum);
        }
    }

    private boolean isFirstDown(int id, int state) {
        return id < 10 && state == 1 && this.mLastState[id] == 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reportPointInfo(VtsVcdL1Cache cache) {
        int id;
        try {
            this.mX = cache.getX();
            for (int i = 0; i < 10; i++) {
                if (this.mX[i] != -1 && (id = cache.getId()[i]) < 10 && id >= 0) {
                    cache.getScreenType();
                    int x = cache.getX()[i];
                    int y = cache.getY()[i];
                    int state = cache.getTouchState()[i];
                    if (isFirstDown(id, state) && this.mTxNum > 0 && this.mRxNum > 0 && this.mResolutionX > 0 && this.mResolutionY > 0) {
                        int col = x / (this.mResolutionX / this.mTxNum);
                        int row = y / (this.mResolutionY / this.mRxNum);
                        if (row < this.mRxNum && col < this.mTxNum && this.matrix != null) {
                            int[] iArr = this.matrix[row];
                            iArr[col] = iArr[col] + 1;
                        }
                    }
                    this.mLastState[id] = state;
                }
            }
            Arrays.fill(this.mX, 0);
        } catch (ArrayIndexOutOfBoundsException e) {
            VSlog.e(TAG, "reportPointInfo is ArrayIndexOutOfBoundsException");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void triggerHeatMapReport(Map<String, String> vcodeParams) throws JSONException {
        if (this.matrix == null) {
            return;
        }
        JSONObject jsonObject = new JSONObject();
        for (int i = 0; i < this.matrix.length; i++) {
            try {
                JSONArray jsonArrary = new JSONArray();
                for (int j = 0; j < this.matrix[i].length; j++) {
                    jsonArrary.put(this.matrix[i][j]);
                }
                jsonObject.put("rx" + i, jsonArrary);
            } catch (JSONException e) {
                VSlog.e(TAG, "triggerHeatMapReport is JSONException");
            }
        }
        vcodeParams.put("uuid", UUID.randomUUID().toString());
        vcodeParams.put("Fw", this.mFwVer);
        vcodeParams.put("lcmid", this.mLcmid);
        vcodeParams.put("index", String.valueOf(this.mIndex));
        vcodeParams.put("txnum", String.valueOf(this.mTxNum));
        vcodeParams.put("rxnum", String.valueOf(this.mRxNum));
        vcodeParams.put("heatmap", jsonObject.toString());
        for (int i2 = 0; i2 < this.matrix.length; i2++) {
            Arrays.fill(this.matrix[i2], 0);
        }
    }

    private class VtsHeatMapEvent extends AbsVtsVcdEvent {
        public VtsHeatMapEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.EventNameResumeToReport, VtsVcdLabel.LabelVcodeResumeToReport);
            putHashMap(info);
        }
    }

    public void sendMessageReport() {
        Message msg = Message.obtain();
        msg.what = 1;
        msg.obj = null;
        this.mHandler.sendMessage(msg);
    }

    private class WorkerHandler extends Handler {
        public WorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException {
            int id = msg.what;
            VtsVcdL1Cache cache = (VtsVcdL1Cache) msg.obj;
            switch (id) {
                case 1:
                    try {
                        VtsVcdHeatMap.this.triggerHeatMapReport(VtsVcdHeatMap.this.mHeatMapStatistics);
                        if (VtsVcdHeatMap.this.mVtsVcdManager != null) {
                            VtsVcdHeatMap.this.mVtsVcdManager.triggerVtsEvent(VtsVcdHeatMap.this.new VtsHeatMapEvent(System.currentTimeMillis(), 0L, VtsVcdHeatMap.this.mHeatMapStatistics));
                            break;
                        }
                    } catch (NullPointerException e) {
                        VSlog.e(VtsVcdHeatMap.TAG, "touchHeatMapVcodeReport is NullPointerException");
                    }
                    break;
                case 1001:
                    if (cache != null) {
                        VtsVcdHeatMap.this.reportPointInfo(cache);
                        cache.recycle();
                        break;
                    }
                    break;
            }
        }
    }
}
