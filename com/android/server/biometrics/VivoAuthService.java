package com.android.server.biometrics;

import android.content.Context;
import android.hardware.biometrics.ComponentInfoInternal;
import android.hardware.fingerprint.FingerprintSensorPropertiesInternal;
import com.android.server.biometrics.sensors.fingerprint.PropertiesCreator;
import java.util.List;

/* loaded from: classes.dex */
public final class VivoAuthService implements IVivoAuthService {
    private static final String TAG = "VivoAuthService";
    private AuthService mAuthService;
    private Context mContext;

    public VivoAuthService(Context context, AuthService authService) {
        this.mContext = context;
        this.mAuthService = authService;
    }

    public FingerprintSensorPropertiesInternal createSensorPropertiesInternal(int sensorId, int strength, int maxEnrollmentsPerUser, List<ComponentInfoInternal> componentInfo, int sensorType, boolean resetLockoutRequiresHardwareAuthToken) {
        PropertiesCreator creator = new PropertiesCreator(this.mContext);
        return creator.create(sensorId, strength, maxEnrollmentsPerUser, componentInfo, sensorType, resetLockoutRequiresHardwareAuthToken);
    }
}
