package com.android.server.net.watchlist.vivonetevolve.common;

import android.app.ActivityManager;
import android.app.IActivityManager;
import android.app.IVivoProcessObserver;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ServiceInfo;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.util.ArraySet;
import com.android.server.net.watchlist.vivonetevolve.base.BaseCallbackWithExecutor;
import com.android.server.net.watchlist.vivonetevolve.base.VneLog;
import com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;

/* loaded from: classes.dex */
public class ProcessStateWatcher extends Handler {
    public static final boolean LOG_DBG = false;
    public static final String TAG = "VNE-ProcessStateWatcher";
    private static final Object mLock = new Object();
    private static ProcessStateWatcher sInstance;
    private final Context mContext;
    private IActivityManager mIActivityManager;
    private final Set<ProcessStateCallback> mProcessStateCallbacks;
    private HashMap<Integer, HashMap<Integer, FgActInfo>> mUidToFgAct;
    private HashMap<Integer, HashMap<Integer, FgSvcInfo>> mUidToFgSvc;
    private HashMap<Integer, HashMap<Integer, ProcessInfo>> mUidToProcess;
    private IVivoProcessObserver mVivoProcessObserver;

    /* renamed from: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$1, reason: invalid class name */
    class AnonymousClass1 extends IVivoProcessObserver.Stub {
        AnonymousClass1() {
        }

        public void onForegroundActivitiesChanged(final int pid, final int uid, final boolean isFgAct, final String packageName, final String processName, ComponentName cpn) throws RemoteException {
            if ((pid <= 0) | (uid <= 0)) {
                ProcessStateWatcher.logw("onForegroundActivitiesChanged waring for invalid args, uid:" + uid + ", pid:" + pid + ", isFgAct:" + isFgAct + ", packageName:" + packageName + ", processName:" + processName + ", topActivity:" + cpn);
            } else {
                ProcessStateWatcher.this.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$1$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onForegroundActivitiesChanged$0(pid, uid, isFgAct, packageName, processName);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onForegroundActivitiesChanged$0(int pid, int uid, boolean isFgAct, String packageName, String processName) {
            ProcessStateWatcher.this.updateFgAct(pid, uid, isFgAct, packageName, processName);
        }

        public void onForegroundServicesChanged(final int pid, final int uid, final int serviceTypes, final String packageName, final String processName) throws RemoteException {
            if ((pid <= 0) | (uid <= 0)) {
                ProcessStateWatcher.logw("onForegroundServicesChanged waring for invalid args, uid:" + uid + ", pid:" + pid + ", serviceTypes(" + serviceTypes + "):" + ServiceInfo.foregroundServiceTypeToLabel(serviceTypes) + ", packageName:" + packageName + ", processName:" + processName);
            } else {
                ProcessStateWatcher.this.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$1$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onForegroundServicesChanged$1(pid, uid, serviceTypes, packageName, processName);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onForegroundServicesChanged$1(int pid, int uid, int serviceTypes, String packageName, String processName) {
            ProcessStateWatcher.this.updateFgSvc(pid, uid, serviceTypes, packageName, processName);
        }

        public void onProcessCreated(final int pid, final int uid, final String packageName, final String processName) throws RemoteException {
            if ((pid <= 0) | (uid <= 0)) {
                ProcessStateWatcher.logd("handleProcessCreated waring for invalid args, uid:" + uid + ", pid:" + pid + ", packageName:" + packageName + ", processName:" + processName);
            } else {
                ProcessStateWatcher.this.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$1$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onProcessCreated$2(pid, uid, packageName, processName);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onProcessCreated$2(int pid, int uid, String packageName, String processName) {
            ProcessStateWatcher.this.handleProcessCreated(pid, uid, packageName, processName);
        }

        public void onProcessDied(final int pid, final int uid, final String packageName, final String processName) throws RemoteException {
            if ((pid <= 0) | (uid <= 0)) {
                ProcessStateWatcher.logw("handleProcessDied waring for invalid args, uid:" + uid + ", pid:" + pid + ", packageName:" + packageName + ", processName:" + processName);
            } else {
                ProcessStateWatcher.this.post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$1$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$onProcessDied$3(pid, uid, packageName, processName);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onProcessDied$3(int pid, int uid, String packageName, String processName) {
            ProcessStateWatcher.this.handleProcessDied(pid, uid, packageName, processName);
        }
    }

    public static ProcessStateWatcher create(Context context, Looper looper) {
        ProcessStateWatcher processStateWatcher;
        synchronized (mLock) {
            if (sInstance == null) {
                logd("ProcessStateWatcher created.");
                sInstance = new ProcessStateWatcher(context, looper);
            }
            processStateWatcher = sInstance;
        }
        return processStateWatcher;
    }

    public static ProcessStateWatcher getInstance() {
        if (sInstance == null) {
            throw new RuntimeException("ProcessStateWatcher.getInstance can't be called before create()");
        }
        return sInstance;
    }

    private ProcessStateWatcher(Context context, Looper looper) {
        super(looper);
        this.mProcessStateCallbacks = new ArraySet();
        this.mUidToProcess = new HashMap<>();
        this.mUidToFgAct = new HashMap<>();
        this.mUidToFgSvc = new HashMap<>();
        this.mVivoProcessObserver = new AnonymousClass1();
        this.mContext = context;
        this.mIActivityManager = ActivityManager.getService();
        post(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda18
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        });
    }

    private void initAllProcess() {
        try {
            List<ActivityManager.RunningAppProcessInfo> processes = this.mIActivityManager.getRunningAppProcesses();
            if (processes == null) {
                return;
            }
            for (ActivityManager.RunningAppProcessInfo process : processes) {
                int pid = process.pid;
                int uid = process.uid;
                String processName = process.processName;
                String packageName = process.pkgList[0];
                ProcessInfo processInfo = new ProcessInfo(pid, uid, packageName, processName);
                HashMap<Integer, ProcessInfo> processInfos = this.mUidToProcess.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda3
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ProcessStateWatcher.lambda$initAllProcess$1((Integer) obj);
                    }
                });
                processInfos.put(Integer.valueOf(pid), processInfo);
            }
        } catch (Exception e) {
            loge("initAllProcess error, ex:" + e.toString());
        }
    }

    static /* synthetic */ HashMap lambda$initAllProcess$1(Integer k) {
        return new HashMap();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: start, reason: merged with bridge method [inline-methods] */
    public void lambda$new$0() {
        try {
            logd("start observer process");
            this.mIActivityManager.registerVivoProcessObserver(this.mVivoProcessObserver, 15);
            initAllProcess();
        } catch (Exception e) {
            loge("start observer process error, ex:" + e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleProcessCreated(int pid, int uid, String packageName, String processName) {
        HashMap<Integer, ProcessInfo> pidToProcess = this.mUidToProcess.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda2
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return ProcessStateWatcher.lambda$handleProcessCreated$2((Integer) obj);
            }
        });
        int oldSize = pidToProcess.size();
        if (pidToProcess.containsKey(Integer.valueOf(pid))) {
            return;
        }
        ProcessInfo processInfo = new ProcessInfo(pid, uid, packageName, processName);
        pidToProcess.put(Integer.valueOf(pid), processInfo);
        int curSize = pidToProcess.size();
        notifyProcessCreated(processInfo);
        if (oldSize == 0 && curSize == 1) {
            notifyAppFirstProcessCreated(uid);
        }
    }

    static /* synthetic */ HashMap lambda$handleProcessCreated$2(Integer k) {
        return new HashMap();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleProcessDied(int pid, int uid, String packageName, String processName) {
        HashMap<Integer, ProcessInfo> pidToProcess = this.mUidToProcess.get(Integer.valueOf(uid));
        if (pidToProcess == null) {
            return;
        }
        int oldSize = pidToProcess.size();
        ProcessInfo processInfo = pidToProcess.remove(Integer.valueOf(pid));
        if (processInfo == null) {
            return;
        }
        int curSize = pidToProcess.size();
        if (pidToProcess.isEmpty()) {
            this.mUidToProcess.remove(Integer.valueOf(uid));
        }
        updateFgAct(pid, uid, false, packageName, processName);
        updateFgSvc(pid, uid, 0, packageName, processName);
        notifyProcessDied(processInfo);
        if (oldSize == 1 && curSize == 0) {
            notifyAppAllProcessDied(uid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFgAct(int pid, int uid, boolean isFgAct, String packageName, String processName) {
        boolean fgUidChanged = false;
        if (isFgAct) {
            HashMap<Integer, FgActInfo> pidToFgAct = this.mUidToFgAct.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda7
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return ProcessStateWatcher.lambda$updateFgAct$3((Integer) obj);
                }
            });
            int oldSize = pidToFgAct.size();
            if (pidToFgAct.containsKey(Integer.valueOf(pid))) {
                return;
            }
            FgActInfo fgActInfo = new FgActInfo(pid, uid, packageName, processName);
            pidToFgAct.put(Integer.valueOf(pid), fgActInfo);
            int curSize = pidToFgAct.size();
            if (oldSize == 0 && curSize == 1) {
                fgUidChanged = true;
            }
        } else {
            HashMap<Integer, FgActInfo> pidToFgAct2 = this.mUidToFgAct.get(Integer.valueOf(uid));
            if (pidToFgAct2 == null) {
                return;
            }
            FgActInfo fgActInfo2 = pidToFgAct2.remove(Integer.valueOf(pid));
            if (fgActInfo2 == null) {
                return;
            }
            if (pidToFgAct2.isEmpty()) {
                fgUidChanged = true;
                this.mUidToFgAct.remove(Integer.valueOf(uid));
            }
        }
        if (fgUidChanged) {
            notifyFgActEvent(uid, isFgAct);
            notifyFgAppActChanged();
        }
    }

    static /* synthetic */ HashMap lambda$updateFgAct$3(Integer k) {
        return new HashMap();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateFgSvc(int pid, int uid, int serviceTypes, String packageName, String processName) {
        boolean fgUidChanged = false;
        boolean isFgSvc = serviceTypes != 0;
        if (isFgSvc) {
            HashMap<Integer, FgSvcInfo> pidToFgSvc = this.mUidToFgSvc.computeIfAbsent(Integer.valueOf(uid), new Function() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda11
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return ProcessStateWatcher.lambda$updateFgSvc$4((Integer) obj);
                }
            });
            FgSvcInfo curFgSvcInfo = new FgSvcInfo(pid, uid, serviceTypes, packageName, processName);
            FgSvcInfo oldFgSvcInfo = pidToFgSvc.get(Integer.valueOf(pid));
            if (oldFgSvcInfo != null && oldFgSvcInfo.svcTypes == curFgSvcInfo.svcTypes) {
                return;
            }
            if (oldFgSvcInfo == null) {
                fgUidChanged = true;
            }
            pidToFgSvc.put(Integer.valueOf(pid), curFgSvcInfo);
        } else {
            HashMap<Integer, FgSvcInfo> pidToFgSvc2 = this.mUidToFgSvc.get(Integer.valueOf(uid));
            if (pidToFgSvc2 == null) {
                return;
            }
            FgSvcInfo fgSvcInfo = pidToFgSvc2.remove(Integer.valueOf(pid));
            if (fgSvcInfo == null) {
                return;
            }
            if (pidToFgSvc2.isEmpty()) {
                fgUidChanged = true;
                this.mUidToFgSvc.remove(Integer.valueOf(uid));
            }
        }
        if (fgUidChanged) {
            notifyFgSvcEvent(uid, isFgSvc);
            notifyFgAppSvcChanged();
        }
    }

    static /* synthetic */ HashMap lambda$updateFgSvc$4(Integer k) {
        return new HashMap();
    }

    public void registerProcessCallback(ProcessStateCallback callback) {
        this.mProcessStateCallbacks.add(callback);
    }

    public void unregisterProcessCallback(ProcessStateCallback callback) {
        this.mProcessStateCallbacks.remove(callback);
    }

    private void notifyProcessCreated(final ProcessInfo processInfo) {
        this.mProcessStateCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda1
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ProcessStateWatcher.ProcessStateCallback processStateCallback = (ProcessStateWatcher.ProcessStateCallback) obj;
                processStateCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda13
                    @Override // java.lang.Runnable
                    public final void run() {
                        processStateCallback.onProcessCreated(processInfo);
                    }
                });
            }
        });
    }

    private void notifyProcessDied(final ProcessInfo processInfo) {
        this.mProcessStateCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda6
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ProcessStateWatcher.ProcessStateCallback processStateCallback = (ProcessStateWatcher.ProcessStateCallback) obj;
                processStateCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda15
                    @Override // java.lang.Runnable
                    public final void run() {
                        processStateCallback.onProcessDied(processInfo);
                    }
                });
            }
        });
    }

    private void notifyAppFirstProcessCreated(final int uid) {
        logd("notifyAppFirstProcessCreated, uid:" + uid);
        this.mProcessStateCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda14
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ProcessStateWatcher.ProcessStateCallback processStateCallback = (ProcessStateWatcher.ProcessStateCallback) obj;
                processStateCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda10
                    @Override // java.lang.Runnable
                    public final void run() {
                        processStateCallback.onAppFirstProcessCreated(i);
                    }
                });
            }
        });
    }

    private void notifyAppAllProcessDied(final int uid) {
        logd("notifyAppAllProcessDied, uid:" + uid);
        this.mProcessStateCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda17
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ProcessStateWatcher.ProcessStateCallback processStateCallback = (ProcessStateWatcher.ProcessStateCallback) obj;
                processStateCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda8
                    @Override // java.lang.Runnable
                    public final void run() {
                        processStateCallback.onAppAllProcessDied(i);
                    }
                });
            }
        });
    }

    private void notifyFgAppActChanged() {
        final Set<Integer> fgUidActs = this.mUidToFgAct.keySet();
        logd("notifyFgAppActChanged, fgUidActs:" + fgUidActs);
        this.mProcessStateCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda16
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ProcessStateWatcher.ProcessStateCallback processStateCallback = (ProcessStateWatcher.ProcessStateCallback) obj;
                processStateCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda12
                    @Override // java.lang.Runnable
                    public final void run() {
                        processStateCallback.onFgActChanged(set);
                    }
                });
            }
        });
    }

    private void notifyFgAppSvcChanged() {
        final Set<Integer> fgUidSvcs = this.mUidToFgSvc.keySet();
        logd("notifyFgAppSvcChanged, fgUidSvcs:" + fgUidSvcs);
        this.mProcessStateCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda19
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ProcessStateWatcher.ProcessStateCallback processStateCallback = (ProcessStateWatcher.ProcessStateCallback) obj;
                processStateCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda9
                    @Override // java.lang.Runnable
                    public final void run() {
                        processStateCallback.onFgSvcChanged(set);
                    }
                });
            }
        });
    }

    private void notifyFgActEvent(final int uid, final boolean fg) {
        logd("notifyFgActEvent, uid:" + uid + ", fg:" + fg);
        this.mProcessStateCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda5
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ProcessStateWatcher.ProcessStateCallback processStateCallback = (ProcessStateWatcher.ProcessStateCallback) obj;
                processStateCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda20
                    @Override // java.lang.Runnable
                    public final void run() {
                        processStateCallback.onFgActEvent(i, z);
                    }
                });
            }
        });
    }

    private void notifyFgSvcEvent(final int uid, final boolean fg) {
        logd("notifyFgSvcEvent, uid:" + uid + ", fg:" + fg);
        this.mProcessStateCallbacks.forEach(new Consumer() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda4
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ProcessStateWatcher.ProcessStateCallback processStateCallback = (ProcessStateWatcher.ProcessStateCallback) obj;
                processStateCallback.invokeFromExecutor(new Runnable() { // from class: com.android.server.net.watchlist.vivonetevolve.common.ProcessStateWatcher$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        processStateCallback.onFgSvcEvent(i, z);
                    }
                });
            }
        });
    }

    public static class ProcessStateCallback extends BaseCallbackWithExecutor {
        public ProcessStateCallback(Executor executor) {
            super(executor);
        }

        public void onFgActChanged(Set<Integer> fgUids) {
        }

        public void onFgSvcChanged(Set<Integer> fgUids) {
        }

        public void onAppFirstProcessCreated(int uid) {
        }

        public void onAppAllProcessDied(int uid) {
        }

        public void onFgActEvent(int uid, boolean fg) {
        }

        public void onFgSvcEvent(int uid, boolean fg) {
        }

        public void onProcessCreated(ProcessInfo processInfo) {
        }

        public void onProcessDied(ProcessInfo processInfo) {
        }
    }

    public static class ProcessInfo {
        final String packageName;
        final int pid;
        final String processName;
        final int uid;

        public ProcessInfo(int pid, int uid, String packageName, String processName) {
            this.pid = pid;
            this.uid = uid;
            this.packageName = packageName;
            this.processName = processName;
        }

        public int getPid() {
            return this.pid;
        }

        public int getUid() {
            return this.uid;
        }

        public String getPackageName() {
            return this.packageName;
        }

        public String getProcessName() {
            return this.processName;
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            ProcessInfo that = (ProcessInfo) o;
            if (this.pid == that.pid && this.uid == that.uid) {
                return true;
            }
            return false;
        }

        public int hashCode() {
            return Objects.hash(Integer.valueOf(this.pid), Integer.valueOf(this.uid));
        }

        public String toString() {
            return "ProcessInfo{pid=" + this.pid + ", uid=" + this.uid + ", packageName='" + this.packageName + "', processName='" + this.processName + "'}";
        }
    }

    public static class FgActInfo {
        final String packageName;
        final int pid;
        final String processName;
        final int uid;

        public FgActInfo(int pid, int uid, String packageName, String processName) {
            this.pid = pid;
            this.uid = uid;
            this.packageName = packageName;
            this.processName = processName;
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            FgActInfo fgActInfo = (FgActInfo) o;
            if (this.pid == fgActInfo.pid && this.uid == fgActInfo.uid) {
                return true;
            }
            return false;
        }

        public int hashCode() {
            return Objects.hash(Integer.valueOf(this.pid), Integer.valueOf(this.uid));
        }

        public String toString() {
            return "FgActInfo{pid=" + this.pid + ", uid=" + this.uid + ", packageName='" + this.packageName + "', processName='" + this.processName + "'}";
        }
    }

    public static class FgSvcInfo {
        final String packageName;
        final int pid;
        final String processName;
        final int svcTypes;
        final int uid;

        public FgSvcInfo(int pid, int uid, int svcTypes, String packageName, String processName) {
            this.pid = pid;
            this.uid = uid;
            this.svcTypes = svcTypes;
            this.packageName = packageName;
            this.processName = processName;
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            FgSvcInfo fgSvcInfo = (FgSvcInfo) o;
            if (this.pid == fgSvcInfo.pid && this.uid == fgSvcInfo.uid && this.svcTypes == fgSvcInfo.svcTypes) {
                return true;
            }
            return false;
        }

        public int hashCode() {
            return Objects.hash(Integer.valueOf(this.pid), Integer.valueOf(this.uid), Integer.valueOf(this.svcTypes));
        }

        public String toString() {
            return "FgSvcInfo{pid=" + this.pid + ", uid=" + this.uid + ", svcTypes=" + this.svcTypes + ", packageName='" + this.packageName + "', processName='" + this.processName + "'}";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void logd(String s) {
        VneLog.d(TAG, s);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void logw(String s) {
        VneLog.w(TAG, s);
    }

    private static void loge(String s) {
        VneLog.e(TAG, s);
    }
}
