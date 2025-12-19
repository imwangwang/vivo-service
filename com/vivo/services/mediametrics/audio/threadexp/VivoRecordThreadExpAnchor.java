package com.vivo.services.mediametrics.audio.threadexp;

import android.media.MediaMetrics;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsUtils;

/* loaded from: classes.dex */
public class VivoRecordThreadExpAnchor extends VivoMediaMetricsBaseHWContent {
    public static final String RECORD_THREAD_EXCEPTION = "vivo.audio.record.thread_exception";
    private static final String TAG = VivoRecordThreadExpAnchor.class.getSimpleName();
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final int VIVO_AUDIO_MM_EVENTTYPE = 2009;

    public VivoRecordThreadExpAnchor(String eventLabel, int extType) {
        super(eventLabel, extType);
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void reportVivoMediaMetricsAnchorInfo(String anchorInfo) {
        VLog.d(TAG, "reportVivoMediaMetricsAnchorInfo() anchorInfo:" + anchorInfo);
        String app_name = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "app_name");
        int input_source = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.INPUTSOURCE);
        String cpu_size = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.ThreadExceptionInfo.CPUSIZE);
        String cpu_freq = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.ThreadExceptionInfo.CPUFREQ);
        int delay = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "delay");
        long start_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.ThreadExceptionInfo.STARTTIME);
        long end_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.ThreadExceptionInfo.ENDTIME);
        int num = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "num");
        long event_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.EVENTTIME);
        int extype = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
        new MediaMetrics.Item(RECORD_THREAD_EXCEPTION).set(VivoMediaMetricsHWContent.KEY_EVENTLABEL, "00099|012").set(VivoMediaMetricsHWContent.KEY_EVENTTYPE, Integer.valueOf(extype)).set(VivoMediaMetricsHWContent.KEY_APPNAME, app_name).set(VivoMediaMetricsHWContent.KEY_INPUTSOURCE, Integer.valueOf(input_source)).set(VivoMediaMetricsHWContent.ThreadExceptionInfo.KEY_CPUSIZE, cpu_size).set(VivoMediaMetricsHWContent.ThreadExceptionInfo.KEY_CPUFREQ, cpu_freq).set(VivoMediaMetricsHWContent.ThreadExceptionInfo.KEY_DELAY, Integer.valueOf(delay)).set(VivoMediaMetricsHWContent.ThreadExceptionInfo.KEY_STARTTIME, Long.valueOf(start_time)).set(VivoMediaMetricsHWContent.ThreadExceptionInfo.KEY_ENDTIME, Long.valueOf(end_time)).set(VivoMediaMetricsHWContent.ThreadExceptionInfo.KEY_NUM, Integer.valueOf(num)).set(VivoMediaMetricsHWContent.KEY_EVTNTTIME, Long.valueOf(event_time)).record();
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void processCacheVivoMediaMetricsAnchorInfo(String anchorInfo) {
    }
}
