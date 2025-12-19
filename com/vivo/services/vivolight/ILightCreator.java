package com.vivo.services.vivolight;

import com.vivo.services.vivolight.JsonParseUtil;
import java.util.List;
import vivo.app.vivolight.FlowingSegment;
import vivo.app.vivolight.LightSingle;
import vivo.app.vivolight.MarqueeSegment;
import vivo.app.vivolight.ParamsSegment;
import vivo.app.vivolight.VivoLightRecord;

/* loaded from: classes.dex */
public interface ILightCreator {
    public static final int ALL_LIGHTS_ID = -1;
    public static final int C_MODE_VLIGHT_ALWAYS_ON = 3;
    public static final int C_MODE_VLIGHT_FLOWING = 5;
    public static final int C_MODE_VLIGHT_MARQUEE = 4;
    public static final int C_MODE_VLIGHT_PARAMS = 2;
    public static final int C_MODE_VLIGHT_PREBAKED = 1;
    public static final int DEFAULT_AMP = 255;
    public static final int INITIAL_VALUE = -1;

    void setMusicSegments(VivoLightRecord vivoLightRecord, boolean z);

    int updateConfigRecordInfo(VivoLightRecord vivoLightRecord);

    default void updateChargeSegments(VivoLightRecord r, int stage) {
    }

    default String getSceneDefaultConfig(int lightType, int type, int subType) {
        return null;
    }

    default void updateMoodSegments(VivoLightRecord r) {
    }

    static VivoLightRecord createJsonVivoLightRecord(String pkg, String jsonStr) {
        VivoLightRecord r = null;
        JsonParseUtil.JsonLightEffect eff = new JsonParseUtil.JsonLightEffect(jsonStr);
        if (eff.status) {
            r = new VivoLightRecord(FeatureConfig.LIGHT_CASE, pkg, 2000, true, true, 1);
            List<JsonParseUtil.JsonSegment> segs = eff.effects;
            for (int i = 0; i < segs.size(); i++) {
                JsonParseUtil.JsonSegment js = segs.get(i);
                if ("breathing".equals(js.type)) {
                    r.addSegment(new ParamsSegment(js.stages, js.color.get(-1).intValue(), js.isCountPriority, js.isCountPriority ? js.count : js.totalTime, js.brightness));
                } else if ("strobe".equals(js.type)) {
                    FlowingSegment seg = new FlowingSegment(js.periodTime, js.isCountPriority, js.isCountPriority ? js.count : js.totalTime, js.brightness);
                    seg.addLed(new LightSingle(0, js.color.get(0).intValue(), js.periodTime));
                    seg.addLed(new LightSingle(1, js.color.get(1).intValue(), js.periodTime));
                    seg.addLed(new LightSingle(2, js.color.get(2).intValue(), js.periodTime));
                    seg.addLed(new LightSingle(3, js.color.get(3).intValue(), js.periodTime));
                    r.addSegment(seg);
                } else if ("marquee".equals(js.type)) {
                    MarqueeSegment seg2 = new MarqueeSegment(js.periodTime, js.isCountPriority, js.isCountPriority ? js.count : js.totalTime, js.brightness);
                    if (js.subType == 0) {
                        seg2.addLed(new LightSingle(0, js.color.get(0).intValue(), new int[]{0, js.periodTime / 4, 0, (js.periodTime * 3) / 4}, 0));
                        seg2.addLed(new LightSingle(1, js.color.get(1).intValue(), new int[]{0, js.periodTime / 4, 0, js.periodTime / 2}, js.periodTime / 4));
                        seg2.addLed(new LightSingle(2, js.color.get(2).intValue(), new int[]{0, js.periodTime / 4, 0, js.periodTime / 4}, js.periodTime / 2));
                        seg2.addLed(new LightSingle(3, js.color.get(3).intValue(), new int[]{0, js.periodTime / 4, 0, 0}, (js.periodTime * 3) / 4));
                        r.addSegment(seg2);
                    } else if (js.subType == 1) {
                        seg2.addLed(new LightSingle(0, js.color.get(0).intValue(), new int[]{(js.periodTime * 1) / 7, (js.periodTime * 3) / 14, (js.periodTime * 1) / 7, js.periodTime / 2}, 0));
                        seg2.addLed(new LightSingle(1, js.color.get(1).intValue(), new int[]{(js.periodTime * 1) / 7, (js.periodTime * 3) / 14, (js.periodTime * 1) / 7, 0}, js.periodTime / 2));
                        seg2.addLed(new LightSingle(2, js.color.get(2).intValue(), new int[]{(js.periodTime * 1) / 7, (js.periodTime * 3) / 14, (js.periodTime * 1) / 7, js.periodTime / 2}, 0));
                        seg2.addLed(new LightSingle(3, js.color.get(3).intValue(), new int[]{(js.periodTime * 1) / 7, (js.periodTime * 3) / 14, (js.periodTime * 1) / 7, 0}, js.periodTime / 2));
                        r.addSegment(seg2);
                    } else if (js.subType == 2) {
                        seg2.addLed(new LightSingle(0, js.color.get(0).intValue(), new int[]{(js.periodTime * 32) / 100, (js.periodTime * 15) / 100, (js.periodTime * 32) / 100, (js.periodTime * 21) / 100}, 0));
                        seg2.addLed(new LightSingle(1, js.color.get(1).intValue(), new int[]{(js.periodTime * 32) / 100, (js.periodTime * 15) / 100, (js.periodTime * 32) / 100, (js.periodTime * 21) / 100}, 0));
                        seg2.addLed(new LightSingle(2, js.color.get(2).intValue(), new int[]{(js.periodTime * 32) / 100, (js.periodTime * 15) / 100, (js.periodTime * 32) / 100, (js.periodTime * 21) / 100}, 0));
                        seg2.addLed(new LightSingle(3, js.color.get(3).intValue(), new int[]{(js.periodTime * 32) / 100, (js.periodTime * 15) / 100, (js.periodTime * 32) / 100, (js.periodTime * 21) / 100}, 0));
                        r.addSegment(seg2);
                    } else if (js.subType == 3) {
                        seg2.addLed(new LightSingle(0, js.color.get(0).intValue(), new int[]{20, js.periodTime / 2, 20, js.periodTime / 2}, 0));
                        seg2.addLed(new LightSingle(1, js.color.get(1).intValue(), new int[]{20, js.periodTime / 2, 20, js.periodTime / 2}, 0));
                        seg2.addLed(new LightSingle(2, js.color.get(2).intValue(), new int[]{20, js.periodTime / 2, 20, js.periodTime / 2}, 0));
                        seg2.addLed(new LightSingle(3, js.color.get(3).intValue(), new int[]{20, js.periodTime / 2, 20, js.periodTime / 2}, 0));
                        r.addSegment(seg2);
                    } else if (js.subType == 4) {
                        seg2.addLed(new LightSingle(0, js.color.get(0).intValue(), new int[]{(js.periodTime * 4) / 100, (js.periodTime * 6) / 100, (js.periodTime * 32) / 100, (js.periodTime * 58) / 100}, 0));
                        seg2.addLed(new LightSingle(1, js.color.get(1).intValue(), new int[]{(js.periodTime * 4) / 100, (js.periodTime * 6) / 100, (js.periodTime * 32) / 100, (js.periodTime * 58) / 100}, 0));
                        seg2.addLed(new LightSingle(2, js.color.get(2).intValue(), new int[]{(js.periodTime * 4) / 100, (js.periodTime * 6) / 100, (js.periodTime * 32) / 100, (js.periodTime * 58) / 100}, 0));
                        seg2.addLed(new LightSingle(3, js.color.get(3).intValue(), new int[]{(js.periodTime * 4) / 100, (js.periodTime * 6) / 100, (js.periodTime * 32) / 100, (js.periodTime * 58) / 100}, 0));
                        r.addSegment(seg2);
                    } else {
                        seg2.addLed(new LightSingle(0, js.color.get(0).intValue(), new int[]{0, js.periodTime / 4, 0, (js.periodTime * 3) / 4}, 0));
                        seg2.addLed(new LightSingle(1, js.color.get(1).intValue(), new int[]{0, js.periodTime / 4, 0, js.periodTime / 2}, js.periodTime / 4));
                        seg2.addLed(new LightSingle(2, js.color.get(2).intValue(), new int[]{0, js.periodTime / 4, 0, js.periodTime / 4}, js.periodTime / 2));
                        seg2.addLed(new LightSingle(3, js.color.get(3).intValue(), new int[]{0, js.periodTime / 4, 0, 0}, (js.periodTime * 3) / 4));
                        r.addSegment(seg2);
                    }
                }
            }
        }
        return r;
    }
}
