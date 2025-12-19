package com.vivo.services.touchscreen.touchvcd.rejection;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.touchscreen.touchvcd.AbsVtsVcdEvent;
import com.vivo.services.touchscreen.touchvcd.VtsVcdInjector;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.services.touchscreen.touchvcd.VtsVcdManager;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL1Cache;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL2Cache;
import java.util.HashMap;

/* loaded from: classes.dex */
public class VtsVcdTouchRejection {
    private static final int MSG_START_REPORT = 1;
    private Context mContext;
    private Handler mHandler;
    private VtsVcdManager mVtsVcdManager;
    private static String TAG = "VtsVcdTouchRejection";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private HashMap<String, String> mRejectionInfo = new HashMap<>();
    private String[] mRjEvt = {VBoostEventConstants.BUNDLE_KEY_BOOST_RT, "RL", "RS", "RG", "RGT", "RTI", "RLI", "RSI", "CT", "CL", "CS", "CG", "CGT", "RECT", "DIFF", "RATIO", "FE"};
    private VtsVcdMonitor.DispatchCache mListener = new VtsVcdMonitor.DispatchCache() { // from class: com.vivo.services.touchscreen.touchvcd.rejection.VtsVcdTouchRejection.1
        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.DispatchCache
        public void ReceiveMessage(int event, int screen, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (event != 3002) {
                return;
            }
            VtsVcdL1Cache cache = VtsVcdL1Cache.obtain();
            cache.initialize(vcdL1Cache);
            Message msg = Message.obtain();
            msg.what = 1;
            msg.obj = cache;
            msg.arg1 = screen;
            VtsVcdTouchRejection.this.mHandler.sendMessage(msg);
        }
    };

    public VtsVcdTouchRejection(Looper looper, VtsVcdManager manager, int screen) {
        this.mVtsVcdManager = null;
        this.mHandler = new WorkerHandler(looper);
        this.mVtsVcdManager = manager;
        VtsVcdInjector.getInstance().getVtsVcdMonitor().registerCacheListener(this.mListener, screen);
    }

    public class VtsRejectionEvent extends AbsVtsVcdEvent {
        public VtsRejectionEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsRejectionEvent, VtsVcdLabel.Label_Vcode_VtsRejectionEvent);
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
                    int screenType = message.arg1;
                    StringBuilder rjData = new StringBuilder();
                    for (int i = 0; i < 17; i++) {
                        for (int j = 0; j < 8; j++) {
                            if (j == 7) {
                                rjData.append(cache.getRejectionData()[i][j]);
                            } else {
                                rjData.append(cache.getRejectionData()[i][j]).append("-");
                            }
                        }
                        VtsVcdTouchRejection.this.mRejectionInfo.put(VtsVcdTouchRejection.this.mRjEvt[i], rjData.toString());
                        rjData.setLength(0);
                    }
                    VtsVcdTouchRejection.this.mRejectionInfo.putAll(VtsVcdTouchRejection.this.mVtsVcdManager.getTouchCommonInfo(screenType));
                    VtsVcdTouchRejection.this.mVtsVcdManager.triggerVtsEvent(VtsVcdTouchRejection.this.new VtsRejectionEvent(System.currentTimeMillis(), 0L, VtsVcdTouchRejection.this.mRejectionInfo));
                    VtsVcdTouchRejection.this.mRejectionInfo.clear();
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
