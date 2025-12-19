package com.vivo.services.mediametrics.audio.hardware;

import android.media.MediaMetrics;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsUtils;

/* loaded from: classes.dex */
public class VivoHardwareAnchor extends VivoMediaMetricsBaseHWContent {
    public static final String HARDWARE_ERROR = "vivo.audio.hardware.error";
    private static final String TAG = VivoHardwareAnchor.class.getSimpleName();
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final int VIVO_AUDIO_MM_EVENTTYPE = 2007;

    public VivoHardwareAnchor(String eventLabel, int extType) {
        super(eventLabel, extType);
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void reportVivoMediaMetricsAnchorInfo(String anchorInfo) {
        VLog.d(TAG, "reportVivoMediaMetricsAnchorInfo() anchorInfo:" + anchorInfo);
        String type = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "type");
        String num = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "num");
        int stream_type = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.STREAMTYPE);
        int input_source = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.INPUTSOURCE);
        String device_id = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.DEVICEID);
        long event_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.EVENTTIME);
        int extype = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
        new MediaMetrics.Item(HARDWARE_ERROR).set(VivoMediaMetricsHWContent.KEY_EVENTLABEL, "00099|012").set(VivoMediaMetricsHWContent.KEY_EVENTTYPE, Integer.valueOf(extype)).set(VivoMediaMetricsHWContent.HardwareInfo.KEY_TYPE, type).set(VivoMediaMetricsHWContent.HardwareInfo.KEY_NUM, num).set(VivoMediaMetricsHWContent.KEY_STREAMTYPE, Integer.valueOf(stream_type)).set(VivoMediaMetricsHWContent.KEY_INPUTSOURCE, Integer.valueOf(input_source)).set(VivoMediaMetricsHWContent.KEY_DEVICEID, device_id).set(VivoMediaMetricsHWContent.KEY_EVTNTTIME, Long.valueOf(event_time)).record();
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void processCacheVivoMediaMetricsAnchorInfo(String anchorInfo) {
    }
}
