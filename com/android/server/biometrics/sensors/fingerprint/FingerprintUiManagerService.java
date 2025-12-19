package com.android.server.biometrics.sensors.fingerprint;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.hardware.biometrics.BiometricAuthenticator;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.fingerprint.Fingerprint;
import android.hardware.fingerprint.IUdfpsOverlayControllerCallback;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.IInterface;
import android.os.PowerManager;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.os.ResultReceiver;
import android.os.ShellCallback;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.FtFeature;
import android.view.Display;
import android.view.DisplayInfo;
import android.view.KeyEvent;
import com.android.internal.util.DumpUtils;
import com.android.server.LocalServices;
import com.android.server.SystemService;
import com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService;
import com.android.server.multilandswin.VivoMultiLandsConstants;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.wm.SnapshotWindow;
import com.vivo.fingerprint.DeviceStateMonitor;
import com.vivo.fingerprint.FingerprintConfig;
import com.vivo.fingerprint.Slog;
import com.vivo.fingerprint.ui.DisplayStateFetcher;
import com.vivo.fingerprint.ui.FingerprintUiManagerInternal;
import com.vivo.fingerprint.ui.IDisplayStateListener;
import com.vivo.fingerprint.ui.IFingerprintUi;
import com.vivo.fingerprint.ui.IFingerprintUiManager;
import com.vivo.fingerprint.ui.ISystemKeyListener;
import com.vivo.fingerprint.ui.VivoFingerprintServiceCallback;
import com.vivo.fingerprint.ui.WindowStatus;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.implement.VivoSensorImpl;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import vivo.app.VivoFrameworkFactory;

/* loaded from: classes.dex */
public class FingerprintUiManagerService extends SystemService {
    static final boolean DEBUG;
    static final String TAG = "FingerprintUiManagerService";
    private List<WindowStatus> mAllWindows;
    private Binder mBinder;
    private Callback mCallback;
    private final Context mContext;
    private DeviceStateMonitor mDeviceStateMonitor;
    private CopyOnWriteArrayList<Listener<IDisplayStateListener>> mDisplayStateListeners;
    private FingerprintUiState mFingerprintUiState;
    private Handler mHandler;
    private int mImeBackDisposition;
    private IBinder mImeToken;
    private int mImeWindowVis;
    private final FingerprintUiManagerInternal mInternalService;
    private PowerManager mPowerManager;
    private boolean mShowImeSwitcher;
    private SnapshotWindow mSnapshotWindow;
    private CopyOnWriteArrayList<Listener<ISystemKeyListener>> mSystemKeyListeners;
    private VivoFrameworkFactory mVivoFactory;
    private VivoFingerprintServiceCallback mVivoFingerprintServiceCallback;

    static {
        DEBUG = SystemProperties.getBoolean("persist.sys.log.ctrl", Build.IS_DEBUGGABLE) || Build.IS_DEBUGGABLE;
    }

    public FingerprintUiManagerService(Context context) {
        super(context);
        this.mHandler = new Handler();
        this.mImeWindowVis = 0;
        this.mCallback = new Callback();
        this.mBinder = new AnonymousClass1();
        this.mInternalService = new AnonymousClass2();
        this.mContext = context;
        this.mAllWindows = new CopyOnWriteArrayList();
        this.mDisplayStateListeners = new CopyOnWriteArrayList<>();
        this.mSystemKeyListeners = new CopyOnWriteArrayList<>();
        this.mFingerprintUiState = new FingerprintUiState();
        this.mPowerManager = (PowerManager) context.getSystemService("power");
        Slog.i(TAG, "mInternalService =" + this.mInternalService);
        LocalServices.addService(FingerprintUiManagerInternal.class, this.mInternalService);
        this.mDeviceStateMonitor = DeviceStateMonitor.getInstance(context);
        this.mVivoFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
    }

    public void onStart() {
        publishBinderService("fingerprintui", this.mBinder);
        int sensorType = PropertiesCreator.getSensorTypeEarly(this.mContext);
        if (PropertiesCreator.isAnyUdfpsType(sensorType)) {
            PackageManager packageManager = this.mContext.getPackageManager();
            if (sensorType == 3 && !FtFeature.isFeatureSupport(64) && (packageManager.hasSystemFeature("android.hardware.biometrics.face") || packageManager.hasSystemFeature("vendor.vivo.hardware.biometrics.face"))) {
                SystemProperties.set("persist.vivo.face.finger.combine", "1");
            }
            setComponentEnabledSetting(packageManager, "com.vivo.fingerprintui/.export.MessengerService", true);
        }
    }

    private static void setComponentEnabledSetting(PackageManager pm, String str, boolean enable) {
        try {
            ComponentName cn = ComponentName.unflattenFromString(str);
            if (cn != null) {
                info("set " + str + " " + (enable ? VivoMultiLandsConstants.CLIENT_ENABLE : "disable"));
                pm.setComponentEnabledSetting(cn, enable ? 1 : 2, 1);
            }
        } catch (IllegalArgumentException e) {
            warning("setComponentEnabledSetting failed!", e);
        }
    }

    private class Callback extends RemoteCallbackList<IFingerprintUi> {
        private Callback() {
        }

        @Override // android.os.RemoteCallbackList
        public void onCallbackDied(IFingerprintUi callback, Object cookie) {
            FingerprintUiManagerService.info("binderDied, crashCount: " + (FingerprintUiManagerService.this.mFingerprintUiState.crashCount + 1) + ", callback count: " + FingerprintUiManagerService.this.mCallback.getRegisteredCallbackCount());
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mFingerprintUiState.crashCount++;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int brightnessFloatToLcmLevel(float brightnessState) {
        return SensorConfig.algo2Lcm4Light(brightnessState);
    }

    /* renamed from: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$1, reason: invalid class name */
    class AnonymousClass1 extends IFingerprintUiManager.Stub {
        AnonymousClass1() {
        }

        public void registerFingerprintUi(IFingerprintUi callback) {
            FingerprintUiManagerService.this.checkPermission();
            try {
                FingerprintUiState tempState = new FingerprintUiState();
                synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                    FingerprintUiManagerService.this.mFingerprintUiState.copyTo(tempState);
                    FingerprintUiManagerService.this.mCallback.register(callback);
                    FingerprintUiManagerService.info("registerFingerprintUI, current callback count: " + FingerprintUiManagerService.this.mCallback.getRegisteredCallbackCount());
                }
                DialogInfo dialogInfo = tempState.dialogInfo;
                if (tempState.dialogShow && dialogInfo != null) {
                    FingerprintUiManagerService.info("re-showUdfpsOverlay(" + dialogInfo.owner + ")");
                    callback.showUdfpsOverlayAndRequestId(dialogInfo.owner, dialogInfo.sensorId, dialogInfo.type, dialogInfo.reason, (IUdfpsOverlayControllerCallback) null, dialogInfo.requestId);
                }
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Remote Exception", ex);
            }
        }

        public void registerDisplayStateListener(IDisplayStateListener listener) {
            int state;
            float brightnessState;
            FingerprintUiManagerService.this.checkPermission();
            if (FingerprintUiManagerService.this.findListener(FingerprintUiManagerService.this.mDisplayStateListeners, listener) == null) {
                FingerprintUiManagerService.debug("registerDisplayStateListener", new Object[0]);
                Listener<IDisplayStateListener> dsl = new Listener<>(FingerprintUiManagerService.this.mDisplayStateListeners, listener);
                synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                    state = FingerprintUiManagerService.this.mFingerprintUiState.displayActuallyState;
                    brightnessState = FingerprintUiManagerService.this.mFingerprintUiState.displayActuallyBrightness;
                }
                try {
                    listener.onDisplayStateChangeFinished(state, brightnessState, FingerprintUiManagerService.this.brightnessFloatToLcmLevel(brightnessState));
                    dsl.enqueue();
                } catch (RemoteException ex) {
                    FingerprintUiManagerService.warning("Listener died!!!", ex);
                }
            }
        }

        public void unregisterDisplayStateListener(IDisplayStateListener listener) {
            FingerprintUiManagerService.this.checkPermission();
            Listener<IDisplayStateListener> dsl = FingerprintUiManagerService.this.findListener(FingerprintUiManagerService.this.mDisplayStateListeners, listener);
            if (dsl != null) {
                FingerprintUiManagerService.debug("unregisterDisplayStateListener", new Object[0]);
                dsl.dequeue();
            }
        }

        public void registerSystemKeyListener(ISystemKeyListener listener) throws RemoteException {
            FingerprintUiManagerService.this.checkPermission();
            if (FingerprintUiManagerService.this.findListener(FingerprintUiManagerService.this.mSystemKeyListeners, listener) == null) {
                FingerprintUiManagerService.debug("registerSystemKeyListener", new Object[0]);
                new Listener(FingerprintUiManagerService.this.mSystemKeyListeners, listener).enqueue();
            }
        }

        public void unregisterSystemKeyListener(ISystemKeyListener listener) {
            FingerprintUiManagerService.this.checkPermission();
            Listener<ISystemKeyListener> dsl = FingerprintUiManagerService.this.findListener(FingerprintUiManagerService.this.mSystemKeyListeners, listener);
            if (dsl != null) {
                FingerprintUiManagerService.debug("unregisterSystemKeyListener", new Object[0]);
                dsl.dequeue();
            }
        }

        public int getCurrentLcmBrightness() {
            int iBrightnessFloatToLcmLevel;
            FingerprintUiManagerService.this.checkPermission();
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                iBrightnessFloatToLcmLevel = FingerprintUiManagerService.this.brightnessFloatToLcmLevel(FingerprintUiManagerService.this.mFingerprintUiState.displayBrightness);
            }
            return iBrightnessFloatToLcmLevel;
        }

        public int brightnessFloatToInt(float brightnessState) {
            FingerprintUiManagerService.this.checkPermission();
            return FingerprintUiManagerService.this.brightnessFloatToLcmLevel(brightnessState);
        }

        public float brightnessIntToFloat(int brightness) {
            FingerprintUiManagerService.this.checkPermission();
            return SensorConfig.lcm2Algo(brightness);
        }

        public boolean setTempBrightness(long displayId, float brightnessState) {
            FingerprintUiManagerService.this.checkPermission();
            DisplayStateFetcher fetcher = (DisplayStateFetcher) LocalServices.getService(DisplayStateFetcher.class);
            if (fetcher != null) {
                FingerprintUiManagerService.debug("setTempBrightness(" + displayId + ", " + brightnessState + ")", new Object[0]);
                return fetcher.setTempBrightness(displayId, brightnessState);
            }
            return false;
        }

        public void restoreBrightness(long displayId) {
            FingerprintUiManagerService.this.checkPermission();
            DisplayStateFetcher fetcher = (DisplayStateFetcher) LocalServices.getService(DisplayStateFetcher.class);
            if (fetcher != null) {
                fetcher.restoreBrightness(displayId);
            }
        }

        public List<WindowStatus> getWindowList() {
            FingerprintUiManagerService.this.checkPermission();
            return FingerprintUiManagerService.this.mAllWindows;
        }

        public void updateDoubleFingerprintVerifyApps(String[] doubleFingerprintVerifyApps) {
            FingerprintUiManagerService.this.checkPermission();
            if (FingerprintUiManagerService.this.mVivoFingerprintServiceCallback != null) {
                FingerprintUiManagerService.this.mVivoFingerprintServiceCallback.updateDoubleFingerprintVerifyApps(doubleFingerprintVerifyApps);
            }
        }

        public DisplayInfo getRealDisplayInfo(int displayId) {
            FingerprintUiManagerService.this.checkPermission();
            DisplayManagerInternal dmi = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
            DisplayInfo info = new DisplayInfo();
            if (dmi != null) {
                dmi.getNonOverrideDisplayInfo(displayId, info);
            }
            return info;
        }

        public void sendHbmStateForSensor(boolean state, boolean isScreenOn) {
        }

        public void sendMessageForSensor(int type, int value) {
            FingerprintUiManagerService.this.checkPermission();
            FingerprintUiManagerService.debug("sendMessageForSensor(" + type + ", " + value + ")", new Object[0]);
            VivoSensorImpl.getInstance(FingerprintUiManagerService.this.mContext).notifyFingerInfo2Sensor(type, value);
        }

        protected void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            if (DumpUtils.checkDumpPermission(FingerprintUiManagerService.this.mContext, FingerprintUiManagerService.TAG, pw)) {
                long ident = Binder.clearCallingIdentity();
                try {
                    FingerprintUiManagerService.this.dumpInternal(fd, pw, args);
                } finally {
                    Binder.restoreCallingIdentity(ident);
                }
            }
        }

        /* JADX WARN: Multi-variable type inference failed */
        public void onShellCommand(final FileDescriptor in, final FileDescriptor out, final FileDescriptor err, final String[] args, final ShellCallback shellCallback, final ResultReceiver resultReceiver) {
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                int callbackCount = FingerprintUiManagerService.this.mCallback.getRegisteredCallbackCount();
                if (callbackCount > 0) {
                    FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$1$$ExternalSyntheticLambda0
                        @Override // java.util.function.Consumer
                        public final void accept(Object obj) {
                            this.f$0.lambda$onShellCommand$0(in, out, err, args, shellCallback, resultReceiver, (IFingerprintUi) obj);
                        }
                    });
                } else {
                    new FingerprintUiShellCommand(null, FingerprintUiManagerService.this.mSnapshotWindow).exec(this, in, out, err, args, shellCallback, resultReceiver);
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* JADX WARN: Multi-variable type inference failed */
        public /* synthetic */ void lambda$onShellCommand$0(FileDescriptor in, FileDescriptor out, FileDescriptor err, String[] args, ShellCallback shellCallback, ResultReceiver resultReceiver, IFingerprintUi callback) {
            new FingerprintUiShellCommand(callback, FingerprintUiManagerService.this.mSnapshotWindow).exec(this, in, out, err, args, shellCallback, resultReceiver);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkPermission() {
        this.mContext.enforceCallingOrSelfPermission("android.permission.USE_BIOMETRIC_INTERNAL", TAG);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean needDeliverWindow(String owner, String title, int type) {
        if (TextUtils.equals(owner, "com.android.systemui")) {
            if (!TextUtils.equals(title, "VivoActionsDialog") || type != 2009) {
                if (!TextUtils.equals(title, "VivoLowBatteryDialog") || type != 2026) {
                    if (!TextUtils.equals(title, "volume_safe_dialog") || type != 2026) {
                        if (!TextUtils.equals(title, "VivoQsDialog") || type != 2009) {
                            if (!TextUtils.equals(title, "ActionsDialog") || type != 2020) {
                                if (TextUtils.equals(title, "keyguard_user_dialog") && type == 2009) {
                                    return true;
                                }
                                return false;
                            }
                            return true;
                        }
                        return true;
                    }
                    return true;
                }
                return true;
            }
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public <T extends IInterface> Listener<T> findListener(CopyOnWriteArrayList<Listener<T>> container, T l) {
        Iterator<Listener<T>> itr = container.iterator();
        while (itr.hasNext()) {
            Listener<T> dsl = itr.next();
            if (((Listener) dsl).listener == l) {
                return dsl;
            }
        }
        return null;
    }

    /* renamed from: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2, reason: invalid class name */
    class AnonymousClass2 implements FingerprintUiManagerInternal {
        AnonymousClass2() {
        }

        public void showUdfpsOverlay(final String owner, final int sensorId, final int ownerType, final int reason, final long requestId) {
            FingerprintUiManagerService.debug("showUdfpsOverlay(" + owner + ", " + sensorId + ", " + ownerType + ", " + reason + ", " + requestId + ")", new Object[0]);
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda3
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        FingerprintUiManagerService.AnonymousClass2.lambda$showUdfpsOverlay$0(owner, sensorId, ownerType, reason, requestId, (IFingerprintUi) obj);
                    }
                });
                FingerprintUiManagerService.this.mFingerprintUiState.dialogShow = true;
                FingerprintUiManagerService.this.mFingerprintUiState.dialogInfo = new DialogInfo(owner, sensorId, ownerType, reason, requestId);
            }
        }

        static /* synthetic */ void lambda$showUdfpsOverlay$0(String owner, int sensorId, int ownerType, int reason, long requestId, IFingerprintUi callback) {
            try {
                callback.showUdfpsOverlayAndRequestId(owner, sensorId, ownerType, reason, (IUdfpsOverlayControllerCallback) null, requestId);
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Callback died!!!", ex);
            }
        }

        public void hideUdfpsOverlay(final int sensorId, final int reason) {
            FingerprintUiManagerService.debug("hideUdfpsOverlay(" + sensorId + ")", new Object[0]);
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda10
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        FingerprintUiManagerService.AnonymousClass2.lambda$hideUdfpsOverlay$1(sensorId, reason, (IFingerprintUi) obj);
                    }
                });
                FingerprintUiManagerService.this.mFingerprintUiState.dialogShow = false;
                FingerprintUiManagerService.this.mFingerprintUiState.dialogInfo = null;
            }
        }

        static /* synthetic */ void lambda$hideUdfpsOverlay$1(int sensorId, int reason, IFingerprintUi callback) {
            try {
                callback.hideUdfpsOverlay(sensorId, reason);
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Callback died!!!", ex);
            }
        }

        public void onEnrollmentProgress(final int sensorId, final int remaining) {
            FingerprintUiManagerService.debug("onEnrollmentProgress(" + sensorId + ", " + remaining + ")", new Object[0]);
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda11
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        FingerprintUiManagerService.AnonymousClass2.lambda$onEnrollmentProgress$2(sensorId, remaining, (IFingerprintUi) obj);
                    }
                });
            }
        }

        static /* synthetic */ void lambda$onEnrollmentProgress$2(int sensorId, int remaining, IFingerprintUi callback) {
            try {
                callback.onEnrollmentProgress(sensorId, remaining);
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Callback died!!!", ex);
            }
        }

        public void onAcquired(final int sensorId, final int acquiredInfo, final int vendorCode) {
            FingerprintUiManagerService.debug("onAcquired(sensorId:" + sensorId + ", acquiredInfo:" + acquiredInfo + ", vendorCode:" + vendorCode + ")", new Object[0]);
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda7
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        FingerprintUiManagerService.AnonymousClass2.lambda$onAcquired$3(sensorId, acquiredInfo, vendorCode, (IFingerprintUi) obj);
                    }
                });
            }
        }

        static /* synthetic */ void lambda$onAcquired$3(int sensorId, int acquiredInfo, int vendorCode, IFingerprintUi callback) {
            try {
                callback.onAcquired(sensorId, acquiredInfo, vendorCode);
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Callback died!!!", ex);
            }
        }

        public void onAuthenticated(final BiometricAuthenticator.Identifier identifier, final boolean authenticated) {
            FingerprintUiManagerService.debug("onAuthenticated(" + identifier + ", " + authenticated + ")", new Object[0]);
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda9
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        FingerprintUiManagerService.AnonymousClass2.lambda$onAuthenticated$4(identifier, authenticated, (IFingerprintUi) obj);
                    }
                });
            }
            FingerprintUiManagerService.this.notifyTouchService(authenticated);
        }

        static /* synthetic */ void lambda$onAuthenticated$4(BiometricAuthenticator.Identifier identifier, boolean authenticated, IFingerprintUi callback) {
            try {
                callback.onAuthenticated((Fingerprint) identifier, authenticated);
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Callback died!!!", ex);
            }
        }

        public void onAutoBrightness(final int lcmBrightness, final boolean useAutoBrightness) {
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda1
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        FingerprintUiManagerService.AnonymousClass2.lambda$onAutoBrightness$5(lcmBrightness, useAutoBrightness, (IFingerprintUi) obj);
                    }
                });
            }
        }

        static /* synthetic */ void lambda$onAutoBrightness$5(int lcmBrightness, boolean useAutoBrightness, IFingerprintUi callback) {
            try {
                callback.onAutoBrightness(lcmBrightness, useAutoBrightness);
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Callback died!!!", ex);
            }
        }

        public void setImeWindowStatus(final IBinder token, final int vis, final int backDisposition, final boolean showImeSwitcher) {
            FingerprintUiManagerService.debug("setImeWindowStatus(vis=" + vis + ", backDisposition=" + backDisposition + ")", new Object[0]);
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mImeWindowVis = vis;
                FingerprintUiManagerService.this.mImeBackDisposition = backDisposition;
                FingerprintUiManagerService.this.mImeToken = token;
                FingerprintUiManagerService.this.mShowImeSwitcher = showImeSwitcher;
                FingerprintUiManagerService.this.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda13
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$setImeWindowStatus$7(token, vis, backDisposition, showImeSwitcher);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$setImeWindowStatus$7(final IBinder token, final int vis, final int backDisposition, final boolean showImeSwitcher) {
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda4
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        FingerprintUiManagerService.AnonymousClass2.lambda$setImeWindowStatus$6(token, vis, backDisposition, showImeSwitcher, (IFingerprintUi) obj);
                    }
                });
            }
        }

        static /* synthetic */ void lambda$setImeWindowStatus$6(IBinder token, int vis, int backDisposition, boolean showImeSwitcher, IFingerprintUi callback) {
            try {
                callback.setImeWindowStatus(token, vis, backDisposition, showImeSwitcher);
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Remote Exception", ex);
            }
        }

        public void setWindowStatus(final String token, final String owner, final String title, final int type, final int layer, final Rect rect, final boolean shown, final int format, final int flags, final boolean ownerCanAddInternalSystemWindow) throws Throwable {
            if (type == 2013) {
                return;
            }
            if (title != null && (title.contains("UDfinger") || title.contains("UDShooter") || title.equals("AOD") || title.equals("VivoDisplayOverlay"))) {
                return;
            }
            FingerprintUiManagerService.debug(String.format("setWindowStatus(%s, %s, %d, %d, %s, %b, %d, %d, %b)", owner, title, Integer.valueOf(type), Integer.valueOf(layer), rect.toShortString(), Boolean.valueOf(shown), Integer.valueOf(format), Integer.valueOf(flags), Boolean.valueOf(ownerCanAddInternalSystemWindow)), new Object[0]);
            FingerprintUiManagerService.this.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$setWindowStatus$8(shown, owner, title, type);
                }
            });
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                try {
                    if (!FingerprintUiManagerService.this.mFingerprintUiState.dialogShow) {
                        try {
                            if (!FingerprintUiManagerService.this.needDeliverWindow(owner, title, type)) {
                                return;
                            }
                        } catch (Throwable th) {
                            th = th;
                            throw th;
                        }
                    }
                    FingerprintUiManagerService.this.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda6
                        @Override // java.lang.Runnable
                        public final void run() {
                            this.f$0.lambda$setWindowStatus$10(token, owner, title, type, layer, rect, shown, format, flags, ownerCanAddInternalSystemWindow);
                        }
                    });
                } catch (Throwable th2) {
                    th = th2;
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$setWindowStatus$8(boolean shown, String owner, String title, int type) {
            if (shown) {
                FingerprintUiManagerService.this.mAllWindows.add(new WindowStatus(owner, title, type));
                return;
            }
            for (int i = FingerprintUiManagerService.this.mAllWindows.size() - 1; i >= 0; i--) {
                if (TextUtils.equals(((WindowStatus) FingerprintUiManagerService.this.mAllWindows.get(i)).owner, owner) && TextUtils.equals(((WindowStatus) FingerprintUiManagerService.this.mAllWindows.get(i)).title, title) && ((WindowStatus) FingerprintUiManagerService.this.mAllWindows.get(i)).type == type) {
                    FingerprintUiManagerService.this.mAllWindows.remove(i);
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$setWindowStatus$10(final String token, final String owner, final String title, final int type, final int layer, final Rect rect, final boolean shown, final int format, final int flags, final boolean ownerCanAddInternalSystemWindow) {
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda2
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        FingerprintUiManagerService.AnonymousClass2.lambda$setWindowStatus$9(token, owner, title, type, layer, rect, shown, format, flags, ownerCanAddInternalSystemWindow, (IFingerprintUi) obj);
                    }
                });
            }
        }

        static /* synthetic */ void lambda$setWindowStatus$9(String token, String owner, String title, int type, int layer, Rect rect, boolean shown, int format, int flags, boolean ownerCanAddInternalSystemWindow, IFingerprintUi callback) {
            try {
                callback.setWindowStatus(token, owner, title, type, layer, rect, shown, format, flags, ownerCanAddInternalSystemWindow);
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Remote Exception", ex);
            }
        }

        public void onKey(final int action, final KeyEvent event) {
            FingerprintUiManagerService.debug("onKey(" + event + ")", new Object[0]);
            FingerprintUiManagerService.this.mSystemKeyListeners.forEach(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda14
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    FingerprintUiManagerService.AnonymousClass2.lambda$onKey$11(action, event, (FingerprintUiManagerService.Listener) obj);
                }
            });
        }

        static /* synthetic */ void lambda$onKey$11(int action, KeyEvent event, Listener o) {
            try {
                o.listener.onKey(action, event);
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Remote Exception", ex);
                o.dequeue();
            }
        }

        public void onDisplayStateChangeStart(long physicalDisplayId, long displayId, final int state, final float brightnessState) {
            int oldDisplayState;
            float oldDisplayBrightness;
            if (displayId != 0) {
                return;
            }
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                if (FingerprintUiManagerService.this.mFingerprintUiState.displayState != state || FingerprintUiManagerService.this.mFingerprintUiState.displayBrightness * brightnessState <= 0.0f) {
                    FingerprintUiManagerService.debug("onDisplayStateChangeStart(%d, %d, %s, %f)", Long.valueOf(physicalDisplayId), Long.valueOf(displayId), Display.stateToString(state), Float.valueOf(brightnessState));
                }
                oldDisplayState = FingerprintUiManagerService.this.mFingerprintUiState.displayState;
                FingerprintUiManagerService.this.mFingerprintUiState.displayState = state;
                oldDisplayBrightness = FingerprintUiManagerService.this.mFingerprintUiState.displayBrightness;
                FingerprintUiManagerService.this.mFingerprintUiState.displayBrightness = brightnessState;
            }
            if (oldDisplayState != state || oldDisplayBrightness * brightnessState <= 0.0f) {
                FingerprintUiManagerService.this.mDisplayStateListeners.forEach(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda8
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        this.f$0.lambda$onDisplayStateChangeStart$12(state, brightnessState, (FingerprintUiManagerService.Listener) obj);
                    }
                });
            }
            if (FingerprintUiManagerService.this.mSnapshotWindow == null) {
                FingerprintUiManagerService.this.mSnapshotWindow = SnapshotWindow.getInstance(FingerprintUiManagerService.this.mContext);
            }
            if (FingerprintUiManagerService.this.mSnapshotWindow != null) {
                FingerprintUiManagerService.this.mSnapshotWindow.onDisplayStateChangeStart(displayId, brightnessState, state);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDisplayStateChangeStart$12(int state, float brightnessState, Listener o) {
            try {
                o.listener.onDisplayStateChangeStart(state, brightnessState, FingerprintUiManagerService.this.brightnessFloatToLcmLevel(brightnessState));
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Remote Exception", ex);
                o.dequeue();
            }
        }

        public void onDisplayStateChangeFinished(long physicalDisplayId, long displayId, final int state, final float brightnessState) {
            if (displayId == 0 || (FingerprintConfig.isFlipDevice() && displayId == DeviceStateProviderImpl.mFlipOuterDisplayId)) {
                synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                    if (FingerprintUiManagerService.this.mFingerprintUiState.displayActuallyState != state || FingerprintUiManagerService.this.mFingerprintUiState.displayActuallyBrightness * brightnessState <= 0.0f) {
                        FingerprintUiManagerService.debug("onDisplayStateChangeFinished(%d, %d, %s, %f)", Long.valueOf(physicalDisplayId), Long.valueOf(displayId), Display.stateToString(state), Float.valueOf(brightnessState));
                    }
                    FingerprintUiManagerService.this.mFingerprintUiState.displayActuallyState = state;
                    FingerprintUiManagerService.this.mFingerprintUiState.displayActuallyBrightness = brightnessState;
                }
                FingerprintUiManagerService.this.mDisplayStateListeners.forEach(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda12
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        this.f$0.lambda$onDisplayStateChangeFinished$13(state, brightnessState, (FingerprintUiManagerService.Listener) obj);
                    }
                });
            }
            if (FingerprintUiManagerService.this.mSnapshotWindow == null) {
                FingerprintUiManagerService.this.mSnapshotWindow = SnapshotWindow.getInstance(FingerprintUiManagerService.this.mContext);
            }
            if (FingerprintUiManagerService.this.mSnapshotWindow != null) {
                FingerprintUiManagerService.this.mSnapshotWindow.onDisplayStateChangeFinished(displayId, brightnessState, state);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDisplayStateChangeFinished$13(int state, float brightnessState, Listener o) {
            try {
                o.listener.onDisplayStateChangeFinished(state, brightnessState, FingerprintUiManagerService.this.brightnessFloatToLcmLevel(brightnessState));
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Remote Exception", ex);
                o.dequeue();
            }
        }

        public void setVivoFingerprintServiceCallback(VivoFingerprintServiceCallback callback) {
            FingerprintUiManagerService.this.mVivoFingerprintServiceCallback = callback;
        }

        public void notifyDeviceState(int deviceState) {
            if (FingerprintUiManagerService.this.mDeviceStateMonitor != null) {
                FingerprintUiManagerService.this.mDeviceStateMonitor.onDeviceStateChanged(deviceState);
            }
        }

        public void onFingerprintSensorPropertiesChanged() {
            FingerprintUiManagerService.debug("onFingerprintSensorPropertiesChanged", new Object[0]);
            synchronized (FingerprintUiManagerService.this.mFingerprintUiState) {
                FingerprintUiManagerService.this.mCallback.broadcast(new Consumer() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$2$$ExternalSyntheticLambda0
                    @Override // java.util.function.Consumer
                    public final void accept(Object obj) {
                        FingerprintUiManagerService.AnonymousClass2.lambda$onFingerprintSensorPropertiesChanged$14((IFingerprintUi) obj);
                    }
                });
            }
        }

        static /* synthetic */ void lambda$onFingerprintSensorPropertiesChanged$14(IFingerprintUi callback) {
            try {
                callback.onFingerprintSensorPropertiesChanged();
            } catch (RemoteException ex) {
                FingerprintUiManagerService.warning("Callback died!!!", ex);
            }
        }
    }

    private void enforceFingerprintUiOrShell() {
        if (Binder.getCallingUid() == 2000) {
            return;
        }
        enforceFingerprintUi();
    }

    private void enforceFingerprintUi() {
        this.mContext.enforceCallingOrSelfPermission("com.vivo.fingerprint.permission.USE_FINGERPRINTUI_MANAGER", TAG);
    }

    protected void dumpInternal(FileDescriptor fd, PrintWriter pw, String[] args) {
        synchronized (this.mFingerprintUiState) {
            pw.println("  mImeWindowVis=" + this.mImeWindowVis);
            pw.println("  mImeBackDisposition=" + this.mImeBackDisposition);
            pw.println("  mShowImeSwitcher=" + this.mShowImeSwitcher);
            pw.println("  mFingerprintUiState.crashCount=" + this.mFingerprintUiState.crashCount);
            pw.println("  mFingerprintUiState.displayState=" + Display.stateToString(this.mFingerprintUiState.displayState));
            pw.println("  mFingerprintUiState.displayBrightness=" + this.mFingerprintUiState.displayBrightness);
            pw.println("  Callback:");
            this.mCallback.dump(pw, "    --");
            pw.println();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void debug(String msg, Object... args) {
        if (DEBUG) {
            Slog.debug(TAG, String.format(msg, args));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void info(String msg) {
        Slog.info(TAG, msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void warning(String msg, Throwable tr) {
        Slog.warning(TAG, msg, tr);
    }

    private static class FingerprintUiState {
        int crashCount;
        DialogInfo dialogInfo;
        boolean dialogShow;
        float displayActuallyBrightness;
        int displayActuallyState;
        float displayBrightness;
        int displayState;

        private FingerprintUiState() {
        }

        void copyTo(FingerprintUiState state) {
            state.displayState = this.displayState;
            state.displayBrightness = this.displayBrightness;
            state.displayActuallyState = this.displayActuallyState;
            state.displayActuallyBrightness = this.displayActuallyBrightness;
            state.crashCount = this.crashCount;
            state.dialogShow = this.dialogShow;
            if (this.dialogInfo != null) {
                state.dialogInfo = new DialogInfo(this.dialogInfo);
            } else {
                state.dialogInfo = null;
            }
        }
    }

    private static class DialogInfo {
        String owner;
        int reason;
        long requestId;
        int sensorId;
        int type;

        DialogInfo(String o, int s, int t, int r, long re) {
            this.owner = o;
            this.sensorId = s;
            this.type = t;
            this.reason = r;
            this.requestId = re;
        }

        DialogInfo(DialogInfo from) {
            copyFrom(from);
        }

        void copyFrom(DialogInfo from) {
            this.owner = from.owner;
            this.sensorId = from.sensorId;
            this.type = from.type;
            this.reason = from.reason;
            this.requestId = from.requestId;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class Listener<T extends IInterface> implements IBinder.DeathRecipient {
        private CopyOnWriteArrayList<Listener<T>> container;
        private T listener;

        Listener(CopyOnWriteArrayList<Listener<T>> container, T listener) {
            this.container = container;
            this.listener = listener;
        }

        boolean enqueue() throws RemoteException {
            this.container.add(this);
            try {
                this.listener.asBinder().linkToDeath(this, 0);
                return true;
            } catch (RemoteException e) {
                this.container.remove(this);
                return false;
            }
        }

        void dequeue() {
            this.container.removeIf(new Predicate() { // from class: com.android.server.biometrics.sensors.fingerprint.FingerprintUiManagerService$Listener$$ExternalSyntheticLambda0
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return this.f$0.lambda$dequeue$0((FingerprintUiManagerService.Listener) obj);
                }
            });
            IBinder binder = this.listener.asBinder();
            if (binder.isBinderAlive()) {
                try {
                    binder.unlinkToDeath(this, 0);
                } catch (NoSuchElementException e) {
                    Slog.error(FingerprintUiManagerService.TAG, "unlinkToDeath issue!", e);
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ boolean lambda$dequeue$0(Listener e) {
            return e.listener == this.listener;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            dequeue();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyTouchService(boolean result) {
        if (this.mVivoFactory == null) {
            this.mVivoFactory = VivoFrameworkFactory.getFrameworkFactoryImpl();
            if (this.mVivoFactory == null) {
                Slog.error(TAG, "mVivoFactory is null");
                return;
            }
        }
        if (result) {
            this.mVivoFactory.getTouchScreenManager().touchScreenPhoneStateSet("fp_authenticate:vts:2");
        } else {
            this.mVivoFactory.getTouchScreenManager().touchScreenPhoneStateSet("fp_authenticate:vts:1");
        }
    }
}
