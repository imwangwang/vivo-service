package com.android.server.biometrics.sensors.face;

import android.app.ActivityManager;
import android.app.SynchronousUserSwitchObserver;
import android.app.UserSwitchObserver;
import android.content.Context;
import android.hardware.common.NativeHandle;
import android.hardware.face.Face;
import android.os.CancellationSignal;
import android.os.Environment;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Pair;
import com.android.server.biometrics.sensors.LockoutResetDispatcher;
import com.android.server.biometrics.sensors.face.aidl.AidlNativeHandleUtils;
import com.vivo.aon.core.AonManager;
import com.vivo.face.common.memory.FaceSharedMemory;
import com.vivo.face.internal.data.CommandConstants;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoFaceServiceImpl implements IVivoFaceService {
    private static final int ALGORITHM_RESULT_COMMAND = 3259;
    private static final int ALGORITHM_RESULT_FACEUNLOCK_DISABLE = -1001;
    private static final int ALGORITHM_RESULT_FACEUNLOCK_LOCKED = -1002;
    private static final String AON_PRIVACY_BROWSER = "anti_peep_hide_browser_records";
    private static final String AON_PRIVACY_HEADSUP = "anti_peep_hide_heads_up_detail";
    private static final String AON_PRIVACY_INCALL = "anti_peep_hide_heads_call_detail";
    private static final int COMPARE_FAIL = -35;
    private static final boolean DEBUG = true;
    private static final String FACE_DATA_DIR = "facedata";
    private static final int FACE_SUCCESS = 0;
    private static final boolean IS_FACE_LEVEL_STRONG = SystemProperties.get("persist.sys.vivo.face.unlock.strong", "1").equals("1");
    private static final int LIVENESS_FAILURE = -34;
    private static final String PKG_ALIPAY = "com.eg.android.AlipayGphone";
    private static final String PKG_WECAHT = "com.tencent.mm";
    private static final String TAG = "VivoFaceServiceImpl";
    private AonServiceController mAonServiceController;
    private NativeHandle mCameraPreviewHandle;
    private Context mContext;
    private int mCurrentUserId;
    private FaceService mService;
    private FaceUIManagerServiceAdapter mServiceAdapter;
    private boolean mIsNativeHandle = false;
    private boolean mIsAonFaceEnroll = false;
    private final UserSwitchObserver mUserSwitchObserver = new SynchronousUserSwitchObserver() { // from class: com.android.server.biometrics.sensors.face.VivoFaceServiceImpl.2
        public void onUserSwitching(int newUserId) {
            VSlog.i(VivoFaceServiceImpl.TAG, " user switching user id = " + newUserId);
            VivoFaceServiceImpl.this.mCurrentUserId = newUserId;
            VivoFaceServiceImpl.this.setActiveUser(newUserId);
        }
    };

    public VivoFaceServiceImpl(Context context, FaceService service) {
        this.mContext = context;
        this.mService = service;
        this.mServiceAdapter = new FaceUIManagerServiceAdapter(context);
        try {
            ActivityManager.getService().registerUserSwitchObserver(this.mUserSwitchObserver, TAG);
        } catch (RemoteException e) {
            VSlog.e(TAG, "Unable to register user switch observer");
        }
        this.mAonServiceController = new AonServiceController(context);
    }

    private Pair<Integer, ServiceProvider> getFaceServiceSingleProvider() {
        return this.mService.getSingleProvider();
    }

    public FileDescriptor getShareMemoryFd(int memorySize, String opPackageName) {
        if (this.mServiceAdapter != null) {
            return this.mServiceAdapter.getShareMemoryFd(memorySize, opPackageName);
        }
        return null;
    }

    public void processAuthenticationOnStart(IBinder token, String opPackageName) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.startAuthenticate(token, opPackageName);
        }
        if (TextUtils.equals("com.tencent.mm", opPackageName) || TextUtils.equals(PKG_ALIPAY, opPackageName)) {
            sendCommandInternal(1009, 0, "payment");
        }
        this.mIsAonFaceEnroll = false;
        this.mAonServiceController.onAuthenticateStart();
    }

    public void processAuthenticationOnStop(IBinder token, String opPackageName) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.cancelAuthenticate(token, opPackageName);
        }
        this.mAonServiceController.onAuthenticateStop();
    }

    public void processAuthenticationOnError(IBinder token, String opPackageName) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.cancelAuthenticate(token, opPackageName);
        }
        this.mAonServiceController.onAuthenticateStop();
    }

    public void onAcquired(int acquiredInfo, int vendorCode) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onAcquired(acquiredInfo, vendorCode);
        }
    }

    public void onAuthenticationSucceeded(int faceId, int userId) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onAuthenticationSucceeded(faceId, userId);
        }
        this.mAonServiceController.onAuthenticateStop();
    }

    public void onAuthenticationFailed() {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onAuthenticationFailed();
        }
        this.mAonServiceController.onAuthenticateStop();
    }

    public void onError(int error, int vendorCode) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onError(error, vendorCode);
        }
    }

    public void sendCommand(int command, int extra, String bundle) {
        sendCommandInternal(command, extra, bundle);
    }

    public void onFaceAlgorithmResult(int command, int result, int extras, String bundle) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onFaceAlgorithmResult(command, result, extras, bundle);
        }
    }

    public void onHidlServiceDied() {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onHidlServiceDied();
        }
        this.mIsNativeHandle = false;
    }

    public void onRemoved() {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onRemoved();
        }
    }

    public void onEnrollmentStart() {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onEnrollmentStateChanged(true);
        }
        if (this.mAonServiceController.isAonSupport()) {
            VSlog.d(TAG, "startAonEnroll");
            this.mIsAonFaceEnroll = true;
            this.mAonServiceController.startAonEnroll(new AonManager.EnrollmentCallback() { // from class: com.android.server.biometrics.sensors.face.VivoFaceServiceImpl.1
                public void onEnroll(int result, int otherMessage) {
                    VSlog.d(VivoFaceServiceImpl.TAG, "onAonEnrollmentResult: " + result + ", otherMSG: " + otherMessage);
                }

                public void onError(int error) {
                    VSlog.e(VivoFaceServiceImpl.TAG, "Aon enrollment failed, error: " + error);
                    VivoFaceServiceImpl.this.mIsAonFaceEnroll = false;
                }
            }, this.mCurrentUserId, new CancellationSignal());
        }
    }

    public void onEnrollmentStop() {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onEnrollmentStateChanged(false);
        }
        this.mIsAonFaceEnroll = false;
        this.mAonServiceController.cancelAonEnroll();
    }

    public void onEnrollmentSuccess(int faceId) {
        this.mIsAonFaceEnroll = false;
        this.mAonServiceController.saveFeature(faceId);
    }

    public void onRemoveAonFace(int[] removedFaceIds) {
        this.mAonServiceController.remove(this.mCurrentUserId, removedFaceIds);
        Pair<Integer, ServiceProvider> provider = this.mService.getSingleProvider();
        if (provider != null) {
            List<Face> enrollList = ((ServiceProvider) provider.second).getEnrolledFaces(((Integer) provider.first).intValue(), this.mCurrentUserId);
            if (removedFaceIds.length > 0 && enrollList.size() > 0 && removedFaceIds[0] == enrollList.get(0).getBiometricId()) {
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), AON_PRIVACY_BROWSER, 0, this.mCurrentUserId);
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), AON_PRIVACY_HEADSUP, 0, this.mCurrentUserId);
                Settings.Secure.putIntForUser(this.mContext.getContentResolver(), AON_PRIVACY_INCALL, 0, this.mCurrentUserId);
            }
        }
    }

    public void onSystemTime(long elapsedRealtime, int what) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.onSystemTime(elapsedRealtime, what);
        }
    }

    public boolean getResultType(int result) {
        if (result == -35 || result == LIVENESS_FAILURE || result == 0) {
            return true;
        }
        return false;
    }

    public boolean isFaceLevelStrong() {
        return IS_FACE_LEVEL_STRONG;
    }

    public NativeHandle getFaceNativeHandle() {
        try {
            if (this.mCameraPreviewHandle == null) {
                this.mCameraPreviewHandle = AidlNativeHandleUtils.dup(this.mServiceAdapter.getNativeHandle());
            }
        } catch (IOException e) {
            this.mCameraPreviewHandle = null;
            VSlog.e(TAG, "Failed to dup CameraPreviewHandle", e);
        }
        return this.mCameraPreviewHandle;
    }

    public void setActiveUser(int userId) {
        File storePath = new File(Environment.getDataVendorDeDirectory(userId), FACE_DATA_DIR);
        if (!storePath.exists()) {
            VSlog.e(TAG, "facedata has not created the directory?");
        } else {
            sendNativeCommand(CommandConstants.CMD_HIDL_SET_ACTIVE_USER, userId, 0, storePath.getAbsolutePath());
        }
    }

    private void sendCommandInternal(int command, int extra, String bundle) {
        VSlog.i(TAG, "sendCommand cmd: " + command + " extra: " + extra);
        if (isNativeCommand(command)) {
            sendNativeCommand(command, extra, 0, bundle);
        } else {
            sendCommonCommand(command, extra, bundle);
        }
    }

    private boolean isNativeCommand(int command) {
        switch (command) {
            case 1007:
            case 1008:
            case 1010:
            case CommandConstants.CMD_CTRL_SECURECAMERA_ANIMATION /* 1026 */:
                return false;
            default:
                return true;
        }
    }

    private void sendCommonCommand(int command, int extra, String bundle) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.sendCommand(command, extra, bundle);
        }
    }

    private void sendNativeCommand(int command, int extra, int param, String bundle) {
        Pair<Integer, ServiceProvider> provider = getFaceServiceSingleProvider();
        if (provider != null && ((ServiceProvider) provider.second).isHardwareDetected(((Integer) provider.first).intValue())) {
            if (command == 1002) {
                if (!this.mIsNativeHandle) {
                    this.mIsNativeHandle = true;
                    android.os.NativeHandle windowId = this.mServiceAdapter.getNativeHandle();
                    if (windowId != null) {
                        ((ServiceProvider) provider.second).scheduleSendHandle(((Integer) provider.first).intValue(), windowId);
                    }
                    FileDescriptor fd = this.mServiceAdapter.getShareMemoryFd(FaceSharedMemory.SHARED_MEMORY_SIZE, VivoPermissionUtils.OS_PKG);
                    this.mAonServiceController.sendHandle(fd);
                }
                ((ServiceProvider) provider.second).scheduleSendCommand(((Integer) provider.first).intValue(), command, extra, param, "face");
                if (!this.mIsAonFaceEnroll) {
                    this.mAonServiceController.sendCommand(101, extra, param, "aon");
                    return;
                }
                return;
            }
            if (bundle == null) {
                ((ServiceProvider) provider.second).scheduleSendCommand(((Integer) provider.first).intValue(), command, extra, param, "face");
            } else {
                ((ServiceProvider) provider.second).scheduleSendCommand(((Integer) provider.first).intValue(), command, extra, param, bundle);
            }
        }
    }

    public int getLockoutModeForUser(int userId) {
        if (this.mServiceAdapter != null) {
            return this.mServiceAdapter.getLockoutModeForUser(userId);
        }
        return 0;
    }

    public int getFaceLockoutAttemptTimes(String opPackageName) {
        if (this.mServiceAdapter != null) {
            return this.mServiceAdapter.getFaceLockoutAttemptTimes(opPackageName);
        }
        return 0;
    }

    public long getLockoutAttemptDeadline() {
        if (this.mServiceAdapter != null) {
            return this.mServiceAdapter.getLockoutAttemptDeadline();
        }
        return 0L;
    }

    public void resetLockout(int userId) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.resetLockout(userId);
        }
    }

    public void setLockoutResetDispatcher(int sensorId, LockoutResetDispatcher lockoutResetDispatcher) {
        if (this.mServiceAdapter != null) {
            this.mServiceAdapter.setLockoutResetDispatcher(sensorId, lockoutResetDispatcher);
        }
    }

    public boolean isUnlockingAllowed(int authUserId, int clientUserId) {
        if (this.mServiceAdapter == null) {
            return false;
        }
        boolean faceAllowed = this.mServiceAdapter.isUnlockingAllowed(authUserId, clientUserId);
        if (!faceAllowed) {
            int failedReason = this.mServiceAdapter.getVendorAcquireCode();
            int result = 0;
            switch (failedReason % 1000) {
                case 100:
                    result = ALGORITHM_RESULT_FACEUNLOCK_DISABLE;
                    break;
                case 101:
                    result = ALGORITHM_RESULT_FACEUNLOCK_LOCKED;
                    break;
            }
            onFaceAlgorithmResult(ALGORITHM_RESULT_COMMAND, result, 0, null);
            return false;
        }
        return true;
    }

    public int getAuthSucceedUserId() {
        if (this.mServiceAdapter != null) {
            return this.mServiceAdapter.getAuthSucceedUserId();
        }
        return 0;
    }

    public int getVendorAcquireCode() {
        if (this.mServiceAdapter != null) {
            return this.mServiceAdapter.getVendorAcquireCode();
        }
        return 0;
    }

    public void onCleanUpFinished(int userId) {
        this.mAonServiceController.onFaceCleanupFinished(userId);
    }

    public void onActiveUserSwitched(int userId) {
        this.mAonServiceController.setActiveUser(userId);
    }
}
