package com.android.server.net.watchlist.vivonetevolve.vpn;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.ServiceManager;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.Range;
import com.android.internal.telephony.ITelephony;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.connectivity.Vpn;
import com.android.server.net.VivoNetworkStatsServiceWrapper;
import com.android.server.net.VivoNetworkStatsWrapper;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConfig;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.mediametrics.audio.underrun.VivoUnderrunAnchor;
import com.vivo.services.touchscreen.touchvcd.VtsVcdManager;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import vivo.util.VSlog;
import vivo.util.VivoThemeUtil;

/* loaded from: classes.dex */
public class VivoVpnAnalyser extends Handler implements VivoNetEvolveConstants {
    private static final int CHECK_DNS_REASON_HARSH_DETECT = 2;
    private static final int CHECK_DNS_REASON_TIME_REACH = 1;
    private static final int DNS_HARSH_THRESHOLD = 10;
    private static final int DNS_HARSH_TIME_REACH_THRESHOLD = 5;
    private static final int EVENT_START_VPN_QULITY_TRACKING = 0;
    private static final int EVENT_STOP_VPN_QULITY_TRACKING = 1;
    private static final int EVENT_UPDATE_AFFECTUID_DNS_QUALITY = 3;
    private static final int EVENT_UPDATE_AFFECTUID_NETWORK_QUALITY = 2;
    private static final int EVENT_UPDATE_VPN_IFACE_QUALITY = 4;
    private static final int EVENT_UPDATE_VPN_QULITY_NOTIFICATION = 5;
    private static final int EVENT_VPN_FREEZE_NOTIFICATION = 6;
    private static final int EVENT_VPN_FREEZE_OVERTIME_NOTIFICATION = 7;
    private static final int EVENT_VPN_UNFREEZE_NOTIFICATION = 8;
    private static final String TAG = "VNE-VpnAnalyser";
    private static final String THERMAL_FOLDER_PATH = "/sys/class/cms_class/primary_board_temp";
    private static final String THERMAL_FOLDER_PATH_EX = "/sys/class/power_supply/battery/primary_board_temp";
    public static final int TYPE_TCP_RX_PACKETS = 4;
    public static final int TYPE_TCP_TX_PACKETS = 5;
    private BroadcastReceiver freezeReceiver;
    private boolean isScreenOnFreeze;
    private ActivityManager mActivityManager;
    private Map<Integer, Set<String>> mAffectUidDNSQualities;
    private Set<Range<Integer>> mAffectUids;
    private Map<Integer, LinkedList<Integer>> mAllUidNetqual;
    private VivoNetEvolveConfig.VpnAnalyserConfig mConf;
    private VivoNetEvolveConstants.AnalyserConfigListener mConfListener;
    private ConnectivityManager mConnectivityManager;
    private Context mContext;
    private boolean mDnsCheckEnable;
    private VivoNetEvolveConstants.DnsResultListener mDnsResultListener;
    private Set<Integer> mForegroundUids;
    private String mFreezePackage;
    private FreezeRecord mFreezeRecord;
    private Map<Integer, Set<String>> mHarshUidDNSQualities;
    private boolean mHasFreezeRegister;
    private boolean mHasFreezed;
    private ITelephony mITelephony;
    private boolean mIsPhysNetqualHarsh;
    private VivoNetEvolveConstants.NetTrafficListener mNetTrafficListener;
    private boolean mNetqualCheckEnable;
    private Set<Integer> mNetqualHarshUids;
    private VivoNetworkStatsWrapper mNetstatsLastVpnEnd;
    private boolean mNetvalid;
    private VivoNetEvolveConstants.NetvalidListener mNetvalidlistener;
    private PackageManager mPackageManager;
    private PowerManager mPowerManager;
    private ContentResolver mResolver;
    private AnalyseRecord mRunningRecord;
    private VivoNetEvolveConstants.UidStateListener mUidStateListener;
    private Set<Integer> mUidsAlreadyAbormal;
    private VivoNetEvolve mVivoNetEvolve;
    private Vpn mVpn;
    private int mVpnAppUid;
    private String mVpnIface;
    private boolean mVpnIfaceHarsh;
    private long mVpnIfaceRxTcp;
    private long mVpnIfaceTxTcp;
    private int mVpnNetId;
    private AlertDialog mVpnQualityNotification;

    private static class AnalyseRecord {
        public static final int ANALYSER_NOTIFY_REASON_DNS_QUALITY = 0;
        public static final int ANALYSER_NOTIFY_REASON_NET_QUALITY = 1;
        public static final int ANALYSER_RUNNING_STATE_CONFIG = 0;
        public static final int ANALYSER_RUNNING_STATE_DNS = 5;
        public static final int ANALYSER_RUNNING_STATE_IFACE = 4;
        public static final int ANALYSER_RUNNING_STATE_NETQUAL = 3;
        public static final int ANALYSER_RUNNING_STATE_NETVALID = 2;
        public static final int ANALYSER_RUNNING_STATE_PROCESS = 1;
        public static final int RECOVER_ACTION_CONF_VPN = 1;
        public static final int RECOVER_ACTION_KEEP_VPN = 0;
        public static final int RECOVER_ACTION_STOP_VPN = 2;
        public static final int VPN_FEATURE_DEFAULT_ROUTE = 0;
        public static final int VPN_FEATURE_DNS_SERVER = 1;
        public int mAnalyserState;
        public int mConfigVersion;
        public long mEndTime;
        public boolean mFeatureEnable;
        public Set<String> mNotiPackages;
        public int mNotifyReason;
        public int mRecoverAction;
        public long mStartTime;
        public String mVpnDnsService;
        public int mVpnFeature;
        public String mVpnPackage;

        private AnalyseRecord() {
            this.mConfigVersion = -1;
            this.mFeatureEnable = false;
            this.mAnalyserState = 0;
            this.mVpnPackage = "";
            this.mVpnFeature = 0;
            this.mVpnDnsService = "";
            this.mNotifyReason = 0;
            this.mRecoverAction = 0;
            this.mNotiPackages = new HashSet();
            this.mStartTime = 0L;
            this.mEndTime = 0L;
        }

        public int hashCode() {
            int result = (1 * 31) + Objects.hash(Integer.valueOf(this.mConfigVersion));
            return (((((((((((((result * 31) + Objects.hash(Boolean.valueOf(this.mFeatureEnable))) * 31) + Objects.hash(Integer.valueOf(this.mAnalyserState))) * 31) + Objects.hash(this.mVpnPackage)) * 31) + Objects.hash(Integer.valueOf(this.mVpnFeature))) * 31) + Objects.hash(this.mVpnDnsService)) * 31) + Objects.hash(Integer.valueOf(this.mNotifyReason))) * 31) + Objects.hash(Integer.valueOf(this.mRecoverAction));
        }

        public boolean equals(Object obj) {
            if (obj == null || !(obj instanceof AnalyseRecord)) {
                return false;
            }
            AnalyseRecord e = (AnalyseRecord) obj;
            if (this.mConfigVersion != e.mConfigVersion || this.mFeatureEnable != e.mFeatureEnable || this.mAnalyserState != e.mAnalyserState || !Objects.equals(this.mVpnPackage, e.mVpnPackage) || this.mVpnFeature != e.mVpnFeature || !Objects.equals(this.mVpnDnsService, e.mVpnDnsService) || this.mNotifyReason != e.mNotifyReason || this.mRecoverAction != e.mRecoverAction) {
                return false;
            }
            return true;
        }

        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("ConfigVersion=").append(this.mConfigVersion).append(", ").append("FeatureEnable=").append(this.mFeatureEnable).append(", ").append("AnalyserState=").append(this.mAnalyserState).append(", ").append("VpnPackage=").append(this.mVpnPackage).append(", ").append("VpnFeature=").append(this.mVpnFeature).append(", ").append("NotifyReason=").append(this.mNotifyReason).append(", ").append("RecoverAction=").append(this.mRecoverAction).append(", ");
            sb.append("NotiPackages=(");
            for (String notiPack : this.mNotiPackages) {
                sb.append(notiPack).append("|");
            }
            sb.append("), ");
            sb.append("VpnDuration=(").append(this.mStartTime).append("-").append(this.mEndTime).append(")");
            return sb.toString();
        }
    }

    public VivoVpnAnalyser(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mVpnAppUid = -1;
        this.mVpnQualityNotification = null;
        this.mForegroundUids = new HashSet();
        this.mNetvalid = false;
        this.mNetqualCheckEnable = false;
        this.mNetstatsLastVpnEnd = null;
        this.mUidsAlreadyAbormal = new HashSet();
        this.mVpnIface = null;
        this.mVpnIfaceRxTcp = 0L;
        this.mVpnIfaceTxTcp = 0L;
        this.mVpnIfaceHarsh = false;
        this.mIsPhysNetqualHarsh = true;
        this.mAllUidNetqual = new HashMap();
        this.mNetqualHarshUids = new HashSet();
        this.mDnsCheckEnable = false;
        this.mVpnNetId = -1;
        this.mAffectUidDNSQualities = new HashMap();
        this.mHarshUidDNSQualities = new HashMap();
        this.mResolver = null;
        this.isScreenOnFreeze = false;
        this.mHasFreezed = false;
        this.mHasFreezeRegister = false;
        this.mConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.1
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onVpnAnalyserConfigChanged(VivoNetEvolveConfig.VpnAnalyserConfig newVpnAnalyserConfig) {
                VivoVpnAnalyser.this.mConf = newVpnAnalyserConfig;
                VivoVpnAnalyser.this.udpateAnalyserRunningState(0);
                VivoVpnAnalyser.this.sendUniqueMessage(VivoVpnAnalyser.this.obtainMessage(5), 0L);
            }
        };
        this.mUidStateListener = new VivoNetEvolveConstants.UidStateListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.UidStateListener
            public void onForegroundUidUpdated(Set<Integer> newForegroundUids) {
                if (!VivoVpnAnalyser.this.mNetqualCheckEnable && !VivoVpnAnalyser.this.mDnsCheckEnable) {
                    VivoVpnAnalyser.log("ignore ForegroundUid changed when no checker enabled");
                    return;
                }
                VivoVpnAnalyser.this.mForegroundUids.clear();
                VivoVpnAnalyser.this.mForegroundUids.addAll(newForegroundUids);
                VivoVpnAnalyser.this.udpateAnalyserRunningState(1);
                VivoVpnAnalyser.this.sendUniqueMessage(VivoVpnAnalyser.this.obtainMessage(5), 0L);
            }
        };
        this.mNetvalidlistener = new VivoNetEvolveConstants.NetvalidListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.3
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetvalidListener
            public void onNetvalidUpdated(boolean newNetvalid) {
                VivoVpnAnalyser.this.udpateAnalyserRunningState(2);
                if (VivoVpnAnalyser.this.mNetvalid == newNetvalid) {
                    return;
                }
                VivoVpnAnalyser.this.mNetvalid = newNetvalid;
                VivoVpnAnalyser.log("new netvalid = " + VivoVpnAnalyser.this.mNetvalid);
                VivoVpnAnalyser.this.sendUniqueMessage(VivoVpnAnalyser.this.obtainMessage(5), 0L);
            }
        };
        this.mNetTrafficListener = new VivoNetEvolveConstants.NetTrafficListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.4
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetTrafficListener
            public void onAllUidNetqualUpdated(Map<Integer, LinkedList<Integer>> newAllUidNetqual) {
                VivoVpnAnalyser.this.mAllUidNetqual.clear();
                VivoVpnAnalyser.this.mAllUidNetqual.putAll(newAllUidNetqual);
                VivoVpnAnalyser.this.sendUniqueMessage(VivoVpnAnalyser.this.obtainMessage(2), 0L);
            }
        };
        this.mDnsResultListener = new VivoNetEvolveConstants.DnsResultListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.5
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.DnsResultListener
            public void onDnsEvent(int netId, String hostname, boolean result, int uid) {
                Set<String> uidDNSQuality;
                if (netId == VivoVpnAnalyser.this.mVpnNetId && VivoVpnAnalyser.this.isAffectUid(uid)) {
                    if (result) {
                        if (VivoVpnAnalyser.this.mAffectUidDNSQualities.containsKey(Integer.valueOf(uid))) {
                            VivoVpnAnalyser.this.mAffectUidDNSQualities.remove(Integer.valueOf(uid));
                            VivoVpnAnalyser.this.sendUniqueMessage(VivoVpnAnalyser.this.obtainMessage(3, 2, 0), 0L);
                            return;
                        }
                        return;
                    }
                    if (VivoVpnAnalyser.this.mAffectUidDNSQualities.containsKey(Integer.valueOf(uid))) {
                        uidDNSQuality = (Set) VivoVpnAnalyser.this.mAffectUidDNSQualities.get(Integer.valueOf(uid));
                    } else {
                        uidDNSQuality = new HashSet<>();
                        VivoVpnAnalyser.this.mAffectUidDNSQualities.put(Integer.valueOf(uid), uidDNSQuality);
                    }
                    uidDNSQuality.add(hostname);
                    if (uidDNSQuality.size() >= 10) {
                        VivoVpnAnalyser.this.sendUniqueMessage(VivoVpnAnalyser.this.obtainMessage(3, 2, 0), 0L);
                    }
                }
            }
        };
        this.freezeReceiver = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.9
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                if (action.equals("vivo.intent.action.PACKAGE_FREEZE") || action.equals("vivo.intent.action.PACKAGE_UNFREEZE")) {
                    VivoVpnAnalyser.this.mFreezePackage = intent.getStringExtra("android.intent.extra.PACKAGE_NAME");
                    VivoVpnAnalyser.log("FreezePacakge = " + VivoVpnAnalyser.this.mFreezePackage);
                }
                if (action.equals("vivo.intent.action.PACKAGE_FREEZE")) {
                    VivoVpnAnalyser.this.mHasFreezed = true;
                    VivoVpnAnalyser.this.sendUniqueMessage(VivoVpnAnalyser.this.obtainMessage(6), 0L);
                }
                if (action.equals("android.intent.action.SCREEN_ON") && VivoVpnAnalyser.this.mHasFreezed) {
                    VivoVpnAnalyser.this.sendUniqueMessage(VivoVpnAnalyser.this.obtainMessage(7), 8000L);
                }
                if (action.equals("vivo.intent.action.PACKAGE_UNFREEZE")) {
                    VivoVpnAnalyser.this.sendUniqueMessage(VivoVpnAnalyser.this.obtainMessage(8), 0L);
                }
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mPackageManager = this.mContext.getPackageManager();
        this.mConnectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        this.mPowerManager = (PowerManager) context.getSystemService(PowerManager.class);
        this.mActivityManager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        this.mVivoNetEvolve.registerAnalyserConfigListener(this.mConfListener);
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 0:
                startTrackingOnTargetVpn((Vpn) msg.obj);
                break;
            case 1:
                stopTrackingOnTargetVpn((Vpn) msg.obj);
                break;
            case 2:
                updateAffectUidNetquals();
                break;
            case 3:
                updateAffectUidDnsquals(msg.arg1);
                break;
            case 4:
                updateVpnIfaceNetqual();
                break;
            case 5:
                updateVpnqualNotification();
                break;
            case 6:
                vpnFreezeNotification();
                break;
            case 7:
                vpnFreezeOvertimeNotification();
                break;
            case 8:
                vpnUnfreezeNotification();
                break;
        }
    }

    public void startVpnqualTracking(Vpn vpn) {
        sendUniqueMessage(obtainMessage(0, vpn), 0L);
    }

    public void stopVpnqualTracking(Vpn vpn) {
        sendUniqueMessage(obtainMessage(1, vpn), 0L);
    }

    private void startTrackingOnTargetVpn(Vpn vpn) {
        try {
            if (this.mConf != null && this.mConf.mFeatureEnabled) {
                if (this.mRunningRecord != null) {
                    this.mRunningRecord.mEndTime = System.currentTimeMillis();
                    VDCRunningVpnRecord();
                }
                updateAbnormalWithoutVPNUids();
                if (vpn == null) {
                    log("start failed, vpn is null");
                    return;
                }
                String vpnPackage = vpn.getPackage();
                String recordVpnPackage = vpnPackage;
                if (recordVpnPackage.equals("[Legacy VPN]") && -1 != vpn.getRunningLegacyVpnType()) {
                    recordVpnPackage = recordVpnPackage + "-" + vpn.getRunningLegacyVpnType();
                }
                buildRunningRecordForVpn(recordVpnPackage);
                if (!this.mHasFreezeRegister) {
                    log("buildFreezeRecordForVpn");
                    buildFreezeRecordForVpn(recordVpnPackage);
                    this.mResolver = this.mContext.getContentResolver();
                    IntentFilter intentFilter = new IntentFilter();
                    intentFilter.addAction("vivo.intent.action.PACKAGE_FREEZE");
                    intentFilter.addAction("vivo.intent.action.PACKAGE_UNFREEZE");
                    intentFilter.addAction("android.intent.action.SCREEN_ON");
                    this.mContext.registerReceiver(this.freezeReceiver, intentFilter, 2);
                    this.mHasFreezeRegister = true;
                }
                if ((1 == this.mConf.mFeatureEnableMode && (this.mConf.mVpnPacksList == null || this.mConf.mVpnPacksList.contains(vpnPackage))) || (this.mConf.mFeatureEnableMode == 0 && (this.mConf.mVpnPacksList == null || !this.mConf.mVpnPacksList.contains(vpnPackage)))) {
                    log("start failed, working vpn " + vpnPackage + " is not in list");
                    return;
                }
                NetworkCapabilities vpnCap = vpn.getNetworkCapabilities();
                if (vpnCap == null) {
                    log("start failed, working vpn " + vpnPackage + " cap is Empty");
                    return;
                }
                Set<Range<Integer>> vpnAffectUids = vpnCap.getUids();
                if (vpnAffectUids != null && !vpnAffectUids.isEmpty()) {
                    LinkProperties vpnLink = vpn.getLinkProperties();
                    Iterator it = vpnLink.getAllRoutes().iterator();
                    while (true) {
                        if (!it.hasNext()) {
                            break;
                        }
                        RouteInfo route = (RouteInfo) it.next();
                        if (route.isDefaultRoute()) {
                            log("netqual checker enable, working vpn " + vpnPackage + " has defaultRoute = " + vpnLink.getAllRoutes());
                            this.mNetqualCheckEnable = true;
                            updateRunningVpnFeature(0);
                            break;
                        }
                    }
                    if (vpnLink.getDnsServers() != null && !vpnLink.getDnsServers().isEmpty()) {
                        log("dns checker enable, working vpn " + vpnPackage + " has dnsServer = " + vpnLink.getDnsServers());
                        this.mDnsCheckEnable = true;
                        updateRunningVpnFeature(1);
                        updateRunningVpnDnsServer(vpnLink.getDnsServers());
                    }
                    if (this.mNetqualCheckEnable || this.mDnsCheckEnable) {
                        this.mVpn = vpn;
                        this.mVpnAppUid = vpnCap.getOwnerUid();
                        this.mAffectUids = vpnAffectUids;
                        if (this.mVpnQualityNotification != null) {
                            cancelVpnQualityNotification();
                            this.mVpnQualityNotification = null;
                        }
                        this.mForegroundUids.clear();
                        this.mVivoNetEvolve.registerUidStateListener(this.mUidStateListener);
                        this.mNetvalid = false;
                        this.mVivoNetEvolve.registerNetvalidListener(this.mNetvalidlistener);
                        this.mVivoNetEvolve.startDefaultNetvalidCheck();
                        this.mNetqualHarshUids.clear();
                        this.mIsPhysNetqualHarsh = true;
                        this.mVivoNetEvolve.registerNetTrafficListener(this.mNetTrafficListener);
                        log("enable NetqualChecker=" + this.mNetqualCheckEnable + " DnsqualChecker=" + this.mDnsCheckEnable + " on working vpn " + vpnPackage + " VpnAppUid = " + this.mVpnAppUid);
                    } else {
                        log("no checker enabled, working vpn " + vpnPackage + " Linkprop = " + vpnLink);
                    }
                    if (this.mNetqualCheckEnable) {
                        this.mVpnIface = vpnLink.getInterfaceName();
                        this.mVpnIfaceRxTcp = 0L;
                        this.mVpnIfaceTxTcp = 0L;
                        this.mVpnIfaceHarsh = false;
                        updateVpnIfaceNetqual();
                        sendUniqueMessage(obtainMessage(4), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
                    }
                    if (this.mDnsCheckEnable) {
                        this.mVpnNetId = this.mVpn.getNetId();
                        this.mAffectUidDNSQualities.clear();
                        this.mVivoNetEvolve.registerDnsResultListener(this.mDnsResultListener);
                        sendUniqueMessage(obtainMessage(3, 1, 0), 120000L);
                    }
                    return;
                }
                log("start failed, working vpn " + vpnPackage + " affect Uids is Empty");
                return;
            }
            log("start failed, Feature disabled");
        } catch (Exception e) {
            log("startTrackingOnTargetVpn = " + e.toString());
        }
    }

    private void stopTrackingOnTargetVpn(Vpn vpn) {
        try {
            if (this.mConf != null && this.mConf.mFeatureEnabled) {
                if (this.mRunningRecord != null) {
                    this.mRunningRecord.mEndTime = System.currentTimeMillis();
                    VDCRunningVpnRecord();
                }
                this.mNetstatsLastVpnEnd = this.mVivoNetEvolve.getCurrentNetstatsSnapshot();
                if (vpn == null) {
                    log("stop failed, vpn is null");
                    return;
                }
                if (this.mHasFreezeRegister) {
                    this.mContext.unregisterReceiver(this.freezeReceiver);
                    this.mHasFreezeRegister = false;
                }
                if (this.mVpn != vpn) {
                    log("stop failed, not same vpn");
                    return;
                }
                if (this.mNetqualCheckEnable || this.mDnsCheckEnable) {
                    this.mVpn = null;
                    this.mVpnAppUid = -1;
                    this.mAffectUids = null;
                    if (this.mVpnQualityNotification != null) {
                        cancelVpnQualityNotification();
                        this.mVpnQualityNotification = null;
                    }
                    this.mVivoNetEvolve.unregisterUidStateListener(this.mUidStateListener);
                    this.mForegroundUids.clear();
                    this.mNetvalid = false;
                    this.mVivoNetEvolve.unregisterNetvalidListener(this.mNetvalidlistener);
                    this.mIsPhysNetqualHarsh = true;
                    this.mNetqualHarshUids.clear();
                    this.mVivoNetEvolve.unregisterNetTrafficListener(this.mNetTrafficListener);
                    if (hasMessages(2)) {
                        removeMessages(2);
                    }
                }
                if (this.mNetqualCheckEnable) {
                    this.mVpnIface = null;
                    this.mVpnIfaceRxTcp = 0L;
                    this.mVpnIfaceTxTcp = 0L;
                    this.mVpnIfaceHarsh = false;
                    if (hasMessages(4)) {
                        removeMessages(4);
                    }
                    this.mNetqualCheckEnable = false;
                }
                if (this.mDnsCheckEnable) {
                    this.mVpnNetId = -1;
                    this.mAffectUidDNSQualities.clear();
                    this.mVivoNetEvolve.unregisterDnsResultListener(this.mDnsResultListener);
                    if (hasMessages(3)) {
                        removeMessages(3);
                    }
                    this.mDnsCheckEnable = false;
                }
                if (hasMessages(5)) {
                    removeMessages(5);
                }
                log("stop successed");
                return;
            }
            log("stop failed, Feature disabled");
        } catch (Exception e) {
            log("stopTrackingOnTargetVpn = " + e.toString());
        }
    }

    private void updateAbnormalWithoutVPNUids() throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        VivoNetworkStatsWrapper netstatsDeltaWithoutVpn;
        VivoNetworkStatsWrapper curNetstats = this.mVivoNetEvolve.getCurrentNetstatsSnapshot();
        if (curNetstats != null) {
            if (this.mNetstatsLastVpnEnd == null) {
                netstatsDeltaWithoutVpn = curNetstats;
            } else {
                VivoNetworkStatsWrapper netstatsDeltaWithoutVpn2 = this.mNetstatsLastVpnEnd;
                netstatsDeltaWithoutVpn = curNetstats.subtract(netstatsDeltaWithoutVpn2);
            }
            if (netstatsDeltaWithoutVpn != null) {
                for (int i = 0; i < netstatsDeltaWithoutVpn.size(); i++) {
                    VivoNetworkStatsWrapper.VivoEntryWrapper entry = netstatsDeltaWithoutVpn.getValues(i);
                    if (entry.getTxPackets() >= 5) {
                        if (entry.getRxPackets() < 3) {
                            this.mUidsAlreadyAbormal.add(Integer.valueOf(entry.getUid()));
                        } else {
                            this.mUidsAlreadyAbormal.remove(Integer.valueOf(entry.getUid()));
                        }
                    }
                }
            }
        }
        log("UidsAlreadyAbnormal = " + this.mUidsAlreadyAbormal);
    }

    private void updateAffectUidNetquals() {
        if (!this.mNetqualCheckEnable && !this.mDnsCheckEnable) {
            log("ignore AffectUidNetquals changed when no checker disabled");
            return;
        }
        if (this.mAllUidNetqual != null && !this.mAllUidNetqual.isEmpty()) {
            this.mIsPhysNetqualHarsh = true;
            this.mNetqualHarshUids.clear();
            Iterator<Integer> it = this.mAllUidNetqual.keySet().iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                Integer uid = it.next();
                LinkedList<Integer> uidNetqual = this.mAllUidNetqual.get(uid);
                if (uidNetqual.size() >= 5) {
                    long netPoorPeriod = uidNetqual.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser$$ExternalSyntheticLambda1
                        @Override // java.util.function.Predicate
                        public final boolean test(Object obj) {
                            return VivoVpnAnalyser.lambda$updateAffectUidNetquals$0((Integer) obj);
                        }
                    }).count();
                    boolean uidNetqualHarsh = netPoorPeriod >= 4;
                    if (isAffectUid(uid.intValue()) && uidNetqualHarsh) {
                        this.mNetqualHarshUids.add(uid);
                    }
                    this.mIsPhysNetqualHarsh &= uidNetqualHarsh;
                }
            }
            udpateAnalyserRunningState(3);
            if (this.mIsPhysNetqualHarsh) {
                this.mNetvalid = false;
                this.mVivoNetEvolve.startDefaultNetvalidCheck();
            } else {
                sendUniqueMessage(obtainMessage(5), 0L);
            }
            log("IsPhysNetqualHarsh = " + this.mIsPhysNetqualHarsh + ", Netvalid = " + this.mNetvalid + ", NetqualHarshUids = " + this.mNetqualHarshUids);
        }
    }

    static /* synthetic */ boolean lambda$updateAffectUidNetquals$0(Integer netqual) {
        return netqual.intValue() == -1;
    }

    private void updateAffectUidDnsquals(int checkDnsReason) {
        if (!this.mDnsCheckEnable) {
            log("ignore VpnDnsServerQuality changed when dns checker disabled");
            return;
        }
        udpateAnalyserRunningState(5);
        try {
            Set<Integer> oldHarshUids = this.mHarshUidDNSQualities.keySet();
            Iterator<Map.Entry<Integer, Set<String>>> harshUidIt = this.mHarshUidDNSQualities.entrySet().iterator();
            while (harshUidIt.hasNext()) {
                Map.Entry<Integer, Set<String>> harshEntry = harshUidIt.next();
                if (!this.mAffectUidDNSQualities.containsKey(harshEntry.getKey())) {
                    harshUidIt.remove();
                }
            }
            for (Integer affectUid : this.mAffectUidDNSQualities.keySet()) {
                Set<String> affectUidDnsQuality = this.mAffectUidDNSQualities.get(affectUid);
                if (affectUidDnsQuality.size() > 10) {
                    this.mHarshUidDNSQualities.put(affectUid, affectUidDnsQuality);
                } else if (1 == checkDnsReason) {
                    if (affectUidDnsQuality.size() > 5) {
                        this.mHarshUidDNSQualities.put(affectUid, affectUidDnsQuality);
                    } else if (this.mHarshUidDNSQualities.containsKey(affectUid)) {
                        this.mHarshUidDNSQualities.remove(affectUid);
                    }
                }
            }
            if (!oldHarshUids.containsAll(this.mHarshUidDNSQualities.keySet()) || !this.mHarshUidDNSQualities.keySet().containsAll(oldHarshUids)) {
                if (!this.mHarshUidDNSQualities.isEmpty()) {
                    this.mNetvalid = false;
                    this.mVivoNetEvolve.startDefaultNetvalidCheck();
                } else {
                    sendUniqueMessage(obtainMessage(5), 0L);
                }
                log("updateAffectUidDnsquals HarshUidDNSQualities = " + this.mHarshUidDNSQualities);
            }
        } catch (Exception e) {
            log("updateAffectUidDnsquals e = " + e.getMessage());
        }
        if (1 == checkDnsReason) {
            this.mAffectUidDNSQualities.clear();
        }
        sendUniqueMessage(obtainMessage(3, 1, 0), 120000L);
    }

    private void updateVpnIfaceNetqual() {
        try {
            if (!this.mNetqualCheckEnable) {
                log("ignore VpnIfaceNetqual changed when netqual checker disabled");
                return;
            }
            long ifaceRxTcp = VivoNetworkStatsServiceWrapper.getInstance().getIfaceStats(this.mVpnIface, 4);
            long ifaceTxTcp = VivoNetworkStatsServiceWrapper.getInstance().getIfaceStats(this.mVpnIface, 5);
            if (0 != this.mVpnIfaceRxTcp || 0 != this.mVpnIfaceTxTcp) {
                int dataActivity = 0;
                if (ifaceRxTcp - this.mVpnIfaceRxTcp > 3) {
                    dataActivity = 0 | 1;
                }
                if (ifaceTxTcp - this.mVpnIfaceTxTcp > 5) {
                    dataActivity |= 2;
                }
                if (dataActivity == 2) {
                    this.mVpnIfaceHarsh = true;
                } else {
                    this.mVpnIfaceHarsh = false;
                }
                udpateAnalyserRunningState(4);
                log("VpnIfaceHarsh = " + this.mVpnIfaceHarsh + " curIfaceRX/TX = " + ifaceRxTcp + "/" + ifaceTxTcp + " lastIfaceRX/TX = " + this.mVpnIfaceRxTcp + "/" + this.mVpnIfaceTxTcp);
                sendUniqueMessage(obtainMessage(5), 0L);
            }
            this.mVpnIfaceRxTcp = ifaceRxTcp;
            this.mVpnIfaceTxTcp = ifaceTxTcp;
            sendUniqueMessage(obtainMessage(4), VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        } catch (Exception e) {
            log("updateVpnIfaceNetqual = " + e.toString());
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:55:0x01a6  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private void updateVpnqualNotification() {
        /*
            Method dump skipped, instructions count: 628
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.updateVpnqualNotification():void");
    }

    static /* synthetic */ boolean lambda$updateVpnqualNotification$1(Integer netqual) {
        return netqual.intValue() == -1;
    }

    private void showVpnQualityNotification(int notifyUid) {
        try {
            List<ApplicationInfo> curAllInstalledApp = this.mVivoNetEvolve.getAllInstalledApp();
            if (curAllInstalledApp == null) {
                log("notify failed, can not get all installed app");
                return;
            }
            if (this.mPackageManager == null) {
                this.mPackageManager = this.mContext.getPackageManager();
            }
            String appName = null;
            Iterator<ApplicationInfo> it = curAllInstalledApp.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                ApplicationInfo appInfo = it.next();
                if (appInfo.uid == notifyUid) {
                    updateRunningVpnNotifyPackage(appInfo.packageName);
                    appName = String.valueOf(this.mPackageManager.getApplicationLabel(appInfo));
                    break;
                }
            }
            if (appName != null && !appName.isEmpty()) {
                if (this.mVpnQualityNotification == null) {
                    AlertDialog.Builder builder = new AlertDialog.Builder(this.mContext, VivoThemeUtil.getSystemThemeStyle(VivoThemeUtil.ThemeType.DIALOG_ALERT)).setTitle(String.format(this.mContext.getString(51250580), appName)).setMessage(String.format(this.mContext.getString(51250579), appName)).setPositiveButton(this.mContext.getString(51249263), new DialogInterface.OnClickListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.8
                        @Override // android.content.DialogInterface.OnClickListener
                        public void onClick(DialogInterface dialog, int which) {
                            VivoVpnAnalyser.this.updateRunningVpnRecoverAction(1);
                            VivoVpnAnalyser.this.jumpToVpnSettingsActivity();
                        }
                    }).setNeutralButton(this.mContext.getString(51249358), new DialogInterface.OnClickListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.7
                        @Override // android.content.DialogInterface.OnClickListener
                        public void onClick(DialogInterface dialog, int which) {
                            VivoVpnAnalyser.this.updateRunningVpnRecoverAction(2);
                            VivoVpnAnalyser.this.stopCurrentVpn();
                        }
                    }).setNegativeButton(this.mContext.getString(51249454), new DialogInterface.OnClickListener() { // from class: com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser.6
                        @Override // android.content.DialogInterface.OnClickListener
                        public void onClick(DialogInterface dialog, int which) {
                            VivoVpnAnalyser.this.updateRunningVpnRecoverAction(0);
                            VivoVpnAnalyser.this.cancelVpnQualityNotification();
                        }
                    });
                    this.mVpnQualityNotification = builder.create();
                    this.mVpnQualityNotification.getWindow().setType(VivoUnderrunAnchor.VIVO_AUDIO_MM_EVENTTYPE);
                    this.mVpnQualityNotification.show();
                } else {
                    log("already notified");
                }
                return;
            }
            log("notify failed, can not parse foreground app name");
        } catch (Exception e) {
            log("showVpnQualityNotification = " + e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelVpnQualityNotification() {
        if (this.mVpnQualityNotification != null) {
            try {
                this.mVpnQualityNotification.dismiss();
            } catch (Exception e) {
                log("cancelVpnQualityNotification = " + e.toString());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void jumpToVpnSettingsActivity() {
        try {
            Intent intent = new Intent();
            intent.setClassName("com.android.settings", "com.android.settings.Settings$VpnSettingsActivity");
            intent.addFlags(268435456);
            this.mContext.startActivity(intent);
        } catch (Exception e) {
            log("jumpToVpnSettingsActivity = " + e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopCurrentVpn() {
        if (this.mVpn != null) {
            try {
                String vpnPackage = this.mVpn.getPackage();
                log("stop current working vpn " + vpnPackage);
                this.mVpn.setAlwaysOnPackage((String) null, false, (List) null);
                if (vpnPackage.equals("[Legacy VPN]")) {
                    this.mVpn.stopCurrentVpn();
                }
            } catch (Exception e) {
                log("stopCurrentVpn = " + e.toString());
            }
        }
    }

    private boolean isVpnHasUnderlyingNetwork() {
        try {
            if (this.mConnectivityManager == null) {
                this.mConnectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
            }
            if (this.mVpn == null) {
                return false;
            }
            NetworkCapabilities nc = this.mConnectivityManager.getNetworkCapabilities(this.mVpn.getNetwork());
            if (nc == null) {
                log("get vpn capabilities failed");
                return false;
            }
            int[] transportTypes = nc.getTransportTypes();
            if (transportTypes != null && transportTypes.length != 0) {
                if (transportTypes.length != 1 || transportTypes[0] != 4) {
                    return true;
                }
                log("vpn not have physic transports = " + nc);
                return false;
            }
            log("vpn have no valid transports");
            return false;
        } catch (Exception e) {
            log("isVpnHasUnderlyingNetwork = " + e.toString());
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isAffectUid(int uid) {
        if (this.mVpnAppUid == uid || UserHandle.getAppId(uid) <= 10000 || this.mAffectUids == null || this.mAffectUids.isEmpty()) {
            return false;
        }
        for (Range<Integer> range : this.mAffectUids) {
            if (range.contains((Range<Integer>) Integer.valueOf(uid))) {
                return true;
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void udpateAnalyserRunningState(int feature) {
        if (this.mRunningRecord != null && (this.mRunningRecord.mAnalyserState & (1 << feature)) == 0) {
            AnalyseRecord analyseRecord = this.mRunningRecord;
            analyseRecord.mAnalyserState = (1 << feature) | analyseRecord.mAnalyserState;
        }
    }

    private void buildRunningRecordForVpn(String vpnPack) {
        this.mRunningRecord = new AnalyseRecord();
        this.mRunningRecord.mConfigVersion = this.mConf.mConfigVersion;
        this.mRunningRecord.mFeatureEnable = this.mConf.mFeatureEnabled;
        this.mRunningRecord.mVpnPackage = vpnPack;
        this.mRunningRecord.mStartTime = System.currentTimeMillis();
    }

    private void buildFreezeRecordForVpn(String vpnPack) {
        this.mFreezeRecord = new FreezeRecord();
        if (this.mFreezeRecord != null) {
            this.mFreezeRecord.mVpnPackage = vpnPack;
        }
    }

    private int getDevTemperature() {
        int newDeviceTemperature = 30;
        try {
            String temperature = readFileByLine(THERMAL_FOLDER_PATH);
            if (TextUtils.isEmpty(temperature)) {
                temperature = readFileByLine(THERMAL_FOLDER_PATH_EX);
            }
            newDeviceTemperature = Integer.parseInt(temperature) / 10;
            log("newDeviceTemperature = " + newDeviceTemperature);
            return newDeviceTemperature;
        } catch (Exception e) {
            log("getDevTemperature e = " + e.getMessage());
            return newDeviceTemperature;
        }
    }

    private String readFileByLine(String filePath) throws IOException {
        String contentStr = "";
        BufferedReader reader = null;
        try {
            try {
                File file = new File(filePath);
                if (file.exists()) {
                    reader = new BufferedReader(new FileReader(file));
                    contentStr = reader.readLine();
                } else {
                    log("file is not exist, " + filePath);
                }
            } catch (Exception e) {
                log("readFileByLine " + filePath + " e = " + e.getMessage());
                if (0 != 0) {
                    reader.close();
                }
            }
            if (reader != null) {
                reader.close();
            }
            return contentStr;
        } catch (Throwable th) {
            if (0 != 0) {
                try {
                    reader.close();
                } catch (Exception e2) {
                }
            }
            throw th;
        }
    }

    private void updateRunningVpnFeature(int feature) {
        if (this.mRunningRecord == null) {
            return;
        }
        this.mRunningRecord.mVpnFeature |= 1 << feature;
    }

    private void updateRunningVpnDnsServer(List<InetAddress> dnsServs) {
        if (this.mRunningRecord == null || dnsServs == null || dnsServs.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("(");
        for (InetAddress servAddr : dnsServs) {
            sb.append(servAddr.getHostAddress()).append("|");
        }
        sb.append(")");
        this.mRunningRecord.mVpnDnsService = sb.toString();
    }

    private void updateRunningVpnNotifyReason(int notifyReason) {
        if (this.mRunningRecord == null) {
            return;
        }
        this.mRunningRecord.mNotifyReason |= 1 << notifyReason;
    }

    private void updateRunningVpnNotifyPackage(String packName) {
        if (this.mRunningRecord == null) {
            return;
        }
        this.mRunningRecord.mNotiPackages.add(packName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateRunningVpnRecoverAction(int recoverAction) {
        if (this.mRunningRecord == null) {
            return;
        }
        this.mRunningRecord.mRecoverAction = recoverAction;
    }

    private void VDCRunningVpnRecord() {
        if (this.mRunningRecord == null) {
            return;
        }
        VDCAnalyseRecord(this.mRunningRecord);
        this.mRunningRecord = null;
    }

    private void VDCAnalyseRecord(AnalyseRecord record) {
        try {
            if (this.mITelephony == null) {
                this.mITelephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            }
            if (record != null && this.mITelephony != null) {
                VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_setDataParam");
                param.put("eventId", Integer.valueOf(VivoNetEvolveConstants.VDC_EVENT_VPN_ANALYSER_COLLECT));
                param.put(VtsVcdManager.KEY_SMOOTH_COMMON_INFO.KEY_CONFIG_VERSION, String.valueOf(record.mConfigVersion));
                param.put("FeatureEnable", String.valueOf(record.mFeatureEnable));
                param.put("AnalyserState", String.valueOf(record.mAnalyserState));
                param.put("VpnPackage", record.mVpnPackage);
                param.put("VpnFeature", String.valueOf(record.mVpnFeature));
                param.put("VpnDnsServers", record.mVpnDnsService);
                param.put("NotifyReason", String.valueOf(record.mNotifyReason));
                param.put("RecoverAction", String.valueOf(record.mRecoverAction));
                StringBuilder notiPackBuilder = new StringBuilder();
                for (String notiPack : record.mNotiPackages) {
                    notiPackBuilder.append(notiPack).append("|");
                }
                param.put("NotiPackages", notiPackBuilder.toString());
                StringBuilder durationBuilder = new StringBuilder();
                durationBuilder.append(record.mStartTime).append("-").append(record.mEndTime);
                param.put("VpnDuration", durationBuilder.toString());
                this.mITelephony.vivoTelephonyApi(param);
            }
        } catch (Exception e) {
            log("e = " + e.toString());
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

    private void VDCFreezeRecord(FreezeRecord record) {
        try {
            if (this.mITelephony == null) {
                this.mITelephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            }
            if (record != null && this.mITelephony != null) {
                VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_setDataParam");
                param.put("eventId", 38210018);
                param.put("VpnPackage", record.mVpnPackage);
                param.put("FreezeTime", String.valueOf(record.mFreezeTime));
                param.put("UnFreezeTime", String.valueOf(record.mUnFreezeTime));
                param.put("NotifyReason", String.valueOf(record.mNotifyReason));
                param.put("Temperature", String.valueOf(record.mTemperature));
                log("VDCFreezeRecord: " + record.toString());
                this.mITelephony.vivoTelephonyApi(param);
            }
        } catch (Exception e) {
            log("e = " + e.toString());
        }
    }

    private static class FreezeRecord {
        public static final int ANALYSER_RUNNING_STATE_BOTH_APPEAR = 12;
        public static final int ANALYSER_RUNNING_STATE_FREEZE_OVERTIME = 2;
        public static final int ANALYSER_RUNNING_STATE_FREEZE_WHEN_SCREEN_ON = 1;
        public static final int ANALYSER_RUNNING_STATE_UNFREEZE_NORMAL = 0;
        public long mFreezeTime;
        public int mNotifyReason;
        public int mTemperature;
        public long mUnFreezeTime;
        public String mVpnPackage;

        private FreezeRecord() {
            this.mVpnPackage = "";
            this.mFreezeTime = 0L;
            this.mUnFreezeTime = 0L;
            this.mNotifyReason = 0;
            this.mTemperature = 0;
        }

        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("VpnPackage=").append(this.mVpnPackage).append(", ").append("FreezeTime=").append(this.mFreezeTime).append(", ").append("UnFreezeTime=").append(this.mUnFreezeTime).append(", ").append("NotifyReason=").append(this.mNotifyReason).append(". ").append("Temperature=").append(this.mTemperature).append(". ");
            return sb.toString();
        }
    }

    private void vpnFreezeOvertimeNotification() {
        if (this.mFreezeRecord != null && this.mActivityManager != null) {
            boolean isFrozen = this.mActivityManager.isFrozenPackage(this.mFreezeRecord.mVpnPackage);
            if (isFrozen) {
                this.mFreezeRecord.mUnFreezeTime = 999L;
                if (!this.isScreenOnFreeze) {
                    this.mFreezeRecord.mNotifyReason = 2;
                } else {
                    this.mFreezeRecord.mNotifyReason = 12;
                }
                log("vpnFreezeOvertimeNotification: " + this.mFreezeRecord.toString());
                VDCRunningFreezeRecord();
            }
        }
    }

    private void vpnUnfreezeNotification() {
        if (this.mFreezeRecord != null && this.mFreezePackage != null && this.mFreezePackage.equals(this.mFreezeRecord.mVpnPackage)) {
            this.mFreezeRecord.mUnFreezeTime = System.currentTimeMillis();
            if (!this.isScreenOnFreeze) {
                this.mFreezeRecord.mNotifyReason = 0;
            } else {
                this.mFreezeRecord.mNotifyReason = 1;
            }
            log("vpnUnfreezeNotification: " + this.mFreezeRecord.toString());
            VDCRunningFreezeRecord();
            this.mHasFreezed = false;
            this.isScreenOnFreeze = false;
        }
    }

    private void vpnFreezeNotification() {
        if (this.mFreezeRecord != null && this.mFreezePackage != null && this.mFreezePackage.equals(this.mFreezeRecord.mVpnPackage)) {
            this.mFreezeRecord.mFreezeTime = System.currentTimeMillis();
            this.mFreezeRecord.mTemperature = getDevTemperature();
            if (this.mPowerManager != null && this.mPowerManager.isInteractive()) {
                this.isScreenOnFreeze = true;
            } else {
                this.isScreenOnFreeze = false;
            }
        }
    }

    private void VDCRunningFreezeRecord() {
        if (this.mFreezeRecord == null) {
            return;
        }
        VDCFreezeRecord(this.mFreezeRecord);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void log(String s) {
        VSlog.d(TAG, s);
    }
}
