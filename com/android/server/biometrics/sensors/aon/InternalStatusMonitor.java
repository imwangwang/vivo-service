package com.android.server.biometrics.sensors.aon;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.hardware.devicestate.DeviceState;
import android.hardware.devicestate.DeviceStateManager;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerExecutor;
import android.os.ServiceManager;
import android.provider.Settings;
import android.view.Display;
import android.view.IRotationWatcher;
import android.view.MotionEvent;
import android.view.WindowManagerGlobal;
import android.view.WindowManagerPolicyConstants;
import com.android.server.wm.WindowManagerService;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class InternalStatusMonitor {
    private static final String FIELD_PEM_IN_SLEEPMODE = "pem_in_sleepmode";
    private static final String TAG = "InternalStatusMonitor";
    private boolean mCameraEnabled;
    private final ContentResolver mContentResolver;
    private int mDeviceState;
    private final DeviceStateManager mDeviceStateManager;
    private final InternalStatusListener mDeviceStatusListener;
    private Display mDisplay;
    private DisplayManager mDisplayManager;
    private Handler mHandler;
    private boolean mHoverMode;
    private boolean mIsMonitorInitiated;
    private boolean mIsSleepMode;
    private int mRotation;
    public static final int[] FOLD = {0, 101, 102, 103, 105, 106};
    public static final int[] EXPAND = {1, 100};
    private static final String FIELD_CAMERA_SERVICE_ENABLED = "camera_service";
    private static final Uri URI_FIELD_CAMERA_SERVICE_ENABLED = Settings.Secure.getUriFor(FIELD_CAMERA_SERVICE_ENABLED);
    private static final Uri URI_FIELD_PEM_IN_SLEEPMODE = Settings.System.getUriFor("pem_in_sleepmode");
    private final IRotationWatcher mRotationWatcher = new AnonymousClass1();
    private String mTopPackageName = "";
    private String mClassName = "";
    private int mScrrenState = -1;

    public interface InternalStatusListener {
        void onCameraServiceEnabled(boolean z);

        void onDeviceStateChanged(int i);

        void onDisplayRotationChanged(int i);

        void onMotionEventDown();

        void onMotionEventMove();

        void onMotionEventUp();

        void onSleepModeEnter(boolean z);

        void onSystemScreenOff(boolean z);
    }

    /* renamed from: com.android.server.biometrics.sensors.aon.InternalStatusMonitor$1, reason: invalid class name */
    class AnonymousClass1 extends IRotationWatcher.Stub {
        AnonymousClass1() {
        }

        public void onRotationChanged(final int rotation) {
            InternalStatusMonitor.this.mHandler.post(new Runnable() { // from class: com.android.server.biometrics.sensors.aon.InternalStatusMonitor$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onRotationChanged$0(rotation);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onRotationChanged$0(int rotation) {
            VSlog.d(InternalStatusMonitor.TAG, "onRotation Changed: " + rotation);
            InternalStatusMonitor.this.mDeviceStatusListener.onDisplayRotationChanged(rotation);
        }
    }

    public InternalStatusMonitor(Context context, InternalStatusListener deviceStatusListener, Handler handler) {
        this.mDeviceStatusListener = deviceStatusListener;
        this.mHandler = handler;
        this.mContentResolver = context.getContentResolver();
        this.mDeviceStateManager = (DeviceStateManager) context.getSystemService(DeviceStateManager.class);
        this.mDisplayManager = (DisplayManager) context.getSystemService(DisplayManager.class);
    }

    public void initMonitorIfNeeded() {
        if (!this.mIsMonitorInitiated) {
            this.mIsMonitorInitiated = true;
            this.mCameraEnabled = Settings.Secure.getInt(this.mContentResolver, FIELD_CAMERA_SERVICE_ENABLED, 1) == 1;
            this.mIsSleepMode = Settings.System.getInt(this.mContentResolver, "pem_in_sleepmode", 0) == 1;
            ContentObserver contentObserver = new ContentObserver(this.mHandler) { // from class: com.android.server.biometrics.sensors.aon.InternalStatusMonitor.2
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange, Uri uri) {
                    if (InternalStatusMonitor.URI_FIELD_CAMERA_SERVICE_ENABLED.equals(uri)) {
                        int cameraStatus = Settings.Secure.getInt(InternalStatusMonitor.this.mContentResolver, InternalStatusMonitor.FIELD_CAMERA_SERVICE_ENABLED, 1);
                        InternalStatusMonitor.this.mCameraEnabled = cameraStatus == 1;
                        VSlog.d(InternalStatusMonitor.TAG, "camera service enabled: " + InternalStatusMonitor.this.mCameraEnabled);
                        InternalStatusMonitor.this.mDeviceStatusListener.onCameraServiceEnabled(InternalStatusMonitor.this.mCameraEnabled);
                        return;
                    }
                    if (InternalStatusMonitor.URI_FIELD_PEM_IN_SLEEPMODE.equals(uri)) {
                        InternalStatusMonitor.this.mIsSleepMode = Settings.System.getInt(InternalStatusMonitor.this.mContentResolver, "pem_in_sleepmode", 0) == 1;
                        VSlog.d(InternalStatusMonitor.TAG, "enter sleep mode: " + InternalStatusMonitor.this.mIsSleepMode);
                        InternalStatusMonitor.this.mDeviceStatusListener.onSleepModeEnter(InternalStatusMonitor.this.mIsSleepMode);
                    }
                }
            };
            if (this.mContentResolver != null) {
                this.mContentResolver.registerContentObserver(URI_FIELD_CAMERA_SERVICE_ENABLED, false, contentObserver, -1);
                this.mContentResolver.registerContentObserver(URI_FIELD_PEM_IN_SLEEPMODE, false, contentObserver, -1);
            }
            if (this.mDeviceStateManager != null) {
                DeviceStateManager.DeviceStateCallback deviceStateCallback = new DeviceStateManager.DeviceStateCallback() { // from class: com.android.server.biometrics.sensors.aon.InternalStatusMonitor.3
                    public void onDeviceStateChanged(DeviceState state) {
                        onStateChanged(state.getIdentifier());
                    }

                    public void onStateChanged(int state) {
                        InternalStatusMonitor.this.mDeviceState = state;
                        VSlog.d(InternalStatusMonitor.TAG, "onDeviceStateChanged: " + InternalStatusMonitor.this.mDeviceState);
                        InternalStatusMonitor.this.mDeviceStatusListener.onDeviceStateChanged(InternalStatusMonitor.this.mDeviceState);
                    }
                };
                HandlerExecutor handlerExecutor = new HandlerExecutor(this.mHandler);
                this.mDeviceStateManager.registerCallback(handlerExecutor, deviceStateCallback);
            }
            try {
                this.mRotation = WindowManagerGlobal.getWindowManagerService().watchRotation(this.mRotationWatcher, 0);
            } catch (Exception e) {
                VSlog.e(TAG, "failed to register rotation listener");
            }
            try {
                WindowManagerService wm = ServiceManager.getService("window");
                if (wm != null) {
                    wm.registerPointerEventListener(new WindowManagerPolicyConstants.PointerEventListener() { // from class: com.android.server.biometrics.sensors.aon.InternalStatusMonitor.4
                        public void onPointerEvent(MotionEvent motionEvent) {
                            int motion = motionEvent.getAction();
                            int deviceId = motionEvent.getDeviceId();
                            if (deviceId != -1) {
                                switch (motion) {
                                    case 0:
                                        InternalStatusMonitor.this.mDeviceStatusListener.onMotionEventDown();
                                        break;
                                    case 1:
                                    case 3:
                                        InternalStatusMonitor.this.mDeviceStatusListener.onMotionEventUp();
                                        break;
                                    case 2:
                                        InternalStatusMonitor.this.mDeviceStatusListener.onMotionEventMove();
                                        break;
                                }
                            }
                        }
                    }, 0);
                }
            } catch (Exception e2) {
                VSlog.d(TAG, "failed to register input event service");
            }
            try {
                this.mDisplay = this.mDisplayManager.getDisplay(0);
                DisplayManager.DisplayListener displayListener = new DisplayManager.DisplayListener() { // from class: com.android.server.biometrics.sensors.aon.InternalStatusMonitor.5
                    @Override // android.hardware.display.DisplayManager.DisplayListener
                    public void onDisplayAdded(int displayId) {
                    }

                    @Override // android.hardware.display.DisplayManager.DisplayListener
                    public void onDisplayRemoved(int displayId) {
                    }

                    @Override // android.hardware.display.DisplayManager.DisplayListener
                    public void onDisplayChanged(int displayId) {
                        try {
                            if (InternalStatusMonitor.this.mDisplay == null) {
                                InternalStatusMonitor.this.mDisplay = InternalStatusMonitor.this.mDisplayManager.getDisplay(displayId);
                                if (InternalStatusMonitor.this.mDisplay == null) {
                                    return;
                                }
                            } else if (InternalStatusMonitor.this.mScrrenState == InternalStatusMonitor.this.mDisplay.getState()) {
                                return;
                            }
                            if (InternalStatusMonitor.this.mDisplay.getState() == 1) {
                                InternalStatusMonitor.this.mScrrenState = 1;
                                InternalStatusMonitor.this.mDeviceStatusListener.onSystemScreenOff(true);
                            } else if (InternalStatusMonitor.this.mDisplay.getState() == 2) {
                                InternalStatusMonitor.this.mScrrenState = 2;
                                InternalStatusMonitor.this.mDeviceStatusListener.onSystemScreenOff(false);
                            }
                        } catch (Exception e3) {
                            VSlog.d(InternalStatusMonitor.TAG, "failed to update display");
                        }
                    }
                };
                this.mDisplayManager.registerDisplayListener(displayListener, this.mHandler);
            } catch (Exception e3) {
                VSlog.d(TAG, "failed to init displaylistener");
            }
        }
    }

    public boolean isCameraEnabled() {
        return this.mCameraEnabled;
    }

    public boolean getHoverMode() {
        return this.mHoverMode;
    }

    public int getDeviceState() {
        return this.mDeviceState;
    }

    public int getCurrentRotation() {
        return this.mRotation;
    }

    public boolean isSleepMode() {
        return this.mIsSleepMode;
    }

    public String getCurrentPackageName() {
        return this.mTopPackageName;
    }

    public String getCurrentClassName() {
        return this.mClassName;
    }

    public static boolean isExpand(int state) {
        return arrayContains(EXPAND, state);
    }

    public static boolean isFold(int state) {
        return arrayContains(FOLD, state);
    }

    private static boolean arrayContains(int[] deviceArray, final int deviceState) {
        return IntStream.of(deviceArray).anyMatch(new IntPredicate() { // from class: com.android.server.biometrics.sensors.aon.InternalStatusMonitor$$ExternalSyntheticLambda0
            @Override // java.util.function.IntPredicate
            public final boolean test(int i) {
                return InternalStatusMonitor.lambda$arrayContains$0(deviceState, i);
            }
        });
    }

    static /* synthetic */ boolean lambda$arrayContains$0(int deviceState, int d) {
        return d == deviceState;
    }
}
