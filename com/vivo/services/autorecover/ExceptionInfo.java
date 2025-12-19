package com.vivo.services.autorecover;

import android.os.SystemClock;
import com.vivo.services.nps.statistics.BlackAndHungExceptionInfo;

/* loaded from: classes.dex */
public class ExceptionInfo {
    private static final long RECOVER_INFER_TIME_THRESHOLD = 1000;
    private String mExceptionPackageName;
    private String mExceptionSource;
    private boolean mIsFrozen;
    private int mPanicFlag;
    private long mProcessStartTime;
    private String mReason;
    private String mRecoveredReason;
    private String mWindowRect;
    private String mWindowType;
    private int mPid = -1;
    private String mMonkeyState = "false";
    private long mRecoveredElapsedRealtime = -1;
    private String mIncallState = "false";
    private String mDebugState = "DISABLED";
    private int mExceptionTimes = 1;
    private long mSimulateBackTime = -1;
    private long mSwipeUpTime = -1;
    private long mUserPressBackTime = -1;
    private long mUserPressHomeTime = -1;
    private long mUserPressPowerTime = -1;
    private long mUserKillTime = -1;
    private String mAppVersion = "unknown";
    private final long mOccurredTime = System.currentTimeMillis();
    private final long mOccurredElapsedRealtime = SystemClock.elapsedRealtime();

    public void setExceptionSource(String exceptionSource) {
        this.mExceptionSource = exceptionSource;
    }

    public void setExceptionPackageName(String exceptionPackageName) {
        this.mExceptionPackageName = exceptionPackageName;
    }

    public String getExceptionSource() {
        return this.mExceptionSource;
    }

    public String getReason() {
        return this.mReason;
    }

    public void setReason(String reason) {
        this.mReason = reason;
    }

    public void setPid(int pid) {
        this.mPid = pid;
    }

    public int getPid() {
        return this.mPid;
    }

    public long getOccurredElapsedTime() {
        return this.mOccurredElapsedRealtime;
    }

    public void setWindowType(String windowType) {
        this.mWindowType = windowType;
    }

    public void setWindowRect(String windowRect) {
        this.mWindowRect = windowRect;
    }

    public void setMonkeyState(String monkeyState) {
        this.mMonkeyState = monkeyState;
    }

    public void setRecoveredTime(long recoveredTime) {
        this.mRecoveredElapsedRealtime = recoveredTime;
    }

    public boolean isRecovered() {
        return this.mRecoveredElapsedRealtime != -1;
    }

    public void setRecoveredReason(String recoveredReason) {
        this.mRecoveredReason = recoveredReason;
    }

    public void setIncallState(String incallState) {
        this.mIncallState = incallState;
    }

    public void setDebugState(String debugState) {
        this.mDebugState = debugState;
    }

    public String getDebugState() {
        return this.mDebugState;
    }

    public void setPanicFlag(int panicFlag) {
        this.mPanicFlag = panicFlag;
    }

    public void setExceptionTimes(int times) {
        this.mExceptionTimes = times;
    }

    public void markImportantInteractive(int type, boolean panic) {
        long now = SystemClock.elapsedRealtime();
        switch (type) {
            case 1:
                setSwipeUpTime(now);
                if (panic) {
                    this.mPanicFlag |= 16;
                    break;
                }
                break;
            case 2:
                setUserPressBackTime(now);
                if (panic) {
                    this.mPanicFlag |= 8;
                    break;
                }
                break;
            case 3:
                setUserPressHomeTime(now);
                if (panic) {
                    this.mPanicFlag |= 4;
                    break;
                }
                break;
            case 4:
                setUserPressPowerTime(now);
                if (panic) {
                    this.mPanicFlag |= 2;
                    break;
                }
                break;
            case 5:
                setUserKillTime(now);
                if (panic) {
                    this.mPanicFlag |= 32;
                    break;
                }
                break;
        }
    }

    public void setSimulateBackTime(long simulateBackTime) {
        if (this.mSimulateBackTime != -1) {
            return;
        }
        this.mSimulateBackTime = simulateBackTime;
    }

    public void setSwipeUpTime(long swipeUpTime) {
        if (this.mSwipeUpTime != -1) {
            return;
        }
        this.mSwipeUpTime = swipeUpTime;
    }

    public void setUserPressBackTime(long userPressBackTime) {
        if (this.mUserPressBackTime != -1) {
            return;
        }
        this.mUserPressBackTime = userPressBackTime;
    }

    public void setUserPressHomeTime(long userPressHomeTime) {
        if (this.mUserPressHomeTime != -1) {
            return;
        }
        this.mUserPressHomeTime = userPressHomeTime;
    }

    public void setUserPressPowerTime(long userPressPowerTime) {
        if (this.mUserPressPowerTime != -1) {
            return;
        }
        this.mUserPressPowerTime = userPressPowerTime;
    }

    public void setUserKillTime(long userKillTime) {
        if (this.mUserKillTime != -1) {
            return;
        }
        this.mUserKillTime = userKillTime;
    }

    public void setAppVersion(String appVersion) {
        this.mAppVersion = appVersion;
    }

    public void setProcessStartTime(long processStartTime) {
        this.mProcessStartTime = processStartTime;
    }

    public void setFrozenStatus(boolean isFrozen) {
        this.mIsFrozen = isFrozen;
    }

    public void reportException() {
        BlackAndHungExceptionInfo blackAndHungExceptionInfo = new BlackAndHungExceptionInfo();
        blackAndHungExceptionInfo.setExceptionType(reasonToType(this.mReason));
        blackAndHungExceptionInfo.setOccurredTime(this.mOccurredTime);
        blackAndHungExceptionInfo.setTimes(this.mExceptionTimes);
        blackAndHungExceptionInfo.setReason(this.mReason);
        blackAndHungExceptionInfo.setExceptionSource(this.mExceptionSource);
        blackAndHungExceptionInfo.setWindowType(this.mWindowType);
        blackAndHungExceptionInfo.setWindowRect(this.mWindowRect);
        blackAndHungExceptionInfo.setMonkeyState(this.mMonkeyState);
        if (this.mRecoveredElapsedRealtime != -1) {
            long recoverDuration = (this.mRecoveredElapsedRealtime - this.mOccurredElapsedRealtime) / 1000;
            blackAndHungExceptionInfo.setRecoverDuration(recoverDuration);
            generateRecoveredReason();
            blackAndHungExceptionInfo.setRecoveredReason(this.mRecoveredReason);
        }
        blackAndHungExceptionInfo.setExceptionPackageName(this.mExceptionPackageName);
        blackAndHungExceptionInfo.setIncallState(this.mIncallState);
        blackAndHungExceptionInfo.setDebugState(this.mDebugState);
        blackAndHungExceptionInfo.setPanicState(PanicChecker.userPanicFlagToString(this.mPanicFlag));
        blackAndHungExceptionInfo.setAppVersion(this.mAppVersion);
        blackAndHungExceptionInfo.setProcessStartTime(this.mProcessStartTime != 0 ? (this.mOccurredElapsedRealtime - this.mProcessStartTime) / 1000 : 0L);
        blackAndHungExceptionInfo.setFrozenStatus(this.mIsFrozen);
        blackAndHungExceptionInfo.report();
    }

    private void generateRecoveredReason() {
        if (this.mSimulateBackTime != -1) {
            if (this.mRecoveredElapsedRealtime - this.mSimulateBackTime < 1000) {
                this.mRecoveredReason = InvalidWindowRecord.recoverWayToString(32, this.mRecoveredReason);
            } else {
                this.mRecoveredReason = "SIMULATE_BACK_NOT_WORK_" + this.mRecoveredReason;
            }
        }
        if (canBeInferredRecovered(this.mUserKillTime)) {
            this.mRecoveredReason = "UI_KILL_" + this.mRecoveredReason;
            return;
        }
        if (canBeInferredRecovered(this.mUserPressHomeTime)) {
            this.mRecoveredReason = "UI_HOME_" + this.mRecoveredReason;
            return;
        }
        if (canBeInferredRecovered(this.mSwipeUpTime)) {
            this.mRecoveredReason = "UI_SWIPE_UP_" + this.mRecoveredReason;
        } else if (canBeInferredRecovered(this.mUserPressBackTime)) {
            this.mRecoveredReason = "UI_BACK_" + this.mRecoveredReason;
        } else if (canBeInferredRecovered(this.mUserPressPowerTime)) {
            this.mRecoveredReason = "UI_POWER_" + this.mRecoveredReason;
        }
    }

    private boolean canBeInferredRecovered(long userInteractiveTime) {
        if (!isRecovered() || userInteractiveTime == -1) {
            return false;
        }
        long interval = this.mRecoveredElapsedRealtime - userInteractiveTime;
        return interval > 0 && interval < 1000;
    }

    public static String diedReasonCodeToString(int reason) {
        switch (reason) {
            case 1:
                return "EXIT_SELF";
            case 2:
                return "SIGNALED";
            case 3:
                return "LOW_MEMORY";
            case 4:
                return "APP CRASH(EXCEPTION)";
            case 5:
                return "APP CRASH(NATIVE)";
            case 6:
                return "ANR";
            case 7:
                return "INITIALIZATION FAILURE";
            case 8:
                return "PERMISSION CHANGE";
            case 9:
                return "EXCESSIVE RESOURCE USAGE";
            case 10:
                return "USER REQUESTED";
            case 11:
                return "USER STOPPED";
            case 12:
                return "DEPENDENCY DIED";
            case 13:
                return "OTHER KILLS BY SYSTEM";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Removed duplicated region for block: B:26:0x004e  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    private static int reasonToType(java.lang.String r2) {
        /*
            int r0 = r2.hashCode()
            switch(r0) {
                case -1753230693: goto L44;
                case -1743281937: goto L3a;
                case -1719195908: goto L30;
                case -662738626: goto L26;
                case 63319395: goto L1c;
                case 1768177170: goto L12;
                case 1972904686: goto L8;
                default: goto L7;
            }
        L7:
            goto L4e
        L8:
            java.lang.String r0 = "TRANSPARENT_WINDOW_CHECK_FROM_INPUT"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 5
            goto L4f
        L12:
            java.lang.String r0 = "BLACK_WINDOW_CHECK_FROM_NO_FOCUS_TIME_OUT"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 1
            goto L4f
        L1c:
            java.lang.String r0 = "INVALID_WINDOW_SIZE_CHECK_FROM_INPUT"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 3
            goto L4f
        L26:
            java.lang.String r0 = "INVALID_WINDOW_SIZE_CHECK_FROM_FOCUS_CHANGE"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 2
            goto L4f
        L30:
            java.lang.String r0 = "WINDOW_FROZEN_CHECK_FROM_INPUT"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 6
            goto L4f
        L3a:
            java.lang.String r0 = "TRANSPARENT_ACTIVITY_CHECK_FROM_INPUT"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 4
            goto L4f
        L44:
            java.lang.String r0 = "BLACK_WINDOW_CHECK_FROM_INPUT"
            boolean r0 = r2.equals(r0)
            if (r0 == 0) goto L7
            r0 = 0
            goto L4f
        L4e:
            r0 = -1
        L4f:
            r1 = 103(0x67, float:1.44E-43)
            switch(r0) {
                case 0: goto L65;
                case 1: goto L62;
                case 2: goto L61;
                case 3: goto L5e;
                case 4: goto L5b;
                case 5: goto L58;
                case 6: goto L55;
                default: goto L54;
            }
        L54:
            return r1
        L55:
            r0 = 107(0x6b, float:1.5E-43)
            return r0
        L58:
            r0 = 106(0x6a, float:1.49E-43)
            return r0
        L5b:
            r0 = 105(0x69, float:1.47E-43)
            return r0
        L5e:
            r0 = 104(0x68, float:1.46E-43)
            return r0
        L61:
            return r1
        L62:
            r0 = 102(0x66, float:1.43E-43)
            return r0
        L65:
            r0 = 101(0x65, float:1.42E-43)
            return r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.autorecover.ExceptionInfo.reasonToType(java.lang.String):int");
    }

    public String toString() {
        return "ExceptionInfo{mPid=" + this.mPid + ", mExceptionSource='" + this.mExceptionSource + "', mExceptionPackageName='" + this.mExceptionPackageName + "', mWindowType='" + this.mWindowType + "', mWindowRect='" + this.mWindowRect + "', mMonkeyState='" + this.mMonkeyState + "', mReason='" + this.mReason + "', mOccurredTime=" + this.mOccurredTime + ", mRecoveredReason='" + this.mRecoveredReason + "', mIncallState='" + this.mIncallState + "', mDebugState='" + this.mDebugState + "', mPanicFlag=" + PanicChecker.userPanicFlagToString(this.mPanicFlag) + ", mAppVersion='" + this.mAppVersion + "', mProcessStartTime=" + this.mProcessStartTime + ", mIsFrozen=" + this.mIsFrozen + '}';
    }
}
