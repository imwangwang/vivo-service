package com.android.server.net.watchlist.vivonetevolve.netaccelerator;

import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.IActivityManager;
import android.app.IProcessObserver;
import android.content.Context;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsg;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgDispatcher;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgFactory;
import com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNetAcceleratorServer extends Handler implements VivoNetEvolveConstants, VivoNetEvolveMsgHandler {
    private static final int EVENT_HANDLE_CONCERN_VNE_MSG = 1;
    private static final int EVENT_REMOVE_PID = 3;
    private static final int EVENT_SEND_ACCELERATOR_TO_KERNEL = 0;
    private static final int EVENT_SEND_PID = 2;
    private static final String TAG = "VNE-VNACS";
    private IActivityManager mActivityManager;
    private Set<Integer> mConcernMsgs;
    private VivoNetEvolveConstants.AnalyserConfigListener mConfListener;
    private Context mContext;
    private boolean mKernelSupport;
    private NetAcceleratorConfig mNetAcceleratorConfig;
    private ProcessObserver mProcessObserver;
    private boolean mSpeedTestProcessRunning;
    private VivoNetEvolve mVivoNetEvolve;
    private VivoNetEvolveMsgDispatcher mVneMsgDispatcher;

    public VivoNetAcceleratorServer(Context context, Looper looper, VivoNetEvolve vivoNetEvolve, VivoNetEvolveMsgDispatcher vneMsgDispather) {
        super(looper);
        this.mProcessObserver = null;
        this.mConcernMsgs = (Set) Stream.of(0).collect(Collectors.toSet());
        this.mKernelSupport = false;
        this.mSpeedTestProcessRunning = false;
        this.mConfListener = new VivoNetEvolveConstants.AnalyserConfigListener() { // from class: com.android.server.net.watchlist.vivonetevolve.netaccelerator.VivoNetAcceleratorServer.1
            @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.AnalyserConfigListener
            public void onNetAcceleratorConfigChanged(NetAcceleratorConfig newNetAcceleratorConfig) {
                VivoNetAcceleratorServer.this.mNetAcceleratorConfig = newNetAcceleratorConfig;
                VivoNetAcceleratorServer.this.sendUniqueMessage(VivoNetAcceleratorServer.this.obtainMessage(0), 0L);
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mVneMsgDispatcher = vneMsgDispather;
        this.mVneMsgDispatcher.registerConcernMsg(this.mConcernMsgs, this);
        this.mActivityManager = ActivityManagerNative.getDefault();
        this.mProcessObserver = new ProcessObserver(this.mContext);
        try {
            this.mActivityManager.registerProcessObserver(this.mProcessObserver);
        } catch (Exception e) {
        }
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        switch (msg.what) {
            case 0:
                sendAcceleratorToKernel();
                break;
            case 1:
                onHandleVivoNetEvolveMsg((VivoNetEvolveMsg) msg.obj);
                break;
            case 2:
                int pid = ((Integer) msg.obj).intValue();
                setAffinityFunction(pid);
                break;
            case 3:
                int pid2 = ((Integer) msg.obj).intValue();
                setMinorFunction(pid2);
                break;
        }
    }

    public void setAffinityFunction(int pid) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        int numCores = getNumCores();
        if (8 == numCores) {
            execRunShellWithResult("QhSjyg2RSh8LGA5jpT0asZ/P1DVmEdPONAn3s/qB3KKLujY0CxMIHa6/ahpou1WyAgw37YL/hfijQB+79ml5Qd3gBP00yBgMCSS6K7FIHwaQqltxj6MEceWX3m/qKHcleAjHNlVy6Zw+sfeDVXpst6eNC/BudXE09LIO1K3IZgl8jFvkg1K6YzP40QXdlzINYTdu96qQHMlhDpXLLFwR2ZdtQEc2PvHraygBzu4sNQgSxCEtTHd0omTnvjiQT0GEAaSkxwcQtx8bNoCx2TYKbH7yZ42EaMuENb+ppasxsP2g30NpKFvc8rELMLkk3vI5B3Zg6gpvL0+FyeGK7OvEFw==?" + pid);
        }
    }

    public void setMinorFunction(int pid) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        int numCores = getNumCores();
        if (8 == numCores) {
            execRunShellWithResult("iuhv4IkTimzQGfaiIchH3Ai3YtaWJyqdryByEgmuP/gY8B9f1GmUERpMxWXvdVVfsy0EKSGV4ZOcIyJ4JTCRZeG1JBYiqJIM+5DlQK6dEwWJUs1bkmUfif+19jQpZNaT3rag0Um9eh+bfQzM8DDfTyeREXS3JpV5Fj2gluxDsZ9Yi8fycNWju4+zoLrEuIkBb+jpvPvyIRIz5EgG+RENcSHymur0HsJSQWBK27ejt8VCwvv6D5uG/zCWMOxnjWv/dGTyTt19xAw/huT6vDwmkU9a5OhB2pMcs/6WNPda0GJZM6gzFM6aOoheRGVsq6ygK+NqUXdmnbnXtmu6oLOT1w==?" + pid);
        }
    }

    public int getNumCores() {
        int numCores = Runtime.getRuntime().availableProcessors();
        return numCores;
    }

    public static String execRunShellWithResult(String cmd) throws IllegalAccessException, NoSuchMethodException, ClassNotFoundException, SecurityException, IllegalArgumentException, InvocationTargetException {
        try {
            Class<?> ServiceManager = Class.forName("android.os.ServiceManager");
            Method getService = ServiceManager.getMethod("getService", String.class);
            Object service = getService.invoke(ServiceManager, "vivo_daemon.service");
            Class<?> VivoDmServiceProxy = Class.forName("com.vivo.services.daemon.VivoDmServiceProxy");
            Method asInterface = VivoDmServiceProxy.getMethod("asInterface", IBinder.class);
            Object dmService = asInterface.invoke(VivoDmServiceProxy, service);
            Method runShell = VivoDmServiceProxy.getMethod("runShellWithResult", String.class);
            String result = (String) runShell.invoke(dmService, cmd);
            return result;
        } catch (Exception e) {
            logd("Get vivo_daemon.service failed");
            return "";
        }
    }

    @Override // com.android.server.net.watchlist.vivonetevolve.netlink.VivoNetEvolveMsgHandler
    public void handleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        if (this.mConcernMsgs.contains(Integer.valueOf(msg.getMsgId()))) {
            sendMessage(obtainMessage(1, msg));
        } else {
            logd("received unconcerned vne msg = " + msg.getMsgId());
        }
    }

    private void onHandleVivoNetEvolveMsg(VivoNetEvolveMsg msg) {
        switch (msg.getMsgId()) {
            case 0:
                this.mKernelSupport = true;
                this.mVivoNetEvolve.registerAnalyserConfigListener(this.mConfListener);
                sendUniqueMessage(obtainMessage(0), 0L);
                break;
        }
    }

    private void sendAcceleratorToKernel() {
        if (!this.mKernelSupport) {
            return;
        }
        NetAcceleratorMsg netAcceleratorMsg = (NetAcceleratorMsg) VivoNetEvolveMsgFactory.buildEmptyMsg(7);
        if (this.mNetAcceleratorConfig == null || !this.mNetAcceleratorConfig.mFeatureEnabled || this.mNetAcceleratorConfig.mAcceleratorUids == null || this.mNetAcceleratorConfig.mAcceleratorUids.isEmpty()) {
            netAcceleratorMsg.setAcceleratorEnabled(false);
        } else {
            netAcceleratorMsg.setAcceleratorEnabled(true);
            netAcceleratorMsg.setAcceleratorUids(this.mNetAcceleratorConfig.mAcceleratorUids);
        }
        logd("sendProcFilterToKernel = " + netAcceleratorMsg);
        this.mVneMsgDispatcher.dispatchVneMsg(netAcceleratorMsg);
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

    private static void logd(String s) {
        VSlog.d(TAG, s);
    }

    class ProcessObserver extends IProcessObserver.Stub {
        private static final String TAG = "VNE-VNACS";
        private Context mContext;

        public ProcessObserver(Context context) {
            this.mContext = context;
        }

        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities) {
            if (VivoNetAcceleratorServer.this.mNetAcceleratorConfig == null || !VivoNetAcceleratorServer.this.mNetAcceleratorConfig.mFeatureEnabled || VivoNetAcceleratorServer.this.mNetAcceleratorConfig.mAcceleratorUids == null || VivoNetAcceleratorServer.this.mNetAcceleratorConfig.mAcceleratorUids.isEmpty() || !VivoNetAcceleratorServer.this.mNetAcceleratorConfig.mAcceleratorUids.contains(Integer.valueOf(uid))) {
                return;
            }
            String processName = getProcessName(pid);
            if (VivoNetAcceleratorServer.this.mNetAcceleratorConfig.mAcceleratorPacks == null || VivoNetAcceleratorServer.this.mNetAcceleratorConfig.mAcceleratorPacks.isEmpty() || !VivoNetAcceleratorServer.this.mNetAcceleratorConfig.mAcceleratorPacks.contains(processName)) {
                return;
            }
            if (foregroundActivities) {
                Message message = VivoNetAcceleratorServer.this.obtainMessage(2);
                message.obj = Integer.valueOf(pid);
                VivoNetAcceleratorServer.this.sendUniqueMessage(message, 0L);
            } else if (!foregroundActivities) {
                Message message2 = VivoNetAcceleratorServer.this.obtainMessage(3);
                message2.obj = Integer.valueOf(pid);
                VivoNetAcceleratorServer.this.sendUniqueMessage(message2, 0L);
            }
        }

        public String getProcessName(int pid) {
            String processName = null;
            ActivityManager activityManager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
            List<ActivityManager.RunningAppProcessInfo> processInfos = activityManager.getRunningAppProcesses();
            for (ActivityManager.RunningAppProcessInfo info : processInfos) {
                if (info.pid == pid) {
                    processName = info.processName;
                }
            }
            return processName;
        }

        public void onProcessDied(int pid, int uid) {
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes) {
        }

        public void onProcessStarted(int pid, int processUid, int packageUid, String packageName, String processName) {
        }

        private static void logd(String s) {
            VSlog.d(TAG, s);
        }
    }
}
