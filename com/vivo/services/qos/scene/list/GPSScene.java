package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.text.TextUtils;
import android.util.SparseArray;
import com.vivo.services.qos.scene.BaseScene;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class GPSScene extends BaseScene {
    private static final SparseArray<String[]> sGPSOnUidMap = new SparseArray<>();

    public GPSScene(int sceneId, String sceneName, Context context) {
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

    public void onStateChanged(boolean begin, int uid) {
        if (this.mContext == null) {
            return;
        }
        synchronized (sGPSOnUidMap) {
            if (begin) {
                if (!sGPSOnUidMap.contains(uid)) {
                    String[] packages = this.mContext.getPackageManager().getPackagesForUid(uid);
                    if (packages != null && packages.length > 0) {
                        String pkgName = packages[0];
                        if (!TextUtils.isEmpty(pkgName)) {
                            sGPSOnUidMap.put(uid, packages);
                            sendStates(true, uid, pkgName);
                        }
                    }
                }
            } else if (sGPSOnUidMap.contains(uid)) {
                String[] packages2 = sGPSOnUidMap.get(uid);
                sGPSOnUidMap.remove(uid);
                if (packages2 != null && packages2.length > 0) {
                    String pkgName2 = packages2[0];
                    if (!TextUtils.isEmpty(pkgName2)) {
                        sendStates(false, uid, pkgName2);
                    }
                }
            }
        }
    }

    private void sendStates(boolean begin, int uid, String pkgName) {
        onSceneChangeNotify(-1, -1, begin, uid, -1, -1, pkgName, null, null, -1, null, -1L);
    }
}
