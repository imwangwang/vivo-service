package com.vivo.services.aivirus;

import android.app.ActivityManagerNative;
import android.app.IVivoProcessObserver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.SystemClock;
import android.text.TextUtils;
import com.vivo.framework.aivirus.BehaviorEvent;
import com.vivo.framework.aivirus.VivoBehaviorEngListener;
import com.vivo.framework.aivirus.VivoBehaviorEngManager;
import com.vivo.services.qos.event.VBoostEventConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import vivo.app.aivirus.AbsVivoBehaviorEngManager;
import vivo.app.aivirus.BehaviorPolicy;
import vivo.app.aivirus.IAppBehaviorCallback;
import vivo.app.aivirus.IBehaviorExtraCallback;
import vivo.app.aivirus.IBehaviorPolicyCallback;
import vivo.app.aivirus.IVivoBehaviorEngService;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBehaviorEngService extends IVivoBehaviorEngService.Stub {
    private static final String ACTION_AI_VIRUS_DETECT = "android.intent.action.AI_VIRUS_DETECT";
    private static final int HANDLE_PROCESS_STARTED = 2;
    private static final int MSG_BEHAVIOR_EVENT_ADD = 0;
    private static final int MSG_EVENT_PROCESS_DIED = 1;
    private static final int NOTIFY_POLICY_CHANGED = 3;
    private static final int READY_TO_DETECT = 1;
    private static final String TAG = "VBEservice";
    private final RemoteCallbackList<IAppBehaviorCallback> mAppBehaviorCallbacks;
    private final RemoteCallbackList<IBehaviorExtraCallback> mBehaviorExtraCallbacks;
    private final BehaviorPolicy mBehaviorPolicy;
    private final RemoteCallbackList<IBehaviorPolicyCallback> mBehaviorPolicyCallbacks;
    private Bundle mBundle;
    private Context mContext;
    private HandlerThread mHandlerThread;
    private final HashMap<String, Integer> mPkgCache;
    private IVivoProcessObserver mProcessObserver;
    private ServiceBehaviorThread mProcessorThread;
    private ServiceHandler mServiceHandler;
    private VivoBehaviorEngManager mVBEManager;
    private VivoBehaviorEngListener vivoBehaviorEngListener;
    public static VivoBehaviorEngService sInstance = null;
    public static String mTargetPackage = "com.iqoo.secure";
    private static boolean isInit = false;

    private VivoBehaviorEngService(Context context) {
        this.mBehaviorPolicy = new BehaviorPolicy();
        this.mAppBehaviorCallbacks = new RemoteCallbackList<>();
        this.mBehaviorPolicyCallbacks = new RemoteCallbackList<>();
        this.mBehaviorExtraCallbacks = new RemoteCallbackList<>();
        this.mPkgCache = new HashMap<>();
        this.mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.aivirus.VivoBehaviorEngService.2
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
                if (packageName != null && packageName.equals(processName)) {
                    VivoBehaviorEngService.this.sendDiedSignal(uid);
                }
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
                if (VivoBehaviorEngService.this.mBehaviorPolicy.shouldUidMonitor(uid) && !TextUtils.isEmpty(packageName) && packageName.equals(processName)) {
                    Bundle bundle = new Bundle();
                    bundle.putInt("uid", uid);
                    bundle.putString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, packageName);
                    Message message = Message.obtain();
                    message.what = 2;
                    message.setData(bundle);
                    VivoBehaviorEngService.this.mServiceHandler.sendMessage(message);
                }
            }
        };
        this.mContext = context;
        this.mHandlerThread = new HandlerThread(TAG);
        this.mHandlerThread.start();
        this.vivoBehaviorEngListener = new VivoBehaviorEngListener() { // from class: com.vivo.services.aivirus.VivoBehaviorEngService.1
            public void onNewAction(String packageName, ArrayList<Integer> data) {
                VivoBehaviorEngService.this.readyToDetect(packageName, data);
            }
        };
    }

    public VivoBehaviorEngService() {
        this.mBehaviorPolicy = new BehaviorPolicy();
        this.mAppBehaviorCallbacks = new RemoteCallbackList<>();
        this.mBehaviorPolicyCallbacks = new RemoteCallbackList<>();
        this.mBehaviorExtraCallbacks = new RemoteCallbackList<>();
        this.mPkgCache = new HashMap<>();
        this.mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.aivirus.VivoBehaviorEngService.2
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
                if (packageName != null && packageName.equals(processName)) {
                    VivoBehaviorEngService.this.sendDiedSignal(uid);
                }
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
                if (VivoBehaviorEngService.this.mBehaviorPolicy.shouldUidMonitor(uid) && !TextUtils.isEmpty(packageName) && packageName.equals(processName)) {
                    Bundle bundle = new Bundle();
                    bundle.putInt("uid", uid);
                    bundle.putString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME, packageName);
                    Message message = Message.obtain();
                    message.what = 2;
                    message.setData(bundle);
                    VivoBehaviorEngService.this.mServiceHandler.sendMessage(message);
                }
            }
        };
    }

    public static synchronized VivoBehaviorEngService getInstance(Context context) {
        VSlog.i(TAG, "VBEservice start");
        if (sInstance == null) {
            sInstance = new VivoBehaviorEngService(context);
        }
        return sInstance;
    }

    private final class ServiceHandler extends Handler {
        public ServiceHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    if (msg.obj != null) {
                        Intent intent = new Intent();
                        intent.setAction(VivoBehaviorEngService.ACTION_AI_VIRUS_DETECT);
                        intent.putExtras((Bundle) msg.obj);
                        intent.setPackage(VivoBehaviorEngService.mTargetPackage);
                        VivoBehaviorEngService.this.mContext.sendBroadcast(intent);
                        break;
                    }
                    break;
                case 2:
                    Bundle bundle = msg.getData();
                    if (bundle != null) {
                        int uid = bundle.getInt("uid");
                        String packageName = bundle.getString(VBoostEventConstants.BUNDLE_KEY_PACKAGE_NAME);
                        VivoBehaviorEngService.this.handleProcessCreated(uid, packageName);
                        break;
                    }
                    break;
                case 3:
                    VivoBehaviorEngService.this.notifyBehaviorPolicyChanged();
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void readyToDetect(String packageName, ArrayList<Integer> data) {
        Bundle bundle = new Bundle();
        bundle.putString("pkgname", packageName);
        bundle.putIntegerArrayList("actionIDs", data);
        Message msg = new Message();
        msg.what = 1;
        msg.obj = bundle;
        if (this.mServiceHandler != null) {
            this.mServiceHandler.sendMessage(msg);
        }
    }

    public boolean initBVE(Bundle bundle) throws RemoteException {
        try {
            VSlog.d(TAG, "initBVE");
            if (!isSystemApp(this.mContext, Binder.getCallingUid())) {
                return false;
            }
            if (isInit) {
                return true;
            }
            this.mVBEManager = VivoBehaviorEngManager.getInstance(this);
            this.mVBEManager.initVBEManager(bundle);
            this.mServiceHandler = new ServiceHandler(this.mHandlerThread.getLooper());
            this.mVBEManager.setOnBVEListener(this.vivoBehaviorEngListener);
            isInit = true;
            return true;
        } catch (Exception e) {
            VSlog.e(TAG, "initBVE Exception:" + e.toString());
            return false;
        }
    }

    public boolean disableVBE() throws RemoteException {
        try {
            if (!isSystemApp(this.mContext, Binder.getCallingUid())) {
                return false;
            }
            if (this.mVBEManager == null) {
                this.mVBEManager = VivoBehaviorEngManager.getInstance(this);
            }
            this.mVBEManager.disableVBEManager();
            VSlog.i(TAG, "mVBEManager disabled");
            isInit = false;
            return true;
        } catch (Exception e) {
            VSlog.e(TAG, "disableVBE Exception:" + e.toString());
            return false;
        }
    }

    public void addFilterPkg(String pkgname) throws RemoteException, SecurityException {
        try {
            if (!isSystemApp(this.mContext, Binder.getCallingUid())) {
                throw new SecurityException("the user id has not the VBE permission");
            }
            if (pkgname == null || this.mVBEManager == null) {
                return;
            }
            this.mVBEManager.addFilterPkg(pkgname);
        } catch (Exception e) {
            VSlog.e(TAG, "addFilterPkg Exception:" + e.toString());
        }
    }

    public void delFilterPkg(String pkgname) throws RemoteException, SecurityException {
        try {
            if (!isSystemApp(this.mContext, Binder.getCallingUid())) {
                throw new SecurityException("the user id has not the VBE permission");
            }
            if (pkgname == null || this.mVBEManager == null) {
                return;
            }
            this.mVBEManager.delFilterPkg(pkgname);
        } catch (Exception e) {
            VSlog.e(TAG, "delFilterPkg Exception:" + e.toString());
        }
    }

    private boolean isSystemApp(Context context, int uid) throws PackageManager.NameNotFoundException {
        if (uid < 10000) {
            return true;
        }
        PackageManager pm = context.getPackageManager();
        String[] packagesForUid = this.mContext.getPackageManager().getPackagesForUid(uid);
        int length = packagesForUid.length;
        for (int i = 0; i < length; i++) {
            String pkgName = packagesForUid[i];
            try {
                ApplicationInfo appInfo = pm.getApplicationInfo(pkgName, 0);
                if ((appInfo.flags & 1) == 0) {
                    return (appInfo.flags & 128) != 0;
                }
                return true;
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.e(TAG, "isSystemApp e" + e);
            }
        }
        return false;
    }

    public String getFilterPkg() throws RemoteException, SecurityException {
        if (!isSystemApp(this.mContext, Binder.getCallingUid())) {
            throw new SecurityException("the user id has not the VBE permission");
        }
        if (this.mVBEManager == null) {
            return null;
        }
        return this.mVBEManager.getFilterPkg();
    }

    public void notifyAction(String CallingApp, int uid, int actionId) throws RemoteException {
        if (this.mVBEManager != null) {
            this.mVBEManager.handleAction(CallingApp, uid, actionId);
        }
    }

    public void initCollector(Bundle bundle) throws RemoteException {
        destroyCollector();
        this.mBundle = bundle;
        this.mBehaviorPolicy.init(bundle);
        this.mProcessorThread = new ServiceBehaviorThread(this, this.mBehaviorPolicy);
        this.mProcessorThread.start();
        try {
            ActivityManagerNative.getDefault().registerVivoProcessObserver(this.mProcessObserver, 12);
        } catch (Exception exception) {
            VSlog.e(TAG, "registerVivoProcessObserver exception:" + exception);
        }
        notifyBehaviorPolicyChanged();
        notifyBehaviorExtraChanged();
    }

    public synchronized void destroyCollector() throws RemoteException {
        try {
            this.mBehaviorPolicy.release();
            if (this.mProcessorThread != null) {
                this.mProcessorThread.finish();
            }
            ActivityManagerNative.getDefault().unregisterVivoProcessObserver(this.mProcessObserver);
            this.mBundle = null;
            notifyBehaviorExtraChanged();
        } catch (Exception exception) {
            VSlog.e(TAG, "registerVivoProcessObserver exception:" + exception);
        }
    }

    public synchronized void addMonitoredUid(int uid) throws RemoteException {
        this.mBehaviorPolicy.addMonitoredUid(uid);
        notifyBehaviorExtraChanged();
    }

    public synchronized void removeMonitoredUid(int uid) throws RemoteException {
        this.mBehaviorPolicy.removeMonitoredUid(uid);
        notifyBehaviorExtraChanged();
    }

    public BehaviorPolicy getBehaviorPolicy(boolean isApp) {
        if (!isApp) {
            return this.mBehaviorPolicy;
        }
        return this.mBehaviorPolicy.copy(Binder.getCallingUid());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyAppBehavior(Bundle bundle) {
        int count = this.mAppBehaviorCallbacks.beginBroadcast();
        while (count > 0) {
            count--;
            try {
                IAppBehaviorCallback appBehaviorCallback = this.mAppBehaviorCallbacks.getBroadcastItem(count);
                appBehaviorCallback.onAppBehavior(bundle);
            } catch (Exception e) {
                VSlog.e(TAG, "notifyAppBehavior exception:" + e.getMessage());
            }
        }
        this.mAppBehaviorCallbacks.finishBroadcast();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyRealtimeEvent(int uid, int action, Bundle bundle) {
        int count = this.mAppBehaviorCallbacks.beginBroadcast();
        while (count > 0) {
            count--;
            try {
                IAppBehaviorCallback appBehaviorCallback = this.mAppBehaviorCallbacks.getBroadcastItem(count);
                appBehaviorCallback.onAppBehaviorRealtime(uid, action, bundle);
            } catch (Exception e) {
                VSlog.e(TAG, "notifyMpOpenFrequently exception:" + e.getMessage());
            }
        }
        this.mAppBehaviorCallbacks.finishBroadcast();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleProcessCreated(int uid, String packageName) {
        synchronized (this.mPkgCache) {
            Integer uidCache = this.mPkgCache.get(packageName);
            if (uidCache == null || uid != uidCache.intValue()) {
                this.mPkgCache.put(packageName, Integer.valueOf(uid));
            }
        }
        this.mBehaviorPolicy.addBehaviorMonitor(uid);
        if (!this.mServiceHandler.hasMessages(3)) {
            Message message = Message.obtain();
            message.what = 3;
            this.mServiceHandler.sendMessage(message);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyBehaviorPolicyChanged() {
        synchronized (this.mBehaviorPolicyCallbacks) {
            int count = this.mBehaviorPolicyCallbacks.beginBroadcast();
            while (count > 0) {
                count--;
                try {
                    IBehaviorPolicyCallback behaviorPolicyCallback = this.mBehaviorPolicyCallbacks.getBroadcastItem(count);
                    behaviorPolicyCallback.onPolicyChanged(this.mBehaviorPolicy);
                } catch (Exception e) {
                    VSlog.e(TAG, "notifyBehaviorPolicyChanged error:" + e.getMessage());
                }
            }
            this.mBehaviorPolicyCallbacks.finishBroadcast();
        }
    }

    private void notifyBehaviorExtraChanged() {
        synchronized (this.mBehaviorExtraCallbacks) {
            int count = this.mBehaviorExtraCallbacks.beginBroadcast();
            while (count > 0) {
                count--;
                try {
                    IBehaviorExtraCallback behaviorExtraCallback = this.mBehaviorExtraCallbacks.getBroadcastItem(count);
                    behaviorExtraCallback.onExtraChanged(this.mBundle);
                } catch (Exception e) {
                    VSlog.e(TAG, "notifyBehaviorExtraChanged error:" + e.getMessage());
                }
            }
            this.mBehaviorExtraCallbacks.finishBroadcast();
        }
    }

    public void sendBehavior(int uid, int action) {
        sendBehaviorInner(null, uid, action, null);
    }

    public void sendBehaviorRealtime(int uid, int action, Bundle bundle) {
        sendBehaviorInner(null, uid, action, bundle);
    }

    public void sendBehaviorRealtimeForPkg(String packageName, int action, Bundle bundle) {
        sendBehaviorInner(packageName, -1, action, bundle);
    }

    private void sendBehaviorInner(String packageName, int uid, int action, Bundle bundle) {
        try {
            if (this.mProcessorThread != null && this.mProcessorThread.isActive()) {
                if (AbsVivoBehaviorEngManager.isRealtimeAction(action) || this.mBehaviorPolicy.isBehaviorsValid(uid)) {
                    Message message = Message.obtain();
                    message.what = 0;
                    message.obj = new BehaviorEvent(packageName, uid, action, bundle);
                    this.mProcessorThread.sendMessage(message);
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "sendBehavior e" + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendDiedSignal(int uid) {
        try {
            if (this.mProcessorThread != null && this.mProcessorThread.isActive()) {
                Message message = Message.obtain();
                message.what = 1;
                message.arg1 = uid;
                this.mProcessorThread.sendMessage(message);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "sendBehavior e" + e);
        }
    }

    public void registerAppBehaviorCallback(IAppBehaviorCallback appBehaviorCallback) throws RemoteException {
        this.mAppBehaviorCallbacks.register(appBehaviorCallback);
    }

    public void unregisterAppBehaviorCallback(IAppBehaviorCallback appBehaviorCallback) {
        this.mAppBehaviorCallbacks.unregister(appBehaviorCallback);
    }

    public void registerBehaviorPolicyChangedCallBack(IBehaviorPolicyCallback behaviorPolicyCallback) {
        if (!isSystemApp(this.mContext, Binder.getCallingUid())) {
            throw new SecurityException("the user id has not the VBE permission");
        }
        this.mBehaviorPolicyCallbacks.register(behaviorPolicyCallback);
    }

    public void unregisterBehaviorPolicyChangedCallBack(IBehaviorPolicyCallback behaviorPolicyCallback) {
        this.mBehaviorPolicyCallbacks.unregister(behaviorPolicyCallback);
    }

    public Bundle getBehaviorExtra() {
        if (!isSystemApp(this.mContext, Binder.getCallingUid())) {
            throw new SecurityException("the user id has not the VBE permission");
        }
        return this.mBundle;
    }

    public void registerBehaviorExtraChangedCallBack(IBehaviorExtraCallback behaviorExtraCallback) {
        if (!isSystemApp(this.mContext, Binder.getCallingUid())) {
            throw new SecurityException("the user id has not the VBE permission");
        }
        this.mBehaviorExtraCallbacks.register(behaviorExtraCallback);
    }

    public void unregisterBehaviorExtraChangedCallBack(IBehaviorExtraCallback behaviorExtraCallback) {
        this.mBehaviorExtraCallbacks.unregister(behaviorExtraCallback);
    }

    static class ServiceBehaviorThread extends Thread {
        private static final int MAX_TRY_COUNT = 3;
        private static final int QUEUE_MAX = 64;
        private static final String TAG = "ProcessThread";
        private final HashMap<Integer, List<Integer>> mBehaviorMap;
        private final BehaviorPolicy mBehaviorPolicy;
        private final BlockingQueue<Message> mBehaviorQueue;
        private boolean mIsActive;
        private long mLastWrapTime;
        private final VivoBehaviorEngService mService;
        private int mTryCount;

        public ServiceBehaviorThread(VivoBehaviorEngService service, BehaviorPolicy behaviorPolicy) {
            super("VBE-behavior-service");
            this.mBehaviorMap = new HashMap<>();
            this.mBehaviorQueue = new LinkedBlockingQueue(64);
            this.mTryCount = 0;
            this.mIsActive = true;
            this.mService = service;
            this.mBehaviorPolicy = behaviorPolicy;
        }

        public void finish() {
            this.mIsActive = false;
            interrupt();
        }

        public void sendMessage(Message message) {
            try {
                this.mBehaviorQueue.offer(message);
            } catch (Exception e) {
                VSlog.e(TAG, "sendMessage e" + e);
            }
        }

        public boolean isActive() {
            return this.mIsActive;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() throws InterruptedException, PackageManager.NameNotFoundException {
            Integer uid;
            while (this.mIsActive) {
                try {
                    Message message = this.mBehaviorQueue.take();
                    if (message.what != 0) {
                        if (message.what == 1) {
                            long now = SystemClock.elapsedRealtime();
                            int uid2 = message.arg1;
                            int timeStatus = this.mBehaviorPolicy.getTimeStatus(now, uid2);
                            if (timeStatus == 0) {
                                this.mBehaviorPolicy.clearUid(uid2);
                                this.mBehaviorMap.remove(Integer.valueOf(uid2));
                            }
                            if (now - this.mLastWrapTime > this.mBehaviorPolicy.getWrapTime()) {
                                List<Integer> readyList = this.mBehaviorPolicy.getReadyList();
                                wrapBehaviors(readyList);
                                this.mLastWrapTime = now;
                            } else if (timeStatus == 1) {
                                this.mBehaviorPolicy.clearUid(uid2);
                                wrapBehaviors(List.of(Integer.valueOf(uid2)));
                            }
                        }
                    } else {
                        Object obj = message.obj;
                        if (obj instanceof BehaviorEvent) {
                            BehaviorEvent event = (BehaviorEvent) obj;
                            if (AbsVivoBehaviorEngManager.isRealtimeAction(event.getAction())) {
                                String packageName = event.getPackageName();
                                if (!TextUtils.isEmpty(packageName)) {
                                    synchronized (this.mService.mPkgCache) {
                                        uid = (Integer) this.mService.mPkgCache.get(packageName);
                                    }
                                    if (uid == null) {
                                        try {
                                            ApplicationInfo applicationInfo = this.mService.mContext.getPackageManager().getApplicationInfo(packageName, 0);
                                            uid = Integer.valueOf(applicationInfo.uid);
                                        } catch (Exception e) {
                                        }
                                    }
                                    if (uid != null) {
                                        this.mService.notifyRealtimeEvent(uid.intValue(), event.getAction(), event.getBundle());
                                    }
                                } else {
                                    this.mService.notifyRealtimeEvent(event.getUid(), event.getAction(), event.getBundle());
                                }
                            } else {
                                addToBehaviorList(event);
                            }
                        }
                    }
                    this.mTryCount = 0;
                } catch (Exception e2) {
                    VSlog.e(TAG, "take from behavior queue failed", e2);
                    if (this.mTryCount >= 3) {
                        break;
                    } else {
                        this.mTryCount++;
                    }
                }
            }
            this.mBehaviorMap.clear();
        }

        private void addToBehaviorList(BehaviorEvent event) {
            if (this.mIsActive && this.mBehaviorPolicy.isBehaviorsValid(event.getUid())) {
                List<Integer> actions = this.mBehaviorMap.get(Integer.valueOf(event.getUid()));
                if (actions == null) {
                    actions = new ArrayList();
                    this.mBehaviorMap.put(Integer.valueOf(event.getUid()), actions);
                }
                if (actions.size() > 0 && this.mBehaviorPolicy.isFirstBehaviors(event.getUid())) {
                    actions.clear();
                }
                actions.add(Integer.valueOf(event.getAction()));
                boolean isReady = this.mBehaviorPolicy.reduceCount(event.getUid());
                if (isReady) {
                    this.mBehaviorPolicy.clearUid(event.getUid());
                    wrapBehaviors(List.of(Integer.valueOf(event.getUid())));
                }
            }
        }

        private void wrapBehaviors(List<Integer> readyList) {
            if (this.mIsActive && readyList != null && readyList.size() > 0) {
                for (Integer readyAppUid : readyList) {
                    List<Integer> actions = this.mBehaviorMap.get(readyAppUid);
                    if (actions == null) {
                        actions = new ArrayList();
                    }
                    int len = actions.size();
                    if (len < this.mBehaviorPolicy.getOnceCount()) {
                        for (int i = 0; i < this.mBehaviorPolicy.getOnceCount() - len; i++) {
                            actions.add(0);
                        }
                    }
                    int i2 = actions.size();
                    if (i2 > this.mBehaviorPolicy.getOnceCount()) {
                        actions = actions.subList(0, this.mBehaviorPolicy.getOnceCount());
                    }
                    int[] actionArr = new int[actions.size()];
                    for (int i3 = 0; i3 < actions.size(); i3++) {
                        actionArr[i3] = actions.get(i3).intValue();
                    }
                    int reportedNum = this.mBehaviorPolicy.getReportedNum(readyAppUid.intValue());
                    if (reportedNum >= 0) {
                        this.mBehaviorPolicy.reportedUid(readyAppUid.intValue(), reportedNum + 1);
                    }
                    this.mBehaviorMap.remove(readyAppUid);
                    Bundle bundle = new Bundle();
                    bundle.putInt("uid", readyAppUid.intValue());
                    bundle.putInt("report_num", reportedNum + 1);
                    bundle.putIntArray("actions", actionArr);
                    this.mService.notifyAppBehavior(bundle);
                }
            }
        }
    }
}
