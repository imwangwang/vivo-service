package com.android.server.display.sensor.nit.animate;

import android.os.Build;
import android.os.SystemProperties;
import android.util.FtDeviceInfo;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.sensor.brightness.dimming.DimmingConfig;
import com.vivo.sensor.brightness.info.BrightnessInfo;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;

/* loaded from: classes.dex */
public class Common {
    public static final float BRIGHTNESSADDITION = 100000.0f;
    public static boolean DEBUG = false;
    private static final boolean IS_ENG;
    private static final boolean IS_LOG_CTRL_OPEN;
    private static final String KEY_VIVO_LOG_CTRL = "persist.sys.log.ctrl";
    public static final long TIME_THRESH = 30;
    private static float highLevelNitFloat;
    public static final boolean isFlipPhone;
    private static float lowLevelNitFloat;
    private static boolean needSwitchFlag;

    static {
        boolean z = false;
        IS_ENG = Build.TYPE.equals("eng") || Build.TYPE.equals("branddebug");
        IS_LOG_CTRL_OPEN = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
        DEBUG = IS_LOG_CTRL_OPEN || IS_ENG;
        isFlipPhone = "flip".equals(FtDeviceInfo.getDeviceType());
        lowLevelNitFloat = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(DimmingConfig.getLowLevelFlag()));
        highLevelNitFloat = SensorConfig.nit2NitFloat(SensorConfig.lcm2nit(DimmingConfig.getHighLevelFlag()));
        if (DimmingConfig.getLowLevelFlag() != 1 && DimmingConfig.getLowLevelFlag() != -1) {
            z = true;
        }
        needSwitchFlag = z;
    }

    public static float getAnimateNit(String tag, float animatedValue, float targetValue, float step, boolean updateBrightness) {
        float animatedValue2;
        if (BrightnessInfo.getSensorLogDebug() == 1) {
            SElog.d(tag, "getAnimateNit animatedValue = " + animatedValue + " targetValue = " + targetValue + " step = " + step);
        }
        if (step <= 0.0f) {
            step = 1.0E-5f;
        }
        if (targetValue >= animatedValue) {
            animatedValue2 = Math.min(targetValue, animatedValue + step);
        } else {
            animatedValue2 = Math.max(targetValue, animatedValue - step);
        }
        if (needSwitchFlag && updateBrightness && animatedValue <= lowLevelNitFloat && animatedValue2 >= highLevelNitFloat) {
            animatedValue2 = highLevelNitFloat;
        } else if (needSwitchFlag && updateBrightness && animatedValue >= highLevelNitFloat && animatedValue2 <= lowLevelNitFloat) {
            animatedValue2 = lowLevelNitFloat;
        }
        if (BrightnessInfo.getSensorLogDebug() == 1) {
            SElog.d(tag, "getAnimateNit after animatedValue = " + animatedValue2 + " step = " + step);
        }
        return animatedValue2;
    }

    public static float getFinalStep(int initDisplayRefreshRate, float step) {
        return ((initDisplayRefreshRate * 1.0f) / BrightnessInfo.getDisplayRefreshRate()) * step;
    }

    public static void notifyLogSwitch(boolean logSwitch) {
        DEBUG = IS_LOG_CTRL_OPEN || IS_ENG || logSwitch;
    }
}
