package com.vivo.services.mediametrics.audio;

import android.media.MediaMetrics;

/* loaded from: classes.dex */
public class VivoMediaMetricsHWContent {
    public static final String ANCHOR_HW_PR = "vivo.audio.";
    public static final String APPNAME = "app_name";
    public static final String EVENTID = "event_id";
    public static final String EVENTTPYE = "extype";
    private static final String TAG = VivoMediaMetricsHWContent.class.getSimpleName();
    public static final String EVENTLABEL = "event_label";
    public static final MediaMetrics.Key<String> KEY_EVENTLABEL = MediaMetrics.createKey(EVENTLABEL, String.class);
    public static final MediaMetrics.Key<Integer> KEY_EVENTTYPE = MediaMetrics.createKey("extype", Integer.class);
    public static final String EVENTTIME = "event_time";
    public static final MediaMetrics.Key<Long> KEY_EVTNTTIME = MediaMetrics.createKey(EVENTTIME, Long.class);
    public static final String DEVICEID = "device_id";
    public static final MediaMetrics.Key<String> KEY_DEVICEID = MediaMetrics.createKey(DEVICEID, String.class);
    public static final MediaMetrics.Key<String> KEY_APPNAME = MediaMetrics.createKey("app_name", String.class);
    public static final String STREAMTYPE = "stream_type";
    public static final MediaMetrics.Key<Integer> KEY_STREAMTYPE = MediaMetrics.createKey(STREAMTYPE, Integer.class);
    public static final String INPUTSOURCE = "input_source";
    public static final MediaMetrics.Key<Integer> KEY_INPUTSOURCE = MediaMetrics.createKey(INPUTSOURCE, Integer.class);
    public static final String AUDIOID = "audio_id";
    public static final MediaMetrics.Key<String> KEY_AUDIOID = MediaMetrics.createKey(AUDIOID, String.class);
    public static final String CACHE_SUM_INFO = "cache_sum_info";
    public static final MediaMetrics.Key<String> KEY_CACHE_SUM_INFO = MediaMetrics.createKey(CACHE_SUM_INFO, String.class);
    public static final String EVENTDATA = "event_data";
    public static final MediaMetrics.Key<String> KEY_EVENTDATA = MediaMetrics.createKey(EVENTDATA, String.class);

    public static final class AdspCmdInfo {
        public static final String NUM = "num";
        public static final String ORDER = "adsp_order";
        public static final MediaMetrics.Key<String> KEY_ORDER = MediaMetrics.createKey("adsp_order", String.class);
        public static final MediaMetrics.Key<Integer> KEY_NUM = MediaMetrics.createKey("num", Integer.class);
    }

    public static final class BusCommunicationInfo {
        public static final String ERRNO = "error_code";
        public static final String NUM = "num";
        public static final String TYPE = "type";
        public static final MediaMetrics.Key<String> KEY_TYPE = MediaMetrics.createKey("type", String.class);
        public static final MediaMetrics.Key<String> KEY_ERRNO = MediaMetrics.createKey("error_code", String.class);
        public static final MediaMetrics.Key<String> KEY_NUM = MediaMetrics.createKey("num", String.class);
    }

    public static final class EPM_EventData {
        public static final String DATA1 = "data1";
        public static final String EXPOSE = "expose";
        public static final String REASON = "reason";
        public static final String SUBTYPE = "subtype";
    }

    public static final class HardwareInfo {
        public static final String NUM = "num";
        public static final String TYPE = "type";
        public static final MediaMetrics.Key<String> KEY_TYPE = MediaMetrics.createKey("type", String.class);
        public static final MediaMetrics.Key<String> KEY_NUM = MediaMetrics.createKey("num", String.class);
    }

    public static final class RegisterInfo {
        public static final String CODEC = "codec";
        public static final MediaMetrics.Key<String> KEY_CODEC = MediaMetrics.createKey(CODEC, String.class);
    }

    public static final class SubsystemCommunicationInfo {
        public static final String COUNT = "cnt";
        public static final String ERRNO = "error_code";
        public static final String ORDER = "adsp_order";
        public static final MediaMetrics.Key<String> KEY_ORDER = MediaMetrics.createKey("adsp_order", String.class);
        public static final MediaMetrics.Key<String> KEY_ERRNO = MediaMetrics.createKey("error_code", String.class);
        public static final MediaMetrics.Key<Integer> KEY_COUNT = MediaMetrics.createKey("cnt", Integer.class);
    }

    public static final class SubsystemCrashInfo {
        public static final String COUNT = "cnt";
        public static final String CUSTOM_KEY = "custom_key";
        public static final String HAL_DEVICE = "hal_device";
        public static final String HAL_STREAMTYPE = "hal_streamtype";
        public static final String REASON = "reason";
        public static final MediaMetrics.Key<String> KEY_HAL_STREAMTYPE = MediaMetrics.createKey("hal_streamtype", String.class);
        public static final MediaMetrics.Key<String> KEY_HAL_DEVICE = MediaMetrics.createKey("hal_device", String.class);
        public static final MediaMetrics.Key<String> KEY_CUSTOM_KEY = MediaMetrics.createKey("custom_key", String.class);
        public static final String IS_TWICE = "is_twice";
        public static final MediaMetrics.Key<Integer> KEY_IS_TWICE = MediaMetrics.createKey(IS_TWICE, Integer.class);
        public static final MediaMetrics.Key<String> KEY_REASON = MediaMetrics.createKey("reason", String.class);
        public static final String MODULETYPE = "module_type";
        public static final MediaMetrics.Key<String> KEY_MODULETYPE = MediaMetrics.createKey(MODULETYPE, String.class);
        public static final String RESTORE = "restore";
        public static final MediaMetrics.Key<Integer> KEY_RESTORE = MediaMetrics.createKey(RESTORE, Integer.class);
        public static final MediaMetrics.Key<Integer> KEY_COUNT = MediaMetrics.createKey("cnt", Integer.class);
    }

    public static final class SubsystemPcmInfo {
        public static final String CUSTOM_KEY = "custom_key";
        public static final String HAL_DEVICE = "hal_device";
        public static final String HAL_STREAMTYPE = "hal_streamtype";
        public static final String PCM_NODE = "pcm_node";
        public static final MediaMetrics.Key<String> KEY_PCM_NODE = MediaMetrics.createKey(PCM_NODE, String.class);
        public static final String PCM_FLAG = "pcm_flag";
        public static final MediaMetrics.Key<String> KEY_PCM_FLAG = MediaMetrics.createKey(PCM_FLAG, String.class);
        public static final String TS_PROCESS = "ts_process";
        public static final MediaMetrics.Key<String> KEY_TS_PROCESS = MediaMetrics.createKey(TS_PROCESS, String.class);
        public static final String ADSP_CLK = "adsp_clk";
        public static final MediaMetrics.Key<String> KEY_ADSP_CLK = MediaMetrics.createKey(ADSP_CLK, String.class);
        public static final MediaMetrics.Key<String> KEY_HAL_STREAMTYPE = MediaMetrics.createKey("hal_streamtype", String.class);
        public static final MediaMetrics.Key<String> KEY_HAL_DEVICE = MediaMetrics.createKey("hal_device", String.class);
        public static final MediaMetrics.Key<String> KEY_CUSTOM_KEY = MediaMetrics.createKey("custom_key", String.class);
        public static final String TOTAL_COUNT = "total_count";
        public static final MediaMetrics.Key<Long> KEY_TOTAL_COUNT = MediaMetrics.createKey(TOTAL_COUNT, Long.class);
        public static final String MUTE_RATION = "mute_ratio";
        public static final MediaMetrics.Key<String> KEY_MUTE_RATION = MediaMetrics.createKey(MUTE_RATION, String.class);
        public static final String ADSPPCM_INFO = "adsp_pcm_info";
        public static final MediaMetrics.Key<String> KEY_ADSPPCM_INFO = MediaMetrics.createKey(ADSPPCM_INFO, String.class);
    }

    public static final class ThreadExceptionInfo {
        public static final String DELAY = "delay";
        public static final String NUM = "num";
        public static final String CPUSIZE = "cpu_size";
        public static final MediaMetrics.Key<String> KEY_CPUSIZE = MediaMetrics.createKey(CPUSIZE, String.class);
        public static final String CPUFREQ = "cpu_freq";
        public static final MediaMetrics.Key<String> KEY_CPUFREQ = MediaMetrics.createKey(CPUFREQ, String.class);
        public static final MediaMetrics.Key<Integer> KEY_DELAY = MediaMetrics.createKey("delay", Integer.class);
        public static final String STARTTIME = "start_time";
        public static final MediaMetrics.Key<Long> KEY_STARTTIME = MediaMetrics.createKey(STARTTIME, Long.class);
        public static final String ENDTIME = "end_time";
        public static final MediaMetrics.Key<Long> KEY_ENDTIME = MediaMetrics.createKey(ENDTIME, Long.class);
        public static final MediaMetrics.Key<Integer> KEY_NUM = MediaMetrics.createKey("num", Integer.class);
    }

    public static final class UnderrunInfo {
        public static final String DELAY = "delay";
        public static final String BUFFERAPP = "buffer_app";
        public static final MediaMetrics.Key<Integer> KEY_BUFFERAPP = MediaMetrics.createKey(BUFFERAPP, Integer.class);
        public static final MediaMetrics.Key<Integer> KEY_DELAY = MediaMetrics.createKey("delay", Integer.class);
        public static final String UNDERRUN = "underrun";
        public static final MediaMetrics.Key<Integer> KEY_UNDERRUN = MediaMetrics.createKey(UNDERRUN, Integer.class);
    }
}
