package com.android.server.input;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.graphics.Region;
import android.hardware.display.DisplayManagerInternal;
import android.hardware.graphics.common.V1_0.Dataspace;
import android.os.Binder;
import android.os.Debug;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.provider.Settings;
import android.util.FtDeviceInfo;
import android.util.Log;
import android.util.Slog;
import android.util.SparseArray;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.PointerIcon;
import com.android.internal.os.SomeArgs;
import com.android.server.LocalServices;
import com.android.server.SwitchThread;
import com.android.server.display.color.displayenhance.DisplayEnhanceNovaUsecaseController;
import com.android.server.display.color.displayenhance.VivoDisplayEnhanceManagerService;
import com.android.server.input.InputManagerService;
import com.android.server.policy.DeviceStateProviderImpl;
import com.android.server.policy.ThreeFingerForTouchPad;
import com.android.server.policy.VivoPolicyUtil;
import com.android.server.policy.motion.VivoInputUsageStatsListener;
import com.android.server.wm.WindowManagerInternal;
import com.vivo.common.utils.VLog;
import com.vivo.services.autorecover.SystemAutoRecoverService;
import com.vivo.services.nps.statistics.InputLatencyExceptionInfo;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import vivo.app.input.ILidSwitchChangedListener;
import vivo.app.input.IMachineCoveredListener;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class VivoInputManagerServiceImpl implements IVivoInputManagerService {
    private static final int INJECTION_TIMEOUT_MILLIS = 30000;
    private static final int INPUT_EVENT_INJECTION_FAILED = 2;
    private static final int INPUT_EVENT_INJECTION_PERMISSION_DENIED = 1;
    private static final int INPUT_EVENT_INJECTION_SUCCEEDED = 0;
    private static final int INPUT_EVENT_INJECTION_TIMED_OUT = 3;
    private static final int INPUT_NPS_DATA_LENGTH = 8;
    private static final int MSG_LID_STATE_CHANGED = 1;
    private static final int OWN_PROCESS_ID = Process.myPid();
    private static final String SETTINGS_CHANGE_TOUCH_PAD_TO_GESTURE_MODE = "change_touchpad_gesture_mode_for_debug";
    static final String TAG = "VivoInputManager";
    static final String TAG_INPUT_MANAGER = "InputManager";
    private int backlightPrimary;
    private int backlightSecond;
    private Context mContext;
    private DisplayManagerInternal mDisplayManagerInternal;
    private Handler mHandler;
    private InputManagerService mInputManagerService;
    private final NativeInputManagerService mNative;
    private Handler mSwitchHandler;
    private ThreeFingerForTouchPad mThreeFingerForTouchPad;
    private VivoInputUsageStatsListener mVivoInputUsageStatsListener;
    private InputManagerService.WindowManagerCallbacks mWindowManagerCallbacks;
    private WindowManagerInternal mWindowManagerInternal;
    private boolean mBackScreenGamepadEnabled = false;
    private int mFocusedDisplayId = 0;
    private final Object mLidSwitchLock = new Object();
    private final SparseArray<LidSwitchChangedListenerRecord> mLidSwitchChangedListeners = new SparseArray<>();
    private final List<LidSwitchChangedListenerRecord> mTempLidSwitchChangedListnersToNotify = new ArrayList();
    private boolean mIsInitForLidSwitch = false;
    private final Object mMachineCoverLock = new Object();
    private final SparseArray<MachineCoverListenerRecord> mMachineCoverListeners = new SparseArray<>();
    private final List<MachineCoverListenerRecord> mTempMachineCoverListenersToNotify = new ArrayList();
    private boolean mIsInitForMachineCoverSwitch = false;
    private boolean mTouchpadClickOn = false;
    private boolean mTouchpadTwoClickOn = false;
    private DisplayEnhanceNovaUsecaseController mNovaUsecaseController = DisplayEnhanceNovaUsecaseController.getInstance();
    private boolean mTouchPadChangeToGestureMode = false;

    public VivoInputManagerServiceImpl(Context context, Handler handler, InputManagerService inputManagerService, NativeInputManagerService nativeIMS) {
        this.mContext = context;
        this.mHandler = handler;
        this.mInputManagerService = inputManagerService;
        this.mNative = nativeIMS;
        if (SwitchThread.NEED_NEW_SWITCH_THREAD) {
            this.mSwitchHandler = new SwitchHandler(SwitchThread.get().getLooper());
        }
        this.mThreeFingerForTouchPad = new ThreeFingerForTouchPad(this.mContext);
    }

    public void registerSettingObserver() {
        registerIotGamepadSettingObserver();
        registerContentObserverForPad();
        registerTouchPadDebug();
    }

    public void systemRunning() {
        boolean z;
        this.mVivoInputUsageStatsListener = new VivoInputUsageStatsListener(this.mContext);
        this.mVivoInputUsageStatsListener.onSystemReady();
        synchronized (this.mLidSwitchLock) {
            z = true;
            this.mIsInitForLidSwitch = true;
            boolean lidOpen = this.mInputManagerService.getSwitchState(-1, -256, 0) == 0;
            notifyLidSwitchChanged(0L, lidOpen);
            VSlog.d(TAG, "system ready, notify Lid state, lidOpen:" + lidOpen);
        }
        synchronized (this.mMachineCoverLock) {
            this.mIsInitForMachineCoverSwitch = true;
            if (this.mInputManagerService.getSwitchState(-1, -256, 11) != 1) {
                z = false;
            }
            boolean covered = z;
            notifyMachineCovered(0L, covered);
            VSlog.d(TAG, "system ready, notify Machine covered " + covered);
        }
        this.mThreeFingerForTouchPad.onSystemReady();
        shouldResetDebugStateWhenSystemStart();
    }

    private void registerIotGamepadSettingObserver() {
        this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("vivo_iot_gamepad"), true, new ContentObserver(this.mHandler) { // from class: com.android.server.input.VivoInputManagerServiceImpl.1
            @Override // android.database.ContentObserver
            public void onChange(boolean selfChange) {
                try {
                    boolean iotGamePadEnable = Settings.Secure.getIntForUser(VivoInputManagerServiceImpl.this.mContext.getContentResolver(), "vivo_iot_gamepad", 0, -2) == 1;
                    Log.d(VivoInputManagerServiceImpl.TAG, "iotGamePadEnable = " + iotGamePadEnable);
                    VivoInputManagerServiceImpl.this.setIotGamepadEnabled(iotGamePadEnable);
                } catch (Exception e) {
                }
            }
        }, -1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setIotGamepadEnabled(boolean enabled) {
        this.mNative.setIotGamepadEnabled(enabled);
    }

    public boolean injectInputEventInternal(MotionEvent event, int mode, String ignoredWindow) {
        String ignoredWindow2;
        if (ignoredWindow != null) {
            ignoredWindow2 = ignoredWindow;
        } else {
            ignoredWindow2 = SystemAutoRecoverService.WindowItem.ALL_WINDOW_TAG;
        }
        if (event == null) {
            throw new IllegalArgumentException("event must not be null");
        }
        if (mode != 0 && mode != 2 && mode != 1) {
            throw new IllegalArgumentException("mode is invalid");
        }
        int pid = Binder.getCallingPid();
        int uid = Binder.getCallingUid();
        long ident = Binder.clearCallingIdentity();
        logInjectInputEvent(event, -1, pid, uid);
        try {
            int result = this.mNative.injectMotionEvent(event, pid, uid, mode, INJECTION_TIMEOUT_MILLIS, Dataspace.RANGE_FULL, ignoredWindow2);
            Binder.restoreCallingIdentity(ident);
            switch (result) {
                case 0:
                    return true;
                case 1:
                    VSlog.w(TAG, "Input event injection from pid " + pid + " permission denied.");
                    throw new SecurityException("Injecting to another application requires INJECT_EVENTS permission");
                case 2:
                default:
                    VSlog.w(TAG, "Input event injection from pid " + pid + " failed.");
                    return false;
                case 3:
                    VSlog.w(TAG, "Input event injection from pid " + pid + " timed out.");
                    return false;
            }
        } catch (Throwable th) {
            Binder.restoreCallingIdentity(ident);
            throw th;
        }
    }

    public boolean shouldDisablePilferPointers(String opPackageName) {
        if (this.mWindowManagerCallbacks != null) {
            return this.mWindowManagerCallbacks.shouldDisablePilferPointers(opPackageName);
        }
        return false;
    }

    public void setWindowManagerCallbacks(InputManagerService.WindowManagerCallbacks callbacks) {
        this.mWindowManagerCallbacks = callbacks;
    }

    public boolean shouldBlockMotionEventForAppShare(InputEvent event) {
        return false;
    }

    public void notifyInputFrozenTimeout() {
        if (this.mWindowManagerCallbacks != null) {
            this.mWindowManagerCallbacks.notifyInputFrozenTimeout();
        }
    }

    public void notifyBackKeyTimeout(String packageName, String timeoutWindow) {
    }

    public int getScreenOperationCountDaily() {
        if (this.mVivoInputUsageStatsListener != null) {
            return this.mVivoInputUsageStatsListener.getScreenOperationCountDaily();
        }
        return 0;
    }

    public void registerLidSwitchChangedListener(ILidSwitchChangedListener listener) {
        synchronized (this.mLidSwitchLock) {
            int callingPid = Binder.getCallingPid();
            if (this.mLidSwitchChangedListeners.get(callingPid) != null) {
                throw new IllegalStateException("The calling process has already registered a LidSwitchChangedListener.");
            }
            LidSwitchChangedListenerRecord record = new LidSwitchChangedListenerRecord(callingPid, listener);
            try {
                IBinder binder = listener.asBinder();
                binder.linkToDeath(record, 0);
                this.mLidSwitchChangedListeners.put(callingPid, record);
                if (this.mIsInitForLidSwitch) {
                    boolean lidOpen = this.mInputManagerService.getSwitchState(-1, -256, 0) == 0;
                    record.notifyLidSwitchChanged(0L, lidOpen);
                    VSlog.d(TAG, "first register, get switch state:" + lidOpen);
                }
            } catch (RemoteException ex) {
                throw new RuntimeException(ex);
            }
        }
    }

    public void notifyLidSwitchChanged(final long whenNanos, final boolean lidOpen) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.input.VivoInputManagerServiceImpl.2
            @Override // java.lang.Runnable
            public void run() {
                VivoInputManagerServiceImpl.this.mTempLidSwitchChangedListnersToNotify.clear();
                int num = 0;
                synchronized (VivoInputManagerServiceImpl.this.mLidSwitchLock) {
                    if (VivoInputManagerServiceImpl.this.mIsInitForLidSwitch) {
                        num = VivoInputManagerServiceImpl.this.mLidSwitchChangedListeners.size();
                        for (int i = 0; i < num; i++) {
                            VivoInputManagerServiceImpl.this.mTempLidSwitchChangedListnersToNotify.add((LidSwitchChangedListenerRecord) VivoInputManagerServiceImpl.this.mLidSwitchChangedListeners.valueAt(i));
                        }
                    } else {
                        VSlog.d(VivoInputManagerServiceImpl.TAG, "mIsInitForLidSwitch is false, wait for ready");
                    }
                }
                for (int i2 = 0; i2 < num; i2++) {
                    ((LidSwitchChangedListenerRecord) VivoInputManagerServiceImpl.this.mTempLidSwitchChangedListnersToNotify.get(i2)).notifyLidSwitchChanged(whenNanos, lidOpen);
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onLidSwitchChangedListenerDied(int pid) {
        synchronized (this.mLidSwitchLock) {
            this.mLidSwitchChangedListeners.remove(pid);
        }
    }

    private final class LidSwitchChangedListenerRecord implements IBinder.DeathRecipient {
        private final ILidSwitchChangedListener mListener;
        private final int mPid;

        public LidSwitchChangedListenerRecord(int pid, ILidSwitchChangedListener listener) {
            this.mPid = pid;
            this.mListener = listener;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VivoInputManagerServiceImpl.this.onLidSwitchChangedListenerDied(this.mPid);
        }

        public void notifyLidSwitchChanged(long whenNanos, boolean lidOpen) {
            try {
                this.mListener.onLidSwitchChanged(whenNanos, lidOpen);
            } catch (RemoteException ex) {
                VSlog.w(VivoInputManagerServiceImpl.TAG, "Failed to notify process " + this.mPid + ", assuming it died.", ex);
                binderDied();
            }
        }
    }

    public void registerMachineCoveredListener(IMachineCoveredListener listener) {
        synchronized (this.mMachineCoverLock) {
            int callingPid = Binder.getCallingPid();
            if (this.mMachineCoverListeners.get(callingPid) != null) {
                throw new IllegalStateException("The calling process has already registered  a IMachineCoveredListener.");
            }
            MachineCoverListenerRecord record = new MachineCoverListenerRecord(callingPid, listener);
            try {
                IBinder binder = listener.asBinder();
                binder.linkToDeath(record, 0);
                this.mMachineCoverListeners.put(callingPid, record);
                if (this.mIsInitForMachineCoverSwitch) {
                    boolean covered = this.mInputManagerService.getSwitchState(-1, -256, 11) == 1;
                    record.notifyMachineCovered(0L, covered);
                    VSlog.d(TAG, "first register machine cover, get switch state:" + covered);
                }
            } catch (RemoteException ex) {
                throw new RuntimeException(ex);
            }
        }
    }

    public void notifyMachineCovered(final long whenNanos, final boolean covered) {
        this.mHandler.post(new Runnable() { // from class: com.android.server.input.VivoInputManagerServiceImpl.3
            @Override // java.lang.Runnable
            public void run() {
                VivoInputManagerServiceImpl.this.mTempMachineCoverListenersToNotify.clear();
                int num = 0;
                synchronized (VivoInputManagerServiceImpl.this.mMachineCoverLock) {
                    if (VivoInputManagerServiceImpl.this.mIsInitForMachineCoverSwitch) {
                        num = VivoInputManagerServiceImpl.this.mMachineCoverListeners.size();
                        for (int i = 0; i < num; i++) {
                            VivoInputManagerServiceImpl.this.mTempMachineCoverListenersToNotify.add((MachineCoverListenerRecord) VivoInputManagerServiceImpl.this.mMachineCoverListeners.valueAt(i));
                        }
                    } else {
                        VSlog.d(VivoInputManagerServiceImpl.TAG, "mIsInitForMachineCoverSwitch is false, wait for ready");
                    }
                }
                for (int i2 = 0; i2 < num; i2++) {
                    ((MachineCoverListenerRecord) VivoInputManagerServiceImpl.this.mTempMachineCoverListenersToNotify.get(i2)).notifyMachineCovered(whenNanos, covered);
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onMachineCoveredListenerDied(int pid) {
        synchronized (this.mMachineCoverLock) {
            this.mMachineCoverListeners.remove(pid);
        }
    }

    private final class MachineCoverListenerRecord implements IBinder.DeathRecipient {
        private final IMachineCoveredListener mListener;
        private final int mPid;

        public MachineCoverListenerRecord(int pid, IMachineCoveredListener listener) {
            this.mPid = pid;
            this.mListener = listener;
        }

        @Override // android.os.IBinder.DeathRecipient
        public void binderDied() {
            VivoInputManagerServiceImpl.this.onMachineCoveredListenerDied(this.mPid);
        }

        public void notifyMachineCovered(long whenNanos, boolean covered) {
            try {
                this.mListener.onMachineCovered(whenNanos, covered);
            } catch (RemoteException ex) {
                VSlog.w(VivoInputManagerServiceImpl.TAG, "Failed to notify process " + this.mPid + ", assuming it died.", ex);
                binderDied();
            }
        }
    }

    public void dump(PrintWriter pw, String[] args) {
        synchronized (this.mLidSwitchLock) {
            pw.print("LidSwitchChangedListeners: ");
            pw.println(this.mLidSwitchChangedListeners.size());
            for (int i = 0; i < this.mLidSwitchChangedListeners.size(); i++) {
                pw.print("pid:");
                pw.print(this.mLidSwitchChangedListeners.keyAt(i));
                pw.print(" record:");
                pw.print(this.mLidSwitchChangedListeners.valueAt(i));
                pw.println();
            }
        }
        synchronized (this.mMachineCoverLock) {
            pw.print("MachineCoverListeners: ");
            pw.println(this.mMachineCoverListeners.size());
            for (int i2 = 0; i2 < this.mMachineCoverListeners.size(); i2++) {
                pw.print("pid:");
                pw.print(this.mMachineCoverListeners.keyAt(i2));
                pw.print(" record:");
                pw.print(this.mMachineCoverListeners.valueAt(i2));
                pw.println();
            }
        }
        if ("tablet".equals(FtDeviceInfo.getDeviceType())) {
            pw.println("mTouchPadChangeToGestureMode:" + this.mTouchPadChangeToGestureMode);
        }
    }

    public void logInjectInputEvent(InputEvent event, int targetUid, int callingPid, int callingUid) {
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            if (event instanceof MotionEvent) {
                MotionEvent motionEvent = (MotionEvent) event;
                if (motionEvent.getAction() != 2 && motionEvent.getAction() != 7 && motionEvent.getAction() != 8 && motionEvent.getAction() != 4) {
                    StringBuilder sb = new StringBuilder();
                    sb.append("injectInput ");
                    if (callingPid == OWN_PROCESS_ID) {
                        sb.append("caller=").append(Debug.getCallers(3));
                    } else {
                        sb.append("callPid:").append(callingPid).append(", callUid:").append(callingUid);
                    }
                    sb.append(", targetUid:" + targetUid);
                    sb.append(" ").append(motionEvent);
                    VLog.d(TAG_INPUT_MANAGER, sb.toString());
                    return;
                }
                return;
            }
            if (event instanceof KeyEvent) {
                KeyEvent keyEvent = (KeyEvent) event;
                StringBuilder sb2 = new StringBuilder();
                sb2.append("injectInput KeyEvent action=").append(KeyEvent.actionToString(keyEvent.getAction())).append(", keyCode=").append(KeyEvent.keyCodeToString(keyEvent.getKeyCode())).append(", scanCode=").append(keyEvent.getScanCode());
                if (callingPid == OWN_PROCESS_ID) {
                    sb2.append(", caller=").append(Debug.getCallers(3));
                } else {
                    sb2.append(", callPid:").append(callingPid).append(", callUid:").append(callingUid);
                }
                sb2.append(", targetUid:" + targetUid);
                VLog.d(TAG_INPUT_MANAGER, sb2.toString());
            }
        }
    }

    private final class SwitchHandler extends Handler {
        public SwitchHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    SomeArgs lidarg = (SomeArgs) msg.obj;
                    long lidwhenNanos = (lidarg.argi1 & 4294967295L) | (lidarg.argi2 << 32);
                    boolean lidOpen = ((Boolean) lidarg.arg1).booleanValue();
                    VSlog.d(VivoInputManagerServiceImpl.TAG_INPUT_MANAGER, "lid state change when=" + lidwhenNanos + " lidOpen=" + lidOpen);
                    VivoInputManagerServiceImpl.this.mInputManagerService.notifyLidSwitchChanged(lidwhenNanos, lidOpen);
                    if (DeviceStateProviderImpl.mIsFlipPhone) {
                        if (VivoInputManagerServiceImpl.this.mWindowManagerInternal == null) {
                            VivoInputManagerServiceImpl.this.mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
                        }
                        if (VivoInputManagerServiceImpl.this.mDisplayManagerInternal == null) {
                            VivoInputManagerServiceImpl.this.mDisplayManagerInternal = (DisplayManagerInternal) LocalServices.getService(DisplayManagerInternal.class);
                        }
                        if (VivoInputManagerServiceImpl.this.mWindowManagerInternal != null && VivoInputManagerServiceImpl.this.mWindowManagerInternal.getShowingUpdateDialog()) {
                            VivoInputManagerServiceImpl.this.setbacklightForFlip(lidOpen);
                            break;
                        }
                    }
                    break;
            }
        }
    }

    public void notifyLidCallback(long whenNanos, boolean lidOpen) {
        if (this.mSwitchHandler != null) {
            SomeArgs args = SomeArgs.obtain();
            args.argi1 = (int) ((-1) & whenNanos);
            args.argi2 = (int) (whenNanos >> 32);
            args.arg1 = Boolean.valueOf(lidOpen);
            this.mSwitchHandler.obtainMessage(1, args).sendToTarget();
            return;
        }
        this.mInputManagerService.notifyLidSwitchChanged(whenNanos, lidOpen);
    }

    public void notifyFingerprintCanBeTouch(boolean canBeTouch) {
        if (this.mWindowManagerCallbacks != null) {
            this.mWindowManagerCallbacks.notifyFingerprintCanBeTouch(canBeTouch);
        }
    }

    public static class SampleMode {
        private static final int SAMPLE_MODE_INTERACTION_DURATION = 2;
        private static final int SAMPLE_MODE_LONG_LATENCY = 1;
        private static final int SAMPLE_MODE_PRE_BACK_EXCEPTION = 99;

        public static String SampleModeToString(int mode) {
            switch (mode) {
                case 1:
                    return "ReportByLongLatency";
                case 2:
                    return "ReportByInteractiveDuration";
                case 99:
                    return "ReportByPreBackException";
                default:
                    return "";
            }
        }
    }

    public void reportSlowEventInfo(String pkg, String window, int action, int[] data, int sampleMode) {
        if (data.length != 8) {
            VLog.e(TAG, "reportSlowEventInfo data lenght is " + data.length + " request 8 pkg:" + pkg + " window:" + window);
            return;
        }
        InputLatencyExceptionInfo exceptionInfo = new InputLatencyExceptionInfo();
        String eventAction = "Motion_" + MotionEvent.actionToString(action & 255);
        String sampleModeStringReport = SampleMode.SampleModeToString(sampleMode);
        exceptionInfo.setLatencyInfo(pkg, window, data[0], data[1], data[2], data[3], data[4], data[5], data[6], data[7], eventAction, sampleModeStringReport);
        exceptionInfo.report();
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, "reportSlowEventInfo:" + exceptionInfo);
        }
    }

    public void reportByPreBackException(String pkg, String window, String moreInfo) {
        InputLatencyExceptionInfo exceptionInfo = new InputLatencyExceptionInfo();
        String eventAction = "Motion_" + MotionEvent.actionToString(0);
        String sampleModeStringReport = SampleMode.SampleModeToString(99);
        exceptionInfo.setLatencyInfo(pkg, window, 0L, 0L, 0L, 0L, 0L, 0L, 0L, 0, eventAction, sampleModeStringReport);
        exceptionInfo.setReason(moreInfo);
        exceptionInfo.report();
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG, "ReportByPreBackException:" + pkg + ";" + window + ";" + moreInfo);
        }
    }

    public void setGesTureMonitorTouchRegion(IBinder channelToken, Region touchRegion, int displayId, String debugInfo) {
        if (touchRegion == null || touchRegion.isEmpty()) {
            touchRegion = new Region();
            touchRegion.setEmpty();
            VLog.d(TAG_INPUT_MANAGER, "remove gesture touch region limit. " + debugInfo);
        }
        VLog.d(TAG_INPUT_MANAGER, "setGesTureMonitorTouchRegion " + debugInfo + " region:" + touchRegion);
        this.mNative.setGesTureMonitorTouchRegion(channelToken, touchRegion, displayId);
    }

    public void onUserSwitch() {
        if ("tablet".equals(FtDeviceInfo.getDeviceType())) {
            VLog.d(TAG_INPUT_MANAGER, "User change update settings");
            updateTouchPadSettings();
            this.mThreeFingerForTouchPad.updateSettings();
        }
    }

    public boolean shouldInterceptMotionEventForTouchpad(MotionEvent event) {
        return this.mThreeFingerForTouchPad.onInputEvent(event);
    }

    private void registerContentObserverForPad() {
        if ("tablet".equals(FtDeviceInfo.getDeviceType())) {
            ContentObserver co = new ContentObserver(this.mHandler) { // from class: com.android.server.input.VivoInputManagerServiceImpl.4
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange) {
                    VivoInputManagerServiceImpl.this.updateTouchPadSettings();
                }
            };
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("touchpad_click"), true, co, -1);
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("two_finger_click"), true, co, -1);
            this.mContext.getContentResolver().registerContentObserver(Settings.Secure.getUriFor("cursor_effect"), true, co, -1);
            updateTouchPadSettings();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateTouchPadSettings() {
        ContentResolver resolver = this.mContext.getContentResolver();
        boolean touchpadClickOn = Settings.Secure.getIntForUser(resolver, "touchpad_click", 1, -2) == 1;
        boolean touchpadTwoClickOn = Settings.Secure.getIntForUser(resolver, "two_finger_click", 1, -2) == 1;
        int cursorEffect = Settings.Secure.getIntForUser(resolver, "cursor_effect", 1, -2);
        if (checkCursorEffectValid(cursorEffect)) {
            if (PointerIcon.getCursorEffectId() != cursorEffect) {
                VSlog.d(TAG, "change cursor effect");
                PointerIcon.changeCursorEffectId(cursorEffect);
                this.mInputManagerService.reloadPointerCursorEffect();
            }
        } else {
            VSlog.d(TAG, "cursor effect id is invalid, id:" + cursorEffect);
        }
        if (this.mTouchpadClickOn != touchpadClickOn || this.mTouchpadTwoClickOn != touchpadTwoClickOn) {
            this.mTouchpadClickOn = touchpadClickOn;
            this.mTouchpadTwoClickOn = touchpadTwoClickOn;
            this.mNative.updateTouchPadSettings(this.mTouchpadClickOn, this.mTouchpadTwoClickOn);
        }
        VSlog.d(TAG, "mTouchpadClickOn:" + this.mTouchpadClickOn + " mTouchpadTwoClickOn:" + this.mTouchpadTwoClickOn + " cursorEffect:" + cursorEffect);
    }

    private boolean checkCursorEffectValid(int cursorEffect) {
        switch (cursorEffect) {
            case 1:
            case 2:
            case 3:
            case 4:
                return true;
            default:
                return false;
        }
    }

    private void registerTouchPadDebug() {
        if ("tablet".equals(FtDeviceInfo.getDeviceType())) {
            ContentObserver co = new ContentObserver(this.mHandler) { // from class: com.android.server.input.VivoInputManagerServiceImpl.5
                @Override // android.database.ContentObserver
                public void onChange(boolean selfChange) {
                    VivoInputManagerServiceImpl.this.updateTouchPadDebugState();
                }
            };
            ContentResolver resolver = this.mContext.getContentResolver();
            resolver.registerContentObserver(Settings.Secure.getUriFor(SETTINGS_CHANGE_TOUCH_PAD_TO_GESTURE_MODE), false, co, -1);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateTouchPadDebugState() {
        this.mTouchPadChangeToGestureMode = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), SETTINGS_CHANGE_TOUCH_PAD_TO_GESTURE_MODE, 0, -2) == 1;
        VLog.e(TAG_INPUT_MANAGER, "mTouchPadChangeToGestureMode:" + this.mTouchPadChangeToGestureMode);
    }

    private void shouldResetDebugStateWhenSystemStart() {
        int value;
        if ("tablet".equals(FtDeviceInfo.getDeviceType()) && (value = Settings.Secure.getIntForUser(this.mContext.getContentResolver(), SETTINGS_CHANGE_TOUCH_PAD_TO_GESTURE_MODE, 0, -2)) != 0) {
            Settings.Secure.putIntForUser(this.mContext.getContentResolver(), SETTINGS_CHANGE_TOUCH_PAD_TO_GESTURE_MODE, 0, -2);
            VLog.e(TAG_INPUT_MANAGER, "change_touchpad_gesture_mode_for_debug is enable(" + value + ") to reset it");
        }
    }

    public boolean shouldUnrecognizedVivoKeyBoardForDebug() {
        VLog.d(TAG_INPUT_MANAGER, "shouldUnrecognizedVivoKeyBoardForDebug mTouchPadChangeToGestureMode:" + this.mTouchPadChangeToGestureMode);
        return this.mTouchPadChangeToGestureMode;
    }

    public boolean isLogOn() {
        return VivoPolicyUtil.IS_LOG_OPEN;
    }

    public boolean checkTargetWindowForTouchLocation(IBinder sourceWindowToken, int displayId, int x, int y) {
        IBinder sourceInputChannelToken = ((WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class)).getWindowInputChannelToken(sourceWindowToken);
        if (sourceInputChannelToken == null) {
            VLog.w(TAG, "checkTargetWindowForTouchLocation get Source input channel fail");
            return false;
        }
        VLog.d(TAG, "checkTargetWindowForTouchLocation displayId:" + displayId + " x:" + x + " y:" + y);
        return this.mNative.checkTargetWindowForTouchLocation(sourceInputChannelToken, displayId, x, y);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setbacklightForFlip(boolean lidOpen) {
        if (lidOpen) {
            this.mDisplayManagerInternal.setDeviceStateForUpdateFlip(1);
            if (this.mDisplayManagerInternal.isDPCReady(0)) {
                this.mDisplayManagerInternal.updateDPCState(0);
            } else {
                writeSysBacklightFile("/sys/class/backlight/panel0-backlight/brightness", this.backlightPrimary + "");
            }
            if (this.mDisplayManagerInternal.isDPCReady(1)) {
                this.mDisplayManagerInternal.updateDPCState(1);
                return;
            } else {
                writeSysBacklightFile("/sys/class/backlight/panel1-backlight/brightness", "0");
                return;
            }
        }
        this.mDisplayManagerInternal.setDeviceStateForUpdateFlip(0);
        if (this.mDisplayManagerInternal.isDPCReady(0)) {
            this.mDisplayManagerInternal.updateDPCState(0);
        } else {
            writeSysBacklightFile("/sys/class/backlight/panel0-backlight/brightness", "0");
        }
        if (!this.mDisplayManagerInternal.isDPCReady(1)) {
            writeSysBacklightFile("/sys/class/backlight/panel1-backlight/brightness", this.backlightSecond + "");
        } else {
            this.mDisplayManagerInternal.updateDPCState(1);
        }
    }

    private static void writeSysBacklightFile(String sys_path, String backlight) {
        try {
            FileWriter sysbacklight = new FileWriter(sys_path);
            try {
                sysbacklight.write(backlight);
                Slog.d(TAG, "set file : " + sys_path + " backlight = " + backlight);
                sysbacklight.close();
                sysbacklight.close();
            } finally {
            }
        } catch (IOException e) {
            Slog.w(TAG, "Failed to write to " + sys_path, e);
        }
    }

    private static int readSysBacklightFile(String sys_path) {
        try {
            FileReader sysbacklight = new FileReader(sys_path);
            try {
                int backlight = sysbacklight.read();
                Slog.d(TAG, "read file : " + sys_path + " backlight = " + backlight);
                sysbacklight.close();
                sysbacklight.close();
                return backlight;
            } finally {
            }
        } catch (IOException e) {
            Slog.w(TAG, "Failed to read to " + sys_path, e);
            return 0;
        }
    }

    public void notifyMotionEvent(MotionEvent event) {
        try {
            if (VivoDisplayEnhanceManagerService.isNovaAvailable() && this.mNovaUsecaseController != null) {
                this.mNovaUsecaseController.notifyNovaMotionEvent(event);
            }
        } catch (Exception e) {
        }
    }

    public boolean enableInputDeviceForTouchPad(int deviceId) {
        InputDevice inputDevice;
        if (!"tablet".equals(FtDeviceInfo.getDeviceType()) || (inputDevice = this.mInputManagerService.getInputDevice(deviceId)) == null || !inputDevice.isVivoKeyBoardTouchPad()) {
            return false;
        }
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG_INPUT_MANAGER, "enableInputDeviceForTouchPad deviceId:" + deviceId + " callingPid:" + Binder.getCallingPid());
        }
        ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).updateEnableOrDisableTouchPadWithNoAlert(deviceId, false);
        return true;
    }

    public boolean disableInputDeviceForTouchPad(int deviceId) {
        InputDevice inputDevice;
        if (!"tablet".equals(FtDeviceInfo.getDeviceType()) || (inputDevice = this.mInputManagerService.getInputDevice(deviceId)) == null || !inputDevice.isVivoKeyBoardTouchPad()) {
            return false;
        }
        if (VivoPolicyUtil.IS_LOG_OPEN) {
            VLog.d(TAG_INPUT_MANAGER, "disableInputDeviceForTouchPad deviceId:" + deviceId + " callingPid:" + Binder.getCallingPid());
        }
        ((InputManagerInternal) LocalServices.getService(InputManagerInternal.class)).updateEnableOrDisableTouchPadWithNoAlert(deviceId, true);
        return true;
    }
}
