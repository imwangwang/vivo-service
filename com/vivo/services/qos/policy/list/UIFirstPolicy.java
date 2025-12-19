package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import com.android.server.ThreadPriorityBooster;
import com.android.server.display.color.displayenhance.MTKMFRCController;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.QoSUtils;
import com.vivo.services.qos.util.RTUtils;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.util.JniTool;
import com.vivo.services.vboost.event.EventManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class UIFirstPolicy extends BasePolicy implements ISceneListener {
    private static final int UPSLIDE_EVENT_RECENTS_START_SMALL_WINDOW = 115;
    private static final int UPSLIDE_EVENT_RECENTS_START_SPLITSCREEN = 117;
    private static final int UPSLIDE_EVENT_SIDE_BAR_SMALL_WINDOW_START_APP = 113;
    private static final int UPSLIDE_EVENT_SIDE_CALLBACK = 118;
    private static final int UPSLIDE_EVENT_SWIPE_UP_TO_START_SMALL_WINDOW = 114;
    private static final int UPSLIDE_EVENT_SWIPE_UP_TO_START_SPLITSCREEN = 116;
    private static final int UPSLIDE_EVENT_THREE_FINGER_SWIPE_DOWN_TO_SCREENSHOT = 111;
    private static final int UPSLIDE_EVENT_THREE_FINGER_SWIPE_UP_TO_SPLITSCREEN = 112;
    private static final int UPSLIDE_EVENT_UX_PRIO = 110;
    private final AbsVivoPerfManager mPerf;
    private int mSmartMultiWindowPid;
    private int mSpeedScreenShotPid;
    private static final int[] BOOST_PART_CORES = {1082130432, 2400, 1082130688, 2000};
    private static final int[] BOOST_PARA_ALL_CORES = {MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_1, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_0, 4095, MTKMFRCController.PERF_RES_CPUFREQ_MAX_CLUSTER_2, 4095, 1082130432, 4095, 1082130688, 4095, 1082130944, 4095};
    private static final int[] GPU_FREQ = {MTKMFRCController.PERF_RES_GPU_FREQ_MIN, 3};
    private static final int[] GPU_FREQ_LIMIT_SF_AFFINITY = {MTKMFRCController.PERF_RES_GPU_FREQ_MIN, 0, MTKMFRCController.PERF_RES_GPU_FREQ_MAX, 0, -268172288, 3, QoSConstants.VPERF_VIVO_CPU_LIMIT_CONTROL, 88000006};

    public UIFirstPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mPerf = ((VivoFrameworkFactory) Objects.requireNonNull(VivoFrameworkFactory.getFrameworkFactoryImpl())).getVivoPerfManager((Context) null);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    public void active() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void onUiFirstMessageScene(boolean begin, int eventId, int callingUid, int callingPid, int appPid, String appPkgName, int appTid, int type, long time) {
        if (QoSConfigManager.sUiFirstSupport) {
            if (eventId != EventManager.EVENT_ID_LAUNCHER_SWIPE_TO_HIBOARD) {
                if (eventId != EventManager.EVENT_ID_LAUNCHER_SWIPE_DOWN_TO_GLOBAL_SEARCH) {
                    if (eventId != EventManager.EVENT_ID_UPSLIDE_START_APP) {
                        if (eventId == EventManager.EVENT_ID_SMART_MULTI_WINDOW) {
                            ThreadPriorityBooster.setSvpThread(appTid, 3, begin);
                            return;
                        }
                        return;
                    }
                    onGestureUpslide(begin, callingUid, callingPid, appTid, appPkgName, time, type);
                    return;
                }
                onLauncherSwipeToGlobalSearch(begin);
                return;
            }
            onLauncherSwipeToHiboard(begin);
            return;
        }
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "not support UiFirst");
        }
    }

    public void onSlideUpSceneBoost(int routeId, int actionId, String target) {
        if (QoSConfigManager.DEBUG) {
            VSlog.i(this.TAG, String.format("onSlideUpSceneBoost routeId=%d,actionId=%d,target=%s", Integer.valueOf(routeId), Integer.valueOf(actionId), target));
        }
        int wallpaperPid = SceneStateManager.getWallpaperProcessPid();
        String wallpaperPkgName = SceneStateManager.getWallpaperProcessName();
        boolean isLiveWallpaper = wallpaperPid > 0 && !"com.android.systemui".equals(wallpaperPkgName);
        VSlog.d(this.TAG, "onSlideUpSceneBoost: isLiveWallpaper=" + isLiveWallpaper + " wallpaperPid=" + wallpaperPid);
        switch (actionId) {
            case 1:
                if (routeId == 1) {
                    if (QoSUtils.SUPPORT_QOS && isLiveWallpaper) {
                        QoSUtils.setThreadQoS(wallpaperPid, 1, true);
                        break;
                    }
                } else if (routeId == 3 && QoSUtils.SUPPORT_QOS && isLiveWallpaper) {
                    QoSUtils.setThreadQoS(wallpaperPid, 1, false);
                    break;
                }
                break;
            case 2:
                if (routeId == 1) {
                    if (QoSUtils.SUPPORT_QOS && isLiveWallpaper) {
                        QoSUtils.setThreadQoS(wallpaperPid, 1, true);
                        break;
                    }
                } else if (routeId == 3 && QoSUtils.SUPPORT_QOS && isLiveWallpaper) {
                    QoSUtils.setThreadQoS(wallpaperPid, 1, false);
                    break;
                }
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onLauncherSwipeToHiboard(boolean begin) {
        int pid = SceneStateManager.getHiBoardPid();
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "onLauncherSwipeToHiboard begin=" + begin + " pid=" + pid);
        }
        if (!begin) {
            boolean hasMessage = this.mScheduler.hasMessages(1);
            if (hasMessage) {
                this.mScheduler.removeMessages(1);
            }
            this.mPerf.perfLockRelease();
        } else {
            int[] list = IntStream.concat(IntStream.of(BOOST_PARA_ALL_CORES), IntStream.of(GPU_FREQ_LIMIT_SF_AFFINITY)).toArray();
            this.mPerf.perfLockAcquire(1500, list);
            this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(1), 1500L);
        }
        if (pid > 0) {
            ThreadPriorityBooster.setSvpThread(pid, 3, begin);
        }
    }

    private void onLauncherSwipeToGlobalSearch(boolean begin) {
        int[] tidList;
        int pid = SceneStateManager.getsGlobalSearchPid();
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "onLauncherSwipeToGlobalSearch begin=" + begin + " pid=" + pid);
        }
        if (pid <= 0) {
            VSlog.d(this.TAG, "return globalsearch must exist");
            return;
        }
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
        int renderThreadTid = processInfo != null ? processInfo.mParent.getRenderThreadTid() : -1;
        if (renderThreadTid > 0) {
            tidList = new int[]{pid, renderThreadTid};
        } else {
            int[] tidList2 = {pid};
            tidList = tidList2;
        }
        RTUtils.setThreadRT(begin, 6, 1, 2000, pid, tidList);
        if (begin) {
            int[] list = IntStream.concat(IntStream.of(BOOST_PARA_ALL_CORES), IntStream.of(GPU_FREQ)).toArray();
            this.mPerf.perfLockAcquire(2000, list);
        } else {
            this.mPerf.perfLockRelease();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onUpslideDownToScreenShot(boolean begin, int pid, String packageName) {
        if (pid == 0) {
            this.mSpeedScreenShotPid = getProcessPid(pid, packageName, QoSConstants.PROCESS_NAME_SCREEN_SHOT);
        }
        if (this.mSpeedScreenShotPid <= 0) {
            VSlog.d(this.TAG, "return screenshot must exist");
            return;
        }
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "onUpslideDownToScreenShot begin=" + begin + " pid=" + this.mSpeedScreenShotPid + " packageName=" + packageName);
        }
        if (begin) {
            int[] bigCoreData = Platform.getBigCore();
            if (bigCoreData != null) {
                JniTool.setAffinity(this.mSpeedScreenShotPid, bigCoreData[0], bigCoreData[1]);
            }
            this.mPerf.perfLockAcquire(200, BOOST_PART_CORES);
            this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(2, pid, 0, packageName), 1000L);
        } else {
            boolean hasMessage = this.mScheduler.hasMessages(2);
            if (hasMessage) {
                this.mScheduler.removeMessages(2);
            }
            JniTool.setAffinity(this.mSpeedScreenShotPid, 0, 7);
            this.mPerf.perfLockRelease();
        }
        ThreadPriorityBooster.setSvpThread(pid, 3, begin);
    }

    private void onGestureUpslide(boolean begin, int callingUid, int callingPid, int tid, String packageName, long time, int type) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "onGestureUpslide begin=" + begin + " callingUid=" + callingUid + " callingPid=" + callingPid + " tid=" + tid + " packageName=" + packageName + " time=" + time + " type=" + type);
        }
        if (type == 110) {
            ThreadPriorityBooster.setSvpThread(tid, 3, true);
            return;
        }
        if (type == 111) {
            onUpslideDownToScreenShot(true, this.mSpeedScreenShotPid, packageName);
            return;
        }
        if (type == 112 || type == 113 || type == 114 || type == 115 || type == 116 || type == 117) {
            this.mSmartMultiWindowPid = getProcessPid(tid, packageName, packageName);
            if (begin) {
                this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(3, this.mSmartMultiWindowPid, 1), 1000L);
            } else {
                boolean hasMessage = this.mScheduler.hasMessages(3);
                if (hasMessage) {
                    this.mScheduler.removeMessages(3);
                }
            }
            QoSUtils.setProcessQoS(this.mSmartMultiWindowPid, 1, begin);
        }
    }

    private int getProcessPid(int pid, String packageName, String processName) {
        List<ProcessInfo> processInfos;
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
        if (processInfo != null || TextUtils.isEmpty(packageName) || TextUtils.isEmpty(processName) || (processInfos = AppManager.getInstance().getProcessInfoListForPkgName(packageName)) == null || processInfos.isEmpty()) {
            return pid;
        }
        for (ProcessInfo info : processInfos) {
            if (info.mProcName.equals(processName)) {
                int tempPid = info.mPid;
                return tempPid;
            }
        }
        return pid;
    }

    private final class H extends Handler {
        private static final int MSG_CANCEL_HIBOARD = 1;
        private static final int MSG_CANCEL_QOS = 3;
        private static final int MSG_CANCEL_SCREEN_SHOT = 2;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int what = msg.what;
            if (what == 1) {
                UIFirstPolicy.this.onLauncherSwipeToHiboard(false);
            } else if (what == 2) {
                UIFirstPolicy.this.onUpslideDownToScreenShot(false, msg.arg1, (String) msg.obj);
            } else if (what == 3) {
                QoSUtils.setProcessQoS(msg.arg1, msg.arg2, false);
            }
        }
    }
}
