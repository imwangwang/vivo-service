package com.vivo.services.rms.display;

import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import android.view.Display;
import android.view.SurfaceControl;
import com.android.server.display.common.config.LcmFeature;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import com.vivo.services.rms.display.WindowRequestManager;
import com.vivo.services.rms.display.color.BrightnessUtils;
import com.vivo.services.rms.display.color.GrayTracker;
import com.vivo.services.rms.display.color.GrayTrackerManager;
import com.vivo.services.rms.display.scene.InteractionScene;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import libcore.io.IoUtils;

/* loaded from: classes.dex */
public class PhysicalDisplay {
    private static final int CONFIG_INCOMPATIBLE_TYPE_COUNT = 3;
    private static final int DISPLAY_CONFIG_INCOMPATIBLE = 3;
    private static final int DISPLAY_MAX_FPS = 1000;
    private static final int DISPLAY_MIN_FPS = -1000;
    private static final int FORCE_PRINT_CONFIG_TIME_OUT = 5000;
    private static final String HIGH_TE_PREFIX = "high_te=";
    private static final int HWC_CONFIG_INCOMPATIBLE = 2;
    private static final int MAX_FPS_BLUETOOTH_PENCIL = 120;
    private static final int MAX_FPS_NOVA_IC_MODE = 120;
    public static final int MAX_VERIFY_CONFIG_TIMES = 64;
    private static final int MIN_FPS_BLUETOOTH_PENCIL = 60;
    private static final int MSG_USER_TOUCH = 1;
    private static final int MSG_USER_TOUCH_TIME_OUT = 2;
    private static final int MSG_VERIFY_CONFIG = 0;
    public static final int NONE_CONFIG_INCOMPATIBLE = 0;
    private static final float REFRESH_RATE = 0.0f;
    private static final int SETTING_MAX_FPS = 500;
    private static final int SETTING_MIN_FPS = -500;
    private static final int SF_CONFIG_INCOMPATIBLE = 1;
    public static final String TAG = "RefreshRateAdjuster";
    private static final int VERIFY_CONFIG_DELAY_MILLIS = 300;
    private int mActiveConfigId;
    private RefreshRateRequest mActiveRequest;
    private int mBrightness;
    public DataCollector mDataCollector;
    private final int mDefaultMode;
    private final IBinder mDisplayToken;
    private int mDresolution;
    private WindowState mFocusWindow;
    private GrayTracker mGrayTracker;
    private MainHandler mHandler;
    private final int mIdx;
    private int mLastConfigId;
    private int mMaxRefreshRate;
    private int mMaxVSyncRate;
    private int mMinRefreshRate;
    private boolean mMultiConfig;
    private final String mName;
    private String mPanelInfoData;
    private final long mPhysicalDisplayId;
    private int mPowerState;
    private PromotionConfig mPromotionConfig;
    private int mResolution;
    private SceneManager mSM;
    private int mWindowGray;
    private int mWindowLowBrightness;
    private WindowRequestManager.WindowRequest mWindowRequest;
    private static final SurfaceControl.RefreshRateRange REFRESH_RATE_RANGE = new SurfaceControl.RefreshRateRange(0.0f, 0.0f);
    private static final SurfaceControl.RefreshRateRanges REFRESH_RATE_RANGES = new SurfaceControl.RefreshRateRanges(REFRESH_RATE_RANGE, REFRESH_RATE_RANGE);
    private static final PhysicalDisplayManager DISPLAY_MANAGER = PhysicalDisplayManager.getInstance();
    private static final GrayTrackerManager GRAY_MANAGER = GrayTrackerManager.getInstance();
    private volatile int mDisplayId = -1;
    private final SurfaceControl.DesiredDisplayModeSpecs mDisplayModeSpecs = new SurfaceControl.DesiredDisplayModeSpecs(0, false, REFRESH_RATE_RANGES, REFRESH_RATE_RANGES, new SurfaceControl.IdleScreenRefreshRateConfig());
    private final SurfaceControl.DesiredDisplayModeSpecs mSetDisplayModeSpecs = new SurfaceControl.DesiredDisplayModeSpecs(0, false, REFRESH_RATE_RANGES, REFRESH_RATE_RANGES, new SurfaceControl.IdleScreenRefreshRateConfig());
    private int mDFps = 0;
    private final ArrayList<DisplayConfig> mSupportedConfigs = new ArrayList<>();
    private final ArrayList<Display.Mode> mSupportedModes = new ArrayList<>();
    private final ArrayList<DisplayConfig> mMemcPassModeConfigs = new ArrayList<>();
    private final HashSet<Integer> mResIfSupportMemcPassMode = new HashSet<>();
    private final HashSet<Integer> mSupportedRefreshRates = new HashSet<>();
    private final HashSet<Integer> mSupportedResolutions = new HashSet<>();
    private final HashMap<Integer, Integer> mSupportedConfigBits = new HashMap<>();
    private int mVerifyConfigTimes = 0;
    private boolean mRequestResetActiveMode = false;
    private boolean mForceSetConfigWhenScreenOn = false;
    private long mUserTouchHandle = -1;
    private long mUserSettingsHandle = -1;
    private FileChannel mLcmChannel = null;
    private BufferedWriter mBufWriter = null;
    private int mVerifyConfigFlag = 0;
    private long mLastSetConfigTime = 0;
    private boolean mSupport1H1P = false;
    private boolean mSupportMemcPassMode = false;
    private boolean mSupportDC1P = false;

    public PhysicalDisplay(IBinder token, long displayId, Looper looper, int index) {
        this.mGrayTracker = null;
        this.mDisplayToken = token;
        this.mPhysicalDisplayId = displayId;
        this.mIdx = index;
        this.mName = index == 0 ? VivoMultiLandsConstants.LOCK_SIDE_PRIMARY : VivoMultiLandsConstants.LOCK_SIDE_SECONDARY;
        this.mSM = RefreshRateAdjuster.getInstance().getSceneManager();
        this.mHandler = new MainHandler(looper);
        this.mMinRefreshRate = Integer.MAX_VALUE;
        this.mMaxRefreshRate = Integer.MIN_VALUE;
        SurfaceControl.DynamicDisplayInfo dynamicInfo = SurfaceControl.getDynamicDisplayInfo(displayId);
        SurfaceControl.DisplayMode[] configs = dynamicInfo.supportedDisplayModes;
        for (int i = 0; i < configs.length; i++) {
            DisplayConfig mode = new DisplayConfig(i, configs[i].group, configs[i].vsyncRate, configs[i].width, configs[i].height);
            this.mSupportedConfigs.add(mode);
            this.mSupportedRefreshRates.add(Integer.valueOf(mode.fps));
            this.mSupportedResolutions.add(Integer.valueOf(mode.resolution));
            checkAndConfigMemcPassMode(mode);
            if (mode.configBits != 0) {
                this.mSupportedConfigBits.put(Integer.valueOf(mode.configBits), 0);
                check1h1pConfigBits(mode.configBits);
                checkDC1PConfigBits(mode.configBits);
            }
            if (mode.fps > this.mMaxRefreshRate) {
                this.mMaxRefreshRate = mode.fps;
            }
            if (mode.fps < this.mMinRefreshRate) {
                this.mMinRefreshRate = mode.fps;
            }
        }
        SurfaceControl.DesiredDisplayModeSpecs config = SurfaceControl.getDesiredDisplayModeSpecs(this.mDisplayToken);
        copyDisplayModeSpecs(config, this.mSetDisplayModeSpecs);
        int i2 = config.defaultMode;
        this.mDefaultMode = i2;
        this.mActiveConfigId = i2;
        this.mLastConfigId = i2;
        if (this.mSupportedResolutions.size() > 1) {
            this.mResolution = this.mSupportedConfigs.get(this.mDefaultMode).resolution;
        }
        this.mMultiConfig = this.mSupportedRefreshRates.size() > 1 || this.mSupportedResolutions.size() > 1;
        this.mGrayTracker = new GrayTracker(token);
        this.mMaxVSyncRate = getMaxVSyncRate();
        if (this.mMaxVSyncRate == 0) {
            this.mMaxVSyncRate = this.mMaxRefreshRate;
        }
        if (this.mMaxVSyncRate > this.mMaxRefreshRate) {
            GlobalConfigs.setPromotionSupported(true);
            this.mPromotionConfig = new PromotionConfig(this.mPhysicalDisplayId);
        }
        this.mDataCollector = new DataCollector(this);
    }

    public boolean isPromotionSupported() {
        return this.mPromotionConfig != null;
    }

    public void setFocusWindow(WindowState focusWindow) {
        this.mFocusWindow = focusWindow;
        this.mDataCollector.onFocusWindowRequestChanged(this.mFocusWindow);
    }

    public WindowState getFocusWindow() {
        return this.mFocusWindow;
    }

    public boolean isFocusWindow(WindowState focusWindow) {
        return this.mFocusWindow == focusWindow;
    }

    public GrayTracker getGrayTracker() {
        return this.mGrayTracker;
    }

    public WindowRequestManager.WindowRequest getWindowRequest() {
        return this.mWindowRequest;
    }

    public boolean needAdjusterFpsByWindowOrientation(WindowRequestManager.WindowRequest nowRequest, boolean onlySurfaceViewChanged) {
        if (nowRequest == null || nowRequest.owner == null || !GlobalConfigs.ADJUST_ACTIVITY_FPS_BY_ORIENTATION.contains(nowRequest.owner.winTitle)) {
            return false;
        }
        return (nowRequest.owner.surfaceViewSizeChanged() || !onlySurfaceViewChanged) && GlobalConfigs.isUserSettingAutoMode();
    }

    public void setWindowRequest(WindowRequestManager.WindowRequest nowRequest) {
        WindowRequestManager.WindowRequest oldRequest = this.mWindowRequest;
        if (!Objects.equals(oldRequest, nowRequest) || needAdjusterFpsByWindowOrientation(nowRequest, true)) {
            RefreshRateAdjuster.getInstance().requesRescheduleUpdate();
            this.mWindowRequest = nowRequest;
            if (nowRequest != null) {
                if (nowRequest.owner != null && needAdjusterFpsByWindowOrientation(nowRequest, false) && nowRequest.owner.isLandScapeSurface(this)) {
                    VLog.d("RefreshRateAdjuster", "AdjustFpsByWindowOrientation -> 60");
                    nowRequest.apply(60);
                } else {
                    nowRequest.apply();
                }
                if (nowRequest.owner != null) {
                    this.mDataCollector.onWindowRequestChanged(nowRequest.owner.winTitle, nowRequest.owner.client.mProcName);
                }
                if (nowRequest.owner != null) {
                    nowRequest.owner.resetSurfaceViewSizeStatus();
                }
            }
            if (oldRequest != null) {
                oldRequest.cancel();
            }
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
        }
    }

    public void setWindowLowBrightness(int brightness, int gray) {
        boolean update = false;
        if (this.mWindowLowBrightness != brightness) {
            this.mWindowLowBrightness = brightness;
            this.mGrayTracker.setWindowBrightness(this.mBrightness);
            update = true;
        }
        if (gray != this.mWindowGray) {
            this.mWindowGray = gray;
            this.mGrayTracker.setWindowSampleGray(gray);
            update = true;
        }
        if (update) {
            RefreshRateAdjuster.getInstance().requestUpdateActiveConfig();
        }
    }

    private int getWindowLowBrightness() {
        int brightness = this.mWindowLowBrightness;
        return brightness >= 0 ? brightness : GlobalConfigs.getLowBrightnessValue();
    }

    public int getWindowMinFps() {
        WindowRequestManager.WindowRequest request = this.mWindowRequest;
        return (request == null || request.touchMinFps <= 0) ? GlobalConfigs.getUserSettingMinRefreshRate() : request.touchMinFps;
    }

    public int getWindowMaxFps() {
        WindowRequestManager.WindowRequest request = this.mWindowRequest;
        return (request == null || request.touchMaxFps <= 0) ? GlobalConfigs.getUserSettingMaxRefreshRate() : request.touchMaxFps;
    }

    public int getWindowReqFps() {
        WindowRequestManager.WindowRequest request = this.mWindowRequest;
        if (request == null || request.reqFps <= 0) {
            return 0;
        }
        return request.reqFps;
    }

    public int getWindowConfigBits() {
        WindowRequestManager.WindowRequest request = this.mWindowRequest;
        if (request == null || request.configBits <= 0) {
            return 0;
        }
        return request.configBits;
    }

    public String getWindowPkgName() {
        WindowRequestManager.WindowRequest request = this.mWindowRequest;
        if (request != null) {
            return request.owner.client.mPkgName;
        }
        return null;
    }

    public String getWindowPkgActivityName() {
        WindowRequestManager.WindowRequest request = this.mWindowRequest;
        if (request != null) {
            return request.owner.winTitle;
        }
        return null;
    }

    public int getWindowFlags() {
        WindowRequestManager.WindowRequest request = this.mWindowRequest;
        if (request == null || request.flags <= 0) {
            return 0;
        }
        return request.flags;
    }

    public String getName() {
        return this.mName;
    }

    public long getPhysicalDisplayId() {
        return this.mPhysicalDisplayId;
    }

    public int getIdx() {
        return this.mIdx;
    }

    public IBinder getDisplayToken() {
        return this.mDisplayToken;
    }

    public boolean isMultiConfig() {
        return this.mMultiConfig;
    }

    public int getActiveConfigId() {
        return this.mActiveConfigId;
    }

    public int getLastConfigId() {
        return this.mLastConfigId;
    }

    public int getLastFps() {
        return this.mSupportedConfigs.get(this.mLastConfigId).fps;
    }

    public int getActiveFps() {
        return this.mSupportedConfigs.get(this.mActiveConfigId).fps;
    }

    public int getDFps() {
        return this.mDFps;
    }

    public int getHwcVsyncRate() {
        int vsyncPeriod = SfUtils.getVsyncPeriod(this.mDisplayToken);
        if (vsyncPeriod > 0) {
            return 1000000000 / vsyncPeriod;
        }
        return 0;
    }

    public int getSfVsyncRate() {
        int sfVsyncRate = SfUtils.getSfVsyncRate(this.mDisplayToken);
        return sfVsyncRate;
    }

    public int getDisplayRate() throws IOException, NumberFormatException {
        if (!GlobalConfigs.enableVerifyConfigByDisplayRate()) {
            return 0;
        }
        if (this.mIdx != 0 && this.mIdx != 1) {
            return 0;
        }
        String lcmPath = this.mIdx == 0 ? "/sys/lcm/lcm_fps" : "/sys/lcm1/lcm_fps";
        try {
            if (!Files.isReadable(Paths.get(lcmPath, new String[0]))) {
                return 0;
            }
            if (this.mLcmChannel == null) {
                this.mLcmChannel = new RandomAccessFile(lcmPath, "r").getChannel();
            }
            ByteBuffer buffer = ByteBuffer.allocate(128);
            this.mLcmChannel.position(0L);
            this.mLcmChannel.read(buffer);
            buffer.flip();
            String content = Charset.forName("utf-8").decode(buffer).toString();
            buffer.clear();
            int startPos = content.indexOf("=", 0) + 1;
            int endPos = content.indexOf("H", 0);
            String result = content.substring(startPos, endPos);
            int displayRate = Integer.parseInt(result);
            return displayRate;
        } catch (Exception e) {
            VLog.e("RefreshRateAdjuster", String.format("getDisplayRate fail, %s", e.toString()));
            return 0;
        }
    }

    public int getMaxVSyncRate() {
        String content;
        int index;
        if (this.mIdx != 0 && this.mIdx != 1) {
            return 0;
        }
        File file = this.mIdx == 0 ? new File("/sys/lcm/ltpo_mode") : new File("/sys/lcm1/ltpo_mode");
        if (!file.exists() || !file.canRead()) {
            return 0;
        }
        FileInputStream in = null;
        try {
            try {
                byte[] buffer = new byte[128];
                in = new FileInputStream(file);
                int len = in.read(buffer);
                if (len > 0 && (index = (content = new String(buffer, 0, len)).indexOf(HIGH_TE_PREFIX, 0)) != -1) {
                    int startIndex = HIGH_TE_PREFIX.length() + index;
                    int endIndex = startIndex;
                    while (endIndex < content.length() && Character.isDigit(content.charAt(endIndex))) {
                        endIndex++;
                    }
                    return Integer.parseInt(content.substring(startIndex, endIndex));
                }
            } catch (Exception e) {
                VLog.e("RefreshRateAdjuster", String.format("getMaxVSyncRate fail %s %s", file.toString(), e.toString()));
            }
            return 0;
        } finally {
            IoUtils.closeQuietly(in);
        }
    }

    public int getBrightness() {
        return this.mBrightness;
    }

    public boolean isBrightnessLow() {
        return (GlobalConfigs.getLowBrightnessThdByNightMode() == -1 || !GlobalConfigs.isNightMode()) ? this.mBrightness < getWindowLowBrightness() || isUseGray() : this.mBrightness < GlobalConfigs.getLowBrightnessThdByNightMode();
    }

    private boolean isUseGray() {
        return GRAY_MANAGER.isGrayEnable() && this.mGrayTracker.isGrayTrackerEnabled() && this.mGrayTracker.isLowBrightnessForGray(this.mBrightness);
    }

    public int getResolution() {
        return this.mResolution;
    }

    public int getDresolution() {
        return this.mDresolution;
    }

    public String getDisplayResolution() {
        String resolution = String.valueOf(DisplayConfig.toWidth(this.mDresolution)) + "x" + String.valueOf(DisplayConfig.toHeight(this.mDresolution));
        return resolution;
    }

    public DisplayConfig getActiveConfig() {
        return this.mSupportedConfigs.get(this.mActiveConfigId);
    }

    public RefreshRateRequest getActiveRequest() {
        return this.mActiveRequest;
    }

    public ArrayList<DisplayConfig> getSupportedConfigs() {
        return this.mSupportedConfigs;
    }

    public int getMaxRefreshRate(int min, int max) {
        int fps = 0;
        Iterator<DisplayConfig> it = this.mSupportedConfigs.iterator();
        while (it.hasNext()) {
            DisplayConfig mode = it.next();
            if (!mode.isPrivate && mode.fps >= min && mode.fps <= max && (fps == 0 || fps < mode.fps)) {
                fps = mode.fps;
            }
        }
        return fps;
    }

    public int getMinRefreshRate(int min, int max) {
        int fps = 0;
        Iterator<DisplayConfig> it = this.mSupportedConfigs.iterator();
        while (it.hasNext()) {
            DisplayConfig mode = it.next();
            if (!mode.isPrivate && mode.fps >= min && mode.fps <= max && (fps == 0 || fps > mode.fps)) {
                fps = mode.fps;
            }
        }
        return fps;
    }

    public int getMaxRefreshRate() {
        return this.mMaxRefreshRate;
    }

    public int getMinRefreshRate() {
        return this.mMinRefreshRate;
    }

    public DisplayConfig getDisplayConfig(int resolution, int fps, int configsBits) {
        DisplayConfig bestMode = null;
        Iterator<DisplayConfig> it = this.mMemcPassModeConfigs.iterator();
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            DisplayConfig mode = it.next();
            if (mode.resolution == resolution && mode.configBits == configsBits && GlobalConfigs.isSameFps(mode.fps, fps)) {
                bestMode = mode;
                break;
            }
        }
        if (bestMode == null) {
            DisplayConfig bestMode2 = getActiveConfig();
            VLog.e("RefreshRateAdjuster", String.format("getDisplayConfig(%d,%d,%d) false, return activeConfig", Integer.valueOf(resolution), Integer.valueOf(fps), Integer.valueOf(configsBits)));
            return bestMode2;
        }
        return bestMode;
    }

    /* JADX WARN: Removed duplicated region for block: B:129:0x0130 A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:131:0x011d A[SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:85:0x0108  */
    /* JADX WARN: Removed duplicated region for block: B:90:0x0113  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public com.vivo.services.rms.display.DisplayConfig findDisplayMode(int r18, int r19, int r20, boolean r21, boolean r22, boolean r23) {
        /*
            Method dump skipped, instructions count: 355
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.display.PhysicalDisplay.findDisplayMode(int, int, int, boolean, boolean, boolean):com.vivo.services.rms.display.DisplayConfig");
    }

    public boolean isNeedMoreModes(RefreshRateRequest request) {
        if (request != null) {
            return request.isNeedMoreModes();
        }
        return false;
    }

    public boolean hasMatchMode(int resolution, int fps, int configBits, boolean includePrivateMode) {
        if (configBits > 0 && this.mSupportedConfigBits.isEmpty()) {
            return false;
        }
        Iterator<DisplayConfig> it = this.mSupportedConfigs.iterator();
        while (it.hasNext()) {
            DisplayConfig mode = it.next();
            if (resolution == 0 || mode.resolution == resolution) {
                if (!mode.isPrivate || includePrivateMode) {
                    if (mode.configBits == configBits && GlobalConfigs.isSameFps(mode.fps, fps)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean isResolutionSupported(int resolution) {
        boolean isResSupportMemcPassMode = true;
        if (this.mSupportMemcPassMode) {
            isResSupportMemcPassMode = this.mResIfSupportMemcPassMode.contains(Integer.valueOf(resolution));
        }
        return isResSupportMemcPassMode && this.mSupportedResolutions.contains(Integer.valueOf(resolution));
    }

    public boolean isScreenOn() {
        return this.mPowerState == 2;
    }

    public int getPowerState() {
        return this.mPowerState;
    }

    void setSupportedModes(Display.Mode[] supportedModes) {
        this.mSupportedModes.clear();
        for (Display.Mode mode : supportedModes) {
            this.mSupportedModes.add(mode);
        }
    }

    private void check1h1pConfigBits(int configBits) {
        if ((configBits & 512) != 0) {
            this.mSupport1H1P = true;
        }
    }

    public boolean isSupport1H1P() {
        return this.mSupport1H1P;
    }

    private void checkDC1PConfigBits(int configBits) {
        if ((configBits & 2048) != 0) {
            this.mSupportDC1P = true;
        }
    }

    public boolean isSupportDC1P() {
        return this.mSupportDC1P;
    }

    public void checkAndConfigMemcPassMode(DisplayConfig mode) {
        if (GlobalConfigs.isMemcPassMode(mode.configBits)) {
            this.mMemcPassModeConfigs.add(mode);
            this.mSupportMemcPassMode = true;
        } else {
            this.mResIfSupportMemcPassMode.add(Integer.valueOf(mode.resolution));
        }
    }

    public Display.Mode getAndroidDisplayMode(int id) {
        Iterator<Display.Mode> it = this.mSupportedModes.iterator();
        while (it.hasNext()) {
            Display.Mode mode = it.next();
            if (mode.getModeId() == id) {
                return mode;
            }
        }
        return null;
    }

    public int adjustPrivateFps(int fps) {
        DisplayConfig mode = findDisplayMode(0, fps, 0, false, true, isNeedMoreModes(this.mActiveRequest));
        if (mode != null) {
            return mode.fps;
        }
        return 0;
    }

    public ArrayList<Display.Mode> getSupportedModes() {
        return this.mSupportedModes;
    }

    public boolean hasSupportedModes() {
        return this.mSupportedModes.size() > 0;
    }

    public void setDisplayId(int displayId) {
        this.mDisplayId = displayId;
    }

    public int getDisplayId() {
        return this.mDisplayId;
    }

    public boolean hasConfigBits() {
        return !this.mSupportedConfigBits.isEmpty();
    }

    public int getFixedRefreshRateConfigBits(int fps, int hop) {
        int ret = 0;
        if (this.mSupportedConfigBits.isEmpty()) {
            return 0;
        }
        if (LcmFeature.mSupportRefreshRatePolicy) {
            Set<Integer> bitSet = this.mSupportedConfigBits.keySet();
            switch (fps) {
                case 60:
                    ret = bitSet.contains(8) ? 8 : 0;
                    break;
                case 90:
                    if (bitSet.contains(32)) {
                        i = 32;
                    }
                    ret = i;
                    break;
                case 120:
                    if (bitSet.contains(64)) {
                        i = 64;
                    }
                    ret = i;
                    break;
                default:
                    ret = 0;
                    break;
            }
            if (GlobalConfigs.IS_SUPPORT_DC18_PULSE && hop == 4) {
                int adjustedBit = ret | 512;
                ret = bitSet.contains(Integer.valueOf(adjustedBit)) ? adjustedBit : ret;
            }
            switch (hop) {
                case 3:
                case 4:
                case 5:
                    int configBit = (1 << (hop - 1)) << 8;
                    ret = bitSet.contains(Integer.valueOf(configBit)) ? configBit : ret;
                    break;
            }
            if (144 == fps && hop == 3) {
                ret = 0;
            }
        }
        VLog.d("RefreshRateAdjuster", String.format("getFixedRefreshRateConfigBits(%d,%d) to bit = 0x%x", Integer.valueOf(fps), Integer.valueOf(hop), Integer.valueOf(ret)));
        return ret;
    }

    public boolean isConfigBitsAllowed(int resolution, int fps, int configBits, boolean includePrivateMode, boolean ignoreBrightness) {
        if (configBits == 0) {
            return true;
        }
        if (!hasMatchMode(resolution, fps, configBits, includePrivateMode)) {
            return false;
        }
        if (ignoreBrightness) {
            return true;
        }
        int brightness = this.mBrightness;
        for (Map.Entry<Integer, Integer> entry : this.mSupportedConfigBits.entrySet()) {
            int bits = entry.getKey().intValue();
            int threshold = entry.getValue().intValue();
            if (threshold > 0 && (configBits & bits) != 0 && brightness < threshold) {
                return false;
            }
        }
        return true;
    }

    private boolean updateConfigBitsBrightness(int newBrightness, int oldBrightness) {
        if (this.mSupportedConfigBits.isEmpty()) {
            return false;
        }
        for (Map.Entry<Integer, Integer> entry : this.mSupportedConfigBits.entrySet()) {
            int threshold = entry.getValue().intValue();
            if (threshold > 0) {
                if ((newBrightness < threshold) != (oldBrightness < threshold)) {
                    return true;
                }
            }
        }
        return false;
    }

    public void setConfigBitsAllowedBrightness(int configBits, int brightness) {
        if (this.mSupportedConfigBits.containsKey(Integer.valueOf(configBits))) {
            this.mSupportedConfigBits.put(Integer.valueOf(configBits), Integer.valueOf(brightness));
        }
    }

    private boolean updateScreenLowBrightness(int screenBrightness) {
        if (!GlobalConfigs.isUseBrightness()) {
            return false;
        }
        int threshold = GlobalConfigs.getLowBrightnessValue();
        return (this.mBrightness < threshold) != (screenBrightness < threshold);
    }

    public void updateBrightnessState(int screenBrightness, int screenState) {
        boolean update = false;
        boolean immediately = false;
        if (this.mPowerState != screenState) {
            this.mPowerState = screenState;
            VLog.d("RefreshRateAdjuster", String.format("updatePowerState(%d) to %s", Integer.valueOf(this.mDisplayId), Display.stateToString(screenState)));
            this.mDataCollector.onPowerStateChanged(isScreenOn());
            if (isScreenOn()) {
                this.mForceSetConfigWhenScreenOn = true;
                requestResetActiveConfig();
                onUserTouchEvent(true, true);
                requestUpdateActiveConfig(true);
            } else {
                GlobalConfigs.updateDc1pStateInScreenOff();
                immediately = true;
                update = true;
            }
        }
        if (this.mBrightness != screenBrightness) {
            if (updateScreenLowBrightness(screenBrightness) || updateConfigBitsBrightness(screenBrightness, this.mBrightness)) {
                update = true;
            }
            this.mBrightness = screenBrightness;
        }
        if (update) {
            requestUpdateActiveConfig(immediately);
        }
        if (GRAY_MANAGER.isGrayEnable()) {
            this.mGrayTracker.setWindowBrightness(screenBrightness);
        }
    }

    public boolean isFpsSupported(int fps) {
        Iterator<Integer> it = this.mSupportedRefreshRates.iterator();
        while (it.hasNext()) {
            int refreshRate = it.next().intValue();
            if (GlobalConfigs.isSameFps(refreshRate, fps)) {
                return true;
            }
        }
        return false;
    }

    public HashSet<Integer> getSupportedRefreshRates() {
        return this.mSupportedRefreshRates;
    }

    public DisplayConfig getExactModeByFps(int resolution, int fps, int reqBits) {
        DisplayConfig mode;
        if (fps <= 0 || (mode = findDisplayMode(resolution, fps, reqBits, true, false, isNeedMoreModes(this.mActiveRequest))) == null || !GlobalConfigs.isSameFps(mode.fps, fps)) {
            return null;
        }
        return mode;
    }

    public int toRealFps(int fps, int flags) {
        switch (fps) {
            case -1000:
                return (flags & 2) != 0 ? this.mMinRefreshRate : Math.max(this.mMinRefreshRate, GlobalConfigs.getMinFps());
            case SETTING_MIN_FPS /* -500 */:
                return GlobalConfigs.getUserSettingMinRefreshRate();
            case 500:
                return GlobalConfigs.getUserSettingMaxRefreshRate();
            case 1000:
                return (flags & 2) != 0 ? this.mMaxRefreshRate : Math.max(this.mMaxRefreshRate, GlobalConfigs.PHONE_MAX_PUBLIC_FPS);
            default:
                return fps;
        }
    }

    public boolean setResolution(int width, int height) {
        int curResolution = this.mResolution;
        int resolution = DisplayConfig.toResolution(width, height);
        this.mDresolution = resolution;
        if (curResolution != resolution && isResolutionSupported(resolution)) {
            this.mResolution = resolution;
            requestUpdateActiveConfig(true);
            return true;
        }
        return false;
    }

    public void releaseTouchHandler() {
        if (this.mUserTouchHandle > 0 && !this.mHandler.hasMessages(2)) {
            this.mHandler.sendEmptyMessage(2);
        }
    }

    public void onUserTouchEvent(boolean z, boolean z2) {
        if (!this.mMultiConfig || getMaxRefreshRate() == getMinRefreshRate()) {
            return;
        }
        if (z || isScreenOn()) {
            if (this.mUserTouchHandle > 0) {
                if (GlobalConfigs.enableSfIdle()) {
                    GlobalConfigs.setSfIdleState(false, true);
                }
                this.mHandler.removeMessages(2);
                if (z2) {
                    this.mHandler.sendEmptyMessageDelayed(2, GlobalConfigs.getTouchBoostDuration());
                    return;
                }
                return;
            }
            if (!this.mHandler.hasMessages(1)) {
                if (GlobalConfigs.enableSfIdle()) {
                    GlobalConfigs.setSfIdleState(false, false);
                }
                this.mHandler.sendMessageAtFrontOfQueue(this.mHandler.obtainMessage(1, z2 ? 1 : 0, 0));
            }
        }
    }

    public void onUserSetting() {
        requestResetActiveConfig();
        this.mDataCollector.onUserSetting();
        RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mUserSettingsHandle);
        boolean ignoreInput = GlobalConfigs.isIgnoreInput(this);
        int reqFps = ignoreInput ? GlobalConfigs.getUserSettingMaxRefreshRate() : GlobalConfigs.getUserSettingMinRefreshRate();
        this.mUserSettingsHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.INTERACTION_SCENE, "UserSetting", this.mIdx, 0, reqFps, 0, 0, 0, 0, 0, 0, 0, 2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performUserTouch(boolean acquire, boolean isNeedTimeout) {
        if (!acquire) {
            if (this.mUserTouchHandle > 0) {
                RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mUserTouchHandle);
                this.mUserTouchHandle = -1L;
                return;
            }
            return;
        }
        if (this.mUserTouchHandle <= 0) {
            this.mUserTouchHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(SceneManager.INTERACTION_SCENE, InteractionScene.INPUT_REASON, this.mIdx, 0, getWindowMaxFps(), 0, getWindowConfigBits(), 0, 30, 0, 0, 0, 2);
            this.mHandler.removeMessages(2);
            if (isNeedTimeout) {
                this.mHandler.sendEmptyMessageDelayed(2, GlobalConfigs.getTouchBoostDuration());
            }
        }
    }

    public void requestUpdateActiveConfig() {
        requestUpdateActiveConfig(false);
    }

    public void requestUpdateActiveConfig(boolean immediately) {
        RefreshRateAdjuster.getInstance().requestUpdateActiveConfig(immediately);
    }

    public void requestResetActiveConfig() {
        this.mRequestResetActiveMode = true;
        if (this.mDisplayId == 0) {
            DISPLAY_MANAGER.resetRespectAppRequestedMode();
        }
    }

    private void requestVerifyConfig() {
        requestVerifyConfig(true, false);
    }

    private void requestVerifyConfig(boolean requestVerify, boolean activeRequestChange) {
        if (requestVerify) {
            this.mHandler.removeMessages(0);
            this.mHandler.sendEmptyMessageDelayed(0, 300L);
        } else if (activeRequestChange && !this.mHandler.hasMessages(0)) {
            this.mHandler.sendEmptyMessageDelayed(0, 300L);
        }
    }

    public boolean isSameDisplayModeSpecs(SurfaceControl.DesiredDisplayModeSpecs r, SurfaceControl.DesiredDisplayModeSpecs l) {
        return r.defaultMode == l.defaultMode && r.allowGroupSwitching == l.allowGroupSwitching && r.primaryRanges.equals(l.primaryRanges) && r.appRequestRanges.equals(l.appRequestRanges);
    }

    public void copyDisplayModeSpecs(SurfaceControl.DesiredDisplayModeSpecs from, SurfaceControl.DesiredDisplayModeSpecs to) {
        to.copyFrom(from);
    }

    public boolean buildDisplayModeSpecs(int modeId, int modeSwitchType) {
        int minFps;
        int maxFps;
        DisplayConfig mode = this.mSupportedConfigs.get(modeId);
        int minFps2 = this.mMinRefreshRate;
        int maxFps2 = this.mMaxRefreshRate;
        if (modeSwitchType != 0) {
            minFps = minFps2;
            maxFps = maxFps2;
        } else {
            int minFps3 = mode.fps;
            int maxFps3 = mode.fps;
            minFps = minFps3;
            maxFps = maxFps3;
        }
        SurfaceControl.RefreshRateRange primaryRateRange = new SurfaceControl.RefreshRateRange(minFps, maxFps);
        SurfaceControl.RefreshRateRange appRequestRateRange = new SurfaceControl.RefreshRateRange(minFps, maxFps);
        this.mDisplayModeSpecs.copyFrom(new SurfaceControl.DesiredDisplayModeSpecs(modeId, modeSwitchType == 2, new SurfaceControl.RefreshRateRanges(primaryRateRange, appRequestRateRange), new SurfaceControl.RefreshRateRanges(primaryRateRange, appRequestRateRange), new SurfaceControl.IdleScreenRefreshRateConfig()));
        return !isSameDisplayModeSpecs(this.mDisplayModeSpecs, this.mSetDisplayModeSpecs);
    }

    public void applyDisplayModeSpecs() {
        copyDisplayModeSpecs(this.mDisplayModeSpecs, this.mSetDisplayModeSpecs);
        this.mLastConfigId = this.mActiveConfigId;
        this.mActiveConfigId = this.mSetDisplayModeSpecs.defaultMode;
        SurfaceControl.setDesiredDisplayModeSpecs(this.mDisplayToken, this.mSetDisplayModeSpecs);
    }

    private int getDFps(RefreshRateRequest request, DisplayConfig config) {
        if (config == null || !GlobalConfigs.isDFpsEnable()) {
            return 0;
        }
        int shellDFps = RefreshRateAdjuster.getInstance().getDFpsSetByAdb();
        if (shellDFps > 0) {
            return shellDFps;
        }
        if (request != null) {
            if (request.reqDFps > 0 && config.fps == request.realFps && request.reqDFps < request.realFps) {
                return request.reqDFps;
            }
            if (request.isUseDFps(this) && request.realFps > 0 && config.fps > request.realFps && !GlobalConfigs.isSameFps(config.fps, request.realFps)) {
                return request.realFps;
            }
        }
        return 0;
    }

    private void applyDFps(RefreshRateRequest request, DisplayConfig config) {
        int dFps = getDFps(request, config);
        if (this.mDFps != dFps) {
            SfUtils.setDFps(dFps, getDisplayToken());
            this.mDFps = dFps;
        }
    }

    public void applyPromotionConfig(DisplayConfig config) {
        if (this.mPromotionConfig == null) {
            return;
        }
        if (config != null) {
            boolean enabled = this.mDFps == 0 && this.mMaxVSyncRate % config.fps <= 1 && config.configBits == 0;
            int vsyncRate = 0;
            int vsyncMode = config.id;
            if (enabled) {
                vsyncRate = config.configBits == 0 ? this.mMaxVSyncRate : config.fps;
            } else if (this.mMaxVSyncRate % config.fps <= 1) {
                vsyncRate = config.fps;
            }
            this.mPromotionConfig.setEnabled(enabled & GlobalConfigs.isPromotionEnabled(getIdx()));
            this.mPromotionConfig.setVSyncRate(vsyncRate, vsyncMode);
        }
        if (this.mIdx == 0) {
            int flags = 0;
            if (this.mSM.hasAnimation()) {
                flags = 0 | 1;
            }
            if (GlobalConfigs.isGameMode()) {
                flags |= 2;
            }
            this.mPromotionConfig.setFlags(flags, 3);
            this.mPromotionConfig.setFeatures(GlobalConfigs.getPromotionFeatures());
        }
        this.mPromotionConfig.apply();
    }

    private void writeSysLcmPanelInfo(String data) throws IOException {
        String value = "fps=" + data;
        VLog.d("RefreshRateAdjuster", String.format("writeSysLcmPanelInfo, data = [%s]", data));
        try {
            if (this.mBufWriter == null) {
                this.mBufWriter = new BufferedWriter(new FileWriter("sys/lcm/panel_info"));
            }
            this.mBufWriter.write(value);
            this.mBufWriter.flush();
            this.mPanelInfoData = data;
        } catch (IOException e) {
            VLog.e("RefreshRateAdjuster", "writeSysLcmPanelInfo fail " + e.getMessage());
        }
    }

    private void updateLcmPanelInfo(RefreshRateRequest request) throws IOException {
        if (this.mIdx != 0) {
            return;
        }
        boolean fixRateScene = request != null && request.priority >= 105000;
        String data = String.valueOf(fixRateScene ? "0" : Integer.valueOf(GlobalConfigs.getGameMoreFpsValue()));
        if (TextUtils.equals("0", data) && (TextUtils.isEmpty(this.mPanelInfoData) || TextUtils.equals("0", this.mPanelInfoData))) {
            return;
        }
        writeSysLcmPanelInfo(data);
    }

    /* JADX WARN: Removed duplicated region for block: B:70:0x022b  */
    /* JADX WARN: Removed duplicated region for block: B:76:0x0246  */
    /* JADX WARN: Removed duplicated region for block: B:77:0x0253  */
    /* JADX WARN: Removed duplicated region for block: B:79:0x0257  */
    /* JADX WARN: Removed duplicated region for block: B:81:0x025c  */
    /* JADX WARN: Removed duplicated region for block: B:82:0x0261  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public boolean performSetActiveConfig(int r33, boolean r34) throws java.io.IOException {
        /*
            Method dump skipped, instructions count: 631
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.rms.display.PhysicalDisplay.performSetActiveConfig(int, boolean):boolean");
    }

    private int getVsyncRate(int configFlag) {
        switch (configFlag) {
            case 1:
                return getSfVsyncRate();
            case 2:
                return getHwcVsyncRate();
            case 3:
                return getDisplayRate();
            default:
                return 0;
        }
    }

    public void performVerifyActiveConfig() {
        boolean isCompatible;
        String result;
        if (PhysicalDisplayManager.getInstance().isRespectAppRequestedMode()) {
            return;
        }
        DisplayConfig setConfig = getActiveConfig();
        this.mVerifyConfigFlag = 0;
        int vcFlag = 0;
        int i = 1;
        while (true) {
            if (i > 3) {
                break;
            }
            int vsyncRate = getVsyncRate(i);
            DisplayConfig getConfig = getExactModeByFps(setConfig.resolution, vsyncRate, setConfig.configBits);
            if (getConfig == null || setConfig.isCompatible(getConfig)) {
                i++;
            } else {
                vcFlag = i;
                break;
            }
        }
        if (vcFlag != 0) {
            isCompatible = false;
        } else {
            isCompatible = true;
        }
        int verifyTimes = this.mVerifyConfigTimes;
        this.mVerifyConfigTimes = verifyTimes + 1;
        if (isCompatible) {
            this.mVerifyConfigTimes = 0;
            result = "succeed";
        } else {
            result = "failed";
            if (this.mVerifyConfigTimes <= 64 && isScreenOn()) {
                this.mVerifyConfigFlag = vcFlag;
                requestUpdateActiveConfig(true);
            }
        }
        VLog.d("RefreshRateAdjuster", String.format("verifyActiveConfig(%s)->%s,fps=[set=%d/sf=%d/hwc=%d/display=%d],brightness=%d/%d,gray=%d,touch=%d/%d,mode=%d,state=%s,verifyTimes=%d", this.mName, result, Integer.valueOf(setConfig.fps), Integer.valueOf(isCompatible ? setConfig.fps : getVsyncRate(1)), Integer.valueOf(isCompatible ? setConfig.fps : getVsyncRate(2)), Integer.valueOf(isCompatible ? setConfig.fps : getVsyncRate(3)), Integer.valueOf(getBrightness()), Integer.valueOf(getWindowLowBrightness()), Integer.valueOf(this.mGrayTracker.getWindowGray()), Integer.valueOf(getWindowMinFps()), Integer.valueOf(getWindowMaxFps()), Integer.valueOf(GlobalConfigs.getUserSettingRefreshRateMode()), Display.stateToString(getPowerState()), Integer.valueOf(verifyTimes)));
    }

    public void onHotplug(boolean connected) {
        VLog.d("RefreshRateAdjuster", String.format("onHotplug(%s)->physicalDisplayId=%s", this.mName, Long.valueOf(this.mPhysicalDisplayId)));
        if (this.mPromotionConfig != null) {
            this.mPromotionConfig.onDisplayStateChanged();
            requestUpdateActiveConfig();
        }
    }

    public void onModeChanged(int configId) {
        VLog.d("RefreshRateAdjuster", String.format("onModeChanged(%s)->config=%s", this.mName, this.mSupportedConfigs.get(configId)));
        this.mDataCollector.onModeChanged(configId, this.mSupportedConfigs.get(configId));
        requestVerifyConfig();
    }

    private class MainHandler extends Handler {
        private MainHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    PhysicalDisplay.this.performVerifyActiveConfig();
                    break;
                case 1:
                    boolean isNeedTimeout = msg.arg1 != 0;
                    PhysicalDisplay.this.performUserTouch(true, isNeedTimeout);
                    VivoVsyncRateManager.getInstance().onUserTouchEvent(true);
                    PhysicalDisplay.this.mDataCollector.onUserTouchEvent(true);
                    break;
                case 2:
                    PhysicalDisplay.this.performUserTouch(false, true);
                    VivoVsyncRateManager.getInstance().onUserTouchEvent(false);
                    PhysicalDisplay.this.mDataCollector.onUserTouchEvent(false);
                    break;
            }
        }
    }

    public void dump(PrintWriter pw, String prefix) {
        println(pw, prefix, "Idx:" + this.mIdx);
        println(pw, prefix, "DisplayId:" + this.mDisplayId);
        println(pw, prefix, "PhysicalDisplayId:" + this.mPhysicalDisplayId);
        println(pw, prefix, "MaxVSyncRate:" + this.mMaxVSyncRate);
        pw.println("  isPromotionEnabled:" + GlobalConfigs.isPromotionEnabled(getIdx()));
        println(pw, prefix, "SupportedConfigs:");
        Iterator<DisplayConfig> it = this.mSupportedConfigs.iterator();
        while (it.hasNext()) {
            DisplayConfig mode = it.next();
            println(pw, prefix, "  " + mode.toString());
        }
        println(pw, prefix, "SupportedModes:");
        Iterator<Display.Mode> it2 = this.mSupportedModes.iterator();
        while (it2.hasNext()) {
            Display.Mode mode2 = it2.next();
            println(pw, prefix, "  " + mode2.toString());
        }
        println(pw, prefix, "MemcPassModeConfigs:");
        Iterator<DisplayConfig> it3 = this.mMemcPassModeConfigs.iterator();
        while (it3.hasNext()) {
            DisplayConfig mode3 = it3.next();
            println(pw, prefix, "  " + mode3.toString());
        }
        print(pw, prefix, "SupportedResolutions:[");
        Iterator<Integer> it1 = this.mSupportedResolutions.iterator();
        while (it1.hasNext()) {
            Integer value = it1.next();
            pw.print(String.format("%dx%d", Integer.valueOf(DisplayConfig.toWidth(value.intValue())), Integer.valueOf(DisplayConfig.toHeight(value.intValue()))));
            if (it1.hasNext()) {
                pw.print(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
            }
        }
        pw.println("]");
        if (!this.mSupportedConfigBits.isEmpty()) {
            print(pw, prefix, "SupportedConfigBits:[");
            Iterator<Map.Entry<Integer, Integer>> it22 = this.mSupportedConfigBits.entrySet().iterator();
            while (it22.hasNext()) {
                Map.Entry<Integer, Integer> entry = it22.next();
                pw.print(String.format("0x%x=%d", Integer.valueOf(entry.getKey().intValue()), Integer.valueOf(entry.getValue().intValue())));
                if (it22.hasNext()) {
                    pw.print(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                }
            }
            pw.println("]");
        }
        if (this.mSupportMemcPassMode) {
            print(pw, prefix, "mResIfSupportMemcPassMode:[");
            Iterator<Integer> it32 = this.mResIfSupportMemcPassMode.iterator();
            while (it32.hasNext()) {
                Integer value2 = it32.next();
                pw.print(String.format("%dx%d", Integer.valueOf(DisplayConfig.toWidth(value2.intValue())), Integer.valueOf(DisplayConfig.toHeight(value2.intValue()))));
                if (it32.hasNext()) {
                    pw.print(VivoWmsFoldUiUtil.COMMA_SEPARATOR);
                }
            }
            pw.println("]");
        }
        if (this.mResolution > 0) {
            println(pw, prefix, String.format("Resolution:%dx%d", Integer.valueOf(DisplayConfig.toWidth(this.mResolution)), Integer.valueOf(DisplayConfig.toHeight(this.mResolution))));
        }
        println(pw, prefix, "FrameRateOverrides:" + WindowRequestManager.getInstance().getFrameRateOverrides().toString());
        if (GlobalConfigs.isEnableAdjustFpsByBluetoothPencil()) {
            println(pw, prefix, "BluetoothPencilConnected: " + GlobalConfigs.isBluetoothPencilConnected());
        }
        if (GlobalConfigs.enableSfIdle()) {
            if (GlobalConfigs.enableAdjustFpsTouchIdleState()) {
                println(pw, prefix, "enableAdjustFpsTouchIdleState: 1");
                println(pw, prefix, "IdleRefreshRate: " + GlobalConfigs.sIdleRefreshRate);
            }
            if (GlobalConfigs.enableTouchMinFollowTouchMax()) {
                println(pw, prefix, "enableTouchMinFollowTouchMax: 1");
            }
            println(pw, prefix, "IdleTime: " + GlobalConfigs.sIdleTime);
            println(pw, prefix, "IdleState: " + GlobalConfigs.isSfIdleState());
        }
        println(pw, prefix, "LimitFpsForSmartWindow: " + GlobalConfigs.getLimitFpsForSmartWindow());
        println(pw, prefix, "State:" + Display.stateToString(this.mPowerState));
        println(pw, prefix, "Brightness:" + this.mBrightness);
        if (GlobalConfigs.isUseBrightness()) {
            println(pw, prefix, "WindowLowBrightness:" + getWindowLowBrightness());
            println(pw, prefix, "BrightnessLow:" + isBrightnessLow());
            println(pw, prefix, "UseNightModeFixRate:" + GlobalConfigs.getUseNightModeFixRate());
            println(pw, prefix, "LowBrightnessThdByNightMode:" + GlobalConfigs.getLowBrightnessThdByNightMode());
            println(pw, prefix, "BrightnessThd:" + GlobalConfigs.getBrightnessThd());
            println(pw, prefix, "AdjustWindowMaxFps:" + GlobalConfigs.getAdjustWindowMaxFps());
        }
        if (GRAY_MANAGER.isGrayEnable()) {
            println(pw, prefix, "CurrBrightNit:" + BrightnessUtils.getBriToNit(this.mBrightness));
            println(pw, prefix, "CurrGray:" + this.mGrayTracker.getWindowGray());
            println(pw, prefix, "SampleGrayThreshold:" + this.mGrayTracker.getGrayThreshold());
            println(pw, prefix, "LowGrayBrightnessValue:" + GlobalConfigs.getLowGrayBrightnessValue());
            println(pw, prefix, "HighGrayBrightnessValue:" + GlobalConfigs.getHighGrayBrightnessValue());
        }
        println(pw, prefix, "TouchMaxFollowAnimationFpsResolution:" + GlobalConfigs.getTouchMaxFollowAnimationFpsResolution());
        println(pw, prefix, "TouchMaxFollowAnimationFps:" + GlobalConfigs.getTouchMaxFollowAnimationFps());
        println(pw, prefix, "WindowTouch:" + (!GlobalConfigs.isIgnoreInput(this)));
        println(pw, prefix, "WindowMinFps:" + getWindowMinFps());
        println(pw, prefix, "WindowMaxFps:" + getWindowMaxFps());
        WindowRequestManager.WindowRequest windowRequest = this.mWindowRequest;
        if (windowRequest != null) {
            println(pw, prefix, "WindowRequest:{" + windowRequest.toString() + "}");
        }
        if (this.mPromotionConfig != null) {
            println(pw, prefix, "PromotionConfig:" + this.mPromotionConfig.toString());
        }
        println(pw, prefix, "SfVsyncRate:" + getSfVsyncRate());
        println(pw, prefix, "HwcVsyncRate:" + getHwcVsyncRate());
        println(pw, prefix, "DisplayVsyncRate:" + getDisplayRate());
        println(pw, prefix, "DFPS:" + this.mDFps);
        println(pw, prefix, "DefaultConfig:" + this.mSupportedConfigs.get(this.mDefaultMode));
        println(pw, prefix, "LastConfig:" + this.mSupportedConfigs.get(this.mLastConfigId));
        println(pw, prefix, "DisplayModeSpecs:" + this.mSetDisplayModeSpecs);
        println(pw, prefix, "ActiveConfig:" + this.mSupportedConfigs.get(this.mActiveConfigId));
        RefreshRateRequest activeRequest = this.mActiveRequest;
        if (activeRequest != null) {
            println(pw, prefix, "ActiveRequest:");
            println(pw, prefix, "  " + activeRequest.toString(this, true));
        }
        this.mSM.dumpRequests(pw, this, prefix);
        pw.println();
    }

    private void println(PrintWriter pw, String prefix, String x) {
        if (prefix != null) {
            pw.print(prefix);
        }
        pw.println(x);
    }

    private void print(PrintWriter pw, String prefix, String x) {
        if (prefix != null) {
            pw.print(prefix);
        }
        pw.print(x);
    }
}
