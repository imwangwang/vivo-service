package com.vivo.services.net;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ContentProvider;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.IGameNetworkLatencyInfoCallback;
import android.net.INetd;
import android.net.IVivoNetworkEventListener;
import android.net.TrafficStats;
import android.net.UidRangeParcel;
import android.net.util.NetdService;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IInterface;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.ServiceSpecificException;
import android.os.Trace;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import com.android.internal.net.IOemNetd;
import com.android.internal.net.IOemNetdUnsolicitedEventListener;
import com.android.internal.net.OemUidRangeParcel;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.common.utils.VLog;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import vivo.app.net.IVivoNetworkAssistanceService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetworkAssistanceService extends IVivoNetworkAssistanceService.Stub {
    private static final int ALL_UID = -1;
    private static final int EVENT_CALLBACK_DIED = 103;
    private static final int EVENT_NOTIFY_BINDED_NETWORK_UID = 104;
    private static final int EVENT_REGISTER_NETWORK = 101;
    private static final int EVENT_UNREGISTER_NETWORK = 102;
    private static final long MAX_TIMEOUT_GET_NETD_SERVICE = 50000;
    private static final int MSG_RESET_FIREWALL_RULES_BY_UID = 100;
    private static final int RANGE_UIDS = -100;
    private static final int RAW_CMD = -200;
    private static final String REBOOT_REASON_NETD_HANGED = "fatal: getNetd hung";
    private static final int SOFTAP_STATE_INITIALED = 1;
    private static final int SOFTAP_STATE_STARTED = 2;
    private static final String TAG = "NetworkAssistance";
    private static final String THIRD_APP_VIVO_SOFTAP_STATE = "third_app_vivo_softap_state";
    private static final int TYPE_RX_BYTES = 0;
    private static final int TYPE_RX_PACKETS = 1;
    private static final int TYPE_TX_BYTES = 2;
    private static final int TYPE_TX_PACKETS = 3;
    private static volatile VivoNetworkAssistanceService sInstance;
    private Context mContext;
    private VivoGameNetworkDiagnosis mGameNetworkDiagnosis;
    private Handler mHandler;
    private Method mMethod_clearAppUidDevStatsMap;
    private Method mMethod_isMultiNetworkMobileLimitation;
    private Method mMethod_setDevIfaceIndex;
    private Method mMethod_setMultiNetworkMobileLimitation;
    private INetd mNetdService;
    private IOemNetd mOemNetd;
    private String mPendingIface;
    private VivoNetEvolve mVNE;
    private VivoXspaceNotifier mVxn;
    private static final int[] CLEAR_UID = {0};
    static final Object mLock = new Object();
    final Object mUidRulesLock = new Object();
    private final ArrayMap<Integer, NetworkFirewallInfo> mMobileUidsFirewall = new ArrayMap<>();
    private final ArrayMap<Integer, NetworkFirewallInfo> mWifiUidsFirewall = new ArrayMap<>();
    private final ArrayMap<Integer, String> mUserChainFirewall = new ArrayMap<>();
    private final NetworkEventCallbackList<IVivoNetworkEventListener> mListeners = new NetworkEventCallbackList<>();
    private boolean mHasRegisterNetworkEvent = false;
    private final BroadcastReceiver mUidRemovedReceiver = new BroadcastReceiver() { // from class: com.vivo.services.net.VivoNetworkAssistanceService.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            int uid = intent.getIntExtra("android.intent.extra.UID", -1);
            if (uid == -1) {
                return;
            }
            boolean replacing = intent.getBooleanExtra("android.intent.extra.REPLACING", false);
            if (!replacing) {
                VivoNetworkAssistanceService.this.onUidDeletedUL(uid);
            }
        }
    };
    private ContentObserver mThirdAppSoftstateObserver = new ContentObserver(new Handler()) { // from class: com.vivo.services.net.VivoNetworkAssistanceService.2
        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            int state = Settings.Global.getInt(VivoNetworkAssistanceService.this.mContext.getContentResolver(), VivoNetworkAssistanceService.THIRD_APP_VIVO_SOFTAP_STATE, 1);
            VSlog.d(VivoNetworkAssistanceService.TAG, "third app softap state = " + state);
            if (state == 2) {
                VivoNetworkAssistanceService.this.limitMobileData();
            }
        }
    };
    private BroadcastReceiver mTehterStateReceiver = new BroadcastReceiver() { // from class: com.vivo.services.net.VivoNetworkAssistanceService.3
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VSlog.d(VivoNetworkAssistanceService.TAG, "mTehterStateReceiver intent = " + intent);
            ArrayList<String> tetheringIfaces = intent.getStringArrayListExtra("tetherArray");
            boolean hasWifiSoftAp = false;
            if (tetheringIfaces != null) {
                Iterator<String> it = tetheringIfaces.iterator();
                while (it.hasNext()) {
                    String iface = it.next();
                    VSlog.d(VivoNetworkAssistanceService.TAG, "mTehterStateReceiver iface = " + iface);
                    if (iface.contains("wlan") || iface.contains("ap")) {
                        hasWifiSoftAp = true;
                        break;
                    }
                }
            }
            int state = Settings.Global.getInt(VivoNetworkAssistanceService.this.mContext.getContentResolver(), VivoNetworkAssistanceService.THIRD_APP_VIVO_SOFTAP_STATE, 1);
            if (!hasWifiSoftAp && state == 2) {
                VSlog.d(VivoNetworkAssistanceService.TAG, "restore to initial");
                Settings.Global.putInt(VivoNetworkAssistanceService.this.mContext.getContentResolver(), VivoNetworkAssistanceService.THIRD_APP_VIVO_SOFTAP_STATE, 1);
            }
        }
    };
    private IOemNetdUnsolicitedEventListener mEventListener = new IOemNetdUnsolicitedEventListener.Stub() { // from class: com.vivo.services.net.VivoNetworkAssistanceService.4
        @Override // com.android.internal.net.IOemNetdUnsolicitedEventListener
        public void onRegistered() {
        }

        @Override // com.android.internal.net.IOemNetdUnsolicitedEventListener
        public void onBindedNetwork(int uid, int netId) {
            VivoNetworkAssistanceService.this.mHandler.sendMessage(VivoNetworkAssistanceService.this.mHandler.obtainMessage(104, uid, netId, null));
        }
    };

    public static VivoNetworkAssistanceService getInstance(Context context) {
        if (sInstance == null) {
            synchronized (mLock) {
                if (sInstance == null) {
                    sInstance = new VivoNetworkAssistanceService(context);
                }
            }
        }
        return sInstance;
    }

    private VivoNetworkAssistanceService(Context context) {
        this.mVxn = null;
        this.mContext = context;
        INetd iNetd = NetdService.get(MAX_TIMEOUT_GET_NETD_SERVICE);
        if (iNetd == null) {
            VSlog.e(TAG, "VivoNetworkAssistanceService init failed due to get netd failed!");
        } else {
            try {
                this.mNetdService = iNetd;
                this.mOemNetd = iNetd.getOemNetd() != null ? IOemNetd.Stub.asInterface(iNetd.getOemNetd()) : null;
            } catch (RemoteException | ServiceSpecificException e) {
                VSlog.e(TAG, "Failed to set Netd unsolicited event listener " + e);
            }
        }
        HandlerThread handlerThread = new HandlerThread(TAG);
        handlerThread.start();
        this.mHandler = new MyHandler(handlerThread.getLooper());
        this.mContext.registerReceiver(this.mUidRemovedReceiver, new IntentFilter("android.intent.action.UID_REMOVED"), null, this.mHandler, 2);
        this.mVxn = new VivoXspaceNotifier(handlerThread.getLooper(), this.mContext);
        Settings.Global.putInt(this.mContext.getContentResolver(), THIRD_APP_VIVO_SOFTAP_STATE, 1);
        this.mContext.getContentResolver().registerContentObserver(ContentProvider.maybeAddUserId(Settings.Global.getUriFor(THIRD_APP_VIVO_SOFTAP_STATE), ActivityManager.getCurrentUser()), false, this.mThirdAppSoftstateObserver);
        this.mContext.registerReceiver(this.mTehterStateReceiver, new IntentFilter("android.net.conn.TETHER_STATE_CHANGED"), 2);
        this.mVNE = VivoNetEvolve.getInstance(this.mContext);
        this.mGameNetworkDiagnosis = new VivoGameNetworkDiagnosis(this.mContext, handlerThread.getLooper());
    }

    private class MyHandler extends Handler {
        public MyHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 100:
                    VivoNetworkAssistanceService.this.resetUidFirewallRules(msg.arg1);
                    break;
                case 101:
                    IVivoNetworkEventListener listener = (IVivoNetworkEventListener) msg.obj;
                    VivoNetworkAssistanceService.this.mListeners.register(listener);
                    if (VivoNetworkAssistanceService.this.mListeners.getRegisteredCallbackCount() == 1) {
                        VivoNetworkAssistanceService.this.registerUnsolicitedEventListener(VivoNetworkAssistanceService.this.mEventListener);
                        break;
                    }
                    break;
                case 102:
                    IVivoNetworkEventListener listener2 = (IVivoNetworkEventListener) msg.obj;
                    try {
                        VivoNetworkAssistanceService.this.mListeners.unregister(listener2);
                    } catch (Exception e) {
                        VSlog.e(VivoNetworkAssistanceService.TAG, "EVENT_UNREGISTER_NETWORK e = " + e);
                    }
                    if (VivoNetworkAssistanceService.this.mListeners.getRegisteredCallbackCount() == 0) {
                        VivoNetworkAssistanceService.this.unregisterUnsolicitedEventListener(VivoNetworkAssistanceService.this.mEventListener);
                        break;
                    }
                    break;
                case 103:
                    if (VivoNetworkAssistanceService.this.mListeners.getRegisteredCallbackCount() == 0) {
                        VivoNetworkAssistanceService.this.unregisterUnsolicitedEventListener(VivoNetworkAssistanceService.this.mEventListener);
                        break;
                    }
                    break;
                case 104:
                    VivoNetworkAssistanceService.this.notifyBindedNetworkUid(msg.arg1, msg.arg2);
                    break;
            }
        }
    }

    private static class NetworkFirewallInfo {
        int mCallingPid;
        int mCallingUid;
        String mTime;
        int mUid;
        private static final SimpleDateFormat sFormatter = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss:SSS");
        private static final Date sDate = new Date();

        public NetworkFirewallInfo(int callingPid, int callingUid, int uid) {
            this.mCallingPid = callingPid;
            this.mCallingUid = callingUid;
            this.mUid = uid;
            sDate.setTime(System.currentTimeMillis());
            this.mTime = sFormatter.format(sDate);
        }

        public String toString() {
            return "mCallingPid/mCallingUid: " + this.mCallingPid + "/" + this.mCallingUid + ", mUid/mTime: " + this.mUid + "/" + this.mTime;
        }
    }

    @Deprecated
    public boolean setMobileUidFirewall(List uids) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        synchronized (this.mUidRulesLock) {
            if (uids == null) {
                return false;
            }
            try {
                try {
                    try {
                        int callingPid = Binder.getCallingPid();
                        int callingUid = Binder.getCallingUid();
                        long identity = Binder.clearCallingIdentity();
                        ArrayList firewallUids = (ArrayList) uids;
                        int size = firewallUids.size();
                        if (size == 0) {
                            boolean result = setOemMobileUidFirewall(CLEAR_UID);
                            if (result) {
                                this.mMobileUidsFirewall.clear();
                            }
                            if (identity != -1) {
                                Binder.restoreCallingIdentity(identity);
                            }
                            Trace.traceEnd(2097152L);
                            return result;
                        }
                        int[] uidArray = new int[size];
                        ArrayMap<Integer, NetworkFirewallInfo> newInfos = new ArrayMap<>();
                        for (int i = 0; i < size; i++) {
                            int uid = ((Integer) firewallUids.get(i)).intValue();
                            if (!UserHandle.isApp(uid)) {
                                throw new IllegalArgumentException("cannot apply policy to UID " + uid);
                            }
                            uidArray[i] = uid;
                            newInfos.put(Integer.valueOf(uid), new NetworkFirewallInfo(callingPid, callingUid, uid));
                        }
                        if (Trace.isTagEnabled(2097152L)) {
                            Trace.traceBegin(2097152L, "setMobileUidFirewall");
                        }
                        boolean result2 = setOemMobileUidFirewall(uidArray);
                        if (result2) {
                            this.mMobileUidsFirewall.clear();
                            this.mMobileUidsFirewall.putAll((ArrayMap<? extends Integer, ? extends NetworkFirewallInfo>) newInfos);
                        }
                        if (identity != -1) {
                            Binder.restoreCallingIdentity(identity);
                        }
                        Trace.traceEnd(2097152L);
                        return result2;
                    } catch (IllegalStateException e) {
                        VLog.wtf(TAG, "problem setting wifi uid rules", e);
                        if (-1 != -1) {
                            Binder.restoreCallingIdentity(-1L);
                        }
                        Trace.traceEnd(2097152L);
                        return false;
                    } catch (NumberFormatException e2) {
                        throw new IllegalArgumentException("Argument error");
                    }
                } catch (ClassCastException e3) {
                    VLog.e(TAG, "e = " + e3);
                    throw new IllegalArgumentException("Argument error");
                }
            } catch (Throwable th) {
                if (-1 != -1) {
                    Binder.restoreCallingIdentity(-1L);
                }
                Trace.traceEnd(2097152L);
                throw th;
            }
        }
    }

    @Deprecated
    public boolean setWifiUidFirewall(List uids) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        synchronized (this.mUidRulesLock) {
            if (uids == null) {
                return false;
            }
            try {
                try {
                    try {
                        int callingPid = Binder.getCallingPid();
                        int callingUid = Binder.getCallingUid();
                        long identity = Binder.clearCallingIdentity();
                        ArrayList firewallUids = (ArrayList) uids;
                        int size = firewallUids.size();
                        if (size == 0) {
                            boolean result = setOemWifiUidFirewall(CLEAR_UID);
                            if (result) {
                                this.mWifiUidsFirewall.clear();
                            }
                            if (identity != -1) {
                                Binder.restoreCallingIdentity(identity);
                            }
                            Trace.traceEnd(2097152L);
                            return result;
                        }
                        int[] uidArray = new int[size];
                        ArrayMap<Integer, NetworkFirewallInfo> newInfos = new ArrayMap<>();
                        for (int i = 0; i < size; i++) {
                            int uid = ((Integer) firewallUids.get(i)).intValue();
                            if (!UserHandle.isApp(uid)) {
                                throw new IllegalArgumentException("cannot apply policy to UID " + uid);
                            }
                            uidArray[i] = uid;
                            newInfos.put(Integer.valueOf(uid), new NetworkFirewallInfo(callingPid, callingUid, uid));
                        }
                        if (Trace.isTagEnabled(2097152L)) {
                            Trace.traceBegin(2097152L, "setWifiUidFirewall");
                        }
                        boolean result2 = setOemWifiUidFirewall(uidArray);
                        if (result2) {
                            this.mWifiUidsFirewall.clear();
                            this.mWifiUidsFirewall.putAll((ArrayMap<? extends Integer, ? extends NetworkFirewallInfo>) newInfos);
                        }
                        if (identity != -1) {
                            Binder.restoreCallingIdentity(identity);
                        }
                        Trace.traceEnd(2097152L);
                        return result2;
                    } catch (IllegalStateException e) {
                        VLog.wtf(TAG, "problem setting wifi uid rules", e);
                        if (-1 != -1) {
                            Binder.restoreCallingIdentity(-1L);
                        }
                        Trace.traceEnd(2097152L);
                        return false;
                    } catch (NumberFormatException e2) {
                        throw new IllegalArgumentException("Argument error");
                    }
                } catch (ClassCastException e3) {
                    VLog.e(TAG, "e = " + e3);
                    throw new IllegalArgumentException("Argument error");
                }
            } catch (Throwable th) {
                if (-1 != -1) {
                    Binder.restoreCallingIdentity(-1L);
                }
                Trace.traceEnd(2097152L);
                throw th;
            }
        }
    }

    @Deprecated
    public boolean setUidFirewallForUserChain(int networkType, String chain, List uids) {
        boolean result;
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        synchronized (this.mUidRulesLock) {
            if (Trace.isTagEnabled(2097152L)) {
                Trace.traceBegin(2097152L, "setUidFirewallForUserChain: " + chain + "/" + networkType);
            }
            long identity = -1;
            if (!TextUtils.isEmpty(chain)) {
                try {
                    if (uids != null) {
                        try {
                            int callingUid = Binder.getCallingUid();
                            identity = Binder.clearCallingIdentity();
                            ArrayList firewallUids = (ArrayList) uids;
                            int size = firewallUids.size();
                            int[] uidArray = new int[size];
                            for (int i = 0; i < size; i++) {
                                int uid = ((Integer) firewallUids.get(i)).intValue();
                                if (uid < 0 && (i != 0 || (uid != -1 && uid != -100 && uid != -200))) {
                                    throw new IllegalArgumentException("cannot apply policy to UID " + uid);
                                }
                                uidArray[i] = uid;
                            }
                            if (size == 0) {
                                result = setOemUidFirewallForUserChain(networkType, chain, CLEAR_UID);
                            } else {
                                boolean result2 = setOemUidFirewallForUserChain(networkType, chain, uidArray);
                                result = result2;
                            }
                            this.mUserChainFirewall.put(Integer.valueOf(callingUid), chain);
                        } catch (IllegalStateException e) {
                            VLog.wtf(TAG, "problem setUidFirewallForUserChain", e);
                            if (identity != -1) {
                                Binder.restoreCallingIdentity(identity);
                            }
                            Trace.traceEnd(2097152L);
                            return false;
                        } catch (NumberFormatException e2) {
                            throw new IllegalArgumentException("Argument error");
                        }
                    }
                } finally {
                    if (identity != -1) {
                        Binder.restoreCallingIdentity(identity);
                    }
                    Trace.traceEnd(2097152L);
                }
            }
            throw new IllegalArgumentException("Argument error");
        }
        return result;
    }

    public boolean setMobileUidsFirewall(int[] uids) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        synchronized (this.mUidRulesLock) {
            if (uids == null) {
                return false;
            }
            try {
                try {
                    try {
                        int callingPid = Binder.getCallingPid();
                        int callingUid = Binder.getCallingUid();
                        long identity = Binder.clearCallingIdentity();
                        int size = uids.length;
                        if (size == 0) {
                            boolean result = setOemMobileUidFirewall(CLEAR_UID);
                            if (result) {
                                this.mMobileUidsFirewall.clear();
                            }
                            if (identity != -1) {
                                Binder.restoreCallingIdentity(identity);
                            }
                            Trace.traceEnd(2097152L);
                            return result;
                        }
                        ArrayMap<Integer, NetworkFirewallInfo> newInfos = new ArrayMap<>();
                        for (int uid : uids) {
                            if (!UserHandle.isApp(uid)) {
                                throw new IllegalArgumentException("cannot apply policy to UID " + uid);
                            }
                            newInfos.put(Integer.valueOf(uid), new NetworkFirewallInfo(callingPid, callingUid, uid));
                        }
                        if (Trace.isTagEnabled(2097152L)) {
                            Trace.traceBegin(2097152L, "setMobileUidFirewall");
                        }
                        boolean result2 = setOemMobileUidFirewall(uids);
                        if (result2) {
                            this.mMobileUidsFirewall.clear();
                            this.mMobileUidsFirewall.putAll((ArrayMap<? extends Integer, ? extends NetworkFirewallInfo>) newInfos);
                        }
                        if (identity != -1) {
                            Binder.restoreCallingIdentity(identity);
                        }
                        Trace.traceEnd(2097152L);
                        return result2;
                    } catch (ClassCastException e) {
                        VLog.e(TAG, "e = " + e);
                        throw new IllegalArgumentException("Argument error");
                    } catch (IllegalStateException e2) {
                        VLog.wtf(TAG, "problem setting wifi uid rules", e2);
                        if (-1 != -1) {
                            Binder.restoreCallingIdentity(-1L);
                        }
                        Trace.traceEnd(2097152L);
                        return false;
                    }
                } catch (NumberFormatException e3) {
                    throw new IllegalArgumentException("Argument error");
                }
            } catch (Throwable th) {
                if (-1 != -1) {
                    Binder.restoreCallingIdentity(-1L);
                }
                Trace.traceEnd(2097152L);
                throw th;
            }
        }
    }

    public boolean setWifiUidsFirewall(int[] uids) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        synchronized (this.mUidRulesLock) {
            if (uids == null) {
                return false;
            }
            try {
                try {
                    try {
                        int callingPid = Binder.getCallingPid();
                        int callingUid = Binder.getCallingUid();
                        long identity = Binder.clearCallingIdentity();
                        int size = uids.length;
                        if (size == 0) {
                            boolean result = setOemWifiUidFirewall(CLEAR_UID);
                            if (result) {
                                this.mWifiUidsFirewall.clear();
                            }
                            if (identity != -1) {
                                Binder.restoreCallingIdentity(identity);
                            }
                            Trace.traceEnd(2097152L);
                            return result;
                        }
                        ArrayMap<Integer, NetworkFirewallInfo> newInfos = new ArrayMap<>();
                        for (int uid : uids) {
                            if (!UserHandle.isApp(uid)) {
                                throw new IllegalArgumentException("cannot apply policy to UID " + uid);
                            }
                            newInfos.put(Integer.valueOf(uid), new NetworkFirewallInfo(callingPid, callingUid, uid));
                        }
                        if (Trace.isTagEnabled(2097152L)) {
                            Trace.traceBegin(2097152L, "setWifiUidFirewall");
                        }
                        boolean result2 = setOemWifiUidFirewall(uids);
                        if (result2) {
                            this.mWifiUidsFirewall.clear();
                            this.mWifiUidsFirewall.putAll((ArrayMap<? extends Integer, ? extends NetworkFirewallInfo>) newInfos);
                        }
                        if (identity != -1) {
                            Binder.restoreCallingIdentity(identity);
                        }
                        Trace.traceEnd(2097152L);
                        return result2;
                    } catch (ClassCastException e) {
                        VLog.e(TAG, "e = " + e);
                        throw new IllegalArgumentException("Argument error");
                    } catch (IllegalStateException e2) {
                        VLog.wtf(TAG, "problem setting wifi uid rules", e2);
                        if (-1 != -1) {
                            Binder.restoreCallingIdentity(-1L);
                        }
                        Trace.traceEnd(2097152L);
                        return false;
                    }
                } catch (NumberFormatException e3) {
                    throw new IllegalArgumentException("Argument error");
                }
            } catch (Throwable th) {
                if (-1 != -1) {
                    Binder.restoreCallingIdentity(-1L);
                }
                Trace.traceEnd(2097152L);
                throw th;
            }
        }
    }

    public boolean setUidsFirewallForUserChain(int networkType, String chain, int[] uids) {
        boolean result;
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        synchronized (this.mUidRulesLock) {
            if (Trace.isTagEnabled(2097152L)) {
                Trace.traceBegin(2097152L, "setUidFirewallForUserChain: " + chain + "/" + networkType);
            }
            if (!TextUtils.isEmpty(chain)) {
                try {
                    if (uids != null) {
                        try {
                            try {
                                int callingUid = Binder.getCallingUid();
                                long identity = Binder.clearCallingIdentity();
                                int size = uids.length;
                                for (int i = 0; i < size; i++) {
                                    int uid = uids[i];
                                    if (uid < 0 && (i != 0 || (uid != -1 && uid != -100 && uid != -200))) {
                                        throw new IllegalArgumentException("cannot apply policy to UID " + uid);
                                    }
                                }
                                if (size == 0) {
                                    result = setOemUidFirewallForUserChain(networkType, chain, CLEAR_UID);
                                } else {
                                    boolean result2 = setOemUidFirewallForUserChain(networkType, chain, uids);
                                    result = result2;
                                }
                                this.mUserChainFirewall.put(Integer.valueOf(callingUid), chain);
                                if (identity != -1) {
                                    Binder.restoreCallingIdentity(identity);
                                }
                                Trace.traceEnd(2097152L);
                            } catch (IllegalStateException e) {
                                VLog.wtf(TAG, "problem setUidFirewallForUserChain", e);
                                if (-1 != -1) {
                                    Binder.restoreCallingIdentity(-1L);
                                }
                                Trace.traceEnd(2097152L);
                                return false;
                            }
                        } catch (NumberFormatException e2) {
                            throw new IllegalArgumentException("Argument error");
                        }
                    }
                } catch (Throwable th) {
                    if (-1 != -1) {
                        Binder.restoreCallingIdentity(-1L);
                    }
                    Trace.traceEnd(2097152L);
                    throw th;
                }
            }
            throw new IllegalArgumentException("Argument error");
        }
        return result;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onUidDeletedUL(int uid) {
        synchronized (this.mUidRulesLock) {
            if (this.mMobileUidsFirewall.get(Integer.valueOf(uid)) == null && this.mWifiUidsFirewall.get(Integer.valueOf(uid)) == null) {
                return;
            }
            this.mMobileUidsFirewall.remove(Integer.valueOf(uid));
            this.mWifiUidsFirewall.remove(Integer.valueOf(uid));
            this.mHandler.obtainMessage(100, uid, 0).sendToTarget();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetUidFirewallRules(int uid) {
        synchronized (this.mUidRulesLock) {
            if (this.mMobileUidsFirewall.get(Integer.valueOf(uid)) == null) {
                setOemMobileUidRule(uid, true);
            }
            if (this.mWifiUidsFirewall.get(Integer.valueOf(uid)) == null) {
                setOemWifiUidRule(uid, true);
            }
        }
    }

    private boolean setOemMobileUidFirewall(int[] uids) {
        try {
            if (this.mOemNetd != null) {
                return this.mOemNetd.firewallSetMobileUids(uids);
            }
            VSlog.e(TAG, "mOemNetd is null! ");
            return false;
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    private void setOemMobileUidRule(int uid, boolean allow) {
        try {
            if (this.mOemNetd == null) {
                VSlog.e(TAG, "mOemNetd is null! ");
            } else {
                this.mOemNetd.firewallSetMobileUidRule(uid, allow);
            }
        } catch (RemoteException | ServiceSpecificException e) {
            VSlog.e(TAG, "setOemMobileUidRule failed e = " + e.toString());
        }
    }

    private boolean setOemWifiUidFirewall(int[] uids) {
        try {
            if (this.mOemNetd != null) {
                return this.mOemNetd.firewallSetWifiUids(uids);
            }
            VSlog.e(TAG, "mOemNetd is null! ");
            return false;
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    private void setOemWifiUidRule(int uid, boolean allow) {
        try {
            if (this.mOemNetd == null) {
                VSlog.e(TAG, "mOemNetd is null! ");
            } else {
                this.mOemNetd.firewallSetWifiUidRule(uid, allow);
            }
        } catch (RemoteException | ServiceSpecificException e) {
            VSlog.e(TAG, "setOemWifiUidRule failed e = " + e.toString());
        }
    }

    private boolean setOemUidFirewallForUserChain(int networkType, String chain, int[] uids) {
        try {
            if (this.mOemNetd != null) {
                return this.mOemNetd.firewallSetUidForUserChain(networkType, chain, uids);
            }
            VSlog.e(TAG, "mOemNetd is null! ");
            return false;
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    @Deprecated
    public void closeSockets(List uids, List exemptUids) {
        UidRangeParcel[] ranges;
        int[] closeExemptUids;
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        synchronized (this.mUidRulesLock) {
            long identity = -1;
            try {
                try {
                    int callingUid = Binder.getCallingUid();
                    VSlog.d(TAG, "close Sockets by callingUid: " + callingUid);
                    identity = Binder.clearCallingIdentity();
                    ArrayList closeUids = (ArrayList) uids;
                    if (closeUids == null) {
                        throw new IllegalArgumentException("cannot apply null uids");
                    }
                    int size = closeUids.size();
                    if (size > 0) {
                        if (((Integer) closeUids.get(0)).intValue() == -1) {
                            if (size != 3) {
                                throw new IllegalArgumentException("Argument unexcepted");
                            }
                            int start = ((Integer) closeUids.get(1)).intValue();
                            int stop = ((Integer) closeUids.get(2)).intValue();
                            if (start >= 10000 && stop >= start) {
                                ranges = new UidRangeParcel[]{new UidRangeParcel(start, stop)};
                                if (exemptUids == null) {
                                    closeExemptUids = new int[0];
                                } else {
                                    ArrayList exempts = (ArrayList) exemptUids;
                                    int exemptsSize = exempts.size();
                                    closeExemptUids = new int[exempts.size()];
                                    for (int i = 0; i < exemptsSize; i++) {
                                        int uid = ((Integer) exempts.get(i)).intValue();
                                        if (!UserHandle.isApp(uid)) {
                                            throw new IllegalArgumentException("cannot apply to UID " + uid);
                                        }
                                        closeExemptUids[i] = uid;
                                    }
                                }
                            } else {
                                throw new IllegalArgumentException("cannot apply uid + " + start + " to uid " + stop);
                            }
                        } else {
                            ranges = new UidRangeParcel[size];
                            closeExemptUids = new int[0];
                            for (int i2 = 0; i2 < size; i2++) {
                                int uid2 = ((Integer) closeUids.get(i2)).intValue();
                                if (!UserHandle.isApp(uid2)) {
                                    throw new IllegalArgumentException("cannot apply to UID " + uid2);
                                }
                                ranges[i2] = new UidRangeParcel(uid2, uid2);
                            }
                        }
                        closeSockets(ranges, closeExemptUids);
                    }
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Argument error");
                }
            } finally {
                if (identity != -1) {
                    Binder.restoreCallingIdentity(identity);
                }
            }
        }
    }

    public void closeSocketsByUids(int[] uids, int[] exemptUids) {
        UidRangeParcel[] ranges;
        int[] closeExemptUids;
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        synchronized (this.mUidRulesLock) {
            long identity = -1;
            try {
                try {
                    int callingUid = Binder.getCallingUid();
                    VSlog.d(TAG, "close Sockets by callingUid: " + callingUid);
                    identity = Binder.clearCallingIdentity();
                    if (uids == null) {
                        throw new IllegalArgumentException("cannot apply null uids");
                    }
                    int size = uids.length;
                    if (size > 0) {
                        if (uids[0] == -1) {
                            if (size != 3) {
                                throw new IllegalArgumentException("Argument unexcepted");
                            }
                            int start = uids[1];
                            int stop = uids[2];
                            if (start >= 10000 && stop >= start) {
                                ranges = new UidRangeParcel[]{new UidRangeParcel(start, stop)};
                                if (exemptUids == null) {
                                    closeExemptUids = new int[0];
                                } else {
                                    int exemptsSize = exemptUids.length;
                                    closeExemptUids = new int[exemptsSize];
                                    for (int i = 0; i < exemptsSize; i++) {
                                        int uid = exemptUids[i];
                                        if (!UserHandle.isApp(uid)) {
                                            throw new IllegalArgumentException("cannot apply to UID " + uid);
                                        }
                                        closeExemptUids[i] = uid;
                                    }
                                }
                            } else {
                                throw new IllegalArgumentException("cannot apply uid + " + start + " to uid " + stop);
                            }
                        } else {
                            ranges = new UidRangeParcel[size];
                            closeExemptUids = new int[0];
                            for (int i2 = 0; i2 < size; i2++) {
                                int uid2 = uids[i2];
                                if (!UserHandle.isApp(uid2)) {
                                    throw new IllegalArgumentException("cannot apply to UID " + uid2);
                                }
                                ranges[i2] = new UidRangeParcel(uid2, uid2);
                            }
                        }
                        closeSockets(ranges, closeExemptUids);
                    }
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Argument error");
                }
            } finally {
                if (identity != -1) {
                    Binder.restoreCallingIdentity(identity);
                }
            }
        }
    }

    private void closeSockets(UidRangeParcel[] ranges, int[] exemptUids) {
        if (ranges != null && ranges.length > 0) {
            try {
                if (this.mOemNetd != null) {
                    this.mOemNetd.socketDestroy(toOemUidRangeParcel(ranges), exemptUids);
                } else {
                    VSlog.e(TAG, "mOemNetd is null! ");
                }
            } catch (RemoteException | ServiceSpecificException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static OemUidRangeParcel[] toOemUidRangeParcel(UidRangeParcel[] uidRangeParcels) {
        OemUidRangeParcel[] oemUidRangeParcels = new OemUidRangeParcel[uidRangeParcels.length];
        for (int i = 0; i < uidRangeParcels.length; i++) {
            oemUidRangeParcels[i] = new OemUidRangeParcel(uidRangeParcels[i].start, uidRangeParcels[i].stop);
        }
        return oemUidRangeParcels;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void limitMobileData() {
        try {
            if (this.mOemNetd == null) {
                VSlog.e(TAG, "mOemNetd is null! ");
            } else {
                this.mOemNetd.limitMobileData();
            }
        } catch (RemoteException | ServiceSpecificException e) {
            VSlog.e(TAG, "limitMobileData failed e = " + e.toString());
        }
    }

    public void enableVpnFirewall(int networkType, boolean enable) {
        try {
            if (this.mOemNetd == null) {
                VSlog.e(TAG, "mOemNetd is null! ");
            } else {
                this.mOemNetd.firewallenableVpnChains(networkType, enable);
            }
        } catch (RemoteException | ServiceSpecificException e) {
            VSlog.e(TAG, "enableVpnFirewall failed + e = " + e.toString());
        }
    }

    public void requestNetLimit(int callerPriority, Map requestedUids) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        if (requestedUids != null && !requestedUids.isEmpty() && (requestedUids.keySet().stream().findFirst().get() instanceof Integer) && (requestedUids.values().stream().findFirst().get() instanceof Integer) && this.mVNE != null) {
            this.mVNE.requestNetLimit(callerPriority, requestedUids);
        }
    }

    public void cancelNetLimit(int callerPriority, List canceledUids) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        if (canceledUids != null && !canceledUids.isEmpty() && (canceledUids.stream().findFirst().get() instanceof Integer) && this.mVNE != null) {
            this.mVNE.cancelNetLimit(callerPriority, canceledUids);
        }
    }

    public void clearAllNetLimit(int callerPriority) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        if (this.mVNE != null) {
            this.mVNE.clearAllNetLimit(callerPriority);
        }
    }

    public void requestVpnProtect() {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        if (this.mVNE != null) {
            this.mVNE.requestVpnProtect();
        }
    }

    public String[] getNetQosStatus() {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        if (this.mVNE != null) {
            return this.mVNE.getNetQosStatus();
        }
        return new String[0];
    }

    private class NetworkEventCallbackList<T extends IInterface> extends RemoteCallbackList<T> {
        private NetworkEventCallbackList() {
        }

        @Override // android.os.RemoteCallbackList
        public void onCallbackDied(T callback, Object cookie) {
            VivoNetworkAssistanceService.this.mHandler.sendMessage(VivoNetworkAssistanceService.this.mHandler.obtainMessage(103));
        }
    }

    public void registerNetworkEventListener(IVivoNetworkEventListener listener) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        if (listener != null) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(101, listener));
        }
    }

    public void unregisterNetworkEventListener(IVivoNetworkEventListener listener) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        if (listener != null) {
            this.mHandler.sendMessage(this.mHandler.obtainMessage(102, listener));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerUnsolicitedEventListener(IOemNetdUnsolicitedEventListener listener) {
        if (this.mHasRegisterNetworkEvent) {
            return;
        }
        try {
            if (this.mOemNetd == null) {
                VSlog.e(TAG, "mOemNetd is null! ");
            } else {
                this.mOemNetd.registerOemUnsolicitedEventListener(listener);
                this.mHasRegisterNetworkEvent = true;
                if (!TextUtils.isEmpty(this.mPendingIface)) {
                    setDevIfaceIndex(this.mPendingIface, true);
                }
            }
        } catch (RemoteException | ServiceSpecificException e) {
            VSlog.e(TAG, "registerUnsolicitedEventListener failed + e = " + e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unregisterUnsolicitedEventListener(IOemNetdUnsolicitedEventListener listener) {
        if (!this.mHasRegisterNetworkEvent) {
            return;
        }
        try {
            if (this.mOemNetd == null) {
                VSlog.e(TAG, "mOemNetd is null! ");
            } else {
                this.mOemNetd.unregisterOemUnsolicitedEventListener(listener);
                this.mHasRegisterNetworkEvent = false;
            }
        } catch (RemoteException | ServiceSpecificException e) {
            VSlog.e(TAG, "unregisterUnsolicitedEventListener failed + e = " + e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyBindedNetworkUid(int uid, int netId) {
        int n = this.mListeners.beginBroadcast();
        for (int i = 0; i < n; i++) {
            try {
                try {
                    IVivoNetworkEventListener listener = this.mListeners.getBroadcastItem(i);
                    if (listener != null) {
                        listener.onBindedNetwork(uid, netId);
                    }
                } catch (Exception e) {
                    VSlog.e(TAG, "e: " + e);
                }
            } finally {
                this.mListeners.finishBroadcast();
            }
        }
    }

    public void initMethod() throws ClassNotFoundException {
        if (this.mMethod_setDevIfaceIndex == null) {
            try {
                Class clazz = Class.forName("android.net.IConnectivityManager$Stub");
                this.mMethod_setDevIfaceIndex = clazz.getMethod("setDevIfaceIndex", String.class, Boolean.TYPE);
                this.mMethod_setDevIfaceIndex.setAccessible(true);
                this.mMethod_clearAppUidDevStatsMap = clazz.getMethod("clearAppUidDevStatsMap", new Class[0]);
                this.mMethod_clearAppUidDevStatsMap.setAccessible(true);
            } catch (Exception e) {
                VSlog.e(TAG, "getMethod failed = " + e.toString());
            }
        }
    }

    private void invokeSetDevIfaceIndexMethod(String iface, boolean collect) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        if (this.mMethod_setDevIfaceIndex != null) {
            try {
                this.mMethod_setDevIfaceIndex.invoke(ServiceManager.getService("connectivity"), iface, Boolean.valueOf(collect));
            } catch (Exception e) {
                VSlog.e(TAG, "invokeMethod failed = " + e.toString());
            }
        }
    }

    private void invokeClearAppUidDevStatsMap() throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        if (this.mMethod_clearAppUidDevStatsMap != null) {
            try {
                this.mMethod_clearAppUidDevStatsMap.invoke(ServiceManager.getService("connectivity"), new Object[0]);
            } catch (Exception e) {
                VSlog.e(TAG, "invokeMethod failed = " + e.toString());
            }
        }
    }

    public void setDevIfaceIndex(final String iface, final boolean collect) {
        VSlog.d(TAG, "setDevIfaceIndex iface = " + iface + ", collect = " + collect);
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.net.VivoNetworkAssistanceService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
                this.f$0.lambda$setDevIfaceIndex$0(collect, iface);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setDevIfaceIndex$0(boolean collect, String iface) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        if (collect && !this.mHasRegisterNetworkEvent) {
            this.mPendingIface = iface;
            VSlog.d(TAG, "Nobody listen network event.");
        } else {
            this.mPendingIface = null;
        }
        if (!collect) {
            invokeClearAppUidDevStatsMap();
        }
        if (this.mMethod_setDevIfaceIndex == null) {
            VSlog.e(TAG, "setDevIfaceIndex is null");
        } else {
            invokeSetDevIfaceIndexMethod(iface, collect);
        }
    }

    public long getUidStats(int uid, int type) {
        try {
            try {
                long identity = Binder.clearCallingIdentity();
                switch (type) {
                    case 0:
                        long uidRxBytes = TrafficStats.getUidRxBytes(uid);
                        if (identity != -1) {
                            Binder.restoreCallingIdentity(identity);
                        }
                        return uidRxBytes;
                    case 1:
                        long uidRxPackets = TrafficStats.getUidRxPackets(uid);
                        if (identity != -1) {
                            Binder.restoreCallingIdentity(identity);
                        }
                        return uidRxPackets;
                    case 2:
                        long uidTxBytes = TrafficStats.getUidTxBytes(uid);
                        if (identity != -1) {
                            Binder.restoreCallingIdentity(identity);
                        }
                        return uidTxBytes;
                    case 3:
                        long uidTxPackets = TrafficStats.getUidTxPackets(uid);
                        if (identity != -1) {
                            Binder.restoreCallingIdentity(identity);
                        }
                        return uidTxPackets;
                    default:
                        if (identity != -1) {
                            Binder.restoreCallingIdentity(identity);
                        }
                        return 0L;
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to getUidStats e = " + e.toString());
                if (-1 != -1) {
                    Binder.restoreCallingIdentity(-1L);
                }
                return 0L;
            }
        } catch (Throwable th) {
            if (-1 != -1) {
                Binder.restoreCallingIdentity(-1L);
            }
            throw th;
        }
    }

    public void closeSocketsByAddr(String addrstr, boolean exceptBind, int netId, int permission) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        VSlog.d(TAG, "closeSocketsByAddr addrstr = " + addrstr + ", exceptBind = " + exceptBind + ", netId = " + netId + ", permission = " + permission);
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.socketDestroyByAddr(addrstr, exceptBind, netId, permission);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void setIpForwardingEnabled(boolean enable, String requester) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        VSlog.d(TAG, "setIpForwardingEnabled enable = " + enable + ", requester = " + requester);
        try {
            if (enable) {
                this.mNetdService.ipfwdEnableForwarding(requester);
            } else {
                this.mNetdService.ipfwdDisableForwarding(requester);
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    public void setIMSProtect(String[] addrs) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MODIFY_PHONE_STATE", TAG);
        VSlog.e(TAG, "setIMSProtect");
        try {
            if (this.mOemNetd != null) {
                this.mOemNetd.setIMSProtect(addrs);
            } else {
                VSlog.e(TAG, "mOemNetd is null! ");
            }
        } catch (RemoteException | ServiceSpecificException e) {
            throw new IllegalStateException(e);
        }
    }

    private void initLimitationMethod() throws ClassNotFoundException {
        if (this.mMethod_setMultiNetworkMobileLimitation == null) {
            try {
                Class clazz = Class.forName("android.net.IConnectivityManager$Stub");
                this.mMethod_setMultiNetworkMobileLimitation = clazz.getMethod("setMultiNetworkMobileLimitation", Boolean.TYPE);
                this.mMethod_setMultiNetworkMobileLimitation.setAccessible(true);
                this.mMethod_isMultiNetworkMobileLimitation = clazz.getMethod("isMultiNetworkMobileLimitation", new Class[0]);
                this.mMethod_isMultiNetworkMobileLimitation.setAccessible(true);
            } catch (Exception e) {
                VSlog.e(TAG, "getMethod failed = " + e.toString());
            }
        }
    }

    private void invokeSetMultiNetworkMobileLimitationMethod(boolean limitation) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
        if (this.mMethod_setMultiNetworkMobileLimitation != null) {
            try {
                this.mMethod_setMultiNetworkMobileLimitation.invoke(ServiceManager.getService("connectivity"), Boolean.valueOf(limitation));
            } catch (Exception e) {
                VSlog.e(TAG, "invokeMethod failed = " + e.toString());
            }
        }
    }

    private boolean invokeIsMultiNetworkMobileLimitationMethod() {
        if (this.mMethod_isMultiNetworkMobileLimitation != null) {
            try {
                return ((Boolean) this.mMethod_isMultiNetworkMobileLimitation.invoke(ServiceManager.getService("connectivity"), null)).booleanValue();
            } catch (Exception e) {
                VSlog.e(TAG, "invokeMethod failed = " + e.toString());
                return false;
            }
        }
        return false;
    }

    public void setMultiNetworkMobileLimitation(boolean limitation) throws IllegalAccessException, ClassNotFoundException, IllegalArgumentException, InvocationTargetException {
        VSlog.d(TAG, "setMultiNetworkMobileLimitation = " + limitation);
        initLimitationMethod();
        invokeSetMultiNetworkMobileLimitationMethod(limitation);
    }

    public boolean isMultiNetworkMobileLimitation() throws ClassNotFoundException {
        initLimitationMethod();
        boolean isLimitation = invokeIsMultiNetworkMobileLimitationMethod();
        return isLimitation;
    }

    public boolean isDnsServerBroken() {
        VivoNetEvolve vivoNetEvolve = VivoNetEvolve.getInstance();
        return vivoNetEvolve.isDnsServerBroken();
    }

    public void triggerGameNetworkLatencyUpdate(String pkg, boolean isPeriodLatencyEnable) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        this.mGameNetworkDiagnosis.triggerGameNetworkLatencyUpdate(pkg, isPeriodLatencyEnable);
    }

    public void registerGameNetworkInfoCallback(IGameNetworkLatencyInfoCallback callback) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        this.mGameNetworkDiagnosis.registerGameNetworkInfoCallback(callback);
    }

    public void unregisterGameNetworkInfoCallback(IGameNetworkLatencyInfoCallback callback) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        this.mGameNetworkDiagnosis.unregisterGameNetworkInfoCallback(callback);
    }

    public Bundle getGameLatencyInfo(String pkg) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        return this.mGameNetworkDiagnosis.getGameLatencyInfo(pkg);
    }

    public int getGameCurrentOptimization(String pkg) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        return this.mGameNetworkDiagnosis.getGameCurrentOptimization(pkg);
    }

    public void notifyGameNetworkOptimize(String pkg, int optimizeType, boolean enabled, int reverseLatency) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        this.mGameNetworkDiagnosis.notifyGameNetworkOptimize(pkg, optimizeType, enabled, reverseLatency);
    }

    public void notifyGameLatency(String pkg, int latency, int networkType, String serverIp) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        this.mGameNetworkDiagnosis.notifyGameLatency(pkg, latency, networkType, serverIp);
    }

    public boolean isGameCubeNetworkDisplaySupported() {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        return this.mGameNetworkDiagnosis.isGameCubeNetworkDisplaySupported();
    }

    public List<String> getSupportGameList(int type) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        return this.mGameNetworkDiagnosis.getSupportGameList(type);
    }

    public boolean isClosingExtraSubSupported() {
        this.mContext.enforceCallingOrSelfPermission("android.permission.MANAGE_NETWORK_POLICY", TAG);
        return this.mGameNetworkDiagnosis.isClosingExtraSubSupported();
    }
}
