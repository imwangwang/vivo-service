package com.android.server;

import android.app.AlarmManager;
import android.app.backup.IFullBackupRestoreObserver;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.IPackageManager;
import android.content.pm.PackageManager;
import android.hardware.SensorManager;
import android.hardware.display.DisplayManagerInternal;
import android.os.Handler;
import android.os.IBinder;
import android.os.UserManager;
import android.util.NtpTrustedTime;
import android.view.RemoteAnimationAdapter;
import com.android.server.DropBoxManagerService;
import com.android.server.accessibility.IVivoAccessibilityEnhanceManager;
import com.android.server.accessibility.IVivoAccessibilityManagerService;
import com.android.server.accessibility.VivoAccessibilityEnhanceManager;
import com.android.server.accessibility.VivoAccessibilityManagerServiceImpl;
import com.android.server.am.ActiveServices;
import com.android.server.am.ActivityManagerService;
import com.android.server.am.BatteryStatsService;
import com.android.server.am.FreezeStateHelperImpl;
import com.android.server.am.IVivoActiveService;
import com.android.server.am.IVivoActivityManagerShellCommand;
import com.android.server.am.IVivoAms;
import com.android.server.am.IVivoAppExitInfoTracker;
import com.android.server.am.IVivoBatteryStatsService;
import com.android.server.am.IVivoBroadcastQueueModern;
import com.android.server.am.IVivoContentProviderHelper;
import com.android.server.am.IVivoOomAdjuster;
import com.android.server.am.IVivoProcessErrorStateRecord;
import com.android.server.am.IVivoProcessList;
import com.android.server.am.IVivoProcessRecord;
import com.android.server.am.IVivoServiceRecord;
import com.android.server.am.IVivoUserController;
import com.android.server.am.ProcessFreezeManager;
import com.android.server.am.ProcessList;
import com.android.server.am.ProcessRecord;
import com.android.server.am.UserController;
import com.android.server.am.VivoActiveServiceImpl;
import com.android.server.am.VivoActivityManagerShellCommandImpl;
import com.android.server.am.VivoAmsImpl;
import com.android.server.am.VivoAppExitInfoTrackerImpl;
import com.android.server.am.VivoBatteryStatsServiceImpl;
import com.android.server.am.VivoBroadcastQueueModernImpl;
import com.android.server.am.VivoContentProviderHelperImpl;
import com.android.server.am.VivoOomAdjusterImpl;
import com.android.server.am.VivoProcessErrorStateRecordImpl;
import com.android.server.am.VivoProcessListImpl;
import com.android.server.am.VivoProcessRecordImpl;
import com.android.server.am.VivoServiceRecordImpl;
import com.android.server.am.VivoUserControllerImpl;
import com.android.server.am.frozen.FrozenInjectorImpl;
import com.android.server.audio.AudioService;
import com.android.server.audio.IVivoAudioInjector;
import com.android.server.audio.IVivoAudioService;
import com.android.server.audio.IVivoMediaFocusControl;
import com.android.server.audio.MediaFocusControl;
import com.android.server.audio.VivoAudioInjectorImpl;
import com.android.server.audio.VivoAudioServiceImpl;
import com.android.server.audio.VivoMediaFocusControlImpl;
import com.android.server.autofill.IVivoAutofillService;
import com.android.server.autofill.VivoAutofillServiceImpl;
import com.android.server.backup.IVivoAppMetadataBackupWriter;
import com.android.server.backup.IVivoFullBackupEngine;
import com.android.server.backup.IVivoFullBackupRestoreObserverUtils;
import com.android.server.backup.IVivoFullBackupTask;
import com.android.server.backup.IVivoFullBackupUtils;
import com.android.server.backup.IVivoFullRestoreEngine;
import com.android.server.backup.IVivoFullRestoreEngineThread;
import com.android.server.backup.IVivoPerformAdbBackupTask;
import com.android.server.backup.IVivoPerformAdbRestoreTask;
import com.android.server.backup.IVivoRestoreUtils;
import com.android.server.backup.IVivoTarBackupReader;
import com.android.server.backup.IVivoTrampoline;
import com.android.server.backup.IVivoUserBackupManagerService;
import com.android.server.backup.UserBackupManagerService;
import com.android.server.backup.VivoAppMetadataBackupWriterImpl;
import com.android.server.backup.VivoFullBackupEngineImpl;
import com.android.server.backup.VivoFullBackupRestoreObserverUtilsImpl;
import com.android.server.backup.VivoFullBackupTaskImpl;
import com.android.server.backup.VivoFullBackupUtilsImpl;
import com.android.server.backup.VivoFullRestoreEngineImpl;
import com.android.server.backup.VivoFullRestoreEngineThreadImpl;
import com.android.server.backup.VivoPerformAdbBackupTaskImpl;
import com.android.server.backup.VivoPerformAdbRestoreTaskImpl;
import com.android.server.backup.VivoRestoreUtilsImpl;
import com.android.server.backup.VivoTarBackupReaderImpl;
import com.android.server.backup.VivoTrampolineImpl;
import com.android.server.backup.VivoUserBackupManagerServiceImpl;
import com.android.server.biometrics.AuthService;
import com.android.server.biometrics.IVivoAuthService;
import com.android.server.biometrics.VivoAuthService;
import com.android.server.biometrics.log.BiometricContext;
import com.android.server.biometrics.sensors.face.FaceService;
import com.android.server.biometrics.sensors.face.IVivoFaceService;
import com.android.server.biometrics.sensors.face.VivoFaceServiceImpl;
import com.android.server.biometrics.sensors.fingerprint.FingerprintService;
import com.android.server.biometrics.sensors.fingerprint.IVivoFingerprintService;
import com.android.server.biometrics.sensors.fingerprint.VivoFingerprintService;
import com.android.server.biometrics.sensors.fingerprint.aidl.FingerprintProvider;
import com.android.server.biometrics.sensors.fingerprint.aidl.IVivoFingerprintProvider;
import com.android.server.biometrics.sensors.fingerprint.aidl.VivoFingerprintProvider;
import com.android.server.biometrics.sensors.fingerprint.hidl.Hidl2AidlVivoFingerprintProviderAdapter;
import com.android.server.clipboard.ClipboardService;
import com.android.server.clipboard.IVivoClipboardService;
import com.android.server.clipboard.VivoClipboardServiceImpl;
import com.android.server.connectivity.IVivoNetdEventListenerService;
import com.android.server.connectivity.IVivoVpn;
import com.android.server.connectivity.NetdEventListenerService;
import com.android.server.connectivity.VivoNetdEventListenerServiceImpl;
import com.android.server.connectivity.VivoVpnImpl;
import com.android.server.connectivity.Vpn;
import com.android.server.content.IVivoSyncManager;
import com.android.server.content.SyncManager;
import com.android.server.content.VivoSyncManagerImpl;
import com.android.server.devicepolicy.DevicePolicyManagerService;
import com.android.server.devicepolicy.IVivoCustomDpms;
import com.android.server.devicepolicy.VivoCustomDpmsImpl;
import com.android.server.devicestate.IVivoDeviceStateManagerService;
import com.android.server.devicestate.VivoDeviceStateManagerService;
import com.android.server.display.ColorFade;
import com.android.server.display.DisplayManagerService;
import com.android.server.display.DisplayPowerController;
import com.android.server.display.DisplayPowerState;
import com.android.server.display.IVivoColorFade;
import com.android.server.display.IVivoDisplayICInjector;
import com.android.server.display.IVivoDisplayManagerService;
import com.android.server.display.IVivoDisplayPowerController;
import com.android.server.display.IVivoDisplayPowerState;
import com.android.server.display.IVivoLocalDisplayAdapter;
import com.android.server.display.IVivoLocalDisplayDevice;
import com.android.server.display.IVivoLogicalDisplay;
import com.android.server.display.IVivoRampAnimator;
import com.android.server.display.IVivoVirtualDisplayAdapter;
import com.android.server.display.LocalDisplayAdapter;
import com.android.server.display.LogicalDisplay;
import com.android.server.display.RampAnimator;
import com.android.server.display.VirtualDisplayAdapter;
import com.android.server.display.VivoColorFadeImpl;
import com.android.server.display.VivoDisplayICInjectorImpl;
import com.android.server.display.VivoDisplayManagerServiceImpl;
import com.android.server.display.VivoDisplayPowerControllerImpl;
import com.android.server.display.VivoDisplayPowerStateImpl;
import com.android.server.display.VivoLocalDisplayAdapterImpl;
import com.android.server.display.VivoLocalDisplayDeviceImpl;
import com.android.server.display.VivoLogicalDisplayImpl;
import com.android.server.display.VivoRampAnimatorImpl;
import com.android.server.display.VivoVirtualDisplayAdapterImpl;
import com.android.server.display.color.ColorDisplayService;
import com.android.server.display.color.IVivoColorDisplayService;
import com.android.server.display.color.VivoColorDisplayServiceImpl;
import com.android.server.input.IVivoInputManagerService;
import com.android.server.input.IVivoWindowManagerCallbacks;
import com.android.server.input.InputManagerService;
import com.android.server.input.NativeInputManagerService;
import com.android.server.input.VivoInputManagerServiceImpl;
import com.android.server.inputmethod.IVivoInputMethodManagerService;
import com.android.server.inputmethod.IVivoInputMethodManagerServiceLifecycle;
import com.android.server.inputmethod.InputMethodManagerService;
import com.android.server.inputmethod.VivoInputMethodManagerServiceImpl;
import com.android.server.inputmethod.VivoInputMethodManagerServiceLifecycleImpl;
import com.android.server.job.IVivoJobSchedulerService;
import com.android.server.job.VivoJobSchedulerServiceImpl;
import com.android.server.lights.IVivoLightImpl;
import com.android.server.lights.LightsService;
import com.android.server.lights.VivoLightImplImpl;
import com.android.server.location.IVivoLocationManagerService;
import com.android.server.location.LocationManagerService;
import com.android.server.location.VivoLocationManagerServiceImpl;
import com.android.server.location.gnss.IVivoGnssConfiguration;
import com.android.server.location.gnss.IVivoGnssLocationProvider;
import com.android.server.location.gnss.IVivoGnssNmeaProvider;
import com.android.server.location.gnss.IVivoGnssStatusProvider;
import com.android.server.location.gnss.IVivoGnssVisibilityControl;
import com.android.server.location.gnss.VivoGnssConfiguration;
import com.android.server.location.gnss.VivoGnssLocationProviderImpl;
import com.android.server.location.gnss.VivoGnssNmeaProviderImpl;
import com.android.server.location.gnss.VivoGnssStatusProviderImpl;
import com.android.server.location.gnss.VivoGnssVisibilityControlImpl;
import com.android.server.location.provider.IVivoLocationProviderManager;
import com.android.server.location.provider.VivoLocationProviderManagerImpl;
import com.android.server.lockmonitor.IVivoFrameworkLockMonitor;
import com.android.server.locksettings.IVivoLockSettingsService;
import com.android.server.locksettings.IVivoLockSettingsShellCommand;
import com.android.server.locksettings.IVivoLockSettingsStorage;
import com.android.server.locksettings.IVivoLockSettingsStrongAuth;
import com.android.server.locksettings.IVivoSyntheticPasswordManager;
import com.android.server.locksettings.LockSettingsService;
import com.android.server.locksettings.LockSettingsStorage;
import com.android.server.locksettings.LockSettingsStrongAuth;
import com.android.server.locksettings.SyntheticPasswordManager;
import com.android.server.locksettings.VivoLockSettingsServiceImpl;
import com.android.server.locksettings.VivoLockSettingsShellCommandImpl;
import com.android.server.locksettings.VivoLockSettingsStorageImpl;
import com.android.server.locksettings.VivoLockSettingsStrongAuthImpl;
import com.android.server.locksettings.VivoSyntheticPasswordManagerImpl;
import com.android.server.media.IVivoMediaSessionService;
import com.android.server.media.MediaSessionService;
import com.android.server.media.VivoMediaSessionServiceImpl;
import com.android.server.net.IVivoNetworkPolicyManagerService;
import com.android.server.net.IVivoNetworkStatsServiceWrapper;
import com.android.server.net.NetworkManagementService;
import com.android.server.net.NetworkPolicyManagerService;
import com.android.server.net.VivoNetworkPolicyManagerServiceImpl;
import com.android.server.net.VivoNetworkStatsServiceWrapper;
import com.android.server.net.watchlist.IVivoNetworkWatchlistService;
import com.android.server.net.watchlist.VivoNetworkWatchlistServiceImpl;
import com.android.server.networktime.IVivoNetworkTimeUpdateService;
import com.android.server.networktime.VivoNetworkTimeUpdateServiceImpl;
import com.android.server.notification.ConditionProviders;
import com.android.server.notification.IVivoConditionProviders;
import com.android.server.notification.IVivoGroupHelper;
import com.android.server.notification.IVivoNotificationManagerService;
import com.android.server.notification.IVivoPreferencesHelper;
import com.android.server.notification.IVivoRankingHelper;
import com.android.server.notification.IVivoValidateNotificationPeople;
import com.android.server.notification.IVivoZenModeFiltering;
import com.android.server.notification.IVivoZenModeHelper;
import com.android.server.notification.NotificationAttentionHelper;
import com.android.server.notification.NotificationManagerService;
import com.android.server.notification.PreferencesHelper;
import com.android.server.notification.RankingHandler;
import com.android.server.notification.RankingHelper;
import com.android.server.notification.VivoConditionProvidersImpl;
import com.android.server.notification.VivoGroupHelperImpl;
import com.android.server.notification.VivoNotificationManagerServiceImpl;
import com.android.server.notification.VivoPermissionHelperImpl;
import com.android.server.notification.VivoPreferencesHelperImpl;
import com.android.server.notification.VivoRankingHelperImpl;
import com.android.server.notification.VivoValidateNotificationPeopleImpl;
import com.android.server.notification.VivoZenModeFilteringImpl;
import com.android.server.notification.VivoZenModeHelperImpl;
import com.android.server.notification.ZenModeFiltering;
import com.android.server.notification.ZenModeHelper;
import com.android.server.pm.IVivoComponentResolver;
import com.android.server.pm.IVivoOtaDexoptService;
import com.android.server.pm.IVivoPackageInstallerSession;
import com.android.server.pm.IVivoPms;
import com.android.server.pm.IVivoUserDataPreparer;
import com.android.server.pm.PackageInstallerSession;
import com.android.server.pm.PackageManagerService;
import com.android.server.pm.VivoComponentResolverImpl;
import com.android.server.pm.VivoOtaDexoptServiceImpl;
import com.android.server.pm.VivoPackageInstallerSessionImpl;
import com.android.server.pm.VivoPmsImpl;
import com.android.server.pm.VivoUserDataPreparerImpl;
import com.android.server.pm.permission.IVivoOneTimePermissionUserManager;
import com.android.server.pm.permission.IVivoPermission;
import com.android.server.pm.permission.PermissionManagerServiceInternal;
import com.android.server.pm.permission.VivoOneTimePermissionUserManagerImpl;
import com.android.server.pm.permission.VivoPermissionImpl;
import com.android.server.policy.IVivoPhoneWindowManager;
import com.android.server.policy.PhoneWindowManager;
import com.android.server.policy.VivoPhoneWindowManagerImpl;
import com.android.server.policy.WindowManagerPolicy;
import com.android.server.policy.keyguard.IVivoKeyguardServiceDelegate;
import com.android.server.policy.keyguard.KeyguardServiceDelegate;
import com.android.server.policy.keyguard.VivoKeyguardServiceDelegateImpl;
import com.android.server.power.IVivoNotifier;
import com.android.server.power.IVivoPowerManagerService;
import com.android.server.power.IVivoShutdownThread;
import com.android.server.power.IVivoWakeLock;
import com.android.server.power.PowerManagerService;
import com.android.server.power.ShutdownThread;
import com.android.server.power.VivoNotifierImpl;
import com.android.server.power.VivoPowerManagerServiceImpl;
import com.android.server.power.VivoShutdownThreadImpl;
import com.android.server.power.VivoWakeLockImpl;
import com.android.server.power.stats.VivoBatteryStats;
import com.android.server.securecheck.IVivoSecureCheckService;
import com.android.server.securecheck.VivoSecureCheckServiceImpl;
import com.android.server.servicewatcher.IVivoCurrentUserServiceSupplier;
import com.android.server.servicewatcher.IVivoServiceWatcher;
import com.android.server.servicewatcher.VivoCurrentUserServiceSupplierImpl;
import com.android.server.servicewatcher.VivoServiceWatcherImpl;
import com.android.server.statusbar.IVivoStatusBarManagerService;
import com.android.server.statusbar.StatusBarManagerService;
import com.android.server.statusbar.VivoStatusBarManagerServiceImpl;
import com.android.server.textclassifier.IVivoTextClassificationManagerService;
import com.android.server.textclassifier.VivoTextClassificationManagerService;
import com.android.server.timedetector.NetworkTimeUpdateService;
import com.android.server.trust.IVivoTrustManagerService;
import com.android.server.trust.TrustManagerService;
import com.android.server.trust.VivoTrustManagerServiceImpl;
import com.android.server.twilight.IVivoTwilightService;
import com.android.server.twilight.TwilightService;
import com.android.server.twilight.VivoTwilightServiceImpl;
import com.android.server.uri.IVivoUriGrantsManagerService;
import com.android.server.uri.VivoUriGrantsManagerServiceImpl;
import com.android.server.usb.IVivoUsbDeviceManager;
import com.android.server.usb.IVivoUsbHandler;
import com.android.server.usb.IVivoUsbHandlerLegacy;
import com.android.server.usb.IVivoUsbHostManager;
import com.android.server.usb.UsbDeviceManager;
import com.android.server.usb.VivoUsbDeviceManagerImpl;
import com.android.server.usb.VivoUsbHandlerImpl;
import com.android.server.usb.VivoUsbHandlerLegacyImpl;
import com.android.server.usb.VivoUsbHostManagerImpl;
import com.android.server.vibrator.IVivoVibratorService;
import com.android.server.vibrator.VivoVibratorServiceImpl;
import com.android.server.wallpaper.IVivoWallpaperManagerService;
import com.android.server.wallpaper.VivoWallpaperManagerServiceImpl;
import com.android.server.wallpaper.WallpaperManagerService;
import com.android.server.wm.ActivityClientController;
import com.android.server.wm.ActivityRecord;
import com.android.server.wm.ActivityStarter;
import com.android.server.wm.ActivityTaskManagerService;
import com.android.server.wm.ActivityTaskSupervisor;
import com.android.server.wm.AppTransition;
import com.android.server.wm.BackgroundActivityStartController;
import com.android.server.wm.DisplayContent;
import com.android.server.wm.DisplayPolicy;
import com.android.server.wm.DisplayRotation;
import com.android.server.wm.DragState;
import com.android.server.wm.IVivoActivityClientController;
import com.android.server.wm.IVivoActivityMetricsLogger;
import com.android.server.wm.IVivoActivityRecord;
import com.android.server.wm.IVivoActivityStarter;
import com.android.server.wm.IVivoActivityTaskManagerService;
import com.android.server.wm.IVivoActivityTaskSupervisor;
import com.android.server.wm.IVivoAppTransition;
import com.android.server.wm.IVivoAppTransitionController;
import com.android.server.wm.IVivoAsyncRotationController;
import com.android.server.wm.IVivoBackgroundActivityStartController;
import com.android.server.wm.IVivoCloneAppManagerService;
import com.android.server.wm.IVivoDisplayContent;
import com.android.server.wm.IVivoDisplayPolicy;
import com.android.server.wm.IVivoDisplayRotation;
import com.android.server.wm.IVivoDragState;
import com.android.server.wm.IVivoEnsureActivitiesVisibleHelper;
import com.android.server.wm.IVivoFoldRebootUtil;
import com.android.server.wm.IVivoGfxDisplayWms;
import com.android.server.wm.IVivoImmersiveModeConfirmation;
import com.android.server.wm.IVivoKeyguardController;
import com.android.server.wm.IVivoRecentTasks;
import com.android.server.wm.IVivoRecentsAnimationController;
import com.android.server.wm.IVivoRemoteAnimationController;
import com.android.server.wm.IVivoRootWindowContainer;
import com.android.server.wm.IVivoScreenRotationAnimation;
import com.android.server.wm.IVivoSession;
import com.android.server.wm.IVivoTask;
import com.android.server.wm.IVivoTaskDisplayArea;
import com.android.server.wm.IVivoTaskFragment;
import com.android.server.wm.IVivoTaskTapPointerEventListener;
import com.android.server.wm.IVivoTransition;
import com.android.server.wm.IVivoUpdateInputForAllWindowsConsumer;
import com.android.server.wm.IVivoWOC;
import com.android.server.wm.IVivoWechatScan;
import com.android.server.wm.IVivoWindowManagerShellCommand;
import com.android.server.wm.IVivoWindowProcessController;
import com.android.server.wm.IVivoWindowState;
import com.android.server.wm.IVivoWindowSurfaceController;
import com.android.server.wm.IVivoWms;
import com.android.server.wm.KeyguardController;
import com.android.server.wm.RecentsAnimationController;
import com.android.server.wm.RootWindowContainer;
import com.android.server.wm.Task;
import com.android.server.wm.TaskDisplayArea;
import com.android.server.wm.VivoActivityClientControllerImpl;
import com.android.server.wm.VivoActivityMetricsLoggerImpl;
import com.android.server.wm.VivoActivityRecordImpl;
import com.android.server.wm.VivoActivityStarterImpl;
import com.android.server.wm.VivoActivityTaskManagerServiceImpl;
import com.android.server.wm.VivoActivityTaskSupervisorImpl;
import com.android.server.wm.VivoAppTransitionControllerImpl;
import com.android.server.wm.VivoAppTransitionImpl;
import com.android.server.wm.VivoAsyncRotationControllerImpl;
import com.android.server.wm.VivoBackgroundActivityStartControllerImpl;
import com.android.server.wm.VivoCloneAppManagerServiceImpl;
import com.android.server.wm.VivoDisplayContentImpl;
import com.android.server.wm.VivoDisplayPolicyImpl;
import com.android.server.wm.VivoDisplayRotationImpl;
import com.android.server.wm.VivoDragStateImpl;
import com.android.server.wm.VivoEnsureActivitiesVisibleHelperImpl;
import com.android.server.wm.VivoFoldRebootUtilImpl;
import com.android.server.wm.VivoGfxDisplayWmsImpl;
import com.android.server.wm.VivoImmersiveModeConfirmationImpl;
import com.android.server.wm.VivoInputWindowCallbacksImpl;
import com.android.server.wm.VivoKeyguardControllerImpl;
import com.android.server.wm.VivoRecentTasksImpl;
import com.android.server.wm.VivoRecentsAnimationControllerImpl;
import com.android.server.wm.VivoRemoteAnimationControllerImpl;
import com.android.server.wm.VivoRootWindowContainerImpl;
import com.android.server.wm.VivoScreenRotationAnimationImpl;
import com.android.server.wm.VivoSessionImpl;
import com.android.server.wm.VivoStatsInServerImpl;
import com.android.server.wm.VivoTaskDisplayAreaImpl;
import com.android.server.wm.VivoTaskFragmentImpl;
import com.android.server.wm.VivoTaskImpl;
import com.android.server.wm.VivoTaskTapPointerEventListenerImpl;
import com.android.server.wm.VivoTransitionImpl;
import com.android.server.wm.VivoUpdateInputForAllWindowsConsumerImpl;
import com.android.server.wm.VivoWOCImpl;
import com.android.server.wm.VivoWechatScanImpl;
import com.android.server.wm.VivoWindowManagerShellCommandImpl;
import com.android.server.wm.VivoWindowStateImpl;
import com.android.server.wm.VivoWindowSurfaceControllerImpl;
import com.android.server.wm.VivoWmsImpl;
import com.android.server.wm.WindowManagerService;
import com.android.server.wm.WindowManagerShellCommand;
import com.android.server.wm.WindowProcessController;
import com.android.server.wm.WindowState;
import com.vivo.services.game.GameInjectorImpl;
import com.vivo.services.proxy.VivoProxyImpl;
import com.vivo.services.qos.QoSInjectorImpl;
import com.vivo.services.rms.RmsInjectorImpl;
import com.vivo.services.rms.sp.SpManagerImpl;
import com.vivo.services.vpivot.VivoPivotImpl;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class VivoSystemServiceFactoryImpl extends VivoSystemServiceFactory {
    public IVivoBinderService getVivoBinderService() {
        return VivoBinderServiceImpl.getInstance();
    }

    public IVivoActiveService createVivoActiveServicesImpl(ActiveServices activeServices) {
        IVivoActiveService vivoActiveService = new VivoActiveServiceImpl(activeServices);
        return vivoActiveService;
    }

    public IVivoServiceRecord createVivoServiceRecordImpl() {
        IVivoServiceRecord vivoServiceRecord = new VivoServiceRecordImpl();
        return vivoServiceRecord;
    }

    public IVivoSyncManager createVivoSyncManagerImpl(SyncManager syncManager, Context ctx) {
        IVivoSyncManager vivoSyncManager = new VivoSyncManagerImpl(syncManager, ctx);
        return vivoSyncManager;
    }

    public IVivoTask createVivoTaskImpl(Task task, ActivityTaskManagerService atmService) {
        IVivoTask vivoTask = new VivoTaskImpl(task, atmService);
        return vivoTask;
    }

    public IVivoActivityTaskSupervisor createVivoActivityTaskSupervisorImpl(ActivityTaskSupervisor supervisor, ActivityTaskManagerService service) {
        IVivoActivityTaskSupervisor vivoActivityTaskSupervisor = new VivoActivityTaskSupervisorImpl(supervisor, service);
        return vivoActivityTaskSupervisor;
    }

    public IVivoPms createVivoPms(PackageManagerService pms, Context context, PermissionManagerServiceInternal permissionManager) {
        IVivoPms vivoPms = new VivoPmsImpl(pms, context, permissionManager);
        return vivoPms;
    }

    public IVivoPackageInstallerSession createVivoPackageInstallerSession(PackageManagerService pms, PackageInstallerSession pis, Context context, Handler handler) {
        IVivoPackageInstallerSession vivoPackageInstallerSession = new VivoPackageInstallerSessionImpl(pms, pis, context, handler);
        return vivoPackageInstallerSession;
    }

    public IVivoUserController createVivoUserController(UserController userController) {
        IVivoUserController vivoUserController = new VivoUserControllerImpl(userController);
        return vivoUserController;
    }

    public IVivoUserDataPreparer createVivoUserDataPreparer() {
        return VivoUserDataPreparerImpl.getInstance();
    }

    public IVivoWms createVivoWms(WindowManagerService wms) {
        IVivoWms vivoWms = new VivoWmsImpl(wms);
        return vivoWms;
    }

    public IVivoDisplayContent createVivoDisplayContent(DisplayContent displayContent, WindowManagerService wmService) {
        IVivoDisplayContent vivoDisplayContent = new VivoDisplayContentImpl(displayContent, wmService);
        return vivoDisplayContent;
    }

    public IVivoWOC createVivoWOCImpl(ActivityTaskManagerService service) {
        IVivoWOC woc = new VivoWOCImpl(service);
        return woc;
    }

    public IVivoInputManagerService createVivoInputManagerService(Context context, Handler handler, InputManagerService inputManagerService, NativeInputManagerService nativeIMS) {
        IVivoInputManagerService vivoInputManagerService = new VivoInputManagerServiceImpl(context, handler, inputManagerService, nativeIMS);
        return vivoInputManagerService;
    }

    public IVivoWindowManagerCallbacks createVivoWindowManagerCallbacks(WindowManagerService service) {
        IVivoWindowManagerCallbacks vivoWindowManagerCallbacks = new VivoInputWindowCallbacksImpl(service);
        return vivoWindowManagerCallbacks;
    }

    public IVivoAms createVivoAms(ActivityManagerService ams, Context ctx, ProcessList processList) {
        IVivoAms vivoAms = new VivoAmsImpl(ams, ctx, processList);
        return vivoAms;
    }

    public IVivoProcessList createVivoProcessList(ProcessList processList) {
        IVivoProcessList vivoProcessList = new VivoProcessListImpl(processList);
        return vivoProcessList;
    }

    public IVivoActivityTaskManagerService createVivoActivityTaskManagerService(ActivityTaskManagerService atm) {
        IVivoActivityTaskManagerService vivoAtm = new VivoActivityTaskManagerServiceImpl(atm);
        return vivoAtm;
    }

    public IVivoActivityRecord createVivoActivityRecord(ActivityRecord activityRecord, ActivityTaskManagerService atmService, ComponentName activityComponent) {
        IVivoActivityRecord vivoActivityRecord = new VivoActivityRecordImpl(activityRecord, atmService, activityComponent);
        return vivoActivityRecord;
    }

    public IVivoActivityStarter createVivoActivityStarterImpl(ActivityStarter activityStarter, ActivityTaskManagerService service, ActivityTaskSupervisor supervisor, Context ctx) {
        IVivoActivityStarter vivoActivityStarter = new VivoActivityStarterImpl(activityStarter, service, supervisor, ctx);
        return vivoActivityStarter;
    }

    public IVivoActiveService createVivoActiverServiceImpl(ActiveServices activeServices) {
        IVivoActiveService vivoActiveService = new VivoActiveServiceImpl(activeServices);
        return vivoActiveService;
    }

    public IVivoRecentTasks createVivoRecentTasks() {
        IVivoRecentTasks vivoRecentTasks = new VivoRecentTasksImpl();
        return vivoRecentTasks;
    }

    public IVivoBackgroundActivityStartController createVivoBackgroundActivityStartControllerImpl(BackgroundActivityStartController basc, ActivityTaskManagerService service, ActivityTaskSupervisor supervisor, Context ctx) {
        IVivoBackgroundActivityStartController vbasc = new VivoBackgroundActivityStartControllerImpl(basc, service, supervisor, ctx);
        return vbasc;
    }

    public IVivoDbms createVivoDbms(DropBoxManagerService.DropBoxManagerBroadcastHandler mHandler) {
        IVivoDbms vivoDbms = new VivoDbmsImpl(mHandler);
        return vivoDbms;
    }

    public IVivoUiModeMgrService createVivoUiModeMgrService(UiModeManagerService uiModeManagerService) {
        IVivoUiModeMgrService vivoUiModeMgrService = new VivoUiModeMgrServiceImpl(uiModeManagerService);
        return vivoUiModeMgrService;
    }

    public IVivoActivityManagerShellCommand createVivoAmsCommand() {
        IVivoActivityManagerShellCommand vivoAmsCommand = new VivoActivityManagerShellCommandImpl();
        return vivoAmsCommand;
    }

    public IVivoSystemServer createVivoSystemServer(SystemServiceManager systemServiceManager, Context context) {
        IVivoSystemServer vivoSystemServer = new VivoSystemServerImpl(systemServiceManager, context);
        return vivoSystemServer;
    }

    public IVivoAppTransition createVivoAppTransition(AppTransition appTransition) {
        IVivoAppTransition vivoAppTransition = new VivoAppTransitionImpl(appTransition);
        return vivoAppTransition;
    }

    public IVivoAppTransitionController createVivoAppTransitionController() {
        IVivoAppTransitionController vivoAppTransitionController = new VivoAppTransitionControllerImpl();
        return vivoAppTransitionController;
    }

    public IVivoStatusBarManagerService createVivoStatusBarManagerService(StatusBarManagerService statusbarMgrService) {
        IVivoStatusBarManagerService vivoStatusBarManagerService = new VivoStatusBarManagerServiceImpl(statusbarMgrService);
        return vivoStatusBarManagerService;
    }

    public IVivoRecentsAnimationController createVivoRecentsAnimationController(RecentsAnimationController controller, WindowManagerService wms, int displayId) {
        IVivoRecentsAnimationController vivoRecentsAnimationController = new VivoRecentsAnimationControllerImpl(controller, wms, displayId);
        return vivoRecentsAnimationController;
    }

    public IVivoRemoteAnimationController createVivoRemoteAnimationController(RemoteAnimationAdapter adapter, WindowManagerService wms) {
        IVivoRemoteAnimationController vivoRemoteAnimationController = new VivoRemoteAnimationControllerImpl(adapter, wms);
        return vivoRemoteAnimationController;
    }

    public IVivoNetworkManagementService createVivoNetworkManagementService(NetworkManagementService networkManagementService, Context context) {
        IVivoNetworkManagementService vivoNetworkManagementService = new VivoNetworkManagementServiceImpl(networkManagementService, context);
        return vivoNetworkManagementService;
    }

    public IVivoRmsInjector createVivoRmsInjector() {
        return RmsInjectorImpl.getInstance();
    }

    public IVivoSpManager createVivoSpManager() {
        return SpManagerImpl.getInstance();
    }

    public IVivoComponentResolver createVivoComponentResolver() {
        IVivoComponentResolver vivoComponentResolver = VivoComponentResolverImpl.getInstance();
        return vivoComponentResolver;
    }

    public IVivoFaceService createVivoFaceService(Context context, FaceService faceService) {
        IVivoFaceService vivoFaceService = new VivoFaceServiceImpl(context, faceService);
        return vivoFaceService;
    }

    public IVivoKeyguardServiceDelegate createVivoKeyguardServiceDelegate(Context context, KeyguardServiceDelegate keyguardServiceDelegate) {
        IVivoKeyguardServiceDelegate idelegate = new VivoKeyguardServiceDelegateImpl(context, keyguardServiceDelegate);
        return idelegate;
    }

    public IVivoCloneAppManagerService createVivoCloneAppManagerService() {
        return VivoCloneAppManagerServiceImpl.getInstance();
    }

    public IVivoContentProviderHelper createVivoContentProviderHelper() {
        IVivoContentProviderHelper vivoContentProviderHelper = new VivoContentProviderHelperImpl();
        return vivoContentProviderHelper;
    }

    public IVivoPowerManagerService createVivoPowerManagerService(Context context, PowerManagerService powerManagerService, DisplayManagerInternal.DisplayPowerRequest displaypowerrequest) {
        IVivoPowerManagerService vivoPowerManagerService = new VivoPowerManagerServiceImpl(context, powerManagerService, displaypowerrequest);
        return vivoPowerManagerService;
    }

    public IVivoWakeLock createVivoWakeLock(int displayId) {
        IVivoWakeLock vivoWakeLock = new VivoWakeLockImpl(displayId);
        return vivoWakeLock;
    }

    public IVivoLightImpl createVivoLightImpl(Context context, LightsService.LightImpl lightImpl) {
        IVivoLightImpl vivoLightImpl = new VivoLightImplImpl(context, lightImpl);
        return vivoLightImpl;
    }

    public IVivoColorFade createVivoColorFade(ColorFade colorFade) {
        IVivoColorFade vivoColorFade = new VivoColorFadeImpl(colorFade);
        return vivoColorFade;
    }

    public IVivoDisplayPowerController createVivoDisplayPowerController(SensorManager sensorManager, DisplayPowerController displaypowercontroller, Context context, Handler handler, IBinder displayToken) {
        IVivoDisplayPowerController vivoDisplayPowerController = new VivoDisplayPowerControllerImpl(sensorManager, displaypowercontroller, context, handler, displayToken);
        return vivoDisplayPowerController;
    }

    public IVivoDisplayPowerState createVivoDisplayPowerState(DisplayPowerState displayPowerState, Context context, Handler handler) {
        IVivoDisplayPowerState vivoDisplayPowerState = new VivoDisplayPowerStateImpl(displayPowerState, context, handler);
        return vivoDisplayPowerState;
    }

    public IVivoLocalDisplayDevice createVivoLocalDisplayDevice(LocalDisplayAdapter.LocalDisplayDevice localDisplayDevice) {
        IVivoLocalDisplayDevice vivoLocalDisplayDevice = new VivoLocalDisplayDeviceImpl(localDisplayDevice);
        return vivoLocalDisplayDevice;
    }

    public IVivoLogicalDisplay createVivoLogicalDisplay(LogicalDisplay display) {
        IVivoLogicalDisplay vivoLogicalDisplay = new VivoLogicalDisplayImpl(display);
        return vivoLogicalDisplay;
    }

    public IVivoBatteryService createVivoBatteryService(BatteryService batteryService) {
        IVivoBatteryService vivoBatteryService = new VivoBatteryServiceImpl(batteryService);
        return vivoBatteryService;
    }

    public IVivoShutdownThread createVivoShutdownThread(ShutdownThread shutdownThread) {
        IVivoShutdownThread vivoShutdownThread = new VivoShutdownThreadImpl(shutdownThread);
        return vivoShutdownThread;
    }

    public IVivoLocalDisplayAdapter createVivoLocalDisplayAdapter(Context context, Handler handler, LocalDisplayAdapter localDisplayAdapter) {
        IVivoLocalDisplayAdapter vivoLocalDisplayAdapter = new VivoLocalDisplayAdapterImpl(context, handler, localDisplayAdapter);
        return vivoLocalDisplayAdapter;
    }

    public IVivoNotifier createVivoNotifier(Context context) {
        IVivoNotifier vivoNotifier = new VivoNotifierImpl(context);
        return vivoNotifier;
    }

    public IVivoImmersiveModeConfirmation createVivoImmersiveModeConfirmation() {
        IVivoImmersiveModeConfirmation vivoImmersiveModeConfirmation = new VivoImmersiveModeConfirmationImpl();
        return vivoImmersiveModeConfirmation;
    }

    public IVivoDisplayPolicy createVivoDisplayPolicy(DisplayPolicy policy, WindowManagerService service, WindowManagerPolicy manager, Context context, Handler handler, boolean isDefaultDisplay) {
        IVivoDisplayPolicy vivoDisplayPolicy = new VivoDisplayPolicyImpl(policy, service, manager, context, handler, isDefaultDisplay);
        return vivoDisplayPolicy;
    }

    public IVivoRampAnimator createVivoRampAnimator(RampAnimator rampanimator, Context context) {
        IVivoRampAnimator vivoRampAnimator = new VivoRampAnimatorImpl(rampanimator, context);
        return vivoRampAnimator;
    }

    public IVivoPhoneWindowManager createVivoPhoneWindowManager(PhoneWindowManager phoneWindowManager, WindowManagerPolicy.WindowManagerFuncs windowManagerFuncs, Context context, Object lock, Handler handler) {
        IVivoPhoneWindowManager vivoPhoneWindowManager = new VivoPhoneWindowManagerImpl(phoneWindowManager, windowManagerFuncs, context, lock, handler);
        return vivoPhoneWindowManager;
    }

    public IVivoMediaFocusControl createVivoMediaFocusControl(MediaFocusControl mfc, Context context) {
        IVivoMediaFocusControl vivoMediaFocusControl = new VivoMediaFocusControlImpl(mfc, context);
        return vivoMediaFocusControl;
    }

    public IVivoMediaSessionService createVivoMediaSessionService(MediaSessionService as, Context context) {
        IVivoMediaSessionService vivoMediaSessionService = new VivoMediaSessionServiceImpl(as, context);
        return vivoMediaSessionService;
    }

    public IVivoClipboardService createVivoClipboardService(ClipboardService service) {
        IVivoClipboardService vivoclipboardservice = new VivoClipboardServiceImpl(service);
        return vivoclipboardservice;
    }

    public IVivoAudioService createVivoAudioService(AudioService as, Context context) {
        IVivoAudioService vivoAudioService = new VivoAudioServiceImpl(as, context);
        return vivoAudioService;
    }

    public IVivoAudioInjector createVivoAudioInjector() {
        return VivoAudioInjectorImpl.getInstance();
    }

    public IVivoAutofillService createVivoAutofillService(Context context) {
        IVivoAutofillService vivoautofillservice = new VivoAutofillServiceImpl(context);
        return vivoautofillservice;
    }

    public IVivoUserBackupManagerService createVivoUserBackupManagerService(Object userBackupManagerService) {
        IVivoUserBackupManagerService vivoUserBackupManagerService = new VivoUserBackupManagerServiceImpl((UserBackupManagerService) userBackupManagerService);
        return vivoUserBackupManagerService;
    }

    public IVivoTrampoline createVivoTrampoline() {
        IVivoTrampoline vivoTrampoline = new VivoTrampolineImpl();
        return vivoTrampoline;
    }

    public IVivoPerformAdbBackupTask createVivoPerformAdbBackupTask(int token, int fd, Object observer) {
        IVivoPerformAdbBackupTask vivoPerformAdbBackupTask = new VivoPerformAdbBackupTaskImpl(token, fd, (IFullBackupRestoreObserver) observer);
        return vivoPerformAdbBackupTask;
    }

    public IVivoFullBackupEngine createVivoFullBackupEngine() {
        IVivoFullBackupEngine vivoFullBackupEngine = new VivoFullBackupEngineImpl();
        return vivoFullBackupEngine;
    }

    public IVivoFullBackupTask createVivoFullBackupTask() {
        IVivoFullBackupTask vivoFullBackupTask = new VivoFullBackupTaskImpl();
        return vivoFullBackupTask;
    }

    public IVivoAppMetadataBackupWriter createVivoAppMetadataBackupWriter() {
        IVivoAppMetadataBackupWriter vivoAppMetadataBackupWriter = new VivoAppMetadataBackupWriterImpl();
        return vivoAppMetadataBackupWriter;
    }

    public IVivoPerformAdbRestoreTask createVivoPerformAdbRestoreTask(int token, int fd) {
        IVivoPerformAdbRestoreTask vivoPerformAdbRestoreTask = new VivoPerformAdbRestoreTaskImpl(token, fd);
        return vivoPerformAdbRestoreTask;
    }

    public IVivoFullRestoreEngine createVivoFullRestoreEngine() {
        IVivoFullRestoreEngine vivoFullRestoreEngine = new VivoFullRestoreEngineImpl();
        return vivoFullRestoreEngine;
    }

    public IVivoFullRestoreEngineThread createVivoFullRestoreEngineThread() {
        IVivoFullRestoreEngineThread vivoFullRestoreEngineThread = new VivoFullRestoreEngineThreadImpl();
        return vivoFullRestoreEngineThread;
    }

    public IVivoTarBackupReader createVivoTarBackupReader() {
        IVivoTarBackupReader vivoTarBackupReader = new VivoTarBackupReaderImpl();
        return vivoTarBackupReader;
    }

    public IVivoRestoreUtils createVivoRestoreUtils() {
        IVivoRestoreUtils vivoRestoreUtils = new VivoRestoreUtilsImpl();
        return vivoRestoreUtils;
    }

    public IVivoFullBackupRestoreObserverUtils createVivoFullBackupRestoreObserverUtils() {
        IVivoFullBackupRestoreObserverUtils vivoFullBackupRestoreObserverUtils = new VivoFullBackupRestoreObserverUtilsImpl();
        return vivoFullBackupRestoreObserverUtils;
    }

    public IVivoFullBackupUtils createVivoFullBackupUtils() {
        IVivoFullBackupUtils vivoFullBackupUtils = new VivoFullBackupUtilsImpl();
        return vivoFullBackupUtils;
    }

    public IVivoPermission createVivoPermission(Context context, Handler handler) {
        IVivoPermission vivoPermission = new VivoPermissionImpl(context, handler);
        return vivoPermission;
    }

    public IVivoGnssLocationProvider createVivoGnssLocationProvider() {
        IVivoGnssLocationProvider vivoGnssLocationProvider = VivoGnssLocationProviderImpl.getInstance();
        return vivoGnssLocationProvider;
    }

    public IVivoLocationManagerService createVivoLocationManagerService(Context context, LocationManagerService service) {
        IVivoLocationManagerService vivoLocationManagerService = VivoLocationManagerServiceImpl.getInstance(context, service);
        return vivoLocationManagerService;
    }

    public IVivoLocationProviderManager createVivoLocationProviderManager(Context context) {
        IVivoLocationProviderManager vivoLocationProviderManager = VivoLocationProviderManagerImpl.getInstance(context);
        return vivoLocationProviderManager;
    }

    public IVivoServiceWatcher createVivoServiceWatcher() {
        IVivoServiceWatcher vivoServiceWatcher = VivoServiceWatcherImpl.getInstance();
        return vivoServiceWatcher;
    }

    public IVivoCurrentUserServiceSupplier createVivoCurrentUserServiceSupplier() {
        IVivoCurrentUserServiceSupplier vivoCurrentUserServiceSupplier = new VivoCurrentUserServiceSupplierImpl();
        return vivoCurrentUserServiceSupplier;
    }

    public IVivoGnssStatusProvider createVivoGnssStatusProvider() {
        IVivoGnssStatusProvider vivoGnssStatusProvider = VivoGnssStatusProviderImpl.getInstance();
        return vivoGnssStatusProvider;
    }

    public IVivoGnssNmeaProvider createVivoGnssNmeaProvider() {
        IVivoGnssNmeaProvider vivoGnssNmeaProvider = VivoGnssNmeaProviderImpl.getInstance();
        return vivoGnssNmeaProvider;
    }

    public IVivoGnssConfiguration createVivoGnssConfiguration() {
        return VivoGnssConfiguration.getInstance();
    }

    public IVivoGnssVisibilityControl createVivoGnssVisibilityControl() {
        return VivoGnssVisibilityControlImpl.getInstance();
    }

    public IVivoOneTimePermissionUserManager createVivoOneTimePermissionUserManager() {
        return new VivoOneTimePermissionUserManagerImpl();
    }

    public IVivoUriGrantsManagerService createVivoUgmsImpl() {
        IVivoUriGrantsManagerService vivoUgms = new VivoUriGrantsManagerServiceImpl();
        return vivoUgms;
    }

    public IVivoNetworkWatchlistService createVivoNetworkWatchlistService(Context context) {
        IVivoNetworkWatchlistService vivoNws = new VivoNetworkWatchlistServiceImpl(context);
        return vivoNws;
    }

    public IVivoAuthService createVivoAuthService(Context context, AuthService authService) {
        IVivoAuthService vivoActiveService = new VivoAuthService(context, authService);
        return vivoActiveService;
    }

    public IVivoFingerprintService createVivoFingerprintService(Context context, FingerprintService fps) {
        IVivoFingerprintService vivofps = new VivoFingerprintService(context, fps);
        return vivofps;
    }

    public IVivoFingerprintProvider createVivoFingerprintProvider(Context context, FingerprintProvider fp, Handler handler, BiometricContext biometricContext, boolean resetLockoutRequiresHardwareAuthToken) {
        if (resetLockoutRequiresHardwareAuthToken) {
            IVivoFingerprintProvider ifp = new VivoFingerprintProvider(context, fp, handler, biometricContext);
            return ifp;
        }
        IVivoFingerprintProvider ifp2 = new Hidl2AidlVivoFingerprintProviderAdapter(context, fp, handler, biometricContext);
        return ifp2;
    }

    public IVivoWindowSurfaceController createVivoWindowSurfaceController() {
        IVivoWindowSurfaceController vivoWindowSurfaceController = new VivoWindowSurfaceControllerImpl();
        return vivoWindowSurfaceController;
    }

    public IVivoDeviceStateManagerService createVivoDeviceStateManagerService() {
        return new VivoDeviceStateManagerService();
    }

    public IVivoSession createVivoSession() {
        IVivoSession vivoSession = new VivoSessionImpl();
        return vivoSession;
    }

    public IVivoTrustManagerService createVivoTrustManagerService(TrustManagerService trustManagerSerivce, Context context, Handler handler) {
        IVivoTrustManagerService vivoTrustManagerService = new VivoTrustManagerServiceImpl(trustManagerSerivce, context, handler);
        return vivoTrustManagerService;
    }

    public IVivoColorDisplayService createVivoColorDisplayService(ColorDisplayService colorDisplayService, Context context) {
        IVivoColorDisplayService vivoColorDisplayService = new VivoColorDisplayServiceImpl(colorDisplayService, context);
        return vivoColorDisplayService;
    }

    public IVivoTwilightService createVivoTwilightService(TwilightService twilightService, Context context) {
        IVivoTwilightService vivoTwilightService = new VivoTwilightServiceImpl(twilightService, context);
        return vivoTwilightService;
    }

    public IVivoDisplayManagerService createVivoDisplayManagerService(DisplayManagerService displayMgrService) {
        IVivoDisplayManagerService vivoDisplayManagerService = new VivoDisplayManagerServiceImpl(displayMgrService);
        return vivoDisplayManagerService;
    }

    public IVivoFrameworkLockMonitor createVivoFrameworkLockMonitor() {
        IVivoFrameworkLockMonitor vivoFrameworkLockMonitor = VivoFrameworkLockMonitor.getInstance();
        return vivoFrameworkLockMonitor;
    }

    public IVivoPivotManager createVivoPivotManager() {
        IVivoPivotManager vivoPivotManger = VivoPivotImpl.getInstance();
        return vivoPivotManger;
    }

    public IVivoEnsureActivitiesVisibleHelper createVivoEnsureActivitiesVisibleHelper() {
        IVivoEnsureActivitiesVisibleHelper eavh = new VivoEnsureActivitiesVisibleHelperImpl();
        return eavh;
    }

    public IVivoConditionProviders createVivoConditionProviders(ConditionProviders conditionProviders) {
        return new VivoConditionProvidersImpl(conditionProviders);
    }

    public IVivoNotificationManagerService createVivoNotificationManagerService(NotificationManagerService notificationManagerService, Handler handler, PreferencesHelper preferencesHelper, PackageManager ackageManagerClient, IPackageManager packageManager, NotificationManagerService.NotificationListeners listeners, AlarmManager alarmManager, RankingHelper rankingHelper, RankingHandler rankingHandler, ZenModeHelper zenModeHelper, NotificationAttentionHelper attentionHelper) {
        return new VivoNotificationManagerServiceImpl(notificationManagerService, handler, preferencesHelper, ackageManagerClient, packageManager, listeners, alarmManager, rankingHelper, rankingHandler, zenModeHelper, attentionHelper);
    }

    public IVivoGroupHelper createVivoGroupHelper() {
        return new VivoGroupHelperImpl();
    }

    public IVivoPreferencesHelper createVivoPreferencesHelper(Context context, PreferencesHelper preferencesHelper) {
        return new VivoPreferencesHelperImpl(context, preferencesHelper);
    }

    public IVivoZenModeHelper createVivoZenModeHelper(ZenModeHelper zenModeHelper, Context context, ConditionProviders conditionProviders) {
        return new VivoZenModeHelperImpl(zenModeHelper, context, conditionProviders);
    }

    public IVivoValidateNotificationPeople createVivoValidateNotificationPeople(Context context) {
        return new VivoValidateNotificationPeopleImpl(context);
    }

    public IVivoRankingHelper createVivoRankingHelper() {
        return new VivoRankingHelperImpl();
    }

    public IVivoZenModeFiltering createVivoZenModeFiltering(ZenModeFiltering zenModeFiltering, Context context) {
        return new VivoZenModeFilteringImpl(zenModeFiltering, context);
    }

    public VivoPermissionHelperImpl createVivoPermissionHelper() {
        return new VivoPermissionHelperImpl();
    }

    public IVivoStats createVivoStats() {
        IVivoStats vivoStats = VivoStatsInServerImpl.getInstance();
        return vivoStats;
    }

    public IVivoBatteryStats createVivoBatteryStats() {
        return VivoBatteryStats.getInstance();
    }

    public IVivoLockSettingsService createVivoLockSettingsService(LockSettingsService lss, Context context, LockSettingsStorage storage, UserManager um, SyntheticPasswordManager spManager) {
        IVivoLockSettingsService vivoLockSettingsService = new VivoLockSettingsServiceImpl(lss, context, storage, um, spManager);
        return vivoLockSettingsService;
    }

    public IVivoLockSettingsStorage createVivoLockSettingsStorage(LockSettingsStorage locksettingsstorage, LockSettingsStorage.DatabaseHelper dbHelper, Context context) {
        IVivoLockSettingsStorage vivoLockSettingsStorage = new VivoLockSettingsStorageImpl(locksettingsstorage, dbHelper, context);
        return vivoLockSettingsStorage;
    }

    public IVivoLockSettingsStrongAuth createVivoLockSettingsStrongAuth(LockSettingsStrongAuth strongauth, Context context, AlarmManager alarm) {
        IVivoLockSettingsStrongAuth vivoLockSettingsStrongAuth = new VivoLockSettingsStrongAuthImpl(strongauth, context, alarm);
        return vivoLockSettingsStrongAuth;
    }

    public IVivoSyntheticPasswordManager createVivoSyntheticPasswordManager(LockSettingsStorage storage, UserManager um, SyntheticPasswordManager spManager) {
        IVivoSyntheticPasswordManager vivoSPManager = new VivoSyntheticPasswordManagerImpl(storage, um, spManager);
        return vivoSPManager;
    }

    public IVivoLockSettingsShellCommand createVivoLockSettingsShellCommand() {
        IVivoLockSettingsShellCommand vivoLockSettingsShellcmd = new VivoLockSettingsShellCommandImpl();
        return vivoLockSettingsShellcmd;
    }

    public IVivoWallpaperManagerService createVivoWallpaperManagerService(WallpaperManagerService wallpaperMgrService, Context context) {
        IVivoWallpaperManagerService vivoWallpaperManagerService = new VivoWallpaperManagerServiceImpl(wallpaperMgrService, context);
        return vivoWallpaperManagerService;
    }

    public IVivoUsbDeviceManager createVivoUsbDeviceManager(Object usbDeviceManager, Context context) {
        IVivoUsbDeviceManager vivoUsbDeviceManager = new VivoUsbDeviceManagerImpl((UsbDeviceManager) usbDeviceManager, context);
        return vivoUsbDeviceManager;
    }

    public IVivoUsbHandler createVivoUsbHandler(Object usbHandler, Context context) {
        IVivoUsbHandler vivoUsbHandler = new VivoUsbHandlerImpl((UsbDeviceManager.UsbHandler) usbHandler, context);
        return vivoUsbHandler;
    }

    public IVivoUsbHandlerLegacy createVivoUsbHandlerLegacy(Object usbHandlerLegacy, Context context) {
        IVivoUsbHandlerLegacy vivoUsbHandlerLegacy = new VivoUsbHandlerLegacyImpl((UsbDeviceManager.UsbHandlerLegacy) usbHandlerLegacy, context);
        return vivoUsbHandlerLegacy;
    }

    public IVivoTextClassificationManagerService createVivoTextClassificationManagerService() {
        return new VivoTextClassificationManagerService();
    }

    public IVivoNetdEventListenerService createVivoNetdEventListenerService(NetdEventListenerService nels) {
        return new VivoNetdEventListenerServiceImpl(nels);
    }

    public IVivoKeyguardController createVivoKeyguardController(KeyguardController controller) {
        IVivoKeyguardController vivoKeyguardController = new VivoKeyguardControllerImpl(controller);
        return vivoKeyguardController;
    }

    public IVivoNetworkTimeUpdateService createVivoNetworkTimeUpdateService(NetworkTimeUpdateService networktimeUpService, NtpTrustedTime ntpTime, AlarmManager alarmMgr, Context context) {
        IVivoNetworkTimeUpdateService vivoNetworkTimeUpdateService = new VivoNetworkTimeUpdateServiceImpl(networktimeUpService, ntpTime, alarmMgr, context);
        return vivoNetworkTimeUpdateService;
    }

    public IVivoAppExitInfoTracker createVivoAppExitInfoTracker() {
        IVivoAppExitInfoTracker vivoAppExitInfoTracker = new VivoAppExitInfoTrackerImpl();
        return vivoAppExitInfoTracker;
    }

    public IVivoWindowManagerShellCommand createVivoWindowManagerShellCommand(WindowManagerShellCommand shell, WindowManagerService service) {
        return new VivoWindowManagerShellCommandImpl(shell, service);
    }

    public IVivoUpdateInputForAllWindowsConsumer createVivoUpdateInputForAllWindowsConsumer() {
        return new VivoUpdateInputForAllWindowsConsumerImpl();
    }

    public IVivoNetworkPolicyManagerService createVivoNetworkPolicyManagerService(NetworkPolicyManagerService npms, Context context) {
        IVivoNetworkPolicyManagerService vivoNetworkPolicyManagerService = new VivoNetworkPolicyManagerServiceImpl(npms, context);
        return vivoNetworkPolicyManagerService;
    }

    public IVivoNetworkStatsServiceWrapper createVivoNetworkStatsServiceWrapper(Context context, SystemService systemService) {
        return VivoNetworkStatsServiceWrapper.init(context, systemService);
    }

    public IVivoVpn createVivoVpn(Context context, Vpn vpn) {
        IVivoVpn vivoVpn = new VivoVpnImpl(context, vpn);
        return vivoVpn;
    }

    public IVivoProxy createVivoProxy() {
        return VivoProxyImpl.getInstance();
    }

    public IVivoBatteryStatsService createVivoBatteryStatsServiceImpl(BatteryStatsService batteryStats) {
        IVivoBatteryStatsService vivoBatteryStatsService = new VivoBatteryStatsServiceImpl(batteryStats);
        return vivoBatteryStatsService;
    }

    public IVivoVirtualDisplayAdapter createVivoVirtualDisplayAdapter(VirtualDisplayAdapter virtualDisplayAdapter) {
        IVivoVirtualDisplayAdapter vivoVirtualDisplayAdapter = new VivoVirtualDisplayAdapterImpl(virtualDisplayAdapter);
        return vivoVirtualDisplayAdapter;
    }

    public IVivoJobSchedulerService createJobSchedulerService(Context context, SystemService service) {
        IVivoJobSchedulerService vivoJobSchedulerService = new VivoJobSchedulerServiceImpl(context, service);
        return vivoJobSchedulerService;
    }

    public IVivoFrozenInjector createVivoFrozenInjector() {
        return FrozenInjectorImpl.getInstance();
    }

    public IFreezeStateHelper createVivoFreezeStateHelper() {
        return FreezeStateHelperImpl.getInstance();
    }

    public IVivoProcFrozenManager createVivoProcFrozenManager(ActivityManagerService ams) {
        return ProcessFreezeManager.getInstance(ams);
    }

    public IVivoWindowProcessController createVivoWindowProcessController(WindowProcessController windowProcessController, ActivityTaskManagerService atm, ArrayList<ActivityRecord> activities) {
        return null;
    }

    public IVivoBroadcastQueueModern createVivoBroadcastQueueModern() {
        IVivoBroadcastQueueModern vivoBroadcastQueueModern = VivoBroadcastQueueModernImpl.getInstance();
        return vivoBroadcastQueueModern;
    }

    public IVivoQosInjector createVivoQosInjector() {
        return QoSInjectorImpl.getInstance();
    }

    public IVivoWechatScan createVivoWechatScan() {
        IVivoWechatScan vivoWechatScan = VivoWechatScanImpl.getInstance();
        return vivoWechatScan;
    }

    public IVivoGameInjector createVivoGameInjector() {
        return GameInjectorImpl.getInstance();
    }

    public IVivoWatchdog createVivoWatchdog(ActivityManagerService service) {
        return new VivoWatchdogImpl(service);
    }

    public IVivoBootTimeAnalyse createVivoBootTimeAnalyse() {
        return VivoBootTimeAnalyseImpl.getInstance();
    }

    public IVivoActivityClientController createVivoActivityClientController(ActivityClientController activityClientController, ActivityTaskManagerService activityTaskManagerService) {
        IVivoActivityClientController vivoActivityClientController = new VivoActivityClientControllerImpl(activityClientController, activityTaskManagerService);
        return vivoActivityClientController;
    }

    public IVivoDragState createVivoDragState(DragState dragState) {
        IVivoDragState vivoDragState = new VivoDragStateImpl(dragState);
        return vivoDragState;
    }

    public IVivoRootWindowContainer createVivoRootWindowContainer(RootWindowContainer root, WindowManagerService wms) {
        IVivoRootWindowContainer vivoRootWindowContainer = new VivoRootWindowContainerImpl(root, wms);
        return vivoRootWindowContainer;
    }

    public IVivoDisplayRotation createVivoDisplayRotation(DisplayRotation displayRotation, WindowManagerService service) {
        IVivoDisplayRotation vivoDisplayRotation = new VivoDisplayRotationImpl(displayRotation, service);
        return vivoDisplayRotation;
    }

    public IVivoTaskDisplayArea createVivoTaskDisplayArea(TaskDisplayArea taskDisplayArea, WindowManagerService wms) {
        IVivoTaskDisplayArea vivoTaskDisplayArea = new VivoTaskDisplayAreaImpl(taskDisplayArea, wms);
        return vivoTaskDisplayArea;
    }

    public IVivoProcessErrorStateRecord createVivoProcessErrorStateRecord(ProcessRecord app) {
        return new VivoProcessErrorStateRecordImpl(app);
    }

    public IVivoOtaDexoptService createVivoOtaDexoptService() {
        return VivoOtaDexoptServiceImpl.getInstance();
    }

    public IVivoInputMethodManagerService createVivoInputMethodManagerService(InputMethodManagerService imms, Context context) {
        IVivoInputMethodManagerService vImms = new VivoInputMethodManagerServiceImpl(imms, context);
        return vImms;
    }

    public IVivoInputMethodManagerServiceLifecycle createVivoInputMethodManagerServiceLifecycle(Context context, InputMethodManagerService.Lifecycle immsLifecycle) {
        IVivoInputMethodManagerServiceLifecycle mImmsLifecycle = new VivoInputMethodManagerServiceLifecycleImpl(context, immsLifecycle);
        return mImmsLifecycle;
    }

    public IVivoAccessibilityManagerService createVivoAccessibilityManagerService(Context context, Handler handler) {
        return new VivoAccessibilityManagerServiceImpl(context, handler);
    }

    public IVivoGfxDisplayWms createVivoGfxDisplayWms() {
        return VivoGfxDisplayWmsImpl.getInstance();
    }

    public IVivoWindowState createVivoWindowState(WindowState windowState) {
        IVivoWindowState vivoWindowState = new VivoWindowStateImpl(windowState);
        return vivoWindowState;
    }

    public IVivoVibratorService createVivoVibratorService(Handler handler, Context context) {
        IVivoVibratorService vivoVibratorService = new VivoVibratorServiceImpl(handler, context);
        return vivoVibratorService;
    }

    public IVivoCustomDpms createVivoCustomDpmsImpl(Context context, Object service) {
        IVivoCustomDpms vivoCustomDpms = new VivoCustomDpmsImpl(context, (DevicePolicyManagerService) service);
        return vivoCustomDpms;
    }

    public IVivoProcessRecord createVivoProcessRecord(ProcessRecord _processRecord, ApplicationInfo _info, String _processName, int _uid) {
        IVivoProcessRecord vivoProcessRecord = new VivoProcessRecordImpl(_processRecord, _info, _processName, _uid);
        return vivoProcessRecord;
    }

    public IVivoAccessibilityEnhanceManager createAccessibilityEnhanceManager(Context context) {
        return new VivoAccessibilityEnhanceManager(context);
    }

    public IVivoStorageMgrService createVivoStorageManagerService(StorageManagerService service, Context context, Handler handler) {
        return new VivoStorageMgrServiceImpl(service, context, handler);
    }

    public IVivoTaskTapPointerEventListener createVivoTaskTapPointerEventListener() {
        IVivoTaskTapPointerEventListener vivoTaskTapPointerEventListener = new VivoTaskTapPointerEventListenerImpl();
        return vivoTaskTapPointerEventListener;
    }

    public IVivoActivityMetricsLogger createVivoActivityMetricsLogger() {
        IVivoActivityMetricsLogger vivoActivityMetricsLoggerImpl = new VivoActivityMetricsLoggerImpl();
        return vivoActivityMetricsLoggerImpl;
    }

    public IVivoScreenRotationAnimation createVivoScreenRotationAnimation() {
        IVivoScreenRotationAnimation vivoScreenRotationAnimationImpl = new VivoScreenRotationAnimationImpl();
        return vivoScreenRotationAnimationImpl;
    }

    public IVivoOomAdjuster createVivoOomAdjusterImpl() {
        IVivoOomAdjuster mVivoOomAdjusterImpl = new VivoOomAdjusterImpl();
        return mVivoOomAdjusterImpl;
    }

    public IVivoTaskFragment createVivoTaskFragmentImpl() {
        IVivoTaskFragment vivoTaskFragmentImpl = new VivoTaskFragmentImpl();
        return vivoTaskFragmentImpl;
    }

    public IVivoAsyncRotationController createVivoArcImpl() {
        IVivoAsyncRotationController vivoArc = new VivoAsyncRotationControllerImpl();
        return vivoArc;
    }

    public IVivoTransition createVivoTransitionImpl() {
        IVivoTransition vivoTransition = new VivoTransitionImpl();
        return vivoTransition;
    }

    public IVivoDisplayICInjector createVivoDisplayICInjector() {
        return VivoDisplayICInjectorImpl.getInstance();
    }

    public IVivoUsbHostManager createVivoUsbHostManager(Context context) {
        return new VivoUsbHostManagerImpl(context);
    }

    public IVivoFoldRebootUtil createVivoFoldRebootUtilImpl() {
        return VivoFoldRebootUtilImpl.getInstance();
    }

    public IVivoSecureCheckService createVivoSecureCheckService(Context context) {
        IVivoSecureCheckService vivoSecureCheckService = new VivoSecureCheckServiceImpl(context);
        return vivoSecureCheckService;
    }
}
