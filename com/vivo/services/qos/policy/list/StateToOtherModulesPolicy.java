package com.vivo.services.qos.policy.list;

import android.content.Context;
import android.hardware.vivocamera.VivoCameraManager;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.text.TextUtils;
import com.vivo.services.qos.QoSManager;
import com.vivo.services.qos.policy.BasePolicy;
import com.vivo.services.qos.scene.ISceneListener;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class StateToOtherModulesPolicy extends BasePolicy implements ISceneListener {
    private static final int TAG_IO_PREFETCH = 1001;
    private VivoCameraManager mVivoCameraManager;
    private WifiManager mWifiManager;

    public StateToOtherModulesPolicy(int policyId, String policyName, Context context) {
        super(policyId, policyName, context);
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

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, int callingUid, int callingPid, boolean begin, int uid, int pid, int tid, String pkgName, String processName, String className, int type, String reason, long timeout) {
        ProcessInfo cameraInfo;
        if (sceneId == 1 && "com.android.camera".equals(pkgName)) {
            if (type == 1 || type == 3) {
                if (pid == 0 || ((cameraInfo = AppManager.getInstance().getProcessInfo(pid)) != null && !cameraInfo.hasShownUi())) {
                    cameraIOPrefetch();
                }
            }
        }
    }

    @Override // com.vivo.services.qos.scene.ISceneListener
    public void onSceneStateChange(int sceneId, Bundle data) {
    }

    public void notifyVirtualDisplayDeviceChanged(String packageName, int uid, boolean created) {
        if (TextUtils.isEmpty(packageName)) {
            return;
        }
        boolean isSystemApp = false;
        ProcessInfo pi = AppManager.getInstance().getProcessInfo(uid, packageName);
        if (pi != null && pi.isSystemApp()) {
            isSystemApp = true;
        }
        try {
            VSlog.d(this.TAG, "notifyVirtualDisplayDeviceChanged packageName:" + packageName + ", uid:" + uid + ", create:" + created + ", isSystemApp:" + isSystemApp);
            if (this.mWifiManager == null) {
                this.mWifiManager = (WifiManager) this.mContext.getSystemService("wifi");
            }
            Method method = this.mWifiManager.getClass().getDeclaredMethod("notifyVirtualDisplayDeviceChanged", String.class, Integer.TYPE, Boolean.TYPE, Boolean.TYPE);
            method.invoke(this.mWifiManager, packageName, Integer.valueOf(uid), Boolean.valueOf(created), Boolean.valueOf(isSystemApp));
        } catch (Exception e) {
        }
    }

    private void cameraIOPrefetch() {
        VSlog.d(this.TAG, "To tell vivo camera server to prefetch IO");
        if (this.mVivoCameraManager == null) {
            this.mVivoCameraManager = VivoCameraManager.getInstance();
        }
        if (this.mVivoCameraManager != null) {
            try {
                this.mVivoCameraManager.setValue(1001, 1);
            } catch (Exception e) {
                this.mVivoCameraManager = null;
            }
        }
    }
}
