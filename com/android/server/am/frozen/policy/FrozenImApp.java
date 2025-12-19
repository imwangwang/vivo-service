package com.android.server.am.frozen.policy;

import android.app.AlarmManager;
import android.content.Context;
import android.hardware.graphics.common.V1_0.BufferUsage;
import android.net.TrafficStats;
import android.netboosterd.INetBoosterd;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.IRemoteCallback;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import com.android.server.ServiceThread;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.frozen.FrozenConfig;
import com.android.server.am.frozen.state.SystemState;
import com.android.server.am.frozen.stats.ImAppTcpStatsCallback;
import com.android.server.am.frozen.stats.ImAppTcpStatsHelper;
import com.android.server.display.common.config.LcmContext;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.autorecover.HomeKeyTracker;
import com.vivo.services.freezer.FreezerHandle;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.vpsnh.IVpsnhService;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FrozenImApp {
    private static final boolean LOG_DEBUG = true;
    private static final double MIN_NAT = 150000.0d;
    private static final String UNFREEZE_REASON_NET_NOT_TCP = "net im(not tcp)";
    private static final String UNFREEZE_REASON_NET_SNS = "net im";
    private static final int VPUSH_CONNECT = 1;
    private static final int VPUSH_DISCONNECT = 0;
    private static final int VPUSH_HEART_BEAT = 2;
    private static final long VPUSH_NAT_THRESHOLD = 300000;
    private Context mContext;
    protected FreezeNetCtrlInterface mFreezeNetCtrl;
    private FreezerHandle mFreezerHandle;
    private FrozenQuicker mFrozenQuicker;
    private final H mHandler;
    private boolean mIsSleepMode;
    private long mVpushNat;
    private static final String TAG = FrozenImApp.class.getSimpleName();
    private static final HashMap<String, HashSet<String>> mPackageToCloseSocketList = new HashMap<>();
    private static final HashMap<String, HashSet<String>> mPackageToPushProcesses = new HashMap<>();
    private static final HashSet<String> mImAppList = new HashSet<String>(4) { // from class: com.android.server.am.frozen.policy.FrozenImApp.1
        {
            add("com.tencent.mm");
            add("com.tencent.mobileqq");
        }
    };
    private AlarmManager mAlarmManager = null;
    private boolean mImFrozenSupport = false;
    private boolean mImFrozenAlarmSupport = false;
    private boolean mNetBoosterLive = false;
    private final Object mImAppLock = new Object();
    private final HashMap<Integer, ImApp> mUidToImApp = new HashMap<>();
    private final List<FrozenCallbackWrapper> mEventCallbacks = new ArrayList();
    private ImAppTcpStatsCallback mStatsCallback = null;
    private final String mRoKernelVersion = SystemProperties.get("ro.kernel.version", "");

    public void registerStatsCallback(ImAppTcpStatsCallback callback) {
        this.mStatsCallback = callback;
    }

    private static class ImApp {
        boolean isExecutingAlarm;
        private FrozenAppRecord mAppRecord;
        String pkgName;
        int uid;
        long rxData = 0;
        private final Object mLock = new Object();
        private HashMap<Integer, TcpInfo> mAllTcps = new HashMap<>();
        private HashMap<Integer, TcpInfo> mPushTcps = new HashMap<>();

        public ImApp(FrozenAppRecord appRecord) {
            this.uid = appRecord.uid;
            this.pkgName = appRecord.pkgName;
            this.mAppRecord = appRecord;
        }

        public FrozenAppRecord getAppRecord() {
            return this.mAppRecord;
        }

        public boolean inFrozen() {
            return this.mAppRecord.frozen;
        }

        public void updatePushTcp() {
            FrozenImApp.logd("updatePushTcp, uid:" + this.uid + ", pkgName:" + this.pkgName);
            HashSet<String> pushProcesses = FrozenConfig.getInstance().getPackageToPushProcesses(this.pkgName);
            synchronized (this.mLock) {
                this.mPushTcps.clear();
                if (pushProcesses != null && pushProcesses.size() > 0) {
                    FrozenImApp.logd("updatePushTcp, pushProcesses:" + pushProcesses);
                    ArrayList<Integer> pushPids = new ArrayList<>();
                    List<ProcessInfo> procs = FrozenImApp.getProcessInfoList(this.uid, this.pkgName);
                    for (ProcessInfo info : procs) {
                        if (pushProcesses.contains(info.mProcName)) {
                            pushPids.add(Integer.valueOf(info.mPid));
                        }
                    }
                    List<ProcessInfo> sandboxProcs = FrozenImApp.getSandboxProcessInfoList(this.uid, this.pkgName);
                    for (ProcessInfo info2 : sandboxProcs) {
                        if (pushProcesses.contains(info2.mProcName)) {
                            pushPids.add(Integer.valueOf(info2.mPid));
                        }
                    }
                    FrozenImApp.logd("uid:" + this.uid + " updatePushTcp, pushPids:" + pushPids);
                    FrozenImApp.logd("uid:" + this.uid + " updatePushTcp, before allTcpInfo:" + getAllTcpString());
                    FrozenImApp.logd("uid:" + this.uid + " updatePushTcp, before pushTcpInfo:" + getPushTcpString());
                    Iterator<Integer> it = this.mAllTcps.keySet().iterator();
                    while (it.hasNext()) {
                        int sport = it.next().intValue();
                        TcpInfo tcpInfo = this.mAllTcps.get(Integer.valueOf(sport));
                        if (pushPids.contains(Integer.valueOf(tcpInfo.getPid()))) {
                            this.mPushTcps.put(Integer.valueOf(tcpInfo.getSport()), tcpInfo);
                        }
                    }
                    FrozenImApp.logd("uid:" + this.uid + " updatePushTcp, after allTcpInfo:" + getAllTcpString());
                    FrozenImApp.logd("uid:" + this.uid + " updatePushTcp, after pushTcpInfo:" + getPushTcpString());
                    return;
                }
                FrozenImApp.loge("updatePushTcp, not push process config!");
            }
        }

        public void onTcpConnect(TcpInfo tcpInfo) {
            boolean pushTcpFlag = false;
            HashSet<String> pushProcesses = FrozenConfig.getInstance().getPackageToPushProcesses(this.pkgName);
            synchronized (this.mLock) {
                this.mAllTcps.put(Integer.valueOf(tcpInfo.getSport()), tcpInfo);
                if (pushProcesses != null && pushProcesses.size() > 0) {
                    List<ProcessInfo> procs = FrozenImApp.getProcessInfoList(this.uid, this.pkgName);
                    Iterator<ProcessInfo> it = procs.iterator();
                    while (true) {
                        if (!it.hasNext()) {
                            break;
                        }
                        ProcessInfo info = it.next();
                        if (tcpInfo.getPid() == info.mPid && pushProcesses.contains(info.mProcName)) {
                            FrozenImApp.logd("onTcpConnect a push tcp, pushProc:" + info.mProcName + " pid:" + info.mPid + " uid:" + info.mUid);
                            pushTcpFlag = true;
                            this.mPushTcps.put(Integer.valueOf(tcpInfo.getSport()), tcpInfo);
                            break;
                        }
                    }
                    if (!pushTcpFlag) {
                        List<ProcessInfo> sandboxProcs = FrozenImApp.getSandboxProcessInfoList(this.uid, this.pkgName);
                        Iterator<ProcessInfo> it2 = sandboxProcs.iterator();
                        while (true) {
                            if (!it2.hasNext()) {
                                break;
                            }
                            ProcessInfo info2 = it2.next();
                            if (tcpInfo.getPid() == info2.mPid && pushProcesses.contains(info2.mProcName)) {
                                FrozenImApp.logd("onTcpConnect a push tcp, pushSandboxProc:" + info2.mProcName + " pid:" + info2.mPid + " uid:" + info2.mUid);
                                pushTcpFlag = true;
                                this.mPushTcps.put(Integer.valueOf(tcpInfo.getSport()), tcpInfo);
                                break;
                            }
                        }
                    }
                    if (pushTcpFlag) {
                        FrozenImApp.logd("uid:" + this.uid + " now pushTcpInfo:" + getPushTcpString());
                    } else {
                        FrozenImApp.logd("uid:" + this.uid + " now allTcpInfo:" + getAllTcpString());
                    }
                    return;
                }
                FrozenImApp.loge("onTcpConnect not push process config!");
            }
        }

        public void onTcpDisconnect(TcpInfo tcpInfo) {
            synchronized (this.mLock) {
                this.mAllTcps.remove(Integer.valueOf(tcpInfo.getSport()));
                TcpInfo pushTcpInfo = this.mPushTcps.remove(Integer.valueOf(tcpInfo.getSport()));
                if (pushTcpInfo != null) {
                    FrozenImApp.logd("uid:" + this.uid + " now pushTcpInfo:" + getPushTcpString());
                } else {
                    FrozenImApp.logd("uid:" + this.uid + " now allTcpInfo:" + getAllTcpString());
                }
            }
        }

        public int getPushTcpSize() {
            int size;
            synchronized (this.mLock) {
                size = this.mPushTcps.keySet().size();
            }
            return size;
        }

        public ArrayList<TcpInfo> getPushTcps() {
            ArrayList<TcpInfo> tcpInfos;
            synchronized (this.mLock) {
                tcpInfos = new ArrayList<>(this.mPushTcps.values());
            }
            return tcpInfos;
        }

        public String getPushTcpString() {
            String str;
            synchronized (this.mLock) {
                List<TcpInfo> list = new ArrayList<>(this.mPushTcps.values());
                str = FrozenImApp.buildTcpInfosString(list, false);
            }
            return str;
        }

        public String getAllTcpString() {
            String str;
            synchronized (this.mLock) {
                List<TcpInfo> list = new ArrayList<>(this.mAllTcps.values());
                str = FrozenImApp.buildTcpInfosString(list, false);
            }
            return str;
        }

        public void updateRxData() {
            this.rxData = TrafficStats.getUidRxBytes(this.uid);
            FrozenImApp.logd("updateRxData rxData = " + this.rxData + " uid = " + this.uid);
        }

        public boolean delayForRxData() {
            long newRxData = TrafficStats.getUidRxBytes(this.uid);
            boolean delay = newRxData - this.rxData != 0;
            FrozenImApp.logd("delayForRxData newRxData = " + newRxData + " delay = " + delay + " uid = " + this.uid);
            this.rxData = newRxData;
            return delay;
        }
    }

    public FrozenImApp() {
        this.mFrozenQuicker = null;
        ServiceThread thread = new ServiceThread("FrozenImApp", -2, false);
        thread.start();
        this.mHandler = new H(thread.getLooper());
        this.mFrozenQuicker = FrozenQuicker.getInstance();
        this.mFreezerHandle = new FreezerHandle.Builder(FreezerHandle.Owner.FAST).setListener(this.mFrozenQuicker).freezeOnServiceExecuting(false).freezeOnBroadcastReceiving(false).build();
    }

    public void systemReady(Context context) {
        this.mContext = context;
        initNetBoosterd();
        ImAppTcpStatsHelper.getInstance(mImAppList, context);
        this.mIsSleepMode = !SystemState.getInstance().inNormalMode();
    }

    public static FrozenImApp getInstance() {
        return Instance.INSTANCE;
    }

    private static class Instance {
        private static final FrozenImApp INSTANCE = new FrozenImApp();

        private Instance() {
        }
    }

    private void initNetBoosterd() {
        try {
            if (useVpsnhService(this.mRoKernelVersion)) {
                logi("initIVpsnhService");
                IVpsnhService iVpsnh = get(1000L);
                if (iVpsnh != null) {
                    this.mFreezeNetCtrl = new FreezeNetCtrl2(getInstance(), iVpsnh);
                    if (this.mFreezeNetCtrl != null) {
                        this.mFreezeNetCtrl.registerUnsolicitedEventListener();
                        logi("init IVpsnhService success ");
                    }
                } else {
                    this.mNetBoosterLive = false;
                    loge("get Vpsnh service null!");
                }
                return;
            }
            logi("initINetBoosterd");
            INetBoosterd netBoosterd = INetBoosterd.Stub.asInterface(ServiceManager.getService("netboosterd"));
            if (netBoosterd != null) {
                this.mFreezeNetCtrl = new FreezeNetCtrl1(getInstance(), netBoosterd);
                if (this.mFreezeNetCtrl != null) {
                    this.mFreezeNetCtrl.registerUnsolicitedEventListener();
                    logi("initNetBoosterdService success ");
                    return;
                }
                return;
            }
            this.mNetBoosterLive = false;
            loge("get net boosterd null!");
        } catch (Exception e) {
            this.mNetBoosterLive = false;
            loge("initSnsNetListener failed, " + e);
        }
    }

    public void notifyFreezeChanged(int uid, String pkgName, boolean frozen, String reason) {
        FrozenAppRecord appRecord;
        ProcessInfo findProc;
        logd("notifyNetBoosterdFreezeChanged uid:" + uid + ", pkgName:" + pkgName + ", frozen:" + frozen + ", reason:" + reason);
        try {
            if (this.mFreezeNetCtrl != null) {
                this.mFreezeNetCtrl.setUidFreezeState(uid, frozen);
            }
            if (frozen && this.mFreezeNetCtrl != null) {
                HashSet<String> clockSocketList = FrozenConfig.getInstance().getPackageToCloseSocketList(pkgName);
                if (clockSocketList != null) {
                    if (clockSocketList.contains(pkgName) && (appRecord = getFrozenAPPRecord(uid)) != null && (findProc = appRecord.findProc(pkgName)) != null) {
                        logd("disconnect findProc socket: uid:" + uid + " pid:" + findProc.mPid + " procName:" + pkgName);
                        if (this.mFreezeNetCtrl != null) {
                            this.mFreezeNetCtrl.destroySocket(uid, findProc.mPid);
                        }
                    }
                    Collection<? extends ProcessInfo> procs = getProcessInfoList(uid, pkgName);
                    Collection<? extends ProcessInfo> sandboxProcs = getSandboxProcessInfoList(uid, pkgName);
                    List<ProcessInfo> dataList = new ArrayList<>();
                    dataList.addAll(procs);
                    dataList.addAll(sandboxProcs);
                    for (ProcessInfo info : dataList) {
                        if (clockSocketList.contains(info.mProcName)) {
                            logd("disconnect procs socket: uid:" + info.mUid + " pid:" + info.mPid + " procName:" + info.mProcName);
                            if (this.mFreezeNetCtrl != null) {
                                this.mFreezeNetCtrl.destroySocket(info.mUid, info.mPid);
                            }
                        }
                    }
                }
            } else {
                ImApp imApp = getImApp(uid);
                if (imApp != null) {
                    this.mHandler.removeMessages(4, imApp);
                    Message msg = this.mHandler.obtainMessage(4, imApp);
                    this.mHandler.sendMessageDelayed(msg, 6000L);
                }
            }
            if (FrozenConfig.getInstance().isImApp(pkgName) && this.mImFrozenAlarmSupport) {
                updateAlarmsIfNeeded(uid, pkgName, frozen);
                this.mStatsCallback.onFrozenStateChanged(pkgName, uid, frozen);
            }
        } catch (Exception e) {
            loge("setProcessFrozen Failed " + e);
        }
    }

    public boolean vPushLongLinkStateChanged(Bundle data, int type) {
        if (data == null) {
            return false;
        }
        NatInfo natInfo = new NatInfo(data, type);
        logd("vPushLongLinkStateChanged: type = " + NatInfo.typeToString(type) + " natInfo = " + natInfo);
        switch (type) {
            case 0:
                this.mVpushNat = 0L;
                return true;
            case 1:
            default:
                return true;
            case 2:
                if (natInfo.mHeartBeatConnectStatus) {
                    this.mVpushNat = natInfo.mHeartBeat;
                    if (this.mStatsCallback != null) {
                        this.mStatsCallback.onPushNATChanged(this.mVpushNat);
                        return true;
                    }
                    return true;
                }
                return true;
        }
    }

    public void registerCallbackForFrozen(IRemoteCallback callback) {
        if (callback != null) {
            synchronized (this.mEventCallbacks) {
                this.mEventCallbacks.add(new FrozenCallbackWrapper(callback));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyPushTcpEvents(String pkgName, int uid, boolean exist, String reason) {
        synchronized (this.mEventCallbacks) {
            Bundle data = new Bundle();
            data.putCharSequence(VBoostConstants.BUNDLE_KEY_PKG_NAME, pkgName);
            data.putBoolean("exist", exist);
            if (!exist) {
                this.mStatsCallback.appendStatsInfo(pkgName, uid, data);
            }
            for (FrozenCallbackWrapper callbackWrapper : this.mEventCallbacks) {
                try {
                    callbackWrapper.callback.sendResult(data);
                } catch (RemoteException e) {
                    loge("notifyPushTcpEvents error:" + e.toString());
                }
            }
        }
    }

    public void setImFrozenSupport(boolean support) {
        if (SystemState.IS_OVERSEAS) {
            return;
        }
        this.mImFrozenSupport = support;
        logd("setImFrozenSupport support:" + support);
    }

    public boolean getImFrozenSupport() {
        return this.mImFrozenSupport;
    }

    public void notifyIMFrozenAlarmSupport(boolean support) {
        if (SystemState.IS_OVERSEAS) {
            return;
        }
        this.mImFrozenAlarmSupport = support;
        logd("notifyIMFrozenAlarmSupport support:" + support);
    }

    public void addProcess(FrozenAppRecord appRecord) {
        this.mHandler.sendMessage(this.mHandler.obtainMessage(1, appRecord));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleAddProcess(FrozenAppRecord appRecord) {
        if (FrozenConfig.getInstance().isImApp(appRecord.pkgName)) {
            synchronized (this.mImAppLock) {
                if (this.mUidToImApp.get(Integer.valueOf(appRecord.uid)) != null) {
                    loge("repeat add app record! uid:" + appRecord.uid);
                    return;
                }
                ImApp imApp = new ImApp(appRecord);
                this.mUidToImApp.put(Integer.valueOf(appRecord.uid), imApp);
                if (this.mFreezeNetCtrl != null) {
                    logd("startTrackerUid uid:" + appRecord.uid + " pkg:" + appRecord.pkgName);
                    this.mFreezeNetCtrl.startTrackerUid(appRecord.uid);
                }
            }
        }
    }

    public void removeProcess(FrozenAppRecord appRecord) {
        this.mHandler.sendMessage(this.mHandler.obtainMessage(2, appRecord));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleRemoveProcess(FrozenAppRecord appRecord) {
        if (FrozenConfig.getInstance().isImApp(appRecord.pkgName)) {
            synchronized (this.mImAppLock) {
                this.mUidToImApp.remove(Integer.valueOf(appRecord.uid));
            }
            if (this.mFreezeNetCtrl != null) {
                logd("stopTrackerUid uid:" + appRecord.uid + " pkg:" + appRecord.pkgName);
                this.mFreezeNetCtrl.stopTrackerUid(appRecord.uid);
            }
        }
    }

    private FrozenAppRecord getFrozenAPPRecord(int uid) {
        FrozenAppRecord appRecord = null;
        synchronized (this.mImAppLock) {
            ImApp imApp = this.mUidToImApp.get(Integer.valueOf(uid));
            if (imApp != null) {
                appRecord = imApp.getAppRecord();
            }
        }
        return appRecord;
    }

    private ImApp getImApp(int uid) {
        ImApp imApp;
        synchronized (this.mImAppLock) {
            imApp = this.mUidToImApp.get(Integer.valueOf(uid));
        }
        return imApp;
    }

    public long isAllowFrozen(FrozenAppRecord appRecord) {
        if (!SystemState.getInstance().inNormalMode()) {
            loge("allow frozen: [" + appRecord.pkgName + ", " + appRecord.uid + "] reason: in sleep model");
            return 0L;
        }
        if (SystemState.getInstance().canFreezeWhileOffline(appRecord.pkgName)) {
            loge("allow frozen: [" + appRecord.pkgName + ", " + appRecord.uid + "] reason:net offline");
            return 0L;
        }
        if (!this.mImFrozenSupport) {
            loge("not allow frozen: [" + appRecord.pkgName + ", " + appRecord.uid + "] reason:not support Frozen im app");
            return BufferUsage.RENDERSCRIPT;
        }
        if (!this.mNetBoosterLive) {
            loge("not allow frozen: [" + appRecord.pkgName + ", " + appRecord.uid + "] reason:NB is died");
            return 2097152L;
        }
        ImApp imApp = getImApp(appRecord.uid);
        if (imApp == null) {
            loge("not allow frozen: [" + appRecord.pkgName + ", " + appRecord.uid + "] reason:not find Im app record");
            return BufferUsage.VIDEO_DECODER;
        }
        ArrayList<TcpInfo> pushTcps = imApp.getPushTcps();
        int pushTcpSize = pushTcps.size();
        if (pushTcpSize == 1) {
            boolean imFrozenSwitch = SystemProperties.getBoolean("persist.vivo.frozen.im_frozen_switch", true);
            if (!imFrozenSwitch) {
                loge("not allow frozen: [" + appRecord.pkgName + ", " + appRecord.uid + "] reason:im frozen switch: false");
                return BufferUsage.RENDERSCRIPT;
            }
            if (imApp.isExecutingAlarm) {
                loge("not allow frozen: [" + appRecord.pkgName + ", " + appRecord.uid + "] reason:is executing alarm");
                return BufferUsage.GPU_DATA_BUFFER;
            }
            if (imApp.delayForRxData()) {
                loge("not allow frozen: [" + appRecord.pkgName + ", " + appRecord.uid + "] reason:rx change");
                return 33554432L;
            }
            delayFrozenForVideoProcess(appRecord);
            return 0L;
        }
        loge("not allow frozen: [" + appRecord.pkgName + ", " + appRecord.uid + "] reason: pushtcp size = " + pushTcpSize);
        return BufferUsage.SENSOR_DIRECT_DATA;
    }

    private class H extends Handler {
        private static final int WHAT_DELAY_GET_TRAFFIC_RX = 4;
        private static final int WHAT_DELAY_NOTIFY_PUSH_DISCONNECT_EVENT = 6;
        private static final int WHAT_HANDLE_ALARM_EVENT = 5;
        private static final int WHAT_PROC_ADD = 1;
        private static final int WHAT_PROC_REMOVE = 2;

        public H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    FrozenAppRecord appRecordProcAdd = (FrozenAppRecord) msg.obj;
                    FrozenImApp.this.handleAddProcess(appRecordProcAdd);
                    return;
                case 2:
                    FrozenAppRecord appRecordProcRemove = (FrozenAppRecord) msg.obj;
                    FrozenImApp.this.handleRemoveProcess(appRecordProcRemove);
                    return;
                case 3:
                default:
                    return;
                case 4:
                    ImApp imApp = (ImApp) msg.obj;
                    imApp.updateRxData();
                    return;
                case 5:
                    Bundle bundle = msg.getData();
                    boolean start = bundle.getBoolean("start");
                    int uid = bundle.getInt("uid");
                    synchronized (FrozenImApp.this.mImAppLock) {
                        ImApp imAppForAlarmEvent = (ImApp) FrozenImApp.this.mUidToImApp.get(Integer.valueOf(uid));
                        if (imAppForAlarmEvent != null) {
                            VSlog.d(FrozenImApp.TAG, "update alarm event start " + start + " uid = " + uid);
                            imAppForAlarmEvent.isExecutingAlarm = start;
                        }
                    }
                    return;
                case 6:
                    ImApp app = (ImApp) msg.obj;
                    FrozenImApp.this.notifyPushTcpEvents(app.pkgName, app.uid, false, "");
                    return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static List<ProcessInfo> getProcessInfoList(int uid, String pkgName) {
        return AppManager.getInstance().getProcessInfoList(uid, pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static List<ProcessInfo> getSandboxProcessInfoList(int uid, String pkgName) {
        return AppManager.getInstance().getSandboxProcessInfoList(uid, pkgName);
    }

    private void delayFrozenForVideoProcess(FrozenAppRecord appRecord) {
        if ("com.tencent.mobileqq".equals(appRecord.pkgName)) {
            Collection<? extends ProcessInfo> procs = getProcessInfoList(appRecord.uid, appRecord.pkgName);
            Collection<? extends ProcessInfo> sandboxProcs = getSandboxProcessInfoList(appRecord.uid, appRecord.pkgName);
            List<ProcessInfo> dataList = new ArrayList<>();
            dataList.addAll(procs);
            dataList.addAll(sandboxProcs);
            for (ProcessInfo info : dataList) {
                if ("com.tencent.mobileqq:video".equals(info.mProcName)) {
                    logi("kill process ");
                    FreezeStateHelperImpl.getInstance().forceStopPackage("com.tencent.mobileqq:video", appRecord.uid);
                    return;
                }
            }
        }
    }

    public void updateImFrozenPushList(ArrayList<String> pkgName) {
        if (pkgName == null || pkgName.size() == 0) {
            return;
        }
        Iterator<String> it = pkgName.iterator();
        while (it.hasNext()) {
            String name = it.next();
            List<ProcessInfo> processInfoList = AppManager.getInstance().getProcessInfoListForPkgName(name);
            for (ProcessInfo info : processInfoList) {
                int uid = info.mUid;
                ImApp imApp = getImApp(uid);
                if (imApp != null) {
                    logi("update push process:" + info.mProcName + ", uid:" + uid);
                    imApp.updatePushTcp();
                }
            }
        }
    }

    private boolean updateAlarmsIfNeeded(int uid, String packageName, boolean isFrozen) {
        if (this.mVpushNat <= 300000 && isFrozen) {
            logi("Not needed to update alarms, mVpushNat:" + this.mVpushNat);
            return false;
        }
        logi("Need to update alarms, mVpushNat:" + this.mVpushNat);
        if (this.mContext != null && this.mAlarmManager == null) {
            this.mAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
        }
        if (this.mAlarmManager != null) {
            try {
                return this.mAlarmManager.updateAlarmsIfNeeded(uid, packageName, isFrozen);
            } catch (Exception e) {
                loge("updateAlarmsIfNeeded failed");
            }
        }
        return false;
    }

    public void handleAlarmEvent(boolean start, int uid) {
        Message message = this.mHandler.obtainMessage(5);
        Bundle bundle = new Bundle();
        bundle.putBoolean("start", start);
        bundle.putInt("uid", uid);
        message.setData(bundle);
        this.mHandler.sendMessage(message);
    }

    static class NatInfo {
        long mHeartBeat;
        boolean mHeartBeatConnectStatus;
        boolean mHeartBeatStable;
        String mLocalAddress;
        int mLocalPort;
        String mNetId;
        int mNetType;
        String mRemoteAddress;
        int mRemotePort;
        int mType;
        int mVPushPid;

        public NatInfo(Bundle bundle, int type) {
            this.mType = type;
            if (bundle != null) {
                if (this.mType == 2) {
                    this.mHeartBeat = bundle.getLong("hbTime");
                    this.mHeartBeatConnectStatus = bundle.getBoolean("hbConnectStatus");
                    this.mHeartBeatStable = bundle.getBoolean("hbIsStable");
                } else if (this.mType == 1) {
                    this.mNetType = bundle.getInt("netType");
                    this.mVPushPid = bundle.getInt("pid");
                    this.mLocalAddress = bundle.getString("localAddress");
                    this.mLocalPort = bundle.getInt("localPort");
                    this.mRemoteAddress = bundle.getString("remoteAddress");
                    this.mRemotePort = bundle.getInt("remotePort");
                    this.mNetId = bundle.getString("netId");
                }
            }
        }

        public static String typeToString(int type) {
            switch (type) {
                case 0:
                    return "VPUSH_DISCONNECT";
                case 1:
                    return "VPUSH_CONNECT";
                case 2:
                    return "VPUSH_HEART_BEAT";
                default:
                    return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
            }
        }

        public String toString() {
            if (this.mType == 2) {
                String natInfo = "NatInfo{mHeartBeat=" + this.mHeartBeat + ", mHeartBeatConnectStatus=" + this.mHeartBeatConnectStatus + ", mHeartBeatStable=" + this.mHeartBeatStable + "'}";
                return natInfo;
            }
            if (this.mType != 1) {
                return "Invalid";
            }
            String natInfo2 = "NatInfo{mNetType=" + this.mNetType + ", mVPushPid=" + this.mVPushPid + ", mLocalAddress=" + this.mLocalAddress + ", mLocalPort=" + this.mLocalPort + ", mRemoteAddress=" + this.mRemoteAddress + ", mRemotePort=" + this.mRemotePort + ", mNetId='" + this.mNetId + "'}";
            return natInfo2;
        }
    }

    public void dumpImFrozen(PrintWriter pw, String[] args, int opti) {
        pw.println("-----ImFrozen inforamtion------");
        pw.println("ImFrozen support: " + this.mImFrozenSupport);
        pw.println("ImFrozenAlarmSupport support: " + this.mImFrozenAlarmSupport);
        pw.println("ImFrozen vpush nat: " + this.mVpushNat);
        pw.println("------------ImFrozen mCloseSocketList -------------");
        ArrayList<ImApp> imAppsList = new ArrayList<>();
        synchronized (this.mImAppLock) {
            imAppsList.addAll(this.mUidToImApp.values());
        }
        Iterator<ImApp> it = imAppsList.iterator();
        while (it.hasNext()) {
            ImApp imApp = it.next();
            Iterator<String> it2 = FrozenConfig.getInstance().getPackageToCloseSocketList(imApp.pkgName).iterator();
            while (it2.hasNext()) {
                String data = it2.next();
                pw.println("pkg: " + imApp.pkgName + " process:" + data);
            }
        }
        pw.println("------------------------------------------\n");
        pw.println("------------ImFrozen Push Process List -------------");
        Iterator<ImApp> it3 = imAppsList.iterator();
        while (it3.hasNext()) {
            ImApp imApp2 = it3.next();
            Iterator<String> it4 = FrozenConfig.getInstance().getPackageToPushProcesses(imApp2.pkgName).iterator();
            while (it4.hasNext()) {
                String data2 = it4.next();
                pw.println("pkg: " + imApp2.pkgName + " process:" + data2);
            }
        }
        pw.println("------------------------------------------\n");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String buildTcpInfosString(List<TcpInfo> tcpInfos, boolean detail) {
        StringBuilder tcpInfoStr = new StringBuilder();
        String div = "";
        tcpInfoStr.append(String.format("size:%d", Integer.valueOf(tcpInfos.size())));
        tcpInfoStr.append("{");
        if (tcpInfos != null) {
            for (TcpInfo tcpInfo : tcpInfos) {
                tcpInfoStr.append(div);
                if (detail) {
                    tcpInfoStr.append(buildTcpInfoDetailString(tcpInfo));
                } else {
                    tcpInfoStr.append(buildTcpInfoString(tcpInfo));
                }
                div = VivoWmsFoldUiUtil.COMMA_SEPARATOR;
            }
        } else {
            tcpInfoStr.append("null");
        }
        tcpInfoStr.append("}");
        return tcpInfoStr.toString();
    }

    private static String buildTcpInfoString(TcpInfo tcpInfo) {
        return String.format("{uid:%d pid:%d sport:%d dport:%d}", Integer.valueOf(tcpInfo.getUid()), Integer.valueOf(tcpInfo.getPid()), Integer.valueOf(tcpInfo.getSport()), Integer.valueOf(tcpInfo.getDport()));
    }

    private static String buildTcpInfoDetailString(TcpInfo tcpInfo) {
        return String.format("{uid:%d pid:%d sport:%d dport:%d family:%d src:%s dst:%s ifIndex:%d}", Integer.valueOf(tcpInfo.getUid()), Integer.valueOf(tcpInfo.getPid()), Integer.valueOf(tcpInfo.getSport()), Integer.valueOf(tcpInfo.getDport()), Integer.valueOf(tcpInfo.getFamily()), tcpInfo.getSrcAddress(), tcpInfo.getDstAddress(), Integer.valueOf(tcpInfo.getIfIndex()));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void logd(String msg) {
        if (SystemState.DEBUG) {
            VSlog.d(TAG, msg);
        }
    }

    private static void logi(String msg) {
        if (SystemState.DEBUG) {
            VSlog.i(TAG, msg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void loge(String msg) {
        if (SystemState.DEBUG) {
            VSlog.e(TAG, msg);
        }
    }

    private final class FrozenCallbackWrapper implements IBinder.DeathRecipient {
        IRemoteCallback callback;
        IBinder callbackBinder;

        public FrozenCallbackWrapper(IRemoteCallback callback) throws RemoteException {
            this.callback = callback;
            this.callbackBinder = this.callback.asBinder();
            try {
                this.callbackBinder.linkToDeath(this, 0);
            } catch (RemoteException e) {
                FrozenImApp.loge("Failed to linkToDeath: " + this.callbackBinder.toString());
            }
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            if (this.callbackBinder != null) {
                synchronized (FrozenImApp.this.mEventCallbacks) {
                    FrozenImApp.this.mEventCallbacks.remove(this);
                    this.callbackBinder.unlinkToDeath(this, 0);
                    this.callback = null;
                    this.callbackBinder = null;
                }
            }
        }
    }

    public IVpsnhService getVpsnhInstance() {
        IVpsnhService vpsnhInstance = IVpsnhService.Stub.asInterface(ServiceManager.getService("vpsnh"));
        if (vpsnhInstance == null) {
            VSlog.w(TAG, "WARNING: returning null IVpsnhService instance.");
        }
        return vpsnhInstance;
    }

    public IVpsnhService get(long maxTimeoutMs) throws InterruptedException {
        long stop;
        if (maxTimeoutMs == 0) {
            return getVpsnhInstance();
        }
        if (maxTimeoutMs > 0) {
            stop = SystemClock.elapsedRealtime() + maxTimeoutMs;
        } else {
            stop = Long.MAX_VALUE;
        }
        long timeoutMs = 0;
        while (true) {
            IVpsnhService vpsnhInstance = getVpsnhInstance();
            if (vpsnhInstance != null) {
                return vpsnhInstance;
            }
            long remaining = stop - SystemClock.elapsedRealtime();
            if (remaining > 0) {
                timeoutMs = Math.min(Math.min(100 + timeoutMs, 1000L), remaining);
                try {
                    Thread.sleep(timeoutMs);
                } catch (InterruptedException e) {
                }
            } else {
                return null;
            }
        }
    }

    public void setNetBoosterLive(boolean live) {
        if (this.mNetBoosterLive != live) {
            this.mNetBoosterLive = live;
            logd("net booster is live : " + live);
        }
    }

    public void onTcpPacketInputCallback(int uid) {
        ImApp imApp = getImApp(uid);
        if (imApp != null && !BenchMarkMode.getInstance().isInBenchmarkMode() && SystemState.getInstance().inNormalMode()) {
            this.mFreezerHandle.forceThaw(imApp.uid, imApp.pkgName, UNFREEZE_REASON_NET_SNS);
        }
    }

    public void onTcpErrorCallback(int uid, int errReason) {
        ImApp imApp;
        if (this.mStatsCallback == null || (imApp = getImApp(uid)) == null) {
            return;
        }
        this.mStatsCallback.notifySockErrorCode(imApp.pkgName, imApp.uid, errReason);
    }

    public void onTcpConnectCallback(TcpInfo tcpInfo) {
        ImApp imApp;
        if (tcpInfo == null || (imApp = getImApp(tcpInfo.getUid())) == null) {
            return;
        }
        int oldPushTcpSize = imApp.getPushTcpSize();
        imApp.onTcpConnect(tcpInfo);
        int curPushTcpSize = imApp.getPushTcpSize();
        if (oldPushTcpSize == 0 && curPushTcpSize > 0) {
            if (this.mStatsCallback != null) {
                this.mStatsCallback.onTcpHeartbeatEstablished(imApp.pkgName, imApp.uid);
            }
            notifyPushTcpEvents(imApp.pkgName, imApp.uid, true, "");
        }
    }

    public void onTcpDisConnectCallback(TcpInfo tcpInfo) {
        ImApp imApp;
        if (tcpInfo == null || (imApp = getImApp(tcpInfo.getUid())) == null) {
            return;
        }
        int oldPushTcpSize = imApp.getPushTcpSize();
        imApp.onTcpDisconnect(tcpInfo);
        if (imApp.getPushTcpSize() <= 0 && imApp.inFrozen() && !BenchMarkMode.getInstance().isInBenchmarkMode() && SystemState.getInstance().inNormalMode()) {
            this.mFreezerHandle.forceThaw(imApp.uid, imApp.pkgName, UNFREEZE_REASON_NET_NOT_TCP);
        }
        int curPushTcpSize = imApp.getPushTcpSize();
        if (oldPushTcpSize > 0 && curPushTcpSize <= 0) {
            if (this.mStatsCallback != null) {
                this.mStatsCallback.onTcpDisConnect(imApp.pkgName, imApp.uid);
            }
            Message m = this.mHandler.obtainMessage(6, imApp);
            this.mHandler.sendMessageDelayed(m, 150L);
        }
    }

    public void binderDiedCallback() {
        loge("NetBoosterd died!");
        this.mNetBoosterLive = false;
        synchronized (this.mImAppLock) {
            for (ImApp imApp : this.mUidToImApp.values()) {
                this.mFreezerHandle.forceThaw(imApp.uid, imApp.pkgName, "NetBoosterd died");
            }
        }
        initNetBoosterd();
    }

    private boolean useVpsnhService(String version) throws NumberFormatException {
        try {
            int length = version.length();
            if (length == 0) {
                return false;
            }
            int pointIndex = version.indexOf(LcmContext.LCM_JSON_DELIMITER_OBJ);
            if (pointIndex < 0) {
                return Integer.parseInt(version) > 6;
            }
            if (pointIndex == 0) {
                return false;
            }
            if (pointIndex == length - 1) {
                return Integer.parseInt(version.substring(0, pointIndex)) > 6;
            }
            String majorString = version.substring(0, pointIndex);
            int majorVersion = Integer.parseInt(majorString);
            String minorString = version.substring(pointIndex + 1, length);
            int minorVersion = Integer.parseInt(minorString);
            if (majorVersion < 6) {
                return false;
            }
            return majorVersion > 6 || minorVersion >= 6;
        } catch (Exception e) {
            loge("useVpsnhService: exception :" + version);
            return false;
        }
    }

    public void onSleepModeStateChanged(boolean inSleepMode) {
        if (!inSleepMode && this.mIsSleepMode) {
            synchronized (this.mImAppLock) {
                for (ImApp imApp : this.mUidToImApp.values()) {
                    this.mFreezerHandle.forceThaw(imApp.uid, imApp.pkgName, "im app exit sleep mode");
                }
            }
        }
        this.mIsSleepMode = inSleepMode;
    }
}
