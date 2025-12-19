package com.vivo.services.vivolight;

import android.content.Context;
import android.os.Handler;
import android.util.SparseArray;
import java.util.List;

/* loaded from: classes.dex */
public class SettingCommonHandler {
    private final IDBSetting mDBSetting;
    private final AbsSettingManagerUtil mSettingManager;

    public SettingCommonHandler(Context context, Handler handler, VivoLightManagerService service) {
        if (FeatureConfig.LIGHT_CASE == 6) {
            this.mSettingManager = new SettingManagerV6Util(context, service);
            this.mDBSetting = new SettingDBMonitorUtil(context, service, handler, getBootColor());
        } else if (FeatureConfig.LIGHT_CASE == 7) {
            this.mSettingManager = new SettingManagerV7Util(context, service);
            this.mDBSetting = new SettingDBMonitorUtil(context, service, handler, null);
        } else {
            this.mSettingManager = new SettingManagerV3Util(context, service);
            this.mDBSetting = new SettingDBMonitorV2Util(context, service, handler);
        }
    }

    private int[] getBootColor() {
        int idx = getSceneSelectColor(820, 0, 0);
        SparseArray<Integer> color = getSettingConfigLightColor(820, 0, 0, idx);
        int[] c = new int[4];
        if (color != null && color.size() > 0) {
            if (color.size() == 4) {
                for (int i = 0; i < 4; i++) {
                    c[i] = color.valueAt(i).intValue();
                }
            } else {
                c[0] = color.valueAt(0).intValue();
                c[1] = color.valueAt(0).intValue();
                c[2] = color.valueAt(0).intValue();
                c[3] = color.valueAt(0).intValue();
            }
        }
        return c;
    }

    public static SparseArray<Integer> getSettingConfigLightColor(int lightType, int type, int subtype, int colorIdx) {
        if (FeatureConfig.LIGHT_CASE == 6) {
            return SettingManagerV6Util.getSettingConfigLightColor(lightType, type, subtype, colorIdx);
        }
        if (FeatureConfig.LIGHT_CASE == 7) {
            return SettingManagerV7Util.getSettingConfigLightColor(lightType, type, subtype, colorIdx);
        }
        return new SparseArray<>();
    }

    public static SparseArray<Integer> getSettingChargeAutoLightColor(int level) {
        if (FeatureConfig.LIGHT_CASE == 6) {
            return SettingManagerV6Util.getSettingChargeAutoLightColor(level);
        }
        return new SparseArray<>();
    }

    public static boolean filterMediaApp(String pkg) {
        return AbsSettingManagerUtil.filterMediaApp(pkg);
    }

    public List<String> getMediaAllSupportAppList() {
        return AbsSettingManagerUtil.getMediaAllSupportAppList();
    }

    public static int getRgbUiColor(int color) {
        if (FeatureConfig.LIGHT_CASE == 6) {
            return SettingManagerV6Util.RGB_UI_MAP.getOrDefault(Integer.valueOf(color), Integer.valueOf(color)).intValue();
        }
        if (FeatureConfig.LIGHT_CASE == 7) {
            return SettingManagerV7Util.RGB_UI_MAP.getOrDefault(Integer.valueOf(color), Integer.valueOf(color)).intValue();
        }
        return 0;
    }

    public boolean getMainToggleStatus() {
        return this.mDBSetting.getSettingMainToggle();
    }

    public boolean getIncomingToggleStatus() {
        return this.mDBSetting.getSettingIncomingToggle();
    }

    public boolean getIncomingFollowAudioToggleStatus() {
        return this.mDBSetting.getSettingIncomingFollowAudioFlag();
    }

    public boolean queryIncomingFollowAudioToggleStatus() {
        return this.mDBSetting.queryIncomingFollowAudioToggleStatus();
    }

    public boolean getNotificationToggleStatus() {
        return this.mDBSetting.getSettingNotificationToggle();
    }

    public boolean getMediaToggleStatus() {
        return this.mDBSetting.getSettingMusicToggle();
    }

    public boolean getChargeToggleStatus() {
        return this.mDBSetting.getSettingChargeToggle();
    }

    public boolean getChargeLowPowerToggleStatus() {
        return this.mDBSetting.getChargeLowPowerToggleStatus();
    }

    public boolean getChargeFullToggleStatus() {
        return this.mDBSetting.getChargeFullToggleStatus();
    }

    public boolean getChargeFollowLevelFlag() {
        return this.mDBSetting.getSettingChargeFollowLevelFlag();
    }

    public boolean getGameModeStatus() {
        return this.mDBSetting.getGamemodeStatus();
    }

    public int getSettingBrightnessBarLevel() {
        return this.mDBSetting.getSettingBrightnessLevel();
    }

    public int queryBrightnessBarLevel() {
        return this.mDBSetting.queryBrightnessBarLevel();
    }

    public void saveModeChangeMainToggleStatus(int type, boolean flag) {
        this.mDBSetting.saveModeChangeMainToggleStatus(type, flag);
    }

    public boolean getAtmosphereToggleStatus() {
        return this.mDBSetting.getAtmosphereToggleStatus();
    }

    public int getAtmosphereSpeed() {
        return this.mDBSetting.getAtmosphereSpeed();
    }

    public int queryAtmosphereSpeed() {
        return this.mDBSetting.queryAtmosphereSpeed();
    }

    public int getBreathingLightOpenMode() {
        return this.mSettingManager.getBreathingLightOpenMode();
    }

    public void setBreathingLightOpenMode(int flag) {
        this.mSettingManager.setBreathingLightOpenMode(flag);
    }

    public int[] getEffectiveStartTime() {
        return this.mSettingManager.getEffectiveStartTime();
    }

    public void setEffectiveStartTime(int hour, int min) {
        this.mSettingManager.setEffectiveStartTime(hour, min);
    }

    public int[] getEffectiveEndTime() {
        return this.mSettingManager.getEffectiveEndTime();
    }

    public void setEffectiveEndTime(int hour, int min) {
        this.mSettingManager.setEffectiveEndTime(hour, min);
    }

    public long[] getTelecomGroupId() {
        return this.mSettingManager.getTelecomGroupId();
    }

    public void setTelecomGroupId(long[] data) {
        this.mSettingManager.setTelecomGroupId(data);
    }

    public int getNotificationAppListFlag() {
        return this.mSettingManager.getNotificationAppListFlag();
    }

    public List<String> getNotificationAppList() {
        return this.mSettingManager.getNotificationAppList();
    }

    public void setNotificationAppList(int flag, List<String> list) {
        this.mSettingManager.setNotificationAppList(flag, list);
    }

    public int getMediaAppListFlag() {
        return this.mSettingManager.getMediaAppListFlag();
    }

    public List<String> getMediaAppList() {
        return this.mSettingManager.getMediaAppList();
    }

    public void setMediaAppList(int flag, List<String> list) {
        this.mSettingManager.setMediaAppList(flag, list);
    }

    public int getCurrentMediaLightStyle() {
        return this.mSettingManager.getCurrentMediaLightStyle();
    }

    public void setMediaLightStyle(int level) {
        this.mSettingManager.setMediaLightStyle(level);
    }

    public int getSceneEffectType(int id) {
        return this.mSettingManager.getSceneEffectType(id);
    }

    public void setEffectType(int id, int type) {
        this.mSettingManager.setEffectType(id, type);
    }

    public int getSceneEffectSubType(int id, int type) {
        return this.mSettingManager.getSceneEffectSubType(id, type);
    }

    public void setEffectSubType(int id, int type, int subType) {
        this.mSettingManager.setEffectSubType(id, type, subType);
    }

    public int getSceneSelectColor(int id, int type, int subType) {
        return this.mSettingManager.getSceneSelectColor(id, type, subType);
    }

    public void setSceneCollectColor(int id, int type, int subType, int colorIndex) {
        int ret = this.mSettingManager.setSceneCollectColor(id, type, subType, colorIndex);
        if (FeatureConfig.LIGHT_CASE == 6 && ret == 0 && id == 820) {
            SparseArray<Integer> color = getSettingConfigLightColor(id, 0, 0, colorIndex);
            int[] c = new int[4];
            if (color != null && color.size() > 0) {
                if (color.size() != 4) {
                    c[0] = color.valueAt(0).intValue();
                    c[1] = color.valueAt(0).intValue();
                    c[2] = color.valueAt(0).intValue();
                    c[3] = color.valueAt(0).intValue();
                } else {
                    for (int i = 0; i < 4; i++) {
                        c[i] = color.valueAt(i).intValue();
                    }
                }
            }
            if (this.mDBSetting != null) {
                this.mDBSetting.updateBootConfigReseverD(c);
            }
        }
    }

    public int[] getSceneSupportColors(int id, int type, int subType) {
        return this.mSettingManager.getSceneSupportColors(id, type, subType);
    }

    public void userChangeHandler(int userId) {
        this.mSettingManager.userChangeHandler(userId);
        this.mDBSetting.updateSettings(3);
    }

    public boolean checkAndUpdateMusicAppSingleVol(String pkg, int vol) {
        return this.mSettingManager.checkAndUpdateMusicAppSingleVol(pkg, vol);
    }

    public int getMusicAppVol(String pkg) {
        return this.mSettingManager.getMusicAppVol(pkg);
    }

    public void resetTimelimitStatus() {
        this.mSettingManager.resetTimelimitStatus();
    }

    public boolean getTimelimitStatus() {
        return this.mSettingManager.getTimelimitStatus();
    }

    public boolean shouldIgnoreIncoming(String number) {
        return this.mSettingManager.shouldIgnoreIncoming(number);
    }

    public boolean checkNotificationSupport(String tpkg) {
        return this.mSettingManager.checkNotificationSupport(tpkg);
    }

    public boolean checkMediaSupport(String pkg, int uid) {
        return this.mSettingManager.checkMediaSupport(pkg, uid);
    }
}
