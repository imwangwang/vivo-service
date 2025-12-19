package com.vivo.face.common.utils;

import android.os.Build;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class FaceLog {
    private static final String TAG_PREFIX = "BF/";
    private static final String VERIFY_SPEED_LOG_PREFIX = "face-speed: ";
    private static final Boolean BUILD_ENG = Boolean.valueOf(Build.TYPE.equals("eng"));
    private static final Boolean BUILD_DEBUG = Boolean.valueOf(Build.TYPE.equals("branddebug"));
    private static final boolean USE_TAG_PREFIX = SystemProperties.getBoolean("sys.vivo.face.use_tag_prefix", true);
    private static final boolean LOG_ON = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");

    private static boolean allowPrint() {
        return BUILD_ENG.booleanValue() || BUILD_DEBUG.booleanValue() || LOG_ON;
    }

    public static void v(String tag, String value) {
        if (allowPrint()) {
            VSlog.v(USE_TAG_PREFIX ? TAG_PREFIX + tag : tag, value);
        }
    }

    public static void d(String tag, String value) {
        if (allowPrint()) {
            VSlog.d(USE_TAG_PREFIX ? TAG_PREFIX + tag : tag, value);
        }
    }

    public static void i(String tag, String value) {
        if (allowPrint()) {
            VSlog.i(USE_TAG_PREFIX ? TAG_PREFIX + tag : tag, value);
        }
    }

    public static void speed(String tag, String value) {
        VSlog.i(USE_TAG_PREFIX ? TAG_PREFIX + tag : tag, value);
    }

    public static void e(String tag, String value) {
        VSlog.e(USE_TAG_PREFIX ? TAG_PREFIX + tag : tag, value);
    }

    public static void e(String tag, String value, Throwable tr) {
        VSlog.e(USE_TAG_PREFIX ? TAG_PREFIX + tag : tag, value, tr);
    }

    public static void w(String tag, String value) {
        VSlog.w(USE_TAG_PREFIX ? TAG_PREFIX + tag : tag, value);
    }

    public static void w(String tag, String value, Throwable tr) {
        VSlog.w(USE_TAG_PREFIX ? TAG_PREFIX + tag : tag, value, tr);
    }
}
