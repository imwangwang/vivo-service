package com.android.server.net.watchlist.vivonetfuse;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.INetworkManagementEventObserver;
import android.net.Network;
import android.net.NetworkInfo;
import android.net.NetworkTemplate;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.INetworkManagementService;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.telephony.TelephonyManager;
import android.util.Log;
import com.android.server.net.BaseNetworkObserver;
import com.android.server.net.VivoNetworkStatsServiceWrapper;
import com.android.server.net.VivoNetworkStatsWrapper;
import com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudger1;
import com.android.server.net.watchlist.vivonetfuse.VivoAppStrategyJudgerBase;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetworkFuseTracker extends Handler {
    private static final boolean DBG = true;
    public static final int MSG_DNS_RESOLVE = 5000;
    public static final int MSG_NETFUSE_APPLY = 2000;
    public static final int MSG_NETFUSE_CONFIG_UPDATE = 3000;
    public static final int MSG_NETFUSE_RECOVERY = 2001;
    public static final int MSG_NETSTAT_ALERT = 1000;
    public static final int MSG_PACKAGE_CHANGE = 4000;
    public static final int MSG_UID_FORGROUND_STATE_CHANGE = 4001;
    private static final String TAG = "VivoNetworkFuseTracker";
    private static final boolean VDBG = Log.isLoggable(TAG, 2);
    private static VivoNetworkFuseTracker sInstance = null;
    private long lastAlertTime;
    private final INetworkManagementEventObserver mAlertObserver;
    List<String> mAppupgradeHostnames;
    HashMap<String, String[]> mAppupgradeHosttoIpMap;
    List<String> mAppupgradeIPaddresses;
    private ConnectivityManager mConnMgr;
    private Context mContext;
    List<VivoAppStrategyJudger1> mDefaultFuseStrategyApps;
    public boolean mIsInTest;
    private INetworkManagementService mNMService;
    private BroadcastReceiver mPackageReceiver;
    private TelephonyManager mTM;
    private final VivoNetworkFuseConfigurator mVivoNetworkFuseConfigurator;
    private final VivoNetworkFuseExecutor mVivoNetworkFuseExecutor;

    public static VivoNetworkFuseTracker make(Looper looper, Context context) {
        if (sInstance == null) {
            sInstance = new VivoNetworkFuseTracker(looper, context);
        }
        return sInstance;
    }

    public static VivoNetworkFuseTracker getInstance() {
        return sInstance;
    }

    private VivoNetworkFuseTracker(Looper looper, Context context) {
        super(looper);
        this.mIsInTest = false;
        this.mDefaultFuseStrategyApps = new ArrayList();
        this.lastAlertTime = 0L;
        this.mAppupgradeHostnames = new ArrayList();
        this.mAppupgradeHosttoIpMap = new HashMap<>();
        this.mAppupgradeIPaddresses = new ArrayList();
        this.mAlertObserver = new BaseNetworkObserver() { // from class: com.android.server.net.watchlist.vivonetfuse.VivoNetworkFuseTracker.1
            public void limitReached(String limitName, String iface) {
                if (VivoNetworkFuseTracker.VDBG) {
                    VSlog.d(VivoNetworkFuseTracker.TAG, "Global alert arrives: " + limitName + ", " + iface);
                }
                if (!iface.startsWith("wlan") && !iface.startsWith("eth") && !iface.startsWith("dun") && !iface.equalsIgnoreCase("lo") && "globalAlert".equals(limitName) && SystemClock.elapsedRealtime() - VivoNetworkFuseTracker.this.lastAlertTime >= 10000) {
                    VivoNetworkFuseTracker.this.sendEmptyMessage(1000);
                    VivoNetworkFuseTracker.this.lastAlertTime = SystemClock.elapsedRealtime();
                }
            }
        };
        this.mPackageReceiver = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetfuse.VivoNetworkFuseTracker.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                try {
                    String action = intent.getAction();
                    Bundle bundle = intent.getExtras();
                    String packageName = intent.getData().getSchemeSpecificPart();
                    if (VivoNetworkFuseTracker.VDBG) {
                        VSlog.d(VivoNetworkFuseTracker.TAG, "receive:" + intent.toString() + ", packageName = " + packageName);
                    }
                    if (!bundle.getBoolean("vhAction") && action == "android.intent.action.PACKAGE_ADDED") {
                        Message message = VivoNetworkFuseTracker.this.obtainMessage(4000);
                        message.obj = packageName;
                        message.sendToTarget();
                    }
                } catch (Exception e) {
                    VSlog.d(VivoNetworkFuseTracker.TAG, "got exception while receive broadcast: " + e.getMessage());
                }
            }
        };
        this.mContext = context;
        this.mVivoNetworkFuseConfigurator = new VivoNetworkFuseConfigurator(context, this);
        this.mVivoNetworkFuseExecutor = new VivoNetworkFuseExecutor(context);
        this.mTM = (TelephonyManager) this.mContext.getSystemService("phone");
        IntentFilter packageFilter = new IntentFilter();
        packageFilter.addAction("android.intent.action.PACKAGE_ADDED");
        packageFilter.addDataScheme("package");
        this.mContext.registerReceiverForAllUsers(this.mPackageReceiver, packageFilter, null, this, 2);
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) throws IllegalAccessException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException {
        VSlog.d(TAG, "handleMessage:" + msg.what);
        switch (msg.what) {
            case 1000:
                NetworkTemplate networkTemplate = new NetworkTemplate.Builder(1).build();
                long start = getTodayStart();
                VivoNetworkStatsWrapper todayNetworkStats = VivoNetworkStatsServiceWrapper.getInstance().getSummaryForAllUid(networkTemplate, start, Long.MAX_VALUE, true);
                if (VDBG) {
                    VSlog.d(TAG, todayNetworkStats.toString());
                }
                for (VivoAppStrategyJudger1 app : this.mDefaultFuseStrategyApps) {
                    app.startJudge(todayNetworkStats);
                }
                break;
            case 2000:
                VivoAppStrategyJudgerBase.ApplicationStrategy fuseApplicationStrategy = (VivoAppStrategyJudgerBase.ApplicationStrategy) msg.obj;
                int fuseUid = msg.arg1;
                this.mVivoNetworkFuseExecutor.execute(fuseApplicationStrategy, fuseUid);
                if (fuseApplicationStrategy.fuseDuration > 0) {
                    Message recoveryMessage = obtainMessage(2001);
                    recoveryMessage.obj = fuseApplicationStrategy;
                    recoveryMessage.arg1 = fuseUid;
                    sendMessageDelayed(recoveryMessage, fuseApplicationStrategy.fuseDuration * 60 * 60 * 1000);
                }
                VSlog.d(TAG, "set whitelist");
                this.mVivoNetworkFuseExecutor.setWhiteList(this.mAppupgradeIPaddresses);
                break;
            case 2001:
                VivoAppStrategyJudgerBase.ApplicationStrategy recoverApplicationStrategy = (VivoAppStrategyJudgerBase.ApplicationStrategy) msg.obj;
                int recoverUid = msg.arg1;
                this.mVivoNetworkFuseExecutor.removeFuseUid(recoverApplicationStrategy, recoverUid);
                break;
            case 3000:
                this.mVivoNetworkFuseExecutor.clearFuseUid();
                if (this.mVivoNetworkFuseConfigurator.getEnable()) {
                    try {
                        getNetworkManagementService().registerObserver(this.mAlertObserver);
                    } catch (Exception e) {
                        VSlog.d(TAG, "mAlertObserver register failed : " + e.getMessage());
                    }
                    if (this.mTM == null) {
                        this.mTM = (TelephonyManager) this.mContext.getSystemService("phone");
                    }
                    if (this.mConnMgr == null) {
                        this.mConnMgr = (ConnectivityManager) this.mContext.getSystemService("connectivity");
                    }
                    updateStrategy();
                } else {
                    VSlog.d(TAG, "netfuse config is not enable.");
                }
                if (SystemProperties.getBoolean("persist.vivo.netfuse.testenable", false)) {
                    this.mIsInTest = true;
                    this.mVivoNetworkFuseExecutor.setmIsInTest(true);
                    break;
                }
                break;
            case 4000:
                String packageName = null;
                try {
                    packageName = (String) msg.obj;
                } catch (Exception e2) {
                    VSlog.d(TAG, "MSG_PACKAGE_CHANGE: error prasing packageName: " + e2.getMessage());
                }
                if (packageName != null) {
                    onPackageAdd(packageName);
                    break;
                }
                break;
            case 4001:
                if (!this.mIsInTest || !SystemProperties.getBoolean("persist.vivo.netfuse.includeforground", false)) {
                    int uid = msg.arg1;
                    boolean forground = msg.arg2 != 0;
                    if (VDBG) {
                        VSlog.d(TAG, "uid : " + uid + " go to " + (forground ? "forground" : "background"));
                    }
                    this.mVivoNetworkFuseExecutor.uidToForground(uid, forground);
                    break;
                }
                break;
            case 5000:
                Bundle bundle = msg.getData();
                int netId = bundle.getInt("netId", 0);
                String hostname = bundle.getString("hostname");
                String[] ipAddresses = bundle.getStringArray("ipAddresses");
                int ipAddressesCount = bundle.getInt("ipAddressesCount", 0);
                onRecordDns(netId, hostname, ipAddresses, ipAddressesCount);
                break;
            default:
                VSlog.d(TAG, "unknown msg");
                break;
        }
    }

    private void updateStrategy() {
        this.mDefaultFuseStrategyApps.clear();
        List<VivoAppStrategyJudgerBase.ApplicationStrategy> newApplicationStrategyList = this.mVivoNetworkFuseConfigurator.getConfigList();
        for (VivoAppStrategyJudgerBase.ApplicationStrategy applicationStrategy : newApplicationStrategyList) {
            VSlog.d(TAG, "updateStrategy(): " + applicationStrategy);
            if (applicationStrategy.enabled && (applicationStrategy instanceof VivoAppStrategyJudger1.ApplicationStrategy1)) {
                this.mDefaultFuseStrategyApps.add(new VivoAppStrategyJudger1(this.mContext, this, (VivoAppStrategyJudger1.ApplicationStrategy1) applicationStrategy));
            }
        }
        this.mAppupgradeHostnames = this.mVivoNetworkFuseConfigurator.getAppUpgradeDomainList();
        VSlog.d(TAG, "app upgrade domains: " + this.mAppupgradeHostnames);
    }

    private INetworkManagementService getNetworkManagementService() {
        synchronized (this) {
            if (this.mNMService != null) {
                return this.mNMService;
            }
            IBinder b = ServiceManager.checkService("network_management");
            this.mNMService = INetworkManagementService.Stub.asInterface(b);
            return this.mNMService;
        }
    }

    public static long getTodayStart() {
        long now = System.currentTimeMillis();
        Date nowDate = new Date(now);
        nowDate.setHours(0);
        nowDate.setMinutes(0);
        nowDate.setSeconds(0);
        return nowDate.getTime();
    }

    private void onPackageAdd(String packageName) {
        for (VivoAppStrategyJudger1 app : this.mDefaultFuseStrategyApps) {
            if (app.getmStrategy().packagename.equalsIgnoreCase(packageName)) {
                VSlog.d(TAG, "onPackageAdd:" + packageName);
                this.mVivoNetworkFuseExecutor.removeFuseUid(app.getmStrategy(), app.getmUid());
                app.onAppUpgrade();
                return;
            }
        }
        List<VivoAppStrategyJudgerBase.ApplicationStrategy> newApplicationStrategyList = this.mVivoNetworkFuseConfigurator.getConfigList();
        for (VivoAppStrategyJudgerBase.ApplicationStrategy applicationStrategy : newApplicationStrategyList) {
            if (applicationStrategy.packagename.equalsIgnoreCase(packageName)) {
                VSlog.d(TAG, "updateStrategy(): " + applicationStrategy);
                if (applicationStrategy.enabled) {
                    if (applicationStrategy instanceof VivoAppStrategyJudger1.ApplicationStrategy1) {
                        this.mDefaultFuseStrategyApps.add(new VivoAppStrategyJudger1(this.mContext, this, (VivoAppStrategyJudger1.ApplicationStrategy1) applicationStrategy));
                        return;
                    }
                    return;
                }
            }
        }
    }

    public void recordDnsEvent(int netId, int eventType, int returnCode, String hostname, String[] ipAddresses, int ipAddressesCount, long timestamp, int uid) {
        if (VDBG) {
            VSlog.d(TAG, "recordDnsEvent, host: " + hostname + ", newaddress: " + Arrays.asList(ipAddresses));
        }
        Message message = obtainMessage(5000);
        Bundle bundle = new Bundle();
        bundle.putInt("netId", netId);
        bundle.putString("hostname", hostname);
        bundle.putStringArray("ipAddresses", ipAddresses);
        bundle.putInt("ipAddressesCount", ipAddressesCount);
        message.setData(bundle);
        message.sendToTarget();
    }

    private void onRecordDns(int netId, String hostname, String[] ipAddresses, int ipAddressesCount) {
        boolean isUpgradeHost = false;
        Iterator<String> it = this.mAppupgradeHostnames.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            String appUpgradeHost = it.next();
            if (hostname.contains(appUpgradeHost)) {
                isUpgradeHost = true;
                break;
            }
        }
        if (!isUpgradeHost) {
            return;
        }
        try {
            Network[] networks = this.mConnMgr.getAllNetworks();
            for (Network network : networks) {
                if (network.getNetId() == netId) {
                    NetworkInfo networkinfo = this.mConnMgr.getNetworkInfo(network);
                    VSlog.d(TAG, "recordDnsEvent netId " + netId + ", networkinfo: " + (networkinfo == null ? "null" : networkinfo));
                    if (networkinfo == null || networkinfo.getType() != 0) {
                        return;
                    }
                }
            }
        } catch (Exception e) {
            VSlog.d(TAG, "getNetworkINfo error: " + e.getMessage());
        }
        boolean isIpSame = false;
        try {
            String[] previousIps = this.mAppupgradeHosttoIpMap.getOrDefault(hostname, new String[0]);
            if (ipAddressesCount > 0 && ipAddressesCount == previousIps.length) {
                for (int i = 0; i < ipAddressesCount; i++) {
                    if (!ipAddresses[i].equalsIgnoreCase(previousIps[i])) {
                        break;
                    }
                    if (i == ipAddressesCount - 1) {
                        isIpSame = true;
                    }
                }
            }
            if (!isIpSame) {
                VSlog.d(TAG, "app upgrade DNS address changed, host: " + hostname + ", newaddress: " + Arrays.asList(ipAddresses));
                this.mAppupgradeHosttoIpMap.put(hostname, ipAddresses);
                this.mAppupgradeIPaddresses.clear();
                for (String[] newIps : this.mAppupgradeHosttoIpMap.values()) {
                    this.mAppupgradeIPaddresses.addAll(Arrays.asList(newIps));
                }
                if (this.mVivoNetworkFuseExecutor.getFuseUidsSize() > 0 && this.mAppupgradeIPaddresses.size() > 0) {
                    this.mVivoNetworkFuseExecutor.setWhiteList(this.mAppupgradeIPaddresses);
                }
            }
        } catch (Exception e2) {
            VSlog.d(TAG, "ipaddress compare exception:" + e2.getMessage());
        }
    }
}
