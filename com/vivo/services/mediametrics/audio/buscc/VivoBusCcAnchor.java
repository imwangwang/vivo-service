package com.vivo.services.mediametrics.audio.buscc;

import android.media.MediaMetrics;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsUtils;

/* loaded from: classes.dex */
public class VivoBusCcAnchor extends VivoMediaMetricsBaseHWContent {
    public static final String BUS_CMTERROR = "vivo.audio.bus.cmterror";
    private static final String TAG = VivoBusCcAnchor.class.getSimpleName();
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final int VIVO_AUDIO_MM_EVENTTYPE = 2006;

    public VivoBusCcAnchor(String eventLabel, int extType) {
        super(eventLabel, extType);
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void reportVivoMediaMetricsAnchorInfo(String anchorInfo) {
        VLog.d(TAG, "reportVivoMediaMetricsAnchorInfo() anchorInfo:" + anchorInfo);
        String type = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "type");
        String error_code = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "error_code");
        int stream_type = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.STREAMTYPE);
        int input_source = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.INPUTSOURCE);
        String device_id = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.DEVICEID);
        String app_name = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "app_name");
        String num = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "num");
        long event_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.EVENTTIME);
        int extype = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
        new MediaMetrics.Item(BUS_CMTERROR).set(VivoMediaMetricsHWContent.KEY_EVENTLABEL, "00099|012").set(VivoMediaMetricsHWContent.KEY_EVENTTYPE, Integer.valueOf(extype)).set(VivoMediaMetricsHWContent.BusCommunicationInfo.KEY_TYPE, type).set(VivoMediaMetricsHWContent.BusCommunicationInfo.KEY_ERRNO, error_code).set(VivoMediaMetricsHWContent.KEY_STREAMTYPE, Integer.valueOf(stream_type)).set(VivoMediaMetricsHWContent.KEY_INPUTSOURCE, Integer.valueOf(input_source)).set(VivoMediaMetricsHWContent.KEY_DEVICEID, device_id).set(VivoMediaMetricsHWContent.KEY_APPNAME, app_name).set(VivoMediaMetricsHWContent.BusCommunicationInfo.KEY_NUM, num).set(VivoMediaMetricsHWContent.KEY_EVTNTTIME, Long.valueOf(event_time)).record();
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void processCacheVivoMediaMetricsAnchorInfo(String anchorInfo) {
    }
}
