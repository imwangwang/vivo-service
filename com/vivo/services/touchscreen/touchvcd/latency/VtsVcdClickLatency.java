package com.vivo.services.touchscreen.touchvcd.latency;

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
import java.util.Arrays;
import java.util.HashMap;

/* loaded from: classes.dex */
public class VtsVcdClickLatency {
    public static final int MAX_POINT_NUM = 10;
    private static final int MSG_START_REPORT = 1;
    private Handler mHandler;
    private VtsVcdManager mVtsVcdManager;
    private static String TAG = "VtsVcdClickLatency";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private int mTotalLatency = 0;
    private int mEachStateLatency = 0;
    private int mFingers = 0;
    private int mLastFingers = 0;
    private VtsVcdMonitor.DispatchCache mListener = new VtsVcdMonitor.DispatchCache() { // from class: com.vivo.services.touchscreen.touchvcd.latency.VtsVcdClickLatency.1
        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.DispatchCache
        public void ReceiveMessage(int event, int screen, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (event != 1001 || vcdL1Cache.getGameBattle() != 1) {
                return;
            }
            VtsVcdL1Cache cache = VtsVcdL1Cache.obtain();
            cache.initialize(vcdL1Cache);
            VtsVcdInjector.getInstance().getVtsVcdMonitor().dumpFrameData(1001, screen, cache, false);
            Message msg = Message.obtain();
            msg.what = 1;
            msg.obj = cache;
            msg.arg1 = screen;
            VtsVcdClickLatency.this.mHandler.sendMessage(msg);
        }
    };

    public VtsVcdClickLatency(Looper looper, VtsVcdManager manager, int screen) {
        this.mHandler = null;
        this.mVtsVcdManager = null;
        this.mHandler = new WorkerHandler(looper);
        this.mVtsVcdManager = manager;
        VtsVcdInjector.getInstance().getVtsVcdMonitor().registerCacheListener(this.mListener, screen);
    }

    public class VtsVcdEvent extends AbsVtsVcdEvent {
        public VtsVcdEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsClickLatencyEvent, VtsVcdLabel.Label_Vcode_VtsClickLatencyEvent);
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
                    VtsVcdClickLatency.this.mTotalLatency = cache.getTotalLatencyUs();
                    VtsVcdClickLatency.this.mFingers = cache.getPointNum();
                    int move = 1;
                    double threshold = ((VtsVcdClickLatency.this.mFingers * 0.15d) + 1.0d) * 8000.0d;
                    if (VtsVcdClickLatency.this.isFirstDown(VtsVcdClickLatency.this.mFingers) || VtsVcdClickLatency.this.mFingers == 0) {
                        threshold = 15000.0d;
                        move = 0;
                    }
                    if (VtsVcdClickLatency.this.mTotalLatency > threshold) {
                        HashMap<String, String> tx = new HashMap<>();
                        tx.putAll(VtsVcdClickLatency.this.mVtsVcdManager.getSystemCommonInfo());
                        tx.putAll(VtsVcdClickLatency.this.mVtsVcdManager.getTouchCommonInfo(screen));
                        tx.putAll(VtsVcdClickLatency.this.mVtsVcdManager.getTouchCommonCacheInfo(screen));
                        tx.put("TotalLatency", String.valueOf(VtsVcdClickLatency.this.mTotalLatency));
                        tx.put("State", String.valueOf(move));
                        tx.put("EachStateLatency", Arrays.toString(cache.getEachStateLatencyUs()));
                        tx.put("Fingers", String.valueOf(VtsVcdClickLatency.this.mFingers));
                        VtsVcdClickLatency.this.mVtsVcdManager.triggerVtsEvent(VtsVcdClickLatency.this.new VtsVcdEvent(System.currentTimeMillis(), 0L, tx));
                    }
                    VtsVcdClickLatency.this.mLastFingers = VtsVcdClickLatency.this.mFingers;
                    cache.recycle();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isFirstDown(int fingers) {
        return this.mLastFingers == 0 && fingers != 0;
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
