package com.vivo.services.qos.test.list;

import android.content.Context;
import android.os.Bundle;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.qos.scene.SceneManager;
import com.vivo.services.qos.test.BaseTest;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Locale;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class QoSTest extends BaseTest implements ISceneListener {
    public QoSTest(Context context) {
        super(context);
    }

    @Override // com.vivo.services.qos.test.BaseTest
    protected void active() {
        QoSManager.getInstance().registerScene(1, this);
        QoSManager.getInstance().registerScene(2, this);
        QoSManager.getInstance().registerScene(3, this);
        QoSManager.getInstance().registerScene(4, this);
        QoSManager.getInstance().registerScene(5, this);
        QoSManager.getInstance().registerScene(6, this);
        QoSManager.getInstance().registerScene(7, this);
        QoSManager.getInstance().registerScene(8, this);
        QoSManager.getInstance().registerScene(10, this);
        QoSManager.getInstance().registerScene(11, this);
        QoSManager.getInstance().registerScene(12, this);
        QoSManager.getInstance().registerScene(13, this);
        QoSManager.getInstance().registerScene(14, this);
        QoSManager.getInstance().registerScene(17, this);
        QoSManager.getInstance().registerScene(18, this);
        QoSManager.getInstance().registerScene(19, this);
        QoSManager.getInstance().registerScene(22, this);
        QoSManager.getInstance().registerScene(23, this);
    }

    @Override // com.vivo.services.qos.test.BaseTest
    protected void inactive() {
        QoSManager.getInstance().unRegisterScene(1, this);
        QoSManager.getInstance().unRegisterScene(2, this);
        QoSManager.getInstance().unRegisterScene(3, this);
        QoSManager.getInstance().unRegisterScene(4, this);
        QoSManager.getInstance().unRegisterScene(5, this);
        QoSManager.getInstance().unRegisterScene(6, this);
        QoSManager.getInstance().unRegisterScene(7, this);
        QoSManager.getInstance().unRegisterScene(8, this);
        QoSManager.getInstance().unRegisterScene(10, this);
        QoSManager.getInstance().unRegisterScene(11, this);
        QoSManager.getInstance().unRegisterScene(12, this);
        QoSManager.getInstance().unRegisterScene(13, this);
        QoSManager.getInstance().unRegisterScene(14, this);
        QoSManager.getInstance().unRegisterScene(17, this);
        QoSManager.getInstance().unRegisterScene(18, this);
        QoSManager.getInstance().unRegisterScene(19, this);
        QoSManager.getInstance().unRegisterScene(22, this);
        QoSManager.getInstance().unRegisterScene(23, this);
    }

    @Override // com.vivo.services.qos.test.BaseTest
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        BaseScene baseScene = SceneManager.sSceneInstanceMap.get(sceneId);
        String sceneName = baseScene != null ? baseScene.mSceneName : null;
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, String.format(Locale.US, "onSceneStateChange:[sceneId:%d, sceneName:%s, callingUid:%d, callingPid:%d, begin:%b, uid:%d, pid:%d, tid:%d, pkgName:%s, processName:%s, className:%s, type:%d, reason:%s, timeout:%d]", Integer.valueOf(sceneId), sceneName, Integer.valueOf(callingUid), Integer.valueOf(callingPid), Boolean.valueOf(begin), Integer.valueOf(uid), Integer.valueOf(pid), Integer.valueOf(tid), pkgName, processName, className, Integer.valueOf(type), reason, Long.valueOf(timeout)));
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
        BaseScene baseScene = SceneManager.sSceneInstanceMap.get(sceneId);
        String sceneName = baseScene != null ? baseScene.mSceneName : null;
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, String.format(Locale.US, "onSceneStateChange:sceneId:%d, sceneName:%s, %s", Integer.valueOf(sceneId), sceneName, data));
        }
    }
}
