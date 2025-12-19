package com.vivo.services.qos.scene.list;

import android.content.Context;
import com.vivo.services.qos.scene.BaseScene;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class VideoCallScene extends BaseScene {
    private static final int FACE_TIME_END = 3;
    private static final int FACE_TIME_PAUSE = 2;
    private static final int FACE_TIME_START = 1;
    private static final ArrayList<String> sAppTelephoneApp = new ArrayList<>();
    private String mFocusApp;
    private int mPid;
    private int mUid;
    private int mVideoCallState;

    static {
        sAppTelephoneApp.add("com.tencent.mm");
        sAppTelephoneApp.add("com.tencent.mobileqq");
        sAppTelephoneApp.add("com.systec.umeeting");
        sAppTelephoneApp.add("com.alibaba.android.rimet");
        sAppTelephoneApp.add("com.tencent.wework");
        sAppTelephoneApp.add("com.sie.mp");
    }

    public VideoCallScene(int sceneId, String sceneName, Context context) {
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
        pw.println("Video call Scene Information:");
        pw.println("mVideoCallState=" + this.mVideoCallState);
        pw.println("FocusApp=" + this.mFocusApp);
        pw.println("mUid=" + this.mUid);
        pw.println("mPid=" + this.mPid);
    }

    public void notifyFaceTimeState(int state) {
        if ((state == 1 || state == 2 || state == 3) && this.mVideoCallState != state) {
            this.mVideoCallState = state;
            onSceneChangeNotify(-1, -1, state == 1, -1, -1, -1, null, null, null, -1, null, -1L);
        }
    }

    public void notifyVideoCallState(int state) {
        if (this.mVideoCallState != state) {
            this.mVideoCallState = state;
            onSceneChangeNotify(-1, -1, state == 1, -1, -1, -1, null, null, null, -1, null, -1L);
        }
    }
}
