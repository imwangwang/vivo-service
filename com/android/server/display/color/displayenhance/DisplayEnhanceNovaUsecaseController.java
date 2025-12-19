package com.android.server.display.color.displayenhance;

import android.content.Context;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemProperties;
import android.view.MotionEvent;
import com.android.server.display.color.colormanager.VivoColorManagerService;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.display.common.utils.VivoLcmUtils;
import com.android.server.wm.ActivityTaskManagerService;
import com.vivo.services.game.GameInjectorImpl;
import java.util.List;
import vivo.common.IVivoDisplayEnhanceCallback;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class DisplayEnhanceNovaUsecaseController {
    static final String TAG = "DisplayEnhanceNovaUsecaseController";
    public static final int VIVO_DISPLAY_ENHANCE_GAME_SUPERRESOLUTION = 9;
    public static final int VIVO_DISPLAY_ENHANCE_VIDEO_SUPERRESOLUTION = 8;
    private static DisplayEnhanceNovaUsecaseController sDisplayEnhanceNovaUsecaseController = null;
    private boolean ENABLE_IC;
    private String mIcVersion;
    NovaUsecaseControllerV1 mNovaUsecaseControllerV1;
    NovaUsecaseControllerV3 mNovaUsecaseControllerV3;

    public static DisplayEnhanceNovaUsecaseController getInstance() {
        return sDisplayEnhanceNovaUsecaseController;
    }

    public static DisplayEnhanceNovaUsecaseController getInstance(ActivityTaskManagerService atm, Context context) {
        if (sDisplayEnhanceNovaUsecaseController == null) {
            synchronized (DisplayEnhanceNovaUsecaseController.class) {
                if (sDisplayEnhanceNovaUsecaseController == null) {
                    sDisplayEnhanceNovaUsecaseController = new DisplayEnhanceNovaUsecaseController(atm, context);
                }
            }
        }
        return sDisplayEnhanceNovaUsecaseController;
    }

    private DisplayEnhanceNovaUsecaseController(ActivityTaskManagerService atm, Context context) {
        this.mIcVersion = "NT72325_IC1.0_V2.0";
        boolean z = false;
        this.ENABLE_IC = false;
        if (isNovaAvailable() && SystemProperties.getBoolean(LcmProperty.DISPLAYIC_ENABLE, true)) {
            z = true;
        }
        this.ENABLE_IC = z;
        this.mIcVersion = SystemProperties.get(LcmProperty.VIVO_NOVA_DISPLAY_VER, "NT72325_IC1.0_V2.0");
        VSlog.d(TAG, "init DisplayEnhanceNovaUsecaseController isNovaAvailable = " + isNovaAvailable() + "， ENABLE_IC = " + this.ENABLE_IC + " version = " + this.mIcVersion);
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3 = new NovaUsecaseControllerV3(atm, context);
            } else {
                this.mNovaUsecaseControllerV1 = new NovaUsecaseControllerV1(atm, context);
            }
        }
    }

    boolean isIcVersionV3(String version) {
        if (version == null || version.contains("NT72325") || version.contains("NT72326")) {
            return false;
        }
        return true;
    }

    public void init() {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3.init();
            } else {
                this.mNovaUsecaseControllerV1.init();
            }
        }
    }

    public void setVivoColorManager(VivoColorManagerService colorManager) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3.setVivoColorManager(colorManager);
            } else {
                this.mNovaUsecaseControllerV1.setVivoColorManager(colorManager);
            }
        }
    }

    public void onBacklightStateChangedInternal(int displayId, int state, int brightness) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3.onBacklightStateChangedInternal(displayId, state, brightness);
            } else {
                this.mNovaUsecaseControllerV1.onBacklightStateChangedInternal(displayId, state, brightness);
            }
        }
    }

    public void sendCommandToIC(String packageName, Bundle bundle) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3.sendCommandToIC(packageName, bundle);
            } else {
                this.mNovaUsecaseControllerV1.sendCommandToIC(packageName, bundle);
            }
        }
    }

    public void registerIcStateCallback(String packageName, IVivoDisplayEnhanceCallback callback) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3.registerIcStateCallback(packageName, callback);
            } else {
                this.mNovaUsecaseControllerV1.registerIcStateCallback(packageName, callback);
            }
        }
    }

    public void unregisterIcStateCallback(String packageName, IVivoDisplayEnhanceCallback callback) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3.unregisterIcStateCallback(packageName, callback);
            } else {
                this.mNovaUsecaseControllerV1.unregisterIcStateCallback(packageName, callback);
            }
        }
    }

    public List<String> getSupportList(int type) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                return this.mNovaUsecaseControllerV3.getSupportList(type);
            }
            return this.mNovaUsecaseControllerV1.getSupportList(type);
        }
        return null;
    }

    public void setDisplayEnhanceState(int type, int state) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3.setDisplayEnhanceState(type, state);
            } else {
                this.mNovaUsecaseControllerV1.setDisplayEnhanceState(type, state);
            }
        }
    }

    public int getDisplayEnhanceState(int type) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                return this.mNovaUsecaseControllerV3.getDisplayEnhanceState(type);
            }
            return this.mNovaUsecaseControllerV1.getDisplayEnhanceState(type);
        }
        return 0;
    }

    public int getPackageSettingState(int type, String name) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                return this.mNovaUsecaseControllerV3.getPackageSettingState(type, name);
            }
            return this.mNovaUsecaseControllerV1.getPackageSettingState(type, name);
        }
        return 0;
    }

    public void setPackageSettingState(int type, String name, int state) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3.setPackageSettingState(type, name, state);
            } else {
                this.mNovaUsecaseControllerV1.setPackageSettingState(type, name, state);
            }
        }
    }

    public int setDisplayEnhanceConfigure(int type, int[] values, int count) {
        return setDisplayEnhanceConfigure(type, values, count, true);
    }

    public void onGameVSRFailed(int type, int[] values, int count) {
        setDisplayEnhanceConfigure(type, values, count, false);
    }

    private int setDisplayEnhanceConfigure(int type, int[] values, int count, boolean canUseVSR) {
        if (canUseVSR && GameInjectorImpl.getInstance().handleByGameVSR(type, values, count)) {
            VSlog.i(TAG, "handleByGameVSR, skip LDSR!");
            return 1;
        }
        if (!this.ENABLE_IC) {
            return 1;
        }
        if (isIcVersionV3(this.mIcVersion)) {
            return this.mNovaUsecaseControllerV3.setDisplayEnhanceConfigure(type, values, count);
        }
        return this.mNovaUsecaseControllerV1.setDisplayEnhanceConfigure(type, values, count);
    }

    public int getDisplayEnhanceConfigure(int type, int[] values, int count) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                return this.mNovaUsecaseControllerV3.getDisplayEnhanceConfigure(type, values, count);
            }
            return this.mNovaUsecaseControllerV1.getDisplayEnhanceConfigure(type, values, count);
        }
        return 1;
    }

    public int getCurrentIcState() {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                return this.mNovaUsecaseControllerV3.getCurrentIcState();
            }
            return this.mNovaUsecaseControllerV1.getCurrentIcState();
        }
        return 0;
    }

    public void notifySurfaceViewChange(boolean visible, Rect frame, String blastSc) {
        if (this.ENABLE_IC) {
            if (isIcVersionV3(this.mIcVersion)) {
                this.mNovaUsecaseControllerV3.notifySurfaceViewChange(visible, frame, blastSc);
            } else {
                this.mNovaUsecaseControllerV1.notifySurfaceViewChange(visible, frame, blastSc);
            }
        }
    }

    public void onTransitionStart(int syncId, int type, String reason) {
        if (this.ENABLE_IC && isIcVersionV3(this.mIcVersion)) {
            this.mNovaUsecaseControllerV3.onTransitionStart(syncId, type, reason);
        }
    }

    public void onTransitionFinished(int syncId) {
        if (this.ENABLE_IC && isIcVersionV3(this.mIcVersion)) {
            this.mNovaUsecaseControllerV3.onTransitionFinished(syncId);
        }
    }

    public boolean isNovaAvailable() throws NumberFormatException {
        String extic_enable_str = VivoLcmUtils.readKernelNode("/sys/lcm/extic_enable");
        try {
            int enable = Integer.parseInt(extic_enable_str);
            boolean result = enable == 1;
            VSlog.d(TAG, "extic_enable_str = " + extic_enable_str);
            return result;
        } catch (Exception e) {
            VSlog.d(TAG, "parseInt error!");
            return false;
        }
    }

    public void goToSleepInternal() {
        if (this.ENABLE_IC && isIcVersionV3(this.mIcVersion)) {
            this.mNovaUsecaseControllerV3.goToSleepInternal();
        }
    }

    public void setPowerModeForStateInternal(int mode) {
        if (this.ENABLE_IC && isIcVersionV3(this.mIcVersion)) {
            this.mNovaUsecaseControllerV3.setPowerModeForStateInternal(mode);
        }
    }

    public int getDisplayEnhanceMemcFps() {
        if (this.ENABLE_IC && isIcVersionV3(this.mIcVersion)) {
            return this.mNovaUsecaseControllerV3.getDisplayEnhanceMemcFps();
        }
        return 0;
    }

    public void notifyNovaMotionEvent(MotionEvent event) {
        if (this.ENABLE_IC && isIcVersionV3(this.mIcVersion)) {
            this.mNovaUsecaseControllerV3.notifyNovaMotionEvent(event);
        }
    }

    public int getDisplayEnhanceStepAllow() {
        if (this.ENABLE_IC && isIcVersionV3(this.mIcVersion)) {
            return this.mNovaUsecaseControllerV3.getDisplayEnhanceStepAllow();
        }
        return 0;
    }
}
