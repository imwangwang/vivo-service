package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import com.android.server.am.frozen.policy.BenchMarkMode;
import com.android.server.am.frozen.policy.SceneFreezer;
import com.android.server.am.frozen.state.SystemState;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Locale;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FreezerPolicy extends BasePolicy implements ISceneListener {
    private static final int DEFAULT_FREEZE_TIMEOUT = 4000;
    private static final int MAX_FREEZE_TIMEOUT_FOR_CAMERA = 5000;
    private final SceneFreezer mSceneFreezer;

    public FreezerPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
        this.mSceneFreezer = SceneFreezer.getInstance();
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void active() {
        QoSManager.getInstance().registerScene(1, this);
        QoSManager.getInstance().registerScene(8, this);
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.policy.BasePolicy
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        if (sceneId == 1 && type == 7) {
            BenchMarkMode.getInstance().setContinousStartScene(begin);
            return;
        }
        if (type != 4) {
            if (sceneId == 8 && type == 0) {
                String requestReason = "3rd camera open";
                if (!begin) {
                    requestReason = "3rd camera close";
                }
                setFreezeForCamera(begin, 3000, requestReason);
                return;
            }
            onStateChanged(sceneId, begin, pkgName, uid, type, reason, timeout);
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void setFreezeForCamera(boolean begin, int timeout, String reason) {
        VSlog.i(this.TAG, "setFreezeForCamera begin:" + begin + " timeout:" + timeout + " reason:" + reason);
        if (SystemState.isQuickFrozenPause) {
            VSlog.i(this.TAG, "skip setFreezeForCamera for EasyShare!");
        } else {
            if (timeout > 5000) {
                return;
            }
            if (begin) {
                this.mSceneFreezer.requestFreeze(SceneFreezer.SCENE_CAMERA, reason, timeout);
            } else {
                this.mSceneFreezer.requestThaw(SceneFreezer.SCENE_CAMERA, reason);
            }
        }
    }

    private void onStateChanged(int sceneId, boolean begin, String pkgName, int uid, int type, String reason, long timeout) {
        VSlog.i(this.TAG, String.format(Locale.US, "%s [%s], pkgName=%s, uid=%d, reason=%s", begin ? "enter" : "exit", Integer.valueOf(sceneId), pkgName, Integer.valueOf(uid), reason));
        if (SystemState.isQuickFrozenPause) {
            VSlog.i(this.TAG, "skip SceneFreezer for EasyShare!");
            return;
        }
        if (TextUtils.isEmpty(pkgName) || uid < 1000 || sceneId != 1 || type == 5) {
            return;
        }
        if (!begin) {
            this.mSceneFreezer.requestThaw(SceneFreezer.SCENE_APP_START, reason);
            this.mSceneFreezer.setExemptedApp(null, -1);
        } else {
            this.mSceneFreezer.setExemptedApp(pkgName, uid);
            this.mSceneFreezer.requestFreeze(SceneFreezer.SCENE_APP_START, reason, 4000L);
        }
    }
}
