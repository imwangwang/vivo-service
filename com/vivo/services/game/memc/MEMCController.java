package com.vivo.services.game.memc;

import android.app.IApplicationThread;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.ArraySet;
import android.util.SparseArray;
import android.view.Display;
import android.view.KeyEvent;
import com.android.server.audio.VivoAudioServiceImpl;
import com.android.server.net.watchlist.vivonetevolve.VivoNetEvolve;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.VivoCloudData;
import com.vivo.rms.common.RefreshRateRequester;
import com.vivo.services.autorecover.HomeKeyTracker;
import com.vivo.services.game.CommonConfig;
import com.vivo.services.game.GameManagerService;
import com.vivo.services.game.TemperatureHelper;
import com.vivo.services.game.sr.VSRController;
import com.vivo.services.rms.ProcessInfo;
import com.vivo.services.rms.appmng.AppManager;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.SceneManager;
import com.vivo.services.vboost.VBoostConstants;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class MEMCController implements TemperatureHelper.TemperatureListener {
    private static final String ENABLE_GAME_MEMC_GLES = "sys.game.memc.gles.enable";
    private static final String ENABLE_GAME_MEMC_VIVO = "sys.game.memc.vivo.enable";
    private static final String ENABLE_GAME_MEMC_VULKAN = "sys.game.memc.vulkan.enable";
    private static final int GAME_MEMC_TYPE = 258;
    private static final String GPU_MEMC_FRAME_RATE = "gpu_memc_frame_rate";
    private static final String GPU_MEMC_SWITCH_TO_IC_MEMC = "gpu_memc_switch_to_ic_memc";
    public static final String KEY_GPU_MEMC_DYNAMIC_WHITELIST_APPS = "gpu_memc_dynamic_whitelist_apps";
    public static final String KEY_GPU_MEMC_GLES_DYNAMIC_WHITELIST_APPS = "gpu_memc_gles_dynamic_whitelist_apps";
    public static final String KEY_GPU_MEMC_GLES_WHITELIST_APPS = "gpu_memc_gles_whitelist_apps";
    public static final String KEY_GPU_MEMC_TIPS_WHITELIST_APPS = "gpu_memc_tips_whitelist_apps";
    public static final String KEY_GPU_MEMC_VULKAN_DYNAMIC_WHITELIST_APPS = "gpu_memc_vulkan_dynamic_whitelist_apps";
    public static final String KEY_GPU_MEMC_VULKAN_WHITELIST_APPS = "gpu_memc_vulkan_whitelist_apps";
    public static final String KEY_GPU_MEMC_WHITELIST_APPS = "gpu_memc_whitelist_apps";
    public static final String KEY_MEMC_FRAME_RATE = "MEMCFrameRate";
    public static final String KEY_MEMC_POLICY_TO_APP = "MEMCPolicyToApp";
    public static final String KEY_MEMC_REFRESH_RATE = "MEMCRefreshRate";
    public static final String KEY_REFRESH_RATE = "refreshRate";
    public static final String KEY_SCREEN_RECORD = "screenRecord";
    public static final String KEY_SECURE = "secure";
    public static final String KEY_TARGET_FPS = "targetFps";
    public static final int MEMC_POLICY_NO_MEMC = 0;
    public static final int MEMC_POLICY_OPTIMIZE_POWER = 2;
    public static final int MEMC_POLICY_OPTIMIZE_POWER_AND_SUPER_SR = 23;
    public static final int MEMC_POLICY_PROMOTE_FRAME_RATE = 1;
    public static final int MEMC_POLICY_PROMOTE_FRAME_RATE_AND_SUPER_SR = 13;
    public static final int MEMC_POLICY_SUPER_SR = 3;
    private static final String NOVA_MEMC_STATUS = "nova_memc_status";
    public static final boolean SUPPORT_MEMC_VIVO;
    private static final String TAG = "MEMCController";
    public static final int TYPE_MEMC_GLES = 1;
    public static final int TYPE_MEMC_VULKAN = 2;
    private final Context mContext;
    private final H mH;
    private final GameManagerService mService;
    public static final boolean SUPPORT_MEMC_GLES = MEMCPackageConfig.supportMEMCGles();
    public static final boolean SUPPORT_MEMC_VULKAN = MEMCPackageConfig.supportMEMCVulkan();
    private final int[] mValues = new int[5];
    private final int[] mValuesForSR = new int[5];
    private final ArraySet<String> mMEMCGlesWhitelistApp = new ArraySet<>();
    private int mMEMCGlesRunning = 0;
    private final ArraySet<String> mMEMCVulkanWhitelistApp = new ArraySet<>();
    private int mMEMCVulkanRunning = 0;
    private String mCurMEMCPackage = null;
    private int mCurMEMCUserId = -1;
    private int mCurMEMCPid = -1;
    private int mCurMEMCUid = -1;
    private String mLastMEMCPackage = null;
    private int mLastMEMCUserId = -1;
    private int mLastMEMCPid = -1;
    private int mLastMEMCUid = -1;
    private String mMEMCFrameRateInfo = null;
    private String mSwitchToICMEMCInfo = null;
    private final Map<String, Integer> mSdkGameTargetFps = new HashMap();
    private final Map<String, Integer> mRecognizeGameTargetFps = new HashMap();
    private final SparseArray<Integer> mOverrideFrameRatesForUids = new SparseArray<>();
    private final SparseArray<ProcessErrorRecord> mErrorRecords = new SparseArray<>();
    private final HashSet<Integer> mSupportedRefreshRates = new HashSet<>();
    private int mMaxSupportedRefreshRate = 60;
    private int mMEMCPolicy = 0;
    private int mMEMCPolicyForSR = 0;
    private int mMEMCPolicyToApp = 0;
    private int mMEMCPolicyForIC = 0;
    private int mCurrentMEMCPolicy = 0;
    private int mMEMCFrameRate = -1;
    private int mMEMCRefreshRate = -1;
    private long mHandle = -1;
    private double mCurTemperature = 0.0d;
    private boolean mDisableSdkGameTargetFps = false;
    private int mPromotionFps = 0;
    private boolean mNoError = false;
    private boolean mForceSwitchToICMEMC = false;
    private boolean mOverheatForICMEMC = false;
    private boolean mDebugSaveMEMCBigData = false;
    private boolean mGoingHome = false;

    static {
        SUPPORT_MEMC_VIVO = SUPPORT_MEMC_GLES || SUPPORT_MEMC_VULKAN;
        enableOrDisableGameMEMCGles(SUPPORT_MEMC_GLES);
        enableOrDisableGameMEMCVulkan(SUPPORT_MEMC_VULKAN);
        enableOrDisableGameMEMCVivo(SUPPORT_MEMC_VIVO);
    }

    public MEMCController(GameManagerService service, Context context, Looper looper) {
        this.mService = service;
        this.mContext = context;
        this.mH = new H(looper);
        initSupportedRefreshRates();
    }

    private void initSupportedRefreshRates() {
        DisplayManager displayManager;
        Display.Mode[] modes;
        int refreshRate;
        if (SUPPORT_MEMC_VIVO && (displayManager = (DisplayManager) this.mContext.getSystemService(DisplayManager.class)) != null) {
            Display defaultDisplay = displayManager.getDisplay(0);
            if (defaultDisplay == null || (modes = defaultDisplay.getSupportedModes()) == null || modes.length == 0) {
                return;
            }
            for (Display.Mode mode : modes) {
                if (mode != null && (refreshRate = Math.round(mode.getRefreshRate())) > 0 && refreshRate <= 144) {
                    synchronized (this.mSupportedRefreshRates) {
                        this.mSupportedRefreshRates.add(Integer.valueOf(refreshRate));
                    }
                    if (refreshRate > this.mMaxSupportedRefreshRate) {
                        this.mMaxSupportedRefreshRate = refreshRate;
                    }
                }
            }
        }
    }

    private boolean isSupportedRefreshRate(int refreshRate) {
        boolean zContains;
        synchronized (this.mSupportedRefreshRates) {
            zContains = this.mSupportedRefreshRates.contains(Integer.valueOf(refreshRate));
        }
        return zContains;
    }

    public void systemReady() {
        if (SUPPORT_MEMC_VIVO) {
            Settings.Global.putString(this.mContext.getContentResolver(), GPU_MEMC_FRAME_RATE, null);
            Settings.Global.putString(this.mContext.getContentResolver(), GPU_MEMC_SWITCH_TO_IC_MEMC, null);
            MEMCPackageConfig.systemReady(this.mContext);
        }
    }

    private static void enableOrDisableGameMEMCGles(boolean enable) {
        try {
            SystemProperties.set(ENABLE_GAME_MEMC_GLES, enable ? "1" : "0");
        } catch (Exception e) {
        }
    }

    private static void enableOrDisableGameMEMCVulkan(boolean enable) {
        try {
            SystemProperties.set(ENABLE_GAME_MEMC_VULKAN, enable ? "1" : "0");
        } catch (Exception e) {
        }
    }

    private static void enableOrDisableGameMEMCVivo(boolean enable) {
        try {
            SystemProperties.set(ENABLE_GAME_MEMC_VIVO, enable ? "1" : "0");
        } catch (Exception e) {
        }
    }

    public void updateMEMCGlesWhitelistApp(Collection<String> c) {
        synchronized (this.mMEMCGlesWhitelistApp) {
            this.mMEMCGlesWhitelistApp.clear();
            if (c != null) {
                this.mMEMCGlesWhitelistApp.addAll(c);
            }
            MEMCPackageConfig.writeWhitelistAppsToSettings(this.mContext, KEY_GPU_MEMC_GLES_DYNAMIC_WHITELIST_APPS, this.mMEMCGlesWhitelistApp);
        }
        updateMEMCWhitelistApp();
    }

    public boolean isMEMCGlesWhitelistApp(String pkgName) {
        boolean zContains;
        if (!SUPPORT_MEMC_GLES || TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (this.mMEMCGlesWhitelistApp) {
            zContains = this.mMEMCGlesWhitelistApp.contains(pkgName);
        }
        return zContains;
    }

    public void updateMEMCVulkanWhitelistApp(Collection<String> c) {
        synchronized (this.mMEMCVulkanWhitelistApp) {
            this.mMEMCVulkanWhitelistApp.clear();
            if (c != null) {
                this.mMEMCVulkanWhitelistApp.addAll(c);
            }
            MEMCPackageConfig.writeWhitelistAppsToSettings(this.mContext, KEY_GPU_MEMC_VULKAN_DYNAMIC_WHITELIST_APPS, this.mMEMCVulkanWhitelistApp);
        }
        updateMEMCWhitelistApp();
    }

    public boolean isMEMCVulkanWhitelistApp(String pkgName) {
        boolean zContains;
        if (!SUPPORT_MEMC_VULKAN || TextUtils.isEmpty(pkgName)) {
            return false;
        }
        synchronized (this.mMEMCVulkanWhitelistApp) {
            zContains = this.mMEMCVulkanWhitelistApp.contains(pkgName);
        }
        return zContains;
    }

    private void updateMEMCWhitelistApp() {
        HashSet<String> packages = new HashSet<>();
        synchronized (this.mMEMCGlesWhitelistApp) {
            packages.addAll(this.mMEMCGlesWhitelistApp);
        }
        synchronized (this.mMEMCVulkanWhitelistApp) {
            packages.addAll(this.mMEMCVulkanWhitelistApp);
        }
        MEMCPackageConfig.writeWhitelistAppsToSettings(this.mContext, KEY_GPU_MEMC_DYNAMIC_WHITELIST_APPS, packages);
    }

    public int setDisplayEnhanceConfigureVGpu(int type, final int[] values, int count) {
        VSlog.i(TAG, "setDisplayEnhanceConfigureVGpu: type=" + type + ", values=" + valuesToString(values) + ", count=" + count);
        if (checkParams(type, values, count)) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.game.memc.MEMCController$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$setDisplayEnhanceConfigureVGpu$0(values);
                }
            });
            return 0;
        }
        return 0;
    }

    private static boolean checkParams(int type, int[] values, int count) {
        if (!SUPPORT_MEMC_VIVO || type != 258 || values == null || values.length < 6 || values[0] < 0) {
            return false;
        }
        return values[5] == 0 || values[5] == 1;
    }

    private static String valuesToString(int[] values) {
        if (values == null || values.length == 0) {
            return null;
        }
        String str = "";
        for (int index = 0; index < values.length; index++) {
            if (index > 0) {
                str = str + VivoWmsFoldUiUtil.COLON_SEPARATOR;
            }
            str = str + values[index];
        }
        return str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: updateMEMCValuesFromGameWatch, reason: merged with bridge method [inline-methods] */
    public void lambda$setDisplayEnhanceConfigureVGpu$0(int[] values) throws Throwable {
        boolean removedFromDatabase = false;
        System.arraycopy(values, 0, values[5] == 0 ? this.mValues : this.mValuesForSR, 0, 5);
        this.mMEMCPolicy = 0;
        this.mMEMCPolicyForSR = 0;
        this.mForceSwitchToICMEMC = false;
        boolean checkIfForceSwitchToICMEMC = false;
        int pid = -1;
        int enabled = this.mValues[0];
        if (enabled == 1 && this.mValues[1] == 3) {
            this.mMEMCPolicy = this.mValues[4] == 60 ? 2 : 1;
            if (this.mMEMCPolicy == 1) {
                checkIfForceSwitchToICMEMC = true;
                pid = this.mValues[2];
            }
        }
        int enabledForSR = this.mValuesForSR[0];
        if (enabledForSR == 1 && this.mValuesForSR[1] == 3) {
            this.mMEMCPolicyForSR = 3;
            checkIfForceSwitchToICMEMC = true;
            pid = this.mValuesForSR[2];
        }
        if (checkIfForceSwitchToICMEMC && pid > 0) {
            String packageName = GameManagerService.getPackageForPid(pid);
            if (!TextUtils.isEmpty(packageName)) {
                if ((MEMCPackageConfig.supportMEMCGlesForCurrentModel(packageName) && !isMEMCGlesWhitelistApp(packageName)) || (MEMCPackageConfig.supportMEMCVulkanForCurrentModel(packageName) && !isMEMCVulkanWhitelistApp(packageName))) {
                    removedFromDatabase = true;
                }
                if (removedFromDatabase) {
                    this.mForceSwitchToICMEMC = true;
                }
            }
        }
        resetSwitchToICMEMCInfo();
        VSlog.i(TAG, "updateMEMCValuesFromGameWatch: mValues=" + valuesToString(this.mValues) + ", mValuesForSR=" + valuesToString(this.mValuesForSR));
        updateGameMEMCState(enabledForSR > 0 ? enabledForSR : enabled);
        lambda$reportRecognizeTargetFps$4();
        if (enabled == 1 || enabledForSR == 1) {
            this.mService.updateRiskMonitorResultAsync();
            TemperatureHelper.getInstance().registerTemperatureListener(this);
        } else {
            TemperatureHelper.getInstance().unregisterTemperatureListener(this);
        }
    }

    private boolean updateGameMEMCState(int value) {
        boolean enable = value > 0;
        String topFullScreenApp = this.mService.mTopFullScreenApp;
        int topFullscreenAppUserId = this.mService.mTopFullscreenAppUserId;
        if (enable) {
            if (isMEMCGlesWhitelistApp(topFullScreenApp)) {
                if (this.mMEMCGlesRunning != value) {
                    this.mMEMCGlesRunning = value;
                    enableGameMEMC(true, 1, value);
                    VSlog.i(TAG, String.format("updateGameMEMCState: topApp=[%s, %d], MEMC Gles enabled[%d].", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId), Integer.valueOf(value)));
                    return true;
                }
            } else if (isMEMCVulkanWhitelistApp(topFullScreenApp) && this.mMEMCVulkanRunning != value) {
                this.mMEMCVulkanRunning = value;
                enableGameMEMC(true, 2, value);
                VSlog.i(TAG, String.format("updateGameMEMCState: topApp=[%s, %d], MEMC Vulkan enabled[%d].", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId), Integer.valueOf(value)));
                return true;
            }
        } else {
            if (this.mMEMCGlesRunning != 0) {
                this.mMEMCGlesRunning = 0;
                enableGameMEMC(false, 1, 0);
                VSlog.i(TAG, String.format("updateGameMEMCState: topApp=[%s, %d], MEMC Gles disabled.", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId)));
                return true;
            }
            if (this.mMEMCVulkanRunning != 0) {
                this.mMEMCVulkanRunning = 0;
                enableGameMEMC(false, 2, 0);
                VSlog.i(TAG, String.format("updateGameMEMCState: topApp=[%s, %d], MEMC Vulkan disabled.", topFullScreenApp, Integer.valueOf(topFullscreenAppUserId)));
                return true;
            }
        }
        return false;
    }

    private static String typeToString(int type) {
        switch (type) {
            case 1:
                return "TYPE_MEMC_GLES";
            case 2:
                return "TYPE_MEMC_VULKAN";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    private int getEnabledValue(int type, int valueFromGameWatch, String pkgName) {
        return MEMCPackageConfig.getEnabledValue(type, valueFromGameWatch, pkgName);
    }

    private void enableGameMEMC(boolean enabled, int type, int value) {
        VSlog.i(TAG, "enableGameMEMC: enabled=" + enabled + ", type=" + typeToString(type));
        if (enabled) {
            this.mLastMEMCPackage = null;
            this.mLastMEMCUserId = -1;
            this.mCurMEMCPackage = this.mService.mTopFullScreenApp;
            this.mCurMEMCUserId = this.mService.mTopFullscreenAppUserId;
            updateMEMCPid();
        }
        int enabledValue = getEnabledValue(type, value, this.mCurMEMCPackage);
        this.mService.dispatchMEMCEnabled(this.mCurMEMCPackage, this.mCurMEMCUserId, -1, enabledValue, type);
        if (!enabled) {
            this.mLastMEMCPackage = this.mCurMEMCPackage;
            this.mLastMEMCUserId = this.mCurMEMCUserId;
            this.mCurMEMCPackage = null;
            this.mCurMEMCUserId = -1;
            updateMEMCPid();
        }
    }

    private void updateMEMCPid() {
        String curMEMCPackage = this.mCurMEMCPackage;
        int curMEMCUserId = this.mCurMEMCUserId;
        if (!VSRController.check(curMEMCPackage, curMEMCUserId)) {
            this.mLastMEMCPid = this.mCurMEMCPid;
            this.mLastMEMCUid = this.mCurMEMCUid;
            this.mCurMEMCPid = -1;
            this.mCurMEMCUid = -1;
            return;
        }
        List<ProcessInfo> procs = AppManager.getInstance().getProcessInfoListForProcName(curMEMCPackage);
        if (procs == null || procs.size() == 0) {
            return;
        }
        for (ProcessInfo proc : procs) {
            if (proc != null && UserHandle.getUserId(proc.mUid) == curMEMCUserId) {
                this.mLastMEMCPid = -1;
                this.mLastMEMCUid = -1;
                this.mCurMEMCPid = proc.mPid;
                this.mCurMEMCUid = proc.mUid;
                return;
            }
        }
    }

    public void dispatchMEMCEnabledIfNeeded(String packageName, int userId, int pid) {
        if (this.mMEMCGlesRunning <= 0 && this.mMEMCVulkanRunning <= 0) {
            return;
        }
        String curMEMCPackage = this.mCurMEMCPackage;
        int curMEMCUserId = this.mCurMEMCUserId;
        if (!VSRController.check(curMEMCPackage, curMEMCUserId) || TextUtils.isEmpty(packageName) || !packageName.equals(curMEMCPackage) || userId != curMEMCUserId) {
            return;
        }
        int type = this.mMEMCGlesRunning > 0 ? 1 : 2;
        int value = this.mMEMCGlesRunning > 0 ? this.mMEMCGlesRunning : this.mMEMCVulkanRunning;
        int enabledValue = getEnabledValue(type, value, curMEMCPackage);
        this.mService.dispatchMEMCEnabled(curMEMCPackage, curMEMCUserId, pid, enabledValue, type);
    }

    public void dispatchMEMCInfoIfNeeded(String packageName, int userId, int pid) {
        dispatchSdkGameTargetFps(packageName, userId, pid);
        dispatchRefreshRate(packageName, userId, pid, this.mService.mRefreshRate);
        dispatchMEMCFrameRate(packageName, userId, pid, this.mMEMCFrameRate);
        dispatchMEMCPolicyToApp(packageName, userId, pid, this.mMEMCPolicyToApp);
        dispatchScreenRecordStatus(packageName, userId, pid);
        dispatchDeviceSecureStatus(packageName, userId, pid);
    }

    private void dispatchSdkGameTargetFps(String packageName, int userId, int pid) {
        int targetFps;
        if (!VSRController.check(packageName, userId)) {
            return;
        }
        boolean isWhitelistApp = isMEMCGlesWhitelistApp(packageName) || isMEMCVulkanWhitelistApp(packageName);
        if (isWhitelistApp) {
            synchronized (this.mSdkGameTargetFps) {
                Integer targetFpsInt = this.mSdkGameTargetFps.get(createKey(packageName, userId));
                targetFps = targetFpsInt != null ? targetFpsInt.intValue() : -1;
            }
            if (targetFps > 0) {
                this.mService.dispatchMEMCInfo(packageName, userId, pid, KEY_TARGET_FPS, String.valueOf(targetFps));
            }
        }
    }

    public void onSdkGameTargetFps(String pkgName, int userId, int targetFps) {
        if (this.mDisableSdkGameTargetFps) {
            return;
        }
        boolean isWhitelistApp = true;
        boolean isValidFrameRate = targetFps > 0 && targetFps <= 144;
        if (!isValidFrameRate) {
            return;
        }
        if (!isMEMCGlesWhitelistApp(pkgName) && !isMEMCVulkanWhitelistApp(pkgName)) {
            isWhitelistApp = false;
        }
        if (isWhitelistApp) {
            this.mService.dispatchMEMCInfo(pkgName, userId, -1, KEY_TARGET_FPS, String.valueOf(targetFps));
            updateSdkGameTargetFps(pkgName, userId, targetFps);
            lambda$reportRecognizeTargetFps$4();
        }
    }

    private void updateSdkGameTargetFps(String pkgName, int userId, int targetFps) {
        synchronized (this.mSdkGameTargetFps) {
            this.mSdkGameTargetFps.put(createKey(pkgName, userId), Integer.valueOf(targetFps));
        }
    }

    private static String createKey(String pkgName, int userId) {
        return String.format(Locale.US, "%s_%d", pkgName, Integer.valueOf(userId));
    }

    public void onGameSdkInfoChange(String pkgName, int pid, int event, String value) {
        if (!TextUtils.isEmpty(pkgName) && pid > 0 && event == 2 && !TextUtils.isEmpty(value)) {
            boolean isWhitelistApp = isMEMCGlesWhitelistApp(pkgName) || isMEMCVulkanWhitelistApp(pkgName);
            if (isWhitelistApp) {
                ProcessInfo proc = AppManager.getInstance().getProcessInfo(pid);
                int uid = proc != null ? proc.mUid : -1;
                int userId = uid > 0 ? UserHandle.getUserId(uid) : -1;
                if (userId >= 0 && MEMCPackageConfig.isGenshinImpact(pkgName)) {
                    handleGameSdkInfoForGenshinImpact(pkgName, userId, pid, value);
                }
            }
        }
    }

    private void handleGameSdkInfoForGenshinImpact(String pkgName, int userId, int pid, String json) {
        try {
            try {
                JSONObject jsonObject = new JSONObject(json);
                String[] keys = {"G_MotionBlur", "G_AntiAliasing", "E_PlayerSceneInfo"};
                for (String key : keys) {
                    if (jsonObject.has(key)) {
                        String value = getStringFromJSONObject(jsonObject, key);
                        if (!TextUtils.isEmpty(value)) {
                            try {
                                try {
                                    VSlog.i(TAG, "handleGameSdkInfoForGenshinImpact: pkgName=" + pkgName + ", userId=" + userId + ", pid=" + pid + ", " + key + "=" + value);
                                    this.mService.dispatchMEMCInfo(pkgName, userId, -1, key, value);
                                } catch (Exception e) {
                                    ex = e;
                                    VSlog.e(TAG, "handleGameSdkInfoForGenshinImpact: msg=" + ex.getMessage());
                                    return;
                                }
                            } catch (Exception e2) {
                                ex = e2;
                                VSlog.e(TAG, "handleGameSdkInfoForGenshinImpact: msg=" + ex.getMessage());
                                return;
                            }
                        }
                    }
                }
            } catch (Exception e3) {
                ex = e3;
            }
        } catch (Exception e4) {
            ex = e4;
        }
    }

    private static String getStringFromJSONObject(JSONObject jsonObject, String key) {
        try {
            return jsonObject.getString(key);
        } catch (Exception e) {
            return null;
        }
    }

    public void onRefreshRateChanged(int displayId, int oldRefreshRate, int newRefreshRate) {
        if (displayId == 0) {
            dispatchRefreshRate(null, -1, -1, newRefreshRate);
        }
    }

    public void onTopFullScreenAppChanged() {
        dispatchRefreshRate(null, -1, -1, this.mService.mRefreshRate);
        dispatchScreenRecordStatus(null, -1, -1);
        dispatchDeviceSecureStatus(null, -1, -1);
    }

    private void dispatchRefreshRate(String targetPkgName, int targetUserId, int targetPid, int refreshRate) {
        boolean isWhitelistApp = true;
        boolean isValidRefreshRate = refreshRate > 0 && refreshRate <= 144;
        if (!isValidRefreshRate) {
            return;
        }
        String pkgName = targetPkgName == null ? this.mService.mTopFullScreenApp : targetPkgName;
        int userId = targetUserId == -1 ? this.mService.mTopFullscreenAppUserId : targetUserId;
        if (!VSRController.check(pkgName, userId)) {
            return;
        }
        if (!isMEMCGlesWhitelistApp(pkgName) && !isMEMCVulkanWhitelistApp(pkgName)) {
            isWhitelistApp = false;
        }
        if (isWhitelistApp) {
            this.mService.dispatchMEMCInfo(pkgName, userId, targetPid, KEY_REFRESH_RATE, String.valueOf(refreshRate));
        }
    }

    private void dispatchMEMCFrameRate(String packageName, int userId, int pid, int frameRate) {
        if (shouldDispatch(packageName, userId)) {
            this.mService.dispatchMEMCInfo(packageName, userId, pid, KEY_MEMC_FRAME_RATE, String.valueOf(frameRate));
        }
    }

    private void dispatchMEMCPolicyToApp(String packageName, int userId, int pid, int MEMCPolicyToApp) {
        if (shouldDispatch(packageName, userId)) {
            this.mService.dispatchMEMCInfo(packageName, userId, pid, KEY_MEMC_POLICY_TO_APP, String.valueOf(MEMCPolicyToApp));
        }
    }

    private boolean shouldDispatch(String packageName, int userId) {
        if (this.mMEMCGlesRunning <= 0 && this.mMEMCVulkanRunning <= 0) {
            return false;
        }
        String curMEMCPackage = this.mCurMEMCPackage;
        int curMEMCUserId = this.mCurMEMCUserId;
        return VSRController.check(curMEMCPackage, curMEMCUserId) && !TextUtils.isEmpty(packageName) && packageName.equals(curMEMCPackage) && userId == curMEMCUserId;
    }

    public void onScreenRecordStatusChanged() {
        dispatchScreenRecordStatus(null, -1, -1);
    }

    private void dispatchScreenRecordStatus(String targetPkgName, int targetUserId, int targetPid) {
        String pkgName = targetPkgName == null ? this.mService.mTopFullScreenApp : targetPkgName;
        int userId = targetUserId == -1 ? this.mService.mTopFullscreenAppUserId : targetUserId;
        if (!VSRController.check(pkgName, userId)) {
            return;
        }
        boolean isWhitelistApp = isMEMCGlesWhitelistApp(pkgName) || isMEMCVulkanWhitelistApp(pkgName);
        if (isWhitelistApp) {
            this.mService.dispatchMEMCInfo(pkgName, userId, targetPid, KEY_SCREEN_RECORD, String.valueOf(this.mService.mScreenRecord));
        }
    }

    public void onDeviceSecureStatusChanged() {
        dispatchDeviceSecureStatus(null, -1, -1);
    }

    private void dispatchDeviceSecureStatus(String targetPkgName, int targetUserId, int targetPid) {
        String pkgName = targetPkgName == null ? this.mService.mTopFullScreenApp : targetPkgName;
        int userId = targetUserId == -1 ? this.mService.mTopFullscreenAppUserId : targetUserId;
        if (!VSRController.check(pkgName, userId)) {
            return;
        }
        boolean isWhitelistApp = isMEMCGlesWhitelistApp(pkgName) || isMEMCVulkanWhitelistApp(pkgName);
        if (isWhitelistApp) {
            this.mService.dispatchMEMCInfo(pkgName, userId, targetPid, KEY_SECURE, String.valueOf(this.mService.mDeviceSecure));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:66:0x00d5  */
    /* JADX WARN: Removed duplicated region for block: B:75:0x00f8  */
    /* renamed from: updateMEMCRelatedItems, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct code enable 'Show inconsistent code' option in preferences
    */
    public void lambda$reportRecognizeTargetFps$4() throws java.lang.Throwable {
        /*
            Method dump skipped, instructions count: 366
            To view this dump change 'Code comments level' option to 'DEBUG'
        */
        throw new UnsupportedOperationException("Method not decompiled: com.vivo.services.game.memc.MEMCController.lambda$reportRecognizeTargetFps$4():void");
    }

    private void updateNoErrorState() {
        this.mNoError = false;
        int pid = this.mCurMEMCPid;
        if (pid <= 0) {
            return;
        }
        synchronized (this.mErrorRecords) {
            ProcessErrorRecord r = this.mErrorRecords.get(pid);
            if (r != null && r.mCode == 0) {
                this.mNoError = true;
            }
        }
    }

    private void updatePromotionFps() {
        int promotionFps = 0;
        if (MEMCPackageConfig.isGenshinImpact(this.mCurMEMCPackage) && this.mNoError && this.mMEMCPolicyToApp == 1 && this.mMEMCFrameRate == this.mMEMCRefreshRate && this.mMEMCFrameRate == 144) {
            promotionFps = 60;
        }
        if (this.mPromotionFps != promotionFps) {
            this.mPromotionFps = promotionFps;
            int pid = (this.mMEMCGlesRunning > 0 || this.mMEMCVulkanRunning > 0) ? this.mCurMEMCPid : this.mLastMEMCPid;
            try {
                IApplicationThread thread = GameManagerService.getApplicationThread(pid);
                if (thread == null) {
                    VSlog.e(TAG, "updatePromotionFps thread is null for pid:" + pid);
                } else {
                    thread.onPromotionFpsUpdate(this.mPromotionFps);
                }
            } catch (Exception exception) {
                VSlog.e(TAG, "got exception while update promotion fps, msg:" + exception.getMessage());
            }
            VSlog.i(TAG, "updatePromotionFps: promotionFps=" + this.mPromotionFps + ", pid=" + pid);
        }
    }

    private void updateMEMCFrameRate(int frameRate) {
        if (this.mMEMCFrameRate != frameRate) {
            this.mMEMCFrameRate = frameRate;
            notifyMEMCFrameRate(frameRate);
            VSlog.i(TAG, "updateMEMCFrameRate: frameRate=" + frameRate);
        }
    }

    private void notifyMEMCFrameRate(int frameRate) {
        String packageName;
        int userId;
        if (VSRController.check(this.mCurMEMCPackage, this.mCurMEMCUserId)) {
            packageName = this.mCurMEMCPackage;
            userId = this.mCurMEMCUserId;
        } else {
            packageName = this.mLastMEMCPackage;
            userId = this.mLastMEMCUserId;
        }
        if (!VSRController.check(packageName, userId)) {
            return;
        }
        this.mService.dispatchMEMCInfo(packageName, userId, -1, KEY_MEMC_FRAME_RATE, String.valueOf(frameRate));
    }

    private void notifyMEMCInfoOutside() {
        String packageName;
        int userId;
        int pid;
        int compressFrameRate = this.mMEMCFrameRate > 0 ? this.mMEMCFrameRate / 2 : this.mMEMCFrameRate;
        int memcFrameRate = this.mMEMCFrameRate;
        int refreshRate = this.mMEMCRefreshRate;
        int policy = this.mMEMCPolicyToApp;
        if (!this.mNoError) {
            compressFrameRate = -1;
            memcFrameRate = -1;
            refreshRate = -1;
            policy = 0;
        }
        if (VSRController.check(this.mCurMEMCPackage, this.mCurMEMCUserId)) {
            packageName = this.mCurMEMCPackage;
            userId = this.mCurMEMCUserId;
            pid = this.mCurMEMCPid;
        } else {
            packageName = this.mLastMEMCPackage;
            userId = this.mLastMEMCUserId;
            pid = this.mLastMEMCPid;
        }
        if (!VSRController.check(packageName, userId)) {
            return;
        }
        String MEMCFrameRateInfo = String.format(Locale.US, "%s_%d_%d_%d_%d_%d_%d", packageName, Integer.valueOf(userId), Integer.valueOf(pid), Integer.valueOf(policy), Integer.valueOf(compressFrameRate), Integer.valueOf(memcFrameRate), Integer.valueOf(refreshRate));
        if (!TextUtils.equals(MEMCFrameRateInfo, this.mMEMCFrameRateInfo)) {
            this.mMEMCFrameRateInfo = MEMCFrameRateInfo;
            Settings.Global.putString(this.mContext.getContentResolver(), GPU_MEMC_FRAME_RATE, MEMCFrameRateInfo);
            VSlog.i(TAG, "notifyMEMCInfoOutside: MEMCFrameRateInfo=" + MEMCFrameRateInfo);
        }
    }

    private void updateSwitchToICMEMCInfo() {
        int i = 0;
        if (this.mValues[0] == 0 && this.mValuesForSR[0] == 0) {
            i = 1;
        } else {
            if (this.mForceSwitchToICMEMC) {
                i = 1;
            } else if (!TextUtils.isEmpty(this.mCurMEMCPackage) && !this.mNoError && MEMCPackageConfig.isGenshinImpact(this.mCurMEMCPackage) && (this.mMEMCPolicyForSR == 3 || this.mMEMCPolicy == 1)) {
                i = 1;
            }
            if (i != 0 && this.mOverheatForICMEMC && this.mCurrentMEMCPolicy == 1) {
                i = 0;
            }
        }
        String switchToICMEMCInfo = String.format(Locale.US, "%d_%d_%d_%d_%d", Integer.valueOf(i), 0, 0, 0, 0);
        if (!TextUtils.equals(switchToICMEMCInfo, this.mSwitchToICMEMCInfo)) {
            this.mSwitchToICMEMCInfo = switchToICMEMCInfo;
            Settings.Global.putString(this.mContext.getContentResolver(), GPU_MEMC_SWITCH_TO_IC_MEMC, switchToICMEMCInfo);
            VSlog.i(TAG, "updateSwitchToICMEMCInfo: switchToICMEMCInfo=" + switchToICMEMCInfo);
        }
    }

    private void resetSwitchToICMEMCInfo() {
        String switchToICMEMCInfo = String.format(Locale.US, "%d_%d_%d_%d_%d", -1, 0, 0, 0, 0);
        if (!TextUtils.equals(switchToICMEMCInfo, this.mSwitchToICMEMCInfo)) {
            this.mSwitchToICMEMCInfo = switchToICMEMCInfo;
            Settings.Global.putString(this.mContext.getContentResolver(), GPU_MEMC_SWITCH_TO_IC_MEMC, switchToICMEMCInfo);
            VSlog.i(TAG, "resetSwitchToICMEMCInfo: switchToICMEMCInfo=" + switchToICMEMCInfo);
        }
    }

    private void updateMEMCRefreshRate(int refreshRate) {
        if (this.mMEMCRefreshRate != refreshRate) {
            this.mMEMCRefreshRate = refreshRate;
            updateMEMCRefreshRateImpl(refreshRate);
            VSlog.i(TAG, "updateMEMCRefreshRate: refreshRate=" + refreshRate);
        }
    }

    private void updateMEMCRefreshRateImpl(int refreshRate) {
        releaseRefreshRate();
        acquireRefreshRate(refreshRate);
    }

    private void acquireRefreshRate(int refreshRate) {
        int pid;
        if (!isSupportedRefreshRate(refreshRate)) {
            return;
        }
        int pid2 = this.mCurMEMCPid;
        if (pid2 > 0) {
            pid = pid2;
        } else {
            pid = Process.myPid();
        }
        RefreshRateAdjuster refreshRateInstance = RefreshRateAdjuster.getInstance();
        int flags = 19 | 768;
        int arg1 = RefreshRateRequester.buildFramePacingFpsArg(0, refreshRate);
        int arg2 = RefreshRateRequester.buildFramePacingFlagsArg(2048, 2048);
        this.mHandle = refreshRateInstance.acquireRefreshRate(refreshRateInstance.nextHandle(), SceneManager.FIX_RATE_SCENE, "GPU_MEMC", -1, 0, refreshRate, 0, refreshRateInstance.getFixedRefreshRateConfigBits(refreshRate, refreshRate), 0, 99, 0, 0, pid, flags, arg1, arg2);
        if (this.mHandle < 0) {
            VSlog.e(TAG, "acquireRefreshRate fail");
        }
    }

    private void releaseRefreshRate() {
        if (this.mHandle > 0) {
            RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mHandle);
            this.mHandle = -1L;
        }
    }

    private void updateMEMCPolicyToApp(int MEMCPolicyToApp) {
        if (this.mMEMCPolicyToApp != MEMCPolicyToApp) {
            this.mMEMCPolicyToApp = MEMCPolicyToApp;
            notifyMEMCPolicyToApp(MEMCPolicyToApp);
            VSlog.i(TAG, "updateMEMCPolicyToApp: policy=" + policyToString(MEMCPolicyToApp));
        }
    }

    private void notifyMEMCPolicyToApp(int MEMCPolicyToApp) {
        String packageName;
        int userId;
        if (VSRController.check(this.mCurMEMCPackage, this.mCurMEMCUserId)) {
            packageName = this.mCurMEMCPackage;
            userId = this.mCurMEMCUserId;
        } else {
            packageName = this.mLastMEMCPackage;
            userId = this.mLastMEMCUserId;
        }
        if (!VSRController.check(packageName, userId)) {
            return;
        }
        this.mService.dispatchMEMCInfo(packageName, userId, -1, KEY_MEMC_POLICY_TO_APP, String.valueOf(MEMCPolicyToApp));
    }

    private void updateMEMCPolicyForIC(int MEMCPolicyForIC) {
        if (this.mMEMCPolicyForIC != MEMCPolicyForIC) {
            this.mMEMCPolicyForIC = MEMCPolicyForIC;
            VSlog.i(TAG, "updateMEMCPolicyForIC: policy=" + policyToString(MEMCPolicyForIC));
        }
    }

    private void updateCurrentMEMCPolicy() {
        int currentMEMCPolicy = this.mMEMCPolicyToApp != 0 ? this.mMEMCPolicyToApp : this.mMEMCPolicyForIC;
        if (this.mCurrentMEMCPolicy != currentMEMCPolicy) {
            this.mCurrentMEMCPolicy = currentMEMCPolicy;
            this.mService.updateCurrentMEMCPolicy();
            VSlog.i(TAG, "updateCurrentMEMCPolicy: policy=" + policyToString(currentMEMCPolicy));
        }
    }

    public int getCurrentMEMCPolicy() {
        return this.mCurrentMEMCPolicy;
    }

    private void updateOverrideFrameRate() {
        int overrideFrameRate = 0;
        if (this.mNoError && this.mMEMCFrameRate > 0 && this.mMEMCFrameRate <= 144 && this.mMEMCRefreshRate > 0 && this.mMEMCRefreshRate % this.mMEMCFrameRate == 0 && this.mMEMCRefreshRate / this.mMEMCFrameRate > 1) {
            overrideFrameRate = this.mMEMCFrameRate;
        }
        int uid = this.mCurMEMCUid > 0 ? this.mCurMEMCUid : this.mLastMEMCUid;
        if (canSetOverrideFrameRate(uid)) {
            boolean update = false;
            synchronized (this.mOverrideFrameRatesForUids) {
                Integer curOverrideFrameRate = this.mOverrideFrameRatesForUids.get(uid);
                if (curOverrideFrameRate == null || curOverrideFrameRate.intValue() != overrideFrameRate) {
                    this.mOverrideFrameRatesForUids.put(uid, Integer.valueOf(overrideFrameRate));
                    update = true;
                }
            }
            if (update) {
                GameManagerService.nativeSetOverrideFrameRate(uid, overrideFrameRate);
            }
        }
    }

    private boolean canSetOverrideFrameRate(int uid) {
        String[] packages;
        if (!UserHandle.isApp(uid) || (packages = this.mContext.getPackageManager().getPackagesForUid(uid)) == null || packages.length == 0) {
            return false;
        }
        for (String pkg : packages) {
            if (MEMCPackageConfig.isGenshinImpact(pkg)) {
                return true;
            }
        }
        return false;
    }

    @Override // com.vivo.services.game.TemperatureHelper.TemperatureListener
    public void onTemperatureChanged(String path, double temperature) throws Throwable {
        this.mCurTemperature = temperature;
        if (temperature > 47.0d) {
            this.mOverheatForICMEMC = true;
        } else if (temperature < 43.0d) {
            this.mOverheatForICMEMC = false;
        }
        VSlog.d(TAG, "onTemperatureChanged: path=" + path + ", temperature=" + temperature + ", mOverheatForICMEMC=" + this.mOverheatForICMEMC);
        lambda$reportRecognizeTargetFps$4();
    }

    public void onStartHomeActivity() {
        if (SUPPORT_MEMC_VIVO) {
            if (GameManagerService.DEBUG) {
                VSlog.d(TAG, "onStartHomeActivity");
            }
            onGoHome();
        }
    }

    public void onKeyEvent(KeyEvent event) {
        if (event != null && SUPPORT_MEMC_VIVO) {
            int keyCode = event.getKeyCode();
            int action = event.getAction();
            if (keyCode == 3 && action == 0) {
                if (GameManagerService.DEBUG) {
                    VSlog.d(TAG, "onKeyEvent: keyCode=" + KeyEvent.keyCodeToString(keyCode) + ", action=" + KeyEvent.actionToString(action));
                }
                onGoHome();
            }
        }
    }

    private void onGoHome() {
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.memc.MEMCController$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$onGoHome$2();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onGoHome$2() {
        if (updateGoingHomeStatus(true)) {
            this.mH.postDelayed(new Runnable() { // from class: com.vivo.services.game.memc.MEMCController$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() throws Throwable {
                    this.f$0.lambda$onGoHome$1();
                }
            }, VivoNetEvolve.RETRY_INTERVAL_UNIT);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onGoHome$1() throws Throwable {
        updateGoingHomeStatus(false);
    }

    private boolean updateGoingHomeStatus(boolean goingHome) throws Throwable {
        if (this.mGoingHome == goingHome) {
            return false;
        }
        this.mGoingHome = goingHome;
        lambda$reportRecognizeTargetFps$4();
        return true;
    }

    public void onPackageAddedOrRemoved(String action, String pkgName) {
        if (SUPPORT_MEMC_VIVO && "android.intent.action.PACKAGE_REMOVED".equals(action)) {
            boolean isWhitelistApp = isMEMCGlesWhitelistApp(pkgName) || isMEMCVulkanWhitelistApp(pkgName);
            if (isWhitelistApp) {
                SparseArray<Integer> inValidUids = new SparseArray<>();
                synchronized (this.mOverrideFrameRatesForUids) {
                    for (int index = 0; index < this.mOverrideFrameRatesForUids.size(); index++) {
                        int uid = this.mOverrideFrameRatesForUids.keyAt(index);
                        String[] packages = this.mContext.getPackageManager().getPackagesForUid(uid);
                        if (packages == null || packages.length == 0) {
                            inValidUids.put(uid, 0);
                        }
                    }
                    for (int index2 = 0; index2 < inValidUids.size(); index2++) {
                        int uid2 = inValidUids.keyAt(index2);
                        this.mOverrideFrameRatesForUids.remove(uid2);
                    }
                }
                for (int index3 = 0; index3 < inValidUids.size(); index3++) {
                    int uid3 = inValidUids.keyAt(index3);
                    GameManagerService.nativeSetOverrideFrameRate(uid3, 0.0f);
                }
            }
        }
    }

    public void onProcessDied(final int pid, final int uid, final String packageName, String processName) {
        if (SUPPORT_MEMC_VIVO) {
            this.mH.post(new Runnable() { // from class: com.vivo.services.game.memc.MEMCController$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onProcessDied$3(uid, packageName, pid);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onProcessDied$3(int uid, String packageName, int pid) {
        int userId = UserHandle.getUserId(uid);
        if (VSRController.check(packageName, userId)) {
            boolean isWhitelistApp = MEMCPackageConfig.supportMEMCGlesForCurrentModel(packageName) || MEMCPackageConfig.supportMEMCVulkanForCurrentModel(packageName);
            if (isWhitelistApp) {
                List<ProcessInfo> procs = AppManager.getInstance().getProcessInfoList(uid, packageName);
                boolean packageDied = procs == null || procs.size() == 0;
                if (packageDied) {
                    String key = createKey(packageName, userId);
                    synchronized (this.mSdkGameTargetFps) {
                        this.mSdkGameTargetFps.remove(key);
                    }
                    synchronized (this.mRecognizeGameTargetFps) {
                        this.mRecognizeGameTargetFps.remove(key);
                    }
                }
                synchronized (this.mErrorRecords) {
                    this.mErrorRecords.remove(pid);
                }
            }
        }
    }

    public void onMonsterPlusModeChanged(boolean monsterPlusMode) {
        if (SUPPORT_MEMC_VIVO) {
            lambda$reportRecognizeTargetFps$4();
        }
    }

    public void onVSREnabled() {
        if (SUPPORT_MEMC_VIVO) {
            lambda$reportRecognizeTargetFps$4();
        }
    }

    public void reportRecognizeTargetFps(int targetFps, String pkgName, int uid, int pid) {
        int userId = UserHandle.getUserId(uid);
        if (!VSRController.check(pkgName, userId)) {
            return;
        }
        boolean isValidFrameRate = (targetFps > 0 && targetFps <= 144) || targetFps == -1;
        if (!isValidFrameRate) {
            return;
        }
        synchronized (this.mRecognizeGameTargetFps) {
            this.mRecognizeGameTargetFps.put(createKey(pkgName, userId), Integer.valueOf(targetFps));
        }
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.memc.MEMCController$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() throws Throwable {
                this.f$0.lambda$reportRecognizeTargetFps$4();
            }
        });
    }

    public void reportMEMCResult(int code, String msg, int pid, int uid, String processName, String packageName) {
        synchronized (this.mErrorRecords) {
            try {
            } catch (Throwable th) {
                th = th;
            }
            try {
                ProcessErrorRecord r = this.mErrorRecords.get(pid);
                if (r == null) {
                    r = new ProcessErrorRecord(pid, uid, processName, packageName);
                    this.mErrorRecords.put(pid, r);
                }
                r.updateResult(code, msg);
                this.mH.post(new Runnable() { // from class: com.vivo.services.game.memc.MEMCController$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() throws Throwable {
                        this.f$0.lambda$reportMEMCResult$5();
                    }
                });
            } catch (Throwable th2) {
                th = th2;
                throw th;
            }
        }
    }

    public void reportMEMCBigData(String pkgName, int userId, String[] keys, String[] values) {
        if (!VSRController.check(pkgName, userId) || keys == null || keys.length == 0 || values == null || values.length == 0 || keys.length != values.length) {
            return;
        }
        final Map<String, String> dataMap = new HashMap<>();
        dataMap.put(VBoostConstants.BUNDLE_KEY_PKG_NAME, pkgName);
        dataMap.put("userId", String.valueOf(userId));
        dataMap.put("memcFrameRate", String.valueOf(this.mMEMCFrameRate));
        dataMap.put("memcRefreshRate", String.valueOf(this.mMEMCRefreshRate));
        dataMap.put("memcPolicyToApp", String.valueOf(this.mMEMCPolicyToApp));
        for (int index = 0; index < keys.length; index++) {
            String key = keys[index];
            String value = values[index];
            if (!TextUtils.isEmpty(key) && !TextUtils.isEmpty(value)) {
                dataMap.put(key, value);
            }
        }
        this.mH.post(new Runnable() { // from class: com.vivo.services.game.memc.MEMCController$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() throws JSONException {
                this.f$0.lambda$reportMEMCBigData$6(dataMap);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: reportMEMCBigDataImpl, reason: merged with bridge method [inline-methods] */
    public void lambda$reportMEMCBigData$6(Map<String, String> dataMap) throws JSONException {
        try {
            ArrayList<String> data = new ArrayList<>();
            JSONObject json = new JSONObject();
            json.put("extype", 0);
            json.put("osysversion", CommonConfig.SOFTWARE_VERSION);
            json.put("otime", System.currentTimeMillis());
            json.put("times", 1);
            json.put("cdsflag", 1);
            json.put("ErrorCode", 0);
            json.put("ErrorMessage", "ErrorMessage");
            json.put("Extras", new JSONObject(dataMap));
            String oneData = VivoCloudData.initOneData("00141|012", json);
            if (!TextUtils.isEmpty(oneData)) {
                debugSaveMEMCBigData(oneData);
                data.add(oneData);
                VivoCloudData.getInstance(this.mContext).sendData(VivoAudioServiceImpl.MSG.MSG_ON_VAPC_STOPBTSCO_EVENT, data);
            }
        } catch (Exception e) {
            VSlog.e(TAG, "reportMEMCBigDataImpl: msg=" + e.getMessage());
        }
    }

    private void debugSaveMEMCBigData(String oneData) {
        StringBuilder sb;
        if (this.mDebugSaveMEMCBigData) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss-SSS");
            String fileName = String.format(Locale.US, "/data/vivo-common/game/memc_bigdata_%s.txt", sdf.format(new Date()));
            FileWriter fileWriter = null;
            try {
                try {
                    fileWriter = new FileWriter(fileName);
                    fileWriter.write(oneData);
                    fileWriter.flush();
                } catch (Exception ex) {
                    VSlog.e(TAG, "debugSaveMEMCBigData: msg=" + ex.getMessage());
                    if (fileWriter != null) {
                        try {
                            fileWriter.close();
                        } catch (Exception e) {
                            ex = e;
                            sb = new StringBuilder();
                            VSlog.e(TAG, sb.append("debugSaveMEMCBigData: msg=").append(ex.getMessage()).toString());
                        }
                    }
                }
                try {
                    fileWriter.close();
                } catch (Exception e2) {
                    ex = e2;
                    sb = new StringBuilder();
                    VSlog.e(TAG, sb.append("debugSaveMEMCBigData: msg=").append(ex.getMessage()).toString());
                }
            } catch (Throwable th) {
                if (fileWriter != null) {
                    try {
                        fileWriter.close();
                    } catch (Exception ex2) {
                        VSlog.e(TAG, "debugSaveMEMCBigData: msg=" + ex2.getMessage());
                    }
                }
                throw th;
            }
        }
    }

    private static String policyToString(int policy) {
        switch (policy) {
            case 0:
                return "NO_MEMC";
            case 1:
                return "PROMOTE_FRAME_RATE";
            case 2:
                return "OPTIMIZE_POWER";
            case 3:
                return "SUPER_SR";
            case 13:
                return "PROMOTE_FRAME_RATE_AND_SUPER_SR";
            case 23:
                return "OPTIMIZE_POWER_AND_SUPER_SR";
            default:
                return HomeKeyTracker.INTERCEPT_REASON_UNKNOWN;
        }
    }

    public void dump(PrintWriter pw, String[] args) {
        pw.println("FRAME INTERPOLATION (dumpsys game_manager memc)");
        pw.println();
        if (args.length == 0) {
            dumpInfo(pw, args);
            return;
        }
        String cmd = args[0];
        if ("disable-sdk-game-target-fps".equals(cmd)) {
            if (args.length < 2) {
                pw.println("Missing params!");
                return;
            }
            this.mDisableSdkGameTargetFps = Boolean.parseBoolean(args[1]);
            if (this.mDisableSdkGameTargetFps) {
                synchronized (this.mSdkGameTargetFps) {
                    this.mSdkGameTargetFps.clear();
                }
            }
            pw.println("mDisableSdkGameTargetFps=" + this.mDisableSdkGameTargetFps);
            return;
        }
        if ("set-override-framerate".equals(cmd)) {
            if (args.length < 3) {
                pw.println("Missing params!");
                return;
            }
            int uid = -1;
            try {
                uid = Integer.parseInt(args[1]);
            } catch (Exception e) {
            }
            if (!UserHandle.isApp(uid)) {
                pw.println("Invalid uid: " + uid);
                return;
            }
            int frameRate = -1;
            try {
                frameRate = Integer.parseInt(args[2]);
            } catch (Exception e2) {
            }
            if (frameRate < 0 || frameRate > 144) {
                pw.println("Invalid frameRate: " + frameRate);
                return;
            } else {
                GameManagerService.nativeSetOverrideFrameRate(uid, frameRate);
                pw.println("nativeSetOverrideFrameRate Called!");
                return;
            }
        }
        if ("debug-save-memc-bigdata".equals(cmd)) {
            if (args.length < 2) {
                pw.println("Missing params!");
                return;
            } else {
                this.mDebugSaveMEMCBigData = Boolean.parseBoolean(args[1]);
                pw.println("mDebugSaveMEMCBigData=" + this.mDebugSaveMEMCBigData);
                return;
            }
        }
        pw.println("Unknown cmd: " + cmd);
    }

    public void dumpInfo(PrintWriter pw, String[] args) {
        pw.println("SUPPORT_MEMC_GLES=" + SUPPORT_MEMC_GLES);
        pw.println("SUPPORT_MEMC_VULKAN=" + SUPPORT_MEMC_VULKAN);
        pw.println("SUPPORT_MEMC_VIVO=" + SUPPORT_MEMC_VIVO);
        pw.println();
        pw.println("mValues=" + valuesToString(this.mValues));
        pw.println("mValuesForSR=" + valuesToString(this.mValuesForSR));
        pw.println("mMEMCGlesRunning=" + this.mMEMCGlesRunning);
        pw.println("mMEMCVulkanRunning=" + this.mMEMCVulkanRunning);
        pw.println("mCurMEMCPackage=" + this.mCurMEMCPackage);
        pw.println("mCurMEMCUserId=" + this.mCurMEMCUserId);
        pw.println("mCurMEMCPid=" + this.mCurMEMCPid);
        pw.println("mCurMEMCUid=" + this.mCurMEMCUid);
        pw.println("mLastMEMCPackage=" + this.mLastMEMCPackage);
        pw.println("mLastMEMCUserId=" + this.mLastMEMCUserId);
        pw.println("mLastMEMCPid=" + this.mLastMEMCPid);
        pw.println("mLastMEMCUid=" + this.mLastMEMCUid);
        pw.println("mMEMCPolicy=" + policyToString(this.mMEMCPolicy));
        pw.println("mMEMCPolicyForSR=" + policyToString(this.mMEMCPolicyForSR));
        pw.println("mMEMCPolicyToApp=" + policyToString(this.mMEMCPolicyToApp));
        pw.println("mMEMCPolicyForIC=" + policyToString(this.mMEMCPolicyForIC));
        pw.println("mCurrentMEMCPolicy=" + policyToString(this.mCurrentMEMCPolicy));
        pw.println("mMEMCFrameRate=" + this.mMEMCFrameRate);
        pw.println("mMEMCRefreshRate=" + this.mMEMCRefreshRate);
        pw.println("mPromotionFps=" + this.mPromotionFps);
        pw.println("mMEMCFrameRateInfo=" + this.mMEMCFrameRateInfo);
        pw.println("mNoError=" + this.mNoError);
        pw.println("mForceSwitchToICMEMC=" + this.mForceSwitchToICMEMC);
        pw.println("mOverheatForICMEMC=" + this.mOverheatForICMEMC);
        pw.println("mSwitchToICMEMCInfo=" + this.mSwitchToICMEMCInfo);
        pw.println("mNovaMEMCStatus=" + Settings.System.getInt(this.mContext.getContentResolver(), "nova_memc_status", 0));
        pw.println("mCurTemperature=" + this.mCurTemperature);
        pw.println("mGoingHome=" + this.mGoingHome);
        pw.println("mDisableSdkGameTargetFps=" + this.mDisableSdkGameTargetFps);
        pw.println("mDebugSaveMEMCBigData=" + this.mDebugSaveMEMCBigData);
        pw.println();
        pw.println("mTopFullScreenApp=" + this.mService.mTopFullScreenApp);
        pw.println("mTopFullScreenActivity=" + this.mService.mTopFullScreenActivity);
        pw.println("mTopFullscreenAppUserId=" + this.mService.mTopFullscreenAppUserId);
        pw.println("mInMultiWindow=" + this.mService.mInMultiWindow);
        pw.println("mMonsterPlusMode=" + this.mService.mMonsterPlusMode);
        pw.println("mRefreshRate=" + this.mService.mRefreshRate);
        pw.println("mScreenRecord=" + this.mService.mScreenRecord);
        pw.println("mScreenRecordByMediaProjection=" + this.mService.mScreenRecordByMediaProjection);
        pw.println("mScreenRecordByShell=" + this.mService.mScreenRecordByShell);
        pw.println("mDeviceRoot=" + this.mService.mDeviceRoot);
        pw.println("mRiskMonitorServiceConnected=" + this.mService.mRiskMonitorServiceConnected);
        pw.println("mRiskMonitorResult=" + this.mService.mRiskMonitorResult);
        pw.println("mRiskCheckout=" + this.mService.mRiskCheckout);
        pw.println("mDeviceSecure=" + this.mService.mDeviceSecure);
        pw.println();
        pw.println("【Sdk Game Target Fps】");
        pw.println();
        synchronized (this.mSdkGameTargetFps) {
            if (this.mSdkGameTargetFps.size() > 0) {
                for (String app : this.mSdkGameTargetFps.keySet()) {
                    pw.println(String.format("app=%s, targetFps=%d", app, this.mSdkGameTargetFps.get(app)));
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("【Recognize Game Target Fps】");
        pw.println();
        synchronized (this.mRecognizeGameTargetFps) {
            if (this.mRecognizeGameTargetFps.size() > 0) {
                for (String app2 : this.mRecognizeGameTargetFps.keySet()) {
                    pw.println(String.format("app=%s, targetFps=%d", app2, this.mRecognizeGameTargetFps.get(app2)));
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("【Override FrameRates for Uids】");
        pw.println();
        synchronized (this.mOverrideFrameRatesForUids) {
            if (this.mOverrideFrameRatesForUids.size() > 0) {
                for (int index = 0; index < this.mOverrideFrameRatesForUids.size(); index++) {
                    int uid = this.mOverrideFrameRatesForUids.keyAt(index);
                    int overrideFrameRate = this.mOverrideFrameRatesForUids.valueAt(index).intValue();
                    String[] packagesForUid = this.mContext.getPackageManager().getPackagesForUid(uid);
                    StringBuilder packages = new StringBuilder(32);
                    packages.append("[");
                    if (packagesForUid != null && packagesForUid.length > 0) {
                        int count = 0;
                        for (String pkg : packagesForUid) {
                            if (!TextUtils.isEmpty(pkg)) {
                                int count2 = count + 1;
                                packages.append((count > 0 ? ", " : "") + pkg);
                                count = count2;
                            }
                        }
                    }
                    packages.append("]");
                    pw.println(String.format("uid=%d, packages=%s, overrideFrameRate=%d", Integer.valueOf(uid), packages, Integer.valueOf(overrideFrameRate)));
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("【Process Error Records】");
        pw.println();
        synchronized (this.mErrorRecords) {
            if (this.mErrorRecords.size() > 0) {
                for (int index2 = 0; index2 < this.mErrorRecords.size(); index2++) {
                    ProcessErrorRecord r = this.mErrorRecords.valueAt(index2);
                    pw.println(r);
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("1.MEMC Gles Whitelist App:");
        pw.println();
        synchronized (this.mMEMCGlesWhitelistApp) {
            if (this.mMEMCGlesWhitelistApp.size() > 0) {
                Iterator<String> it = this.mMEMCGlesWhitelistApp.iterator();
                while (it.hasNext()) {
                    String pkgName = it.next();
                    pw.println("[" + pkgName + "]");
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
        pw.println("2.MEMC Vulkan Whitelist App:");
        pw.println();
        synchronized (this.mMEMCVulkanWhitelistApp) {
            if (this.mMEMCVulkanWhitelistApp.size() > 0) {
                Iterator<String> it2 = this.mMEMCVulkanWhitelistApp.iterator();
                while (it2.hasNext()) {
                    String pkgName2 = it2.next();
                    pw.println("[" + pkgName2 + "]");
                }
            } else {
                pw.println("Nothing.");
            }
        }
        pw.println();
    }

    private final class H extends Handler {
        private H(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            int i = msg.what;
        }
    }

    private final class ProcessErrorRecord {
        private int mCode;
        private String mMsg;
        private final String mPackageName;
        private final int mPid;
        private final String mProcessName;
        private final int mUid;

        private ProcessErrorRecord(int pid, int uid, String processName, String packageName) {
            this.mPid = pid;
            this.mUid = uid;
            this.mProcessName = processName;
            this.mPackageName = packageName;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void updateResult(int code, String msg) {
            this.mCode = code;
            this.mMsg = msg;
        }

        public String toString() {
            return "ProcessErrorRecord{processName=" + this.mProcessName + ", pid=" + this.mPid + ", uid=" + this.mUid + ", code=0x" + String.format("%X", Integer.valueOf(this.mCode)) + ", msg=" + this.mMsg + "}";
        }
    }
}
