package com.vivo.services.autorecover;

import android.os.SystemClock;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public class InvalidColorSpaceWindowRecord extends InvalidWindowRecord {
    private ColorSpaceStatus mColorSpaceStatus;
    private int mRecoverWay;

    public InvalidColorSpaceWindowRecord(SystemAutoRecoverService systemAutoRecoverService, WindowState win, int checkingSource, boolean isOpaque) {
        super(systemAutoRecoverService, checkingSource, isOpaque, win, win.getDisplayIdForPublic());
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean checkingEnabled() {
        return this.mCheckingSource == 1 && this.mService.isInputCheckEnabled() && this.mWin != null && !this.mService.inTransparentWhiteList(this.mWin);
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean isExceptionOccurred() {
        boolean exceptionOccurred = false;
        ColorSpaceStatus colorSpaceStatus = checkWindowColorSpace();
        if (colorSpaceStatus != null) {
            switch (colorSpaceStatus.mColorSpaceResult) {
                case 0:
                    boolean isUserPanic = this.mService.reconfirmTouchPanic(SystemClock.elapsedRealtime());
                    if (isUserPanic) {
                        if (this.mReason == 7) {
                            if (colorSpaceStatus.equals(this.mColorSpaceStatus)) {
                                this.mReason = 8;
                            }
                        } else if (this.mReason == -1) {
                            this.mReason = 7;
                        }
                        exceptionOccurred = true;
                        break;
                    } else {
                        VLog.d(SystemAutoRecoverService.TAG, "No panic, maybe mistouch!");
                        break;
                    }
                case 1:
                    this.mReason = 6;
                    exceptionOccurred = true;
                    break;
                case 2:
                    if (isActivity()) {
                        this.mReason = 3;
                    } else {
                        this.mReason = 2;
                    }
                    exceptionOccurred = true;
                    break;
            }
            this.mColorSpaceStatus = colorSpaceStatus;
            if (this.mWin != null && this.mWin.canReceiveKeys(true)) {
                this.mRecoverWay |= 1;
            }
            this.mRecoverWay |= 2;
        }
        return exceptionOccurred;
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
            this.mExceptionInfo.setIncallState(getIncallStatus());
            dispatchTransparentWindowException();
        }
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
                this.mService.killProcess(this.mWin, getReason());
                recoverReason = "KILL_PROCESS";
            }
            String recoveredReason = InvalidWindowRecord.recoverWayToString(background ? 4 : 8, recoverReason);
            this.mExceptionInfo.setRecoveredTime(SystemClock.elapsedRealtime());
            this.mExceptionInfo.setRecoveredReason(recoveredReason);
        }
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public int recoverWay() {
        return this.mRecoverWay;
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
        if (sTryRecoverByKillProcess && this.mWin != null && !this.mService.isSystemApp(this.mWin.getOwningUidForPublic()) && !this.mService.isPackageForeground(this.mWin.getOwningPackage()) && this.mReason == 2) {
            this.mService.killProcess(this.mWin, getReason());
            String recoveredReason = InvalidWindowRecord.recoverWayToString(4, "KILL_PROCESS");
            this.mExceptionInfo.setRecoveredTime(SystemClock.elapsedRealtime());
            this.mExceptionInfo.setRecoveredReason(recoveredReason);
            return;
        }
        if (sTryRecoverBySimulateBackKey && this.mCheckingSource == 1) {
            if ((this.mReason == 3 || this.mReason == 2) && this.mWin != null && this.mWin.canReceiveKeys(true)) {
                VLog.d(SystemAutoRecoverService.TAG, "Transparent window issue occurred, try simulate back key to recover");
                this.mService.sendBackKey(this.mWin.getDisplayId());
                if (this.mExceptionInfo != null) {
                    this.mExceptionInfo.setSimulateBackTime(SystemClock.elapsedRealtime());
                }
            }
        }
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    protected void appendDropBoxContent(StringBuilder sb) {
        if (isActivity() && this.mWin.getActivityRecord() != null) {
            String activity = this.mWin.getOwningPackage() + "/" + this.mWin.getActivityRecord().getActivityComponent().getShortClassName();
            appendDumpsysActivity(activity, sb);
        } else {
            this.mWin.appendWindowViewHierarchy(sb);
        }
    }

    @Override // com.vivo.services.autorecover.InvalidWindowRecord
    public boolean needReconfirm() {
        return this.mReason == 7;
    }
}
