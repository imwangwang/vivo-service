package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.text.TextUtils;
import com.vivo.services.autorecover.HomeKeyTracker;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.sdk.Consts;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Locale;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SmartWindowScene extends BaseScene {
    private static final HashMap<String, SmartWindowInfo> sAppMaps = new HashMap<>();
    private int mDelaySendCounts;

    public SmartWindowScene(int sceneId, String sceneName, Context context) {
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
        pw.println("SmartWindow Scene Information:");
        pw.println("mDelaySendCounts=" + this.mDelaySendCounts);
        pw.println("isGamePlaying=" + SceneStateManager.getInstance().hasState(4));
        synchronized (sAppMaps) {
            if (!sAppMaps.isEmpty()) {
                pw.println("mAppMaps=");
                for (SmartWindowInfo info : sAppMaps.values()) {
                    pw.println(info.toString());
                }
            }
        }
    }

    public boolean isAppInFreeform(String pkgName, int uid) {
        return isAppInSmartWindow(106, pkgName, uid);
    }

    public void notifySmartWindowStatus(int pid, int uid, int windowMode, int windowType, String processName, boolean started, boolean visible) {
        if (started) {
            enterSmartWindow(uid, pid, windowMode, windowType, processName, visible);
        } else {
            exitSmartWindow(uid, processName);
        }
    }

    public void onProcessStart(int pid, int uid, String processName) {
        SmartWindowInfo appInfo;
        if (this.mDelaySendCounts == 0 || pid <= 0 || TextUtils.isEmpty(processName)) {
            return;
        }
        VSlog.i(this.TAG, String.format(Locale.US, "onProcessStart: [%s, %s, %s]", processName, Integer.valueOf(pid), Integer.valueOf(uid)));
        String key = String.format(Locale.US, "%s_%s", Integer.valueOf(uid), processName);
        synchronized (sAppMaps) {
            appInfo = sAppMaps.get(key);
        }
        if (appInfo != null && TextUtils.equals(appInfo.processName, processName) && appInfo.uid == uid) {
            appInfo.pid = pid;
            this.mDelaySendCounts--;
            notifyUpdatePolicy(appInfo, true);
        }
    }

    private void enterSmartWindow(int uid, int pid, int mode, int type, String processName, boolean visible) {
        ProcessInfo pr;
        int pid2 = (pid != 0 || (pr = AppManager.getInstance().getProcessInfo(uid, processName)) == null) ? pid : pr.mPid;
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "Enter_" + windowModeToString(mode) + " type " + windowTypeToString(type) + " " + processName + " " + pid2 + " visible=" + visible);
        }
        SmartWindowInfo info = new SmartWindowInfo(processName, uid, pid2, mode, type, visible);
        String key = String.format(Locale.US, "%s_%s", Integer.valueOf(uid), processName);
        synchronized (sAppMaps) {
            SmartWindowInfo tempInfo = sAppMaps.get(key);
            if (tempInfo == null) {
                sAppMaps.put(key, info);
            } else if (tempInfo.equals(info)) {
                return;
            } else {
                tempInfo.updateInfo(info);
            }
            if (pid2 == 0) {
                this.mDelaySendCounts++;
            } else {
                notifyUpdatePolicy(info, true);
            }
        }
    }

    private void exitSmartWindow(int uid, String processName) {
        SmartWindowInfo info;
        String key = String.format(Locale.US, "%s_%s", Integer.valueOf(uid), processName);
        synchronized (sAppMaps) {
            info = sAppMaps.get(key);
            if (info != null) {
                sAppMaps.remove(key);
            }
        }
        if (info != null) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "Exit_" + windowModeToString(info.mode) + " type " + windowTypeToString(info.type) + " " + info.processName + " " + info.pid + " visible=" + info.visible);
            }
            notifyUpdatePolicy(info, false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String windowModeToString(int mode) {
        if (mode == 1) {
            return "FULLSCREEN";
        }
        if (mode == 2) {
            return "PINNED";
        }
        if (mode == 106) {
            return "FREEFORM";
        }
        if (mode == 6) {
            return "MULTI_WINDOW";
        }
        return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String windowTypeToString(int type) {
        if (type == 2038) {
            return "APPLICATION_OVERLAY";
        }
        return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
    }

    private boolean isAppInSmartWindow(int mode, String name, int uid) {
        if (TextUtils.isEmpty(name) || sAppMaps.isEmpty()) {
            return false;
        }
        String key = String.format(Locale.US, "%s_%s", Integer.valueOf(uid), name);
        synchronized (sAppMaps) {
            SmartWindowInfo appInfo = sAppMaps.get(key);
            return appInfo != null && appInfo.mode == mode;
        }
    }

    private void notifyUpdatePolicy(SmartWindowInfo info, boolean begin) {
        onSceneChangeNotify(-1, -1, begin, info.uid, info.pid, -1, info.processName, null, null, info.mode, info.visible ? Consts.ProcessStates.VISIBLE_NAME : "invisible", -1L);
    }

    private class SmartWindowInfo {
        private int mode;
        private int pid;
        private String processName;
        private int type;
        private int uid;
        private boolean visible;

        private SmartWindowInfo(String processName, int uid, int pid, int mode, int type, boolean visible) {
            this.uid = uid;
            this.pid = pid;
            this.mode = mode;
            this.type = type;
            this.processName = processName;
            this.visible = visible;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateInfo(SmartWindowInfo info) {
            this.uid = info.uid;
            this.pid = info.pid;
            this.mode = info.mode;
            this.type = info.type;
            this.processName = info.processName;
            this.visible = info.visible;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public boolean equals(SmartWindowInfo info) {
            return info != null && this.uid == info.uid && this.pid == info.pid && this.mode == info.mode && this.type == info.type && this.visible == info.visible && TextUtils.equals(this.processName, info.processName);
        }

        public String toString() {
            return SmartWindowScene.this.windowModeToString(this.mode) + ": " + this.uid + " " + this.pid + " " + this.processName + " type: " + SmartWindowScene.this.windowTypeToString(this.type);
        }
    }
}
