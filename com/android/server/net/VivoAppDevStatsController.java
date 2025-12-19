package com.android.server.net;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import com.vivo.services.net.VivoNetworkAssistanceService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoAppDevStatsController extends Handler {
    private static final int EVENT_SET_DEV_IFACEID = 102;
    private static final int EVENT_UPDATE_CELLULAR_NETWORK = 100;
    private static final int EVENT_UPDATE_DEFAULT_NETWORK = 101;
    private static final String TAG = "VivoAppDevStatsController";
    private Network mCellularNetwork;
    private ConnectivityManager mConnectivityManager;
    private Context mContext;
    private String mCurrentCellularIface;
    private Network mDefaultNetwork;
    private DefaultNetworkCallback mDefaultNetworkCallback;

    public VivoAppDevStatsController(Looper looper, Context context) {
        super(looper);
        this.mContext = context;
    }

    private class CellularInternetNetworkCallback extends ConnectivityManager.NetworkCallback {
        private CellularInternetNetworkCallback() {
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
            if (VivoAppDevStatsController.this.mCellularNetwork == null || VivoAppDevStatsController.this.mCellularNetwork.getNetId() != network.getNetId()) {
                VivoAppDevStatsController.this.sendMessage(VivoAppDevStatsController.this.obtainMessage(100, network));
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            if (VivoAppDevStatsController.this.mCellularNetwork != null) {
                VivoAppDevStatsController.this.sendMessage(VivoAppDevStatsController.this.obtainMessage(100, null));
            }
        }
    }

    private class DefaultNetworkCallback extends ConnectivityManager.NetworkCallback {
        private DefaultNetworkCallback() {
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
            if (VivoAppDevStatsController.this.mDefaultNetwork == null || VivoAppDevStatsController.this.mDefaultNetwork.getNetId() != network.getNetId()) {
                VivoAppDevStatsController.this.sendMessage(VivoAppDevStatsController.this.obtainMessage(101, network));
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            if (VivoAppDevStatsController.this.mDefaultNetwork != null) {
                VivoAppDevStatsController.this.sendMessage(VivoAppDevStatsController.this.obtainMessage(101, null));
            }
        }
    }

    public void registerDefaultNetworkCallback(ConnectivityManager connectivityManager) throws ClassNotFoundException {
        if (this.mDefaultNetworkCallback == null && !FtBuild.isOverSeas()) {
            this.mConnectivityManager = connectivityManager;
            VivoNetworkAssistanceService.getInstance(this.mContext).initMethod();
            this.mDefaultNetworkCallback = new DefaultNetworkCallback();
            connectivityManager.registerSystemDefaultNetworkCallback(this.mDefaultNetworkCallback, this);
            connectivityManager.registerNetworkCallback(new NetworkRequest.Builder().addCapability(12).addTransportType(0).build(), new CellularInternetNetworkCallback(), this);
        }
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 100:
                Network preDefaultNetwork = this.mCellularNetwork;
                this.mCellularNetwork = msg.obj != null ? (Network) msg.obj : null;
                if (preDefaultNetwork != this.mCellularNetwork) {
                    sendEmptyMessage(102);
                    break;
                }
                break;
            case 101:
                Network preDefaultNetwork2 = this.mDefaultNetwork;
                this.mDefaultNetwork = msg.obj != null ? (Network) msg.obj : null;
                if (preDefaultNetwork2 != this.mDefaultNetwork) {
                    sendEmptyMessage(102);
                    break;
                }
                break;
            case 102:
                setDevIfaceId();
                break;
        }
    }

    private void setDevIfaceId() {
        try {
            if (this.mCellularNetwork != null && this.mDefaultNetwork != null && this.mCellularNetwork.getNetId() != this.mDefaultNetwork.getNetId()) {
                LinkProperties linkProperties = this.mConnectivityManager.getLinkProperties(this.mCellularNetwork);
                if (linkProperties != null && !TextUtils.isEmpty(linkProperties.getInterfaceName())) {
                    this.mCurrentCellularIface = linkProperties.getInterfaceName();
                    VivoNetworkAssistanceService.getInstance(this.mContext).setDevIfaceIndex(this.mCurrentCellularIface, true);
                }
            } else if (this.mCurrentCellularIface != null) {
                VivoNetworkAssistanceService.getInstance(this.mContext).setDevIfaceIndex(this.mCurrentCellularIface, false);
                this.mCurrentCellularIface = null;
            }
        } catch (Exception e) {
            VSlog.e(TAG, "setDevIfaceId failed e = " + e.toString());
        }
    }
}
