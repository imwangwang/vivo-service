package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.scene.BaseScene;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class AnimationScene extends BaseScene {
    public AnimationScene(int sceneId, String sceneName, Context context) {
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
    }

    public void notifyStartAnimation(String processName, int uid, int pid, String reason, boolean start) {
        if (start) {
            enterAnimation(uid, pid, processName, reason);
        } else {
            exitAnimation(uid, pid, processName, reason);
        }
    }

    public void notifyAddStartingWindow(boolean start) {
        if (start) {
            notifyUpdatePolicy(-1, -1, null, true, 1, null);
            this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(2), 200L);
        }
    }

    private void enterAnimation(int uid, int pid, String processName, String reason) {
        notifyUpdatePolicy(uid, pid, processName, true, 0, reason);
        AnimationInfo ai = new AnimationInfo(processName, uid, pid, reason);
        this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(1, ai), VivoNetEvolve.RETRY_INTERVAL_UNIT);
    }

    private void exitAnimation(int uid, int pid, String processName, String reason) {
        if (this.mScheduler.hasMessages(1)) {
            this.mScheduler.removeMessages(1);
        }
        notifyUpdatePolicy(uid, pid, processName, false, 0, reason);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyUpdatePolicy(int uid, int pid, String processName, boolean begin, int type, String reason) {
        onSceneChangeNotify(-1, -1, begin, uid, pid, -1, processName, null, null, type, reason, -1L);
    }

    private static class AnimationInfo {
        public int pid;
        public final String processName;
        public String reason;
        public final int uid;

        public AnimationInfo(String processName, int uid, int pid, String reason) {
            this.uid = uid;
            this.processName = processName;
            this.reason = reason;
            this.pid = pid;
        }
    }

    private class H extends Handler {
        private static final int MSG_TIMEOUT_ANIMATION = 1;
        private static final int MSG_TIMEOUT_STARTING_WINDOW = 2;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    AnimationInfo info = (AnimationInfo) msg.obj;
                    if (info != null) {
                        AnimationScene.this.notifyUpdatePolicy(info.uid, info.pid, info.processName, false, 0, info.reason);
                        break;
                    }
                    break;
                case 2:
                    AnimationScene.this.notifyUpdatePolicy(-1, -1, null, false, 1, null);
                    break;
            }
        }
    }
}
