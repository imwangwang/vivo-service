package com.android.server.net.watchlist.vivonetevolve;

import android.app.ActivityManagerNative;
import android.app.ActivityTaskManager;
import android.app.IActivityTaskManager;
import android.app.IVivoProcessObserver;
import android.app.TaskStackListener;
import android.content.ComponentName;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.text.TextUtils;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoUidStateMonitor extends Handler implements VivoNetEvolveConstants {
    private static final int EVENT_FOREGROUND_UID_CHANGED = 1;
    private static final int EVENT_MULTI_WINDOW_CHANGED = 4;
    private static final int EVENT_ON_PROCESS_CREATED = 2;
    private static final int EVENT_ON_PROCESS_DEAD = 3;
    private static final int EVENT_UPDATE_FORE_ACTIVITY = 5;
    private static final int FOREGROUND_ACTIVITY_ADD = 1;
    private static final int FOREGROUND_ACTIVITY_DEL = 2;
    private static final int IN_MULTI_WINDOW_MODE = 1;
    private static final int NOT_MULTI_WINDOW_MODE = 0;
    private static final String SETTINGS_KEY_MULTI_WINDOW = "in_multi_window";
    private static final String TAG = "VNE-VUSM";
    private IActivityTaskManager mActivityTaskManager;
    private Set<VivoUidStateInfo> mAllRunningProcessInfos;
    private Context mContext;
    private Map<VivoUidStateInfo, String> mForegroundUidInfos;
    private boolean mMoniting;
    private int mMultiWindowMode;
    private ContentObserver mMultiWindowObserver;
    private TaskStackListener mTaskStackListener;
    private List<VivoNetEvolveConstants.UidStateListener> mUidStateListeners;
    private VivoNetEvolve mVivoNetEvolve;
    private IVivoProcessObserver mVivoProcessObserver;

    private static class VivoUidStateInfo {
        public String mPackName;
        public int mPid;
        public String mProcName;
        public int mUid;

        private VivoUidStateInfo() {
        }

        public String toString() {
            StringBuilder infoBuilder = new StringBuilder();
            infoBuilder.append("Pid=").append(this.mPid).append(", ").append("Uid=").append(this.mUid).append(", ").append("PackName=").append(this.mPackName).append(", ").append("ProcName=").append(this.mProcName);
            return infoBuilder.toString();
        }

        public boolean equals(Object object) {
            if (object == null || !(object instanceof VivoUidStateInfo)) {
                return false;
            }
            VivoUidStateInfo other = (VivoUidStateInfo) object;
            if (this.mPid != other.mPid || this.mUid != other.mUid) {
                return false;
            }
            return true;
        }

        public int hashCode() {
            int result = this.mPid;
            return (result * 31) + this.mUid;
        }
    }

    public VivoUidStateMonitor(Context context, Looper looper, VivoNetEvolve vivoNetEvolve) {
        super(looper);
        this.mMultiWindowMode = 0;
        this.mMoniting = false;
        this.mForegroundUidInfos = new HashMap();
        this.mAllRunningProcessInfos = new HashSet();
        this.mUidStateListeners = new ArrayList();
        this.mVivoProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoUidStateMonitor.1
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
                if (uid <= 10000 || pid < 0) {
                    return;
                }
                VivoUidStateInfo info = new VivoUidStateInfo();
                info.mPid = pid;
                info.mUid = uid;
                info.mPackName = packageName != null ? packageName : "";
                info.mProcName = processName != null ? processName : "";
                VivoUidStateMonitor.this.sendMessage(VivoUidStateMonitor.this.obtainMessage(1, foregroundActivities ? 1 : 2, 0, info));
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
                if (uid <= 10000) {
                    return;
                }
                VivoUidStateInfo info = new VivoUidStateInfo();
                info.mPid = pid;
                info.mUid = uid;
                info.mPackName = packageName != null ? packageName : "";
                info.mProcName = processName != null ? processName : "";
                VivoUidStateMonitor.this.sendMessage(VivoUidStateMonitor.this.obtainMessage(3, info));
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
                if (uid <= 10000) {
                    return;
                }
                VivoUidStateInfo info = new VivoUidStateInfo();
                info.mPid = pid;
                info.mUid = uid;
                info.mPackName = packageName != null ? packageName : "";
                info.mProcName = processName != null ? processName : "";
                VivoUidStateMonitor.this.sendMessage(VivoUidStateMonitor.this.obtainMessage(2, info));
            }
        };
        this.mMultiWindowObserver = new ContentObserver(null) { // from class: com.android.server.net.watchlist.vivonetevolve.VivoUidStateMonitor.2
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                VivoUidStateMonitor.this.sendUniqueMessage(VivoUidStateMonitor.this.obtainMessage(4), 0L);
            }
        };
        this.mTaskStackListener = new TaskStackListener() { // from class: com.android.server.net.watchlist.vivonetevolve.VivoUidStateMonitor.3
            public void onTaskStackChanged() {
                try {
                    super.onTaskStackChanged();
                    VivoUidStateMonitor.this.sendUniqueMessage(VivoUidStateMonitor.this.obtainMessage(5), 0L);
                } catch (Exception e) {
                }
            }
        };
        this.mContext = context;
        this.mVivoNetEvolve = vivoNetEvolve;
        this.mActivityTaskManager = ActivityTaskManager.getService();
    }

    @Override // android.os.Handler
    public void handleMessage(Message msg) {
        switch (msg.what) {
            case 1:
                updateForegroundUidCandidate(msg.arg1, (VivoUidStateInfo) msg.obj);
                break;
            case 2:
                updateCreatedProcessUidCandidate((VivoUidStateInfo) msg.obj);
                break;
            case 3:
                updateDeadProcessUidCandidate((VivoUidStateInfo) msg.obj);
                break;
            case 4:
                updateMultiWindowMode();
                break;
            case 5:
                updateForeActivityCandidate();
                break;
        }
    }

    public void registerUidStateListener(VivoNetEvolveConstants.UidStateListener listener) {
        if (!VivoNetEvolve.isCalledFromVNE("registerUidStateListener")) {
            return;
        }
        if (!this.mUidStateListeners.contains(listener)) {
            this.mUidStateListeners.add(listener);
        }
        if (this.mMoniting) {
            notifyForegroundUidToListener(listener);
            notifyForeActivityToListener(listener);
        } else {
            tryStartForegroundUidMonitor();
        }
    }

    public void unregisterUidStateListener(VivoNetEvolveConstants.UidStateListener listener) {
        if (!VivoNetEvolve.isCalledFromVNE("unregisterUidStateListener")) {
            return;
        }
        if (this.mUidStateListeners.contains(listener)) {
            this.mUidStateListeners.remove(listener);
        }
        tryStopForegroundUidMonitor();
    }

    private void notifyForegroundUidToALLListener() {
        Set<Integer> foregroundUids = new HashSet<>();
        for (VivoUidStateInfo uidInfo : this.mForegroundUidInfos.keySet()) {
            foregroundUids.add(Integer.valueOf(uidInfo.mUid));
        }
        logd("Foreground uid changed: " + foregroundUids);
        for (VivoNetEvolveConstants.UidStateListener listener : this.mUidStateListeners) {
            listener.onForegroundUidUpdated(foregroundUids);
        }
    }

    private void notifyForegroundUidToListener(VivoNetEvolveConstants.UidStateListener listener) {
        Set<Integer> foregroundUids = new HashSet<>();
        for (VivoUidStateInfo uidInfo : this.mForegroundUidInfos.keySet()) {
            foregroundUids.add(Integer.valueOf(uidInfo.mUid));
        }
        logd("Foreground uid changed: " + foregroundUids);
        listener.onForegroundUidUpdated(foregroundUids);
    }

    private void notifyForeActivityToALLListener() {
        Map<String, Integer> foreActivities = new HashMap<>();
        for (VivoUidStateInfo uidInfo : this.mForegroundUidInfos.keySet()) {
            foreActivities.put(this.mForegroundUidInfos.get(uidInfo), Integer.valueOf(uidInfo.mUid));
        }
        for (VivoNetEvolveConstants.UidStateListener listener : this.mUidStateListeners) {
            listener.onForeActivityUpdated(foreActivities);
        }
    }

    private void notifyForeActivityToListener(VivoNetEvolveConstants.UidStateListener listener) {
        Map<String, Integer> foreActivities = new HashMap<>();
        for (VivoUidStateInfo uidInfo : this.mForegroundUidInfos.keySet()) {
            foreActivities.put(this.mForegroundUidInfos.get(uidInfo), Integer.valueOf(uidInfo.mUid));
        }
        listener.onForeActivityUpdated(foreActivities);
    }

    private void notifyUidProcessCreatedToAllListener(int processCreatedUid) {
        for (VivoNetEvolveConstants.UidStateListener listener : this.mUidStateListeners) {
            listener.onUidProcessCreate(processCreatedUid);
        }
    }

    private void notifyUidProcessDeadToAllListener(int processDeadUid) {
        for (VivoNetEvolveConstants.UidStateListener listener : this.mUidStateListeners) {
            listener.onUidProcessDead(processDeadUid);
        }
    }

    private void tryStartForegroundUidMonitor() {
        try {
            if (this.mMoniting || this.mUidStateListeners.isEmpty()) {
                return;
            }
            this.mForegroundUidInfos.clear();
            this.mMultiWindowMode = Settings.System.getInt(this.mContext.getContentResolver(), SETTINGS_KEY_MULTI_WINDOW, 0);
            ActivityManagerNative.getDefault().registerVivoProcessObserver(this.mVivoProcessObserver, 13);
            this.mActivityTaskManager.registerTaskStackListener(this.mTaskStackListener);
            this.mContext.getContentResolver().registerContentObserver(Settings.System.getUriFor(SETTINGS_KEY_MULTI_WINDOW), false, this.mMultiWindowObserver);
            this.mMoniting = true;
        } catch (Exception e) {
            logd("tryStartForegroundUidMonitor = " + e.toString());
        }
    }

    private void tryStopForegroundUidMonitor() {
        try {
            if (!this.mMoniting || !this.mUidStateListeners.isEmpty()) {
                return;
            }
            ActivityManagerNative.getDefault().unregisterVivoProcessObserver(this.mVivoProcessObserver);
            this.mActivityTaskManager.unregisterTaskStackListener(this.mTaskStackListener);
            this.mContext.getContentResolver().unregisterContentObserver(this.mMultiWindowObserver);
            this.mForegroundUidInfos.clear();
            this.mMultiWindowMode = Settings.System.getInt(this.mContext.getContentResolver(), SETTINGS_KEY_MULTI_WINDOW, 0);
            this.mMoniting = false;
        } catch (Exception e) {
            logd("tryStopForegroundUidMonitor = " + e.toString());
        }
    }

    private void updateCreatedProcessUidCandidate(VivoUidStateInfo uidInfo) {
        boolean isFirstCreate = true;
        Iterator<VivoUidStateInfo> it = this.mAllRunningProcessInfos.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            VivoUidStateInfo runningUidInfo = it.next();
            if (uidInfo.mUid == runningUidInfo.mUid) {
                isFirstCreate = false;
                break;
            }
        }
        this.mAllRunningProcessInfos.add(uidInfo);
        if (isFirstCreate) {
            notifyUidProcessCreatedToAllListener(uidInfo.mUid);
        }
    }

    private void updateDeadProcessUidCandidate(VivoUidStateInfo uidInfo) {
        if (this.mForegroundUidInfos.containsKey(uidInfo)) {
            this.mForegroundUidInfos.remove(uidInfo);
            notifyForegroundUidToALLListener();
            notifyForeActivityToALLListener();
        }
        this.mAllRunningProcessInfos.remove(uidInfo);
        boolean isEntireDead = true;
        Iterator<VivoUidStateInfo> it = this.mAllRunningProcessInfos.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            VivoUidStateInfo runningUidInfo = it.next();
            if (uidInfo.mUid == runningUidInfo.mUid) {
                isEntireDead = false;
                break;
            }
        }
        if (isEntireDead) {
            notifyUidProcessDeadToAllListener(uidInfo.mUid);
        }
    }

    private void updateForegroundUidCandidate(int updateType, VivoUidStateInfo uidInfo) {
        if (1 == updateType) {
            this.mForegroundUidInfos.put(uidInfo, "");
        } else if (2 == updateType && this.mForegroundUidInfos.containsKey(uidInfo)) {
            this.mForegroundUidInfos.remove(uidInfo);
        }
        notifyForegroundUidToALLListener();
        sendUniqueMessage(obtainMessage(5), 0L);
    }

    private void updateForeActivityCandidate() {
        boolean foreActivityChanged = false;
        try {
            Map<VivoUidStateInfo, String> candiForeActivity = getAllForeActivityCandidate();
            for (Map.Entry<VivoUidStateInfo, String> candiForeActivityEntry : candiForeActivity.entrySet()) {
                VivoUidStateInfo candiUidInfo = candiForeActivityEntry.getKey();
                String candiActivity = candiForeActivityEntry.getValue();
                for (Map.Entry<VivoUidStateInfo, String> foreUidInfoEntry : this.mForegroundUidInfos.entrySet()) {
                    VivoUidStateInfo foreUidInfo = foreUidInfoEntry.getKey();
                    if (candiUidInfo.mUid == foreUidInfo.mUid && (TextUtils.isEmpty(candiUidInfo.mPackName) || TextUtils.isEmpty(foreUidInfo.mPackName) || TextUtils.equals(candiUidInfo.mPackName, foreUidInfo.mPackName))) {
                        if (TextUtils.isEmpty(candiUidInfo.mProcName) || TextUtils.isEmpty(foreUidInfo.mProcName) || TextUtils.equals(candiUidInfo.mProcName, foreUidInfo.mProcName)) {
                            if (!TextUtils.equals(candiActivity, foreUidInfoEntry.getValue())) {
                                foreUidInfoEntry.setValue(candiActivity);
                                foreActivityChanged = true;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            logd("updateForeActivityCandidate e = " + e);
        }
        if (foreActivityChanged) {
            notifyForeActivityToALLListener();
        }
    }

    private void updateMultiWindowMode() {
        int newMultiWindowMode = Settings.System.getInt(this.mContext.getContentResolver(), SETTINGS_KEY_MULTI_WINDOW, 0);
        if (newMultiWindowMode != this.mMultiWindowMode) {
            logd("updateMultiWindowMode: [" + this.mMultiWindowMode + "->" + newMultiWindowMode + "]");
            this.mMultiWindowMode = newMultiWindowMode;
            sendUniqueMessage(obtainMessage(5), 0L);
        }
    }

    private Map<VivoUidStateInfo, String> getAllForeActivityCandidate() {
        Map<VivoUidStateInfo, String> ForeActivityUidInfo = new HashMap<>();
        try {
            ActivityTaskManager.RootTaskInfo focusedTaskInfo = this.mActivityTaskManager.getFocusedRootTaskInfo();
            if (focusedTaskInfo != null && focusedTaskInfo.topActivity != null && focusedTaskInfo.topActivityInfo != null && focusedTaskInfo.topActivityInfo.applicationInfo != null) {
                VivoUidStateInfo info = new VivoUidStateInfo();
                info.mUid = focusedTaskInfo.topActivityInfo.applicationInfo.uid;
                info.mPid = 0;
                info.mPackName = focusedTaskInfo.topActivityInfo.applicationInfo.packageName;
                info.mProcName = focusedTaskInfo.topActivityInfo.processName;
                ForeActivityUidInfo.put(info, focusedTaskInfo.topActivity.getClassName());
            }
            if (1 == this.mMultiWindowMode) {
                ActivityTaskManager.RootTaskInfo mainStageTaskInfo = this.mActivityTaskManager.getMainStageRootTaskInfo();
                if (mainStageTaskInfo != null && mainStageTaskInfo.topActivity != null && mainStageTaskInfo.topActivityInfo != null && mainStageTaskInfo.topActivityInfo.applicationInfo != null) {
                    VivoUidStateInfo info2 = new VivoUidStateInfo();
                    info2.mUid = mainStageTaskInfo.topActivityInfo.applicationInfo.uid;
                    info2.mPid = 0;
                    info2.mPackName = mainStageTaskInfo.topActivityInfo.applicationInfo.packageName;
                    info2.mProcName = mainStageTaskInfo.topActivityInfo.processName;
                    ForeActivityUidInfo.put(info2, mainStageTaskInfo.topActivity.getClassName());
                }
                ActivityTaskManager.RootTaskInfo sideStageTaskInfo = this.mActivityTaskManager.getSideStageRootTaskInfo();
                if (sideStageTaskInfo != null && sideStageTaskInfo.topActivity != null && sideStageTaskInfo.topActivityInfo != null && sideStageTaskInfo.topActivityInfo.applicationInfo != null) {
                    VivoUidStateInfo info3 = new VivoUidStateInfo();
                    info3.mUid = sideStageTaskInfo.topActivityInfo.applicationInfo.uid;
                    info3.mPid = 0;
                    info3.mPackName = sideStageTaskInfo.topActivityInfo.applicationInfo.packageName;
                    info3.mProcName = sideStageTaskInfo.topActivityInfo.processName;
                    ForeActivityUidInfo.put(info3, sideStageTaskInfo.topActivity.getClassName());
                }
            }
        } catch (Exception e) {
            logd("getAllForeActivityUidInfo e = " + e);
        }
        return ForeActivityUidInfo;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendUniqueMessage(Message message, long delay) {
        if (hasMessages(message.what)) {
            removeMessages(message.what);
        }
        if (delay > 0) {
            sendMessageDelayed(message, delay);
        } else {
            sendMessage(message);
        }
    }

    private static void logd(String s) {
        VSlog.d(TAG, s);
    }
}
