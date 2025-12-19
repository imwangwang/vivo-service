package com.android.server.multilandswin.config;

/* loaded from: classes.dex */
public class VivoMultiLandsBaseConfig {
    public static final int CONFIG_TYPE_APP = 2;
    public static final int CONFIG_TYPE_BASE = 0;
    public static final int CONFIG_TYPE_LOCAL = 1;
    public static final String DEVICE_TYPE_FOLD = "FOLD";
    public static final String DEVICE_TYPE_TABLE = "PAD";
    boolean enable;
    boolean isDoubleResume;
    boolean isDraggable;
    boolean isNeedRelaunch;
    boolean isScaleEnable;
    int mode;
    private String packageName;
    boolean videoAutoFullScreen;

    public VivoMultiLandsBaseConfig(String packageName, boolean enable, int mode, boolean videoFullscreen, boolean isDraggable, boolean isNeedRelaunch, boolean isDoubleResume, boolean isScaleEnable) {
        this.mode = -1;
        this.isDraggable = false;
        this.videoAutoFullScreen = true;
        this.packageName = packageName;
        this.enable = enable;
        this.mode = mode;
        this.videoAutoFullScreen = videoFullscreen;
        this.isDraggable = isDraggable;
        this.isNeedRelaunch = isNeedRelaunch;
        this.isDoubleResume = isDoubleResume;
        this.isScaleEnable = isScaleEnable;
    }

    public VivoMultiLandsBaseConfig(VivoMultiLandsBaseConfig config) {
        this.mode = -1;
        this.isDraggable = false;
        this.videoAutoFullScreen = true;
        this.packageName = config.packageName;
        this.enable = config.enable;
        this.mode = config.mode;
        this.videoAutoFullScreen = config.videoAutoFullScreen;
        this.isDraggable = config.isDraggable;
        this.isNeedRelaunch = config.isNeedRelaunch;
        this.isDoubleResume = config.isDoubleResume;
    }

    public int getType() {
        return 0;
    }

    public String getPackageName() {
        return this.packageName;
    }

    public void setEnable(boolean enable) {
        this.enable = enable;
    }

    public boolean isEnable() {
        return this.enable;
    }

    public int getMode() {
        return this.mode;
    }

    public boolean isVideoAutoFullscreen() {
        return this.videoAutoFullScreen;
    }

    public boolean isDraggable() {
        return this.isDraggable;
    }

    public boolean isScaled() {
        return this.isScaleEnable;
    }

    public boolean isNeedRelaunch() {
        return this.isNeedRelaunch;
    }

    public boolean isDoubleResume() {
        return this.isDoubleResume;
    }

    public String toString() {
        return "packageName=" + this.packageName + ", enable=" + this.enable + ", mode=" + this.mode + ", isScaled=" + this.isScaleEnable + ", videoAutoFullScreen=" + this.videoAutoFullScreen + ", isDraggable=" + this.isDraggable + ", isNeedRelaunch=" + this.isNeedRelaunch + ", isDoubleResume=" + this.isDoubleResume;
    }
}
