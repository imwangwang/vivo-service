package com.android.server.biometrics.sensors.fingerprint.aidl;

import android.app.TaskStackListener;
import android.content.Context;
import android.hardware.biometrics.ComponentInfoInternal;
import android.hardware.biometrics.fingerprint.IFingerprint;
import android.hardware.fingerprint.Fingerprint;
import android.hardware.fingerprint.FingerprintAuthenticateOptions;
import android.hardware.fingerprint.FingerprintSensorPropertiesInternal;
import android.hardware.fingerprint.IUdfpsOverlayController;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.UserManager;
import com.android.server.biometrics.log.BiometricContext;
import com.android.server.biometrics.log.BiometricLogger;
import com.android.server.biometrics.sensors.AuthenticationStateListeners;
import com.android.server.biometrics.sensors.ClientMonitorCallbackConverter;
import com.android.server.biometrics.sensors.LockoutTracker;
import com.android.server.biometrics.sensors.fingerprint.PropertiesCreator;
import com.android.server.biometrics.sensors.fingerprint.VivoCommonHalProvider;
import com.vivo.fingerprint.Slog;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import vendor.vivo.hardware.biometrics.fingerprint.IFingerprintExt;
import vivo.util.CloneUserUtils;

/* loaded from: classes.dex */
public class VivoFingerprintProvider implements IVivoFingerprintProvider, VivoCommonHalProvider.ICommonHal {
    private static final String TAG = "VivoFingerprintProvider";
    private VivoCommonHalProvider mCommonHalProvider;
    private Context mContext;
    protected FingerprintProvider mFp;
    private UserManager mUserManager;
    private IFingerprintExt mVivoHalService;

    public VivoFingerprintProvider(Context context, FingerprintProvider fp, Handler handler, BiometricContext biometricContext) {
        this.mContext = context;
        this.mFp = fp;
        this.mCommonHalProvider = new VivoCommonHalProvider(this.mContext);
        this.mCommonHalProvider.setHalImpl(this);
        this.mUserManager = UserManager.get(this.mContext);
    }

    public synchronized IFingerprintExt getVivoHalService() {
        String[] instances = ServiceManager.getDeclaredInstances(IFingerprint.DESCRIPTOR);
        if (instances != null && instances.length > 0) {
            Slog.debug(TAG, "IFingerprint instances:" + Arrays.toString(instances));
            if (this.mVivoHalService == null) {
                try {
                    IFingerprint f = IFingerprint.Stub.asInterface(Binder.allowBlocking(ServiceManager.waitForDeclaredService(IFingerprint.DESCRIPTOR + "/" + instances[0])));
                    IBinder binder = f.asBinder().getExtension();
                    if (binder != null) {
                        this.mVivoHalService = IFingerprintExt.Stub.asInterface(binder);
                        Slog.info(TAG, "aidl hal connected!");
                    } else {
                        Slog.w(TAG, "extension get failed!");
                    }
                } catch (RemoteException e) {
                    Slog.warning(TAG, "connect hal failed!", e);
                }
            }
            return this.mVivoHalService;
        }
        Slog.debug(TAG, "get instance failed!");
        return null;
    }

    public FingerprintSensorPropertiesInternal createSensorPropertiesInternal(int sensorId, int strength, int maxEnrollmentsPerUser, List<ComponentInfoInternal> componentInfo, int sensorType, boolean resetLockoutRequiresHardwareAuthToken) {
        PropertiesCreator creator = new PropertiesCreator(this.mContext);
        return creator.create(sensorId, strength, maxEnrollmentsPerUser, componentInfo, sensorType, resetLockoutRequiresHardwareAuthToken);
    }

    public FingerprintAuthenticationClient createFingerprintAuthClient(Context context, Supplier<AidlSession> lazyDaemon, IBinder token, long requestId, ClientMonitorCallbackConverter listener, long operationId, boolean restricted, FingerprintAuthenticateOptions options, int cookie, boolean requireConfirmation, BiometricLogger biometricLogger, BiometricContext biometricContext, boolean isStrongBiometric, TaskStackListener taskStackListener, IUdfpsOverlayController udfpsOverlayController, AuthenticationStateListeners authenticationStateListeners, boolean allowBackgroundAuthentication, FingerprintSensorPropertiesInternal sensorProps, int biometricStrength, LockoutTracker lockoutTracker, int type) {
        FingerprintAuthenticationClient client = new VivoFingerprintAuthenticationClient(context, lazyDaemon, token, requestId, listener, operationId, restricted, options, cookie, requireConfirmation, biometricLogger, biometricContext, isStrongBiometric, taskStackListener, udfpsOverlayController, authenticationStateListeners, allowBackgroundAuthentication, sensorProps, biometricStrength, lockoutTracker, type, isDoubleFingerprintVerifyClient(options.getOpPackageName(), type), this);
        return client;
    }

    private boolean isDoubleFingerprintVerifyClient(String owner, int type) {
        if (this.mCommonHalProvider != null) {
            return this.mCommonHalProvider.isDoubleFingerprintVerifyClient(owner, type);
        }
        return false;
    }

    public boolean isHardwareDetected(int sensorId) {
        if (this.mCommonHalProvider != null) {
            return this.mCommonHalProvider.isHardwareDetected(sensorId);
        }
        return true;
    }

    public void bindFingerprintsWithType(int sensorId, int[] fpIds, int userId, int type, boolean cleanUpOldTemplate) {
        if (this.mCommonHalProvider != null) {
            this.mCommonHalProvider.bindFingerprintsWithType(sensorId, fpIds, userId, type, cleanUpOldTemplate);
        }
    }

    public void unbindFingerprintsWithType(int sensorId, int[] fpIds, int userId, int type, boolean cleanUpAllTemplate) {
        if (this.mCommonHalProvider != null) {
            this.mCommonHalProvider.unbindFingerprintsWithType(sensorId, fpIds, userId, type, cleanUpAllTemplate);
        }
    }

    public void serviceDied() {
        synchronized (this) {
            this.mVivoHalService = null;
        }
    }

    public void sendDeviceState() {
        if (this.mCommonHalProvider != null) {
            this.mCommonHalProvider.sendDeviceState();
        }
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.VivoCommonHalProvider.ICommonHal
    public int sendCommandWithBundle(int command, int arg0, int arg1, String bundle) {
        try {
            IFingerprintExt vDaemon = getVivoHalService();
            if (vDaemon != null) {
                return vDaemon.sendCommandWithBundle(command, arg0, arg1, bundle);
            }
            return -1;
        } catch (RemoteException e) {
            Slog.error(TAG, "Failed to send " + command + " command when auth:", e);
            return -1;
        }
    }

    @Override // com.android.server.biometrics.sensors.fingerprint.VivoCommonHalProvider.ICommonHal
    public List<Fingerprint> getEnrolledFingerprints(int sensorId, int userId, int type) {
        if (this.mFp != null) {
            return this.mFp.getEnrolledFingerprints(sensorId, userId, type);
        }
        return null;
    }

    public int getLockoutAttemptTimes(int userId) {
        try {
            IFingerprintExt vDaemon = getVivoHalService();
            if (vDaemon != null) {
                return vDaemon.getLockoutFailedAttempts(userId);
            }
            return -1;
        } catch (RemoteException e) {
            Slog.error(TAG, "Failed to getLockoutAttemptTimes, exception is:" + e);
            return -1;
        }
    }

    public long getLockoutAttemptDeadline(int userId) {
        try {
            IFingerprintExt vDaemon = getVivoHalService();
            if (vDaemon != null) {
                return vDaemon.getLockoutExpiredTime(userId);
            }
            return 0L;
        } catch (RemoteException e) {
            Slog.error(TAG, "Failed to getLockoutAttemptDeadline, exception is:" + e);
            return 0L;
        }
    }

    public boolean isDoubleAppSwitcherEnable(int userId) {
        return this.mUserManager != null && this.mUserManager.isDoubleAppUserExist() && CloneUserUtils.isCloneUserId(userId);
    }
}
