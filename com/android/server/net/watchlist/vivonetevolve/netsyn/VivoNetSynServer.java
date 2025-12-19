package com.android.server.net.watchlist.vivonetevolve.netsyn;

import android.content.Context;
import android.content.Intent;
import android.net.Network;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.UserHandle;
import android.text.TextUtils;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgDispatcher;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler;
import com.vivo.services.qos.config.QoSConfigConstants;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetSynServer extends Handler implements VivoNetEvolveConstants, VivoNetEvolveMsgHandler {
    private static final String ACTION_GRAB_TICKET_ENGINE_START = "vivo.intent.action.GRAB_TICKET_ENGINE_START";
    private static final int EVENT_APP_NETQOE_SCORE_UPDATE = 4;
    private static final int EVENT_DEV_NETQOE_SCORE_UPDATE = 3;
    private static final int EVENT_EVAL_NOTIFY_ENGINE_START = 6;
    private static final int EVENT_HANDLE_CONCERN_VNE_MSG = 1;
    private static final int EVENT_HANDLE_NETSYN_UID_UPDATE = 2;
    private static final int EVENT_SEND_SYN_FILTER_TO_KERNEL = 0;
    private static final int EVENT_SHOW_ENGINE_START_NOTIFY = 7;
    private static final int EVENT_UPDATE_EFFECTIVE_RULES = 5;
    private static final int NET_QOE_LEVEL_BAD = 2;
    private static final int NET_QOE_LEVEL_GOOD = 1;
    private static final int NET_QOE_LEVEL_NORMAL = 0;
    private static final int NET_QOE_LEVEL_UNKNOW = -1;
    private static final String TAG = "VNE-VNSS";
    private Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetQoeScore>> mConcernAppNetQoeScore;
    private Set<Integer> mConcernMsgs;
    private Set<Integer> mConcernUids;
    private VivoNetEvolveConstants.AnalyserConfigListener mConfListener;
    private Context mContext;
    private LinkedList<VivoNetEvolveConstants.VneNetQoeScore> mDevNetQoeScore;
    private Set<NetSynRule> mEffectiveSynRules;
    private Map<String, Integer> mForeActivities;
    private Set<Integer> mForegroundUids;
    private boolean mKernelSupport;
    private ServerNetQoeListener mNetQoeListener;
    private NetSynConfig mNetSynConf;
    private VivoNetEvolveConstants.NetvalidListener mNetvalidListener;
    private int mSystemDefaultNetId;
    private Map<Integer, Boolean> mUidNotifyStates;
    private VivoNetEvolveConstants.UidStateListener mUidStateListener;
    private VivoNetEvolve mVivoNetEvolve;
    private VivoNetEvolveMsgDispatcher mVneMsgDispatcher;
    private int mVpnNetId;

    private class ServerNetQoeListener extends VivoNetEvolveConstants.NetQoeListener {
        private boolean mIsDevListen;
        private Set<Integer> mListenUids;

        private ServerNetQoeListener() {
            this.mListenUids = new HashSet();
        }

        public void updateDevNetQoeListenState(boolean listen) {
            if (this.mIsDevListen != listen) {
                if (listen) {
                    VivoNetSynServer.logd("registerDevNetQoeListener");
                    VivoNetSynServer.this.mVivoNetEvolve.registerDevNetQoeListener(this, VivoNetSynServer.this);
                } else {
                    VivoNetSynServer.logd("unregisterDevNetQoeListener");
                    VivoNetSynServer.this.mVivoNetEvolve.unregisterDevNetQoeListener(this);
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
                    VivoNetSynServer.logd("unregisterUidNetQoeListener uid = " + cancelUids);
                    try {
                        VivoNetSynServer.this.mVivoNetEvolve.unregisterUidNetQoeListener(Arrays.stream((Integer[]) cancelUids.toArray(new Integer[0])).mapToInt(new VivoNetSynServer$ServerNetQoeListener$$ExternalSyntheticLambda0()).toArray(), this);
                    } catch (Exception e) {
                    }
                }
                if (!this.mListenUids.isEmpty()) {
                    VivoNetSynServer.logd("registerUidNetQoeListener uid = " + this.mListenUids);
                    try {
                        VivoNetSynServer.this.mVivoNetEvolve.registerUidNetQoeListener(Arrays.stream((Integer[]) this.mListenUids.toArray(new Integer[0])).mapToInt(new VivoNetSynServer$ServerNetQoeListener$$ExternalSyntheticLambda0()).toArray(), this, VivoNetSynServer.this);
                    } catch (Exception e2) {
                    }
                }
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetQoeListener
        public void onDevNetQoeScoreChanged(LinkedList<VivoNetEvolveConstants.VneNetQoeScore> scores) {
            if (scores != null && !scores.isEmpty()) {
                VivoNetSynServer.this.sendMessage(VivoNetSynServer.this.obtainMessage(3, scores));
            }
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetQoeListener
        public void onUidNetQoeScoreChanged(int uid, LinkedList<VivoNetEvolveConstants.VneNetQoeScore> scores) {
            if (scores != null && !scores.isEmpty()) {
                VivoNetSynServer.this.sendMessage(VivoNetSynServer.this.obtainMessage(4, uid, 0, scores));
            }
        }
    }

    public VivoNetSynServer(Context context, Looper looper, VivoNetEvolve vivoNetEvolve, VivoNetEvolveMsgDispatcher vneMsgDispather) {
        super(looper);
        this.mConcernMsgs = (Set) Stream.of(0).collect(Collectors.toSet());
        this.mKernelSupport = false;
        this.mSystemDefaultNetId = -1;
        this.mVpnNetId = -1;
        this.mConcernUids = new HashSet();
        this.mForegroundUids = new HashSet();
        this.mForeActivities = new HashMap();
        this.mNetQoeListener = new ServerNetQoeListener();
        this.mDevNetQoeScore = new LinkedList<>();
        this.mConcernAppNetQoeScore = new HashMap();
        this.mEffectiveSynRules = new HashSet();
        this.mUidNotifyStates = new HashMap();
        this.mConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netsyn.VivoNetSynServer.1
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onNetSynConfigChanged(NetSynConfig newNetSynConfig) {
                VivoNetSynServer.this.mNetSynConf = newNetSynConfig;
                VivoNetSynServer.this.mConcernUids.clear();
                if (VivoNetSynServer.this.mNetSynConf != null && VivoNetSynServer.this.mNetSynConf.mUidSynRules != null && !VivoNetSynServer.this.mNetSynConf.mUidSynRules.isEmpty()) {
                    for (Integer ruleUid : VivoNetSynServer.this.mNetSynConf.mUidSynRules.keySet()) {
                        if (268435455 != ruleUid.intValue()) {
                            VivoNetSynServer.this.mConcernUids.add(ruleUid);
                        }
                    }
                }
                VivoNetSynServer.this.sendUniqueMessage(VivoNetSynServer.this.obtainMessage(2), 0L);
            }
        };
        this.mNetvalidListener = new VivoNetEvolveConstants.NetvalidListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netsyn.VivoNetSynServer.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkAvailable(Network network) {
                if (VivoNetSynServer.this.mSystemDefaultNetId != network.getNetId()) {
                    VivoNetSynServer.this.mSystemDefaultNetId = network.getNetId();
                    VivoNetSynServer.this.sendUniqueMessage(VivoNetSynServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkLost(Network network) {
                if (VivoNetSynServer.this.mSystemDefaultNetId == network.getNetId()) {
                    VivoNetSynServer.this.mSystemDefaultNetId = -1;
                    VivoNetSynServer.this.sendUniqueMessage(VivoNetSynServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkAvailable(Network network) {
                if (VivoNetSynServer.this.mVpnNetId != network.getNetId()) {
                    VivoNetSynServer.this.mVpnNetId = network.getNetId();
                    VivoNetSynServer.this.sendUniqueMessage(VivoNetSynServer.this.obtainMessage(0), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkLost(Network network) {
                if (VivoNetSynServer.this.mVpnNetId == network.getNetId()) {
                    VivoNetSynServer.this.mVpnNetId = -1;
                    VivoNetSynServer.this.sendUniqueMessage(VivoNetSynServer.this.obtainMessage(0), 0L);
                }
            }
        };
        this.mUidStateListener = new VivoNetEvolveConstants.UidStateListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netsyn.VivoNetSynServer.3
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.UidStateListener
            public void onForegroundUidUpdated(Set<Integer> newForegroundUids) {
                VivoNetSynServer.this.mForegroundUids.clear();
                VivoNetSynServer.this.mForegroundUids.addAll(newForegroundUids);
                VivoNetSynServer.this.sendUniqueMessage(VivoNetSynServer.this.obtainMessage(2), 0L);
                Iterator<Map.Entry<Integer, Boolean>> uidNotifyStateIt = VivoNetSynServer.this.mUidNotifyStates.entrySet().iterator();
                while (uidNotifyStateIt.hasNext()) {
                    Map.Entry<Integer, Boolean> uidNotifyStateEntry = uidNotifyStateIt.next();
                    if (!VivoNetSynServer.this.mForegroundUids.contains(uidNotifyStateEntry.getKey())) {
                        uidNotifyStateIt.remove();
                    }
                }
                if (VivoNetSynServer.this.mNetSynConf != null && VivoNetSynServer.this.mNetSynConf.mUidNotiRules != null && !VivoNetSynServer.this.mNetSynConf.mUidNotiRules.isEmpty()) {
                    for (Integer foreUid : VivoNetSynServer.this.mForegroundUids) {
                        if (!VivoNetSynServer.this.mUidNotifyStates.containsKey(foreUid) && VivoNetSynServer.this.mNetSynConf.mUidNotiRules.containsKey(foreUid)) {
                            VivoNetSynServer.this.mUidNotifyStates.put(foreUid, false);
                            VivoNetSynServer.this.sendUniqueMessage(VivoNetSynServer.this.obtainMessage(6), 0L);
                        }
                    }
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.UidStateListener
            public void onForeActivityUpdated(Map<String, Integer> newForeActivities) {
                VivoNetSynServer.this.mForeActivities.clear();
                VivoNetSynServer.this.mForeActivities.putAll(newForeActivities);
                VivoNetSynServer.this.sendUniqueMessage(VivoNetSynServer.this.obtainMessage(6), 0L);
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mVneMsgDispatcher = vneMsgDispather;
        this.mVneMsgDispatcher.registerConcernMsg(this.mConcernMsgs, this);
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler
    public void handleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        if (this.mConcernMsgs.contains(Integer.valueOf(msg.getMsgId()))) {
            sendMessage(obtainMessage(1, msg));
        } else {
            logd("received unconcerned vne msg = " + msg.getMsgId());
        }
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 0:
                sendSynFilterToKernel();
                break;
            case 1:
                onHandleVivoNetEvolveMsg((VivoNetEvolveMsg) msg.obj);
                break;
            case 2:
                onHandleNetSynUidUpdate();
                break;
            case 3:
                onDevNetQoeScoreChanged((LinkedList) msg.obj);
                break;
            case 4:
                onAppNetQoeScoreChanged(msg.arg1, (LinkedList) msg.obj);
                break;
            case 5:
                onUpdateEffectiveRules();
                break;
            case 6:
                evalNotifyEngineStart();
                break;
            case 7:
                showEngineStartNotify(msg.arg1);
                break;
        }
    }

    private void sendSynFilterToKernel() {
        if (!this.mKernelSupport) {
            return;
        }
        NetSynFilterMsg netSynFilterMsg = (NetSynFilterMsg) VivoNetEvolveMsgFactory.buildEmptyMsg(10);
        if (this.mSystemDefaultNetId <= 0 || this.mEffectiveSynRules.isEmpty()) {
            netSynFilterMsg.setNetSynEnabled(false);
        } else {
            netSynFilterMsg.setNetSynEnabled(true);
            netSynFilterMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
            netSynFilterMsg.setVpnNetId(this.mVpnNetId);
            Set<Integer> synTargetNet = new HashSet<>();
            synTargetNet.add(Integer.valueOf(this.mSystemDefaultNetId));
            netSynFilterMsg.setNetSynNetwork(synTargetNet);
            netSynFilterMsg.setNetSynRules(this.mEffectiveSynRules);
        }
        logd("sendSynFilterToKernel = " + netSynFilterMsg);
        this.mVneMsgDispatcher.dispatchVneMsg(netSynFilterMsg);
    }

    private void onHandleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        switch (msg.getMsgId()) {
            case 0:
                this.mKernelSupport = true;
                this.mVivoNetEvolve.registerAnalyserConfigListener(this.mConfListener);
                this.mVivoNetEvolve.registerNetvalidListener(this.mNetvalidListener);
                this.mVivoNetEvolve.registerUidStateListener(this.mUidStateListener);
                sendUniqueMessage(obtainMessage(0), 0L);
                break;
        }
    }

    private void onHandleNetSynUidUpdate() {
        Set<Integer> listenUids = new HashSet<>();
        for (Integer foregroundUid : this.mForegroundUids) {
            if (this.mConcernUids.contains(Integer.valueOf(UserHandle.getAppId(foregroundUid.intValue())))) {
                listenUids.add(foregroundUid);
            }
        }
        this.mNetQoeListener.updateDevNetQoeListenState(!listenUids.isEmpty());
        this.mNetQoeListener.updateUidNetQoeListenState(listenUids);
        sendUniqueMessage(obtainMessage(5), 0L);
    }

    private void onDevNetQoeScoreChanged(LinkedList<VivoNetEvolveConstants.VneNetQoeScore> netQoeScores) {
        this.mDevNetQoeScore.clear();
        this.mDevNetQoeScore.addAll(netQoeScores);
        sendUniqueMessage(obtainMessage(5), 0L);
    }

    private void onAppNetQoeScoreChanged(int uid, LinkedList<VivoNetEvolveConstants.VneNetQoeScore> netQoeScores) {
        this.mConcernAppNetQoeScore.put(Integer.valueOf(uid), netQoeScores);
        sendUniqueMessage(obtainMessage(5), 0L);
    }

    private void onUpdateEffectiveRules() {
        Set<NetSynRule> newEffectiveRules = new HashSet<>();
        if (this.mNetSynConf.mUidSynRules != null && !this.mNetSynConf.mUidSynRules.isEmpty() && 1 == getNetQoeScoreLevel(this.mDevNetQoeScore)) {
            NetSynRule unlimitUidRule = this.mNetSynConf.mUidSynRules.get(268435455);
            if (unlimitUidRule != null) {
                newEffectiveRules.add(unlimitUidRule);
            }
            for (Integer foreUid : this.mForegroundUids) {
                if (this.mNetSynConf.mUidSynRules.containsKey(Integer.valueOf(UserHandle.getAppId(foreUid.intValue()))) && this.mConcernAppNetQoeScore.containsKey(foreUid) && 1 == getNetQoeScoreLevel(this.mConcernAppNetQoeScore.get(foreUid))) {
                    NetSynRule realUidRule = this.mNetSynConf.mUidSynRules.get(Integer.valueOf(UserHandle.getAppId(foreUid.intValue())));
                    realUidRule.setUid(foreUid.intValue());
                    newEffectiveRules.add(realUidRule);
                }
            }
        }
        if (newEffectiveRules.size() != this.mEffectiveSynRules.size() || !newEffectiveRules.containsAll(this.mEffectiveSynRules)) {
            this.mEffectiveSynRules.clear();
            this.mEffectiveSynRules.addAll(newEffectiveRules);
            sendUniqueMessage(obtainMessage(0), 0L);
        }
    }

    private void evalNotifyEngineStart() {
        if (this.mNetSynConf == null || this.mNetSynConf.mUidNotiRules == null || this.mNetSynConf.mUidNotiRules.isEmpty()) {
            return;
        }
        for (String foreActivity : this.mForeActivities.keySet()) {
            if (this.mNetSynConf.mUidNotiRules.containsKey(Integer.valueOf(UserHandle.getAppId(this.mForeActivities.get(foreActivity).intValue()))) && TextUtils.equals(foreActivity, this.mNetSynConf.mUidNotiRules.get(Integer.valueOf(UserHandle.getAppId(this.mForeActivities.get(foreActivity).intValue())))) && this.mUidNotifyStates.containsKey(this.mForeActivities.get(foreActivity)) && !this.mUidNotifyStates.get(this.mForeActivities.get(foreActivity)).booleanValue()) {
                if (!hasMessages(7)) {
                    sendMessageDelayed(obtainMessage(7, this.mForeActivities.get(foreActivity).intValue(), 0), 1000L);
                    return;
                }
                return;
            }
        }
    }

    private void showEngineStartNotify(int notifyUid) {
        if (this.mNetSynConf == null || this.mNetSynConf.mUidNotiRules == null || this.mNetSynConf.mUidNotiRules.isEmpty()) {
            return;
        }
        boolean isUidStillFore = false;
        Iterator<String> it = this.mForeActivities.keySet().iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            String foreActivity = it.next();
            if (this.mForeActivities.get(foreActivity).intValue() == notifyUid && this.mNetSynConf.mUidNotiRules.containsKey(Integer.valueOf(UserHandle.getAppId(notifyUid))) && TextUtils.equals(foreActivity, this.mNetSynConf.mUidNotiRules.get(Integer.valueOf(UserHandle.getAppId(notifyUid)))) && this.mUidNotifyStates.containsKey(Integer.valueOf(notifyUid)) && !this.mUidNotifyStates.get(Integer.valueOf(notifyUid)).booleanValue()) {
                isUidStillFore = true;
                break;
            }
        }
        if (isUidStillFore) {
            this.mUidNotifyStates.put(Integer.valueOf(notifyUid), true);
            if (this.mSystemDefaultNetId > 0) {
                Intent intent = new Intent(ACTION_GRAB_TICKET_ENGINE_START);
                intent.setPackage(QoSConfigConstants.TAG_PHONE);
                this.mContext.sendBroadcast(intent);
            }
        }
    }

    private int getNetQoeScoreLevel(LinkedList<VivoNetEvolveConstants.VneNetQoeScore> scores) {
        if (scores == null || scores.isEmpty() || scores.size() < 3) {
            return -1;
        }
        if (scores.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netsyn.VivoNetSynServer$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoNetSynServer.lambda$getNetQoeScoreLevel$0((VivoNetEvolveConstants.VneNetQoeScore) obj);
            }
        }).count() >= 3 && scores.stream().noneMatch(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netsyn.VivoNetSynServer$$ExternalSyntheticLambda1
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoNetSynServer.lambda$getNetQoeScoreLevel$1((VivoNetEvolveConstants.VneNetQoeScore) obj);
            }
        })) {
            return 1;
        }
        if (scores.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netsyn.VivoNetSynServer$$ExternalSyntheticLambda2
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoNetSynServer.lambda$getNetQoeScoreLevel$2((VivoNetEvolveConstants.VneNetQoeScore) obj);
            }
        }).count() >= 3) {
            return 2;
        }
        return 0;
    }

    static /* synthetic */ boolean lambda$getNetQoeScoreLevel$0(VivoNetEvolveConstants.VneNetQoeScore score) {
        return score.mScore >= 80;
    }

    static /* synthetic */ boolean lambda$getNetQoeScoreLevel$1(VivoNetEvolveConstants.VneNetQoeScore score) {
        return -1 < score.mScore && score.mScore < 60;
    }

    static /* synthetic */ boolean lambda$getNetQoeScoreLevel$2(VivoNetEvolveConstants.VneNetQoeScore score) {
        return -1 < score.mScore && score.mScore < 60;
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

    /* JADX INFO: Access modifiers changed from: private */
    public static void logd(String s) {
        VSlog.d(TAG, s);
    }
}
