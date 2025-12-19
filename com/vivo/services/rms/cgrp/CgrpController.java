package com.vivo.services.rms.cgrp;

import android.content.pm.ApplicationInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemClock;
import android.os.Trace;
import android.text.TextUtils;
import android.util.SparseArray;
import com.android.server.ServiceThread;
import com.android.server.ThreadPriorityBooster;
import com.android.server.am.HostingRecord;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.PreloadedAppRecordMgr;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.RMAms;
import com.vivo.services.rms.RMServer;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.util.JniTool;
import java.util.Locale;

/* loaded from: classes.dex */
public final class CgrpController {
    private static final int FLAG_LIMIT_32BIT = 32;
    private static final int FLAG_LOW_LIMIT_CPUCTL = 64;
    private static final int FLAG_MOVE_BG_LITTLE_CORE = 2;
    private static final int FLAG_QOS_HIGH = 128;
    private static final int FLAG_SKIP_BG = 4;
    private static final int FLAG_SKIP_FG = 8;
    private static final int FLAG_SKIP_FIFO = 16;
    private static final int FLAG_SYSTEM_APP = 1;
    static final int MY_PID = Process.myPid();
    static final String TAG = "CgrpController";
    private String mCurrentInputMethod;
    private boolean mIsUnisocPlatform = false;
    private SetNativeGroupHandler mSetNativeGroupHandler;
    private SetProcessGroupHandler mSetProcessGroupHandler;

    private static class Instance {
        private static final CgrpController INSTANCE = new CgrpController();

        private Instance() {
        }
    }

    public static CgrpController getInstance() {
        return Instance.INSTANCE;
    }

    public void initialize() {
        CgrpUtils.initialize();
        if (Platform.getCpuCluster() != -1) {
            initUnisoc();
            ServiceThread serviceThread = new ServiceThread("OomAdjuster", Platform.isTwoBigcoreDevice() ? -4 : -10, false);
            serviceThread.start();
            this.mSetProcessGroupHandler = new SetProcessGroupHandler(serviceThread.getLooper());
            JniTool.setThreadGroupByRsc(serviceThread.getThreadId(), 7);
            QoSInjectorImpl.getInstance().setQoS(String.format(Locale.US, "%d %d %d %d", Integer.valueOf(serviceThread.getThreadId()), 32, 1, 0));
            ServiceThread serviceThread2 = new ServiceThread("NativeOom", 10, false);
            serviceThread2.start();
            this.mSetNativeGroupHandler = new SetNativeGroupHandler(serviceThread2.getLooper());
            JniTool.setThreadGroupByRsc(serviceThread2.getThreadId(), 4);
        }
    }

    private void initUnisoc() {
        if (DeviceUtils.isUNISOC()) {
            this.mIsUnisocPlatform = true;
        }
    }

    public void applyCgrpPolicy(ProcessInfo pi) {
        if (pi == null || !pi.isAlive()) {
            return;
        }
        if (!CgrpUtils.isFeatureEnable()) {
            pi.mCgrpGroup = -1;
            pi.mOriginGroup = -1;
            return;
        }
        Message msg = this.mSetProcessGroupHandler.obtainMessage(pi.mPid, pi);
        if (this.mSetProcessGroupHandler.hasMessages(pi.mPid)) {
            return;
        }
        if (pi.mSchedGroup == 3 || ((isVisibleActivity(pi) && !isPauseActivity(pi)) || pi.mSceneGroup == 7)) {
            if (pi.mCgrpGroup != 7) {
                this.mSetProcessGroupHandler.setAsSVP(pi, true);
            }
            this.mSetProcessGroupHandler.sendMessageAtFrontOfQueue(msg);
            return;
        }
        msg.sendToTarget();
    }

    public void applyCgrpPolicy(String reason) {
        Trace.traceBegin(64L, "applyCgrpPolicy_" + reason);
        synchronized (AppManager.getInstance()) {
            SparseArray<ProcessInfo> procs = AppManager.getInstance().getProcsLocked();
            for (int i = 0; i < procs.size(); i++) {
                ProcessInfo pi = procs.valueAt(i);
                if (!CgrpUtils.isFeatureEnable() && "update-cgrp-configs".equals(reason)) {
                    if (pi.mCgrpGroup != -1) {
                        int group = pi.mSchedGroup;
                        if (group == 3 && !pi.isVisible()) {
                            group = 2;
                        }
                        pi.mSchedGroup = group;
                        pi.mCgrpGroup = -1;
                        pi.mOriginGroup = -1;
                        if (!CgrpPolicy.isSame(pi.mCgrpGroup, group)) {
                            if (this.mSetProcessGroupHandler != null) {
                                this.mSetProcessGroupHandler.removeMessages(pi.mPid);
                                this.mSetProcessGroupHandler.obtainMessage(pi.mPid, CgrpPolicy.group2Policy(group), 0).sendToTarget();
                            }
                        }
                    }
                } else {
                    applyCgrpPolicy(pi);
                }
            }
        }
        Trace.traceEnd(64L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int calculateCgrpPolicyLocked(ProcessInfo pi, boolean gameScene) {
        if (MY_PID == pi.mPid) {
            pi.mOriginGroup = pi.mSchedGroup;
            return (gameScene && forceSSBgInGameScene() && !pi.hasFocus()) ? 5 : 6;
        }
        if ("android.os.cts".equals(pi.mPkgName)) {
            pi.mOriginGroup = pi.mSchedGroup;
            return CgrpPolicy.group2Policy(pi.mOriginGroup);
        }
        computeOriginGroupLocked(pi);
        int curCgrpGroup = 1;
        int originGroup = pi.mOriginGroup;
        boolean isTopSleeping = isTopSleepingActivity(pi);
        boolean isFgService = pi.hasFgService();
        boolean isVisible = (pi.isVisible() || isVisibleActivity(pi)) && !isTopSleeping;
        boolean isFocus = pi.hasFocus() && !isTopSleeping;
        if (originGroup == 0) {
            if (gameScene) {
                curCgrpGroup = (isFocus || pi.isMedia() || (isFgService && isVisible)) ? 5 : pi.hasVirualDisplay() ? 4 : (pi.isSystemApp() || isVisible || pi.isWorking() || pi.mPkgName.equals(GameOptManager.getGameName())) ? 3 : isTopUsedApp(pi.mPkgName) ? 2 : 1;
            } else {
                boolean perceptible = isVisible || pi.hasVirualDisplay() || pi.isWorking();
                if (isFocus && isSystemTopSched(pi)) {
                    curCgrpGroup = 7;
                } else if (isFocus || isVisible || (isFgService && isSystemFg(pi))) {
                    curCgrpGroup = 5;
                } else if (pi.isBackUpApp() || pi.isAudio() || (isFgService && (perceptible || isTopUsedApp(pi.mProcName) || isRecentTask(pi)))) {
                    curCgrpGroup = 4;
                } else if (perceptible || pi.isSystemApp() || isTopUsedApp(pi.mPkgName) || pi.isHeavyApp() || pi.isFgActivity()) {
                    curCgrpGroup = 2;
                } else {
                    curCgrpGroup = 1;
                }
                ProcessInfo oom = pi.getRootOom();
                if (oom != null) {
                    int oomCgrpGroup = Math.min(Math.min(CgrpPolicy.group2Policy(pi.mSchedGroup), 5), oom.mCgrpGroup);
                    curCgrpGroup = Math.max(oomCgrpGroup, curCgrpGroup);
                }
            }
        } else if (originGroup == 2) {
            curCgrpGroup = gameScene ? (isFocus || (pi.isMedia() && isVisible) || isGameFg(pi)) ? 6 : (pi.isMedia() || isVisible) ? 5 : pi.hasVirualDisplay() ? 4 : (pi.isSystemApp() || pi.isWorking() || pi.isOomByFg()) ? 3 : isTopUsedApp(pi.mPkgName) ? 2 : 1 : (isFocus || isIntermediateTopActivity(pi) || isFgActivityInMultiWindow(pi)) ? 7 : (isVisible || pi.isOomByFg() || isSystemFg(pi) || isKeepFg(pi) || isCchEmpty(pi)) ? 6 : isSystemBg(pi) ? 3 : 5;
        } else if (originGroup == 3 || originGroup == 4) {
            curCgrpGroup = (PreloadedAppRecordMgr.getInstance().isRmsPreload(pi.mPkgName, pi.mUid) || (CgrpUtils.is32BitLimitEnable() && pi.is32CpuAbi() && CgrpUtils.isGamePlayingLimitApp(pi))) ? 5 : CgrpUtils.isGamePlayingLimitApp(pi) ? 6 : 7;
        } else if (originGroup == 1) {
            curCgrpGroup = 8;
        } else if (originGroup == -1 && isPreStartProcess(pi)) {
            curCgrpGroup = -1;
        }
        if (pi.mSceneGroup != -1 && curCgrpGroup != pi.mSceneGroup) {
            VLog.d(TAG, "setSceneGroup proc=" + pi.mProcName + " SceneGroup=" + CgrpPolicy.policy2String(pi.mSceneGroup) + " curCgrpGroup=" + CgrpPolicy.policy2String(curCgrpGroup));
            curCgrpGroup = pi.mSceneGroup;
        }
        return convertGroupByPlatform(curCgrpGroup);
    }

    private void computeOriginGroupLocked(ProcessInfo pi) {
        pi.mOriginGroup = pi.mSchedGroup;
        if (pi.mSchedGroup != 3 && pi.isFgActivity() && (((pi.isVisible() || isVisibleActivity(pi)) && !isPauseActivity(pi) && !isStopActivity(pi)) || pi.isRunningRemoteAnimation() || PreloadedAppRecordMgr.getInstance().isRmsPreload(pi.mPkgName, pi.mUid))) {
            pi.mOriginGroup = 3;
            return;
        }
        if (pi.mSchedGroup == 0 && isSystemFg(pi)) {
            pi.mOriginGroup = 2;
            return;
        }
        if (pi.mSchedGroup == 0 && pi.mCgrpGroup == -1 && isPreStartProcess(pi)) {
            pi.mOriginGroup = -1;
            return;
        }
        if (pi.mSchedGroup == 2 && isSystemTopSched(pi)) {
            pi.mOriginGroup = 3;
            return;
        }
        if (pi.mSchedGroup == 2 && RMServer.getInstance().isReady() && RMAms.getInstance().getWakefulness() == 1 && isSetBgGroup(pi)) {
            if (pi.mAdj >= 200 || (pi.hasFgService() && pi.mAdj == 50)) {
                pi.mOriginGroup = 0;
                return;
            }
            if (!pi.isSystemApp() && pi.mAdj >= 50 && pi.mAdj < 200 && !pi.isOomByFg() && !pi.isOomByPersistent()) {
                pi.mOriginGroup = 0;
            }
        }
    }

    private int convertGroupByPlatform(int curCgrpGroup) {
        int cluster = Platform.getCpuCluster();
        if (cluster == 7) {
            if (curCgrpGroup == 1) {
                return 2;
            }
            if (curCgrpGroup == 4) {
                return 5;
            }
            return curCgrpGroup;
        }
        return curCgrpGroup;
    }

    public void onAttachedApplication(int pid, String processName, ApplicationInfo info) {
        if (CgrpUtils.isFeatureEnable() && CgrpUtils.isGameSceneOpt()) {
            int group = 2;
            if (info.packageName.equals(GameOptManager.getGameName()) || ((info.isSystemApp() && CgrpUtils.isSystemFg(processName)) || (!TextUtils.isEmpty(this.mCurrentInputMethod) && !TextUtils.isEmpty(processName) && processName.equals(this.mCurrentInputMethod)))) {
                group = 5;
            }
            if (CgrpUtils.DEBUG) {
                VLog.d(TAG, String.format("move %s bindApplication to bg %d", processName, Integer.valueOf(group)));
            }
            this.mSetProcessGroupHandler.obtainMessage(pid, group, 0).sendToTarget();
        }
    }

    private boolean isSystemTopSched(ProcessInfo pi) {
        return CgrpUtils.isTopSchedApp(pi.mProcName);
    }

    private boolean isSystemFg(ProcessInfo pi) {
        return CgrpUtils.isSystemFg(pi.mProcName);
    }

    private boolean isSystemBg(ProcessInfo pi) {
        return pi.isSystemApp() && CgrpUtils.isSystemBg(pi.mProcName);
    }

    private boolean isKeepFg(ProcessInfo pi) {
        return CgrpUtils.isKeepFg(pi.mProcName);
    }

    private boolean isGameFg(ProcessInfo pi) {
        return CgrpUtils.isGameFg(pi.mProcName) || isGameLiveApp(pi.mPid);
    }

    private boolean isSetBgGroup(ProcessInfo pi) {
        return (pi.isVisible() || isVisibleActivity(pi) || isIntermediateTopActivity(pi) || isKeepFg(pi) || !pi.isWindowInMainScreen() || isGameFg(pi)) ? false : true;
    }

    private boolean isGameLiveApp(int pid) {
        return SceneStateManager.getInstance().isGameLiveApp(pid);
    }

    private boolean isFgActivityInMultiWindow(ProcessInfo pi) {
        return pi.isFgActivity() && !pi.isWindowInMainScreen();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isTopActivity(ProcessInfo pi) {
        return "top-activity".equals(pi.mAdjType);
    }

    private boolean isTopSleepingActivity(ProcessInfo pi) {
        return "top-sleeping".equals(pi.mAdjType);
    }

    private boolean isPauseActivity(ProcessInfo pi) {
        return (SceneStateManager.isExitingApp() && pi.mPid != AppManager.getInstance().getHomeProcessPid()) || pi.isPausing();
    }

    private boolean isVisibleActivity(ProcessInfo pi) {
        return "vis-activity".equals(pi.mAdjType);
    }

    private boolean isStopActivity(ProcessInfo pi) {
        return "stop-activity".equals(pi.mAdjType);
    }

    private boolean isIntermediateTopActivity(ProcessInfo pi) {
        return "intermediate-top-activity".equals(pi.mAdjType);
    }

    private boolean isCchEmpty(ProcessInfo pi) {
        return "cch-empty".equals(pi.mAdjType);
    }

    private boolean isTopUsedApp(String pkgName) {
        return CgrpUtils.isTopUsedApp(pkgName);
    }

    private boolean isPreStartProcess(ProcessInfo pi) {
        String startReason;
        HostingRecord hostingRecord = pi.mParent.getHostingRecord();
        if (hostingRecord != null && (startReason = hostingRecord.getType()) != null) {
            return startReason.contains("preStart");
        }
        return false;
    }

    private boolean forceSSBgInGameScene() {
        return CgrpUtils.systemServerBgInGameScene();
    }

    private boolean isRecentTask(ProcessInfo pi) {
        long time = AppManager.getInstance().getRecentTask().getRecentTime(pi.mPkgName, pi.mUid);
        return time != -1 && SystemClock.uptimeMillis() - time < ((long) CgrpUtils.maxCgFgRecentTime());
    }

    public void setCurrentInputMethod(String inputMethod) {
        if (this.mCurrentInputMethod == null || !this.mCurrentInputMethod.equals(inputMethod)) {
            this.mCurrentInputMethod = inputMethod;
        }
    }

    private class SetProcessGroupHandler extends Handler {
        private volatile int mSVPSetCount;
        private int mTid;

        public void setAsSVP(ProcessInfo pi, boolean svp) {
            boolean update;
            if (this.mTid <= 0) {
                return;
            }
            synchronized (this) {
                if (svp) {
                    if (CgrpUtils.isSetCgrpAsSVPEnabled() && !pi.mCgrpSVP) {
                        pi.mCgrpSVP = true;
                        this.mSVPSetCount++;
                        update = this.mSVPSetCount == 1;
                    }
                    return;
                }
                if (pi.mCgrpSVP && this.mSVPSetCount != 0) {
                    pi.mCgrpSVP = false;
                    this.mSVPSetCount--;
                    update = this.mSVPSetCount == 0;
                }
                return;
                if (update) {
                    VLog.d(CgrpController.TAG, String.format("setCgrpAsSVP %s svp=%s", pi.mProcName, String.valueOf(svp)));
                    ThreadPriorityBooster.setSvpThread(this.mTid, 3, svp);
                }
            }
        }

        private SetProcessGroupHandler(Looper looper) {
            super(looper);
            this.mSVPSetCount = 0;
            this.mTid = -1;
        }

        /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
            jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:66:0x01ae
            	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
            	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
            	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
            	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
            */
        /* JADX WARN: Removed duplicated region for block: B:60:0x019a  */
        @Override // android.os.Handler
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public void handleMessage(android.os.Message r24) {
            /*
                Method dump skipped, instructions count: 505
                To view this dump change 'Code comments level' option to 'DEBUG'
            */
            throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.cgrp.CgrpController.SetProcessGroupHandler.handleMessage(android.os.Message):void");
        }
    }

    private class SetNativeGroupHandler extends Handler {
        private SetNativeGroupHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            ProcessInfo pi = (ProcessInfo) msg.obj;
            int group = msg.arg1;
            if (!pi.isAlive()) {
                return;
            }
            CgrpUtils.setProcessChildCgrp(pi, group);
        }
    }

    public static int setProcessGroupWithFlags(ProcessInfo pi, int policy) {
        int flags = isIgnoreFifoInGame(pi) ? 0 : 16;
        if (pi.mPid == MY_PID) {
            flags |= 12;
        }
        if (pi.isSystemApp()) {
            flags |= 1;
        }
        if ((policy <= 5 || pi.isSystemApp()) && CgrpUtils.isMoveBg2LittleCore()) {
            flags |= 2;
        }
        if (CgrpUtils.is32BitLimitEnable() && pi.is32CpuAbi()) {
            flags |= 32;
        }
        if ((policy <= 4 && pi.hasVirualDisplay()) || (policy == 4 && CgrpUtils.isGameSceneOpt())) {
            flags |= 64;
        }
        return JniTool.setProcessGroupByRsc(pi.mPid, policy, flags);
    }

    public static int setProcessGroup(int pid, int policy) {
        int flags = 16;
        if (pid == MY_PID) {
            flags = 16 | 12;
        }
        return JniTool.setProcessGroupByRsc(pid, policy, flags);
    }

    private static boolean isIgnoreFifoInGame(ProcessInfo pi) {
        return CgrpUtils.isIgnoreFifoInGame() && !pi.isMedia();
    }
}
