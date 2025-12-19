package com.vivo.services.mediametrics.audio.subsystemcc;

import android.media.MediaMetrics;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsUtils;

/* loaded from: classes.dex */
public class VivoSubsystemCcAnchor extends VivoMediaMetricsBaseHWContent {
    public static final String SUBSYSTEM_CMTERROR = "vivo.audio.subsystem.cmterror";
    private static final String TAG = VivoSubsystemCcAnchor.class.getSimpleName();
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final int VIVO_AUDIO_MM_EVENTTYPE = 2004;

    public VivoSubsystemCcAnchor(String eventLabel, int extType) {
        super(eventLabel, extType);
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void reportVivoMediaMetricsAnchorInfo(String anchorInfo) {
        VLog.d(TAG, "reportVivoMediaMetricsAnchorInfo() anchorInfo:" + anchorInfo);
        String adsp_order = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "adsp_order");
        String error_code = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "error_code");
        int stream_type = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.STREAMTYPE);
        int input_source = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.INPUTSOURCE);
        String device_id = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.DEVICEID);
        String app_name = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "app_name");
        int cnt = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "cnt");
        long event_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.EVENTTIME);
        int extype = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
        new MediaMetrics.Item(SUBSYSTEM_CMTERROR).set(VivoMediaMetricsHWContent.KEY_EVENTLABEL, "00099|012").set(VivoMediaMetricsHWContent.KEY_EVENTTYPE, Integer.valueOf(extype)).set(VivoMediaMetricsHWContent.SubsystemCommunicationInfo.KEY_ORDER, adsp_order).set(VivoMediaMetricsHWContent.SubsystemCommunicationInfo.KEY_ERRNO, error_code).set(VivoMediaMetricsHWContent.KEY_STREAMTYPE, Integer.valueOf(stream_type)).set(VivoMediaMetricsHWContent.KEY_INPUTSOURCE, Integer.valueOf(input_source)).set(VivoMediaMetricsHWContent.KEY_DEVICEID, device_id).set(VivoMediaMetricsHWContent.KEY_APPNAME, app_name).set(VivoMediaMetricsHWContent.SubsystemCommunicationInfo.KEY_COUNT, Integer.valueOf(cnt)).set(VivoMediaMetricsHWContent.KEY_EVTNTTIME, Long.valueOf(event_time)).record();
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void processCacheVivoMediaMetricsAnchorInfo(String anchorInfo) {
    }
}
