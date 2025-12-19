package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.internal.inputmethod.InputMethodDebug;
import com.android.server.location.vcode.TaskRGC;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.util.ProcessUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class InputMethodScene extends BaseScene {
    public static final String BAIDU_CORE_THREAD = "CoreThread";
    public static final String JOVI_CORE_THREAD = "py_core";
    public static final String PKG_BAIDU_VIVO = "com.baidu.input_vivo";
    public static final String PKG_JOVI = "com.vivo.ai.ime";
    public static final String PKG_JOVI_PRO = "com.vivo.ai.ime.nex";
    public static final String PKG_SOGOU = "com.sohu.inputmethod.sogou";
    public static final String PKG_SOGOU_VIVO = "com.sohu.inputmethod.sogou.vivo";
    public static final String SOGOU_CORE_THREAD = "input_engine_worker";
    private static final int TIMEOUT = 300000;
    private String mCurrentMethodPackage;
    private int mCurrentMethodPid;
    private boolean mIsShowing;
    private static final ArrayList<Integer> sInputMethodSpeedThreads = new ArrayList<>();
    private static final HashMap<String, ThreadInfo> sInputMethodMap = new HashMap<>();

    static {
        sInputMethodMap.put(PKG_JOVI, new ThreadInfo(JOVI_CORE_THREAD));
        sInputMethodMap.put(PKG_JOVI_PRO, new ThreadInfo(JOVI_CORE_THREAD));
        sInputMethodMap.put(PKG_SOGOU, new ThreadInfo(SOGOU_CORE_THREAD));
        sInputMethodMap.put(PKG_SOGOU_VIVO, new ThreadInfo(SOGOU_CORE_THREAD));
        sInputMethodMap.put(PKG_BAIDU_VIVO, new ThreadInfo(BAIDU_CORE_THREAD));
    }

    public InputMethodScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mCurrentMethodPid = 0;
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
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

    public void notifySceneState(int stateId, String packageName, int uid, boolean isConnected, boolean showing, int reason) {
        if (stateId == 0) {
            notifyInputMethodConnectStatus(packageName, uid, isConnected);
        } else if (stateId == 1) {
            notifyInputMethodShowingState(packageName, uid, showing, reason);
        }
    }

    private void notifyInputMethodConnectStatus(String pkg, int uid, boolean isConnected) {
        ProcessInfo lastInputMethod;
        ProcessInfo currentInputMethod = AppManager.getInstance().getProcessInfo(uid, pkg);
        if (currentInputMethod == null) {
            return;
        }
        if (isConnected) {
            if (this.mCurrentMethodPid != 0 && (lastInputMethod = AppManager.getInstance().getProcessInfo(this.mCurrentMethodPid)) != null && lastInputMethod.mPkgName.equals(this.mCurrentMethodPackage)) {
                VSlog.i(this.TAG, "notifyInputMethodConnectStatus: reset qos pkg " + this.mCurrentMethodPackage);
                notifyUpdatePolicy(lastInputMethod.mUid, this.mCurrentMethodPid, this.mCurrentMethodPackage, false, 0);
            }
            VSlog.i(this.TAG, "notifyInputMethodConnectStatus: set qos pkg " + pkg);
            this.mCurrentMethodPid = currentInputMethod.mPid;
            this.mCurrentMethodPackage = pkg;
            synchronized (sInputMethodMap) {
                ThreadInfo info = sInputMethodMap.get(pkg);
                if (info != null && (uid != info.mUid || info.mPid != currentInputMethod.mPid || info.mThreadList.isEmpty())) {
                    info.updateThreadInfo(currentInputMethod.mPid, uid);
                }
            }
        } else {
            this.mCurrentMethodPid = 0;
            this.mCurrentMethodPackage = null;
            VSlog.i(this.TAG, "notifyInputMethdStatus: reset qos pkg " + this.mCurrentMethodPackage);
        }
        notifyUpdatePolicy(uid, currentInputMethod.mPid, currentInputMethod.mPkgName, isConnected, 0);
    }

    private void notifyInputMethodShowingState(String packagename, int uid, boolean showing, int reason) {
        if (this.mIsShowing == showing) {
            return;
        }
        this.mIsShowing = showing;
        ProcessInfo currentInputMethod = AppManager.getInstance().getProcessInfo(uid, packagename);
        if (currentInputMethod != null) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "notifyInputMethodShowingState: packagename=" + packagename + " uid=" + uid + " showing=" + showing + " reason=" + InputMethodDebug.softInputDisplayReasonToString(reason));
            }
            if (!showing) {
                if (this.mScheduler.hasMessages(1)) {
                    this.mScheduler.removeMessages(1);
                }
                notifyUpdatePolicy(uid, currentInputMethod.mPid, packagename, false, 1);
                return;
            }
            sInputMethodSpeedThreads.add(Integer.valueOf(currentInputMethod.mPid));
            if (currentInputMethod.mParent != null) {
                int renderThreadTid = currentInputMethod.mParent.getRenderThreadTid();
                sInputMethodSpeedThreads.add(Integer.valueOf(renderThreadTid));
            }
            synchronized (sInputMethodMap) {
                ThreadInfo info = sInputMethodMap.get(packagename);
                if (info != null) {
                    if (uid != info.mUid || info.mPid != currentInputMethod.mPid || info.mThreadList.isEmpty()) {
                        info.updateThreadInfo(currentInputMethod.mPid, uid);
                    }
                    if (!info.mThreadList.isEmpty() && showing) {
                        sInputMethodSpeedThreads.addAll(info.mThreadList);
                    }
                }
            }
            notifyUpdatePolicy(uid, currentInputMethod.mPid, packagename, true, 1);
            this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(1, uid, currentInputMethod.mPid, packagename), TaskRGC.FLESH_TIME_THREDSHOLD);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyUpdatePolicy(int uid, int pid, String procName, boolean begin, int type) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "notifyUpdatePolicy: " + begin + " procName " + procName + " uid " + uid + " pid " + pid + " type " + type + " sInputMethodSpeedThreads " + sInputMethodSpeedThreads);
        }
        Bundle data = new Bundle();
        data.putBoolean("begin", begin);
        data.putInt("pid", pid);
        data.putInt("uid", uid);
        data.putString("pkg", procName);
        data.putInt(QoSConstants.BUNDLE_KEY_START_TYPE, type);
        data.putIntegerArrayList(QoSConstants.BUNDLE_KEY_THREADS, sInputMethodSpeedThreads);
        onSceneChangeNotify(data);
        if (!begin) {
            sInputMethodSpeedThreads.clear();
        }
    }

    private static class ThreadInfo {
        private int mPid;
        private ArrayList<Integer> mThreadList = new ArrayList<>();
        private final String mThreadName;
        private int mUid;

        public ThreadInfo(String threadName) {
            this.mThreadName = threadName;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateThreadInfo(int pid, int uid) {
            this.mPid = pid;
            this.mUid = uid;
            this.mThreadList = ProcessUtils.getAllTidForSameName(pid, this.mThreadName);
        }
    }

    private class H extends Handler {
        private static final int MSG_TIMEOUT_SHOWING = 1;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            if (msg.what == 1) {
                InputMethodScene.this.notifyUpdatePolicy(msg.arg1, msg.arg2, (String) msg.obj, false, 1);
            }
        }
    }
}
