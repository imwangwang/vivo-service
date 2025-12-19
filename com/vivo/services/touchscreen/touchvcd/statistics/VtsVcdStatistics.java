package com.vivo.services.touchscreen.touchvcd.statistics;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemClock;
import android.os.SystemProperties;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.touchscreen.TouchScreenHalInterface;
import com.vivo.services.touchscreen.touchvcd.AbsVtsVcdEvent;
import com.vivo.services.touchscreen.touchvcd.VtsVcdInjector;
import com.vivo.services.touchscreen.touchvcd.VtsVcdLabel;
import com.vivo.services.touchscreen.touchvcd.VtsVcdManager;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdGoodixFwParam;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL1Cache;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdL2Cache;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdStFwParam;
import com.vivo.services.touchscreen.touchvcd.cache.VtsVcdSynaFwParam;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Timer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONException;
import org.json.JSONObject;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;
import vivo.app.epm.ExceptionPolicyManager;

/* loaded from: classes.dex */
public class VtsVcdStatistics {
    private static final String ACTION_PACKAGE_TOUCH_EXCEPTION = "vivo.intent.action.touch_exception";
    private static final int THP_NOR_DROP_DATA = 0;
    private static final int THP_NOR_FILMMODE = 2;
    private static final int THP_NOR_IC_ERR_RST = 1;
    private static final int VTS_VCD_MAX_REPORT_SIZE = 8192;
    private AlarmManager alarmManager;
    private Handler mHandler;
    private long mLastTimstStamp;
    private int mScreenType;
    private int mThpDataTypeErrorCount;
    private VtsVcdHeatMap mVtsVcdHeatMap;
    private VtsVcdManager mVtsVcdManager;
    private VtsVcdWaterMode mVtsVcdWaterMode;
    private PendingIntent pendingIntent;
    private static String TAG = "VtsVcdStatistics";
    private static final boolean DEBUG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final long reportTime = SystemProperties.getLong("sys.touch.report.time", 14400000);
    private static final int[] mStatisticPeriodEventList = {VtsVcdMonitor.VTS_NL_DISCREEN_INTERFERENCE_ABN_EVENT, VtsVcdMonitor.VTS_NL_DIFF_JITTER_ABN_EVENT, VtsVcdMonitor.VTS_NL_ELECTRICITY_ABN_EVENT, 4000, 5000, VtsVcdMonitor.VTS_NL_VCODE_INPUT_METHED_CANCEL};
    private StringBuilder mElement = new StringBuilder();
    private StringBuilder mFwParam = new StringBuilder();
    private HashMap<String, String> mFwParamStatistics = new HashMap<>();
    private HashMap<String, String> mDiscreenInterferenceStatistics = new HashMap<>();
    private HashMap<String, String> mDiffJitterStatistics = new HashMap<>();
    private HashMap<String, String> mElectricityStatistics = new HashMap<>();
    private HashMap<String, String> mInputMethodCancelStatistics = new HashMap<>();
    private int[] mLastSecondPart = new int[39];
    private int mThirdPartIndex = 0;
    private long mTouchActionCount = 0;
    private final String VTS_TOUCH_DATA_COLLECT_ACTION = "android.intent.action.touchscreen.VtsVcdStatistics";
    private final String VTS_BBKLOG_ACTION_CHANGE = VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED;
    private StringBuffer mInputMethodCancelBuf = new StringBuffer();
    private int mInputMethodCancelCount = 0;
    private final BroadcastReceiver mReceiver = new BroadcastReceiver() { // from class: com.vivo.services.touchscreen.touchvcd.statistics.VtsVcdStatistics.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals("android.intent.action.touchscreen.VtsVcdStatistics")) {
                VtsVcdStatistics.this.mTouchActionCount++;
                VtsVcdStatistics.this.VLogi("receive VtsVcdStatistics action, mTouchActionCount:" + VtsVcdStatistics.this.mTouchActionCount);
                if (VtsVcdStatistics.this.mTouchActionCount % 6 == 0) {
                    for (int i = 0; i < VtsVcdStatistics.mStatisticPeriodEventList.length; i++) {
                        Message msg = Message.obtain();
                        msg.what = VtsVcdStatistics.mStatisticPeriodEventList[i];
                        msg.obj = null;
                        msg.arg1 = VtsVcdStatistics.this.mScreenType;
                        VtsVcdStatistics.this.mHandler.sendMessage(msg);
                    }
                    if (VtsVcdStatistics.this.mVtsVcdHeatMap != null) {
                        VtsVcdStatistics.this.mVtsVcdHeatMap.sendMessageReport();
                    }
                    if (VtsVcdStatistics.this.mVtsVcdWaterMode != null) {
                        VtsVcdStatistics.this.mVtsVcdWaterMode.sendMessageReport();
                    }
                    VtsVcdStatistics.this.mThpDataTypeErrorCount = 0;
                }
                Message msg2 = Message.obtain();
                msg2.what = 1009;
                msg2.obj = null;
                msg2.arg1 = VtsVcdStatistics.this.mScreenType;
                VtsVcdStatistics.this.mHandler.sendMessage(msg2);
                VtsVcdStatistics.this.VLogi("mReceiver, start VtsVcdStatistics Alarm! repeat period " + VtsVcdStatistics.reportTime);
                VtsVcdStatistics.this.alarmManager.setExact(2, SystemClock.elapsedRealtime() + VtsVcdStatistics.reportTime, VtsVcdStatistics.this.pendingIntent);
            }
        }
    };
    private VtsVcdMonitor.DispatchCache mListener = new VtsVcdMonitor.DispatchCache() { // from class: com.vivo.services.touchscreen.touchvcd.statistics.VtsVcdStatistics.3
        @Override // com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor.DispatchCache
        public void ReceiveMessage(int event, int screen, VtsVcdL1Cache vcdL1Cache, VtsVcdL2Cache vcdL2Cache) {
            if (!VtsVcdStatistics.this.isSupportEvent(event)) {
                return;
            }
            VtsVcdL1Cache cache = VtsVcdL1Cache.obtain();
            cache.initialize(vcdL1Cache);
            VtsVcdInjector.getInstance().getVtsVcdMonitor().dumpFrameData(event, screen, cache, false);
            Message msg = Message.obtain();
            if (event == 3009) {
                vcdL1Cache.vendorCfgtDataClear();
            }
            if (event == 3010) {
                vcdL1Cache.lgmDataClear();
            }
            msg.what = event;
            msg.obj = cache;
            msg.arg1 = screen;
            VtsVcdStatistics.this.mHandler.sendMessage(msg);
        }
    };
    private Timer mTimer = new Timer();
    private int mDiscreenInterferenceCount = 0;
    private int mDiffJitterCount = 0;
    private int mElectricityCount = 0;

    public VtsVcdStatistics(Looper looper, VtsVcdManager manager, int screen) throws NumberFormatException {
        this.mVtsVcdManager = null;
        this.mVtsVcdHeatMap = null;
        this.mVtsVcdWaterMode = null;
        this.mScreenType = 0;
        this.mThpDataTypeErrorCount = 0;
        this.mHandler = new WorkerHandler(looper);
        this.mVtsVcdManager = manager;
        this.mScreenType = screen;
        this.mThpDataTypeErrorCount = 0;
        this.mVtsVcdHeatMap = new VtsVcdHeatMap(looper, manager, screen);
        this.mVtsVcdWaterMode = new VtsVcdWaterMode(looper, manager, screen);
        VLogi("VtsVcdStatistics init");
        VtsVcdInjector.getInstance().getVtsVcdMonitor().registerCacheListener(this.mListener, screen);
        try {
            if (VtsVcdInjector.getInstance().getContext() != null) {
                VLogi("start VtsVcdStatistics Alarm! repeat period " + reportTime);
                this.alarmManager = (AlarmManager) VtsVcdInjector.getInstance().getContext().getSystemService("alarm");
                Intent intent = new Intent("android.intent.action.touchscreen.VtsVcdStatistics");
                this.pendingIntent = PendingIntent.getBroadcast(VtsVcdInjector.getInstance().getContext(), 0, intent, VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
                regiterBroadcastReceiver(VtsVcdInjector.getInstance().getContext());
                this.alarmManager.setExact(2, SystemClock.elapsedRealtime() + reportTime, this.pendingIntent);
            } else {
                VLogi("error, Context is null");
            }
        } catch (Exception e) {
            VLogi("start VtsVcdStatisticsAlarm Exception");
            e.printStackTrace();
        }
        internalTestSaveDiff();
        registerLogBroadcast(VtsVcdInjector.getInstance().getContext());
    }

    private void registerLogBroadcast(Context context) {
        if (context == null) {
            VLogi("registerLogBroadcast failed, context is null");
            return;
        }
        IntentFilter bbklogFilter = new IntentFilter();
        bbklogFilter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
        context.registerReceiver(new BroadcastReceiver() { // from class: com.vivo.services.touchscreen.touchvcd.statistics.VtsVcdStatistics.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                boolean status = "on".equals(intent.getStringExtra("adblog_status"));
                VtsVcdStatistics.this.VLogi("receive android.vivo.bbklog.action.CHANGED Broadcast, adblog_status:" + intent.getStringExtra("adblog_status"));
                if (action.equals(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED) && status) {
                    VtsVcdStatistics.this.VLogi("receive android.vivo.bbklog.action.CHANGED Broadcast");
                    VtsVcdStatistics.this.mHandler.postDelayed(new Runnable() { // from class: com.vivo.services.touchscreen.touchvcd.statistics.VtsVcdStatistics.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            VtsVcdStatistics.this.VLogi("receive, send msg!");
                            Message msg = Message.obtain();
                            msg.what = 5000;
                            msg.obj = null;
                            msg.arg1 = VtsVcdStatistics.this.mScreenType;
                            VtsVcdStatistics.this.mHandler.sendMessage(msg);
                        }
                    }, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                }
            }
        }, bbklogFilter, 2);
    }

    public void inputMethodCancelStatisticsSet(String str) {
        VLogi("inputMethodCancelStatisticsSet:" + str);
        if (this.mInputMethodCancelCount < 20) {
            this.mInputMethodCancelBuf.append("{").append(str);
            this.mInputMethodCancelBuf.append("},");
        }
        this.mInputMethodCancelCount++;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String inputMethodCancelStatisticsGet() {
        StringBuffer sbuf = new StringBuffer();
        sbuf.append("count:").append(this.mInputMethodCancelCount).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        sbuf.append(this.mInputMethodCancelBuf.toString());
        return sbuf.toString();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void internalTestSaveDiff() throws NumberFormatException {
        int logHealthState = -1;
        int usertype = SystemProperties.getInt("persist.sys.vivolog.usertype", -1);
        String bbkLogState = SystemProperties.get("persist.sys.vivolog.state", SystemAutoRecoverService.VALUE_SWITCH_OFF);
        String tsLogSwitch = TouchScreenHalInterface.touchScreenSysFileRead("ts_log_switch").replaceAll("[\\r\\n]", "");
        VLogi("usertype:" + usertype + ", ts_log_switch:" + tsLogSwitch + ", bbkLogState:" + bbkLogState);
        if (usertype == 1 && bbkLogState.equals("on") && tsLogSwitch.equals("0")) {
            try {
                String str = TouchScreenHalInterface.touchScreenSysFileRead("log_health_state").replaceAll("[\\r\\n]", "");
                VLogi("log_health_state = " + str);
                Pattern pattern = Pattern.compile("-?\\d+");
                Matcher matcher = pattern.matcher(str);
                while (matcher.find()) {
                    String healthStr = matcher.group();
                    logHealthState = Integer.parseInt(healthStr);
                    VLogi("logHealthState = " + logHealthState);
                    if (logHealthState != 1) {
                        return;
                    }
                }
                if (logHealthState == 1) {
                    TouchScreenHalInterface.touchScreenSysFileWrite("ts_log_switch", "2");
                    VLogi("ts_log_switch is " + TouchScreenHalInterface.touchScreenSysFileRead("ts_log_switch"));
                } else {
                    VLogi("error! logHealthState is " + logHealthState);
                }
            } catch (NumberFormatException e) {
                VLoge("NumberFormatException, set ts_log_switch error!");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 9 */
    public void vendorCfgDataReport(VtsVcdL1Cache cache) {
        int i;
        int cfgUpdateCount;
        int OTHER_DATA_SIZE;
        int pkgCount;
        int pkgCount2;
        int OTHER_DATA_SIZE2;
        byte[] vendorCfgReportData;
        long timestamp;
        int i2;
        ByteBuffer buffer;
        int reportDataLen = 12;
        byte[] vendorCfgReportData2 = cache.getVendorCfgData();
        int reportType = vendorCfgReportData2[0] & UnsignedBytes.MAX_VALUE;
        HashMap<String, String> vendorCfgDataMap = new HashMap<>();
        int remainDataLen = 0;
        int reportDataLen2 = 0;
        long timestamp2 = System.currentTimeMillis();
        StringBuilder reportDataSb = new StringBuilder();
        if (vendorCfgReportData2 == null) {
            return;
        }
        try {
            byte[] tempBytes = new byte[12];
            for (int reportType2 = 0; reportType2 < 12; reportType2++) {
                try {
                    tempBytes[reportType2] = vendorCfgReportData2[reportType2];
                } catch (Exception e) {
                    reportType = reportType;
                    VLogi("vendorCfgDataReport Exception");
                    return;
                }
            }
            try {
                ByteBuffer buffer2 = ByteBuffer.wrap(tempBytes);
                buffer2.order(ByteOrder.LITTLE_ENDIAN);
                int reportType3 = buffer2.getInt();
                try {
                    int cfgUpdateCount2 = buffer2.getInt();
                    int vendorCfgDataLen = buffer2.getInt();
                    remainDataLen = vendorCfgDataLen;
                    if (vendorCfgDataLen == 0) {
                        return;
                    }
                    try {
                        if (vendorCfgDataLen != cache.getVednorCfgDataLen() - 12) {
                            return;
                        }
                        if (vendorCfgDataLen % 8192 == 0) {
                            try {
                                i = vendorCfgDataLen / 8192;
                            } catch (Exception e2) {
                                reportType = reportType3;
                                VLogi("vendorCfgDataReport Exception");
                                return;
                            }
                        } else {
                            i = (vendorCfgDataLen / 8192) + 1;
                        }
                        int pkgCount3 = i;
                        int remainDataLen2 = 0;
                        int remainDataLen3 = remainDataLen;
                        while (remainDataLen2 < pkgCount3) {
                            byte[] tempBytes2 = tempBytes;
                            int reportDataLen3 = remainDataLen3 <= 8192 ? remainDataLen3 : 8192;
                            int j = 0;
                            while (j < reportDataLen3) {
                                int pkgCount4 = pkgCount3;
                                int remainDataLen4 = remainDataLen3;
                                try {
                                    reportDataSb.append(String.format("%02x", Byte.valueOf(vendorCfgReportData2[(remainDataLen2 * 8192) + j + reportDataLen])));
                                    j++;
                                    pkgCount3 = pkgCount4;
                                    remainDataLen3 = remainDataLen4;
                                } catch (Exception e3) {
                                    reportDataLen2 = reportDataLen3;
                                    reportType = reportType3;
                                    remainDataLen = remainDataLen4;
                                    VLogi("vendorCfgDataReport Exception");
                                    return;
                                }
                            }
                            int pkgCount5 = pkgCount3;
                            int remainDataLen5 = remainDataLen3;
                            try {
                                vendorCfgDataMap.put("Fw", Long.toHexString(cache.getFirmVersion()));
                                vendorCfgDataMap.put("lcmid", Long.toHexString(cache.getLcmId()));
                                vendorCfgDataMap.put(VivoJumpPromptController.DEEPLINK_PARAM_TIMESTAMP, String.valueOf(timestamp2));
                                vendorCfgDataMap.put("reportType", String.valueOf(reportType3));
                                vendorCfgDataMap.put("cfgUpdateCount", String.valueOf(cfgUpdateCount2));
                                vendorCfgDataMap.put("totalDataLen", String.valueOf(vendorCfgDataLen));
                                vendorCfgDataMap.put("pkgIndex", String.valueOf(remainDataLen2));
                                vendorCfgDataMap.put("pkgDataLen", String.valueOf(reportDataLen3));
                                vendorCfgDataMap.put("data", reportDataSb.toString());
                                if (this.mVtsVcdManager != null) {
                                    try {
                                        cfgUpdateCount = cfgUpdateCount2;
                                        OTHER_DATA_SIZE = reportDataLen;
                                        pkgCount = pkgCount5;
                                        pkgCount2 = vendorCfgDataLen;
                                        OTHER_DATA_SIZE2 = reportDataLen3;
                                        vendorCfgReportData = vendorCfgReportData2;
                                        timestamp = timestamp2;
                                        i2 = remainDataLen2;
                                        buffer = buffer2;
                                    } catch (Exception e4) {
                                        reportDataLen2 = reportDataLen3;
                                        reportType = reportType3;
                                        remainDataLen = remainDataLen5;
                                    }
                                    try {
                                        this.mVtsVcdManager.triggerVtsEvent(new VtsVendorCfgReportEvent(System.currentTimeMillis(), 0L, vendorCfgDataMap));
                                    } catch (Exception e5) {
                                        reportDataLen2 = OTHER_DATA_SIZE2;
                                        reportType = reportType3;
                                        remainDataLen = remainDataLen5;
                                        VLogi("vendorCfgDataReport Exception");
                                        return;
                                    }
                                } else {
                                    cfgUpdateCount = cfgUpdateCount2;
                                    OTHER_DATA_SIZE = reportDataLen;
                                    vendorCfgReportData = vendorCfgReportData2;
                                    timestamp = timestamp2;
                                    pkgCount = pkgCount5;
                                    OTHER_DATA_SIZE2 = reportDataLen3;
                                    pkgCount2 = vendorCfgDataLen;
                                    i2 = remainDataLen2;
                                    buffer = buffer2;
                                }
                                try {
                                    cfgUpdateCount2 = cfgUpdateCount;
                                    try {
                                        VLogi("config update count:" + cfgUpdateCount2 + "  pkg index:" + i2 + "  reportDataLen:" + OTHER_DATA_SIZE2);
                                        reportDataSb.setLength(0);
                                        vendorCfgDataMap.clear();
                                        remainDataLen3 = remainDataLen5 - OTHER_DATA_SIZE2;
                                        remainDataLen2 = i2 + 1;
                                        buffer2 = buffer;
                                        vendorCfgDataLen = pkgCount2;
                                        tempBytes = tempBytes2;
                                        vendorCfgReportData2 = vendorCfgReportData;
                                        pkgCount3 = pkgCount;
                                        reportDataLen = OTHER_DATA_SIZE;
                                        timestamp2 = timestamp;
                                    } catch (Exception e6) {
                                        reportDataLen2 = OTHER_DATA_SIZE2;
                                        reportType = reportType3;
                                        remainDataLen = remainDataLen5;
                                        VLogi("vendorCfgDataReport Exception");
                                        return;
                                    }
                                } catch (Exception e7) {
                                    reportDataLen2 = OTHER_DATA_SIZE2;
                                    reportType = reportType3;
                                    remainDataLen = remainDataLen5;
                                }
                            } catch (Exception e8) {
                                reportDataLen2 = reportDataLen3;
                                reportType = reportType3;
                                remainDataLen = remainDataLen5;
                            }
                        }
                    } catch (Exception e9) {
                        reportType = reportType3;
                    }
                } catch (Exception e10) {
                    reportType = reportType3;
                }
            } catch (Exception e11) {
                reportType = reportType;
            }
        } catch (Exception e12) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 7 */
    public void thpNormalDataReport(VtsVcdL1Cache cache) throws JSONException {
        ByteBuffer buffer;
        int cmd;
        byte[] thpNormalData = cache.getThpNormalData();
        int thpNormalDataLen = cache.getThpNormalDataLen();
        HashMap<String, String> thpNormalDataMap = new HashMap<>();
        if (thpNormalData != null && thpNormalDataLen > 0) {
            try {
                buffer = ByteBuffer.wrap(thpNormalData);
                try {
                    buffer.order(ByteOrder.LITTLE_ENDIAN);
                    cmd = buffer.get();
                } catch (Exception e) {
                }
            } catch (Exception e2) {
            }
            try {
                VLogi("get normal report cmd:" + cmd);
                switch (cmd) {
                    case 0:
                        StringBuilder dropString = new StringBuilder();
                        int dropDataLen = buffer.getInt();
                        for (int i = 0; i < dropDataLen; i++) {
                            dropString.append(String.format("%02x", Byte.valueOf(buffer.get())));
                        }
                        VLogi("drop channel data:" + dropString.toString());
                        thpNormalDataMap.put("Fw", Long.toHexString(cache.getFirmVersion()));
                        thpNormalDataMap.put("lcmid", Long.toHexString(cache.getLcmId()));
                        thpNormalDataMap.put("dropData", dropString.toString());
                        thpNormalDataMap.put("version", "2");
                        if (this.mVtsVcdManager != null) {
                            this.mVtsVcdManager.triggerVtsEvent(new VtsThpNormalDataReportEvent(System.currentTimeMillis(), 0L, thpNormalDataMap, VtsVcdLabel.EventNameChannelEvent, VtsVcdLabel.LabelVcodeChannelEvent));
                            break;
                        }
                        break;
                    case 1:
                        int rstCnt = buffer.getInt();
                        VLogi("ic reset count:" + rstCnt);
                        thpNormalDataMap.put("Fw", Long.toHexString(cache.getFirmVersion()));
                        thpNormalDataMap.put("lcmid", Long.toHexString(cache.getLcmId()));
                        thpNormalDataMap.put("unexpected_reset_times", Integer.toString(rstCnt));
                        thpNormalDataMap.put("version", "1");
                        if (this.mVtsVcdManager != null) {
                            this.mVtsVcdManager.triggerVtsEvent(new VtsThpNormalDataReportEvent(System.currentTimeMillis(), 0L, thpNormalDataMap, VtsVcdLabel.EventNameUnexpectResetEvent, VtsVcdLabel.LabelVcodeUnexpectResetEvent));
                            break;
                        }
                        break;
                    case 2:
                        double single_peak = buffer.getDouble();
                        long mode0_cnt = buffer.getLong();
                        long mode1_cnt = buffer.getLong();
                        long mode2_cnt = buffer.getLong();
                        long mode3_cnt = buffer.getLong();
                        long modechange_cnt = buffer.getLong();
                        long all_operation_cnt = buffer.getLong();
                        double avr_peak = buffer.getDouble();
                        byte last_touch_num = buffer.get();
                        JSONObject obj = new JSONObject();
                        try {
                            obj.put("single_peak", single_peak);
                            obj.put("mode0_cnt", mode0_cnt);
                            obj.put("mode1_cnt", mode1_cnt);
                            obj.put("mode2_cnt", mode2_cnt);
                            try {
                                obj.put("mode3_cnt", mode3_cnt);
                                try {
                                    obj.put("modechange_cnt", modechange_cnt);
                                    try {
                                        obj.put("all_operation_cnt", all_operation_cnt);
                                        obj.put("avr_peak", avr_peak);
                                        obj.put("last_touch_num", (int) last_touch_num);
                                        VLogi("FILM_MODE info:" + obj.toString());
                                        thpNormalDataMap.put("Fw", Long.toHexString(cache.getFirmVersion()));
                                        thpNormalDataMap.put("lcmid", Long.toHexString(cache.getLcmId()));
                                        thpNormalDataMap.put("mode", "FILM_MODE");
                                        thpNormalDataMap.put("data", obj.toString());
                                        if (this.mVtsVcdManager != null) {
                                            VtsVcdManager vtsVcdManager = this.mVtsVcdManager;
                                            long mode0_cnt2 = System.currentTimeMillis();
                                            vtsVcdManager.triggerVtsEvent(new VtsThpNormalDataReportEvent(mode0_cnt2, 0L, thpNormalDataMap, VtsVcdLabel.EventNameIcModeEvent, VtsVcdLabel.LabelVcodeIcModeEvent));
                                            break;
                                        } else {
                                            break;
                                        }
                                    } catch (JSONException e3) {
                                        VLoge("film mode data json parse error!");
                                        return;
                                    }
                                } catch (JSONException e4) {
                                }
                            } catch (JSONException e5) {
                            }
                        } catch (JSONException e6) {
                        }
                }
            } catch (Exception e7) {
                VLogi("thpNormalDataReport Exception");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void thpDataTypeError(VtsVcdL1Cache cache) {
        VLogi("thpDataTypeError  entry.. mThpDataTypeErrorCount:" + this.mThpDataTypeErrorCount);
        int i = this.mThpDataTypeErrorCount;
        this.mThpDataTypeErrorCount = i + 1;
        if (i < 3) {
            Intent intent = new Intent(ACTION_PACKAGE_TOUCH_EXCEPTION);
            intent.setFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
            intent.putExtra("touch_log_path", "/data/vendor/touchscreen/vtslog_f/");
            VtsVcdInjector.getInstance().getContext().sendBroadcast(intent);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void vendorLgmDataReport(VtsVcdL1Cache cache) {
        System.currentTimeMillis();
        HashMap<String, String> vendorLgmDataMap = new HashMap<>();
        byte[] vendorLgmData = cache.getLgmData();
        StringBuilder sb = new StringBuilder();
        for (byte b : vendorLgmData) {
            sb.append(String.format("%02x", Byte.valueOf(b)));
        }
        String data_to_str = sb.toString();
        VLogi("vendorLgmDataReport test 1.0");
        VLogi("vendorLgmData.length" + vendorLgmData.length);
        vendorLgmDataMap.put("Fw", Long.toHexString(cache.getFirmVersion()));
        vendorLgmDataMap.put("lcmid", Long.toHexString(cache.getLcmId()));
        vendorLgmDataMap.put("LgmDataFrameState", Long.toString(cache.getLgmDataFrameState()));
        vendorLgmDataMap.put("LgmDataFrameCount", Long.toString(cache.getLgmDataFrameCount()));
        vendorLgmDataMap.put("LgmDataFristFrameTime", Long.toString(cache.getLgmDataFristFrameTime()));
        vendorLgmDataMap.put("LgmDiffData", data_to_str);
        vendorLgmDataMap.put("Version", "1.0");
        if (this.mVtsVcdManager != null) {
            this.mVtsVcdManager.triggerVtsEvent(new VtsLgmDataReportEvent(System.currentTimeMillis(), 0L, vendorLgmDataMap));
        }
        vendorLgmDataMap.clear();
    }

    private void regiterBroadcastReceiver(Context context) {
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.intent.action.touchscreen.VtsVcdStatistics");
        context.registerReceiver(this.mReceiver, filter, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSupportEvent(int event) {
        if (event == 1001 || event == 1009 || event == 3004 || event == 3005) {
            return true;
        }
        if ((event >= 4000 && event < 4024) || event == 3006 || event == 3009 || event == 3010 || event == 3012 || event == 3013) {
            return true;
        }
        return false;
    }

    public class VtsBattleStatisticsEvent extends AbsVtsVcdEvent {
        public VtsBattleStatisticsEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsBattleStatisticsEvent, VtsVcdLabel.Label_Vcode_VtsBattleStatisticsEvent);
            putHashMap(info);
        }
    }

    public class VtsFwParamStatisticsEvent extends AbsVtsVcdEvent {
        public VtsFwParamStatisticsEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsFwParamStatisticsEvent, VtsVcdLabel.Label_VCode_VtsFwParamStatisticsEvent);
            putHashMap(info);
        }
    }

    public class VtsDiscreenInterferenceStatisticsEvent extends AbsVtsVcdEvent {
        public VtsDiscreenInterferenceStatisticsEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsDiscreenInterferenceStatisticsEvent, VtsVcdLabel.Label_VCode_VtsDiscreenInterferenceStatisticsEvent);
            putHashMap(info);
        }
    }

    public class VtsDiffJitterStatisticsEvent extends AbsVtsVcdEvent {
        public VtsDiffJitterStatisticsEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsDiffJitterStatisticsEvent, VtsVcdLabel.Label_VCode_VtsDiffJitterStatisticsEvent);
            putHashMap(info);
        }
    }

    public class VtsElectricityStatisticsEvent extends AbsVtsVcdEvent {
        public VtsElectricityStatisticsEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_VtsElectricityStatisticsEvent, VtsVcdLabel.Label_VCode_VtsElectricityStatisticsEvent);
            putHashMap(info);
        }
    }

    public class VtsInputMethodCancelStatisticsEvent extends AbsVtsVcdEvent {
        public VtsInputMethodCancelStatisticsEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.EventNameInputMethodCancelEvent, VtsVcdLabel.LabelVcodeNgPannelEvent);
            putHashMap(info);
        }
    }

    public class VtsVendorCfgReportEvent extends AbsVtsVcdEvent {
        public VtsVendorCfgReportEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.EventNameVendorCfgReport, VtsVcdLabel.LabelVcodeVendorCfgReport);
            putHashMap(info);
        }
    }

    public class VtsThpNormalDataReportEvent extends AbsVtsVcdEvent {
        public VtsThpNormalDataReportEvent(long startTime, long duration, HashMap<String, String> info, String EventName, String LabelVcode) {
            super(startTime, duration, EventName, LabelVcode);
            putHashMap(info);
        }
    }

    public class VtsLgmDataReportEvent extends AbsVtsVcdEvent {
        public VtsLgmDataReportEvent(long startTime, long duration, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.Event_Name_Lgm_Data, VtsVcdLabel.Label_Vcode_Lgm_Data_Report);
            putHashMap(info);
        }
    }

    public class VtsVcodeEvent extends AbsVtsVcdEvent {
        public VtsVcodeEvent(long startTime, long duration, int id, HashMap<String, String> info) {
            super(startTime, duration, VtsVcdLabel.getEventName(id), VtsVcdLabel.getLabelVcode(id));
            putHashMap(info);
        }
    }

    private void VtsTraceReport(long cost) {
        long now = SystemClock.elapsedRealtime();
        ContentValues cv = new ContentValues();
        cv.put("jank_type", (Integer) 7);
        cv.put("uid", Integer.valueOf(Process.myUid()));
        cv.put("drop_time", Integer.valueOf((int) cost));
        cv.put("scene_id", "vtsthp_fifo_is_full");
        VLogi("VtsTraceReport...");
        ExceptionPolicyManager.getInstance().reportEvent(2001, now, cv);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void triggerVtsTrace(VtsVcdL1Cache cache, int id) {
        switch (id) {
            case VtsVcdMonitor.VTS_NL_VCODE_NGPANNEL_EVENT /* 4006 */:
                HashMap<String, String> vcodeParams = cache.getVcodeParams();
                if (vcodeParams != null && vcodeParams.containsKey("touch_fail_flag") && vcodeParams.get("touch_fail_flag").equals("1")) {
                    VLogi("touch_fail_flag=1, fifo is full, report trace.");
                    VtsTraceReport(3000L);
                    break;
                }
                break;
        }
    }

    private class WorkerHandler extends Handler {
        public WorkerHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws JSONException, NumberFormatException {
            int id = msg.what;
            int screen = msg.arg1;
            VtsVcdL1Cache cache = (VtsVcdL1Cache) msg.obj;
            switch (id) {
                case 1001:
                    cache.recycle();
                    break;
                case 1009:
                    if (cache != null) {
                        VtsVcdStatistics.this.groupFwParam(cache);
                        cache.recycle();
                        break;
                    } else if (VtsVcdStatistics.this.mFwParam.length() > 0) {
                        VtsVcdStatistics.this.mFwParamStatistics.put("ListInfo", VtsVcdStatistics.this.mFwParam.toString());
                        VtsVcdStatistics.this.mFwParamStatistics.put(VtsVcdManager.KEY_TOUCH_COMMON_INFO.KEY_IC_TYPE, VtsVcdStatistics.this.mVtsVcdManager.getIcType(screen));
                        VtsVcdStatistics.this.mFwParamStatistics.putAll(VtsVcdStatistics.this.mVtsVcdManager.getTouchCommonInfo(screen));
                        VtsVcdStatistics.this.mVtsVcdManager.triggerVtsEvent(VtsVcdStatistics.this.new VtsFwParamStatisticsEvent(0L, 0L, VtsVcdStatistics.this.mFwParamStatistics));
                        VtsVcdStatistics.this.mFwParamStatistics.clear();
                        VtsVcdStatistics.this.mFwParam.delete(0, VtsVcdStatistics.this.mFwParam.length());
                        VtsVcdStatistics.this.mLastTimstStamp = 0L;
                        break;
                    }
                    break;
                case VtsVcdMonitor.VTS_NL_DISCREEN_INTERFERENCE_ABN_EVENT /* 3004 */:
                    if (cache == null) {
                        VtsVcdStatistics.this.mDiscreenInterferenceStatistics.putAll(VtsVcdStatistics.this.mVtsVcdManager.getTouchCommonInfo(screen));
                        VtsVcdStatistics.this.mDiscreenInterferenceStatistics.put("DiscreenInterfereenAbnCount", Integer.toString(VtsVcdStatistics.this.mDiscreenInterferenceCount));
                        VtsVcdStatistics.this.mVtsVcdManager.triggerVtsEvent(VtsVcdStatistics.this.new VtsDiscreenInterferenceStatisticsEvent(0L, 0L, VtsVcdStatistics.this.mDiscreenInterferenceStatistics));
                        VtsVcdStatistics.this.mDiscreenInterferenceCount = 0;
                        VtsVcdStatistics.this.mDiscreenInterferenceStatistics.clear();
                        break;
                    } else if (cache.getDiscreenInterferenceState()) {
                        VtsVcdStatistics.this.mDiscreenInterferenceCount++;
                        if (VtsVcdStatistics.this.mDiscreenInterferenceCount <= 2) {
                            VtsVcdStatistics.this.sendLogSystemEventToKernel(screen, VtsVcdMonitor.VTS_NL_DISCREEN_INTERFERENCE_ABN_EVENT, VtsVcdLabel.Label_VCode_VtsDiscreenInterferenceStatisticsEvent);
                            break;
                        }
                    }
                    break;
                case VtsVcdMonitor.VTS_NL_DIFF_JITTER_ABN_EVENT /* 3005 */:
                    if (cache == null) {
                        VtsVcdStatistics.this.mDiffJitterStatistics.putAll(VtsVcdStatistics.this.mVtsVcdManager.getTouchCommonInfo(screen));
                        VtsVcdStatistics.this.mDiffJitterStatistics.put("DiffJitterAbnCount", Integer.toString(VtsVcdStatistics.this.mDiffJitterCount));
                        VtsVcdStatistics.this.mVtsVcdManager.triggerVtsEvent(VtsVcdStatistics.this.new VtsDiffJitterStatisticsEvent(0L, 0L, VtsVcdStatistics.this.mDiffJitterStatistics));
                        VtsVcdStatistics.this.mDiffJitterCount = 0;
                        VtsVcdStatistics.this.mDiffJitterStatistics.clear();
                        break;
                    } else if (cache.getDiffJitterState()) {
                        VtsVcdStatistics.this.mDiffJitterCount++;
                        if (VtsVcdStatistics.this.mDiffJitterCount <= 2) {
                            VtsVcdStatistics.this.sendLogSystemEventToKernel(screen, VtsVcdMonitor.VTS_NL_DIFF_JITTER_ABN_EVENT, VtsVcdLabel.Label_VCode_VtsDiffJitterStatisticsEvent);
                            break;
                        }
                    }
                    break;
                case VtsVcdMonitor.VTS_NL_ELECTRICITY_ABN_EVENT /* 3006 */:
                    if (cache == null) {
                        VtsVcdStatistics.this.mElectricityStatistics.putAll(VtsVcdStatistics.this.mVtsVcdManager.getTouchCommonInfo(screen));
                        VtsVcdStatistics.this.mElectricityStatistics.put("ElectricityAbnCount", Integer.toString(VtsVcdStatistics.this.mElectricityCount));
                        VtsVcdStatistics.this.mVtsVcdManager.triggerVtsEvent(VtsVcdStatistics.this.new VtsElectricityStatisticsEvent(0L, 0L, VtsVcdStatistics.this.mElectricityStatistics));
                        VtsVcdStatistics.this.mElectricityCount = 0;
                        VtsVcdStatistics.this.mElectricityStatistics.clear();
                        break;
                    } else if (cache.getElectricityState()) {
                        VtsVcdStatistics.this.mElectricityCount++;
                        if (VtsVcdStatistics.this.mElectricityCount <= 2) {
                            VtsVcdStatistics.this.sendLogSystemEventToKernel(screen, VtsVcdMonitor.VTS_NL_ELECTRICITY_ABN_EVENT, VtsVcdLabel.Label_VCode_VtsElectricityStatisticsEvent);
                            break;
                        }
                    }
                    break;
                case VtsVcdMonitor.VTS_NL_VCODE_VENDOR_CFG_REPORT /* 3009 */:
                    if (cache != null) {
                        VtsVcdStatistics.this.vendorCfgDataReport(cache);
                        break;
                    }
                    break;
                case VtsVcdMonitor.VTS_NL_VCODE_LGM_DATA_REPORT /* 3010 */:
                    if (cache != null) {
                        VtsVcdStatistics.this.vendorLgmDataReport(cache);
                        break;
                    }
                    break;
                case VtsVcdMonitor.VTS_NL_VCODE_INPUT_METHED_CANCEL /* 3011 */:
                    VtsVcdStatistics.this.mInputMethodCancelStatistics.putAll(VtsVcdStatistics.this.mVtsVcdManager.getTouchCommonInfo(screen));
                    VtsVcdStatistics.this.mInputMethodCancelStatistics.put("InputMethodCancel", VtsVcdStatistics.this.inputMethodCancelStatisticsGet());
                    VtsVcdStatistics.this.mVtsVcdManager.triggerVtsEvent(VtsVcdStatistics.this.new VtsInputMethodCancelStatisticsEvent(0L, 0L, VtsVcdStatistics.this.mInputMethodCancelStatistics));
                    VtsVcdStatistics.this.mInputMethodCancelCount = 0;
                    VtsVcdStatistics.this.mInputMethodCancelBuf.setLength(0);
                    VtsVcdStatistics.this.mInputMethodCancelStatistics.clear();
                    break;
                case VtsVcdMonitor.VTS_NL_VCODE_THP_NORMAL_DATA /* 3012 */:
                    if (cache != null) {
                        VtsVcdStatistics.this.thpNormalDataReport(cache);
                        break;
                    }
                    break;
                case VtsVcdMonitor.VTS_NL_VCODE_DATATYPE_ERROR /* 3013 */:
                    if (cache != null) {
                        VtsVcdStatistics.this.thpDataTypeError(cache);
                        break;
                    }
                    break;
                case 4000:
                    VtsVcdInjector.getInstance().getVtsVcdNetLink().sendEventToKernel(screen, 4000, "VTS_NL_VCODE_INFO_EVENT");
                    break;
                case 4001:
                case 4002:
                case 4003:
                case VtsVcdMonitor.VTS_NL_VCODE_UNEXPECT_RESET_EVENT /* 4004 */:
                case VtsVcdMonitor.VTS_NL_VCODE_PROX_EVENT /* 4005 */:
                case VtsVcdMonitor.VTS_NL_VCODE_NGPANNEL_EVENT /* 4006 */:
                case VtsVcdMonitor.VTS_NL_VCODE_HSYNC_EVENT /* 4007 */:
                case VtsVcdMonitor.VTS_NL_VCODE_IC_MODE_EVENT /* 4008 */:
                case VtsVcdMonitor.VTS_NL_VCODE_INT_COSTTIME /* 4009 */:
                case VtsVcdMonitor.VTS_NL_VCODE_LARGE_PRESS /* 4010 */:
                case VtsVcdMonitor.VTS_NL_VCODE_MULTI_TOUCH /* 4011 */:
                case VtsVcdMonitor.VTS_NL_VCODE_PRESS_AREA /* 4012 */:
                case VtsVcdMonitor.VTS_NL_VCODE_EDGE_REJECT_FAIL /* 4014 */:
                case VtsVcdMonitor.VTS_NL_VCODE_HANDLE_COST /* 4016 */:
                case VtsVcdMonitor.VTS_NL_VCODE_FIVE_MORE_TOUCH /* 4017 */:
                case VtsVcdMonitor.VTS_NL_VCODE_GESTURE_SWITCH_COUNT /* 4018 */:
                case VtsVcdMonitor.VTS_NL_VCODE_TOUCH_PALM_SILENCE /* 4019 */:
                case VtsVcdMonitor.VTS_NL_VCODE_TOUCH_HIGH_REPORT_DURATION /* 4020 */:
                case VtsVcdMonitor.VTS_NL_VCODE_GAME_TOUCH_INFO /* 4021 */:
                case VtsVcdMonitor.VTS_NL_VCODE_DCLICK_MISIDENTIFY /* 4022 */:
                case VtsVcdMonitor.VTS_NL_VCODE_SCLICK_COORD /* 4023 */:
                    if (cache != null && cache.getVcodeParams() != null && cache.getVcodeParams().size() > 0) {
                        VtsVcdStatistics.this.VLogi("msg:" + VtsVcdLabel.getLabelVcode(id) + " " + cache.getVcodeParams());
                        VtsVcdStatistics.this.mVtsVcdManager.triggerVtsEvent(VtsVcdStatistics.this.new VtsVcodeEvent(System.currentTimeMillis(), 0L, id, cache.getVcodeParams()));
                        VtsVcdStatistics.this.triggerVtsTrace(cache, id);
                        break;
                    }
                    break;
                case 5000:
                    VtsVcdStatistics.this.internalTestSaveDiff();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendLogSystemEventToKernel(int screen, int event, String action) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void groupFwParam(VtsVcdL1Cache cache) {
        long currentTimeStamp = System.currentTimeMillis();
        switch (cache.getIcType()) {
            case 1:
                VtsVcdStFwParam stFwParam = (VtsVcdStFwParam) cache.getFwParam();
                if (stFwParam == null) {
                    VLogi("null stFwParam");
                    break;
                } else {
                    this.mElement.append("{").append(currentTimeStamp).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    this.mElement.append(stFwParam.getFwParam2()).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    this.mElement.append(stFwParam.getFwParam3()).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    this.mElement.append(stFwParam.getFwParam4()).append("}").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    this.mFwParam.append((CharSequence) this.mElement);
                    this.mElement.delete(0, this.mElement.length());
                    break;
                }
            case 2:
                VtsVcdSynaFwParam synaFwParam = (VtsVcdSynaFwParam) cache.getFwParam();
                if (synaFwParam == null) {
                    VLogi("null SynaFwParam");
                    break;
                } else {
                    this.mElement.append("{").append(currentTimeStamp).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    for (int e : synaFwParam.getSecondPart()) {
                        this.mElement.append(e).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    }
                    this.mElement.append("}").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    this.mFwParam.append((CharSequence) this.mElement);
                    this.mElement.delete(0, this.mElement.length());
                    break;
                }
            case 4:
                VtsVcdGoodixFwParam goodixFwParam = (VtsVcdGoodixFwParam) cache.getFwParam();
                if (goodixFwParam == null) {
                    VLogi("null GoodixFwParam");
                    break;
                } else {
                    this.mElement.append("{").append(currentTimeStamp).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    for (int e2 : goodixFwParam.getDebugInfo()) {
                        this.mElement.append(e2).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    }
                    this.mElement.append("}").append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    this.mFwParam.append((CharSequence) this.mElement);
                    this.mElement.delete(0, this.mElement.length());
                    break;
                }
        }
    }

    protected void VLogi(String s) {
        VLog.i(TAG, s);
    }

    protected void VLoge(String s) {
        VLog.e(TAG, s);
    }

    protected void VLogd(String s) {
        if (DEBUG) {
            VLog.d(TAG, s);
        }
    }
}
