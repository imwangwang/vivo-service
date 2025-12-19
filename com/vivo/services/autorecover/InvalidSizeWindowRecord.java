package com.vivo.services.autorecover;

import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class InvalidSizeWindowRecord extends InvalidWindowRecord {
    public static final int INVALID_WINDOW_SIZE_THRESHOLD = SystemProperties.getInt("persist.vivo.sars.invalidwindowsize", 10);

    public InvalidSizeWindowRecord(SystemAutoRecoverService systemAutoRecoverService, WindowState win, int checkingSource) {
        super(systemAutoRecoverService, checkingSource, true, win, win.getDisplayIdForPublic());
        this.mIsOpaque = isOpaque();
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean checkingEnabled() {
        if (this.mCheckingSource == 1) {
            return this.mService.isInputCheckEnabled();
        }
        if (this.mCheckingSource == 3) {
            return this.mService.isFocusChangeCheckEnabled();
        }
        return false;
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean shouldRecoverImmediately() {
        return !debuggingOrTesting() && this.mService.isPunishEnabled() && this.mWin != null && this.mService.inConfigList(getReason(), this.mWin.getOwningPackage(), this.mWin.getAttrs().getTitle().toString());
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public void recover(boolean background) {
        String recoverReason;
        if (this.mWin != null) {
            if (isActivity() && this.mWin.getActivityRecord() != null) {
                this.mService.finishActivity(this.mWin.getActivityRecord().getActivityToken(), getReason());
                recoverReason = "FINISH_ACTIVITY";
            } else {
                this.mService.forceStopPackage(this.mWin.getOwningPackage(), UserHandle.getUserId(this.mWin.getOwningUidForPublic()), getReason());
                recoverReason = "FORCE_STOP";
            }
            String recoveredReason = InvalidWindowRecord.recoverWayToString(background ? 4 : 8, recoverReason);
            this.mExceptionInfo.setRecoveredTime(SystemClock.elapsedRealtime());
            this.mExceptionInfo.setRecoveredReason(recoveredReason);
        }
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean isExceptionOccurred() {
        if (this.mWin == null || !this.mWin.isVisibleForPublic()) {
            VLog.d(SystemAutoRecoverService.TAG, this.mWin + " is not visible");
            return false;
        }
        if (!isInvalidWindowSize()) {
            return false;
        }
        this.mReason = 1;
        return true;
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public void createException() {
        if (this.mWin != null) {
            if (this.mExceptionInfo == null) {
                this.mExceptionInfo = new ExceptionInfo();
            }
            appendCommonExceptionInfo(this.mExceptionInfo);
            this.mExceptionInfo.setWindowType(windowTypeToString());
            this.mExceptionInfo.setWindowRect(windowRectToString());
            dispatchTransparentWindowException();
        }
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public int recoverWay() {
        return 3;
    }

    private boolean isInvalidWindowSize() {
        int width = this.mWin.getFrameForPublic().right - this.mWin.getFrameForPublic().left;
        int height = this.mWin.getFrameForPublic().bottom - this.mWin.getFrameForPublic().top;
        if (width >= 0 && width <= INVALID_WINDOW_SIZE_THRESHOLD && height >= 0 && height <= INVALID_WINDOW_SIZE_THRESHOLD) {
            VLog.d(SystemAutoRecoverService.TAG, "Invalid window size : " + this.mWin + " width = " + width + " , height = " + height);
            return true;
        }
        return false;
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public String getExceptionSource() {
        return this.mWin.getAttrs().getTitle().toString();
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public String getExceptionPackage() {
        return this.mWin.getOwningPackage();
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public int getExceptionPid() {
        return this.mWin.getCurrentSessionPid();
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public int getExceptionUid() {
        return this.mWin.getOwningUidForPublic();
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public void tryToRecover() {
        if (sTryRecoverBySimulateBackKey && this.mCheckingSource == 1 && this.mWin != null && this.mWin.canReceiveKeys(true)) {
            VLog.d(SystemAutoRecoverService.TAG, "Transparent window issue occurred, try simulate back key to recover");
            this.mService.sendBackKey(this.mWin.getDisplayId());
            if (this.mExceptionInfo != null) {
                this.mExceptionInfo.setSimulateBackTime(SystemClock.elapsedRealtime());
            }
        }
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    protected void appendDropBoxContent(StringBuilder sb) {
        if (isActivity() && this.mWin.getActivityRecord() != null) {
            String activity = this.mWin.getOwningPackage() + "/" + this.mWin.getActivityRecord().getActivityComponent().getShortClassName();
            appendDumpsysActivity(activity, sb);
        }
    }
}
