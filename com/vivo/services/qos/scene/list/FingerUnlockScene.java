package com.vivo.services.qos.scene.list;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.provider.Settings;
import android.view.KeyEvent;
import com.vivo.services.qos.scene.BaseScene;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FingerUnlockScene extends BaseScene {
    private static final long DEFAULT_FINGERPRINT_ANIM_TIMEOUT = 1000;
    private static final long DEFAULT_FINGERPRINT_VERIFY_TIMEOUT = 1000;
    private static final String FINGER_PLAY_ANIM_COMPLETELY = "finger_play_anim_completely";
    private boolean mAuthenticating;
    private String mCallingPackageName;
    private int mCallingPid;
    private int mCallingUid;
    private boolean mFingerPlayAnimCompletely;
    private final Runnable mFingerprintUnlockTimeout;
    private final Object mLock;
    private SettingsObserver mSettingsObserver;
    private boolean mVerifying;

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        synchronized (this.mLock) {
            onSceneChangeNotify(this.mCallingUid, this.mCallingPid, false, -1, -1, -1, this.mCallingPackageName, null, null, -1, "timeout", -1L);
        }
    }

    public FingerUnlockScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mLock = new Object();
        this.mAuthenticating = false;
        this.mVerifying = false;
        this.mFingerprintUnlockTimeout = new Runnable() { // from class: com.vivo.services.qos.scene.list.FingerUnlockScene$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        };
        this.mFingerPlayAnimCompletely = false;
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
        this.mSettingsObserver = new SettingsObserver(this.mScheduler);
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.FingerUnlockScene$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$active$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$active$1() {
        updateSettings();
        registerContentObserver();
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    public void onKeyEvent(KeyEvent event) {
        if (isFingerprintClick(event)) {
            onVerifyStateChanged(true, true);
        }
    }

    public void onAuthenticationStateChanged(String callingPackageName, int callingUid, int callingPid, boolean authenticate, boolean justRecord) {
        synchronized (this.mLock) {
            if (this.mAuthenticating == authenticate) {
                return;
            }
            if (authenticate && justRecord) {
                setCallingInfo(callingPackageName, callingUid, callingPid);
            } else {
                this.mAuthenticating = authenticate;
                VSlog.i(this.TAG, "onAuthenticationStateChanged: " + (authenticate ? "authenticate" : "cancelAuthentication") + ", callingPackageName=" + this.mCallingPackageName + ", callingUid=" + this.mCallingUid + ", callingPid=" + this.mCallingPid);
            }
        }
    }

    public void onVerifyStateChanged(boolean start, boolean succeeded) {
        boolean log;
        String str;
        synchronized (this.mLock) {
            try {
                if (start) {
                    log = enterFingerprintUnlockScene();
                } else if (succeeded && isKeyguard(this.mCallingPackageName) && this.mFingerPlayAnimCompletely) {
                    this.mScheduler.removeCallbacks(this.mFingerprintUnlockTimeout);
                    this.mScheduler.postDelayed(new Runnable() { // from class: com.vivo.services.qos.scene.list.FingerUnlockScene$$ExternalSyntheticLambda2
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$onVerifyStateChanged$2();
                        }
                    }, 1000L);
                    log = true;
                } else {
                    log = exitFingerprintUnlockScene(succeeded ? "succeeded" : "failed");
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        if (log) {
            String str2 = this.TAG;
            StringBuilder sbAppend = new StringBuilder().append("onVerifyStateChanged: ");
            if (start) {
                str = "start.";
            } else {
                str = "end[" + (succeeded ? "succeeded]." : "failed].");
            }
            VSlog.i(str2, sbAppend.append(str).toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onVerifyStateChanged$2() {
        synchronized (this.mLock) {
            exitFingerprintUnlockScene("succeeded");
        }
    }

    private boolean isFingerprintClick(KeyEvent event) {
        return event.getKeyCode() == 504 && event.getAction() == 0;
    }

    private boolean isKeyguard(String pkgName) {
        return "com.vivo.fingerprintui".equals(pkgName);
    }

    private boolean isSettings(String pkgName) {
        return "com.android.settings".equals(pkgName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSettings() {
        this.mFingerPlayAnimCompletely = Settings.System.getInt(this.mContext.getContentResolver(), FINGER_PLAY_ANIM_COMPLETELY, 1) == 1;
        VSlog.i(this.TAG, "updateSettings: mFingerPlayAnimCompletely=" + this.mFingerPlayAnimCompletely);
    }

    private void registerContentObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(Settings.System.getUriFor(FINGER_PLAY_ANIM_COMPLETELY), false, this.mSettingsObserver);
        }
    }

    private boolean enterFingerprintUnlockScene() {
        if (!this.mAuthenticating || this.mVerifying) {
            return false;
        }
        this.mVerifying = true;
        sendFingerprintUnlockStatus(this.mCallingPackageName, this.mCallingUid, this.mCallingPid, true, getReasonFromPkgName());
        return true;
    }

    private boolean exitFingerprintUnlockScene(String reason) {
        if (!this.mVerifying) {
            return false;
        }
        this.mVerifying = false;
        this.mScheduler.removeCallbacks(this.mFingerprintUnlockTimeout);
        sendFingerprintUnlockStatus(this.mCallingPackageName, this.mCallingUid, this.mCallingPid, false, reason);
        return true;
    }

    private void setCallingInfo(String callingPackageName, int callingUid, int callingPid) {
        this.mCallingPackageName = callingPackageName;
        this.mCallingUid = callingUid;
        this.mCallingPid = callingPid;
    }

    private String getReasonFromPkgName() {
        if (isKeyguard(this.mCallingPackageName)) {
            return "keyguard";
        }
        if (isSettings(this.mCallingPackageName)) {
            return "privacy";
        }
        return "other";
    }

    private void sendFingerprintUnlockStatus(String pkgName, int uid, int pid, boolean begin, String reason) {
        onSceneChangeNotify(uid, pid, begin, -1, -1, -1, pkgName, null, null, -1, reason, -1L);
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            FingerUnlockScene.this.updateSettings();
        }
    }
}
