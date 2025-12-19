package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Trace;
import android.view.MotionEvent;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.config.QoSConfigManager;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ScrollScene extends BaseScene {
    private static final int DISTANCE_EDGE = 50;
    private static final int FORCE_EXIT_TIMEOUT = 5000;
    private String mFocusApp;
    private boolean mIs32BitApp;
    private int mLastScrollState;
    private MotionEvent mMotionEvent;
    private int mPid;
    private int mUid;

    public ScrollScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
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
        pw.println("Scroll Scene Information:");
        pw.println("mFocusApp=" + this.mFocusApp);
        pw.println("mUid=" + this.mUid);
        pw.println("mPid=" + this.mPid);
        pw.println("(displayWidth,displayHeight)=(" + DeviceUtils.getsDisplayWidth() + ", " + DeviceUtils.getsDisplayHeight() + ")");
        pw.println("mLastScrollState=" + this.mLastScrollState);
    }

    public void notifyFocusApp(String pkgName, int uid, int pid) {
        if (this.mFocusApp != null && this.mFocusApp.equals(pkgName)) {
            return;
        }
        if (this.mLastScrollState == 2 || this.mLastScrollState == 4) {
            if (QoSConfigManager.DEBUG) {
                VSlog.d(this.TAG, "notifyFocusApp mLastScrollState = " + typeToString(this.mLastScrollState));
            }
            forceExit();
        }
        this.mFocusApp = pkgName;
        this.mUid = uid;
        this.mPid = pid;
        boolean z = false;
        notifyUpdatePolicy(0, true);
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
        if (processInfo != null && processInfo.is32CpuAbi()) {
            z = true;
        }
        this.mIs32BitApp = z;
    }

    private boolean isTouchOnEdge() {
        this.mMotionEvent = SceneStateManager.getMotionEvent();
        if (this.mMotionEvent == null) {
            return true;
        }
        float x = this.mMotionEvent.getX();
        float y = this.mMotionEvent.getY();
        return DeviceUtils.isDisplayRotate() ? y <= 50.0f || y >= ((float) (DeviceUtils.getsDisplayWidth() + (-50))) || x <= 50.0f || x >= ((float) (DeviceUtils.getsDisplayHeight() + (-50))) : y <= 50.0f || y >= ((float) (DeviceUtils.getsDisplayHeight() + (-50)));
    }

    public void handleScrollStatus(int state, int duration) {
        if (this.mLastScrollState == state) {
        }
        switch (state) {
            case 2:
                if (!this.mIs32BitApp && !isTouchOnEdge()) {
                    enterScrollState(state);
                    break;
                }
                break;
            case 3:
                if (this.mLastScrollState == 2) {
                    exitScrollState(state);
                    break;
                }
                break;
            case 4:
                if (this.mLastScrollState == 2) {
                    this.mLastScrollState = state;
                    this.mScheduler.removeMessages(2);
                    if (duration != 0) {
                        this.mScheduler.sendEmptyMessageDelayed(2, duration);
                    } else {
                        this.mScheduler.sendEmptyMessageDelayed(2, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
                    }
                    notifyScrollStateToRms(4, true);
                    break;
                }
                break;
            case 5:
                if (this.mLastScrollState == 4) {
                    this.mMotionEvent = SceneStateManager.getMotionEvent();
                    if (this.mMotionEvent != null && this.mMotionEvent.getAction() != 0) {
                        exitScrollState(state);
                        break;
                    }
                }
                break;
        }
    }

    private void enterScrollState(int status) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "enterScrollState = " + typeToString(status) + " mLastScrollState = " + typeToString(this.mLastScrollState));
        }
        Trace.traceBegin(32L, "enterScrollState:" + typeToString(status));
        this.mLastScrollState = status;
        this.mScheduler.removeMessages(2);
        this.mScheduler.removeMessages(1);
        this.mScheduler.sendEmptyMessageDelayed(1, VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
        notifyUpdatePolicy(1, true);
        notifyScrollStateToRms(status, true);
        Trace.traceEnd(32L);
    }

    private void exitScrollState(int status) {
        if (QoSConfigManager.DEBUG) {
            VSlog.d(this.TAG, "exitScrollState = " + typeToString(status) + " mLastScrollState = " + typeToString(this.mLastScrollState));
        }
        Trace.traceBegin(32L, "exitScrollState:" + typeToString(status));
        this.mLastScrollState = status;
        this.mScheduler.removeMessages(2);
        this.mScheduler.removeMessages(1);
        notifyUpdatePolicy(1, false);
        notifyScrollStateToRms(status, false);
        Trace.traceEnd(32L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void forceExit() {
        exitScrollState(5);
    }

    private String typeToString(int type) {
        switch (type) {
            case 2:
                return "scroll start";
            case 3:
                return "scroll end";
            case 4:
                return "fling start";
            case 5:
                return "fling end";
            default:
                return "unknown type";
        }
    }

    private void notifyUpdatePolicy(int type, boolean begin) {
        onSceneChangeNotify(-1, -1, begin, this.mUid, this.mPid, -1, this.mFocusApp, null, null, type, null, -1L);
    }

    private void notifyScrollStateToRms(int stateId, boolean begin) {
        Bundle data = new Bundle();
        data.putBoolean("begin", begin);
        data.putInt("pid", this.mPid);
        data.putInt("uid", this.mUid);
        data.putString("pkg", this.mFocusApp);
        data.putInt("actionId", stateId);
        data.putString("activityName", SceneStateManager.getFocusAppActivity());
        onSceneChangeNotify(data);
    }

    private class H extends Handler {
        private static final int MSG_FLING_TIMEOUT = 2;
        private static final int MSG_FORCE_EXIT_TIME_OUT = 1;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    if (QoSConfigManager.DEBUG) {
                        VSlog.d(ScrollScene.this.TAG, "handleMessage forceExit");
                    }
                    ScrollScene.this.forceExit();
                    break;
                case 2:
                    if (QoSConfigManager.DEBUG) {
                        VSlog.d(ScrollScene.this.TAG, "handleMessage fling timeout");
                    }
                    ScrollScene.this.handleScrollStatus(5, 0);
                    break;
            }
        }
    }
}
