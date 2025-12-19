package com.vivo.fastunlock;

/* loaded from: classes.dex */
public final class SnapshotConfig {
    public static final String ACTIVITY_GALLERY = "com.vivo.gallery";
    public static final String PRIVACY_ACTIVITY = "com.android.settings/com.vivo.settings.secret.PasswordActivity";
    public static final String SNAPSHOT_WINDOW_TITLE = "SnapshotWindow";
    private static final String TAG = "SnapshotConfig";
    public static final int VCD_PKG_STR_MAX = 100;
    public static final String WECHAT_ACTIVITY = "com.tencent.mm";
    public static final String[] USE_GOOGLE_ACTIVITY_LIST = {"com.tencent.mm/.plugin.recordvideo.activity.MMRecordUI", "com.vivo.fingerprint", "com.vivo.faceunlock", "com.android.camera/.CameraActivity", "com.vivo.globalsearch/.view.GestureGuideActivity", "com.android.settings/com.vivo.settings.biometric.fingerprint.optical.FingerprintAnimationChooseActivity", "com.android.settings/.Settings$FaceSettingsActivity", "com.android.settings/.biometrics.fingerprint.FingerprintSettings", "com.android.settings/com.vivo.settings.faceunlock.activity.enroll.FaceEnrollActivity", "com.tencent.tmgp.sgame/com.tencent.tmgp.sgame.SGameActivity", "com.vivo.privacylauncher/.VirtualSystemLauncher", "com.gbwhatsapp", "com.universe.messenger", "com.instagram.android", "com.vivo.systemuiplugin/.keyguard.settings.charge.KeyguardFlashChargeSettings", "com.vivo.systemuiplugin/.keyguard.settings.customization.CustomizedSettings", "com.vivo.systemuiplugin/.keyguard.settings.visualization.VisualSettings"};
    public static final String[] DELAY_REMOVE_SNAPSHOT_ACTIVITY_LIST_FOR_FACE = {"com.tencent.mm/.plugin.brandservice.ui.timeline.preload.ui.TmplWebViewTooLMpUI"};
    public static final String[] UNLOCK_ANIM_SETTINGS_ACTIVITY_LIST = {"com.bbk.launcher2/com.bbk.launcher2.settings.animation.UnlockAnimSettings", "com.bbk.launcher2/com.bbk.launcher2.settings.LauncherSettingsPreference", "com.bbk.launcher2/com.bbk.launcher2.settings.LauncherStylePreference", "com.bbk.launcher2/com.bbk.launcher2.settings.iconstyle.IconStyleDeformSetting", "com.bbk.launcher2/com.bbk.launcher2.settings.LauncherFolderPreference", "com.bbk.launcher2/com.bbk.launcher2.settings.LauncherHotseatPreference", "com.bbk.launcher2/com.bbk.launcher2.settings.othersettings.LauncherOtherSettingsPreference", "com.bbk.launcher2/com.bbk.launcher2.settings.othersettings.internalwidgets.InternalWidgetActivity", "com.bbk.launcher2/com.bbk.launcher2.settings.LauncherTaskBarPreference", "com.bbk.launcher2/com.bbk.launcher2.settings.animation.LaunchExitappAnimSettings", "com.android.launcher3/com.bbk.launcher2.settings.animation.UnlockAnimSettings"};
    public static final String[] LAUNCHER_ACTIVITY_LIST = {"com.bbk.launcher2/.Launcher", "com.android.launcher3/.Launcher"};
    public static final NameList[] SPECIAL_APPS_DELAY = {new NameList("com.tencent.mm/.ui.LauncherUI", 150)};

    public static class NameList {
        long delay;
        String pkgName;

        NameList(String pkgName, long delay) {
            this.pkgName = pkgName;
            this.delay = delay;
        }
    }

    public static long specialAppsDelay(String focusActivity) {
        if (focusActivity == null || focusActivity.isEmpty()) {
            return 0L;
        }
        for (NameList name : SPECIAL_APPS_DELAY) {
            if (focusActivity.startsWith(name.pkgName)) {
                return name.delay;
            }
        }
        return 0L;
    }
}
