package com.vivo.services.touchscreen.touchvcd;

import android.app.ActivityManager;
import android.app.IVivoProcessObserver;
import android.content.ComponentName;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.touchscreen.touchvcd.base_abnormal.VtsVcdBaseUpdateAbn;
import com.vivo.services.touchscreen.touchvcd.jitter.VtsVcdSlidingJitter;
import com.vivo.services.touchscreen.touchvcd.jump.VtsVcdJumpPoint;
import com.vivo.services.touchscreen.touchvcd.latency.VtsVcdClickLatency;
import com.vivo.services.touchscreen.touchvcd.latency.VtsVcdDragLatency;
import com.vivo.services.touchscreen.touchvcd.rejection.VtsVcdTouchRejection;
import com.vivo.services.touchscreen.touchvcd.statistics.VtsVcdStatistics;
import com.vivo.vcodetransbase.EventTransfer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/* loaded from: classes.dex */
public class VtsVcdManager {
    private static final int MSG_CREATE_SUBEVENT = 1001;
    private static final int MSG_REPORT = 1000;
    private static final long ONE_DAY = 86400000;
    private static final long ONE_MINTUE = 60000;
    private static final int TOTAL_COUNT_PER_DAY = 50;
    private static final int TOTAL_COUNT_PER_MINUTE = 5;
    private static String mPkgName;
    private WorkerHandler mHandler;
    private Looper mLooper;
    private int mScreenCount;
    private VtsVcdTouchList<VtsVcdBaseUpdateAbn> mVtsVcdBaseUpdateAbn;
    private VtsVcdTouchList<VtsVcdClickLatency> mVtsVcdClickLatency;
    private VtsVcdTouchList<VtsVcdDragLatency> mVtsVcdDragLatency;
    private VtsVcdTouchList<VtsVcdJumpPoint> mVtsVcdJumpPoint;
    private VtsVcdTouchList<VtsVcdSlidingJitter> mVtsVcdSlidingJitter;
    private VtsVcdTouchList<VtsVcdStatistics> mVtsVcdStatistics;
    private VtsVcdTouchList<VtsVcdTouchRejection> mVtsVcdTouchRejection;
    private static String TAG = "VtsVcdManager";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    public static boolean sIsOverseas = "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    public static final String sSystemVersion = SystemProperties.get(LcmProperty.VIVO_PRODUCT_VERSION, "null");
    private String[] eventIdNoLimit = {VtsVcdLabel.LabelVcodeNgPannelEvent, VtsVcdLabel.LabelVcodeIcModeEvent, VtsVcdLabel.LabelVcodeVendorCfgReport, VtsVcdLabel.Label_Vcode_Lgm_Data_Report};
    public String[] GDPREventList = {VtsVcdLabel.LabelVcodeI2cEevent, VtsVcdLabel.LabelVcodeClickEvent, VtsVcdLabel.LabelVcodeUnexpectResetEvent, VtsVcdLabel.LabelVcodeNgPannelEvent, VtsVcdLabel.LabelVcodeGestureSwitchCount, VtsVcdLabel.LabelVcodeTouchHighReportDuration, VtsVcdLabel.Label_Vcode_VtsFastDownUpEvent, "K322|10043", VtsVcdLabel.LabelVcodeWaterModeToReport};
    private HashMap<String, VtsVcdTouchList<Long>> mInhibit = new HashMap<>();
    private IVivoProcessObserver mVivoProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.touchscreen.touchvcd.VtsVcdManager.1
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            if (foregroundActivities) {
                VtsVcdManager.mPkgName = packageName;
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };

    public static class KEY_SMOOTH_COMMON_INFO {
        public static final String KEY_CONFIG_VERSION = "ConfigVersion";
    }

    public static class KEY_SYSTEM_COMMON_INFO {
        public static final String KEY_CPU_LOAD = "CpuLoad";
        public static final String KEY_CURRENT_PKG = "CurrentPkg";
        public static final String KEY_FRAME_INSERT_SWITCH = "FrameInsertSwitch";
        public static final String KEY_FRAME_RATE = "FrameRate";
        public static final String KEY_NETWORK_DELAY = "NetworkDelay";
        public static final String KEY_PHONE_TEMPERATURE = "PhoneTemperature";
        public static final String KEY_SYSTEM_VERSION = "SystemVersion";
    }

    public static class KEY_TOUCH_COMMON_CACHE_INFO {
        public static final String KEY_AVERAGE_NOISE_GRADE_VALUE = "AverageNoiseGradeValue";
        public static final String KEY_BASE_UPDATE_ERROR_TIMES = "BaseUpdateErrorTimes";
        public static final String KEY_BASE_UPDATE_TIMES = "BaseUpdateTimes";
        public static final String KEY_CHARGING_DURATION = "ChargingDuration";
        public static final String KEY_FREQUENCY_HOPPING_TIMES = "FrequencyHoppingTimes";
        public static final String KEY_LOW_TEMPERATURE_TIMES = "LowTemperatureTimes";
        public static final String KEY_MAX_NOISE_GRADE_VALUE = "MaxNoiseGradeValue";
        public static final String KEY_NUM_OF_FILTER_FRAME = "NumOfFilterFrames";
        public static final String KEY_WATER_MODE_DURATION = "WaterModeDuration";
        public static final String KEY_WATER_MODE_TIMES = "WaterModetTimes";
    }

    public static class KEY_TOUCH_COMMON_INFO {
        public static final String KEY_FIRMWARE_UPDATE_STATUS = "FirmwareUpdateStatus";
        public static final String KEY_FIRMWARE_VERSION = "FirmwareVersion";
        public static final String KEY_IC_TYPE = "IcType";
        public static final String KEY_LCM_ID = "LcmId";
        public static final String KEY_SCREEN_TYPE = "ScreenType";
    }

    public static class KEY_TOUCH_HARDWARE_INFO {
        public static final String KEY_ABNORMAL_CHANNEL = "AbnormalChannel";
        public static final String KEY_ABNORMAL_COMMU = "AbnormalCommu";
        public static final String KEY_ABNORMAL_RESET = "AbnormalReset";
    }

    public VtsVcdManager(Looper looper, int count) {
        this.mScreenCount = count;
        this.mLooper = looper;
        this.mHandler = new WorkerHandler(this.mLooper);
        this.mHandler.sendMessage(this.mHandler.obtainMessage(1001, this));
        registerProcessObserver();
    }

    private class WorkerHandler extends Handler {
        public WorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) throws InterruptedException {
            switch (message.what) {
                case 1000:
                    EventInfoDetail id = (EventInfoDetail) message.obj;
                    if (id != null && id.getHashMap() != null && !id.getHashMap().isEmpty()) {
                        try {
                            if (!TextUtils.isEmpty(id.getVcodeLabel())) {
                                VtsVcdManager.this.printEventInfo(id.getEventName(), id.getHashMap(), false);
                                if (!VtsVcdManager.this.isInhibitSuccess(id.getVcodeLabel(), id.getStartTime()).booleanValue() || VtsVcdManager.DEBUG) {
                                    EventTransfer.getInstance().singleEvent(VtsVcdLabel.Module_Vcode_Vts, id.getVcodeLabel(), id.getStartTime(), id.getDuration(), id.getHashMap());
                                    Thread.sleep(100L);
                                    break;
                                }
                            }
                        } catch (Exception ex) {
                            VtsVcdManager.this.VLoge("singleEvent error: " + ex);
                        }
                    }
                    break;
                case 1001:
                    VtsVcdManager manager = (VtsVcdManager) message.obj;
                    VtsVcdManager.this.mVtsVcdJumpPoint = new VtsVcdTouchList(VtsVcdManager.this.mScreenCount);
                    VtsVcdManager.this.mVtsVcdBaseUpdateAbn = new VtsVcdTouchList(VtsVcdManager.this.mScreenCount);
                    VtsVcdManager.this.mVtsVcdStatistics = new VtsVcdTouchList(VtsVcdManager.this.mScreenCount);
                    VtsVcdManager.this.mVtsVcdSlidingJitter = new VtsVcdTouchList(VtsVcdManager.this.mScreenCount);
                    VtsVcdManager.this.mVtsVcdClickLatency = new VtsVcdTouchList(VtsVcdManager.this.mScreenCount);
                    VtsVcdManager.this.mVtsVcdDragLatency = new VtsVcdTouchList(VtsVcdManager.this.mScreenCount);
                    VtsVcdManager.this.mVtsVcdTouchRejection = new VtsVcdTouchList(VtsVcdManager.this.mScreenCount);
                    for (int i = 0; i < VtsVcdManager.this.mScreenCount; i++) {
                        VtsVcdManager.this.mVtsVcdJumpPoint.add(new VtsVcdJumpPoint(VtsVcdManager.this.mLooper, manager, i));
                        VtsVcdManager.this.mVtsVcdBaseUpdateAbn.add(new VtsVcdBaseUpdateAbn(VtsVcdManager.this.mLooper, manager, i));
                        VtsVcdManager.this.mVtsVcdStatistics.add(new VtsVcdStatistics(VtsVcdManager.this.mLooper, manager, i));
                        VtsVcdManager.this.mVtsVcdSlidingJitter.add(new VtsVcdSlidingJitter(VtsVcdManager.this.mLooper, manager, i));
                        VtsVcdManager.this.mVtsVcdClickLatency.add(new VtsVcdClickLatency(VtsVcdManager.this.mLooper, manager, i));
                        VtsVcdManager.this.mVtsVcdDragLatency.add(new VtsVcdDragLatency(VtsVcdManager.this.mLooper, manager, i));
                        VtsVcdManager.this.mVtsVcdTouchRejection.add(new VtsVcdTouchRejection(VtsVcdManager.this.mLooper, manager, i));
                    }
                    break;
            }
        }
    }

    public int getScreenCount() {
        return this.mScreenCount;
    }

    public VtsVcdJumpPoint getVtsVcdJumpPoint(int screen) {
        return this.mVtsVcdJumpPoint.get(screen);
    }

    public VtsVcdBaseUpdateAbn getVtsVcdBaseUpdateAbn(int screen) {
        return this.mVtsVcdBaseUpdateAbn.get(screen);
    }

    public VtsVcdStatistics getVtsVcdStatistics(int screen) {
        if (this.mVtsVcdStatistics == null || this.mVtsVcdStatistics.size() == 0) {
            return null;
        }
        return this.mVtsVcdStatistics.get(screen);
    }

    public VtsVcdSlidingJitter getVtsVcdSlidingJitter(int screen) {
        return this.mVtsVcdSlidingJitter.get(screen);
    }

    public VtsVcdClickLatency getVtsVcdClickLatency(int screen) {
        return this.mVtsVcdClickLatency.get(screen);
    }

    public VtsVcdDragLatency getVtsVcdDragLatency(int screen) {
        return this.mVtsVcdDragLatency.get(screen);
    }

    public VtsVcdTouchRejection getVtsVcdTouchRejection(int screen) {
        return this.mVtsVcdTouchRejection.get(screen);
    }

    public HashMap<String, String> getSystemCommonInfo() {
        return getSystemCommonInfo(null);
    }

    public HashMap<String, String> getSystemCommonInfo(String prefix) {
        HashMap<String, String> eventDetail = new HashMap<>();
        if (prefix == null) {
            prefix = "";
        }
        try {
            eventDetail.put(prefix + KEY_SYSTEM_COMMON_INFO.KEY_CURRENT_PKG, getCurrentPkg());
            eventDetail.put(prefix + KEY_SYSTEM_COMMON_INFO.KEY_SYSTEM_VERSION, getSystemVersion());
        } catch (Exception e) {
            VLoge("getSystemCommonInfo exception:" + e);
        }
        return eventDetail;
    }

    public HashMap<String, String> getTouchCommonInfo(int screenType) {
        return getTouchCommonInfo(null, screenType);
    }

    public HashMap<String, String> getTouchCommonInfo(String prefix, int screenType) {
        HashMap<String, String> eventDetail = new HashMap<>();
        if (prefix == null) {
            prefix = "";
        }
        try {
            eventDetail.put(prefix + KEY_TOUCH_COMMON_INFO.KEY_SCREEN_TYPE, Integer.toString(screenType));
            eventDetail.put(prefix + KEY_TOUCH_COMMON_INFO.KEY_LCM_ID, getLcmId(screenType));
            eventDetail.put(prefix + KEY_TOUCH_COMMON_INFO.KEY_FIRMWARE_VERSION, getFirmwareVersion(screenType));
        } catch (Exception e) {
            VLoge("getTouchCommonInfo exception:" + e);
        }
        return eventDetail;
    }

    public HashMap<String, String> getSmoothCommonInfo() {
        return getSmoothCommonInfo(null);
    }

    public HashMap<String, String> getSmoothCommonInfo(String prefix) {
        HashMap<String, String> eventDetail = new HashMap<>();
        if (prefix == null) {
            prefix = "";
        }
        try {
            eventDetail.put(prefix + KEY_SMOOTH_COMMON_INFO.KEY_CONFIG_VERSION, getConfigVersion());
        } catch (Exception e) {
            VLoge("getSmoothCommonInfo exception:" + e);
        }
        return eventDetail;
    }

    public HashMap<String, String> getTouchHardwareInfo(int screenType) {
        return getTouchHardwareInfo(null, screenType);
    }

    public HashMap<String, String> getTouchHardwareInfo(String prefix, int screenType) {
        HashMap<String, String> eventDetail = new HashMap<>();
        if (prefix == null) {
            prefix = "";
        }
        try {
            eventDetail.put(prefix + KEY_TOUCH_HARDWARE_INFO.KEY_ABNORMAL_RESET, getAbnormalReset(screenType));
            eventDetail.put(prefix + KEY_TOUCH_HARDWARE_INFO.KEY_ABNORMAL_COMMU, getAbnormalCommu(screenType));
            eventDetail.put(prefix + KEY_TOUCH_HARDWARE_INFO.KEY_ABNORMAL_CHANNEL, getAbnormalChannel(screenType));
        } catch (Exception e) {
            VLoge("getTouchHardwareInfo exception:" + e);
        }
        return eventDetail;
    }

    public HashMap<String, String> getTouchCommonCacheInfo(int screenType) {
        return getTouchCommonCacheInfo(null, screenType);
    }

    public HashMap<String, String> getTouchCommonCacheInfo(String prefix, int screenType) {
        HashMap<String, String> eventDetail = new HashMap<>();
        if (prefix == null) {
            prefix = "";
        }
        try {
            eventDetail.put(prefix + "WaterMode", getRecentWaterModeTimes(screenType));
            eventDetail.put(prefix + "NoiseGrade", getRecentMaxNoiseGradeValue(screenType));
            eventDetail.put(prefix + KEY_TOUCH_COMMON_CACHE_INFO.KEY_BASE_UPDATE_ERROR_TIMES, getRecentBaseUpdateErrorTimes(screenType));
            eventDetail.put(prefix + KEY_TOUCH_COMMON_CACHE_INFO.KEY_LOW_TEMPERATURE_TIMES, getRecentLowTemperaTimes(screenType));
            eventDetail.put(prefix + KEY_TOUCH_COMMON_CACHE_INFO.KEY_FREQUENCY_HOPPING_TIMES, getRecentFreqHoppingTimes(screenType));
            eventDetail.put(prefix + KEY_TOUCH_COMMON_CACHE_INFO.KEY_CHARGING_DURATION, getRecentChargingDuration(screenType));
            eventDetail.put(prefix + KEY_TOUCH_COMMON_CACHE_INFO.KEY_NUM_OF_FILTER_FRAME, getRecentNumOfFilterFrame(screenType));
            eventDetail.put(prefix + KEY_TOUCH_COMMON_CACHE_INFO.KEY_BASE_UPDATE_TIMES, getRecentBaseUpdateTimes(screenType));
        } catch (Exception e) {
            VLoge("getTouchCommonCacheInfo exception:" + e);
        }
        return eventDetail;
    }

    public String getCurrentFrameRate() {
        return "";
    }

    public String getCurrentPhoneTempera() {
        return "";
    }

    public String getNetworkDelay() {
        return "";
    }

    public String getCpuLoad() {
        return "";
    }

    public String getFrameInsertSwitch() {
        return "";
    }

    public String getCurrentPkg() {
        return mPkgName;
    }

    public String getSystemVersion() {
        return sSystemVersion;
    }

    public String getLcmId(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getLcmId(screenType);
        } catch (Exception e) {
            VLoge("getLcmId error: " + e);
            return "";
        }
    }

    public String getFirmwareVersion(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getFirmwareVersion(screenType);
        } catch (Exception e) {
            VLoge("getFirmwareVersion error: " + e);
            return "";
        }
    }

    public String getIcType(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getIcType(screenType);
        } catch (Exception e) {
            VLoge("getIcType error: " + e);
            return "";
        }
    }

    public String getFirmUpdateAbnormal(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getFirmUpdateAbnormal(screenType);
        } catch (Exception e) {
            VLoge("getFirmUpdateAbnormal error: " + e);
            return "";
        }
    }

    public String getConfigVersion() {
        return "";
    }

    public String getAbnormalReset(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getAbnormalReset(screenType);
        } catch (Exception e) {
            VLoge("getAbnormalReset error: " + e);
            return "";
        }
    }

    public String getAbnormalCommu(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getAbnormalCommu(screenType);
        } catch (Exception e) {
            VLoge("getAbnormalCommu error: " + e);
            return "";
        }
    }

    public String getAbnormalChannel(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getAbnormalChannel(screenType);
        } catch (Exception e) {
            VLoge("getAbnormalChannel error: " + e);
            return "";
        }
    }

    public String getRecentWaterModeTimes(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentWaterModeTimes(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentWaterModeTimes error: " + e);
            return "";
        }
    }

    public String getRecentWaterModeDuration(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentWaterModeDuration(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentWaterModeDuration error: " + e);
            return "";
        }
    }

    public String getRecentMaxNoiseGradeValue(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentMaxNoiseGradeValue(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentMaxNoiseGradeValue error: " + e);
            return "";
        }
    }

    public String getRecentAverageNoiseGradeValue(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentAverageNoiseGradeValue(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentAverageNoiseGradeValue error: " + e);
            return "";
        }
    }

    public String getRecentBaseUpdateErrorTimes(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentBaseUpdateErrorTimes(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentBaseUpdateErrorTimes error: " + e);
            return "";
        }
    }

    public String getRecentLowTemperaTimes(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentLowTemperaTimes(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentLowTemperaTimes error: " + e);
            return "";
        }
    }

    public String getRecentFreqHoppingTimes(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentFreqHoppingTimes(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentFreqHoppingTimes error: " + e);
            return "";
        }
    }

    public String getRecentChargingDuration(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentChargingDuration(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentChargingDuration error: " + e);
            return "";
        }
    }

    public String getRecentNumOfFilterFrame(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentNumOfFilterFrame(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentNumOfFilterFrame error: " + e);
            return "";
        }
    }

    public String getRecentBaseUpdateTimes(int screenType) {
        try {
            return VtsVcdInjector.getInstance().getVtsVcdMonitor().getRecentBaseUpdateTimes(screenType, 10);
        } catch (Exception e) {
            VLoge("getRecentBaseUpdateTimes error: " + e);
            return "";
        }
    }

    private void toString(HashMap<String, String> data) {
        StringBuffer sbuf = new StringBuffer("reportVcode:");
        for (Map.Entry entry : data.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            sbuf.append("[" + key + VivoWmsFoldUiUtil.COLON_SEPARATOR + value + "] ");
            sbuf.append("[").append(key).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(value).append("] ");
        }
        VLogi(sbuf.toString());
    }

    public void triggerVtsEvent(AbsVtsVcdEvent event) {
        if (event != null && this.mHandler != null) {
            HashMap<String, String> hashmap = new HashMap<>(event.getHashMap());
            hashmap.put("uuid", UUID.randomUUID().toString());
            EventInfoDetail id = new EventInfoDetail(event, hashmap);
            Message msg = this.mHandler.obtainMessage(1000, id);
            this.mHandler.sendMessage(msg);
        }
    }

    private class EventInfoDetail {
        private long mDuration;
        private String mEventName;
        private HashMap<String, String> mHashMap;
        private long mStartTime;
        private String mVcodeLabel;

        public EventInfoDetail(AbsVtsVcdEvent event, HashMap<String, String> hashmap) {
            this.mEventName = event.getEventName();
            this.mVcodeLabel = event.getVcodeLabel();
            this.mStartTime = event.getStartTime();
            this.mDuration = event.getDuration();
            this.mHashMap = hashmap;
        }

        public String getEventName() {
            return this.mEventName;
        }

        public String getVcodeLabel() {
            return this.mVcodeLabel;
        }

        public long getStartTime() {
            return this.mStartTime;
        }

        public long getDuration() {
            return this.mDuration;
        }

        public HashMap<String, String> getHashMap() {
            return this.mHashMap;
        }
    }

    public static String getTimeStr(long time) {
        SimpleDateFormat SDF = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        return SDF.format(new Date(time));
    }

    private Boolean isEventNoLimit(String event) {
        for (String str : this.eventIdNoLimit) {
            if (str == event) {
                return true;
            }
        }
        return false;
    }

    public Boolean isInhibitSuccess(String vcodeLabel, long timestamp) {
        if (isEventNoLimit(vcodeLabel).booleanValue()) {
            return false;
        }
        if (!this.mInhibit.containsKey(vcodeLabel)) {
            VtsVcdTouchList<Long> timeList = new VtsVcdTouchList<>(50);
            timeList.add(Long.valueOf(timestamp));
            this.mInhibit.put(vcodeLabel, timeList);
        } else {
            VtsVcdTouchList<Long> timeList2 = this.mInhibit.get(vcodeLabel);
            if (!timeList2.isFull()) {
                timeList2.add(Long.valueOf(timestamp));
                if (timeList2.size() > 5) {
                    long timeInterval = timestamp - timeList2.get((timeList2.size() - 5) - 1).longValue();
                    if (timeInterval <= 60000) {
                        return true;
                    }
                }
            } else {
                long timeInterval2 = timestamp - timeList2.get(0).longValue();
                if (timeInterval2 > 86400000) {
                    timeList2.clear();
                }
                return true;
            }
        }
        return false;
    }

    public void printEventInfo(String eventName, HashMap<String, String> info, boolean dump) {
        if (!dump || info == null || info.isEmpty()) {
            return;
        }
        StringBuffer sb = new StringBuffer();
        for (Map.Entry entry : info.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            sb.append(eventName).append(": [").append(key).append("]: [").append(value).append("]\n");
        }
        VLogi("-----------------------------------------------------------------------------------");
        VLogi(sb.toString());
    }

    public void registerProcessObserver() {
        try {
            ActivityManager.getService().registerVivoProcessObserver(this.mVivoProcessObserver, 1);
        } catch (Exception e) {
            VLoge("register vivoProcessObserver failed " + e);
        }
    }

    public boolean isReportValid(String eventId) {
        return true;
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
