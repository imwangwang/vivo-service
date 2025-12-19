package com.android.server.net.watchlist.vivonetevolve.netlimit;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Network;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.server.location.vcode.TaskRGC;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgDispatcher;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetLimitServer extends Handler implements VivoNetEvolveConstants, VivoNetEvolveMsgHandler {
    private static final int EVENT_HANDLE_CONCERN_VNE_MSG = 1;
    private static final int EVENT_MODULE_CANCEL_NET_LIMIT = 4;
    private static final int EVENT_MODULE_CLEAR_ALL_NET_LIMIT = 5;
    private static final int EVENT_MODULE_REQUEST_NET_LIMIT = 3;
    private static final int EVENT_SEND_ACTION_TO_KERNEL = 8;
    private static final int EVENT_UID_PROCESS_DEAD = 6;
    private static final int EVENT_UPDATE_REQUEST_ACTION_PARAM = 7;
    private static final int EVENT_UPDATE_VNE_ACTION = 2;
    private static final int KERNEL_CONF_KEEPALIVE_INTERVAL_MS = 300000;
    private static final int MAX_SLEEP_INTERVAL = 5;
    private static final int MAX_SLEEP_PERIOD = 200;
    private static final int MIN_SLEEP_INTERVAL = 1;
    private static final int MIN_SLEEP_PERIOD = 50;
    private static final String TAG = "VNE-VNLS";
    private Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> mAllUidNetspeed;
    private Set<Integer> mConcernMsgs;
    private VivoNetEvolveConstants.AnalyserConfigListener mConfListener;
    private Context mContext;
    private Map<Integer, NetLimitRequest> mEffectiveRequest;
    private Map<Integer, NetLimitAction> mFinalAction;
    private boolean mKernelSupport;
    private Set<Integer> mLimitTargetNet;
    private VivoNetEvolveConfig.NetLimitConfig mNetLimitConf;
    private Map<Integer, NetLimitAction> mNetQosAction;
    private VivoNetEvolveConstants.NetTrafficListener mNetTrafficListener;
    private VivoNetEvolveConstants.NetvalidListener mNetvalidListener;
    private Map<Integer, NetLimitRequest> mPemNetLimitRequest;
    private Map<Integer, NetLimitAction> mRequestAction;
    private int mSystemDefaultNetId;
    private VivoNetEvolveConstants.UidStateListener mUidStateListener;
    private VivoNetEvolve mVivoNetEvolve;
    private VivoNetEvolveMsgDispatcher mVneMsgDispatcher;
    private int mVpnNetId;

    private static class NetLimitRequest {
        int priority;
        int targetNetSpeed;
        int uid;

        public NetLimitRequest(int uid, int priority, int targetNetSpeed) {
            this.uid = uid;
            this.priority = priority;
            this.targetNetSpeed = targetNetSpeed;
        }
    }

    public String[] getNetQosStatus() {
        Collection<NetLimitAction> actionCollection;
        try {
            PackageManager pm = this.mContext.getPackageManager();
            List<String> actions = new ArrayList<>();
            synchronized (this.mFinalAction) {
                actionCollection = new ArrayList<>(this.mFinalAction.values());
            }
            for (NetLimitAction action : actionCollection) {
                StringBuilder sb = new StringBuilder();
                sb.append(pm.getPackagesForUid(action.getUid())[0]);
                sb.append(',').append(action.getPriority());
                sb.append(',').append(action.getUid());
                sb.append(',').append(action.getActionScope());
                sb.append(',').append(action.getActionType());
                sb.append(',').append(action.getInterval());
                sb.append(',').append(action.getPeriod());
                sb.append(',').append(action.getConcernPid());
                actions.add(sb.toString());
            }
            return (String[]) actions.toArray(new String[0]);
        } catch (Exception e) {
            logd("getNetQosStatus failed: " + e.getMessage());
            return new String[0];
        }
    }

    public VivoNetLimitServer(Context context, Looper looper, VivoNetEvolve vivoNetEvolve, VivoNetEvolveMsgDispatcher vneMsgDispather) {
        super(looper);
        this.mConcernMsgs = (Set) Stream.of(0).collect(Collectors.toSet());
        this.mKernelSupport = false;
        this.mSystemDefaultNetId = -1;
        this.mVpnNetId = -1;
        this.mLimitTargetNet = new HashSet();
        this.mAllUidNetspeed = new HashMap();
        this.mPemNetLimitRequest = new HashMap();
        this.mEffectiveRequest = new HashMap();
        this.mRequestAction = new HashMap();
        this.mNetQosAction = new HashMap();
        this.mFinalAction = new HashMap();
        this.mConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netlimit.VivoNetLimitServer.1
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onNetLimitConfigChanged(VivoNetEvolveConfig.NetLimitConfig newNetLimitConfig) {
                VivoNetLimitServer.this.mNetLimitConf = newNetLimitConfig;
                VivoNetLimitServer.this.sendUniqueMessage(VivoNetLimitServer.this.obtainMessage(8), 0L);
            }
        };
        this.mNetvalidListener = new VivoNetEvolveConstants.NetvalidListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netlimit.VivoNetLimitServer.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkAvailable(Network network) {
                if (VivoNetLimitServer.this.mSystemDefaultNetId != network.getNetId()) {
                    VivoNetLimitServer.this.mSystemDefaultNetId = network.getNetId();
                    VivoNetLimitServer.logd("system default network change to " + VivoNetLimitServer.this.mSystemDefaultNetId);
                    VivoNetLimitServer.this.sendUniqueMessage(VivoNetLimitServer.this.obtainMessage(8), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onSystemDefaultNetworkLost(Network network) {
                if (VivoNetLimitServer.this.mSystemDefaultNetId == network.getNetId()) {
                    VivoNetLimitServer.this.mSystemDefaultNetId = -1;
                    VivoNetLimitServer.logd("system default network change to " + VivoNetLimitServer.this.mSystemDefaultNetId);
                    VivoNetLimitServer.this.sendUniqueMessage(VivoNetLimitServer.this.obtainMessage(8), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkAvailable(Network network) {
                if (VivoNetLimitServer.this.mVpnNetId != network.getNetId()) {
                    VivoNetLimitServer.this.mVpnNetId = network.getNetId();
                    VivoNetLimitServer.logd("vpn network change to " + VivoNetLimitServer.this.mVpnNetId);
                    VivoNetLimitServer.this.sendUniqueMessage(VivoNetLimitServer.this.obtainMessage(8), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onVpnNetworkLost(Network network) {
                if (VivoNetLimitServer.this.mVpnNetId == network.getNetId()) {
                    VivoNetLimitServer.this.mVpnNetId = -1;
                    VivoNetLimitServer.logd("vpn network change to " + VivoNetLimitServer.this.mVpnNetId);
                    VivoNetLimitServer.this.sendUniqueMessage(VivoNetLimitServer.this.obtainMessage(8), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onInetNetworkAvailable(Network network) {
                if (!VivoNetLimitServer.this.mLimitTargetNet.contains(Integer.valueOf(network.getNetId()))) {
                    VivoNetLimitServer.this.mLimitTargetNet.add(Integer.valueOf(network.getNetId()));
                    VivoNetLimitServer.this.sendUniqueMessage(VivoNetLimitServer.this.obtainMessage(8), 0L);
                }
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onInetNetworkLost(Network network) {
                if (VivoNetLimitServer.this.mLimitTargetNet.contains(Integer.valueOf(network.getNetId()))) {
                    VivoNetLimitServer.this.mLimitTargetNet.remove(Integer.valueOf(network.getNetId()));
                    VivoNetLimitServer.this.sendUniqueMessage(VivoNetLimitServer.this.obtainMessage(8), 0L);
                }
            }
        };
        this.mNetTrafficListener = new VivoNetEvolveConstants.NetTrafficListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netlimit.VivoNetLimitServer.3
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetTrafficListener
            public void onAllUidNetspeedUpdated(Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> newAllUidNetspeed) {
                VivoNetLimitServer.this.mAllUidNetspeed.clear();
                VivoNetLimitServer.this.mAllUidNetspeed.putAll(newAllUidNetspeed);
                VivoNetLimitServer.this.sendUniqueMessage(VivoNetLimitServer.this.obtainMessage(7), 0L);
            }
        };
        this.mUidStateListener = new VivoNetEvolveConstants.UidStateListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netlimit.VivoNetLimitServer.4
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.UidStateListener
            public void onUidProcessDead(int processDeadUid) {
                VivoNetLimitServer.this.sendMessage(VivoNetLimitServer.this.obtainMessage(6, processDeadUid, 0));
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
            case 1:
                onHandleVivoNetEvolveMsg((VivoNetEvolveMsg) msg.obj);
                break;
            case 2:
                onUpdateVNEAction(msg.arg1, (Map) msg.obj);
                break;
            case 3:
                onRequestNetLimit(msg.arg1, (Map) msg.obj);
                break;
            case 4:
                onCancelNetLimit(msg.arg1, (List) msg.obj);
                break;
            case 5:
                onClearAllNetLimit(msg.arg1);
                break;
            case 6:
                onUidProcessDead(msg.arg1);
                break;
            case 7:
                onUpdateRequestActionParam();
                break;
            case 8:
                sendFinalActionToKernel();
                break;
        }
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler
    public void handleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        if (this.mConcernMsgs.contains(Integer.valueOf(msg.getMsgId()))) {
            sendMessage(obtainMessage(1, msg));
        } else {
            logd("received unconcerned vne msg = " + msg.getMsgId());
        }
    }

    public void updateVNEAction(int modulePriority, Map<Integer, NetLimitAction> moduleAction) {
        sendMessage(obtainMessage(2, modulePriority, 0, moduleAction));
    }

    public void requestNetLimit(int callerPriority, Map<Integer, Integer> requestedUids) {
        sendMessage(obtainMessage(3, 2, 0, requestedUids));
    }

    public void cancelNetLimit(int callerPriority, List<Integer> canceledUids) {
        sendMessage(obtainMessage(4, 2, 0, canceledUids));
    }

    public void clearAllNetLimit(int callerPriority) {
        sendMessage(obtainMessage(5, 2, 0));
    }

    public boolean isUidInNetLimit(int uid) {
        if (!VivoNetEvolve.isCalledFromVNE("isUidInNetLimit")) {
            return false;
        }
        if (this.mFinalAction.containsKey(Integer.valueOf(uid))) {
            NetLimitAction uidAction = this.mFinalAction.get(Integer.valueOf(uid));
            int uidActionType = uidAction.getActionType();
            if (uidActionType == 0 || 1 == uidActionType || 4 == uidActionType || 5 == uidActionType) {
                return false;
            }
            return 2 == uidActionType || 3 == uidActionType;
        }
        return this.mFinalAction.values().stream().anyMatch(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netlimit.VivoNetLimitServer$$ExternalSyntheticLambda1
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoNetLimitServer.lambda$isUidInNetLimit$0((NetLimitAction) obj);
            }
        });
    }

    static /* synthetic */ boolean lambda$isUidInNetLimit$0(NetLimitAction netLimitAction) {
        return 4 == netLimitAction.getActionType() || 5 == netLimitAction.getActionType();
    }

    private void onHandleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        switch (msg.getMsgId()) {
            case 0:
                this.mKernelSupport = true;
                this.mVivoNetEvolve.registerAnalyserConfigListener(this.mConfListener);
                this.mVivoNetEvolve.registerNetvalidListener(this.mNetvalidListener);
                sendUniqueMessage(obtainMessage(8), 0L);
                break;
        }
    }

    private void onUpdateVNEAction(int modulePriority, Map<Integer, NetLimitAction> newModuleAction) {
        if (!this.mKernelSupport || this.mNetLimitConf == null || !this.mNetLimitConf.mFeatureEnabled) {
            return;
        }
        Map<Integer, NetLimitAction> oldModuleAction = null;
        if (modulePriority == 0) {
            oldModuleAction = this.mNetQosAction;
        }
        if (oldModuleAction == null) {
            return;
        }
        boolean actionChanged = isNetLimitActionListChanged(oldModuleAction, newModuleAction);
        if (actionChanged) {
            oldModuleAction.clear();
            if (newModuleAction != null) {
                oldModuleAction.putAll(newModuleAction);
            }
            updateFinalActionList();
        }
    }

    private void onRequestNetLimit(int callerPriority, Map<Integer, Integer> requestedUids) {
        if (!this.mKernelSupport || this.mNetLimitConf == null || !this.mNetLimitConf.mFeatureEnabled) {
            return;
        }
        Map<Integer, NetLimitRequest> oldModuleRequest = null;
        if (2 == callerPriority) {
            oldModuleRequest = this.mPemNetLimitRequest;
        }
        if (oldModuleRequest != null && requestedUids != null) {
            logd("request netlimit: module = " + callerPriority + " requestedUids = " + requestedUids);
            for (Integer uid : requestedUids.keySet()) {
                oldModuleRequest.put(uid, new NetLimitRequest(uid.intValue(), callerPriority, requestedUids.get(uid).intValue()));
            }
            boolean needUpdateRequestAction = updateEffectiveRequest();
            if (needUpdateRequestAction) {
                updateRequestAction();
            }
        }
    }

    private void onCancelNetLimit(int callerPriority, List<Integer> canceledUids) {
        if (!this.mKernelSupport || this.mNetLimitConf == null || !this.mNetLimitConf.mFeatureEnabled) {
            return;
        }
        Map<Integer, NetLimitRequest> oldModuleRequest = null;
        if (2 == callerPriority) {
            oldModuleRequest = this.mPemNetLimitRequest;
        }
        if (oldModuleRequest != null && canceledUids != null) {
            logd("cancel netlimit: module = " + callerPriority + " canceledUids = " + canceledUids);
            for (Integer uid : canceledUids) {
                oldModuleRequest.remove(uid);
            }
            boolean needUpdateRequestAction = updateEffectiveRequest();
            if (needUpdateRequestAction) {
                updateRequestAction();
            }
        }
    }

    private void onClearAllNetLimit(int callerPriority) {
        if (!this.mKernelSupport || this.mNetLimitConf == null || !this.mNetLimitConf.mFeatureEnabled) {
            return;
        }
        Map<Integer, NetLimitRequest> oldModuleRequest = null;
        if (2 == callerPriority) {
            oldModuleRequest = this.mPemNetLimitRequest;
        }
        if (oldModuleRequest == null) {
            return;
        }
        logd("clear netlimit: module = " + callerPriority);
        oldModuleRequest.clear();
        boolean needUpdateRequestAction = updateEffectiveRequest();
        if (needUpdateRequestAction) {
            updateRequestAction();
        }
    }

    private void onUidProcessDead(int processDeadUid) {
        if (!this.mKernelSupport || this.mNetLimitConf == null || !this.mNetLimitConf.mFeatureEnabled) {
            return;
        }
        logd("uid process dead: " + processDeadUid);
        if (this.mPemNetLimitRequest.containsKey(Integer.valueOf(processDeadUid))) {
            this.mPemNetLimitRequest.remove(Integer.valueOf(processDeadUid));
        }
        boolean needUpdateRequestAction = updateEffectiveRequest();
        if (needUpdateRequestAction) {
            updateRequestAction();
        }
    }

    private boolean updateEffectiveRequest() {
        Map<Integer, NetLimitRequest> newEffectiveRequests = new HashMap<>();
        newEffectiveRequests.putAll(this.mPemNetLimitRequest);
        if (this.mEffectiveRequest.isEmpty() && !newEffectiveRequests.isEmpty()) {
            this.mVivoNetEvolve.registerNetTrafficListener(this.mNetTrafficListener);
            this.mVivoNetEvolve.registerUidStateListener(this.mUidStateListener);
        } else if (!this.mEffectiveRequest.isEmpty() && newEffectiveRequests.isEmpty()) {
            this.mVivoNetEvolve.unregisterNetTrafficListener(this.mNetTrafficListener);
            this.mVivoNetEvolve.unregisterUidStateListener(this.mUidStateListener);
        }
        boolean needUpdateRequestAction = isNetLimitRequestListChanged(this.mEffectiveRequest, newEffectiveRequests);
        this.mEffectiveRequest.clear();
        this.mEffectiveRequest.putAll(newEffectiveRequests);
        return needUpdateRequestAction;
    }

    private void updateRequestAction() {
        NetLimitAction newAction;
        boolean needUpdateFinalAction = false;
        Iterator<Map.Entry<Integer, NetLimitAction>> it = this.mRequestAction.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, NetLimitAction> requestUidAction = it.next();
            if (!this.mEffectiveRequest.containsKey(requestUidAction.getKey())) {
                it.remove();
                needUpdateFinalAction = true;
            }
        }
        for (Integer uid : this.mEffectiveRequest.keySet()) {
            if (!this.mRequestAction.containsKey(uid) && this.mAllUidNetspeed.containsKey(uid) && this.mAllUidNetspeed.get(uid).size() > 0) {
                LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidNetspeed = this.mAllUidNetspeed.get(uid);
                double uidAveNetspeed = uidNetspeed.stream().mapToDouble(new ToDoubleFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netlimit.VivoNetLimitServer$$ExternalSyntheticLambda3
                    @Override // java.util.function.ToDoubleFunction
                    public final double applyAsDouble(Object obj) {
                        return ((VivoNetEvolveConstants.VneNetspeedRecord) obj).netspeed;
                    }
                }).sum() / uidNetspeed.size();
                NetLimitRequest uidRequest = this.mEffectiveRequest.get(uid);
                if (uidAveNetspeed > uidRequest.targetNetSpeed && (newAction = getNewNetLimitAction(uid.intValue(), uidRequest.priority)) != null) {
                    this.mRequestAction.put(uid, newAction);
                    needUpdateFinalAction = true;
                }
            }
        }
        if (needUpdateFinalAction) {
            updateFinalActionList();
        }
    }

    private void onUpdateRequestActionParam() {
        NetLimitAction newAction;
        Map<Integer, NetLimitAction> newRequestAction = new HashMap<>();
        for (Integer uid : this.mRequestAction.keySet()) {
            NetLimitAction oldAction = this.mRequestAction.get(uid);
            NetLimitAction newAction2 = adjustParamForNetLimitAction(oldAction);
            if (newAction2 != null) {
                newRequestAction.put(uid, newAction2);
            }
        }
        for (Integer uid2 : this.mEffectiveRequest.keySet()) {
            if (!newRequestAction.containsKey(uid2) && this.mAllUidNetspeed.containsKey(uid2) && this.mAllUidNetspeed.get(uid2).size() > 0) {
                LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidNetspeed = this.mAllUidNetspeed.get(uid2);
                double uidAveNetspeed = uidNetspeed.stream().mapToDouble(new ToDoubleFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netlimit.VivoNetLimitServer$$ExternalSyntheticLambda0
                    @Override // java.util.function.ToDoubleFunction
                    public final double applyAsDouble(Object obj) {
                        return ((VivoNetEvolveConstants.VneNetspeedRecord) obj).netspeed;
                    }
                }).sum() / uidNetspeed.size();
                NetLimitRequest uidRequest = this.mEffectiveRequest.get(uid2);
                if (uidAveNetspeed > uidRequest.targetNetSpeed && (newAction = getNewNetLimitAction(uid2.intValue(), uidRequest.priority)) != null) {
                    newRequestAction.put(uid2, newAction);
                }
            }
        }
        boolean needUpdate = isNetLimitActionListChanged(this.mRequestAction, newRequestAction);
        if (needUpdate) {
            this.mRequestAction.clear();
            this.mRequestAction.putAll(newRequestAction);
            updateFinalActionList();
        }
    }

    private void updateFinalActionList() {
        Map<Integer, NetLimitAction> newFinalAction = new HashMap<>();
        newFinalAction.putAll(this.mNetQosAction);
        newFinalAction.putAll(this.mRequestAction);
        boolean actionChanged = isNetLimitActionListChanged(this.mFinalAction, newFinalAction);
        if (actionChanged) {
            synchronized (this.mFinalAction) {
                this.mFinalAction.clear();
                this.mFinalAction.putAll(newFinalAction);
            }
            sendUniqueMessage(obtainMessage(8), 0L);
        }
    }

    private void sendFinalActionToKernel() {
        if (!this.mKernelSupport) {
            return;
        }
        NetLimitConfUpdateMsg netLimitConfUpdateMsg = (NetLimitConfUpdateMsg) VivoNetEvolveMsgFactory.buildEmptyMsg(2);
        if (this.mNetLimitConf == null || !this.mNetLimitConf.mFeatureEnabled || this.mSystemDefaultNetId <= 0 || this.mLimitTargetNet.isEmpty() || this.mFinalAction.isEmpty()) {
            netLimitConfUpdateMsg.setNetLimitEnabled(false);
        } else {
            netLimitConfUpdateMsg.setNetLimitEnabled(true);
            netLimitConfUpdateMsg.setSystemDefaultNetId(this.mSystemDefaultNetId);
            netLimitConfUpdateMsg.setVpnNetId(this.mVpnNetId);
            netLimitConfUpdateMsg.setNetLimitNetwork(this.mLimitTargetNet);
            netLimitConfUpdateMsg.setNetLimitAction(this.mFinalAction);
            sendUniqueMessage(obtainMessage(8), TaskRGC.FLESH_TIME_THREDSHOLD);
        }
        logd("sendNetlimitActionToKernel = " + netLimitConfUpdateMsg);
        this.mVneMsgDispatcher.dispatchVneMsg(netLimitConfUpdateMsg);
    }

    private NetLimitAction getNewNetLimitAction(int uid, int priority) {
        NetLimitAction uidAction = new NetLimitAction();
        uidAction.setPriority(priority);
        uidAction.setUid(uid);
        uidAction.setActionScope(0);
        uidAction.setActionType(3);
        uidAction.setInterval(1);
        uidAction.setPeriod(50);
        return uidAction;
    }

    private NetLimitAction adjustParamForNetLimitAction(NetLimitAction oldAction) {
        if (!this.mEffectiveRequest.containsKey(Integer.valueOf(oldAction.getUid())) || !this.mAllUidNetspeed.containsKey(Integer.valueOf(oldAction.getUid())) || this.mAllUidNetspeed.get(Integer.valueOf(oldAction.getUid())).size() <= 0) {
            return null;
        }
        NetLimitAction newAction = new NetLimitAction();
        newAction.setPriority(oldAction.getPriority());
        newAction.setUid(oldAction.getUid());
        newAction.setActionScope(0);
        newAction.setActionType(3);
        LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidNetspeed = this.mAllUidNetspeed.get(Integer.valueOf(oldAction.getUid()));
        double uidLastNetspeed = uidNetspeed.getLast().netspeed;
        double uidAveNetspeed = uidNetspeed.stream().mapToDouble(new ToDoubleFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netlimit.VivoNetLimitServer$$ExternalSyntheticLambda2
            @Override // java.util.function.ToDoubleFunction
            public final double applyAsDouble(Object obj) {
                return ((VivoNetEvolveConstants.VneNetspeedRecord) obj).netspeed;
            }
        }).sum() / uidNetspeed.size();
        NetLimitRequest effectRequest = this.mEffectiveRequest.get(Integer.valueOf(oldAction.getUid()));
        logd("uid = " + oldAction.getUid() + " uidLastNetspeed = " + ((int) uidLastNetspeed) + " uidAveNetspeed = " + ((int) uidAveNetspeed) + " target NetSpeed = " + effectRequest.targetNetSpeed);
        int oldInterval = oldAction.getInterval();
        int oldPeriod = oldAction.getPeriod();
        if (uidAveNetspeed > effectRequest.targetNetSpeed && uidLastNetspeed > effectRequest.targetNetSpeed * 1.2d) {
            int newInterval = oldInterval;
            int newPeriod = oldPeriod + 20;
            if (newPeriod > 200) {
                if (newInterval <= 1) {
                    newInterval = 1;
                    newPeriod = 200;
                } else {
                    newInterval--;
                    double oldExpect = oldPeriod / oldInterval;
                    newPeriod = Math.max(Math.min(((((int) (newInterval * oldExpect)) / 10) + 1) * 10, 200), 50);
                }
            }
            newAction.setInterval(newInterval);
            newAction.setPeriod(newPeriod);
        } else if (uidAveNetspeed < effectRequest.targetNetSpeed * 0.8d || uidLastNetspeed < effectRequest.targetNetSpeed * 0.6d) {
            int newInterval2 = oldInterval;
            int newPeriod2 = oldPeriod - 10;
            if (newPeriod2 < 50) {
                if (newInterval2 >= 5) {
                    return null;
                }
                newInterval2++;
                double oldExpect2 = oldPeriod / oldInterval;
                newPeriod2 = Math.max(Math.min(((((int) (newInterval2 * oldExpect2)) / 10) - 1) * 10, 200), 50);
            }
            newAction.setInterval(newInterval2);
            newAction.setPeriod(newPeriod2);
        } else {
            newAction.setInterval(oldInterval);
            newAction.setPeriod(oldPeriod);
        }
        return newAction;
    }

    private boolean isNetLimitRequestListChanged(Map<Integer, NetLimitRequest> oldRequest, Map<Integer, NetLimitRequest> newRequest) {
        if (oldRequest != null && newRequest != null && oldRequest.size() == newRequest.size() && oldRequest.keySet().containsAll(newRequest.keySet())) {
            return false;
        }
        return true;
    }

    private boolean isNetLimitActionListChanged(Map<Integer, NetLimitAction> oldModuleAction, Map<Integer, NetLimitAction> newModuleAction) {
        if (oldModuleAction == null || newModuleAction == null || oldModuleAction.size() != newModuleAction.size() || !oldModuleAction.keySet().containsAll(newModuleAction.keySet())) {
            return true;
        }
        for (Integer uid : oldModuleAction.keySet()) {
            NetLimitAction oldAction = oldModuleAction.get(uid);
            NetLimitAction newAction = newModuleAction.get(uid);
            if (!oldAction.equals(newAction)) {
                return true;
            }
        }
        return false;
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

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("VNE-VNLS dump info begin:");
        pw.println("PemNetLimitRequest:");
        for (NetLimitRequest request : this.mPemNetLimitRequest.values()) {
            pw.println("    requestModule:" + request.priority + " uid:" + request.uid + " speed:" + request.targetNetSpeed);
        }
        pw.println("EffectiveRequest:");
        for (NetLimitRequest request2 : this.mEffectiveRequest.values()) {
            pw.println("    requestModule:" + request2.priority + " uid:" + request2.uid + " speed:" + request2.targetNetSpeed);
        }
        pw.println("VNE-VNLS dump info end");
    }
}
