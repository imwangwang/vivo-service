package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.qos.util.RTUtils;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class RTPolicy extends BasePolicy implements ISceneListener {
    public RTPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        if (DeviceUtils.isQCOM() || "MTK6989".equals(DeviceUtils.getPlatform()) || "MTK6769".equals(DeviceUtils.getPlatform()) || "MTK6991".equals(DeviceUtils.getPlatform()) || "MTK6835".equals(DeviceUtils.getPlatform()) || "MTK6878".equals(DeviceUtils.getPlatform())) {
            QoSManager.getInstance().registerScene(2, this);
        }
        if (!Platform.isTwoBigcoreDevice()) {
            QoSManager.getInstance().registerScene(1, this);
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        if (DeviceUtils.isQCOM() || "MTK6989".equals(DeviceUtils.getPlatform()) || "MTK6769".equals(DeviceUtils.getPlatform()) || "MTK6991".equals(DeviceUtils.getPlatform()) || "MTK6835".equals(DeviceUtils.getPlatform()) || "MTK6878".equals(DeviceUtils.getPlatform())) {
            QoSManager.getInstance().unRegisterScene(2, this);
        }
        if (!Platform.isTwoBigcoreDevice()) {
            QoSManager.getInstance().unRegisterScene(1, this);
        }
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        int[] tidList;
        if (sceneId != 2) {
            if (sceneId == 1) {
                if (type == 4 || type == 3 || type == 2) {
                    RTUtils.setThreadRT(begin, 6, 1, 300, pid, pid);
                    return;
                }
                return;
            }
            return;
        }
        if (type == 1 && !checkScrollRTPolicy(pid)) {
            VSlog.d(this.TAG, "scroll. setProcessUIBoost pid:" + pid + " pkgName:" + pkgName + " begin:" + begin);
            ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
            int renderThreadTid = processInfo != null ? processInfo.mParent.getRenderThreadTid() : -1;
            if (renderThreadTid > 0) {
                tidList = new int[]{pid, renderThreadTid};
            } else {
                int[] tidList2 = {pid};
                tidList = tidList2;
            }
            RTUtils.setThreadRT(begin, 6, 1, 2000, pid, tidList);
            return;
        }
        if (type == 0 && begin && SceneStateManager.getSystemUiPid() == pid) {
            VSlog.d(this.TAG, "focus systemUI. setProcessUIBoost pid:" + pid + " pkgName:" + pkgName);
            RTUtils.setThreadRT(true, 6, 1, 1000, pid, pid);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    private boolean checkScrollRTPolicy(int pid) {
        return SceneStateManager.getInstance().hasState(3) || (SceneStateManager.getInstance().hasState(4) && !"com.tencent.mm".equals(SceneStateManager.getFocusAppPkg()));
    }

    public void notifyARChanged(boolean begin, int pid, int renderTid) {
        try {
            VSlog.d(this.TAG, "AR  begin = " + begin + ", pid  = " + pid + ", renderTid  = " + renderTid);
            RTUtils.setThreadRT(begin, 7, 2, 0, pid, renderTid);
        } catch (Exception e) {
            VSlog.e(this.TAG, "failed!!!", e);
        }
    }
}
