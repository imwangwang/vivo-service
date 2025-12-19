package com.android.server.alarm;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.IActivityManager;
import android.app.IAlarmListener;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.app.admin.VivoPolicyManagerInternal;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.FtBuild;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.WorkSource;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.AtomicFile;
import android.util.SparseArray;
import android.util.Xml;
import com.android.internal.util.XmlUtils;
import com.android.modules.utils.TypedXmlPullParser;
import com.android.modules.utils.TypedXmlSerializer;
import com.android.server.IoThread;
import com.android.server.LocalServices;
import com.android.server.alarm.AlarmManagerService;
import com.android.server.alarm.AlarmStore;
import com.android.server.alarm.VivoAlarmMgrServiceImpl;
import com.android.server.am.VivoAmsUtils;
import com.android.server.am.frozen.stats.ImAppTcpStatsCallback;
import com.android.server.display.color.displayenhance.DataReportNova;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.power.stats.StoreUtils;
import com.android.server.wm.VCD_FF_1;
import com.vivo.common.utils.VLog;
import com.vivo.framework.pem.VivoStats;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.nps.statistics.FwNpsMetricsReporter;
import com.vivo.services.proxy.ProxyConfigs;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.security.server.VivoPermissionUtils;
import com.vivo.services.timezone.TZManagerService;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.lang.reflect.Array;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import libcore.io.IoUtils;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoAlarmMgrServiceImpl implements IVivoAlarmMgrService {
    private static final String DATE_FORMAT_PATTERN = "yyyy-MM-dd HH:mm:ss:SSS";
    public static boolean DEBUG_DUMP = false;
    private static final long DEFAULT_ALARM_INTERVAL = 300000;
    private static final long EARLY_TIME = 180000;
    public static final boolean IS_ENG;
    public static boolean IS_LOG_CTRL_OPEN = false;
    private static final int MAX_PERIODICALLY_ALARM_INTERVEL = 900000;
    private static final long MIN_PERIODICALLY_ALARM_INTERVEL = 60000;
    public static final int MSG_CHECK_TIME_TICK_IS_TIMEOUT = 1000;
    public static final int MSG_DO_SOME_INIT = 1002;
    private static final int MSG_ON_PROC_DIED = 1003;
    private static final List<String> POWEROFF_ALARM_WHITELIST;
    public static final String TAG = "AlarmManager";
    public static final String TAG_MORE_LOG = "AlarmManager_Log";
    private static final String TIMEZONE_LOG_TAG = "time_zone_detector";
    static int mInterceptGMSalarm;
    private static VivoAlarmMgrServiceImpl mVivoAlarmMgrServiceImpl;
    static boolean sALARM_ALIGN_RUNING;
    private static final boolean sIsUnisocPlatform;
    private AtomicFile mAlarmFile;
    private IActivityManager mAm;
    private Context mContext;
    DevicePolicyManager mDpm;
    private AlarmMainHandler mMainHandler;
    private AlarmManagerService mService;
    VivoPolicyManagerInternal mVivoPolicyManagerInternal;
    private long mLastTickTime = 0;
    private boolean misfromTickTimeTimeout = false;
    public final int TYPE_NONWAKEUP_MASK = 1;
    private final Map<String, ArrayList<Alarm>> mAlarmBatchesFrozen = new HashMap();
    private final ArrayMap<Integer, KeyProcessInfo> mKeyProcessMap = new ArrayMap<>();
    private final SaveAlarmFileRunnable mSaveAlarmFile = new SaveAlarmFileRunnable();
    private int mScheduleRetryTimes = 0;
    private long mLastCheckPruneTime = 0;
    private ImAppTcpStatsCallback mImAppTcpStatsCallback = null;
    final ArrayList<String> ALARM_WHITELIST = new ArrayList<String>() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl.1
        {
            add("com.android.BBKClock");
            add("com.android.BBKCrontab");
            add("com.vivo.space");
            add("com.android.mms");
            add("com.vivo.gallery");
            add("com.vivo.widget.gallery");
            add("com.android.providers.calendar");
            add("com.android.settings");
            add("com.vivo.widget.calendar");
            add("com.android.deskclock");
            add("com.vivo.crontab");
            add("com.bbk.updater");
            add("com.vivo.hybrid");
            add("com.vivo.notes");
            add("com.vivo.cota");
            add("com.android.notes");
            add(QoSConstants.PKG_VIVO_NIGHT_PEARL);
            add("com.vivo.findphone");
            add("com.vivo.timerwidget");
            add("com.vivo.healthwidget");
            add("com.vivo.countdownwidget");
            add("com.vivo.customtool");
            add("com.vivo.health");
            add("com.vivo.audiofx");
        }
    };
    private long mNextBootTimeByBBKClock = 0;
    private long mNextBootTimeByBBKCrontab = 0;
    private long mNextBootTimeBybsptest = 0;
    boolean mIsCustom = false;
    ArrayList<String> mCustomPkgs = new ArrayList<>();
    final AlarmAlign mAlarmAlign = new AlarmAlign();

    static {
        boolean z = true;
        IS_ENG = Build.TYPE.equals("eng") || Build.TYPE.equals("branddebug");
        if (!IS_ENG && !SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes")) {
            z = false;
        }
        IS_LOG_CTRL_OPEN = z;
        DEBUG_DUMP = SystemProperties.getBoolean("persist.debug.alarm.enable", false);
        sALARM_ALIGN_RUNING = false;
        mInterceptGMSalarm = -1;
        sIsUnisocPlatform = FtBuild.isUnisocPlatform();
        POWEROFF_ALARM_WHITELIST = Arrays.asList("com.android.BBKClock", "com.android.BBKCrontab", "com.vivo.bsptest", "com.android.deskclock", "com.vivo.crontab", "android.uid.system:1000");
    }

    public AlarmManagerService getService() {
        return this.mService;
    }

    public VivoAlarmMgrServiceImpl(AlarmManagerService alarmMgrService) {
        this.mService = alarmMgrService;
        this.mAlarmAlign.init();
        logDebugInit();
        VSlog.i(TAG_MORE_LOG, "vendor alarm service impl.");
        mVivoAlarmMgrServiceImpl = this;
    }

    public static VivoAlarmMgrServiceImpl getInstance() {
        return mVivoAlarmMgrServiceImpl;
    }

    public void dummy() {
        VSlog.w(TAG_MORE_LOG, "alarm dummy test");
    }

    public boolean onSetTime(long millis) {
        VSlog.i(TAG, "--setTime_setKernelTime millis:" + millis + " PID:" + Binder.getCallingPid() + " UID:" + Binder.getCallingUid());
        return true;
    }

    public String onSetTimeZone(String tz) {
        String calledInfoStr = " PID:" + Binder.getCallingPid() + " UID:" + Binder.getCallingUid();
        VSlog.i(TIMEZONE_LOG_TAG, "--setTimeZone " + tz + calledInfoStr);
        return calledInfoStr;
    }

    public boolean isSpecialApp(Intent intent, String pkg) {
        if (pkg == null || !this.ALARM_WHITELIST.contains(pkg)) {
            return false;
        }
        VSlog.i(TAG, " Donot_remove " + pkg + " alarm!");
        return true;
    }

    public boolean isAlarmPendingIntentCanceled(Alarm alarm) {
        boolean cancel = VivoAmsUtils.isPendingIntentCanceled(alarm.operation);
        if (cancel) {
            VSlog.w(TAG_MORE_LOG, alarm + " pendingIntentLeak.");
        }
        return cancel;
    }

    public void printAlarmTriggerTime(int type, long triggerAtTime, long triggerElapsed, PendingIntent operation) {
        String triggerTimeAtDate;
        String triggerElapsedAtData;
        try {
            if (IS_LOG_CTRL_OPEN) {
                boolean isElpased = type == 3 || type == 2;
                SimpleDateFormat sdFormat = new SimpleDateFormat(DATE_FORMAT_PATTERN);
                if (isElpased) {
                    triggerTimeAtDate = sdFormat.format(new Date((System.currentTimeMillis() + triggerAtTime) - SystemClock.elapsedRealtime()));
                    triggerElapsedAtData = sdFormat.format(new Date((System.currentTimeMillis() + triggerElapsed) - SystemClock.elapsedRealtime()));
                } else {
                    triggerTimeAtDate = sdFormat.format(new Date(triggerAtTime));
                    triggerElapsedAtData = sdFormat.format(new Date(triggerElapsed));
                }
                try {
                    VSlog.d(TAG_MORE_LOG, "triggerAtTime:" + triggerAtTime + " triggerTimeToData:" + triggerTimeAtDate + " triggerElapsed:" + triggerElapsed + " elapsedToData:" + triggerElapsedAtData + " type = " + type + " operation=" + operation);
                } catch (Exception e) {
                    e = e;
                    VSlog.e(TAG_MORE_LOG, "format alarm time catch exception " + e);
                }
            }
        } catch (Exception e2) {
            e = e2;
        }
    }

    public void setLastTickTime(long time) {
        this.mLastTickTime = time;
    }

    public long getLastTickTime() {
        return this.mLastTickTime;
    }

    public void setAlarm(int type, long millis, long alarmSeconds, long alarmNanoseconds) {
        if (AlarmManagerService.localLOGV) {
            SimpleDateFormat sdFormat = new SimpleDateFormat(DATE_FORMAT_PATTERN);
            VSlog.d(TAG, "setLocked " + type + "  " + alarmSeconds + "  " + alarmNanoseconds + " when:" + millis + ",toRTC:" + sdFormat.format(new Date((System.currentTimeMillis() + millis) - SystemClock.elapsedRealtime())));
        }
    }

    public void sendCheckTimeTickTimeOutMsg(boolean isfromTickTimeTimeout) {
        this.mMainHandler.removeMessages(1000);
        this.mMainHandler.sendMessageDelayed(this.mMainHandler.obtainMessage(1000), isfromTickTimeTimeout ? 60000L : 90000L);
    }

    public void trySendTimeTickTimeOutBroadcast() {
        long now = System.currentTimeMillis();
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(this.mLastTickTime);
        int oldSec = calendar.get(12);
        calendar.setTimeInMillis(now);
        int newSec = calendar.get(12);
        if (IS_LOG_CTRL_OPEN) {
            VSlog.d(TAG, "ClockReceiver sreen_on...oldSec:" + oldSec + ", newSec:" + newSec);
        }
        if (newSec != oldSec) {
            Intent tickIntent = new Intent("android.intent.action.TIME_TICK").addFlags(1476395008);
            this.mContext.sendBroadcastAsUser(tickIntent, UserHandle.ALL);
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss E");
            if (IS_LOG_CTRL_OPEN) {
                VSlog.v(TAG, "ClockReceiver sending ACTION_TIME_TICK time=" + format.format(new Date(System.currentTimeMillis())));
            }
        }
    }

    public void removeMessages(int what) {
        this.mMainHandler.removeMessages(what);
    }

    public void sendMessageDelayed(Message msg, long delayMillis) {
        this.mMainHandler.sendMessageDelayed(msg, delayMillis);
    }

    public void sendMessageDelayed(int what, long delayMillis) {
        Message message = this.mMainHandler.obtainMessage(what);
        message.arg1 = Binder.getCallingPid();
        message.arg2 = Binder.getCallingUid();
        this.mMainHandler.sendMessageDelayed(message, delayMillis);
    }

    public void onShellCommand(String[] args) {
        String cmd;
        try {
            StringBuilder sb = new StringBuilder();
            if (args != null && args.length > 0) {
                for (String str : args) {
                    sb.append(str + " ");
                }
                cmd = sb.toString();
            } else {
                cmd = null;
            }
            int callingUid = Binder.getCallingUid();
            if (IS_ENG || IS_LOG_CTRL_OPEN) {
                VSlog.d(TAG, "ALMS onShellCommand CallingPid=" + Binder.getCallingPid() + " ,callingUid=" + callingUid + " ,PackageName=" + getPackageNameFromCallingUid(callingUid) + ".Starting command :" + cmd);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean onDump(PrintWriter pw, String[] args) {
        int callingUid = Binder.getCallingUid();
        String callerPkgName = getPackageNameFromCallingUid(callingUid);
        if (IS_ENG || IS_LOG_CTRL_OPEN) {
            VSlog.d(TAG, "ALMS dump CallingPid=" + Binder.getCallingPid() + " ,callingUid=" + callingUid + " ,callerPkgName=" + callerPkgName);
        }
        if (dynamicEnableAlarmLog(pw, args)) {
            VSlog.d(TAG, "ALMS dump dynamicEnableAlarmLog return");
            return false;
        }
        if (callingUid != 2000 && callerPkgName != null && callerPkgName.toLowerCase().indexOf("cts") == -1 && !DEBUG_DUMP) {
            if (IS_ENG || IS_LOG_CTRL_OPEN) {
                VSlog.d(TAG, "ALMS dump return.");
            }
            return false;
        }
        return true;
    }

    private boolean dynamicEnableAlarmLog(PrintWriter pw, String[] args) {
        String opt;
        int opti = 0;
        while (opti < args.length && (opt = args[opti]) != null && opt.length() > 0 && opt.charAt(0) == '-') {
            opti++;
            if ("-h".equals(opt)) {
                pw.println("alarm manager dump options:");
                pw.println("  log  [on/off]");
                pw.println("  Example:");
                pw.println("  adb shell dumpsys alarm log on");
                pw.println("  adb shell dumpsys alarm log off");
                pw.println("  adb shell dumpsys alarm --proto");
                return true;
            }
            if (!"--proto".equals(opt)) {
                pw.println("Unknown argument: " + opt + "; use -h for help");
            }
        }
        if (opti < args.length) {
            String cmd = args[opti];
            int opti2 = opti + 1;
            if ("log".equals(cmd)) {
                configLogTag(pw, args, opti2);
                return true;
            }
        }
        return false;
    }

    private void configLogTag(PrintWriter pw, String[] args, int opti) {
        if (opti >= args.length) {
            pw.println("  Invalid argument!");
            return;
        }
        if ("on".equals(args[opti])) {
            AlarmManagerService.localLOGV = true;
            AlarmManagerService.DEBUG_BATCH = true;
            DEBUG_DUMP = true;
            pw.println("DEBUG_DUMP " + DEBUG_DUMP + " DEBUG_BATCH:" + AlarmManagerService.DEBUG_BATCH);
            return;
        }
        if (SystemAutoRecoverService.VALUE_SWITCH_OFF.equals(args[opti])) {
            AlarmManagerService.localLOGV = false;
            AlarmManagerService.DEBUG_BATCH = false;
            DEBUG_DUMP = false;
            pw.println("DEBUG_DUMP " + DEBUG_DUMP + " DEBUG_BATCH:" + AlarmManagerService.DEBUG_BATCH);
            return;
        }
        if ("all".equals(args[opti])) {
            AlarmManagerService.localLOGV = true;
            AlarmManagerService.DEBUG_BATCH = true;
            DEBUG_DUMP = true;
            SystemProperties.set("persist.debug.alarm.enable", "true");
            pw.print("after reboot still enable. DEBUG_DUMP = " + DEBUG_DUMP);
            return;
        }
        pw.println("  Invalid argument!");
    }

    public void clearPkgDataIsNeedRemoveALarm(Intent intent, SparseArray<ArrayMap<String, AlarmManagerService.BroadcastStats>> broadcastStats) {
        if (intent == null || intent.getData() == null) {
            return;
        }
        String clearPkg = intent.getData().getSchemeSpecificPart();
        if (isSpecialApp(intent, clearPkg)) {
            if (IS_LOG_CTRL_OPEN) {
                VSlog.v(TAG, "ACTION_PACKAGE_DATA_CLEARD pkg=" + clearPkg);
            }
            this.mService.removeLocked(clearPkg, 3);
            for (int i = broadcastStats.size() - 1; i >= 0; i--) {
                ArrayMap<String, AlarmManagerService.BroadcastStats> uidStats = broadcastStats.valueAt(i);
                if (uidStats.remove(clearPkg) != null && uidStats.size() <= 0) {
                    broadcastStats.removeAt(i);
                }
            }
        }
    }

    public long onGetNextBootTime() {
        if (AlarmManagerService.localLOGV) {
            VSlog.d(TAG, "----mNextBootTimeByBBKClock:" + this.mNextBootTimeByBBKClock + " mNextBootTimeByBBKCrontab:" + this.mNextBootTimeByBBKCrontab + " mNextBootTimeBybsptest:" + this.mNextBootTimeBybsptest);
        }
        if (this.mNextBootTimeByBBKClock <= 0) {
            return getMinTime(this.mNextBootTimeByBBKCrontab, this.mNextBootTimeBybsptest);
        }
        if (this.mNextBootTimeByBBKCrontab <= 0) {
            return getMinTime(this.mNextBootTimeByBBKClock, this.mNextBootTimeBybsptest);
        }
        if (this.mNextBootTimeBybsptest <= 0) {
            return getMinTime(this.mNextBootTimeByBBKCrontab, this.mNextBootTimeByBBKClock);
        }
        if (this.mNextBootTimeByBBKClock <= 0 || this.mNextBootTimeByBBKCrontab <= 0 || this.mNextBootTimeByBBKCrontab <= 0) {
            return 0L;
        }
        return getMinTime(this.mNextBootTimeByBBKClock, this.mNextBootTimeByBBKCrontab, this.mNextBootTimeBybsptest);
    }

    private boolean isInOneMinite(long t) {
        return t - System.currentTimeMillis() <= 90000;
    }

    private long getMinTime(long i, long j) {
        if (i <= 0) {
            if (j > 0) {
                return j;
            }
            return 0L;
        }
        if (j <= 0) {
            if (i > 0) {
                return i;
            }
            return 0L;
        }
        if (i <= 0 || j <= 0) {
            return 0L;
        }
        if (i < j) {
            if (isInOneMinite(i) && !isInOneMinite(j)) {
                return j;
            }
            return i;
        }
        if (isInOneMinite(j) && !isInOneMinite(i)) {
            return i;
        }
        return j;
    }

    private long getMinTime(long a, long b, long c) {
        long min = a < b ? a : b;
        long min2 = min < c ? min : c;
        if (!isInOneMinite(min2)) {
            return min2;
        }
        if (min2 == a) {
            return getMinTime(b, c);
        }
        if (min2 == b) {
            return getMinTime(a, c);
        }
        if (min2 == c) {
            return getMinTime(a, b);
        }
        return min2;
    }

    public boolean onSetNextBootTime(long nextBootTime, String packageName) {
        this.mContext.enforceCallingOrSelfPermission("android.permission.SET_TIME", "setNextBootTime");
        if (AlarmManagerService.localLOGV) {
            VSlog.d(TAG, "nextBootTime:" + nextBootTime + " packageName:" + packageName);
        }
        if (packageName != null) {
            if ("com.android.BBKClock".equals(packageName)) {
                this.mNextBootTimeByBBKClock = nextBootTime;
                return true;
            }
            if ("com.android.BBKCrontab".equals(packageName)) {
                this.mNextBootTimeByBBKCrontab = nextBootTime;
                return true;
            }
            if ("com.vivo.bsptest".equals(packageName)) {
                this.mNextBootTimeBybsptest = nextBootTime;
                return true;
            }
            return false;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    class AlarmMainHandler extends Handler {
        public AlarmMainHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1000:
                    long now = System.currentTimeMillis();
                    if (VivoAlarmMgrServiceImpl.IS_LOG_CTRL_OPEN) {
                        VSlog.d(VivoAlarmMgrServiceImpl.TAG, "MSG_CHECK_TIME_TICK_IS_TIMEOUT mLastTickTime:" + VivoAlarmMgrServiceImpl.this.mLastTickTime + ", now:" + now);
                    }
                    Intent tickIntent = new Intent("android.intent.action.TIME_TICK").addFlags(1476395008);
                    tickIntent.putExtra("isfromTickTimeTimeout", true);
                    VivoAlarmMgrServiceImpl.this.mContext.sendBroadcastAsUser(tickIntent, UserHandle.ALL);
                    SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss E");
                    if (VivoAlarmMgrServiceImpl.IS_LOG_CTRL_OPEN) {
                        VSlog.d(VivoAlarmMgrServiceImpl.TAG, "MSG_TIME_TICK_TIMEOUT sending ACTION_TIME_TICK time=" + format.format(new Date(System.currentTimeMillis())));
                        break;
                    }
                    break;
                case 1001:
                    int pid = msg.arg1;
                    int uid = msg.arg2;
                    if (pid != Process.myPid()) {
                        Process.killProcess(pid);
                        if (VivoAlarmMgrServiceImpl.IS_LOG_CTRL_OPEN) {
                            VSlog.i(VivoAlarmMgrServiceImpl.TAG, "AlarmManager kill pid:" + pid + " ,uid:" + uid + " ,reason: do dump take too long time.");
                            break;
                        }
                    }
                    break;
                case 1002:
                    VivoAlarmMgrServiceImpl.this.new VivoLogReceiver();
                    VivoAlarmMgrServiceImpl.this.initKeyProcessJob();
                    Handler handler = IoThread.getHandler();
                    final VivoAlarmMgrServiceImpl vivoAlarmMgrServiceImpl = VivoAlarmMgrServiceImpl.this;
                    handler.post(new Runnable() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$AlarmMainHandler$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            vivoAlarmMgrServiceImpl.loadAlarmFile();
                        }
                    });
                    break;
                case 1003:
                    VivoAlarmMgrServiceImpl.this.onProcessDiedInternal((String) msg.obj);
                    break;
            }
        }
    }

    class VivoLogReceiver extends BroadcastReceiver {
        public VivoLogReceiver() {
            IntentFilter filter = new IntentFilter();
            filter.addAction(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED);
            filter.addAction("android.intent.action.TIME_TICK");
            VivoAlarmMgrServiceImpl.this.mContext.registerReceiver(this, filter, 2);
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent.getAction().equals("android.intent.action.TIME_TICK")) {
                boolean isfromTickTimeTimeout = intent.getBooleanExtra("isfromTickTimeTimeout", false);
                if (isfromTickTimeTimeout) {
                    if (AlarmManagerService.localLOGV) {
                        VSlog.v(VivoAlarmMgrServiceImpl.TAG, "Received TIME_TICK alarm from Timeout;");
                    }
                    VivoAlarmMgrServiceImpl.this.mLastTickTime = System.currentTimeMillis();
                    VivoAlarmMgrServiceImpl.this.sendCheckTimeTickTimeOutMsg(true);
                    return;
                }
                return;
            }
            if (intent.getAction().equals(VivoPolicyConstant.ACTION_VIVO_LOG_CHANGED)) {
                boolean logCtrl = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
                AlarmManagerService.localLOGV = logCtrl;
                AlarmManagerService.DEBUG_WAKELOCK = logCtrl;
                VivoAlarmMgrServiceImpl.IS_LOG_CTRL_OPEN = logCtrl;
                VSlog.d(VivoAlarmMgrServiceImpl.TAG, "VivoLogReceiver  log.ctrl:" + logCtrl + " printLog " + VivoAlarmMgrServiceImpl.IS_LOG_CTRL_OPEN);
            }
        }
    }

    private void logDebugInit() {
        AlarmManagerService.localLOGV = IS_LOG_CTRL_OPEN;
        AlarmManagerService.DEBUG_BATCH = DEBUG_DUMP;
        AlarmManagerService.DEBUG_ALARM_CLOCK = AlarmManagerService.localLOGV;
        AlarmManagerService.DEBUG_LISTENER_CALLBACK = AlarmManagerService.localLOGV;
        AlarmManagerService.DEBUG_WAKELOCK = AlarmManagerService.localLOGV;
    }

    public boolean shouldInterceptNITZ() {
        TZManagerService tzManagerService = TZManagerService.getInstance(this.mContext);
        if (tzManagerService == null) {
            return false;
        }
        return tzManagerService.shouldInterceptNITZ();
    }

    public void setTimeZoneImpl(String tz) {
        this.mService.setTimeZoneImpl(tz, 100, "AlarmManager.setTimeZone() called");
    }

    public void reportTimeZoneInfo(String tzId, String logInfo, boolean timeZoneWasChanged) {
        VSlog.i(TIMEZONE_LOG_TAG, "--setTimeZoneNew " + tzId + ", timeZoneWasChanged " + timeZoneWasChanged);
        if (!timeZoneWasChanged) {
            VSlog.i(TIMEZONE_LOG_TAG, "time zone has not changed, no need report.");
            return;
        }
        if ("yes".equals(SystemProperties.get("persist.vivo.cts.adb.enable", LcmProperty.DEFAULT_SYS_LOG_CTRL))) {
            VSlog.i(TIMEZONE_LOG_TAG, "in CTS mode, no need report.");
            return;
        }
        if ("yes".equals(SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL))) {
            VSlog.i(TIMEZONE_LOG_TAG, "is overseas product, no need report.");
            return;
        }
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("ZoneId", tzId);
            params.put("TimeZoneSuggestion", logInfo);
            VSlog.d(TIMEZONE_LOG_TAG, "reportTimeZoneInfo begin, timeZoneInfo:" + tzId);
            EventTransfer.getInstance().singleEvent("F827", "F827|10001", System.currentTimeMillis(), 0L, params);
            VSlog.d(TIMEZONE_LOG_TAG, "reportTimeZoneInfo end");
        } catch (Exception e) {
            VSlog.e(TIMEZONE_LOG_TAG, "reportTimeZoneInfo failed", e);
        }
    }

    private String getPackageNameFromCallingUid(int callingUid) {
        try {
            String callerPkgName = this.mContext.getPackageManager().getNameForUid(callingUid);
            return callerPkgName;
        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }

    public void onStart(Context context, Looper looper) {
        VSlog.i(TAG, "alarm imp onStart..");
        this.mContext = context;
        this.mAlarmFile = new AtomicFile(new File("/data/bbkcore/alarm_manager.xml"), TAG);
        this.mMainHandler = new AlarmMainHandler(looper);
        Message msg = this.mMainHandler.obtainMessage(1002);
        this.mMainHandler.sendMessage(msg);
    }

    public int onSet(int type, long triggerAtTime, long windowLength, long interval, int flags, PendingIntent operation, int callingUid) {
        String morelog;
        if (getInterceptGMS() > 0 && checkAllowInterceptGmsAlarms(operation, callingUid)) {
            if (IS_ENG) {
                morelog = "operation:" + operation;
            } else {
                morelog = "";
            }
            if (AlarmManagerService.localLOGV) {
                VSlog.d(TAG, "not allow ExtraFeature to deliver alarms when cut net " + morelog);
                return -1;
            }
            return -1;
        }
        if (IS_LOG_CTRL_OPEN) {
            int callingPid = Binder.getCallingPid();
            if (callingPid == Process.myPid()) {
                VSlog.d(TAG_MORE_LOG, "beginSet type:" + type + " triggerAtTime:" + triggerAtTime + ",flags:" + flags + ",operation:" + operation + " windowLength:" + windowLength);
            } else {
                VSlog.d(TAG_MORE_LOG, "beginSet type:" + type + " triggerAtTime:" + triggerAtTime + ",flags:" + flags + ",operation:" + operation + " windowLength:" + windowLength + " PID:" + callingPid + " UID:" + callingUid);
            }
        }
        if (IS_LOG_CTRL_OPEN) {
            VSlog.d(TAG_MORE_LOG, triggerAtTime + " " + type);
        }
        return type;
    }

    public boolean setInterceptGMS(int flag) {
        if (mInterceptGMSalarm != flag) {
            mInterceptGMSalarm = flag;
            VSlog.d(TAG, "change intercept GMS ALARM to " + flag);
            return true;
        }
        return false;
    }

    public int getInterceptGMS() {
        return mInterceptGMSalarm;
    }

    public void vivoRebatch() {
        if (sALARM_ALIGN_RUNING) {
            this.mAlarmAlign.rebatch();
        }
    }

    public void vivoRemove(PendingIntent operation, IAlarmListener directReceiver) {
        if (AlarmManagerService.localLOGV) {
            VSlog.d(TAG, "--remove operation:" + operation + " PID:" + Binder.getCallingPid() + " UID:" + Binder.getCallingUid());
        }
        if (sALARM_ALIGN_RUNING) {
            this.mAlarmAlign.remove(operation, directReceiver);
        }
    }

    public void vivoRemove(String packageName) {
        if (sALARM_ALIGN_RUNING) {
            this.mAlarmAlign.remove(packageName);
        }
    }

    public void vivoRemove(int userHandle) {
        if (sALARM_ALIGN_RUNING) {
            this.mAlarmAlign.remove(userHandle);
        }
    }

    public void vivoRemoveWithUid(int uid) {
        if (sALARM_ALIGN_RUNING) {
            String pkgName = getPackageNameFromCallingUid(uid);
            this.mAlarmAlign.remove(pkgName);
        }
    }

    public boolean vivoSetConfig(int type, PendingIntent operation, long nextNonWakeup, long nextWakeup, ArrayList<Alarm> alarms) {
        if (type < 0 && this.mAlarmAlign.setConfig(type, operation, nextNonWakeup, nextWakeup, alarms)) {
            return true;
        }
        return false;
    }

    public int vivoAddAlarm(int type, long when, long whenElapsed, PendingIntent operation, int flags, String callPkg, IAlarmListener directReceiver, AlarmManager.AlarmClockInfo alarmClock, String listenerTag, long nextNonWakeup, long nextWakeup) {
        return sALARM_ALIGN_RUNING ? this.mAlarmAlign.addAlarm(type, when, whenElapsed, operation, flags, callPkg, directReceiver, alarmClock, listenerTag, nextNonWakeup, nextWakeup) : flags;
    }

    public long vivoCheckWhenElapsedTime(int type, long when, long whenElapsed, PendingIntent operation, int flags, String callPkg, IAlarmListener directReceiver, String listenerTag, long nextNonWakeup, long nextWakeup) {
        return sALARM_ALIGN_RUNING ? this.mAlarmAlign.checkWhenElapsedTime(type, when, whenElapsed, operation, flags, callPkg, directReceiver, listenerTag, nextNonWakeup, nextWakeup) : whenElapsed;
    }

    public long vivoCheckSet(int type, long when, long nextNonWakeup, long nextWakeup) {
        if (!sALARM_ALIGN_RUNING) {
            return when;
        }
        long when2 = this.mAlarmAlign.checkSet(type, when, nextNonWakeup, nextWakeup);
        if (when2 < 0) {
            Objects.requireNonNull(this.mAlarmAlign);
            VSlog.w("AlarmAlign", "Do not set to kernel");
        }
        if (this.mAlarmAlign.DEBUG) {
            Objects.requireNonNull(this.mAlarmAlign);
            VLog.d("AlarmAlign", "setLocked to kernel, type = " + type + ", when = " + when2 + ", curTime = " + SystemClock.elapsedRealtime());
            return when2;
        }
        return when2;
    }

    public void vivoTriggerAlarm(long curTime) {
        if (sALARM_ALIGN_RUNING) {
            this.mAlarmAlign.triggerAlarm(curTime);
        }
    }

    public void vivoTriggerAlarmEnd(long curTime, boolean hasWakeup, int why, long nextNonWakeup, long nextWakeup) {
        if (sALARM_ALIGN_RUNING) {
            this.mAlarmAlign.triggerAlarmEnd(curTime, hasWakeup, why, nextNonWakeup, nextWakeup);
        }
    }

    private boolean checkAllowInterceptGmsAlarms(PendingIntent operation, int callingUid) {
        String sourcePackage;
        if (!this.mAlarmAlign.RUN_GMS || this.mContext == null) {
            return false;
        }
        if (operation != null && operation.isActivity()) {
            VSlog.d(TAG, "not allow to block starting foreground components");
            return false;
        }
        if (operation != null) {
            sourcePackage = operation.getCreatorPackage();
        } else {
            sourcePackage = this.mContext.getPackageManager().getPackagesForUid(callingUid)[0];
        }
        return isGMSCorePackage(sourcePackage);
    }

    public boolean isGMSCorePackage(String packageName) {
        if (packageName == null) {
            return false;
        }
        return packageName.startsWith("com.google.android.gms");
    }

    static final class AlarmBatch {
        final ArrayList<Alarm> alarms;
        long end;
        int flags;
        private final Comparator<Alarm> sIncreasingTimeOrder;
        long start;

        public AlarmBatch(long _start, long _end, int _flags) {
            this.alarms = new ArrayList<>();
            this.sIncreasingTimeOrder = Comparator.comparingLong(new ToLongFunction() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$AlarmBatch$$ExternalSyntheticLambda0
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((Alarm) obj).getWhenElapsed();
                }
            });
            this.start = _start;
            this.end = _end;
            this.flags = _flags;
        }

        public AlarmBatch() {
            this.alarms = new ArrayList<>();
            this.sIncreasingTimeOrder = Comparator.comparingLong(new ToLongFunction() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$AlarmBatch$$ExternalSyntheticLambda0
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((Alarm) obj).getWhenElapsed();
                }
            });
            this.start = 0L;
            this.end = Long.MAX_VALUE;
            this.flags = 0;
        }

        public boolean remove(Predicate<Alarm> predicate) {
            boolean mRemove = false;
            long newStart = 0;
            long newEnd = Long.MAX_VALUE;
            int newFlags = 0;
            int i = 0;
            while (i < this.alarms.size()) {
                Alarm alarm = this.alarms.get(i);
                if (predicate.test(alarm)) {
                    this.alarms.remove(i);
                    mRemove = true;
                } else {
                    if (alarm.getWhenElapsed() > newStart) {
                        newStart = alarm.getWhenElapsed();
                    }
                    if (alarm.getMaxWhenElapsed() < newEnd) {
                        newEnd = alarm.getMaxWhenElapsed();
                    }
                    newFlags |= alarm.flags;
                    i++;
                }
            }
            if (mRemove) {
                this.start = newStart;
                this.end = newEnd;
                this.flags = newFlags;
            }
            return mRemove;
        }

        public void add(Alarm alarm) {
            int index = Collections.binarySearch(this.alarms, alarm, this.sIncreasingTimeOrder);
            if (index < 0) {
                index = (0 - index) - 1;
            }
            this.alarms.add(index, alarm);
            if (alarm.getWhenElapsed() > this.start) {
                this.start = alarm.getWhenElapsed();
            }
            if (alarm.getMaxWhenElapsed() < this.end) {
                this.end = alarm.getMaxWhenElapsed();
            }
        }

        public void remove(long curTime) {
            long newEnd = Long.MAX_VALUE;
            Iterator<Alarm> it = this.alarms.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                Alarm alarm = it.next();
                if (alarm.getMaxWhenElapsed() <= curTime) {
                    it.remove();
                    if (AlarmManagerService.localLOGV) {
                        VLog.d(VivoAlarmMgrServiceImpl.TAG, "triggerAlarm v MustWakeAlarm whenElapsed = " + alarm.getWhenElapsed() + ", pkg = " + (alarm.operation == null ? alarm.packageName : alarm.operation.getTargetPackage()) + ", maxWhenElapsed = " + alarm.getMaxWhenElapsed());
                    }
                } else if (alarm.getMaxWhenElapsed() < Long.MAX_VALUE) {
                    newEnd = alarm.getMaxWhenElapsed();
                    break;
                }
            }
            this.end = newEnd;
        }

        int size() {
            return this.alarms.size();
        }

        Alarm get(int index) {
            return this.alarms.get(index);
        }
    }

    final class AlarmAlign {
        private static final long GAP = 100;
        public ArrayList<String> mAppAlignList;
        public AlarmBatch mBatch;
        public long mNextTime;
        public AlarmBatch mNwBatch;
        public final String TAG = "AlarmAlign";
        public final String TAG_CMD = ProxyConfigs.CTRL_MODULE_PEM;
        public final String TAG_TIME = "time";
        public final String TAG_TIME_EX = "ex_time";
        public final String TAG_A_DEBUG = "adebug";
        public final String TAG_SCREEN = "screen";
        public final String TAG_WIFI = "wifi";
        public final String TAG_SIZE = VCD_FF_1.KEY_SIZE;
        public final String TAG_PKG = "pkg";
        public final String TAG_ACTION = VivoMultiLandsConstants.ACTION;
        private final String TAG_NW_SIZE = "nwsize";
        private final String TAG_NW_PKG = "nwpkg";
        private final String TAG_NW_ACTION = "nwaction";
        public final String TAG_RUN_GMS = "run_gms";
        public final String TAG_APP_ALARM_ALIGN = "app_alarm_align";
        public final String TAG_APP_PKG = DataReportNova.REPORT_APP_PKG_KEY;
        public final String TAG_APP_SIZE = "app_size";
        public final int START = ProcessList.INVALID_ADJ;
        public final int STOP = -20000;
        public final int MSG_SCREEN_ON = -12305;
        public final int MSG_SCREEN_OFF = -12306;
        public final int MSG_SLEEP_ALARM_TIME = -12307;
        public final int MSG_WIFI_ON = -12308;
        public final int MSG_WIFI_OFF = -12309;
        public boolean DEBUG = false;
        public long STEP = 300000;
        public long MEX = 300;
        public boolean RUN_GMS = false;
        public boolean SCREEN_ON = true;
        public boolean WIFI_ON = false;
        public boolean APP_ALARM_ALIGN = false;
        public String[] mPkgList = new String[0];
        public String[][] mActionList = (String[][]) Array.newInstance((Class<?>) String.class, 0, 0);
        public String[] mNwPkgList = new String[0];
        public String[][] mNwActionList = (String[][]) Array.newInstance((Class<?>) String.class, 0, 0);
        public long mAlign_Set = 0;
        public long mAlign_NonWake_Set = 0;
        public boolean mWake_Set = false;
        public long mNextWakeup_Set = 0;
        public long mNextNonWakeup_Set = 0;

        AlarmAlign() {
        }

        public void init() {
            this.mBatch = new AlarmBatch();
            this.mNwBatch = new AlarmBatch();
        }

        public void triggerAlarm(long curTime) {
            this.mWake_Set = this.SCREEN_ON;
            if (this.mBatch != null) {
                this.mBatch.remove(curTime);
            }
            if (this.mNwBatch != null) {
                this.mNwBatch.remove(curTime);
            }
        }

        public void triggerAlarmEnd(long curTime, boolean hasWakeup, int why, long nextNonWakeup, long nextWakeup) {
            if (AlarmManagerService.localLOGV) {
                Objects.requireNonNull(VivoAlarmMgrServiceImpl.this.mAlarmAlign);
                VLog.d("AlarmAlign", "triggerAlarm v at " + curTime + ", hasWakeup=" + hasWakeup + ", mWake_Set=" + this.mWake_Set + ", nextWakeup=" + nextWakeup + ", nextNonWakeup=" + nextNonWakeup + ", mBatch.end=" + this.mBatch.end + ", why=" + why);
            }
            if (!this.mWake_Set && nextWakeup >= curTime) {
                VivoAlarmMgrServiceImpl.this.mService.setLocked(2, nextWakeup);
            }
        }

        public void rebatch() {
            if (AlarmManagerService.localLOGV) {
                VLog.d("AlarmAlign", "rebatch MustBatch");
            }
            AlarmBatch batch = new AlarmBatch();
            for (int i = 0; i < this.mBatch.size(); i++) {
                Alarm a = this.mBatch.get(i);
                long whenElapsed = VivoAlarmMgrServiceImpl.this.mService.convertToElapsed(a.origWhen, a.type);
                Alarm a2 = new Alarm(a.type, a.origWhen, whenElapsed, this.MEX, 0L, a.operation, a.listener, a.listenerTag, (WorkSource) null, 0, (AlarmManager.AlarmClockInfo) null, 0, a.packageName, (Bundle) null, 0);
                batch.add(a2);
            }
            this.mBatch = batch;
            if (AlarmManagerService.localLOGV) {
                logMustBatch();
            }
            AlarmBatch nwBatch = new AlarmBatch();
            for (int i2 = 0; i2 < this.mNwBatch.size(); i2++) {
                Alarm a3 = this.mNwBatch.get(i2);
                long whenElapsed2 = VivoAlarmMgrServiceImpl.this.mService.convertToElapsed(a3.origWhen, a3.type);
                int i3 = a3.type;
                long j = a3.origWhen;
                long whenElapsed3 = this.MEX;
                Alarm a22 = new Alarm(i3, j, whenElapsed2, whenElapsed3, 0L, a3.operation, a3.listener, a3.listenerTag, (WorkSource) null, 0, (AlarmManager.AlarmClockInfo) null, 0, a3.packageName, (Bundle) null, 0);
                nwBatch.add(a22);
            }
            this.mNwBatch = nwBatch;
            if (AlarmManagerService.localLOGV) {
                logMustNwBatch();
            }
        }

        public int addAlarm(int type, long when, long whenElapsed, PendingIntent operation, int flags, String callPkg, IAlarmListener directReceiver, AlarmManager.AlarmClockInfo alarmClock, String listenerTag, long nextNonWakeup, long nextWakeup) {
            String pkg = operation == null ? callPkg : operation.getTargetPackage();
            if (AlarmManagerService.localLOGV) {
                SimpleDateFormat sdFormat = new SimpleDateFormat(VivoAlarmMgrServiceImpl.DATE_FORMAT_PATTERN);
                String whenElapsedStr = sdFormat.format(new Date((System.currentTimeMillis() + whenElapsed) - SystemClock.elapsedRealtime()));
                VLog.d("AlarmAlign", "addAlarm pkg = " + pkg + ", type = " + type + ", flags = " + flags + ", whenElapsed = " + whenElapsedStr + " tag= " + listenerTag);
            }
            if (!this.APP_ALARM_ALIGN || !this.mAppAlignList.contains(pkg)) {
                String pkg2 = pkg;
                String str = listenerTag;
                String str2 = callPkg;
                if ((type & 1) != 0) {
                    if (isFilterNw(operation, str2, str)) {
                        if (AlarmManagerService.localLOGV) {
                            VLog.d("AlarmAlign", "add to nonwakeup whenElapsed = " + whenElapsed + ", pkg = " + pkg2);
                        }
                        Alarm a = new Alarm(type, when, whenElapsed, this.MEX, 0L, operation, directReceiver, listenerTag, (WorkSource) null, 0, (AlarmManager.AlarmClockInfo) null, 0, callPkg, (Bundle) null, 0);
                        this.mNwBatch.add(a);
                        return flags;
                    }
                } else {
                    String str3 = str;
                    String str4 = str2;
                    String pkg3 = pkg2;
                    if (alarmClock != null || isFilter(operation, str4, str3)) {
                        addToWakeupBatch(type, when, whenElapsed, operation, callPkg, directReceiver, listenerTag, pkg3);
                        if (this.mAlign_Set > this.mBatch.end && !this.SCREEN_ON) {
                            VivoAlarmMgrServiceImpl.this.mService.setLocked(2, nextWakeup);
                        }
                        return flags;
                    }
                }
                return flags;
            }
            if (this.SCREEN_ON || this.WIFI_ON) {
                addToWakeupBatch(type, when, whenElapsed, operation, callPkg, directReceiver, listenerTag, pkg);
            }
            return flags;
        }

        private void addToWakeupBatch(int type, long when, long whenElapsed, PendingIntent operation, String callPkg, IAlarmListener directReceiver, String listenerTag, String pkg) {
            if (AlarmManagerService.localLOGV) {
                VLog.d("AlarmAlign", "add to wakeup whenElapsed = " + whenElapsed + ", pkg = " + pkg);
            }
            Alarm a = new Alarm(type, when, whenElapsed, this.MEX, 0L, operation, directReceiver, listenerTag, (WorkSource) null, 0, (AlarmManager.AlarmClockInfo) null, 0, callPkg, (Bundle) null, 0);
            this.mBatch.add(a);
            if (AlarmManagerService.localLOGV) {
                logMustBatch();
            }
        }

        public long checkWhenElapsedTime(int type, long when, long whenElapsed, PendingIntent operation, int flags, String callPkg, IAlarmListener directReceiver, String listenerTag, long nextNonWakeup, long nextWakeup) {
            long whenElapsed2 = whenElapsed;
            if (this.APP_ALARM_ALIGN && !this.SCREEN_ON && !this.WIFI_ON) {
                String pkg = operation == null ? callPkg : operation.getTargetPackage();
                if (this.mAppAlignList.contains(pkg)) {
                    SimpleDateFormat sdFormat = new SimpleDateFormat(VivoAlarmMgrServiceImpl.DATE_FORMAT_PATTERN);
                    String oriWhenElapsedStr = sdFormat.format(new Date((System.currentTimeMillis() + whenElapsed2) - SystemClock.elapsedRealtime()));
                    whenElapsed2 = getAlignElapsedTime(whenElapsed2);
                    String adjustWhenElapsedStr = sdFormat.format(new Date((System.currentTimeMillis() + whenElapsed2) - SystemClock.elapsedRealtime()));
                    if (AlarmManagerService.localLOGV) {
                        VLog.d("AlarmAlign", "app align list : pkg = " + pkg + " ,origin whenElapsed = " + oriWhenElapsedStr + " , adjust whenElapsed = " + adjustWhenElapsedStr);
                    }
                }
            }
            return whenElapsed2;
        }

        private long getAlignElapsedTime(long when) {
            long curTime = SystemClock.elapsedRealtime();
            if (curTime >= this.mNextTime) {
                this.mNextTime += (this.STEP - GAP) * (((int) ((curTime - this.mNextTime) / this.STEP)) + 1);
            }
            int steps = when > this.mNextTime ? (int) ((when - this.mNextTime) / this.STEP) : 0;
            return this.mNextTime + (steps * (this.STEP - GAP));
        }

        void remove(final int userHandle) {
            if (AlarmManagerService.localLOGV) {
                VLog.d("AlarmAlign", "remove userHandle = " + userHandle);
            }
            Predicate<Alarm> whichAlarms = new Predicate() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$AlarmAlign$$ExternalSyntheticLambda1
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoAlarmMgrServiceImpl.AlarmAlign.lambda$remove$0(userHandle, (Alarm) obj);
                }
            };
            boolean didRemove = this.mBatch.remove(whichAlarms);
            boolean didRemoveNw = this.mNwBatch.remove(whichAlarms);
            if (AlarmManagerService.localLOGV && didRemove) {
                logMustBatch();
            }
            if (!AlarmManagerService.localLOGV || !didRemoveNw) {
                return;
            }
            logMustNwBatch();
        }

        static /* synthetic */ boolean lambda$remove$0(int userHandle, Alarm a) {
            return UserHandle.getUserId(a.creatorUid) == userHandle;
        }

        void remove(final PendingIntent operation, final IAlarmListener directReceiver) {
            Predicate<Alarm> whichAlarms = new Predicate() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$AlarmAlign$$ExternalSyntheticLambda2
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((Alarm) obj).matches(operation, directReceiver);
                }
            };
            boolean didRemove = this.mBatch.remove(whichAlarms);
            if (AlarmManagerService.localLOGV && didRemove) {
                logMustBatch();
            }
            boolean didRemoveNw = this.mNwBatch.remove(whichAlarms);
            if (!AlarmManagerService.localLOGV || !didRemoveNw) {
                return;
            }
            logMustNwBatch();
        }

        void logMustBatch() {
            long ident = Binder.clearCallingIdentity();
            int printSize = this.mBatch.size() <= 2 ? this.mBatch.size() : 2;
            for (int i = 0; i < printSize; i++) {
                Alarm a = this.mBatch.get(i);
                if (AlarmManagerService.localLOGV) {
                    SimpleDateFormat sdFormat = new SimpleDateFormat(VivoAlarmMgrServiceImpl.DATE_FORMAT_PATTERN);
                    String whenElapsedStr = sdFormat.format(new Date((System.currentTimeMillis() + a.getWhenElapsed()) - SystemClock.elapsedRealtime()));
                    VLog.d("AlarmAlign", "list mBatch[" + i + "] whenElapsed = " + whenElapsedStr + ", maxWhenElapsed = " + a.getMaxWhenElapsed() + ", pkg = " + (a.operation == null ? a.packageName : a.operation.getTargetPackage()) + ", action = " + (a.operation == null ? a.listenerTag : a.operation.getIntent().getAction()));
                }
            }
            Binder.restoreCallingIdentity(ident);
        }

        void logMustNwBatch() {
            int printSize = this.mNwBatch.size() <= 2 ? this.mNwBatch.size() : 2;
            for (int i = 0; i < printSize; i++) {
                Alarm a = this.mNwBatch.get(i);
                if (AlarmManagerService.localLOGV) {
                    VLog.d("AlarmAlign", "list mNwBatch[" + i + "] whenElapsed = " + a.getWhenElapsed() + ", maxWhenElapsed = " + a.getMaxWhenElapsed() + ", pkg = " + (a.operation == null ? a.packageName : a.operation.getTargetPackage()) + ", action = " + (a.operation == null ? a.listenerTag : a.operation.getIntent().getAction()));
                }
            }
        }

        void remove(final String packageName) {
            if (AlarmManagerService.localLOGV) {
                VLog.d("AlarmAlign", "remove packageName = " + packageName);
            }
            Predicate<Alarm> whichAlarms = new Predicate() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$AlarmAlign$$ExternalSyntheticLambda0
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((Alarm) obj).matches(packageName);
                }
            };
            for (int i = 0; i < this.mPkgList.length; i++) {
                if (this.mPkgList[i].equals(packageName)) {
                    boolean didRemove = this.mBatch.remove(whichAlarms);
                    if (AlarmManagerService.localLOGV && didRemove) {
                        logMustBatch();
                    }
                }
            }
            for (int i2 = 0; i2 < this.mNwPkgList.length; i2++) {
                if (this.mNwPkgList[i2].equals(packageName)) {
                    boolean didRemoveNw = this.mNwBatch.remove(whichAlarms);
                    if (AlarmManagerService.localLOGV && didRemoveNw) {
                        logMustNwBatch();
                    }
                }
            }
        }

        public long checkSet(int type, long when, long nextNonWakeup, long nextWakeup) {
            int steps;
            int steps2;
            long curTime;
            long when2 = when;
            if (this.SCREEN_ON) {
                if (AlarmManagerService.localLOGV) {
                    VLog.d("AlarmAlign", "checkSet SCREEN_ON, type = " + type + ", when = " + when2);
                }
                if (when2 < 0) {
                    return 0L;
                }
                return when2;
            }
            boolean noWake = (type & 1) != 0;
            if (noWake) {
                if (this.mNwBatch.size() > 0) {
                    long when3 = this.mNwBatch.end;
                    if (this.mAlign_NonWake_Set == when3) {
                        return -111L;
                    }
                    this.mAlign_NonWake_Set = when3;
                    return when3;
                }
                when2 = nextWakeup;
            }
            long curTime2 = SystemClock.elapsedRealtime();
            while (this.mBatch.end <= curTime2) {
                this.mBatch.remove(this.mBatch.end);
            }
            if (curTime2 >= this.mNextTime) {
                steps = 0;
                this.mNextTime += (this.STEP - GAP) * (((int) ((curTime2 - this.mNextTime) / this.STEP)) + 1);
            } else {
                steps = 0;
            }
            if (when2 > this.mNextTime) {
                steps2 = ((int) ((when2 - this.mNextTime) / this.STEP)) + 1;
            } else {
                steps2 = steps;
            }
            long setTime = this.mNextTime + (steps2 * (this.STEP - GAP));
            if (this.mBatch.size() <= 0 || this.mBatch.end >= setTime || noWake) {
                curTime = curTime2;
            } else {
                SimpleDateFormat sdFormat = new SimpleDateFormat(VivoAlarmMgrServiceImpl.DATE_FORMAT_PATTERN);
                curTime = curTime2;
                String batchEnd = sdFormat.format(new Date((System.currentTimeMillis() + this.mBatch.end) - SystemClock.elapsedRealtime()));
                String stime = sdFormat.format(new Date((System.currentTimeMillis() + setTime) - SystemClock.elapsedRealtime()));
                if (AlarmManagerService.localLOGV) {
                    VLog.d("AlarmAlign", "checkSet OFF, hasMustWake = " + this.mBatch.end + ", " + batchEnd + ", setTime = " + setTime + ", " + stime);
                }
                setTime = this.mBatch.end;
            }
            if (AlarmManagerService.localLOGV) {
                VLog.d("AlarmAlign", "checkSet OFF, type=" + type + ", when=" + when2 + ", set=" + setTime + ", now=" + curTime + ", next=" + this.mNextTime + ", align=" + this.mAlign_Set + ", nonAlign=" + this.mAlign_NonWake_Set + ", nextWakeup=" + nextWakeup + ", nextNonWakeup=" + nextNonWakeup);
            }
            if (!noWake) {
                this.mWake_Set = true;
                if (this.mAlign_Set == setTime) {
                    return -111L;
                }
                this.mAlign_Set = setTime;
            } else {
                if (this.mAlign_NonWake_Set == setTime) {
                    return -111L;
                }
                this.mAlign_NonWake_Set = setTime;
            }
            return setTime;
        }

        public boolean isFilter(PendingIntent operation, String pkg, String action) {
            if (VivoPermissionUtils.OS_PKG.equals(pkg) && action != null && action.contains("DeviceIdleController")) {
                return true;
            }
            if (operation != null) {
                pkg = operation.getTargetPackage();
            }
            for (int i = 0; i < this.mPkgList.length; i++) {
                if (this.mPkgList[i].equals(pkg)) {
                    if (this.mActionList[i].length == 0) {
                        if (AlarmManagerService.localLOGV) {
                            VLog.d("AlarmAlign", "alarm white app list---------- appName = " + this.mPkgList[i]);
                        }
                        return true;
                    }
                    if (operation != null) {
                        long ident = Binder.clearCallingIdentity();
                        action = operation.getIntent().getAction();
                        Binder.restoreCallingIdentity(ident);
                    }
                    if (action != null) {
                        for (int j = 0; j < this.mActionList[i].length; j++) {
                            if (action.startsWith(this.mActionList[i][j])) {
                                if (AlarmManagerService.localLOGV) {
                                    VLog.d("AlarmAlign", "alarm white app list: action= " + this.mActionList[i][j]);
                                }
                                return true;
                            }
                        }
                    } else {
                        continue;
                    }
                }
            }
            return false;
        }

        public boolean isFilterNw(PendingIntent operation, String pkg, String action) {
            if (VivoPermissionUtils.OS_PKG.equals(pkg) && action != null && action.contains("DeviceIdleController")) {
                return true;
            }
            if (operation != null) {
                pkg = operation.getTargetPackage();
            }
            for (int i = 0; i < this.mNwPkgList.length; i++) {
                if (this.mNwPkgList[i].equals(pkg)) {
                    if (this.mNwActionList[i].length <= 0) {
                        return true;
                    }
                    if (operation != null) {
                        long ident = Binder.clearCallingIdentity();
                        action = operation.getIntent().getAction();
                        Binder.restoreCallingIdentity(ident);
                    }
                    if (action != null) {
                        for (int j = 0; j < this.mNwActionList[i].length; j++) {
                            if (action.equals(this.mNwActionList[i][j])) {
                                return true;
                            }
                        }
                    } else {
                        continue;
                    }
                }
            }
            return false;
        }

        public boolean setConfig(int type, PendingIntent operation, long nextNonWakeup, long nextWakeup, ArrayList<Alarm> alarms) {
            boolean z;
            long j;
            long j2;
            String str;
            long curTime;
            String str2;
            ArrayList<Alarm> arrayList = alarms;
            if (operation != null && ProxyConfigs.CTRL_MODULE_PEM.equals(operation.getTargetPackage())) {
                long curTime2 = SystemClock.elapsedRealtime();
                String str3 = "AlarmAlign";
                switch (type) {
                    case -20000:
                        z = true;
                        VivoAlarmMgrServiceImpl.sALARM_ALIGN_RUNING = false;
                        VivoAlarmMgrServiceImpl.this.mService.setLocked(2, nextWakeup);
                        VivoAlarmMgrServiceImpl.this.mService.setLocked(3, nextNonWakeup);
                        if (AlarmManagerService.localLOGV) {
                            VLog.d("AlarmAlign", "go to stop!");
                        }
                        return z;
                    case -12309:
                        z = true;
                        this.WIFI_ON = false;
                        if (AlarmManagerService.localLOGV) {
                            VLog.d("AlarmAlign", "go to WIFI_OFF, curTime = " + curTime2);
                        }
                        return z;
                    case -12308:
                        z = true;
                        this.WIFI_ON = true;
                        if (AlarmManagerService.localLOGV) {
                            VLog.d("AlarmAlign", "go to WIFI_ON, curTime = " + curTime2);
                        }
                        return z;
                    case -12307:
                        z = true;
                        long sleepIdent = Binder.clearCallingIdentity();
                        Intent sleepIntent = operation.getIntent();
                        Binder.restoreCallingIdentity(sleepIdent);
                        this.STEP = sleepIntent.getLongExtra("time", 300000L);
                        if (AlarmManagerService.localLOGV) {
                            VLog.d("AlarmAlign", "sleep mode set STEP = " + this.STEP);
                        }
                        return z;
                    case -12306:
                        z = true;
                        if (AlarmManagerService.localLOGV) {
                            VLog.d("AlarmAlign", "go to SCREEN_OFF, curTime = " + curTime2 + ", mNextTime = " + this.mNextTime + ", nextWakeup = " + nextWakeup + ", nextNonWakeup = " + nextNonWakeup + ", mNextTime = " + this.mNextTime);
                        }
                        this.mAlign_Set = 0L;
                        this.mAlign_NonWake_Set = 0L;
                        this.SCREEN_ON = false;
                        return z;
                    case -12305:
                        z = true;
                        this.SCREEN_ON = true;
                        if (AlarmManagerService.localLOGV) {
                            j2 = nextWakeup;
                            j = nextNonWakeup;
                            VLog.d("AlarmAlign", "go to SCREEN_ON, curTime = " + curTime2 + ", mAlign_Set = " + this.mAlign_Set + ", mAlign_NonWake_Set = " + this.mAlign_NonWake_Set + ", nextWakeup = " + j2 + ", nextNonWakeup = " + j + ", mNextTime = " + this.mNextTime);
                        } else {
                            j = nextNonWakeup;
                            j2 = nextWakeup;
                        }
                        if (this.mAlign_NonWake_Set > 0) {
                            VivoAlarmMgrServiceImpl.this.mService.setLocked(3, j);
                        }
                        if (this.mAlign_Set > 0) {
                            VivoAlarmMgrServiceImpl.this.mService.setLocked(2, j2);
                        }
                        return z;
                    case ProcessList.INVALID_ADJ /* -10000 */:
                        long ident = Binder.clearCallingIdentity();
                        Intent intent = operation.getIntent();
                        Binder.restoreCallingIdentity(ident);
                        this.STEP = intent.getLongExtra("time", 300000L);
                        this.MEX = intent.getLongExtra("ex_time", 3000L);
                        this.DEBUG = intent.getIntExtra("adebug", 0) > 0;
                        this.SCREEN_ON = intent.getBooleanExtra("screen", true);
                        this.WIFI_ON = intent.getBooleanExtra("wifi", false);
                        this.APP_ALARM_ALIGN = intent.getBooleanExtra("app_alarm_align", false);
                        this.RUN_GMS = intent.getBooleanExtra("run_gms", false);
                        int size = intent.getIntExtra(VCD_FF_1.KEY_SIZE, 0);
                        String[] pkglist = new String[size];
                        String[][] actionList = new String[size][];
                        if (AlarmManagerService.localLOGV) {
                            VLog.d("AlarmAlign", "START STEP = " + this.STEP + ", MEX = " + this.MEX + ", SCREEN_ON = " + this.SCREEN_ON + ", mPkgList size = " + size + ", app align = " + this.APP_ALARM_ALIGN + ", WIFI_ON = " + this.WIFI_ON);
                        }
                        int i = 0;
                        while (i < size) {
                            int size2 = size;
                            long curTime3 = curTime2;
                            pkglist[i] = intent.getStringExtra("pkg" + i);
                            if (pkglist[i] == null) {
                                if (AlarmManagerService.localLOGV) {
                                    VLog.d("AlarmAlign", "error pkg list for index = " + i);
                                    return false;
                                }
                                return false;
                            }
                            int actionSize = intent.getIntExtra(VCD_FF_1.KEY_SIZE + i, 0);
                            actionList[i] = new String[actionSize];
                            if (AlarmManagerService.localLOGV) {
                                VLog.d("AlarmAlign", "START pkglist[" + i + "] = " + pkglist[i] + ", actionSize = " + actionList[i].length);
                            }
                            for (int k = 0; k < actionSize; k++) {
                                actionList[i][k] = intent.getStringExtra(VivoMultiLandsConstants.ACTION + i + "-" + k);
                                if (actionList[i][k] == null) {
                                    if (AlarmManagerService.localLOGV) {
                                        VLog.d("AlarmAlign", "error action list for pkg index = " + i + ", action index = " + k);
                                        return false;
                                    }
                                    return false;
                                }
                                if (AlarmManagerService.localLOGV) {
                                    VLog.d("AlarmAlign", "START actionList[" + i + "][" + k + "] = " + actionList[i][k]);
                                }
                            }
                            i++;
                            size = size2;
                            curTime2 = curTime3;
                        }
                        long curTime4 = curTime2;
                        this.mActionList = actionList;
                        this.mPkgList = pkglist;
                        if (!this.APP_ALARM_ALIGN) {
                            this.mAppAlignList = null;
                        } else {
                            int app_size = intent.getIntExtra("app_size", 0);
                            this.mAppAlignList = new ArrayList<>();
                            for (int i2 = 0; i2 < app_size; i2++) {
                                String pkgName = intent.getStringExtra(DataReportNova.REPORT_APP_PKG_KEY + i2);
                                if (pkgName != null && !this.mAppAlignList.contains(pkgName)) {
                                    this.mAppAlignList.add(pkgName);
                                    if (AlarmManagerService.localLOGV) {
                                        VLog.d("AlarmAlign", "app align pkg setconfig, add pkg = " + pkgName);
                                    }
                                }
                            }
                        }
                        String str4 = "nwsize";
                        int nwSize = intent.getIntExtra("nwsize", 0);
                        String[] nwPkgList = new String[nwSize];
                        String[][] nwActionList = new String[nwSize][];
                        int i3 = 0;
                        while (i3 < nwSize) {
                            String[] pkglist2 = pkglist;
                            String[][] actionList2 = actionList;
                            nwPkgList[i3] = intent.getStringExtra("nwpkg" + i3);
                            if (nwPkgList[i3] == null) {
                                if (AlarmManagerService.localLOGV) {
                                    VLog.d("AlarmAlign", "error nwpkg list for index = " + i3);
                                    return false;
                                }
                                return false;
                            }
                            int nwActionSize = intent.getIntExtra(str4 + i3, 0);
                            nwActionList[i3] = new String[nwActionSize];
                            if (AlarmManagerService.localLOGV) {
                                str2 = str4;
                                VLog.d("AlarmAlign", "START pkglist[" + i3 + "] = " + nwPkgList[i3] + ", actionSize = " + nwActionList[i3].length);
                            } else {
                                str2 = str4;
                            }
                            int k2 = 0;
                            while (k2 < nwActionSize) {
                                int nwActionSize2 = nwActionSize;
                                int nwSize2 = nwSize;
                                nwActionList[i3][k2] = intent.getStringExtra("nwaction" + i3 + "-" + k2);
                                if (nwActionList[i3][k2] != null) {
                                    if (AlarmManagerService.localLOGV) {
                                        VLog.d("AlarmAlign", "START nwactionList[" + i3 + "][" + k2 + "] = " + nwActionList[i3][k2]);
                                    }
                                    k2++;
                                    nwActionSize = nwActionSize2;
                                    nwSize = nwSize2;
                                } else {
                                    if (AlarmManagerService.localLOGV) {
                                        VLog.d("AlarmAlign", "error action list for nwpkg index = " + i3 + ", nwaction index = " + k2);
                                        return false;
                                    }
                                    return false;
                                }
                            }
                            i3++;
                            pkglist = pkglist2;
                            actionList = actionList2;
                            str4 = str2;
                        }
                        int fixGapTime = 0;
                        this.mNwActionList = nwActionList;
                        this.mNwPkgList = nwPkgList;
                        this.mBatch = new AlarmBatch();
                        this.mNwBatch = new AlarmBatch();
                        if (arrayList != null) {
                            int f = 0;
                            while (f < alarms.size()) {
                                Alarm a = arrayList.get(f);
                                int fixGapTime2 = a.getWhenElapsed() - curTime4 < 10000 ? 10000 : fixGapTime;
                                addAlarm(a.type, a.origWhen + fixGapTime2, a.getWhenElapsed() + fixGapTime2, a.operation, a.flags, a.packageName, a.listener, a.alarmClock, a.listenerTag, nextNonWakeup, nextWakeup);
                                f++;
                                arrayList = alarms;
                                nwActionList = nwActionList;
                                nwPkgList = nwPkgList;
                                intent = intent;
                                curTime4 = curTime4;
                                str3 = str3;
                                fixGapTime = 0;
                            }
                            str = str3;
                            curTime = curTime4;
                        } else {
                            str = "AlarmAlign";
                            curTime = curTime4;
                        }
                        this.mNextTime = this.STEP + curTime;
                        if (VivoStats.mSupportPemAlarm) {
                            z = true;
                            VivoAlarmMgrServiceImpl.sALARM_ALIGN_RUNING = true;
                        } else {
                            z = true;
                        }
                        if (AlarmManagerService.localLOGV) {
                            VLog.d(str, "go to start, mNextTime = " + this.mNextTime + ", mSupportPemAlarm = " + VivoStats.mSupportPemAlarm + ", is RUN_GMS = " + this.RUN_GMS);
                        }
                        return z;
                    default:
                        return false;
                }
            }
            return false;
        }
    }

    public void initVivoCustom() {
        this.mDpm = (DevicePolicyManager) this.mContext.getSystemService("device_policy");
        if (this.mDpm != null) {
            int type = this.mDpm.getCustomType();
            if (type > 0) {
                this.mIsCustom = true;
                this.mCustomPkgs = (ArrayList) this.mDpm.getCustomPkgs();
                if (IS_LOG_CTRL_OPEN && this.mCustomPkgs != null) {
                    VSlog.d(TAG_MORE_LOG, "mIsCustom:" + this.mIsCustom + " size:" + this.mCustomPkgs.size());
                }
            }
            this.mDpm.getRestrictionInfoList(null, 1509);
            this.mVivoPolicyManagerInternal = (VivoPolicyManagerInternal) LocalServices.getService(VivoPolicyManagerInternal.class);
            if (this.mVivoPolicyManagerInternal != null) {
                this.mVivoPolicyManagerInternal.setVivoPolicyListener(new VivoPolicyManagerInternal.VivoPolicyListener() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl.2
                    public void onVivoPolicyChanged(int poId) {
                        if (poId == 0 || poId == 101) {
                            VivoAlarmMgrServiceImpl.this.mDpm.getRestrictionInfoList(null, 1509);
                        }
                        if (poId == -1) {
                            VivoAlarmMgrServiceImpl.this.mCustomPkgs = (ArrayList) VivoAlarmMgrServiceImpl.this.mDpm.getCustomPkgs();
                            if (VivoAlarmMgrServiceImpl.IS_LOG_CTRL_OPEN && VivoAlarmMgrServiceImpl.this.mCustomPkgs != null) {
                                VSlog.d(VivoAlarmMgrServiceImpl.TAG_MORE_LOG, "mIsCustom:" + VivoAlarmMgrServiceImpl.this.mIsCustom + " size:" + VivoAlarmMgrServiceImpl.this.mCustomPkgs.size());
                            }
                        }
                    }
                });
            }
        }
    }

    public void reportExceptionInfo(Alarm alarm) {
        if (this.mIsCustom && this.mCustomPkgs != null && alarm.packageName != null && this.mCustomPkgs.contains(alarm.packageName)) {
            if (IS_LOG_CTRL_OPEN) {
                VSlog.d(TAG_MORE_LOG, "reportExceptionInfo alarm.packageName:" + alarm.packageName);
            }
            Bundle data = new Bundle();
            data.putString("package_name", alarm.packageName);
            if (this.mDpm != null) {
                this.mDpm.reportExceptionInfo(4003, data);
            } else if (IS_LOG_CTRL_OPEN) {
                VSlog.d(TAG_MORE_LOG, "DevicePolicyManager is null");
            }
        }
    }

    public int backupFrozenAppAlarm(final int uid, final String packageName) {
        ArrayList<Alarm> alarmList = new ArrayList<>();
        synchronized (this.mService.mLock) {
            Predicate<Alarm> whichAlarms = new Predicate() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$$ExternalSyntheticLambda4
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return VivoAlarmMgrServiceImpl.lambda$backupFrozenAppAlarm$0(uid, packageName, (Alarm) obj);
                }
            };
            ArrayList<Alarm> allAlarms = this.mService.mAlarmStore.asList();
            Iterator<Alarm> it = allAlarms.iterator();
            while (it.hasNext()) {
                Alarm a = it.next();
                if (whichAlarms.test(a) && !alarmList.contains(a) && !allowWhenFrozen(a)) {
                    alarmList.add(a);
                    if (AlarmManagerService.localLOGV) {
                        VLog.i(TAG, "backupFrozenAppAlarm pkg:[" + packageName + "] uid:[" + uid + "], remove alarm: " + a);
                    }
                }
            }
            for (int i = this.mService.mPendingBackgroundAlarms.size() - 1; i >= 0; i--) {
                ArrayList<Alarm> alarmsForUid = (ArrayList) this.mService.mPendingBackgroundAlarms.valueAt(i);
                for (int j = alarmsForUid.size() - 1; j >= 0; j--) {
                    Alarm a2 = alarmsForUid.get(j);
                    if (whichAlarms.test(a2) && !alarmList.contains(a2)) {
                        alarmList.add(a2);
                    }
                }
            }
            String key = packageName + "_" + UserHandle.getUserId(uid);
            this.mAlarmBatchesFrozen.put(key, alarmList);
            this.mService.removeAlarmsInternalLocked(new Predicate() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$$ExternalSyntheticLambda5
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return this.f$0.lambda$backupFrozenAppAlarm$1(uid, (Alarm) obj);
                }
            }, 7);
        }
        return alarmList.size();
    }

    static /* synthetic */ boolean lambda$backupFrozenAppAlarm$0(int uid, String packageName, Alarm a) {
        return a.uid == uid && a.matches(packageName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$backupFrozenAppAlarm$1(int uid, Alarm alarm) {
        return alarm.uid == uid && !allowWhenFrozen(alarm);
    }

    public int restoreFrozenAppAlarm(int uid, String packageName) throws Throwable {
        String key;
        ArrayList<Alarm> alarmList;
        int i;
        VivoAlarmMgrServiceImpl vivoAlarmMgrServiceImpl = this;
        String str = packageName;
        synchronized (vivoAlarmMgrServiceImpl.mService.mLock) {
            try {
                String key2 = str + "_" + UserHandle.getUserId(uid);
                ArrayList<Alarm> alarmList2 = vivoAlarmMgrServiceImpl.mAlarmBatchesFrozen.remove(key2);
                if (alarmList2 != null) {
                    int i2 = alarmList2.size() - 1;
                    while (i2 >= 0) {
                        Alarm alarm = alarmList2.get(i2);
                        if (alarm.getWhenElapsed() <= SystemClock.elapsedRealtime() - 60000) {
                            key = key2;
                            alarmList = alarmList2;
                            i = i2;
                        } else {
                            if (AlarmManagerService.localLOGV) {
                                try {
                                    VLog.d(TAG, "restoreFrozenAppAlarm pkg:[" + str + "] uid:[" + uid + "], add alarm: " + alarm + ", curTime: " + SystemClock.elapsedRealtime());
                                } catch (Throwable th) {
                                    th = th;
                                    throw th;
                                }
                            }
                            AlarmManagerService alarmManagerService = vivoAlarmMgrServiceImpl.mService;
                            int i3 = alarm.type;
                            long j = alarm.origWhen;
                            long whenElapsed = alarm.getWhenElapsed();
                            long j2 = alarm.windowLength;
                            key = key2;
                            long j3 = alarm.repeatInterval;
                            PendingIntent pendingIntent = alarm.operation;
                            IAlarmListener iAlarmListener = alarm.listener;
                            alarmList = alarmList2;
                            String str2 = alarm.listenerTag;
                            i = i2;
                            int i4 = alarm.flags;
                            alarmManagerService.setImplLocked(i3, j, whenElapsed, j2, j3, pendingIntent, iAlarmListener, str2, i4, alarm.workSource, alarm.alarmClock, alarm.uid, alarm.packageName, alarm.mIdleOptions, alarm.exactAllowReason, alarm.mProcName);
                        }
                        i2 = i - 1;
                        vivoAlarmMgrServiceImpl = this;
                        str = packageName;
                        key2 = key;
                        alarmList2 = alarmList;
                    }
                    return alarmList2.size();
                }
                return 0;
            } catch (Throwable th2) {
                th = th2;
            }
        }
    }

    private boolean allowWhenFrozen(Alarm alarm) {
        if (alarm.alarmClock != null) {
            VSlog.d(TAG, "allow alarm clocks: " + alarm);
            return true;
        }
        if (alarm.operation != null && alarm.operation.isActivity()) {
            VSlog.d(TAG, "allow starting actual UI alarm: " + alarm);
            return true;
        }
        return false;
    }

    public boolean updateAlarmsIfNeeded(final int uid, final String packageName, final boolean isFrozen) {
        if (AlarmManagerService.localLOGV) {
            VLog.i(TAG, "updateAlarmsIfNeeded called, uid:" + uid + ", packageName:" + packageName + ", isFrozen:" + isFrozen);
        }
        boolean isScreenOn = this.mService.mInteractive;
        if (!isScreenOn && isFrozen) {
            VLog.i(TAG, "Not needed to update alarms, screen is off");
            return false;
        }
        VLog.i(TAG, "Need to update alarms, isScreenOn:" + isScreenOn);
        synchronized (this.mService.mLock) {
            boolean isChanged = this.mService.mAlarmStore.updateAlarmDeliveries(new AlarmStore.AlarmDeliveryCalculator() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$$ExternalSyntheticLambda3
                public final boolean updateAlarmDelivery(Alarm alarm) {
                    return this.f$0.lambda$updateAlarmsIfNeeded$2(uid, packageName, isFrozen, alarm);
                }
            });
            if (AlarmManagerService.localLOGV) {
                VLog.i(TAG, "updateAlarmsIfNeeded, isChanged:" + isChanged + ", uid:" + uid + ", packageName:" + packageName + ", isFrozen:" + isFrozen);
            }
            if (!isChanged) {
                return false;
            }
            this.mService.rescheduleKernelAlarmsLocked();
            this.mService.updateNextAlarmClockLocked();
            return true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$updateAlarmsIfNeeded$2(int uid, String packageName, boolean isFrozen, Alarm alarm) {
        if (alarm.uid != uid || !alarm.matches(packageName)) {
            return false;
        }
        if (isFrozen) {
            return updateAlarm(alarm);
        }
        return lambda$resetAlarms$3(alarm);
    }

    public void resetAlarms() {
        if (AlarmManagerService.localLOGV) {
            VLog.i(TAG, "resetAlarms called");
        }
        synchronized (this.mService.mLock) {
            this.mService.mAlarmStore.updateAlarmDeliveries(new AlarmStore.AlarmDeliveryCalculator() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$$ExternalSyntheticLambda2
                public final boolean updateAlarmDelivery(Alarm alarm) {
                    return this.f$0.lambda$resetAlarms$3(alarm);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: resetAlarm, reason: merged with bridge method [inline-methods] */
    public boolean lambda$resetAlarms$3(Alarm alarm) {
        if (!alarm.isUpdated()) {
            return false;
        }
        boolean result = alarm.setWindow(alarm.originWindowLength);
        alarm.originWhenElapsed = this.mService.convertToElapsed(alarm.origWhen, alarm.type);
        boolean result2 = result | alarm.setPolicyElapsed(0, alarm.originWhenElapsed);
        alarm.mIsUpdated = false;
        if (result2) {
            VLog.i(TAG, "Alarm reset:" + alarm + ", now:" + SystemClock.elapsedRealtime());
        }
        return result2;
    }

    private boolean updateAlarm(Alarm alarm) {
        long updateWhenElapsed = ((alarm.getWhenElapsed() + 150000) / 300000) * 300000;
        long updateMaxWhenElapsed = ((alarm.getMaxWhenElapsed() + 150000) / 300000) * 300000;
        if (updateWhenElapsed < SystemClock.elapsedRealtime() || updateMaxWhenElapsed < SystemClock.elapsedRealtime()) {
            updateWhenElapsed += 300000;
            updateMaxWhenElapsed += 300000;
        }
        boolean result = false;
        if (alarm.originWindowLength > 0) {
            long updatedDiff = updateMaxWhenElapsed - updateWhenElapsed;
            if (updatedDiff >= 300000) {
                result = alarm.setWindow(updatedDiff);
            } else {
                result = alarm.setWindow(300000 + updatedDiff);
            }
        }
        boolean result2 = result | alarm.setPolicyElapsed(0, updateWhenElapsed);
        if (result2) {
            alarm.mIsUpdated = true;
            VLog.i(TAG, "Alarm updated:" + alarm + ", now:" + SystemClock.elapsedRealtime());
        }
        return result2;
    }

    /* JADX WARN: Removed duplicated region for block: B:18:0x0044  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void updateKeyProcInfo(com.android.server.alarm.Alarm r12) {
        /*
            Method dump skipped, instructions count: 306
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.alarm.VivoAlarmMgrServiceImpl.updateKeyProcInfo(com.android.server.alarm.Alarm):void");
    }

    private void pruneDuplicatedInfo(long now) {
        if (now - this.mLastCheckPruneTime > 900000) {
            synchronized (this.mKeyProcessMap) {
                int size = this.mKeyProcessMap.size();
                if (size > 0) {
                    for (int i = size - 1; i >= 0; i--) {
                        Integer key = this.mKeyProcessMap.keyAt(i);
                        KeyProcessInfo info = this.mKeyProcessMap.get(key);
                        if (info != null && !info.isKeyProcess && info.alarmLastTriggerTime != 0 && now - info.alarmLastTriggerTime > 900000) {
                            if (AlarmManagerService.localLOGV) {
                                VSlog.d(TAG, "remove duplicated info:" + info);
                            }
                            this.mKeyProcessMap.remove(key);
                        }
                    }
                }
            }
            this.mLastCheckPruneTime = now;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void initKeyProcessJob() {
        JobScheduler js = (JobScheduler) this.mContext.getSystemService("jobscheduler");
        JobInfo.Builder builder = new JobInfo.Builder(100, new ComponentName(this.mContext, (Class<?>) KeyProcessCollectorJobService.class));
        builder.setPeriodic(TimeUnit.DAYS.toMillis(1L), StoreUtils.MILLIS_PER_HOUR).setRequiresCharging(true).setRequiresDeviceIdle(true).setRequiresBatteryNotLow(true);
        if (js.schedule(builder.build()) == 0) {
            if (this.mScheduleRetryTimes <= 3) {
                VSlog.w(TAG, "Failed to schedule key process job.. try again");
                this.mMainHandler.postDelayed(new Runnable() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.initKeyProcessJob();
                    }
                }, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
                this.mScheduleRetryTimes++;
                return;
            }
            VSlog.e(TAG, "Failed to schedule key process job.. no more try");
        }
    }

    public void onJobStart() {
        final FwNpsMetricsReporter reporter = new FwNpsMetricsReporter();
        synchronized (this.mKeyProcessMap) {
            if (this.mKeyProcessMap.size() > 0) {
                this.mKeyProcessMap.forEach(new BiConsumer() { // from class: com.android.server.alarm.VivoAlarmMgrServiceImpl$$ExternalSyntheticLambda0
                    @Override // java.util.function.BiConsumer
                    public final void accept(Object obj, Object obj2) {
                        VivoAlarmMgrServiceImpl.lambda$onJobStart$4(reporter, (Integer) obj, (KeyProcessInfo) obj2);
                    }
                });
            }
        }
        reporter.report();
    }

    static /* synthetic */ void lambda$onJobStart$4(FwNpsMetricsReporter reporter, Integer key, KeyProcessInfo info) {
        if (info.isKeyProcess) {
            reporter.addFwNpsMetrics(info);
        }
    }

    private int calculateHashKey(String packageName, String proc, String action) {
        return (packageName + "|" + proc + "|" + action).hashCode();
    }

    private boolean isKeyPushProcess(KeyProcessInfo info, long now) {
        int count = info.count;
        if (AlarmManagerService.localLOGV) {
            VSlog.i(TAG, "current count:" + count + ", procName:" + info.procName);
        }
        if (count <= 5) {
            return false;
        }
        long avgTime = computeAvgTime(info, now);
        if (AlarmManagerService.localLOGV) {
            VSlog.i(TAG, "avgTime:" + avgTime + ", count:" + count + ", procName:" + info.procName);
        }
        return isInInterval(avgTime);
    }

    private boolean isInInterval(long avgTime) {
        return avgTime >= 60000 && avgTime <= 900000;
    }

    private long computeAvgTime(KeyProcessInfo info, long now) {
        long lastTime = info.alarmLastTriggerTime;
        if (lastTime <= 0) {
            return 0L;
        }
        long diff = now - lastTime;
        long currentAvgTime = info.alarmAvgTime;
        if (AlarmManagerService.localLOGV) {
            VSlog.i(TAG, "computeAvgTime, diff:" + diff + ", currentAvgTime:" + currentAvgTime + ", lastTime:" + lastTime + ", procName:" + info.procName);
        }
        if (currentAvgTime <= 0) {
            return diff;
        }
        long maxValidTime = (long) (currentAvgTime * 3.0f);
        long minValidTime = (long) (currentAvgTime * 0.2f);
        if (diff >= minValidTime && diff <= maxValidTime) {
            return (currentAvgTime + diff) / 2;
        }
        return currentAvgTime;
    }

    public String getProcNameByPid(int pid) {
        String procName = "";
        long ident = Binder.clearCallingIdentity();
        try {
            if (this.mAm == null) {
                this.mAm = ActivityManager.getService();
            }
            procName = this.mAm.getProcNameByPid(pid);
        } catch (Exception e) {
            VSlog.e(TAG, "getProcNameByPid fail", e);
        }
        Binder.restoreCallingIdentity(ident);
        return procName;
    }

    public List<String> getKeyProcByName(String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return null;
        }
        List<String> keyProcs = new ArrayList<>(4);
        synchronized (this.mKeyProcessMap) {
            int size = this.mKeyProcessMap.size();
            for (int i = 0; i < size; i++) {
                KeyProcessInfo info = this.mKeyProcessMap.valueAt(i);
                if (TextUtils.equals(info.packageName, packageName) && info.isKeyProcess) {
                    keyProcs.add(info.procName);
                }
            }
        }
        return keyProcs;
    }

    public void onProcessDied(String procName) {
        if (!TextUtils.isEmpty(procName)) {
            this.mMainHandler.sendMessage(this.mMainHandler.obtainMessage(1003, procName));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onProcessDiedInternal(String procName) {
        synchronized (this.mKeyProcessMap) {
            int size = this.mKeyProcessMap.size();
            for (int i = size - 1; i >= 0; i--) {
                Integer key = this.mKeyProcessMap.keyAt(i);
                KeyProcessInfo info = this.mKeyProcessMap.get(key);
                if (info != null && TextUtils.equals(info.procName, procName)) {
                    if (info.isKeyProcess) {
                        info.alarmAvgTime = 0L;
                        info.alarmLastTriggerTime = 0L;
                        info.count = 0;
                    } else {
                        this.mKeyProcessMap.removeAt(i);
                    }
                }
            }
        }
    }

    public void registerFrozenStatsCallback(ImAppTcpStatsCallback callback) {
        this.mImAppTcpStatsCallback = callback;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadAlarmFile() {
        synchronized (this.mAlarmFile) {
            InputStream infile = null;
            try {
                try {
                    try {
                        try {
                            infile = this.mAlarmFile.openRead();
                            readAlarmXml(infile);
                        } catch (FileNotFoundException e) {
                        }
                    } catch (IOException e2) {
                        VSlog.e(TAG, "Unable to read alarm data", e2);
                    }
                } catch (NumberFormatException | XmlPullParserException e3) {
                    VSlog.e(TAG, "Unable to parse alarm data", e3);
                }
            } finally {
                IoUtils.closeQuietly(infile);
            }
        }
    }

    private void readAlarmXml(InputStream stream) throws XmlPullParserException, IOException, NumberFormatException {
        TypedXmlPullParser parser = Xml.resolvePullParser(stream);
        XmlUtils.beginDocument(parser, "alarm_manager");
        int outerDepth = parser.getDepth();
        while (XmlUtils.nextElementWithin(parser, outerDepth)) {
            if (TextUtils.equals(parser.getName(), "key_push_process")) {
                readKeyProcessInfos(parser);
            }
        }
    }

    private void readKeyProcessInfos(TypedXmlPullParser parser) throws XmlPullParserException, IOException {
        int type = parser.getEventType();
        String tag = parser.getName();
        if (type != 2 || !TextUtils.equals(tag, "key_push_process")) {
            return;
        }
        while (true) {
            int type2 = parser.next();
            if (type2 != 1) {
                String tag2 = parser.getName();
                if (type2 != 3 || !"key_push_process".equals(tag2)) {
                    if (type2 == 2 && "pkg".equals(tag2)) {
                        String proc = parser.getAttributeValue((String) null, "proc");
                        String action = parser.getAttributeValue((String) null, VivoMultiLandsConstants.ACTION);
                        String name = parser.getAttributeValue((String) null, "name");
                        if (TextUtils.isEmpty(name)) {
                            continue;
                        } else {
                            int hash = calculateHashKey(name, proc, action);
                            synchronized (this.mKeyProcessMap) {
                                KeyProcessInfo info = this.mKeyProcessMap.get(Integer.valueOf(hash));
                                if (info == null) {
                                    info = new KeyProcessInfo(name, proc, action);
                                    this.mKeyProcessMap.put(Integer.valueOf(hash), info);
                                }
                                info.isKeyProcess = true;
                            }
                        }
                    }
                } else {
                    return;
                }
            } else {
                return;
            }
        }
    }

    private void handleSaveAlarmFile() {
        if (!IoThread.getHandler().hasCallbacks(this.mSaveAlarmFile)) {
            IoThread.getHandler().postDelayed(this.mSaveAlarmFile, 500L);
        }
    }

    private final class SaveAlarmFileRunnable implements Runnable {
        private SaveAlarmFileRunnable() {
        }

        @Override // java.lang.Runnable
        public void run() {
            if (AlarmManagerService.localLOGV) {
                VSlog.d(VivoAlarmMgrServiceImpl.TAG, "handleSaveAlarmFile");
            }
            synchronized (VivoAlarmMgrServiceImpl.this.mAlarmFile) {
                try {
                    try {
                        FileOutputStream stream = VivoAlarmMgrServiceImpl.this.mAlarmFile.startWrite();
                        try {
                            VivoAlarmMgrServiceImpl.this.writeAlarmXml(stream);
                            VivoAlarmMgrServiceImpl.this.mAlarmFile.finishWrite(stream);
                        } catch (IOException e) {
                            VSlog.w(VivoAlarmMgrServiceImpl.TAG, "Failed to save file, restoring backup", e);
                            VivoAlarmMgrServiceImpl.this.mAlarmFile.failWrite(stream);
                        }
                    } catch (IOException e2) {
                        VSlog.w(VivoAlarmMgrServiceImpl.TAG, "Failed to save file", e2);
                    }
                } catch (Throwable th) {
                    throw th;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void writeAlarmXml(OutputStream stream) throws IOException {
        TypedXmlSerializer out = Xml.resolveSerializer(stream);
        out.startDocument((String) null, true);
        out.startTag((String) null, "alarm_manager");
        out.attributeInt((String) null, "ver", 1);
        writeKeyProcessData(out);
        out.endTag((String) null, "alarm_manager");
        out.endDocument();
    }

    private void writeKeyProcessData(TypedXmlSerializer out) throws IOException {
        int size;
        ArrayMap<Integer, KeyProcessInfo> dataToSave = null;
        synchronized (this.mKeyProcessMap) {
            if (this.mKeyProcessMap.size() > 0) {
                dataToSave = new ArrayMap<>(this.mKeyProcessMap);
            }
        }
        if (dataToSave != null && (size = dataToSave.size()) > 0) {
            out.startTag((String) null, "key_push_process");
            out.attributeInt((String) null, "ver", 1);
            for (int i = 0; i < size; i++) {
                KeyProcessInfo info = dataToSave.valueAt(i);
                if (info.isKeyProcess) {
                    out.startTag((String) null, "pkg");
                    out.attribute((String) null, "name", info.packageName);
                    out.attribute((String) null, "proc", info.procName);
                    out.attribute((String) null, VivoMultiLandsConstants.ACTION, info.action);
                    out.endTag((String) null, "pkg");
                }
            }
            out.endTag((String) null, "key_push_process");
        }
    }

    public void setPowerOnToRtc(long alarmTimeInMillis, PendingIntent pendingIntent) {
        if (sIsUnisocPlatform) {
            if (pendingIntent == null) {
                VLog.d(TAG, "setPowerOnToRtc denied, pendingIntent is null");
                return;
            }
            String callingPkg = this.mContext.getPackageManager().getNameForUid(Binder.getCallingUid());
            if (callingPkg == null || !POWEROFF_ALARM_WHITELIST.contains(callingPkg)) {
                VLog.d(TAG, "setPowerOnToRtc denied, callingPkg: " + callingPkg);
                return;
            }
            long ident = Binder.clearCallingIdentity();
            long alarmTime = alarmTimeInMillis - EARLY_TIME;
            try {
                VLog.d(TAG, "setPowerOnToRtc begin, alarmTime:" + alarmTime + ", pendingIntent:" + pendingIntent);
                VLog.d(TAG, "setPowerOnToRtc end, alarmTime:" + alarmTime + ", pendingIntent:" + pendingIntent);
            } finally {
                Binder.restoreCallingIdentity(ident);
            }
        }
    }
}
