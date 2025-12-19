package com.vivo.services.game;

import android.os.SystemProperties;

/* loaded from: classes.dex */
public final class CommonConfig {
    public static final String MODEL;
    public static final String SOFTWARE_VERSION;
    private static final String VIVO_PRODUCT_MODEL = SystemProperties.get("ro.vivo.product.model", "unknown");
    private static final String VIVO_OEM_MODEL = SystemProperties.get("ro.vivo.oem.model", "unknown");

    static {
        String model = VIVO_PRODUCT_MODEL;
        if ("PD2339".equals(VIVO_PRODUCT_MODEL) && ("PD2339F".equals(VIVO_OEM_MODEL) || "PD2339G".equals(VIVO_OEM_MODEL) || "PD2339H".equals(VIVO_OEM_MODEL) || "PD2339I".equals(VIVO_OEM_MODEL))) {
            model = "PD2339F";
        }
        MODEL = model;
        SOFTWARE_VERSION = SystemProperties.get("ro.build.version.bbk", "unknown");
    }
}
