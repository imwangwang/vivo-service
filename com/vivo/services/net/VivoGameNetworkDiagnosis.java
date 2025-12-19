package com.vivo.services.net;

import android.app.ActivityManager;
import android.app.IVivoProcessObserver;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.IGameNetworkLatencyInfoCallback;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkInfo;
import android.net.NetworkRequest;
import android.net.VivoNetworkConstants;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteCallbackList;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.ArraySet;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/* loaded from: classes.dex */
public class VivoGameNetworkDiagnosis extends Handler {
    private static final int BACKGROUND_ACTIVITY = 0;
    private static final long CHECK_MULTIPATH_NETWORK_STATS_DELAY_TIME = 3000;
    private static final String CLOSING_EXTRA_SUB_FEATURE = "vivo_game_cube_closing_extra_sub";
    private static final int DEFAULT_GAME_LATENCY = -1;
    private static final int DEFAULT_MAX_LATENCY = 999;
    private static final int DEFAULT_OPTIMIZE_TYPE = 0;
    private static final int DEFAULT_REVERSE_LATENCY = -1;
    private static final int EVENT_CELLULAR_STATUS_CHANGE = 1015;
    private static final int EVENT_CHECK_MULTIPATH_NETWORK_STATS = 1017;
    private static final int EVENT_CONNECTIVITY_CHANGED = 1018;
    private static final int EVENT_DEFAULT_NETWORK_STATUS_CHANGE = 1016;
    private static final int EVENT_DETECT_CALLBACK_DIED = 1006;
    private static final int EVENT_FOREGROUND_ACTIVITIES_CHANGED = 1012;
    private static final int EVENT_INVOKE_CALLBACK = 1010;
    private static final int EVENT_INVOKE_SGAME_CALLBACK = 1011;
    private static final int EVENT_LATENCY_CALLBACK_DIED = 1007;
    private static final int EVENT_NOTIFY_GAME_LATENCY = 1014;
    private static final int EVENT_NOTIFY_GAME_OPTIMIZE_DISABLED = 1005;
    private static final int EVENT_NOTIFY_GAME_OPTIMIZE_ENABLED = 1004;
    private static final int EVENT_PROCESS_DIED = 1013;
    private static final int EVENT_REGISTER_GAME_LATENCY_CALLBACK = 1002;
    private static final int EVENT_REQUEST_GAME_DETECT = 1000;
    private static final int EVENT_START_PING_TEST = 1008;
    private static final int EVENT_START_SGAME_PING_TEST = 1009;
    private static final int EVENT_TRIGGER_LATENCY_UPDATE = 1001;
    private static final int EVENT_UNREGISTER_GAME_LATENCY_CALLBACK = 1003;
    private static final int EVENT_WIFI_STATUS_CHANGE = 1019;
    private static final int FOREGROUND_ACTIVITY = 1;
    private static final String FORMAT = "(.*?time=)(.*?) ms.*";
    private static final String IQOO_PRODUCT_SERIALS = "IQOO";
    private static final long NETWORK_CALLBACK_DELAY_TIME = 1000;
    private static final long NETWORK_PING_DELAY_TIME = 5000;
    private static final String PING_TEST_ADDRESS = "ping.vivo.com.cn";
    private static final String SGAME_PKG_NAME = "com.tencent.tmgp.sgame";
    private static final int STATE_CONNECTED = 1;
    private static final int STATE_LOST = 0;
    private static final int SUPPORTED_OS_VERSION = 15;
    private static final String TAG = "GAME_DIAG";
    private static final int TIME_CONSUMING_QUEUE_CAPACITY = 128;
    private ConnectivityManager mCM;
    private ConnectivityManager.NetworkCallback mCellularCallback;
    private String mCellularInterfaceName;
    private int mCellularNetworkId;
    private Context mContext;
    private ArrayMap<String, Integer> mCycleGameLatencys;
    private ConnectivityManager.NetworkCallback mDefaultNetworkCallback;
    private int mDefaultNetworkId;
    private boolean mDualWifiConnectedState;
    private ArraySet<String> mForegroundApps;
    private ArrayMap<String, Integer> mGameLatencys;
    private final GameNetworkLatencyInfoCallback<IGameNetworkLatencyInfoCallback> mLatencyInfoCallbacks;
    private boolean mLatencyUpdate;
    private long mMobileNetworkBytes;
    private int mOldGameLatency;
    private int mOldSgameGameLatency;
    private ArrayMap<String, OptimizeInfo> mOptimizeInfos;
    private AtomicInteger mPingLatency;
    private ArrayMap<String, Bundle> mPkgInfos;
    private int mPointOptimizationMask;
    private IVivoProcessObserver mProcessObserver;
    private BroadcastReceiver mReceiver;
    private AtomicInteger mSgamePingLatency;
    private String mSgameServer;
    private int mSgameUid;
    private INetworkStatsSession mStatsSession;
    private boolean mUseGameLatency;
    private boolean mVpnConnected;
    private boolean mWifiGamingModeEnableState;
    private String mWifiInterfaceName;
    private ConnectivityManager.NetworkCallback mWifiNetworkCallback;
    private int mWifiNetworkId;
    private WifiManager mWm;
    private static final int CPU_COUNT = Runtime.getRuntime().availableProcessors();
    private static final int TIME_CONSUMING_CORE_POOL_SIZE = CPU_COUNT + 1;
    private static final int TIME_CONSUMING_MAX_POOL_SIZE = (CPU_COUNT * 2) + 1;
    private static final Long TIME_CONSUMING_KEEP_ALIVE_TIME = 1L;
    private static final ThreadPoolExecutor sTimeConsumingExecutor = new ThreadPoolExecutor(TIME_CONSUMING_CORE_POOL_SIZE, TIME_CONSUMING_MAX_POOL_SIZE, TIME_CONSUMING_KEEP_ALIVE_TIME.longValue(), TimeUnit.SECONDS, new ArrayBlockingQueue(128), new ThreadPoolExecutor.CallerRunsPolicy());

    private class GameNetworkLatencyInfoCallback<T extends IInterface> extends RemoteCallbackList<T> {
        private GameNetworkLatencyInfoCallback() {
        }

        @Override // android.os.RemoteCallbackList
        public void onCallbackDied(T callback, Object cookie) {
            VivoGameNetworkDiagnosis.this.sendEmptyMessage(1007);
        }
    }

    public VivoGameNetworkDiagnosis(Context context, Looper looper) {
        super(looper);
        this.mLatencyUpdate = false;
        this.mPkgInfos = new ArrayMap<>();
        this.mPingLatency = new AtomicInteger(0);
        this.mSgamePingLatency = new AtomicInteger(0);
        this.mGameLatencys = new ArrayMap<>();
        this.mCycleGameLatencys = new ArrayMap<>();
        this.mOptimizeInfos = new ArrayMap<>();
        this.mOldGameLatency = -1;
        this.mOldSgameGameLatency = -1;
        this.mSgameUid = -1;
        this.mUseGameLatency = false;
        this.mMobileNetworkBytes = 0L;
        this.mForegroundApps = new ArraySet<>();
        this.mDefaultNetworkId = -1;
        this.mCellularNetworkId = -1;
        this.mCellularInterfaceName = "";
        this.mPointOptimizationMask = 0;
        this.mVpnConnected = false;
        this.mSgameServer = "";
        this.mWifiGamingModeEnableState = false;
        this.mDualWifiConnectedState = false;
        this.mWifiNetworkId = -1;
        this.mWifiInterfaceName = "";
        this.mLatencyInfoCallbacks = new GameNetworkLatencyInfoCallback<>();
        this.mReceiver = new BroadcastReceiver() { // from class: com.vivo.services.net.VivoGameNetworkDiagnosis.1
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                char c;
                if (intent == null) {
                }
                String action = intent.getAction();
                switch (action.hashCode()) {
                    case -1172645946:
                        if (action.equals("android.net.conn.CONNECTIVITY_CHANGE")) {
                            c = 0;
                            break;
                        }
                    default:
                        c = 65535;
                        break;
                }
                switch (c) {
                    case 0:
                        VivoGameNetworkDiagnosis.log("CONNECTIVITY_CHANGE:" + intent.getExtra("networkInfo"));
                        VivoGameNetworkDiagnosis.this.sendMessage(VivoGameNetworkDiagnosis.this.obtainMessage(1018, intent.getExtra("networkInfo")));
                        break;
                }
            }
        };
        this.mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.net.VivoGameNetworkDiagnosis.2
            public void onForegroundActivitiesChanged(int i, int i2, boolean z, String str, String str2, ComponentName componentName) {
                VivoGameNetworkDiagnosis.this.sendMessage(VivoGameNetworkDiagnosis.this.obtainMessage(1012, z ? 1 : 0, i2, str));
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
                if (!TextUtils.equals(packageName, processName)) {
                    VivoGameNetworkDiagnosis.log("onProcessDied packageName = " + packageName + ", processName = " + processName);
                } else {
                    VivoGameNetworkDiagnosis.this.sendMessage(VivoGameNetworkDiagnosis.this.obtainMessage(1013, pid, uid, packageName));
                }
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            }
        };
        this.mCellularCallback = new ConnectivityManager.NetworkCallback() { // from class: com.vivo.services.net.VivoGameNetworkDiagnosis.3
            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onAvailable(Network network) {
                LinkProperties linkProperties;
                if (VivoGameNetworkDiagnosis.this.mCM != null && (linkProperties = VivoGameNetworkDiagnosis.this.mCM.getLinkProperties(network)) != null) {
                    String interfaceName = linkProperties.getInterfaceName();
                    VivoGameNetworkDiagnosis.this.sendMessage(VivoGameNetworkDiagnosis.this.obtainMessage(1015, 1, network.getNetId(), interfaceName));
                }
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLost(Network network) {
                VivoGameNetworkDiagnosis.this.sendMessage(VivoGameNetworkDiagnosis.this.obtainMessage(1015, 0, network.getNetId()));
            }
        };
        this.mDefaultNetworkCallback = new ConnectivityManager.NetworkCallback() { // from class: com.vivo.services.net.VivoGameNetworkDiagnosis.4
            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onAvailable(Network network) {
                VivoGameNetworkDiagnosis.this.sendMessage(VivoGameNetworkDiagnosis.this.obtainMessage(1016, 1, network.getNetId()));
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLost(Network network) {
                VivoGameNetworkDiagnosis.this.sendMessage(VivoGameNetworkDiagnosis.this.obtainMessage(1016, 0, network.getNetId()));
            }
        };
        this.mWifiNetworkCallback = new ConnectivityManager.NetworkCallback() { // from class: com.vivo.services.net.VivoGameNetworkDiagnosis.5
            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onAvailable(Network network) {
                LinkProperties linkProperties;
                if (VivoGameNetworkDiagnosis.this.mCM != null && (linkProperties = VivoGameNetworkDiagnosis.this.mCM.getLinkProperties(network)) != null) {
                    String interfaceName = linkProperties.getInterfaceName();
                    VivoGameNetworkDiagnosis.this.sendMessage(VivoGameNetworkDiagnosis.this.obtainMessage(1019, 1, network.getNetId(), interfaceName));
                }
            }

            @Override // android.net.ConnectivityManager.NetworkCallback
            public void onLost(Network network) {
                VivoGameNetworkDiagnosis.this.sendMessage(VivoGameNetworkDiagnosis.this.obtainMessage(1019, 0, network.getNetId()));
            }
        };
        this.mContext = context;
        this.mPointOptimizationMask = getPointOptimizationMask();
        IntentFilter filter = new IntentFilter();
        filter.addAction("android.net.conn.CONNECTIVITY_CHANGE");
        this.mContext.registerReceiver(this.mReceiver, filter, 2);
    }

    private class OptimizeInfo {
        int optimizeType;
        int reverseLatency;

        private OptimizeInfo() {
        }
    }

    private class GameInfo {
        int latency;
        int networkType;
        String pkg;
        String serverIp;

        public GameInfo(String pkg, int latency, int networkType, String serverIp) {
            this.pkg = pkg;
            this.latency = latency;
            this.networkType = networkType;
            this.serverIp = serverIp;
        }
    }

    private int getPointOptimizationMask() {
        int mask = 0;
        Iterator it = VivoNetworkConstants.sPointOptimization.iterator();
        while (it.hasNext()) {
            int optimization = ((Integer) it.next()).intValue();
            mask |= optimization;
        }
        return mask;
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) throws Throwable {
        switch (msg.what) {
            case 1001:
                handleTriggerLatencyUpdate((String) msg.obj, msg.arg1 == 1);
                break;
            case 1002:
                handleRegisterGameLatencyCallback((IGameNetworkLatencyInfoCallback) msg.obj);
                break;
            case 1003:
                handleUnregisterGameLatencyCallback((IGameNetworkLatencyInfoCallback) msg.obj);
                break;
            case 1004:
                handleNotifyNetworkOptimizeEnabled(msg.arg1, msg.arg2, (String) msg.obj);
                break;
            case 1005:
                handleNotifyNetworkOptimizeDisabled(msg.arg1, msg.arg2, (String) msg.obj);
                break;
            case 1007:
                handleLatencyCallbackDied();
                break;
            case 1008:
                handleStartPingTest();
                break;
            case 1009:
                handleStartSgamePingTest();
                break;
            case 1010:
                handleInvokeCallback();
                break;
            case 1011:
                handleInvokeSgameCallback();
                break;
            case 1012:
                handleForegroundActivitiesChanged(msg.arg1 == 1, msg.arg2, (String) msg.obj);
                break;
            case 1013:
                handleProcessDied(msg.arg1, msg.arg2, (String) msg.obj);
                break;
            case 1014:
                handleNotifyGameLatency((GameInfo) msg.obj);
                break;
            case 1015:
                handleCellularNetworkChanged(msg);
                break;
            case 1016:
                handleDefaultNetworkChanged(msg.arg1, msg.arg2);
                break;
            case 1017:
                handleCheckMultipathNetworkStats(((Boolean) msg.obj).booleanValue());
                break;
            case 1018:
                handleConnectivityChanged(msg);
                break;
            case 1019:
                handleWifiNetworkChanged(msg);
                break;
        }
    }

    private void handleTriggerLatencyUpdate(String pkg, boolean isPeriodLatencyEnable) {
        if (isPeriodLatencyEnable) {
            if (!this.mPkgInfos.containsKey(pkg)) {
                Bundle data = new Bundle();
                Random random = new Random();
                data.putLong("pingLatency", random.nextLong(100L));
                data.putString("pkg", pkg);
                this.mPkgInfos.put(pkg, data);
                this.mGameLatencys.put(pkg, -1);
                this.mCycleGameLatencys.put(pkg, -1);
                registerNetworkCallback();
            }
        } else if (this.mPkgInfos.containsKey(pkg)) {
            this.mPkgInfos.remove(pkg);
            this.mGameLatencys.remove(pkg);
            this.mCycleGameLatencys.remove(pkg);
        }
        if (TextUtils.equals("com.tencent.tmgp.sgame", pkg)) {
            if (isPeriodLatencyEnable) {
                startUpdate(pkg);
                return;
            } else {
                stopUpdate(pkg);
                sendMessage(obtainMessage(1017, false));
                return;
            }
        }
        if (!this.mLatencyUpdate && ((!this.mPkgInfos.containsKey("com.tencent.tmgp.sgame") && this.mPkgInfos.size() > 0) || (this.mPkgInfos.containsKey("com.tencent.tmgp.sgame") && this.mPkgInfos.size() > 1))) {
            startUpdate(pkg);
            return;
        }
        if (this.mLatencyUpdate && ((!this.mPkgInfos.containsKey("com.tencent.tmgp.sgame") && this.mPkgInfos.size() == 0) || (this.mPkgInfos.containsKey("com.tencent.tmgp.sgame") && this.mPkgInfos.size() == 1))) {
            stopUpdate(pkg);
        } else if (isPeriodLatencyEnable && this.mLatencyUpdate && this.mPkgInfos.size() > 0) {
            log("restart ping");
            startUpdate(pkg);
        }
    }

    private void registerNetworkCallback() {
        if (this.mCM == null) {
            this.mCM = (ConnectivityManager) this.mContext.getSystemService("connectivity");
            this.mCM.registerSystemDefaultNetworkCallback(this.mDefaultNetworkCallback, this);
            NetworkRequest.Builder cellularBuild = new NetworkRequest.Builder();
            cellularBuild.addTransportType(0);
            cellularBuild.addCapability(12);
            NetworkRequest cellularRequest = cellularBuild.build();
            this.mCM.registerNetworkCallback(cellularRequest, this.mCellularCallback, this);
            NetworkRequest.Builder wifiBuilder = new NetworkRequest.Builder();
            wifiBuilder.addTransportType(1);
            wifiBuilder.addCapability(12);
            NetworkRequest wifiRequest = wifiBuilder.build();
            this.mCM.registerNetworkCallback(wifiRequest, this.mWifiNetworkCallback, this);
        }
    }

    private void unregisterNetworkCallback() {
        if (this.mCM != null) {
            this.mCM.unregisterNetworkCallback(this.mDefaultNetworkCallback);
            this.mCM.unregisterNetworkCallback(this.mCellularCallback);
            this.mCM.unregisterNetworkCallback(this.mWifiNetworkCallback);
            this.mCM = null;
            this.mCellularNetworkId = -1;
            this.mDefaultNetworkId = -1;
            this.mWifiInterfaceName = "";
            this.mWifiNetworkId = -1;
        }
    }

    private void startUpdate(String pkg) {
        log("startUpdate");
        if (TextUtils.equals("com.tencent.tmgp.sgame", pkg)) {
            removeMessages(1009);
            sendEmptyMessage(1009);
        } else {
            this.mLatencyUpdate = true;
            removeMessages(1008);
            sendEmptyMessage(1008);
        }
    }

    private void stopUpdate(String pkg) {
        log("stopUpdate");
        if (TextUtils.equals("com.tencent.tmgp.sgame", pkg)) {
            removeMessages(1009);
        } else {
            this.mLatencyUpdate = false;
            removeMessages(1008);
        }
    }

    private void handleRegisterGameLatencyCallback(IGameNetworkLatencyInfoCallback callback) {
        this.mLatencyInfoCallbacks.register(callback);
        this.mLatencyInfoCallbacks.getRegisteredCallbackCount();
    }

    private void handleUnregisterGameLatencyCallback(IGameNetworkLatencyInfoCallback callback) {
        try {
            this.mLatencyInfoCallbacks.unregister(callback);
        } catch (Exception e) {
            loge("handleUnregisterGameLatencyCallback e = " + e);
        }
        if (this.mLatencyInfoCallbacks.getRegisteredCallbackCount() == 0) {
            log("stop ping test due to no callback.");
            removeMessages(1008);
            removeMessages(1009);
        }
    }

    private void handleNotifyNetworkOptimizeEnabled(int optimizeType, int reverseLatency, String pkg) {
        if (this.mOptimizeInfos.containsKey(pkg)) {
            OptimizeInfo info = this.mOptimizeInfos.get(pkg);
            info.optimizeType |= optimizeType;
            info.reverseLatency = reverseLatency;
        } else {
            OptimizeInfo info2 = new OptimizeInfo();
            info2.optimizeType |= optimizeType;
            info2.reverseLatency = reverseLatency;
            this.mOptimizeInfos.put(pkg, info2);
        }
    }

    private void handleNotifyNetworkOptimizeDisabled(int optimizeType, int reverseLatency, String pkg) {
        if (this.mOptimizeInfos.containsKey(pkg)) {
            OptimizeInfo info = this.mOptimizeInfos.get(pkg);
            info.optimizeType &= ~optimizeType;
            info.reverseLatency = reverseLatency;
            if (info.optimizeType == 0) {
                this.mOptimizeInfos.remove(pkg);
            }
        }
    }

    private void handleLatencyCallbackDied() {
        if (this.mLatencyInfoCallbacks.getRegisteredCallbackCount() == 0) {
            log("stop ping test due to client died.");
            removeMessages(1008);
            removeMessages(1009);
        }
    }

    private void handleStartPingTest() {
        sTimeConsumingExecutor.execute(new Runnable() { // from class: com.vivo.services.net.VivoGameNetworkDiagnosis.6
            @Override // java.lang.Runnable
            public void run() throws IOException {
                VivoGameNetworkDiagnosis.this.sendEmptyMessageDelayed(1010, 1000L);
                String fixIfaceNameCmd = "";
                if (VivoGameNetworkDiagnosis.this.mVpnConnected) {
                    if (VivoGameNetworkDiagnosis.this.isWifiNetworkActive() && !TextUtils.isEmpty(VivoGameNetworkDiagnosis.this.mWifiInterfaceName)) {
                        fixIfaceNameCmd = "-I " + VivoGameNetworkDiagnosis.this.mWifiInterfaceName + " ";
                    } else if (VivoGameNetworkDiagnosis.this.isCellNetworkActive() && !TextUtils.isEmpty(VivoGameNetworkDiagnosis.this.mCellularInterfaceName)) {
                        fixIfaceNameCmd = "-I " + VivoGameNetworkDiagnosis.this.mCellularInterfaceName + " ";
                    }
                }
                String cmd = "ping " + fixIfaceNameCmd + "-c 1 -W 1 " + VivoGameNetworkDiagnosis.PING_TEST_ADDRESS;
                String result = VivoGameNetworkDiagnosis.this.execCommand(cmd);
                VivoGameNetworkDiagnosis.this.mPingLatency.set(VivoGameNetworkDiagnosis.this.getPingDelay(VivoGameNetworkDiagnosis.FORMAT, result));
            }
        });
        sendEmptyMessageDelayed(1008, 5000L);
    }

    private void handleStartSgamePingTest() {
        sTimeConsumingExecutor.execute(new Runnable() { // from class: com.vivo.services.net.VivoGameNetworkDiagnosis.7
            @Override // java.lang.Runnable
            public void run() throws IOException {
                VivoGameNetworkDiagnosis.this.sendEmptyMessageDelayed(1011, 1000L);
                String fixIfaceNameCmd = "";
                if (VivoGameNetworkDiagnosis.this.mVpnConnected) {
                    if (VivoGameNetworkDiagnosis.this.isWifiNetworkActive() && !TextUtils.isEmpty(VivoGameNetworkDiagnosis.this.mWifiInterfaceName)) {
                        fixIfaceNameCmd = "-I " + VivoGameNetworkDiagnosis.this.mWifiInterfaceName + " ";
                    } else if (VivoGameNetworkDiagnosis.this.isCellNetworkActive() && !TextUtils.isEmpty(VivoGameNetworkDiagnosis.this.mCellularInterfaceName)) {
                        fixIfaceNameCmd = "-I " + VivoGameNetworkDiagnosis.this.mCellularInterfaceName + " ";
                    }
                }
                String pingAddress = TextUtils.isEmpty(VivoGameNetworkDiagnosis.this.mSgameServer) ? VivoGameNetworkDiagnosis.PING_TEST_ADDRESS : VivoGameNetworkDiagnosis.this.mSgameServer;
                String cmd = "ping " + fixIfaceNameCmd + "-c 1 -W 1 " + pingAddress;
                String result = VivoGameNetworkDiagnosis.this.execCommand(cmd);
                VivoGameNetworkDiagnosis.this.mSgamePingLatency.set(VivoGameNetworkDiagnosis.this.getPingDelay(VivoGameNetworkDiagnosis.FORMAT, result));
            }
        });
        sendEmptyMessageDelayed(1009, 5000L);
    }

    /* JADX WARN: Removed duplicated region for block: B:25:0x0095 A[Catch: all -> 0x0089, Exception -> 0x008e, TryCatch #6 {Exception -> 0x008e, all -> 0x0089, blocks: (B:16:0x0053, B:18:0x0065, B:19:0x0077, B:25:0x0095, B:27:0x0099, B:28:0x009e, B:31:0x00bb), top: B:71:0x0053 }] */
    /* JADX WARN: Removed duplicated region for block: B:35:0x00c2  */
    /* JADX WARN: Removed duplicated region for block: B:42:0x0114 A[Catch: Exception -> 0x0111, all -> 0x01b7, TryCatch #2 {all -> 0x01b7, blocks: (B:39:0x00ef, B:49:0x0130, B:51:0x016d, B:42:0x0114, B:44:0x011e, B:45:0x0123, B:47:0x0127, B:48:0x012c, B:62:0x019e), top: B:68:0x000a }] */
    /* JADX WARN: Removed duplicated region for block: B:51:0x016d A[Catch: Exception -> 0x0111, all -> 0x01b7, TRY_LEAVE, TryCatch #2 {all -> 0x01b7, blocks: (B:39:0x00ef, B:49:0x0130, B:51:0x016d, B:42:0x0114, B:44:0x011e, B:45:0x0123, B:47:0x0127, B:48:0x012c, B:62:0x019e), top: B:68:0x000a }] */
    /* JADX WARN: Removed duplicated region for block: B:69:0x00ef A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void handleInvokeCallback() throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 446
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.net.VivoGameNetworkDiagnosis.handleInvokeCallback():void");
    }

    private void handleInvokeSgameCallback() {
        int n = this.mLatencyInfoCallbacks.beginBroadcast();
        try {
            try {
                Bundle data = this.mPkgInfos.get("com.tencent.tmgp.sgame");
                if (data != null) {
                    long updateTs = SystemClock.elapsedRealtime();
                    int pingLatency = this.mSgamePingLatency.get();
                    int gameLatency = -1;
                    if (this.mCycleGameLatencys.containsKey("com.tencent.tmgp.sgame")) {
                        gameLatency = this.mCycleGameLatencys.get("com.tencent.tmgp.sgame").intValue() == -1 ? this.mGameLatencys.get("com.tencent.tmgp.sgame").intValue() : this.mCycleGameLatencys.get("com.tencent.tmgp.sgame").intValue();
                    }
                    if (gameLatency != -1) {
                        if (this.mOldSgameGameLatency == gameLatency) {
                            int latency = gameLatency;
                            gameLatency = getRandomLatency(gameLatency);
                            log("handleInvokeSgameCallback latency:" + latency + ", gameLatency = " + gameLatency);
                        }
                        this.mOldSgameGameLatency = gameLatency;
                    }
                    this.mCycleGameLatencys.put("com.tencent.tmgp.sgame", -1);
                    int maxLatencyTh = getMaxLatencyTh("com.tencent.tmgp.sgame");
                    if (this.mUseGameLatency && gameLatency != -1) {
                        pingLatency = gameLatency;
                    } else if (pingLatency == -1 && this.mDefaultNetworkId != -1) {
                        pingLatency = maxLatencyTh;
                    }
                    if (pingLatency > maxLatencyTh) {
                        pingLatency = maxLatencyTh;
                    }
                    data.putInt("pingLatency", getAdjustedLatency("com.tencent.tmgp.sgame", pingLatency));
                    data.putInt("gameLatency", getAdjustedLatency("com.tencent.tmgp.sgame", gameLatency));
                    data.putLong("updateTs", updateTs);
                    if (this.mOptimizeInfos.containsKey("com.tencent.tmgp.sgame")) {
                        OptimizeInfo info = this.mOptimizeInfos.get("com.tencent.tmgp.sgame");
                        data.putInt("reverseLatency", info.reverseLatency);
                        data.putInt("optimizeType", convertToExportOptimizeType(info.optimizeType, true));
                        resetOptimizeInfo(info);
                    } else {
                        data.putInt("reverseLatency", -1);
                        if (this.mVpnConnected) {
                            data.putInt("optimizeType", 4);
                        } else if (this.mDualWifiConnectedState) {
                            data.putInt("optimizeType", 2);
                        } else {
                            data.putInt("optimizeType", 0);
                        }
                    }
                    data.putInt("maxLatencyTh", maxLatencyTh);
                    data.putInt("latencyLevel", getLatencyLevel("com.tencent.tmgp.sgame", gameLatency, pingLatency));
                    log("handleInvokeSgameCallback:" + data);
                    for (int i = 0; i < n; i++) {
                        IGameNetworkLatencyInfoCallback callback = this.mLatencyInfoCallbacks.getBroadcastItem(i);
                        if (callback != null) {
                            callback.onGameLatencyInfoChange(data);
                        }
                    }
                }
            } catch (Exception e) {
                loge("handleInvokeSgameCallback e: " + e);
            }
        } finally {
            this.mLatencyInfoCallbacks.finishBroadcast();
        }
    }

    private void handleForegroundActivitiesChanged(boolean foreground, int uid, String pkg) {
        log("handleForegroundActivitiesChanged pkg = " + pkg + ", uid = " + uid + ", foreground = " + foreground);
        if (foreground) {
            if (!this.mForegroundApps.contains(pkg)) {
                this.mForegroundApps.add(pkg);
            }
        } else if (this.mForegroundApps.contains(pkg)) {
            this.mForegroundApps.remove(pkg);
        }
    }

    private void handleProcessDied(int pid, int uid, String pkg) {
        if (this.mForegroundApps.contains(pkg)) {
            this.mForegroundApps.remove(pkg);
        }
    }

    private void handleNotifyGameLatency(GameInfo info) {
        this.mGameLatencys.put(info.pkg, Integer.valueOf(info.latency));
        if (this.mCycleGameLatencys.containsKey(info.pkg)) {
            if (this.mCycleGameLatencys.get(info.pkg).intValue() == -1 || this.mCycleGameLatencys.get(info.pkg).intValue() < info.latency) {
                this.mCycleGameLatencys.put(info.pkg, Integer.valueOf(info.latency));
            }
            if (TextUtils.equals(info.pkg, "com.tencent.tmgp.sgame")) {
                this.mSgameServer = info.serverIp;
            }
        }
    }

    private void handleCellularNetworkChanged(Message msg) {
        if (msg.arg1 == 1) {
            if (this.mCellularNetworkId != msg.arg2) {
                this.mCellularNetworkId = msg.arg2;
                this.mCellularInterfaceName = (String) msg.obj;
                if (this.mDefaultNetworkId != -1 && this.mDefaultNetworkId != this.mCellularNetworkId) {
                    handleCheckMultipathNetworkStats(true);
                    return;
                }
                return;
            }
            return;
        }
        if (this.mCellularNetworkId != -1) {
            this.mCellularNetworkId = -1;
            this.mCellularInterfaceName = "";
            handleCheckMultipathNetworkStats(false);
        }
    }

    private void handleWifiNetworkChanged(Message msg) {
        if (msg.arg1 == 1) {
            if (this.mWifiNetworkId != msg.arg2) {
                this.mWifiNetworkId = msg.arg2;
                this.mWifiInterfaceName = (String) msg.obj;
                return;
            }
            return;
        }
        if (this.mWifiNetworkId == msg.arg2) {
            this.mWifiNetworkId = -1;
            this.mWifiInterfaceName = "";
        }
    }

    private int getAdjustedLatency(String pkg, int latency) {
        VivoNetworkConstants.LatencyThresholdInfo thresholdInfo = (VivoNetworkConstants.LatencyThresholdInfo) VivoNetworkConstants.sLatencyThresholdInfo.get(pkg);
        if (thresholdInfo != null && latency > thresholdInfo.mLatencyThresholdMax) {
            return thresholdInfo.mLatencyThresholdMax;
        }
        return latency;
    }

    private int getLatencyLevel(String pkg, int gameLatency, int pingLatency) {
        int latency = gameLatency >= 300 ? gameLatency : pingLatency;
        VivoNetworkConstants.LatencyThresholdInfo thresholdInfo = (VivoNetworkConstants.LatencyThresholdInfo) VivoNetworkConstants.sLatencyThresholdInfo.get(pkg);
        if (thresholdInfo != null) {
            if (latency < thresholdInfo.mLatencyThreshold1 && latency >= 0) {
                return 1;
            }
            if (latency >= thresholdInfo.mLatencyThreshold1 && latency < thresholdInfo.mLatencyThreshold2) {
                return 2;
            }
            return 3;
        }
        return 0;
    }

    private int getMaxLatencyTh(String pkg) {
        VivoNetworkConstants.LatencyThresholdInfo thresholdInfo = (VivoNetworkConstants.LatencyThresholdInfo) VivoNetworkConstants.sLatencyThresholdInfo.get(pkg);
        if (thresholdInfo != null) {
            return thresholdInfo.mLatencyThresholdMax;
        }
        return 999;
    }

    private int convertToExportOptimizeType(int optimizeType, boolean isSgame) {
        if (this.mVpnConnected) {
            if ((this.mPointOptimizationMask & optimizeType) == 0) {
                return 4;
            }
            return 5;
        }
        if (isSgame && this.mDualWifiConnectedState) {
            if ((this.mPointOptimizationMask & optimizeType) == 0) {
                return 3;
            }
            return 2;
        }
        if ((this.mPointOptimizationMask & optimizeType) != 0) {
            return 1;
        }
        return 0;
    }

    private void resetOptimizeInfo(OptimizeInfo info) {
        info.reverseLatency = -1;
        info.optimizeType &= ~this.mPointOptimizationMask;
    }

    private void handleDefaultNetworkChanged(int state, int netId) {
        if (state != 1) {
            if (this.mDefaultNetworkId != -1) {
                this.mDefaultNetworkId = -1;
                handleCheckMultipathNetworkStats(false);
                return;
            }
            return;
        }
        if (this.mDefaultNetworkId != netId) {
            this.mDefaultNetworkId = netId;
            if (this.mCellularNetworkId != -1 && this.mDefaultNetworkId != this.mCellularNetworkId) {
                handleCheckMultipathNetworkStats(true);
            }
        }
    }

    private void handleCheckMultipathNetworkStats(boolean start) {
        if (start) {
            startCheckMultipathNetworkStats();
        } else {
            stopCheckMultipathNetworkStats();
        }
    }

    private void handleConnectivityChanged(Message msg) {
        if (msg.obj != null) {
            NetworkInfo networkInfo = (NetworkInfo) msg.obj;
            if (networkInfo.getType() == 17) {
                if (networkInfo.getState() == NetworkInfo.State.CONNECTED) {
                    this.mVpnConnected = true;
                } else {
                    this.mVpnConnected = false;
                }
            }
        }
    }

    private void startCheckMultipathNetworkStats() {
        if (this.mPkgInfos.containsKey("com.tencent.tmgp.sgame")) {
            if (this.mSgameUid == -1) {
                this.mSgameUid = getUidByPackageName(this.mContext, "com.tencent.tmgp.sgame");
            }
            long preBytes = this.mMobileNetworkBytes;
            this.mMobileNetworkBytes = getTotalBytes(this.mSgameUid);
            if (this.mMobileNetworkBytes > preBytes && preBytes != 0) {
                this.mUseGameLatency = true;
            } else {
                this.mUseGameLatency = false;
            }
            log("startCheckMultipathNetworkStats mSgameUid:" + this.mSgameUid + ", total:" + this.mMobileNetworkBytes + ", mUseGameLatency:" + this.mUseGameLatency);
            sendMessageDelayed(obtainMessage(1017, true), CHECK_MULTIPATH_NETWORK_STATS_DELAY_TIME);
        }
    }

    private void stopCheckMultipathNetworkStats() {
        this.mSgameUid = -1;
        this.mMobileNetworkBytes = 0L;
        this.mUseGameLatency = false;
        removeMessages(1017);
    }

    private int getUidByPackageName(Context context, String packageName) throws PackageManager.NameNotFoundException {
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo appInfo = pm.getApplicationInfo(packageName, 0);
            if (appInfo == null) {
                return -1;
            }
            int uid = appInfo.uid;
            return uid;
        } catch (PackageManager.NameNotFoundException e) {
            loge("getUidByPackageName e:" + e);
            return -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Object invokeStaticMethod(String className, String methodName, Class<?>[] parameterTypes, Object... args) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        try {
            Class<?> ownerClass = Class.forName(className);
            Method method = ownerClass.getDeclaredMethod(methodName, parameterTypes);
            method.setAccessible(true);
            Object obj = method.invoke(null, args);
            return obj;
        } catch (Exception e) {
            loge("invokeStaticMethod class: " + className + " method: " + methodName + " exception " + e);
            return null;
        }
    }

    private static class INetworkStatsService {
        public static final String TARGET_CLASS = "android.net.INetworkStatsService$Stub";
        public final Object mTarget;

        public INetworkStatsService(Object target) {
            this.mTarget = target;
        }

        public void forceUpdate() throws NoSuchMethodException, SecurityException {
            VivoGameNetworkDiagnosis.invokeMethod(this.mTarget, "forceUpdate", new Object[0]);
        }

        public Object openSession() {
            return VivoGameNetworkDiagnosis.invokeMethod(this.mTarget, "openSession", new Object[0]);
        }

        public static class Stub {
            public static INetworkStatsService asInterface(IBinder service) {
                return new INetworkStatsService(VivoGameNetworkDiagnosis.invokeStaticMethod(INetworkStatsService.TARGET_CLASS, "asInterface", new Class[]{IBinder.class}, service));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Object invokeMethod(Object owner, String methodName, Object... args) throws NoSuchMethodException, SecurityException {
        try {
            Class<?> ownerClass = owner.getClass();
            Class<?>[] argsClass = new Class[args.length];
            int j = args.length;
            for (int i = 0; i < j; i++) {
                if (args[i].getClass() == Integer.class) {
                    argsClass[i] = Integer.TYPE;
                } else if (args[i].getClass() == Float.class) {
                    argsClass[i] = Float.TYPE;
                } else if (args[i].getClass() == Double.class) {
                    argsClass[i] = Double.TYPE;
                } else if (args[i].getClass() == Long.class) {
                    argsClass[i] = Long.TYPE;
                } else if (args[i].getClass() == Boolean.class) {
                    argsClass[i] = Boolean.TYPE;
                } else {
                    argsClass[i] = args[i].getClass();
                }
            }
            Method method = ownerClass.getDeclaredMethod(methodName, argsClass);
            method.setAccessible(true);
            return method.invoke(owner, args);
        } catch (Exception e) {
            loge("invokeMethod " + methodName + " exception " + e);
            return null;
        }
    }

    private static class INetworkStatsSession {
        private static final String TARGET_CLASS = "android.net.INetworkStatsSession";
        private final Object mTarget;

        public INetworkStatsSession(Object target) {
            this.mTarget = target;
        }

        public Object getTotalBytes(String iface, int uid) {
            return VivoGameNetworkDiagnosis.invokeMethod(this.mTarget, "getTotalBytes", iface, Integer.valueOf(uid));
        }
    }

    private long getTotalBytes(int uid) {
        try {
            if (this.mStatsSession == null) {
                INetworkStatsService statsService = INetworkStatsService.Stub.asInterface(ServiceManager.getService("netstats"));
                this.mStatsSession = new INetworkStatsSession(statsService.openSession());
            }
            if (this.mStatsSession == null) {
                return 0L;
            }
            long bytes = ((Long) this.mStatsSession.getTotalBytes(this.mCellularInterfaceName, uid)).longValue();
            return bytes;
        } catch (Exception e) {
            loge("getTotalBytes e = " + e);
            return 0L;
        }
    }

    private int getRandomLatency(int gameLatency) {
        Random random = new Random();
        int randomFactor = random.nextInt(5) + 1;
        int latency = (random.nextInt(100) % 2 == 0 ? randomFactor : 0 - randomFactor) + gameLatency;
        return latency > 0 ? latency : gameLatency;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:17:0x005a -> B:37:0x0072). Please report as a decompilation issue!!! */
    public String execCommand(String command) throws IOException {
        BufferedReader in = null;
        StringBuffer result = new StringBuffer();
        try {
        } catch (Exception e) {
            loge(VLog.getStackTraceString(e));
        }
        try {
            try {
                Process proc = Runtime.getRuntime().exec(command);
                int status = proc.waitFor();
                if (status != 0) {
                    loge("execCommand exit value = " + proc.exitValue());
                }
                in = new BufferedReader(new InputStreamReader(proc.getInputStream()));
                while (true) {
                    String line = in.readLine();
                    if (line == null || line.equals("null")) {
                        break;
                    }
                    result.append(line);
                }
                in.close();
            } catch (Exception e2) {
                loge(VLog.getStackTraceString(e2));
                if (in != null) {
                    in.close();
                }
            }
            return result.toString();
        } catch (Throwable th) {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception e3) {
                    loge(VLog.getStackTraceString(e3));
                }
            }
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int getPingDelay(String pattern, String result) {
        int ret = -1;
        if (result == null) {
            ret = -1;
        } else {
            try {
                String delay = result.replaceAll(pattern, "$2");
                ret = string2Integer(delay, -1);
            } catch (Exception e) {
                loge(VLog.getStackTraceString(e));
            }
        }
        log("getPingDelay:" + ret);
        return ret;
    }

    private int string2Integer(String str, int def) {
        if (str == null) {
            return def;
        }
        try {
            Double value = Double.valueOf(Double.parseDouble(str));
            int ret = value.intValue();
            return ret;
        } catch (Exception e) {
            loge(VLog.getStackTraceString(e));
            return def;
        }
    }

    private void registerVivoProcessObserver() {
        try {
            ActivityManager.getService().registerVivoProcessObserver(this.mProcessObserver, 5);
        } catch (Exception e) {
            loge("error registerProcessObserver " + e);
        }
    }

    private void unregisterVivoProcessObserver() {
        try {
            ActivityManager.getService().unregisterVivoProcessObserver(this.mProcessObserver);
        } catch (Exception e) {
            loge("error unRegisterVivoProcessObserver " + e);
        }
    }

    private boolean isIQOO() {
        String localSerial = FtBuild.getProductSeries();
        return localSerial != null && localSerial.contains(IQOO_PRODUCT_SERIALS);
    }

    public void triggerGameNetworkLatencyUpdate(String str, boolean z) {
        log("triggerGameNetworkLatencyUpdate pkg = " + str + ", isPeriodLatencyEnable = " + z);
        sendMessage(obtainMessage(1001, z ? 1 : 0, 0, str));
    }

    public void registerGameNetworkInfoCallback(IGameNetworkLatencyInfoCallback callback) {
        log("registerGameNetworkInfoCallback");
        sendMessage(obtainMessage(1002, callback));
    }

    public void unregisterGameNetworkInfoCallback(IGameNetworkLatencyInfoCallback callback) {
        log("unregisterGameNetworkInfoCallback");
        sendMessage(obtainMessage(1003, callback));
    }

    public Bundle getGameLatencyInfo(String pkg) {
        Bundle data = this.mPkgInfos.get(pkg);
        return data == null ? new Bundle() : new Bundle(data);
    }

    public int getGameCurrentOptimization(String pkg) {
        OptimizeInfo info = this.mOptimizeInfos.get(pkg);
        if (info == null) {
            return 0;
        }
        return info.optimizeType;
    }

    public void notifyGameNetworkOptimize(String pkg, int optimizeType, boolean enabled, int reverseLatency) {
        log("notifyGameNetworkOptimize optimizeType = " + optimizeType + ", enabled = " + enabled + ", reverseLatency = " + reverseLatency);
        if (optimizeType == 65536) {
            this.mWifiGamingModeEnableState = enabled;
            return;
        }
        if (optimizeType == 4096) {
            this.mDualWifiConnectedState = enabled;
        } else if (enabled) {
            sendMessage(obtainMessage(1004, optimizeType, reverseLatency, pkg));
        } else {
            sendMessage(obtainMessage(1005, optimizeType, reverseLatency, pkg));
        }
    }

    public void notifyGameLatency(String pkg, int latency, int networkType, String serverIp) {
        log("notifyGameLatency pkg = " + pkg + ", reverseLatencylatency = " + latency + ", networkTYpe = " + networkType + ", serverIp = " + serverIp);
        sendMessage(obtainMessage(1014, new GameInfo(pkg, latency, networkType, serverIp)));
    }

    public boolean isGameCubeNetworkDisplaySupported() {
        try {
            String version = FtBuild.getOsVersion();
            boolean supported = Double.parseDouble(version) >= 15.0d;
            return supported;
        } catch (Exception e) {
            loge("isGameCubeNetworkDisplaySupported e:" + e);
            return false;
        }
    }

    public List<String> getSupportGameList(int type) {
        if (isGameCubeNetworkDisplaySupported() && type <= 2) {
            return new ArrayList(VivoNetworkConstants.sLatencyThresholdInfo.keySet());
        }
        return new ArrayList();
    }

    /* JADX WARN: Removed duplicated region for block: B:9:0x0017  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isClosingExtraSubSupported() {
        /*
            r6 = this;
            r0 = 0
            java.lang.String r1 = android.os.FtBuild.getOsVersion()     // Catch: java.lang.Exception -> L1a
            boolean r2 = r6.isOversea()     // Catch: java.lang.Exception -> L1a
            if (r2 != 0) goto L17
            double r2 = java.lang.Double.parseDouble(r1)     // Catch: java.lang.Exception -> L1a
            r4 = 4624633867356078080(0x402e000000000000, double:15.0)
            int r2 = (r2 > r4 ? 1 : (r2 == r4 ? 0 : -1))
            if (r2 < 0) goto L17
            r2 = 1
            goto L18
        L17:
            r2 = 0
        L18:
            r0 = r2
            goto L1b
        L1a:
            r1 = move-exception
        L1b:
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.net.VivoGameNetworkDiagnosis.isClosingExtraSubSupported():boolean");
    }

    private boolean isOversea() {
        return "yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String msg) {
        VLog.d(TAG, msg);
    }

    private static void loge(String msg) {
        VLog.e(TAG, msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:7:0x0019  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean isWifiNetworkActive() {
        /*
            r4 = this;
            android.content.Context r0 = r4.mContext
            java.lang.String r1 = "connectivity"
            java.lang.Object r0 = r0.getSystemService(r1)
            android.net.ConnectivityManager r0 = (android.net.ConnectivityManager) r0
            android.net.NetworkInfo r1 = r0.getActiveNetworkInfo()
            if (r1 == 0) goto L19
            int r2 = r1.getType()
            r3 = 1
            if (r2 != r3) goto L19
            goto L1a
        L19:
            r3 = 0
        L1a:
            r2 = r3
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.net.VivoGameNetworkDiagnosis.isWifiNetworkActive():boolean");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isCellNetworkActive() {
        ConnectivityManager cm = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        NetworkInfo activeNetworkInfo = cm.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.getType() == 0;
    }

    public boolean setWifiGamingMode(boolean enable) throws NoSuchMethodException, SecurityException {
        try {
            if (this.mWm == null) {
                this.mWm = (WifiManager) this.mContext.getSystemService("wifi");
            }
            log("setWifiGamingMode " + enable);
            Method setVivoGameingModeMethod = this.mWm.getClass().getMethod("setVivoGameingMode", Boolean.TYPE);
            return ((Boolean) setVivoGameingModeMethod.invoke(this.mWm, Boolean.valueOf(enable))).booleanValue();
        } catch (Exception e) {
            return false;
        }
    }
}
