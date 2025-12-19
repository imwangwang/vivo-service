package com.android.server.policy.key;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.database.SQLException;
import android.net.Uri;
import android.os.Build;
import android.os.FtBuild;
import android.os.Handler;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.provider.Settings;
import android.view.KeyEvent;
import com.android.internal.telecom.ITelecomService;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.server.am.firewall.VivoFirewall;
import com.android.server.policy.AVivoInterceptKeyCallback;
import com.android.server.policy.IVivoAdjustmentPolicy;
import com.android.server.policy.VivoWMPHook;
import com.android.server.wm.VivoWmsFoldUiUtil;
import com.vivo.common.utils.VLog;

/* loaded from: classes.dex */
public final class VivoPowerKeyHandler extends AVivoInterceptKeyCallback {
    private static int POWER_INTERVAL_DELAY = 500;
    private static int POWER_INTERVAL_DELAY_FOR_SOS = 2000;
    private static final String TAG = "VivoPowerKeyHandler";
    private boolean isVOS_1;
    private Context mContext;
    private boolean mPowerKeyConsumed;
    private final ContentResolver mResolver;
    private boolean mSosStopBeeEnable;
    private VivoFlashlightController mVivoFlashlightController;
    private IVivoAdjustmentPolicy mVivoPolicy;
    private int mEmgencyCount = 0;
    private int mSosCount = 0;
    private boolean mEmergencyEnable = false;
    private Handler mHandler = new Handler();
    private String mTimeStack = "";
    private Runnable mTimeClickResetRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoPowerKeyHandler.1
        @Override // java.lang.Runnable
        public void run() {
            VLog.d(VivoPowerKeyHandler.TAG, "PowerKey reset click times because overtime.");
            VivoPowerKeyHandler.this.mEmgencyCount = 0;
        }
    };
    private Runnable mResetSosCountRunnable = new Runnable() { // from class: com.android.server.policy.key.VivoPowerKeyHandler.2
        @Override // java.lang.Runnable
        public void run() {
            VLog.d(VivoPowerKeyHandler.TAG, "PowerKey reset sos click times because overtime.");
            VivoPowerKeyHandler.this.mSosCount = 0;
            VivoPowerKeyHandler.this.mTimeStack = "";
        }
    };

    public VivoPowerKeyHandler(Context context, IVivoAdjustmentPolicy vivoPolicy) {
        boolean z = false;
        this.isVOS_1 = false;
        this.mVivoFlashlightController = null;
        this.mContext = context;
        this.mVivoPolicy = vivoPolicy;
        this.mResolver = this.mContext.getContentResolver();
        registerCallObserver();
        registerSosStopBeeObserver();
        POWER_INTERVAL_DELAY = SystemProperties.getInt("persist.vivo.emergency.interval", 500);
        if ("vos".equals(FtBuild.getOsName()) && "1.0".equals(FtBuild.getOsVersion())) {
            z = true;
        }
        this.isVOS_1 = z;
        this.mVivoFlashlightController = VivoFlashlightController.getInstance(this.mContext);
    }

    private void registerCallObserver() {
        boolean isIndia = "IN".equals(SystemProperties.get("ro.product.customize.bbk", ""));
        boolean z = true;
        boolean isTNewProduct = Build.VERSION.DEVICE_INITIAL_SDK_INT / 33 >= 1;
        if (isIndia) {
            if (!isIndia || !isTNewProduct) {
                try {
                    if (Settings.Global.getInt(this.mResolver, "sos_call_toggle", 1) != 1) {
                        z = false;
                    }
                    this.mEmergencyEnable = z;
                    VLog.d(TAG, "registerCallObserver EmergencyEnable = " + this.mEmergencyEnable);
                    this.mResolver.registerContentObserver(Settings.Global.getUriFor("sos_call_toggle"), false, new CallSettingsObserver(this.mHandler));
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private ITelecomService getITelecom() {
        return ITelecomService.Stub.asInterface(ServiceManager.getService("telecom"));
    }

    private void dial() {
        if (!isUserSetupComplete()) {
            VLog.d(TAG, "Ignoring because device not setup.");
            return;
        }
        VLog.d(TAG, "notify powerkey tree.");
        try {
            VivoTelephonyApiParams args = new VivoTelephonyApiParams("API_TAG_placeCall");
            args.put("number", "112");
            args.put("slot", 0);
            args.put("isMotionCall", false);
            args.put("isVideo", false);
            args.put("isPowerKeyDialer", true);
            getITelecom().vivoTelephonyApi(args);
            VDC_KEY_J_2.VDC_KEY_FUNCTION(3);
        } catch (RemoteException e) {
            VLog.w(TAG, "call vivoTelephonyApi failed " + e);
        }
    }

    private void sosCall() {
        if (!isUserSetupComplete()) {
            VLog.d(TAG, "Ignoring because device not setup.");
            return;
        }
        VLog.d(TAG, "notify sos call");
        try {
            VivoTelephonyApiParams args = new VivoTelephonyApiParams("API_TAG_SosModePlaceCall");
            args.put("powerKeyTimeStack", this.mTimeStack);
            args.put("from", 1);
            getITelecom().vivoTelephonyApi(args);
            this.mTimeStack = "";
            VDC_KEY_J_2.VDC_KEY_FUNCTION(3);
        } catch (RemoteException e) {
            VLog.w(TAG, "call vivoTelephonyApi failed " + e);
        }
    }

    /* JADX WARN: Failed to find 'out' block for switch in B:3:0x0003. Please report as an issue. */
    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public boolean onCheckForward(int keyCode, KeyEvent event) {
        switch (this.mState) {
        }
        return false;
    }

    private boolean checkServiceIsRunning() {
        ActivityManager manager = (ActivityManager) this.mContext.getSystemService(VivoFirewall.TYPE_ACTIVITY);
        for (ActivityManager.RunningServiceInfo runningService : manager.getRunningServices(Integer.MAX_VALUE)) {
            if ("com.vivo.sos.sosmode.FlashLampService".equals(runningService.service.getClassName())) {
                VLog.d(TAG, "FlashLampService is running");
                return true;
            }
        }
        return false;
    }

    private void stopSosService() {
        Intent serviceIntent = new Intent();
        serviceIntent.setComponent(new ComponentName("com.vivo.sos", "com.vivo.sos.sosmode.FlashLampService"));
        this.mContext.stopService(serviceIntent);
        VLog.d(TAG, "will stop SosService for power key");
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyDown(int keyCode, KeyEvent event) {
        int result = -100;
        switch (this.mState) {
            case 0:
                boolean sosRunning = checkServiceIsRunning();
                if (!this.isVOS_1 && !this.mIsScreenOn && (isFlashlightOn() || sosRunning)) {
                    if (sosRunning) {
                        stopSosService();
                    }
                    turnOffFlashLight();
                    this.mPowerKeyConsumed = true;
                    result = 0;
                }
                if (!this.mIsScreenOn && this.mSosStopBeeEnable) {
                    VLog.d(TAG, "will notify sos ");
                    querySosStopBee();
                }
                if (this.mEmgencyCount == 0) {
                    this.mHandler.removeCallbacks(this.mTimeClickResetRunnable);
                    this.mHandler.postDelayed(this.mTimeClickResetRunnable, POWER_INTERVAL_DELAY);
                }
                if (this.mVivoPolicy.getLastKeyCode() != 26) {
                    this.mSosCount = 0;
                    this.mTimeStack = "";
                    VLog.d(TAG, "recet sos count because other key trigger");
                }
                if (this.mSosCount == 0) {
                    this.mHandler.removeCallbacks(this.mResetSosCountRunnable);
                    this.mHandler.postDelayed(this.mResetSosCountRunnable, POWER_INTERVAL_DELAY_FOR_SOS);
                }
                this.mEmgencyCount++;
                this.mSosCount++;
                this.mTimeStack += System.currentTimeMillis() + VivoWmsFoldUiUtil.COMMA_SEPARATOR;
                if (this.mEmgencyCount == 3 && this.mEmergencyEnable) {
                    dial();
                    this.mPowerKeyConsumed = true;
                    result = 0;
                }
                if (this.mSosCount == 5) {
                    sosCall();
                }
                break;
            case 1:
            default:
                return result;
        }
    }

    @Override // com.android.server.policy.AVivoInterceptKeyCallback, com.android.server.policy.IVivoKeyCallback
    public int onKeyUp(int keyCode, KeyEvent event) {
        switch (this.mState) {
            case 0:
                if (!this.mPowerKeyConsumed) {
                    return -100;
                }
                this.mPowerKeyConsumed = false;
                return 0;
            case 1:
            default:
                return -100;
        }
    }

    private boolean isFlashlightOn() {
        boolean isFlashLightOn = this.mVivoFlashlightController.isFlashLightOn();
        printf("light = " + isFlashLightOn);
        return isFlashLightOn;
    }

    private void turnOffFlashLight() {
        this.mVivoFlashlightController.setFlashLight(false);
    }

    private void printf(String msg) {
        VivoWMPHook.printf(msg);
    }

    private boolean isUserSetupComplete() {
        return Settings.Secure.getIntForUser(this.mContext.getContentResolver(), "user_setup_complete", 0, -2) != 0;
    }

    private final class CallSettingsObserver extends ContentObserver {
        public CallSettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                VivoPowerKeyHandler vivoPowerKeyHandler = VivoPowerKeyHandler.this;
                boolean z = true;
                if (Settings.Global.getInt(VivoPowerKeyHandler.this.mResolver, "sos_call_toggle", 1) != 1) {
                    z = false;
                }
                vivoPowerKeyHandler.mEmergencyEnable = z;
                VLog.d(VivoPowerKeyHandler.TAG, "onChange EmergencyEnable = " + VivoPowerKeyHandler.this.mEmergencyEnable);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void registerSosStopBeeObserver() {
        try {
            this.mSosStopBeeEnable = Settings.Global.getInt(this.mResolver, "sys.sos_dial_running", 0) != 0;
            VLog.d(TAG, "registerSosStopBeeObserver mSosStopBeeEnable = " + this.mSosStopBeeEnable);
            this.mResolver.registerContentObserver(Settings.Global.getUriFor("sys.sos_dial_running"), false, new SosBeeSettingsObserver(this.mHandler));
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private final class SosBeeSettingsObserver extends ContentObserver {
        public SosBeeSettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            try {
                VivoPowerKeyHandler.this.mSosStopBeeEnable = Settings.Global.getInt(VivoPowerKeyHandler.this.mResolver, "sys.sos_dial_running", 0) != 0;
                VLog.d(VivoPowerKeyHandler.TAG, "onChange mSosStopBeeEnable = " + VivoPowerKeyHandler.this.mSosStopBeeEnable);
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void querySosStopBee() {
        Settings.Secure.putInt(this.mContext.getContentResolver(), "sos_beep_ring_need_stop", 1);
    }
}
