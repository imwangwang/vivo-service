package com.android.server.policy;

import android.view.InputDevice;
import android.view.KeyEvent;
import com.vivo.vcodetransbase.EventTransfer;
import java.util.HashMap;

/* loaded from: classes.dex */
public class VDC_FOR_PAD_J_1 {
    private static final String EVENT_ID_KEYBOARD_SHORTCUT = "F658|10001";
    private static final String EVENT_ID_SHOW_DISABLE_TOUCHPAD_NOTIFCATION = "F658|10004";
    private static final String EVENT_ID_TOUCH_PAD_GESTURE = "F658|10002";
    public static final int GESTURE_SLIDE_DOWN = 13;
    public static final int GESUTRE_HORIZONTAL = 10;
    public static final int GESUTRE_SLIEDE_UP = 5;
    public static final int GESUTRE_THREE_FINGER_CLICK = 12;
    public static final int KEY_CTRL_W = 21;
    public static final int KEY_FN_4 = 26;
    public static final int KEY_FN_5 = 30;
    public static final int KEY_FN_6 = 31;
    public static final int KEY_FN_7 = 32;
    public static final int KEY_FN_EQUALS = 34;
    public static final int KEY_FN_MINUS = 33;
    public static final int KEY_LONG_FN = 16;
    public static final int KEY_LONG_PRESS_WIN = 14;
    public static final int KEY_MAC_ALT_SHIFT = 44;
    public static final int KEY_MAC_CMD_BACKSLASH = 36;
    public static final int KEY_MAC_CMD_I = 62;
    public static final int KEY_MAC_CMD_OPTION_D = 45;
    public static final int KEY_MAC_CMD_SHIFT_4 = 60;
    public static final int KEY_MAC_CMD_SHIFT_5 = 61;
    public static final int KEY_MAC_CMD_SHIFT_H = 55;
    public static final int KEY_MAC_CMD_SPACE = 58;
    public static final int KEY_MAC_CMD_TAB = 37;
    public static final int KEY_MAC_CMD_TAB_2 = 38;
    public static final int KEY_MAC_CMD_W = 54;
    public static final int KEY_MAC_CTRL_CMD_F = 51;
    public static final int KEY_MAC_CTRL_CMD_Q = 41;
    public static final int KEY_MAC_CTRL_DPAD_UP = 48;
    public static final int KEY_MAC_CTRL_FN_DPAD_LEFT = 52;
    public static final int KEY_MAC_CTRL_FN_DPAD_RIGHT = 53;
    public static final int KEY_MAC_CTRL_SPACE = 43;
    public static final int KEY_MAC_DISABLE_FN_SPACE = 46;
    public static final int KEY_MAC_ENABLE_FN_SPACE = 47;
    public static final int KEY_MAC_FN_4 = 59;
    public static final int KEY_MAC_FN_5 = 63;
    public static final int KEY_MAC_FN_6 = 64;
    public static final int KEY_MAC_FN_7 = 65;
    public static final int KEY_MAC_FN_C = 56;
    public static final int KEY_MAC_FN_EQUALS = 67;
    public static final int KEY_MAC_FN_H = 35;
    public static final int KEY_MAC_FN_M = 39;
    public static final int KEY_MAC_FN_MINUS = 66;
    public static final int KEY_MAC_FN_N = 57;
    public static final int KEY_MAC_LONG_CMD = 40;
    public static final int KEY_MAC_LONG_FN = 49;
    public static final int KEY_MAC_OPTION_FN_DPAD_LEFT = 50;
    public static final int KEY_MAC_SHIFT = 42;
    public static final int KEY_SHORTCUT_ALT_SHIFT = 9;
    public static final int KEY_SHORTCUT_ALT_TAB = 3;
    public static final int KEY_SHORTCUT_ALT_TAB_SELECT = 4;
    public static final int KEY_SHORTCUT_CTRL_SPACE = 8;
    public static final int KEY_SHORTCUT_SHIFT = 7;
    public static final int KEY_SHORTCUT_WIN_D = 11;
    public static final int KEY_SHORTCUT_WIN_DEL = 2;
    public static final int KEY_SHORTCUT_WIN_ENTER = 1;
    public static final int KEY_SHORTCUT_WIN_L = 6;
    public static final int KEY_SHORTCUT_WIN_SLASH = 5;
    public static final int KEY_SHORTCUT_WIN_W = 10;
    public static final int KEY_TRIGGER_DISABLE_TOUCHPAD_BY_FN_SPACE = 12;
    public static final int KEY_TRIGGER_ENABLE_TOUCHPAD_BY_FN_SPACE = 13;
    public static final int KEY_WIN_A = 23;
    public static final int KEY_WIN_DPAD_DOWN = 17;
    public static final int KEY_WIN_DPAD_LEFT = 19;
    public static final int KEY_WIN_DPAD_RIGHT = 20;
    public static final int KEY_WIN_DPAD_UP = 18;
    public static final int KEY_WIN_E = 22;
    public static final int KEY_WIN_G = 28;
    public static final int KEY_WIN_I = 29;
    public static final int KEY_WIN_N = 24;
    public static final int KEY_WIN_S = 25;
    public static final int KEY_WIN_SHIFT_S = 27;
    public static final int KEY_WIN_TAB = 15;
    private static final String SMART_KEYBOARD_MODULE_NAME = "F658";
    public static final int TABLET_MODE = 1;
    private static VDC_FOR_PAD_J_1 mInstance = null;
    private boolean mInMacMode = false;

    private VDC_FOR_PAD_J_1() {
    }

    public static synchronized VDC_FOR_PAD_J_1 getInstance() {
        if (mInstance == null) {
            mInstance = new VDC_FOR_PAD_J_1();
        }
        return mInstance;
    }

    public void updateIsMacMode(boolean inMacMode) {
        this.mInMacMode = inMacMode;
    }

    public boolean isMacMode() {
        return this.mInMacMode;
    }

    public void recordBackAndHomeKey(KeyEvent event, InputDevice inputDevice, String focusPkg, int policyFlags) {
        if (inputDevice != null && inputDevice.isVivoKeyBoardTouchPad()) {
            switch (event.getKeyCode()) {
                case 3:
                    recordForKeyboardShortcut(1, focusPkg, event.getDeviceId());
                    break;
                case 4:
                    recordForKeyboardShortcut(2, focusPkg, event.getDeviceId());
                    break;
            }
        }
        if ((2097152 & policyFlags) != 0) {
            switch (event.getKeyCode()) {
                case 4:
                    recordForTouchPadGesture(12, 1, focusPkg, event.getDeviceId());
                    break;
            }
        }
    }

    public void recordForKeyboardShortcut(int fcn_name, String focusPkg, int deviceId) {
        InputDevice device = InputDevice.getDevice(deviceId);
        String deviceName = device != null ? device.getName() : null;
        HashMap<String, String> params = new HashMap<>();
        params.put("fcn_name", String.valueOf(fcn_name));
        params.put("model", String.valueOf(1));
        params.put("pkg_name", focusPkg);
        params.put("type", this.mInMacMode ? "Mac" : "window");
        params.put("name", deviceName);
        EventTransfer.getInstance().singleEvent(SMART_KEYBOARD_MODULE_NAME, EVENT_ID_KEYBOARD_SHORTCUT, System.currentTimeMillis(), 0L, params);
    }

    public void recordForTouchPadGesture(int fcn_name, int model, String focusPkg, int deviceId) {
        InputDevice device = InputDevice.getDevice(deviceId);
        String deviceName = device != null ? device.getName() : null;
        HashMap<String, String> params = new HashMap<>();
        params.put("fcn_name", String.valueOf(fcn_name));
        params.put("model", String.valueOf(model));
        params.put("pkg_name", focusPkg);
        params.put("name", deviceName);
        EventTransfer.getInstance().singleEvent(SMART_KEYBOARD_MODULE_NAME, EVENT_ID_TOUCH_PAD_GESTURE, System.currentTimeMillis(), 0L, params);
    }

    public void recordShowDisableTouchPadNotification() {
        HashMap<String, String> params = new HashMap<>();
        params.put("exposure", "1");
        EventTransfer.getInstance().singleEvent(SMART_KEYBOARD_MODULE_NAME, EVENT_ID_SHOW_DISABLE_TOUCHPAD_NOTIFCATION, System.currentTimeMillis(), 0L, params);
    }
}
