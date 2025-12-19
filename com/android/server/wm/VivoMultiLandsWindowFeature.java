package com.android.server.wm;

import android.os.SystemProperties;
import android.util.FtDeviceInfo;

/* loaded from: classes.dex */
public abstract class VivoMultiLandsWindowFeature {
    public static boolean IS_VIVO_MULTILANDS_SUPPORT_CORNER_RADIUS = SystemProperties.getBoolean("persist.vivo.multilands_support_corner_radius", false);
    public static boolean IS_VIVO_DEVICE_FOLDING_CONFIG = SystemProperties.getBoolean("persist.vivo.device_folding_config", "foldable".equals(FtDeviceInfo.getDeviceType()));
}
