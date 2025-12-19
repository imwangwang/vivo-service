package com.vivo.services.rms.display.scene;

import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.RefreshRateRequest;
import com.vivo.services.rms.display.SceneManager;

/* loaded from: classes.dex */
public class InteractionScene extends BaseScene {
    public static final String INPUT_REASON = "touch";
    public static final int PRIORITY_FOR_INPUT = 30;
    public static final int PRIORITY_FOR_USER_SETTING = 0;
    public static final int PRIORITY_FOR_WINDOW_MAX = 20;
    public static final int PRIORITY_FOR_WINDOW_MIN = 10;

    public InteractionScene(SceneManager mng) {
        super(mng, SceneManager.INTERACTION_SCENE, SceneManager.INTERACTION_PRIORITY);
    }

    @Override // com.vivo.services.rms.display.scene.BaseScene
    public boolean updateByDisplay(PhysicalDisplay display, RefreshRateRequest request) {
        boolean z = false;
        if (request.isInteraction(30)) {
            if (GlobalConfigs.enableAdjustFpsTouchIdleState() && GlobalConfigs.isSfIdleState() && GlobalConfigs.isUseIdle(display)) {
                z = true;
            }
            boolean adjustFpsIdleState = z;
            request.reqFps = adjustFpsIdleState ? GlobalConfigs.sIdleRefreshRate : display.getWindowMaxFps();
            if (GlobalConfigs.adjustFpsByNightModeEnable()) {
                request.reqFps = request.reqFps == 90 ? GlobalConfigs.getAdjustFpsByNightMode() : request.reqFps;
            }
            if (request.isEnableInputTouch(display) && GlobalConfigs.adjustWindowMaxFpsEnable(display)) {
                request.reqFps = request.reqFps == 90 ? GlobalConfigs.getAdjustWindowMaxFps() : request.reqFps;
            }
            request.reqConfigBits = display.getWindowConfigBits();
        } else if (request.isInteraction(0)) {
            boolean ignoreInput = GlobalConfigs.isIgnoreInput(display);
            request.reqFps = ignoreInput ? GlobalConfigs.getUserSettingMaxRefreshRate() : GlobalConfigs.getUserSettingMinRefreshRate();
        } else if (request.isInteraction(20)) {
            if (GlobalConfigs.getTouchMaxFollowAnimationFps() || GlobalConfigs.isTouchMaxFollowAnimation(display)) {
                boolean ignoreInput2 = GlobalConfigs.isIgnoreInput(display);
                request.reqFps = ignoreInput2 ? GlobalConfigs.getAnimationRefreshRate() : display.getWindowMaxFps();
            } else if (GlobalConfigs.adjustFpsByNightModeEnable()) {
                request.reqFps = request.reqFps == 90 ? GlobalConfigs.getAdjustFpsByNightMode() : request.reqFps;
            }
            if (request.isAdustFpsByCondition(display) && GlobalConfigs.adjustFpsByCondition(display)) {
                request.reqFps = request.reqFps == 90 ? GlobalConfigs.getUserSettingMaxRefreshRate() : request.reqFps;
            }
        } else if (request.isInteraction(10) && GlobalConfigs.enableTouchMinFollowTouchMax()) {
            RefreshRateRequest activeRequest = display.getActiveRequest();
            if (activeRequest != null && activeRequest.isInteraction(30) && GlobalConfigs.isSfIdleState() && activeRequest.reqFps == 90) {
                request.reqFps = activeRequest.reqFps;
            } else if (!GlobalConfigs.isSfIdleState()) {
                request.reqFps = display.getWindowMinFps();
            }
        }
        return super.updateByDisplay(display, request);
    }

    @Override // com.vivo.services.rms.display.scene.BaseScene
    public int getFlags(PhysicalDisplay display, RefreshRateRequest request) {
        return request.isInteraction(30) ? request.flags | display.getWindowFlags() : request.flags;
    }

    @Override // com.vivo.services.rms.display.scene.BaseScene
    public boolean isValid(PhysicalDisplay display, RefreshRateRequest request) {
        if (!super.isValid(display, request)) {
            return false;
        }
        boolean ignoreInput = GlobalConfigs.isIgnoreInput(display) && !request.isEnableInputTouch(display);
        if (request.isInteraction(30)) {
            return !ignoreInput;
        }
        if (request.isInteraction(20)) {
            return ignoreInput;
        }
        return true;
    }
}
