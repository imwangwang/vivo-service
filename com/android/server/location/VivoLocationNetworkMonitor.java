package com.android.server.location;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.UserHandle;
import android.telephony.SignalStrength;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;
import com.vivo.common.utils.VLog;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.concurrent.Executors;

/* loaded from: classes.dex */
public class VivoLocationNetworkMonitor {
    private static final int HASH_MAP_INITIAL_CAPACITY_TO_TRACK_CONNECTED_NETWORKS = 5;
    private static final String TAG = "VivoLocationNetworkMonitor";
    public static boolean mIsNetworkAvailable = true;
    private static VivoLocationNetworkMonitor vivoLocationNetworkMonitor;
    private Context context;
    private ConnectivityManager mConnectivityManager;
    private int mCurrentCellRssi;
    private Network mCurrentNetwork;
    private int mCurrentWifiRssi;
    private LocationTelephonyCallback mLocationTelephonyCallback;
    private Network mNetwork;
    private ConnectivityManager.NetworkCallback mNetworkCallback;
    private NetworkCapabilities mNetworkCapabilities;
    private NetworkRequest mNetworkRequest;
    private TelephonyManager mTelephonyManager;
    private ArrayList<NetworkMonitorListener> networkMonitorListener = new ArrayList<>();
    private Handler handler = new Handler(VivoLocThread.getInstance().getLocationServiceLooper());
    private boolean isCell = false;
    private final BroadcastReceiver mBroadcastReceiver = new BroadcastReceiver() { // from class: com.android.server.location.VivoLocationNetworkMonitor.3
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            NetworkInfo networkInfo;
            String action = intent.getAction();
            VLog.d(VivoLocationNetworkMonitor.TAG, "receive broadcast intent, action: " + action);
            if (action != null && "android.net.wifi.STATE_CHANGE".equals(action) && (networkInfo = (NetworkInfo) intent.getParcelableExtra("networkInfo")) != null && networkInfo.getDetailedState() == NetworkInfo.DetailedState.CONNECTED) {
                VLog.d(VivoLocationNetworkMonitor.TAG, "NETWORK_STATE_CHANGED_ACTION: CONNECTED");
                VivoLocationNetworkMonitor.this.handler.postDelayed(new Runnable() { // from class: com.android.server.location.VivoLocationNetworkMonitor.3.1
                    @Override // java.lang.Runnable
                    public void run() {
                        VivoLocationNetworkMonitor.this.checkNetworkCapabilities();
                    }
                }, 20000L);
            }
        }
    };
    private NetworkRequest.Builder mNetworkRequestBuilder = new NetworkRequest.Builder();

    public interface NetworkMonitorListener {
        void onNetworkChanged(boolean z);
    }

    public static synchronized VivoLocationNetworkMonitor getInstance(Context context) {
        if (vivoLocationNetworkMonitor == null) {
            vivoLocationNetworkMonitor = new VivoLocationNetworkMonitor(context);
        }
        return vivoLocationNetworkMonitor;
    }

    public void addListener(String name, NetworkMonitorListener listener) {
        if (listener != null) {
            this.networkMonitorListener.add(listener);
            VLog.d(TAG, name + " add the network listener.");
        }
    }

    private VivoLocationNetworkMonitor(Context context) {
        this.context = context;
        this.mConnectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
        this.mNetworkRequestBuilder.addCapability(12);
        this.mNetworkRequestBuilder.addCapability(16);
        this.mNetworkRequestBuilder.removeCapability(15);
        this.mNetworkRequest = this.mNetworkRequestBuilder.build();
        this.mNetworkCallback = createNetworkConnectivityCallback();
        this.mConnectivityManager.registerNetworkCallback(this.mNetworkRequest, this.mNetworkCallback, this.handler);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.net.wifi.STATE_CHANGE");
        this.context.registerReceiverAsUser(this.mBroadcastReceiver, UserHandle.ALL, intentFilter, null, this.handler, 2);
        this.mTelephonyManager = (TelephonyManager) context.getSystemService("phone");
        this.mLocationTelephonyCallback = new LocationTelephonyCallback();
        this.mTelephonyManager.registerTelephonyCallback(Executors.newFixedThreadPool(1), this.mLocationTelephonyCallback);
        this.mConnectivityManager.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() { // from class: com.android.server.location.VivoLocationNetworkMonitor.1
            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onAvailable(Network network) {
                super.onAvailable(network);
                VivoLocationNetworkMonitor.this.mCurrentNetwork = network;
                VivoLocationNetworkMonitor.this.isCell = "CELL".equals(VivoLocationNetworkMonitor.this.getCurrentNetwork());
                VLog.d(VivoLocationNetworkMonitor.TAG, "current network updated to " + network + " is cell " + VivoLocationNetworkMonitor.this.isCell);
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLost(Network network) {
                super.onLost(network);
                VivoLocationNetworkMonitor.this.mCurrentNetwork = null;
                VLog.d(VivoLocationNetworkMonitor.TAG, "current network disable");
            }
        });
    }

    public boolean getIsNetworkAvailable() {
        return mIsNetworkAvailable;
    }

    public String getCurrentNetwork() {
        NetworkCapabilities mCapabilities;
        String result = null;
        if (this.mConnectivityManager != null && this.mCurrentNetwork != null && (mCapabilities = this.mConnectivityManager.getNetworkCapabilities(this.mCurrentNetwork)) != null) {
            result = mCapabilities.hasTransport(1) ? "WIFI" : mCapabilities.hasTransport(0) ? "CELL" : String.valueOf(mCapabilities.getTransportTypes());
        }
        VLog.d(TAG, "current net : " + result);
        return result;
    }

    public int getCurrentRssi() {
        int rssi = 0;
        if (this.mCurrentNetwork != null) {
            if (this.isCell) {
                rssi = this.mCurrentCellRssi;
            } else {
                rssi = this.mCurrentWifiRssi;
            }
        }
        VLog.d(TAG, "current rssi : " + rssi);
        return rssi;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyListener(boolean available) {
        Iterator<NetworkMonitorListener> it = this.networkMonitorListener.iterator();
        while (it.hasNext()) {
            NetworkMonitorListener listener = it.next();
            listener.onNetworkChanged(available);
        }
    }

    public boolean checkNetworkCapabilities() {
        this.mNetwork = this.mConnectivityManager.getActiveNetwork();
        if (this.mNetwork != null) {
            this.mNetworkCapabilities = this.mConnectivityManager.getNetworkCapabilities(this.mNetwork);
            if (this.mNetworkCapabilities != null) {
                boolean validated = this.mNetworkCapabilities.hasCapability(16);
                boolean partial = this.mNetworkCapabilities.hasCapability(24);
                mIsNetworkAvailable = validated || partial;
                VLog.d(TAG, "mIsNetworkAvailable: " + mIsNetworkAvailable + ", validated: " + validated + ", partial: " + partial);
            }
        } else {
            mIsNetworkAvailable = false;
        }
        notifyListener(mIsNetworkAvailable);
        return mIsNetworkAvailable;
    }

    private ConnectivityManager.NetworkCallback createNetworkConnectivityCallback() {
        return new ConnectivityManager.NetworkCallback() { // from class: com.android.server.location.VivoLocationNetworkMonitor.2
            private HashMap<Network, NetworkCapabilities> mAvailableNetworkCapabilities = new HashMap<>(5);

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onCapabilitiesChanged(Network network, NetworkCapabilities capabilities) {
                if (network != null && capabilities != null && network.equals(VivoLocationNetworkMonitor.this.mCurrentNetwork)) {
                    VivoLocationNetworkMonitor.this.mCurrentWifiRssi = capabilities.getSignalStrength();
                    VLog.d(VivoLocationNetworkMonitor.TAG, "current non-cell rssi updated to " + VivoLocationNetworkMonitor.this.mCurrentWifiRssi);
                }
                if (!VivoLocationNetworkMonitor.hasCapabilitiesChanged(this.mAvailableNetworkCapabilities.get(network), capabilities)) {
                    VLog.v(VivoLocationNetworkMonitor.TAG, "Relevant network capabilities unchanged. Capabilities: " + capabilities);
                    return;
                }
                this.mAvailableNetworkCapabilities.put(network, capabilities);
                VLog.d(VivoLocationNetworkMonitor.TAG, "Network connected/capabilities updated. Available networks count: " + this.mAvailableNetworkCapabilities.size());
                VivoLocationNetworkMonitor.mIsNetworkAvailable = true;
                VivoLocationNetworkMonitor.this.notifyListener(true);
                VLog.d(VivoLocationNetworkMonitor.TAG, "network " + network + " is onAvailable. Available networks count: " + this.mAvailableNetworkCapabilities.size());
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLost(Network network) {
                if (this.mAvailableNetworkCapabilities.remove(network) == null) {
                    VLog.w(VivoLocationNetworkMonitor.TAG, "Incorrectly received network callback onLost() before onCapabilitiesChanged() for network: " + network);
                    return;
                }
                VLog.i(VivoLocationNetworkMonitor.TAG, "Network connection lost. Available networks count: " + this.mAvailableNetworkCapabilities.size());
                if (this.mAvailableNetworkCapabilities.size() == 0) {
                    VivoLocationNetworkMonitor.mIsNetworkAvailable = false;
                    VivoLocationNetworkMonitor.this.notifyListener(false);
                    VLog.d(VivoLocationNetworkMonitor.TAG, "network " + network + " is onLost");
                }
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static boolean hasCapabilitiesChanged(NetworkCapabilities curCapabilities, NetworkCapabilities newCapabilities) {
        return curCapabilities == null || newCapabilities == null || hasCapabilityChanged(curCapabilities, newCapabilities, 18) || hasCapabilityChanged(curCapabilities, newCapabilities, 11);
    }

    private static boolean hasCapabilityChanged(NetworkCapabilities curCapabilities, NetworkCapabilities newCapabilities, int capability) {
        return curCapabilities.hasCapability(capability) != newCapabilities.hasCapability(capability);
    }

    class LocationTelephonyCallback extends TelephonyCallback implements TelephonyCallback.SignalStrengthsListener {
        LocationTelephonyCallback() {
        }

        @Override // android.telephony.TelephonyCallback.SignalStrengthsListener
        public void onSignalStrengthsChanged(SignalStrength mSignalStrength) {
            if (mSignalStrength != null) {
                VivoLocationNetworkMonitor.this.mCurrentCellRssi = mSignalStrength.getLevel();
            }
            VLog.d(VivoLocationNetworkMonitor.TAG, "current cell rssi updated to " + VivoLocationNetworkMonitor.this.mCurrentCellRssi);
        }
    }
}
