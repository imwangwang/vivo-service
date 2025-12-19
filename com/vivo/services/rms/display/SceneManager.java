package com.vivo.services.rms.display;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.display.scene.AnimationScene;
import com.vivo.services.rms.display.scene.AppRequestScene;
import com.vivo.services.rms.display.scene.BaseScene;
import com.vivo.services.rms.display.scene.DynamicScene;
import com.vivo.services.rms.display.scene.InteractionScene;
import com.vivo.services.rms.display.scene.PowerScene;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;

/* loaded from: classes.dex */
public class SceneManager implements Handler.Callback {
    public static final int ANIMATION_PRIORITY = 100000;
    public static final String ANIMATION_SCENE = "Animation";
    public static final int APP_REQUEST_PRIORITY = 80000;
    public static final String APP_REQUEST_SCENE = "AppRequest";
    private static final PhysicalDisplayManager DISPLAY_MANAGER = PhysicalDisplayManager.getInstance();

    @Deprecated
    public static final int EXTRA_CONFIG_BITS_SHIFT = 8;

    @Deprecated
    public static final int EXTRA_DFPS_SHIFT = 16;

    @Deprecated
    public static final int EXTRA_FLAG_CONFIG_BITS = 4;

    @Deprecated
    public static final int EXTRA_FLAG_IGNORE_BRIGHTNESS = 16;

    @Deprecated
    public static final int EXTRA_FLAG_MASK = 255;

    @Deprecated
    public static final int EXTRA_FLAG_REJECT_OTHER_BITS = 8;

    @Deprecated
    public static final int EXTRA_FLAG_REQ_DFPS = 2;

    @Deprecated
    public static final int EXTRA_FLAG_USE_PRIVATE_FPS = 1;
    public static final int FIX_RATE_PRIORITY = 105000;
    public static final String FIX_RATE_SCENE = "FixRate";
    public static final int FLAG_ADJUST_FPS_BY_CONDITION = 16384;
    public static final int FLAG_APP_SET_VIVO_VSYNC_RATE = 131072;
    public static final int FLAG_CP_SET_FLAGS = 2048;
    public static final int FLAG_ENABLE_INPUT_TOUCH = 32768;
    public static final int FLAG_FP_SET_APP_FPS = 128;
    public static final int FLAG_FP_SET_FLAGS = 512;
    public static final int FLAG_FP_SET_LIMIT_FPS = 256;
    public static final int FLAG_FRAME_PACING = 896;
    public static final int FLAG_IGNORE_BRIGHTNESS = 8;
    public static final int FLAG_IGNORE_CLIENT_DEATH = 16;
    public static final int FLAG_IGNORE_FOCUS_STATE_IN_MAIN_SCREEN = 1024;
    public static final int FLAG_RELEASE_IN_UNFOREGROUND = 65536;
    public static final int FLAG_RESPECT_APP_REQUEST = 8192;
    public static final int FLAG_SKIP_SET_CONFIG = 64;

    @Deprecated
    public static final int FLAG_USE_APP_DFPS = 32;
    public static final int FLAG_USE_OWN_CONFIG_BITS = 1;
    public static final int FLAG_USE_PRIVATE_FPS = 2;
    public static final int FLAG_USE_VSYNC_DFPS = 4;
    public static final int FLAG_VALID_IN_FREEFORM = 4096;
    public static final String FPS_SET_BY_ADB = "setFpsByAdb";
    public static final int FP_ARG1_APP_FPS_MASK = 255;
    public static final int FP_ARG1_APP_SET_VIVO_VSYNC_RATE = 255;
    public static final int FP_ARG1_LIMIT_FPS_SHIFT = 8;
    public static final int FP_ARG2_FLAGS_MASK = 65535;
    public static final int FP_ARG2_MASK_SHIFT = 16;
    public static final int INTERACTION_PRIORITY = 70000;
    public static final String INTERACTION_SCENE = "Interaction";
    public static final int MAX_ADJUSTER_PRIORITY = 100;
    private static final int MAX_REQUEST_PER_PROCESS = 64;
    public static final int MIN_ADJUSTER_PRIORITY = -100;
    public static final int POWER_PRIORITY = 90000;
    public static final String POWER_SCENE = "Power";
    private static final String TAG = "SceneManager";
    private Looper mLooper;
    private Handler mMainHandler;
    private final ArrayMap<String, BaseScene> mScenes = new ArrayMap<>();
    private HashMap<String, RefreshRateRequest> mRequests = new HashMap<>();
    private ArrayList<String> mTmpRemovedHandles = new ArrayList<>();
    private ArrayList<RefreshRateRequest> mTmpThermalRequests = new ArrayList<>();
    private int mCTSRequestsCount = 0;
    private int mHasAnimation = 0;

    public SceneManager(Looper looper) {
        synchronized (this) {
            this.mLooper = looper;
            this.mMainHandler = new Handler(looper, this);
            this.mScenes.put(POWER_SCENE, new PowerScene(this));
            this.mScenes.put(ANIMATION_SCENE, new AnimationScene(this));
            this.mScenes.put(APP_REQUEST_SCENE, new AppRequestScene(this));
            this.mScenes.put(INTERACTION_SCENE, new InteractionScene(this));
            this.mScenes.put(FIX_RATE_SCENE, new DynamicScene(this, FIX_RATE_SCENE, FIX_RATE_PRIORITY, true));
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:36:0x00cd  */
    /* JADX WARN: Removed duplicated region for block: B:81:0x0179  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean acquireRefreshRate(java.lang.String r21, java.lang.String r22, java.lang.String r23, int r24, int r25, int r26, int r27, int r28, int r29, int r30, int r31, com.vivo.services.rms.ProcessInfo r32, com.vivo.services.rms.ProcessInfo r33, int r34, int r35, int r36) throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 435
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.display.SceneManager.acquireRefreshRate(java.lang.String, java.lang.String, java.lang.String, int, int, int, int, int, int, int, int, com.vivo.services.rms.ProcessInfo, com.vivo.services.rms.ProcessInfo, int, int, int):boolean");
    }

    public boolean releaseRefreshRate(String handle) {
        PhysicalDisplay display;
        if (TextUtils.isEmpty(handle)) {
            return false;
        }
        synchronized (this) {
            RefreshRateRequest request = this.mRequests.get(handle);
            if (request == null) {
                return false;
            }
            this.mRequests.remove(handle);
            request.caller.removeRefreshRateHandle(handle);
            if (request.client != null && request.caller != request.client) {
                request.client.removeRefreshRateHandle(handle);
            }
            if (!request.isTimeout()) {
                this.mMainHandler.removeMessages(handle.hashCode());
            }
            if (request.isCTSRequest()) {
                this.mCTSRequestsCount--;
            }
            if (request.isAnimation()) {
                this.mHasAnimation--;
                if (this.mHasAnimation < 0) {
                    this.mHasAnimation = 0;
                }
                if (this.mHasAnimation == 0 && (display = DISPLAY_MANAGER.getPhysicalDisplayByIdx(request.reqDisplay)) != null) {
                    display.mDataCollector.onAnimationEnd();
                }
            }
            request.owner.releaseRequest(request);
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
            traceAnimationEnd(handle);
            if (GlobalConfigs.isDebug()) {
                VLog.d(TAG, "releaseRefreshRate->" + request);
            }
            return true;
        }
    }

    private void traceAnimationStart(String handleStr, String reason, int reqFps, int duration) {
        int number = getNumber(handleStr);
        if (number > 0) {
            Trace.asyncTraceForTrackBegin(8L, TAG, reason + "_" + handleStr + "_" + reqFps + "_" + duration + "_" + number, number);
        }
    }

    private void traceAnimationEnd(String handleStr) {
        int number = getNumber(handleStr);
        if (number > 0) {
            Trace.asyncTraceForTrackEnd(8L, TAG, number);
        }
    }

    private int getNumber(String str) {
        int index = str.indexOf("_");
        if (index == -1) {
            return -1;
        }
        try {
            int handle = (GlobalConfigs.parseInteger(str.substring(0, index)) * 1000) + GlobalConfigs.parseInteger(str.substring(index + 1));
            return handle;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public boolean isValidAnimation(String reason) {
        if (reason.startsWith(AnimationScene.INSETS_CONTROLLER_ANIMATION_NAME) && !GlobalConfigs.isInsetsControllerAnimationSupported()) {
            return false;
        }
        return true;
    }

    public boolean isEmpty() {
        boolean zIsEmpty;
        synchronized (this) {
            zIsEmpty = this.mRequests.isEmpty();
        }
        return zIsEmpty;
    }

    public boolean hasScene(String name) {
        boolean zContainsKey;
        synchronized (this) {
            zContainsKey = this.mScenes.containsKey(name);
        }
        return zContainsKey;
    }

    public boolean createScene(String name, int priority, boolean powerFirst) {
        synchronized (this) {
            BaseScene baseScene = this.mScenes.get(name);
            if (baseScene != null) {
                if (baseScene.getPriority() == priority) {
                    return true;
                }
                VLog.e(TAG, String.format("createScene %s fail, scene is already exist", name));
                return false;
            }
            for (BaseScene scene : this.mScenes.values()) {
                if (intersect(scene.getPriority() - 100, scene.getPriority() + 100, priority - 100, priority + 100)) {
                    VLog.e(TAG, String.format("createScene %s fail, priority intersect with %s", name, scene.getName()));
                    return false;
                }
            }
            this.mScenes.put(name, new DynamicScene(this, name, priority, powerFirst));
            if (GlobalConfigs.isDebug()) {
                VLog.e(TAG, "createScene " + name);
            }
            return true;
        }
    }

    public boolean hasAnimation() {
        synchronized (this) {
            for (RefreshRateRequest current : this.mRequests.values()) {
                if (current.isAnimation()) {
                    return true;
                }
            }
            return false;
        }
    }

    public boolean hasCTSRequest() {
        return this.mCTSRequestsCount != 0;
    }

    public boolean isRequestRelease(RefreshRateRequest request) {
        boolean z;
        synchronized (this) {
            z = !this.mRequests.containsKey(request.handle);
        }
        return z;
    }

    public RefreshRateRequest chooseHighestPriorityRequest(PhysicalDisplay display, boolean alwaysRespectAppRequest) {
        synchronized (this) {
            int size = this.mRequests.size();
            if (size == 0) {
                return null;
            }
            long now = SystemClock.uptimeMillis();
            RefreshRateRequest highestPriorityRequest = null;
            for (RefreshRateRequest current : this.mRequests.values()) {
                BaseScene owner = current.owner;
                if (owner.needRemove(current)) {
                    this.mTmpRemovedHandles.add(current.handle);
                } else if ((current.flags & 64) == 0 && (current.flags & 2048) == 0 && (current.reqDisplay == -1 || display.getIdx() == current.reqDisplay)) {
                    if (owner.isEnable() && owner.isValid(display, current) && !current.isTimeout(now) && (!alwaysRespectAppRequest || current.isAlwaysRespectAppRequest())) {
                        if (current.update(display)) {
                            if (current.isThermal()) {
                                this.mTmpThermalRequests.add(current);
                            } else if (highestPriorityRequest == null || highestPriorityRequest.priority < current.priority) {
                                highestPriorityRequest = current;
                            } else if (highestPriorityRequest.priority <= current.priority) {
                                if (highestPriorityRequest.priority == current.priority) {
                                    if (!highestPriorityRequest.hasFocus()) {
                                        if (current.hasFocus()) {
                                            highestPriorityRequest = current;
                                        } else if ((current.owner.isPowerFirst() || highestPriorityRequest.owner.isPowerFirst()) && current.getTargetFps() < highestPriorityRequest.getTargetFps()) {
                                            highestPriorityRequest = current;
                                        } else if (current.getTargetFps() > highestPriorityRequest.getTargetFps()) {
                                            highestPriorityRequest = current;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!this.mTmpThermalRequests.isEmpty()) {
                if (highestPriorityRequest == null || highestPriorityRequest.priority < PowerScene.thermalPriority()) {
                    RefreshRateRequest current2 = highestPriorityRequest;
                    Iterator<RefreshRateRequest> it = this.mTmpThermalRequests.iterator();
                    while (it.hasNext()) {
                        RefreshRateRequest thermal = it.next();
                        if (current2 == null || current2.getTargetFps() > thermal.getTargetFps()) {
                            current2 = thermal;
                        }
                    }
                    highestPriorityRequest = current2;
                }
                this.mTmpThermalRequests.clear();
            }
            if (!this.mTmpRemovedHandles.isEmpty()) {
                Iterator<String> it2 = this.mTmpRemovedHandles.iterator();
                while (it2.hasNext()) {
                    String handle = it2.next();
                    releaseRefreshRate(handle);
                }
                this.mTmpRemovedHandles.clear();
            }
            return highestPriorityRequest;
        }
    }

    public void updateFramePacingConfigs(PhysicalDisplay display, SparseArray<FramePacingConfig> configs) {
        synchronized (this) {
            long now = SystemClock.uptimeMillis();
            ArrayList<RefreshRateRequest> requestList = new ArrayList<>(this.mRequests.values());
            Collections.sort(requestList, new Comparator() { // from class: com.vivo.services.rms.display.SceneManager$$ExternalSyntheticLambda0
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return SceneManager.lambda$updateFramePacingConfigs$0((RefreshRateRequest) obj, (RefreshRateRequest) obj2);
                }
            });
            Iterator<RefreshRateRequest> it = requestList.iterator();
            while (it.hasNext()) {
                RefreshRateRequest current = it.next();
                if ((current.flags & FLAG_FRAME_PACING) != 0 && (current.reqDisplay == -1 || display.getIdx() == current.reqDisplay)) {
                    if (current.owner.isEnable() && current.client != null && current.client.isAlive() && !current.isTimeout(now)) {
                        int pid = current.client.mPid;
                        if (pid > 0) {
                            FramePacingConfig config = configs.get(pid);
                            if (config == null) {
                                config = new FramePacingConfig(pid);
                                configs.put(pid, config);
                            }
                            if ((current.flags & 128) != 0) {
                                config.setAppFps(current.arg1 & 255, current.priority);
                            }
                            if ((current.flags & 256) != 0) {
                                config.setLimitFps((current.arg1 >> 8) & 255, current.priority);
                            }
                            if ((current.flags & 512) != 0) {
                                config.setFlags(current.arg2 & 65535, current.arg2 >> 16);
                            }
                        }
                    }
                }
            }
        }
    }

    static /* synthetic */ int lambda$updateFramePacingConfigs$0(RefreshRateRequest o1, RefreshRateRequest o2) {
        return o1.priority - o2.priority;
    }

    public void updateVsyncRateConfigs(PhysicalDisplay display, SparseArray<VivoVsyncRateConfig> configs) {
        synchronized (this) {
            long now = SystemClock.uptimeMillis();
            ArrayList<RefreshRateRequest> requestList = new ArrayList<>(this.mRequests.values());
            Collections.sort(requestList, new Comparator() { // from class: com.vivo.services.rms.display.SceneManager$$ExternalSyntheticLambda1
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return SceneManager.lambda$updateVsyncRateConfigs$1((RefreshRateRequest) obj, (RefreshRateRequest) obj2);
                }
            });
            Iterator<RefreshRateRequest> it = requestList.iterator();
            while (it.hasNext()) {
                RefreshRateRequest current = it.next();
                if ((current.flags & 131072) != 0 && (current.reqDisplay == -1 || display.getIdx() == current.reqDisplay)) {
                    if (current.owner.isEnable() && current.client != null && current.client.isAlive() && !current.isTimeout(now)) {
                        int pid = current.client.mPid;
                        if (pid > 0) {
                            VivoVsyncRateConfig config = configs.get(pid);
                            if (config == null) {
                                config = new VivoVsyncRateConfig(pid);
                                configs.put(pid, config);
                            }
                            if ((131072 & current.flags) != 0) {
                                VLog.d(TAG, "acquire currentRequest[" + current + "]");
                                config.setVivoVsyncRate(current.arg1);
                            }
                        }
                    }
                }
            }
        }
    }

    static /* synthetic */ int lambda$updateVsyncRateConfigs$1(RefreshRateRequest o1, RefreshRateRequest o2) {
        return o1.priority - o2.priority;
    }

    public void updateCompositeConfigs(PhysicalDisplay display, SparseArray<CompositeConfig> configs) {
        synchronized (this) {
            long now = SystemClock.uptimeMillis();
            for (RefreshRateRequest current : this.mRequests.values()) {
                if ((current.flags & 2048) != 0 && (current.reqDisplay == -1 || display.getIdx() == current.reqDisplay)) {
                    if (current.owner.isEnable() && !current.isTimeout(now)) {
                        int id = current.arg1;
                        int supportPhysicalDisplay = current.arg2;
                        CompositeConfig config = configs.get(id);
                        if (config == null) {
                            config = new CompositeConfig(id);
                            configs.put(id, config);
                        }
                        config.setDisplaytoken(current.displayToken);
                        config.setFps(current.reqFps);
                        config.setSupportPhysicalDisplay(supportPhysicalDisplay);
                    }
                }
            }
        }
    }

    public void setConfigs(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        synchronized (this) {
            boolean changed = false;
            for (String sceneName : bundle.keySet()) {
                BaseScene scene = this.mScenes.get(sceneName);
                Bundle sceneConfig = bundle.getBundle(sceneName);
                if (scene != null && sceneConfig != null) {
                    boolean enable = sceneConfig.getBoolean(GlobalConfigs.KEY_SCENE_ENABLE, true);
                    if (enable != scene.isEnable()) {
                        scene.setEnable(enable);
                        changed = true;
                    }
                    scene.setDisabledReasons(sceneConfig.getStringArrayList(GlobalConfigs.KEY_SCENE_DISABLE_REASONS));
                }
            }
            if (changed) {
                RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
            }
        }
    }

    public void onForegroundActivitiesChanged(int pid, boolean foregroundActivities) {
        if (foregroundActivities) {
            return;
        }
        synchronized (this) {
            ArrayList<String> releaseHandles = new ArrayList<>();
            for (RefreshRateRequest current : this.mRequests.values()) {
                if (current.client != null && pid == current.client.mPid && (current.flags & 65536) != 0) {
                    VLog.d(TAG, "process[" + current.client.mPid + "] is unForeground, release request:[" + current + "]");
                    releaseHandles.add(current.handle);
                }
            }
            Iterator<String> it = releaseHandles.iterator();
            while (it.hasNext()) {
                String handle = it.next();
                releaseRefreshRate(handle);
            }
        }
    }

    public void dumpScenes(PrintWriter pw) {
        synchronized (this) {
            pw.println("Scenes:");
            for (BaseScene scene : this.mScenes.values()) {
                pw.print("  ");
                pw.println(scene.toString());
            }
            pw.println();
        }
        pw.println("Flags:");
        pw.println(String.format("  FLAG_USE_OWN_CONFIG_BITS=0X%x", 1));
        pw.println(String.format("  FLAG_USE_PRIVATE_FPS=0X%x", 2));
        pw.println(String.format("  FLAG_USE_VSYNC_DFPS=0X%x", 4));
        pw.println(String.format("  FLAG_IGNORE_BRIGHTNESS=0X%x", 8));
        pw.println(String.format("  FLAG_IGNORE_CLIENT_DEATH=0X%x", 16));
        pw.println(String.format("  FLAG_USE_APP_DFPS=0X%x", 32));
        pw.println(String.format("  FLAG_SKIP_SET_CONFIG=0X%x", 64));
        pw.println(String.format("  FLAG_FP_SET_APP_FPS=0X%x", 128));
        pw.println(String.format("  FLAG_FP_SET_LIMIT_FPS=0X%x", 256));
        pw.println(String.format("  FLAG_FP_SET_FLAGS=0X%x", 512));
        pw.println(String.format("  FLAG_CP_SET_FLAGS=0X%x", 2048));
        pw.println();
    }

    public void dumpRequests(PrintWriter pw, PhysicalDisplay display, String prefix) {
        synchronized (this) {
            ArrayList<RefreshRateRequest> validRequests = new ArrayList<>();
            ArrayList<RefreshRateRequest> invalidRequests = new ArrayList<>();
            for (RefreshRateRequest request : this.mRequests.values()) {
                if (request.reqDisplay == -1 || display.getIdx() == request.reqDisplay) {
                    request.update(display);
                    if (request.isValid(display) && (request.flags & 64) == 0) {
                        validRequests.add(request);
                    } else {
                        invalidRequests.add(request);
                    }
                }
            }
            Collections.sort(validRequests);
            Collections.sort(invalidRequests);
            pw.print(prefix);
            pw.println("ValidRequests:");
            Iterator<RefreshRateRequest> it = validRequests.iterator();
            while (it.hasNext()) {
                RefreshRateRequest request2 = it.next();
                pw.print(prefix);
                pw.print("  ");
                pw.println(request2.toString(display));
            }
            if (!invalidRequests.isEmpty()) {
                pw.print(prefix);
                pw.println("InvalidRequests:");
                Iterator<RefreshRateRequest> it2 = invalidRequests.iterator();
                while (it2.hasNext()) {
                    RefreshRateRequest request3 = it2.next();
                    pw.print(prefix);
                    pw.print("  ");
                    pw.println(request3.toString(display));
                }
            }
        }
    }

    public Looper getLooper() {
        return this.mLooper;
    }

    public Handler getMainHandler() {
        return this.mMainHandler;
    }

    private boolean intersect(int min1, int max1, int min2, int max2) {
        if (max1 < min2 || min1 > max2) {
            return false;
        }
        return true;
    }

    @Override // android.os.Handler.Callback
    public boolean handleMessage(Message msg) {
        RefreshRateRequest request = (RefreshRateRequest) msg.obj;
        releaseRefreshRate(request.handle);
        return true;
    }
}
