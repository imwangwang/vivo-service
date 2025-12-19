package com.android.server.display;

import android.R;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.graphics.Point;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.FtBuild;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.os.PowerManager;
import android.os.PowerManagerInternal;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.Trace;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.view.Display;
import android.view.View;
import android.view.WindowManager;
import com.android.server.LocalServices;
import com.android.server.display.common.config.LcmContext;
import com.android.server.display.common.config.LcmProperty;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.wm.SnapshotWindow;
import com.vivo.fingerprint.keyguard.FingerprintKeyguardInternal;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public final class VivoDisplayOverlayController {
    private static boolean DEBUG = SystemProperties.get("persist.sys.log.ctrl", LcmProperty.DEFAULT_SYS_LOG_CTRL).equals("yes");
    private static final String KEY_USER_SETTING_RESOLUTION = "vivo_screen_resolution";
    private static final String KEY_VIVO_LOG_CTRL = "persist.sys.log.ctrl";
    private static final int MSG_ACQUIRE_DRAW_WAKE_LOCK = 1002;
    private static final int MSG_DISABLE_BLACK_OVERLAY = 1001;
    private static final int MSG_ENABLE_BLACK_OVERLAY = 1000;
    private static final String OVERLAY_NAME_PRIMARY = "VivoDisplayOverlay";
    private static final String OVERLAY_NAME_SECONDARY = "SecondaryDisplayOverlay";
    private static final String TAG = "VivoDisplayOverlayController";
    private Context mContext;
    private int mDisplayId;
    private DisplayManager mDisplayManager;
    private String mDisplayStr;
    private PowerManager.WakeLock mDrawLock;
    private Handler mHandler;
    private HandlerThread mHandlerThread;
    private Context mInnerContext;
    private boolean mOverlayAdded;
    private PowerManager mPowerManager;
    private PowerManagerInternal mPowerManagerInternal;
    private SettingsObserver mSettingsObserver;
    private SnapshotWindow mSnapshotWin;
    private IBinder mSurfaceFlinger;
    private View mVivoDisplayOverlay;
    private VivoDisplayOverlayBroadcastReceiver mVivoDisplayOverlayBroadcastReceiver;
    private WindowManager mWindowManager;
    private WindowManager.LayoutParams mWindowParams;
    private boolean mSupportMultiDisplay = "flip".equals(FtDeviceInfo.getDeviceType());
    private final String mProductName = FtBuild.getProductName();
    private Rect mMaxBounds = new Rect();
    private final DisplayManager.DisplayListener mDisplayListener = new DisplayManager.DisplayListener() { // from class: com.android.server.display.VivoDisplayOverlayController.1
        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayChanged(int displayId) {
            if (displayId == 0) {
                WindowManager windowManager = (WindowManager) VivoDisplayOverlayController.this.mInnerContext.getSystemService("window");
                Rect maxBounds = windowManager.getMaximumWindowMetrics().getBounds();
                if (maxBounds != null && VivoDisplayOverlayController.this.mMaxBounds != null && Math.max(maxBounds.height(), maxBounds.width()) != Math.max(VivoDisplayOverlayController.this.mMaxBounds.height(), VivoDisplayOverlayController.this.mMaxBounds.width())) {
                    VSlog.d(VivoDisplayOverlayController.TAG, "Default display resolution changed maxBounds = " + maxBounds);
                    VivoDisplayOverlayController.this.mMaxBounds = maxBounds;
                    VivoDisplayOverlayController.this.mSettingsObserver.updateOverlaySize(null);
                }
            }
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayAdded(int displayId) {
        }

        @Override // android.hardware.display.DisplayManager.DisplayListener
        public void onDisplayRemoved(int displayId) {
        }
    };
    IBinder.DeathRecipient mDeathRecipient = new IBinder.DeathRecipient() { // from class: com.android.server.display.VivoDisplayOverlayController.2
        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VSlog.w(VivoDisplayOverlayController.TAG, "binderDied");
            VivoDisplayOverlayController.this.mSurfaceFlinger = null;
        }
    };

    public VivoDisplayOverlayController(Context context, int displayId) {
        this.mContext = context;
        this.mDisplayId = displayId;
        this.mDisplayStr = this.mDisplayId == 0 ? "primary-display" : "secondary-display";
        this.mHandlerThread = new HandlerThread(TAG);
        this.mHandlerThread.start();
        this.mHandler = new DisplayHandler(this.mHandlerThread.getLooper());
        this.mWindowParams = new WindowManager.LayoutParams();
        if (this.mSupportMultiDisplay || DeviceStateProviderImpl.mIsFoldPhone) {
            this.mWindowParams.width = -1;
            this.mWindowParams.height = -1;
            if (DeviceStateProviderImpl.mIsFoldPhone) {
                updateFoldOverlaySize();
            }
        } else {
            this.mDisplayManager = (DisplayManager) context.getSystemService("display");
            this.mSettingsObserver = new SettingsObserver(context);
            this.mVivoDisplayOverlayBroadcastReceiver = new VivoDisplayOverlayBroadcastReceiver();
            this.mVivoDisplayOverlayBroadcastReceiver.observe(context, this.mHandler);
            this.mSettingsObserver.updateOverlaySize(null);
            this.mDisplayManager.registerDisplayListener(this.mDisplayListener, this.mHandler, 4L);
        }
        this.mWindowParams.type = 2015;
        this.mWindowParams.flags = 16779032;
        this.mWindowParams.setFitInsetsTypes(0);
        this.mWindowParams.layoutInDisplayCutoutMode = 3;
        if (this.mDisplayId == 0) {
            this.mWindowParams.privateFlags = 2097168;
        } else {
            this.mWindowParams.privateFlags = 2097168;
        }
        this.mWindowParams.format = -3;
        this.mWindowParams.rotationAnimation = 2;
        this.mWindowParams.setTitle(this.mDisplayId == 0 ? OVERLAY_NAME_PRIMARY : OVERLAY_NAME_SECONDARY);
    }

    private final class VivoDisplayOverlayBroadcastReceiver extends BroadcastReceiver {
        private VivoDisplayOverlayBroadcastReceiver() {
        }

        public void observe(Context context, Handler handler) {
            IntentFilter filter = new IntentFilter();
            filter.addAction("android.intent.action.USER_SWITCHED");
            context.registerReceiverAsUser(this, UserHandle.CURRENT, filter, null, handler, 4);
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            char c;
            String action = intent.getAction();
            switch (action.hashCode()) {
                case 959232034:
                    if (action.equals("android.intent.action.USER_SWITCHED")) {
                        c = 0;
                        break;
                    }
                default:
                    c = 65535;
                    break;
            }
            switch (c) {
                case 0:
                    VSlog.d(VivoDisplayOverlayController.TAG, "onUserSwitched");
                    VivoDisplayOverlayController.this.mSettingsObserver.updateOverlaySize(null);
                    break;
            }
        }
    }

    private final class SettingsObserver extends ContentObserver {
        private static final Uri URI_USER_SETTING_RESOLUTION = Settings.System.getUriFor("vivo_screen_resolution");

        public SettingsObserver(Context context) {
            super(new Handler());
            ContentResolver resolver = context.getContentResolver();
            resolver.registerContentObserver(URI_USER_SETTING_RESOLUTION, false, this, -1);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            if (uri != null && URI_USER_SETTING_RESOLUTION.equals(uri)) {
                String resolution = Settings.System.getStringForUser(VivoDisplayOverlayController.this.mContext.getContentResolver(), "vivo_screen_resolution", -2);
                updateOverlaySize(resolution);
            }
        }

        void updateOverlaySize(String resolution) {
            if (VivoDisplayOverlayController.this.mWindowManager == null) {
                if (VivoDisplayOverlayController.this.mInnerContext == null) {
                    if (VivoDisplayOverlayController.this.mSupportMultiDisplay) {
                        VivoDisplayOverlayController.this.mDisplayManager = (DisplayManager) VivoDisplayOverlayController.this.mContext.getSystemService("display");
                        Display innerDisplay = VivoDisplayOverlayController.this.mDisplayManager.getDisplay(VivoDisplayOverlayController.this.mDisplayId);
                        if (innerDisplay == null) {
                            VSlog.d(VivoDisplayOverlayController.TAG, "innerDisplay = null, displayId = " + VivoDisplayOverlayController.this.mDisplayId);
                            return;
                        } else {
                            VivoDisplayOverlayController.this.mInnerContext = VivoDisplayOverlayController.this.mContext.createDisplayContext(innerDisplay);
                        }
                    } else {
                        VivoDisplayOverlayController.this.mInnerContext = VivoDisplayOverlayController.this.mContext;
                    }
                }
                VivoDisplayOverlayController.this.mWindowManager = (WindowManager) VivoDisplayOverlayController.this.mInnerContext.getSystemService("window");
            }
            int resolutionHeight = 0;
            if (resolution != null && !resolution.equals("null")) {
                VSlog.d(VivoDisplayOverlayController.TAG, "updateResolution resolution=" + resolution);
                int index = resolution.indexOf("x");
                resolutionHeight = Integer.valueOf(resolution.substring(index + 1)).intValue();
            }
            VivoDisplayOverlayController.this.mWindowParams.gravity = 8388659;
            Rect maxBounds = VivoDisplayOverlayController.this.mWindowManager.getMaximumWindowMetrics().getBounds();
            int maxLength = Math.max(Math.max(maxBounds.height(), maxBounds.width()), resolutionHeight);
            WindowManager.LayoutParams layoutParams = VivoDisplayOverlayController.this.mWindowParams;
            VivoDisplayOverlayController.this.mWindowParams.height = maxLength;
            layoutParams.width = maxLength;
            VSlog.d(VivoDisplayOverlayController.TAG, "new size is " + maxLength + "x" + maxLength);
        }
    }

    public void updateFoldOverlaySize() {
        DisplayManager displayManager = (DisplayManager) this.mContext.getSystemService("display");
        Display[] displays = displayManager.getDisplays("android.hardware.display.category.ALL_INCLUDING_DISABLED");
        Point tmpPoint = new Point();
        int maxLength = -1;
        if (displays != null) {
            for (Display display : displays) {
                if (display.getType() == 1) {
                    display.getRealSize(tmpPoint);
                    maxLength = Math.max(Math.max(tmpPoint.x, tmpPoint.y), maxLength);
                }
            }
        }
        if (maxLength > 0) {
            this.mWindowParams.gravity = 8388659;
            WindowManager.LayoutParams layoutParams = this.mWindowParams;
            this.mWindowParams.height = maxLength;
            layoutParams.width = maxLength;
            VSlog.d(TAG, "updateFoldOverlaySize for fold phone new size is " + maxLength + "x" + maxLength);
        }
    }

    public void enableDisableBlackOverlay(boolean enable) {
        int what = enable ? 1000 : 1001;
        if (isSpecialProduct()) {
            if (this.mPowerManagerInternal == null) {
                this.mPowerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
            }
            String details = this.mPowerManagerInternal.getDetails();
            if (!enable && details.contains("PLUGGED")) {
                sendMessage(what, 0, 0, null, 20L);
                VSlog.i(TAG, "delay remove");
                return;
            }
        }
        sendMessage(what, 0, 0, null, 0L);
    }

    public void setMsgAcquireDrawWakeLock() {
        sendMessage(1002, 0, 0, null, 300L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void enableDisableBlackOverlayInternal(boolean enable) {
        if (this.mWindowManager == null) {
            if (this.mSupportMultiDisplay) {
                this.mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
                Display innerDisplay = this.mDisplayManager.getDisplay(this.mDisplayId);
                if (innerDisplay == null) {
                    VSlog.d(TAG, "innerDisplay = null, displayId = " + this.mDisplayId);
                    return;
                } else {
                    this.mInnerContext = this.mContext.createDisplayContext(innerDisplay);
                    this.mWindowManager = (WindowManager) this.mInnerContext.getSystemService("window");
                }
            } else {
                this.mWindowManager = (WindowManager) this.mContext.getSystemService("window");
                this.mInnerContext = this.mContext;
            }
        }
        VSlog.i(TAG, "enableDisableBlackOverlayInternal: " + this.mDisplayStr + " enable: " + enable + " mOverlayAdded: " + this.mOverlayAdded);
        if (this.mContext.getDisplayId() != 0) {
            VSlog.e(TAG, new StringBuilder().append("mContext.display is invalid, the displayinfo = ").append(this.mContext.getDisplay()).toString() == null ? "null" : this.mContext.getDisplay().toString());
        }
        FingerprintKeyguardInternal fk = (FingerprintKeyguardInternal) LocalServices.getService(FingerprintKeyguardInternal.class);
        String str = OVERLAY_NAME_PRIMARY;
        if (enable && !this.mOverlayAdded) {
            this.mOverlayAdded = true;
            if (this.mVivoDisplayOverlay == null) {
                this.mVivoDisplayOverlay = new View(this.mInnerContext);
                this.mVivoDisplayOverlay.setBackgroundResource(R.color.black);
            }
            if (this.mVivoDisplayOverlay != null) {
                if (this.mSnapshotWin == null) {
                    this.mSnapshotWin = SnapshotWindow.getInstance(this.mInnerContext);
                }
                if ((!this.mSupportMultiDisplay || this.mDisplayId == 0) && this.mSnapshotWin != null && !this.mSnapshotWin.isSupportFullScreen() && this.mSnapshotWin.isKeyguardAodOpen()) {
                    this.mWindowParams.alpha = 0.0f;
                    VSlog.i(TAG, "overlay alpha set to 0");
                } else {
                    this.mWindowParams.alpha = 1.0f;
                    VSlog.i(TAG, "overlay alpha set to 1");
                }
                StringBuilder sbAppend = new StringBuilder().append("addView ");
                if (this.mDisplayId != 0) {
                    str = OVERLAY_NAME_SECONDARY;
                }
                Trace.traceBegin(2L, sbAppend.append(str).toString());
                try {
                    this.mWindowManager.addView(this.mVivoDisplayOverlay, this.mWindowParams);
                } catch (Exception e) {
                    VSlog.e(TAG, "Adding window failed! Exception is : " + e);
                }
                VSlog.d(TAG, "enable display overlay finished");
                Trace.traceEnd(2L);
            } else {
                VSlog.e(TAG, "enable display overlay denied/invalid vivo display overlay");
            }
            if (fk != null) {
                fk.onBlackOverlayShown(true);
                return;
            }
            return;
        }
        if (!enable && this.mOverlayAdded) {
            this.mOverlayAdded = false;
            if (this.mSnapshotWin == null) {
                this.mSnapshotWin = SnapshotWindow.getInstance(this.mInnerContext);
            }
            this.mSnapshotWin.onStartedRemovingBlackWin();
            if (fk != null) {
                fk.onBlackOverlayShown(false);
            }
            if (this.mVivoDisplayOverlay != null) {
                if (this.mDisplayId == 0) {
                    setBlackOverlayInvisibleViaSurface();
                    VSlog.d(TAG, "disable display overlay via");
                }
                StringBuilder sbAppend2 = new StringBuilder().append("removeView ");
                if (this.mDisplayId != 0) {
                    str = OVERLAY_NAME_SECONDARY;
                }
                Trace.traceBegin(2L, sbAppend2.append(str).toString());
                try {
                    this.mWindowManager.removeViewImmediate(this.mVivoDisplayOverlay);
                } catch (NullPointerException e2) {
                    VSlog.e(TAG, "disable display overlay failed");
                    e2.printStackTrace();
                }
                Trace.traceEnd(2L);
                VSlog.d(TAG, "disable display overlay finished");
                return;
            }
            VSlog.e(TAG, "disable display overlay denied/invalid vivo display overlay");
        }
    }

    private void sendMessage(int what, int arg1, int arg2, Object obj, long delayMillis) {
        if (this.mHandler != null) {
            Message msg = this.mHandler.obtainMessage(what, arg1, arg2, obj);
            this.mHandler.sendMessageDelayed(msg, delayMillis);
        } else {
            VSlog.e(TAG, "sendMessage failed");
        }
    }

    private void removeMessage(int what) {
        if (this.mHandler != null && this.mHandler.hasMessages(what)) {
            this.mHandler.removeMessages(what);
        } else {
            VSlog.e(TAG, "removeMessage failed");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acquireDrawWakeLock() {
        if (this.mPowerManager == null) {
            this.mPowerManager = (PowerManager) this.mContext.getSystemService(PowerManager.class);
        }
        if (this.mDrawLock == null) {
            this.mDrawLock = this.mPowerManager.newWakeLock(128, "keyguard_aod_changed");
            this.mDrawLock.setReferenceCounted(false);
        }
        this.mDrawLock.acquire(120L);
    }

    private void setBlackOverlayInvisibleViaSurface() {
        try {
            sendTransaction(30003, 1, false, 0.0f);
        } catch (Exception e) {
            VSlog.e(TAG, "sendTransaction failed ! Exception is : " + e);
        }
    }

    private boolean sendTransaction(int transaction, int value, boolean withFloat, float floatValue) throws RemoteException {
        boolean success;
        IBinder surfaceFlinger = checkService();
        if (surfaceFlinger == null) {
            VSlog.w(TAG, "operation denied/invalid instance");
            return false;
        }
        VSlog.d(TAG, String.format("update %d, value:%d, withFloat:%b, floatValue:%f", Integer.valueOf(transaction), Integer.valueOf(value), Boolean.valueOf(withFloat), Float.valueOf(floatValue)));
        Trace.traceBegin(2L, "sendTransaction-blackoverlay");
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            try {
                data.writeInterfaceToken("android.ui.ISurfaceComposer");
                data.writeInt(value);
                if (withFloat) {
                    data.writeFloat(floatValue);
                }
                success = surfaceFlinger.transact(transaction, data, reply, 0);
            } catch (RemoteException e) {
                VSlog.e(TAG, "operation exception");
                success = false;
            }
            return success;
        } finally {
            data.recycle();
            reply.recycle();
            Trace.traceEnd(2L);
        }
    }

    private IBinder checkService() throws RemoteException {
        if (this.mSurfaceFlinger != null) {
            return this.mSurfaceFlinger;
        }
        IBinder surfaceFlinger = ServiceManager.checkService(LcmContext.SURFACE_FLINGER);
        if (surfaceFlinger == null) {
            VSlog.w(TAG, "preparation denied/invalid instance");
            return null;
        }
        try {
            surfaceFlinger.linkToDeath(this.mDeathRecipient, 0);
            this.mSurfaceFlinger = surfaceFlinger;
        } catch (RemoteException e) {
            VSlog.e(TAG, "preparation exception");
        }
        return this.mSurfaceFlinger;
    }

    private final class DisplayHandler extends Handler {
        public DisplayHandler(Looper looper) {
            super(looper);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1000:
                    VivoDisplayOverlayController.this.enableDisableBlackOverlayInternal(true);
                    break;
                case 1001:
                    VivoDisplayOverlayController.this.enableDisableBlackOverlayInternal(false);
                    break;
                case 1002:
                    VivoDisplayOverlayController.this.acquireDrawWakeLock();
                    break;
            }
        }
    }

    private boolean isSpecialProduct() {
        return this.mProductName.contains("PD2405");
    }
}
