package com.vivo.services.qos.policy.list;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.AppGlobals;
import android.app.IVivoProcessObserver;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.IPackageManager;
import android.content.pm.dex.ArtManagerInternal;
import android.database.ContentObserver;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.TrafficStats;
import android.net.Uri;
import android.os.BatteryManagerInternal;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.util.SparseArray;
import com.android.internal.os.BackgroundThread;
import com.android.server.LocalServices;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.location.vcode.TaskRGC;
import com.android.server.pm.DexOptHelper;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.appstatistic.IAppTopUsageManager;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.policy.list.DexoptOptimizerPolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.scene.list.CompileScene;
import com.vivo.services.touchscreen.TouchScreenService;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileReader;
import java.io.PrintWriter;
import java.lang.Thread;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import libcore.io.IoUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DexoptOptimizerPolicy extends BasePolicy implements ISceneListener {
    private static final int ABORT_FOR_FAILED_COUNT = 2;
    private static final int[] CMDLINE_OUT;
    private static final float DEFAULT_LOCATION_ACCURACY;
    static final String EASY_SHARE_EXCHANGE_STATE = "easy_share_exchange_state";
    private static final int MIDNIGHT_DEXOPT_MAX_COUNT = 3;
    private static final String[] PIDS_OF_INTREST;
    private static final String PKGNAME_EASYSHARE = "com.vivo.easyshare";
    public static final int SCENE_IDLE_DEXOPT = 2;
    public static final int SCENE_POSTBOOT_DEXOPT = 3;
    public static final int SCENE_SCREENOFF_DEXOPT = 1;
    private static final int SCREEN_OFF_COMPILE_INFO_MAX_SIZE;
    static final int STATE_CONNECTED = 2;
    static final int STATE_CONNECTING = 1;
    static final int STATE_END = 5;
    static final int STATE_NONE = 0;
    private static final int STATE_OFF = 1;
    private static final int STATE_ON = 2;
    static final int STATE_RESTORING = 4;
    static final int STATE_TRANSFERRING = 3;
    private static final int STATE_UNKNOWN = 0;
    public static final int STATUS_ABORT_BATTERY_USED = 22;
    public static final int STATUS_ABORT_BY_CANCELLATION = 50;
    public static final int STATUS_ABORT_BY_UNKNOWN = 1;
    public static final int STATUS_ABORT_DEVICE_BUSY = 30;
    public static final int STATUS_ABORT_DEVICE_HOT = 10;
    public static final int STATUS_ABORT_LOW_BATTERY = 20;
    public static final int STATUS_ABORT_NO_CHARGING = 21;
    public static final int STATUS_ABORT_NO_SPACE_LEFT = 40;
    public static final int STATUS_ABORT_OTHER_DEXOPT = 32;
    public static final int STATUS_ABORT_SCREEN_ON = 31;
    public static final int STATUS_OK = 0;
    private static final long WAIT_FOR_MIDNIGHT_CHECK_IDLE_COMPIEL_TIME;
    private static final int WAIT_FOR_SCREEN_OFF_CHECK_DEX_OPT_TIME = 300000;
    private static final long alarmMidnightIdleCompileIntervalInMillis;
    private static final long alarmScreenOffStartDexOptTime;
    private static final int batteryLevelForCompileFailed = 30;
    private static final int batteryLevelForCompileFailedPowered = 20;
    private static final int batteryLevelForCompileVerify = 30;
    private static final int batteryLevelForCompileVerifyPowered = 20;
    private static final int batteryUsedForFailedCompile = 1;
    private static final int batteryUsedForVerifyCompile = 1;
    private static final int boardTempLevelForFailedCompile = 40;
    private static final int boardTempLevelForFailedCompilePowered = 40;
    private static final int boardTempLevelForVerifyCompile = 40;
    private static final int boardTempLevelForVerifyCompilePowered = 40;
    private static final HashMap<String, Integer> mAbortMap;
    private static final AtomicBoolean mAfterEasyShareDexOptCanRun;
    private static final SparseArray<HashMap<String, AppLaunchInformation>> mAppLaunchInformation;
    private static final HashMap<String, Integer> mLunchAppInfoMap;
    private static final ConcurrentLinkedDeque<String> mRecordCompileExtractLaunchAppInfo;
    private static final ConcurrentLinkedDeque<String> mRecordCompileFailedLaunchAppInfo;
    private static final ConcurrentLinkedDeque<String> mRecordCompileVerifyLaunchAppInfo;
    private static final ConcurrentLinkedDeque<String> mRecordLaunchAppInfoList;
    private static final ArrayList<String> sDefaultTopApps;
    private static final ThreadPoolExecutor sDexoptExecutor;
    private static ConcurrentLinkedDeque<String> sNotCompiledApps;
    private static final CopyOnWriteArrayList<String> sPriorityDexoptPackageNamesPrimary;
    private static final CopyOnWriteArrayList<String> sVerifyPackageNamesPrimary;
    private static final long verifyPackageDexoptIntervalInMillis;
    private ActivityManagerService mActivityManagerService;
    private Thread mAfterEasyShareDexOptThread;
    private final AtomicBoolean mAfterEasyShareDexOpting;
    private AlarmManager mAlarmManager;
    private IAppTopUsageManager mAppTopUsageManager;
    private ArtManagerInternal mArtManagerInternal;
    private AudioManager mAudioManager;
    private BatteryManagerInternal mBatteryManagerInternal;
    private CancellationSignal mCancellationSignal;
    final AlarmManager.OnAlarmListener mDexOptAlarmListener;
    private long mDurationSinceLastScreenOffVerifyCompileTimeMillis;
    private final AtomicBoolean mEasyShareFinished;
    private final IVivoProcessObserver mEasyShareProcessObserver;
    private final ContentObserver mEasyShareStateObserver;
    private CountDownLatch mEasyshareFinishedLatch;
    private final boolean mEnable;
    private IPackageManager mIPackageManager;
    private boolean mInSleepMode;
    private boolean mIsDexOpting;
    private boolean mIsScreenOffAudioOn;
    private boolean mIsScreenOffDownLoading;
    private boolean mIsScreenOffPowered;
    private boolean mIsSharing;
    private Thread mKillDex2oatThread;
    private long mLastScreenOffVerifyPackageCompileTime;
    private boolean mLocating;
    private LocationManager mLocationManager;
    private Looper mLooper;
    private List<String> mMidNightChargingIdlePkgs;
    private long mMidNightCompileAlarmTime;
    final AlarmManager.OnAlarmListener mMidNightIdleCompileAlarmListener;
    private long mNetBeginBytes;
    private long mNetBeginTime;
    private long mScreenOffAlarmTime;
    private int mScreenOffCompileBoardTemp;
    private String mScreenOffCompilePackageName;
    private int mScreenOffCompileUsedBattery;
    private int mScreenOffDexoptCurrentBatteryLevel;
    private final AtomicBoolean mScreenOffOrMidnightCompileRunning;
    private final AtomicBoolean mScreenOffOrMidnightDexOptRunning;
    private int mScreenOffVerifyPackageCompileCounts;
    private int mScreenState;
    private int mStartCompileBatteryLevel;
    private boolean mSystemReady;
    private final BroadcastReceiver mTimeChangedReceiver;
    private int midnightDexoptCount;
    private static final boolean IS_DEBUG = SystemProperties.getBoolean("persist.screenoff.compile.debug", false);
    private static final boolean EnableAfterEasyShareDexopt = SystemProperties.getBoolean("ro.vivo.artpp.disable_install_dexopt.support", false);
    private static final ConcurrentLinkedDeque<String> mScreenOffCompileInfo = new ConcurrentLinkedDeque<>();

    static {
        SCREEN_OFF_COMPILE_INFO_MAX_SIZE = IS_DEBUG ? 10 : 100;
        WAIT_FOR_MIDNIGHT_CHECK_IDLE_COMPIEL_TIME = IS_DEBUG ? 60000L : 600000L;
        sPriorityDexoptPackageNamesPrimary = new CopyOnWriteArrayList<>();
        sVerifyPackageNamesPrimary = new CopyOnWriteArrayList<>();
        mLunchAppInfoMap = new HashMap<>();
        mAppLaunchInformation = new SparseArray<>();
        mAbortMap = new HashMap<>();
        boolean z = IS_DEBUG;
        long j = TaskRGC.FLESH_TIME_THREDSHOLD;
        alarmScreenOffStartDexOptTime = z ? 20000L : 300000L;
        if (!IS_DEBUG) {
            j = 259200000;
        }
        alarmMidnightIdleCompileIntervalInMillis = j;
        verifyPackageDexoptIntervalInMillis = IS_DEBUG ? 60000L : 7200000L;
        DEFAULT_LOCATION_ACCURACY = IS_DEBUG ? 2.0f : 20.0f;
        sDefaultTopApps = new ArrayList<>();
        sDefaultTopApps.add("com.tencent.mm");
        sDefaultTopApps.add("com.xunmeng.pinduoduo");
        sDefaultTopApps.add(PivotConstant.PKG_DOUYIN);
        sDefaultTopApps.add("com.tencent.mobileqq");
        sDefaultTopApps.add("com.eg.android.AlipayGphone");
        sDefaultTopApps.add("com.smile.gifmaker");
        sDefaultTopApps.add("com.kuaishou.nebula");
        sDefaultTopApps.add("com.ss.android.ugc.aweme.lite");
        sDefaultTopApps.add("com.alibaba.android.rimet");
        sDefaultTopApps.add("com.dragon.read");
        sDefaultTopApps.add("com.ss.android.article.news");
        sDefaultTopApps.add(PivotConstant.PKG_TAOBAO);
        sDefaultTopApps.add("com.ss.android.article.video");
        sDefaultTopApps.add("tv.danmaku.bili");
        sDefaultTopApps.add("com.xingin.xhs");
        sDefaultTopApps.add("com.android.dialer");
        sDefaultTopApps.add("com.bbk.launcher2");
        sDefaultTopApps.add(QoSConstants.PKG_CALLER_UI);
        sDefaultTopApps.add("com.vivo.gallery");
        sDefaultTopApps.add("com.bbk.appstore");
        mRecordLaunchAppInfoList = new ConcurrentLinkedDeque<>();
        mRecordCompileFailedLaunchAppInfo = new ConcurrentLinkedDeque<>();
        mRecordCompileExtractLaunchAppInfo = new ConcurrentLinkedDeque<>();
        mRecordCompileVerifyLaunchAppInfo = new ConcurrentLinkedDeque<>();
        sDexoptExecutor = new ThreadPoolExecutor(0, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue());
        mAfterEasyShareDexOptCanRun = new AtomicBoolean(true);
        PIDS_OF_INTREST = new String[]{"/apex/com.android.art/bin/artd", "/apex/com.android.art/bin/dex2oat32", "/apex/com.android.art/bin/dex2oat64"};
        CMDLINE_OUT = new int[]{4096};
    }

    public DexoptOptimizerPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mEnable = SystemProperties.getBoolean("ro.vivo.dexoptimizer.enable", false);
        this.mScreenOffOrMidnightCompileRunning = new AtomicBoolean(false);
        this.mScreenOffOrMidnightDexOptRunning = new AtomicBoolean(false);
        this.mKillDex2oatThread = null;
        this.mAppTopUsageManager = null;
        this.mEasyShareFinished = new AtomicBoolean(false);
        this.mAfterEasyShareDexOpting = new AtomicBoolean(false);
        this.mEasyShareStateObserver = new ContentObserver(this.mScheduler) { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                int state = Settings.Global.getInt(DexoptOptimizerPolicy.this.mContext.getContentResolver(), DexoptOptimizerPolicy.EASY_SHARE_EXCHANGE_STATE, 0);
                VSlog.d(DexoptOptimizerPolicy.this.TAG, "ContentObserver EasyShare state: " + state);
                if (state == 5) {
                    VSlog.d(DexoptOptimizerPolicy.this.TAG, "EasyShare Finsh: state end");
                    DexoptOptimizerPolicy.this.mEasyShareFinished.set(true);
                    if (DexoptOptimizerPolicy.this.mEasyshareFinishedLatch != null) {
                        DexoptOptimizerPolicy.this.mEasyshareFinishedLatch.countDown();
                    }
                }
            }
        };
        this.mEasyShareProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy.2
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
                VSlog.d(DexoptOptimizerPolicy.this.TAG, "onProcessDied: " + packageName);
                if (DexoptOptimizerPolicy.PKGNAME_EASYSHARE.equals(packageName)) {
                    VSlog.d(DexoptOptimizerPolicy.this.TAG, "EasyShare Finsh: be killed");
                    DexoptOptimizerPolicy.this.mEasyShareFinished.set(true);
                    if (DexoptOptimizerPolicy.this.mEasyshareFinishedLatch != null) {
                        DexoptOptimizerPolicy.this.mEasyshareFinishedLatch.countDown();
                    }
                }
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            }
        };
        this.mMidNightIdleCompileAlarmListener = new AlarmManager.OnAlarmListener() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy.3
            @Override // android.app.AlarmManager.OnAlarmListener
            public void onAlarm() {
                synchronized (DexoptOptimizerPolicy.this) {
                    DexoptOptimizerPolicy.this.mMidNightCompileAlarmTime = 0L;
                    DexoptOptimizerPolicy.this.mScheduler.removeMessages(3);
                    DexoptOptimizerPolicy.this.mScheduler.sendMessage(DexoptOptimizerPolicy.this.mScheduler.obtainMessage(3));
                }
            }
        };
        this.mDexOptAlarmListener = new AlarmManager.OnAlarmListener() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy.4
            @Override // android.app.AlarmManager.OnAlarmListener
            public void onAlarm() {
                synchronized (DexoptOptimizerPolicy.this) {
                    if (DexoptOptimizerPolicy.this.mScreenState == 1 && DexoptOptimizerPolicy.this.isNeededDexOpt()) {
                        DexoptOptimizerPolicy.this.mScreenOffAlarmTime = 0L;
                        DexoptOptimizerPolicy.this.mScheduler.removeMessages(1);
                        DexoptOptimizerPolicy.this.mScheduler.sendMessage(DexoptOptimizerPolicy.this.mScheduler.obtainMessage(1));
                    }
                }
            }
        };
        this.mTimeChangedReceiver = new BroadcastReceiver() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy.5
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                String action = intent.getAction();
                if (action != null && action.equals("android.intent.action.TIMEZONE_CHANGED")) {
                    VSlog.d(DexoptOptimizerPolicy.this.TAG, "Receive time zone changed broadcast: " + intent);
                    DexoptOptimizerPolicy.this.setMidNightChargingIdleAlarm(2, null);
                }
            }
        };
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        systemReady();
        QoSManager.getInstance().registerScene(14, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(14, this);
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 4 || sceneId == 8) {
            this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onSceneStateChange$0();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSceneStateChange$0() {
        if (this.mAfterEasyShareDexOpting.get()) {
            tryKillDex2oat();
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
        if (data != null && sceneId == 14) {
            String pkgName = data.getString("pkg");
            int result = data.getInt("result", -1);
            int filter = data.getInt(QoSConstants.BUNDLE_KEY_COMPILE_FILTER, -1);
            int source = data.getInt(QoSConstants.BUNDLE_KEY_COMPILE_SOURCE, -1);
            notifyAppCompile(pkgName, result, filter, source);
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (!this.mSystemReady || !this.mEnable) {
            return;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (sNotCompiledApps != null && !sNotCompiledApps.isEmpty()) {
            pw.print("sNotCompiledApps:");
            pw.println(sNotCompiledApps);
        }
        pw.print("mAfterEasyShareDexOptThread:");
        pw.println(this.mAfterEasyShareDexOptThread);
        if (!sPriorityDexoptPackageNamesPrimary.isEmpty()) {
            pw.println(" sPriorityDexoptPackageNamesPrimary ");
            pw.println(sPriorityDexoptPackageNamesPrimary);
        }
        if (!sVerifyPackageNamesPrimary.isEmpty()) {
            pw.println(" sVerifyPackageNamesPrimary ");
            pw.println(sVerifyPackageNamesPrimary);
        }
        if (this.mScreenOffAlarmTime != 0) {
            Date date = new Date(this.mScreenOffAlarmTime);
            pw.println(" screen-off compile: ");
            pw.println(sdf.format(date));
        }
        if (this.mMidNightCompileAlarmTime != 0) {
            pw.println(" midnight_charging_idle compile: ");
            pw.println(sdf.format(Long.valueOf(this.mMidNightCompileAlarmTime)));
        }
        if (IS_DEBUG) {
            pw.println(" GPS Locating: ");
            pw.println(this.mLocating);
        }
        if (mScreenOffCompileInfo != null) {
            synchronized (mScreenOffCompileInfo) {
                int count = 0;
                Iterator<String> it = mScreenOffCompileInfo.iterator();
                while (it.hasNext()) {
                    String compileInfo = it.next();
                    count++;
                    pw.println("#:" + count + VivoWmsFoldUiUtil.COLON_SEPARATOR + compileInfo);
                }
            }
        }
        if (!mRecordLaunchAppInfoList.isEmpty()) {
            pw.println(" mRecordLaunchAppInfoList ");
            pw.println(mRecordLaunchAppInfoList);
        }
        if (!mRecordCompileFailedLaunchAppInfo.isEmpty()) {
            pw.println(" mRecordCompileFailedLaunchAppInfo ");
            pw.println(mRecordCompileFailedLaunchAppInfo);
        }
        if (!mRecordCompileExtractLaunchAppInfo.isEmpty()) {
            pw.println(" mRecordCompileExtractLaunchAppInfo ");
            pw.println(mRecordCompileExtractLaunchAppInfo);
        }
        if (!mRecordCompileVerifyLaunchAppInfo.isEmpty()) {
            pw.println(" mRecordCompileVerifyLaunchAppInfo ");
            pw.println(mRecordCompileVerifyLaunchAppInfo);
        }
    }

    public void addAppLaunchInf(String pkg, int uid, int type, int compiler, boolean isSystemApp) {
        notifyAppLaunch(compiler, pkg, isSystemApp);
        if (mRecordLaunchAppInfoList.size() > 100) {
            mRecordLaunchAppInfoList.removeLast();
        }
        mRecordLaunchAppInfoList.addFirst(pkg);
        if ((compiler == 0 || compiler == 1) && !mRecordCompileFailedLaunchAppInfo.contains(pkg)) {
            if (mRecordCompileFailedLaunchAppInfo.size() > 100) {
                mRecordCompileFailedLaunchAppInfo.removeLast();
            }
            mRecordCompileFailedLaunchAppInfo.addFirst(pkg);
        } else if (compiler == 3 && !mRecordCompileExtractLaunchAppInfo.contains(pkg)) {
            if (mRecordCompileExtractLaunchAppInfo.size() > 100) {
                mRecordCompileExtractLaunchAppInfo.removeLast();
            }
            mRecordCompileExtractLaunchAppInfo.addFirst(pkg);
        } else if (compiler == 4 && !mRecordCompileVerifyLaunchAppInfo.contains(pkg)) {
            if (mRecordCompileVerifyLaunchAppInfo.size() > 100) {
                mRecordCompileVerifyLaunchAppInfo.removeLast();
            }
            mRecordCompileVerifyLaunchAppInfo.addFirst(pkg);
        }
    }

    public boolean isAppEasyShareNotCompiled(String packageName) {
        return sNotCompiledApps != null && sNotCompiledApps.contains(packageName);
    }

    public void reportAppNeedDexOpt(String pkgName, boolean isPrior) {
        if (!this.mSystemReady || !this.mEnable || pkgName == null) {
            return;
        }
        if (IS_DEBUG) {
            VSlog.d(this.TAG, "reportAppNeedDexOpt pkgName:" + pkgName + ", isPrior:" + isPrior);
        }
        if (isPrior) {
            sPriorityDexoptPackageNamesPrimary.addIfAbsent(pkgName);
            VSlog.d(this.TAG, "Vspservice reportAppNeedDexOpt success");
        } else {
            sVerifyPackageNamesPrimary.addIfAbsent(pkgName);
        }
    }

    public void reportAppNotCompiled(String packageName) {
        VSlog.d(this.TAG, "reportAppNotCompiled: " + packageName);
        if (!this.mSystemReady || !this.mEnable || !EnableAfterEasyShareDexopt || packageName == null) {
            return;
        }
        if (sNotCompiledApps == null) {
            sNotCompiledApps = new ConcurrentLinkedDeque<>();
        }
        if (!sNotCompiledApps.contains(packageName)) {
            sNotCompiledApps.addLast(packageName);
        }
        if (this.mAfterEasyShareDexOptThread != null && this.mAfterEasyShareDexOptThread.isAlive()) {
            VSlog.d(this.TAG, "mAfterEasyShareDexOptThread is running, return");
            return;
        }
        this.mAfterEasyShareDexOptThread = new Thread(new Runnable() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$reportAppNotCompiled$1();
            }
        }, "mAfterEasyShareDexOptThread");
        VSlog.d(this.TAG, "Starting thread: mAfterEasyShareDexOptThread");
        this.mAfterEasyShareDexOptThread.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reportAppNotCompiled$1() {
        VSlog.d(this.TAG, "mAfterEasyShareDexOptThread begin");
        try {
            try {
                waitEasyShareFinsh();
                runAfterEasyShareOptimization();
            } catch (Exception e) {
                VSlog.e(this.TAG, "Error occur when dexopt after easyshare: " + e);
            }
        } finally {
            this.mAfterEasyShareDexOptThread = null;
        }
    }

    public void notifyScreenState(int state) {
        if (this.mSystemReady && this.mEnable && this.mScreenState != state) {
            this.mScreenState = state;
            if (state == 2) {
                if (this.mScreenOffOrMidnightCompileRunning.get()) {
                    tryKillDex2oat();
                }
                this.mScheduler.removeMessages(2);
                if (this.mScreenOffAlarmTime != 0) {
                    this.mScreenOffAlarmTime = 0L;
                    if (this.mAlarmManager != null) {
                        this.mAlarmManager.cancel(this.mDexOptAlarmListener);
                    }
                }
            } else if (state == 1) {
                checkAlarmForDexOpt();
            }
            if (state == 2 && this.mAfterEasyShareDexOptThread != null && this.mAfterEasyShareDexOptThread.isAlive()) {
                VSlog.i(this.TAG, "screen state change to screen_on, set canRun to false, and wait 2 minutes to continue");
                mAfterEasyShareDexOptCanRun.set(false);
                this.mScheduler.removeMessages(4);
                this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(4), 120000L);
            }
        }
    }

    public void notifyEasySharing() {
        if (this.mSystemReady && this.mEnable && getPid(PKGNAME_EASYSHARE) != -1) {
            setMidNightChargingIdleAlarm(3, null);
        }
    }

    private void waitEasyShareFinsh() throws InterruptedException {
        VSlog.d(this.TAG, "waitEasyShareFinsh...");
        this.mEasyShareFinished.set(false);
        this.mContext.getContentResolver().registerContentObserver(Uri.parse("content://com.vivo.easyshare.state/exchange"), false, this.mEasyShareStateObserver);
        try {
            ActivityManager.getService().registerVivoProcessObserverWithPkg(this.mEasyShareProcessObserver, 4, new String[]{PKGNAME_EASYSHARE});
        } catch (Exception e) {
            VSlog.e(this.TAG, "error registerProcessObserver " + e);
        }
        this.mEasyshareFinishedLatch = new CountDownLatch(1);
        while (!this.mEasyShareFinished.get()) {
            try {
                this.mEasyshareFinishedLatch.await();
            } catch (InterruptedException e2) {
                VSlog.e(this.TAG, "error waiting easyshare finish: " + e2);
            }
        }
        this.mContext.getContentResolver().unregisterContentObserver(this.mEasyShareStateObserver);
        try {
            ActivityManager.getService().unregisterVivoProcessObserver(this.mEasyShareProcessObserver);
        } catch (Exception e3) {
            VSlog.e(this.TAG, "error unregisterVivoProcessObserver " + e3);
        }
    }

    private void runAfterEasyShareOptimization() throws InterruptedException {
        if (sNotCompiledApps == null) {
            return;
        }
        QoSManager.getInstance().registerScene(4, this);
        QoSManager.getInstance().registerScene(8, this);
        List<String> sucApps = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            String app = sNotCompiledApps.pollFirst();
            if (app == null) {
                break;
            }
            while (stopAfterEasyShareOptimizations()) {
                try {
                    Thread.sleep(120000L);
                } catch (Exception e) {
                    VSlog.w(this.TAG, "Exception occur when sleep: " + e);
                }
            }
            VSlog.d(this.TAG, "start dexopt app: " + app);
            this.mAfterEasyShareDexOpting.set(true);
            QoSInjectorImpl.getInstance().notifyDex2oatScene(8192, true);
            int dexoptResult = DexOptHelper.dexoptPackageWithArtService(app, CompileScene.ReasonMapping.REASON_DEXOPT_AFTER_EASY_SHARE, "verify", (CancellationSignal) null);
            if (dexoptResult == 20) {
                sucApps.add(app);
            }
            QoSInjectorImpl.getInstance().notifyDex2oatScene(8192, false);
            this.mAfterEasyShareDexOpting.set(false);
        }
        sNotCompiledApps.removeAll(sucApps);
        QoSManager.getInstance().unRegisterScene(4, this);
        QoSManager.getInstance().unRegisterScene(8, this);
    }

    private boolean isEasyShareRunning() {
        int state = Settings.Global.getInt(this.mContext.getContentResolver(), EASY_SHARE_EXCHANGE_STATE, 0);
        VSlog.d(this.TAG, "ContentObserver EasyShare state: " + state);
        return (state == 5 || state == 0) ? false : true;
    }

    private boolean stopAfterEasyShareOptimizations() {
        VSlog.d(this.TAG, "mScreenState=" + this.mScreenState + "isPowered=" + isPowered());
        if (!mAfterEasyShareDexOptCanRun.get()) {
            VSlog.d(this.TAG, "Pause dexopt after easyshare for canRun is false");
            return true;
        }
        if (this.mScreenState == 1 && !isPowered()) {
            VSlog.d(this.TAG, "Pause dexopt after easyshare for screen off and not charge");
            return true;
        }
        int batteryLvl = getBatteryLevel();
        if (batteryLvl < 20) {
            VSlog.d(this.TAG, "Pause dexopt after easyshare for battery level is too low: " + batteryLvl);
            return true;
        }
        int temp = FtDeviceInfo.getBoardTempure();
        if (temp >= 42) {
            VSlog.d(this.TAG, "Pause dexopt after easyshare for temperature is too high: " + temp);
            return true;
        }
        if (this.mScreenOffOrMidnightDexOptRunning.get()) {
            VSlog.d(this.TAG, "Pause dexopt after easyshare for other dexopt is running");
            return true;
        }
        if (SceneStateManager.getInstance().hasState(4) || SceneStateManager.getInstance().hasState(8)) {
            VSlog.d(this.TAG, "Pause dexopt after easyshare for high concurrency scene");
            return true;
        }
        if (isEasyShareRunning()) {
            VSlog.d(this.TAG, "Pause dexopt after easyshare for another easyshare is running");
            return true;
        }
        return false;
    }

    private void systemReady() {
        this.mArtManagerInternal = (ArtManagerInternal) LocalServices.getService(ArtManagerInternal.class);
        this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        this.mActivityManagerService = ServiceManager.getService(VivoFirewall.TYPE_ACTIVITY);
        this.mIPackageManager = AppGlobals.getPackageManager();
        this.mAlarmManager = (AlarmManager) this.mContext.getSystemService("alarm");
        this.mLocationManager = (LocationManager) this.mContext.getSystemService("location");
        this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
        IntentFilter timeZoneChangeIntentFilter = new IntentFilter();
        timeZoneChangeIntentFilter.addAction("android.intent.action.TIMEZONE_CHANGED");
        this.mContext.registerReceiver(this.mTimeChangedReceiver, timeZoneChangeIntentFilter, 2);
        setMidNightChargingIdleAlarm(2, null);
        this.mSystemReady = true;
    }

    private void notifyAppCompile(String pkgname, int result, int filter, int source) {
        if (!this.mSystemReady || !this.mEnable) {
            return;
        }
        switch (result) {
            case -1:
                if ((filter == 0 || filter == 1 || filter == 3 || filter == 12) && !sPriorityDexoptPackageNamesPrimary.contains(pkgname)) {
                    sPriorityDexoptPackageNamesPrimary.add(pkgname);
                    break;
                }
                break;
            case 1:
                if (sNotCompiledApps != null) {
                    sNotCompiledApps.remove(pkgname);
                }
                sPriorityDexoptPackageNamesPrimary.remove(pkgname);
                removePkgInOtherFilter(filter, pkgname);
                break;
        }
        if (source == 3) {
            synchronized (mAbortMap) {
                mAbortMap.remove(pkgname);
            }
        }
        if (source == 9) {
            setMidNightChargingIdleAlarm(9, null);
        }
        if (IS_DEBUG) {
            VSlog.d(this.TAG, "collectPriorityCompilePackage(): pkgname: " + pkgname + " result: " + result + " compiler filter: " + filter + " source " + source);
        }
    }

    private void notifyAppLaunch(int compiler, String pkg, boolean systemapp) {
        if (!this.mSystemReady || !this.mEnable) {
            return;
        }
        if (compiler == 0 || compiler == 1 || compiler == 3 || compiler == 12) {
            sPriorityDexoptPackageNamesPrimary.addIfAbsent(pkg);
            return;
        }
        AppLaunchInformation launchInfo = new AppLaunchInformation(pkg, systemapp, compiler);
        HashMap<String, AppLaunchInformation> compileMap = mAppLaunchInformation.get(compiler);
        if (compileMap == null) {
            HashMap<String, AppLaunchInformation> tempmap = new HashMap<>();
            tempmap.put(pkg, launchInfo);
            mAppLaunchInformation.append(compiler, tempmap);
            VSlog.d(this.TAG, "notifyAppLaunch tempmap =" + tempmap);
        } else {
            AppLaunchInformation tempInformation = compileMap.get(pkg);
            if (tempInformation == null) {
                compileMap.put(pkg, launchInfo);
                VSlog.d(this.TAG, "notifyAppLaunch launchInfo =" + launchInfo);
            } else {
                tempInformation.mCounts++;
            }
        }
        removePkgInOtherFilter(compiler, pkg);
        if (IS_DEBUG) {
            int s = mAppLaunchInformation.size();
            for (int i = 0; i < s; i++) {
                HashMap<String, AppLaunchInformation> map = mAppLaunchInformation.valueAt(i);
                if (map != null) {
                    VSlog.d(this.TAG, "mAppLaunchInformation: " + map);
                }
            }
        }
        synchronized (mAppLaunchInformation) {
            ArrayList<AppLaunchInformation> launchList = new ArrayList<>();
            int size = mAppLaunchInformation.size();
            for (int i2 = 0; i2 < size; i2++) {
                HashMap<String, AppLaunchInformation> appLaunchMap = mAppLaunchInformation.valueAt(i2);
                if (appLaunchMap != null) {
                    for (Map.Entry<String, AppLaunchInformation> entry : appLaunchMap.entrySet()) {
                        AppLaunchInformation tempInfo = entry.getValue();
                        launchList.add(tempInfo);
                    }
                    Collections.sort(launchList);
                }
            }
            Iterator<AppLaunchInformation> it = launchList.iterator();
            while (it.hasNext()) {
                AppLaunchInformation info = it.next();
                sVerifyPackageNamesPrimary.remove(info.mPackageName);
            }
            Predicate<AppLaunchInformation> removeIfNoNeedDexopt = new Predicate() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy$$ExternalSyntheticLambda4
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return DexoptOptimizerPolicy.lambda$notifyAppLaunch$2((DexoptOptimizerPolicy.AppLaunchInformation) obj);
                }
            };
            launchList.removeIf(removeIfNoNeedDexopt);
            Iterator<AppLaunchInformation> it2 = launchList.iterator();
            while (it2.hasNext()) {
                AppLaunchInformation info2 = it2.next();
                sVerifyPackageNamesPrimary.add(info2.mPackageName);
            }
            VSlog.d(this.TAG, "sVerifyPackageNamesPrimary =" + sVerifyPackageNamesPrimary);
        }
    }

    static /* synthetic */ boolean lambda$notifyAppLaunch$2(AppLaunchInformation info) {
        return info.mCompiler != 4;
    }

    private void removePkgInOtherFilter(int compiler, String pkg) {
        int size = mAppLaunchInformation.size();
        for (int i = 0; i < size && i != mAppLaunchInformation.indexOfKey(compiler); i++) {
            HashMap<String, AppLaunchInformation> otherCompileMap = mAppLaunchInformation.valueAt(i);
            if (otherCompileMap != null) {
                otherCompileMap.remove(pkg);
            }
        }
        if (compiler != 4) {
            sVerifyPackageNamesPrimary.remove(pkg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isNeededDexOpt() {
        return (sPriorityDexoptPackageNamesPrimary.isEmpty() && sVerifyPackageNamesPrimary.isEmpty()) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkAlarmForDexOpt() {
        if (this.mScreenState != 1 || !isNeededDexOpt() || !isPowered()) {
            return;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(System.currentTimeMillis());
        long now = cal.getTimeInMillis();
        this.mScreenOffAlarmTime = alarmScreenOffStartDexOptTime + now;
        int alarmType = (IS_DEBUG || !sPriorityDexoptPackageNamesPrimary.isEmpty()) ? 2 : 3;
        if (this.mAlarmManager != null) {
            this.mAlarmManager.set(alarmType, SystemClock.elapsedRealtime() + alarmScreenOffStartDexOptTime, "screen-off-dex-opt", this.mDexOptAlarmListener, BackgroundThread.getHandler());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkForScreenOffDexOpt() {
        if (!this.mEnable || this.mScreenState == 2 || !isNeededDexOpt() || this.mScreenOffOrMidnightDexOptRunning.get() || isDexOpting() || SystemProperties.getBoolean("persist.vivo.idledexopt.disable", false)) {
            if (IS_DEBUG) {
                VSlog.d(this.TAG, "Return for not enable or screen on or no neededDexOpt or other dexopt running");
            }
        } else {
            this.mScreenOffOrMidnightDexOptRunning.set(true);
            sDexoptExecutor.execute(new Runnable() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$checkForScreenOffDexOpt$3();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:70:0x01d6  */
    /* JADX WARN: Removed duplicated region for block: B:71:0x01d8  */
    /* JADX WARN: Removed duplicated region for block: B:76:0x01f5  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public /* synthetic */ void lambda$checkForScreenOffDexOpt$3() throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 527
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy.lambda$checkForScreenOffDexOpt$3():void");
    }

    public void aiSortPackages(List<String> pkgs) throws InterruptedException {
        if (pkgs == null) {
            return;
        }
        List<String> aiTopPkgs = getAiTopPkgs(200);
        List<String> topPkgs = (aiTopPkgs == null || aiTopPkgs.isEmpty()) ? sDefaultTopApps : aiTopPkgs;
        List<String> topPkgsInPkgs = new ArrayList<>();
        for (String topPkg : topPkgs) {
            if (pkgs.contains(topPkg)) {
                topPkgsInPkgs.add(topPkg);
            }
        }
        pkgs.removeAll(topPkgsInPkgs);
        pkgs.addAll(0, topPkgsInPkgs);
        if (IS_DEBUG) {
            VSlog.d(this.TAG, "Top pkgs: " + topPkgs);
            VSlog.d(this.TAG, "Sorted pkgs: " + pkgs);
        }
    }

    public List<String> getAiTopPkgs(int n) throws InterruptedException {
        if (this.mAppTopUsageManager == null) {
            final CountDownLatch appTopUsageManagerConnectLatch = new CountDownLatch(1);
            Intent intent = new Intent();
            intent.setAction("com.vivo.appstatistic.AppTopUsageService");
            intent.setPackage("com.vivo.abe");
            if (this.mContext != null) {
                this.mContext.bindServiceAsUser(intent, new ServiceConnection() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy.6
                    @Override // android.content.ServiceConnection
                    public void onServiceDisconnected(ComponentName name) {
                        DexoptOptimizerPolicy.this.mAppTopUsageManager = null;
                        VSlog.d(DexoptOptimizerPolicy.this.TAG, "AppTopUsageManager service disconnected.");
                    }

                    @Override // android.content.ServiceConnection
                    public void onServiceConnected(ComponentName name, IBinder service) {
                        VSlog.d(DexoptOptimizerPolicy.this.TAG, "AppTopUsageManager service connected.");
                        DexoptOptimizerPolicy.this.mAppTopUsageManager = IAppTopUsageManager.Stub.asInterface(service);
                        appTopUsageManagerConnectLatch.countDown();
                    }
                }, 1, UserHandle.CURRENT);
                try {
                    appTopUsageManagerConnectLatch.await(2L, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    VSlog.e(this.TAG, "Interrupted while waiting for connecting to AppTopUsageManager: " + e.getMessage());
                }
            }
        }
        if (this.mAppTopUsageManager == null) {
            return null;
        }
        try {
            List<String> aiTopPkgs = this.mAppTopUsageManager.getTopFgTimeList(n);
            return aiTopPkgs;
        } catch (Exception e2) {
            VSlog.e(this.TAG, "Error occured while getting top fg usage apps: " + e2.getMessage());
            return null;
        }
    }

    private int abortScreenOffDexOpt(String pkg, boolean priority, int batteryLevelThreshold, int batteryLevelPoweredThreshold, int boardTempThreshold, int boardTempPoweredThreshold, int batteryUsedThreshold) {
        this.mScreenOffCompilePackageName = pkg;
        beginNetSpeed();
        if (this.mScreenState == 2) {
            VSlog.d(this.TAG, "Return! Don't compile For screen on.");
            return 31;
        }
        this.mInSleepMode = inSleepMode();
        if (this.mInSleepMode) {
            VSlog.d(this.TAG, "Return! Don't compile For sleep mode.");
            return 30;
        }
        this.mScreenOffDexoptCurrentBatteryLevel = getBatteryLevel();
        this.mIsScreenOffPowered = isPowered();
        this.mScreenOffCompileBoardTemp = FtDeviceInfo.getBoardTempure();
        if (!this.mIsScreenOffPowered) {
            VSlog.d(this.TAG, "Return! Don't compile For not charging.");
            return 21;
        }
        if (isMidNight()) {
            if (this.mScreenOffDexoptCurrentBatteryLevel < 20) {
                VSlog.d(this.TAG, "Wait a monent! For battery is charging and level is " + this.mScreenOffDexoptCurrentBatteryLevel);
                return 20;
            }
            if (this.mScreenOffCompileBoardTemp >= 42) {
                VSlog.d(this.TAG, "Wait a monent! For board temp is " + this.mScreenOffCompileBoardTemp);
                return 10;
            }
        } else {
            if (this.mScreenOffDexoptCurrentBatteryLevel < 50) {
                VSlog.d(this.TAG, "Wait a monent! For battery is charging and level is " + this.mScreenOffDexoptCurrentBatteryLevel);
                return 20;
            }
            if (this.mScreenOffDexoptCurrentBatteryLevel < 60) {
                if (this.mScreenOffCompileBoardTemp >= 38) {
                    VSlog.d(this.TAG, "Wait a monent! For board temp is " + this.mScreenOffCompileBoardTemp);
                    return 10;
                }
            } else if (this.mScreenOffCompileBoardTemp >= 39) {
                VSlog.d(this.TAG, "Wait a monent! For board temp is " + this.mScreenOffCompileBoardTemp);
                return 10;
            }
        }
        if (!this.mIsScreenOffPowered && this.mScreenOffDexoptCurrentBatteryLevel > 95) {
            VSlog.d(this.TAG, "Return! Don't compile For battery over 95% and no charge.");
            return 21;
        }
        this.mScreenOffCompileUsedBattery = this.mStartCompileBatteryLevel - this.mScreenOffDexoptCurrentBatteryLevel;
        if (this.mScreenOffCompileUsedBattery >= batteryUsedThreshold) {
            VSlog.d(this.TAG, "Return! Don't compile For dexopt used battery over threshold.");
            return 22;
        }
        this.mIsScreenOffAudioOn = isAudioOn();
        if (this.mIsScreenOffAudioOn) {
            VSlog.d(this.TAG, "Return! Don't compile For audio is running on screen off.");
            return 30;
        }
        this.mIsSharing = isEasyShareRunning();
        if (this.mIsSharing) {
            VSlog.d(this.TAG, "Return! Don't compile For sharing is running on screen off.");
            return 30;
        }
        this.mIsDexOpting = isDexOpting();
        if (this.mIsDexOpting) {
            VSlog.d(this.TAG, "Return! Don't compile For dexOpt is running on screen off.");
            return 32;
        }
        this.mIsScreenOffDownLoading = isDownloading();
        if (this.mIsScreenOffDownLoading) {
            VSlog.d(this.TAG, "Return! Don't compile For downloading is running on screen off.");
            return 30;
        }
        return 0;
    }

    private void reportDexOptEnd(boolean done, int dexoptScene, boolean isForPrimaryDex, int numAll, int numDexOpt, int abortReason, int bbl, int bbt) {
        int ebl = this.mBatteryManagerInternal.getBatteryLevel();
        int ebt = FtDeviceInfo.getBoardTempure();
        QoSInjectorImpl.getInstance().reportDexOptEnd(done, dexoptScene, isForPrimaryDex, numAll, numDexOpt, abortReason, bbl, ebl, bbt, ebt);
    }

    private void runDexOpt(ArrayList<String> toDelete, String pkg, boolean verify) {
        boolean result;
        QoSInjectorImpl.getInstance().notifyDex2oatScene(256, true);
        addScreenOffCompileListRecord(verify, true);
        synchronized (this) {
            this.mCancellationSignal = new CancellationSignal();
        }
        int dexoptResult = DexOptHelper.dexoptPackageWithArtService(pkg, CompileScene.ReasonMapping.REASON_SCREEN_OFF, "speed-profile", this.mCancellationSignal);
        synchronized (this) {
            this.mCancellationSignal.setOnCancelListener(null);
            this.mCancellationSignal = null;
        }
        if (dexoptResult != 20) {
            result = false;
        } else {
            result = true;
        }
        if (result) {
            toDelete.add(pkg);
        } else {
            synchronized (mAbortMap) {
                if (mAbortMap.containsKey(pkg)) {
                    mAbortMap.put(pkg, Integer.valueOf(mAbortMap.get(pkg).intValue() + 1));
                } else {
                    mAbortMap.put(pkg, 1);
                }
            }
        }
        QoSInjectorImpl.getInstance().notifyDex2oatScene(256, false);
        VSlog.d(this.TAG, "runDexOpt: pkg =" + pkg + "; result =" + result + "; toDelete =" + toDelete);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setMidNightChargingIdleAlarm(int i, List<String> list) {
        if (this.mEnable) {
            this.midnightDexoptCount = 0;
            this.mMidNightChargingIdlePkgs = list;
            if (this.mMidNightCompileAlarmTime != 0 && this.mAlarmManager != null) {
                this.mAlarmManager.cancel(this.mMidNightIdleCompileAlarmListener);
            }
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(System.currentTimeMillis());
            calendar.set(11, 2);
            calendar.set(12, 0);
            calendar.set(13, 0);
            calendar.add(5, 1);
            this.mMidNightCompileAlarmTime = calendar.getTimeInMillis();
            if (i == 9 && (list == null || list.size() == 0)) {
                this.mMidNightCompileAlarmTime += alarmMidnightIdleCompileIntervalInMillis;
            }
            int i2 = !IS_DEBUG ? 1 : 0;
            if (this.mAlarmManager != null) {
                this.mAlarmManager.set(i2, this.mMidNightCompileAlarmTime, "midnight-dex-opt", this.mMidNightIdleCompileAlarmListener, BackgroundThread.getHandler());
                VSlog.d(this.TAG, "mAlarmManager successfully set alarm");
            } else {
                this.mMidNightCompileAlarmTime = 0L;
                VSlog.d(this.TAG, "mAlarmManager is null can not set alarm");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkForMidnightChargingIdleCompile() {
        if (!this.mEnable || this.mScreenOffOrMidnightDexOptRunning.get() || isDexOpting() || SystemProperties.getBoolean("persist.vivo.idledexopt.disable", false)) {
            return;
        }
        this.mScreenOffOrMidnightDexOptRunning.set(true);
        sDexoptExecutor.execute(new Runnable() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$checkForMidnightChargingIdleCompile$4();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$checkForMidnightChargingIdleCompile$4() {
        if (isPowered() && !inSleepMode()) {
            int i = this.midnightDexoptCount;
            this.midnightDexoptCount = i + 1;
            if (i < 3) {
                int batteryLevel = getBatteryLevel();
                if (isMidNight() && (this.mScreenState == 2 || batteryLevel < 30 || FtDeviceInfo.getBoardTempure() > 40)) {
                    VSlog.d(this.TAG, "checkForMidnightChargingIdleCompile: mScreenState =" + this.mScreenState + "; batteryLevel =" + batteryLevel + "; board temp =" + FtDeviceInfo.getBoardTempure());
                    this.mScheduler.removeMessages(3);
                    this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(3), WAIT_FOR_MIDNIGHT_CHECK_IDLE_COMPIEL_TIME);
                    this.mScreenOffOrMidnightDexOptRunning.set(false);
                    return;
                }
                if (this.mScreenState == 1 && isMidNight()) {
                    VSlog.d(this.TAG, "checkForMidnightChargingIdleCompile run idle opt pkgs: " + this.mMidNightChargingIdlePkgs);
                    this.mScreenOffOrMidnightCompileRunning.set(true);
                    DexOptHelper.scheduleBackgroundDexoptJob();
                    this.mScreenOffOrMidnightCompileRunning.set(false);
                }
            }
        }
        setMidNightChargingIdleAlarm(9, null);
        this.mScreenOffOrMidnightDexOptRunning.set(false);
    }

    private boolean abortBackgroundDexoptJob() {
        if (this.mScreenState == 2) {
            VSlog.w(this.TAG, "Aborting background dex opt job due to screen on");
            return true;
        }
        if (isPowered()) {
            VSlog.w(this.TAG, "Aborting background dex opt job due to not charging!");
            return true;
        }
        int temperature = FtDeviceInfo.getBoardTempure();
        if (temperature >= 40) {
            VSlog.w(this.TAG, "Aborting background dex opt job due to device hot: " + temperature);
            return true;
        }
        int batteryLevel = getBatteryLevel();
        if (isMidNight()) {
            if (batteryLevel < 20) {
                VSlog.w(this.TAG, "Aborting background dex opt job due to low battery: " + batteryLevel);
                return true;
            }
            return false;
        }
        if (batteryLevel < 80) {
            VSlog.w(this.TAG, "Aborting background dex opt job due to low battery: " + batteryLevel);
            return true;
        }
        return false;
    }

    private boolean isPowered() {
        if (this.mBatteryManagerInternal == null) {
            this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        }
        return this.mBatteryManagerInternal.isPowered(15);
    }

    private int getBatteryLevel() {
        if (this.mBatteryManagerInternal == null) {
            this.mBatteryManagerInternal = (BatteryManagerInternal) LocalServices.getService(BatteryManagerInternal.class);
        }
        return this.mBatteryManagerInternal.getBatteryLevel();
    }

    private boolean isMidNight() {
        int hour = Calendar.getInstance().get(11);
        return hour >= 0 && hour < 5;
    }

    private int getPid(String processName) {
        if (processName != null) {
            List<ActivityManager.RunningAppProcessInfo> list = this.mActivityManagerService.getRunningAppProcesses();
            for (ActivityManager.RunningAppProcessInfo rai : list) {
                if (processName.equals(rai.processName)) {
                    return rai.pid;
                }
            }
            return -1;
        }
        return -1;
    }

    private void tryKillDex2oat() {
        synchronized (this) {
            if (this.mCancellationSignal != null) {
                this.mCancellationSignal.cancel();
            } else {
                if (this.mKillDex2oatThread != null && this.mKillDex2oatThread.getState() != Thread.State.TERMINATED) {
                    return;
                }
                this.mKillDex2oatThread = new Thread(new Runnable() { // from class: com.vivo.services.qos.policy.list.DexoptOptimizerPolicy$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() throws InterruptedException {
                        this.f$0.lambda$tryKillDex2oat$5();
                    }
                });
                this.mKillDex2oatThread.setPriority(10);
                this.mKillDex2oatThread.start();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$tryKillDex2oat$5() throws InterruptedException {
        tryKillDex2oatInternal();
        try {
            Thread.sleep(1000L);
        } catch (InterruptedException e) {
        }
        tryKillDex2oatInternal();
    }

    private void tryKillDex2oatInternal() {
        int[] pids = Process.getPidsForCommands(PIDS_OF_INTREST);
        if (pids == null) {
            VSlog.d(this.TAG, "can't get dex2oat pid!");
            return;
        }
        String[] cmdlines = new String[pids.length];
        int installd_idx = -1;
        for (int i = 0; i < pids.length; i++) {
            cmdlines[i] = readCmdlineFromProcfs(pids[i]);
            if (cmdlines[i].equals(PIDS_OF_INTREST[0])) {
                installd_idx = i;
            }
        }
        if (installd_idx == -1) {
            return;
        }
        for (int i2 = 0; i2 < pids.length; i2++) {
            if (i2 != installd_idx && checkIsDex2oat(pids[i2], cmdlines[i2], pids[installd_idx])) {
                VSlog.d(this.TAG, "kill dex2oat,pid " + pids[i2] + " cmdline is " + cmdlines[i2]);
                Process.killProcess(pids[i2]);
            }
        }
    }

    private static String readCmdlineFromProcfs(int pid) {
        String[] cmdline = new String[1];
        if (!Process.readProcFile("/proc/" + pid + "/cmdline", CMDLINE_OUT, cmdline, null, null)) {
            return "";
        }
        return cmdline[0];
    }

    private boolean checkIsDex2oat(int pid, String cmdline, int installdPid) {
        if (pid == installdPid) {
            return false;
        }
        int ppid = Process.getParentPid(pid);
        if (ppid != installdPid) {
            return false;
        }
        return cmdline.contains("dex2oat");
    }

    private boolean checkIsDex2oat(int pid) {
        BufferedReader reader = null;
        String path = String.format("/proc/%d/comm", Integer.valueOf(pid));
        File file = new File(path);
        if (!file.exists()) {
            return false;
        }
        try {
            reader = new BufferedReader(new FileReader(path), 16);
            String line = reader.readLine();
            if (line != null) {
                if (line.contains("dex2oat")) {
                    IoUtils.closeQuietly(reader);
                    return true;
                }
            }
        } catch (Exception e) {
        } catch (Throwable th) {
            IoUtils.closeQuietly(reader);
            throw th;
        }
        IoUtils.closeQuietly(reader);
        return false;
    }

    private boolean isDexOpting() {
        int[] pids = Process.getPidsForCommands(PIDS_OF_INTREST);
        if (pids == null) {
            VSlog.d(this.TAG, "can't get dex2oat pid!");
            return false;
        }
        String[] cmdlines = new String[pids.length];
        int installd_idx = -1;
        for (int i = 0; i < pids.length; i++) {
            cmdlines[i] = readCmdlineFromProcfs(pids[i]);
            if (cmdlines[i].equals(PIDS_OF_INTREST[0])) {
                installd_idx = i;
            }
        }
        if (installd_idx == -1) {
            return false;
        }
        for (int i2 = 0; i2 < pids.length; i2++) {
            if (i2 != installd_idx && checkIsDex2oat(pids[i2], cmdlines[i2], pids[installd_idx])) {
                return true;
            }
        }
        return false;
    }

    private boolean inSleepMode() {
        return Settings.System.getInt(this.mContext.getContentResolver(), TouchScreenService.PEM_IN_SLEEPMODE, 0) != 0;
    }

    private boolean isAudioOn() {
        if (this.mAudioManager == null) {
            this.mAudioManager = (AudioManager) this.mContext.getSystemService("audio");
        }
        int audioMode = this.mAudioManager.getMode();
        boolean z = true;
        if (!this.mAudioManager.isMusicActive() && audioMode != 1 && audioMode != 2 && audioMode != 3) {
            z = false;
        }
        boolean isAudioOn = z;
        if (IS_DEBUG && isAudioOn) {
            VSlog.d(this.TAG, "audio mode =" + audioMode);
        }
        return isAudioOn;
    }

    private boolean isDownloading() {
        long endNetBytes = TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes();
        long endNetTime = SystemClock.elapsedRealtime();
        if (endNetTime <= this.mNetBeginTime) {
            return false;
        }
        long speedKb = (long) ((endNetBytes - this.mNetBeginBytes) / (((endNetTime - this.mNetBeginTime) / 1000.0f) * 1024.0f));
        VSlog.d(this.TAG, "isDownloading: speedKb =" + speedKb);
        return speedKb > 100;
    }

    private void beginNetSpeed() {
        this.mNetBeginBytes = TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes();
        this.mNetBeginTime = SystemClock.elapsedRealtime();
    }

    public static class AppLaunchInformation implements Comparable<AppLaunchInformation> {
        private final int mCompiler;
        private int mCounts = 1;
        private final String mPackageName;
        private final boolean mSystemApp;

        public AppLaunchInformation(String pkg, boolean systemapp, int compiler) {
            this.mPackageName = pkg;
            this.mSystemApp = systemapp;
            this.mCompiler = compiler;
        }

        @Override // java.lang.Comparable
        public int compareTo(AppLaunchInformation o) {
            return Integer.compare(o.mCounts, this.mCounts);
        }

        public String toString() {
            return "LaunchInfo{" + this.mPackageName + ", c=" + this.mCounts + ", f=" + this.mCompiler + ", s=" + this.mSystemApp + "}";
        }
    }

    public void dump(PrintWriter pw) {
        if (!this.mSystemReady || !this.mEnable) {
            return;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        if (!sPriorityDexoptPackageNamesPrimary.isEmpty()) {
            pw.println(" sPriorityDexoptPackageNamesPrimary ");
            pw.println(sPriorityDexoptPackageNamesPrimary);
        }
        if (!sVerifyPackageNamesPrimary.isEmpty()) {
            pw.println(" sVerifyPackageNamesPrimary ");
            pw.println(sVerifyPackageNamesPrimary);
        }
        if (this.mScreenOffAlarmTime != 0) {
            Date date = new Date(this.mScreenOffAlarmTime);
            pw.println(" screen-off compile: ");
            pw.println(sdf.format(date));
        }
        if (this.mMidNightCompileAlarmTime != 0) {
            pw.println(" midnight_charging_idle compile: ");
            pw.println(sdf.format(Long.valueOf(this.mMidNightCompileAlarmTime)));
        }
        if (IS_DEBUG) {
            pw.println(" GPS Locating: ");
            pw.println(this.mLocating);
        }
        if (mScreenOffCompileInfo != null) {
            synchronized (mScreenOffCompileInfo) {
                int count = 0;
                Iterator<String> it = mScreenOffCompileInfo.iterator();
                while (it.hasNext()) {
                    String compileInfo = it.next();
                    count++;
                    pw.println("#:" + count + VivoWmsFoldUiUtil.COLON_SEPARATOR + compileInfo);
                }
            }
        }
    }

    private void addScreenOffCompileListRecord(boolean verify, boolean result) {
        StringBuilder builder = new StringBuilder();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        builder.append(sdf.format(Long.valueOf(System.currentTimeMillis())));
        builder.append(" ");
        builder.append(result ? "Compile " : "Not Compile ");
        builder.append(" ");
        builder.append(this.mScreenOffCompilePackageName);
        builder.append(" Screen State: ");
        builder.append(this.mScreenState);
        builder.append(" Start Dexopt Battery Level: ");
        builder.append(this.mStartCompileBatteryLevel);
        builder.append(" Current Battery Level: ");
        builder.append(this.mScreenOffDexoptCurrentBatteryLevel);
        builder.append(" Powered: ");
        builder.append(this.mIsScreenOffPowered);
        builder.append(" Compile Used Battery: ");
        builder.append(this.mScreenOffCompileUsedBattery);
        builder.append(" Board Temp: ");
        builder.append(this.mScreenOffCompileBoardTemp);
        if (verify) {
            builder.append(" Last-verify-compile time: ");
            builder.append(sdf.format(Long.valueOf(this.mLastScreenOffVerifyPackageCompileTime)));
            builder.append(" last-verify-compile duration time: ");
            builder.append(this.mDurationSinceLastScreenOffVerifyCompileTimeMillis);
        }
        builder.append(" Device working state { ");
        builder.append(" Audio on: ");
        builder.append(this.mIsScreenOffAudioOn);
        builder.append(" DownLoading: ");
        builder.append(this.mIsScreenOffDownLoading);
        builder.append(" Sharing: ");
        builder.append(this.mIsSharing);
        builder.append(" Dexopting: ");
        builder.append(this.mIsDexOpting);
        builder.append(" Locating: ");
        builder.append(this.mLocating);
        builder.append(" Sleeping: ");
        builder.append(this.mInSleepMode);
        builder.append("}");
        synchronized (mScreenOffCompileInfo) {
            if (mScreenOffCompileInfo.size() > SCREEN_OFF_COMPILE_INFO_MAX_SIZE) {
                mScreenOffCompileInfo.removeLast();
            }
            mScreenOffCompileInfo.addFirst(builder.toString());
        }
        this.mScreenOffCompilePackageName = null;
        this.mScreenOffDexoptCurrentBatteryLevel = 0;
        this.mIsScreenOffPowered = false;
        this.mScreenOffCompileUsedBattery = 0;
        this.mScreenOffCompileBoardTemp = 0;
        this.mIsScreenOffAudioOn = false;
        this.mIsScreenOffDownLoading = false;
        this.mIsSharing = false;
        this.mIsDexOpting = false;
        this.mLocating = false;
        this.mInSleepMode = false;
    }

    private class H extends Handler {
        private static final int MSG_COMPILE_DEX_OPT = 1;
        private static final int MSG_COMPILE_WAIT_FOR_CHECK = 2;
        private static final int MSG_DEXOPT_AFTER_EASYSHARE_WAIT_FOR_START = 4;
        private static final int MSG_MIDNIGHT_CHARGING_IDLE = 3;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (DexoptOptimizerPolicy.this.mEnable) {
                switch (msg.what) {
                    case 1:
                        DexoptOptimizerPolicy.this.checkForScreenOffDexOpt();
                        break;
                    case 2:
                        DexoptOptimizerPolicy.this.checkAlarmForDexOpt();
                        break;
                    case 3:
                        DexoptOptimizerPolicy.this.checkForMidnightChargingIdleCompile();
                        break;
                    case 4:
                        DexoptOptimizerPolicy.mAfterEasyShareDexOptCanRun.set(true);
                        if (DexoptOptimizerPolicy.this.mAfterEasyShareDexOptThread != null && DexoptOptimizerPolicy.this.mAfterEasyShareDexOptThread.getState() == Thread.State.TIMED_WAITING) {
                            VSlog.i(DexoptOptimizerPolicy.this.TAG, "dexopt_after_easyshare thread is sleeping, interrupt it");
                            DexoptOptimizerPolicy.this.mAfterEasyShareDexOptThread.interrupt();
                            break;
                        }
                        break;
                }
            }
        }
    }
}
