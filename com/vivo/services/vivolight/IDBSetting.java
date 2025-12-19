package com.vivo.services.vivolight;

/* loaded from: classes.dex */
public interface IDBSetting {
    boolean getSettingIncomingToggle();

    boolean getSettingMainToggle();

    boolean getSettingMusicToggle();

    boolean getSettingNotificationToggle();

    void saveModeChangeMainToggleStatus(int i, boolean z);

    void updateSettings(int i);

    default boolean getGamemodeStatus() {
        return false;
    }

    default boolean getSettingIncomingFollowAudioFlag() {
        return false;
    }

    default boolean queryIncomingFollowAudioToggleStatus() {
        return false;
    }

    default int getSettingBrightnessLevel() {
        return 100;
    }

    default int queryBrightnessBarLevel() {
        return 100;
    }

    default boolean getSettingPowerOnToggle() {
        return false;
    }

    default void updateBootConfigReseverD(int[] color) {
    }

    default boolean getSettingChargeToggle() {
        return false;
    }

    default boolean getSettingChargeFollowLevelFlag() {
        return false;
    }

    default boolean getChargeFullToggleStatus() {
        return false;
    }

    default boolean getChargeLowPowerToggleStatus() {
        return false;
    }

    default boolean getAtmosphereToggleStatus() {
        return false;
    }

    default int getAtmosphereSpeed() {
        return 0;
    }

    default int queryAtmosphereSpeed() {
        return 0;
    }
}
