package com.android.server.am.anr;

import android.app.IApplicationThread;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManagerInternal;
import android.os.Binder;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.os.SystemClock;
import android.os.UserHandle;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.AtomicFile;
import android.util.Pair;
import android.util.SparseArray;
import android.util.Xml;
import com.android.internal.os.TransferPipe;
import com.android.internal.util.DumpUtils;
import com.android.internal.util.FastPrintWriter;
import com.android.internal.util.XmlUtils;
import com.android.modules.utils.TypedXmlPullParser;
import com.android.modules.utils.TypedXmlSerializer;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.AmsConfigManager;
import com.android.server.am.ProcessRecord;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.app.anr.IANRManager;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Objects;
import libcore.io.IoUtils;
import org.xmlpull.v1.XmlPullParserException;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ANRManagerService extends IANRManager.Stub {
    private static final String ANR_FILE_PREFIX = "trace_";
    private static final String ANR_FILE_SUFFIX = ".txt";
    private static final String ATTR_PACKAGE_MONITOR_LEVEL = "level";
    private static final String ATTR_PACKAGE_MONITOR_META_LEVEL = "meta_level";
    private static final String ATTR_PACKAGE_MONITOR_PACKAGE = "pkg";
    private static final boolean DEBUG_LOGGER = true;
    private static final int DURATION_DUMP_PROCESS_TRACE = 5000;
    private static final int DURATION_DUMP_PROCESS_TRACE_SEC = 5;
    private static final int MAX_PROCESS_TRACE_COUNT = 3;
    private static final int MODE_ENABLE_ALL = 3;
    private static final int MODE_ENABLE_NAME_LIST_ONLY = 2;
    private static final int MODE_ENABLE_SYSTEM_ONLY = 1;
    private static final int MODE_OFF = 0;
    private static final int MSG_CLEAR_CACHED_TRACES = 102;
    private static final int MSG_CLEAR_TRACES = 100;
    private static final int MSG_REQUEST_DUMP_SELF = 101;
    private static final String ROOT_PKG = "root";
    private static final String TAG = "ANRManager";
    private static final String TAG_PACKAGE_MONITOR_ITEM = "item";
    private static final String TAG_PACKAGE_MONITOR_STATES = "monitor-states";
    private final AmsConfigManager mAMSConfigManager;
    private final Context mContext;
    private List<String> mDebuggablePackages;
    private final int mEnableMode;
    private final Handler mHandler;
    private final ActivityManagerService mService;
    public static volatile ArrayList<File> dumpProcessFiles = new ArrayList<>();
    private static final String ANR_TRACE_DIR = "/data/anr" + File.separator + "anrmanager";
    private final SparseArray<Long> mDumpTime = new SparseArray<>();
    private final Map<String, Pair<Integer, Integer>> mPackageANRMonitorLevels = new ArrayMap();
    private final Map<Long, String> mSystemServerTraces = new ArrayMap(16);
    private final AtomicFile mStatesFile = new AtomicFile(new File("/data/bbkcore/anr_monitor_state.xml"), "anr_monitor_states");
    private final SparseArray<Integer> mBinderTransactionPids = new SparseArray<>();
    private int[] mZygotePids = null;
    private boolean mSuppressingDumpProcess = false;
    private boolean mInit = false;
    private final Runnable savePackageMonitorStatesRunnable = new Runnable() { // from class: com.android.server.am.anr.ANRManagerService$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() throws IOException {
            this.f$0.lambda$new$0();
        }
    };
    private final SimpleDateFormat mAnrFileDateFormat = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS");

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:16:0x00c1  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public ANRManagerService(android.content.Context r7, com.android.server.am.ActivityManagerService r8) {
        /*
            Method dump skipped, instructions count: 264
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.am.anr.ANRManagerService.<init>(android.content.Context, com.android.server.am.ActivityManagerService):void");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadPackageEnabledLevel() {
        FileInputStream inputStream = null;
        try {
            try {
                try {
                    inputStream = this.mStatesFile.openRead();
                    TypedXmlPullParser typedXmlPullParserResolvePullParser = Xml.resolvePullParser(inputStream);
                    XmlUtils.beginDocument(typedXmlPullParserResolvePullParser, TAG_PACKAGE_MONITOR_STATES);
                    int outerDepth = typedXmlPullParserResolvePullParser.getDepth();
                    Map<String, Pair<Integer, Integer>> loadedPackageLevels = new ArrayMap<>();
                    while (XmlUtils.nextElementWithin(typedXmlPullParserResolvePullParser, outerDepth)) {
                        if (TAG_PACKAGE_MONITOR_ITEM.equals(typedXmlPullParserResolvePullParser.getName())) {
                            String packageName = XmlUtils.readStringAttribute(typedXmlPullParserResolvePullParser, "pkg");
                            int level = XmlUtils.readIntAttribute(typedXmlPullParserResolvePullParser, ATTR_PACKAGE_MONITOR_LEVEL, 0);
                            int metaLevel = XmlUtils.readIntAttribute(typedXmlPullParserResolvePullParser, ATTR_PACKAGE_MONITOR_META_LEVEL, 0);
                            if (this.mService.getPackageManagerInternal().getPackageInfo(packageName, 256L, 0, 0) != null) {
                                loadedPackageLevels.put(packageName, new Pair<>(Integer.valueOf(level), Integer.valueOf(metaLevel)));
                            }
                        }
                    }
                    if (loadedPackageLevels.size() > 0) {
                        synchronized (this.mPackageANRMonitorLevels) {
                            this.mPackageANRMonitorLevels.putAll(loadedPackageLevels);
                        }
                    }
                } catch (FileNotFoundException e) {
                    VSlog.w(TAG, "there's no data yet.");
                }
            } catch (IOException | XmlPullParserException e2) {
                VSlog.e(TAG, "failed to parse file", e2);
            }
        } finally {
            IoUtils.closeQuietly(inputStream);
            this.mInit = true;
        }
    }

    private final class InternalService implements ANRManagerInternal {
        private InternalService() {
        }

        @Override // com.android.server.am.anr.ANRManagerInternal
        public File reportBlockedAndDumpIfNeed(String stackTrace, int totalTimeInSec, boolean isFgThread) {
            File anrFile = null;
            if (isFgThread && totalTimeInSec / 5 <= 3 && stackTrace.contains("android.os.Binder.blockUntilThreadAvailable")) {
                VSlog.w(ANRManagerService.TAG, "binder thread busy, request dump system server, blocked at least " + totalTimeInSec + "ms");
                if (!ANRManagerService.this.mSuppressingDumpProcess) {
                    anrFile = ANRManagerService.this.dumpProcessTrace(ActivityManagerService.MY_PID);
                }
            }
            synchronized (ANRManagerService.this.mSystemServerTraces) {
                long key = SystemClock.elapsedRealtime();
                if (ANRManagerService.this.mSystemServerTraces.containsKey(Long.valueOf(key))) {
                    String originTrace = (String) ANRManagerService.this.mSystemServerTraces.get(Long.valueOf(key));
                    ANRManagerService.this.mSystemServerTraces.put(Long.valueOf(key), originTrace + "\n" + stackTrace);
                } else {
                    ANRManagerService.this.mSystemServerTraces.put(Long.valueOf(key), ANRManagerService.this.mAnrFileDateFormat.format(new Date()) + "\n" + stackTrace);
                }
            }
            ANRManagerService.this.mHandler.removeMessages(100);
            ANRManagerService.this.mHandler.sendEmptyMessageDelayed(100, 120000L);
            return anrFile;
        }

        @Override // com.android.server.am.anr.ANRManagerInternal
        public void clearAllMessages(int pid) {
            Message m = ANRManagerService.this.mHandler.obtainMessage(102);
            m.arg1 = pid;
            ANRManagerService.this.mHandler.sendMessage(m);
        }

        @Override // com.android.server.am.anr.ANRManagerInternal
        public void reportAnrConsuming(int pid) {
            ANRManagerService.this.mSuppressingDumpProcess = true;
            VSlog.d(ANRManagerService.TAG, "anr happened in " + pid + ", suppressing all dump request");
        }

        @Override // com.android.server.am.anr.ANRManagerInternal
        public void reportAnrConsumed(int pid) {
            ANRManagerService.this.mSuppressingDumpProcess = false;
        }

        @Override // com.android.server.am.anr.ANRManagerInternal
        public void appendANRMonitorLogs(ProcessRecord processRecord, TransferPipe tp) {
            int level = resolveMonitorLevelForApp(processRecord.info);
            if (level == 0) {
                return;
            }
            ArrayMap<Long, String> stackTraceList = null;
            try {
                synchronized (ANRManagerService.this.mSystemServerTraces) {
                    if (ANRManagerService.this.mSystemServerTraces.size() > 0) {
                        stackTraceList = new ArrayMap<>();
                        stackTraceList.putAll(ANRManagerService.this.mSystemServerTraces);
                    }
                }
                ParcelFileDescriptor writeFd = tp.getWriteFd();
                if (stackTraceList != null) {
                    ParcelFileDescriptor dup = null;
                    try {
                        try {
                            dup = writeFd.dup();
                            FastPrintWriter fastPrintWriter = new FastPrintWriter(new FileOutputStream(dup.getFileDescriptor()));
                            fastPrintWriter.println("---- SystemServer Traces Start ----\n");
                            int size = stackTraceList.size();
                            for (int i = 0; i < size; i++) {
                                fastPrintWriter.append(stackTraceList.get(stackTraceList.keyAt(i))).append((CharSequence) "\n");
                            }
                            fastPrintWriter.println("---- SystemServer Traces End ----\n");
                            fastPrintWriter.flush();
                        } catch (IOException e) {
                            VSlog.e(ANRManagerService.TAG, "failed to append system server log");
                            if (dup != null) {
                            }
                        }
                        if (dup != null) {
                            IoUtils.closeQuietly(dup);
                        }
                    } catch (Throwable th) {
                        if (dup != null) {
                            IoUtils.closeQuietly(dup);
                        }
                        throw th;
                    }
                }
                IApplicationThread thread = processRecord.mThread;
                if (thread != null) {
                    thread.dumpANRMonitor(writeFd);
                }
            } catch (Exception e2) {
                VSlog.e(ANRManagerService.TAG, "failed to append process message for " + processRecord.processName, e2);
            }
        }

        @Override // com.android.server.am.anr.ANRManagerInternal
        public int getBinderTransactionPid(int pid) {
            return ((Integer) Objects.requireNonNullElse((Integer) ANRManagerService.this.mBinderTransactionPids.removeReturnOld(pid), -1)).intValue();
        }

        @Override // com.android.server.am.anr.ANRManagerInternal
        public int resolveMonitorLevelForApp(ApplicationInfo info) {
            if (!ANRManagerService.this.mInit) {
                VSlog.w(ANRManagerService.TAG, "Service not init, level return none.");
                return 0;
            }
            boolean isSystemApp = (info.isSystemApp() || info.isUpdatedSystemApp()) && !info.isInstantApp();
            int adviceLevel = isSystemApp ? 3 : 1;
            int appRequestedLevel = -1;
            synchronized (ANRManagerService.this.mPackageANRMonitorLevels) {
                Pair<Integer, Integer> appRequestedLevels = (Pair) ANRManagerService.this.mPackageANRMonitorLevels.get(info.packageName);
                if (appRequestedLevels != null) {
                    appRequestedLevel = ((Integer) (((Integer) appRequestedLevels.first).intValue() != -1 ? appRequestedLevels.first : appRequestedLevels.second)).intValue();
                }
                if (appRequestedLevel != -1) {
                    adviceLevel = appRequestedLevel;
                }
            }
            if (appRequestedLevel != -1 && !isSystemApp && ANRManagerService.this.mEnableMode != 3) {
                VSlog.w(ANRManagerService.TAG, "Third party app " + info.packageName + " requested enabled anr monitor with " + adviceLevel);
            }
            if (SystemAutoRecoverService.DEBUG && ANRManagerService.this.mDebuggablePackages != null && ANRManagerService.this.mDebuggablePackages.contains(info.packageName)) {
                return 3;
            }
            if (ANRManagerService.this.mEnableMode == 0 || ANRManagerService.this.mAMSConfigManager.isANRMonitorDisabled()) {
                return 0;
            }
            if (ANRManagerService.this.mEnableMode == 2) {
                if (ANRManagerService.this.mAMSConfigManager.getAnrMonitorDisabledPackages().contains(info.packageName)) {
                    return 0;
                }
                if (ANRManagerService.this.mAMSConfigManager.getAnrMonitorPackageList().contains(info.packageName)) {
                    int result = adviceLevel;
                    return result;
                }
                if (appRequestedLevel == -1) {
                    return 0;
                }
                int result2 = adviceLevel;
                return result2;
            }
            if (ANRManagerService.this.mEnableMode == 1) {
                if ((info.isSystemApp() || info.isUpdatedSystemApp()) && !info.isInstantApp()) {
                    int result3 = adviceLevel;
                    return result3;
                }
                if (appRequestedLevel == -1) {
                    return 0;
                }
                int result4 = adviceLevel;
                return result4;
            }
            int result5 = adviceLevel;
            return result5;
        }

        @Override // com.android.server.am.anr.ANRManagerInternal
        public void onPackageAdd(String packageName, int uid, Bundle metaData) {
            if (UserHandle.getUserId(uid) == 0 && metaData != null) {
                int metaLevel = metaData.getInt("vivo_anr_monitor_level", -1);
                if (ANRManagerService.this.isValidLevel(metaLevel)) {
                    ANRManagerService.this.setMonitorLevelInternal(packageName, metaLevel, false);
                }
            }
        }
    }

    private void checkCallerIsSystemOrSameApp(String pkg) {
        int uid = Binder.getCallingUid();
        int appid = UserHandle.getAppId(uid);
        if (appid != 1000 && appid != 1001) {
            if (uid == 0 && ROOT_PKG.equals(pkg)) {
                return;
            }
            int userId = UserHandle.getCallingUserId();
            if (!this.mService.getPackageManagerInternal().isSameApp(pkg, uid, userId)) {
                throw new SecurityException("Package " + pkg + " is not owned by uid " + uid);
            }
        }
    }

    public void requestDumpSelf(String str, boolean z) {
        checkCallerIsSystemOrSameApp(str);
        this.mHandler.sendMessage(this.mHandler.obtainMessage(101, z ? 1 : 0, Binder.getCallingPid()));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestDumpSelfInternal(boolean hasBinderCall, int pid) {
        if (!this.mSuppressingDumpProcess) {
            VSlog.d(TAG, "process " + pid + " requesting dump self" + (hasBinderCall ? ", has binder call." : ""));
            if (dumpProcessTrace(pid) != null && hasBinderCall) {
                int targetPid = BinderTransactionFinder.getTargetPidsStuckInBinder(pid);
                this.mBinderTransactionPids.put(pid, Integer.valueOf(targetPid));
                if (targetPid != -1) {
                    dumpProcessTrace(targetPid);
                }
            }
        }
    }

    public void setMonitorLevel(String packageName, int level) {
        if (!this.mInit) {
            VSlog.w(TAG, "Service not init, please do this later");
            return;
        }
        checkCallerIsSystemOrSameApp(packageName);
        VSlog.d(TAG, "setMonitorLevel package: " + packageName + " level: " + level);
        setMonitorLevelInternal(packageName, level, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setMonitorLevelInternal(String packageName, int level, boolean runtime) {
        boolean changed;
        Pair<Integer, Integer> originLevel;
        synchronized (this.mPackageANRMonitorLevels) {
            Pair<Integer, Integer> originLevel2 = this.mPackageANRMonitorLevels.get(packageName);
            if (originLevel2 != null) {
                changed = true;
                if (runtime) {
                    if (level != ((Integer) originLevel2.first).intValue()) {
                    }
                    changed = false;
                } else if (level == ((Integer) originLevel2.second).intValue()) {
                    changed = false;
                }
                if (changed) {
                    Pair<Integer, Integer> newLevels = runtime ? new Pair<>(Integer.valueOf(level), (Integer) originLevel2.second) : new Pair<>((Integer) originLevel2.first, Integer.valueOf(level));
                    this.mPackageANRMonitorLevels.put(packageName, newLevels);
                }
            } else {
                changed = true;
                if (runtime) {
                    originLevel = new Pair<>(Integer.valueOf(level), -1);
                } else {
                    originLevel = new Pair<>(-1, Integer.valueOf(level));
                }
                this.mPackageANRMonitorLevels.put(packageName, originLevel);
            }
        }
        if (changed) {
            if (this.mHandler.hasCallbacks(this.savePackageMonitorStatesRunnable)) {
                this.mHandler.removeCallbacks(this.savePackageMonitorStatesRunnable);
            }
            this.mHandler.postDelayed(this.savePackageMonitorStatesRunnable, 500L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() throws IOException {
        ArrayMap<String, Pair<Integer, Integer>> tempMap;
        synchronized (this.mPackageANRMonitorLevels) {
            tempMap = new ArrayMap<>(this.mPackageANRMonitorLevels.size());
            tempMap.putAll(this.mPackageANRMonitorLevels);
        }
        try {
            FileOutputStream outputStream = this.mStatesFile.startWrite();
            try {
                TypedXmlSerializer out = Xml.resolveSerializer(outputStream);
                out.startDocument((String) null, true);
                out.startTag((String) null, TAG_PACKAGE_MONITOR_STATES);
                int size = tempMap.size();
                for (int i = 0; i < size; i++) {
                    String pkg = tempMap.keyAt(i);
                    Pair<Integer, Integer> level = tempMap.get(pkg);
                    out.startTag((String) null, TAG_PACKAGE_MONITOR_ITEM);
                    out.attribute((String) null, "pkg", pkg);
                    out.attributeInt((String) null, ATTR_PACKAGE_MONITOR_LEVEL, ((Integer) level.first).intValue());
                    out.attributeInt((String) null, ATTR_PACKAGE_MONITOR_META_LEVEL, ((Integer) level.second).intValue());
                    out.endTag((String) null, TAG_PACKAGE_MONITOR_ITEM);
                }
                out.endTag((String) null, TAG_PACKAGE_MONITOR_STATES);
                out.endDocument();
                this.mStatesFile.finishWrite(outputStream);
            } catch (IOException e) {
                VSlog.e(TAG, "failed to write state file");
                this.mStatesFile.failWrite(outputStream);
            }
        } catch (IOException e2) {
            VSlog.e(TAG, "failed to open write state file");
        }
    }

    private String getAnrTracesDir() {
        File anrDir = new File(ANR_TRACE_DIR);
        if (!anrDir.exists()) {
            if (!anrDir.mkdirs()) {
                return null;
            }
            String anrDirPath = anrDir.getAbsolutePath();
            return anrDirPath;
        }
        String anrDirPath2 = anrDir.getAbsolutePath();
        return anrDirPath2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public File dumpProcessTrace(int pid) {
        Long dumpTime;
        Long dumpTime2 = this.mDumpTime.get(pid);
        if (dumpTime2 == null) {
            VSlog.w(TAG, "Create new dump time for pid: " + pid);
            this.mDumpTime.put(pid, 0L);
            dumpTime = 0L;
        } else {
            dumpTime = dumpTime2;
        }
        long now = System.currentTimeMillis();
        if (now - dumpTime.longValue() < VivoBackupCommonUtil.RETRY_BIND_INTERVAL) {
            VSlog.w(TAG, "Skip frequent dump pid: " + pid);
            return null;
        }
        String tracesDir = getAnrTracesDir();
        if (tracesDir == null || tracesDir.length() == 0) {
            return null;
        }
        if (pid == -1) {
            return null;
        }
        String formattedDate = this.mAnrFileDateFormat.format(new Date());
        String anrFileName = ANR_FILE_PREFIX + pid + "_" + formattedDate + ANR_FILE_SUFFIX;
        File anrFile = new File(tracesDir, anrFileName);
        this.mDumpTime.put(pid, Long.valueOf(now));
        try {
            String tracesPath = anrFile.getAbsolutePath();
            long sTime = SystemClock.elapsedRealtime();
            try {
                if (isJavaProcess(pid)) {
                    Debug.dumpJavaBacktraceToFileTimeout(pid, tracesPath, 3);
                    VSlog.d(TAG, "Done with pid " + pid + " in " + (SystemClock.elapsedRealtime() - sTime) + "ms");
                } else {
                    long sTime2 = SystemClock.elapsedRealtime();
                    Debug.dumpNativeBacktraceToFileTimeout(pid, tracesPath, 2);
                    VSlog.d(TAG, "Done with native pid " + pid + " in " + (SystemClock.elapsedRealtime() - sTime2) + "ms");
                }
                VSlog.d(TAG, "dumpProcessFiles add: " + anrFile);
                dumpProcessFiles.add(anrFile);
                return anrFile;
            } catch (Exception e) {
                ioe = e;
                VSlog.w(TAG, "Exception dump process traces :", ioe);
                try {
                    clearRedundantTraces(pid);
                    return null;
                } catch (Exception ioe) {
                    VSlog.w(TAG, "Exception clear redundant traces :", ioe);
                    return null;
                }
            }
        } catch (Exception e2) {
            ioe = e2;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearCachedTraces(int pid) {
        try {
            String tracesDirPath = getAnrTracesDir();
            if (tracesDirPath != null && tracesDirPath.length() != 0) {
                File tracesFileDir = new File(tracesDirPath);
                if (pid <= 0) {
                    dumpProcessFiles.clear();
                    File[] cachedFiles = tracesFileDir.listFiles();
                    if (cachedFiles != null) {
                        for (File cachedFile : cachedFiles) {
                            if (cachedFile.isFile()) {
                                cachedFile.delete();
                            }
                        }
                    }
                    this.mBinderTransactionPids.clear();
                    this.mHandler.removeMessages(100);
                    synchronized (this.mSystemServerTraces) {
                        this.mSystemServerTraces.clear();
                    }
                    return;
                }
                Iterator<File> iterator = dumpProcessFiles.iterator();
                while (iterator.hasNext()) {
                    File f = iterator.next();
                    if (f != null && f.getName().startsWith(ANR_FILE_PREFIX + pid)) {
                        if (f.exists()) {
                            boolean result = f.delete();
                            VSlog.d(TAG, f.getAbsolutePath() + " delete result: " + result);
                        }
                        iterator.remove();
                    }
                }
                this.mBinderTransactionPids.remove(pid);
            }
        } catch (Exception e) {
            VSlog.w(TAG, "clearCachedTraces Exception: " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void clearAllCachedTraces() {
        clearCachedTraces(-1);
    }

    private void clearRedundantTraces(int pid) {
        ListIterator<File> iterator = dumpProcessFiles.listIterator();
        while (iterator.hasNext()) {
            iterator.next();
        }
        int traceCount = 0;
        while (iterator.hasPrevious()) {
            File trace = iterator.previous();
            if (trace != null && trace.getName().startsWith(ANR_FILE_PREFIX + pid) && (traceCount = traceCount + 1) > 3) {
                if (trace.exists()) {
                    boolean result = trace.delete();
                    VSlog.i(TAG, trace.getAbsolutePath() + " delete result: " + result);
                }
                iterator.remove();
            }
        }
    }

    private boolean isJavaProcess(int pid) {
        if (pid <= 0) {
            return false;
        }
        if (this.mZygotePids == null) {
            String[] arrayOfString = {"zygote64", "zygote"};
            this.mZygotePids = Process.getPidsForCommands(arrayOfString);
        }
        if (this.mZygotePids != null) {
            int j = Process.getParentPid(pid);
            for (int n : this.mZygotePids) {
                if (j == n) {
                    return true;
                }
            }
        }
        VSlog.d(TAG, "pid: " + pid + " is not a Java process");
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isValidLevel(int requestLevel) {
        return requestLevel == 0 || requestLevel == 1 || requestLevel == 3;
    }

    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        if (DumpUtils.checkDumpAndUsageStatsPermission(this.mContext, TAG, pw)) {
            if (SystemAutoRecoverService.DEBUG) {
                for (String arg : args) {
                    VSlog.d(TAG, "dump arg: " + arg);
                }
                if (args.length == 2 && "--debug".equals(args[0])) {
                    String[] pkgArray = args[1].split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    PackageManagerInternal pmi = this.mService.getPackageManagerInternal();
                    if (this.mDebuggablePackages != null) {
                        this.mDebuggablePackages.clear();
                    }
                    for (String pkg : pkgArray) {
                        if (!TextUtils.isEmpty(pkg) && pmi.getApplicationInfo(pkg, 256L, 1000, this.mService.getCurrentUserId()) != null) {
                            if (this.mDebuggablePackages == null) {
                                this.mDebuggablePackages = new ArrayList(pkgArray.length);
                            }
                            VSlog.d(TAG, "package: " + pkg + " enter anr debug mode");
                            this.mDebuggablePackages.add(pkg);
                        }
                    }
                    return;
                }
                return;
            }
            synchronized (dumpProcessFiles) {
                if (dumpProcessFiles.size() > 0) {
                    Iterator<File> iterator = dumpProcessFiles.iterator();
                    pw.println("Dump traces path start:");
                    while (iterator.hasNext()) {
                        File f = iterator.next();
                        pw.println(f.getAbsolutePath());
                    }
                    pw.println("Dump traces path end");
                }
            }
        }
    }

    private final class H extends Handler {
        public H(Looper l) {
            super(l);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            switch (msg.what) {
                case 100:
                    synchronized (ANRManagerService.this.mSystemServerTraces) {
                        ANRManagerService.this.mSystemServerTraces.clear();
                    }
                    return;
                case 101:
                    ANRManagerService.this.requestDumpSelfInternal(msg.arg1 == 1, msg.arg2);
                    return;
                case 102:
                    ANRManagerService.this.clearCachedTraces(msg.arg1);
                    return;
                default:
                    return;
            }
        }
    }
}
