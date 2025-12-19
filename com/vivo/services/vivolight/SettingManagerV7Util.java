package com.vivo.services.vivolight;

import android.content.Context;
import android.util.SparseArray;
import com.android.server.net.watchlist.vivonetevolve.netlimit.NetLimitAction;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.vivolight.JsonParseUtil;
import java.util.HashMap;
import vendor.pixelworks.hardware.display.VendorConfig;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class SettingManagerV7Util extends AbsSettingManagerUtil {
    private static final int GAME_COLOR_NUM = 6;
    private static final int MUSIC_COLOR_NUM = 7;
    private static final int SINGLE_COLOR_NUM = 6;
    private static final int[] SINGEL_UI_COLOR_LIST = {3145727, 0, 16054445, 0, 16741749, 0, 6750054, 0, 6401535, 0, 14191359, 0};
    private static final int[] MUSIC_UI_COLOR_LIST = {3145727, 0, 16054445, 0, 16741749, 0, 6750054, 0, 6401535, 0, 14191359, 0, 6401535, 14191359, 0};
    private static final int[] SINGEL_COLOR_LIST = {65535, 0, 16776960, 0, NetLimitAction.INTERVEAL_WRITE_MASK, 0, 65280, 0, 255, 0, 16711935, 0};
    private static final int[] MUSIC_COLOR_LIST = {65535, 0, 16776960, 0, NetLimitAction.INTERVEAL_WRITE_MASK, 0, 65280, 0, 255, 0, 16711935, 0, 255, 16711935, 0};
    public static final HashMap<Integer, Integer> RGB_UI_MAP = new HashMap<Integer, Integer>() { // from class: com.vivo.services.vivolight.SettingManagerV7Util.1
        {
            put(65535, 3145727);
            put(16776960, 16054445);
            put(Integer.valueOf(NetLimitAction.INTERVEAL_WRITE_MASK), 16741749);
            put(65280, 6750054);
            put(255, 6401535);
            put(16711935, 14191359);
            put(16723200, 16757311);
        }
    };

    public SettingManagerV7Util(Context context, VivoLightManagerService service) {
        super(context, service);
    }

    public static SparseArray<Integer> getSettingConfigLightColor(int lightType, int type, int subtype, int colorIdx) {
        VSlog.d(AbsSettingManagerUtil.TAG, "V7 lightType=" + lightType + " type=" + type + " subtype=" + subtype + " colorIdx=" + colorIdx);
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
        if (subtype >= 0) {
            int idx2 = -1;
            int i2 = 0;
            int beginIdx2 = 0;
            int destIdx2 = colorIdx - 1;
            if (destIdx2 >= 0) {
                while (true) {
                    if (i2 >= SINGEL_COLOR_LIST.length) {
                        break;
                    }
                    if (SINGEL_COLOR_LIST[i2] != 0 || (idx2 = idx2 + 1) != destIdx2) {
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
            for (int j2 = beginIdx2; j2 < SINGEL_COLOR_LIST.length && SINGEL_COLOR_LIST[j2] != 0; j2++) {
                argb2.put(k2, Integer.valueOf(SINGEL_COLOR_LIST[j2]));
                k2++;
            }
            return argb2;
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
            if (changeFlag && id == 710) {
                this.mService.updateMediaRecord(0);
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
                if (colorIndex < 0 || colorIndex >= 7) {
                    VSlog.e(AbsSettingManagerUtil.TAG, "setSceneCollectColor invalid music colorIndex=" + colorIndex);
                    return -1;
                }
            } else if (id > 1000) {
                if (colorIndex < 0 || colorIndex >= 6) {
                    VSlog.e(AbsSettingManagerUtil.TAG, "setSceneCollectColor invalid game colorIndex=" + colorIndex);
                    return -1;
                }
            } else {
                if (colorIndex >= 0) {
                    if (colorIndex >= 6) {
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
                }
            }
            return 0;
        }
    }
}
