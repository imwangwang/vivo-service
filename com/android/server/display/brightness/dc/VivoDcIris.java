package com.android.server.display.brightness.dc;

import android.content.Context;
import android.os.PowerManager;
import com.android.server.display.brightness.VivoIrisBrightness;
import com.vivo.services.rms.ProcessList;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDcIris {
    static final String TAG = "VivoDcIris";
    private static volatile VivoDcIris mDcIris = null;
    private final Context mContext;
    private float mScreenBrightnessSettingDefault;
    private boolean mIsFeatureEnable = false;
    private final Object mLock = new Object();
    private int mCurrentUser = ProcessList.INVALID_ADJ;
    private boolean mPowerChange = false;
    private int mCurBrightness = -1;

    private VivoDcIris(Context context) {
        this.mScreenBrightnessSettingDefault = 0.39763778f;
        this.mContext = context;
        PowerManager pm = (PowerManager) context.getSystemService("power");
        if (pm != null) {
            this.mScreenBrightnessSettingDefault = pm.getBrightnessConstraint(2);
            VSlog.d(TAG, "mScreenBrightnessSettingDefault=" + this.mScreenBrightnessSettingDefault);
        }
    }

    public static synchronized VivoDcIris getInstance(Context context) {
        if (mDcIris == null) {
            mDcIris = new VivoDcIris(context);
        }
        return mDcIris;
    }

    public static synchronized VivoDcIris getExistInstance() {
        return mDcIris;
    }

    public void setUp(Context context) {
    }

    public void tearDown() {
        VSlog.d(TAG, "tearDown: currentUser=" + this.mCurrentUser);
        onDisable();
    }

    public void onSetUser(int userHandle) {
        VSlog.d(TAG, "onSetUser: userHandle=" + userHandle);
        this.mCurrentUser = userHandle;
    }

    public void onScreenOn() {
        synchronized (this.mLock) {
            this.mPowerChange = true;
        }
    }

    public void onScreenOff() {
        synchronized (this.mLock) {
            this.mPowerChange = true;
        }
    }

    public void setFeatureEnable(boolean isFeatureEnable) {
        synchronized (this.mLock) {
            this.mIsFeatureEnable = isFeatureEnable;
        }
    }

    public boolean isFeatureEnable() {
        boolean z;
        synchronized (this.mLock) {
            z = this.mIsFeatureEnable;
        }
        return z;
    }

    public void onBrightnessChanged(int brightness) {
        synchronized (this.mLock) {
            this.mCurBrightness = brightness;
        }
    }

    public void onEnable() {
        setFeatureEnable(true);
        if (VivoIrisBrightness.getExistInstance() != null) {
            VivoIrisBrightness.getExistInstance().setDcBrightnessState(true, this.mCurBrightness);
        }
    }

    public void onDisable() {
        setFeatureEnable(false);
        if (VivoIrisBrightness.getExistInstance() != null) {
            VivoIrisBrightness.getExistInstance().setDcBrightnessState(false, this.mCurBrightness);
        }
    }
}
