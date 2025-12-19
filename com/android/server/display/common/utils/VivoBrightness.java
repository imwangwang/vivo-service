package com.android.server.display.common.utils;

import com.android.server.display.common.callback.IBrightnessCallback;
import com.android.server.display.common.callback.IPeakStateCallback;
import com.android.server.display.common.config.LcmProperty;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBrightness {
    static final String TAG = "VivoBrightness";
    private Object mBrightnessLock = new Object();
    private static volatile VivoBrightness mVivoBrightness = null;
    private static final ArrayList<IBrightnessCallback> mBrightnessListeners = new ArrayList<>();
    private static final ArrayList<IPeakStateCallback> mPeakStateListeners = new ArrayList<>();
    private static final HashMap<Integer, Integer> mDisplayLastBrightnessMap = new HashMap<>();
    private static final HashMap<Integer, Double> mDisplayLastBrightnessNitMap = new HashMap<>();
    private static final boolean DEBUG = LcmProperty.getBoolean(LcmProperty.BRIGHTNESS_DEBUG, false);

    private VivoBrightness() {
    }

    public static VivoBrightness getInstance() {
        VivoBrightness vivoBrightness;
        synchronized (VivoBrightness.class) {
            if (mVivoBrightness == null) {
                mVivoBrightness = new VivoBrightness();
            }
            vivoBrightness = mVivoBrightness;
        }
        return vivoBrightness;
    }

    public static void onBrightnessChanged(int display, int brightness) {
        synchronized (mBrightnessListeners) {
            for (int i = mBrightnessListeners.size() - 1; i >= 0; i--) {
                IBrightnessCallback listener = mBrightnessListeners.get(i);
                listener.onBrightnessChanged(display, brightness);
            }
            mDisplayLastBrightnessMap.put(Integer.valueOf(display), Integer.valueOf(brightness));
        }
        if (DEBUG) {
            VSlog.d(TAG, "notify brightness event: " + brightness);
        }
    }

    public static void onBrightnessNitChanged(int display, double brightnessNit) {
        synchronized (mBrightnessListeners) {
            for (int i = mBrightnessListeners.size() - 1; i >= 0; i--) {
                IBrightnessCallback listener = mBrightnessListeners.get(i);
                listener.onBrightnessNitChanged(display, brightnessNit);
            }
            mDisplayLastBrightnessNitMap.put(Integer.valueOf(display), Double.valueOf(brightnessNit));
        }
        if (DEBUG) {
            VSlog.d(TAG, "notify brightness nit event: " + brightnessNit + " nit");
        }
    }

    public static void onPeakStateChanged(int display, int peakState) {
        synchronized (mPeakStateListeners) {
            for (int i = mPeakStateListeners.size() - 1; i >= 0; i--) {
                IPeakStateCallback listener = mPeakStateListeners.get(i);
                listener.onPeakStateChanged(display, peakState);
            }
        }
        VSlog.d(TAG, "notify peak event: " + peakState);
    }

    public static void registerBrightnessListener(IBrightnessCallback listener) {
        registerBrightnessListener(listener, false);
    }

    public static void registerBrightnessListener(IBrightnessCallback listener, boolean needSyncBrightness) {
        synchronized (mBrightnessListeners) {
            if (!mBrightnessListeners.contains(listener)) {
                mBrightnessListeners.add(listener);
                VSlog.d(TAG, "registerBrightnessListener:  " + listener);
            }
            if (needSyncBrightness) {
                if (!mDisplayLastBrightnessMap.isEmpty()) {
                    for (Map.Entry<Integer, Integer> entry : mDisplayLastBrightnessMap.entrySet()) {
                        Integer displayId = entry.getKey();
                        Integer brightness = entry.getValue();
                        listener.onBrightnessChanged(displayId.intValue(), brightness.intValue());
                    }
                }
                if (!mDisplayLastBrightnessNitMap.isEmpty()) {
                    for (Map.Entry<Integer, Double> entry2 : mDisplayLastBrightnessNitMap.entrySet()) {
                        Integer displayId2 = entry2.getKey();
                        Double brightnessNit = entry2.getValue();
                        listener.onBrightnessNitChanged(displayId2.intValue(), brightnessNit.doubleValue());
                    }
                }
            }
        }
    }

    public static void unregisterBrightnessListener(IBrightnessCallback listener) {
        synchronized (mBrightnessListeners) {
            if (mBrightnessListeners.contains(listener)) {
                mBrightnessListeners.remove(listener);
                VSlog.d(TAG, "unregisterBrightnessListener:  " + listener);
            }
        }
    }

    public static void registerPeakStateListener(IPeakStateCallback listener) {
        synchronized (mPeakStateListeners) {
            if (!mPeakStateListeners.contains(listener)) {
                mPeakStateListeners.add(listener);
                VSlog.d(TAG, "registerPeakStateListener:  " + listener);
            }
        }
    }

    public static void unregisterPeakStateListener(IPeakStateCallback listener) {
        synchronized (mPeakStateListeners) {
            if (mPeakStateListeners.contains(listener)) {
                mPeakStateListeners.remove(listener);
                VSlog.d(TAG, "unregisterPeakStateListener:  " + listener);
            }
        }
    }
}
