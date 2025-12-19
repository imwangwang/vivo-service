package com.android.server.biometrics.sensors.fingerprint;

import android.content.Context;
import android.os.SystemProperties;
import android.os.Vibrator;
import android.provider.Settings;
import com.vivo.common.utils.VLog;
import com.vivo.fingerprint.FingerprintHelper;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorService;
import java.lang.reflect.Method;

/* loaded from: classes.dex */
public class LinearVibrate {
    private static final String HAPTIC_FEEDBACK_ENABLED = "haptic_feedback_enabled";
    private static final String LINEAR_VIBRATE = SystemProperties.get(Vivo4DGameVibratorService.PROP_DEVICE_SUPPORT_GAME_EFFECT, "0");
    private static final String TAG = "LinearVibrate";
    private static final int VIBRATE_ERROR_EFFECT_PRO = 54;
    private static final int VIBRATE_SUCCESS_EFFECT_PRO = 56;
    private boolean isFingerprintUi;
    private boolean isLinearVibrate = "1".equals(LINEAR_VIBRATE);
    private boolean isSystemOwner;
    private Context mContext;

    public LinearVibrate(Context context, String owner, boolean systemOwner) {
        this.mContext = context;
        this.isFingerprintUi = "com.vivo.fingerprintui".equals(owner);
        this.isSystemOwner = systemOwner;
    }

    private boolean linearVibrateEnable() {
        return this.isLinearVibrate && Settings.System.getInt(this.mContext.getContentResolver(), HAPTIC_FEEDBACK_ENABLED, 0) != 0;
    }

    public boolean vibrateAuthFailed() throws NoSuchMethodException, SecurityException {
        if (!this.isLinearVibrate || this.isFingerprintUi) {
            return this.isFingerprintUi || (this.isSystemOwner && !FingerprintHelper.isUnderDisplayFingerprintSensor(this.mContext));
        }
        if (Settings.System.getInt(this.mContext.getContentResolver(), HAPTIC_FEEDBACK_ENABLED, 0) != 0) {
            vibratePro(54);
        }
        return true;
    }

    public boolean vibrateAuthSuccess() throws NoSuchMethodException, SecurityException {
        if (linearVibrateEnable() && !this.isFingerprintUi) {
            vibratePro(56);
            return true;
        }
        return this.isSystemOwner;
    }

    public final void vibratePro(int effectId) throws NoSuchMethodException, SecurityException {
        Vibrator vibrator = (Vibrator) this.mContext.getSystemService(Vibrator.class);
        try {
            Class clazz = vibrator.getClass();
            Method method = clazz.getDeclaredMethod("vibratorPro", Integer.TYPE, Long.TYPE, Integer.TYPE);
            if (method != null) {
                long playMillis = ((Long) method.invoke(vibrator, Integer.valueOf(effectId), -1, -1)).longValue();
                VLog.i(TAG, "vibratorPro effect will play millis: " + playMillis);
            }
        } catch (Exception e) {
            VLog.e(TAG, "Exception:" + e);
        }
    }
}
