package com.vivo.services.qos.policy.list;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.os.SystemProperties;
import android.os.Trace;
import android.provider.Settings;
import android.telephony.IVivoWechatScenarioCallback;
import android.telephony.VivoTelephonyManager;
import android.text.TextUtils;
import com.android.internal.os.PerfHintThread;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.Objects;
import java.util.stream.IntStream;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppBoostPolicy extends BasePolicy implements ISceneListener {
    private static final boolean APP_BOOST_POLICY_SUPPORT = true;
    private static final int BALANCE_MODE = 1;
    private static final int BENCH_MARK_MODE = 2;
    private static final int BoostTime = 2000;
    private static final String KEY_POWER_SAVE_TYPE = "power_save_type";
    private static final int MSG_DELAY_LIMIT_COLD_START = 0;
    private static final int MSG_DELAY_LIMIT_PKG_SWITCH = 1;
    private static final int PEM_MONSTER_MODE = 5;
    private static final int PEM_PERFORMANCE_MODE = 6;
    private static final int PERF_MODE = 0;
    private static boolean isLongTimeoutSupport = false;
    private static boolean isOverseasNoIQOO = false;
    private static boolean isPPTSupport = false;
    private static final boolean isPPTV2Support = false;
    private boolean bInterruptScene;
    private boolean isLimited;
    private boolean mBenchMode;
    private String mFocusPackageName;
    private boolean mIsInMuseumMiniProgram;
    private int mLauncherPid;
    private int mLauncherRenderTid;
    private final Handler mLimitHanler;
    private final ContentResolver mObserver;
    private final AbsVivoPerfManager mPerfGlobal;
    private final AbsVivoPerfManager mPerfGlobalLimit;
    private final AbsVivoPerfManager mPerfGlobal_qos;
    private final AbsVivoPerfManager mPerfLauncher;
    private final AbsVivoPerfManager mPerfLauncher_qos;
    private final AbsVivoPerfManager mPerfLauncher_touch_icon;
    private final AbsVivoPerfManager mPerfSlideRecentTasks;
    private final AbsVivoPerfManager mPerfSlideRecentTasks_qos;
    private final AbsVivoPerfManager mPerfSlideUp;
    private final AbsVivoPerfManager mPerfSlideUp_qos;
    private final AbsVivoPerfManager mPerfTicket;
    private int mPowerSaveType;
    private final PowerTypeObserver mPowerTypeObserver;
    private int mRecentTaskPid;
    private int mRecentTaskRenderTid;
    private int mSliedUpPid;
    private int mSliedUpRenderTid;
    private VivoTelephonyManager mVivoTelephonyManager;
    private VivoWechatScenarioCallback mVivoWechatScenarioCallback;
    private static final Uri URI_KEY_POWER_SAVE_TYPE = Settings.System.getUriFor("power_save_type");
    private static final String BENCH_MARK_MODE_KEY = "bench_mark_mode";
    private static final Uri URI_BENCH_MARK_MODE = Settings.System.getUriFor(BENCH_MARK_MODE_KEY);
    private static final int[] LIMIT_PARA_ALL_CORES = {MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 2400, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_0, 1800, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 2400};
    private static final ArrayList<String> mPPTSupportPlatform = new ArrayList<>();
    private static final ArrayList<String> mPPTLongTimeSupportPlatform = new ArrayList<>();
    private static final ArrayList<Integer> rangeList = new ArrayList<>();
    private static int lastSubMode = 0;
    private static int lastMajorMode = 0;
    private static long lastColdStartTime = 0;
    private static long lastPkgSwitchTime = 0;
    private static long lastActSwitchTime = 0;
    private static long lastActClickTime = 0;
    private static boolean isInTicketMode = false;
    private static final boolean LAUNCHER_BOOST_RT_SUPPORTED = new File(QoSConstants.LAUNCHER_BOOST_RT).exists();

    static {
        isLongTimeoutSupport = false;
        isPPTSupport = false;
        isOverseasNoIQOO = false;
        mPPTSupportPlatform.clear();
        mPPTSupportPlatform.add("MTK6989");
        mPPTSupportPlatform.add("SM8650");
        mPPTSupportPlatform.add("MTK6991");
        mPPTSupportPlatform.add("SM8750");
        if (mPPTSupportPlatform.contains(DeviceUtils.getPlatform())) {
            isPPTSupport = true;
        }
        mPPTLongTimeSupportPlatform.clear();
        mPPTLongTimeSupportPlatform.add("MTK6991");
        mPPTLongTimeSupportPlatform.add("SM8750");
        if (mPPTLongTimeSupportPlatform.contains(DeviceUtils.getPlatform())) {
            isLongTimeoutSupport = true;
        }
        String isOverseas = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL);
        String brand = SystemProperties.get("ro.product.brand", "unknown");
        if ("yes".equals(isOverseas) && !"iQOO".equals(brand)) {
            isOverseasNoIQOO = true;
        }
        String range = SystemProperties.get("persist.sys.vivo.app_range", "0,7,25");
        if (TextUtils.isEmpty(range)) {
            range = "0,7,25";
        }
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(',');
        splitter.setString(range);
        Iterator<String> it = splitter.iterator();
        while (it.hasNext()) {
            String str = it.next();
            try {
                rangeList.add(Integer.valueOf(Integer.parseInt(str)));
            } catch (Exception e) {
            }
        }
        if (!rangeList.isEmpty()) {
            VSlog.i("AppRangeInit", "init parse app range = " + rangeList);
        } else {
            VSlog.e("AppRangeInit", "init parse app failed  size is 0, pls check the format A,B,C");
        }
    }

    public AppBoostPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.bInterruptScene = false;
        this.mLauncherPid = 0;
        this.mLauncherRenderTid = 0;
        this.mSliedUpPid = 0;
        this.mSliedUpRenderTid = 0;
        this.mRecentTaskPid = 0;
        this.mRecentTaskRenderTid = 0;
        this.isLimited = false;
        this.mBenchMode = false;
        this.mPowerSaveType = -1;
        this.mIsInMuseumMiniProgram = false;
        this.mPerfLauncher = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfSlideUp = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfSlideRecentTasks = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfGlobal = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfGlobalLimit = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfLauncher_qos = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfSlideUp_qos = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfSlideRecentTasks_qos = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfLauncher_touch_icon = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfGlobal_qos = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mPerfTicket = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
        this.mObserver = this.mContext.getContentResolver();
        this.mPowerTypeObserver = new PowerTypeObserver(this.mScheduler);
        this.mVivoTelephonyManager = VivoTelephonyManager.getInstance(this.mContext);
        this.mVivoWechatScenarioCallback = new VivoWechatScenarioCallback();
        this.mBenchMode = Settings.System.getInt(this.mObserver, BENCH_MARK_MODE_KEY, 0) == 1;
        updatePowerSaveType();
        HandlerThread handlerThread = new HandlerThread("perf_limit");
        handlerThread.start();
        this.mLimitHanler = new Handler(handlerThread.getLooper()) { // from class: com.vivo.services.qos.policy.list.AppBoostPolicy.1
            @Override // android.os.Handler
            public void handleMessage(Message msg) {
                super.handleMessage(msg);
                if (msg == null) {
                }
                switch (msg.what) {
                    case 0:
                        AppBoostPolicy.this.isLimited = true;
                        AppBoostPolicy.this.mPerfGlobalLimit.perfLockAcquire(1000, AppBoostPolicy.LIMIT_PARA_ALL_CORES);
                        break;
                    case 1:
                        AppBoostPolicy.this.isLimited = true;
                        AppBoostPolicy.this.mPerfGlobalLimit.perfLockAcquire(1500, AppBoostPolicy.LIMIT_PARA_ALL_CORES);
                        break;
                }
            }
        };
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(2, this);
        QoSManager.getInstance().registerScene(23, this);
        QoSManager.getInstance().registerScene(25, this);
        if (this.mObserver != null && this.mPowerTypeObserver != null) {
            this.mObserver.registerContentObserver(URI_KEY_POWER_SAVE_TYPE, false, this.mPowerTypeObserver);
            this.mObserver.registerContentObserver(URI_BENCH_MARK_MODE, false, this.mPowerTypeObserver);
        }
        this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.AppBoostPolicy$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$active$0();
            }
        }, 60000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$active$0() {
        try {
            VSlog.d(this.TAG, "Registering VivoWechatScenarioCallback");
            this.mVivoTelephonyManager.registerVivoWechatScenarioCallback(this.mVivoWechatScenarioCallback);
        } catch (Exception e) {
            VSlog.e(this.TAG, "Failed to register VivoWechatScenarioCallback: ", e);
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(2, this);
        QoSManager.getInstance().unRegisterScene(23, this);
        QoSManager.getInstance().registerScene(25, this);
        if (this.mObserver != null && this.mPowerTypeObserver != null) {
            this.mObserver.unregisterContentObserver(this.mPowerTypeObserver);
            this.mObserver.unregisterContentObserver(this.mPowerTypeObserver);
        }
        try {
            VSlog.d(this.TAG, "Unregistering VivoWechatScenarioCallback");
            this.mVivoTelephonyManager.unregisterVivoWechatScenarioCallback(this.mVivoWechatScenarioCallback);
        } catch (Exception e) {
            VSlog.e(this.TAG, "Failed to unregister VivoWechatScenarioCallback: ", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class VivoWechatScenarioCallback extends IVivoWechatScenarioCallback.Stub {
        private VivoWechatScenarioCallback() {
        }

        public void onMuseumMiniProgramScenarioChanged(final int scenarios) {
            AppBoostPolicy.this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.AppBoostPolicy$VivoWechatScenarioCallback$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onMuseumMiniProgramScenarioChanged$0(scenarios);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onMuseumMiniProgramScenarioChanged$0(int scenarios) {
            if (scenarios == 1) {
                VSlog.d(AppBoostPolicy.this.TAG, "Museum mini program entered");
                AppBoostPolicy.this.mIsInMuseumMiniProgram = true;
            } else if (scenarios == 2) {
                VSlog.d(AppBoostPolicy.this.TAG, "Museum mini program exited");
                AppBoostPolicy.this.mIsInMuseumMiniProgram = false;
            }
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, final boolean begin, int uid, int pid, int tid, final String pkgName, String processName, final String className, final int type, final String reason, final long intervalCount) {
        if (sceneId == 23) {
            this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.AppBoostPolicy$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onSceneStateChange$1(type, reason, intervalCount, pkgName, className);
                }
            });
        } else if (sceneId == 2) {
            this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.AppBoostPolicy$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onSceneStateChange$2(begin);
                }
            });
        } else if (sceneId == 25) {
            this.bInterruptScene = begin;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSceneStateChange$2(boolean begin) {
        if (begin && this.isLimited) {
            if (this.mLimitHanler.hasMessages(1)) {
                this.mLimitHanler.removeMessages(1);
            }
            if (this.mLimitHanler.hasMessages(0)) {
                this.mLimitHanler.removeMessages(0);
            }
            this.mPerfGlobalLimit.perfLockRelease();
            this.isLimited = false;
            VSlog.d(this.TAG, "touch clear app freq limit");
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void onLauncherIconAnimationBoost(boolean begin, int callingUid, int callingPid, boolean isStartApp, int appUid, String appPkgName) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, String.format("onLauncherIconAnimationBoost begin=%b,callingUid=%d,callingPid=%d,isStartApp=%b,appUid=%d,appPkgName=%s", Boolean.valueOf(begin), Integer.valueOf(callingUid), Integer.valueOf(callingPid), Boolean.valueOf(isStartApp), Integer.valueOf(appUid), appPkgName));
        }
        if (this.mLauncherPid != callingPid) {
            this.mLauncherPid = callingPid;
            this.mLauncherRenderTid = getProcessTid(this.mLauncherPid, "RenderThread");
            VSlog.i(this.TAG, "onSlideUpSceneBoost: update mLauncherPid=" + callingPid + ",mLauncherRenderTid=" + this.mLauncherRenderTid);
        }
        int majorMode = getMajorMode();
        if (begin) {
            int[] input_qos = {QoSConstants.VPERF_VIVO_CPU_LIMIT_CONTROL, 88000002, -268424192, 1, -267386880, 9};
            if (!LAUNCHER_BOOST_RT_SUPPORTED && DeviceUtils.isQCOM()) {
                int[] input_qcom = {1086849024, this.mLauncherPid, 1086849024, this.mLauncherRenderTid};
                input_qos = IntStream.concat(IntStream.of(input_qos), IntStream.of(input_qcom)).toArray();
            }
            if (isStartApp) {
                int[] cpulimit = {-268431360, appUid};
                input_qos = IntStream.concat(IntStream.of(input_qos), IntStream.of(cpulimit)).toArray();
            }
            if (!isStartApp) {
                String boostReason = String.format("%s%s@%d@%d", "QOS-Animation-", appPkgName, Integer.valueOf(majorMode), 0);
                this.mPerfLauncher.perfHint(4230, boostReason, useLongTimeout() ? 2000 : 1000, isStartApp ? 4 : 6);
            }
            this.mPerfLauncher_qos.perfLockAcquire(1000, input_qos);
            return;
        }
        if (!isStartApp && !useLongTimeout()) {
            this.mPerfLauncher.perfLockRelease();
        }
        if (isStartApp) {
            this.mPerfGlobal.perfLockRelease();
        }
        this.mPerfLauncher_qos.perfLockRelease();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:59:0x0199  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onSlideUpSceneBoost(boolean r27, int r28, int r29, int r30, int r31, java.lang.String r32) {
        /*
            Method dump skipped, instructions count: 570
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.policy.list.AppBoostPolicy.onSlideUpSceneBoost(boolean, int, int, int, int, java.lang.String):void");
    }

    public void onStartAppFromRecentTasksBoost(boolean begin, int callingUid, int callingPid, int appUid, String appPkgName) {
        if (QoSConfigManager.DEBUG) {
            VSlog.i(this.TAG, String.format("onStartAppFromRecentTasksBoost begin=%b,callingUid=%d,callingPid=%d,appUid=%d,target=%s", Boolean.valueOf(begin), Integer.valueOf(callingUid), Integer.valueOf(callingPid), Integer.valueOf(appUid), appPkgName));
        }
        if (this.mRecentTaskPid != callingPid) {
            this.mRecentTaskPid = callingPid;
            this.mRecentTaskRenderTid = getProcessTid(this.mRecentTaskPid, "RenderThread");
            VSlog.i(this.TAG, "onStartAppFromRecentTasksBoost: update mRecentTaskPid=" + callingPid + ",mRecentTaskRenderTid=" + this.mRecentTaskRenderTid);
        }
        int majorMode = getMajorMode();
        if (begin) {
            int[] qos_input = {-268431360, appUid, QoSConstants.VPERF_VIVO_CPU_LIMIT_CONTROL, 88000002, -268424192, 1, -267386880, 9};
            if (DeviceUtils.isQCOM()) {
                qos_input = new int[]{-268431360, appUid, QoSConstants.VPERF_VIVO_CPU_LIMIT_CONTROL, 88000002, -268424192, 1, -267386880, 9, 1086849024, this.mRecentTaskPid, 1086849024, this.mRecentTaskRenderTid};
            }
            String.format("%s%s@%d@%d", "QOS-RecentStart-", appPkgName, Integer.valueOf(majorMode), 0);
            this.mPerfSlideRecentTasks_qos.perfLockAcquire(850, qos_input);
            return;
        }
        this.mPerfSlideRecentTasks_qos.perfLockRelease();
    }

    public void onLauncherTouchIcon(boolean begin) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, String.format("onLauncherTouchIcon begin=%b", Boolean.valueOf(begin)));
        }
        if (begin) {
            final int[] cpuFreq = {1090552320, 0, 1090551808, 0, 1082130944, 2054, 1082130432, 2200, 1082130688, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_0, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 4095, QoSConstants.VPERF_VIVO_CPU_LIMIT_CONTROL, 88000002, -267386880, 9};
            PerfHintThread.getHandler().post(new Runnable() { // from class: com.vivo.services.qos.policy.list.AppBoostPolicy$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onLauncherTouchIcon$3(cpuFreq);
                }
            });
        } else {
            this.mPerfLauncher_touch_icon.perfLockRelease();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onLauncherTouchIcon$3(int[] cpuFreq) {
        this.mPerfLauncher_touch_icon.perfLockAcquire(100, cpuFreq);
    }

    public void onActivityClickBoost() {
        String packageName = SceneStateManager.getFocusAppPkg();
        String activityName = SceneStateManager.getFocusAppActivity();
        long cTime = System.currentTimeMillis();
        if (cTime - lastActClickTime >= 0 && cTime - lastActClickTime <= 300) {
            VSlog.d(this.TAG, "skip all repeat click in 300ms");
            return;
        }
        lastActClickTime = cTime;
        if (("com.tencent.mm".equals(packageName) && QoSConstants.ACTIVITY_LUCKMONEY_RECEIVEUI.equals(activityName)) || ((this.mIsInMuseumMiniProgram && "com.tencent.mm".equals(packageName)) || ((QoSConstants.PKG_SANKUAI_MOVIE.equals(packageName) && QoSConstants.ACTIVITY_SANKUAI_MOVIE_WEB.equals(activityName)) || QoSConstants.PKG_KGBS_TICKET.equals(packageName)))) {
            VSlog.d(this.TAG, "IN:onActivityClickBoost, PKG = : " + packageName + ", ACTIVITY = " + activityName + ", mIsInMuseumMiniProgram = " + this.mIsInMuseumMiniProgram);
            String boostReason = String.format("%s%s@%d@%d", "QOS-UI-SWITCH:", packageName, Integer.valueOf(getMajorMode()), 0);
            Trace.traceBegin(64L, boostReason);
            this.mPerfTicket.perfHint(4230, boostReason, 300, 10);
            Trace.traceEnd(64L);
            return;
        }
        VSlog.d(this.TAG, "OUT:onActivityClickBoost, PKG = : " + packageName + ", ACTIVITY = " + activityName + ", mIsInMuseumMiniProgram = " + this.mIsInMuseumMiniProgram);
    }

    private int getSubMode(int intervalCount) {
        return 0;
    }

    private int getMajorMode() {
        if (!isPPTSupport || isOverseasNoIQOO) {
            return 0;
        }
        if (this.mBenchMode) {
            return 2;
        }
        return isPerfMode() ? 0 : 1;
    }

    private boolean useLongTimeout() {
        return isLongTimeoutSupport && 1 == getMajorMode();
    }

    private int getProcessTid(int pid, String threadName) {
        ProcessInfo processInfo;
        if (pid > 0 && !TextUtils.isEmpty(threadName)) {
            if ("RenderThread".equals(threadName) && (processInfo = AppManager.getInstance().getProcessInfo(pid)) != null && processInfo.mParent != null) {
                return processInfo.mParent.getRenderThreadTid();
            }
            return ProcessUtils.getTidForComm(pid, threadName);
        }
        return pid;
    }

    private String getTime() {
        Date currentDate = new Date(System.currentTimeMillis());
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        return sdf.format(currentDate);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:19:0x009c  */
    /* renamed from: notifyActivityStart, reason: merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void lambda$onSceneStateChange$1(int r28, java.lang.String r29, long r30, java.lang.String r32, java.lang.String r33) {
        /*
            Method dump skipped, instructions count: 682
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.policy.list.AppBoostPolicy.lambda$onSceneStateChange$1(int, java.lang.String, long, java.lang.String, java.lang.String):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyActivityStart$4(String tempReason) {
        this.mPerfGlobal.perfHintAsync(4230, tempReason, -1, 1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyActivityStart$5(String reasonString) {
        this.mPerfGlobal.perfHint(4230, reasonString, 1000, 4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyActivityStart$6(String reasonString) {
        this.mPerfGlobal.perfHintAsync(4230, reasonString, -1, 4);
    }

    private boolean isPerfMode() {
        return this.mPowerSaveType == 5 || this.mPowerSaveType == 6;
    }

    private boolean isPerfModeV2() {
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePowerSaveType() {
        int power_save_type = Settings.System.getInt(this.mObserver, "power_save_type", -1);
        VSlog.i(this.TAG, "updatePowerSaveType " + power_save_type);
        if (power_save_type != this.mPowerSaveType) {
            this.mPowerSaveType = power_save_type;
        }
    }

    private boolean isTicketSceneBoost(String packageName, String activityName, String boostReason) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "isTicketSceneBoost activityName=" + activityName + ", packageName = " + packageName + ",boostReason=" + boostReason + " isInTicketMode=" + isInTicketMode + ", mIsInMuseumMiniProgram = " + this.mIsInMuseumMiniProgram);
        }
        if (("com.tencent.mm".equals(packageName) && QoSConstants.ACTIVITY_LUCKMONEY_RECEIVEUI.equals(activityName)) || ((this.mIsInMuseumMiniProgram && "com.tencent.mm".equals(packageName)) || (("com.tencent.mm".equals(packageName) && QoSConstants.ACTIVITY_LUCKMONEY_BEFOREDETAILUI.equals(activityName)) || ((QoSConstants.PKG_SANKUAI_MOVIE.equals(packageName) && QoSConstants.ACTIVITY_SANKUAI_MOVIE_WEB.equals(activityName)) || ((QoSConstants.PKG_SANKUAI_MOVIE.equals(packageName) && QoSConstants.ACTIVITY_MAOYAN_PAY.equals(activityName)) || ((QoSConstants.PKG_DAMAI.equals(packageName) && QoSConstants.ACTIVITY_DAMAI_ORDER.equals(activityName)) || ((QoSConstants.PKG_DAMAI.equals(packageName) && QoSConstants.ACTIVITY_DAMAI_SEATBIZ.equals(activityName)) || ((QoSConstants.PKG_DAMAI.equals(packageName) && QoSConstants.ACTIVITY_DAMAI_ALIPAY.equals(activityName)) || ((QoSConstants.PKG_DAMAI.equals(packageName) && QoSConstants.ACTIVITY_DAMAI_WXPAY.equals(activityName)) || QoSConstants.ACTIVITY_JD_SETTLEMENT.equals(activityName)))))))))) {
            isInTicketMode = true;
            VSlog.d(this.TAG, "isTicketSceneBoost activityName=" + activityName + ",boostReason=" + boostReason);
            this.mPerfTicket.perfHint(4230, boostReason, 2000, 10);
            return true;
        }
        if (isInTicketMode) {
            isInTicketMode = false;
            this.mPerfTicket.perfLockRelease();
        }
        return false;
    }

    private class PowerTypeObserver extends ContentObserver {
        public PowerTypeObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (AppBoostPolicy.URI_KEY_POWER_SAVE_TYPE.equals(uri)) {
                AppBoostPolicy.this.updatePowerSaveType();
            } else if (AppBoostPolicy.URI_BENCH_MARK_MODE.equals(uri)) {
                AppBoostPolicy.this.mBenchMode = Settings.System.getInt(AppBoostPolicy.this.mObserver, AppBoostPolicy.BENCH_MARK_MODE_KEY, 0) == 1;
            }
        }
    }
}
