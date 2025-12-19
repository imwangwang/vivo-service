package com.vivo.services.vboost.scene.lists;

import android.os.Bundle;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.vboost.VBoostManager;
import com.vivo.services.vboost.scene.BaseScene;
import com.vivo.services.vboost.scene.SceneManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppLaunchTimeScene extends BaseScene implements VBoostManager.ISceneState {
    private static final String TAG = "VBoost[AppLaunchTimeScene]";

    public AppLaunchTimeScene(SceneManager manager, int sceneId) {
        super(manager, sceneId);
    }

    @Override // com.vivo.services.vboost.scene.BaseScene
    public String getSceneName() {
        return "AppLaunchTimeScene";
    }

    @Override // com.vivo.services.vboost.scene.BaseScene
    protected void onStart() {
        VSlog.d(TAG, "onStart");
        VBoostManager.getInstance().registerSceneListeners(getSceneId(), this);
        QoSInjectorImpl.getInstance().setQoSTestEnable(true);
    }

    @Override // com.vivo.services.vboost.scene.BaseScene
    protected void onStop() {
        VSlog.d(TAG, "onStop");
        VBoostManager.getInstance().unRegisterSceneListeners(getSceneId(), this);
        QoSInjectorImpl.getInstance().setQoSTestEnable(false);
    }

    @Override // com.vivo.services.vboost.VBoostManager.ISceneState
    public void onSceneState(int sceneId, Bundle params) {
        if (sceneId == getSceneId() && params != null && params.keySet().size() > 0) {
            onSceneCallback(params);
        }
    }
}
