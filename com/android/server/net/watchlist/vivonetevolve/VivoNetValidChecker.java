package com.android.server.net.watchlist.vivonetevolve;

import android.content.Context;
import android.net.ConnectivityDiagnosticsManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.PersistableBundle;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.Executor;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetValidChecker extends Handler implements VivoNetEvolveConstants {
    private static final int EVENT_NETWORK_STATE_CHANGED = 2;
    private static final int EVENT_NOTIFY_NETVALID_STATE = 0;
    private static final int EVENT_START_NETTYPE_CHECK = 3;
    private static final int EVENT_START_NETVALID_CHECK = 1;
    private static final int NETWORK_AVAILABLE = 0;
    private static final int NETWORK_LOST = 1;
    private static final int NETWORK_TYPE_INET = 2;
    private static final int NETWORK_TYPE_SYSTEM = 0;
    private static final int NETWORK_TYPE_VPN = 1;
    private static final String TAG = "VNE-VNVC";
    private ConnectivityDiagnosticsManager mCDM;
    private ConnectivityManager mCM;
    private ConnectivityDiagnosticsManager.ConnectivityDiagnosticsCallback mCb;
    private Context mContext;
    private Executor mExecutor;
    private ConnectivityManager.NetworkCallback mInetNetworkCb;
    private NetworkRequest mInetNetworkRequest;
    private Set<Network> mInetNetworks;
    private boolean mMoniting;
    private int mNetType;
    private boolean mNetValid;
    private ArrayList<VivoNetEvolveConstants.NetvalidListener> mNetvalidListeners;
    private Network mSystemDefaultNetwork;
    private NetworkCapabilities mSystemDefaultNetworkCapabilities;
    private ConnectivityManager.NetworkCallback mSystemDefaultNetworkCb;
    private VivoNetEvolve mVivoNetEvolve;
    private Network mVpnNetwork;
    private ConnectivityManager.NetworkCallback mVpnNetworkCb;
    private NetworkRequest mVpnNetworkRequest;

    public VivoNetValidChecker(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mMoniting = false;
        this.mNetValid = false;
        this.mInetNetworks = new HashSet();
        this.mNetType = 0;
        this.mNetvalidListeners = new ArrayList<>();
        this.mExecutor = new Executor() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetValidChecker.1
            @Override // java.util.concurrent.Executor
            public void execute(Runnable command) {
                VivoNetValidChecker.this.post(command);
            }
        };
        this.mCb = new ConnectivityDiagnosticsManager.ConnectivityDiagnosticsCallback() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetValidChecker.2
            @Override // android.net.ConnectivityDiagnosticsManager.ConnectivityDiagnosticsCallback
            public void onConnectivityReportAvailable(ConnectivityDiagnosticsManager.ConnectivityReport report) {
                PersistableBundle data = report.getAdditionalInfo();
                VivoNetValidChecker.this.log("report = " + data.toString());
                VivoNetValidChecker.this.mNetValid = data.getInt("networkValidationResult") == 1;
                VivoNetValidChecker.this.sendUniqueMessage(VivoNetValidChecker.this.obtainMessage(0), 0L);
            }

            @Override // android.net.ConnectivityDiagnosticsManager.ConnectivityDiagnosticsCallback
            public void onDataStallSuspected(ConnectivityDiagnosticsManager.DataStallReport report) {
            }

            @Override // android.net.ConnectivityDiagnosticsManager.ConnectivityDiagnosticsCallback
            public void onNetworkConnectivityReported(Network network, boolean hasConnectivity) {
            }
        };
        this.mSystemDefaultNetworkCb = new ConnectivityManager.NetworkCallback() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetValidChecker.3
            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onAvailable(Network network) {
                if (VivoNetValidChecker.this.mSystemDefaultNetwork == null || VivoNetValidChecker.this.mSystemDefaultNetwork.getNetId() != network.getNetId()) {
                    VivoNetValidChecker.this.log("new system default Network = " + network.getNetId() + " available");
                    VivoNetValidChecker.this.mSystemDefaultNetwork = network;
                    VivoNetValidChecker.this.mSystemDefaultNetworkCapabilities = null;
                    VivoNetValidChecker.this.mNetValid = false;
                    VivoNetValidChecker.this.mNetType = 0;
                    VivoNetValidChecker.this.sendMessage(VivoNetValidChecker.this.obtainMessage(2, 0, 0, network));
                }
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLost(Network network) {
                if (VivoNetValidChecker.this.mSystemDefaultNetwork != null && VivoNetValidChecker.this.mSystemDefaultNetwork.getNetId() == network.getNetId()) {
                    VivoNetValidChecker.this.log("old system default Network = " + network.getNetId() + " lost");
                    VivoNetValidChecker.this.mSystemDefaultNetwork = null;
                    VivoNetValidChecker.this.mSystemDefaultNetworkCapabilities = null;
                    VivoNetValidChecker.this.mNetValid = false;
                    VivoNetValidChecker.this.mNetType = 0;
                    VivoNetValidChecker.this.sendMessage(VivoNetValidChecker.this.obtainMessage(2, 0, 1, network));
                }
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
                if (VivoNetValidChecker.this.mSystemDefaultNetwork != null && VivoNetValidChecker.this.mSystemDefaultNetwork.getNetId() == network.getNetId()) {
                    VivoNetValidChecker.this.log("system default Network =: " + network + " capabilitiesChanged " + networkCapabilities);
                    VivoNetValidChecker.this.mSystemDefaultNetworkCapabilities = networkCapabilities;
                    VivoNetValidChecker.this.sendUniqueMessage(VivoNetValidChecker.this.obtainMessage(3), 0L);
                }
            }
        };
        this.mVpnNetworkCb = new ConnectivityManager.NetworkCallback() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetValidChecker.4
            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onAvailable(Network network) {
                if (VivoNetValidChecker.this.mVpnNetwork == null || VivoNetValidChecker.this.mVpnNetwork.getNetId() != network.getNetId()) {
                    VivoNetValidChecker.this.log("new vpn network = " + network.getNetId() + " available");
                    VivoNetValidChecker.this.mVpnNetwork = network;
                    VivoNetValidChecker.this.sendMessage(VivoNetValidChecker.this.obtainMessage(2, 1, 0, network));
                }
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLost(Network network) {
                if (VivoNetValidChecker.this.mVpnNetwork != null && VivoNetValidChecker.this.mVpnNetwork.getNetId() == network.getNetId()) {
                    VivoNetValidChecker.this.log("old vpn Network = " + network.getNetId() + " lost");
                    VivoNetValidChecker.this.mVpnNetwork = null;
                    VivoNetValidChecker.this.sendMessage(VivoNetValidChecker.this.obtainMessage(2, 1, 1, network));
                }
            }
        };
        this.mInetNetworkCb = new ConnectivityManager.NetworkCallback() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetValidChecker.5
            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onAvailable(Network network) {
                if (!VivoNetValidChecker.this.mInetNetworks.contains(network)) {
                    VivoNetValidChecker.this.mInetNetworks.add(network);
                    VivoNetValidChecker.this.sendMessage(VivoNetValidChecker.this.obtainMessage(2, 2, 0, network));
                }
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLost(Network network) {
                if (VivoNetValidChecker.this.mInetNetworks.contains(network)) {
                    VivoNetValidChecker.this.mInetNetworks.remove(network);
                    VivoNetValidChecker.this.sendMessage(VivoNetValidChecker.this.obtainMessage(2, 2, 1, network));
                }
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        NetworkRequest.Builder vpnRequestBuilder = new NetworkRequest.Builder();
        vpnRequestBuilder.addTransportType(4);
        vpnRequestBuilder.addCapability(12);
        vpnRequestBuilder.removeCapability(15);
        this.mVpnNetworkRequest = vpnRequestBuilder.build();
        NetworkRequest.Builder inetRequestBuilder = new NetworkRequest.Builder();
        inetRequestBuilder.addCapability(12);
        inetRequestBuilder.addCapability(15);
        this.mInetNetworkRequest = inetRequestBuilder.build();
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 0:
                notifyNetvalidState();
                break;
            case 1:
                startDefaultNetvalidCheck();
                break;
            case 2:
                notifyNetworkStateChanged(msg.arg1, msg.arg2, (Network) msg.obj);
                break;
            case 3:
                startDefaultNetTypeCheck();
                break;
        }
    }

    public boolean getDefaultNetvalid() {
        if (!VivoNetEvolve.isCalledFromVNE("startDefaultNetvalidCheck")) {
            return false;
        }
        return this.mNetValid;
    }

    public int getDefaultNetType() {
        if (!VivoNetEvolve.isCalledFromVNE("getDefaultNetType")) {
            return this.mNetType;
        }
        return this.mNetType;
    }

    public void startDefaultNetvalidCheck() {
        if (!VivoNetEvolve.isCalledFromVNE("startDefaultNetvalidCheck")) {
            return;
        }
        if (this.mCM == null) {
            this.mCM = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        }
        if (this.mCM != null) {
            this.mCM.reportNetworkConnectivity(null, true);
            this.mCM.reportNetworkConnectivity(null, false);
        }
    }

    public void startDefaultNetTypeCheck() {
        if (!VivoNetEvolve.isCalledFromVNE("startDefaultNetTypeCheck")) {
            return;
        }
        int newNetType = 0;
        if (this.mSystemDefaultNetwork != null && this.mSystemDefaultNetworkCapabilities != null) {
            newNetType = this.mSystemDefaultNetworkCapabilities.hasTransport(0) ? 1 : this.mSystemDefaultNetworkCapabilities.hasTransport(1) ? 2 : 0;
        }
        if (newNetType != this.mNetType) {
            log("default network type changed: " + this.mNetType + " -> " + newNetType);
            this.mNetType = newNetType;
            notifyNetTypeChange();
        }
    }

    public void registerNetvalidListener(VivoNetEvolveConstants.NetvalidListener listener) {
        if (!VivoNetEvolve.isCalledFromVNE("registerNetvalidListener")) {
            return;
        }
        if (!this.mNetvalidListeners.contains(listener)) {
            this.mNetvalidListeners.add(listener);
        }
        if (this.mMoniting) {
            notifyNetvalidToListener(listener);
            notifyNetTypeToListener(listener);
            if (this.mSystemDefaultNetwork != null) {
                notifyNetworkStateToListener(listener, 0, 0, this.mSystemDefaultNetwork);
            }
            if (this.mVpnNetwork != null) {
                notifyNetworkStateToListener(listener, 1, 0, this.mVpnNetwork);
            }
            if (this.mInetNetworks != null && !this.mInetNetworks.isEmpty()) {
                for (Network inetNetwork : this.mInetNetworks) {
                    notifyNetworkStateToListener(listener, 2, 0, inetNetwork);
                }
                return;
            }
            return;
        }
        tryStartNetvalidChecker();
    }

    public void unregisterNetvalidListener(VivoNetEvolveConstants.NetvalidListener listener) {
        if (!VivoNetEvolve.isCalledFromVNE("unregisterNetvalidListener")) {
            return;
        }
        if (this.mNetvalidListeners.contains(listener)) {
            this.mNetvalidListeners.remove(listener);
        }
        tryStopNetvalidChecker();
    }

    private void tryStartNetvalidChecker() {
        if (this.mMoniting || this.mNetvalidListeners.isEmpty()) {
            return;
        }
        if (this.mCDM == null) {
            this.mCDM = (ConnectivityDiagnosticsManager) this.mContext.getSystemService("connectivity_diagnostics");
        }
        if (this.mCM == null) {
            this.mCM = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        }
        if (this.mCDM == null || this.mCM == null) {
            return;
        }
        NetworkRequest request = new NetworkRequest.Builder().build();
        this.mCDM.registerConnectivityDiagnosticsCallback(request, this.mExecutor, this.mCb);
        this.mCM.registerSystemDefaultNetworkCallback(this.mSystemDefaultNetworkCb, this);
        this.mCM.registerNetworkCallback(this.mVpnNetworkRequest, this.mVpnNetworkCb, this);
        this.mCM.registerNetworkCallback(this.mInetNetworkRequest, this.mInetNetworkCb, this);
        this.mMoniting = true;
    }

    private void tryStopNetvalidChecker() {
        if (!this.mMoniting || !this.mNetvalidListeners.isEmpty()) {
            return;
        }
        if (this.mCDM != null) {
            this.mCDM.unregisterConnectivityDiagnosticsCallback(this.mCb);
        }
        if (this.mCM != null) {
            this.mCM.unregisterNetworkCallback(this.mSystemDefaultNetworkCb);
            this.mCM.unregisterNetworkCallback(this.mVpnNetworkCb);
            this.mCM.unregisterNetworkCallback(this.mInetNetworkCb);
        }
        this.mMoniting = false;
    }

    private void notifyNetvalidState() {
        if (this.mNetvalidListeners.size() > 0) {
            Iterator<VivoNetEvolveConstants.NetvalidListener> it = this.mNetvalidListeners.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.NetvalidListener listener = it.next();
                notifyNetvalidToListener(listener);
            }
        }
    }

    private void notifyNetvalidToListener(VivoNetEvolveConstants.NetvalidListener listener) {
        listener.onNetvalidUpdated(this.mNetValid);
    }

    private void notifyNetTypeChange() {
        if (this.mNetvalidListeners.size() > 0) {
            Iterator<VivoNetEvolveConstants.NetvalidListener> it = this.mNetvalidListeners.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.NetvalidListener listener = it.next();
                notifyNetTypeToListener(listener);
            }
        }
    }

    private void notifyNetTypeToListener(VivoNetEvolveConstants.NetvalidListener listener) {
        listener.onNetTypeChanged(this.mNetType);
    }

    private void notifyNetworkStateChanged(int netType, int changeType, Network network) {
        if (this.mNetvalidListeners.size() > 0) {
            Iterator<VivoNetEvolveConstants.NetvalidListener> it = this.mNetvalidListeners.iterator();
            while (it.hasNext()) {
                VivoNetEvolveConstants.NetvalidListener listener = it.next();
                notifyNetworkStateToListener(listener, netType, changeType, network);
            }
        }
        if (netType == 0) {
            sendUniqueMessage(obtainMessage(1), 0L);
            sendUniqueMessage(obtainMessage(3), 0L);
        }
    }

    private void notifyNetworkStateToListener(VivoNetEvolveConstants.NetvalidListener listener, int netType, int changeType, Network network) {
        if (netType == 0 && changeType == 0) {
            listener.onSystemDefaultNetworkAvailable(network);
            return;
        }
        if (netType == 0 && 1 == changeType) {
            listener.onSystemDefaultNetworkLost(network);
            return;
        }
        if (1 == netType && changeType == 0) {
            listener.onVpnNetworkAvailable(network);
            return;
        }
        if (1 == netType && 1 == changeType) {
            listener.onVpnNetworkLost(network);
            return;
        }
        if (2 == netType && changeType == 0) {
            listener.onInetNetworkAvailable(network);
        } else if (2 == netType && 1 == changeType) {
            listener.onInetNetworkLost(network);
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

    /* JADX INFO: Access modifiers changed from: private */
    public void log(String msg) {
        VSlog.d(TAG, msg);
    }
}
