package com.android.server.net.watchlist.vivonetevolve.netsched;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import com.android.internal.net.CmdResultParcel;
import com.android.server.net.watchlist.vivonetevolve.common.VivoNetCmder;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator;
import java.util.HashMap;

/* loaded from: classes.dex */
public class NetSchedQdiscTracker extends Handler {
    public static final int EVENT_INIT_INTERNAL = 1;
    public static final String TAG = "VNE-NetSchedQdiscTracker";
    private static volatile NetSchedQdiscTracker sInstance;
    private final ConnectivityManager mConnectivityMgr;
    private final Context mContext;
    public ConnectivityManager.NetworkCallback mInternalNetworkCallback;
    private final NetSchedConfigurator mNetSchedConfigurator;
    private final HashMap<Integer, SchedNetworkInfo> mNetworkInfos;
    private boolean mQdFeatureEnabled;
    private final VivoNetCmder mVivoNetCmder;

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        super.handleMessage(msg);
        logd("handleMessage msg:" + msg.what);
        int i = msg.what;
        loge("unsupported message:" + msg);
    }

    public static NetSchedQdiscTracker create(Context context, Looper looper) {
        synchronized (NetSchedQdiscTracker.class) {
            if (sInstance == null) {
                sInstance = new NetSchedQdiscTracker(context, looper);
            } else {
                loge("NetSchedQdiscTracker already created!");
            }
        }
        return sInstance;
    }

    public static NetSchedQdiscTracker getInstance() {
        if (sInstance == null) {
            synchronized (NetSchedQdiscTracker.class) {
                if (sInstance == null) {
                    loge("NetSchedQdiscTracker was not yet created.");
                }
            }
        }
        return sInstance;
    }

    private NetSchedQdiscTracker(Context context, Looper looper) {
        super(looper);
        this.mNetworkInfos = new HashMap<>();
        this.mQdFeatureEnabled = false;
        this.mInternalNetworkCallback = new ConnectivityManager.NetworkCallback() { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedQdiscTracker.1
            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onAvailable(Network network) {
                super.onAvailable(network);
                NetSchedQdiscTracker.logd("onAvailable network:" + network);
                int netId = network.getNetId();
                if (!NetSchedQdiscTracker.this.mNetworkInfos.containsKey(Integer.valueOf(netId))) {
                    NetSchedQdiscTracker.this.mNetworkInfos.put(Integer.valueOf(netId), NetSchedQdiscTracker.this.new SchedNetworkInfo(netId));
                } else {
                    NetSchedQdiscTracker.loge("onAvailable repeated calls:" + NetSchedQdiscTracker.this.mNetworkInfos.get(Integer.valueOf(netId)));
                }
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
                super.onCapabilitiesChanged(network, networkCapabilities);
                int netId = network.getNetId();
                SchedNetworkInfo networkInfo = (SchedNetworkInfo) NetSchedQdiscTracker.this.mNetworkInfos.get(Integer.valueOf(netId));
                NetSchedQdiscTracker.logd("onCapabilitiesChanged network:" + network + ", networkCapabilities:" + networkCapabilities + ", networkInfo:" + networkInfo);
                if (networkInfo == null) {
                    return;
                }
                networkInfo.setCapabilities(networkCapabilities);
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLinkPropertiesChanged(Network network, LinkProperties linkProperties) {
                super.onLinkPropertiesChanged(network, linkProperties);
                int netId = network.getNetId();
                SchedNetworkInfo networkInfo = (SchedNetworkInfo) NetSchedQdiscTracker.this.mNetworkInfos.get(Integer.valueOf(netId));
                NetSchedQdiscTracker.logd("onLinkPropertiesChanged network:" + network + ", linkProperties:" + linkProperties + ", networkInfo:" + networkInfo);
                if (networkInfo == null) {
                    return;
                }
                networkInfo.setLinkProperties(linkProperties);
                NetSchedQdiscTracker.this.updateNetworkQdState(networkInfo);
                NetSchedQdiscTracker.this.updateQdiscConfig(networkInfo, "NewNetConn");
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLost(Network network) {
                super.onLost(network);
                int netId = network.getNetId();
                SchedNetworkInfo networkInfo = (SchedNetworkInfo) NetSchedQdiscTracker.this.mNetworkInfos.remove(Integer.valueOf(netId));
                NetSchedQdiscTracker.logd("onLost network:" + network + ", networkInfo:" + networkInfo);
                if (networkInfo != null && networkInfo.isQdEnabled()) {
                    NetSchedQdiscTracker.this.disableQdisc(networkInfo, "NetLost");
                }
            }
        };
        logd("NetSchedQdiscTracker construct");
        this.mContext = context;
        this.mVivoNetCmder = VivoNetCmder.getInstance();
        this.mConnectivityMgr = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        this.mNetSchedConfigurator = NetSchedConfigurator.getInstance();
        initInternal();
    }

    private void initInternal() {
        NetSchedSceneManager.create(this.mContext, getLooper(), this);
        NetworkRequest.Builder builder = new NetworkRequest.Builder().addCapability(12).addCapability(15);
        if (NetSchedConfigurator.isMtkPlatform()) {
            builder.addTransportType(0);
            builder.addTransportType(1);
        } else {
            builder.addTransportType(0);
        }
        this.mConnectivityMgr.registerNetworkCallback(builder.build(), this.mInternalNetworkCallback, this);
        this.mNetSchedConfigurator.registerNetSchedConfigCallback(new NetSchedConfigurator.NetSchedConfigCallback() { // from class: com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedQdiscTracker.2
            @Override // com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedConfigurator.NetSchedConfigCallback
            public void onNetSchedEnabledChanged(boolean enabled) {
                NetSchedQdiscTracker.logd("onNetSchedEnabledChanged, enabled:" + enabled);
                NetSchedQdiscTracker.this.mQdFeatureEnabled = enabled;
                NetSchedQdiscTracker.this.updateQdiscConfig("QdFeatureEnabledChanged");
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateQdiscConfig(String reason) {
        for (SchedNetworkInfo networkInfo : this.mNetworkInfos.values()) {
            updateQdiscConfig(networkInfo, reason);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateQdiscConfig(SchedNetworkInfo networkInfo, String reason) {
        logd("updateQdiscConfig reason:" + reason + ", mQdFeatureEnabled:" + this.mQdFeatureEnabled + ", networkInfo:" + networkInfo);
        if (this.mQdFeatureEnabled && !networkInfo.isQdEnabled()) {
            enableQdisc(networkInfo, reason);
        } else if (!this.mQdFeatureEnabled && networkInfo.isQdEnabled()) {
            disableQdisc(networkInfo, reason);
        }
    }

    private boolean enableQdisc(SchedNetworkInfo networkInfo, String reason) {
        if (!this.mNetSchedConfigurator.isNetSchedEnabled()) {
            logw("enableQdisc not allow for NetShced is disabled!");
            return false;
        }
        if (networkInfo == null) {
            loge("enableQdisc failed, networkInfo is null");
            return false;
        }
        if (networkInfo.isQdEnabled()) {
            logw("enableQdisc failed, is already start net sched, netInfo:" + networkInfo);
            return false;
        }
        String ifName = networkInfo.getIfName();
        if (TextUtils.isEmpty(ifName)) {
            logw(String.format("enableQdisc, ifName %s is empty!", ifName));
            return false;
        }
        showQd(ifName);
        boolean success = addRootUprio(ifName);
        showQd(ifName);
        if (success) {
            networkInfo.setQdEnabled(true);
        }
        logd("enableQdisc, success:" + success + ", reason:" + reason + ", networkInfo:" + networkInfo);
        return success;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void disableQdisc(SchedNetworkInfo networkInfo, String reason) {
        if (networkInfo == null) {
            logw("disableQdisc, networkInfo is null!");
            return;
        }
        if (!networkInfo.isQdEnabled()) {
            logw("disableQdisc, is already stop net sched!");
            return;
        }
        String ifName = networkInfo.getIfName();
        if (TextUtils.isEmpty(ifName)) {
            logw(String.format("disableQdisc, ifName %s is empty!", ifName));
            return;
        }
        logd("disableQdisc, reason:" + reason + ", networkInfo:" + networkInfo);
        showQd(ifName);
        showCl(ifName);
        delRootQdisc(ifName);
        networkInfo.setQdEnabled(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNetworkQdState(SchedNetworkInfo networkInfo) {
        CmdResultParcel cmdResultParcel;
        if (networkInfo == null || networkInfo.isQdEnabled() || (cmdResultParcel = showQd(networkInfo.getIfName())) == null) {
            return;
        }
        String qdiscDetailStr = cmdResultParcel.stdoutStr;
        if (TextUtils.isEmpty(qdiscDetailStr)) {
            return;
        }
        String qdiscDetailStr2 = qdiscDetailStr.trim();
        String[] strArr = NetSchedConstants.SUPPORT_QDISC;
        int length = strArr.length;
        int i = 0;
        while (true) {
            if (i >= length) {
                break;
            }
            String supportQdStr = strArr[i];
            if (!qdiscDetailStr2.contains(supportQdStr)) {
                i++;
            } else {
                networkInfo.setQdEnabled(true);
                break;
            }
        }
        if (networkInfo.isQdEnabled()) {
            logw("updateNetworkQdState from SystemServer crash? networkInfo:" + networkInfo);
        }
    }

    private class SchedNetworkInfo {
        private NetworkCapabilities mCapabilities;
        private LinkProperties mLinkProperties;
        public final int mNetId;
        public boolean mQdEnabled;

        public SchedNetworkInfo(int netId) {
            this.mNetId = netId;
        }

        public int getNetId() {
            return this.mNetId;
        }

        public String getIfName() {
            String ifName = this.mLinkProperties != null ? this.mLinkProperties.getInterfaceName() : "";
            return ifName != null ? ifName : "";
        }

        public boolean isQdEnabled() {
            return this.mQdEnabled;
        }

        public void setQdEnabled(boolean qdEnabled) {
            this.mQdEnabled = qdEnabled;
        }

        public NetworkCapabilities getCapabilities() {
            return this.mCapabilities;
        }

        public void setCapabilities(NetworkCapabilities capabilities) {
            this.mCapabilities = capabilities;
        }

        public LinkProperties getLinkProperties() {
            return this.mLinkProperties;
        }

        public void setLinkProperties(LinkProperties linkProperties) {
            this.mLinkProperties = linkProperties;
        }

        public boolean isCellular() {
            if (this.mCapabilities != null) {
                return this.mCapabilities.hasTransport(0);
            }
            return false;
        }

        public boolean isWifi() {
            if (this.mCapabilities != null) {
                return this.mCapabilities.hasTransport(1);
            }
            return false;
        }

        public String toString() {
            return "SchedNetworkInfo{netId=" + this.mNetId + ", mQdEnabled=" + this.mQdEnabled + ", mCapabilities=" + this.mCapabilities + ", mLinkProperties=" + this.mLinkProperties + '}';
        }
    }

    private boolean delRootQdisc(String ifName) {
        logd("delRootQdisc, ifName:" + ifName);
        return runTcCmdWithSimpleResult(String.format("qd del dev %s root", ifName));
    }

    private boolean addRootUprio(String ifName) {
        logd("addRootUprio, ifName:" + ifName);
        return runTcCmdWithSimpleResult(String.format("qd add dev %s root handle 1: uprio bands 5 priomap 3 4 4 4 3 4 2 2 3 3 3 3 3 3 3 3", ifName));
    }

    private boolean addRootUfifo(String ifName) {
        logd("addRootUfifo, ifName:" + ifName);
        return runTcCmdWithSimpleResult(String.format("qd add dev %s root handle 1: ufifo", ifName));
    }

    private CmdResultParcel showQd() {
        return runTcCmdWithResult("-s qd sh");
    }

    private CmdResultParcel showQd(String ifName) {
        return runTcCmdWithResult(String.format("-s qd sh dev %s", ifName));
    }

    private CmdResultParcel showCl(String ifName) {
        return runTcCmdWithResult(String.format("-s cl sh dev %s", ifName));
    }

    private boolean runTcCmdWithSimpleResult(String cmd) {
        return this.mVivoNetCmder.runCmdWithSimpleResult("/system/bin/tc " + cmd);
    }

    private CmdResultParcel runTcCmdWithResult(String cmd) {
        return this.mVivoNetCmder.runCmdWithResult("/system/bin/tc " + cmd);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void logd(String s) {
        NetSchedLog.d(TAG, s);
    }

    private static void logi(String s) {
        NetSchedLog.i(TAG, s);
    }

    private static void logw(String s) {
        NetSchedLog.w(TAG, s);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void loge(String s) {
        NetSchedLog.e(TAG, s);
    }
}
