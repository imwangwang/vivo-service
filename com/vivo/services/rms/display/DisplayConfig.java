package com.vivo.services.rms.display;

/* loaded from: classes.dex */
public class DisplayConfig {
    public static final int BIT_AUTO_MODE_10HZ = 1;
    public static final int BIT_AUTO_MODE_10HZ_BRIGHTNESS = 20;
    public static final int BIT_AUTO_MODE_1HZ = 2;
    public static final int BIT_AUTO_MODE_1HZ_BRIGHTNESS = 232;
    public static final int BIT_FIXE_FPS_120HZ = 64;
    public static final int BIT_FIXE_FPS_60HZ = 8;
    public static final int BIT_FIXE_FPS_90HZ = 32;
    public static final int BIT_FIXE_FPS_DEFAULT = 0;
    public static final int CONFIG_BITS_MASK = 255;
    public static final int CONFIG_BITS_SHIFT = 8;
    public static final int DISPLAY_MODE_IC = 3;
    public static final int DISPLAY_MODE_PULSE = 4;
    public static final int DISPLAY_MODE_TRANSMISSION = 5;
    private static final int RESOLUTION_VALUE_MASK = 65535;
    private static final int RESOLUTION_VALUE_SHIFT = 16;
    public final int configBits;
    public final int configGroup;
    public final int fps;
    public final int id;
    public boolean isPrivate;
    public final int resolution;

    public DisplayConfig(int idx, int group, float vsyncRate, int w, int h) {
        group = group == -1 ? 0 : group;
        this.id = idx;
        this.configGroup = group;
        this.configBits = group >> 8;
        this.resolution = toResolution(w, h);
        this.fps = GlobalConfigs.convertFps(vsyncRate);
        this.isPrivate = GlobalConfigs.isPrivateFps(this.fps);
    }

    public int getWidth() {
        return toWidth(this.resolution);
    }

    public int getHeight() {
        return toHeight(this.resolution);
    }

    public boolean isCompatible(DisplayConfig config) {
        return this.fps == config.fps && this.resolution == config.resolution && (config.configBits == 0 || this.configBits == config.configBits);
    }

    public static int toWidth(int resolution) {
        return resolution >> 16;
    }

    public static int toHeight(int resolution) {
        return 65535 & resolution;
    }

    public static int toResolution(int w, int h) {
        return (w << 16) | h;
    }

    public String toString() {
        return "{id=" + this.id + ", group=" + this.configGroup + ", bits=" + String.format("0x%x", Integer.valueOf(this.configBits)) + ", fps=" + this.fps + ", width=" + getWidth() + ", height=" + getHeight() + ", private=" + this.isPrivate + "}";
    }
}
