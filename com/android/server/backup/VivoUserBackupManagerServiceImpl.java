package com.android.server.backup;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.util.SparseIntArray;
import android.util.SparseLongArray;
import android.util.StringBuilderPrinter;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.util.concurrent.atomic.AtomicBoolean;
import vivo.app.backup.AbsVivoBackupManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoUserBackupManagerServiceImpl implements IVivoUserBackupManagerService {
    private static final int MAX_PENDING = 4;
    private static final String TAG = "VIVO_BACKUP_VivoUserBackupManagerServiceImpl";
    private UserBackupManagerService mUserBackupManagerService;
    private final SparseIntArray mPendingRestoringOpCounts = new SparseIntArray();
    private final SparseLongArray mSubmittedFileCounts = new SparseLongArray();
    private final SparseLongArray mFinishedFileCounts = new SparseLongArray();
    private final Object mPendingRestoringLock = new Object();
    private final Object mFullRestoreLock = new Object();
    private AtomicBoolean hasLocked = new AtomicBoolean(false);

    public VivoUserBackupManagerServiceImpl(UserBackupManagerService userBackupManagerService) {
        if (userBackupManagerService == null) {
            VSlog.i(TAG, "container is " + userBackupManagerService);
        }
        this.mUserBackupManagerService = userBackupManagerService;
    }

    public void writeBackupDualFlags(StringBuilderPrinter printer, boolean asDual, int fd) {
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && vivoBackupManager.isRunningFromVivoBackup(fd)) {
            printer.println(asDual ? "1" : "0");
        }
    }

    public boolean isRunningFromVivoBackup(int fd) {
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null) {
            return vivoBackupManager.isRunningFromVivoBackup(fd);
        }
        return false;
    }

    public boolean isDualPackageEnabled(String pkgName, int fd) {
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && vivoBackupManager.isRunningFromVivoBackup(fd)) {
            return vivoBackupManager.isDualPackageEnabled(pkgName);
        }
        return false;
    }

    public boolean enableDualPackage(String pkgName, int fd) {
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && vivoBackupManager.isRunningFromVivoBackup(fd)) {
            return vivoBackupManager.enableDualPackage(pkgName);
        }
        return false;
    }

    public int getDualUserId(int fd) {
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && vivoBackupManager.isRunningFromVivoBackup(fd)) {
            return vivoBackupManager.getDualUserId();
        }
        return -1;
    }

    public void postRestoreCompleteSize(long size, int fd) {
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && vivoBackupManager.isRunningFromVivoBackup(fd)) {
            vivoBackupManager.postRestoreCompleteSize(size, fd);
        }
    }

    public void onError(int error, int fd) {
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && vivoBackupManager.isRunningFromVivoBackup(fd)) {
            vivoBackupManager.onError(error, fd);
        }
    }

    public void putFdByToken(int token, int fd) {
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && vivoBackupManager.isRunningFromVivoBackup(fd)) {
            vivoBackupManager.putFdByToken(token, fd);
        }
    }

    public void removeToken(int token) {
        int fd;
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && (fd = vivoBackupManager.getFdByToken(token)) != -1 && vivoBackupManager.isRunningFromVivoBackup(fd)) {
            vivoBackupManager.removeToken(token);
        }
    }

    public boolean isRunningFromVivoBackupByToken(int token) {
        int fd;
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && (fd = vivoBackupManager.getFdByToken(token)) != -1) {
            return vivoBackupManager.isRunningFromVivoBackup(fd);
        }
        return false;
    }

    public boolean startConfirmationUiFromVivoByToken(Object service, int token, String action) {
        int fd;
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && (fd = vivoBackupManager.getFdByToken(token)) != -1 && vivoBackupManager.isRunningFromVivoBackup(fd)) {
            return vivoBackupManager.startConfirmationUi(token, action, fd);
        }
        return false;
    }

    public int getDualUserIdByPkg(int userId, String pkg) {
        int fd;
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && (fd = vivoBackupManager.getFdByPkg(pkg)) != -1 && vivoBackupManager.isRunningFromVivoBackup(fd) && vivoBackupManager.isDualUserByPkg(pkg)) {
            VSlog.d(TAG, "fd = " + fd + ", current userId of pkg " + pkg + " is: " + userId);
            return vivoBackupManager.getDualUserId();
        }
        return userId;
    }

    public ApplicationInfo getApplicationInfoByPkg(ApplicationInfo app, int userId, PackageManager mPM, int flags) {
        int myUserId = userId;
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null) {
            int fd = vivoBackupManager.getFdByPkg(app.packageName);
            if (fd != -1 && vivoBackupManager.isRunningFromVivoBackup(fd) && vivoBackupManager.isDualUserByPkg(app.packageName)) {
                myUserId = vivoBackupManager.getDualUserId();
            }
            try {
                VSlog.i(TAG, "getApplicationInfoByPkg pkgName = " + app.packageName + " myUserId = " + myUserId);
                ApplicationInfo ai = mPM.getApplicationInfoAsUser(app.packageName, flags, myUserId);
                if (ai != null) {
                    return ai;
                }
            } catch (PackageManager.NameNotFoundException e) {
                VSlog.e(TAG, "connected PackageManagerService failed!");
            }
        }
        return app;
    }

    public boolean isRunningFromVivoBackupByPkg(String pkg) {
        int fd;
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null && (fd = vivoBackupManager.getFdByPkg(pkg)) != -1) {
            VSlog.d(TAG, "isRunningFromVivoBackupByPkg fd = " + fd + ", pkg = " + pkg);
            return vivoBackupManager.isRunningFromVivoBackup(fd);
        }
        return false;
    }

    public void opRestoreFileComplete(int token, long result) {
        synchronized (this.mPendingRestoringLock) {
            int pendingCount = this.mPendingRestoringOpCounts.get(token, 0);
            this.mPendingRestoringOpCounts.put(token, pendingCount - 1);
            this.mPendingRestoringLock.notifyAll();
            long finishCount = this.mFinishedFileCounts.get(token);
            this.mFinishedFileCounts.put(token, 1 + finishCount);
            synchronized (this.mFullRestoreLock) {
                if (this.hasLocked.get() && this.mSubmittedFileCounts.get(token, -1L) == this.mFinishedFileCounts.get(token, -2L)) {
                    this.mFullRestoreLock.notifyAll();
                }
            }
        }
    }

    public void increaseSubmitCount(int token) {
        long count = this.mSubmittedFileCounts.get(token, 0L);
        this.mSubmittedFileCounts.put(token, 1 + count);
    }

    public void waitAllFileRestoreFinish(int token) {
        SparseLongArray sparseLongArray;
        synchronized (this.mFullRestoreLock) {
            if (this.mSubmittedFileCounts.get(token, -1L) != this.mFinishedFileCounts.get(token, -1L)) {
                try {
                    try {
                        this.hasLocked.set(true);
                        this.mFullRestoreLock.wait(10000L);
                        this.hasLocked.set(false);
                        this.mSubmittedFileCounts.delete(token);
                        sparseLongArray = this.mFinishedFileCounts;
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                        this.hasLocked.set(false);
                        this.mSubmittedFileCounts.delete(token);
                        sparseLongArray = this.mFinishedFileCounts;
                    }
                    sparseLongArray.delete(token);
                } catch (Throwable th) {
                    this.hasLocked.set(false);
                    this.mSubmittedFileCounts.delete(token);
                    this.mFinishedFileCounts.delete(token);
                    throw th;
                }
            }
        }
    }

    public boolean waitUntilRestoreFileComplete(int token) {
        synchronized (this.mPendingRestoringLock) {
            int pendingCount = this.mPendingRestoringOpCounts.get(token, 0) + 1;
            this.mPendingRestoringOpCounts.put(token, pendingCount);
            if (pendingCount > 4) {
                try {
                    this.mPendingRestoringLock.wait();
                } catch (InterruptedException e) {
                }
            }
        }
        return true;
    }

    public boolean isParallelBackupEnabled() {
        AbsVivoBackupManager vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager();
        if (vivoBackupManager != null) {
            return vivoBackupManager.isParallelBackupEnabled();
        }
        return false;
    }
}
