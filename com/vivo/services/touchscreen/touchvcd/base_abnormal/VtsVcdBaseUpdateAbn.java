package com.vivo.services.touchscreen.touchvcd.base_abnormal;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.touchscreen.touchvcd.AbsVtsVcdEvent;
import com.vivo.services.touchscreen.touchvcd.VtsVcdInjector;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.services.touchscreen.touchvcd.VtsVcdManager;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdGoodixFwParam;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL1Cache;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL2Cache;
import java.util.Arrays;
import java.util.HashMap;

/* loaded from: classes.dex */
public class VtsVcdBaseUpdateAbn {
    public static final int MAX_POINT_NUM = 10;
    private static final int MSG_START_REPORT = 1;
    private Context mContext;
    private int[] mDebugInfo;
    private Handler mHandler;
    private VtsVcdManager mVtsVcdManager;
    private static String TAG = "VtsVcdBaseUpdateAbn";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private point[] mLastUp = new point[10];
    private long mKt = 0;
    private int[] mId = new int[10];
    private int[] mX = new int[10];
    private int[] mY = new int[10];
    private int mFingers = 0;
    private int[] mState = new int[10];
    private boolean mLastUpBaseErr = false;
    private int mLastErrId = -1;
    private int mLastBaseUpdateTimes = 0;
    private int mLastErrBaseUpdateTimes = 0;
    private int mErrBaseUpdateTimes = 0;
    HashMap<String, String> mTx = new HashMap<>();
    private VtsVcdMonitor.DispatchCache mListener = new VtsVcdMonitor.DispatchCache() { // from class: com.vivo.services.touchscreen.touchvcd.base_abnormal.VtsVcdBaseUpdateAbn.1
        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.DispatchCache
        public void ReceiveMessage(int event, int screen, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (event != 1001 || vcdL1Cache.getIcType() != 4) {
                return;
            }
            VtsVcdL1Cache cache = VtsVcdL1Cache.obtain();
            cache.initialize(vcdL1Cache);
            VtsVcdInjector.getInstance().getVtsVcdMonitor().dumpFrameData(1001, screen, cache, false);
            Message msg = Message.obtain();
            msg.what = 1;
            msg.obj = cache;
            msg.arg1 = screen;
            VtsVcdBaseUpdateAbn.this.mHandler.sendMessage(msg);
        }
    };

    public class point {
        public long mKt = 0;
        public int mId = 0;
        public int mX = 0;
        public int mY = 0;
        public int mFingers = 0;
        public int mState = 0;

        public point() {
        }
    }

    public class VtsVcdEvent extends AbsVtsVcdEvent {
        public VtsVcdEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsABasebnormalUpdateEvent, VtsVcdLabel.Label_Vcode_VtsBaseAbnormalUpdateEvent);
            putHashMap(info);
        }
    }

    public VtsVcdBaseUpdateAbn(Looper looper, VtsVcdManager manager, int screen) {
        this.mVtsVcdManager = null;
        Arrays.fill(this.mState, -1);
        for (int i = 0; i < this.mLastUp.length; i++) {
            this.mLastUp[i] = new point();
        }
        this.mHandler = new WorkerHandler(looper);
        this.mVtsVcdManager = manager;
        VtsVcdInjector.getInstance().getVtsVcdMonitor().registerCacheListener(this.mListener, screen);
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
                    VtsVcdBaseUpdateAbn.this.mState = cache.getTouchState();
                    VtsVcdBaseUpdateAbn.this.mKt = cache.getKt();
                    VtsVcdBaseUpdateAbn.this.mX = cache.getX();
                    VtsVcdBaseUpdateAbn.this.mY = cache.getY();
                    VtsVcdBaseUpdateAbn.this.mId = cache.getId();
                    VtsVcdBaseUpdateAbn.this.mFingers = cache.getPointNum();
                    int[] resetinfo = cache.getResetInfo();
                    int baseUpdateTimes = cache.getBaseUpdateTimes();
                    int baseErrBit = cache.getBaseError();
                    boolean z = true;
                    Boolean baseErr = Boolean.valueOf(((resetinfo[3] >> 5) & 1) == 0 && VtsVcdBaseUpdateAbn.this.mLastBaseUpdateTimes < baseUpdateTimes && VtsVcdBaseUpdateAbn.this.mLastBaseUpdateTimes != 0 && baseUpdateTimes != 0 && baseUpdateTimes - VtsVcdBaseUpdateAbn.this.mLastBaseUpdateTimes == 1 && baseErrBit == 0);
                    VtsVcdGoodixFwParam goodixFwParam = (VtsVcdGoodixFwParam) cache.getFwParam();
                    int i = 0;
                    while (true) {
                        if (i < 10) {
                            if (VtsVcdBaseUpdateAbn.this.mState[i] == 0) {
                                VtsVcdBaseUpdateAbn.this.mLastUp[i].mKt = VtsVcdBaseUpdateAbn.this.mKt;
                                VtsVcdBaseUpdateAbn.this.mLastUp[i].mId = VtsVcdBaseUpdateAbn.this.mId[i];
                                VtsVcdBaseUpdateAbn.this.mLastUp[i].mX = VtsVcdBaseUpdateAbn.this.mX[i];
                                VtsVcdBaseUpdateAbn.this.mLastUp[i].mY = VtsVcdBaseUpdateAbn.this.mY[i];
                                VtsVcdBaseUpdateAbn.this.mLastUp[i].mFingers = VtsVcdBaseUpdateAbn.this.mFingers;
                                if (z == baseErr.booleanValue()) {
                                    VtsVcdBaseUpdateAbn.this.mLastUpBaseErr = z;
                                    VtsVcdBaseUpdateAbn.this.mLastErrId = VtsVcdBaseUpdateAbn.this.mId[i];
                                    VtsVcdBaseUpdateAbn.this.mLastErrBaseUpdateTimes = VtsVcdBaseUpdateAbn.this.mLastBaseUpdateTimes;
                                    VtsVcdBaseUpdateAbn.this.mErrBaseUpdateTimes = baseUpdateTimes;
                                    VtsVcdBaseUpdateAbn.this.mDebugInfo = goodixFwParam.getDebugInfo();
                                }
                            } else if (VtsVcdBaseUpdateAbn.this.mState[i] == z) {
                                if (z == VtsVcdBaseUpdateAbn.this.mLastUpBaseErr && VtsVcdBaseUpdateAbn.this.mLastErrId == VtsVcdBaseUpdateAbn.this.mId[i]) {
                                    VtsVcdBaseUpdateAbn.this.mTx.putAll(VtsVcdBaseUpdateAbn.this.mVtsVcdManager.getSystemCommonInfo());
                                    VtsVcdBaseUpdateAbn.this.mTx.putAll(VtsVcdBaseUpdateAbn.this.mVtsVcdManager.getTouchCommonInfo(screen));
                                    VtsVcdBaseUpdateAbn.this.mTx.putAll(VtsVcdBaseUpdateAbn.this.mVtsVcdManager.getTouchCommonCacheInfo(screen));
                                    VtsVcdBaseUpdateAbn.this.mTx.put("UpPosition", String.valueOf(VtsVcdBaseUpdateAbn.this.mLastUp[i].mX) + VivoWmsFoldUiUtil.COMMA_SEPARATOR + String.valueOf(VtsVcdBaseUpdateAbn.this.mLastUp[i].mY));
                                    VtsVcdBaseUpdateAbn.this.mTx.put("TouchId", String.valueOf(VtsVcdBaseUpdateAbn.this.mId[i]));
                                    VtsVcdBaseUpdateAbn.this.mTx.put("UpDownDuration", String.valueOf(VtsVcdBaseUpdateAbn.this.mKt - VtsVcdBaseUpdateAbn.this.mLastUp[i].mKt));
                                    VtsVcdBaseUpdateAbn.this.mTx.put("Fingers", String.valueOf(VtsVcdBaseUpdateAbn.this.mFingers));
                                    VtsVcdBaseUpdateAbn.this.mTx.put("LastErrBaseUpdateTimes", String.valueOf(VtsVcdBaseUpdateAbn.this.mLastErrBaseUpdateTimes));
                                    VtsVcdBaseUpdateAbn.this.mTx.put("ErrBaseUpdateTimes", String.valueOf(VtsVcdBaseUpdateAbn.this.mErrBaseUpdateTimes));
                                    VtsVcdBaseUpdateAbn.this.mTx.put("BaseErrBit", String.valueOf(baseErrBit));
                                    VtsVcdBaseUpdateAbn.this.mTx.put("Ktime", String.valueOf(VtsVcdBaseUpdateAbn.this.mKt));
                                    VtsVcdBaseUpdateAbn.this.mTx.put("DebugInfoUp", Arrays.toString(VtsVcdBaseUpdateAbn.this.mDebugInfo));
                                    VtsVcdBaseUpdateAbn.this.mDebugInfo = null;
                                    VtsVcdBaseUpdateAbn.this.mTx.put("DebugInfoDown", Arrays.toString(goodixFwParam.getDebugInfo()));
                                    VtsVcdBaseUpdateAbn.this.mVtsVcdManager.triggerVtsEvent(VtsVcdBaseUpdateAbn.this.new VtsVcdEvent(System.currentTimeMillis(), 0L, VtsVcdBaseUpdateAbn.this.mTx));
                                    VtsVcdBaseUpdateAbn.this.mTx.clear();
                                    VtsVcdBaseUpdateAbn.this.mLastUpBaseErr = false;
                                    VtsVcdBaseUpdateAbn.this.mLastErrId = -1;
                                }
                            }
                            i++;
                            z = true;
                        }
                    }
                    VtsVcdBaseUpdateAbn.this.mLastBaseUpdateTimes = baseUpdateTimes;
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
