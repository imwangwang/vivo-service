package com.vivo.services.vivolight;

import android.content.Context;
import android.util.SparseArray;
import com.android.server.location.scenedetect.VivoWeakSigSceneDetector;
import com.android.server.net.watchlist.vivonetevolve.netlimit.NetLimitAction;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorMonitor;
import com.vivo.services.vivolight.JsonParseUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import vivo.app.vivolight.ConstantDurSegment;
import vivo.app.vivolight.ParamsSegment;
import vivo.app.vivolight.SegmentBase;
import vivo.app.vivolight.VivoLightRecord;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class LightEffectV7Creator implements ILightCreator {
    public static final String TAG = "DynamicLight-LightCreatorV7";
    private Context mContext;
    private final SettingCommonHandler mSetting;
    private static final SparseArray<Integer> mGameCustomEffectTimes = new SparseArray<Integer>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.1
        {
            put(1603, 4);
            put(1604, 5);
            put(1609, 1);
            put(1610, 1);
            put(Vivo4DGameVibratorMonitor.SPEEDMOBILE_SWITCH_KEY, 1);
            put(Vivo4DGameVibratorMonitor.BGMI_SHOOT_KEY, 1);
            put(1806, 1);
        }
    };
    private static final Map<Integer, ArrayList<SegmentBase>> SEG_CONFIG_LIST_V5 = new HashMap<Integer, ArrayList<SegmentBase>>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2
        {
            put(30000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.1
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 770}, 65535, -1, true, 5));
                }
            });
            put(Integer.valueOf(VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME), new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.2
                {
                    add(new ParamsSegment(new int[]{2100, 770, 2100, 1040}, 65280, -1, true, 5));
                }
            });
            put(50000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.3
                {
                    add(new ParamsSegment(new int[]{0, 130, 0, 380}, 16776960, -1, true, 1));
                }
            });
            put(50100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.4
                {
                    add(new ParamsSegment(new int[]{0, 130, 0, 380}, 16776960, -1, true, 5));
                }
            });
            put(51100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.5
                {
                    add(new ParamsSegment(new int[]{1040, 40, 1040, 770}, 16711935, -1, true, 2));
                }
            });
            put(51200, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.6
                {
                    add(new ConstantDurSegment(16711935, 10000));
                }
            });
            put(51300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.7
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 770}, NetLimitAction.INTERVEAL_WRITE_MASK, -1, true, 2));
                }
            });
            put(51400, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.8
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 770}, NetLimitAction.INTERVEAL_WRITE_MASK, -1, true, 2));
                }
            });
            put(71010, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.9
                {
                    add(new ParamsSegment(new int[]{0, 130, 0, 260}, 255, 712, true, 1));
                    add(new ParamsSegment(new int[]{0, 130, 0, 260}, 16711935, 713, true, 1));
                }
            });
            put(71011, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.10
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 255, 714, true, 1));
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 16711935, 715, true, 1));
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 255, 716, true, 1));
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 16711935, 717, true, 1));
                }
            });
            put(71012, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.11
                {
                    add(new ParamsSegment(new int[]{1040, 260, 1040, 660}, 255, 711, true, 1));
                    add(new ParamsSegment(new int[]{1040, 260, 1040, 660}, 16711935, 711, true, 1));
                }
            });
            put(81000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.12
                {
                    add(new ParamsSegment(new int[]{2100, 770, 2100, 1040}, 65535, 3L, true, 5));
                }
            });
            put(81100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.13
                {
                    add(new ParamsSegment(new int[]{380, 40, 770, 500}, 65535, 3L, true, 5));
                }
            });
            put(150100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.14
                {
                    add(new ParamsSegment(new int[]{260, 40, 380, 500}, 16776960, 4L, true, 1));
                }
            });
            put(150200, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.15
                {
                    add(new ParamsSegment(new int[]{260, 40, 380, 500}, 16776960, 4L, true, 1));
                }
            });
            put(150300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.16
                {
                    add(new ParamsSegment(new int[]{380, 40, 770, 500}, 65280, 3L, true, 1));
                }
            });
            put(150400, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.17
                {
                    add(new ParamsSegment(new int[]{380, 40, 770, 500}, 255, 3L, true, 1));
                }
            });
            put(150500, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.18
                {
                    add(new ParamsSegment(new int[]{380, 40, 770, 500}, 16723200, 3L, true, 1));
                }
            });
            put(150600, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV7Creator.2.19
                {
                    add(new ParamsSegment(new int[]{380, 40, 770, 500}, NetLimitAction.INTERVEAL_WRITE_MASK, 3L, true, 1));
                }
            });
        }
    };

    public LightEffectV7Creator(Context ctx, SettingCommonHandler setting) {
        this.mContext = ctx;
        this.mSetting = setting;
    }

    @Override // com.vivo.services.vivolight.ILightCreator
    public void setMusicSegments(VivoLightRecord r, boolean reset) {
        if (reset) {
            r.setRepeatIdx(-1);
            r.playSegIndex = 0;
            if (r.getSegments().size() > 0) {
                r.getSegments().clear();
            }
        }
        updateConfigRecordInfo(r);
    }

    @Override // com.vivo.services.vivolight.ILightCreator
    public void updateChargeSegments(VivoLightRecord r, int stage) {
        r.setLocalExtra(stage);
        r.setRepeatIdx(-1);
        r.playSegIndex = 0;
        if (r.getSegments().size() > 0) {
            r.getSegments().clear();
        }
        updateConfigRecordInfo(r);
    }

    /* JADX WARN: Removed duplicated region for block: B:66:0x01eb  */
    /* JADX WARN: Removed duplicated region for block: B:67:0x01ed  */
    /* JADX WARN: Removed duplicated region for block: B:72:0x0214  */
    @Override // com.vivo.services.vivolight.ILightCreator
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public int updateConfigRecordInfo(vivo.app.vivolight.VivoLightRecord r30) {
        /*
            Method dump skipped, instructions count: 648
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.vivolight.LightEffectV7Creator.updateConfigRecordInfo(vivo.app.vivolight.VivoLightRecord):int");
    }

    @Override // com.vivo.services.vivolight.ILightCreator
    public String getSceneDefaultConfig(int lightType, int type, int subType) {
        int queryId = (lightType * 100) + (type * 10) + subType;
        ArrayList<SegmentBase> segList = SEG_CONFIG_LIST_V5.get(Integer.valueOf(queryId));
        if (segList == null) {
            VSlog.d(TAG, "Not config segment info for queryId=" + queryId);
            return null;
        }
        ArrayList<JsonParseUtil.UiConfigInfo> es = new ArrayList<>();
        for (int i = 0; i < segList.size(); i++) {
            int mode = segList.get(i).getMode();
            switch (mode) {
                case 2:
                    ParamsSegment p = segList.get(i);
                    JsonParseUtil.UiConfigInfo e = new JsonParseUtil.UiConfigInfo();
                    e.type = p.getSegmentType();
                    e.cycle = -1 > 0 ? -1 : p.getCycle();
                    int cc = SettingCommonHandler.getRgbUiColor(p.getColorArgb());
                    e.array.add(Integer.valueOf(cc));
                    es.add(e);
                    break;
            }
        }
        int i2 = es.size();
        if (i2 <= 0) {
            return null;
        }
        return JsonParseUtil.createUiConfigInfoJson(es);
    }

    private static int getGameCustomModeTimes(int lightType) {
        Integer i = mGameCustomEffectTimes.get(lightType);
        if (i == null) {
            return 3;
        }
        return i.intValue();
    }
}
