package com.android.server.biometrics.sensors.face;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.hardware.face.FaceManager;
import android.net.Uri;
import android.os.Handler;
import android.os.SystemProperties;
import android.provider.Settings;
import com.android.internal.widget.LockPatternUtils;
import com.android.server.biometrics.Utils;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.face.internal.data.CommandConstants;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoFaceSmartSwitchAdapterImpl {
    private static final String FIELD_KEYGUARD_ENABLED = "face_unlock_keyguard_enabled";
    private static final boolean IS_PAD = SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, "phone").equals("tablet");
    private static final String PKG_SYSTEMUI = "com.android.systemui";
    private static final String TAG = "VivoFaceSmartSwitchAdapterImpl";
    private final Context mContext;
    private FaceManager mFaceManager;
    private int mHalAuthUserId;
    private final LockPatternUtils mLockPatternUtils;
    private boolean mTargetUserBiometricAllowed;
    private boolean mTargetUserEnable;
    private final Handler mHandler = new Handler(Utils.getVivoBiometricLooper());
    private final Uri FACE_UNLOCK_KEYGUARD_ENABLED = Settings.Secure.getUriFor("face_unlock_keyguard_enabled");
    private final Map<Integer, Boolean> mFaceEnabledOnKeyguard = new HashMap();
    private final IntentFilter mFilter = new IntentFilter("android.intent.action.USER_REMOVED");
    private final BroadcastReceiver mUserRemoveReceiver = new BroadcastReceiver() { // from class: com.android.server.biometrics.sensors.face.VivoFaceSmartSwitchAdapterImpl.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            VivoFaceSmartSwitchAdapterImpl.this.upDateUserInfoInNative(intent);
        }
    };
    private final ContentObserver mSettingObserver = new SettingObserver(this.mHandler);

    public VivoFaceSmartSwitchAdapterImpl(Context context) {
        this.mContext = context;
        this.mLockPatternUtils = new LockPatternUtils(context);
        registerObserver(context);
    }

    private void registerObserver(Context context) {
        if (context != null && IS_PAD) {
            context.getContentResolver().registerContentObserver(this.FACE_UNLOCK_KEYGUARD_ENABLED, false, this.mSettingObserver, -1);
        }
    }

    public boolean isUnlockingAllowed(int authUserId, int clientUserId, String opPackageName) {
        VSlog.i(TAG, "Auth package: " + opPackageName + " Succeed user: " + authUserId + " clientUser: " + clientUserId);
        if (!opPackageName.equals("com.android.systemui")) {
            return true;
        }
        this.mHalAuthUserId = authUserId;
        this.mTargetUserEnable = isTargetUserFaceUnlockEnable(authUserId);
        if (!this.mTargetUserEnable) {
            VSlog.w(TAG, "TargetUserId : " + authUserId + " FaceUnlock is not enable");
            return false;
        }
        this.mTargetUserBiometricAllowed = this.mLockPatternUtils.isBiometricAllowedForUser(authUserId);
        if (this.mTargetUserBiometricAllowed) {
            return true;
        }
        VSlog.i(TAG, "TargetUser BiometricAllowed " + this.mTargetUserBiometricAllowed);
        return false;
    }

    public int getVendorAcquireCode() {
        if (!this.mTargetUserEnable) {
            return (this.mHalAuthUserId * 1000) + 100;
        }
        if (!this.mTargetUserBiometricAllowed) {
            return (this.mHalAuthUserId * 1000) + 101;
        }
        return 0;
    }

    private boolean isTargetUserFaceUnlockEnable(int userId) {
        if (!this.mFaceEnabledOnKeyguard.containsKey(Integer.valueOf(userId))) {
            VSlog.w(TAG, "face enable map not contaion user : " + userId);
            this.mSettingObserver.onChange(true, this.FACE_UNLOCK_KEYGUARD_ENABLED, userId);
        }
        return this.mFaceEnabledOnKeyguard.get(Integer.valueOf(userId)).booleanValue();
    }

    public int getAuthSucceedUserId() {
        return this.mHalAuthUserId;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void upDateUserInfoInNative(Intent intent) {
        int userId = intent.getIntExtra("android.intent.extra.user_handle", -1);
        VSlog.i(TAG, "userRemoved! userid : " + userId);
        if (IS_PAD && getFaceManager() != null) {
            this.mFaceManager.sendCommand(CommandConstants.CMD_HIDL_USER_REMOVED, userId, "");
        }
    }

    private FaceManager getFaceManager() {
        if (this.mFaceManager == null) {
            this.mFaceManager = (FaceManager) this.mContext.getSystemService(FaceManager.class);
        }
        return this.mFaceManager;
    }

    private final class SettingObserver extends ContentObserver {
        public SettingObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri, int userId) {
            if (VivoFaceSmartSwitchAdapterImpl.this.FACE_UNLOCK_KEYGUARD_ENABLED.equals(uri)) {
                int state = Settings.Secure.getIntForUser(VivoFaceSmartSwitchAdapterImpl.this.mContext.getContentResolver(), "face_unlock_keyguard_enabled", 0, userId);
                VSlog.i(VivoFaceSmartSwitchAdapterImpl.TAG, "userId: " + userId + " state " + state);
                VivoFaceSmartSwitchAdapterImpl.this.mFaceEnabledOnKeyguard.put(Integer.valueOf(userId), Boolean.valueOf(state != 0));
            }
        }
    }
}
