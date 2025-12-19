package com.vivo.services.vivolight;

import android.content.Context;
import android.media.AudioManager;
import android.util.SparseArray;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.android.server.wm.VivoDragStateImpl;
import com.vivo.face.internal.data.CommandConstants;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.vivo4dgamevibrator.Vivo4DGameVibratorMonitor;
import com.vivo.services.vivolight.JsonParseUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vivo.app.vivolight.ConstantDurSegment;
import vivo.app.vivolight.FlowingSegment;
import vivo.app.vivolight.LightSingle;
import vivo.app.vivolight.MarqueeSegment;
import vivo.app.vivolight.ParamsSegment;
import vivo.app.vivolight.PrebakeSegment;
import vivo.app.vivolight.SegmentBase;
import vivo.app.vivolight.VivoLightRecord;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class LightEffectCreatorFx implements ILightCreator {
    public static final String TAG = "DynamicLight-LightCreatorFx";
    private Context mContext;
    private final SettingCommonHandler mSetting;
    private static final SparseArray<Integer> mGameCustomEffectTimes = new SparseArray<Integer>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.1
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
    private static final Map<Integer, ArrayList<SegmentBase>> SEG_CONFIG_LIST = new HashMap<Integer, ArrayList<SegmentBase>>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2
        {
            put(10, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.1
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 16715008, 1200)).addLed(new LightSingle(1, 1730303, 1200)).addLed(new LightSingle(2, 16715008, 1200)).addLed(new LightSingle(3, 1730303, 1200)));
                    add(new ParamsSegment(new int[]{500, 220, 500, 20}, 16747520, 3L, true, 2));
                }
            });
            put(100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.2
                {
                    add(new MarqueeSegment(220, true, 1).addLed(new LightSingle(0, 11176038, new int[]{20, 80, 20, 80}, 20)).addLed(new LightSingle(1, 11176038, new int[]{20, 80, 20, 80}, 20)).addLed(new LightSingle(2, 11176038, new int[]{20, 80, 20, 80}, 20)).addLed(new LightSingle(3, 11176038, new int[]{20, 80, 20, 80}, 20)));
                }
            });
            put(110, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.3
                {
                    add(new MarqueeSegment(400, true, 1).addLed(new LightSingle(0, 11176038, new int[]{0, 100, 0, 300}, 0)).addLed(new LightSingle(1, 11176038, new int[]{0, 100, 0, 200}, 100)).addLed(new LightSingle(2, 11176038, new int[]{0, 100, 0, 100}, 200)).addLed(new LightSingle(3, 11176038, new int[]{0, 100, 0, 0}, 300)));
                }
            });
            put(120, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.4
                {
                    add(new FlowingSegment(1200, true, 1).addLed(new LightSingle(0, 11176038, 1200)).addLed(new LightSingle(1, 11176038, 1200)).addLed(new LightSingle(2, 11176038, 1200)).addLed(new LightSingle(3, 11176038, 1200)));
                }
            });
            put(130, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.5
                {
                    add(new MarqueeSegment(1240, true, 1).addLed(new LightSingle(0, 11176038, new int[]{500, 240, 500, 20}, 0)).addLed(new LightSingle(1, 11176038, new int[]{500, 240, 500, 20}, 0)).addLed(new LightSingle(2, 11176038, new int[]{500, 240, 500, 20}, 0)).addLed(new LightSingle(3, 11176038, new int[]{500, 240, 500, 20}, 0)));
                }
            });
            put(140, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.6
                {
                    add(new MarqueeSegment(420, true, 1).addLed(new LightSingle(0, 11176038, new int[]{40, 60, 320, 0}, 0)).addLed(new LightSingle(1, 11176038, new int[]{40, 60, 320, 0}, 0)).addLed(new LightSingle(2, 11176038, new int[]{40, 60, 320, 0}, 0)).addLed(new LightSingle(3, 11176038, new int[]{40, 60, 320, 0}, 0)));
                }
            });
            put(150, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.7
                {
                    add(new MarqueeSegment(720, true, 1).addLed(new LightSingle(0, 11176038, new int[]{100, 160, 100, 340}, 20)).addLed(new LightSingle(1, 11176038, new int[]{100, 140, 100, 20}, 360)).addLed(new LightSingle(2, 11176038, new int[]{100, 160, 100, 340}, 0)).addLed(new LightSingle(3, 11176038, new int[]{100, 140, 100, 20}, 360)));
                }
            });
            put(300000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.8
                {
                    add(new MarqueeSegment(CommandConstants.CMD_HIDL_DEVICE_STATE_CHANGED, true, 5).addLed(new LightSingle(0, 11176038, new int[]{40, 60, 320, 580}, 20)).addLed(new LightSingle(1, 11176038, new int[]{40, 60, 320, 580}, 20)).addLed(new LightSingle(2, 11176038, new int[]{40, 60, 320, 580}, 20)).addLed(new LightSingle(3, 11176038, new int[]{40, 60, 320, 580}, 20)));
                }
            });
            put(400000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.9
                {
                    add(new MarqueeSegment(5020, true, 5).addLed(new LightSingle(0, 11176038, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(1, 11176038, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(2, 11176038, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(3, 11176038, new int[]{1900, 100, 1900, 1100}, 20)));
                }
            });
            put(500000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.10
                {
                    add(new ParamsSegment(new int[]{20, 200, 20, 200}, 1730303, true, 1));
                }
            });
            put(501000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.11
                {
                    add(new ParamsSegment(new int[]{20, 100, 20, 360}, 1730303, true, 5));
                }
            });
            put(502100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.12
                {
                    add(new MarqueeSegment(5020, false, 0).addLed(new LightSingle(0, 11176038, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(1, 11176038, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(2, 11176038, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(3, 11176038, new int[]{1900, 100, 1900, 1100}, 20)));
                }
            });
            put(502101, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.13
                {
                    add(new MarqueeSegment(2720, false, 0).addLed(new LightSingle(0, 11176038, new int[]{1000, 100, 1000, 600}, 20)).addLed(new LightSingle(1, 11176038, new int[]{1000, 100, 1000, 600}, 20)).addLed(new LightSingle(2, 11176038, new int[]{1000, 100, 1000, 600}, 20)).addLed(new LightSingle(3, 11176038, new int[]{1000, 100, 1000, 600}, 20)));
                }
            });
            put(502102, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.14
                {
                    add(new MarqueeSegment(1000, false, 0).addLed(new LightSingle(0, 11176038, new int[]{340, 100, 340, 200}, 20)).addLed(new LightSingle(1, 11176038, new int[]{340, 100, 340, 200}, 20)).addLed(new LightSingle(2, 11176038, new int[]{340, 100, 340, 200}, 20)).addLed(new LightSingle(3, 11176038, new int[]{340, 100, 340, 200}, 20)));
                }
            });
            put(502110, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.15
                {
                    add(new MarqueeSegment(3020, false, 0).addLed(new LightSingle(0, 11176038, new int[]{20, 560, 20, 2400}, 20)).addLed(new LightSingle(1, 11176038, new int[]{20, 560, 20, 2400}, 20)).addLed(new LightSingle(2, 11176038, new int[]{20, 560, 20, 2400}, 20)).addLed(new LightSingle(3, 11176038, new int[]{20, 560, 20, 2400}, 20)));
                }
            });
            put(502111, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.16
                {
                    add(new MarqueeSegment(2020, false, 0).addLed(new LightSingle(0, 11176038, new int[]{20, 380, 20, 1600}, 20)).addLed(new LightSingle(1, 11176038, new int[]{20, 380, 20, 1600}, 20)).addLed(new LightSingle(2, 11176038, new int[]{20, 380, 20, 1600}, 20)).addLed(new LightSingle(3, 11176038, new int[]{20, 380, 20, 1600}, 20)));
                }
            });
            put(502112, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.17
                {
                    add(new MarqueeSegment(1000, false, 0).addLed(new LightSingle(0, 11176038, new int[]{20, 160, 20, ProcessList.SERVICE_B_ADJ}, 20)).addLed(new LightSingle(1, 11176038, new int[]{20, 160, 20, ProcessList.SERVICE_B_ADJ}, 20)).addLed(new LightSingle(2, 11176038, new int[]{20, 160, 20, ProcessList.SERVICE_B_ADJ}, 20)).addLed(new LightSingle(3, 11176038, new int[]{20, 160, 20, ProcessList.SERVICE_B_ADJ}, 20)));
                }
            });
            put(502120, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.18
                {
                    add(new MarqueeSegment(1600, false, 0).addLed(new LightSingle(0, 11176038, new int[]{0, 400, 0, 1200}, 0)).addLed(new LightSingle(1, 11176038, new int[]{0, 400, 0, ProcessList.SERVICE_B_ADJ}, 400)).addLed(new LightSingle(2, 11176038, new int[]{0, 400, 0, 400}, ProcessList.SERVICE_B_ADJ)).addLed(new LightSingle(3, 11176038, new int[]{0, 400, 0, 0}, 1200)));
                }
            });
            put(502121, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.19
                {
                    add(new MarqueeSegment(1120, false, 0).addLed(new LightSingle(0, 11176038, new int[]{0, 280, 0, 840}, 0)).addLed(new LightSingle(1, 11176038, new int[]{0, 280, 0, 560}, 280)).addLed(new LightSingle(2, 11176038, new int[]{0, 280, 0, 280}, 560)).addLed(new LightSingle(3, 11176038, new int[]{0, 280, 0, 0}, 840)));
                }
            });
            put(502122, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.20
                {
                    add(new MarqueeSegment(400, false, 0).addLed(new LightSingle(0, 11176038, new int[]{0, 100, 0, 300}, 0)).addLed(new LightSingle(1, 11176038, new int[]{0, 100, 0, 200}, 100)).addLed(new LightSingle(2, 11176038, new int[]{0, 100, 0, 100}, 200)).addLed(new LightSingle(3, 11176038, new int[]{0, 100, 0, 0}, 300)));
                }
            });
            put(502130, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.21
                {
                    add(new FlowingSegment(5000, false, 0).addLed(new LightSingle(0, 11176038, 5000)).addLed(new LightSingle(1, 11176038, 5000)).addLed(new LightSingle(2, 11176038, 5000)).addLed(new LightSingle(3, 11176038, 5000)));
                }
            });
            put(502131, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.22
                {
                    add(new FlowingSegment(3100, false, 0).addLed(new LightSingle(0, 11176038, 3100)).addLed(new LightSingle(1, 11176038, 3100)).addLed(new LightSingle(2, 11176038, 3100)).addLed(new LightSingle(3, 11176038, 3100)));
                }
            });
            put(502132, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.23
                {
                    add(new FlowingSegment(1200, false, 0).addLed(new LightSingle(0, 11176038, 1200)).addLed(new LightSingle(1, 11176038, 1200)).addLed(new LightSingle(2, 11176038, 1200)).addLed(new LightSingle(3, 11176038, 1200)));
                }
            });
            put(511000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.24
                {
                    add(new MarqueeSegment(5020, true, 2).addLed(new LightSingle(0, 10027263, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(1, 10027263, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(2, 10027263, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(3, 10027263, new int[]{1900, 100, 1900, 1100}, 20)));
                }
            });
            put(512000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.25
                {
                    add(new ConstantDurSegment(10027263, 10000));
                }
            });
            put(513000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.26
                {
                    add(new ParamsSegment(new int[]{20, 160, 20, ProcessList.SERVICE_B_ADJ}, 16715008, true, 2));
                }
            });
            put(710100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.27
                {
                    add(new MarqueeSegment(540, true, 1).addLed(new LightSingle(0, 11176038, new int[]{240, 20, 240, 20}, 20)).addLed(new LightSingle(1, 11176038, new int[]{240, 20, 240, 20}, 20)).addLed(new LightSingle(2, 11176038, new int[]{240, 20, 240, 20}, 20)).addLed(new LightSingle(3, 11176038, new int[]{240, 20, 240, 20}, 20)));
                    add(new MarqueeSegment(300, true, 1).addLed(new LightSingle(0, 11176038, new int[]{120, 20, 120, 20}, 20)).addLed(new LightSingle(1, 11176038, new int[]{120, 20, 120, 20}, 20)).addLed(new LightSingle(2, 11176038, new int[]{120, 20, 120, 20}, 20)).addLed(new LightSingle(3, 11176038, new int[]{120, 20, 120, 20}, 20)));
                    add(new MarqueeSegment(360, true, 1).addLed(new LightSingle(0, 16731392, new int[]{140, 40, 140, 20}, 20)).addLed(new LightSingle(1, 16731392, new int[]{140, 40, 140, 20}, 20)).addLed(new LightSingle(2, 16731392, new int[]{140, 40, 140, 20}, 20)).addLed(new LightSingle(3, 16731392, new int[]{140, 40, 140, 20}, 20)));
                    add(new MarqueeSegment(740, true, 1).addLed(new LightSingle(0, 16731392, new int[]{340, 20, 340, 20}, 20)).addLed(new LightSingle(1, 16731392, new int[]{340, 20, 340, 20}, 20)).addLed(new LightSingle(2, 16731392, new int[]{340, 20, 340, 20}, 20)).addLed(new LightSingle(3, 16731392, new int[]{340, 20, 340, 20}, 20)));
                    add(new MarqueeSegment(1040, true, 1).addLed(new LightSingle(0, 16747520, new int[]{ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 40, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 20}, 20)).addLed(new LightSingle(1, 16747520, new int[]{ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 40, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 20}, 20)).addLed(new LightSingle(2, 16747520, new int[]{ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 40, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 20}, 20)).addLed(new LightSingle(3, 16747520, new int[]{ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 40, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 20}, 20)));
                    add(new MarqueeSegment(ProcessList.FIRST_UI_PRELOAD_APP_ADJ, true, 1).addLed(new LightSingle(0, 16715008, new int[]{360, 20, 360, 20}, 20)).addLed(new LightSingle(1, 16715008, new int[]{360, 20, 360, 20}, 20)).addLed(new LightSingle(2, 16715008, new int[]{360, 20, 360, 20}, 20)).addLed(new LightSingle(3, 16715008, new int[]{360, 20, 360, 20}, 20)));
                    add(new MarqueeSegment(320, true, 1).addLed(new LightSingle(0, 1769216, new int[]{120, 40, 120, 20}, 20)).addLed(new LightSingle(1, 1769216, new int[]{120, 40, 120, 20}, 20)).addLed(new LightSingle(2, 1769216, new int[]{120, 40, 120, 20}, 20)).addLed(new LightSingle(3, 1769216, new int[]{120, 40, 120, 20}, 20)));
                    add(new MarqueeSegment(360, true, 1).addLed(new LightSingle(0, 1769216, new int[]{140, 40, 140, 20}, 20)).addLed(new LightSingle(1, 1769216, new int[]{140, 40, 140, 20}, 20)).addLed(new LightSingle(2, 1769216, new int[]{140, 40, 140, 20}, 20)).addLed(new LightSingle(3, 1769216, new int[]{140, 40, 140, 20}, 20)));
                    add(new MarqueeSegment(740, true, 1).addLed(new LightSingle(0, 1730303, new int[]{340, 20, 340, 20}, 20)).addLed(new LightSingle(1, 1730303, new int[]{340, 20, 340, 20}, 20)).addLed(new LightSingle(2, 1730303, new int[]{340, 20, 340, 20}, 20)).addLed(new LightSingle(3, 1730303, new int[]{340, 20, 340, 20}, 20)));
                    add(new MarqueeSegment(1040, true, 1).addLed(new LightSingle(0, 10027263, new int[]{ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 40, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 20}, 20)).addLed(new LightSingle(1, 10027263, new int[]{ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 40, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 20}, 20)).addLed(new LightSingle(2, 10027263, new int[]{ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 40, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 20}, 20)).addLed(new LightSingle(3, 10027263, new int[]{ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 40, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 20}, 20)));
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, true, 1).addLed(new LightSingle(0, 16718362, new int[]{320, 20, 320, 20}, 20)).addLed(new LightSingle(1, 16718362, new int[]{320, 20, 320, 20}, 20)).addLed(new LightSingle(2, 16718362, new int[]{320, 20, 320, 20}, 20)).addLed(new LightSingle(3, 16718362, new int[]{320, 20, 320, 20}, 20)));
                }
            });
            put(710110, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.28
                {
                    add(new MarqueeSegment(400, true, 1).addLed(new LightSingle(0, 11176038, new int[]{0, 100, 0, 300}, 0)).addLed(new LightSingle(1, 11176038, new int[]{0, 100, 0, 200}, 100)).addLed(new LightSingle(2, 11176038, new int[]{0, 100, 0, 100}, 200)).addLed(new LightSingle(3, 11176038, new int[]{0, 100, 0, 0}, 300)));
                    add(new MarqueeSegment(560, true, 1).addLed(new LightSingle(0, 16731392, new int[]{0, 140, 0, 420}, 0)).addLed(new LightSingle(1, 16731392, new int[]{0, 140, 0, 280}, 140)).addLed(new LightSingle(2, 16731392, new int[]{0, 140, 0, 140}, 280)).addLed(new LightSingle(3, 16731392, new int[]{0, 140, 0, 0}, 420)));
                    add(new MarqueeSegment(ProcessList.SERVICE_B_ADJ, true, 1).addLed(new LightSingle(0, 16747520, new int[]{0, 200, 0, 600}, 0)).addLed(new LightSingle(1, 16747520, new int[]{0, 200, 0, 400}, 200)).addLed(new LightSingle(2, 16747520, new int[]{0, 200, 0, 200}, 400)).addLed(new LightSingle(3, 16747520, new int[]{0, 200, 0, 0}, 600)));
                    add(new MarqueeSegment(ProcessList.NORMAL_PROTECT_PROCESS_ADJ, true, 1).addLed(new LightSingle(0, 16715008, new int[]{0, 120, 0, 360}, 0)).addLed(new LightSingle(1, 16715008, new int[]{0, 120, 0, 240}, 120)).addLed(new LightSingle(2, 16715008, new int[]{0, 120, 0, 120}, 240)).addLed(new LightSingle(3, 16715008, new int[]{0, 120, 0, 0}, 360)));
                    add(new MarqueeSegment(560, true, 1).addLed(new LightSingle(0, 1769216, new int[]{0, 140, 0, 420}, 0)).addLed(new LightSingle(1, 1769216, new int[]{0, 140, 0, 280}, 140)).addLed(new LightSingle(2, 1769216, new int[]{0, 140, 0, 140}, 280)).addLed(new LightSingle(3, 1769216, new int[]{0, 140, 0, 0}, 420)));
                    add(new MarqueeSegment(ProcessList.SERVICE_B_ADJ, true, 1).addLed(new LightSingle(0, 1730303, new int[]{0, 200, 0, 600}, 0)).addLed(new LightSingle(1, 1730303, new int[]{0, 200, 0, 400}, 200)).addLed(new LightSingle(2, 1730303, new int[]{0, 200, 0, 200}, 400)).addLed(new LightSingle(3, 1730303, new int[]{0, 200, 0, 0}, 600)));
                    add(new MarqueeSegment(560, true, 1).addLed(new LightSingle(0, 10027263, new int[]{0, 140, 0, 420}, 0)).addLed(new LightSingle(1, 10027263, new int[]{0, 140, 0, 280}, 140)).addLed(new LightSingle(2, 10027263, new int[]{0, 140, 0, 140}, 280)).addLed(new LightSingle(3, 10027263, new int[]{0, 140, 0, 0}, 420)));
                    add(new MarqueeSegment(720, true, 1).addLed(new LightSingle(0, 16718362, new int[]{0, 180, 0, 540}, 0)).addLed(new LightSingle(1, 16718362, new int[]{0, 180, 0, 360}, 180)).addLed(new LightSingle(2, 16718362, new int[]{0, 180, 0, 180}, 360)).addLed(new LightSingle(3, 16718362, new int[]{0, 180, 0, 0}, 540)));
                }
            });
            put(710120, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.29
                {
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, true, 1).addLed(new LightSingle(0, 11176038, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 11176038, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 11176038, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 11176038, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, true, 1).addLed(new LightSingle(0, 16731392, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 16731392, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 16731392, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 16731392, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                    add(new MarqueeSegment(VivoDragStateImpl.VIEW_DURATION, true, 1).addLed(new LightSingle(0, 16747520, new int[]{50, 75, 50, 175}, 0)).addLed(new LightSingle(1, 16747520, new int[]{50, 75, 50, 0}, 175)).addLed(new LightSingle(2, 16747520, new int[]{50, 75, 50, 175}, 0)).addLed(new LightSingle(3, 16747520, new int[]{50, 75, 50, 0}, 175)));
                    add(new MarqueeSegment(VivoDragStateImpl.VIEW_DURATION, true, 1).addLed(new LightSingle(0, 16715008, new int[]{50, 75, 50, 175}, 0)).addLed(new LightSingle(1, 16715008, new int[]{50, 75, 50, 0}, 175)).addLed(new LightSingle(2, 16715008, new int[]{50, 75, 50, 175}, 0)).addLed(new LightSingle(3, 16715008, new int[]{50, 75, 50, 0}, 175)));
                    add(new MarqueeSegment(VivoDragStateImpl.VIEW_DURATION, true, 1).addLed(new LightSingle(0, 1769216, new int[]{100, 400, 0, 0}, 0)).addLed(new LightSingle(1, 1769216, new int[]{100, 50, 50, 50}, AnimationUtils.INDICATOR_HIDE_DURATION)).addLed(new LightSingle(2, 1769216, new int[]{100, 400, 0, 0}, 0)).addLed(new LightSingle(3, 1769216, new int[]{100, 50, 50, 50}, AnimationUtils.INDICATOR_HIDE_DURATION)));
                    add(new MarqueeSegment(VivoDragStateImpl.VIEW_DURATION, true, 1).addLed(new LightSingle(0, 1730303, new int[]{100, 50, 50, 50}, AnimationUtils.INDICATOR_HIDE_DURATION)).addLed(new LightSingle(1, 1730303, new int[]{100, 400, 0, 0}, 0)).addLed(new LightSingle(2, 1730303, new int[]{100, 50, 50, 50}, AnimationUtils.INDICATOR_HIDE_DURATION)).addLed(new LightSingle(3, 1730303, new int[]{100, 400, 0, 0}, 0)));
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, true, 1).addLed(new LightSingle(0, 10027263, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 10027263, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 10027263, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 10027263, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, true, 1).addLed(new LightSingle(0, 16718362, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 16718362, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 16718362, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 16718362, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(810000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.30
                {
                    add(new ParamsSegment(new int[]{1900, 100, 1900, 1100}, 11176038, true, 1));
                }
            });
            put(1501000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.31
                {
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, 5L, true, 1).addLed(new LightSingle(0, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(1502000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.32
                {
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, 5L, true, 1).addLed(new LightSingle(0, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(1503000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.33
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 1769216, 1200)).addLed(new LightSingle(1, 1769216, 1200)).addLed(new LightSingle(2, 1769216, 1200)).addLed(new LightSingle(3, 1769216, 1200)));
                }
            });
            put(1504000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.34
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 1730303, 1200)).addLed(new LightSingle(1, 1730303, 1200)).addLed(new LightSingle(2, 1730303, 1200)).addLed(new LightSingle(3, 1730303, 1200)));
                }
            });
            put(1505000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.35
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 16731392, 1200)).addLed(new LightSingle(1, 16731392, 1200)).addLed(new LightSingle(2, 16731392, 1200)).addLed(new LightSingle(3, 16731392, 1200)));
                }
            });
            put(1506000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.36
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 16715008, 1200)).addLed(new LightSingle(1, 16715008, 1200)).addLed(new LightSingle(2, 16715008, 1200)).addLed(new LightSingle(3, 16715008, 1200)));
                }
            });
            put(1601000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.37
                {
                    add(new ParamsSegment(new int[]{20, 80, 20, 80}, 16715008, 0L, true, 2));
                }
            });
            put(1602000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.38
                {
                    add(new ParamsSegment(new int[]{20, 80, 20, 80}, 1730303, 0L, true, 3));
                }
            });
            put(1603000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.39
                {
                    add(new ParamsSegment(new int[]{20, 80, 20, 80}, 10027263, 0L, true, 4));
                }
            });
            put(1604000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.40
                {
                    add(new ParamsSegment(new int[]{20, 80, 20, 80}, 16747520, 0L, true, 5));
                }
            });
            put(1605000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.41
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 10027263, 1200)).addLed(new LightSingle(1, 10027263, 1200)).addLed(new LightSingle(2, 10027263, 1200)).addLed(new LightSingle(3, 10027263, 1200)));
                }
            });
            put(1606000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.42
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 16747520, 1200)).addLed(new LightSingle(1, 16747520, 1200)).addLed(new LightSingle(2, 16747520, 1200)).addLed(new LightSingle(3, 16747520, 1200)));
                }
            });
            put(1607000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.43
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 1730303, 1200)).addLed(new LightSingle(1, 1730303, 1200)).addLed(new LightSingle(2, 16747520, 1200)).addLed(new LightSingle(3, 1730303, 1200)));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16747520, 3L, true, 2));
                }
            });
            put(1608000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.44
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 16715008, 1200)).addLed(new LightSingle(1, 16715008, 1200)).addLed(new LightSingle(2, 11176038, 1200)).addLed(new LightSingle(3, 16715008, 1200)));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16715008, 3L, true, 2));
                }
            });
            put(1609000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.45
                {
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, 5L, true, 1).addLed(new LightSingle(0, 10027263, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 10027263, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 10027263, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 10027263, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(1610000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.46
                {
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, 5L, true, 1).addLed(new LightSingle(0, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(1801000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.47
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 1730303, 1200)).addLed(new LightSingle(1, 1730303, 1200)).addLed(new LightSingle(2, 1730303, 1200)).addLed(new LightSingle(3, 1730303, 1200)));
                }
            });
            put(1802000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.48
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 1769216, 1200)).addLed(new LightSingle(1, 1769216, 1200)).addLed(new LightSingle(2, 1769216, 1200)).addLed(new LightSingle(3, 1769216, 1200)));
                }
            });
            put(1803000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.49
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 10027263, 4L, true, 3));
                }
            });
            put(1804000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.50
                {
                    add(new ParamsSegment(new int[]{20, 100, 20, 100}, 16715008, 0L, true, 1));
                }
            });
            put(1805000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.51
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16731392, 4L, true, 2));
                }
            });
            put(1806000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.52
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 16715008, 1200)).addLed(new LightSingle(1, 16715008, 1200)).addLed(new LightSingle(2, 16715008, 1200)).addLed(new LightSingle(3, 16715008, 1200)));
                }
            });
            put(1807000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.53
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16731392, 4L, true, 2));
                }
            });
            put(1808000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.54
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 1769216, 1200)).addLed(new LightSingle(1, 1769216, 1200)).addLed(new LightSingle(2, 1769216, 1200)).addLed(new LightSingle(3, 1769216, 1200)));
                }
            });
            put(1809000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.55
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 3407693, 1200)).addLed(new LightSingle(1, 3407693, 1200)).addLed(new LightSingle(2, 16747520, 1200)).addLed(new LightSingle(3, 3407693, 1200)));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16747520, 3L, true, 2));
                }
            });
            put(1901000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.56
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16744461, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16744461, 3L, true, 1));
                }
            });
            put(1902000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.57
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 5085695, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 5085695, 3L, true, 1));
                }
            });
            put(1903000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.58
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16721408, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16721408, 3, true, 1));
                }
            });
            put(1904000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.59
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 3407693, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 3407693, 3L, true, 1));
                }
            });
            put(1905000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.60
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 8453888, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 8453888, 3L, true, 1));
                }
            });
            put(1906000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.61
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 11796479, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 11796479, 3L, true, 1));
                }
            });
            put(1907000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.62
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 13385983, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 13385983, 3L, true, 1));
                }
            });
            put(1908000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreatorFx.2.63
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 11176038, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 11176038, 3L, true, 1));
                }
            });
        }
    };

    public LightEffectCreatorFx(Context ctx, SettingCommonHandler setting) {
        this.mContext = ctx;
        this.mSetting = setting;
    }

    private int getAudioSyncModeVolume() {
        AudioManager audioManager = (AudioManager) this.mContext.getSystemService("audio");
        if (audioManager == null) {
            return 0;
        }
        int volume = audioManager.getStreamVolume(2);
        VSlog.d(TAG, "volume = " + volume);
        return volume;
    }

    private int createIncomingLightFollowMusic(VivoLightRecord r, int lightType) {
        SparseArray<Integer> color;
        if (lightType != 300 || r.getCycleFlag() || !this.mSetting.getIncomingFollowAudioToggleStatus() || getAudioSyncModeVolume() <= 0) {
            return -1;
        }
        int type = this.mSetting.getSceneEffectType(300);
        if (type < 0) {
            VSlog.d(TAG, "Not Setting config scene");
            color = new SparseArray<>();
        } else {
            int subType = this.mSetting.getSceneEffectSubType(300, type);
            int colorIdx = this.mSetting.getSceneSelectColor(300, type, subType);
            if (colorIdx >= 0) {
                color = SettingCommonHandler.getSettingConfigLightColor(300, type, subType, colorIdx);
            } else {
                color = new SparseArray<>();
            }
            VSlog.d(TAG, "createIncomingLightFollowMusic, colorIdx=" + colorIdx + " colorSize=" + color.size());
        }
        int size = color.size();
        if (size == 0) {
            color.put(0, 11176038);
        }
        r.addSegment(new PrebakeSegment(710, false, r.getDuration(), this.mSetting.getSettingBrightnessBarLevel(), color));
        r.setIncomingAudioFollowFlag(true);
        return 0;
    }

    @Override // com.vivo.services.vivolight.ILightCreator
    public void setMusicSegments(VivoLightRecord r, boolean reset) {
        int subType;
        SparseArray<Integer> color;
        SparseArray<Integer> color2;
        int effectId;
        int type = this.mSetting.getSceneEffectType(710);
        if (type < 0) {
            VSlog.d(TAG, "Not Setting config scene");
            subType = 0;
            color2 = new SparseArray<>();
        } else {
            subType = this.mSetting.getSceneEffectSubType(710, type);
            int colorIdx = this.mSetting.getSceneSelectColor(710, type, subType);
            if (colorIdx >= 0) {
                color = SettingCommonHandler.getSettingConfigLightColor(710, type, subType, colorIdx);
            } else {
                color = new SparseArray<>();
            }
            VSlog.d(TAG, "setMusicSegments, colorIdx=" + colorIdx + " colorSize=" + color.size());
            color2 = color;
        }
        if (subType == 0) {
            effectId = 710;
        } else if (subType == 1) {
            effectId = 711;
        } else {
            effectId = 712;
        }
        int size = color2.size();
        if (size == 0) {
            color2.put(0, 11176038);
        }
        if (reset) {
            r.setRepeatIdx(-1);
            r.playSegIndex = 0;
            if (r.getSegments().size() > 0) {
                r.getSegments().clear();
            }
        }
        r.addSegment(new PrebakeSegment(effectId, false, 0, this.mSetting.getSettingBrightnessBarLevel(), color2));
    }

    @Override // com.vivo.services.vivolight.ILightCreator
    public void updateMoodSegments(VivoLightRecord r) {
        r.setRepeatIdx(-1);
        r.playSegIndex = 0;
        if (r.getSegments().size() > 0) {
            r.getSegments().clear();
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

    @Override // com.vivo.services.vivolight.ILightCreator
    public int updateConfigRecordInfo(VivoLightRecord vivoLightRecord) {
        int settingBrightnessBarLevel;
        int sceneEffectSubType;
        int i;
        SparseArray<Integer> sparseArray;
        SparseArray<Integer> sparseArray2;
        int i2;
        int gameCustomModeTimes;
        boolean z;
        boolean z2;
        boolean z3;
        ArrayList<SegmentBase> arrayList;
        int i3;
        int i4;
        int i5;
        int i6;
        int i7;
        String str;
        SparseArray<Integer> sparseArray3;
        int iIntValue;
        Integer num;
        Integer num2;
        int i8;
        SparseArray<Integer> sparseArray4;
        SparseArray<Integer> sparseArray5;
        byte b;
        SparseArray<Integer> sparseArray6;
        Integer num3;
        SparseArray<Integer> sparseArray7;
        SparseArray<Integer> sparseArray8;
        int sceneSelectColor = -1;
        int i9 = 3;
        int atmosphereSpeed = 0;
        int lightType = vivoLightRecord.getLightType();
        if (lightType == 810) {
            settingBrightnessBarLevel = this.mSetting.queryBrightnessBarLevel();
        } else {
            settingBrightnessBarLevel = this.mSetting.getSettingBrightnessBarLevel();
        }
        boolean cycleFlag = vivoLightRecord.getCycleFlag();
        int duration = vivoLightRecord.getDuration();
        if (vivoLightRecord.getSegments().size() == 0) {
            createIncomingLightFollowMusic(vivoLightRecord, vivoLightRecord.getLightType());
        }
        if (vivoLightRecord.getSegments().size() > 0) {
            return 0;
        }
        if (lightType == 502) {
            if (vivoLightRecord.getPreviewFlag()) {
                atmosphereSpeed = this.mSetting.queryAtmosphereSpeed();
            } else {
                atmosphereSpeed = this.mSetting.getAtmosphereSpeed();
            }
        }
        int sceneEffectType = this.mSetting.getSceneEffectType(lightType);
        String str2 = TAG;
        if (sceneEffectType < 0) {
            VSlog.d(TAG, "Not Setting config scene");
            sceneEffectSubType = 0;
            i = 0;
            sparseArray = new SparseArray<>();
        } else {
            sceneEffectSubType = this.mSetting.getSceneEffectSubType(lightType, sceneEffectType);
            sceneSelectColor = this.mSetting.getSceneSelectColor(lightType, sceneEffectType, sceneEffectSubType);
            if (sceneSelectColor >= 0) {
                i = sceneEffectType;
                sparseArray = SettingCommonHandler.getSettingConfigLightColor(lightType, sceneEffectType, sceneEffectSubType, sceneSelectColor);
            } else {
                i = sceneEffectType;
                sparseArray = new SparseArray<>();
            }
        }
        if (lightType == 710 && vivoLightRecord.getPreviewFlag() && sparseArray.size() > 4) {
            sparseArray2 = new SparseArray<>();
        } else {
            sparseArray2 = sparseArray;
        }
        if (lightType == 300 && vivoLightRecord.getPreviewFlag() && this.mSetting.queryIncomingFollowAudioToggleStatus()) {
            i2 = 710100;
            cycleFlag = true;
            duration = 1;
        } else {
            i2 = (lightType * 1000) + (i * 100) + (sceneEffectSubType * 10) + atmosphereSpeed;
        }
        VSlog.d(TAG, "updateConfigRecordInfo, queryId=" + i2 + " colorIdx=" + sceneSelectColor + " colorSize=" + sparseArray2.size());
        ArrayList<SegmentBase> arrayList2 = SEG_CONFIG_LIST.get(Integer.valueOf(i2));
        if (arrayList2 == null) {
            VSlog.d(TAG, "Not config segment info for queryId=" + i2);
            int i10 = (sceneEffectSubType * 10) + (i * 100);
            if (i10 <= 0) {
                VSlog.e(TAG, "Invalid type=" + i + " subType=" + sceneEffectSubType);
                return -1;
            }
            ArrayList<SegmentBase> arrayList3 = SEG_CONFIG_LIST.get(Integer.valueOf(i10));
            if (arrayList3 == null) {
                VSlog.e(TAG, "Not config segment info for sub queryId =" + i10);
                return -1;
            }
            if (i10 < 100) {
                gameCustomModeTimes = -1;
                arrayList2 = arrayList3;
            } else {
                gameCustomModeTimes = getGameCustomModeTimes(lightType);
                arrayList2 = arrayList3;
            }
        } else {
            gameCustomModeTimes = -1;
        }
        int size = arrayList2.size();
        if (cycleFlag && duration < 1) {
            z = true;
        } else if (!cycleFlag && duration < 0) {
            z = true;
        } else {
            z = false;
        }
        VSlog.d(TAG, "++++change cycleFlag=" + cycleFlag + " time=" + duration + " defaultstatus=" + z + " commonId=" + gameCustomModeTimes);
        if (vivoLightRecord.getPreviewFlag() && vivoLightRecord.getLightType() > 1000) {
            if (!z) {
                if (cycleFlag) {
                    if (duration > 1) {
                        vivoLightRecord.setRepeatIdx(0);
                        vivoLightRecord.repeatCount = duration;
                    }
                } else {
                    vivoLightRecord.setRepeatIdx(0);
                    vivoLightRecord.repeatCount = 86400;
                }
                z = true;
            }
            if (gameCustomModeTimes <= 0) {
                z3 = z;
                z2 = true;
            } else {
                z2 = true;
                i9 = gameCustomModeTimes;
                z3 = false;
            }
        } else {
            if (z && gameCustomModeTimes > 0) {
                z = false;
                cycleFlag = true;
                duration = gameCustomModeTimes;
            }
            if (size > 1 && !z) {
                if (cycleFlag) {
                    if (duration > 1) {
                        vivoLightRecord.setRepeatIdx(0);
                        vivoLightRecord.repeatCount = duration;
                    }
                } else {
                    vivoLightRecord.setRepeatIdx(0);
                    vivoLightRecord.repeatCount = 86400;
                }
            }
            z2 = cycleFlag;
            i9 = duration;
            z3 = z;
        }
        int i11 = 0;
        while (i11 < size) {
            FlowingSegment flowingSegment = (SegmentBase) arrayList2.get(i11);
            switch (flowingSegment.getMode()) {
                case 1:
                    arrayList = arrayList2;
                    i3 = gameCustomModeTimes;
                    i4 = atmosphereSpeed;
                    i5 = lightType;
                    i6 = i11;
                    i7 = i;
                    str = str2;
                    sparseArray3 = sparseArray2;
                    PrebakeSegment prebakeSegment = (PrebakeSegment) flowingSegment;
                    if (size == 1 && !z3) {
                        vivoLightRecord.addSegment(new PrebakeSegment(prebakeSegment, settingBrightnessBarLevel, sparseArray3, z2, i9));
                        break;
                    } else {
                        vivoLightRecord.addSegment(new PrebakeSegment(prebakeSegment, settingBrightnessBarLevel, sparseArray3));
                        break;
                    }
                case 2:
                    arrayList = arrayList2;
                    i3 = gameCustomModeTimes;
                    i4 = atmosphereSpeed;
                    i5 = lightType;
                    i6 = i11;
                    i7 = i;
                    str = str2;
                    sparseArray3 = sparseArray2;
                    ParamsSegment paramsSegment = (ParamsSegment) flowingSegment;
                    if (sparseArray3.size() > 0 && (num = sparseArray3.get(0)) != null) {
                        iIntValue = num.intValue();
                    } else {
                        iIntValue = 0;
                    }
                    if (size == 1 && !z3) {
                        vivoLightRecord.addSegment(new ParamsSegment(paramsSegment, settingBrightnessBarLevel, iIntValue, z2, i9));
                    } else {
                        vivoLightRecord.addSegment(new ParamsSegment(paramsSegment, settingBrightnessBarLevel, iIntValue));
                    }
                    break;
                case 3:
                    arrayList = arrayList2;
                    i3 = gameCustomModeTimes;
                    i4 = atmosphereSpeed;
                    i5 = lightType;
                    i6 = i11;
                    i7 = i;
                    str = str2;
                    sparseArray3 = sparseArray2;
                    ConstantDurSegment constantDurSegment = (ConstantDurSegment) flowingSegment;
                    int iIntValue2 = 0;
                    if (sparseArray3.size() > 0 && (num2 = sparseArray3.get(0)) != null) {
                        iIntValue2 = num2.intValue();
                    }
                    if (size == 1 && !z3 && !z2) {
                        vivoLightRecord.addSegment(new ConstantDurSegment(constantDurSegment, settingBrightnessBarLevel, iIntValue2, i9));
                    } else {
                        vivoLightRecord.addSegment(new ConstantDurSegment(constantDurSegment, settingBrightnessBarLevel, iIntValue2));
                    }
                    break;
                case 4:
                    arrayList = arrayList2;
                    i3 = gameCustomModeTimes;
                    i4 = atmosphereSpeed;
                    i6 = i11;
                    i7 = i;
                    str = str2;
                    SparseArray<Integer> sparseArray9 = sparseArray2;
                    MarqueeSegment marqueeSegment = (MarqueeSegment) flowingSegment;
                    if (sparseArray9.size() == 4) {
                        sparseArray3 = sparseArray9;
                        sparseArray4 = sparseArray3;
                        i8 = 0;
                    } else if (sparseArray9.size() == 1) {
                        sparseArray3 = sparseArray9;
                        i8 = 0;
                        Integer num4 = sparseArray3.get(0);
                        if (num4 != null) {
                            sparseArray5 = new SparseArray<>();
                            if (num4 != null) {
                                sparseArray5.put(0, num4);
                                sparseArray5.put(1, num4);
                                sparseArray5.put(2, num4);
                                sparseArray5.put(3, num4);
                            }
                        } else {
                            sparseArray5 = new SparseArray<>();
                        }
                        sparseArray4 = sparseArray5;
                    } else {
                        sparseArray3 = sparseArray9;
                        i8 = 0;
                        sparseArray4 = new SparseArray<>();
                    }
                    if (size != 1 || z3) {
                        i5 = lightType;
                        vivoLightRecord.addSegment(new MarqueeSegment(marqueeSegment, settingBrightnessBarLevel, sparseArray4));
                    } else {
                        i5 = lightType;
                        vivoLightRecord.addSegment(new MarqueeSegment(marqueeSegment, settingBrightnessBarLevel, sparseArray4, z2, i9));
                    }
                    break;
                case 5:
                    FlowingSegment flowingSegment2 = flowingSegment;
                    if (sparseArray2.size() == 4) {
                        sparseArray6 = sparseArray2;
                        arrayList = arrayList2;
                    } else if (sparseArray2.size() == 1 && (num3 = sparseArray2.get(0)) != null) {
                        SparseArray<Integer> sparseArray10 = new SparseArray<>();
                        if (num3 == null) {
                            arrayList = arrayList2;
                            sparseArray7 = sparseArray10;
                        } else {
                            arrayList = arrayList2;
                            sparseArray7 = sparseArray10;
                            sparseArray7.put(0, num3);
                            sparseArray7.put(1, num3);
                            sparseArray7.put(2, num3);
                            sparseArray7.put(3, num3);
                        }
                        sparseArray6 = sparseArray7;
                    } else {
                        arrayList = arrayList2;
                        sparseArray6 = new SparseArray<>();
                    }
                    if (size != 1 || z3) {
                        i3 = gameCustomModeTimes;
                        i4 = atmosphereSpeed;
                        i6 = i11;
                        i7 = i;
                        str = str2;
                        sparseArray8 = sparseArray2;
                        vivoLightRecord.addSegment(new FlowingSegment(flowingSegment2, settingBrightnessBarLevel, sparseArray6));
                    } else {
                        i3 = gameCustomModeTimes;
                        i4 = atmosphereSpeed;
                        i6 = i11;
                        i7 = i;
                        str = str2;
                        sparseArray8 = sparseArray2;
                        vivoLightRecord.addSegment(new FlowingSegment(flowingSegment2, settingBrightnessBarLevel, sparseArray6, z2, i9));
                    }
                    i5 = lightType;
                    sparseArray3 = sparseArray8;
                    break;
                default:
                    VSlog.e(str2, "Invalid config segment info for mode=" + flowingSegment.getMode());
                    return -1;
            }
            if (vivoLightRecord.getPreviewFlag()) {
                b = 1000;
                b = 1000;
                b = 1000;
                if (vivoLightRecord.getLightType() > 1000 && size - 1 == i6) {
                    vivoLightRecord.addSegment(new ConstantDurSegment(11176038, 500, 0));
                }
            } else {
                b = 1000;
            }
            i11 = i6 + 1;
            sparseArray2 = sparseArray3;
            arrayList2 = arrayList;
            lightType = i5;
            gameCustomModeTimes = i3;
            atmosphereSpeed = i4;
            i = i7;
            str2 = str;
        }
        return 0;
    }

    private static int getGameCustomModeTimes(int lightType) {
        Integer i = mGameCustomEffectTimes.get(lightType);
        if (i == null) {
            return 3;
        }
        return i.intValue();
    }

    @Override // com.vivo.services.vivolight.ILightCreator
    public String getSceneDefaultConfig(int lightType, int type, int subType) {
        int queryId = (lightType * 1000) + (type * 100) + (subType * 10);
        ArrayList<SegmentBase> segList = SEG_CONFIG_LIST.get(Integer.valueOf(queryId));
        int commonId = -1;
        if (segList == null) {
            VSlog.d(TAG, "Not config segment info for queryId=" + queryId);
            int tempId = (type * 100) + (subType * 10);
            if (tempId <= 0) {
                VSlog.e(TAG, "Invalid type=" + type + " subType=" + subType);
                return null;
            }
            segList = SEG_CONFIG_LIST.get(Integer.valueOf(tempId));
            if (segList == null) {
                VSlog.e(TAG, "Not config segment info for sub queryId =" + tempId);
                return null;
            }
            if (tempId >= 10) {
                commonId = getGameCustomModeTimes(lightType);
            }
        }
        ArrayList<JsonParseUtil.UiConfigInfo> es = new ArrayList<>();
        for (int i = 0; i < segList.size(); i++) {
            int mode = segList.get(i).getMode();
            switch (mode) {
                case 2:
                    ParamsSegment p = segList.get(i);
                    JsonParseUtil.UiConfigInfo e = new JsonParseUtil.UiConfigInfo();
                    e.type = p.getSegmentType();
                    e.cycle = commonId > 0 ? commonId : p.getCycle();
                    int cc = SettingCommonHandler.getRgbUiColor(p.getColorArgb());
                    e.array.add(Integer.valueOf(cc));
                    es.add(e);
                    break;
                case 4:
                    MarqueeSegment p2 = segList.get(i);
                    JsonParseUtil.UiConfigInfo e2 = new JsonParseUtil.UiConfigInfo();
                    e2.type = p2.getSegmentType();
                    e2.cycle = commonId > 0 ? commonId : p2.getCycle();
                    List<LightSingle> list = p2.getLeds();
                    if (list != null) {
                        for (int j = 0; j < list.size(); j++) {
                            int c = list.get(j).getColor();
                            int cc2 = SettingCommonHandler.getRgbUiColor(c);
                            e2.array.add(Integer.valueOf(cc2));
                        }
                    }
                    es.add(e2);
                    break;
                case 5:
                    FlowingSegment p3 = segList.get(i);
                    JsonParseUtil.UiConfigInfo e3 = new JsonParseUtil.UiConfigInfo();
                    e3.type = p3.getSegmentType();
                    e3.cycle = commonId > 0 ? commonId : p3.getCycle();
                    List<LightSingle> list2 = p3.getLeds();
                    if (list2 != null) {
                        for (int k = 0; k < list2.size(); k++) {
                            int c2 = list2.get(k).getColor();
                            int cc3 = SettingCommonHandler.getRgbUiColor(c2);
                            e3.array.add(Integer.valueOf(cc3));
                        }
                    }
                    es.add(e3);
                    break;
            }
        }
        if (es.size() > 0) {
            return JsonParseUtil.createUiConfigInfoJson(es);
        }
        return null;
    }
}
