package com.vivo.services.aod;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/* loaded from: classes.dex */
public interface Constants {

    @Retention(RetentionPolicy.SOURCE)
    public @interface AOD {
        public static final String CRASH_NODE = "/sys/module/aod_dev/parameters/aod_crash";
        public static final String DEVICE_NODE = "/dev/aod";
        public static final String DURATION_NODE = "/sys/module/aod_dev/parameters/aod_duration";
        public static final String ENABLE_NODE = "/sys/module/aod_dev/parameters/global_enable_adsp_aod";
        public static final String STATE_MATCH = "DEVPATH=/aod_uevent";
        public static final String VERSION_NODE = "/sys/module/aod_dev/parameters/adsp_aod_version";
    }

    @Retention(RetentionPolicy.SOURCE)
    public @interface BitmapInfo {
        public static final String HEIGHT = "height";
        public static final String LEFT = "left";
        public static final String NAME = "name";
        public static final String OPAQUE = "opaque";
        public static final String TOP = "top";
        public static final String WIDTH = "width";
    }

    @Retention(RetentionPolicy.SOURCE)
    public @interface Metadata {
        public static final String CRASH_NODE = "crash";
        public static final String DURATION_NODE = "duration";
        public static final String ENABLED = "enabled";
        public static final String VERSION = "version";
    }

    @Retention(RetentionPolicy.SOURCE)
    public @interface Property {
        public static final String CACHE_BMP = "persist.vivo.adsp.aod.cache_bmp";
        public static final String DEBUG = "persist.vivo.adsp.aod.debug";
        public static final String ENABLED = "persist.vivo.adsp.aod.enabled";
    }
}
