package com.vivo.services.vivolight;

import android.os.ServiceManager;
import java.util.ArrayList;
import java.util.List;
import vendor.vivo.hardware.vlight.IVlight;
import vendor.vivo.hardware.vlight.VlightInfo;
import vendor.vivo.hardware.vlight.VlightMultiState;
import vendor.vivo.hardware.vlight.VlightSingle;
import vendor.vivo.hardware.vlight.VlightState;
import vivo.app.vivolight.LightSingle;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DualLightHalWrapper {
    private static final String TAG = "DynamicLight-native";
    private static IVlight sRingHalInstance = null;

    private static IVlight getRingLightHalService() {
        if (sRingHalInstance == null) {
            synchronized (DualLightHalWrapper.class) {
                if (sRingHalInstance == null) {
                    try {
                        sRingHalInstance = IVlight.Stub.asInterface(ServiceManager.waitForService("vendor.vivo.hardware.vlight.IVlight/default"));
                        if (sRingHalInstance != null) {
                            sRingHalInstance.hasLight();
                        }
                    } catch (Exception e) {
                        sRingHalInstance = null;
                        e.printStackTrace();
                    }
                }
            }
        }
        return sRingHalInstance;
    }

    private static void clearSRingHalInstance() {
        synchronized (DualLightHalWrapper.class) {
            sRingHalInstance = null;
        }
    }

    private static IVlight reconnectLightHalService() {
        VSlog.d(TAG, "Reconnect to hal");
        synchronized (DualLightHalWrapper.class) {
            try {
                sRingHalInstance = IVlight.Stub.asInterface(ServiceManager.waitForService("vendor.vivo.hardware.vlight.IVlight/default"));
            } catch (Exception e) {
                sRingHalInstance = null;
                e.printStackTrace();
            }
        }
        return sRingHalInstance;
    }

    public static VlightMultiState createVlightMultiStateForDynamic(byte mode, List<LightSingle> leds, boolean colorMoveFlag, int duration_ms, int brightness, int fallback) {
        VlightMultiState state = new VlightMultiState();
        state.mode = mode;
        List<VlightSingle> list = new ArrayList<>();
        for (int i = 0; i < leds.size(); i++) {
            LightSingle e = leds.get(i);
            VlightSingle v = new VlightSingle();
            v.idx = e.getIdx();
            v.color = e.getColor();
            int[] stages = e.getStages();
            v.riseTime = stages[0];
            v.onTime = stages[1];
            v.fallTime = stages[2];
            v.offTime = stages[3];
            v.relativeTime = e.getRelativeTime();
            list.add(v);
        }
        state.leds = list;
        state.colorMoveFlag = colorMoveFlag;
        state.duration_ms = duration_ms;
        state.brightness = brightness;
        state.fallback = fallback;
        return state;
    }

    public static int setLightEffect(VlightMultiState state) {
        VSlog.d(TAG, "Native setLightEffect params");
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return -1;
        }
        try {
            return temp.setMutiLightEffect(state);
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return -1;
        }
    }

    public static VlightState createVlightState(byte mode, int color, int[] data, int duration_ms, int brightness, int fallback) {
        if (data == null || data.length != 4) {
            VSlog.e(TAG, "Params data must be 4");
            return null;
        }
        VlightState state = new VlightState();
        state.mode = mode;
        state.color = color;
        state.riseTime = data[0];
        state.onHoldTime = data[1];
        state.fallTime = data[2];
        state.offHoldTime = data[3];
        state.duration_ms = duration_ms;
        state.brightness = brightness;
        state.fallback = fallback;
        return state;
    }

    public static VlightState createConstantVlightState(byte mode, int color, int duration_ms, int brightness, int fallback) {
        VlightState state = new VlightState();
        state.mode = mode;
        state.color = color;
        state.duration_ms = duration_ms;
        state.brightness = brightness;
        state.fallback = fallback;
        return state;
    }

    public static int setLightEffect(VlightState state) {
        VSlog.d(TAG, "Native setLightEffect params");
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return -1;
        }
        try {
            return temp.setLightEffect(state);
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return -1;
        }
    }

    public static int setLightEffectAndTime(int id, int brightness, int duration) {
        VSlog.d(TAG, "Native setLightEffect duration");
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return -1;
        }
        try {
            return temp.setLightEffectAndTime(id, brightness, duration);
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return -1;
        }
    }

    public static int setLightEffectAndCycle(int id, int brightness, int repeat) {
        VSlog.d(TAG, "Native setLightEffect repeat");
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return -1;
        }
        try {
            return temp.setLightEffectAndCycle(id, brightness, repeat);
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return -1;
        }
    }

    public static int setColorLightEffectAndTime(int id, int brightness, int[] colors, int duration) {
        VSlog.d(TAG, "Native setLightEffect duration");
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return -1;
        }
        try {
            return temp.setColorLightEffectAndTime(id, brightness, colors, duration);
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return -1;
        }
    }

    public static int setColorLightEffectAndCycle(int id, int brightness, int[] colors, int repeat) {
        VSlog.d(TAG, "Native setLightEffect repeat");
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return -1;
        }
        try {
            return temp.setColorLightEffectAndCycle(id, brightness, colors, repeat);
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return -1;
        }
    }

    public static int setBrightness(int value) {
        VSlog.d(TAG, "Native setBrightness value = " + value);
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return -1;
        }
        try {
            return temp.setBrightness(value);
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return -1;
        }
    }

    public static void stopLight() {
        VSlog.d(TAG, "Native stop light");
        IVlight temp = getRingLightHalService();
        if (temp != null) {
            try {
                temp.stopLight();
            } catch (Exception e) {
                e.printStackTrace();
                reconnectLightHalService();
            }
        }
    }

    public static int hasLight() {
        VSlog.d(TAG, "Native hasLight");
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return -1;
        }
        try {
            return temp.hasLight();
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return -1;
        }
    }

    public static int getLightEffectPeriod(int lightType) {
        VSlog.d(TAG, "Native getLightEffectPeriod: " + lightType);
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return -1;
        }
        try {
            return temp.getEffectPeriod(lightType);
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return -1;
        }
    }

    public static VlightInfo getlight() {
        VSlog.d(TAG, "Native getlight");
        IVlight temp = getRingLightHalService();
        if (temp == null) {
            return null;
        }
        try {
            return temp.getlight();
        } catch (Exception e) {
            e.printStackTrace();
            clearSRingHalInstance();
            return null;
        }
    }
}
