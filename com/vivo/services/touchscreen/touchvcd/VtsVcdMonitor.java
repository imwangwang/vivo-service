package com.vivo.services.touchscreen.touchvcd;

import android.os.Looper;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL1Cache;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL2Cache;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;

/* loaded from: classes.dex */
public class VtsVcdMonitor {
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    public static final int L2_CACHE_SIZE = 10;
    public static final int MAX_BUF_SIZE = 15;
    public static final int MAX_POINT_NUM = 10;
    private static final String TAG = "VtsVcdMonitor";
    public static final int VTS_NL_AGGREGATE_EVENT = 3002;
    public static final int VTS_NL_BASE_EVENT = 1002;
    public static final int VTS_NL_CHANNEL_EVENT = 1007;
    public static final int VTS_NL_COMMU_EVENT = 1006;
    public static final int VTS_NL_DIFF_JITTER_ABN_EVENT = 3005;
    public static final int VTS_NL_DISCREEN_INTERFERENCE_ABN_EVENT = 3004;
    public static final int VTS_NL_ELECTRICITY_ABN_EVENT = 3006;
    public static final int VTS_NL_FORWARD_EVENT = 3000;
    public static final int VTS_NL_FRAME_EVENT = 1001;
    public static final int VTS_NL_FW_PARA_EVENT = 1009;
    public static final int VTS_NL_FW_UPABN_EVENT = 1004;
    public static final int VTS_NL_HAND_EVENT = 1000;
    public static final int VTS_NL_JUMP_DIFF_DATA = 3007;
    public static final int VTS_NL_JUMP_EVENT = 1010;
    public static final int VTS_NL_K322_10028_EVENT = 3001;
    public static final int VTS_NL_MISC_BBKLOG_STATE = 5000;
    public static final int VTS_NL_RESET_EVENT = 1005;
    public static final int VTS_NL_RESET_INFO_EVENT = 3003;
    public static final int VTS_NL_SPECIAL_EVENT = 1008;
    public static final int VTS_NL_STATE_EVENT = 1003;
    public static final int VTS_NL_VCODE_CHANNEL_EVENT = 4002;
    public static final int VTS_NL_VCODE_CLICK_EVENT = 4003;
    public static final int VTS_NL_VCODE_DATATYPE_ERROR = 3013;
    public static final int VTS_NL_VCODE_DCLICK_MISIDENTIFY = 4022;
    public static final int VTS_NL_VCODE_EDGE_REJECT_FAIL = 4014;
    public static final int VTS_NL_VCODE_FIVE_MORE_TOUCH = 4017;
    public static final int VTS_NL_VCODE_GAME_TOUCH_INFO = 4021;
    public static final int VTS_NL_VCODE_GESTURE_SWITCH_COUNT = 4018;
    public static final int VTS_NL_VCODE_HANDLE_COST = 4016;
    public static final int VTS_NL_VCODE_HSYNC_EVENT = 4007;
    public static final int VTS_NL_VCODE_I2C_EVENT = 4001;
    public static final int VTS_NL_VCODE_IC_MODE_EVENT = 4008;
    public static final int VTS_NL_VCODE_INFO_EVENT = 4000;
    public static final int VTS_NL_VCODE_INPUT_METHED_CANCEL = 3011;
    public static final int VTS_NL_VCODE_INT_COSTTIME = 4009;
    public static final int VTS_NL_VCODE_LARGE_PRESS = 4010;
    public static final int VTS_NL_VCODE_LGM_DATA_REPORT = 3010;
    public static final int VTS_NL_VCODE_MAX = 4024;
    public static final int VTS_NL_VCODE_MULTI_TOUCH = 4011;
    public static final int VTS_NL_VCODE_NGPANNEL_EVENT = 4006;
    public static final int VTS_NL_VCODE_PRESS_AREA = 4012;
    public static final int VTS_NL_VCODE_PROX_EVENT = 4005;
    public static final int VTS_NL_VCODE_RESUME_TO_REPORT = 4015;
    public static final int VTS_NL_VCODE_SCLICK_COORD = 4023;
    public static final int VTS_NL_VCODE_SENSORTEST_RESULT = 4013;
    public static final int VTS_NL_VCODE_THP_NORMAL_DATA = 3012;
    public static final int VTS_NL_VCODE_TOUCH_HIGH_REPORT_DURATION = 4020;
    public static final int VTS_NL_VCODE_TOUCH_PALM_SILENCE = 4019;
    public static final int VTS_NL_VCODE_UNEXPECT_RESET_EVENT = 4004;
    public static final int VTS_NL_VCODE_VENDOR_CFG_REPORT = 3009;
    public static final int VTS_NL_WATER_DATA_STATE = 3008;
    public static final int VTS_SK_HAND_EVENT = 2000;
    public static final int VTS_SK_TEST_EVENT = 2001;
    public static final int VTS_STA_FINGER_MODE = 4;
    public static final int VTS_STA_GAME_BATTLE = 7;
    public static final int VTS_STA_GAME_HIGH_RATE = 6;
    public static final int VTS_STA_GAME_MODE = 3;
    public static final int VTS_STA_INPUT_METHOD = 5;
    public static final int VTS_STA_MAX = 8;
    public static final int VTS_STA_PROX_STATE = 2;
    public static final int VTS_STA_ROTATION = 1;
    public static final int VTS_STA_USB_CHARGE = 0;
    private VtsVcdTouchList<ArrayList<DispatchCache>> mListener;
    private int mScreenCount;
    private Timer mTimer;
    private VtsVcdTouchList<VtsVcdL1Cache> mVcdL1Cache;
    private VtsVcdTouchList<VtsVcdL2Cache> mVcdL2Cache;
    private VtsVcdTouchList<VtsVcdTouchList<VtsVcdL2Cache>> mVcdL2CacheList;
    private OutputStreamWriter mOut = null;
    private final Object mVcdL2CacheListLock = new Object();
    private final Object mVcdCacheLock = new Object();
    private final Object mLock = new Object();
    private Map<Integer, HandleEvent> mHandleEvent = new HashMap();

    public interface DispatchCache {
        void ReceiveMessage(int i, int i2, VtsVcdL1Cache vtsVcdL1Cache, VtsVcdL2Cache vtsVcdL2Cache);
    }

    public interface HandleEvent {
        void handleCurrentEvent(int i, int i2, ByteBuffer byteBuffer, VtsVcdL1Cache vtsVcdL1Cache, VtsVcdL2Cache vtsVcdL2Cache);
    }

    public VtsVcdMonitor(Looper looper, int count) {
        this.mScreenCount = count;
        this.mVcdL1Cache = new VtsVcdTouchList<>(this.mScreenCount);
        this.mVcdL2Cache = new VtsVcdTouchList<>(this.mScreenCount);
        this.mVcdL2CacheList = new VtsVcdTouchList<>(this.mScreenCount);
        this.mListener = new VtsVcdTouchList<>(this.mScreenCount);
        for (int i = 0; i < this.mScreenCount; i++) {
            this.mVcdL1Cache.add(VtsVcdL1Cache.obtain());
            this.mVcdL2Cache.add(VtsVcdL2Cache.obtain());
            this.mVcdL2CacheList.add(new VtsVcdTouchList<>(10));
            this.mListener.add(new ArrayList<>());
        }
        registerHandleEvent();
        this.mTimer = new Timer();
        this.mTimer.schedule(new VtsVcdCacheTimerTask(), VivoBackupCommonUtil.RETRY_BIND_INTERVAL, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
    }

    public class VtsVcdCacheTimerTask extends TimerTask {
        public VtsVcdCacheTimerTask() {
        }

        @Override // java.util.TimerTask, java.lang.Runnable
        public void run() {
            synchronized (VtsVcdMonitor.this.mVcdL2CacheListLock) {
                for (int i = 0; i < VtsVcdMonitor.this.mScreenCount; i++) {
                    if (((VtsVcdTouchList) VtsVcdMonitor.this.mVcdL2CacheList.get(i)).isFull()) {
                        ((VtsVcdL2Cache) ((VtsVcdTouchList) VtsVcdMonitor.this.mVcdL2CacheList.get(i)).get(0)).recycle();
                        ((VtsVcdTouchList) VtsVcdMonitor.this.mVcdL2CacheList.get(i)).remove(0);
                    }
                    synchronized (VtsVcdMonitor.this.mVcdCacheLock) {
                        ((VtsVcdTouchList) VtsVcdMonitor.this.mVcdL2CacheList.get(i)).add((VtsVcdL2Cache) VtsVcdMonitor.this.mVcdL2Cache.get(i));
                        VtsVcdMonitor.this.mVcdL2Cache.set(i, VtsVcdL2Cache.obtain());
                    }
                }
            }
        }
    }

    private void clear() {
        VLogd("clear");
        synchronized (this.mVcdL2CacheListLock) {
            for (int i = 0; i < this.mScreenCount; i++) {
                for (int j = 0; j < this.mVcdL2CacheList.get(i).size(); j++) {
                    this.mVcdL2CacheList.get(i).get(j).recycle();
                }
                this.mVcdL2CacheList.get(i).clear();
            }
        }
    }

    public void registerCacheListener(DispatchCache listener, int screen) {
        if (listener != null && !this.mListener.get(screen).contains(listener)) {
            this.mListener.get(screen).add(listener);
        }
    }

    public void unRegisterCacheListener(DispatchCache listener, int screen) {
        if (listener != null && this.mListener.get(screen).contains(listener)) {
            this.mListener.get(screen).remove(listener);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dispatchCurrentCache(int event, int screen, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
        ArrayList<DispatchCache> listeners = this.mListener.get(screen);
        if (listeners != null && !listeners.isEmpty()) {
            int size = listeners.size();
            for (int i = 0; i < size; i++) {
                DispatchCache element = listeners.get(i);
                element.ReceiveMessage(event, screen, vcdL1Cache, vcdL2Cache);
            }
        }
    }

    public class NlPointFrame implements HandleEvent {
        public NlPointFrame() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            int frameCount = response.getInt();
            for (int i = 0; i < frameCount; i++) {
                vcdL1Cache.fillPointFrame(response);
                vcdL2Cache.updateFirmwareInfo(vcdL1Cache);
                VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
                VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
            }
        }
    }

    public class NlDriverStatus implements HandleEvent {
        public NlDriverStatus() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.setDriverStatus(response);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class NlWorkState implements HandleEvent {
        public NlWorkState() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.setWorkState(response);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class NlFwUpdAbnormal implements HandleEvent {
        public NlFwUpdAbnormal() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.setFirmwareUpdateAbnormal(response);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class NlResetAbnormal implements HandleEvent {
        public NlResetAbnormal() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.setResetAbnormal(response);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class NlCommunicateAbnormal implements HandleEvent {
        public NlCommunicateAbnormal() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.setCommunicateAbnormal(response);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class NlChannelAbnormal implements HandleEvent {
        public NlChannelAbnormal() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.setChannelAbnormal(response);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class NlSpecialAction implements HandleEvent {
        public NlSpecialAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
        }
    }

    public class NlFwParam implements HandleEvent {
        public NlFwParam() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.fillFwParam(response);
            VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class NlResetInfoAction implements HandleEvent {
        public NlResetInfoAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.fillResetInfo(response);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class NlDiscreenInterfereenInfoAction implements HandleEvent {
        public NlDiscreenInterfereenInfoAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.fillDiscreenInterferenceInfo(response);
            VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
        }
    }

    public class NlDiffJitterInfoAction implements HandleEvent {
        public NlDiffJitterInfoAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.fillDiffJitterInfo(response);
            VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
        }
    }

    public class NlElectricityInfoAction implements HandleEvent {
        public NlElectricityInfoAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.fillElectricityInfo(response);
            VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
        }
    }

    public class NlJumpDiffDataAction implements HandleEvent {
        public NlJumpDiffDataAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (vcdL1Cache.fillDiffdata(event, response) == 204) {
                VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
            }
        }
    }

    public class NlJumpDiffStateDataAction implements HandleEvent {
        public NlJumpDiffStateDataAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (vcdL1Cache.fillWaterDiffStateData(event, response) == 204) {
                VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
            }
            VtsVcdMonitor.this.VLogi("in water_mode event: " + event);
        }
    }

    public class NlVendorCfgReportAction implements HandleEvent {
        public NlVendorCfgReportAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (vcdL1Cache.fillVendorCfgtData(event, response) == 204) {
                VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
            }
            VtsVcdMonitor.this.VLogi("in VTS_NL_VCODE_VENDOR_CFG_REPORT event: " + event);
        }
    }

    public class NlLgmDataReportAction implements HandleEvent {
        public NlLgmDataReportAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (vcdL1Cache.fillLgmData(event, response) == 204) {
                VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
            }
            VtsVcdMonitor.this.VLogi("in VTS_NL_VCODE_LGM_DATA_REPORT event: " + event);
        }
    }

    public class NlThpNormalDataAction implements HandleEvent {
        public NlThpNormalDataAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (vcdL1Cache.fillThpNormalData(event, response) == 204) {
                VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
            }
            VtsVcdMonitor.this.VLogi("in VTS_NL_VCODE_THP_NORMAL_DATA event: " + event);
        }
    }

    public class NlThpDataTypeErrorAction implements HandleEvent {
        public NlThpDataTypeErrorAction() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (vcdL1Cache.fillThpDateTypeErrorData(event, response) == 204) {
                VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
            }
            VtsVcdMonitor.this.VLogi("in VTS_NL_VCODE_DATATYPE_ERROR event: " + event);
        }
    }

    public class NlVcodeReport implements HandleEvent {
        public NlVcodeReport() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            CharBuffer charBuffer = Charset.forName("utf-8").decode(response);
            String info = VtsVcdMonitor.this.removeLastSpaceChar(charBuffer.toString());
            vcdL1Cache.fillVcodeParams(info);
            VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
        }
    }

    public class Nlk322_10028_Para implements HandleEvent {
        public Nlk322_10028_Para() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.fill_k322_10028_Data(response);
            VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class NlRejectPara implements HandleEvent {
        public NlRejectPara() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            vcdL1Cache.fillAggregateData(response);
            VtsVcdMonitor.this.dispatchCurrentCache(event, screen, vcdL1Cache, vcdL2Cache);
            VtsVcdMonitor.this.dumpFrameData(event, screen, vcdL1Cache, false);
        }
    }

    public class SkRejectParam implements HandleEvent {
        public SkRejectParam() {
        }

        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.HandleEvent
        public void handleCurrentEvent(int event, int screen, ByteBuffer response, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
        }
    }

    public void registerVcodeHandleEvent() {
        NlVcodeReport vcodeReport = new NlVcodeReport();
        for (int i = 4001; i < 4024; i++) {
            this.mHandleEvent.put(Integer.valueOf(i), vcodeReport);
        }
    }

    public void registerHandleEvent() {
        this.mHandleEvent.put(1001, new NlPointFrame());
        this.mHandleEvent.put(1002, new NlDriverStatus());
        this.mHandleEvent.put(1003, new NlWorkState());
        this.mHandleEvent.put(1004, new NlFwUpdAbnormal());
        this.mHandleEvent.put(1005, new NlResetAbnormal());
        this.mHandleEvent.put(1006, new NlCommunicateAbnormal());
        this.mHandleEvent.put(1007, new NlChannelAbnormal());
        this.mHandleEvent.put(1008, new NlSpecialAction());
        this.mHandleEvent.put(1009, new NlFwParam());
        registerVcodeHandleEvent();
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_K322_10028_EVENT), new Nlk322_10028_Para());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_AGGREGATE_EVENT), new NlRejectPara());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_RESET_INFO_EVENT), new NlResetInfoAction());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_DISCREEN_INTERFERENCE_ABN_EVENT), new NlDiscreenInterfereenInfoAction());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_DIFF_JITTER_ABN_EVENT), new NlDiffJitterInfoAction());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_ELECTRICITY_ABN_EVENT), new NlElectricityInfoAction());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_JUMP_DIFF_DATA), new NlJumpDiffDataAction());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_WATER_DATA_STATE), new NlJumpDiffStateDataAction());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_VCODE_VENDOR_CFG_REPORT), new NlVendorCfgReportAction());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_VCODE_LGM_DATA_REPORT), new NlLgmDataReportAction());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_VCODE_THP_NORMAL_DATA), new NlThpNormalDataAction());
        this.mHandleEvent.put(Integer.valueOf(VTS_NL_VCODE_DATATYPE_ERROR), new NlThpDataTypeErrorAction());
    }

    public void handleReceiveMessage(int event, Object obj) {
        ByteBuffer response = (ByteBuffer) obj;
        synchronized (this.mLock) {
            try {
                switch (event) {
                    case 1000:
                    case 2000:
                        CharBuffer charBuffer = Charset.forName("utf-8").decode(response);
                        String info = removeLastSpaceChar(charBuffer.toString());
                        if (event == 2000) {
                            VLogi("handle [ socket] shake event: " + event + ", info: " + info);
                        } else {
                            VLogi("handle [netlink] shake event: " + event + ", info: " + info);
                        }
                        break;
                    default:
                        if (event == 3000) {
                            Short len = Short.valueOf(response.getShort());
                            event = response.getInt();
                            VLogi("handle forward event: " + event + ", len: " + len);
                        }
                        Integer key = Integer.valueOf(event);
                        if (this.mHandleEvent.containsKey(key)) {
                            int screen = response.getInt();
                            synchronized (this.mVcdCacheLock) {
                                if (screen < 2) {
                                    VtsVcdL1Cache vcdL1Cache = this.mVcdL1Cache.get(screen);
                                    vcdL1Cache.setScreenType(screen);
                                    VtsVcdL2Cache vcdL2Cache = this.mVcdL2Cache.get(screen);
                                    this.mHandleEvent.get(key).handleCurrentEvent(event, screen, response, vcdL1Cache, vcdL2Cache);
                                    if (event == 1001 || event == 3004 || ((event >= 4001 && event < 4024) || event == 3005 || event == 3006 || event == 3008 || event == 3009 || event == 3010 || event == 3012 || event == 3013)) {
                                        vcdL1Cache.clear();
                                    }
                                }
                            }
                        } else {
                            VLogi("unexpected " + event + " do not handle!");
                        }
                        break;
                }
            } finally {
            }
        }
    }

    public void dumpFrameData(int event, int screen, VtsVcdL1Cache vcdL1Cache, boolean dump) {
        if (!dump || vcdL1Cache == null) {
            return;
        }
        VLogi("-----------------------------------------");
        switch (event) {
            case 1001:
                VLogi("x: " + ((Object) dumpCurrentValue(vcdL1Cache.getX(), false)));
                VLogi("y: " + ((Object) dumpCurrentValue(vcdL1Cache.getY(), false)));
                VLogi("wx: " + ((Object) dumpCurrentValue(vcdL1Cache.getWx(), false)));
                VLogi("wy: " + ((Object) dumpCurrentValue(vcdL1Cache.getWy(), false)));
                VLogi("id: " + ((Object) dumpCurrentValue(vcdL1Cache.getId(), false)));
                VLogi("state: " + ((Object) dumpCurrentValue(vcdL1Cache.getTouchState(), false)));
                VLogi("buf: " + vcdL1Cache.getWaterMode() + " " + vcdL1Cache.getNoiseValue() + " " + vcdL1Cache.getBaseError() + " " + vcdL1Cache.getLowTemperature() + " " + vcdL1Cache.getFrequency() + " " + vcdL1Cache.getCharging() + " " + vcdL1Cache.getFilterBox() + " " + vcdL1Cache.getBaseUpdateType() + " " + vcdL1Cache.getBaseUpdateTimes() + " " + vcdL1Cache.getNodeNums() + " " + vcdL1Cache.getFrameSize() + " " + vcdL1Cache.getDiffMax() + " " + vcdL1Cache.getDiffMin());
                VLogi("num: " + ((Object) dumpCurrentValue(vcdL1Cache.getPointNum(), false)));
                VLogi("kt: " + ((Object) dumpCurrentValue(vcdL1Cache.getKt(), false)));
                break;
            case 1002:
                VLogi("ic type: " + vcdL1Cache.getIcType());
                VLogi("lcm id: " + vcdL1Cache.getLcmId());
                VLogi("firmware version: 0x" + Long.toHexString(vcdL1Cache.getFirmVersion()));
                VLogi("screen count: " + ((int) vcdL1Cache.getScreenCount()));
                break;
            case 1003:
                VLogi(getStateName(vcdL1Cache.getStateId()) + ": " + ((int) vcdL1Cache.getStateVal()));
                break;
            case 1004:
                VLogi("firm update abn: " + vcdL1Cache.getFirmUpdateAbnormal());
                break;
            case 1005:
                VLogi("reset abnormal: " + vcdL1Cache.getAbnormalReset());
                break;
            case 1006:
                VLogi("commu abn: " + vcdL1Cache.getAbnormalCommu());
                break;
            case 1007:
                VLogi("channel broken: " + vcdL1Cache.getAbnormalChannel());
                break;
            case 1009:
                VLogi("fw param: " + vcdL1Cache.getWaterMode() + " " + vcdL1Cache.getNoiseValue() + " " + vcdL1Cache.getBaseError() + " " + vcdL1Cache.getLowTemperature() + " " + vcdL1Cache.getFrequency() + " " + vcdL1Cache.getCharging() + " " + vcdL1Cache.getFilterBox() + " " + vcdL1Cache.getBaseUpdateType() + " " + vcdL1Cache.getBaseUpdateTimes() + " " + vcdL1Cache.getNodeNums() + " " + vcdL1Cache.getFrameSize() + " " + vcdL1Cache.getDiffMax() + " " + vcdL1Cache.getDiffMin());
                break;
            case VTS_NL_K322_10028_EVENT /* 3001 */:
                VLogi("MoveLatency: " + vcdL1Cache.getMoveLatency());
                break;
            case VTS_NL_AGGREGATE_EVENT /* 3002 */:
                StringBuilder rjData = new StringBuilder();
                for (int i = 0; i < 17; i++) {
                    for (int j = 0; j < 8; j++) {
                        if (j == 7) {
                            rjData.append(vcdL1Cache.getRejectionData()[i][j]);
                        } else {
                            rjData.append(vcdL1Cache.getRejectionData()[i][j]).append("-");
                        }
                    }
                    VLogi("aggregate event for rejection:" + rjData.toString());
                    rjData.setLength(0);
                }
                break;
            case VTS_NL_RESET_INFO_EVENT /* 3003 */:
                StringBuilder reset_info = new StringBuilder();
                for (int i2 = 0; i2 < 8; i2++) {
                    reset_info.append(" " + vcdL1Cache.getResetInfo()[i2]);
                }
                VLogi("reset info:" + reset_info.toString());
                break;
        }
        VLogi("screen: " + screen);
    }

    private StringBuilder dumpCurrentValue(byte[] arg, boolean hex) {
        StringBuilder sb = new StringBuilder();
        for (byte b : arg) {
            if (hex) {
                sb.append(Integer.toHexString(b & UnsignedBytes.MAX_VALUE) + ", ");
            } else {
                sb.append(((int) b) + ", ");
            }
        }
        return sb;
    }

    private StringBuilder dumpCurrentValue(int[] arg, boolean hex) {
        StringBuilder sb = new StringBuilder();
        for (int b : arg) {
            if (hex) {
                sb.append(Integer.toHexString(b & (-1)) + ", ");
            } else {
                sb.append(b + ", ");
            }
        }
        return sb;
    }

    private StringBuilder dumpCurrentValue(long arg, boolean hex) {
        StringBuilder sb = new StringBuilder();
        if (hex) {
            sb.append(Long.toHexString(arg) + ", ");
        } else {
            sb.append(arg + ", ");
        }
        return sb;
    }

    private String getStateName(int state) {
        switch (state) {
            case 0:
                return "VTS_STA_USB_CHARGE";
            case 1:
                return "VTS_STA_ROTATION";
            case 2:
                return "VTS_STA_PROX_STATE";
            case 3:
                return "VTS_STA_GAME_MODE";
            case 4:
                return "VTS_STA_FINGER_MODE";
            case 5:
                return "VTS_STA_INPUT_METHOD";
            case 6:
                return "VTS_STA_GAME_HIGH_RATE";
            case 7:
                return "VTS_STA_GAME_BATTLE";
            default:
                return null;
        }
    }

    private void createLogFile() {
        try {
            File f = new File("/data/vts_netlink.txt");
            this.mOut = new OutputStreamWriter(new FileOutputStream(f, true));
        } catch (FileNotFoundException fnfe) {
            VLoge("error for create file: " + fnfe);
        }
    }

    private void WriteFrameDataToFile(VtsVcdL1Cache vcdL1Cache, boolean dump) {
        if (this.mOut != null && vcdL1Cache != null && dump) {
            try {
                this.mOut.append((CharSequence) ("x: " + ((Object) dumpCurrentValue(vcdL1Cache.getX(), false)) + "\r\n"));
                this.mOut.append((CharSequence) ("y: " + ((Object) dumpCurrentValue(vcdL1Cache.getY(), false)) + "\r\n"));
                this.mOut.append((CharSequence) ("wx: " + ((Object) dumpCurrentValue(vcdL1Cache.getWx(), false)) + "\r\n"));
                this.mOut.append((CharSequence) ("wy: " + ((Object) dumpCurrentValue(vcdL1Cache.getWy(), false)) + "\r\n"));
                this.mOut.append((CharSequence) ("id: " + ((Object) dumpCurrentValue(vcdL1Cache.getId(), false)) + "\r\n"));
                this.mOut.append((CharSequence) ("state: " + ((Object) dumpCurrentValue(vcdL1Cache.getTouchState(), false)) + "\r\n"));
                this.mOut.append((CharSequence) ("num: " + ((Object) dumpCurrentValue(vcdL1Cache.getPointNum(), false)) + "\r\n"));
                this.mOut.append((CharSequence) ("kt: " + ((Object) dumpCurrentValue(vcdL1Cache.getKt(), false)) + "\r\n"));
                return;
            } catch (IOException e) {
                VLoge("error for write fail" + e);
                return;
            }
        }
        VLoge("write fail");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String removeLastSpaceChar(String str) {
        try {
            if (!TextUtils.isEmpty(str)) {
                return str.trim();
            }
        } catch (Exception e) {
            VLoge(VLog.getStackTraceString(e));
        }
        return str;
    }

    public String getLcmId(int screenType) {
        String hexString;
        synchronized (this.mVcdCacheLock) {
            hexString = Long.toHexString(this.mVcdL1Cache.get(screenType).getLcmId());
        }
        return hexString;
    }

    public String getFirmwareVersion(int screenType) {
        String hexString;
        synchronized (this.mVcdCacheLock) {
            hexString = Long.toHexString(this.mVcdL1Cache.get(screenType).getFirmVersion());
        }
        return hexString;
    }

    public String getIcType(int screenType) {
        String string;
        synchronized (this.mVcdCacheLock) {
            string = Integer.toString(this.mVcdL1Cache.get(screenType).getIcType());
        }
        return string;
    }

    public String getFirmUpdateAbnormal(int screenType) {
        String string;
        synchronized (this.mVcdCacheLock) {
            string = Integer.toString(this.mVcdL1Cache.get(screenType).getFirmUpdateAbnormal());
        }
        return string;
    }

    public String getAbnormalReset(int screenType) {
        String string;
        synchronized (this.mVcdCacheLock) {
            string = Integer.toString(this.mVcdL1Cache.get(screenType).getAbnormalReset());
        }
        return string;
    }

    public String getAbnormalCommu(int screenType) {
        String string;
        synchronized (this.mVcdCacheLock) {
            string = Integer.toString(this.mVcdL1Cache.get(screenType).getAbnormalCommu());
        }
        return string;
    }

    public String getAbnormalChannel(int screenType) {
        String string;
        synchronized (this.mVcdCacheLock) {
            string = Integer.toString(this.mVcdL1Cache.get(screenType).getAbnormalChannel());
        }
        return string;
    }

    public String getRecentWaterModeTimes(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getWaterModeTimes());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
        }
    }

    public String getRecentWaterModeDuration(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getWaterModeDuration());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
        }
    }

    public String getRecentMaxNoiseGradeValue(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getMaxNoiseValue());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
        }
    }

    public String getRecentAverageNoiseGradeValue(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getAverageNoiseValue());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
        }
    }

    public String getRecentBaseUpdateErrorTimes(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getBaseErrorTimes());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
        }
    }

    public String getRecentFreqHoppingTimes(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getHoppingFrequencyTimes());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
        }
    }

    public String getRecentLowTemperaTimes(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getLowTemperatureTimes());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
        }
    }

    public String getRecentChargingDuration(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getChargingDuration());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
        }
    }

    public String getRecentNumOfFilterFrame(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getFilterBoxTimes());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
        }
    }

    public String getRecentBaseUpdateTimes(int screenType, int num) {
        synchronized (this.mVcdL2CacheListLock) {
            StringBuilder sb = new StringBuilder("}");
            if (num <= 0 || num > 10) {
                return null;
            }
            for (int i = 9; i >= 10 - num; i--) {
                try {
                    if (this.mVcdL2CacheList.get(screenType).get(i) == null) {
                        break;
                    }
                    sb.insert(0, VivoWmsFoldUiUtil.COMMA_SEPARATOR).insert(0, this.mVcdL2CacheList.get(screenType).get(i).getBaseUpdateTimes());
                } catch (Exception e) {
                }
            }
            sb.insert(0, "{");
            return sb.toString();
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
