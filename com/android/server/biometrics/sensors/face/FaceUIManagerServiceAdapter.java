package com.android.server.biometrics.sensors.face;

import android.app.ActivityManager;
import android.content.Context;
import android.os.IBinder;
import android.os.NativeHandle;
import com.android.server.LocalServices;
import com.android.server.biometrics.policy.FaceUIServiceDelegate;
import com.android.server.biometrics.policy.FaceUIServiceWrapper;
import com.android.server.biometrics.sensors.LockoutResetDispatcher;
import com.android.server.biometrics.sensors.aon.FaceUIServiceInternal;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.camera.VivoApertureCameraActionImpl;
import com.vivo.face.common.state.FaceUIState;
import com.vivo.face.common.utils.FaceUIFactory;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.FileDescriptor;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class FaceUIManagerServiceAdapter implements FaceUIServiceDelegate.DelegateCallback {
    private static final int ALGORITHM_RESULT_FACEUNLOCK_DISABLE = -1001;
    private static final int ALGORITHM_RESULT_FACEUNLOCK_LOCKED = -1002;
    private static final int CMD_EXIT_AUTHENTICATE = 3259;
    private static final int FACE_ACQUIRED_COMPARE_FAILURE = -34;
    private static final int FACE_ACQUIRED_LIVENESS_FAILURE = -35;
    private static final int FACE_ACQUIRED_OCULAR_DETECT = -24;
    private static final String TAG = "FaceUIManagerServiceAdapter";
    private VivoApertureCameraActionImpl mCameraActionImpl;
    private Context mContext;
    private FaceUIState mFaceUIState = new FaceUIState();
    private FaceUIServiceDelegate mServiceDelegate;
    private FaceUIServiceWrapper mServiceWrapper;
    private boolean mShouldUpdateAuthFailedTimes;
    private VivoFaceLockoutCacheExtImpl mVivoFaceLockoutCacheExtImpl;
    private VivoFaceSmartSwitchAdapterImpl mVivoFaceSmartSwitchAdapterImpl;
    private NativeHandle mWindowId;

    public FaceUIManagerServiceAdapter(Context context) {
        this.mContext = context;
        this.mServiceDelegate = FaceUIServiceDelegate.getInstance(context);
        this.mVivoFaceLockoutCacheExtImpl = VivoFaceLockoutCacheExtImpl.getInstance(context);
        this.mVivoFaceSmartSwitchAdapterImpl = new VivoFaceSmartSwitchAdapterImpl(context);
        this.mCameraActionImpl = new VivoApertureCameraActionImpl(context);
        this.mServiceDelegate.registerCallback(this);
        LocalServices.addService(FaceInternal.class, new LocalService());
        LocalServices.addService(FaceUIServiceInternal.class, new FUILocalService());
    }

    private final class LocalService extends FaceInternal {
        private LocalService() {
        }

        @Override // com.android.server.biometrics.sensors.face.FaceInternal
        public void systemTime(long elapsedRealtime, int what) {
            FaceUIManagerServiceAdapter.this.onSystemTime(elapsedRealtime, what);
        }
    }

    private final class FUILocalService extends FaceUIServiceInternal {
        private FUILocalService() {
        }

        @Override // com.android.server.biometrics.sensors.aon.FaceUIServiceInternal
        public void onAonStarted() {
            FaceUIManagerServiceAdapter.this.onAonStarted();
        }

        @Override // com.android.server.biometrics.sensors.aon.FaceUIServiceInternal
        public void onAonFinished() {
            FaceUIManagerServiceAdapter.this.onAonFinished();
        }

        @Override // com.android.server.biometrics.sensors.aon.FaceUIServiceInternal
        public void onAonResult(int aonType, int result, int extra, String bundle) {
            FaceUIManagerServiceAdapter.this.onAonResult(aonType, result, extra, bundle);
        }

        @Override // com.android.server.biometrics.sensors.aon.FaceUIServiceInternal
        public void onAonError(int errorCode) {
            FaceUIManagerServiceAdapter.this.onAonError(errorCode);
        }

        @Override // com.android.server.biometrics.sensors.aon.FaceUIServiceInternal
        public void onAonMessage(String message, int what) {
            FaceUIManagerServiceAdapter.this.onAonMessage(message, what);
        }
    }

    public FileDescriptor getShareMemoryFd(int memorySize, String opPackageName) {
        if (463800 != memorySize) {
            VSlog.e(TAG, "FaceSharedMemory size don't macth, size : " + memorySize);
            return null;
        }
        if (!FaceUIFactory.checkSystemApplication(this.mContext, opPackageName)) {
            VSlog.e(TAG, "PackageName : " + opPackageName + " not a systemApp");
            return null;
        }
        return this.mServiceDelegate.getMemoryFileDescriptor();
    }

    public NativeHandle getNativeHandle() {
        if (this.mWindowId == null && this.mServiceDelegate.getMemoryFileDescriptor() != null) {
            try {
                this.mWindowId = new NativeHandle(this.mServiceDelegate.getMemoryFileDescriptor(), false);
            } catch (Exception e) {
                VSlog.e(TAG, "Failed to get windowid", e);
            }
        }
        return this.mWindowId;
    }

    private String isServiceWrapperValid() {
        String state = this.mServiceWrapper != null ? " (service connected)" : " (service disconnected)";
        return state;
    }

    public void startAuthenticate(IBinder token, String opPackageName) {
        VSlog.i(TAG, "startAuthenticate-" + opPackageName + isServiceWrapperValid());
        this.mFaceUIState.mAuthenticateInfo.record(token, opPackageName);
        this.mFaceUIState.mAuthenticateInfo.startCmdReceived = true;
        this.mFaceUIState.mAuthenticateInfo.startCmdDispatched = false;
        this.mFaceUIState.mAuthenticateInfo.inAuth = true;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mAuthenticateInfo.startCmdDispatched = true;
            this.mServiceWrapper.startAuthenticate(token, opPackageName);
        }
    }

    public void cancelAuthenticate(IBinder token, String opPackageName) {
        VSlog.i(TAG, "cancelAuthenticate(" + opPackageName + ")" + isServiceWrapperValid());
        this.mFaceUIState.mAuthenticateInfo.cancelCmdReceived = true;
        this.mFaceUIState.mAuthenticateInfo.cancelCmdDispatched = false;
        this.mFaceUIState.mAuthenticateInfo.inAuth = false;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mAuthenticateInfo.cancelCmdDispatched = true;
            this.mServiceWrapper.cancelAuthenticate(token, opPackageName);
        }
    }

    public void onAuthenticationSucceeded(int faceId, int userId) {
        VSlog.i(TAG, "authentication succeed" + isServiceWrapperValid());
        this.mFaceUIState.mAuthenticationResultInfo.record(faceId, userId);
        this.mFaceUIState.mAuthenticationResultInfo.isSucceed = true;
        this.mFaceUIState.mAuthenticationResultInfo.received = true;
        this.mFaceUIState.mAuthenticationResultInfo.dispatched = false;
        this.mFaceUIState.mAuthenticateInfo.inAuth = false;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mAuthenticationResultInfo.dispatched = true;
            this.mServiceWrapper.onAuthenticationSucceeded(faceId, userId);
        }
        if (this.mVivoFaceLockoutCacheExtImpl != null) {
            this.mVivoFaceLockoutCacheExtImpl.cleanAuthFailedTimesAndLockoutMode(userId, this.mFaceUIState.mAuthenticateInfo.opPackageName);
        }
    }

    public void onAuthenticationFailed() {
        VSlog.i(TAG, "authentication failed" + isServiceWrapperValid());
        this.mFaceUIState.mAuthenticationResultInfo.record(0, 0);
        this.mFaceUIState.mAuthenticationResultInfo.isSucceed = false;
        this.mFaceUIState.mAuthenticationResultInfo.received = true;
        this.mFaceUIState.mAuthenticationResultInfo.dispatched = false;
        this.mFaceUIState.mAuthenticateInfo.inAuth = false;
        int currentUserId = ActivityManager.getCurrentUser();
        if (this.mShouldUpdateAuthFailedTimes) {
            this.mVivoFaceLockoutCacheExtImpl.updateAuthenticationFailedTimes(currentUserId, this.mFaceUIState.mAuthenticateInfo.opPackageName);
            this.mShouldUpdateAuthFailedTimes = false;
        }
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mAuthenticationResultInfo.dispatched = true;
            int currentUserFailedTimes = this.mVivoFaceLockoutCacheExtImpl.getFaceLockoutAttemptTimes(currentUserId, this.mFaceUIState.mAuthenticateInfo.opPackageName);
            this.mServiceWrapper.onAuthenticationFailed(currentUserFailedTimes);
        }
    }

    public void onAcquired(int acquiredInfo, int vendorCode) {
        VSlog.i(TAG, "onAcquired(" + acquiredInfo + VivoWmsFoldUiUtil.COMMA_SEPARATOR + vendorCode + ")");
        this.mFaceUIState.mAcquireInfo.record(acquiredInfo, vendorCode);
        this.mFaceUIState.mAcquireInfo.received = true;
        this.mFaceUIState.mAcquireInfo.dispatched = false;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mAcquireInfo.dispatched = true;
            this.mServiceWrapper.onAcquired(acquiredInfo, vendorCode);
        }
    }

    public void onError(int error, int vendorCode) {
        VSlog.i(TAG, "onError(" + error + VivoWmsFoldUiUtil.COMMA_SEPARATOR + vendorCode + ")" + isServiceWrapperValid());
        this.mFaceUIState.mErrorInfo.record(error, vendorCode);
        this.mFaceUIState.mErrorInfo.received = true;
        this.mFaceUIState.mErrorInfo.dispatched = false;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mErrorInfo.dispatched = true;
            this.mServiceWrapper.onError(error, vendorCode);
        }
    }

    public void onFaceAlgorithmResult(int command, int result, int extras, String bundle) {
        VSlog.i(TAG, "onFaceAlgorithmResult(" + command + VivoWmsFoldUiUtil.COMMA_SEPARATOR + result + ")" + isServiceWrapperValid());
        this.mFaceUIState.mAlgorithmResultInfo.record(command, result, extras, bundle);
        this.mFaceUIState.mAlgorithmResultInfo.received = true;
        this.mFaceUIState.mAlgorithmResultInfo.dispatched = false;
        if (CMD_EXIT_AUTHENTICATE == command && (FACE_ACQUIRED_COMPARE_FAILURE == result || -35 == result || FACE_ACQUIRED_OCULAR_DETECT == result)) {
            this.mShouldUpdateAuthFailedTimes = true;
        }
        if (CMD_EXIT_AUTHENTICATE == command && (result == ALGORITHM_RESULT_FACEUNLOCK_DISABLE || result == ALGORITHM_RESULT_FACEUNLOCK_LOCKED)) {
            this.mShouldUpdateAuthFailedTimes = true;
        }
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mAlgorithmResultInfo.dispatched = true;
            this.mServiceWrapper.onFaceAlgorithmResult(command, result, extras, bundle);
        }
    }

    public int getLockoutModeForUser(int userId) {
        if (this.mVivoFaceLockoutCacheExtImpl != null) {
            return this.mVivoFaceLockoutCacheExtImpl.getLockoutModeForUser(userId);
        }
        return 0;
    }

    public int getFaceLockoutAttemptTimes(String opPackageName) {
        if (this.mVivoFaceLockoutCacheExtImpl != null) {
            return this.mVivoFaceLockoutCacheExtImpl.getFaceLockoutAttemptTimes(ActivityManager.getCurrentUser(), opPackageName);
        }
        return 0;
    }

    public long getLockoutAttemptDeadline() {
        if (this.mVivoFaceLockoutCacheExtImpl != null) {
            return this.mVivoFaceLockoutCacheExtImpl.getLockoutAttemptDeadline(ActivityManager.getCurrentUser());
        }
        return 0L;
    }

    public void resetLockout(int userId) {
        VSlog.i(TAG, "resetlocout ");
        if (this.mVivoFaceLockoutCacheExtImpl != null) {
            this.mVivoFaceLockoutCacheExtImpl.cleanAuthFailedTimesAndLockoutMode(userId, VivoPermissionUtils.OS_PKG);
        }
    }

    public void setLockoutResetDispatcher(int sensorId, LockoutResetDispatcher lockoutResetDispatcher) {
        if (this.mVivoFaceLockoutCacheExtImpl != null) {
            this.mVivoFaceLockoutCacheExtImpl.setLockoutResetDispatcher(sensorId, lockoutResetDispatcher);
        }
    }

    public void onRemoved() {
        VSlog.i(TAG, "onRemoved" + isServiceWrapperValid());
        this.mFaceUIState.mMsgWithoutArg.faceRemovedMsgReceived = true;
        this.mFaceUIState.mMsgWithoutArg.faceRemovedMsgDispatched = false;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mMsgWithoutArg.faceRemovedMsgDispatched = true;
            this.mServiceWrapper.onRemoved();
        }
    }

    public void onHidlServiceDied() {
        VSlog.e(TAG, "onHidlServiceDied" + isServiceWrapperValid());
        this.mFaceUIState.mMsgWithoutArg.hidlServiceDiedMsgReceived = true;
        this.mFaceUIState.mMsgWithoutArg.hidlServiceDiedMsgDispatched = false;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mMsgWithoutArg.hidlServiceDiedMsgDispatched = true;
            this.mServiceWrapper.onHidlServiceDied();
        }
    }

    public void sendCommand(int command, int extra, String bundle) {
        VSlog.i(TAG, "sendCommand " + command + isServiceWrapperValid());
        this.mFaceUIState.mCommandInfo.record(command, extra, bundle);
        this.mFaceUIState.mCommandInfo.received = true;
        this.mFaceUIState.mCommandInfo.dispatched = false;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mCommandInfo.dispatched = true;
            this.mServiceWrapper.sendCommand(command, extra, bundle);
        }
    }

    public void onEnrollmentStateChanged(boolean started) {
        VSlog.i(TAG, "onEnrollmentStateChanged " + started);
        this.mFaceUIState.mEnrollmentState.record(started);
        this.mFaceUIState.mEnrollmentState.received = true;
        this.mFaceUIState.mEnrollmentState.dispatched = false;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mEnrollmentState.dispatched = true;
            this.mServiceWrapper.onEnrollmentStateChanged(started);
        }
    }

    public void onSystemTime(long elapsedRealtime, int what) {
        VSlog.i(TAG, "onSystemTime " + what);
        this.mFaceUIState.mSystemTime.record(elapsedRealtime, what);
        this.mFaceUIState.mSystemTime.received = true;
        this.mFaceUIState.mSystemTime.dispatched = false;
        if (this.mServiceWrapper != null) {
            this.mFaceUIState.mSystemTime.dispatched = true;
            this.mServiceWrapper.onSystemTime(elapsedRealtime, what);
        }
    }

    public boolean isUnlockingAllowed(int authUserId, int clientUserId) {
        if (this.mVivoFaceSmartSwitchAdapterImpl != null) {
            return this.mVivoFaceSmartSwitchAdapterImpl.isUnlockingAllowed(authUserId, clientUserId, this.mFaceUIState.mAuthenticateInfo.opPackageName);
        }
        return false;
    }

    public int getAuthSucceedUserId() {
        if (this.mVivoFaceSmartSwitchAdapterImpl != null) {
            return this.mVivoFaceSmartSwitchAdapterImpl.getAuthSucceedUserId();
        }
        return 0;
    }

    public int getVendorAcquireCode() {
        if (this.mVivoFaceSmartSwitchAdapterImpl != null) {
            return this.mVivoFaceSmartSwitchAdapterImpl.getVendorAcquireCode();
        }
        return 0;
    }

    public void onAonFinished() {
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onAonFinished();
        }
    }

    public void onAonStarted() {
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onAonStarted();
        }
    }

    public void onAonResult(int aonType, int result, int extra, String bundle) {
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onAonResult(aonType, result, extra, bundle);
        }
    }

    public void onAonError(int error) {
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onAonError(error);
        }
    }

    public void onAonMessage(String message, int what) {
        if (this.mServiceWrapper != null) {
            this.mServiceWrapper.onAonMessage(message, what);
        }
    }

    @Override // com.android.server.biometrics.policy.FaceUIServiceDelegate.DelegateCallback
    public void onServiceDisconnected() {
        this.mServiceWrapper = null;
        this.mFaceUIState.mAuthenticateInfo.startCmdDispatched = false;
    }

    @Override // com.android.server.biometrics.policy.FaceUIServiceDelegate.DelegateCallback
    public void onServiceConnected(FaceUIServiceWrapper service, FileDescriptor fileDescriptor) {
        this.mServiceWrapper = service;
        if (this.mServiceWrapper == null) {
            VSlog.e(TAG, "Opps! Invalid faceui service");
            return;
        }
        if (this.mFaceUIState.mMsgWithoutArg.hidlServiceDiedMsgReceived && !this.mFaceUIState.mMsgWithoutArg.hidlServiceDiedMsgDispatched) {
            onHidlServiceDied();
        }
        if (this.mFaceUIState.mMsgWithoutArg.faceRemovedMsgReceived && !this.mFaceUIState.mMsgWithoutArg.faceRemovedMsgDispatched) {
            onRemoved();
        }
        if (this.mFaceUIState.mEnrollmentState.received && !this.mFaceUIState.mEnrollmentState.dispatched) {
            onEnrollmentStateChanged(this.mFaceUIState.mEnrollmentState.started);
        }
        if (this.mFaceUIState.mAuthenticateInfo.inAuth && this.mFaceUIState.mAuthenticateInfo.startCmdReceived && !this.mFaceUIState.mAuthenticateInfo.startCmdDispatched) {
            startAuthenticate(this.mFaceUIState.mAuthenticateInfo.token, this.mFaceUIState.mAuthenticateInfo.opPackageName);
        }
        if (this.mFaceUIState.mAuthenticationResultInfo.received && !this.mFaceUIState.mAuthenticationResultInfo.dispatched && this.mFaceUIState.mAuthenticationResultInfo.isSucceed) {
            onAuthenticationSucceeded(this.mFaceUIState.mAuthenticationResultInfo.faceId, this.mFaceUIState.mAuthenticationResultInfo.userId);
        }
        if (this.mFaceUIState.mAuthenticationResultInfo.received && !this.mFaceUIState.mAuthenticationResultInfo.dispatched && !this.mFaceUIState.mAuthenticationResultInfo.isSucceed) {
            onAuthenticationFailed();
        }
        if (this.mFaceUIState.mAcquireInfo.received && !this.mFaceUIState.mAcquireInfo.dispatched) {
            onAcquired(this.mFaceUIState.mAcquireInfo.acquiredInfo, this.mFaceUIState.mAcquireInfo.vendorCode);
        }
        if (this.mFaceUIState.mErrorInfo.received && !this.mFaceUIState.mErrorInfo.dispatched) {
            onError(this.mFaceUIState.mErrorInfo.error, this.mFaceUIState.mErrorInfo.vendorCode);
        }
        if (this.mFaceUIState.mAlgorithmResultInfo.received && !this.mFaceUIState.mAlgorithmResultInfo.dispatched) {
            onFaceAlgorithmResult(this.mFaceUIState.mAlgorithmResultInfo.command, this.mFaceUIState.mAlgorithmResultInfo.result, this.mFaceUIState.mAlgorithmResultInfo.extras, this.mFaceUIState.mAlgorithmResultInfo.bundle);
        }
        if (this.mFaceUIState.mCommandInfo.received && !this.mFaceUIState.mCommandInfo.dispatched) {
            sendCommand(this.mFaceUIState.mCommandInfo.command, this.mFaceUIState.mCommandInfo.extra, this.mFaceUIState.mCommandInfo.bundle);
        }
        if (this.mFaceUIState.mSystemTime.received && !this.mFaceUIState.mSystemTime.dispatched) {
            onSystemTime(this.mFaceUIState.mSystemTime.elapsedRealtime, this.mFaceUIState.mSystemTime.what);
        }
    }
}
