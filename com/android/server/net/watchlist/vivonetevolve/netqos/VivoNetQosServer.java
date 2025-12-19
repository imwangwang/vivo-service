package com.android.server.net.watchlist.vivonetevolve.netqos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.WindowManagerPolicyConstants;
import com.android.internal.telephony.ITelephony;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.internal.util.State;
import com.android.internal.util.StateMachine;
import com.android.server.connectivity.Vpn;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor;
import com.android.server.net.watchlist.vivonetevolve.netlimit.NetLimitAction;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgDispatcher;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler;
import com.android.server.net.watchlist.vivonetevolve.netproc.NetProcInfo;
import com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer;
import com.android.server.wm.WindowManagerService;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneConstants;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetQosServer extends StateMachine implements VivoNetEvolveConstants, VivoNetEvolveMsgHandler {
    private static final int CONFLICT_AVOID_DURATION = 2000;
    private static final int CONTINUE_LIMIT_DURATION = 1800000;
    private static final int EVENT_FOREGROUND_UID_CHANGED = 6;
    private static final int EVENT_HANDLE_CONCERN_VNE_MSG = 1;
    private static final int EVENT_HANDLE_KERNEL_CONNECTED = 2;
    private static final int EVENT_LIMIT_OHTER_APP_CHANGED = 7;
    private static final int EVENT_NET_RTT_UPDATED = 14;
    private static final int EVENT_NET_STUCK_DETECTED = 13;
    private static final int EVENT_QOS_SENCE_CHANGED = 8;
    private static final int EVENT_SCREEN_STATE_CHANGED = 5;
    private static final int EVENT_SWITCH_NET_QOS_SERVER = 4;
    private static final int EVENT_SWITCH_SETTING_CHANGED = 3;
    private static final int EVENT_TEMPORARY_QOS_END = 10;
    private static final int EVENT_UID_NETSPEED_CHANGED = 11;
    private static final int EVENT_UPDATE_NET_QOS_ACTION = 12;
    private static final int EVENT_VDC_NET_QOS_OVERVIEW = 15;
    private static final int EVENT_VPN_STATE_CHANGED = 9;
    private static final int HIGH_SPEED_THRESHOLD = 500;
    private static String LOG_TAG = "VNE-VNQS";
    private static final int LOW_SPEED_THRESHOLD = 200;
    private static final int MAX_SLEEP_INTERVAL = 5;
    private static final int MAX_SLEEP_PERIOD = 200;
    private static final int MED_SPEED_THRESHOLD = 300;
    private static final int MIN_SLEEP_INTERVAL = 1;
    private static final int MIN_SLEEP_PERIOD = 50;
    private static final int QOS_SCENE_UPDATE_INTERVAL = 3000;
    private static final String SETTINGS_KEY_SWITCHER_ENABLE = "smart_network_speed_distribution";
    private static final int SPEED_HIGH_DURATION = 4;
    private static final int SPEED_LOW_DURATION = 2;
    private Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> mAllUidGlobalNetspeed;
    private Map<Integer, Long> mAppStartUids;
    private Set<Integer> mAudioUids;
    private CareerModeCallback mCareerModeCallback;
    private CareerModeMonitor mCareerModeMonitor;
    private HashSet<Integer> mCareerModeUids;
    private CollisionAvoidState mCollisionAvoidState;
    private Set<Integer> mConcernMsgs;
    private Map<Integer, Set<NetProcInfo>> mConcernUidProcs;
    private Context mContext;
    private ContinueLimitState mContinueLimitState;
    private Set<Integer> mForegroundUids;
    private Set<Integer> mGameHangupUids;
    private Map<Integer, Long> mGameUids;
    private IdleState mIdleState;
    private final BroadcastReceiver mIntentReceiver;
    private boolean mKernelSupport;
    private long mLastAppSwipeTime;
    private LimitAllOtherState mLimitAllOtherState;
    private VivoNetEvolveConstants.NetDiagListener mNetDiagListener;
    private VivoNetEvolveConstants.NetProcListener mNetProcListener;
    private VivoNetEvolveConstants.AnalyserConfigListener mNetQosConfListener;
    private NetQosConfig mNetQosConfig;
    private Map<Integer, NetQosRecord> mNetQosRecordOverview;
    private Map<Integer, NetQosRecord> mNetQosRecordRunning;
    private VivoNetEvolveConstants.NetTrafficListener mNetTrafficListener;
    private ISceneListener mQosEventListener;
    private boolean mQosEventRegisted;
    private long mQosSceneUpdateTime;
    private ReadyState mReadyState;
    private RunningState mRunningState;
    private StartedState mStartedState;
    private StopedState mStopedState;
    private ContentObserver mSwitcherSettingsObserver;
    private Map<Integer, NetLimitAction> mUidActions;
    private VivoNetEvolveConstants.UidStateListener mUidStateListener;
    private WindowManagerPolicyConstants.PointerEventListener mVNEInputEventReceiver;
    private Set<Integer> mVideoUids;
    private VivoNetEvolve mVivoNetEvolve;
    private VivoNetEvolveMsgDispatcher mVneMsgDispatcher;
    private Set<Integer> mVpnUids;
    private WindowManagerService mWindowManagerService;

    private static class QosSenceEvent {
        public int eventId;
        public int eventType;
        public int eventUid;

        private QosSenceEvent() {
            this.eventId = -1;
            this.eventType = -1;
            this.eventUid = -1;
        }
    }

    private static class NetQosRecord {
        public long mForegroundDuration;
        public int mNetStuckTime;
        public String mRecordPack;
        public int mRecordUid;
        public double mRttAve;
        public double mRttVar;
        public int mSockNum;

        private NetQosRecord() {
            this.mRecordUid = -1;
            this.mRecordPack = "";
            this.mForegroundDuration = 0L;
            this.mNetStuckTime = 0;
            this.mSockNum = 0;
            this.mRttAve = 0.0d;
            this.mRttVar = 0.0d;
        }
    }

    private class CareerModeCallback extends CareerModeMonitor.CareerModeCallback {
        public CareerModeCallback(Executor executor) {
            super(executor);
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.careermode.CareerModeMonitor.CareerModeCallback
        public void onCareerModeAppChanged(Set<Integer> careerUids) {
            super.onCareerModeAppChanged(careerUids);
            VivoNetQosServer.this.mCareerModeUids.clear();
            VivoNetQosServer.this.mCareerModeUids.addAll(careerUids);
            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
        }
    }

    public VivoNetQosServer(Context context, Looper looper, VivoNetEvolve vivoNetEvolve, VivoNetEvolveMsgDispatcher vivoNetEvolveMsgDispatcher) {
        super(LOG_TAG, looper);
        this.mConcernMsgs = (Set) Stream.of(0).collect(Collectors.toSet());
        this.mKernelSupport = false;
        this.mQosEventRegisted = false;
        this.mVpnUids = new HashSet();
        this.mForegroundUids = new HashSet();
        this.mGameUids = new HashMap();
        this.mAudioUids = new HashSet();
        this.mVideoUids = new HashSet();
        this.mAppStartUids = new HashMap();
        this.mGameHangupUids = new HashSet();
        this.mCareerModeUids = new HashSet<>();
        this.mConcernUidProcs = new HashMap();
        this.mAllUidGlobalNetspeed = new HashMap();
        this.mUidActions = new HashMap();
        this.mQosSceneUpdateTime = 0L;
        this.mLastAppSwipeTime = 0L;
        this.mStopedState = new StopedState();
        this.mStartedState = new StartedState();
        this.mIdleState = new IdleState();
        this.mRunningState = new RunningState();
        this.mReadyState = new ReadyState();
        this.mCollisionAvoidState = new CollisionAvoidState();
        this.mContinueLimitState = new ContinueLimitState();
        this.mLimitAllOtherState = new LimitAllOtherState();
        this.mNetQosRecordOverview = new HashMap();
        this.mNetQosRecordRunning = new HashMap();
        this.mSwitcherSettingsObserver = new ContentObserver(0 == true ? 1 : 0) { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(3), 0L);
            }
        };
        this.mNetQosConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer.2
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onNetQosConfigChanged(NetQosConfig newNetQosConfig) {
                VivoNetQosServer.this.mNetQosConfig = newNetQosConfig;
                VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
            }
        };
        this.mUidStateListener = new VivoNetEvolveConstants.UidStateListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer.3
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.UidStateListener
            public void onForegroundUidUpdated(Set<Integer> newForegroundUids) {
                VivoNetQosServer.this.mForegroundUids.clear();
                VivoNetQosServer.this.mForegroundUids.addAll(newForegroundUids);
                VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(6), 0L);
            }
        };
        this.mNetTrafficListener = new VivoNetEvolveConstants.NetTrafficListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer.4
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetTrafficListener
            public void onAllUidGlobalNetspeedUpdated(Map<Integer, LinkedList<VivoNetEvolveConstants.VneNetspeedRecord>> newAllUidGlobalNetspeed) {
                VivoNetQosServer.this.mAllUidGlobalNetspeed.clear();
                VivoNetQosServer.this.mAllUidGlobalNetspeed.putAll(newAllUidGlobalNetspeed);
                VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(11), 0L);
            }
        };
        this.mQosEventListener = new ISceneListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer.5
            @Override // com.vivo.services.qos.scene.ISceneListener
            public void onSceneStateChange(int i, int i2, int i3, boolean z, int i4, int i5, int i6, String str, String str2, String str3, int i7, String str4, long j) {
                if (i4 > 10000 || i == 4) {
                    QosSenceEvent qosSenceEvent = new QosSenceEvent();
                    qosSenceEvent.eventType = !z ? 1 : 0;
                    qosSenceEvent.eventUid = i4;
                    if (i == 4) {
                        if (SceneConstants.GAME_REASON_SCENE_SWITCH.equals(str4)) {
                            qosSenceEvent.eventId = 0;
                        } else if (SceneConstants.GAME_REASON_HANG_UP_SWITCH.equals(str4)) {
                            qosSenceEvent.eventId = 5;
                        }
                    } else if (i == 6) {
                        qosSenceEvent.eventId = 2;
                    } else if (i == 7) {
                        qosSenceEvent.eventId = 3;
                    } else if (i == 2) {
                        qosSenceEvent.eventId = 1;
                    } else if (i == 1) {
                        qosSenceEvent.eventId = 4;
                    }
                    VivoNetQosServer.this.sendMessage(VivoNetQosServer.this.obtainMessage(8, qosSenceEvent));
                }
            }

            @Override // com.vivo.services.qos.scene.ISceneListener
            public void onSceneStateChange(int sceneId, Bundle data) {
            }
        };
        this.mVNEInputEventReceiver = new WindowManagerPolicyConstants.PointerEventListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer.6
            public void onPointerEvent(MotionEvent event) {
                try {
                    if (event.getAction() == 0) {
                        QosSenceEvent qosSenceEvent = new QosSenceEvent();
                        qosSenceEvent.eventId = 1;
                        qosSenceEvent.eventType = 0;
                        qosSenceEvent.eventUid = -1;
                        VivoNetQosServer.this.sendMessage(VivoNetQosServer.this.obtainMessage(8, qosSenceEvent));
                    }
                } catch (Exception e) {
                    VivoNetQosServer.this.logd("VNEInputEventReceiver Exception happened: " + e.getMessage());
                }
            }
        };
        this.mNetProcListener = new VivoNetEvolveConstants.NetProcListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer.7
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetProcListener
            public void onConcernNetProcChanged(Map<Integer, Set<NetProcInfo>> concernNetProcs) {
                VivoNetQosServer.this.mConcernUidProcs.clear();
                if (concernNetProcs != null && !concernNetProcs.isEmpty()) {
                    Iterator<Integer> it = concernNetProcs.keySet().iterator();
                    while (it.hasNext()) {
                        int netProcUid = it.next().intValue();
                        if (!VivoNetQosServer.this.isInHighPrioExceptList(Integer.valueOf(netProcUid))) {
                            VivoNetQosServer.this.mConcernUidProcs.put(Integer.valueOf(netProcUid), concernNetProcs.get(Integer.valueOf(netProcUid)));
                        }
                    }
                }
                VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(7), 0L);
            }
        };
        this.mNetDiagListener = new VivoNetEvolveConstants.NetDiagListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer.8
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetDiagListener
            public void onNetStuckDetect(int uid) {
                VivoNetQosServer.this.sendMessage(VivoNetQosServer.this.obtainMessage(13, uid));
            }

            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetDiagListener
            public void onNetRTTReport(int uid, int rttAve, int rttVar) {
                VivoNetQosServer.this.sendMessage(VivoNetQosServer.this.obtainMessage(14, rttAve, rttVar, Integer.valueOf(uid)));
            }
        };
        this.mIntentReceiver = new BroadcastReceiver() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer.9
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                if (action.equals("android.intent.action.SCREEN_ON")) {
                    VivoNetQosServer.this.logd("Screen on");
                    VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(5, true), 0L);
                } else if (action.equals("android.intent.action.SCREEN_OFF")) {
                    VivoNetQosServer.this.logd("Screen off");
                    VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(5, false), 0L);
                }
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mVneMsgDispatcher = vivoNetEvolveMsgDispatcher;
        this.mCareerModeMonitor = CareerModeMonitor.getInstance();
        this.mCareerModeCallback = new CareerModeCallback(new HandlerExecutor(new Handler(looper)));
        addState(this.mStopedState);
        addState(this.mStartedState);
        addState(this.mIdleState, this.mStartedState);
        addState(this.mRunningState, this.mStartedState);
        addState(this.mReadyState, this.mRunningState);
        addState(this.mCollisionAvoidState, this.mRunningState);
        addState(this.mContinueLimitState, this.mRunningState);
        addState(this.mLimitAllOtherState, this.mRunningState);
        setInitialState(this.mStopedState);
        this.mVneMsgDispatcher.registerConcernMsg(this.mConcernMsgs, this);
        this.mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor(SETTINGS_KEY_SWITCHER_ENABLE), false, this.mSwitcherSettingsObserver);
    }

    public void switchNetQosServer(boolean enable) {
        sendUniqueMessage(obtainMessage(4, Boolean.valueOf(enable)), 0L);
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler
    public void handleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        if (this.mConcernMsgs.contains(Integer.valueOf(msg.getMsgId()))) {
            sendMessage(obtainMessage(1, msg));
        } else {
            logd("received unconcerned vne msg = " + msg.getMsgId());
        }
    }

    public void startVpnNetQos(Vpn vpn) {
        if (vpn == null) {
            logd("start failed, vpn is null");
        } else {
            sendMessage(obtainMessage(9, 0, 0, vpn));
        }
    }

    public void stopVpnNetQos(Vpn vpn) {
        if (vpn == null) {
            logd("stop failed, vpn is null");
        } else {
            sendMessage(obtainMessage(9, 1, 0, vpn));
        }
    }

    public void onVDCAlarmScheduled() {
        if (!VivoNetEvolve.isCalledFromVNE("onVDCAlarmScheduled")) {
            return;
        }
        sendUniqueMessage(obtainMessage(15), 0L);
    }

    private class StopedState extends State {
        private StopedState() {
        }

        public void enter() {
            VivoNetQosServer.LOG_TAG = "VNE-VNQS-[StopedState]";
            VivoNetQosServer.this.logd("enter");
            VivoNetQosServer.this.mUidActions.clear();
            VivoNetQosServer.this.sendNetQosActionToKernel();
        }

        public void exit() {
            VivoNetQosServer.this.logd("exit");
        }

        public boolean processMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    VivoNetEvolveMsg vneMsg = (VivoNetEvolveMsg) msg.obj;
                    switch (vneMsg.getMsgId()) {
                        case 0:
                            VivoNetQosServer.this.mKernelSupport = true;
                            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(2), 0L);
                        default:
                            return true;
                    }
                case 2:
                case 3:
                    VivoNetQosServer.this.registerQosEventListener();
                    boolean settingEnabled = VivoNetQosServer.this.isSwitchSettingEnabled();
                    if (VivoNetQosServer.this.mQosEventRegisted && settingEnabled) {
                        VivoNetQosServer.this.switchNetQosServer(true);
                    } else if (!VivoNetQosServer.this.mQosEventRegisted) {
                        VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(2), 10000L);
                    }
                    return true;
                case 4:
                    boolean enable = ((Boolean) msg.obj).booleanValue();
                    if (enable) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mReadyState);
                    }
                    return true;
                case 8:
                    QosSenceEvent qosSenceEvent = (QosSenceEvent) msg.obj;
                    VivoNetQosServer.this.updateQosSenceUids(qosSenceEvent);
                    return true;
                case 9:
                    Vpn vpn = (Vpn) msg.obj;
                    String vpnPackage = vpn.getPackage();
                    if (vpnPackage == null || vpnPackage.isEmpty() || vpnPackage.equals("[Legacy VPN]")) {
                        VivoNetQosServer.this.logd("unkown or legacy vpn no need net qos");
                    } else {
                        int vpnUid = VivoNetQosServer.this.mVivoNetEvolve.parsePackageUid(vpnPackage);
                        if (-1 == vpnUid) {
                            VivoNetQosServer.this.logd("parse uid failed for vpn: " + vpnPackage);
                        } else if (msg.arg1 == 0 && !VivoNetQosServer.this.mVpnUids.contains(Integer.valueOf(vpnUid))) {
                            VivoNetQosServer.this.mVpnUids.add(Integer.valueOf(vpnUid));
                            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
                        } else if (1 == msg.arg1 && VivoNetQosServer.this.mVpnUids.contains(Integer.valueOf(vpnUid))) {
                            VivoNetQosServer.this.mVpnUids.remove(Integer.valueOf(vpnUid));
                            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
                        }
                    }
                    return true;
                case 15:
                    VivoNetQosServer.this.VDCNetQosOverView();
                    return true;
                default:
                    VivoNetQosServer.this.logd("shouldn't happen but ignore msg.what = " + msg.what);
                    return true;
            }
        }
    }

    private class StartedState extends State {
        private StartedState() {
        }

        public void enter() {
            VivoNetQosServer.LOG_TAG = "VNE-VNQS-[StartedState]";
            VivoNetQosServer.this.logd("enter");
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.intent.action.SCREEN_ON");
            filter.addAction("android.intent.action.SCREEN_OFF");
            VivoNetQosServer.this.mContext.registerReceiver(VivoNetQosServer.this.mIntentReceiver, filter, null, VivoNetQosServer.this.mVivoNetEvolve.getHandler(), 2);
            VivoNetQosServer.this.mForegroundUids.clear();
            VivoNetQosServer.this.mVivoNetEvolve.registerUidStateListener(VivoNetQosServer.this.mUidStateListener);
        }

        public void exit() {
            VivoNetQosServer.this.mContext.unregisterReceiver(VivoNetQosServer.this.mIntentReceiver);
            VivoNetQosServer.this.mVivoNetEvolve.unregisterUidStateListener(VivoNetQosServer.this.mUidStateListener);
            VivoNetQosServer.this.mVpnUids.clear();
            VivoNetQosServer.this.mForegroundUids.clear();
            VivoNetQosServer.this.logd("exit");
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        public boolean processMessage(Message msg) {
            switch (msg.what) {
                case 3:
                    boolean settingEnabled = VivoNetQosServer.this.isSwitchSettingEnabled();
                    if (!settingEnabled) {
                        VivoNetQosServer.this.switchNetQosServer(false);
                    }
                    return true;
                case 4:
                    boolean enable = ((Boolean) msg.obj).booleanValue();
                    if (!enable) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mStopedState);
                    }
                    return true;
                case 8:
                    QosSenceEvent qosSenceEvent = (QosSenceEvent) msg.obj;
                    VivoNetQosServer.this.updateQosSenceUids(qosSenceEvent);
                    return true;
                case 9:
                    Vpn vpn = (Vpn) msg.obj;
                    String vpnPackage = vpn.getPackage();
                    if (vpnPackage == null || vpnPackage.isEmpty() || vpnPackage.equals("[Legacy VPN]")) {
                        VivoNetQosServer.this.logd("unkown or legacy vpn no need net qos");
                    } else {
                        int vpnUid = VivoNetQosServer.this.mVivoNetEvolve.parsePackageUid(vpnPackage);
                        if (-1 == vpnUid) {
                            VivoNetQosServer.this.logd("parse uid failed for vpn: " + vpnPackage);
                        } else if (msg.arg1 == 0 && !VivoNetQosServer.this.mVpnUids.contains(Integer.valueOf(vpnUid))) {
                            VivoNetQosServer.this.mVpnUids.add(Integer.valueOf(vpnUid));
                            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
                        } else if (1 == msg.arg1 && VivoNetQosServer.this.mVpnUids.contains(Integer.valueOf(vpnUid))) {
                            VivoNetQosServer.this.mVpnUids.remove(Integer.valueOf(vpnUid));
                            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
                        }
                    }
                    return true;
                case 15:
                    VivoNetQosServer.this.VDCNetQosOverView();
                    return true;
                default:
                    return true;
            }
        }
    }

    private class IdleState extends State {
        private IdleState() {
        }

        public void enter() {
            VivoNetQosServer.LOG_TAG = "VNE-VNQS-[IdleState]";
            VivoNetQosServer.this.logd("enter");
            VivoNetQosServer.this.mUidActions.clear();
            VivoNetQosServer.this.sendNetQosActionToKernel();
            VivoNetQosServer.this.updateNetQosRecordOverview(null);
        }

        public void exit() {
            VivoNetQosServer.this.logd("exit");
        }

        public boolean processMessage(Message msg) {
            switch (msg.what) {
                case 5:
                    boolean screenOn = ((Boolean) msg.obj).booleanValue();
                    if (screenOn) {
                        if (!VivoNetQosServer.this.mGameUids.isEmpty()) {
                            VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mContinueLimitState);
                        } else if (VivoNetQosServer.this.isInAudioVideoHighPrio() || !VivoNetQosServer.this.mCareerModeUids.isEmpty()) {
                            VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mCollisionAvoidState);
                        } else {
                            VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mReadyState);
                        }
                    }
                    return true;
                default:
                    return false;
            }
        }
    }

    private class RunningState extends State {
        private RunningState() {
        }

        public void enter() {
            VivoNetQosServer.LOG_TAG = "VNE-VNQS-[RunningState]";
            VivoNetQosServer.this.logd("enter");
            VivoNetQosServer.this.mAllUidGlobalNetspeed.clear();
            VivoNetQosServer.this.mUidActions.clear();
            VivoNetQosServer.this.mVivoNetEvolve.registerAnalyserConfigListener(VivoNetQosServer.this.mNetQosConfListener);
            VivoNetQosServer.this.mVivoNetEvolve.registerNetTrafficListener(VivoNetQosServer.this.mNetTrafficListener);
            VivoNetQosServer.this.mVivoNetEvolve.registerNetDiagListener(VivoNetQosServer.this.mNetDiagListener);
            VivoNetQosServer.this.mVivoNetEvolve.registerNetProcListener(VivoNetQosServer.this.mNetProcListener);
            VivoNetQosServer.this.mCareerModeMonitor.registerProcessCallback(VivoNetQosServer.this.mCareerModeCallback);
            VivoNetQosServer.this.updateNetQosRecordOverview(VivoNetQosServer.this.getUidsInHighPrio());
        }

        public void exit() {
            VivoNetQosServer.this.mVivoNetEvolve.unregisterAnalyserConfigListener(VivoNetQosServer.this.mNetQosConfListener);
            VivoNetQosServer.this.mVivoNetEvolve.unregisterNetTrafficListener(VivoNetQosServer.this.mNetTrafficListener);
            VivoNetQosServer.this.mVivoNetEvolve.unregisterNetDiagListener(VivoNetQosServer.this.mNetDiagListener);
            VivoNetQosServer.this.mCareerModeMonitor.unregisterProcessCallback(VivoNetQosServer.this.mCareerModeCallback);
            VivoNetQosServer.this.mAllUidGlobalNetspeed.clear();
            VivoNetQosServer.this.mUidActions.clear();
            VivoNetQosServer.this.logd("exit");
        }

        public boolean processMessage(Message msg) {
            switch (msg.what) {
                case 5:
                    boolean screenOn = ((Boolean) msg.obj).booleanValue();
                    if (!screenOn) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mIdleState);
                        break;
                    }
                    break;
                case 6:
                    VivoNetQosServer.this.updateNetQosRecordOverview(VivoNetQosServer.this.getUidsInHighPrio());
                    VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
                    break;
                case 11:
                    VivoNetQosServer.this.handleUidNetSpeedChanged();
                    break;
                case 13:
                    VivoNetQosServer.this.updateNetQosRecordRunningForStuck(msg.arg1);
                    break;
                case 14:
                    VivoNetQosServer.this.updateNetQosRecordRunningForRTT(((Integer) msg.obj).intValue(), msg.arg1, msg.arg2);
                    break;
            }
            return true;
        }
    }

    private class ReadyState extends State {
        private ReadyState() {
        }

        public void enter() {
            VivoNetQosServer.LOG_TAG = "VNE-VNQS-[ReadyState]";
            VivoNetQosServer.this.logd("enter");
            VivoNetQosServer.this.mUidActions.clear();
            VivoNetQosServer.this.sendNetQosActionToKernel();
        }

        public void exit() {
            VivoNetQosServer.this.logd("exit");
        }

        public boolean processMessage(Message msg) {
            switch (msg.what) {
                case 7:
                    if (!VivoNetQosServer.this.mConcernUidProcs.isEmpty()) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mLimitAllOtherState);
                    }
                    return true;
                case 8:
                    QosSenceEvent qosSenceEvent = (QosSenceEvent) msg.obj;
                    VivoNetQosServer.this.updateQosSenceUids(qosSenceEvent);
                    VivoNetQosServer.this.updateNetQosRecordOverview(VivoNetQosServer.this.getUidsInHighPrio());
                    if (!VivoNetQosServer.this.mAppStartUids.isEmpty()) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mLimitAllOtherState);
                    } else if (!VivoNetQosServer.this.mGameUids.isEmpty()) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mContinueLimitState);
                    } else if (VivoNetQosServer.this.isInAudioVideoHighPrio() || !VivoNetQosServer.this.mCareerModeUids.isEmpty()) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mCollisionAvoidState);
                    } else if (!VivoNetQosServer.this.mForegroundUids.isEmpty() && qosSenceEvent.eventType == 0 && 1 == qosSenceEvent.eventId) {
                        VivoNetQosServer.this.mLastAppSwipeTime = SystemClock.elapsedRealtime();
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mCollisionAvoidState);
                    }
                    return true;
                default:
                    return false;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class CollisionAvoidState extends State {
        private CollisionAvoidState() {
        }

        public void enter() {
            VivoNetQosServer.LOG_TAG = "VNE-VNQS-[CAState]";
            VivoNetQosServer.this.logd("enter");
            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(10), VivoNetEvolve.RETRY_INTERVAL_UNIT);
        }

        public void exit() {
            VivoNetQosServer.this.logd("exit");
        }

        public boolean processMessage(Message msg) {
            switch (msg.what) {
                case 7:
                    if (!VivoNetQosServer.this.mConcernUidProcs.isEmpty()) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mLimitAllOtherState);
                    }
                    return true;
                case 8:
                    QosSenceEvent qosSenceEvent = (QosSenceEvent) msg.obj;
                    VivoNetQosServer.this.updateQosSenceUids(qosSenceEvent);
                    VivoNetQosServer.this.updateNetQosRecordOverview(VivoNetQosServer.this.getUidsInHighPrio());
                    if (!VivoNetQosServer.this.mAppStartUids.isEmpty()) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mLimitAllOtherState);
                    } else if (!VivoNetQosServer.this.mGameUids.isEmpty()) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mContinueLimitState);
                    } else {
                        long current = SystemClock.elapsedRealtime();
                        if (3000 < current - VivoNetQosServer.this.mQosSceneUpdateTime) {
                            VivoNetQosServer.this.mQosSceneUpdateTime = current;
                            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
                        }
                        if (!VivoNetQosServer.this.mForegroundUids.isEmpty() && qosSenceEvent.eventType == 0 && 1 == qosSenceEvent.eventId) {
                            VivoNetQosServer.this.mLastAppSwipeTime = current;
                            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(10), VivoNetEvolve.RETRY_INTERVAL_UNIT);
                        }
                    }
                    return true;
                case 9:
                case 11:
                default:
                    return false;
                case 10:
                    long current2 = SystemClock.elapsedRealtime();
                    if (!VivoNetQosServer.this.isInAudioVideoHighPrio() && VivoNetQosServer.this.mCareerModeUids.isEmpty() && current2 - VivoNetQosServer.this.mLastAppSwipeTime > VivoNetEvolve.RETRY_INTERVAL_UNIT) {
                        VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mReadyState);
                    } else {
                        VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(10), VivoNetEvolve.RETRY_INTERVAL_UNIT);
                    }
                    return true;
                case 12:
                    updateConflictAvoidConf();
                    return true;
            }
        }

        private void updateConflictAvoidConf() {
            int i;
            int i2;
            NetLimitAction newAction;
            long current = SystemClock.elapsedRealtime();
            final int limitSpeedThreshold = VivoNetQosServer.this.isInAudioVideoHighPrio() ? 500 : 300;
            Map<Integer, NetLimitAction> newUidActions = new HashMap<>();
            if (current - VivoNetQosServer.this.mLastAppSwipeTime <= VivoNetEvolve.RETRY_INTERVAL_UNIT) {
                for (Integer foregroundUid : VivoNetQosServer.this.mForegroundUids) {
                    if (VivoNetQosServer.this.mGameHangupUids.contains(foregroundUid)) {
                        VivoNetQosServer.this.logd("foreground uid = " + foregroundUid + " skip flush as in game hangup list");
                    } else {
                        NetLimitAction newAction2 = VivoNetQosServer.this.getNewNetQosAction(foregroundUid.intValue(), 1);
                        if (newAction2 != null) {
                            newUidActions.put(Integer.valueOf(newAction2.getUid()), newAction2);
                            VivoNetQosServer.this.logd("foreground uid = " + newAction2.getUid() + " mark fluxing");
                        }
                    }
                }
            }
            for (Integer audioUid : VivoNetQosServer.this.mAudioUids) {
                if (VivoNetQosServer.this.mGameHangupUids.contains(audioUid)) {
                    VivoNetQosServer.this.logd("Audio uid = " + audioUid + " skip flush as in game hangup list");
                } else {
                    NetLimitAction newAction3 = VivoNetQosServer.this.getNewNetQosAction(audioUid.intValue(), 1);
                    if (newAction3 != null) {
                        newUidActions.put(Integer.valueOf(newAction3.getUid()), newAction3);
                        VivoNetQosServer.this.logd("Audio uid = " + newAction3.getUid() + " mark fluxing");
                    }
                }
            }
            for (Integer videoUid : VivoNetQosServer.this.mVideoUids) {
                if (VivoNetQosServer.this.mGameHangupUids.contains(videoUid)) {
                    VivoNetQosServer.this.logd("video Uid = " + videoUid + " skip flush as in game hangup list");
                } else {
                    NetLimitAction newAction4 = VivoNetQosServer.this.getNewNetQosAction(videoUid.intValue(), 1);
                    if (newAction4 != null) {
                        newUidActions.put(Integer.valueOf(newAction4.getUid()), newAction4);
                        VivoNetQosServer.this.logd("videoUid uid = " + newAction4.getUid() + " mark fluxing");
                    }
                }
            }
            Iterator it = VivoNetQosServer.this.mCareerModeUids.iterator();
            while (it.hasNext()) {
                Integer careerUid = (Integer) it.next();
                if (VivoNetQosServer.this.mGameHangupUids.contains(careerUid)) {
                    VivoNetQosServer.this.logd("career Uid = " + careerUid + " skip flush as in game hangup list");
                } else {
                    NetLimitAction newAction5 = VivoNetQosServer.this.getNewNetQosAction(careerUid.intValue(), 1);
                    if (newAction5 != null) {
                        newUidActions.put(Integer.valueOf(newAction5.getUid()), newAction5);
                        VivoNetQosServer.this.logd("career uid = " + newAction5.getUid() + " mark fluxing");
                    }
                }
            }
            Iterator it2 = VivoNetQosServer.this.mUidActions.values().iterator();
            while (true) {
                i = 1000;
                i2 = 10000;
                if (!it2.hasNext()) {
                    break;
                }
                NetLimitAction oldAction = (NetLimitAction) it2.next();
                if (oldAction.getUid() >= 10000 || 1000 == oldAction.getUid()) {
                    if (!newUidActions.containsKey(Integer.valueOf(oldAction.getUid())) && !VivoNetQosServer.this.mVpnUids.contains(Integer.valueOf(oldAction.getUid())) && ((!VivoNetQosServer.this.mAudioUids.contains(Integer.valueOf(oldAction.getUid())) && !VivoNetQosServer.this.mVideoUids.contains(Integer.valueOf(oldAction.getUid())) && !VivoNetQosServer.this.mForegroundUids.contains(Integer.valueOf(oldAction.getUid())) && !VivoNetQosServer.this.mCareerModeUids.contains(Integer.valueOf(oldAction.getUid()))) || VivoNetQosServer.this.isInHighPrioExceptList(Integer.valueOf(oldAction.getUid())) || VivoNetQosServer.this.mGameHangupUids.contains(Integer.valueOf(oldAction.getUid())))) {
                        if (VivoNetQosServer.this.isInLowPrioExceptList(Integer.valueOf(oldAction.getUid()))) {
                            VivoNetQosServer.this.logd("old uid = " + oldAction.getUid() + " skip limit as in except list");
                        } else if (VivoNetQosServer.this.isUidLowNetSpeed(oldAction.getUid())) {
                            VivoNetQosServer.this.logd("old uid = " + oldAction.getUid() + " changed to FREE as low NetSpeed");
                        } else if (oldAction.getActionType() == 3) {
                            NetLimitAction newAction6 = VivoNetQosServer.this.getNewNetQosAction(oldAction.getUid(), 2);
                            if (newAction6 != null) {
                                newUidActions.put(Integer.valueOf(newAction6.getUid()), newAction6);
                                VivoNetQosServer.this.logd("old uid = " + newAction6.getUid() + " changed from CL to CA");
                            }
                        } else if (oldAction.getActionType() == 2 && (newAction = VivoNetQosServer.this.adjustNetQosActionParam(limitSpeedThreshold, oldAction)) != null) {
                            newUidActions.put(Integer.valueOf(newAction.getUid()), newAction);
                            VivoNetQosServer.this.logd("old uid = " + newAction.getUid() + " keep as CA");
                        }
                    }
                }
            }
            for (Integer netSpeedUid : VivoNetQosServer.this.mAllUidGlobalNetspeed.keySet()) {
                if (netSpeedUid.intValue() >= i2 || i == netSpeedUid.intValue()) {
                    if (newUidActions.containsKey(netSpeedUid)) {
                        i = 1000;
                        i2 = 10000;
                    } else if (!VivoNetQosServer.this.mVpnUids.contains(netSpeedUid) && ((!VivoNetQosServer.this.mAudioUids.contains(netSpeedUid) && !VivoNetQosServer.this.mVideoUids.contains(netSpeedUid) && !VivoNetQosServer.this.mForegroundUids.contains(netSpeedUid) && !VivoNetQosServer.this.mCareerModeUids.contains(netSpeedUid)) || VivoNetQosServer.this.isInHighPrioExceptList(netSpeedUid) || VivoNetQosServer.this.mGameHangupUids.contains(netSpeedUid))) {
                        if (VivoNetQosServer.this.isInLowPrioExceptList(netSpeedUid)) {
                            VivoNetQosServer.this.logd("net speed uid = " + netSpeedUid + " skip limit as in except list");
                        } else {
                            LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidNetspeed = (LinkedList) VivoNetQosServer.this.mAllUidGlobalNetspeed.get(netSpeedUid);
                            long limitSpeedPeriod = uidNetspeed.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer$CollisionAvoidState$$ExternalSyntheticLambda0
                                @Override // java.util.function.Predicate
                                public final boolean test(Object obj) {
                                    return VivoNetQosServer.CollisionAvoidState.lambda$updateConflictAvoidConf$0(limitSpeedThreshold, (VivoNetEvolveConstants.VneNetspeedRecord) obj);
                                }
                            }).count();
                            if (limitSpeedPeriod < 4) {
                                VivoNetQosServer.this.logd("net speed uid = " + netSpeedUid + " skip limit as only " + limitSpeedPeriod + " limit NetSpeed[" + limitSpeedThreshold + "] period");
                                i = 1000;
                            } else {
                                NetLimitAction newAction7 = VivoNetQosServer.this.getNewNetQosAction(netSpeedUid.intValue(), 2);
                                if (newAction7 != null) {
                                    newUidActions.put(Integer.valueOf(newAction7.getUid()), newAction7);
                                    VivoNetQosServer.this.logd("net speed uid = " + netSpeedUid + " changed to CA");
                                }
                                i = 1000;
                                i2 = 10000;
                            }
                        }
                    }
                }
            }
            VivoNetQosServer.this.updateCurNetQosAction(newUidActions);
        }

        static /* synthetic */ boolean lambda$updateConflictAvoidConf$0(int limitSpeedThreshold, VivoNetEvolveConstants.VneNetspeedRecord netspeedRecord) {
            return ((double) limitSpeedThreshold) < netspeedRecord.netspeed;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class ContinueLimitState extends State {
        private ContinueLimitState() {
        }

        public void enter() {
            VivoNetQosServer.LOG_TAG = "VNE-VNQS-[CLState]";
            VivoNetQosServer.this.logd("enter");
            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
        }

        public void exit() {
            VivoNetQosServer.this.logd("exit");
        }

        public boolean processMessage(Message msg) {
            switch (msg.what) {
                case 7:
                    break;
                case 8:
                    QosSenceEvent qosSenceEvent = (QosSenceEvent) msg.obj;
                    VivoNetQosServer.this.updateQosSenceUids(qosSenceEvent);
                    VivoNetQosServer.this.updateNetQosRecordOverview(VivoNetQosServer.this.getUidsInHighPrio());
                    break;
                case 12:
                    updateContinueLimitConf();
                    return true;
                default:
                    return false;
            }
            if (!VivoNetQosServer.this.mAppStartUids.isEmpty() || !VivoNetQosServer.this.mConcernUidProcs.isEmpty()) {
                VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mLimitAllOtherState);
            } else if (VivoNetQosServer.this.mGameUids.isEmpty()) {
                VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mCollisionAvoidState);
            } else {
                long current = SystemClock.elapsedRealtime();
                if (3000 < current - VivoNetQosServer.this.mQosSceneUpdateTime) {
                    VivoNetQosServer.this.mQosSceneUpdateTime = current;
                    VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
                }
            }
            return true;
        }

        private void updateContinueLimitConf() {
            NetLimitAction newAction;
            final int limitSpeedThreshold = 300;
            Map<Integer, NetLimitAction> newUidActions = new HashMap<>();
            for (NetLimitAction oldAction : VivoNetQosServer.this.mUidActions.values()) {
                if (oldAction.getUid() >= 10000 || 1000 == oldAction.getUid()) {
                    if (!newUidActions.containsKey(Integer.valueOf(oldAction.getUid())) && !VivoNetQosServer.this.mVpnUids.contains(Integer.valueOf(oldAction.getUid())) && ((!VivoNetQosServer.this.mAudioUids.contains(Integer.valueOf(oldAction.getUid())) && !VivoNetQosServer.this.mVideoUids.contains(Integer.valueOf(oldAction.getUid())) && !VivoNetQosServer.this.mForegroundUids.contains(Integer.valueOf(oldAction.getUid())) && !VivoNetQosServer.this.mCareerModeUids.contains(Integer.valueOf(oldAction.getUid()))) || VivoNetQosServer.this.isInHighPrioExceptList(Integer.valueOf(oldAction.getUid())) || VivoNetQosServer.this.mGameHangupUids.contains(Integer.valueOf(oldAction.getUid())))) {
                        if (VivoNetQosServer.this.isInLowPrioExceptList(Integer.valueOf(oldAction.getUid()))) {
                            VivoNetQosServer.this.logd("old uid = " + oldAction.getUid() + " skip limit as in except list");
                        } else if (VivoNetQosServer.this.isUidLowNetSpeed(oldAction.getUid())) {
                            VivoNetQosServer.this.logd("old uid = " + oldAction.getUid() + " changed to FREE as low NetSpeed");
                        } else if (oldAction.getActionType() == 2) {
                            NetLimitAction newAction2 = VivoNetQosServer.this.getNewNetQosAction(oldAction.getUid(), 3);
                            if (newAction2 != null) {
                                newUidActions.put(Integer.valueOf(newAction2.getUid()), newAction2);
                                VivoNetQosServer.this.logd("old uid = " + newAction2.getUid() + " changed from CA to CL");
                            }
                        } else if (oldAction.getActionType() == 3 && (newAction = VivoNetQosServer.this.adjustNetQosActionParam(300, oldAction)) != null) {
                            newUidActions.put(Integer.valueOf(newAction.getUid()), newAction);
                            VivoNetQosServer.this.logd("old uid = " + newAction.getUid() + " keep as CL");
                        }
                    }
                }
            }
            for (Integer netSpeedUid : VivoNetQosServer.this.mAllUidGlobalNetspeed.keySet()) {
                if (netSpeedUid.intValue() >= 10000 || 1000 == netSpeedUid.intValue()) {
                    if (!newUidActions.containsKey(netSpeedUid) && !VivoNetQosServer.this.mVpnUids.contains(netSpeedUid) && ((!VivoNetQosServer.this.mAudioUids.contains(netSpeedUid) && !VivoNetQosServer.this.mVideoUids.contains(netSpeedUid) && !VivoNetQosServer.this.mForegroundUids.contains(netSpeedUid) && !VivoNetQosServer.this.mCareerModeUids.contains(netSpeedUid)) || VivoNetQosServer.this.isInHighPrioExceptList(netSpeedUid) || VivoNetQosServer.this.mGameHangupUids.contains(netSpeedUid))) {
                        if (VivoNetQosServer.this.isInLowPrioExceptList(netSpeedUid)) {
                            VivoNetQosServer.this.logd("net speed uid = " + netSpeedUid + " skip limit as in except list");
                        } else {
                            LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidNetspeed = (LinkedList) VivoNetQosServer.this.mAllUidGlobalNetspeed.get(netSpeedUid);
                            long limitSpeedPeriod = uidNetspeed.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer$ContinueLimitState$$ExternalSyntheticLambda0
                                @Override // java.util.function.Predicate
                                public final boolean test(Object obj) {
                                    return VivoNetQosServer.ContinueLimitState.lambda$updateContinueLimitConf$0(limitSpeedThreshold, (VivoNetEvolveConstants.VneNetspeedRecord) obj);
                                }
                            }).count();
                            if (limitSpeedPeriod < 4) {
                                VivoNetQosServer.this.logd("net speed uid = " + netSpeedUid + " skip limit as only " + limitSpeedPeriod + " limit NetSpeed[300] period");
                            } else {
                                NetLimitAction newAction3 = VivoNetQosServer.this.getNewNetQosAction(netSpeedUid.intValue(), 3);
                                if (newAction3 != null) {
                                    newUidActions.put(Integer.valueOf(newAction3.getUid()), newAction3);
                                    VivoNetQosServer.this.logd("net speed uid = " + netSpeedUid + " changed to CL");
                                }
                            }
                        }
                    }
                }
            }
            VivoNetQosServer.this.updateCurNetQosAction(newUidActions);
        }

        static /* synthetic */ boolean lambda$updateContinueLimitConf$0(int limitSpeedThreshold, VivoNetEvolveConstants.VneNetspeedRecord netspeedRecord) {
            return ((double) limitSpeedThreshold) < netspeedRecord.netspeed;
        }
    }

    private class LimitAllOtherState extends State {
        private LimitAllOtherState() {
        }

        public void enter() {
            VivoNetQosServer.LOG_TAG = "VNE-VNQS-[LAState]";
            VivoNetQosServer.this.logd("enter");
            VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
        }

        public void exit() {
            VivoNetQosServer.this.logd("exit");
        }

        public boolean processMessage(Message msg) {
            switch (msg.what) {
                case 7:
                    break;
                case 8:
                    QosSenceEvent qosSenceEvent = (QosSenceEvent) msg.obj;
                    VivoNetQosServer.this.updateQosSenceUids(qosSenceEvent);
                    VivoNetQosServer.this.updateNetQosRecordOverview(VivoNetQosServer.this.getUidsInHighPrio());
                    break;
                case 12:
                    updateLimitAllOtherConf();
                    return true;
                default:
                    return false;
            }
            if (VivoNetQosServer.this.mAppStartUids.isEmpty() && VivoNetQosServer.this.mConcernUidProcs.isEmpty()) {
                if (!VivoNetQosServer.this.mGameUids.isEmpty()) {
                    VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mContinueLimitState);
                } else {
                    VivoNetQosServer.this.transitionTo(VivoNetQosServer.this.mCollisionAvoidState);
                }
            } else {
                long current = SystemClock.elapsedRealtime();
                if (3000 < current - VivoNetQosServer.this.mQosSceneUpdateTime) {
                    VivoNetQosServer.this.mQosSceneUpdateTime = current;
                    VivoNetQosServer.this.sendUniqueMessage(VivoNetQosServer.this.obtainMessage(12), 0L);
                }
            }
            return true;
        }

        private void updateLimitAllOtherConf() {
            Map<Integer, NetLimitAction> newUidActions = new HashMap<>();
            for (Integer appStartUid : VivoNetQosServer.this.mAppStartUids.keySet()) {
                if (VivoNetQosServer.this.mGameHangupUids.contains(appStartUid)) {
                    VivoNetQosServer.this.logd("app start uid = " + appStartUid + " skip flush as in game hangup list");
                } else if (!newUidActions.containsKey(appStartUid)) {
                    NetLimitAction newAction = VivoNetQosServer.this.getNewNetQosAction(appStartUid.intValue(), 4);
                    newUidActions.put(appStartUid, newAction);
                    VivoNetQosServer.this.logd("app start uid = " + appStartUid + " change to la");
                }
            }
            for (Integer concernUid : VivoNetQosServer.this.mConcernUidProcs.keySet()) {
                if (VivoNetQosServer.this.mGameHangupUids.contains(concernUid)) {
                    VivoNetQosServer.this.logd("concern uid = " + concernUid + " skip flush as in game hangup list");
                } else if (!newUidActions.containsKey(concernUid)) {
                    NetLimitAction newAction2 = VivoNetQosServer.this.getNewNetQosAction(concernUid.intValue(), 4);
                    newUidActions.put(concernUid, newAction2);
                    VivoNetQosServer.this.logd("concern uid = " + concernUid + " change to la");
                }
            }
            for (Integer gameUid : VivoNetQosServer.this.mGameUids.keySet()) {
                if (gameUid.intValue() <= 10000) {
                    VivoNetQosServer.this.logd("game uid = " + gameUid + " skip flush fluxing as invalid uid");
                } else if (VivoNetQosServer.this.mGameHangupUids.contains(gameUid)) {
                    VivoNetQosServer.this.logd("game uid = " + gameUid + " skip flush fluxing as in game hangup list");
                } else if (!newUidActions.containsKey(gameUid)) {
                    NetLimitAction newAction3 = VivoNetQosServer.this.getNewNetQosAction(gameUid.intValue(), 1);
                    newUidActions.put(gameUid, newAction3);
                    VivoNetQosServer.this.logd("game uid = " + gameUid + " mark fluxing in la");
                }
            }
            for (Integer foregroundUid : VivoNetQosServer.this.mForegroundUids) {
                if (VivoNetQosServer.this.mGameHangupUids.contains(foregroundUid)) {
                    VivoNetQosServer.this.logd("foreground uid = " + foregroundUid + " skip flush fluxing as in game hangup list");
                } else if (!newUidActions.containsKey(foregroundUid)) {
                    NetLimitAction newAction4 = VivoNetQosServer.this.getNewNetQosAction(foregroundUid.intValue(), 1);
                    newUidActions.put(foregroundUid, newAction4);
                    VivoNetQosServer.this.logd("foreground uid = " + foregroundUid + " mark fluxing in la");
                }
            }
            for (Integer audioUid : VivoNetQosServer.this.mAudioUids) {
                if (VivoNetQosServer.this.mGameHangupUids.contains(audioUid)) {
                    VivoNetQosServer.this.logd("audio uid = " + audioUid + " skip flush as in game hangup list");
                } else if (!newUidActions.containsKey(audioUid)) {
                    NetLimitAction newAction5 = VivoNetQosServer.this.getNewNetQosAction(audioUid.intValue(), 1);
                    newUidActions.put(audioUid, newAction5);
                    VivoNetQosServer.this.logd("audio Uids = " + audioUid + " mark fluxing in la");
                }
            }
            for (Integer videoUid : VivoNetQosServer.this.mVideoUids) {
                if (VivoNetQosServer.this.mGameHangupUids.contains(videoUid)) {
                    VivoNetQosServer.this.logd("video uid = " + videoUid + " skip flush as in game hangup list");
                } else if (!newUidActions.containsKey(videoUid)) {
                    NetLimitAction newAction6 = VivoNetQosServer.this.getNewNetQosAction(videoUid.intValue(), 1);
                    newUidActions.put(videoUid, newAction6);
                    VivoNetQosServer.this.logd("video Uids = " + videoUid + " mark fluxing in la");
                }
            }
            Iterator it = VivoNetQosServer.this.mCareerModeUids.iterator();
            while (it.hasNext()) {
                Integer careerUid = (Integer) it.next();
                if (VivoNetQosServer.this.mGameHangupUids.contains(careerUid)) {
                    VivoNetQosServer.this.logd("career uid = " + careerUid + " skip flush as in game hangup list");
                } else if (!newUidActions.containsKey(careerUid)) {
                    NetLimitAction newAction7 = VivoNetQosServer.this.getNewNetQosAction(careerUid.intValue(), 1);
                    newUidActions.put(careerUid, newAction7);
                    VivoNetQosServer.this.logd("career Uids = " + careerUid + " mark fluxing in la");
                }
            }
            for (Integer vpnUid : VivoNetQosServer.this.mVpnUids) {
                if (!newUidActions.containsKey(vpnUid)) {
                    NetLimitAction newAction8 = VivoNetQosServer.this.getNewNetQosAction(vpnUid.intValue(), 1);
                    newUidActions.put(vpnUid, newAction8);
                    VivoNetQosServer.this.logd("vpn Uids = " + vpnUid + " mark fluxing in la");
                }
            }
            VivoNetQosServer.this.updateCurNetQosAction(newUidActions);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isSwitchSettingEnabled() {
        int value = Settings.Global.getInt(this.mContext.getContentResolver(), SETTINGS_KEY_SWITCHER_ENABLE, 1);
        logd("isSwitchSettingEnabled = " + value);
        return value != 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Set<Integer> getUidsInHighPrio() {
        Set<Integer> highPrioUids = new HashSet<>();
        highPrioUids.addAll(this.mForegroundUids);
        highPrioUids.addAll(this.mGameUids.keySet());
        highPrioUids.addAll(this.mAudioUids);
        highPrioUids.addAll(this.mVideoUids);
        highPrioUids.addAll(this.mCareerModeUids);
        if (this.mNetQosConfig != null && this.mNetQosConfig.mHighPrioExceptUids != null) {
            highPrioUids.removeAll(this.mNetQosConfig.mHighPrioExceptUids);
        }
        return highPrioUids;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isInAudioVideoHighPrio() {
        return (this.mAudioUids.isEmpty() && this.mVideoUids.isEmpty()) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isInHighPrioExceptList(Integer targetUid) {
        if (this.mNetQosConfig == null || this.mNetQosConfig.mHighPrioExceptUids == null) {
            return false;
        }
        return this.mNetQosConfig.mHighPrioExceptUids.contains(targetUid);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isInLowPrioExceptList(Integer targetUid) {
        if (this.mNetQosConfig == null || this.mNetQosConfig.mLowPrioExceptUids == null) {
            return false;
        }
        return this.mNetQosConfig.mLowPrioExceptUids.contains(targetUid);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerQosEventListener() {
        QoSInjectorImpl qosImpl;
        if (this.mQosEventRegisted || (qosImpl = QoSInjectorImpl.getInstance()) == null) {
            return;
        }
        this.mWindowManagerService = ServiceManager.getService("window");
        if (this.mWindowManagerService == null) {
            return;
        }
        qosImpl.registerScene(4, this.mQosEventListener);
        qosImpl.registerScene(6, this.mQosEventListener);
        qosImpl.registerScene(7, this.mQosEventListener);
        qosImpl.registerScene(2, this.mQosEventListener);
        qosImpl.registerScene(1, this.mQosEventListener);
        this.mWindowManagerService.registerPointerEventListener(this.mVNEInputEventReceiver, 0);
        logd("registerQosEventListener");
        this.mQosEventRegisted = true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateQosSenceUids(QosSenceEvent qosSenceEvent) {
        long currentTime = SystemClock.elapsedRealtime();
        if (4 == qosSenceEvent.eventId) {
            if (qosSenceEvent.eventType == 0 && !isInHighPrioExceptList(Integer.valueOf(qosSenceEvent.eventUid))) {
                logd("updateQosSenceUids add app start uid = " + qosSenceEvent.eventUid);
                this.mAppStartUids.put(Integer.valueOf(qosSenceEvent.eventUid), Long.valueOf(currentTime));
            } else if (1 == qosSenceEvent.eventType && this.mAppStartUids.containsKey(Integer.valueOf(qosSenceEvent.eventUid))) {
                logd("updateQosSenceUids del app start uid = " + qosSenceEvent.eventUid);
                this.mAppStartUids.remove(Integer.valueOf(qosSenceEvent.eventUid));
            }
        } else if (qosSenceEvent.eventId == 0) {
            if (qosSenceEvent.eventType == 0 && !isInHighPrioExceptList(Integer.valueOf(qosSenceEvent.eventUid))) {
                logd("updateQosSenceUids add game uid = " + qosSenceEvent.eventUid);
                this.mGameUids.put(Integer.valueOf(qosSenceEvent.eventUid), Long.valueOf(currentTime));
            } else if (1 == qosSenceEvent.eventType) {
                logd("updateQosSenceUids clear game uid");
                this.mGameUids.clear();
            }
        } else if (2 == qosSenceEvent.eventId) {
            if (qosSenceEvent.eventType == 0 && !isInHighPrioExceptList(Integer.valueOf(qosSenceEvent.eventUid))) {
                logd("updateQosSenceUids add audio uid = " + qosSenceEvent.eventUid);
                this.mAudioUids.add(Integer.valueOf(qosSenceEvent.eventUid));
            } else if (1 == qosSenceEvent.eventType && this.mAudioUids.contains(Integer.valueOf(qosSenceEvent.eventUid))) {
                logd("updateQosSenceUids del audio uid = " + qosSenceEvent.eventUid);
                this.mAudioUids.remove(Integer.valueOf(qosSenceEvent.eventUid));
            }
        } else if (3 == qosSenceEvent.eventId) {
            if (qosSenceEvent.eventType == 0 && !isInHighPrioExceptList(Integer.valueOf(qosSenceEvent.eventUid))) {
                logd("updateQosSenceUids add video uid = " + qosSenceEvent.eventUid);
                this.mVideoUids.add(Integer.valueOf(qosSenceEvent.eventUid));
            } else if (1 == qosSenceEvent.eventType && this.mVideoUids.contains(Integer.valueOf(qosSenceEvent.eventUid))) {
                logd("updateQosSenceUids del video uid = " + qosSenceEvent.eventUid);
                this.mVideoUids.remove(Integer.valueOf(qosSenceEvent.eventUid));
            }
        } else if (5 == qosSenceEvent.eventId) {
            if (qosSenceEvent.eventType == 0 && !this.mGameHangupUids.contains(Integer.valueOf(qosSenceEvent.eventUid))) {
                this.mGameHangupUids.add(Integer.valueOf(qosSenceEvent.eventUid));
            } else if (1 == qosSenceEvent.eventType && this.mGameHangupUids.contains(Integer.valueOf(qosSenceEvent.eventUid))) {
                this.mGameHangupUids.remove(Integer.valueOf(qosSenceEvent.eventUid));
            }
        }
        if (!this.mAppStartUids.isEmpty()) {
            Iterator<Map.Entry<Integer, Long>> appStartUidsIt = this.mAppStartUids.entrySet().iterator();
            while (appStartUidsIt.hasNext()) {
                Map.Entry<Integer, Long> entry = appStartUidsIt.next();
                Long appStartBegin = entry.getValue();
                if (VivoNetEvolve.RETRY_INTERVAL_UNIT < currentTime - appStartBegin.longValue()) {
                    logd("app start uid = " + entry.getKey() + " has expired, force stop");
                    appStartUidsIt.remove();
                }
            }
        }
        if (!this.mGameUids.isEmpty()) {
            Iterator<Map.Entry<Integer, Long>> gameUidsIt = this.mGameUids.entrySet().iterator();
            while (gameUidsIt.hasNext()) {
                Map.Entry<Integer, Long> entry2 = gameUidsIt.next();
                Long gameBegin = entry2.getValue();
                if (1800000 < currentTime - gameBegin.longValue()) {
                    logd("game uid = " + entry2.getKey() + " has expired, force stop");
                    gameUidsIt.remove();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleUidNetSpeedChanged() {
        sendUniqueMessage(obtainMessage(12), 0L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isUidLowNetSpeed(int uid) {
        if (!this.mAllUidGlobalNetspeed.containsKey(Integer.valueOf(uid)) || this.mAllUidGlobalNetspeed.get(Integer.valueOf(uid)).size() <= 0) {
            return true;
        }
        LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidNetspeed = this.mAllUidGlobalNetspeed.get(Integer.valueOf(uid));
        long lowSpeedPeriod = uidNetspeed.stream().filter(new Predicate() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer$$ExternalSyntheticLambda1
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return VivoNetQosServer.lambda$isUidLowNetSpeed$0((VivoNetEvolveConstants.VneNetspeedRecord) obj);
            }
        }).count();
        return lowSpeedPeriod >= 2;
    }

    static /* synthetic */ boolean lambda$isUidLowNetSpeed$0(VivoNetEvolveConstants.VneNetspeedRecord netspeedRecord) {
        return 200.0d >= netspeedRecord.netspeed;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public NetLimitAction getNewNetQosAction(int uid, int actionType) {
        NetLimitAction uidAction = new NetLimitAction();
        uidAction.setPriority(0);
        uidAction.setUid(uid);
        uidAction.setActionScope(1);
        switch (actionType) {
            case 1:
            case 4:
            case 5:
                uidAction.setActionType(actionType);
                return uidAction;
            case 2:
                uidAction.setActionType(actionType);
                if (isInAudioVideoHighPrio() || !this.mCareerModeUids.isEmpty()) {
                    uidAction.setPeriod(50);
                } else {
                    uidAction.setPeriod(200);
                }
                return uidAction;
            case 3:
                uidAction.setActionType(actionType);
                uidAction.setInterval(1);
                uidAction.setPeriod(50);
                return uidAction;
            default:
                uidAction.setActionType(-1);
                return uidAction;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public NetLimitAction adjustNetQosActionParam(int limitSpeedThreshold, NetLimitAction oldAction) {
        if (!this.mAllUidGlobalNetspeed.containsKey(Integer.valueOf(oldAction.getUid())) || this.mAllUidGlobalNetspeed.get(Integer.valueOf(oldAction.getUid())).size() <= 0) {
            logd("old uid = " + oldAction.getUid() + " has no NetSpeed record, something wrong here");
            return null;
        }
        NetLimitAction newAction = new NetLimitAction();
        newAction.setPriority(0);
        newAction.setUid(oldAction.getUid());
        newAction.setActionScope(1);
        newAction.setActionType(oldAction.getActionType());
        LinkedList<VivoNetEvolveConstants.VneNetspeedRecord> uidNetspeed = this.mAllUidGlobalNetspeed.get(Integer.valueOf(oldAction.getUid()));
        double uidLastNetspeed = uidNetspeed.getLast().netspeed;
        double uidAveNetspeed = uidNetspeed.stream().mapToDouble(new ToDoubleFunction() { // from class: com.android.server.net.watchlist.vivonetevolve.netqos.VivoNetQosServer$$ExternalSyntheticLambda0
            @Override // java.util.function.ToDoubleFunction
            public final double applyAsDouble(Object obj) {
                return ((VivoNetEvolveConstants.VneNetspeedRecord) obj).netspeed;
            }
        }).sum() / uidNetspeed.size();
        logd("old uid = " + oldAction.getUid() + " uidLastNetspeed = " + ((int) uidLastNetspeed) + " uidAveNetspeed = " + ((int) uidAveNetspeed) + " limitSpeedThreshold = " + limitSpeedThreshold);
        switch (oldAction.getActionType()) {
            case 2:
                int newPeriod = oldAction.getPeriod();
                if (uidAveNetspeed > limitSpeedThreshold && uidLastNetspeed > limitSpeedThreshold * 1.2d) {
                    newPeriod = Math.min(newPeriod + 20, 200);
                } else if (uidAveNetspeed < limitSpeedThreshold * 0.8d || uidLastNetspeed < limitSpeedThreshold * 0.6d) {
                    int newPeriod2 = newPeriod - 10;
                    if (newPeriod2 < 50) {
                        return null;
                    }
                    newPeriod = Math.max(newPeriod2, 50);
                }
                newAction.setPeriod(newPeriod);
                return newAction;
            case 3:
                int oldInterval = oldAction.getInterval();
                int oldPeriod = oldAction.getPeriod();
                if (uidAveNetspeed > limitSpeedThreshold && uidLastNetspeed > limitSpeedThreshold * 1.2d) {
                    int newInterval = oldInterval;
                    int newPeriod3 = oldPeriod + 10;
                    if (newPeriod3 > 200) {
                        if (newInterval <= 1) {
                            newInterval = 1;
                            newPeriod3 = 200;
                        } else {
                            newInterval--;
                            double oldExpect = oldPeriod / oldInterval;
                            newPeriod3 = Math.max(Math.min(((((int) (newInterval * oldExpect)) / 10) + 1) * 10, 200), 50);
                        }
                    }
                    newAction.setInterval(newInterval);
                    newAction.setPeriod(newPeriod3);
                } else if (uidAveNetspeed < limitSpeedThreshold * 0.8d || uidLastNetspeed < limitSpeedThreshold * 0.6d) {
                    int oldPeriod2 = oldPeriod;
                    int newInterval2 = oldInterval;
                    int newPeriod4 = oldPeriod2 - 10;
                    if (newPeriod4 < 50) {
                        if (newInterval2 >= 5) {
                            return null;
                        }
                        newInterval2++;
                        double oldExpect2 = oldPeriod2 / oldInterval;
                        newPeriod4 = Math.max(Math.min((((int) (newInterval2 * oldExpect2)) / 10) * 10, 200), 50);
                    }
                    newAction.setInterval(newInterval2);
                    newAction.setPeriod(newPeriod4);
                } else {
                    newAction.setInterval(oldInterval);
                    newAction.setPeriod(oldPeriod);
                }
                return newAction;
            default:
                return newAction;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateCurNetQosAction(Map<Integer, NetLimitAction> newUidActions) {
        boolean needUpdate = false;
        if (this.mUidActions.size() != newUidActions.size() || !this.mUidActions.keySet().containsAll(newUidActions.keySet())) {
            needUpdate = true;
        } else {
            Iterator<Integer> it = this.mUidActions.keySet().iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                Integer uid = it.next();
                NetLimitAction oldAction = this.mUidActions.get(uid);
                NetLimitAction newAction = newUidActions.get(uid);
                if (!oldAction.equals(newAction)) {
                    needUpdate = true;
                    break;
                }
            }
        }
        if (needUpdate) {
            this.mUidActions.clear();
            this.mUidActions.putAll(newUidActions);
            sendNetQosActionToKernel();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendNetQosActionToKernel() {
        if (this.mKernelSupport && this.mNetQosConfig != null && this.mNetQosConfig.mFeatureEnabled) {
            this.mVivoNetEvolve.updateVNEAction(0, this.mUidActions);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void VDCNetQosOverView() {
        if (!this.mNetQosRecordOverview.isEmpty()) {
            for (NetQosRecord recordOverview : this.mNetQosRecordOverview.values()) {
                if (recordOverview.mNetStuckTime != 0 || recordOverview.mSockNum != 0) {
                    try {
                        ITelephony iTelephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
                        VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_setDataParam");
                        param.put("eventId", Integer.valueOf(VivoNetEvolveConstants.VDC_EVENT_NET_QOS_COLLECT));
                        param.put("NetQosEnable", String.valueOf(this.mKernelSupport && this.mNetQosConfig != null && this.mNetQosConfig.mFeatureEnabled));
                        param.put("PackName", recordOverview.mRecordPack);
                        param.put("Duration", String.valueOf(recordOverview.mForegroundDuration / 1000));
                        param.put("NetStuckTime", String.valueOf(recordOverview.mNetStuckTime));
                        param.put("SockNum", String.valueOf(recordOverview.mSockNum));
                        param.put("RttAve", String.valueOf((int) recordOverview.mRttAve));
                        param.put("RttVar", String.valueOf((int) recordOverview.mRttVar));
                        iTelephony.vivoTelephonyApi(param);
                    } catch (Exception e) {
                        log("e = " + e.toString());
                    }
                }
            }
            this.mNetQosRecordOverview.clear();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNetQosRecordOverview(Set<Integer> highPrioUids) {
        NetQosRecord uidRecordOverview;
        long current = SystemClock.elapsedRealtime();
        Iterator<Map.Entry<Integer, NetQosRecord>> runningRecordIt = this.mNetQosRecordRunning.entrySet().iterator();
        while (true) {
            if (!runningRecordIt.hasNext()) {
                break;
            }
            Map.Entry<Integer, NetQosRecord> runningEntry = runningRecordIt.next();
            if (highPrioUids == null || !highPrioUids.contains(runningEntry.getKey())) {
                NetQosRecord uidRecordRunning = runningEntry.getValue();
                if (this.mNetQosRecordOverview.containsKey(Integer.valueOf(uidRecordRunning.mRecordUid))) {
                    uidRecordOverview = this.mNetQosRecordOverview.get(Integer.valueOf(uidRecordRunning.mRecordUid));
                } else {
                    uidRecordOverview = new NetQosRecord();
                    uidRecordOverview.mRecordUid = uidRecordRunning.mRecordUid;
                    uidRecordOverview.mRecordPack = uidRecordRunning.mRecordPack;
                    this.mNetQosRecordOverview.put(Integer.valueOf(uidRecordOverview.mRecordUid), uidRecordOverview);
                }
                uidRecordOverview.mForegroundDuration += current - uidRecordRunning.mForegroundDuration;
                uidRecordOverview.mNetStuckTime += uidRecordRunning.mNetStuckTime;
                if (uidRecordRunning.mSockNum > 0) {
                    uidRecordOverview.mRttAve = ((uidRecordOverview.mRttAve * uidRecordOverview.mSockNum) + (uidRecordRunning.mRttAve * uidRecordRunning.mSockNum)) / (uidRecordOverview.mSockNum + uidRecordRunning.mSockNum);
                    uidRecordOverview.mRttVar = ((uidRecordOverview.mRttVar * uidRecordOverview.mSockNum) + (uidRecordRunning.mRttVar * uidRecordRunning.mSockNum)) / (uidRecordOverview.mSockNum + uidRecordRunning.mSockNum);
                    uidRecordOverview.mSockNum += uidRecordRunning.mSockNum;
                }
                logd("NetQosOverview:, uid = " + uidRecordOverview.mRecordUid + ", pack = " + uidRecordOverview.mRecordPack + ", ForeDuration = " + (uidRecordOverview.mForegroundDuration / 1000) + ", NetStuckTime = " + uidRecordOverview.mNetStuckTime + ", [SockNum/RttAve/RttVar = " + uidRecordOverview.mSockNum + "/" + uidRecordOverview.mRttAve + "/" + uidRecordOverview.mRttVar + "]");
                runningRecordIt.remove();
            }
        }
        if (this.mNetQosConfig != null && this.mNetQosConfig.mVDCUids != null && highPrioUids != null) {
            for (Integer uid : this.mNetQosConfig.mVDCUids) {
                if (highPrioUids.contains(uid) && !this.mNetQosRecordRunning.containsKey(uid)) {
                    NetQosRecord newUidRecordRunning = new NetQosRecord();
                    newUidRecordRunning.mRecordUid = uid.intValue();
                    newUidRecordRunning.mRecordPack = this.mVivoNetEvolve.parsePackageName(uid.intValue());
                    newUidRecordRunning.mForegroundDuration = current;
                    this.mNetQosRecordRunning.put(Integer.valueOf(newUidRecordRunning.mRecordUid), newUidRecordRunning);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNetQosRecordRunningForStuck(int uid) {
        if (this.mNetQosRecordRunning.containsKey(Integer.valueOf(uid))) {
            NetQosRecord uidRecordRunning = this.mNetQosRecordRunning.get(Integer.valueOf(uid));
            uidRecordRunning.mNetStuckTime++;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateNetQosRecordRunningForRTT(int uid, int rttAve, int rttVar) {
        if (this.mNetQosRecordRunning.containsKey(Integer.valueOf(uid))) {
            NetQosRecord uidRecordRunning = this.mNetQosRecordRunning.get(Integer.valueOf(uid));
            uidRecordRunning.mRttAve = ((uidRecordRunning.mRttAve * uidRecordRunning.mSockNum) + rttAve) / (uidRecordRunning.mSockNum + 1);
            uidRecordRunning.mRttVar = ((uidRecordRunning.mRttVar * uidRecordRunning.mSockNum) + rttVar) / (uidRecordRunning.mSockNum + 1);
            uidRecordRunning.mSockNum++;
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

    protected void logd(String logStr) {
        VSlog.d(LOG_TAG, logStr);
    }
}
