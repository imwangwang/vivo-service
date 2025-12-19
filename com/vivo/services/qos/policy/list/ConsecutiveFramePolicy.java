package com.vivo.services.qos.policy.list;

import android.app.IApplicationThread;
import android.content.Context;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.view.MotionEvent;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.VspaConfigs;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.util.JniTool;
import java.io.File;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ConsecutiveFramePolicy extends BasePolicy implements ISceneListener {
    private static final int ACTIVITY_SWITCH_WAITING_TIME = 3000;
    public static final int BINDER_CODE_SET_CONFIGS = 20240605;
    private static final String BUNDLE_KEY_CONSECUTIVE_FRAME_POLICY_ENABLED = "ConsecutiveFramePolicyEnabled";
    private static final int ConsecutiveFrame_ID_END = 2;
    private static final int ConsecutiveFrame_ID_START = 1;
    private static final int MOTION_WAITING_TIME = 1000;
    private static final int POLICY_INDEX_LOAD_AWARE = 32;
    private static final int SCENE_ID_KERNEL_CONSECUTIVE_FRAME = 0;
    private int LAUCH_WAITING_TIME;
    private boolean mAccelerating;
    private boolean mFlingOrScroll;
    private long mLauchTime;
    private long mMotionTime;
    private long mSwitchTime;
    public static final boolean SUPPORT_SCENE_NOTIFY = new File("/proc/fas/scene").exists();
    private static int DEFAULT_POLICY_SWITCH = SystemProperties.getInt(ISystemPropKey.QOS_CONSECUTIVE_FRAME_POLICY, 29);
    private static final ArrayMap<String, Integer> sActivityPolicy = new ArrayMap<>();

    public ConsecutiveFramePolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mLauchTime = 0L;
        this.mMotionTime = 0L;
        this.mSwitchTime = 0L;
        this.mFlingOrScroll = false;
        this.LAUCH_WAITING_TIME = 1000;
        this.mAccelerating = false;
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(1, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    public void notifyConsecutiveFrame(boolean start) {
        IBinder remote;
        SceneStateManager.getInstance();
        final int pid = SceneStateManager.getFocusAppPid();
        final int begin = start ? 1 : 2;
        SceneStateManager.getInstance();
        final String packageName = SceneStateManager.getFocusAppPkg();
        SceneStateManager.getInstance();
        final String activityName = SceneStateManager.getFocusAppActivity();
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
        final int renderThreadTid = processInfo != null ? processInfo.mParent.getRenderThreadTid() : -1;
        long mCurrentTime = SystemClock.elapsedRealtime();
        boolean isLauch = mCurrentTime - this.mLauchTime >= ((long) this.LAUCH_WAITING_TIME);
        boolean isMotion = mCurrentTime - this.mMotionTime >= 1000;
        boolean isActivitySwitch = mCurrentTime - this.mSwitchTime >= 3000;
        int policySwitch = getConfig(packageName);
        VSlog.i(this.TAG, "notifyConsecutiveFrame pid :" + pid + " packageName:" + packageName + " start: " + start + "policySwitch :" + policySwitch);
        if (SUPPORT_SCENE_NOTIFY && isConsecutiveFrame(start, this.mFlingOrScroll, isLauch, isMotion, isActivitySwitch, policySwitch)) {
            VSlog.i(this.TAG, "notifyConsecutiveFrameToKernel");
            this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.policy.list.ConsecutiveFramePolicy$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$notifyConsecutiveFrame$0(pid, begin, packageName, activityName, renderThreadTid);
                }
            });
            this.mAccelerating = start;
            Bundle settings = new Bundle();
            settings.putBoolean(BUNDLE_KEY_CONSECUTIVE_FRAME_POLICY_ENABLED, start);
            IApplicationThread thread = processInfo.mParent.mThread;
            if (thread != null && (remote = thread.asBinder()) != null) {
                Parcel data = Parcel.obtain();
                try {
                    data.writeBundle(settings);
                    remote.transact(20240605, data, null, 1);
                } catch (Exception e) {
                } catch (Throwable th) {
                    data.recycle();
                    throw th;
                }
                data.recycle();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyConsecutiveFrame$0(int pid, int begin, String packageName, String activityName, int renderThreadTid) {
        notifyConsecutiveFrameToKernel(pid, begin, packageName, activityName, true, renderThreadTid);
    }

    private boolean isConsecutiveFrame(boolean start, boolean isFlingOrScroll, boolean isLauch, boolean isMotion, boolean isActivitySwitch, int policySwitch) {
        return start ? !isFlingOrScroll && isLauch && isMotion && isActivitySwitch && policySwitch == 61 : this.mAccelerating;
    }

    public void notifySlideStatusToConsecutiveFrame(boolean start) {
        this.mFlingOrScroll = start;
    }

    public void initConfig(Bundle bundle) {
        ArrayList<String> GrabTicketsList = bundle.getStringArrayList(VspaConfigs.KEY_GRAB_TICKETS);
        if (GrabTicketsList != null) {
            Iterator<String> it = GrabTicketsList.iterator();
            while (it.hasNext()) {
                String list = it.next();
                if (!TextUtils.isEmpty(list)) {
                    Integer currentSwitch = sActivityPolicy.getOrDefault(list, Integer.valueOf(DEFAULT_POLICY_SWITCH));
                    int policySwitch = currentSwitch != null ? currentSwitch.intValue() : DEFAULT_POLICY_SWITCH;
                    sActivityPolicy.put(list, Integer.valueOf(policySwitch | 32));
                }
            }
        }
    }

    private int getConfig(String packageName) {
        ArrayMap<String, Integer> configMap;
        if (!TextUtils.isEmpty(packageName) && (configMap = sActivityPolicy) != null) {
            Integer config = null;
            if (0 == 0) {
                Integer config2 = configMap.get(packageName);
                config = config2;
            }
            if (config != null) {
                return config.intValue();
            }
            if (configMap == sActivityPolicy) {
                return DEFAULT_POLICY_SWITCH;
            }
            return -1;
        }
        return -1;
    }

    public void notifyMotionEvent(MotionEvent event) {
        this.mMotionTime = SystemClock.elapsedRealtime();
    }

    private void notifyApplauchTimeToConsecutiveFrame() {
        this.mLauchTime = SystemClock.elapsedRealtime();
    }

    private void notifyActivitySwichTimeToConsecutiveFrame() {
        this.mSwitchTime = SystemClock.elapsedRealtime();
    }

    private void notifyConsecutiveFrameToKernel(int pid, int start, String packageName, String activityName, boolean hardwareAccelerated, int renderThreadTid) {
        try {
            try {
                String msg = "notifyScene sceneId:0 pid:" + pid + " start:" + start + " renderThreadTid:" + renderThreadTid + " packageName:" + packageName + " activityName:" + activityName;
                VSlog.i(this.TAG, msg);
                Trace.traceBegin(64L, msg);
                JniTool.notifyScene(0, pid, renderThreadTid, start, DEFAULT_POLICY_SWITCH, -1, -1, -1, -1, -1L, -1);
            } catch (Exception e) {
                VSlog.e(this.TAG, "notifySceneToKernel failed!!!", e);
            }
        } finally {
            Trace.traceEnd(64L);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int startType, String reason, long timeout) {
        if (sceneId != 1 || !begin) {
            return;
        }
        ModifyWaitingTime(begin, startType);
        if (startType == 4) {
            notifyActivitySwichTimeToConsecutiveFrame();
        } else {
            notifyApplauchTimeToConsecutiveFrame();
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    private void ModifyWaitingTime(boolean begin, int startType) {
        if (startType == 1 && begin) {
            this.LAUCH_WAITING_TIME = 3000;
            return;
        }
        if (startType == 2 && begin) {
            this.LAUCH_WAITING_TIME = 1000;
        } else if (startType == 3 && begin) {
            this.LAUCH_WAITING_TIME = 2000;
        } else {
            this.LAUCH_WAITING_TIME = 0;
        }
    }
}
