package com.android.server.wm;

import android.content.Context;
import android.os.FtBuild;
import android.view.SurfaceControl;
import com.android.server.power.stats.dev.WifiCalc$$ExternalSyntheticLambda0;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class FingerprintIconWindow {
    public static final String STR_APP_ENCRYPTION = "com.android.settings/com.vivo.settings.secret.PasswordActivity";
    public static final String STR_APP_ENCRYPTION_MULTI = "com.android.settings/com.vivo.settings.secret.PasswordActivityMultiWindow";
    public static final String STR_BIOMETRIC_PROMPT = "BiometricPrompt";
    public static final String STR_CHILDREN_VERIFY = "com.vivo.childrenmode/com.vivo.childrenmode.activity.VerifyLockScreenPwdActivity";
    private static final String TAG = "FingerprintIconWindow";
    private SurfaceControl colorfadeSurfaceControl;
    private Context mContext;
    private SurfaceControl mUdFingerOriginalParentSC;
    private WindowManagerService mWMS;
    public static String STR_APP_ENCRYPTION_VERIFY = "";
    public static String STR_ENROLL = "";
    public static String STR_SETTINGS_VERIFY = "";
    private boolean mIsIconOnOriginalWin = true;
    private final SurfaceControl.Transaction mTransaction = new SurfaceControl.Transaction();
    public final int WIN_ADD = 0;
    public final int WIN_REMOVE = 1;
    public final int COLOR_FADE_ADD = 2;
    public final int COLOR_FADE_REMOVE = 3;

    public FingerprintIconWindow(Context context) {
        this.mContext = context;
        initReparentWindowName();
    }

    public void setWindowManagerService(WindowManagerService wms) {
        this.mWMS = wms;
    }

    private void initReparentWindowName() {
        if (FtBuild.isOverSeas()) {
            STR_SETTINGS_VERIFY = "com.android.settings/com.vivo.settings.biometric.fingerprint.optical.OpticalFingerprintAuthenticateActivity";
            STR_ENROLL = "FingerprintEnrollEnrolling";
            STR_APP_ENCRYPTION_VERIFY = "com.android.settings/com.vivo.settings.secret.ChooseSecretLockGeneric";
        } else {
            STR_SETTINGS_VERIFY = "com.vivo.fingerprint/com.vivo.fingerprint.activity.fingerprintverify.FingerprintAuthActivity";
            STR_ENROLL = ".activity.enroll.FingerprintEnrollActivity";
            STR_APP_ENCRYPTION_VERIFY = "com.android.settings/com.vivo.settings.secret.softwarelock.core.verifier.activity.SoftwareVerifierActivity";
        }
    }

    public boolean isWinAdded(WindowState windowFingerprintIcon, WindowState another) {
        if (windowFingerprintIcon != null && another != null) {
            return true;
        }
        return false;
    }

    public boolean setColorfadeSurface(SurfaceControl surfaceControl) {
        if (this.colorfadeSurfaceControl != surfaceControl) {
            this.colorfadeSurfaceControl = surfaceControl;
            return true;
        }
        return false;
    }

    public void reparent(WindowState windowFingerprintIcon, WindowState another, int type) {
        if (this.mWMS == null) {
            debug("reparent fingerprint icon fail, mWMS == null.", new Object[0]);
            return;
        }
        if (type == 0) {
            WindowManagerGlobalLock windowManagerGlobalLock = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock) {
                if (windowFingerprintIcon != null) {
                    try {
                        if (windowFingerprintIcon.getParent() != null && windowFingerprintIcon.getParent().getSurfaceControl() != null && windowFingerprintIcon.getSurfaceControl() != null && another != null && another.getSurfaceControl() != null && this.mTransaction != null) {
                            try {
                                this.mUdFingerOriginalParentSC = windowFingerprintIcon.getParent().getSurfaceControl();
                                debug("ud finger reparent to win: " + another + ", original parent SC: " + this.mUdFingerOriginalParentSC, new Object[0]);
                                this.mTransaction.reparent(windowFingerprintIcon.getSurfaceControl(), another.getSurfaceControl());
                                this.mTransaction.setLayer(windowFingerprintIcon.getSurfaceControl(), 2147483645);
                                this.mTransaction.addTransactionCommittedListener(new WifiCalc$$ExternalSyntheticLambda0(), new SurfaceControl.TransactionCommittedListener() { // from class: com.android.server.wm.FingerprintIconWindow$$ExternalSyntheticLambda0
                                    @Override // android.view.SurfaceControl.TransactionCommittedListener
                                    public final void onTransactionCommitted() {
                                        FingerprintIconWindow.debug("reparent transaction apply already callback", new Object[0]);
                                    }
                                }).apply();
                                this.mIsIconOnOriginalWin = false;
                            } catch (Exception e) {
                                VSlog.w(TAG, "reparent err :  ", e);
                            }
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                    } finally {
                        WindowManagerService.resetPriorityAfterLockedSection();
                    }
                }
                debug("WIN_ADD, reparent fingerprint icon fail !!", new Object[0]);
                return;
            }
        }
        if (type == 1) {
            WindowManagerGlobalLock windowManagerGlobalLock2 = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock2) {
                if (windowFingerprintIcon != null) {
                    try {
                        if (windowFingerprintIcon.getSurfaceControl() != null && this.mUdFingerOriginalParentSC != null && this.mTransaction != null) {
                            if (this.mIsIconOnOriginalWin) {
                                debug("fp icon already reparent to mUdFingerOriginalParentSC", new Object[0]);
                                WindowManagerService.resetPriorityAfterLockedSection();
                                return;
                            }
                            try {
                                this.mTransaction.show(this.mUdFingerOriginalParentSC);
                                debug("ud finger " + windowFingerprintIcon.getSurfaceControl() + " reparent to mUdFingerOriginalParentSC " + this.mUdFingerOriginalParentSC, new Object[0]);
                                this.mTransaction.reparent(windowFingerprintIcon.getSurfaceControl(), this.mUdFingerOriginalParentSC);
                                this.mTransaction.setLayer(windowFingerprintIcon.getSurfaceControl(), 0);
                                if (windowFingerprintIcon != null && this.mTransaction != null && this.colorfadeSurfaceControl != null) {
                                    this.mTransaction.setRelativeLayer(windowFingerprintIcon.getSurfaceControl(), this.colorfadeSurfaceControl, 1);
                                }
                                this.mTransaction.addTransactionCommittedListener(new WifiCalc$$ExternalSyntheticLambda0(), new SurfaceControl.TransactionCommittedListener() { // from class: com.android.server.wm.FingerprintIconWindow$$ExternalSyntheticLambda1
                                    @Override // android.view.SurfaceControl.TransactionCommittedListener
                                    public final void onTransactionCommitted() {
                                        FingerprintIconWindow.debug("reparent transaction apply already callback", new Object[0]);
                                    }
                                }).apply();
                                this.mIsIconOnOriginalWin = true;
                            } catch (Exception e2) {
                                VSlog.w(TAG, "reparent err :  ", e2);
                            }
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                    } finally {
                        WindowManagerService.resetPriorityAfterLockedSection();
                    }
                }
                debug("win REMOVE, reparent fingerprint icon fail !!", new Object[0]);
                WindowManagerService.resetPriorityAfterLockedSection();
                return;
            }
        }
        if (type == 2 || type == 3) {
            WindowManagerGlobalLock windowManagerGlobalLock3 = this.mWMS.mGlobalLock;
            WindowManagerService.boostPriorityForLockedSection();
            synchronized (windowManagerGlobalLock3) {
                try {
                    try {
                        debug("colorfade changed, mIsIconOnOriginalWin = " + this.mIsIconOnOriginalWin + ", type = " + type, new Object[0]);
                        if (this.mIsIconOnOriginalWin && this.colorfadeSurfaceControl != null) {
                            if (windowFingerprintIcon != null && windowFingerprintIcon.getSurfaceControl() != null && windowFingerprintIcon.getParentSurfaceControl() != null && this.mTransaction != null) {
                                debug("colorfade changed ud finger " + windowFingerprintIcon.getSurfaceControl() + " reparent to " + windowFingerprintIcon.getParentSurfaceControl(), new Object[0]);
                                this.mTransaction.reparent(windowFingerprintIcon.getSurfaceControl(), windowFingerprintIcon.getParentSurfaceControl());
                                this.mTransaction.setLayer(windowFingerprintIcon.getSurfaceControl(), 0);
                                if (type == 2 && windowFingerprintIcon != null && this.mTransaction != null && this.colorfadeSurfaceControl != null) {
                                    this.mTransaction.setRelativeLayer(windowFingerprintIcon.getSurfaceControl(), this.colorfadeSurfaceControl, 1);
                                }
                                if (type == 3) {
                                    this.mTransaction.remove(this.colorfadeSurfaceControl);
                                }
                                this.mTransaction.addTransactionCommittedListener(new WifiCalc$$ExternalSyntheticLambda0(), new SurfaceControl.TransactionCommittedListener() { // from class: com.android.server.wm.FingerprintIconWindow$$ExternalSyntheticLambda2
                                    @Override // android.view.SurfaceControl.TransactionCommittedListener
                                    public final void onTransactionCommitted() {
                                        FingerprintIconWindow.debug("reparent transaction apply already callback", new Object[0]);
                                    }
                                }).apply();
                            }
                            if (type == 3 && this.colorfadeSurfaceControl != null && this.mTransaction != null) {
                                debug("colorfade changed, remove colorfade surface control", new Object[0]);
                                this.mTransaction.remove(this.colorfadeSurfaceControl).apply();
                            }
                            WindowManagerService.resetPriorityAfterLockedSection();
                            return;
                        }
                        if (type == 3 && this.colorfadeSurfaceControl != null) {
                            this.mTransaction.remove(this.colorfadeSurfaceControl).apply();
                        }
                    } catch (Exception e3) {
                        if (type == 3 && this.colorfadeSurfaceControl != null) {
                            this.mTransaction.remove(this.colorfadeSurfaceControl).apply();
                        }
                        VSlog.w(TAG, "reparent err :  ", e3);
                    }
                } finally {
                    WindowManagerService.resetPriorityAfterLockedSection();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void debug(String format, Object... args) {
        VSlog.d(TAG, String.format(format, args));
    }

    private static void info(String format, Object... args) {
        VSlog.i(TAG, String.format(format, args));
    }

    private static void warning(String format, Object... args) {
        VSlog.w(TAG, String.format(format, args));
    }
}
