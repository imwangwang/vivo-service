package com.vivo.services.rms.display;

import android.os.IBinder;
import android.os.SystemClock;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.display.scene.BaseScene;
import com.vivo.services.rms.display.scene.PowerScene;
import com.vivo.services.rms.sdk.Consts;

/* loaded from: classes.dex */
public class RefreshRateRequest implements ProcessInfo.StateChangeListener, Comparable<RefreshRateRequest> {
    public int arg1;
    public int arg2;
    public ProcessInfo caller;
    public ProcessInfo client;
    public int configBits;
    public long createTime;
    public IBinder displayToken;
    public int duration;
    public int flags;
    public int fps;
    public String handle;
    public BaseScene owner;
    public int priority;
    public int realFps;
    public String reason;
    public int reqConfigBits;
    public int reqDFps;
    public int reqFps;
    public int reqResolution;
    public int reqStates;
    public int resolution;
    public int reqDisplay = -1;
    public boolean listenerRegistered = false;

    public boolean isTimeout() {
        return isTimeout(SystemClock.uptimeMillis());
    }

    public boolean isTimeout(long now) {
        return this.duration > 0 && now - this.createTime > ((long) this.duration);
    }

    public boolean update(PhysicalDisplay display) {
        return this.owner.updateByDisplay(display, this);
    }

    public boolean isAnimation() {
        return SceneManager.ANIMATION_SCENE.equals(this.owner.getName());
    }

    public boolean isThermal() {
        return this.priority == PowerScene.thermalPriority();
    }

    public boolean isAlwaysRespectAppRequest() {
        return this.priority == 80010;
    }

    public boolean isInteraction(int type) {
        return this.priority == SceneManager.INTERACTION_PRIORITY + type;
    }

    public boolean isAppRequestScene(int type) {
        return this.priority == SceneManager.APP_REQUEST_PRIORITY + type;
    }

    public boolean isMaxPriorityInFixRateScene() {
        return this.priority == 105100;
    }

    public void registerStateChangeListener() {
        if (!this.listenerRegistered && this.client != null) {
            this.client.addStateChangedListener(this);
            this.listenerRegistered = true;
        }
    }

    public void unregisterStateChangeListener() {
        if (this.listenerRegistered) {
            this.client.removeStateChangedListener(this);
            this.listenerRegistered = false;
        }
    }

    @Override // com.vivo.services.rms.ProcessInfo.StateChangeListener
    public void onStateChanged(int mask, boolean hasState, ProcessInfo processInfo) {
        if (this.client != null && (this.reqStates & mask) != 0) {
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
        }
    }

    public boolean hasFocus() {
        return this.client != null && this.client.hasFocus();
    }

    public boolean isValid(PhysicalDisplay display) {
        return this.owner.isValid(display, this);
    }

    public boolean isUseDFps(PhysicalDisplay display) {
        return (this.owner.getFlags(display, this) & 36) != 0;
    }

    public boolean isUsePrivateFps(PhysicalDisplay display) {
        return (this.owner.getFlags(display, this) & 2) != 0;
    }

    public boolean isNeedMoreModes() {
        boolean isNeedMoreModes = false | (GlobalConfigs.isEnable1H1P() && this.priority >= 105000);
        return isNeedMoreModes | (GlobalConfigs.isEnableDC1P() && this.priority >= 105000);
    }

    public boolean isCTSRequest() {
        return (this.flags & 8192) != 0;
    }

    public boolean isAdustFpsByCondition(PhysicalDisplay display) {
        return (this.owner.getFlags(display, this) & 16384) != 0;
    }

    public boolean isEnableInputTouch(PhysicalDisplay display) {
        return (this.owner.getFlags(display, this) & 32768) != 0;
    }

    public int getTargetFps() {
        int limitFps;
        int appFps;
        int targetFps = (this.reqDFps <= 0 || this.reqDFps >= this.realFps) ? this.realFps : this.reqDFps;
        if (this.client == null || (this.flags & SceneManager.FLAG_FRAME_PACING) == 0) {
            return targetFps;
        }
        if ((this.flags & 128) != 0 && (appFps = this.arg1 & 255) > 0 && appFps < targetFps) {
            targetFps = appFps;
        }
        if ((this.flags & 256) != 0 && (limitFps = (this.arg1 >> 8) & 255) > 0 && limitFps < targetFps) {
            return limitFps;
        }
        return targetFps;
    }

    @Override // java.lang.Comparable
    public int compareTo(RefreshRateRequest o) {
        return o.priority - this.priority;
    }

    public String toString(PhysicalDisplay display) {
        return toString(display, false);
    }

    public String toString(PhysicalDisplay display, boolean update) {
        if (update) {
            update(display);
        }
        StringBuilder builder = new StringBuilder(128);
        builder.append("{");
        builder.append("scene=");
        builder.append(this.owner.getName());
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("display=");
        if (this.reqDisplay == -1) {
            builder.append("all");
        } else {
            builder.append(display.getName());
        }
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("handle=");
        builder.append(this.handle);
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("reason=");
        builder.append(this.reason);
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("resolution=");
        builder.append(String.format("%dx%d", Integer.valueOf(DisplayConfig.toWidth(this.reqResolution)), Integer.valueOf(DisplayConfig.toHeight(this.reqResolution))));
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        if (this.reqFps == this.realFps) {
            builder.append("fps=");
            builder.append(this.reqFps);
            builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        } else {
            builder.append("fps=");
            builder.append(this.reqFps);
            builder.append("->");
            builder.append(this.realFps);
            builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        }
        builder.append("dFps=");
        builder.append(this.reqDFps);
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("configsBits=");
        builder.append(String.format("0x%x", Integer.valueOf(this.reqConfigBits)));
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("states=");
        builder.append(this.reqStates == 0 ? "0" : Consts.ProcessStates.getName(this.reqStates));
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("duration=");
        builder.append(this.duration);
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("priority=");
        builder.append(this.priority);
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("caller=");
        builder.append(this.caller.mPid);
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("client=");
        builder.append(this.client != null ? this.client.mPid : 0);
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("flags=");
        builder.append(String.format("0x%x", Integer.valueOf(this.owner.getFlags(display, this))));
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("arg1=");
        builder.append(this.arg1);
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("arg2=");
        builder.append(this.arg2);
        builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
        builder.append("elapsed=");
        builder.append(SystemClock.uptimeMillis() - this.createTime);
        builder.append("ms");
        builder.append("}");
        return builder.toString();
    }

    public String toString() {
        return String.format("handle=%s,sceneName=%s,reason=%s,reqDisplay=%d,reqResolution=%d,reqFps=%d,reqDFps=%d,reqConfigBits=%d,reqStates=%d,priority=%d,duration=%d,caller=%d,client=%d,flags=0x%x arg1=%d arg2=%d", this.handle, this.owner.getName(), this.reason, Integer.valueOf(this.reqDisplay), Integer.valueOf(this.reqResolution), Integer.valueOf(this.reqFps), Integer.valueOf(this.reqDFps), Integer.valueOf(this.reqConfigBits), Integer.valueOf(this.reqStates), Integer.valueOf(this.priority), Integer.valueOf(this.duration), Integer.valueOf(this.caller != null ? this.caller.mPid : -1), Integer.valueOf(this.client != null ? this.client.mPid : -1), Integer.valueOf(this.flags), Integer.valueOf(this.arg1), Integer.valueOf(this.arg2));
    }
}
