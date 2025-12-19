package com.vivo.services.touchscreen.touchvcd.jitter;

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
public class VtsVcdSlidingJitter {
    private static final int MSG_START_REPORT = 1;
    private Jitter jt;
    private Context mContext;
    private Handler mHandler;
    private HashMap<String, String> mJitterInfo = new HashMap<>();
    private VtsVcdMonitor.DispatchCache mListener = new VtsVcdMonitor.DispatchCache() { // from class: com.vivo.services.touchscreen.touchvcd.jitter.VtsVcdSlidingJitter.1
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
            VtsVcdSlidingJitter.this.mHandler.sendMessage(msg);
        }
    };
    private VtsVcdManager mVtsVcdManager;
    private static String TAG = "VtsVcdSlidingJitter";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");

    public VtsVcdSlidingJitter(Looper looper, VtsVcdManager manager, int screen) {
        this.mVtsVcdManager = null;
        this.mHandler = new WorkerHandler(looper);
        this.mVtsVcdManager = manager;
        VtsVcdInjector.getInstance().getVtsVcdMonitor().registerCacheListener(this.mListener, screen);
        this.jt = new Jitter();
    }

    private class WorkerHandler extends Handler {
        public WorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VtsVcdL1Cache cache = (VtsVcdL1Cache) msg.obj;
                    int screen = msg.arg1;
                    int[] x = cache.getX();
                    for (int i = 0; i < 10; i++) {
                        if (x[i] != -1 && VtsVcdSlidingJitter.this.jt.jitterDetect(cache.getKt(), cache.getId()[i], cache.getTouchState()[i], x[i], cache.getY()[i], cache.getWx()[i])) {
                            String velStr = VtsVcdSlidingJitter.this.jt.getVelocity();
                            System.out.println(velStr);
                            VtsVcdSlidingJitter.this.mJitterInfo.put("Ktime", VtsVcdSlidingJitter.this.jt.getHistoryKt());
                            VtsVcdSlidingJitter.this.mJitterInfo.put("XPosition", VtsVcdSlidingJitter.this.jt.getHistoryX());
                            VtsVcdSlidingJitter.this.mJitterInfo.put("YPosition", VtsVcdSlidingJitter.this.jt.getHistoryY());
                            VtsVcdSlidingJitter.this.mJitterInfo.put("Size", VtsVcdSlidingJitter.this.jt.getHistorySize());
                            VtsVcdSlidingJitter.this.mJitterInfo.put("AverageMoveSpeed", VtsVcdSlidingJitter.this.jt.getVelocity());
                            VtsVcdSlidingJitter.this.mJitterInfo.put("JitterRate", VtsVcdSlidingJitter.this.jt.getHistoryJitterRate());
                            VtsVcdSlidingJitter.this.mJitterInfo.put("AlgoParameters", "");
                            VtsVcdSlidingJitter.this.mJitterInfo.put(VtsVcdManager.KEY_SMOOTH_COMMON_INFO.KEY_CONFIG_VERSION, "");
                            VtsVcdSlidingJitter.this.mJitterInfo.put("NumOfNodes", "");
                            VtsVcdSlidingJitter.this.mJitterInfo.put("SizeOfFrames", "");
                            VtsVcdSlidingJitter.this.mJitterInfo.put("DiffMax", "");
                            VtsVcdSlidingJitter.this.mJitterInfo.putAll(VtsVcdSlidingJitter.this.mVtsVcdManager.getSystemCommonInfo());
                            VtsVcdSlidingJitter.this.mJitterInfo.putAll(VtsVcdSlidingJitter.this.mVtsVcdManager.getTouchCommonInfo(screen));
                            VtsVcdSlidingJitter.this.mJitterInfo.putAll(VtsVcdSlidingJitter.this.mVtsVcdManager.getTouchCommonCacheInfo(screen));
                            VtsVcdSlidingJitter.this.mVtsVcdManager.triggerVtsEvent(VtsVcdSlidingJitter.this.new JitterEvent(System.currentTimeMillis(), 0L, VtsVcdSlidingJitter.this.mJitterInfo));
                            VtsVcdSlidingJitter.this.mJitterInfo.clear();
                            VtsVcdSlidingJitter.this.jt.historyClear();
                        }
                    }
                    cache.recycle();
                    break;
            }
        }
    }

    public class JitterEvent extends AbsVtsVcdEvent {
        public JitterEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsSlidingJitterEvent, VtsVcdLabel.Label_Vcode_VtsSlidingJitterEvent);
            putHashMap(info);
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
