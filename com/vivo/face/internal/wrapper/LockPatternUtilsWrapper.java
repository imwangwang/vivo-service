package com.vivo.face.internal.wrapper;

import android.app.ActivityManager;
import android.content.Context;
import android.os.SystemProperties;
import android.provider.Settings;
import com.android.internal.widget.LockPatternUtils;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public final class LockPatternUtilsWrapper {
    private static final int ALLOWING_FACE_CONVENIENCE = 4356;
    private static final int ALLOWING_FACE_STRONG = 260;
    private static final String FIELD_KEYGUARD_ENABLED = "face_unlock_keyguard_enabled";
    private static final boolean IS_FACE_LEVEL_STRONG = SystemProperties.get("persist.sys.vivo.face.unlock.strong", "1").equals("1");
    private static final int STRONG_AUTH_REQUIRED_AFTER_BIOMETRICS_LOCKOUT_ATTEMPT = 16384;
    private static final String TAG = "LockPatternUtilsWrapper";
    private Context mContext;
    private LockPatternUtils mLockPatternUtils;
    private int mStrongAuthReason;
    private StrongAuthRequiredChangedListener mStrongAuthRequiredChangedListener;
    private LockPatternUtils.StrongAuthTracker mStrongAuthTracker;
    private boolean mTrackerInitialized;
    private boolean mIsFaceAllowed = true;
    private boolean mFingerprint30sAllowed = false;

    public interface StrongAuthRequiredChangedListener {
        void onStrongAuthRequiredChanged(boolean z);
    }

    public LockPatternUtilsWrapper(Context context) {
        this.mContext = context;
        this.mLockPatternUtils = new LockPatternUtils(context);
        this.mStrongAuthTracker = new StrongAuthTracker(context);
    }

    public void setStrongAuthRequiredChangedListener(StrongAuthRequiredChangedListener listener) {
        this.mStrongAuthRequiredChangedListener = listener;
        if (listener != null) {
            VLog.i(TAG, "register StrongAuth tracker");
            this.mLockPatternUtils.registerStrongAuthTracker(this.mStrongAuthTracker);
        } else {
            VLog.i(TAG, "unregister StrongAuth tracker");
            this.mTrackerInitialized = false;
            this.mLockPatternUtils.unregisterStrongAuthTracker(this.mStrongAuthTracker);
        }
    }

    public void requireStrongAuth() {
        this.mLockPatternUtils.requireStrongAuth(8, ActivityManager.getCurrentUser());
    }

    public boolean isFaceAllowed() {
        if (IS_FACE_LEVEL_STRONG) {
            return (getStrongAuthForUser() & (-261)) == 0;
        }
        int strongAuthReason = getStrongAuthForUser();
        this.mFingerprint30sAllowed = false;
        int i = this.mStrongAuthReason & (-16385);
        this.mStrongAuthReason = i;
        if (i == 0 && strongAuthReason == 0) {
            this.mIsFaceAllowed = true;
            this.mFingerprint30sAllowed = true;
        }
        if (strongAuthReason != 0) {
            if ((strongAuthReason & 4096) != 0) {
                this.mIsFaceAllowed = (strongAuthReason & ALLOWING_FACE_CONVENIENCE) != 0;
            } else {
                this.mIsFaceAllowed = (strongAuthReason & (-4357)) == 0;
            }
        }
        this.mStrongAuthReason = getStrongAuthForUser();
        VLog.i(TAG, "strongauth: 0x" + Integer.toHexString(strongAuthReason) + ",mIsFaceAllowed:" + this.mIsFaceAllowed);
        return this.mIsFaceAllowed;
    }

    private int getStrongAuthForUser() {
        if (this.mTrackerInitialized) {
            return this.mStrongAuthTracker.getStrongAuthForUser(ActivityManager.getCurrentUser());
        }
        return this.mLockPatternUtils.getStrongAuthForUser(ActivityManager.getCurrentUser());
    }

    public boolean isStrongAuthReboot() {
        return (getStrongAuthForUser() & 1) != 0;
    }

    public boolean isStrongAuthTimeOut() {
        return (getStrongAuthForUser() & 16) != 0;
    }

    public boolean isKeyguardSecure() {
        return this.mLockPatternUtils.isSecure(ActivityManager.getCurrentUser());
    }

    public boolean isFaceUnlockEnabled() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "face_unlock_keyguard_enabled", 0, ActivityManager.getCurrentUser()) == 1;
    }

    public boolean isUnlockByStrongAuth() {
        return (getStrongAuthForUser() & 4096) != 0;
    }

    public boolean isFingerprint30sUnbanned() {
        return this.mFingerprint30sAllowed;
    }

    public boolean isConvenienceTimeOut() {
        return (getStrongAuthForUser() & 128) != 0;
    }

    private class StrongAuthTracker extends LockPatternUtils.StrongAuthTracker {
        public StrongAuthTracker(Context context) {
            super(context);
        }

        public void onStrongAuthRequiredChanged(int userId) {
            VLog.i(LockPatternUtilsWrapper.TAG, "onStrongAuthRequiredChanged userId: " + userId);
            if (!LockPatternUtilsWrapper.this.mTrackerInitialized) {
                LockPatternUtilsWrapper.this.mTrackerInitialized = true;
            }
            if (userId == ActivityManager.getCurrentUser()) {
                if (LockPatternUtilsWrapper.this.mStrongAuthRequiredChangedListener != null) {
                    boolean faceAllowed = LockPatternUtilsWrapper.this.isFaceAllowed();
                    VLog.i(LockPatternUtilsWrapper.TAG, "face allowed: " + faceAllowed);
                    LockPatternUtilsWrapper.this.mStrongAuthRequiredChangedListener.onStrongAuthRequiredChanged(faceAllowed);
                    return;
                }
                return;
            }
            VLog.i(LockPatternUtilsWrapper.TAG, "Current UserId: " + ActivityManager.getCurrentUser() + " dont match UserId: " + userId);
        }
    }
}
