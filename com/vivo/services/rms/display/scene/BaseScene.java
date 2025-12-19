package com.vivo.services.rms.display.scene;

import android.os.IBinder;
import android.os.SystemClock;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.display.ConfigBitsManager;
import com.vivo.services.rms.display.DisplayConfig;
import com.vivo.services.rms.display.GlobalConfigs;
import com.vivo.services.rms.display.PhysicalDisplay;
import com.vivo.services.rms.display.PhysicalDisplayManager;
import com.vivo.services.rms.display.RefreshRateRequest;
import com.vivo.services.rms.display.SceneManager;
import com.vivo.services.rms.display.WindowRequestManager;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;

/* loaded from: classes.dex */
public abstract class BaseScene {
    protected static final PhysicalDisplayManager DISPLAY_MANAGER = PhysicalDisplayManager.getInstance();
    private static final int FGACTIVITY_STATE_EPSILON_TIME = 3000;
    private static final String REASON_FOR_VIDEO_PREFIX = "video:";
    public static final String TAG = "RefreshRateAdjuster";
    protected final HashSet<String> mDisabledReasons;
    protected boolean mEnable;
    protected String mName;
    protected boolean mPowerFirst;
    protected int mPriority;
    protected final SceneManager mSceneManager;

    public BaseScene(SceneManager mng, String name, int priority) {
        this(mng, name, priority, false);
    }

    public BaseScene(SceneManager mng, String name, int priority, boolean powerFirst) {
        this.mEnable = true;
        this.mPowerFirst = false;
        this.mDisabledReasons = new HashSet<>();
        this.mSceneManager = mng;
        this.mName = name;
        this.mPriority = priority;
        this.mPowerFirst = powerFirst;
    }

    public String getName() {
        return this.mName;
    }

    public boolean isFixRateScene() {
        return SceneManager.FIX_RATE_SCENE.equals(this.mName);
    }

    public int getPriority() {
        return this.mPriority;
    }

    public boolean isPowerFirst() {
        return this.mPowerFirst;
    }

    public void setDisabledReasons(Collection<? extends String> c) {
        synchronized (this) {
            this.mDisabledReasons.clear();
            if (c != null) {
                this.mDisabledReasons.addAll(c);
            }
        }
    }

    public boolean isEnable() {
        return this.mEnable;
    }

    public void setEnable(boolean enable) {
        this.mEnable = enable;
    }

    public SceneManager getSceneManager() {
        return this.mSceneManager;
    }

    public RefreshRateRequest createRequest(String handle, String reason, int reqDisplay, int reqResolution, int reqFps, int reqDFps, int reqConfigBits, int reqStates, int priority, int duration, ProcessInfo caller, ProcessInfo client, int flags, int arg1, int arg2) {
        if (!isAllowed(reason)) {
            return null;
        }
        IBinder displayToken = null;
        if ((flags & 2048) != 0 && (displayToken = DISPLAY_MANAGER.getVivoDm().getDisplayToken(arg1)) == null) {
            VLog.d("RefreshRateAdjuster", "displayToken is invalid");
            return null;
        }
        RefreshRateRequest request = new RefreshRateRequest();
        request.createTime = SystemClock.uptimeMillis();
        request.owner = this;
        request.handle = handle;
        request.reason = reason;
        request.reqDisplay = reqDisplay;
        request.reqResolution = reqResolution == -1 ? 0 : reqResolution;
        request.reqFps = reqFps;
        request.reqDFps = reqDFps;
        request.reqConfigBits = reqConfigBits;
        request.reqStates = reqStates;
        request.priority = getPriority(priority);
        request.duration = getDuration(request, duration);
        request.caller = caller;
        request.client = client;
        request.flags = flags;
        request.arg1 = arg1;
        request.arg2 = arg2;
        request.displayToken = displayToken;
        if (client != null && reqStates != 0) {
            request.registerStateChangeListener();
        }
        return request;
    }

    public void releaseRequest(RefreshRateRequest request) {
        if (request.client != null) {
            request.unregisterStateChangeListener();
        }
    }

    private boolean isAllowed(String reason) {
        if (reason == null) {
            return false;
        }
        synchronized (this) {
            if (this.mDisabledReasons.isEmpty()) {
                return true;
            }
            Iterator<String> it = this.mDisabledReasons.iterator();
            while (it.hasNext()) {
                String key = it.next();
                if (reason.startsWith(key)) {
                    return false;
                }
            }
            return true;
        }
    }

    public boolean needRemove(RefreshRateRequest request) {
        if (request.caller == null || request.caller.isAlive()) {
            return (request.client == null || request.client.isAlive() || (request.flags & 16) != 0) ? false : true;
        }
        return true;
    }

    public boolean isValid(PhysicalDisplay display, RefreshRateRequest request) {
        if (request.client == null || request.reqStates == 0) {
            return true;
        }
        int reqStates = request.reqStates;
        if ((request.flags & 1024) != 0 && (request.reqStates & 1024) != 0 && request.client.isWindowInMainScreen()) {
            reqStates &= -1025;
        }
        if (((request.flags & 4096) != 0 && !request.client.isInFreeform()) || !request.client.hasStates(reqStates)) {
            return false;
        }
        if ((reqStates & 1) != 0 && request.client.getInvisibleTime() >= 3000) {
            return false;
        }
        if (request.reqDisplay != -1 || WindowRequestManager.getInstance().isInPhysicalDisplay(request.client)) {
            return (request.reason != null && request.reason.startsWith(REASON_FOR_VIDEO_PREFIX) && GlobalConfigs.isPromotionEnabled(display.getIdx())) ? false : true;
        }
        return false;
    }

    protected int getDuration(RefreshRateRequest request, int duration) {
        return duration;
    }

    protected int getRealFps(PhysicalDisplay display, RefreshRateRequest request) {
        int minFps = request.reason != SceneManager.FPS_SET_BY_ADB ? GlobalConfigs.getMinDFps() : 1;
        int fps = display.toRealFps(request.reqFps, request.flags);
        return Math.max(Math.min(fps, display.getMaxRefreshRate()), minFps);
    }

    public int getFlags(PhysicalDisplay display, RefreshRateRequest request) {
        return request.flags;
    }

    protected int getPriority(int priority) {
        if (priority > 100) {
            priority = 100;
        } else if (priority < -100) {
            priority = -100;
        }
        return this.mPriority + priority;
    }

    public boolean updateByDisplay(PhysicalDisplay display, RefreshRateRequest request) {
        if ((request.flags & 64) != 0) {
            request.realFps = display.toRealFps(request.reqFps, request.flags);
            request.fps = request.realFps;
            return false;
        }
        request.resolution = getResolutionByDisplay(display, request);
        request.realFps = updateForSpecialScene(request, getRealFps(display, request));
        request.fps = getFpsByDisplay(display, request);
        request.configBits = getConfigBitsByDisplay(display, request);
        return request.fps != 0;
    }

    public boolean hasSpecialSceneLimit() {
        return GlobalConfigs.getLimitFpsForSmartWindow() > 0;
    }

    public int updateForSpecialScene(RefreshRateRequest request, int realFps) {
        int limitFps;
        if (request.priority < 105000 && (limitFps = GlobalConfigs.getLimitFpsForSmartWindow()) > 0 && realFps > 0 && limitFps < realFps && GlobalConfigs.getSmartWindowState()) {
            VLog.d("RefreshRateAdjuster", String.format("handle=%s: LimitFps-SmartWindow:%d->%d", request.handle, Integer.valueOf(realFps), Integer.valueOf(limitFps)));
            return limitFps;
        }
        return realFps;
    }

    protected int getResolutionByDisplay(PhysicalDisplay display, RefreshRateRequest request) {
        int resolution = request.reqResolution > 0 ? request.reqResolution : display.getResolution();
        if (display.isResolutionSupported(resolution)) {
            return resolution;
        }
        return 0;
    }

    protected int getFpsByDisplay(PhysicalDisplay display, RefreshRateRequest request) {
        DisplayConfig config = display.findDisplayMode(request.resolution, request.realFps, 0, request.isUsePrivateFps(display), request.priority < 105050, display.isNeedMoreModes(request));
        if (config != null) {
            return config.fps;
        }
        return 0;
    }

    protected int getConfigBitsByDisplay(PhysicalDisplay display, RefreshRateRequest request) {
        if (GlobalConfigs.DISABLE_CONFIG_BITS || DISPLAY_MANAGER.isRespectAppRequestedMode() || !display.hasConfigBits()) {
            return 0;
        }
        int flags = getFlags(display, request);
        boolean usePrivateFps = (flags & 2) != 0;
        boolean ignoreBrightness = (flags & 8) != 0;
        int configBits = 0;
        if (request.reqConfigBits != 0 && display.isConfigBitsAllowed(request.resolution, request.fps, request.reqConfigBits, usePrivateFps, ignoreBrightness)) {
            configBits = request.reqConfigBits;
        }
        if (configBits == 0 && (flags & 1) == 0) {
            return ConfigBitsManager.getInstance().getConfigBits(display, request.resolution, request.fps, usePrivateFps, ignoreBrightness);
        }
        return configBits;
    }

    public String toString() {
        String str;
        synchronized (this) {
            str = String.format("%s priority=%d powerFirst=%s enable=%s disabled=%s", this.mName, Integer.valueOf(this.mPriority), String.valueOf(this.mPowerFirst), String.valueOf(this.mEnable), this.mDisabledReasons);
        }
        return str;
    }
}
