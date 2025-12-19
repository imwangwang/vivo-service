package com.vivo.services.mediametrics.audio;

import android.media.MediaMetrics;
import android.os.CountDownTimer;
import android.os.SystemProperties;
import android.text.TextUtils;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsServiceImp;

/* loaded from: classes.dex */
public class VivoMediaMetricsPassThroughDataUpload {
    private static final int INITIAL_DATA_SIZE_IN_JSON = 195;
    private static final int MAX_DATA_SIZE_LIMIT = 2048;
    private static final String TAG = VivoMediaMetricsPassThroughDataUpload.class.getSimpleName();
    private static final int THE_MAX_SIZE_IN_ONE_REPORT = 267;
    public static final String VIVO_AUDIO_MEDIAMETRICS_PASSTHROUGH_DATABYTE = "persist.vivo.audio.feature.mediametrics.report.passthrough.datasize";
    public static final String VIVO_AUDIO_MEDIAMETRICS_PASSTHROUGH_TIME = "persist.vivo.audio.feature.mediametrics.passthrough.time.ms";
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final long VIVO_TIMEOUT_REPORT = 600000;
    private String mEventIndex;
    private int mExtype;
    private VivoMediaMetricsServiceImp mProcessThreadProxy;
    private ParseRawDataTool mParseRawDataTool = null;
    private CountDownTimer mAnchorTimer = null;
    private boolean mIsCacheReport = false;

    public static final class MSG {
        public static final int MAG_ON_REPORT_ANCHOR = 7;
        public static final int MSG_ON_CACHE_REPROT_EVENT = 5;
        public static final int MSG_ON_IREPORT_EVENT = 4;
        public static final int MSG_ON_PARSE_PASS_THROUGH_REPORT_IDLE = 3;
        public static final int MSG_ON_PARSE_REPORT_ANCHOR = 6;
    }

    public VivoMediaMetricsPassThroughDataUpload(int extype, String eventIndex, Object processObject) {
        this.mProcessThreadProxy = null;
        this.mExtype = -1;
        this.mEventIndex = "";
        this.mExtype = extype;
        this.mEventIndex = eventIndex;
        if (processObject == null) {
            VLog.d(TAG, "ERROR ! processObject is null");
        }
        this.mProcessThreadProxy = (VivoMediaMetricsServiceImp) processObject;
        initPassThroughReport();
    }

    private void initPassThroughReport() {
        this.mParseRawDataTool = new ParseRawDataTool();
        long tempvalue = SystemProperties.getLong(VIVO_AUDIO_MEDIAMETRICS_PASSTHROUGH_TIME, 600000L);
        this.mAnchorTimer = new CountDownTimer(tempvalue, 600000L) { // from class: com.vivo.services.mediametrics.audio.VivoMediaMetricsPassThroughDataUpload.1
            @Override // android.os.CountDownTimer
            public void onTick(long millisUntilFinished) {
            }

            @Override // android.os.CountDownTimer
            public void onFinish() {
                VLog.d(VivoMediaMetricsPassThroughDataUpload.TAG, "onFinish() timecountfinish extype = " + VivoMediaMetricsPassThroughDataUpload.this.mExtype);
                VivoMediaMetricsPassThroughDataUpload.this.StopTimer();
                if (!VivoMediaMetricsPassThroughDataUpload.this.mParseRawDataTool.isPassThroughInfoEmpty() && VivoMediaMetricsPassThroughDataUpload.this.mExtype != -1) {
                    VivoMediaMetricsPassThroughDataUpload.this.mProcessThreadProxy.scheduleReportAnchorEvent(7, new VivoMediaMetricsServiceImp.VivoPassThoughInfo(VivoMediaMetricsPassThroughDataUpload.this.mExtype, ""), 0);
                }
                VivoMediaMetricsPassThroughDataUpload.this.mIsCacheReport = false;
            }
        };
    }

    public void reportPassThroughData(String anchorInfo) {
        if (this.mIsCacheReport) {
            StopTimer();
            this.mIsCacheReport = false;
        }
        this.mProcessThreadProxy.scheduleReportAnchorEvent(6, new VivoMediaMetricsServiceImp.VivoPassThoughInfo(this.mExtype, anchorInfo), 0);
        this.mProcessThreadProxy.scheduleReportAnchorEvent(7, new VivoMediaMetricsServiceImp.VivoPassThoughInfo(this.mExtype, ""), 0);
    }

    public void processCachePassThroughData(String anchorInfo) {
        if (!this.mIsCacheReport) {
            this.mIsCacheReport = true;
            StartTimer();
        }
        this.mProcessThreadProxy.scheduleReportAnchorEvent(6, new VivoMediaMetricsServiceImp.VivoPassThoughInfo(this.mExtype, anchorInfo), 0);
    }

    protected void onParseReportAnchor(String anchorInfo) {
        this.mParseRawDataTool.parseRawData(anchorInfo);
    }

    private void StartTimer() {
        if (this.mAnchorTimer != null) {
            this.mAnchorTimer.cancel();
            this.mAnchorTimer.start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void StopTimer() {
        if (this.mAnchorTimer != null) {
            this.mAnchorTimer.cancel();
        }
    }

    protected void onReportAnchor() {
        if (this.mParseRawDataTool != null && !TextUtils.isEmpty(this.mParseRawDataTool.mPassThroughInfo) && this.mExtype != -1) {
            this.mParseRawDataTool.addBrackets();
            new MediaMetrics.Item(this.mEventIndex).set(VivoMediaMetricsHWContent.KEY_EVENTLABEL, "00099|012").set(VivoMediaMetricsHWContent.KEY_EVENTTYPE, Integer.valueOf(this.mExtype)).set(VivoMediaMetricsHWContent.KEY_EVENTDATA, this.mParseRawDataTool.mPassThroughInfo).record();
            this.mParseRawDataTool.clearDataInfo();
        }
    }

    private class ParseRawDataTool {
        public int mDataSize = 195;
        public String mPassThroughInfo;

        public ParseRawDataTool() {
            this.mPassThroughInfo = null;
            this.mPassThroughInfo = new String("");
        }

        public void parseRawData(String rawData) {
            String passThroughData = getPassThroughFieldContent(rawData, VivoMediaMetricsHWContent.EVENTDATA);
            if (TextUtils.isEmpty(passThroughData)) {
                return;
            }
            assembleData(passThroughData);
            if (isDataFull()) {
                VivoMediaMetricsPassThroughDataUpload.this.mIsCacheReport = false;
                VivoMediaMetricsPassThroughDataUpload.this.StopTimer();
                VivoMediaMetricsPassThroughDataUpload.this.mProcessThreadProxy.scheduleReportAnchorEvent(7, new VivoMediaMetricsServiceImp.VivoPassThoughInfo(VivoMediaMetricsPassThroughDataUpload.this.mExtype, ""), 0);
            }
        }

        public boolean isPassThroughInfoEmpty() {
            return TextUtils.isEmpty(this.mPassThroughInfo);
        }

        private String getPassThroughFieldContent(String rawData, String key) {
            int prepos;
            int nexpos;
            if (TextUtils.isEmpty(rawData) || TextUtils.isEmpty(key)) {
                return "";
            }
            if (!key.contains(":{")) {
                key = key + ":{";
            }
            if (!rawData.contains(key)) {
                return "";
            }
            String tempString = rawData.substring(rawData.indexOf(key), rawData.length());
            if (!tempString.contains("}") || (prepos = tempString.indexOf(key) + key.length()) > (nexpos = tempString.indexOf("}"))) {
                return "";
            }
            String retValue = tempString.substring(prepos, nexpos);
            return retValue;
        }

        private void assembleData(String passThroughField) {
            this.mPassThroughInfo += "{" + passThroughField + "};";
            this.mDataSize += passThroughField.length() + 3;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void addBrackets() {
            this.mPassThroughInfo = "{" + this.mPassThroughInfo + "}";
        }

        private boolean isDataFull() {
            int tempvalue = SystemProperties.getInt(VivoMediaMetricsPassThroughDataUpload.VIVO_AUDIO_MEDIAMETRICS_PASSTHROUGH_DATABYTE, 2048);
            if (this.mDataSize + 267 >= tempvalue) {
                VLog.d(VivoMediaMetricsPassThroughDataUpload.TAG, "isDataFull() mDataSize = " + (this.mDataSize + 267));
                return true;
            }
            return false;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void clearDataInfo() {
            this.mPassThroughInfo = "";
            this.mDataSize = 195;
        }
    }
}
