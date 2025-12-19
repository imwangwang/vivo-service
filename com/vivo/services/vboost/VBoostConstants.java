package com.vivo.services.vboost;

import com.vivo.services.vboost.utils.DeviceUtils;

/* loaded from: classes.dex */
public class VBoostConstants {
    public static final int API_ID_REGISTER_PERMISSION = 1;
    public static final String AR_ROKID_PKGNAME = "com.rokid.master.phone";
    public static final int BRIDGE_ID_MAX = 3999;
    public static final int BRIDGE_ID_MIN = 3000;
    public static final String BUNDLE_KEY_APP_VERSION = "appVersion";
    public static final String BUNDLE_KEY_BEGIN = "begin";
    public static final String BUNDLE_KEY_BRIDGE_ID = "bridgeId";
    public static final String BUNDLE_KEY_IS_WILL = "isWill";
    public static final String BUNDLE_KEY_PID = "pid";
    public static final String BUNDLE_KEY_PKG_NAME = "pkgName";
    public static final String BUNDLE_KEY_SDK_VERSION = "sdkVersion";
    public static final String BUNDLE_KEY_WILL = "will";
    public static final boolean DEBUG = DeviceUtils.canVBoostDebug();
    public static final int EVENT_ID_MAX = 2999;
    public static final int EVENT_ID_MIN = 2000;
    public static final int FUNCTION_ID_MAX = 999;
    public static final int FUNCTION_ID_MIN = 100;
    public static final String KERNEL_SUPPORT_V_BOOST_PATH = "/sys/rsc/svp/support_vboostsdk";
    public static final int SCENE_ID_MAX = 1999;
    public static final int SCENE_ID_MIN = 1000;
    public static final int SDK_REQUEST_FAILED = -2;
    public static final int SDK_REQUEST_UN_SUPPORT = -1;
    public static final String TAG = "VBoost";
}
