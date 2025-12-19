package com.android.server.wm;

import android.content.ClipData;
import android.content.ComponentName;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.view.SurfaceControl;
import android.view.inputmethod.CursorAnchorInfo;
import com.android.server.power.stats.dev.WifiCalc$$ExternalSyntheticLambda0;
import com.vivo.services.game.memc.MEMCController;
import com.vivo.services.qos.event.VBoostEventConstants;
import vivo.app.vivocast.ITransitionCompatCallback;
import vivo.app.vivocast.IVivoActivityObserver;
import vivo.app.vivocast.IVivoCarCallback;
import vivo.app.vivocast.IVivoCastActivityController;
import vivo.app.vivocast.IVivoDragEventListener;
import vivo.app.vivocast.IVivoFocusedWindowObserver;
import vivo.app.vivocast.IVivoSystemEventCallback;
import vivo.app.vivocast.VivoCastManager;
import vivo.app.vivocast.VivoCastUtils;
import vivo.util.CastLog;

/* loaded from: classes.dex */
public class VivoSystemEventHelper {
    public static final int ACTIVITY_DISPLAY_CHANGED = 4;
    public static final int ACTIVITY_STATE_DIED = 3;
    public static final int ACTIVITY_STATE_FINISHED = 2;
    public static final int ACTIVITY_STATE_PAUSED = 1;
    public static final int ACTIVITY_STATE_RESUMED = 0;
    private static final String TAG = "SystemEventHelper";
    private static VivoSystemEventHelper sInstance = null;
    private Handler mHandler;
    private final RemoteCallbackList<IVivoActivityObserver> mVivoActivityObserver = new RemoteCallbackList<>();
    private final RemoteCallbackList<IVivoFocusedWindowObserver> mFocusedWindowObserver = new RemoteCallbackList<>();
    private final RemoteCallbackList<IVivoSystemEventCallback> mVivoSystemEventCallback = new RemoteCallbackList<>();
    private final RemoteCallbackList<IVivoDragEventListener> mVivoDragEventListener = new RemoteCallbackList<>();
    private ITransitionCompatCallback mTransitionCompatCallback = null;
    public IVivoCarCallback mCarCallback = null;
    public IVivoCastActivityController mController = null;
    public int mControllerPid = -1;
    public int mControllerUid = -1;
    private boolean mIsCurPwdMode = false;
    private boolean mIsCurSecureWindow = false;
    private boolean mhasSecureWindowInCarModeDisplay = false;
    private boolean mhasSecureWindowInCarDisplay = false;
    private boolean mhasSecureWindowInDefaultDisplay = false;
    private boolean mLastDisplayState = true;
    Runnable mUpdateSWindowRunnable = new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper.1
        @Override // java.lang.Runnable
        public void run() {
            int carModeDisplayId;
            boolean secure;
            VivoSystemEventHelper.this.mIsCurSecureWindow = VivoCastModuleImpl.getInstance().isWindowSecure();
            CastLog.D(VivoSystemEventHelper.TAG, "UpdateSecureWindow secure = " + VivoSystemEventHelper.this.mIsCurSecureWindow);
            synchronized (VivoSystemEventHelper.this.mVivoSystemEventCallback) {
                int count = VivoSystemEventHelper.this.mVivoSystemEventCallback.beginBroadcast();
                for (int i = 0; i < count; i++) {
                    IVivoSystemEventCallback observer = VivoSystemEventHelper.this.mVivoSystemEventCallback.getBroadcastItem(i);
                    if (observer != null) {
                        try {
                            observer.notifyTaskSecure(VivoSystemEventHelper.this.mIsCurSecureWindow);
                        } catch (RemoteException e) {
                            CastLog.E(VivoSystemEventHelper.TAG, "notifyTaskSecure failed!");
                            VivoSystemEventHelper.this.unregisterVivoSystemEventCallback(observer);
                        }
                    }
                }
                VivoSystemEventHelper.this.mVivoSystemEventCallback.finishBroadcast();
            }
            if (VivoCastManagerPolicy.isCarModeDisplayRunning() && VivoSystemEventHelper.this.mhasSecureWindowInCarModeDisplay != (secure = VivoCastModuleImpl.getInstance().hasSecureWindowInDisplay((carModeDisplayId = VivoCastManagerPolicy.getCarModeDisplayId()), true))) {
                VivoSystemEventHelper.this.mhasSecureWindowInCarModeDisplay = secure;
                VivoSystemEventHelper.this.notifySecureWindowInDisplay(carModeDisplayId, secure);
            }
            if (VivoCastManagerPolicy.isCarDisplayRunning()) {
                int carDisplayId = VivoCastManagerPolicy.getCarDisplayId();
                boolean carSecure = VivoCastModuleImpl.getInstance().hasSecureWindowInDisplay(carDisplayId, false);
                boolean defaultSecure = VivoCastModuleImpl.getInstance().hasSecureWindowInDisplay(0, false);
                if (VivoSystemEventHelper.this.mhasSecureWindowInCarDisplay != carSecure) {
                    VivoSystemEventHelper.this.mhasSecureWindowInCarDisplay = carSecure;
                    VivoSystemEventHelper.this.notifySecureWindowInDisplay(carDisplayId, carSecure);
                }
                if (VivoSystemEventHelper.this.mhasSecureWindowInDefaultDisplay != defaultSecure) {
                    VivoSystemEventHelper.this.mhasSecureWindowInDefaultDisplay = defaultSecure;
                    VivoSystemEventHelper.this.notifySecureWindowInDisplay(0, defaultSecure);
                }
            }
        }
    };
    private boolean mIsPasswordMode = false;
    boolean mLastKeyguardShow = false;
    int mLastInsetsControlVisible = -1;
    boolean mLastScreenWakelock = false;
    boolean mAppearanceLightStatusBarInCarMode = false;
    boolean mFirstNotifyLightStatusBarAppearance = false;

    public static final class ActivityStateData {
        boolean add;
        ComponentName component;
        int displayId;
        int pid;
        String processName;
        int uid;

        public ActivityStateData(int uid, int pid, int displayId, String processName, ComponentName component, boolean add) {
            this.uid = uid;
            this.pid = pid;
            this.displayId = displayId;
            this.add = add;
            this.processName = processName;
            this.component = component;
        }
    }

    public static VivoSystemEventHelper getInstance() {
        if (sInstance == null) {
            synchronized (VivoSystemEventHelper.class) {
                if (sInstance == null) {
                    sInstance = new VivoSystemEventHelper();
                }
            }
        }
        return sInstance;
    }

    private VivoSystemEventHelper() {
        CastLog.D(TAG, "VivoSystemEventHelper.");
        this.mHandler = VivoCastServiceThread.getHandler();
    }

    public boolean isSecureWindow(int displayId) {
        return this.mIsCurSecureWindow;
    }

    public boolean isPasswordWindow(int displayId) {
        return this.mIsCurPwdMode;
    }

    public void notifyPwdWindow(boolean isPwdMode) {
        this.mIsCurPwdMode = isPwdMode;
        notifyPwdMode(isPwdMode);
    }

    public void notifySecureWindow() {
        this.mHandler.removeCallbacks(this.mUpdateSWindowRunnable);
        this.mHandler.postDelayed(this.mUpdateSWindowRunnable, 100L);
    }

    public void notifyPwdMode(final boolean isPwdMode) {
        if (isPwdMode == this.mIsPasswordMode) {
            return;
        }
        this.mIsPasswordMode = isPwdMode;
        CastLog.D(TAG, "notifyPwdMode pwd = " + isPwdMode);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyPwdMode$0(isPwdMode);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyPwdMode$0(boolean isPwdMode) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyPwdMode(isPwdMode);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyPwdMode failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifySnapshots() {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifySnapshots$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifySnapshots$1() {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifySnapshots();
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifySnapshots failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifyPowerModeChanged(final boolean enabled) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyPowerModeChanged$2(enabled);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyPowerModeChanged$2(boolean enabled) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyPowerModeChanged(enabled);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyPowerModeChanged failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifyDisplayStateChanged(final boolean on) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda21
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyDisplayStateChanged$3(on);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyDisplayStateChanged$3(boolean on) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyDisplayStateChanged(on);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyDisplayStateChanged failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifyKeyguardShownChanged(boolean keyguardShow) {
        if (!VivoCastManagerPolicy.isMirrorDisplayRunning() || keyguardShow == this.mLastKeyguardShow) {
            return;
        }
        CastLog.D(TAG, "notifyKeyguardShownChanged show = " + keyguardShow);
        this.mLastKeyguardShow = keyguardShow;
        final Bundle bundle = new Bundle();
        bundle.putInt("custom_key", 1);
        bundle.putBoolean("keyguard_show", keyguardShow);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyKeyguardShownChanged$4(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyKeyguardShownChanged$4(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyKeyguardShownChanged failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifyInsetsControlChanged(int visible) {
        notifyInsetsControlChanged(visible, false);
    }

    public void notifyInsetsControlChanged(int visible, boolean forceupdate) {
        if (!forceupdate && this.mLastInsetsControlVisible == visible) {
            return;
        }
        CastLog.D(TAG, "notifyInsetsControlChanged visible = " + visible);
        this.mLastInsetsControlVisible = visible;
        final Bundle bundle = new Bundle();
        bundle.putInt("custom_key", 0);
        bundle.putInt("stabar_vis", visible);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyInsetsControlChanged$5(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyInsetsControlChanged$5(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyInsetsControlChanged failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void handleDisplayChangeEndToApp() {
        CastLog.D(TAG, "handleDisplayChangeEndToApp");
        final Bundle bundle = new Bundle();
        bundle.putInt("custom_key", 5);
        bundle.putInt("display_state", 1);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$handleDisplayChangeEndToApp$6(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleDisplayChangeEndToApp$6(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "handleDisplayChangeEndToApp failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifyScreenWakelock(boolean wake) {
        notifyScreenWakelock(wake, false);
    }

    public void notifyScreenWakelock(boolean wake, boolean forceupdate) {
        if (!VivoCastManagerPolicy.isMirrorDisplayRunning()) {
            return;
        }
        if (!forceupdate && wake == this.mLastScreenWakelock) {
            return;
        }
        CastLog.D(TAG, "notifyScreenWakelock wake = " + wake);
        this.mLastScreenWakelock = wake;
        final Bundle bundle = new Bundle();
        bundle.putInt("custom_key", 2);
        bundle.putBoolean("screen_wake", wake);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyScreenWakelock$7(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyScreenWakelock$7(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyScreenWakelock failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifySecureWindowInDisplay(int displayId, boolean secure) {
        CastLog.D(TAG, "notifySecureWindowInDisplay displayId=" + displayId + ", secure=" + secure);
        final Bundle bundle = new Bundle();
        bundle.putInt("callback_type", 7);
        bundle.putInt(VBoostEventConstants.BUNDLE_KEY_DISPLAY_ID, displayId);
        bundle.putBoolean(MEMCController.KEY_SECURE, secure);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifySecureWindowInDisplay$8(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifySecureWindowInDisplay$8(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifySecureWindowInDisplay failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifySurfaceChanged() {
        CastLog.D(TAG, "notifySurfaceChanged!");
        final Bundle bundle = new Bundle();
        bundle.putInt("custom_key", 3);
        bundle.putBoolean("surface_changed", true);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifySurfaceChanged$9(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifySurfaceChanged$9(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifySurfaceChanged failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifyWindowDrawnIfNeeded(final WindowState win) {
        ActivityRecord r = win.mActivityRecord;
        if (r != null && r.notifyWindowDrawnForCast && r.findMainWindow(false) == win) {
            final int displayId = win.getDisplayId();
            final String winName = win.getWindowTag() != null ? win.getWindowTag().toString() : "unKnown";
            win.getSyncTransaction().addTransactionCommittedListener(new WifiCalc$$ExternalSyntheticLambda0(), new SurfaceControl.TransactionCommittedListener() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda4
                @Override // android.view.SurfaceControl.TransactionCommittedListener
                public final void onTransactionCommitted() {
                    this.f$0.lambda$notifyWindowDrawnIfNeeded$10(displayId, winName, win);
                }
            });
            r.notifyWindowDrawnForCast = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyWindowDrawnIfNeeded$10(int displayId, String winName, WindowState win) {
        notifyWindowDrawn(displayId, winName);
        notifyWindowDrawn(win);
    }

    private void notifyWindowDrawn(int targetDisplayId, String winName) {
        CastLog.D(TAG, "notifyWindowDrawn targetDisplayId=" + targetDisplayId + " winName=" + winName);
        final Bundle bundle = new Bundle();
        bundle.putInt("custom_key", 4);
        bundle.putInt("target_displayId", targetDisplayId);
        bundle.putString("win_name", winName);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda25
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyWindowDrawn$11(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyWindowDrawn$11(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyWindowDrawn failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifyTransitionFinished(Transition tr) {
        if (tr.mType != 6) {
            return;
        }
        int displayId = tr.getDisplayIdForCast();
        if (!VivoCastManager.isCarMainDisplay(displayId)) {
            return;
        }
        notifyDisplayChangeTransitionFinished(displayId);
    }

    private void notifyDisplayChangeTransitionFinished(int displayId) {
        CastLog.D(TAG, "notifyDisplayChangeTransitionFinished displayId=" + displayId);
        final Bundle bundle = new Bundle();
        bundle.putInt("callback_type", 6);
        bundle.putInt(VBoostEventConstants.BUNDLE_KEY_DISPLAY_ID, displayId);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyDisplayChangeTransitionFinished$12(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyDisplayChangeTransitionFinished$12(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyDisplayChangeTransitionFinished failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    void notifyActivityStopped(ActivityRecord r) {
        CastLog.D(TAG, "notifyActivityStopped for " + r);
        int displayId = r.getDisplayId();
        String activityName = r.mActivityComponent != null ? r.mActivityComponent.flattenToShortString() : "Unknown";
        final Bundle bundle = new Bundle();
        bundle.putInt("callback_type", 8);
        bundle.putInt(VBoostEventConstants.BUNDLE_KEY_DISPLAY_ID, displayId);
        bundle.putString("activity_name", activityName);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyActivityStopped$13(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyActivityStopped$13(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyActivityStopped failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifyLightStatusBarAppearanceIfNeeded(WindowState win, int appearance) {
        if (VivoCastManager.isCarModeDisplay(win.getDisplayId())) {
            boolean appearanceLightStatusBar = (appearance & 8) != 0;
            if (appearanceLightStatusBar != this.mAppearanceLightStatusBarInCarMode || this.mFirstNotifyLightStatusBarAppearance) {
                this.mAppearanceLightStatusBarInCarMode = appearanceLightStatusBar;
                notifyLightStatusBarAppearanceChanged(win, appearance);
                this.mFirstNotifyLightStatusBarAppearance = false;
            }
        }
    }

    private void notifyLightStatusBarAppearanceChanged(WindowState win, int appearance) {
        CastLog.D(TAG, "notifyLightStatusBarAppearanceChanged " + win + " appearance=" + appearance);
        String winName = win.getWindowTag() != null ? win.getWindowTag().toString() : "unknown";
        final Bundle bundle = new Bundle();
        bundle.putInt("custom_key", 9);
        bundle.putInt("appearance", appearance);
        bundle.putString("win_name", winName);
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda18
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyLightStatusBarAppearanceChanged$14(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyLightStatusBarAppearanceChanged$14(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyLightStatusBarAppearanceChanged failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void reportAppStartupPhase(ActivityRecord activity, int phase) {
        if (!VivoCastManagerPolicy.isMirrorDisplayRunning() || activity.mActivityComponent == null) {
            return;
        }
        CastLog.D(TAG, "reportAppStartupPhase phase = " + phase + " ,display: " + activity.getDisplayId() + " ,activity: " + activity);
        final Bundle bundle = new Bundle();
        bundle.putParcelable("startup_activity", activity.mActivityComponent);
        bundle.putInt("startup_phase", phase);
        bundle.putInt("startup_display", activity.getDisplayId());
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$reportAppStartupPhase$15(bundle);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reportAppStartupPhase$15(Bundle bundle) {
        synchronized (this.mVivoSystemEventCallback) {
            int count = this.mVivoSystemEventCallback.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoSystemEventCallback observer = (IVivoSystemEventCallback) this.mVivoSystemEventCallback.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.customAction(bundle);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "reportAppStartupPhase failed!");
                        unregisterVivoSystemEventCallback(observer);
                    }
                }
            }
            this.mVivoSystemEventCallback.finishBroadcast();
        }
    }

    public void notifyDragState(final int what, final int x, final int y, final ClipData data) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyDragState$16(what, x, y, data);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyDragState$16(int what, int x, int y, ClipData data) {
        synchronized (this.mVivoDragEventListener) {
            int count = this.mVivoDragEventListener.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoDragEventListener observer = (IVivoDragEventListener) this.mVivoDragEventListener.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyDragState(what, x, y, data);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyDragState failed!");
                        unregisterVivoDragEventListener(observer);
                    }
                }
            }
            this.mVivoDragEventListener.finishBroadcast();
        }
    }

    public void notifyDragResult(final int what, final boolean result, final String packageName) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyDragResult$17(what, result, packageName);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyDragResult$17(int what, boolean result, String packageName) {
        synchronized (this.mVivoDragEventListener) {
            int count = this.mVivoDragEventListener.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoDragEventListener observer = (IVivoDragEventListener) this.mVivoDragEventListener.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyDragResult(what, result, packageName);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyDragResult failed!");
                        unregisterVivoDragEventListener(observer);
                    }
                }
            }
            this.mVivoDragEventListener.finishBroadcast();
        }
    }

    public void notifyPrimaryClip(final ClipData data) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyPrimaryClip$18(data);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyPrimaryClip$18(ClipData data) {
        synchronized (this.mVivoDragEventListener) {
            int count = this.mVivoDragEventListener.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoDragEventListener observer = (IVivoDragEventListener) this.mVivoDragEventListener.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyPrimaryClip(data);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyPrimaryClip failed!");
                        unregisterVivoDragEventListener(observer);
                    }
                }
            }
            this.mVivoDragEventListener.finishBroadcast();
        }
    }

    public void notifyCursorAnchorInfo(final CursorAnchorInfo info) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyCursorAnchorInfo$19(info);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyCursorAnchorInfo$19(CursorAnchorInfo info) {
        synchronized (this.mVivoDragEventListener) {
            int count = this.mVivoDragEventListener.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoDragEventListener observer = (IVivoDragEventListener) this.mVivoDragEventListener.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyCursorAnchorInfo(info);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyCursorAnchorInfo failed!");
                        unregisterVivoDragEventListener(observer);
                    }
                }
            }
            this.mVivoDragEventListener.finishBroadcast();
        }
    }

    public void notifyClientReady(final boolean ready) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyClientReady$20(ready);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyClientReady$20(boolean ready) {
        synchronized (this.mVivoDragEventListener) {
            int count = this.mVivoDragEventListener.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoDragEventListener observer = (IVivoDragEventListener) this.mVivoDragEventListener.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyClientReady(ready);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyClientReady failed!");
                        unregisterVivoDragEventListener(observer);
                    }
                }
            }
            this.mVivoDragEventListener.finishBroadcast();
        }
    }

    public void notifyDragStartedFromRemote(final float x, final float y, final ClipData data) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyDragStartedFromRemote$21(x, y, data);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyDragStartedFromRemote$21(float x, float y, ClipData data) {
        synchronized (this.mVivoDragEventListener) {
            int count = this.mVivoDragEventListener.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoDragEventListener observer = (IVivoDragEventListener) this.mVivoDragEventListener.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyDragStartedFromRemote(x, y, data);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyDragStartedFromRemote failed!");
                        unregisterVivoDragEventListener(observer);
                    }
                }
            }
            this.mVivoDragEventListener.finishBroadcast();
        }
    }

    public void notifyDropStartedFromRemote(final int x, final int y, final ClipData data) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$notifyDropStartedFromRemote$22(x, y, data);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyDropStartedFromRemote$22(int x, int y, ClipData data) {
        synchronized (this.mVivoDragEventListener) {
            int count = this.mVivoDragEventListener.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoDragEventListener observer = (IVivoDragEventListener) this.mVivoDragEventListener.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.notifyDropStartedFromRemote(x, y, data);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "notifyDropStartedFromRemote failed!");
                        unregisterVivoDragEventListener(observer);
                    }
                }
            }
            this.mVivoDragEventListener.finishBroadcast();
        }
    }

    public void notifyWindowDrawn(WindowState w) {
        if (this.mCarCallback != null && VivoCastManager.isCarMainDisplay(w.getDisplayId()) && w.mWinAnimator != null && w.mWinAnimator.mDrawState == 4 && w.mAttrs.type == 1) {
            if (w.mActivityRecord == null || !w.mActivityRecord.finishing) {
                final SurfaceControl sc = w.getClientViewRootSurface();
                CastLog.D(TAG, "notifyWindowDrawn sc=" + sc);
                this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda24
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$notifyWindowDrawn$23(sc);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$notifyWindowDrawn$23(SurfaceControl sc) {
        try {
            if (this.mCarCallback != null) {
                this.mCarCallback.windowDrawn(sc);
            }
        } catch (RemoteException e) {
            this.mCarCallback = null;
        }
    }

    public void publishActivityState(final int state, final ActivityStateData data) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() throws Throwable {
                this.f$0.lambda$publishActivityState$24(state, data);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$publishActivityState$24(int state, ActivityStateData data) throws Throwable {
        publishActivityState(state, data.uid, data.pid, data.processName, data.component, data.displayId, data.add);
    }

    public void publishFocusedWindowChanged(final int windowId) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.wm.VivoSystemEventHelper$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$publishFocusedWindowChanged$25(windowId);
            }
        });
    }

    public void registerVivoDragEventListener(IVivoDragEventListener listener) {
        CastLog.D(TAG, "registerVivoDragEventListener " + listener);
        this.mVivoDragEventListener.register(listener);
    }

    public void unregisterVivoDragEventListener(IVivoDragEventListener listener) {
        CastLog.D(TAG, "unregisterVivoDragEventListener " + listener);
        this.mVivoDragEventListener.unregister(listener);
    }

    public void registerVivoSystemEventCallback(IVivoSystemEventCallback callback) {
        CastLog.D(TAG, "registerVivoSystemEventCallback " + callback);
        this.mVivoSystemEventCallback.register(callback);
        reg_init();
    }

    private void reg_init() {
        notifyInsetsControlChanged(this.mLastInsetsControlVisible, true);
        if (this.mLastScreenWakelock) {
            notifyScreenWakelock(this.mLastScreenWakelock, true);
        }
    }

    public void unregisterVivoSystemEventCallback(IVivoSystemEventCallback callback) {
        CastLog.D(TAG, "unregisterVivoSystemEventCallback " + callback);
        this.mVivoSystemEventCallback.unregister(callback);
    }

    public void registerVivoFocusedWindowObserver(IVivoFocusedWindowObserver observer) {
        this.mFocusedWindowObserver.register(observer);
    }

    public void unregisterVivoFocusedWindowObserver(IVivoFocusedWindowObserver observer) {
        this.mFocusedWindowObserver.unregister(observer);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: broadcastWindowChanged, reason: merged with bridge method [inline-methods] */
    public void lambda$publishFocusedWindowChanged$25(int windowId) {
        synchronized (this.mFocusedWindowObserver) {
            int count = this.mFocusedWindowObserver.beginBroadcast();
            for (int i = 0; i < count; i++) {
                IVivoFocusedWindowObserver observer = (IVivoFocusedWindowObserver) this.mFocusedWindowObserver.getBroadcastItem(i);
                if (observer != null) {
                    try {
                        observer.windowFocusedStateChanged(windowId);
                    } catch (RemoteException e) {
                        CastLog.E(TAG, "publishFocusedWindowChanged failed!");
                        unregisterVivoFocusedWindowObserver(observer);
                    }
                }
            }
            this.mFocusedWindowObserver.finishBroadcast();
        }
    }

    public void registerVivoActivityObserver(IVivoActivityObserver observer) {
        this.mVivoActivityObserver.register(observer);
    }

    public void unregisterVivoActivityObserver(IVivoActivityObserver observer) {
        this.mVivoActivityObserver.unregister(observer);
    }

    private void publishActivityState(int state, int uid, int pid, String processName, ComponentName component, int displayId, boolean add) throws Throwable {
        synchronized (this.mVivoActivityObserver) {
            try {
                int count = this.mVivoActivityObserver.beginBroadcast();
                for (int i = 0; i < count; i++) {
                    IVivoActivityObserver observer = (IVivoActivityObserver) this.mVivoActivityObserver.getBroadcastItem(i);
                    if (observer != null) {
                        switch (state) {
                            case 0:
                                observer.activityResumed(pid, uid, component, displayId);
                                continue;
                            case 1:
                                observer.activityPaused(pid, uid, component, displayId);
                                continue;
                            case 2:
                                observer.activityFinished(pid, uid, component, displayId);
                                continue;
                            case 3:
                                try {
                                    observer.activityDied(pid, uid, processName);
                                    continue;
                                } catch (RemoteException e) {
                                    break;
                                }
                            case 4:
                                try {
                                    observer.activityDisplayChanged(pid, uid, component, displayId, add);
                                    continue;
                                } catch (RemoteException e2) {
                                    break;
                                }
                            default:
                                continue;
                        }
                        try {
                            CastLog.E(TAG, "publishActivityState failed!");
                            unregisterVivoActivityObserver(observer);
                        } catch (Throwable th) {
                            th = th;
                            throw th;
                        }
                    }
                }
                this.mVivoActivityObserver.finishBroadcast();
            } catch (Throwable th2) {
                th = th2;
            }
        }
    }

    public void setVivoCastActivityController(IVivoCastActivityController controller) {
        synchronized (VivoSystemEventHelper.class) {
            this.mController = controller;
            this.mControllerPid = Binder.getCallingPid();
            this.mControllerUid = Binder.getCallingUid();
        }
    }

    public void registerTransitionCompatCallBack(ITransitionCompatCallback cb) {
        this.mTransitionCompatCallback = cb;
        CastLog.D(TAG, "registerTransitionCompatCallBack cb=" + cb + " callingPid=" + Binder.getCallingPid() + " callingUid=" + Binder.getCallingUid());
    }

    public void notifyDisplayAdded(int displayId) {
        if (VivoCastUtils.isCarMapDisplay(displayId)) {
            if (this.mTransitionCompatCallback != null) {
                try {
                    this.mTransitionCompatCallback.onDisplayAdded(displayId);
                    return;
                } catch (RemoteException e) {
                    CastLog.E(TAG, "notifyDisplayAdded failed!");
                    return;
                }
            }
            return;
        }
        if (VivoCastManager.isCarModeDisplay(displayId)) {
            this.mFirstNotifyLightStatusBarAppearance = true;
        }
    }

    public void notifyCastEnd() {
        if (this.mTransitionCompatCallback != null) {
            try {
                this.mTransitionCompatCallback.onCastEnd();
            } catch (RemoteException e) {
                CastLog.E(TAG, "notifyCastEnd failed!");
            }
        }
    }

    public void notifyAnimFeature(boolean enable) {
        if (this.mTransitionCompatCallback != null) {
            try {
                this.mTransitionCompatCallback.onAnimEnable(enable);
            } catch (RemoteException e) {
                CastLog.E(TAG, "notifyAnimFeature failed!");
            }
        }
    }

    public void setVivoCarCallback(IVivoCarCallback callback) {
        synchronized (VivoSystemEventHelper.class) {
            this.mCarCallback = callback;
        }
    }
}
