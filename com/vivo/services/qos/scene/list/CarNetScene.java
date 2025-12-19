package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.text.TextUtils;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class CarNetScene extends BaseScene {
    public CarNetScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    private void onStateChanged(boolean begin, int protocolPid, String protocolPkgName) {
        ProcessInfo processInfo;
        if (protocolPid > 0 && !TextUtils.isEmpty(protocolPkgName)) {
            if (begin && ((processInfo = AppManager.getInstance().getProcessInfo(protocolPid)) == null || !protocolPkgName.equals(processInfo.mPkgName))) {
                return;
            }
            onSceneChangeNotify(-1, -1, begin, -1, protocolPid, -1, protocolPkgName, null, null, -1, null, -1L);
        }
    }
}
