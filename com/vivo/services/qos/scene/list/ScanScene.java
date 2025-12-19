package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.SceneConstants;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class ScanScene extends BaseScene {
    private static volatile boolean sCameraStart = false;
    private final VivoNetEvolveConstants.NetProcListener mNetProcListener;

    /* renamed from: com.vivo.services.qos.scene.list.ScanScene$1, reason: invalid class name */
    class AnonymousClass1 extends VivoNetEvolveConstants.NetProcListener {
        AnonymousClass1() {
        }

        @Override // com.android.server.net.watchlist.vivonetevolve.VivoNetEvolveConstants.NetProcListener
        public void onConcernProcStartNetwork(int uid, int pid, final int tid) {
            ScanScene.this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.ScanScene$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onConcernProcStartNetwork$0(tid);
                }
            });
            Message msg = Message.obtain(ScanScene.this.mScheduler, 2, Integer.valueOf(tid));
            ScanScene.this.mScheduler.sendMessageDelayed(msg, 8000L);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onConcernProcStartNetwork$0(int tid) {
            ScanScene.this.sendStates(true, tid, SceneConstants.SCAN_REASON_NET_BOOST);
        }
    }

    public ScanScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mNetProcListener = new AnonymousClass1();
        setScheduler(new H(QoSCoreThread.getInstance().getLooper()));
        this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(1), 240000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerNetListener() {
        try {
            VivoNetEvolve.getInstance().registerNetProcListener(this.mNetProcListener);
        } catch (Exception e) {
            VSlog.e(this.TAG, "registerNetListener: failed!", e);
        }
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

    public void onStateChanged(boolean start) {
        if (!start) {
            this.mScheduler.removeMessages(4);
            this.mScheduler.obtainMessage(4).sendToTarget();
        } else {
            if (VivoNetEvolve.getInstance() != null) {
                VivoNetEvolve.getInstance().startMonitorProcStartNetwork();
            }
            this.mScheduler.obtainMessage(3).sendToTarget();
            this.mScheduler.sendMessageDelayed(this.mScheduler.obtainMessage(4), 10000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void sendStates(boolean begin, int tid, String reason) {
        onSceneChangeNotify(-1, -1, begin, -1, -1, tid, null, null, null, -1, reason, -1L);
    }

    private class H extends Handler {
        private static final int MSG_REGISTER_NET = 1;
        private static final int MSG_SCAN_CAMERA_END = 4;
        private static final int MSG_SCAN_CAMERA_START = 3;
        private static final int MSG_TIMEOUT = 2;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    ScanScene.this.registerNetListener();
                    break;
                case 2:
                    ScanScene.this.sendStates(false, ((Integer) msg.obj).intValue(), SceneConstants.SCAN_REASON_NET_BOOST);
                    break;
                case 3:
                    if (!ScanScene.sCameraStart) {
                        ScanScene.sCameraStart = true;
                        ScanScene.this.sendStates(true, -1, SceneConstants.SCAN_REASON_SCENE_SWITCH);
                        break;
                    }
                    break;
                case 4:
                    if (ScanScene.sCameraStart) {
                        ScanScene.sCameraStart = false;
                        ScanScene.this.sendStates(false, -1, SceneConstants.SCAN_REASON_SCENE_SWITCH);
                        break;
                    }
                    break;
            }
        }
    }
}
