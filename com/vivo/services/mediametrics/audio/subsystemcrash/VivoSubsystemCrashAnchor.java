package com.vivo.services.mediametrics.audio.subsystemcrash;

import android.media.MediaMetrics;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsDataBlock;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsUtils;

/* loaded from: classes.dex */
public class VivoSubsystemCrashAnchor extends VivoMediaMetricsBaseHWContent {
    public static final String SUBSYSTEM_CRASH = "vivo.audio.subsystem.crash";
    public static final String VIVO_AUDIO_MEDIAMETRICS_REPORT_TIME = "persist.vivo.audio.feature.mediametrics.report.time.ms";
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final int VIVO_AUDIO_MM_EVENTTYPE = 2002;
    public static final int VIVO_CACHE_REPORT_TYPE = 1;
    public static final int VIVO_IREPORT_TYPE = 0;
    public static final long VIVO_TIMEOUT_REPORT = 600000;
    private boolean mIsCacheReport;
    private static final String TAG = VivoSubsystemCrashAnchor.class.getSimpleName();
    private static CountDownTimer mSubsystemCrashAnchorTimer = null;
    private static HandlerThread mCacheReportThread = null;
    private static VivoSubsystemCrashAnchorHandler mSubsystemCrashAnchorHandler = null;
    private static VivoSubsystemCrashDataBlock mDataBlockControl = null;

    public static final class MSG {
        public static final int MAG_ON_REPORT_ANCHOR = 4;
        public static final int MAG_ON_START_TIMER = 2;
        public static final int MAG_ON_STOP_TIMER = 3;
        public static final int MSG_ON_PARSE_CACHE_REPORT_IDLE = 0;
        public static final int MSG_ON_PARSE_REPORT_ANCHOR = 1;
    }

    public VivoSubsystemCrashAnchor(String eventLabel, int extType) {
        super(eventLabel, extType);
        this.mIsCacheReport = false;
        initCacheReport();
    }

    private void initCacheReport() {
        long testvalue = SystemProperties.getLong("persist.vivo.audio.feature.mediametrics.report.time.ms", 600000L);
        mSubsystemCrashAnchorTimer = new CountDownTimer(testvalue, 600000L) { // from class: com.vivo.services.mediametrics.audio.subsystemcrash.VivoSubsystemCrashAnchor.1
            @Override // android.os.CountDownTimer
            public void onTick(long millisUntilFinished) {
            }

            @Override // android.os.CountDownTimer
            public void onFinish() {
                VLog.d(VivoSubsystemCrashAnchor.TAG, "onFinish() timecountfinish");
                VivoSubsystemCrashAnchor.this.scheduleReportModeEvent(3, null, 0);
                if (!TextUtils.isEmpty(VivoSubsystemCrashAnchor.mDataBlockControl.getCacheSuminfo()) && VivoSubsystemCrashAnchor.mDataBlockControl.getExtype() != -1) {
                    VivoSubsystemCrashAnchor.this.scheduleReportModeEvent(4, null, 0);
                }
                VivoSubsystemCrashAnchor.this.mIsCacheReport = false;
            }
        };
        Looper looper = Looper.myLooper();
        if (looper != null) {
            mSubsystemCrashAnchorHandler = new VivoSubsystemCrashAnchorHandler(looper);
        } else {
            Looper looper2 = Looper.getMainLooper();
            if (looper2 != null) {
                mSubsystemCrashAnchorHandler = new VivoSubsystemCrashAnchorHandler(looper2);
            } else {
                mCacheReportThread = new HandlerThread("VivoSubsystemCrashAnchor");
                mCacheReportThread.start();
                mSubsystemCrashAnchorHandler = new VivoSubsystemCrashAnchorHandler(mCacheReportThread.getLooper());
            }
        }
        mDataBlockControl = new VivoSubsystemCrashDataBlock();
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void reportVivoMediaMetricsAnchorInfo(String anchorInfo) {
        if (this.mIsCacheReport) {
            this.mIsCacheReport = false;
            scheduleReportModeEvent(3, null, 0);
        }
        scheduleReportModeEvent(1, anchorInfo, 0);
        scheduleReportModeEvent(4, null, 0);
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void processCacheVivoMediaMetricsAnchorInfo(String anchorInfo) {
        if (!this.mIsCacheReport) {
            this.mIsCacheReport = true;
            scheduleReportModeEvent(2, null, 0);
        }
        scheduleReportModeEvent(1, anchorInfo, 0);
    }

    public void scheduleReportModeEvent(int what, Object object, int delay) {
        if (delay != 0) {
            VLog.d(TAG, "scheduleReportModeEvent() what:" + what + ",delay:" + delay);
        }
        if (mSubsystemCrashAnchorHandler != null) {
            Message msg = mSubsystemCrashAnchorHandler.obtainMessage(what);
            msg.obj = object;
            mSubsystemCrashAnchorHandler.sendMessageDelayed(msg, delay);
        }
    }

    public class VivoSubsystemCrashAnchorHandler extends Handler {
        public VivoSubsystemCrashAnchorHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoSubsystemCrashAnchor.this.onParseReportAnchor((String) msg.obj);
                    break;
                case 2:
                    VivoSubsystemCrashAnchor.this.onSubsystemCrashStartTimer();
                    break;
                case 3:
                    VivoSubsystemCrashAnchor.this.onSubsystemCrashStopTimer();
                    break;
                case 4:
                    VivoSubsystemCrashAnchor.this.onReportAnchor();
                    break;
            }
        }
    }

    public class VivoSubsystemCrashDataBlock extends VivoMediaMetricsDataBlock {
        public VivoSubsystemCrashDataBlock() {
        }

        @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsDataBlock
        public void assembleData(String anchorInfo) {
            String audio_id = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.AUDIOID);
            String hal_streamtype = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "hal_streamtype");
            String hal_device = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "hal_device");
            String custom_key = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "custom_key");
            int is_twice = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.SubsystemCrashInfo.IS_TWICE);
            String reason = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "reason");
            String module_type = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.SubsystemCrashInfo.MODULETYPE);
            int restore = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.SubsystemCrashInfo.RESTORE);
            int cnt = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "cnt");
            long event_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.EVENTTIME);
            VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
            appendDataHead();
            assembleOneNode(VivoMediaMetricsHWContent.AUDIOID, VivoMediaMetricsUtils.toStringBriefAudioId(audio_id));
            assembleOneNode("hal_streamtype", hal_streamtype);
            assembleOneNode("hal_device", hal_device);
            assembleOneNode("custom_key", custom_key);
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemCrashInfo.IS_TWICE, String.valueOf(is_twice));
            assembleOneNode("reason", reason);
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemCrashInfo.MODULETYPE, module_type);
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemCrashInfo.RESTORE, String.valueOf(restore));
            assembleOneNode("cnt", String.valueOf(cnt));
            assembleOneNode(VivoMediaMetricsHWContent.EVENTTIME, String.valueOf(event_time));
            setExtype(VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype"));
            appendDataTail();
            if (isCacheFull().booleanValue()) {
                VivoSubsystemCrashAnchor.this.mIsCacheReport = false;
                VivoSubsystemCrashAnchor.this.scheduleReportModeEvent(3, null, 0);
                VivoSubsystemCrashAnchor.this.scheduleReportModeEvent(4, null, 0);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onParseReportAnchor(String anchorInfo) {
        mDataBlockControl.assembleData(anchorInfo);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onReportAnchor() {
        if (mDataBlockControl != null) {
            synchronized (mDataBlockControl) {
                if (!TextUtils.isEmpty(mDataBlockControl.getCacheSuminfo()) && mDataBlockControl.getExtype() != -1) {
                    mDataBlockControl.addBrackets();
                    new MediaMetrics.Item(SUBSYSTEM_CRASH).set(VivoMediaMetricsHWContent.KEY_EVENTLABEL, "00099|012").set(VivoMediaMetricsHWContent.KEY_EVENTTYPE, Integer.valueOf(mDataBlockControl.getExtype())).set(VivoMediaMetricsHWContent.KEY_CACHE_SUM_INFO, mDataBlockControl.getCacheSuminfo()).record();
                    VLog.d(TAG, "onReportAnchor() report: " + mDataBlockControl.getCacheSuminfo());
                    VLog.d(TAG, "onReportAnchor() add anchorInfo:" + mDataBlockControl.getDataSize());
                    mDataBlockControl.initDataBlock();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSubsystemCrashStartTimer() {
        if (mSubsystemCrashAnchorTimer != null) {
            mSubsystemCrashAnchorTimer.cancel();
            mSubsystemCrashAnchorTimer.start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSubsystemCrashStopTimer() {
        if (mSubsystemCrashAnchorTimer != null) {
            mSubsystemCrashAnchorTimer.cancel();
        }
    }
}
