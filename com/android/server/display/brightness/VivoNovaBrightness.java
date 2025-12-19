package com.android.server.display.brightness;

import android.os.IBinder;
import java.util.concurrent.ConcurrentHashMap;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoNovaBrightness {
    private static final int BRIHT_MODE_RATIO = 200;
    public static final int NOVA_FLITER_BRIGHT = 1;
    public static final int NOVA_FLITER_CUSTOMIZE = 3;
    public static final int NOVA_FLITER_NORMAL = 0;
    public static final int NOVA_FLITER_OLD_MOVIE = 2;
    public static final int NOVA_FLITER_SOFT = 4;
    private static final String TAG = "VivoNovaBrightness";
    private static final ConcurrentHashMap<IBinder, INovaBrightnessCallback> mCallbackMap = new ConcurrentHashMap<>();
    private static volatile VivoNovaBrightness mVivoNovaBrightness = null;
    private float mBrightness;
    private INovaBrightnessNitCallback mNovaBrightnessNitCallback;
    private Object mLock = new Object();
    private int mNovaFliterMode = 0;

    public interface INovaBrightnessCallback {
        void onHdrLightBrightnessChanged(IBinder iBinder, float f);
    }

    public interface INovaBrightnessNitCallback {
        void onBrightnessNitChanged(int i, float f);
    }

    private void init() {
    }

    private VivoNovaBrightness() {
        init();
    }

    public static VivoNovaBrightness getInstance() {
        if (mVivoNovaBrightness == null) {
            synchronized (VivoNovaBrightness.class) {
                if (mVivoNovaBrightness == null) {
                    mVivoNovaBrightness = new VivoNovaBrightness();
                }
            }
        }
        return mVivoNovaBrightness;
    }

    public static VivoNovaBrightness getExistInstance() {
        return mVivoNovaBrightness;
    }

    public void onBrightnessNitChange(int displayId, float brightnessNit) {
        synchronized (this.mLock) {
            VSlog.d(TAG, "onBrightnessNitChange displayId = " + displayId + " , brightnessNit = " + brightnessNit);
            if (this.mNovaBrightnessNitCallback != null) {
                this.mNovaBrightnessNitCallback.onBrightnessNitChanged(displayId, brightnessNit);
            }
        }
    }

    public float getBrightness() {
        return this.mBrightness;
    }

    public void setBrightness(float brightness) {
        this.mBrightness = brightness;
    }

    public void setFliterMode(int mode) {
        this.mNovaFliterMode = mode;
    }

    public void updateBrightness(float brightnessRatio) {
        VSlog.d(TAG, "updateBrightness brightnessRatio = " + brightnessRatio);
        for (IBinder binder : mCallbackMap.keySet()) {
            INovaBrightnessCallback callback = mCallbackMap.get(binder);
            if (callback != null) {
                callback.onHdrLightBrightnessChanged(binder, brightnessRatio);
            }
        }
    }

    public void registerNovaBrightnessNitCallback(INovaBrightnessNitCallback callback) {
        this.mNovaBrightnessNitCallback = callback;
    }

    public void unregisterNovaBrightnessNitCallback() {
        this.mNovaBrightnessNitCallback = null;
    }

    public void registerNovaBrightnessCallback(IBinder binder, INovaBrightnessCallback callback) {
        mCallbackMap.put(binder, callback);
    }

    public void unregisterNovaBrightnessCallback(IBinder binder) {
        mCallbackMap.remove(binder);
    }
}
