package com.vivo.services.rms.display;

import android.content.Context;
import android.hardware.display.BrightnessInfo;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.SparseArray;
import android.view.Display;
import android.view.DisplayInfo;
import android.view.SurfaceControl;
import com.android.server.display.DisplayControl;
import com.android.server.display.VivoDisplayManagerServiceImpl;
import com.android.server.wm.WindowState;
import com.vivo.common.utils.VLog;
import com.vivo.sensor.implement.SensorConfig;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Iterator;

/* loaded from: classes.dex */
public class PhysicalDisplayManager implements DisplayManager.DisplayListener {
    public static final int CURRENT_MAX_FPS = 1000;
    public static final int CURRENT_MIN_FPS = -1000;
    private static final int MSG_SET_ACTIVE_CONFIG = 0;
    private static final ArrayList<PhysicalDisplay> PHYSICAL_DISPLAY_LIST = new ArrayList<>();
    private static final ArrayMap<IBinder, PhysicalDisplay> PHYSICAL_DISPLAY_MAP = new ArrayMap<>();
    private static final int REQUEST_SET_ACTIVE_CONFIG_MILLIS = 8;
    public static final String TAG = "PhysicalDisplay";
    private SparseArray<CompositeConfig> mCurCompositeConfig;
    private SparseArray<FramePacingConfig> mCurFramePacingConfig;
    private SparseArray<VivoVsyncRateConfig> mCurVivoVsyncRateConfig;
    private int mDFps;
    private DisplayManager mDm;
    private MainHandler mHandler;
    private boolean mHasRespectAppRequest;
    private int mModeSwitchingType;
    private boolean mMultiConfig;
    private boolean mRespectAppRequest;
    private SparseArray<CompositeConfig> mSetCompositeConfig;
    private SparseArray<FramePacingConfig> mSetFramePacingConfig;
    private SparseArray<VivoVsyncRateConfig> mSetVivoVsyncRateConfig;
    private VivoDisplayManagerServiceImpl mVivoDm;

    private static class Instance {
        private static final PhysicalDisplayManager INSTANCE = new PhysicalDisplayManager();

        private Instance() {
        }
    }

    public static PhysicalDisplayManager getInstance() {
        return Instance.INSTANCE;
    }

    private PhysicalDisplayManager() {
        this.mDFps = 0;
        this.mMultiConfig = false;
        this.mRespectAppRequest = false;
        this.mHasRespectAppRequest = false;
        this.mModeSwitchingType = 1;
        this.mSetFramePacingConfig = new SparseArray<>();
        this.mCurFramePacingConfig = new SparseArray<>();
        this.mSetVivoVsyncRateConfig = new SparseArray<>();
        this.mCurVivoVsyncRateConfig = new SparseArray<>();
        this.mSetCompositeConfig = new SparseArray<>();
        this.mCurCompositeConfig = new SparseArray<>();
    }

    public boolean initialize(VivoDisplayManagerServiceImpl vivoDm, Context context, Looper looper) {
        this.mVivoDm = vivoDm;
        this.mDm = (DisplayManager) context.getSystemService(DisplayManager.class);
        this.mHandler = new MainHandler(looper);
        long[] physicalDisplayIds = DisplayControl.getPhysicalDisplayIds();
        if (physicalDisplayIds == null || physicalDisplayIds.length == 0) {
            return false;
        }
        if (physicalDisplayIds.length > 1) {
            long first = physicalDisplayIds[0];
            long primary = SurfaceControl.getPrimaryPhysicalDisplayId();
            if (first != primary) {
                for (int i = 0; i < physicalDisplayIds.length; i++) {
                    if (physicalDisplayIds[i] == primary) {
                        physicalDisplayIds[i] = first;
                    }
                }
                physicalDisplayIds[0] = primary;
            }
        }
        for (int i2 = 0; i2 < physicalDisplayIds.length; i2++) {
            IBinder displayToken = DisplayControl.getPhysicalDisplayToken(physicalDisplayIds[i2]);
            boolean isInternal = SfUtils.isInternal(displayToken);
            VLog.d(TAG, String.format("init PhysicalDisplay=%d isInternal=%s", Long.valueOf(physicalDisplayIds[i2]), Boolean.valueOf(isInternal)));
            if (isInternal) {
                PhysicalDisplay physicalDisplay = new PhysicalDisplay(displayToken, physicalDisplayIds[i2], looper, i2);
                PHYSICAL_DISPLAY_MAP.put(displayToken, physicalDisplay);
                PHYSICAL_DISPLAY_LIST.add(physicalDisplay);
                this.mMultiConfig |= physicalDisplay.isMultiConfig();
            }
        }
        DisplayInfo info = new DisplayInfo();
        Display[] displays = this.mDm.getDisplays("android.hardware.display.category.ALL_INCLUDING_DISABLED");
        for (Display d : displays) {
            int displayId = d.getDisplayId();
            IBinder token = this.mVivoDm.getDisplayToken(displayId);
            PhysicalDisplay physicalDisplay2 = getPhysicalDisplay(token);
            if (physicalDisplay2 != null) {
                d.getDisplayInfo(info);
                physicalDisplay2.setSupportedModes(info.supportedModes);
                physicalDisplay2.setDisplayId(displayId);
                physicalDisplay2.updateBrightnessState(GlobalConfigs.getScreenBrightness(), d.getState());
            }
        }
        if (PHYSICAL_DISPLAY_LIST.size() >= 2) {
            this.mDm.registerDisplayListener(this, this.mHandler, 7L);
        }
        setConfigBitsAllowedBrightness(2, 232);
        setConfigBitsAllowedBrightness(1, 20);
        VLog.d(TAG, String.format("initialize physicalDisplayIds.length=%d displays.length=%d PHYSICAL_DISPLAY_LIST.size()=%d", Integer.valueOf(physicalDisplayIds.length), Integer.valueOf(displays.length), Integer.valueOf(PHYSICAL_DISPLAY_LIST.size())));
        return true;
    }

    public void setModeSwitchingType(int newType) {
        if (this.mModeSwitchingType != newType) {
            this.mModeSwitchingType = newType;
            VLog.d(TAG, "setModeSwitchingType = " + newType);
            requestUpdateActiveConfig(true);
        }
    }

    public void setAlwaysRespectAppRequestedMode(boolean enabled) {
        if (this.mRespectAppRequest != enabled) {
            GlobalConfigs.setFeatureSupported(!enabled);
            this.mRespectAppRequest = enabled;
            if (enabled) {
                this.mHasRespectAppRequest = true;
            }
            this.mHandler.removeMessages(0);
            VLog.d(TAG, "setAlwaysRespectAppRequestedMode = " + enabled);
        }
    }

    public void resetRespectAppRequestedMode() {
        VLog.d(TAG, "setAlwaysRespectAppRequestedMode = " + this.mRespectAppRequest);
        this.mHasRespectAppRequest = this.mRespectAppRequest;
    }

    public int getModeSwitchingType() {
        return this.mModeSwitchingType;
    }

    public boolean isRespectAppRequestedMode() {
        return this.mHasRespectAppRequest;
    }

    public PhysicalDisplay getPhysicalDisplayByIdx(int idx) {
        if (idx == -1) {
            return getDefaultDisplay();
        }
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            if (display.getIdx() == idx) {
                return display;
            }
        }
        return getDefaultDisplay();
    }

    public PhysicalDisplay getPhysicalDisplay(long physicalDisplayId) {
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            if (display.getPhysicalDisplayId() == physicalDisplayId) {
                return display;
            }
        }
        return null;
    }

    public PhysicalDisplay getPhysicalDisplay(int displayId) {
        if (displayId == -1) {
            return null;
        }
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            if (display.getDisplayId() == displayId) {
                return display;
            }
        }
        return null;
    }

    public boolean isPhysicalDisplay(long physicalDisplayId) {
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            if (display.getPhysicalDisplayId() == physicalDisplayId) {
                return true;
            }
        }
        return false;
    }

    public boolean isPhysicalDisplay(int displayId) {
        IBinder token = getDisplayToken(displayId);
        return token != null;
    }

    public PhysicalDisplay getPhysicalDisplay(IBinder token) {
        return PHYSICAL_DISPLAY_MAP.get(token);
    }

    public ArrayList<PhysicalDisplay> getPhysicalDisplays() {
        return PHYSICAL_DISPLAY_LIST;
    }

    public ArrayList<Display.Mode> getSupportedModes(int displayId) {
        PhysicalDisplay display = getPhysicalDisplay(displayId);
        if (display != null) {
            return display.getSupportedModes();
        }
        return null;
    }

    public IBinder getDisplayToken(int displayId) {
        if (displayId == -1) {
            return null;
        }
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            if (display.getDisplayId() == displayId) {
                return display.getDisplayToken();
            }
        }
        return null;
    }

    public PhysicalDisplay getDefaultDisplay() {
        PhysicalDisplay display = getPhysicalDisplay(0);
        return display != null ? display : getMainPhysicalDisplay();
    }

    public PhysicalDisplay getMainPhysicalDisplay() {
        return PHYSICAL_DISPLAY_LIST.get(0);
    }

    public boolean isMultiConfig() {
        return this.mMultiConfig;
    }

    public boolean rejectDisplayMode(SurfaceControl.DisplayMode mode) {
        return GlobalConfigs.IS_SUPPORTED && mode.group > 0 && (mode.group >> 8) != 0;
    }

    public void requesRescheduleUpdate() {
        if (!GlobalConfigs.isFeatureSupported()) {
            return;
        }
        boolean hasRequest = this.mHandler.hasMessages(0);
        if (hasRequest) {
            this.mHandler.removeMessages(0);
            this.mHandler.sendEmptyMessageDelayed(0, 8L);
        }
    }

    public void requestUpdateActiveConfig(boolean immediately) {
        if (!GlobalConfigs.isFeatureSupported()) {
            return;
        }
        boolean hasRequest = this.mHandler.hasMessages(0);
        if (immediately) {
            if (hasRequest) {
                this.mHandler.removeMessages(0);
            }
            this.mHandler.sendEmptyMessage(0);
        } else if (!hasRequest) {
            this.mHandler.sendEmptyMessageDelayed(0, 8L);
        }
    }

    public void requestUpdateActiveConfig() {
        requestUpdateActiveConfig(false);
    }

    public void updateBrightnessState(int displayId, int screenBrightness, int screenState) {
        PhysicalDisplay display = getPhysicalDisplay(displayId);
        if (display != null) {
            display.updateBrightnessState(screenBrightness, screenState);
        }
    }

    public void setResolution(int width, int height) {
        PhysicalDisplay display = getDefaultDisplay();
        if (display != null) {
            display.setResolution(width, height);
        }
    }

    public void setConfigBitsAllowedBrightness(int configBits, int brightness) {
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            display.setConfigBitsAllowedBrightness(configBits, brightness);
        }
    }

    public void setFocusWindow(WindowState focusWindow) {
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            display.setFocusWindow(focusWindow);
        }
    }

    private void addDisplay(int displayId) {
        IBinder token = this.mVivoDm.getDisplayToken(displayId);
        PhysicalDisplay display = getPhysicalDisplay(token);
        Display d = this.mDm.getDisplay(displayId);
        if (display != null && d != null) {
            VLog.d(TAG, "addDisplay from " + display.getDisplayId() + " to " + displayId);
            display.setDisplayId(displayId);
            display.updateBrightnessState(GlobalConfigs.getScreenBrightness(), d.getState());
            if (!display.hasSupportedModes()) {
                DisplayInfo info = new DisplayInfo();
                d.getDisplayInfo(info);
                display.setSupportedModes(info.supportedModes);
                VLog.d(TAG, String.format("init supported modes physicalDisplayId=%d display=%d", Long.valueOf(display.getPhysicalDisplayId()), Integer.valueOf(displayId)));
            }
        }
    }

    private void updateDisplay(int displayId) {
        PhysicalDisplay oldDisplay = getPhysicalDisplay(displayId);
        if (oldDisplay != null) {
            IBinder token = this.mVivoDm.getDisplayToken(displayId);
            PhysicalDisplay nowDisplay = getPhysicalDisplay(token);
            if (nowDisplay != null && oldDisplay != nowDisplay) {
                VLog.d(TAG, "updateDisplay from " + nowDisplay.getDisplayId() + " to " + displayId);
                nowDisplay.setDisplayId(displayId);
                oldDisplay.setDisplayId(-1);
                oldDisplay.requestUpdateActiveConfig();
                oldDisplay.updateBrightnessState(0, 1);
                Display d = this.mDm.getDisplay(displayId);
                BrightnessInfo info = d.getBrightnessInfo();
                int screenBrightness = SensorConfig.algoFloatMap255(SensorConfig.lcm2Algo(SensorConfig.algo2Lcm4Light(info.adjustedBrightness)));
                if (screenBrightness < 0) {
                    screenBrightness = 0;
                }
                nowDisplay.updateBrightnessState(screenBrightness, d.getState());
            }
        }
    }

    private void removeDisplay(int displayId) {
        PhysicalDisplay display = getPhysicalDisplay(displayId);
        if (display != null) {
            VLog.d(TAG, "removeDisplay " + displayId);
            display.setDisplayId(-1);
            display.updateBrightnessState(0, 1);
        }
    }

    @Override // android.hardware.display.DisplayManager.DisplayListener
    public void onDisplayAdded(int displayId) {
        addDisplay(displayId);
    }

    @Override // android.hardware.display.DisplayManager.DisplayListener
    public void onDisplayRemoved(int displayId) {
        removeDisplay(displayId);
    }

    @Override // android.hardware.display.DisplayManager.DisplayListener
    public void onDisplayChanged(int displayId) {
        updateDisplay(displayId);
    }

    public void onUserTouchEvent(int displayId, boolean ignorePowerState, boolean isNeedTimeout) {
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            if (displayId == -1 || display.getDisplayId() == displayId) {
                display.onUserTouchEvent(ignorePowerState, isNeedTimeout);
            }
        }
    }

    public void releaseTouchHandler(int displayId) {
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            if (displayId == -1 || display.getDisplayId() == displayId) {
                display.releaseTouchHandler();
            }
        }
    }

    public void updateUserSetting() {
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            display.onUserSetting();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performSetActiveConfig(int modeSwitchType, boolean respectAppRequest) throws IOException {
        Iterator<PhysicalDisplay> it = PHYSICAL_DISPLAY_LIST.iterator();
        while (it.hasNext()) {
            PhysicalDisplay display = it.next();
            display.performSetActiveConfig(modeSwitchType, respectAppRequest);
        }
        GlobalConfigs.updateBbkLogStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performSetAppFramePacing(boolean respectAppRequest) {
        PhysicalDisplay display;
        if (respectAppRequest || (display = getPhysicalDisplay(0)) == null) {
            return;
        }
        synchronized (this.mSetFramePacingConfig) {
            this.mCurFramePacingConfig.clear();
            RefreshRateAdjuster.getInstance().getSceneManager().updateFramePacingConfigs(display, this.mCurFramePacingConfig);
            if (GlobalConfigs.isSameSparseArray(this.mSetFramePacingConfig, this.mCurFramePacingConfig)) {
                return;
            }
            for (int i = 0; i < this.mCurFramePacingConfig.size(); i++) {
                int pid = this.mCurFramePacingConfig.keyAt(i);
                FramePacingConfig curConfig = this.mCurFramePacingConfig.valueAt(i);
                FramePacingConfig oldConfig = this.mSetFramePacingConfig.get(pid);
                if (oldConfig == null || !oldConfig.equals(curConfig)) {
                    curConfig.apply();
                }
                if (oldConfig != null) {
                    this.mSetFramePacingConfig.remove(pid);
                }
            }
            for (int i2 = 0; i2 < this.mSetFramePacingConfig.size(); i2++) {
                this.mSetFramePacingConfig.valueAt(i2).remove();
            }
            this.mSetFramePacingConfig.clear();
            for (int i3 = 0; i3 < this.mCurFramePacingConfig.size(); i3++) {
                this.mSetFramePacingConfig.put(this.mCurFramePacingConfig.keyAt(i3), this.mCurFramePacingConfig.valueAt(i3));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performSetAppVivoVsyncRate(boolean respectAppRequest) {
        PhysicalDisplay display;
        if (respectAppRequest || (display = getPhysicalDisplay(0)) == null) {
            return;
        }
        synchronized (this.mSetVivoVsyncRateConfig) {
            this.mCurVivoVsyncRateConfig.clear();
            RefreshRateAdjuster.getInstance().getSceneManager().updateVsyncRateConfigs(display, this.mCurVivoVsyncRateConfig);
            if (GlobalConfigs.isSameSparseArray(this.mSetVivoVsyncRateConfig, this.mCurVivoVsyncRateConfig)) {
                return;
            }
            for (int i = 0; i < this.mCurVivoVsyncRateConfig.size(); i++) {
                int pid = this.mCurVivoVsyncRateConfig.keyAt(i);
                VivoVsyncRateConfig curConfig = this.mCurVivoVsyncRateConfig.valueAt(i);
                VivoVsyncRateConfig oldConfig = this.mSetVivoVsyncRateConfig.get(pid);
                if (oldConfig == null || !oldConfig.equals(curConfig)) {
                    curConfig.apply();
                }
                if (oldConfig != null) {
                    this.mSetVivoVsyncRateConfig.remove(pid);
                }
            }
            for (int i2 = 0; i2 < this.mSetVivoVsyncRateConfig.size(); i2++) {
                this.mSetVivoVsyncRateConfig.valueAt(i2).remove();
            }
            this.mSetVivoVsyncRateConfig.clear();
            for (int i3 = 0; i3 < this.mCurVivoVsyncRateConfig.size(); i3++) {
                this.mSetVivoVsyncRateConfig.put(this.mCurVivoVsyncRateConfig.keyAt(i3), this.mCurVivoVsyncRateConfig.valueAt(i3));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void performSetCompositeConfig() {
        PhysicalDisplay display = getPhysicalDisplay(0);
        if (display == null) {
            return;
        }
        synchronized (this.mSetCompositeConfig) {
            this.mCurCompositeConfig.clear();
            RefreshRateAdjuster.getInstance().getSceneManager().updateCompositeConfigs(display, this.mCurCompositeConfig);
            if (GlobalConfigs.isSameSparseArray(this.mSetCompositeConfig, this.mCurCompositeConfig)) {
                return;
            }
            for (int i = 0; i < this.mCurCompositeConfig.size(); i++) {
                int id = this.mCurCompositeConfig.keyAt(i);
                CompositeConfig curConfig = this.mCurCompositeConfig.valueAt(i);
                CompositeConfig oldConfig = this.mSetCompositeConfig.get(id);
                if (oldConfig == null || !oldConfig.equals(curConfig)) {
                    curConfig.apply();
                }
                if (oldConfig != null) {
                    this.mSetCompositeConfig.remove(id);
                }
            }
            for (int i2 = 0; i2 < this.mSetCompositeConfig.size(); i2++) {
                this.mSetCompositeConfig.valueAt(i2).remove();
            }
            this.mSetCompositeConfig.clear();
            for (int i3 = 0; i3 < this.mCurCompositeConfig.size(); i3++) {
                this.mSetCompositeConfig.put(this.mCurCompositeConfig.keyAt(i3), this.mCurCompositeConfig.valueAt(i3));
            }
        }
    }

    public VivoDisplayManagerServiceImpl getVivoDm() {
        return this.mVivoDm;
    }

    private class MainHandler extends Handler {
        private MainHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) throws IOException {
            if (!GlobalConfigs.isFeatureSupported()) {
            }
            switch (msg.what) {
                case 0:
                    PhysicalDisplayManager.this.performSetActiveConfig(PhysicalDisplayManager.this.getModeSwitchingType(), PhysicalDisplayManager.this.isRespectAppRequestedMode());
                    PhysicalDisplayManager.this.performSetAppFramePacing(PhysicalDisplayManager.this.isRespectAppRequestedMode());
                    PhysicalDisplayManager.this.performSetAppVivoVsyncRate(PhysicalDisplayManager.this.isRespectAppRequestedMode());
                    PhysicalDisplayManager.this.performSetCompositeConfig();
                    break;
            }
        }
    }

    public void dump(PrintWriter pw) {
        long[] physicalDisplayIds = DisplayControl.getPhysicalDisplayIds();
        pw.println("physicalDisplayIds:" + physicalDisplayIds.length);
        pw.println("physicalDisplayIds[0]:" + physicalDisplayIds[0]);
        pw.println("GlobalConfigs:");
        pw.println("  ModeSwitchingType:" + this.mModeSwitchingType);
        pw.println("  RespectAppRequested:" + this.mRespectAppRequest);
        pw.println("  HasRespectAppRequested:" + this.mHasRespectAppRequest);
        pw.println("  UserSettingMode:" + GlobalConfigs.getUserSettingRefreshRateMode());
        pw.println("  MaxPublicFps:" + GlobalConfigs.PHONE_MAX_PUBLIC_FPS);
        pw.println("  isOledPanel:" + GlobalConfigs.IS_OLED_PANEL);
        pw.println("  UseBrightness:" + GlobalConfigs.isUseBrightness());
        if (GlobalConfigs.isUseBrightness()) {
            pw.println("  LowBrightnessValue:" + GlobalConfigs.getLowBrightnessValue());
        }
        pw.println("  NightMode:" + GlobalConfigs.isNightMode());
        if (GlobalConfigs.adjustFpsByNightModeEnable()) {
            pw.println("  adjustFpsByNightModeEnable:" + GlobalConfigs.adjustFpsByNightModeEnable());
        }
        pw.println("  LowPowerMode:" + GlobalConfigs.isLowPowerMode());
        pw.println("  AnimationRefreshRate:" + GlobalConfigs.getAnimationRefreshRate());
        pw.println("  AppRequestRefreshRateLimited:" + GlobalConfigs.isAppRequestRefreshRateLimited());
        pw.println("  isPromotionSupported:" + GlobalConfigs.isPromotionSupported());
        pw.println("  DisableConfigBits:" + GlobalConfigs.DISABLE_CONFIG_BITS);
        pw.println("  DFpsEnable:" + GlobalConfigs.isDFpsEnable());
        pw.println("  DFPS:" + this.mDFps);
        pw.println("  MinFps:" + GlobalConfigs.getMinFps());
        pw.println("  MinDFps:" + GlobalConfigs.getMinDFps());
        pw.println("  isGameMode:" + GlobalConfigs.isGameMode());
        pw.println("  isWirelessCharged:" + GlobalConfigs.isWirelessCharged());
        if (!TextUtils.isEmpty(GlobalConfigs.PROMOTION_DISABLE_DEFAULT_STATE)) {
            pw.println("  PromotionDisablestate:" + GlobalConfigs.getPromotionDisableState());
            pw.println("  PromotionDisableDefaultState:" + GlobalConfigs.PROMOTION_DISABLE_DEFAULT_STATE);
        }
        if (GlobalConfigs.IS_SUPPORT_DC18_PULSE) {
            pw.println("  isEnableDC1P:" + GlobalConfigs.isEnableDC1P());
        }
        pw.println("  isStylusInput:" + RefreshRateAdjuster.getInstance().isStylusInput());
        pw.println();
        for (int i = PHYSICAL_DISPLAY_LIST.size() - 1; i >= 0; i--) {
            pw.println(String.format("PhysicalDisplay {%s}", PHYSICAL_DISPLAY_LIST.get(i).getName()));
            PHYSICAL_DISPLAY_LIST.get(i).dump(pw, "  ");
        }
        synchronized (this.mSetFramePacingConfig) {
            if (this.mSetFramePacingConfig.size() > 0) {
                pw.println("Frame Pacing Config: ");
                for (int i2 = 0; i2 < this.mSetFramePacingConfig.size(); i2++) {
                    pw.println("  " + this.mSetFramePacingConfig.valueAt(i2).toString());
                }
            }
        }
        synchronized (this.mSetVivoVsyncRateConfig) {
            if (this.mSetVivoVsyncRateConfig.size() > 0) {
                pw.println("Vivo VsyncRate Config: ");
                for (int i3 = 0; i3 < this.mSetVivoVsyncRateConfig.size(); i3++) {
                    pw.println("  " + this.mSetVivoVsyncRateConfig.valueAt(i3).toString());
                }
            }
        }
        synchronized (this.mSetCompositeConfig) {
            if (this.mSetCompositeConfig.size() > 0) {
                pw.println("Composite Display Config: ");
                for (int i4 = 0; i4 < this.mSetCompositeConfig.size(); i4++) {
                    pw.println(" " + this.mSetCompositeConfig.valueAt(i4).toString());
                }
            }
        }
    }
}
