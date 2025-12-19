package com.vivo.services.touchscreen;

import android.content.Context;
import android.os.SystemProperties;
import com.android.server.display.common.config.LcmProperty;
import vivo.util.VSlog;

/* loaded from: classes.dex */
class DoubleClickDataCollect {
    private static final int FACE_UNLOCK_FAIL = 2;
    private static final String TAG = "BBKTouchScreenServiceService";
    static final int VTS_FACE_DETECT_BIT = 8;
    static final int VTS_FACE_ENABLE_BIT = 4;
    static final int VTS_FACE_UNLOCK_FAIL_BIT = 32;
    static final int VTS_FP_AUTHENTIC_BIT = 64;
    static final int VTS_IS_OCCULDED_BIT = 16;
    static final int VTS_MOVE_BIT = 2;
    static final int VTS_UNLOCK_BIT = 1;
    private Context mContext;
    private static final boolean DBG = SystemProperties.get("persist.sys.touch.debug", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    public static int mPhoneStateSettings = 0;

    DoubleClickDataCollect() {
    }

    private static void setPhoneBitMsaker(String str, int bitMask) throws NumberFormatException {
        String[] s = str.split("vts:");
        String stmp = s[s.length - 1];
        int value = Integer.parseInt(stmp);
        if (bitMask == 32) {
            if (value == 2) {
                mPhoneStateSettings |= bitMask;
                return;
            } else {
                mPhoneStateSettings &= ~bitMask;
                return;
            }
        }
        if (value > 0) {
            mPhoneStateSettings |= bitMask;
        } else {
            mPhoneStateSettings &= ~bitMask;
        }
    }

    private static void clearPhoneStateSettingsBitMask(int bitMask) {
        mPhoneStateSettings &= ~bitMask;
    }

    public static int resetPhoneStateSettingsWhenLcdOff() {
        clearPhoneStateSettingsBitMask(64);
        clearPhoneStateSettingsBitMask(8);
        return mPhoneStateSettings;
    }

    public static int getPhoneStateSettingsFromStateCmd(String state) throws NumberFormatException {
        if (state.contains("isOccluded")) {
            setPhoneBitMsaker(state, 16);
        }
        if (state.contains("unlock")) {
            setPhoneBitMsaker(state, 1);
        }
        if (state.contains("face detect")) {
            setPhoneBitMsaker(state, 8);
            setPhoneBitMsaker(state, 32);
        }
        if (state.contains("face_enable")) {
            setPhoneBitMsaker(state, 4);
        }
        if (state.contains("move")) {
            setPhoneBitMsaker(state, 2);
        }
        if (state.contains("fp_authenticate")) {
            setPhoneBitMsaker(state, 64);
        }
        VSlog.d(TAG, "touch phone state: " + mPhoneStateSettings);
        return mPhoneStateSettings;
    }
}
