package com.android.server.biometrics.sensors.fingerprint.aidl;

import android.app.TaskStackListener;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.fingerprint.Fingerprint;
import android.hardware.fingerprint.FingerprintAuthenticateOptions;
import android.hardware.fingerprint.FingerprintSensorPropertiesInternal;
import android.hardware.fingerprint.IUdfpsOverlayController;
import android.os.IBinder;
import android.os.RemoteException;
import com.android.server.biometrics.log.BiometricContext;
import com.android.server.biometrics.log.BiometricLogger;
import com.android.server.biometrics.sensors.AuthenticationStateListeners;
import com.android.server.biometrics.sensors.ClientMonitorCallbackConverter;
import com.android.server.biometrics.sensors.LockoutTracker;
import com.android.server.biometrics.sensors.fingerprint.LinearVibrate;
import com.android.server.biometrics.sensors.fingerprint.VivoClientUtils;
import com.vivo.fingerprint.FingerprintHelper;
import com.vivo.fingerprint.Slog;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import vendor.vivo.hardware.biometrics.fingerprint.IFingerprintExt;

/* loaded from: classes.dex */
public class VivoFingerprintAuthenticationClient extends FingerprintAuthenticationClient {
    private static final String TAG = "VivoFingerprintAuthenticationClient";
    private int mAcquireFpId;
    List<Fingerprint> mAllFingerprintList;
    private Context mContext;
    private int mFingerprintMode;
    boolean mIsDoubleFingerprintMode;
    private final int mSensorId;
    int mType;
    private VivoFingerprintProvider mVFp;
    List<Fingerprint> mVerifyList;
    private LinearVibrate mVibrate;

    public VivoFingerprintAuthenticationClient(Context context, Supplier<AidlSession> lazyDaemon, IBinder token, long requestId, ClientMonitorCallbackConverter listener, long operationId, boolean restricted, FingerprintAuthenticateOptions options, int cookie, boolean requireConfirmation, BiometricLogger biometricLogger, BiometricContext biometricContext, boolean isStrongBiometric, TaskStackListener taskStackListener, IUdfpsOverlayController udfpsOverlayController, AuthenticationStateListeners authenticationStateListeners, boolean allowBackgroundAuthentication, FingerprintSensorPropertiesInternal sensorProps, int biometricStrength, LockoutTracker lockoutTracker, int type, boolean isDoubleFingerprintVerify, VivoFingerprintProvider vFp) throws PackageManager.NameNotFoundException {
        super(context, lazyDaemon, token, requestId, listener, operationId, restricted, options, cookie, requireConfirmation, biometricLogger, biometricContext, isStrongBiometric, taskStackListener, udfpsOverlayController, authenticationStateListeners, allowBackgroundAuthentication, sensorProps, biometricStrength, lockoutTracker);
        this.mIsDoubleFingerprintMode = false;
        this.mAcquireFpId = 0;
        this.mFingerprintMode = 0;
        this.mContext = context;
        this.mSensorId = options.getSensorId();
        this.mVFp = vFp;
        boolean isSysOwner = VivoClientUtils.isSystemOwner(this.mContext, options.getOpPackageName());
        this.mVibrate = new LinearVibrate(context, options.getOpPackageName(), isSysOwner);
        this.mIsDoubleFingerprintMode = isDoubleFingerprintVerify;
        this.mType = VivoClientUtils.initType(type, isSysOwner);
        this.mVerifyList = new ArrayList();
    }

    public void processOnStart() {
        if (FingerprintHelper.isUltrasonicAreaSensor(this.mContext)) {
            IFingerprintExt vDaemon = this.mVFp.getVivoHalService();
            try {
                Slog.debug(TAG, "client onStart: " + (vDaemon != null));
                if (vDaemon != null) {
                    this.mFingerprintMode = VivoClientUtils.getFingerprintMode(this.mContext, getOwnerString(), this.mIsDoubleFingerprintMode);
                    vDaemon.sendCommandWithBundle(32573, this.mFingerprintMode, 0L, "");
                }
            } catch (RemoteException e) {
                Slog.error(TAG, "Failed to send command when auth:", e);
            }
        }
        this.mAllFingerprintList = VivoClientUtils.getFingerprints(this.mContext, this.mSensorId, getTargetUserId(), this.mType, this.mVerifyList);
        super.processOnStart();
    }

    public Fingerprint preHandleAuthentication(CharSequence name, long deviceId, int fingerId, int groupId) {
        boolean isAcquireIdInAllFpList;
        boolean isAcquireIdInVerifyList;
        int fingerId2 = fingerId;
        boolean isInVerifyList = false;
        int type = 1;
        StringBuilder builder = new StringBuilder();
        for (Fingerprint fingerprint : this.mVerifyList) {
            if (fingerId2 == fingerprint.getBiometricId()) {
                isInVerifyList = true;
                type = fingerprint.getType();
            }
            if (builder.length() > 0) {
                builder.append(';');
            }
            builder.append(fingerprint.getBiometricId());
        }
        boolean isInAllFpList = VivoClientUtils.isInFingerprintList(fingerId2, this.mAllFingerprintList);
        if (this.mIsDoubleFingerprintMode) {
            boolean isAcquireIdInVerifyList2 = VivoClientUtils.isInFingerprintList(this.mAcquireFpId, this.mVerifyList);
            boolean isAcquireIdInAllFpList2 = VivoClientUtils.isInFingerprintList(this.mAcquireFpId, this.mAllFingerprintList);
            Slog.debug(TAG, "isAcquireIdInAllFpList:" + isAcquireIdInAllFpList2 + "  isAcquireIdInVerifyList:" + isAcquireIdInVerifyList2 + " isInAllFpList:" + isInAllFpList + " isInVerifyList:" + isInVerifyList);
            this.mAcquireFpId = 0;
            isAcquireIdInAllFpList = isAcquireIdInAllFpList2;
            isAcquireIdInVerifyList = isAcquireIdInVerifyList2;
        } else {
            isAcquireIdInAllFpList = false;
            isAcquireIdInVerifyList = false;
        }
        boolean isAcquireIdInAllFpList3 = isXSpaceAuthClient();
        if (isAcquireIdInAllFpList3 && ((!isInVerifyList && isInAllFpList) || (!isAcquireIdInVerifyList && isAcquireIdInAllFpList))) {
            onAcquired(6, 35);
        }
        if (!isInVerifyList || (!isAcquireIdInVerifyList && isAcquireIdInAllFpList)) {
            Slog.debug(TAG, String.format("finger %d not matched in verify list %s, isInVerifyList: %b.", Integer.valueOf(!isInVerifyList ? fingerId2 : this.mAcquireFpId), builder.toString(), Boolean.valueOf(isInVerifyList)));
            if (fingerId2 != 0) {
                startHalOperation();
            }
            fingerId2 = 0;
        }
        Fingerprint fp = new Fingerprint(name, groupId, fingerId2, deviceId, type);
        return fp;
    }

    protected void vibrateSuccess() {
        if (VivoClientUtils.vibrateSuccess(this.mVibrate)) {
            return;
        }
        super.vibrateSuccess(true);
    }

    protected void vibrateError() {
        if (VivoClientUtils.vibrateError(this.mVibrate)) {
            return;
        }
        super.vibrateError(true);
    }

    public boolean isCurrentDoubleFpVerifyClient() {
        return this.mIsDoubleFingerprintMode;
    }

    public void onAcquired(int acquiredInfo, int vendorCode) {
        super.onAcquired(acquiredInfo, vendorCode);
        if (VivoClientUtils.isFpIdInAcuiredInfo(acquiredInfo, vendorCode, this.mFingerprintMode)) {
            this.mAcquireFpId = VivoClientUtils.getAcquiredFpId(vendorCode);
        }
    }

    public boolean isXSpaceAuthClient() {
        return VivoClientUtils.isXSpaceAuthClient(this.mType);
    }
}
