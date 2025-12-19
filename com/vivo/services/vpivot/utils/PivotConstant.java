package com.vivo.services.vpivot.utils;

import android.os.Build;
import android.os.SystemProperties;
import android.system.ErrnoException;
import android.system.Os;
import android.text.TextUtils;
import com.android.server.display.common.config.LcmProperty;
import com.vivo.common.utils.VLog;
import com.vivo.services.qos.util.systemprop.ISystemPropKey;
import com.vivo.services.vpivot.plugins.PivotZcache;

/* loaded from: classes.dex */
public class PivotConstant {
    public static final String BBK_LAUNCHER_NAME = "com.bbk.launcher2";
    public static final String BBK_LAUNCHER_NAME_FOREIGN = "com.android.launcher3";
    public static final String[] BENCH_APP_LIST;
    public static boolean DEBUG = false;
    public static final int IOCTL_SCENE_APP_COLD_START = 7;
    public static final int IOCTL_SCENE_APP_HOT_START = 8;
    public static final int IOCTL_SCENE_APP_START = 9;
    public static final int IOCTL_SCENE_CAMERA_CLOSE = 4;
    public static final int IOCTL_SCENE_CAMERA_OPEN = 3;
    public static final int IOCTL_SCENE_COMMON_APP_QUIT = 6;
    public static final int IOCTL_SCENE_IN_LUANCHER = 1;
    public static final int IOCTL_SCENE_SYSTEM_CAMERA_CLOSE = 5;
    public static final int IOCTL_SCENE_SYSTEM_CAMERA_OPEN = 2;
    public static final boolean IS_FLIP_DEVICE;
    public static final boolean IS_FOLD_SCREEN_DEVICE;
    public static final boolean IS_TABLET;
    public static final String[] MEDIA_MALLOPT_PD_NAME;
    public static final boolean OVERSEAS;
    public static final short PIVOT_ACTIVITY_CHANGE = 4;
    public static final short PIVOT_BACKKEY = 2;
    public static final short PIVOT_HOMEKEY = 1;
    public static final short PIVOT_POWERKEY = 3;
    public static final short PIVOT_SCREEN_CHANGE = 5;
    public static final short PIVOT_THP_POOL = 7;
    public static final short PIVOT_VMET = 6;
    public static final String PKG_AI_COPILOT = "com.vivo.ai.copilot";
    public static final String PKG_CAMERA = "com.android.camera";
    public static final String PKG_DOUYIN = "com.ss.android.ugc.aweme";
    public static final String PKG_IQIYI = "com.qiyi.video";
    public static final String PKG_KING_HONOR = "com.tencent.tmgp.sgame";
    public static final String PKG_PERMISSION = "com.android.permissioncontroller";
    public static final String PKG_QQ_LIVE = "com.tencent.qqlive";
    public static final String PKG_TAOBAO = "com.taobao.taobao";
    public static final String PKG_WECHAT = "com.tencent.mm";
    public static final String PKG_WEIBO = "com.sina.weibo";
    public static final String PLATFORM;
    public static final int STATE_DISABLE = 0;
    public static final int STATE_ENABLE = 1;
    private static final String TAG = "PivotConstant";
    private static final String VMET_V2_PATH = "/proc/thppool/all_thppools";
    public static final String[] ZRAM_NOT_SUPPORTED_SOC;
    private static int mSupportVmetV2;
    private static int mSupportZcacheV2;
    public static final int mUseVmet;

    static {
        DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes") || Build.TYPE.equals("eng");
        IS_FOLD_SCREEN_DEVICE = "foldable".equals(SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, ""));
        IS_TABLET = "tablet".equals(SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, ""));
        IS_FLIP_DEVICE = "flip".equals(SystemProperties.get(LcmProperty.VIVO_DEVICE_TYPE, ""));
        mUseVmet = SystemProperties.getInt("ro.vivo.support.thp_pool", 0);
        PLATFORM = SystemProperties.get(ISystemPropKey.PRODUCT_PLATFORM);
        OVERSEAS = SystemProperties.get(ISystemPropKey.VERSION_OVERSEA, LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
        ZRAM_NOT_SUPPORTED_SOC = new String[]{"SM8450"};
        BENCH_APP_LIST = new String[]{"com.antutu", "com.primatelabs.geekbench"};
        MEDIA_MALLOPT_PD_NAME = new String[]{"PD2312"};
        mSupportZcacheV2 = -1;
        mSupportVmetV2 = -1;
    }

    public static boolean isLauncher(String pkg) {
        return TextUtils.equals(pkg, "com.bbk.launcher2") || TextUtils.equals(pkg, "com.android.launcher3");
    }

    public static boolean isSupportZcacheV2() throws ErrnoException {
        if (mSupportZcacheV2 == -1) {
            try {
                Os.stat(PivotZcache.ZCACHE_DEV_PATH);
                mSupportZcacheV2 = 1;
            } catch (Exception e) {
                mSupportZcacheV2 = 0;
                VLog.e(TAG, "mSupprtZcacheV2, err = ", e);
            }
        }
        if (DEBUG) {
            VLog.d(TAG, "mSupprtZcacheV2=" + mSupportZcacheV2);
        }
        return mSupportZcacheV2 == 1;
    }

    public static boolean isSupportVmetV2() throws ErrnoException {
        if (mSupportVmetV2 == -1) {
            try {
                Os.stat(VMET_V2_PATH);
                mSupportVmetV2 = 1;
            } catch (Exception e) {
                mSupportVmetV2 = 0;
                VLog.e(TAG, "mSupportVmetV2, err = ", e);
            }
        }
        if (DEBUG) {
            VLog.d(TAG, "mSupportVmetV2=" + mSupportVmetV2);
        }
        return mSupportVmetV2 == 1;
    }
}
