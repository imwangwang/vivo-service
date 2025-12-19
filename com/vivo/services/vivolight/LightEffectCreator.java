package com.vivo.services.vivolight;

import android.content.Context;
import android.media.AudioManager;
import android.util.SparseArray;
import com.android.server.gamemodeIndicator.AnimationUtils;
import com.android.server.location.scenedetect.VivoWeakSigSceneDetector;
import com.android.server.net.watchlist.vivonetevolve.netlimit.NetLimitAction;
import com.android.server.wm.VivoDragStateImpl;
import com.vivo.face.internal.data.CommandConstants;
import com.vivo.services.rms.ProcessList;
import com.vivo.services.rms.display.SceneManager;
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
public final class LightEffectCreator implements ILightCreator {
    public static final String TAG = "DynamicLight-LightCreator";
    private Context mContext;
    private final SettingCommonHandler mSetting;
    private static final SparseArray<Integer> mGameCustomEffectTimes = new SparseArray<Integer>() { // from class: com.vivo.services.vivolight.LightEffectCreator.1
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
    private static final Map<Integer, ArrayList<SegmentBase>> SEG_CONFIG_LIST = new HashMap<Integer, ArrayList<SegmentBase>>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2
        {
            put(1, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.1
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 16715008, 1200)).addLed(new LightSingle(1, 1730303, 1200)).addLed(new LightSingle(2, 16715008, 1200)).addLed(new LightSingle(3, 1730303, 1200)));
                    add(new ParamsSegment(new int[]{500, 220, 500, 20}, 16747520, 3L, true, 2));
                }
            });
            put(2, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.2
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 16747520, 1200)).addLed(new LightSingle(1, 3407693, 1200)).addLed(new LightSingle(2, 16747520, 1200)).addLed(new LightSingle(3, 3407693, 1200)));
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, NetLimitAction.INTERVEAL_WRITE_MASK, 4L, true, 2));
                    add(new MarqueeSegment(1280, 3L, true, 1).addLed(new LightSingle(0, 16747520, new int[]{500, 240, 500, 0}, 20)).addLed(new LightSingle(1, 16747520, new int[]{500, 240, 500, 0}, 20)).addLed(new LightSingle(2, 11176038, new int[]{500, 240, 500, 0}, 20)).addLed(new LightSingle(3, 16747520, new int[]{500, 240, 500, 0}, 20)));
                    add(new ParamsSegment(new int[]{500, 1500, 200, 20}, 16736256, 3L, true, 1));
                }
            });
            put(10, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.3
                {
                    add(new MarqueeSegment(220, true, 1).addLed(new LightSingle(0, 11176038, new int[]{20, 80, 20, 80}, 20)).addLed(new LightSingle(1, 11176038, new int[]{20, 80, 20, 80}, 20)).addLed(new LightSingle(2, 11176038, new int[]{20, 80, 20, 80}, 20)).addLed(new LightSingle(3, 11176038, new int[]{20, 80, 20, 80}, 20)));
                }
            });
            put(11, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.4
                {
                    add(new MarqueeSegment(400, true, 1).addLed(new LightSingle(0, 11176038, new int[]{0, 100, 0, 300}, 0)).addLed(new LightSingle(1, 11176038, new int[]{0, 100, 0, 200}, 100)).addLed(new LightSingle(2, 11176038, new int[]{0, 100, 0, 100}, 200)).addLed(new LightSingle(3, 11176038, new int[]{0, 100, 0, 0}, 300)));
                }
            });
            put(12, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.5
                {
                    add(new FlowingSegment(1200, true, 1).addLed(new LightSingle(0, 11176038, 1200)).addLed(new LightSingle(1, 11176038, 1200)).addLed(new LightSingle(2, 11176038, 1200)).addLed(new LightSingle(3, 11176038, 1200)));
                }
            });
            put(13, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.6
                {
                    add(new MarqueeSegment(1240, true, 1).addLed(new LightSingle(0, 11176038, new int[]{500, 240, 500, 20}, 0)).addLed(new LightSingle(1, 11176038, new int[]{500, 240, 500, 20}, 0)).addLed(new LightSingle(2, 11176038, new int[]{500, 240, 500, 20}, 0)).addLed(new LightSingle(3, 11176038, new int[]{500, 240, 500, 20}, 0)));
                }
            });
            put(14, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.7
                {
                    add(new MarqueeSegment(420, true, 1).addLed(new LightSingle(0, 11176038, new int[]{40, 60, 320, 0}, 0)).addLed(new LightSingle(1, 11176038, new int[]{40, 60, 320, 0}, 0)).addLed(new LightSingle(2, 11176038, new int[]{40, 60, 320, 0}, 0)).addLed(new LightSingle(3, 11176038, new int[]{40, 60, 320, 0}, 0)));
                }
            });
            put(15, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.8
                {
                    add(new MarqueeSegment(720, true, 1).addLed(new LightSingle(0, 11176038, new int[]{100, 160, 100, 340}, 20)).addLed(new LightSingle(1, 11176038, new int[]{100, 140, 100, 20}, 360)).addLed(new LightSingle(2, 11176038, new int[]{100, 160, 100, 340}, 0)).addLed(new LightSingle(3, 11176038, new int[]{100, 140, 100, 20}, 360)));
                }
            });
            put(30000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.9
                {
                    add(new MarqueeSegment(CommandConstants.CMD_HIDL_DEVICE_STATE_CHANGED, true, 5).addLed(new LightSingle(0, 11176038, new int[]{40, 60, 320, 580}, 20)).addLed(new LightSingle(1, 11176038, new int[]{40, 60, 320, 580}, 20)).addLed(new LightSingle(2, 11176038, new int[]{40, 60, 320, 580}, 20)).addLed(new LightSingle(3, 11176038, new int[]{40, 60, 320, 580}, 20)));
                }
            });
            put(Integer.valueOf(VivoWeakSigSceneDetector.AMAP_WEAK_SIG_CHECK_TIME), new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.10
                {
                    add(new MarqueeSegment(3140, true, 5).addLed(new LightSingle(0, 11176038, new int[]{1000, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 1000, 640}, 20)).addLed(new LightSingle(1, 11176038, new int[]{1000, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 1000, 640}, 20)).addLed(new LightSingle(2, 11176038, new int[]{1000, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 1000, 640}, 20)).addLed(new LightSingle(3, 11176038, new int[]{1000, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 1000, 640}, 20)));
                }
            });
            put(71010, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.11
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
            put(71011, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.12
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
            put(71012, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.13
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
            put(Integer.valueOf(SceneManager.APP_REQUEST_PRIORITY), new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.14
                {
                    add(new MarqueeSegment(5020, true, 1).addLed(new LightSingle(0, 11176038, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(1, 11176038, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(2, 11176038, new int[]{1900, 100, 1900, 1100}, 20)).addLed(new LightSingle(3, 11176038, new int[]{1900, 100, 1900, 1100}, 20)));
                }
            });
            put(80001, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.15
                {
                    add(new MarqueeSegment(10040, true, 1).addLed(new LightSingle(0, 11176038, new int[]{500, 9000, 500, 20}, 20)).addLed(new LightSingle(1, 11176038, new int[]{500, 9000, 500, 20}, 20)).addLed(new LightSingle(2, 11176038, new int[]{500, 9000, 500, 20}, 20)).addLed(new LightSingle(3, 11176038, new int[]{500, 9000, 500, 20}, 20)));
                }
            });
            put(81000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.16
                {
                    add(new ParamsSegment(new int[]{1000, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 1000, 640}, 11176038, true, 1));
                }
            });
            put(82000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.17
                {
                    add(new MarqueeSegment(3140, true, 2).addLed(new LightSingle(0, 11176038, new int[]{1000, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 1000, 640}, 20)).addLed(new LightSingle(1, 11176038, new int[]{1000, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 1000, 640}, 20)).addLed(new LightSingle(2, 11176038, new int[]{1000, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 1000, 640}, 20)).addLed(new LightSingle(3, 11176038, new int[]{1000, ProcessList.NORMAL_PROTECT_PROCESS_ADJ, 1000, 640}, 20)));
                    add(new MarqueeSegment(3040, true, 1).addLed(new LightSingle(0, 11176038, new int[]{AnimationUtils.INDICATOR_HIDE_DURATION, 2500, AnimationUtils.INDICATOR_HIDE_DURATION, 20}, 20)).addLed(new LightSingle(1, 11176038, new int[]{AnimationUtils.INDICATOR_HIDE_DURATION, 2500, AnimationUtils.INDICATOR_HIDE_DURATION, 20}, 20)).addLed(new LightSingle(2, 11176038, new int[]{AnimationUtils.INDICATOR_HIDE_DURATION, 2500, AnimationUtils.INDICATOR_HIDE_DURATION, 20}, 20)).addLed(new LightSingle(3, 11176038, new int[]{AnimationUtils.INDICATOR_HIDE_DURATION, 2500, AnimationUtils.INDICATOR_HIDE_DURATION, 20}, 20)));
                }
            });
            put(150100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.18
                {
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, 5L, true, 1).addLed(new LightSingle(0, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(150200, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.19
                {
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, 5L, true, 1).addLed(new LightSingle(0, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(150300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.20
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 1769216, 1200)).addLed(new LightSingle(1, 1769216, 1200)).addLed(new LightSingle(2, 1769216, 1200)).addLed(new LightSingle(3, 1769216, 1200)));
                }
            });
            put(150400, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.21
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 1730303, 1200)).addLed(new LightSingle(1, 1730303, 1200)).addLed(new LightSingle(2, 1730303, 1200)).addLed(new LightSingle(3, 1730303, 1200)));
                }
            });
            put(150500, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.22
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 16731392, 1200)).addLed(new LightSingle(1, 16731392, 1200)).addLed(new LightSingle(2, 16731392, 1200)).addLed(new LightSingle(3, 16731392, 1200)));
                }
            });
            put(150600, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.23
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 16715008, 1200)).addLed(new LightSingle(1, 16715008, 1200)).addLed(new LightSingle(2, 16715008, 1200)).addLed(new LightSingle(3, 16715008, 1200)));
                }
            });
            put(160100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.24
                {
                    add(new ParamsSegment(new int[]{20, 80, 20, 80}, 16715008, 0L, true, 2));
                }
            });
            put(160200, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.25
                {
                    add(new ParamsSegment(new int[]{20, 80, 20, 80}, 1730303, 0L, true, 3));
                }
            });
            put(160300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.26
                {
                    add(new ParamsSegment(new int[]{20, 80, 20, 80}, 10027263, 0L, true, 4));
                }
            });
            put(160400, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.27
                {
                    add(new ParamsSegment(new int[]{20, 80, 20, 80}, 16747520, 0L, true, 5));
                }
            });
            put(160500, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.28
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 10027263, 1200)).addLed(new LightSingle(1, 10027263, 1200)).addLed(new LightSingle(2, 10027263, 1200)).addLed(new LightSingle(3, 10027263, 1200)));
                }
            });
            put(160600, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.29
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 16747520, 1200)).addLed(new LightSingle(1, 16747520, 1200)).addLed(new LightSingle(2, 16747520, 1200)).addLed(new LightSingle(3, 16747520, 1200)));
                }
            });
            put(160700, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.30
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 1730303, 1200)).addLed(new LightSingle(1, 1730303, 1200)).addLed(new LightSingle(2, 16747520, 1200)).addLed(new LightSingle(3, 1730303, 1200)));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16747520, 3L, true, 2));
                }
            });
            put(160800, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.31
                {
                    add(new FlowingSegment(1200, 2L, true, 2).addLed(new LightSingle(0, 16715008, 1200)).addLed(new LightSingle(1, 16715008, 1200)).addLed(new LightSingle(2, 11176038, 1200)).addLed(new LightSingle(3, 16715008, 1200)));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16715008, 3L, true, 2));
                }
            });
            put(160900, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.32
                {
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, 5L, true, 1).addLed(new LightSingle(0, 10027263, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 10027263, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 10027263, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 10027263, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(161000, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.33
                {
                    add(new MarqueeSegment(ProcessList.PREVIOUS_APP_ADJ, 5L, true, 1).addLed(new LightSingle(0, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 1730303, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 1730303, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(170100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.34
                {
                    add(new MarqueeSegment(1000, 5L, true, 1).addLed(new LightSingle(0, 1769216, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 1769216, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 1769216, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 1769216, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                    add(new MarqueeSegment(1000, 5L, true, 1).addLed(new LightSingle(0, 16747520, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 16747520, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 16747520, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 16747520, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                    add(new MarqueeSegment(1000, 5L, true, 1).addLed(new LightSingle(0, 16715008, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(1, 16715008, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)).addLed(new LightSingle(2, 16715008, new int[]{100, 150, 100, VivoDragStateImpl.VIEW_DURATION}, 0)).addLed(new LightSingle(3, 16715008, new int[]{100, 150, 100, 0}, VivoDragStateImpl.VIEW_DURATION)));
                }
            });
            put(170200, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.35
                {
                    add(new MarqueeSegment(400, 1L, true, 2).addLed(new LightSingle(0, 1730303, new int[]{0, 100, 0, 300}, 0)).addLed(new LightSingle(1, 1730303, new int[]{0, 100, 0, 200}, 100)).addLed(new LightSingle(2, 1730303, new int[]{0, 100, 0, 100}, 200)).addLed(new LightSingle(3, 1730303, new int[]{0, 100, 0, 0}, 300)));
                }
            });
            put(170300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.36
                {
                    add(new ParamsSegment(new int[]{20, 80, 20, 80}, 1730303, 0L, true, 1));
                }
            });
            put(180100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.37
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 1730303, 1200)).addLed(new LightSingle(1, 1730303, 1200)).addLed(new LightSingle(2, 1730303, 1200)).addLed(new LightSingle(3, 1730303, 1200)));
                }
            });
            put(180200, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.38
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 1769216, 1200)).addLed(new LightSingle(1, 1769216, 1200)).addLed(new LightSingle(2, 1769216, 1200)).addLed(new LightSingle(3, 1769216, 1200)));
                }
            });
            put(180300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.39
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 10027263, 4L, true, 3));
                }
            });
            put(180400, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.40
                {
                    add(new ParamsSegment(new int[]{20, 100, 20, 100}, 16715008, 0L, true, 1));
                }
            });
            put(180500, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.41
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16731392, 4L, true, 2));
                }
            });
            put(180600, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.42
                {
                    add(new FlowingSegment(1200, 2L, true, 1).addLed(new LightSingle(0, 16715008, 1200)).addLed(new LightSingle(1, 16715008, 1200)).addLed(new LightSingle(2, 16715008, 1200)).addLed(new LightSingle(3, 16715008, 1200)));
                }
            });
            put(190100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.43
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16744461, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16744461, 3L, true, 1));
                }
            });
            put(190200, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.44
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 5085695, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 5085695, 3L, true, 1));
                }
            });
            put(190300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.45
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16721408, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16721408, 3, true, 1));
                }
            });
            put(190400, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.46
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 3407693, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 3407693, 3L, true, 1));
                }
            });
            put(190500, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.47
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 8453888, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 8453888, 3L, true, 1));
                }
            });
            put(190600, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.48
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 11796479, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 11796479, 3L, true, 1));
                }
            });
            put(190700, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.49
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 13385983, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 13385983, 3L, true, 1));
                }
            });
            put(190800, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.50
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 11176038, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 11176038, 3L, true, 1));
                }
            });
            put(200100, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.51
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16731392, 4L, true, 1));
                }
            });
            put(200200, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.52
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 1730303, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 1730303, 3L, true, 1));
                }
            });
            put(200300, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.53
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16721408, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16721408, 3L, true, 1));
                }
            });
            put(200400, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.54
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 11796479, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 11796479, 3L, true, 1));
                }
            });
            put(200500, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.55
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 16747520, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 16747520, 3L, true, 1));
                }
            });
            put(200600, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.56
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 13385983, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 13385983, 3L, true, 1));
                }
            });
            put(200700, new ArrayList<SegmentBase>() { // from class: com.vivo.services.vivolight.LightEffectCreator.2.57
                {
                    add(new ParamsSegment(new int[]{40, 60, 320, 20}, 11176038, 4L, true, 2));
                    add(new ParamsSegment(new int[]{500, 240, 500, 20}, 11176038, 3L, true, 1));
                }
            });
        }
    };

    public LightEffectCreator(Context ctx, SettingCommonHandler setting) {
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
        SparseArray<Integer> sparseArray;
        int i;
        SparseArray<Integer> sparseArray2;
        int i2;
        int gameCustomModeTimes;
        boolean z;
        boolean z2;
        ArrayList<SegmentBase> arrayList;
        int i3;
        int i4;
        int i5;
        int i6;
        int i7;
        SparseArray<Integer> sparseArray3;
        String str;
        int i8;
        Integer num;
        Integer num2;
        SparseArray<Integer> sparseArray4;
        SparseArray<Integer> sparseArray5;
        int i9;
        byte b;
        SparseArray<Integer> sparseArray6;
        Integer num3;
        SparseArray<Integer> sparseArray7;
        SparseArray<Integer> sparseArray8;
        int sceneSelectColor = -1;
        int i10 = 3;
        int localExtra = -1;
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
        if (lightType == 800) {
            if (!vivoLightRecord.getPreviewFlag()) {
                localExtra = vivoLightRecord.getLocalExtra();
            } else {
                cycleFlag = true;
                duration = 2;
            }
        }
        int sceneEffectType = this.mSetting.getSceneEffectType(lightType);
        String str2 = TAG;
        if (sceneEffectType < 0) {
            VSlog.d(TAG, "Not Setting config scene");
            sceneEffectSubType = 0;
            sparseArray = new SparseArray<>();
            i = 0;
        } else {
            sceneEffectSubType = this.mSetting.getSceneEffectSubType(lightType, sceneEffectType);
            sceneSelectColor = this.mSetting.getSceneSelectColor(lightType, sceneEffectType, sceneEffectSubType);
            if (this.mSetting.getChargeFollowLevelFlag() && lightType == 800 && !vivoLightRecord.getPreviewFlag()) {
                VSlog.d(TAG, "updateConfigRecordInfo charge now stage =" + vivoLightRecord.getLocalExtra());
                sparseArray = SettingCommonHandler.getSettingChargeAutoLightColor(vivoLightRecord.getLocalExtra());
                i = sceneEffectType;
            } else if (sceneSelectColor >= 0) {
                sparseArray = SettingCommonHandler.getSettingConfigLightColor(lightType, sceneEffectType, sceneEffectSubType, sceneSelectColor);
                i = sceneEffectType;
            } else {
                sparseArray = new SparseArray<>();
                i = sceneEffectType;
            }
        }
        if (lightType == 710 && vivoLightRecord.getPreviewFlag() && sparseArray.size() > 4) {
            sparseArray2 = new SparseArray<>();
        } else {
            sparseArray2 = sparseArray;
        }
        if (lightType == 300 && vivoLightRecord.getPreviewFlag() && this.mSetting.queryIncomingFollowAudioToggleStatus()) {
            i2 = 71010;
            cycleFlag = true;
            duration = 1;
        } else if (lightType == 800 && !vivoLightRecord.getPreviewFlag() && localExtra >= 4) {
            i2 = 80001;
        } else {
            i2 = (lightType * 100) + sceneEffectSubType + (i * 10);
        }
        VSlog.d(TAG, "updateConfigRecordInfo, queryId=" + i2 + " colorIdx=" + sceneSelectColor + " colorSize=" + sparseArray2.size());
        ArrayList<SegmentBase> arrayList2 = SEG_CONFIG_LIST.get(Integer.valueOf(i2));
        if (arrayList2 == null) {
            VSlog.d(TAG, "Not config segment info for queryId=" + i2);
            if ((i * 10) + sceneEffectSubType <= 0) {
                VSlog.e(TAG, "Invalid type=" + i + " subType=" + sceneEffectSubType);
                return -1;
            }
            ArrayList<SegmentBase> arrayList3 = SEG_CONFIG_LIST.get(Integer.valueOf((i * 10) + sceneEffectSubType));
            if (arrayList3 == null) {
                VSlog.e(TAG, "Not config segment info for sub queryId =" + ((i * 10) + sceneEffectSubType));
                return -1;
            }
            if ((i * 10) + sceneEffectSubType < 10) {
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
                z2 = true;
            } else {
                z = false;
                z2 = true;
                i10 = gameCustomModeTimes;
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
            i10 = duration;
        }
        int i11 = 0;
        while (i11 < size) {
            FlowingSegment flowingSegment = (SegmentBase) arrayList2.get(i11);
            switch (flowingSegment.getMode()) {
                case 1:
                    arrayList = arrayList2;
                    i3 = gameCustomModeTimes;
                    i4 = localExtra;
                    i5 = lightType;
                    i6 = i11;
                    i7 = size;
                    sparseArray3 = sparseArray2;
                    str = str2;
                    i8 = i;
                    PrebakeSegment prebakeSegment = (PrebakeSegment) flowingSegment;
                    if (i7 == 1 && !z) {
                        vivoLightRecord.addSegment(new PrebakeSegment(prebakeSegment, settingBrightnessBarLevel, sparseArray3, z2, i10));
                        break;
                    } else {
                        vivoLightRecord.addSegment(new PrebakeSegment(prebakeSegment, settingBrightnessBarLevel, sparseArray3));
                        break;
                    }
                case 2:
                    arrayList = arrayList2;
                    i3 = gameCustomModeTimes;
                    i4 = localExtra;
                    i5 = lightType;
                    i6 = i11;
                    i7 = size;
                    sparseArray3 = sparseArray2;
                    str = str2;
                    i8 = i;
                    ParamsSegment paramsSegment = (ParamsSegment) flowingSegment;
                    int iIntValue = 0;
                    if (sparseArray3.size() > 0 && (num = sparseArray3.get(0)) != null) {
                        iIntValue = num.intValue();
                    }
                    if (i7 == 1 && !z) {
                        vivoLightRecord.addSegment(new ParamsSegment(paramsSegment, settingBrightnessBarLevel, iIntValue, z2, i10));
                    } else {
                        vivoLightRecord.addSegment(new ParamsSegment(paramsSegment, settingBrightnessBarLevel, iIntValue));
                    }
                    break;
                case 3:
                    arrayList = arrayList2;
                    i3 = gameCustomModeTimes;
                    i4 = localExtra;
                    i5 = lightType;
                    i6 = i11;
                    i7 = size;
                    sparseArray3 = sparseArray2;
                    str = str2;
                    i8 = i;
                    ConstantDurSegment constantDurSegment = (ConstantDurSegment) flowingSegment;
                    int iIntValue2 = 0;
                    if (sparseArray3.size() > 0 && (num2 = sparseArray3.get(0)) != null) {
                        iIntValue2 = num2.intValue();
                    }
                    if (i7 == 1 && !z) {
                        vivoLightRecord.addSegment(new ConstantDurSegment(constantDurSegment, settingBrightnessBarLevel, iIntValue2, i10));
                    } else {
                        vivoLightRecord.addSegment(new ConstantDurSegment(constantDurSegment, settingBrightnessBarLevel, iIntValue2));
                    }
                    break;
                case 4:
                    arrayList = arrayList2;
                    i3 = gameCustomModeTimes;
                    i4 = localExtra;
                    i5 = lightType;
                    i6 = i11;
                    i7 = size;
                    SparseArray<Integer> sparseArray9 = sparseArray2;
                    str = str2;
                    i8 = i;
                    MarqueeSegment marqueeSegment = (MarqueeSegment) flowingSegment;
                    if (sparseArray9.size() == 4) {
                        sparseArray3 = sparseArray9;
                        sparseArray4 = sparseArray3;
                    } else if (sparseArray9.size() == 1) {
                        sparseArray3 = sparseArray9;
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
                        sparseArray4 = new SparseArray<>();
                    }
                    if (i7 == 1 && !z) {
                        vivoLightRecord.addSegment(new MarqueeSegment(marqueeSegment, settingBrightnessBarLevel, sparseArray4, z2, i10));
                    } else {
                        vivoLightRecord.addSegment(new MarqueeSegment(marqueeSegment, settingBrightnessBarLevel, sparseArray4));
                    }
                    break;
                case 5:
                    FlowingSegment flowingSegment2 = flowingSegment;
                    arrayList = arrayList2;
                    if (sparseArray2.size() == 4) {
                        sparseArray6 = sparseArray2;
                        i3 = gameCustomModeTimes;
                    } else if (sparseArray2.size() == 1 && (num3 = sparseArray2.get(0)) != null) {
                        SparseArray<Integer> sparseArray10 = new SparseArray<>();
                        if (num3 == null) {
                            i3 = gameCustomModeTimes;
                            sparseArray7 = sparseArray10;
                        } else {
                            i3 = gameCustomModeTimes;
                            sparseArray7 = sparseArray10;
                            sparseArray7.put(0, num3);
                            sparseArray7.put(1, num3);
                            sparseArray7.put(2, num3);
                            sparseArray7.put(3, num3);
                        }
                        sparseArray6 = sparseArray7;
                    } else {
                        i3 = gameCustomModeTimes;
                        sparseArray6 = new SparseArray<>();
                    }
                    if (size != 1 || z) {
                        i4 = localExtra;
                        i5 = lightType;
                        i6 = i11;
                        i7 = size;
                        sparseArray8 = sparseArray2;
                        str = str2;
                        i8 = i;
                        vivoLightRecord.addSegment(new FlowingSegment(flowingSegment2, settingBrightnessBarLevel, sparseArray6));
                    } else {
                        i4 = localExtra;
                        i5 = lightType;
                        i7 = size;
                        sparseArray8 = sparseArray2;
                        str = str2;
                        i6 = i11;
                        i8 = i;
                        vivoLightRecord.addSegment(new FlowingSegment(flowingSegment2, settingBrightnessBarLevel, sparseArray6, z2, i10));
                    }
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
                if (vivoLightRecord.getLightType() > 1000) {
                    i9 = i6;
                    if (i7 - 1 == i9) {
                        vivoLightRecord.addSegment(new ConstantDurSegment(11176038, 500, 0));
                    }
                } else {
                    i9 = i6;
                }
            } else {
                i9 = i6;
                b = 1000;
            }
            i11 = i9 + 1;
            sparseArray2 = sparseArray3;
            size = i7;
            gameCustomModeTimes = i3;
            arrayList2 = arrayList;
            i = i8;
            localExtra = i4;
            lightType = i5;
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
        int queryId = (lightType * 100) + (type * 10) + subType;
        ArrayList<SegmentBase> segList = SEG_CONFIG_LIST.get(Integer.valueOf(queryId));
        int commonId = -1;
        if (segList == null) {
            VSlog.d(TAG, "Not config segment info for queryId=" + queryId);
            int tempId = (type * 10) + subType;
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
