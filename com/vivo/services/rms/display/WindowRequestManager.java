package com.vivo.services.rms.display;

import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.os.Trace;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.Pair;
import android.util.SparseArray;
import android.view.Display;
import android.view.DisplayEventReceiver;
import android.view.WindowManager;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import com.vivo.services.aod.Constants;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.rms.Platform;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.RMWms;
import com.vivo.services.rms.RmsInjectorImpl;
import com.vivo.services.rms.display.color.GrayTrackerManager;
import com.vivo.services.rms.display.scene.AnimationScene;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;

/* loaded from: classes.dex */
public class WindowRequestManager implements Handler.Callback {
    private static final String ANIMATION_TITLE = "_animation_";
    private static final String CONFIG_BITS_TITLE = "_configBits_";
    public static final int FLAG_ACTIVITY_SWITCH_HIGH_RATE = 4;
    public static final int FLAG_ANIMATION_HIGH_RATE = 2;
    public static final int FLAG_FOCUS_FIRST = 1;
    public static final int FLAG_LAYOUT_PARAM_ALWAYS = 8;
    public static final int FLAG_XML_SETTING_ALWAYS = 16;
    private static final int FRAME_RATE_TYPE_FRAME_OVERRIDE = 1;
    private static final int FRAME_RATE_TYPE_LAYOUT_PARAM = 0;
    private static final int FRAME_RATE_TYPE_NON_HIGH_REFRESHRATE = 2;
    private static final String INPUT_METHOD = "InputMethod";
    private static final String KEY_BRIGHTNESS = "key_bringhtness";
    private static final String KEY_DFPS = "key_dfps";
    public static final int KEY_DISABLE_PROMOTION_SETTINGS = 1;
    private static final String KEY_FLAGS = "key_extra_flags";
    public static final int KEY_FPS_XML_SETTINGS = 0;
    private static final String KEY_PENDING = "key_pending";
    private static final String KEY_REQ_CONFIG_BITS = "key_req_config_bits";
    private static final String KEY_REQ_FPS = "key_req_fps";
    private static final String KEY_REQ_GRAY = "key_req_gray";
    private static final String KEY_REQ_PRIORITY = "key_req_priority";
    private static final String KEY_TOUCH_MAX = "key_touch_max";
    private static final String KEY_TOUCH_MIN = "key_touch_min";
    private static final String KEY_VERSION = "key_version";
    private static final String KEY_XML_SETTINGS = "key_xml_settings";
    private static final int MIN_WINDOW_SIZE = 200;
    private static final int MSG_NOTIFY_SURFACE_VIEW_CHANGE = 1;
    private static final int NOTIFY_SURFACE_VIEW_CHANGE_DELAY_TIME = 100;
    private static final String REMOTE_ANIMATION_NAME = "RemoteAnimation";
    private static final String SNAPSHOT = "SnapshotStartingWindow";
    private static final String SPLASH_SCREEN = "Splash Screen";
    private static final String TAG = "WindowRequestManager";
    private static final String TOAST_NAME = "Toast";
    private static final int UPDATE_REQUEST_DELAYED_MILLIS = 8;
    private int mFlags;
    private final SparseArray<Integer> mFrameRateOverrides;
    private Handler mHander;
    private final ArraySet<String> mNonHighRefreshRatePackages;
    private final ArrayList<WindowRecord> mWindows;
    private static final PhysicalDisplayManager DISPLAY_MANAGER = PhysicalDisplayManager.getInstance();
    private static final GrayTrackerManager GRAY_MANAGER = GrayTrackerManager.getInstance();
    private static final Object SETTINGS_LOCK = new Object();
    private static final String FPS_XML_SETTINGS = "fps_xml_settings";
    private static final FpsXmlSettings mFpsXmlSettings = new FpsXmlSettings(FPS_XML_SETTINGS);
    private static final String DISABLE_PROMOTION_SETTINGS = "disable_promotion_settings";
    private static final FpsXmlSettings mDisablePromotionXmlSettings = new FpsXmlSettings(DISABLE_PROMOTION_SETTINGS);
    private static String sEffectedSetting = FPS_XML_SETTINGS;
    private static HashMap<Long, Long> sAnimationEndTime = new HashMap<>();

    private static class Instance {
        private static final WindowRequestManager INSTANCE = new WindowRequestManager();

        private Instance() {
        }
    }

    private WindowRequestManager() {
        this.mWindows = new ArrayList<>();
        this.mNonHighRefreshRatePackages = new ArraySet<>();
        this.mFrameRateOverrides = new SparseArray<>();
        this.mFlags = 0;
        this.mHander = new Handler(RmsInjectorImpl.getInstance().getLooper(), this);
        if (Platform.isMiddlePerfDevice()) {
            this.mFlags = 7;
        } else {
            this.mFlags = 9;
        }
    }

    public static WindowRequestManager getInstance() {
        return Instance.INSTANCE;
    }

    public void applyWindowRefreshRate(int displayId) {
        applyWindowRefreshRate(displayId, DISPLAY_MANAGER.isRespectAppRequestedMode());
    }

    public void applyWindowRefreshRate(int displayId, boolean immediately) {
        PhysicalDisplay display;
        if (!GlobalConfigs.isFeatureSupported() || (display = DISPLAY_MANAGER.getPhysicalDisplay(displayId)) == null || !display.isMultiConfig()) {
            return;
        }
        if (immediately) {
            this.mHander.removeMessages(displayId);
            this.mHander.sendEmptyMessage(displayId);
        } else if (!this.mHander.hasMessages(displayId)) {
            this.mHander.sendEmptyMessageDelayed(displayId, 8L);
        }
    }

    public void updateUserSetting() {
        applyWindowRefreshRate(0);
    }

    public void updateFocus(int displayId, WindowState newFocus, WindowState oldFocus) {
        if (!GlobalConfigs.isFeatureSupported()) {
            return;
        }
        DISPLAY_MANAGER.setFocusWindow(newFocus);
    }

    private ProcessInfo getProcessInfo(WindowState win) {
        if (win == null) {
            return null;
        }
        synchronized (this) {
            Iterator<WindowRecord> it = this.mWindows.iterator();
            while (it.hasNext()) {
                WindowRecord wr = it.next();
                if (wr.win == win) {
                    return wr.client;
                }
            }
            return null;
        }
    }

    private void resetWindowSettings() {
        synchronized (this) {
            Iterator<WindowRecord> it = this.mWindows.iterator();
            while (it.hasNext()) {
                WindowRecord wr = it.next();
                wr.reset();
            }
        }
    }

    public void addWindow(ProcessInfo pi, WindowState win) {
        if (!GlobalConfigs.IS_SUPPORTED) {
            return;
        }
        synchronized (this) {
            Iterator<WindowRecord> it = this.mWindows.iterator();
            while (it.hasNext()) {
                if (it.next().win == win) {
                    return;
                }
            }
            this.mWindows.add(new WindowRecord(win, pi));
        }
    }

    public void removeWindow(ProcessInfo pi, WindowState win) {
        if (!GlobalConfigs.IS_SUPPORTED) {
            return;
        }
        synchronized (this) {
            Iterator<WindowRecord> it = this.mWindows.iterator();
            while (it.hasNext()) {
                if (it.next().win == win) {
                    it.remove();
                    return;
                }
            }
        }
    }

    public boolean isInPhysicalDisplay(ProcessInfo pi) {
        synchronized (this) {
            Iterator<WindowRecord> it = this.mWindows.iterator();
            while (it.hasNext()) {
                WindowRecord wr = it.next();
                if (wr.client == pi && DISPLAY_MANAGER.isPhysicalDisplay(wr.win.getDisplayId())) {
                    return true;
                }
            }
            return false;
        }
    }

    private ArrayList<WindowRecord> getWindowsByDisplay(int displayId) {
        ArrayList<WindowRecord> windows;
        synchronized (this) {
            windows = new ArrayList<>(this.mWindows);
        }
        Iterator<WindowRecord> it = windows.iterator();
        while (it.hasNext()) {
            WindowRecord wr = it.next();
            if (wr.client == null || !wr.client.isAlive() || wr.win.getDisplayId() != displayId) {
                it.remove();
            } else if (!wr.startingWindow) {
                if (RMWms.getInstance().getWidth(wr.win) < 200 || RMWms.getInstance().getHeight(wr.win) < 200) {
                    it.remove();
                } else if (TOAST_NAME.equals(wr.winTitle) || INPUT_METHOD.equals(wr.winTitle)) {
                    it.remove();
                }
            }
        }
        return windows;
    }

    private WindowRequest selectWindowRequest(PhysicalDisplay display, ArrayList<WindowRecord> windows, int mode, WindowState focusWindow) {
        int flags = this.mFlags;
        Iterator<WindowRecord> it = windows.iterator();
        WindowRequest bestRequest = null;
        WindowState selected = null;
        while (it.hasNext()) {
            WindowRecord wr = it.next();
            WindowRequest request = getWindowRequest(display, wr, mode, focusWindow, flags);
            if (request != null) {
                if (bestRequest == null) {
                    bestRequest = request;
                    selected = wr.win;
                } else {
                    int bestRequestPriority = bestRequest.getPriority();
                    int requestPriority = request.getPriority();
                    if (bestRequestPriority <= requestPriority) {
                        if (bestRequestPriority < requestPriority) {
                            bestRequest = request;
                            selected = wr.win;
                        } else {
                            if (focusWindow != null && (flags & 1) != 0) {
                                if (focusWindow != selected) {
                                    if (focusWindow == wr.win) {
                                        bestRequest = request;
                                        selected = wr.win;
                                    }
                                }
                            }
                            if (bestRequest.getFps() < request.getFps()) {
                                bestRequest = request;
                                selected = wr.win;
                            } else if (bestRequest.area < request.area) {
                                bestRequest = request;
                                selected = wr.win;
                            }
                        }
                    }
                }
            }
        }
        return bestRequest;
    }

    private Pair<Integer, Integer> selectWindowsBrightness(PhysicalDisplay display, ArrayList<WindowRecord> windows, int mode) {
        Pair<Integer, Integer> bestRequest = null;
        Iterator<WindowRecord> it = windows.iterator();
        while (it.hasNext()) {
            WindowRecord wr = it.next();
            Pair<Integer, Integer> request = getWindowBrightness(display, wr, mode);
            if (bestRequest == null) {
                bestRequest = request;
            } else if (((Integer) bestRequest.first).intValue() <= ((Integer) request.first).intValue()) {
                if (((Integer) bestRequest.first).intValue() < ((Integer) request.first).intValue()) {
                    bestRequest = request;
                } else if (GRAY_MANAGER.isGrayEnable() && ((Integer) bestRequest.second).intValue() <= ((Integer) request.second).intValue()) {
                    bestRequest = request;
                }
            }
        }
        return bestRequest;
    }

    private WindowRequest getWindowRequest(PhysicalDisplay display, WindowRecord wr, int mode, WindowState focusWindow, int flags) {
        Pair<SettingItem, String> xmlSettings;
        WindowFpsParam windowFpsParam;
        boolean fgActivity = wr.client.isFgActivity();
        boolean focusFirst = (flags & 1) != 0 && wr.win == focusWindow;
        boolean isRespectAppRequest = DISPLAY_MANAGER.isRespectAppRequestedMode();
        if (!isRespectAppRequest && (fgActivity || focusFirst || wr.startingWindow || (flags & 16) != 0)) {
            Pair<SettingItem, String> xmlSettings2 = wr.getItem(String.valueOf(mode), display.getIdx(), false);
            xmlSettings = xmlSettings2;
        } else {
            xmlSettings = null;
        }
        if (isRespectAppRequest || fgActivity || focusFirst || (flags & 8) != 0) {
            WindowFpsParam windowFpsParam2 = getWindowFpsParam(display, wr.win, wr.client);
            windowFpsParam = windowFpsParam2;
        } else {
            windowFpsParam = null;
        }
        if (xmlSettings == null && windowFpsParam == null) {
            return null;
        }
        WindowRequest result = new WindowRequest(display, wr, xmlSettings, mode, windowFpsParam);
        return result;
    }

    private Pair<Integer, Integer> getWindowBrightness(PhysicalDisplay display, WindowRecord wr, int mode) {
        Pair<SettingItem, String> item = wr.getItem(String.valueOf(mode), display.getIdx(), true);
        int brightness = -1;
        int gray = 0;
        if (item != null) {
            brightness = ((SettingItem) item.first).brightness;
            gray = ((SettingItem) item.first).gray;
        }
        if (brightness < 0) {
            brightness = GlobalConfigs.getLowBrightnessValue();
        }
        if (gray == 0) {
            gray = GRAY_MANAGER.getDefaultGrayThreshold();
        }
        return Pair.create(Integer.valueOf(brightness), Integer.valueOf(gray));
    }

    public boolean isNonHighRefreshRatePackage(String packageName) {
        boolean zContains;
        synchronized (SETTINGS_LOCK) {
            zContains = this.mNonHighRefreshRatePackages.contains(packageName);
        }
        return zContains;
    }

    public void updateNonHighRefreshRatePackage(String packageName, boolean added) {
        synchronized (SETTINGS_LOCK) {
            if (added) {
                this.mNonHighRefreshRatePackages.add(packageName);
                VLog.d(TAG, "addNonHighRefreshRatePackage:" + packageName);
            } else {
                VLog.d(TAG, "removeNonHighRefreshRatePackage:" + packageName);
                this.mNonHighRefreshRatePackages.remove(packageName);
            }
        }
    }

    public void updateFrameRateOverrides(DisplayEventReceiver.FrameRateOverride[] overrides) {
        synchronized (SETTINGS_LOCK) {
            this.mFrameRateOverrides.clear();
            for (DisplayEventReceiver.FrameRateOverride frameRate : overrides) {
                this.mFrameRateOverrides.put(frameRate.uid, Integer.valueOf((int) frameRate.frameRateHz));
            }
        }
        VLog.d(TAG, String.format("updateFrameRateOverrides %s", Arrays.toString(overrides)));
        applyWindowRefreshRate(0);
    }

    public int getFrameRateOverrideRefreshRate(int uid) {
        int iIntValue;
        synchronized (SETTINGS_LOCK) {
            Integer fps = this.mFrameRateOverrides.get(uid);
            iIntValue = fps != null ? fps.intValue() : 0;
        }
        return iIntValue;
    }

    public SparseArray<Integer> getFrameRateOverrides() {
        SparseArray<Integer> sparseArrayClone;
        synchronized (SETTINGS_LOCK) {
            sparseArrayClone = this.mFrameRateOverrides.clone();
        }
        return sparseArrayClone;
    }

    public static String frameRateType2String(int frameRateType) {
        switch (frameRateType) {
            case 1:
                return "FrameOverride";
            case 2:
                return "NonHighRefreshRate";
            default:
                return "LayoutParams";
        }
    }

    public WindowFpsParam getWindowFpsParam(PhysicalDisplay display, WindowState win, ProcessInfo pi) {
        Display.Mode mode;
        int fps = 0;
        int resolution = 0;
        int frameRateType = 0;
        WindowManager.LayoutParams lp = RMWms.getInstance().getAttrs(win);
        boolean isRespectAppRequest = DISPLAY_MANAGER.isRespectAppRequestedMode();
        boolean setByAndroid = lp.packageName.startsWith("android.") || isRespectAppRequest;
        if (isRespectAppRequest || pi.hasFocus()) {
            if (lp.preferredDisplayModeId != 0 && (mode = display.getAndroidDisplayMode(lp.preferredDisplayModeId)) != null) {
                resolution = DisplayConfig.toResolution(mode.getPhysicalWidth(), mode.getPhysicalHeight());
                fps = GlobalConfigs.convertFps(mode.getRefreshRate());
            }
            int refreshRate = (int) lp.preferredRefreshRate;
            if (fps == 0 && refreshRate != 0 && display.isFpsSupported(refreshRate)) {
                fps = refreshRate;
            }
            int frameRateOverride = getFrameRateOverrideRefreshRate(pi.mUid);
            if (frameRateOverride != 0 && display.isFpsSupported(frameRateOverride) && frameRateOverride != fps) {
                fps = frameRateOverride;
                frameRateType = 1;
            }
            if (!display.isPromotionSupported() && !setByAndroid && fps == 0 && isNonHighRefreshRatePackage(lp.packageName)) {
                frameRateType = 2;
                fps = 60;
            }
        }
        if (fps > 0 && !setByAndroid) {
            if (fps < 60) {
                fps = 60;
            } else if (fps > GlobalConfigs.getUserSettingMaxRefreshRate()) {
                fps = GlobalConfigs.getUserSettingMaxRefreshRate();
            } else if (GlobalConfigs.isPrivateFps(fps)) {
                fps = display.adjustPrivateFps(fps);
            }
            resolution = 0;
        }
        if (fps > 0) {
            return new WindowFpsParam(fps, resolution, frameRateType);
        }
        return null;
    }

    public long onTransitionStart(int displayId, String reason, int duration) {
        PhysicalDisplay display;
        if (DISPLAY_MANAGER.isRespectAppRequestedMode()) {
            return -1L;
        }
        int physicalDisplayIdx = -1;
        int priority = 0;
        int animationEndTime = GlobalConfigs.animationMinDurationTime();
        if (displayId != -1 && (display = DISPLAY_MANAGER.getPhysicalDisplay(displayId)) != null) {
            physicalDisplayIdx = display.getIdx();
            WindowState window = display.getFocusWindow();
            if (window != null && reason.contains(AnimationScene.ACTIVITY_IN_TASK_ANIMATION_NAME)) {
                String winTitle = getTitle(window);
                int index = reason.indexOf("_");
                String type = SystemAutoRecoverService.WindowItem.ALL_WINDOW_TAG;
                if (index != -1) {
                    type = reason.substring(index + 1);
                }
                if (!GlobalConfigs.isActivityInTaskNoAnimation(winTitle, type)) {
                    String winTitle2 = winTitle + "_" + type;
                    int activityCustomAnimationEndTime = GlobalConfigs.getActivityCustomAnimationEndTime(winTitle2);
                    if (activityCustomAnimationEndTime != 0) {
                        VLog.d(TAG, "isActivityCustomAnimation, winTitle[" + winTitle2 + "], animationDuration[" + activityCustomAnimationEndTime + "]");
                        animationEndTime = activityCustomAnimationEndTime;
                    }
                } else {
                    VLog.d(TAG, "isActivityInTaskNoAnimation, winTitle[" + winTitle + "], type[" + type + "]");
                    return -1L;
                }
            }
        }
        if (reason.contains(AnimationScene.ACTIVITY_IN_TASK_ANIMATION_NAME)) {
            priority = -1;
        }
        long handle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.ANIMATION_SCENE, String.format("Transition for %s", reason), physicalDisplayIdx, 0, 0, 0, 0, 0, priority, duration, 0, 0, 0);
        sAnimationEndTime.put(Long.valueOf(handle), Long.valueOf(SystemClock.uptimeMillis() + animationEndTime));
        Trace.asyncTraceBegin(8L, "Transition_" + handle, (int) handle);
        return handle;
    }

    public long acquireRefreshRate(String sceneName, String reason, int fps, int priority, int duration, int forWho, String pkgName) {
        PhysicalDisplay display;
        WindowState focusWindow;
        int rotation;
        if (GlobalConfigs.isUserSettings60() || DISPLAY_MANAGER.isRespectAppRequestedMode()) {
            return -1L;
        }
        if (!REMOTE_ANIMATION_NAME.equals(reason) || (display = DISPLAY_MANAGER.getDefaultDisplay()) == null || (focusWindow = display.getFocusWindow()) == null || !((rotation = RMWms.getInstance().getRotation(focusWindow)) == 3 || rotation == 1)) {
            return RefreshRateAdjuster.getInstance().acquireRefreshRate(sceneName, reason, DISPLAY_MANAGER.getDefaultDisplay().getIdx(), 0, fps, 0, 0, 0, 0, duration, 0, forWho, 0);
        }
        return -1L;
    }

    public void releaseRefreshRate(long handle) {
        if (handle <= 0) {
            return;
        }
        int delayed = GlobalConfigs.animationReleaseDelayedTime();
        long animationEndTime = sAnimationEndTime.get(Long.valueOf(handle)) != null ? sAnimationEndTime.get(Long.valueOf(handle)).longValue() : 0L;
        if (animationEndTime > 0 && SystemClock.uptimeMillis() + delayed < animationEndTime) {
            delayed = (int) (animationEndTime - SystemClock.uptimeMillis());
            VLog.d(TAG, "Transition_" + ((int) handle) + " extended duration, delayed " + delayed + "ms");
        }
        if (delayed <= 0) {
            RefreshRateAdjuster.getInstance().releaseRefreshRate(handle);
            Trace.asyncTraceEnd(8L, "Transition_" + handle, (int) handle);
        } else {
            Iterator<PhysicalDisplay> it = DISPLAY_MANAGER.getPhysicalDisplays().iterator();
            while (it.hasNext()) {
                PhysicalDisplay display = it.next();
                display.mDataCollector.onAnimationDelay();
            }
            this.mHander.sendMessageDelayed(this.mHander.obtainMessage(-1, 0, 0, Long.valueOf(handle)), delayed);
        }
        sAnimationEndTime.remove(Long.valueOf(handle));
    }

    public void applyRequest(int displayId) {
        WindowRequest request;
        ProcessInfo pi;
        PhysicalDisplay display = DISPLAY_MANAGER.getPhysicalDisplay(displayId);
        if (display != null) {
            int mode = GlobalConfigs.getUserSettingRefreshRateMode();
            int displayId2 = display.getDisplayId();
            if (displayId2 == -1 || !display.isMultiConfig()) {
                display.setWindowRequest(null);
                display.setWindowLowBrightness(-1, -1);
                return;
            }
            WindowState focusWindow = display.getFocusWindow();
            if (!DISPLAY_MANAGER.isRespectAppRequestedMode() && (request = display.getWindowRequest()) != null && focusWindow == request.owner.win && request.mode == mode && (pi = getProcessInfo(focusWindow)) != null && Objects.equals(request.windowFpsParam, getWindowFpsParam(display, focusWindow, pi)) && !display.needAdjusterFpsByWindowOrientation(request, true)) {
                return;
            }
            ArrayList<WindowRecord> windows = getWindowsByDisplay(displayId2);
            if (windows.isEmpty()) {
                return;
            }
            display.setWindowRequest(selectWindowRequest(display, windows, mode, focusWindow));
            if (GlobalConfigs.isUseBrightness()) {
                Pair<Integer, Integer> brightnessGray = selectWindowsBrightness(display, windows, mode);
                int brightness = brightnessGray != null ? ((Integer) brightnessGray.first).intValue() : -1;
                int gray = brightnessGray != null ? ((Integer) brightnessGray.second).intValue() : -1;
                display.setWindowLowBrightness(brightness, gray);
            }
        }
    }

    public void notifySurfaceViewChange(String activityName, int width, int height) {
        Message message = this.mHander.obtainMessage(1);
        Bundle bundle = new Bundle();
        bundle.putString("activityName", activityName);
        bundle.putInt(Constants.BitmapInfo.WIDTH, width);
        bundle.putInt(Constants.BitmapInfo.HEIGHT, height);
        message.obj = bundle;
        this.mHander.sendMessageDelayed(message, 100L);
    }

    public void surfaceViewChange(String activityName, int width, int height) {
        applyWindowRefreshRate(0);
        synchronized (this) {
            Iterator<WindowRecord> it = this.mWindows.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                WindowRecord wr = it.next();
                if (activityName.equals(wr.winTitle)) {
                    VLog.d(TAG, "surfaceViewChange, wr[" + wr.winTitle + "], width[" + width + "], height[" + height + "]");
                    wr.setSurfaceViewFrameSize(width, height);
                    break;
                }
            }
        }
    }

    @Override // android.os.Handler.Callback
    public boolean handleMessage(Message msg) {
        if (msg.what == 1) {
            Bundle bundle = (Bundle) msg.obj;
            if (bundle != null) {
                surfaceViewChange(bundle.getString("activityName"), bundle.getInt(Constants.BitmapInfo.WIDTH), bundle.getInt(Constants.BitmapInfo.HEIGHT));
            }
        } else if (msg.obj != null) {
            long handle = ((Long) msg.obj).longValue();
            RefreshRateAdjuster.getInstance().releaseRefreshRate(handle);
            Trace.asyncTraceEnd(8L, "Transition_" + handle, (int) handle);
        } else {
            applyRequest(msg.what);
        }
        return true;
    }

    public void setFlags(int flags) {
        this.mFlags = flags;
    }

    public void setDisablePromotionSettings(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        Bundle disablePromotionXmlSettings = bundle.getBundle(KEY_XML_SETTINGS);
        updateXmlSettings(disablePromotionXmlSettings, DISABLE_PROMOTION_SETTINGS, bundle.getBoolean(KEY_PENDING, false), bundle.getInt("key_version", 0));
    }

    public void setFpsSettings(Bundle bundle) {
        if (bundle == null) {
            return;
        }
        Bundle fpsXmlSettings = bundle.getBundle(KEY_XML_SETTINGS);
        updateXmlSettings(fpsXmlSettings, FPS_XML_SETTINGS, bundle.getBoolean(KEY_PENDING, false), bundle.getInt("key_version", 0));
    }

    private void updateXmlSettings(Bundle settings, String xmlSettingsName, boolean isPending, int version) {
        Bundle bundle = settings;
        if (bundle == null) {
            return;
        }
        FpsXmlSettings xmlSettings = getXmlSettings(xmlSettingsName);
        TextUtils.SimpleStringSplitter titleSplitter = new TextUtils.SimpleStringSplitter('|');
        TextUtils.SimpleStringSplitter keySplitter = new TextUtils.SimpleStringSplitter('_');
        synchronized (SETTINGS_LOCK) {
            if (xmlSettings.version <= version && (isPending || xmlSettings.version != version)) {
                if (!isPending) {
                    xmlSettings.packageFpsXmlSettings.clear();
                    xmlSettings.brightnessXmlSettings.clear();
                    xmlSettings.commonSettings.clear();
                    xmlSettings.animationSettings.clear();
                }
                xmlSettings.version = version;
                try {
                    Iterator<String> it = settings.keySet().iterator();
                    while (it.hasNext()) {
                        String titles = it.next();
                        Bundle modes = bundle.getBundle(titles);
                        if (modes != null) {
                            for (String key : modes.keySet()) {
                                Iterator<String> it2 = it;
                                Bundle item = modes.getBundle(key);
                                if (item == null) {
                                    it = it2;
                                } else {
                                    int index = 0;
                                    String mode = null;
                                    int display = -1;
                                    String resolution = "0x0";
                                    keySplitter.setString(key);
                                    Iterator<String> it3 = keySplitter.iterator();
                                    while (it3.hasNext()) {
                                        String str = it3.next();
                                        switch (index) {
                                            case 0:
                                                mode = str;
                                                break;
                                            case 1:
                                                display = Integer.parseInt(str);
                                                break;
                                            case 2:
                                                resolution = str;
                                                break;
                                        }
                                        index++;
                                    }
                                    if (mode != null && GlobalConfigs.isModeSupported(mode)) {
                                        SettingItem si = new SettingItem(mode, display, resolution, item.getInt(KEY_REQ_FPS, -1), item.getInt(KEY_REQ_PRIORITY, 0), item.getInt(KEY_TOUCH_MIN, -1), item.getInt(KEY_TOUCH_MAX, -1), item.getBoolean(KEY_DFPS, false), item.getInt(KEY_BRIGHTNESS, -1), item.getInt(KEY_REQ_CONFIG_BITS, 0), item.getInt(KEY_FLAGS, 0), item.getInt(KEY_REQ_GRAY, 0));
                                        titleSplitter.setString(titles);
                                        Iterator<String> it4 = titleSplitter.iterator();
                                        while (it4.hasNext()) {
                                            String title = it4.next();
                                            String title2 = title.trim();
                                            Iterator<String> it5 = it4;
                                            addSettingItemLocked(title2, si, xmlSettingsName);
                                            it4 = it5;
                                        }
                                    }
                                    it = it2;
                                }
                            }
                            bundle = settings;
                        }
                    }
                } catch (NumberFormatException e) {
                    VLog.e(TAG, "Parse fail" + e.toString());
                }
                resetWindowSettings();
            }
        }
    }

    public void updatePromotionDisableState(int promotionDisableState) {
        updateEffectedXmlSettings(promotionDisableState);
    }

    public void updateDC1PMode(int DC1PMode) {
        updateEffectedXmlSettings(DC1PMode);
    }

    private void updateEffectedXmlSettings(int effectedXmlSettings) {
        switch (effectedXmlSettings) {
            case 1:
                sEffectedSetting = DISABLE_PROMOTION_SETTINGS;
                break;
            default:
                sEffectedSetting = FPS_XML_SETTINGS;
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public FpsXmlSettings getXmlSettings(String xmlSettingsName) {
        char c;
        switch (xmlSettingsName.hashCode()) {
            case -819420426:
                if (xmlSettingsName.equals(DISABLE_PROMOTION_SETTINGS)) {
                    c = 0;
                    break;
                }
            default:
                c = 65535;
                break;
        }
        switch (c) {
            case 0:
                return mDisablePromotionXmlSettings;
            default:
                return mFpsXmlSettings;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public SettingItem getItemLocked(ArrayList<SettingItem> settings, String mode, int display) {
        int score;
        int score2;
        int score3;
        SettingItem bestItem = null;
        int bestScore = -1;
        int resolution = DISPLAY_MANAGER.getPhysicalDisplayByIdx(display).getDresolution();
        String resolutionstr = String.valueOf(DisplayConfig.toWidth(resolution)) + "x" + String.valueOf(DisplayConfig.toHeight(resolution));
        Iterator<SettingItem> it = settings.iterator();
        while (it.hasNext()) {
            SettingItem item = it.next();
            if (item.mode.equals(mode) && item.display == display && item.resolution.equals(resolutionstr)) {
                return item;
            }
            if (item.mode.equals(mode)) {
                score = 0 + 7;
            } else if (item.mode.equals("*")) {
                score = 0 + 1;
            }
            if (item.display == display) {
                score2 = score + 3;
            } else if (item.display == -1 || display == -1) {
                score2 = score + 1;
            }
            if (item.resolution.equals(resolutionstr)) {
                score3 = score2 + 2;
            } else if (item.resolution.equals("0x0")) {
                score3 = score2 + 1;
            }
            if (score3 > bestScore) {
                bestScore = score3;
                bestItem = item;
            }
        }
        return bestItem;
    }

    private void addItemLocked(ArrayList<SettingItem> container, SettingItem item) {
        Iterator<SettingItem> it = container.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            SettingItem cur = it.next();
            if (cur.mode.equals(item.mode) && cur.display == item.display && cur.resolution.equals(item.resolution)) {
                it.remove();
                break;
            }
        }
        container.add(item);
    }

    private void addSettingItemLocked(String title, SettingItem item, String xmlSettingsName) {
        ArrayList<SettingItem> container;
        if (title.isEmpty()) {
            return;
        }
        FpsXmlSettings fpsxmlsettings = getXmlSettings(xmlSettingsName);
        boolean useBrightness = false;
        if (title.equals("*")) {
            container = fpsxmlsettings.commonSettings;
            useBrightness = true;
        } else if (title.equals(ANIMATION_TITLE)) {
            container = fpsxmlsettings.animationSettings;
        } else {
            if (title.startsWith(CONFIG_BITS_TITLE)) {
                return;
            }
            if (title.indexOf("/") != -1) {
                container = (ArrayList) fpsxmlsettings.windowFpsXmlSettings.get(title);
                if (container == null) {
                    container = new ArrayList<>();
                    fpsxmlsettings.windowFpsXmlSettings.put(title, container);
                }
                useBrightness = true;
            } else {
                container = (ArrayList) fpsxmlsettings.packageFpsXmlSettings.get(title);
                if (container == null) {
                    container = new ArrayList<>();
                    fpsxmlsettings.packageFpsXmlSettings.put(title, container);
                }
                useBrightness = true;
            }
        }
        if (useBrightness && item.brightness > 0) {
            ArrayList<SettingItem> list = (ArrayList) fpsxmlsettings.brightnessXmlSettings.get(title);
            if (list == null) {
                list = new ArrayList<>();
                fpsxmlsettings.brightnessXmlSettings.put(title, list);
            }
            addItemLocked(list, item);
        }
        addItemLocked(container, item);
    }

    public boolean isAnimationHighRate() {
        return (this.mFlags & 2) != 0;
    }

    public boolean isActivitySwitchHightRate() {
        return (this.mFlags & 4) != 0;
    }

    public int getAnimationRefreshRate() {
        int fps = GlobalConfigs.getUserSettingMaxRefreshRate();
        SettingItem item = null;
        PhysicalDisplay display = DISPLAY_MANAGER.getPhysicalDisplay(0);
        synchronized (SETTINGS_LOCK) {
            FpsXmlSettings fpsxmlsettings = getXmlSettings(sEffectedSetting);
            if (!fpsxmlsettings.getAnimationSettings().isEmpty() && display != null) {
                item = getItemLocked(fpsxmlsettings.getAnimationSettings(), String.valueOf(GlobalConfigs.getUserSettingRefreshRateMode()), display.getIdx());
            }
        }
        if (item != null && item.reqFps > 0) {
            fps = item.reqFps;
        }
        return Math.max(fps, 60);
    }

    private static class SettingItem {
        public int brightness;
        public int configBits;
        public boolean dfps;
        public int display;
        public int flags;
        public int gray;
        public String mode;
        public int reqFps;
        public int reqPriority;
        public String resolution;
        public int touchMaxFps;
        public int touchMinFps;

        public SettingItem(String inMode, int inDisplay, String inresolution, int inReqFps, int inReqPriority, int inTouchMinFps, int inTouchMaxFps, boolean inDfps, int InBrightness, int bits, int inFlags, int inGray) {
            this.display = -1;
            this.reqFps = -1;
            this.reqPriority = 0;
            this.touchMinFps = -1;
            this.touchMaxFps = -1;
            this.dfps = false;
            this.brightness = -1;
            this.gray = 0;
            this.configBits = 0;
            this.flags = 0;
            this.mode = inMode;
            this.display = inDisplay;
            this.resolution = inresolution;
            this.reqFps = inReqFps;
            this.reqPriority = inReqPriority;
            this.touchMinFps = inTouchMinFps;
            this.touchMaxFps = inTouchMaxFps;
            this.dfps = inDfps;
            this.brightness = InBrightness;
            this.configBits = bits;
            this.flags = inFlags;
            this.gray = inGray;
        }

        public boolean isValid(boolean isBrightness) {
            return !isBrightness || this.brightness >= 0;
        }

        public String toString() {
            return String.format("mode=%s display=%d resolution=%s reqFps=%d touchMinFps=%d,touchMaxFps=%d,priority=%d,configBits=0x%x,dfps=%s,brightness=%d,gray=%d,flags=0x%x", this.mode, Integer.valueOf(this.display), this.resolution, Integer.valueOf(this.reqFps), Integer.valueOf(this.touchMinFps), Integer.valueOf(this.touchMaxFps), Integer.valueOf(this.reqPriority), Integer.valueOf(this.configBits), String.valueOf(this.dfps), Integer.valueOf(this.brightness), Integer.valueOf(this.gray), Integer.valueOf(this.flags));
        }
    }

    public class WindowRecord {
        public final ProcessInfo client;
        public boolean followTitle;
        public final String pkgName;
        public String rootName;
        public Pair<ArrayList<SettingItem>, String> settingsForBrightness;
        public Pair<ArrayList<SettingItem>, String> settingsForFps;
        public final boolean startingWindow;
        public int surfaceViewHeight;
        public boolean surfaceViewSizeChanged = false;
        public int surfaceViewWidth;
        public final WindowState win;
        public final String winTitle;

        public WindowRecord(WindowState window, ProcessInfo pi) {
            this.win = window;
            this.client = pi;
            this.winTitle = WindowRequestManager.getTitle(window);
            int index = this.winTitle.indexOf("/");
            if (index != -1) {
                this.startingWindow = this.winTitle.startsWith(WindowRequestManager.SPLASH_SCREEN, index + 1) || this.winTitle.startsWith(WindowRequestManager.SNAPSHOT, index + 1);
            } else {
                this.startingWindow = false;
            }
            if (this.startingWindow) {
                this.pkgName = this.winTitle.substring(0, index);
            } else {
                this.rootName = getRootName(window);
                this.pkgName = (this.rootName == null || !GlobalConfigs.FOLLOW_ROOT_TASK_FPS_PAKS.contains(this.rootName)) ? this.client.mPkgName : this.rootName;
            }
        }

        private String getRootName(WindowState win) {
            ActivityRecord activityRecord = win.getActivityRecord();
            if (activityRecord == null) {
                return null;
            }
            return activityRecord.getRootTaskPackageName();
        }

        public int hashCode() {
            return this.win.hashCode();
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void reset() {
            synchronized (WindowRequestManager.SETTINGS_LOCK) {
                this.settingsForFps = null;
                this.settingsForBrightness = null;
            }
        }

        public void setSurfaceViewFrameSize(int width, int height) {
            if (this.surfaceViewHeight != height || this.surfaceViewWidth != width) {
                this.surfaceViewHeight = height;
                this.surfaceViewWidth = width;
                this.surfaceViewSizeChanged = true;
            }
        }

        public boolean surfaceViewSizeChanged() {
            return this.surfaceViewSizeChanged;
        }

        public void resetSurfaceViewSizeStatus() {
            this.surfaceViewSizeChanged = false;
        }

        public boolean isLandScapeSurface(PhysicalDisplay display) {
            int resolution = display.getResolution();
            VLog.d(WindowRequestManager.TAG, "isLandScapeSurface, surface[" + this.surfaceViewWidth + "x" + this.surfaceViewHeight + "], Display[" + DisplayConfig.toWidth(resolution) + "x" + DisplayConfig.toHeight(resolution) + "]");
            if (this.surfaceViewHeight * this.surfaceViewWidth >= DisplayConfig.toWidth(resolution) * 0.5d * DisplayConfig.toHeight(resolution)) {
                return true;
            }
            return false;
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* JADX WARN: Removed duplicated region for block: B:10:0x0015  */
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct code enable 'Show inconsistent code' option in preferences
        */
        public android.util.Pair<com.vivo.services.rms.display.WindowRequestManager.SettingItem, java.lang.String> getItem(java.lang.String r7, int r8, boolean r9) {
            /*
                r6 = this;
                java.lang.Object r0 = com.vivo.services.rms.display.WindowRequestManager.m5444$$Nest$sfgetSETTINGS_LOCK()
                monitor-enter(r0)
                if (r9 != 0) goto L15
                android.util.Pair<java.util.ArrayList<com.vivo.services.rms.display.WindowRequestManager$SettingItem>, java.lang.String> r1 = r6.settingsForFps     // Catch: java.lang.Throwable -> L13
                if (r1 != 0) goto L15
                r1 = 0
                android.util.Pair r1 = r6.getSettingsLocked(r1)     // Catch: java.lang.Throwable -> L13
                r6.settingsForFps = r1     // Catch: java.lang.Throwable -> L13
                goto L22
            L13:
                r1 = move-exception
                goto L75
            L15:
                if (r9 == 0) goto L22
                android.util.Pair<java.util.ArrayList<com.vivo.services.rms.display.WindowRequestManager$SettingItem>, java.lang.String> r1 = r6.settingsForBrightness     // Catch: java.lang.Throwable -> L13
                if (r1 != 0) goto L22
                r1 = 1
                android.util.Pair r1 = r6.getSettingsLocked(r1)     // Catch: java.lang.Throwable -> L13
                r6.settingsForBrightness = r1     // Catch: java.lang.Throwable -> L13
            L22:
                com.vivo.services.rms.display.WindowRequestManager r1 = com.vivo.services.rms.display.WindowRequestManager.this     // Catch: java.lang.Throwable -> L13
                java.lang.String r2 = com.vivo.services.rms.display.WindowRequestManager.m5446$$Nest$sfgetsEffectedSetting()     // Catch: java.lang.Throwable -> L13
                com.vivo.services.rms.display.WindowRequestManager$FpsXmlSettings r1 = com.vivo.services.rms.display.WindowRequestManager.m5443$$Nest$mgetXmlSettings(r1, r2)     // Catch: java.lang.Throwable -> L13
                if (r9 == 0) goto L31
                android.util.Pair<java.util.ArrayList<com.vivo.services.rms.display.WindowRequestManager$SettingItem>, java.lang.String> r2 = r6.settingsForBrightness     // Catch: java.lang.Throwable -> L13
                goto L33
            L31:
                android.util.Pair<java.util.ArrayList<com.vivo.services.rms.display.WindowRequestManager$SettingItem>, java.lang.String> r2 = r6.settingsForFps     // Catch: java.lang.Throwable -> L13
            L33:
                com.vivo.services.rms.display.WindowRequestManager r3 = com.vivo.services.rms.display.WindowRequestManager.this     // Catch: java.lang.Throwable -> L13
                java.lang.Object r4 = r2.first     // Catch: java.lang.Throwable -> L13
                java.util.ArrayList r4 = (java.util.ArrayList) r4     // Catch: java.lang.Throwable -> L13
                com.vivo.services.rms.display.WindowRequestManager$SettingItem r3 = com.vivo.services.rms.display.WindowRequestManager.m5442$$Nest$mgetItemLocked(r3, r4, r7, r8)     // Catch: java.lang.Throwable -> L13
                if (r3 == 0) goto L4f
                boolean r4 = r3.isValid(r9)     // Catch: java.lang.Throwable -> L13
                if (r4 == 0) goto L4f
                java.lang.Object r4 = r2.second     // Catch: java.lang.Throwable -> L13
                java.lang.String r4 = (java.lang.String) r4     // Catch: java.lang.Throwable -> L13
                android.util.Pair r4 = android.util.Pair.create(r3, r4)     // Catch: java.lang.Throwable -> L13
                monitor-exit(r0)     // Catch: java.lang.Throwable -> L13
                return r4
            L4f:
                java.lang.Object r4 = r2.first     // Catch: java.lang.Throwable -> L13
                java.util.ArrayList r5 = r1.getCommonSettings()     // Catch: java.lang.Throwable -> L13
                if (r4 == r5) goto L72
                com.vivo.services.rms.display.WindowRequestManager r4 = com.vivo.services.rms.display.WindowRequestManager.this     // Catch: java.lang.Throwable -> L13
                java.util.ArrayList r5 = r1.getCommonSettings()     // Catch: java.lang.Throwable -> L13
                com.vivo.services.rms.display.WindowRequestManager$SettingItem r4 = com.vivo.services.rms.display.WindowRequestManager.m5442$$Nest$mgetItemLocked(r4, r5, r7, r8)     // Catch: java.lang.Throwable -> L13
                r3 = r4
                if (r3 == 0) goto L72
                boolean r4 = r3.isValid(r9)     // Catch: java.lang.Throwable -> L13
                if (r4 == 0) goto L72
                java.lang.String r4 = "*"
                android.util.Pair r4 = android.util.Pair.create(r3, r4)     // Catch: java.lang.Throwable -> L13
                monitor-exit(r0)     // Catch: java.lang.Throwable -> L13
                return r4
            L72:
                monitor-exit(r0)     // Catch: java.lang.Throwable -> L13
                r0 = 0
                return r0
            L75:
                monitor-exit(r0)     // Catch: java.lang.Throwable -> L13
                throw r1
            */
            throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.display.WindowRequestManager.WindowRecord.getItem(java.lang.String, int, boolean):android.util.Pair");
        }

        private Pair<ArrayList<SettingItem>, String> getSettingsLocked(boolean isBrightness) {
            FpsXmlSettings fpsxmlsettings = WindowRequestManager.this.getXmlSettings(WindowRequestManager.sEffectedSetting);
            HashMap<String, ArrayList<SettingItem>> packageContainer = isBrightness ? fpsxmlsettings.getBrightnessXmlSettings() : fpsxmlsettings.getPackageFpsXmlSettings();
            HashMap<String, ArrayList<SettingItem>> windowContainer = isBrightness ? fpsxmlsettings.getBrightnessXmlSettings() : fpsxmlsettings.getWindowFpsXmlSettings();
            ArrayList<SettingItem> matchedList = fpsxmlsettings.getWindowFpsXmlSettings().get(this.winTitle);
            if (matchedList != null) {
                this.followTitle = true;
                return Pair.create(matchedList, this.winTitle);
            }
            this.followTitle = false;
            Iterator<Map.Entry<String, ArrayList<SettingItem>>> windowIterator = windowContainer.entrySet().iterator();
            while (windowIterator.hasNext() && !isBrightness) {
                Map.Entry<String, ArrayList<SettingItem>> windowEntry = windowIterator.next();
                if (windowEntry.getKey().endsWith("*")) {
                    String title = windowEntry.getKey();
                    if (this.winTitle.startsWith(title.substring(0, title.length() - 1))) {
                        return Pair.create(windowEntry.getValue(), windowEntry.getKey());
                    }
                }
            }
            ArrayList<SettingItem> matchedList2 = packageContainer.get(this.pkgName);
            if (matchedList2 != null) {
                return Pair.create(matchedList2, this.pkgName);
            }
            for (Map.Entry<String, ArrayList<SettingItem>> packageEntry : packageContainer.entrySet()) {
                if (this.pkgName.startsWith(packageEntry.getKey())) {
                    return Pair.create(packageEntry.getValue(), packageEntry.getKey());
                }
            }
            return Pair.create(fpsxmlsettings.getCommonSettings(), "*");
        }
    }

    private class WindowFpsParam {
        int frameRateType;
        int reqFps;
        int reqResolution;

        WindowFpsParam(int fps, int resolution, int type) {
            this.reqFps = fps;
            this.reqResolution = resolution;
            this.frameRateType = type;
        }

        public boolean equals(Object obj) {
            if (obj == null) {
                return false;
            }
            WindowFpsParam that = (WindowFpsParam) obj;
            return this.reqFps == that.reqFps && this.reqResolution == that.reqResolution && this.frameRateType == that.frameRateType;
        }
    }

    public static class FpsXmlSettings {
        private String settingName;
        private final HashMap<String, ArrayList<SettingItem>> packageFpsXmlSettings = new HashMap<>();
        private final HashMap<String, ArrayList<SettingItem>> windowFpsXmlSettings = new HashMap<>();
        private final HashMap<String, ArrayList<SettingItem>> brightnessXmlSettings = new HashMap<>();
        private ArrayList<SettingItem> commonSettings = new ArrayList<>();
        private ArrayList<SettingItem> animationSettings = new ArrayList<>();
        private int version = -1;

        public FpsXmlSettings(String name) {
            this.settingName = name;
        }

        public HashMap<String, ArrayList<SettingItem>> getPackageFpsXmlSettings() {
            return !this.packageFpsXmlSettings.isEmpty() ? this.packageFpsXmlSettings : WindowRequestManager.mFpsXmlSettings.packageFpsXmlSettings;
        }

        public HashMap<String, ArrayList<SettingItem>> getWindowFpsXmlSettings() {
            return !this.windowFpsXmlSettings.isEmpty() ? this.windowFpsXmlSettings : WindowRequestManager.mFpsXmlSettings.windowFpsXmlSettings;
        }

        public HashMap<String, ArrayList<SettingItem>> getBrightnessXmlSettings() {
            return !this.brightnessXmlSettings.isEmpty() ? this.brightnessXmlSettings : WindowRequestManager.mFpsXmlSettings.brightnessXmlSettings;
        }

        public ArrayList<SettingItem> getCommonSettings() {
            return !this.commonSettings.isEmpty() ? this.commonSettings : WindowRequestManager.mFpsXmlSettings.commonSettings;
        }

        public ArrayList<SettingItem> getAnimationSettings() {
            return !this.animationSettings.isEmpty() ? this.animationSettings : WindowRequestManager.mFpsXmlSettings.animationSettings;
        }
    }

    public static class WindowRequest {
        public int area;
        public int brightness;
        public int configBits;
        private PhysicalDisplay display;
        private boolean followTitle;
        public int mode;
        private int modeId;
        public WindowRecord owner;
        public int reqFps;
        public int reqPriority;
        public String reqReason;
        public int reqResolution;
        private String rootName;
        public int touchMaxFps;
        public int touchMinFps;
        public WindowFpsParam windowFpsParam;
        public int flags = 2;
        private long reqFpsHandle = -1;
        private long touchMinHandle = -1;
        private long touchMaxHandle = -1;

        public WindowRequest(PhysicalDisplay physicalDisplay, WindowRecord wr, Pair<SettingItem, String> xmlSettings, int inMode, WindowFpsParam inWindowFpsParam) {
            this.reqResolution = 0;
            this.reqFps = -1;
            this.reqPriority = -1;
            this.touchMinFps = -1;
            this.touchMaxFps = -1;
            this.configBits = 0;
            this.brightness = -1;
            this.area = 0;
            this.owner = wr;
            this.mode = inMode;
            this.display = physicalDisplay;
            this.windowFpsParam = inWindowFpsParam;
            this.area = RMWms.getInstance().getWidth(wr.win) * RMWms.getInstance().getWidth(wr.win);
            boolean fpsInited = false;
            if (this.windowFpsParam != null) {
                this.reqFps = this.windowFpsParam.reqFps;
                this.reqResolution = this.windowFpsParam.reqResolution;
                this.reqPriority = 10;
                this.reqReason = WindowRequestManager.frameRateType2String(inWindowFpsParam.frameRateType);
                fpsInited = true;
            }
            if (xmlSettings != null) {
                SettingItem xmlSetting = (SettingItem) xmlSettings.first;
                if (!fpsInited || xmlSetting.reqPriority >= this.reqPriority) {
                    this.reqFps = xmlSetting.reqFps;
                    this.reqPriority = xmlSetting.reqPriority;
                    this.reqReason = "reqFps";
                }
                this.touchMinFps = xmlSetting.touchMinFps;
                this.touchMaxFps = xmlSetting.touchMaxFps;
                this.configBits = xmlSetting.configBits;
                this.brightness = xmlSetting.brightness;
                this.flags |= xmlSetting.flags;
                if (xmlSetting.dfps) {
                    this.flags |= 4;
                }
            }
            WindowManager.LayoutParams lp = RMWms.getInstance().getAttrs(wr.win);
            if (lp != null) {
                this.modeId = lp.preferredDisplayModeId;
            }
            this.rootName = wr.rootName == null ? "null" : wr.rootName;
            this.followTitle = wr.followTitle;
        }

        public int getFps() {
            return this.reqFps > 0 ? this.reqFps : this.touchMaxFps > 0 ? this.touchMaxFps : GlobalConfigs.getUserSettingMaxRefreshRate();
        }

        public int getPriority() {
            if (this.reqFps <= 0 || this.reqPriority <= 0 || !this.owner.client.hasFocus()) {
                return 0;
            }
            return this.reqPriority;
        }

        public void apply() {
            apply(-1);
        }

        public void apply(int forceReqFps) {
            if (this.owner.client.isAlive() && this.owner.client.mPid == RMWms.getInstance().getOwnerPid(this.owner.win)) {
                int realReqFps = this.display.toRealFps(this.reqFps, this.flags);
                if (this.reqFpsHandle <= 0 && realReqFps > 0) {
                    this.reqFpsHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.APP_REQUEST_SCENE, String.format("%s:%s", this.reqReason, this.owner.winTitle), this.display.getIdx(), this.reqResolution, forceReqFps == -1 ? this.reqFps : forceReqFps, 0, this.configBits, 0, this.reqPriority, 0, 0, this.owner.client.mPid, this.flags);
                    return;
                }
                if (this.touchMinHandle <= 0) {
                    this.touchMinHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.INTERACTION_SCENE, String.format("windowMinFps:%s", this.owner.winTitle), this.display.getIdx(), this.reqResolution, this.touchMinFps > 0 ? this.touchMinFps : GlobalConfigs.getUserSettingMinRefreshRate(), 0, this.configBits, 0, 10, 0, 0, this.owner.client.mPid, this.flags);
                }
                if (this.touchMaxHandle <= 0) {
                    this.touchMaxHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.INTERACTION_SCENE, String.format("windowMaxFps:%s", this.owner.winTitle), this.display.getIdx(), this.reqResolution, this.touchMaxFps > 0 ? this.touchMaxFps : GlobalConfigs.getUserSettingMaxRefreshRate(), 0, this.configBits, 0, 20, 0, 0, this.owner.client.mPid, this.flags);
                }
            }
        }

        public void cancel() {
            if (this.reqFpsHandle > 0) {
                RefreshRateAdjuster.getInstance().releaseRefreshRate(this.reqFpsHandle);
                this.reqFpsHandle = -1L;
            }
            if (this.touchMinHandle > 0) {
                RefreshRateAdjuster.getInstance().releaseRefreshRate(this.touchMinHandle);
                this.touchMinHandle = -1L;
            }
            if (this.touchMaxHandle > 0) {
                RefreshRateAdjuster.getInstance().releaseRefreshRate(this.touchMaxHandle);
                this.touchMaxHandle = -1L;
            }
        }

        public boolean equals(Object obj) {
            if (obj == null) {
                return false;
            }
            WindowRequest that = (WindowRequest) obj;
            return that.mode == this.mode && that.owner.win == this.owner.win && that.reqResolution == this.reqResolution && that.reqFps == this.reqFps && that.reqPriority == this.reqPriority && that.touchMinFps == this.touchMinFps && that.touchMaxFps == this.touchMaxFps && that.configBits == this.configBits && that.flags == this.flags && that.display == this.display;
        }

        public String toString() {
            return String.format("%s,display=%s,mode=%d,pid=%d,reqFps=%d,reqModeId=%d,touchMinFps=%d,touchMaxFps=%d,priority=%d,configBits=0x%x,brightness=%d,flags=0x%x,rootName=%s, followTitle=%s", this.owner.winTitle, this.display.getName(), Integer.valueOf(this.mode), Integer.valueOf(this.owner.client.mPid), Integer.valueOf(this.reqFps), Integer.valueOf(this.modeId), Integer.valueOf(this.touchMinFps), Integer.valueOf(this.touchMaxFps), Integer.valueOf(this.reqPriority), Integer.valueOf(this.configBits), Integer.valueOf(this.brightness), Integer.valueOf(this.flags), this.rootName, this.followTitle ? "true" : "false");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String getTitle(WindowState win) {
        WindowManager.LayoutParams lp = RMWms.getInstance().getAttrs(win);
        return getTitle(lp);
    }

    private static String getTitle(WindowManager.LayoutParams lp) {
        String title = lp.getTitle().toString();
        if (TextUtils.isEmpty(title)) {
            title = "null";
        }
        if (title.indexOf("/") == -1) {
            return lp.packageName + "/" + title;
        }
        return title;
    }

    public String toString(WindowRecord wr) {
        WindowManager.LayoutParams lp = RMWms.getInstance().getAttrs(wr.win);
        int mode = GlobalConfigs.getUserSettingRefreshRateMode();
        int displayId = wr.win.getDisplayId();
        PhysicalDisplay display = DISPLAY_MANAGER.getPhysicalDisplay(displayId);
        Pair<SettingItem, String> xmlSettings = wr.getItem(String.valueOf(mode), display != null ? display.getIdx() : -1, false);
        StringBuilder builder = new StringBuilder(128);
        builder.append(String.format("#%s,display=%s,focus=%s,pid=%d,w=%d,h=%d,modeId=%d,refreshRate=[%d/%d/%d]", wr.winTitle, display != null ? display.getName() : String.format("virtual_%d", Integer.valueOf(displayId)), String.valueOf(display != null ? display.isFocusWindow(wr.win) : false), Integer.valueOf(RMWms.getInstance().getOwnerPid(wr.win)), Integer.valueOf(RMWms.getInstance().getWidth(wr.win)), Integer.valueOf(RMWms.getInstance().getHeight(wr.win)), Integer.valueOf(lp.preferredDisplayModeId), Integer.valueOf((int) lp.preferredRefreshRate), Integer.valueOf((int) lp.preferredMinDisplayRefreshRate), Integer.valueOf((int) lp.preferredMaxDisplayRefreshRate)));
        if (xmlSettings != null) {
            builder.append(",xml={");
            builder.append((String) xmlSettings.second);
            builder.append(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            builder.append(((SettingItem) xmlSettings.first).toString());
            builder.append("}");
        }
        return builder.toString();
    }

    private String flagsToName(int flags) {
        switch (flags) {
            case 1:
                return "focus_first";
            case 2:
                return "animation_high_rate";
            case 4:
                return "activity_switch_high_rate";
            case 8:
                return "layout_param_always";
            case 16:
                return "xml_setting_always";
            default:
                return "unknow";
        }
    }

    private void dumpSettings(PrintWriter pw, HashMap<String, ArrayList<SettingItem>> settings, String filerTitle) {
        if (!settings.isEmpty()) {
            for (String title : settings.keySet()) {
                if (filerTitle == null || title.contains(filerTitle)) {
                    pw.print("  #");
                    pw.print(title);
                    pw.println(VivoWmsFoldUiUtil.COLON_SEPARATOR);
                    Iterator<SettingItem> it = settings.get(title).iterator();
                    while (it.hasNext()) {
                        SettingItem item = it.next();
                        pw.print("    ");
                        pw.println(item.toString());
                    }
                }
            }
        }
    }

    private void dumpFlags(PrintWriter pw, int flags) {
        int i = 0;
        int shiftFlags = flags;
        pw.print(String.format("Flags:0x%X [", Integer.valueOf(flags)));
        while (shiftFlags != 0) {
            int flag = 1 << i;
            shiftFlags >>= 1;
            i++;
            if ((flags & flag) != 0) {
                pw.print(flagsToName(flag));
                if (shiftFlags != 0) {
                    pw.append('|');
                }
            }
        }
        pw.println(']');
    }

    public void dump(PrintWriter pw, String title) {
        if (!GlobalConfigs.isAllowDump()) {
            return;
        }
        synchronized (SETTINGS_LOCK) {
            pw.println("Settings:");
            dumpSettings(pw, mFpsXmlSettings.windowFpsXmlSettings, title);
            dumpSettings(pw, mFpsXmlSettings.packageFpsXmlSettings, title);
            if (!mFpsXmlSettings.commonSettings.isEmpty()) {
                pw.println("  #*:");
                Iterator it = mFpsXmlSettings.commonSettings.iterator();
                while (it.hasNext()) {
                    SettingItem item = (SettingItem) it.next();
                    pw.print("    ");
                    pw.println(item.toString());
                }
            }
            pw.println();
            if (title != null) {
                pw.println("Version:" + mFpsXmlSettings.version);
                pw.println();
                return;
            }
            if (!mFpsXmlSettings.animationSettings.isEmpty()) {
                pw.println("#Animation:");
                Iterator it2 = mFpsXmlSettings.animationSettings.iterator();
                while (it2.hasNext()) {
                    SettingItem item2 = (SettingItem) it2.next();
                    pw.print("  ");
                    pw.println(item2.toString());
                }
            }
            if (sEffectedSetting.equals(DISABLE_PROMOTION_SETTINGS)) {
                pw.println("DisablePromotionSettings:");
                dumpSettings(pw, mDisablePromotionXmlSettings.windowFpsXmlSettings, title);
                dumpSettings(pw, mDisablePromotionXmlSettings.packageFpsXmlSettings, title);
                if (!mDisablePromotionXmlSettings.commonSettings.isEmpty()) {
                    pw.println("  #*:");
                    Iterator it3 = mDisablePromotionXmlSettings.commonSettings.iterator();
                    while (it3.hasNext()) {
                        SettingItem item3 = (SettingItem) it3.next();
                        pw.print("    ");
                        pw.println(item3.toString());
                    }
                }
                pw.println();
                pw.println("DisablePromotionVersion:" + mDisablePromotionXmlSettings.version);
            }
            pw.println("EffectedSetting:" + sEffectedSetting);
            pw.println("Version:" + mFpsXmlSettings.version);
            pw.println("NonHighRefreshRatePackages:" + this.mNonHighRefreshRatePackages.toString());
            dumpFlags(pw, this.mFlags);
            pw.println();
            synchronized (this) {
                pw.println("Windows:");
                Iterator<WindowRecord> it4 = this.mWindows.iterator();
                while (it4.hasNext()) {
                    WindowRecord wr = it4.next();
                    pw.print("  ");
                    pw.println(toString(wr));
                }
            }
            pw.println();
        }
    }
}
