package com.vivo.services.mediametrics.audio.underrun;

import android.media.MediaMetrics;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsUtils;

/* loaded from: classes.dex */
public class VivoUnderrunAnchor extends VivoMediaMetricsBaseHWContent {
    private static final String TAG = VivoUnderrunAnchor.class.getSimpleName();
    public static final String UNDERRUN_ERROR = "vivo.audio.playback.interruption";
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final int VIVO_AUDIO_MM_EVENTTYPE = 2008;

    public VivoUnderrunAnchor(String eventLabel, int extType) {
        super(eventLabel, extType);
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void reportVivoMediaMetricsAnchorInfo(String anchorInfo) {
        VLog.d(TAG, "reportVivoMediaMetricsAnchorInfo() anchorInfo:" + anchorInfo);
        String app_name = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "app_name");
        int buffer_app = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.UnderrunInfo.BUFFERAPP);
        int delay = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "delay");
        int stream_type = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.STREAMTYPE);
        int underrun = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.UnderrunInfo.UNDERRUN);
        long event_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.EVENTTIME);
        int extype = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
        new MediaMetrics.Item(UNDERRUN_ERROR).set(VivoMediaMetricsHWContent.KEY_EVENTLABEL, "00099|012").set(VivoMediaMetricsHWContent.KEY_EVENTTYPE, Integer.valueOf(extype)).set(VivoMediaMetricsHWContent.KEY_APPNAME, app_name).set(VivoMediaMetricsHWContent.UnderrunInfo.KEY_BUFFERAPP, Integer.valueOf(buffer_app)).set(VivoMediaMetricsHWContent.UnderrunInfo.KEY_DELAY, Integer.valueOf(delay)).set(VivoMediaMetricsHWContent.KEY_STREAMTYPE, Integer.valueOf(stream_type)).set(VivoMediaMetricsHWContent.UnderrunInfo.KEY_UNDERRUN, Integer.valueOf(underrun)).set(VivoMediaMetricsHWContent.KEY_EVTNTTIME, Long.valueOf(event_time)).record();
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void processCacheVivoMediaMetricsAnchorInfo(String anchorInfo) {
    }
}
