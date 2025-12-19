package com.vivo.face.common.state;

import android.os.IBinder;

/* loaded from: classes.dex */
public final class FaceUIState {
    public static final int FACE_ACQUIRED_NOT_DETECTED = 11;
    public static final String PKG_FACEUI = "com.vivo.faceui";
    public static final String PKG_SYSTEMUI = "com.android.systemui";
    public ErrorInfo mErrorInfo = new ErrorInfo();
    public SystemTime mSystemTime = new SystemTime();
    public CommandInfo mCommandInfo = new CommandInfo();
    public AcquireInfo mAcquireInfo = new AcquireInfo();
    public MsgWithoutArg mMsgWithoutArg = new MsgWithoutArg();
    public EnrollmentState mEnrollmentState = new EnrollmentState();
    public AuthenticateInfo mAuthenticateInfo = new AuthenticateInfo();
    public AlgorithmResultInfo mAlgorithmResultInfo = new AlgorithmResultInfo();
    public AuthenticationResultInfo mAuthenticationResultInfo = new AuthenticationResultInfo();

    public static class MsgWithoutArg {
        public boolean faceRemovedMsgDispatched;
        public boolean faceRemovedMsgReceived;
        public boolean hidlServiceDiedMsgDispatched;
        public boolean hidlServiceDiedMsgReceived;
    }

    public static class AuthenticateInfo {
        public boolean cancelCmdDispatched;
        public boolean cancelCmdReceived;
        public boolean inAuth;
        public String opPackageName;
        public boolean startCmdDispatched;
        public boolean startCmdReceived;
        public IBinder token;

        public void record(IBinder token, String opPackageName) {
            this.token = token;
            this.opPackageName = opPackageName;
        }

        public boolean isSystemUI() {
            return "com.android.systemui".equals(this.opPackageName);
        }

        public boolean isFaceUI() {
            return "com.vivo.faceui".equals(this.opPackageName);
        }
    }

    public static class AuthenticationResultInfo {
        public boolean dispatched;
        public int faceId;
        public boolean isSucceed;
        public boolean received;
        public int userId;

        public void record(int faceId, int userId) {
            this.faceId = faceId;
            this.userId = userId;
        }
    }

    public static class AcquireInfo {
        public int acquiredInfo;
        public boolean dispatched;
        public boolean received;
        public int vendorCode;

        public void record(int acquiredInfo, int vendorCode) {
            this.acquiredInfo = acquiredInfo;
            this.vendorCode = vendorCode;
        }

        public boolean isFaceNotDetected() {
            return this.acquiredInfo == 11;
        }
    }

    public static class ErrorInfo {
        public boolean dispatched;
        public int error;
        public boolean received;
        public int vendorCode;

        public void record(int error, int vendorCode) {
            this.error = error;
            this.vendorCode = vendorCode;
        }
    }

    public static class AlgorithmResultInfo {
        public String bundle;
        public int command;
        public boolean dispatched;
        public int extras;
        public boolean received;
        public int result;

        public void record(int command, int result, int extras, String bundle) {
            this.command = command;
            this.result = result;
            this.extras = extras;
            this.bundle = bundle;
        }
    }

    public static class CommandInfo {
        public String bundle;
        public int command;
        public boolean dispatched;
        public int extra;
        public boolean received;

        public void record(int command, int extra, String bundle) {
            this.command = command;
            this.extra = extra;
            this.bundle = bundle;
        }
    }

    public static class EnrollmentState {
        public boolean dispatched;
        public boolean received;
        public boolean started;

        public void record(boolean started) {
            this.started = started;
        }
    }

    public static class SystemTime {
        public boolean dispatched;
        public long elapsedRealtime;
        public boolean received;
        public int what;

        public void record(long elapsedRealtime, int what) {
            this.elapsedRealtime = elapsedRealtime;
            this.what = what;
        }
    }
}
