package com.android.server.power;

import android.app.ActivityManager;
import android.app.ActivityManagerInternal;
import android.app.IActivityManager;
import android.app.IVivoProcessObserver;
import android.app.KeyguardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.SystemSensorManager;
import android.hardware.display.DisplayManager;
import android.multidisplay.MultiDisplayManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.os.PowerManager;
import android.os.PowerManagerInternal;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.view.Display;
import com.android.internal.telephony.ITelephony;
import com.android.server.LocalServices;
import com.android.server.am.frozen.FrozenUtils;
import com.android.server.policy.VivoPolicyConstant;
import com.android.server.wm.WindowManagerInternal;
import com.vivo.aiengine.sdk.fw.AieAbilityManager;
import com.vivo.aiengine.sdk.fw.IAbilityCallback;
import com.vivo.aiengine.sdk.fw.IConnectionListener;
import com.vivo.aiengine.sdk.fw.bean.Request;
import com.vivo.aiengine.sdk.fw.bean.Response;
import org.json.JSONException;
import org.json.JSONObject;
import vivo.util.VSlog;

/* loaded from: classes.dex */
public class FaceWakeThread extends HandlerThread implements Handler.Callback {
    private static final String AI_BRIGHTNESS_ABILITY_ID = "1001-FF000302";
    private static final String AI_NIGHT_HEAT_ABILITY_ID = "1001-FF000301";
    private static final String NIGHT_HEAT = "nightHeatUpRes";
    private static final String businessId = "108535799254914090";
    private final String lockScreenTime;
    private final IAbilityCallback mAbilityCallbackForAiBrightness;
    private final IAbilityCallback mAbilityCallbackForNightHeat;
    private IActivityManager mActivityManager;
    private ActivityManagerInternal mActivityManagerInternal;
    private AieAbilityManager mAieAbilityManager;
    private boolean mBlocked;
    private final IConnectionListener mConnectionListenerForAiBrightness;
    private final IConnectionListener mConnectionListenerForNightHeat;
    private Context mContext;
    private boolean mFaceWakeEnabled;
    public int mForegroundActivityPid;
    private FaceWakeHandler mHandler;
    private boolean mInitAiBrightnessSuccess;
    private boolean mInitAiNightHeatSuccess;
    private boolean mIsCurrentProfessionModeOpen;
    private boolean mIsStartCheck;
    private PowerManager mPowerManager;
    private PowerManagerInternal mPowerManagerInternal;
    private IVivoProcessObserver mProcessObserver;
    private Request mRequestForAiNightHeat;
    private Request mRequestForLockScreenTime;
    private int mScreenOffTimeout;
    private SensorManager mSensorManager;
    private boolean mServiceStarted;
    private Runnable mSetDimResultRunnable;
    private Sensor mVivoMotionSensor;
    private final SensorEventListener mVivoMotionSensorListener;
    private int mVivoMotionStatus;
    private WindowManagerInternal mWindowManagerInternal;
    private final String userOperation;

    public FaceWakeThread(String name, Context context) {
        super(name);
        this.mFaceWakeEnabled = false;
        this.mBlocked = false;
        this.mConnectionListenerForNightHeat = new AnonymousClass1();
        this.mAbilityCallbackForNightHeat = new IAbilityCallback() { // from class: com.android.server.power.FaceWakeThread.2
            public void onResult(Response response) {
                if (response == null) {
                    VSlog.d("FaceWake", "AieAbilityManager night heat onResult response is null");
                    return;
                }
                int code = response.getRespCode();
                String message = response.getRespMsg();
                if (code == 200) {
                    try {
                        if (response.getResult() != null && response.getResult().get(FaceWakeThread.NIGHT_HEAT).equals("1")) {
                            VSlog.d("FaceWake", "go to sleep beacause of high temperature protection");
                            FaceWakeThread.this.mHandler.post(new Runnable() { // from class: com.android.server.power.FaceWakeThread.2.1
                                @Override // java.lang.Runnable
                                public void run() {
                                    FaceWakeThread.this.mPowerManager.goToSleep(SystemClock.uptimeMillis(), 0, 0);
                                }
                            });
                        }
                    } catch (Exception ex) {
                        VSlog.e("FaceWake", "AieAbilityManager night heat onResult, exception = " + ex);
                    }
                }
                VSlog.d("FaceWake", "AieAbilityManager night heat onResult, code = " + code + ", message = " + message);
            }
        };
        this.lockScreenTime = "lockScreenTime";
        this.userOperation = "userOperation";
        this.mConnectionListenerForAiBrightness = new AnonymousClass3();
        this.mAbilityCallbackForAiBrightness = new IAbilityCallback() { // from class: com.android.server.power.FaceWakeThread.4
            public void onResult(Response response) {
                if (response != null) {
                    int code = response.getRespCode();
                    String message = response.getRespMsg();
                    if (code == 200) {
                        try {
                            if (response.getResult() != null && response.getResult().get("dimmingResult") != null) {
                                boolean dimmingResult = response.getResult().get("dimmingResult").equals(1);
                                if (FaceWakeThread.this.mPowerManagerInternal != null) {
                                    VSlog.d("FaceWake", "AieAbilityManager AiBrightness setDimmingResult = " + dimmingResult);
                                    FaceWakeThread.this.mPowerManagerInternal.setDimmingResult(dimmingResult);
                                }
                            }
                        } catch (Exception ex) {
                            VSlog.e("FaceWake", "AieAbilityManager AiBrightness onResult, exception = " + ex);
                        }
                    }
                    VSlog.d("FaceWake", "AieAbilityManager AiBrightness onResult, code = " + code + ", message = " + message);
                    return;
                }
                VSlog.d("FaceWake", "AieAbilityManager AiBrightness onResult response is null");
            }
        };
        this.mForegroundActivityPid = -1;
        this.mVivoMotionStatus = -1;
        this.mVivoMotionSensorListener = new SensorEventListener() { // from class: com.android.server.power.FaceWakeThread.5
            @Override // android.hardware.SensorEventListener
            public void onSensorChanged(SensorEvent event) {
                int result = (int) event.values[0];
                VSlog.d("FaceWake", "motionsensor changed status = " + result + ", last status = " + FaceWakeThread.this.mVivoMotionStatus);
                if (result == 2 && FaceWakeThread.this.mVivoMotionStatus == 1) {
                    FaceWakeThread.this.stopAiBrightnessForExport();
                    if (FaceWakeThread.this.mPowerManagerInternal != null) {
                        FaceWakeThread.this.mPowerManagerInternal.setDimmingResult(false);
                    }
                }
                FaceWakeThread.this.mVivoMotionStatus = result;
            }

            @Override // android.hardware.SensorEventListener
            public void onAccuracyChanged(Sensor sensor, int accuracy) {
            }
        };
        this.mProcessObserver = new IVivoProcessObserver.Stub() { // from class: com.android.server.power.FaceWakeThread.6
            public void onForegroundActivitiesChanged(int pid, int uid, boolean foregroundActivities, String packageName, String processName, ComponentName cpn) {
                if (foregroundActivities) {
                    FaceWakeThread.this.mForegroundActivityPid = pid;
                }
                if (FaceWakeThread.this.mIsStartCheck) {
                    FaceWakeThread.this.stopAiBrightnessForExport();
                    if (FaceWakeThread.this.mPowerManagerInternal != null) {
                        FaceWakeThread.this.mPowerManagerInternal.setDimmingResult(false);
                    }
                }
            }

            public void onProcessDied(int pid, int uid, String packageName, String processName) {
            }

            public void onProcessStateChanged(int pid, int uid, int procState) throws RemoteException {
            }

            public void onForegroundServicesChanged(int pid, int uid, int serviceTypes, String packageName, String processName) {
            }

            public void onProcessCreated(int pid, int uid, String packageName, String processName) {
            }
        };
        this.mSetDimResultRunnable = new Runnable() { // from class: com.android.server.power.FaceWakeThread.7
            @Override // java.lang.Runnable
            public void run() {
                FaceWakeThread.this.stopAiBrightnessForExport();
                if (FaceWakeThread.this.mPowerManagerInternal != null) {
                    FaceWakeThread.this.mPowerManagerInternal.setDimmingResult(true);
                }
            }
        };
        this.mContext = context;
        createAieAbility();
    }

    private boolean isScreenLocked() {
        KeyguardManager km = (KeyguardManager) this.mContext.getSystemService("keyguard");
        if (km != null) {
            return km.isKeyguardLocked();
        }
        return false;
    }

    private boolean isScreenOn() {
        PowerManager pm = (PowerManager) this.mContext.getSystemService("power");
        if (pm != null) {
            return pm.isScreenOn();
        }
        return false;
    }

    private boolean isInCall() {
        getTelephonyService();
        return false;
    }

    static ITelephony getTelephonyService() {
        ITelephony telephonyService = ITelephony.Stub.asInterface(ServiceManager.checkService("phone"));
        if (telephonyService == null) {
            FaceWakeHandler.log("Unable to find ITelephony interface.");
        }
        return telephonyService;
    }

    private boolean isInSuperPowerSave() {
        return SystemProperties.getBoolean("sys.super_power_save", false) || SystemProperties.getBoolean(VivoPolicyConstant.KEY_DRIVING_MODE, false);
    }

    @Override // android.os.Handler.Callback
    public boolean handleMessage(Message msg) {
        switch (msg.what) {
            case 1:
                startFaceWakeInternal();
                break;
            case 2:
                stopFaceWakeInternal();
                break;
            case 3:
                resolveEnableSettings(msg);
                break;
            case 4:
                resolveBlock(msg);
                break;
            case 5:
                startAiNightHeatInternal();
                break;
            case 6:
                stopAiNightHeatInternal();
                break;
            case 7:
                startAiBrightnessInternal();
                break;
            case 8:
                stopAiBrightnessInternal();
                break;
            case 9:
                callbackUserOperation(((Boolean) msg.obj).booleanValue());
                break;
            case 10:
                startAiBrightnessForExport();
                break;
            case 11:
                stopAiBrightnessForExport();
                break;
            case 12:
                startProfessionModeInternal();
                break;
        }
        return true;
    }

    private void resolveEnableSettings(Message msg) {
        if (msg == null) {
            return;
        }
        int enable = msg.arg1;
        this.mFaceWakeEnabled = enable == 1;
        this.mScreenOffTimeout = msg.arg2;
        try {
            this.mHandler = (FaceWakeHandler) msg.getTarget();
        } catch (Exception e) {
            e.printStackTrace();
        }
        FaceWakeHandler.log("resolveEnableSettings.... enabled: " + this.mFaceWakeEnabled + " timeout: " + this.mScreenOffTimeout);
    }

    private void resolveBlock(Message msg) {
        if (msg == null) {
            return;
        }
        int block = msg.arg1;
        this.mBlocked = block == 1;
        FaceWakeHandler.log("resolveBlock.... mBlocked: " + this.mBlocked);
    }

    private void startFaceWakeInternal() {
        FaceWakeHandler.log("startFaceWakeInternal....");
        if (!this.mFaceWakeEnabled) {
            FaceWakeHandler.log("face wake disabled, return....");
            return;
        }
        if (this.mBlocked) {
            FaceWakeHandler.log("face wake blocked, return....");
            return;
        }
        if (isInCall()) {
            FaceWakeHandler.log("is in call, return....");
            return;
        }
        if (!isScreenOn()) {
            FaceWakeHandler.log("screen is off, return....");
            return;
        }
        if (isScreenLocked()) {
            FaceWakeHandler.log("screen is locked, return");
            return;
        }
        if (isInSuperPowerSave()) {
            FaceWakeHandler.log("in super power save mode, return");
            return;
        }
        DisplayManager mDisplayManager = (DisplayManager) this.mContext.getSystemService("display");
        Display display = mDisplayManager.getDisplay(4096);
        int mFocusedDisplayId = -1;
        if (display != null) {
            MultiDisplayManager mMultiDisplayManager = (MultiDisplayManager) this.mContext.getSystemService("multidisplay");
            mFocusedDisplayId = mMultiDisplayManager.getFocusedDisplayId();
        }
        if (display == null || (display != null && mFocusedDisplayId == 4096)) {
            Intent intent = new Intent();
            intent.setComponent(new ComponentName("com.bbk.facewake", "com.bbk.facewake.FaceWakeService"));
            ComponentName cn = this.mContext.startServiceAsUser(intent, UserHandle.CURRENT);
            if (cn != null) {
                this.mServiceStarted = true;
                FaceWakeHandler.log("face wake service started");
            } else {
                FaceWakeHandler.log("start face wake service faild.");
            }
        }
    }

    private void stopFaceWakeInternal() {
        if (!this.mServiceStarted) {
            FaceWakeHandler.log("face wake service not started, no need to stop this time");
            return;
        }
        FaceWakeHandler.log("stopFaceWakeInternal....");
        Intent intent = new Intent();
        intent.setComponent(new ComponentName("com.bbk.facewake", "com.bbk.facewake.FaceWakeService"));
        this.mContext.stopServiceAsUser(intent, UserHandle.CURRENT);
        this.mServiceStarted = false;
    }

    private void createAieAbility() {
        this.mAieAbilityManager = AieAbilityManager.create(businessId);
        this.mPowerManager = (PowerManager) this.mContext.getSystemService(PowerManager.class);
        this.mPowerManagerInternal = (PowerManagerInternal) LocalServices.getService(PowerManagerInternal.class);
        this.mSensorManager = new SystemSensorManager(this.mContext, getLooper());
        this.mVivoMotionSensor = this.mSensorManager.getDefaultSensor(66540);
        this.mActivityManager = ActivityManager.getService();
        if (this.mActivityManager != null) {
            try {
                this.mActivityManager.registerVivoProcessObserver(this.mProcessObserver, 5);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        this.mActivityManagerInternal = (ActivityManagerInternal) LocalServices.getService(ActivityManagerInternal.class);
        this.mWindowManagerInternal = (WindowManagerInternal) LocalServices.getService(WindowManagerInternal.class);
        this.mRequestForAiNightHeat = new Request(AI_NIGHT_HEAT_ABILITY_ID);
    }

    public void startAiNightHeatInternal() {
        if (!this.mInitAiNightHeatSuccess) {
            this.mInitAiNightHeatSuccess = this.mAieAbilityManager.init(this.mContext, this.mHandler);
            boolean connectionlistener = this.mAieAbilityManager.addConnectionListener(this.mConnectionListenerForNightHeat);
            VSlog.d("FaceWake", "AieAbilityManager night heat init : " + this.mInitAiNightHeatSuccess + ", connectionlistener = " + connectionlistener);
        }
    }

    public void stopAiNightHeatInternal() {
        if (this.mInitAiNightHeatSuccess) {
            if (this.mAieAbilityManager.isConnected()) {
                this.mAieAbilityManager.unsubscribe(this.mRequestForAiNightHeat);
            }
            this.mAieAbilityManager.release();
            this.mInitAiNightHeatSuccess = false;
        }
    }

    /* renamed from: com.android.server.power.FaceWakeThread$1, reason: invalid class name */
    class AnonymousClass1 implements IConnectionListener {
        AnonymousClass1() {
        }

        public void onConnected() {
            FaceWakeThread.this.subscribeAieAbilityForNightHeat();
        }

        public void onDisconnected(int code, String msg) {
            FaceWakeThread.this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.power.FaceWakeThread$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onDisconnected$0();
                }
            }, 1000L);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDisconnected$0() {
            if (FaceWakeThread.this.mAieAbilityManager != null && !FaceWakeThread.this.mAieAbilityManager.isConnected()) {
                FaceWakeThread.this.mAieAbilityManager.tryConnect();
            }
        }
    }

    public void subscribeAieAbilityForNightHeat() {
        Response response = this.mAieAbilityManager.subscribe(this.mRequestForAiNightHeat, this.mAbilityCallbackForNightHeat);
        if (response != null) {
            int code = response.getRespCode();
            String message = response.getRespMsg();
            if (code == 200) {
                VSlog.d("FaceWake", "AieAbilityManager subscribe night heat success, code = " + code + ", message = " + message);
            } else {
                VSlog.d("FaceWake", "AieAbilityManager subscribe night heat failed, code = " + code + ", message = " + message);
            }
        }
    }

    private void startAiBrightnessInternal() {
        if (this.mAieAbilityManager != null && !this.mInitAiBrightnessSuccess) {
            this.mRequestForLockScreenTime = createAiBrightnessRequest("lockScreenTime", false);
            this.mInitAiBrightnessSuccess = this.mAieAbilityManager.init(this.mContext, this.mHandler);
            boolean connectionlistener = this.mAieAbilityManager.addConnectionListener(this.mConnectionListenerForAiBrightness);
            VSlog.d("FaceWake", "AieAbilityManager init : " + this.mInitAiBrightnessSuccess + ", connectionlistener = " + connectionlistener);
        }
    }

    private void stopAiBrightnessInternal() {
        this.mPowerManagerInternal.setDimmingResult(false);
        if (this.mAieAbilityManager != null && this.mInitAiBrightnessSuccess) {
            if (this.mAieAbilityManager.isConnected()) {
                this.mAieAbilityManager.unsubscribe(this.mRequestForLockScreenTime);
            }
            this.mAieAbilityManager.release();
            this.mInitAiBrightnessSuccess = false;
        }
    }

    /* renamed from: com.android.server.power.FaceWakeThread$3, reason: invalid class name */
    class AnonymousClass3 implements IConnectionListener {
        AnonymousClass3() {
        }

        public void onConnected() {
            FaceWakeThread.this.subscribeAieAbilityForAiBrightness();
        }

        public void onDisconnected(int code, String msg) {
            FaceWakeThread.this.mHandler.postDelayed(new Runnable() { // from class: com.android.server.power.FaceWakeThread$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$onDisconnected$0();
                }
            }, 1000L);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDisconnected$0() {
            if (FaceWakeThread.this.mAieAbilityManager != null && !FaceWakeThread.this.mAieAbilityManager.isConnected()) {
                FaceWakeThread.this.mAieAbilityManager.tryConnect();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void subscribeAieAbilityForAiBrightness() {
        Response response = this.mAieAbilityManager.subscribe(this.mRequestForLockScreenTime, this.mAbilityCallbackForAiBrightness);
        if (response != null) {
            int code = response.getRespCode();
            String message = response.getRespMsg();
            if (code == 200) {
                VSlog.d("FaceWake", "AieAbilityManager subscribe AiBrightness lockScreenTime success, code = " + code + ", message = " + message);
            } else {
                VSlog.d("FaceWake", "AieAbilityManager subscribe AiBrightness lockScreenTime failed, code = " + code + ", message = " + message);
            }
        }
    }

    private void callbackUserOperation(boolean timeout) {
        if (this.mAieAbilityManager != null && this.mAieAbilityManager.isConnected()) {
            this.mAieAbilityManager.queryAsync(createAiBrightnessRequest("userOperation", timeout), (IAbilityCallback) null);
        }
    }

    private Request createAiBrightnessRequest(String detail, boolean timeout) throws JSONException {
        Request request = new Request(AI_BRIGHTNESS_ABILITY_ID);
        JSONObject params = new JSONObject();
        try {
            if (detail.equals("lockScreenTime")) {
                params.put("lockScreenTime", (this.mScreenOffTimeout / 1000) + "");
            }
            if (detail.equals("userOperation")) {
                if (timeout) {
                    params.put("userOperation", "0");
                } else {
                    params.put("userOperation", "1");
                }
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        request.setParams(params);
        return request;
    }

    public void startAiBrightnessForExport() {
        if (!isOnlyOnLauncher(this.mForegroundActivityPid) || this.mIsStartCheck) {
            return;
        }
        this.mIsStartCheck = true;
        if (this.mSensorManager != null && this.mVivoMotionSensor != null) {
            this.mVivoMotionStatus = -1;
            this.mSensorManager.registerListener(this.mVivoMotionSensorListener, this.mVivoMotionSensor, 3, this.mHandler);
        }
        switch (this.mScreenOffTimeout) {
            case 300000:
                this.mHandler.postDelayed(this.mSetDimResultRunnable, 110000L);
                break;
            case FrozenUtils.ONE_MIN_10 /* 600000 */:
                this.mHandler.postDelayed(this.mSetDimResultRunnable, 140000L);
                break;
            case 900000:
                this.mHandler.postDelayed(this.mSetDimResultRunnable, 230000L);
                break;
            case 1800000:
                this.mHandler.postDelayed(this.mSetDimResultRunnable, 500000L);
                break;
        }
    }

    public void stopAiBrightnessForExport() {
        this.mPowerManagerInternal.setDimmingResult(false);
        if (this.mIsStartCheck) {
            this.mIsStartCheck = false;
            this.mHandler.removeCallbacks(this.mSetDimResultRunnable);
            if (this.mSensorManager != null && this.mVivoMotionSensor != null) {
                this.mSensorManager.unregisterListener(this.mVivoMotionSensorListener);
            }
        }
    }

    private boolean isOnlyOnLauncher(int pid) {
        if (this.mActivityManagerInternal == null || this.mWindowManagerInternal == null) {
            return false;
        }
        String packageName = this.mActivityManagerInternal.getPackageNameByPid(pid);
        VSlog.d("FaceWake", "ForegroundActivityPackageName = " + packageName);
        return (packageName == null || isSplitMode() || isPinnedStackExist() || !packageName.contains("com.android.launcher")) ? false : true;
    }

    private boolean isSplitMode() {
        return false;
    }

    private boolean isPinnedStackExist() {
        return this.mWindowManagerInternal.isPinnedStackExist();
    }

    private void startProfessionModeInternal() {
        try {
            VSlog.d("FaceWake", "startProfessionModeService");
            Intent intent = new Intent("com.vivo.settings.CAREER_MODE_SLEEPING_SETTINGS");
            intent.setFlags(131072);
            this.mContext.startActivityAsUser(intent, UserHandle.CURRENT);
        } catch (Exception e) {
            VSlog.e("FaceWake", "start profession mode service failed : " + e);
        }
    }
}
