package com.vivo.services.rms.display.scene;

import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.RefreshRateRequest;
import com.vivo.services.rms.display.SceneManager;

/* loaded from: classes.dex */
public class AnimationScene extends BaseScene {
    public static final String ACTIVITY_IN_TASK_ANIMATION_NAME = "ActivityInTaskAnimation";
    private static final int ANIMATION_DURATION = 180000;
    public static final int ANIMATION_MAX_PRIORITY = 50;
    public static final String FREEFORM_ANIMATION_NAME = "freeform";
    public static final String INSETS_CONTROLLER_ANIMATION_NAME = "InsetsController";
    private static final int MIN_ANIMATION_IN_APP_FPS = 60;
    public static final String SCREEN_ROTATION_ANIMATION_NAME = "ScreenRotationAnimation";
    public static final String WINDOW_ANIMATION_NAME = "Windowanimator";

    public AnimationScene(SceneManager mng) {
        super(mng, SceneManager.ANIMATION_SCENE, SceneManager.ANIMATION_PRIORITY);
    }

    @Override // com.vivo.services.rms.display.scene.BaseScene
    protected int getRealFps(PhysicalDisplay display, RefreshRateRequest request) {
        if (request.reqFps != 0) {
            return super.getRealFps(display, request);
        }
        if (request.realFps > 0 && !hasSpecialSceneLimit()) {
            return request.realFps;
        }
        int reqFps = GlobalConfigs.getAnimationRefreshRate();
        boolean isAnimationFollowWindowReqFps = false;
        boolean animationNoHighRate = (request.priority == this.mPriority && !GlobalConfigs.isAnimationHighRate()) || (request.priority == this.mPriority - 1 && !GlobalConfigs.isActivitySwitchHightRate());
        if (animationNoHighRate) {
            reqFps = Math.min(reqFps, display.getWindowMaxFps());
        } else if (request.reason != null && request.reason.startsWith("freeform")) {
            reqFps = Math.max(reqFps, display.getActiveFps());
        } else if (request.reason != null && (request.reason.contains(ACTIVITY_IN_TASK_ANIMATION_NAME) || request.reason.contains(WINDOW_ANIMATION_NAME))) {
            int fps = display.getWindowReqFps() > 0 ? display.getWindowReqFps() : display.getWindowMaxFps();
            if (fps > 60 && !GlobalConfigs.getTouchMaxFollowAnimationFps() && !GlobalConfigs.adjustFpsByNightModeEnable()) {
                isAnimationFollowWindowReqFps = true;
            }
            int reqFps2 = isAnimationFollowWindowReqFps ? fps : reqFps;
            reqFps = GlobalConfigs.isGameMode() ? Math.max(reqFps2, display.getActiveFps()) : reqFps2;
        }
        RefreshRateRequest activeRequest = display.getActiveRequest();
        if (activeRequest != null && activeRequest.isAnimation() && activeRequest.realFps > 0 && activeRequest.realFps > reqFps) {
            return activeRequest.realFps;
        }
        return reqFps;
    }

    private boolean isAnimation(RefreshRateRequest request) {
        return request.priority <= this.mPriority + 50;
    }

    @Override // com.vivo.services.rms.display.scene.BaseScene
    protected int getDuration(RefreshRateRequest request, int duration) {
        if (isAnimation(request)) {
            return duration > 0 ? duration : ANIMATION_DURATION;
        }
        return duration;
    }
}
