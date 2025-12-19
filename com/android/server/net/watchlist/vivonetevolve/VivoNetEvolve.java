package com.android.server.net.watchlist.vivonetevolve;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.net.ConnectivityManager;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.util.FtFeature;
import com.android.server.connectivity.Vpn;
import com.android.server.net.VivoNetworkStatsWrapper;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor;
import com.android.server.net.watchlist.vivonetevolve.common.DefaultNetworkWatcher;
import com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher;
import com.android.server.net.watchlist.vivonetevolve.netaccelerator.VivoNetAcceleratorServer;
import com.android.server.net.watchlist.vivonetevolve.netdiag.VivoNetDiagServer;
import com.android.server.net.watchlist.vivonetevolve.netlimit.NetLimitAction;
import com.android.server.net.watchlist.vivonetevolve.netlimit.VivoNetLimitServer;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoKernelChannel;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgDispatcher;
import com.android.server.net.watchlist.vivonetevolve.netproc.VivoNetProcMonitorServer;
import com.android.server.net.watchlist.vivonetevolve.netqoe.VivoNetQoeServer;
import com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer;
import com.android.server.net.watchlist.vivonetevolve.netsched.NetSchedInitializer;
import com.android.server.net.watchlist.vivonetevolve.netsyn.VivoNetSynServer;
import com.android.server.net.watchlist.vivonetevolve.nettoast.VivoNetToastServer;
import com.android.server.net.watchlist.vivonetevolve.vlqoe.VivoVLQoeServer;
import com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnAnalyser;
import com.android.server.net.watchlist.vivonetevolve.vpn.VivoVpnProtector;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetEvolve implements VivoNetEvolveConstants {
    private static final int EVENT_INIT_ALL_MODULES = 2;
    private static final int EVENT_VDC_ALARM_SCHEDULED = 1;
    private static final String INTENT_NETWORK_ANALYSER_VDC_ALARM = "com.vivo.intent.action.NETWORK_ANALYSER_VDC_SCHEDULED";
    public static final int MAX_INIT_RETRY_TIME = 20;
    public static final long RETRY_INTERVAL_UNIT = 2000;
    private static final String TAG = "VNE";
    private static final int VNE_STATUS_INIT_COMPELETED = 2;
    private static final int VNE_STATUS_IN_INITING = 1;
    private static final int VNE_STATUS_NOT_INITED = 0;
    private AlarmManager mAlarmManager;
    private Context mContext;
    private EvolveHandler mHandler;
    private static int s_VNE_INIT_STATUS = 0;
    private static VivoNetEvolve sMe = null;
    private final BroadcastReceiver mIntentReceiver = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action.equals(VivoNetEvolve.INTENT_NETWORK_ANALYSER_VDC_ALARM) && VivoNetEvolve.this.mHandler != null && !VivoNetEvolve.this.mHandler.hasMessages(1)) {
                VivoNetEvolve.this.mHandler.sendMessage(VivoNetEvolve.this.mHandler.obtainMessage(1));
            }
        }
    };
    private int mInitRetryTime = 0;
    private VivoNetEvolveConfig mVneConf = null;
    private VivoNetTrafficMonitor mVivoNetTrafficMonitor = null;
    private VivoNetValidChecker mVivoNetValidChecker = null;
    private VivoUidStateMonitor mVivoUidStateMonitor = null;
    private VivoDnsAnalyser mVivoDnsAnalyser = null;
    private VivoVpnAnalyser mVivoVpnAnalyser = null;
    private VivoVpnProtector mVivoVpnProtector = null;
    private VivoNetToastServer mVivoNetToastServer = null;
    private VivoNetEvolveMsgDispatcher mVneMsgDispatcher = null;
    private VivoKernelChannel mVivoKernelChannel = null;
    private VivoNetLimitServer mVivoNetLimitServer = null;
    private VivoNetQosServer mVivoNetQosServer = null;
    private VivoNetDiagServer mVivoNetDiagServer = null;
    private VivoNetProcMonitorServer mVivoNetProcMonitorServer = null;
    private VivoNetAcceleratorServer mVivoNetAcceleratorServer = null;
    private NetSchedInitializer mNetSchedInitializer = null;
    private CareerModeMonitor mCareerModeMonitor = null;
    private VivoVLQoeServer mVivoVLQoeServer = null;
    private VivoNetQoeServer mVivoNetQoeServer = null;
    private VivoNetSynServer mVivoNetSynServer = null;

    public static native byte[] nativeDoDecrypt(byte[] bArr);

    public static native byte[] nativeDoEncrypt(byte[] bArr);

    private class DayDuration {
        public long mEnd;
        public long mStart;

        private DayDuration() {
        }
    }

    private class EvolveHandler extends Handler {
        public EvolveHandler(Looper loop) {
            super(loop);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws NoSuchMethodException, SecurityException {
            switch (msg.what) {
                case 1:
                    VivoNetEvolve.this.onVDCAlarmScheduled();
                    break;
                case 2:
                    VivoNetEvolve.this.initAllModules();
                    break;
            }
        }
    }

    public static VivoNetEvolve getInstance() {
        VivoNetEvolve vivoNetEvolve;
        synchronized (VivoNetEvolve.class) {
            vivoNetEvolve = sMe;
        }
        return vivoNetEvolve;
    }

    public static VivoNetEvolve getInstance(Context context) {
        if (sMe == null) {
            synchronized (VivoNetEvolve.class) {
                if (sMe == null) {
                    init(context);
                }
            }
        }
        return sMe;
    }

    public static VivoNetEvolve init(Context context) {
        synchronized (VivoNetEvolve.class) {
            try {
                if (FtBuild.isOverSeas()) {
                    log("is oversea = " + FtBuild.isOverSeas());
                }
            } catch (Exception e) {
            }
            if (!FtBuild.isOverSeas() && isGNProject()) {
                s_VNE_INIT_STATUS = 2;
                return null;
            }
            if (sMe == null) {
                sMe = new VivoNetEvolve(context);
            }
            return sMe;
        }
    }

    private static boolean isGNProject() {
        if (SystemProperties.get(VivoNetEvolveConstants.VIVO_SCT_GN, "0").equals("0")) {
            return false;
        }
        return true;
    }

    private static boolean isGrabTicketSupport() {
        return SystemProperties.getBoolean(VivoNetEvolveConstants.GRAB_TICKET_PROP, false);
    }

    private VivoNetEvolve(Context context) {
        this.mContext = null;
        this.mAlarmManager = null;
        this.mHandler = null;
        this.mContext = context;
        this.mAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
        HandlerThread handlerThread = new HandlerThread(TAG);
        handlerThread.start();
        this.mHandler = new EvolveHandler(handlerThread.getLooper());
        IntentFilter filter = new IntentFilter();
        filter.addAction(INTENT_NETWORK_ANALYSER_VDC_ALARM);
        this.mContext.registerReceiver(this.mIntentReceiver, filter, null, this.mHandler, 2);
        this.mHandler.sendEmptyMessageDelayed(2, 3000L);
        synchronized (VivoNetEvolve.class) {
            s_VNE_INIT_STATUS = 1;
        }
    }

    private int getCustomType(Context context) throws NoSuchMethodException, SecurityException {
        int customerType = -1;
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) context.getSystemService("device_policy");
            if (dpm == null) {
                log("DevicePolicyManager not publish yet");
            } else {
                Method getCustomType = dpm.getClass().getMethod("getCustomType", new Class[0]);
                if (getCustomType == null) {
                    log("DevicePolicyManager has no getCustomType Method");
                } else {
                    getCustomType.setAccessible(true);
                    customerType = ((Integer) getCustomType.invoke(dpm, new Object[0])).intValue();
                }
            }
        } catch (Exception e) {
            log("getCustomType is fail e =" + e);
        }
        log("getCustomType customerType =" + customerType);
        return customerType;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initAllModules() throws NoSuchMethodException, SecurityException {
        this.mInitRetryTime++;
        ConnectivityManager cm = (ConnectivityManager) this.mContext.getSystemService("connectivity");
        if (cm == null) {
            log("ConnecivityService not init yet " + this.mInitRetryTime);
            if (this.mInitRetryTime < 20) {
                this.mHandler.sendEmptyMessageDelayed(2, this.mInitRetryTime * RETRY_INTERVAL_UNIT);
                return;
            } else {
                synchronized (VivoNetEvolve.class) {
                    s_VNE_INIT_STATUS = 2;
                }
                return;
            }
        }
        int customType = getCustomType(this.mContext);
        if (-1 == customType) {
            log("getCustomType failed " + this.mInitRetryTime);
            if (this.mInitRetryTime < 20) {
                this.mHandler.sendEmptyMessageDelayed(2, this.mInitRetryTime * RETRY_INTERVAL_UNIT);
                return;
            } else {
                synchronized (VivoNetEvolve.class) {
                    s_VNE_INIT_STATUS = 2;
                }
                return;
            }
        }
        if (customType > 0) {
            log("Custom project");
            synchronized (VivoNetEvolve.class) {
                s_VNE_INIT_STATUS = 2;
            }
            return;
        }
        boolean featureEnabled = false;
        try {
            featureEnabled = FtFeature.isFeatureSupport("vivo.software.network_analyser");
            log("project feature Enabled = " + featureEnabled);
        } catch (Exception e) {
            log("get featureEnabled exception = " + e.getMessage());
        }
        if (!featureEnabled) {
            synchronized (VivoNetEvolve.class) {
                s_VNE_INIT_STATUS = 2;
            }
            return;
        }
        ProcessStateWatcher.create(this.mContext, getRunningLooper());
        DefaultNetworkWatcher.create(this.mContext, getRunningLooper());
        this.mVneConf = new VivoNetEvolveConfig(this.mContext, getRunningLooper(), this);
        this.mVivoVpnProtector = new VivoVpnProtector(this.mContext, getRunningLooper(), this);
        this.mCareerModeMonitor = CareerModeMonitor.create(this.mContext, getRunningLooper(), this);
        if (!FtBuild.isOverSeas()) {
            this.mVivoNetTrafficMonitor = new VivoNetTrafficMonitor(this.mContext, getRunningLooper(), this);
            this.mVivoNetValidChecker = new VivoNetValidChecker(this.mContext, getRunningLooper(), this);
            this.mVivoUidStateMonitor = new VivoUidStateMonitor(this.mContext, getRunningLooper(), this);
            this.mVivoDnsAnalyser = new VivoDnsAnalyser(this.mContext, getRunningLooper(), this);
            this.mVivoVpnAnalyser = new VivoVpnAnalyser(this.mContext, getRunningLooper(), this);
            this.mVivoNetToastServer = new VivoNetToastServer(this.mContext, getRunningLooper(), this);
            this.mVivoVLQoeServer = new VivoVLQoeServer(this.mContext, getRunningLooper(), this);
            if (FtFeature.isFeatureSupport(VivoNetEvolveConstants.FEATURE_KERNEL_CHANNEL)) {
                this.mVneMsgDispatcher = new VivoNetEvolveMsgDispatcher(this.mContext, getRunningLooper());
                this.mVivoKernelChannel = new VivoKernelChannel(this.mContext, getRunningLooper(), this.mVneMsgDispatcher);
                this.mVivoNetProcMonitorServer = new VivoNetProcMonitorServer(this.mContext, getRunningLooper(), this, this.mVneMsgDispatcher);
                this.mVivoNetDiagServer = new VivoNetDiagServer(this.mContext, getRunningLooper(), this, this.mVneMsgDispatcher);
                this.mVivoNetLimitServer = new VivoNetLimitServer(this.mContext, getRunningLooper(), this, this.mVneMsgDispatcher);
                this.mVivoNetQosServer = new VivoNetQosServer(this.mContext, getRunningLooper(), this, this.mVneMsgDispatcher);
                this.mVivoNetAcceleratorServer = new VivoNetAcceleratorServer(this.mContext, getRunningLooper(), this, this.mVneMsgDispatcher);
                this.mVivoNetQoeServer = new VivoNetQoeServer(this.mContext, getRunningLooper(), this, this.mVneMsgDispatcher);
                if (isGrabTicketSupport()) {
                    this.mVivoNetSynServer = new VivoNetSynServer(this.mContext, getRunningLooper(), this, this.mVneMsgDispatcher);
                }
            } else {
                log("feature not Enabled : vivo.software.vne_kernel_channel");
            }
            if (this.mVivoNetQosServer != null) {
                this.mVivoNetQosServer.start();
            }
            if (this.mVivoKernelChannel != null) {
                this.mVivoKernelChannel.connect();
            }
            try {
                boolean netSchedEnabled = FtFeature.isFeatureSupport("vivo.software.network_schedule");
                if (!netSchedEnabled) {
                    netSchedEnabled = SystemProperties.getBoolean("ro.vivo.net_sched_enabled", false);
                }
                if (netSchedEnabled) {
                    this.mNetSchedInitializer = NetSchedInitializer.create(this.mContext, getRunningLooper(), this);
                }
            } catch (Exception e2) {
                log("get network_schedule feature failed ex:" + e2.getMessage());
            }
            startNextScheduled();
        }
        synchronized (VivoNetEvolve.class) {
            s_VNE_INIT_STATUS = 2;
        }
    }

    public static boolean isVneInitCompeleted() {
        boolean z;
        synchronized (VivoNetEvolve.class) {
            z = 2 == s_VNE_INIT_STATUS;
        }
        return z;
    }

    public Context getContext() {
        return this.mContext;
    }

    public Looper getRunningLooper() {
        return this.mHandler.getLooper();
    }

    public Handler getHandler() {
        return this.mHandler;
    }

    public List<ApplicationInfo> getAllInstalledApp() {
        if (this.mVneConf != null) {
            return this.mVneConf.getAllInstalledApp();
        }
        return null;
    }

    public int parsePackageUid(String packName) {
        if (this.mVneConf != null) {
            return VivoNetEvolveConfig.parsePackageUid(packName, this.mVneConf.getAllInstalledApp());
        }
        return -1;
    }

    public String parsePackageName(int packUid) {
        if (this.mVneConf != null) {
            return VivoNetEvolveConfig.parsePackageName(packUid, this.mVneConf.getAllInstalledApp());
        }
        return "";
    }

    public void registerAnalyserConfigListener(VivoNetEvolveConstants.AnalyserConfigListener listener) {
        if (this.mVneConf != null) {
            this.mVneConf.registerAnalyserConfigListener(listener);
        }
    }

    public void unregisterAnalyserConfigListener(VivoNetEvolveConstants.AnalyserConfigListener listener) {
        if (this.mVneConf != null) {
            this.mVneConf.unregisterAnalyserConfigListener(listener);
        }
    }

    public static boolean isVneSupportNetTrafficMonitor() {
        synchronized (VivoNetEvolve.class) {
            if (2 != s_VNE_INIT_STATUS) {
                return false;
            }
            VivoNetEvolve vne = getInstance();
            return (vne == null || vne.mVivoNetTrafficMonitor == null) ? false : true;
        }
    }

    public VivoNetworkStatsWrapper getCurrentNetstatsSnapshot() {
        if (this.mVivoNetTrafficMonitor != null) {
            return this.mVivoNetTrafficMonitor.getCurrentNetstatsSnapshot();
        }
        return null;
    }

    public void registerNetTrafficListener(VivoNetEvolveConstants.NetTrafficListener listener) {
        if (this.mVivoNetTrafficMonitor != null) {
            this.mVivoNetTrafficMonitor.registerNetTrafficListener(listener);
        }
    }

    public void registerNetTrafficListener(VivoNetEvolveConstants.NetTrafficListener listener, Handler handler) {
        if (this.mVivoNetTrafficMonitor != null) {
            this.mVivoNetTrafficMonitor.registerNetTrafficListener(listener, handler);
        }
    }

    public void unregisterNetTrafficListener(VivoNetEvolveConstants.NetTrafficListener listener) {
        if (this.mVivoNetTrafficMonitor != null) {
            this.mVivoNetTrafficMonitor.unregisterNetTrafficListener(listener);
        }
    }

    public LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> getUidNetspeedInfo(int uid) {
        if (this.mVivoNetTrafficMonitor != null) {
            return this.mVivoNetTrafficMonitor.getUidNetspeedInfo(uid);
        }
        return null;
    }

    public LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> getUidGlobalNetspeedInfo(int uid) {
        if (this.mVivoNetTrafficMonitor != null) {
            return this.mVivoNetTrafficMonitor.getUidGlobalNetspeedInfo(uid);
        }
        return null;
    }

    public boolean getDefaultNetvalid() {
        if (this.mVivoNetValidChecker != null) {
            return this.mVivoNetValidChecker.getDefaultNetvalid();
        }
        return false;
    }

    public void startDefaultNetvalidCheck() {
        if (this.mVivoNetValidChecker != null) {
            this.mVivoNetValidChecker.startDefaultNetvalidCheck();
        }
    }

    public void registerNetvalidListener(VivoNetEvolveConstants.NetvalidListener listener) {
        if (this.mVivoNetValidChecker != null) {
            this.mVivoNetValidChecker.registerNetvalidListener(listener);
        }
    }

    public void unregisterNetvalidListener(VivoNetEvolveConstants.NetvalidListener listener) {
        if (this.mVivoNetValidChecker != null) {
            this.mVivoNetValidChecker.unregisterNetvalidListener(listener);
        }
    }

    public void registerUidStateListener(VivoNetEvolveConstants.UidStateListener listener) {
        if (this.mVivoUidStateMonitor != null) {
            this.mVivoUidStateMonitor.registerUidStateListener(listener);
        }
    }

    public void unregisterUidStateListener(VivoNetEvolveConstants.UidStateListener listener) {
        if (this.mVivoUidStateMonitor != null) {
            this.mVivoUidStateMonitor.unregisterUidStateListener(listener);
        }
    }

    public void recordDnsEvent(int netId, int eventType, int returnCode, String hostname, String[] ipAddresses, int ipAddressesCount, int latencyMs, int uid) {
        if (this.mVivoDnsAnalyser != null) {
            this.mVivoDnsAnalyser.recordDnsEvent(netId, eventType, returnCode, hostname, ipAddresses, ipAddressesCount, latencyMs, uid);
        }
    }

    public void registerDnsResultListener(VivoNetEvolveConstants.DnsResultListener listener) {
        if (this.mVivoDnsAnalyser != null) {
            this.mVivoDnsAnalyser.registerDnsResultListener(listener);
        }
    }

    public void unregisterDnsResultListener(VivoNetEvolveConstants.DnsResultListener listener) {
        if (this.mVivoDnsAnalyser != null) {
            this.mVivoDnsAnalyser.unregisterDnsResultListener(listener);
        }
    }

    public boolean registerNetProcListener(VivoNetEvolveConstants.NetProcListener listener) {
        if (this.mVivoNetProcMonitorServer != null) {
            this.mVivoNetProcMonitorServer.registerNetProcListener(listener);
            return true;
        }
        return false;
    }

    public boolean unregisterNetProcListener(VivoNetEvolveConstants.NetProcListener listener) {
        if (this.mVivoNetProcMonitorServer != null) {
            this.mVivoNetProcMonitorServer.unregisterNetProcListener(listener);
            return true;
        }
        return false;
    }

    public boolean startMonitorProcStartNetwork() {
        if (this.mVivoNetProcMonitorServer != null) {
            this.mVivoNetProcMonitorServer.startMonitorProcStartNetwork();
            return true;
        }
        return false;
    }

    public void registerNetDiagListener(VivoNetEvolveConstants.NetDiagListener listener) {
        if (this.mVivoNetDiagServer != null) {
            this.mVivoNetDiagServer.registerNetDiagListener(listener);
        }
    }

    public void unregisterNetDiagListener(VivoNetEvolveConstants.NetDiagListener listener) {
        if (this.mVivoNetDiagServer != null) {
            this.mVivoNetDiagServer.unregisterNetDiagListener(listener);
        }
    }

    public void registerDevNetQoeListener(VivoNetEvolveConstants.NetQoeListener listener, Handler handler) {
        if (this.mVivoNetQoeServer != null) {
            this.mVivoNetQoeServer.registerDevNetQoeListener(listener, handler);
        }
    }

    public void unregisterDevNetQoeListener(VivoNetEvolveConstants.NetQoeListener listener) {
        if (this.mVivoNetQoeServer != null) {
            this.mVivoNetQoeServer.unregisterDevNetQoeListener(listener);
        }
    }

    public void registerUidNetQoeListener(int[] uids, VivoNetEvolveConstants.NetQoeListener listener, Handler handler) {
        if (this.mVivoNetQoeServer != null) {
            this.mVivoNetQoeServer.registerUidNetQoeListener(uids, listener, handler);
        }
    }

    public void unregisterUidNetQoeListener(int[] uids, VivoNetEvolveConstants.NetQoeListener listener) {
        if (this.mVivoNetQoeServer != null) {
            this.mVivoNetQoeServer.unregisterUidNetQoeListener(uids, listener);
        }
    }

    public void registerNidNetQoeListener(int[] nids, VivoNetEvolveConstants.NetQoeListener listener, Handler handler) {
        if (this.mVivoNetQoeServer != null) {
            this.mVivoNetQoeServer.registerNidNetQoeListener(nids, listener, handler);
        }
    }

    public void unregisterNidNetQoeListener(int[] nids, VivoNetEvolveConstants.NetQoeListener listener) {
        if (this.mVivoNetQoeServer != null) {
            this.mVivoNetQoeServer.unregisterNidNetQoeListener(nids, listener);
        }
    }

    public void startVpnqualTracking(Vpn vpn) {
        if (this.mVivoVpnAnalyser != null) {
            this.mVivoVpnAnalyser.startVpnqualTracking(vpn);
        }
        if (this.mVivoNetQosServer != null) {
            this.mVivoNetQosServer.startVpnNetQos(vpn);
        }
        if (this.mVivoVpnProtector != null) {
            this.mVivoVpnProtector.startForceProtect(vpn);
        }
    }

    public void stopVpnqualTracking(Vpn vpn) {
        if (this.mVivoVpnAnalyser != null) {
            this.mVivoVpnAnalyser.stopVpnqualTracking(vpn);
        }
        if (this.mVivoNetQosServer != null) {
            this.mVivoNetQosServer.stopVpnNetQos(vpn);
        }
        if (this.mVivoVpnProtector != null) {
            this.mVivoVpnProtector.stopForceProtect(vpn);
        }
    }

    public boolean isNetToastConcern(int uid, String toastString) {
        if (this.mVivoNetToastServer != null) {
            return this.mVivoNetToastServer.isNetToastConcern(uid, toastString);
        }
        return false;
    }

    public void switchNetQosServer(boolean enabled) {
        if (this.mVivoNetQosServer != null) {
            this.mVivoNetQosServer.switchNetQosServer(enabled);
        }
    }

    public void updateVNEAction(int modulePriority, Map<Integer, NetLimitAction> moduleAction) {
        if (this.mVivoNetLimitServer != null) {
            this.mVivoNetLimitServer.updateVNEAction(modulePriority, moduleAction);
        }
    }

    public void requestNetLimit(int callerPriority, Map<Integer, Integer> requestedUids) {
        if (this.mVivoNetLimitServer != null) {
            this.mVivoNetLimitServer.requestNetLimit(callerPriority, requestedUids);
        }
    }

    public void cancelNetLimit(int callerPriority, List<Integer> canceledUids) {
        if (this.mVivoNetLimitServer != null) {
            this.mVivoNetLimitServer.cancelNetLimit(callerPriority, canceledUids);
        }
    }

    public void requestVpnProtect() {
        if (this.mVivoVpnProtector != null) {
            this.mVivoVpnProtector.requestVpnProtect();
        }
    }

    public void clearAllNetLimit(int callerPriority) {
        if (this.mVivoNetLimitServer != null) {
            this.mVivoNetLimitServer.clearAllNetLimit(callerPriority);
        }
    }

    public String[] getNetQosStatus() {
        if (this.mVivoNetLimitServer != null) {
            return this.mVivoNetLimitServer.getNetQosStatus();
        }
        return new String[0];
    }

    public boolean isDnsServerBroken() {
        return this.mVivoDnsAnalyser.isDnsServerBroken();
    }

    public boolean isUidInNetLimit(int uid) {
        if (this.mVivoNetLimitServer != null) {
            return this.mVivoNetLimitServer.isUidInNetLimit(uid);
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onVDCAlarmScheduled() {
        if (this.mVivoDnsAnalyser != null) {
            this.mVivoDnsAnalyser.onVDCAlarmScheduled();
        }
        if (this.mVivoNetQosServer != null) {
            this.mVivoNetQosServer.onVDCAlarmScheduled();
        }
        startNextScheduled();
    }

    private void startNextScheduled() {
        try {
            if (this.mAlarmManager == null) {
                this.mAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
            }
            long currentTime = System.currentTimeMillis();
            Date today = new Date(currentTime);
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(today);
            calendar.add(5, 1);
            int year = calendar.get(1);
            int month = calendar.get(2);
            int day = calendar.get(5);
            DayDuration tomorrow = getTargetDayDuration(year, month, day);
            long nextScheduledTime = tomorrow.mStart + ((long) (Math.random() * (tomorrow.mEnd - tomorrow.mStart)));
            long j = nextScheduledTime - currentTime;
            Intent intent = new Intent(INTENT_NETWORK_ANALYSER_VDC_ALARM);
            PendingIntent alarmIntent = PendingIntent.getBroadcast(this.mContext, 0, intent, 335544320);
            this.mAlarmManager.setExact(1, nextScheduledTime, alarmIntent);
        } catch (Exception e) {
        }
    }

    private DayDuration getTargetDayDuration(int year, int month, int day) {
        DayDuration duration = new DayDuration();
        Calendar calendar = Calendar.getInstance();
        calendar.set(year, month, day, 0, 0, 0);
        duration.mStart = calendar.getTimeInMillis();
        calendar.set(year, month, day, 24, 0, 0);
        duration.mEnd = calendar.getTimeInMillis();
        return duration;
    }

    public static String readOptionalString(DataInputStream in) throws IOException {
        if (in.readByte() != 0) {
            return in.readUTF();
        }
        return null;
    }

    public static void writeOptionalString(DataOutputStream out, String value) throws IOException {
        if (value != null) {
            out.writeByte(1);
            out.writeUTF(value);
        } else {
            out.writeByte(0);
        }
    }

    public static boolean isCalledFromVNE(String runingFunction) {
        if (sMe == null) {
            log(runingFunction + " called without valid VNE");
            return false;
        }
        if (Thread.currentThread() == sMe.getRunningLooper().getThread()) {
            return true;
        }
        log(runingFunction + " not called from VNE");
        return false;
    }

    public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (this.mVivoNetLimitServer != null) {
            this.mVivoNetLimitServer.dump(fd, pw, args);
        }
    }

    private static void log(String s) {
        VSlog.d(TAG, s);
    }
}
