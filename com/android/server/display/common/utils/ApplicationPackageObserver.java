package com.android.server.display.common.utils;

import android.app.ActivityManager;
import android.app.ActivityManagerNative;
import android.app.ActivityTaskManager;
import android.app.IActivityManager;
import android.app.IActivityTaskManager;
import android.app.IVivoProcessObserver;
import android.app.TaskStackListener;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.PowerManager;
import android.os.RemoteException;
import android.provider.Settings;
import com.android.server.display.common.callback.PackageActivityListener;
import com.android.server.display.common.callback.ProcessStateListener;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSConstants;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import vivo.accessibilityenhance.IActivityObserverCompat;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ApplicationPackageObserver {
    public static final int ACTIVITY_PAUSED = 0;
    public static final int ACTIVITY_RESUMED = 1;
    private static final int CUR_ENTER_SPLIT_MODE = 1;
    private static final int CUR_EXIT_SPLIT_MODE = 0;
    private static final int MSG_ACTIVITY_CHANGED = 4;
    private static final int MSG_FOREGROUND_APP_CHANGED = 3;
    private static final int MSG_FREE_FORM_MODE_CHANGED = 2;
    private static final int MSG_MAX_NUM = 6;
    private static final int MSG_SLIT_MODE_CHANGED = 1;
    private static final int MSG_TASK_CHANGED = 5;
    private static final int MSG_TASK_DELAY_TIME = 1500;
    private static final int MSG_WINDOWS_FOCUS_CHANGED = 0;
    static final String TAG = "DisplayEnhanceAppPackageObserver";
    private static final String VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING = "smartmultiwindow_freeform";
    private static final String VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING = "in_multi_window";
    private IActivityTaskManager mActivityTaskManager;
    private HandlerThread mApplicationPackageObserverThread;
    private Context mContext;
    private String mCurForegroundActivityName;
    private String mForegroundAppActivityObserver;
    private Handler mHandler;
    private String mPrimaryActivityName;
    private String mSecondaryActivityName;
    private static boolean DBG = LcmProperty.getBoolean(LcmProperty.DISPLAY_ENHANCE_DEBUG);
    private static volatile ApplicationPackageObserver mAppObserver = null;
    private boolean mIsMultWindow = false;
    private ContentResolver mContentResolver = null;
    private volatile String mCurForegroundAppPackageName = "unknown";
    private final ArrayList<PackageActivityListener> mListeners = new ArrayList<>();
    private final ArrayList<ProcessStateListener> mProcessStateListeners = new ArrayList<>();
    private List<String> mAppSwitchAtOnceList = new ArrayList(Arrays.asList("com.vivo.demovideo.store", "com.vivo.demovideo"));
    private List<String> mLauncherList = new ArrayList(Arrays.asList("com.bbk.launcher2", "com.android.launcher3", QoSConstants.PKG_FLIP_LAUNCHER));
    private Method[] mDeclaredMethods = null;
    private ContentObserver mContentObserver = null;
    private boolean mInSplitMode = false;
    private boolean mInFreeFormMode = false;
    private IVivoProcessObserver mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.display.common.utils.ApplicationPackageObserver.2
        public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
            PowerManager powerManager = (PowerManager) ApplicationPackageObserver.this.mContext.getSystemService("power");
            boolean isScreenOn = powerManager.isInteractive();
            VSlog.d(ApplicationPackageObserver.TAG, "onForegroundActivitiesChanged: pid=" + pid + ", uid=" + uid + ", isScreenOn = " + isScreenOn + ", foregroundActivities=" + foregroundActivities + ", name=" + packageName);
            if (ApplicationPackageObserver.this != null) {
                if (isScreenOn && foregroundActivities) {
                    if (ApplicationPackageObserver.this.isLauncher(packageName) || ApplicationPackageObserver.this.mAppSwitchAtOnceList.contains(packageName)) {
                        ApplicationPackageObserver.this.updateForegroundApp("MSG_ACTIVITY_CHANGED", 4, 0);
                        return;
                    }
                    return;
                }
                if (isScreenOn && !foregroundActivities && ApplicationPackageObserver.this.mForegroundAppActivityObserver != null) {
                    ApplicationPackageObserver.this.updateForegroundApp("MSG_ACTIVITY_CHANGED", 4, 0);
                }
            }
        }

        public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
        }

        public void onProcessDied(int pid, int uid, String packageName, String processName) {
            if (ApplicationPackageObserver.DBG) {
                VSlog.d(ApplicationPackageObserver.TAG, "onProcessDied pid=" + pid + ", uid=" + uid + ", packageName=" + packageName + ", processName=" + processName);
            }
            synchronized (ApplicationPackageObserver.this.mProcessStateListeners) {
                for (int i = ApplicationPackageObserver.this.mProcessStateListeners.size() - 1; i >= 0; i--) {
                    ProcessStateListener listener = (ProcessStateListener) ApplicationPackageObserver.this.mProcessStateListeners.get(i);
                    listener.onProcessDied(packageName, processName);
                }
            }
        }

        public void onProcessCreated(int pid, int uid, String packageName, String processName) {
        }
    };
    IActivityObserverCompat mActivityObserver = new IActivityObserverCompat.Stub() { // from class: com.android.server.display.common.utils.ApplicationPackageObserver.3
        public void activityResumed(int pid, int uid, ComponentName componentName) throws RemoteException {
            long j = (pid * 100000) + uid;
            if (componentName != null) {
                String resumedActivityName = componentName.getClassName();
                String packageName = componentName.getPackageName();
                VSlog.d(ApplicationPackageObserver.TAG, "activityResumed: pid=" + pid + ", uid=" + uid + ", resumedActivityName=" + resumedActivityName + ", package name " + packageName);
                if (ApplicationPackageObserver.this != null) {
                    ApplicationPackageObserver.this.foregroundActivityUpdate(resumedActivityName, 1);
                }
            }
        }

        public void activityPaused(int pid, int uid, ComponentName componentName) throws RemoteException {
            long j = (pid * 100000) + uid;
            if (componentName != null) {
                String pausedActivityName = componentName.getClassName();
                if (ApplicationPackageObserver.DBG) {
                    VSlog.d(ApplicationPackageObserver.TAG, "activityPaused: pid=" + pid + ", uid=" + uid + ", pausedActivityName=" + pausedActivityName);
                }
                if (ApplicationPackageObserver.this != null) {
                    ApplicationPackageObserver.this.foregroundActivityUpdate(pausedActivityName, 0);
                }
            }
        }
    };

    private ApplicationPackageObserver(Context context) {
        this.mContext = context;
        startThread();
        this.mActivityTaskManager = ActivityTaskManager.getService();
        registerForegroundAppUpdater();
        registerProcessObserver();
        lambda$registerActivityObserver$0(context);
        registerVivoWindowFocusListener();
        registerSplitScreenModeObserver();
    }

    public static ApplicationPackageObserver getInstance(Context context) {
        if (mAppObserver == null) {
            synchronized (ApplicationPackageObserver.class) {
                if (mAppObserver == null) {
                    mAppObserver = new ApplicationPackageObserver(context);
                }
            }
        }
        return mAppObserver;
    }

    private void startThread() {
        this.mApplicationPackageObserverThread = new HandlerThread(TAG);
        if (this.mApplicationPackageObserverThread != null) {
            this.mApplicationPackageObserverThread.start();
            this.mHandler = new ApplicationPackageObserverHandler(this.mApplicationPackageObserverThread.getLooper());
        }
    }

    private void stopThread() {
        if (this.mApplicationPackageObserverThread != null) {
            this.mApplicationPackageObserverThread.quitSafely();
            try {
                this.mApplicationPackageObserverThread.join();
            } catch (InterruptedException e) {
                VSlog.e(TAG, "InterruptedException:", e);
            }
            this.mApplicationPackageObserverThread = null;
        }
    }

    public void registerListener(PackageActivityListener listener) {
        synchronized (this.mListeners) {
            if (!this.mListeners.contains(listener)) {
                this.mListeners.add(listener);
                VSlog.d(TAG, "registerListener:  " + listener);
            }
        }
    }

    public void unregisterListener(PackageActivityListener listener) {
        synchronized (this.mListeners) {
            if (this.mListeners.contains(listener)) {
                this.mListeners.remove(listener);
                VSlog.d(TAG, "unregisterListener:  " + listener);
            }
        }
    }

    public void registerProcessStateListener(ProcessStateListener listener) {
        synchronized (this.mProcessStateListeners) {
            if (!this.mProcessStateListeners.contains(listener)) {
                this.mProcessStateListeners.add(listener);
                VSlog.d(TAG, "registerProcessStateListener:  " + listener);
            }
        }
    }

    public void unregisterProcessStateListener(ProcessStateListener listener) {
        synchronized (this.mProcessStateListeners) {
            if (this.mProcessStateListeners.contains(listener)) {
                this.mProcessStateListeners.remove(listener);
                VSlog.d(TAG, "unregisterProcessStateListener:  " + listener);
            }
        }
    }

    private void setForegroundAppPackageName(String packageName) {
        this.mCurForegroundAppPackageName = packageName;
    }

    public String getForegroundAppPackageName() {
        return this.mCurForegroundAppPackageName;
    }

    public String getForegroundActivityName() {
        return this.mCurForegroundActivityName;
    }

    public String getForegroundAppActivityObserver() {
        return this.mForegroundAppActivityObserver;
    }

    public boolean isLauncher(String packageName) {
        if (this.mLauncherList.contains(packageName)) {
            return true;
        }
        return false;
    }

    private void registerVivoWindowFocusListener() {
        VSlog.d(TAG, "start registerVivoWindowFocusListener...");
    }

    private Object executeReflectMethod(Object obj, String methodName, Object... params) {
        if (obj == null) {
            VSlog.e(TAG, "Reflect method:" + methodName + " fail, obj is null.");
            return null;
        }
        Method targetMethod = null;
        try {
            Class className = obj.getClass();
            if (className != null) {
                if (this.mDeclaredMethods == null) {
                    this.mDeclaredMethods = className.getDeclaredMethods();
                }
                Method[] methodArr = this.mDeclaredMethods;
                int length = methodArr.length;
                int i = 0;
                while (true) {
                    if (i < length) {
                        Method method = methodArr[i];
                        if (method == null || !method.getName().equals(methodName) || method.getParameterCount() != params.length) {
                            i++;
                        } else {
                            targetMethod = method;
                            break;
                        }
                    } else {
                        break;
                    }
                }
            }
        } catch (Exception e) {
            VSlog.e(TAG, "Reflect method:" + methodName + " fail." + e);
        }
        if (targetMethod == null) {
            VSlog.e(TAG, "Reflect method:" + methodName + " fail." + new NoSuchMethodException());
            VSlog.e(TAG, "Reflect method:" + methodName + " fail, return null.");
            return null;
        }
        return targetMethod.invoke(obj, params);
    }

    private void registerSplitScreenModeObserver() {
        VSlog.d(TAG, "Get observer for multi windows mode event.");
        ContentResolver cr = this.mContext.getContentResolver();
        this.mContentObserver = new ContentObserver(null) { // from class: com.android.server.display.common.utils.ApplicationPackageObserver.1
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Removed duplicated region for block: B:16:0x002d  */
            @Override // android.database.ContentObserver
            /*
                Code decompiled incorrectly, please refer to instructions dump.
                To view partially-correct code enable 'Show inconsistent code' option in preferences
            */
            public void onChange(boolean r8, android.net.Uri r9) {
                /*
                    r7 = this;
                    super.onChange(r8, r9)
                    if (r9 != 0) goto L7
                    r0 = 0
                    goto Lb
                L7:
                    java.lang.String r0 = r9.getLastPathSegment()
                Lb:
                    if (r0 == 0) goto L6b
                    int r1 = r0.hashCode()
                    java.lang.String r2 = "in_multi_window"
                    java.lang.String r3 = "smartmultiwindow_freeform"
                    r4 = 0
                    r5 = 1
                    switch(r1) {
                        case -1277978225: goto L25;
                        case 166265488: goto L1d;
                        default: goto L1c;
                    }
                L1c:
                    goto L2d
                L1d:
                    boolean r1 = r0.equals(r2)
                    if (r1 == 0) goto L1c
                    r1 = r4
                    goto L2e
                L25:
                    boolean r1 = r0.equals(r3)
                    if (r1 == 0) goto L1c
                    r1 = r5
                    goto L2e
                L2d:
                    r1 = -1
                L2e:
                    r6 = -2
                    switch(r1) {
                        case 0: goto L4f;
                        case 1: goto L33;
                        default: goto L32;
                    }
                L32:
                    goto L6b
                L33:
                    com.android.server.display.common.utils.ApplicationPackageObserver r1 = com.android.server.display.common.utils.ApplicationPackageObserver.this
                    com.android.server.display.common.utils.ApplicationPackageObserver r2 = com.android.server.display.common.utils.ApplicationPackageObserver.this
                    android.content.Context r2 = com.android.server.display.common.utils.ApplicationPackageObserver.m1620$$Nest$fgetmContext(r2)
                    android.content.ContentResolver r2 = r2.getContentResolver()
                    int r2 = android.provider.Settings.System.getIntForUser(r2, r3, r4, r6)
                    if (r5 != r2) goto L46
                    r4 = r5
                L46:
                    com.android.server.display.common.utils.ApplicationPackageObserver.m1623$$Nest$fputmInFreeFormMode(r1, r4)
                    com.android.server.display.common.utils.ApplicationPackageObserver r1 = com.android.server.display.common.utils.ApplicationPackageObserver.this
                    com.android.server.display.common.utils.ApplicationPackageObserver.m1627$$Nest$monSplitModeChanged(r1)
                    goto L6b
                L4f:
                    com.android.server.display.common.utils.ApplicationPackageObserver r1 = com.android.server.display.common.utils.ApplicationPackageObserver.this
                    com.android.server.display.common.utils.ApplicationPackageObserver r3 = com.android.server.display.common.utils.ApplicationPackageObserver.this
                    android.content.Context r3 = com.android.server.display.common.utils.ApplicationPackageObserver.m1620$$Nest$fgetmContext(r3)
                    android.content.ContentResolver r3 = r3.getContentResolver()
                    int r2 = android.provider.Settings.System.getIntForUser(r3, r2, r4, r6)
                    if (r5 != r2) goto L62
                    r4 = r5
                L62:
                    com.android.server.display.common.utils.ApplicationPackageObserver.m1624$$Nest$fputmInSplitMode(r1, r4)
                    com.android.server.display.common.utils.ApplicationPackageObserver r1 = com.android.server.display.common.utils.ApplicationPackageObserver.this
                    com.android.server.display.common.utils.ApplicationPackageObserver.m1627$$Nest$monSplitModeChanged(r1)
                L6b:
                    return
                */
                throw new UnsupportedOperationException("Method not decompiled: com.android.server.display.common.utils.ApplicationPackageObserver.AnonymousClass1.onChange(boolean, android.net.Uri):void");
            }
        };
        if (this.mContentObserver != null) {
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_SMART_MULTI_WINDOW_SPLIT_MODE_SETTING), false, this.mContentObserver, -2);
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_SMART_MULTI_WINDOW_FREEFORM_SETTING), false, this.mContentObserver, -2);
        }
    }

    class TaskStackListenerImpl extends TaskStackListener {
        TaskStackListenerImpl() {
        }

        public void onTaskStackChanged() throws RemoteException {
        }

        public void onActivityPinned(String packageName, int userId, int taskId, int stackId) throws RemoteException {
        }

        public void onActivityUnpinned() throws RemoteException {
        }
    }

    private void registerForegroundAppUpdater() {
        try {
            this.mActivityTaskManager.registerTaskStackListener(new TaskStackListenerImpl());
            updateForegroundApp("MSG_FOREGROUND_APP_CHANGED", 3, 0);
        } catch (RemoteException e) {
            VSlog.e(TAG, "Failed to register foreground app updater: " + e);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void foregroundActivityUpdate(String name, int activated) {
        synchronized (this.mListeners) {
            for (int i = this.mListeners.size() - 1; i >= 0; i--) {
                PackageActivityListener listener = this.mListeners.get(i);
                listener.onForegroundActivityChanged(name, activated);
            }
            if (activated == 1) {
                this.mCurForegroundActivityName = name;
            }
        }
    }

    private void foregroundAppUpdate(String name) {
        if (name == null || this.mCurForegroundAppPackageName.equals(name)) {
            return;
        }
        setForegroundAppPackageName(name);
        synchronized (this.mListeners) {
            for (int i = this.mListeners.size() - 1; i >= 0; i--) {
                PackageActivityListener listener = this.mListeners.get(i);
                listener.onForegroundPackageChanged(name);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onSplitModeChanged() {
        this.mIsMultWindow = this.mInSplitMode || this.mInFreeFormMode;
        VSlog.d(TAG, "onSplitModeChanged " + this.mIsMultWindow + ", split mode state " + this.mInSplitMode + ", free form state " + this.mInFreeFormMode);
        synchronized (this.mListeners) {
            for (int i = this.mListeners.size() - 1; i >= 0; i--) {
                PackageActivityListener listener = this.mListeners.get(i);
                listener.onSplitModeChanged(this.mIsMultWindow);
            }
        }
        updateForegroundApp("MSG_SLIT_MODE_CHANGED", 1, 0);
    }

    public boolean isActivityInSplitMode(String name) {
        VSlog.d(TAG, "isActivityInSplitMode" + name);
        return false;
    }

    public boolean isMultWindow() {
        return this.mIsMultWindow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateForegroundApp(String name, int what, int delayTime) {
        processMsg(name, what, delayTime);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleUpdateForegroundApp() {
        try {
            ActivityTaskManager.RootTaskInfo info = this.mActivityTaskManager.getFocusedRootTaskInfo();
            if (info != null && info.topActivity != null) {
                String packageName = info.topActivity.getPackageName();
                String className = info.topActivity.getClassName();
                if (this.mCurForegroundActivityName != null && !this.mCurForegroundActivityName.equals(className)) {
                    foregroundActivityUpdate(className, 1);
                }
                if (this.mForegroundAppActivityObserver != null && this.mForegroundAppActivityObserver.equals(packageName)) {
                    return;
                }
                VSlog.d(TAG, "Updating foreground app: packageName=" + packageName);
                this.mForegroundAppActivityObserver = packageName;
                foregroundAppUpdate(packageName);
            }
        } catch (RemoteException e) {
        }
    }

    private boolean registerProcessObserver() {
        try {
            IActivityManager am = ActivityManagerNative.getDefault();
            if (am == null) {
                return false;
            }
            am.registerVivoProcessObserver(this.mProcessObserver, 5);
            return true;
        } catch (Exception e) {
            VivoLcmUtils.printStackTrace(e);
            VSlog.e(TAG, "onProcessDied: registerProcessObserver!");
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: registerActivityObserver, reason: merged with bridge method [inline-methods] */
    public void lambda$registerActivityObserver$0(final Context mContext) {
        try {
            ActivityManager.getService().registerActivityObserverCompat(this.mActivityObserver);
        } catch (Exception e) {
            VSlog.d(TAG, "Failure regiester observer", e);
            this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.display.common.utils.ApplicationPackageObserver$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$registerActivityObserver$0(mContext);
                }
            }, VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
        }
    }

    private class ApplicationPackageObserverHandler extends Handler {
        public ApplicationPackageObserverHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                case 1:
                case 2:
                case 3:
                case 4:
                case 5:
                    ApplicationPackageObserver.this.handleUpdateForegroundApp();
                    break;
            }
        }
    }

    private void processMsg(String name, int what, int delayTime) {
        if (this.mHandler != null) {
            if (this.mHandler.hasMessages(5)) {
                this.mHandler.removeMessages(5);
            }
            this.mHandler.sendEmptyMessageDelayed(what, delayTime);
        }
    }
}
