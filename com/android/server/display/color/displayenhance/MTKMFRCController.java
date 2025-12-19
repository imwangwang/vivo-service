package com.android.server.display.color.displayenhance;

import android.content.Context;
import android.os.Binder;
import android.os.IBinder;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import com.android.server.display.common.config.LcmContext;
import com.vivo.gamewatch.common.GameWatchManager;
import com.vivo.services.rms.display.RefreshRateAdjuster;
import com.vivo.services.rms.display.SceneManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import org.json.JSONException;
import org.json.JSONObject;
import vendor.mediatek.hardware.gpuserv.IGpuService;
import vendor.mediatek.hardware.gpuserv.IGpuServiceCallback;
import vendor.mediatek.hardware.gpuserv.SystemInit;
import vivo.app.VivoFrameworkFactory;
import vivo.app.vperf.AbsVivoPerfManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class MTKMFRCController extends AbsMTKMFRCController {
    public static final String CALLBACK_TAG_EVENT_TYPE = "eventType";
    public static final String CALLBACK_TAG_GPU_FEATURE = "gpuFeature";
    public static final String CALLBACK_TAG_PID = "pid";
    public static final String CALLBACK_TAG_STATUS = "status";
    public static final String CALLBACK_TAG_TARGET_FPS = "targetFPS";
    public static final String CALLBACK_TAG_VERSION = "version";
    private static final int FT_LATENCYOPT = 1;
    private static final int GAME_BYPASS_TYPE = 56;
    private static final int GAME_MEMC_TYPE = 258;
    private static final int Honkai_StarRail = 29;
    public static final int PERF_RES_CPUFREQ_MAX_CLUSTER_0 = 1082147072;
    public static final int PERF_RES_CPUFREQ_MAX_CLUSTER_1 = 1082146816;
    public static final int PERF_RES_CPUFREQ_MAX_CLUSTER_2 = 1082147328;
    public static final int PERF_RES_FPS_FPSGO_CONTROL_MFRC_ACTIVE = 33574400;
    public static final int PERF_RES_FPS_FPSGO_RENDER_PID = 33555712;
    public static final int PERF_RES_GPU_FREQ_MAX = 1115717632;
    public static final int PERF_RES_GPU_FREQ_MIN = 1115701248;
    public static final int PREF_RES_FPS_FSTB_NOTIFY_FPS_BY_PID = 34111488;
    static final String TAG = "MTKMFRCController";
    private static MTKMFRCController sMTKMFRCController = null;
    private int GPU_FEATURE;
    private int STATUS;
    private IGpuService mGpuService;
    private IGpuServiceCallback mGpuServiceCallback;
    private SystemInit mInit;
    private AbsVivoPerfManager mVPerf;
    private int tempcount;
    private int[] tempvalue;
    private int mGamePid = -1;
    private int mGameFlags = -1;
    private int mGameArg1 = -1;
    private int mGameArg2 = -1;
    private int mGameDepressFps = -1;
    private int mGameReqDFps = -1;
    private int mGameAcqFps = -1;
    private int mGameDisplayFps = -1;
    private int mGameFtFlags = -1;
    private int mGameId = -1;
    private long mHandle = -1;
    private int mAccquireFps = -1;
    private int mRequestFpsConfigBits = -1;
    private int mEnable = -1;
    private boolean isEnableSetVperf = false;

    public static MTKMFRCController getInstance() {
        VSlog.i(TAG, "MTKMFRCController getInstance.");
        if (sMTKMFRCController == null) {
            synchronized (MTKMFRCController.class) {
                if (sMTKMFRCController == null) {
                    sMTKMFRCController = new MTKMFRCController();
                }
            }
        }
        return sMTKMFRCController;
    }

    private MTKMFRCController() {
        this.mVPerf = null;
        if (this.mVPerf == null) {
            this.mVPerf = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoPerfManager((Context) null);
            VSlog.i(TAG, "getVivoPerfManager for mfrc.");
        }
    }

    public enum GPUFeature {
        GPU_AIDL_USAGE_MFRC_RUNTIME_SDK_BIT(1),
        GPU_AIDL_USAGE_MFRC_GPU_SERVICE_SDK_BIT(2),
        GPU_AIDL_USAGE_MFRC_RUNTIME_BIT(4),
        GPU_AIDL_USAGE_ALL((GPU_AIDL_USAGE_MFRC_RUNTIME_SDK_BIT.value | GPU_AIDL_USAGE_MFRC_GPU_SERVICE_SDK_BIT.value) | GPU_AIDL_USAGE_MFRC_RUNTIME_BIT.value);

        private final int value;

        GPUFeature(int value) {
            this.value = value;
        }

        public int getValue() {
            return this.value;
        }

        public static GPUFeature fromValue(int value) {
            for (GPUFeature feature : values()) {
                if (feature.value == value) {
                    return feature;
                }
            }
            throw new IllegalArgumentException("Unknown enum value: " + value);
        }
    }

    public enum AIDLService {
        GPU_AIDL_SRV_NONE_BIT(0),
        GPU_AIDL_SRV_POWERHAL_BIT(1),
        GPU_AIDL_SRV_ALL(GPU_AIDL_SRV_POWERHAL_BIT.value);

        private final int value;

        AIDLService(int value) {
            this.value = value;
        }

        public int getValue() {
            return this.value;
        }

        public static AIDLService fromValue(int value) {
            for (AIDLService service : values()) {
                if (service.value == value) {
                    return service;
                }
            }
            throw new IllegalArgumentException("Unknown enum value: " + value);
        }
    }

    public enum AIDLFlag {
        GPU_AIDL_FLAG_DEBUG(1),
        GPU_AIDL_FLAG_RELEASE(2);

        private final int value;

        AIDLFlag(int value) {
            this.value = value;
        }

        public int getValue() {
            return this.value;
        }

        public static AIDLFlag fromValue(int value) {
            for (AIDLFlag flag : values()) {
                if (flag.value == value) {
                    return flag;
                }
            }
            throw new IllegalArgumentException("Unknown enum value: " + value);
        }
    }

    public enum GPUFeatureStatus {
        GPU_AIDL_FEATURE_STATUS_UNKNOWN(0),
        GPU_AIDL_FEATURE_STATUS_OFF(1),
        GPU_AIDL_FEATURE_STATUS_ON(2);

        private final int value;

        GPUFeatureStatus(int value) {
            this.value = value;
        }

        public int getValue() {
            return this.value;
        }

        public static GPUFeatureStatus fromValue(int value) {
            for (GPUFeatureStatus status : values()) {
                if (status.value == value) {
                    return status;
                }
            }
            throw new IllegalArgumentException("Unknown enum value: " + value);
        }
    }

    public enum GPUServiceCallbackEvent {
        GPU_AIDL_EVENT_ENABLE_FEATURE(0),
        GPU_AIDL_EVENT_DISABLE_FEATURE(1),
        GPU_AIDL_EVENT_FEATURE_STATUS_CHANGE(2),
        GPU_AIDL_EVENT_TARGET_FPS_CHANGE(3),
        GPU_AIDL_EVENT_PERF_SETTING_UPDATE(4),
        GPU_AIDL_EVENT_PERF_SETTING_RESET(5),
        GPU_AIDL_EVENT_NOTIFY_APP_STATE(6);

        private final int value;

        GPUServiceCallbackEvent(int value) {
            this.value = value;
        }

        public int getValue() {
            return this.value;
        }

        public static GPUServiceCallbackEvent fromValue(int value) {
            for (GPUServiceCallbackEvent event : values()) {
                if (event.value == value) {
                    return event;
                }
            }
            throw new IllegalArgumentException("Unknown enum value: " + value);
        }
    }

    public enum GPUServiceResult {
        GPU_AIDL_RESULT_SUCCESS(0),
        GPU_AIDL_RESULT_GENERAL_ERROR(-1),
        GPU_AIDL_RESULT_BAD_PARAM(-2),
        GPU_AIDL_RESULT_NOT_READY(-3),
        GPU_AIDL_RESULT_OUT_OF_MEMORY(-4),
        GPU_AIDL_RESULT_LACK_OF_DATA(-5),
        GPU_AIDL_RESULT_UNINITIALIZED(-6),
        GPU_AIDL_RESULT_NOT_SUPPORT(-7),
        GPU_AIDL_RESULT_SERVICE_NOT_AVAILABLE(-8),
        GPU_AIDL_RESULT_LICENSE_VERIFY_FAILED(-9),
        GPU_AIDL_RESULT_LICENSE_OUTDATED(-10);

        private final int value;

        GPUServiceResult(int value) {
            this.value = value;
        }

        public int getValue() {
            return this.value;
        }

        public static GPUServiceResult fromValue(int value) {
            for (GPUServiceResult result : values()) {
                if (result.value == value) {
                    return result;
                }
            }
            throw new IllegalArgumentException("Unknown enum value: " + value);
        }
    }

    public enum MFRCInfoType {
        RenderFPS(1),
        DisplayRefreshRate(2),
        ThermalStatus(3),
        QualityMode(4),
        BoostRate(5),
        InterpolationMode(6),
        FallbackMode(7),
        GeneralFallbackThreshold(8),
        BrightnessDiffFallbackThreshold(9),
        RepeatedPatternFallbackThreshold(10);

        private final int value;

        MFRCInfoType(int value) {
            this.value = value;
        }

        public int getValue() {
            return this.value;
        }

        public static MFRCInfoType fromValue(int value) {
            for (MFRCInfoType type : values()) {
                if (type.getValue() == value) {
                    return type;
                }
            }
            throw new IllegalArgumentException("Unknown enum value: " + value);
        }
    }

    public enum MFRCQualityMode {
        Quality(0),
        Balance(1),
        PowerSaving(2);

        private final int value;

        MFRCQualityMode(int value) {
            this.value = value;
        }

        public int getValue() {
            return this.value;
        }

        public static MFRCQualityMode fromValue(int value) {
            for (MFRCQualityMode mode : values()) {
                if (mode.getValue() == value) {
                    return mode;
                }
            }
            throw new IllegalArgumentException("Unknown enum value: " + value);
        }
    }

    public enum MFRCFallbackMode {
        Blending(0),
        Repeat(1);

        private final int value;

        MFRCFallbackMode(int value) {
            this.value = value;
        }

        public int getValue() {
            return this.value;
        }

        public static MFRCFallbackMode fromValue(int value) {
            for (MFRCFallbackMode mode : values()) {
                if (mode.getValue() == value) {
                    return mode;
                }
            }
            throw new IllegalArgumentException("Unknown enum value: " + value);
        }
    }

    public class VersionData {
        private int value;

        public VersionData(int value) {
            this.value = value;
        }

        public int getBuildId() {
            return this.value & 65535;
        }

        public int getMinor() {
            return (this.value >> 16) & 255;
        }

        public int getMajor() {
            return (this.value >> 24) & 255;
        }

        public int getValue() {
            return this.value;
        }

        public void setValue(int value) {
            this.value = value;
        }
    }

    public class GpuServiceCallback extends IGpuServiceCallback.Stub {
        public GpuServiceCallback() {
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuServiceCallback
        public final int getInterfaceVersion() {
            return 2;
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuServiceCallback
        public final String getInterfaceHash() {
            return "7c4ba80d84b06fa23f7d1839f603495c94d391de";
        }

        @Override // vendor.mediatek.hardware.gpuserv.IGpuServiceCallback
        public int NotifyClient(int eventType, String data) throws RemoteException {
            System.out.println("Event Type: " + eventType + ", Data: " + data);
            return 0;
        }
    }

    private void setVperfParamForMFRC() {
        if (this.mVPerf != null) {
            this.mVPerf.perfLockAcquire(0, new int[]{PERF_RES_CPUFREQ_MAX_CLUSTER_0, 500, PERF_RES_CPUFREQ_MAX_CLUSTER_1, 1100, PERF_RES_CPUFREQ_MAX_CLUSTER_2, 1300, PERF_RES_GPU_FREQ_MIN, 33, PERF_RES_GPU_FREQ_MAX, 25, PERF_RES_FPS_FPSGO_CONTROL_MFRC_ACTIVE, 1, PERF_RES_FPS_FPSGO_RENDER_PID, this.mGamePid, PREF_RES_FPS_FSTB_NOTIFY_FPS_BY_PID, this.mGameDepressFps});
            this.isEnableSetVperf = true;
            VSlog.i(TAG, "setVperfParamForMFRC! mGamePid = " + this.mGamePid + " mGameDepressFps = " + this.mGameDepressFps);
        }
    }

    private void ReleaseVperfForMFRC() {
        VSlog.i(TAG, "ReleaseVperfForMFRC, isEnableSetVperf = " + this.isEnableSetVperf);
        if (this.mVPerf != null && this.isEnableSetVperf) {
            this.mVPerf.perfLockRelease();
            this.isEnableSetVperf = false;
        }
    }

    private void ConnectToGpuService() throws IOException {
        if (this.mGpuService != null) {
            try {
                VersionData versionData = new VersionData(this.mGpuService.QueryServiceVersion(-1));
                VSlog.i(TAG, "mGpuService is not null. QueryServiceVersion: " + versionData.getMajor() + LcmContext.LCM_JSON_DELIMITER_OBJ + versionData.getMinor() + LcmContext.LCM_JSON_DELIMITER_OBJ + versionData.getBuildId() + ", cookie: " + this.mInit.cookie);
                VSlog.i(TAG, "Release GPU service.");
                this.mGpuService.Release(this.mInit.cookie, Process.myPid());
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        IBinder binder = ServiceManager.getService("vendor.mediatek.hardware.gpuserv.IGpuService/default");
        this.mGpuService = IGpuService.Stub.asInterface(binder);
        this.mInit = new SystemInit();
        this.mInit.pid = Process.myPid();
        this.mInit.tid = Process.myTid();
        this.mInit.render_tid = Process.myTid();
        this.mInit.cookie = "";
        this.mInit.featureName = "";
        this.mInit.packageName = "";
        this.mInit.featureCode = new byte[0];
        this.mInit.featureLicense = new byte[0];
        this.mInit.clientDeathListener = new Binder();
        File file = new File("/system/etc/mtkmfrc/cert_MFRC_DX-4_license.pem");
        if (!file.exists()) {
            VSlog.e(TAG, "License file does not exist: /system/etc/mtkmfrc/cert_MFRC_DX-4_license.pem");
        }
        try {
            FileInputStream fis = new FileInputStream(file);
            try {
                byte[] fileContent = new byte[(int) file.length()];
                int bytesRead = fis.read(fileContent);
                if (bytesRead != fileContent.length) {
                    VSlog.e(TAG, "Failed to read the license file");
                }
                this.mInit.featureLicense = fileContent;
                fis.close();
            } finally {
            }
        } catch (IOException e2) {
            VSlog.e(TAG, "Error reading file", e2);
        }
        try {
            VersionData versionData2 = new VersionData(this.mGpuService.QueryServiceVersion(-1));
            VSlog.i(TAG, "QueryServiceVersion: " + versionData2.getMajor() + LcmContext.LCM_JSON_DELIMITER_OBJ + versionData2.getMinor() + LcmContext.LCM_JSON_DELIMITER_OBJ + versionData2.getBuildId());
            int result = this.mGpuService.Init(this.mInit);
            VSlog.i(TAG, "Init GPU service, result: " + result + ", cookie: " + this.mInit.cookie);
            if (result != 0) {
                VSlog.i(TAG, "Init service failed.");
            } else {
                this.mGpuServiceCallback = new IGpuServiceCallback.Stub() { // from class: com.android.server.display.color.displayenhance.MTKMFRCController.1
                    @Override // vendor.mediatek.hardware.gpuserv.IGpuServiceCallback
                    public final int getInterfaceVersion() {
                        return 2;
                    }

                    @Override // vendor.mediatek.hardware.gpuserv.IGpuServiceCallback
                    public final String getInterfaceHash() {
                        return "7c4ba80d84b06fa23f7d1839f603495c94d391de";
                    }

                    @Override // vendor.mediatek.hardware.gpuserv.IGpuServiceCallback
                    public int NotifyClient(int eventType, String data) throws RemoteException {
                        System.out.println("Event Type: " + eventType + ", Data: " + data);
                        VSlog.i(MTKMFRCController.TAG, "Event Type: " + eventType + ";Data: " + data);
                        GPUServiceCallbackEvent callbackEvent = GPUServiceCallbackEvent.fromValue(eventType);
                        try {
                            JSONObject jsonObject = new JSONObject(data);
                            if (jsonObject.has(MTKMFRCController.CALLBACK_TAG_STATUS)) {
                                MTKMFRCController.this.STATUS = jsonObject.getInt(MTKMFRCController.CALLBACK_TAG_STATUS);
                            }
                        } catch (JSONException e3) {
                            e3.printStackTrace();
                        }
                        switch (callbackEvent.ordinal()) {
                            case 2:
                                VSlog.i(MTKMFRCController.TAG, "On feature status changed.");
                                if (MTKMFRCController.this.mEnable == 1 && eventType == GPUServiceCallbackEvent.GPU_AIDL_EVENT_FEATURE_STATUS_CHANGE.getValue() && MTKMFRCController.this.STATUS == GPUFeatureStatus.GPU_AIDL_FEATURE_STATUS_OFF.getValue()) {
                                    int firstStartResult = MTKMFRCController.this.mGpuService.EnableFeature(MTKMFRCController.this.mInit.cookie, MTKMFRCController.this.mGamePid, GPUFeature.GPU_AIDL_USAGE_MFRC_RUNTIME_BIT.getValue());
                                    int targetFps = MTKMFRCController.this.mGameAcqFps;
                                    if ((MTKMFRCController.this.mGameFtFlags & 1) != 0) {
                                        targetFps = 0;
                                    }
                                    int retFps = MTKMFRCController.this.mGpuService.SetTargetFPS(MTKMFRCController.this.mInit.cookie, MTKMFRCController.this.mGamePid, targetFps);
                                    MTKMFRCController.this.setGameMetaInfo();
                                    VSlog.i(MTKMFRCController.TAG, "firstStartResult firstStartResult = " + firstStartResult + " retFps " + retFps + " targetFps = " + targetFps);
                                }
                                if (eventType == 2 && MTKMFRCController.this.STATUS == 2) {
                                    MTKMFRCController.this.accquireFpsSafely(MTKMFRCController.this.mGameDisplayFps, MTKMFRCController.this.mGameReqDFps, 0, "mfrc_on", MTKMFRCController.this.mGamePid, MTKMFRCController.this.mGameFlags, MTKMFRCController.this.mGameArg1, MTKMFRCController.this.mGameArg2);
                                    GameWatchManager.getInstance().gather("mtkmfrc", new Object[]{1});
                                    break;
                                } else if (eventType == 2 && MTKMFRCController.this.STATUS == 1) {
                                    MTKMFRCController.this.releaseFpsSafely("mfrc_off");
                                    GameWatchManager.getInstance().gather("mtkmfrc", new Object[]{0});
                                    break;
                                }
                                break;
                            case 4:
                                VSlog.i(MTKMFRCController.TAG, "On perf setting updated.");
                                break;
                            case 5:
                                VSlog.i(MTKMFRCController.TAG, "On perf setting reset.");
                                break;
                        }
                        VSlog.i(MTKMFRCController.TAG, "eventType =" + eventType + ";STATUS =" + MTKMFRCController.this.STATUS);
                        return GPUServiceResult.GPU_AIDL_RESULT_NOT_SUPPORT.getValue();
                    }
                };
            }
        } catch (RemoteException e3) {
            e3.printStackTrace();
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    @Override // com.android.server.display.color.displayenhance.AbsMTKMFRCController
    public int setMTKMFRCConfigure(int type, int[] values, int count) throws IOException {
        VSlog.e(TAG, "setMTKMFRCConfigure, type=" + type + " count = " + count);
        this.tempvalue = values;
        this.tempcount = count;
        for (int i = 0; i < count; i++) {
            VSlog.e(TAG, " values :" + values[i]);
        }
        switch (type) {
            case 56:
                try {
                    this.mGpuService.DisableFeature(this.mInit.cookie, this.mGamePid, GPUFeature.GPU_AIDL_USAGE_MFRC_RUNTIME_BIT.getValue());
                    this.mGpuService.UnregisterCallback(this.mInit.cookie, GPUServiceCallbackEvent.GPU_AIDL_EVENT_PERF_SETTING_UPDATE.getValue(), this.mGpuServiceCallback);
                    this.mGpuService.UnregisterCallback(this.mInit.cookie, GPUServiceCallbackEvent.GPU_AIDL_EVENT_PERF_SETTING_RESET.getValue(), this.mGpuServiceCallback);
                    this.mGpuService.UnregisterCallback(this.mInit.cookie, GPUServiceCallbackEvent.GPU_AIDL_EVENT_FEATURE_STATUS_CHANGE.getValue(), this.mGpuServiceCallback);
                    this.mGpuService.Release(this.mInit.cookie, this.mGamePid);
                    releaseFpsSafely("mfrc_bypass");
                    GameWatchManager.getInstance().gather("mtkmfrc", new Object[]{0});
                    this.mGamePid = -1;
                    this.mEnable = 0;
                } catch (Exception e) {
                    VSlog.e(TAG, "GAME_BYPASS_TYPE error!");
                }
                return 1;
            case 258:
                if (count >= 10) {
                    this.mGamePid = values[0];
                    this.mGameFlags = values[1];
                    this.mGameArg1 = values[2];
                    this.mGameArg2 = values[3];
                    this.mGameDepressFps = values[4];
                    this.mGameReqDFps = values[5];
                    this.mGameAcqFps = values[6];
                    this.mGameDisplayFps = values[7];
                    this.mGameFtFlags = values[8];
                    this.mGameId = values[9];
                }
                ConnectToGpuService();
                VSlog.e(TAG, "setMTKMFRCConfigure mGamePid = " + this.mGamePid + " mGameFlags = " + this.mGameFlags + " mGameAcqFps = " + this.mGameAcqFps);
                try {
                    VSlog.i(TAG, "RegisterCallback GPU_AIDL_EVENT_PERF_SETTING_UPDATE, result: " + this.mGpuService.RegisterCallback(this.mInit.cookie, GPUServiceCallbackEvent.GPU_AIDL_EVENT_PERF_SETTING_UPDATE.getValue(), this.mGpuServiceCallback));
                    VSlog.i(TAG, "RegisterCallback GPU_AIDL_EVENT_PERF_SETTING_RESET, result: " + this.mGpuService.RegisterCallback(this.mInit.cookie, GPUServiceCallbackEvent.GPU_AIDL_EVENT_PERF_SETTING_RESET.getValue(), this.mGpuServiceCallback));
                    VSlog.i(TAG, "RegisterCallback GPU_AIDL_EVENT_FEATURE_STATUS_CHANGE, result: " + this.mGpuService.RegisterCallback(this.mInit.cookie, GPUServiceCallbackEvent.GPU_AIDL_EVENT_FEATURE_STATUS_CHANGE.getValue(), this.mGpuServiceCallback));
                } catch (RemoteException e2) {
                    e2.printStackTrace();
                }
                try {
                    int result = this.mGpuService.EnableFeature(this.mInit.cookie, this.mGamePid, GPUFeature.GPU_AIDL_USAGE_MFRC_RUNTIME_BIT.getValue());
                    int targetFps = this.mGameAcqFps;
                    if ((this.mGameFtFlags & 1) != 0) {
                        targetFps = 0;
                    }
                    int retFps = this.mGpuService.SetTargetFPS(this.mInit.cookie, this.mGamePid, targetFps);
                    setGameMetaInfo();
                    this.mEnable = 1;
                    VSlog.e(TAG, "setMTKMFRCConfigure GAME_MEMC_TYPE.result = " + result + " retFps " + retFps + " targetFps = " + targetFps);
                } catch (Exception e3) {
                    VSlog.e(TAG, "GAME_MEMC_TYPE error!");
                }
                return 1;
            default:
                return 1;
        }
    }

    /* JADX WARN: Failed to find 'out' block for switch in B:5:0x0041. Please report as an issue. */
    @Override // com.android.server.display.color.displayenhance.AbsMTKMFRCController
    public int getMTKMFRCConfigure(int type, int[] values, int count) {
        VSlog.e(TAG, "setPackageSettingState, type=" + type + " count = " + count);
        for (int i = 0; i < count; i++) {
            VSlog.e(TAG, " values :" + values[i]);
        }
        switch (type) {
        }
        return 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean accquireFpsSafely(int rate, int reqDFps, int reqConfigBits, String reason, int pid, int flags, int flag1, int flag2) {
        VSlog.d(TAG, "accquireFpsSafely   mHandle = " + this.mHandle + " accquireFps = " + rate + ", reqConfigBits = " + reqConfigBits + " reason = " + reason + " pid = " + pid);
        if (this.mHandle < 0) {
            this.mRequestFpsConfigBits = reqConfigBits;
            int req_pid = pid == 0 ? Process.myPid() : pid;
            int req_flags = flags == 0 ? 1 : flags;
            this.mHandle = RefreshRateAdjuster.getInstance().acquireRefreshRate(RefreshRateAdjuster.getInstance().nextHandle(), SceneManager.FIX_RATE_SCENE, "MTK_" + reason, -1, 0, rate, reqDFps, reqConfigBits, 0, 100, 0, 0, req_pid, req_flags | 2, flag1, flag2);
            if (this.mHandle >= 0) {
                this.mAccquireFps = rate;
            } else {
                VSlog.e(TAG, "acquireRefreshRate fail");
                return false;
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void releaseFpsSafely(String reason) {
        VSlog.d(TAG, "releaseRefreshRate mHandle = " + this.mHandle + " reason = " + reason);
        if (this.mHandle > 0) {
            RefreshRateAdjuster.getInstance().releaseRefreshRate(this.mHandle);
            this.mHandle = -1L;
            this.mAccquireFps = -1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setGameMetaInfo() {
        switch (this.mGameId) {
            case 29:
                try {
                    if (this.mGpuService.SetMetaInfoFloat(this.mInit.cookie, this.mGamePid, GPUFeature.GPU_AIDL_USAGE_MFRC_RUNTIME_BIT.getValue(), MFRCInfoType.GeneralFallbackThreshold.getValue(), 0.1f) != GPUServiceResult.GPU_AIDL_RESULT_SUCCESS.getValue()) {
                        VSlog.i(TAG, "SETGeneralFallbackThreshold ERROR");
                    }
                    this.mGpuService.SetMetaInfoFloat(this.mInit.cookie, this.mGamePid, GPUFeature.GPU_AIDL_USAGE_MFRC_RUNTIME_BIT.getValue(), MFRCInfoType.BrightnessDiffFallbackThreshold.getValue(), 0.015f);
                    this.mGpuService.SetMetaInfoFloat(this.mInit.cookie, this.mGamePid, GPUFeature.GPU_AIDL_USAGE_MFRC_RUNTIME_BIT.getValue(), MFRCInfoType.RepeatedPatternFallbackThreshold.getValue(), 0.03f);
                    float[] floatValues = new float[1];
                    if (this.mGpuService.GetMetaInfoFloat(this.mInit.cookie, this.mGamePid, GPUFeature.GPU_AIDL_USAGE_MFRC_RUNTIME_BIT.getValue(), MFRCInfoType.GeneralFallbackThreshold.getValue(), floatValues) == GPUServiceResult.GPU_AIDL_RESULT_SUCCESS.getValue()) {
                        VSlog.i(TAG, "Get meta info with float:" + floatValues[0]);
                        break;
                    }
                } catch (Exception e) {
                    VSlog.e(TAG, "setHonkaiStarRailMetaInfo error!");
                }
                break;
        }
    }
}
