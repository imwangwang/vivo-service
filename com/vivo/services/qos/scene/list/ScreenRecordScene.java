package com.vivo.services.qos.scene.list;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.provider.Settings;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.SceneStateManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class ScreenRecordScene extends BaseScene {
    private static final String VIVO_SCREEN_RECORD_SWITCH = "vivo_screen_record_switch_setting";
    private boolean mScreenRecordEnable;
    private SettingsObserver mSettingsObserver;

    public ScreenRecordScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mScreenRecordEnable = false;
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
        this.mSettingsObserver = new SettingsObserver(this.mScheduler);
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.ScreenRecordScene$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$active$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$active$0() {
        updateSettings();
        registerContentObserver();
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
        pw.println("ScreenRecord Scene Information:");
        pw.println("mScreenRecordEnable=" + this.mScreenRecordEnable);
        pw.println("FocusApp=" + SceneStateManager.getFocusAppPkg());
        pw.println("mPid=" + SceneStateManager.getFocusAppPid());
    }

    private void registerContentObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(Settings.System.getUriFor(VIVO_SCREEN_RECORD_SWITCH), false, this.mSettingsObserver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSettings() {
        boolean isRecording = Settings.System.getInt(this.mContext.getContentResolver(), VIVO_SCREEN_RECORD_SWITCH, 0) > 0;
        if (this.mScreenRecordEnable != isRecording) {
            this.mScreenRecordEnable = isRecording;
            onSceneChangeNotify(-1, -1, isRecording, -1, -1, -1, null, null, null, -1, null, -1L);
        }
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            ScreenRecordScene.this.updateSettings();
        }
    }
}
