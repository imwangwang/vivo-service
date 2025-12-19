package com.vivo.services.qos.policy.list;

import android.app.AppGlobals;
import android.app.IApplicationThread;
import android.os.Bundle;
import android.os.Process;
import android.os.Trace;
import android.os.UserHandle;
import android.text.TextUtils;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import dalvik.system.VMRuntime;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.concurrent.ConcurrentHashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DelayGCPolicy extends BasePolicy implements ISceneListener, ProcessInfo.StateChangeListener {
    private static final int BG_GC_STATE = 33554432;
    private static final int CH_GC_PARA = 67108864;
    private static final int DELAY_ACTIVE_BIT = 8;
    private static final int DELAY_DISABLE = 0;
    private static final int DELAY_ENABLE = 1;
    private static final int DELAY_MODE_BIT = 16;
    private static final int DYNAMIC_CONFIG_BIT = 24;
    private static final int ENABLE_STATE = 256;
    private static final int GC_MODE = 1;
    private static final int GC_STATE = 65536;
    private static final int HAS_ACT_STATE = 16777216;
    private static final int HEAP_SIZE_FACTOR_128 = 1;
    private static final int HEAP_SIZE_FACTOR_256 = 2;
    private static final int HEAP_SIZE_FACTOR_384 = 3;
    private static final int HEAP_SIZE_FACTOR_512 = 4;
    private static final int ID_BG_ACTIVITY = 1001;
    private static final int ID_FG_ACTIVITY = 1000;
    private static final int JIT_MODE = 2;
    private static final int JIT_STATE = 131072;
    private static final int mAppScrollThreshold = 3;
    private static final int mAppStartThreshold = 3;
    private static final int mLauncherThreshold = 3;
    private static final int mSystemServerThreshold = 3;
    private static final int mSystemUiThreshold = 3;
    private final Runnable mAddStartingWindowTimeoutRunnable;
    private final ConcurrentHashMap<String, DelayGcInfo> mAppStartDelayGcList;
    private final boolean mGcDynamicConfigSupport;
    private boolean mIsAnimationing;
    private boolean mIsDelayGc;
    private boolean mIsInterruptScene;
    private String mOpenCameraPkgName;
    private String mPendingName;
    private int mPendingUid;
    private final ConcurrentHashMap<String, DelayGcInfo> mRecordLists;
    private final DelayGcInfo mSystemDelayGcInfo;

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        delayGcOnAnimationScene(false);
    }

    /* JADX WARN: Removed duplicated region for block: B:9:0x0043  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public DelayGCPolicy(int r10, java.lang.String r11, android.content.Context r12) {
        /*
            r9 = this;
            r9.<init>(r10, r11, r12)
            java.util.concurrent.ConcurrentHashMap r0 = new java.util.concurrent.ConcurrentHashMap
            r1 = 4
            r0.<init>(r1)
            r9.mAppStartDelayGcList = r0
            com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo r0 = new com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo
            java.lang.String r3 = android.os.Process.myProcessName()
            int r4 = android.os.Process.myPid()
            r6 = 3
            r7 = 1
            r5 = 1000(0x3e8, float:1.401E-42)
            r2 = r0
            r2.<init>(r3, r4, r5, r6, r7)
            r9.mSystemDelayGcInfo = r0
            java.util.concurrent.ConcurrentHashMap r0 = new java.util.concurrent.ConcurrentHashMap
            r0.<init>()
            r9.mRecordLists = r0
            boolean r0 = com.vivo.services.qos.util.DeviceUtils.isOverSea()
            r1 = 0
            if (r0 != 0) goto L43
            java.lang.String r0 = "persist.vivo.qos.gc.config.dynamic"
            r2 = 1
            boolean r0 = android.os.SystemProperties.getBoolean(r0, r2)
            if (r0 == 0) goto L43
            java.lang.String r0 = "sys.vivo.project.ramsize"
            int r0 = android.os.SystemProperties.getInt(r0, r1)
            r3 = 8
            if (r0 <= r3) goto L43
            goto L44
        L43:
            r2 = r1
        L44:
            r9.mGcDynamicConfigSupport = r2
            r9.mIsInterruptScene = r1
            r9.mIsAnimationing = r1
            com.vivo.services.qos.policy.list.DelayGCPolicy$$ExternalSyntheticLambda1 r0 = new com.vivo.services.qos.policy.list.DelayGCPolicy$$ExternalSyntheticLambda1
            r0.<init>()
            r9.mAddStartingWindowTimeoutRunnable = r0
            com.vivo.services.qos.QoSCoreThread r0 = com.vivo.services.qos.QoSCoreThread.getInstance()
            android.os.Handler r0 = r0.getHandler()
            r9.setScheduler(r0)
            java.util.concurrent.ConcurrentHashMap<java.lang.String, com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo> r0 = r9.mAppStartDelayGcList
            com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo r1 = r9.mSystemDelayGcInfo
            java.lang.String r1 = com.vivo.services.qos.policy.list.DelayGCPolicy.DelayGcInfo.m5177$$Nest$fgetprocessName(r1)
            com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo r2 = r9.mSystemDelayGcInfo
            r0.put(r1, r2)
            java.util.concurrent.ConcurrentHashMap<java.lang.String, com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo> r0 = r9.mAppStartDelayGcList
            com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo r7 = new com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo
            r5 = 3
            r6 = 1
            java.lang.String r2 = "com.android.systemui"
            r3 = -1
            r4 = -1
            r1 = r7
            r1.<init>(r2, r3, r4, r5, r6)
            java.lang.String r1 = "com.android.systemui"
            r0.put(r1, r7)
            java.util.concurrent.ConcurrentHashMap<java.lang.String, com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo> r0 = r9.mAppStartDelayGcList
            com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo r7 = new com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo
            java.lang.String r2 = "com.bbk.launcher2"
            r1 = r7
            r1.<init>(r2, r3, r4, r5, r6)
            java.lang.String r1 = "com.bbk.launcher2"
            r0.put(r1, r7)
            java.lang.String r0 = android.util.FtDeviceInfo.getDeviceType()
            java.lang.String r1 = "foldable"
            boolean r1 = android.text.TextUtils.equals(r0, r1)
            if (r1 != 0) goto La1
            java.lang.String r1 = "flip"
            boolean r1 = android.text.TextUtils.equals(r0, r1)
            if (r1 == 0) goto Lb4
        La1:
            java.util.concurrent.ConcurrentHashMap<java.lang.String, com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo> r1 = r9.mAppStartDelayGcList
            com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo r8 = new com.vivo.services.qos.policy.list.DelayGCPolicy$DelayGcInfo
            r6 = 3
            r7 = 1
            java.lang.String r3 = "com.vivo.fliplauncher"
            r4 = -1
            r5 = -1
            r2 = r8
            r2.<init>(r3, r4, r5, r6, r7)
            java.lang.String r2 = "com.vivo.fliplauncher"
            r1.put(r2, r8)
        Lb4:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.qos.policy.list.DelayGCPolicy.<init>(int, java.lang.String, android.content.Context):void");
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(3, this);
        QoSManager.getInstance().registerScene(1, this);
        QoSManager.getInstance().registerScene(8, this);
        QoSManager.getInstance().registerScene(9, this);
        QoSManager.getInstance().registerScene(2, this);
        QoSManager.getInstance().registerScene(25, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(3, this);
        QoSManager.getInstance().unRegisterScene(1, this);
        QoSManager.getInstance().unRegisterScene(8, this);
        QoSManager.getInstance().unRegisterScene(9, this);
        QoSManager.getInstance().unRegisterScene(2, this);
        QoSManager.getInstance().unRegisterScene(25, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        switch (sceneId) {
            case 1:
                onActivityStatusChange(sceneId, begin, type, pid, uid, pkgName);
                return;
            case 2:
                if (type == 1) {
                    onScrollChange(sceneId, begin, pid, uid, pkgName);
                    return;
                }
                return;
            case 3:
                this.mIsAnimationing = begin;
                onAnimationChange(begin, type, reason);
                return;
            case 8:
                if (type != 0) {
                    return;
                }
                break;
            case 9:
                break;
            case 25:
                VSlog.v(this.TAG, "SCENE_ID_INTERRUPT begin = " + begin);
                Trace.traceBegin(64L, " isInterruptScene = " + this.mIsInterruptScene);
                this.mIsInterruptScene = begin;
                if (!begin && this.mIsDelayGc && !this.mIsAnimationing) {
                    delayGcOnAnimationScene(false);
                }
                Trace.traceEnd(64L);
                return;
            default:
                return;
        }
        if (begin) {
            this.mOpenCameraPkgName = processName;
        } else {
            this.mOpenCameraPkgName = null;
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    @Override // com.vivo.services.rms.ProcessInfo.StateChangeListener
    public void onStateChanged(int state, boolean hasState, final ProcessInfo processInfo) {
        if (this.mGcDynamicConfigSupport && !processInfo.isVisible() && !processInfo.isFgActivity()) {
            this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.DelayGCPolicy$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onStateChanged$1(processInfo);
                }
            }, 3000L);
        }
    }

    public void notifyProcessActive(String processName, int pid, int uid) {
        if (this.mPendingUid != 0 && this.mPendingUid == uid && TextUtils.equals(this.mPendingName, processName)) {
            this.mPendingUid = 0;
            this.mPendingName = null;
            if (QoSConfigManager.DEBUG) {
                VSlog.v(this.TAG, "notifyProcessActive sceneId =" + processName);
            }
            ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
            if (processInfo != null && processInfo.mParent != null) {
                DelayGcInfo delayGcInfo = this.mAppStartDelayGcList.get(processName);
                DelayGcInfo info = delayGcInfo;
                if (delayGcInfo == null) {
                    info = DelayGcInfo.obtain(processName, pid, uid, 3, 1);
                }
                notifySceneStatus(true, processInfo.mParent.getThread(), info);
            }
        }
    }

    private void onAnimationChange(boolean hasState, int type, String reason) {
        if (type == 0) {
            if (SceneConstants.ANIMATION_TYPE_RECENT.equals(reason) || SceneConstants.ANIMATION_TYPE_REMOTE.equals(reason)) {
                delayGcOnAnimationScene(hasState);
                return;
            }
            return;
        }
        if (type == 1 && hasState) {
            delayGcOnAnimationScene(true);
        }
    }

    private void onScrollChange(int sceneId, boolean hasState, int pid, int uid, String processName) {
        if (pid > 0) {
            DelayGcInfo delayGcInfo = this.mAppStartDelayGcList.get(processName);
            DelayGcInfo info = delayGcInfo;
            if (delayGcInfo == null) {
                info = DelayGcInfo.obtain(processName, pid, uid, 3, 2);
            }
            updateProcessDelayGcState(hasState, info);
        }
    }

    private void onActivityStatusChange(int sceneId, boolean hasState, int type, int pid, int uid, String processName) {
        DelayGcInfo delayGcInfo = this.mAppStartDelayGcList.get(processName);
        DelayGcInfo info = delayGcInfo;
        if (delayGcInfo == null) {
            info = DelayGcInfo.obtain(processName, pid, uid, 3, 1);
        }
        if (type == 3) {
            notifyFgActivity(uid, processName);
            updateProcessDelayGcState(hasState, info);
            return;
        }
        if (type == 1) {
            notifyFgActivity(uid, processName);
            if (pid == 0 && hasState) {
                this.mPendingName = processName;
                this.mPendingUid = uid;
                return;
            } else {
                if (!hasState && pid != 0) {
                    updateProcessDelayGcState(false, info);
                    this.mPendingUid = 0;
                    this.mPendingName = null;
                    return;
                }
                return;
            }
        }
        if (type == 4) {
            if (hasState) {
                updateProcessDelayGcState(true, info);
                return;
            }
            final DelayGcInfo tempInfo = info;
            long timeout = TextUtils.equals(this.mOpenCameraPkgName, processName) ? AnimationUtils.DURATION_AUTO_SHALLOW : 200L;
            this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.DelayGCPolicy$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onActivityStatusChange$2(tempInfo);
                }
            }, timeout);
            return;
        }
        if (type == 2) {
            notifyFgActivity(uid, processName);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityStatusChange$2(DelayGcInfo tempInfo) {
        updateProcessDelayGcState(false, tempInfo);
    }

    private void delayGcOnAnimationScene(boolean hasState) {
        if (hasState == this.mIsDelayGc) {
            return;
        }
        this.mIsDelayGc = hasState;
        try {
            synchronized (this.mAppStartDelayGcList) {
                for (DelayGcInfo delayGcInfo : this.mAppStartDelayGcList.values()) {
                    if (delayGcInfo != null) {
                        boolean isUpdateSuccess = updateProcessDelayGcState(hasState, delayGcInfo);
                        if (!isUpdateSuccess) {
                            delayGcInfo.pid = getPid(delayGcInfo.uid, delayGcInfo.processName);
                            if (delayGcInfo.pid > 0) {
                                updateProcessDelayGcState(hasState, delayGcInfo);
                            }
                        }
                    }
                }
            }
            if (hasState) {
                this.mScheduler.postDelayed(this.mAddStartingWindowTimeoutRunnable, 1000L);
            } else {
                this.mScheduler.removeCallbacks(this.mAddStartingWindowTimeoutRunnable);
            }
        } catch (Exception e) {
            VSlog.e(this.TAG, "failed to updateProcessDelayGcStateWhenStartApp", e);
        }
    }

    private boolean updateProcessDelayGcState(boolean hasState, DelayGcInfo delayGcInfo) {
        ProcessInfo processInfo;
        if (delayGcInfo != null && delayGcInfo.pid > 0 && (processInfo = AppManager.getInstance().getProcessInfo(delayGcInfo.pid)) != null && processInfo.mParent != null) {
            if (QoSConfigManager.DEBUG) {
                VSlog.v(this.TAG, "updateProcessDelayGcState sceneId =" + delayGcInfo.sceneId + " hasState=" + hasState + " process " + delayGcInfo.processName);
            }
            notifySceneStatus(hasState, processInfo.mParent.getThread(), delayGcInfo);
            return true;
        }
        return false;
    }

    private boolean isNeedToSendStatus(boolean start, DelayGcInfo delayGcInfo) {
        if (delayGcInfo == null) {
            return false;
        }
        if (start) {
            if (!this.mRecordLists.containsKey(delayGcInfo.processName)) {
                this.mRecordLists.put(delayGcInfo.processName, delayGcInfo);
                return true;
            }
            DelayGcInfo info = this.mRecordLists.get(delayGcInfo.processName);
            if (info != null && info.sceneId != delayGcInfo.sceneId) {
                info.sceneId = delayGcInfo.sceneId;
            }
            return false;
        }
        if (!this.mRecordLists.containsKey(delayGcInfo.processName)) {
            return false;
        }
        DelayGcInfo info2 = this.mRecordLists.get(delayGcInfo.processName);
        if (info2 != null && info2.sceneId != delayGcInfo.sceneId) {
            return false;
        }
        this.mRecordLists.remove(delayGcInfo.processName);
        if (info2 != null && this.mAppStartDelayGcList.get(delayGcInfo.processName) == null) {
            info2.recycle();
        }
        return true;
    }

    private void notifySceneStatus(boolean start, IApplicationThread thread, DelayGcInfo delayGcInfo) {
        if (!isNeedToSendStatus(start, delayGcInfo)) {
            return;
        }
        if (this.mIsInterruptScene && "com.bbk.launcher2".equals(delayGcInfo.processName)) {
            if (QoSConfigManager.DEBUG) {
                VSlog.v(this.TAG, "launcher not allow gc, notifySceneStatus " + start + " delayGcInfo=" + delayGcInfo + " thread=" + thread);
                return;
            }
            return;
        }
        if (this.mIsInterruptScene && this.mAppStartDelayGcList.containsKey(delayGcInfo.processName) && !start) {
            if (QoSConfigManager.DEBUG) {
                VSlog.v(this.TAG, "launcher not allow gc, notifySceneStatus " + start + " delayGcInfo=" + delayGcInfo + " thread=" + thread);
                return;
            }
            return;
        }
        int state = start ? 196608 | (delayGcInfo.threshold * 256) : 196608;
        if (QoSConfigManager.DEBUG) {
            VSlog.v(this.TAG, "notifySceneStatus " + start + " delayGcInfo=" + delayGcInfo + " thread=" + thread + " state=" + state);
        }
        if (Process.myProcessName().equals(delayGcInfo.processName)) {
            Trace.traceBegin(64L, "DelayGc#:" + (start ? "open" : "close") + " processName#:" + delayGcInfo.processName);
            VMRuntime.getRuntime().updateProcessState(state);
            Trace.traceEnd(64L);
        } else if (thread != null) {
            try {
                thread.notifySceneStatus(delayGcInfo.sceneId, state, start);
            } catch (Exception e) {
                VSlog.e(this.TAG, "failed to notifySceneStatus", e);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int getPid(int uid, String processName) {
        ProcessInfo processInfo;
        if (processName == null || (processInfo = AppManager.getInstance().getProcessInfo(uid, processName)) == null) {
            return -1;
        }
        return processInfo.mPid;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static int getApplicationUid(String processName) {
        try {
            return AppGlobals.getPackageManager().getApplicationInfo(processName, 0L, UserHandle.getCallingUserId()).uid;
        } catch (Exception e) {
            return -1;
        }
    }

    private void notifyFgActivity(int uid, String processName) {
        ProcessInfo processInfo;
        IApplicationThread thread;
        if (this.mGcDynamicConfigSupport && (processInfo = AppManager.getInstance().getProcessInfo(uid, processName)) != null) {
            VSlog.d(this.TAG, "addStateChangedListener uid =" + uid + " processName " + processName);
            processInfo.addStateChangedListener(this);
            if (processInfo.mParent != null && (thread = processInfo.mParent.getThread()) != null) {
                try {
                    VSlog.v(this.TAG, "notifyFgActivity");
                    thread.notifySceneStatus(1000, 83886080, true);
                } catch (Exception e) {
                    VSlog.e(this.TAG, "notifyFgActivity", e);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: notifyBackgroundGCAndRemoveListener, reason: merged with bridge method [inline-methods] */
    public void lambda$onStateChanged$1(ProcessInfo processInfo) {
        IApplicationThread thread;
        if (processInfo != null && !processInfo.isVisible()) {
            processInfo.removeStateChangedListener(this);
            if ((processInfo.mRecord == null || !processInfo.mRecord.frozen) && processInfo.mParent != null && (thread = processInfo.mParent.getThread()) != null) {
                try {
                    VSlog.v(this.TAG, "notify background gc");
                    thread.notifySceneStatus(1001, 50331648, true);
                } catch (Exception e) {
                    VSlog.e(this.TAG, "failed to gc", e);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class DelayGcInfo {
        private static final int MAX_POOL_SIZE = 5;
        private static DelayGcInfo sPool;
        private static int sPoolSize = 0;
        private DelayGcInfo next;
        private int pid;
        private String processName;
        private int sceneId;
        private int threshold;
        private int uid;

        public DelayGcInfo(String processName, int appPid, int appUid, int heapThreshold, int scene) {
            this.processName = processName;
            this.uid = appUid > 0 ? appUid : DelayGCPolicy.getApplicationUid(processName);
            this.pid = appPid > 0 ? appPid : DelayGCPolicy.getPid(this.uid, processName);
            this.threshold = heapThreshold;
            this.sceneId = scene;
        }

        public static DelayGcInfo obtain(String processName, int appPid, int appUid, int heapThreshold, int scene) {
            if (sPool != null) {
                DelayGcInfo r = sPool;
                sPool = r.next;
                r.next = null;
                sPoolSize--;
                r.setDelayGcInfo(processName, appPid, appUid, heapThreshold, scene);
                return r;
            }
            return new DelayGcInfo(processName, appPid, appUid, heapThreshold, scene);
        }

        private void setDelayGcInfo(String processName, int appPid, int appUid, int heapThreshold, int scene) {
            this.processName = processName;
            this.uid = appUid;
            this.pid = appPid;
            this.threshold = heapThreshold;
            this.sceneId = scene;
        }

        public void recycle() {
            if (sPoolSize < 5) {
                this.next = sPool;
                sPool = this;
                sPoolSize++;
            }
        }

        public String toString() {
            return "{" + this.uid + " " + this.pid + " " + this.processName + " threshold=" + this.threshold + " sceneId=" + this.sceneId + ")}";
        }
    }
}
