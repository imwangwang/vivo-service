package com.vivo.services.vboost.scene;

import android.os.Bundle;
import android.os.Handler;
import com.vivo.services.vboost.VBoostThread;
import java.util.concurrent.atomic.AtomicBoolean;

/* loaded from: classes.dex */
public abstract class BaseScene {
    private final SceneManager mManager;
    private final int mSceneId;
    private final AtomicBoolean mStart = new AtomicBoolean();
    private final Handler mHandler = VBoostThread.getVBoostHandler();

    public abstract String getSceneName();

    protected abstract void onStart();

    protected abstract void onStop();

    public BaseScene(SceneManager manager, int sceneId) {
        this.mManager = manager;
        this.mSceneId = sceneId;
    }

    public int getSceneId() {
        return this.mSceneId;
    }

    public void notifyRegister() {
        synchronized (this.mStart) {
            if (this.mStart.get()) {
                return;
            }
            this.mStart.set(true);
            onStart();
        }
    }

    public void notifyUnRegister() {
        synchronized (this.mStart) {
            if (this.mStart.get()) {
                this.mStart.set(false);
                onStop();
            }
        }
    }

    protected void onSceneCallback(final Bundle params) {
        if (this.mManager != null && params != null && params.keySet().size() > 0) {
            this.mHandler.post(new Runnable() { // from class: com.vivo.services.vboost.scene.BaseScene.1
                @Override // java.lang.Runnable
                public void run() {
                    BaseScene.this.mManager.onSceneCallback(BaseScene.this.mSceneId, params);
                }
            });
        }
    }
}
