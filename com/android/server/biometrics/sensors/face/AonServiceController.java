package com.android.server.biometrics.sensors.face;

import android.content.Context;
import android.os.CancellationSignal;
import android.util.FtFeature;
import com.android.server.LocalServices;
import com.android.server.biometrics.sensors.aon.AonInternalSerivce;
import com.vivo.aon.core.AonManager;
import java.io.FileDescriptor;

/* loaded from: classes.dex */
public class AonServiceController {
    private static final String AON_AUTHENTICATE_FEATURE = "vendor.vivo.hardware.aon.Authenticate";
    private static final String AON_FEATURE = "vendor.vivo.hardware.aon";
    public static final int CMD_HIDL_AON_ENROLL_ERROR = 10021;
    public static final int CMD_HIDL_AON_ENROLL_SUCCESS = 10020;
    public static final int CMD_HIDL_AON_SUPPORTED = 10019;
    private static final String TAG = "AonServiceController";
    private AonManager mAonManager;
    private CancellationSignal mCancellationSignal;
    private final Context mContext;
    private final AonInternalSerivce mInternalService = (AonInternalSerivce) LocalServices.getService(AonInternalSerivce.class);

    public AonServiceController(Context context) {
        this.mContext = context;
        this.mAonManager = AonManager.getInstance(context);
    }

    public void onAuthenticateStart() {
        if (this.mInternalService != null) {
            this.mInternalService.onAuthenticateStart();
        }
    }

    public void onAuthenticateStop() {
        if (this.mInternalService != null) {
            this.mInternalService.onAuthenticateStop();
        }
    }

    public void startAonEnroll(AonManager.EnrollmentCallback callback, int userId, CancellationSignal cancel) {
        this.mCancellationSignal = cancel;
        if (this.mAonManager != null) {
            this.mAonManager.enroll(callback, userId, cancel);
        }
    }

    public void sendHandle(FileDescriptor handle) {
        if (this.mAonManager != null) {
            this.mAonManager.sendHandle(handle);
        }
    }

    public void setActiveUser(int userId) {
        if (this.mAonManager != null) {
            this.mAonManager.setActiveUser(userId);
        }
    }

    public void remove(int userId, int[] enrollmentIds) {
        if (this.mAonManager != null) {
            this.mAonManager.remove(userId, (AonManager.UserRemovedCallback) null, enrollmentIds);
        }
    }

    public void cancelAonEnroll() {
        if (this.mCancellationSignal != null) {
            this.mCancellationSignal.cancel();
        }
    }

    public void saveFeature(int FaceID) {
        sendCommand(102, FaceID, 0, "vivo_aon");
    }

    public void sendCommand(int command, int extra, int param, String otherMessage) {
        if (this.mAonManager != null) {
            this.mAonManager.sendCommand(command, extra, param, otherMessage);
        }
    }

    public boolean isAonSupport() {
        return this.mContext.getPackageManager().hasSystemFeature(AON_FEATURE);
    }

    public boolean isAonAvailable() {
        if (this.mAonManager != null) {
            return this.mAonManager.isHardwareDetected();
        }
        return false;
    }

    public boolean isAonAuthenticateSupport() {
        return FtFeature.isFeatureSupport(AON_AUTHENTICATE_FEATURE);
    }

    public void onFaceCleanupFinished(int userId) {
        if (this.mInternalService != null) {
            this.mInternalService.onFaceCleanupFinished(userId);
        }
    }
}
