package com.android.server.biometrics.sensors.face;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.fingerprint.FingerprintManager;
import android.hardware.fingerprint.FingerprintSensorPropertiesInternal;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.util.SparseIntArray;
import android.util.SparseLongArray;
import com.android.internal.widget.LockPatternUtils;
import com.android.server.biometrics.sensors.LockoutResetDispatcher;
import com.android.server.biometrics.sensors.LockoutTracker;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.util.List;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoFaceLockoutCacheExtImpl implements LockoutTracker {
    private static final String ACTION_LOCKOUT_RESET = "com.android.server.biometrics.sensors.face.ACTION_LOCKOUT_RESET";
    private static final int AUTH_FAILED_MAX_TIMES = 20;
    private static final int FACE_CONVIENCE_FAILED_TIMES = 3;
    private static final int FACE_STRONG_FAILED_TIMES = 5;
    private static final long FAIL_LOCKOUT_TIMEOUT_MS = 30000;
    private static final String KEY_FACE_LOCKOUT_RESET_USER = "face_lockout_reset_user";
    private static final String PKG_FACEENGINEER = "com.vivo.faceengineer";
    private static final String PKG_FACEUI = "com.vivo.faceui";
    private static final String PKG_FINGERPRINTUI = "com.vivo.fingerprintui";
    private static final String PKG_SYSTEMUI = "com.android.systemui";
    private static final int STRONG_AUTH_REQUIRED_AFTER_FACE_LOCKOUT_ATTEMPT = 32768;
    private static final String TAG = "VivoFaceLockoutCacheExtImpl";
    private static VivoFaceLockoutCacheExtImpl sInstance;
    private AlarmManager mAlarmManager;
    private final Context mContext;
    private FingerprintManager mFingerprintManager;
    private LockPatternUtils mLockPatternUtils;
    private LockoutResetDispatcher mLockoutResetDispatcher;
    private int mSensorId;
    private static final boolean IS_STRONG_BIOMETRIC = SystemProperties.get("persist.sys.vivo.face.unlock.strong", "1").equals("1");
    private static final Object sLock = new Object();
    private final SparseIntArray mOtherAppFailedAttemptsArray = new SparseIntArray();
    private final SparseIntArray mSystemUIFailedAttemptsArray = new SparseIntArray();
    private final SparseIntArray mUserLockoutStates = new SparseIntArray();
    private final SparseLongArray mLockoutDeadlines = new SparseLongArray();
    private final LockoutReceiver mLockoutReceiver = new LockoutReceiver();

    private final class LockoutReceiver extends BroadcastReceiver {
        private LockoutReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VSlog.v(VivoFaceLockoutCacheExtImpl.TAG, "Resetting lockout: " + intent.getAction());
            if (VivoFaceLockoutCacheExtImpl.ACTION_LOCKOUT_RESET.equals(intent.getAction())) {
                int user = intent.getIntExtra(VivoFaceLockoutCacheExtImpl.KEY_FACE_LOCKOUT_RESET_USER, 0);
                VivoFaceLockoutCacheExtImpl.this.cleanFaceTimeOutStrongAuth(user);
                VivoFaceLockoutCacheExtImpl.this.resetFailedAttemptsAndLockoutForUser(user);
                if (VivoFaceLockoutCacheExtImpl.this.mLockoutResetDispatcher != null) {
                    VivoFaceLockoutCacheExtImpl.this.mLockoutResetDispatcher.notifyLockoutResetCallbacks(VivoFaceLockoutCacheExtImpl.this.mSensorId);
                }
            }
        }
    }

    private VivoFaceLockoutCacheExtImpl(Context context) {
        this.mContext = context;
        this.mLockPatternUtils = new LockPatternUtils(context);
        context.registerReceiver(this.mLockoutReceiver, new IntentFilter(ACTION_LOCKOUT_RESET), "android.permission.USE_BIOMETRIC_INTERNAL", null, 2);
    }

    private FingerprintManager getFingerprintManager() {
        if (this.mFingerprintManager == null) {
            this.mFingerprintManager = (FingerprintManager) this.mContext.getSystemService(FingerprintManager.class);
        }
        return this.mFingerprintManager;
    }

    private AlarmManager getAlarmManager() {
        if (this.mAlarmManager == null) {
            this.mAlarmManager = (AlarmManager) this.mContext.getSystemService(AlarmManager.class);
        }
        return this.mAlarmManager;
    }

    public static VivoFaceLockoutCacheExtImpl getInstance(Context context) {
        synchronized (sLock) {
            if (sInstance == null) {
                sInstance = new VivoFaceLockoutCacheExtImpl(context);
            }
        }
        return sInstance;
    }

    public void setLockoutResetDispatcher(int sensorId, LockoutResetDispatcher lockoutResetDispatcher) {
        this.mSensorId = sensorId;
        this.mLockoutResetDispatcher = lockoutResetDispatcher;
    }

    public void setLockoutModeForUser(int userId, int mode) {
    }

    public int getLockoutModeForUser(int userId) {
        return this.mUserLockoutStates.get(userId, 0);
    }

    public int getFaceLockoutAttemptTimes(int userId, String opPackageName) {
        if (opPackageName.equals("com.android.systemui")) {
            return this.mSystemUIFailedAttemptsArray.get(userId, 0);
        }
        return this.mOtherAppFailedAttemptsArray.get(userId, 0) % 5;
    }

    public void cleanAuthFailedTimesAndLockoutMode(int userId, String opPackageName) {
        if (opPackageName.equals("com.vivo.faceui")) {
            VSlog.w(TAG, "opPackage: " + opPackageName + " must not update Authentication Times Array[]");
            return;
        }
        cleanFaceTimeOutStrongAuth(userId);
        this.mSystemUIFailedAttemptsArray.put(userId, 0);
        this.mOtherAppFailedAttemptsArray.put(userId, 0);
        this.mUserLockoutStates.put(userId, 0);
        cancelLockoutResetForUser(userId);
        this.mLockoutDeadlines.put(userId, 0L);
        resetLockoutForFingerprint(opPackageName, userId);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cleanFaceTimeOutStrongAuth(int userId) {
        int lockoutMode = this.mUserLockoutStates.get(userId, 0);
        if (lockoutMode == 1) {
            cleanStrongAuthOnFaceTimeout(userId);
        }
    }

    public void updateAuthenticationFailedTimes(int userId, String opPackageName) {
        VSlog.i(TAG, "updateAuthFaildTimes " + opPackageName);
        if (opPackageName.equals("com.vivo.faceui") || opPackageName.equals(PKG_FACEENGINEER) || opPackageName.equals("com.vivo.fingerprintui")) {
            VSlog.w(TAG, "opPackage: " + opPackageName + " mustnot update Authentication Times Array[]");
            return;
        }
        if (opPackageName.equals("com.android.systemui")) {
            this.mSystemUIFailedAttemptsArray.put(userId, this.mSystemUIFailedAttemptsArray.get(userId, 0) + 1);
            VSlog.i(TAG, "userid " + userId + " package: " + opPackageName + " update authentication failed times to " + this.mSystemUIFailedAttemptsArray.get(userId, 0));
            setLockoutModeForUser(userId);
        } else {
            this.mOtherAppFailedAttemptsArray.put(userId, this.mOtherAppFailedAttemptsArray.get(userId, 0) + 1);
            VSlog.i(TAG, "userid " + userId + " package: " + opPackageName + " update authentication failed times to " + this.mOtherAppFailedAttemptsArray.get(userId, 0));
            setLockOutModeAndDeadLineTimeForUser(userId);
        }
        if (IS_STRONG_BIOMETRIC) {
            int lockoutMode = this.mUserLockoutStates.get(userId, 0);
            if (lockoutMode == 2) {
                requireStrongAuth(userId);
            }
            if (lockoutMode == 1) {
                requireStrongAuthOnFaceTimeOut(userId);
            }
        }
    }

    private void setLockoutModeForUser(int userId) {
        int systemuiFailedTimes = this.mSystemUIFailedAttemptsArray.get(userId, 0);
        if ((IS_STRONG_BIOMETRIC && systemuiFailedTimes >= 5) || (!IS_STRONG_BIOMETRIC && systemuiFailedTimes >= 3)) {
            this.mUserLockoutStates.put(userId, 2);
        }
    }

    private void setLockOutModeAndDeadLineTimeForUser(int userId) {
        int otherSystemAppFailedTimes = this.mOtherAppFailedAttemptsArray.get(userId, 0);
        if (otherSystemAppFailedTimes >= 20) {
            this.mUserLockoutStates.put(userId, 2);
            return;
        }
        if (otherSystemAppFailedTimes != 0 && otherSystemAppFailedTimes % 5 == 0) {
            VSlog.i(TAG, "face trigger 30s count down");
            scheduleLockoutResetForUser(userId);
            setLockoutAttemptDeadline(userId, 30000L);
            this.mUserLockoutStates.put(userId, 1);
        }
    }

    private void setLockoutAttemptDeadline(int userId, long timeoutMs) {
        VSlog.i(TAG, "setLockoutAttemptDeadline " + timeoutMs);
        long deadline = SystemClock.elapsedRealtime() + timeoutMs;
        this.mLockoutDeadlines.put(userId, deadline);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetFailedAttemptsAndLockoutForUser(int userId) {
        this.mLockoutDeadlines.put(userId, 0L);
        this.mUserLockoutStates.put(userId, 0);
    }

    private void cancelLockoutResetForUser(int userId) {
        if (getAlarmManager() != null) {
            this.mAlarmManager.cancel(getLockoutResetIntentForUser(userId));
        }
    }

    private void scheduleLockoutResetForUser(int userId) {
        if (getAlarmManager() != null) {
            this.mAlarmManager.setExact(2, SystemClock.elapsedRealtime() + 30000, getLockoutResetIntentForUser(userId));
        }
    }

    private PendingIntent getLockoutResetIntentForUser(int userId) {
        return PendingIntent.getBroadcast(this.mContext, userId, new Intent(ACTION_LOCKOUT_RESET).putExtra(KEY_FACE_LOCKOUT_RESET_USER, userId), 201326592);
    }

    public long getLockoutAttemptDeadline(int userId) {
        long deadline = this.mLockoutDeadlines.get(userId, 0L);
        long now = SystemClock.elapsedRealtime();
        if (deadline < now && deadline != 0) {
            this.mLockoutDeadlines.put(userId, 0L);
            return 0L;
        }
        return deadline;
    }

    private void resetLockoutForFingerprint(String opPackageName, int userId) {
        if (opPackageName.equals(VivoPermissionUtils.OS_PKG) || opPackageName.equals("com.android.systemui") || opPackageName.equals("com.vivo.fingerprintui")) {
            VSlog.i(TAG, "resetLockoutForFingerprint by " + opPackageName + ", skip!!");
            return;
        }
        if (getFingerprintManager() != null && this.mFingerprintManager.hasEnrolledFingerprints(userId)) {
            List<FingerprintSensorPropertiesInternal> fingerprintSensorProperties = this.mFingerprintManager.getSensorPropertiesInternal();
            for (FingerprintSensorPropertiesInternal prop : fingerprintSensorProperties) {
                VSlog.d(TAG, "Processing pending resetLockout for fingerprint");
                this.mFingerprintManager.resetLockout(prop.sensorId, userId, new byte[69]);
            }
        }
    }

    private void requireStrongAuthOnFaceTimeOut(int userId) {
        this.mLockPatternUtils.requireStrongAuth(32768, userId);
    }

    private void requireStrongAuth(int userId) {
        this.mLockPatternUtils.requireStrongAuth(8, userId);
    }

    private void cleanStrongAuthOnFaceTimeout(int userId) {
        this.mLockPatternUtils.noLongerRequireStrongAuth(32768, userId);
    }
}
