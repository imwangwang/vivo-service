package com.vivo.services.qos.scene.list;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import com.android.server.am.frozen.policy.BenchMarkMode;
import com.vivo.services.qos.QoSConstants;
import com.vivo.services.qos.QoSCoreThread;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.SceneConstants;
import com.vivo.services.rms.GameOptManager;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class GameScene extends BaseScene implements ProcessInfo.StateChangeListener {
    private static final int ACTIVE_MASKS = 8;
    private static final int NOTIFY_GAME_HANG_UP = 0;
    private static final int SET_GAME_HANG_UP_PLAYING = 1;
    private int mFirstGamePid;
    private String mFirstGamePkg;
    private int mFirstGameUid;
    private boolean mGameHangUpInPlaying;
    private int mGameHangUpPid;
    private boolean mGameHangUpState;
    private int mGameHangUpUid;
    private final ArrayList<String> mGameList;
    private final Handler mHandler;
    private int mLiveBroadcastPid;
    private String mLiveBroadcastPkg;
    private boolean mPlaying;
    private int mYSPid;
    private boolean mYSPlaying;
    private ProcessInfo mYSProcessInfo;

    public GameScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mGameList = new ArrayList<String>() { // from class: com.vivo.services.qos.scene.list.GameScene.1
            {
                add("com.miHoYo.ys");
                add("com.miHoYo.Yuanshen");
                add("com.netease.party.vivo");
                add("com.netease.party");
                add("com.miHoYo.hkrpg");
                add("com.mobile.legends");
                add(Vivo4DGameVibratorService.PUBG_PKG);
                add(Vivo4DGameVibratorService.BGMI_PKG);
                add("com.miHoYo.GenshinImpact");
                add("com.HoYoverse.hkrpgoversea");
            }
        };
        this.mHandler = new H(QoSCoreThread.getInstance().getLooper());
        setScheduler(this.mHandler);
        this.mHandler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.GameScene$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                SystemProperties.set("persist.vivo.qos.gamehangup.support", "true");
            }
        });
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("Game Scene Information:");
        pw.println();
        pw.println("mPlaying=" + this.mPlaying);
        pw.println("mFirstGamePkg=" + this.mFirstGamePkg);
        pw.println("mFirstGameUid=" + this.mFirstGameUid);
        pw.println("mFirstGamePid=" + this.mFirstGamePid);
        pw.println("mLiveBroadcastPid=" + this.mLiveBroadcastPid);
        pw.println("mLiveBroadcastPkg=" + this.mLiveBroadcastPkg);
        if (this.mYSPlaying) {
            pw.println("mYSProcessInfo=" + this.mYSProcessInfo);
        }
        pw.println("-----------------HangUp-----------------");
        pw.println("mGameHangUpState=" + this.mGameHangUpState);
        if (this.mGameHangUpState) {
            pw.println("mGameHangUpInPlaying=" + this.mGameHangUpInPlaying);
            pw.println("mGameHangUpPid=" + this.mGameHangUpPid);
        }
        pw.println("-----------------GameOpt----------------");
        GameOptManager.dump(pw);
    }

    @Override // com.vivo.services.rms.ProcessInfo.StateChangeListener
    public void onStateChanged(int mask, boolean visible, ProcessInfo processInfo) {
        if ((mask & 8) != 0 && !processInfo.isVisible() && this.mGameList.contains(processInfo.mPkgName)) {
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2, processInfo), 1000L);
        }
    }

    public void onStateChanged(String pkg, int pid, int uid, boolean start) {
        if (start) {
            this.mPlaying = true;
            this.mFirstGamePkg = pkg;
            this.mFirstGamePid = pid;
            this.mFirstGameUid = uid;
            sendStates(true, uid, pid, pkg, SceneConstants.GAME_REASON_SCENE_SWITCH);
            VSlog.d(this.TAG, "enterGame pkgName : " + pkg + " uid " + uid + " pid " + pid);
            if (this.mLiveBroadcastPid > 0) {
                sendStates(true, 0, this.mLiveBroadcastPid, this.mLiveBroadcastPkg, SceneConstants.GAME_REASON_LIVE_GAME);
                return;
            }
            return;
        }
        this.mPlaying = false;
        this.mFirstGamePkg = null;
        this.mFirstGamePid = 0;
        this.mFirstGameUid = 0;
        sendStates(false, uid, pid, pkg, SceneConstants.GAME_REASON_SCENE_SWITCH);
        VSlog.d(this.TAG, "exitGame pkgName : " + pkg + " pid " + pid);
        if (this.mLiveBroadcastPid > 0) {
            sendStates(false, 0, this.mLiveBroadcastPid, this.mLiveBroadcastPkg, SceneConstants.GAME_REASON_LIVE_GAME);
        }
    }

    public void notifyFocusApp(String pkgName, int uid, int pid) {
        if (this.mYSPlaying || pkgName == null || !this.mGameList.contains(pkgName)) {
            return;
        }
        if (pid > 0 && pid == this.mGameHangUpPid) {
            this.mGameHangUpInPlaying = true;
            VSlog.d(this.TAG, "Game HangUp return, notifyFocusApp pid=" + pid);
            return;
        }
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(pid);
        VSlog.d(this.TAG, "notifyFocusApp game mode pkgName : " + pkgName + " uid " + uid + " pid " + pid);
        if (processInfo != null) {
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(1, processInfo), 1000L);
        }
    }

    public void notifyRecordStateChange(int pid, int uid, boolean start) {
        ProcessInfo pi = AppManager.getInstance().getProcessInfo(pid);
        if (pi == null) {
            return;
        }
        if (start) {
            if (pi.hasVirualDisplay()) {
                this.mLiveBroadcastPid = pid;
                this.mLiveBroadcastPkg = pi.mPkgName;
                if (GameOptManager.isGamePlaying()) {
                    sendStates(true, uid, pid, pi.mPkgName, SceneConstants.GAME_REASON_LIVE_GAME);
                    return;
                }
                return;
            }
            return;
        }
        if (this.mLiveBroadcastPid > 0 && this.mLiveBroadcastPid == pid) {
            this.mLiveBroadcastPid = -1;
            this.mLiveBroadcastPkg = null;
            if (GameOptManager.isGamePlaying()) {
                sendStates(false, uid, pid, pi.mPkgName, SceneConstants.GAME_REASON_LIVE_GAME);
            }
        }
    }

    public void onProcessDied(int pid, String procName) {
        if (this.mYSPlaying && this.mYSProcessInfo != null && pid == this.mYSPid && procName != null && procName.equals(this.mYSProcessInfo.mPkgName)) {
            this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(2), 1000L);
            VSlog.d(this.TAG, "onProcessDied sendExitGame : " + procName + pid);
        }
        if (this.mGameHangUpState) {
            if (this.mGameHangUpPid == pid) {
                this.mGameHangUpState = false;
                this.mGameHangUpPid = 0;
                this.mGameHangUpUid = 0;
                this.mGameHangUpInPlaying = false;
            } else if (QoSConstants.PKG_VIVO_GAME.equals(procName)) {
                notifyGameHangUpStatus(0, this.mGameHangUpUid, this.mGameHangUpPid, false);
                VSlog.d(this.TAG, "game center died exitGameHangUp pid= " + this.mGameHangUpPid);
            }
        }
        if (this.mLiveBroadcastPid == pid) {
            sendStates(false, 0, this.mLiveBroadcastPid, this.mLiveBroadcastPkg, SceneConstants.GAME_REASON_LIVE_GAME);
            this.mLiveBroadcastPid = -1;
            this.mLiveBroadcastPkg = null;
        }
    }

    public void notifyGameHangUpStatus(int state, int uid, int pid, boolean start) {
        ProcessInfo pi = AppManager.getInstance().getProcessInfo(pid);
        if (pi == null) {
            return;
        }
        if (state == 0) {
            if (start) {
                if (GameOptManager.isGamePlaying()) {
                    GameOptManager.exitGame(pi.mPkgName, pid);
                    this.mGameHangUpInPlaying = true;
                }
                this.mGameHangUpState = true;
                this.mGameHangUpPid = pid;
                this.mGameHangUpUid = uid;
                sendStates(true, this.mGameHangUpUid, this.mGameHangUpPid, pi.mPkgName, SceneConstants.GAME_REASON_HANG_UP_SWITCH);
                VSlog.d(this.TAG, "Game HangUp start pid=" + this.mGameHangUpPid + " playing=" + this.mGameHangUpInPlaying);
                return;
            }
            this.mGameHangUpState = false;
            this.mGameHangUpPid = 0;
            this.mGameHangUpUid = 0;
            sendStates(false, uid, pid, pi.mPkgName, SceneConstants.GAME_REASON_HANG_UP_SWITCH);
            if (this.mGameHangUpInPlaying) {
                GameOptManager.enterGame(pi.mPkgName, pid);
                this.mGameHangUpInPlaying = false;
            }
            VSlog.d(this.TAG, "Game HangUp end pid=" + pid);
            return;
        }
        if (state == 1 && pid > 0 && pid == this.mGameHangUpPid) {
            this.mGameHangUpInPlaying = true;
            VSlog.d(this.TAG, "Game HangUp mGameHangUpInPlaying pid=" + pid);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleYSEnterGame(ProcessInfo processInfo) {
        if (!this.mYSPlaying && processInfo != null && processInfo.isVisible() && !BenchMarkMode.getInstance().isInBenchmarkMode()) {
            GameOptManager.enterGame(processInfo.mPkgName, processInfo.mPid);
            this.mYSPlaying = true;
            this.mYSProcessInfo = processInfo;
            this.mYSPid = this.mYSProcessInfo.mPid;
            this.mYSProcessInfo.addStateChangedListener(this);
            VSlog.d(this.TAG, "MSG_YS_ENTER_GAME " + this.mYSProcessInfo.mPkgName);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleYSExitGame() {
        if (this.mYSPlaying && this.mYSProcessInfo != null && !this.mYSProcessInfo.isVisible()) {
            GameOptManager.exitGame(this.mYSProcessInfo.mPkgName, this.mYSPid);
            this.mYSProcessInfo.removeStateChangedListener(this);
            VSlog.d(this.TAG, "MSG_YS_EXIT_GAME " + this.mYSProcessInfo.mPkgName);
            this.mYSProcessInfo = null;
            this.mYSPlaying = false;
            this.mYSPid = 0;
        }
    }

    private void sendStates(boolean begin, int uid, int pid, String pkgName, String reason) {
        onSceneChangeNotify(-1, -1, begin, uid, pid, -1, pkgName, pkgName, null, -1, reason, -1L);
    }

    private class H extends Handler {
        private static final int MSG_YS_ENTER_GAME = 1;
        private static final int MSG_YS_EXIT_GAME = 2;

        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    GameScene.this.handleYSEnterGame((ProcessInfo) msg.obj);
                    break;
                case 2:
                    GameScene.this.handleYSExitGame();
                    break;
            }
        }
    }
}
