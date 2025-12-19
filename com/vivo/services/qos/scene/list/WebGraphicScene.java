package com.vivo.services.qos.scene.list;

import android.app.ActivityManager;
import android.app.IVivoProcessObserver;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.ArrayMap;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vpivot.utils.PivotConstant;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class WebGraphicScene extends BaseScene {
    private static final String GPU_COMPLETION_NAME = "GPU completion";
    private static final String GPU_SUFFIX_NAME = ":gpu_process";
    private static final String[] SUPPORT_PROCESS_NAME;
    private static final ArrayMap<String, Integer> mSupportProcessMap = new ArrayMap<>();
    private static final ArrayMap<String, Integer> mWebBoostThreadMap = new ArrayMap<>();
    private final IVivoProcessObserver mProcessObserver;

    static {
        mSupportProcessMap.put("com.tmall.wireless", 2);
        mSupportProcessMap.put(PivotConstant.PKG_TAOBAO, 2);
        mSupportProcessMap.put("com.eg.android.AlipayGphone", 2);
        mSupportProcessMap.put("com.xunmeng.pinduoduo", 1);
        SUPPORT_PROCESS_NAME = convertKeysToStrings();
    }

    public WebGraphicScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.vivo.services.qos.scene.list.WebGraphicScene.1
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
                VSlog.d(WebGraphicScene.this.TAG, "onForegroundActivitiesChanged " + packageName + " begin=" + foregroundActivities + " pid=" + pid);
                if (pid == 0) {
                    return;
                }
                if (foregroundActivities) {
                    if (!WebGraphicScene.this.mScheduler.hasMessages(1, packageName)) {
                        Message message = Message.obtain(WebGraphicScene.this.mScheduler, 1, uid, pid, packageName);
                        WebGraphicScene.this.mScheduler.sendMessageDelayed(message, 1500L);
                        return;
                    }
                    return;
                }
                if (WebGraphicScene.this.mScheduler.hasMessages(1, packageName)) {
                    WebGraphicScene.this.mScheduler.removeMessages(1, packageName);
                }
                Message message2 = Message.obtain(WebGraphicScene.this.mScheduler, 2, uid, pid, packageName);
                WebGraphicScene.this.mScheduler.sendMessage(message2);
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            }
        };
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
        registerVivoProcessObserver();
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
        unregisterVivoProcessObserver();
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    private void registerVivoProcessObserver() {
        try {
            ActivityManager.getService().registerVivoProcessObserverWithPkg(this.mProcessObserver, 1, SUPPORT_PROCESS_NAME);
        } catch (Exception e) {
            VSlog.e(this.TAG, "error registerVivoProcessObserver " + e);
        }
    }

    private void unregisterVivoProcessObserver() {
        try {
            ActivityManager.getService().unregisterVivoProcessObserver(this.mProcessObserver);
        } catch (Exception e) {
            VSlog.e(this.TAG, "error unregisterVivoProcessObserver " + e);
        }
    }

    public void onActivityStart(String pkgName, int uid, int pid) {
        synchronized (mWebBoostThreadMap) {
            if (pid > 0) {
                if (hasGpuProcess(pkgName) && !mWebBoostThreadMap.containsKey(pkgName + GPU_SUFFIX_NAME) && !this.mScheduler.hasMessages(1, pkgName)) {
                    VSlog.d(this.TAG, "update by activityStart" + pkgName + " pid=" + pid);
                    Message message = Message.obtain(this.mScheduler, 1, uid, pid, pkgName);
                    this.mScheduler.sendMessageDelayed(message, 1500L);
                }
            }
        }
    }

    private void setWebGraphicTid(String processName, int uid, boolean start) {
        if (start) {
            ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(uid, processName);
            if (processInfo != null) {
                int tid = ProcessUtils.getTidForComm(processInfo.mPid, GPU_COMPLETION_NAME);
                if (tid > 0) {
                    mWebBoostThreadMap.put(processName, Integer.valueOf(tid));
                    onSceneChangeNotify(-1, -1, true, uid, -1, tid, null, processName, null, -1, null, -1L);
                }
                return;
            }
            return;
        }
        int tid2 = mWebBoostThreadMap.getOrDefault(processName, 0).intValue();
        if (tid2 > 0) {
            mWebBoostThreadMap.remove(processName);
            onSceneChangeNotify(-1, -1, false, uid, -1, tid2, null, processName, null, -1, null, -1L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void boostWebGraphicProcess(int uid, String pkgName) {
        synchronized (mWebBoostThreadMap) {
            if (!mWebBoostThreadMap.containsKey(pkgName)) {
                setWebGraphicTid(pkgName, uid, true);
            }
            if (hasGpuProcess(pkgName) && !mWebBoostThreadMap.containsKey(pkgName + GPU_SUFFIX_NAME)) {
                setWebGraphicTid(pkgName + GPU_SUFFIX_NAME, uid, true);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelWebGraphicProcess(int uid, String pkgName) {
        synchronized (mWebBoostThreadMap) {
            if (mWebBoostThreadMap.containsKey(pkgName)) {
                setWebGraphicTid(pkgName, uid, false);
                if (hasGpuProcess(pkgName)) {
                    setWebGraphicTid(pkgName + GPU_SUFFIX_NAME, uid, false);
                }
            }
        }
    }

    private boolean hasGpuProcess(String pkgName) {
        return mSupportProcessMap.getOrDefault(pkgName, 0).intValue() > 1;
    }

    private static String[] convertKeysToStrings() {
        String[] result = new String[mSupportProcessMap.size()];
        int i = 0;
        for (String key : mSupportProcessMap.keySet()) {
            result[i] = key;
            i++;
        }
        return result;
    }

    private class H extends Handler {
        private static final int MSG_ACTIVITY_BACKGROUND = 2;
        private static final int MSG_ACTIVITY_FOREGROUND = 1;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            String pkgName = (String) msg.obj;
            int uid = msg.arg1;
            int i = msg.arg2;
            switch (msg.what) {
                case 1:
                    WebGraphicScene.this.boostWebGraphicProcess(uid, pkgName);
                    break;
                case 2:
                    WebGraphicScene.this.cancelWebGraphicProcess(uid, pkgName);
                    break;
            }
        }
    }
}
