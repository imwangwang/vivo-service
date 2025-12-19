package com.android.server.net.watchlist.vivonetevolve.vlqoe;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.telephony.IVivoTelephony;
import android.telephony.VivoTelephonyManager;
import android.text.TextUtils;
import com.android.internal.telephony.ITelephony;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer;
import com.android.server.net.watchlist.vivonetevolve.netsyn.VivoNetSynServer$ServerNetQoeListener$$ExternalSyntheticLambda0;
import com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLScenarioMonitor;
import com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLStuckMonitor;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoVLQoeServer extends Handler implements VivoNetEvolveConstants {
    private static final int MSG_EVENT_APP_NETQOE_SCORE_UPDATE = 6;
    private static final int MSG_EVENT_DEV_NETQOE_SCORE_UPDATE = 5;
    private static final int MSG_EVENT_FORE_APP_CHANGED = 3;
    private static final int MSG_EVENT_INSTALL_APP_CHANGED = 2;
    private static final int MSG_EVENT_NET_TYPE_CHANGED = 4;
    private static final int MSG_EVENT_REGISTER_ALL_EVENTS = 1;
    private static final int MSG_EVENT_VL_SCENARIO_CHANGED = 7;
    private static final int MSG_EVENT_VL_STUCK_START = 8;
    private static final int MSG_EVENT_VL_STUCK_STOP = 9;
    private static final int NET_QOE_LEVEL_0_10 = 0;
    private static final int NET_QOE_LEVEL_10_20 = 1;
    private static final int NET_QOE_LEVEL_20_30 = 2;
    private static final int NET_QOE_LEVEL_30_40 = 3;
    private static final int NET_QOE_LEVEL_40_50 = 4;
    private static final int NET_QOE_LEVEL_50_60 = 5;
    private static final int NET_QOE_LEVEL_60_70 = 6;
    private static final int NET_QOE_LEVEL_70_80 = 7;
    private static final int NET_QOE_LEVEL_80_90 = 8;
    private static final int NET_QOE_LEVEL_90_100 = 9;
    private static final int NET_QOE_LEVEL_MAX = 10;
    private static final int NET_QOE_STUCK_PREDICT_MATCHED = 2;
    private static final int NET_QOE_STUCK_PREDICT_MISMATCH = 1;
    private static final int NET_QOE_STUCK_PREDICT_TYPE_MAX = 3;
    private static final int NET_QOE_STUCK_PREDICT_UNCOVER = 0;
    private static final int SCEN_NET_CLASS_MAX = 9;
    private static final int SCEN_NET_LIVE_IN_CELL = 7;
    private static final int SCEN_NET_LIVE_IN_NONE = 6;
    private static final int SCEN_NET_LIVE_IN_WIFI = 8;
    private static final int SCEN_NET_NONE_IN_CELL = 1;
    private static final int SCEN_NET_NONE_IN_NONE = 0;
    private static final int SCEN_NET_NONE_IN_WIFI = 2;
    private static final int SCEN_NET_VIDEO_IN_CELL = 4;
    private static final int SCEN_NET_VIDEO_IN_NONE = 3;
    private static final int SCEN_NET_VIDEO_IN_WIFI = 5;
    private static final String TAG = "VNE-VVLQS";
    private static final int VL_VDC_TYPE_DISTRIBUTION = 0;
    private static final int VL_VDC_TYPE_STUCK_INFO = 1;
    private static final String VL_VDC_VERSION = "1.0";
    public static final int WLAN0_INTERFACE = 1;
    public static final int WLAN1_INTERFACE = 2;
    private Map<Integer, VLAppInfo> mConcernVLAppInfo;
    private List<String> mConcernVLAppNames;
    private Context mContext;
    private int mCurVLAppScen;
    private long mCurVLAppScenNetBeginRealTime;
    private int mDefaultNetType;
    private LinkedList<VivoNetEvolveConstants.VneNetQoeScore> mDevNetQoeScore;
    private Set<Integer> mForegroundUids;
    private ITelephony mITelephony;
    private Method mMethodGetSystemCommonInfo;
    private Method mMethodGetWifiCommonInfo;
    private Method mMethodGetWifiGeneralCommonInfo;
    private Method mMethodGetWifiL2CommonInfo;
    private Method mMethodGetWifiL3CommonInfo;
    private VLNetQoeListener mNetQoeListener;
    private int[] mNetQoeStuckPredictDistribution;
    private VivoNetEvolveConstants.NetvalidListener mNetvalidlistener;
    private BroadcastReceiver mPackageChangeReceiver;
    private PackageManager mPackageManager;
    private long mRunningVLAppDuration;
    private long mRunningVLAppForeRealTime;
    private long mRunningVLAppForeUnixTime;
    private Set<Integer> mRunningVLAppUids;
    private VivoNetEvolveConstants.UidStateListener mUidStateListener;
    private VLAppStuckRecord mVLAppCurStuckRecord;
    private Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetQoeScore>> mVLAppNetQoeScore;
    private int[] mVLAppNetQoeScoreDistribution;
    private Map<Integer, Long> mVLAppNetQoeStuckPredictTime;
    private long[] mVLAppScenNetDistribution;
    private VivoVLScenarioMonitor mVLScenarioMonitor;
    private List<VivoVLStuckMonitor> mVLStuckMonitors;
    private VivoVLTelephonyCallback mVLTelephonyCallback;
    private VivoNetEvolve mVNE;
    private VivoTelephonyManager mVivoTelephonyManager;
    private WifiManager mWifiManager;
    private Class mWifiManagerClass;

    private static class VLAppInfo {
        public String mAppName;
        public String mAppVersion;

        private VLAppInfo() {
            this.mAppName = "";
            this.mAppVersion = "";
        }
    }

    private static class VLAppStuckRecord {
        public boolean mNetQoeCovered;
        public VivoNetEvolveConstants.VneNetQoeScore mRecovAppNetQoeScore;
        public Map<String, String> mRecovCellDetail;
        public VivoNetEvolveConstants.VneNetQoeScore mRecovDevNetQoeScore;
        public int mRecovNet;
        public int mRecovScen;
        public int mRecovType;
        public Map<String, String> mRecovWifiDetail;
        public String mStuckAppName;
        public VivoNetEvolveConstants.VneNetQoeScore mStuckAppNetQoeScore;
        public int mStuckAppUid;
        public String mStuckAppVersion;
        public long mStuckBeginRealTime;
        public long mStuckBeginUnixTime;
        public Map<String, String> mStuckCellDetail;
        public VivoNetEvolveConstants.VneNetQoeScore mStuckDevNetQoeScore;
        public long mStuckDuration;
        public int mStuckNet;
        public int mStuckScen;
        public int mStuckType;
        public Map<String, String> mStuckWifiDetail;
        public long mVLAppForeUnixTime;

        private VLAppStuckRecord() {
            this.mStuckAppUid = -1;
            this.mStuckAppName = "";
            this.mStuckAppVersion = "";
            this.mVLAppForeUnixTime = 0L;
            this.mStuckBeginUnixTime = 0L;
            this.mStuckBeginRealTime = 0L;
            this.mStuckDuration = 0L;
            this.mNetQoeCovered = false;
            this.mStuckScen = 0;
            this.mStuckNet = 0;
            this.mStuckType = 0;
            this.mStuckAppNetQoeScore = null;
            this.mStuckDevNetQoeScore = null;
            this.mStuckCellDetail = new HashMap();
            this.mStuckWifiDetail = new HashMap();
            this.mRecovScen = 0;
            this.mRecovNet = 0;
            this.mRecovType = 0;
            this.mRecovAppNetQoeScore = null;
            this.mRecovDevNetQoeScore = null;
            this.mRecovCellDetail = new HashMap();
            this.mRecovWifiDetail = new HashMap();
        }

        public String getStuckBasicsString() {
            StringBuilder sb = new StringBuilder();
            sb.append("AppName:").append(this.mStuckAppName).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("AppVer:").append(this.mStuckAppVersion).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("ForeTime:").append(this.mVLAppForeUnixTime).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("NetQoeCovd:").append(this.mNetQoeCovered).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("StuckTime:").append(this.mStuckBeginUnixTime).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("Duration:").append(this.mStuckDuration).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-Scen:").append(this.mStuckScen).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-Net:").append(this.mStuckNet).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-Type:").append(this.mStuckType).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            if (this.mStuckAppNetQoeScore != null) {
                sb.append("S-App-Score:").append(this.mStuckAppNetQoeScore.mScore).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-App-RTT:").append(this.mStuckAppNetQoeScore.mRTT).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-App-Event:").append(this.mStuckAppNetQoeScore.mEvent).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-App-TxSpeed:").append((int) this.mStuckAppNetQoeScore.mTxSpeed).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-App-RxSpeed:").append((int) this.mStuckAppNetQoeScore.mRxSpeed).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-App-RtxRate:").append(String.format("%.2f", Float.valueOf(this.mStuckAppNetQoeScore.mRtxRate))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-App-OooRate:").append(String.format("%.2f", Float.valueOf(this.mStuckAppNetQoeScore.mOooRate))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            if (this.mStuckDevNetQoeScore != null) {
                sb.append("S-Dev-Score:").append(this.mStuckDevNetQoeScore.mScore).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-Dev-RTT:").append(this.mStuckDevNetQoeScore.mRTT).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-Dev-Event:").append(this.mStuckDevNetQoeScore.mEvent).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-Dev-TxSpeed:").append((int) this.mStuckDevNetQoeScore.mTxSpeed).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-Dev-RxSpeed:").append((int) this.mStuckDevNetQoeScore.mRxSpeed).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-Dev-RtxRate:").append(String.format("%.2f", Float.valueOf(this.mStuckDevNetQoeScore.mRtxRate))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("S-Dev-OooRate:").append(String.format("%.2f", Float.valueOf(this.mStuckDevNetQoeScore.mOooRate)));
            }
            return sb.toString();
        }

        public String getStuckCellInfoString() {
            StringBuilder sb = new StringBuilder();
            for (String cellDetailKey : this.mStuckCellDetail.keySet()) {
                sb.append(cellDetailKey).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(this.mStuckCellDetail.get(cellDetailKey)).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            return sb.isEmpty() ? "" : sb.substring(0, sb.length() - 1);
        }

        public String getStuckWifiInfoString() {
            StringBuilder sb = new StringBuilder();
            for (String wifiDetailKey : this.mStuckWifiDetail.keySet()) {
                sb.append(wifiDetailKey).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(this.mStuckWifiDetail.get(wifiDetailKey)).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            return sb.isEmpty() ? "" : sb.substring(0, sb.length() - 1);
        }

        public String getRecovBasicsInfo() {
            StringBuilder sb = new StringBuilder();
            sb.append("R-Scen:").append(this.mRecovScen).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-Net:").append(this.mRecovNet).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-Type:").append(this.mRecovType).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            if (this.mRecovAppNetQoeScore != null) {
                sb.append("R-App-Score:").append(this.mRecovAppNetQoeScore.mScore).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-App-RTT:").append(this.mRecovAppNetQoeScore.mRTT).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-App-Event:").append(this.mRecovAppNetQoeScore.mEvent).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-App-TxSpeed:").append((int) this.mRecovAppNetQoeScore.mTxSpeed).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-App-RxSpeed:").append((int) this.mRecovAppNetQoeScore.mRxSpeed).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-App-RtxRate:").append(String.format("%.2f", Float.valueOf(this.mRecovAppNetQoeScore.mRtxRate))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-App-OooRate:").append(String.format("%.2f", Float.valueOf(this.mRecovAppNetQoeScore.mOooRate))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            if (this.mRecovDevNetQoeScore != null) {
                sb.append("R-Dev-Score:").append(this.mRecovDevNetQoeScore.mScore).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-Dev-RTT:").append(this.mRecovDevNetQoeScore.mRTT).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-Dev-Event:").append(this.mRecovDevNetQoeScore.mEvent).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-Dev-TxSpeed:").append((int) this.mRecovDevNetQoeScore.mTxSpeed).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-Dev-RxSpeed:").append((int) this.mRecovDevNetQoeScore.mRxSpeed).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-Dev-RtxRate:").append(String.format("%.2f", Float.valueOf(this.mRecovDevNetQoeScore.mRtxRate))).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR).append("R-Dev-OooRate:").append(String.format("%.2f", Float.valueOf(this.mRecovDevNetQoeScore.mOooRate)));
            }
            return sb.toString();
        }

        public String getRecovCellInfoString() {
            StringBuilder sb = new StringBuilder();
            for (String cellDetailKey : this.mRecovCellDetail.keySet()) {
                sb.append(cellDetailKey).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(this.mRecovCellDetail.get(cellDetailKey)).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            return sb.isEmpty() ? "" : sb.substring(0, sb.length() - 1);
        }

        public String getRecovWifiInfoString() {
            StringBuilder sb = new StringBuilder();
            for (String wifiDetailKey : this.mRecovWifiDetail.keySet()) {
                sb.append(wifiDetailKey).append(VivoWmsFoldUiUtil.COLON_SEPARATOR).append(this.mRecovWifiDetail.get(wifiDetailKey)).append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
            return sb.isEmpty() ? "" : sb.substring(0, sb.length() - 1);
        }

        public String getSystemInfo() {
            return "";
        }
    }

    private class VLNetQoeListener extends VivoNetEvolveConstants.NetQoeListener {
        private boolean mIsDevListen;
        private Set<Integer> mListenUids;

        private VLNetQoeListener() {
            this.mListenUids = new HashSet();
        }

        public void updateDevNetQoeListenState(boolean listen) {
            if (this.mIsDevListen != listen) {
                if (listen) {
                    VivoVLQoeServer.log("registerDevNetQoeListener");
                    VivoVLQoeServer.this.mVNE.registerDevNetQoeListener(this, VivoVLQoeServer.this);
                } else {
                    VivoVLQoeServer.log("unregisterDevNetQoeListener");
                    VivoVLQoeServer.this.mVNE.unregisterDevNetQoeListener(this);
                }
                this.mIsDevListen = listen;
            }
        }

        public void updateUidNetQoeListenState(Set<Integer> listenUids) {
            if (listenUids == null || this.mListenUids.size() != listenUids.size() || !this.mListenUids.containsAll(listenUids)) {
                Set<Integer> cancelUids = new HashSet<>();
                cancelUids.addAll(this.mListenUids);
                this.mListenUids.clear();
                if (listenUids != null && !listenUids.isEmpty()) {
                    cancelUids.removeAll(listenUids);
                    this.mListenUids.addAll(listenUids);
                }
                if (!cancelUids.isEmpty()) {
                    VivoVLQoeServer.log("unregisterUidNetQoeListener uid = " + cancelUids);
                    try {
                        VivoVLQoeServer.this.mVNE.unregisterUidNetQoeListener(Arrays.stream((Integer[]) cancelUids.toArray(new Integer[0])).mapToInt(new VivoNetSynServer$ServerNetQoeListener$$ExternalSyntheticLambda0()).toArray(), this);
                    } catch (Exception e) {
                    }
                }
                if (!this.mListenUids.isEmpty()) {
                    VivoVLQoeServer.log("registerUidNetQoeListener uid = " + this.mListenUids);
                    try {
                        VivoVLQoeServer.this.mVNE.registerUidNetQoeListener(Arrays.stream((Integer[]) this.mListenUids.toArray(new Integer[0])).mapToInt(new VivoNetSynServer$ServerNetQoeListener$$ExternalSyntheticLambda0()).toArray(), this, VivoVLQoeServer.this);
                    } catch (Exception e2) {
                    }
                }
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetQoeListener
        public void onDevNetQoeScoreChanged(LinkedList<VivoNetEvolveConstants.VneNetQoeScore> scores) {
            if (scores != null && !scores.isEmpty()) {
                VivoVLQoeServer.this.sendMessage(VivoVLQoeServer.this.obtainMessage(5, scores));
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetQoeListener
        public void onUidNetQoeScoreChanged(int uid, LinkedList<VivoNetEvolveConstants.VneNetQoeScore> scores) {
            if (scores != null && !scores.isEmpty()) {
                VivoVLQoeServer.this.sendMessage(VivoVLQoeServer.this.obtainMessage(6, uid, 0, scores));
            }
        }
    }

    public VivoVLQoeServer(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mWifiManagerClass = null;
        this.mMethodGetWifiCommonInfo = null;
        this.mMethodGetWifiL2CommonInfo = null;
        this.mMethodGetWifiL3CommonInfo = null;
        this.mMethodGetWifiGeneralCommonInfo = null;
        this.mMethodGetSystemCommonInfo = null;
        this.mConcernVLAppNames = (List) Stream.of((Object[]) new String[]{PivotConstant.PKG_DOUYIN, "com.smile.gifmaker", "com.tencent.mm"}).collect(Collectors.toList());
        this.mConcernVLAppInfo = new HashMap();
        this.mForegroundUids = new HashSet();
        this.mRunningVLAppUids = new HashSet();
        this.mRunningVLAppForeUnixTime = 0L;
        this.mRunningVLAppForeRealTime = 0L;
        this.mRunningVLAppDuration = 0L;
        this.mDefaultNetType = 0;
        this.mCurVLAppScen = 0;
        this.mCurVLAppScenNetBeginRealTime = 0L;
        this.mVLAppScenNetDistribution = new long[9];
        this.mNetQoeListener = new VLNetQoeListener();
        this.mDevNetQoeScore = new LinkedList<>();
        this.mVLAppNetQoeScore = new HashMap();
        this.mVLAppNetQoeScoreDistribution = new int[10];
        this.mVLAppNetQoeStuckPredictTime = new HashMap();
        this.mNetQoeStuckPredictDistribution = new int[3];
        this.mVLStuckMonitors = new ArrayList();
        this.mPackageChangeReceiver = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                VivoVLQoeServer.this.sendEmptyMessage(2);
            }
        };
        this.mUidStateListener = new VivoNetEvolveConstants.UidStateListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.UidStateListener
            public void onForegroundUidUpdated(Set<Integer> newForegroundUids) {
                VivoVLQoeServer.this.mForegroundUids.clear();
                VivoVLQoeServer.this.mForegroundUids.addAll(newForegroundUids);
                VivoVLQoeServer.this.sendUniqueMessage(VivoVLQoeServer.this.obtainMessage(3), 0L);
            }
        };
        this.mNetvalidlistener = new VivoNetEvolveConstants.NetvalidListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer.3
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onNetTypeChanged(int newNetType) {
                VivoVLQoeServer.this.sendMessage(VivoVLQoeServer.this.obtainMessage(4, newNetType, 0));
            }
        };
        this.mContext = context;
        this.mVNE = vivoNetEvolve;
        sendUniqueMessage(obtainMessage(1), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) throws PackageManager.NameNotFoundException {
        switch (msg.what) {
            case 1:
                if (isUnderModuleReady()) {
                    registerAllEvents();
                    break;
                } else {
                    sendUniqueMessage(obtainMessage(1), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
                    break;
                }
            case 2:
                parseVLAppVersionInfo();
                break;
            case 3:
                onForeAppChanged();
                break;
            case 4:
                onNetTypeChanged(msg.arg1);
                break;
            case 5:
                onDevNetQoeScoreChanged((LinkedList) msg.obj);
                break;
            case 6:
                onAppNetQoeScoreChanged(msg.arg1, (LinkedList) msg.obj);
                break;
            case 7:
                onVLScenChanged(msg.arg1);
                break;
            case 8:
                onVLStuckStart(msg.arg1, msg.arg2, (String) msg.obj);
                break;
            case 9:
                onVLStuckStop(msg.arg1, msg.arg2, (String) msg.obj);
                break;
        }
    }

    private boolean isUnderModuleReady() {
        ConnectivityManager cm = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        if (cm == null) {
            log("ConnectivityManager not ready yet");
            return false;
        }
        IVivoTelephony vivoTelephony = IVivoTelephony.Stub.asInterface(ServiceManager.getService("vivo_telephony_service"));
        if (vivoTelephony == null) {
            log("VTelephony not ready yet");
            return false;
        }
        this.mPackageManager = this.mContext.getPackageManager();
        if (this.mPackageManager == null) {
            log("PackageManager not ready yet");
            return false;
        }
        this.mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
        if (this.mWifiManager == null) {
            log("WifiManager not ready yet");
            return false;
        }
        return true;
    }

    private void registerAllEvents() throws PackageManager.NameNotFoundException {
        parseVLAppVersionInfo();
        Arrays.fill(this.mVLAppScenNetDistribution, 0L);
        Arrays.fill(this.mVLAppNetQoeScoreDistribution, 0);
        Arrays.fill(this.mNetQoeStuckPredictDistribution, 0);
        this.mVLAppCurStuckRecord = null;
        this.mVLAppNetQoeScore.clear();
        this.mVLAppNetQoeStuckPredictTime.clear();
        this.mVivoTelephonyManager = VivoTelephonyManager.getInstance(this.mContext);
        this.mVLTelephonyCallback = new VivoVLTelephonyCallback(this.mContext, getLooper(), this.mVivoTelephonyManager);
        this.mVLScenarioMonitor = new VivoVLScenarioMonitor(this.mContext, getLooper(), this.mVLTelephonyCallback);
        this.mVLStuckMonitors.add(new VivoVLAudioStuckMonitor(this.mContext, getLooper(), this.mVNE, this.mVLTelephonyCallback, this.mConcernVLAppNames));
        this.mVLStuckMonitors.add(new VivoVLViewStuckMonitor(this.mContext, getLooper(), this.mVNE, this.mConcernVLAppNames));
        IntentFilter packageChangefilter = new IntentFilter();
        packageChangefilter.addAction("android.intent.action.PACKAGE_ADDED");
        packageChangefilter.addAction("android.intent.action.PACKAGE_REPLACED");
        packageChangefilter.addAction("android.intent.action.PACKAGE_REMOVED");
        packageChangefilter.addDataScheme("package");
        this.mContext.registerReceiver(this.mPackageChangeReceiver, packageChangefilter, 2);
        this.mVNE.registerUidStateListener(this.mUidStateListener);
        this.mVNE.registerNetvalidListener(this.mNetvalidlistener);
        this.mVLScenarioMonitor.registerVLScenarioListener(new VivoVLScenarioMonitor.VLScenarioListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer.4
            @Override // com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLScenarioMonitor.VLScenarioListener
            public void onVLScenarioChanged(int scenario) {
                VivoVLQoeServer.this.sendMessage(VivoVLQoeServer.this.obtainMessage(7, scenario, 0));
            }
        }, this);
        for (VivoVLStuckMonitor stuckMonitor : this.mVLStuckMonitors) {
            stuckMonitor.registerVLStuckListener(new VivoVLStuckMonitor.VivoVLStuckListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer.5
                @Override // com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLStuckMonitor.VivoVLStuckListener
                public void onVLStuckStart(int uid, int stuckType, String stuckInfo) {
                    VivoVLQoeServer.this.sendMessage(VivoVLQoeServer.this.obtainMessage(8, uid, stuckType, stuckInfo));
                }

                @Override // com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLStuckMonitor.VivoVLStuckListener
                public void onVLStuckEnd(int uid, int stuckType, String recoveryInfo) {
                    VivoVLQoeServer.this.sendMessage(VivoVLQoeServer.this.obtainMessage(9, uid, stuckType, recoveryInfo));
                }
            }, this);
        }
        try {
            this.mWifiManagerClass = this.mWifiManager.getClass();
            this.mMethodGetWifiCommonInfo = this.mWifiManagerClass.getMethod("getWifiCommonInfo", Integer.TYPE);
            this.mMethodGetWifiL2CommonInfo = this.mWifiManagerClass.getMethod("getWifiL2CommonInfo", Integer.TYPE);
            this.mMethodGetWifiL3CommonInfo = this.mWifiManagerClass.getMethod("getWifiL3CommonInfo", Integer.TYPE);
            this.mMethodGetWifiGeneralCommonInfo = this.mWifiManagerClass.getMethod("getWifiGeneralCommonInfo", Integer.TYPE);
            this.mMethodGetSystemCommonInfo = this.mWifiManagerClass.getMethod("getSystemCommonInfo", String.class);
        } catch (Exception e) {
            log("registerAllEvents getWifiQoeMethod e = " + e.getMessage());
        }
    }

    private void parseVLAppVersionInfo() throws PackageManager.NameNotFoundException {
        this.mConcernVLAppInfo.clear();
        for (String appName : this.mConcernVLAppNames) {
            int appUid = this.mVNE.parsePackageUid(appName);
            if (appUid >= 0) {
                try {
                    PackageInfo packageInfo = this.mPackageManager.getPackageInfo(appName, 0);
                    if (packageInfo != null) {
                        VLAppInfo appVersionInfo = new VLAppInfo();
                        appVersionInfo.mAppName = appName;
                        appVersionInfo.mAppVersion = packageInfo.versionName + "-" + packageInfo.versionCode;
                        log("parseVLAppVersionInfo: " + appVersionInfo.mAppName + "(" + appUid + ") = " + appVersionInfo.mAppVersion);
                        this.mConcernVLAppInfo.put(Integer.valueOf(appUid), appVersionInfo);
                    }
                } catch (Exception e) {
                }
            }
        }
    }

    private void onForeAppChanged() {
        Set<Integer> newRunningVLAppUids = new HashSet<>();
        for (Integer foreUid : this.mForegroundUids) {
            if (this.mConcernVLAppInfo.containsKey(foreUid)) {
                newRunningVLAppUids.add(foreUid);
            }
        }
        if (this.mRunningVLAppUids.size() != newRunningVLAppUids.size() || !this.mRunningVLAppUids.containsAll(newRunningVLAppUids)) {
            if (!this.mRunningVLAppUids.isEmpty() && newRunningVLAppUids.isEmpty()) {
                log("all VL APP exit: " + this.mRunningVLAppUids);
                this.mRunningVLAppDuration = Math.max(0L, (SystemClock.elapsedRealtime() - this.mRunningVLAppForeRealTime) / 1000);
                rotateVLAppScenNetDuration();
                VDCVLAppDistribution();
                this.mCurVLAppScen = 0;
                Arrays.fill(this.mVLAppScenNetDistribution, 0L);
                Arrays.fill(this.mVLAppNetQoeScoreDistribution, 0);
                Arrays.fill(this.mNetQoeStuckPredictDistribution, 0);
                this.mRunningVLAppForeUnixTime = 0L;
                this.mRunningVLAppForeRealTime = 0L;
                this.mRunningVLAppDuration = 0L;
                this.mVLAppCurStuckRecord = null;
                this.mVLAppNetQoeScore.clear();
                this.mVLAppNetQoeStuckPredictTime.clear();
            } else if (this.mRunningVLAppUids.isEmpty() && !newRunningVLAppUids.isEmpty()) {
                log("enter new VL APP: " + newRunningVLAppUids);
                this.mRunningVLAppForeUnixTime = System.currentTimeMillis();
                this.mRunningVLAppForeRealTime = SystemClock.elapsedRealtime();
                this.mRunningVLAppDuration = 0L;
                this.mCurVLAppScen = 0;
                this.mCurVLAppScenNetBeginRealTime = this.mRunningVLAppForeRealTime;
                Arrays.fill(this.mVLAppScenNetDistribution, 0L);
                Arrays.fill(this.mVLAppNetQoeScoreDistribution, 0);
                Arrays.fill(this.mNetQoeStuckPredictDistribution, 0);
                this.mVLAppCurStuckRecord = null;
                this.mVLAppNetQoeScore.clear();
                this.mVLAppNetQoeStuckPredictTime.clear();
            } else if (!this.mRunningVLAppUids.isEmpty() && !newRunningVLAppUids.isEmpty()) {
                log("new VL APP enter: " + newRunningVLAppUids + " -> " + this.mRunningVLAppUids);
            }
            this.mRunningVLAppUids.clear();
            this.mRunningVLAppUids.addAll(newRunningVLAppUids);
            this.mNetQoeListener.updateDevNetQoeListenState(!this.mRunningVLAppUids.isEmpty());
            this.mNetQoeListener.updateUidNetQoeListenState(this.mRunningVLAppUids);
        }
    }

    private void onNetTypeChanged(int newNetType) {
        log("onNetTypeChanged: " + getNetTypeString(this.mDefaultNetType) + "(" + this.mDefaultNetType + ") -> " + getNetTypeString(newNetType) + "(" + newNetType + ")");
        if (newNetType != this.mDefaultNetType) {
            rotateVLAppScenNetDuration();
            this.mDefaultNetType = newNetType;
        }
    }

    private void onVLScenChanged(int newVLScenario) {
        if (this.mRunningVLAppUids.isEmpty()) {
            return;
        }
        log("onVLScenChanged: " + VivoVLScenarioMonitor.getVNEVLScenarioString(this.mCurVLAppScen) + "(" + this.mCurVLAppScen + ") -> " + VivoVLScenarioMonitor.getVNEVLScenarioString(newVLScenario) + "(" + newVLScenario + ")");
        if (newVLScenario != this.mCurVLAppScen) {
            rotateVLAppScenNetDuration();
            this.mCurVLAppScen = newVLScenario;
        }
    }

    private void rotateVLAppScenNetDuration() {
        if (this.mRunningVLAppUids.isEmpty()) {
            return;
        }
        int curScenNetType = 0;
        if (this.mDefaultNetType == 0) {
            if (this.mCurVLAppScen == 0) {
                curScenNetType = 0;
            } else if (1 == this.mCurVLAppScen) {
                curScenNetType = 3;
            } else if (2 == this.mCurVLAppScen) {
                curScenNetType = 6;
            }
        } else if (1 == this.mDefaultNetType) {
            if (this.mCurVLAppScen == 0) {
                curScenNetType = 1;
            } else if (1 == this.mCurVLAppScen) {
                curScenNetType = 4;
            } else if (2 == this.mCurVLAppScen) {
                curScenNetType = 7;
            }
        } else if (2 == this.mDefaultNetType) {
            if (this.mCurVLAppScen == 0) {
                curScenNetType = 2;
            } else if (1 == this.mCurVLAppScen) {
                curScenNetType = 5;
            } else if (2 == this.mCurVLAppScen) {
                curScenNetType = 8;
            }
        }
        long curRealTime = SystemClock.elapsedRealtime();
        long curScenNetRealDuration = (curRealTime - this.mCurVLAppScenNetBeginRealTime) / 1000;
        long[] jArr = this.mVLAppScenNetDistribution;
        jArr[curScenNetType] = jArr[curScenNetType] + curScenNetRealDuration;
        this.mCurVLAppScenNetBeginRealTime = curRealTime;
    }

    private void onDevNetQoeScoreChanged(LinkedList<VivoNetEvolveConstants.VneNetQoeScore> netQoeScores) {
        this.mDevNetQoeScore.clear();
        this.mDevNetQoeScore.addAll(netQoeScores);
        if (this.mCurVLAppScen == 0) {
            return;
        }
        VivoNetEvolveConstants.VneNetQoeScore curNetQoeScore = (netQoeScores == null || netQoeScores.isEmpty()) ? null : netQoeScores.getLast();
        if (curNetQoeScore == null || curNetQoeScore.mScore <= -1 || this.mVLAppCurStuckRecord == null) {
            return;
        }
        if (this.mVLAppCurStuckRecord.mStuckDevNetQoeScore == null || curNetQoeScore.mScore < this.mVLAppCurStuckRecord.mStuckDevNetQoeScore.mScore) {
            this.mVLAppCurStuckRecord.mStuckDevNetQoeScore = curNetQoeScore;
        }
    }

    private void onAppNetQoeScoreChanged(int uid, LinkedList<VivoNetEvolveConstants.VneNetQoeScore> netQoeScores) {
        this.mVLAppNetQoeScore.put(Integer.valueOf(uid), netQoeScores);
        if (!this.mRunningVLAppUids.contains(Integer.valueOf(uid)) || this.mCurVLAppScen == 0) {
            return;
        }
        VivoNetEvolveConstants.VneNetQoeScore curNetQoeScore = (netQoeScores == null || netQoeScores.isEmpty()) ? null : netQoeScores.getLast();
        if (curNetQoeScore != null && curNetQoeScore.mScore > -1) {
            if (curNetQoeScore.mScore < 10) {
                int[] iArr = this.mVLAppNetQoeScoreDistribution;
                iArr[0] = iArr[0] + 1;
            } else if (curNetQoeScore.mScore < 20) {
                int[] iArr2 = this.mVLAppNetQoeScoreDistribution;
                iArr2[1] = iArr2[1] + 1;
            } else if (curNetQoeScore.mScore < 30) {
                int[] iArr3 = this.mVLAppNetQoeScoreDistribution;
                iArr3[2] = iArr3[2] + 1;
            } else if (curNetQoeScore.mScore < 40) {
                int[] iArr4 = this.mVLAppNetQoeScoreDistribution;
                iArr4[3] = iArr4[3] + 1;
            } else if (curNetQoeScore.mScore < 50) {
                int[] iArr5 = this.mVLAppNetQoeScoreDistribution;
                iArr5[4] = iArr5[4] + 1;
            } else if (curNetQoeScore.mScore < 60) {
                int[] iArr6 = this.mVLAppNetQoeScoreDistribution;
                iArr6[5] = iArr6[5] + 1;
            } else if (curNetQoeScore.mScore < 70) {
                int[] iArr7 = this.mVLAppNetQoeScoreDistribution;
                iArr7[6] = iArr7[6] + 1;
            } else if (curNetQoeScore.mScore < 80) {
                int[] iArr8 = this.mVLAppNetQoeScoreDistribution;
                iArr8[7] = iArr8[7] + 1;
            } else if (curNetQoeScore.mScore < 90) {
                int[] iArr9 = this.mVLAppNetQoeScoreDistribution;
                iArr9[8] = iArr9[8] + 1;
            } else {
                int[] iArr10 = this.mVLAppNetQoeScoreDistribution;
                iArr10[9] = iArr10[9] + 1;
            }
            if (this.mVLAppCurStuckRecord != null && this.mVLAppCurStuckRecord.mStuckAppUid == uid && (this.mVLAppCurStuckRecord.mStuckAppNetQoeScore == null || curNetQoeScore.mScore < this.mVLAppCurStuckRecord.mStuckAppNetQoeScore.mScore)) {
                this.mVLAppCurStuckRecord.mStuckAppNetQoeScore = curNetQoeScore;
            }
        }
        evaluateUidNetQoeStuckState(uid);
    }

    private void evaluateUidNetQoeStuckState(int uid) {
        if (!this.mRunningVLAppUids.contains(Integer.valueOf(uid)) || this.mCurVLAppScen == 0 || !this.mVLAppNetQoeScore.containsKey(Integer.valueOf(uid)) || this.mVLAppNetQoeScore.get(Integer.valueOf(uid)).size() < 3) {
            if (this.mVLAppNetQoeStuckPredictTime.containsKey(Integer.valueOf(uid))) {
                this.mVLAppNetQoeStuckPredictTime.remove(Integer.valueOf(uid));
                return;
            }
            return;
        }
        boolean isUidStucking = this.mVLAppNetQoeStuckPredictTime.containsKey(Integer.valueOf(uid));
        LinkedList<VivoNetEvolveConstants.VneNetQoeScore> uidNetQoeScores = this.mVLAppNetQoeScore.get(Integer.valueOf(uid));
        if (isUidStucking) {
            if (2 == this.mCurVLAppScen) {
                if (uidNetQoeScores.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer$$ExternalSyntheticLambda0
                    @Override // java.util.function.Predicate
                    public final boolean test(Object obj) {
                        return VivoVLQoeServer.lambda$evaluateUidNetQoeStuckState$0((VivoNetEvolveConstants.VneNetQoeScore) obj);
                    }
                }).count() >= 3) {
                    isUidStucking = false;
                }
            } else if (1 == this.mCurVLAppScen && uidNetQoeScores.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer$$ExternalSyntheticLambda1
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoVLQoeServer.lambda$evaluateUidNetQoeStuckState$1((VivoNetEvolveConstants.VneNetQoeScore) obj);
                }
            }).count() >= 3) {
                isUidStucking = false;
            }
        } else if (2 == this.mCurVLAppScen) {
            if (uidNetQoeScores.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer$$ExternalSyntheticLambda2
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoVLQoeServer.lambda$evaluateUidNetQoeStuckState$2((VivoNetEvolveConstants.VneNetQoeScore) obj);
                }
            }).count() >= 3) {
                isUidStucking = true;
            }
        } else if (1 == this.mCurVLAppScen && uidNetQoeScores.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer$$ExternalSyntheticLambda3
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoVLQoeServer.lambda$evaluateUidNetQoeStuckState$3((VivoNetEvolveConstants.VneNetQoeScore) obj);
            }
        }).count() >= 3) {
            isUidStucking = true;
        }
        if (this.mVLAppNetQoeStuckPredictTime.containsKey(Integer.valueOf(uid)) != isUidStucking) {
            StringBuilder qoeInfoBuilder = new StringBuilder();
            qoeInfoBuilder.append("(");
            Iterator<VivoNetEvolveConstants.VneNetQoeScore> it = uidNetQoeScores.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.VneNetQoeScore score = it.next();
                qoeInfoBuilder.append(VivoNetQoeServer.getVneNetQoeScoreString(score)).append("|");
            }
            qoeInfoBuilder.append(")");
            log("evaluateUidNetQoeStuckState: UID[" + uid + "] Stuck[" + this.mVLAppNetQoeStuckPredictTime.containsKey(Integer.valueOf(uid)) + " -> " + isUidStucking + "] = " + qoeInfoBuilder.toString());
            if (!this.mVLAppNetQoeStuckPredictTime.containsKey(Integer.valueOf(uid))) {
                if (this.mVLAppCurStuckRecord != null && this.mVLAppCurStuckRecord.mStuckAppUid == uid) {
                    this.mVLAppCurStuckRecord.mNetQoeCovered = true;
                    int[] iArr = this.mNetQoeStuckPredictDistribution;
                    iArr[2] = iArr[2] + 1;
                    this.mVLAppNetQoeStuckPredictTime.put(Integer.valueOf(uid), Long.MAX_VALUE);
                    return;
                }
                this.mVLAppNetQoeStuckPredictTime.put(Integer.valueOf(uid), Long.valueOf(SystemClock.elapsedRealtime()));
                return;
            }
            if (SystemClock.elapsedRealtime() - this.mVLAppNetQoeStuckPredictTime.get(Integer.valueOf(uid)).longValue() > 60000) {
                int[] iArr2 = this.mNetQoeStuckPredictDistribution;
                iArr2[1] = iArr2[1] + 1;
            }
            this.mVLAppNetQoeStuckPredictTime.remove(Integer.valueOf(uid));
        }
    }

    static /* synthetic */ boolean lambda$evaluateUidNetQoeStuckState$0(VivoNetEvolveConstants.VneNetQoeScore score) {
        return score.mScore >= 60 && score.mRxSpeed >= 50.0f && ((double) score.mOooRate) < 0.2d && (((double) score.mTxSpeed) < 0.5d || ((double) score.mRtxRate) < 0.2d);
    }

    static /* synthetic */ boolean lambda$evaluateUidNetQoeStuckState$1(VivoNetEvolveConstants.VneNetQoeScore score) {
        return score.mScore >= 60 && (((double) score.mRxSpeed) < 0.5d || ((double) score.mOooRate) < 0.2d || score.mRxSpeed >= 50.0f) && (((double) score.mTxSpeed) < 0.5d || ((double) score.mRtxRate) < 0.2d);
    }

    static /* synthetic */ boolean lambda$evaluateUidNetQoeStuckState$2(VivoNetEvolveConstants.VneNetQoeScore score) {
        return score.mScore < 80 && ((score.mRxSpeed < 50.0f && ((double) score.mOooRate) >= 0.2d) || ((((double) score.mTxSpeed) >= 0.5d && ((double) score.mRtxRate) >= 0.2d) || (((double) score.mTxSpeed) >= 0.1d && ((double) score.mRtxRate) >= 0.8d)));
    }

    static /* synthetic */ boolean lambda$evaluateUidNetQoeStuckState$3(VivoNetEvolveConstants.VneNetQoeScore score) {
        return score.mScore < 70 && ((((double) score.mRxSpeed) >= 0.5d && ((double) score.mOooRate) >= 0.2d && score.mRxSpeed < 50.0f) || ((((double) score.mTxSpeed) >= 0.5d && ((double) score.mRtxRate) >= 0.2d) || (((double) score.mTxSpeed) >= 0.1d && ((double) score.mRtxRate) >= 0.8d)));
    }

    private void onVLStuckStart(int uid, int stuckType, String stuckInfo) {
        if (!this.mRunningVLAppUids.isEmpty()) {
            if ((uid > 0 && !this.mRunningVLAppUids.contains(Integer.valueOf(uid))) || this.mCurVLAppScen == 0) {
                return;
            }
            if (uid < 0) {
                uid = this.mRunningVLAppUids.stream().findFirst().get().intValue();
            }
            log("onVLStuckStart: uid[" + uid + "] stuckType = " + stuckType + " stuck");
            if (this.mVLAppCurStuckRecord != null) {
                VLAppStuckRecord vLAppStuckRecord = this.mVLAppCurStuckRecord;
                vLAppStuckRecord.mStuckType = (1 << stuckType) | vLAppStuckRecord.mStuckType;
                return;
            }
            this.mVLAppCurStuckRecord = new VLAppStuckRecord();
            this.mVLAppCurStuckRecord.mStuckAppUid = uid;
            VLAppInfo appInfo = this.mConcernVLAppInfo.get(Integer.valueOf(uid));
            if (appInfo != null) {
                this.mVLAppCurStuckRecord.mStuckAppName = appInfo.mAppName;
                this.mVLAppCurStuckRecord.mStuckAppVersion = appInfo.mAppVersion;
            }
            this.mVLAppCurStuckRecord.mVLAppForeUnixTime = this.mRunningVLAppForeUnixTime;
            this.mVLAppCurStuckRecord.mStuckBeginUnixTime = System.currentTimeMillis();
            this.mVLAppCurStuckRecord.mStuckBeginRealTime = SystemClock.elapsedRealtime();
            if (this.mVLAppNetQoeStuckPredictTime.containsKey(Integer.valueOf(uid))) {
                this.mVLAppCurStuckRecord.mNetQoeCovered = true;
                int[] iArr = this.mNetQoeStuckPredictDistribution;
                iArr[2] = iArr[2] + 1;
                this.mVLAppNetQoeStuckPredictTime.put(Integer.valueOf(uid), Long.MAX_VALUE);
            }
            this.mVLAppCurStuckRecord.mStuckScen = this.mCurVLAppScen;
            this.mVLAppCurStuckRecord.mStuckNet = this.mDefaultNetType;
            this.mVLAppCurStuckRecord.mStuckType |= 1 << stuckType;
            if (this.mVLAppNetQoeScore.containsKey(Integer.valueOf(uid)) && !this.mVLAppNetQoeScore.get(Integer.valueOf(uid)).isEmpty()) {
                this.mVLAppCurStuckRecord.mStuckAppNetQoeScore = this.mVLAppNetQoeScore.get(Integer.valueOf(uid)).getLast();
                int lowestAppScore = this.mVLAppCurStuckRecord.mStuckAppNetQoeScore.mScore;
                Iterator<VivoNetEvolveConstants.VneNetQoeScore> it = this.mVLAppNetQoeScore.get(Integer.valueOf(uid)).iterator();
                while (it.hasNext()) {
                    VivoNetEvolveConstants.VneNetQoeScore netQoeScore = it.next();
                    if (netQoeScore.mScore < lowestAppScore) {
                        lowestAppScore = netQoeScore.mScore;
                        this.mVLAppCurStuckRecord.mStuckAppNetQoeScore = netQoeScore;
                    }
                }
            }
            if (!this.mDevNetQoeScore.isEmpty()) {
                this.mVLAppCurStuckRecord.mStuckDevNetQoeScore = this.mDevNetQoeScore.getLast();
                int lowestDevScore = this.mVLAppCurStuckRecord.mStuckDevNetQoeScore.mScore;
                Iterator<VivoNetEvolveConstants.VneNetQoeScore> it2 = this.mDevNetQoeScore.iterator();
                while (it2.hasNext()) {
                    VivoNetEvolveConstants.VneNetQoeScore netQoeScore2 = it2.next();
                    if (netQoeScore2.mScore < lowestDevScore) {
                        lowestDevScore = netQoeScore2.mScore;
                        this.mVLAppCurStuckRecord.mStuckDevNetQoeScore = netQoeScore2;
                    }
                }
            }
            this.mVLAppCurStuckRecord.mStuckCellDetail.putAll(parseJsonStrToMap(stuckInfo));
            this.mVLAppCurStuckRecord.mStuckCellDetail.putAll(getCurCellQoeInfo(true));
            this.mVLAppCurStuckRecord.mStuckWifiDetail.putAll(getCurWifiQoeInfo(this.mConcernVLAppInfo.get(Integer.valueOf(uid)).mAppName));
        }
    }

    private void onVLStuckStop(int uid, int stuckType, String recovInfo) {
        if (this.mVLAppCurStuckRecord == null) {
            return;
        }
        log("onVLStuckStop: uid[" + this.mVLAppCurStuckRecord.mStuckAppUid + "] stuckType = " + stuckType + " recovery");
        this.mVLAppCurStuckRecord.mRecovType |= 1 << stuckType;
        if (this.mVLAppCurStuckRecord.mStuckType == this.mVLAppCurStuckRecord.mRecovType) {
            if (!this.mVLAppCurStuckRecord.mNetQoeCovered) {
                int[] iArr = this.mNetQoeStuckPredictDistribution;
                iArr[0] = iArr[0] + 1;
            }
            this.mVLAppCurStuckRecord.mStuckDuration = Math.max(0L, (SystemClock.elapsedRealtime() - this.mVLAppCurStuckRecord.mStuckBeginRealTime) / 1000);
            this.mVLAppCurStuckRecord.mRecovScen = this.mCurVLAppScen;
            this.mVLAppCurStuckRecord.mRecovNet = this.mDefaultNetType;
            if (this.mVLAppNetQoeScore.containsKey(Integer.valueOf(this.mVLAppCurStuckRecord.mStuckAppUid)) && !this.mVLAppNetQoeScore.get(Integer.valueOf(this.mVLAppCurStuckRecord.mStuckAppUid)).isEmpty()) {
                this.mVLAppCurStuckRecord.mRecovAppNetQoeScore = this.mVLAppNetQoeScore.get(Integer.valueOf(this.mVLAppCurStuckRecord.mStuckAppUid)).getLast();
            }
            if (!this.mDevNetQoeScore.isEmpty()) {
                this.mVLAppCurStuckRecord.mRecovDevNetQoeScore = this.mDevNetQoeScore.getLast();
            }
            this.mVLAppCurStuckRecord.mRecovCellDetail.putAll(parseJsonStrToMap(recovInfo));
            this.mVLAppCurStuckRecord.mRecovCellDetail.putAll(getCurCellQoeInfo(false));
            VDCVLAppStuckInfo();
            this.mVLAppCurStuckRecord = null;
        }
    }

    private Map<String, String> getCurWifiQoeInfo(String appName) {
        Map<String, String> wifiQoeInfo = new HashMap<>();
        try {
            if (this.mMethodGetWifiCommonInfo != null) {
                Map<String, String> aggBasicWifiCommonInfo = (Map) this.mMethodGetWifiCommonInfo.invoke(this.mWifiManager, 1);
                wifiQoeInfo.putAll(reduceMapStr(aggBasicWifiCommonInfo));
                Map<String, String> aggExtWifiCommonInfo = (Map) this.mMethodGetWifiCommonInfo.invoke(this.mWifiManager, 2);
                wifiQoeInfo.putAll(reduceMapStr(aggExtWifiCommonInfo));
            }
            if (this.mMethodGetWifiL2CommonInfo != null) {
                Map<String, String> aggBasicL2CommonInfo = (Map) this.mMethodGetWifiL2CommonInfo.invoke(this.mWifiManager, 1);
                wifiQoeInfo.putAll(reduceMapStr(aggBasicL2CommonInfo));
                Map<String, String> aggExtL2CommonInfo = (Map) this.mMethodGetWifiL2CommonInfo.invoke(this.mWifiManager, 2);
                wifiQoeInfo.putAll(reduceMapStr(aggExtL2CommonInfo));
            }
            if (this.mMethodGetWifiL3CommonInfo != null) {
                Map<String, String> aggBasicL3CommonInfo = (Map) this.mMethodGetWifiL3CommonInfo.invoke(this.mWifiManager, 1);
                wifiQoeInfo.putAll(reduceMapStr(aggBasicL3CommonInfo));
                Map<String, String> aggExtL3CommonInfo = (Map) this.mMethodGetWifiL3CommonInfo.invoke(this.mWifiManager, 2);
                wifiQoeInfo.putAll(reduceMapStr(aggExtL3CommonInfo));
            }
            if (this.mMethodGetWifiGeneralCommonInfo != null) {
                Map<String, String> aggBasicGeneralCommonInfo = (Map) this.mMethodGetWifiGeneralCommonInfo.invoke(this.mWifiManager, 1);
                wifiQoeInfo.putAll(reduceMapStr(aggBasicGeneralCommonInfo));
                Map<String, String> aggExtGeneralCommonInfo = (Map) this.mMethodGetWifiGeneralCommonInfo.invoke(this.mWifiManager, 2);
                wifiQoeInfo.putAll(reduceMapStr(aggExtGeneralCommonInfo));
            }
            if (this.mMethodGetSystemCommonInfo != null && !TextUtils.isEmpty(appName)) {
                Map<String, String> aggSystemCommonInfo = (Map) this.mMethodGetSystemCommonInfo.invoke(this.mWifiManager, appName);
                wifiQoeInfo.putAll(reduceMapStr(aggSystemCommonInfo));
            }
        } catch (Exception e) {
            log("getCurWifiQoeInfo e: " + e.getMessage());
        }
        return wifiQoeInfo;
    }

    private Map<String, String> getCurCellQoeInfo(boolean isStuck) {
        String cellQoeJsonStr;
        if (isStuck) {
            cellQoeJsonStr = this.mVivoTelephonyManager.getVideoStallInfo();
        } else {
            cellQoeJsonStr = this.mVivoTelephonyManager.getVideoRecoveryInfo();
        }
        return parseJsonStrToMap(cellQoeJsonStr);
    }

    private void VDCVLAppDistribution() {
        VLAppInfo appinfo;
        try {
            if (this.mITelephony == null) {
                this.mITelephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            }
            if (this.mITelephony == null) {
                return;
            }
            if (this.mVLAppScenNetDistribution[3] <= 0 && this.mVLAppScenNetDistribution[4] <= 0 && this.mVLAppScenNetDistribution[5] <= 0 && this.mVLAppScenNetDistribution[6] <= 0 && this.mVLAppScenNetDistribution[7] <= 0 && this.mVLAppScenNetDistribution[8] <= 0) {
                return;
            }
            VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_setDataParam");
            param.put("eventId", Integer.valueOf(VivoNetEvolveConstants.VDC_EVENT_VL_APP_DISTRIBUTION));
            param.put("VLVDCVersion", "1.0");
            if (this.mRunningVLAppUids.stream().findFirst().isPresent() && (appinfo = this.mConcernVLAppInfo.get(this.mRunningVLAppUids.stream().findFirst().get())) != null) {
                param.put("VLAppName", appinfo.mAppName);
                param.put("VLAppVersion", appinfo.mAppVersion);
            }
            param.put("VLAppForeTime", String.valueOf(this.mRunningVLAppForeUnixTime));
            param.put("VLAppDuration", String.valueOf(this.mRunningVLAppDuration));
            param.put("NoneInNone", String.valueOf(this.mVLAppScenNetDistribution[0]));
            param.put("VideoInNone", String.valueOf(this.mVLAppScenNetDistribution[3]));
            param.put("LiveInNone", String.valueOf(this.mVLAppScenNetDistribution[6]));
            param.put("NoneInCell", String.valueOf(this.mVLAppScenNetDistribution[1]));
            param.put("VideoInCell", String.valueOf(this.mVLAppScenNetDistribution[4]));
            param.put("LiveInCell", String.valueOf(this.mVLAppScenNetDistribution[7]));
            param.put("NoneInWifi", String.valueOf(this.mVLAppScenNetDistribution[2]));
            param.put("VideoInWifi", String.valueOf(this.mVLAppScenNetDistribution[5]));
            param.put("LiveInWifi", String.valueOf(this.mVLAppScenNetDistribution[8]));
            param.put("NetQoe_0_10", String.valueOf(this.mVLAppNetQoeScoreDistribution[0]));
            param.put("NetQoe_10_20", String.valueOf(this.mVLAppNetQoeScoreDistribution[1]));
            param.put("NetQoe_20_30", String.valueOf(this.mVLAppNetQoeScoreDistribution[2]));
            param.put("NetQoe_30_40", String.valueOf(this.mVLAppNetQoeScoreDistribution[3]));
            param.put("NetQoe_40_50", String.valueOf(this.mVLAppNetQoeScoreDistribution[4]));
            param.put("NetQoe_50_60", String.valueOf(this.mVLAppNetQoeScoreDistribution[5]));
            param.put("NetQoe_60_70", String.valueOf(this.mVLAppNetQoeScoreDistribution[6]));
            param.put("NetQoe_70_80", String.valueOf(this.mVLAppNetQoeScoreDistribution[7]));
            param.put("NetQoe_80_90", String.valueOf(this.mVLAppNetQoeScoreDistribution[8]));
            param.put("NetQoe_90_100", String.valueOf(this.mVLAppNetQoeScoreDistribution[9]));
            param.put("NetQoe_Uncover", String.valueOf(this.mNetQoeStuckPredictDistribution[0]));
            param.put("NetQoe_Mismatch", String.valueOf(this.mNetQoeStuckPredictDistribution[1]));
            param.put("NetQoe_Matched", String.valueOf(this.mNetQoeStuckPredictDistribution[2]));
            param.put("system_info", "");
            this.mITelephony.vivoTelephonyApi(param);
        } catch (Exception e) {
            log("e = " + e.getMessage());
        }
    }

    private void VDCVLAppStuckInfo() {
        try {
            if (this.mITelephony == null) {
                this.mITelephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            }
            if (this.mITelephony != null && this.mVLAppCurStuckRecord != null) {
                VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_setDataParam");
                param.put("eventId", Integer.valueOf(VivoNetEvolveConstants.VDC_EVENT_VL_APP_STUCK_INFO));
                param.put("VLVDCVersion", "1.0");
                param.put("stuck_basics_data", this.mVLAppCurStuckRecord.getStuckBasicsString());
                param.put("stuck_cell_data", this.mVLAppCurStuckRecord.getStuckCellInfoString());
                param.put("stuck_wifi_data", this.mVLAppCurStuckRecord.getStuckWifiInfoString());
                param.put("recover_basics_data", this.mVLAppCurStuckRecord.getRecovBasicsInfo());
                param.put("recover_cell_data", this.mVLAppCurStuckRecord.getRecovCellInfoString());
                param.put("recover_wifi_data", this.mVLAppCurStuckRecord.getRecovWifiInfoString());
                param.put("system_info", this.mVLAppCurStuckRecord.getSystemInfo());
                this.mITelephony.vivoTelephonyApi(param);
            }
        } catch (Exception e) {
            log("e = " + e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendUniqueMessage(Message message, long delay) {
        if (hasMessages(message.what)) {
            removeMessages(message.what);
        }
        if (delay > 0) {
            sendMessageDelayed(message, delay);
        } else {
            sendMessage(message);
        }
    }

    private static String getNetTypeString(int netType) {
        switch (netType) {
            case 0:
                return "none";
            case 1:
                return "cell";
            case 2:
                return "wifi";
            default:
                return "unknown";
        }
    }

    private static String getVLScenTypeClassString(int type) {
        switch (type) {
            case 0:
                return "none-in-none";
            case 1:
                return "none-in-cell";
            case 2:
                return "none-in-wifi";
            case 3:
                return "video-in-none";
            case 4:
                return "video-in-cell";
            case 5:
                return "video-in-wifi";
            case 6:
                return "live-in-none";
            case 7:
                return "live-in-cell";
            case 8:
                return "live-in-wifi";
            default:
                return "unknown";
        }
    }

    private static Map<String, String> parseJsonStrToMap(String jsonStr) {
        Map<String, String> jsonMap = new HashMap<>();
        if (!TextUtils.isEmpty(jsonStr)) {
            try {
                JSONObject jsonObj = new JSONObject(jsonStr);
                for (String key : jsonObj.keySet()) {
                    if (!TextUtils.isEmpty(key)) {
                        String value = String.valueOf(jsonObj.opt(key));
                        if (!TextUtils.isEmpty(value)) {
                            jsonMap.put(key.trim().replace("\"", ""), value.trim().replace("\"", ""));
                        }
                    }
                }
            } catch (Exception e) {
                log("parseJsonStrToMap e: " + e.getMessage());
            }
        }
        return jsonMap;
    }

    private static Map<String, String> reduceMapStr(Map<String, String> rawMap) {
        Map<String, String> reducedMap = new HashMap<>();
        if (rawMap != null) {
            try {
                for (String key : rawMap.keySet()) {
                    if (!TextUtils.isEmpty(key)) {
                        String value = rawMap.get(key);
                        if (!TextUtils.isEmpty(value)) {
                            reducedMap.put(key.trim().replace("\"", ""), value.trim().replace("\"", ""));
                        }
                    }
                }
            } catch (Exception e) {
                log("reduceMapStr e: " + e.getMessage());
            }
        }
        return reducedMap;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String s) {
        VSlog.d(TAG, s);
    }
}
