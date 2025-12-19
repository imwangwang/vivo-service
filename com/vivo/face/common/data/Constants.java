package com.vivo.face.common.data;

import android.net.Uri;
import android.provider.Settings;

/* loaded from: classes.dex */
public final class Constants {
    public static final int VIVO_SWITCH_OFF = 0;
    public static final int VIVO_SWITCH_ON = 1;

    public static class Keyguard {
        public static final int KEYGUARD_HIDE = 1;
        public static final int KEYGUARD_HIDING = 3;
        public static final int KEYGUARD_NONE = 0;
        public static final int KEYGUARD_SHOW = 2;
        public static final int KEYGUARD_SHOW_STATUS_BAR = 8;
        public static final int KEYGUARD_UNLOCK_FACE = 5;
        public static final int KEYGUARD_UNLOCK_FINGER = 4;
        public static final int KEYGUARD_UNLOCK_NATIVE = 7;
    }

    public static class Setting {
        public static final String FACE_FINGER_COMBINE = "finger_face_combine";
        public static final String FACE_UNLOCK_ADJUST_SCREEN_BRIGHTNESS = "faceunlock_adjust_screen_brightness";
        public static final String FACE_UNLOCK_ANIMATION_STYLE = "faceunlock_animation_style";
        public static final String FACE_UNLOCK_ASSISSTANT_ENABLED = "faceunlock_assisstant_enabled";
        public static final String FACE_UNLOCK_ATTENTION_FOCUS = "faceunlock_attention_focus";
        public static final String FACE_UNLOCK_FAST_UNLOCK = "faceunlock_fast_unlock";
        public static final String FACE_UNLOCK_FORBID_EYE_CLOSE = "faceunlock_forbid_eye_close";
        public static final String FACE_UNLOCK_KEYGUARD_ENABLED = "face_unlock_keyguard_enabled";
        public static final String FACE_UNLOCK_KEYGUARD_KEEP = "faceunlock_keyguard_keep";
        public static final String FACE_UNLOCK_POPUP_CAMERA_BY_POWER = "faceunlock_popup_camera_unlock_by";
        public static final String FACE_UNLOCK_PRIVACY_ENABLED = "faceunlock_privacy_enabled";
        public static final String FACE_UNLOCK_SCREEN_OFF = "faceunlock_screen_off";
        public static final String FACE_UNLOCK_START_WHEN_SCREENON = "faceunlock_start_when_screenon";
    }

    public static class URI {
        public static final Uri URI_UNLOCK_KEYGUARD_ENABLED = Settings.Secure.getUriFor(Setting.FACE_UNLOCK_KEYGUARD_ENABLED);
        public static final Uri URI_UNLOCK_SCREEN_OFF_ENABLED = Settings.Secure.getUriFor(Setting.FACE_UNLOCK_SCREEN_OFF);
        public static final Uri URI_UNLOCK_KEYGUARD_KEEP_ENABLED = Settings.Secure.getUriFor(Setting.FACE_UNLOCK_KEYGUARD_KEEP);
    }
}
