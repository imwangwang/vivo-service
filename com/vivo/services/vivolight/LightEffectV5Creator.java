package com.vivo.services.vivolight;

import android.content.Context;
import android.util.SparseArray;
import com.android.server.net.watchlist.vivonetevolve.netlimit.NetLimitAction;
import com.vivo.services.rms.ProcessList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import vendor.pixelworks.hardware.display.VendorConfig;
import vivo.app.vivolight.ConstantDurSegment;
import vivo.app.vivolight.ParamsSegment;
import vivo.app.vivolight.PrebakeSegment;
import vivo.app.vivolight.SegmentBase;
import vivo.app.vivolight.VivoLightRecord;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class LightEffectV5Creator implements ILightCreator {
    private static final Map<Integer, ArrayList<SegmentBase>> SEG_CONFIG_LIST_V5 = new HashMap<Integer, ArrayList<SegmentBase>>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1
        {
            put(300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.1
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 770}, 65535, -1, true, 5));
                }
            });
            put(400, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.2
                {
                    add(new ParamsSegment(new int[]{2100, 770, 2100, 1040}, 65280, -1, false, 0));
                }
            });
            put(500, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.3
                {
                    add(new ParamsSegment(new int[]{0, 130, 0, 380}, 16776960, -1, true, 1));
                }
            });
            put(501, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.4
                {
                    add(new ParamsSegment(new int[]{0, 130, 0, 380}, 16776960, -1, true, 5));
                }
            });
            put(Integer.valueOf(VendorConfig.TYPE_MAX), new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.5
                {
                    add(new ParamsSegment(new int[]{1040, 40, 1040, 770}, 16711935, -1, true, 5));
                }
            });
            put(512, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.6
                {
                    add(new ConstantDurSegment(16711935, 0));
                }
            });
            put(513, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.7
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 770}, NetLimitAction.INTERVEAL_WRITE_MASK, -1, true, 5));
                }
            });
            put(600, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.8
                {
                    add(new ParamsSegment(new int[]{2100, 770, 2100, 1040}, 65280, -1, true, 5));
                }
            });
            put(601, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.9
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 770}, 65535, -1, true, 5));
                }
            });
            put(602, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.10
                {
                    add(new ParamsSegment(new int[]{1040, 40, 1040, 770}, 16711935, -1, true, 5));
                }
            });
            put(603, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.11
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 770}, NetLimitAction.INTERVEAL_WRITE_MASK, -1, true, 5));
                }
            });
            put(Integer.valueOf(ProcessList.PREVIOUS_APP_ADJ), new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.12
                {
                    add(new ParamsSegment(new int[]{1040, 260, 1040, 660}, 255, 711, true, 5));
                }
            });
            put(701, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.13
                {
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 255, 714, true, 1));
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 16711935, 715, true, 1));
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 255, 716, true, 1));
                    add(new ParamsSegment(new int[]{0, 260, 0, 260}, 16711935, 717, true, 1));
                }
            });
            put(702, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectV5Creator.1.14
                {
                    add(new ParamsSegment(new int[]{0, 130, 0, 260}, 255, 712, true, 1));
                    add(new ParamsSegment(new int[]{0, 130, 0, 260}, 16711935, 713, true, 1));
                }
            });
        }
    };
    public static final String TAG = "DynamicLight-LightCreatorV5";
    private Context mContext;
    private final SettingCommonHandler mSetting;

    public LightEffectV5Creator(Context ctx, SettingCommonHandler setting) {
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
        int queryId;
        int i;
        int strengthScale;
        String str;
        int size;
        int size2;
        boolean defaultstatus;
        boolean defaultstatus2 = false;
        boolean cycleFlag = r.getCycleFlag();
        int time = r.getDuration();
        int len = r.getSegments().size();
        if (len > 0) {
            return 0;
        }
        int queryId2 = r.getLightType();
        if (queryId2 == 710) {
            int type = this.mSetting.getCurrentMediaLightStyle();
            switch (type) {
                case 0:
                    queryId = 702;
                    break;
                case 1:
                    queryId = 701;
                    break;
                case 2:
                    queryId = 700;
                    break;
                default:
                    queryId = 701;
                    break;
            }
        } else {
            queryId = queryId2;
        }
        ArrayList<SegmentBase> segList = SEG_CONFIG_LIST_V5.get(Integer.valueOf(queryId));
        String str2 = TAG;
        if (segList == null) {
            VSlog.e(TAG, "Not config segment info for queryId=" + queryId);
            return -1;
        }
        int i2 = 1;
        if (cycleFlag && time < 1) {
            VSlog.e(TAG, "Invalid params, use default effect config, cycleFlag=" + cycleFlag + ", time=" + time);
            defaultstatus2 = true;
        } else if (!cycleFlag && time < 0) {
            VSlog.e(TAG, "Invalid params, use default effect config, cycleFlag=" + cycleFlag + ", time=" + time);
            defaultstatus2 = true;
        }
        int len2 = segList.size();
        if (len2 > 1 && !defaultstatus2) {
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
        int strengthScale2 = 100;
        int i3 = 0;
        while (i3 < len2) {
            ParamsSegment paramsSegment = (SegmentBase) segList.get(i3);
            switch (paramsSegment.getMode()) {
                case 1:
                    i = i3;
                    strengthScale = strengthScale2;
                    int i4 = i2;
                    str = str2;
                    size = len;
                    size2 = len2;
                    PrebakeSegment pseg = (PrebakeSegment) paramsSegment;
                    SparseArray<Integer> color = new SparseArray<>();
                    color.put(0, 0);
                    if (size2 == i4 && !defaultstatus2) {
                        defaultstatus = defaultstatus2;
                        r.addSegment(new PrebakeSegment(pseg, strengthScale, color, cycleFlag, time));
                        break;
                    } else {
                        defaultstatus = defaultstatus2;
                        r.addSegment(new PrebakeSegment(pseg, strengthScale, color));
                        break;
                    }
                case 2:
                    ParamsSegment pseg2 = paramsSegment;
                    if (len2 != i2 || defaultstatus2) {
                        i = i3;
                        str = str2;
                        size = len;
                        size2 = len2;
                        strengthScale = strengthScale2;
                        r.addSegment(new ParamsSegment(pseg2, strengthScale, 0));
                    } else {
                        i = i3;
                        size = len;
                        size2 = len2;
                        str = str2;
                        r.addSegment(new ParamsSegment(pseg2, strengthScale2, 0, cycleFlag, time));
                        strengthScale = strengthScale2;
                    }
                    defaultstatus = defaultstatus2;
                    break;
                default:
                    VSlog.e(str2, "Invalid config segment info for mode=" + paramsSegment.getMode());
                    return -1;
            }
            i3 = i + 1;
            len2 = size2;
            strengthScale2 = strengthScale;
            defaultstatus2 = defaultstatus;
            len = size;
            str2 = str;
            i2 = 1;
        }
        return 0;
    }
}
