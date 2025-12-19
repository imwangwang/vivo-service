package com.android.server.wm;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.provider.Settings;
import android.util.FtFeature;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class SnapshotWindowSettingsMonitor {
    private static final String IN_MULTI_WINDOW = "in_multi_window";
    private static final String SETTINGS_KEY_KEYGUARD_AOD = "vivo_keyguard_aod_type";
    private static final String SETTINGS_KEY_NIGHT_MODE = "vivo_nightmode_used";
    private static final String SETTINGS_KEY_VOS_NIGHT_MODE = "vos_nightmode_state";
    private static final String SETTING_COMBINE_UNLOCK = "finger_face_combine";
    private static final String SETTING_FACE_UNLOCK = "face_unlock_keyguard_enabled";
    private static final String SETTING_FINGERPRINT_UNLOCK = "finger_unlock_open";
    private static final String SETTING_LOCK_GAME_ROTATION = "lock_game_rotation";
    private static final String SETTING_REALTIME_BLUR_STATE = "realtime_blur_state";
    private static final String SETTING_START_APP_FROM_KEYGUARD = "startApp_from_keyguard";
    private static final String TAG = "SnapshotWindowSettingsMonitor";
    private static final int TYPE_SECURE = 1;
    private static final int TYPE_SYSTEM = 0;
    private static final String UNLOCK_ENTER_LAUNCHER_ANIMATION = "unlock_enter_launcher_animation";
    private boolean mCombineEnable;
    private Context mContext;
    private boolean mFaceEnable;
    private boolean mFingerprintEnable;
    private boolean mIsKeygaurdAodOpen;
    private boolean mKeyguardOpenAppAfterUnlock;
    private int mLauncherAnimType;
    private SettingsListener mListener;
    private boolean mRealTimeBlurEnable;

    public interface SettingsListener {
        void onKeyguardAodChanged(boolean z);

        void onLauncherAnimEnable(boolean z);

        void onNightModeChanged(int i);
    }

    public SnapshotWindowSettingsMonitor(Context context, SettingsListener listener) {
        this.mContext = context;
        this.mListener = listener;
    }

    public void registerObserve() {
        ContentResolver resolver = this.mContext.getContentResolver();
        ContentObserver ContentObserve = new MyContentObserve(new Handler());
        Uri launcherUri = settingsGetUriFor(UNLOCK_ENTER_LAUNCHER_ANIMATION, 0);
        Uri fingerprintUri = settingsGetUriFor("finger_unlock_open", 0);
        Uri faceUri = settingsGetUriFor("face_unlock_keyguard_enabled", 1);
        Uri combineUri = settingsGetUriFor("finger_face_combine", 0);
        Uri startAppUri = settingsGetUriFor(SETTING_START_APP_FROM_KEYGUARD, 0);
        Uri nightModeUri = settingsGetUriFor("vivo_nightmode_used", 0);
        Uri vosNightModeUri = settingsGetUriFor("vos_nightmode_state", 0);
        Uri kegyuardAodUri = settingsGetUriFor(SETTINGS_KEY_KEYGUARD_AOD, 1);
        Uri realTimeBlurStateUri = settingsGetUriFor(SETTING_REALTIME_BLUR_STATE, 0);
        if (launcherUri != null) {
            resolver.registerContentObserver(launcherUri, true, ContentObserve, -1);
        }
        if (fingerprintUri != null) {
            resolver.registerContentObserver(fingerprintUri, true, ContentObserve, -1);
        }
        if (faceUri != null) {
            resolver.registerContentObserver(faceUri, true, ContentObserve, -1);
        }
        if (combineUri != null) {
            resolver.registerContentObserver(combineUri, true, ContentObserve, -1);
        }
        if (startAppUri != null) {
            resolver.registerContentObserver(startAppUri, true, ContentObserve, -1);
        }
        if (nightModeUri != null) {
            resolver.registerContentObserver(nightModeUri, true, ContentObserve, -1);
        }
        if (vosNightModeUri != null) {
            resolver.registerContentObserver(vosNightModeUri, true, ContentObserve, -1);
        }
        if (kegyuardAodUri != null) {
            resolver.registerContentObserver(kegyuardAodUri, true, ContentObserve, -1);
        }
        if (realTimeBlurStateUri != null) {
            resolver.registerContentObserver(realTimeBlurStateUri, true, ContentObserve, -1);
        }
        updateSettingsForUser();
    }

    public void updateSettingsForUser() {
        this.mLauncherAnimType = settingsGetInt(UNLOCK_ENTER_LAUNCHER_ANIMATION, 0);
        this.mListener.onLauncherAnimEnable(this.mLauncherAnimType != 0);
        this.mFingerprintEnable = settingsGetInt("finger_unlock_open", 0) != 0;
        this.mFaceEnable = settingsGetInt("face_unlock_keyguard_enabled", 1) != 0;
        this.mCombineEnable = settingsGetInt("finger_face_combine", 0) != 0;
        this.mKeyguardOpenAppAfterUnlock = settingsGetInt(SETTING_START_APP_FROM_KEYGUARD, 0) != 0;
        this.mIsKeygaurdAodOpen = settingsGetInt(SETTINGS_KEY_KEYGUARD_AOD, 1) == 2;
        this.mRealTimeBlurEnable = settingsGetInt(SETTING_REALTIME_BLUR_STATE, 0) != 0;
    }

    public boolean BiometricOpened() {
        return this.mFingerprintEnable || this.mFaceEnable;
    }

    public boolean FingerprintEnabled() {
        return this.mFingerprintEnable;
    }

    public boolean getKeyguarAodOpen() {
        return this.mIsKeygaurdAodOpen;
    }

    public boolean combineEnabled() {
        boolean combineEnabled = this.mCombineEnable && this.mFingerprintEnable && this.mFaceEnable;
        debug("combineEnabled: %b", Boolean.valueOf(combineEnabled));
        return combineEnabled;
    }

    public void unlockClearState() {
        this.mKeyguardOpenAppAfterUnlock = false;
    }

    public boolean KeyguardOpenAppAfterUnlock() {
        return this.mKeyguardOpenAppAfterUnlock;
    }

    public boolean launcherIconShowWithAnim() {
        return this.mLauncherAnimType != 0;
    }

    public boolean isLockGameRotation() {
        int lockGameRotation = settingsGetInt(SETTING_LOCK_GAME_ROTATION, 0);
        return lockGameRotation == 1 || lockGameRotation == 3;
    }

    public boolean isMultiWindowMode() {
        int inMultiWindowMode = settingsGetInt(IN_MULTI_WINDOW, 0);
        return inMultiWindowMode == 1;
    }

    public static boolean isSupportBlurLuncher() throws NumberFormatException {
        try {
            int version = Integer.parseInt(FtFeature.getFeatureAttribute("vivo.software.spacesystem", "version", "1"));
            return version >= 2;
        } catch (NumberFormatException e) {
            warning(TAG, "isSupportBlurLuncher() parseRect failed!");
            return false;
        }
    }

    public boolean isRealTimeBlurEnable() {
        return this.mRealTimeBlurEnable;
    }

    public void updateLauncherAnimSetting() {
        if (this.mLauncherAnimType != -1) {
            return;
        }
        warning("failed to load LauncherAnim at SystemReady", new Object[0]);
        this.mLauncherAnimType = settingsGetInt(UNLOCK_ENTER_LAUNCHER_ANIMATION, 0);
        this.mListener.onLauncherAnimEnable(this.mLauncherAnimType != 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public Uri settingsGetUriFor(String name, int type) {
        try {
            switch (type) {
                case 0:
                    return Settings.System.getUriFor(name);
                case 1:
                    return Settings.Secure.getUriFor(name);
                default:
                    return null;
            }
        } catch (Exception e) {
            warning("get settings Uri failed, name: " + name, new Object[0]);
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int settingsGetInt(String key, int type) {
        switch (type) {
            case 0:
                return UNLOCK_ENTER_LAUNCHER_ANIMATION.equals(key) ? Settings.System.getIntForUser(this.mContext.getContentResolver(), key, -1, -2) : Settings.System.getIntForUser(this.mContext.getContentResolver(), key, 0, -2);
            case 1:
                return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), key, 0, -2);
            default:
                return 0;
        }
    }

    private class MyContentObserve extends ContentObserver {
        MyContentObserve(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (uri.equals(SnapshotWindowSettingsMonitor.this.settingsGetUriFor(SnapshotWindowSettingsMonitor.UNLOCK_ENTER_LAUNCHER_ANIMATION, 0))) {
                SnapshotWindowSettingsMonitor.this.mLauncherAnimType = SnapshotWindowSettingsMonitor.this.settingsGetInt(SnapshotWindowSettingsMonitor.UNLOCK_ENTER_LAUNCHER_ANIMATION, 0);
                SnapshotWindowSettingsMonitor.this.mListener.onLauncherAnimEnable(SnapshotWindowSettingsMonitor.this.mLauncherAnimType != 0);
                return;
            }
            if (uri.equals(SnapshotWindowSettingsMonitor.this.settingsGetUriFor("finger_unlock_open", 0))) {
                SnapshotWindowSettingsMonitor.this.mFingerprintEnable = SnapshotWindowSettingsMonitor.this.settingsGetInt("finger_unlock_open", 0) != 0;
                return;
            }
            if (uri.equals(SnapshotWindowSettingsMonitor.this.settingsGetUriFor("face_unlock_keyguard_enabled", 1))) {
                SnapshotWindowSettingsMonitor.this.mFaceEnable = SnapshotWindowSettingsMonitor.this.settingsGetInt("face_unlock_keyguard_enabled", 1) != 0;
                return;
            }
            if (uri.equals(SnapshotWindowSettingsMonitor.this.settingsGetUriFor("finger_face_combine", 0))) {
                SnapshotWindowSettingsMonitor.this.mCombineEnable = SnapshotWindowSettingsMonitor.this.settingsGetInt("finger_face_combine", 0) != 0;
                return;
            }
            if (uri.equals(SnapshotWindowSettingsMonitor.this.settingsGetUriFor(SnapshotWindowSettingsMonitor.SETTING_START_APP_FROM_KEYGUARD, 0))) {
                SnapshotWindowSettingsMonitor.this.mKeyguardOpenAppAfterUnlock = SnapshotWindowSettingsMonitor.this.settingsGetInt(SnapshotWindowSettingsMonitor.SETTING_START_APP_FROM_KEYGUARD, 0) != 0;
                return;
            }
            if (uri.equals(SnapshotWindowSettingsMonitor.this.settingsGetUriFor("vivo_nightmode_used", 0)) || uri.equals(SnapshotWindowSettingsMonitor.this.settingsGetUriFor("vos_nightmode_state", 0))) {
                SnapshotWindowSettingsMonitor.this.mListener.onNightModeChanged(44);
                return;
            }
            if (uri.equals(SnapshotWindowSettingsMonitor.this.settingsGetUriFor(SnapshotWindowSettingsMonitor.SETTINGS_KEY_KEYGUARD_AOD, 1))) {
                boolean isKeygaurdAodOpen = SnapshotWindowSettingsMonitor.this.settingsGetInt(SnapshotWindowSettingsMonitor.SETTINGS_KEY_KEYGUARD_AOD, 1) == 2;
                if (isKeygaurdAodOpen != SnapshotWindowSettingsMonitor.this.mIsKeygaurdAodOpen) {
                    VSlog.d(SnapshotWindowSettingsMonitor.TAG, "isKeygaurdAodOpen set to:" + isKeygaurdAodOpen);
                    SnapshotWindowSettingsMonitor.this.mIsKeygaurdAodOpen = isKeygaurdAodOpen;
                    SnapshotWindowSettingsMonitor.this.mListener.onKeyguardAodChanged(SnapshotWindowSettingsMonitor.this.mIsKeygaurdAodOpen);
                    return;
                }
                return;
            }
            if (uri.equals(SnapshotWindowSettingsMonitor.this.settingsGetUriFor(SnapshotWindowSettingsMonitor.SETTING_REALTIME_BLUR_STATE, 0))) {
                SnapshotWindowSettingsMonitor.this.mRealTimeBlurEnable = SnapshotWindowSettingsMonitor.this.settingsGetInt(SnapshotWindowSettingsMonitor.SETTING_REALTIME_BLUR_STATE, 0) != 0;
            }
        }
    }

    private static void debug(String format, Object... args) {
        VSlog.d(TAG, String.format(format, args));
    }

    private static void info(String format, Object... args) {
        VSlog.i(TAG, String.format(format, args));
    }

    private static void warning(String format, Object... args) {
        VSlog.w(TAG, String.format(format, args));
    }
}
