package com.android.server.net.watchlist.vivonetevolve;

import android.net.Network;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeConfig;
import com.android.server.net.watchlist.vivonetevolve.netaccelerator.NetAcceleratorConfig;
import com.android.server.net.watchlist.vivonetevolve.netdiag.NetDiagConfig;
import com.android.server.net.watchlist.vivonetevolve.netproc.NetProcConfig;
import com.android.server.net.watchlist.vivonetevolve.netproc.NetProcInfo;
import com.android.server.net.watchlist.vivonetevolve.netqoe.NetQoeConfig;
import com.android.server.net.watchlist.vivonetevolve.netqos.NetQosConfig;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfig;
import com.android.server.net.watchlist.vivonetevolve.netsyn.NetSynConfig;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;

/* loaded from: classes.dex */
public interface VivoNetEvolveConstants {
    public static final int DATA_ACTIVITY_IN_ONLY = 1;
    public static final int DATA_ACTIVITY_IN_OUT = 3;
    public static final int DATA_ACTIVITY_NONE = 0;
    public static final int DATA_ACTIVITY_OUT_ONLY = 2;
    public static final String[][] EVENTID = {new String[]{"F376", "F376|10005"}, new String[]{"F382", "F382|10008"}, new String[]{"F382", "F382|10017"}, new String[]{"F382", "F382|10052"}, new String[]{"F382", "F382|10053"}};
    public static final String FEATURE_KERNEL_CHANNEL = "vivo.software.vne_kernel_channel";
    public static final String GRAB_TICKET_PROP = "persist.vivo.grab_ticket.support";
    public static final String NETWORK_ANALYSER_BASE_DIR = "/data/system";
    public static final int NETWORK_QUALITY_GOOD = 1;
    public static final int NETWORK_QUALITY_POOR = -1;
    public static final int NETWORK_QUALITY_UNKNOW = 0;
    public static final int NETWORK_TYPE_CELL = 1;
    public static final int NETWORK_TYPE_UNKNOWN = 0;
    public static final int NETWORK_TYPE_WIFI = 2;
    public static final int NET_LIMIT_PRIORITY_NETQOS = 0;
    public static final int NET_LIMIT_PRIORITY_PEM = 2;
    public static final int NET_QOE_SCORE_MAX = 100;
    public static final int NET_QOE_SCORE_UNKNOW = -1;
    public static final int QOS_EVENT_SCENE_APP_START_CHANGED = 4;
    public static final int QOS_EVENT_SCENE_APP_SWIPE_CHANGED = 1;
    public static final int QOS_EVENT_SCENE_AUDIO_CHANGED = 2;
    public static final int QOS_EVENT_SCENE_GAME_CHANGED = 0;
    public static final int QOS_EVENT_SCENE_GAME_HANGUP_CHANGED = 5;
    public static final int QOS_EVENT_SCENE_VIDEO_CHANGED = 3;
    public static final int QOS_EVENT_TYPE_END = 1;
    public static final int QOS_EVENT_TYPE_START = 0;
    public static final int UID_SYSTEM_MAX = 10000;
    public static final int UID_SYSTEM_SHARED = 1000;
    public static final int UNLIMIT_ID_LEN = 268435455;
    public static final int VDC_EVENT_DNS_OVERVIEW_COLLECT = 2752;
    public static final int VDC_EVENT_NET_QOS_COLLECT = 38210017;
    public static final int VDC_EVENT_VL_APP_DISTRIBUTION = 38210052;
    public static final int VDC_EVENT_VL_APP_STUCK_INFO = 38210053;
    public static final int VDC_EVENT_VPN_ANALYSER_COLLECT = 2753;
    public static final String VIVO_SCT_GN = "ro.build.gn.support";
    public static final int VNE_FEATURE_DISABLED = 0;
    public static final int VNE_FEATURE_ENABLED = 1;
    public static final int VPN_STATE_START = 0;
    public static final int VPN_STATE_STOP = 1;

    public interface DnsResultListener {
        void onDnsEvent(int i, String str, boolean z, int i2);
    }

    public static class VneNetQoeScore {
        public int mScore = -1;
        public int mRTT = 0;
        public int mEvent = 0;
        public float mTxSpeed = 0.0f;
        public float mRxSpeed = 0.0f;
        public float mRtxRate = 0.0f;
        public float mOooRate = 0.0f;
    }

    public static class VneNetspeedRecord {
        public int uid = 0;
        public double netspeed = 0.0d;
        public boolean isNetLimted = false;
    }

    public static class AnalyserConfigListener {
        public void onVpnAnalyserConfigChanged(VivoNetEvolveConfig.VpnAnalyserConfig newVpnAnalyserConfig) {
        }

        public void onVpnProtectorConfigChanged(VivoNetEvolveConfig.VpnProtectorConfig newVpnProtectorConfig) {
        }

        public void onNetLimitConfigChanged(VivoNetEvolveConfig.NetLimitConfig newNetLimitConfig) {
        }

        public void onNetQosConfigChanged(NetQosConfig newNetQosConfig) {
        }

        public void onNetProcConfigChanged(NetProcConfig newNetProcConfig) {
        }

        public void onNetDiagConfigChanged(NetDiagConfig newNetDiagConfig) {
        }

        public void onNetToastConfigChanged(VivoNetEvolveConfig.NetToastConfig newNetToastConfig) {
        }

        public void onNetAcceleratorConfigChanged(NetAcceleratorConfig newNetAcceleratorConfig) {
        }

        public void onNetSchedConfigChanged(NetSchedConfig netSchedConfig) {
        }

        public void onNetQoeConfigChanged(NetQoeConfig netQoeConfig) {
        }

        public void onNetSynConfigChanged(NetSynConfig netSynConfig) {
        }

        public void onCareerModeConfigChanged(CareerModeConfig careerModeConfig) {
        }
    }

    public static class UidStateListener {
        public void onForegroundUidUpdated(Set<Integer> newForegroundUids) {
        }

        public void onForeActivityUpdated(Map<String, Integer> newForeActivities) {
        }

        public void onUidProcessCreate(int processCreateUid) {
        }

        public void onUidProcessDead(int processDeadUid) {
        }
    }

    public static class NetTrafficListener {
        public void onAllUidNetqualUpdated(Map<Integer, LinkedList<Integer>> newAllUidNetqual) {
        }

        public void onAllUidNetspeedUpdated(Map<Integer, LinkedList<VneNetspeedRecord>> newAllUidNetspeed) {
        }

        public void onAllUidGlobalNetspeedUpdated(Map<Integer, LinkedList<VneNetspeedRecord>> newAllUidGlobalNetspeed) {
        }
    }

    public static class NetvalidListener {
        public void onNetvalidUpdated(boolean newNetvalid) {
        }

        public void onNetTypeChanged(int newNetType) {
        }

        public void onSystemDefaultNetworkAvailable(Network network) {
        }

        public void onSystemDefaultNetworkLost(Network network) {
        }

        public void onVpnNetworkAvailable(Network network) {
        }

        public void onVpnNetworkLost(Network network) {
        }

        public void onInetNetworkAvailable(Network network) {
        }

        public void onInetNetworkLost(Network network) {
        }
    }

    public static class NetDiagListener {
        public void onNetStuckDetect(int uid) {
        }

        public void onNetRTTReport(int uid, int rttAve, int rttVar) {
        }
    }

    public static class NetProcListener {
        public void onConcernProcStartNetwork(int uid, int pid, int tid) {
        }

        public void onConcernNetProcChanged(Map<Integer, Set<NetProcInfo>> concernNetProcs) {
        }
    }

    public static class NetQoeListener {
        public void onDevNetQoeScoreChanged(LinkedList<VneNetQoeScore> scores) {
        }

        public void onUidNetQoeScoreChanged(int uid, LinkedList<VneNetQoeScore> scores) {
        }

        public void onNidNetQoeScoreChanged(int nid, LinkedList<VneNetQoeScore> scores) {
        }
    }
}
