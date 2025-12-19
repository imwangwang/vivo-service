package com.android.server.backup;

import android.content.pm.ApplicationInfo;
import com.android.server.backup.restore.FullRestoreEngine;
import com.android.server.backup.restore.RestorePolicy;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import vivo.app.backup.AbsVivoBackupManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoTarBackupReaderImpl implements IVivoTarBackupReader {
    private static final String TAG = "VIVO_BACKUP_VivoTarBackupReaderImpl";
    private int mFd;
    private FullRestoreEngine mRestoreEngine;
    private boolean mRunFromVivo;
    private ApplicationInfo mTargetApp;

    public void setUp(Object fullRestoreEngine, ApplicationInfo targetApp) {
        this.mRestoreEngine = (FullRestoreEngine) fullRestoreEngine;
        this.mFd = this.mRestoreEngine.getFd();
        this.mRunFromVivo = this.mRestoreEngine.isRunFromVivo();
        this.mTargetApp = targetApp;
    }

    public boolean isRunFromVivo() {
        return this.mRunFromVivo;
    }

    public void setDualUserByPkg(String pkg, boolean isDualUser) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null) {
            VSlog.i(TAG, "setDualUserByPkg fd = " + this.mFd + ", pkg = " + pkg + ", isDualUser = " + isDualUser);
            vivoBackupManager.setDualUserByPkg(pkg, isDualUser);
        }
    }

    public boolean isDualUserByPkg(String pkg) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null) {
            return vivoBackupManager.isDualUserByPkg(pkg);
        }
        return false;
    }

    public int getDualUserIdByPkg(int userId, String pkg) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null && vivoBackupManager.isDualUserByPkg(pkg)) {
            return vivoBackupManager.getDualUserId();
        }
        return userId;
    }

    public boolean enableDualPackage(String pkg) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null && vivoBackupManager.isDualUserByPkg(pkg)) {
            VSlog.i(TAG, "enable dual user package for: " + pkg + " fd = " + this.mFd);
            return vivoBackupManager.enableDualPackage(pkg);
        }
        return false;
    }

    public void pulseAndPostProgress(String msg) {
        if (this.mRunFromVivo) {
            AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
            if (vivoBackupManager != null && this.mRestoreEngine != null) {
                this.mRestoreEngine.pulseAndPostProgress(msg, this.mRestoreEngine.getTotalBytes());
            }
        }
    }

    public void tearDownAgent() {
        if (this.mRunFromVivo) {
            AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
            if (vivoBackupManager != null && this.mRestoreEngine != null && this.mTargetApp != null) {
                this.mRestoreEngine.tearDownAgentExt(this.mTargetApp, true);
            }
        }
    }

    public Object getPolicyByPkg(String pkg, Object originPolicy) {
        if (this.mRunFromVivo) {
            AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
            if (vivoBackupManager == null) {
                return RestorePolicy.IGNORE;
            }
            if (vivoBackupManager.getSingleUserType(pkg) == 0) {
                if (isDualUserByPkg(pkg)) {
                    if (enableDualPackage(pkg)) {
                        VSlog.i(TAG, "getPolicyByPkg: " + pkg + " ,called user type is default, data user type is dual, accept");
                        tearDownAgent();
                        return RestorePolicy.ACCEPT;
                    }
                    VSlog.i(TAG, "getPolicyByPkg: " + pkg + " ,called user type is default, data user type is dual, enable failed, ignore");
                    return RestorePolicy.IGNORE;
                }
            } else if (vivoBackupManager.getSingleUserType(pkg) == 1) {
                if (isDualUserByPkg(pkg)) {
                    VSlog.i(TAG, "getPolicyByPkg: " + pkg + " ,called user type is main, data user type is dual, ignore");
                    return RestorePolicy.IGNORE;
                }
            } else if (vivoBackupManager.getSingleUserType(pkg) == 2) {
                if (isDualUserByPkg(pkg)) {
                    if (enableDualPackage(pkg)) {
                        tearDownAgent();
                        VSlog.i(TAG, "getPolicyByPkg: " + pkg + " ,called user type is dual, data user type is dual, accept");
                        return RestorePolicy.ACCEPT;
                    }
                    VSlog.i(TAG, "getPolicyByPkg: " + pkg + " ,called user type is dual, data user type is dual, enable failed, ignore");
                    return RestorePolicy.IGNORE;
                }
                VSlog.i(TAG, "getPolicyByPkg: " + pkg + " ,called user type is dual, data user type is main, ignore");
                return RestorePolicy.IGNORE;
            }
        }
        VSlog.i(TAG, "getPolicyByPkg: " + pkg + " ,origin policy: " + originPolicy);
        return originPolicy;
    }
}
