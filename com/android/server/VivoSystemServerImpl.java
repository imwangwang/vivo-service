package com.android.server;

import android.app.CrossDeviceManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.ServiceManager;
import android.util.TimingsTraceLog;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.anr.ANRManagerService;
import com.android.server.biometrics.sensors.fingerprint.AnalysisService;
import com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService;
import com.android.server.display.VivoDisplayStateService;
import com.android.server.hangvivodebug.HangVivoDebugConfig;
import com.android.server.inputmethod.VivoInputMethodManagerServiceImpl;
import com.android.server.media.VivoMediaResourceService;
import com.android.server.wm.CrossDeviceService;
import com.android.server.wm.VivoCastManagerService;
import com.vivo.services.ServiceFactoryImpl;
import com.vivo.services.aod.AodManagerService;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.game.GameManagerService;
import com.vivo.services.nps.statistics.SystemStateMonitor;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.RmsInjectorImpl;
import vivo.util.CastLog;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoSystemServerImpl implements IVivoSystemServer {
    private static final String TAG = "VivoSystemServer";
    private Context mContext;
    private SystemServiceManager mSystemServiceManager;
    private VivoDisplayStateService mVivoDisplayStateService;
    private static final String SYSTEM_SERVER_TIMING_TAG = "VivoSystemServerTiming";
    private static final TimingsTraceLog BOOT_TIMINGS_TRACE_LOG = new TimingsTraceLog(SYSTEM_SERVER_TIMING_TAG, 524288);

    public VivoSystemServerImpl(SystemServiceManager systemServiceManager, Context context) {
        this.mSystemServiceManager = systemServiceManager;
        this.mContext = context;
    }

    public void startConfigurationManagerService(Context context) {
        try {
            ServiceManager.addService("configuration_service", ServiceFactoryImpl.getConfigurationManagerService(context));
        } catch (Throwable th) {
            VSlog.e(TAG, "starting ConfigurationManagerService failed");
        }
    }

    public void startCoreServices() {
        RmsInjectorImpl.getInstance().startCoreServices();
        try {
            this.mSystemServiceManager.startService(GameManagerService.Lifecycle.class);
        } catch (Throwable e) {
            reportWtf("starting ShaderManagerService", e);
        }
    }

    public void startOtherServices() {
        RmsInjectorImpl.getInstance().startOtherServices();
    }

    public void startCastService(ActivityManagerService ams) {
        CastLog.D("VivoDisplay", "start VivoCastManagerService!");
        try {
            VivoCastManagerService castService = ((VivoCastManagerService.Lifecycle) this.mSystemServiceManager.startService(VivoCastManagerService.Lifecycle.class)).getService();
            castService.systemReady(ams);
        } catch (Exception e) {
            CastLog.E("VivoDisplay", "starting VivoCastManagerService failed ", e);
        }
        if (CrossDeviceManager.SUPPORT_MICROSOFT_LTW) {
            CastLog.D("VivoDisplay", "start CrossDeviceService!");
            ServiceManager.addService("cross_device_service", new CrossDeviceService(this.mContext, ams.mActivityTaskManager));
        }
    }

    public void startFingerprintRelativeServiceIfNeed(int factoryTestMode) {
        PackageManager packageManager = this.mContext.getPackageManager();
        if (packageManager.hasSystemFeature("android.hardware.fingerprint")) {
            this.mSystemServiceManager.startService(FingerprintUiManagerService.class);
            if (factoryTestMode != 1) {
                this.mSystemServiceManager.startService(AnalysisService.class);
            }
        }
    }

    public void onSystemReady() {
    }

    public void startHangVivoConfigService() {
        VSlog.w(TAG, "start to HangVivoDebugConfig");
        HangVivoDebugConfig.getInstance().init(this.mContext);
    }

    private void reportWtf(String msg, Throwable e) {
        VSlog.w(TAG, "***********************************************");
        VSlog.wtf(TAG, "BOOT FAILURE " + msg, e);
    }

    public void startVgcManagerService(Context context) {
        try {
            ServiceManager.addService("vgc_service", ServiceFactoryImpl.getVgcManagerService(context));
        } catch (Throwable e) {
            reportWtf("starting startVgcManagerService", e);
        }
        try {
            this.mSystemServiceManager.startService("com.vivo.services.vgc.cbs.VivoCbsService");
        } catch (Throwable e2) {
            reportWtf("starting cbs_service", e2);
        }
    }

    public void startNetworkAssistanceService(Context context) {
        try {
            ServiceManager.addService("vivo_network_assistance", ServiceFactoryImpl.getVivoNetworkAssistanceService(context));
        } catch (Throwable th) {
            VSlog.e(TAG, "starting network_assistance failed");
        }
    }

    public void startDisplayStateService() {
        try {
            this.mVivoDisplayStateService = (VivoDisplayStateService) this.mSystemServiceManager.startService(VivoDisplayStateService.class);
        } catch (Throwable th) {
        }
    }

    public void makeDisplayStateServiceReady() {
        try {
            this.mVivoDisplayStateService.systemReady();
        } catch (Throwable th) {
        }
    }

    public void startAutoRecoverService(ActivityManagerService ams) {
        traceBeginAndSlog("startAutoRecoverService");
        SystemAutoRecoverService systemAutoRecoverService = (SystemAutoRecoverService) this.mSystemServiceManager.startService(SystemAutoRecoverService.class);
        systemAutoRecoverService.setAms(ams);
        traceEnd();
    }

    private static void traceBeginAndSlog(String name) {
        VSlog.i(TAG, name);
        BOOT_TIMINGS_TRACE_LOG.traceBegin(name);
    }

    private static void traceEnd() {
        BOOT_TIMINGS_TRACE_LOG.traceEnd();
    }

    public void startBootstrapServices() {
        QoSInjectorImpl.getInstance().setEnableQoS(false);
    }

    public void startMediaResourceService(Context context) {
        try {
            ServiceManager.addService(VivoMediaResourceService.SERVICE_NAME, new VivoMediaResourceService(context));
        } catch (Throwable th) {
        }
    }

    public void startANRManagerService(Context context, ActivityManagerService mActivityManagerService) {
        traceBeginAndSlog("StartANRManager");
        try {
            ServiceManager.addService("vivo_anrmanager", new ANRManagerService(context, mActivityManagerService));
            mActivityManagerService.initANRManager();
        } catch (Throwable e) {
            reportWtf("starting ANR Manager", e);
        }
        traceEnd();
    }

    public void startSecInputMethodManagerService() {
        VivoInputMethodManagerServiceImpl.Lifecycle secureLifecycle = new VivoInputMethodManagerServiceImpl.Lifecycle(this.mContext);
        secureLifecycle.setSecFlag(true);
        if (secureLifecycle.getService() != null && secureLifecycle.getService().getVivoInjectInstance() != null) {
            if (!VivoInputMethodManagerServiceImpl.mHasSecureIME) {
                VSlog.d(TAG, "startSecInputMethodManagerService interrupted!");
                return;
            }
        }
        this.mSystemServiceManager.startService(secureLifecycle);
    }

    public void spawnMonitorThread() {
        traceBeginAndSlog("spawnMonitorThread");
        SystemStateMonitor monitor = new SystemStateMonitor(this.mContext);
        monitor.start();
        traceEnd();
    }

    public void startAodManagerService() {
        try {
            AodManagerService.Lifecycle.startService(this.mSystemServiceManager);
        } catch (Throwable e) {
            reportWtf("starting AodManagerService", e);
        }
    }
}
