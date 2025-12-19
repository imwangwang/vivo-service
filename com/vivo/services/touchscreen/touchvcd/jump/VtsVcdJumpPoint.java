package com.vivo.services.touchscreen.touchvcd.jump;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.touchscreen.TouchScreenHalInterface;
import com.vivo.services.touchscreen.touchvcd.AbsVtsVcdEvent;
import com.vivo.services.touchscreen.touchvcd.VtsVcdInjector;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.services.touchscreen.touchvcd.VtsVcdManager;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL1Cache;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL2Cache;
import java.util.HashMap;
import vendor.vivoservices.x.com.google.common.base.Ascii;

/* loaded from: classes.dex */
public class VtsVcdJumpPoint {
    private static final String ACTION_PACKAGE_TOUCH_EXCEPTION = "vivo.intent.action.touch_exception";
    private static final int EDGE_JUMP_POINT_COUNT_MAX = 1;
    private static final int MSG_FDU_REPORT = 2;
    private static final int MSG_JUMP_DIFF_DATA = 4;
    private static final int MSG_SN_REPORT = 3;
    private static final int MSG_START_REPORT = 1;
    private AutoTouchDetection atd;
    private Context mContext;
    private Handler mHandler;
    private VtsVcdManager mVtsVcdManager;
    private static String TAG = "VtsVcdJumpPoint";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private HashMap<String, String> mJumpPointInfo = new HashMap<>();
    private int autoTouchType = -1;
    private VtsVcdMonitor.DispatchCache mListener = new VtsVcdMonitor.DispatchCache() { // from class: com.vivo.services.touchscreen.touchvcd.jump.VtsVcdJumpPoint.1
        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.DispatchCache
        public void ReceiveMessage(int event, int screen, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (event != 1001 && event != 3007) {
                return;
            }
            VtsVcdL1Cache cache = VtsVcdL1Cache.obtain();
            cache.initialize(vcdL1Cache);
            Message msg = Message.obtain();
            if (event == 1001) {
                msg.what = 1;
                VtsVcdInjector.getInstance().getVtsVcdMonitor().dumpFrameData(1001, screen, cache, false);
            } else if (event == 3007) {
                msg.what = 4;
                vcdL1Cache.diffDataClear();
            }
            msg.obj = cache;
            msg.arg1 = screen;
            VtsVcdJumpPoint.this.mHandler.sendMessage(msg);
        }
    };

    public VtsVcdJumpPoint(Looper looper, VtsVcdManager manager, int screen) {
        this.mVtsVcdManager = null;
        this.mHandler = new WorkerHandler(looper);
        this.mVtsVcdManager = manager;
        VtsVcdInjector.getInstance().getVtsVcdMonitor().registerCacheListener(this.mListener, screen);
        this.atd = new AutoTouchDetection();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isScreenLocked(Context context) {
        KeyguardManager keyguardManager = (KeyguardManager) context.getSystemService("keyguard");
        if (keyguardManager != null) {
            return keyguardManager.isKeyguardLocked();
        }
        return false;
    }

    public class VtsFastDownUpEvent extends AbsVtsVcdEvent {
        public VtsFastDownUpEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsFastDownUpEvent, VtsVcdLabel.Label_Vcode_VtsFastDownUpEvent);
            putHashMap(info);
        }
    }

    public class VtsSingleNodeEvent extends AbsVtsVcdEvent {
        public VtsSingleNodeEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsSingleNodeEvent, VtsVcdLabel.Label_Vcode_VtsSingleNodeEvent);
            putHashMap(info);
        }
    }

    private class WorkerHandler extends Handler {
        public WorkerHandler(Looper looper) {
            super(looper);
        }

        private void sendJumpPonitBigdata(int touchType) {
            long currentTime = System.currentTimeMillis();
            if (touchType == 0) {
                VtsVcdJumpPoint.this.mVtsVcdManager.triggerVtsEvent(VtsVcdJumpPoint.this.new VtsFastDownUpEvent(currentTime, 0L, VtsVcdJumpPoint.this.mJumpPointInfo));
            } else if (touchType == 1) {
                VtsVcdJumpPoint.this.mVtsVcdManager.triggerVtsEvent(VtsVcdJumpPoint.this.new VtsSingleNodeEvent(currentTime, 0L, VtsVcdJumpPoint.this.mJumpPointInfo));
            } else {
                return;
            }
            Intent intent = new Intent(VtsVcdJumpPoint.ACTION_PACKAGE_TOUCH_EXCEPTION);
            intent.setFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
            intent.putExtra("touch_log_path", "/data/vendor/touchscreen/vtslog_f/");
            VtsVcdInjector.getInstance().getContext().sendBroadcast(intent);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            String str;
            int i;
            String str2 = "[\\r\\n]";
            VtsVcdL1Cache cache = (VtsVcdL1Cache) msg.obj;
            if (cache == null) {
            }
            int i2 = -1;
            switch (msg.what) {
                case 1:
                    int screen = msg.arg1;
                    if (VtsVcdJumpPoint.this.autoTouchType < 0) {
                        int[] x = cache.getX();
                        int i3 = 0;
                        while (i3 < 10) {
                            if (x[i3] != i2) {
                                VtsVcdJumpPoint.this.autoTouchType = VtsVcdJumpPoint.this.atd.autoTouchDetect(cache.getKt(), cache.getId()[i3], cache.getTouchState()[i3], x[i3], cache.getY()[i3], cache.getWx()[i3], 0, 0, cache.getDiffMax(), cache.getTouchType()[i3]);
                                if (VtsVcdJumpPoint.this.autoTouchType != i2) {
                                    int edgeJumpPointcount = VtsVcdJumpPoint.this.atd.getEdgeJumpPointCount(VtsVcdJumpPoint.this.autoTouchType);
                                    VtsVcdJumpPoint.this.VLogi("edgeJumpPointcount:" + edgeJumpPointcount);
                                    if (edgeJumpPointcount < 1) {
                                        String game_mode = "";
                                        String charging = "";
                                        String screen_state = VtsVcdJumpPoint.this.isScreenLocked(VtsVcdInjector.getInstance().getContext()) ? "1" : "0";
                                        try {
                                            game_mode = TouchScreenHalInterface.vtsSysFileRead(screen, "status/game_mode").replaceAll(str2, "");
                                            charging = TouchScreenHalInterface.vtsSysFileRead(screen, "status/charging").replaceAll(str2, "");
                                        } catch (Exception e) {
                                            VtsVcdJumpPoint.this.VLogi("vtsSysFileRead error");
                                        }
                                        StringBuilder sbuf = new StringBuilder();
                                        str = str2;
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("Ktime", VtsVcdJumpPoint.this.atd.getHistoryKt(VtsVcdJumpPoint.this.autoTouchType));
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("Action", VtsVcdJumpPoint.this.atd.getHistoryAction(VtsVcdJumpPoint.this.autoTouchType));
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("Id", VtsVcdJumpPoint.this.atd.getHistoryId(VtsVcdJumpPoint.this.autoTouchType));
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("XPosition", VtsVcdJumpPoint.this.atd.getHistoryX(VtsVcdJumpPoint.this.autoTouchType));
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("YPosition", VtsVcdJumpPoint.this.atd.getHistoryY(VtsVcdJumpPoint.this.autoTouchType));
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("Size", VtsVcdJumpPoint.this.atd.getHistorySize(VtsVcdJumpPoint.this.autoTouchType));
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("JumpPointTimes", VtsVcdJumpPoint.this.atd.getHistoryAutoTouchNum(VtsVcdJumpPoint.this.autoTouchType));
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("HistoricalTimes", "");
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put(VtsVcdManager.KEY_SMOOTH_COMMON_INFO.KEY_CONFIG_VERSION, "");
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("NumOfNodes", "");
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("SizeOfFrames", "");
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("GameMode", game_mode);
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("Charging", charging);
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("ScreenState", screen_state);
                                        VtsVcdJumpPoint.this.mJumpPointInfo.put("DiffMax", VtsVcdJumpPoint.this.atd.getHistoryDiffMax(VtsVcdJumpPoint.this.autoTouchType));
                                        VtsVcdJumpPoint.this.mJumpPointInfo.putAll(VtsVcdJumpPoint.this.mVtsVcdManager.getSystemCommonInfo());
                                        VtsVcdJumpPoint.this.mJumpPointInfo.putAll(VtsVcdJumpPoint.this.mVtsVcdManager.getTouchCommonInfo(screen));
                                        VtsVcdJumpPoint.this.mJumpPointInfo.putAll(VtsVcdJumpPoint.this.mVtsVcdManager.getTouchCommonCacheInfo(screen));
                                        System.currentTimeMillis();
                                        sbuf.append(VtsVcdJumpPoint.this.autoTouchType).append(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                        long currentTime = VtsVcdJumpPoint.this.atd.getLastDownKt();
                                        sbuf.append(currentTime).append(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                        sbuf.append(VtsVcdJumpPoint.this.atd.getHistoryX(VtsVcdJumpPoint.this.autoTouchType)).append(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                                        sbuf.append(VtsVcdJumpPoint.this.atd.getHistoryY(VtsVcdJumpPoint.this.autoTouchType));
                                        VtsVcdInjector.getInstance().getVtsVcdNetLink().sendEventToKernel(screen, 1010, sbuf.toString());
                                        VtsVcdJumpPoint.this.atd.historyDataClear(VtsVcdJumpPoint.this.autoTouchType);
                                        i = -1;
                                    } else {
                                        str = str2;
                                        VtsVcdJumpPoint.this.mJumpPointInfo.clear();
                                        VtsVcdJumpPoint.this.atd.historyDataClear(VtsVcdJumpPoint.this.autoTouchType);
                                        i = -1;
                                        VtsVcdJumpPoint.this.autoTouchType = -1;
                                    }
                                } else {
                                    str = str2;
                                    i = i2;
                                }
                            } else {
                                str = str2;
                                i = i2;
                            }
                            i3++;
                            i2 = i;
                            str2 = str;
                        }
                        cache.recycle();
                        break;
                    }
                    break;
                case 4:
                    VtsVcdJumpPoint.this.VLogi("autoTouchType:" + VtsVcdJumpPoint.this.autoTouchType);
                    if (cache.getDiffdata() != null) {
                        VtsVcdJumpPoint.this.mJumpPointInfo.put("Diffdata", VtsVcdJumpPoint.this.byte2Hex(cache.getDiffdata()));
                        System.currentTimeMillis();
                        if (VtsVcdJumpPoint.this.autoTouchType == 0) {
                            VtsVcdJumpPoint.this.mJumpPointInfo.put("UpDownDuration", "");
                            VtsVcdJumpPoint.this.mJumpPointInfo.put("DownUpDuration", "");
                        }
                    } else {
                        VtsVcdJumpPoint.this.VLogi("jumppoint no diff data!");
                    }
                    sendJumpPonitBigdata(VtsVcdJumpPoint.this.autoTouchType);
                    VtsVcdJumpPoint.this.mJumpPointInfo.clear();
                    VtsVcdJumpPoint.this.autoTouchType = -1;
                    break;
            }
        }
    }

    public String byte2Hex(byte[] bytes) {
        if (bytes == null) {
            VLogi("byte2Hex, bytes is null");
            return "";
        }
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            result.append("0123456789ABCDEF".charAt((b >> 4) & 15)).append("0123456789ABCDEF".charAt(b & Ascii.SI));
        }
        return result.toString();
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
