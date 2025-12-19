package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.RmsSceneProxy;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.WindowRequestManager;
import com.vivo.services.rms.sdk.Consts;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class StateToRMSPolicy extends BasePolicy implements ISceneListener {
    private static final long DEFAULT_DEFER_TIME = 5000;
    private final LinkedHashMap<String, Long> mAnimationHandles;
    private final AppManager mAppManager;

    public StateToRMSPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mAnimationHandles = new LinkedHashMap<>();
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
        this.mAppManager = AppManager.getInstance();
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(6, this);
        QoSManager.getInstance().registerScene(2, this);
        QoSManager.getInstance().registerScene(4, this);
        QoSManager.getInstance().registerScene(11, this);
        QoSManager.getInstance().registerScene(1, this);
        QoSManager.getInstance().registerScene(3, this);
        QoSManager.getInstance().registerScene(9, this);
        QoSManager.getInstance().registerScene(5, this);
        QoSManager.getInstance().registerScene(8, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(6, this);
        QoSManager.getInstance().unRegisterScene(2, this);
        QoSManager.getInstance().unRegisterScene(4, this);
        QoSManager.getInstance().unRegisterScene(11, this);
        QoSManager.getInstance().unRegisterScene(1, this);
        QoSManager.getInstance().unRegisterScene(3, this);
        QoSManager.getInstance().unRegisterScene(9, this);
        QoSManager.getInstance().unRegisterScene(5, this);
        QoSManager.getInstance().unRegisterScene(8, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        int sceneId2;
        int mask;
        Bundle bundle = new Bundle();
        if (sceneId != 6 || uid <= 1000 || pid <= 0 || TextUtils.isEmpty(pkgName) || (!"audio".equals(reason) && !"record".equals(reason))) {
            if (sceneId != 5) {
                if (sceneId != 2) {
                    if (sceneId != 1) {
                        if (sceneId == 3 || sceneId == 9) {
                            bundle.putString("activityName", SceneStateManager.getFocusAppActivity());
                        }
                    } else {
                        bundle.putInt(QoSConstants.BUNDLE_KEY_START_TYPE, type);
                        bundle.putString("activityName", SceneStateManager.getFocusAppActivity());
                    }
                } else {
                    return;
                }
            } else {
                bundle.putInt("mode", type);
                updateSmartWindowState(pid, type, pkgName, begin, reason);
            }
            sceneId2 = sceneId;
        } else {
            if ("audio".equals(reason)) {
                sceneId2 = sceneId;
                mask = 2;
            } else {
                sceneId2 = 16;
                mask = 1;
            }
            stateChanged(begin, uid, pid, pkgName, mask, reason);
        }
        bundle.putInt("uid", uid);
        bundle.putInt("pid", pid);
        bundle.putString("pkg", pkgName);
        bundle.putString("reason", reason);
        distributeSceneToRms(sceneId2, begin, bundle);
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
        if (sceneId == 2 && data != null) {
            distributeSceneToRms(sceneId, data.getBoolean("begin"), data);
        }
    }

    public void onProcessDied(int pid) {
        if (pid > 0) {
            this.mScheduler.removeMessages(pid, 2);
            this.mScheduler.removeMessages(pid, 1);
        }
    }

    public void notifyDownLoadState(int uid, boolean isDownload) {
        Bundle bundle = new Bundle();
        bundle.putInt("uid", uid);
        distributeSceneToRms(20, isDownload, bundle);
    }

    public void showWindow(int pid, boolean show) {
        Bundle bundle = new Bundle();
        bundle.putInt("pid", pid);
        distributeSceneToRms(22, show, bundle);
    }

    public void notifyEasyShareState(boolean pause) {
        distributeSceneToRms(21, pause, null);
    }

    public void notifyExitContinueStart() {
        distributeSceneToRms(23, false, null);
    }

    public void distributeSceneToRefreshRateManager(boolean begin, int displayId, String reason) {
        if (!GlobalConfigs.isFeatureSupported()) {
            return;
        }
        long handle = -1;
        if (this.mAnimationHandles.containsKey(reason)) {
            handle = this.mAnimationHandles.get(reason).longValue();
        }
        if (handle > 0) {
            WindowRequestManager.getInstance().releaseRefreshRate(handle);
            handle = -1;
        }
        if (begin) {
            handle = WindowRequestManager.getInstance().onTransitionStart(displayId, reason, 3000);
        }
        this.mAnimationHandles.put(reason, Long.valueOf(handle));
    }

    private void stateChanged(boolean begin, int uid, int pid, String pkgName, int mask, String type) {
        if (begin) {
            if (this.mScheduler.hasMessages(pid, type)) {
                this.mScheduler.removeMessages(pid, type);
                return;
            } else {
                this.mAppManager.updateWorkingStateForProcess(pkgName, uid, pid, mask, true);
                return;
            }
        }
        ProcessInfo processInfo = this.mAppManager.getProcessInfo(pid);
        if (processInfo != null && processInfo.mUid == uid) {
            this.mScheduler.removeMessages(pid, Integer.valueOf(mask));
            this.mScheduler.sendMessageDelayed(Message.obtain(this.mScheduler, pid, mask, uid, type), 5000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateState(int pid, int mask, int uid) {
        ProcessInfo processInfo = this.mAppManager.getProcessInfo(pid);
        if (processInfo != null && uid == processInfo.mUid) {
            this.mAppManager.updateWorkingStateForProcess(processInfo.mPkgName, processInfo.mUid, pid, mask, false);
        }
    }

    private void updateSmartWindowState(final int pid, final int mode, String pkgName, boolean begin, String reason) {
        GlobalConfigs.updateSmartWindowState(pid, mode, begin);
        if (begin) {
            if (Consts.ProcessStates.VISIBLE_NAME.equals(reason)) {
                GameOptManager.fullScreen2smartWindow(pkgName, pid);
            }
            ProcessInfo pi = this.mAppManager.getProcessInfo(pid);
            if (pi == null) {
                this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.policy.list.StateToRMSPolicy$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$updateSmartWindowState$0(pid, mode);
                    }
                }, 1000L);
                return;
            }
        } else {
            if (Consts.ProcessStates.VISIBLE_NAME.equals(reason)) {
                GameOptManager.smartWindow2fullScreen(pkgName, pid);
            }
            if (!"com.vivo.smartmultiwindow".equals(pkgName)) {
                this.mScheduler.removeCallbacks(new Runnable() { // from class: com.vivo.services.qos.policy.list.StateToRMSPolicy$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$updateSmartWindowState$1(pid, mode);
                    }
                });
            }
        }
        setSmartWindowForProcessInfo(pid, mode, begin);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateSmartWindowState$0(int pid, int mode) {
        setSmartWindowForProcessInfo(pid, mode, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$updateSmartWindowState$1(int pid, int mode) {
        setSmartWindowForProcessInfo(pid, mode, true);
    }

    private void setSmartWindowForProcessInfo(int pid, int mode, boolean start) {
        ProcessInfo pi = this.mAppManager.getProcessInfo(pid);
        if (pi == null) {
            return;
        }
        synchronized (this.mAppManager) {
            try {
                if (mode == 106) {
                    this.mAppManager.setFreeFormLocked(pi, start);
                } else if (mode == 6) {
                    this.mAppManager.setSplitScreenLocked(pi, start);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    private void distributeSceneToRms(final int sceneId, final boolean hasState, final Bundle bundle) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "distributeSceneToRms scene:" + getSceneName(sceneId) + ", hasState:" + hasState + ", bundle:" + bundle);
        }
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.StateToRMSPolicy$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                RmsSceneProxy.getInstance().scheduleNotifySceneState(sceneId, hasState, bundle);
            }
        });
    }

    private String getSceneName(int sceneId) {
        switch (sceneId) {
            case 1:
                return "app_start";
            case 2:
                return "scroll";
            case 3:
                return "animation";
            case 5:
                return "smart_window";
            case 6:
                return "audio";
            case 8:
                return "camera";
            case 9:
                return "scan";
            case 20:
                return "download";
            case 21:
                return "easy_share";
            case 22:
                return "float_window";
            case 23:
                return "continous_start";
            default:
                return "unKnow";
        }
    }

    private final class H extends Handler {
        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int pid = msg.what;
            if (pid > 0) {
                int mask = msg.arg1;
                int uid = msg.arg2;
                if (mask > 0) {
                    StateToRMSPolicy.this.updateState(pid, mask, uid);
                }
            }
        }
    }
}
