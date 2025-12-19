package com.android.server.am.frozen.stats;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.android.internal.os.BackgroundThread;
import com.android.server.alarm.VivoAlarmMgrServiceImpl;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.policy.FrozenImApp;
import com.android.server.am.frozen.state.SystemState;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ImAppTcpStatsHelper implements ImAppTcpStatsCallback {
    private static final String STATUS_CELLULAR = "cellular";
    private static final String STATUS_DISCONNECT = "disconnected";
    private static final String STATUS_WIFI = "wifi";
    private static final int WLAN0_INTERFACE = 1;
    private static final int WLAN1_INTERFACE = 2;
    private boolean mHasWifiInterface;
    private final HashSet<String> mImApps;
    private Method mNetworkInfoForExtWifiMethod;
    private final Map<Integer, TcpHeartbeatStats> mStats;
    private Method mSystemCommonInfoMethod;
    private final Map<Integer, Bundle> mTempBundles;
    private Method mWifiL1InfoMethod;
    private Method mWifiL2InfoMethod;
    private Method mWifiL3InfoMethod;
    private final WifiManager mWifiManager;
    private static final String TAG = ImAppTcpStatsHelper.class.getSimpleName();
    private static ImAppTcpStatsHelper INSTANCE = null;
    private final SimpleDateFormat mDateFormat = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS");
    private final NetworkStateCallback mNetworkStateCallback = new NetworkStateCallback();
    private final DefaultNetworkStateCallback mDefaultNetworkStateCallback = new DefaultNetworkStateCallback();
    private long mNAT = -1;

    public static ImAppTcpStatsHelper getInstance(HashSet<String> imApps, Context context) {
        synchronized (ImAppTcpStatsHelper.class) {
            if (INSTANCE == null) {
                INSTANCE = new ImAppTcpStatsHelper(imApps, context);
            }
        }
        return INSTANCE;
    }

    private ImAppTcpStatsHelper(HashSet<String> imApps, Context context) {
        this.mHasWifiInterface = true;
        this.mNetworkInfoForExtWifiMethod = null;
        FrozenImApp.getInstance().registerStatsCallback(this);
        VivoAlarmMgrServiceImpl.getInstance().registerFrozenStatsCallback(this);
        this.mImApps = imApps;
        this.mStats = new ArrayMap(imApps.size());
        this.mTempBundles = new ArrayMap(this.mImApps.size());
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService("connectivity");
        NetworkRequest.Builder request = new NetworkRequest.Builder();
        request.addCapability(12);
        cm.registerDefaultNetworkCallback(this.mDefaultNetworkStateCallback, BackgroundThread.getHandler());
        cm.registerNetworkCallback(request.build(), this.mNetworkStateCallback, BackgroundThread.getHandler());
        this.mWifiManager = (WifiManager) context.getSystemService(STATUS_WIFI);
        try {
            this.mSystemCommonInfoMethod = WifiManager.class.getMethod("getSystemCommonInfo", String.class);
            this.mWifiL1InfoMethod = WifiManager.class.getMethod("getWifiCommonInfo", Integer.TYPE);
            this.mWifiL2InfoMethod = WifiManager.class.getMethod("getWifiL2CommonInfo", Integer.TYPE);
            this.mWifiL3InfoMethod = WifiManager.class.getMethod("getWifiL3CommonInfo", Integer.TYPE);
        } catch (NoSuchMethodException e) {
            VSlog.e(TAG, "Failed to find wifi interface.", e);
            this.mHasWifiInterface = false;
        }
        if (!FtBuild.isOverSeas()) {
            try {
                this.mNetworkInfoForExtWifiMethod = WifiManager.class.getMethod("getNetworkInfoForExtWifi", new Class[0]);
            } catch (NoSuchMethodException e2) {
                VSlog.e(TAG, "Failed to find ext wifi interface.", e2);
            }
        }
    }

    @Override // com.android.server.am.frozen.stats.ImAppTcpStatsCallback
    public void onHeartbeatAlarmSend(String pkg, int uid, String action, String processName) {
        HashSet<String> pushProcessesByPkg;
        if (this.mImApps.contains(pkg) && (pushProcessesByPkg = FrozenConfig.getInstance().getPackageToPushProcesses(pkg)) != null && pushProcessesByPkg.contains(processName)) {
            synchronized (this.mStats) {
                if (this.mStats.containsKey(Integer.valueOf(uid))) {
                    if (SystemState.DEBUG) {
                        VSlog.d(TAG, "onHeartbeatAlarmSend pkg:" + pkg + " uid:" + uid + " action:" + action);
                    }
                    TcpHeartbeatStats stats = this.mStats.get(Integer.valueOf(uid));
                    if (stats.tcpDisConnectRealTime == -1) {
                        stats.alarmAction = action;
                        stats.lastAlarmTime = SystemClock.elapsedRealtime();
                    }
                }
            }
        }
    }

    @Override // com.android.server.am.frozen.stats.ImAppTcpStatsCallback
    public void onTcpHeartbeatEstablished(String pkg, int uid) {
        TcpHeartbeatStats stats;
        synchronized (this.mStats) {
            if (this.mStats.containsKey(Integer.valueOf(uid))) {
                stats = this.mStats.get(Integer.valueOf(uid));
            } else {
                stats = new TcpHeartbeatStats();
                stats.packageName = pkg;
                this.mStats.put(Integer.valueOf(uid), stats);
            }
            stats.tcpEstablishedTime = this.mDateFormat.format(new Date());
            stats.tcpEstablishedRealTime = SystemClock.elapsedRealtime();
        }
        if (SystemState.DEBUG) {
            VSlog.d(TAG, "pkg:" + pkg + " uid:" + uid + " tcpEstablishedTime:" + stats.tcpEstablishedTime);
        }
    }

    @Override // com.android.server.am.frozen.stats.ImAppTcpStatsCallback
    public void onPushNATChanged(long newNAT) {
        this.mNAT = newNAT;
        if (SystemState.DEBUG) {
            VSlog.d(TAG, "NAT: " + this.mNAT);
        }
    }

    @Override // com.android.server.am.frozen.stats.ImAppTcpStatsCallback
    public void onFrozenStateChanged(String pkg, int uid, boolean frozen) {
        synchronized (this.mStats) {
            if (this.mStats.containsKey(Integer.valueOf(uid))) {
                if (SystemState.DEBUG) {
                    VSlog.d(TAG, "pkg:" + pkg + " uid:" + uid + " isFrozen:" + frozen);
                }
                TcpHeartbeatStats stats = this.mStats.get(Integer.valueOf(uid));
                stats.isFrozen = frozen;
                if (frozen) {
                    stats.frozenTime = SystemClock.elapsedRealtime();
                    stats.unfrozenTime = 0L;
                } else {
                    stats.unfrozenTime = SystemClock.elapsedRealtime();
                }
            }
        }
    }

    @Override // com.android.server.am.frozen.stats.ImAppTcpStatsCallback
    public void notifySockErrorCode(String pkg, int uid, int errorCode) {
        synchronized (this.mStats) {
            if (this.mStats.containsKey(Integer.valueOf(uid))) {
                if (this.mTempBundles.containsKey(Integer.valueOf(uid))) {
                    this.mTempBundles.get(Integer.valueOf(uid)).putInt("error_code", errorCode);
                } else {
                    this.mStats.get(Integer.valueOf(uid)).disconnectErrorCode = errorCode;
                }
                if (SystemState.DEBUG) {
                    VSlog.e(TAG, "pkg:" + pkg + " uid:" + uid + " disconnectErrorCode:" + errorCode);
                }
            }
        }
    }

    @Override // com.android.server.am.frozen.stats.ImAppTcpStatsCallback
    public void onTcpDisConnect(String pkgName, int uid) {
        synchronized (this.mStats) {
            if (this.mStats.containsKey(Integer.valueOf(uid))) {
                if (SystemState.DEBUG) {
                    VSlog.d(TAG, "onTcpDisConnect pkg:" + pkgName + " uid:" + uid);
                }
                TcpHeartbeatStats stats = this.mStats.get(Integer.valueOf(uid));
                stats.vpushNat = this.mNAT;
                stats.tcpDisConnectRealTime = SystemClock.elapsedRealtime();
                stats.networkSwitching = appendNetworkChangedInfo();
                Bundle bundle = new Bundle();
                stats.transToBundle(bundle);
                this.mTempBundles.put(Integer.valueOf(uid), bundle);
                stats.reset();
            }
        }
    }

    private String appendNetworkChangedInfo() {
        String defaultHistory = this.mDefaultNetworkStateCallback.getNetworkChangedHistory();
        String normalHistory = this.mNetworkStateCallback.getNetworkChangedHistory();
        StringBuilder res = new StringBuilder();
        if (!TextUtils.isEmpty(defaultHistory)) {
            res.append(defaultHistory).append(" ");
        }
        if (!TextUtils.isEmpty(normalHistory)) {
            res.append(normalHistory);
        }
        return res.toString().trim();
    }

    @Override // com.android.server.am.frozen.stats.ImAppTcpStatsCallback
    public void appendStatsInfo(String pkg, int uid, Bundle data) {
        synchronized (this.mStats) {
            if (this.mImApps.contains(pkg)) {
                Bundle tempData = this.mTempBundles.remove(Integer.valueOf(uid));
                if (tempData != null && !tempData.containsKey("network_switching")) {
                    String changeInfo = appendNetworkChangedInfo();
                    if (!TextUtils.isEmpty(changeInfo)) {
                        tempData.putString("network_switching", changeInfo);
                    }
                }
                if (tempData != null) {
                    data.putAll(tempData);
                }
            }
        }
        if (SystemState.DEBUG) {
            VSlog.d(TAG, "Notifying listener with " + data.toShortString());
        }
        try {
            appendWifiInfoIfNeed(data, pkg);
        } catch (IllegalAccessException | InvocationTargetException e) {
            VSlog.e(TAG, "Failed to invoke method.", e);
        }
    }

    private void appendWifiInfoIfNeed(Bundle data, String pkg) throws IllegalAccessException, InvocationTargetException {
        NetworkInfo extWifiInfo;
        if (this.mHasWifiInterface && this.mNetworkStateCallback.hasWifiConnected()) {
            Map<String, String> info = (Map) this.mSystemCommonInfoMethod.invoke(this.mWifiManager, pkg);
            appendDataFromMap(data, info);
            appendWifiInfo(data, 1);
            if (this.mNetworkInfoForExtWifiMethod != null && (extWifiInfo = (NetworkInfo) this.mNetworkInfoForExtWifiMethod.invoke(this.mWifiManager, new Object[0])) != null && extWifiInfo.isAvailable()) {
                appendWifiInfo(data, 2);
            }
        }
    }

    private void appendWifiInfo(Bundle data, int wifiType) throws IllegalAccessException, InvocationTargetException {
        Map<String, String> info1 = (Map) this.mWifiL1InfoMethod.invoke(this.mWifiManager, Integer.valueOf(wifiType));
        Map<String, String> info2 = (Map) this.mWifiL2InfoMethod.invoke(this.mWifiManager, Integer.valueOf(wifiType));
        Map<String, String> info3 = (Map) this.mWifiL3InfoMethod.invoke(this.mWifiManager, Integer.valueOf(wifiType));
        appendDataFromMap(data, info1);
        appendDataFromMap(data, info2);
        appendDataFromMap(data, info3);
    }

    private void appendDataFromMap(Bundle data, Map<String, String> dataToAppend) {
        if (dataToAppend != null && !dataToAppend.isEmpty()) {
            Set<String> keys = dataToAppend.keySet();
            for (String key : keys) {
                data.putString(key, dataToAppend.get(key));
            }
        }
    }

    private static abstract class NetworkStatsCallback extends ConnectivityManager.NetworkCallback {
        String mHistoryPrefix;
        final Object mLock;
        long mNetworkChangedTimestamp;

        protected abstract String appendPrivateMessage();

        private NetworkStatsCallback() {
            this.mLock = new Object();
            this.mNetworkChangedTimestamp = -1L;
            this.mHistoryPrefix = null;
        }

        public String getNetworkChangedHistory() {
            String result = null;
            synchronized (this.mLock) {
                if (SystemClock.elapsedRealtime() - this.mNetworkChangedTimestamp < 1500) {
                    result = this.mHistoryPrefix + appendPrivateMessage();
                }
            }
            return result;
        }
    }

    private static class DefaultNetworkStateCallback extends NetworkStatsCallback {
        int currentDefaultNetworkId;
        String currentNetworkStatus;
        String lastNetworkStatus;

        public DefaultNetworkStateCallback() {
            super();
            this.currentDefaultNetworkId = -1;
            this.currentNetworkStatus = ImAppTcpStatsHelper.STATUS_DISCONNECT;
            this.lastNetworkStatus = ImAppTcpStatsHelper.STATUS_DISCONNECT;
            this.mHistoryPrefix = "def:";
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onAvailable(Network network) {
            if (SystemState.DEBUG) {
                VSlog.d(ImAppTcpStatsHelper.TAG, "default network available " + network);
            }
            synchronized (this.mLock) {
                if (this.currentDefaultNetworkId != network.getNetId()) {
                    this.currentDefaultNetworkId = network.getNetId();
                    this.lastNetworkStatus = this.currentNetworkStatus;
                }
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
            synchronized (this.mLock) {
                if (network.getNetId() == this.currentDefaultNetworkId) {
                    int[] transportsTypes = networkCapabilities.getTransportTypes();
                    for (int type : transportsTypes) {
                        String newNetworkName = null;
                        if (type == 0) {
                            newNetworkName = ImAppTcpStatsHelper.STATUS_CELLULAR;
                        } else if (type == 1 || type == 10) {
                            newNetworkName = ImAppTcpStatsHelper.STATUS_WIFI;
                        }
                        if (newNetworkName != null && !newNetworkName.equals(this.currentNetworkStatus)) {
                            this.currentNetworkStatus = newNetworkName;
                            this.mNetworkChangedTimestamp = SystemClock.elapsedRealtime();
                        }
                    }
                }
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            synchronized (this.mLock) {
                VSlog.d(ImAppTcpStatsHelper.TAG, "default network lost " + network);
                this.lastNetworkStatus = this.currentNetworkStatus;
                this.currentNetworkStatus = ImAppTcpStatsHelper.STATUS_DISCONNECT;
                this.mNetworkChangedTimestamp = SystemClock.elapsedRealtime();
            }
        }

        @Override // com.android.server.am.frozen.stats.ImAppTcpStatsHelper.NetworkStatsCallback
        protected String appendPrivateMessage() {
            String str;
            synchronized (this.mLock) {
                str = this.lastNetworkStatus + "->" + this.currentNetworkStatus;
            }
            return str;
        }
    }

    private static class NetworkStateCallback extends NetworkStatsCallback {
        SparseArray<String> currentAvailableNetwork;
        private String mLostNetwork;

        public NetworkStateCallback() {
            super();
            this.currentAvailableNetwork = new SparseArray<>(3);
            this.mLostNetwork = "";
            this.mHistoryPrefix = "nor:";
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onAvailable(Network network) {
            if (SystemState.DEBUG) {
                VSlog.d(ImAppTcpStatsHelper.TAG, "onNetworkAvailable network:" + network);
            }
            synchronized (this.mLock) {
                if (!this.currentAvailableNetwork.contains(network.getNetId())) {
                    this.currentAvailableNetwork.append(network.getNetId(), "");
                }
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
            int[] transportsTypes = networkCapabilities.getTransportTypes();
            synchronized (this.mLock) {
                if (this.currentAvailableNetwork.contains(network.getNetId()) && this.currentAvailableNetwork.get(network.getNetId()).equals("")) {
                    for (int type : transportsTypes) {
                        if (type == 0) {
                            this.currentAvailableNetwork.put(network.getNetId(), ImAppTcpStatsHelper.STATUS_CELLULAR);
                        } else if (type == 1 || type == 10) {
                            this.currentAvailableNetwork.put(network.getNetId(), ImAppTcpStatsHelper.STATUS_WIFI);
                        }
                    }
                }
            }
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            if (SystemState.DEBUG) {
                VSlog.d(ImAppTcpStatsHelper.TAG, "onLost network:" + network);
            }
            synchronized (this.mLock) {
                String networkName = this.currentAvailableNetwork.get(network.getNetId());
                if (!TextUtils.isEmpty(networkName)) {
                    this.currentAvailableNetwork.remove(network.getNetId());
                    this.mLostNetwork = networkName;
                    this.mNetworkChangedTimestamp = SystemClock.elapsedRealtime();
                }
            }
        }

        public boolean hasWifiConnected() {
            boolean z;
            synchronized (this.mLock) {
                z = this.currentAvailableNetwork.indexOfValue(ImAppTcpStatsHelper.STATUS_WIFI) > -1;
            }
            return z;
        }

        @Override // com.android.server.am.frozen.stats.ImAppTcpStatsHelper.NetworkStatsCallback
        protected String appendPrivateMessage() {
            String str;
            synchronized (this.mLock) {
                str = this.mLostNetwork + "_lost";
            }
            return str;
        }
    }

    private static class TcpHeartbeatStats {
        String alarmAction;
        int disconnectErrorCode;
        long frozenTime;
        boolean isFrozen;
        long lastAlarmTime;
        long lastTcpDisConnectRealTime;
        String networkSwitching;
        String packageName;
        long tcpDisConnectRealTime;
        long tcpEstablishedRealTime;
        String tcpEstablishedTime;
        long unfrozenTime;
        long vpushNat;

        private TcpHeartbeatStats() {
            this.tcpDisConnectRealTime = -1L;
            this.lastTcpDisConnectRealTime = -1L;
            this.tcpEstablishedTime = null;
            this.tcpEstablishedRealTime = -1L;
            this.isFrozen = false;
            this.packageName = null;
            this.vpushNat = -1L;
            this.disconnectErrorCode = 0;
            this.frozenTime = 0L;
            this.unfrozenTime = 0L;
            this.lastAlarmTime = -1L;
            this.alarmAction = null;
            this.networkSwitching = null;
        }

        public String toString() {
            return getClass().getSimpleName() + ", pkgName:" + this.packageName + ", vpushNat:" + this.vpushNat + ", disconnectReason:" + this.disconnectErrorCode + ", isFrozen:" + this.isFrozen + ", tcpEstablishedTime:" + this.tcpEstablishedTime + ", lastAlarmTime:" + this.lastAlarmTime + ", alarmAction:" + this.alarmAction + ", networkSwitching:" + this.networkSwitching + ", lastTcpDisConnectRealTime: " + this.lastTcpDisConnectRealTime;
        }

        public void transToBundle(Bundle data) {
            data.putLong("vpush_nat", this.vpushNat);
            data.putBoolean("is_frozen", this.isFrozen);
            if (this.disconnectErrorCode != 0) {
                data.putInt("error_code", this.disconnectErrorCode);
            }
            if (!TextUtils.isEmpty(this.tcpEstablishedTime)) {
                data.putString("tcp_established_time", this.tcpEstablishedTime);
                data.putLong("tcp_established_duration_s", (this.tcpDisConnectRealTime - this.tcpEstablishedRealTime) / 1000);
            }
            if (this.lastAlarmTime != -1) {
                data.putLong("last_alarm_time_s", (this.tcpDisConnectRealTime - this.lastAlarmTime) / 1000);
            }
            if (!TextUtils.isEmpty(this.networkSwitching)) {
                data.putString("network_switching", this.networkSwitching);
            }
            if (this.lastTcpDisConnectRealTime != -1 && this.lastTcpDisConnectRealTime < this.tcpEstablishedRealTime) {
                data.putLong("tcp_disconnect_duration_s", (this.tcpEstablishedRealTime - this.lastTcpDisConnectRealTime) / 1000);
            }
            if (this.isFrozen) {
                data.putLong("frozen_duration_s", (this.tcpDisConnectRealTime - this.frozenTime) / 1000);
            } else if (this.tcpDisConnectRealTime - this.unfrozenTime < 10000) {
                data.putLong("frozen_duration_s", (this.unfrozenTime - this.frozenTime) / 1000);
            }
        }

        public void reset() {
            this.lastTcpDisConnectRealTime = this.tcpDisConnectRealTime;
            this.tcpDisConnectRealTime = -1L;
            this.tcpEstablishedRealTime = -1L;
            this.tcpEstablishedTime = null;
            this.isFrozen = false;
            this.vpushNat = -1L;
            this.disconnectErrorCode = 0;
            this.lastAlarmTime = -1L;
            this.alarmAction = null;
            this.networkSwitching = null;
            this.frozenTime = 0L;
            this.unfrozenTime = 0L;
        }
    }
}
