package com.android.server.net.watchlist;

import android.content.Context;
import android.net.IIpConnectivityMetrics;
import android.net.INetdEventCallback;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.android.server.net.BaseNetdEventCallback;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetfuse.VivoNetworkFuseTracker;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.NetEntryUtil;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetworkWatchlistServiceImpl implements IVivoNetworkWatchlistService {
    static final String TAG = "VivoNetworkWatchlistServiceImpl";
    private Context mContext;
    private IIpConnectivityMetrics mIpConnectivityMetrics;
    private final INetdEventCallback mNetdEventCallback = new BaseNetdEventCallback() { // from class: com.android.server.net.watchlist.VivoNetworkWatchlistServiceImpl.1
        public void onDnsEvent(int netId, int eventType, int returnCode, String hostname, String[] ipAddresses, int ipAddressesCount, long timestamp, int uid) {
            VivoNetworkWatchlistServiceImpl.this.recordDnsEvent(netId, eventType, returnCode, hostname, ipAddresses, ipAddressesCount, timestamp, uid);
        }

        public void onConnectEvent(String ipAddr, int port, long timestamp, int uid) {
            VivoNetworkWatchlistServiceImpl.this.recordConnectEvent(ipAddr, port, timestamp, uid);
        }
    };
    private VivoNetEvolve mVNE;

    public VivoNetworkWatchlistServiceImpl(Context context) {
        this.mContext = context;
        VivoNetEvolve.init(this.mContext);
        this.mVNE = VivoNetEvolve.getInstance(this.mContext);
    }

    public void initWithoutService() {
        try {
            this.mIpConnectivityMetrics = IIpConnectivityMetrics.Stub.asInterface(ServiceManager.getService("connmetrics"));
            if (this.mIpConnectivityMetrics != null) {
                this.mIpConnectivityMetrics.addNetdEventCallback(2, this.mNetdEventCallback);
            }
        } catch (RemoteException e) {
        }
    }

    public void recordDnsEvent(int netId, int eventType, int returnCode, String hostname, String[] ipAddresses, int ipAddressesCount, long timestamp, int uid) {
        VivoNetworkFuseTracker vivoNetworkFuseTracker = VivoNetworkFuseTracker.getInstance();
        if (vivoNetworkFuseTracker == null) {
            VSlog.d(TAG, "VivoNetworkFuseTracker not init yet");
        } else if (returnCode == 0) {
            try {
                vivoNetworkFuseTracker.recordDnsEvent(netId, eventType, returnCode, hostname, ipAddresses, ipAddressesCount, timestamp, uid);
            } catch (Exception e) {
                VSlog.d(TAG, "error record dns event for vNFT: " + e.getMessage());
            }
        }
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (this.mVNE != null) {
            this.mVNE.dump(fd, pw, args);
        }
    }

    public void recordConnectEvent(String ipAddr, int port, long timestamp, int uid) {
        try {
            if (NetEntryUtil.isNetEntryOpen()) {
                NetEntryUtil.outputOperationInfo(this.mContext, (String) null, uid, (CharSequence) null, 28, "onConnectEvent", new String[]{"ipAddr = " + ipAddr + ", port = " + port});
            }
        } catch (Exception e) {
        }
    }

    public void dummy() {
    }
}
