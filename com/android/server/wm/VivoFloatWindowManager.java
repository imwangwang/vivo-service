package com.android.server.wm;

import android.content.res.Configuration;
import android.graphics.Rect;
import android.graphics.Region;
import android.os.Binder;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.ArrayMap;
import android.util.FtDeviceInfo;
import android.util.FtFeature;
import android.util.Pair;
import android.view.IVivoFloatWindowListener;
import android.view.SurfaceControl;
import com.android.internal.util.ToBooleanFunction;
import com.android.server.am.ActivityManagerService;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFloatWindowManager {
    static final String TAG = "VivoFloatWindowManager";
    static final String TAG_AI = "VivoFloatWindowManager_AI_Agent";
    private WindowManagerService mWms;
    private static int FLAG_BIND_FLOAT = 1;
    private static int FLAG_BIND_INVISIBLE_FLOAT = 2;
    private static int FLAG_PRIVACY_FLOAT = 4;
    private static int FLAG_FLOAT_ALL = (FLAG_BIND_FLOAT | FLAG_BIND_INVISIBLE_FLOAT) | FLAG_PRIVACY_FLOAT;
    private static boolean sSupportFloatImmersive = FtFeature.isFeatureSupport("vivo.software.float.immersive");
    private static VivoFloatWindowManager sInstance = null;
    private ArrayList<Pair<String, Integer>> mPrivacyForceHiddenProcessInfoList = new ArrayList<>();
    private ArrayList<WindowToken> mPrivacyForceHiddenTokenList = new ArrayList<>();
    ArrayList<WindowToken> mTempTokenList = new ArrayList<>();
    private ArrayList<WindowToken> mSortedWindowTokens = new ArrayList<>();
    private HashMap<WindowToken, Task> mBindFloatWindowTokensMap = new HashMap<>();
    private HashMap<WindowToken, Pair<Task, Task>> mTempUnBindFloatWindowTokensMap = new HashMap<>();
    private ArrayList<WindowToken> mForceInvisibleFloatWindowTokens = new ArrayList<>();
    private ArrayMap<String, ArrayList<WindowState>> mFloatWindowStates = new ArrayMap<>();
    private ArrayList<FloatWindowListener> mFloatWindowListeners = new ArrayList<>();
    private ArrayList<String> mTempFloatPackagesList = new ArrayList<>();
    private ArrayList<WindowState> mFloatWindowStateNames = new ArrayList<>();
    final HashMap<WindowToken, Task> mTmpMap = new HashMap<>();
    private boolean mRunnabelAdded = false;
    final ArrayList<ActivityRecord> mTmpResults = new ArrayList<>();

    public VivoFloatWindowManager() {
        VSlog.d(TAG, "create");
    }

    public static synchronized VivoFloatWindowManager getInstance() {
        if (sInstance == null) {
            sInstance = new VivoFloatWindowManager();
        }
        return sInstance;
    }

    public void init(WindowManagerService wms) {
        VSlog.d(TAG, "init");
        this.mWms = wms;
    }

    class FloatWindowListener {
        final IBinder.DeathRecipient mDeathRecipient;
        final IVivoFloatWindowListener mListener;
        final int mMinHeight;
        final int mMinWidth;
        ArrayList<String> mPackages = new ArrayList<>();

        FloatWindowListener(IVivoFloatWindowListener listener, int minWidth, int minHeight, IBinder.DeathRecipient deathRecipient) {
            this.mListener = listener;
            this.mMinWidth = Math.max(0, minWidth);
            this.mMinHeight = Math.max(0, minHeight);
            this.mDeathRecipient = deathRecipient;
        }

        void checkFloatsForPackage(String packageName) {
            ArrayList<WindowState> list = (ArrayList) VivoFloatWindowManager.this.mFloatWindowStates.get(packageName);
            boolean hasFloat = false;
            Iterator<WindowState> it = list.iterator();
            while (it.hasNext()) {
                WindowState ws = it.next();
                if (ws.getFrame().height() >= this.mMinHeight && ws.getFrame().width() >= this.mMinWidth && ws.isVisible() && ws.isOnScreen() && (ws.mToken == null || !VivoFloatWindowManager.this.mBindFloatWindowTokensMap.containsKey(ws.mToken))) {
                    hasFloat = true;
                    break;
                }
            }
            notifyFloatWindowsChanged(packageName, hasFloat);
        }

        void notifyFloatWindowsChanged(String packageName, boolean hasFloat) {
            boolean lastHasFloat = this.mPackages.contains(packageName);
            if (lastHasFloat != hasFloat) {
                try {
                    this.mListener.onFloatWindowChanged(packageName, hasFloat);
                } catch (RemoteException e) {
                }
                if (hasFloat) {
                    this.mPackages.add(packageName);
                } else {
                    this.mPackages.remove(packageName);
                }
            }
        }
    }

    public void onBeginLayout(DisplayContent dc) {
        if (isSuitableDisplayForHealth(dc) && !this.mRunnabelAdded && !this.mFloatWindowListeners.isEmpty()) {
            this.mWms.mAnimator.addAfterPrepareSurfacesRunnable(new Runnable() { // from class: com.android.server.wm.VivoFloatWindowManager$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onBeginLayout$0();
                }
            });
            this.mRunnabelAdded = true;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onBeginLayout$0() {
        Iterator<FloatWindowListener> it = this.mFloatWindowListeners.iterator();
        while (it.hasNext()) {
            FloatWindowListener listener = it.next();
            for (int i = 0; i < this.mFloatWindowStates.size(); i++) {
                String packageName = this.mFloatWindowStates.keyAt(i);
                listener.checkFloatsForPackage(packageName);
            }
        }
        this.mRunnabelAdded = false;
    }

    public void registerVivoFloatWindowListener(IVivoFloatWindowListener listener, int minWidth, int minHeight) {
        if (isCallingFromSystemApp()) {
            final IBinder listenerBinder = listener.asBinder();
            if (listenerBinder == null) {
                VSlog.w(TAG, "registerVivoFloatWindowListener with listener == null");
                return;
            }
            IBinder.DeathRecipient dr = new IBinder.DeathRecipient() { // from class: com.android.server.wm.VivoFloatWindowManager.1
                @Override // android.os.IBinder.DeathRecipient
                public void binderDied() {
                    WindowManagerGlobalLock windowManagerGlobalLock = VivoFloatWindowManager.this.mWms.mGlobalLock;
                    WindowManagerService.boostPriorityForLockedSection();
                    synchronized (windowManagerGlobalLock) {
                        try {
                            Iterator<FloatWindowListener> it = VivoFloatWindowManager.this.mFloatWindowListeners.iterator();
                            while (it.hasNext()) {
                                FloatWindowListener fwl = it.next();
                                if (listenerBinder == fwl.mListener.asBinder()) {
                                    listenerBinder.unlinkToDeath(this, 0);
                                    it.remove();
                                }
                            }
                        } catch (Throwable th) {
                            WindowManagerService.resetPriorityAfterLockedSection();
                            throw th;
                        }
                    }
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            };
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    try {
                        listenerBinder.linkToDeath(dr, 0);
                        FloatWindowListener floatWindowListener = new FloatWindowListener(listener, minWidth, minHeight, dr);
                        this.mFloatWindowListeners.add(floatWindowListener);
                    } catch (RemoteException e) {
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            return;
        }
        VSlog.w(TAG, "registerVivoFloatWindowListener from not system app");
    }

    public void unregisterVivoFloatWindowListener(IVivoFloatWindowListener listener) {
        IBinder listenerBinder = listener.asBinder();
        if (listenerBinder == null) {
            VSlog.w(TAG, "unregisterVivoFloatWindowListener with listener == null");
            return;
        }
        WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
        WindowManagerService.boostPriorityForLockedSection();
        synchronized (windowManagerGlobalLock) {
            try {
                Iterator<FloatWindowListener> it = this.mFloatWindowListeners.iterator();
                while (it.hasNext()) {
                    FloatWindowListener fwl = it.next();
                    if (listenerBinder == fwl.mListener.asBinder()) {
                        listenerBinder.unlinkToDeath(fwl.mDeathRecipient, 0);
                        it.remove();
                    }
                }
            } catch (Throwable th) {
                WindowManagerService.resetPriorityAfterLockedSection();
                throw th;
            }
        }
        WindowManagerService.resetPriorityAfterLockedSection();
    }

    public String[] getVivoCurrentFloatWindowPackageNames(int minWidth, int minHeight) {
        String[] result = {""};
        if (isCallingFromSystemApp()) {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    this.mTempFloatPackagesList.clear();
                    int size = this.mFloatWindowStates.size();
                    for (int i = 0; i < size; i++) {
                        boolean hasFloat = false;
                        String packageName = this.mFloatWindowStates.keyAt(i);
                        ArrayList<WindowState> list = this.mFloatWindowStates.valueAt(i);
                        Iterator<WindowState> it = list.iterator();
                        while (it.hasNext()) {
                            WindowState ws = it.next();
                            if (ws.getFrame().height() >= minHeight && ws.getFrame().width() >= minWidth && ws.isVisible() && ws.isOnScreen() && (ws.mToken == null || !this.mBindFloatWindowTokensMap.containsKey(ws.mToken))) {
                                hasFloat = true;
                                break;
                            }
                        }
                        if (hasFloat) {
                            this.mTempFloatPackagesList.add(packageName);
                        }
                    }
                    if (!this.mTempFloatPackagesList.isEmpty()) {
                        result = new String[this.mTempFloatPackagesList.size()];
                        this.mTempFloatPackagesList.toArray(result);
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        } else {
            VSlog.w(TAG, "getVivoCurrentFloatWindowPackageNames from not system app");
        }
        return result;
    }

    public String[] getVivoCurrentFloatWindowNames() {
        String[] result = {""};
        ArrayList<String> tempFloatNamesList = new ArrayList<>();
        if (isCallingFromSystemApp()) {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    tempFloatNamesList.clear();
                    Iterator<WindowState> it = this.mFloatWindowStateNames.iterator();
                    while (it.hasNext()) {
                        WindowState win = it.next();
                        if (win.isVisible() && win.isOnScreen() && (win.mToken == null || !this.mBindFloatWindowTokensMap.containsKey(win.mToken))) {
                            tempFloatNamesList.add(win.toString());
                        }
                    }
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
            if (!tempFloatNamesList.isEmpty()) {
                String[] result2 = new String[tempFloatNamesList.size()];
                tempFloatNamesList.toArray(result2);
                return result2;
            }
            return result;
        }
        VSlog.w(TAG, "getVivoCurrentFloatWindowNames from not system app");
        return result;
    }

    private boolean isCallingFromSystemApp() {
        int pid = Binder.getCallingPid();
        int uid = Binder.getCallingUid();
        boolean z = false;
        boolean isSystemApp = pid == ActivityManagerService.MY_PID || uid == 1000;
        if (!isSystemApp) {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWms.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                try {
                    WindowProcessController wpc = this.mWms.mAtmService.getProcessController(pid, uid);
                    if (wpc != null && wpc.mInfo != null && (wpc.mInfo.isSystemApp() || wpc.mInfo.isUpdatedSystemApp())) {
                        z = true;
                    }
                    isSystemApp |= z;
                } catch (Throwable th) {
                    WindowManagerService.resetPriorityAfterLockedSection();
                    throw th;
                }
            }
            WindowManagerService.resetPriorityAfterLockedSection();
        }
        return isSystemApp;
    }

    private void notifyFloatWindowsChanged(String packageName, boolean hasFloat) {
        for (int i = 0; i < this.mFloatWindowListeners.size(); i++) {
            FloatWindowListener listener = this.mFloatWindowListeners.get(i);
            listener.notifyFloatWindowsChanged(packageName, hasFloat);
        }
    }

    private boolean isSuitableDisplayForHealth(DisplayContent dc) {
        if (dc.isDefaultDisplay) {
            return true;
        }
        return dc.getDisplayId() == 1 && "flip".equals(FtDeviceInfo.getDeviceType());
    }

    private boolean isSuitableWinForHealth(WindowState win) {
        int type = win.getAttrs().type;
        if (type < 2000 || type == 2005 || type == 2000 || type == 2019 || type == 2013 || type == 2011 || VivoPermissionUtils.OS_PKG.equals(win.getAttrs().packageName) || "com.android.systemui".equals(win.getAttrs().packageName) || "com.vivo.upslide".equals(win.getAttrs().packageName) || "com.vivo.smartmultiwindow".equals(win.getAttrs().packageName)) {
            return false;
        }
        return true;
    }

    public void notifyWindowRemoved(WindowState win) {
        ArrayList<WindowState> list = this.mFloatWindowStates.get(win.getAttrs().packageName);
        if (list != null && list.remove(win) && list.isEmpty()) {
            if (win.mToken == null || !this.mBindFloatWindowTokensMap.containsKey(win.mToken)) {
                notifyFloatWindowsChanged(win.getAttrs().packageName, false);
            }
            this.mFloatWindowStates.remove(win.getAttrs().packageName);
        }
        this.mFloatWindowStateNames.remove(win);
    }

    private Task getTaskToBindForWindow(WindowState win) {
        return getTaskToBindForWindow(win, false);
    }

    private Task getTaskToBindForWindow(final WindowState win, boolean needVisible) {
        DisplayContent dc = win.getDisplayContent();
        if (dc == null) {
            return null;
        }
        if ((win.getAttrs().type <= 2000 || !win.getAttrs().bindToApp) && win.getAttrs().type != 2005) {
            return null;
        }
        final String packageName = win.getAttrs().bindPackageName;
        boolean needVisibleCheck = needVisible || win.getAttrs().type == 2005;
        if (packageName == null) {
            WindowProcessController wpcForWin = win.mWmService.mAtmService.getProcessController(win.mSession.mPid, win.mSession.mUid);
            Task taskToBind = getTopTask(wpcForWin, needVisibleCheck ? false : true);
            return taskToBind;
        }
        final ArrayList<ActivityRecord> activities = new ArrayList<>();
        final boolean z = needVisibleCheck;
        dc.forAllActivities(new Consumer() { // from class: com.android.server.wm.VivoFloatWindowManager$$ExternalSyntheticLambda5
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$getTaskToBindForWindow$1(packageName, win, z, activities, (ActivityRecord) obj);
            }
        });
        ActivityRecord result = null;
        Iterator<ActivityRecord> it = activities.iterator();
        while (it.hasNext()) {
            ActivityRecord record = it.next();
            if (!needVisibleCheck || !record.finishing) {
                if (result == null) {
                    result = record;
                } else if (record.compareTo(result) > 0) {
                    result = record;
                }
            }
        }
        if (result != null) {
            Task taskToBind2 = result.getTask();
            return taskToBind2;
        }
        if (!needVisibleCheck) {
            return null;
        }
        Iterator<ActivityRecord> it2 = activities.iterator();
        while (it2.hasNext()) {
            ActivityRecord record2 = it2.next();
            ActivityRecord result2 = findNotFinishingVisibleSourceRecord(record2, dc);
            VSlog.d(TAG, "findNotFinishingVisibleSourceRecord for " + record2 + ", result = " + result2);
            if (result2 != null) {
                Task taskToBind3 = result2.getTask();
                return taskToBind3;
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$getTaskToBindForWindow$1(String packageName, WindowState win, boolean needVisibleCheck, ArrayList activities, ActivityRecord r) {
        if (packageName.equals(r.packageName) && !isAppExceptInAITask(r)) {
            if (win.mShowUserId == r.mUserId || (r.mUserId == 999 && win.getAttrs().type != 2005)) {
                if (needVisibleCheck) {
                    if (!r.isVisibleRequested()) {
                        return;
                    }
                    if ((!r.isVisible() && !r.inTransition()) || isSpecialApp(r)) {
                        return;
                    }
                }
                activities.add(r);
            }
        }
    }

    private boolean isSpecialApp(ActivityRecord r) {
        return false;
    }

    private ActivityRecord findNotFinishingVisibleSourceRecord(final ActivityRecord record, DisplayContent dc) {
        VSlog.d(TAG, "findNotFinishingVisibleSourceRecord for " + record + ", launchingpkg=" + record.launchedFromPackage + ", uid=" + record.launchedFromUid);
        if (record.launchedFromPackage == null) {
            return null;
        }
        this.mTmpResults.clear();
        dc.forAllActivities(new Predicate() { // from class: com.android.server.wm.VivoFloatWindowManager$$ExternalSyntheticLambda6
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return this.f$0.lambda$findNotFinishingVisibleSourceRecord$2(record, (ActivityRecord) obj);
            }
        });
        if (this.mTmpResults.isEmpty()) {
            return null;
        }
        return this.mTmpResults.get(0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$findNotFinishingVisibleSourceRecord$2(ActivityRecord record, ActivityRecord r) {
        if (record.launchedFromPackage.equals(r.packageName) && record.launchedFromUid == r.getUid()) {
            if (((r.isVisibleRequested() && (r.isVisible() || r.inTransition())) || r.shouldBeVisible()) && !r.finishing && !r.isBBKLauncher()) {
                this.mTmpResults.add(r);
                return true;
            }
            return false;
        }
        return false;
    }

    private Task getTopTask(WindowProcessController wpc, boolean ignoreVisibility) {
        if (wpc == null) {
            return null;
        }
        ActivityRecord topActivity = null;
        Iterator it = wpc.mActivities.iterator();
        while (it.hasNext()) {
            ActivityRecord record = (ActivityRecord) it.next();
            if (ignoreVisibility || (record.isVisibleRequested() && (record.isVisible() || record.inTransition()))) {
                if (topActivity == null) {
                    topActivity = record;
                } else if (record.compareTo(topActivity) > 0) {
                    topActivity = record;
                }
            }
        }
        if (topActivity == null) {
            return null;
        }
        return topActivity.getTask();
    }

    private void updateTokenList(WindowToken token, boolean add) {
        if (add) {
            this.mSortedWindowTokens.add(token);
        } else {
            this.mSortedWindowTokens.remove(token);
        }
        this.mSortedWindowTokens.sort(new Comparator<WindowToken>() { // from class: com.android.server.wm.VivoFloatWindowManager.2
            @Override // java.util.Comparator
            public int compare(WindowToken o1, WindowToken o2) {
                try {
                    try {
                        int result = o2.compareTo(o1);
                        return result;
                    } catch (IllegalArgumentException e) {
                        VSlog.e(VivoFloatWindowManager.TAG, "IllegalArgumentException e:", e);
                        LinkedList<WindowContainer> o1ParentChain = new LinkedList<>();
                        LinkedList<WindowContainer> o2ParentChain = new LinkedList<>();
                        o1.getParents(o1ParentChain);
                        o2.getParents(o2ParentChain);
                        WindowContainer o1Top = o1ParentChain.peekLast();
                        WindowContainer o2Top = o2ParentChain.peekLast();
                        if ((o1Top instanceof RootWindowContainer) && !(o2Top instanceof RootWindowContainer)) {
                            return -1;
                        }
                        if (!(o1Top instanceof RootWindowContainer) && (o2Top instanceof RootWindowContainer)) {
                            return 1;
                        }
                        int result2 = o2.getWindowLayerFromType() > o1.getWindowLayerFromType() ? 1 : o2.getWindowLayerFromType() == o1.getWindowLayerFromType() ? 0 : -1;
                        return result2;
                    }
                } catch (Throwable th) {
                    return -1;
                }
            }
        });
    }

    public void bindWindowToActivityRecordIfNeeded(WindowState win) {
        DisplayContent dc;
        Task task;
        if (win.mToken == null || (dc = win.getDisplayContent()) == null) {
            return;
        }
        if (isSuitableDisplayForHealth(dc) && isSuitableWinForHealth(win)) {
            String packageName = win.getAttrs().packageName;
            ArrayList<WindowState> list = this.mFloatWindowStates.get(packageName);
            if (list != null) {
                if (!list.contains(win)) {
                    list.add(win);
                }
            } else {
                ArrayList<WindowState> list2 = new ArrayList<>();
                list2.add(win);
                this.mFloatWindowStates.put(packageName, list2);
            }
            this.mFloatWindowStateNames.add(win);
        }
        if (dc.isDefaultDisplay && sSupportFloatImmersive && !this.mBindFloatWindowTokensMap.containsKey(win.mToken) && (task = getTaskToBindForWindow(win)) != null) {
            VSlog.d(TAG, "getTaskToBindForWindow, win=" + win + ", token=" + win.mToken + ", task=" + task);
            updateTokenList(win.mToken, true);
            this.mBindFloatWindowTokensMap.put(win.mToken, task);
            reparentToken(win.mToken, task);
            if (win.mIsGptMaskLayer && win.mToken != null) {
                win.mToken.onConfigurationChanged(task.getConfiguration());
            }
        }
    }

    public SurfaceControl getFloatBindParentSc(WindowToken token) {
        Task task;
        if (this.mBindFloatWindowTokensMap.containsKey(token) && (task = this.mBindFloatWindowTokensMap.get(token)) != null) {
            return task.getSurfaceControl();
        }
        return null;
    }

    public void onTaskRemoved(Task task) {
        Task newTask;
        DisplayContent dc = task.getDisplayContent();
        if (dc == null) {
            return;
        }
        Iterator<Map.Entry<WindowToken, Task>> iterator = this.mBindFloatWindowTokensMap.entrySet().iterator();
        this.mTmpMap.clear();
        while (iterator.hasNext()) {
            Map.Entry<WindowToken, Task> entry = iterator.next();
            if (task == entry.getValue()) {
                WindowToken token = entry.getKey();
                WindowState topWin = (WindowState) token.getTopChild();
                if (topWin != null && !"com.bbk.launcher2".equals(topWin.getAttrs().bindPackageName) && (newTask = getTaskToBindForWindow(topWin, true)) != null) {
                    VSlog.d(TAG, "token: " + token + ", oldTask removed: " + task + ", need bind to newTask: " + newTask);
                    this.mTempUnBindFloatWindowTokensMap.put(token, new Pair<>(task, newTask));
                    reparentToken(token, token.getParent());
                    iterator.remove();
                } else {
                    updateGptMaskLayerInfo(token, token.getParent(), false);
                    dc.getPendingTransaction().hide(token.getSurfaceControl());
                    token.reparentSurfaceControl(dc.getPendingTransaction(), token.getParent().getSurfaceControl());
                    VSlog.d(TAG, "onTaskRemoved, task:" + task + ", hide float token:" + token);
                    iterator.remove();
                    if (!this.mForceInvisibleFloatWindowTokens.contains(token)) {
                        this.mForceInvisibleFloatWindowTokens.add(token);
                        dc.setLayoutNeeded();
                        dc.mWmService.requestTraversal();
                    }
                }
            }
        }
    }

    public void onTokenRemoved(WindowToken token) {
        updateTokenList(token, false);
        if (this.mBindFloatWindowTokensMap.containsKey(token)) {
            Task task = this.mBindFloatWindowTokensMap.remove(token);
            updateGptMaskLayerInfo(token, task, true);
        }
        if (this.mTempUnBindFloatWindowTokensMap.containsKey(token)) {
            this.mTempUnBindFloatWindowTokensMap.remove(token);
        }
        if (this.mForceInvisibleFloatWindowTokens.contains(token)) {
            this.mForceInvisibleFloatWindowTokens.remove(token);
        }
        if (this.mPrivacyForceHiddenTokenList.contains(token)) {
            this.mPrivacyForceHiddenTokenList.remove(token);
        }
    }

    public void childDisplayChanged(WindowContainer wc) {
        if (wc.asWindowToken() != null) {
            onTokenRemoved(wc.asWindowToken());
            reparentToken(wc.asWindowToken(), wc.getParent());
        }
        if (wc.asTask() != null) {
            onTaskRemoved(wc.asTask());
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:52:0x017f  */
    /* JADX WARN: Removed duplicated region for block: B:53:0x0182  */
    /* JADX WARN: Removed duplicated region for block: B:56:0x0192  */
    /* JADX WARN: Removed duplicated region for block: B:79:0x024d  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void onTaskPrepareSurfaces(com.android.server.wm.Task r29) {
        /*
            Method dump skipped, instructions count: 943
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VivoFloatWindowManager.onTaskPrepareSurfaces(com.android.server.wm.Task):void");
    }

    static /* synthetic */ boolean lambda$onTaskPrepareSurfaces$3(boolean[] hasShowingActivity, ActivityRecord r) {
        if (!r.isSurfaceShowing()) {
            return false;
        }
        hasShowingActivity[0] = true;
        return true;
    }

    private void reparentToken(WindowToken token, WindowContainer parent) {
        if (token == null || parent == null || token.getSurfaceControl() == null) {
            return;
        }
        VSlog.d(TAG, "reparentToken: " + token + "  to " + parent);
        updateGptMaskLayerInfo(token, parent, false);
        token.reparentSurfaceControl(token.getDisplayContent().getPendingTransaction(), parent.getSurfaceControl());
        if (token.getParent() != null) {
            token.mForceAssignLayerForVivoFloat = true;
            token.getParent().assignChildLayers();
            token.mForceAssignLayerForVivoFloat = false;
        }
    }

    public void onTaskMergedOverrideConfigurationChanged(Task task) {
        for (Map.Entry<WindowToken, Task> entry : this.mBindFloatWindowTokensMap.entrySet()) {
            if (task == entry.getValue()) {
                WindowToken token = entry.getKey();
                token.onMergedOverrideConfigurationChanged();
            }
        }
    }

    public boolean shouldAssignLayerForWindowContainer(SurfaceControl.Transaction t, final WindowContainer wc) {
        Task bindingTask;
        WindowContainer suitablePrev;
        WindowContainer suitablePrev2;
        int indexInParent;
        DisplayContent dc = wc.getDisplayContent();
        if (dc == null || (bindingTask = this.mBindFloatWindowTokensMap.get(wc)) == null) {
            return true;
        }
        Transition collectingTransition = dc.mTransitionController.getCollectingTransition();
        if (collectingTransition != null && collectingTransition.mType == 1500 && collectingTransition.isInTransition(bindingTask) && bindingTask.inVivoFreeformWindowingMode()) {
            VSlog.d(TAG, "shouldAssignLayerForWindowContainer: " + wc + ", not set relative layer as in freeform open transition");
            return true;
        }
        boolean specialFreeformMode = bindingTask.mBindedWithGptMaskLayer;
        if (VivoFreeformWindowManager.getInstance().isInMiniFreeformDraggingMode() && !specialFreeformMode) {
            return true;
        }
        final boolean[] lowerThenSelf = new boolean[1];
        boolean[] zArr = new boolean[1];
        final WindowContainer[] prev = new WindowContainer[1];
        final WindowContainer[] prevInOtherLeaf = new WindowContainer[1];
        dc.forAllWindows(new ToBooleanFunction() { // from class: com.android.server.wm.VivoFloatWindowManager$$ExternalSyntheticLambda0
            public final boolean apply(Object obj) {
                return VivoFloatWindowManager.lambda$shouldAssignLayerForWindowContainer$5(wc, lowerThenSelf, prev, prevInOtherLeaf, (WindowState) obj);
            }
        }, true);
        int index = this.mSortedWindowTokens.indexOf(wc);
        int layer = Integer.MAX_VALUE - index;
        WindowContainer curLeaf = wc.getParent();
        if (bindingTask.inVivoFreeformWindowingMode() && bindingTask.getSurfaceControl() != null && wc.asWindowToken() != null && wc.asWindowToken().mIsGptMaskLayerToken) {
            wc.assignRelativeLayer(t, bindingTask.getSurfaceControl(), 19999 - index);
            return false;
        }
        if (prev[0] != null && prev[0] == prevInOtherLeaf[0]) {
            wc.assignRelativeLayer(t, prev[0].getParent().getSurfaceControl(), layer);
            return false;
        }
        if (prev[0] == null) {
            suitablePrev = null;
        } else {
            WindowList windowList = curLeaf.mChildren;
            suitablePrev = null;
            WindowContainer suitablePrev3 = prev[0];
            int indexInParent2 = windowList.indexOf(suitablePrev3);
            int i = indexInParent2;
            while (i >= 0) {
                WindowContainer candidate = curLeaf.getChildAt(i);
                if (candidate.getSurfaceControl() == null) {
                    indexInParent = indexInParent2;
                } else {
                    indexInParent = indexInParent2;
                    if (candidate.mLastRelativeToLayer == null && candidate.isVisible() && !candidate.isAnimating() && !candidate.inTransition()) {
                        suitablePrev2 = candidate;
                        break;
                    }
                }
                i--;
                indexInParent2 = indexInParent;
            }
        }
        suitablePrev2 = suitablePrev;
        if (suitablePrev2 != null) {
            wc.assignRelativeLayer(t, suitablePrev2.getSurfaceControl(), layer);
            return false;
        }
        if (prevInOtherLeaf[0] != null) {
            wc.assignRelativeLayer(t, prevInOtherLeaf[0].getParent().getSurfaceControl(), layer);
            return false;
        }
        if (dc.getDefaultTaskDisplayArea().getSurfaceControl() != null && dc.getDisplayId() == bindingTask.getDisplayId() && dc.getDefaultTaskDisplayArea().compareTo(bindingTask) > 0) {
            wc.assignRelativeLayer(t, dc.getDefaultTaskDisplayArea().getSurfaceControl(), layer);
            return false;
        }
        if (wc.mSurfaceControl != null) {
            wc.setLayer(t, layer);
            wc.mLastLayer = layer;
            wc.mLastRelativeToLayer = null;
            return false;
        }
        return false;
    }

    static /* synthetic */ boolean lambda$shouldAssignLayerForWindowContainer$5(WindowContainer wc, boolean[] lowerThenSelf, WindowContainer[] prev, WindowContainer[] prevInOtherLeaf, WindowState w) {
        if (w.mToken == wc) {
            lowerThenSelf[0] = true;
            return false;
        }
        if (lowerThenSelf[0] && w.getWindowType() >= 2000 && w.getWindowType() <= 2999 && !w.mIsWallpaper && !w.mIsImWindow) {
            if (w.getParent() != null && w.getParent().getSurfaceControl() != null) {
                if (prev[0] == null) {
                    prev[0] = w.mToken;
                }
                if (prevInOtherLeaf[0] == null && w.mToken.getParent() != wc.getParent()) {
                    prevInOtherLeaf[0] = w.mToken;
                }
            }
            if (prev[0] != null && prevInOtherLeaf[0] != null) {
                return true;
            }
        }
        return false;
    }

    public void updateRecentsAnimInputConsumer(SurfaceControl.Transaction t, SurfaceControl sc, boolean show) {
        if (t == null || sc == null) {
            return;
        }
        try {
            for (Map.Entry<WindowToken, Task> entry : this.mBindFloatWindowTokensMap.entrySet()) {
                WindowToken token = entry.getKey();
                DisplayContent dc = token.getDisplayContent();
                Task task = entry.getValue();
                if (task == null || !task.inVivoFreeformWindowingMode()) {
                    if (show) {
                        if (token.mSurfaceControl != null && dc != null && dc.getDefaultTaskDisplayArea().getSurfaceControl() != null) {
                            token.assignRelativeLayer(t, dc.getDefaultTaskDisplayArea().getSurfaceControl(), BarAnimController.BAR_ANIM_Z_OF_DISPLAY_AREA);
                        }
                    } else {
                        token.assignLayer(t, 0);
                    }
                }
            }
        } catch (Exception e) {
            VSlog.w(TAG, e.toString());
        }
    }

    public SurfaceControl[] getFloatWindowLayers() {
        ArrayList<SurfaceControl> layers = new ArrayList<>();
        for (WindowToken token : this.mBindFloatWindowTokensMap.keySet()) {
            if (token.windowType == 2005) {
                layers.add(token.getSurfaceControl());
            }
        }
        return (SurfaceControl[]) layers.toArray(new SurfaceControl[layers.size()]);
    }

    public Task getVivoFloatBindTask(WindowToken token) {
        return this.mBindFloatWindowTokensMap.get(token);
    }

    public ArrayList<WindowToken> getBindingWindowTokens(Task task) {
        ArrayList<WindowToken> tokens = new ArrayList<>();
        for (Map.Entry<WindowToken, Task> entry : this.mBindFloatWindowTokensMap.entrySet()) {
            if (task == entry.getValue()) {
                WindowToken token = entry.getKey();
                tokens.add(token);
            }
        }
        return tokens;
    }

    public boolean isFloatForceHidden(WindowToken token) {
        return inSpecialState(token, FLAG_BIND_INVISIBLE_FLOAT | FLAG_PRIVACY_FLOAT);
    }

    private boolean inSpecialState(WindowToken token, int types) {
        if ((FLAG_BIND_FLOAT & types) != 0 && this.mBindFloatWindowTokensMap.containsKey(token)) {
            return true;
        }
        if ((FLAG_BIND_INVISIBLE_FLOAT & types) == 0 || !this.mForceInvisibleFloatWindowTokens.contains(token)) {
            return (FLAG_PRIVACY_FLOAT & types) != 0 && this.mPrivacyForceHiddenTokenList.contains(token);
        }
        return true;
    }

    private void updateTokenVisibility(WindowToken token) {
        if (!inSpecialState(token, FLAG_BIND_INVISIBLE_FLOAT | FLAG_PRIVACY_FLOAT) && token.getDisplayContent() != null && token.getSurfaceControl() != null) {
            token.getDisplayContent().getPendingTransaction().show(token.getSurfaceControl());
            VSlog.d(TAG, "updateTokenVisibility restore visible for : " + token);
        }
    }

    public void updatePrivacyForceHiddenProcessInfoList(String processInfoList) {
        VSlog.d(TAG, "updatePrivacyForceHiddenProcessInfoList : " + processInfoList);
        boolean changed = restorePrivacyHiddenTokens();
        this.mPrivacyForceHiddenProcessInfoList.clear();
        if (processInfoList != null) {
            try {
                String[] processInfoArray = processInfoList.split(";");
                for (String processInfo : processInfoArray) {
                    String[] info = processInfo.split(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                    if (info.length == 2) {
                        this.mPrivacyForceHiddenProcessInfoList.add(new Pair<>(info[0], Integer.valueOf(Integer.parseInt(info[1]))));
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG, "updatePrivacyForceHiddenProcessInfoList catch exception: " + e);
                this.mPrivacyForceHiddenProcessInfoList.clear();
            }
        }
        if (!this.mPrivacyForceHiddenProcessInfoList.isEmpty()) {
            changed |= hidePrivacyTokens();
        }
        if (changed) {
            this.mWms.requestTraversal();
        }
    }

    private boolean restorePrivacyHiddenTokens() {
        if (this.mPrivacyForceHiddenTokenList.isEmpty()) {
            return false;
        }
        this.mTempTokenList.clear();
        this.mTempTokenList.addAll(this.mPrivacyForceHiddenTokenList);
        this.mPrivacyForceHiddenTokenList.clear();
        Iterator<WindowToken> it = this.mTempTokenList.iterator();
        while (it.hasNext()) {
            WindowToken token = it.next();
            updateTokenVisibility(token);
        }
        return true;
    }

    private boolean hidePrivacyTokens() {
        final Boolean[] result = {false};
        this.mWms.mRoot.forAllDisplays(new Consumer() { // from class: com.android.server.wm.VivoFloatWindowManager$$ExternalSyntheticLambda4
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$hidePrivacyTokens$7(result, (DisplayContent) obj);
            }
        });
        return result[0].booleanValue();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$hidePrivacyTokens$7(final Boolean[] result, final DisplayContent dc) {
        dc.forAllWindows(new Consumer() { // from class: com.android.server.wm.VivoFloatWindowManager$$ExternalSyntheticLambda7
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                this.f$0.lambda$hidePrivacyTokens$6(dc, result, (WindowState) obj);
            }
        }, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$hidePrivacyTokens$6(DisplayContent dc, Boolean[] result, WindowState w) {
        if (w.mActivityRecord != null || !w.isVisible() || w.mToken == null || w.mToken.getSurfaceControl() == null || inSpecialState(w.mToken, FLAG_PRIVACY_FLOAT) || !isInHiddenList(w.getAttrs().packageName, w.getUid())) {
            return;
        }
        dc.getPendingTransaction().hide(w.mToken.getSurfaceControl());
        this.mPrivacyForceHiddenTokenList.add(w.mToken);
        result[0] = true;
        VSlog.d(TAG, "hidePrivacyTokens token: " + w.mToken + " for w:" + w);
    }

    private boolean isInHiddenList(String packageName, int uid) {
        if (this.mPrivacyForceHiddenProcessInfoList.isEmpty() || packageName == null) {
            return false;
        }
        Iterator<Pair<String, Integer>> it = this.mPrivacyForceHiddenProcessInfoList.iterator();
        while (it.hasNext()) {
            Pair<String, Integer> info = it.next();
            if (packageName.equals(info.first) && ((Integer) info.second).intValue() == uid) {
                return true;
            }
        }
        return false;
    }

    private void updateGptMaskLayerInfo(WindowToken token, WindowContainer parent, boolean tokenRemoved) {
        if (token != null && token.mIsGptMaskLayerToken && parent != null) {
            Task task = parent.asTask();
            if (task != null) {
                task.mBindedWithGptMaskLayer = !tokenRemoved;
                VSlog.d(TAG_AI, "mBindedWithGptMaskLayer " + task.mBindedWithGptMaskLayer + " for " + task);
                return;
            }
            Task task2 = this.mBindFloatWindowTokensMap.get(token);
            if (task2 != null) {
                task2.mBindedWithGptMaskLayer = false;
                VSlog.d(TAG_AI, "mBindedWithGptMaskLayer false for " + task2);
            }
        }
    }

    public void triggerFloatWindowConfigurationChanged(Task task, String reason) {
        if (!task.mBindedWithGptMaskLayer) {
            return;
        }
        VSlog.d(TAG_AI, "triggerFloatWindowConfigurationChanged task=" + task + " by " + reason);
        ArrayList<WindowToken> bindingFloatTokens = getBindingWindowTokens(task);
        WindowToken windowToken = (bindingFloatTokens == null || bindingFloatTokens.isEmpty()) ? null : bindingFloatTokens.get(0);
        if (windowToken != null && windowToken.mIsGptMaskLayerToken) {
            windowToken.onConfigurationChanged(task.getConfiguration());
        }
    }

    public void resolveFloatWindowOverrideConfiguration(WindowToken token) {
        Task bindedTask;
        if (token.mIsGptMaskLayerToken && (bindedTask = getVivoFloatBindTask(token)) != null) {
            Configuration resolvedConfiguration = token.getResolvedOverrideConfiguration();
            Configuration taskConfig = bindedTask.getConfiguration();
            Configuration updatedConfig = taskConfig;
            if (taskConfig.windowConfiguration.getWindowingMode() == 1 || taskConfig.windowConfiguration.inVivoMagicWindowingMode()) {
                updatedConfig = token.mDisplayContent.getConfiguration();
            }
            resolvedConfiguration.updateFrom(updatedConfig);
            int displayRotation = token.mDisplayContent.getRotation();
            resolvedConfiguration.windowConfiguration.setDisplayRotation(displayRotation);
            resolvedConfiguration.windowConfiguration.setRotation(displayRotation);
            resolvedConfiguration.windowConfiguration.setWindowingMode(1);
            VSlog.d(TAG_AI, "resolveOverrideConfiguration " + resolvedConfiguration);
        }
    }

    public void adjustFloatWindowSurfaceTouchableRegion(Region region, WindowState win) {
        Task task;
        if (win.mIsGptMaskLayer && win.mToken != null && (task = getVivoFloatBindTask(win.mToken)) != null) {
            Rect tmpRect = win.mTmpRect;
            if (task.inVivoFreeformWindowingMode()) {
                this.mWms.getPendingFreeformScale();
                int freeformCaptionHeight = win.getFreeformCaptionHeight();
                tmpRect.set(task.getBounds());
                tmpRect.top += freeformCaptionHeight;
                region.set(tmpRect);
                return;
            }
            if (task.inSplitScreenWindowingMode()) {
                tmpRect.set(win.getFrame());
                tmpRect.offsetTo(0, 0);
                int newWidth = (int) (task.getBounds().width() * win.mInvGlobalScale);
                int offset = (newWidth - tmpRect.width()) / 2;
                tmpRect.left -= offset;
                tmpRect.right += offset;
                region.set(tmpRect);
            }
        }
    }

    public boolean adjustDimBounds(Task task, Rect dimBounds) {
        if (!task.mBindedWithGptMaskLayer || !task.inVivoFreeformWindowingMode() || task.isVivoFreeformMiniWindowMode()) {
            return false;
        }
        ArrayList<WindowToken> bindingFloatTokens = getBindingWindowTokens(task);
        WindowToken windowToken = (bindingFloatTokens == null || bindingFloatTokens.isEmpty()) ? null : bindingFloatTokens.get(0);
        WindowState win = windowToken != null ? (WindowState) windowToken.getTopChild() : null;
        if (win == null || !win.mIsGptMaskLayer) {
            return false;
        }
        int freeformCaptionHeight = win.getFreeformCaptionHeight();
        dimBounds.inset(0, freeformCaptionHeight, 0, 0);
        return true;
    }

    private boolean isAppExceptInAITask(ActivityRecord r) {
        int taskId = r.getTask() != null ? r.getTask().mTaskId : -1;
        return VivoCastModuleImpl.getInstance().isAppExceptInAITask(r.packageName, taskId);
    }
}
