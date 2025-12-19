package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import com.vivo.gamewatch.common.GameWatchManager;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class StateToGameWatchPolicy extends BasePolicy implements ISceneListener {
    public StateToGameWatchPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(6, this);
        QoSManager.getInstance().registerScene(7, this);
        QoSManager.getInstance().registerScene(8, this);
        QoSManager.getInstance().registerScene(4, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(6, this);
        QoSManager.getInstance().unRegisterScene(7, this);
        QoSManager.getInstance().unRegisterScene(8, this);
        QoSManager.getInstance().unRegisterScene(4, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 6 && uid > 1000 && pid > 0 && !TextUtils.isEmpty(pkgName) && ("audio".equals(reason) || "record".equals(reason))) {
            if ("audio".equals(reason)) {
                distributeSceneToGameWatch(sceneId, begin, pid, pkgName);
                return;
            }
            return;
        }
        if (!TextUtils.isEmpty(pkgName) && (sceneId == 7 || sceneId == 8)) {
            distributeSceneToGameWatch(sceneId, begin, pid, pkgName);
        } else if (sceneId == 4 && SceneConstants.GAME_REASON_LIVE_GAME.equals(reason)) {
            distributeSceneToGameWatch(24, begin, pid, pkgName);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void notifyVirtualDisplayDeviceChanged(String packageName, int uid, boolean created) {
        if (TextUtils.isEmpty(packageName) || packageName.contains(PivotConstant.PKG_KING_HONOR)) {
            return;
        }
        ProcessInfo pi = AppManager.getInstance().getProcessInfo(uid, packageName);
        if (pi != null && pi.isSystemApp()) {
            return;
        }
        GameWatchManager.getInstance().gather("qosscene", new Object[]{23, Boolean.valueOf(created), Integer.valueOf(uid), packageName});
    }

    public void distributeSceneToGameWatch(int sceneId, boolean hasState, int pid, String pkgName) {
        GameWatchManager.getInstance().gather("qosscene", new Object[]{Integer.valueOf(sceneId), Boolean.valueOf(hasState), Integer.valueOf(pid), pkgName});
    }
}
