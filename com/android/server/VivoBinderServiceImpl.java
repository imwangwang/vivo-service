package com.android.server;

import android.content.Context;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.util.FtFeature;
import com.android.internal.util.ParseUtils;
import com.vivo.common.utils.VLog;
import com.vivo.framework.aon.IAonService;
import com.vivo.framework.scenerecognize.ISceneRecognize;
import com.vivo.framework.vivo4dgamevibrator.IVivo4DGameVibratorService;
import com.vivo.mediametrics.IVivoMediaMetricsService;
import com.vivo.pem.usage.IUsageRestrictionManager;
import com.vivo.services.ServiceFactoryImpl;
import com.vivo.services.security.client.VivoPermissionManager;
import com.vivo.vivoaudiopolicy.IVivoAudioPolicyService;
import vivo.app.adaptiveui.manager.IAdaptiveUiService;
import vivo.app.aivirus.IVivoBehaviorEngService;
import vivo.app.artkeeper.IVivoArtKeeperManager;
import vivo.app.backup.IVivoBackupManager;
import vivo.app.capacitykey.ICapacityKey;
import vivo.app.common.IVivoCommon;
import vivo.app.engineerutile.IBBKEngineerUtileService;
import vivo.app.gfxdisp.IVivoGfxDisplayService;
import vivo.app.motion.IMotionManager;
import vivo.app.nightmode.IVivoNightModeManager;
import vivo.app.pem.IVivoEventService;
import vivo.app.phonelock.IVivoPhoneLockService;
import vivo.app.physicalfling.IPhysicalFlingManager;
import vivo.app.proxcali.IVivoProxCali;
import vivo.app.sarpower.IVivoSarPowerState;
import vivo.app.security.IVivoPermissionService;
import vivo.app.security.IVivoSensorPrivacyService;
import vivo.app.securitydetect.IDynamicLoadDetectManager;
import vivo.app.sensorhub.IVivoSensorHub;
import vivo.app.systemdefence.ISystemDefenceManager;
import vivo.app.themeicon.IThemeIconManager;
import vivo.app.timezone.ITZManager;
import vivo.app.touchscreen.ITouchScreen;
import vivo.app.vbpf.IVivoBpfService;
import vivo.app.vcodehaltransfer.IVivoVcodeHalTransferService;
import vivo.app.vivolight.IVivoLightManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoBinderServiceImpl implements IVivoBinderService {
    private static final String TAG = "VivoBinderServiceImpl";
    private static VivoBinderServiceImpl sInstance;

    private VivoBinderServiceImpl() {
    }

    public static VivoBinderServiceImpl getInstance() {
        VivoBinderServiceImpl vivoBinderServiceImpl;
        synchronized (VivoBinderServiceImpl.class) {
            if (sInstance == null) {
                sInstance = new VivoBinderServiceImpl();
            }
            vivoBinderServiceImpl = sInstance;
        }
        return vivoBinderServiceImpl;
    }

    public void loadVivoServersLib() {
        System.loadLibrary("vivo_servers");
    }

    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:57:0x00d2 -> B:241:0x00d7). Please report as a decompilation issue!!! */
    public void addVivoBinderService(Context context) {
        IVivoPermissionService.Stub permissionService;
        VSlog.d(TAG, "addVivoBinderService");
        try {
            IVivoCommon.Stub commonService = ServiceFactoryImpl.getVivoCommonService(context);
            if (commonService != null) {
                ServiceManager.addService("vivo_common_service", commonService);
            }
        } catch (Throwable e) {
            VSlog.e(TAG, "Failure starting vivo_common_service", e);
        }
        try {
            IVivoPhoneLockService.Stub vivoPhoneLockManager = ServiceFactoryImpl.getPhoneLockService(context);
            if (vivoPhoneLockManager != null) {
                ServiceManager.addService("phonelock_service", vivoPhoneLockManager);
            } else {
                VLog.d(TAG, "vivoPhoneLockManager null");
            }
        } catch (Throwable e2) {
            VSlog.e(TAG, "Failure starting phonelock service", e2);
        }
        try {
            IVivoSensorHub.Stub sensorHubService = ServiceFactoryImpl.getVivoSensorHubService(context);
            if (sensorHubService != null) {
                ServiceManager.addService("vivo_sensorhub_service", sensorHubService);
            }
        } catch (Throwable e3) {
            VSlog.e(TAG, "Failure starting vivo_sensorhub_service", e3);
        }
        try {
            IVivoProxCali.Stub proxcaliService = ServiceFactoryImpl.getVivoProxCaliService(context);
            if (proxcaliService != null) {
                ServiceManager.addService("vivo_prox_cali_service", proxcaliService);
            }
        } catch (Throwable e4) {
            VSlog.e(TAG, "Failure starting vivo_prox_cali_service", e4);
        }
        try {
            IVivoSarPowerState.Stub sarPowerService = ServiceFactoryImpl.getVivoSarPowerStateService(context);
            if (sarPowerService != null) {
                ServiceManager.addService("vivo_sar_power_state_service", sarPowerService);
            }
        } catch (Throwable e5) {
            VSlog.e(TAG, "Failure starting vivo_sar_power_state_service", e5);
        }
        try {
            IMotionManager.Stub motionService = ServiceFactoryImpl.getMotionManagerService(context);
            if (motionService != null) {
                ServiceManager.addService("motion_manager", motionService);
            }
        } catch (Throwable e6) {
            VSlog.e(TAG, "Failure starting motion_manager service", e6);
        }
        try {
            ISceneRecognize.Stub sceneRecognizeService = ServiceFactoryImpl.getSceneSensorService(context);
            if (sceneRecognizeService != null) {
                ServiceManager.addService("vivo_scene_recognize", sceneRecognizeService);
            }
        } catch (Throwable e7) {
            VSlog.e(TAG, "Failure starting vivo_scene_recognize service", e7);
        }
        boolean z = true;
        try {
            VSlog.d(TAG, "VivoVcodeHalTransferService addService start");
            IVivoVcodeHalTransferService.Stub vivoVcodeHalTransferService = ServiceFactoryImpl.getVivoVcodeHalTransferService(context);
            VSlog.d(TAG, "VivoVcodeHalTransferService is null?:" + (vivoVcodeHalTransferService == null));
            if (vivoVcodeHalTransferService != null) {
                ServiceManager.addService("vivo_vcode_hal_transfer_service", vivoVcodeHalTransferService);
                VSlog.d(TAG, "VivoVcodeHalTransferService addService complete");
            } else {
                VSlog.d(TAG, "VivoVcodeHalTransferService addService null");
            }
        } catch (Throwable e8) {
            VSlog.e(TAG, "Failure starting VivoVcodeHalTransferService", e8);
        }
        try {
            IVivoNightModeManager.Stub nightModeManager = ServiceFactoryImpl.getNightModeService(context);
            if (nightModeManager != null) {
                ServiceManager.addService("nightmode", nightModeManager);
            } else {
                VLog.d(TAG, "get NightModeService null");
            }
        } catch (Throwable e9) {
            VSlog.e(TAG, "Failure starting Nightmode service", e9);
        }
        try {
            IAdaptiveUiService.Stub adaptiveUiService = ServiceFactoryImpl.getAdaptiveUiService(context);
            if (adaptiveUiService != null) {
                ServiceManager.addService("adaptive_ui_service", adaptiveUiService);
            }
        } catch (Throwable e10) {
            VSlog.e(TAG, "Failure starting  adaptive ui service", e10);
        }
        try {
            IThemeIconManager.Stub themeIconManager = ServiceFactoryImpl.getThemeIconService(context);
            if (themeIconManager != null) {
                ServiceManager.addService("theme_icon_service", themeIconManager);
            } else {
                VLog.d(TAG, "themeIconService null");
            }
        } catch (Throwable e11) {
            VSlog.e(TAG, "failed to add themeIconService", e11);
        }
        try {
            IVivoAudioPolicyService.Stub vivoAudioPolicyService = ServiceFactoryImpl.getVivoAudioPolicyService(context);
            if (vivoAudioPolicyService != null) {
                ServiceManager.addService("vivoaudiopolicy", vivoAudioPolicyService);
            }
        } catch (Throwable e12) {
            VSlog.e(TAG, "Failure starting VIVO_AUDIO_POLICY_SERVICE", e12);
        }
        try {
            VSlog.d(TAG, "starting VIVO_MEDIA_METRICS_SERVICE");
            IVivoMediaMetricsService.Stub vivoMediaMetricsService = ServiceFactoryImpl.getVivoMediaMetricsService(context);
            if (vivoMediaMetricsService != null) {
                ServiceManager.addService("vivomediametrics", vivoMediaMetricsService);
            } else {
                VSlog.e(TAG, "Failure starting VIVO_MEDIA_METRICS_SERVICE");
            }
        } catch (Throwable e13) {
            VSlog.e(TAG, "Failure starting VIVO_MEDIA_METRICS_SERVICE", e13);
        }
        try {
            IBBKEngineerUtileService.Stub engineerUtileService = ServiceFactoryImpl.getBBKEngineerUtileService(context);
            if (engineerUtileService != null) {
                ServiceManager.addService("engineer_utile", engineerUtileService);
            } else {
                VSlog.d(TAG, "engineerUtileService is null");
            }
        } catch (Throwable e14) {
            VSlog.d(TAG, "Failure starting engineer_utile service", e14);
        }
        try {
            ITouchScreen.Stub touchScreenService = ServiceFactoryImpl.getTouchScreenService(context);
            if (touchScreenService != null) {
                ServiceManager.addService("bbk_touch_screen_service", touchScreenService);
            }
        } catch (Throwable e15) {
            VSlog.e(TAG, "Failure starting bbk_touch_screen_service", e15);
        }
        try {
            ICapacityKey.Stub capacityKeyService = ServiceFactoryImpl.getCapacityKeyService(context);
            if (capacityKeyService != null) {
                ServiceManager.addService("capacitykey_service", capacityKeyService);
            }
        } catch (Throwable e16) {
            VSlog.e(TAG, "Failure starting capacity_key_service", e16);
        }
        try {
            if (VivoPermissionManager.needVPM() && (permissionService = ServiceFactoryImpl.getVivoPermissionService(context, UiThread.getHandler())) != null) {
                ServiceManager.addService("vivo_permission_service", permissionService);
            }
        } catch (Throwable e17) {
            VSlog.e(TAG, "Failure starting vivo_permission_service", e17);
        }
        try {
            IVivoSensorPrivacyService.Stub sensorPrivacyService = ServiceFactoryImpl.getVivoSensorPrivacyService(context);
            if (sensorPrivacyService != null) {
                ServiceManager.addService("vivo_sensor_privacy_service", sensorPrivacyService);
            }
        } catch (Throwable e18) {
            VSlog.e(TAG, "Failure starting v_sensor_privacy_service", e18);
        }
        try {
            IPhysicalFlingManager.Stub physicalFlingService = ServiceFactoryImpl.getPhysicalFlingService(context);
            if (physicalFlingService != null) {
                ServiceManager.addService("physical_fling_service", physicalFlingService);
            } else {
                VLog.d(TAG, "get physical fling service null");
            }
        } catch (Throwable e19) {
            VSlog.e(TAG, "Failure starting physical fling service", e19);
        }
        try {
            IVivo4DGameVibratorService.Stub vivo4DGameVibratorService = ServiceFactoryImpl.getVivo4DGameVibratorService(context);
            VSlog.d(TAG, "vivo4DGameVibratorService is null?:" + (vivo4DGameVibratorService == null));
            if (vivo4DGameVibratorService != null) {
                ServiceManager.addService("vivo_4d_game_vibrator_service", vivo4DGameVibratorService);
            }
        } catch (Throwable e20) {
            VSlog.e(TAG, "Failure starting VIVO_4D_GAME_VIBRATOR_SERVICE", e20);
        }
        if (FtFeature.isFeatureSupport("vivo.software.timezonecorrection")) {
            try {
                ITZManager.Stub tzMoniterManager = ServiceFactoryImpl.getTZManagerService(context);
                if (tzMoniterManager != null) {
                    ServiceManager.addService("tz_moniter", tzMoniterManager);
                }
            } catch (Throwable e21) {
                VSlog.e(TAG, "Failure starting TZMoniter service", e21);
            }
        }
        try {
            IVivoEventService.Stub eventService = ServiceFactoryImpl.getVivoEventService(context);
            if (eventService != null) {
                ServiceManager.addService("vivo_event_service", eventService);
            } else {
                VLog.d(TAG, "get VivoEventService null");
            }
        } catch (Throwable e22) {
            VSlog.e(TAG, "Failure starting vivo event service", e22);
        }
        try {
            IVivoGfxDisplayService.Stub vivoGfxDisplayService = ServiceFactoryImpl.getVivoGfxDisplayService(context);
            if (vivoGfxDisplayService != null) {
                ServiceManager.addService("vivo_gfx_display_service", vivoGfxDisplayService);
            } else {
                VLog.d(TAG, "get VivoGfxDisplayService null");
            }
        } catch (Throwable e23) {
            VSlog.e(TAG, "Failure starting vivo event service", e23);
        }
        try {
            VSlog.d(TAG, "vivoArtKeeperService addService start");
            IVivoArtKeeperManager.Stub vivoArtKeeperService = ServiceFactoryImpl.getVivoArtKeeperService(context);
            StringBuilder sbAppend = new StringBuilder().append("vivoArtKeeperService is null?:");
            if (vivoArtKeeperService != null) {
                z = false;
            }
            VSlog.d(TAG, sbAppend.append(z).toString());
            if (vivoArtKeeperService != null) {
                ServiceManager.addService("vivo_art_keeper_service", vivoArtKeeperService);
            }
            VSlog.d(TAG, "vivoArtKeeperService addService complete");
        } catch (Throwable e24) {
            VSlog.e(TAG, "Failure starting vivoArtKeeperService", e24);
        }
        try {
            IVivoBackupManager.Stub vivoBackupService = ServiceFactoryImpl.getVivoBackupService(context);
            if (vivoBackupService != null) {
                ServiceManager.addService("vivo_backup_service", vivoBackupService);
            }
        } catch (Throwable e25) {
            VSlog.e(TAG, "Failure starting vivo_backup_service", e25);
        }
        String supportLightType = FtFeature.getFeatureAttribute("vivo.hardware.extralight", "support_light_type", "0");
        int vlightCase = 0;
        int lightFtType = ParseUtils.parseInt(supportLightType, 0);
        if (lightFtType <= 0) {
            String PROJECT_NAME = SystemProperties.get("ro.vivo.product.model", "null");
            vlightCase = "PD2423F_EX".equals(PROJECT_NAME) ? 4 : 0;
        }
        if (lightFtType > 0 || vlightCase > 0) {
            try {
                IVivoLightManager.Stub vivoLightService = ServiceFactoryImpl.getVivoLightManagerService(context);
                if (vivoLightService != null) {
                    ServiceManager.addService("vivo_light_service", vivoLightService);
                }
            } catch (Throwable e26) {
                VSlog.e(TAG, "Failure starting VivoLight service", e26);
            }
        }
        try {
            ISystemDefenceManager.Stub systemDefecneService = ServiceFactoryImpl.getSystemDefenceService(context);
            if (systemDefecneService != null) {
                ServiceManager.addService("system_defence_service", systemDefecneService);
            } else {
                VSlog.d(TAG, "get systemDefecneService null");
            }
        } catch (Throwable e27) {
            VSlog.e(TAG, "Failure starting systemDefecneService", e27);
        }
        try {
            boolean hasAonFeature = context.getPackageManager().hasSystemFeature("vendor.vivo.hardware.aon");
            if (hasAonFeature) {
                VSlog.d(TAG, "biometrics aon supported, try to start aonService");
                IAonService.Stub aonService = ServiceFactoryImpl.getAonService(context);
                if (aonService != null) {
                    ServiceManager.addService("vivo_aon_service", aonService);
                    VSlog.d(TAG, "aonService addService complete");
                }
            }
        } catch (Throwable e28) {
            VSlog.e(TAG, "Failure starting Aon service", e28);
        }
        if (FtFeature.isFeatureSupport("vivo.software.dynamicloaddetect")) {
            try {
                IDynamicLoadDetectManager.Stub dynamicLoadDetectService = ServiceFactoryImpl.getynamicLoadDetectService(context);
                if (dynamicLoadDetectService != null) {
                    ServiceManager.addService("vivo_dynamicloaddetect_service", dynamicLoadDetectService);
                }
            } catch (Throwable e29) {
                VSlog.e(TAG, "Failure starting vivo_dynamicloaddetect_service", e29);
            }
        }
        if (FtFeature.isFeatureSupport("vivo.software.aivirus")) {
            try {
                VSlog.d(TAG, "start addService vivo_behavior_service");
                IVivoBehaviorEngService.Stub behaviorEngService = ServiceFactoryImpl.getVivoBehaviorEngService(context);
                if (behaviorEngService != null) {
                    VSlog.d(TAG, "addService vivo_behavior_service");
                    ServiceManager.addService("vivo_behavior_service", behaviorEngService);
                }
            } catch (Throwable e30) {
                VSlog.e(TAG, "Failure starting vivo_behavior_service", e30);
            }
        }
        try {
            IUsageRestrictionManager.Stub usageRestrictionManager = ServiceFactoryImpl.getUsageRestrictionManagerService(context);
            ServiceManager.addService("usage_restriction_service", usageRestrictionManager);
        } catch (Throwable e31) {
            VSlog.e(TAG, "Failure starting IUsageRestrictionManager service", e31);
        }
        try {
            IVivoBpfService.Stub vivoBpfService = ServiceFactoryImpl.getVivoBpfService(context);
            if (vivoBpfService != null) {
                ServiceManager.addService("vivobpf_service", vivoBpfService);
            }
        } catch (Throwable e32) {
            VSlog.e(TAG, "Failure starting VivoBpf service", e32);
        }
    }
}
