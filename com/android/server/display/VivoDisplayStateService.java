package com.android.server.display;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.display.IVivoDisplayStateService;
import android.hardware.display.IVivoDisplayStateServiceCallback;
import android.hardware.display.VivoDisplayModule;
import android.hardware.display.VivoDisplayStateInternal;
import android.net.Uri;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.PowerManagerInternal;
import android.os.RemoteException;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.SparseArray;
import android.view.Display;
import com.android.server.LocalServices;
import com.android.server.SystemService;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.services.security.server.VivoPermissionUtils;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import vivo.app.VivoFrameworkFactory;
import vivo.app.pem.AbsVivoEventManager;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoDisplayStateService extends SystemService {
    private static boolean DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final String HLPM_MODE_NODE_VALUE_2NIT = "0";
    private static final String HLPM_MODE_NODE_VALUE_50NIT = "1";
    private static final int INVALID_MODULE_ID = -1;
    private static final String KEY_VIVO_LOG_CTRL = "persist.sys.log.ctrl";
    private static final String MODULE_NAME_CAMERA = "VivoCamera";
    private static final String MODULE_NAME_LIGHT = "light";
    private static final String PRIMARY_HLPM_MODE_NODE = "/sys/lcm/oled_hlpmmode";
    private static final String SECONDARY_HLPM_MODE_NODE = "/sys/lcm/oled_hlpmmode1";
    private static final String TAG = "VivoDisplayStateService";
    private int DISPLAY_ID_SECONDARY;
    private boolean mAlwaysOnEnabled;
    private final SparseArray<CallbackRecord> mCallbacks;
    private Context mContext;
    private DeviceStateManager.DeviceStateCallback mDeviceStateCallback;
    private final SparseArray<DisplayController> mDisplayControllers;
    private DisplayManagerInternal mDisplayManagerInternal;
    private DisplayManager mGlobalDisplayManager;
    private Handler mHandler;
    private boolean mIsFoldPhone;
    private final SparseArray<ModuleMonitor> mModuleMonitors;
    private Handler mPowerHandler;
    private PowerManagerInternal mPowerManagerInternal;
    private int mPrimaryDisplayBacklight;
    private int mPrimaryDisplayPendingBacklight;
    private int mPrimaryDisplayPendingState;
    private int mPrimaryDisplayState;
    private int mSecondaryDisplayBacklight;
    private int mSecondaryDisplayPendingBacklight;
    private int mSecondaryDisplayPendingState;
    private int mSecondaryDisplayState;
    private SettingsObserver mSettingsObserver;
    private boolean mShuttingDown;
    private boolean mSupportMultiDisplay;
    private boolean mSuppressed;
    private boolean mSystemReady;
    private final ArrayList<CallbackRecord> mTempCallbacks;
    private HandlerThread mThread;

    public VivoDisplayStateService(Context context) {
        super(context);
        this.mCallbacks = new SparseArray<>();
        this.mTempCallbacks = new ArrayList<>();
        this.mModuleMonitors = new SparseArray<>();
        this.mDisplayControllers = new SparseArray<>();
        this.DISPLAY_ID_SECONDARY = 4096;
        this.mIsFoldPhone = false;
        this.mDeviceStateCallback = new DeviceStateManager.DeviceStateCallback() { // from class: com.android.server.display.VivoDisplayStateService.3
            private int mDeviceState = -1;

            public void onDeviceStateChanged(DeviceState deviceState) {
                int state = deviceState.getIdentifier();
                if (this.mDeviceState != state) {
                    this.mDeviceState = state;
                    switch (state) {
                        case 0:
                        case 102:
                        case 104:
                        case 105:
                            DisplayController displayControllerPrimary = (DisplayController) VivoDisplayStateService.this.mDisplayControllers.get(0);
                            if (displayControllerPrimary != null) {
                                displayControllerPrimary.mDisplayModuleController.enableDisableBlackOverlay(false);
                                break;
                            }
                            break;
                        case 1:
                            DisplayController displayControllerSecondary = (DisplayController) VivoDisplayStateService.this.mDisplayControllers.get(DeviceStateProviderImpl.mFlipOuterDisplayId);
                            if (displayControllerSecondary != null) {
                                displayControllerSecondary.mDisplayModuleController.enableDisableBlackOverlay(false);
                                break;
                            }
                            break;
                    }
                }
            }
        };
        this.mContext = context;
        if (DeviceStateProviderImpl.mIsFlipPhone) {
            this.DISPLAY_ID_SECONDARY = 1;
        }
        this.mPowerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
        this.mPowerHandler = this.mPowerManagerInternal.getPowerThreadHandler();
        this.mDisplayManagerInternal = (DisplayManagerInternal) getLocalService(DisplayManagerInternal.class);
        this.mThread = new HandlerThread(TAG);
        this.mThread.start();
        this.mHandler = new Handler(this.mThread.getLooper());
    }

    public void onStart() {
        publishBinderService("vivo_display_state", new VivoDisplayStateServiceWrapper());
        publishLocalService(VivoDisplayStateInternal.class, new LocalService());
        this.mSystemReady = false;
        this.mSupportMultiDisplay = DeviceStateProviderImpl.mIsFlipPhone;
        this.mPrimaryDisplayState = 0;
        this.mPrimaryDisplayBacklight = -1;
        this.mSecondaryDisplayState = 0;
        this.mSecondaryDisplayBacklight = -1;
        this.mPrimaryDisplayPendingState = 0;
        this.mPrimaryDisplayPendingBacklight = -1;
        this.mSecondaryDisplayPendingState = 0;
        this.mSecondaryDisplayPendingBacklight = -1;
    }

    public void systemReady() {
        synchronized (this) {
            if (DEBUG) {
                VSlog.d(TAG, "system is ready: primary-display: " + Display.stateToString(this.mPrimaryDisplayState) + VivoWmsFoldUiUtil.COLON_SEPARATOR + this.mPrimaryDisplayBacklight + " pending: " + Display.stateToString(this.mPrimaryDisplayPendingState) + VivoWmsFoldUiUtil.COLON_SEPARATOR + this.mPrimaryDisplayPendingBacklight + " secondary-display: " + Display.stateToString(this.mSecondaryDisplayState) + VivoWmsFoldUiUtil.COLON_SEPARATOR + this.mSecondaryDisplayBacklight + " pending: " + Display.stateToString(this.mSecondaryDisplayPendingState) + VivoWmsFoldUiUtil.COLON_SEPARATOR + this.mSecondaryDisplayPendingBacklight);
            }
            if (this.mSupportMultiDisplay) {
                this.mDisplayControllers.put(0, new DisplayController(0, this.mContext, this.mPrimaryDisplayState, this.mPrimaryDisplayBacklight, this.mPrimaryDisplayPendingState, this.mPrimaryDisplayPendingBacklight));
                this.mDisplayControllers.put(this.DISPLAY_ID_SECONDARY, new DisplayController(this.DISPLAY_ID_SECONDARY, this.mContext, this.mSecondaryDisplayState, this.mSecondaryDisplayBacklight, this.mSecondaryDisplayPendingState, this.mSecondaryDisplayPendingBacklight));
                ((DeviceStateManager) this.mContext.getSystemService(DeviceStateManager.class)).registerCallback(new HandlerExecutor(this.mPowerHandler), this.mDeviceStateCallback);
            } else {
                this.mDisplayControllers.put(0, new DisplayController(0, this.mContext, this.mPrimaryDisplayState, this.mPrimaryDisplayBacklight, this.mPrimaryDisplayPendingState, this.mPrimaryDisplayPendingBacklight));
            }
            this.mSystemReady = true;
        }
        ContentResolver resolver = this.mContext.getContentResolver();
        this.mSettingsObserver = new SettingsObserver(this.mPowerHandler);
        resolver.registerContentObserver(Settings.Secure.getUriFor("doze_always_on"), false, this.mSettingsObserver, -1);
        resolver.registerContentObserver(Settings.Secure.getUriFor("vivo_keyguard_aod_type"), false, this.mSettingsObserver, -1);
    }

    private final class SettingsObserver extends ContentObserver {
        public SettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoDisplayStateService.this.handleSettingsChanged();
            if (Settings.Secure.getUriFor("vivo_keyguard_aod_type").equals(uri)) {
                boolean open = Settings.Secure.getIntForUser(VivoDisplayStateService.this.mContext.getContentResolver(), "vivo_keyguard_aod_type", -1, -2) == 2;
                for (int i = 0; i < VivoDisplayStateService.this.mDisplayControllers.size(); i++) {
                    VivoDisplayModuleController displayController = ((DisplayController) VivoDisplayStateService.this.mDisplayControllers.get(i)).mDisplayModuleController;
                    if (displayController != null) {
                        displayController.setKeyguardAodOpen(open);
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSettingsChanged() {
        this.mAlwaysOnEnabled = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "doze_always_on", 0, -2) != 0;
    }

    private final class LocalService extends VivoDisplayStateInternal {
        private LocalService() {
        }

        public void suppressAmbientDisplay(final boolean isSuppressed) {
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.LocalService.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoDisplayStateService.this.suppressAmbientDisplayInternal(isSuppressed);
                }
            });
        }

        public void onBacklightStateChanged(final int displayId, final int state, final int brightness) {
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.LocalService.2
                @Override // java.lang.Runnable
                public void run() {
                    VivoDisplayStateService.this.onBacklightStateChangedInternal(displayId, state, brightness);
                }
            });
        }

        public void requestOverlayDismiss(final int displayId, final int moduleId) {
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.LocalService.3
                @Override // java.lang.Runnable
                public void run() {
                    VivoDisplayStateService.this.requestOverlayDismissInternal(displayId, moduleId);
                }
            });
        }

        public void onBacklightStateBeginChange(final int displayId, final int state, final int brightness) {
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.LocalService.4
                @Override // java.lang.Runnable
                public void run() {
                    VivoDisplayStateService.this.onBacklightStateBeginChangeInternal(displayId, state, brightness);
                }
            });
        }

        public void onForceNoChangeVDSSChange(final int displayId, final boolean forceOnNoChangeVDSS) {
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.LocalService.5
                @Override // java.lang.Runnable
                public void run() {
                    VivoDisplayStateService.this.onForceNoChangeVDSSChangeInternal(displayId, forceOnNoChangeVDSS);
                }
            });
        }

        public void requestDisplayState(final int displayId, final int moduleId, final int state, final int brightness) {
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.LocalService.6
                @Override // java.lang.Runnable
                public void run() {
                    if (VivoDisplayStateService.this.mDisplayManagerInternal.isDozeOrSuspendMode(displayId) || moduleId == -2) {
                        VivoDisplayStateService.this.requestDisplayStateInternal(displayId, moduleId, state, brightness, true);
                    }
                }
            });
        }

        public void shutDown() {
            VivoDisplayStateService.this.mShuttingDown = true;
        }

        public Handler getVivoDisplayStateHandler() {
            return VivoDisplayStateService.this.mHandler;
        }

        public void requestDisplayOverlayShow(final boolean show, final int displayId) {
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.LocalService.7
                @Override // java.lang.Runnable
                public void run() {
                    DisplayController displayController = (DisplayController) VivoDisplayStateService.this.mDisplayControllers.get(displayId);
                    if (displayController != null) {
                        displayController.mDisplayModuleController.enableDisableBlackOverlay(show);
                    }
                }
            });
        }
    }

    private final class VivoDisplayStateServiceWrapper extends IVivoDisplayStateService.Stub {
        private VivoDisplayStateServiceWrapper() {
        }

        public int registerDisplayModule(IBinder token, int displayId, VivoDisplayModule displayModule) {
            return VivoDisplayStateService.this.registerDisplayModuleInternal(token, displayId, displayModule);
        }

        public int registerModule(IBinder token, int displayId, String module) {
            return VivoDisplayStateService.this.registerModuleInternal(token, displayId, module);
        }

        public void notifyContentState(final int displayId, final int moduleId, final boolean visible) {
            VSlog.d(VivoDisplayStateService.TAG, "notifyContentState, displayId = " + displayId + ", visible = " + visible + ", callingPid = " + Binder.getCallingPid() + ", callingUid = " + Binder.getCallingUid());
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.VivoDisplayStateServiceWrapper.1
                @Override // java.lang.Runnable
                public void run() {
                    VivoDisplayStateService.this.notifyContentStateInternal(displayId, moduleId, visible);
                }
            });
        }

        public void requestDisplayState(final int displayId, final int moduleId, final int state, final int brightness) {
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.VivoDisplayStateServiceWrapper.2
                @Override // java.lang.Runnable
                public void run() {
                    VivoDisplayStateService.this.requestDisplayStateInternal(displayId, moduleId, state, brightness, false);
                }
            });
        }

        public void registerCallback(final IVivoDisplayStateServiceCallback callback) {
            final int callingPid = Binder.getCallingPid();
            if (callback == null) {
                throw new IllegalArgumentException("listener must not be null");
            }
            if (VivoDisplayStateService.this.mCallbacks.get(callingPid) != null) {
                throw new SecurityException("The calling process has already registered an IVivoDisplayStateServiceCallback.");
            }
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.VivoDisplayStateServiceWrapper.3
                @Override // java.lang.Runnable
                public void run() throws RemoteException {
                    VivoDisplayStateService.this.registerCallbackInternal(callback, callingPid);
                }
            });
        }

        public VivoDisplayModule getVivoDisplayModuleInfo(int displayId, int moduleId, String moduleStr) {
            return VivoDisplayStateService.this.getVivoDisplayModuleInfoInternal(displayId, moduleId, moduleStr);
        }

        public void requestOverlayState(final int displayId, final int moduleId, final boolean show) {
            VSlog.d(VivoDisplayStateService.TAG, "requestOverlayState, displayId = " + displayId + ", show = " + show + ", callingPid = " + Binder.getCallingPid() + ", callingUid = " + Binder.getCallingUid());
            VivoDisplayStateService.this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.VivoDisplayStateServiceWrapper.4
                @Override // java.lang.Runnable
                public void run() {
                    VivoDisplayStateService.this.requestOverlayStateInternal(displayId, moduleId, show);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestOverlayStateInternal(int displayId, int moduleId, boolean show) {
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return;
        }
        DisplayController displayController = this.mDisplayControllers.get(displayId);
        if (displayController != null) {
            displayController.requestOverlayState(moduleId, show);
        } else {
            VSlog.w(TAG, "request overlay dismiss denied/invalid display controller");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int registerDisplayModuleInternal(IBinder binderToken, int displayId, VivoDisplayModule displayModule) {
        int moduleId;
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return -1;
        }
        long token = Binder.clearCallingIdentity();
        try {
            synchronized (this) {
                DisplayController displayController = this.mDisplayControllers.get(displayId);
                if (displayController != null) {
                    moduleId = displayController.registerDisplayModule(displayModule);
                } else {
                    moduleId = -1;
                    VSlog.w(TAG, "register module denied/invalid display controller");
                }
                registerModuleMonitor(binderToken, displayId, moduleId, displayModule.getName().toString());
            }
            return moduleId;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int registerModuleInternal(IBinder binderToken, int displayId, String module) {
        int moduleId;
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return -1;
        }
        long token = Binder.clearCallingIdentity();
        try {
            synchronized (this) {
                DisplayController displayController = this.mDisplayControllers.get(displayId);
                if (displayController != null) {
                    moduleId = displayController.registerDisplayModule(module);
                } else {
                    moduleId = -1;
                    VSlog.w(TAG, "register module denied/invalid display controller");
                }
                registerModuleMonitor(binderToken, displayId, moduleId, module);
            }
            return moduleId;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void registerModuleMonitor(IBinder token, int displayId, int moduleId, String module) {
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return;
        }
        if (-1 == moduleId) {
            VSlog.w(TAG, "registerModuleMonitor denied/invalid module id");
        } else if (this.mModuleMonitors.get(moduleId) != null) {
            VSlog.w(TAG, "registerModuleMonitor denied/module monitor is already registered");
        } else {
            ModuleMonitor moduleMonitor = new ModuleMonitor(displayId, moduleId, token, module);
            this.mModuleMonitors.put(moduleId, moduleMonitor);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyContentStateInternal(int displayId, int moduleId, boolean visible) {
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return;
        }
        DisplayController displayController = this.mDisplayControllers.get(displayId);
        if (displayController != null) {
            displayController.updateDisplayContent(moduleId, visible);
        } else {
            VSlog.w(TAG, "notify content state denied/invalid display controller");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestDisplayStateInternal(int displayId, int moduleId, int state, int brightness, boolean internalCall) {
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return;
        }
        if (this.mShuttingDown) {
            VSlog.e(TAG, "request display state denied/system is shutting down");
            return;
        }
        DisplayController displayController = this.mDisplayControllers.get(displayId);
        if (displayController != null) {
            displayController.requestDisplayState(moduleId, state, brightness, !internalCall, internalCall);
        } else {
            VSlog.w(TAG, "request display state denied/invalid display controller");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onForceNoChangeVDSSChangeInternal(int displayId, boolean forceOnNoChangeVDSS) {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void suppressAmbientDisplayInternal(boolean isSuppressed) {
        if (this.mSuppressed != isSuppressed) {
            VSlog.d(TAG, "suppressAmbientDisplay oldSuppressed = " + this.mSuppressed + ", newSuppressed = " + isSuppressed + ", alwaysOnEnabled = " + this.mAlwaysOnEnabled);
            this.mSuppressed = isSuppressed;
            if (this.mAlwaysOnEnabled) {
                updateAmbientDisplayState();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateAmbientDisplayState() {
        this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.1
            @Override // java.lang.Runnable
            public void run() {
                DisplayController displayController = (DisplayController) VivoDisplayStateService.this.mDisplayControllers.get(0);
                if (!VivoDisplayStateService.this.mSuppressed) {
                    displayController.requestDisplayState(-1, 3, 0, false, true);
                } else {
                    displayController.requestDisplayState(-1, 1, 0, false, true);
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onBacklightStateBeginChangeInternal(int displayId, int state, int brightness) {
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return;
        }
        boolean isChangedLight = false;
        if (displayId == 0) {
            if ((this.mIsFoldPhone || DeviceStateProviderImpl.mIsFlipPhone) && this.mPrimaryDisplayPendingState == 3 && state != this.mPrimaryDisplayPendingState) {
                isChangedLight = true;
            }
            this.mPrimaryDisplayPendingState = state;
            if (this.mPrimaryDisplayPendingBacklight <= 0 && brightness > 0) {
                isChangedLight = true;
            }
            this.mPrimaryDisplayPendingBacklight = brightness;
        } else if (this.DISPLAY_ID_SECONDARY == displayId) {
            this.mSecondaryDisplayPendingState = state;
            if (this.mSecondaryDisplayPendingBacklight <= 0 && brightness > 0) {
                isChangedLight = true;
            }
            this.mSecondaryDisplayPendingBacklight = brightness;
        }
        if ((DeviceStateProviderImpl.mIsFlipPhone || this.mIsFoldPhone) && isChangedLight) {
            DisplayController displayControllerPrimary = this.mDisplayControllers.get(0);
            DisplayController displayControllerSecondary = this.mDisplayControllers.get(this.DISPLAY_ID_SECONDARY);
            if (displayControllerPrimary != null) {
                displayControllerPrimary.releaseDrawWakeLock();
            }
            if (displayControllerSecondary != null) {
                displayControllerSecondary.releaseDrawWakeLock();
            }
        }
        DisplayController displayController = this.mDisplayControllers.get(displayId);
        if (displayController != null) {
            displayController.onDisplayStateBeginChange(state, brightness);
        } else {
            VSlog.w(TAG, "backlight state begin change denied/invalid display controller");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onBacklightStateChangedInternal(int displayId, int state, int brightness) {
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return;
        }
        if (displayId == 0) {
            this.mPrimaryDisplayState = state;
            this.mPrimaryDisplayBacklight = brightness;
        } else if (this.DISPLAY_ID_SECONDARY == displayId) {
            this.mSecondaryDisplayState = state;
            this.mSecondaryDisplayBacklight = brightness;
        }
        DisplayController displayController = this.mDisplayControllers.get(displayId);
        if (displayController != null) {
            displayController.onDisplayStateChanged(state, brightness);
        } else {
            VSlog.w(TAG, "backlight state changed denied/invalid display controller");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestOverlayDismissInternal(int displayId, int moduleId) {
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return;
        }
        DisplayController displayController = this.mDisplayControllers.get(displayId);
        if (displayController != null) {
            displayController.requestOverlayState(moduleId, false);
        } else {
            VSlog.w(TAG, "request overlay dismiss denied/invalid display controller");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public VivoDisplayModule getVivoDisplayModuleInfoInternal(int displayId, int moduleId, String moduleStr) {
        if (!checkVaildDisplay(displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return null;
        }
        VivoDisplayModule displayModule = null;
        long token = Binder.clearCallingIdentity();
        try {
            synchronized (this) {
                DisplayController displayController = this.mDisplayControllers.get(displayId);
                if (displayController != null) {
                    displayModule = displayController.getVivoDisplayModuleInfo(moduleId, moduleStr);
                } else {
                    VSlog.w(TAG, "get vivo display module info denied/invalid display controller");
                }
            }
            return displayModule;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerCallbackInternal(IVivoDisplayStateServiceCallback callback, int callingPid) throws RemoteException {
        CallbackRecord record = new CallbackRecord(callingPid, callback);
        try {
            IBinder binder = callback.asBinder();
            binder.linkToDeath(record, 0);
            this.mCallbacks.put(callingPid, record);
            dispatchListenerRegisteredEvent(record);
        } catch (RemoteException ex) {
            throw new RuntimeException(ex);
        }
    }

    private void dispatchListenerRegisteredEvent(CallbackRecord record) {
        if (record == null) {
            VSlog.w(TAG, "dispatch listener registered event denied/invalid listener");
            return;
        }
        DisplayController primaryDisplayController = this.mDisplayControllers.get(0);
        ArrayList<VivoDisplayModule> primaryDisplayContent = new ArrayList<>();
        if (primaryDisplayController != null) {
            primaryDisplayContent = primaryDisplayController.acquireDisplayContentDetail();
        }
        DisplayController secondaryDisplayController = this.mDisplayControllers.get(this.DISPLAY_ID_SECONDARY);
        ArrayList<VivoDisplayModule> secondaryDisplayContent = new ArrayList<>();
        if (secondaryDisplayController != null) {
            secondaryDisplayContent = secondaryDisplayController.acquireDisplayContentDetail();
        }
        record.notifyListenerRegisteredEventAsync(primaryDisplayContent, secondaryDisplayContent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void dispatchDisplayEvent(int displayId, boolean globalVisible, String module, boolean moduleVisible) {
        int numCallbacks;
        synchronized (this) {
            numCallbacks = this.mCallbacks.size();
            this.mTempCallbacks.clear();
            for (int i = 0; i < numCallbacks; i++) {
                this.mTempCallbacks.add(this.mCallbacks.valueAt(i));
            }
        }
        for (int i2 = 0; i2 < numCallbacks; i2++) {
            this.mTempCallbacks.get(i2).notifyDisplayContentEventAsync(displayId, globalVisible, module, moduleVisible);
        }
        this.mTempCallbacks.clear();
    }

    private final class ModuleMonitor implements IBinder.DeathRecipient {
        public final int mDisplayId;
        public final String mDisplayStr;
        public final String mModule;
        public final int mModuleId;
        private final IBinder mToken;

        public ModuleMonitor(int displayId, int moduleId, IBinder token, String module) throws RemoteException {
            this.mDisplayId = displayId;
            this.mModuleId = moduleId;
            this.mToken = token;
            this.mModule = module;
            this.mDisplayStr = this.mDisplayId == 0 ? "primary-display" : "secondary-display";
            if (VivoDisplayStateService.DEBUG) {
                VSlog.d(VivoDisplayStateService.TAG, "ModuleMonitor: " + this.mDisplayStr + " " + this.mModule + " with id " + this.mModuleId);
            }
            if (token != null) {
                try {
                    token.linkToDeath(this, 0);
                } catch (RemoteException ex) {
                    throw new RuntimeException(ex);
                }
            }
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VivoDisplayStateService.this.onMonitorDied(this);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onMonitorDied(final ModuleMonitor monitor) {
        synchronized (this) {
            VSlog.w(TAG, monitor.mDisplayStr + " " + monitor.mModule + " died");
            this.mModuleMonitors.remove(monitor.mModuleId);
            this.mPowerHandler.post(new Runnable() { // from class: com.android.server.display.VivoDisplayStateService.2
                @Override // java.lang.Runnable
                public void run() {
                    VivoDisplayStateService.this.notifyContentStateInternal(monitor.mDisplayId, monitor.mModuleId, false);
                }
            });
        }
    }

    private final class CallbackRecord implements IBinder.DeathRecipient {
        private final IVivoDisplayStateServiceCallback mCallback;
        public final int mPid;

        public CallbackRecord(int pid, IVivoDisplayStateServiceCallback callback) {
            this.mPid = pid;
            this.mCallback = callback;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            if (VivoDisplayStateService.DEBUG) {
                VSlog.d(VivoDisplayStateService.TAG, "Display state listener for pid " + this.mPid + " died.");
            }
            VivoDisplayStateService.this.onCallbackDied(this);
        }

        public void notifyDisplayContentEventAsync(int displayId, boolean globalVisible, String module, boolean moduleVisible) {
            if (this.mCallback == null) {
                VSlog.w(VivoDisplayStateService.TAG, "notifyDisplayContentEventAsync denied/invalid callback");
                return;
            }
            try {
                this.mCallback.onDisplayContentEvent(displayId, globalVisible, module, moduleVisible);
            } catch (RemoteException ex) {
                VSlog.w(VivoDisplayStateService.TAG, "Failed to notify process " + this.mPid + " display content event, assuming it died.", ex);
                binderDied();
            }
        }

        public void notifyListenerRegisteredEventAsync(ArrayList<VivoDisplayModule> primaryDisplayContent, ArrayList<VivoDisplayModule> secondaryDisplayContent) {
            if (this.mCallback == null) {
                VSlog.w(VivoDisplayStateService.TAG, "notifyListenerRegisteredEventAsync denied/invalid callback");
                return;
            }
            try {
                this.mCallback.onListenerRegistered(primaryDisplayContent, secondaryDisplayContent);
            } catch (RemoteException ex) {
                VSlog.w(VivoDisplayStateService.TAG, "Failed to notify process " + this.mPid + " listener registered event, assuming it died.", ex);
                binderDied();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onCallbackDied(CallbackRecord record) {
        synchronized (this) {
            this.mCallbacks.remove(record.mPid);
        }
    }

    private final class DisplayController {
        private int mDisplayBacklight;
        private boolean mDisplayContentVisible = false;
        private Context mDisplayContext;
        private int mDisplayId;
        private DisplayManager mDisplayManager;
        private VivoDisplayModuleController mDisplayModuleController;
        private int mDisplayPendingBacklight;
        private int mDisplayPendingState;
        private int mDisplayState;
        private String mDisplayStr;
        private PowerManager.WakeLock mDrawWakeLock;
        private PowerManager mPowerManager;
        private boolean mShowOverlay;
        private AbsVivoEventManager mVivoEventManager;

        public DisplayController(int displayId, Context context, int state, int backlight, int pendingState, int pendingBacklight) {
            this.mVivoEventManager = null;
            this.mDisplayId = displayId;
            this.mDisplayContext = context;
            this.mDisplayState = state;
            this.mDisplayBacklight = backlight;
            this.mDisplayPendingState = pendingState;
            this.mDisplayPendingBacklight = pendingBacklight;
            this.mDisplayModuleController = new VivoDisplayModuleController(this.mDisplayContext, this.mDisplayId);
            this.mDisplayStr = this.mDisplayId == 0 ? "primary-display" : "secondary-display";
            this.mPowerManager = (PowerManager) this.mDisplayContext.getSystemService("power");
            this.mDisplayManager = (DisplayManager) this.mDisplayContext.getSystemService("display");
            this.mDrawWakeLock = this.mPowerManager.newWakeLock(128, "VivoDisplayStateService-" + this.mDisplayStr);
            setDrawWakeLockDisplayId();
            this.mVivoEventManager = VivoFrameworkFactory.getFrameworkFactoryImpl().getVivoEventManager((Context) null);
        }

        public void onDisplayStateChanged(int displayState, int backlight) {
            if (this.mDisplayState != displayState || ((this.mDisplayBacklight <= 0 && backlight > 0) || (this.mDisplayBacklight > 0 && backlight <= 0))) {
                VSlog.d(VivoDisplayStateService.TAG, this.mDisplayStr + " onDisplayStateChanged " + Display.stateToString(this.mDisplayState) + " to " + Display.stateToString(displayState) + " backlight: " + this.mDisplayBacklight + " to " + backlight);
            }
            if (VivoDisplayStateService.this.mAlwaysOnEnabled && 2 == this.mDisplayState && 1 == displayState) {
                VivoDisplayStateService.this.updateAmbientDisplayState();
            }
            if ((this.mDisplayBacklight > 0 && backlight <= 0) || (-1 == this.mDisplayBacklight && backlight == 0)) {
                VSlog.i(VivoDisplayStateService.TAG, "onDisplayStateChanged: " + this.mDisplayStr + " turns off, alwaysOnEnabled = " + VivoDisplayStateService.this.mAlwaysOnEnabled + ", suppressed = " + VivoDisplayStateService.this.mSuppressed);
                if (this.mDisplayModuleController != null) {
                    this.mDisplayModuleController.updateAllModuleRequestState(1);
                }
                if (this.mDisplayContentVisible && this.mDisplayModuleController != null) {
                    this.mDisplayModuleController.enableDisableBlackOverlay(true);
                }
            }
            if (this.mDisplayBacklight <= 0 && backlight > 0) {
                VSlog.i(VivoDisplayStateService.TAG, "remove overlay now");
                this.mDisplayModuleController.enableDisableBlackOverlay(false);
            }
            if (this.mShowOverlay && this.mDisplayBacklight > 0 && backlight <= 0 && this.mDisplayModuleController != null) {
                VSlog.i(VivoDisplayStateService.TAG, "onDisplayStateChanged: " + this.mDisplayStr + " show overlay");
                this.mShowOverlay = false;
                this.mDisplayModuleController.enableDisableBlackOverlay(true);
            }
            if (1 == this.mDisplayState && ((3 == displayState || 4 == displayState) && !this.mDisplayContentVisible && this.mDisplayManager != null && !this.mPowerManager.isInteractive() && (!VivoDisplayStateService.this.mAlwaysOnEnabled || VivoDisplayStateService.this.mSuppressed))) {
                VSlog.i(VivoDisplayStateService.TAG, "onDisplayStateChanged: " + this.mDisplayStr + " reset STATE_OFF");
                VivoDisplayStateService.this.mDisplayManagerInternal.setAodDisplayState(this.mDisplayId, 1);
            }
            this.mDisplayState = displayState;
            this.mDisplayBacklight = backlight;
        }

        public void onDisplayStateBeginChange(int displayState, int backlight) {
            if ((this.mDisplayPendingState != displayState || ((this.mDisplayPendingBacklight <= 0 && backlight > 0) || (this.mDisplayPendingBacklight > 0 && backlight <= 0))) && VivoDisplayStateService.DEBUG) {
                VSlog.d(VivoDisplayStateService.TAG, this.mDisplayStr + " onDisplayStateBeginChange " + Display.stateToString(this.mDisplayPendingState) + " to " + Display.stateToString(displayState) + " backlight: " + this.mDisplayPendingBacklight + " to " + backlight);
            }
            if (this.mDisplayPendingBacklight <= 0 && backlight > 0) {
                VSlog.i(VivoDisplayStateService.TAG, "onDisplayStateBeginChange: " + this.mDisplayStr + " turns on");
                releaseDrawWakeLock();
                if (this.mDisplayModuleController != null) {
                    this.mDisplayModuleController.updateAllModuleRequestState(2);
                }
            }
            this.mDisplayPendingState = displayState;
            this.mDisplayPendingBacklight = backlight;
        }

        public void requestOverlayState(int moduleId, boolean show) {
            if (this.mDisplayModuleController == null) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + " request overlay denied/invalid display state machine, show = " + show);
                return;
            }
            if (!this.mDisplayModuleController.isModuleRegistered(moduleId)) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + " request overlay denied/invalid moduleId, show = " + show);
                return;
            }
            String moduleStr = this.mDisplayModuleController.getModuleStr(moduleId);
            VSlog.i(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + moduleStr + " request overlay show = " + show);
            if (show) {
                this.mShowOverlay = true;
                if (this.mDisplayPendingBacklight <= 0 && this.mDisplayBacklight <= 0 && this.mDisplayModuleController != null) {
                    this.mDisplayModuleController.enableDisableBlackOverlay(true);
                    this.mShowOverlay = false;
                    return;
                } else {
                    VSlog.d(VivoDisplayStateService.TAG, "requestOverlayState show failed because brightness is not off");
                    return;
                }
            }
            this.mShowOverlay = false;
            if (2 == this.mDisplayState && this.mDisplayModuleController != null) {
                this.mDisplayModuleController.enableDisableBlackOverlay(false);
            }
        }

        public int registerDisplayModule(VivoDisplayModule displayModule) {
            if (this.mDisplayModuleController == null) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + " register module denied/invalid display state machine");
                return -1;
            }
            String module = displayModule.getName().toString();
            if (this.mDisplayModuleController.isModuleRegistered(module)) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + " register module denied/" + module + " is already registered");
                return this.mDisplayModuleController.getModuleId(module);
            }
            return this.mDisplayModuleController.registerModule(displayModule);
        }

        public int registerDisplayModule(String module) {
            if (this.mDisplayModuleController == null) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + " register module denied/invalid display state machine");
                return -1;
            }
            if (this.mDisplayModuleController.isModuleRegistered(module)) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + " register module denied/" + module + " is already registered");
                return this.mDisplayModuleController.getModuleId(module);
            }
            return this.mDisplayModuleController.registerModule(module);
        }

        public VivoDisplayModule getVivoDisplayModuleInfo(int moduleId, String moduleStr) {
            if (this.mDisplayModuleController == null) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + " get vivo display module info denied/invalid display state machine");
                return null;
            }
            if (this.mDisplayModuleController.isModuleRegistered(moduleId)) {
                return this.mDisplayModuleController.getVivoDisplayModuleInfo(moduleId);
            }
            if (this.mDisplayModuleController.isModuleRegistered(moduleStr)) {
                return this.mDisplayModuleController.getVivoDisplayModuleInfo(this.mDisplayModuleController.getModuleId(moduleStr));
            }
            return null;
        }

        public void updateDisplayContent(int moduleId, boolean visible) {
            if (this.mDisplayModuleController == null) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + " update content denied/invalid display state machine");
                return;
            }
            if (!this.mDisplayModuleController.isModuleRegistered(moduleId)) {
                VSlog.e(VivoDisplayStateService.TAG, this.mDisplayStr + " update content denied/invalid moduleId");
                return;
            }
            String module = this.mDisplayModuleController.getModuleStr(moduleId);
            boolean oldDisplayModuleContentVisible = this.mDisplayModuleController.displayModuleContentVisible(module);
            if (oldDisplayModuleContentVisible == visible) {
                return;
            }
            boolean oldDisplayContentVisible = this.mDisplayContentVisible;
            this.mDisplayModuleController.updateDisplayContentState(module, visible);
            this.mDisplayContentVisible = this.mDisplayModuleController.displayContentVisible();
            boolean displayModuleContentVisible = this.mDisplayModuleController.displayModuleContentVisible(module);
            VSlog.i(VivoDisplayStateService.TAG, "display: " + this.mDisplayStr + " module: " + module + " oldState: " + oldDisplayModuleContentVisible + " newState: " + displayModuleContentVisible + " oldGlobalState: " + oldDisplayContentVisible + " newGlobalState: " + this.mDisplayContentVisible);
            if (oldDisplayModuleContentVisible && !displayModuleContentVisible) {
                int moduleRequestState = this.mDisplayModuleController.getModuleRequestState(module);
                int pendingRequestState = this.mDisplayBacklight == 0 ? 1 : 2;
                int pendingState = this.mDisplayContentVisible ? 4 : 1;
                if (VivoDisplayStateService.DEBUG) {
                    VSlog.i(VivoDisplayStateService.TAG, "reset " + module + " request-state: " + Display.stateToString(moduleRequestState) + " pending-request-state: " + Display.stateToString(pendingRequestState) + " pending-set-state: " + Display.stateToString(pendingState));
                }
                this.mDisplayModuleController.updateModuleRequestState(module, pendingRequestState);
                if (!this.mPowerManager.isInteractive()) {
                    requestDisplayState(moduleId, pendingState, 0, false, false);
                    this.mDisplayModuleController.updateModuleRequestState(module, pendingRequestState);
                }
            }
            if (this.mDisplayContentVisible && this.mDisplayBacklight == 0 && this.mDisplayPendingBacklight == 0 && this.mDisplayModuleController != null) {
                this.mDisplayModuleController.enableDisableBlackOverlay(true);
            }
            if (oldDisplayContentVisible != this.mDisplayContentVisible || oldDisplayModuleContentVisible != displayModuleContentVisible) {
                VivoDisplayStateService.this.dispatchDisplayEvent(this.mDisplayId, this.mDisplayContentVisible, module, displayModuleContentVisible);
            }
        }

        public ArrayList<VivoDisplayModule> acquireDisplayContentDetail() {
            ArrayList<VivoDisplayModule> displayContent = new ArrayList<>();
            ArrayList<String> registeredModules = this.mDisplayModuleController.getAllRegisteredModules();
            int numModules = registeredModules.size();
            for (int i = 0; i < numModules; i++) {
                String moduleStr = registeredModules.get(i);
                boolean visible = this.mDisplayModuleController.displayModuleContentVisible(moduleStr);
                int moduleId = this.mDisplayModuleController.getModuleId(moduleStr);
                VivoDisplayModule displayModule = new VivoDisplayModule(this.mDisplayId, moduleId, moduleStr);
                displayModule.setVisibleState(visible);
                if (VivoDisplayStateService.DEBUG) {
                    VSlog.d(VivoDisplayStateService.TAG, "acquireDisplayContentDetail: " + this.mDisplayStr + " module: " + moduleStr + " visible: " + visible);
                }
                displayContent.add(displayModule);
            }
            return displayContent;
        }

        public void requestDisplayState(int moduleId, int state, int brightness, boolean checkVisible, boolean internalCall) {
            if (!internalCall && !this.mDisplayModuleController.isModuleRegistered(moduleId)) {
                VSlog.e(VivoDisplayStateService.TAG, this.mDisplayStr + " request display state denied/invalid moduleId");
                return;
            }
            String module = internalCall ? moduleId == -2 ? "android_fold" : VivoPermissionUtils.OS_PKG : this.mDisplayModuleController.getModuleStr(moduleId);
            int oldRequestDisplayState = internalCall ? 0 : this.mDisplayModuleController.getModuleRequestState(module);
            boolean moduleContentVisible = internalCall ? true : this.mDisplayModuleController.displayModuleContentVisible(module);
            if (!internalCall || VivoDisplayStateService.this.mAlwaysOnEnabled) {
                VSlog.i(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request " + Display.stateToString(state) + "/" + Display.stateToString(oldRequestDisplayState));
                String content = "displayId=" + this.mDisplayId + ",module=" + module + ",state=" + Display.stateToString(state);
                if (this.mVivoEventManager != null) {
                    this.mVivoEventManager.noteEvent("POWER_ID_AOD", content);
                }
            }
            if (!internalCall && VivoDisplayStateService.this.mAlwaysOnEnabled && VivoDisplayStateService.this.mSuppressed) {
                VSlog.e(VivoDisplayStateService.TAG, this.mDisplayStr + " request display state denied/alwaysOnEnabled and suppressed");
                return;
            }
            if (2 == state) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_ON denied/STATE_ON is not allowed to switch");
                return;
            }
            if (checkVisible && !moduleContentVisible && 1 != state) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request " + Display.stateToString(state) + " denied/module invisible");
                return;
            }
            if (!internalCall) {
                this.mDisplayModuleController.updateModuleRequestState(module, state);
            }
            if (1 == state) {
                requestDisplayStateOFF(module, brightness);
                return;
            }
            if (3 == state) {
                requestDisplayStateDOZE(module, brightness, internalCall);
            } else if (4 != state) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request display state denied/invalid display state");
            } else {
                requestDisplayStateSUSPEND(module, brightness, internalCall);
            }
        }

        private void requestDisplayStateOFF(String module, int brightness) {
            if (this.mDisplayContentVisible && (!VivoDisplayStateService.this.mAlwaysOnEnabled || !VivoDisplayStateService.this.mSuppressed)) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_OFF denied/content still display, alwaysOnEnabled = " + VivoDisplayStateService.this.mAlwaysOnEnabled + ", suppressed = " + VivoDisplayStateService.this.mSuppressed);
                return;
            }
            if (this.mDisplayBacklight != 0) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_OFF denied/backlight is lit up");
            } else if (this.mDisplayManager == null) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_OFF denied/invalid display manager");
            } else {
                VivoDisplayStateService.this.mDisplayManagerInternal.setAodDisplayState(this.mDisplayId, 1);
                releaseDrawWakeLock();
            }
        }

        private void requestDisplayStateDOZE(String module, int brightness, boolean internalCall) {
            if (!this.mDisplayContentVisible && (!VivoDisplayStateService.this.mAlwaysOnEnabled || VivoDisplayStateService.this.mSuppressed)) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE denied/content not display");
                return;
            }
            if (this.mDisplayPendingBacklight != 0) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE denied/backlight is lit up");
                return;
            }
            if (!internalCall && 2 == this.mDisplayState && this.mDisplayModuleController.isStateOnPolled()) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE denied/ON is requested by other modules");
            } else {
                if (this.mDisplayManager == null) {
                    VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE denied/invalid display manager");
                    return;
                }
                if (!internalCall) {
                    acquireDrawWakeLock();
                }
                VivoDisplayStateService.this.mDisplayManagerInternal.setAodDisplayState(this.mDisplayId, 3);
            }
        }

        private void requestDisplayStateSUSPEND(String module, int brightness, boolean internalCall) {
            if (!this.mDisplayContentVisible) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE_SUSPEND denied/content not display");
                return;
            }
            if (this.mDisplayPendingBacklight != 0) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE_SUSPEND denied/backlight is lit up");
                return;
            }
            if (!internalCall && 2 == this.mDisplayState && this.mDisplayModuleController.isStateOnPolled()) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE_SUSPEND denied/ON is requested by other modules");
                return;
            }
            if (!internalCall && 3 == this.mDisplayState && this.mDisplayModuleController.isStateDozePolled()) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE_SUSPEND denied/DOZE is requested by other modules");
                return;
            }
            if (1 == this.mDisplayState) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE_SUSPEND denied/current display state is OFF");
                return;
            }
            if (this.mDisplayManager == null) {
                VSlog.w(VivoDisplayStateService.TAG, this.mDisplayStr + VivoWmsFoldUiUtil.COLON_SEPARATOR + module + " request STATE_DOZE_SUSPEND denied/invalid display manager");
            } else if (!internalCall) {
                releaseDrawWakeLock();
            } else {
                VivoDisplayStateService.this.mDisplayManagerInternal.setAodDisplayState(this.mDisplayId, 4);
            }
        }

        private boolean setDrawWakeLockDisplayId() {
            Method method;
            if (this.mDrawWakeLock == null) {
                VSlog.w(VivoDisplayStateService.TAG, "set draw wake lock denied/invalid draw wake lock");
                return false;
            }
            boolean ret = true;
            Class clazz = this.mDrawWakeLock.getClass();
            try {
                try {
                    method = clazz.getDeclaredMethod("setDisplayId", Integer.TYPE);
                } catch (IllegalAccessException e2) {
                    ret = false;
                    VSlog.e(VivoDisplayStateService.TAG, "set draw wake lock denied/IllegalAccessException " + e2.getMessage());
                } catch (NoSuchMethodException e) {
                    ret = false;
                    VSlog.e(VivoDisplayStateService.TAG, "set draw wake lock denied/NoSuchMethodException");
                }
            } catch (InvocationTargetException e3) {
                ret = false;
                VSlog.e(VivoDisplayStateService.TAG, "set draw wake lock denied/InvocationTargetException " + e3.getMessage());
            }
            if (method == null) {
                return ret;
            }
            method.invoke(this.mDrawWakeLock, Integer.valueOf(this.mDisplayId));
            return ret;
        }

        private void acquireDrawWakeLock() {
            if (this.mDrawWakeLock != null && !this.mDrawWakeLock.isHeld()) {
                this.mDrawWakeLock.acquire();
            } else {
                VSlog.w(VivoDisplayStateService.TAG, "draw wake lock is already acquired");
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public void releaseDrawWakeLock() {
            if (this.mDrawWakeLock != null && this.mDrawWakeLock.isHeld()) {
                this.mDrawWakeLock.release();
            } else {
                VSlog.w(VivoDisplayStateService.TAG, "draw wake lock is already released");
            }
        }
    }

    private boolean checkVaildDisplay(int displayId) {
        if ((!this.mSupportMultiDisplay && displayId != 0) || (this.mSupportMultiDisplay && displayId != 0 && this.DISPLAY_ID_SECONDARY != displayId)) {
            VSlog.e(TAG, "invalid displayId " + displayId);
            return false;
        }
        return true;
    }
}
