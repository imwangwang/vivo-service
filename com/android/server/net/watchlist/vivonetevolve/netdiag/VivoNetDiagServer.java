package com.android.server.net.watchlist.vivonetevolve.netdiag;

import android.content.Context;
import android.net.Network;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgDispatcher;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetDiagServer extends Handler implements VivoNetEvolveConstants, VivoNetEvolveMsgHandler {
    private static final int EVENT_HANDLE_CONCERN_VNE_MSG = 1;
    private static final int EVENT_SEND_DIAG_FILTER_TO_KERNEL = 0;
    public static final int NET_DIAG_DURATION = 10000;
    private static final String TAG = "VNE-VNDS";
    private Set<Integer> mConcernMsgs;
    private VivoNetEvolveConstants.AnalyserConfigListener mConfListener;
    private Context mContext;
    private Set<Integer> mDiagTargetNet;
    private boolean mKernelSupport;
    private boolean mMoniting;
    private NetDiagConfig mNetDiagConf;
    private ArrayList<VivoNetEvolveConstants.NetDiagListener> mNetDiagListeners;
    private VivoNetEvolveConstants.NetvalidListener mNetvalidListener;
    private int mSystemDefaultNetId;
    private Map<Integer, Map<NetDiagSock, Long>> mUidActiveSocks;
    private Map<Integer, Long> mUidReportStuckTime;
    private Map<Integer, List<NetStuckRecord>> mUidStuckRecords;
    private VivoNetEvolve mVivoNetEvolve;
    private VivoNetEvolveMsgDispatcher mVneMsgDispatcher;
    private int mVpnNetId;

    private static class NetStuckRecord {
        public NetDiagSock mRecordSock;
        public long mRecordTime;
        public int mRecordType;

        private NetStuckRecord() {
            this.mRecordSock = null;
            this.mRecordType = 0;
            this.mRecordTime = 0L;
        }
    }

    public VivoNetDiagServer(Context context, Looper looper, VivoNetEvolve vivoNetEvolve, VivoNetEvolveMsgDispatcher vneMsgDispather) {
        super(looper);
        this.mConcernMsgs = (Set) Stream.of((Object[]) new Integer[]{0, 4}).collect(Collectors.toSet());
        this.mKernelSupport = false;
        this.mSystemDefaultNetId = -1;
        this.mVpnNetId = -1;
        this.mDiagTargetNet = new HashSet();
        this.mMoniting = false;
        this.mNetDiagListeners = new ArrayList<>();
        this.mUidReportStuckTime = new HashMap();
        this.mUidActiveSocks = new HashMap();
        this.mUidStuckRecords = new HashMap();
        this.mConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netdiag.VivoNetDiagServer.1
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onNetDiagConfigChanged(NetDiagConfig newNetDiagConfig) {
                VivoNetDiagServer.this.mNetDiagConf = newNetDiagConfig;
                VivoNetDiagServer.this.sendUniqueMessage(VivoNetDiagServer.this.obtainMessage(0), 0L);
            }
        };
        this.mNetvalidListener = new VivoNetEvolveConstants.NetvalidListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netdiag.VivoNetDiagServer.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkAvailable(Network network) {
                if (VivoNetDiagServer.this.mSystemDefaultNetId != network.getNetId()) {
                    VivoNetDiagServer.this.mSystemDefaultNetId = network.getNetId();
                    VivoNetDiagServer.this.sendUniqueMessage(VivoNetDiagServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkLost(Network network) {
                if (VivoNetDiagServer.this.mSystemDefaultNetId == network.getNetId()) {
                    VivoNetDiagServer.this.mSystemDefaultNetId = -1;
                    VivoNetDiagServer.this.sendUniqueMessage(VivoNetDiagServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkAvailable(Network network) {
                if (VivoNetDiagServer.this.mVpnNetId != network.getNetId()) {
                    VivoNetDiagServer.this.mVpnNetId = network.getNetId();
                    VivoNetDiagServer.this.sendUniqueMessage(VivoNetDiagServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkLost(Network network) {
                if (VivoNetDiagServer.this.mVpnNetId == network.getNetId()) {
                    VivoNetDiagServer.this.mVpnNetId = -1;
                    VivoNetDiagServer.this.sendUniqueMessage(VivoNetDiagServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onInetNetworkAvailable(Network network) {
                if (!VivoNetDiagServer.this.mDiagTargetNet.contains(Integer.valueOf(network.getNetId()))) {
                    VivoNetDiagServer.this.mDiagTargetNet.add(Integer.valueOf(network.getNetId()));
                    VivoNetDiagServer.this.sendUniqueMessage(VivoNetDiagServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onInetNetworkLost(Network network) {
                if (VivoNetDiagServer.this.mDiagTargetNet.contains(Integer.valueOf(network.getNetId()))) {
                    VivoNetDiagServer.this.mDiagTargetNet.remove(Integer.valueOf(network.getNetId()));
                    VivoNetDiagServer.this.sendUniqueMessage(VivoNetDiagServer.this.obtainMessage(0), 0L);
                }
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mVneMsgDispatcher = vneMsgDispather;
        this.mVneMsgDispatcher.registerConcernMsg(this.mConcernMsgs, this);
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 0:
                sendDiagFilterToKernel();
                break;
            case 1:
                onHandleVivoNetEvolveMsg((VivoNetEvolveMsg) msg.obj);
                break;
        }
    }

    public void registerNetDiagListener(VivoNetEvolveConstants.NetDiagListener listener) {
        if (!VivoNetEvolve.isCalledFromVNE("registerNetDiagListener")) {
            return;
        }
        if (!this.mNetDiagListeners.contains(listener)) {
            this.mNetDiagListeners.add(listener);
        }
        tryStartNetvalidChecker();
    }

    public void unregisterNetDiagListener(VivoNetEvolveConstants.NetDiagListener listener) {
        if (!VivoNetEvolve.isCalledFromVNE("unregisterNetDiagListener")) {
            return;
        }
        if (this.mNetDiagListeners.contains(listener)) {
            this.mNetDiagListeners.remove(listener);
        }
        tryStopNetvalidChecker();
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler
    public void handleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        if (this.mConcernMsgs.contains(Integer.valueOf(msg.getMsgId()))) {
            sendMessage(obtainMessage(1, msg));
        } else {
            logd("received unconcerned vne msg = " + msg.getMsgId());
        }
    }

    private void tryStartNetvalidChecker() {
        if (this.mMoniting || this.mNetDiagListeners.isEmpty()) {
            return;
        }
        this.mMoniting = true;
        sendUniqueMessage(obtainMessage(0), 0L);
    }

    private void tryStopNetvalidChecker() {
        if (!this.mMoniting || !this.mNetDiagListeners.isEmpty()) {
            return;
        }
        this.mMoniting = false;
        sendUniqueMessage(obtainMessage(0), 0L);
    }

    private void sendDiagFilterToKernel() {
        if (!this.mKernelSupport) {
            return;
        }
        NetDiagFilterMsg netDiagFilterMsg = (NetDiagFilterMsg) VivoNetEvolveMsgFactory.buildEmptyMsg(3);
        if (!this.mMoniting || this.mNetDiagConf == null || !this.mNetDiagConf.mFeatureEnabled || ((!this.mNetDiagConf.mDiagUnlimitedUid && (this.mNetDiagConf.mDiagUids == null || this.mNetDiagConf.mDiagUids.isEmpty())) || this.mSystemDefaultNetId <= 0 || this.mDiagTargetNet.isEmpty())) {
            netDiagFilterMsg.setNetDiagEnabled(false);
        } else {
            netDiagFilterMsg.setNetDiagEnabled(true);
            netDiagFilterMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
            netDiagFilterMsg.setVpnNetId(this.mVpnNetId);
            netDiagFilterMsg.setNetDiagNetwork(this.mDiagTargetNet);
            if (this.mNetDiagConf.mDiagUnlimitedUid) {
                netDiagFilterMsg.setUnlimitUid();
            } else {
                netDiagFilterMsg.setNetDiagUid(this.mNetDiagConf.mDiagUids);
            }
        }
        logd("sendDiagFilterToKernel = " + netDiagFilterMsg);
        this.mVneMsgDispatcher.dispatchVneMsg(netDiagFilterMsg);
    }

    private void onHandleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        switch (msg.getMsgId()) {
            case 0:
                this.mKernelSupport = true;
                this.mVivoNetEvolve.registerAnalyserConfigListener(this.mConfListener);
                this.mVivoNetEvolve.registerNetvalidListener(this.mNetvalidListener);
                sendUniqueMessage(obtainMessage(0), 0L);
                break;
            case 4:
                if (msg instanceof NetDiagReportMsg) {
                    handleNetDiagReportMsg((NetDiagReportMsg) msg);
                    break;
                }
                break;
        }
    }

    private void handleNetDiagReportMsg(NetDiagReportMsg diagMsg) {
        if (NetDiagReportMsg.DIAG_TYPE_SOCK_DESTROY == diagMsg.getDiagType() || NetDiagReportMsg.DIAG_TYPE_SOCK_ACTIVE == diagMsg.getDiagType()) {
            updateActiveSockForUid(diagMsg);
        } else {
            updateStuckRecordForUid(diagMsg);
        }
        checkNetStuckForUid(diagMsg.getUid());
    }

    private void updateActiveSock(Map<NetDiagSock, Long> activeSock, NetDiagReportMsg diagMsg) {
        if (activeSock == null || diagMsg == null) {
            return;
        }
        NetDiagSock curDiagSock = diagMsg.getNetDiagSock();
        if (NetDiagReportMsg.DIAG_TYPE_SOCK_DESTROY == diagMsg.getDiagType()) {
            if (activeSock.containsKey(curDiagSock)) {
                activeSock.remove(curDiagSock);
            }
        } else if (NetDiagReportMsg.DIAG_TYPE_SOCK_ACTIVE == diagMsg.getDiagType()) {
            activeSock.put(curDiagSock, Long.valueOf(SystemClock.elapsedRealtime()));
        }
    }

    private void updateStuckRecord(List<NetStuckRecord> stuckRecord, NetDiagReportMsg diagMsg) {
        if (stuckRecord == null || diagMsg == null) {
            return;
        }
        NetStuckRecord newRecord = new NetStuckRecord();
        newRecord.mRecordSock = diagMsg.getNetDiagSock();
        newRecord.mRecordType = diagMsg.getDiagType();
        newRecord.mRecordTime = SystemClock.elapsedRealtime();
        stuckRecord.add(newRecord);
    }

    private boolean isNetStuckDetected(Map<NetDiagSock, Long> activeSock, List<NetStuckRecord> stuckRecord) {
        if (activeSock == null || stuckRecord == null || stuckRecord.isEmpty()) {
            return false;
        }
        long current = SystemClock.elapsedRealtime();
        long effectTime = current - 10000;
        Iterator<Map.Entry<NetDiagSock, Long>> activeSockIt = activeSock.entrySet().iterator();
        while (activeSockIt.hasNext()) {
            Map.Entry<NetDiagSock, Long> sockEntry = activeSockIt.next();
            if (sockEntry.getValue().longValue() < effectTime) {
                activeSockIt.remove();
            }
        }
        int[] stuckInfo = new int[NetDiagReportMsg.DIAG_TYPE_MAX + 1];
        Iterator<NetStuckRecord> stuckRecordIt = stuckRecord.iterator();
        while (stuckRecordIt.hasNext()) {
            NetStuckRecord record = stuckRecordIt.next();
            if (record.mRecordTime < effectTime) {
                stuckRecordIt.remove();
            } else if (NetDiagReportMsg.DIAG_TYPE_HANDSHAKE == record.mRecordType || activeSock.containsKey(record.mRecordSock)) {
                int i = record.mRecordType;
                stuckInfo[i] = stuckInfo[i] + 1;
            } else {
                stuckRecordIt.remove();
            }
        }
        int totalSock = activeSock.size() + stuckInfo[NetDiagReportMsg.DIAG_TYPE_HANDSHAKE];
        double shakeProp = stuckInfo[NetDiagReportMsg.DIAG_TYPE_HANDSHAKE] / (totalSock > 0 ? totalSock : 1);
        int activeScore = activeSock.size() * 10;
        int stuckScore = (stuckInfo[NetDiagReportMsg.DIAG_TYPE_RETRANS] * 8) + (stuckInfo[NetDiagReportMsg.DIAG_TYPE_RCVOOO] * 6) + (stuckInfo[NetDiagReportMsg.DIAG_TYPE_RTTESTI] * 4);
        double stuckProp = stuckScore / (activeScore > 0 ? activeScore : stuckScore);
        if (totalSock > 0) {
            boolean isNetStuck = false;
            if (totalSock >= 40 && shakeProp >= 0.4d) {
                isNetStuck = true;
            } else if (totalSock >= 20 && shakeProp >= 0.45d) {
                isNetStuck = true;
            } else if (totalSock >= 10 && shakeProp >= 0.5d) {
                isNetStuck = true;
            } else if (activeScore >= 200 && stuckProp >= 0.4d) {
                isNetStuck = true;
            } else if (activeScore >= 150 && stuckProp >= 0.45d) {
                isNetStuck = true;
            } else if (activeScore >= 100 && stuckProp >= 0.5d) {
                isNetStuck = true;
            }
            if (isNetStuck) {
                logd("NetStuckDetected: shakeFail/activesock(" + stuckInfo[NetDiagReportMsg.DIAG_TYPE_HANDSHAKE] + "/" + activeSock.size() + ")->shakeProp(" + String.format("%3.2f", Double.valueOf(shakeProp)) + "), [retrans(" + stuckInfo[NetDiagReportMsg.DIAG_TYPE_RETRANS] + ")rcvooo(" + stuckInfo[NetDiagReportMsg.DIAG_TYPE_RCVOOO] + ")rttDelay(" + stuckInfo[NetDiagReportMsg.DIAG_TYPE_RTTESTI] + ")],stuckScore/activeScore(" + stuckScore + "/" + activeScore + ")->stuckProp(" + String.format("%3.2f", Double.valueOf(stuckProp)) + ")");
            }
            return isNetStuck;
        }
        return false;
    }

    private Map<NetDiagSock, Long> getUidActiveSock(int uid) {
        if (this.mUidActiveSocks.containsKey(Integer.valueOf(uid))) {
            return this.mUidActiveSocks.get(Integer.valueOf(uid));
        }
        Map<NetDiagSock, Long> uidActiveSock = new HashMap<>();
        this.mUidActiveSocks.put(Integer.valueOf(uid), uidActiveSock);
        return uidActiveSock;
    }

    private List<NetStuckRecord> getUidStuckRecord(int uid) {
        if (this.mUidStuckRecords.containsKey(Integer.valueOf(uid))) {
            return this.mUidStuckRecords.get(Integer.valueOf(uid));
        }
        List<NetStuckRecord> uidStuckRecord = new ArrayList<>();
        this.mUidStuckRecords.put(Integer.valueOf(uid), uidStuckRecord);
        return uidStuckRecord;
    }

    private void updateActiveSockForUid(NetDiagReportMsg diagMsg) {
        if (NetDiagReportMsg.DIAG_TYPE_SOCK_DESTROY == diagMsg.getDiagType() && diagMsg.getRttMin() > 0 && diagMsg.getRttAve() > 0 && diagMsg.getRttVar() > 0) {
            notifyNetRTTReportedForUid(diagMsg.getUid(), diagMsg.getRttAve(), diagMsg.getRttVar());
        }
        updateActiveSock(getUidActiveSock(diagMsg.getUid()), diagMsg);
    }

    private void updateStuckRecordForUid(NetDiagReportMsg diagMsg) {
        updateStuckRecord(getUidStuckRecord(diagMsg.getUid()), diagMsg);
    }

    private void checkNetStuckForUid(int uid) {
        long lastReportTime = this.mUidReportStuckTime.getOrDefault(Integer.valueOf(uid), 0L).longValue();
        long current = SystemClock.elapsedRealtime();
        if (current - lastReportTime < 10000) {
            return;
        }
        Map<NetDiagSock, Long> uidActiveSock = getUidActiveSock(uid);
        List<NetStuckRecord> uidStuckRecord = getUidStuckRecord(uid);
        if (uidActiveSock == null || uidActiveSock.isEmpty()) {
            if (uidStuckRecord != null) {
                uidStuckRecord.clear();
            }
        } else if (isNetStuckDetected(uidActiveSock, uidStuckRecord)) {
            uidStuckRecord.clear();
            this.mUidReportStuckTime.put(Integer.valueOf(uid), Long.valueOf(current));
            notifyNetStuckDetectedForUid(uid);
        }
    }

    private void notifyNetStuckDetectedForUid(int uid) {
        if (this.mNetDiagListeners.size() > 0) {
            Iterator<VivoNetEvolveConstants.NetDiagListener> it = this.mNetDiagListeners.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.NetDiagListener listener = it.next();
                listener.onNetStuckDetect(uid);
            }
        }
    }

    private void notifyNetRTTReportedForUid(int uid, int rttAve, int rttVar) {
        if (this.mNetDiagListeners.size() > 0) {
            Iterator<VivoNetEvolveConstants.NetDiagListener> it = this.mNetDiagListeners.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.NetDiagListener listener = it.next();
                listener.onNetRTTReport(uid, rttAve, rttVar);
            }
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

    private static void logd(String s) {
        VSlog.d(TAG, s);
    }
}
