package com.vivo.services.vivolight;

import android.content.Context;
import android.util.SparseArray;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.vivolight.JsonParseUtil;
import java.util.HashMap;
import vendor.pixelworks.hardware.display.VendorConfig;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SettingManagerV6Util extends AbsSettingManagerUtil {
    public static final int CHARGE_AUTO_100_PER_IDX = 3;
    public static final int CHARGE_AUTO_20_PER_IDX = 0;
    public static final int CHARGE_AUTO_50_PER_IDX = 1;
    public static final int CHARGE_AUTO_80_PER_IDX = 2;
    public static final int CHARGE_AUTO_FULL_PER_IDX = 4;
    private static final int GAME_COLOR_NUM = 12;
    private static final int MUSIC_COLOR_NUM = 13;
    private static final int SINGLE_COLOR_NUM = 12;
    private static final int[] SINGEL_UI_COLOR_LIST = {16777215, 0, 16757311, 0, 15583549, 0, 16744053, 0, 6277768, 0, 6542537, 0, 6401535, 0, 14191359, 0, 16748735, 0, 16760994, 16744053, 16760994, 16744053, 16760994, 0, 14191359, 16777215, 14191359, 6401535, 14191359, 0, 12517372, 16748735, 12517372, 16748735, 12517372, 0};
    private static final int[] MUSIC_UI_COLOR_LIST = {16777215, 0, 16757311, 0, 15583549, 0, 16744053, 0, 6277768, 0, 6542537, 0, 6401535, 0, 14191359, 0, 16748735, 0, 16760994, 16744053, 16760994, 16744053, 16760994, 0, 14191359, 16777215, 14191359, 6401535, 14191359, 0, 12517372, 16748735, 12517372, 16748735, 12517372, 0, 6401535, 6277768, 15583549, 16744053, 16748735, 14191359, 0};
    private static final int[] GAME_UI_COLOR_LIST = {16777215, 0, 16757311, 0, 15583549, 0, 16744053, 0, 6277768, 0, 6542537, 0, 6401535, 0, 14191359, 0, 16748735, 0, 16760994, 16744053, 16760994, 16744053, 16760994, 0, 14191359, 16777215, 14191359, 6401535, 14191359, 0, 12517372, 16748735, 12517372, 16748735, 12517372, 0};
    private static final int[] SINGEL_COLOR_LIST = {11176038, 0, 16731392, 0, 16747520, 0, 16715008, 0, 1769216, 0, 3407693, 0, 1730303, 0, 10027263, 0, 16718362, 0, 16715008, 16721408, 16715008, 16721408, 0, 11176038, 10027263, 1730303, 10027263, 0, 16718362, 11796479, 16718362, 11796479, 0};
    private static final int[] MUSIC_COLOR_LIST = {11176038, 0, 16731392, 0, 16747520, 0, 16715008, 0, 1769216, 0, 3407693, 0, 1730303, 0, 10027263, 0, 16718362, 0, 16715008, 16721408, 16715008, 16721408, 0, 11176038, 10027263, 1730303, 10027263, 0, 16718362, 11796479, 16718362, 11796479, 0, 1730303, 1769216, 16747520, 16715008, 16718362, 10027263, 0};
    private static final int[] GAME_COLOR_LIST = {11176038, 0, 16731392, 0, 16747520, 0, 16715008, 0, 1769216, 0, 3407693, 0, 1730303, 0, 10027263, 0, 16718362, 0, 16715008, 16721408, 16715008, 16721408, 0, 11176038, 10027263, 1730303, 10027263, 0, 16718362, 11796479, 16718362, 11796479, 0};
    public static final int[] CHARGE_AUTO_COLOR_LIST = {16715008, 16731392, 16747520, 1730303, 1769216};
    public static final HashMap<Integer, Integer> RGB_UI_MAP = new HashMap<Integer, Integer>() { // from class: com.vivo.services.vivolight.SettingManagerV6Util.1
        {
            put(11176038, 16777215);
            put(16731392, 16757311);
            put(16747520, 15583549);
            put(16715008, 16744053);
            put(1769216, 6277768);
            put(3407693, 6542537);
            put(1730303, 6401535);
            put(10027263, 14191359);
            put(16718362, 16748735);
            put(16721408, 16760994);
            put(11796479, 12517372);
        }
    };

    public SettingManagerV6Util(Context context, VivoLightManagerService service) {
        super(context, service);
    }

    public static SparseArray<Integer> getSettingChargeAutoLightColor(int level) {
        if (level < 0 || level >= CHARGE_AUTO_COLOR_LIST.length) {
            level = 0;
        }
        SparseArray<Integer> argb = new SparseArray<>(4);
        argb.put(0, Integer.valueOf(CHARGE_AUTO_COLOR_LIST[level]));
        return argb;
    }

    public static SparseArray<Integer> getSettingConfigLightColor(int lightType, int type, int subtype, int colorIdx) {
        VSlog.d(AbsSettingManagerUtil.TAG, "lightType=" + lightType + " type=" + type + " subtype=" + subtype + " colorIdx=" + colorIdx);
        if (colorIdx < 0) {
            return new SparseArray<>();
        }
        if (lightType == 710) {
            int idx = -1;
            int i = 0;
            int beginIdx = 0;
            int destIdx = colorIdx - 1;
            if (destIdx >= 0) {
                while (true) {
                    if (i >= MUSIC_COLOR_LIST.length) {
                        break;
                    }
                    if (MUSIC_COLOR_LIST[i] != 0 || (idx = idx + 1) != destIdx) {
                        i++;
                    } else {
                        beginIdx = i + 1;
                        break;
                    }
                }
            } else {
                beginIdx = 0;
            }
            SparseArray<Integer> argb = new SparseArray<>(8);
            int k = 0;
            for (int j = beginIdx; j < MUSIC_COLOR_LIST.length && MUSIC_COLOR_LIST[j] != 0; j++) {
                argb.put(k, Integer.valueOf(MUSIC_COLOR_LIST[j]));
                k++;
            }
            return argb;
        }
        if (lightType > 1000) {
            if (type != 1) {
                return new SparseArray<>();
            }
            int idx2 = -1;
            int i2 = 0;
            int beginIdx2 = 0;
            int destIdx2 = colorIdx - 1;
            if (destIdx2 >= 0) {
                while (true) {
                    if (i2 >= GAME_COLOR_LIST.length) {
                        break;
                    }
                    if (GAME_COLOR_LIST[i2] != 0 || (idx2 = idx2 + 1) != destIdx2) {
                        i2++;
                    } else {
                        beginIdx2 = i2 + 1;
                        break;
                    }
                }
            } else {
                beginIdx2 = 0;
            }
            SparseArray<Integer> argb2 = new SparseArray<>(8);
            int k2 = 0;
            for (int j2 = beginIdx2; j2 < GAME_COLOR_LIST.length && GAME_COLOR_LIST[j2] != 0; j2++) {
                argb2.put(k2, Integer.valueOf(GAME_COLOR_LIST[j2]));
                k2++;
            }
            return argb2;
        }
        if (subtype >= 0) {
            int idx3 = -1;
            int i3 = 0;
            int beginIdx3 = 0;
            int destIdx3 = colorIdx - 1;
            if (destIdx3 >= 0) {
                while (true) {
                    if (i3 >= SINGEL_COLOR_LIST.length) {
                        break;
                    }
                    if (SINGEL_COLOR_LIST[i3] != 0 || (idx3 = idx3 + 1) != destIdx3) {
                        i3++;
                    } else {
                        beginIdx3 = i3 + 1;
                        break;
                    }
                }
            } else {
                beginIdx3 = 0;
            }
            SparseArray<Integer> argb3 = new SparseArray<>(8);
            int k3 = 0;
            for (int j3 = beginIdx3; j3 < SINGEL_COLOR_LIST.length && SINGEL_COLOR_LIST[j3] != 0; j3++) {
                argb3.put(k3, Integer.valueOf(SINGEL_COLOR_LIST[j3]));
                k3++;
            }
            return argb3;
        }
        return new SparseArray<>();
    }

    @Override // com.vivo.services.vivolight.AbsSettingManagerUtil
    public int getSceneEffectType(int id) {
        VSlog.d(AbsSettingManagerUtil.TAG, "getSceneEffectType, id=" + id);
        synchronized (this.mLock) {
            JsonParseUtil.LightEffect le = this.mConfig.getLightEffect(id);
            if (le == null) {
                VSlog.e(AbsSettingManagerUtil.TAG, "getSceneEffectType effect error");
                return -1;
            }
            return le.type;
        }
    }

    @Override // com.vivo.services.vivolight.AbsSettingManagerUtil
    public int getSceneEffectSubType(int id, int type) {
        VSlog.d(AbsSettingManagerUtil.TAG, "getSceneEffectSubType, id=" + id + " type=" + type);
        synchronized (this.mLock) {
            JsonParseUtil.LightEffect le = this.mConfig.getLightEffect(id);
            if (le == null) {
                VSlog.e(AbsSettingManagerUtil.TAG, "getSceneEffectSubType effect error");
                return -1;
            }
            if (type == 0) {
                return le.defaultSubtype;
            }
            if (type != 1) {
                return 0;
            }
            return le.customSubtype;
        }
    }

    @Override // com.vivo.services.vivolight.AbsSettingManagerUtil
    public int getSceneSelectColor(int id, int type, int subType) {
        VSlog.d(AbsSettingManagerUtil.TAG, "getSceneSelectColor, id=" + id + " type=" + type + " subType=" + subType);
        synchronized (this.mLock) {
            JsonParseUtil.LightEffect eff = this.mConfig.getLightEffect(id);
            if (eff == null) {
                VSlog.e(AbsSettingManagerUtil.TAG, "getSceneSelectColor effect error");
                return -1;
            }
            if (type == 0) {
                return eff.defaultColorIdx;
            }
            if (type != 1) {
                return 0;
            }
            return eff.customColorIdx;
        }
    }

    @Override // com.vivo.services.vivolight.AbsSettingManagerUtil
    public int[] getSceneSupportColors(int id, int type, int subType) {
        VSlog.d(AbsSettingManagerUtil.TAG, "getSceneSupportColors, id=" + id + " type=" + type + " subType=" + subType);
        if (id == 710) {
            return MUSIC_UI_COLOR_LIST;
        }
        if (id > 1000) {
            return GAME_UI_COLOR_LIST;
        }
        if (type == 0) {
            return SINGEL_UI_COLOR_LIST;
        }
        if (type == 1) {
            return SINGEL_UI_COLOR_LIST;
        }
        return new int[0];
    }

    @Override // com.vivo.services.vivolight.AbsSettingManagerUtil
    public void setEffectType(int id, int type) {
        VSlog.d(AbsSettingManagerUtil.TAG, "setEffectType, id=" + id + " type=" + type);
        synchronized (this.mLock) {
            JsonParseUtil.LightEffect eff = this.mConfig.getLightEffect(id);
            if (eff == null) {
                VSlog.e(AbsSettingManagerUtil.TAG, "setEffectType effect error");
                return;
            }
            if (id < 1000 && id != 710 && id != 502 && type != 0) {
                VSlog.e(AbsSettingManagerUtil.TAG, "setEffectType type error");
                return;
            }
            int temp = eff.type;
            eff.type = type;
            if (eff.type != temp) {
                JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
            }
        }
    }

    @Override // com.vivo.services.vivolight.AbsSettingManagerUtil
    public void setEffectSubType(int id, int type, int subType) {
        VSlog.e(AbsSettingManagerUtil.TAG, "setEffectSubType, id=" + id + " type=" + type + " subType=" + subType);
        boolean changeFlag = false;
        synchronized (this.mLock) {
            JsonParseUtil.LightEffect eff = this.mConfig.getLightEffect(id);
            if (eff == null) {
                VSlog.e(AbsSettingManagerUtil.TAG, "setEffectSubType effect error");
                return;
            }
            if (type == 0) {
                if (id >= 1600 && !FeatureConfig.IS_EX_PROJECT) {
                    if (subType < 0) {
                        VSlog.e(AbsSettingManagerUtil.TAG, "setEffectSubType invalid subType " + subType + " id=" + id);
                        return;
                    }
                } else if (subType != 0) {
                    VSlog.e(AbsSettingManagerUtil.TAG, "setEffectSubType invalid subType " + subType + " id=" + id);
                    return;
                }
                int temp = eff.defaultSubtype;
                eff.defaultSubtype = subType;
                if (temp != eff.defaultSubtype) {
                    changeFlag = true;
                }
            } else {
                if (subType < 0) {
                    VSlog.e(AbsSettingManagerUtil.TAG, "setEffectSubType invalid subType " + subType + " id=" + id);
                    return;
                }
                int temp2 = eff.customSubtype;
                eff.customSubtype = subType;
                if (temp2 != eff.customSubtype) {
                    changeFlag = true;
                }
            }
            if (changeFlag) {
                JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
            }
            if (changeFlag) {
                if (id == 710) {
                    this.mService.updateMediaRecord(0);
                } else if (id == 502) {
                    this.mService.updateMoodRecord(0);
                }
            }
        }
    }

    @Override // com.vivo.services.vivolight.AbsSettingManagerUtil
    public int setSceneCollectColor(int id, int type, int subType, int colorIndex) {
        boolean changeFlag;
        int chargeId;
        VSlog.e(AbsSettingManagerUtil.TAG, "setSceneCollectColor, id=" + id + " type=" + type + " subType=" + subType + " colorIndex=" + colorIndex);
        synchronized (this.mLock) {
            JsonParseUtil.LightEffect eff = this.mConfig.getLightEffect(id);
            if (eff == null) {
                VSlog.e(AbsSettingManagerUtil.TAG, "setSceneCollectColor effect error");
                return -1;
            }
            if (id == 710) {
                if (colorIndex < 0 || colorIndex >= 13) {
                    VSlog.e(AbsSettingManagerUtil.TAG, "setSceneCollectColor invalid music colorIndex=" + colorIndex);
                    return -1;
                }
            } else if (id > 1000) {
                if (colorIndex < 0 || colorIndex >= 12) {
                    VSlog.e(AbsSettingManagerUtil.TAG, "setSceneCollectColor invalid game colorIndex=" + colorIndex);
                    return -1;
                }
            } else {
                if (colorIndex >= 0) {
                    if (colorIndex >= 12) {
                    }
                }
                VSlog.e(AbsSettingManagerUtil.TAG, "setSceneCollectColor invalid single colorIndex=" + colorIndex);
                return -1;
            }
            if (type == 0) {
                changeFlag = eff.defaultColorIdx != colorIndex;
                eff.defaultColorIdx = colorIndex;
            } else {
                changeFlag = eff.customColorIdx != colorIndex;
                eff.customColorIdx = colorIndex;
            }
            if (changeFlag) {
                JsonParseUtil.ConfigParams.storeConfigParamsToJsonFile(this.mConfig, this.mCurrentUserId);
            }
            if (changeFlag) {
                if (FeatureConfig.supportChargeLightType() == 2) {
                    chargeId = VendorConfig.TYPE_MAX;
                } else {
                    chargeId = ProcessList.SERVICE_B_ADJ;
                }
                if (id == 710) {
                    this.mService.updateMediaRecord(1);
                } else if (id == chargeId) {
                    this.mService.updateChargeLight(1);
                } else if (id == 502) {
                    this.mService.updateMoodRecord(1);
                }
            }
            return 0;
        }
    }
}
