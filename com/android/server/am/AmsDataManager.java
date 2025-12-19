package com.android.server.am;

import android.app.ActivityManager;
import android.app.ActivityThread;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.util.ArrayMap;
import android.util.Slog;
import com.android.server.LocalServices;
import com.android.server.UnifiedConfigThread;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.autorecover.SystemAutoRecoverManagerInternal;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.mediametrics.audio.VivoMediaMetricsHWContent;
import com.vivo.services.nps.statistics.ActivityLaunchMetricsInfo;
import com.vivo.services.nps.statistics.BinderMetricsInfo;
import com.vivo.services.nps.statistics.FwNpsMetricsReporter;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AmsDataManager {
    private static final int APP_START_TIMEOUT = 2000;
    private static final int EVENT_TYPE = 48;
    private static final int LAUNCH_COLD_MODE = 0;
    private static final int LAUNCH_HOT_MODE = 1;
    private static final int MAX_COUNT = 50;
    private static final int MSG_ADD_BINDER_STATS_RECORD = 104;
    private static final int MSG_ADD_RECORD = 101;
    private static final int MSG_APP_START_TIMEOUT = 103;
    private static final int MSG_SCHEDULE_REPORT = 100;
    private static final int MSG_SCHEDULE_REPORT_LAUNCH_TIME = 102;
    private static final int ONE_SECOND = 1000;
    private static final String SEPARATOR = "_";
    private static final int TIMEOUT = 5200;
    public static final int TYPE_EXCEPTION = 3;
    public static final int TYPE_FREQUENTLY_ACCESS = 1;
    public static final int TYPE_INFO = 4;
    public static final int TYPE_RAMP_START = 5;
    public static final int TYPE_TIMEOUT = 2;
    private static volatile AmsReportHandler mReportHandler;
    private static volatile AmsDataManager sInstance = null;
    private static final Random sRandom = new Random();
    private static String version = SystemProperties.get("ro.build.version.bbk");
    private FwNpsMetricsReporter bReporter;
    private ActivityLaunchHelper mActivityLaunchHelper;
    private BinderTransactRecordHelper mBinderTransactHelper;
    private Context mContext;
    private Random mRandom;
    private FwNpsMetricsReporter mReporter;
    private HashMap<ComponentName, HashMap<String, ServiceStartRecord>> mServiceStartRecordMap = new HashMap<>();
    private HashMap<ComponentName, HashMap<String, ServiceBindRecord>> mServiceBindRecordMap = new HashMap<>();
    private HashMap<String, HashMap<String, BroadcastSendRecord>> mBroadcastSendRecordMap = new HashMap<>();
    private HashMap<ComponentName, HashMap<String, ProviderGetRecord>> mProviderGetRecordMap = new HashMap<>();
    int mServiceStartCount = 0;
    int mServiceBindCount = 0;
    int mBroadcastSendCount = 0;
    int mProviderGetCount = 0;
    private final int MAX_BR_RECORD_SIZE = 2000;
    private final int MAX_RECORD_SIZE = 1000;
    private final String TAG = "AmsDataManager";
    private long mLastReportTime = 0;

    public class BinderTransactRecordHelper {
        private TransactDataMap mBinderTransactDataHistory;
        private TransactDataList mReportTransactDataList;
        private final String TAG = "BinderTransactRecordHelper";
        public ArrayList<String> mInterestingClasses = new ArrayList<String>() { // from class: com.android.server.am.AmsDataManager.BinderTransactRecordHelper.1
            {
                add("android.app.IActivityManager$Stub$Proxy");
                add("android.app.IActivityTaskManager$Stub$Proxy");
                add("android.content.pm.IPackageManager$Stub$Proxy");
                add("android.view.IWindowSession$Stub$Proxy");
                add("android.view.IWindowManager$Stub$Proxy");
                add("android.os.IPowerManager$Stub$Proxy");
                add("android.hardware.display.IDisplayManager$Stub$Proxy");
                add("android.app.IActivityClientController$Stub$Proxy");
            }
        };

        public BinderTransactRecordHelper() {
            this.mBinderTransactDataHistory = new TransactDataMap();
            this.mReportTransactDataList = new TransactDataList();
        }

        public void scheduleAddRecord(List<ActivityManager.BinderTransactRecord> data) {
            if (this.mBinderTransactDataHistory.getSize() >= AmsConfigManager.getInstance().getSampleNumber()) {
                if (AmsConfigManager.getInstance().isEnableBinderStats()) {
                    AmsConfigManager.getInstance().disableBinderSampleStats();
                    AmsDataManager.mReportHandler.postDelayed(new Runnable() { // from class: com.android.server.am.AmsDataManager.BinderTransactRecordHelper.2
                        @Override // java.lang.Runnable
                        public void run() {
                            AmsConfigManager.getInstance().enableBinderSampleStats();
                            BinderTransactRecordHelper.this.mBinderTransactDataHistory.clearData();
                        }
                    }, AmsConfigManager.getInstance().getSampleTime());
                    return;
                }
                return;
            }
            for (int i = 0; i < data.size(); i++) {
                ActivityManager.BinderTransactRecord reportRecord = data.get(i);
                addRecord(reportRecord);
            }
            if (this.mReportTransactDataList.getSize() >= 200) {
                this.mReportTransactDataList.report(AmsDataManager.this.bReporter);
            }
        }

        public void addRecord(ActivityManager.BinderTransactRecord record) {
            String className = record.className;
            if (!this.mInterestingClasses.contains(className)) {
                return;
            }
            this.mReportTransactDataList.addRecord(record);
            this.mBinderTransactDataHistory.addRecord(record);
        }

        public void dump(PrintWriter pw) {
            this.mBinderTransactDataHistory.dump(pw);
        }
    }

    private class TransactDataList {
        private int binderTransactRecordNum;
        ArrayMap<String, ArrayList<ActivityManager.BinderTransactRecord>> mBinderTransactData;

        private TransactDataList() {
            this.mBinderTransactData = new ArrayMap<>();
            this.binderTransactRecordNum = 0;
        }

        public void addRecord(ActivityManager.BinderTransactRecord record) {
            String className = record.className;
            ArrayList<ActivityManager.BinderTransactRecord> list = this.mBinderTransactData.get(className);
            if (list == null) {
                list = new ArrayList<>();
                this.mBinderTransactData.put(className, list);
            }
            list.add(record);
            this.binderTransactRecordNum++;
        }

        public int getSize() {
            return this.binderTransactRecordNum;
        }

        private void clearData() {
            this.mBinderTransactData.clear();
            this.binderTransactRecordNum = 0;
        }

        public void report(FwNpsMetricsReporter reporter) {
            for (Map.Entry<String, ArrayList<ActivityManager.BinderTransactRecord>> entry : this.mBinderTransactData.entrySet()) {
                Iterator<ActivityManager.BinderTransactRecord> it = entry.getValue().iterator();
                while (it.hasNext()) {
                    ActivityManager.BinderTransactRecord record = it.next();
                    BinderMetricsInfo info = new BinderMetricsInfo(record.className, record.methodName, record.transactTime, record.isForeground);
                    reporter.addFwNpsMetrics(info);
                }
            }
            reporter.report();
            reporter.clearAll();
            clearData();
        }
    }

    private class TransactDataMap {
        private Comparator bComparator;
        private int binderTransactRecordNum;
        ArrayMap<String, ArrayMap<String, ArrayList<ActivityManager.BinderTransactRecord>>> mBinderTransactData;
        private Object mLock;

        private TransactDataMap() {
            this.mBinderTransactData = new ArrayMap<>();
            this.binderTransactRecordNum = 0;
            this.mLock = new Object();
            this.bComparator = new Comparator<ActivityManager.BinderTransactRecord>() { // from class: com.android.server.am.AmsDataManager.TransactDataMap.1
                @Override // java.util.Comparator
                public int compare(ActivityManager.BinderTransactRecord lhs, ActivityManager.BinderTransactRecord rhs) {
                    long lc = lhs.transactTime;
                    long rc = rhs.transactTime;
                    if (lc < rc) {
                        return 1;
                    }
                    if (lc > rc) {
                        return -1;
                    }
                    return 0;
                }
            };
        }

        public void addRecord(ActivityManager.BinderTransactRecord record) {
            synchronized (this.mLock) {
                String className = record.className;
                String methodName = record.methodName;
                ArrayMap<String, ArrayList<ActivityManager.BinderTransactRecord>> map = this.mBinderTransactData.get(className);
                if (map == null) {
                    map = new ArrayMap<>();
                    this.mBinderTransactData.put(className, map);
                }
                ArrayList<ActivityManager.BinderTransactRecord> list = map.get(methodName);
                if (list == null) {
                    list = new ArrayList<>();
                    map.put(methodName, list);
                }
                list.add(record);
                this.binderTransactRecordNum++;
            }
        }

        public int getSize() {
            int i;
            synchronized (this.mLock) {
                i = this.binderTransactRecordNum;
            }
            return i;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void clearData() {
            synchronized (this.mLock) {
                this.mBinderTransactData.clear();
                this.binderTransactRecordNum = 0;
            }
        }

        private void sort() {
            for (String className : this.mBinderTransactData.keySet()) {
                ArrayMap<String, ArrayList<ActivityManager.BinderTransactRecord>> map = this.mBinderTransactData.get(className);
                for (String methodName : map.keySet()) {
                    ArrayList<ActivityManager.BinderTransactRecord> br = map.get(methodName);
                    Collections.sort(br, this.bComparator);
                }
            }
        }

        public void dump(PrintWriter pw) {
            synchronized (this.mLock) {
                sort();
                pw.println("\n*************************BINDER TRANSACT RECORD GET HISTORY*************************");
                pw.println("Binder transact Historical :" + this.binderTransactRecordNum);
                for (String className : this.mBinderTransactData.keySet()) {
                    pw.print("class: ");
                    pw.print(className);
                    pw.println(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                    ArrayMap<String, ArrayList<ActivityManager.BinderTransactRecord>> map = this.mBinderTransactData.get(className);
                    for (String methodName : map.keySet()) {
                        ArrayList<ActivityManager.BinderTransactRecord> br = map.get(methodName);
                        int i = 0;
                        Iterator<ActivityManager.BinderTransactRecord> it = br.iterator();
                        while (it.hasNext()) {
                            ActivityManager.BinderTransactRecord record = it.next();
                            i++;
                            pw.print("      record #");
                            pw.print(i);
                            pw.print(": ");
                            pw.print(record.methodName);
                            pw.print(",transactTime = ");
                            pw.print(record.transactTime);
                            pw.print(",foreground = ");
                            pw.println(record.isForeground);
                        }
                    }
                }
            }
        }
    }

    public void reportBinderStatsData(List<ActivityManager.BinderTransactRecord> data) {
        if (data == null || data.size() == 0) {
            VSlog.e("AmsDataManager", "reportBinderStatsData error data");
            return;
        }
        Message msg = mReportHandler.obtainMessage(104);
        msg.obj = data;
        mReportHandler.sendMessage(msg);
    }

    public static synchronized AmsDataManager getInstance() {
        if (sInstance == null) {
            sInstance = new AmsDataManager();
        }
        return sInstance;
    }

    private AmsDataManager() {
        if (mReportHandler == null) {
            synchronized (AmsDataManager.class) {
                if (mReportHandler == null) {
                    mReportHandler = new AmsReportHandler(UnifiedConfigThread.get().getLooper());
                }
            }
        }
        this.mContext = ActivityThread.currentActivityThread().getSystemContext();
        this.mActivityLaunchHelper = new ActivityLaunchHelper();
        this.mReporter = new FwNpsMetricsReporter();
        this.mRandom = new Random();
        this.mBinderTransactHelper = new BinderTransactRecordHelper();
        this.bReporter = new FwNpsMetricsReporter();
    }

    class AmsReportHandler extends Handler {
        public AmsReportHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            VSlog.i("AmsDataManager", "--handleMessage " + msg.what);
            switch (msg.what) {
                case 100:
                    AmsDataManager.this.handlerReport(msg.arg1, msg.obj);
                    break;
                case 101:
                    AmsDataManager.this.mActivityLaunchHelper.addRecord((ActivityLaunchTimeRecord) msg.obj);
                    break;
                case 102:
                    AmsDataManager.this.handleReportLaunchTime();
                    break;
                case 103:
                    AmsDataManager.this.handleAppStartTimeout(msg.arg1, (String) msg.obj);
                    break;
                case 104:
                    List<ActivityManager.BinderTransactRecord> data = (List) msg.obj;
                    AmsDataManager.this.mBinderTransactHelper.scheduleAddRecord(data);
                    break;
            }
        }
    }

    public void scheduleReport(int type, Bundle reportInfo) {
        Message msg = mReportHandler.obtainMessage(100);
        msg.arg1 = type;
        msg.obj = reportInfo;
        if (type != 4) {
            mReportHandler.sendMessage(msg);
        } else {
            mReportHandler.sendMessageDelayed(msg, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        }
    }

    private class AmsDataRecord {
        long begintime;
        String callerPackage;
        int count = 0;
        boolean isReported = false;

        AmsDataRecord(long _time, String _callerPackage) {
            this.begintime = _time;
            this.callerPackage = _callerPackage;
        }
    }

    private class ActivityLaunchHelper {
        private ActivityLaunchRecordListController coldController;
        private ActivityLaunchRecordListController hotController;
        private Object mLock = new Object();
        private int recordNum = 0;

        ActivityLaunchHelper() {
            this.coldController = new ActivityLaunchRecordListController(0);
            this.hotController = new ActivityLaunchRecordListController(1);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void addRecord(ActivityLaunchTimeRecord r) {
            synchronized (this.mLock) {
                if (r.launchMode == 0) {
                    this.coldController.addRecord(r);
                } else if (r.launchMode == 1) {
                    this.hotController.addRecord(r);
                }
                this.recordNum++;
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void clearRecords() {
            synchronized (this.mLock) {
                this.coldController.clear();
                this.hotController.clear();
                Slog.d("AmsDataManager", "clearRecords");
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void collectRecords(FwNpsMetricsReporter reporter) {
            synchronized (this.mLock) {
                this.coldController.collectRecords(reporter);
                this.hotController.collectRecords(reporter);
            }
        }
    }

    private class ActivityLaunchRecordListController {
        public final int LOCAL_ANIM_TYPE;
        public final int RECENT_ANIM_TYPE;
        public final int REMOTE_ANIM_TYPE;
        private ArrayMap<String, ArrayMap<String, ActivityLaunchRecordList>> mLocalAnimationRecords;
        private ArrayMap<String, ArrayMap<String, ActivityLaunchRecordList>> mRecentAnimationRecords;
        private ArrayMap<String, ArrayMap<String, ActivityLaunchRecordList>> mRemoteAnimationRecords;
        private int mode;

        private ActivityLaunchRecordListController(int mode) {
            this.RECENT_ANIM_TYPE = 1;
            this.REMOTE_ANIM_TYPE = 2;
            this.LOCAL_ANIM_TYPE = 3;
            this.mode = mode;
            this.mRecentAnimationRecords = new ArrayMap<>();
            this.mRemoteAnimationRecords = new ArrayMap<>();
            this.mLocalAnimationRecords = new ArrayMap<>();
        }

        public ArrayMap<String, ArrayMap<String, ActivityLaunchRecordList>> getAnimRecords(int animType) {
            switch (animType) {
                case 1:
                    return this.mRecentAnimationRecords;
                case 2:
                    return this.mRemoteAnimationRecords;
                case 3:
                    return this.mLocalAnimationRecords;
                default:
                    return null;
            }
        }

        public void addRecord(ActivityLaunchTimeRecord r) {
            Slog.d("AmsDataManager", "add record : " + r);
            ArrayMap<String, ArrayMap<String, ActivityLaunchRecordList>> chooseMap = getAnimRecords(r.animType);
            ArrayMap<String, ActivityLaunchRecordList> componentMap = chooseMap.get(r.callerPackage);
            if (componentMap == null) {
                componentMap = new ArrayMap<>();
                chooseMap.put(r.callerPackage, componentMap);
            }
            ActivityLaunchRecordList list = componentMap.get(r.realComponentName);
            if (list == null) {
                list = AmsDataManager.this.new ActivityLaunchRecordList(r.callerPackage, r.packageName, r.realComponentName, 0, r.animType);
                componentMap.put(r.realComponentName, list);
            }
            list.addRecord(r);
        }

        private void collectMapRecords(ArrayMap<String, ArrayMap<String, ActivityLaunchRecordList>> map, FwNpsMetricsReporter reporter) {
            Iterator iterator = map.keySet().iterator();
            while (iterator.hasNext()) {
                String caller = iterator.next();
                ArrayMap<String, ActivityLaunchRecordList> componentMap = map.get(caller);
                for (Map.Entry<String, ActivityLaunchRecordList> entry : componentMap.entrySet()) {
                    ActivityLaunchRecordList current = entry.getValue();
                    String launchMode = current.launchMode == 0 ? "cold" : "hot";
                    ActivityLaunchTimeRecord randomRecord = current.getRandomRecord();
                    if (randomRecord != null) {
                        ActivityLaunchMetricsInfo info = new ActivityLaunchMetricsInfo(current.callerPackage, current.packageName, randomRecord.componentName, current.realComponment, launchMode, current.maxLaunchTime, current.getMedianValue(), randomRecord.launchTime, current.animType, current.getSize());
                        info.setOccurredTime(randomRecord.occurredTime);
                        reporter.addFwNpsMetrics(info);
                        iterator = iterator;
                        caller = caller;
                    }
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void collectRecords(FwNpsMetricsReporter reporter) {
            collectMapRecords(this.mRecentAnimationRecords, reporter);
            collectMapRecords(this.mRemoteAnimationRecords, reporter);
            collectMapRecords(this.mLocalAnimationRecords, reporter);
        }

        public void clear() {
            this.mRecentAnimationRecords.clear();
            this.mRemoteAnimationRecords.clear();
            this.mLocalAnimationRecords.clear();
        }
    }

    public class ActivityLaunchRecordList {
        public int animType;
        public String callerPackage;
        public int launchMode;
        public String packageName;
        public String realComponment;
        public long maxLaunchTime = 0;
        public ArrayList<ActivityLaunchTimeRecord> mRecords = new ArrayList<>();

        public ActivityLaunchRecordList(String callerPackage, String packageName, String cn, int mode, int anim_type) {
            this.callerPackage = callerPackage;
            this.packageName = packageName;
            this.realComponment = cn;
            this.launchMode = mode;
            this.animType = anim_type;
        }

        public void addRecord(ActivityLaunchTimeRecord r) {
            this.mRecords.add(r);
            if (r.launchTime > this.maxLaunchTime) {
                this.maxLaunchTime = r.launchTime;
            }
        }

        public long getMedianValue() {
            int index1;
            int index2;
            int N = this.mRecords.size();
            if (N > 0) {
                long value = 0;
                int times = 0;
                ArrayList<ActivityLaunchTimeRecord> temp = new ArrayList<>(this.mRecords);
                if (N % 2 == 0) {
                    index1 = (N / 2) - 1;
                    index2 = N / 2;
                } else {
                    index1 = (N - 1) / 2;
                    index2 = index1;
                }
                boolean completed = false;
                int M = temp.size();
                int index = 0;
                while (!completed && M > 0) {
                    ActivityLaunchTimeRecord smallerRecord = temp.get(M - 1);
                    int j = M - 2;
                    while (j >= 0) {
                        int N2 = N;
                        if (smallerRecord.launchTime > temp.get(j).launchTime) {
                            smallerRecord = temp.get(j);
                        }
                        j--;
                        N = N2;
                    }
                    int N3 = N;
                    int index3 = index + 1;
                    smallerRecord.seq = index;
                    if (smallerRecord.seq == index1 || smallerRecord.seq == index2) {
                        times++;
                        value += smallerRecord.launchTime;
                        if (smallerRecord.seq == index2) {
                            completed = true;
                        }
                    }
                    temp.remove(smallerRecord);
                    M--;
                    index = index3;
                    N = N3;
                }
                if (times == 0) {
                    return -1L;
                }
                return value / times;
            }
            return -1L;
        }

        public ActivityLaunchTimeRecord getRandomRecord() {
            int N = this.mRecords.size();
            if (N > 0) {
                int index = AmsDataManager.this.mRandom.nextInt(N);
                return this.mRecords.get(index);
            }
            return null;
        }

        public int getSize() {
            return this.mRecords.size();
        }
    }

    public class ActivityLaunchTimeRecord {
        public int animType;
        public String callerPackage;
        public String componentName;
        public int launchMode;
        public long launchTime;
        public long occurredTime;
        public String packageName;
        public String realComponentName;
        public int seq;

        public ActivityLaunchTimeRecord(String callerPackage, String packageName, String componentName, String realComponentName, long occurredTime, int animType, int launchMode, long launchTime) {
            this.callerPackage = callerPackage;
            this.packageName = packageName;
            this.componentName = componentName;
            this.realComponentName = realComponentName;
            this.occurredTime = occurredTime;
            this.animType = animType;
            this.launchTime = launchTime;
            this.launchMode = launchMode;
        }

        public String toString() {
            return "{caller:" + this.callerPackage + "| pkgName:" + this.packageName + "| cn:" + this.componentName + "| realCpn:" + this.realComponentName + "|time: " + this.occurredTime + "| " + (this.launchMode == 0 ? "cold" : "hot") + "| animaType:" + this.animType + "| launchTime:" + this.launchTime + "ms}";
        }
    }

    public void notifyActivityLaunched(int displayId, String callerPackage, String packageName, String componentName, String realComponentName, long occurredTime, int animType, int launchMode, long cost) {
        if (componentName == null) {
            return;
        }
        if (cost >= VivoNetEvolve.RETRY_INTERVAL_UNIT) {
            Message msg_0 = mReportHandler.obtainMessage(103);
            msg_0.arg1 = displayId;
            msg_0.obj = componentName;
            mReportHandler.sendMessage(msg_0);
        }
        if (this.mActivityLaunchHelper.recordNum <= 5000 && cost < 5200) {
            ActivityLaunchTimeRecord currentLaunchRecord = new ActivityLaunchTimeRecord(callerPackage, packageName, componentName, realComponentName, occurredTime, animType, launchMode, cost);
            Message msg_1 = mReportHandler.obtainMessage(101);
            msg_1.obj = currentLaunchRecord;
            mReportHandler.sendMessage(msg_1);
        }
        if (SystemClock.elapsedRealtime() - this.mLastReportTime >= 86400000) {
            Message msg_2 = mReportHandler.obtainMessage(102);
            mReportHandler.sendMessage(msg_2);
        }
    }

    private class ServiceStartRecord extends AmsDataRecord {
        ComponentName cpn;
        Intent intent;

        ServiceStartRecord(Intent _intent, long _time, ComponentName _cpn, String _PackageName) {
            super(_time, _PackageName);
            this.intent = _intent;
            this.cpn = _cpn;
        }
    }

    public void addServiceStartToHistory(ServiceRecord r, Intent service, ProcessRecord callerApp) {
        HashMap<String, ServiceStartRecord> hssr;
        if (callerApp == null || callerApp.processName == null) {
            return;
        }
        this.mServiceStartCount++;
        ComponentName cpn = r.name.clone();
        HashMap<String, ServiceStartRecord> hssr2 = this.mServiceStartRecordMap.get(cpn);
        if (hssr2 != null) {
            hssr = hssr2;
        } else {
            if (this.mServiceStartRecordMap.size() >= 1000) {
                this.mServiceStartRecordMap.clear();
            }
            HashMap<String, ServiceStartRecord> hssr3 = new HashMap<>();
            this.mServiceStartRecordMap.put(cpn, hssr3);
            hssr = hssr3;
        }
        ServiceStartRecord ssr = hssr.get(callerApp.processName);
        if (ssr == null) {
            ssr = new ServiceStartRecord(service, System.currentTimeMillis(), cpn, callerApp.processName);
            hssr.put(callerApp.processName, ssr);
        }
        if (!ssr.intent.filterEquals(service)) {
            ssr.intent = service;
        }
        if (System.currentTimeMillis() - ssr.begintime < 1000) {
            ssr.count++;
            if (!ssr.isReported && ssr.count >= 50) {
                reportFrequentlyAccessException(ssr);
                VSlog.w("AmsDataManager", "*****too many service(" + cpn + ") started by " + callerApp.processName + " at one second!!!");
                ssr.isReported = true;
                return;
            }
            return;
        }
        ssr.count = 1;
        ssr.begintime = System.currentTimeMillis();
    }

    private class ServiceBindRecord extends AmsDataRecord {
        ComponentName cpn;
        Intent intent;

        ServiceBindRecord(Intent _intent, long _time, ComponentName _cpn, String _PackageName) {
            super(_time, _PackageName);
            this.intent = _intent;
            this.cpn = _cpn;
        }
    }

    public void addServiceBindToHistory(ServiceRecord r, Intent service, ProcessRecord callerApp) {
        HashMap<String, ServiceBindRecord> hsbr;
        if (callerApp == null || callerApp.processName == null) {
            return;
        }
        this.mServiceBindCount++;
        ComponentName cpn = r.name.clone();
        HashMap<String, ServiceBindRecord> hsbr2 = this.mServiceBindRecordMap.get(cpn);
        if (hsbr2 != null) {
            hsbr = hsbr2;
        } else {
            if (this.mServiceStartRecordMap.size() >= 1000) {
                this.mServiceStartRecordMap.clear();
            }
            HashMap<String, ServiceBindRecord> hsbr3 = new HashMap<>();
            this.mServiceBindRecordMap.put(cpn, hsbr3);
            hsbr = hsbr3;
        }
        ServiceBindRecord sbr = hsbr.get(callerApp.processName);
        if (sbr == null) {
            sbr = new ServiceBindRecord(service, System.currentTimeMillis(), cpn, callerApp.processName);
            hsbr.put(callerApp.processName, sbr);
        }
        if (!sbr.intent.filterEquals(service)) {
            sbr.intent = service;
        }
        if (System.currentTimeMillis() - sbr.begintime < 1000) {
            sbr.count++;
            if (!sbr.isReported && sbr.count >= 50) {
                reportFrequentlyAccessException(sbr);
                VSlog.w("AmsDataManager", "*****too many service(" + cpn + ") bound by " + callerApp.processName + " at one second!!!");
                sbr.isReported = true;
                return;
            }
            return;
        }
        sbr.count = 1;
        sbr.begintime = System.currentTimeMillis();
    }

    private class BroadcastSendRecord extends AmsDataRecord {
        Intent intent;

        BroadcastSendRecord(Intent _intent, long _time, String _PackageName) {
            super(_time, _PackageName);
            this.intent = _intent;
        }
    }

    public void addBroadcastToHistory(Intent intent, String callerPackage) {
        if (callerPackage == null || "android.intent.action.TIME_TICK".equals(intent.getAction())) {
            return;
        }
        this.mBroadcastSendCount++;
        String action = intent.getAction();
        HashMap<String, BroadcastSendRecord> hbsr = this.mBroadcastSendRecordMap.get(action);
        if (hbsr == null) {
            if (this.mBroadcastSendRecordMap.size() >= 2000) {
                this.mBroadcastSendRecordMap.clear();
            }
            hbsr = new HashMap<>();
            this.mBroadcastSendRecordMap.put(action, hbsr);
        }
        BroadcastSendRecord bsr = hbsr.get(callerPackage);
        if (bsr == null) {
            bsr = new BroadcastSendRecord(intent, System.currentTimeMillis(), callerPackage);
            hbsr.put(callerPackage, bsr);
        }
        if (System.currentTimeMillis() - bsr.begintime < 1000) {
            bsr.count++;
            if (!bsr.isReported && bsr.count >= 50) {
                reportFrequentlyAccessException(bsr);
                VSlog.w("AmsDataManager", "*****too many broadcast(" + action + ") send by " + callerPackage + " at one second!!!");
                bsr.isReported = true;
                return;
            }
            return;
        }
        bsr.count = 1;
        bsr.begintime = System.currentTimeMillis();
    }

    private class ProviderGetRecord extends AmsDataRecord {
        String author;
        ComponentName cpn;

        ProviderGetRecord(long _time, String _PackageName, ComponentName _cpn, String _author) {
            super(_time, _PackageName);
            this.cpn = _cpn;
            this.author = _author;
        }
    }

    public void addProviderToHistory(String author, String callerPackage, ComponentName comp) {
        HashMap<String, ProviderGetRecord> hpgr;
        if (callerPackage == null) {
            return;
        }
        this.mProviderGetCount++;
        ComponentName cpn = comp.clone();
        HashMap<String, ProviderGetRecord> hpgr2 = this.mProviderGetRecordMap.get(cpn);
        if (hpgr2 != null) {
            hpgr = hpgr2;
        } else {
            if (this.mProviderGetRecordMap.size() >= 1000) {
                this.mProviderGetRecordMap.clear();
            }
            HashMap<String, ProviderGetRecord> hpgr3 = new HashMap<>();
            this.mProviderGetRecordMap.put(cpn, hpgr3);
            hpgr = hpgr3;
        }
        ProviderGetRecord pgr = hpgr.get(callerPackage);
        if (pgr == null) {
            pgr = new ProviderGetRecord(System.currentTimeMillis(), callerPackage, cpn, author);
            hpgr.put(callerPackage, pgr);
        }
        if (System.currentTimeMillis() - pgr.begintime < 1000) {
            pgr.count++;
            if (!pgr.isReported && pgr.count >= 50) {
                reportFrequentlyAccessException(pgr);
                VSlog.w("AmsDataManager", "*****too many provider(" + cpn + ") get by " + callerPackage + " at one second!!!");
                pgr.isReported = true;
                return;
            }
            return;
        }
        pgr.count = 1;
        pgr.begintime = System.currentTimeMillis();
    }

    public void dumpAmsDataHistory(PrintWriter pw, String[] args, int opti) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        int i = -1;
        pw.println("*************************SERVICE START HISTORY*************************");
        pw.println("Service start Historical [Total：" + this.mServiceStartCount + "]summary :");
        boolean z = false;
        boolean z2 = true;
        if (this.mServiceStartRecordMap.size() > 0) {
            Iterator it = this.mServiceStartRecordMap.values().iterator();
            while (it.hasNext()) {
                HashMap<String, ServiceStartRecord> hssr = it.next();
                for (ServiceStartRecord ssr : hssr.values()) {
                    i++;
                    pw.print("  service #");
                    pw.print(i);
                    pw.print(": ");
                    pw.print(ssr.cpn);
                    pw.println(ssr.intent.toShortString(z, z2, z2, z));
                    pw.print("    started by ");
                    pw.print(ssr.callerPackage + " count:");
                    pw.print(ssr.count);
                    pw.print(" at ");
                    pw.println(sdf.format(new Date(ssr.begintime)));
                    hssr = hssr;
                    z = false;
                    z2 = true;
                }
                z = false;
                z2 = true;
            }
        }
        int i2 = -1;
        pw.println("\n*************************SERVICE BIND HISTORY*************************");
        pw.println("Service Bind Historical [Total：" + this.mServiceBindCount + "]summary :");
        if (this.mServiceBindRecordMap.size() > 0) {
            Iterator it2 = this.mServiceBindRecordMap.values().iterator();
            while (it2.hasNext()) {
                HashMap<String, ServiceBindRecord> hsbr = it2.next();
                for (ServiceBindRecord sbr : hsbr.values()) {
                    int i3 = i2 + 1;
                    pw.print("  service #");
                    pw.print(i3);
                    pw.print(": ");
                    pw.print(sbr.cpn);
                    pw.println(sbr.intent.toShortString(false, true, true, false));
                    pw.print("    bound by ");
                    pw.print(sbr.callerPackage);
                    pw.print(sbr.callerPackage + " count:");
                    pw.print(sbr.count);
                    pw.print(" at ");
                    pw.println(sdf.format(new Date(sbr.begintime)));
                    it2 = it2;
                    i2 = i3;
                }
            }
        }
        int i4 = -1;
        pw.println("\n*************************BROADCAST SEND HISTORY*************************");
        pw.println("Broadcast Send Historical [Total：" + this.mBroadcastSendCount + "]summary :");
        if (this.mBroadcastSendRecordMap.size() > 0) {
            for (HashMap<String, BroadcastSendRecord> hbsr : this.mBroadcastSendRecordMap.values()) {
                for (BroadcastSendRecord bsr : hbsr.values()) {
                    i4++;
                    pw.print("  broadcast #");
                    pw.print(i4);
                    pw.print(": ");
                    pw.print(bsr.intent.toShortString(false, true, true, false));
                    pw.print("    send by ");
                    pw.print(bsr.callerPackage + " count:");
                    pw.print(bsr.count);
                    pw.print(" at ");
                    pw.println(sdf.format(new Date(bsr.begintime)));
                }
            }
        }
        int i5 = -1;
        pw.println("\n*************************PROVIDER GET HISTORY*************************");
        pw.println("Provider Historical [Total：" + this.mProviderGetCount + "]summary :");
        if (this.mProviderGetRecordMap.size() > 0) {
            for (HashMap<String, ProviderGetRecord> hpgr : this.mProviderGetRecordMap.values()) {
                for (ProviderGetRecord pgr : hpgr.values()) {
                    i5++;
                    pw.print("  provider #");
                    pw.print(i5);
                    pw.print(": ");
                    pw.println(pgr.cpn + ",author:" + pgr.author);
                    pw.print("    acquire by ");
                    pw.print(pgr.callerPackage + " count:");
                    pw.print(pgr.count);
                    pw.print(" at ");
                    pw.println(sdf.format(new Date(pgr.begintime)));
                }
            }
        }
        this.mBinderTransactHelper.dump(pw);
    }

    private void reportFrequentlyAccessException(AmsDataRecord adr) {
        Bundle reportInfo = new Bundle();
        reportInfo.putString("expsrc", adr.callerPackage);
        if (adr instanceof ServiceStartRecord) {
            reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, ((ServiceStartRecord) adr).cpn.toString());
            reportInfo.putString("reason", "service_start");
            reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.DATA1, ((ServiceStartRecord) adr).intent.toShortString(true, true, true, false));
        } else if (adr instanceof ServiceBindRecord) {
            reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, ((ServiceBindRecord) adr).cpn.toString());
            reportInfo.putString("reason", "service_bind");
            reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.DATA1, ((ServiceBindRecord) adr).intent.toShortString(true, true, true, false));
        } else if (adr instanceof BroadcastSendRecord) {
            reportInfo.putString("reason", "broadcast_send");
            reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.DATA1, ((BroadcastSendRecord) adr).intent.toShortString(true, true, true, false));
        } else if (adr instanceof ProviderGetRecord) {
            reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, ((ProviderGetRecord) adr).cpn.toString());
            reportInfo.putString("reason", "provider_get");
            reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.DATA1, ((ProviderGetRecord) adr).author);
        }
        scheduleReport(1, reportInfo);
    }

    public void reportAmsTimeoutException(String callerPackage, String ComponentName, String reason, Intent intent) {
        Bundle reportInfo = new Bundle();
        reportInfo.putString("expsrc", callerPackage);
        reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, ComponentName);
        reportInfo.putString("reason", reason);
        reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.DATA1, intent != null ? intent.toShortString(true, true, true, false) : "");
        scheduleReport(2, reportInfo);
    }

    public void reportAmsException(String detailReason, String processName, String reason, String exp) {
        Bundle reportInfo = new Bundle();
        reportInfo.putString("expsrc", detailReason);
        reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, processName);
        reportInfo.putString("reason", reason);
        reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.DATA1, exp);
        scheduleReport(3, reportInfo);
    }

    public void reportBootingActivityStartInfo(String callerPackage, String ComponentName, String reason, String trace) {
        Bundle reportInfo = new Bundle();
        reportInfo.putString("expsrc", callerPackage);
        reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, ComponentName);
        reportInfo.putString("reason", reason);
        reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.DATA1, trace);
        scheduleReport(4, reportInfo);
    }

    public void reportRampStart(String packageName, int versionCode, int targetSdkVersion) {
        Bundle reportInfo = new Bundle();
        reportInfo.putString("expsrc", packageName);
        reportInfo.putString("reason", String.valueOf(versionCode));
        reportInfo.putString(VivoMediaMetricsHWContent.EPM_EventData.DATA1, String.valueOf(targetSdkVersion));
        scheduleReport(5, reportInfo);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handlerReport(int type, Object object) {
        if (object == null) {
            return;
        }
        try {
            Bundle reportInfo = (Bundle) object;
            ContentValues cv = new ContentValues();
            cv.put(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, reportInfo.getString(VivoMediaMetricsHWContent.EPM_EventData.EXPOSE, ""));
            cv.put("expsrc", reportInfo.getString("expsrc", ""));
            cv.put("reason", reportInfo.getString("reason", ""));
            cv.put(VivoMediaMetricsHWContent.EPM_EventData.DATA1, reportInfo.getString(VivoMediaMetricsHWContent.EPM_EventData.DATA1, ""));
            cv.put("level", (Integer) 4);
            cv.put(VivoMediaMetricsHWContent.EPM_EventData.SUBTYPE, "48_" + type);
            VSlog.i("AmsDataManager", "handlerReport reportInfo " + cv);
        } catch (Exception e) {
            VSlog.w("AmsDataManager", "report to epm catch exception", e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleReportLaunchTime() {
        this.mActivityLaunchHelper.collectRecords(this.mReporter);
        this.mReporter.report();
        this.mLastReportTime = SystemClock.elapsedRealtime();
        this.mActivityLaunchHelper.clearRecords();
        this.mReporter.clearAll();
    }

    public void handleAppStartTimeout(int displayId, String componentName) {
        VSlog.v("AmsDataManager", "*** VIVO APP TRANSITION TIMEOUT. displayId=" + displayId + " componentName=" + componentName);
        try {
            ((SystemAutoRecoverManagerInternal) LocalServices.getService(SystemAutoRecoverManagerInternal.class)).reportAppStartDelay(displayId, componentName);
        } catch (Exception e) {
            VSlog.d("AmsDataManager", "SystemAutoRecoverService not start yet~");
        }
    }
}
