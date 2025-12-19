package com.android.server.policy;

import android.view.KeyEvent;
import android.view.WindowManager;

/* loaded from: classes.dex */
public final class VivoPolicyConstant {
    public static final String ACTION_HW_KEY_ALARM_CHANGE = "vivo.intent.action.HW_KEY_ALARM_CHANGE";
    public static final String ACTION_INPUT_VOLUME_CLICK = "com.vivo.inputtest.intent.action.VOLUME_KEY_CLICK";
    public static final String ACTION_MTK_LOG_CHANGED = "com.mediatek.mtklogger.intent.action.LOG_STATE_CHANGED";
    public static final String ACTION_POWER_KEY_OVER_LONG_PRESS = "vivo.intent.action.POWER_KEY_OVER_LONG_PRESS";
    public static final String ACTION_POWER_KEY_SCREEN_OFF = "vivo.intent.action.POWER_KEY_SCREEN_OFF";
    public static final String ACTION_VIVO_LOG_CHANGED = "android.vivo.bbklog.action.CHANGED";
    public static final int FINISH_HANDLED = -101;
    public static final int FINISH_NOT_HANDLED = -102;
    public static final int FORWARD = -100;
    public static final int KEYCODE_AI;
    public static final int KEYCODE_BAR_SWIPE;
    public static final int KEYCODE_CAMERA_DOUBLE_CLICK;
    public static final int KEYCODE_GAME_PAD_LEFT;
    public static final int KEYCODE_GAME_PAD_RIGHT;
    public static final int KEYCODE_IMUSIC_COLLECT;
    public static final int KEYCODE_LAST_SERVICE_CLICK;
    public static final int KEYCODE_SCREEN_CLOCK_CLICK;
    public static final int KEYCODE_SCREEN_CLOCK_WAKE_UP;
    public static final int KEYCODE_SMART_KEY_FOR_FOLD;
    public static final int KEYCODE_TS_LARGE_SUPPRESSION;
    public static final int KEYCODE_WAKEUP;
    public static final int KEYCODE_WAKEUP_SWIPE;
    public static final String KEY_BOOT_REASON = "sys.boot.reason";
    public static final String KEY_DRIVING_MODE = "sys.drive_mode";
    public static final String KEY_MOTOR_MODE = "motor_mode_enabled";
    public static final String KEY_SUPER_SAVER = "sys.super_power_save";
    public static final String KEY_VIVO_INPUT_LOG_CTRL = "persist.sys.input.log";
    public static final String KEY_VIVO_LOG_CTRL = "persist.sys.log.ctrl";
    public static final Object OBJECT_AIKEY = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_AI");
    private static final Object OBJECT_BAR_SWIPE;
    public static final Object OBJECT_CAMERA_DOUBLE_CLICK_KEY;
    private static final Object OBJECT_DISABLE_HOMEKEY_LONGPRESS;
    private static final Object OBJECT_FLAG_HOMEKEY_DOUBLE_CLICK;
    public static final Object OBJECT_GAME_PAD_LEFT;
    public static final Object OBJECT_GAME_PAD_RIGHT;
    public static final Object OBJECT_IMUSIC_COLLECT_KEY;
    public static final Object OBJECT_LAST_SERVICE_CLICK;
    public static final Object OBJECT_SCREEN_CLOCK_CLICK;
    public static final Object OBJECT_SCREEN_CLOCK_WAKE_UP_KEY;
    public static final Object OBJECT_SMART_KEY_FOR_FOLD;
    private static final Object OBJECT_TS_LARGE_SUPPRESSION;
    private static final Object OBJECT_WAKEUP;
    private static final Object OBJECT_WAKEUP_SWIPE;
    public static final int PRIVATE_FLAG_DISABLE_HOMEKEY_LONGPRESS;
    public static final int PRIVATE_FLAG_HOMEKEY_DOUBLE_CLICK;
    public static final int STATE_BEFORE_DISPATCHING = 1;
    public static final int STATE_BEFORE_QUEUEING = 0;
    public static final int STATE_UNKNOWN = -1;

    static {
        KEYCODE_AI = OBJECT_AIKEY != null ? ((Integer) OBJECT_AIKEY).intValue() : 0;
        OBJECT_GAME_PAD_LEFT = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_GAME_PAD_LEFT");
        KEYCODE_GAME_PAD_LEFT = OBJECT_GAME_PAD_LEFT != null ? ((Integer) OBJECT_GAME_PAD_LEFT).intValue() : 0;
        OBJECT_GAME_PAD_RIGHT = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_GAME_PAD_RIGHT");
        KEYCODE_GAME_PAD_RIGHT = OBJECT_GAME_PAD_RIGHT != null ? ((Integer) OBJECT_GAME_PAD_RIGHT).intValue() : 0;
        OBJECT_DISABLE_HOMEKEY_LONGPRESS = VivoPolicyUtil.getStaticFieldValue(WindowManager.LayoutParams.class, "PRIVATE_FLAG_DISABLE_HOMEKEY_LONGPRESS");
        PRIVATE_FLAG_DISABLE_HOMEKEY_LONGPRESS = OBJECT_DISABLE_HOMEKEY_LONGPRESS != null ? ((Integer) OBJECT_DISABLE_HOMEKEY_LONGPRESS).intValue() : 0;
        OBJECT_FLAG_HOMEKEY_DOUBLE_CLICK = VivoPolicyUtil.getStaticFieldValue(WindowManager.LayoutParams.class, "PRIVATE_FLAG_HOMEKEY_DOUBLE_CLICK");
        PRIVATE_FLAG_HOMEKEY_DOUBLE_CLICK = OBJECT_FLAG_HOMEKEY_DOUBLE_CLICK != null ? ((Integer) OBJECT_FLAG_HOMEKEY_DOUBLE_CLICK).intValue() : 0;
        OBJECT_TS_LARGE_SUPPRESSION = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_TS_LARGE_SUPPRESSION");
        KEYCODE_TS_LARGE_SUPPRESSION = OBJECT_TS_LARGE_SUPPRESSION != null ? ((Integer) OBJECT_TS_LARGE_SUPPRESSION).intValue() : 0;
        OBJECT_BAR_SWIPE = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_BAR_SWIPE");
        KEYCODE_BAR_SWIPE = OBJECT_BAR_SWIPE != null ? ((Integer) OBJECT_BAR_SWIPE).intValue() : 0;
        OBJECT_WAKEUP = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_WAKEUP");
        KEYCODE_WAKEUP = OBJECT_WAKEUP != null ? ((Integer) OBJECT_WAKEUP).intValue() : 0;
        OBJECT_WAKEUP_SWIPE = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_WAKEUP_SWIPE");
        KEYCODE_WAKEUP_SWIPE = OBJECT_WAKEUP_SWIPE != null ? ((Integer) OBJECT_WAKEUP_SWIPE).intValue() : 0;
        OBJECT_SCREEN_CLOCK_WAKE_UP_KEY = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_SCREEN_CLOCK_WAKE_UP");
        KEYCODE_SCREEN_CLOCK_WAKE_UP = OBJECT_SCREEN_CLOCK_WAKE_UP_KEY != null ? ((Integer) OBJECT_SCREEN_CLOCK_WAKE_UP_KEY).intValue() : 0;
        OBJECT_IMUSIC_COLLECT_KEY = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_IMUSIC_COLLECT");
        KEYCODE_IMUSIC_COLLECT = OBJECT_IMUSIC_COLLECT_KEY != null ? ((Integer) OBJECT_IMUSIC_COLLECT_KEY).intValue() : 0;
        OBJECT_CAMERA_DOUBLE_CLICK_KEY = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_CAMERA_DOUBLE_CLICK");
        KEYCODE_CAMERA_DOUBLE_CLICK = OBJECT_CAMERA_DOUBLE_CLICK_KEY != null ? ((Integer) OBJECT_CAMERA_DOUBLE_CLICK_KEY).intValue() : 0;
        OBJECT_SCREEN_CLOCK_CLICK = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_SCREEN_CLOCK_CLICK");
        KEYCODE_SCREEN_CLOCK_CLICK = OBJECT_SCREEN_CLOCK_CLICK != null ? ((Integer) OBJECT_SCREEN_CLOCK_CLICK).intValue() : 0;
        OBJECT_LAST_SERVICE_CLICK = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_LAST_SERVICE_CLICK");
        KEYCODE_LAST_SERVICE_CLICK = OBJECT_LAST_SERVICE_CLICK != null ? ((Integer) OBJECT_LAST_SERVICE_CLICK).intValue() : 0;
        OBJECT_SMART_KEY_FOR_FOLD = VivoPolicyUtil.getStaticFieldValue(KeyEvent.class, "KEYCODE_SMART_KEY_FOR_FOLD");
        KEYCODE_SMART_KEY_FOR_FOLD = OBJECT_SMART_KEY_FOR_FOLD != null ? ((Integer) OBJECT_SMART_KEY_FOR_FOLD).intValue() : 0;
    }
}
