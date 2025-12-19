package com.vivo.services.qos.scene;

import android.content.Context;
import android.os.Handler;
import android.os.Process;
import android.util.SparseArray;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.scene.list.ActivityStartScene;
import com.vivo.services.qos.scene.list.AnimationScene;
import com.vivo.services.qos.scene.list.AppStartInterruptScene;
import com.vivo.services.qos.scene.list.AudioScene;
import com.vivo.services.qos.scene.list.BluetoothScene;
import com.vivo.services.qos.scene.list.CameraScene;
import com.vivo.services.qos.scene.list.CarNetScene;
import com.vivo.services.qos.scene.list.CompileScene;
import com.vivo.services.qos.scene.list.FaceUnlockScene;
import com.vivo.services.qos.scene.list.FingerUnlockScene;
import com.vivo.services.qos.scene.list.GPSScene;
import com.vivo.services.qos.scene.list.GameScene;
import com.vivo.services.qos.scene.list.InputMethodScene;
import com.vivo.services.qos.scene.list.NewActivityStartScene;
import com.vivo.services.qos.scene.list.ScanScene;
import com.vivo.services.qos.scene.list.ScreenRecordScene;
import com.vivo.services.qos.scene.list.ScrollScene;
import com.vivo.services.qos.scene.list.SmartWindowScene;
import com.vivo.services.qos.scene.list.VideoCallScene;
import com.vivo.services.qos.scene.list.VideoScene;
import com.vivo.services.qos.scene.list.WebGraphicScene;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SceneManager {
    private static final String TAG = "PerfQoS[SceneManager]";
    public static final SparseArray<BaseScene> sSceneInstanceMap = new SparseArray<>();
    private static volatile SceneManager sSceneManager;
    private final Context mContext = QoSManager.getInstance().getContext();
    private final Handler mHandler = QoSCoreThread.getInstance().getHandler();

    private SceneManager() {
    }

    public static SceneManager getInstance() {
        if (sSceneManager == null) {
            synchronized (SceneManager.class) {
                if (sSceneManager == null) {
                    sSceneManager = new SceneManager();
                }
            }
        }
        return sSceneManager;
    }

    public BaseScene getBaseScene(int sceneId) {
        BaseScene baseScene = getBaseScene(sceneId, false);
        if (baseScene != null && baseScene.isActive()) {
            return baseScene;
        }
        return null;
    }

    public void registerScene(final int sceneId, final ISceneListener listener) {
        if (listener != null) {
            if (Process.myTid() == QoSCoreThread.getInstance().getQoSThreadTid()) {
                lambda$registerScene$0(sceneId, listener);
            } else {
                this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.scene.SceneManager$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$registerScene$0(sceneId, listener);
                    }
                });
            }
        }
    }

    public void unRegisterScene(final int sceneId, final ISceneListener listener) {
        if (listener != null) {
            if (Process.myTid() == QoSCoreThread.getInstance().getQoSThreadTid()) {
                lambda$unRegisterScene$1(sceneId, listener);
            } else {
                this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.scene.SceneManager$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$unRegisterScene$1(sceneId, listener);
                    }
                });
            }
        }
    }

    public void dump(int sceneId, FileDescriptor fd, PrintWriter pw, String[] args) {
        BaseScene baseScene = getBaseScene(sceneId, false);
        if (baseScene != null && baseScene.isActive()) {
            baseScene.dump(fd, pw, args);
            return;
        }
        String description = "dump failed!!!This scene is not definition or inactive!!!SceneId:" + sceneId;
        VSlog.w(TAG, description);
        if (pw != null) {
            try {
                pw.println(description);
            } catch (Exception e) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: postRegisterScene, reason: merged with bridge method [inline-methods] */
    public void lambda$registerScene$0(int sceneId, ISceneListener listener) {
        if (listener != null) {
            BaseScene baseScene = getBaseScene(sceneId, true);
            if (baseScene != null) {
                baseScene.registerScene(listener);
            } else {
                VSlog.w(TAG, "registerScene failed!!!This scene is not definition!!!SceneId:" + sceneId);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: postUnRegisterScene, reason: merged with bridge method [inline-methods] */
    public void lambda$unRegisterScene$1(int sceneId, ISceneListener listener) {
        if (listener != null) {
            BaseScene baseScene = getBaseScene(sceneId, false);
            if (baseScene != null) {
                baseScene.unRegisterScene(listener);
                if (!baseScene.isActive()) {
                    removeBaseSceneCache(sceneId);
                    return;
                }
                return;
            }
            VSlog.w(TAG, "unRegisterScene failed!!!This scene is not definition!!!SceneId:" + sceneId);
        }
    }

    private BaseScene getBaseScene(int sceneId, boolean canNewBaseScene) {
        BaseScene baseScene;
        if (this.mContext == null) {
            return null;
        }
        synchronized (sSceneInstanceMap) {
            baseScene = sSceneInstanceMap.get(sceneId);
        }
        if (baseScene == null && canNewBaseScene && Process.myTid() == QoSCoreThread.getInstance().getQoSThreadTid()) {
            if (sceneId == 1) {
                baseScene = new ActivityStartScene(sceneId, ActivityStartScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 2) {
                baseScene = new ScrollScene(sceneId, ScrollScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 3) {
                baseScene = new AnimationScene(sceneId, AnimationScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 4) {
                baseScene = new GameScene(sceneId, GameScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 5) {
                baseScene = new SmartWindowScene(sceneId, SmartWindowScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 6) {
                baseScene = new AudioScene(sceneId, AudioScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 7) {
                baseScene = new VideoScene(sceneId, VideoScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 8) {
                baseScene = new CameraScene(sceneId, CameraScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 9) {
                baseScene = new ScanScene(sceneId, ScanScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 10) {
                baseScene = new BluetoothScene(sceneId, BluetoothScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 11) {
                baseScene = new GPSScene(sceneId, GPSScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 12) {
                baseScene = new FingerUnlockScene(sceneId, FingerUnlockScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 13) {
                baseScene = new FaceUnlockScene(sceneId, FaceUnlockScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 14) {
                baseScene = new CompileScene(sceneId, CompileScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 17) {
                baseScene = new InputMethodScene(sceneId, InputMethodScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 18) {
                baseScene = new ScreenRecordScene(sceneId, ScreenRecordScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 19) {
                baseScene = new VideoCallScene(sceneId, VideoCallScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 22) {
                baseScene = new CarNetScene(sceneId, CarNetScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 23) {
                baseScene = new NewActivityStartScene(sceneId, NewActivityStartScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 24) {
                baseScene = new WebGraphicScene(sceneId, WebGraphicScene.class.getSimpleName(), this.mContext);
            } else if (sceneId == 25) {
                baseScene = new AppStartInterruptScene(sceneId, AppStartInterruptScene.class.getSimpleName(), this.mContext);
            }
            if (baseScene != null) {
                synchronized (sSceneInstanceMap) {
                    sSceneInstanceMap.put(sceneId, baseScene);
                }
            }
        }
        return baseScene;
    }

    private void removeBaseSceneCache(int sceneId) {
        synchronized (sSceneInstanceMap) {
            sSceneInstanceMap.remove(sceneId);
        }
    }
}
