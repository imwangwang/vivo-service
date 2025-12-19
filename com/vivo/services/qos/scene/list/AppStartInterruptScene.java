package com.vivo.services.qos.scene.list;

import android.content.Context;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.SceneStateManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class AppStartInterruptScene extends BaseScene {
    private boolean bInterrupt;
    private long mDownTime;
    private long mEnterInterruptSceneTime;
    private long mExitInterruptSceneTime;
    private int mInterruptCount;
    private final Runnable mInterruptTimeoutRunnable;

    public AppStartInterruptScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.bInterrupt = false;
        this.mInterruptCount = 0;
        this.mInterruptTimeoutRunnable = new Runnable() { // from class: com.vivo.services.qos.scene.list.AppStartInterruptScene$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.timeout2ExitInterruptScene();
            }
        };
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("AppStartInterruptScene Information:");
        pw.println("enterInterruptSceneTime:" + covertCurrentTimeToDateString(this.mEnterInterruptSceneTime));
        pw.println("exitInterruptSceneTime:" + covertCurrentTimeToDateString(this.mExitInterruptSceneTime));
    }

    private static String covertCurrentTimeToDateString(long timestamp) {
        Date date = new Date(timestamp);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault());
        return sdf.format(date);
    }

    public void notifyDownEvent() {
        this.mDownTime = System.currentTimeMillis();
    }

    public void notifyStartHome() {
        long mStartHomeTime = System.currentTimeMillis();
        if (mStartHomeTime <= this.mDownTime || mStartHomeTime - this.mDownTime >= 700) {
            if (mStartHomeTime - this.mDownTime > 1000 && this.bInterrupt) {
                notifyInterruptScene(false);
                this.mInterruptCount = 0;
                this.mExitInterruptSceneTime = System.currentTimeMillis();
                this.mScheduler.removeCallbacks(this.mInterruptTimeoutRunnable);
                return;
            }
            return;
        }
        this.mInterruptCount++;
        if (this.mInterruptCount > 1 && !this.bInterrupt) {
            notifyInterruptScene(true);
            this.mEnterInterruptSceneTime = System.currentTimeMillis();
            this.mScheduler.postDelayed(this.mInterruptTimeoutRunnable, 10000L);
        }
    }

    public void notifyInterruptScene(boolean enter) {
        this.bInterrupt = enter;
        VSlog.d(this.TAG, "notifyInterruptScene " + enter);
        SceneStateManager.setInterruptState(enter);
        if (enter) {
            onSceneChangeNotify(-1, -1, true, -1, -1, -1, "", "", "", -1, "enter interrupt", -1L);
        } else {
            onSceneChangeNotify(-1, -1, false, -1, -1, -1, "", "", "", -1, "exit interrupt", -1L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void timeout2ExitInterruptScene() {
        if (this.bInterrupt && System.currentTimeMillis() - this.mDownTime < 1000) {
            VSlog.e(this.TAG, "maybe still in interrupt scene,delay timeout msg again");
            this.mScheduler.postDelayed(this.mInterruptTimeoutRunnable, 10000L);
        } else {
            VSlog.d(this.TAG, "timeout2ExitInterruptScene");
            notifyInterruptScene(false);
            this.mInterruptCount = 0;
            this.mExitInterruptSceneTime = System.currentTimeMillis();
        }
    }
}
