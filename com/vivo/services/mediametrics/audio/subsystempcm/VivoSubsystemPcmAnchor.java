package com.vivo.services.mediametrics.audio.subsystempcm;

import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.media.MediaMetrics;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.text.TextUtils;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsBaseHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsDataBlock;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsUtils;

/* loaded from: classes.dex */
public class VivoSubsystemPcmAnchor extends VivoMediaMetricsBaseHWContent {
    public static final String SUBSYSTEM_PCMERROR = "vivo.audio.subsystem.pcmerror";
    private static final String VIVO_AUDIO_ANCHOR_BT_PCM_SWITCH = "persist.vivo.audio.feature.anchor_bt_pcm.enable";
    public static final String VIVO_AUDIO_MEDIAMETRICS_REPORT_TIME = "persist.vivo.audio.feature.mediametrics.report.time.ms";
    public static final String VIVO_AUDIO_MM_EVENTLABEL = "00099|012";
    public static final int VIVO_AUDIO_MM_EVENTTYPE = 2005;
    public static final int VIVO_CACHE_REPORT_TYPE = 1;
    public static final int VIVO_IREPORT_TYPE = 0;
    public static final long VIVO_TIMEOUT_REPORT = 600000;
    private BluetoothDevice mBtDevice;
    private Context mContext;
    private boolean mIsCacheReport;
    private final BroadcastReceiver mReceiver;
    private static final String TAG = VivoSubsystemPcmAnchor.class.getSimpleName();
    private static CountDownTimer mSubsystemPcmAnchorTimer = null;
    private static HandlerThread mCacheReportThread = null;
    private static VivoSubsystemPcmAnchorHandler mSubsystemPcmAnchorHandler = null;
    private static VivoSubsystemPcmDataBlock mDataBlockControl = null;

    public static final class MSG {
        public static final int MAG_ON_GET_BTPCM_INFO = 5;
        public static final int MAG_ON_REPORT_ANCHOR = 4;
        public static final int MAG_ON_START_TIMER = 2;
        public static final int MAG_ON_STOP_TIMER = 3;
        public static final int MSG_ON_PARSE_CACHE_REPORT_IDLE = 0;
        public static final int MSG_ON_PARSE_REPORT_ANCHOR = 1;
    }

    public VivoSubsystemPcmAnchor(String eventLabel, int extType) {
        super(eventLabel, extType);
        this.mIsCacheReport = false;
        this.mReceiver = new PcmAnchorBroadcastReceiver();
        this.mBtDevice = null;
        initCacheReport();
    }

    public void setContextAndInit(Context context) {
        this.mContext = context;
        registerPcmAnchorIntents();
    }

    private void registerPcmAnchorIntents() {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.bluetooth.a2dp.profile.action.PLAYING_STATE_CHANGED");
        intentFilter.addAction("android.bluetooth.headset.profile.action.AUDIO_STATE_CHANGED");
        this.mContext.registerReceiverAsUser(this.mReceiver, UserHandle.ALL, intentFilter, null, null);
    }

    private void initCacheReport() {
        long tempvalue = SystemProperties.getLong("persist.vivo.audio.feature.mediametrics.report.time.ms", 600000L);
        mSubsystemPcmAnchorTimer = new CountDownTimer(tempvalue, 600000L) { // from class: com.vivo.services.mediametrics.audio.subsystempcm.VivoSubsystemPcmAnchor.1
            @Override // android.os.CountDownTimer
            public void onTick(long millisUntilFinished) {
            }

            @Override // android.os.CountDownTimer
            public void onFinish() {
                VLog.d(VivoSubsystemPcmAnchor.TAG, "onFinish() timecountfinish");
                VivoSubsystemPcmAnchor.this.scheduleReportModeEvent(3, null, 0);
                if (!TextUtils.isEmpty(VivoSubsystemPcmAnchor.mDataBlockControl.getCacheSuminfo()) && VivoSubsystemPcmAnchor.mDataBlockControl.getExtype() != -1) {
                    VivoSubsystemPcmAnchor.this.scheduleReportModeEvent(4, null, 0);
                }
                VivoSubsystemPcmAnchor.this.mIsCacheReport = false;
            }
        };
        Looper looper = Looper.myLooper();
        if (looper != null) {
            mSubsystemPcmAnchorHandler = new VivoSubsystemPcmAnchorHandler(looper);
        } else {
            Looper looper2 = Looper.getMainLooper();
            if (looper2 != null) {
                mSubsystemPcmAnchorHandler = new VivoSubsystemPcmAnchorHandler(looper2);
            } else {
                mCacheReportThread = new HandlerThread("VivoSubsystemPcmAnchor");
                mCacheReportThread.start();
                mSubsystemPcmAnchorHandler = new VivoSubsystemPcmAnchorHandler(mCacheReportThread.getLooper());
            }
        }
        mDataBlockControl = new VivoSubsystemPcmDataBlock();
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
        if (mSubsystemPcmAnchorHandler != null) {
            Message msg = mSubsystemPcmAnchorHandler.obtainMessage(what);
            msg.obj = object;
            mSubsystemPcmAnchorHandler.sendMessageDelayed(msg, delay);
        }
    }

    public class VivoSubsystemPcmAnchorHandler extends Handler {
        public VivoSubsystemPcmAnchorHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoSubsystemPcmAnchor.this.onParseReportAnchor((String) msg.obj);
                    break;
                case 2:
                    VivoSubsystemPcmAnchor.this.onSubsystemPCMStartTimer();
                    break;
                case 3:
                    VivoSubsystemPcmAnchor.this.onSubsystemPCMStopTimer();
                    break;
                case 4:
                    VivoSubsystemPcmAnchor.this.onReportAnchor();
                    break;
                case 5:
                    VivoSubsystemPcmAnchor.this.onPcmAnchorGetBtInfo((String) msg.obj);
                    break;
            }
        }
    }

    public class VivoSubsystemPcmDataBlock extends VivoMediaMetricsDataBlock {
        public VivoSubsystemPcmDataBlock() {
        }

        @Override // com.vivo.services.mediametrics.audio.VivoMediaMetricsDataBlock
        public void assembleData(String anchorInfo) {
            String audio_id = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.AUDIOID);
            String pcm_node = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.SubsystemPcmInfo.PCM_NODE);
            String pcm_flag = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.SubsystemPcmInfo.PCM_FLAG);
            String ts_process = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.SubsystemPcmInfo.TS_PROCESS);
            String adsp_clk = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.SubsystemPcmInfo.ADSP_CLK);
            String hal_streamtype = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "hal_streamtype");
            String hal_device = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "hal_device");
            String custom_key = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, "custom_key");
            long event_time = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.EVENTTIME);
            long total_count = VivoMediaMetricsUtils.getKeyValueLong(anchorInfo, VivoMediaMetricsHWContent.SubsystemPcmInfo.TOTAL_COUNT);
            String mute_ratio = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.SubsystemPcmInfo.MUTE_RATION);
            String adsp_pcm_info = VivoMediaMetricsUtils.getKeyValueString(anchorInfo, VivoMediaMetricsHWContent.SubsystemPcmInfo.ADSPPCM_INFO);
            appendDataHead();
            assembleOneNode(VivoMediaMetricsHWContent.AUDIOID, VivoMediaMetricsUtils.toStringBriefAudioId(audio_id));
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemPcmInfo.PCM_NODE, pcm_node);
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemPcmInfo.PCM_FLAG, pcm_flag);
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemPcmInfo.TS_PROCESS, ts_process);
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemPcmInfo.ADSP_CLK, adsp_clk);
            assembleOneNode("hal_streamtype", hal_streamtype);
            assembleOneNode("hal_device", hal_device);
            assembleOneNode("custom_key", custom_key);
            assembleOneNode(VivoMediaMetricsHWContent.EVENTTIME, String.valueOf(event_time));
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemPcmInfo.TOTAL_COUNT, String.valueOf(total_count));
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemPcmInfo.MUTE_RATION, mute_ratio);
            assembleOneNode(VivoMediaMetricsHWContent.SubsystemPcmInfo.ADSPPCM_INFO, adsp_pcm_info);
            setExtype(VivoMediaMetricsUtils.getKeyValueInt(anchorInfo, "extype"));
            appendDataTail();
            if (isCacheFull().booleanValue()) {
                VivoSubsystemPcmAnchor.this.mIsCacheReport = false;
                VivoSubsystemPcmAnchor.this.scheduleReportModeEvent(3, null, 0);
                VivoSubsystemPcmAnchor.this.scheduleReportModeEvent(4, null, 0);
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
                    new MediaMetrics.Item(SUBSYSTEM_PCMERROR).set(VivoMediaMetricsHWContent.KEY_EVENTLABEL, "00099|012").set(VivoMediaMetricsHWContent.KEY_EVENTTYPE, Integer.valueOf(mDataBlockControl.getExtype())).set(VivoMediaMetricsHWContent.KEY_CACHE_SUM_INFO, mDataBlockControl.getCacheSuminfo()).record();
                    VLog.d(TAG, "onReportAnchor() report: " + mDataBlockControl.getCacheSuminfo());
                    VLog.d(TAG, "onReportAnchor() add anchorInfo:" + mDataBlockControl.getDataSize());
                    mDataBlockControl.initDataBlock();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSubsystemPCMStartTimer() {
        if (mSubsystemPcmAnchorTimer != null) {
            mSubsystemPcmAnchorTimer.cancel();
            mSubsystemPcmAnchorTimer.start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSubsystemPCMStopTimer() {
        if (mSubsystemPcmAnchorTimer != null) {
            mSubsystemPcmAnchorTimer.cancel();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onPcmAnchorGetBtInfo(String keyValue) {
        AudioManager audioManager;
        if (!TextUtils.isEmpty(keyValue) && this.mBtDevice != null) {
            String result = this.mBtDevice.getParameters(keyValue);
            if (!TextUtils.isEmpty(result)) {
                boolean isSet = false;
                StringBuilder BtInfo = new StringBuilder();
                VLog.d(TAG, "onPcmAnchorGetBtInfo() keyValue:" + keyValue + ",result:" + result);
                if (result.contains("GlitchCountL2=")) {
                    int spos = result.indexOf("GlitchCountL2=");
                    String tkV = result.substring(spos, result.length());
                    VLog.d(TAG, "onPcmAnchorGetBtInfo() tkV:" + tkV);
                    Integer.valueOf(tkV.substring(tkV.indexOf("GlitchCountL2=") + String.valueOf("GlitchCountL2=").length(), tkV.indexOf("}"))).intValue();
                    String keyResult = tkV.substring(0, tkV.indexOf("}"));
                    BtInfo.append(keyResult);
                    BtInfo.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    isSet = true;
                }
                if (result.contains("ScoL2Count=")) {
                    int spos2 = result.indexOf("ScoL2Count=");
                    String tkV2 = result.substring(spos2, result.length());
                    VLog.d(TAG, "onPcmAnchorGetBtInfo() tkV:" + tkV2);
                    Integer.valueOf(tkV2.substring(tkV2.indexOf("ScoL2Count=") + String.valueOf("ScoL2Count=").length(), tkV2.indexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR))).intValue();
                    String keyResult2 = tkV2.substring(0, tkV2.indexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                    BtInfo.append(keyResult2);
                    BtInfo.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    isSet = true;
                }
                if (result.contains("GlitchCount=")) {
                    int spos3 = result.indexOf("GlitchCount=");
                    String tkV3 = result.substring(spos3, result.length());
                    VLog.d(TAG, "onPcmAnchorGetBtInfo() tkV:" + tkV3);
                    Integer.valueOf(tkV3.substring(tkV3.indexOf("GlitchCount=") + String.valueOf("GlitchCount=").length(), tkV3.indexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR))).intValue();
                    String keyResult3 = tkV3.substring(0, tkV3.indexOf(VivoWmsFoldUiUtil.COMMA_SEPARATOR));
                    BtInfo.append(keyResult3);
                    BtInfo.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    isSet = true;
                }
                if (result.contains("ScoL1Count=")) {
                    int spos4 = result.indexOf("ScoL1Count=");
                    String tkV4 = result.substring(spos4, result.length());
                    VLog.d(TAG, "onPcmAnchorGetBtInfo() tkV:" + tkV4);
                    Integer.valueOf(tkV4.substring(tkV4.indexOf("ScoL1Count=") + String.valueOf("ScoL1Count=").length(), tkV4.indexOf("}"))).intValue();
                    String keyResult4 = tkV4.substring(0, tkV4.indexOf("}"));
                    BtInfo.append(keyResult4);
                    BtInfo.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    isSet = true;
                }
                if (isSet && (audioManager = (AudioManager) this.mContext.getSystemService("audio")) != null) {
                    String setBtInfo = keyValue + "=" + BtInfo.toString();
                    VLog.d(TAG, "onPcmAnchorGetBtInfo() setBtInfo:" + setBtInfo);
                    audioManager.setParameters(setBtInfo);
                }
            }
        }
    }

    private class PcmAnchorBroadcastReceiver extends BroadcastReceiver {
        private PcmAnchorBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            Intent mIntent = new Intent(intent);
            String action = mIntent.getAction();
            VLog.d(VivoSubsystemPcmAnchor.TAG, "onReceive() action:" + action);
            if (TextUtils.isEmpty(action)) {
                return;
            }
            boolean pcmAnchrEnable = SystemProperties.getBoolean(VivoSubsystemPcmAnchor.VIVO_AUDIO_ANCHOR_BT_PCM_SWITCH, false);
            if (pcmAnchrEnable) {
                if (action.equals("android.bluetooth.a2dp.profile.action.PLAYING_STATE_CHANGED") || action.equals("android.bluetooth.headset.profile.action.AUDIO_STATE_CHANGED")) {
                    VivoSubsystemPcmAnchor.this.mBtDevice = (BluetoothDevice) intent.getParcelableExtra("android.bluetooth.device.extra.DEVICE");
                    int newState = intent.getIntExtra("android.bluetooth.profile.extra.STATE", -1);
                    String keyValue = "";
                    if (VivoSubsystemPcmAnchor.this.mBtDevice != null && action.equals("android.bluetooth.a2dp.profile.action.PLAYING_STATE_CHANGED") && newState == 11) {
                        keyValue = "getA2dpBqrInfo";
                    }
                    if (VivoSubsystemPcmAnchor.this.mBtDevice != null && action.equals("android.bluetooth.headset.profile.action.AUDIO_STATE_CHANGED") && newState == 10) {
                        keyValue = "getScoBqrInfo";
                    }
                    if (!TextUtils.isEmpty(keyValue)) {
                        VivoSubsystemPcmAnchor.this.scheduleReportModeEvent(5, keyValue, AnimationUtils.INDICATOR_HIDE_DURATION);
                    }
                }
            }
        }
    }
}
