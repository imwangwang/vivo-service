package com.android.server.net.watchlist.vivonetevolve.netproc;

import android.content.Context;
import android.net.Network;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.text.TextUtils;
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
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetProcMonitorServer extends Handler implements VivoNetEvolveConstants, VivoNetEvolveMsgHandler {
    private static final int EVENT_HANDLE_CONCERN_VNE_MSG = 1;
    private static final int EVENT_REMOVE_EXPIRED_NET_PROC = 2;
    private static final int EVENT_SEND_PROC_FILTER_TO_KERNEL = 0;
    public static final int NET_PROC_MONITOR_DURATION = 10000;
    private static final String TAG = "VNE-VNPMS";
    private Set<Integer> mConcernMsgs;
    private Map<Integer, Map<NetProcInfo, Long>> mConcernNetProcs;
    private VivoNetEvolveConstants.AnalyserConfigListener mConfListener;
    private Context mContext;
    private boolean mKernelSupport;
    private boolean mMoniting;
    private long mMonitorNetProcsBegin;
    private Set<Integer> mMonitorTargetNet;
    private NetProcConfig mNetProcConf;
    private ArrayList<VivoNetEvolveConstants.NetProcListener> mNetProcListeners;
    private VivoNetEvolveConstants.NetvalidListener mNetvalidListener;
    private int mSystemDefaultNetId;
    private VivoNetEvolve mVivoNetEvolve;
    private VivoNetEvolveMsgDispatcher mVneMsgDispatcher;
    private int mVpnNetId;

    public VivoNetProcMonitorServer(Context context, Looper looper, VivoNetEvolve vivoNetEvolve, VivoNetEvolveMsgDispatcher vneMsgDispather) {
        super(looper);
        this.mConcernMsgs = (Set) Stream.of((Object[]) new Integer[]{0, 6}).collect(Collectors.toSet());
        this.mKernelSupport = false;
        this.mSystemDefaultNetId = -1;
        this.mVpnNetId = -1;
        this.mMonitorTargetNet = new HashSet();
        this.mMoniting = false;
        this.mNetProcListeners = new ArrayList<>();
        this.mMonitorNetProcsBegin = 0L;
        this.mConcernNetProcs = new HashMap();
        this.mConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netproc.VivoNetProcMonitorServer.1
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onNetProcConfigChanged(NetProcConfig newNetProcConfig) {
                VivoNetProcMonitorServer.this.mNetProcConf = newNetProcConfig;
                VivoNetProcMonitorServer.this.sendUniqueMessage(VivoNetProcMonitorServer.this.obtainMessage(0), 0L);
            }
        };
        this.mNetvalidListener = new VivoNetEvolveConstants.NetvalidListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netproc.VivoNetProcMonitorServer.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkAvailable(Network network) {
                if (VivoNetProcMonitorServer.this.mSystemDefaultNetId != network.getNetId()) {
                    VivoNetProcMonitorServer.this.mSystemDefaultNetId = network.getNetId();
                    VivoNetProcMonitorServer.this.sendUniqueMessage(VivoNetProcMonitorServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkLost(Network network) {
                if (VivoNetProcMonitorServer.this.mSystemDefaultNetId == network.getNetId()) {
                    VivoNetProcMonitorServer.this.mSystemDefaultNetId = -1;
                    VivoNetProcMonitorServer.this.sendUniqueMessage(VivoNetProcMonitorServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkAvailable(Network network) {
                if (VivoNetProcMonitorServer.this.mVpnNetId != network.getNetId()) {
                    VivoNetProcMonitorServer.this.mVpnNetId = network.getNetId();
                    VivoNetProcMonitorServer.this.sendUniqueMessage(VivoNetProcMonitorServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkLost(Network network) {
                if (VivoNetProcMonitorServer.this.mVpnNetId == network.getNetId()) {
                    VivoNetProcMonitorServer.this.mVpnNetId = -1;
                    VivoNetProcMonitorServer.this.sendUniqueMessage(VivoNetProcMonitorServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onInetNetworkAvailable(Network network) {
                if (!VivoNetProcMonitorServer.this.mMonitorTargetNet.contains(Integer.valueOf(network.getNetId()))) {
                    VivoNetProcMonitorServer.this.mMonitorTargetNet.add(Integer.valueOf(network.getNetId()));
                    VivoNetProcMonitorServer.this.sendUniqueMessage(VivoNetProcMonitorServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onInetNetworkLost(Network network) {
                if (VivoNetProcMonitorServer.this.mMonitorTargetNet.contains(Integer.valueOf(network.getNetId()))) {
                    VivoNetProcMonitorServer.this.mMonitorTargetNet.remove(Integer.valueOf(network.getNetId()));
                    VivoNetProcMonitorServer.this.sendUniqueMessage(VivoNetProcMonitorServer.this.obtainMessage(0), 0L);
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
                sendProcFilterToKernel();
                break;
            case 1:
                onHandleVivoNetEvolveMsg((VivoNetEvolveMsg) msg.obj);
                break;
            case 2:
                removeExpiredNetProcInfo(msg.arg1);
                break;
        }
    }

    public void startMonitorProcStartNetwork() {
        this.mMonitorNetProcsBegin = SystemClock.elapsedRealtime();
        sendUniqueMessage(obtainMessage(0), 0L);
    }

    public void registerNetProcListener(VivoNetEvolveConstants.NetProcListener listener) {
        if (!this.mNetProcListeners.contains(listener)) {
            this.mNetProcListeners.add(listener);
        }
        tryStartNetProcMonitor();
    }

    public void unregisterNetProcListener(VivoNetEvolveConstants.NetProcListener listener) {
        if (this.mNetProcListeners.contains(listener)) {
            this.mNetProcListeners.remove(listener);
        }
        tryStopNetProcMonitor();
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler
    public void handleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        if (this.mConcernMsgs.contains(Integer.valueOf(msg.getMsgId()))) {
            sendMessage(obtainMessage(1, msg));
        } else {
            logd("received unconcerned vne msg = " + msg.getMsgId());
        }
    }

    private void tryStartNetProcMonitor() {
        if (this.mMoniting || this.mNetProcListeners.isEmpty()) {
            return;
        }
        this.mMoniting = true;
        sendUniqueMessage(obtainMessage(0), 0L);
    }

    private void tryStopNetProcMonitor() {
        if (!this.mMoniting || !this.mNetProcListeners.isEmpty()) {
            return;
        }
        this.mMoniting = false;
        sendUniqueMessage(obtainMessage(0), 0L);
    }

    private void sendProcFilterToKernel() {
        if (!this.mKernelSupport) {
            return;
        }
        NetProcFilterMsg netProcFilterMsg = (NetProcFilterMsg) VivoNetEvolveMsgFactory.buildEmptyMsg(5);
        long monitorRemainTime = (this.mMonitorNetProcsBegin + 10000) - SystemClock.elapsedRealtime();
        if (!this.mMoniting || this.mNetProcConf == null || !this.mNetProcConf.mFeatureEnabled || this.mSystemDefaultNetId <= 0 || this.mMonitorTargetNet.isEmpty() || ((!this.mNetProcConf.mUnlimitedUid && (this.mNetProcConf.mMonitorUids == null || this.mNetProcConf.mMonitorUids.isEmpty())) || monitorRemainTime <= 0)) {
            netProcFilterMsg.setNetProcEnabled(false);
        } else {
            netProcFilterMsg.setNetProcEnabled(true);
            netProcFilterMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
            netProcFilterMsg.setVpnNetId(this.mVpnNetId);
            netProcFilterMsg.setProcMonitorNetwork(this.mMonitorTargetNet);
            if (this.mNetProcConf.mUnlimitedUid) {
                netProcFilterMsg.setUnlimitUid();
            } else {
                netProcFilterMsg.setNetProcMonitorUid(this.mNetProcConf.mMonitorUids);
            }
            sendUniqueMessage(obtainMessage(0), monitorRemainTime);
        }
        logd("sendProcFilterToKernel = " + netProcFilterMsg);
        this.mVneMsgDispatcher.dispatchVneMsg(netProcFilterMsg);
    }

    private void onHandleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        switch (msg.getMsgId()) {
            case 0:
                this.mKernelSupport = true;
                this.mVivoNetEvolve.registerAnalyserConfigListener(this.mConfListener);
                this.mVivoNetEvolve.registerNetvalidListener(this.mNetvalidListener);
                sendUniqueMessage(obtainMessage(0), 0L);
                break;
            case 6:
                if (msg instanceof NetProcReportMsg) {
                    handleNetProcReportMsg((NetProcReportMsg) msg);
                    break;
                }
                break;
        }
    }

    private void handleNetProcReportMsg(NetProcReportMsg procMsg) {
        NetProcInfo procInfo;
        Map<NetProcInfo, Long> uidConcernProcs;
        if (procMsg == null || (procInfo = procMsg.getNetProcInfo()) == null || TextUtils.isEmpty(procInfo.getProcName())) {
            return;
        }
        logd("new net proc: " + procMsg);
        if (this.mConcernNetProcs.containsKey(Integer.valueOf(procInfo.getUid()))) {
            uidConcernProcs = this.mConcernNetProcs.get(Integer.valueOf(procInfo.getUid()));
        } else {
            uidConcernProcs = new HashMap<>();
            this.mConcernNetProcs.put(Integer.valueOf(procInfo.getUid()), uidConcernProcs);
        }
        boolean concernProcChanged = false;
        if (!uidConcernProcs.containsKey(procInfo)) {
            concernProcChanged = true;
        }
        uidConcernProcs.put(procInfo, Long.valueOf(SystemClock.elapsedRealtime()));
        sendMessageDelayed(obtainMessage(2, procInfo.getUid(), 0), 10000L);
        if (concernProcChanged) {
            notifyConcernNetProcChanged();
        }
        notifyConcernProcStartNetwork(procInfo.getUid(), procInfo.getPid(), procInfo.getTid());
    }

    private void removeExpiredNetProcInfo(int uid) {
        if (this.mConcernNetProcs == null || this.mConcernNetProcs.isEmpty() || !this.mConcernNetProcs.containsKey(Integer.valueOf(uid))) {
            return;
        }
        boolean concernProcChanged = false;
        long current = SystemClock.elapsedRealtime();
        long effectTime = current - 10000;
        Map<NetProcInfo, Long> uidConcernProcs = this.mConcernNetProcs.get(Integer.valueOf(uid));
        Map<NetProcInfo, Long> uidEffectNetProc = new HashMap<>();
        for (NetProcInfo proc : uidConcernProcs.keySet()) {
            long recordTime = uidConcernProcs.get(proc).longValue();
            if (recordTime > effectTime) {
                uidEffectNetProc.put(proc, Long.valueOf(recordTime));
            }
        }
        if (uidEffectNetProc.isEmpty()) {
            this.mConcernNetProcs.remove(Integer.valueOf(uid));
            concernProcChanged = true;
        } else {
            Set<NetProcInfo> oldNetProc = uidConcernProcs.keySet();
            Set<NetProcInfo> newNetProc = uidEffectNetProc.keySet();
            if (oldNetProc.size() != newNetProc.size() || !newNetProc.containsAll(oldNetProc)) {
                uidConcernProcs.clear();
                uidConcernProcs.putAll(uidEffectNetProc);
                concernProcChanged = true;
            }
        }
        if (concernProcChanged) {
            notifyConcernNetProcChanged();
        }
    }

    private void notifyConcernProcStartNetwork(int uid, int pid, int tid) {
        if (this.mNetProcListeners.size() > 0) {
            Iterator<VivoNetEvolveConstants.NetProcListener> it = this.mNetProcListeners.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.NetProcListener listener = it.next();
                listener.onConcernProcStartNetwork(uid, pid, tid);
            }
        }
    }

    private void notifyConcernNetProcChanged() {
        if (this.mNetProcListeners.size() > 0) {
            Map<Integer, Set<NetProcInfo>> concernNetProcs = new HashMap<>();
            for (Integer uid : this.mConcernNetProcs.keySet()) {
                concernNetProcs.put(uid, this.mConcernNetProcs.get(uid).keySet());
            }
            Iterator<VivoNetEvolveConstants.NetProcListener> it = this.mNetProcListeners.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.NetProcListener listener = it.next();
                listener.onConcernNetProcChanged(concernNetProcs);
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
