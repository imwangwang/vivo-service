package com.vivo.services.mediametrics.audio.adspcmd;

import android.media.MediaMetrics;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsUtils;

/* loaded from: classes.dex */
public class VivoAdspCmdAnchor extends VivoMediaMetricsBaseHWContent {
    public static final String ADSP_CMDTIMEOUT = "vivo.audio.adsp.cmdtimeout";
    private static final String TAG = VivoAdspCmdAnchor.class.getSimpleName();
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final int VIVO_AUDIO_MM_EVENTTYPE = 2003;

    public VivoAdspCmdAnchor(String eventLabel, int extType) {
        super(eventLabel, extType);
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void reportVivoMediaMetricsAnchorInfo(String anchorInfo) {
        String adsp_order = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "adsp_order");
        String device_id = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.DEVICEID);
        String app_name = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "app_name");
        int stream_type = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.STREAMTYPE);
        int input_source = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, VivoMediaMetricsHWContent.INPUTSOURCE);
        int num = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "num");
        long event_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.EVENTTIME);
        int extype = VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype");
        VLog.d(TAG, "reportVivoMediaMetricsAnchorInfo() anchorInfo:" + anchorInfo);
        new MediaMetrics.Item(ADSP_CMDTIMEOUT).set(VivoMediaMetricsHWContent.KEY_EVENTLABEL, "00099|012").set(VivoMediaMetricsHWContent.KEY_EVENTTYPE, Integer.valueOf(extype)).set(VivoMediaMetricsHWContent.AdspCmdInfo.KEY_ORDER, adsp_order).set(VivoMediaMetricsHWContent.KEY_DEVICEID, device_id).set(VivoMediaMetricsHWContent.KEY_APPNAME, app_name).set(VivoMediaMetricsHWContent.KEY_STREAMTYPE, Integer.valueOf(stream_type)).set(VivoMediaMetricsHWContent.KEY_INPUTSOURCE, Integer.valueOf(input_source)).set(VivoMediaMetricsHWContent.AdspCmdInfo.KEY_NUM, Integer.valueOf(num)).set(VivoMediaMetricsHWContent.KEY_EVTNTTIME, Long.valueOf(event_time)).record();
    }

    @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent
    public void processCacheVivoMediaMetricsAnchorInfo(String anchorInfo) {
    }
}
