package com.android.server.display.common.utils;

import android.app.AlarmManager;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.vcodetransbase.EventTransfer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.UUID;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoLcmEventTransferUtils implements AlarmManager.OnAlarmListener {
    private static final int DAY_IN_MILLIS = 86400000;
    private static final int ET_ACC = 10;
    public static final String ET_EVENT_ID_ACC = "F497|10010";
    public static final String ET_EVENT_ID_LCD_SRE = "F497|10005";
    public static final String ET_EVENT_ID_MTK_DRE_EN = "F497|10007";
    public static final String ET_EVENT_ID_OLED_HBM = "F497|10001";
    public static final String ET_EVENT_ID_OLED_HBM_1 = "F497|10002";
    public static final String ET_EVENT_ID_OLED_ORE = "F497|10003";
    public static final String ET_EVENT_ID_OLED_ORE_1 = "F497|10004";
    public static final String ET_EVENT_ID_QCOM_LTM = "F497|10006";
    public static final String ET_EVENT_ID_SENSOR_CCT = "F497|10012";
    public static final int ET_LCD_SRE = 5;
    public static final String ET_MODULE_ID = "F497";
    private static final int ET_MTK_DRE_EN = 7;
    public static final int ET_OLED_HBM = 1;
    public static final int ET_OLED_HBM_1 = 2;
    public static final int ET_OLED_ORE = 3;
    public static final int ET_OLED_ORE_1 = 4;
    public static final int ET_QCOM_LTM = 6;
    private static final int ET_SENSOR_CCT = 12;
    public static final String SENSOR_CCT_KEY = "sensor_cct_key";
    private static final String TAG = "VivoLcmEventTransferUtils";
    private static volatile VivoLcmEventTransferUtils sEventTransferUtils;
    private AlarmManager mAlarmManager;
    private EtHandler mEtHandler;
    private HandlerThread mEtThread;
    private EventTransfer mLcmEventTransfer;
    public volatile long[] mLevelSumTime;
    private int mMaxAutoCctLevel = 0;
    private long mLastAlarmTime = 0;
    private long mLastAccLevelStartTime = 0;
    private long mLastSensorCCTTime = 0;
    private boolean mLastAccActivated = false;
    private StringBuilder mAccOpenEyecareList = new StringBuilder();
    private StringBuilder mAccCloseEyecareList = new StringBuilder();

    private VivoLcmEventTransferUtils() {
        this.mLcmEventTransfer = null;
        if (this.mEtHandler == null) {
            this.mEtThread = new HandlerThread("VivoLcmEventTransfer");
            if (this.mEtThread != null) {
                this.mEtThread.start();
                this.mEtHandler = new EtHandler(this.mEtThread.getLooper());
            }
        }
        this.mLcmEventTransfer = EventTransfer.getInstance();
    }

    public static synchronized VivoLcmEventTransferUtils getInstance() {
        if (sEventTransferUtils == null) {
            sEventTransferUtils = new VivoLcmEventTransferUtils();
        }
        return sEventTransferUtils;
    }

    public void initAutoCctEventTransfer(int maxlevel, Context context) {
        this.mMaxAutoCctLevel = maxlevel;
        this.mLevelSumTime = new long[maxlevel * 2];
        this.mAlarmManager = (AlarmManager) context.getSystemService("alarm");
    }

    public synchronized void setAccState(Boolean activated) {
        if (activated.booleanValue()) {
            long currentTime = System.currentTimeMillis();
            if (this.mLastAlarmTime == 0 || currentTime - this.mLastAlarmTime > 86400000) {
                this.mLastAlarmTime = currentTime;
                this.mEtHandler.post(new Runnable() { // from class: com.android.server.display.common.utils.VivoLcmEventTransferUtils.1
                    @Override // java.lang.Runnable
                    public void run() {
                        if (VivoLcmEventTransferUtils.this.mAlarmManager != null) {
                            VivoLcmEventTransferUtils.this.mAlarmManager.set(1, VivoLcmEventTransferUtils.this.mLastAlarmTime + 86400000, VivoLcmEventTransferUtils.TAG, VivoLcmEventTransferUtils.sEventTransferUtils, null);
                        }
                    }
                });
            }
            this.mLastSensorCCTTime = 0L;
        }
        this.mLastAccActivated = activated.booleanValue();
    }

    public synchronized void updateETdataForAcc(Boolean accActivated, Boolean nightDisplayActivated, int level) {
        if (this.mLastAccLevelStartTime == 0) {
            this.mLastAccLevelStartTime = System.currentTimeMillis();
        } else if (level >= 0 && level < this.mMaxAutoCctLevel) {
            long currentTime = System.currentTimeMillis();
            if (currentTime > this.mLastAccLevelStartTime) {
                int index = nightDisplayActivated.booleanValue() ? this.mMaxAutoCctLevel + level : level;
                long[] jArr = this.mLevelSumTime;
                jArr[index] = jArr[index] + (currentTime - this.mLastAccLevelStartTime);
                this.mLastAccLevelStartTime = currentTime;
            }
            if (!accActivated.booleanValue()) {
                this.mLastAccLevelStartTime = 0L;
            }
        }
    }

    @Override // android.app.AlarmManager.OnAlarmListener
    public synchronized void onAlarm() {
        this.mLastAlarmTime = System.currentTimeMillis();
        VSlog.d(TAG, "EventTransferHandler  onAlarm");
        sendAccMsg();
        if (this.mLastAccActivated && this.mAlarmManager != null) {
            this.mAlarmManager.set(1, this.mLastAlarmTime + 86400000, TAG, this, null);
        }
    }

    private synchronized void sendAccMsg() {
        this.mAccOpenEyecareList.setLength(0);
        this.mAccCloseEyecareList.setLength(0);
        for (int i = 0; i < this.mMaxAutoCctLevel; i++) {
            this.mAccOpenEyecareList.append("{\"gear\":\"").append(i).append("\",\"show_time\":\"").append(this.mLevelSumTime[this.mMaxAutoCctLevel + i]).append("\"}");
            this.mAccCloseEyecareList.append("{\"gear\":\"").append(i).append("\",\"show_time\":\"").append(this.mLevelSumTime[i]).append("\"}");
            this.mLevelSumTime[this.mMaxAutoCctLevel + i] = 0;
            this.mLevelSumTime[i] = 0;
            if (i != this.mMaxAutoCctLevel - 1) {
                this.mAccOpenEyecareList.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                this.mAccCloseEyecareList.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        Message msg = this.mEtHandler.obtainMessage();
        msg.what = 10;
        this.mEtHandler.sendMessage(msg);
    }

    public void send(int what, long startTime, long duration, int level) {
        Message msg = this.mEtHandler.obtainMessage();
        msg.what = what;
        msg.obj = new LcmEtInfo(startTime, duration, level);
        this.mEtHandler.sendMessage(msg);
    }

    public void send(int what, long startTime, long duration) {
        Message msg = this.mEtHandler.obtainMessage();
        msg.what = what;
        msg.obj = new LcmEtInfo(startTime, duration);
        this.mEtHandler.sendMessage(msg);
    }

    public void sendSensorCCT(String[] sensorCCT) {
        Message msg = this.mEtHandler.obtainMessage();
        msg.what = 12;
        Bundle bundle = new Bundle();
        bundle.putStringArray(SENSOR_CCT_KEY, sensorCCT);
        msg.setData(bundle);
        this.mEtHandler.sendMessage(msg);
    }

    public static void destroy() {
        if (sEventTransferUtils != null) {
            if (sEventTransferUtils.mEtThread != null) {
                sEventTransferUtils.mEtThread.quitSafely();
                try {
                    sEventTransferUtils.mEtThread.join();
                } catch (InterruptedException e) {
                    VSlog.e(TAG, "InterruptedException:", e);
                }
                sEventTransferUtils.mEtThread = null;
            }
            sEventTransferUtils = null;
        }
    }

    class EtHandler extends Handler {
        public EtHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (VivoLcmEventTransferUtils.this.mLcmEventTransfer != null) {
                LcmEtInfo info = (LcmEtInfo) msg.obj;
                HashMap<String, String> map = new HashMap<>();
                switch (msg.what) {
                    case 1:
                        map.put("uuid", UUID.randomUUID().toString());
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME, String.valueOf(info.mStartTime));
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.ENDTIME, String.valueOf(info.mStartTime + info.mDuration));
                        map.put("strength_level", String.valueOf(info.mLevel));
                        VivoLcmEventTransferUtils.this.mLcmEventTransfer.singleEvent(VivoLcmEventTransferUtils.ET_MODULE_ID, VivoLcmEventTransferUtils.ET_EVENT_ID_OLED_HBM, info.mStartTime, info.mDuration, map);
                        VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler  ET_OLED_HBM   " + info.mStartTime + " " + info.mDuration);
                        break;
                    case 2:
                        map.put("uuid", UUID.randomUUID().toString());
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME, String.valueOf(info.mStartTime));
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.ENDTIME, String.valueOf(info.mStartTime + info.mDuration));
                        map.put("strength_level", String.valueOf(info.mLevel));
                        VivoLcmEventTransferUtils.this.mLcmEventTransfer.singleEvent(VivoLcmEventTransferUtils.ET_MODULE_ID, VivoLcmEventTransferUtils.ET_EVENT_ID_OLED_HBM_1, info.mStartTime, info.mDuration, map);
                        VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler  ET_OLED_HBM_1  " + info.mStartTime + " " + info.mDuration);
                        break;
                    case 3:
                        map.put("uuid", UUID.randomUUID().toString());
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME, String.valueOf(info.mStartTime));
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.ENDTIME, String.valueOf(info.mStartTime + info.mDuration));
                        map.put("strength_level", String.valueOf(info.mLevel));
                        VivoLcmEventTransferUtils.this.mLcmEventTransfer.singleEvent(VivoLcmEventTransferUtils.ET_MODULE_ID, VivoLcmEventTransferUtils.ET_EVENT_ID_OLED_ORE, info.mStartTime, info.mDuration, map);
                        VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler  ET_OLED_ORE  " + info.mStartTime + " " + info.mDuration + " " + info.mLevel);
                        break;
                    case 4:
                        map.put("uuid", UUID.randomUUID().toString());
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME, String.valueOf(info.mStartTime));
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.ENDTIME, String.valueOf(info.mStartTime + info.mDuration));
                        map.put("strength_level", String.valueOf(info.mLevel));
                        VivoLcmEventTransferUtils.this.mLcmEventTransfer.singleEvent(VivoLcmEventTransferUtils.ET_MODULE_ID, VivoLcmEventTransferUtils.ET_EVENT_ID_OLED_ORE_1, info.mStartTime, info.mDuration, map);
                        VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler  ET_OLED_ORE_1  " + info.mStartTime + " " + info.mDuration);
                        break;
                    case 5:
                        map.put("uuid", UUID.randomUUID().toString());
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME, String.valueOf(info.mStartTime));
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.ENDTIME, String.valueOf(info.mStartTime + info.mDuration));
                        map.put("strength_level", String.valueOf(info.mLevel));
                        VivoLcmEventTransferUtils.this.mLcmEventTransfer.singleEvent(VivoLcmEventTransferUtils.ET_MODULE_ID, VivoLcmEventTransferUtils.ET_EVENT_ID_LCD_SRE, info.mStartTime, info.mDuration, map);
                        VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler  ET_LCD_SRE   " + info.mStartTime + " " + info.mDuration);
                        break;
                    case 6:
                        map.put("uuid", UUID.randomUUID().toString());
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME, String.valueOf(info.mStartTime));
                        map.put(VivoMediaMetricsHWContent.ThreadExceptionInfo.ENDTIME, String.valueOf(info.mStartTime + info.mDuration));
                        map.put("state_on", "1");
                        VivoLcmEventTransferUtils.this.mLcmEventTransfer.singleEvent(VivoLcmEventTransferUtils.ET_MODULE_ID, VivoLcmEventTransferUtils.ET_EVENT_ID_QCOM_LTM, info.mStartTime, info.mDuration, map);
                        VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler  ET_QCOM_LTM    " + info.mStartTime + " " + info.mDuration);
                        break;
                    case 10:
                        map.put("O_eyecareinfo_list", VivoLcmEventTransferUtils.this.mAccOpenEyecareList.toString());
                        map.put("S_eyecareinfo_list", VivoLcmEventTransferUtils.this.mAccCloseEyecareList.toString());
                        VivoLcmEventTransferUtils.this.mLcmEventTransfer.singleEvent(VivoLcmEventTransferUtils.ET_MODULE_ID, VivoLcmEventTransferUtils.ET_EVENT_ID_ACC, VivoLcmEventTransferUtils.this.mLastAlarmTime, 1L, map);
                        VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler  ET_EVENT_ID_ACC    O_eyecareinfo_list" + VivoLcmEventTransferUtils.this.mAccOpenEyecareList.toString());
                        VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler  ET_EVENT_ID_ACC    S_eyecareinfo_list" + VivoLcmEventTransferUtils.this.mAccCloseEyecareList.toString());
                        break;
                    case 12:
                        Bundle data = msg.getData();
                        String[] sensorCCT = data.getStringArray(VivoLcmEventTransferUtils.SENSOR_CCT_KEY);
                        long currentTime = System.currentTimeMillis();
                        long duration = currentTime - VivoLcmEventTransferUtils.this.mLastSensorCCTTime;
                        if (VivoLcmEventTransferUtils.this.mLastSensorCCTTime == 0) {
                            duration = 0;
                        }
                        long duration2 = duration > 0 ? duration : 0L;
                        if (sensorCCT.length < 6) {
                            break;
                        } else {
                            map.put("display_id", sensorCCT[0]);
                            map.put("cur_activity", sensorCCT[1]);
                            map.put("cur_package", sensorCCT[2]);
                            map.put("atmo_color_tem", sensorCCT[3]);
                            map.put("atmo_illum", sensorCCT[4]);
                            map.put("screen_color_tem", sensorCCT[5]);
                            map.put("pre_atmo_color_tem", sensorCCT[6]);
                            map.put("pre_start_time", sensorCCT[7]);
                            map.put("pre_end_time", sensorCCT[8]);
                            VivoLcmEventTransferUtils.this.mLcmEventTransfer.singleEvent(VivoLcmEventTransferUtils.ET_MODULE_ID, VivoLcmEventTransferUtils.ET_EVENT_ID_SENSOR_CCT, currentTime, duration2, map);
                            VivoLcmEventTransferUtils.this.mLastSensorCCTTime = currentTime;
                            HashMap<String, String> tempLogMap = new HashMap<>();
                            tempLogMap.putAll(map);
                            tempLogMap.remove("display_id");
                            VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler ET_SENSOR_CCT currentTime=" + currentTime + ", duration=" + duration2 + ", tempLogMap=" + tempLogMap.toString());
                            VSlog.d(VivoLcmEventTransferUtils.TAG, "EventTransferHandler ET_SENSOR_CCT pre_start_time=" + VivoLcmEventTransferUtils.this.getDateToString(Long.parseLong(sensorCCT[7]), "yyyy-MM-dd HH:mm:ss") + ", pre_end_time=" + VivoLcmEventTransferUtils.this.getDateToString(Long.parseLong(sensorCCT[8]), "yyyy-MM-dd HH:mm:ss"));
                            break;
                        }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String getDateToString(long milSecond, String pattern) {
        Date date = new Date(milSecond);
        SimpleDateFormat format = new SimpleDateFormat(pattern);
        return format.format(date);
    }

    static class LcmEtInfo {
        public long mDuration;
        public int mLevel;
        public long mStartTime;

        public LcmEtInfo(long startTime, long duration, int level) {
            this.mStartTime = startTime;
            this.mDuration = duration;
            this.mLevel = level;
        }

        public LcmEtInfo(long startTime, long duration) {
            this.mStartTime = startTime;
            this.mDuration = duration;
        }
    }
}
