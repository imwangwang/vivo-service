package com.android.server;

import android.os.Debug;
import android.os.Process;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseBooleanArray;
import com.android.internal.os.ProcessCpuTracker;
import com.android.internal.os.anr.AnrLatencyTracker;
import com.android.server.Watchdog;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.StackTracesDumpHelper;
import com.android.server.am.anr.ANRManagerInternal;
import com.android.server.power.stats.StoreUtils;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.aod.Constants;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.daemon.VivoDmServiceProxy;
import com.vivo.services.nps.statistics.CoreThreadBlockedExceptionInfo;
import com.vivo.services.nps.statistics.HeapSizeTooBigExceptionInfo;
import com.vivo.vcodetransbase.EventTransfer;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StringWriter;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import vendor.vivoservices.x.com.google.common.primitives.UnsignedBytes;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoWatchdogImpl implements IVivoWatchdog {
    private static final String TAG = "VivoWatchdogImpl";
    ANRManagerInternal mANRManager;
    ActivityManagerService mActivity;
    int mCount = 0;
    private long mCheckingHeapTime = 0;
    boolean mIsIn5Seconds = true;
    private File mSystemStackTrace = null;
    private volatile long mStackTraceTimestamp = 0;
    private final AtomicBoolean mIsDumping = new AtomicBoolean(false);
    private final Map<String, StringBuilder> mThreadBlockedInfos = new ArrayMap(6);

    public VivoWatchdogImpl(ActivityManagerService mAms) {
        this.mActivity = mAms;
    }

    public boolean isIn5Seconds() {
        return this.mIsIn5Seconds;
    }

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:71:? -> B:30:0x00e7). Please report as a decompilation issue!!! */
    public void checkBlockedAndWarningLocked(ArrayList<Watchdog.HandlerCheckerAndTimeout> mHandlerCheckers) throws Throwable {
        long nowTime = SystemClock.uptimeMillis();
        boolean shouldPrintTrace = false;
        String threadName = "";
        File dumpFile = null;
        for (int i = 0; i < mHandlerCheckers.size(); i++) {
            Watchdog.HandlerCheckerAndTimeout checker = mHandlerCheckers.get(i);
            Thread thread = mHandlerCheckers.get(i).checker().getThread();
            if (checker.checker().getCompletionStateLocked() != 0) {
                StringBuilder sb = new StringBuilder();
                sb.append(thread.getName()).append("(tid=").append(thread.getId()).append(")").append(" blocked for ").append(nowTime - checker.checker().mStartTimeMillis).append("ms\n");
                sb.append("    now stack trace:\n");
                StackTraceElement[] stackTrace = checker.checker().getThread().getStackTrace();
                int i2 = 0;
                for (int length = stackTrace.length; i2 < length; length = length) {
                    StackTraceElement element = stackTrace[i2];
                    sb.append("      at ").append(element).append("\n");
                    i2++;
                }
                String msg = sb.toString();
                String checkerName = checker.checker().getName();
                if (isNpsMonitoringThread(checkerName)) {
                    synchronized (this.mThreadBlockedInfos) {
                        try {
                            StringBuilder blockedInfo = this.mThreadBlockedInfos.get(checkerName);
                            if (blockedInfo == null) {
                                blockedInfo = new StringBuilder();
                                try {
                                    this.mThreadBlockedInfos.put(checkerName, blockedInfo);
                                } catch (Throwable th) {
                                    th = th;
                                    throw th;
                                }
                            }
                            if (blockedInfo.length() > 0) {
                                blockedInfo.append("------------\n");
                            }
                            blockedInfo.append(msg);
                        } catch (Throwable th2) {
                            th = th2;
                            throw th;
                        }
                    }
                }
                if (nowTime - checker.checker().mStartTimeMillis >= VivoBackupCommonUtil.RETRY_BIND_INTERVAL / 2 && !"PackageManager".equals(thread.getName())) {
                    shouldPrintTrace = true;
                    threadName = thread.getName();
                }
                if (nowTime - checker.checker().mStartTimeMillis >= VivoBackupCommonUtil.RETRY_BIND_INTERVAL && !"PackageManager".equals(thread.getName())) {
                    this.mIsIn5Seconds = false;
                }
                VSlog.w(TAG, msg);
                if (this.mANRManager == null) {
                    this.mANRManager = (ANRManagerInternal) LocalServices.getService(ANRManagerInternal.class);
                }
                if (this.mANRManager != null) {
                    dumpFile = this.mANRManager.reportBlockedAndDumpIfNeed(msg, (int) ((nowTime - checker.checker().mStartTimeMillis) / 1000), FgThread.get().getName().equals(thread.getName()));
                }
            }
        }
        if (!"yes".equals(SystemProperties.get("persist.sys.log.ctrl", ""))) {
            return;
        }
        final File dumpCopy = dumpFile;
        if (shouldPrintTrace && this.mCount < 4) {
            final String name = threadName;
            final long time = this.mCount == 0 ? VivoBackupCommonUtil.RETRY_BIND_INTERVAL / 2 : ((this.mCount - 1) * 5000) + VivoBackupCommonUtil.RETRY_BIND_INTERVAL;
            VSlog.d(TAG, "\nF668  ---------------------------> " + time + " ms");
            final int countArg = this.mCount;
            if (!"".equals(name)) {
                Thread eventTracking = new Thread("blockedForEvent") { // from class: com.android.server.VivoWatchdogImpl.1
                    @Override // java.lang.Thread, java.lang.Runnable
                    public void run() throws Throwable {
                        try {
                            HashMap<String, String> map = new HashMap<>(3);
                            VivoWatchdogImpl.this.collectOthersInfo(map);
                            VivoWatchdogImpl.this.collectBlockedForEvent(name, time, dumpCopy, countArg);
                            if (countArg == 0) {
                                try {
                                    VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
                                    if (vivoDmSrvProxy != null) {
                                        VSlog.d(VivoWatchdogImpl.TAG, "F668 collect atrace info 4");
                                        vivoDmSrvProxy.collectSystemInfo("4");
                                    }
                                } catch (Exception e) {
                                    VSlog.e(VivoWatchdogImpl.TAG, "collect watchdog info 4 atrace_5", e);
                                }
                            }
                        } catch (Exception e2) {
                            VSlog.e(VivoWatchdogImpl.TAG, "FATAL collectBlockedForEventTracking ", e2);
                        }
                    }
                };
                eventTracking.start();
            }
            this.mCount++;
        }
    }

    public void completionLocked() {
        this.mCount = 0;
        this.mIsIn5Seconds = true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void collectBlockedForEvent(String blockedThreadName, long blockedForTime, File systemDump, int countArg) throws Throwable {
        ArrayList<Integer> systemPid = new ArrayList<>();
        systemPid.add(Integer.valueOf(Process.myPid()));
        if (this.mIsDumping.getAndSet(true)) {
            VSlog.w(TAG, "Already dumping, ignore this one");
            return;
        }
        File systemStack = systemDump != null ? systemDump : StackTracesDumpHelper.dumpStackTraces(systemPid, (ProcessCpuTracker) null, (SparseBooleanArray) null, (Future) null, (StringWriter) null, (Executor) null, (AnrLatencyTracker) null);
        this.mIsDumping.set(false);
        if (systemStack == null || systemStack.length() < 102400) {
            VSlog.w(TAG, "F668|10002, collectBlockedForEventTracking systemStack is null or unuseful");
            return;
        }
        VSlog.d(TAG, "F668|10002 blockedForTime=" + blockedForTime + "ms");
        synchronized (this.mThreadBlockedInfos) {
            try {
                this.mStackTraceTimestamp = SystemClock.uptimeMillis();
                this.mSystemStackTrace = systemStack;
            } catch (Throwable th) {
                th = th;
                while (true) {
                    try {
                        throw th;
                    } catch (Throwable th2) {
                        th = th2;
                    }
                }
            }
        }
        HashMap<String, String> eventTrackingMap = new HashMap<>(3);
        collectTraceInformation(systemStack, blockedThreadName, eventTrackingMap, false, countArg);
        HashMap<String, String> params = new HashMap<>(3);
        if ("deadlock".equals(eventTrackingMap.get("e_type"))) {
            params.put("thread", "");
            params.put("blocked", "");
            params.put("method", "deadlock");
            params.put("msg", "");
            params.put("sha1", "");
            params.put("state", "");
            params.put("originThread", "");
        } else {
            params.put("thread", eventTrackingMap.get("thread"));
            params.put("blocked", String.valueOf(this.mCount));
            params.put("method", eventTrackingMap.get("stack"));
            params.put("msg", "");
            params.put("sha1", eventTrackingMap.get("sha1"));
            params.put("state", eventTrackingMap.get("state"));
            params.put("originThread", blockedThreadName);
        }
        if (params.get("method") != null && params.get("method").contains("com.android.server.pm.Installer.dexopt")) {
            VSlog.w(TAG, "F668|10002, find " + params.get("thread") + " blocked over 10s, com.android.server.pm.Installer.dexopt");
        } else if (blockedForTime >= 10000) {
            EventTransfer.getInstance().singleEvent("F668", "F668|10002", System.currentTimeMillis(), 0L, params);
            VSlog.d(TAG, "F668|10002, singleEvent blocked for...");
        }
    }

    public void singleEventSystemHeap() {
        long start = SystemClock.uptimeMillis();
        if (this.mCheckingHeapTime != 0 && start - this.mCheckingHeapTime <= StoreUtils.MILLIS_PER_HOUR) {
            if (start - this.mCheckingHeapTime < 0) {
                this.mCheckingHeapTime = 0L;
            }
        } else {
            try {
                this.mCheckingHeapTime = start;
                Thread heapInfoThread = new Thread("collectHeapInfo") { // from class: com.android.server.VivoWatchdogImpl.2
                    @Override // java.lang.Thread, java.lang.Runnable
                    public void run() {
                        Debug.MemoryInfo info = new Debug.MemoryInfo();
                        Debug.getMemoryInfo(Process.myPid(), info);
                        int heapsize = info.getSummaryJavaHeap();
                        if (heapsize > 320000) {
                            HashMap<String, String> params = new HashMap<>(3);
                            params.put("uuid", UUID.randomUUID().toString());
                            params.put("heap", String.valueOf(heapsize));
                            EventTransfer.getInstance().singleEvent("F668", "F668|10003", System.currentTimeMillis(), 0L, params);
                            VSlog.d(VivoWatchdogImpl.TAG, "F668|10003, singleEvent heapsize:" + String.valueOf(heapsize));
                            VivoWatchdogImpl.this.notifyNpsHeapSizeTooBig(heapsize);
                        }
                    }
                };
                heapInfoThread.start();
            } catch (Exception exception) {
                VSlog.e(TAG, "F668|10003 singleEventSystemHeap e = ", exception);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void collectOthersInfo(HashMap<String, String> eventTrackingMap) {
        String df;
        String ktop;
        VSlog.d(TAG, "F668 collectOthersInfo");
        String memoryInfo = getNodeInfo("QFeNNnccgNOLkdJdO4qfzebnfxqSPbfl3hoV/e6VvhKA+AJV36LfhhLAYM4U7D40rcT83wdztQOgZdBqELjj2L3XAUek+k9D9e8mY8Plbk6KdQ1HQhATarebPmA2QIN0rURN6gikxxabqvgRvOMtFUXBYQ2yBR6maohqcuhgGWLQGKACQ62zDfPny7jG7rXZci4rk+otjQ6k+t6zmEWQI8qzU03tqjFkD+k6RSJZ9UG3zYksJ6zYr/g+l2wEXpIrqGx/bcX6wHg7zxIz7eozvlcHUOdNWa8RBw1OFkm1Jpk8O7aMGko5YtzDyooFvRTdk7Il3Y3Mz29BmLk/dQFlFg==", "memory");
        String cpuInfo = getNodeInfo("hZm8MFLhGFxj+TBO08WdUXafzFvRV5PQf3JtrP6T+GKmStR89Pr5RrfeZW8m0z3VeIRGfdEJrc96ePFdO0npVj4hONmnYI8qjbeSMxSE9bGGvDfM1f842y1wNymyxdxrW/hZRbYmG7QeQbHIhT1WMDgvJlQ1l28K8mh/f3OHOWNSAncoVRJY2eAzsZiCBs0DfYAxEFJsU+4K6bS9xXjjduhxJzr3hiJgPIU86ScjfLh2G7eYRzwCSj5PUNvMF8zBMsEwjZZQ8FNBo+/PSOC2sgfLFMksUw1Y/dsOlfgnZEboctC+7aaLKdADrqR6ePJted86YcPwjjq9JeXk7vpCqw==", "cpu");
        String ioInfo = getNodeInfo("HTKtIuY3BtJBf4geY3vKMF+U2BRxDhYBRKn5VIdiWjIZeR93ydY9v6Kt3VI/eMXNxS0uNs/TfGRUeVtRm6Jes/kQHWHyiSl5+TRkUgC8O3HP6GWAqen4VOWMFtN1hpYz53sZc7Ad4Dfn5aM+bOsfEs+yv6Yyg6f7KYCLJWyaiAoqnNJQEs8tIqPYAjylTC8R06WZJoAOH12PoEoO5UQThrRarK/MZhPpF5JwKoQV9gfyma0TrjrRIH3GAhqIbC6NPg8YgO24ZZgvn5gTqtnWxmnh/IMVTNlUaDizk9ppY2x8YXi1dKG1tDzXISUOmFVIkiinvVMw5Jld0ieyAwVTLQ==", "io");
        String cpuOffline = getNodeInfo("KuJAAwnNy4WnYSZrzNBt/KLjoo7b1G6HePet+DwCh8/jhzfSKleFhQWLEgvhTOxbpSsZ7juKEV9urXMoHKUHpcBdzKAe8sOrFqhXVCpBRstN3acyHOVl2/8f4a3/NWenbYpXa6g39KkHu1uo0sOh+Q3hnHQvERFo222zehwh1+USiYeDCML9aQCXZNoej9SiN63jRP7AAuJ3OYlcEQGnhHqOg6hVptfMmysDvluK1UXF9zpsPCgpHNpCLy83DkIPLAD43XbTaBPbv61teg0cfUscsZV+Abq8pe0AWvGGjxYfgR/zETRAdD6OvHTkGp7ICsN5J7FFBRZYgbY094RMXw==", "offlineCPU");
        String ktop2 = getNodeInfo("Yd+qE9uD4vwSVzY0FO+eoIz4pXcAElcCPfgkqQ9Gd4mfdjXIpmo7ukTdhCp+7AvzXhyN3sIAkjNepEei9pE0SvlgEBGhw1q5h5aIo8Emg9DKEveNBPx9olGvZcYeC+ywWr6hywMgJ86L6fVXHtZiH6SvwJ6gTsApShNAT3FNzHpePww3gUm3yhlQxWqHdjhsIVUqtY3wbdH+Z2mopA8kYOM/VF+UtdYZypxk8a2lGJ9lXLDK9ybFmU8ktyp+2qMgieFRt/NqBzkjVOGVDECiB444e49UIWZK76f+rrUZSk2Bl6NdQbaRKcyzHb6bEeB+LK9aVnuIV2Ev2XdtlXuk7A==", "ktop");
        String proc_Meminfo = getNodeInfo("cbnJt3qvkWJ6M0TRRi5dnz2+oRYmiNgYhANwOFHolLNosdT7lf/QMJVxbCfjDw1rFjwaMi7AEPu959gouyB+WHwR7m5TGrUvb1ZTBhloXs97mlzLAwtdGFlbv5NRqHVkkDINBruuBZ2b+7PJN/USVGHP4Aldkm9aV/fPJu8Sp3gc/+NauyySkh2f0WKxqn96dIponLW/1EcuqweU5h1/+410U6FcmycfkhLYXXAytE1zjvchGdrsIfWRYMXNhqetduvdLZwi3JySNC/JvrL22IndHHm6WBTjBBnACYzUKIvm3RxcaZNIW3iqsdjR0Hm+EKKvc9J88Nlkx/1v0W+HSw==", "meminfo");
        String df2 = getNodeInfo("EHckibEOUJlRU/u0IOHTx/iAZjBmUZjhoKfV3oNE63v2vKkSztqQgC5lYH1mfkduzoQmMorLmmaacoRVHyHRv2HfbkChClAOkVumhfOxqy54/qNCrJFFScyYrWKs0WRx0wR9YJjCm9/prVmaUrn7/ewS0TA/tZHU4JkkC/xwaeteidNOKvsIYApyOZpZTBj8GtoOSQLLPZlZbUhca6LHLu29rQB7QyMupIGND+7xZshjKyNQCXa/fjQhCt8Hfgz8Ml0y4GV9gd3n/7PUthBzEQGTUEdfLhycobqAsGS/alaBPWDLrbGQFCbbycyFlrop60WWLxVkxebRS/QyHJWYLg==", "df");
        StringBuilder sbMemory = new StringBuilder();
        String[] procMeminfo = proc_Meminfo.split("\n");
        int i = 0;
        while (true) {
            String proc_Meminfo2 = proc_Meminfo;
            df = df2;
            ktop = ktop2;
            if (i >= procMeminfo.length) {
                break;
            }
            VSlog.d(TAG, "F668 " + procMeminfo[i]);
            if (procMeminfo[i].contains("MemTotal:") || procMeminfo[i].contains("MemFree:") || procMeminfo[i].contains("MemAvailable:") || procMeminfo[i].contains("Buffers:") || procMeminfo[i].contains("Cached:") || procMeminfo[i].contains("NR_ION:") || procMeminfo[i].contains("NR_GPU:") || procMeminfo[i].contains("zram_size:") || procMeminfo[i].contains("Shmem:") || procMeminfo[i].contains("SwapTotal:") || procMeminfo[i].contains("SwapFree:")) {
                sbMemory.append(procMeminfo[i]).append(" ");
            }
            i++;
            proc_Meminfo = proc_Meminfo2;
            df2 = df;
            ktop2 = ktop;
        }
        eventTrackingMap.put("memory", sbMemory.append(memoryInfo).toString().replace("\r\n", " ").replace("\n", " "));
        eventTrackingMap.put("cpu", cpuInfo.replace("\r\n", " ").replace("\n", " ") + VivoWmsFoldUiUtil.COMMA_SEPARATOR + cpuOffline.replace("\r\n", " ").replace("\n", " "));
        eventTrackingMap.put("io", ioInfo.replace("\r\n", " ").replace("\n", " "));
        VSlog.d(TAG, "F668 ----cpu----");
        VSlog.d(TAG, "F668 " + cpuInfo);
        VSlog.d(TAG, "F668 ----mem----");
        String[] memoryInfoArray = memoryInfo.split("\n");
        for (String str : memoryInfoArray) {
            VSlog.d(TAG, "F668 " + str);
        }
        VSlog.d(TAG, "F668 ---- io----");
        String[] ioInfoArray = ioInfo.split("\n");
        for (String str2 : ioInfoArray) {
            VSlog.d(TAG, "F668 " + str2);
        }
        VSlog.d(TAG, "F668 cpuOffline:" + cpuOffline);
        StringBuilder sb = new StringBuilder();
        String[] ktopArray = ktop.split("\n");
        int i2 = 0;
        while (true) {
            String memoryInfo2 = memoryInfo;
            String[] ioInfoArray2 = ioInfoArray;
            if (i2 >= ktopArray.length) {
                break;
            }
            String cpuInfo2 = cpuInfo;
            VSlog.d(TAG, "F668 " + ktopArray[i2]);
            if (i2 < 6) {
                sb.append(ktopArray[i2]).append(" | ");
            }
            i2++;
            memoryInfo = memoryInfo2;
            ioInfoArray = ioInfoArray2;
            cpuInfo = cpuInfo2;
        }
        eventTrackingMap.put(Constants.BitmapInfo.TOP, sb.toString().replace("\r\n", " | ").replace("\n", " | "));
        String[] dfArray = df.split("\n");
        String df_data = "";
        int i3 = 0;
        while (true) {
            if (i3 >= dfArray.length) {
                break;
            }
            if (!dfArray[i3].contains("/data")) {
                i3++;
            } else {
                df_data = dfArray[i3];
                VSlog.d(TAG, "F668 df_data:" + df_data);
                break;
            }
        }
        eventTrackingMap.put("msg", df_data);
    }

    private String getNodeInfo(String nodeInfo, String tag) {
        String re = "";
        try {
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy == null) {
                return "";
            }
            re = vivoDmSrvProxy.runShellWithResult(nodeInfo);
            VSlog.d(TAG, tag + " result: \n" + re);
            return re;
        } catch (Exception e) {
            VSlog.e(TAG, "get vivo_daemon.service failed");
            return re;
        }
    }

    private String getBlockedThreadName(String subject) {
        String blockedThreadName = "";
        Pattern pattern = Pattern.compile("^Blocked in.*\\((.*)\\).*");
        Matcher matcher = pattern.matcher(subject);
        if (matcher.find()) {
            blockedThreadName = matcher.group(1);
            if ("".equals(blockedThreadName)) {
                VSlog.w(TAG, "F668|10004 blockedThreadName is null");
            }
        } else {
            VSlog.w(TAG, "F668|10004 watchdog subject dismatch...");
        }
        return blockedThreadName;
    }

    public void collectWatchdogEventTracking(File file, String subject) throws NoSuchAlgorithmException, NumberFormatException {
        if (file == null) {
            VSlog.w(TAG, "F668|10004, collectWatchdogEventTracking file=null");
            return;
        }
        HashMap<String, String> eventTrackingMap = new HashMap<>(3);
        collectOthersInfo(eventTrackingMap);
        VSlog.d(TAG, "F668|10004 collectWatchdogEventTracking file=" + file.getAbsolutePath());
        VSlog.d(TAG, "F668|10004 collectWatchdogEventTracking subject=" + subject);
        String blockedThreadName = getBlockedThreadName(subject);
        VSlog.d(TAG, "F668|10004 collectWatchdogEventTracking blockedThreadName=" + blockedThreadName);
        if ("".equals(blockedThreadName)) {
            VSlog.w(TAG, "F668|10004 blockedThreadName is null");
        } else {
            collectTraceInformation(file, blockedThreadName, eventTrackingMap, true, 12);
            singleEventSWT(eventTrackingMap);
        }
    }

    private void collectTraceInformation(File file, String blockedThreadName, HashMap<String, String> eventTrackingMap, boolean willReboot, int countArg) throws NoSuchAlgorithmException {
        if (file == null) {
            VSlog.w(TAG, "F668 collectTraceInformation file=null");
            return;
        }
        long begin = System.currentTimeMillis();
        ParseSwtTrace parse = new ParseSwtTrace();
        VSlog.d(TAG, "F668 parse loadfile=" + file.getAbsolutePath());
        boolean success = parse.load(file);
        if (!success) {
            VSlog.w(TAG, "F668 loading file" + file.getAbsolutePath() + " failed");
            return;
        }
        String blockedTid = parse.getBlockedId(blockedThreadName);
        if ("watchdog.monitor".equals(blockedThreadName)) {
            if (parse.isBinderOver) {
                blockedTid = parse.getBlockedBinderId();
            } else if (parse.isInputBlock) {
                blockedTid = parse.getBlockedInputId();
            }
            VSlog.d(TAG, "F668 blockedTid set to " + blockedTid + " parse.isBinderOver=" + parse.isBinderOver + " ,parse.isInputBlock=" + parse.isInputBlock);
        }
        if ("".equals(blockedTid)) {
            VSlog.w(TAG, "F668 blockedTid is null");
            return;
        }
        VSlog.d(TAG, "F668 collectWatchdogEventTracking blockedTid=" + blockedTid);
        String result = parse.findStack(blockedTid);
        if ("".equals(result)) {
            VSlog.w(TAG, "F668 Not find blocking stack");
            return;
        }
        if ("DeadLock".equals(result)) {
            VSlog.d(TAG, "F668 ####### DeadLock #######");
            for (String temptid : parse.mTempTidList) {
                VSlog.d(TAG, "F668 deadlock ======>" + temptid + " ," + parse.mThreadMap.get(temptid).name);
            }
            eventTrackingMap.put("e_type", "deadlock");
        } else {
            ParseSwtTrace.ThreadInfo info = parse.mThreadMap.get(result);
            if (info != null) {
                VSlog.d(TAG, "F668 " + info.name + " tid=" + info.tid + " " + info.state);
                String debugInfo = info.printStack();
                debugSystem(willReboot, debugInfo, countArg);
                eventTrackingMap.put("stack", info.stackInfo.trim());
                String md5 = info.md5(info.getStackWithoutLines());
                eventTrackingMap.put("sha1", md5);
                eventTrackingMap.put("thread", info.name);
                eventTrackingMap.put("blocked", info.state);
                eventTrackingMap.put("state", info.state);
                StringBuilder importlines = new StringBuilder();
                Iterator<String> it = parse.mImportantLines.iterator();
                while (it.hasNext()) {
                    Iterator<String> it2 = it;
                    String str = it.next();
                    importlines.append(str).append(" ");
                    success = success;
                    it = it2;
                }
                importlines.append(eventTrackingMap.get("msg"));
                String replacedMessage = importlines.toString().replace("\r\n", " ").replace("\n", " ");
                eventTrackingMap.put("msg", replacedMessage);
                VSlog.d(TAG, "F668 msg:" + replacedMessage);
                VSlog.d(TAG, "F668 id:" + md5);
                parse.mTempTidList.clear();
            }
        }
        long end = System.currentTimeMillis();
        VSlog.d(TAG, "F668 cost:" + (end - begin) + " ms");
    }

    private static void doSysRq(char c) {
        try {
            FileWriter sysrq_trigger = new FileWriter("/proc/sysrq-trigger");
            sysrq_trigger.write(c);
            sysrq_trigger.close();
        } catch (IOException e) {
            VSlog.w(TAG, "Failed to write to /proc/sysrq-trigger", e);
        }
    }

    private static void runCmdByVivoDaemon(String cmd) {
        try {
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            if (vivoDmSrvProxy != null) {
                int re = vivoDmSrvProxy.runShell(cmd);
                VSlog.e(TAG, "runCmdByVivoDaemon re=" + re);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "get vivo_daemon.service failed");
        }
    }

    private static void dumpHprofDebug() throws IOException {
        File hropFile = new File("/data/bbklog/hprof/system_debug.hprof");
        VSlog.w(TAG, hropFile.exists() + "dumpHprof begin:" + Process.myPid());
        try {
            if (!hropFile.exists()) {
                hropFile.createNewFile();
            }
        } catch (IOException e) {
            VSlog.w(TAG, "system server heap dumpHprof failed ");
        }
        try {
            Debug.dumpHprofData("/data/bbklog/hprof/system_debug.hprof");
            VSlog.d(TAG, "dumpHprof result:/data/bbklog/hprof/system_debug.hprof,size:" + hropFile.length());
        } catch (Exception e2) {
            VSlog.e(TAG, "dumpHprof failed", e2);
        }
        VSlog.w(TAG, "dumpHprof end");
    }

    private static void debugSystem(boolean willReboot, String debugInfo, int countArg) {
        VSlog.d(TAG, "F668 debugSystem willReboot=" + willReboot + " ,debugInfo=" + debugInfo + " ,countArg=" + countArg);
        if ("properties".equals(debugInfo) && willReboot) {
            VSlog.d(TAG, "F668 run cmd: debuggerd -b 1 > /data/bbklog/systemserver/init.txt");
            runCmdByVivoDaemon("ctnCnMO5+K+U7aTYz/TAMaR2AiykHFmErKMo8Li9kO42Q0a9BvxNx8608cDB1pnsWbDaJoDmgYeiaf2WDHG7cSrcmL0Pd3r/+0S2WarEllCXnBxwxkAnueUWWG1TH8YjTmTU77cFqIEMvkrOYs6zBNh5KtgPZFU72mK4Q70RKezqhnp/K8ANjjoZYTG3QEn1EZv0dEf5geAmZttJyVU7ZiCDZC6Mx3w7YKdyuzRjgr6W0xm/bA028euxi3spgKQOnbdf2LcV7US+hMCUFoZfikFCZv/gju3FwArtAAtyc7MbbKj+n1n6ntMakVLzvoZ+RJK2TZE4sDJv2vRP7gB47Q==");
            return;
        }
        if ("lmkd".equals(debugInfo) && willReboot) {
            VSlog.d(TAG, "F668 run cmd: debuggerd -b `pidof lmkd` > /data/bbklog/systemserver/lmkd.txt");
            runCmdByVivoDaemon("Zg9HNhtMxvWGpRvl6jUm7Q7VbH56ZAPEXN4E9qf3xaBgMdSGKobVIZM54QAj/ufV3MmliXnkfm6r4CtMmQXfqeRU5upg1oFRZI44lq/NjVHmC/uRtlLXJ55gAh5UlXMEkj92grsWRrsKTl7zwW+oWL6sVhol3gogIakXq2ISEeIV1+Z2f2MctNZEv9fUEZ2Z3P9r7xthwA3YfgCWrtTrZLzneHYMxll41SsE1j0s07hHLCr6XQlIjGVa5hvi+P8c3hAlHhvdaVVBzS2gLNT8wF+zReyZWeP5elBJIHbWJ9ZhFZQ8ZDLCBkp6VpplZw4/Jxbx7KsEDv1JvdObh4ucPg==");
            return;
        }
        if ("socket".equals(debugInfo) && willReboot) {
            VSlog.d(TAG, "F668 run cmd: ps -AT > /data/bbklog/systemserver/ps_socket.txt");
            runCmdByVivoDaemon("ievAINr7x4Z/CLleWBAjUJ5m/H1PpHHkGqfCAFHFxxsH8GicQl5fLN8ZkG2FnQfSyNIYWfVZs+LCVL1viQeAkoRvH4UDvsLQbqSa0mEf06ZXo8Y0kU9wcAr1sNiejdthPCZzwKdSn+OXuu/h2R/R73TvZqWKMjUpj3pOTUfmZTJw4LKokC5NIseSa+zKg/GSakFTP0iAgVagMP9izSHTN54dGu3+aJ5BNtXgVyVTqSZpDrrDAiQGIhbsjDnmjZWGtVo+uOPq7C6quwJ3FS/NRyiYNDJ7LB+BjKSe5ibCqvd2jhMvHuRo39JArlsgBDPvQOoRvDct+fzo0D4P8B2YpQ==");
            VSlog.d(TAG, "F668 run cmd: debuggerd -b `pidof zygote64` > /data/bbklog/systemserver/zygote64.txt");
            runCmdByVivoDaemon("NJ7Eq1AGOQEpmDbtf9fb7eXC94Jxn9GBo7lCvGKMvWwrbPMwUHcehpNOqxHnY7lAB0gfq7ZZhb7wqvUSsCfoeFgqADT0jQ7W95FCxyAacS23Pfq3BSG8WW0Jf2ULtfrv50/B6Im6CUr/y1aIU1q/NJDou0kfNFr/3vf6FivRCV7cxhYF26oY3Yfttyo63PycL50LUZ0imWkhJJoyUbu2FtqWWRMkCwOF5mNr9qnucaOWjP523cF9uF4/crjzLiZNnRQ50CgRdj/+4ZBr8+g2WGknEr48I2puVr7oiAsnBmcgdv7z6AU3gIDaaCyqa0DQSglJZcP6pGVdGWFrwlSBRA==");
            VSlog.d(TAG, "F668 run cmd: debuggerd -b `pidof zygote` > /data/bbklog/systemserver/zygote.txt");
            runCmdByVivoDaemon("NG0JIUEm6Q/BPWGBHJAkgDa42222ant2f2F3BNgoids8is57tzVh1EYKQZzGxjhlz8foCvKnvUwayDrTIg/7brwCKREczyIUziSJD3pKfOomXj1s9GbHTEGfzAYLgbn2taxcKO+YA57hPRU0cDZ8R6DrAaxf1nV++mFBvnCxZPT1Jy4Q8/l6uSfHG1xh2rm18RR/eqaiTVoCyXpjVRXbQNo3WbvmIDusPlfcsjqbR+19QuXwxh4lsi5z9FOT3l3y6+aGaa/+vAGHaVj6mFxnIJVjbK2pjErRdkiYI4wZPOXYTSCXt+sMsCSBfCa50q45f3XuQ3+130twWit3P86ZCA==");
            VSlog.d(TAG, "F668 run cmd: debuggerd -b `pidof lmkd` > /data/bbklog/systemserver/lmkd.txt");
            runCmdByVivoDaemon("Zg9HNhtMxvWGpRvl6jUm7Q7VbH56ZAPEXN4E9qf3xaBgMdSGKobVIZM54QAj/ufV3MmliXnkfm6r4CtMmQXfqeRU5upg1oFRZI44lq/NjVHmC/uRtlLXJ55gAh5UlXMEkj92grsWRrsKTl7zwW+oWL6sVhol3gogIakXq2ISEeIV1+Z2f2MctNZEv9fUEZ2Z3P9r7xthwA3YfgCWrtTrZLzneHYMxll41SsE1j0s07hHLCr6XQlIjGVa5hvi+P8c3hAlHhvdaVVBzS2gLNT8wF+zReyZWeP5elBJIHbWJ9ZhFZQ8ZDLCBkp6VpplZw4/Jxbx7KsEDv1JvdObh4ucPg==");
            VSlog.d(TAG, "F668 run cmd: debuggerd -b `pidof webview_zygote` > /data/bbklog/systemserver/webview_zygote.txt");
            runCmdByVivoDaemon("VtsXGXMXABAFRVAMGELBTpzomd4KrreJgmLF1fCiNjsnql0SDknPx6TXs/vu6ccVNKgu/WLlMmrZ+DHON7r2vwf4m+LQcOCnmyjiRtSY1xyd6xbE/wLuFNN6SacuYsQHeklV8WBqwz9iUrAa6Bkuei9v3YUcK8dYiE+Ll/dTEEkNEW7LkthQEvrALuU1wAc9MwZAMJnx4xUauptSAX7vcbwSq+nWDAuGnDuOiEiXkDi7d4qEykOcwymLCh4rSIuOmM3J/oPleEUFWEmkfzQgtS27gAN5bP48kud8hFSGohiqBV/3zc2c8K1THgkW+wRsaY0OTy1OmXZAL4Dk9uP7ew==");
            doSysRq('w');
            doSysRq('l');
            VSlog.d(TAG, "System Server SWT sleep 10 s");
            VSlog.d(TAG, "System Server SWT trigger Kernel Panic");
        }
    }

    private void singleEventSWT(HashMap<String, String> params) throws NumberFormatException {
        long last;
        try {
            long last2 = Long.parseLong(SystemProperties.get("persist.vivo.systemSwtTime", "0,0").split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)[0]);
            if (System.currentTimeMillis() >= last2) {
                last = last2;
            } else {
                SystemProperties.set("persist.vivo.systemSwtTime", "0,0");
                last = 0;
            }
            if (System.currentTimeMillis() - last > StoreUtils.MILLIS_PER_HOUR) {
                params.put("uuid", UUID.randomUUID().toString());
                params.put("Abnormal", "SWT");
                params.put("signal", "");
                EventTransfer.getInstance().singleEvent("F668", "F668|10004", System.currentTimeMillis(), 0L, params);
                VSlog.d(TAG, "F668|10004 swt singleEventSWT...");
                SystemProperties.set("persist.vivo.systemSwtTime", String.valueOf(System.currentTimeMillis()) + ",1");
                return;
            }
            long count = Long.parseLong(SystemProperties.get("persist.vivo.systemSwtTime", "0,0").split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)[1]);
            SystemProperties.set("persist.vivo.systemSwtTime", last + VivoWmsFoldUiUtil.COMMA_SEPARATOR + (count + 1));
        } catch (NumberFormatException e) {
            VSlog.e(TAG, "F668|10004 swt persist.vivo.systemSwtTime= " + SystemProperties.get("persist.vivo.systemSwtTime", "0,0"));
            SystemProperties.set("persist.vivo.systemSwtTime", "0,0");
        } catch (Exception exception) {
            VSlog.e(TAG, "F668|10004 swt singleEventSWT e = ", exception);
        }
    }

    class ParseSwtTrace {
        HashMap<String, ThreadInfo> mThreadMap = new LinkedHashMap();
        HashMap<String, ThreadInfo> mLockedMap = new LinkedHashMap();
        List<String> mTempTidList = new ArrayList();
        boolean isBinderOver = false;
        boolean isInputBlock = false;
        List<String> mImportantLines = new ArrayList();

        ParseSwtTrace() {
        }

        class ThreadInfo {
            int lineNum;
            String name;
            String stackInfo;
            String state;
            String tid;
            ArrayList<String> lockedList = new ArrayList<>();
            ArrayList<String> waitingToList = new ArrayList<>();
            ArrayList<String> waitingOnList = new ArrayList<>();
            ArrayList<String> sleepingOnList = new ArrayList<>();
            boolean isMonitorThread = false;

            ThreadInfo() {
            }

            /* JADX INFO: Access modifiers changed from: private */
            public String getStackWithoutLines() {
                StringBuilder sb = new StringBuilder();
                String[] strs = this.stackInfo.split("at ");
                for (int i = 0; i < strs.length; i++) {
                    int index = strs[i].trim().indexOf(40);
                    if (index != -1) {
                        sb.append(strs[i].trim().substring(0, index)).append(' ');
                    }
                }
                return sb.toString().trim();
            }

            String printStack() {
                String[] strs = this.stackInfo.split("at ");
                String debugInfo = "ok";
                for (int i = 0; i < strs.length; i++) {
                    VSlog.d(VivoWatchdogImpl.TAG, "F668 " + strs[i].trim());
                    if (strs[i].trim() != null && strs[i].trim().contains("android.os.SystemProperties.native_set")) {
                        debugInfo = "properties";
                    } else if (strs[i].trim() != null && strs[i].trim().contains("android.net.LocalSocketImpl.readba_native")) {
                        debugInfo = "socket";
                    } else if (strs[i].trim() != null && strs[i].trim().contains("com.android.server.am.LmkdConnection.connect")) {
                        debugInfo = "lmkd";
                    }
                }
                return debugInfo;
            }

            String md5(String s) throws NoSuchAlgorithmException {
                try {
                    MessageDigest digest = MessageDigest.getInstance("MD5");
                    digest.update(s.getBytes());
                    byte[] messageDigest = digest.digest();
                    StringBuilder hexString = new StringBuilder();
                    for (byte aMessageDigest : messageDigest) {
                        String h = Integer.toHexString(aMessageDigest & UnsignedBytes.MAX_VALUE);
                        if (h.length() < 2) {
                            h = "0" + h;
                        }
                        hexString.append(h);
                    }
                    VSlog.d(VivoWatchdogImpl.TAG, "F668 stack:" + s);
                    return hexString.toString();
                } catch (NoSuchAlgorithmException e) {
                    VSlog.d(VivoWatchdogImpl.TAG, "F668 " + s);
                    return "";
                }
            }
        }

        boolean load(File file) {
            if (!file.exists()) {
                VSlog.w(VivoWatchdogImpl.TAG, "F668|10004 " + file + " not exists...");
                return false;
            }
            try {
                openFile(file);
                return true;
            } catch (Exception e) {
                VSlog.w(VivoWatchdogImpl.TAG, "F668|10004 " + file + " open failed...");
                return false;
            }
        }

        List<String> getIdByThreadName(String name) {
            ArrayList<String> list = new ArrayList<>();
            for (Map.Entry<String, ThreadInfo> entry : this.mThreadMap.entrySet()) {
                if (entry.getValue().name.equals(name)) {
                    list.add(entry.getKey());
                }
            }
            return list;
        }

        String getBlockedId(String name) {
            List<String> ids = getIdByThreadName(name);
            if (ids.size() > 1) {
                for (String id : ids) {
                    if (this.mThreadMap.get(id).waitingToList.size() > 0) {
                        return id;
                    }
                }
                return ids.get(0);
            }
            if (ids.size() == 1) {
                return ids.get(0);
            }
            VSlog.w(VivoWatchdogImpl.TAG, "F668|10004 getBlockedId null by name " + name);
            return "";
        }

        String getBlockedBinderId() {
            for (Map.Entry<String, ThreadInfo> entry : this.mThreadMap.entrySet()) {
                if (entry.getValue().name.startsWith("Binder:") && (entry.getValue().state.equals("Blocked") || entry.getValue().state.equals("Waiting") || entry.getValue().state.equals("Native"))) {
                    return entry.getValue().tid;
                }
            }
            return "";
        }

        String getBlockedInputId() {
            for (Map.Entry<String, ThreadInfo> entry : this.mThreadMap.entrySet()) {
                if (entry.getValue().name.startsWith("InputReader") || entry.getValue().name.startsWith("InputDispatcher")) {
                    if (entry.getValue().waitingToList.size() > 0) {
                        return entry.getKey();
                    }
                }
            }
            return "";
        }

        String findStack(String tid) {
            if (this.mTempTidList.contains(tid)) {
                this.mTempTidList = this.mTempTidList.subList(this.mTempTidList.indexOf(tid), this.mTempTidList.size());
                return "DeadLock";
            }
            this.mTempTidList.add(tid);
            ThreadInfo threadInfo = this.mThreadMap.get(tid);
            if (threadInfo.waitingToList.size() == 0) {
                return threadInfo.tid;
            }
            int size = threadInfo.waitingToList.size();
            String watingTolock = threadInfo.waitingToList.get(size - 1);
            ThreadInfo thread = this.mLockedMap.get(watingTolock);
            if (thread == null) {
                VSlog.d(VivoWatchdogImpl.TAG, "F668|10004 warning not find lock" + watingTolock);
                return tid;
            }
            return findStack(thread.tid);
        }

        void openFile(File file) throws IOException {
            StringBuilder sb;
            BufferedReader br = null;
            try {
                try {
                    br = new BufferedReader(new FileReader(file));
                    Pattern pattern1 = Pattern.compile("^\"(.*)\".*tid=(\\d+) (.*)");
                    Pattern pattern2 = Pattern.compile("^-.*<(.*)> \\(a (.*)\\).*");
                    ThreadInfo threadInfo = null;
                    StringBuilder sb2 = null;
                    while (true) {
                        String line = br.readLine();
                        if (line == null) {
                            saveThread(threadInfo, sb2);
                            try {
                                br.close();
                                return;
                            } catch (IOException e) {
                                e = e;
                                sb = new StringBuilder();
                                VSlog.d(VivoWatchdogImpl.TAG, sb.append("IOException: ").append(file.getAbsolutePath()).toString(), e);
                            }
                        }
                        if (line.trim() != "") {
                            if (line.startsWith("\"")) {
                                Matcher matcher = pattern1.matcher(line);
                                if (matcher.find()) {
                                    saveThread(threadInfo, sb2);
                                    sb2 = new StringBuilder();
                                    threadInfo = new ThreadInfo();
                                    threadInfo.name = matcher.group(1);
                                    threadInfo.tid = matcher.group(2);
                                    threadInfo.state = matcher.group(3);
                                    if ("watchdog.monitor".equals(threadInfo.name)) {
                                        threadInfo.isMonitorThread = true;
                                    }
                                }
                            } else if (line.trim().startsWith("-")) {
                                Matcher matcher2 = pattern2.matcher(line.trim());
                                if (matcher2.find() && threadInfo != null) {
                                    if (line.trim().startsWith("- waiting to")) {
                                        threadInfo.waitingToList.add(matcher2.group(1));
                                    } else if (line.trim().startsWith("- waiting on")) {
                                        threadInfo.waitingOnList.add(matcher2.group(1));
                                    } else if (line.trim().startsWith("- sleeping on")) {
                                        threadInfo.sleepingOnList.add(matcher2.group(1));
                                    } else if (line.trim().startsWith("- locked") && !threadInfo.lockedList.contains(matcher2.group(1))) {
                                        threadInfo.lockedList.add(matcher2.group(1));
                                    }
                                }
                            } else if (line.startsWith("  at ")) {
                                if (sb2 != null) {
                                    sb2.append(line);
                                    if (threadInfo.isMonitorThread) {
                                        if (line.contains("blockUntilThreadAvailable")) {
                                            this.isBinderOver = true;
                                        } else if (line.contains("InputManagerService.nativeMonitor")) {
                                            this.isInputBlock = true;
                                        }
                                    }
                                }
                            } else if (line.startsWith("Heap:")) {
                                VSlog.d(VivoWatchdogImpl.TAG, "F668|10004 " + line);
                                this.mImportantLines.add(line);
                            }
                        }
                    }
                } catch (Exception e2) {
                    VSlog.d(VivoWatchdogImpl.TAG, "Exception: " + file.getAbsolutePath(), e2);
                    if (br != null) {
                        try {
                            br.close();
                        } catch (IOException e3) {
                            e = e3;
                            sb = new StringBuilder();
                            VSlog.d(VivoWatchdogImpl.TAG, sb.append("IOException: ").append(file.getAbsolutePath()).toString(), e);
                        }
                    }
                } catch (OutOfMemoryError e4) {
                    VSlog.d(VivoWatchdogImpl.TAG, "Out of Memory: " + file.getAbsolutePath(), e4);
                    if (br != null) {
                        try {
                            br.close();
                        } catch (IOException e5) {
                            e = e5;
                            sb = new StringBuilder();
                            VSlog.d(VivoWatchdogImpl.TAG, sb.append("IOException: ").append(file.getAbsolutePath()).toString(), e);
                        }
                    }
                }
            } catch (Throwable th) {
                if (br != null) {
                    try {
                        br.close();
                    } catch (IOException e6) {
                        VSlog.d(VivoWatchdogImpl.TAG, "IOException: " + file.getAbsolutePath(), e6);
                    }
                }
                throw th;
            }
        }

        void saveThread(ThreadInfo threadInfo, StringBuilder sb) {
            if (threadInfo != null) {
                if (sb != null) {
                    threadInfo.stackInfo = sb.toString();
                }
                this.mThreadMap.put(threadInfo.tid, threadInfo);
                if (threadInfo.lockedList.size() > 0) {
                    for (int i = 0; i < threadInfo.lockedList.size(); i++) {
                        this.mLockedMap.put(threadInfo.lockedList.get(i), threadInfo);
                    }
                }
            }
        }
    }

    public void notifyNpsBlockedTime(Watchdog.HandlerChecker checker) {
        String threadName = checker.getName();
        if (isNpsMonitoringThread(threadName)) {
            long curTime = SystemClock.uptimeMillis();
            if (curTime - checker.mStartTimeMillis >= VivoBackupCommonUtil.RETRY_BIND_INTERVAL && curTime - checker.mStartTimeMillis < 60000) {
                CoreThreadBlockedExceptionInfo coreThreadInfo = new CoreThreadBlockedExceptionInfo();
                coreThreadInfo.setThreadName(threadName);
                long blockedtime = (curTime - checker.mStartTimeMillis) / 1000;
                coreThreadInfo.setBlockedTime(blockedtime);
                if ("1".equals(SystemProperties.get("sys.vivo.bootcompleted", "0")) && "1".equals(SystemProperties.get("service.bootanim.exit", "0"))) {
                    coreThreadInfo.setBootcomplete("1");
                } else {
                    coreThreadInfo.setBootcomplete("0");
                }
                synchronized (this.mThreadBlockedInfos) {
                    StringBuilder stackInfo = this.mThreadBlockedInfos.remove(threadName);
                    if (stackInfo != null) {
                        coreThreadInfo.appendExtraInfo(stackInfo.toString());
                    }
                    if (this.mSystemStackTrace != null) {
                        if (this.mStackTraceTimestamp >= checker.mStartTimeMillis) {
                            coreThreadInfo.appendExtraFile(this.mSystemStackTrace);
                        } else {
                            this.mStackTraceTimestamp = 0L;
                            this.mSystemStackTrace = null;
                        }
                    }
                }
                VSlog.e(TAG, threadName + " block: " + (curTime - checker.mStartTimeMillis) + "ms");
                coreThreadInfo.report();
            }
        }
    }

    private boolean isNpsMonitoringThread(String threadName) {
        return TextUtils.equals(threadName, "foreground thread") || TextUtils.equals(threadName, "main thread") || TextUtils.equals(threadName, "ui thread") || TextUtils.equals(threadName, "display thread") || TextUtils.equals(threadName, "animation thread") || TextUtils.equals(threadName, "surface animation thread");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyNpsHeapSizeTooBig(int heapsize) {
        HeapSizeTooBigExceptionInfo heapinfoException = new HeapSizeTooBigExceptionInfo();
        heapinfoException.setHeapSize(String.valueOf(heapsize));
        heapinfoException.report();
    }

    public void collectSystemInfoThroughDaemon(String arg) {
        try {
            VivoDmServiceProxy vivoDmSrvProxy = VivoDmServiceProxy.asInterface(ServiceManager.getService("vivo_daemon.service"));
            VSlog.i(TAG, "collect watchdog info " + arg);
            vivoDmSrvProxy.collectSystemInfo(arg);
        } catch (Exception e) {
            VSlog.e(TAG, "Failed to contact with Daemon, ", e);
        }
    }

    public void postRebootDelayed(long delayMillis, boolean isInTest) {
        try {
            SystemAutoRecoverManagerInternal srm = (SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class);
            if (srm == null) {
                VSlog.i(TAG, "Can't get SystemAutoRecoverService, just return");
            } else {
                srm.postRebootDelayed(delayMillis, isInTest);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "postRebootDelayed failed", e);
        }
    }

    public void cancelReboot(String reason) {
        try {
            SystemAutoRecoverManagerInternal srm = (SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class);
            if (srm == null) {
                VSlog.i(TAG, "Can't get SystemAutoRecoverService, just return");
            } else {
                srm.cancelReboot(reason);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "cancelReboot failed", e);
        }
    }

    public void setRebootStatus(int status) {
        try {
            SystemAutoRecoverManagerInternal srm = (SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class);
            if (srm == null) {
                VSlog.i(TAG, "Can't get SystemAutoRecoverService, just return");
            } else {
                srm.setRebootStatus(status);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "setRebootStatus failed", e);
        }
    }
}
