package com.vivo.services.sarpower;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Message;
import android.os.ServiceManager;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;
import com.android.internal.telephony.ITelephony;
import com.android.internal.telephony.VivoTelephonyApiParams;
import com.android.server.display.brightness.VivoLcmBrightnessController;
import com.vivo.sensor.common.SElog;
import com.vivo.sensor.implement.SensorConfig;
import com.vivo.sensor.sarpower.VivoSarConfig;
import java.io.PrintWriter;
import java.util.ArrayList;

/* loaded from: classes.dex */
class VivoMtkNewSarPowerStateController extends VivoSarConfig {
    private static final String KEY_FACTORY_MODE = "persist_factory_mode";
    private static final int MAX_DSI = 26;
    private static final int MSG_SAR_POWER_CHANGE = 0;
    private static final int MSG_SAR_UPDATE_PARAM = 2;
    private static final String NotifySarDsiChangeToWifiAction = "android.net.sar.SENSOR_TO_WIFI";
    private static final int PHONE_ID_GSM = 0;
    private static final String TAG = "SarPowerStateService";
    private static Context mContext;
    private static HandlerThread mThread;
    private boolean isBootCompleted;
    private ContentResolver mContentResolver;
    private byte mLastReportSarPowerStateToWifi;
    private Looper mMainLooper;
    private PowerChangeHandler mPowerChangeHandler;
    private Runnable mRegisterRunnable;
    private SarSettingsObserver mSarSettingsObserver;
    private static final String model = SystemProperties.get("ro.vivo.product.model", "unkown").toLowerCase();
    private static final String mBoardVersion = SystemProperties.get("ro.vendor.vivo.board_version", "unkown").toLowerCase();

    private void ignoreRfDetect() {
        this.mIgnoreRfdetect = false;
        if (model.startsWith("pd1913")) {
            try {
                String temp = mBoardVersion.substring(3, 6);
                if (temp.equals("110") || temp.equals("010")) {
                    this.mIgnoreRfdetect = true;
                }
                SElog.e(TAG, "borad version = " + mBoardVersion + "; temp = " + temp + "; mIgnoreRfdetect =" + this.mIgnoreRfdetect);
            } catch (Exception e) {
                System.out.println(e);
                this.mIgnoreRfdetect = false;
            }
        }
    }

    public VivoMtkNewSarPowerStateController(VivoSarPowerStateService service, Context contxt) {
        super(service);
        this.mLastReportSarPowerStateToWifi = (byte) 0;
        this.isBootCompleted = false;
        this.mRegisterRunnable = new Runnable() { // from class: com.vivo.services.sarpower.VivoMtkNewSarPowerStateController.1
            @Override // java.lang.Runnable
            public void run() {
                VivoMtkNewSarPowerStateController.this.registerObserver();
            }
        };
        mContext = contxt;
        this.mContentResolver = mContext.getContentResolver();
        mThread = new HandlerThread("SarPowerStateService_MtkNew");
        mThread.start();
        this.mMainLooper = mThread.getLooper();
        this.mPowerChangeHandler = new PowerChangeHandler(this.mMainLooper);
        this.mSarSettingsObserver = new SarSettingsObserver(this.mPowerChangeHandler);
        this.mPowerChangeHandler.post(this.mRegisterRunnable);
        ignoreRfDetect();
    }

    @Override // com.vivo.sensor.sarpower.VivoSarPowerStateController
    public boolean initialPowerState() {
        this.isBootCompleted = true;
        return true;
    }

    @Override // com.vivo.sensor.sarpower.VivoSarPowerStateController
    public void handleSarMessage(int sarMsg, int deleyTimes) {
        switch (sarMsg) {
            case 0:
                this.mPowerChangeHandler.removeMessages(0);
                this.mPowerChangeHandler.sendMessageDelayed(this.mPowerChangeHandler.obtainMessage(0), deleyTimes);
                break;
        }
    }

    private final class PowerChangeHandler extends Handler {
        public PowerChangeHandler(Looper looper) {
            super(looper, null, true);
        }

        @Override // android.os.Handler
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 0:
                    byte powerState = VivoMtkNewSarPowerStateController.this.processStateChange();
                    SElog.d(VivoMtkNewSarPowerStateController.TAG, "PowerChangeHandler power change,newMTK powerState = " + ((int) powerState) + ", mLastSarPowerState = " + VivoMtkNewSarPowerStateController.this.mLastSarPowerState + ", mProximityState = " + VivoMtkNewSarPowerStateController.this.mProximityState + ", mScreenState = " + VivoMtkNewSarPowerStateController.this.mScreenState + ", mSarPowerRfDetectState = " + VivoMtkNewSarPowerStateController.this.mSarPowerRfDetectState + ", mCardOneState = " + VivoMtkNewSarPowerStateController.this.mCardOneState + ", mCardTwoState = " + VivoMtkNewSarPowerStateController.this.mCardTwoState + ", mLastCardState = " + VivoMtkNewSarPowerStateController.this.mLastCardState + ", mAudioState = " + VivoMtkNewSarPowerStateController.this.mAudioState + ", mWIFIState = " + VivoMtkNewSarPowerStateController.this.mWIFIState + ", mSAR_A_state = " + VivoMtkNewSarPowerStateController.this.mSAR_A_state + ", mSAR_A_CS0_state=" + VivoMtkNewSarPowerStateController.this.mSAR_A_CS0_state + ", mSAR_A_CS1_state=" + VivoMtkNewSarPowerStateController.this.mSAR_A_CS1_state + ", mSAR_A_CS2_state=" + VivoMtkNewSarPowerStateController.this.mSAR_A_CS2_state + ", mForceUpdateState = " + VivoMtkNewSarPowerStateController.this.mForceUpdateState + ", changeDsiOnFactoryMode = " + ((int) VivoMtkNewSarPowerStateController.this.changeDsiOnFactoryMode(powerState)));
                    byte powerState2 = VivoMtkNewSarPowerStateController.this.changeDsiOnFactoryMode(powerState);
                    VivoMtkNewSarPowerStateController.this.notifyDSItosystem(powerState2);
                    if (VivoMtkNewSarPowerStateController.this.mLastSarPowerState != powerState2 || VivoMtkNewSarPowerStateController.this.mForceUpdateState) {
                        VivoMtkNewSarPowerStateController.this.mLastSarPowerState = powerState2;
                        if (VivoMtkNewSarPowerStateController.this.isBootCompleted) {
                            if (VivoMtkNewSarPowerStateController.this.mForceUpdateState) {
                                VivoMtkNewSarPowerStateController.this.mForceUpdateState = false;
                            }
                            VivoMtkNewSarPowerStateController.this.handleSarPowerReduction(powerState2);
                            break;
                        } else {
                            SElog.d(VivoMtkNewSarPowerStateController.TAG, "not boot completed, so do not react");
                            break;
                        }
                    }
                    break;
                case 1:
                default:
                    SElog.d(VivoMtkNewSarPowerStateController.TAG, "PowerChangeHandler default, the mProximityState is" + VivoMtkNewSarPowerStateController.this.mProximityState);
                    break;
                case 2:
                    VivoMtkNewSarPowerStateController.this.notifyForceUpdateState();
                    VivoMtkNewSarPowerStateController.this.handleSarMessage(0, 500);
                    SElog.i(VivoMtkNewSarPowerStateController.TAG, "MSG_SAR_UPDATE_PARAM update params");
                    break;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyDSItosystem(byte powerState) {
        try {
            SystemProperties.set("sys.sar.dsi", String.valueOf((int) powerState));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public byte changeDsiOnFactoryMode(byte powerState) {
        int manualDsi = SystemProperties.getInt("persist.sys.vivo.fixeddsi", -1);
        if (rejectReduceSar()) {
            SElog.d(TAG, "Pretend to setQcRiSarPowerState powerState = " + ((int) powerState));
            powerState = 0;
        }
        if (manualDsi >= 0) {
            powerState = (byte) manualDsi;
        }
        if (this.mATCommandDsi >= 0) {
            SElog.d(TAG, "AT Command change Dsi from " + ((int) powerState) + " to " + ((int) this.mATCommandDsi));
            return this.mATCommandDsi;
        }
        return powerState;
    }

    private boolean rejectReduceSar() {
        return this.isUnderFactoryMode && SensorConfig.isEngineModeRejectReduceSar() && this.mSAR_A_state != 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSarPowerReduction(int state) {
        String DsiCommand = "AT+ERFIDX=1,-1";
        if (state > 0 || state <= 26) {
            DsiCommand = "AT+ERFIDX=1," + state;
        }
        sendCommand(DsiCommand, 0);
        sendSatelliteAtCommand(state, mContext);
        sendDSIBigData(state, 0);
    }

    private void sendCommand(String cmd, int id) {
        SElog.d(TAG, "command:" + cmd + ", i:" + id);
        try {
            VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_sendAtCommand");
            ArrayList<String> atStrAry = new ArrayList<>();
            atStrAry.add(cmd);
            atStrAry.add("");
            param.put("phoneId", Integer.valueOf(id));
            param.putStringArrayList("atStrAry", atStrAry);
            ITelephony telephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            telephony.vivoTelephonyApi(param);
        } catch (Exception ex) {
            SElog.e(TAG, "sendCommand exception:" + ex);
        }
    }

    private void sendDSIBigData(int state, int id) {
        String cmd = "AT+EDMFAPP=20000,117,\"" + state + "\"";
        try {
            VivoTelephonyApiParams param = new VivoTelephonyApiParams("API_TAG_sendAtCommand");
            ArrayList<String> atStrAry = new ArrayList<>();
            atStrAry.add(cmd);
            atStrAry.add("");
            param.put("phoneId", Integer.valueOf(id));
            param.putStringArrayList("atStrAry", atStrAry);
            ITelephony telephony = ITelephony.Stub.asInterface(ServiceManager.getService("phone"));
            telephony.vivoTelephonyApi(param);
        } catch (Exception ex) {
            SElog.e(TAG, "sendCommand exception:" + ex);
        }
    }

    @Override // com.vivo.sensor.sarpower.VivoSarPowerStateController
    public void notifySarPowerTest(int powerStateValue) {
    }

    private int getCurrentFactoryMode(int oldMode) {
        int mode = oldMode;
        try {
            mode = Settings.Global.getInt(this.mContentResolver, KEY_FACTORY_MODE, 0);
            SElog.i(TAG, "getCurrentFactoryMode:" + mode);
            return mode;
        } catch (Exception e) {
            SElog.e(TAG, "getCurrentFactoryMode failed.");
            return mode;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void handleSettingsChanged() {
        boolean z = this.isUnderFactoryMode;
        if (z != getCurrentFactoryMode(z ? 1 : 0)) {
            this.mPowerChangeHandler.sendMessage(this.mPowerChangeHandler.obtainMessage(2));
            SElog.i(TAG, "mode change. update the params");
        }
    }

    private final class SarSettingsObserver extends ContentObserver {
        public SarSettingsObserver(Handler handler) {
            super(handler);
        }

        @Override // android.database.ContentObserver
        public void onChange(boolean selfChange, Uri uri) {
            VivoMtkNewSarPowerStateController.this.handleSettingsChanged();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void registerObserver() {
        ContentResolver resolver = mContext.getContentResolver();
        resolver.registerContentObserver(Settings.Global.getUriFor(KEY_FACTORY_MODE), false, this.mSarSettingsObserver, -1);
        SElog.d(TAG, "registerObserver");
    }

    @Override // com.vivo.sensor.sarpower.VivoSarPowerStateController
    public void notifyDsiToWifi(byte SarPowerStateToWifi) {
        SElog.d(TAG, "notifyDsiToWifi : " + ((int) SarPowerStateToWifi));
        Intent intent = new Intent(NotifySarDsiChangeToWifiAction);
        intent.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        intent.putExtra("SarDsi", Integer.valueOf(SarPowerStateToWifi));
        mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
        this.mLastReportSarPowerStateToWifi = SarPowerStateToWifi;
    }

    @Override // com.vivo.sensor.sarpower.VivoSarPowerStateController
    public void notifyDsiToWifi(byte SarPowerStateToWifi, byte powerStateForMain) {
        SElog.d(TAG, "notifyDsiToWifi : " + ((int) SarPowerStateToWifi) + " powerStateForMain " + ((int) powerStateForMain));
        Intent intent = new Intent(NotifySarDsiChangeToWifiAction);
        intent.addFlags(VivoLcmBrightnessController.SCENE_WALLPAPER_BBQ);
        intent.putExtra("SarDsi", Integer.valueOf(SarPowerStateToWifi));
        intent.putExtra("SarScence", Integer.valueOf(powerStateForMain));
        mContext.sendBroadcastAsUser(intent, UserHandle.ALL);
        this.mLastReportSarPowerStateToWifi = powerStateForMain;
    }

    @Override // com.vivo.sensor.sarpower.VivoSarPowerStateController
    public void dump(PrintWriter pw) {
        pw.println(String.format("---- %s ----", TAG));
    }
}
