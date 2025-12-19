package com.vivo.services.touchscreen.touchvcd.latency;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import com.vivo.services.touchscreen.touchvcd.AbsVtsVcdEvent;
import com.vivo.services.touchscreen.touchvcd.VtsVcdInjector;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.services.touchscreen.touchvcd.VtsVcdManager;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL1Cache;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL2Cache;
import java.util.HashMap;

/* loaded from: classes.dex */
public class VtsVcdDragLatency {
    private static final int MSG_START_REPORT = 1;
    private Context mContext;
    private Handler mHandler;
    private VtsVcdMonitor.DispatchCache mListener = new VtsVcdMonitor.DispatchCache() { // from class: com.vivo.services.touchscreen.touchvcd.latency.VtsVcdDragLatency.1
        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.DispatchCache
        public void ReceiveMessage(int event, int screen, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (event != 3001 || vcdL1Cache.getGameBattle() != 1) {
                return;
            }
            VtsVcdL1Cache cache = VtsVcdL1Cache.obtain();
            cache.initialize(vcdL1Cache);
            VtsVcdInjector.getInstance().getVtsVcdMonitor().dumpFrameData(VtsVcdMonitor.VTS_NL_K322_10028_EVENT, screen, cache, false);
            Message msg = Message.obtain();
            msg.what = 1;
            msg.obj = cache;
            msg.arg1 = screen;
            VtsVcdDragLatency.this.mHandler.sendMessage(msg);
        }
    };
    private VtsVcdManager mVtsVcdManager;
    private static String TAG = "VtsVcdDragLatency";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");

    public VtsVcdDragLatency(Looper looper, VtsVcdManager manager, int screen) {
        this.mVtsVcdManager = null;
        this.mHandler = new WorkerHandler(looper);
        this.mVtsVcdManager = manager;
        VtsVcdInjector.getInstance().getVtsVcdMonitor().registerCacheListener(this.mListener, screen);
    }

    public class VtsVcdEvent extends AbsVtsVcdEvent {
        public VtsVcdEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsDragLatencyEvent, VtsVcdLabel.Label_Vcode_VtsDragLatencyEvent);
            putHashMap(info);
        }
    }

    private class WorkerHandler extends Handler {
        public WorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) {
            switch (message.what) {
                case 1:
                    VtsVcdL1Cache cache = (VtsVcdL1Cache) message.obj;
                    int screen = message.arg1;
                    HashMap<String, String> tx = new HashMap<>();
                    tx.putAll(VtsVcdDragLatency.this.mVtsVcdManager.getSystemCommonInfo());
                    tx.putAll(VtsVcdDragLatency.this.mVtsVcdManager.getTouchCommonInfo(screen));
                    tx.putAll(VtsVcdDragLatency.this.mVtsVcdManager.getTouchCommonCacheInfo(screen));
                    tx.put("MoveLatency", String.valueOf(cache.getMoveLatency()));
                    tx.put("Fingers", String.valueOf(cache.getFingers_10028()));
                    tx.put("AlgoParameters", "");
                    VtsVcdDragLatency.this.mVtsVcdManager.triggerVtsEvent(VtsVcdDragLatency.this.new VtsVcdEvent(System.currentTimeMillis(), 0L, tx));
                    cache.recycle();
                    break;
            }
        }
    }

    protected void VLogi(String s) {
        VLog.i(TAG, s);
    }

    protected void VLoge(String s) {
        VLog.e(TAG, s);
    }

    protected void VLogd(String s) {
        if (DEBUG) {
            VLog.d(TAG, s);
        }
    }
}
