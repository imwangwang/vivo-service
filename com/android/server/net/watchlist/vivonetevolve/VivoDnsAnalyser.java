package com.android.server.net.watchlist.vivonetevolve;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.text.TextUtils;
import com.android.internal.telephony.ITelephony;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDnsAnalyser extends Handler {
    private static final int DNS_EVENT_GETADDRINFO = 1;
    private static final int DNS_EVENT_RES_NSEND = 4;
    private static final int DNS_LATENCY_MS_10000_20000 = 13;
    private static final int DNS_LATENCY_MS_1000_2000 = 9;
    private static final int DNS_LATENCY_MS_100_200 = 4;
    private static final int DNS_LATENCY_MS_10_30 = 1;
    private static final int DNS_LATENCY_MS_2000_3000 = 10;
    private static final int DNS_LATENCY_MS_200_300 = 5;
    private static final int DNS_LATENCY_MS_3000_5000 = 11;
    private static final int DNS_LATENCY_MS_300_400 = 6;
    private static final int DNS_LATENCY_MS_30_60 = 2;
    private static final int DNS_LATENCY_MS_400_500 = 7;
    private static final int DNS_LATENCY_MS_5000_10000 = 12;
    private static final int DNS_LATENCY_MS_500_1000 = 8;
    private static final int DNS_LATENCY_MS_60_100 = 3;
    private static final int DNS_LATENCY_MS_HIGHER_20000 = 14;
    private static final int DNS_LATENCY_MS_LOWER_10 = 0;
    private static final int EVENT_HANDLE_UNRECORD_DNS = 2;
    private static final int EVENT_NOTIFY_DNS_EVENT = 3;
    private static final int EVENT_VDC_DNS_OVERVIEW = 1;
    private static final int NETWORK_CLASS_4_G = 3;
    private static final int NETWORK_CLASS_5_G = 4;
    private static final int NETWORK_CLASS_OTHER = 1;
    private static final int NETWORK_CLASS_WIFI = 2;
    private static final int NETWORK_TYPE_IWLAN = 18;
    private static final int NETWORK_TYPE_LTE = 13;
    private static final int NETWORK_TYPE_LTE_CA = 19;
    private static final int NETWORK_TYPE_NR = 20;
    private static final String TAG = "VNE-DnsAnalyser";
    private Map<Integer, DnsStatEntry> mCellDnsRecords;
    private ConnectivityManager mConnectivityManager;
    private Context mContext;
    private ArrayList<VivoNetEvolveConstants.DnsResultListener> mDnsResultListeners;
    private VivoPrivateDnsDetector mPrivateDnsDetector;
    private List<DnsEvent> mUnrecordEvent;
    private Object mUnrecordEventLock;
    private VivoNetEvolve mVivoNetEvolve;
    private Map<Integer, DnsStatEntry> mWifiDnsRecords;

    public class DnsStatEntry {
        public long latencyAvg;
        public long latencySum;
        public int num;

        public DnsStatEntry() {
            this.num = 0;
            this.latencySum = 0L;
            this.latencyAvg = 0L;
            this.num = 0;
            this.latencySum = 0L;
            this.latencyAvg = 0L;
        }

        public DnsStatEntry(int num, long latencySum, long latencyAvg) {
            this.num = 0;
            this.latencySum = 0L;
            this.latencyAvg = 0L;
            this.num = num;
            this.latencySum = latencySum;
            this.latencyAvg = latencyAvg;
        }

        public DnsStatEntry(DnsStatEntry other) {
            this.num = 0;
            this.latencySum = 0L;
            this.latencyAvg = 0L;
            this.num = other.num;
            this.latencySum = other.latencySum;
            this.latencyAvg = other.latencyAvg;
        }

        public boolean equals(DnsStatEntry other) {
            return this.num == other.num && this.latencySum == other.latencySum && this.latencyAvg == other.latencyAvg;
        }

        public void addRecord(int latency) {
            this.num++;
            this.latencySum += latency;
        }

        public void calculateAvg() {
            if (this.num > 0) {
                this.latencyAvg = this.latencySum / this.num;
            } else {
                this.latencyAvg = 0L;
            }
        }

        public String toString() {
            return "DnsStatEntry{num=" + this.num + ", latencySum=" + this.latencySum + ", latencyAvg=" + this.latencyAvg + '}';
        }
    }

    private static class DnsEvent {
        int eventType;
        String hostname;
        String[] ipAddresses;
        int ipAddressesCount;
        int latencyMs;
        int netId;
        int returnCode;
        int uid;

        private DnsEvent() {
        }
    }

    public VivoDnsAnalyser(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mContext = null;
        this.mUnrecordEvent = new ArrayList();
        this.mUnrecordEventLock = new Object();
        this.mWifiDnsRecords = new HashMap();
        this.mCellDnsRecords = new HashMap();
        this.mDnsResultListeners = new ArrayList<>();
        this.mPrivateDnsDetector = new VivoPrivateDnsDetector(context, looper);
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mConnectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 1:
                VDCDnsOverView();
                break;
            case 2:
                handleUnrecordDnsEvent();
                break;
            case 3:
                notifyDnsEvent((DnsEvent) msg.obj);
                break;
        }
    }

    public void registerDnsResultListener(VivoNetEvolveConstants.DnsResultListener listener) {
        if (VivoNetEvolve.isCalledFromVNE("registerDnsResultListener") && !this.mDnsResultListeners.contains(listener)) {
            this.mDnsResultListeners.add(listener);
        }
    }

    public void unregisterDnsResultListener(VivoNetEvolveConstants.DnsResultListener listener) {
        if (VivoNetEvolve.isCalledFromVNE("unregisterDnsResultListener") && this.mDnsResultListeners.contains(listener)) {
            this.mDnsResultListeners.remove(listener);
        }
    }

    public void onVDCAlarmScheduled() {
        if (!VivoNetEvolve.isCalledFromVNE("onVDCAlarmScheduled")) {
            return;
        }
        sendEmptyMessage(1);
    }

    public void recordDnsEvent(int netId, int eventType, int returnCode, String hostname, String[] ipAddresses, int ipAddressesCount, int latencyMs, int uid) {
        this.mPrivateDnsDetector.onDnsEvent(netId, eventType, returnCode, hostname, ipAddresses, ipAddressesCount, latencyMs, uid);
        log("recordDnsEvent: netId[" + netId + "], uid[" + uid + "], eventType[" + eventType + "], hostname[" + hostname + "], returnCode[" + returnCode + "], latencyMs[" + latencyMs + "]");
        if (TextUtils.isEmpty(hostname)) {
            return;
        }
        if ((1 != eventType && 4 != eventType) || latencyMs == 0) {
            return;
        }
        DnsEvent event = new DnsEvent();
        event.netId = netId;
        event.uid = uid;
        event.eventType = eventType;
        event.returnCode = returnCode;
        event.hostname = hostname;
        event.ipAddresses = ipAddresses;
        event.ipAddressesCount = ipAddressesCount;
        event.latencyMs = latencyMs;
        addUnrecordDnsEvent(event);
        if (!hasMessages(2)) {
            sendEmptyMessage(2);
        }
        sendMessage(obtainMessage(3, event));
    }

    private void notifyDnsEvent(DnsEvent dnsEvent) {
        Iterator<VivoNetEvolveConstants.DnsResultListener> it = this.mDnsResultListeners.iterator();
        while (it.hasNext()) {
            VivoNetEvolveConstants.DnsResultListener listener = it.next();
            listener.onDnsEvent(dnsEvent.netId, dnsEvent.hostname, dnsEvent.returnCode == 0, dnsEvent.uid);
        }
    }

    private void handleUnrecordDnsEvent() {
        int netClass;
        Map<Integer, DnsStatEntry> dnsLantency;
        try {
            if (this.mConnectivityManager == null) {
                this.mConnectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
            }
            Map<Integer, Integer> networkClasses = new HashMap<>();
            Network[] allNetworks = this.mConnectivityManager.getAllNetworks();
            DnsEvent event = popUnrecordDnsEvent();
            while (event != null) {
                if (networkClasses.keySet().contains(Integer.valueOf(event.netId))) {
                    netClass = networkClasses.get(Integer.valueOf(event.netId)).intValue();
                } else {
                    Network targetNetwork = null;
                    if (allNetworks != null && allNetworks.length > 0) {
                        for (Network network : allNetworks) {
                            if (network.getNetId() == event.netId) {
                                targetNetwork = network;
                            }
                        }
                    }
                    netClass = getNetworkClass(targetNetwork);
                    networkClasses.put(Integer.valueOf(event.netId), Integer.valueOf(netClass));
                }
                int latencyMsLevel = getDnsLatencyMsLevel(event.latencyMs);
                if (2 == netClass) {
                    dnsLantency = this.mWifiDnsRecords;
                } else {
                    dnsLantency = this.mCellDnsRecords;
                }
                if (dnsLantency != null) {
                    DnsStatEntry curEntry = dnsLantency.getOrDefault(Integer.valueOf(latencyMsLevel), new DnsStatEntry());
                    curEntry.addRecord(event.latencyMs);
                    dnsLantency.put(Integer.valueOf(latencyMsLevel), curEntry);
                }
                event = popUnrecordDnsEvent();
            }
        } catch (Exception e) {
            log("handleUnrecordDnsEvent failed " + e.getMessage());
        }
    }

    private void addUnrecordDnsEvent(DnsEvent event) {
        synchronized (this.mUnrecordEventLock) {
            this.mUnrecordEvent.add(event);
        }
    }

    private DnsEvent popUnrecordDnsEvent() {
        synchronized (this.mUnrecordEventLock) {
            if (this.mUnrecordEvent.isEmpty()) {
                return null;
            }
            return this.mUnrecordEvent.remove(0);
        }
    }

    private void VDCDnsOverView() {
        String latencyStr = getDnsLatencyMsDist();
        this.mWifiDnsRecords.clear();
        this.mCellDnsRecords.clear();
        try {
            ITelephony iTelephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_setDataParam");
            param.put("eventId", Integer.valueOf(VivoNetEvolveConstants.VDC_EVENT_DNS_OVERVIEW_COLLECT));
            param.put("overview", latencyStr);
            iTelephony.vivoTelephonyApi(param);
        } catch (Exception e) {
            log("e = " + e.toString());
        }
    }

    private int getNetworkClass(Network network) {
        NetworkInfo netInfo;
        try {
            if (this.mConnectivityManager == null) {
                this.mConnectivityManager = (ConnectivityManager) this.mContext.getSystemService("connectivity");
            }
            if (network == null || (netInfo = this.mConnectivityManager.getNetworkInfo(network)) == null) {
                return 1;
            }
            if (1 == netInfo.getType()) {
                return 2;
            }
            if (netInfo.getType() != 0) {
                return 1;
            }
            int networkClass = getNetworkClass(netInfo.getSubtype());
            return networkClass;
        } catch (Exception e) {
            log("getNetworkClass = " + e.toString());
            return 1;
        }
    }

    private int getNetworkClass(int networkType) {
        switch (networkType) {
            case 13:
            case 18:
            case 19:
                return 3;
            case 20:
                return 4;
            default:
                return 1;
        }
    }

    private int getDnsLatencyMsLevel(int latencyMs) {
        if (latencyMs >= 20000) {
            return 14;
        }
        if (latencyMs >= 10000) {
            return 13;
        }
        if (latencyMs > 5000) {
            return 12;
        }
        if (latencyMs > 3000) {
            return 11;
        }
        if (latencyMs > 2000) {
            return 10;
        }
        if (latencyMs > 1000) {
            return 9;
        }
        if (latencyMs > 500) {
            return 8;
        }
        if (latencyMs > 400) {
            return 7;
        }
        if (latencyMs > 300) {
            return 6;
        }
        if (latencyMs > 200) {
            return 5;
        }
        if (latencyMs > 100) {
            return 4;
        }
        if (latencyMs > 60) {
            return 3;
        }
        if (latencyMs > 30) {
            return 2;
        }
        if (latencyMs > 10) {
            return 1;
        }
        return 0;
    }

    private String getDnsLatencyMsDist() {
        Integer num;
        Integer num2;
        Integer num3;
        Integer num4;
        Integer num5;
        StringBuilder distBuilder;
        StringBuilder distBuilder2;
        StringBuilder distBuilder3 = new StringBuilder();
        if (this.mWifiDnsRecords == null || this.mWifiDnsRecords.isEmpty()) {
            num = 12;
            num2 = 11;
            num3 = 14;
            num4 = 13;
            num5 = 0;
            distBuilder = distBuilder3;
            distBuilder.append("[wifi-num:0,0,0,0,0,0,0,0,0,0,0,0,0,0,0][wifi-avg:0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]");
        } else {
            for (DnsStatEntry entry : this.mWifiDnsRecords.values()) {
                entry.calculateAvg();
            }
            num = 12;
            num3 = 14;
            distBuilder3.append(String.format("[wifi-num:%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d]", Integer.valueOf(this.mWifiDnsRecords.getOrDefault(0, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(1, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(2, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(3, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(4, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(5, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(6, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(7, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(8, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(9, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(10, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(11, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(12, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(13, new DnsStatEntry()).num), Integer.valueOf(this.mWifiDnsRecords.getOrDefault(14, new DnsStatEntry()).num)));
            num5 = 0;
            num2 = 11;
            num4 = 13;
            distBuilder = distBuilder3;
            distBuilder.append(String.format("[wifi-avg:%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d]", Long.valueOf(this.mWifiDnsRecords.getOrDefault(0, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(1, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(2, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(3, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(4, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(5, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(6, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(7, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(8, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(9, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(10, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(11, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(12, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(13, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mWifiDnsRecords.getOrDefault(14, new DnsStatEntry()).latencyAvg)));
        }
        if (this.mCellDnsRecords == null || this.mCellDnsRecords.isEmpty()) {
            distBuilder2 = distBuilder;
            distBuilder2.append("[cell-num:0,0,0,0,0,0,0,0,0,0,0,0,0,0,0][cell-avg:0,0,0,0,0,0,0,0,0,0,0,0,0,0,0]");
        } else {
            for (DnsStatEntry entry2 : this.mCellDnsRecords.values()) {
                entry2.calculateAvg();
            }
            StringBuilder distBuilder4 = distBuilder;
            Integer num6 = num;
            distBuilder4.append(String.format("[cell-num:%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d]", Integer.valueOf(this.mCellDnsRecords.getOrDefault(num5, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(1, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(2, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(3, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(4, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(5, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(6, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(7, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(8, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(9, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(10, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(num2, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(num6, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(num4, new DnsStatEntry()).num), Integer.valueOf(this.mCellDnsRecords.getOrDefault(num3, new DnsStatEntry()).num)));
            distBuilder2 = distBuilder4;
            distBuilder2.append(String.format("[cell-avg:%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d,%d]", Long.valueOf(this.mCellDnsRecords.getOrDefault(num5, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(1, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(2, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(3, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(4, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(5, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(6, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(7, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(8, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(9, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(10, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(num2, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(num6, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(num4, new DnsStatEntry()).latencyAvg), Long.valueOf(this.mCellDnsRecords.getOrDefault(num3, new DnsStatEntry()).latencyAvg)));
        }
        return distBuilder2.toString();
    }

    public boolean isDnsServerBroken() {
        return this.mPrivateDnsDetector.isDnsServerBroken();
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
