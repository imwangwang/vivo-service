package com.android.server.backup;

import android.app.IBackupAgent;
import android.content.pm.ApplicationInfo;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.backup.restore.AdbRestoreFinishedLatch;
import com.vivo.services.backup.util.VivoBackupCommonUtil;
import java.io.IOException;
import java.io.InputStream;
import vivo.app.backup.AbsVivoBackupManager;
import vivo.app.backup.BRTimeoutMonitor;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFullRestoreEngineImpl implements IVivoFullRestoreEngine {
    private static final String TAG = "VIVO_BACKUP_VivoFullRestoreEngineImpl";
    private IBinder.DeathRecipient mAgentDeathRecipient;
    private AdbRestoreFinishedLatch mLatch;
    private boolean mRunFromVivo = false;
    private boolean mAsDualUser = false;
    private int mFd = -1;
    private BRTimeoutMonitor mRestoreTimeoutMonitor = null;
    private long mLastPostTime = 0;
    private boolean isRestoreOk = true;
    private int mRestoreToken = -1;
    private boolean mIsTearDownAgent = false;

    public void setUp(int fd, boolean isRunFromVivo, int token) {
        this.mFd = fd;
        this.mRunFromVivo = isRunFromVivo;
        this.mRestoreToken = token;
    }

    public int getFd() {
        return this.mFd;
    }

    public boolean getRestoreResult() {
        return this.isRestoreOk;
    }

    public void setRestoreResult(boolean result) {
        this.isRestoreOk = result;
    }

    public void setMonitor(BRTimeoutMonitor monitor) {
        this.mRestoreTimeoutMonitor = monitor;
    }

    public int getRestoreToken() {
        return this.mRestoreToken;
    }

    public boolean isRunFromVivo() {
        return this.mRunFromVivo;
    }

    public void setDeathRecipient(IBinder.DeathRecipient agentDeathRecipient) {
        this.mAgentDeathRecipient = agentDeathRecipient;
    }

    public void setTearDown(boolean isTearDown) {
        this.mIsTearDownAgent = isTearDown;
    }

    public boolean isTearDown() {
        return this.mIsTearDownAgent;
    }

    public void cancelRestoreTimeoutMonitor() {
        this.mRestoreTimeoutMonitor.cancel();
    }

    public void pulseAndPostProgress(String msg, long bytes) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null) {
            this.mRestoreTimeoutMonitor.pulse(msg);
            if (System.currentTimeMillis() - this.mLastPostTime > 1000) {
                vivoBackupManager.postRestoreCompleteSize(bytes, this.mFd);
                this.mLastPostTime = System.currentTimeMillis();
            }
        }
    }

    public void startRestoreTimeoutMonitor() throws InterruptedException {
        try {
            Thread.sleep(1000L);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        VSlog.d(TAG, "installation complete , restart monitor");
        this.mRestoreTimeoutMonitor.start(VivoBackupCommonUtil.TIMEOUT_MONITOR_INTERVAL);
    }

    public int getDualUserIdByPkg(int userId, String pkg) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null && vivoBackupManager.isDualUserByPkg(pkg)) {
            VSlog.d(TAG, "fd = " + this.mFd + ", current userId of pkg " + pkg + " is: " + userId);
            return vivoBackupManager.getDualUserId();
        }
        return userId;
    }

    public void closeInputStream(InputStream inputStream) throws IOException {
        if (inputStream != null) {
            try {
                inputStream.close();
                VSlog.i(TAG, "close inputStream");
            } catch (IOException e) {
                VSlog.e(TAG, "close inputStream error");
            }
        }
    }

    public void putFdByToken(int token) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null) {
            vivoBackupManager.putFdByToken(token, this.mFd);
        }
    }

    public void removeToken(int token) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null) {
            vivoBackupManager.removeToken(token);
        }
    }

    public void handleRestoreResult(long totalBytes) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null) {
            if (this.isRestoreOk) {
                vivoBackupManager.postRestoreCompleteSize(totalBytes, this.mFd);
                this.mLastPostTime = System.currentTimeMillis();
                VSlog.d(TAG, "Done consuming input tarfile, total bytes = " + totalBytes);
            } else {
                removeToken(this.mRestoreToken);
                vivoBackupManager.onError(5, this.mFd);
            }
        }
    }

    public IBackupAgent retryBindIfNull(IBackupAgent agent, ApplicationInfo app, Object userBackupManagerService, int operationType) throws InterruptedException, RemoteException {
        int retryTimes = 0;
        UserBackupManagerService ubms = (UserBackupManagerService) userBackupManagerService;
        while (agent == null && ubms != null && retryTimes < 3) {
            retryTimes++;
            VSlog.i(TAG, "======== get agent null, try again time [" + retryTimes + "] in " + VivoBackupCommonUtil.RETRY_BIND_INTERVAL + " ========");
            try {
                Thread.sleep(VivoBackupCommonUtil.RETRY_BIND_INTERVAL);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            agent = ubms.bindToAgentSynchronous(app, 3, operationType);
        }
        if (agent != null && this.mAgentDeathRecipient != null) {
            try {
                agent.asBinder().linkToDeath(this.mAgentDeathRecipient, 0);
                VSlog.i(TAG, "agent linkToDeath, pkg:[" + app.packageName + "], uid:[" + app.uid + "]");
            } catch (RemoteException e2) {
                VSlog.e(TAG, "Agent crashed, unable to linkToDeath");
            }
        }
        return agent;
    }

    public void setAdbRestoreFinishedLatch(Object latch) {
        this.mLatch = (AdbRestoreFinishedLatch) latch;
    }

    public Object getAdbRestoreFinishedLatch() {
        return this.mLatch;
    }

    public boolean isRestoreSkipWaitSp() {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null) {
            return vivoBackupManager.isRestoreSkipWaitSp();
        }
        return false;
    }

    public boolean isPackageDataCleared(String pkgName) {
        AbsVivoBackupManager vivoBackupManager;
        if (this.mRunFromVivo && (vivoBackupManager = VivoBackupCommonUtil.getVivoBackupManager()) != null) {
            return vivoBackupManager.isPackageDataCleared(pkgName);
        }
        return false;
    }
}
