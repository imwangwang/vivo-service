package com.vivo.services.vivolight;

import android.content.Context;
import android.util.SparseArray;
import com.vivo.services.rms.ProcessList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import vivo.app.vivolight.ParamsSegment;
import vivo.app.vivolight.PrebakeSegment;
import vivo.app.vivolight.SegmentBase;
import vivo.app.vivolight.VivoLightRecord;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class LightEffectV3Creator implements ILightCreator {
    private static final Map<Integer, ArrayList<SegmentBase>> SEG_CONFIG_LIST_V3 = new HashMap<Integer, ArrayList<SegmentBase>>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1
        {
            put(299, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.1
                {
                    add(new PrebakeSegment(299, false, 0));
                }
            });
            put(300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.2
                {
                    add(new PrebakeSegment(300, true, 5));
                }
            });
            put(400, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.3
                {
                    add(new PrebakeSegment(400, false, 0));
                }
            });
            put(500, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.4
                {
                    add(new PrebakeSegment(500, true, 1));
                }
            });
            put(501, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.5
                {
                    add(new PrebakeSegment(501, true, 5));
                }
            });
            put(600, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.6
                {
                    add(new PrebakeSegment(400, true, 5));
                }
            });
            put(601, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.7
                {
                    add(new PrebakeSegment(300, true, 5));
                }
            });
            put(Integer.valueOf(ProcessList.PREVIOUS_APP_ADJ), new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.8
                {
                    add(new ParamsSegment(new int[]{1040, 260, 1040, 660}, 255, 711, true, 5));
                }
            });
            put(701, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.9
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 255, 714, true, 1));
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 16711935, 715, true, 1));
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 255, 716, true, 1));
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 16711935, 717, true, 1));
                }
            });
            put(702, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV3Creator.1.10
                {
                    add(new ParamsSegment(new int[]{0, 130, 0, 260}, 255, 712, true, 1));
                    add(new ParamsSegment(new int[]{0, 130, 0, 260}, 16711935, 713, true, 1));
                }
            });
        }
    };
    public static final String TAG = "DynamicLight-LightCreatorV3";
    private Context mContext;
    private final SettingCommonHandler mSetting;

    public LightEffectV3Creator(Context ctx, SettingCommonHandler setting) {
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
    public int updateConfigRecordInfo(VivoLightRecord r) {
        int i;
        int i2;
        boolean defaultstatus = false;
        boolean cycleFlag = r.getCycleFlag();
        int time = r.getDuration();
        int size = r.getSegments().size();
        if (size > 0) {
            return 0;
        }
        int queryId = r.getLightType();
        if (queryId == 710) {
            int type = this.mSetting.getCurrentMediaLightStyle();
            switch (type) {
                case 0:
                    queryId = 702;
                    break;
                case 1:
                    queryId = 701;
                    break;
                case 2:
                    queryId = ProcessList.PREVIOUS_APP_ADJ;
                    break;
                default:
                    queryId = 701;
                    break;
            }
        }
        ArrayList<SegmentBase> segList = SEG_CONFIG_LIST_V3.get(Integer.valueOf(queryId));
        if (segList == null) {
            VSlog.e(TAG, "Not config segment info for queryId=" + queryId);
            return -1;
        }
        int i3 = 1;
        if (cycleFlag && time < 1) {
            VSlog.e(TAG, "Invalid params, use default effect config, cycleFlag=" + cycleFlag + ", time=" + time);
            defaultstatus = true;
        } else if (!cycleFlag && time < 0) {
            VSlog.e(TAG, "Invalid params, use default effect config, cycleFlag=" + cycleFlag + ", time=" + time);
            defaultstatus = true;
        }
        if (defaultstatus && r.getLightType() == 400 && FeatureConfig.LIGHT_CASE == 4) {
            cycleFlag = true;
            time = 3;
            defaultstatus = false;
        }
        int len = segList.size();
        if (len > 1 && !defaultstatus) {
            if (cycleFlag) {
                if (time > 1) {
                    r.setRepeatIdx(0);
                    r.repeatCount = time;
                }
            } else {
                r.setRepeatIdx(0);
                r.repeatCount = 86400;
            }
        }
        int i4 = 0;
        while (i4 < len) {
            ParamsSegment paramsSegment = (SegmentBase) segList.get(i4);
            switch (paramsSegment.getMode()) {
                case 1:
                    i = i4;
                    PrebakeSegment pseg = (PrebakeSegment) paramsSegment;
                    SparseArray<Integer> color = new SparseArray<>();
                    color.put(0, 0);
                    if (len != 1 || defaultstatus) {
                        i2 = 1;
                        r.addSegment(new PrebakeSegment(pseg, 15, color));
                        break;
                    } else {
                        i2 = 1;
                        r.addSegment(new PrebakeSegment(pseg, 15, color, cycleFlag, time));
                        break;
                    }
                case 2:
                    ParamsSegment pseg2 = paramsSegment;
                    if (len != i3 || defaultstatus) {
                        i = i4;
                        r.addSegment(new ParamsSegment(pseg2, 15, 0));
                    } else {
                        i = i4;
                        r.addSegment(new ParamsSegment(pseg2, 15, 0, cycleFlag, time));
                    }
                    i2 = 1;
                    break;
                default:
                    VSlog.e(TAG, "Invalid config segment info for mode=" + paramsSegment.getMode());
                    return -1;
            }
            i4 = i + 1;
            i3 = i2;
        }
        return 0;
    }
}
