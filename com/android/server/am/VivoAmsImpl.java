package com.android.server.am;

import android.app.ActivityManager;
import android.app.ActivityManagerInternal;
import android.app.AppGlobals;
import android.app.ApplicationErrorReport;
import android.app.ContentProviderHolder;
import android.app.IApplicationThread;
import android.app.admin.DevicePolicyManager;
import android.app.anr.ANRManager;
import android.content.AttributionSource;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.IPackageManager;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.UserInfo;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Debug;
import android.os.FileUtils;
import android.os.Handler;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.Trace;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.FtDeviceInfo;
import android.util.Slog;
import android.util.SparseArray;
import android.util.VivoMwUtils;
import com.android.internal.os.IVivoRuntimeInit;
import com.android.internal.os.TransferPipe;
import com.android.server.AlarmManagerInternal;
import com.android.server.LocalServices;
import com.android.server.UnifiedConfigThread;
import com.android.server.VivoFrameworkLockMonitor;
import com.android.server.VivoJniUtils;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.anr.ANRManagerInternal;
import com.android.server.am.anr.ANRManagerService;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.am.firewall.VivoFirewallUtils;
import com.android.server.am.firewall.VivoJumpPromptController;
import com.android.server.am.frozen.FrozenInjectorImpl;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.android.server.input.InputManagerService;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.pm.pkg.AndroidPackage;
import com.android.server.policy.InputExceptionReport;
import com.android.server.uri.UriGrantsManagerService;
import com.android.server.wm.ActivityTaskManagerDebugConfig;
import com.android.server.wm.VCD_FF_1;
import com.android.server.wm.VivoCastManagerPolicy;
import com.android.server.wm.VivoCloneAppManagerServiceImpl;
import com.android.server.wm.VivoMultiLandsWindowService;
import com.android.server.wm.VivoMultiWindowConfig;
import com.android.server.wm.VivoWechatScanImpl;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowManagerService;
import com.vivo.VivoSystemFrameworkFactory;
import com.vivo.common.VivoCloudData;
import com.vivo.common.doubleinstance.DoubleInstanceConfig;
import com.vivo.common.utils.VLog;
import com.vivo.framework.vperf.VPerfControl;
import com.vivo.gamewatch.common.GameWatchManager;
import com.vivo.services.aod.Constants;
import com.vivo.services.autorecover.ProcessInfoLite;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.game.GameInjectorImpl;
import com.vivo.services.ods.OdsZygoteSecondary;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.qos.config.QoSConfigConstants;
import com.vivo.services.qos.event.VBoostEventConstants;
import com.vivo.services.qos.policy.PolicyConstants;
import com.vivo.services.rms.RMAms;
import com.vivo.services.rms.RmsInjectorImpl;
import com.vivo.services.rms.VspaConfigs;
import com.vivo.services.rms.sdk.RmsSceneType;
import com.vivo.services.rms.sp.SpManagerImpl;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.touchscreen.touchvcd.VtsVcdMonitor;
import com.vivo.services.vboost.VBoostConstants;
import com.vivo.services.vboost.VBoostInjectorImpl;
import com.vivo.services.vboost.function.lists.ThreadPriorityFunction;
import com.vivo.services.vpivot.VivoPivotImpl;
import com.vivo.services.vpivot.utils.PivotShell;
import com.vivo.statistics.sdk.ArgPack;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import libcore.io.IoUtils;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.app.adaptiveui.manager.AdaptiveUiManager;
import vivo.app.epm.ExceptionPolicyManager;
import vivo.app.vivocast.VivoCastAppManager;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.CloneUserUtils;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoAmsImpl implements IVivoAms {
    static final String BBKLOG_ACTION = "android.vivo.bbklog.action.CHANGED";
    static final String BBKLOG_STATUS = "adblog_status";
    private static final int CHECK_INTERVAL = 30;
    static final long CONTENT_PROVIDER_TIMEOUT = 30000;
    private static final String CRASH_TAG = "AppCrashRescue";
    static final int DROPBOX_DEFAULT_MAX_SIZE = 786432;
    static final int LOGCAT_LOG_SIZE = 3145728;
    static final int MAXACTIVITIES = 60;
    static final int MAXSAMEACTIVITIES = 20;
    private static final String PS_FILE = "/data/bbklog/hprof/ps.txt";
    private static final String SPS_CRASH_HANDLE_CLASS = "com.vivo.sp.SpCrashHandler";
    static final String TAG = "VivoAmsImpl";
    static final int TOMBSTONES_LOG_SIZE = 196608;
    private static final int TOTAL_PS_COUNT_MIN = 20000;
    public static AbsVivoPerfManager mUxPerf;
    public ANRManagerInternal mANRManager;
    private ActivityManagerService mAms;
    private AmsConfigManager mAmsConfigManager;
    private AmsDataManager mAmsDataManager;
    private AppCrashRescueUtil mAppCrashRescueUtil;
    public Context mContext;
    private DoubleInstanceConfig mDoubleInstanceConfig;
    final ProcessList mProcessList;
    private VivoCloudData mVivoCloudData;
    private VivoFirewall mVivoFirewall;
    static final File TOMBSTONE_DIR = new File("/data/tombstones");
    public static AbsVivoPerfManager mPerfServiceStartHint = null;
    public static boolean mForceStopKill = false;
    private static final Map<String, String> binderToProcessNameMap = new HashMap<String, String>() { // from class: com.android.server.am.VivoAmsImpl.7
        {
            put("IWindowManager", "system_server");
            put("IWindowSession", "system_server");
            put("ActivityManagerProxy", "system_server");
            put("IActivityManager", "system_server");
            put("IInputMethodManager", "system_server");
            put("IStatusBarService", "system_server");
            put("IPackageManager", "system_server");
            put("IDevicePolicyManager", "system_server");
            put("IPowerManager", "system_server");
            put("IDisplayManager", "system_server");
            put("ILockSettings", "system_server");
            put("IKeyguardStateCallback", "system_server");
            put("IDreamManager", "system_server");
            put("IVivoPerfService", "system_server");
            put("ThreadedRenderer", "surfaceflinger");
            put("SurfaceControl", "surfaceflinger");
            put("SubscriptionManager", "com.android.server.telecom");
            put("ITelephony", "com.android.server.telecom");
            put("ITelecomService", "com.android.server.telecom");
            put("SystemSensorManager", "sensors");
            put("IAudioService", QoSConfigConstants.TAG_AUDIO_SERVER);
            put("AudioManager", QoSConfigConstants.TAG_AUDIO_SERVER);
            put("MediaPlayer", QoSConfigConstants.TAG_MEDIA_SERVER);
            put("ISessionController", QoSConfigConstants.TAG_MEDIA_SERVER);
            put("SoundPool", QoSConfigConstants.TAG_MEDIA_SERVER);
            put("IActivityTaskManager", "system_server");
            put("INotificationManager", "system_server");
        }
    };
    UserController mUserController = null;
    ArrayList<String> mKillBgServiceAppList = new ArrayList<String>() { // from class: com.android.server.am.VivoAmsImpl.1
        {
            add("com.android.bbkmusic");
            add("com.vivo.smartshot");
        }
    };
    final ArrayList<String> SOTER_ALIPAY_WHITELIST = new ArrayList<String>() { // from class: com.android.server.am.VivoAmsImpl.2
        {
            add("com.tencent.soter.soterserver.ISoterService");
            add("com.tencent.soter.soterserver.IAlipayService");
            add("org.ifaa.aidl.manager.IfaaManagerService");
        }
    };
    final String FP_MESSENGER_SERVICE = "com.vivo.fingerprintui.export.MessengerService";
    private VivoMultiLandsWindowService mVivoMLService = null;
    AlarmManagerInternal mAlarmService = null;
    boolean mLogStatus = false;
    private Object mTempAllowLock = new Object();
    private ArrayMap<String, Boolean> mTempAllowActionMap = new ArrayMap<>();
    private final SparseArray<HashMap<Intent, Integer>> m3rdStickyBroadcasts = new SparseArray<>();
    long checkCount = 0;
    ArrayMap<Integer, Integer> mPidToCountMap = new ArrayMap<>();
    private final Runnable mCheckZombieProcessRunnable = new Runnable() { // from class: com.android.server.am.VivoAmsImpl.6
        @Override // java.lang.Runnable
        public void run() throws NumberFormatException {
            VivoAmsImpl.this.checkZombieProcess();
            UnifiedConfigThread.getHandler().postDelayed(VivoAmsImpl.this.mCheckZombieProcessRunnable, 180000L);
        }
    };
    private SystemAutoRecoverManagerInternal mSystemAutoRecoverInternal = null;
    private final String ACTION_BBK_SYSTEM_UPDATE = "bbk.receiver.action.SYSTEM_UPDATE";

    public VivoAmsImpl(ActivityManagerService ams, Context ctx, ProcessList processList) {
        this.mDoubleInstanceConfig = null;
        this.mVivoCloudData = null;
        if (ams == null) {
            Slog.i(TAG, "container is " + ams);
        }
        this.mAms = ams;
        this.mContext = ctx;
        this.mProcessList = processList;
        RMAms.getInstance().initialize(ams, this, ctx);
        this.mVivoFirewall = VivoFirewall.getInstance(ctx);
        this.mVivoFirewall.init(ams);
        this.mAmsDataManager = AmsDataManager.getInstance();
        this.mVivoCloudData = VivoCloudData.getInstance(this.mContext);
        FrozenInjectorImpl.getInstance().initialize(ctx);
        FreezeStateHelperImpl.getInstance().init(ams, this.mContext);
        VBoostInjectorImpl.getInstance().initialize(ctx);
        QoSInjectorImpl.getInstance().initialize(ctx);
        this.mDoubleInstanceConfig = DoubleInstanceConfig.getInstance();
    }

    public boolean isEnableBinderStats() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isEnableBinderStats();
        }
        return false;
    }

    public int getBinderSampleNumber() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getBinderSampleNumber();
        }
        return -1;
    }

    public int getEnableBinderStatDelay() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getEnableBinderStatDelay();
        }
        return -1;
    }

    public void reportBinderStatsData(List<ActivityManager.BinderTransactRecord> data) {
        this.mAmsDataManager.reportBinderStatsData(data);
    }

    public void dummy() {
        Slog.i(TAG, "dummy, this=" + this);
    }

    public void setDoubleInstanceConfig(boolean enabled, Map map) {
        this.mDoubleInstanceConfig.setDoubleInstanceConfig(enabled, map);
    }

    public List<String> getDoubleInstanceConfig(int type) {
        return this.mDoubleInstanceConfig.getDoubleInstanceConfig(type);
    }

    public boolean isDoubleAppUserExist() {
        UserManager userManager;
        if (CloneUserUtils.isFeatureEnable() && (userManager = UserManager.get(this.mContext)) != null) {
            return userManager.isDoubleAppUserExist();
        }
        return false;
    }

    /* JADX WARN: Removed duplicated region for block: B:16:0x003b  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int[] deliverBroadcastForDoubleInstance(int r7, android.content.Intent r8) {
        /*
            r6 = this;
            r0 = 0
            r1 = 999(0x3e7, float:1.4E-42)
            if (r7 != r1) goto L16
            java.lang.String r2 = "android.intent.action.MEDIA_SCANNER_SCAN_FILE"
            java.lang.String r3 = r8.getAction()
            boolean r2 = r2.equals(r3)
            if (r2 == 0) goto L16
            int[] r0 = new int[]{r0}
            return r0
        L16:
            int[] r2 = new int[]{r7}
            com.vivo.common.doubleinstance.DoubleInstanceConfig r3 = com.vivo.common.doubleinstance.DoubleInstanceConfig.getInstance()
            monitor-enter(r3)
            if (r7 != r1) goto L3b
            com.vivo.common.doubleinstance.DoubleInstanceConfig r4 = com.vivo.common.doubleinstance.DoubleInstanceConfig.getInstance()     // Catch: java.lang.Throwable -> L39
            java.util.ArrayList r4 = r4.getBroadcastToOwnerUser()     // Catch: java.lang.Throwable -> L39
            java.lang.String r5 = r8.getAction()     // Catch: java.lang.Throwable -> L39
            boolean r4 = r4.contains(r5)     // Catch: java.lang.Throwable -> L39
            if (r4 == 0) goto L3b
            int[] r0 = new int[]{r7, r0}     // Catch: java.lang.Throwable -> L39
            r2 = r0
            goto L54
        L39:
            r0 = move-exception
            goto L56
        L3b:
            if (r7 != 0) goto L54
            com.vivo.common.doubleinstance.DoubleInstanceConfig r0 = com.vivo.common.doubleinstance.DoubleInstanceConfig.getInstance()     // Catch: java.lang.Throwable -> L39
            java.util.ArrayList r0 = r0.getBroadcastToDoubleUser()     // Catch: java.lang.Throwable -> L39
            java.lang.String r4 = r8.getAction()     // Catch: java.lang.Throwable -> L39
            boolean r0 = r0.contains(r4)     // Catch: java.lang.Throwable -> L39
            if (r0 == 0) goto L54
            int[] r0 = new int[]{r7, r1}     // Catch: java.lang.Throwable -> L39
            r2 = r0
        L54:
            monitor-exit(r3)     // Catch: java.lang.Throwable -> L39
            return r2
        L56:
            monitor-exit(r3)     // Catch: java.lang.Throwable -> L39
            throw r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VivoAmsImpl.deliverBroadcastForDoubleInstance(int, android.content.Intent):int[]");
    }

    public boolean writeLmkdByRms(ByteBuffer buf) {
        return this.mAms.mProcessList.writeLmkdByRms(buf);
    }

    public boolean killProcessByRms(int[] pids, int[] curAdjs, String reason, boolean secure) {
        SparseArray<ArrayList<ProcessRecord>> uidProcMap = new SparseArray<>();
        SparseArray<Integer> pidAdjMap = new SparseArray<>();
        synchronized (this.mAms.mPidsSelfLocked) {
            for (int i = 0; i < pids.length; i++) {
                ProcessRecord proc = this.mAms.mPidsSelfLocked.get(pids[i]);
                if (proc != null && proc.mState.getSetAdj() >= curAdjs[i]) {
                    pidAdjMap.put(pids[i], Integer.valueOf(curAdjs[i]));
                    if (!uidProcMap.contains(proc.uid)) {
                        ArrayList<ProcessRecord> uidProcList = new ArrayList<>();
                        uidProcList.add(proc);
                        uidProcMap.put(proc.uid, uidProcList);
                    } else {
                        ArrayList<ProcessRecord> uidProcList2 = uidProcMap.get(proc.uid);
                        if (uidProcList2 != null) {
                            uidProcList2.add(proc);
                        }
                    }
                }
            }
        }
        if (uidProcMap.size() > 0) {
            boolean killed = false;
            for (int i2 = 0; i2 < uidProcMap.size(); i2++) {
                int keyUid = uidProcMap.keyAt(i2);
                if (UserHandle.getAppId(keyUid) < 10000) {
                    ArrayList<ProcessRecord> procs = uidProcMap.valueAt(i2);
                    if (procs != null && !procs.isEmpty()) {
                        Iterator<ProcessRecord> it = procs.iterator();
                        while (it.hasNext()) {
                            ProcessRecord proc2 = it.next();
                            ActivityManagerService activityManagerService = this.mAms;
                            ActivityManagerService.boostPriorityForLockedSection();
                            synchronized (activityManagerService) {
                                try {
                                    Integer curAdj = pidAdjMap.get(proc2.mPid);
                                    if (!proc2.isKilledByAm() && curAdj != null && proc2.mState.getSetAdj() >= curAdj.intValue()) {
                                        proc2.killLocked(reason, 3, true);
                                        killed = true;
                                    }
                                } finally {
                                }
                            }
                            ActivityManagerService.resetPriorityAfterLockedSection();
                        }
                    }
                } else {
                    ArrayList<ProcessRecord> procs2 = uidProcMap.valueAt(i2);
                    if (procs2 != null && !procs2.isEmpty()) {
                        ActivityManagerService activityManagerService2 = this.mAms;
                        ActivityManagerService.boostPriorityForLockedSection();
                        synchronized (activityManagerService2) {
                            try {
                                Iterator<ProcessRecord> it2 = procs2.iterator();
                                while (it2.hasNext()) {
                                    ProcessRecord proc3 = it2.next();
                                    Integer curAdj2 = pidAdjMap.get(proc3.mPid);
                                    if (!proc3.isKilledByAm() && curAdj2 != null && proc3.mState.getSetAdj() >= curAdj2.intValue()) {
                                        proc3.killLocked(reason, 3, true);
                                        killed = true;
                                    }
                                }
                            } finally {
                            }
                        }
                        ActivityManagerService.resetPriorityAfterLockedSection();
                    }
                }
            }
            return killed;
        }
        return false;
    }

    public void forceStopPackageByRms(String packageName, int userId, String reason) {
        this.mAms.forceStopPackage(packageName, userId, 0, reason, true, (String) null, 1);
    }

    /* JADX WARN: Type inference failed for: r6v1 */
    /* JADX WARN: Type inference failed for: r6v2, types: [boolean, int] */
    /* JADX WARN: Type inference failed for: r6v4 */
    public void startProcessByRMS(int userId, String pkg, String proc, String reason, boolean keepQuiet) {
        ActivityManagerService activityManagerService;
        ?? r6;
        ProcessRecord app;
        if (pkg == null || proc == null) {
            return;
        }
        try {
            ApplicationInfo appInfo = AppGlobals.getPackageManager().getApplicationInfo(pkg, RmsSceneType.TYPE_RMS_FLING, userId);
            if (appInfo != null) {
                ActivityManagerService activityManagerService2 = this.mAms;
                ActivityManagerService.boostPriorityForLockedSection();
                synchronized (activityManagerService2) {
                    try {
                        VSlog.i(TAG, "Start process for " + pkg + " by RMS for reason:" + reason + ", keepQuiet:" + keepQuiet);
                        ProcessRecord app2 = this.mAms.getProcessRecordLocked(proc, appInfo.uid);
                        if (app2 != null) {
                            r6 = 0;
                            activityManagerService = activityManagerService2;
                            app = app2;
                        } else {
                            activityManagerService = activityManagerService2;
                            try {
                                ProcessRecord app3 = this.mProcessList.newProcessRecordLocked(appInfo, proc, false, 0, false, 0, (String) null, new HostingRecord(reason, proc));
                                if (app3 != null) {
                                    r6 = 0;
                                    this.mAms.updateLruProcessLocked(app3, false, (ProcessRecord) null);
                                    this.mAms.updateOomAdjLocked(11);
                                    app = app3;
                                } else {
                                    ActivityManagerService.resetPriorityAfterLockedSection();
                                    return;
                                }
                            } catch (Throwable th) {
                                th = th;
                                ActivityManagerService.resetPriorityAfterLockedSection();
                                throw th;
                            }
                        }
                        try {
                            AppGlobals.getPackageManager().setPackageStoppedState(pkg, (boolean) r6, userId);
                        } catch (RemoteException | IllegalArgumentException e) {
                            VSlog.w(TAG, "Failed trying to unstop package " + pkg + ": " + e);
                        }
                        if (app != null && app.mThread == null) {
                            if (app.getVivoInjectInstance() != null) {
                                app.getVivoInjectInstance().setRmsPreloaded(true);
                                VSlog.i(TAG, "Start process for " + pkg + " by RMS for reason:" + reason + ", keepQuiet:" + keepQuiet);
                                app.getVivoInjectInstance().setNeedKeepQuiet(keepQuiet);
                            }
                            this.mProcessList.startProcessLocked(app, new HostingRecord(reason, proc), (int) r6);
                        }
                        ActivityManagerService.resetPriorityAfterLockedSection();
                    } catch (Throwable th2) {
                        th = th2;
                        activityManagerService = activityManagerService2;
                    }
                }
            }
        } catch (RemoteException e2) {
            VSlog.w(TAG, "Failed to start process for " + reason);
        }
    }

    public void setUserController(UserController controller) {
        this.mUserController = controller;
    }

    public Debug.MemoryInfo[] getProcessMemoryInfo(int[] pids) {
        return this.mAms.getProcessMemoryInfo(pids);
    }

    public boolean isBroadcastRegistered(String pkgName, int userId, String action, int flags) {
        boolean z;
        Intent intent = new Intent(action);
        intent.setPackage(pkgName);
        ActivityManagerService activityManagerService = this.mAms;
        ActivityManagerService.boostPriorityForLockedSection();
        synchronized (activityManagerService) {
            try {
                List<BroadcastFilter> registered = this.mAms.mReceiverResolver.queryIntent(this.mAms.getPackageManagerInternal().snapshot(), intent, (String) null, false, userId);
                z = (registered == null || registered.isEmpty()) ? false : true;
            } catch (Throwable th) {
                ActivityManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        ActivityManagerService.resetPriorityAfterLockedSection();
        return z;
    }

    public final int getWakefulness() {
        return this.mAms.mWakefulness.get();
    }

    public ArgPack exeAppCmd(int pid, int cmd, ArgPack argPack) throws RemoteException {
        boolean isFrozen;
        IBinder remote;
        int uid;
        String packageName;
        ArgPack result;
        synchronized (this.mAms.mPidsSelfLocked) {
            ProcessRecord proc = this.mAms.mPidsSelfLocked.get(pid);
            if (proc == null || proc.mThread == null || proc.info == null) {
                throw new IllegalArgumentException("Unknown pid: " + pid);
            }
            isFrozen = proc.isFrozen();
            remote = proc.mThread.asBinder();
            uid = proc.info.uid;
            packageName = proc.info.packageName;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInt(cmd);
            data.writeInt(uid);
            data.writeString(packageName);
            argPack.writeToParcel(data, 0);
            if (cmd == 2) {
                notAllowedFreezePackage(uid, packageName, isFrozen);
            }
            if (cmd == 2 && argPack.size() >= 3) {
                remote.transact(201908, data, reply, 1);
                result = new ArgPack(new Object[]{true});
            } else {
                remote.transact(201908, data, reply, 0);
                result = ArgPack.createFromParcel(reply);
            }
            return result;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private void notAllowedFreezePackage(int uid, String packageName, boolean isFrozen) {
        if (isFrozen) {
            long callingIdentity = Binder.clearCallingIdentity();
            try {
                FreezeStateHelperImpl.getInstance().requestFrozen(packageName, false, -1, uid);
            } finally {
                Binder.restoreCallingIdentity(callingIdentity);
            }
        }
        FrozenInjectorImpl.getInstance().setRmsDumpState(1, uid, packageName);
    }

    public boolean needAddIncludeStoppedFlag(Intent intent, String packageName) {
        return VivoFcmGoldPassSupervisor.getInstance().needAddIncludeStoppedFlag(intent, packageName);
    }

    public void doBroadcastFilter(Intent intent, String pkgName, int callingPid) {
        String action = intent.getAction();
        String match = action + "@" + intent.getIntExtra("uid", -1);
        if (VspaConfigs.isBroadCastFilter(pkgName, match)) {
            GameWatchManager.getInstance().gather("broadcast_action_filter", new Object[]{pkgName, Integer.valueOf(callingPid), match});
            VSlog.d(TAG, "doBroadcastFilter " + match + " ,callingPid = " + callingPid + ",pkgName=" + pkgName);
        }
    }

    public void systemReady() {
        RmsInjectorImpl.getInstance().systemReady();
        VivoFrameworkLockMonitor.getInstance().systemReady();
        this.mVivoFirewall.systemReady();
        FreezeStateHelperImpl.getInstance().systemReady();
        QoSInjectorImpl.getInstance().systemReady(this);
        GameInjectorImpl.getInstance().systemReady();
        VivoWechatScanImpl.getInstance().systemReady(this.mAms.mActivityTaskManager);
        this.mAppCrashRescueUtil = AppCrashRescueUtil.setInstance(this.mContext, this.mAms);
        this.mAppCrashRescueUtil.init();
        VivoPivotImpl.getInstance().systemReady(this.mAms);
        initMultiLandStaticReceiver();
    }

    public ComponentName getTopAppComponentName() {
        return this.mAms.mActivityTaskManager.getTopAppComponentName();
    }

    public boolean isUidProcessAliveUnsafe(int uid, String callingPackage) {
        int state = this.mAms.mProcessList.getUidProcStateLOSP(uid);
        if (20 == state) {
            return false;
        }
        if (19 == state) {
            try {
                HostingRecord record = ((ProcessRecord) this.mAms.mProcessList.getUidRecordLOSP(uid).mProcRecords.valueAt(0)).getHostingRecord();
                VSlog.d(TAG, "isUidProcessAliveUnsafe, uid:" + uid + ", recordType:" + (record == null ? "null" : record.getType()));
                if (record != null && !PolicyConstants.PRE_START_DOWN.equals(record.getType())) {
                    if (!PolicyConstants.PRE_START_UP.equals(record.getType())) {
                        return true;
                    }
                }
                return false;
            } catch (Exception e) {
                return true;
            }
        }
        return true;
    }

    public void firewallStart() {
        this.mVivoFirewall.firewallStart();
    }

    public boolean startProviderCheck(ProcessRecord callerProcessRecord, ProviderInfo providerInfo, String name, int userId) {
        if (shouldPreventStartProvider(callerProcessRecord, providerInfo, name, userId)) {
            return false;
        }
        thirdLifeControlProvider(callerProcessRecord, providerInfo);
        return true;
    }

    public boolean startServiceCheck(ProcessRecord callerProcessRecord, ServiceRecord serviceRecord, int callingUidFilter, int callingPidFilter) {
        if (shouldPreventStartService(callerProcessRecord, serviceRecord, callingUidFilter, callingPidFilter)) {
            this.mAms.mServices.bringDownServiceLocked(serviceRecord, true);
            return false;
        }
        thirdLifeControlService(callerProcessRecord, serviceRecord);
        return true;
    }

    public boolean startBroadcastCheck(BroadcastRecord broadcastRecord, ComponentInfo callingComponent) {
        thirdLifeControlBroadcast(broadcastRecord, callingComponent);
        return true;
    }

    public boolean startInstrumentCheck(int callerPid, int callerUid, ComponentName className, ApplicationInfo calledInfo) {
        ApplicationInfo callerInfo = null;
        try {
            IPackageManager pm = AppGlobals.getPackageManager();
            String[] packageNames = pm.getPackagesForUid(callerUid);
            callerInfo = packageNames != null ? pm.getApplicationInfo(packageNames[0], 0L, 0) : null;
        } catch (Exception e) {
            VSlog.w(TAG, "get callerAppInfo error uid: " + callerUid);
        }
        if (shouldPreventStartInstrument(callerPid, callerUid, callerInfo, className, calledInfo)) {
            return false;
        }
        thirdLifeControlInstrument(callerInfo, className, calledInfo);
        return true;
    }

    private boolean shouldPreventStartInstrument(int callerPid, int callerUid, ApplicationInfo callerInfo, ComponentName className, ApplicationInfo calledInfo) {
        long beginTime = SystemClock.uptimeMillis();
        if (callerInfo != null && calledInfo != null && (((callerInfo.flags & 129) == 0 || this.mVivoFirewall.isSystemAppControlled(callerInfo.packageName)) && ((calledInfo.flags & 129) == 0 || this.mVivoFirewall.isSystemAppControlled(calledInfo.packageName)))) {
            ComponentInfo calledCompInfo = new ComponentInfo();
            calledCompInfo.applicationInfo = calledInfo;
            calledCompInfo.packageName = className.getPackageName();
            calledCompInfo.name = className.getClassName();
            if (this.mVivoFirewall.shouldPreventStartProcess(callerInfo.packageName, calledCompInfo, VivoFirewall.TYPE_INSTRUMENT, callerPid, callerUid)) {
                VSlog.w(TAG, "==/==> " + calledInfo.packageName + "/" + calledInfo.uid + " for instrument " + calledCompInfo.name + ": callingPkg " + callerInfo.packageName + ": XXXX");
                checkTime(beginTime, "instrument shouldPreventStartProcess");
                return true;
            }
        }
        checkTime(beginTime, "instrument shouldPreventStartProcess");
        return false;
    }

    private boolean shouldPreventStartProvider(ProcessRecord callerProcessRecord, ProviderInfo providerInfo, String name, int userId) {
        String str;
        String str2;
        String str3;
        String str4;
        String str5;
        long beginTime;
        String str6;
        long beginTime2;
        VivoAmsImpl vivoAmsImpl;
        long beginTime3 = SystemClock.uptimeMillis();
        if (callerProcessRecord == null || callerProcessRecord.info == null || providerInfo.applicationInfo == null) {
            str = "provider shouldPreventStartProcess";
            str2 = TAG;
            str3 = "==/==> ";
            str4 = "/";
            str5 = ": user ";
            beginTime = beginTime3;
        } else if ((callerProcessRecord.info.flags & 129) != 0 && !this.mVivoFirewall.isSystemAppControlled(callerProcessRecord.info.packageName)) {
            str = "provider shouldPreventStartProcess";
            str2 = TAG;
            str3 = "==/==> ";
            str4 = "/";
            str5 = ": user ";
            beginTime = beginTime3;
        } else {
            if ((providerInfo.applicationInfo.flags & 129) == 0 || this.mVivoFirewall.isSystemAppControlled(providerInfo.packageName)) {
                if (this.mVivoFirewall.shouldPreventStartProcess(callerProcessRecord.info.packageName, providerInfo, VivoFirewall.TYPE_PROVIDER, callerProcessRecord.mPid, Binder.getCallingUid())) {
                    VSlog.w(TAG, "==/==> " + providerInfo.applicationInfo.packageName + "/" + providerInfo.applicationInfo.uid + " for provider " + name + ": user " + userId + ": XXXX");
                    checkTime(beginTime3, "provider shouldPreventStartProcess");
                    return true;
                }
                if (this.mVivoFirewall.shouldPreventAppInteraction(callerProcessRecord.info.packageName, providerInfo, VivoFirewall.TYPE_PROVIDER, callerProcessRecord.mPid, Binder.getCallingUid())) {
                    VSlog.w(TAG, "==/==> " + providerInfo.applicationInfo.packageName + "/" + providerInfo.applicationInfo.uid + " for app isolation provider " + name + ": user " + userId + ": XXXX");
                    VivoFirewall.checkTime(beginTime3, "provider shouldPreventAppInteraction");
                    return true;
                }
                vivoAmsImpl = this;
                beginTime2 = beginTime3;
                str6 = "provider shouldPreventStartProcess";
                vivoAmsImpl.checkTime(beginTime2, str6);
                return false;
            }
            str = "provider shouldPreventStartProcess";
            str2 = TAG;
            str3 = "==/==> ";
            str4 = "/";
            str5 = ": user ";
            beginTime = beginTime3;
        }
        if (callerProcessRecord != null || providerInfo.applicationInfo == null || (providerInfo.applicationInfo.flags & 129) != 0) {
            vivoAmsImpl = this;
            beginTime2 = beginTime;
            str6 = str;
        } else {
            String str7 = str3;
            vivoAmsImpl = this;
            if (vivoAmsImpl.mVivoFirewall.getThreadLocalInteger() == null) {
                beginTime2 = beginTime;
                str6 = str;
            } else {
                long beginTime4 = beginTime;
                if (vivoAmsImpl.mVivoFirewall.shouldPreventStartProcess(null, providerInfo, VivoFirewall.TYPE_PROVIDER, 0, vivoAmsImpl.mVivoFirewall.getThreadLocalInteger().intValue())) {
                    VSlog.w(str2, str7 + providerInfo.applicationInfo.packageName + str4 + providerInfo.applicationInfo.uid + " for provider " + name + str5 + userId + ": XXXX");
                    vivoAmsImpl.checkTime(beginTime4, str);
                    return true;
                }
                str6 = str;
                beginTime2 = beginTime4;
            }
        }
        vivoAmsImpl.checkTime(beginTime2, str6);
        return false;
    }

    private boolean shouldPreventStartService(ProcessRecord callerProcessRecord, ServiceRecord serviceRecord, int callingUidFilter, int callingPidFilter) {
        ProcessRecord callerProcessRecord2;
        String str;
        int callingUidFilter2 = callingUidFilter;
        long beginTime = SystemClock.uptimeMillis();
        if (serviceRecord.mVivoServiceRecord.getCallerApp() == null) {
            callerProcessRecord2 = callerProcessRecord;
        } else {
            callerProcessRecord2 = serviceRecord.mVivoServiceRecord.getCallerApp();
            serviceRecord.mVivoServiceRecord.setCallerApp((ProcessRecord) null);
        }
        String type = null;
        String callerPackage = null;
        if (callerProcessRecord2 != null && callerProcessRecord2.info != null && callingUidFilter2 == 1000 && VivoPermissionUtils.OS_PKG.equals(callerProcessRecord2.info.packageName) && serviceRecord.appInfo != null && ((serviceRecord.appInfo.flags & 129) == 0 || this.mVivoFirewall.isSystemAppControlled(serviceRecord.packageName))) {
            String action = serviceRecord.intent.getIntent().getAction();
            callerPackage = VivoPermissionUtils.OS_PKG;
            VSlog.w(TAG, "android system caller, action=" + action);
            if (action != null) {
                if (action.equals("android.vivo.JobService")) {
                    int jobuid = serviceRecord.intent.getIntent().getIntExtra("uid", 1000);
                    callingUidFilter2 = jobuid;
                    type = VivoFirewall.TYPE_SYSTEM_JOB;
                } else if (action.equals("android.content.SyncAdapter")) {
                    String reason = serviceRecord.intent.getIntent().getStringExtra("reason");
                    VSlog.w(TAG, "reason = " + reason);
                    if (this.mVivoFirewall.shouldValidateSyncType(reason)) {
                        type = VivoFirewall.TYPE_SYSTEM_SYNC;
                    }
                } else if (action.equals("android.accounts.AccountAuthenticator")) {
                    type = VivoFirewall.TYPE_SYSTEM_ACCO;
                } else if (action.equals("android.service.notification.NotificationListenerService")) {
                    type = VivoFirewall.TYPE_SYSTEM_NOTI;
                } else if (action.equals("android.media.MediaRoute2ProviderService") || action.equals("android.media.MediaRouteProviderService")) {
                    type = VivoFirewall.TYPE_SYSTEM_MEDIA;
                } else if (action.equals("android.intent.action.RESOLVE_INSTANT_APP_PACKAGE")) {
                    type = "service";
                }
            }
        } else if (callerProcessRecord2 != null && callerProcessRecord2.info != null && serviceRecord.appInfo != null && (((callerProcessRecord2.info.flags & 129) == 0 || this.mVivoFirewall.isSystemAppControlled(callerProcessRecord2.info.packageName)) && ((serviceRecord.appInfo.flags & 129) == 0 || this.mVivoFirewall.isSystemAppControlled(serviceRecord.packageName)))) {
            type = "service";
            callerPackage = callerProcessRecord2.info.packageName;
            callingUidFilter2 = callerProcessRecord2.uid;
        } else if (callerProcessRecord2 == null && serviceRecord.appInfo != null && (serviceRecord.appInfo.flags & 129) == 0 && (serviceRecord.appInfo.uid != callingUidFilter2 || !serviceRecord.intent.getIntent().getIsVivoWidget())) {
            VSlog.w(TAG, "mCallerApp null");
            callerPackage = null;
            type = "service";
        }
        VSlog.w(TAG, "mCallingPidFilter=" + callingPidFilter + ", mCallingUidFilter=" + callingUidFilter2 + ", type=" + type);
        if (type != null) {
            if (this.mVivoFirewall.shouldPreventStartProcess(callerPackage, serviceRecord.serviceInfo, type, callingPidFilter, callingUidFilter2)) {
                String msg = "==/==>: " + serviceRecord.appInfo.packageName + "/" + serviceRecord.appInfo.uid + " for " + type + " callerPackage " + callerPackage + " " + serviceRecord.intent.getIntent() + ": XXXX";
                VSlog.w(TAG, msg);
                VivoFirewall.checkTime(beginTime, type + " shouldPreventStartProcess");
                return !"com.bbk.theme.online.livewallpaper".equals(serviceRecord.appInfo.packageName);
            }
            if ("service".equals(type) && !TextUtils.isEmpty(callerPackage)) {
                str = " shouldPreventStartProcess";
                if (!this.mVivoFirewall.shouldPreventAppInteraction(callerPackage, serviceRecord.serviceInfo, type, callingPidFilter, callingUidFilter2)) {
                    beginTime = beginTime;
                } else {
                    Slog.w(TAG, "==/==>: " + serviceRecord.appInfo.packageName + "/" + serviceRecord.appInfo.uid + " for app isolation " + type + " callerPackage " + callerPackage + " " + serviceRecord.intent.getIntent() + ": XXXX");
                    VivoFirewall.checkTime(beginTime, type + " shouldPreventAppInteraction");
                    return true;
                }
            } else {
                str = " shouldPreventStartProcess";
            }
        } else {
            str = " shouldPreventStartProcess";
        }
        VivoFirewall.checkTime(beginTime, type + str);
        return false;
    }

    private void thirdLifeControlService(ProcessRecord callerProcessRecord, ServiceRecord serviceRecord) {
        String callerPkg = null;
        int callerUid = 0;
        if (callerProcessRecord != null && callerProcessRecord.info != null) {
            callerPkg = callerProcessRecord.info.packageName;
            callerUid = callerProcessRecord.uid;
        }
        if (serviceRecord != null && serviceRecord.appInfo != null) {
            String calledPkg = serviceRecord.appInfo.packageName;
            String calledClassName = serviceRecord.serviceInfo.name;
            int calledUid = serviceRecord.appInfo.uid;
            Intent intent = serviceRecord.intent != null ? serviceRecord.intent.getIntent() : null;
            this.mVivoFirewall.sendThirdLifeControlIntent(callerPkg, callerUid, calledPkg, calledUid, calledClassName, "service", intent);
        }
    }

    private void thirdLifeControlProvider(ProcessRecord callerProcessRecord, ComponentInfo callingComponent) {
        if (this.mAms.mSystemReady) {
            String callerPkg = null;
            int callerUid = 0;
            if (callerProcessRecord != null && callerProcessRecord.info != null) {
                callerPkg = callerProcessRecord.info.packageName;
                callerUid = Binder.getCallingUid();
            } else if (this.mVivoFirewall.getThreadLocalInteger() != null) {
                callerUid = this.mVivoFirewall.getThreadLocalInteger().intValue();
            }
            if (callingComponent != null && callingComponent.applicationInfo != null) {
                String calledPkg = callingComponent.applicationInfo.packageName;
                String calledClassName = callingComponent.name;
                int calledUid = callingComponent.applicationInfo.uid;
                this.mVivoFirewall.sendThirdLifeControlIntent(callerPkg, callerUid, calledPkg, calledUid, calledClassName, VivoFirewall.TYPE_PROVIDER, null);
            }
        }
    }

    public void thirdLifeControlBroadcast(BroadcastRecord broadcastRecord, ComponentInfo callingComponent) {
        String callerPkg = "";
        int callerUid = -1;
        Intent intent = null;
        if (broadcastRecord != null) {
            callerPkg = broadcastRecord.callerPackage;
            callerUid = broadcastRecord.callingUid;
            intent = broadcastRecord.intent;
        }
        if (callingComponent != null) {
            String calledPkg = callingComponent.packageName;
            String calledClassName = callingComponent.name;
            int calledUid = callingComponent.applicationInfo.uid;
            this.mVivoFirewall.sendThirdLifeControlIntent(callerPkg, callerUid, calledPkg, calledUid, calledClassName, "broadcast", intent);
        }
    }

    public void thirdLifeControlInstrument(ApplicationInfo callerInfo, ComponentName className, ApplicationInfo calledInfo) {
        String callerPkg = "";
        int callerUid = -1;
        if (callerInfo != null) {
            callerPkg = callerInfo.packageName;
            callerUid = callerInfo.uid;
        }
        if (calledInfo != null) {
            String calledPkg = calledInfo.packageName;
            String calledClassName = className.getClassName();
            int calledUid = calledInfo.uid;
            this.mVivoFirewall.sendThirdLifeControlIntent(callerPkg, callerUid, calledPkg, calledUid, calledClassName, VivoFirewall.TYPE_INSTRUMENT, null);
        }
    }

    public void noteImportantEvent(int eventType, String packageName) {
        this.mVivoFirewall.noteImportantEvent(eventType, packageName);
    }

    public int getBringupContinuousSwitch() {
        return this.mVivoFirewall.getBringupContinuousSwitch();
    }

    public void dumpCachedInfo(FileDescriptor fd, PrintWriter pw, String[] args, int opti) {
        this.mVivoFirewall.dumpCachedInfo(fd, pw, args, opti);
    }

    public void checkTime(long startTime, String where) {
        VivoFirewall.checkTime(startTime, where);
    }

    public void setFirewallInteger(Integer integer) {
        this.mVivoFirewall.setThreadLocalInteger(integer);
    }

    public Integer getFirewallInteger() {
        return this.mVivoFirewall.getThreadLocalInteger();
    }

    public void removeFirewallInteger() {
        this.mVivoFirewall.removeThreadLocalInteger();
    }

    public boolean hasForegroundWindow(String packageName) {
        return this.mAms.mWindowManager.hasForegroundWindow(packageName);
    }

    private boolean canLoadAllClass(String[] stack, String pkg, String but) {
        long ident = Binder.clearCallingIdentity();
        try {
            ClassLoader pkgLoader = this.mAms.mContext.createPackageContext(pkg, 3).getClassLoader();
            Binder.restoreCallingIdentity(ident);
            int count = 0;
            for (int i = 0; i < stack.length; i++) {
                try {
                    if (!stack[i].contains(but) && pkgLoader.loadClass(stack[i]) == null) {
                        break;
                    }
                    count++;
                } catch (Throwable th) {
                }
            }
            int i2 = stack.length;
            if (count != i2) {
                return false;
            }
            return true;
        } catch (Exception e) {
            Binder.restoreCallingIdentity(ident);
            return false;
        } catch (Throwable th2) {
            Binder.restoreCallingIdentity(ident);
            throw th2;
        }
    }

    public void reportProcessJavaCrash(ProcessRecord app, ApplicationErrorReport.ParcelableCrashInfo crashInfo) {
        if (app != null && crashInfo != null && !crashInfo.intercepted.booleanValue() && SpManagerImpl.getInstance().isSuperSystemProcess(app.processName, app.uid)) {
            String whoesBad = "com.vivo.sps";
            String[] packageList = app.getPackageList();
            int length = packageList.length;
            int i = 0;
            while (true) {
                if (i >= length) {
                    break;
                }
                String pkg = packageList[i];
                if (!"com.vivo.sps".equals(pkg) && crashInfo.fullStackTrace != null) {
                    if (crashInfo.rootCauseStackTrace != null && canLoadAllClass(crashInfo.rootCauseStackTrace, pkg, SPS_CRASH_HANDLE_CLASS)) {
                        whoesBad = pkg;
                        break;
                    } else if (canLoadAllClass(crashInfo.fullStackTrace, pkg, SPS_CRASH_HANDLE_CLASS)) {
                        whoesBad = pkg;
                        break;
                    }
                }
                i++;
            }
            SpManagerImpl.getInstance().reportErrorPackage(whoesBad, app.uid, -1L, 1);
        }
    }

    public boolean shouldStartPersistentApps4Sps(ApplicationInfo app) {
        if ("com.vivo.sps".equals(app.spsProcessName) && SpManagerImpl.getInstance().canStartOnSuperProcess(app.packageName, app.uid)) {
            Intent intent = new Intent();
            intent.setAction("com.sp.sdk.PERSISTENT_SERVICE");
            intent.setPackage(app.packageName);
            try {
                this.mContext.startService(intent);
                return true;
            } catch (Exception e) {
                e.printStackTrace();
                return true;
            }
        }
        return false;
    }

    public void restartService4SpsLocked() {
        try {
            try {
                Iterator<String> it = this.mAms.mSpsRestartPkg.iterator();
                while (it.hasNext()) {
                    String pkgName = it.next();
                    Intent intent = new Intent();
                    intent.setAction("com.sp.sdk.RESTART_SERVICE");
                    intent.setPackage(pkgName);
                    ComponentName componentName = this.mContext.startServiceAsUser(intent, UserHandle.SYSTEM);
                    it.remove();
                    VSlog.w("SpManager", "restart service:" + componentName + " for package: " + pkgName);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        } finally {
            this.mAms.mSpsRestartPkg.clear();
        }
    }

    public void finishBooting(Context context) {
        this.mLogStatus = "yes".equals(SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL));
        setDebugConfig(this.mLogStatus);
        IntentFilter bbklogFilter = new IntentFilter();
        bbklogFilter.addAction("android.vivo.bbklog.action.CHANGED");
        context.registerReceiver(new BroadcastReceiver() { // from class: com.android.server.am.VivoAmsImpl.3
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context2, Intent intent) {
                VivoAmsImpl.this.mLogStatus = "on".equals(intent.getStringExtra(VivoAmsImpl.BBKLOG_STATUS));
                VivoAmsImpl.this.setDebugConfig(VivoAmsImpl.this.mLogStatus);
            }
        }, bbklogFilter, null, UnifiedConfigThread.getHandler(), 2);
        UnifiedConfigThread.getHandler().postDelayed(this.mCheckZombieProcessRunnable, 180000L);
        try {
            VivoCloneAppManagerServiceImpl.getInstance().init(context);
        } catch (Exception | NoSuchMethodError e) {
            VSlog.v(TAG, "Clone finishBooting:" + e);
        }
        if (Build.SUPPORTED_32_BIT_ABIS.length > 0 && !Build.MTK_HBT_ON_64BIT_ONLY_CHIP) {
            OdsZygoteSecondary.getInstance().finishBooting();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setDebugConfig(boolean status) {
        ActivityTaskManagerDebugConfig.DEBUG_ALL_ACTIVITIES = status;
        this.mAms.setVivoLogging("WM_DEBUG_ADD_REMOVE", status);
        ActivityTaskManagerDebugConfig.DEBUG_APP = status;
        ActivityManagerDebugConfig.DEBUG_ANR = status;
        ActivityManagerDebugConfig.DEBUG_BROADCAST_LIGHT = status;
        this.mAms.setVivoLogging("WM_DEBUG_CONFIGURATION", status);
        this.mAms.setVivoLogging("WM_DEBUG_STATES", status);
        this.mAms.setVivoLogging("WM_DEBUG_TASKS", status);
        ActivityTaskManagerDebugConfig.DEBUG_TRANSITION = status;
        ActivityTaskManagerDebugConfig.DEBUG_VISIBILITY = status;
        ActivityTaskManagerDebugConfig.DEBUG_IDLE = status;
        ActivityManagerDebugConfig.DEBUG_SERVICE_VIVO = status;
        ActivityManagerDebugConfig.DEBUG_PROCESS_VIVO = status;
        ActivityManagerDebugConfig.DEBUG_PROVIDER_VIVO = status;
        Binder.LOG_RUNTIME_EXCEPTION = status;
        ActivityTaskManagerDebugConfig.DEBUG_RESULTS = status;
        ActivityTaskManagerDebugConfig.DEBUG_ROOT_TASK = status;
        ActivityTaskManagerDebugConfig.DEBUG_ACTIVITY_STARTS = status;
        ActivityManagerDebugConfig.DEBUG_FREEZER = status;
        ActivityTaskManagerDebugConfig.DEBUG_RECENTS_TRIM_TASKS = status;
    }

    public void dumpLogTag(PrintWriter pw, String[] args, int opti) {
        boolean on;
        IApplicationThread thread;
        if (args.length <= 1) {
            if (pw != null) {
                pw.println("  Invalid argument!");
                return;
            }
            return;
        }
        String type = args[opti];
        String zone = "0";
        if (VivoMultiLandsConstants.CLIENT_ENABLE.equals(type) || "disable".equals(type)) {
            if (args.length <= 2) {
                if (pw != null) {
                    pw.println("  Invalid argument!");
                    return;
                }
                return;
            }
            zone = args[opti + 1];
        } else {
            if ("castconfig".equals(type)) {
                VivoCastManagerPolicy.getInstance().dump();
                return;
            }
            if ("process".equals(type)) {
                if (args.length <= 3) {
                    if (pw != null) {
                        pw.println("  Invalid argument!");
                        return;
                    }
                    return;
                }
                String dumpPackage = args[opti + 1];
                if (dumpPackage != null) {
                    if (VivoPermissionUtils.OS_PKG.equals(dumpPackage)) {
                        String enable = args[opti + 2];
                        VivoCastAppManager.enableLog("1".equals(enable));
                        return;
                    }
                    synchronized (this.mAms.mPidsSelfLocked) {
                        int size = this.mAms.mPidsSelfLocked.size();
                        for (int i = 0; i < size; i++) {
                            ProcessRecord r = this.mAms.mPidsSelfLocked.valueAt(i);
                            if (r.getPkgList().containsKey(dumpPackage) && (thread = r.getThread()) != null) {
                                String enable2 = args[opti + 2];
                                try {
                                    thread.enableLog("1".equals(enable2));
                                } catch (RemoteException e) {
                                }
                            }
                        }
                    }
                    return;
                }
                return;
            }
        }
        if ("disable".equals(type)) {
            on = false;
        } else if (VivoMultiLandsConstants.CLIENT_ENABLE.equals(type)) {
            on = true;
        } else {
            if ("list".equals(type)) {
                pw.print(" 0 . DEBUG_ALL = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_ALL);
                pw.print(" 1 . DEBUG_ALL_ACTIVITIES & ALL_ACTIVITY = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_ALL_ACTIVITIES);
                pw.print(" 2 . DEBUG_ADD_REMOVE = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_ADD_REMOVE"));
                pw.print(" 3 . DEBUG_APP = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_APP);
                pw.print(" 4 . DEBUG_BACKUP = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_BACKUP);
                pw.print(" 5 . DEBUG_BROADCAST = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_BROADCAST);
                pw.print(" 6 . DEBUG_BROADCAST_LIGHT & DEBUG_BROADCAST_DEFERRAL = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_BROADCAST_LIGHT);
                pw.print(" 8 . DEBUG_CLEANUP = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_CLEANUP);
                pw.print(" 9 . DEBUG_CONFIGURATION = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_CONFIGURATION"));
                pw.print(" 10 . DEBUG_FOCUS = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_FOCUS"));
                pw.print(" 11 . DEBUG_IDLE = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_IDLE);
                pw.print(" 12 . DEBUG_IMMERSIVE = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_IMMERSIVE"));
                pw.print(" 13 . DEBUG_FREEZER = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_FREEZER);
                pw.print(" 14 . DEBUG_LOCKTASK = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_LOCKTASK"));
                pw.print(" 15 . DEBUG_OOM_ADJ = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_OOM_ADJ);
                pw.print(" 16 . DEBUG_PAUSE = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_PAUSE"));
                pw.print(" 17 . DEBUG_POWER = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_POWER);
                pw.print(" 18 . DEBUG_POWER_QUICK = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_POWER_QUICK);
                pw.print(" 19 . DEBUG_PROCESS_OBSERVERS = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_PROCESS_OBSERVERS);
                pw.print(" 20 . DEBUG_PROCESSES = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_PROCESSES);
                pw.print(" 21 . DEBUG_PROVIDER = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_PROVIDER);
                pw.print(" 22 . DEBUG_PSS = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_PSS);
                pw.print(" 23 . DEBUG_RECENTS = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_RECENTS);
                pw.print(" 24 . DEBUG_RELEASE = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_RELEASE);
                pw.print(" 25 . DEBUG_RESULTS = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_RESULTS);
                pw.print(" 27 . DEBUG_FOREGROUND_SERVICE = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_FOREGROUND_SERVICE);
                pw.print(" 28 . DEBUG_SERVICE = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_SERVICE);
                pw.print(" 29 . DEBUG_SERVICE_EXECUTING = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_SERVICE_EXECUTING);
                pw.print(" 30 . DEBUG_STACK = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_STACK"));
                pw.print(" 31 . DEBUG_STATES = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_STATES"));
                pw.print(" 32 . DEBUG_SWITCH = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_SWITCH);
                pw.print(" 33 . DEBUG_TASKS = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_TASKS"));
                pw.print(" 34 . DEBUG_BACKGROUND_CHECK = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_BACKGROUND_CHECK);
                pw.print(" 35 . DEBUG_TRANSITION = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_TRANSITION);
                pw.print(" 36 . DEBUG_UID_OBSERVERS = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_UID_OBSERVERS);
                pw.print(" 37 . DEBUG_COMPACTION = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_COMPACTION);
                pw.print(" 38 . DEBUG_USER_LEAVING = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_USER_LEAVING);
                pw.print(" 39 . DEBUG_VISIBILITY = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_VISIBILITY);
                pw.print(" 40 . DEBUG_METRICS = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_METRICS);
                pw.print(" 41 . DEBUG_ANR = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_ANR);
                pw.print(" 42 . DEBUG_CONTAINERS = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_CONTAINERS"));
                pw.print(" 43 . DEBUG_LRU = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_LRU);
                pw.print(" 44 . DEBUG_MU = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_MU);
                pw.print(" 45 . DEBUG_USAGE_STATS = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_USAGE_STATS);
                pw.print(" 46 . DEBUG_PERMISSIONS_REVIEW = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_PERMISSIONS_REVIEW);
                pw.print(" 47 . DEBUG_ALLOWLISTS = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_ALLOWLISTS);
                pw.print(" 48 . DEBUG_NETWORK = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_NETWORK);
                pw.print(" 49 . DEBUG_OOM_ADJ_REASON = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_OOM_ADJ_REASON);
                pw.print(" 50 . DEBUG_RECENTS_TRIM_TASKS = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_RECENTS_TRIM_TASKS);
                pw.print(" 52 . DEBUG_ACTIVITY_STARTS = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_ACTIVITY_STARTS);
                pw.print(" 53 . DEBUG_ROOT_TASK = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_ROOT_TASK);
                return;
            }
            if (pw != null) {
                pw.println("Invalid argument, usage: dumpsys activity -d [enable|disable] [zone]");
                return;
            }
            return;
        }
        if ("0".equals(zone)) {
            ActivityManagerDebugConfig.DEBUG_ALL = on;
            ActivityTaskManagerDebugConfig.DEBUG_ALL = on;
            pw.print("ActivityManagerDebugConfig.DEBUG_ALL = ");
            pw.println(ActivityManagerDebugConfig.DEBUG_ALL);
            pw.print("ActivityTaskManagerDebugConfig.DEBUG_ALL = ");
            pw.println(ActivityTaskManagerDebugConfig.DEBUG_ALL);
            return;
        }
        if ("1".equals(zone)) {
            ActivityTaskManagerDebugConfig.DEBUG_ALL_ACTIVITIES = on;
            ActivityTaskManagerDebugConfig.DEBUG_APP = on;
            this.mAms.setVivoLogging("WM_DEBUG_CONFIGURATION", on);
            this.mAms.setVivoLogging("WM_DEBUG_PAUSE", on);
            this.mAms.setVivoLogging("WM_DEBUG_STATES", on);
            this.mAms.setVivoLogging("WM_DEBUG_TASKS", on);
            ActivityTaskManagerDebugConfig.DEBUG_TRANSITION = on;
            ActivityTaskManagerDebugConfig.DEBUG_VISIBILITY = on;
            pw.print("DEBUG_ALL_ACTIVITIES & ALL_ACTIVITY = ");
            pw.println(ActivityTaskManagerDebugConfig.DEBUG_ALL_ACTIVITIES);
            return;
        }
        if ("2".equals(zone)) {
            this.mAms.setVivoLogging("WM_DEBUG_ADD_REMOVE", on);
            pw.print("DEBUG_ADD_REMOVE = ");
            pw.println(this.mAms.getVivoLogging("WM_DEBUG_ADD_REMOVE"));
            return;
        }
        if ("3".equals(zone)) {
            ActivityTaskManagerDebugConfig.DEBUG_APP = on;
            pw.print("DEBUG_APP = ");
            pw.println(ActivityTaskManagerDebugConfig.DEBUG_APP);
            return;
        }
        if ("4".equals(zone)) {
            ActivityManagerDebugConfig.DEBUG_BACKUP = on;
            pw.print("DEBUG_BACKUP = ");
            pw.println(ActivityManagerDebugConfig.DEBUG_BACKUP);
            return;
        }
        if (InputExceptionReport.LEVEL_VERY_LOW.equals(zone)) {
            ActivityManagerDebugConfig.DEBUG_BROADCAST = on;
            pw.print("DEBUG_BROADCAST = ");
            pw.println(ActivityManagerDebugConfig.DEBUG_BROADCAST);
            return;
        }
        if ("6".equals(zone)) {
            ActivityManagerDebugConfig.DEBUG_BROADCAST_LIGHT = on;
            pw.print("DEBUG_BROADCAST_LIGHT = ");
            pw.println(ActivityManagerDebugConfig.DEBUG_BROADCAST_LIGHT);
            return;
        }
        if (!"7".equals(zone)) {
            if ("8".equals(zone)) {
                ActivityTaskManagerDebugConfig.DEBUG_CLEANUP = on;
                pw.print("DEBUG_CLEANUP = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_CLEANUP);
                return;
            }
            if ("9".equals(zone)) {
                this.mAms.setVivoLogging("WM_DEBUG_CONFIGURATION", on);
                pw.print("DEBUG_CONFIGURATION = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_CONFIGURATION"));
                return;
            }
            if (VivoJumpPromptController.DeepLinkCheckStatus.REASON_NO_CERT.equals(zone)) {
                this.mAms.setVivoLogging("WM_DEBUG_FOCUS", on);
                pw.print("DEBUG_FOCUS = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_FOCUS"));
                return;
            }
            if (VivoJumpPromptController.DeepLinkCheckStatus.REASON_CERT_ERROR.equals(zone)) {
                ActivityTaskManagerDebugConfig.DEBUG_IDLE = on;
                pw.print("DEBUG_IDLE = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_IDLE);
                return;
            }
            if ("12".equals(zone)) {
                this.mAms.setVivoLogging("WM_DEBUG_IMMERSIVE", on);
                pw.print("DEBUG_IMMERSIVE = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_IMMERSIVE"));
                return;
            }
            if ("13".equals(zone)) {
                ActivityManagerDebugConfig.DEBUG_FREEZER = on;
                pw.print("DEBUG_FREEZER = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_FREEZER);
                return;
            }
            if ("14".equals(zone)) {
                this.mAms.setVivoLogging("WM_DEBUG_LOCKTASK", on);
                pw.print("DEBUG_LOCKTASK = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_LOCKTASK"));
                return;
            }
            if ("15".equals(zone)) {
                ActivityManagerDebugConfig.DEBUG_OOM_ADJ = on;
                pw.print("DEBUG_OOM_ADJ = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_OOM_ADJ);
                return;
            }
            if ("16".equals(zone)) {
                this.mAms.setVivoLogging("WM_DEBUG_PAUSE", on);
                pw.print("DEBUG_PAUSE = ");
                pw.println(this.mAms.getVivoLogging("WM_DEBUG_PAUSE"));
                return;
            }
            if ("17".equals(zone)) {
                ActivityManagerDebugConfig.DEBUG_POWER = on;
                pw.print("DEBUG_POWER = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_POWER);
                return;
            }
            if ("18".equals(zone)) {
                ActivityManagerDebugConfig.DEBUG_POWER_QUICK = on;
                pw.print("DEBUG_POWER_QUICK = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_POWER_QUICK);
                return;
            }
            if ("19".equals(zone)) {
                ActivityManagerDebugConfig.DEBUG_PROCESS_OBSERVERS = on;
                pw.print("DEBUG_PROCESS_OBSERVERS = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_PROCESS_OBSERVERS);
                return;
            }
            if (VivoJumpPromptController.DeepLinkCheckStatus.REASON_TIME_OUT.equals(zone)) {
                ActivityManagerDebugConfig.DEBUG_PROCESSES = on;
                pw.print("DEBUG_PROCESSES = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_PROCESSES);
                return;
            }
            if (VivoJumpPromptController.DeepLinkCheckStatus.REASON_DEVICE_ID_ERROR.equals(zone)) {
                ActivityManagerDebugConfig.DEBUG_PROVIDER = on;
                pw.print("DEBUG_PROVIDER = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_PROVIDER);
                return;
            }
            if ("22".equals(zone)) {
                ActivityManagerDebugConfig.DEBUG_PSS = on;
                pw.print("DEBUG_PSS = ");
                pw.println(ActivityManagerDebugConfig.DEBUG_PSS);
                return;
            }
            if (VCD_FF_1.VALUE_MULTI_INSTANCE_START_FREEFORM.equals(zone)) {
                ActivityTaskManagerDebugConfig.DEBUG_RECENTS = on;
                pw.print("DEBUG_RECENTS = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_RECENTS);
                return;
            }
            if ("24".equals(zone)) {
                ActivityTaskManagerDebugConfig.DEBUG_RELEASE = on;
                pw.print("DEBUG_RELEASE = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_RELEASE);
                return;
            }
            if (VCD_FF_1.VALUE_PAD_KEYBOARD_START_FREEFORM.equals(zone)) {
                ActivityTaskManagerDebugConfig.DEBUG_RESULTS = on;
                pw.print("DEBUG_RESULTS = ");
                pw.println(ActivityTaskManagerDebugConfig.DEBUG_RESULTS);
                return;
            }
            if (!"26".equals(zone)) {
                if ("27".equals(zone)) {
                    ActivityManagerDebugConfig.DEBUG_FOREGROUND_SERVICE = on;
                    pw.print("DEBUG_FOREGROUND_SERVICE = ");
                    pw.println(ActivityManagerDebugConfig.DEBUG_FOREGROUND_SERVICE);
                    return;
                }
                if ("28".equals(zone)) {
                    ActivityManagerDebugConfig.DEBUG_SERVICE = on;
                    pw.print("DEBUG_SERVICE = ");
                    pw.println(ActivityManagerDebugConfig.DEBUG_SERVICE);
                    return;
                }
                if ("29".equals(zone)) {
                    ActivityManagerDebugConfig.DEBUG_SERVICE_EXECUTING = on;
                    pw.print("DEBUG_SERVICE_EXECUTING = ");
                    pw.println(ActivityManagerDebugConfig.DEBUG_SERVICE_EXECUTING);
                    return;
                }
                if (!"30".equals(zone)) {
                    if ("31".equals(zone)) {
                        this.mAms.setVivoLogging("WM_DEBUG_STATES", on);
                        pw.print("DEBUG_STATES = ");
                        pw.println(this.mAms.getVivoLogging("WM_DEBUG_STATES"));
                        return;
                    }
                    if ("32".equals(zone)) {
                        ActivityTaskManagerDebugConfig.DEBUG_SWITCH = on;
                        pw.print("DEBUG_SWITCH = ");
                        pw.println(ActivityTaskManagerDebugConfig.DEBUG_SWITCH);
                        return;
                    }
                    if ("33".equals(zone)) {
                        this.mAms.setVivoLogging("WM_DEBUG_TASKS", on);
                        pw.print("DEBUG_TASKS = ");
                        pw.println(this.mAms.getVivoLogging("WM_DEBUG_TASKS"));
                        return;
                    }
                    if ("34".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_BACKGROUND_CHECK = on;
                        pw.print("DEBUG_BACKGROUND_CHECK = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_BACKGROUND_CHECK);
                        return;
                    }
                    if ("35".equals(zone)) {
                        ActivityTaskManagerDebugConfig.DEBUG_TRANSITION = on;
                        pw.print("DEBUG_TRANSITION = ");
                        pw.println(ActivityTaskManagerDebugConfig.DEBUG_TRANSITION);
                        return;
                    }
                    if ("36".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_UID_OBSERVERS = on;
                        pw.print("DEBUG_UID_OBSERVERS = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_UID_OBSERVERS);
                        return;
                    }
                    if ("37".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_COMPACTION = on;
                        pw.print("DEBUG_COMPACTION = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_COMPACTION);
                        return;
                    }
                    if ("38".equals(zone)) {
                        ActivityTaskManagerDebugConfig.DEBUG_USER_LEAVING = on;
                        pw.print("DEBUG_USER_LEAVING = ");
                        pw.println(ActivityTaskManagerDebugConfig.DEBUG_USER_LEAVING);
                        return;
                    }
                    if ("39".equals(zone)) {
                        ActivityTaskManagerDebugConfig.DEBUG_VISIBILITY = on;
                        pw.print("DEBUG_VISIBILITY = ");
                        pw.println(ActivityTaskManagerDebugConfig.DEBUG_VISIBILITY);
                        return;
                    }
                    if ("40".equals(zone)) {
                        ActivityTaskManagerDebugConfig.DEBUG_METRICS = on;
                        pw.print("DEBUG_METRICS = ");
                        pw.println(ActivityTaskManagerDebugConfig.DEBUG_METRICS);
                        return;
                    }
                    if ("41".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_ANR = on;
                        pw.print("DEBUG_ANR = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_ANR);
                        return;
                    }
                    if ("42".equals(zone)) {
                        this.mAms.setVivoLogging("WM_DEBUG_CONTAINERS", on);
                        pw.print("DEBUG_CONTAINERS = ");
                        pw.println(this.mAms.getVivoLogging("WM_DEBUG_CONTAINERS"));
                        return;
                    }
                    if ("43".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_LRU = on;
                        pw.print("DEBUG_LRU = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_LRU);
                        return;
                    }
                    if ("44".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_MU = on;
                        pw.print("DEBUG_MU = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_MU);
                        return;
                    }
                    if ("45".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_USAGE_STATS = on;
                        pw.print("DEBUG_USAGE_STATS = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_USAGE_STATS);
                        return;
                    }
                    if ("46".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_PERMISSIONS_REVIEW = on;
                        ActivityTaskManagerDebugConfig.DEBUG_PERMISSIONS_REVIEW = on;
                        pw.print("ActivityManagerDebugConfig.DEBUG_PERMISSIONS_REVIEW = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_PERMISSIONS_REVIEW);
                        pw.print("ActivityTaskManagerDebugConfig.DEBUG_PERMISSIONS_REVIEW = ");
                        pw.println(ActivityTaskManagerDebugConfig.DEBUG_PERMISSIONS_REVIEW);
                        return;
                    }
                    if ("47".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_ALLOWLISTS = on;
                        pw.print("DEBUG_ALLOWLISTS = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_ALLOWLISTS);
                        return;
                    }
                    if ("48".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_NETWORK = on;
                        pw.print("DEBUG_NETWORK = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_NETWORK);
                        return;
                    }
                    if ("49".equals(zone)) {
                        ActivityManagerDebugConfig.DEBUG_OOM_ADJ_REASON = on;
                        pw.print("DEBUG_OOM_ADJ_REASON = ");
                        pw.println(ActivityManagerDebugConfig.DEBUG_OOM_ADJ_REASON);
                        return;
                    }
                    if ("50".equals(zone)) {
                        ActivityTaskManagerDebugConfig.DEBUG_RECENTS_TRIM_TASKS = on;
                        pw.print("DEBUG_RECENTS_TRIM_TASKS = ");
                        pw.println(ActivityTaskManagerDebugConfig.DEBUG_RECENTS_TRIM_TASKS);
                        return;
                    }
                    if ("51".equals(zone)) {
                        UriGrantsManagerService.DEBUG_URI_PERMISSION = on;
                        pw.print("DEBUG_URI_PERMISSION = ");
                        pw.println(UriGrantsManagerService.DEBUG_URI_PERMISSION);
                    } else if ("52".equals(zone)) {
                        ActivityTaskManagerDebugConfig.DEBUG_ACTIVITY_STARTS = on;
                        pw.print("DEBUG_ACTIVITY_STARTS = ");
                        pw.println(ActivityTaskManagerDebugConfig.DEBUG_ACTIVITY_STARTS);
                    } else if ("53".equals(zone)) {
                        ActivityTaskManagerDebugConfig.DEBUG_ROOT_TASK = on;
                        pw.print("DEBUG_ROOT_TASK = ");
                        pw.println(ActivityTaskManagerDebugConfig.DEBUG_ROOT_TASK);
                    } else if (pw != null) {
                        pw.println("  Invalid argument!");
                    }
                }
            }
        }
    }

    public void initAmsConfigManager() {
        this.mAmsConfigManager = AmsConfigManager.getInstance();
    }

    public boolean isBgStartAllowed(String pkgName) {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isBgStartAllowed(pkgName);
        }
        return false;
    }

    public List<String> getForceStopAppList() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getForceStopAppList();
        }
        return null;
    }

    public List<String> getAnrMonitorPackageList() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getAnrMonitorPackageList();
        }
        return null;
    }

    public List<String> getAnrDumpTracePersistentProcesses() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getAnrDumpTracePersistentProcesses();
        }
        return null;
    }

    public String[] getAnrDumpTraceNativeProcesses() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getAnrDumpTraceNativeProcesses();
        }
        return null;
    }

    public void dumpAmsConfigList(PrintWriter pw, String[] args, int opti) {
        if (this.mAmsConfigManager != null) {
            this.mAmsConfigManager.dumpConfigList(pw, args, opti);
        }
    }

    public int getLevelForAnrMonitor(ApplicationInfo info) {
        return this.mANRManager.resolveMonitorLevelForApp(info);
    }

    public void checkNotifyForForceStop(Handler handler, String packageName, String reason, final int userId) {
        if (reason != null && reason.contains("start failure")) {
            VSlog.v(TAG, "Do not notify forcestop, when " + packageName + " starts failure.");
            return;
        }
        if (this.mAms.mSystemReady && getForceStopAppList() != null && getForceStopAppList().contains(packageName) && reason != null && reason.startsWith("stop") && !reason.startsWith("stop user")) {
            final Intent mIntent = new Intent("vivo.intent.action.FORCE_STOP_PACKAGE." + packageName);
            mIntent.putExtra("FORCE_STOP_PACKAGENAME", packageName);
            mIntent.addFlags(16777216);
            if (ActivityManagerDebugConfig.DEBUG_PROCESSES) {
                Slog.d(TAG, "FORCE_STOP_PACKAGENAME " + this.mAms.isClearData);
            }
            if (this.mAms.isClearData) {
                mIntent.putExtra("IS_CLEAR_DATA", this.mAms.isClearData);
                this.mAms.isClearData = false;
            }
            if (handler == null) {
                handler = UnifiedConfigThread.getHandler();
            }
            if (handler != null) {
                handler.postDelayed(new Runnable() { // from class: com.android.server.am.VivoAmsImpl.4
                    @Override // java.lang.Runnable
                    public void run() {
                        VivoAmsImpl.this.mAms.mContext.sendBroadcastAsUser(mIntent, UserHandle.of(userId));
                    }
                }, 3000L);
            }
        }
    }

    public void checkNotifyForKillService(String pkgName) {
        if (this.mAms.mSystemReady && this.mKillBgServiceAppList.contains(pkgName)) {
            Slog.i(TAG, "calling stop services !!!!");
            Intent mIntent = new Intent("android.intent.action.KILL_BACKGROUND_SERVICE." + pkgName);
            mIntent.putExtra(VBoostConstants.BUNDLE_KEY_PKG_NAME, pkgName);
            this.mAms.mContext.sendBroadcastAsUser(mIntent, UserHandle.getUserHandleForUid(Binder.getCallingUid()));
        }
    }

    public boolean isInActivityNumControl() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isInActivityNumControl();
        }
        return false;
    }

    public int getMaxActiviesInTask() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getMaxActiviesInTask();
        }
        return 60;
    }

    public int getMaxSameActivitiesInTask() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getMaxSameActivitiesInTask();
        }
        return 20;
    }

    public void setToTempAllowBroadcast(String action, boolean allow) {
        if (TextUtils.isEmpty(action)) {
            return;
        }
        synchronized (this.mTempAllowLock) {
            int index = this.mTempAllowActionMap.indexOfKey(action);
            if (index < 0) {
                this.mTempAllowActionMap.put(action, Boolean.valueOf(allow));
            } else {
                this.mTempAllowActionMap.replace(action, Boolean.valueOf(allow));
            }
        }
    }

    public void removeFromTempAllowBroadcast(String action) {
        if (TextUtils.isEmpty(action)) {
            return;
        }
        synchronized (this.mTempAllowLock) {
            this.mTempAllowActionMap.remove(action);
        }
    }

    public boolean tempAllowBroadcast(String action) {
        boolean allowed = false;
        if (TextUtils.isEmpty(action)) {
            return false;
        }
        synchronized (this.mTempAllowLock) {
            int index = this.mTempAllowActionMap.indexOfKey(action);
            if (index >= 0) {
                allowed = this.mTempAllowActionMap.get(action).booleanValue();
            }
        }
        return allowed;
    }

    public boolean isActivityOptEnabled() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isActivityOptEnabled();
        }
        return false;
    }

    public boolean isServiceOptEnabled() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isServiceOptEnabled();
        }
        return false;
    }

    public boolean isBroadcastOptEnabled() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isBroadcastOptEnabled();
        }
        return false;
    }

    public boolean isProviderOptEnabled() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isProviderOptEnabled();
        }
        return false;
    }

    public boolean isProcessOptEnabled() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isProcessOptEnabled();
        }
        return false;
    }

    public boolean isSizeCompatModeOptEnabled() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isSizeCompatModeOptEnabled();
        }
        return false;
    }

    public boolean isForceStopOptEnabled() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.isForceStopOptEnabled();
        }
        return false;
    }

    public void dumpAmsDataHistory(PrintWriter pw, String[] args, int opti) {
        this.mAmsDataManager.dumpAmsDataHistory(pw, args, opti);
    }

    public void addBroadcastToHistory(Intent intent, String callerPackage) {
        this.mAmsDataManager.addBroadcastToHistory(intent, callerPackage);
    }

    public void addProviderToHistory(String author, String callerPackage, ComponentName comp) {
        this.mAmsDataManager.addProviderToHistory(author, callerPackage, comp);
    }

    public void reportAmsTimeoutException(String callerPackage, String ComponentName, String reason, Intent intent) {
        this.mAmsDataManager.reportAmsTimeoutException(callerPackage, ComponentName, reason, intent);
    }

    public void reportAmsException(String detailReason, String processName, String reason, String exp) {
        this.mAmsDataManager.reportAmsException(detailReason, processName, reason, exp);
    }

    public void skipSetupWizardIfNeeded(int userId) {
        UserManager userManager = UserManager.get(this.mContext);
        UserInfo userInfo = userManager.getUserInfo(userId);
        if (userInfo != null) {
            if (userInfo.isGuest() || userId == 888 || userInfo.isChild() || ("tablet".equals(FtDeviceInfo.getDeviceType()) && userId != 0)) {
                skipSetupWizard(userId);
            }
        }
    }

    public void skipSetupWizard(int userId) {
        long ident = Binder.clearCallingIdentity();
        try {
            try {
                Settings.Global.putInt(this.mContext.getContentResolver(), "device_provisioned", 1);
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), "user_setup_complete", 1, userId);
                Settings.System.putIntForUser(this.mContext.getContentResolver(), "setup_wizard_has_run", 1, userId);
                Settings.System.putIntForUser(this.mContext.getContentResolver(), "SETUP_WIZARD_DISPLAY", 1, userId);
                AppGlobals.getPackageManager().setApplicationEnabledSetting("com.vivo.setupwizard", 2, 1, userId, (String) null);
                SystemProperties.set("persist.sys.wizard.setup", "-1");
            } catch (RemoteException e) {
                Slog.i(TAG, "RemoteException in skip setup wizard:", e);
            }
        } finally {
            Binder.restoreCallingIdentity(ident);
        }
    }

    public void reportRestartEvent(ProcessRecord app) throws JSONException {
        if (app != null && app.info != null) {
            ArrayList<String> data = new ArrayList<>();
            try {
                JSONObject dt = new JSONObject();
                dt.put("appversion", app.info.versionCode);
                dt.put(VBoostConstants.BUNDLE_KEY_PKG_NAME, app.info.packageName);
                dt.put(VBoostEventConstants.BUNDLE_KEY_PROCESS_NAME, app.processName);
                dt.put("restartCount", app.restartCount);
                dt.put("otime", System.currentTimeMillis());
                dt.put("dversion", LcmFeature.BRIGHTNESS_POLICY_VERSION_2);
                dt.put("extype", "3");
                dt.put("osysversion", SystemProperties.get("ro.build.version.bbk"));
                data.add(VivoCloudData.initOneData("00072|012", dt));
                if (this.mVivoCloudData != null) {
                    this.mVivoCloudData.sendData(400, data);
                }
                VSlog.i(TAG, "reportRestartEvent app=" + app + ",data=" + data);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
    }

    public void reportExceptionInfo(ProcessRecord r, int type) {
        long identity = Binder.clearCallingIdentity();
        try {
            DevicePolicyManager dpm = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
            if (dpm != null && dpm.getCustomType() > 0) {
                String pkgName = null;
                if (r != null && r.info != null) {
                    pkgName = r.info.packageName;
                }
                if (pkgName != null && dpm.getCustomPkgs() != null && dpm.getCustomPkgs().contains(pkgName)) {
                    Bundle data = new Bundle();
                    data.putString("package_name", pkgName);
                    data.putInt("state_int", type);
                    dpm.reportExceptionInfo(VtsVcdMonitor.VTS_NL_VCODE_UNEXPECT_RESET_EVENT, data);
                }
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    public void add3rdStickyBroadcastIfNeed(Intent intent, int callingUid, int userId, ProcessRecord callerApp) {
        try {
            synchronized (this.m3rdStickyBroadcasts) {
                HashMap<Intent, Integer> stickies = this.m3rdStickyBroadcasts.get(userId);
                if (stickies == null) {
                    stickies = new HashMap<>();
                    this.m3rdStickyBroadcasts.put(userId, stickies);
                }
                boolean replace = false;
                if (stickies.size() != 0) {
                    for (Map.Entry<Intent, Integer> ent : stickies.entrySet()) {
                        if (intent.filterEquals(ent.getKey())) {
                            replace = true;
                            if (callerApp != null && callerApp.info != null && (callerApp.info.flags & 129) == 0) {
                                if (callingUid != ent.getValue().intValue()) {
                                    stickies.remove(ent.getKey());
                                    stickies.put(new Intent(intent), Integer.valueOf(callingUid));
                                }
                            } else {
                                stickies.remove(ent.getKey());
                            }
                        }
                    }
                }
                if (!replace && callerApp != null && callerApp.info != null && (callerApp.info.flags & 129) == 0) {
                    stickies.put(new Intent(intent), Integer.valueOf(callingUid));
                }
            }
        } catch (Exception e) {
            VSlog.d(TAG, "add3rdStickyBroadcastIfNeed occur exception:", e);
        }
    }

    public void remove3rdStickyBroadcastIfNeed(IApplicationThread caller, Intent intent, int userId) {
        synchronized (this.m3rdStickyBroadcasts) {
            HashMap<Intent, Integer> stickies = this.m3rdStickyBroadcasts.get(userId);
            if (stickies != null && stickies.size() != 0) {
                Iterator<Map.Entry<Intent, Integer>> it = stickies.entrySet().iterator();
                while (true) {
                    if (!it.hasNext()) {
                        break;
                    }
                    Map.Entry<Intent, Integer> ent = it.next();
                    if (intent.filterEquals(ent.getKey())) {
                        stickies.remove(ent.getKey());
                        break;
                    }
                }
                if (stickies.size() <= 0) {
                    this.m3rdStickyBroadcasts.remove(userId);
                }
            }
        }
    }

    public void dump3rdStickBroadcast(PrintWriter pw) {
        synchronized (this.m3rdStickyBroadcasts) {
            for (int user = 0; user < this.m3rdStickyBroadcasts.size(); user++) {
                pw.print("  Sticky 3rd-broadcasts for user ");
                pw.print(this.m3rdStickyBroadcasts.keyAt(user));
                pw.println(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                StringBuilder sb = new StringBuilder(128);
                for (Map.Entry<Intent, Integer> ent : this.m3rdStickyBroadcasts.valueAt(user).entrySet()) {
                    pw.print("  * Sticky action ");
                    pw.print(ent.getKey());
                    pw.println(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                    sb.setLength(0);
                    sb.append("    uid: ");
                    sb.append(ent.getValue());
                    sb.append("    Intent: ");
                    ent.getKey().toShortString(sb, false, true, false, false);
                    pw.println(sb.toString());
                    Bundle bundle = ent.getKey().getExtras();
                    if (bundle != null) {
                        pw.print("      ");
                        pw.println(bundle.toString());
                    }
                }
            }
        }
    }

    public void remove3rdStickyBroadcast(int userId) {
        synchronized (this.m3rdStickyBroadcasts) {
            this.m3rdStickyBroadcasts.remove(userId);
        }
    }

    public boolean shouldSkipFor3rdStickyBroadcast(Intent intent, int callingUid, String packageName) throws PackageManager.NameNotFoundException {
        int[] userIds = {-1, UserHandle.getUserId(callingUid)};
        if (packageName != null && (packageName.startsWith(VivoPermissionUtils.OS_PKG) || packageName.startsWith("com.android"))) {
            String signature = VivoFirewallUtils.getApkSha1Signature(this.mContext, packageName);
            if (TextUtils.isEmpty(signature) || VivoFirewallUtils.isCtsSignature(signature)) {
                VSlog.i(TAG, "vbq allow cpkg:" + packageName + ", sig:" + signature);
                return false;
            }
            VSlog.i(TAG, "vbq cpkg but sig not match, pkg:" + packageName + ", sig:" + signature);
        }
        if (this.mAmsConfigManager != null && this.mAmsConfigManager.isBroadcastOptEnabled()) {
            synchronized (this.m3rdStickyBroadcasts) {
                for (int id : userIds) {
                    if (this.m3rdStickyBroadcasts.get(id) != null) {
                        for (Map.Entry<Intent, Integer> ent : this.m3rdStickyBroadcasts.get(id).entrySet()) {
                            if (callingUid != ent.getValue().intValue() && intent.filterEquals(ent.getKey())) {
                                VSlog.w(TAG, "skip registerStickBroadcast:" + intent + ",owneruid:" + ent.getValue() + ",register from:" + callingUid);
                                return true;
                            }
                        }
                    }
                }
            }
        }
        return false;
    }

    public void setAmsDumpTimeout() {
        VivoAmsUtils.setAmsDumpTimeout();
    }

    public void cancelAmsDumpTimeout() {
        VivoAmsUtils.cancelAmsDumpTimeout();
    }

    public void sendProcessActivityChangeMessage(int pid, int uid) {
        ActivityManagerService.ProcessChangeItem tempItem = new ActivityManagerService.ProcessChangeItem();
        tempItem.changes |= 1;
        tempItem.foregroundActivities = true;
        tempItem.pid = -1;
        tempItem.processState = 2;
        tempItem.uid = -1;
        this.mAms.mProcessList.mPendingProcessChanges.add(tempItem);
        this.mAms.mUiHandler.obtainMessage(31).sendToTarget();
        ActivityManagerService.ProcessChangeItem item = new ActivityManagerService.ProcessChangeItem();
        item.changes |= 1;
        item.foregroundActivities = true;
        item.pid = pid;
        item.processState = 2;
        item.uid = uid;
        this.mAms.mProcessList.mPendingProcessChanges.add(item);
        this.mAms.mUiHandler.obtainMessage(31).sendToTarget();
    }

    public void sendProcessActivityChangeMessageOnce(int pid, int uid) {
        ActivityManagerService.ProcessChangeItem item = new ActivityManagerService.ProcessChangeItem();
        item.changes |= 1;
        item.foregroundActivities = true;
        item.pid = pid;
        item.processState = 2;
        item.uid = uid;
        this.mAms.mProcessList.mPendingProcessChanges.add(item);
        this.mAms.mUiHandler.obtainMessage(31).sendToTarget();
    }

    public void vivoKillProcess(int pid, int uid) {
        if (VivoAmsUtils.ensureCorrectProcess(pid, uid)) {
            Process.killProcess(pid);
        }
    }

    public void vivoKillProcessQuiet(int pid, int uid) {
        if (VivoAmsUtils.ensureCorrectProcess(pid, uid)) {
            Process.killProcessQuiet(pid);
        }
    }

    public int checkProviderUriPermission(ContentProviderHolder holder, Uri uri, int callingUid, int modeFlags, AndroidPackage androidPackage) {
        try {
            AttributionSource attributionSource = new AttributionSource(callingUid, androidPackage.getPackageName(), null);
            int result = holder.provider.checkUriPermission(attributionSource, uri, callingUid, modeFlags);
            if (ActivityManagerDebugConfig.DEBUG_PROVIDER) {
                Slog.d(TAG, "return checkProviderUriPermission result : " + result);
            }
            return result;
        } catch (Exception e) {
            Slog.w(TAG, "Exception while determining checkProviderUriPermission of " + uri, e);
            return -1;
        }
    }

    public Runnable postKillerRunnable(ProviderMap mProviderMap, String name, int userId) {
        final ContentProviderRecord cpr = mProviderMap.getProviderByName(name, userId);
        if (cpr != null && cpr.proc != null) {
            String mProviderProcessName = cpr.proc.processName;
            if (ActivityManagerDebugConfig.DEBUG_PROVIDER) {
                Slog.d(TAG, "providerPid pid : " + cpr.proc.mPid + " ,processName : " + mProviderProcessName);
            }
        }
        Runnable runnable = new Runnable() { // from class: com.android.server.am.VivoAmsImpl.5
            @Override // java.lang.Runnable
            public void run() {
                if (cpr != null && cpr.proc != null) {
                    int killingProviderPid = cpr.proc.mPid;
                    Slog.i(VivoAmsImpl.TAG, "killingProviderPid: " + killingProviderPid);
                    if (killingProviderPid <= 0 || killingProviderPid == Process.myPid()) {
                        return;
                    }
                    Slog.i(VivoAmsImpl.TAG, "kill contentprovider process because of timeout providerPid: " + killingProviderPid);
                    Process.killProcess(killingProviderPid);
                }
            }
        };
        ProcessList.sKillHandler.postDelayed(runnable, 30000L);
        return runnable;
    }

    public void removeCallBack(Runnable runnable) {
        if (runnable != null) {
            ProcessList.sKillHandler.removeCallbacks(runnable);
        }
    }

    private void dumpSurfaceFlingerInfo(StringBuilder sb) {
        if (sb == null) {
            return;
        }
        sb.append("\n===dump SurfaceFlinger start===\n");
        try {
            File fSF = new File("/data/anr/surfaceflinger.txt");
            if (fSF.exists()) {
                fSF.delete();
            }
            fSF.createNewFile();
            FileUtils.setPermissions(fSF.getPath(), 438, -1, -1);
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy != null) {
                if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                    String cmd_dump_sf = "hsEl1pWvp8keI+T1L7CcPKA4yi8h/wLw9pDmcDvzYKw1ZwMSiupo/gddE+jnEWXd/Oq/e0l46yVY75sv2TdjI6JgWMK4MvWJ3YX5uUzJZ/02etiGliXjMpYS2pA3SQYYp0RxVY4yevfm33+mhSWo50Z4ItpdOF+/DNhUH56o9Tn01I9CaNEk9/Sh+VNuA8yzxhRPHFYoXkMVZ8YdnD1QVcAsDpT9uERVQcrbHgMC+Wti/vLV+9FFy8i6Z17NKGrRGTpcu6cei7wzN24Z75dYFeqwPvwsz6pybPyl6L/wRMhtSK+cQxMOGMf/e5CyiCyLfEZsDfOgAQRhscVyaqr55Q==?" + fSF.getPath();
                    vivoDmSrvProxy.runShell(cmd_dump_sf);
                } else {
                    vivoDmSrvProxy.runShell("dumpsys SurfaceFlinger > " + fSF.getPath());
                }
            }
            String surfaceFlingerInfo = FileUtils.readTextFile(fSF, DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]");
            sb.append(surfaceFlingerInfo);
            if (vivoDmSrvProxy != null) {
                if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                    String cmd_rm_f = "ktDp/8ZVKYBjzJbbJ+MytxpcCcMKwqGfL9I1HC1K6X+/Xki0HrnlUawQJuUXIOZVnGVMvSciWvxCGQMuogyh7XlTlwtmWW2bPVEYfqkR9bquEtKyI5sC6Q8XfHGfqbcqfxFmACOXOpOizJy7TflBxDuDcCONzFUC5uG+8syBft1EXcaD+P+TwhVZ+geWXu6nha35+hCcsZe/AEjORv1N5AtWDFEFXniksCTPqnIlbXa0Bq6xYtY/92bmqp7u8xlcN+c/rpRjhmsdTlvQcaqXzKnXzHarCp3xiOKrsx1k/ePuM+ZEWor8riNa//wqpGK712QNCiMod39u0XKTnDxrCQ==?" + fSF.getPath();
                    vivoDmSrvProxy.runShell(cmd_rm_f);
                } else {
                    vivoDmSrvProxy.runShell("rm -f " + fSF.getPath());
                }
            }
        } catch (Throwable th) {
            VSlog.e(TAG, "dump SurfaceFlingerInfo failed:", th);
        }
        sb.append("\n===dump SurfaceFlinger end===\n");
    }

    private void dumpPSInfo(StringBuilder sb) {
        if (sb == null) {
            return;
        }
        sb.append("\n===dump ps start===\n");
        try {
            File fPS = new File("/data/anr/ps.txt");
            if (fPS.exists()) {
                fPS.delete();
            }
            fPS.createNewFile();
            FileUtils.setPermissions(fPS.getPath(), 438, -1, -1);
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy != null) {
                if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                    String cmd_ps_AT = "cy5Ly+NWw3b7SEIQDQaT4RXPXXOUC1h/Q01kGbOG/o9Uu3R8cPEZcesY5kp6wpi/lKbSymYDMfbSBVQ5ADLZ44yvsN51j0r2KiKnh4GR0I9JrbOrx7HxH3IWUZKijia6mJ3t3Y7eF6idoO/2dgbVrE9wAvklcX0rT59czdxYV6GbnY2U46wM2lbGSZm9wuyQIzDpkZOa1kMT77Qevk1nxpcOSOFpsZjCfH/l+uUuDDBvw4OAFkBvp/d1pFL9kFU9zyo9onNIXLqxzird5pmLoenen1aBNDb1TKG8HmM4XwXKYiLsgp1ZQWBPW1+hG7W52pEdc2U3uwhDB/jz4Gax8g==?" + fPS.getPath();
                    vivoDmSrvProxy.runShell(cmd_ps_AT);
                } else {
                    vivoDmSrvProxy.runShell("ps -AT > " + fPS.getPath());
                }
            }
            String psInfo = FileUtils.readTextFile(fPS, DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]");
            sb.append(psInfo);
            if (vivoDmSrvProxy != null) {
                if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                    String cmd_rm_f = "ktDp/8ZVKYBjzJbbJ+MytxpcCcMKwqGfL9I1HC1K6X+/Xki0HrnlUawQJuUXIOZVnGVMvSciWvxCGQMuogyh7XlTlwtmWW2bPVEYfqkR9bquEtKyI5sC6Q8XfHGfqbcqfxFmACOXOpOizJy7TflBxDuDcCONzFUC5uG+8syBft1EXcaD+P+TwhVZ+geWXu6nha35+hCcsZe/AEjORv1N5AtWDFEFXniksCTPqnIlbXa0Bq6xYtY/92bmqp7u8xlcN+c/rpRjhmsdTlvQcaqXzKnXzHarCp3xiOKrsx1k/ePuM+ZEWor8riNa//wqpGK712QNCiMod39u0XKTnDxrCQ==?" + fPS.getPath();
                    vivoDmSrvProxy.runShell(cmd_rm_f);
                } else {
                    vivoDmSrvProxy.runShell("rm -f " + fPS.getPath());
                }
            }
        } catch (Throwable th) {
            VSlog.e(TAG, "dump PSInfo failed: ", th);
        }
        sb.append("\n===dump ps end===\n");
    }

    private void dumpBinderInfo(StringBuilder sb) {
        if (sb == null) {
            return;
        }
        sb.append("\n===dump binder info start===\n");
        try {
            String stats = FileUtils.readTextFile(new File("/sys/kernel/debug/binder/stats"), DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]");
            String state = FileUtils.readTextFile(new File("/sys/kernel/debug/binder/state"), DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]");
            String failed_transaction_log = FileUtils.readTextFile(new File("/sys/kernel/debug/binder/failed_transaction_log"), DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]");
            String transaction_log = FileUtils.readTextFile(new File("/sys/kernel/debug/binder/transaction_log"), DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]");
            String transactions = FileUtils.readTextFile(new File("/sys/kernel/debug/binder/transactions"), DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]");
            sb.append(stats);
            sb.append(state);
            sb.append(failed_transaction_log);
            sb.append(transaction_log);
            sb.append(transactions);
        } catch (Throwable th) {
            VSlog.e(TAG, "dump BinderInfo failed: ", th);
        }
        sb.append("\n===dump binder info end===\n");
    }

    public void appendDropBoxSystemHeaders(StringBuilder sb) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        Date timestamp = new Date();
        String vivoVersion = SystemProperties.get("ro.build.version.bbk", "Unavailable");
        sb.append("\n");
        sb.append("Time: ").append(sdf.format(timestamp)).append("\n");
        sb.append("Softversion: ").append(vivoVersion).append("\n");
    }

    public Boolean printCrashLinesLimit(String eventType, String processName, Long crashBeginTime, Map<String, Long> crashMap) {
        Boolean crashFlag = true;
        if (Constants.Metadata.CRASH_NODE.equals(eventType) || "native_crash".equals(eventType)) {
            Long crashBeginTime2 = Long.valueOf(SystemClock.uptimeMillis());
            if (crashMap != null && processName != null && processName.length() != 0) {
                if (!crashMap.containsKey(processName) || crashBeginTime2.longValue() > crashMap.get(processName).longValue() + 30000) {
                    crashMap.put(processName, crashBeginTime2);
                    crashFlag = true;
                } else {
                    crashFlag = false;
                }
                Iterator<Map.Entry<String, Long>> it = crashMap.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<String, Long> item = it.next();
                    if (crashBeginTime2.longValue() > item.getValue().longValue() + 30000) {
                        it.remove();
                    }
                }
            }
        }
        return crashFlag;
    }

    public void appendDropBoxAppHeaders(ProcessRecord process, String processName, StringBuilder sb) {
        new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        new Date();
        String appVersion = "version uncatchable";
        IPackageManager pm = AppGlobals.getPackageManager();
        if (pm != null && process.getPkgList() != null && process.getPkgList().size() > 0) {
            String appVersion2 = "version uncatchable";
            for (String pkg : process.getPkgList().getPackageList()) {
                try {
                    PackageInfo pi = pm.getPackageInfo(pkg, 0L, UserHandle.getCallingUserId());
                    if (pi != null) {
                        if (appVersion2.contains("uncatchable")) {
                            appVersion2 = ("versionName = " + pi.versionName) + " versionCode = " + pi.versionCode;
                        }
                        if (processName != null && processName.equals(pkg)) {
                            appVersion2 = ("versionName = " + pi.versionName) + " versionCode = " + pi.versionCode;
                        }
                    }
                } catch (RemoteException e) {
                    VSlog.e(TAG, "Error getting package info: " + pkg, e);
                }
            }
            appVersion = appVersion2;
        }
        SystemProperties.get("ro.build.version.bbk", "Unavailable");
        sb.append("Appversion: ").append(appVersion).append("\n");
    }

    private String processClass(ProcessRecord process) {
        int MY_PID = Process.myPid();
        if (process == null || process.getPid() == MY_PID) {
            return "system_server";
        }
        if ((process.info.flags & 1) != 0) {
            return "system_app";
        }
        return "data_app";
    }

    public int setLogcatlines(String eventTypeAnr, int lines, String dropboxTag) {
        if ("anr".equals(eventTypeAnr) || Constants.Metadata.CRASH_NODE.equals(eventTypeAnr) || "watchdog".equals(eventTypeAnr) || "native_crash".equals(eventTypeAnr)) {
            lines = 10000;
        }
        if ("system_server_crash".equals(dropboxTag)) {
            return 20000;
        }
        return lines;
    }

    public void addErrorToDropBoxByTraces(String eventTypeAnr, File dataFile, StringBuilder sb) {
        if ("anr".equals(eventTypeAnr) || "watchdog".equals(eventTypeAnr)) {
            if (dataFile != null) {
                try {
                    sb.append(FileUtils.readTextFile(dataFile, DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]"));
                    return;
                } catch (IOException e) {
                    VSlog.e(TAG, "Error reading " + dataFile, e);
                    return;
                }
            }
            try {
                String tracesDirProp = SystemProperties.get("dalvik.vm.stack-trace-dir", "");
                if (!tracesDirProp.isEmpty()) {
                    File tracesDir = new File(tracesDirProp);
                    File[] traceFiles = tracesDir.listFiles();
                    if (traceFiles != null && traceFiles.length > 0) {
                        File newTraceFile = traceFiles[0];
                        for (int i = 0; i < traceFiles.length; i++) {
                            if (traceFiles[i].isFile() && newTraceFile.lastModified() <= traceFiles[i].lastModified()) {
                                newTraceFile = traceFiles[i];
                            }
                        }
                        if (newTraceFile != null && newTraceFile.isFile()) {
                            sb.append(FileUtils.readTextFile(newTraceFile, DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]"));
                        }
                    }
                }
            } catch (IOException e2) {
                VSlog.e(TAG, "Error reading " + dataFile, e2);
            }
        }
    }

    public static ArrayList<File> getSubNewTombstoneFileList(String latestFileName) throws NumberFormatException {
        ArrayList<File> fileList = new ArrayList<>();
        if (latestFileName == null || latestFileName.isEmpty()) {
            return fileList;
        }
        try {
            int fileNum = Integer.parseInt(latestFileName.substring("tombstone_".length()));
            long nowTime = System.currentTimeMillis();
            int maxCount = SystemProperties.getInt("tombstoned.max_tombstone_count", 32);
            for (int i = 0; i < maxCount; i++) {
                fileNum--;
                String strSubNewName = fileNum < 0 ? TOMBSTONE_DIR + File.separator + "tombstone_" + String.format("%02d", Integer.valueOf(fileNum + maxCount)) : TOMBSTONE_DIR + File.separator + "tombstone_" + String.format("%02d", Integer.valueOf(fileNum));
                File fileT = new File(strSubNewName);
                if (fileT.exists() && Math.abs(fileT.lastModified() - nowTime) < 5000) {
                    fileList.add(fileT);
                }
            }
            return fileList;
        } catch (Exception e) {
            VSlog.e(TAG, "Unable to get native crash file ", e);
            return fileList;
        }
    }

    public void addErrorToDropBoxByCrashInfo(String eventTypeAnr, ProcessRecord process, ApplicationErrorReport.CrashInfo crashInfo, StringBuilder sb, Boolean crashFlag) {
        ProcessRecord processRecord = process;
        String dropboxTag = processClass(processRecord) + "_" + eventTypeAnr;
        String nativeCrashInfo = null;
        if (crashFlag.booleanValue() && "native_crash".equals(eventTypeAnr)) {
            try {
                File[] tombstoneFiles = TOMBSTONE_DIR.listFiles();
                if (tombstoneFiles != null && tombstoneFiles.length > 0) {
                    File newTombstoneFile = null;
                    for (File tempFile : tombstoneFiles) {
                        if (tempFile != null && tempFile.isFile() && tempFile.length() > 0) {
                            String strFileName = tempFile.getName();
                            if (!strFileName.contains("pb")) {
                                if (newTombstoneFile == null) {
                                    newTombstoneFile = tombstoneFiles[0];
                                }
                                if (newTombstoneFile.lastModified() <= tempFile.lastModified()) {
                                    newTombstoneFile = tempFile;
                                }
                            }
                        }
                    }
                    if (newTombstoneFile != null && newTombstoneFile.isFile()) {
                        int i = 1024;
                        String strHead = FileUtils.readTextFile(newTombstoneFile, 1024, "[[TRUNCATED]]\n");
                        if (processRecord != null && processRecord.info != null && processRecord.info.packageName != null && strHead.contains(processRecord.info.packageName)) {
                            nativeCrashInfo = FileUtils.readTextFile(newTombstoneFile, 196608, "[[TRUNCATED]]\n");
                        } else {
                            ArrayList<File> subNewFiles = getSubNewTombstoneFileList(newTombstoneFile.getName());
                            Iterator<File> it = subNewFiles.iterator();
                            while (true) {
                                if (!it.hasNext()) {
                                    break;
                                }
                                File fileT = it.next();
                                String strSubNewHead = FileUtils.readTextFile(fileT, i, "[[TRUNCATED]]\n");
                                if (processRecord != null && processRecord.info != null && processRecord.info.packageName != null) {
                                    if (strSubNewHead.contains(processRecord.info.packageName)) {
                                        nativeCrashInfo = FileUtils.readTextFile(fileT, 196608, "[[TRUNCATED]]\n");
                                        break;
                                    }
                                }
                                processRecord = process;
                                i = 1024;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG, "Unable to read native crash file ", e);
            }
        }
        if (crashInfo.exceptionClassName != null) {
            sb.append(crashInfo.exceptionClassName).append("\t");
        }
        if (crashInfo.exceptionMessage != null) {
            sb.append(crashInfo.exceptionMessage).append("\n");
        }
        if (crashInfo.throwFileName != null) {
            sb.append(crashInfo.throwFileName).append("\t");
        }
        sb.append(crashInfo.throwLineNumber).append("\n");
        if ("native_crash".equals(eventTypeAnr) && nativeCrashInfo != null) {
            sb.append(nativeCrashInfo).append("\n");
        } else {
            sb.append(crashInfo.stackTrace).append("\n");
        }
        if (crashInfo.exceptionClassName != null && (crashInfo.exceptionClassName.contains("DeadObjectException") || crashInfo.exceptionClassName.contains("DeadSystemException") || crashInfo.exceptionClassName.contains("RemoteServiceException"))) {
            dumpBinderInfo(sb);
        }
        if ("system_server_crash".equals(dropboxTag) && crashInfo.exceptionClassName != null && crashInfo.exceptionClassName.contains("OutOfResourcesException")) {
            VSlog.d(TAG, "dump window tokens list");
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            this.mAms.mWindowManager.dump((FileDescriptor) null, pw, new String[]{"tokens"});
            sb.append("\n").append(sw.toString());
        }
    }

    /*  JADX ERROR: JadxRuntimeException in pass: RegionMakerVisitor
        jadx.core.utils.exceptions.JadxRuntimeException: Can't find top splitter block for handler:B:27:0x00a9
        	at jadx.core.utils.BlockUtils.getTopSplitterForHandler(BlockUtils.java:1178)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.collectHandlerRegions(ExcHandlersRegionMaker.java:53)
        	at jadx.core.dex.visitors.regions.maker.ExcHandlersRegionMaker.process(ExcHandlersRegionMaker.java:38)
        	at jadx.core.dex.visitors.regions.RegionMakerVisitor.visit(RegionMakerVisitor.java:27)
        */
    public void addErrorToDropBoxByLogcat(java.lang.StringBuilder r22, int r23, java.lang.Boolean r24) {
        /*
            r21 = this;
            java.lang.String r1 = "VivoAmsImpl"
            boolean r0 = r24.booleanValue()
            r2 = 1
            if (r0 != r2) goto Lc9
            r3 = 0
            java.lang.ProcessBuilder r0 = new java.lang.ProcessBuilder     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            java.lang.String r4 = "/system/bin/timeout"
            java.lang.String r5 = "-k"
            java.lang.String r6 = "15s"
            java.lang.String r7 = "10s"
            java.lang.String r8 = "/system/bin/logcat"
            java.lang.String r9 = "-v"
            java.lang.String r10 = "threadtime"
            java.lang.String r11 = "-b"
            java.lang.String r12 = "events"
            java.lang.String r13 = "-b"
            java.lang.String r14 = "system"
            java.lang.String r15 = "-b"
            java.lang.String r16 = "main"
            java.lang.String r17 = "-b"
            java.lang.String r18 = "radio"
            java.lang.String r19 = "-t"
            java.lang.String r20 = java.lang.String.valueOf(r23)     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            java.lang.String[] r4 = new java.lang.String[]{r4, r5, r6, r7, r8, r9, r10, r11, r12, r13, r14, r15, r16, r17, r18, r19, r20}     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            r0.<init>(r4)     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            java.lang.ProcessBuilder r0 = r0.redirectErrorStream(r2)     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            java.lang.Process r0 = r0.start()     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            r2 = r0
            java.io.OutputStream r0 = r2.getOutputStream()     // Catch: java.io.IOException -> L4d java.lang.Throwable -> Lab
            r0.close()     // Catch: java.io.IOException -> L4d java.lang.Throwable -> Lab
            goto L4e
        L4d:
            r0 = move-exception
        L4e:
            java.io.InputStream r0 = r2.getErrorStream()     // Catch: java.io.IOException -> L56 java.lang.Throwable -> Lab
            r0.close()     // Catch: java.io.IOException -> L56 java.lang.Throwable -> Lab
            goto L57
        L56:
            r0 = move-exception
        L57:
            java.io.InputStreamReader r0 = new java.io.InputStreamReader     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            java.io.InputStream r4 = r2.getInputStream()     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            r0.<init>(r4)     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            r3 = r0
            r4 = 0
            r0 = 8192(0x2000, float:1.14794E-41)
            char[] r0 = new char[r0]     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
        L67:
            int r6 = r3.read(r0)     // Catch: java.lang.Throwable -> Lab java.io.IOException -> Lb0
            r7 = r6
            if (r6 <= 0) goto La3
            r6 = 0
            r8 = r22
            r8.append(r0, r6, r7)     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            long r9 = (long) r7     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            long r4 = r4 + r9
            r9 = 3145728(0x300000, double:1.554196E-317)
            int r6 = (r4 > r9 ? 1 : (r4 == r9 ? 0 : -1))
            if (r6 <= 0) goto L67
            java.lang.StringBuilder r6 = new java.lang.StringBuilder     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            r6.<init>()     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            java.lang.String r9 = "logcat size too long: "
            java.lang.StringBuilder r6 = r6.append(r9)     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            java.lang.StringBuilder r6 = r6.append(r4)     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            java.lang.String r9 = " > "
            java.lang.StringBuilder r6 = r6.append(r9)     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            r9 = 3145728(0x300000, float:4.408104E-39)
            java.lang.StringBuilder r6 = r6.append(r9)     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            java.lang.String r6 = r6.toString()     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            vivo.util.VSlog.d(r1, r6)     // Catch: java.io.IOException -> La1 java.lang.Throwable -> Lbf
            goto La5
        La1:
            r0 = move-exception
            goto Lb3
        La3:
            r8 = r22
        La5:
            r3.close()     // Catch: java.io.IOException -> La9
            goto Lcb
        La9:
            r0 = move-exception
            goto Lcb
        Lab:
            r0 = move-exception
            r8 = r22
        Lae:
            r1 = r0
            goto Lc1
        Lb0:
            r0 = move-exception
            r8 = r22
        Lb3:
            java.lang.String r2 = "Error running logcat"
            vivo.util.VSlog.e(r1, r2, r0)     // Catch: java.lang.Throwable -> Lbf
            if (r3 == 0) goto Lcb
            r3.close()     // Catch: java.io.IOException -> La9
            goto Lcb
        Lbf:
            r0 = move-exception
            goto Lae
        Lc1:
            if (r3 == 0) goto Lc8
            r3.close()     // Catch: java.io.IOException -> Lc7
            goto Lc8
        Lc7:
            r0 = move-exception
        Lc8:
            throw r1
        Lc9:
            r8 = r22
        Lcb:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VivoAmsImpl.addErrorToDropBoxByLogcat(java.lang.StringBuilder, int, java.lang.Boolean):void");
    }

    /* JADX WARN: Removed duplicated region for block: B:15:0x002c  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void addErrorToDropBoxByEXP(java.lang.String r14, com.android.server.am.ProcessRecord r15, int r16, java.lang.String r17, java.lang.String r18, int r19, java.lang.StringBuilder r20, java.lang.String r21) throws java.io.IOException {
        /*
            r13 = this;
            r9 = r14
            r10 = r15
            r11 = r20
            java.lang.String r0 = "anr"
            boolean r0 = r0.equals(r14)
            java.lang.String r1 = "watchdog"
            if (r0 != 0) goto L19
            boolean r0 = r1.equals(r14)
            if (r0 == 0) goto L16
            goto L19
        L16:
            r12 = r13
            goto La5
        L19:
            if (r10 == 0) goto L25
            android.content.pm.ApplicationInfo r0 = r10.info
            r12 = r13
            int r0 = r13.getLevelForAnrMonitor(r0)
            if (r0 != 0) goto L2c
            goto L26
        L25:
            r12 = r13
        L26:
            boolean r0 = r1.equals(r14)
            if (r0 == 0) goto L95
        L2c:
            java.lang.String r0 = "--------- beginning of kernel\n"
            r11.append(r0)
            r1 = 0
            java.lang.ProcessBuilder r0 = new java.lang.ProcessBuilder     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            java.lang.String r2 = "/system/bin/dmesg"
            java.lang.String r3 = "-ST"
            java.lang.String[] r2 = new java.lang.String[]{r2, r3}     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            r0.<init>(r2)     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            r2 = 1
            java.lang.ProcessBuilder r0 = r0.redirectErrorStream(r2)     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            java.lang.Process r0 = r0.start()     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            r2 = r0
            java.io.OutputStream r0 = r2.getOutputStream()     // Catch: java.io.IOException -> L51 java.lang.Throwable -> L7b
            r0.close()     // Catch: java.io.IOException -> L51 java.lang.Throwable -> L7b
            goto L52
        L51:
            r0 = move-exception
        L52:
            java.io.InputStream r0 = r2.getErrorStream()     // Catch: java.io.IOException -> L5a java.lang.Throwable -> L7b
            r0.close()     // Catch: java.io.IOException -> L5a java.lang.Throwable -> L7b
            goto L5b
        L5a:
            r0 = move-exception
        L5b:
            java.io.InputStreamReader r0 = new java.io.InputStreamReader     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            java.io.InputStream r3 = r2.getInputStream()     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            r0.<init>(r3)     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            r1 = r0
            r0 = 8192(0x2000, float:1.14794E-41)
            char[] r0 = new char[r0]     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
        L69:
            int r3 = r1.read(r0)     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            r4 = r3
            if (r3 <= 0) goto L75
            r3 = 0
            r11.append(r0, r3, r4)     // Catch: java.lang.Throwable -> L7b java.io.IOException -> L7e
            goto L69
        L75:
            r1.close()     // Catch: java.io.IOException -> L79
            goto L95
        L79:
            r0 = move-exception
            goto L95
        L7b:
            r0 = move-exception
            r2 = r0
            goto L8d
        L7e:
            r0 = move-exception
            java.lang.String r2 = "VivoAmsImpl"
            java.lang.String r3 = "Error running logcat"
            vivo.util.VSlog.e(r2, r3, r0)     // Catch: java.lang.Throwable -> L7b
            if (r1 == 0) goto L95
            r1.close()     // Catch: java.io.IOException -> L79
            goto L95
        L8d:
            if (r1 == 0) goto L94
            r1.close()     // Catch: java.io.IOException -> L93
            goto L94
        L93:
            r0 = move-exception
        L94:
            throw r2
        L95:
            r1 = r13
            r2 = r14
            r3 = r16
            r4 = r17
            r5 = r20
            r6 = r19
            r7 = r15
            r8 = r18
            r1.addErrorToDropBoxByANRManager(r2, r3, r4, r5, r6, r7, r8)
        La5:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.VivoAmsImpl.addErrorToDropBoxByEXP(java.lang.String, com.android.server.am.ProcessRecord, int, java.lang.String, java.lang.String, int, java.lang.StringBuilder, java.lang.String):void");
    }

    private void addErrorToDropBoxByANRManager(String eventTypeAnr, int errPid, String processName, StringBuilder sb, int MY_PID, ProcessRecord process, String subject) {
        String cmd_cat_meminfo;
        InputManagerService ims;
        VivoDmServiceProxy mVivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
        if ("anr".equals(eventTypeAnr) && process != null && this.mANRManager.resolveMonitorLevelForApp(process.info) != 0) {
            dumpPSInfo(sb);
            dumpBinderInfo(sb);
        }
        if ("anr".equals(eventTypeAnr) && process != null && this.mANRManager.resolveMonitorLevelForApp(process.info) != 0) {
            if (ANRManagerService.dumpProcessFiles != null && ANRManagerService.dumpProcessFiles.size() > 0) {
                try {
                    sb.append("\n========= dump process stack from ANRManager start =========\n");
                    int maxTraceCount = 10;
                    Iterator<File> iterator = ANRManagerService.dumpProcessFiles.iterator();
                    while (iterator.hasNext()) {
                        int maxTraceCount2 = maxTraceCount - 1;
                        if (maxTraceCount <= 0) {
                            break;
                        }
                        File f = iterator.next();
                        if (f != null && f.exists()) {
                            sb.append(FileUtils.readTextFile(f, DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]"));
                        }
                        maxTraceCount = maxTraceCount2;
                    }
                    sb.append("\n========= dump process stack from ANRManager end =========\n");
                } catch (Throwable th) {
                    VSlog.d(TAG, "add process stack from ANRManager to dropBox exception:", th);
                }
            }
            if (mVivoDmSrvProxy != null) {
                try {
                    if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                        cmd_cat_meminfo = mVivoDmSrvProxy.runShellWithResult("cbnJt3qvkWJ6M0TRRi5dnz2+oRYmiNgYhANwOFHolLNosdT7lf/QMJVxbCfjDw1rFjwaMi7AEPu959gouyB+WHwR7m5TGrUvb1ZTBhloXs97mlzLAwtdGFlbv5NRqHVkkDINBruuBZ2b+7PJN/USVGHP4Aldkm9aV/fPJu8Sp3gc/+NauyySkh2f0WKxqn96dIponLW/1EcuqweU5h1/+410U6FcmycfkhLYXXAytE1zjvchGdrsIfWRYMXNhqetduvdLZwi3JySNC/JvrL22IndHHm6WBTjBBnACYzUKIvm3RxcaZNIW3iqsdjR0Hm+EKKvc9J88Nlkx/1v0W+HSw==");
                    } else {
                        cmd_cat_meminfo = mVivoDmSrvProxy.runShellWithResult("cat /proc/meminfo");
                    }
                    sb.append("meminfo:\n").append(cmd_cat_meminfo);
                    if (subject != null && subject.contains("no window has focus")) {
                        StringWriter sw = new StringWriter();
                        PrintWriter pw = new PrintWriter(sw);
                        sw.append((CharSequence) "windows:\n");
                        this.mAms.mWindowManager.dump((FileDescriptor) null, pw, new String[]{"w"});
                        sw.append((CharSequence) "activities:\n");
                        this.mAms.dump((FileDescriptor) null, pw, new String[]{"a"});
                        sb.append(sw.toString());
                        return;
                    }
                    if (subject != null && subject.contains("Wait queue length") && (ims = this.mAms.mWindowManager.getInputManager()) != null) {
                        StringWriter sw2 = new StringWriter();
                        PrintWriter pw2 = new PrintWriter(sw2);
                        sw2.append((CharSequence) "input:\n");
                        ims.dump((FileDescriptor) null, pw2, new String[0]);
                        sb.append(sw2.toString());
                    }
                } catch (Throwable th2) {
                    sb.append("get vivo_daemon.service failed");
                    th2.printStackTrace();
                }
            }
        }
    }

    public void switchToFixModeUserIfNeeded(UserController userController) {
        int[] userIds = userController.getUserIds();
        for (int userId : userIds) {
            if (userId == 888) {
                this.mAms.switchUser(888);
                return;
            }
        }
    }

    public void resetMapStateifNeed(final ProcessRecord app) {
        UnifiedConfigThread.getHandler().post(new Runnable() { // from class: com.android.server.am.VivoAmsImpl$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$resetMapStateifNeed$0(app);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resetMapStateifNeed$0(ProcessRecord app) {
        try {
            if ("com.autonavi.minimap".equals(app.processName) || "com.baidu.BaiduMap".equals(app.processName)) {
                int MapState = Settings.System.getInt(this.mContext.getContentResolver(), "continue_display", 0);
                VSlog.d(TAG, "xxs resetMapStateifNeed app:" + app + ",MapState:" + MapState);
                if ("com.autonavi.minimap".equals(app.processName) && (MapState & 1) != 0) {
                    Settings.System.putInt(this.mContext.getContentResolver(), "continue_display", MapState & (-2));
                } else if ("com.baidu.BaiduMap".equals(app.processName) && (MapState & 2) != 0) {
                    Settings.System.putInt(this.mContext.getContentResolver(), "continue_display", MapState & (-3));
                }
            }
        } catch (Exception e) {
            VSlog.d(TAG, "xxs resetMapStateifNeed error:" + app, e);
        }
    }

    public void reportRampStart(String packageName, int uid) {
        try {
            ApplicationInfo appinfo = AppGlobals.getPackageManager().getApplicationInfo(packageName, 0L, UserHandle.getUserId(uid));
            if (appinfo != null) {
                this.mAmsDataManager.reportRampStart(packageName, appinfo.versionCode, appinfo.targetSdkVersion);
            }
        } catch (Exception e) {
            VSlog.i(TAG, "reportRampStart exp", e);
        }
    }

    public boolean isNotiTrampolineWhitelist(String packageName) {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getNotiTrampolineWhiteList().contains(packageName);
        }
        return false;
    }

    public boolean isLifeMonitorEnable(String packageName) {
        return AmsConfigManager.getInstance().isEnableLifeCycleMonitor() && this.mLogStatus && !AmsConfigManager.getInstance().isLifeCycleMonitorBacklist(packageName);
    }

    public boolean isBroadcastFromSystemApp(ProcessRecord callerApp, String callerPackage, Intent intent, boolean withPermission, int userId) {
        ApplicationInfo appinfo;
        boolean isCallerSystemApp = true;
        try {
            if (callerApp == null) {
                appinfo = AppGlobals.getPackageManager().getApplicationInfo(callerPackage, 0L, 0);
                if (appinfo == null && userId != 0) {
                    appinfo = AppGlobals.getPackageManager().getApplicationInfo(callerPackage, 0L, userId);
                }
            } else {
                appinfo = callerApp.info;
            }
            if (appinfo != null) {
                isCallerSystemApp = (appinfo.flags & 129) != 0;
                if (!isCallerSystemApp) {
                    isCallerSystemApp = AppGlobals.getPackageManager().checkUidSignatures(appinfo.uid, 1000) == 0;
                }
                if (!isCallerSystemApp) {
                    isCallerSystemApp = ActivityManagerService.BR_CONTROL_SYSTEM_APP.contains(appinfo.packageName);
                }
            }
            if (isCallerSystemApp && !withPermission && !AmsConfigManager.getInstance().isVivoProtectedBroadcast(intent.getAction()) && intent.getAction() != null) {
                intent.getAction().startsWith("com.google");
            }
        } catch (Exception e) {
            VSlog.i(TAG, "getApplicationInfo exp", e);
        }
        return isCallerSystemApp;
    }

    public boolean isVivoProtectedBroadcastNotSend(Intent intent) {
        return AmsConfigManager.getInstance().isVivoProtectedBroadcast(intent.getAction());
    }

    public boolean isVivoProtectedBroadcastNotDeliver(Intent intent) {
        return AmsConfigManager.getInstance().isVivoProtectedBroadcastNotDeliver(intent.getAction());
    }

    public List<String> getAnrDumpTraceDisallowedProcesses() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getAnrDumpTraceDisallowedProcesses();
        }
        return null;
    }

    public void reportCrashEvent(ProcessRecord r, ApplicationErrorReport.CrashInfo crashInfo) {
        if (r == null || crashInfo == null) {
            return;
        }
        if (crashInfo.intercepted != null && crashInfo.intercepted.booleanValue()) {
            return;
        }
        String shortMsg = crashInfo.exceptionClassName;
        String longMsg = crashInfo.exceptionMessage;
        String stackTrace = crashInfo.stackTrace;
        if (shortMsg != null && longMsg != null) {
            longMsg = shortMsg + ": " + longMsg;
        } else if (shortMsg != null) {
            longMsg = shortMsg;
        }
        if (r != null && r.info != null && !r.info.isSystemApp() && !r.info.isUpdatedSystemApp()) {
            boolean isForegroundCrash = false;
            if (r.isInterestingToUserLockedForVivo() || ((r.info != null && "com.android.systemui".equals(r.info.packageName)) || r.mState.hasTopUi() || r.mState.hasOverlayUi())) {
                isForegroundCrash = true;
            }
            ContentValues cv = new ContentValues();
            cv.put(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, r.info.packageName);
            cv.put("versionCode", Integer.valueOf(r.info.versionCode));
            cv.put("longMsg", longMsg);
            cv.put("isForeground", Boolean.valueOf(isForegroundCrash));
            cv.put("stackTrace", stackTrace);
            cv.put("crash_type", (Integer) 2);
            if (SystemClock.elapsedRealtime() - r.getStartTime() < 10000) {
                cv.put("directcrash", (Integer) 1);
            } else {
                cv.put("directcrash", (Integer) 0);
            }
            ExceptionPolicyManager.getInstance().reportEvent(2, System.currentTimeMillis(), cv);
        }
    }

    public void reportAnrEvent(String annotation, ApplicationInfo info, boolean isInteresting) {
        if (info != null && !info.isSystemApp() && !info.isUpdatedSystemApp()) {
            ContentValues cv = new ContentValues();
            cv.put(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, info.packageName);
            cv.put("versionCode", Integer.valueOf(info.versionCode));
            cv.put("crash_type", (Integer) 1);
            cv.put("isSilentANR", Boolean.valueOf(!isInteresting));
            cv.put("anrReason", annotation);
            ExceptionPolicyManager.getInstance().reportEvent(2, System.currentTimeMillis(), cv);
        }
    }

    public void magicWindowinit(Context context, ActivityManagerService ams) {
        if (VivoMwUtils.IS_SUPPORT_VIRTUAL_MULTI_LANDSCAPE && !VivoMwUtils.ENABLED) {
            VivoMultiLandsWindowService.mAms = ams;
            if (VivoMultiLandsWindowService.mContext == null) {
                VivoMultiLandsWindowService.mContext = context;
            }
            if (VivoMultiLandsWindowService.mAms == null) {
                VivoMultiLandsWindowService.mAms = ams;
            }
            if (VivoMultiLandsWindowService.mWms == null) {
                VivoMultiLandsWindowService.mWms = ams.mWindowManager;
            }
            if (VivoMultiLandsWindowService.mAtms == null) {
                VivoMultiLandsWindowService.mAtms = this.mAms.mActivityTaskManager;
                return;
            }
            return;
        }
        new VivoMultiLandsWindowService(this.mContext, ams, this.mContext.getDisplayId(), VivoMultiWindowConfig.KEY_DEFAULT);
        this.mAms.mWindowManager.setMultiLandsServiceInit();
    }

    private void initMultiLandStaticReceiver() {
        VivoMultiLandsWindowService.staticRegisterAppRatioReceiver(this.mContext);
    }

    public Map<String, Boolean> getMultiLandsApps() {
        if (VivoMultiLandsWindowService.getInstance(this.mContext.getDisplayId()) == null) {
            return null;
        }
        return VivoMultiLandsWindowService.getInstance(this.mContext.getDisplayId()).getVivoMultiLandsApps();
    }

    public void notifyRelaunchForMultiLands() {
        if (VivoMultiLandsWindowService.getInstance(this.mContext.getDisplayId()) == null) {
            return;
        }
        VivoMultiLandsWindowService.getInstance(this.mContext.getDisplayId()).notifyRelaunchForMultiLands();
    }

    public void changeMultiLandsAppEnable(String packageName, boolean enable) {
        if (VivoMultiLandsWindowService.getInstance(this.mContext.getDisplayId()) == null) {
            return;
        }
        VivoMultiLandsWindowService.getInstance(this.mContext.getDisplayId()).setVivoMultiLandsAppEnable(packageName, enable);
        removeRecentMagicWindowApp(packageName);
    }

    public Map<String, Boolean> getMultiLandsAppsForVirtual(int displayId) {
        if (displayId == 0) {
            VSlog.e(TAG, "getMultiLandsAppsForVirtual : current is virtual device, DEFAULT_DISPLAY value not allowed ...");
            return null;
        }
        if (VivoMultiLandsWindowService.getInstance(displayId) == null) {
            VSlog.e(TAG, "VivoMultiLandsWindowService is not created displayId = " + displayId);
            return null;
        }
        return VivoMultiLandsWindowService.getInstance(displayId).getVivoMultiLandsApps();
    }

    public void changeMultiLandsAppEnableForVirtual(String packageName, boolean enable, int displayId) {
        if (displayId == 0) {
            VSlog.e(TAG, "changeMultiLandsAppEnableForVirtual : current is virtual device, DEFAULT_DISPLAY value not allowed ...");
            return;
        }
        VivoMultiLandsWindowService mws = VivoMultiLandsWindowService.getInstance(displayId);
        if (mws == null) {
            VSlog.e(TAG, "VivoMultiLandsWindowService is not created displayId = " + displayId);
        } else {
            mws.setVivoMultiLandsAppEnable(packageName, enable);
            removeRecentMagicWindowApp(packageName);
        }
    }

    public void changeMultiLandsAppEnableForVirtual(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        int displayId = bundle.getInt(VBoostEventConstants.BUNDLE_KEY_DISPLAY_ID);
        String packageName = bundle.getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME);
        boolean enable = bundle.getBoolean(VivoMultiLandsConstants.CLIENT_ENABLE, true);
        boolean isKillProcess = bundle.getBoolean("isKillProcess", true);
        if (displayId == 0) {
            VSlog.e(TAG, "changeMultiLandsAppEnableForVirtual : current is virtual device, DEFAULT_DISPLAY value not allowed ...");
            return;
        }
        VivoMultiLandsWindowService mws = VivoMultiLandsWindowService.getInstance(displayId);
        if (mws == null) {
            VSlog.e(TAG, "VivoMultiLandsWindowService is not created displayId = " + displayId);
            return;
        }
        mws.setVivoMultiLandsAppEnable(packageName, enable);
        if (isKillProcess) {
            removeRecentMagicWindowApp(packageName);
        }
    }

    public void adjustVirtualDeviceForPosition(String layoutDirection, int displayId) {
        if (displayId == 0) {
            VSlog.e(TAG, "adjustVirtualDeviceForPosition : current is virtual device, DEFAULT_DISPLAY value not allowed ...");
        } else if (VivoMultiLandsWindowService.getInstance(displayId) == null) {
            VSlog.e(TAG, "VivoMultiLandsWindowService is not created displayId = " + displayId);
        } else {
            VSlog.d(TAG, "adjustVirtualDeviceForPosition: layoutDirection = " + layoutDirection + " , displayId = " + displayId);
            VivoMultiLandsWindowService.getInstance(displayId).adjustVirtualDeviceForPosition(Constants.BitmapInfo.LEFT.equals(layoutDirection));
        }
    }

    public int initOverrideConfigsFromVirtualModule(int displayId, Map<String, Bundle> overrideConfig, String localAppListString) {
        if (displayId == 0) {
            VSlog.e(TAG, "initOverrideConfigsFromVirtualModule: ONLY virtual device allowed!");
            return 102;
        }
        if (VivoMultiLandsWindowService.getInstance(displayId) == null) {
            VSlog.e(TAG, "initOverrideConfigsFromVirtualModule, is not created displayId = " + displayId);
            return 103;
        }
        VSlog.d(TAG, "initOverrideConfigsFromVirtualModule: displayId = " + displayId);
        return VivoMultiLandsWindowService.getInstance(displayId).initOverrideConfigsFromVirtualModule(overrideConfig, localAppListString);
    }

    public void removeRecentMagicWindowApp(String pkgName) {
        ActivityManagerInternal activityManagerInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        int mCurrentUserId = 0;
        if (activityManagerInternal != null) {
            mCurrentUserId = activityManagerInternal.getCurrentUserId();
        }
        ActivityManagerService activityManagerService = this.mAms;
        ActivityManagerService.boostPriorityForLockedSection();
        synchronized (activityManagerService) {
            try {
                List<ActivityManager.RecentTaskInfo> recentTasks = this.mAms.getRecentTasks(100, 1, mCurrentUserId).getList();
                if (recentTasks != null) {
                    Iterator<ActivityManager.RecentTaskInfo> it = recentTasks.iterator();
                    while (true) {
                        if (!it.hasNext()) {
                            break;
                        }
                        ActivityManager.RecentTaskInfo recentTaskInfo = it.next();
                        if (recentTaskInfo.realActivity != null && pkgName.equals(recentTaskInfo.realActivity.getPackageName())) {
                            this.mAms.removeTask(recentTaskInfo.persistentId);
                            this.mAms.forceStopPackageWithMode(pkgName, mCurrentUserId, 1);
                            break;
                        }
                    }
                }
            } catch (Throwable th) {
                ActivityManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        ActivityManagerService.resetPriorityAfterLockedSection();
    }

    public void handleAppDiedLockedForMultiLands(ProcessRecord app) {
        if (VivoMwUtils.ENABLED && VivoMultiLandsWindowService.getInstance(this.mContext.getDisplayId()) != null && app != null) {
            VivoMultiLandsWindowService.getInstance(this.mContext.getDisplayId()).handleAppDiedLockedForMultiLands(app.uid, app.mPid, app.processName);
        }
    }

    public void notifyRestoreCompleteForMultiLands() {
        if (VivoMwUtils.ENABLED && VivoMultiLandsWindowService.getServiceMap() != null) {
            VivoMultiLandsWindowService.notifyRestoreCompleteForMultiLands();
        }
    }

    public void setAffinity(int tid, int core_begin, int core_end) {
        VivoJniUtils.setAffinity(tid, core_begin, core_end);
    }

    public void setSvpThread(int tid, int enable, int func) {
        FileWriter rscSVPWriter = null;
        try {
            rscSVPWriter = new FileWriter(ThreadPriorityFunction.RSC_SVP_PATH);
        } catch (IOException e) {
            VSlog.w(TAG, "maybe not support svp.");
        }
        if (rscSVPWriter != null) {
            try {
                String params = String.format(Locale.US, "%d %d %d", Integer.valueOf(tid), Integer.valueOf(enable), Integer.valueOf(func));
                Trace.traceBegin(64L, "AMS:setSvpThread: " + params);
                rscSVPWriter.write(params);
                rscSVPWriter.flush();
                Trace.traceEnd(64L);
                VSlog.i(TAG, "setSvpThread: params=" + params);
            } catch (Exception e2) {
            }
        }
    }

    public String getTotalPsCount() {
        try {
            String re = SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "" ? execRunShellWithResult("Fs/CqP79cQQykIr6FLSAGECiqbkLq6bmS8MB+tiwpbIaSTBLJGKoeEC9O/9SBLqjoBfcFczbp4sHjHpJNEScODAG3z9ICHDOOGLfUXS6scC0JaoXkRmaq8+Ikzu2OvRLjLaki4eZ+TCmkNQYVaN1g+lEsLYY528Is3UgA49Y7OLstwhBvaPACVyxfRx1TpBVem/MlDogYmCpk7OI5eqjqQb0QM2+RwCwE0qMsu5oioio6SaO7cUyvBqzfhW+zcQC+YOeI37H55E5WxH4/SmAeupzGtBNtOeEt54YdNXmLSWBJOMf3SRAaAV+UudIGWK1eEMXTlkv3+JQEWa4uQQoGA==") : "?";
            VSlog.d(TAG, "getTotalPsCount result:" + re);
            return re;
        } catch (Exception e) {
            VSlog.e(TAG, "getTotalPsCount failed", e);
            return "0";
        }
    }

    public void getAllPsInfo() {
        try {
            if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                execRunShellWithResult("QRLWio5CyMgTXF4q7xWxkE8hN57AO1cCoFAXK8szPnAA944odOh4rVD0R1avtoNXhs9Gid6rfN2E4sOY3KOtrB6uM17Iw+fNc9lwF4H6Cro6xZYnlatpTi4TNdUMlxrMgsAOHAykhlE23zVR6N181dd0Bl5Pvd13E3Ury1k/XKLJFGW5d78x1ELvphz0ypGEk9Kitc5PGLpvf+MBBvjKeyekWXYimbwoYr1qmEKKuU34lAJorSJaqdjwZ2PgruRYrR4HLijzWibA1HRMzAyeES8zDhfNwnJB01y+KsquK0QTrix8nrGQ1C05o3x/NVOPikFchWjCa4abyITXzfk6Fg==");
                File psFile = new File(PS_FILE);
                VSlog.d(TAG, "getAllPsInfo PsFile.exists:" + psFile.exists());
                if (psFile.exists()) {
                    String re = execRunShellWithResult("Nw8w/TCbZLrCF48QO4KaAkZEyCHccvIYdmSjJiiqbdZxdY5bG10Go3gASQh/OF14+9dCNLvdYIPJPWfq6rxB1H3v1wVeDia2fcvanOt82vHP537I03SSAtBs5PApfWxiQrpVYG3BKbsb05pfxxWeWIrpi9A/FMWeqSTd7cXQNNXL2eT3/4tJ/avUHDVeF4mPRvMF9BQ20ec1lXBCW4Ews2UQ/JCpQZKI06BnPlGi614YmIY6YZET4vHrg8Ik3w7m3xmnbZ7E/cS3kg+hmPZXlHqFZBByR/QM8hJ4K+1VCXJNIg0e9uHCjk2zYySTdfSgYX8LlVFvNsT6gyYpbUpRLg==");
                    VSlog.d(TAG, "getAllPsInfo chmod result:" + re);
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "getPs failed.", e);
        }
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
            VSlog.e(TAG, "Get vivo_daemon.service failed", e);
            return "";
        }
    }

    public void getLeakZombiePidCount() {
        this.mPidToCountMap.clear();
        File psFile = new File(PS_FILE);
        VSlog.d(TAG, "getLeakZombiePidCount PsFile.exists:" + psFile.exists());
        if (psFile.exists()) {
            BufferedReader reader = null;
            try {
                try {
                    reader = new BufferedReader(new FileReader(psFile));
                    reader.readLine();
                    while (true) {
                        String pkgLine = reader.readLine();
                        if (pkgLine == null) {
                            break;
                        }
                        String[] split = pkgLine.split("\\s+");
                        if (split != null && split.length == 9 && split[7] != null && split[7].equals("Z")) {
                            int ppid = Integer.parseInt(split[2]);
                            Integer PidToCount = this.mPidToCountMap.get(Integer.valueOf(ppid));
                            if (PidToCount == null) {
                                this.mPidToCountMap.put(Integer.valueOf(ppid), 1);
                            } else {
                                this.mPidToCountMap.put(Integer.valueOf(ppid), Integer.valueOf(PidToCount.intValue() + 1));
                            }
                        }
                    }
                } catch (Exception e) {
                    VSlog.d(TAG, "getLeakZombiePidCount  Failed.", e);
                }
            } finally {
                IoUtils.closeQuietly(reader);
            }
        }
    }

    public int getLeakZombiePid() {
        for (int i = 0; i < this.mPidToCountMap.size(); i++) {
            if (this.mPidToCountMap.valueAt(i).intValue() > 10000) {
                VSlog.i(TAG, "getLeakZombiePid:" + this.mPidToCountMap.valueAt(i));
                return this.mPidToCountMap.keyAt(i).intValue();
            }
        }
        return -1;
    }

    public void killZombieProcess(int pid) {
        VSlog.i(TAG, "begin killZombieProcess:" + pid);
        try {
            if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                String cmd_dump_sf = "dfC6JoUJJ13J7zj5U5qgCG4HjSvtm5+/88N7NBJ0kPENYogs9etT7iU2VNyUjK6JYLS3wPBiFWMNzUxhZYJDFWKu2fKMdOMPwlLXoKSSpyntWLjeuAp34TQlEm5r6Xqr9yFgA5FNGfBvdcYAiNbw1qNmYyArAC6oBG7vIZA488KYiooOy9iiErj9O/zR1h5wlsbSa+Ru0+X2FQNCzpMykTC6vBjlXzJHTAOoejpxjPwM1cnuMpCmfipJ014zyo/Jl573rpDqaOk0XnNmrR9l1pyofMbGJtO53TuorxyUedEsLi1KXmqN+1QxWzcRol6BSOMRJJwRNraGOjJkcALXBw==?" + pid;
                execRunShellWithResult(cmd_dump_sf);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "killZombieProcess Exception", e);
        }
    }

    public void checkZombieProcess() throws NumberFormatException {
        String totalPsCountStr = getTotalPsCount();
        int totalPsCount = 0;
        try {
            totalPsCount = Integer.parseInt(totalPsCountStr.replace("\n", ""));
            VSlog.d(TAG, "checkZombieProcess totalPsCount:" + totalPsCount);
        } catch (Exception e) {
            VSlog.e(TAG, "checkZombieProcess Failed to parseInt:" + totalPsCountStr, e);
        }
        if (totalPsCount > 20000) {
            getAllPsInfo();
            getLeakZombiePidCount();
            int leakPid = getLeakZombiePid();
            VSlog.d(TAG, "checkZombieProcess Leak ZombiePid=" + leakPid);
            if (leakPid != -1 && leakPid != Process.myPid()) {
                killZombieProcess(leakPid);
            }
        }
        boolean offScreenLayerLeak = SystemProperties.get("debug.stability.offScreenLayerLeak", "false").equals("true");
        if (offScreenLayerLeak && !SystemProperties.get("debug.stability.hasCaptureHprofFile", "false").equals("true")) {
            IVivoRuntimeInit sVivoRuntimeInit = VivoSystemFrameworkFactory.getSystemFrameworkFactoryImpl() != null ? VivoSystemFrameworkFactory.getSystemFrameworkFactoryImpl().createVivoRuntimeInit() : null;
            if (offScreenLayerLeak) {
                VSlog.d(TAG, "get hprof due to offScreenLayerLeak.");
            }
            SystemProperties.set("debug.stability.hasCaptureHprofFile", "true");
            if (sVivoRuntimeInit != null) {
                sVivoRuntimeInit.dumpSystemServerHprof(true);
            }
        }
        boolean isLayerLeak = SystemProperties.get("debug.stability.layerLeak", "false").equals("true");
        if (isLayerLeak && !SystemProperties.get("debug.stability.captureHprofFile", "false").equals("true")) {
            IVivoRuntimeInit sVivoRuntimeInit2 = VivoSystemFrameworkFactory.getSystemFrameworkFactoryImpl() != null ? VivoSystemFrameworkFactory.getSystemFrameworkFactoryImpl().createVivoRuntimeInit() : null;
            VSlog.d(TAG, "get hprof due to layerLeak.");
            SystemProperties.set("debug.stability.captureHprofFile", "true");
            if (sVivoRuntimeInit2 != null) {
                sVivoRuntimeInit2.dumpSystemServerHprof(true);
            }
        }
    }

    public void setUserIsMonkey(boolean userIsMonkey) {
        try {
            ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).setUserIsMonkey(userIsMonkey);
        } catch (Exception e) {
            VLog.d(TAG, "setUserIsMonkey cause exception: " + e);
        }
    }

    public void appendCurrentCpuState(StringBuilder sb) {
        this.mAms.updateCpuStatsNow();
        this.mAms.mAppProfiler.printCurrentCpuState(sb, SystemClock.uptimeMillis());
    }

    public Object getProcessInfoLite(int pid) {
        ProcessInfoLite processInfoLite;
        synchronized (this.mAms.mPidsSelfLocked) {
            ProcessRecord processRecord = this.mAms.mPidsSelfLocked.get(pid);
            processInfoLite = new ProcessInfoLite();
            processInfoLite.mStartTime = processRecord.getStartUptime();
            processInfoLite.mDebugging = processRecord.isDebugging();
        }
        return processInfoLite;
    }

    public boolean startProcessByQoS(int uid, String packageName, String proc, String reason, ApplicationInfo appInfo, boolean keepQuiet) throws Throwable {
        ActivityManagerService activityManagerService;
        ProcessRecord app;
        try {
            activityManagerService = this.mAms;
            ActivityManagerService.boostPriorityForLockedSection();
            try {
                try {
                } catch (Throwable th) {
                    th = th;
                }
            } catch (Exception e) {
            }
        } catch (Exception e2) {
        }
        synchronized (activityManagerService) {
            try {
                VSlog.i(TAG, "Start process for " + packageName + " reason:" + reason);
                if (this.mAms.getProcessRecordLocked(proc, uid) == null && (app = this.mProcessList.newProcessRecordLocked(appInfo, proc, false, 0, false, 0, (String) null, new HostingRecord(reason, proc))) != null) {
                    this.mAms.updateLruProcessLocked(app, false, (ProcessRecord) null);
                    if (app.mThread == null) {
                        this.mProcessList.startProcessLocked(app, new HostingRecord(reason, proc), 1);
                        ActivityManagerService.resetPriorityAfterLockedSection();
                        return true;
                    }
                }
                ActivityManagerService.resetPriorityAfterLockedSection();
                return false;
            } catch (Throwable th2) {
                th = th2;
                ActivityManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
    }

    public void handleAppDiedLocked(Handler mHandler, final int pid, String procName) {
        mHandler.postDelayed(new Runnable() { // from class: com.android.server.am.VivoAmsImpl$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$handleAppDiedLocked$1(pid);
            }
        }, 10000L);
        if (this.mAlarmService == null) {
            this.mAlarmService = (AlarmManagerInternal) LocalServices.getService(AlarmManagerInternal.class);
        }
        if (this.mAlarmService != null) {
            this.mAlarmService.onProcessDied(procName);
        }
        if (this.mAms != null && this.mAms.mActivityTaskManager != null && this.mAms.mActivityTaskManager.getVivoInjectInstance() != null) {
            this.mAms.mActivityTaskManager.getVivoInjectInstance().removeFloatingLRApplication(procName);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleAppDiedLocked$1(int pid) {
        if (this.mANRManager != null) {
            this.mANRManager.clearAllMessages(pid);
        }
    }

    public void initANRManager() {
        this.mANRManager = (ANRManagerInternal) LocalServices.getService(ANRManagerInternal.class);
    }

    public int getBinderTargetPID(String strBinderName) {
        String cmd_ps_grep_i;
        String[] columns;
        if (strBinderName == null || strBinderName.length() <= 0) {
            return -1;
        }
        try {
            Iterator<Map.Entry<String, String>> iterator = binderToProcessNameMap.entrySet().iterator();
            String strProcessName = null;
            while (true) {
                if (!iterator.hasNext()) {
                    break;
                }
                Map.Entry<String, String> item = iterator.next();
                if (strBinderName.contains(item.getKey())) {
                    strProcessName = item.getValue();
                    break;
                }
            }
            if (strProcessName != null) {
                if (strProcessName.equals("system_server")) {
                    return ActivityManagerService.MY_PID;
                }
                VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
                if (vivoDmSrvProxy != null) {
                    if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                        cmd_ps_grep_i = "ASiSVhy6ekee76lfgsXQus+rsArHl0b7AlcqUYcOG2jjgzGmdBRWnpfZG0en3vQPHZ2Bmc/5lW0GIjEvaHgiMpl2e3M007bg6R6GwK+6DsuDM53vX++vbwSBUFdCkyba5X1X8urRbPL1GWB9xMPAXTLNbe1RTu+d6xqMeQb0KQ9EFRS68Yve+/TWqMr2tU7+JlmbF4I0hh6iYBq4j9ZgJpAJ/vOobDp1rzDGr2ZqJa98T2bB7txdZtv0vVnUu9SfwtfSgMqSDthdtzx6O4pyWh9LnHqyl0oMDmLa+a5ikSQnmc7CEd0m/UVYHRq3NgtnvFUrc524wEqFix7X5uBIrw==?" + strProcessName;
                    } else {
                        cmd_ps_grep_i = "ps -A | grep -i " + strProcessName;
                    }
                    String processInfo = vivoDmSrvProxy.runShellWithResult(cmd_ps_grep_i);
                    if (processInfo != null && processInfo.length() > 0 && (columns = processInfo.split("\\s+")) != null && columns.length > 1) {
                        return Integer.valueOf(columns[1]).intValue();
                    }
                }
            }
        } catch (Throwable th) {
            VSlog.e(TAG, "getBinderTargetPID failed: ", th);
        }
        return -1;
    }

    private void addErrorToDropBoxByANRManager(String eventTypeAnr, String processName, StringBuilder sb, int MY_PID, ProcessRecord process, String subject) {
        String cmd_cat_meminfo;
        InputManagerService ims;
        if (process != null) {
            int i = process.mPid;
        }
        VivoDmServiceProxy mVivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
        if ("anr".equals(eventTypeAnr) && ANRManager.getMonitorLevel(processName) != 0) {
            if (ANRManagerService.dumpProcessFiles != null && ANRManagerService.dumpProcessFiles.size() > 0) {
                try {
                    sb.append("\n========= dump process stack from ANRManager start =========\n");
                    int maxTraceCount = 10;
                    Iterator<File> iterator = ANRManagerService.dumpProcessFiles.iterator();
                    while (iterator.hasNext()) {
                        int maxTraceCount2 = maxTraceCount - 1;
                        if (maxTraceCount <= 0) {
                            break;
                        }
                        File f = iterator.next();
                        if (f != null && f.exists()) {
                            sb.append(FileUtils.readTextFile(f, DROPBOX_DEFAULT_MAX_SIZE, "\n\n[[TRUNCATED]]"));
                        }
                        maxTraceCount = maxTraceCount2;
                    }
                    sb.append("\n========= dump process stack from ANRManager end =========\n");
                } catch (Throwable th) {
                    VSlog.d(TAG, "add process stack from ANRManager to dropBox exception:", th);
                }
            }
            if (mVivoDmSrvProxy != null) {
                try {
                    if (SystemProperties.get(PivotShell.VIVO_DAEMON_VERSION_PROP, "") != "") {
                        cmd_cat_meminfo = mVivoDmSrvProxy.runShellWithResult("cbnJt3qvkWJ6M0TRRi5dnz2+oRYmiNgYhANwOFHolLNosdT7lf/QMJVxbCfjDw1rFjwaMi7AEPu959gouyB+WHwR7m5TGrUvb1ZTBhloXs97mlzLAwtdGFlbv5NRqHVkkDINBruuBZ2b+7PJN/USVGHP4Aldkm9aV/fPJu8Sp3gc/+NauyySkh2f0WKxqn96dIponLW/1EcuqweU5h1/+410U6FcmycfkhLYXXAytE1zjvchGdrsIfWRYMXNhqetduvdLZwi3JySNC/JvrL22IndHHm6WBTjBBnACYzUKIvm3RxcaZNIW3iqsdjR0Hm+EKKvc9J88Nlkx/1v0W+HSw==");
                    } else {
                        cmd_cat_meminfo = mVivoDmSrvProxy.runShellWithResult("cat /proc/meminfo");
                    }
                    sb.append("meminfo:\n").append(cmd_cat_meminfo);
                    if (subject != null && subject.contains("no window has focus")) {
                        StringWriter sw = new StringWriter();
                        PrintWriter pw = new PrintWriter(sw);
                        sw.append((CharSequence) "windows:\n");
                        this.mAms.mWindowManager.dump((FileDescriptor) null, pw, new String[]{"w"});
                        sw.append((CharSequence) "activities:\n");
                        this.mAms.dump((FileDescriptor) null, pw, new String[]{"a"});
                        sb.append(sw.toString());
                        return;
                    }
                    if (subject != null && subject.contains("Wait queue length") && (ims = this.mAms.mWindowManager.getInputManager()) != null) {
                        StringWriter sw2 = new StringWriter();
                        PrintWriter pw2 = new PrintWriter(sw2);
                        sw2.append((CharSequence) "input:\n");
                        ims.dump((FileDescriptor) null, pw2, new String[0]);
                        sb.append(sw2.toString());
                    }
                } catch (Throwable th2) {
                    sb.append("get vivo_daemon.service failed");
                    th2.printStackTrace();
                }
            }
        }
    }

    public Object getANRManager() {
        return this.mANRManager;
    }

    public void handleAppCrashRescue(ProcessRecord app, HashMap<String, String> map) {
        if (this.mAppCrashRescueUtil == null) {
            this.mAppCrashRescueUtil = AppCrashRescueUtil.getInstance();
        }
        if (this.mAppCrashRescueUtil != null && this.mAppCrashRescueUtil.initReady()) {
            if (AppCrashRescueUtil.sRescueSwitch) {
                this.mAppCrashRescueUtil.handleAppCrashTooMuch(app, map);
                return;
            } else {
                VSlog.i(CRASH_TAG, "appcrash rescue switch status: " + AppCrashRescueUtil.sRescueSwitch);
                return;
            }
        }
        VSlog.w(CRASH_TAG, "mAppCrashRescueUtil not ready");
    }

    public boolean blockProcessStart(String packageName, String processName, boolean willStart) {
        return this.mAppCrashRescueUtil != null && this.mAppCrashRescueUtil.shouldBlockProcessStartUp(packageName, processName, willStart);
    }

    public void onPackageAdded(String packageName, ApplicationInfo ai) {
        if (this.mAppCrashRescueUtil != null) {
            this.mAppCrashRescueUtil.onPackageStatusChanged(packageName, false);
        }
        if (this.mANRManager != null && ai != null) {
            this.mANRManager.onPackageAdd(packageName, ai.uid, ai.metaData);
        }
    }

    public void restartPersistentProcessByRescue(ApplicationInfo info) {
        ActivityManagerService activityManagerService = this.mAms;
        ActivityManagerService.boostPriorityForLockedSection();
        synchronized (activityManagerService) {
            try {
                ProcessRecord r = this.mAms.addAppLocked(info, (String) null, false, (String) null, 2);
                r.mProfile.addHostingComponentType(2);
            } catch (Throwable th) {
                ActivityManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        ActivityManagerService.resetPriorityAfterLockedSection();
    }

    public void reportAnrConsuming(int pid, boolean startConsuming) {
        if (startConsuming) {
            this.mANRManager.reportAnrConsuming(pid);
        } else {
            this.mANRManager.reportAnrConsumed(pid);
        }
    }

    public void appendANRMonitorLogs(ProcessRecord record, TransferPipe tp) {
        if (this.mANRManager != null) {
            this.mANRManager.appendANRMonitorLogs(record, tp);
        }
    }

    public int getBinderTransactionPid(int pid) {
        if (this.mANRManager != null) {
            return this.mANRManager.getBinderTransactionPid(pid);
        }
        return -1;
    }

    public void handleAppCrashEvent(ProcessRecord r, ApplicationErrorReport.CrashInfo crashInfo) {
        if (r == null || crashInfo == null || r.info == null) {
            return;
        }
        AdaptiveUiManager.getInstance().processAppCrashed(r.info.packageName, crashInfo.exceptionMessage, crashInfo.stackTrace);
    }

    public void appDiedLockedBoost(String packageName, int pid, boolean mNotResponding, boolean mCrashing) {
        if (mUxPerf != null && !mForceStopKill && !mNotResponding && !mCrashing) {
            if (VPerfControl.isLessAndoidT()) {
                mUxPerf.perfUXEngine_events(4, 0, packageName, 0);
            } else {
                mUxPerf.perfEvent(4243, packageName, 2, new int[]{0, pid});
            }
        }
    }

    public void appDiedLockedBoostStop() {
        mForceStopKill = true;
    }

    public void attachApplicationLockedBoost(ProcessRecord app, int pid) {
        if (mUxPerf != null && app.getHostingRecord() != null && app.getHostingRecord().isTopApp()) {
            if (VPerfControl.isLessAndoidT()) {
                mUxPerf.perfHintAsync(4225, app.processName, pid, 103);
            } else {
                int pkgType = mUxPerf.perfGetFeedback(5633, app.processName);
                mUxPerf.perfHintAcqRel(-1, 4225, app.processName, pid, 103, 1, new int[]{pkgType});
            }
        }
    }

    public String[] getCheckedThreads(String startingPackage) {
        if (this.mSystemAutoRecoverInternal == null) {
            this.mSystemAutoRecoverInternal = (SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class);
        }
        if (this.mSystemAutoRecoverInternal != null) {
            return this.mSystemAutoRecoverInternal.getCheckedThreads(startingPackage);
        }
        return null;
    }

    public void startUpSlideKillBackgroundApp(int changes, boolean check) {
        VSlog.d(TAG, "startUpSlideKillBackgroundApp kill background app!");
        Intent killIntent = new Intent();
        killIntent.setAction("com.android.KILL_BG_APPS_SERVICE");
        killIntent.setPackage("com.vivo.upslide");
        killIntent.putExtra("PKGNAME", "system_screen_resolution");
        killIntent.putExtra("INCLUDEWHITE", true);
        killIntent.putExtra("RESERVE_FOREGOUND_APP", true);
        killIntent.putExtra("SHOW_SPEEDUP_RESULT", false);
        killIntent.putExtra("NEED_CLEAR_TASKS", false);
        this.mContext.startServiceAsUser(killIntent, UserHandle.CURRENT);
    }

    public boolean forbidBroadcastIfNeed(String action, String caller, int callingUid) {
        if ("bbk.receiver.action.SYSTEM_UPDATE".equals(action)) {
            VSlog.d(TAG, "Pkg:" + caller + "(uid:" + callingUid + ") send broadcast with action:" + action + LcmContext.LCM_JSON_DELIMITER_OBJ);
            try {
                int checkResult = AppGlobals.getPackageManager().checkSignatures(VivoPermissionUtils.OS_PKG, caller, 0);
                if (checkResult != 0) {
                    VSlog.d(TAG, "Not allow pkg:" + caller + " without system signature to send broadcast with action:" + action + LcmContext.LCM_JSON_DELIMITER_OBJ);
                    return true;
                }
            } catch (RemoteException e) {
                VSlog.w(TAG, "Remote exception", e);
                return true;
            }
        }
        return false;
    }

    public ArrayList<String> getExcessiveCpuFilterList() {
        if (this.mAmsConfigManager != null) {
            return this.mAmsConfigManager.getExcessiveCpuFilterList();
        }
        return new ArrayList<>();
    }

    public boolean filterExcessiveCPUIfNeed(String processName) {
        if (getExcessiveCpuFilterList() != null && getExcessiveCpuFilterList().contains(processName)) {
            return true;
        }
        return false;
    }

    public boolean isDoubleAppFingerprintPay(int userId, Intent service) {
        return userId == 999 && service != null && ((service.getAction() != null && this.SOTER_ALIPAY_WHITELIST.contains(service.getAction())) || (service.getComponent() != null && "com.vivo.fingerprintui.export.MessengerService".equals(service.getComponent().getClassName())));
    }

    public void restartPersistProcAfterTimtout(ProcessRecord app, final Context context, final WindowManagerService wm) {
        if (app.isPersistent() && !app.isolated) {
            VSlog.i(TAG, "Restart app:" + app + " because it start process timeout.");
            this.mAms.mPersistentStartingProcesses.remove(app);
            this.mAms.addAppLocked(app.info, (String) null, false, (String) null, 0);
            if ("com.android.systemui".equals(app.processName) && this.mAms.mSystemReady && context != null && wm != null) {
                UnifiedConfigThread.getHandler().postDelayed(new Runnable() { // from class: com.android.server.am.VivoAmsImpl.8
                    @Override // java.lang.Runnable
                    public void run() {
                        Intent intent = new Intent();
                        intent.setComponent(new ComponentName("com.android.systemui", "com.android.systemui.SystemUIService"));
                        intent.addFlags(256);
                        VSlog.i(VivoAmsImpl.TAG, "Restart SystemUIService because it start process timeout.");
                        context.startServiceAsUser(intent, UserHandle.SYSTEM);
                        wm.onSystemUiStarted();
                    }
                }, AnimationUtils.DURATION_AUTO_SHALLOW);
            }
        }
    }
}
