package com.android.server.wm;

import android.content.Context;
import android.graphics.Rect;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.FtFeature;
import com.vivo.common.VivoCollectData;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;
import java.util.UUID;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class VCD_FF_1 {
    private static final String EVENT_ID_ABOVE_ONE_MINI_WINDOW = "F339|10025";
    private static final String EVENT_ID_FREEFORM_CLOSE_BUTTON_CLICKED = "F339|10007";
    private static final String EVENT_ID_FREEFORM_CLOSE_BUTTON_CLICKED_COMBINE = "F339|10012";
    private static final String EVENT_ID_FREEFORM_DRAG_TO_MOVE = "F339|10006";
    private static final String EVENT_ID_FREEFORM_DRAG_TO_MOVE_COMBINE = "F339|10013";
    private static final String EVENT_ID_FREEFORM_DRAG_TO_RESIZE = "F339|10027";
    private static final String EVENT_ID_FREEFORM_FLIP_BUTTON_CLICKED = "F339|10010";
    private static final String EVENT_ID_FREEFORM_INDICATOR_CLICK = "F339|10028";
    private static final String EVENT_ID_FREEFORM_MAXIMIZE_BUTTON_CLICKED = "F339|10004";
    private static final String EVENT_ID_FREEFORM_MAXIMIZE_DAMP_ANIMATION = "F339|10021";
    private static final String EVENT_ID_FREEFORM_MAXIMIZE_SCREEN_ANIMATION = "F339|10022";
    private static final String EVENT_ID_FREEFORM_MINI_CLICK_TO_NORMAL = "F339|10023";
    private static final String EVENT_ID_FREEFORM_RESIZE_TO_MAXIMIZE = "F339|10014";
    private static final String EVENT_ID_FREEFORM_RESIZE_TO_MINIMIZE = "F339|10019";
    private static final String EVENT_ID_FREEFORM_SHARE = "F339|10026";
    private static final String EVENT_ID_FREEFORM_STATE_CHANGE = "F339|10020";
    private static final String EVENT_ID_FREEFORM_STATE_CHANGE_TIP = "F339|10024";
    private static final String EVENT_ID_FREEFORM_TO_FULLSCREEN = "F339|10011";
    private static final String EVENT_ID_GAME_PIP_CLOSE_BUTTON_CLICKED = "F339|10008";
    private static final String EVENT_ID_GAME_PIP_DRAG_TO_MOVE = "F339|10005";
    private static final String EVENT_ID_GAME_PIP_FLIP_BUTTON_CLICKED = "F339|10009";
    private static final String EVENT_ID_GAME_PIP_MAXIMIZE_BUTTON_CLICKED = "F339|10003";
    private static final String EVENT_ID_MULTIWINDOW = "1072";
    public static final String KEY_AFTER_SIZE = "after_size";
    public static final String KEY_AFTER_TYPE = "after_type";
    public static final String KEY_BACKGROUND_PACKAGE_NAME = "setting_pkgname";
    public static final String KEY_BEFORE_SIZE = "before_size";
    public static final String KEY_BEFORE_TYPE = "before_type";
    public static final String KEY_BEFORE_WINDOW_LOCATION = "before_window_location";
    public static final String KEY_BUTTON_NAME = "button_name";
    public static final String KEY_CLOSE_WAY = "close_way";
    public static final String KEY_CROSS_TYPE = "cross_type";
    private static final String KEY_DEFAULT = "default";
    private static final String KEY_FREEFORM_CLOSE = "close";
    private static final String KEY_FREEFORM_DRAG = "drag";
    private static final String KEY_FREEFORM_DRAG_TO_MOVE = "move";
    private static final String KEY_FREEFORM_HIDE = "hide";
    private static final String KEY_FREEFORM_MAX = "max";
    private static final String KEY_FREEFORM_MIN = "min";
    private static final String KEY_FREEFORM_PKG = "pkgname";
    private static final String KEY_FREEFORM_TYPE = "type";
    public static final String KEY_HANDOVER_WAY = "handover_way";
    public static final String KEY_IS_PRIVATE = "is_private";
    public static final String KEY_NUM = "num";
    public static final String KEY_PAGE_NAME = "page_name";
    public static final String KEY_PROMPT = "prompt";
    public static final String KEY_RECT = "rect";
    public static final String KEY_SCENE_TYPE = "scene_type";
    public static final String KEY_SCREEN_ANIMATION_EXP = "screen_animation_exp";
    public static final String KEY_SCREEN_TYPE = "screen_type";
    public static final String KEY_SETTING_RATIO = "setting_ratio";
    public static final String KEY_SETTING_TYPE = "setting_type";
    public static final String KEY_SIZE = "size";
    public static final String KEY_WAY = "way";
    public static final String KEY_WINDOW_TYPE = "window_type";
    public static final String KEY_ZOOM_TYPE = "zoom_type";
    public static final String MODULE_ID = "F339";
    private static final String SUB_EVENT_ID_FREEFORM_CLOSE_BUTTON_CLICKED = "107273";
    private static final String SUB_EVENT_ID_FREEFORM_CLOSE_BUTTON_CLICKED_FLOATBALL = "107274";
    private static final String SUB_EVENT_ID_FREEFORM_DRAG_TO_MOVE = "107233";
    private static final String SUB_EVENT_ID_FREEFORM_DRAG_TO_MOVE_FLOATBALL = "107279";
    private static final String SUB_EVENT_ID_FREEFORM_FLIP_BUTTON_CLICKED = "107275";
    private static final String SUB_EVENT_ID_FREEFORM_FLIP_BUTTON_CLICKED_FLOATbALL = "107276";
    private static final String SUB_EVENT_ID_FREEFORM_MAXIMIZE_BUTTON_CLICKED = "107232";
    private static final String SUB_EVENT_ID_FREEFORM_MAXIMIZE_BUTTON_CLICKED_FLOATBALL = "107272";
    private static final String TAG = "VCD_FF_1";
    public static final String UUID_STR = "uuid";
    public static final String VALUE_MULTI_INSTANCE_START_FREEFORM = "23";
    public static final String VALUE_PAD_KEYBOARD_START_FREEFORM = "25";
    public static final String VALUE_WINDOW_TYPE_COMMON = "1";
    public static final String VAL_CLOSE_BY_BUTTON = "1";
    public static final String VAL_CLOSE_BY_DRAG = "2";
    public static final String VAL_CLOSE_BY_UP_SLIDE = "4";
    public static final String VAL_EXTERNAL_SCREEN = "0";
    public static final String VAL_INNER_SCREEN = "1";
    public static final String VAL_MAIN_SYSTEM = "1";
    public static final String VAL_PRIVATE_SYSTEM = "2";
    public static final String VAL_TYPE_MINI = "2";
    public static final String VAL_ZOOM_IN = "1";
    public static final String VAL_ZOOM_OUT = "2";
    public static final String WAY_INDICATOR_TO_FULLSCREEN = "3";
    public static final String XSPACE_LAUNCHER_STATUS = "xspace_launcher_status";
    private static boolean mIsFreeformVCDEnable = false;
    public static final boolean IS_FOLD_RATIO = FtFeature.isFeatureSupport("vivo.software.largefoldratio");

    VCD_FF_1() {
    }

    static boolean isFreeformVCDEnable() {
        return mIsFreeformVCDEnable;
    }

    static void setFreeformVCDEnable(boolean isFreeformVCDEnable) {
        mIsFreeformVCDEnable = isFreeformVCDEnable;
    }

    static void VCD_FF_2(Context context) {
        if (context == null) {
            VSlog.e(TAG, "VCD_FF_2 failed ! Context is null !");
            return;
        }
        try {
            VivoCollectData vivoCollectData = VivoCollectData.getInstance(context);
            mIsFreeformVCDEnable = vivoCollectData.getControlInfo(EVENT_ID_MULTIWINDOW);
            VSlog.i(TAG, "attachStack init VCD_FF_2 = " + mIsFreeformVCDEnable);
        } catch (Exception e) {
            VSlog.e(TAG, "attachStack VCD_FF_2 e = " + e);
        }
    }

    static void VCD_FF_3(String pkg, int rotation, String bgPkg, String windowState, String windowType, String animaitonExpo, int mode) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put("default", "1");
            params.put("pkgname", pkg);
            if (rotation == 0 || rotation == 2) {
                params.put("type", "vertical");
            } else {
                params.put("type", "horizontal");
            }
            params.put(KEY_BACKGROUND_PACKAGE_NAME, bgPkg);
            if (!TextUtils.isEmpty(windowState)) {
                params.put(KEY_SETTING_TYPE, windowState);
            }
            params.put(KEY_WINDOW_TYPE, windowType);
            params.put(KEY_SCREEN_ANIMATION_EXP, animaitonExpo);
            params.put(KEY_SCENE_TYPE, String.valueOf(mode));
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_RESIZE_TO_MAXIMIZE, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_3 vcode failed! e = " + e);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:42:0x00e4  */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 3 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static void VCD_FF_4(java.lang.String r19, java.lang.String r20, java.lang.String r21, java.lang.String r22, int r23, java.lang.String r24, java.lang.String r25, android.graphics.Rect r26, java.lang.String r27, android.content.Context r28, int r29) {
        /*
            Method dump skipped, instructions count: 313
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VCD_FF_1.VCD_FF_4(java.lang.String, java.lang.String, java.lang.String, java.lang.String, int, java.lang.String, java.lang.String, android.graphics.Rect, java.lang.String, android.content.Context, int):void");
    }

    static void VCD_FF_5(String pkg, String windowtype, int rotation) {
        try {
            HashMap<String, String> params = new HashMap<>(3);
            params.put("uuid", UUID.randomUUID().toString());
            params.put(KEY_FREEFORM_DRAG_TO_MOVE, "1");
            params.put("pkgname", pkg);
            params.put(KEY_WINDOW_TYPE, windowtype);
            if (rotation == 0 || rotation == 2) {
                params.put("type", "vertical");
            } else {
                params.put("type", "horizontal");
            }
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_DRAG_TO_MOVE_COMBINE, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_5 vcode failed! e = " + e);
        }
    }

    static void VCD_FF_6(Context context, boolean isDirectFreeform) {
        try {
            HashMap<String, String> params = new HashMap<>(2);
            params.put("uuid", UUID.randomUUID().toString());
            params.put(KEY_FREEFORM_HIDE, "1");
            if (isDirectFreeform) {
                EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_FLIP_BUTTON_CLICKED, System.currentTimeMillis(), 0L, params);
            } else {
                EventTransfer.getInstance().singleEvent("F339", EVENT_ID_GAME_PIP_FLIP_BUTTON_CLICKED, System.currentTimeMillis(), 0L, params);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_6 vcode failed! e = " + e);
        }
        if (context == null || !mIsFreeformVCDEnable) {
            VSlog.e(TAG, "VCD_FF_6 failed ! context:" + context + " mIsFreeformVCDEnable:" + mIsFreeformVCDEnable);
            return;
        }
        try {
            VivoCollectData vivoCollectData = VivoCollectData.getInstance(context);
            HashMap<String, String> params2 = new HashMap<>();
            params2.put(KEY_FREEFORM_HIDE, "1");
            if (isDirectFreeform) {
                vivoCollectData.writeData(EVENT_ID_MULTIWINDOW, SUB_EVENT_ID_FREEFORM_FLIP_BUTTON_CLICKED_FLOATbALL, System.currentTimeMillis(), System.currentTimeMillis(), 0L, 1, params2);
            } else {
                vivoCollectData.writeData(EVENT_ID_MULTIWINDOW, SUB_EVENT_ID_FREEFORM_FLIP_BUTTON_CLICKED, System.currentTimeMillis(), System.currentTimeMillis(), 0L, 1, params2);
            }
        } catch (Exception exception) {
            VSlog.e(TAG, "VCD_FF_6 Error e = " + exception);
        }
    }

    static void VCD_FF_7(String pkg, int rotation, String bgPkg, String windowState) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put(KEY_FREEFORM_MIN, "1");
            params.put("pkgname", pkg);
            if (rotation == 0 || rotation == 2) {
                params.put("type", "vertical");
            } else {
                params.put("type", "horizontal");
            }
            params.put(KEY_BACKGROUND_PACKAGE_NAME, bgPkg);
            if (!TextUtils.isEmpty(windowState)) {
                params.put(KEY_SETTING_TYPE, windowState);
            }
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_RESIZE_TO_MINIMIZE, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_7 vcode failed! e = " + e);
        }
    }

    static void VCD_FF_8(String pkg, String bgPkg) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put("pkgname", pkg);
            params.put(KEY_BACKGROUND_PACKAGE_NAME, bgPkg);
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_MAXIMIZE_DAMP_ANIMATION, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_8 vcode failed! e = " + e);
        }
    }

    static void VCD_FF_9(String pkg, String bgPkg) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put("pkgname", pkg);
            params.put(KEY_BACKGROUND_PACKAGE_NAME, bgPkg);
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_MAXIMIZE_SCREEN_ANIMATION, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_9 vcode failed! e = " + e);
        }
    }

    static void VCD_FF_10(String crossType, String pkg, String bgPkg, int rotation, String beforLocation, Rect rect, int mode) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put(KEY_CROSS_TYPE, crossType);
            params.put("pkgname", pkg);
            if (rotation == 0 || rotation == 2) {
                params.put("type", "vertical");
            } else {
                params.put("type", "horizontal");
            }
            params.put(KEY_BACKGROUND_PACKAGE_NAME, bgPkg);
            params.put(KEY_BEFORE_WINDOW_LOCATION, beforLocation);
            if (rect != null && !rect.isEmpty()) {
                String str = rect.toString();
                params.put(KEY_RECT, str.substring(str.indexOf("(") + 1, str.indexOf(")")));
            }
            params.put(KEY_SCENE_TYPE, String.valueOf(mode));
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_MINI_CLICK_TO_NORMAL, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_10 vcode failed! e = " + e);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:43:0x00cb  */
    /* JADX WARN: Unreachable blocks removed: 2, instructions: 3 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    static void VCD_FF_11(java.lang.String r18, java.lang.String r19, java.lang.String r20, java.lang.String r21, java.lang.String r22, int r23, java.lang.String r24, android.graphics.Rect r25, android.content.Context r26, int r27) {
        /*
            Method dump skipped, instructions count: 279
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.android.server.wm.VCD_FF_1.VCD_FF_11(java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String, int, java.lang.String, android.graphics.Rect, android.content.Context, int):void");
    }

    static void VCD_FF_12(String crossType, String pkg, String bgPkg, String prompt) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put(KEY_CROSS_TYPE, crossType);
            params.put("pkgname", pkg);
            params.put(KEY_BACKGROUND_PACKAGE_NAME, bgPkg);
            params.put(KEY_PROMPT, prompt);
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_STATE_CHANGE_TIP, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_12 vcode failed! e = " + e);
        }
    }

    static void VCD_FF_13(String crossType, String pkg, String bgPkg, String freefromState, int rotation, String afterSize, int mode) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            try {
                params.put("pkgname", pkg);
                if (rotation == 0 || rotation == 2) {
                    params.put("type", "vertical");
                } else {
                    params.put("type", "horizontal");
                }
                try {
                    params.put(KEY_BACKGROUND_PACKAGE_NAME, bgPkg);
                    try {
                        params.put(KEY_CROSS_TYPE, crossType);
                        params.put(KEY_AFTER_TYPE, freefromState);
                        if ("1".equals(freefromState)) {
                            params.put(KEY_BEFORE_TYPE, "2");
                        } else {
                            params.put(KEY_BEFORE_TYPE, "1");
                        }
                        try {
                            params.put(KEY_AFTER_SIZE, afterSize);
                            params.put(KEY_SCENE_TYPE, String.valueOf(mode));
                            EventTransfer.getInstance().singleEvent("F339", "F339|10020", System.currentTimeMillis(), 0L, params);
                        } catch (Exception e) {
                            e = e;
                            VSlog.e(TAG, "VCD_FF_13 vcode failed! e = " + e);
                        }
                    } catch (Exception e2) {
                        e = e2;
                        VSlog.e(TAG, "VCD_FF_13 vcode failed! e = " + e);
                    }
                } catch (Exception e3) {
                    e = e3;
                }
            } catch (Exception e4) {
                e = e4;
                VSlog.e(TAG, "VCD_FF_13 vcode failed! e = " + e);
            }
        } catch (Exception e5) {
            e = e5;
        }
    }

    static void VCD_FF_14(String way, String pkg, String num, String windowType, int rotation, String pageName, Context context) {
        HashMap<String, String> params;
        try {
            params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            try {
                params.put(KEY_WAY, way);
                try {
                    params.put("pkgname", pkg);
                    if (rotation == 0 || rotation == 2) {
                        params.put("type", "vertical");
                    } else {
                        params.put("type", "horizontal");
                    }
                    try {
                        params.put("num", num);
                    } catch (Exception e) {
                        e = e;
                        VSlog.e(TAG, "VCD_FF_14 vcode failed! e = " + e);
                    }
                } catch (Exception e2) {
                    e = e2;
                    VSlog.e(TAG, "VCD_FF_14 vcode failed! e = " + e);
                }
            } catch (Exception e3) {
                e = e3;
                VSlog.e(TAG, "VCD_FF_14 vcode failed! e = " + e);
            }
        } catch (Exception e4) {
            e = e4;
        }
        try {
            params.put(KEY_WINDOW_TYPE, windowType);
            if (!TextUtils.isEmpty(pageName)) {
                try {
                    params.put("page_name", pageName);
                } catch (Exception e5) {
                    e = e5;
                    VSlog.e(TAG, "VCD_FF_14 vcode failed! e = " + e);
                }
            }
            boolean isPrivate = Settings.Secure.getIntForUser(context.getContentResolver(), "xspace_launcher_status", 0, -2) == 1;
            params.put(KEY_IS_PRIVATE, isPrivate ? "2" : "1");
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_SHARE, System.currentTimeMillis(), 0L, params);
        } catch (Exception e6) {
            e = e6;
            VSlog.e(TAG, "VCD_FF_14 vcode failed! e = " + e);
        }
    }

    static void VCD_FF_15(String pkg, String bpkg, String screenType) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put("pkgname", pkg);
            params.put(KEY_BACKGROUND_PACKAGE_NAME, bpkg);
            params.put(KEY_SCREEN_TYPE, screenType);
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_ABOVE_ONE_MINI_WINDOW, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_15 vcode failed! e = " + e);
        }
    }

    static void VCD_FF_16(String pkg, int mode, Rect beforeSize, Rect afterSize) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put("pkgname", pkg);
            params.put(KEY_SCENE_TYPE, String.valueOf(mode));
            params.put(KEY_BEFORE_SIZE, beforeSize.height() + "*" + beforeSize.width());
            params.put(KEY_AFTER_SIZE, afterSize.height() + "*" + afterSize.width());
            params.put(KEY_ZOOM_TYPE, afterSize.height() > beforeSize.height() ? "1" : "2");
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_DRAG_TO_RESIZE, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_16 vcode failed! e = " + e);
        }
    }

    public static String gameDisplayRatioState(Context context, String pkg) {
        String[] split1;
        String displayRatio = "0";
        String userModifiedString = Settings.Secure.getString(context.getContentResolver(), "fold_inner_screen_ratio_modified_by_user");
        if (!TextUtils.isEmpty(userModifiedString)) {
            try {
                String[] split = userModifiedString.split(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                if (split != null) {
                    for (int i = 0; i < split.length; i++) {
                        if (!TextUtils.isEmpty(split[i]) && (split1 = split[i].split(VivoWmsFoldUiUtil.COMMA_SEPARATOR)) != null && split1.length == 2 && pkg.equals(split1[0])) {
                            displayRatio = split1[1];
                        }
                    }
                }
            } catch (Exception e) {
                VSlog.e(TAG, "gameDisplayRatioState Exception", e);
            }
        }
        return displayRatio;
    }

    static void VCD_FF_17(String pkg, String bpkg, int rotation, String crossType, String screenType) {
        try {
            HashMap<String, String> params = new HashMap<>();
            params.put("uuid", UUID.randomUUID().toString());
            params.put(KEY_BUTTON_NAME, "1");
            params.put("pkgname", pkg);
            params.put(KEY_BACKGROUND_PACKAGE_NAME, bpkg);
            if (rotation == 0 || rotation == 2) {
                params.put("type", "vertical");
            } else {
                params.put("type", "horizontal");
            }
            params.put(KEY_CROSS_TYPE, crossType);
            params.put(KEY_SCREEN_TYPE, screenType);
            EventTransfer.getInstance().singleEvent("F339", EVENT_ID_FREEFORM_INDICATOR_CLICK, System.currentTimeMillis(), 0L, params);
        } catch (Exception e) {
            VSlog.e(TAG, "VCD_FF_17 vcode failed! e = " + e);
        }
    }
}
