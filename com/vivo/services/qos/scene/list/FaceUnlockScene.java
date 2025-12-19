package com.vivo.services.qos.scene.list;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.KeyEvent;
import com.vivo.services.qos.scene.BaseScene;
import com.vivo.services.qos.scene.SceneStateManager;
import com.vivo.services.qos.util.DeviceUtils;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FaceUnlockScene extends BaseScene {
    private static final long DEFAULT_FACE_UNLOCK_TIMEOUT = 4000;
    private static final int FACE_UI_UID = 1000;
    private static final String FACE_UNLOCK_KEYGUARD_ENABLED = "face_unlock_keyguard_enabled";
    private static final String FACE_UNLOCK_KEYGUARD_KEEP = "faceunlock_keyguard_keep";
    private static final String FACE_UNLOCK_PRIVACY_ENABLED = "faceunlock_privacy_enabled";
    private AppManager mAppManager;
    private String mCallingPackageName;
    private int mCallingPid;
    private int mCallingUid;
    private boolean mFaceUnlockKeyguardEnabled;
    private boolean mFaceUnlockKeyguardKeep;
    private boolean mFaceUnlockPrivacyEnabled;
    private final Runnable mFaceUnlockTimeout;
    private boolean mFaceUnlocking;
    private final boolean mKeyguardShown;
    private long mLastPowerKeyDownTime;
    private final Object mLock;
    private final Runnable mPreSpeedUpTimeout;
    private SettingsObserver mSettingsObserver;

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        synchronized (this.mLock) {
            onSceneChangeNotify(this.mCallingUid, this.mCallingPid, false, -1, -1, -1, this.mCallingPackageName, null, null, 3, "timeout", -1L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1() {
        int pid = getFaceUIPid();
        if (pid > 0) {
            onSceneChangeNotify(-1, -1, false, -1, pid, -1, null, null, null, 1, null, -1L);
        }
    }

    public FaceUnlockScene(int sceneId, String sceneName, Context context) {
        super(sceneId, sceneName, context);
        this.mLock = new Object();
        this.mKeyguardShown = false;
        this.mFaceUnlockKeyguardEnabled = false;
        this.mFaceUnlockKeyguardKeep = false;
        this.mFaceUnlockPrivacyEnabled = false;
        this.mFaceUnlocking = false;
        this.mCallingPackageName = null;
        this.mCallingPid = -1;
        this.mCallingUid = -1;
        this.mFaceUnlockTimeout = new Runnable() { // from class: com.vivo.services.qos.scene.list.FaceUnlockScene$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$0();
            }
        };
        this.mPreSpeedUpTimeout = new Runnable() { // from class: com.vivo.services.qos.scene.list.FaceUnlockScene$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$new$1();
            }
        };
        this.mLastPowerKeyDownTime = 0L;
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void active() {
        this.mSettingsObserver = new SettingsObserver(this.mScheduler);
        this.mAppManager = AppManager.getInstance();
        this.mScheduler.post(new Runnable() { // from class: com.vivo.services.qos.scene.list.FaceUnlockScene$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$active$2();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$active$2() {
        updateSettings();
        registerContentObserver();
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void inactive() {
    }

    @Override // com.vivo.services.qos.scene.BaseScene
    protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
    }

    public void onPreFaceUnlock(int reason, int startType, Bundle extras) {
        if (!checkReason(reason)) {
            VSlog.w(this.TAG, "onPreFaceUnlock: invalid reason=" + reason);
        } else {
            VSlog.i(this.TAG, "onPreFaceUnlock: reason=" + reasonToString(reason) + ", extras=" + extras + ", delta=" + (System.currentTimeMillis() - this.mLastPowerKeyDownTime) + " ms.");
            onFaceUnlockStateChanged("com.android.systemui", -1, -1, startType, true, false);
        }
    }

    public void onKeyEvent(KeyEvent event, int startType) {
        if (!DeviceUtils.isScreenOn() && event.getKeyCode() == 26 && event.getAction() == 0) {
            this.mLastPowerKeyDownTime = System.currentTimeMillis();
            preSpeedUpIfNeeded(startType);
        }
    }

    public void onFaceUnlockStateChanged(String callingPackageName, int callingUid, int callingPid, int startType, boolean start, boolean succeeded) {
        if (start && callingUid == -1) {
            ProcessInfo processInfo = null;
            if ("com.android.systemui".equals(callingPackageName)) {
                processInfo = this.mAppManager.getProcessInfo(SceneStateManager.getSystemUiPid());
            } else if ("com.android.settings".equals(callingPackageName)) {
                callingUid = 1000;
                processInfo = this.mAppManager.getProcessInfo(1000, callingPackageName);
            }
            if (processInfo != null) {
                callingPid = processInfo.mPid;
            }
        }
        synchronized (this.mLock) {
            if (this.mFaceUnlockKeyguardEnabled || this.mFaceUnlockPrivacyEnabled) {
                if (this.mFaceUnlocking == start) {
                    return;
                }
                if (start) {
                    enterFaceUnlockScene(callingPackageName, callingUid, callingPid, startType);
                } else {
                    exitFaceUnlockScene(succeeded ? "succeeded" : "failed", startType);
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSettings() {
        this.mFaceUnlockKeyguardEnabled = Settings.Secure.getInt(this.mContext.getContentResolver(), "face_unlock_keyguard_enabled", 0) == 1;
        this.mFaceUnlockKeyguardKeep = Settings.Secure.getInt(this.mContext.getContentResolver(), "faceunlock_keyguard_keep", 1) == 1;
        this.mFaceUnlockPrivacyEnabled = Settings.Secure.getInt(this.mContext.getContentResolver(), "faceunlock_privacy_enabled", 0) == 1;
        VSlog.i(this.TAG, "updateSettings: mFaceUnlockKeyguardEnabled=" + this.mFaceUnlockKeyguardEnabled + ", mFaceUnlockKeyguardKeep=" + this.mFaceUnlockKeyguardKeep + ", mFaceUnlockPrivacyEnabled=" + this.mFaceUnlockPrivacyEnabled);
    }

    private void registerContentObserver() {
        ContentResolver cr = this.mContext.getContentResolver();
        if (cr != null) {
            cr.registerContentObserver(Settings.Secure.getUriFor("face_unlock_keyguard_enabled"), false, this.mSettingsObserver);
            cr.registerContentObserver(Settings.Secure.getUriFor("faceunlock_keyguard_keep"), false, this.mSettingsObserver);
            cr.registerContentObserver(Settings.Secure.getUriFor("faceunlock_privacy_enabled"), false, this.mSettingsObserver);
        }
    }

    private void preSpeedUpIfNeeded(int startType) {
        int pid;
        if (this.mFaceUnlockKeyguardEnabled && (pid = getFaceUIPid()) > 0) {
            if (this.mScheduler.hasCallbacks(this.mPreSpeedUpTimeout)) {
                this.mScheduler.removeCallbacks(this.mPreSpeedUpTimeout);
            } else {
                sendFaceUnlockStatus(null, -1, pid, startType, true, null);
            }
            this.mScheduler.postDelayed(this.mPreSpeedUpTimeout, 1000L);
        }
    }

    private void setCallingInfo(String callingPackageName, int callingUid, int callingPid) {
        this.mCallingPackageName = callingPackageName;
        this.mCallingUid = callingUid;
        this.mCallingPid = callingPid;
    }

    private void scheduleFaceUnlockTimeout() {
        this.mScheduler.removeCallbacks(this.mFaceUnlockTimeout);
        this.mScheduler.postDelayed(this.mFaceUnlockTimeout, DEFAULT_FACE_UNLOCK_TIMEOUT);
    }

    private void exitFaceUnlockScene(String reason, int startType) {
        if (this.mFaceUnlocking) {
            this.mFaceUnlocking = false;
            this.mScheduler.removeCallbacks(this.mFaceUnlockTimeout);
            sendFaceUnlockStatus(this.mCallingPackageName, this.mCallingUid, this.mCallingPid, startType, false, reason);
            setCallingInfo(null, -1, -1);
        }
    }

    private void enterFaceUnlockScene(String pkgName, int uid, int pid, int startType) {
        if (!this.mFaceUnlocking) {
            this.mFaceUnlocking = true;
            setCallingInfo(pkgName, uid, pid);
            sendFaceUnlockStatus(pkgName, uid, pid, startType, true, getReasonFromPkgName());
            scheduleFaceUnlockTimeout();
        }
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

    private void sendFaceUnlockStatus(String pkgName, int uid, int pid, int startType, boolean begin, String reason) {
        onSceneChangeNotify(uid, pid, begin, -1, -1, -1, pkgName, null, null, startType, reason, -1L);
    }

    private int getFaceUIPid() {
        ProcessInfo processInfo = AppManager.getInstance().getProcessInfo(1000, "com.vivo.faceui");
        if (processInfo != null) {
            return processInfo.mPid;
        }
        return -1;
    }

    private boolean checkReason(int reason) {
        switch (reason) {
            case 1:
            case 2:
                return true;
            default:
                return false;
        }
    }

    private String reasonToString(int reason) {
        switch (reason) {
            case 1:
                return "power key";
            case 2:
                return "raise up";
            default:
                return "unknown";
        }
    }

    private boolean isKeyguard(String pkgName) {
        return "com.android.systemui".equals(pkgName);
    }

    private boolean isSettings(String pkgName) {
        return "com.android.settings".equals(pkgName);
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange) {
            FaceUnlockScene.this.updateSettings();
        }
    }
}
