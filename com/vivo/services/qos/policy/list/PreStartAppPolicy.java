package com.vivo.services.qos.policy.list;

import android.app.AppGlobals;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.Trace;
import android.os.UserHandle;
import android.text.TextUtils;
import com.android.server.ThreadPriorityBooster;
import com.android.server.am.HostingRecord;
import com.android.server.am.VivoAmsImpl;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.appstatistic.IAppStatisticManager;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.policy.PolicyConstants;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.qos.util.RTUtils;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.RmsInjectorImpl;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.sdk.RmsSceneType;
import com.vivo.services.rms.util.JniTool;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class PreStartAppPolicy extends BasePolicy implements ISceneListener {
    private static final String APP_START_SCENE_EXIT_REASON_ACTIVITY_IDLE = "activity idle";
    private static final String APP_START_SCENE_EXIT_REASON_DELAY_IDLE = "delay from idle timeout";
    private static final long DEFAULT_MAX_TIMEOUT = 60;
    private static final int DEFAULT_RT_TIMEOUT = 2000;
    private static final long DEFAULT_TIMEOUT = 20;
    private static final int GAME_RT_TIMEOUT = 10000;
    private static final long THIRTY_MIM = 1800000;
    private static final int TOP_APP_COUNT = 10;
    private static VivoAmsImpl mVivoAmsImpl;
    private static IAppStatisticManager sAppStatisticManager;
    private static volatile HistoryAppRecord sLastRecord;
    private boolean bInterruptScene;
    private final ServiceConnection mConnection;
    private int mCurrentGameSvpTid;
    private int mCurrentRenderFunc;
    private int mCurrentRenderTid;
    private int mCurrentUIBoostPid;
    private final HashMap<String, String> mGameSpeedUpList;
    private long mLastCheckTime;
    private static final boolean AFFINITY_PATH_SUPPORTED = new File(QoSConstants.RT_AFFINITY_PATH).exists();
    private static final String SHRINKER_PROXY_PATH = "/sys/kernel/shrinker_proxy/stat";
    private static final boolean SHRINKER_PROXY_SUPPORTED = new File(SHRINKER_PROXY_PATH).exists();
    private static final List<String> sTopAppList = new ArrayList();
    private static final List<Integer> sSetRtList = new ArrayList();
    private static final AtomicBoolean sNeedReloadTopAppList = new AtomicBoolean(true);
    private static final ArrayList<PreStartAppRecord> sTouchDownAppToPreStart = new ArrayList<>(2);
    private static final HashMap<String, PreStartAppRecord> sPreStartingRecord = new HashMap<>(2);
    private static final HashMap<String, HistoryAppRecord> sHistoryRecord = new HashMap<>();
    private static boolean DEBUG_TOUCH_DOWN_POLICY = false;
    private static boolean sSetShrinkerProxy = false;

    public PreStartAppPolicy(int i, String str, Context context) {
        super(i, str, context);
        this.mConnection = new Connection();
        this.mLastCheckTime = 0L;
        this.mCurrentUIBoostPid = -1;
        this.mCurrentRenderTid = -1;
        this.mCurrentRenderFunc = -1;
        this.mCurrentGameSvpTid = -1;
        this.bInterruptScene = false;
        this.mGameSpeedUpList = new HashMap<String, String>(2) { // from class: com.vivo.services.qos.policy.list.PreStartAppPolicy.1
            {
                put("com.miHoYo.Yuanshen", "UnityMain");
            }
        };
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        connectABE();
        QoSManager.getInstance().registerScene(1, this);
        QoSManager.getInstance().registerScene(25, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        disconnectABE();
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        VSlog.d(this.TAG, "onSceneStateChange " + pkgName + " pid = " + pid + " reason = " + reason + " sceneId = " + sceneId);
        if ("activity idle".equals(reason) || "delay from idle timeout".equals(reason)) {
            int rtTimeout = 2000;
            if (isGameApp(uid, processName)) {
                rtTimeout = 10000;
            }
            resetUIRt(rtTimeout);
            return;
        }
        if (sceneId == 25) {
            this.bInterruptScene = begin;
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) throws NumberFormatException {
        int debugType;
        boolean enable;
        if (args != null && args.length >= 1) {
            try {
                debugType = Integer.parseInt(args[0]);
                enable = Boolean.parseBoolean(args[1]);
                pw.println("set debugType:" + debugType + " enable:" + enable);
            } catch (Exception e) {
            }
            if (debugType == 1) {
                DEBUG_TOUCH_DOWN_POLICY = enable;
                return;
            }
            if (debugType == 2) {
                QoSConfigManager.sAppStartShrinkerProxySupport = enable;
                return;
            }
            pw.println("---------------------params---------------------");
            pw.println("qos p 19 [debugType] [enable]");
            pw.println("eg. commands: qos p 19 1 true");
            pw.println("---------------------debugType---------------------");
            pw.println("1 ------ TouchDownPolicy");
            return;
        }
        pw.println("PreStartAppPolicy Information:");
        pw.println();
        pw.println("preStartAppPolicy support: " + QoSConfigManager.sPreStartAppSupport);
        pw.println("History record size " + sHistoryRecord.size() + "\n");
        synchronized (sHistoryRecord) {
            StringBuilder builderHistory = new StringBuilder(1024);
            int count = 0;
            for (HistoryAppRecord value : sHistoryRecord.values()) {
                count++;
                builderHistory.append(count + VivoWmsFoldUiUtil.COLON_SEPARATOR).append(value.toString()).append("\n");
            }
            pw.println("History record info :\n" + ((Object) builderHistory));
        }
        pw.println("sPreStartingRecord record size " + sPreStartingRecord.size());
        if (!sPreStartingRecord.isEmpty()) {
            StringBuilder preloading = new StringBuilder(1024);
            synchronized (sPreStartingRecord) {
                int count2 = 0;
                for (PreStartAppRecord value2 : sPreStartingRecord.values()) {
                    count2++;
                    preloading.append(count2 + VivoWmsFoldUiUtil.COLON_SEPARATOR).append(value2.toString()).append("\n");
                }
            }
            pw.println("sPreStartingRecord info \n" + ((Object) preloading));
        }
        pw.println("sTouchDownAppToPreStart record size " + sTouchDownAppToPreStart.size());
        if (!sTouchDownAppToPreStart.isEmpty()) {
            synchronized (sTouchDownAppToPreStart) {
                StringBuilder appToPreload = new StringBuilder(1024);
                int count3 = 0;
                Iterator<PreStartAppRecord> it = sTouchDownAppToPreStart.iterator();
                while (it.hasNext()) {
                    PreStartAppRecord value3 = it.next();
                    count3++;
                    appToPreload.append(count3 + VivoWmsFoldUiUtil.COLON_SEPARATOR).append(value3.toString()).append("\n");
                }
                pw.println("sTouchDownAppToPreStart info \n" + ((Object) appToPreload));
            }
        }
        pw.println("----------top App list----------------");
        int count4 = 0;
        for (String pkgName : sTopAppList) {
            count4++;
            pw.println(count4 + VivoWmsFoldUiUtil.COLON_SEPARATOR + pkgName);
        }
    }

    public void notifyScreenState(int newState) {
        if (newState != 2) {
            if (!sTopAppList.isEmpty()) {
                long nowTime = SystemClock.elapsedRealtime();
                if (nowTime - this.mLastCheckTime < THIRTY_MIM) {
                    return;
                } else {
                    this.mLastCheckTime = nowTime;
                }
            }
            sNeedReloadTopAppList.set(true);
            this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.PreStartAppPolicy$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.reloadTopAppList();
                }
            }, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        }
    }

    public void notifyScoll() {
        if (this.mScheduler.hasMessages(1)) {
            VSlog.d(this.TAG, "notifyScoll: mistouch remove preload message!");
            this.mScheduler.removeMessages(1);
            synchronized (sTouchDownAppToPreStart) {
                sTouchDownAppToPreStart.clear();
            }
        }
    }

    public void notifyPreStartApp(int userId, String packageName, int fromOwner) {
        try {
            if (this.bInterruptScene) {
                VSlog.d(this.TAG, "InterruptScene not notifyPreStartApp,processName " + packageName);
                return;
            }
            if (!TextUtils.isEmpty(packageName) && userId >= 0) {
                if (QoSConfigManager.getInstance().isPreloadAppBackList(packageName)) {
                    VSlog.d(this.TAG, "notifyPreStartApp: " + packageName + " is in Black list, return!");
                    return;
                }
                ApplicationInfo appInfo = AppGlobals.getPackageManager().getApplicationInfo(packageName, RmsSceneType.TYPE_RMS_FLING, userId);
                if (appInfo == null) {
                    VSlog.d(this.TAG, "notifyPreStartApp: get application info failed return!");
                    return;
                }
                ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(appInfo.uid, appInfo.processName);
                if (processInfo != null && processInfo.mParent != null) {
                    if (fromOwner == 1) {
                        HostingRecord hostingRecord = processInfo.mParent.getHostingRecord();
                        if (hostingRecord != null) {
                            String startReason = hostingRecord.getType();
                            if (PolicyConstants.PRE_START_DOWN.equals(startReason)) {
                                Trace.traceBegin(64L, "continue to go:" + packageName);
                                if (this.mScheduler.hasMessages(3)) {
                                    this.mScheduler.removeMessages(3);
                                    VSlog.d(this.TAG, "remove down cancel rt " + processInfo.mPkgName);
                                    Trace.traceEnd(64L);
                                    return;
                                }
                                Trace.traceEnd(64L);
                            }
                        }
                        VSlog.d(this.TAG, "notifyPreStartApp: set rt for rms, timeout = " + (processInfo.hasShownUi() ? 500 : 2000) + " isMarkUIThread =" + processInfo.isMarkUIThread + " processInfo.mPkgName " + processInfo.mPkgName);
                        if (!processInfo.isMarkUIThread && RTUtils.SUPPORT_ONLY_OLD_RT) {
                            markUIThread(processInfo);
                        }
                        setAffinityAndRt(processInfo.mPid, processInfo.mUid, processInfo.mPkgName);
                        return;
                    }
                    return;
                }
                synchronized (sPreStartingRecord) {
                    PreStartAppRecord appRecord = sPreStartingRecord.get(generateKey(appInfo.processName, appInfo.uid));
                    VSlog.d(this.TAG, "processInfo is null " + appRecord);
                    if (appRecord != null) {
                        sPreStartingRecord.remove(generateKey(appInfo.processName, appInfo.uid));
                        if (fromOwner == 1 && appRecord.fromOwner == 0 && this.mScheduler.hasMessages(3)) {
                            this.mScheduler.removeMessages(3);
                            VSlog.d(this.TAG, "processInfo is null, remove down cancel rt " + appRecord.pkgName);
                            return;
                        }
                        return;
                    }
                    PreStartAppRecord tempRecord = PreStartAppRecord.obtain(appInfo.packageName, appInfo.processName, appInfo.uid, fromOwner, appInfo);
                    VSlog.d(this.TAG, "notifyPreStartApp: tempRecord=" + tempRecord + " sTouchDownAppToPreStart=" + sTouchDownAppToPreStart + " fromOwner=" + fromOwner);
                    if (fromOwner == 0) {
                        synchronized (sTouchDownAppToPreStart) {
                            sTouchDownAppToPreStart.add(tempRecord);
                        }
                        long timeout = getPreloadAppDelayedTime(appInfo.processName, appInfo.uid, fromOwner);
                        VSlog.d(this.TAG, "notifyPreStartApp: timeout=" + timeout);
                        this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(1, tempRecord), timeout);
                        return;
                    }
                    if (this.mScheduler.hasMessages(1)) {
                        this.mScheduler.removeMessages(1);
                    }
                    handleStartProcess(tempRecord);
                    return;
                }
            }
            VSlog.d(this.TAG, "notifyPreStartApp: return for " + packageName + " " + userId);
        } catch (Exception e) {
        }
    }

    public void notifyStartProcessOriginalTime(int uid, String processName) {
        PreStartAppRecord appRecord;
        synchronized (sPreStartingRecord) {
            appRecord = sPreStartingRecord.get(generateKey(processName, uid));
            if (appRecord != null) {
                this.mScheduler.removeMessages(2, appRecord);
            }
        }
        VSlog.d(this.TAG, "notifyStartProcessOriginalTime: uid " + uid + " " + processName + " appRecord=" + appRecord);
        if (appRecord != null) {
            synchronized (sHistoryRecord) {
                String key = generateKey(processName, uid, appRecord.fromOwner);
                HistoryAppRecord historyAppRecord = sHistoryRecord.get(key);
                if (historyAppRecord != null) {
                    historyAppRecord.currentOptimizeTime = (SystemClock.uptimeMillis() - appRecord.beginTime) - historyAppRecord.delayTime;
                } else {
                    historyAppRecord = new HistoryAppRecord(appRecord.pkgName, processName, uid, appRecord.fromOwner);
                    sHistoryRecord.put(key, historyAppRecord);
                    if (appRecord.fromOwner == 0) {
                        historyAppRecord.currentOptimizeTime = (SystemClock.uptimeMillis() - appRecord.beginTime) - DEFAULT_TIMEOUT;
                    } else {
                        historyAppRecord.currentOptimizeTime = SystemClock.uptimeMillis() - appRecord.beginTime;
                    }
                }
                historyAppRecord.optimizeTime += historyAppRecord.currentOptimizeTime;
                historyAppRecord.hitCount++;
                historyAppRecord.delayTime = (historyAppRecord.missCount / (historyAppRecord.hitCount + historyAppRecord.missCount)) * DEFAULT_MAX_TIMEOUT;
                sLastRecord = historyAppRecord;
                VSlog.d(this.TAG, "notifyStartProcessOriginalTime: historyAppRecord=" + historyAppRecord);
            }
        }
    }

    public boolean isInTopNList(String packageName) {
        boolean isInTopList = true;
        if (DEBUG_TOUCH_DOWN_POLICY) {
            return true;
        }
        synchronized (sTopAppList) {
            if (TextUtils.isEmpty(packageName) || !sTopAppList.contains(packageName)) {
                isInTopList = false;
            }
            VSlog.d("PreStartAppPolicy", "isInTopNList: " + packageName + " sTopAppList=" + sTopAppList + " isInTopList=" + isInTopList);
        }
        return isInTopList;
    }

    public void notifyStartHomeActivity() {
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(this.mCurrentUIBoostPid);
        VSlog.d(this.TAG, "notifyStartHome processInfo: " + processInfo + " mCurrentUIBoostPid = " + this.mCurrentUIBoostPid);
        if (processInfo != null) {
            int timeout = 2000;
            if (isGameApp(processInfo.mUid, processInfo.mProcName)) {
                timeout = 10000;
            }
            resetUIRt(timeout);
        }
        restoreGameSvp();
    }

    public void notifyActivityResume(int pid, String pkgName) {
        String threadName = this.mGameSpeedUpList.get(pkgName);
        if (!TextUtils.isEmpty(threadName)) {
            try {
                ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
                if (processInfo != null && !processInfo.hasShownUi()) {
                    int tid = ProcessUtils.getTidForComm(pid, threadName);
                    VSlog.d(this.TAG, "setGameSvp, tid = " + tid + ", mCurrentGameSvpTid = " + this.mCurrentGameSvpTid + ", pkgName = " + pkgName);
                    if (tid > 0) {
                        if (tid != this.mCurrentGameSvpTid) {
                            if (this.mCurrentGameSvpTid > 0) {
                                restoreGameSvp();
                            }
                            Trace.traceBegin(64L, "setGameSvp, tid = " + tid + ", pkgName = " + pkgName);
                            ThreadPriorityBooster.setSvpThread(tid, 2, true);
                            this.mCurrentGameSvpTid = tid;
                        } else {
                            Trace.traceEnd(64L);
                            return;
                        }
                    }
                }
            } catch (Exception e) {
            } catch (Throwable th) {
                Trace.traceEnd(64L);
                throw th;
            }
            Trace.traceEnd(64L);
        }
    }

    private void restoreGameSvp() {
        if (this.mCurrentGameSvpTid > 0) {
            VSlog.d(this.TAG, "restoreGameSvp, tid = " + this.mCurrentGameSvpTid);
            Trace.traceBegin(64L, "restoreGameSvp, tid = " + this.mCurrentGameSvpTid);
            ThreadPriorityBooster.setSvpThread(this.mCurrentGameSvpTid, 2, false);
            this.mCurrentGameSvpTid = -1;
            Trace.traceEnd(64L);
        }
    }

    public void setRenderThreadSVP(int tid, int svpFunc, boolean set) {
        VSlog.d(this.TAG, "setSvp, tid = " + tid + " svpFunc = " + svpFunc);
        if (this.mCurrentRenderTid != -1) {
            restoreRenderThreadSVP();
        }
        ThreadPriorityBooster.setSvpThread(tid, svpFunc, set);
        this.mCurrentRenderTid = tid;
        this.mCurrentRenderFunc = svpFunc;
    }

    public void restoreRenderThreadSVP() {
        VSlog.d(this.TAG, "restoreRenderThreadSVP, tid = " + this.mCurrentRenderTid + " svpFunc = " + this.mCurrentRenderFunc);
        ThreadPriorityBooster.setSvpThread(this.mCurrentRenderTid, this.mCurrentRenderFunc, false);
        this.mCurrentRenderTid = -1;
        this.mCurrentRenderFunc = -1;
    }

    public void systemReady(VivoAmsImpl impl) {
        mVivoAmsImpl = impl;
    }

    public String[] getLastHistoryAppRecord(int userId, String pkgName) {
        if (sLastRecord != null && sLastRecord.userId == userId && TextUtils.equals(sLastRecord.pkgName, pkgName)) {
            int missCount = sLastRecord.missCount - sLastRecord.lastReportMissCount;
            sLastRecord.lastReportMissCount = sLastRecord.missCount;
            long delayTime = sLastRecord.currentDelayTime;
            sLastRecord.currentDelayTime = sLastRecord.delayTime;
            return new String[]{String.valueOf(missCount), String.valueOf(delayTime), String.valueOf(sLastRecord.currentOptimizeTime), String.valueOf(sLastRecord.fromOwner)};
        }
        return new String[0];
    }

    public void notifyProcessStarted(final int pid, int uid, String processName) {
        PreStartAppRecord appRecord;
        synchronized (sPreStartingRecord) {
            appRecord = sPreStartingRecord.get(generateKey(processName, uid));
        }
        if (appRecord != null) {
            if (appRecord.fromOwner == 0) {
                this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(3, appRecord), 200L);
            } else {
                this.mScheduler.removeMessages(3, appRecord);
            }
        } else if ("com.android.permissioncontroller".equals(processName)) {
            VSlog.d(this.TAG, "notifyProcessStarted: permissioncontroller not need rt");
            return;
        }
        VSlog.d(this.TAG, "notifyProcessStarted: Affinity&RT processName = " + processName + " uid = " + uid + " pid = " + pid);
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.PreStartAppPolicy$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                SystemProperties.set(ISystemPropKey.QOS_APP_START_PID, Integer.toString(pid));
            }
        });
        setAffinityAndRt(pid, uid, processName);
    }

    private void setAffinityAndRt(int pid, int uid, String processName) {
        if (QoSConfigManager.sUIBoostToPrimeEnable) {
            if (this.bInterruptScene) {
                VSlog.d(this.TAG, "InterruptScene not setAffinityAndRt,processName " + processName);
                return;
            }
            VSlog.d(this.TAG, "setAffinityAndRt pid:" + pid);
            int timeOut = 2000;
            if (isGameApp(uid, processName)) {
                timeOut = 10000;
            }
            if (this.mCurrentUIBoostPid > -1) {
                RTUtils.setThreadRT(false, 6, 1, timeOut, this.mCurrentUIBoostPid, this.mCurrentUIBoostPid);
            }
            if (RTUtils.setThreadRT(true, 6, 1, timeOut, pid, pid)) {
                this.mCurrentUIBoostPid = pid;
            }
            int launcher = AppManager.getInstance().getHomeProcessPid();
            int systemUiPid = SceneStateManager.getSystemUiPid();
            int upSlidePid = getUpSlidePid();
            int surfaceFlingerPid = getSurFaceFlingerPid();
            if (AFFINITY_PATH_SUPPORTED) {
                String value = String.format(Locale.US, "1 7f 4 %d %d %d %d", Integer.valueOf(systemUiPid), Integer.valueOf(launcher), Integer.valueOf(surfaceFlingerPid), Integer.valueOf(upSlidePid));
                JniTool.writeFile(QoSConstants.RT_AFFINITY_PATH, value);
            }
            if (this.mScheduler.hasMessages(4)) {
                this.mScheduler.removeMessages(4);
            }
            this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(4, Integer.valueOf(timeOut)), timeOut + 1000);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetUIRt(int timeout) {
        if (QoSConfigManager.sUIBoostToPrimeEnable) {
            if (this.mScheduler.hasMessages(4)) {
                this.mScheduler.removeMessages(4);
            }
            VSlog.d(this.TAG, "resetUIRt  mCurrentUIBoostPid = " + this.mCurrentUIBoostPid);
            if (this.mCurrentUIBoostPid != -1) {
                RTUtils.setThreadRT(false, 6, 1, timeout, this.mCurrentUIBoostPid, this.mCurrentUIBoostPid);
                restoreRenderThreadSVP();
                this.mCurrentUIBoostPid = -1;
                try {
                    SystemProperties.set(ISystemPropKey.QOS_APP_START_PID, Integer.toString(-1));
                } catch (Exception e) {
                    VSlog.e(this.TAG, "SystemProperties  error = " + e);
                }
            }
            setShrinkerProxy(false);
            if (AFFINITY_PATH_SUPPORTED) {
                JniTool.writeFile(QoSConstants.RT_AFFINITY_PATH, "0 7f 4 -1 -1 -1 -1");
            }
        }
    }

    private void markUIThread(ProcessInfo processInfo) {
        Trace.traceBegin(64L, "markMainUIThread:" + processInfo.mPkgName);
        VSlog.d(this.TAG, "markMainUIThread markUi = " + processInfo.mUid);
        processInfo.isMarkUIThread = true;
        String value = "3000 " + processInfo.mUid + " " + processInfo.mPid;
        JniTool.writeFile("/sys/rsc/launch", value);
        Trace.traceEnd(64L);
    }

    private int getSurFaceFlingerPid() {
        if (QoSUtils.SUPPORT_QOS) {
            QoSConfigManager.QoSProcess qoSProcess = QoSConfigManager.getInstance().getQoSProcess("surfaceflinger");
            if (qoSProcess == null) {
                return -1;
            }
            int surfaceFlingerPid = QoSConfigManager.getInstance().getPidForQoSProcess(qoSProcess);
            return surfaceFlingerPid;
        }
        int surfaceFlingerPid2 = ProcessUtils.getPidForQoSProcess(QoSConfigConstants.CMDLINE_SURFACE_FLINGER, null, true);
        return surfaceFlingerPid2;
    }

    private int getUpSlidePid() {
        List<ProcessInfo> processInfos = AppManager.getInstance().getProcessInfoListForProcName("com.vivo.upslide");
        if (processInfos == null || processInfos.isEmpty()) {
            return -1;
        }
        int upSlidePid = ((ProcessInfo) processInfos.getFirst()).mPid;
        return upSlidePid;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reloadTopAppList() {
        if (sNeedReloadTopAppList.get() && sAppStatisticManager != null) {
            sNeedReloadTopAppList.set(false);
            try {
                List<String> topApp = sAppStatisticManager.getLaunchablePredictList(10);
                synchronized (sTopAppList) {
                    if (topApp != null) {
                        sTopAppList.clear();
                        sTopAppList.addAll(topApp);
                    }
                }
            } catch (Exception e) {
            }
        }
    }

    private boolean isAppExist(String processName, int uid) {
        if (AppManager.getInstance().getProcessInfo(uid, processName) != null) {
            VSlog.d(this.TAG, "isAppExist: application process exist return!");
            return true;
        }
        return false;
    }

    private long getPreloadAppDelayedTime(String processName, int uid, int fromOwner) {
        HistoryAppRecord record;
        long timeOut = DEFAULT_TIMEOUT;
        synchronized (sHistoryRecord) {
            record = sHistoryRecord.get(generateKey(processName, uid, fromOwner));
        }
        if (record != null) {
            timeOut = record.delayTime;
        }
        VSlog.d(this.TAG, "getPreloadAppDelayedTime: timeOut=" + timeOut);
        return timeOut;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String generateKey(String procName, int uid) {
        return String.format(Locale.US, "%d_%s", Integer.valueOf(uid), procName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String generateKey(String procName, int uid, int fromOwner) {
        return String.format(Locale.US, "%d_%s_%d", Integer.valueOf(uid), procName, Integer.valueOf(fromOwner));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleStartProcess(PreStartAppRecord record) throws Throwable {
        try {
            if (!isAppExist(record.procName, record.uid) && mVivoAmsImpl != null) {
                VSlog.d(this.TAG, "handleStartProcess: start Process " + record);
                String reason = record.fromOwner == 0 ? PolicyConstants.PRE_START_DOWN : PolicyConstants.PRE_START_UP;
                boolean startSuccess = mVivoAmsImpl.startProcessByQoS(record.uid, record.pkgName, record.procName, reason, record.appInfo, true);
                if (startSuccess) {
                    synchronized (sPreStartingRecord) {
                        sPreStartingRecord.put(generateKey(record.procName, record.uid), record);
                        VSlog.d(this.TAG, "handleStartProcess: sPreloadingRecord= " + sPreStartingRecord);
                    }
                    this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(2, record), 200L);
                }
                synchronized (sTouchDownAppToPreStart) {
                    sTouchDownAppToPreStart.remove(record);
                    VSlog.d(this.TAG, "handleStartProcess: sTouchDownAppToPreStart= " + sTouchDownAppToPreStart);
                }
                if (!startSuccess) {
                    record.recycle();
                }
            }
        } catch (Exception e) {
        }
    }

    private void connectABE() {
        synchronized (this.mConnection) {
            if (sAppStatisticManager == null) {
                Intent intent = new Intent();
                intent.setAction("com.vivo.appstatistic.AppStatisticService");
                intent.setPackage("com.vivo.abe");
                try {
                    this.mContext.bindServiceAsUser(intent, this.mConnection, 1, UserHandle.CURRENT);
                } catch (Exception e) {
                }
            }
        }
    }

    private void disconnectABE() {
        synchronized (this.mConnection) {
            try {
                if (sAppStatisticManager != null) {
                    sAppStatisticManager = null;
                    this.mContext.unbindService(this.mConnection);
                }
            } catch (Exception e) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isGameApp(int uid, String processName) {
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(uid, processName);
        if (processInfo != null && processInfo.mRecord != null) {
            return processInfo.mRecord.isGameApp;
        }
        return false;
    }

    public void handleBindApplicationEnd(int uid, int pid, String packageName) {
        VSlog.d(this.TAG, "handleBindApplicationEnd, mCurrentUIBoostPid = " + this.mCurrentUIBoostPid + " pid = " + pid);
        if (this.mCurrentUIBoostPid == pid) {
            setShrinkerProxy(true);
        }
    }

    public void handleFirstFrameEnd(int uid, int pid, String packageName) {
        if (sSetShrinkerProxy) {
            setShrinkerProxy(false);
        }
    }

    private void setShrinkerProxy(boolean set) {
        if (SHRINKER_PROXY_SUPPORTED && QoSConfigManager.sAppStartShrinkerProxySupport) {
            VSlog.d(this.TAG, "setShrinkerProxy, set = " + set + " sSetShrinkerProxy = " + sSetShrinkerProxy);
            if (set) {
                if (!sSetShrinkerProxy) {
                    sSetShrinkerProxy = true;
                    JniTool.writeFile(SHRINKER_PROXY_PATH, "2");
                    return;
                }
                return;
            }
            if (sSetShrinkerProxy) {
                sSetShrinkerProxy = false;
                JniTool.writeFile(SHRINKER_PROXY_PATH, "1");
            }
        }
    }

    public static void handleSupportChange() {
        if (sSetShrinkerProxy) {
            sSetShrinkerProxy = false;
            JniTool.writeFile(SHRINKER_PROXY_PATH, "1");
        }
    }

    private static class PreStartAppRecord {
        private static final int MAX_POOL_SIZE = 2;
        private static PreStartAppRecord sPool;
        private static int sPoolSize = 0;
        public ApplicationInfo appInfo;
        public long beginTime = SystemClock.uptimeMillis();
        public int fromOwner;
        private PreStartAppRecord next;
        public String pkgName;
        public String procName;
        public int uid;

        public PreStartAppRecord(String pkgName, String procName, int uid, int fromOwner, ApplicationInfo appInfo) {
            this.pkgName = pkgName;
            this.procName = procName;
            this.uid = uid;
            this.fromOwner = fromOwner;
            this.appInfo = appInfo;
        }

        public static PreStartAppRecord obtain(String pkgName, String procName, int uid, int fromOwner, ApplicationInfo appInfo) {
            if (sPool != null) {
                PreStartAppRecord r = sPool;
                sPool = r.next;
                r.next = null;
                sPoolSize--;
                r.pkgName = pkgName;
                r.procName = procName;
                r.uid = uid;
                r.fromOwner = fromOwner;
                r.beginTime = SystemClock.uptimeMillis();
                r.appInfo = appInfo;
                return r;
            }
            return new PreStartAppRecord(pkgName, procName, uid, fromOwner, appInfo);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void recycle() {
            if (sPoolSize < 2) {
                this.next = sPool;
                sPool = this;
                sPoolSize++;
            }
        }

        public String toString() {
            return "[" + this.pkgName + ", " + this.procName + ", " + this.uid + ", " + this.fromOwner + "]";
        }
    }

    private static class HistoryAppRecord {
        public long currentDelayTime = PreStartAppPolicy.DEFAULT_TIMEOUT;
        public long currentOptimizeTime;
        public long delayTime;
        public int fromOwner;
        public int hitCount;
        public int lastReportMissCount;
        public int missCount;
        public long optimizeTime;
        public String pkgName;
        public String procName;
        public int userId;

        public HistoryAppRecord(String pkgName, String procName, int uid, int fromOwner) {
            this.pkgName = pkgName;
            this.procName = procName;
            this.userId = UserHandle.getUserId(uid);
            this.fromOwner = fromOwner;
        }

        public String toString() {
            return "[" + this.pkgName + ", procName " + this.procName + ", userId " + this.userId + ", fromOwner " + this.fromOwner + ", hitCount " + this.hitCount + ", missCount " + this.missCount + ", optimizeTime " + this.optimizeTime + " delayTime " + this.delayTime + "]";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class Connection implements ServiceConnection {
        private Connection() {
        }

        @Override // android.content.ServiceConnection
        public void onServiceConnected(ComponentName name, IBinder service) {
            if (service != null) {
                synchronized (PreStartAppPolicy.this.mConnection) {
                    if (PreStartAppPolicy.sAppStatisticManager == null) {
                        PreStartAppPolicy.sAppStatisticManager = IAppStatisticManager.Stub.asInterface(service);
                        VSlog.d(PreStartAppPolicy.this.TAG, "bind appstatistic manager success");
                    }
                }
                Handler handler = PreStartAppPolicy.this.mScheduler;
                final PreStartAppPolicy preStartAppPolicy = PreStartAppPolicy.this;
                handler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.PreStartAppPolicy$Connection$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        preStartAppPolicy.reloadTopAppList();
                    }
                }, 10000L);
            }
        }

        @Override // android.content.ServiceConnection
        public void onServiceDisconnected(ComponentName name) {
            synchronized (PreStartAppPolicy.this.mConnection) {
                PreStartAppPolicy.sAppStatisticManager = null;
                VSlog.d(PreStartAppPolicy.this.TAG, "AppStatisticService disconnected");
            }
        }
    }

    private class H extends Handler {
        private static final int MSG_COMPUTE_MISS_COUNT = 2;
        private static final int MSG_PRE_START_APP = 1;
        private static final int MSG_STATE_ID_TOUCH_DOWN_CANCEL_RT = 3;
        private static final int MSG_TIMEOUT_RT = 4;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws Throwable {
            PreStartAppRecord preStartingApp;
            if (msg.what == 1) {
                PreStartAppPolicy.this.handleStartProcess((PreStartAppRecord) msg.obj);
                return;
            }
            if (msg.what == 2) {
                PreStartAppRecord record = (PreStartAppRecord) msg.obj;
                if (record == null) {
                    return;
                }
                synchronized (PreStartAppPolicy.sPreStartingRecord) {
                    String key = PreStartAppPolicy.generateKey(record.procName, record.uid);
                    preStartingApp = (PreStartAppRecord) PreStartAppPolicy.sPreStartingRecord.get(key);
                    if (preStartingApp != null) {
                        VSlog.d(PreStartAppPolicy.this.TAG, "handleMessage remove key=" + key + "of sPreStartingRecord=" + PreStartAppPolicy.sPreStartingRecord);
                        PreStartAppPolicy.sPreStartingRecord.remove(key);
                        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(record.uid, record.procName);
                        if (processInfo != null) {
                            RmsInjectorImpl.getInstance().setRmsPreload(record.pkgName, record.uid, true, true);
                        }
                    }
                }
                if (preStartingApp != null) {
                    synchronized (PreStartAppPolicy.sHistoryRecord) {
                        String key2 = PreStartAppPolicy.this.generateKey(record.procName, record.uid, preStartingApp.fromOwner);
                        HistoryAppRecord historyRecord = (HistoryAppRecord) PreStartAppPolicy.sHistoryRecord.get(key2);
                        if (historyRecord == null) {
                            historyRecord = new HistoryAppRecord(record.pkgName, record.procName, record.uid, record.fromOwner);
                            PreStartAppPolicy.sHistoryRecord.put(key2, historyRecord);
                        }
                        historyRecord.missCount++;
                        historyRecord.delayTime = (historyRecord.missCount / (historyRecord.hitCount + historyRecord.missCount)) * PreStartAppPolicy.DEFAULT_MAX_TIMEOUT;
                        VSlog.d(PreStartAppPolicy.this.TAG, "handleMessage put key=" + key2 + " historyRecord=" + historyRecord);
                    }
                    return;
                }
                return;
            }
            if (msg.what == 3) {
                PreStartAppRecord record2 = (PreStartAppRecord) msg.obj;
                VSlog.d(PreStartAppPolicy.this.TAG, "resetUIRt: down time out = " + record2.pkgName + " " + record2.uid);
                if (!PreStartAppPolicy.this.isGameApp(record2.uid, record2.procName)) {
                    PreStartAppPolicy.this.resetUIRt(2000);
                    return;
                }
                return;
            }
            if (msg.what == 4) {
                int timeout = ((Integer) msg.obj).intValue();
                VSlog.d(PreStartAppPolicy.this.TAG, "resetUIRt: time out = " + timeout);
                PreStartAppPolicy.this.resetUIRt(timeout);
            }
        }
    }
}
